package to.wim.quicksettings.data

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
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
}
