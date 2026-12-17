package com.mohammad.sport.ui

import java.io.InputStream
import java.io.OutputStream
import kotlinx.coroutines.CancellationException

internal object BackupIo {
    suspend fun exportJson(produceJson: suspend () -> String, openStream: () -> OutputStream?): BackupState = try {
        val json = produceJson()
        if (json.isBlank()) {
            exportError("بيانات النسخة فاضية")
        } else {
            val stream = openStream()
            if (stream == null) {
                exportError("فتح ملف الحفظ رجع فاضي")
            } else {
                stream.use { it.write(json.toByteArray(Charsets.UTF_8)) }
                BackupState("اتعمل نسخة احتياطية (${json.length} حرف).")
            }
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        exportError("ماقدرناش نكتب ملف النسخة ونقفله")
    }

    suspend fun importJson(openStream: () -> InputStream?, consumeJson: suspend (String) -> Unit): BackupState = try {
        val json = openStream()?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        if (json.isNullOrBlank()) {
            importError("الملف فاضي")
        } else {
            consumeJson(json)
            BackupState("تم الاستيراد.")
        }
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        importError("ماقدرناش نقرأ النسخة أو نستورد بياناتها")
    }

    private fun exportError(reason: String) = BackupState("فشل التصدير: $reason", isError = true)
    private fun importError(reason: String) = BackupState("فشل الاستيراد: $reason", isError = true)
}
