package to.wim.quicksettings.settings

/** Faster than anyone can read a question and tap. */
private const val BLINK_MS = 400L

/**
 * Android stops showing a question after a few refusals and answers "no" by itself, at once. Then
 * the app has to say what to do instead; after a person's own "no" it stays quiet.
 */
fun answeredWithoutAsking(
    askedAt: Long,
    answeredAt: Long,
): Boolean = answeredAt - askedAt < BLINK_MS

/** The one-time command that grants WRITE_SECURE_SETTINGS. Without a user, adb means the phone's first one (0). */
fun adbCommand(
    packageName: String,
    user: Int,
): String {
    val forUser = if (user == 0) "" else "--user $user "
    return "adb shell pm grant $forUser$packageName android.permission.WRITE_SECURE_SETTINGS"
}
