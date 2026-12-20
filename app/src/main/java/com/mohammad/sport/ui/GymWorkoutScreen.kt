package com.mohammad.sport.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.mohammad.sport.data.repo.WorkoutSessionDetailsUi
import com.mohammad.sport.domain.parseLocalizedDecimal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun GymWorkoutScreen(vm: AppViewModel, onBack: () -> Unit) {
    var active by remember { mutableStateOf<WorkoutSessionDetailsUi?>(null) }
    var history by remember { mutableStateOf<List<WorkoutSessionDetailsUi>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    var sessionName by rememberSaveable { mutableStateOf("") }
    var exerciseName by rememberSaveable { mutableStateOf("") }
    var repsText by rememberSaveable { mutableStateOf("") }
    var weightText by rememberSaveable { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun reload() {
        loading = true
        try {
            active = vm.activeWorkout()
            history = vm.workoutHistory()
            error = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            error = "تعذّر تحميل سجل الجيم."
        } finally {
            loading = false
        }
    }

    LaunchedEffect(vm) { reload() }
    BackHandler(onBack = onBack)
    val reps = parseLocalizedDecimal(repsText)?.takeIf {
        it.isFinite() && it % 1.0 == 0.0 && it in 1.0..1000.0
    }?.toInt()
    val weight = parseLocalizedDecimal(weightText)?.takeIf { it.isFinite() && it >= 0.0 }
    val progress = remember(history) {
        history.flatMap { it.sets }
            .groupBy { it.exerciseName }
            .map { (name, sets) ->
                val best = sets.maxByOrNull { it.weightKg }
                name to (sets.size to best)
            }
            .sortedBy { it.first }
    }

    LazyColumn(
        Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            TextButton(onClick = onBack) { Text("رجوع للتمارين") }
            Text("سجل الجيم", style = MaterialTheme.typography.headlineSmall)
            Text("سجّل كل مجموعة بوزنها وعدّاتها، وشوف أعلى أوزانك من سجلّك المحلي.", fontSize = 12.sp)
        }
        if (loading) {
            item { Text("بنحمّل سجل الجيم...") }
        } else if (active == null) {
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ابدأ تمرين جديد", style = MaterialTheme.typography.titleMedium)
                        OutlinedTextField(
                            value = sessionName,
                            onValueChange = { sessionName = it },
                            label = { Text("اسم التمرين أو البرنامج") },
                            modifier = Modifier.fillMaxWidth().testTag("gym-session-name")
                        )
                        Button(
                            onClick = {
                                if (busy) return@Button
                                busy = true
                                scope.launch {
                                    try {
                                        vm.startWorkout(sessionName.trim(), System.currentTimeMillis())
                                        sessionName = ""
                                        message = "بدأ التمرين واتحفظ على الجهاز."
                                        reload()
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (failure: Exception) {
                                        error = "ما قدرناش نبدأ التمرين. راجع الاسم أو أنهِ الجلسة المفتوحة."
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                            enabled = !busy && sessionName.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().testTag("gym-start")
                        ) { Text("ابدأ التمرين") }
                    }
                }
            }
        } else {
            val current = requireNotNull(active)
            item {
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(current.name, style = MaterialTheme.typography.titleMedium)
                        Text("بدأ ${formatWorkoutTime(current.startedAt)} · ${current.sets.size.toArabicIndic()} مجموعة")
                        OutlinedTextField(
                            value = exerciseName,
                            onValueChange = { exerciseName = it },
                            label = { Text("اسم التمرين") },
                            modifier = Modifier.fillMaxWidth().testTag("gym-exercise-name")
                        )
                        OutlinedTextField(
                            value = repsText,
                            onValueChange = { repsText = it },
                            label = { Text("عدد العدّات") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth().testTag("gym-reps")
                        )
                        OutlinedTextField(
                            value = weightText,
                            onValueChange = { weightText = it },
                            label = { Text("الوزن بالكيلوجرام (0 لتمرين وزن الجسم)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.fillMaxWidth().testTag("gym-weight")
                        )
                        if (exerciseName.isNotBlank()) {
                            val nextSet = current.sets.count { it.exerciseName == exerciseName.trim() } + 1
                            Text("رقم المجموعة التالية: ${nextSet.toArabicIndic()}", fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                val count = reps
                                val loadKg = weight
                                if (count == null || loadKg == null || exerciseName.isBlank()) {
                                    error = "اكتب اسم التمرين والعدّات والوزن بوضوح."
                                } else if (!busy) {
                                    busy = true
                                    scope.launch {
                                        try {
                                            vm.addWorkoutSet(
                                                current.id,
                                                exerciseName.trim(),
                                                count,
                                                loadKg,
                                                System.currentTimeMillis()
                                            )
                                            repsText = ""
                                            weightText = ""
                                            error = null
                                            message = "المجموعة اتحفظت."
                                            reload()
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (failure: Exception) {
                                            error = "ما قدرناش نحفظ المجموعة. راجع القيم وحاول تاني."
                                        } finally {
                                            busy = false
                                        }
                                    }
                                }
                            },
                            enabled = !busy && exerciseName.isNotBlank() && reps != null && weight != null,
                            modifier = Modifier.fillMaxWidth().testTag("gym-add-set")
                        ) { Text("سجّل المجموعة") }
                        OutlinedButton(
                            onClick = {
                                if (busy) return@OutlinedButton
                                busy = true
                                scope.launch {
                                    try {
                                        vm.finishWorkout(current.id, System.currentTimeMillis())
                                        message = "التمرين اتحفظ في السجل."
                                        reload()
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (failure: Exception) {
                                        error = "ما قدرناش ننهي التمرين."
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                            enabled = !busy,
                            modifier = Modifier.fillMaxWidth().testTag("gym-finish")
                        ) { Text("إنهاء التمرين") }
                    }
                }
            }
            item { Text("مجموعات الجلسة", style = MaterialTheme.typography.titleMedium) }
            if (current.sets.isEmpty()) item { Text("لسه ما اتسجلتش مجموعات.") }
            items(current.sets, key = { it.id }) { set ->
                Text(
                    "${set.exerciseName} · مجموعة ${set.setNumber.toArabicIndic()} · " +
                        "${set.reps.toArabicIndic()} عدّات · ${set.weightKg.displayArabic()} كجم"
                )
            }
        }
        error?.let { item { Text(it, color = MaterialTheme.colorScheme.error, fontSize = 13.sp) } }
        message?.let { item { Text(it, color = MaterialTheme.colorScheme.primary, fontSize = 13.sp) } }

        item { Text("تحليل التمارين", style = MaterialTheme.typography.titleMedium) }
        if (progress.isEmpty()) item { Text("هيظهر تحليل الأوزان بعد تسجيل أول مجموعة.") }
        items(progress, key = { it.first }) { (name, summary) ->
            val (setCount, best) = summary
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(name, style = MaterialTheme.typography.titleSmall)
                    Text("إجمالي المجموعات: ${setCount.toArabicIndic()}")
                    if (best != null) {
                        Text(
                            "أعلى وزن مسجّل: ${best.weightKg.displayArabic()} كجم · " +
                                "${best.reps.toArabicIndic()} عدّات"
                        )
                    }
                }
            }
        }
        item { Text("الجلسات السابقة", style = MaterialTheme.typography.titleMedium) }
        val completed = history.filter { it.status != "active" }
        if (completed.isEmpty()) item { Text("مفيش جلسات سابقة لسه.") }
        items(completed, key = { it.id }) { session ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                    Text(session.name, style = MaterialTheme.typography.titleSmall)
                    Text("${formatWorkoutTime(session.startedAt)} · ${session.sets.size.toArabicIndic()} مجموعة")
                    session.sets.forEach { set ->
                        Text(
                            "${set.exerciseName} · ${set.reps.toArabicIndic()} عدّات · " +
                                "${set.weightKg.displayArabic()} كجم",
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

private fun formatWorkoutTime(timestamp: Long): String =
    Instant.ofEpochMilli(timestamp)
        .atZone(ZoneId.systemDefault())
        .format(DateTimeFormatter.ofPattern("yyyy/MM/dd HH:mm", Locale.ROOT))
        .toArabicIndic()

private fun Double.displayArabic(): String = toString().removeSuffix(".0").toArabicIndic()

private fun Int.toArabicIndic(): String = toString().toArabicIndic()

private fun String.toArabicIndic(): String = map { char ->
    if (char in '0'..'9') ('٠'.code + (char.code - '0'.code)).toChar() else char
}.joinToString("")
