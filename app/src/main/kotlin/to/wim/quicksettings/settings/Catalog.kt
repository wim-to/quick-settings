package to.wim.quicksettings.settings

import kotlin.math.roundToInt

/**
 * Every setting the app can change, with where Android keeps it and the app's default. The keys
 * are Android's own names (see docs/architecture.md for the table and what each one needs).
 *
 * Private System settings (show taps, mono audio, smooth display) are not here: Android refuses
 * them to apps, even with the adb permission (see docs/decisions.md).
 */
object Catalog {
    // ---- Screen ----------------------------------------------------------------------------

    const val BRIGHTNESS_AUTO = "auto"
    const val BRIGHTNESS_MANUAL = "manual"
    private const val KEY_BRIGHTNESS_MODE = "screen_brightness_mode"
    private const val KEY_BRIGHTNESS = "screen_brightness"

    /** Auto or manual brightness. Android's values: 1 = automatic, 0 = manual. */
    val BrightnessMode =
        Choice(
            id = "brightness",
            access = Access.System,
            keys = listOf(Table.System to KEY_BRIGHTNESS_MODE),
            options = listOf(BRIGHTNESS_AUTO, BRIGHTNESS_MANUAL),
            appDefault = BRIGHTNESS_AUTO,
            reader = { d ->
                if ((d.int(Table.System, KEY_BRIGHTNESS_MODE) ?: 1) == 1) BRIGHTNESS_AUTO else BRIGHTNESS_MANUAL
            },
            writer = { d, v -> d.put(Table.System, KEY_BRIGHTNESS_MODE, if (v == BRIGHTNESS_AUTO) 1 else 0) },
        )

    /**
     * The brightness slider. Auto brightness is switched off first: while it is on, Android
     * ignores (or overrides) a written level.
     */
    val Brightness =
        Level(
            id = "brightness_level",
            access = Access.System,
            keys = listOf(Table.System to KEY_BRIGHTNESS),
            reader = { d -> BrightnessCurve.toPosition(d.int(Table.System, KEY_BRIGHTNESS) ?: (BrightnessCurve.MAX / 2)) },
            writer = { d, p ->
                if (BrightnessMode.read(d) == BRIGHTNESS_AUTO) BrightnessMode.write(d, BRIGHTNESS_MANUAL)
                d.put(Table.System, KEY_BRIGHTNESS, BrightnessCurve.toBrightness(p))
            },
        )

    const val TIMEOUT_1_MIN = "60000"
    const val TIMEOUT_5_MIN = "300000"
    const val TIMEOUT_30_MIN = "1800000"
    private const val KEY_TIMEOUT = "screen_off_timeout"

    /** Screen timeout in milliseconds. */
    val Timeout =
        Choice(
            id = "timeout",
            access = Access.System,
            keys = listOf(Table.System to KEY_TIMEOUT),
            options = listOf(TIMEOUT_1_MIN, TIMEOUT_5_MIN, TIMEOUT_30_MIN),
            appDefault = TIMEOUT_1_MIN,
            reader = { d -> d.int(Table.System, KEY_TIMEOUT)?.toString() },
            writer = { d, v -> v.toIntOrNull()?.let { d.put(Table.System, KEY_TIMEOUT, it) } },
            alsoDefault = { v -> (v.toIntOrNull() ?: 0) > 0 },
        )

    private const val KEY_ALWAYS_ON = "doze_always_on"

    /** Android stores it only once someone touched the switch; until then the phone maker's choice counts. */
    val AlwaysOn =
        Toggle(
            id = "always_on",
            access = Access.Secure,
            keys = listOf(Table.Secure to KEY_ALWAYS_ON),
            defaultOn = false,
            reader = { d -> d.bool(Table.Secure, KEY_ALWAYS_ON, missing = d.alwaysOnByDefault) },
            writer = { d, on -> d.put(Table.Secure, KEY_ALWAYS_ON, on) },
        )

    private const val KEY_TAP_GESTURE = "doze_tap_gesture"
    private const val KEY_DOUBLE_TAP = "double_tap_to_wake"

    /** What the app last wrote to both. */
    private const val MEMORY_TAP_TO_WAKE = "tap_to_wake"

