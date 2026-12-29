package to.wim.quicksettings.notify

import android.Manifest
import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import to.wim.quicksettings.R
import to.wim.quicksettings.action.ActionActivity
import to.wim.quicksettings.quickSettingsApp
import to.wim.quicksettings.settings.Catalog
import to.wim.quicksettings.settings.Dismissals
import to.wim.quicksettings.settings.Group
import to.wim.quicksettings.settings.Tracked
import to.wim.quicksettings.system.AndroidRawSettings
import to.wim.quicksettings.ui.changeText
import to.wim.quicksettings.ui.iconOf
import to.wim.quicksettings.ui.panel.PanelActivity
import to.wim.quicksettings.ui.titleOf

/**
 * One notification per popup while one of its settings that notify differs from its default
 * (the user chooses per setting, with the tune button on the main screen). Its Reset button puts
 * those back. Plain ongoing notifications, no service.
 */
object Notifications {
    /** Channel ids: the first two are the ones earlier versions created, kept so users' choices stay. */
    private fun channel(group: Group): String =
        when (group) {
            Group.Screen -> "display"
            Group.Network -> "private_dns"
            else -> group.name.lowercase()
        }

    private fun id(group: Group): Int =
        when (group) {
            Group.Screen -> 1
            Group.Network -> 3
            Group.Colour -> 4
            Group.Sound -> 5
            Group.Developer -> 6
        }

    /** The separate timeout notification of earlier versions. */
    private const val OLD_TIMEOUT_ID = 2

    fun createChannels(context: Context) {
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        Group.entries.forEach { group ->
            // LOW: silent, but still shows the status bar icon.
            manager.createNotificationChannel(
                NotificationChannel(channel(group), context.getString(titleOf(group)), NotificationManager.IMPORTANCE_LOW)
                    .apply { setShowBadge(false) },
            )
        }
    }

    /** True when the app may post notifications (runtime permission on Android 13+). */
    fun canPost(context: Context): Boolean {
        val permitted =
            Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        return permitted && NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    /** What each group's notification says now, so the same isn't posted twice. */
    private val posted = mutableMapOf<Group, Any>()

    /**
     * Shows exactly the notifications that match the current settings and defaults. One that was
     * swiped away stays away until its text changes.
     */
    fun update(context: Context) {
        val app = context.quickSettingsApp
        NotificationManagerCompat.from(context).cancel(OLD_TIMEOUT_ID)
        Group.entries.forEach { group ->
            val changes = app.controller.notifiedChanges(group)
            val manager = NotificationManagerCompat.from(context)
            val dismissals = Dismissals(app.repository.memory)
            if (changes.isEmpty()) {
                manager.cancel(id(group))
                posted -= group
                dismissals.stillDismissed(group, null)
                return@forEach
            }
            // Android drops what is posted without permission or to a channel that is off: post again once allowed.
            if (!canPost(context) || manager.getNotificationChannel(channel(group))?.importance == NotificationManager.IMPORTANCE_NONE) {
                posted -= group
                return@forEach
            }
            val text = changes.joinToString(", ") { changeText(context.resources, it, app.controller.encoded(it)) }
            if (dismissals.stillDismissed(group, text)) return@forEach
            val canReset = changes.any { AndroidRawSettings.permissions(context).allows(it.access) }
            val now = listOf(text, canReset)
            if (posted[group] != now && show(context, id(group), build(context, group, changes, text, canReset))) posted[group] = now
        }
    }

    @SuppressLint("MissingPermission") // Checked in update(); SecurityException is caught too.
    private fun show(
        context: Context,
        id: Int,
        notification: Notification,
    ): Boolean =
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
            true
        } catch (_: SecurityException) {
            // Permission revoked between the check and the call.
            false
        }

    private fun build(
        context: Context,
        group: Group,
        changes: List<Tracked>,
        text: String,
        canReset: Boolean,
    ): Notification {
        val openIntent =
            PendingIntent.getActivity(
                context,
                group.ordinal,
                PanelActivity.intent(context, group),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val resetIntent =
            if (context.quickSettingsApp.controller.resetNeedsWindow(changes, Build.VERSION.SDK_INT)) {
                PendingIntent.getActivity(context, group.ordinal, ActionActivity.resetIntent(context, group), flags)
            } else {
                PendingIntent.getBroadcast(context, group.ordinal, ResetReceiver.intent(context, group), flags)
            }
        // On the lock screen, a group with guarded settings says only that something differs, and its
        // Reset asks to unlock first.
        val guarded = group.tracked.any { it in Catalog.guarded }
        val reset =
            NotificationCompat.Action
                .Builder(R.drawable.ic_restart, context.getString(R.string.panel_reset), resetIntent)
                .setAuthenticationRequired(guarded)
                .build()
        val title = context.getString(R.string.notification_changed_title, context.getString(titleOf(group)))
        val onLockScreen =
            NotificationCompat
                .Builder(context, channel(group))
                .setSmallIcon(iconOf(group))
                .setContentTitle(title)
                .setShowWhen(false)
                .build()
        return NotificationCompat
            .Builder(context, channel(group))
            .setSmallIcon(iconOf(group))
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(openIntent)
            .setDeleteIntent(PendingIntent.getBroadcast(context, group.ordinal, ResetReceiver.dismissedIntent(context, group, text), flags))
            // Without the permission it needs, Reset would do nothing.
            .apply { if (canReset) addAction(reset) }
            .setOngoing(true)
            .setSilent(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setLocalOnly(true)
            .setCategory(NotificationCompat.CATEGORY_STATUS)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setVisibility(if (guarded) NotificationCompat.VISIBILITY_PRIVATE else NotificationCompat.VISIBILITY_PUBLIC)
            .setPublicVersion(onLockScreen)
            .build()
    }
}

/** Handles the notifications' Reset buttons, and being swiped away. Not exported: only our PendingIntents reach it. */
class ResetReceiver : BroadcastReceiver() {
    override fun onReceive(
        context: Context,
        intent: Intent,
    ) {
        val group = Group.entries.firstOrNull { it.name == intent.getStringExtra(EXTRA_GROUP) } ?: return
        val app = context.quickSettingsApp
        if (intent.action == ACTION_DISMISSED) {
            intent.getStringExtra(EXTRA_TEXT)?.let { Dismissals(app.repository.memory).dismissed(group, it) }
            return
        }
        if (intent.action != ACTION_RESET) return
        app.controller.resetNotified(group)
        app.sync()
    }

    companion object {
        private const val ACTION_RESET = "to.wim.quicksettings.RESET"
        private const val ACTION_DISMISSED = "to.wim.quicksettings.DISMISSED"
        private const val EXTRA_GROUP = "group"
        private const val EXTRA_TEXT = "text"

        fun intent(
            context: Context,
            group: Group,
        ): Intent = Intent(context, ResetReceiver::class.java).setAction(ACTION_RESET).putExtra(EXTRA_GROUP, group.name)

        /** Sent when the user swipes the notification that says [text] away. */
        fun dismissedIntent(
            context: Context,
            group: Group,
            text: String,
        ): Intent = Intent(context, ResetReceiver::class.java).setAction(ACTION_DISMISSED).putExtra(EXTRA_GROUP, group.name).putExtra(EXTRA_TEXT, text)
    }
}
