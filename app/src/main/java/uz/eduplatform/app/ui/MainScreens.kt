package uz.eduplatform.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.filled.Close
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import uz.eduplatform.app.AppViewModel
import uz.eduplatform.app.data.*

@Composable
fun HomeScreen(
    vm: AppViewModel, onCourse: (Long) -> Unit,
    onAllCourses: () -> Unit, onProfile: () -> Unit
) {
    val lang = LocalLang.current
    val user by vm.user.collectAsState()
    val courses by vm.courses.collectAsState()
    val lessons by vm.allLessons.collectAsState()
    val done by vm.completed.collectAsState()
    val results by vm.results.collectAsState()
    val side = Modifier.padding(horizontal = 16.dp)

    Column(Modifier.fillMaxSize()) {
        AppHeader("EduPlatform",
            leading = { Icon(Icons.Default.Menu, null, tint = Color.White) },
            trailing = { Icon(Icons.Default.Notifications, null, tint = Color.White) })
        LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp),
            contentPadding = PaddingValues(bottom = 16.dp)) {
            item {
                Row(
                    Modifier.fillMaxWidth().background(Lavender).padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(tr("Assalomu alaykum,", "Здравствуйте,"), fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold, color = TextDark)
                        Text("${user?.name ?: ""}! 👋", fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Purple)
                        Spacer(Modifier.height(6.dp))
                        Text(tr("Bugun nimani o'rganamiz?", "Что изучим сегодня?"), fontSize = 14.sp, color = TextGrey)
                    }
                    Text("📚", fontSize = 56.sp)
                }
            }
            item { Box(side) { SectionTitle(tr("So'nggi faollik", "Последняя активность"), tr("Barchasi", "Все"), onProfile) } }
            item {
                Box(side) {
                    WhiteCard {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(40.dp).clip(CircleShape).background(Lavender),
                                contentAlignment = Alignment.Center) {
                                Text("✓", color = Purple, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                val last = results.firstOrNull()
                                if (last != null) {
                                    val t = courses.firstOrNull { it.id == last.courseId }?.nameL(lang) ?: ""
                                    Text(tr("$t testi: ${last.score}/${last.total}", "Тест «$t»: ${last.score}/${last.total}"),
                                        fontWeight = FontWeight.SemiBold, color = TextDark)
                                    Text(formatDate(last.date), fontSize = 12.sp, color = TextGrey)
                                } else {
                                    Text(tr("O'tilgan darslar: ${done.size} / ${lessons.size}",
                                        "Пройдено уроков: ${done.size} / ${lessons.size}"),
                                        fontWeight = FontWeight.SemiBold, color = TextDark)
                                    Text(tr("Birinchi kursni boshlang!", "Начните первый курс!"), fontSize = 12.sp, color = TextGrey)
                                }
                            }
                        }
                    }
                }
            }
            item { Box(side) { SectionTitle(tr("Kurslar", "Курсы"), tr("Barchasi", "Все"), onAllCourses) } }
            item {
                LazyRow(contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(courses) { c ->
                        Column(Modifier.width(96.dp).clickable { onCourse(c.id) },
                            horizontalAlignment = Alignment.CenterHorizontally) {
                            IconTile(c, 92.dp)
                            Spacer(Modifier.height(6.dp))
                            Text(c.nameL(lang), fontSize = 12.sp, maxLines = 2, textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Medium, color = TextDark)
                        }
                    }
                }
            }
            item {
                Box(side) {
                    WhiteCard {
                        Column(Modifier.padding(16.dp)) {
                            Text(tr("Umumiy progress", "Общий прогресс"), fontWeight = FontWeight.SemiBold, color = TextDark)
                            Spacer(Modifier.height(8.dp))
                            LinearProgressIndicator(
                                progress = { if (lessons.isEmpty()) 0f else done.size.toFloat() / lessons.size },
                                modifier = Modifier.fillMaxWidth().height(8.dp).clip(CircleShape),
                                color = Purple, trackColor = Lavender)
                            Spacer(Modifier.height(6.dp))
                            Text(tr("${done.size} / ${lessons.size} dars o'tildi", "Пройдено ${done.size} / ${lessons.size} уроков"),
                                fontSize = 12.sp, color = TextGrey)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun courseSubtitle(courseId: Long, vm: AppViewModel): String {
    val lessons by vm.allLessons.collectAsState()
    val done by vm.completed.collectAsState()
    val ids = lessons.filter { it.courseId == courseId }.map { it.id }
    return tr("${ids.size} dars · ${ids.count { it in done }} o'tildi",
        "${ids.size} ур. · пройдено ${ids.count { it in done }}")
}

private fun norm(s: String) = s.lowercase()
    .replace("ʻ", "'").replace("ʼ", "'").replace("’", "'").replace("‘", "'").replace("`", "'")

@Composable
fun CoursesScreen(vm: AppViewModel, onCourse: (Long) -> Unit, onLesson: (Long) -> Unit) {
    val lang = LocalLang.current
    val courses by vm.courses.collectAsState()
    val lessons by vm.allLessons.collectAsState()
    var searching by rememberSaveable { mutableStateOf(false) }
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }

    val q = norm(query.trim())
    val foundCourses = if (q.isEmpty()) courses else courses.filter {
        norm("${it.title} ${it.titleRu} ${it.description} ${it.descriptionRu}").contains(q)
    }
    val foundLessons = if (q.isEmpty()) emptyList() else lessons.filter {
        norm("${it.title} ${it.titleRu} ${it.summary} ${it.summaryRu} ${it.content} ${it.contentRu}").contains(q)
    }

    Column(Modifier.fillMaxSize()) {
        AppHeader(tr("Kurslar", "Курсы"), trailing = {
            IconButton(onClick = { searching = !searching; if (!searching) query = "" }) {
                Icon(if (searching) Icons.Default.Close else Icons.Default.Search, null, tint = Color.White)
            }
        })
        if (searching) {
            OutlinedTextField(
                query, { query = it },
                Modifier.fillMaxWidth().padding(12.dp).focusRequester(focus),
                singleLine = true,
                placeholder = { Text(tr("Kurs yoki dars qidirish...", "Поиск курса или урока...")) },
                leadingIcon = { Icon(Icons.Default.Search, null) },
                shape = RoundedCornerShape(14.dp), colors = fieldColors()
            )
            LaunchedEffect(Unit) { focus.requestFocus() }
        }
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (courses.isEmpty()) item { Text(tr("Kurslar yuklanmoqda...", "Курсы загружаются..."), color = TextGrey) }
            if (q.isNotEmpty() && foundCourses.isEmpty() && foundLessons.isEmpty())
                item { Text(tr("Hech narsa topilmadi.", "Ничего не найдено."), color = TextGrey) }
            if (q.isNotEmpty() && foundCourses.isNotEmpty())
                item { SectionTitle(tr("Kurslar (${foundCourses.size})", "Курсы (${foundCourses.size})")) }
            items(foundCourses, key = { "c${it.id}" }) { c ->
                CourseListItem(c, courseSubtitle(c.id, vm)) { onCourse(c.id) }
            }
            if (foundLessons.isNotEmpty()) {
                item { SectionTitle(tr("Darslar (${foundLessons.size})", "Уроки (${foundLessons.size})")) }
                items(foundLessons, key = { "l${it.id}" }) { l ->
                    val cname = courses.firstOrNull { it.id == l.courseId }?.nameL(lang) ?: ""
                    WhiteCard(onClick = { onLesson(l.id) }) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(l.nameL(lang), fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = TextDark)
                                Text(cname + " · " + l.sumL(lang), fontSize = 12.sp, color = TextGrey, maxLines = 1)
                            }
                            Text("›", fontSize = 26.sp, color = TextGrey)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TestsScreen(vm: AppViewModel, onTest: (Long) -> Unit, onBack: () -> Unit) {
    val lang = LocalLang.current
    val courses by vm.courses.collectAsState()
    val results by vm.results.collectAsState()
    Column(Modifier.fillMaxSize()) {
        AppHeader(tr("Testlar", "Тесты"), onBack = onBack)
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(courses) { c ->
                val mine = results.filter { it.courseId == c.id }
                val best = mine.maxByOrNull { it.score }
                WhiteCard(onClick = { onTest(c.id) }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconTile(c, 56.dp)
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(c.nameL(lang), fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Text(
                                if (best == null) tr("Hali topshirilmagan", "Ещё не пройден")
                                else tr("Eng yaxshi: ${best.score}/${best.total} · ${mine.size} urinish",
                                    "Лучший: ${best.score}/${best.total} · попыток: ${mine.size}"),
                                fontSize = 13.sp, color = TextGrey)
                        }
                        FilledTonalButton(onClick = { onTest(c.id) },
                            colors = ButtonDefaults.filledTonalButtonColors(containerColor = Lavender, contentColor = Purple)) {
                            Text(tr("Boshlash", "Начать"))
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CourseDetailScreen(
    vm: AppViewModel, courseId: Long,
    onLesson: (Long) -> Unit, onTest: (Long) -> Unit, onBack: () -> Unit
) {
    val lang = LocalLang.current
    val courses by vm.courses.collectAsState()
    val course = courses.firstOrNull { it.id == courseId }
    val lessons by vm.lessons(courseId).collectAsState(initial = emptyList())
    val done by vm.completed.collectAsState()

    Column(Modifier.fillMaxSize()) {
        AppHeader(course?.nameL(lang) ?: tr("Kurs", "Курс"), onBack = onBack)
        LazyColumn(Modifier.weight(1f), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                course?.let { c ->
                    WhiteCard {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            IconTile(c, 64.dp)
                            Spacer(Modifier.width(14.dp))
                            Text(c.descL(lang), fontSize = 14.sp, color = TextDark)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                SectionTitle(tr("Darslar ketma-ketligi", "Последовательность уроков"))
            }
            items(lessons) { l ->
                val isDone = l.id in done
                WhiteCard(onClick = { onLesson(l.id) }) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(38.dp).clip(CircleShape).background(if (isDone) Purple else Lavender),
                            contentAlignment = Alignment.Center) {
                            Text(if (isDone) "✓" else "${l.orderNo}",
                                color = if (isDone) Color.White else Purple, fontWeight = FontWeight.Bold)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(l.nameL(lang), fontWeight = FontWeight.SemiBold, fontSize = 16.sp, color = TextDark)
                            Text(l.sumL(lang), fontSize = 13.sp, color = TextGrey)
                        }
                        Text("›", fontSize = 26.sp, color = TextGrey)
                    }
                }
            }
        }
        Box(Modifier.fillMaxWidth().background(Color.White).padding(16.dp)) {
            PrimaryButton(tr("Testni boshlash", "Начать тест")) { onTest(courseId) }
        }
    }
}
