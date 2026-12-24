package com.mohammad.sport.ui

import java.io.IOException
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
    } catch (e: SecurityException) {
        exportError("مفيش إذن للكتابة في ملف الحفظ")
    } catch (e: IOException) {
        exportError("تعذّرت كتابة ملف الحفظ أو إغلاقه")
    } catch (e: Exception) {
        exportError("تعذّر تجهيز النسخة أو حفظها")
    }

    suspend fun exportText(produce: suspend () -> String, openStream: () -> OutputStream?, label: String): BackupState = try {
        val text = produce()
        val stream = openStream()
        if (stream == null) exportError("فتح ملف الحفظ رجع فاضي")
        else { stream.use { it.write(text.toByteArray(Charsets.UTF_8)) }; BackupState("اتصدّر $label.") }
    } catch (e: CancellationException) { throw e }
    catch (e: Exception) { exportError("تعذّر تصدير $label") }

    suspend fun importJson(openStream: () -> InputStream?, consumeJson: suspend (String) -> Unit): BackupState {
        val json = try {
            openStream()?.bufferedReader(Charsets.UTF_8)?.use { it.readText() }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            return importError("ماقدرناش نقرأ الملف")
        }
        if (json.isNullOrBlank()) return importError("الملف فاضي")
        return try {
            consumeJson(json)
            BackupState("تم الاستيراد.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            importError("ماقدرناش نستورد بيانات النسخة")
        }
    }

    private fun exportError(reason: String) = BackupState("فشل التصدير: $reason", isError = true)
    private fun importError(reason: String) = BackupState("فشل الاستيراد: $reason", isError = true)
}
