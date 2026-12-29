package to.wim.quicksettings.ui.panel

import androidx.annotation.DrawableRes
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import to.wim.quicksettings.R
import to.wim.quicksettings.settings.Access
import to.wim.quicksettings.settings.Catalog
import to.wim.quicksettings.settings.Choice
import to.wim.quicksettings.settings.Group
import to.wim.quicksettings.settings.Level
import to.wim.quicksettings.settings.Permissions
import to.wim.quicksettings.settings.PrivateDnsSetting
import to.wim.quicksettings.settings.Row as SettingRow
import to.wim.quicksettings.settings.Toggle
import to.wim.quicksettings.settings.Tracked
import to.wim.quicksettings.ui.iconOf
import to.wim.quicksettings.ui.theme.AppShapes
import to.wim.quicksettings.ui.theme.AppTheme
import to.wim.quicksettings.ui.theme.ConnectedChoice
import to.wim.quicksettings.ui.theme.IconTooltip
import to.wim.quicksettings.ui.theme.SettingSwitch
import to.wim.quicksettings.ui.theme.TileDefaults
import to.wim.quicksettings.ui.theme.animateColor
import to.wim.quicksettings.ui.theme.tilePosition
import to.wim.quicksettings.ui.titleOf
import to.wim.quicksettings.ui.valueText
import java.text.NumberFormat
import kotlin.math.roundToInt

/** One row as shown: its setting's current value and default, and slider positions. */
data class RowState(
    val row: SettingRow,
    val value: String? = null,
    val changed: Boolean = false,
    val position: Float? = null,
    val levelPosition: Float? = null,
    /** In how many steps Android divides the slider, or null when it moves smoothly. */
    val steps: Int? = null,
    /** The options of a choice that this device can do. */
    val options: List<String> = (row.setting as? Choice)?.options.orEmpty(),
)

data class PanelUiState(
    val group: Group,
    val rows: List<RowState>,
    /** Something Reset can put back: it differs and the app may change it. */
    val hasChanges: Boolean,
    /** Private DNS: every hostname to offer (saved ones and the one Android has). */
    val hostnames: List<String>,
    /** Private DNS: the saved hostnames, which can be removed. */
    val savedHostnames: Set<String>,
    val permissions: Permissions,
    val adbCommand: String,
)

class PanelActions(
    val onToggle: (Toggle, Boolean) -> Unit = { _, _ -> },
    val onSelect: (Choice, String) -> Unit = { _, _ -> },
    val onLevel: (Level, Float) -> Unit = { _, _ -> },
    val onLevelFinished: () -> Unit = {},
    val onWrite: (Tracked, String) -> Unit = { _, _ -> },
    /** Returns false when the hostname isn't valid, so the dialog stays open. */
    val onAddHostname: (String) -> Boolean = { true },
    val onRemoveHostname: (String) -> Unit = {},
    /** The tune button: the popup's setup on the main screen. */
    val onSetUp: () -> Unit = {},
    val onReset: () -> Unit = {},
    val onAllowSystemSettings: () -> Unit = {},
    val onCopyCommand: () -> Unit = {},
    /** The main screen's Permissions page, which explains the command step by step. */
    val onOpenPermissions: () -> Unit = {},
    val onOpenSettings: () -> Unit = {},
    val onDone: () -> Unit = {},
)

private val DialogShape = RoundedCornerShape(28.dp)

/** A row's content, drawn in a shape the list decides. */
private typealias RowContent = @Composable (Shape) -> Unit

/**
 * The popup: a title, one group of rows shaped like the app's tiles (a setting that differs from
 * its default is highlighted, like the connected network in the Internet dialog), and Settings /
 * Reset / Done at the bottom. The window is a floating one, so it takes surfaceContainer to stand
 * apart from what is behind it, and its rows the tone above that.
 * The tune button opens the popup's setup on the main screen.
 */
