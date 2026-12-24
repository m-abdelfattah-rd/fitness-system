package com.mohammad.sport.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mohammad.sport.data.ble.BleDeviceStore
import com.mohammad.sport.data.ble.BleScaleRepository
import com.mohammad.sport.data.ble.BleSessionService
import com.mohammad.sport.data.ble.scaleProblemInArabic
import com.mohammad.sport.data.ble.BleSessionState
import com.mohammad.sport.data.ble.HrBleRepository
import kotlinx.coroutines.launch

/**
 * شاشة اختيار الميزان والساعة.
 *
 * بتدوّر على الأجهزة اللي بتعلن خدمة الوزن 0x181D أو خدمة النبض 0x180D، وبتخلي
 * المستخدم يختار، وبتشرح بالعربي شرطين مهمين: الساعة لازم HR Data Broadcasts
 * يتشغّل من إعداداتها، وHuawei مش بتشارك الخطوات أو النوم على البلوتوث أصلاً.
 */
@Composable
fun BleDevicePickerScreen(onDone: () -> Unit = {}) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember { BleDeviceStore.get(context) }

    var scales by remember { mutableStateOf(emptyList<BleScaleRepository.DiscoveredScale>()) }
    var watches by remember { mutableStateOf(emptyList<HrBleRepository.DiscoveredWatch>()) }
    var chosenScale by remember { mutableStateOf<BleScaleRepository.DiscoveredScale?>(null) }
    var chosenWatch by remember { mutableStateOf<HrBleRepository.DiscoveredWatch?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    var scanning by remember { mutableStateOf(false) }

    val scaleRepository = remember { BleScaleRepository(context) }
    val hrRepository = remember { HrBleRepository(context) }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        val allGranted = granted.values.all { it }
        if (allGranted) note = null else note = "من غير إذن البلوتوث مفيش بحث. من الإعدادات: التطبيقات ← منظومتي ← الأذونات."
    }

    fun startScans() {
        scanning = true
        scales = emptyList()
        watches = emptyList()
        scaleRepository.startScan(
            onFound = { device -> scales = (scales + device).distinctBy { it.address } },
            onState = { state ->
                if (state is BleScaleRepository.ScaleState.Failed) {
                    scanning = false
                    note = scaleProblemInArabic(state.reason)
                }
            },
        )
        hrRepository.startScan(
            onFound = { device -> watches = (watches + device).distinctBy { it.address } },
            onState = { state ->
                if (state is HrBleRepository.HeartRateState.Failed) note = describeHrFailure(state.reason)
            },
        )
    }

    fun requestPermissionsThenScan() {
        val needed = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_SCAN)
                add(Manifest.permission.BLUETOOTH_CONNECT)
            } else {
                add(Manifest.permission.ACCESS_FINE_LOCATION)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        val missing = needed.filter {
            context.checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED
        }
        if (missing.isEmpty()) {
            startScans()
        } else {
            permissionLauncher.launch(missing.toTypedArray())
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            scaleRepository.close()
            hrRepository.close()
        }
    }

    LaunchedEffect(Unit) { requestPermissionsThenScan() }

    Column(Modifier.fillMaxSize()) {
        // المحتوى بيتزحلق، وزرار الحفظ ثابت تحت عشان ما يطلعش بره الشاشة على تليفون صغير.
        Column(
            modifier = Modifier.fillMaxWidth().weight(1f).padding(16.dp).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("الميزان والساعة", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text(
                "اختار ميزانك وساعتك مرة واحدة. الاختيار بيتحفظ على التليفون، والاتصال بيشتغل من غير حساب ولا إنترنت.",
                style = MaterialTheme.typography.bodyMedium,
            )

            Card(colors = CardDefaults.cardColors()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("قبل ما تختار الساعة", fontWeight = FontWeight.Bold)
                    Text("الساعة مش بتبعت النبض غير لما تشغّل HR Data Broadcasts من إعداداتها: الإعدادات ← الصحة ← معدل النبض ← بث البيانات. لو مش شغال، التطبيق هيبان متصل من غير نبض.")
                    Text("Huawei مش بتشارك الخطوات ولا النوم على البلوتوث، فالخطوات والنوم مش هيجوا من الساعة. اللي هيجي هو النبض بس.")
                }
            }

            Card(colors = CardDefaults.cardColors()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("بعد ما تحفظ", fontWeight = FontWeight.Bold)
                    Text("التطبيق بيفضل متصل في الخلفية، وفيه إشعار ظاهر طول ما الاتصال شغال. الإشعار ده مش زينة: من غيره أندرويد بيقفل البلوتوث لما التطبيق يروح للخلفية.")
                    Text("أي وزن جديد يجي من الميزان بيتسجل لوحده في «الجسم» بمصدر BLE_SCALE، والقياس اللي بيتكرر مش بيتسجل تاني. النبض بيتعرض وقت الاتصال بس، ومش بيتسجل.")
                }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(onClick = { requestPermissionsThenScan() }, modifier = Modifier.testTag("ble-scan-button")) {
                    Text(if (scanning) "بيدور تاني" else "دوّر على الأجهزة")
                }
                OutlinedButton(onClick = { BleSessionService.stop(context) }, modifier = Modifier.testTag("ble-stop-button")) {
                    Text("اقفل الاتصال")
                }
            }

            OutlinedButton(
                onClick = { BleSessionService.readScaleHistory(context) },
                modifier = Modifier.fillMaxWidth().testTag("ble-history-button"),
            ) {
                Text("اقرأ القياسات المخزنة في الميزان")
            }
            Text(
                "القراءة دي محتاجة الميزان صاحي (حد واقف عليه)، بس مش محتاجة قياس يكتمل: بيلغي استنى الوزن ويسحب الذاكرة على طول.",
                style = MaterialTheme.typography.bodySmall,
            )

            note?.let { message ->
                Text(message, color = MaterialTheme.colorScheme.error, modifier = Modifier.testTag("ble-note"))
            }

            // فشل الاتصال بالميزان (مصافحة أو قياس) مش بيروح لشاشة تانية، وكان
            // بيتخزن في الحالة من غير ما حد يعرضه. هنا بيتعرض بالعربي، وبسبب
            // محدد، بدل ما الشاشة تبان ساكتة والمستخدم يفتكر إن الاتصال شغال.
            val sessionState by BleSessionService.state.collectAsState()
            sessionState.scaleProblem?.let { problem ->
                Text(
                    "الميزان: ${scaleProblemInArabic(problem)}",
                    color = MaterialTheme.colorScheme.error,
                    modifier = Modifier.testTag("ble-scale-problem"),
                )
            }
            // آخر قياس وصل من الميزان، ومعاه النبض اللي الميزان بيقيسه بنفسه وقت
            // الوزن، عشان الأرقام دي تبقى ظاهرة لحد ما تتسجل في «الجسم».
            lastScaleReadingLine(sessionState)?.let { line ->
                Text(line, style = MaterialTheme.typography.bodySmall, modifier = Modifier.testTag("ble-last-reading"))
            }
            sessionState.historyReadCount?.let { count ->
                Text(
                    if (count == 0) "ذاكرة الميزان: مفيش قياسات متخزنة." else "ذاكرة الميزان: $count قياس اتقروا.",
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.testTag("ble-history-result"),
                )
            }

            Text("الموازين", fontWeight = FontWeight.Bold)
            if (scales.isEmpty()) {
                Text("لسه مفيش ميزان ظاهر. ميزان هواوي مش بيبان في البحث غير وهو شغال: قف عليه حافي (من غير شراب ومن غير جزمة) وخليه جنب التليفون، وبعدين دوس «دوّر على الأجهزة» تاني. لو واقف عليه والبحث لسه فاضي، اقفل البلوتوث وافتحه وابعت البحث تاني.", style = MaterialTheme.typography.bodySmall)
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                scales.forEach { device ->
                    DeviceRow(
                        title = device.name ?: "ميزان بدون اسم",
                        subtitle = device.address,
                        selected = chosenScale?.address == device.address,
                        tag = "ble-scale-${device.address}",
                        onClick = { chosenScale = device },
                    )
                }
            }

            Text("الساعات", fontWeight = FontWeight.Bold)
            if (watches.isEmpty()) {
                Text("لسه مفيش ساعة ظاهرة. اتأكد إن البلوتوث شغال، وإن الساعة على إيدك ومش متوصلة بتطبيق تاني في نفس الوقت.", style = MaterialTheme.typography.bodySmall)
            }
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                watches.forEach { device ->
                    DeviceRow(
                        title = device.name ?: "ساعة بدون اسم",
                        subtitle = device.address,
                        selected = chosenWatch?.address == device.address,
                        tag = "ble-watch-${device.address}",
                        onClick = { chosenWatch = device },
                    )
                }
            }
        }

        HorizontalDivider()
        Button(
            enabled = chosenScale != null || chosenWatch != null,
            onClick = {
                scope.launch {
                    chosenScale?.let { store.setScale(it.address, it.name) }
                    chosenWatch?.let { store.setWatch(it.address, it.name) }
                    scaleRepository.close()
                    hrRepository.close()
                    BleSessionService.start(context)
                    onDone()
                }
            },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp).testTag("ble-save-button"),
        ) {
            Text("احفظ وابدأ الاتصال")
        }
    }
}

