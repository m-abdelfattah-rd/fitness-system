package com.mohammad.sport.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mohammad.sport.domain.HuaweiDraft
import com.mohammad.sport.domain.parseHuaweiCsv
import com.mohammad.sport.domain.parseLocalizedDecimal

/** User picks a Huawei Health export file OR a screenshot, reads values
 *  himself from the image, types/confirms them. No OCR/accessibility. */
@Composable
fun HuaweiImportScreen(onSaveConfirmed: (List<HuaweiDraft>) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var drafts by remember { mutableStateOf<List<HuaweiDraft>>(emptyList()) }
    var errors by remember { mutableStateOf<List<String>>(emptyList()) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var date by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }

    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = uri.lastPathSegment ?: "huawei-export"
        val text = runCatching {
            ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.readText()
        }.getOrNull()
        if (text == null) errors = listOf("مش قادر أقرأ الملف")
        else parseHuaweiCsv(text, name).let { (d, e) -> drafts = d; errors = e }
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { imageUri = it }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("استيراد Huawei Health يدويًا", style = MaterialTheme.typography.titleLarge)
        Text("اختار ملف التصدير، أو صورة واكتب القيم بنفسك من الصورة. مفيش حفظ قبل تأكيدك.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { pickFile.launch(arrayOf("text/*", "application/json")) }) { Text("اختيار ملف") }
            OutlinedButton(onClick = { pickImage.launch("image/*") }) { Text("اختيار صورة") }
        }
        if (imageUri != null) {
            Text("الصورة مختارة: اقرأ القيم منها واكتبها تحت بنفسك.")
            OutlinedTextField(date, { date = it }, label = { Text("التاريخ YYYY-MM-DD") })
            OutlinedTextField(weight, { weight = it }, label = { Text("الوزن كجم") })
            OutlinedTextField(steps, { steps = it }, label = { Text("الخطوات") })
            Button(onClick = {
                val d = HuaweiDraft(date.trim(), parseLocalizedDecimal(weight),
                    parseLocalizedDecimal(steps)?.toInt(), sourceName = "صورة مختارة يدويًا")
                d.validate()?.let { errors = listOf(it) } ?: run { drafts = listOf(d); errors = emptyList() }
            }) { Text("مراجعة القيم") }
        }
        errors.forEach { Text(it, color = MaterialTheme.colorScheme.error) }
        drafts.forEach { d ->
            Text("${d.dateIso} · وزن ${d.weightKg ?: "—"} كجم · خطوات ${d.steps ?: "—"} · نوم ${d.sleepMinutes ?: "—"} د · نبض ${d.restingHeartRate ?: "—"}")
        }
        Button(
            enabled = drafts.isNotEmpty() && !busy,
            onClick = {
                if (busy) return@Button; busy = true
                onSaveConfirmed(drafts.mapNotNull { it.confirm() }); busy = false
            },
        ) { Text("تأكيد وحفظ (${drafts.size})") }
        TextButton(onClick = onBack) { Text("رجوع") }
    }
}
