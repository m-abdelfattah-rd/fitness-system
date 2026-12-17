package com.mohammad.sport.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
private data class DatasetJson(
    @SerialName("schema_version") val schemaVersion: Int,
    @SerialName("dataset_version") val datasetVersion: String,
    val count: Int,
    val foods: List<CatalogFood>
)

@Serializable
private data class CatalogFood(
    val id: String,
    @SerialName("name_ar") val nameAr: String,
    @SerialName("name_en") val nameEn: String? = null,
    @SerialName("aliases_ar") val aliasesAr: List<String> = emptyList(),
    val kind: String,
    @SerialName("note_ar") val noteAr: String? = null,
    @SerialName("per_100g") val per100: CatalogValues,
    @SerialName("carb_basis") val carbBasis: String,
    val portion: CatalogPortion,
    @SerialName("nutrition_source") val source: CatalogSource
)

@Serializable
private data class CatalogValues(
    val kcal: Double,
    @SerialName("protein_g") val protein: Double,
    @SerialName("carbs_g") val carbs: Double,
    @SerialName("fat_g") val fat: Double
)

@Serializable
private data class CatalogPortion(val grams: Double, @SerialName("unit_ar") val label: String)

@Serializable
private data class CatalogSource(
    val dataset: String,
    @SerialName("record_id") val recordId: String,
    val url: String,
    val license: String,
    val description: String? = null
)

internal data class FoodCatalog(val version: String, val foods: List<FoodEntity>) {
    companion object {
        private val json = Json { ignoreUnknownKeys = true }

        fun read(text: String): FoodCatalog {
            val catalog = json.decodeFromString<DatasetJson>(text)
            require(catalog.schemaVersion == 1 && catalog.datasetVersion.isNotBlank())
            require(catalog.count == catalog.foods.size && catalog.count == catalog.foods.map { it.id }.toSet().size)
            val rows = catalog.foods.map { x ->
                require(x.id.isNotBlank() && x.nameAr.isNotBlank() && x.source.dataset.isNotBlank())
                require(listOf(x.per100.kcal, x.per100.protein, x.per100.carbs, x.per100.fat).all { it.isFinite() && it >= 0 })
                require(x.portion.grams.isFinite() && x.portion.grams > 0)
                FoodEntity(
                    id = x.id,
                    nameAr = x.nameAr,
                    nameEn = x.nameEn,
                    // Use the energy supplied by the dataset, never a macro-derived substitute.
                    kcal100 = x.per100.kcal,
                    protein100 = x.per100.protein,
                    carbs100 = x.per100.carbs,
                    fat100 = x.per100.fat,
                    defaultPortionGrams = x.portion.grams,
                    portionLabel = x.portion.label,
                    source = FoodDatasetUpgrade.V2_SOURCE,
                    barcode = x.id.takeIf { it.startsWith("off:") }?.substringAfter(':'),
                    aliasesAr = x.aliasesAr.filter(String::isNotBlank).distinct(),
                    kind = x.kind,
                    sourceLabel = x.source.dataset,
                    sourceNote = listOfNotNull(
                        x.noteAr,
                        x.source.description,
                        x.source.recordId,
                        x.source.license,
                        x.carbBasis,
                        x.source.url
                    ).filter(String::isNotBlank).joinToString("\n")
                )
            }
            return FoodCatalog(catalog.datasetVersion, rows)
        }
    }
}
