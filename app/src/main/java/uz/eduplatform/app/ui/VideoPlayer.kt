package uz.eduplatform.app.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.net.Uri
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

private val YT_REGEX = Regex(
    "(?:youtu\\.be/|youtube\\.com/(?:watch\\?(?:.*&)?v=|embed/|shorts/|live/))([A-Za-z0-9_-]{11})")

fun youtubeId(url: String): String? = YT_REGEX.find(url)?.groupValues?.get(1)

/**
 * Video faqat ilova ichida ijro etiladi, hech qachon tashqi ilova/brauzerga o'tmaydi.
 * Qo'llab-quvvatlanadigan manbalar (Lesson.videoUrl):
 *  - "raw:lesson_11"  — ilovaning o'ziga o'rnatilgan video (res/raw), RU tilida lesson_11_ru bo'lsa shu ochiladi;
 *  - "file:///..."    — admin telefondan tanlab ilovaga ko'chirgan video (offline ishlaydi);
 *  - "https://....mp4" — to'g'ridan-to'g'ri video fayl;
 *  - YouTube havolasi — ilova ichidagi pleyerda (tashqariga chiqish bloklangan).
 */
private val SIZE_STEPS = listOf(0.5f, 0.75f, 1f)

/** Fullscreen va inline orasida video joyi (pozitsiyasi) yo'qolmasligi uchun. */
private class Playback { var pos = 0; var playing = false }

private fun Context.findActivity(): Activity? {
    var c = this
    while (c is ContextWrapper) { if (c is Activity) return c; c = c.baseContext }
    return null
}

@Composable
fun LessonVideo(url: String) {
    val ctx = LocalContext.current
    val lang = LocalLang.current
    val ytId = remember(url) { youtubeId(url) }
    var failed by remember(url) { mutableStateOf(false) }
    var sizeIdx by rememberSaveable { mutableIntStateOf(SIZE_STEPS.lastIndex) }
    var fullscreen by rememberSaveable { mutableStateOf(false) }
    val playback = remember(url) { Playback() }

    val source: Uri? = remember(url, lang) {
        when {
            url.startsWith("raw:") -> {
                val base = url.removePrefix("raw:")
                val res = ctx.resources
                var id = if (lang == "ru") res.getIdentifier(base + "_ru", "raw", ctx.packageName) else 0
                if (id == 0) id = res.getIdentifier(base, "raw", ctx.packageName)
                if (id != 0) Uri.parse("android.resource://${ctx.packageName}/$id") else null
            }
            else -> Uri.parse(url)
        }
    }

    // To'liq ekranda telefon gorizontal holatga o'tadi, yopilganda qaytadi
    DisposableEffect(fullscreen) {
        val act = ctx.findActivity()
        if (fullscreen) act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose { act?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }

    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
            Modifier.fillMaxWidth(SIZE_STEPS[sizeIdx]).aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(16.dp)).background(Color.Black)
        ) {
            if (fullscreen) {
                Text(tr("To'liq ekranda ijro etilmoqda", "Воспроизводится на весь экран"),
                    color = Color.White, fontSize = 13.sp, modifier = Modifier.align(Alignment.Center))
            } else {
                PlayerContent(ytId, source, failed, playback) { failed = true }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            VideoBtn("➖", enabled = sizeIdx > 0) { sizeIdx-- }
            VideoBtn("➕", enabled = sizeIdx < SIZE_STEPS.lastIndex) { sizeIdx++ }
            VideoBtn(tr("⛶ To'liq ekran", "⛶ На весь экран"), enabled = true) { fullscreen = true }
        }
    }

    if (fullscreen) {
        Dialog(
            onDismissRequest = { fullscreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
        ) {
            Box(Modifier.fillMaxSize().background(Color.Black)) {
                PlayerContent(ytId, source, failed, playback) { failed = true }
                Text("✕", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.TopEnd).padding(12.dp)
                        .clip(RoundedCornerShape(20.dp)).background(Color(0x66000000))
                        .clickable { fullscreen = false }.padding(horizontal = 14.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
private fun VideoBtn(label: String, enabled: Boolean, onClick: () -> Unit) {
    Text(label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        color = if (enabled) Purple else TextGrey,
        modifier = Modifier.clip(RoundedCornerShape(20.dp))
            .background(if (enabled) Lavender else Color(0xFFEDEBF3))
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp))
}

@Composable
private fun PlayerContent(ytId: String?, source: Uri?, failed: Boolean, playback: Playback, onFail: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        when {
            failed || (ytId == null && source == null) -> Text(
                tr("Videoni ijro etib bo'lmadi. Fayl topilmadi yoki havola noto'g'ri.",
                    "Не удалось воспроизвести видео. Файл не найден или ссылка неверна."),
                color = Color.White, fontSize = 13.sp,
                modifier = Modifier.align(Alignment.Center).padding(16.dp))
            ytId != null -> YouTubeEmbed(ytId)
            else -> DirectVideo(source!!, playback, onFail)
        }
    }
}

@Composable
private fun YouTubeEmbed(id: String) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { c ->
            WebView(c).apply {
                settings.javaScriptEnabled = true
                settings.domStorageEnabled = true
                // Hech qanday havola ilovadan chiqarmaydi (YouTube ilovasi/brauzer ochilmaydi)
                webViewClient = object : WebViewClient() {
                    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                        val u = request?.url?.toString().orEmpty()
                        return !u.contains("/embed/")
                    }
                }
                setBackgroundColor(android.graphics.Color.BLACK)
                val html = """
                    <html><body style="margin:0;background:#000">
                    <iframe width="100%" height="100%"
                      src="https://www.youtube.com/embed/$id?playsinline=1&rel=0&modestbranding=1"
                      frameborder="0" allow="accelerometer; autoplay; encrypted-media; gyroscope; picture-in-picture"
                      allowfullscreen></iframe>
                    </body></html>
                """.trimIndent()
                loadDataWithBaseURL("https://www.youtube.com", html, "text/html", "utf-8", null)
            }
        },
        onRelease = { it.destroy() }
    )
}

@Composable
private fun DirectVideo(uri: Uri, playback: Playback, onError: () -> Unit) {
    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { c ->
            val vv = VideoView(c)
            val controller = MediaController(c)
            controller.setAnchorView(vv)
            vv.setMediaController(controller)
            vv.setOnErrorListener { _, _, _ -> onError(); true }
            vv.setOnPreparedListener {
                vv.seekTo(if (playback.pos > 0) playback.pos else 1)   // joyini saqlaydi / birinchi kadrni ko'rsatadi
                if (playback.playing) vv.start()
            }
            vv.setVideoURI(uri)
            vv
        },
        onRelease = {
            playback.pos = it.currentPosition
            playback.playing = it.isPlaying
            it.stopPlayback()
        }
    )
}
