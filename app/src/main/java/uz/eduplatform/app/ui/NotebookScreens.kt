package uz.eduplatform.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.eduplatform.app.AppViewModel
import uz.eduplatform.app.data.Note

private val PaperColor = Color(0xFFFFFDF2)
private val PaperLine = Color(0xFFB9D3F0)
private val PaperMargin = Color(0xFFE57373)
private val PaperHole = Color(0xFFD7D0EE)
private val InkColor = Color(0xFF1B2A4A)
private val LineH = 32.dp

/** Chiziqli daftar varag'i: ko'k chiziqlar, qizil maydon va chap tomonda xalqalar. */
@Composable
fun PaperBox(modifier: Modifier = Modifier, lineH: Dp = LineH, content: @Composable BoxScope.() -> Unit) {
    Box(
        modifier.background(PaperColor).drawBehind {
            val lh = lineH.toPx()
            var y = lh
            while (y < size.height) {
                drawLine(PaperLine, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                y += lh
            }
            drawLine(PaperMargin, Offset(44.dp.toPx(), 0f), Offset(44.dp.toPx(), size.height), 1.5.dp.toPx())
            var cy = lh / 2
            while (cy < size.height) {
                drawCircle(PaperHole, 6.dp.toPx(), Offset(16.dp.toPx(), cy))
                cy += lh * 2
            }
        },
        content = content
    )
}

private fun typeLabelUz(t: String) = when (t) { "word" -> "So'zlar"; "exercise" -> "Mashqlar"; else -> "Matnlar" }
private fun typeLabelRu(t: String) = when (t) { "word" -> "Слова"; "exercise" -> "Упражнения"; else -> "Тексты" }

@Composable
fun NotebookScreen(vm: AppViewModel, onOpen: (Long, String) -> Unit) {
    val notes by vm.notes.collectAsState()
    var type by rememberSaveable { mutableStateOf("word") }
    val types = listOf("word", "text", "exercise")
    val shown = notes.filter { it.type == type }

    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            AppHeader(tr("Daftar", "Тетрадь"))
            Row(Modifier.fillMaxWidth().background(Color.White).padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                types.forEach { t ->
                    FilterChip(
                        selected = type == t, onClick = { type = t },
                        label = { Text(tr(typeLabelUz(t), typeLabelRu(t)) + " (${notes.count { it.type == t }})") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Purple, selectedLabelColor = Color.White)
                    )
                }
            }
            if (shown.isEmpty()) {
                PaperBox(Modifier.fillMaxSize()) {
                    Text(
                        tr("Bu yerda hali yozuv yo'q.\n«+ Yangi sahifa» tugmasini bosib yozishni boshlang.",
                            "Здесь пока нет записей.\nНажмите «+ Новая страница» и начните писать."),
                        Modifier.padding(start = 56.dp, top = 40.dp, end = 16.dp), color = InkColor.copy(alpha = 0.6f),
                        fontSize = 17.sp, lineHeight = 32.sp)
                }
            } else {
                LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 90.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(shown, key = { it.id }) { n ->
                        PaperBox(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                            .clickable { onOpen(n.id, n.type) }) {
                            Column(Modifier.padding(start = 56.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)) {
                                Text(n.title.ifBlank { tr("Nomsiz", "Без названия") }, fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold, color = InkColor, maxLines = 1)
                                Text(n.content, fontSize = 15.sp, color = InkColor.copy(alpha = 0.8f), maxLines = 2)
                                Spacer(Modifier.height(2.dp))
                                Text(formatDate(n.updatedAt), fontSize = 11.sp, color = TextGrey)
                            }
                        }
                    }
                }
            }
        }
        ExtendedFloatingActionButton(
            onClick = { onOpen(0L, type) },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
            containerColor = Purple, contentColor = Color.White
        ) { Text(tr("+ Yangi sahifa", "+ Новая страница"), fontWeight = FontWeight.SemiBold) }
    }
}

@Composable
fun NoteEditorScreen(vm: AppViewModel, noteId: Long, type: String, onBack: () -> Unit) {
    var title by remember { mutableStateOf("") }
    var content by remember { mutableStateOf("") }
    var created by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var confirmDelete by remember { mutableStateOf(false) }

    LaunchedEffect(noteId) {
        if (noteId > 0) vm.note(noteId)?.let {
            title = it.title; content = it.content; created = it.createdAt
        }
    }

    fun saveAndExit() {
        if (title.isNotBlank() || content.isNotBlank()) {
            val now = System.currentTimeMillis()
            vm.saveNote(Note(id = noteId, userId = 0, type = type, title = title.trim(),
                content = content, createdAt = created, updatedAt = now))
        }
        onBack()
    }
    BackHandler { saveAndExit() }

    val lineSp = with(LocalDensity.current) { LineH.toSp() }
    val base = TextStyle(
        fontSize = 18.sp, lineHeight = lineSp, color = InkColor,
        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Bottom, LineHeightStyle.Trim.None)
    )
    val hintTitle = when (type) {
        "word" -> tr("Yangi so'z", "Новое слово")
        "exercise" -> tr("Mashq nomi", "Название упражнения")
        else -> tr("Sarlavha", "Заголовок")
    }
    val hintBody = when (type) {
        "word" -> tr("Tarjimasi, misol gap...", "Перевод, пример предложения...")
        "exercise" -> tr("Mashq va javoblaringizni yozing...", "Запишите упражнение и свои ответы...")
        else -> tr("Matnni shu yerga yozing...", "Пишите текст здесь...")
    }

    Column(Modifier.fillMaxSize()) {
        AppHeader(tr(typeLabelUz(type), typeLabelRu(type)), onBack = { saveAndExit() }, trailing = {
            Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                if (noteId > 0) Text("🗑", fontSize = 20.sp, modifier = Modifier.clickable { confirmDelete = true })
                Text(tr("Saqlash", "Сохранить"), color = Color.White, fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { saveAndExit() })
            }
        })
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            PaperBox(Modifier.fillMaxWidth().defaultMinSize(minHeight = 640.dp)) {
                Column(Modifier.fillMaxWidth().padding(start = 56.dp, end = 12.dp)) {
                    BasicTextField(
                        title, { title = it }, singleLine = true,
                        textStyle = base.copy(fontWeight = FontWeight.Bold),
                        cursorBrush = SolidColor(Purple), modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            Box { if (title.isEmpty()) Text(hintTitle, style = base.copy(fontWeight = FontWeight.Bold,
                                color = InkColor.copy(alpha = 0.35f))); inner() }
                        })
                    BasicTextField(
                        content, { content = it }, textStyle = base,
                        cursorBrush = SolidColor(Purple), modifier = Modifier.fillMaxWidth(),
                        decorationBox = { inner ->
                            Box { if (content.isEmpty()) Text(hintBody, style = base.copy(color = InkColor.copy(alpha = 0.35f))); inner() }
                        })
                }
            }
        }
    }

    if (confirmDelete) ConfirmDialog(
        text = tr("Bu sahifa o'chirilsinmi?", "Удалить эту страницу?"),
        onConfirm = { vm.deleteNote(noteId); confirmDelete = false; onBack() },
        onDismiss = { confirmDelete = false })
}
