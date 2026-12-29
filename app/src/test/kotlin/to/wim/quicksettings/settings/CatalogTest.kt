package to.wim.quicksettings.settings

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogTest {
    @Test
    fun `manual brightness switches auto brightness off first`() {
        val (d, raw) = device("system/screen_brightness_mode" to "1")
        Catalog.Brightness.write(d, 1f)
        assertEquals(listOf("system/screen_brightness_mode=0", "system/screen_brightness=255"), raw.writes)
    }

    @Test
    fun `brightness does not rewrite the mode when already manual`() {
        val (d, raw) = device("system/screen_brightness_mode" to "0")
        Catalog.Brightness.write(d, 0f)
        assertEquals(listOf("system/screen_brightness=1"), raw.writes)
    }

    @Test
    fun `missing brightness mode reads as auto`() {
        val (d, _) = device()
        assertEquals(Catalog.BRIGHTNESS_AUTO, Catalog.BrightnessMode.read(d))
    }

    @Test
    fun `timeout reads any value Android has`() {
        val (d, _) = device("system/screen_off_timeout" to "120000")
        assertEquals("120000", Catalog.Timeout.read(d))
        assertTrue(Catalog.Timeout.isValid("120000"))
        assertFalse(Catalog.Timeout.isValid("0"))
    }

    @Test
    fun `tap to wake keeps both of Android's keys in step`() {
        val (d, raw) = device()
        Catalog.TapToWake.write(d, false)
        assertEquals(listOf("secure/doze_tap_gesture=0", "secure/double_tap_to_wake=0"), raw.writes)
        assertFalse(Catalog.TapToWake.read(d))
    }

    @Test
    fun `missing tap to wake reads as on`() {
        assertTrue(Catalog.TapToWake.read(device().first))
    }

    @Test
    fun `rotation reads auto and the locked directions`() {
        assertEquals(Catalog.ROTATION_AUTO, Catalog.Rotation.read(device("system/accelerometer_rotation" to "1").first))
        assertEquals(Catalog.ROTATION_PORTRAIT, Catalog.Rotation.read(device().first))
        assertEquals(
            Catalog.ROTATION_LANDSCAPE,
            Catalog.Rotation.read(device("system/accelerometer_rotation" to "0", "system/user_rotation" to "1").first),
        )
        assertEquals("upside_down", Catalog.Rotation.read(device("system/user_rotation" to "2").first))
    }

    @Test
    fun `locking rotation sets the direction before switching auto-rotate off`() {
        val (d, raw) = device("system/accelerometer_rotation" to "1")
        Catalog.Rotation.write(d, Catalog.ROTATION_LANDSCAPE)
        assertEquals(listOf("system/user_rotation=1", "system/accelerometer_rotation=0"), raw.writes)
    }

    @Test
    fun `on a tablet that is landscape by nature the directions swap`() {
        fun read(turns: String) = Catalog.Rotation.read(device("system/user_rotation" to turns, landscapeByNature = true).first)
        assertEquals(listOf(Catalog.ROTATION_LANDSCAPE, Catalog.ROTATION_PORTRAIT, "landscape_reversed", Catalog.ROTATION_PORTRAIT), listOf("0", "1", "2", "3").map(::read))
        listOf(Catalog.ROTATION_LANDSCAPE to "0", Catalog.ROTATION_PORTRAIT to "3").forEach { (direction, turns) ->
            val (d, raw) = device("system/accelerometer_rotation" to "1", landscapeByNature = true)
            Catalog.Rotation.write(d, direction)
            assertEquals(turns, raw.values["system/user_rotation"])
            assertEquals(direction, Catalog.Rotation.read(d))
        }
    }

    @Test
    fun `grayscale is colour correction in monochrome mode`() {
        val (d, raw) = device()
        Catalog.Grayscale.write(d, true)
        assertEquals(
            listOf("secure/accessibility_display_daltonizer=0", "secure/accessibility_display_daltonizer_enabled=1"),
            raw.writes,
        )
        assertTrue(Catalog.Grayscale.read(d))
    }

    @Test
    fun `switching grayscale off restores the colour correction mode`() {
        val (d, raw) =
            device("secure/accessibility_display_daltonizer_enabled" to "1", "secure/accessibility_display_daltonizer" to "0")
        Catalog.Grayscale.write(d, false)
        assertEquals("12", raw.values["secure/accessibility_display_daltonizer"])
        assertFalse(Catalog.Grayscale.read(d))
    }

    @Test
    fun `colour correction the user had comes back after grayscale`() {
        val (d, raw) =
            device("secure/accessibility_display_daltonizer_enabled" to "1", "secure/accessibility_display_daltonizer" to "11")
        Catalog.Grayscale.write(d, true)
        Catalog.Grayscale.write(d, true)
        assertTrue(Catalog.Grayscale.read(d))
        Catalog.Grayscale.write(d, false)
        assertEquals("11", raw.values["secure/accessibility_display_daltonizer"])
        assertEquals("1", raw.values["secure/accessibility_display_daltonizer_enabled"])
        assertFalse(Catalog.Grayscale.read(d))
    }

    @Test
    fun `switching grayscale off leaves other colour correction alone`() {
        val (d, raw) =
            device("secure/accessibility_display_daltonizer_enabled" to "1", "secure/accessibility_display_daltonizer" to "11")
        Catalog.Grayscale.write(d, false)
        assertEquals(emptyList<String>(), raw.writes)
    }

    @Test
    fun `colour correction switched off meanwhile stays off, with the mode it had`() {
        val (d, raw) =
            device("secure/accessibility_display_daltonizer_enabled" to "1", "secure/accessibility_display_daltonizer" to "11")
        Catalog.Grayscale.write(d, true)
        raw.values["secure/accessibility_display_daltonizer_enabled"] = "0"
        Catalog.Grayscale.write(d, true)
        Catalog.Grayscale.write(d, false)
        assertEquals("0", raw.values["secure/accessibility_display_daltonizer_enabled"])
        assertEquals("11", raw.values["secure/accessibility_display_daltonizer"])
    }

    @Test
    fun `colour correction in another mode is not grayscale`() {
        val (d, _) =
            device("secure/accessibility_display_daltonizer_enabled" to "1", "secure/accessibility_display_daltonizer" to "12")
        assertFalse(Catalog.Grayscale.read(d))
    }

    @Test
    fun `night light warmth maps the kelvin range`() {
        val (d, raw) = device()
        Catalog.NightLightWarmth.write(d, 1f)
        assertEquals("2596", raw.values["secure/night_display_color_temperature"])
        Catalog.NightLightWarmth.write(d, 0f)
        assertEquals("4082", raw.values["secure/night_display_color_temperature"])
        assertEquals(0f, Catalog.NightLightWarmth.read(d))
    }

    @Test
    fun `extra dim level is a percentage`() {
        val (d, raw) = device()
        Catalog.ExtraDimLevel.write(d, 0.42f)
        assertEquals("42", raw.values["secure/reduce_bright_colors_level"])
    }

    @Test
    fun `extra dim that Android won't let the app read follows what the app wrote`() {
        val (d, raw) = device("secure/reduce_bright_colors_activated" to "0")
        raw.unreadable += listOf("secure/reduce_bright_colors_activated", "secure/reduce_bright_colors_level")
        assertFalse(Catalog.ExtraDim.read(d))

        Catalog.ExtraDim.write(d, true)
        assertTrue(Catalog.ExtraDim.read(d))
        Catalog.ExtraDimLevel.write(d, 0.6f)
        assertEquals(0.6f, Catalog.ExtraDimLevel.read(d), 0.001f)

        Catalog.ExtraDim.write(d, false)
        assertFalse(Catalog.ExtraDim.read(d))
        assertEquals("0", raw.values["secure/reduce_bright_colors_activated"])
    }

    @Test
    fun `a refused extra dim write is not taken for done`() {
        val (d, raw) = device()
        raw.unreadable += "secure/reduce_bright_colors_activated"
        raw.refuseWrites = true
        Catalog.ExtraDim.write(d, true)
        assertFalse(Catalog.ExtraDim.read(d))
    }

    @Test
    fun `extra dim that can be read is read from Android`() {
        val (d, raw) = device()
        Catalog.ExtraDim.write(d, true)
        raw.values["secure/reduce_bright_colors_activated"] = "0"
        raw.values["secure/reduce_bright_colors_level"] = "80"
        assertFalse(Catalog.ExtraDim.read(d))
        assertEquals(0.8f, Catalog.ExtraDimLevel.read(d), 0.001f)
    }

    @Test
    fun `animations set all three scales`() {
        val (d, raw) = device()
        Catalog.Animations.write(d, Catalog.ANIMATIONS_OFF)
        assertEquals(
            listOf(
                "global/window_animation_scale=0",
                "global/transition_animation_scale=0",
                "global/animator_duration_scale=0",
            ),
            raw.writes,
        )
        assertEquals(Catalog.ANIMATIONS_OFF, Catalog.Animations.read(d))
    }

    @Test
    fun `animation scales read as short numbers`() {
        assertEquals("1", Catalog.Animations.read(device().first))
        assertEquals("0.5", Catalog.Animations.read(device("global/window_animation_scale" to "0.5").first))
        assertEquals("1.5", Catalog.Animations.read(device("global/window_animation_scale" to "1.5").first))
        assertEquals("0", Catalog.Animations.read(device("global/window_animation_scale" to "0.0").first))
    }

    @Test
    fun `always-on display nobody touched is how the phone maker set it`() {
        assertTrue(Catalog.AlwaysOn.read(device(alwaysOnByDefault = true).first))
        assertFalse(Catalog.AlwaysOn.read(device(alwaysOnByDefault = false).first))
        assertFalse(Catalog.AlwaysOn.read(device("secure/doze_always_on" to "0", alwaysOnByDefault = true).first))
    }

    @Test
    fun `an animation scale that is no number doesn't crash`() {
        val (d, _) = device("global/window_animation_scale" to "NaN", "global/transition_animation_scale" to "NaN", "global/animator_duration_scale" to "Infinity")
        assertEquals("1", Catalog.Animations.read(d))
    }

    @Test
    fun `stay awake includes a dock since Android 13`() {
        val (d, raw) = device(sdk = 33)
        Catalog.StayAwake.write(d, true)
        assertEquals("15", raw.values["global/stay_on_while_plugged_in"])
    }

    @Test
    fun `stay awake covers every charger`() {
        val (d, raw) = device(sdk = 32)
        Catalog.StayAwake.write(d, true)
        assertEquals("7", raw.values["global/stay_on_while_plugged_in"])
        assertTrue(Catalog.StayAwake.read(device("global/stay_on_while_plugged_in" to "2").first))
    }

    @Test
    fun `stay awake comes back for the chargers the user chose`() {
        val (d, raw) = device("global/stay_on_while_plugged_in" to "3")
        Catalog.StayAwake.write(d, true)
        assertEquals("3", raw.values["global/stay_on_while_plugged_in"])
        Catalog.StayAwake.write(d, false)
        assertEquals("0", raw.values["global/stay_on_while_plugged_in"])
        Catalog.StayAwake.write(d, true)
        assertEquals("3", raw.values["global/stay_on_while_plugged_in"])
    }

    @Test
    fun `tap to wake reads the AOSP key on phones without the Pixel one`() {
        assertFalse(Catalog.TapToWake.read(device("secure/double_tap_to_wake" to "0").first))
        assertTrue(Catalog.TapToWake.read(device("secure/doze_tap_gesture" to "1", "secure/double_tap_to_wake" to "0").first))
    }

    @Test
    fun `ringer uses the audio service`() {
        val audio = FakeAudio(RingerMode.Silent)
        val (d, _) = device(audio = audio)
        assertEquals(Catalog.RINGER_SILENT, Catalog.Ringer.read(d))
        Catalog.Ringer.write(d, Catalog.RINGER_VIBRATE)
        assertEquals(RingerMode.Vibrate, audio.ringerMode)
    }

    @Test
    fun `heads-up missing reads as on`() {
        assertTrue(Catalog.HeadsUp.read(device().first))
    }

    @Test
    fun `every setting id is unique`() {
        val ids = Catalog.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
    }

    @Test
    fun `every tracked default is valid`() {
        Catalog.all.filterIsInstance<Tracked>().forEach { assertTrue(it.id, it.isValid(it.appDefault)) }
    }

    @Test
    fun `tap to wake follows the key that Android's Settings changed`() {
        for (changed in listOf("doze_tap_gesture", "double_tap_to_wake")) {
            val (d, raw) = device()
            Catalog.TapToWake.write(d, true)
            raw.values["secure/$changed"] = "0"
            assertFalse(changed, Catalog.TapToWake.read(d))
            raw.values["secure/$changed"] = "1"
            assertTrue(changed, Catalog.TapToWake.read(d))
        }
    }

    @Test
    fun `extra dim is off again after the phone restarted`() {
        val (d, raw) = device("global/boot_count" to "7")
        raw.unreadable += "secure/reduce_bright_colors_activated"
        Catalog.ExtraDim.write(d, true)
        assertTrue(Catalog.ExtraDim.read(d))
        raw.values["global/boot_count"] = "8"
        assertFalse(Catalog.ExtraDim.read(d))
        Catalog.ExtraDim.write(d, true)
        assertTrue(Catalog.ExtraDim.read(d))
    }

    @Test
    fun `before Android 16 the extra dim level is a strength between 25 and 90`() {
        val (d, raw) = device(sdk = 35)
        assertEquals(25f / 65, Catalog.ExtraDimLevel.read(d), 0.001f)
        Catalog.ExtraDimLevel.write(d, 0f)
        assertEquals("25", raw.values["secure/reduce_bright_colors_level"])
        Catalog.ExtraDimLevel.write(d, 1f)
        assertEquals("90", raw.values["secure/reduce_bright_colors_level"])
        assertEquals(1f, Catalog.ExtraDimLevel.read(d), 0.001f)
    }

    @Test
    fun `a colour correction mode that was chosen but off comes back switched off`() {
        val (d, raw) =
            device("secure/accessibility_display_daltonizer_enabled" to "0", "secure/accessibility_display_daltonizer" to "11")
        Catalog.Grayscale.write(d, true)
        Catalog.Grayscale.write(d, false)
        assertEquals("11", raw.values["secure/accessibility_display_daltonizer"])
        assertEquals("0", raw.values["secure/accessibility_display_daltonizer_enabled"])
    }

    @Test
    fun `touch vibration with its strength on zero is off`() {
        assertTrue(Catalog.TouchVibration.read(device().first))
        val (d, _) = device("system/haptic_feedback_enabled" to "1", "system/haptic_feedback_intensity" to "0")
        assertFalse(Catalog.TouchVibration.read(d))
    }

    @Test
    fun `extra dim stored by an earlier version also ends at the next restart`() {
        val (d, raw) = device("global/boot_count" to "7")
        raw.unreadable += "secure/reduce_bright_colors_activated"
        d.memory.remember("extra_dim", "1")
        Catalog.noteExtraDimBoot(d)
        assertTrue(Catalog.ExtraDim.read(d))
        raw.values["global/boot_count"] = "8"
        Catalog.noteExtraDimBoot(d)
        assertFalse(Catalog.ExtraDim.read(d))
    }

    @Test
    fun `vibrate is only offered on a device that can vibrate`() {
        val audio = FakeAudio()
        val (d, _) = device(audio = audio)
        assertEquals(listOf(Catalog.RINGER_SOUND, Catalog.RINGER_VIBRATE), Catalog.Ringer.offered(d))
        audio.canVibrate = false
        assertEquals(listOf(Catalog.RINGER_SOUND), Catalog.Ringer.offered(d))
        // Android would make the device silent instead, with Do Not Disturb.
        Catalog.Ringer.write(d, Catalog.RINGER_VIBRATE)
        assertEquals(RingerMode.Normal, audio.ringerMode)
    }

    @Test
    fun `volumes move in Android's own steps`() {
        val (d, _) = device()
        assertEquals(7, Catalog.RingVolume.steps(d))
        assertEquals(25, Catalog.MediaVolume.steps(d))
        assertEquals(null, Catalog.Brightness.steps(d))
    }

    @Test
    fun `touch vibration is off while Android 13's vibration switch is off`() {
        val (d, _) = device("system/vibrate_on" to "0", "system/haptic_feedback_enabled" to "1", sdk = 33)
        assertEquals(false, Catalog.TouchVibration.read(d))
        val (older, _) = device("system/vibrate_on" to "0", "system/haptic_feedback_enabled" to "1", sdk = 32)
        assertEquals(true, Catalog.TouchVibration.read(older))
    }

    @Test
    fun `animations changed one by one in Android don't read as normal`() {
        val (d, _) = device("global/window_animation_scale" to "1", "global/animator_duration_scale" to "0")
        assertEquals(Catalog.ANIMATIONS_OFF, Catalog.Animations.read(d))
    }
}
