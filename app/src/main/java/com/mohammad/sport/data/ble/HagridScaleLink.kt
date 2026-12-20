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
 * ده مسار منفصل عن [BleScaleRepository] القياسي. الميزان بيعلن خدمات GATT
 * قياسية (0x181D و0x181B و0x181C و0x1805)، لكن القياس مش في 0x2A9D: هو في
 * خصائص مخصصة، ومقفول بمصافحة إثبات ومفتاح جلسة. الاختيار بين المسارين بالاسم
 * اللي الميزان بيعلنه ([HagridModels]).
 *
 * الترتيب: اشترك في خصائص المصافحة، اطلب تحدي، رد بالإثبات، تحقق من إثبات
 * الميزان، ابعت مفتاح الشغل مقفول بمفتاح الجلسة، اكتب الساعة ووحدة الوزن وسجل
 * المستخدم، اطلب قياس حي، واسأل عن الحالة كل 3 ثواني لحد ما القياس الكامل
 * يوصل. ذاكرة الميزان بتتقرا عند الطلب.
 *
 * كل عملية GATT لوحدها: الـstack بيرمي العمليات اللي بتتبعت مع بعض. الفشل
 * بيقفل الاتصال فعلاً وبيوصل للواجهة بسبب محدد، مش بيسيب الاتصال مفتوح.
 * مفيش كتابة في قاعدة البيانات هنا: القياسات بتتسلّم لـ[Sink].
 */
