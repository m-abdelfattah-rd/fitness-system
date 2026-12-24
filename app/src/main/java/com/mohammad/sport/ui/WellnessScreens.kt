package com.mohammad.sport.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.FilterChip
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mohammad.sport.data.repo.FastProtocolUi
import com.mohammad.sport.data.repo.FastSessionUi
import com.mohammad.sport.data.repo.WaterEntryUi
import com.mohammad.sport.domain.HijriCalendar
import com.mohammad.sport.domain.HijriDay
import com.mohammad.sport.domain.WaterGoal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.chrono.HijrahChronology
import java.time.temporal.ChronoField
import java.time.temporal.ChronoUnit
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun WaterTrackerScreen(vm: AppViewModel, onBack: () -> Unit) {
    var today by remember { mutableStateOf(LocalDate.now()) }
    var selectedDateText by rememberSaveable { mutableStateOf(today.toString()) }
    val selectedDate = runCatching { LocalDate.parse(selectedDateText) }.getOrDefault(today)
    val entries by vm.waterEntries(selectedDate).collectAsStateWithLifecycle(emptyList())
    val weights by vm.weights.collectAsStateWithLifecycle(emptyList())
    val latestWeightKg = weights.firstOrNull()?.weightKg
    var savedGoalMl by remember(selectedDate) { mutableStateOf<Int?>(null) }
    var goalLoaded by remember(selectedDate) { mutableStateOf(false) }
    // Display goal: saved wins, else computed 35 ml/kg from latest weight,
    // else null (no goal shown, user asked). Computed is never persisted
    // until the user confirms or changes it via onSetGoal.
    val goal = if (goalLoaded) WaterGoal.resolveGoalMl(savedGoalMl, latestWeightKg) else null
    val isComputedGoal = goalLoaded && savedGoalMl == null && goal != null
    var error by rememberSaveable { mutableStateOf<String?>(null) }
    var showHistory by rememberSaveable { mutableStateOf(false) }
    var historyPeriod by rememberSaveable { mutableStateOf("week") }
    var history by remember { mutableStateOf<List<Pair<LocalDate, Int>>>(emptyList()) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(today, selectedDateText, showHistory) {
        while (true) {
            val currentDate = LocalDate.now()
            val selectedWasToday = selectedDateText == today.toString()
            today = currentDate
            if (selectedWasToday) selectedDateText = currentDate.toString()
            delay(30_000)
        }
    }

    LaunchedEffect(selectedDate) {
        try {
            savedGoalMl = vm.waterGoal(selectedDate)?.goalMl
            goalLoaded = true
            error = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = "تعذّر تحميل هدف الماء. بيانات الشرب ما زالت محفوظة."
        }
    }

    LaunchedEffect(showHistory, historyPeriod, today) {
        if (showHistory) {
            try {
                val count = when (historyPeriod) {
                    "day" -> 1
                    "month" -> 30
                    else -> 7
                }
                history = coroutineScope {
                    (0 until count).map { ago ->
                        async {
                            val day = today.minusDays(ago.toLong())
                            day to vm.waterEntries(day).first().sumOf(WaterEntryUi::amountMl)
                        }
                    }.awaitAll()
                }
                error = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = "تعذّر تحميل سجل الماء."
            }
        }
    }

    WaterTrackerContent(
        date = selectedDate,
        today = today,
        entries = entries,
        goalMl = goal,
        isComputedGoal = isComputedGoal,
        error = error,
        showHistory = showHistory,
        historyPeriod = historyPeriod,
        history = history,
        onBack = onBack,
        onToggleHistory = { showHistory = !showHistory },
        onHistoryPeriod = { historyPeriod = it },
        onSelectDate = { selectedDateText = it.toString(); showHistory = false },
        onAdd = { amount, source -> vm.logWater(amount, System.currentTimeMillis(), source) },
        onUndo = vm::deleteWaterEntry,
        onDelete = vm::deleteWaterEntry,
        onSetGoal = { amount ->
            scope.launch {
                try {
                    vm.setWaterGoal(today, amount)
                    savedGoalMl = amount
                    error = null
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (failure: Exception) {
                    error = "ما قدرناش نحفظ الهدف. جرّب تاني."
                }
            }
        }
    )
}

@Composable
fun WaterTrackerContent(
    date: LocalDate,
    today: LocalDate,
    entries: List<WaterEntryUi>,
    goalMl: Int?,
    isComputedGoal: Boolean,
    error: String?,
    showHistory: Boolean,
    historyPeriod: String,
    history: List<Pair<LocalDate, Int>>,
    onBack: () -> Unit,
    onToggleHistory: () -> Unit,
    onHistoryPeriod: (String) -> Unit,
    onSelectDate: (LocalDate) -> Unit,
    onAdd: suspend (Int, String) -> Long,
    onUndo: suspend (Long) -> Unit,
    onDelete: suspend (Long) -> Unit,
    onSetGoal: (Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    var showCustom by rememberSaveable { mutableStateOf(false) }
    var showGoal by rememberSaveable { mutableStateOf(false) }
    var customText by rememberSaveable { mutableStateOf("") }
    var goalText by rememberSaveable { mutableStateOf("") }
    var inputError by rememberSaveable { mutableStateOf<String?>(null) }
    var deleteEntry by remember { mutableStateOf<WaterEntryUi?>(null) }
    var undoId by remember { mutableStateOf<Long?>(null) }
    var undoAmount by remember { mutableIntStateOf(0) }
    var actionError by remember { mutableStateOf<String?>(null) }
    val total = entries.sumOf(WaterEntryUi::amountMl)
    val canAdd = date == today

    LaunchedEffect(undoId) {
        val activeId = undoId ?: return@LaunchedEffect
        delay(5_000)
        if (undoId == activeId) undoId = null
    }

    fun add(amount: Int, source: String) {
        scope.launch {
            try {
                val id = onAdd(amount, source)
                undoAmount = amount
                undoId = id
                actionError = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                actionError = "ما قدرناش نسجل كمية الماء. جرّب تاني."
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text("رجوع لليوم") }
        Text("الماء", style = MaterialTheme.typography.headlineSmall)
        Text(date.format(DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US)), fontSize = 13.sp)
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (goalMl != null) {
                    Text("${formatInteger(total)} مل من ${formatInteger(goalMl)} مل",
                        style = MaterialTheme.typography.titleLarge)
                    LinearProgressIndicator(
                        progress = { if (goalMl > 0) (total.toFloat() / goalMl).coerceIn(0f, 1f) else 0f },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        if (total >= goalMl) "أكملت هدف اليوم" else "فاضل ${formatInteger((goalMl - total).coerceAtLeast(0))} مل",
                        fontSize = 13.sp
                    )
                    if (isComputedGoal) {
                        Text("هدف محسوب من وزنك: ${formatInteger(goalMl)} مل (35 مل/كجم) — مش محفوظ لحد ما تأكده", fontSize = 12.sp)
                        Button(onClick = { onSetGoal(goalMl) }, enabled = canAdd) { Text("تأكيد الهدف") }
                    }
                } else {
                    Text("${formatInteger(total)} مل", style = MaterialTheme.typography.titleLarge)
                    Text("مفيش هدف محدد. سجّل وزنك أو حدّد هدفك بنفسك.", fontSize = 13.sp)
                }
                OutlinedButton(onClick = {
                    goalText = goalMl?.toString() ?: ""
                    inputError = null
                    showGoal = true
                }, enabled = canAdd) { Text(if (goalMl == null) "تحديد الهدف" else "تغيير الهدف") }
            }
        }

        if (canAdd) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = { add(250, "quick") }, modifier = Modifier.weight(1f).testTag("water-add-250")) {
                    Text("+250 مل")
                }
                Button(onClick = { add(500, "quick") }, modifier = Modifier.weight(1f)) { Text("+500 مل") }
                Button(onClick = { add(1_000, "quick") }, modifier = Modifier.weight(1f)) { Text("+1 لتر") }
            }
            OutlinedButton(onClick = { customText = ""; inputError = null; showCustom = true },
                modifier = Modifier.fillMaxWidth()) { Text("كمية أخرى") }
        } else {
            Text("السجل للعرض فقط. الإضافة متاحة لليوم الحالي.", fontSize = 13.sp)
        }

        if (undoId != null) {
            Card(Modifier.fillMaxWidth()) {
                Row(
                    Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("تمت الإضافة: ${formatInteger(undoAmount)} مل", modifier = Modifier.weight(1f))
                    TextButton(onClick = {
                        val id = undoId
                        undoId = null
                        if (id != null) scope.launch {
                            try {
                                onUndo(id)
                                actionError = null
                            } catch (cancelled: CancellationException) {
                                throw cancelled
                            } catch (failure: Exception) {
                                actionError = "ما قدرناش نتراجع عن العملية."
                            }
                        }
                    }, modifier = Modifier.testTag("water-undo")) { Text("تراجع") }
                }
            }
        }

        Text(if (showHistory) "سجل الشرب" else "آخر عمليات الشرب", style = MaterialTheme.typography.titleMedium)
        if (showHistory) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf("day" to "يوم", "week" to "أسبوع", "month" to "شهر").forEach { (key, label) ->
                    FilterChip(
                        selected = historyPeriod == key,
                        onClick = { onHistoryPeriod(key) },
                        label = { Text(label) }
                    )
                }
            }
            history.forEach { (day, amount) ->
                TextButton(onClick = { onSelectDate(day) }, modifier = Modifier.fillMaxWidth()) {
                    Text("${day.format(DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US))} · ${formatInteger(amount)} مل")
                }
            }
        } else {
            val recent = entries.sortedByDescending(WaterEntryUi::timestamp).take(5)
            if (recent.isEmpty()) {
                Text("مفيش عمليات شرب مسجلة لليوم ده.")
            } else {
                recent.forEach { entry ->
                    TextButton(onClick = { deleteEntry = entry }, modifier = Modifier.fillMaxWidth()) { Text(
                        "${formatInteger(entry.amountMl)} مل · " +
                            Instant.ofEpochMilli(entry.timestamp).atZone(ZoneId.systemDefault())
                                .format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))
                    ) }
                }
            }
        }
        TextButton(onClick = onToggleHistory) { Text(if (showHistory) "إخفاء السجل" else "السجل") }
        (error ?: actionError)?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
    }

    deleteEntry?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleteEntry = null },
            title = { Text("حذف عملية الماء؟") },
            text = { Text("سيتم حذف ${formatInteger(entry.amountMl)} مل من السجل المحدد.") },
            confirmButton = {
                TextButton(onClick = {
                    deleteEntry = null
                    scope.launch {
                        try {
                            onDelete(entry.id)
                            actionError = null
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (failure: Exception) {
                            actionError = "ما قدرناش نحذف العملية."
                        }
                    }
                }) { Text("حذف") }
            },
            dismissButton = { TextButton(onClick = { deleteEntry = null }) { Text("إلغاء") } }
        )
    }

    if (showCustom) {
        AlertDialog(
            onDismissRequest = { showCustom = false },
            title = { Text("كمية الماء") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = customText,
                        onValueChange = { customText = it; inputError = null },
                        label = { Text("الكمية بالمل") },
                        isError = inputError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Text("من 10 إلى 2000 مل، بخطوة 10 مل.", fontSize = 12.sp)
                    inputError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amount = parseWellnessInteger(customText)
                    if (amount == null || amount !in 10..2_000 || amount % 10 != 0) {
                        inputError = "اكتب كمية من 10 إلى 2000 وبخطوة 10 مل."
                    } else {
                        showCustom = false
                        add(amount, "custom")
                    }
                }) { Text("تسجيل") }
            },
            dismissButton = { TextButton(onClick = { showCustom = false }) { Text("إلغاء") } }
        )
    }

    if (showGoal) {
        AlertDialog(
            onDismissRequest = { showGoal = false },
            title = { Text("هدف الماء") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = goalText,
                        onValueChange = { goalText = it; inputError = null },
                        label = { Text("الهدف بالمل") },
                        isError = inputError != null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
                    )
                    Text("من 500 إلى 6000 مل، بخطوة 250 مل.", fontSize = 12.sp)
                    inputError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val amount = parseWellnessInteger(goalText)
                    if (amount == null || amount !in 500..6_000 || amount % 250 != 0) {
                        inputError = "اكتب هدفًا من 500 إلى 6000 وبخطوة 250 مل."
                    } else {
                        showGoal = false
                        onSetGoal(amount)
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { showGoal = false }) { Text("إلغاء") } }
        )
    }
}

