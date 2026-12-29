package to.wim.quicksettings.action

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.view.inputmethod.InputMethodManager
import to.wim.quicksettings.quickSettingsApp
import to.wim.quicksettings.settings.Group
import to.wim.quicksettings.settings.TileId
import to.wim.quicksettings.settings.TileKind

/**
 * Invisible activity behind the Keyboard and Volume tiles. Starting it closes the shade, so
 * Android's own picker or volume panel shows on top. The keyboard picker needs a focused window,
 * so this stays (transparent) until the picker closes. It also changes the ringer for its tile
 * (Android 17 and later) and for a notification's Reset: Android 17 ignores that without a window.
 */
class ActionActivity : Activity() {
    private var pickerShown = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Turning the phone builds this again under the open picker: don't open a second one.
        pickerShown = savedInstanceState?.getBoolean(STATE_PICKER_SHOWN) ?: false
        if (intent?.action !in listOf(ACTION_KEYBOARD, ACTION_VOLUME, ACTION_RINGER, ACTION_RESET)) finish()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_PICKER_SHOWN, pickerShown)
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus || isFinishing) return
        val app = quickSettingsApp
        when (intent?.action) {
            ACTION_RINGER -> if (!app.controller.tap(TileId.Ringer)) app.audio.showPanel()
            ACTION_VOLUME -> app.audio.showPanel()
            ACTION_RESET ->
                Group.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_GROUP) }?.let { group ->
                    app.controller.resetNotified(group)
                    changeInAndroid(app.controller.notifiedChanges(group))
                }
            else -> {
                showPicker()
                return
            }
        }
        app.sync()
        finish()
    }

    private fun showPicker() {
        if (pickerShown) {
            // Focus came back: the picker was closed.
            finish()
        } else {
            pickerShown = true
            getSystemService(InputMethodManager::class.java)?.showInputMethodPicker() ?: finish()
        }
    }

    companion object {
        private const val ACTION_KEYBOARD = "to.wim.quicksettings.action.KEYBOARD_PICKER"
        private const val ACTION_VOLUME = "to.wim.quicksettings.action.VOLUME_PANEL"
        private const val ACTION_RINGER = "to.wim.quicksettings.action.RINGER"
        private const val ACTION_RESET = "to.wim.quicksettings.action.RESET"
        private const val EXTRA_GROUP = "group"
        private const val STATE_PICKER_SHOWN = "picker_shown"

        fun intent(
            context: Context,
            kind: TileKind,
        ): Intent =
            intent(
                context,
                when (kind) {
                    TileKind.Volume -> ACTION_VOLUME
                    is TileKind.Cycle -> ACTION_RINGER
                    else -> ACTION_KEYBOARD
                },
            )

        /** Puts back what [group]'s notification lists. */
        fun resetIntent(
            context: Context,
            group: Group,
        ): Intent = intent(context, ACTION_RESET).putExtra(EXTRA_GROUP, group.name)

        private fun intent(
            context: Context,
            action: String,
        ): Intent = Intent(context, ActionActivity::class.java).setAction(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