@Composable
fun PanelScreen(
    state: PanelUiState,
    actions: PanelActions,
    modifier: Modifier = Modifier,
) {
    var addingHostname by rememberSaveable(state.group) { mutableStateOf(false) }
    Surface(
        modifier =
            modifier
                .fillMaxWidth()
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = 480.dp)
                .padding(horizontal = 16.dp, vertical = 16.dp),
        shape = DialogShape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        BoxWithConstraints {
            // Only the rows scroll, so the title and Done stay in view. A very low window (split
            // screen) has no room for that: there everything scrolls.
            val pinned = maxHeight >= PinnedMinHeight * LocalDensity.current.fontScale
            val scroll = rememberScrollState()
            Column(Modifier.then(if (pinned) Modifier else Modifier.verticalScroll(scroll)).padding(16.dp)) {
                Header(state.group, actions)
                Spacer(Modifier.height(16.dp))
                Column(
                    if (pinned) {
                        Modifier.weight(1f, fill = false).moreRows(scroll).verticalScroll(scroll)
                    } else {
                        Modifier
                    },
                ) {
                    SetupCards(state, actions)
                    val rows: List<RowContent> = liveRows(state, actions) { addingHostname = true }
                    val radios = state.rows.any { it.row.setting == PrivateDnsSetting }
                    if (radios) {
                        // The popup is called Network: without this, "Off" reads as no network.
                        Text(
                            stringResource(titleOf(PrivateDnsSetting)),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(start = 16.dp, bottom = 8.dp).semantics { heading() },
                        )
                    }
                    Column(if (radios) Modifier.selectableGroup() else Modifier, verticalArrangement = Arrangement.spacedBy(TileDefaults.Gap)) {
                        rows.forEachIndexed { index, row -> row(TileDefaults.shape(tilePosition(index, rows.size))) }
                    }
                }
                Buttons(state, actions)
            }
        }
    }
    if (addingHostname) {
        HostnameDialog(onAdd = actions.onAddHostname, onDismiss = { addingHostname = false })
    }
}

/**
 * The rows as one rounded group. Where more rows are scrolled out of view the edge is straight
 * with a line, so a cut-off list doesn't look complete.
 */
@Composable
private fun Modifier.moreRows(scroll: ScrollState): Modifier {
    val line = MaterialTheme.colorScheme.outlineVariant
    val top = if (scroll.canScrollBackward) 0.dp else TileDefaults.OuterCorner
    val bottom = if (scroll.canScrollForward) 0.dp else TileDefaults.OuterCorner
    return clip(RoundedCornerShape(topStart = top, topEnd = top, bottomStart = bottom, bottomEnd = bottom)).drawWithContent {
        drawContent()
        val thick = 1.dp.toPx()
        if (scroll.canScrollBackward) drawRect(line, size = Size(size.width, thick))
        if (scroll.canScrollForward) drawRect(line, topLeft = Offset(0f, size.height - thick), size = Size(size.width, thick))
    }
}

/** Below this height (at normal text size) the title and buttons leave too little room for the rows. */
private val PinnedMinHeight = 300.dp

@Composable
private fun Buttons(
    state: PanelUiState,
    actions: PanelActions,
) {
    // Wraps when the text is large, so Done never falls off the edge.
    FlowRow(
        Modifier.fillMaxWidth().padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        OutlinedButton(onClick = actions.onOpenSettings, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.panel_settings)) }
        FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton(onClick = actions.onReset, shapes = ButtonDefaults.shapes(), enabled = state.hasChanges) { Text(stringResource(R.string.panel_reset)) }
            Button(onClick = actions.onDone, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.panel_done)) }
        }
    }
}

@Composable
private fun Header(
    group: Group,
    actions: PanelActions,
) {
    val title = stringResource(titleOf(group))
    Box(Modifier.fillMaxWidth().heightIn(min = 48.dp), contentAlignment = Alignment.Center) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            textAlign = TextAlign.Center,
            // One long word in some languages: with large text it shrinks instead of breaking.
            autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = MaterialTheme.typography.titleLarge.fontSize),
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 48.dp).semantics { heading() },
        )
        IconTooltip(stringResource(R.string.main_set_up, title), modifier = Modifier.align(Alignment.CenterEnd)) {
            IconButton(onClick = actions.onSetUp, shapes = IconButtonDefaults.shapes()) {
                Icon(painterResource(R.drawable.ic_tune), contentDescription = stringResource(R.string.main_set_up, title))
            }
        }
    }
}

