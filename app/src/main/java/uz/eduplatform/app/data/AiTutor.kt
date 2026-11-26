package uz.eduplatform.app.data

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import uz.eduplatform.app.BuildConfig
import java.net.HttpURLConnection
import java.net.URL

data class ChatMsg(val role: String, val text: String, val isError: Boolean = false)

class AiException(val code: Int, message: String) : Exception(message)

/** AI ustoz — Groq (tekin kalit: console.groq.com/keys, kalit "gsk_..." bilan boshlanadi). */
object AiTutor {
    private const val GROQ_URL = "https://api.groq.com/openai/v1/chat/completions"

    /** Ketma-ket bir xil rolli xabarlarni birlashtiradi, xato xabarlarni tashlaydi. */
    private fun merge(history: List<ChatMsg>): List<Pair<String, String>> {
        val merged = mutableListOf<Pair<String, String>>()
        for (m in history) {
            if (m.isError) continue
            if (merged.isNotEmpty() && merged.last().first == m.role) {
                merged[merged.lastIndex] = m.role to (merged.last().second + "\n\n" + m.text)
            } else merged.add(m.role to m.text)
        }
        return merged
    }

    /** Sinab ko'riladigan modellar tartibi (birinchisi topilmasa, keyingisiga o'tadi). */
    private fun candidateModels(): List<String> =
        listOf(BuildConfig.GROQ_MODEL, "openai/gpt-oss-20b", "openai/gpt-oss-120b", "llama-3.1-8b-instant")
            .map { it.trim() }.filter { it.isNotEmpty() }.distinct()

    suspend fun ask(apiKey: String, system: String, history: List<ChatMsg>): String =
        withContext(Dispatchers.IO) {
            if (apiKey.isBlank()) throw AiException(401, "API kalit yo'q")
            var modelError: AiException? = null
            for (model in candidateModels()) {
                try {
                    return@withContext callWithRetry(apiKey, model, system, history)
                } catch (e: AiException) {
                    // Model mavjud emas yoki ruxsat yo'q — keyingi modelni sinaymiz
                    if (e.code == 404) { modelError = e; continue }
                    throw e
                }
            }
            throw modelError ?: AiException(404, "Model topilmadi")
        }

    private fun callWithRetry(apiKey: String, model: String, system: String, history: List<ChatMsg>): String =
        try {
            callGroq(apiKey, model, system, history)
        } catch (e: AiException) {
            // Band yoki limit bo'lsa, 2 soniyadan keyin bir marta qayta uriniladi
            if (e.code in listOf(429, 500, 502, 503, 504)) {
                Thread.sleep(2000)
                callGroq(apiKey, model, system, history)
            } else throw e
        }

    private fun callGroq(apiKey: String, model: String, system: String, history: List<ChatMsg>): String {
        val msgs = JSONArray().put(JSONObject().put("role", "system").put("content", system))
        merge(history).forEach { msgs.put(JSONObject().put("role", it.first).put("content", it.second)) }
        val body = JSONObject()
            .put("model", model)
            .put("messages", msgs)
            .put("max_tokens", 2048)

        val conn = (URL(GROQ_URL).openConnection() as HttpURLConnection).apply {
            requestMethod = "POST"
            connectTimeout = 20000
            readTimeout = 60000
            doOutput = true
            setRequestProperty("content-type", "application/json")
            setRequestProperty("authorization", "Bearer $apiKey")
        }
        try {
            conn.outputStream.use { it.write(body.toString().toByteArray(Charsets.UTF_8)) }
            val code = conn.responseCode
            val stream = if (code in 200..299) conn.inputStream else conn.errorStream
            val text = stream?.bufferedReader()?.use { it.readText() } ?: ""
            if (code !in 200..299) {
                val msg = runCatching { JSONObject(text).getJSONObject("error").getString("message") }
                    .getOrDefault(text.take(200))
                throw AiException(code, msg)
            }
            val choices = JSONObject(text).getJSONArray("choices")
            val out = choices.getJSONObject(0).getJSONObject("message").optString("content").trim()
            if (out.isEmpty()) throw AiException(503, "Bo'sh javob")
            return out
        } finally {
            conn.disconnect()
        }
    }
}
