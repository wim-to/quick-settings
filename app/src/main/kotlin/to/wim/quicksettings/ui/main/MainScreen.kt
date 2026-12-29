package to.wim.quicksettings.ui.main

import androidx.activity.compose.BackHandler
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenuGroup
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.DropdownMenuPopup
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalBottomSheetProperties
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.nestedscroll.nestedScroll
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import to.wim.quicksettings.R
import to.wim.quicksettings.settings.Choice
import to.wim.quicksettings.settings.Defaults
import to.wim.quicksettings.settings.Group
import to.wim.quicksettings.settings.Permissions
import to.wim.quicksettings.settings.PrivateDnsSetting
import to.wim.quicksettings.settings.Row as SettingRow
import to.wim.quicksettings.settings.TileId
import to.wim.quicksettings.settings.TileKind
import to.wim.quicksettings.settings.Toggle
import to.wim.quicksettings.settings.Tracked
import to.wim.quicksettings.ui.iconOf
import to.wim.quicksettings.ui.labelOf
import to.wim.quicksettings.ui.theme.AppShapes
import to.wim.quicksettings.ui.theme.AppTheme
import to.wim.quicksettings.ui.theme.BackButton
import to.wim.quicksettings.ui.theme.ChoiceButtons
import to.wim.quicksettings.ui.theme.ChoiceSetting
import to.wim.quicksettings.ui.theme.IconTooltip
import to.wim.quicksettings.ui.theme.Pages
import to.wim.quicksettings.ui.theme.QuickSettingsIllustration
import to.wim.quicksettings.ui.theme.SettingsBlock
import to.wim.quicksettings.ui.theme.SettingsScaffold
import to.wim.quicksettings.ui.theme.SettingsSection
import to.wim.quicksettings.ui.theme.SwitchSetting
import to.wim.quicksettings.ui.theme.Tile
import to.wim.quicksettings.ui.theme.TileDefaults
import to.wim.quicksettings.ui.theme.TileRow
import to.wim.quicksettings.ui.theme.animateColor
import to.wim.quicksettings.ui.theme.iconSwap
import to.wim.quicksettings.ui.theme.sharedAxis
import to.wim.quicksettings.ui.theme.sidePadding
import to.wim.quicksettings.ui.titleOf
import to.wim.quicksettings.ui.valueText

/** A tile as the main screen shows it: lit like in Quick Settings, and whether it's added. */
data class TileCard(
    val tile: TileId,
    val active: Boolean,
    val subtitle: String?,
    val added: Boolean,
)

data class MainUiState(
    /** Android 13+ can add a tile with one tap; older versions only by editing Quick Settings. */
    val canAddTilesHere: Boolean,
    val permissions: Permissions,
    val tiles: List<TileCard>,
    /** The user's choices, which the tune sheets show and change. */
    val defaults: Defaults,
    /** Private DNS: every hostname to offer as the default (saved ones and the one Android has). */
    val hostnames: List<String>,
    /** Private DNS: the hostname Android has, which the "any hostname" default means. */
    val dnsHostname: String?,
    val adbCommand: String,
    /** The popups whose defaults are the current values already: "Use current" has nothing to store. */
    val currentIsDefault: Set<Group> = emptySet(),
    /** The options of each choice this device can do; all of them for a choice that isn't here. */
    val offered: Map<Choice, List<String>> = emptyMap(),
) {
    /** Whether this device leaves [row] something to choose. */
    fun has(row: SettingRow): Boolean = (offered[row.setting]?.size ?: 2) > 1
}

class MainActions(
    val onAddTile: (TileId) -> Unit = {},
    val onOpenPopup: (Group) -> Unit = {},
    val onSetDefault: (Tracked, String) -> Unit = { _, _ -> },
    val onNotify: (Tracked, Boolean) -> Unit = { _, _ -> },
    val onShowRow: (SettingRow, Boolean) -> Unit = { _, _ -> },
    val onUseCurrent: (Group) -> Unit = {},
    val onAllowSystemSettings: () -> Unit = {},
    val onCopyCommand: () -> Unit = {},
    val onAllowNotifications: () -> Unit = {},
    val onOpenPlatformTools: () -> Unit = {},
)

