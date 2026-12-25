package com.mohammad.sport.data

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.serialization.SerializationException
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class HijriYearOffset(
    val hijriYear: Int,
    val offsetDays: Int
)

@Serializable
data class AppSettings(
    val hijriYearOffsets: List<HijriYearOffset> = emptyList(),
    /** يعرض الاسم العربي في البحث. مقفول = الاسم الإنجليزي لو موجود، وإلا العربي. */
    val showArabicNames: Boolean = true
) {
    fun offsetForYear(year: Int): Int =
        hijriYearOffsets.firstOrNull { it.hijriYear == year }?.offsetDays ?: 0

    fun withShowArabicNames(value: Boolean): AppSettings = copy(showArabicNames = value)

    fun withHijriOffset(year: Int, offsetDays: Int): AppSettings {
        require(offsetDays in -2..2) { "Hijri offset must be between -2 and 2 days" }
        val updated = hijriYearOffsets.filterNot { it.hijriYear == year } +
            HijriYearOffset(year, offsetDays)
        return copy(hijriYearOffsets = updated.sortedBy(HijriYearOffset::hijriYear))
    }

    fun hasValidHijriOffsets(): Boolean =
        hijriYearOffsets.all { it.offsetDays in -2..2 } &&
            hijriYearOffsets.map(HijriYearOffset::hijriYear).distinct().size == hijriYearOffsets.size
}

object AppSettingsSerializer : Serializer<AppSettings> {
    private val json = Json {
        encodeDefaults = true
        ignoreUnknownKeys = true
    }

    override val defaultValue = AppSettings()

    override suspend fun readFrom(input: InputStream): AppSettings {
        val settings = try {
            json.decodeFromString<AppSettings>(input.readBytes().decodeToString())
        } catch (error: SerializationException) {
            throw CorruptionException("Unable to decode app settings", error)
        }
        if (!settings.hasValidHijriOffsets()) {
            throw CorruptionException("App settings contain an invalid Hijri offset")
        }
        return settings
    }

    override suspend fun writeTo(t: AppSettings, output: OutputStream) {
        output.write(json.encodeToString(t).encodeToByteArray())
    }
}

class SettingsStore private constructor(
    private val store: DataStore<AppSettings>
) {
    val data: Flow<AppSettings> = store.data

    suspend fun setHijriOffset(year: Int, offsetDays: Int) {
        store.updateData { it.withHijriOffset(year, offsetDays) }
    }

    suspend fun setShowArabicNames(value: Boolean) {
        store.updateData { it.withShowArabicNames(value) }
    }

    /** الإعدادات الحالية كقيمة واحدة، للنسخة الاحتياطية. */
    suspend fun snapshot(): AppSettings = store.data.first()

    /** استعادة إعدادات النسخة كوحدة واحدة، مش مفتاح مفتاح. */
    suspend fun replaceWith(settings: AppSettings) {
        store.updateData { settings }
    }

    companion object {
        @Volatile
        private var instance: SettingsStore? = null

        fun get(context: Context): SettingsStore = instance ?: synchronized(this) {
            instance ?: SettingsStore(
                DataStoreFactory.create(
                    serializer = AppSettingsSerializer,
                    produceFile = {
                        File(context.applicationContext.filesDir, "app_settings.json")
                    }
                )
            ).also { instance = it }
        }
    }
}
