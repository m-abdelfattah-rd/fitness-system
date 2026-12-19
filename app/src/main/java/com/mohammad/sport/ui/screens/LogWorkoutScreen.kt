package com.mohammad.sport.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mohammad.sport.data.OfflineExerciseCatalog
import com.mohammad.sport.domain.ExerciseCalories
import com.mohammad.sport.ui.AppViewModel
import com.mohammad.sport.ui.ChoiceRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** تسجيل تمرين: التمرين من المكتبة، المدة، والمستوى. الحرق من جدول MET وبيتخزن مرة واحدة وقت التسجيل. */
@Composable
fun LogWorkoutScreen(vm: AppViewModel, onDone: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val load by produceState<Result<OfflineExerciseCatalog>?>(null, context) {
        value = withContext(Dispatchers.IO) { runCatching { OfflineExerciseCatalog.load(context) } }
    }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var durationText by rememberSaveable { mutableStateOf("") }
    var level by rememberSaveable { mutableStateOf(ExerciseCalories.Level.INTERMEDIATE) }
    val catalog = load?.getOrNull()
    val selected = catalog?.exercises?.firstOrNull { it.asset.id == selectedId }
    val duration = durationText.map { c -> if (c in '٠'..'٩') '0' + (c - '٠') else if (c in '۰'..'۹') '0' + (c - '۰') else c }.joinToString("").replace(',', '.').toDoubleOrNull()
    val canSave = selected != null && duration != null && duration > 0.0
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp).testTag("log-workout-screen"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // RTL: texts are explicitly start-aligned and full-width (no left/right anywhere).
        item { Text("سجّل تمرين", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth()) }
        when {
            load == null -> item { Text("بيحمّل المكتبة…", textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth()) }
            load!!.isFailure -> item { Text("مش قادر أفتح مكتبة التمارين المرفقة.", textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth()) }
            else -> {
                items(catalog!!.exercises, key = { it.asset.id }) { exercise ->
                    Card(modifier = Modifier.fillMaxWidth().testTag("log-exercise-${exercise.asset.id}")
                        .clickable { selectedId = exercise.asset.id }) {
                        Text(exercise.asset.name.ar, Modifier.fillMaxWidth().padding(12.dp), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.Start)
                    }
                }
                item {
                    OutlinedTextField(value = durationText, onValueChange = { durationText = it },
                        label = { Text("المدة بالدقائق") }, modifier = Modifier.fillMaxWidth().testTag("log-duration"))
                }
                item {
                    ChoiceRow("المستوى", listOf("BEGINNER" to "مبتدئ", "INTERMEDIATE" to "متوسط", "EXPERT" to "متقدم"),
                        level.name, { level = ExerciseCalories.Level.valueOf(it) })
                }
                if (selected != null) item {
                    Text("التمرين: ${selected.asset.name.ar} · النوع: ${when (ExerciseCalories.categoryFor(selected.asset.category)) { ExerciseCalories.Category.STRENGTH -> "قوة"; ExerciseCalories.Category.STRETCHING -> "إطالة"; else -> "عام" }}", textAlign = TextAlign.Start, modifier = Modifier.fillMaxWidth())
                }
                item {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = { vm.logWorkout(selected!!.asset.id, selected.asset.category, level, duration!!); onDone() },
                            enabled = canSave, modifier = Modifier.weight(1f).testTag("log-save")) { Text("سجّل") }
                        TextButton(onClick = onDone, modifier = Modifier.weight(1f)) { Text("رجوع") }
                    }
                }
            }
        }
    }
}
