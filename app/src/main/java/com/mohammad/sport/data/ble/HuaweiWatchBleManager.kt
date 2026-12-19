package com.mohammad.sport.data.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import com.mohammad.sport.domain.BleUuids
import com.mohammad.sport.domain.CharacteristicInfo
import com.mohammad.sport.domain.HeartRateParser
import com.mohammad.sport.domain.HeartRateReading
import com.mohammad.sport.domain.RscParser
import com.mohammad.sport.domain.StepInspector
import com.mohammad.sport.domain.WatchLinkState
import com.mohammad.sport.domain.WatchMatcher
import java.util.UUID

/**
 * Android BLE layer for Huawei Watch Fit 4 Pro on EMUI 13 / Android 12,
 * no Google Play Services. Standard GATT only:
 * scan -> bond (createBond) -> connect -> discover -> subscribe 0x2A37.
 *
 * Graceful degradation, in order:
 *  1. HR service present  -> live bpm stream.
 *  2. No HR service       -> CONNECTED_NO_HR, expose full GATT inspection
 *     list so step/HR candidates can be identified on-device.
 *  3. Connect/bond fails  -> FAILED; caller falls back to Huawei Health
 *     import (slice-huawei) or manual entry. Never fabricate readings.
 *
 * Permissions (caller requests at runtime):
 *  API 31+: BLUETOOTH_SCAN (neverForLocation), BLUETOOTH_CONNECT.
 *  API <=30: BLUETOOTH, BLUETOOTH_ADMIN, ACCESS_FINE_LOCATION for scan.
 * Manifest entries are in this slice's README.
 */