    /**
     * Pixels use "Tap to check phone" (doze_tap_gesture), AOSP-based phones "Tap to wake"
     * (double_tap_to_wake). Both are kept in step; a phone ignores the one it doesn't use. When
     * they differ, Android's Settings changed the one that is no longer as the app wrote it.
     */
    val TapToWake =
        Toggle(
            id = "tap_to_wake",
            access = Access.Secure,
            keys = listOf(Table.Secure to KEY_TAP_GESTURE, Table.Secure to KEY_DOUBLE_TAP),
            defaultOn = true,
            reader = { d ->
                val gesture = d.int(Table.Secure, KEY_TAP_GESTURE)?.let { it != 0 }
                val doubleTap = d.int(Table.Secure, KEY_DOUBLE_TAP)?.let { it != 0 }
                val wrote = d.memory.recall(MEMORY_TAP_TO_WAKE)?.let { it == "1" }
                if (gesture != null && doubleTap != null && gesture != doubleTap && wrote != null) !wrote else gesture ?: doubleTap ?: true
            },
            writer = { d, on ->
                d.put(Table.Secure, KEY_TAP_GESTURE, on)
                if (d.put(Table.Secure, KEY_DOUBLE_TAP, on)) d.memory.remember(MEMORY_TAP_TO_WAKE, if (on) "1" else "0")
            },
        )

    const val ROTATION_AUTO = "auto"
    const val ROTATION_PORTRAIT = "portrait"
    const val ROTATION_LANDSCAPE = "landscape"
    private const val ROTATION_UPSIDE_DOWN = "upside_down"
    private const val ROTATION_LANDSCAPE_REVERSED = "landscape_reversed"
    private const val KEY_AUTO_ROTATE = "accelerometer_rotation"
    private const val KEY_USER_ROTATION = "user_rotation"

    /** What 0 to 3 quarter turns are, by the screen's natural direction. */
    private val PORTRAIT_TURNS = listOf(ROTATION_PORTRAIT, ROTATION_LANDSCAPE, ROTATION_UPSIDE_DOWN, ROTATION_LANDSCAPE_REVERSED)
    private val LANDSCAPE_TURNS = listOf(ROTATION_LANDSCAPE, ROTATION_PORTRAIT, ROTATION_LANDSCAPE_REVERSED, ROTATION_PORTRAIT)

    /**
     * Auto-rotate, or the screen locked in one direction. Android's user_rotation counts quarter
     * turns from the screen's natural direction. On a phone: 0 portrait, 1 landscape, 2 upside down,
     * 3 the other landscape. On a tablet that is landscape by nature: 0 landscape, 2 the
     * other landscape, 3 portrait (or 1, on tablets built the other way round).
     * Apps that fix their own direction still win.
     */
    val Rotation =
        Choice(
            id = "rotation",
            access = Access.System,
            keys = listOf(Table.System to KEY_AUTO_ROTATE, Table.System to KEY_USER_ROTATION),
            options = listOf(ROTATION_AUTO, ROTATION_PORTRAIT, ROTATION_LANDSCAPE),
            appDefault = ROTATION_PORTRAIT,
            reader = { d ->
                if (d.bool(Table.System, KEY_AUTO_ROTATE, missing = false)) {
                    ROTATION_AUTO
                } else {
                    val turns = (d.int(Table.System, KEY_USER_ROTATION) ?: 0).coerceIn(0, 3)
                    (if (d.landscapeByNature()) LANDSCAPE_TURNS else PORTRAIT_TURNS)[turns]
                }
            },
            writer = { d, v ->
                if (v == ROTATION_AUTO) {
                    d.put(Table.System, KEY_AUTO_ROTATE, true)
                } else {
                    val turns = if (d.landscapeByNature()) LANDSCAPE_TURNS.lastIndexOf(v) else PORTRAIT_TURNS.indexOf(v)
                    d.put(Table.System, KEY_USER_ROTATION, turns.coerceAtLeast(0))
                    d.put(Table.System, KEY_AUTO_ROTATE, false)
                }
            },
        )

    // ---- Colour ----------------------------------------------------------------------------

    val NightLight = secureToggle("night_light", Table.Secure, "night_display_activated", defaultOn = false, missing = false)

