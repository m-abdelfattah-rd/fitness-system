package com.mohammad.sport.data

import android.content.Context
import java.io.File
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * النسخة الاحتياطية الأسبوعية اللي بتتعمل على الجهاز نفسه.
 *
 * التطبيق بيحفظ نسخة JSON في مجلد التطبيق كل أسبوع، وبيحتفظ بآخر [keepFiles] نسخ.
 * الملف ده هو اللي بيكتب الملفات وبيقرا آخر مرة اشتغلت، عشان اللي بيشغّلها
 * ([AutoBackupScheduler]) واللي بيعرضها ([com.mohammad.sport.ui.BackupContent])
 * يتكلموا على نفس المصدر.
 */
object AutoBackup {

    const val dirName = "auto-backup"
    const val keepFiles = 8
    private const val prefsName = "auto_backup"
    private const val keyLastRun = "last_run_epoch_ms"
    private const val weekMillis = 7L * 24L * 60L * 60L * 1000L

    private val dateFormat = DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US)

    fun directory(context: Context): File = File(context.filesDir, dirName).apply { mkdirs() }

    /** اسم الملف بالتاريخ (غربي) عشان ترتيب الأسماء يبقى هو نفسه ترتيب الزمن. */
    fun fileName(now: Long): String {
        val day = Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate()
        return "backup-$day.json"
    }

    /** بيكتب النسخة، وبيمسح الأقدم لو زاد العدد، وبيسجل وقت آخر نسخة. */
    fun write(context: Context, json: String, now: Long = System.currentTimeMillis()): File {
        val file = File(directory(context), fileName(now))
        file.writeText(json)
        prune(context)
        markRun(context, now)
        return file
    }

    fun prune(context: Context, keep: Int = keepFiles) {
        val files = directory(context).listFiles { f -> f.isFile && f.name.endsWith(".json") } ?: return
        if (files.size <= keep) return
        files.sortedByDescending { it.name }.drop(keep).forEach { it.delete() }
    }

    fun markRun(context: Context, at: Long) {
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            .edit()
            .putLong(keyLastRun, at)
            .apply()
    }

    fun lastRun(context: Context): Long? =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            .getLong(keyLastRun, 0L)
            .takeIf { it > 0L }

    /** هل الأسبوع عدّى من غير نسخة؟ أول تشغيل (مفيش وقت مسجل) بيتعامل كإنه مستحق. */
    fun isDue(lastRun: Long?, now: Long): Boolean =
        lastRun == null || now - lastRun >= weekMillis

    /**
     * سطر "آخر نسخة تلقائية" في شاشة النسخ الاحتياطي.
     * الأرقام غربية زي باقي التطبيق، والفراغ بيقول الحقيقة بدل ما يعرض تاريخ وهمي.
     */
    fun describeLastRun(lastRun: Long?, now: Long = System.currentTimeMillis()): String {
        if (lastRun == null) {
            return "لسه مفيش نسخة تلقائية. أول واحدة هتتعمل خلال أسبوع من تشغيل التطبيق."
        }
        val zone = ZoneId.systemDefault()
        val day = Instant.ofEpochMilli(lastRun).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val suffix = when (day) {
            today -> " (النهارده)"
            today.minusDays(1) -> " (امبارح)"
            else -> ""
        }
        return "آخر نسخة تلقائية: ${dateFormat.format(day)}$suffix"
    }
}