class HuaweiWatchBleManager(
    private val context: Context,
    private val listener: Listener,
) {
    interface Listener {
        fun onState(state: WatchLinkState, detailAr: String)
        fun onHeartRate(reading: HeartRateReading)
        fun onDiscovered(characteristics: List<CharacteristicInfo>)
        fun onStepCandidateValue(uuid: UUID, raw: ByteArray, decodedSteps: Long?)
        fun onBattery(percent: Int)
    }

    private val adapter: BluetoothAdapter? =
        (context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager)?.adapter

    private var gatt: BluetoothGatt? = null
    private var scanning = false
    private var bondReceiver: BroadcastReceiver? = null

    @SuppressLint("MissingPermission")
    fun startScan(savedAddress: String?) {
        val a = adapter
        if (a == null || !a.isEnabled) {
            listener.onState(WatchLinkState.BLUETOOTH_OFF, "البلوتوث مقفول. شغّله وحاول تاني.")
            return
        }
        // Fast path: reconnect to the already-paired watch.
        if (savedAddress != null) {
            runCatching { a.getRemoteDevice(savedAddress) }
                .getOrNull()?.let { connect(it); return }
        }
        val scanner = a.bluetoothLeScanner
        if (scanner == null) {
            listener.onState(WatchLinkState.FAILED, "ماسح البلوتوث مش متاح على الجهاز.")
            return
        }
        scanning = true
        listener.onState(WatchLinkState.SCANNING, "بدوّر على الساعة… قرّبها وافتح شاشتها.")
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        runCatching { scanner.startScan(null, settings, scanCallback) }
            .onFailure {
                scanning = false
                listener.onState(WatchLinkState.PERMISSION_DENIED, "إذن البلوتوث مرفوض.")
            }
    }

    @SuppressLint("MissingPermission")
    fun stopScan() {
        if (!scanning) return
        scanning = false
        runCatching { adapter?.bluetoothLeScanner?.stopScan(scanCallback) }
    }

    private val scanCallback = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val device = result.device
            @SuppressLint("MissingPermission")
            val name = runCatching { device.name }.getOrNull()
                ?: result.scanRecord?.deviceName
            val advertisesHr = result.scanRecord?.serviceUuids
                ?.any { it.uuid == BleUuids.HEART_RATE_SERVICE } == true
            if (WatchMatcher.looksLikeWatch(name) || advertisesHr) {
                stopScan()
                listener.onState(WatchLinkState.FOUND, "لقيت ${name ?: "الساعة"}، بوصل…")
                pairThenConnect(device)
            }
        }

        override fun onScanFailed(errorCode: Int) {
            scanning = false
            listener.onState(WatchLinkState.FAILED, "البحث فشل (كود $errorCode).")
        }
    }

    @SuppressLint("MissingPermission")
    private fun pairThenConnect(device: BluetoothDevice) {
        if (device.bondState == BluetoothDevice.BOND_BONDED) {
            connect(device); return
        }
        listener.onState(WatchLinkState.BONDING, "اقتران… وافق على الطلب اللي هيظهر على الساعة والموبايل.")
        unregisterBondReceiver()
        val receiver = object : BroadcastReceiver() {
            @SuppressLint("MissingPermission")
            override fun onReceive(c: Context, intent: Intent) {
                val d: BluetoothDevice? =
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        intent.getParcelableExtra(
                            BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java
                        )
                    } else {
                        @Suppress("DEPRECATION")
                        intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
                    }
                if (d?.address != device.address) return
                when (intent.getIntExtra(BluetoothDevice.EXTRA_BOND_STATE, -1)) {
                    BluetoothDevice.BOND_BONDED -> {
                        unregisterBondReceiver(); connect(device)
                    }
                    BluetoothDevice.BOND_NONE -> {
                        unregisterBondReceiver()
                        // Some Huawei firmware refuses bonding but allows a
                        // plain GATT connection; try once before failing.
                        connect(device)
                    }
                }
            }
        }
        bondReceiver = receiver
        context.registerReceiver(
            receiver, IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED)
        )
        if (!runCatching { device.createBond() }.getOrDefault(false)) {
            unregisterBondReceiver()
            connect(device)
        }
    }

    private fun unregisterBondReceiver() {
        bondReceiver?.let { runCatching { context.unregisterReceiver(it) } }
        bondReceiver = null
    }

    @SuppressLint("MissingPermission")
    private fun connect(device: BluetoothDevice) {
        listener.onState(WatchLinkState.CONNECTING, "بوصل بالساعة…")
        closeGatt()
        gatt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            device.connectGatt(context, false, gattCallback, BluetoothDevice.TRANSPORT_LE)
        } else {
            device.connectGatt(context, false, gattCallback)
        }
        if (gatt == null) {
            listener.onState(WatchLinkState.FAILED, "الاتصال ما بدأش. جرّب تاني أو استورد من Huawei Health.")
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(g: BluetoothGatt, status: Int, newState: Int) {
            when {
                newState == BluetoothProfile.STATE_CONNECTED -> {
                    listener.onState(WatchLinkState.DISCOVERING, "اتصلت، بفحص خدمات الساعة…")
                    g.discoverServices()
                }
                newState == BluetoothProfile.STATE_DISCONNECTED -> {
                    listener.onState(
                        WatchLinkState.DISCONNECTED,
                        "الساعة فصلت. القرايات المحفوظة زي ما هي، ومفيش أرقام اتخترعت."
                    )
                    closeGatt()
                }
            }
        }

        override fun onServicesDiscovered(g: BluetoothGatt, status: Int) {
            val all = g.services.flatMap { svc ->
                svc.characteristics.map { ch ->
                    CharacteristicInfo(
                        serviceUuid = svc.uuid,
                        uuid = ch.uuid,
                        canRead = ch.properties and BluetoothGattCharacteristic.PROPERTY_READ != 0,
                        canNotify = ch.properties and
                            (BluetoothGattCharacteristic.PROPERTY_NOTIFY or
                                BluetoothGattCharacteristic.PROPERTY_INDICATE) != 0,
                        canWrite = ch.properties and
                            (BluetoothGattCharacteristic.PROPERTY_WRITE or
                                BluetoothGattCharacteristic.PROPERTY_WRITE_NO_RESPONSE) != 0,
                    )
                }
            }
            listener.onDiscovered(all)

            val hr = g.getService(BleUuids.HEART_RATE_SERVICE)
                ?.getCharacteristic(BleUuids.HEART_RATE_MEASUREMENT)
            if (hr != null && subscribe(g, hr)) {
                listener.onState(WatchLinkState.STREAMING, "النبض شغال مباشر من الساعة.")
            } else {
                listener.onState(
                    WatchLinkState.CONNECTED_NO_HR,
                    "الساعة متصلة بس مش معلنة خدمة نبض قياسية. هنفحص الخصائص، " +
                        "ولو مفيش مصدر مؤكد هنستورد من Huawei Health."
                )
            }
            // Battery + step candidates: read/notify what exists.
            g.getService(BleUuids.BATTERY_SERVICE)
                ?.getCharacteristic(BleUuids.BATTERY_LEVEL)
                ?.let { read(g, it) }
            StepInspector.candidates(all).take(6).forEach { cand ->
                val ch = g.getService(cand.info.serviceUuid)
                    ?.getCharacteristic(cand.info.uuid) ?: return@forEach
                if (cand.info.canNotify) subscribe(g, ch)
                if (cand.info.canRead) read(g, ch)
            }
        }

        @Deprecated("API 33 replacement handled below")
        override fun onCharacteristicChanged(
            g: BluetoothGatt, ch: BluetoothGattCharacteristic,
        ) {
            @Suppress("DEPRECATION")
            handleValue(ch.uuid, ch.value ?: return)
        }

        override fun onCharacteristicChanged(
            g: BluetoothGatt, ch: BluetoothGattCharacteristic, value: ByteArray,
        ) = handleValue(ch.uuid, value)

        @Deprecated("API 33 replacement handled below")
        override fun onCharacteristicRead(
            g: BluetoothGatt, ch: BluetoothGattCharacteristic, status: Int,
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) {
                @Suppress("DEPRECATION")
                handleValue(ch.uuid, ch.value ?: return)
            }
        }

        override fun onCharacteristicRead(
            g: BluetoothGatt, ch: BluetoothGattCharacteristic,
            value: ByteArray, status: Int,
        ) {
            if (status == BluetoothGatt.GATT_SUCCESS) handleValue(ch.uuid, value)
        }
    }

    private fun handleValue(uuid: UUID, value: ByteArray) {
        when (uuid) {
            BleUuids.HEART_RATE_MEASUREMENT ->
                HeartRateParser.parse(value, System.currentTimeMillis())
                    ?.let { listener.onHeartRate(it) }
            BleUuids.BATTERY_LEVEL ->
                value.firstOrNull()?.let {
                    listener.onBattery(it.toInt() and 0xFF)
                }
            BleUuids.RSC_MEASUREMENT -> {
                // RSC gives speed/cadence/distance, not daily steps.
                // Surface raw + distance-derived estimate as UNCONFIRMED.
                val rsc = RscParser.parse(value)
                listener.onStepCandidateValue(uuid, value, rsc?.totalDistanceM?.toLong())
            }
            else ->
                listener.onStepCandidateValue(uuid, value, StepInspector.decodeSteps(value))
        }
    }

    @SuppressLint("MissingPermission")
    private fun subscribe(g: BluetoothGatt, ch: BluetoothGattCharacteristic): Boolean {
        if (!g.setCharacteristicNotification(ch, true)) return false
        val cccd = ch.getDescriptor(BleUuids.CCCD) ?: return true
        val enable = if (ch.properties and BluetoothGattCharacteristic.PROPERTY_INDICATE != 0) {
            BluetoothGattDescriptor.ENABLE_INDICATION_VALUE
        } else {
            BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
        }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            g.writeDescriptor(cccd, enable) == BluetoothGatt.GATT_SUCCESS
        } else {
            @Suppress("DEPRECATION")
            cccd.value = enable
            @Suppress("DEPRECATION")
            g.writeDescriptor(cccd)
        }
    }

    @SuppressLint("MissingPermission")
    private fun read(g: BluetoothGatt, ch: BluetoothGattCharacteristic) {
        runCatching { g.readCharacteristic(ch) }
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        stopScan()
        unregisterBondReceiver()
        runCatching { gatt?.disconnect() }
        closeGatt()
        listener.onState(WatchLinkState.IDLE, "فصلت الساعة.")
    }

    @SuppressLint("MissingPermission")
    private fun closeGatt() {
        runCatching { gatt?.close() }
        gatt = null
    }
}