    /** Android's Night Light range in kelvin (AOSP and Pixel); lower is warmer. */
    const val NIGHT_LIGHT_COOLEST = 4082
    const val NIGHT_LIGHT_WARMEST = 2596
    private const val NIGHT_LIGHT_DEFAULT = 2850
    private const val KEY_NIGHT_LIGHT_TEMPERATURE = "night_display_color_temperature"

    /** Warmth: 0 = least warm, 1 = warmest. */
    val NightLightWarmth =
        Level(
            id = "night_light_warmth",
            access = Access.Secure,
            keys = listOf(Table.Secure to KEY_NIGHT_LIGHT_TEMPERATURE),
            reader = { d ->
                val kelvin = d.int(Table.Secure, KEY_NIGHT_LIGHT_TEMPERATURE) ?: NIGHT_LIGHT_DEFAULT
                (NIGHT_LIGHT_COOLEST - kelvin).toFloat() / (NIGHT_LIGHT_COOLEST - NIGHT_LIGHT_WARMEST)
            },
            writer = { d, p ->
                val kelvin = NIGHT_LIGHT_COOLEST - (p * (NIGHT_LIGHT_COOLEST - NIGHT_LIGHT_WARMEST)).roundToInt()
                d.put(Table.Secure, KEY_NIGHT_LIGHT_TEMPERATURE, kelvin)
            },
        )

    private const val KEY_EXTRA_DIM = "reduce_bright_colors_activated"
    private const val KEY_EXTRA_DIM_LEVEL = "reduce_bright_colors_level"

    /** The strengths Android's own slider goes through, and the one it starts at (config_reduceBrightColorsStrength*). */
    private const val EXTRA_DIM_WEAKEST = 25
    private const val EXTRA_DIM_STRONGEST = 90
    private const val EXTRA_DIM_START = 50

    /** Android 16 keeps the slider's percentage, earlier versions the strength itself. */
    private const val SDK_EXTRA_DIM_PERCENTAGE = 36

    /** What the app last wrote to Extra dim and its level. */
    private const val MEMORY_EXTRA_DIM = "extra_dim"
    private const val MEMORY_EXTRA_DIM_LEVEL = "extra_dim_level"

    /** How often the phone had started by then: Android switches extra dim off when it restarts. */
    private const val MEMORY_EXTRA_DIM_BOOT = "extra_dim_boot"
    private const val KEY_BOOT_COUNT = "boot_count"

    /**
     * Extra dim. Android lets apps write its two settings but not read them (they are hidden
     * and not marked readable, so a read is refused on Android 12 and later). Where the read
     * fails the app goes by what it wrote last; a change made elsewhere is then not seen, and
     * the next tap may have to be repeated. After a restart it is off, unless "Keep on after
     * device restarts" is on in Android's Settings, which can't be read either.
     */
    val ExtraDim =
        Toggle(
            id = "extra_dim",
            access = Access.Secure,
            keys = listOf(Table.Secure to KEY_EXTRA_DIM),
            defaultOn = false,
            reader = { d ->
                val restarted = d.memory.recall(MEMORY_EXTRA_DIM_BOOT)?.let { it != d.string(Table.Global, KEY_BOOT_COUNT) } ?: false
                (d.int(Table.Secure, KEY_EXTRA_DIM) ?: d.memory.recall(MEMORY_EXTRA_DIM)?.toIntOrNull()?.takeUnless { restarted } ?: 0) != 0
            },
            writer = { d, on ->
                if (d.put(Table.Secure, KEY_EXTRA_DIM, on)) {
                    d.memory.remember(MEMORY_EXTRA_DIM, if (on) "1" else "0")
                    d.memory.remember(MEMORY_EXTRA_DIM_BOOT, d.string(Table.Global, KEY_BOOT_COUNT))
                }
            },
        )

    /** Versions up to 0.4.2 didn't note the start count: from now on their value counts until the next restart. */
    fun noteExtraDimBoot(d: Device) {
        if (d.memory.recall(MEMORY_EXTRA_DIM) != null && d.memory.recall(MEMORY_EXTRA_DIM_BOOT) == null) {
            d.memory.remember(MEMORY_EXTRA_DIM_BOOT, d.string(Table.Global, KEY_BOOT_COUNT))
        }
    }

