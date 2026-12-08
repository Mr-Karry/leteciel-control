package com.leteciel.control.ui.theme

import android.app.Activity
import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

const val THEME_SYSTEM = 0
const val THEME_LIGHT = 1
const val THEME_DARK = 2

/** Brand accents used for semantic status colour and expressive gradients. */
object Palette {
    val Violet = Color(0xFF5B3DF5)
    val VioletBright = Color(0xFF8B6BFF)
    val Mint = Color(0xFF00B3A4)
    val Coral = Color(0xFFFF6B57)
    val Night = Color(0xFF1B1140)

    fun heroGradient(dark: Boolean): List<Color> =
        if (dark) listOf(Color(0xFF2A1F63), Color(0xFF1A1526))
        else listOf(Color(0xFFE9E1FF), Color(0xFFFDFBFF))

    val meterGradient = listOf(Color(0xFF00C2AE), Color(0xFF7B5CFF), Color(0xFFFF6B57))
}

/** Wallpaper-derived colour needs Android 12 (S) or newer. */
val dynamicColorSupported: Boolean
    get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

/**
 * Hero backdrop derived from the *active* scheme, so dynamic colour keeps the expressive
 * structure (tinted container fading into the surface) instead of a hard-coded violet.
 */
@Composable
fun expressiveHeroGradient(): List<Color> {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.4f
    return if (dark) {
        listOf(
            lerp(scheme.primaryContainer, scheme.surface, 0.52f),
            lerp(scheme.surface, scheme.surfaceContainerLowest, 0.9f),
        )
    } else {
        listOf(
            lerp(scheme.primaryContainer, scheme.surface, 0.24f),
            scheme.surface,
        )
    }
}

/** Soft tonal wash behind grouped settings, one step calmer than the hero. */
@Composable
fun expressivePanelGradient(): List<Color> {
    val scheme = MaterialTheme.colorScheme
    val dark = scheme.surface.luminance() < 0.4f
    return if (dark) {
        listOf(scheme.surfaceContainerHigh, scheme.surfaceContainer)
    } else {
        listOf(scheme.surfaceContainerLow, scheme.surfaceContainerLowest)
    }
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF5B3DF5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE8DEFF),
    onPrimaryContainer = Color(0xFF1B0F52),
    primaryFixed = Color(0xFFE8DEFF),
    primaryFixedDim = Color(0xFFCBBBFF),
    onPrimaryFixed = Color(0xFF1B0F52),
    onPrimaryFixedVariant = Color(0xFF432F91),
    secondary = Color(0xFF00796B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC6F2EA),
    onSecondaryContainer = Color(0xFF00201C),
    tertiary = Color(0xFFC43B22),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFDAD3),
    onTertiaryContainer = Color(0xFF3D0700),
    background = Color(0xFFFCF8FF),
    onBackground = Color(0xFF1C1B22),
    surface = Color(0xFFFCF8FF),
    onSurface = Color(0xFF1C1B22),
    surfaceVariant = Color(0xFFE9E3F2),
    onSurfaceVariant = Color(0xFF484554),
    surfaceTint = Color(0xFF5B3DF5),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDCD6E3),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F2FB),
    surfaceContainer = Color(0xFFF1EBF7),
    surfaceContainerHigh = Color(0xFFEBE5F2),
    surfaceContainerHighest = Color(0xFFE5DFEC),
    outline = Color(0xFF7A7583),
    outlineVariant = Color(0xFFCBC5D6),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    inverseSurface = Color(0xFF312F36),
    inverseOnSurface = Color(0xFFF4EFF7),
    inversePrimary = Color(0xFFC8BFFF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC8BFFF),
    onPrimary = Color(0xFF2B1A80),
    primaryContainer = Color(0xFF4530B8),
    onPrimaryContainer = Color(0xFFE8DEFF),
    primaryFixed = Color(0xFFE8DEFF),
    primaryFixedDim = Color(0xFFCBBBFF),
    onPrimaryFixed = Color(0xFF1B0F52),
    onPrimaryFixedVariant = Color(0xFF432F91),
    secondary = Color(0xFF7EDCCD),
    onSecondary = Color(0xFF003730),
    secondaryContainer = Color(0xFF005047),
    onSecondaryContainer = Color(0xFFC6F2EA),
    tertiary = Color(0xFFFFB4A3),
    onTertiary = Color(0xFF5F1605),
    tertiaryContainer = Color(0xFF7E2A16),
    onTertiaryContainer = Color(0xFFFFDAD3),
    background = Color(0xFF121016),
    onBackground = Color(0xFFE8E1F0),
    surface = Color(0xFF121016),
    onSurface = Color(0xFFE8E1F0),
    surfaceVariant = Color(0xFF2A2634),
    onSurfaceVariant = Color(0xFFCBC5D6),
    surfaceTint = Color(0xFFC8BFFF),
    surfaceBright = Color(0xFF393442),
    surfaceDim = Color(0xFF121016),
    surfaceContainerLowest = Color(0xFF0D0B11),
    surfaceContainerLow = Color(0xFF17141D),
    surfaceContainer = Color(0xFF1B1822),
    surfaceContainerHigh = Color(0xFF262231),
    surfaceContainerHighest = Color(0xFF312C3B),
    outline = Color(0xFF948E9F),
    outlineVariant = Color(0xFF484454),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFE8E1F0),
    inverseOnSurface = Color(0xFF312F36),
    inversePrimary = Color(0xFF5B3DF5),
)

/**
 * Expressive shape scale: corners grow with the size of the surface so large containers read as
 * softer than the controls sitting inside them.
 */
private val ExpressiveShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp),
)

/** Shared corner values for bespoke surfaces (kept in one place so they stay consistent). */
object ExpressiveCorners {
    val hero = 36.dp
    val card = 28.dp
    val tile = 22.dp
    val chip = 14.dp
}

private val ExpressiveTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 78.sp,
        lineHeight = 80.sp,
        letterSpacing = (-3).sp,
    ),
    displayMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 56.sp,
        lineHeight = 58.sp,
        letterSpacing = (-2).sp,
    ),
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 30.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.8).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 25.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 21.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 23.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 1.8.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.5.sp,
        lineHeight = 15.sp,
        letterSpacing = 0.3.sp,
    ),
)

@Composable
fun LetecieLTheme(
    themeMode: Int = THEME_SYSTEM,
    dynamicColor: Boolean = dynamicColorSupported,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        THEME_LIGHT -> false
        THEME_DARK -> true
        else -> isSystemInDarkTheme()
    }
    val context = LocalContext.current
    val scheme = when {
        dynamicColor && dynamicColorSupported ->
            if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        dark -> DarkColors
        else -> LightColors
    }
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = ExpressiveTypography,
        shapes = ExpressiveShapes,
        content = content,
    )
}
