package to.wim.quicksettings.settings

/** Android's settings in memory, with every write recorded in order. */
class FakeRaw(
    vararg initial: Pair<String, String>,
) : RawSettings {
    val values = mutableMapOf(*initial)
    val writes = mutableListOf<String>()

    /** The app has no permission to write. */
    var refuseWrites = false

    /** Names ("secure/key") Android lets the app write but not read. */
    val unreadable = mutableSetOf<String>()

    override fun get(
        table: Table,
        key: String,
    ): String? = "${table.name.lowercase()}/$key".let { if (it in unreadable) null else values[it] }

    override fun put(
        table: Table,
        key: String,
        value: String,
    ): Boolean {
        if (refuseWrites) return false
        val name = "${table.name.lowercase()}/$key"
        writes += "$name=$value"
        values[name] = value
        return true
    }
}

class FakeAudio(
    var ringerMode: RingerMode = RingerMode.Normal,
) : Audio {
    /** Do Not Disturb holds the phone silent: Android refuses to leave Silent. */
    var refuseRinger = false

    /** A tablet without a vibration motor. */
    override var canVibrate = true

    override fun steps(stream: Stream) = if (stream == Stream.Media) 25 else 7

    val volumes = mutableMapOf<Stream, Float>()

    override fun ringer() = ringerMode

    override fun setRinger(ringer: RingerMode) {
        // Android makes the phone silent when it can't vibrate.
        if (!refuseRinger) ringerMode = if (ringer == RingerMode.Vibrate && !canVibrate) RingerMode.Silent else ringer
    }

    override fun volume(stream: Stream) = volumes[stream] ?: 0.5f

    override fun setVolume(
        stream: Stream,
        position: Float,
    ) {
        volumes[stream] = position
    }
}

class FakeMemory : Memory {
    val values = mutableMapOf<String, String>()

    override fun recall(id: String) = values[id]

    override fun remember(
        id: String,
        value: String?,
    ) {
        if (value == null) values.remove(id) else values[id] = value
    }
}

fun device(
    vararg values: Pair<String, String>,
    audio: FakeAudio = FakeAudio(),
    sdk: Int = 36,
    landscapeByNature: Boolean = false,
    alwaysOnByDefault: Boolean = false,
): Pair<Device, FakeRaw> {
    val raw = FakeRaw(*values)
    return Device(raw, audio, FakeMemory(), sdk, alwaysOnByDefault) { landscapeByNature } to raw
}