    /** Extra dim intensity, along the same range as Android's own slider. */
    val ExtraDimLevel =
        Level(
            id = "extra_dim_level",
            access = Access.Secure,
            keys = listOf(Table.Secure to KEY_EXTRA_DIM_LEVEL),
            reader = { d ->
                val level = d.int(Table.Secure, KEY_EXTRA_DIM_LEVEL) ?: d.memory.recall(MEMORY_EXTRA_DIM_LEVEL)?.toIntOrNull()
                if (level != null && d.sdk >= SDK_EXTRA_DIM_PERCENTAGE) {
                    level / 100f
                } else {
                    ((level ?: EXTRA_DIM_START) - EXTRA_DIM_WEAKEST).toFloat() / (EXTRA_DIM_STRONGEST - EXTRA_DIM_WEAKEST)
                }
            },
            writer = { d, p ->
                val level =
                    if (d.sdk >= SDK_EXTRA_DIM_PERCENTAGE) {
                        (p * 100).roundToInt()
                    } else {
                        EXTRA_DIM_WEAKEST + (p * (EXTRA_DIM_STRONGEST - EXTRA_DIM_WEAKEST)).roundToInt()
                    }
                if (d.put(Table.Secure, KEY_EXTRA_DIM_LEVEL, level)) d.memory.remember(MEMORY_EXTRA_DIM_LEVEL, level.toString())
            },
        )

    private const val KEY_DALTONIZER_ON = "accessibility_display_daltonizer_enabled"
    private const val KEY_DALTONIZER = "accessibility_display_daltonizer"
    private const val DALTONIZER_GRAYSCALE = 0

    /** Android's default colour correction mode (deuteranomaly), put back when grayscale ends. */
    private const val DALTONIZER_DEFAULT = 12

    /** The colour correction mode from before grayscale: "11" when it was on, "11:off" when only chosen. */
    private const val MEMORY_CORRECTION = "colour_correction"
    private const val CORRECTION_OFF = ":off"

    /**
     * Grayscale is colour correction in its "monochromacy" mode (0), as Bedtime mode uses it.
     * Colour correction the user already had (its mode, and whether it was on) is remembered and
     * comes back when grayscale ends; without any, the mode goes back to Android's default.
     */
    val Grayscale =
        Toggle(
            id = "grayscale",
            access = Access.Secure,
            keys = listOf(Table.Secure to KEY_DALTONIZER_ON, Table.Secure to KEY_DALTONIZER),
            defaultOn = false,
            reader = { d ->
                d.bool(Table.Secure, KEY_DALTONIZER_ON, missing = false) &&
                    d.int(Table.Secure, KEY_DALTONIZER) == DALTONIZER_GRAYSCALE
            },
            writer = { d, on ->
                val mode = d.int(Table.Secure, KEY_DALTONIZER)
                val correcting = d.bool(Table.Secure, KEY_DALTONIZER_ON, missing = false)
                if (on) {
                    if (mode != DALTONIZER_GRAYSCALE) {
                        d.memory.remember(MEMORY_CORRECTION, mode?.let { if (correcting) "$it" else "$it$CORRECTION_OFF" })
                    } else if (!correcting) {
                        // Switched off in Android meanwhile: it stays off, with the mode it had.
                        d.memory.remember(MEMORY_CORRECTION, d.memory.recall(MEMORY_CORRECTION)?.let { it.removeSuffix(CORRECTION_OFF) + CORRECTION_OFF })
                    }
                    d.put(Table.Secure, KEY_DALTONIZER, DALTONIZER_GRAYSCALE)
                    d.put(Table.Secure, KEY_DALTONIZER_ON, true)
                } else if (mode == DALTONIZER_GRAYSCALE) {
                    val stored = d.memory.recall(MEMORY_CORRECTION)
                    val before = stored?.removeSuffix(CORRECTION_OFF)?.toIntOrNull()
                    if (before == null || stored.endsWith(CORRECTION_OFF) || !correcting) d.put(Table.Secure, KEY_DALTONIZER_ON, false)
                    d.put(Table.Secure, KEY_DALTONIZER, before ?: DALTONIZER_DEFAULT)
                    d.memory.remember(MEMORY_CORRECTION, null)
                }
            },
        )