private enum class Page { Home, Permissions, Instructions }

/**
 * The launcher screen: a section per popup, its wide tile with the single tiles below, each drawn
 * like its Quick Settings tile. A tile opens its popup; its tune button sets it up and its plus
 * adds it. Permissions and instructions are pages behind the overflow menu, each with a large
 * title and a Back button; a banner points to the permissions while one is missing. [setUpRequest] opens a tune sheet (from a popup's own
 * tune button).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    state: MainUiState,
    actions: MainActions,
    modifier: Modifier = Modifier,
    setUpRequest: SetUp? = null,
    onSetUpRequestHandled: () -> Unit = {},
) {
    var page by rememberSaveable { mutableStateOf(Page.Home) }
    var menuOpen by rememberSaveable { mutableStateOf(false) }
    var setUpKey by rememberSaveable { mutableStateOf<String?>(null) }
    // The popup's sheet a setting's sheet was opened from: Back returns to it.
    var setUpFrom by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(setUpRequest) {
        if (setUpRequest != null) {
            val permissions = setUpRequest == SetUp.Permissions
            page = if (permissions) Page.Permissions else Page.Home
            setUpKey = if (permissions) null else setUpRequest.key
            setUpFrom = null
            onSetUpRequestHandled()
        }
    }
    Pages(page, onBack = { page = Page.Home }, modifier.fillMaxSize()) { shown ->
        when (shown) {
            Page.Home ->
                HomeScaffold(
                    menuOpen = menuOpen,
                    onMenuOpen = { menuOpen = it },
                    onOpenPage = { page = it },
                ) { HomePage(state, actions, onSetUp = { setUpKey = it.key }) { page = Page.Permissions } }
            Page.Permissions ->
                SettingsScaffold(
                    title = stringResource(R.string.main_section_permissions),
                    backLabel = stringResource(R.string.back),
                    onBack = { page = Page.Home },
                ) { item { PermissionsPage(state, actions) } }
            Page.Instructions ->
                SettingsScaffold(
                    title = stringResource(R.string.main_section_instructions),
                    backLabel = stringResource(R.string.back),
                    onBack = { page = Page.Home },
                ) { item { InstructionsPage(state) } }
        }
    }
    val closeSheet = {
        setUpKey = null
        setUpFrom = null
    }
    val scope = rememberCoroutineScope()
    SetUp.parse(setUpKey)?.let { open ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        // Done slides the sheet away, like a swipe or a tap beside it.
        val done: () -> Unit = {
            scope.launch { sheetState.hide() }.invokeOnCompletion { if (!sheetState.isVisible) closeSheet() }
        }
        // The sheet takes the page's tone, so its tiles stand out like they do on a page.
        // Opened in full: half open, Done sat under the edge of the screen.
        ModalBottomSheet(
            onDismissRequest = closeSheet,
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
            properties = ModalBottomSheetProperties(shouldDismissOnBackPress = setUpFrom == null),
        ) {
            val backToPopup = {
                setUpKey = setUpFrom
                setUpFrom = null
            }
            BackHandler(enabled = setUpFrom != null, onBack = backToPopup)
            AnimatedContent(
                targetState = open,
                transitionSpec = { sharedAxis(forward = targetState is SetUp.Setting) },
                label = "sheet",
            ) { setUp ->
                val fromPopup = remember { setUpFrom != null }
                when (setUp) {
                    is SetUp.Popup ->
                        PopupSheet(
                            setUp.group,
                            state,
                            actions,
                            onSetUp = {
                                setUpFrom = setUp.key
                                setUpKey = it.key
                            },
                            onDone = done,
                        )
                    is SetUp.Setting -> SettingSheet(setUp.setting, state, actions, onBack = backToPopup.takeIf { fromPopup }, onDone = done)
                    SetUp.Permissions -> Unit // A page, never a sheet.
                }
            }
        }
    }
}

/** The home page's frame: the app's name and the overflow menu with the two other pages. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeScaffold(
    menuOpen: Boolean,
    onMenuOpen: (Boolean) -> Unit,
    onOpenPage: (Page) -> Unit,
    content: @Composable () -> Unit,
) {
    // The bar takes a tone once tiles scroll under it, like the other pages' bars.
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                scrollBehavior = scrollBehavior,
                title = {
                    // One word in German: with large text it shrinks instead of breaking.
                    val style = LocalTextStyle.current
                    Text(
                        stringResource(R.string.app_name),
                        autoSize = TextAutoSize.StepBased(minFontSize = 12.sp, maxFontSize = style.fontSize),
                        maxLines = 1,
                    )
                },
                actions = {
                    Box {
                        IconTooltip(stringResource(R.string.main_more)) {
                            IconButton(onClick = { onMenuOpen(true) }, shapes = IconButtonDefaults.shapes()) {
                                Icon(painterResource(R.drawable.ic_more_vert), contentDescription = stringResource(R.string.main_more))
                            }
                        }
                        HomeMenu(menuOpen, onDismiss = { onMenuOpen(false) }) { page ->
                            onMenuOpen(false)
                            onOpenPage(page)
                        }
                    }
                },
            )
        },
    ) { padding ->
        Column(
            // The tiles scroll on behind the navigation bar.
            Modifier
                .padding(top = padding.calculateTopPadding())
                .sidePadding(padding)
                .verticalScroll(rememberScrollState())
                .padding(bottom = padding.calculateBottomPadding())
                .fillMaxWidth()
                .wrapContentWidth(Alignment.CenterHorizontally)
                .widthIn(max = 640.dp)
                .padding(bottom = 32.dp),
        ) { content() }
    }
}

/** The overflow menu, as Material 3 Expressive's menu: rounded, with an icon per page. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeMenu(
    open: Boolean,
    onDismiss: () -> Unit,
    onOpenPage: (Page) -> Unit,
) {
    DropdownMenuPopup(expanded = open, onDismissRequest = onDismiss) {
        // A step above the tiles: Material's own tone hardly stands out from the page in the dark theme.
        DropdownMenuGroup(shapes = MenuDefaults.groupShapes(), containerColor = MaterialTheme.colorScheme.surfaceContainerHigh) {
            DropdownMenuItem(
                onClick = { onOpenPage(Page.Permissions) },
                text = { Text(stringResource(R.string.main_section_permissions)) },
                shape = MenuDefaults.leadingItemShape,
                leadingIcon = { Icon(painterResource(R.drawable.ic_key), contentDescription = null) },
            )
            DropdownMenuItem(
                onClick = { onOpenPage(Page.Instructions) },
                text = { Text(stringResource(R.string.main_section_instructions)) },
                shape = MenuDefaults.trailingItemShape,
                leadingIcon = { Icon(painterResource(R.drawable.ic_info), contentDescription = null) },
            )
        }
    }
}

@Composable
private fun HomePage(
    state: MainUiState,
    actions: MainActions,
    onSetUp: (SetUp) -> Unit,
    onOpenPermissions: () -> Unit,
) {
    AnimatedVisibility(state.permissions.tilesNeedOne) { PermissionBanner(onOpenPermissions) }
    val cards = state.tiles.associateBy { it.tile }
    TileId.sections().forEach { section ->
        Column(
            Modifier.padding(start = 16.dp, end = 16.dp, top = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(titleOf(section.category)),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                // Lined up with the icon and name inside the tiles below.
                modifier = Modifier.padding(start = 16.dp, top = 8.dp).semantics { heading() },
            )
            section.popup?.let { cards[it] }?.let { popup ->
                val group = (popup.tile.kind as TileKind.Popup).group
                WideTile(
                    card = popup,
                    contents = state.defaults.rowsOf(group, state::has).map { stringResource(titleOf(it.setting)) },
                    canAdd = state.canAddTilesHere,
                    onOpen = { actions.onOpenPopup(group) },
                    onSetUp = { onSetUp(SetUp.Popup(group)) },
                    onAdd = { actions.onAddTile(popup.tile) },
                )
            }
            section.tiles.mapNotNull { cards[it] }.chunked(2).forEach { pair ->
                Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { card ->
                        RegularTile(
                            card = card,
                            canAdd = state.canAddTilesHere,
                            onOpen = card.tile.popup?.let { group -> { actions.onOpenPopup(group) } },
                            onSetUp = card.tile.setting?.let { setting -> { onSetUp(SetUp.Setting(setting)) } },
                            onAdd = { actions.onAddTile(card.tile) },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }
    }
}

// ---- Tiles ---------------------------------------------------------------------------------

/**
 * A popup's tile across the width: icon and name, and under the name the settings it bundles
 * ([contents]), so it reads as a group that opens a popup (#25); lit while something in it differs.
 */
