package to.wim.quicksettings.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull
import to.wim.quicksettings.settings.Defaults
import to.wim.quicksettings.settings.Memory
import to.wim.quicksettings.settings.TileId
import to.wim.quicksettings.settings.Tracked
import java.io.IOException
import java.util.concurrent.ConcurrentHashMap

/** A file that can't be read (the phone died while writing it) starts empty instead of crashing the app at every start. */
internal fun startOverWhenDamaged() = ReplaceFileCorruptionHandler { emptyPreferences() }

/** The user's defaults, notification, popup and shortcut choices and hostnames: backed up (see docs/architecture.md, "Backup"). */
private val Context.settingsStore: DataStore<Preferences> by preferencesDataStore(name = "backed_up_settings", corruptionHandler = startOverWhenDamaged())

/** Which tiles are in Quick Settings and what settings were before the app changed them: only true on this phone, so never backed up. */
private val Context.deviceStore: DataStore<Preferences> by preferencesDataStore(name = "device_state", corruptionHandler = startOverWhenDamaged())

private val HOSTNAMES = stringSetPreferencesKey(Defaults.Keys.HOSTNAMES)
private val HIDDEN_ROWS = stringSetPreferencesKey(Defaults.Keys.HIDDEN_ROWS)
private val ADDED_TILES = stringSetPreferencesKey("added_tiles")
private const val MEMORY_PREFIX = "before."

private fun Flow<Preferences>.ignoringReadErrors(): Flow<Preferences> =
    // A read that fails once must not end the flow: the app would keep showing its own defaults.
    retryWhen { cause, attempt -> (cause is IOException && attempt < READ_RETRIES).also { if (it) delay(READ_RETRY_MS) } }
        .catch { if (it is IOException) emit(emptyPreferences()) else throw it }

private const val READ_RETRIES = 3
private const val READ_RETRY_MS = 100L

/**
 * DataStore behind [Defaults] and the added tiles. Both are kept as [StateFlow]s so tiles,
 * notifications and the controller can read them at once; the first value is read when the app
 * starts (a small file).
 */
class SettingsRepository internal constructor(
    private val settings: DataStore<Preferences>,
    private val device: DataStore<Preferences>,
    private val scope: CoroutineScope,
) {
    constructor(context: Context, scope: CoroutineScope) :
        this(context.applicationContext.settingsStore, context.applicationContext.deviceStore, scope)

    val defaults: StateFlow<Defaults> = settings.data.ignoringReadErrors().map(::toDefaults).stateInFirst(Defaults())

    val addedTiles: StateFlow<Set<TileId>> =
        device.data
            .ignoringReadErrors()
            .map { prefs -> prefs[ADDED_TILES].orEmpty().mapNotNull { name -> TileId.entries.firstOrNull { it.name == name } }.toSet() }
            .stateInFirst(emptySet())

    /** Read once, on first use; after that this object is ahead of the file. */
    val memory: Memory =
        object : Memory {
            private val values: MutableMap<String, String> by lazy {
                val stored = runBlocking { withTimeoutOrNull(FIRST_READ_TIMEOUT_MS) { device.data.ignoringReadErrors().first() } }
                ConcurrentHashMap(
                    stored?.asMap().orEmpty().entries
                        .filter { it.key.name.startsWith(MEMORY_PREFIX) }
                        .associate { it.key.name.removePrefix(MEMORY_PREFIX) to it.value.toString() },
                )
            }

            override fun recall(id: String): String? = values[id]

            override fun remember(
                id: String,
                value: String?,
            ) {
                if (values[id] == value) return
                if (value == null) values.remove(id) else values[id] = value
                val key = stringPreferencesKey(MEMORY_PREFIX + id)
                scope.launch { writing { device.edit { if (value == null) it.remove(key) else it[key] = value } } }
            }
        }

    fun setDefault(
        setting: Tracked,
        value: String,
    ) = update { it.with(setting, value) }

    fun setDefaults(updated: Defaults) = edit { it.update(updated) }

    /** Stores [change] applied to what is stored, read in the same edit so quick changes don't overwrite each other. */
    fun update(change: (Defaults) -> Defaults) = edit { it.update(change(toDefaults(it))) }

    fun addHostname(name: String) = edit { it[HOSTNAMES] = it[HOSTNAMES].orEmpty() + name }

    fun removeHostname(name: String) = edit { it[HOSTNAMES] = it[HOSTNAMES].orEmpty() - name }

    fun setAdded(
        tile: TileId,
        added: Boolean,
    ) {
        if ((tile in addedTiles.value) == added) return
        scope.launch {
            writing {
                device.edit { prefs ->
                    val now = prefs[ADDED_TILES].orEmpty()
                    prefs[ADDED_TILES] = if (added) now + tile.name else now - tile.name
                }
            }
        }
    }

    private fun edit(block: (androidx.datastore.preferences.core.MutablePreferences) -> Unit) {
        scope.launch { writing { settings.edit(block) } }
    }

    /** A write that fails (the phone's storage is full) is dropped instead of crashing the app. */
    private suspend fun writing(write: suspend () -> Unit) {
        try {
            write()
        } catch (_: IOException) {
        }
    }

    /**
     * Writes the choices of [updated]: stored defaults, notification choices and popup rows
     * replace the old ones, and the shortcut choices of earlier versions go. Hostnames and the
     * per-popup notify keys of earlier versions are left as they are.
     */
    private fun androidx.datastore.preferences.core.MutablePreferences.update(updated: Defaults) {
        if (updated.seeded) this[booleanPreferencesKey(Defaults.Keys.SEEDED)] = true
        val replaced = listOf(Defaults.Keys.VALUE_PREFIX, Defaults.Keys.NOTIFY_SETTING_PREFIX, Defaults.Keys.SHORTCUT_PREFIX)
        asMap().keys.filter { key -> replaced.any { key.name.startsWith(it) } }.forEach { remove(it) }
        updated.values.forEach { (id, value) -> this[stringPreferencesKey(Defaults.Keys.VALUE_PREFIX + id)] = value }
        updated.notifySettings.forEach { (id, on) -> this[booleanPreferencesKey(Defaults.Keys.NOTIFY_SETTING_PREFIX + id)] = on }
        this[HIDDEN_ROWS] = updated.hiddenRows
    }

    private fun <T> Flow<T>.stateInFirst(fallback: T): StateFlow<T> {
        val first = runBlocking { withTimeoutOrNull(FIRST_READ_TIMEOUT_MS) { this@stateInFirst.first() } } ?: fallback
        return stateIn(scope, SharingStarted.Eagerly, first)
    }

    private fun toDefaults(prefs: Preferences): Defaults {
        val all = prefs.asMap()
        return Defaults.Keys.read(
            strings = all.entries.mapNotNull { (k, v) -> (v as? String)?.let { k.name to it } }.toMap(),
            booleans = all.entries.mapNotNull { (k, v) -> (v as? Boolean)?.let { k.name to it } }.toMap(),
            hostnames = prefs[HOSTNAMES].orEmpty(),
            hiddenRows = prefs[HIDDEN_ROWS].orEmpty(),
        )
    }

    private companion object {
        const val FIRST_READ_TIMEOUT_MS = 1_000L
    }
}
