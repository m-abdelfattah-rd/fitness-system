package com.mohammad.sport.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun ProgressScreen(vm: AppViewModel) {
    val selectedDate by vm.selectedActivityDate.collectAsStateWithLifecycle()
    val wellness by vm.selectedDailyWellness.collectAsStateWithLifecycle()
    val activityDays by vm.activityDays.collectAsStateWithLifecycle()
    val note by vm.activityNote.collectAsStateWithLifecycle()
    var sleepHours by rememberSaveable { mutableStateOf("") }
    var walkingMinutes by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(selectedDate, wellness?.updatedAt) {
        sleepHours = wellness?.sleepMinutes?.let { formatHoursArabic(it) }.orEmpty()
        walkingMinutes = wellness?.walkMinutes?.toString()?.toArabicIndicText().orEmpty()
        error = null
    }

    val validSleepMinutes = parseRecipeDecimal(sleepHours)?.takeIf {
        it.isFinite() && it > 0.0 && it <= 24.0
    }?.let { (it * 60.0).roundToInt() }?.takeIf { it in 1..(24 * 60) }
    val validWalkingMinutes = parseRecipeDecimal(walkingMinutes)?.takeIf {
        it.isFinite() && it % 1.0 == 0.0 && it in 1.0..1440.0
    }?.toInt()

    val firstDay = selectedDate.withDayOfMonth(1)
    val leadingCells = (firstDay.dayOfWeek.value + 1) % 7
    val calendarCells = remember(firstDay, activityDays) {
        List(leadingCells) { null } + activityDays.map { it.date }
    }
    val daysByDate = remember(activityDays) { activityDays.associateBy { it.date } }
    val dayLabels = listOf("س", "ح", "ن", "ث", "ر", "خ", "ج")

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text("النوم والمشي والإنجازات", style = MaterialTheme.typography.headlineSmall)
        wellness?.steps?.let { steps ->
            Text(
                "خطوات الساعة اليوم: ${steps.toString().toArabicIndicText()}",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.testTag("progress-watch-steps")
            )
        }
        Text(
            "سجّل مددك يدويًا. التقويم يوضح الأيام التي سجّلت فيها أكلًا أو مياهًا أو صيامًا أو جيمًا أو نومًا أو مشيًا.",
            fontSize = 12.sp
        )
        Text(
            selectedDate.format(DateTimeFormatter.ofPattern("d MMMM", Locale("ar", "EG"))),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.testTag("progress-selected-date")
        )
        OutlinedTextField(
            value = sleepHours,
            onValueChange = { sleepHours = it },
            label = { Text("مدة النوم بالساعات") },
            supportingText = {
                Text(
                    validSleepMinutes?.let { "ستُحفظ كـ ${it.toString().toArabicIndicText()} دقيقة." }
                        ?: "اكتب قيمة مؤكدة بين ١ و٢٤ ساعة."
                )
            },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
            modifier = Modifier.fillMaxWidth().testTag("progress-sleep-hours")
        )
        Button(
            onClick = {
                val minutes = validSleepMinutes
                if (minutes == null) {
                    error = "اكتب مدة نوم صحيحة قبل الحفظ."
                } else {
                    scope.launch {
                        try {
                            vm.recordSleep(selectedDate, minutes)
                            error = null
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (failure: Exception) {
                            error = "ما قدرناش نحفظ مدة النوم."
                        }
                    }
                }
            },
            enabled = validSleepMinutes != null,
            modifier = Modifier.fillMaxWidth().testTag("progress-save-sleep")
        ) { Text("احفظ النوم") }
        OutlinedTextField(
            value = walkingMinutes,
            onValueChange = { walkingMinutes = it },
            label = { Text("مدة المشي بالدقائق") },
            supportingText = { Text("اكتب قيمة مؤكدة بين ١ و١٤٤٠ دقيقة.") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.fillMaxWidth().testTag("progress-walking-minutes")
        )
        Button(
            onClick = {
                val minutes = validWalkingMinutes
                if (minutes == null) {
                    error = "اكتب مدة مشي صحيحة قبل الحفظ."
                } else {
                    scope.launch {
                        try {
                            vm.recordWalking(selectedDate, minutes)
                            error = null
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (failure: Exception) {
                            error = "ما قدرناش نحفظ مدة المشي."
                        }
                    }
                }
            },
            enabled = validWalkingMinutes != null,
            modifier = Modifier.fillMaxWidth().testTag("progress-save-walking")
        ) { Text("احفظ المشي") }
        Text("تقويم الشهر الحالي", style = MaterialTheme.typography.titleMedium)
        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.fillMaxWidth().height(360.dp).testTag("progress-calendar"),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            items(dayLabels.size) { index ->
                Text(dayLabels[index], fontSize = 11.sp)
            }
            items(calendarCells.size) { index ->
                val date = calendarCells[index]
                if (date == null) {
                    Spacer(Modifier.height(44.dp))
                } else {
                    val day = daysByDate[date]
                    val selected = date == selectedDate
                    Card(
                        onClick = { vm.selectActivityDate(date) },
                        enabled = date <= LocalDate.now(),
                        modifier = Modifier.fillMaxWidth().height(44.dp).testTag("progress-day-${date.dayOfMonth}")
                    ) {
                        Column(
                            Modifier.fillMaxSize().padding(3.dp),
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                date.dayOfMonth.toString().toArabicIndicText(),
                                style = if (selected) MaterialTheme.typography.labelLarge
                                    else MaterialTheme.typography.labelSmall
                            )
                            Text(
                                "${(day?.activities?.size ?: 0).toString().toArabicIndicText()}/٦",
                                fontSize = 9.sp,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
        val selectedActivities = daysByDate[selectedDate]?.activities.orEmpty()
        Text(
            if (selectedActivities.isEmpty()) "مفيش نشاط مسجل لليوم ده."
            else "المسجل: ${selectedActivities.joinToString("، ")}",
            fontSize = 12.sp,
            modifier = Modifier.testTag("progress-day-activities")
        )
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        note?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp) }
    }
}

private fun formatHoursArabic(minutes: Int): String =
    (minutes / 60.0).toString().removeSuffix(".0").replace(".", "٫").toArabicIndicText()

private fun String.toArabicIndicText(): String = map { char ->
    when (char) {
        in '0'..'9' -> ('٠'.code + (char.code - '0'.code)).toChar()
        '.' -> '٫'
        else -> char
    }
}.joinToString("")
