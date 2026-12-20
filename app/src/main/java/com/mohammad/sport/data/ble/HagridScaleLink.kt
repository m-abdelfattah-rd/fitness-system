package com.mohammad.sport.data.ble

import android.annotation.SuppressLint
import android.bluetooth.BluetoothGatt
import android.bluetooth.BluetoothGattCallback
import android.bluetooth.BluetoothGattCharacteristic
import android.bluetooth.BluetoothGattDescriptor
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import java.security.SecureRandom
import java.util.UUID
import kotlin.math.roundToInt

/**
 * اتصال ميزان هواوي ببروتوكول Hagrid (Scale 3 Pro وأخواته).
 *
 * ده مسار منفصل تماماً عن [BleScaleRepository] القياسي: الميزان ده بيعلن خدمات
 * GATT قياسية (0x181D و0x181B و0x181C و0x1805)، لكن القياس نفسه مش في
 * 0x2A9D القياسي: هو في خصائص مخصصة، ومقفول بمصافحة HMAC ومفتاح شغل AES.
 * المسار القياسي بيفضل زي ما هو لباقي الموازين، والاختيار بينهم بالاسم اللي
 * الميزان بيعلنه ([HagridScaleNames]).
 *
 * الترتيب اللي الميزان بيمشيه، وكل خطوة بتفتح اللي بعدها:
 * 1. اشترك في خصائص المصافحة (181C)، وابعت طلب مصافحة فاضي.
 * 2. الميزان بيبعت randA؛ إحنا بنرد randB + توكن HMAC بمفتاح CAK.
 * 3. بنتحقق من توكن الميزان، ونشتق مفتاح الجذر من C1/C2/عنوان البلوتوث.
 * 4. بنبعت مفتاح شغل AES-CTR مشفّر بمفتاح الجذر؛ كل اللي بعده مشفّر بيه.
 * 5. بنكتب الوقت ووحدة الوزن (كجم) وملف المستخدم (سن/نوع/طول/وزن).
 * 6. بنطلب قياس حي من خاصية الوزن المخصصة، ونسأل عن الحالة كل 3 ثواني لحد
 *    ما القياس الكامل يوصل أو الوقت يخلص.
 * 7. القراءة من ذاكرة الميزان عند الطلب: طلب واحد، وكل إشعار سجل، وآخر سجل
 *    بيقول إن الذاكرة خلصت.
 *
 * كل عملية GATT بتتنفذ لوحدها: الـstack بيرمي العمليات اللي بتتبعت مع بعض.
 * مفيش أي كتابة في قاعدة البيانات هنا: القياسات بتتسلّم لـ[Sink].
 */
