package com.example.exomotion.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.exomotion.R
import com.example.exomotion.model.ThemeMode

val InterFontFamily = FontFamily(
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
    Font(R.font.inter_extrabold, FontWeight.ExtraBold),
)

val JetBrainsMonoFontFamily = FontFamily(
    Font(R.font.jetbrains_mono_regular, FontWeight.Normal),
    Font(R.font.jetbrains_mono_semibold, FontWeight.SemiBold),
)

val LoraFontFamily = FontFamily(
    Font(R.font.lora_variable, FontWeight.Normal),
)

@Immutable
data class ExoPalette(
    val isLight: Boolean,
    val panelAlt: Color,
    val stage: Color,
    val viewport: Color,
    val tracks: Color,
    val mint: Color,
    val ink: Color,
    val badgeTry: Color,
    val camera: Color,
    val outer: Color,
    val canvas: Color,
    val panel: Color,
    val header: Color,
    val card: Color,
    val cardHover: Color,
    val surface: Color,
    val surfaceHover: Color,
    val navActiveBg: Color,
    val border: Color,
    val borderDashed: Color,
    val inputBg: Color,
    val accent: Color,
    val accentDark: Color,
    val accentSoft: Color,
    val accentText: Color,
    val segmentedActiveBg: Color,
    val toggleOn: Color,
    val uploadBg: Color,
    val uploadFg: Color,
    val startedLavender: Color,
    val startedLavenderDesc: Color,
    val startedIce: Color,
    val startedIceDesc: Color,
    val startedArrowBg: Color,
    val text: Color,
    val textMuted: Color,
    val textDim: Color,
    val badgeNewBg: Color,
    val badgeNewFg: Color,
    val danger: Color,
    val dangerSoft: Color,
    val folderIcon: Color,
    val marker: Color,
    val officialGreen: Color,
    val officialBg: Color,
)

val DarkExoPalette = ExoPalette(
    isLight = false,
    panelAlt = Color(24, 21, 36),
    stage = Color(13, 11, 20),
    viewport = Color(21, 18, 32),
    tracks = Color(26, 23, 38),
    mint = Color(255, 107, 138),        // EmoMotion signature Coral-Rose
    ink = Color(20, 11, 20),
    badgeTry = Color(167, 139, 250),    // Soft Violet highlight
    camera = Color(255, 92, 138),
    outer = Color(17, 15, 26),
    canvas = Color(20, 18, 30),
    panel = Color(26, 24, 38),
    header = Color(32, 29, 46),
    card = Color(39, 35, 56),
    cardHover = Color(48, 43, 68),
    surface = Color(42, 38, 60),
    surfaceHover = Color(52, 47, 74),
    navActiveBg = Color(54, 36, 58),
    border = Color(50, 45, 70),
    borderDashed = Color(76, 67, 105),
    inputBg = Color(18, 16, 28),
    accent = Color(255, 107, 138),
    accentDark = Color(167, 139, 250),
    accentSoft = Color(255, 107, 138, 42),
    accentText = Color(20, 11, 20),
    segmentedActiveBg = Color(18, 16, 28),
    toggleOn = Color(255, 107, 138),
    uploadBg = Color(46, 36, 68),
    uploadFg = Color(240, 236, 255),
    startedLavender = Color(42, 32, 62),
    startedLavenderDesc = Color(196, 184, 226),
    startedIce = Color(46, 28, 46),
    startedIceDesc = Color(224, 188, 212),
    startedArrowBg = Color(86, 66, 110),
    text = Color(244, 241, 250),
    textMuted = Color(158, 150, 180),
    textDim = Color(118, 110, 142),
    badgeNewBg = Color(255, 173, 102),
    badgeNewFg = Color(24, 16, 24),
    danger = Color(255, 92, 112),
    dangerSoft = Color(255, 92, 112, 41),
    folderIcon = Color(255, 173, 102),
    marker = Color(167, 139, 250),
    officialGreen = Color(255, 107, 138),
    officialBg = Color(45, 27, 46),
)

