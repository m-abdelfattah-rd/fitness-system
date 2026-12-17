package com.mohammad.sport.data

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
internal data class ExerciseText(val ar: String, val en: String)

@Serializable
internal data class ExerciseMedia(
    val path: String,
    @SerialName("duration_seconds") val durationSeconds: Double,
    @SerialName("content_type") val contentType: String,
    val audio: Boolean,
    val bytes: Int,
    val sha256: String
)

@Serializable
internal data class ExerciseCredit(
    @SerialName("title_en") val titleEn: String,
    val publisher: String,
    val author: String,
    @SerialName("license_id") val licenseId: String,
    @SerialName("license_url") val licenseUrl: String,
    @SerialName("asset_source_url") val sourceUrl: String? = null,
    @SerialName("asset_metadata_url") val metadataUrl: String? = null,
    @SerialName("changes_ar") val changesAr: String? = null
)

@Serializable
internal data class ExerciseAsset(
    val id: String,
    val name: ExerciseText,
    val category: String,
    @SerialName("target_muscles") val muscles: ExerciseText,
    @SerialName("steps_ar") val steps: List<String>,
    @SerialName("common_mistake_ar") val commonMistake: String,
    val video: ExerciseMedia,
    @SerialName("media_attribution") val credit: ExerciseCredit
)

internal data class OfflineExercise(val asset: ExerciseAsset, val resourceId: Int)

@Serializable
private data class ExercisePack(
    @SerialName("schema_version") val schemaVersion: Int,
    @SerialName("pack_version") val version: String,
    @SerialName("exercise_count") val count: Int,
    @SerialName("video_total_bytes") val videoBytes: Long,
    @SerialName("categories_ar") val categories: Map<String, String>,
    val safety: ExerciseText,
    val exercises: List<ExerciseAsset>
)

internal data class OfflineExerciseCatalog(
    val version: String,
    val categories: Map<String, String>,
    val safetyMessage: String,
    val exercises: List<OfflineExercise>
) {
    companion object {
        private val decoder = Json { ignoreUnknownKeys = true }
        private val validId = Regex("[a-z0-9]+(?:-[a-z0-9]+)*")
        private val validHash = Regex("[a-f0-9]{64}")

        fun load(context: Context): OfflineExerciseCatalog {
            val text = context.assets.open("offline-exercises.json").bufferedReader().use { it.readText() }
            val pack = decoder.decodeFromString<ExercisePack>(text)
            require(pack.schemaVersion == 1 && pack.count == 28 && pack.count == pack.exercises.size)
            require(pack.version.isNotBlank() && pack.safety.ar.isNotBlank())
            require(pack.exercises.distinctBy { it.id }.size == pack.count)
            require(pack.exercises.sumOf { it.video.bytes.toLong() } == pack.videoBytes)
            val exercises = pack.exercises.map { row ->
                require(validId.matches(row.id) && row.category in pack.categories)
                require(row.video.path == "videos/${row.id}.mp4" && !row.video.audio)
                require(row.video.contentType == "video/mp4" && row.video.bytes > 0 && row.video.durationSeconds > 0)
                require(validHash.matches(row.video.sha256) && row.credit.author.isNotBlank())
                require(row.credit.licenseId in setOf("CC-BY-SA-4.0", "CC0-1.0"))
                val key = "exercise_" + row.id.replace('-', '_')
                val resourceId = context.resources.getIdentifier(key, "raw", context.packageName)
                require(resourceId != 0) { "Missing bundled exercise video: $key" }
                OfflineExercise(row, resourceId)
            }
            return OfflineExerciseCatalog(pack.version, pack.categories, pack.safety.ar, exercises)
        }
    }
}
