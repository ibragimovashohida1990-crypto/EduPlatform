package uz.eduplatform.app.ui

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

val Purple = Color(0xFF5B34C9)
val PurpleDark = Color(0xFF3F1FA3)
val PurpleSoft = Color(0xFF8E6BF0)
val Lavender = Color(0xFFEDE7FF)
val ScreenBg = Color(0xFFF7F4FF)
val TextDark = Color(0xFF1D1B2E)
val TextGrey = Color(0xFF6B6880)
val Outline = Color(0xFFD9D0F5)
val Success = Color(0xFF1E9E5A)
val ErrorRed = Color(0xFFD32F2F)

@Composable
fun EduTheme(content: @Composable () -> Unit) {
    val scheme = lightColorScheme(
        primary = Purple, onPrimary = Color.White,
        primaryContainer = Lavender, onPrimaryContainer = PurpleDark,
        secondary = PurpleSoft, background = ScreenBg, surface = Color.White,
        onSurface = TextDark, onSurfaceVariant = TextGrey, outline = Outline,
        surfaceVariant = Lavender, error = ErrorRed
    )
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Purple.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }
    MaterialTheme(
        colorScheme = scheme,
        shapes = Shapes(
            small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp),
            large = RoundedCornerShape(20.dp)
        ),
        content = content
    )
}