@Composable
private fun WideTile(
    card: TileCard,
    contents: List<String>,
    canAdd: Boolean,
    onOpen: () -> Unit,
    onSetUp: () -> Unit,
    onAdd: () -> Unit,
) {
    TileSurface(card, onOpen, Modifier.fillMaxWidth()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.heightIn(min = 64.dp).padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        ) {
            Icon(painterResource(iconOf(card.tile)), contentDescription = null)
            Column(Modifier.weight(1f).padding(horizontal = 12.dp, vertical = 8.dp)) {
                Text(stringResource(labelOf(card.tile)), style = MaterialTheme.typography.titleSmall)
                Text(
                    contents.joinToString(", "),
                    style = MaterialTheme.typography.bodySmall,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            TileButtons(card, canAdd, onSetUp, onAdd)
        }
    }
}

/** A single tile, half the width: icon and buttons on top, name below; lit while it differs or is on. */
@Composable
private fun RegularTile(
    card: TileCard,
    canAdd: Boolean,
    onOpen: (() -> Unit)?,
    onSetUp: (() -> Unit)?,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TileSurface(card, onOpen, modifier) {
        Column(Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.heightIn(min = 48.dp)) {
                Icon(painterResource(iconOf(card.tile)), contentDescription = null)
                Spacer(Modifier.weight(1f))
                TileButtons(card, canAdd, onSetUp, onAdd)
            }
            Text(
                stringResource(labelOf(card.tile)),
                style = MaterialTheme.typography.titleSmall,
                maxLines = if (largeText()) 4 else 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(end = 12.dp),
            )
        }
    }
}

