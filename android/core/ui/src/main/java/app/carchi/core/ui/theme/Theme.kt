package app.carchi.core.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.carchi.core.domain.model.Level
import app.carchi.core.ui.R

/* ---------------- پالت ---------------- */

val Bg = Color(0xFFF6F7FB)
val Ink = Color(0xFF101828)
val Muted = Color(0xFF667085)
val Line = Color(0xFFE7EAF0)
val Soft = Color(0xFFF2F4F8)

val Brand = Color(0xFF2B59FF)
val BrandDark = Color(0xFF173FB8)
val BrandSoft = Color(0xFFEDF2FF)

val Amber = Color(0xFFFFB020)
val AmberSoft = Color(0xFFFFF7E6)
val AmberInk = Color(0xFFB54708)

val OkColor = Color(0xFF12B76A)
val NearColor = Color(0xFFF79009)
val OverColor = Color(0xFFF04438)

fun Level.color(): Color = when (this) {
    Level.OVER -> OverColor
    Level.NEAR -> NearColor
    Level.OK -> OkColor
}

/* ---------------- فونت ---------------- */

val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
)

private val BaseTypography = Typography()

private val CarchiTypography = BaseTypography.copy(
    displayLarge = BaseTypography.displayLarge.copy(fontFamily = Vazirmatn),
    displayMedium = BaseTypography.displayMedium.copy(fontFamily = Vazirmatn),
    displaySmall = BaseTypography.displaySmall.copy(fontFamily = Vazirmatn),
    headlineLarge = BaseTypography.headlineLarge.copy(fontFamily = Vazirmatn),
    headlineMedium = BaseTypography.headlineMedium.copy(fontFamily = Vazirmatn),
    headlineSmall = BaseTypography.headlineSmall.copy(fontFamily = Vazirmatn),
    titleLarge = BaseTypography.titleLarge.copy(fontFamily = Vazirmatn),
    titleMedium = BaseTypography.titleMedium.copy(fontFamily = Vazirmatn),
    titleSmall = BaseTypography.titleSmall.copy(fontFamily = Vazirmatn),
    bodyLarge = BaseTypography.bodyLarge.copy(fontFamily = Vazirmatn),
    bodyMedium = BaseTypography.bodyMedium.copy(fontFamily = Vazirmatn),
    bodySmall = BaseTypography.bodySmall.copy(fontFamily = Vazirmatn),
    labelLarge = BaseTypography.labelLarge.copy(fontFamily = Vazirmatn),
    labelMedium = BaseTypography.labelMedium.copy(fontFamily = Vazirmatn),
    labelSmall = BaseTypography.labelSmall.copy(fontFamily = Vazirmatn),
)

@Composable
fun CarchiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = lightColorScheme(
            primary = Brand,
            onPrimary = Color.White,
            primaryContainer = BrandSoft,
            onPrimaryContainer = BrandDark,
            secondary = Amber,
            onSecondary = Ink,
            secondaryContainer = AmberSoft,
            onSecondaryContainer = AmberInk,
            background = Bg,
            onBackground = Ink,
            surface = Color.White,
            onSurface = Ink,
            surfaceVariant = Soft,
            onSurfaceVariant = Muted,
            outline = Line,
            outlineVariant = Line,
            error = OverColor,
        ),
        typography = CarchiTypography,
        content = content,
    )
}
