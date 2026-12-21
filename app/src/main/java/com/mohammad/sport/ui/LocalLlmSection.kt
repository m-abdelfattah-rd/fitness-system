package com.mohammad.sport.ui

import android.content.Context
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mohammad.sport.R
import com.mohammad.sport.domain.AssistantSnapshot
import com.mohammad.sport.domain.CommentaryGuard
import com.mohammad.sport.domain.CommentaryService
import com.mohammad.sport.domain.LiteRtLlmFactory
import com.mohammad.sport.domain.LlmEngineOwner
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Optional on-device LLM commentary. Off by default on every start; the user
 * picks an external .litertlm file, it is copied into app storage, and only
 * filtered motivational commentary is shown (see CommentaryGuard). No network,
 * no account, nothing the model says is stored or used as data.
 */
@Composable
fun LocalLlmSection(snapshot: AssistantSnapshot) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("local_llm", Context.MODE_PRIVATE) }
    var enabled by remember { mutableStateOf(false) }
    var modelPath by remember { mutableStateOf(prefs.getString("model_path", null)) }
    var ready by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var status by remember { mutableStateOf<String?>(null) }
    var commentary by remember { mutableStateOf<String?>(null) }
    val service = remember { CommentaryService(LlmEngineOwner(LiteRtLlmFactory)) }
    DisposableEffect(Unit) { onDispose { service.close() } }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        busy = true
        status = context.getString(R.string.llm_copying)
        scope.launch(Dispatchers.IO) {
            val name = context.contentResolver.query(uri, null, null, null, null)?.use { c ->
                val i = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (i >= 0 && c.moveToFirst()) c.getString(i) else null
            }
            val copied = runCatching {
                require(name?.endsWith(".litertlm") == true) { "not .litertlm" }
                val dest = File(context.filesDir, "model.litertlm")
                val tmp = File(context.filesDir, "model.litertlm.tmp")
                context.contentResolver.openInputStream(uri)!!.use { input ->
                    tmp.outputStream().use { input.copyTo(it) }
                }
                check(tmp.renameTo(dest)) { "rename failed" }
                dest.absolutePath
            }.getOrNull()
            withContext(Dispatchers.Main) {
                busy = false
                if (copied != null) {
                    modelPath = copied
                    ready = false
                    prefs.edit().putString("model_path", copied).apply()
                    status = context.getString(R.string.llm_picked, name ?: "")
                } else {
                    status = context.getString(R.string.llm_pick_failed)
                }
            }
        }
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.llm_title),
                    Modifier.weight(1f),
                    style = MaterialTheme.typography.titleMedium
                )
                Switch(checked = enabled, onCheckedChange = {
                    enabled = it
                    if (!it) { service.cancel(); commentary = null; status = null }
                })
            }
            Text(stringResource(R.string.llm_hint), style = MaterialTheme.typography.bodySmall)
            if (enabled) {
                Text(
                    modelPath?.substringAfterLast('/')
                        ?: stringResource(R.string.llm_no_model),
                    style = MaterialTheme.typography.bodySmall
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { picker.launch(arrayOf("*/*")) }, enabled = !busy) {
                        Text(stringResource(R.string.llm_pick))
                    }
                    Button(
                        onClick = {
                            val path = modelPath ?: return@Button
                            busy = true
                            status = context.getString(R.string.llm_loading)
                            scope.launch(Dispatchers.IO) {
                                val ok = runCatching {
                                    service.load(path, context.cacheDir.path).get()
                                }.getOrDefault(false)
                                withContext(Dispatchers.Main) {
                                    busy = false
                                    ready = ok
                                    status = context.getString(
                                        if (ok) R.string.llm_ready else R.string.llm_load_failed
                                    )
                                }
                            }
                        },
                        enabled = !busy && modelPath != null
                    ) { Text(stringResource(R.string.llm_load)) }
                }
                status?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                Button(
                    onClick = {
                        busy = true
                        commentary = null
                        val flags = CommentaryGuard.DayFlags(
                            loggedMeals = snapshot.consumedKcal != null,
                            trained = snapshot.lastWorkoutDaysAgo == 0,
                            waterGoalMet = snapshot.waterMl != null &&
                                snapshot.waterGoalMl != null &&
                                snapshot.waterMl >= snapshot.waterGoalMl,
                            streakDays = 0
                        )
                        service.comment(flags) { result ->
                            scope.launch(Dispatchers.Main) {
                                busy = false
                                commentary = result
                                    ?: context.getString(R.string.llm_rejected)
                            }
                        }
                    },
                    enabled = !busy && ready
                ) { Text(stringResource(R.string.llm_comment)) }
                commentary?.let { Text(it) }
            }
        }
    }
}
