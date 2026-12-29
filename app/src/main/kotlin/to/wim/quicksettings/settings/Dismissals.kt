package to.wim.quicksettings.settings

/**
 * Which notifications the user swiped away, with the text they had. Kept in [memory], because
 * Android stops the app in between and a tile would otherwise bring the notification back.
 */
class Dismissals(
    private val memory: Memory,
) {
    fun dismissed(
        group: Group,
        text: String,
    ) = memory.remember(key(group), text)

    /** Whether [text] was swiped away. Anything else is news, and forgets it; so does null (nothing differs). */
    fun stillDismissed(
        group: Group,
        text: String?,
    ): Boolean {
        val before = memory.recall(key(group)) ?: return false
        if (before == text) return true
        memory.remember(key(group), null)
        return false
    }

    private fun key(group: Group) = "dismissed_${group.name}"
}
