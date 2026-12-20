package com.mohammad.sport.data.ble

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

/**
 * اتصال الميزان: بحث بالخدمتين 0x181D و0x181B، اتصال، والاشتراك في الـindications
 * بتاعة الوزن وتكوين الجسم، وتسليم القياسات لـ[Sink].
 *
 * مفيش أي كتابة في قاعدة البيانات هنا. القراءة بس، والتسليم للسink.
 * كل عملية GATT بتتنفذ واحدة ورا التانية: الـstack بيسقط العمليات اللي بتتبعت مع بعض.
 */
class BleScaleRepository(private val context: Context) {

    /** اللي بيستقبل القياسات. */
    interface Sink {
        fun onWeight(measurement: WeightMeasurement)
        fun onBodyComposition(measurement: BodyCompositionMeasurement)
        fun onScaleState(state: ScaleState)

        /**
         * قياس من ميزان Hagrid (HUAWEI Scale 3 Pro وأخواته)، بكل تفاصيله:
         * الدهون والنبض والوقت، وهل القياس حي ولا من ذاكرة الميزان.
         *
         * الدالة ليها تنفيذ فاضي عن قصد: المسار القياسي مش ملزم بيها، واللي
         * عايز القياس الخام بيتعامل معاه هنا.
         */
        fun onHagridReading(reading: HagridReading) {}
    }

    sealed interface ScaleState {
        data object Idle : ScaleState
        data object Scanning : ScaleState
        data class Connected(val name: String?) : ScaleState
        data class Failed(val reason: Failure) : ScaleState
    }

    enum class Failure {
        MISSING_PERMISSION,
        BLUETOOTH_OFF,
        UNSUPPORTED,
        CONNECT_FAILED,
        DISCOVERY_FAILED,

        /** ميزان Hagrid رفض المصافحة: مفتاح غلط أو نسخة مش مدعومة. */
        AUTH_FAILED,

        /** الجهاز اللي بالاسم ده مش ميزان Hagrid، رغم إن الاسم بيقول كده. */
        NOT_A_HAGRID_SCALE,

        /** المصافحة نجحت بس الميزان ما بعتش قياس في الوقت المتوقع. */
        NO_MEASUREMENT,
    }

    /** ميزان ظاهر في البحث. العنوان هو المفتاح اللي بيتخزن. */
    data class DiscoveredScale(val address: String, val name: String?, val rssi: Int)

    private val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? = manager?.adapter

    private var scanner: android.bluetooth.le.BluetoothLeScanner? = null
    private var activeScanCallback: ScanCallback? = null
    private var gatt: BluetoothGatt? = null
    private var sink: Sink? = null
    private var scanning = false
    private val seen = mutableSetOf<String>()

    /** ميزان Hagrid لما يكون هو المختار: مسار منفصل تماماً عن [gatt] القياسي. */
    private var hagrid: HagridScaleLink? = null

    /** ملف المستخدم اللي الميزان بيحسب بيه تكوين الجسم (سن/نوع/طول/وزن). */
    private var hagridProfile: HagridProfile? = null

    /** الأسماء اللي شفناها في البحث، عشان اختيار الميزان بعد كده يعرف نوعه. */
    private val discoveredNames = mutableMapOf<String, String>()

    private val pending = ArrayDeque<() -> Unit>()
    private var operationInFlight = false

    fun hasScanPermission(): Boolean =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            granted(Manifest.permission.BLUETOOTH_SCAN) && granted(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            granted(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    @SuppressLint("MissingPermission")
    fun startScan(onFound: (DiscoveredScale) -> Unit, onState: (ScaleState) -> Unit) {
        val scanner = adapter?.bluetoothLeScanner
        if (adapter == null || !adapter.isEnabled) {
            onState(ScaleState.Failed(Failure.BLUETOOTH_OFF))
            return
        }
        if (scanner == null) {
            onState(ScaleState.Failed(Failure.UNSUPPORTED))
            return
        }
        if (!hasScanPermission()) {
            onState(ScaleState.Failed(Failure.MISSING_PERMISSION))
            return
        }
        if (scanning) return
        seen.clear()
        this.scanner = scanner
        scanning = true
        val settings = ScanSettings.Builder()
            .setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY)
            .build()
        val cb = callback(onFound, onState)
        activeScanCallback = cb
        // البحث من غير فلتر خدمة، والفلترة في الـcallback. السبب: ميزان هواوي
        // بيعرض نفسه باسم (Hagrid-B29 / HUAWEI Scale 3 Pro-) ومش مضمون إنه
        // بيحط خدمة الوزن في الإعلان، وفلتر الخدمة كان بيخفيه تماماً. اللي
        // بيتعرض للمستخدم هو نفسه اللي كان: ميزان بيعلن 0x181D أو 0x181B،
        // أو اسمه اسم عيلة Hagrid.
        scanner.startScan(null, settings, cb)
        onState(ScaleState.Scanning)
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
            sink.onScaleState(ScaleState.Failed(Failure.MISSING_PERMISSION))
            return
        }
        val device = adapter?.getRemoteDevice(address)
        if (device == null) {
            sink.onScaleState(ScaleState.Failed(Failure.UNSUPPORTED))
            return
        }
        stopScan()
        this.sink = sink
        pending.clear()
        operationInFlight = false
        // الاسم هو اللي بيحدد المسار: ميزان هواوي ليه مصافحة وقناة مشفّرة،
        // وأي ميزان تاني بيفضل على المسار القياسي زي ما هو.
        val name = discoveredNames[address] ?: runCatching { device.name }.getOrNull()
        if (HagridScaleNames.looksLikeHagrid(name)) {
            connectHagrid(address, sink)
            return
        }
        gatt = device.connectGatt(context, false, gattCallback, android.bluetooth.BluetoothDevice.TRANSPORT_LE)
    }