class HagridScaleLink(
    private val context: Context,
    private val address: String,
    private val user: ScaleUser?,
    private val sink: Sink,
) {

    interface Sink {
        fun onReading(reading: ScaleReading)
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

        /** الاتصال اتقطع في نص المصافحة أو القياس أو قراءة الذاكرة. */
        CONNECTION_LOST,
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
    private var pounds = false

    /** بنقفل الاتصال بنفسنا: عشان ما نبلّغش عن قطع كأنه مفاجأة. */
    private var closing = false

    private val assemblers = HashMap<UUID, HagridAssembler>()
    private val queue = ArrayDeque<() -> Unit>()
    private var inFlight = false

    private var pending: ScaleReading? = null
    private var livePublished = false
    private var polls = 0
    private var finalRequest = false
    private var readingHistory = false
    private var historyCount = 0
    private var historyWanted = false

    private val handshakeTimeout = Runnable {
        if (phase == Phase.HANDSHAKING) fail(Failure.AUTH_FAILED)
    }
    private val userRecordTimeout = Runnable { requestMeasurement() }
    private val pollTick = Runnable { poll() }
    private val measurementDeadline = Runnable {
        if (phase == Phase.MEASURING) {
            if (pending != null) publishPending() else fail(Failure.NO_MEASUREMENT)
        }
    }
    private val historyTimeout = Runnable { finishHistory() }

    @SuppressLint("MissingPermission")
    fun connect() {
        if (gatt != null) close()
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
        closing = false
        setPhase(Phase.CONNECTING)
        gatt = device.connectGatt(context, false, callback, android.bluetooth.BluetoothDevice.TRANSPORT_LE)
    }

    /**
     * قراءة ذاكرة الميزان. لو الميزان لسه بيدوّر على وزن، بنلغي استنى الوزن
     * ونسحب الذاكرة على طول: القارئ مش لازم يقف على الميزان عشان يشوف تاريخه.
     */
    fun requestHistory() {
        when (phase) {
            Phase.READY -> startHistory()
            Phase.MEASURING -> {
                handler.removeCallbacks(pollTick)
                handler.removeCallbacks(measurementDeadline)
                pending = null
                setPhase(Phase.READY)
                startHistory()
            }
            else -> historyWanted = true
        }
    }

    fun close() {
        closing = true
        cancelTimers()
        val open = gatt
        gatt = null
        if (open != null && hasPermission()) {
            runCatching {
                open.disconnect()
                open.close()
            }
        }
        queue.clear()
        inFlight = false
        assemblers.clear()
        workKey = null
        readingHistory = false
        pending = null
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
                newState == BluetoothProfile.STATE_DISCONNECTED -> onLost(gatt)
                status != BluetoothGatt.GATT_SUCCESS -> fail(Failure.CONNECT_FAILED)
            }
        }

        override fun onServicesDiscovered(gatt: BluetoothGatt, status: Int) {
            if (status != BluetoothGatt.GATT_SUCCESS) {
                fail(Failure.DISCOVERY_FAILED)
                return
            }
            // لازم خاصية طلب المصافحة وخاصية الوزن المخصصة. من غيرهم ده مش
            // Hagrid، وبنقولها بدل ما نجرب بروتوكول غلط على جهاز تاني.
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
            write(gatt, SERVICE_USER_DATA, CHAR_REQUEST_AUTH, EMPTY)
            handler.removeCallbacks(handshakeTimeout)
            handler.postDelayed(handshakeTimeout, HANDSHAKE_TIMEOUT_MS)
        }

        override fun onDescriptorWrite(gatt: BluetoothGatt, descriptor: BluetoothGattDescriptor, status: Int) {
            finished()
        }

        override fun onCharacteristicWrite(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, status: Int) {
            finished()
        }

        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic, value: ByteArray) {
            onNotify(characteristic.uuid, value)
        }

        @Deprecated("Android 13 بقت بتمرر القيمة في onCharacteristicChanged(gatt, characteristic, value)")
        override fun onCharacteristicChanged(gatt: BluetoothGatt, characteristic: BluetoothGattCharacteristic) {
            val value = characteristic.value ?: return
            onNotify(characteristic.uuid, value)
        }
    }

    /** الاتصال اتقطع من برّه: نقفل، ونبلّغ لو كنا في نص شغل. */
    private fun onLost(gatt: BluetoothGatt) {
        val wasWorking = phase == Phase.HANDSHAKING || phase == Phase.MEASURING || phase == Phase.HISTORY
        val unexpected = wasWorking && !closing
        closing = true
        cancelTimers()
        runCatching { gatt.close() }
        if (this.gatt === gatt) this.gatt = null
        queue.clear()
        inFlight = false
        assemblers.clear()
        workKey = null
        readingHistory = false
        pending = null
        setPhase(Phase.CLOSED)
        if (unexpected) sink.onFailure(Failure.CONNECTION_LOST)
    }

    private fun onNotify(characteristicUuid: UUID, value: ByteArray) {
        if (!HagridPacket.looksLikePiece(value)) {
            // بعض الموازين بتبعت الحزم القياسية 0x2A9D/0x2A9C من غير تأطير.
            standardFrame(characteristicUuid, value)
            return
        }
        val assembler = assemblers.getOrPut(characteristicUuid) { HagridAssembler() }
        val body = assembler.push(value) ?: return
        val plain = if (assembler.lastWasSealed) {
            val key = workKey ?: return
            HagridCrypto.open(body, key) ?: return
        } else {
            body
        }
        handle(characteristicUuid, plain)
    }

    private fun standardFrame(characteristicUuid: UUID, value: ByteArray) {
        when (characteristicUuid) {
            CHAR_WEIGHT_MEASUREMENT -> {
                val measured = ScaleFrames.parseWeight(value) ?: return
                onReading(
                    ScaleReading(
                        weightKg = measured.weightKg,
                        bodyFatPercent = null,
                        heartRateBpm = null,
                        measuredAt = measured.timestamp,
                        impedanceOhm = null,
                        fromHistory = false,
                    )
                )
            }
            CHAR_BODY_COMPOSITION_MEASUREMENT -> {
                val measured = ScaleFrames.parseBodyComposition(value) ?: return
                val weightKg = measured.weightKg ?: return
                if (weightKg <= 0.0) return
                onReading(
                    ScaleReading(
                        weightKg = weightKg,
                        bodyFatPercent = measured.bodyFatPercent,
                        heartRateBpm = null,
                        measuredAt = measured.timestamp,
                        impedanceOhm = measured.impedanceOhm,
                        fromHistory = false,
                    )
                )
            }
        }
    }

    private fun handle(characteristicUuid: UUID, body: ByteArray) {
        when (characteristicUuid) {
            CHAR_REQUEST_AUTH -> onChallenge(body)
            CHAR_AUTH_TOKEN -> onChallengeAnswer(body)
            CHAR_SEND_WORK_KEY -> onWorkKeyAnswer(body)
            CHAR_SET_USER_INFO -> onUserRecordAnswer()
            CHAR_REALTIME_WEIGHT, CHAR_BIND_REQUEST,
            CHAR_BODY_COMPOSITION_MEASUREMENT, CHAR_WEIGHT_MEASUREMENT -> {
                ScaleReadingCodec.live(body, pounds)?.let { onReading(it) }
            }
            CHAR_HISTORY_WEIGHT -> onStoredRecord(body)
            CHAR_STATUS_POLL, CHAR_STATUS_RESULT -> onStatus(body)
            CHAR_GET_WEIGHT_UNIT -> {
                // 1 = كجم، 2 = رطل: بنحوّل بدل ما نسجل رقم بوحدة غلط.
                pounds = body.firstOrNull()?.toInt()?.and(0xFF) == 2
            }
        }
    }

    // ---------------------------------------------------------- المصافحة

    private fun onChallenge(body: ByteArray) {
        if (phase != Phase.HANDSHAKING) return
        if (body.size < HagridCrypto.BLOCK_BYTES) return
        val gatt = gatt ?: return
        val challenge = body.copyOfRange(0, HagridCrypto.BLOCK_BYTES)
        val mine = randomBytes(HagridCrypto.BLOCK_BYTES)
        randA = challenge
        randB = mine
        write(gatt, SERVICE_USER_DATA, CHAR_AUTH_TOKEN, HagridCrypto.challengeAnswer(challenge, mine, HagridKeys.CAK))
    }

    private fun onChallengeAnswer(body: ByteArray) {
        val challenge = randA
        val mine = randB
        if (challenge == null || mine == null || !HagridCrypto.matchesProof(body, challenge, mine, HagridKeys.CAK)) {
            fail(Failure.AUTH_FAILED)
            return
        }
        val gatt = gatt ?: return
        val session = try {
            HagridCrypto.sessionKeyFor(HagridKeys.C1, HagridKeys.C2, address)
        } catch (error: IllegalArgumentException) {
            fail(Failure.AUTH_FAILED)
            return
        }
        val key = randomBytes(HagridCrypto.BLOCK_BYTES)
        workKey = key
        writeSealed(gatt, SERVICE_USER_DATA, CHAR_SEND_WORK_KEY, key, session, randomBytes(HagridCrypto.BLOCK_BYTES))
    }

    private fun onWorkKeyAnswer(body: ByteArray) {
        if (body.firstOrNull()?.toInt()?.and(0xFF) != 0x00) {
            fail(Failure.WORK_KEY_REJECTED)
            return
        }
        handler.removeCallbacks(handshakeTimeout)
        onAuthenticated()
    }

    private fun onAuthenticated() {
        val gatt = gatt ?: return
        setPhase(Phase.READY)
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

        write(gatt, SERVICE_CURRENT_TIME, CHAR_CURRENT_TIME, ScaleEnrolment.clock())
        write(gatt, SERVICE_CURRENT_TIME, CHAR_SET_WEIGHT_UNIT, ScaleEnrolment.kilograms())

        val user = user
        val key = workKey
        if (user == null || key == null) {
            // من غير سجل مستخدم الميزان بيرفض الحساب الكامل؛ بنحاول برضه عشان
            // الوزن الخام يوصل، والواجهة بتقول إن البروفايل ناقص.
            requestMeasurement()
            return
        }
        val record = ScaleEnrolment.userRecord(
            huid = ScaleEnrolment.localHuid(address),
            uid = ScaleEnrolment.localUid(address),
            user = user,
        )
        writeSealed(gatt, SERVICE_USER_DATA, CHAR_SET_USER_INFO, record, key, randomBytes(HagridCrypto.BLOCK_BYTES))
        handler.removeCallbacks(userRecordTimeout)
        // الميزان الحقيقي بيرد 01 وبيكمّل قياس عادي، فمش بنستنى الرد أكتر من 3 ثواني.
        handler.postDelayed(userRecordTimeout, USER_RECORD_ACK_MS)
    }

    private fun onUserRecordAnswer() {
        handler.removeCallbacks(userRecordTimeout)
        requestMeasurement()
    }

    // ----------------------------------------------------------- القياس الحي

    private fun requestMeasurement() {
        if (phase != Phase.READY) return
        val gatt = gatt ?: return
        setPhase(Phase.MEASURING)
        pending = null
        livePublished = false
        polls = 0
        finalRequest = false
        // طلب القياس هو كتابة فاضية على خاصية الوزن المخصصة.
        write(gatt, SERVICE_BODY_COMPOSITION, CHAR_REALTIME_WEIGHT, EMPTY)
        handler.removeCallbacks(pollTick)
        handler.postDelayed(pollTick, POLL_EVERY_MS)
        handler.removeCallbacks(measurementDeadline)
        handler.postDelayed(measurementDeadline, MEASUREMENT_DEADLINE_MS)
    }

    private fun poll() {
        if (phase != Phase.MEASURING) return
        val gatt = gatt ?: return
        if (polls >= MAX_POLLS) {
            if (pending != null) {
                publishPending()
            } else if (!finalRequest) {
                finalRequest = true
                write(gatt, SERVICE_BODY_COMPOSITION, CHAR_REALTIME_WEIGHT, EMPTY)
                handler.postDelayed(pollTick, POLL_EVERY_MS)
            } else {
                fail(Failure.NO_MEASUREMENT)
            }
            return
        }
        polls++
        write(gatt, SERVICE_CURRENT_TIME, CHAR_STATUS_POLL, EMPTY)
        handler.postDelayed(pollTick, POLL_EVERY_MS)
    }

    private fun onStatus(body: ByteArray) {
        if (body.firstOrNull()?.toInt()?.and(0xFF) != 0x00) return
        // الميزان بيقول خلص: لو عنده وزن بدون مقاومة (قيس بحاجة على القدمين
        // مثلاً) بناخده زي ما هو بدل ما نرميه.
        if (pending != null) {
            publishPending()
        } else if (!finalRequest && phase == Phase.MEASURING) {
            finalRequest = true
            gatt?.let { write(it, SERVICE_BODY_COMPOSITION, CHAR_REALTIME_WEIGHT, EMPTY) }
        }
    }

    private fun onReading(reading: ScaleReading) {
        if (reading.fromHistory) {
            sink.onReading(reading)
            return
        }
        // حزمة زيادة بعد ما القياس اتسجّل: الميزان بيكرر وهو بيستقر على الرقم.
        if (livePublished) return
        pending = reading
        // القياس الكامل هو اللي فيه دهون أو مقاومة؛ غير كده بنستنى كلمة الميزان.
        if (reading.bodyFatPercent != null || reading.impedanceOhm != null) publishPending()
    }

    private fun publishPending() {
        val reading = pending ?: return
        pending = null
        livePublished = true
        handler.removeCallbacks(pollTick)
        handler.removeCallbacks(measurementDeadline)
        if (phase == Phase.MEASURING) setPhase(Phase.READY)
        sink.onReading(reading)
        if (historyWanted && phase == Phase.READY) startHistory()
    }

    // ------------------------------------------------------- ذاكرة الميزان

    private fun startHistory() {
        val gatt = gatt ?: return
        if (characteristic(gatt, SERVICE_BODY_COMPOSITION, CHAR_HISTORY_WEIGHT) == null) return
        historyWanted = false
        readingHistory = true
        historyCount = 0
        setPhase(Phase.HISTORY)
        write(gatt, SERVICE_BODY_COMPOSITION, CHAR_HISTORY_WEIGHT, EMPTY)
        handler.removeCallbacks(historyTimeout)
        handler.postDelayed(historyTimeout, HISTORY_RECORD_MS)
    }

    private fun onStoredRecord(body: ByteArray) {
        if (!readingHistory) return
        val reading = ScaleReadingCodec.stored(body, pounds)
        if (reading == null) {
            // حزمة مش مفهومة أو وزن صفر: دي نهاية الذاكرة.
            finishHistory()
            return
        }
        historyCount++
        sink.onReading(reading)
        if (reading.historyComplete || historyCount >= MAX_HISTORY_RECORDS) {
            finishHistory()
            return
        }
        gatt?.let { write(it, SERVICE_BODY_COMPOSITION, CHAR_HISTORY_WEIGHT, byteArrayOf(0)) }
        handler.removeCallbacks(historyTimeout)
        handler.postDelayed(historyTimeout, HISTORY_RECORD_MS)
    }

    private fun finishHistory() {
        handler.removeCallbacks(historyTimeout)
        if (!readingHistory) return
        readingHistory = false
        if (phase == Phase.HISTORY) setPhase(Phase.READY)
        sink.onHistoryFinished(historyCount)
    }

    // ------------------------------------------------------------ GATT

    @SuppressLint("MissingPermission")
    private fun subscribe(gatt: BluetoothGatt, serviceUuid: UUID, characteristicUuid: UUID) {
        val target = characteristic(gatt, serviceUuid, characteristicUuid) ?: return
        if (!hasPermission()) return
        gatt.setCharacteristicNotification(target, true)
        val descriptor = target.getDescriptor(CLIENT_CHARACTERISTIC_CONFIG) ?: return
        enqueue {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                gatt.writeDescriptor(descriptor, BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE)
            } else {
                @Suppress("DEPRECATION")
                descriptor.value = BluetoothGattDescriptor.ENABLE_NOTIFICATION_VALUE
                @Suppress("DEPRECATION")
                gatt.writeDescriptor(descriptor)
            }
        }
    }

    private fun write(gatt: BluetoothGatt, serviceUuid: UUID, characteristicUuid: UUID, body: ByteArray) {
        val target = characteristic(gatt, serviceUuid, characteristicUuid) ?: return
        for (piece in HagridPacket.encode(body, sealed = false)) {
            enqueue { send(gatt, target, piece) }
        }
    }

    private fun writeSealed(
        gatt: BluetoothGatt,
        serviceUuid: UUID,
        characteristicUuid: UUID,
        body: ByteArray,
        key: ByteArray,
        iv: ByteArray,
    ) {
        val target = characteristic(gatt, serviceUuid, characteristicUuid) ?: return
        for (piece in HagridPacket.encode(HagridCrypto.seal(body, key, iv), sealed = true)) {
            enqueue { send(gatt, target, piece) }
        }
    }

    @SuppressLint("MissingPermission")
    private fun send(gatt: BluetoothGatt, target: BluetoothGattCharacteristic, piece: ByteArray) {
        if (!hasPermission()) {
            // من غير فك القفل، العملية الجاية ما هتشتغلش أبداً.
            finished()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            gatt.writeCharacteristic(target, piece, BluetoothGattCharacteristic.WRITE_TYPE_DEFAULT)
        } else {
            @Suppress("DEPRECATION")
            target.value = piece
            @Suppress("DEPRECATION")
            gatt.writeCharacteristic(target)
        }
    }

    private fun characteristic(gatt: BluetoothGatt, serviceUuid: UUID, characteristicUuid: UUID): BluetoothGattCharacteristic? =
        gatt.getService(serviceUuid)?.getCharacteristic(characteristicUuid)

    private fun enqueue(operation: () -> Unit) {
        queue.addLast(operation)
        runNext()
    }

    private fun finished() {
        inFlight = false
        runNext()
    }

    private fun runNext() {
        if (inFlight) return
        val next = queue.removeFirstOrNull() ?: return
        inFlight = true
        next()
    }

    private fun setPhase(next: Phase) {
        if (phase == next) return
        phase = next
        sink.onPhase(next)
    }

    /** الفشل بيقفل الاتصال فعلاً: اتصال مفتوح بعد فشل بيخلّي الميزان مشغول ومش بيعلن تاني. */
    private fun fail(failure: Failure) {
        closing = true
        cancelTimers()
        val open = gatt
        gatt = null
        if (open != null && hasPermission()) {
            runCatching {
                open.disconnect()
                open.close()
            }
        }
        queue.clear()
        inFlight = false
        assemblers.clear()
        workKey = null
        readingHistory = false
        pending = null
        setPhase(Phase.CLOSED)
        sink.onFailure(failure)
    }

    private fun cancelTimers() {
        handler.removeCallbacks(handshakeTimeout)
        handler.removeCallbacks(userRecordTimeout)
        handler.removeCallbacks(pollTick)
        handler.removeCallbacks(measurementDeadline)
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
        private const val HANDSHAKE_TIMEOUT_MS = 15_000L
        private const val USER_RECORD_ACK_MS = 3_000L
        private const val POLL_EVERY_MS = 3_000L
        private const val MEASUREMENT_DEADLINE_MS = 120_000L
        private const val MAX_POLLS = 30
        private const val HISTORY_RECORD_MS = 10_000L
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

/** سنين المستخدم من سنة الميلاد. */
fun scaleUserAge(birthYear: Int, today: java.time.LocalDate = java.time.LocalDate.now()): Int =
    (today.year - birthYear).coerceIn(1, 120)

/** الطول بالسنتيمتر كعدد صحيح للميزان. */
fun scaleUserHeightCm(heightCm: Double): Int = heightCm.roundToInt().coerceIn(80, 250)
