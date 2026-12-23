package to.wim.quicksettings.settings

private const val MEMORY_REMOVED_HOSTNAME = "removed_hostname"

/**
 * Every change the app makes goes through here, so the rules live in one tested place.
 * [defaults] is read each time, so a default changed in a popup applies at once.
 */
class SettingsController(
    private val device: Device,
    /** Saves a Private DNS hostname that is about to be replaced: Android keeps only one. */
    private val keepHostname: (String) -> Unit = {},
    private val defaults: () -> Defaults,
) {
    fun read(toggle: Toggle): Boolean = toggle.read(device)

    fun read(choice: Choice): String? = choice.read(device)

    fun read(level: Level): Float = level.read(device)

    fun encoded(setting: Tracked): String? = setting.encoded(device)

    /** The default of [setting]; the app's when this device can't do the user's (it came from another one). */
    fun defaultOf(setting: Tracked): String {
        val chosen = defaults().of(setting)
        return if (setting is Choice && chosen in setting.options && chosen !in offered(setting)) setting.appDefault else chosen
    }

    /** The options of [choice] this device can do. */
    fun offered(choice: Choice): List<String> = choice.offered(device)

    /** In how many steps Android divides [level], or null when it moves smoothly. */
    fun steps(level: Level): Int? = level.steps(device)

    fun isChanged(setting: Tracked): Boolean = !setting.matches(setting.encoded(device), defaultOf(setting))

    /** The settings [group]'s popup shows that differ from their default, in popup order. */
    fun changes(group: Group): List<Tracked> = defaults().trackedOf(group).filter(::isChanged)

    /** The settings of [group] that differ and notify while they do: what its notification lists. */
    fun notifiedChanges(group: Group): List<Tracked> = group.tracked.filter { isChanged(it) && defaults().notifies(it) }

    fun set(
        toggle: Toggle,
        on: Boolean,
    ) = toggle.write(device, on)

    fun select(
        choice: Choice,
        value: String,
    ) = choice.write(device, value)

    fun setLevel(
        level: Level,
        position: Float,
    ) = level.write(device, position)

    fun write(
        setting: Tracked,
        value: String,
    ) {
        val before = if (setting == PrivateDnsSetting) dnsHostname()?.let(Hostnames::clean) else null
        setting.writeEncoded(device, value)
        if (before == null) return
        if (before == dnsHostname()?.let(Hostnames::clean)) {
            // Removed earlier, and now chosen again.
            if (PrivateDnsSetting.hostnameOf(value) == before) device.memory.remember(MEMORY_REMOVED_HOSTNAME, null)
            return
        }
        // One the user removed from the list may go.
        if (Hostnames.isValid(before) && before != device.memory.recall(MEMORY_REMOVED_HOSTNAME)) keepHostname(before)
        device.memory.remember(MEMORY_REMOVED_HOSTNAME, null)
    }

    /** The user removed [name] from the list. Android may still have it, so it isn't saved again later. */
    fun hostnameRemoved(name: String) {
        if (name == dnsHostname()?.let(Hostnames::clean)) device.memory.remember(MEMORY_REMOVED_HOSTNAME, name)
    }

    /**
     * Whether a notification's Reset for [changes] needs a window: Android 17 ignores a ringer
     * change without one, and what Android may refuse has to be shown elsewhere.
     */
    fun resetNeedsWindow(
        changes: List<Tracked>,
        sdk: Int,
    ): Boolean =
        (Catalog.Ringer in changes && (sdk >= SDK_AUDIO_NEEDS_WINDOW || read(Catalog.Ringer) == Catalog.RINGER_SILENT)) ||
            (Catalog.TouchVibration in changes && !read(Catalog.TouchVibration))

    /** Puts one setting back to its default. */
    fun reset(setting: Tracked) = write(setting, defaultOf(setting))

    /** Puts everything changed in [group]'s popup back to its default. */
    fun reset(group: Group) = changes(group).forEach(::reset)

    /** Puts back what [group]'s notification lists. */
    fun resetNotified(group: Group) = notifiedChanges(group).forEach(::reset)

    /**
     * What a tap on a one-tap tile does. False when nothing changed: Private DNS without any
     * hostname, a setting Android refused to change (the ringer on Silent, touch vibration that
     * Android's Settings switched off, Vibrate without a vibration motor), or a tile that doesn't change a setting.
     */
    fun tap(tile: TileId): Boolean =
        when (val kind = tile.kind) {
            is TileKind.Switch -> {
                toggle(kind.toggle) == read(kind.toggle)
            }
            is TileKind.Cycle -> {
                val before = read(kind.choice)
                cycle(kind.choice)
                read(kind.choice) != before
            }
            TileKind.Timeout -> {
                toggleTimeout()
                true
            }
            TileKind.Dns -> toggleDns()
            is TileKind.Popup, TileKind.Keyboard, TileKind.Volume -> false
        }

    /** Switches [toggle] and returns the new state. */
    fun toggle(toggle: Toggle): Boolean {
        val on = !toggle.read(device)
        toggle.write(device, on)
        return on
    }

    /** Moves [choice] to its next option (after the last, back to the first) and returns it. */
    fun cycle(choice: Choice): String {
        val options = offered(choice)
        val next = options[(options.indexOf(choice.read(device)) + 1) % options.size]
        choice.write(device, next)
        return next
    }

    /**
     * Switches the screen timeout between its default and a long one: 30 minutes, or 1 minute
     * when 30 minutes is the default. Returns true when it now differs from the default.
     */
    fun toggleTimeout(): Boolean {
        val default = defaults().of(Catalog.Timeout)
        val long = if (default == Catalog.TIMEOUT_30_MIN) Catalog.TIMEOUT_1_MIN else Catalog.TIMEOUT_30_MIN
        val target = if (Catalog.Timeout.read(device) == default) long else default
        Catalog.Timeout.write(device, target)
        return target != default
    }

    /** The hostname Android has, also while Private DNS is on Automatic or Off. */
    fun dnsHostname(): String? = PrivateDnsSetting.hostname(device)

    /** Whether the Private DNS tile is lit: a hostname is in use. */
    fun dnsOnHostname(): Boolean = PrivateDnsSetting.mode(device) == DnsMode.Hostname

    /**
     * Switches Private DNS between a hostname and Automatic. The hostname is the default's when
     * the default names one, otherwise the one Android has. False when there is no hostname to
     * switch to, so nothing changed.
     */
    fun toggleDns(): Boolean {
        if (dnsOnHostname()) {
            write(PrivateDnsSetting, PrivateDnsSetting.AUTOMATIC)
            return true
        }
        val named = PrivateDnsSetting.hostnameOf(defaults().of(PrivateDnsSetting))?.takeIf { it.isNotBlank() }
        return when {
            named != null -> {
                write(PrivateDnsSetting, PrivateDnsSetting.hostnameValue(named))
                true
            }
            !PrivateDnsSetting.hostname(device).isNullOrBlank() -> {
                write(PrivateDnsSetting, PrivateDnsSetting.ANY_HOSTNAME)
                true
            }
            else -> false
        }
    }

    /** The first start: the phone's current values become the defaults (see [Catalog.seeded]). */
    fun seedDefaults(base: Defaults = defaults()): Defaults = currentAs(Catalog.seeded, base).copy(seeded = true)

    /** The current values of [group] as defaults: what "Use current" stores. Unknown values are skipped. */
    fun currentAsDefaults(
        group: Group,
        base: Defaults = defaults(),
    ): Defaults = currentAs(group.tracked, base)

    private fun currentAs(
        settings: List<Tracked>,
        base: Defaults,
    ): Defaults =
        settings.fold(base) { acc, setting ->
            val value = setting.encoded(device)
            if (value != null && setting.isValid(value)) acc.with(setting, value) else acc
        }
}
