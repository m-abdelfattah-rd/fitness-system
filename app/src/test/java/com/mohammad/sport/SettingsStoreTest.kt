package com.mohammad.sport

import androidx.datastore.core.DataStoreFactory
import com.mohammad.sport.data.AppSettings
import com.mohammad.sport.data.AppSettingsSerializer
import java.io.File
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class SettingsStoreTest {
    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun hijriOffsetsArePersistedByYearAndRangeChecked() {
        runBlocking {
            val settingsFile = File(temporaryFolder.root, "app_settings.json")
            val store = DataStoreFactory.create(
                serializer = AppSettingsSerializer,
                produceFile = { settingsFile }
            )

            assertEquals(0, store.data.first().offsetForYear(1448))
            store.updateData { it.withHijriOffset(1448, -2) }
            store.updateData { it.withHijriOffset(1448, 1) }
            store.updateData { it.withHijriOffset(1449, 2) }

            val saved = store.data.first()
            assertEquals(1, saved.offsetForYear(1448))
            assertEquals(2, saved.offsetForYear(1449))
            assertEquals(2, saved.hijriYearOffsets.size)
            assertThrows(IllegalArgumentException::class.java) {
                AppSettings().withHijriOffset(1448, 3)
            }
        }
    }
}
