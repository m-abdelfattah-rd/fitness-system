package com.mohammad.sport.data

import androidx.room.withTransaction
import com.mohammad.sport.domain.ArabicText
import java.security.MessageDigest
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal object FoodDatasetUpgrade {
    const val V2_SOURCE = "SEED_V2"
    private const val LEGACY_DEPRECATED = "SEED_LEGACY_DEPRECATED"
    private const val V2_DEPRECATED = "SEED_V2_DEPRECATED"
    private const val NUTRITION_SNAPSHOT = "SEED_NUTRITION_SNAPSHOT"
    private val matcherValues = Json { encodeDefaults = true }

    fun isDeprecated(row: FoodEntity): Boolean = row.source in setOf(LEGACY_DEPRECATED, V2_DEPRECATED, NUTRITION_SNAPSHOT)

    suspend fun install(db: AppDb, originalSeed: List<FoodEntity>, catalog: FoodCatalog) = db.withTransaction {
        val state = db.foodDatasetDao().get()
        if (state?.version == catalog.version) return@withTransaction
        val dao = db.foodDao()
        val current = dao.all().associateBy(FoodEntity::id)
        val original = originalSeed.associateBy(FoodEntity::id)
        val next = catalog.foods.associateBy(FoodEntity::id)
        val previousDigests = state?.let { matcherValues.decodeFromString<Map<String, String>>(it.sourceDigestsJson) }.orEmpty()
        val pending = state?.needsReviewIds.orEmpty().toMutableSet()
        val matched = mutableMapOf<String, MutableSet<String>>()
        for (row in catalog.foods) {
            for (name in listOfNotNull(row.nameAr, row.nameEn) + row.aliasesAr) {
                val normalized = ArabicText.normalize(name)
                if (normalized.isNotBlank()) matched.getOrPut(normalized, ::mutableSetOf).add(row.id)
            }
        }

        // Preserve private edits and the referenced values before updating catalog rows.
        val installable = mutableSetOf<String>()
        val newDigests = mutableMapOf<String, String>()
        for (row in catalog.foods) {
            val old = current[row.id]
            if (old == null) {
                dao.insertIfAbsent(listOf(row))
            } else if (previousDigests[row.id] == digest(old)) {
                if (old != row) {
                    if (!sameNutrition(old, row)) {
                        val snapshotId = snapshot(dao, old)
                        db.mealDao().pinNutrition(old.id, snapshotId)
                    }
                    dao.insertAll(listOf(row))
                }
            } else if (old != row) {
                pending.add(old.id)
                continue
            }
            installable.add(row.id)
            newDigests[row.id] = digest(row)
        }

        for (old in current.values) {
            if (old.source == "SEED") {
                val baseline = original[old.id]
                if (baseline == null || !sameLegacySource(old, baseline)) {
                    pending.add(old.id)
                    continue
                }
                val keys = listOfNotNull(old.nameAr, old.nameEn).map(ArabicText::normalize)
                val candidates = keys.flatMap { matched[it].orEmpty() }.toSet()
                val replacement = candidates.singleOrNull()?.takeIf { id ->
                    val candidate = next.getValue(id)
                    id in installable && (candidate.kind != "branded_label" ||
                        (old.barcode != null && old.barcode == candidate.barcode))
                }
                if (replacement != null) {
                    val snapshotId = snapshot(dao, old)
                    db.mealDao().repointKeepingNutrition(old.id, replacement, snapshotId)
                    dao.insertAll(listOf(old.copy(source = LEGACY_DEPRECATED, sourceLabel = "قاعدة الأكل الأولى")))
                    pending.remove(old.id)
                } else {
                    pending.add(old.id)
                }
            } else if (old.source == V2_SOURCE && old.id !in next && previousDigests[old.id] == digest(old)) {
                dao.insertAll(listOf(old.copy(source = V2_DEPRECATED)))
                pending.add(old.id)
            }
        }
        db.foodDatasetDao().set(FoodDatasetEntity(
            version = catalog.version,
            sourceDigestsJson = matcherValues.encodeToString(newDigests),
            needsReviewIds = pending.sorted()
        ))
    }

    suspend fun snapshot(dao: FoodDao, old: FoodEntity): String {
        val snapshotId = "snapshot:${old.id}:${digest(old)}"
        dao.insertIfAbsent(listOf(old.copy(id = snapshotId, source = NUTRITION_SNAPSHOT)))
        return snapshotId
    }

    // Compare the actual stored values, not just the editable source flag.
    private fun sameLegacySource(a: FoodEntity, b: FoodEntity): Boolean =
        a.nameAr == b.nameAr && a.nameEn == b.nameEn &&
            sameNutrition(a, b) && a.defaultPortionGrams == b.defaultPortionGrams && a.portionLabel == b.portionLabel &&
            a.barcode == b.barcode && a.aliasesAr == b.aliasesAr && a.kind == b.kind && a.sourceNote == b.sourceNote

    private fun sameNutrition(a: FoodEntity, b: FoodEntity): Boolean =
        a.kcal100 == b.kcal100 && a.protein100 == b.protein100 && a.carbs100 == b.carbs100 && a.fat100 == b.fat100

    private fun digest(row: FoodEntity): String {
        val fields = listOf(row.id, row.nameAr, row.nameEn, row.kcal100.toString(), row.protein100.toString(),
            row.carbs100.toString(), row.fat100.toString(), row.defaultPortionGrams?.toString(), row.portionLabel,
            row.source, row.barcode, row.kind, row.sourceNote, row.sourceLabel) + row.aliasesAr
        return MessageDigest.getInstance("SHA-256").digest(matcherValues.encodeToString(fields).toByteArray(Charsets.UTF_8))
            .joinToString("") { (it.toInt() and 255).toString(16).padStart(2, '0') }
    }
}
