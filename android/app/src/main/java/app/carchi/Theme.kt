package app.carchi

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

/* ---------------- پالت ---------------- */

internal val Bg = Color(0xFFF6F7FB)
internal val Ink = Color(0xFF101828)
internal val Muted = Color(0xFF667085)
internal val Line = Color(0xFFE7EAF0)
internal val Soft = Color(0xFFF2F4F8)

internal val Brand = Color(0xFF2B59FF)
internal val BrandDark = Color(0xFF173FB8)
internal val BrandSoft = Color(0xFFEDF2FF)

internal val Amber = Color(0xFFFFB020)
internal val AmberSoft = Color(0xFFFFF7E6)
internal val AmberInk = Color(0xFFB54708)

internal val OkColor = Color(0xFF12B76A)
internal val NearColor = Color(0xFFF79009)
internal val OverColor = Color(0xFFF04438)

/* ---------------- فونت ---------------- */

/** وزیرمتن ۴۰۰/۵۰۰/۷۰۰ داخل اپ؛ بدون دانلود زمان اجرا. */
internal val Vazirmatn = FontFamily(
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
