package to.wim.quicksettings.ui.main

import android.Manifest
import android.app.StatusBarManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.database.ContentObserver
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.compose.runtime.mutableStateOf
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import to.wim.quicksettings.R
import to.wim.quicksettings.quickSettingsApp
import to.wim.quicksettings.settings.Catalog
import to.wim.quicksettings.settings.Choice
import to.wim.quicksettings.settings.Group
import to.wim.quicksettings.settings.Hostnames
import to.wim.quicksettings.settings.PrivateDnsSetting
import to.wim.quicksettings.settings.TileId
import to.wim.quicksettings.settings.answeredWithoutAsking
import to.wim.quicksettings.system.AndroidRawSettings
import to.wim.quicksettings.tile.TileLook
import to.wim.quicksettings.tile.serviceOf
import to.wim.quicksettings.ui.adbCommand
import to.wim.quicksettings.ui.copyAdbCommand
import to.wim.quicksettings.ui.iconOf
import to.wim.quicksettings.ui.labelOf
import to.wim.quicksettings.ui.onSecureGranted
import to.wim.quicksettings.ui.panel.PanelActivity
import to.wim.quicksettings.ui.theme.AppTheme

/** The launcher screen: every tile and popup, ready to add and set up, plus permissions and instructions. */
class MainActivity : ComponentActivity() {
    private val uiState = mutableStateOf<MainUiState?>(null)

    /** A tune sheet asked for in the intent (a popup's own tune button). */
    private val setUpRequest = mutableStateOf<SetUp?>(null)

    private val observer =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = refresh()
        }

    /** When Android was last asked to show a question. */
    private var askedAt = 0L
    private var asking = false

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            asking = false
            // Android stops asking after two refusals and answers "no" at once: go to Settings then.
            if (!granted && answeredWithoutAsking(askedAt, SystemClock.elapsedRealtime())) openNotificationSettings()
            refresh()
            quickSettingsApp.sync()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        // Reopened from Recents, the old intent has had its turn.
        val fromRecents = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (savedInstanceState == null && !fromRecents) setUpRequest.value = setUpOf(intent)
        refresh()
        val repository = quickSettingsApp.repository
        lifecycleScope.launch { repository.defaults.combine(repository.addedTiles) { _, _ -> }.collect { refresh() } }
        onSecureGranted {
            refresh()
            quickSettingsApp.sync()
        }
        setContent {
            AppTheme {
                uiState.value?.let { state ->
                    MainScreen(
                        state = state,
                        setUpRequest = setUpRequest.value,
                        onSetUpRequestHandled = { setUpRequest.value = null },
                        actions =
                            MainActions(
                                onAddTile = ::addTile,
                                onOpenPopup = { open(PanelActivity.intent(this, it)) },
                                onSetDefault = { setting, value -> repository.setDefault(setting, value) },
                                onNotify = { setting, on -> repository.update { it.withNotify(setting, on) } },
                                onShowRow = { row, shown -> repository.update { it.withRow(row, shown) } },
                                onUseCurrent = { group -> repository.update { quickSettingsApp.controller.currentAsDefaults(group, it) } },
                                onAllowSystemSettings = {
                                    open(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, "package:$packageName".toUri()))
                                },
                                onCopyCommand = { copyAdbCommand(this) },
                                onAllowNotifications = ::allowNotifications,
                                onOpenPlatformTools = { open(Intent(Intent.ACTION_VIEW, PLATFORM_TOOLS.toUri())) },
                            ),
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        setUpRequest.value = setUpOf(intent)
    }

    override fun onResume() {
        super.onResume()
        // Permissions and settings may have changed in Settings or with adb meanwhile.
        refresh()
        // A tile in the shade changes settings without pausing this screen.
        Catalog.all.flatMap { it.keys }.distinct().forEach { (table, key) ->
            contentResolver.registerContentObserver(AndroidRawSettings.uri(table, key), false, observer)
        }
        quickSettingsApp.sync()
    }

    override fun onPause() {
        contentResolver.unregisterContentObserver(observer)
        super.onPause()
    }

    private fun refresh() {
        val added = quickSettingsApp.repository.addedTiles.value
        val defaults = quickSettingsApp.repository.defaults.value
        val dnsHostname = quickSettingsApp.controller.dnsHostname()
        uiState.value =
            MainUiState(
                canAddTilesHere = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                permissions = AndroidRawSettings.permissions(this),
                tiles =
                    TileId.entries.map { tile ->
                        val look = TileLook.of(this, tile)
                        TileCard(tile, look.active, look.subtitle, added = tile in added)
                    },
                defaults = defaults,
                offered = Catalog.all.filterIsInstance<Choice>().associateWith { quickSettingsApp.controller.offered(it) },
                hostnames = Hostnames.merge(defaults.hostnames, dnsHostname, PrivateDnsSetting.hostnameOf(defaults.of(PrivateDnsSetting))),
                dnsHostname = dnsHostname,
                currentIsDefault = Group.entries.filter { quickSettingsApp.controller.currentAsDefaults(it, defaults) == defaults }.toSet(),
                adbCommand = adbCommand(this),
            )
    }

    private fun addTile(tile: TileId) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) requestTile(tile)
    }

    @RequiresApi(Build.VERSION_CODES.TIRAMISU)
    private fun requestTile(tile: TileId) {
        val asked = SystemClock.elapsedRealtime()
        getSystemService(StatusBarManager::class.java)?.requestAddTileService(
            ComponentName(this, serviceOf(tile)),
            getString(labelOf(tile)),
            Icon.createWithResource(this, iconOf(tile)),
            mainExecutor,
        ) { result ->
            if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ADDED ||
                result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_ALREADY_ADDED
            ) {
                quickSettingsApp.repository.setAdded(tile, true)
            } else if (result == StatusBarManager.TILE_ADD_REQUEST_RESULT_TILE_NOT_ADDED && answeredWithoutAsking(asked, SystemClock.elapsedRealtime())) {
                Toast.makeText(this, R.string.main_add_by_hand, Toast.LENGTH_LONG).show()
            }
        }
    }

    private fun allowNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PERMISSION_GRANTED
        ) {
            // Android answers a second tap itself, at once.
            if (asking) return
            asking = true
            askedAt = SystemClock.elapsedRealtime()
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            // Permission given but notifications switched off in Settings.
            openNotificationSettings()
        }
    }

    private fun openNotificationSettings() =
        open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName))

    private fun open(intent: Intent) {
        runCatching { startActivity(intent) }
    }

    companion object {
        /** Google's download page for adb (Android SDK Platform-Tools). Opens in the browser. */
        private const val PLATFORM_TOOLS = "https://developer.android.com/tools/releases/platform-tools"

        private const val EXTRA_SET_UP = "set_up"

        /** Any app can start this screen, also with extras that can't be read. */
        private fun setUpOf(intent: Intent?): SetUp? = SetUp.parse(runCatching { intent?.getStringExtra(EXTRA_SET_UP) }.getOrNull())

        fun intent(context: Context): Intent =
            Intent(context, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)

        /** Opens the main screen with [group]'s tune sheet. */
        fun setUpIntent(
            context: Context,
            group: Group,
        ): Intent = intent(context).putExtra(EXTRA_SET_UP, SetUp.Popup(group).key)

        /** Opens the Permissions page, with the steps for the one-time command. */
        fun permissionsIntent(context: Context): Intent = intent(context).putExtra(EXTRA_SET_UP, SetUp.Permissions.key)
    }
}