@Composable
private fun SetupCards(
    state: PanelUiState,
    actions: PanelActions,
) {
    val needs = state.group.accesses
    if (Access.System in needs && !state.permissions.system) {
        SetupCard(
            title = stringResource(R.string.setup_system_title),
            text = stringResource(R.string.setup_system_text),
            button = stringResource(R.string.setup_system_button),
            onClick = actions.onAllowSystemSettings,
        )
    }
    if (Access.Secure in needs && !state.permissions.secure) {
        SetupCard(
            title = stringResource(R.string.setup_secure_title),
            text = stringResource(R.string.setup_secure_text),
            command = state.adbCommand,
            button = stringResource(R.string.setup_secure_button),
            onClick = actions.onCopyCommand,
            onOpenPermissions = actions.onOpenPermissions,
        )
    }
}

// ---- Live rows: what the settings are now --------------------------------------------------

private fun liveRows(
    state: PanelUiState,
    actions: PanelActions,
    onAddHostname: () -> Unit,
): List<RowContent> =
    state.rows.flatMap { rs ->
        val enabled = state.permissions.allows(rs.row.setting.access)
        val setting = rs.row.setting
        when {
            setting == Catalog.BrightnessMode -> listOf<RowContent> { shape -> BrightnessRow(rs, enabled, shape, actions) }
            setting == PrivateDnsSetting -> dnsRows(state, rs, enabled, actions, onAddHostname)
            setting is Toggle ->
                listOf<RowContent> { shape ->
                    ToggleRow(
                        setting = setting,
                        checked = rs.value == Toggle.ON,
                        highlighted = rs.changed,
                        enabled = enabled,
                        shape = shape,
                        onCheckedChange = { actions.onToggle(setting, it) },
                        level = rs.row.level?.takeIf { rs.value == Toggle.ON },
                        levelPosition = rs.levelPosition,
                        levelEnabled = rs.row.level?.let { state.permissions.allows(it.access) } ?: false,
                        actions = actions,
                    )
                }
            setting is Choice ->
                listOf<RowContent> { shape ->
                    ChoiceRow(setting, rs.options, rs.value, rs.changed, enabled, shape) { actions.onSelect(setting, it) }
                }
            setting is Level ->
                listOf<RowContent> { shape -> LevelRow(setting, rs.position ?: 0f, rs.steps, enabled, shape, actions) }
            else -> emptyList()
        }
    }

private fun dnsRows(
    state: PanelUiState,
    rs: RowState,
    enabled: Boolean,
    actions: PanelActions,
    onAddHostname: () -> Unit,
): List<RowContent> {
    val options = listOf(PrivateDnsSetting.OFF, PrivateDnsSetting.AUTOMATIC) + state.hostnames.map(PrivateDnsSetting::hostnameValue)
    return options.map { option ->
        val name = PrivateDnsSetting.hostnameOf(option)
        val content: RowContent = { shape ->
            RadioRow(
                icon = if (name != null) R.drawable.ic_dns else null,
                title = valueText(LocalResources.current, PrivateDnsSetting, option),
                selected = rs.value == option,
                highlighted = rs.value == option && rs.changed,
                enabled = enabled,
                shape = shape,
                onClick = { actions.onWrite(PrivateDnsSetting, option) },
                onRemove =
                    if (name != null && name in state.savedHostnames && rs.value != option) {
                        { actions.onRemoveHostname(name) }
                    } else {
                        null
                    },
            )
        }
        content
    } +
        listOf<RowContent> { shape ->
            ActionRow(R.drawable.ic_add, stringResource(R.string.dns_add_hostname), enabled, shape, onAddHostname)
        }
}

// ---- Row building blocks -------------------------------------------------------------------

/** What a screen reader says for a slider, which has no name of its own and reads as "0.4". */
private fun Modifier.named(
    name: String,
    position: Float,
): Modifier =
    semantics {
        contentDescription = name
        stateDescription = NumberFormat.getPercentInstance().format(position)
    }

@Composable
private fun rowColors(highlighted: Boolean): Pair<Color, Color> =
    if (highlighted) {
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHighest to MaterialTheme.colorScheme.onSurface
    }

