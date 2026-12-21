package com.mohammad.sport.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract

/**
 * Weekly backup outside app-private storage: the user picks a folder once via
 * SAF (OpenDocumentTree), we keep the persistable grant, and write a dated
 * JSON file there when a week has passed. No folder picked = nothing written
 * here; the manual SAF export/share path still works.
 */
object ExternalBackup {
    private const val prefsName = "external_backup"
    private const val keyTreeUri = "tree_uri"
    private const val keyLastWrite = "last_write_epoch_ms"
    const val weekMs = 7L * 24 * 60 * 60 * 1000

    fun folderUri(context: Context): Uri? =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            .getString(keyTreeUri, null)?.let(Uri::parse)

    fun rememberFolder(context: Context, uri: Uri) {
        context.contentResolver.takePersistableUriPermission(
            uri,
            Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        )
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putString(keyTreeUri, uri.toString()).apply()
    }

    fun lastWrite(context: Context): Long? =
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE)
            .getLong(keyLastWrite, 0L).takeIf { it > 0L }

    fun isDue(lastWriteMs: Long?, nowMs: Long): Boolean =
        lastWriteMs == null || nowMs - lastWriteMs >= weekMs

    /** Writes if a folder is picked and a week passed. Returns true if written. */
    suspend fun writeWeeklyIfDue(
        context: Context,
        nowMs: Long = System.currentTimeMillis(),
        exportJson: suspend () -> String
    ): Boolean {
        val tree = folderUri(context) ?: return false
        if (!isDue(lastWrite(context), nowMs)) return false
        val docId = DocumentsContract.getTreeDocumentId(tree)
        val parent = DocumentsContract.buildDocumentUriUsingTree(tree, docId)
        val file = DocumentsContract.createDocument(
            context.contentResolver, parent, "application/json", "sport-backup-$nowMs.json"
        ) ?: return false
        val json = exportJson()
        context.contentResolver.openOutputStream(file)?.use { it.write(json.toByteArray()) }
            ?: return false
        context.getSharedPreferences(prefsName, Context.MODE_PRIVATE).edit()
            .putLong(keyLastWrite, nowMs).apply()
        return true
    }
}
