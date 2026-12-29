package to.wim.quicksettings.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AskingTest {
    @Test
    fun `an answer within a blink came from Android, not from a person`() {
        assertTrue(answeredWithoutAsking(askedAt = 1_000, answeredAt = 1_050))
        assertFalse(answeredWithoutAsking(askedAt = 1_000, answeredAt = 2_000))
    }

    @Test
    fun `an answer after the screen was built again counts as a person's`() {
        assertFalse(answeredWithoutAsking(askedAt = 0, answeredAt = 500_000))
    }

    @Test
    fun `the command names the user when it isn't the phone's first one`() {
        assertEquals("adb shell pm grant app android.permission.WRITE_SECURE_SETTINGS", adbCommand("app", user = 0))
        assertEquals("adb shell pm grant --user 10 app android.permission.WRITE_SECURE_SETTINGS", adbCommand("app", user = 10))
    }
}