@Composable
fun FastingScreen(vm: AppViewModel, onBack: () -> Unit) {
    val settings by vm.appSettings.collectAsStateWithLifecycle()
    var active by remember { mutableStateOf<FastSessionUi?>(null) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var selectedHours by rememberSaveable { mutableIntStateOf(16) }
    var protocols by remember { mutableStateOf<List<FastProtocolUi>>(emptyList()) }
    var selectedProtocolId by rememberSaveable { mutableStateOf<Long?>(null) }
    var error by remember { mutableStateOf<String?>(null) }
    var confirmRestart by remember { mutableStateOf(false) }
    var endReasonDialog by remember { mutableStateOf(false) }
    var selectedDay by remember { mutableStateOf<CalendarDayUi?>(null) }
    var note by rememberSaveable { mutableStateOf("") }
    var monthYear by rememberSaveable {
        mutableIntStateOf(HijriCalendar.fromGregorian(LocalDate.now()).year)
    }
    var month by rememberSaveable {
        mutableIntStateOf(HijriCalendar.fromGregorian(LocalDate.now()).month)
    }
    val dayStatuses = remember { mutableStateMapOf<String, String>() }
    var completingId by remember { mutableStateOf<Long?>(null) }
    val scope = rememberCoroutineScope()
    val offset = settings.offsetForYear(monthYear)
    val days = remember(monthYear, month, offset) { hijriMonthDays(monthYear, month, offset) }

    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(60_000)
        }
    }
    LaunchedEffect(Unit) {
        try {
            active = vm.activeFast()
            protocols = vm.fastProtocols()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = "تعذّر تحميل جلسة الصيام."
        }
    }
    LaunchedEffect(monthYear, month, offset) {
        try {
            val statuses = coroutineScope {
                days.map { day ->
                    async { day.key to vm.fastDayLog(day.key)?.status }
                }.awaitAll()
            }
            dayStatuses.clear()
            statuses.forEach { (key, status) -> if (status != null) dayStatuses[key] = status }
            error = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = "تعذّر تحميل تقويم الصيام."
        }
    }
    LaunchedEffect(active?.id, now) {
        val session = active ?: return@LaunchedEffect
        if (now >= session.expectedEnd && completingId != session.id) {
            completingId = session.id
            try {
                vm.finishFast(session.id, session.expectedEnd)
                active = vm.activeFast()
                error = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = "انتهى الوقت، لكن تعذّر إغلاق الجلسة تلقائيًا."
            }
        }
    }

    val gregorianToday = LocalDate.now()
    val baseTodayHijri = HijriCalendar.fromGregorian(gregorianToday)
    val currentOffset = settings.offsetForYear(baseTodayHijri.year)
    val currentCalendar = HijriCalendar.fromGregorian(gregorianToday.plusDays(currentOffset.toLong()))
    val nextMonth = shiftHijriMonth(monthYear, month, 1)
    val previousMonth = shiftHijriMonth(monthYear, month, -1)

    fun finishSession(reason: String?) {
        val session = active ?: return
        endReasonDialog = false
        scope.launch {
            try {
                vm.finishFast(session.id, System.currentTimeMillis(), reason)
                active = vm.activeFast()
                error = null
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                error = "ما قدرناش ننهي الجلسة. بياناتها محفوظة."
            }
        }
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        TextButton(onClick = onBack) { Text("رجوع لليوم") }
        Text("الصيام", style = MaterialTheme.typography.headlineSmall)
        if (protocols.isNotEmpty()) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                protocols.forEach { protocol ->
                    FilterChip(
                        selected = selectedProtocolId == protocol.id,
                        onClick = {
                            selectedProtocolId = protocol.id
                            selectedHours = protocol.fastHours.toInt()
                        },
                        label = { Text(protocol.name) },
                        modifier = Modifier.testTag("fast-protocol-${protocol.id}")
                    )
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(14, 16, 18).forEach { hours ->
                    FilterChip(
                        selected = selectedHours == hours,
                        onClick = { selectedHours = hours; selectedProtocolId = null },
                        label = { Text("$hours:${24 - hours}") }
                    )
                }
            }
        }
        Text(FASTING_CONTRAINDICATION_AR, fontSize = 12.sp, modifier = Modifier.testTag("fast-warning"))
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val session = active
                if (session == null) {
                    Text("مفيش جلسة صيام نشطة.")
                    Text("اختار نافذة الصيام، وبعدها ابدأ وقت ما تكون جاهز.", fontSize = 13.sp)
                    Button(onClick = {
                        if (active == null) {
                            scope.launch {
                                try {
                                    val start = System.currentTimeMillis()
                                    vm.startFast(resolveFastStart(protocols, selectedProtocolId, selectedHours).protocolId, start, start + resolveFastStart(protocols, selectedProtocolId, selectedHours).fastHours * 3_600_000L, LocalDate.now())
                                    active = vm.activeFast()
                                    error = null
                                } catch (cancelled: CancellationException) {
                                    throw cancelled
                                } catch (failure: Exception) {
                                    error = "ما قدرناش نبدأ الجلسة. حدّث الشاشة وحاول تاني."
                                }
                            }
                        } else {
                            confirmRestart = true
                        }
                    }, modifier = Modifier.fillMaxWidth().testTag("fast-start")) {
                        Text("ابدأ صيام ${selectedHours}:${24 - selectedHours}")
                    }
                } else {
                    val duration = (session.expectedEnd - session.startedAt).coerceAtLeast(1L)
                    val elapsed = (now - session.startedAt).coerceAtLeast(0L)
                    val remaining = (session.expectedEnd - now).coerceAtLeast(0L)
                    Text("أنت صائم", style = MaterialTheme.typography.titleLarge)
                    Text("بدأ ${formatTime(session.startedAt)} · النهاية المتوقعة ${formatTime(session.expectedEnd)}")
                    Text("متبقي ${formatDuration(remaining)}", fontSize = 18.sp)
                    LinearProgressIndicator(
                        progress = { (elapsed.toFloat() / duration).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Button(onClick = { endReasonDialog = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("أفطرت الآن")
                    }
                    OutlinedButton(onClick = { confirmRestart = true }, modifier = Modifier.fillMaxWidth()) {
                        Text("إنهاء الجلسة وبدء جديدة")
                    }
                }
            }
        }
        Text("تقويم الصيام · ${HijriDay.MONTHS_AR[month - 1]} ${formatInteger(monthYear)} هـ",
            style = MaterialTheme.typography.titleMedium)
        Row(verticalAlignment = Alignment.CenterVertically) {
            TextButton(onClick = { monthYear = previousMonth.first; month = previousMonth.second }) { Text("السابق") }
            Text("إزاحة: ${formatOffset(offset)} يوم", modifier = Modifier.weight(1f))
            TextButton(onClick = { monthYear = nextMonth.first; month = nextMonth.second }) { Text("التالي") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                enabled = offset > -2,
                onClick = { scope.launch { vm.setHijriOffset(monthYear, offset - 1) } }
            ) { Text("− يوم") }
            OutlinedButton(
                enabled = offset < 2,
                onClick = { scope.launch { vm.setHijriOffset(monthYear, offset + 1) } }
            ) { Text("+ يوم") }
        }
        Text("الإزاحة تعدّل العرض فقط. بداية الشهر في مصر تُعلن بالرؤية.", fontSize = 12.sp)
        HijriCalendarGrid(
            days = days,
            statuses = dayStatuses,
            onDayClick = { selectedDay = it; note = "" }
        )
        Text("اليوم: ${currentCalendar.formatAr()}", fontSize = 13.sp)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) }
    }

    if (confirmRestart) {
        AlertDialog(
            onDismissRequest = { confirmRestart = false },
            title = { Text("جلسة نشطة") },
            text = { Text("إنهاء الجلسة الحالية والبدء بجلسة جديدة؟") },
            confirmButton = {
                TextButton(onClick = {
                    confirmRestart = false
                    val previous = active
                    scope.launch {
                        try {
                            if (previous != null) vm.finishFast(previous.id, System.currentTimeMillis(), "none")
                            val start = System.currentTimeMillis()
                            vm.startFast(resolveFastStart(protocols, selectedProtocolId, selectedHours).protocolId, start, start + resolveFastStart(protocols, selectedProtocolId, selectedHours).fastHours * 3_600_000L, LocalDate.now())
                            active = vm.activeFast()
                            error = null
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (failure: Exception) {
                            error = "ما قدرناش نبدّل الجلسة. الجلسة الحالية محفوظة."
                        }
                    }
                }) { Text("ابدأ الجديدة") }
            },
            dismissButton = { TextButton(onClick = { confirmRestart = false }) { Text("إلغاء") } }
        )
    }

    if (endReasonDialog) {
        AlertDialog(
            onDismissRequest = { endReasonDialog = false },
            title = { Text("إنهاء الصيام") },
            text = {
                Column {
                    Text("اختار السبب، أو أنهِ بدون سبب.")
                    TextButton(onClick = { finishSession("hunger") }) { Text("جوع") }
                    TextButton(onClick = { finishSession("travel") }) { Text("سفر") }
                    TextButton(onClick = { finishSession("illness") }) { Text("مرض") }
                }
            },
            confirmButton = {
                TextButton(onClick = { finishSession("none") }) { Text("بدون سبب") }
            },
            dismissButton = { TextButton(onClick = { endReasonDialog = false }) { Text("إلغاء") } }
        )
    }

    selectedDay?.let { day ->
        var selectedStatus by remember(day.key) { mutableStateOf(dayStatuses[day.key] ?: "planned") }
        AlertDialog(
            onDismissRequest = { selectedDay = null },
            title = { Text("${day.hijri.day} ${day.hijri.monthNameAr} ${day.hijri.year} هـ") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(day.gregorian.format(DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.US)))
                    listOf(
                        "fasted" to "صمت",
                        "not_fasted" to "لم أصم",
                        "makeup" to "قضاء",
                        "planned" to "مخطط"
                    ).forEach { (key, label) ->
                        FilterChip(
                            selected = selectedStatus == key,
                            onClick = { selectedStatus = key },
                            label = { Text(label) }
                        )
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("ملاحظة اختيارية") }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        try {
                            vm.saveFastDayLog(
                                hijriDate = day.key,
                                gregorianDate = day.gregorian,
                                offsetUsed = day.offset,
                                status = selectedStatus,
                                isRamadan = day.hijri.month == 9,
                                note = note,
                                updatedAt = System.currentTimeMillis()
                            )
                            dayStatuses[day.key] = selectedStatus
                            selectedDay = null
                            error = null
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (failure: Exception) {
                            error = "ما قدرناش نحفظ اليوم. حاول تاني."
                        }
                    }
                }) { Text("حفظ") }
            },
            dismissButton = { TextButton(onClick = { selectedDay = null }) { Text("إلغاء") } }
        )
    }
}

