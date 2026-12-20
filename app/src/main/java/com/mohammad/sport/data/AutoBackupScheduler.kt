package com.mohammad.sport.data

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import com.mohammad.sport.data.repo.AppRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/**
 * النسخة الاحتياطية الأسبوعية بدون أي مكتبة زيادة: JobScheduler من النظام نفسه.
 *
 * `setPersisted(true)` بيخلي الجدولة تعيش بعد إعادة تشغيل الموبايل،
 * و[AutoBackupBootReceiver] بيعيد الجدولة لو النظام مسحها.
 * الميجريشن لـWorkManager مذكور في وصف الـPR كقرار مسجل، مش عمل ناقص.
 */
object AutoBackupScheduler {

    const val jobId = 4711
    const val channelId = "auto-backup"
    private const val weekMillis = 7L * 24L * 60L * 60L * 1000L

    /** بينشئ الجدولة مرة واحدة؛ النداء التاني مش بيعمل حاجة. */
    fun schedule(context: Context): Boolean {
        val scheduler = context.getSystemService(JobScheduler::class.java) ?: return false
        if (scheduler.getPendingJob(jobId) != null) return true
        val component = ComponentName(context, AutoBackupJobService::class.java)
        val job = JobInfo.Builder(jobId, component)
            .setPeriodic(weekMillis)
            .setPersisted(true)
            .setRequiresBatteryNotLow(true)
            .build()
        return scheduler.schedule(job) == JobScheduler.RESULT_SUCCESS
    }

    fun cancel(context: Context) {
        context.getSystemService(JobScheduler::class.java)?.cancel(jobId)
    }

    /** بيبعت إشعار بعد النسخة، وبيسأل عن الإذن بس من أندرويد 13 وطالع. */
    fun notifyDone(context: Context, file: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = context.checkSelfPermission(
                android.Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                channelId,
                "النسخة الاحتياطية الأسبوعية",
                NotificationManager.IMPORTANCE_LOW
            )
        )
        val notification = Notification.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.stat_sys_download_done)
            .setContentTitle("اتعملت نسخة احتياطية")
            .setContentText(file)
            .setAutoCancel(true)
            .build()
        manager.notify(jobId, notification)
    }
}

/** المهمة نفسها: بتصدّر JSON وتكتبه في مجلد التطبيق. */
class AutoBackupJobService : JobService() {

    override fun onStartJob(params: JobParameters?): Boolean {
        val context = applicationContext
        CoroutineScope(Dispatchers.IO).launch {
            var retry = false
            try {
                val json = AppRepository(context).exportJson()
                val file = AutoBackup.write(context, json)
                AutoBackupScheduler.notifyDone(context, file.name)
            } catch (t: Throwable) {
                // النسخة فشلت: نرجّع إن فيه شغل تاني بدل ما نبلع الخطأ بصمت.
                retry = true
            } finally {
                params?.let { jobFinished(it, retry) }
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters?): Boolean = true
}

/** إعادة الجدولة بعد ريستارت الموبايل. */
class AutoBackupBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action == Intent.ACTION_BOOT_COMPLETED) {
            AutoBackupScheduler.schedule(context)
        }
    }
}
