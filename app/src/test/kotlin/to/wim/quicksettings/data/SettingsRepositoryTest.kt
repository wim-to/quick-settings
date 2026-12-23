package to.wim.quicksettings.data

import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.preferencesOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import to.wim.quicksettings.settings.Catalog
import to.wim.quicksettings.settings.TileId
import to.wim.quicksettings.settings.Toggle
import java.io.InputStream
import java.io.OutputStream

class SettingsRepositoryTest {
    @get:Rule val folder = TemporaryFolder()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @After fun stop() = scope.cancel()

    private fun file(name: String) = folder.root.resolve("$name.preferences_pb")

    private fun store(name: String): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(startOverWhenDamaged(), scope = scope) { file(name) }

    @Test
    fun `a damaged file starts over and can be written again`() =
        runBlocking {
            for (name in listOf("settings", "device")) file(name).writeBytes(ByteArray(40) { -1 })
            val repository = SettingsRepository(store("settings"), store("device"), scope)
            assertFalse(repository.defaults.value.seeded)

            repository.setDefault(Catalog.AlwaysOn, Toggle.ON)
            repository.setAdded(TileId.Timeout, true)

            withTimeout(5_000) { repository.defaults.first { it.of(Catalog.AlwaysOn) == Toggle.ON } }
            withTimeout(5_000) { repository.addedTiles.first { it == setOf(TileId.Timeout) } }
            Unit
        }

    @Test
    fun `what a setting was before survives a restart and can be forgotten`() =
        runBlocking {
            val device = store("device")
            val settings = store("settings")
            val memory = SettingsRepository(settings, device, scope).memory
            memory.remember("a", "11")
            assertEquals("11", memory.recall("a"))
            withTimeout(5_000) { device.data.first { it.asMap().isNotEmpty() } }

            val restarted = SettingsRepository(settings, device, scope).memory
            assertEquals("11", restarted.recall("a"))
            restarted.remember("a", null)
            assertNull(restarted.recall("a"))
            withTimeout(5_000) { device.data.first { it.asMap().isEmpty() } }
            Unit
        }

    /** DataStore 1.2 kept the old value for good when reading started during a write. */
    @Test
    fun `reading that starts during a write still gets what was written`() =
        runBlocking {
            val key = booleanPreferencesKey("on")
            val writing = CompletableDeferred<Unit>()
            val finish = CompletableDeferred<Unit>()
            val slow =
                object : Serializer<Preferences> {
                    override val defaultValue = emptyPreferences()

                    override suspend fun readFrom(input: InputStream) = preferencesOf(key to (input.read() == 1))

                    override suspend fun writeTo(
                        t: Preferences,
                        output: OutputStream,
                    ) {
                        writing.complete(Unit)
                        finish.await()
                        output.write(1)
                    }
                }
            val store = DataStoreFactory.create(slow, scope = scope) { file("slow") }
            store.data.first()
            val write = launch(Dispatchers.Default) { store.edit { it[key] = true } }
            writing.await()

            withTimeout(5_000) {
                store.data.first { stored ->
                    finish.complete(Unit)
                    stored[key] == true
                }
            }
            write.join()
        }
}