/**
 * A slider that a screen reader and the arrow keys can move as well. A volume has few steps, so it
 * moves in those (without marks for them). A smooth one keeps the position asked for until Android's
 * value follows: a small move at the dark end of the brightness rounds to the same brightness, and
 * would otherwise start from there again each time.
 */
@Composable
private fun LevelSlider(
    level: Level,
    position: Float,
    enabled: Boolean,
    actions: PanelActions,
    modifier: Modifier = Modifier,
    steps: Int? = null,
) {
    var asked by remember(position) { mutableFloatStateOf(position) }
    val shown = if (steps == null) asked else position
    Slider(
        // Android may refuse a volume (Do Not Disturb), so a stepped slider shows only what it has.
        value = shown,
        onValueChange = {
            asked = it
            actions.onLevel(level, it)
        },
        onValueChangeFinished = actions.onLevelFinished,
        enabled = enabled,
        steps = if (steps == null) 0 else (steps - 1).coerceAtLeast(0),
        // The rest of the track would have nearly the row's own colour.
        colors =
            SliderDefaults.colors(
                inactiveTrackColor = MaterialTheme.colorScheme.surface,
                activeTickColor = Color.Transparent,
                inactiveTickColor = Color.Transparent,
                disabledActiveTickColor = Color.Transparent,
                disabledInactiveTickColor = Color.Transparent,
            ),
        modifier = modifier.named(stringResource(titleOf(level)), shown),
    )
}

/**
 * A dot on the icon of a row that differs from its default, for who can't tell the row's color
 * apart; a screen reader says it as well.
 */
@Composable
private fun Modifier.changedDot(changed: Boolean): Modifier {
    if (!changed) return this
    val dot = MaterialTheme.colorScheme.primary
    val edge = MaterialTheme.colorScheme.primaryContainer
    val name = stringResource(R.string.panel_changed)
    return semantics { contentDescription = name }.drawWithContent {
        drawContent()
        val at = Offset(if (layoutDirection == LayoutDirection.Ltr) size.width else 0f, 0f)
        drawCircle(edge, radius = 6.dp.toPx(), center = at)
        drawCircle(dot, radius = 4.dp.toPx(), center = at)
    }
}

/** Material's opacity for the content of something that can't be used. */
private const val DISABLED_ALPHA = 0.38f

/** One row's background. Without its permission the whole row looks disabled, not only its switch. */
@Composable
private fun RowSurface(
    highlighted: Boolean,
    enabled: Boolean,
    shape: Shape,
    content: @Composable () -> Unit,
) {
    val (target, onTarget) = rowColors(highlighted)
    val container by animateColor(target)
    val onContainer by animateColor(onTarget)
    Surface(shape = shape, color = container, contentColor = if (enabled) onContainer else onContainer.copy(alpha = DISABLED_ALPHA), modifier = Modifier.fillMaxWidth()) { content() }
}

@Composable
private fun BrightnessRow(
    rs: RowState,
    enabled: Boolean,
    shape: Shape,
    actions: PanelActions,
) {
    val manual = rs.value == Catalog.BRIGHTNESS_MANUAL
    val position = rs.levelPosition ?: 0f
    RowSurface(rs.changed, enabled, shape) {
        Column(Modifier.padding(start = 16.dp, end = 12.dp, top = 12.dp, bottom = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(
                    painterResource(if (manual) R.drawable.ic_brightness else R.drawable.ic_brightness_auto),
                    contentDescription = null,
                    modifier = Modifier.changedDot(rs.changed),
                )
                Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                    Text(stringResource(R.string.brightness_title), style = MaterialTheme.typography.titleMedium)
                    Text(
                        text =
                            if (manual) {
                                stringResource(R.string.brightness_manual, (position * 100).roundToInt())
                            } else {
                                stringResource(R.string.brightness_auto)
                            },
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
                if (manual) {
                    IconTooltip(stringResource(R.string.brightness_reset)) {
                        FilledTonalIconButton(
                            onClick = { actions.onSelect(Catalog.BrightnessMode, Catalog.BRIGHTNESS_AUTO) },
                            enabled = enabled,
                            shapes = IconButtonDefaults.shapes(),
                            // Like the unchosen buttons: the tonal fill disappears in a highlighted row.
                            colors =
                                IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ),
                        ) {
                            Icon(painterResource(R.drawable.ic_close), contentDescription = stringResource(R.string.brightness_reset))
                        }
                    }
                }
            }
            LevelSlider(Catalog.Brightness, position, enabled, actions, Modifier.fillMaxWidth().padding(end = 4.dp))
        }
    }
}

