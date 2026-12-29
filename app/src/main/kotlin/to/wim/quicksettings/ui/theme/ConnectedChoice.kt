package to.wim.quicksettings.ui.theme

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import to.wim.quicksettings.R

/**
 * One choice out of two to four, as Material 3 Expressive's connected button group (2026-12-05,
 * owner's choice for all Android apps): separate buttons with a small gap, the chosen one a full
 * pill with a check, the others on a tonal fill so they read as buttons on a tile. It replaces the older segmented button. Tapping the chosen one again keeps it:
 * there is always one choice.
 *
 * [icon] gives an option its own icon; without one, the chosen option shows the check.
 * [iconOnly] shows only the icons, with the labels for screen readers. [fill] spreads the buttons
 * over the full width; without it they take only the room they need.
 *
 * [unchosenColor] fills the unchosen buttons: the tonal secondary container, as Material's default
 * (surfaceContainer) is the tone of the settings tiles, so on a tile they looked like plain text.
 * On a coloured row they need another tone.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun <T> ConnectedChoice(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: @Composable (T) -> String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    icon: (@Composable (T) -> Painter)? = null,
    iconOnly: Boolean = false,
    fill: Boolean = true,
    labelStyle: @Composable (T) -> TextStyle = { MaterialTheme.typography.labelLarge },
    unchosenColor: Color = MaterialTheme.colorScheme.secondaryContainer,
    unchosenContentColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
) {
    BoxWithConstraints((if (fill) modifier.fillMaxWidth() else modifier)) {
        // In a narrow place (a popup, or large text) a share of the width can't hold the check, a word
        // and Material's 24dp padding, so words broke mid-word ("Syst-em"). There the buttons get less
        // padding and the chosen one shows only its fill, no check.
        val gaps = ButtonGroupDefaults.ConnectedSpaceBetween * (options.size - 1)
        val narrow = fill && (maxWidth - gaps) / options.size < NarrowButtonWidth * LocalDensity.current.fontScale
        Row(
            Modifier.fillMaxWidth().selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            options.forEachIndexed { index, option ->
                val chosen = option == selected
                val text = label(option)
                ToggleButton(
                    checked = chosen,
                    onCheckedChange = { if (!chosen) onSelect(option) },
                    modifier =
                        (if (fill) Modifier.weight(1f) else Modifier)
                            .semantics {
                                // One of several, not a checkbox of its own.
                                role = Role.RadioButton
                                if (iconOnly) contentDescription = text
                            },
                    enabled = enabled,
                    colors = ToggleButtonDefaults.colors(containerColor = unchosenColor, contentColor = unchosenContentColor),
                    shapes = connectedShapes(index, options.size),
                    contentPadding = if (narrow) PaddingValues(horizontal = 8.dp) else ButtonDefaults.contentPaddingFor(ButtonDefaults.MinHeight),
                ) {
                    val painter = icon?.invoke(option) ?: if (chosen && !iconOnly && !narrow) painterResource(R.drawable.ic_check) else null
                    if (painter != null) {
                        Icon(painter, contentDescription = null, modifier = Modifier.size(ToggleButtonDefaults.IconSize))
                        if (!iconOnly) Spacer(Modifier.size(ToggleButtonDefaults.IconSpacing))
                    }
                    if (!iconOnly) {
                        // Two lines when the text is large. A single word or a short value ("30 min") stays on
                        // one line and shrinks to fit.
                        val style = labelStyle(option)
                        val oneWord = ' ' !in text || text.length <= ShortValue
                        Text(
                            text,
                            style = style,
                            autoSize = if (narrow && oneWord) TextAutoSize.StepBased(minFontSize = SmallestLabel / LocalDensity.current.fontScale, maxFontSize = style.fontSize) else null,
                            maxLines = if (oneWord) 1 else 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/** Below this width per button (at normal text size) the check and full padding no longer fit beside a word. */
private val NarrowButtonWidth = 120.dp

/** How far a word may shrink to fit, at normal text size: large text shrinks no smaller than this either. */
private val SmallestLabel = 10.sp

/** Up to this many characters a value with a space in it counts as one word. */
private const val ShortValue = 7

/** The outer ends round, the inner ends small, as the connected group's shapes do. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun connectedShapes(
    index: Int,
    count: Int,
): ToggleButtonShapes =
    when (index) {
        0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
        count - 1 -> ButtonGroupDefaults.connectedTrailingButtonShapes()
        else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
    }
