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
import com.mohammad.sport.domain.OneRmSummary
import com.mohammad.sport.domain.StrengthTrends
import com.mohammad.sport.domain.parseLocalizedDecimal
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
    var oneRm by remember { mutableStateOf<List<OneRmSummary>>(emptyList()) }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(vm) {
        oneRm = try {
            vm.oneRmSummaries()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            emptyList()
        }
    }

    LaunchedEffect(selectedDate, wellness?.updatedAt) {
        sleepHours = wellness?.sleepMinutes?.let { formatHoursArabic(it) }.orEmpty()
        error = null
    }

    val validSleepMinutes = parseLocalizedDecimal(sleepHours)?.takeIf {
        it.isFinite() && it > 0.0 && it <= 24.0
    }?.let { (it * 60.0).roundToInt() }?.takeIf { it in 1..(24 * 60) }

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
        Text("النوم والإنجازات", style = MaterialTheme.typography.headlineSmall)
        Text(
            "سجّل نومك يدويًا. التقويم يوضح الأيام التي سجّلت فيها أكلًا أو مياهًا أو صيامًا أو جيمًا أو نومًا.",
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
                    validSleepMinutes?.let { "ستُحفظ كـ $it دقيقة." }
                        ?: "اكتب قيمة مؤكدة بين 1 و24 ساعة."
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
                                date.dayOfMonth.toString(),
                                style = if (selected) MaterialTheme.typography.labelLarge
                                    else MaterialTheme.typography.labelSmall
                            )
                            Text(
                                "${day?.activities?.size ?: 0}/5",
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
        OneRmCard(oneRm)
        error?.let { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 12.sp) }
        note?.let { Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 12.sp) }
    }
}

/**
 * كارت تقدير 1RM. منفصل عن الشاشة عشان تيست الروبورازي يصوّره بأرقام حقيقية،
 * مش بحالة فاضية بس.
 */
@Composable
internal fun OneRmCard(oneRm: List<OneRmSummary>, modifier: Modifier = Modifier) {
    Card(modifier.fillMaxWidth().testTag("progress-one-rm")) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text("تقدير 1RM", style = MaterialTheme.typography.titleMedium)
            Text(
                "أعلى تقدير من أفضل مجموعة سجّلتها، وآخر جلسة، والاتجاه — من بياناتك المحفوظة.",
                fontSize = 12.sp
            )
            if (oneRm.isEmpty()) {
                Text(
                    "سجّل مجموعات في الجيم عشان يظهر التقدير.",
                    fontSize = 12.sp,
                    modifier = Modifier.testTag("progress-one-rm-empty")
                )
            } else {
                oneRm.forEachIndexed { index, summary ->
                    Text(
                        StrengthTrends.oneRmLine(summary),
                        fontSize = 13.sp,
                        modifier = Modifier.testTag("progress-one-rm-$index")
                    )
                }
            }
        }
    }
}

/** الأرقام بتتعرض لاتينية زي باقي الشاشات، والقارئ بيقبل العربي في الإدخال. */
private fun formatHoursArabic(minutes: Int): String =
    (minutes / 60.0).toString().removeSuffix(".0")
