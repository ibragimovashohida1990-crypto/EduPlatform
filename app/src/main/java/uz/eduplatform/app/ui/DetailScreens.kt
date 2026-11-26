package uz.eduplatform.app.ui

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.eduplatform.app.AppViewModel
import uz.eduplatform.app.data.*

@Composable
fun LessonScreen(vm: AppViewModel, lessonId: Long, onBack: () -> Unit, onAskAi: () -> Unit) {
    val lang = LocalLang.current
    var lesson by remember { mutableStateOf<Lesson?>(null) }
    var course by remember { mutableStateOf<Course?>(null) }
    var loaded by remember { mutableStateOf(false) }
    val done by vm.completed.collectAsState()
    val ctx = LocalContext.current
    LaunchedEffect(lessonId) {
        lesson = vm.lesson(lessonId)
        lesson?.let { course = vm.course(it.courseId) }
        loaded = true
    }

    Column(Modifier.fillMaxSize()) {
        AppHeader(course?.nameL(lang) ?: tr("Dars", "Урок"), onBack = onBack)
        val l = lesson
        if (l == null) {
            Text(if (loaded) tr("Dars topilmadi.", "Урок не найден.") else tr("Yuklanmoqda...", "Загрузка..."),
                Modifier.padding(16.dp), color = TextGrey)
            return@Column
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(l.nameL(lang), fontSize = 24.sp, fontWeight = FontWeight.Bold, color = TextDark)
            Text(l.sumL(lang), color = TextGrey)
            WhiteCard {
                Text(l.bodyL(lang), Modifier.padding(16.dp), fontSize = 16.sp, lineHeight = 25.sp, color = TextDark)
            }
            if (l.videoUrl.isNotBlank()) {
                Text(tr("Video dars", "Видеоурок"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
                LessonVideo(l.videoUrl)
            }
            val askPrompt = if (lang == "ru") "Объясни тему «${l.nameL(lang)}» простыми словами с примером."
                else "«${l.nameL(lang)}» mavzusini oddiy tilda, misol bilan tushuntirib ber."
            WhiteCard(onClick = { vm.sendToAi(askPrompt); onAskAi() }) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(52.dp).clip(CircleShape).background(Lavender), contentAlignment = Alignment.Center) {
                        Text("🤖", fontSize = 24.sp)
                    }
                    Spacer(Modifier.width(14.dp))
                    Column {
                        Text(tr("AI ustozdan so'rash", "Спросить ИИ-репетитора"), fontWeight = FontWeight.SemiBold, color = TextDark)
                        Text(tr("Mavzuni oddiy tilda tushuntirib beradi", "Объяснит тему простыми словами"),
                            fontSize = 12.sp, color = TextGrey)
                    }
                }
            }
        }
        val isDone = l.id in done
        Box(Modifier.fillMaxWidth().background(Color.White).padding(16.dp)) {
            PrimaryButton(if (isDone) tr("Dars o'tilgan ✓", "Урок пройден ✓") else tr("Darsni tugatdim", "Я прошёл урок"),
                enabled = !isDone) {
                vm.completeLesson(l)
                Toast.makeText(ctx, if (lang == "ru") "Урок отмечен как пройденный" else "Dars o'tilgan deb belgilandi",
                    Toast.LENGTH_SHORT).show()
            }
        }
    }
}

