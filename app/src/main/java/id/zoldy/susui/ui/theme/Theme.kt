package id.zoldy.susui.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import id.zoldy.susui.data.ThemeMode
import id.zoldy.susui.data.TextScale

val LocalSusuiColors = staticCompositionLocalOf { LightColors }

/** Shorthand for Susui's semantic palette inside composables. */
val colors: SusuiColors
    @Composable get() = LocalSusuiColors.current

private fun schemeFrom(c: SusuiColors) = if (c.isDark) {
    darkColorScheme(
        primary = c.primary, onPrimary = c.onPrimary,
        primaryContainer = c.primaryContainer, onPrimaryContainer = c.onPrimaryContainer,
        secondary = c.sage, onSecondary = c.onSage,
        secondaryContainer = c.sageContainer, onSecondaryContainer = c.onSageContainer,
        tertiary = c.rose, onTertiary = c.onRose,
        tertiaryContainer = c.roseContainer, onTertiaryContainer = c.ink,
        background = c.background, onBackground = c.ink,
        surface = c.surface, onSurface = c.ink,
        surfaceVariant = c.surfaceVariant, onSurfaceVariant = c.muted,
        outline = c.outline, outlineVariant = c.outline,
        error = c.danger, onError = c.onDanger,
        errorContainer = c.dangerContainer, onErrorContainer = c.onDangerContainer,
        scrim = c.scrim,
        surfaceContainerLowest = c.surface,
        surfaceContainerLow = c.surface,
        surfaceContainer = c.surface,
        surfaceContainerHigh = c.surface,
        surfaceContainerHighest = c.surfaceVariant,
        surfaceBright = c.surfaceVariant,
        surfaceDim = c.background,
        inverseSurface = c.ink,
        inverseOnSurface = c.background,
        inversePrimary = c.primaryContainer
    )
} else {
    lightColorScheme(
        primary = c.primary, onPrimary = c.onPrimary,
        primaryContainer = c.primaryContainer, onPrimaryContainer = c.onPrimaryContainer,
        secondary = c.sage, onSecondary = c.onSage,
        secondaryContainer = c.sageContainer, onSecondaryContainer = c.onSageContainer,
        tertiary = c.rose, onTertiary = c.onRose,
        tertiaryContainer = c.roseContainer, onTertiaryContainer = c.ink,
        background = c.background, onBackground = c.ink,
        surface = c.surface, onSurface = c.ink,
        surfaceVariant = c.surfaceVariant, onSurfaceVariant = c.muted,
        outline = c.outline, outlineVariant = c.outline,
        error = c.danger, onError = c.onDanger,
        errorContainer = c.dangerContainer, onErrorContainer = c.onDangerContainer,
        scrim = c.scrim,
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = c.surface,
        surfaceContainer = c.surface,
        surfaceContainerHigh = c.surface,
        surfaceContainerHighest = c.surfaceVariant,
        surfaceBright = c.surface,
        surfaceDim = Color(0xFFF4E9DF),
        inverseSurface = c.ink,
        inverseOnSurface = c.background,
        inversePrimary = Color(0xFFF9E2D8)
    )
}

private val SusuiShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun SusuiTheme(
    themeMode: ThemeMode,
    textScale: TextScale = TextScale.NORMAL,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val dark = resolveDark(themeMode, systemDark)
    val palette = if (dark) DarkColors else LightColors
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                window.statusBarColor = Color.Transparent.toArgb()
                window.navigationBarColor = Color.Transparent.toArgb()
                val controller = WindowCompat.getInsetsController(window, view)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
        }
    }
    val density = LocalDensity.current
    CompositionLocalProvider(
        LocalSusuiColors provides palette,
        LocalDensity provides Density(density.density, density.fontScale * textScale.factor)
    ) {
        MaterialTheme(
            colorScheme = schemeFrom(palette),
            typography = SusuiTypography,
            shapes = SusuiShapes,
            content = content
        )
    }
}
