package id.zoldy.susui.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/** Semantic colors for Susui's "Hangat & Lembut" direction. Light and dark are warm, never pure black/white. */
@Immutable
data class SusuiColors(
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val outline: Color,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val ink: Color,
    val muted: Color,
    val sage: Color,
    val onSage: Color,
    val sageContainer: Color,
    val onSageContainer: Color,
    val tipBackground: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val warningBorder: Color,
    val rose: Color,
    val onRose: Color,
    val roseContainer: Color,
    val gradientStart: Color,
    val gradientEnd: Color,
    val scrim: Color,
    val isDark: Boolean
)

val LightColors = SusuiColors(
    background = Color(0xFFFFF7F1),
    surface = Color(0xFFFFFFFF),
    surfaceVariant = Color(0xFFF9E2D8),
    outline = Color(0xFFF0E0D5),
    primary = Color(0xFFBE513C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF9E2D8),
    onPrimaryContainer = Color(0xFF8F3B29),
    ink = Color(0xFF342522),
    muted = Color(0xFF8B7167),
    sage = Color(0xFF6D8D73),
    onSage = Color(0xFFFFFFFF),
    sageContainer = Color(0xFFEAF1E7),
    onSageContainer = Color(0xFF45664F),
    tipBackground = Color(0xFFF3EBDD),
    danger = Color(0xFFB23A2B),
    onDanger = Color(0xFFFFFFFF),
    dangerContainer = Color(0xFFFCE7E2),
    onDangerContainer = Color(0xFF8F2A1E),
    warning = Color(0xFF8A5A18),
    warningContainer = Color(0xFFFBEED8),
    warningBorder = Color(0xFFF2D9AE),
    rose = Color(0xFFC05A4B),
    onRose = Color(0xFFFFFFFF),
    roseContainer = Color(0xFFFBE3DC),
    gradientStart = Color(0xFFB54832),
    gradientEnd = Color(0xFFDB7555),
    scrim = Color(0x66342522),
    isDark = false
)

val DarkColors = SusuiColors(
    background = Color(0xFF17100E),
    surface = Color(0xFF221815),
    surfaceVariant = Color(0xFF2E211C),
    outline = Color(0xFF3D2C25),
    primary = Color(0xFFEE8B72),
    onPrimary = Color(0xFF3A1409),
    primaryContainer = Color(0xFF48251D),
    onPrimaryContainer = Color(0xFFFFD9CC),
    ink = Color(0xFFF7EAE2),
    muted = Color(0xFFB9A096),
    sage = Color(0xFF9DBAA0),
    onSage = Color(0xFF10231A),
    sageContainer = Color(0xFF26352A),
    onSageContainer = Color(0xFFC7E3C9),
    tipBackground = Color(0xFF2A1F1A),
    danger = Color(0xFFFFB4A4),
    onDanger = Color(0xFF3A0F0A),
    dangerContainer = Color(0xFF4A1F19),
    onDangerContainer = Color(0xFFFFDAD2),
    warning = Color(0xFFF2D9AE),
    warningContainer = Color(0xFF3A2B16),
    warningBorder = Color(0xFF5A4424),
    rose = Color(0xFFFF9E8F),
    onRose = Color(0xFF3A0F0A),
    roseContainer = Color(0xFF3D221C),
    gradientStart = Color(0xFF5A241A),
    gradientEnd = Color(0xFF8F4634),
    scrim = Color(0x99000000),
    isDark = true
)

/** Pure theme-mode resolution so it can be unit tested. */
fun resolveDark(mode: id.zoldy.susui.data.ThemeMode, systemDark: Boolean): Boolean = when (mode) {
    id.zoldy.susui.data.ThemeMode.SYSTEM -> systemDark
    id.zoldy.susui.data.ThemeMode.LIGHT -> false
    id.zoldy.susui.data.ThemeMode.DARK -> true
}