val LightExoPalette = ExoPalette(
    isLight = true,
    panelAlt = Color(243, 240, 249),
    stage = Color(255, 255, 255),
    viewport = Color(235, 231, 244),
    tracks = Color(247, 244, 252),
    mint = Color(255, 92, 130),         // Vibrant Coral-Rose
    ink = Color(26, 12, 22),
    badgeTry = Color(124, 92, 255),
    camera = Color(224, 62, 110),
    outer = Color(246, 244, 250),
    canvas = Color(246, 244, 250),
    panel = Color(255, 255, 255),
    header = Color(255, 255, 255),
    card = Color(255, 255, 255),
    cardHover = Color(250, 248, 253),
    surface = Color(240, 236, 247),
    surfaceHover = Color(230, 225, 242),
    navActiveBg = Color(252, 232, 240),
    border = Color(229, 224, 240),
    borderDashed = Color(204, 195, 220),
    inputBg = Color(246, 243, 252),
    accent = Color(200, 30, 86),        // High-contrast Berry-Rose on light
    accentDark = Color(124, 92, 255),
    accentSoft = Color(255, 92, 130, 34),
    accentText = Color(255, 255, 255),
    segmentedActiveBg = Color(32, 24, 46),
    toggleOn = Color(200, 30, 86),
    uploadBg = Color(237, 232, 254),
    uploadFg = Color(32, 24, 46),
    startedLavender = Color(239, 233, 255),
    startedLavenderDesc = Color(72, 64, 98),
    startedIce = Color(255, 234, 240),
    startedIceDesc = Color(98, 58, 76),
    startedArrowBg = Color(124, 92, 160),
    text = Color(28, 22, 38),
    textMuted = Color(108, 98, 128),
    textDim = Color(152, 144, 172),
    badgeNewBg = Color(255, 173, 102),
    badgeNewFg = Color(32, 20, 28),
    danger = Color(217, 46, 74),
    dangerSoft = Color(253, 234, 239),
    folderIcon = Color(240, 152, 62),
    marker = Color(124, 92, 255),
    officialGreen = Color(200, 30, 86),
    officialBg = Color(255, 239, 244),
)

val LocalExoPalette = staticCompositionLocalOf { DarkExoPalette }

val ExoMotionTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
    ),
    titleLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = InterFontFamily,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = JetBrainsMonoFontFamily,
        fontWeight = FontWeight.Normal,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

val ExoMotionShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(24.dp),
)

@Composable
fun ExoMotionTheme(
    themeMode: ThemeMode = ThemeMode.Dark,
    content: @Composable () -> Unit,
) {
    val isDark = when (themeMode) {
        ThemeMode.Dark -> true
        ThemeMode.Light -> false
        ThemeMode.System -> isSystemInDarkTheme()
    }
    val palette = if (isDark) DarkExoPalette else LightExoPalette
    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.accent,
            onPrimary = palette.accentText,
            secondary = palette.accentDark,
            onSecondary = palette.ink,
            background = palette.outer,
            onBackground = palette.text,
            surface = palette.panel,
            onSurface = palette.text,
            surfaceVariant = palette.surface,
            onSurfaceVariant = palette.textMuted,
            outline = palette.border,
            error = palette.danger,
            onError = palette.ink,
        )
    } else {
        lightColorScheme(
            primary = palette.accent,
            onPrimary = Color.White,
            secondary = palette.accentDark,
            onSecondary = palette.ink,
            background = palette.outer,
            onBackground = palette.text,
            surface = palette.panel,
            onSurface = palette.text,
            surfaceVariant = palette.surface,
            onSurfaceVariant = palette.textMuted,
            outline = palette.border,
            error = palette.danger,
            onError = Color.White,
        )
    }

    CompositionLocalProvider(LocalExoPalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ExoMotionTypography,
            shapes = ExoMotionShapes,
            content = content,
        )
    }
}
