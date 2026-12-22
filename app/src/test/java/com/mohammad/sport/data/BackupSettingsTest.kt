package com.mohammad.sport.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.repo.AppRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

/**
 * #238: النسخة الاحتياطية لازم تحمل إعدادات المستخدم (DataStore) وترجّعها عند الاستعادة،
 * مش جداول Room بس. قبل الإصلاح الإعدادات بتضيع من غير ما حد يقول.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class BackupSettingsTest {
    private val json = Json { encodeDefaults = true }

    private lateinit var context: Context
    private lateinit var db: AppDb
    private lateinit var repository: AppRepository

    @Before
    fun createDatabase() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .addCallback(AppDb.ftsSyncCallback)
            .build()
        repository = AppRepository(context, db)
    }

    @After
    fun closeDatabase() = db.close()

    @Test
    fun settingsSurviveBackupAndRestore() = runBlocking {
        val settings = SettingsStore.get(context)
        settings.setShowArabicNames(false)
        settings.setHijriOffset(1447, -1)

        val json = repository.exportJson()

        // المستخدم غيّر إعداداته بعد ما عمل النسخة، أو التليفون اتمسح.
        settings.setShowArabicNames(true)
        settings.setHijriOffset(1447, 0)

        repository.importJson(json)

        val after = settings.data.first()
        assertFalse("showArabicNames لازم يرجع من النسخة", after.showArabicNames)
        assertEquals("إزاحة السنة الهجرية لازم ترجع من النسخة", -1, after.offsetForYear(1447))
    }

    /** أي إعداد جديد في AppSettings لازم يتحمل في النسخة، وإلا البناء يفشل. */
    @Test
    fun everyAppSettingFieldIsCarriedByTheBackup() {
        val settingKeys = Json.parseToJsonElement(json.encodeToString(AppSettings())).jsonObject.keys
        val backupKeys = Json.parseToJsonElement(json.encodeToString(SettingsDto())).jsonObject.keys
        assertEquals("أي إعداد جديد لازم يتحمل في النسخة الاحتياطية", settingKeys, backupKeys)
    }
}