    /**
     * اتصال ميزان Hagrid. المسار القياسي فوق ما اتغيّرش: ده اتصال GATT تاني
     * بكوده، وبيسلّم القياس لـ[Sink.onHagridReading].
     */
    private fun connectHagrid(address: String, sink: Sink) {
        val link = HagridScaleLink(
            context = context,
            address = address,
            profile = hagridProfile,
            sink = object : HagridScaleLink.Sink {
                override fun onReading(reading: HagridReading) {
                    sink.onHagridReading(reading)
                }

                override fun onPhase(phase: HagridScaleLink.Phase) {
                    when (phase) {
                        HagridScaleLink.Phase.CLOSED -> sink.onScaleState(ScaleState.Idle)
                        else -> sink.onScaleState(ScaleState.Connected(address))
                    }
                }

                override fun onFailure(failure: HagridScaleLink.Failure) {
                    sink.onScaleState(ScaleState.Failed(failure.toScaleFailure()))
                }

                override fun onHistoryFinished(count: Int) = Unit
            },
        )
        hagrid = link
        link.connect()
    }

    /** ملف المستخدم للميزان، بيتقرا من البروفايل قبل الاتصال. */
    fun setHagridProfile(profile: HagridProfile?) {
        hagridProfile = profile
    }

    /** قراءة القياسات المخزنة في ذاكرة الميزان. */
    fun readHistory() {
        hagrid?.requestHistory()
    }

    private fun HagridScaleLink.Failure.toScaleFailure(): Failure = when (this) {
        HagridScaleLink.Failure.MISSING_PERMISSION -> Failure.MISSING_PERMISSION
        HagridScaleLink.Failure.BLUETOOTH_OFF -> Failure.BLUETOOTH_OFF
        HagridScaleLink.Failure.CONNECT_FAILED -> Failure.CONNECT_FAILED
        HagridScaleLink.Failure.DISCOVERY_FAILED -> Failure.DISCOVERY_FAILED
        HagridScaleLink.Failure.NOT_A_HAGRID_SCALE -> Failure.NOT_A_HAGRID_SCALE
        HagridScaleLink.Failure.AUTH_FAILED,
        HagridScaleLink.Failure.WORK_KEY_REJECTED -> Failure.AUTH_FAILED
        HagridScaleLink.Failure.NO_MEASUREMENT -> Failure.NO_MEASUREMENT
    }

    @SuppressLint("MissingPermission")
    fun disconnect() {
        hagrid?.close()
        hagrid = null
        gatt?.let {
            if (hasScanPermission()) it.disconnect()
            it.close()
        }
        gatt = null
        sink = null
        pending.clear()
        operationInFlight = false
    }

    fun close() {
        stopScan()
        disconnect()
    }

    private fun callback(onFound: (DiscoveredScale) -> Unit, onState: (ScaleState) -> Unit) = object : ScanCallback() {
        @SuppressLint("MissingPermission")
        override fun onScanResult(callbackType: Int, result: ScanResult) {
            val address = result.device.address ?: return
            val name = result.scanRecord?.deviceName ?: runCatching { result.device.name }.getOrNull()
            val advertisesScale = result.scanRecord?.serviceUuids?.any {
                it.uuid == WEIGHT_SCALE_SERVICE || it.uuid == BODY_COMPOSITION_SERVICE
            } == true
            if (!advertisesScale && !HagridScaleNames.looksLikeHagrid(name)) return
            if (!seen.add(address)) return
            name?.let { discoveredNames[address] = it }
            onFound(DiscoveredScale(address, name, result.rssi))
        }

        override fun onScanFailed(errorCode: Int) {
            scanning = false
            onState(ScaleState.Failed(Failure.UNSUPPORTED))
        }
    }

