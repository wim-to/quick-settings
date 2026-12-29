package to.wim.quicksettings.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import to.wim.quicksettings.R
import to.wim.quicksettings.settings.adbCommand
import to.wim.quicksettings.system.AndroidRawSettings
import to.wim.quicksettings.system.userNumber

/** The one-time command for this app and this Android user. */
fun adbCommand(context: Context): String = adbCommand(context.packageName, userNumber())

/** Puts the one-time command on the clipboard. Android 13 and later say so themselves. */
fun copyAdbCommand(context: Context) {
    context.getSystemService(ClipboardManager::class.java)?.setPrimaryClip(ClipData.newPlainText("adb", adbCommand(context)))
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) Toast.makeText(context, R.string.copied, Toast.LENGTH_SHORT).show()
}

/**
 * Calls [granted] when the one-time command is run while this screen is open. Android doesn't tell
 * an app about it, and the screen would go on saying that the permission is missing.
 */
fun ComponentActivity.onSecureGranted(granted: () -> Unit) {
    lifecycleScope.launch {
        repeatOnLifecycle(Lifecycle.State.RESUMED) {
            if (AndroidRawSettings.canWriteSecure(this@onSecureGranted)) return@repeatOnLifecycle
            while (!AndroidRawSettings.canWriteSecure(this@onSecureGranted)) delay(CHECK_MS)
            granted()
        }
    }
}

private const val CHECK_MS = 1_000L
