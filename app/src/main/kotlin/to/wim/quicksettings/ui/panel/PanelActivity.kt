package to.wim.quicksettings.ui.panel

import android.Manifest
import android.content.BroadcastReceiver
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.mutableStateOf
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.launch
import to.wim.quicksettings.action.changeInAndroid
import to.wim.quicksettings.quickSettingsApp
import to.wim.quicksettings.settings.Catalog
import to.wim.quicksettings.settings.Choice
import to.wim.quicksettings.settings.Group
import to.wim.quicksettings.settings.Hostnames
import to.wim.quicksettings.settings.Level
import to.wim.quicksettings.settings.PrivateDnsSetting
import to.wim.quicksettings.settings.Row as SettingRow
import to.wim.quicksettings.settings.SettingsController
import to.wim.quicksettings.settings.Tracked
import to.wim.quicksettings.system.AndroidRawSettings
import to.wim.quicksettings.tile.TilePreferencesActivity
import to.wim.quicksettings.ui.main.MainActivity
import to.wim.quicksettings.ui.theme.AppTheme

/**
 * A popup, shaped like Android's Quick Settings Internet dialog: one per [Group], opened from its
 * tile, a notification, a long press on a single tile or the main screen. It shows the rows the
 * user chose for it on the main screen. A floating window:
 * tapping outside it closes it.
 */
class PanelActivity : ComponentActivity() {
    private val app get() = quickSettingsApp
    private val uiState = mutableStateOf<PanelUiState?>(null)
    private var group = Group.Screen
    private var askedForNotifications = false

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { app.sync() }

    private val observer =
        object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean) = refresh()
        }

    /** The volume keys, while the Sound popup is open: volumes aren't in Android's settings tables. */
    private val volumeChanges =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context,
                intent: Intent,
            ) = refresh()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        group = groupOf(intent)
        window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        window.setGravity(Gravity.CENTER)
        // Read before the first frame, so the window never shows empty.
        refresh()
        lifecycleScope.launch { app.repository.defaults.drop(1).collect { refresh() } }
        setContent {
            AppTheme {
                uiState.value?.let { state -> PanelScreen(state = state, actions = actions) }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        group = groupOf(intent)
        refresh()
    }

    override fun onResume() {
        super.onResume()
        // Permissions may have been granted in Settings or with adb meanwhile.
        refresh()
        Catalog.all.flatMap { it.keys }.distinct().forEach { (table, key) ->
            contentResolver.registerContentObserver(AndroidRawSettings.uri(table, key), false, observer)
        }
        ContextCompat.registerReceiver(this, volumeChanges, IntentFilter(VOLUME_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        app.sync()
    }

    override fun onPause() {
        unregisterReceiver(volumeChanges)
        contentResolver.unregisterContentObserver(observer)
        super.onPause()
    }

    private val actions =
        PanelActions(
            onToggle = { toggle, on ->
                change { app.controller.set(toggle, on) }
                if (app.controller.read(toggle) != on) changeInAndroid(listOf(toggle))
            },
            onSelect = { choice, value ->
                change { app.controller.select(choice, value) }
                if (app.controller.read(choice) != value) changeInAndroid(listOf(choice))
            },
            // Called for every step of a drag: notifications and tiles follow once it ends.
            onLevel = { level, position -> change(sync = false) { app.controller.setLevel(level, position) } },
            onLevelFinished = { change { } },
            onWrite = { setting, value -> change { app.controller.write(setting, value) } },
            onAddHostname = ::addHostname,
            onRemoveHostname = {
                app.controller.hostnameRemoved(it)
                app.repository.removeHostname(it)
            },
            onSetUp = {
                startActivity(MainActivity.setUpIntent(this, group))
                finish()
            },
            onReset = {
                change { app.controller.reset(group) }
                changeInAndroid(app.controller.changes(group))
            },
            onAllowSystemSettings = ::openWriteSettings,
            onCopyCommand = ::copyAdbCommand,
            onOpenInstructions = {
                startActivity(MainActivity.permissionsIntent(this))
                finish()
            },
            onOpenSettings = { runCatching { startActivity(Intent(TilePreferencesActivity.settingsAction(group))) } },
            onDone = ::finish,
        )

    private fun refresh() {
        val defaults = app.repository.defaults.value
        val c = app.controller
        val permissions = AndroidRawSettings.permissions(this)
        uiState.value =
            PanelUiState(
                group = group,
                rows =
                    defaults.rowsOf(group) { it.hasChoice(c) }.map { row ->
                        val tracked = row.setting as? Tracked
                        RowState(
                            row = row,
                            value = tracked?.let { c.encoded(it) },
                            changed = tracked?.let { c.isChanged(it) } ?: false,
                            position = (row.setting as? Level)?.let { c.read(it) },
                            levelPosition = row.level?.let { c.read(it) },
                            steps = (row.setting as? Level)?.let { c.steps(it) },
                            options = (row.setting as? Choice)?.let { c.offered(it) }.orEmpty(),
                        )
                    },
                hasChanges = c.changes(group).any { permissions.allows(it.access) },
                hostnames = Hostnames.merge(defaults.hostnames, c.dnsHostname(), PrivateDnsSetting.hostnameOf(defaults.of(PrivateDnsSetting))),
                savedHostnames = defaults.hostnames,
                permissions = permissions,
                adbCommand = adbCommand(),
            )
    }

    /** Without a vibration motor there is only Sound: nothing to choose, unless the device is silent. */
    private fun SettingRow.hasChoice(c: SettingsController): Boolean {
        val choice = setting as? Choice ?: return true
        val offered = c.offered(choice)
        return offered.size > 1 || c.read(choice) !in offered
    }

    private fun addHostname(input: String): Boolean {
        val name = Hostnames.clean(input)
        if (!Hostnames.isValid(name)) return false
        app.repository.addHostname(name)
        change { app.controller.write(PrivateDnsSetting, PrivateDnsSetting.hostnameValue(name)) }
        return true
    }

    private fun change(
        sync: Boolean = true,
        block: () -> Unit,
    ) {
        block()
        refresh()
        if (sync) {
            app.sync()
            if (app.controller.notifiedChanges(group).isNotEmpty()) askForNotifications()
        }
    }

    /** The notifications need permission on Android 13+; ask the first time they're useful. */
    private fun askForNotifications() {
        if (askedForNotifications || Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED) return
        askedForNotifications = true
        notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun openWriteSettings() {
        runCatching {
            startActivity(Intent(Settings.ACTION_MANAGE_WRITE_SETTINGS, "package:$packageName".toUri()))
        }
    }

    private fun adbCommand() = adbCommand(packageName)

    private fun copyAdbCommand() {
        getSystemService(ClipboardManager::class.java)
            ?.setPrimaryClip(ClipData.newPlainText("adb", adbCommand()))
    }

    companion object {
        private const val EXTRA_GROUP = "group"

        /** Sent by Android on every volume change; not a public constant. */
        private const val VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"

        fun intent(
            context: Context,
            group: Group,
        ): Intent =
            Intent(context, PanelActivity::class.java)
                .putExtra(EXTRA_GROUP, group.name)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)

        private fun groupOf(intent: Intent?): Group =
            Group.entries.firstOrNull { it.name == intent?.getStringExtra(EXTRA_GROUP) } ?: Group.Screen

        /** The one-time command that grants WRITE_SECURE_SETTINGS. */
        fun adbCommand(packageName: String) = "adb shell pm grant $packageName android.permission.WRITE_SECURE_SETTINGS"
    }
}
