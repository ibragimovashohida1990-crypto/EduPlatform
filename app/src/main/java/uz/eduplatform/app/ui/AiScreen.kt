package uz.eduplatform.app.ui

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.eduplatform.app.AppViewModel

@Composable
fun AiScreen(vm: AppViewModel) {
    val chat by vm.chat.collectAsState()
    val loading by vm.aiLoading.collectAsState()
    val key by vm.apiKey.collectAsState()
    var input by remember { mutableStateOf("") }
    var showKeyDialog by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val ctx = LocalContext.current
    val savedMsg = tr("Daftarga saqlandi", "Сохранено в тетрадь")

    LaunchedEffect(chat.size, loading) {
        val last = chat.size + (if (loading) 1 else 0)
        if (last > 0) listState.animateScrollToItem(last)
    }

    val suggestions = listOf(
        tr("Kasrlarni tushuntir", "Объясни дроби"),
        tr("Kotlin'da val va var farqi nima?", "В чём разница между val и var в Kotlin?"),
        tr("Present Simple uchun 3 ta mashq ber", "Дай 3 упражнения на Present Simple"),
        tr("Nyutonning 2-qonunini tushuntir", "Объясни второй закон Ньютона")
    )

    Column(Modifier.fillMaxSize()) {
        AppHeader(tr("AI ustoz", "ИИ-репетитор"), trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("🗑", fontSize = 20.sp, modifier = Modifier.clickable { vm.clearChat() })
                if (!vm.aiBuiltIn) Text("🔑", fontSize = 20.sp, modifier = Modifier.clickable { showKeyDialog = true })
            }
        })

        if (!vm.aiBuiltIn && key.isBlank()) {
            Box(Modifier.padding(12.dp)) {
                WhiteCard(onClick = { showKeyDialog = true }) {
                    Column(Modifier.padding(14.dp)) {
                        Text(tr("API kalit kerak", "Нужен API-ключ"), fontWeight = FontWeight.Bold, color = ErrorRed)
                        Text(tr("AI ustoz ishlashi uchun Groq API kalitini kiriting (bu yerni bosing).",
                            "Чтобы ИИ-репетитор заработал, введите API-ключ Groq (нажмите здесь)."),
                            fontSize = 13.sp, color = TextGrey)
                    }
                }
            }
        }

        LazyColumn(
            Modifier.weight(1f), state = listState,
            contentPadding = PaddingValues(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (chat.isEmpty()) {
                item {
                    WhiteCard {
                        Column(Modifier.padding(16.dp)) {
                            Text("🤖  " + tr("Salom! Men AI ustozingizman.", "Привет! Я ваш ИИ-репетитор."),
                                fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Spacer(Modifier.height(4.dp))
                            Text(tr("Istalgan mavzu bo'yicha savol bering: tushuntiraman, mashq tuzaman, javobingizni tekshiraman.",
                                "Задайте вопрос по любой теме: объясню, составлю упражнения, проверю ваш ответ."),
                                color = TextGrey, fontSize = 14.sp)
                        }
                    }
                }
                items(suggestions.size) { i ->
                    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Lavender)
                        .clickable { vm.sendToAi(suggestions[i]) }.padding(12.dp)) {
                        Text(suggestions[i], color = Purple, fontWeight = FontWeight.Medium)
                    }
                }
            }
            items(chat.size) { i ->
                val m = chat[i]
                val isUser = m.role == "user"
                Row(Modifier.fillMaxWidth(),
                    horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start) {
                    Column(
                        Modifier.widthIn(max = 310.dp).clip(RoundedCornerShape(18.dp))
                            .background(when { isUser -> Purple; m.isError -> Color(0xFFFFEBEE); else -> Color.White })
                            .padding(12.dp)
                    ) {
                        Text(m.text, fontSize = 15.sp, lineHeight = 22.sp,
                            color = when { isUser -> Color.White; m.isError -> ErrorRed; else -> TextDark })
                        if (!isUser && !m.isError) {
                            val question = chat.take(i).lastOrNull { it.role == "user" }?.text ?: ""
                            Spacer(Modifier.height(6.dp))
                            Text(tr("📓 Daftarga saqlash", "📓 Сохранить в тетрадь"), color = Purple,
                                fontSize = 12.sp, fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.clickable {
                                    vm.quickNote("text", question, m.text)
                                    Toast.makeText(ctx, savedMsg, Toast.LENGTH_SHORT).show()
                                })
                        }
                    }
                }
            }
            if (loading) item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Start) {
                    Row(Modifier.clip(RoundedCornerShape(18.dp)).background(Color.White).padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp), color = Purple, strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text(tr("O'ylayapman...", "Думаю..."), color = TextGrey, fontSize = 14.sp)
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth().background(Color.White).padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                input, { input = it }, Modifier.weight(1f),
                placeholder = { Text(tr("Savol yozing...", "Напишите вопрос...")) },
                maxLines = 4, shape = RoundedCornerShape(24.dp), colors = fieldColors()
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = { vm.sendToAi(input); input = "" },
                enabled = input.isNotBlank() && !loading,
                shape = CircleShape, contentPadding = PaddingValues(0.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Purple),
                modifier = Modifier.size(52.dp)
            ) { Text("➤", fontSize = 20.sp) }
        }
    }

    if (showKeyDialog) {
        var text by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showKeyDialog = false },
            containerColor = Color.White,
            title = { Text(tr("Groq API kaliti", "API-ключ Groq"), fontWeight = FontWeight.Bold) },
            text = {
                Column {
                    Text(tr("Kalit (gsk_...) shu qurilmada saqlanadi. Uni console.groq.com/keys saytidan tekin olishingiz mumkin.",
                        "Ключ (gsk_...) хранится на этом устройстве. Бесплатно получить его можно на console.groq.com/keys."),
                        fontSize = 13.sp, color = TextGrey)
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(text, { text = it }, singleLine = true, label = { Text("gsk_...") },
                        shape = RoundedCornerShape(12.dp), colors = fieldColors(), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = { vm.setApiKey(text); showKeyDialog = false }) {
                    Text(tr("Saqlash", "Сохранить"), color = Purple, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showKeyDialog = false }) { Text(tr("Bekor qilish", "Отмена"), color = TextGrey) }
            }
        )
    }
}
