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
 * السياسة (اسم الملف، الفاصل الأسبوعي، وعدد النسخ اللي بتتحفظ) مش معرّفة هنا:
 * هي [WeeklyBackup] في `CsvExport.kt`، اللي كانت موجودة على main من غير أي حاجة
 * بتنادي عليها. الكائن ده بيعمل الشغل بس: بيكتب الملف في مجلد التطبيق، بينادي
 * سياسة [WeeklyBackup]، وبيسجل وقت آخر نسخة.
 */
object AutoBackup {

    const val dirName = "auto-backup"
    private const val prefsName = "auto_backup"
    private const val keyLastRun = "last_run_epoch_ms"

    private val dateFormat = DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US)

    fun directory(context: Context): File = File(context.filesDir, dirName).apply { mkdirs() }

    /** اسم الملف بييجي من [WeeklyBackup] عشان يبقى فيه سياسة واحدة في التطبيق. */
    fun fileName(now: Long): String =
        WeeklyBackup.fileName(Instant.ofEpochMilli(now).atZone(ZoneId.systemDefault()).toLocalDate())

    /** بيكتب النسخة، وبيمسح اللي [WeeklyBackup] بتقول عليه، وبيسجل وقت آخر نسخة. */
    fun write(context: Context, json: String, now: Long = System.currentTimeMillis()): File {
        val file = File(directory(context), fileName(now))
        file.writeText(json)
        prune(context)
        markRun(context, now)
        return file
    }

    fun prune(context: Context) {
        val existing = directory(context)
            .listFiles { f -> f.isFile }
            ?.map { it.name }
            ?: return
        for (name in WeeklyBackup.prune(existing)) {
            File(directory(context), name).delete()
        }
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

    /** نفس سؤال [WeeklyBackup]: هل عدّى الأسبوع؟ أول تشغيل بيتعامل كإنه مستحق. */
    fun isDue(lastRun: Long?, now: Long): Boolean = WeeklyBackup.isDue(lastRun, now)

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