/** A tile's background: lit while active; a tap opens its popup when it has one. */
@Composable
private fun TileSurface(
    card: TileCard,
    onOpen: (() -> Unit)?,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    val container by animateColor(if (card.active) MaterialTheme.colorScheme.primary else TileDefaults.color)
    val onContainer by animateColor(if (card.active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface)
    val addedText = stringResource(if (card.added) R.string.main_tile_added else R.string.main_tile_not_added)
    val openLabel = stringResource(R.string.main_open_popup)
    Surface(
        shape = AppShapes.Item,
        color = container,
        contentColor = onContainer,
        modifier =
            modifier
                .clip(AppShapes.Item)
                .then(
                    if (onOpen != null) Modifier.clickable(onClickLabel = openLabel, role = Role.Button, onClick = onOpen) else Modifier,
                    // Merged also without a click, so a screen reader says the name with its state.
                ).semantics(mergeDescendants = true) { stateDescription = listOfNotNull(card.subtitle, addedText).joinToString(", ") },
    ) { content() }
}

/** The tune button (when the tile has something to set up) and the plus, or a check once added. */
@Composable
private fun TileButtons(
    card: TileCard,
    canAdd: Boolean,
    onSetUp: (() -> Unit)?,
    onAdd: () -> Unit,
) {
    val label = stringResource(labelOf(card.tile))
    if (onSetUp != null) {
        IconTooltip(stringResource(R.string.main_set_up, label)) {
            IconButton(onClick = onSetUp, shapes = IconButtonDefaults.shapes()) {
                Icon(painterResource(R.drawable.ic_tune), contentDescription = stringResource(R.string.main_set_up, label))
            }
        }
    }
    when {
        canAdd -> {
            val name = if (card.added) "$label: ${stringResource(R.string.main_tile_added)}" else stringResource(R.string.main_add_named, label)
            IconTooltip(name) {
                IconButton(onClick = onAdd, shapes = IconButtonDefaults.shapes(), modifier = Modifier.semantics { contentDescription = name }) {
                    AnimatedContent(card.added, transitionSpec = { iconSwap() }, label = "added") { added ->
                        Icon(painterResource(if (added) R.drawable.ic_check else R.drawable.ic_add), contentDescription = null)
                    }
                }
            }
        }
        card.added ->
            Icon(
                painterResource(R.drawable.ic_check),
                contentDescription = stringResource(R.string.main_tile_added),
                modifier = Modifier.padding(12.dp),
            )
    }
}

// ---- Tune sheets ---------------------------------------------------------------------------

/** A popup's setup: which rows it shows, each with its own tune button. */
@Composable
private fun PopupSheet(
    group: Group,
    state: MainUiState,
    actions: MainActions,
    onSetUp: (SetUp) -> Unit,
    onDone: () -> Unit,
) {
    val shown = state.defaults.rowsOf(group, state::has)
    SheetColumn(stringResource(titleOf(group))) {
        SettingsSection(title = stringResource(R.string.preset_rows)) {
            group.rows.filter(state::has).forEach { row ->
                val checked = row in shown
                val canChange = !checked || shown.size > 1
                val tracked = row.setting as? Tracked
                Tile {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .toggleable(value = checked, enabled = canChange, role = Role.Checkbox) { actions.onShowRow(row, it) }
                                .heightIn(min = 56.dp)
                                .padding(start = 16.dp, end = 4.dp),
                    ) {
                        Checkbox(checked = checked, onCheckedChange = null, enabled = canChange)
                        Icon(
                            painterResource(iconOf(row.setting)),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp),
                        )
                        Text(
                            stringResource(titleOf(row.setting)),
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f).padding(vertical = 8.dp),
                        )
                        if (tracked != null) {
                            val name = stringResource(R.string.main_set_up, stringResource(titleOf(tracked)))
                            IconTooltip(name) {
                                IconButton(onClick = { onSetUp(SetUp.Setting(tracked)) }, shapes = IconButtonDefaults.shapes()) {
                                    Icon(painterResource(R.drawable.ic_tune), contentDescription = name)
                                }
                            }
                        }
                    }
                }
            }
        }
        SheetButtons(onDone) { OutlinedButton(onClick = { actions.onUseCurrent(group) }, shapes = ButtonDefaults.shapes(), enabled = group !in state.currentIsDefault) { Text(stringResource(R.string.panel_use_current)) } }
    }
}