private data class CalendarDayUi(
    val hijri: HijriDay,
    val gregorian: LocalDate,
    val offset: Int
) {
    val key: String get() = "%04d-%02d-%02d".format(hijri.year, hijri.month, hijri.day)
}

@Composable
private fun HijriCalendarGrid(
    days: List<CalendarDayUi>,
    statuses: Map<String, String>,
    onDayClick: (CalendarDayUi) -> Unit
) {
    val leadingEmptyDays = days.firstOrNull()?.gregorian?.dayOfWeek?.value?.rem(7) ?: 0
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("ح", "ن", "ث", "ر", "خ", "ج", "س").forEach { day ->
                Text(day, modifier = Modifier.weight(1f), fontSize = 12.sp)
            }
        }
        val cells = List(leadingEmptyDays) { null } + days
        cells.chunked(7).forEach { week ->
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                week.forEach { day ->
                    if (day == null) {
                        Spacer(Modifier.weight(1f).height(58.dp))
                    } else {
                        val status = statuses[day.key]
                        Card(
                            Modifier.weight(1f).height(58.dp).testTag("hijri-day-${day.key}")
                        ) {
                            TextButton(
                                onClick = { onDayClick(day) },
                                modifier = Modifier.fillMaxSize().padding(0.dp)
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(formatInteger(day.hijri.day), fontSize = 13.sp)
                                    Text(day.gregorian.format(DateTimeFormatter.ofPattern("dd/MM", Locale.US)),
                                        fontSize = 8.sp)
                                    Text(
                                        when {
                                            status == "makeup" -> "ق"
                                            status == "fasted" -> "ص"
                                            day.hijri.month == 9 -> "رم"
                                            else -> ""
                                        },
                                        fontSize = 8.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun hijriMonthDays(year: Int, month: Int, offset: Int): List<CalendarDayUi> {
    val first = HijrahChronology.INSTANCE.date(year, month, 1)
    val length = first.lengthOfMonth()
    return (1..length).map { day ->
        val hijri = HijriDay(year, month, day)
        CalendarDayUi(
            hijri = hijri,
            gregorian = HijriCalendar.toGregorian(hijri).minusDays(offset.toLong()),
            offset = offset
        )
    }
}

private fun shiftHijriMonth(year: Int, month: Int, amount: Long): Pair<Int, Int> {
    val shifted = HijrahChronology.INSTANCE.date(year, month, 1).plus(amount, ChronoUnit.MONTHS)
    return shifted.get(ChronoField.YEAR) to shifted.get(ChronoField.MONTH_OF_YEAR)
}

private fun parseWellnessInteger(input: String): Int? {
    val normalized = input.trim().map { char ->
        val digit = Character.digit(char, 10)
        if (digit in 0..9) ('0'.code + digit).toChar() else char
    }.joinToString("")
    if (normalized.isEmpty()) return null
    val groups = normalized.split(',', '٬')
    if (groups.any { group -> group.isEmpty() || group.any { it !in '0'..'9' } }) return null
    if (groups.size > 1 && (groups.first().length !in 1..3 || groups.drop(1).any { it.length != 3 })) {
        return null
    }
    return groups.joinToString("").toIntOrNull()
}

/**
 * أرقام غربية في كل شاشات الواحة، زي لوحة اليوم واليوميات والأهداف.
 * كانت الأرقام هنا مشرقية والتمرين وسجل اليوم غربيين، فرقم واحد كان بيتقري
 * بشكلين على تابين متجاورين (عيب #93 بند 4).
 */
private fun formatInteger(value: Int): String = value.toString()

private fun formatOffset(value: Int): String =
    when {
        value > 0 -> "+${formatInteger(value)}"
        else -> formatInteger(value)
    }

private fun formatTime(timestamp: Long): String =
    Instant.ofEpochMilli(timestamp).atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))

private fun formatDuration(milliseconds: Long): String {
    val totalMinutes = milliseconds / 60_000L
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60
    return "${formatInteger(hours.toInt())} ساعة و${formatInteger(minutes.toInt())} دقيقة"
}


/** Neutral contraindication note shown before starting any fast; not medical advice. */
const val FASTING_CONTRAINDICATION_AR: String =
    "تنبيه: الصيام قد لا يناسب الحمل أو القاصرين أو من لديهم اضطراب أكل أو يستخدمون الإنسولين/أدوية خفض السكر. " +
        "لو أي حالة من دول تنطبق عليك، راجع طبيبك قبل ما تبدأ."

/** Resolved start parameters: a chosen stored protocol wins; otherwise the hour chips. */
data class FastStartPlan(val protocolId: Long?, val fastHours: Int)

fun resolveFastStart(
    protocols: List<FastProtocolUi>,
    selectedProtocolId: Long?,
    selectedHours: Int
): FastStartPlan {
    val protocol = protocols.firstOrNull { it.id == selectedProtocolId }
    return if (protocol != null) {
        FastStartPlan(protocol.id, protocol.fastHours.toInt().coerceIn(1, 23))
    } else {
        FastStartPlan(null, selectedHours.coerceIn(1, 23))
    }
}
