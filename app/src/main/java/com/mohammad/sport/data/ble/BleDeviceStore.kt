package com.mohammad.sport.data.ble

import android.content.Context
import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.flow.Flow
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

/** الأجهزة اللي اختارها المستخدم. ملف صغير في DataStore، ومفيش أي لمس لقاعدة البيانات. */
@Serializable
data class ChosenDevices(
    val scaleAddress: String? = null,
    val scaleName: String? = null,
    val watchAddress: String? = null,
    val watchName: String? = null,
)

private object ChosenDevicesSerializer : Serializer<ChosenDevices> {
    private val json = Json { ignoreUnknownKeys = true }

    override val defaultValue = ChosenDevices()

    override suspend fun readFrom(input: InputStream): ChosenDevices =
        try {
            json.decodeFromString<ChosenDevices>(input.readBytes().decodeToString())
        } catch (error: SerializationException) {
            throw CorruptionException("Unable to decode chosen BLE devices", error)
        }

    override suspend fun writeTo(t: ChosenDevices, output: OutputStream) {
        output.write(json.encodeToString(t).encodeToByteArray())
    }
}

class BleDeviceStore private constructor(private val store: DataStore<ChosenDevices>) {

    val chosen: Flow<ChosenDevices> = store.data

    suspend fun setScale(address: String?, name: String?) {
        store.updateData { it.copy(scaleAddress = address, scaleName = name) }
    }

    suspend fun setWatch(address: String?, name: String?) {
        store.updateData { it.copy(watchAddress = address, watchName = name) }
    }

    companion object {
        @Volatile
        private var instance: BleDeviceStore? = null

        fun get(context: Context): BleDeviceStore = instance ?: synchronized(this) {
            instance ?: BleDeviceStore(
                DataStoreFactory.create(
                    serializer = ChosenDevicesSerializer,
                    produceFile = { File(context.applicationContext.filesDir, "ble_devices.json") },
                )
            ).also { instance = it }
        }
    }
}
