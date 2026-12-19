package com.mohammad.sport.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mohammad.sport.R
import com.mohammad.sport.domain.Assistant
import com.mohammad.sport.domain.AssistantSnapshot
import com.mohammad.sport.domain.AssistantTopic
import com.mohammad.sport.domain.LaptopModel

private fun resId(key: String): Int = when (key) {
    "assistant_no_food" -> R.string.assistant_no_food
    "assistant_calories_no_target" -> R.string.assistant_calories_no_target
    "assistant_calories_left" -> R.string.assistant_calories_left
    "assistant_calories_over" -> R.string.assistant_calories_over
    "assistant_macros" -> R.string.assistant_macros
    "assistant_no_water" -> R.string.assistant_no_water
    "assistant_water_no_goal" -> R.string.assistant_water_no_goal
    "assistant_water" -> R.string.assistant_water
    "assistant_no_weight" -> R.string.assistant_no_weight
    "assistant_weight_one" -> R.string.assistant_weight_one
    "assistant_weight_down" -> R.string.assistant_weight_down
    "assistant_weight_up" -> R.string.assistant_weight_up
    "assistant_weight_same" -> R.string.assistant_weight_same
    "assistant_no_workout" -> R.string.assistant_no_workout
    "assistant_workout" -> R.string.assistant_workout
    "assistant_summary" -> R.string.assistant_summary
    else -> R.string.assistant_unknown
}

/** Rules-based, own-data only. No network, no API key. Model optional. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AssistantScreen(snapshot: AssistantSnapshot, laptopModel: LaptopModel? = null) {
    val context = LocalContext.current
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf<String?>(null) }
    fun ask(topic: AssistantTopic, prompt: String) {
        val (key, args) = Assistant.answer(topic, snapshot)
        var text = context.getString(resId(key), *args.toTypedArray())
        if (key.startsWith("assistant_calories_") && args.lastOrNull() == "1")
            text += "\n" + context.getString(R.string.assistant_incomplete)
        val burned = args.getOrNull(3)?.toIntOrNull() ?: 0
        if (key.startsWith("assistant_calories_") && burned > 0)
            text += "\n" + context.getString(R.string.assistant_calories_burned, burned.toString())
        answer = Assistant.withOptionalModel(text, laptopModel, prompt)
    }
    val chips = listOf(
        AssistantTopic.CALORIES to R.string.assistant_q_calories,
        AssistantTopic.MACROS to R.string.assistant_q_macros,
        AssistantTopic.WATER to R.string.assistant_q_water,
        AssistantTopic.WEIGHT to R.string.assistant_q_weight,
        AssistantTopic.WORKOUT to R.string.assistant_q_workout,
        AssistantTopic.SUMMARY to R.string.assistant_q_summary
    )
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.assistant_title), style = MaterialTheme.typography.headlineSmall)
        // الشرائح بتلتف على سطرين بدل ما تتخبى بره الشاشة — كل الأسئلة ظاهرة.
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            chips.forEach { (topic, label) ->
                AssistChip(onClick = { ask(topic, context.getString(label)) },
                    label = { Text(stringResource(label)) })
            }
        }
        OutlinedTextField(question, { question = it }, Modifier.fillMaxWidth(),
            label = { Text(stringResource(R.string.assistant_hint)) }, singleLine = true)
        Button(onClick = { ask(Assistant.topicOf(question), question) }) {
            Text(stringResource(R.string.assistant_ask))
        }
        answer?.let { Card(Modifier.fillMaxWidth()) { Text(it, Modifier.padding(16.dp)) } }
    }
}
