package com.mohammad.sport.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.mohammad.sport.data.OfflineExerciseCatalog
import com.mohammad.sport.domain.ExerciseCalories
import com.mohammad.sport.ui.AppViewModel
import com.mohammad.sport.ui.toDoubleOrNullAr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * شرط الحفظ الوحيد: تمرين مختار ومدة موجبة. أي حاجة تانية الشاشة مش هتحاول تحزرها،
 * والمدة اللي فوق ٦٠٠ دقيقة مش تمرين، فهي مرفوضة زي المدة الفاضية.
 */
internal fun canSaveWorkout(minutesText: String, exerciseId: String?): Boolean {
    val minutes = minutesText.trim().toDoubleOrNullAr() ?: return false
    return exerciseId != null && minutes > 0.0 && minutes <= 600.0
}

/**
 * زرار مقفول لوحده مش تفسير: أي نص في خانة المدة مش رقم بيطلع رسالة ظاهرة تحته.
 * الخانة الفاضية مش خطأ — دي مجرد إنه لسه ما كتبش.
 */
internal fun workoutMinutesNote(minutesText: String): String? = when {
    minutesText.isBlank() -> null
    minutesText.trim().toDoubleOrNullAr() == null -> "اكتب المدة بأرقام، مثال: 45 أو ٤٥"
    else -> null
}

/** تسجيل تمرين من المكتبة: اختيار التمرين، الشدة، والمدة بالدقايق. */
@Composable
fun LogWorkoutScreen(vm: AppViewModel, onDone: () -> Unit) {
    val context = LocalContext.current.applicationContext
    val catalog by produceState<Result<OfflineExerciseCatalog>?>(null, context) {
        value = withContext(Dispatchers.IO) {
            try {
                Result.success(OfflineExerciseCatalog.load(context))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var level by rememberSaveable { mutableStateOf(ExerciseCalories.Level.INTERMEDIATE) }
    var minutesText by rememberSaveable { mutableStateOf("") }
    var saving by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    val loaded = catalog
    when {
        loaded == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        loaded.isFailure -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text("مش قادر أفتح مكتبة التمارين المرفقة.", color = MaterialTheme.colorScheme.error)
        }
        else -> {
            val exercises = loaded.getOrThrow().exercises
            val selected = exercises.firstOrNull { it.asset.id == selectedId }
            Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("سجّل تمرين", style = MaterialTheme.typography.headlineSmall)
                TextButton(onClick = onDone, modifier = Modifier.testTag("log-workout-back")) {
                    Text("رجوع للتمارين")
                }
                OutlinedTextField(
                    value = minutesText,
                    onValueChange = { minutesText = it },
                    label = { Text("المدة بالدقايق") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("log-workout-minutes")
                )
                val minutesNote = workoutMinutesNote(minutesText)
                if (minutesNote != null) {
                    Text(
                        minutesNote,
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.testTag("log-workout-minutes-error")
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ExerciseCalories.Level.values().forEach { l ->
                        FilterChip(
                            selected = level == l,
                            onClick = { level = l },
                            label = { Text(levelLabel(l)) },
                            modifier = Modifier.testTag("log-workout-level-${l.name.lowercase()}")
                        )
                    }
                }
                Button(
                    onClick = {
                        val ex = selected ?: return@Button
                        val minutes = minutesText.trim().toDoubleOrNullAr() ?: return@Button
                        saving = true
                        scope.launch {
                            vm.logWorkout(ex.asset.id, ex.asset.category, level, minutes)
                            saving = false
                            onDone()
                        }
                    },
                    enabled = !saving && canSaveWorkout(minutesText, selectedId),
                    modifier = Modifier.fillMaxWidth().testTag("log-workout-save")
                ) {
                    Text(if (saving) "بيتحفظ…" else "احفظ التمرين")
                }
                LazyColumn(Modifier.fillMaxSize().testTag("log-workout-list"), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(exercises, key = { it.asset.id }) { exercise ->
                        Card(
                            Modifier.fillMaxWidth().testTag("log-workout-exercise-${exercise.asset.id}")
                                .clickable(role = Role.Button) { selectedId = exercise.asset.id }
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(exercise.asset.name.ar, style = MaterialTheme.typography.titleSmall)
                                Text(exercise.asset.muscles.ar, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun levelLabel(level: ExerciseCalories.Level): String = when (level) {
    ExerciseCalories.Level.BEGINNER -> "مبتدئ"
    ExerciseCalories.Level.INTERMEDIATE -> "متوسط"
    ExerciseCalories.Level.EXPERT -> "متقدم"
}