    val InvertColors =
        secureToggle("invert_colors", Table.Secure, "accessibility_display_inversion_enabled", defaultOn = false, missing = false)

    // ---- Sound -----------------------------------------------------------------------------

    const val RINGER_SOUND = "sound"
    const val RINGER_VIBRATE = "vibrate"
    const val RINGER_SILENT = "silent"

    /**
     * Sound or vibrate. Silent isn't offered: Android ties it to Do Not Disturb, which needs a
     * permission the app doesn't ask for. Vibrate isn't offered on a device without a vibration
     * motor (most tablets), where Android turns it into Silent. Android mirrors the mode in Global "mode_ringer".
     */
    val Ringer =
        Choice(
            id = "ringer",
            access = Access.None,
            keys = listOf(Table.Global to "mode_ringer"),
            options = listOf(RINGER_SOUND, RINGER_VIBRATE),
            appDefault = RINGER_SOUND,
            reader = { d ->
                when (d.audio.ringer()) {
                    RingerMode.Normal -> RINGER_SOUND
                    RingerMode.Vibrate -> RINGER_VIBRATE
                    RingerMode.Silent -> RINGER_SILENT
                }
            },
            writer = { d, v ->
                d.audio.setRinger(
                    if (v == RINGER_VIBRATE) RingerMode.Vibrate else RingerMode.Normal,
                )
            },
            offers = { d, v -> v != RINGER_VIBRATE || d.audio.canVibrate },
        )

    val MediaVolume = volume("volume_media", Stream.Media)
    val RingVolume = volume("volume_ring", Stream.Ring)
    val NotificationVolume = volume("volume_notification", Stream.Notification)
    val AlarmVolume = volume("volume_alarm", Stream.Alarm)

    private const val KEY_TOUCH_VIBRATION = "haptic_feedback_enabled"
    private const val KEY_TOUCH_VIBRATION_STRENGTH = "haptic_feedback_intensity"

    /** Android 13's switch for all vibration; earlier versions keep the key without using it. */
    private const val KEY_VIBRATION = "vibrate_on"
    private const val SDK_VIBRATION_SWITCH = 33

    /**
     * "Touch feedback" (vibration on taps). A public System setting, but Android's own Settings
     * also puts the strength on 0 when it is switched off there. Apps can read that and not write
     * it, so then only Android's Settings can switch it on again. The same goes for its switch for
     * all vibration.
     */
    val TouchVibration =
        Toggle(
            id = "touch_vibration",
            access = Access.System,
            keys = listOf(Table.System to KEY_TOUCH_VIBRATION, Table.System to KEY_TOUCH_VIBRATION_STRENGTH, Table.System to KEY_VIBRATION),
            defaultOn = true,
            reader = { d ->
                d.bool(Table.System, KEY_TOUCH_VIBRATION, missing = true) &&
                    d.bool(Table.System, KEY_TOUCH_VIBRATION_STRENGTH, missing = true) &&
                    (d.sdk < SDK_VIBRATION_SWITCH || d.bool(Table.System, KEY_VIBRATION, missing = true))
            },
            writer = { d, on -> d.put(Table.System, KEY_TOUCH_VIBRATION, on) },
        )

    /** Notifications that pop up over the screen (heads-up). */
    val HeadsUp = secureToggle("heads_up", Table.Global, "heads_up_notifications_enabled", defaultOn = true, missing = true)

    // ---- Developer -------------------------------------------------------------------------

    val UsbDebugging = secureToggle("usb_debugging", Table.Global, "adb_enabled", defaultOn = false, missing = false)

    val WirelessDebugging = secureToggle("wireless_debugging", Table.Global, "adb_wifi_enabled", defaultOn = false, missing = false)

    const val ANIMATIONS_OFF = "0"
    const val ANIMATIONS_HALF = "0.5"
    const val ANIMATIONS_NORMAL = "1"
    private val ANIMATION_KEYS = listOf("window_animation_scale", "transition_animation_scale", "animator_duration_scale")