    private val gattCallback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            if (newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS) {
                sink?.onScaleState(ScaleState.Connected(gatt.device.name))
                gatt.discoverServices()
            } else if (newState == BluetoothProfile.STATE_DISCONNECTED) {
                sink?.onScaleState(ScaleState.Idle)
            } else if (status != BluetoothGatt.GATT_SUCCESS) {
                sink?.onScaleState(ScaleState.Failed(Failure.CONNECT_FAILED))
            }
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            operationFinished()
        }

        override fun onCharacteristicWrite(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
            operationFinished()
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                sink?.onScaleState(ScaleState.Failed(Failure.DISCOVERY_FAILED))
                return
            }
            // الميزان بيبعت القياسات المخزنة أول ما العميل يشترك، فالاشتراك نفسه هو الطلب.
            subscribe(gatt, WEIGHT_SCALE_SERVICE, WEIGHT_MEASUREMENT)
            subscribe(gatt, BODY_COMPOSITION_SERVICE, BODY_COMPOSITION_MEASUREMENT)
            writeCurrentTimeIfPresent(gatt)
        }

        override fun onCharacteristicChanged(
            gatt: BluetoothGatt,
            characteristic: BluetoothGattCharacteristic,
            value: ByteArray,
        ) {
            deliver(characteristic.uuid, value)
        }

        @Deprecated("Android 13 بقت بتمرر القيمة في onCharacteristicChanged(gatt, characteristic, value)")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            val value = characteristic.value ?: return
            deliver(characteristic.uuid, value)
        }
    }

    private fun deliver(uuid: UUID, value: ByteArray) {
        when (uuid) {
            WEIGHT_MEASUREMENT -> ScaleFrames.parseWeight(value)?.let { sink?.onWeight(it) }
            BODY_COMPOSITION_MEASUREMENT -> ScaleFrames.parseBodyComposition(value)?.let { sink?.onBodyComposition(it) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun subscribe(gatt: BluetoothGatt, serviceUuid: UUID, characteristicUuid: UUID) {
        val service = gatt.getService(serviceUuid) ?: return
        val characteristic = service.getCharacteristic(characteristicUuid) ?: return
        if (!hasScanPermission()) return
        gatt.setCharacteristicNotification(characteristic, true)
        val cccd = characteristic.getDescriptor(CLIENT_CHARACTERISTIC_CONFIG) ?: return
        enqueue { writeDescriptor(gatt, cccd, BluetoothGattDescriptor.ENABLE_INDICATION_VALUE) }
    }

    /** بعض الموازين بتطلب الوقت الحالي؛ لو الخاصية مش موجودة بنكمل عادي. */
    @SuppressLint("MissingPermission")
    private fun writeCurrentTimeIfPresent(gatt: BluetoothGatt) {
        val characteristic = gatt.getService(CURRENT_TIME_SERVICE)?.getCharacteristic(CURRENT_TIME) ?: return
        val now = LocalDateTime.now(ZoneId.systemDefault())
        val value = ByteArray(10)
        value[0] = (now.year and 0xFF).toByte()
        value[1] = ((now.year shr 8) and 0xFF).toByte()
        value[2] = now.monthValue.toByte()
        value[3] = now.dayOfMonth.toByte()
        value[4] = now.hour.toByte()
        value[5] = now.minute.toByte()
        value[6] = now.second.toByte()
        // يوم الأسبوع: 1 = الاثنين حسب الـspec.
        value[7] = now.dayOfWeek.value.toByte()
        value[8] = 0
        value[9] = 0
        enqueue { writeCharacteristic(gatt, characteristic, value) }
    }

    private fun enqueue(operation: () -> Unit) {
        pending.addLast(operation)
        runNext()
    }

    /** العملية خلصت (نجحت أو فشلت): بنفك القفل ونبعت اللي بعدها، عشان очередь ما تقفش. */
    private fun operationFinished() {
        operationInFlight = false
        runNext()
    }

    private fun runNext() {
        if (operationInFlight) return
        val next = pending.removeFirstOrNull() ?: return
        operationInFlight = true
        next()
    }

    @SuppressLint("MissingPermission")
    private fun writeDescriptor(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, value: ByteArray) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeDescriptor(descriptor, value)
        } else {
            @Suppress("DEPRECATION")
            descriptor.value = value
            @Suppress("DEPRECATION")
            gatt.writeDescriptor(descriptor)
        }
    }

    @SuppressLint("MissingPermission")
    private fun writeCharacteristic(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(characteristic, value, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
        } else {
            @Suppress("DEPRECATION")
            characteristic.value = value
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(characteristic)
        }
    }

    private fun granted(permission: String): Boolean =
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    companion object {
        val WEIGHT_SCALE_SERVICE: UUID = uuid(0x181D)
        val WEIGHT_MEASUREMENT: UUID = uuid(0x2A9D)
        val WEIGHT_FEATURE: UUID = uuid(0x2A9E)
        val BODY_COMPOSITION_SERVICE: UUID = uuid(0x181B)
        val BODY_COMPOSITION_MEASUREMENT: UUID = uuid(0x2A9C)
        val CURRENT_TIME_SERVICE: UUID = uuid(0x1805)
        val CURRENT_TIME: UUID = uuid(0x2A2B)
        val CLIENT_CHARACTERISTIC_CONFIG: UUID = uuid(0x2902)

        private fun uuid(short: Int): UUID =
            UUID.fromString(String.format("0000%04x-0000-1000-8000-00805f9b34fb", short))
    }
}
