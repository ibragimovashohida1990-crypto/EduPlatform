package uz.eduplatform.app.ui

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.runtime.*
import androidx.compose.material3.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.eduplatform.app.AppViewModel
import uz.eduplatform.app.data.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
private fun AdminOnly(vm: AppViewModel, onBack: () -> Unit, content: @Composable () -> Unit) {
    val user by vm.user.collectAsState()
    if (user?.isAdmin == true) content()
    else Column(Modifier.fillMaxSize()) {
        AppHeader("Admin", onBack = onBack)
        Text(tr("Bu bo'lim faqat administrator uchun.", "Этот раздел только для администратора."),
            Modifier.padding(16.dp), color = ErrorRed)
    }
}

@Composable
private fun AdminStat(modifier: Modifier, icon: String, value: Int, label: String) {
    WhiteCard(modifier) {
        Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(icon, fontSize = 22.sp)
            Text("$value", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = Purple)
            Text(label, fontSize = 12.sp, color = TextGrey)
        }
    }
}

@Composable
fun AdminHomeScreen(vm: AppViewModel, onCourses: () -> Unit, onUsers: () -> Unit, onBack: () -> Unit) {
    val users by vm.statUsers.collectAsState()
    val courses by vm.statCourses.collectAsState()
    val lessons by vm.statLessons.collectAsState()
    val questions by vm.statQuestions.collectAsState()
    val results by vm.statResults.collectAsState()
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { vm.refreshCloudStats() }

    AdminOnly(vm, onBack) {
        Column(Modifier.fillMaxSize()) {
            AppHeader(tr("Admin panel", "Панель администратора"), onBack = onBack)
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item { Text(tr("Statistika", "Статистика"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark) }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AdminStat(Modifier.weight(1f), "👥", users, tr("Foydalanuvchilar", "Пользователи"))
                        AdminStat(Modifier.weight(1f), "📚", courses, tr("Kurslar", "Курсы"))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AdminStat(Modifier.weight(1f), "📖", lessons, tr("Darslar", "Уроки"))
                        AdminStat(Modifier.weight(1f), "❓", questions, tr("Savollar", "Вопросы"))
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        AdminStat(Modifier.weight(1f), "✅", results, tr("Topshirilgan testlar", "Пройдено тестов"))
                        Spacer(Modifier.weight(1f))
                    }
                }
                item { Spacer(Modifier.height(4.dp)); PrimaryButton(tr("Kurslarni boshqarish", "Управление курсами"), onClick = onCourses) }
                item { OutlineButton(tr("Foydalanuvchilar", "Пользователи"), onClick = onUsers) }
                if (vm.cloudEnabled) {
                    item {
                        OutlineButton(tr("☁ Ma'lumotlarni Firebase'ga yuklash", "☁ Загрузить данные в Firebase")) {
                            vm.adminPushAllToCloud { Toast.makeText(ctx, it, Toast.LENGTH_LONG).show() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminCoursesScreen(vm: AppViewModel, onEdit: (Long) -> Unit, onBack: () -> Unit) {
    val lang = LocalLang.current
    val courses by vm.courses.collectAsState()
    val lessons by vm.allLessons.collectAsState()
    var adding by remember { mutableStateOf(false) }

    AdminOnly(vm, onBack) {
        Column(Modifier.fillMaxSize()) {
            AppHeader(tr("Kurslarni boshqarish", "Управление курсами"), onBack = onBack)
            LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                items(courses, key = { it.id }) { c ->
                    CourseListItem(c, tr("${lessons.count { it.courseId == c.id }} dars · tahrirlash →",
                        "${lessons.count { it.courseId == c.id }} ур. · редактировать →")) { onEdit(c.id) }
                }
            }
            Box(Modifier.fillMaxWidth().background(Color.White).padding(16.dp)) {
                PrimaryButton(tr("+ Kurs qo'shish", "+ Добавить курс")) { adding = true }
            }
        }
    }
    if (adding) CourseFormDialog(null, onDismiss = { adding = false }) { vm.adminSaveCourse(it); adding = false }
}

@Composable
private fun CourseFormDialog(course: Course?, onDismiss: () -> Unit, onSave: (Course) -> Unit) {
    val eReq = tr("Nomi va tavsifni (UZ) to'ldiring.", "Заполните название и описание (UZ).")
    FormDialog(
        title = if (course == null) tr("Yangi kurs", "Новый курс") else tr("Kursni tahrirlash", "Редактирование курса"),
        fields = listOf(
            FormField(tr("Nomi (UZ)", "Название (UZ)"), course?.title ?: ""),
            FormField(tr("Nomi (RU, ixtiyoriy)", "Название (RU, необязательно)"), course?.titleRu ?: ""),
            FormField(tr("Tavsif (UZ)", "Описание (UZ)"), course?.description ?: "", multiline = true),
            FormField(tr("Tavsif (RU, ixtiyoriy)", "Описание (RU, необязательно)"), course?.descriptionRu ?: "", multiline = true),
            FormField(tr("Ikonka (qisqa belgi, masalan ★)", "Иконка (короткий символ, например ★)"), course?.icon ?: "★")
        ),
        validate = { v -> if (v[0].isBlank() || v[2].isBlank()) eReq else null },
        onDismiss = onDismiss,
        onSave = { v ->
            onSave(Course(
                id = course?.id ?: System.currentTimeMillis(),
                title = v[0].trim(), titleRu = v[1].trim(),
                description = v[2].trim(), descriptionRu = v[3].trim(),
                icon = v[4].trim().ifBlank { "★" }.take(3)))
        }
    )
}

private sealed interface Dlg {
    data object EditCourse : Dlg
    data object DeleteCourse : Dlg
    data object AddLesson : Dlg
    data class EditLesson(val l: Lesson) : Dlg
    data class DeleteLesson(val l: Lesson) : Dlg
    data object AddQuestion : Dlg
    data class EditQuestion(val q: Question) : Dlg
    data class DeleteQuestion(val q: Question) : Dlg
}

@Composable
private fun EditRow(title: String, subtitle: String, onEdit: () -> Unit, onDelete: () -> Unit) {
    WhiteCard {
        Row(Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.SemiBold, color = TextDark, maxLines = 2)
                if (subtitle.isNotBlank()) Text(subtitle, fontSize = 12.sp, color = TextGrey, maxLines = 1)
            }
            TextButton(onClick = onEdit) { Text("✎", fontSize = 20.sp, color = Purple) }
            TextButton(onClick = onDelete) { Text("🗑", fontSize = 18.sp) }
        }
    }
}

@Composable
fun AdminCourseEditorScreen(vm: AppViewModel, courseId: Long, onBack: () -> Unit) {
    val lang = LocalLang.current
    val courses by vm.courses.collectAsState()
    val course = courses.firstOrNull { it.id == courseId }
    val lessons by vm.lessons(courseId).collectAsState(initial = emptyList())
    val questions by vm.adminQuestions(courseId).collectAsState(initial = emptyList())
    var dlg by remember { mutableStateOf<Dlg?>(null) }

    AdminOnly(vm, onBack) {
        Column(Modifier.fillMaxSize()) {
            AppHeader(course?.nameL(lang) ?: tr("Kurs", "Курс"), onBack = onBack)
            if (course == null) {
                Text(tr("Kurs topilmadi.", "Курс не найден."), Modifier.padding(16.dp), color = TextGrey)
                return@Column
            }
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                item { CourseListItem(course, tr("Kurs ma'lumotlari", "Данные курса")) { dlg = Dlg.EditCourse } }
                item {
                    OutlinedButton(onClick = { dlg = Dlg.DeleteCourse }, modifier = Modifier.fillMaxWidth()) {
                        Text(tr("Kursni o'chirish", "Удалить курс"), color = ErrorRed)
                    }
                }
                item { SectionTitle(tr("Darslar (${lessons.size})", "Уроки (${lessons.size})")) }
                items(lessons, key = { "l${it.id}" }) { l ->
                    EditRow("${l.orderNo}. ${l.nameL(lang)}", l.sumL(lang), { dlg = Dlg.EditLesson(l) }, { dlg = Dlg.DeleteLesson(l) })
                }
                item { PrimaryButton(tr("+ Dars qo'shish", "+ Добавить урок")) { dlg = Dlg.AddLesson } }
                item { Spacer(Modifier.height(6.dp)); SectionTitle(tr("Test savollari (${questions.size})", "Вопросы теста (${questions.size})")) }
                items(questions, key = { "q${it.id}" }) { q ->
                    EditRow(q.textL(lang),
                        tr("To'g'ri: ", "Верно: ") + (q.optsL(lang).getOrNull(q.correctIndex) ?: ""),
                        { dlg = Dlg.EditQuestion(q) }, { dlg = Dlg.DeleteQuestion(q) })
                }
                item { PrimaryButton(tr("+ Savol qo'shish", "+ Добавить вопрос")) { dlg = Dlg.AddQuestion } }
            }
        }
    }

    when (val d = dlg) {
        null -> {}
        Dlg.EditCourse -> CourseFormDialog(course, { dlg = null }) { vm.adminSaveCourse(it); dlg = null }
        Dlg.DeleteCourse -> ConfirmDialog(
            tr("Kurs, uning darslari va savollari o'chiriladi. Davom etasizmi?",
                "Курс, его уроки и вопросы будут удалены. Продолжить?"),
            onConfirm = { vm.adminDeleteCourse(courseId); dlg = null; onBack() }, onDismiss = { dlg = null })
        Dlg.AddLesson -> LessonFormDialog(null, { dlg = null }) { f ->
            vm.adminSaveLesson(f(System.currentTimeMillis(), courseId, (lessons.maxOfOrNull { it.orderNo } ?: 0) + 1)); dlg = null
        }
        is Dlg.EditLesson -> LessonFormDialog(d.l, { dlg = null }) { f ->
            vm.adminSaveLesson(f(d.l.id, d.l.courseId, d.l.orderNo)); dlg = null
        }
        is Dlg.DeleteLesson -> ConfirmDialog(tr("Dars o'chirilsinmi?", "Удалить урок?"),
            onConfirm = { vm.adminDeleteLesson(d.l.id); dlg = null }, onDismiss = { dlg = null })
        Dlg.AddQuestion -> QuestionFormDialog(null, { dlg = null }) { f ->
            vm.adminSaveQuestion(f(System.currentTimeMillis(), courseId)); dlg = null
        }
        is Dlg.EditQuestion -> QuestionFormDialog(d.q, { dlg = null }) { f ->
            vm.adminSaveQuestion(f(d.q.id, d.q.courseId)); dlg = null
        }
        is Dlg.DeleteQuestion -> ConfirmDialog(tr("Savol o'chirilsinmi?", "Удалить вопрос?"),
            onConfirm = { vm.adminDeleteQuestion(d.q.id); dlg = null }, onDismiss = { dlg = null })
    }
}

@Composable
private fun LessonFormDialog(
    lesson: Lesson?, onDismiss: () -> Unit,
    onSave: ((id: Long, courseId: Long, order: Int) -> Lesson) -> Unit
) {
    val eReq = tr("Sarlavha va matnni (UZ) to'ldiring.", "Заполните заголовок и текст (UZ).")
    FormDialog(
        title = if (lesson == null) tr("Yangi dars", "Новый урок") else tr("Darsni tahrirlash", "Редактирование урока"),
        fields = listOf(
            FormField(tr("Sarlavha (UZ)", "Заголовок (UZ)"), lesson?.title ?: ""),
            FormField(tr("Sarlavha (RU, ixtiyoriy)", "Заголовок (RU, необязательно)"), lesson?.titleRu ?: ""),
            FormField(tr("Qisqa tavsif (UZ)", "Краткое описание (UZ)"), lesson?.summary ?: ""),
            FormField(tr("Qisqa tavsif (RU)", "Краткое описание (RU)"), lesson?.summaryRu ?: ""),
            FormField(tr("Dars matni (UZ)", "Текст урока (UZ)"), lesson?.content ?: "", multiline = true),
            FormField(tr("Dars matni (RU)", "Текст урока (RU)"), lesson?.contentRu ?: "", multiline = true),
            FormField(tr("Video (pastdagi tugma bilan tanlang yoki .mp4 havola)", "Видео (выберите кнопкой ниже или ссылка .mp4)"), lesson?.videoUrl ?: "")
        ),
        extra = { values -> VideoPickerButton { values[6] = it } },
        validate = { v -> if (v[0].isBlank() || v[4].isBlank()) eReq else null },
        onDismiss = onDismiss,
        onSave = { v ->
            onSave { id, cid, order ->
                Lesson(id, cid, order, v[0].trim(), v[2].trim(), v[4].trim(), v[6].trim(),
                    v[1].trim(), v[3].trim(), v[5].trim())
            }
        }
    )
}

/** Telefondan video tanlaydi va ilovaning ichki xotirasiga ko'chiradi — video ilovada qoladi, internet va YouTube kerak emas. */
@Composable
private fun VideoPickerButton(onPicked: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val okMsg = tr("Video ilovaga qo'shildi", "Видео добавлено в приложение")
    val errMsg = tr("Videoni ko'chirib bo'lmadi", "Не удалось скопировать видео")
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        scope.launch {
            val result = withContext(Dispatchers.IO) {
                try {
                    val dir = File(ctx.filesDir, "videos").apply { mkdirs() }
                    val out = File(dir, "video_${System.currentTimeMillis()}.mp4")
                    ctx.contentResolver.openInputStream(uri)?.use { input ->
                        out.outputStream().use { input.copyTo(it) }
                    } ?: return@withContext null
                    Uri.fromFile(out).toString()
                } catch (e: Exception) { null }
            }
            busy = false
            if (result != null) {
                onPicked(result)
                Toast.makeText(ctx, okMsg, Toast.LENGTH_SHORT).show()
            } else {
                Toast.makeText(ctx, errMsg, Toast.LENGTH_LONG).show()
            }
        }
    }
    OutlinedButton(
        onClick = { launcher.launch("video/*") }, enabled = !busy,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(if (busy) tr("Ko'chirilmoqda...", "Копирование...") else tr("📁 Telefondan video tanlash", "📁 Выбрать видео с телефона"),
            color = Purple)
    }
}

@Composable
private fun QuestionFormDialog(
    q: Question?, onDismiss: () -> Unit,
    onSave: ((id: Long, courseId: Long) -> Question) -> Unit
) {
    val eReq = tr("Savol va variantlarni (UZ) to'ldiring.", "Заполните вопрос и варианты (UZ).")
    val eOpts = tr("Kamida 2 ta variant kerak (| bilan ajrating).", "Нужно минимум 2 варианта (разделяйте знаком |).")
    val eRuCount = tr("RU variantlar soni UZ bilan bir xil bo'lsin.", "Число вариантов RU должно совпадать с UZ.")
    val eCorrect = tr("To'g'ri javob raqami variantlar sonidan oshmasin (1 dan boshlab).", "Номер верного ответа должен быть в пределах числа вариантов (с 1).")
    fun parse(s: String) = s.split("|").map { it.trim() }.filter { it.isNotEmpty() }
    FormDialog(
        title = if (q == null) tr("Yangi savol", "Новый вопрос") else tr("Savolni tahrirlash", "Редактирование вопроса"),
        fields = listOf(
            FormField(tr("Savol (UZ)", "Вопрос (UZ)"), q?.text ?: "", multiline = true),
            FormField(tr("Savol (RU, ixtiyoriy)", "Вопрос (RU, необязательно)"), q?.textRu ?: "", multiline = true),
            FormField(tr("Variantlar (UZ) — | bilan ajrating", "Варианты (UZ) — через |"), q?.options ?: ""),
            FormField(tr("Variantlar (RU) — | bilan", "Варианты (RU) — через |"), q?.optionsRu ?: ""),
            FormField(tr("To'g'ri javob raqami (1, 2, 3...)", "Номер верного ответа (1, 2, 3...)"),
                q?.let { "${it.correctIndex + 1}" } ?: "1", number = true)
        ),
        validate = { v ->
            val opts = parse(v[2]); val ru = parse(v[3]); val ci = v[4].trim().toIntOrNull()
            when {
                v[0].isBlank() || v[2].isBlank() -> eReq
                opts.size < 2 -> eOpts
                ru.isNotEmpty() && ru.size != opts.size -> eRuCount
                ci == null || ci !in 1..opts.size -> eCorrect
                else -> null
            }
        },
        onDismiss = onDismiss,
        onSave = { v ->
            onSave { id, cid ->
                Question(id, cid, v[0].trim(), parse(v[2]).joinToString("|"),
                    v[4].trim().toInt() - 1, v[1].trim(), parse(v[3]).joinToString("|"))
            }
        }
    )
}

@Composable
fun AdminUsersScreen(vm: AppViewModel, onBack: () -> Unit) {
    val users by vm.allUsers.collectAsState()
    var toDelete by remember { mutableStateOf<User?>(null) }

    AdminOnly(vm, onBack) {
        Column(Modifier.fillMaxSize()) {
            AppHeader(tr("Foydalanuvchilar", "Пользователи"), onBack = onBack)
            LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(users, key = { it.id }) { u ->
                    WhiteCard {
                        Row(Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 6.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(u.name, fontWeight = FontWeight.SemiBold, color = TextDark)
                                Text(u.login, fontSize = 12.sp, color = TextGrey)
                            }
                            if (u.isAdmin) Pill("ADMIN")
                            else TextButton(onClick = { toDelete = u }) { Text("🗑", fontSize = 18.sp) }
                        }
                    }
                }
            }
        }
    }
    toDelete?.let { u ->
        ConfirmDialog(
            tr("${u.name} va uning barcha ma'lumotlari o'chiriladi. Davom etasizmi?",
                "${u.name} и все его данные будут удалены. Продолжить?"),
            onConfirm = { vm.adminDeleteUser(u); toDelete = null }, onDismiss = { toDelete = null })
    }
}