    /**
     * The three animation scales of Developer options, set together. When they differ, the one that
     * isn't normal shows.
     */
    val Animations =
        Choice(
            id = "animations",
            access = Access.Secure,
            keys = ANIMATION_KEYS.map { Table.Global to it },
            options = listOf(ANIMATIONS_OFF, ANIMATIONS_HALF, ANIMATIONS_NORMAL),
            appDefault = ANIMATIONS_NORMAL,
            reader = { d ->
                val scales = ANIMATION_KEYS.map { formatScale(d.float(Table.Global, it) ?: 1f) }
                scales.firstOrNull { it != ANIMATIONS_NORMAL } ?: ANIMATIONS_NORMAL
            },
            writer = { d, v -> ANIMATION_KEYS.forEach { d.put(Table.Global, it, v) } },
        )

    /** Android stores which chargers keep the screen on as bits: AC 1, USB 2, wireless 4 and, since Android 13, a dock 8. */
    private const val STAY_AWAKE_ALL_CHARGERS = 7
    private const val STAY_AWAKE_DOCK = 8
    private const val SDK_DOCK = 33
    private const val KEY_STAY_AWAKE = "stay_on_while_plugged_in"

    /** The chargers that kept the screen on when it was last switched off here. */
    private const val MEMORY_CHARGERS = "stay_awake_chargers"

    val StayAwake =
        Toggle(
            id = "stay_awake",
            access = Access.Secure,
            keys = listOf(Table.Global to KEY_STAY_AWAKE),
            defaultOn = false,
            reader = { d -> (d.int(Table.Global, KEY_STAY_AWAKE) ?: 0) != 0 },
            writer = { d, on ->
                val now = d.int(Table.Global, KEY_STAY_AWAKE) ?: 0
                if (!on) {
                    if (now != 0) d.memory.remember(MEMORY_CHARGERS, now.toString())
                    d.put(Table.Global, KEY_STAY_AWAKE, 0)
                } else if (now == 0) {
                    val every = if (d.sdk >= SDK_DOCK) STAY_AWAKE_ALL_CHARGERS + STAY_AWAKE_DOCK else STAY_AWAKE_ALL_CHARGERS
                    d.put(Table.Global, KEY_STAY_AWAKE, d.memory.recall(MEMORY_CHARGERS)?.toIntOrNull() ?: every)
                }
            },
        )

    // ---- Network ---------------------------------------------------------------------------

    val PrivateDns = PrivateDnsSetting

    /**
     * The settings someone holding a locked phone must not change: debugging opens the phone to a
     * computer, and Private DNS decides where its lookups go.
     */
    val guarded: Set<Tracked> by lazy { setOf(UsbDebugging, WirelessDebugging, PrivateDns) }

    /** Every setting, for watching changes. */
    val all: List<Setting> by lazy { Group.entries.flatMap { g -> g.rows.flatMap { listOfNotNull(it.setting, it.level) } } }

    /**
     * The settings whose default the first start takes from the phone, so nothing lights up for
     * how the owner already has things. Left out: debugging, which is often on just for the set-up
     * with adb, and Night Light, which a schedule may have on right then. As a default, "on" would
     * make Reset switch them on.
     */
    val seeded: List<Tracked> by lazy { all.filterIsInstance<Tracked>() - setOf(UsbDebugging, WirelessDebugging, NightLight) }

    /** The tracked setting with this [id], if any. */
    fun tracked(id: String): Tracked? = all.filterIsInstance<Tracked>().firstOrNull { it.id == id }

    /** 1 → "1", 0.5 → "0.5", 1.5 → "1.5". */
    fun formatScale(scale: Float): String {
        val rounded = (scale * 100).roundToInt() / 100f
        return if (rounded == rounded.toInt().toFloat()) rounded.toInt().toString() else rounded.toString()
    }

    private fun secureToggle(
        id: String,
        table: Table,
        key: String,
        defaultOn: Boolean,
        missing: Boolean,
    ) = Toggle(
        id = id,
        access = Access.Secure,
        keys = listOf(table to key),
        defaultOn = defaultOn,
        reader = { d -> d.bool(table, key, missing) },
        writer = { d, on -> d.put(table, key, on) },
    )

    private fun volume(
        id: String,
        stream: Stream,
    ) = Level(
        id = id,
        access = Access.None,
        keys = emptyList(),
        reader = { d -> d.audio.volume(stream) },
        writer = { d, p -> d.audio.setVolume(stream, p) },
        stepper = { d -> d.audio.steps(stream) },
    )
}