/** One setting's setup: its default and whether it notifies. [onBack] returns to the popup's sheet it was opened from. */
@Composable
private fun SettingSheet(
    setting: Tracked,
    state: MainUiState,
    actions: MainActions,
    onBack: (() -> Unit)?,
    onDone: () -> Unit,
) {
    val resources = LocalResources.current
    val default = state.defaults.of(setting)
    SheetColumn(stringResource(titleOf(setting)), onBack) {
        SettingsSection(title = null) {
            when (setting) {
                PrivateDnsSetting -> {
                    val options = listOf(PrivateDnsSetting.OFF, PrivateDnsSetting.AUTOMATIC) + state.hostnames.map(PrivateDnsSetting::hostnameValue)
                    val selected =
                        options.firstOrNull { option ->
                            default == option ||
                                (default == PrivateDnsSetting.ANY_HOSTNAME && PrivateDnsSetting.hostnameOf(option) == state.dnsHostname)
                        }
                    ChoiceSetting(
                        title = stringResource(R.string.preset_default),
                        options = options.map { valueText(resources, setting, it) },
                        selected = options.indexOf(selected),
                        onSelect = { actions.onSetDefault(setting, options[it]) },
                        cancelLabel = stringResource(R.string.dialog_cancel),
                        value = valueText(resources, setting, selected ?: default),
                    )
                }
                is Toggle -> DefaultButtons(listOf(Toggle.OFF, Toggle.ON), default, { valueText(resources, setting, it) }) { actions.onSetDefault(setting, it) }
                is Choice -> {
                    val options = state.offered[setting] ?: setting.options
                    // A single option (Sound, without a vibration motor) leaves nothing to choose.
                    if (options.size > 1) {
                        DefaultButtons(options, default, { valueText(resources, setting, it, short = true) }) {
                            actions.onSetDefault(setting, it)
                        }
                    }
                }
            }
            SwitchSetting(
                title = stringResource(R.string.panel_notify),
                summary = null,
                checked = state.defaults.notifies(setting),
                onCheckedChange = { actions.onNotify(setting, it) },
                warning =
                    stringResource(R.string.main_notify_blocked).takeIf { state.defaults.notifies(setting) && !state.permissions.notifications },
                onWarningClick = actions.onAllowNotifications,
            )
        }
        SheetButtons(onDone)
    }
}

