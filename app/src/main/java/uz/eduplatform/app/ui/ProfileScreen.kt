package uz.eduplatform.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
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
import uz.eduplatform.app.AppViewModel
import uz.eduplatform.app.data.nameL
import uz.eduplatform.app.data.nameL as lessonName

@Composable
private fun StatCard(modifier: Modifier, icon: String, value: String, label: String) {
    WhiteCard(modifier) {
        Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(icon, fontSize = 22.sp)
            Text(value, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = Purple)
            Text(label, fontSize = 12.sp, color = TextGrey, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun MenuRow(text: String, color: Color = TextDark, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 16.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(text, Modifier.weight(1f), fontSize = 16.sp, color = color, fontWeight = FontWeight.Medium)
        Text("›", fontSize = 24.sp, color = TextGrey)
    }
}

@Composable
fun ProfileScreen(
    vm: AppViewModel, onCourses: () -> Unit, onTests: () -> Unit,
    onAdmin: () -> Unit, onLogout: () -> Unit
) {
    val lang = LocalLang.current
    val user by vm.user.collectAsState()
    val courses by vm.courses.collectAsState()
    val lessons by vm.allLessons.collectAsState()
    val done by vm.completed.collectAsState()
    val results by vm.results.collectAsState()

    Column(Modifier.fillMaxSize()) {
        AppHeader(tr("Profil", "Профиль"), trailing = { Icon(Icons.Default.Settings, null, tint = Color.White) })
        LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                WhiteCard {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(60.dp).clip(CircleShape).background(Lavender),
                            contentAlignment = Alignment.Center) {
                            Text(user?.name?.firstOrNull()?.uppercase() ?: "?", fontSize = 26.sp,
                                fontWeight = FontWeight.Bold, color = Purple)
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(user?.name ?: "", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Text(user?.login ?: "", fontSize = 13.sp, color = TextGrey)
                        }
                        if (user?.isAdmin == true) Pill("ADMIN")
                    }
                }
            }
            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    StatCard(Modifier.weight(1f), "📖", "${done.size} / ${lessons.size}", tr("O'tilgan darslar", "Пройдено уроков"))
                    StatCard(Modifier.weight(1f), "✅", "${results.size}", tr("Yakunlangan testlar", "Пройдено тестов"))
                }
            }
            item {
                WhiteCard {
                    Column(Modifier.padding(16.dp)) {
                        Text(tr("Til / Язык", "Язык / Til"), fontWeight = FontWeight.SemiBold, color = TextDark)
                        Spacer(Modifier.height(8.dp))
                        LangSwitch(lang) { vm.setLang(it) }
                    }
                }
            }
            item {
                WhiteCard {
                    Column {
                        MenuRow(tr("Mening kurslarim", "Мои курсы"), onClick = onCourses)
                        HorizontalDivider(color = Lavender)
                        MenuRow(tr("Testlar", "Тесты"), onClick = onTests)
                        if (user?.isAdmin == true) {
                            HorizontalDivider(color = Lavender)
                            MenuRow(tr("Admin panel", "Панель администратора"), color = Purple, onClick = onAdmin)
                        }
                        HorizontalDivider(color = Lavender)
                        MenuRow(tr("Chiqish", "Выйти"), color = ErrorRed, onClick = onLogout)
                    }
                }
            }
            item { Text(tr("Test natijalari", "Результаты тестов"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark) }
            if (results.isEmpty()) item { Text(tr("Hali test topshirilmagan.", "Тесты ещё не пройдены."), color = TextGrey) }
            items(results.take(10)) { r ->
                val c = courses.firstOrNull { it.id == r.courseId }
                WhiteCard {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(c?.nameL(lang) ?: "", fontWeight = FontWeight.SemiBold, color = TextDark)
                            Text(formatDate(r.date), fontSize = 12.sp, color = TextGrey)
                        }
                        Pill("${r.score}/${r.total}")
                    }
                }
            }
            item { Text(tr("O'tilgan darslar", "Пройденные уроки"), fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark) }
            val doneLessons = lessons.filter { it.id in done }
            if (doneLessons.isEmpty()) item { Text(tr("Hali dars o'tilmagan.", "Уроки ещё не пройдены."), color = TextGrey) }
            items(doneLessons) { l ->
                val c = courses.firstOrNull { it.id == l.courseId }?.nameL(lang) ?: ""
                Text("✓  $c — ${l.lessonName(lang)}", color = TextDark, fontSize = 15.sp)
            }
        }
    }
}
