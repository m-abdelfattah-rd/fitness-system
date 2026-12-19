package com.mohammad.sport.data.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.BluetoothLeScanner
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.ParcelUuid
import java.util.UUID

/**
 * اتصال الساعة: بحث عن خدمة النبض 0x180D والاشتراك في Heart Rate Measurement 0x2A37.
 *
 * الساعة مش بتبعت نبض على البلوتوث غير لما المستخدم يشغّل HR Data Broadcasts من
 * إعداداتها، والكود هنا مبيفترضش إن ده حاصل: لو مفيش إشعارات، الحالة تفضل متصلة
 * من غير قياسات، والشرح للمستخدم في الشاشة مش هنا.
 */
class HrBleRepository(private val context: Context) {

    interface Sink {
        fun onHeartRate(sample: HeartRateSample)
        fun onHeartRateState(state: HeartRateState)
    }

    sealed interface HeartRateState {
        data object Idle : HeartRateState
        data object Scanning : HeartRateState
        data class Connected(val name: String?) : HeartRateState
        data class Failed(val reason: Failure) : HeartRateState
    }

    enum class Failure {
        MISSING_PERMISSION,
        BLUETOOTH_OFF,
        UNSUPPORTED,
        CONNECT_FAILED,
        DISCOVERY_FAILED,
    }

    data class DiscoveredWatch(val address: String, val name: String?, val rssi: Int)

    private val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? = manager?.adapter

    private var scanner: BluetoothLeScanner? = null
    private var activeScanCallback: ScanCallback? = null
    private var gatt: BluetoothGatt? = null
    private var sink: Sink? = null
    private var scanning = false
    private val seen = mutableSetOf<String>()

    fun hasScanPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            granted(Manifest.permission.BLUETOOTH_SCAN) && granted(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            granted(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    @SuppressLint("MissingPermission")
    fun startScan(onFound: (DiscoveredWatch) -> Unit, onState: (HeartRateState) -> Unit) {
        val scanner = adapter?.bluetoothLeScanner
        if (adapter == null || !adapter.isEnabled) {
            onState(HeartRateState.Failed(Failure.BLUETOOTH_OFF))
            return
        }
        if (scanner == null) {
            onState(HeartRateState.Failed(Failure.UNSUPPORTED))
            return
        }
        if (!hasScanPermission()) {
            onState(HeartRateState.Failed(Failure.MISSING_PERMISSION))
            return
        }
        if (scanning) return
        seen.clear()
        this.scanner = scanner
        scanning = true
        val filter = ScanFilter.Builder().setServiceUuid(ParcelUuid(HEART_RATE_SERVICE)).build()
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
        val cb = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val address = result.device.address ?: return
                if (!seen.add(address)) return
                onFound(DiscoveredWatch(address, result.scanRecord?.deviceName ?: result.device.name, result.rssi))
            }

            override fun onScanFailed(errorCode: Int) {
                scanning = false
                onState(HeartRateState.Failed(Failure.UNSUPPORTED))
            }
        }
        activeScanCallback = cb
        scanner.startScan(listOf(filter), settings, cb)
        onState(HeartRateState.Scanning)
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        if (!scanning) return
        scanning = false
        val cb = activeScanCallback
        activeScanCallback = null
        if (hasScanPermission() && cb != null) scanner?.stopScan(cb)
        scanner = null
    }

    @SuppressLint("MissingPermission")
    fun connect(address: String, sink: Sink) {
        if (!hasScanPermission()) {
            sink.onHeartRateState(HeartRateState.Failed(Failure.MISSING_PERMISSION))
            return
        }
        val device = adapter?.getRemoteDevice(address)
        if (device == null) {
            sink.onHeartRateState(HeartRateState.Failed(Failure.UNSUPPORTED))
            return
        }
        stopScan()
        this.sink = sink
        gatt = device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        gatt?.let {
            if (hasScanPermission()) it.disconnect()
            it.close()
        }
        gatt = null
        sink = null
    }

    fun close() {
        stopScan()
        disconnect()
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                sink?.onHeartRateState(HeartRateState.Connected(gatt.device.name))
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                sink?.onHeartRateState(HeartRateState.Idle)
            } else if (status != BluetoothGatt.GATT_SUCCESS) {
                sink?.onHeartRateState(HeartRateState.Failed(Failure.CONNECT_FAILED))
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                sink?.onHeartRateState(HeartRateState.Failed(Failure.DISCOVERY_FAILED))
                return
            }
            subscribe(gatt)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            if (characteristic.uuid == HEART_RATE_MEASUREMENT) {
                HeartRateFrames.parse(value)?.let { sink?.onHeartRate(it) }
            }
        }

        @Deprecated("Android 13 بقت بتمرر القيمة في onCharacteristicChanged(gatt, characteristic, value)")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            if (characteristic.uuid != HEART_RATE_MEASUREMENT) return
            val value = characteristic.value ?: return
            HeartRateFrames.parse(value)?.let { sink?.onHeartRate(it) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun subscribe(gatt: BluetoothGatt) {
        val characteristic = gatt.getService(HEART_RATE_SERVICE)?.getCharacteristic(HEART_RATE_MEASUREMENT) ?: return
        if (!hasScanPermission()) return
        gatt.setCharacteristicNotification(characteristic, true)
        val cccd = characteristic.getDescriptor(CLIENT_CHARACTERISTIC_CONFIG) ?: return
        val value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeDescriptor(cccd, value)
        } else {
            @Suppress("DEPRECATION")
            cccd.value = value
            @Suppress("DEPRECATION")
            gatt.writeDescriptor(cccd)
        }
    }

    private fun granted(permission: String): Boolean =
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    companion object {
        val HEART_RATE_SERVICE: UUID = uuid(0x180D)
        val HEART_RATE_MEASUREMENT: UUID = uuid(0x2A37)
        val CLIENT_CHARACTERISTIC_CONFIG: UUID = uuid(0x2902)

        private fun uuid(short: Int): UUID =
            UUID.fromString(String.format("0000%04x-0000-1000-8000-00805f9b34fb", short))
    }
}