/** A sheet's content: its title, lined up with the text inside the tiles below it. */
@Composable
private fun SheetColumn(
    title: String,
    onBack: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    Column(
        Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.padding(horizontal = if (onBack == null) TileDefaults.Margin + 16.dp else TileDefaults.Margin),
        ) {
            if (onBack != null) BackButton(label = stringResource(R.string.back), onClick = onBack)
            Text(title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        }
        content()
    }
}

@Composable
private fun SheetButtons(
    onDone: () -> Unit,
    start: (@Composable () -> Unit)? = null,
) {
    // Wraps when the text is large, so Done never falls off the edge.
    FlowRow(
        Modifier.fillMaxWidth().padding(start = TileDefaults.Margin, end = TileDefaults.Margin, top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        start?.invoke()
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            Button(onClick = onDone, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.panel_done)) }
        }
    }
}

/** A setting's default out of two to four options, as connected buttons like in the popups. */
@Composable
private fun DefaultButtons(
    options: List<String>,
    selected: String,
    text: (String) -> String,
    onSelect: (String) -> Unit,
) {
    SettingsBlock {
        Text(stringResource(R.string.preset_default), style = MaterialTheme.typography.titleMedium)
        // How the phone was, when the buttons don't offer that (a timeout of 2 minutes).
        if (selected !in options) Text(text(selected), style = MaterialTheme.typography.bodyMedium)
        ChoiceButtons(options = options.map(text), selected = options.indexOf(selected), onSelect = { onSelect(options[it]) })
    }
}

@Composable
private fun PermissionBanner(onOpen: () -> Unit) {
    Surface(
        shape = AppShapes.Group,
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        val open = @Composable {
            TextButton(onClick = onOpen, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.main_banner_open)) }
        }
        Column(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), horizontalAlignment = Alignment.End) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(painterResource(R.drawable.ic_info), contentDescription = null)
                Text(
                    stringResource(R.string.main_banner_permissions),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.weight(1f).padding(horizontal = 16.dp),
                )
                if (!largeText()) open()
            }
            if (largeText()) open()
        }
    }
}

// ---- Permissions page ----------------------------------------------------------------------

@Composable
private fun PermissionsPage(
    state: MainUiState,
    actions: MainActions,
) {
    SettingsSection(title = null) {
        PermissionRow(
            icon = R.drawable.ic_tile_display,
            title = stringResource(R.string.main_permission_system),
            text = stringResource(R.string.main_permission_system_text),
            granted = state.permissions.system,
            onAllow = actions.onAllowSystemSettings,
        )
        PermissionRow(
            icon = R.drawable.ic_notifications,
            title = stringResource(R.string.main_permission_notifications),
            text = stringResource(R.string.main_permission_notifications_text),
            granted = state.permissions.notifications,
            onAllow = actions.onAllowNotifications,
        )
        PermissionRow(
            icon = R.drawable.ic_code,
            title = stringResource(R.string.main_permission_secure),
            text = stringResource(R.string.main_permission_secure_text),
            granted = state.permissions.secure,
            onAllow = null,
        )
    }
    AdbGuide(state.adbCommand, actions)
}

