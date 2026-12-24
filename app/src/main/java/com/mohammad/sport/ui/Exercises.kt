package com.mohammad.sport.ui

import android.content.ContentResolver
import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mohammad.sport.data.OfflineExercise
import com.mohammad.sport.data.OfflineExerciseCatalog
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun ExerciseLibraryScreen(
    onLogWorkout: () -> Unit = {},
    onOpenGym: () -> Unit = {}
) {
    val context = LocalContext.current.applicationContext
    val load by produceState<Result<OfflineExerciseCatalog>?>(null, context) {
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
    val result = load
    when {
        result == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        result.isFailure -> Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            Text("مش قادر أفتح مكتبة التمارين المرفقة.", color = MaterialTheme.colorScheme.error)
        }
        else -> ExerciseLibraryContent(result.getOrThrow(), onLogWorkout, onOpenGym)
    }
}

/** المجموعات الظاهرة تحت شرايط الفلتر: null يعني كل المجموعات، وأي مفتاح تاني يعني مجموعة واحدة. */
internal fun visibleExerciseCategories(categories: Map<String, String>, filter: String?): List<Pair<String, String>> =
    if (filter == null) categories.toList() else categories.toList().filter { it.first == filter }

@Composable
internal fun ExerciseLibraryContent(
    catalog: OfflineExerciseCatalog,
    onLogWorkout: () -> Unit = {},
    onOpenGym: () -> Unit = {}
) {
    var selectedId by rememberSaveable { mutableStateOf<String?>(null) }
    var showCredits by rememberSaveable { mutableStateOf(false) }
    // فلتر مجموعة العضلات: null يعني الكل. الشاشة القديمة كانت فيها الشرايط دي،
    // والمحتوى الحالي كان بيعرض كل المجموعات تحت بعض من غير فلتر.
    var groupFilter by rememberSaveable { mutableStateOf<String?>(null) }
    val selected = catalog.exercises.firstOrNull { it.asset.id == selectedId }
    BackHandler(showCredits || selected != null) {
        if (showCredits) showCredits = false else selectedId = null
    }
    when {
        showCredits -> ExerciseCreditsContent(catalog) { showCredits = false }
        selected != null -> ExerciseDetailContent(selected, catalog.safetyMessage,
            onBack = { selectedId = null }, onCredits = { showCredits = true })
        else -> LazyColumn(
            Modifier.fillMaxSize().padding(16.dp).testTag("exercise-list"),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            item {
                Text("التمارين", style = MaterialTheme.typography.headlineSmall)
                Text("${catalog.exercises.size} فيديو قصير من غير نت", style = MaterialTheme.typography.bodyMedium)
                TextButton(onClick = { showCredits = true }, modifier = Modifier.testTag("exercise-credits-button")) {
                    Text("المصادر والتراخيص")
                }
                Button(onClick = onLogWorkout, modifier = Modifier.testTag("exercise-log-button")) {
                    Text("سجّل تمرين")
                }
                OutlinedButton(onClick = onOpenGym, modifier = Modifier.testTag("exercise-gym-button")) {
                    Text("سجل الجيم بالمجموعات")
                }
            }
            item(key = "group-filter") {
                Row(
                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).testTag("group-filter"),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = groupFilter == null,
                        onClick = { groupFilter = null },
                        label = { Text("الكل") },
                        modifier = Modifier.testTag("group-filter-all")
                    )
                    catalog.categories.forEach { (key, label) ->
                        FilterChip(
                            selected = groupFilter == key,
                            onClick = { groupFilter = key },
                            label = { Text(label) },
                            modifier = Modifier.testTag("group-filter-$key")
                        )
                    }
                }
            }
            visibleExerciseCategories(catalog.categories, groupFilter).forEach { (key, label) ->
                item(key = "category-$key") { Text(label, style = MaterialTheme.typography.titleMedium) }
                items(catalog.exercises.filter { it.asset.category == key }, key = { it.asset.id }) { exercise ->
                    Card(Modifier.fillMaxWidth().testTag("exercise-${exercise.asset.id}")
                        .clickable(role = Role.Button) { selectedId = exercise.asset.id }) {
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

@Composable
private fun ExerciseDetailContent(
    exercise: OfflineExercise,
    safety: String,
    onBack: () -> Unit,
    onCredits: () -> Unit
) {
    LazyColumn(
        Modifier.fillMaxSize().padding(horizontal = 16.dp).testTag("exercise-detail"),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item {
            TextButton(onClick = onBack) { Text("رجوع للتمارين") }
            Text(exercise.asset.name.ar, style = MaterialTheme.typography.headlineSmall)
            Text(exercise.asset.muscles.ar, style = MaterialTheme.typography.bodyMedium)
        }
        item(key = exercise.asset.id) { ExercisePlayer(exercise) }
        item {
            Text("عرض صامت بيتكرر تلقائيًا، من غير نت", style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = onCredits, modifier = Modifier.testTag("exercise-detail-credits")) {
                Text("المصادر والتراخيص")
            }
        }
        items(exercise.asset.steps.size) { i ->
            Text("${i + 1}. ${exercise.asset.steps[i]}", style = MaterialTheme.typography.bodyMedium)
        }
        item {
            Text("غلط شائع: ${exercise.asset.commonMistake}", style = MaterialTheme.typography.bodyMedium)
            Text(safety, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(bottom = 14.dp))
        }
    }
}

internal const val EXERCISE_VIDEO_TAG = "offline-exercise-video-view"

private class ExercisePlayerHandle {
    var view: ExerciseVideoView? = null
    var visible: Boolean = false
        set(value) { field = value; view?.setVisibleForPlayback(value) }
}

@Composable
private fun ExercisePlayer(exercise: OfflineExercise) {
    val owner = LocalLifecycleOwner.current
    val handle = remember(exercise.resourceId) { ExercisePlayerHandle() }
    var error by remember(exercise.resourceId) { mutableStateOf(false) }
    DisposableEffect(owner, handle) {
        val lifecycle = owner.lifecycle
        val observer = LifecycleEventObserver { _, _ ->
            handle.visible = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        }
        lifecycle.addObserver(observer)
        handle.visible = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        onDispose {
            lifecycle.removeObserver(observer)
            handle.visible = false
            handle.view?.stopPlayback()
            handle.view = null
        }
    }
    Box(Modifier.fillMaxWidth().height(288.dp).background(Color.Black), contentAlignment = Alignment.Center) {
        AndroidView(
            modifier = Modifier.fillMaxSize().testTag("exercise-video"),
            factory = { context ->
                ExerciseVideoView(context).also { native ->
                    native.contentDescription = exercise.asset.name.ar
                    handle.view = native
                    native.setVisibleForPlayback(handle.visible)
                    native.bind(exercise.resourceId) { error = true }
                }
            }
        )
        if (error) Text("مش قادر أشغّل الفيديو ده.", color = Color.White)
    }
}

internal class ExerciseVideoView(context: Context) : VideoView(context) {
    internal var hasRenderedFrame = false
        private set
    internal var loopingEnabled = false
        private set
    internal var muted = false
        private set
    private var prepared = false
    private var visibleForPlayback = false

    init {
        tag = EXERCISE_VIDEO_TAG
        setAudioFocusRequest(AudioManager.AUDIOFOCUS_NONE)
    }

    fun bind(resourceId: Int, onError: () -> Unit) {
        setOnPreparedListener { player ->
            player.isLooping = true
            player.setVolume(0f, 0f)
            loopingEnabled = player.isLooping
            muted = true
            prepared = true
            if (visibleForPlayback) start()
        }
        setOnInfoListener { _, what, _ ->
            if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) hasRenderedFrame = true
            false
        }
        setOnErrorListener { _, _, _ ->
            prepared = false
            onError()
            true
        }
        val uri = Uri.Builder().scheme(ContentResolver.SCHEME_ANDROID_RESOURCE)
            .authority(context.packageName).appendPath(resourceId.toString()).build()
        setVideoURI(uri)
    }

    fun setVisibleForPlayback(value: Boolean) {
        visibleForPlayback = value
        if (prepared) {
            if (value) start() else if (isPlaying) pause()
        }
    }
}

private data class FoodCredit(val name: String, val terms: String, val url: String)
private val bundledFoodCredits = listOf(
    FoodCredit("USDA FoodData Central SR Legacy", "بيانات \u2066USDA: CC0 1.0\u2069.", "https://fdc.nal.usda.gov/download-datasets/"),
    FoodCredit("Open Food Facts", "قاعدة البيانات: \u2066ODbL 1.0\u2069. البيانات الفردية: \u2066DbCL 1.0\u2069.", "https://world.openfoodfacts.org/terms-of-use"),
    FoodCredit("\u2066FAO / USDA Near East Tables\u2069", "شروط \u2066FAO\u2069: استخدام شخصي غير تجاري.", "https://www.fao.org/contact-us/terms/en/"),
    FoodCredit("\u2066UK CoFID 2021\u2069", "\u2066Open Government Licence (OGL).\u2069", "https://www.gov.uk/government/publications/composition-of-foods-integrated-dataset-cofid")
)

@Composable
internal fun ExerciseCreditsContent(catalog: OfflineExerciseCatalog, onBack: () -> Unit) {
    val credits = catalog.exercises.groupBy { it.asset.credit.licenseId }
    LazyColumn(
        Modifier.fillMaxSize().padding(16.dp).testTag("exercise-credits"),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Button(onClick = onBack, modifier = Modifier.testTag("exercise-credits-back")) { Text("رجوع") }
            Text("المصادر والتراخيص", style = MaterialTheme.typography.headlineSmall)
            Text("المعلومات دي متاحة من غير نت.", style = MaterialTheme.typography.bodySmall)
        }
        item {
            Text("فيديوهات wger: CC BY-SA 4.0 (${credits["CC-BY-SA-4.0"].orEmpty().size})",
                style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("credits-wger"))
            Text("رسوم أصلية: CC0 1.0 (${credits["CC0-1.0"].orEmpty().size})",
                style = MaterialTheme.typography.titleMedium, modifier = Modifier.testTag("credits-cc0"))
        }
        item { Text("مصادر قاعدة الأكل", style = MaterialTheme.typography.titleMedium) }
        items(bundledFoodCredits, key = { it.name }) { source ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text(source.name, style = MaterialTheme.typography.titleSmall)
                    Text(source.terms, style = MaterialTheme.typography.bodySmall)
                    SelectionContainer { Text(source.url, style = MaterialTheme.typography.bodySmall) }
                }
            }
        }
        item { Text("إسناد كل فيديو", style = MaterialTheme.typography.titleMedium) }
        items(catalog.exercises, key = { it.asset.id }) { exercise ->
            val credit = exercise.asset.credit
            Card(Modifier.fillMaxWidth().testTag("exercise-credit-${exercise.asset.id}")) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(exercise.asset.name.ar, style = MaterialTheme.typography.titleSmall)
                    Text(credit.titleEn, style = MaterialTheme.typography.bodySmall)
                    Text("${credit.author} | ${credit.publisher}", style = MaterialTheme.typography.bodySmall)
                    credit.changesAr?.let { Text("التعديلات: $it", style = MaterialTheme.typography.bodySmall) }
                    SelectionContainer {
                        Column {
                            Text("${credit.licenseId}: ${credit.licenseUrl}", style = MaterialTheme.typography.bodySmall)
                            credit.sourceUrl?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                            credit.metadataUrl?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                        }
                    }
                }
            }
        }
    }
}
