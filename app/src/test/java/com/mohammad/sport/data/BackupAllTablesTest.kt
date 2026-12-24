package com.mohammad.sport.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.repo.AppRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

/** P0-5: schema-4 backup covers every Room table; weekly external write is due weekly. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class BackupAllTablesTest {
    private lateinit var db: AppDb
    private lateinit var repository: AppRepository

    @Before
    fun createDatabase() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .addCallback(AppDb.ftsSyncCallback)
            .build()
        repository = AppRepository(context, db)
    }

    @After
    fun closeDatabase() = db.close()

    @Test
    fun exportCoversEveryTableAndRestoreBringsRowsBack() = runBlocking {
        db.profileDao().upsert(ProfileEntity(1, "M", 1990, 175.0, "MODERATE", "LOSE"))
        db.foodDao().insertAll(
            listOf(FoodEntity("manual:1", "صنف", null, 100.0, 10.0, 10.0, 5.0, source = "MANUAL"))
        )
        db.weightDao().insert(WeightEntryEntity("w1", 20000, 86.25, bodyFatPct = 30.1))

        val json = repository.exportJson()
        val file = Backup.decode(json)
        assertEquals(4, file.schema)
        val liveTables = Backup.exportTables(db.openHelper.readableDatabase).map { it.name }.toSet()
        assertEquals("every live table is in the backup", liveTables, file.tables.map { it.name }.toSet())
        assertTrue("37 Room entities exported, was ${file.tables.size}", file.tables.size >= 37)

        // Wipe user rows, then restore must bring them back from the raw tables.
        val writable = db.openHelper.writableDatabase
        writable.execSQL("DELETE FROM weight_entry")
        writable.execSQL("DELETE FROM food")
        writable.execSQL("DELETE FROM profile")
        assertEquals(0, db.foodDao().all().size)

        repository.importJson(json)
        assertEquals(1, db.foodDao().all().size)
        assertEquals(86.25, db.weightDao().all().single().weightKg, 0.0)
        assertEquals(1990, db.profileDao().get()?.birthYear)
    }

    @Test
    fun partialTableBackupIsRejectedAndExistingDataSurvives() = runBlocking {
        db.foodDao().insertAll(
            listOf(FoodEntity("manual:keep", "يبقى", null, 100.0, 10.0, 10.0, 5.0, source = "MANUAL"))
        )
        val file = Backup.decode(repository.exportJson())
        val partial = file.copy(tables = file.tables.filterNot { it.name == "weight_entry" })

        val error = runCatching { repository.importJson(Backup.encode(partial)) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
        assertTrue(error!!.message!!.contains("missing tables"))
        assertTrue(error is IllegalArgumentException)
        assertTrue(error!!.message!!.contains("weight_entry"))
        assertEquals(listOf("manual:keep"), db.foodDao().all().map { it.id })
    }

    @Test
    fun corruptCriticalValueIsRejectedBeforeAnyDelete() = runBlocking {
        db.weightDao().insert(WeightEntryEntity("w-keep", 20000, 86.25))
        val file = Backup.decode(repository.exportJson())
        val corrupt = file.copy(tables = file.tables.map { table ->
            if (table.name != "weight_entry") table else table.copy(rows = table.rows.map { row ->
                row.mapIndexed { i, cell ->
                    if (table.columns[i] == "weightKg") RawCellDto("real", "-5.0") else cell
                }
            })
        })

        val error = runCatching { repository.importJson(Backup.encode(corrupt)) }.exceptionOrNull()
        assertTrue(error is IllegalArgumentException)
        assertTrue(error!!.message!!.contains("weight_entry.weightKg"))
        assertEquals(86.25, db.weightDao().all().single().weightKg, 0.0)
    }

    @Test
    fun rawTablesWithWrongSchemaOrAppAreRejected() = runBlocking {
        val file = Backup.decode(repository.exportJson())
        assertTrue(runCatching { repository.importJson(Backup.encode(file.copy(schema = 3))) }
            .exceptionOrNull() is IllegalArgumentException)
        assertTrue(runCatching { repository.importJson(Backup.encode(file.copy(app = "other-app"))) }
            .exceptionOrNull() is IllegalArgumentException)
    }

    @Test
    fun weeklyExternalBackupIsDueAfterSevenDays() {
        val now = 100L * ExternalBackup.weekMs
        assertTrue(ExternalBackup.isDue(null, now))
        assertFalse(ExternalBackup.isDue(now - ExternalBackup.weekMs + 1, now))
        assertTrue(ExternalBackup.isDue(now - ExternalBackup.weekMs, now))
    }
}