@Composable
private fun ToggleRow(
    setting: Toggle,
    checked: Boolean,
    highlighted: Boolean,
    enabled: Boolean,
    shape: Shape,
    onCheckedChange: (Boolean) -> Unit,
    actions: PanelActions,
    level: Level? = null,
    levelPosition: Float? = null,
    levelEnabled: Boolean = false,
) {
    RowSurface(highlighted, enabled, shape) {
        Column {
            SwitchContent(iconOf(setting), stringResource(titleOf(setting)), checked, highlighted, enabled, onCheckedChange)
            if (level != null) {
                Column(Modifier.padding(start = 56.dp, end = 16.dp, bottom = 8.dp)) {
                    Text(stringResource(titleOf(level)), style = MaterialTheme.typography.bodyMedium)
                    LevelSlider(level, levelPosition ?: 0f, levelEnabled, actions)
                }
            }
        }
    }
}

@Composable
private fun SwitchContent(
    @DrawableRes icon: Int,
    title: String,
    checked: Boolean,
    highlighted: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier =
            Modifier
                .fillMaxWidth()
                .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onCheckedChange)
                .heightIn(min = 72.dp)
                .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Icon(painterResource(icon), contentDescription = null, modifier = Modifier.changedDot(highlighted))
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(horizontal = 16.dp))
        // The row handles the click, so the switch itself only shows the state.
        SettingSwitch(checked = checked, enabled = enabled)
    }
}

/**
 * A choice as connected toggle buttons. A value set elsewhere (say 2 minutes) is shown as text, with
 * no option selected.
 */
@Composable
private fun ChoiceRow(
    choice: Choice,
    options: List<String>,
    value: String?,
    highlighted: Boolean,
    enabled: Boolean,
    shape: Shape,
    onSelect: (String) -> Unit,
) {
    val resources = LocalResources.current
    RowSurface(highlighted, enabled, shape) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 24.dp)) {
                Icon(painterResource(iconOf(choice)), contentDescription = null, modifier = Modifier.changedDot(highlighted))
                Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                    Text(stringResource(titleOf(choice)), style = MaterialTheme.typography.titleMedium)
                    if (value !in options) {
                        Text(valueText(resources, choice, value), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
            // A value set elsewhere matches no option, so nothing is shown as chosen.
            ConnectedChoice<String?>(
                options = options,
                selected = value,
                onSelect = { if (it != null) onSelect(it) },
                label = { valueText(resources, choice, it, short = true) },
                enabled = enabled,
                // Lined up with the name, unless the text is large: then a word needs the width.
                modifier = Modifier.padding(start = if (LocalDensity.current.fontScale >= 1.3f) 0.dp else 40.dp, top = 8.dp),
                // The tonal fill of the settings pages hardly shows on a popup's rows.
                unchosenColor = MaterialTheme.colorScheme.surface,
                unchosenContentColor = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@Composable
private fun LevelRow(
    level: Level,
    position: Float,
    steps: Int?,
    enabled: Boolean,
    shape: Shape,
    actions: PanelActions,
) {
    RowSurface(highlighted = false, enabled = enabled, shape = shape) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 16.dp, end = 12.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Icon(painterResource(iconOf(level)), contentDescription = null)
            Column(Modifier.weight(1f).padding(start = 16.dp)) {
                Text(stringResource(titleOf(level)), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 8.dp))
                LevelSlider(level, position, enabled, actions, steps = steps)
            }
        }
    }
}

@Composable
private fun RadioRow(
    @DrawableRes icon: Int?,
    title: String,
    selected: Boolean,
    highlighted: Boolean,
    enabled: Boolean,
    shape: Shape,
    onClick: () -> Unit,
    onRemove: (() -> Unit)? = null,
) {
    RowSurface(highlighted, enabled, shape) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, onClick = onClick)
                    .heightIn(min = 56.dp)
                    .padding(start = 4.dp, end = 4.dp),
        ) {
            RadioButton(selected = selected, onClick = null, enabled = enabled, modifier = Modifier.padding(12.dp).changedDot(highlighted))
            if (icon != null) Icon(painterResource(icon), contentDescription = null, modifier = Modifier.padding(end = 12.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(top = 8.dp, bottom = 8.dp, end = if (onRemove == null) 12.dp else 0.dp))
            if (onRemove != null) {
                IconTooltip(stringResource(R.string.dns_remove_hostname, title)) {
                    IconButton(onClick = onRemove, enabled = enabled, shapes = IconButtonDefaults.shapes()) {
                        Icon(painterResource(R.drawable.ic_delete), contentDescription = stringResource(R.string.dns_remove_hostname, title))
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionRow(
    @DrawableRes icon: Int,
    title: String,
    enabled: Boolean,
    shape: Shape,
    onClick: () -> Unit,
) {
    RowSurface(highlighted = false, enabled = enabled, shape = shape) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
                    .heightIn(min = 56.dp)
                    .padding(start = 14.dp, end = 16.dp),
        ) {
            // Lined up with the radio buttons and names above it.
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.padding(end = 10.dp))
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(vertical = 8.dp))
        }
    }
}

@Composable
private fun HostnameDialog(
    onAdd: (String) -> Boolean,
    onDismiss: () -> Unit,
) {
    var text by rememberSaveable { mutableStateOf("") }
    var invalid by remember { mutableStateOf(false) }
    val submit = {
        if (onAdd(text)) onDismiss() else invalid = true
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.dns_add_hostname)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = {
                    text = it
                    invalid = false
                },
                label = { Text(stringResource(R.string.dns_hostname_field)) },
                placeholder = { Text("dns.example.com") },
                singleLine = true,
                isError = invalid,
                supportingText = if (invalid) ({ Text(stringResource(R.string.dns_hostname_invalid)) }) else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { submit() }),
            )
        },
        confirmButton = { TextButton(onClick = submit, shapes = ButtonDefaults.shapes(), enabled = text.isNotBlank()) { Text(stringResource(R.string.dialog_save)) } },
        dismissButton = { TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.dialog_cancel)) } },
    )
}

