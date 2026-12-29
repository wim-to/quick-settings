package to.wim.quicksettings.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Typography
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.Hyphens
import androidx.compose.ui.text.style.LineBreak

/**
 * The app's theme: Android's own Material 3 colours (from the wallpaper, like Quick Settings),
 * following the phone's light/dark setting. Always available: minSdk is 31.
 */
@Composable
fun AppTheme(
    dark: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    // Material 3 Expressive (2026-12-05, owner's choice for all Android apps): its springier motion
    // for buttons, switches, menus and sheets. Page transitions keep their own shared axis.
    MaterialExpressiveTheme(
        motionScheme = MotionScheme.expressive(),
        colorScheme = if (dark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context),
        typography = AppTypography,
        content = content,
    )
}

/**
 * Material's type scale, with bold screen titles (top bars, sheets, the popups). The names of tiles
 * and rows hyphenate: with large text a German word didn't fit its tile and broke anywhere.
 */
private val AppTypography: Typography =
    with(Typography()) {
        copy(
            titleLarge = titleLarge.copy(fontWeight = FontWeight.SemiBold),
            titleMedium = titleMedium.copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph),
            titleSmall = titleSmall.copy(hyphens = Hyphens.Auto, lineBreak = LineBreak.Paragraph),
        )
    }
