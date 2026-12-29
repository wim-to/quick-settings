package to.wim.quicksettings.settings

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DismissalsTest {
    private val dismissals = Dismissals(FakeMemory())

    @Test
    fun `a swiped-away notification stays away while it says the same`() {
        dismissals.dismissed(Group.Screen, "Rotation: Portrait")
        assertTrue(dismissals.stillDismissed(Group.Screen, "Rotation: Portrait"))
        assertTrue(dismissals.stillDismissed(Group.Screen, "Rotation: Portrait"))
        assertFalse(dismissals.stillDismissed(Group.Sound, "Rotation: Portrait"))
    }

    @Test
    fun `it comes back once it said something else or nothing differed`() {
        dismissals.dismissed(Group.Screen, "Rotation: Portrait")
        assertFalse(dismissals.stillDismissed(Group.Screen, "Rotation: Landscape"))
        assertFalse(dismissals.stillDismissed(Group.Screen, "Rotation: Portrait"))
        dismissals.dismissed(Group.Screen, "Rotation: Portrait")
        assertFalse(dismissals.stillDismissed(Group.Screen, null))
        assertFalse(dismissals.stillDismissed(Group.Screen, "Rotation: Portrait"))
    }
}
