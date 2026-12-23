package to.wim.quicksettings.action

import android.app.Activity
import android.content.Intent
import to.wim.quicksettings.quickSettingsApp
import to.wim.quicksettings.settings.Catalog
import to.wim.quicksettings.settings.Group
import to.wim.quicksettings.settings.Tracked
import to.wim.quicksettings.system.AndroidRawSettings
import to.wim.quicksettings.tile.TilePreferencesActivity

/** Android refused the app's change to [refused]: shows where the first of them can be changed. */
fun Activity.changeInAndroid(refused: List<Tracked>) {
    val permissions = AndroidRawSettings.permissions(this)
    when (refused.firstOrNull { it in listOf(Catalog.Ringer, Catalog.TouchVibration) && permissions.allows(it.access) }) {
        Catalog.Ringer -> quickSettingsApp.audio.showPanel()
        Catalog.TouchVibration -> runCatching { startActivity(Intent(TilePreferencesActivity.settingsAction(Group.Sound))) }
        else -> Unit
    }
}