@Composable
fun TestScreen(vm: AppViewModel, courseId: Long, onBack: () -> Unit, onHome: () -> Unit) {
    val lang = LocalLang.current
    var questions by remember { mutableStateOf<List<Question>?>(null) }
    var course by remember { mutableStateOf<Course?>(null) }
    var loadError by remember { mutableStateOf(false) }
    var index by remember { mutableIntStateOf(0) }
    val answers = remember { mutableStateMapOf<Int, Int>() }
    var finished by remember { mutableStateOf(false) }
    var attempt by remember { mutableIntStateOf(0) }

    LaunchedEffect(courseId) {
        try {
            questions = vm.questions(courseId)
            course = vm.course(courseId)
        } catch (e: Exception) { loadError = true }
    }

    Column(Modifier.fillMaxSize()) {
        AppHeader(course?.nameL(lang) ?: tr("Test", "Тест"), onBack = onBack)
        val qs = questions
        when {
            loadError -> Text(tr("Savollarni yuklashda xatolik yuz berdi.", "Ошибка при загрузке вопросов."),
                Modifier.padding(16.dp), color = ErrorRed)
            qs == null -> Text(tr("Yuklanmoqda...", "Загрузка..."), Modifier.padding(16.dp), color = TextGrey)
            qs.isEmpty() -> Text(tr("Bu kurs uchun savollar topilmadi.", "Для этого курса нет вопросов."),
                Modifier.padding(16.dp), color = TextGrey)
            finished -> {
                val score = qs.indices.count { answers[it] == qs[it].correctIndex }
                LaunchedEffect(attempt) { vm.saveResult(courseId, score, qs.size) }
                ResultView(qs, answers, score,
                    onRetry = { answers.clear(); index = 0; finished = false; attempt++ },
                    onHome = onHome)
            }
            else -> {
                val q = qs[index]
                Column(Modifier.fillMaxSize()) {
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            LinearProgressIndicator(
                                progress = { (index + 1f) / qs.size },
                                modifier = Modifier.weight(1f).height(8.dp).clip(CircleShape),
                                color = Purple, trackColor = Lavender)
                            Spacer(Modifier.width(12.dp))
                            Pill("${index + 1} / ${qs.size}")
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(q.textL(lang), fontSize = 22.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Spacer(Modifier.height(4.dp))
                        q.optsL(lang).forEachIndexed { i, opt ->
                            val sel = answers[index] == i
                            val shape = RoundedCornerShape(14.dp)
                            Row(
                                Modifier.fillMaxWidth().clip(shape)
                                    .background(if (sel) Lavender else Color.White)
                                    .border(1.5.dp, if (sel) Purple else Outline, shape)
                                    .clickable { answers[index] = i }
                                    .padding(horizontal = 6.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                RadioButton(selected = sel, onClick = { answers[index] = i },
                                    colors = RadioButtonDefaults.colors(selectedColor = Purple))
                                Text(opt, fontSize = 17.sp,
                                    fontWeight = if (sel) FontWeight.SemiBold else FontWeight.Normal, color = TextDark)
                            }
                        }
                    }
                    Column(Modifier.fillMaxWidth().background(Color.White).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        PrimaryButton(
                            if (index < qs.size - 1) tr("Keyingi savol →", "Следующий вопрос →") else tr("Yakunlash", "Завершить"),
                            enabled = answers[index] != null
                        ) { if (index < qs.size - 1) index++ else finished = true }
                        if (index > 0) TextButton(onClick = { index-- }, Modifier.align(Alignment.CenterHorizontally)) {
                            Text(tr("← Oldingi savol", "← Предыдущий вопрос"), color = Purple)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ResultView(
    qs: List<Question>, answers: Map<Int, Int>, score: Int,
    onRetry: () -> Unit, onHome: () -> Unit
) {
    val lang = LocalLang.current
    val percent = score * 100 / qs.size
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("🏆", fontSize = 84.sp)
        Text(tr("Test yakunlandi!", "Тест завершён!"), fontSize = 26.sp, fontWeight = FontWeight.Bold, color = TextDark)
        Spacer(Modifier.height(6.dp))
        Text(tr("To'g'ri javoblar: $score / ${qs.size}", "Правильных ответов: $score / ${qs.size}"),
            fontSize = 17.sp, color = TextDark)
        Spacer(Modifier.height(10.dp))
        Text(tr("Sizning ballingiz:", "Ваш балл:"), color = TextGrey)
        Spacer(Modifier.height(6.dp))
        Box(Modifier.fillMaxWidth(0.6f).clip(RoundedCornerShape(16.dp)).background(Lavender).padding(vertical = 14.dp),
            contentAlignment = Alignment.Center) {
            Text("$percent%", fontSize = 36.sp, fontWeight = FontWeight.ExtraBold, color = Purple)
        }
        Spacer(Modifier.height(20.dp))
        PrimaryButton(tr("Qayta topshirish", "Пройти заново"), onClick = onRetry)
        Spacer(Modifier.height(10.dp))
        OutlineButton(tr("Bosh sahifaga", "На главную"), onClick = onHome)
        Spacer(Modifier.height(20.dp))
        Text(tr("Javoblar tahlili", "Разбор ответов"), Modifier.fillMaxWidth(), fontSize = 18.sp,
            fontWeight = FontWeight.Bold, color = TextDark, textAlign = TextAlign.Start)
        Spacer(Modifier.height(8.dp))
        qs.forEachIndexed { i, q ->
            val ok = answers[i] == q.correctIndex
            val opts = q.optsL(lang)
            WhiteCard(Modifier.padding(vertical = 4.dp)) {
                Column(Modifier.padding(14.dp)) {
                    Text("${i + 1}. ${q.textL(lang)}", fontWeight = FontWeight.SemiBold, color = TextDark)
                    Spacer(Modifier.height(4.dp))
                    Text(tr("Sizning javobingiz: ", "Ваш ответ: ") + (answers[i]?.let { opts.getOrNull(it) } ?: "—") +
                        if (ok) " ✓" else " ✗",
                        color = if (ok) Success else ErrorRed, fontSize = 14.sp)
                    if (!ok) Text(tr("To'g'ri javob: ", "Правильный ответ: ") + (opts.getOrNull(q.correctIndex) ?: ""),
                        color = TextGrey, fontSize = 14.sp)
                }
            }
        }
    }
}
