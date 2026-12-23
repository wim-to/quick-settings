package to.wim.quicksettings.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsControllerTest {
    private var defaults = Defaults()

    /** A phone with Android's 1-minute timeout (always set on a real phone), plus [values]. */
    private fun controller(vararg values: Pair<String, String>): Pair<SettingsController, FakeRaw> {
        val (d, raw) = device("system/screen_off_timeout" to "60000", *values)
        return SettingsController(d) { defaults } to raw
    }

    @Test
    fun `nothing changed at Android's defaults`() {
        val (c, _) = controller("global/private_dns_mode" to "hostname", "global/private_dns_specifier" to "a.com")
        Group.entries.forEach { assertEquals(it.name, emptyList<Tracked>(), c.changes(it)) }
    }

    @Test
    fun `changes are listed in popup order`() {
        val (c, _) = controller("secure/doze_always_on" to "1", "system/screen_brightness_mode" to "0")
        assertEquals(listOf(Catalog.BrightnessMode, Catalog.AlwaysOn), c.changes(Group.Screen))
    }

    @Test
    fun `a user default turns a change into the normal state`() {
        val (c, _) = controller("secure/doze_always_on" to "1")
        defaults = defaults.with(Catalog.AlwaysOn, Toggle.ON)
        assertTrue(c.changes(Group.Screen).isEmpty())
    }

    @Test
    fun `a timeout set elsewhere counts as changed`() {
        val (c, _) = controller("system/screen_off_timeout" to "120000")
        assertEquals(listOf(Catalog.Timeout), c.changes(Group.Screen))
    }

    @Test
    fun `reset writes the defaults of only what changed`() {
        val (c, raw) = controller("secure/doze_always_on" to "1", "system/screen_brightness_mode" to "0")
        c.reset(Group.Screen)
        assertEquals(listOf("system/screen_brightness_mode=1", "secure/doze_always_on=0"), raw.writes)
        assertTrue(c.changes(Group.Screen).isEmpty())
    }

    @Test
    fun `reset uses the user's defaults`() {
        defaults = defaults.with(Catalog.Timeout, Catalog.TIMEOUT_5_MIN)
        val (c, raw) = controller("system/screen_off_timeout" to "60000")
        c.reset(Group.Screen)
        assertEquals(listOf("system/screen_off_timeout=300000"), raw.writes)
    }

    @Test
    fun `toggle returns the new state`() {
        val (c, _) = controller()
        assertTrue(c.toggle(Catalog.AlwaysOn))
        assertFalse(c.toggle(Catalog.AlwaysOn))
    }

    @Test
    fun `cycle steps through the options and wraps`() {
        val (c, _) = controller("global/window_animation_scale" to "1")
        assertEquals(Catalog.ANIMATIONS_OFF, c.cycle(Catalog.Animations))
        assertEquals(Catalog.ANIMATIONS_HALF, c.cycle(Catalog.Animations))
        assertEquals(Catalog.ANIMATIONS_NORMAL, c.cycle(Catalog.Animations))
    }

    @Test
    fun `cycle from an unknown value starts at the first option`() {
        val (c, _) = controller("system/user_rotation" to "2")
        assertEquals(Catalog.ROTATION_AUTO, c.cycle(Catalog.Rotation))
    }

    @Test
    fun `timeout toggles between the default and 30 minutes`() {
        val (c, raw) = controller("system/screen_off_timeout" to "60000")
        assertTrue(c.toggleTimeout())
        assertEquals("1800000", raw.values["system/screen_off_timeout"])
        assertFalse(c.toggleTimeout())
        assertEquals("60000", raw.values["system/screen_off_timeout"])
    }

    @Test
    fun `with 30 minutes as default the timeout toggles to 1 minute`() {
        defaults = defaults.with(Catalog.Timeout, Catalog.TIMEOUT_30_MIN)
        val (c, raw) = controller("system/screen_off_timeout" to "1800000")
        assertTrue(c.toggleTimeout())
        assertEquals("60000", raw.values["system/screen_off_timeout"])
    }

    @Test
    fun `a timeout set elsewhere toggles back to the default`() {
        val (c, raw) = controller("system/screen_off_timeout" to "120000")
        assertFalse(c.toggleTimeout())
        assertEquals("60000", raw.values["system/screen_off_timeout"])
    }

    @Test
    fun `dns toggles from a hostname to Automatic and back`() {
        val (c, raw) = controller("global/private_dns_mode" to "hostname", "global/private_dns_specifier" to "a.com")
        assertTrue(c.toggleDns())
        assertEquals("opportunistic", raw.values["global/private_dns_mode"])
        assertFalse(c.dnsOnHostname())
        assertTrue(c.toggleDns())
        assertEquals("hostname", raw.values["global/private_dns_mode"])
        assertTrue(c.dnsOnHostname())
    }

    @Test
    fun `dns toggles to the default's hostname`() {
        defaults = defaults.with(Catalog.PrivateDns, "hostname:b.com")
        val (c, raw) = controller("global/private_dns_mode" to "off", "global/private_dns_specifier" to "a.com")
        assertTrue(c.toggleDns())
        assertEquals("b.com", raw.values["global/private_dns_specifier"])
    }

    @Test
    fun `dns without any hostname changes nothing`() {
        val (c, raw) = controller("global/private_dns_mode" to "opportunistic")
        assertFalse(c.toggleDns())
        assertTrue(raw.writes.isEmpty())
    }

    @Test
    fun `current values become defaults, app defaults are not stored`() {
        val (c, _) = controller("secure/doze_always_on" to "1", "system/screen_off_timeout" to "120000")
        val saved = c.currentAsDefaults(Group.Screen)
        assertEquals(mapOf("always_on" to "on", "timeout" to "120000"), saved.values)
    }

    @Test
    fun `the first start takes the defaults from the phone`() {
        val (c, _) =
            controller(
                "system/screen_off_timeout" to "120000",
                "system/accelerometer_rotation" to "1",
                "secure/doze_always_on" to "1",
                "system/screen_brightness_mode" to "0",
                "global/private_dns_mode" to "opportunistic",
            )
        val seeded = c.seedDefaults()
        assertTrue(seeded.seeded)
        assertEquals("120000", seeded.values["timeout"])
        assertEquals("on", seeded.values["always_on"])
        assertEquals("manual", seeded.values["brightness"])
        assertEquals(PrivateDnsSetting.AUTOMATIC, seeded.values["private_dns"])
        defaults = seeded
        Group.entries.forEach { assertEquals(it.name, emptyList<Tracked>(), c.changes(it)) }
    }

    @Test
    fun `debugging and Night Light that happen to be on don't become normal, so Reset never switches them on`() {
        val (c, raw) = controller("global/adb_enabled" to "1", "global/adb_wifi_enabled" to "1", "secure/night_display_activated" to "1")
        defaults = c.seedDefaults()
        assertEquals(listOf(Catalog.UsbDebugging, Catalog.WirelessDebugging), c.changes(Group.Developer))
        listOf("global/adb_enabled", "global/adb_wifi_enabled", "secure/night_display_activated").forEach { raw.values[it] = "0" }
        Group.entries.forEach(c::reset)
        listOf("global/adb_enabled", "global/adb_wifi_enabled", "secure/night_display_activated").forEach { assertEquals(it, "0", raw.values[it]) }
    }

    @Test
    fun `a timeout the app doesn't offer can be normal and comes back`() {
        val (c, raw) = controller("system/screen_off_timeout" to "120000")
        defaults = c.seedDefaults()
        assertFalse(c.isChanged(Catalog.Timeout))
        assertTrue(c.toggleTimeout())
        assertEquals("1800000", raw.values["system/screen_off_timeout"])
        c.reset(Group.Screen)
        assertEquals("120000", raw.values["system/screen_off_timeout"])
    }

    @Test
    fun `another animation speed keeps the app's default`() {
        val (c, _) = controller("global/window_animation_scale" to "3")
        assertFalse("animations" in c.seedDefaults().values)
    }

    @Test
    fun `a row left out of the popup no longer lights it up`() {
        val (c, _) = controller("secure/doze_always_on" to "1")
        assertEquals(listOf(Catalog.AlwaysOn), c.changes(Group.Screen))
        defaults = defaults.withRow(Group.Screen.rows.first { it.setting == Catalog.AlwaysOn }, shown = false)
        assertTrue(c.changes(Group.Screen).isEmpty())
    }

    @Test
    fun `the notification lists only settings that notify`() {
        val (c, raw) = controller("secure/doze_always_on" to "1", "secure/doze_tap_gesture" to "0")
        assertEquals(listOf(Catalog.AlwaysOn, Catalog.TapToWake), c.notifiedChanges(Group.Screen))
        defaults = defaults.withNotify(Catalog.TapToWake, false)
        assertEquals(listOf(Catalog.AlwaysOn), c.notifiedChanges(Group.Screen))
        c.resetNotified(Group.Screen)
        assertEquals("0", raw.values["secure/doze_always_on"])
        assertEquals("0", raw.values["secure/doze_tap_gesture"])
    }

    @Test
    fun `a tap on a tile changes its setting`() {
        val (c, raw) = controller()
        assertTrue(c.tap(TileId.AlwaysOn))
        assertEquals("1", raw.values["secure/doze_always_on"])
        assertTrue(c.tap(TileId.Timeout))
        assertEquals("1800000", raw.values["system/screen_off_timeout"])
        assertTrue(c.tap(TileId.Ringer))
        assertFalse(c.tap(TileId.PrivateDns))
        assertFalse(c.tap(TileId.Keyboard))
    }

    @Test
    fun `a tap Android refuses says so`() {
        val audio = FakeAudio(RingerMode.Silent).apply { refuseRinger = true }
        val c = SettingsController(device("system/haptic_feedback_intensity" to "0", audio = audio).first) { defaults }
        assertFalse(c.tap(TileId.Ringer))
        assertFalse(c.tap(TileId.TouchVibration))
        audio.refuseRinger = false
        assertTrue(c.tap(TileId.Ringer))
    }

    @Test
    fun `a hostname that gets replaced is kept`() {
        val kept = mutableListOf<String>()
        val (d, _) = device("global/private_dns_mode" to "hostname", "global/private_dns_specifier" to "Typed.example.com")
        val c = SettingsController(d, kept::add) { defaults }
        c.write(PrivateDnsSetting, PrivateDnsSetting.AUTOMATIC)
        c.write(PrivateDnsSetting, "hostname:typed.example.com")
        assertEquals(emptyList<String>(), kept)
        c.write(PrivateDnsSetting, "hostname:b.com")
        assertEquals(listOf("typed.example.com"), kept)
        defaults = defaults.with(Catalog.PrivateDns, "hostname:c.com")
        c.reset(PrivateDnsSetting)
        assertEquals(listOf("typed.example.com", "b.com"), kept)
        c.toggleDns()
        defaults = defaults.with(Catalog.PrivateDns, "hostname:d.com")
        c.toggleDns()
        assertEquals(listOf("typed.example.com", "b.com", "c.com"), kept)
    }

    @Test
    fun `a hostname the user removed is not saved again`() {
        val kept = mutableListOf<String>()
        val (d, _) = device("global/private_dns_mode" to "opportunistic", "global/private_dns_specifier" to "a.com")
        val c = SettingsController(d, kept::add) { defaults }
        c.hostnameRemoved("a.com")
        c.write(PrivateDnsSetting, "hostname:b.com")
        assertEquals(emptyList<String>(), kept)
        c.write(PrivateDnsSetting, "hostname:a.com")
        c.write(PrivateDnsSetting, "hostname:b.com")
        assertEquals(listOf("b.com", "a.com"), kept)
    }

    @Test
    fun `reset from a notification needs a window for what Android may refuse`() {
        val audio = FakeAudio(RingerMode.Vibrate)
        val c = SettingsController(device("system/haptic_feedback_intensity" to "0", audio = audio).first) { defaults }
        assertFalse(c.resetNeedsWindow(listOf(Catalog.Ringer), 36))
        assertTrue(c.resetNeedsWindow(listOf(Catalog.Ringer), 37))
        assertFalse(c.resetNeedsWindow(listOf(Catalog.HeadsUp), 37))
        assertTrue(c.resetNeedsWindow(listOf(Catalog.TouchVibration), 36))
        audio.ringerMode = RingerMode.Silent
        assertTrue(c.resetNeedsWindow(listOf(Catalog.Ringer), 36))
    }

    @Test
    fun `the ringer tile changes nothing without a vibration motor`() {
        val audio = FakeAudio().apply { canVibrate = false }
        val c = SettingsController(device(audio = audio).first) { defaults }
        assertFalse(c.tap(TileId.Ringer))
        assertEquals(RingerMode.Normal, audio.ringerMode)
        audio.ringerMode = RingerMode.Silent
        assertTrue(c.tap(TileId.Ringer))
        assertEquals(RingerMode.Normal, audio.ringerMode)
    }

    @Test
    fun `a Vibrate default from another device doesn't count without a vibration motor`() {
        defaults = defaults.with(Catalog.Ringer, Catalog.RINGER_VIBRATE)
        val audio = FakeAudio().apply { canVibrate = false }
        val c = SettingsController(device(audio = audio).first) { defaults }
        assertEquals(Catalog.RINGER_SOUND, c.defaultOf(Catalog.Ringer))
        assertFalse(c.isChanged(Catalog.Ringer))
        audio.ringerMode = RingerMode.Silent
        c.reset(Catalog.Ringer)
        assertEquals(RingerMode.Normal, audio.ringerMode)
    }

    @Test
    fun `removing another hostname doesn't bring the removed one back`() {
        val kept = mutableListOf<String>()
        val (d, _) = device("global/private_dns_mode" to "hostname", "global/private_dns_specifier" to "a.com")
        val c = SettingsController(d, kept::add) { defaults }
        c.hostnameRemoved("a.com")
        c.hostnameRemoved("b.com")
        c.write(PrivateDnsSetting, "hostname:c.com")
        assertEquals(emptyList<String>(), kept)
    }

    @Test
    fun `a removed hostname chosen again is kept`() {
        val kept = mutableListOf<String>()
        val (d, _) = device("global/private_dns_mode" to "opportunistic", "global/private_dns_specifier" to "a.com")
        val c = SettingsController(d, kept::add) { defaults }
        c.hostnameRemoved("a.com")
        c.write(PrivateDnsSetting, "hostname:a.com")
        c.write(PrivateDnsSetting, "hostname:c.com")
        assertEquals(listOf("a.com"), kept)
    }
}
