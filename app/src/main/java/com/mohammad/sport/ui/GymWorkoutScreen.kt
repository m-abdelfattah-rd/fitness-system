package com.mohammad.sport.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohammad.sport.data.repo.GymRepository
import com.mohammad.sport.data.repo.WorkoutSessionDetailsUi
import com.mohammad.sport.domain.parseLocalizedDecimal
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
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
    var programDay by rememberSaveable { mutableStateOf(LocalDate.now().dayOfWeek.value) }
    var programExercises by remember { mutableStateOf<List<String>>(emptyList()) }
    var programExercise by rememberSaveable { mutableStateOf("") }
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
    LaunchedEffect(vm, programDay) {
        programExercises = try {
            vm.workoutProgramDay(programDay).exercises
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (failure: Exception) {
            emptyList()
        }
    }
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
                Card(Modifier.fillMaxWidth().testTag("gym-program-card")) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("برنامج الأسبوع", style = MaterialTheme.typography.titleMedium)
                        Text("اختار اليوم، رتّب تمارينه، وشغّل التمرينة منهم بضغطة.", fontSize = 12.sp)
                        // كل أيام الأسبوع ظاهرة كاملة في صفين، مفيش سكرول ومفيش يوم مقصوص.
                        Column(
                            modifier = Modifier.fillMaxWidth().testTag("gym-program-days"),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf(1..4, 5..7).forEachIndexed { rowIndex, days ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    days.forEach { day ->
                                        ProgramDayChip(
                                            day = day,
                                            selected = day == programDay,
                                            onClick = { programDay = day },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                    // خلية فاضية بنفس العرض في الصف التاني عشان الأعمدة تفضل متراصة.
                                    if (rowIndex == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        if (programExercises.isEmpty()) {
                            Text(
                                "مفيش تمارين محفوظة لليوم ده لسه.",
                                fontSize = 12.sp,
                                modifier = Modifier.testTag("gym-program-empty")
                            )
                        } else {
                            programExercises.forEachIndexed { index, name ->
                                Text(
                                    "${index + 1}. $name",
                                    modifier = Modifier.testTag("gym-program-item-$index")
                                )
                            }
                        }
                        OutlinedTextField(
                            value = programExercise,
                            onValueChange = { programExercise = it },
                            label = { Text("تمرين للبرنامج") },
                            modifier = Modifier.fillMaxWidth().testTag("gym-program-input")
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = {
                                    val name = programExercise.trim()
                                    if (busy || name.isEmpty()) return@OutlinedButton
                                    busy = true
                                    scope.launch {
                                        try {
                                            programExercises = vm.saveWorkoutProgramDay(
                                                programDay,
                                                programExercises + name
                                            ).exercises
                                            programExercise = ""
                                            error = null
                                            message = "التمرين اتضاف لبرنامج اليوم."
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (failure: Exception) {
                                            error = "ما قدرناش نحفظ البرنامج."
                                        } finally {
                                            busy = false
                                        }
                                    }
                                },
                                enabled = !busy && programExercise.isNotBlank(),
                                modifier = Modifier.weight(1f).testTag("gym-program-add")
                            ) { Text("أضف للبرنامج") }
                            OutlinedButton(
                                onClick = {
                                    if (busy) return@OutlinedButton
                                    busy = true
                                    scope.launch {
                                        try {
                                            programExercises =
                                                vm.saveWorkoutProgramDay(programDay, emptyList()).exercises
                                            error = null
                                            message = "اليوم اتمسح من البرنامج."
                                        } catch (cancelled: CancellationException) {
                                            throw cancelled
                                        } catch (failure: Exception) {
                                            error = "ما قدرناش نمسح اليوم."
                                        } finally {
                                            busy = false
                                        }
                                    }
                                },
                                enabled = !busy && programExercises.isNotEmpty(),
                                modifier = Modifier.weight(1f).testTag("gym-program-clear")
                            ) { Text("امسح اليوم") }
                        }
                        Button(
                            onClick = {
                                if (busy || programExercises.isEmpty()) return@Button
                                busy = true
                                scope.launch {
                                    try {
                                        vm.startWorkoutFromProgram(programDay, System.currentTimeMillis())
                                        error = null
                                        message = "بدأت التمرينة من برنامج اليوم."
                                        reload()
                                    } catch (cancelled: CancellationException) {
                                        throw cancelled
                                    } catch (failure: Exception) {
                                        error = "ما قدرناش نبدأ من البرنامج."
                                    } finally {
                                        busy = false
                                    }
                                }
                            },
                            enabled = !busy && programExercises.isNotEmpty(),
                            modifier = Modifier.fillMaxWidth().testTag("gym-program-start")
                        ) { Text("ابدأ من برنامج اليوم") }
                    }
                }
            }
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
                        Text("بدأ ${formatWorkoutTime(current.startedAt)} · ${current.sets.size} مجموعة")
                        if (current.plannedExercises.isNotEmpty()) {
                            Text(
                                "برنامج اليوم: " + current.plannedExercises.joinToString(" ← "),
                                fontSize = 12.sp,
                                modifier = Modifier.testTag("gym-session-plan")
                            )
                        }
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
                            Text("رقم المجموعة التالية: $nextSet", fontSize = 12.sp)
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
                    "${set.exerciseName} · مجموعة ${set.setNumber} · " +
                        "${set.reps} عدّات · ${set.weightKg.toPlainNumber()} كجم"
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
                    Text("إجمالي المجموعات: $setCount")
                    if (best != null) {
                        Text(
                            "أعلى وزن مسجّل: ${best.weightKg.toPlainNumber()} كجم · " +
                                "${best.reps} عدّات"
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
                    Text("${formatWorkoutTime(session.startedAt)} · ${session.sets.size} مجموعة")
                    session.sets.forEach { set ->
                        Text(
                            "${set.exerciseName} · ${set.reps} عدّات · " +
                                "${set.weightKg.toPlainNumber()} كجم",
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

/** الأرقام بتتعرض لاتينية زي باقي الشاشات، والقارئ بيقبل العربي في الإدخال. */
private fun Double.toPlainNumber(): String = toString().removeSuffix(".0")

/** زر يوم واحد في برنامج الأسبوع: اليوم كله ظاهر، والنص بيلف لو المساحة ضاقت. */
@Composable
private fun ProgramDayChip(
    day: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    TextButton(
        onClick = onClick,
        contentPadding = PaddingValues(horizontal = 2.dp, vertical = 4.dp),
        modifier = modifier.testTag("gym-program-day-$day")
    ) {
        Text(
            text = GymRepository.dayName(day),
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
