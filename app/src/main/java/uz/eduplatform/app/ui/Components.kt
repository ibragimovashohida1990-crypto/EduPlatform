package uz.eduplatform.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import uz.eduplatform.app.data.Course
import uz.eduplatform.app.data.descL
import uz.eduplatform.app.data.nameL
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatDate(ms: Long): String =
    SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(ms))

data class Accent(val bg: Color, val fg: Color)

fun courseAccent(id: Long): Accent = when ((id % 3).toInt()) {
    1 -> Accent(Color(0xFFDCEBFF), Color(0xFF1E64D8))
    2 -> Accent(Color(0xFFFFE0E6), Color(0xFFE0365A))
    else -> Accent(Color(0xFFDDF5E6), Color(0xFF1E9E5A))
}

@Composable
fun IconTile(course: Course, size: Dp = 64.dp) {
    val a = courseAccent(course.id)
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 4)).background(a.bg),
        contentAlignment = Alignment.Center
    ) {
        Text(course.icon, color = a.fg, fontSize = (size.value * 0.34f).sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun LogoBadge(size: Dp) {
    Box(
        Modifier.size(size).clip(RoundedCornerShape(size / 4)).background(Purple),
        contentAlignment = Alignment.Center
    ) { Text("🎓", fontSize = (size.value * 0.5f).sp) }
}

@Composable
fun AppHeader(
    title: String,
    onBack: (() -> Unit)? = null,
    leading: @Composable (() -> Unit)? = null,
    trailing: @Composable (() -> Unit)? = null
) {
    Row(
        Modifier.fillMaxWidth().background(Purple).padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        when {
            onBack != null -> IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Ortga", tint = Color.White)
            }
            leading != null -> Box(Modifier.padding(horizontal = 12.dp)) { leading() }
            else -> Spacer(Modifier.width(12.dp))
        }
        Text(title, Modifier.weight(1f), color = Color.White, fontSize = 19.sp,
            fontWeight = FontWeight.SemiBold, maxLines = 1)
        if (trailing != null) Box(Modifier.padding(end = 12.dp)) { trailing() }
    }
}

@Composable
fun SectionTitle(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, Modifier.weight(1f), fontSize = 19.sp, fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface)
        if (action != null) Text("$action →", color = Purple, fontSize = 13.sp,
            fontWeight = FontWeight.Medium, modifier = Modifier.clickable(onClick = onAction))
    }
}

@Composable
fun WhiteCard(modifier: Modifier = Modifier, onClick: (() -> Unit)? = null, content: @Composable () -> Unit) {
    val m = if (onClick != null) modifier.clickable(onClick = onClick) else modifier
    Card(
        m.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) { content() }
}

@Composable
fun PrimaryButton(text: String, enabled: Boolean = true, onClick: () -> Unit) {
    Button(
        onClick = onClick, enabled = enabled,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(14.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Purple)
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold) }
}

@Composable
fun OutlineButton(text: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().height(52.dp),
        shape = RoundedCornerShape(14.dp),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, Purple)
    ) { Text(text, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = Purple) }
}

@Composable
fun CourseListItem(course: Course, subtitle: String, onClick: () -> Unit) {
    val lang = LocalLang.current
    WhiteCard(onClick = onClick) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTile(course, 68.dp)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(course.nameL(lang), fontSize = 17.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Text(course.descL(lang), fontSize = 13.sp, color = TextGrey, maxLines = 2)
                Spacer(Modifier.height(4.dp))
                Text(subtitle, fontSize = 13.sp, color = Purple, fontWeight = FontWeight.Medium)
            }
            Text("›", fontSize = 28.sp, color = TextGrey)
        }
    }
}