/** What adb is and how to run the command, in Snoozer's words. */
@Composable
private fun AdbGuide(
    command: String,
    actions: MainActions,
) {
    SettingsSection(title = stringResource(R.string.main_adb_title)) {
        SettingsBlock {
            Text(stringResource(R.string.main_adb_what), style = MaterialTheme.typography.bodyMedium)
            OutlinedButton(
                onClick = actions.onOpenPlatformTools,
                shapes = ButtonDefaults.shapes(),
                modifier = Modifier.fillMaxWidth(),
                contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
            ) {
                Icon(painterResource(R.drawable.ic_open_in_new), contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
                Text(stringResource(R.string.main_adb_download), modifier = Modifier.padding(start = ButtonDefaults.IconSpacing))
            }
            NumberedSteps(GuideSteps.split(stringResource(R.string.main_adb_steps)))
            SelectionContainer {
                Text(
                    command,
                    style = MaterialTheme.typography.bodySmall,
                    fontFamily = FontFamily.Monospace,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest, MaterialTheme.shapes.medium)
                            .padding(12.dp),
                )
            }
            FilledTonalButton(onClick = actions.onCopyCommand, shapes = ButtonDefaults.shapes(), modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(R.string.setup_secure_button))
            }
            Text(
                stringResource(R.string.main_adb_keep),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

// ---- Instructions page ---------------------------------------------------------------------

@Composable
private fun InstructionsPage(state: MainUiState) {
    QuickSettingsIllustration(
        tileIcons =
            listOf(
                painterResource(R.drawable.ic_stay_awake),
                null,
                painterResource(R.drawable.ic_sound),
                painterResource(R.drawable.ic_rotation),
            ),
    )
    Guide(
        stringResource(R.string.main_guide_tiles_title),
        stringResource(if (state.canAddTilesHere) R.string.main_guide_tiles_steps else R.string.main_guide_tiles_steps_edit),
    )
    Guide(stringResource(R.string.main_guide_defaults_title), stringResource(R.string.main_guide_defaults_steps))
}

// ---- Shared pieces -------------------------------------------------------------------------

/** One guide: its name as the section label, its steps on a tile. */
@Composable
private fun Guide(
    title: String,
    steps: String,
) {
    SettingsSection(title = title) {
        SettingsBlock { NumberedSteps(GuideSteps.split(steps)) }
    }
}

/** Steps with a number in a primary-coloured circle, like Snoozer's guides. */
@Composable
private fun NumberedSteps(
    steps: List<String>,
    modifier: Modifier = Modifier,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(16.dp)) {
        steps.forEachIndexed { index, step ->
            Row(Modifier.semantics(mergeDescendants = true) {}, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Box(
                    modifier =
                        Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = (index + 1).toString(),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                }
                Text(
                    text = step,
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.weight(1f).align(Alignment.CenterVertically),
                )
            }
        }
    }
}

/** A permission as a tile: what it is for, and a check once allowed or the button that allows it. */
@Composable
private fun PermissionRow(
    @DrawableRes icon: Int,
    title: String,
    text: String,
    granted: Boolean,
    onAllow: (() -> Unit)?,
) {
    val allow: (@Composable () -> Unit)? =
        onAllow?.takeUnless { granted }?.let {
            { FilledTonalButton(onClick = it, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.setup_system_button)) } }
        }
    val check = @Composable {
        Icon(
            painterResource(R.drawable.ic_check_circle),
            contentDescription = stringResource(R.string.main_granted),
            tint = MaterialTheme.colorScheme.primary,
        )
    }
    val below = largeText()
    Tile {
        Column(horizontalAlignment = Alignment.End) {
            TileRow(
                title = title,
                summary = text,
                leading = { Icon(painterResource(icon), contentDescription = null) },
                trailing = if (granted) check else allow.takeUnless { below },
            )
            if (below && allow != null) Box(Modifier.padding(end = 16.dp, bottom = 12.dp)) { allow() }
        }
    }
}

/** With large text a button beside a text leaves it a few letters per line; then it goes below. */
@Composable
private fun largeText(): Boolean = LocalDensity.current.fontScale >= 1.3f

@Preview
@Composable
private fun MainScreenPreview() {
    AppTheme {
        MainScreen(
            MainUiState(
                canAddTilesHere = true,
                permissions = Permissions(system = true, secure = false, notifications = false),
                tiles = TileId.entries.map { TileCard(it, active = it == TileId.AlwaysOn, subtitle = "Default", added = it == TileId.ScreenPopup) },
                defaults = Defaults(),
                hostnames = listOf("dns.example.com"),
                dnsHostname = "dns.example.com",
                adbCommand = "adb shell pm grant to.wim.quicksettings android.permission.WRITE_SECURE_SETTINGS",
            ),
            MainActions(),
        )
    }
}
