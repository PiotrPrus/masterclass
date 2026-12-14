package app.masterclass.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object C {
    val bg = Color(0xFF0D0E1A)
    val bg2 = Color(0xFF12132A)
    val surface = Color(0xFF181A33)
    val surface2 = Color(0xFF20234A)
    val stroke = Color(0xFF2C3060)
    val text = Color(0xFFECEDFF)
    val textDim = Color(0xFFA3A6D4)
    val textFaint = Color(0xFF6D71A8)
    val primary = Color(0xFF7C5CFF)
    val primary2 = Color(0xFF00D1FF)
    val success = Color(0xFF22C55E)
    val error = Color(0xFFEF4444)
    val warning = Color(0xFFFFB020)
    val gold = Color(0xFFFFC83D)
    val flame = Color(0xFFFF7A1A)
    val pink = Color(0xFFEC4899)
}

fun hex(s: String?, fallback: Color = C.primary): Color = runCatching {
    val h = s!!.removePrefix("#")
    val v = h.toLong(16)
    if (h.length == 6) Color(0xFF000000 or v) else Color(v)
}.getOrDefault(fallback)

private val Sans = FontFamily.Default

val AppTypography = Typography(
    displaySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 34.sp),
    headlineSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 28.sp),
    titleLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 25.sp),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontSize = 16.5.sp, lineHeight = 27.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontSize = 14.5.sp, lineHeight = 22.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontSize = 12.5.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
    labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 0.6.sp),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = C.primary, onPrimary = Color.White,
            secondary = C.primary2, onSecondary = Color.Black,
            background = C.bg, onBackground = C.text,
            surface = C.surface, onSurface = C.text,
            surfaceVariant = C.surface2, onSurfaceVariant = C.textDim,
            outline = C.stroke, error = C.error,
            surfaceContainer = C.surface, surfaceContainerHigh = C.surface2, surfaceContainerHighest = C.surface2,
            surfaceContainerLow = C.bg2, surfaceContainerLowest = C.bg,
        ),
        typography = AppTypography,
        content = content,
    )
}
