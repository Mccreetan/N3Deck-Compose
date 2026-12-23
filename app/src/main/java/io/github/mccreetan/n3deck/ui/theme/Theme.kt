package io.github.mccreetan.n3deck.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Hand-tuned dark palette shared by every screen. */
object N3Colors {
    val Bg = Color(0xFF090E16)
    val BgGlow = Color(0xFF0F1C29)
    val Surface = Color(0xFF111A27)
    val SurfaceHigh = Color(0xFF172333)
    val SurfaceRaised = Color(0xFF1D2C3F)
    val TextPrimary = Color(0xFFF4F8FC)
    val TextSecondary = Color(0xFFA8B8CB)
    val TextMuted = Color(0xFF6F8299)
    val Teal = Color(0xFF59E1D0)
    val TealDeep = Color(0xFF17A99B)
    val TealSoft = Color(0xFF133B3B)
    val Amber = Color(0xFFFFB45C)
    val Coral = Color(0xFFFF7A59)
    val Violet = Color(0xFFA78BFA)
    val Blue = Color(0xFF60A5FA)
    val Green = Color(0xFF34D399)
    val Rose = Color(0xFFFF718A)
    val Outline = Color(0xFF263548)
    val OutlineSoft = Color(0xFF1C2A3B)
    val CardTop = Color(0xFF152131)
    val CardBottom = Color(0xFF0F1825)
}

val N3Typography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Black, fontSize = 40.sp, lineHeight = 46.sp, letterSpacing = (-1.2).sp),
    displayMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 34.sp, lineHeight = 40.sp, letterSpacing = (-0.8).sp),
    headlineLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.ExtraBold, fontSize = 29.sp, lineHeight = 36.sp, letterSpacing = (-0.5).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 30.sp, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 21.sp, lineHeight = 27.sp, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 25.sp, letterSpacing = (-0.1).sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 23.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 13.5.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 18.sp),
    labelLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 10.5.sp, lineHeight = 14.sp, letterSpacing = 0.2.sp)
)

val N3Shapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

private val N3ColorScheme = darkColorScheme(
    primary = N3Colors.Teal,
    onPrimary = Color(0xFF032722),
    primaryContainer = N3Colors.TealSoft,
    onPrimaryContainer = Color(0xFFB9FFF5),
    secondary = N3Colors.Amber,
    onSecondary = Color(0xFF3B2100),
    secondaryContainer = Color(0xFF3A2A17),
    onSecondaryContainer = Color(0xFFFFE2BD),
    tertiary = N3Colors.Violet,
    onTertiary = Color(0xFF1E1145),
    background = N3Colors.Bg,
    onBackground = N3Colors.TextPrimary,
    surface = N3Colors.Surface,
    onSurface = N3Colors.TextPrimary,
    surfaceVariant = N3Colors.SurfaceHigh,
    onSurfaceVariant = N3Colors.TextSecondary,
    outline = N3Colors.Outline,
    outlineVariant = N3Colors.OutlineSoft,
    error = N3Colors.Rose,
    onError = Color(0xFF34000A),
    scrim = Color(0xCC000000)
)

@Composable
fun N3DeckTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = N3ColorScheme,
        typography = N3Typography,
        shapes = N3Shapes,
        content = content
    )
}