@Composable
fun WaveBackground(modifier: Modifier = Modifier) {
    Canvas(modifier) {
        val w = size.width
        val h = size.height
        val back = Path().apply {
            moveTo(0f, h * 0.30f)
            cubicTo(w * 0.30f, -h * 0.05f, w * 0.65f, h * 0.65f, w, h * 0.15f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(back, PurpleSoft.copy(alpha = 0.55f))
        val front = Path().apply {
            moveTo(0f, h * 0.55f)
            cubicTo(w * 0.35f, h * 0.20f, w * 0.65f, h * 0.90f, w, h * 0.40f)
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(front, Purple)
    }
}

@Composable
fun SplashScreen() {
    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(
            Modifier.align(Alignment.Center).padding(bottom = 100.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            LogoBadge(112.dp)
            Spacer(Modifier.height(18.dp))
            Text("EduPlatform", fontSize = 34.sp, fontWeight = FontWeight.ExtraBold, color = Purple)
            Text(tr("Bilim sari bir qadam oldinda!", "Шаг вперёд к знаниям!"), fontSize = 15.sp, color = Purple)
        }
        WaveBackground(Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(230.dp))
        CircularProgressIndicator(
            Modifier.align(Alignment.BottomCenter).padding(bottom = 48.dp).size(34.dp),
            color = Color.White, strokeWidth = 3.dp
        )
    }
}

@Composable
fun Pill(text: String) {
    Box(Modifier.clip(CircleShape).background(Lavender).padding(horizontal = 12.dp, vertical = 4.dp)) {
        Text(text, color = Purple, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}


// ---------------- Til ----------------
val LocalLang = compositionLocalOf { "uz" }

@Composable
@ReadOnlyComposable
fun tr(uz: String, ru: String): String = if (LocalLang.current == "ru") ru else uz

@Composable
fun LangSwitch(lang: String, onChange: (String) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("uz" to "O'zbekcha", "ru" to "Русский").forEach { (code, label) ->
            FilterChip(
                selected = lang == code, onClick = { onChange(code) }, label = { Text(label) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = Purple, selectedLabelColor = Color.White)
            )
        }
    }
}

@Composable
fun fieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = Color.White, unfocusedContainerColor = Color.White,
    focusedBorderColor = Purple, unfocusedBorderColor = Outline,
    focusedLeadingIconColor = Purple, unfocusedLeadingIconColor = TextGrey
)

// ---------------- Dialoglar ----------------
data class FormField(
    val label: String,
    val initial: String = "",
    val multiline: Boolean = false,
    val number: Boolean = false
)

@Composable
fun FormDialog(
    title: String,
    fields: List<FormField>,
    validate: (List<String>) -> String?,
    onDismiss: () -> Unit,
    onSave: (List<String>) -> Unit,
    extra: (@Composable (MutableList<String>) -> Unit)? = null
) {
    val values = remember { mutableStateListOf<String>().apply { addAll(fields.map { it.initial }) } }
    var error by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text(title, fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                fields.forEachIndexed { i, f ->
                    OutlinedTextField(
                        values[i], { values[i] = it }, label = { Text(f.label) },
                        minLines = if (f.multiline) 4 else 1,
                        keyboardOptions = KeyboardOptions(
                            keyboardType = if (f.number) KeyboardType.Number else KeyboardType.Text),
                        shape = RoundedCornerShape(12.dp), colors = fieldColors(),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                extra?.invoke(values)
                error?.let { Text(it, color = ErrorRed, fontSize = 13.sp) }
            }
        },
        confirmButton = {
            TextButton(onClick = {
                val e = validate(values.toList())
                if (e != null) error = e else onSave(values.toList())
            }) { Text(tr("Saqlash", "Сохранить"), color = Purple, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Bekor qilish", "Отмена"), color = TextGrey) } }
    )
}

@Composable
fun ConfirmDialog(text: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        title = { Text(tr("Tasdiqlang", "Подтвердите"), fontWeight = FontWeight.Bold) },
        text = { Text(text) },
        confirmButton = {
            TextButton(onClick = onConfirm) { Text(tr("O'chirish", "Удалить"), color = ErrorRed, fontWeight = FontWeight.Bold) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(tr("Bekor qilish", "Отмена"), color = TextGrey) } }
    )
}