@Composable
private fun DeviceRow(title: String, subtitle: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(role = Role.Button, onClick = onClick).testTag(tag),
        colors = CardDefaults.cardColors(),
    ) {
        Column(Modifier.padding(10.dp)) {
            Text(
                text = if (selected) "$title  ✓" else title,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            )
            Text(subtitle, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** آخر قياس من الميزان في سطر واحد، أو null لو لسه مفيش قياس. */
private fun lastScaleReadingLine(state: BleSessionState): String? {
    val weight = state.lastWeightKg ?: return null
    val parts = mutableListOf("وزن ${formatOneDecimal(weight)} كجم")
    state.lastBodyFatPercent?.let { parts.add("دهون ${formatOneDecimal(it)}%") }
    state.lastScaleHeartRateBpm?.let { parts.add("نبض $it") }
    return "آخر قياس من الميزان: " + parts.joinToString("، ")
}

/** رقم واحد بعد العلامة، بأرقام لاتينية زي باقي التطبيق. */
private fun formatOneDecimal(value: Double): String {
    val rounded = kotlin.math.round(value * 10.0).toLong()
    return "${rounded / 10}.${rounded % 10}"
}

private fun describeHrFailure(reason: HrBleRepository.Failure): String = when (reason) {
    HrBleRepository.Failure.MISSING_PERMISSION -> "محتاج إذن البلوتوث عشان يدوّر على الساعة."
    HrBleRepository.Failure.BLUETOOTH_OFF -> "البلوتوث مقفول. افتحه وجرب تاني."
    HrBleRepository.Failure.UNSUPPORTED -> "التليفون مش قادر يبدأ بحث بلوتوث."
    HrBleRepository.Failure.CONNECT_FAILED -> "الاتصال بالساعة فشل. قرّب منها وجرب تاني."
    HrBleRepository.Failure.DISCOVERY_FAILED -> "الساعة اتصلت بس مفيش خدمات ظاهرة."
}