@Composable
private fun SetupCard(
    title: String,
    text: String,
    button: String,
    onClick: () -> Unit,
    command: String? = null,
    onOpenPermissions: (() -> Unit)? = null,
) {
    Surface(
        shape = AppShapes.Group,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
    ) {
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 16.dp, bottom = 4.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(end = 8.dp))
            Text(text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp, end = 8.dp))
            if (command != null) {
                Text(
                    command,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier = Modifier.padding(top = 8.dp, end = 8.dp),
                )
            }
            FlowRow(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)) {
                if (onOpenPermissions != null) {
                    TextButton(onClick = onOpenPermissions, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.main_section_permissions)) }
                }
                TextButton(onClick = onClick, shapes = ButtonDefaults.shapes()) { Text(button) }
            }
        }
    }
}

private fun previewState(
    group: Group,
    changed: Boolean,
) = PanelUiState(
    group = group,
    rows =
        group.rows.map {
            val tracked = it.setting as? Tracked
            RowState(
                row = it,
                value = tracked?.appDefault,
                changed = changed && it.setting == Catalog.AlwaysOn,
                position = 0.5f,
                levelPosition = 0.4f,
            )
        },
    hasChanges = changed,
    hostnames = listOf("dns.example.com"),
    savedHostnames = setOf("dns.example.com"),
    permissions = Permissions(system = true, secure = !changed, notifications = true),
    adbCommand = "adb shell pm grant to.wim.quicksettings android.permission.WRITE_SECURE_SETTINGS",
)

@Preview
@Composable
private fun PanelScreenPreview() =
    AppTheme {
        Column {
            Spacer(Modifier.size(1.dp))
            PanelScreen(previewState(Group.Screen, changed = true), actions = PanelActions())
        }
    }

@Preview(uiMode = android.content.res.Configuration.UI_MODE_NIGHT_YES)
@Composable
private fun PanelNetworkPreview() =
    AppTheme { PanelScreen(previewState(Group.Network, changed = false), actions = PanelActions()) }
