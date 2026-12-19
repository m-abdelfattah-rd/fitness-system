package com.mohammad.sport.data.ble

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import com.mohammad.sport.data.AppDb
import java.time.Instant
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * خدمة أمامية بتملك الاتصالين: الميزان والساعة.
 *
 * السبب: أندرويد بيقفل البلوتوث في الخلفية، وHuawei بتقتل الشغل الساكت أسرع من غيرها.
 * الخدمة بشعار ظاهر في الإشعارات هي الطريقة الوحيدة اللي الاتصال يفضل شغال معاها.
 * الخدمة مبتحفظش قياسات ولا بتكتب في قاعدة البيانات: بتسلّم للسink وخلاص.
 */
class BleSessionService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var scaleRepository: BleScaleRepository? = null
    private val weightIntake by lazy { ScaleWeightIntake(RoomWeightStore(AppDb.get(applicationContext))) }
    private var hrRepository: HrBleRepository? = null

    override fun onCreate() {
        super.onCreate()
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundCompat(buildNotification())
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (scaleRepository == null && hrRepository == null) connectChosenDevices()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        scaleRepository?.close()
        hrRepository?.close()
        scaleRepository = null
        hrRepository = null
        scope.cancel()
        _state.value = BleSessionState()
        super.onDestroy()
    }

    private fun connectChosenDevices() {
        val store = BleDeviceStore.get(this)
        scope.launch {
            store.chosen.collect { chosen ->
                chosen.scaleAddress?.let { address ->
                    val repository = scaleRepository ?: BleScaleRepository(this@BleSessionService).also { scaleRepository = it }
                    repository.connect(address, scaleSink)
                }
                chosen.watchAddress?.let { address ->
                    val repository = hrRepository ?: HrBleRepository(this@BleSessionService).also { hrRepository = it }
                    repository.connect(address, hrSink)
                }
            }
        }
    }

    private val scaleSink = object : BleScaleRepository.Sink {
        override fun onWeight(measurement: WeightMeasurement) {
            _state.value = _state.value.copy(lastWeightKg = measurement.weightKg)
            // التخزين في سجل الوزن الموجود، والقرار (تسجيل/تكرار/قديم) في ScaleWeightIntake.
            scope.launch { weightIntake.accept(measurement, Instant.now()) }
            updateNotification()
        }

        override fun onBodyComposition(measurement: BodyCompositionMeasurement) {
            _state.value = _state.value.copy(lastBodyFatPercent = measurement.bodyFatPercent)
            updateNotification()
        }

        override fun onScaleState(state: BleScaleRepository.ScaleState) {
            _state.value = _state.value.copy(
                scaleConnected = state is BleScaleRepository.ScaleState.Connected,
                scaleProblem = (state as? BleScaleRepository.ScaleState.Failed)?.reason,
            )
            updateNotification()
        }
    }

    private val hrSink = object : HrBleRepository.Sink {
        override fun onHeartRate(sample: HeartRateSample) {
            _state.value = _state.value.copy(lastHeartRateBpm = sample.bpm)
            updateNotification()
        }

        override fun onHeartRateState(state: HrBleRepository.HeartRateState) {
            _state.value = _state.value.copy(
                watchConnected = state is HrBleRepository.HeartRateState.Connected,
                watchProblem = (state as? HrBleRepository.HeartRateState.Failed)?.reason,
            )
            updateNotification()
        }
    }

    private fun createChannel() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        val channel = NotificationChannel(
            CHANNEL_ID,
            "الاتصال بالميزان والساعة",
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = "بيبان طول ما التطبيق متصل بالميزان أو الساعة"
            setShowBadge(false)
        }
        manager.createNotificationChannel(channel)
    }

    private fun buildNotification(): Notification {
        val open = PendingIntent.getActivity(
            this,
            0,
            packageManager.getLaunchIntentForPackage(packageName),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val stop = PendingIntent.getService(
            this,
            1,
            Intent(this, BleSessionService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        return Notification.Builder(this, CHANNEL_ID)
            .setContentTitle("منظومتي")
            .setContentText(_state.value.describeInArabic())
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentIntent(open)
            .addAction(Notification.Action.Builder(null, "اقفل الاتصال", stop).build())
            .setOngoing(true)
            .build()
    }

    private fun updateNotification() {
        val manager = getSystemService(NotificationManager::class.java) ?: return
        manager.notify(NOTIFICATION_ID, buildNotification())
    }

    private fun startForegroundCompat(notification: Notification) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_CONNECTED_DEVICE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    companion object {
        const val CHANNEL_ID = "ble_session"
        const val NOTIFICATION_ID = 4301
        const val ACTION_START = "com.mohammad.sport.ble.action.START"
        const val ACTION_STOP = "com.mohammad.sport.ble.action.STOP"

        private val _state = MutableStateFlow(BleSessionState())
        val state: StateFlow<BleSessionState> = _state.asStateFlow()

        /** بينزّل الإشعار ويشغّل الخدمة؛ النداء من الواجهة بعد ما الصلاحيات تتاخد. */
        fun start(context: Context) {
            val intent = Intent(context, BleSessionService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stop(context: Context) {
            context.startService(Intent(context, BleSessionService::class.java).setAction(ACTION_STOP))
        }
    }
}

/** حالة الاتصال اللي الواجهة بتقراها. مفيش قياسات بتتخزن هنا، بس آخر قيمة للعرض. */
data class BleSessionState(
    val scaleConnected: Boolean = false,
    val watchConnected: Boolean = false,
    val lastWeightKg: Double? = null,
    val lastBodyFatPercent: Double? = null,
    val lastHeartRateBpm: Int? = null,
    val scaleProblem: BleScaleRepository.Failure? = null,
    val watchProblem: HrBleRepository.Failure? = null,
) {
    fun describeInArabic(): String = when {
        scaleConnected && watchConnected -> "متصل بالميزان والساعة"
        scaleConnected -> "متصل بالميزان، مستني الساعة"
        watchConnected -> "متصل بالساعة، مستني الميزان"
        else -> "بيدور على الأجهزة"
    }
}
