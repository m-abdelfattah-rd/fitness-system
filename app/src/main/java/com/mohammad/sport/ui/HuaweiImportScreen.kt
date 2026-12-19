package com.mohammad.sport.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.mohammad.sport.domain.HuaweiDraft
import com.mohammad.sport.domain.parseHuaweiCsv
import com.mohammad.sport.domain.parseHuaweiJson
import com.mohammad.sport.domain.parseLocalizedDecimal
import com.mohammad.sport.domain.readHuaweiZip

/**
 * استيراد Huawei Health يدويًا: المستخدم بيختار ملف التصدير أو صورة، بيراجع القيم،
 * وبعدين يأكد. مفيش OCR ولا قراءة تلقائية من الصورة، ومفيش حفظ قبل التأكيد.
 */
@Composable
fun HuaweiImportScreen(onSaveConfirmed: (List<HuaweiDraft>) -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var drafts by remember { mutableStateOf<List<HuaweiDraft>>(emptyList()) }
    var errors by remember { mutableStateOf<List<String>>(emptyList()) }
    var imageUri by remember { mutableStateOf<Uri?>(null) }
    var date by remember { mutableStateOf("") }
    var weight by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf("") }

    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val name = uri.lastPathSegment ?: "huawei-export"
        val bytes = runCatching {
            ctx.contentResolver.openInputStream(uri)?.use { it.readBytes() }
        }.getOrNull()
        if (bytes == null) {
            errors = listOf("مش قادر أقرأ الملف")
        } else if (name.endsWith(".zip", ignoreCase = true)) {
            // تصدير Huawei بييجي أرشيف فيه JSON. لو مقفول بكلمة سر بنقول للمستخدم يفكّه الأول.
            val (documents, zipProblems) = readHuaweiZip(bytes)
            val allDrafts = mutableListOf<HuaweiDraft>()
            val allProblems = zipProblems.toMutableList()
            documents.forEach { document ->
                val (parsed, problems) = parseHuaweiJson(document, name)
                allDrafts += parsed
                allProblems += problems
            }
            drafts = allDrafts
            errors = allProblems
        } else {
            val (parsed, problems) = parseHuaweiCsv(bytes.toString(Charsets.UTF_8), name)
            drafts = parsed
            errors = problems
        }
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { imageUri = it }

    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("استيراد Huawei Health يدويًا", style = MaterialTheme.typography.titleLarge)
        Text("اختار ملف التصدير، أو صورة واكتب القيم بنفسك من الصورة. مفيش حفظ قبل تأكيدك.")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                pickFile.launch(arrayOf("application/zip", "application/json", "text/*"))
            }) { Text("اختيار ملف") }
            OutlinedButton(onClick = { pickImage.launch("image/*") }) { Text("اختيار صورة") }
        }
        if (imageUri != null) {
            Text("الصورة مختارة: اقرأ القيم منها واكتبها تحت بنفسك.")
            OutlinedTextField(date, { date = it }, label = { Text("التاريخ YYYY-MM-DD") })
            OutlinedTextField(weight, { weight = it }, label = { Text("الوزن كجم") })
            OutlinedTextField(steps, { steps = it }, label = { Text("الخطوات") })
            Button(onClick = {
                val draft = HuaweiDraft(
                    dateIso = date.trim(),
                    weightKg = parseLocalizedDecimal(weight),
                    steps = parseLocalizedDecimal(steps)?.toInt(),
                    sourceName = "صورة مختارة يدويًا"
                )
                val problem = draft.validate()
                if (problem != null) {
                    errors = listOf(problem)
                } else {
                    drafts = listOf(draft)
                    errors = emptyList()
                }
            }) { Text("مراجعة القيم") }
        }
        errors.forEach { Text(it, color = MaterialTheme.colorScheme.error) }
        drafts.forEach { d ->
            Text(
                "${d.dateIso} · وزن ${d.weightKg ?: "—"} كجم · خطوات ${d.steps ?: "—"} · نوم ${d.sleepMinutes ?: "—"} د · نبض ${d.restingHeartRate ?: "—"}"
            )
        }
        Button(
            enabled = drafts.isNotEmpty(),
            onClick = { onSaveConfirmed(drafts.mapNotNull { it.confirm() }) }
        ) { Text("تأكيد وحفظ (${drafts.size})") }
        TextButton(onClick = onBack) { Text("رجوع") }
    }
}