class HagridScaleLink(
    private val context: Context,
    private val address: String,
    private val profile: HagridProfile?,
    private val sink: Sink,
) {

    interface Sink {
        fun onReading(reading: HagridReading)
        fun onPhase(phase: Phase)
        fun onFailure(failure: Failure)
        fun onHistoryFinished(count: Int)
    }

    enum class Phase { CONNECTING, HANDSHAKING, READY, MEASURING, HISTORY, CLOSED }

    enum class Failure {
        MISSING_PERMISSION,
        BLUETOOTH_OFF,
        CONNECT_FAILED,
        DISCOVERY_FAILED,
        NOT_A_HAGRID_SCALE,
        AUTH_FAILED,
        WORK_KEY_REJECTED,
        NO_MEASUREMENT,
    }

    private val manager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter = manager?.adapter
    private val handler = Handler(Looper.getMainLooper())
    private val random = SecureRandom()

    private var gatt: BluetoothGatt? = null
    private var phase = Phase.CLOSED
    private var workKey: ByteArray? = null
    private var randA: ByteArray? = null
    private var randB: ByteArray? = null
    private var weightIsPounds = false

    private val accumulators = HashMap<UUID, HagridFrames.Accumulator>()
    private val pendingOps = ArrayDeque<() -> Unit>()
    private var opInFlight = false

    private var pendingReading: HagridReading? = null
    /** قياس حي اتسلّم خلاص في الجلسة دي؛ الميزان بيكرر الحزم وهو بيستقر. */
    private var livePublished = false
    private var statusPolls = 0
    private var finalRequestSent = false
    private var historyActive = false
    private var historyRecords = 0
    private var historyWanted = false

    private val authTimeout = Runnable {
        if (phase == Phase.HANDSHAKING) fail(Failure.AUTH_FAILED)
    }
    private val userInfoTimeout = Runnable { requestMeasurement() }
    private val pollTick = Runnable { onPollTick() }
    private val measureDeadline = Runnable { onMeasureDeadline() }
    private val historyTimeout = Runnable { finishHistory() }

    @SuppressLint("MissingPermission")
    fun connect() {
        val adapter = adapter
        if (adapter == null || !adapter.isEnabled) {
            fail(Failure.BLUETOOTH_OFF)
            return
        }
        if (!hasPermission()) {
            fail(Failure.MISSING_PERMISSION)
            return
        }
        val device = try {
            adapter.getRemoteDevice(address)
        } catch (error: IllegalArgumentException) {
            fail(Failure.CONNECT_FAILED)
            return
        }
        setPhase(Phase.CONNECTING)
        gatt = device.connectGatt(context, false, callback, android.bluetooth.BluetoothDevice.TRANSPORT_LE)
    }

    /**
     * قراءة ذاكرة الميزان. لو لسه مش جاهز، الطلب بيتحفظ وينفّذ أول ما يبقى جاهز،
     * لأن الميزان ما بيقبلش أوامر غير بعد المصافحة.
     */
    fun requestHistory() {
        historyWanted = true
        if (phase == Phase.READY) startHistory()
    }

    fun close() {
        cancelTimers()
        val gatt = gatt
        if (gatt != null && hasPermission()) {
            gatt.disconnect()
            gatt.close()
        }
        this.gatt = null
        workKey = null
        pendingOps.clear()
        opInFlight = false
        accumulators.clear()
        historyActive = false
        setPhase(Phase.CLOSED)
    }

    // ------------------------------------------------------------- الجلسة

    private val callback = object : BluetoothGattCallback() {
        @SuppressLint("MissingPermission")
        override fun onConnectionStateChange(gatt: BluetoothGatt, status: Int, newState: Int) {
            when {
                newState == BluetoothProfile.STATE_CONNECTED && status == BluetoothGatt.GATT_SUCCESS -> {
                    setPhase(Phase.CONNECTING)
                    gatt.discoverServices()
                }
                newState == BluetoothProfile.STATE_DISCONNECTED -> {
                    cancelTimers()
                    setPhase(Phase.CLOSED)
                }
                status != BluetoothGatt.GATT_SUCCESS -> fail(Failure.CONNECT_FAILED)
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                fail(Failure.DISCOVERY_FAILED)
                return
            }
            // الميزان لازم يكون عنده خاصية طلب المصافحة وخاصية الوزن المخصصة؛
            // من غيرهم ده مش Hagrid، وبنقولها بدل ما نجرب بروتوكول غلط عليه.
            if (characteristic(gatt, SERVICE_USER_DATA, CHAR_REQUEST_AUTH) == null ||
                characteristic(gatt, SERVICE_BODY_COMPOSITION, CHAR_REALTIME_WEIGHT) == null
            ) {
                fail(Failure.NOT_A_HAGRID_SCALE)
                return
            }
            setPhase(Phase.HANDSHAKING)
            subscribe(gatt, SERVICE_USER_DATA, CHAR_REQUEST_AUTH)
            subscribe(gatt, SERVICE_USER_DATA, CHAR_AUTH_TOKEN)
            subscribe(gatt, SERVICE_USER_DATA, CHAR_SEND_WORK_KEY)
            writePlain(gatt, SERVICE_USER_DATA, CHAR_REQUEST_AUTH, EMPTY)
            handler.removeCallbacks(authTimeout)
            handler.postDelayed(authTimeout, AUTH_TIMEOUT_MS)
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            operationFinished()
        }

        override fun onCharacteristicWrite(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
            operationFinished()
        }

        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
            onNotification(characteristic.uuid, value)
        }

        @Deprecated("Android 13 بقت بتمرر القيمة في onCharacteristicChanged(gatt, characteristic, value)")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            val value = characteristic.value ?: return
            onNotification(characteristic.uuid, value)
        }
    }

    private fun onNotification(characteristicUuid: UUID, value: ByteArray) {
        if (!HagridFrames.isNotificationFrame(value)) {
            // بعض الموازين بتبعت الحزم القياسية 0x2A9D/0x2A9C من غير تأطير WSP.
            handleRawStandard(characteristicUuid, value)
            return
        }
        val accumulator = accumulators.getOrPut(characteristicUuid) { HagridFrames.Accumulator() }
        val payload = accumulator.feed(value) ?: return
        val plain = if (accumulator.lastCompletedEncrypted) {
            val key = workKey ?: return
            HagridAuth.decrypt(payload, key) ?: return
        } else {
            payload
        }
        handlePayload(characteristicUuid, plain)
    }

    private fun handleRawStandard(characteristicUuid: UUID, value: ByteArray) {
        when (characteristicUuid) {
            CHAR_WEIGHT_MEASUREMENT -> {
                val measurement = ScaleFrames.parseWeight(value) ?: return
                onReading(
                    HagridReading(
                        weightKg = measurement.weightKg,
                        bodyFatPercent = null,
                        heartRateBpm = null,
                        measuredAt = measurement.timestamp,
                        impedanceOhm = null,
                        fromHistory = false,
                    )
                )
            }
            CHAR_BODY_COMPOSITION_MEASUREMENT -> {
                val measurement = ScaleFrames.parseBodyComposition(value) ?: return
                val weightKg = measurement.weightKg ?: return
                if (weightKg <= 0.0) return
                onReading(
                    HagridReading(
                        weightKg = weightKg,
                        bodyFatPercent = measurement.bodyFatPercent,
                        heartRateBpm = null,
                        measuredAt = measurement.timestamp,
                        impedanceOhm = measurement.impedanceOhm,
                        fromHistory = false,
                    )
                )
            }
        }
    }

    private fun handlePayload(characteristicUuid: UUID, payload: ByteArray) {
        when (characteristicUuid) {
            CHAR_REQUEST_AUTH -> onChallenge(payload)
            CHAR_AUTH_TOKEN -> onAuthResponse(payload)
            CHAR_SEND_WORK_KEY -> onWorkKeyAck(payload)
            CHAR_SET_USER_INFO -> onUserInfoAck()
            CHAR_REALTIME_WEIGHT, CHAR_BIND_REQUEST,
            CHAR_BODY_COMPOSITION_MEASUREMENT, CHAR_WEIGHT_MEASUREMENT -> onRealtimePayload(payload)
            CHAR_HISTORY_WEIGHT -> onHistoryPayload(payload)
            CHAR_STATUS_POLL, CHAR_STATUS_RESULT -> onStatusPayload(payload)
            CHAR_GET_WEIGHT_UNIT -> {
                val unit = payload.firstOrNull()?.toInt()?.and(0xFF)
                // 1 = كجم، 2 = رطل: بنحوّل الرطل لكيلو بدل ما نسجّل رقم بوحدة غلط.
                weightIsPounds = unit == 2
            }
        }
    }

    // ---------------------------------------------------------- المصافحة

    private fun onChallenge(payload: ByteArray) {
        if (phase != Phase.HANDSHAKING) return
        // بعض النسخ بتضيف بايت حالة بعد الـ16، فبناخد أول 16 بس.
        if (payload.size < HagridAuth.KEY_BYTES) return
        val gatt = gatt ?: return
        val challenge = payload.copyOfRange(0, HagridAuth.KEY_BYTES)
        val response = randomBytes(HagridAuth.KEY_BYTES)
        randA = challenge
        randB = response
        writePlain(gatt, SERVICE_USER_DATA, CHAR_AUTH_TOKEN, HagridAuth.authTokenPayload(challenge, response, HagridSecrets.CAK))
    }

    private fun onAuthResponse(payload: ByteArray) {
        val challenge = randA
        val response = randB
        if (challenge == null || response == null) {
            fail(Failure.AUTH_FAILED)
            return
        }
        if (!HagridAuth.verifyScaleToken(payload, challenge, response, HagridSecrets.CAK)) {
            fail(Failure.AUTH_FAILED)
            return
        }
        val gatt = gatt ?: return
        val root = try {
            HagridAuth.rootKeyForAddress(HagridSecrets.C1, HagridSecrets.C2, address)
        } catch (error: IllegalArgumentException) {
            fail(Failure.AUTH_FAILED)
            return
        }
        val key = randomBytes(HagridAuth.KEY_BYTES)
        workKey = key
        val iv = randomBytes(HagridAuth.KEY_BYTES)
        writeEncrypted(gatt, SERVICE_USER_DATA, CHAR_SEND_WORK_KEY, key, root, iv)
    }

    private fun onWorkKeyAck(payload: ByteArray) {
        val status = payload.firstOrNull()?.toInt()?.and(0xFF)
        if (status != 0x00) {
            fail(Failure.WORK_KEY_REJECTED)
            return
        }
        handler.removeCallbacks(authTimeout)
        onAuthenticated()
    }

    private fun onAuthenticated() {
        val gatt = gatt ?: return
        setPhase(Phase.READY)
        // الاشتراك في الباقي بعد المصافحة: قبلها الميزان بيرفض أوامر القياس.
        subscribe(gatt, SERVICE_CURRENT_TIME, CHAR_CURRENT_TIME)
        subscribe(gatt, SERVICE_CURRENT_TIME, CHAR_PRODUCT_INFO)
        subscribe(gatt, SERVICE_CURRENT_TIME, CHAR_SCALE_VERSION)
        subscribe(gatt, SERVICE_CURRENT_TIME, CHAR_GET_WEIGHT_UNIT)
        subscribe(gatt, SERVICE_CURRENT_TIME, CHAR_STATUS_POLL)
        subscribe(gatt, SERVICE_CURRENT_TIME, CHAR_STATUS_RESULT)
        subscribe(gatt, SERVICE_BODY_COMPOSITION, CHAR_REALTIME_WEIGHT)
        subscribe(gatt, SERVICE_BODY_COMPOSITION, CHAR_HISTORY_WEIGHT)
        subscribe(gatt, SERVICE_BODY_COMPOSITION, CHAR_BODY_COMPOSITION_MEASUREMENT)
        subscribe(gatt, SERVICE_WEIGHT_SCALE, CHAR_WEIGHT_MEASUREMENT)

        writePlain(gatt, SERVICE_CURRENT_TIME, CHAR_CURRENT_TIME, HagridPayloads.currentTime())
        writePlain(gatt, SERVICE_CURRENT_TIME, CHAR_SET_WEIGHT_UNIT, HagridPayloads.weightUnitKilograms())

        val user = profile
        if (user == null) {
            // من غير ملف مستخدم الميزان بيرفض القياس الكامل؛ بنحاول برضه
            // عشان الوزن الخام يوصل، وبنقول في الواجهة إن الملف ناقص.
            requestMeasurement()
            return
        }
        val info = HagridPayloads.userInfo(
            huid = HagridPayloads.syntheticHuid(address),
            uid = HagridPayloads.localUid(address),
            male = user.male,
            ageYears = user.ageYears,
            heightCm = user.heightCm,
            weightKg = user.weightKg,
        )
        val key = workKey ?: run {
            requestMeasurement()
            return
        }
        val iv = randomBytes(HagridAuth.KEY_BYTES)
        writeEncrypted(gatt, SERVICE_USER_DATA, CHAR_SET_USER_INFO, info, key, iv)
        handler.removeCallbacks(userInfoTimeout)
        // الميزان الحقيقي بيرد 01 وبيكمّل قياس عادي، فمش بنستنى الرد أكتر من 3 ثواني.
        handler.postDelayed(userInfoTimeout, USER_INFO_ACK_MS)
    }

    private fun onUserInfoAck() {
        handler.removeCallbacks(userInfoTimeout)
        requestMeasurement()
    }

    // ----------------------------------------------------------- القياس الحي

    private fun requestMeasurement() {
        if (phase != Phase.READY && phase != Phase.MEASURING) return
        val gatt = gatt ?: return
        if (phase == Phase.MEASURING) return
        setPhase(Phase.MEASURING)
        pendingReading = null
        livePublished = false
        statusPolls = 0
        finalRequestSent = false
        // طلب القياس نفسه هو كتابة فاضية على خاصية الوزن المخصصة.
        writePlain(gatt, SERVICE_BODY_COMPOSITION, CHAR_REALTIME_WEIGHT, EMPTY)
        handler.removeCallbacks(pollTick)
        handler.postDelayed(pollTick, POLL_INTERVAL_MS)
        handler.removeCallbacks(measureDeadline)
        handler.postDelayed(measureDeadline, MEASURE_TIMEOUT_MS)
    }

    private fun onPollTick() {
        if (phase != Phase.MEASURING) return
        val gatt = gatt ?: return
        if (statusPolls >= MAX_STATUS_POLLS) {
            if (pendingReading != null) {
                publishPending()
            } else if (!finalRequestSent) {
                finalRequestSent = true
                writePlain(gatt, SERVICE_BODY_COMPOSITION, CHAR_REALTIME_WEIGHT, EMPTY)
                handler.postDelayed(pollTick, POLL_INTERVAL_MS)
            } else {
                fail(Failure.NO_MEASUREMENT)
            }
            return
        }
        statusPolls++
        writePlain(gatt, SERVICE_CURRENT_TIME, CHAR_STATUS_POLL, EMPTY)
        handler.postDelayed(pollTick, POLL_INTERVAL_MS)
    }

    private fun onRealtimePayload(payload: ByteArray) {
        val reading = HagridMeasurements.parseRealtime(payload, weightIsPounds) ?: return
        onReading(reading)
    }

    private fun onStatusPayload(payload: ByteArray) {
        val status = payload.firstOrNull()?.toInt()?.and(0xFF) ?: return
        if (status != 0x00) return
        // الميزان بيقول خلص. لو عنده قياس بدون مقاومة (قيس بحاجة على القدمين
        // مثلاً) بناخده زي ما هو بدل ما نرميه.
        if (pendingReading != null) {
            publishPending()
        } else if (!finalRequestSent && phase == Phase.MEASURING) {
            finalRequestSent = true
            gatt?.let { writePlain(it, SERVICE_BODY_COMPOSITION, CHAR_REALTIME_WEIGHT, EMPTY) }
        }
    }

    private fun onReading(reading: HagridReading) {
        if (reading.fromHistory) {
            deliver(reading)
            return
        }
        // حزمة زيادة بعد ما القياس اتسجّل: الميزان بيكرر وهو بيستقر على الرقم،
        // وتسجيلها تاني بيدوّر نفس القياس في السجل.
        if (livePublished) return
        pendingReading = reading
        // القياس الكامل هو اللي فيه دهون أو مقاومة؛ غير كده بنستنى كلمة الميزان.
        if (reading.bodyFatPercent != null || reading.impedanceOhm != null) publishPending()
    }

    private fun publishPending() {
        val reading = pendingReading ?: return
        pendingReading = null
        livePublished = true
        handler.removeCallbacks(pollTick)
        handler.removeCallbacks(measureDeadline)
        if (phase == Phase.MEASURING) setPhase(Phase.READY)
        deliver(reading)
        startHistoryIfWanted()
    }

    private fun onMeasureDeadline() {
        if (phase != Phase.MEASURING) return
        if (pendingReading != null) {
            publishPending()
        } else {
            fail(Failure.NO_MEASUREMENT)
        }
    }

    private fun deliver(reading: HagridReading) {
        sink.onReading(reading)
    }

    // ------------------------------------------------------- ذاكرة الميزان

    private fun startHistoryIfWanted() {
        if (historyWanted && phase == Phase.READY) startHistory()
    }

    private fun startHistory() {
        val gatt = gatt ?: return
        if (characteristic(gatt, SERVICE_BODY_COMPOSITION, CHAR_HISTORY_WEIGHT) == null) return
        historyWanted = false
        historyActive = true
        historyRecords = 0
        setPhase(Phase.HISTORY)
        writePlain(gatt, SERVICE_BODY_COMPOSITION, CHAR_HISTORY_WEIGHT, EMPTY)
        handler.removeCallbacks(historyTimeout)
        handler.postDelayed(historyTimeout, HISTORY_RECORD_TIMEOUT_MS)
    }

    private fun onHistoryPayload(payload: ByteArray) {
        if (!historyActive) return
        val reading = HagridMeasurements.parseHistory(payload, weightIsPounds)
        if (reading == null) {
            // حزمة مش مفهومة أو وزن صفر: دي نهاية الذاكرة.
            finishHistory()
            return
        }
        historyRecords++
        deliver(reading)
        if (reading.historyComplete || historyRecords >= MAX_HISTORY_RECORDS) {
            finishHistory()
            return
        }
        gatt?.let { writePlain(it, SERVICE_BODY_COMPOSITION, CHAR_HISTORY_WEIGHT, byteArrayOf(0)) }
        handler.removeCallbacks(historyTimeout)
        handler.postDelayed(historyTimeout, HISTORY_RECORD_TIMEOUT_MS)
    }

    private fun finishHistory() {
        handler.removeCallbacks(historyTimeout)
        if (!historyActive) return
        historyActive = false
        if (phase == Phase.HISTORY) setPhase(Phase.READY)
        sink.onHistoryFinished(historyRecords)
    }

    // ------------------------------------------------------------ GATT

    @SuppressLint("MissingPermission")
    private fun subscribe(gatt: BluetoothGatt, serviceUuid: UUID, characteristicUuid: UUID) {
        val characteristic = characteristic(gatt, serviceUuid, characteristicUuid) ?: return
        if (!hasPermission()) return
        gatt.setCharacteristicNotification(characteristic, true)
        val cccd = characteristic.getDescriptor(CLIENT_CHARACTERISTIC_CONFIG) ?: return
        enqueue {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeDescriptor(cccd, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
            } else {
                @Suppress("DEPRECATION")
                cccd.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                @Suppress("DEPRECATION")
                gatt.writeDescriptor(cccd)
            }
        }
    }

    private fun writePlain(gatt: BluetoothGatt, serviceUuid: UUID, characteristicUuid: UUID, payload: ByteArray) {
        val characteristic = characteristic(gatt, serviceUuid, characteristicUuid) ?: return
        for (frame in HagridFrames.buildWriteFrames(payload, encrypted = false)) {
            enqueue { write(gatt, characteristic, frame) }
        }
    }

    private fun writeEncrypted(
        gatt: BluetoothGatt,
        serviceUuid: UUID,
        characteristicUuid: UUID,
        payload: ByteArray,
        key: ByteArray,
        iv: ByteArray,
    ) {
        val characteristic = characteristic(gatt, serviceUuid, characteristicUuid) ?: return
        val blob = iv + HagridAuth.aesCtr(payload, key, iv)
        for (frame in HagridFrames.buildWriteFrames(blob, encrypted = true)) {
            enqueue { write(gatt, characteristic, frame) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun write(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, frame: ByteArray) {
        if (!hasPermission()) {
            // من غير ما نفك القفل، العملية الجاية ما هتشتغلش أبداً.
            operationFinished()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(characteristic, frame, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
        } else {
            @Suppress("DEPRECATION")
            characteristic.value = frame
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(characteristic)
        }
    }

    private fun characteristic(gatt: BluetoothGatt, serviceUuid: UUID, characteristicUuid: UUID): BluetoothGattCharacteristic? =
        gatt.getService(serviceUuid)?.getCharacteristic(characteristicUuid)

    private fun enqueue(operation: () -> Unit) {
        pendingOps.addLast(operation)
        runNext()
    }

    private fun operationFinished() {
        opInFlight = false
        runNext()
    }

    private fun runNext() {
        if (opInFlight) return
        val next = pendingOps.removeFirstOrNull() ?: return
        opInFlight = true
        next()
    }

    private fun setPhase(next: Phase) {
        if (phase == next) return
        phase = next
        sink.onPhase(next)
    }

    private fun fail(failure: Failure) {
        cancelTimers()
        sink.onFailure(failure)
    }

    private fun cancelTimers() {
        handler.removeCallbacks(authTimeout)
        handler.removeCallbacks(userInfoTimeout)
        handler.removeCallbacks(pollTick)
        handler.removeCallbacks(measureDeadline)
        handler.removeCallbacks(historyTimeout)
    }

    private fun randomBytes(count: Int): ByteArray = ByteArray(count).also { random.nextBytes(it) }

    private fun hasPermission(): Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        granted(android.Manifest.permission.BLUETOOTH_SCAN) && granted(android.Manifest.permission.BLUETOOTH_CONNECT)
    } else {
        granted(android.Manifest.permission.ACCESS_FINE_LOCATION)
    }

    private fun granted(permission: String): Boolean =
        context.checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

    companion object {
        private const val AUTH_TIMEOUT_MS = 15_000L
        private const val USER_INFO_ACK_MS = 3_000L
        private const val POLL_INTERVAL_MS = 3_000L
        private const val MEASURE_TIMEOUT_MS = 120_000L
        private const val MAX_STATUS_POLLS = 30
        private const val HISTORY_RECORD_TIMEOUT_MS = 10_000L
        private const val MAX_HISTORY_RECORDS = 64

        private val EMPTY = ByteArray(0)

        val SERVICE_USER_DATA: UUID = uuid(0x181C)
        val SERVICE_CURRENT_TIME: UUID = uuid(0x1805)
        val SERVICE_BODY_COMPOSITION: UUID = uuid(0x181B)
        val SERVICE_WEIGHT_SCALE: UUID = uuid(0x181D)

        val CHAR_WEIGHT_MEASUREMENT: UUID = uuid(0x2A9D)
        val CHAR_BODY_COMPOSITION_MEASUREMENT: UUID = uuid(0x2A9C)
        val CHAR_CURRENT_TIME: UUID = uuid(0x2A2B)
        val CHAR_SET_WEIGHT_UNIT: UUID = UUID.fromString("11872f15-a91d-49da-ac89-5107284f3425")

        val CHAR_REQUEST_AUTH: UUID = UUID.fromString("02b2a08e-f8b0-4047-b1fd-f4e0efeee679")
        val CHAR_AUTH_TOKEN: UUID = UUID.fromString("32330a04-15d9-421a-91c5-2a2d5c7525c9")
        val CHAR_SEND_WORK_KEY: UUID = UUID.fromString("a3d330f8-b84f-4f48-a78c-f8d1e33b597a")
        val CHAR_BIND_REQUEST: UUID = UUID.fromString("42596cbe-d291-4da3-8ca6-d1ae5d1c9174")
        val CHAR_SET_USER_INFO: UUID = UUID.fromString("8cc61d7d-66c0-4802-89c3-38c5a163592e")
        val CHAR_PRODUCT_INFO: UUID = UUID.fromString("75143e79-f878-4a00-a628-edc40509de7e")
        val CHAR_SCALE_VERSION: UUID = UUID.fromString("1f5d3d5c-496d-4290-af03-c7a8d5419741")
        val CHAR_GET_WEIGHT_UNIT: UUID = UUID.fromString("7e6dbc73-42e7-45b9-a6ec-6aa2d7834695")
        val CHAR_STATUS_POLL: UUID = UUID.fromString("bfc36f6e-4150-4a4b-9052-3d359e52962e")
        val CHAR_STATUS_RESULT: UUID = UUID.fromString("ba216311-1787-472b-bef6-3eb29e62293e")
        val CHAR_REALTIME_WEIGHT: UUID = UUID.fromString("46797c17-d639-488d-9476-4789e8472878")
        val CHAR_HISTORY_WEIGHT: UUID = UUID.fromString("0212f42a-5f19-4bc1-ba52-d7ec7ccb71a4")

        val CLIENT_CHARACTERISTIC_CONFIG: UUID = uuid(0x2902)

        private fun uuid(short: Int): UUID =
            UUID.fromString(String.format("0000%04x-0000-1000-8000-00805f9b34fb", short))
    }
}

/** سنين المستخدم من سنة الميلاد، للسنة اللي الميزان بيحسب بيها. */
fun hagridAgeYears(birthYear: Int, today: java.time.LocalDate = java.time.LocalDate.now()): Int =
    (today.year - birthYear).coerceIn(1, 120)

/** الطول بالسنتيمتر كعدد صحيح للميزان. */
fun hagridHeightCm(heightCm: Double): Int = heightCm.roundToInt().coerceIn(80, 250)
