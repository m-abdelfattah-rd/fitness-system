package com.mohammad.sport.data

import android.database.Cursor
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive

@Serializable
data class ProfileDto(
    val sex: String,
    val birthYear: Int,
    val heightCm: Double,
    val activity: String,
    val goal: String,
    val targetKcalOverride: Int? = null
)

@Serializable
data class FoodDto(
    val id: String,
    val nameAr: String,
    val nameEn: String? = null,
    val kcal100: Double,
    val protein100: Double,
    val carbs100: Double,
    val fat100: Double,
    val defaultPortionGrams: Double? = null,
    val portionLabel: String? = null,
    val source: String = "MANUAL",
    val barcode: String? = null,
    val aliasesAr: List<String> = emptyList(),
    val kind: String = "legacy",
    val sourceNote: String? = null,
    val sourceLabel: String = "إدخال يدوي",
    val copyOfId: String? = null
)

@Serializable
data class MealDto(
    val id: String,
    val dateEpochDay: Long,
    val meal: String,
    val foodId: String,
    val grams: Double,
    val loggedAt: Long,
    val nutritionFoodId: String? = null
)

@Serializable
data class WeightDto(
    val id: String,
    val dateEpochDay: Long,
    val weightKg: Double,
    val bodyFatPct: Double? = null,
    val musclePct: Double? = null,
    val waterPct: Double? = null,
    val boneKg: Double? = null,
    val bmrKcal: Int? = null,
    val source: String = "MANUAL",
    val reportImageUri: String? = null
)

@Serializable
data class BackupFile(
    val schema: Int = 1,
    val app: String = "sport-system",
    val exportedAt: Long = 0L,
    val datasetVersion: String? = null,
    val profile: ProfileDto? = null,
    val foods: List<FoodDto> = emptyList(),
    val meals: List<MealDto> = emptyList(),
    val weights: List<WeightDto> = emptyList(),
    val usualMeal: List<UsualMealItemDto>? = null,
    /** Schema 4: every Room table, raw. FTS virtual tables are exported too and
     * rebuilt by their sync triggers on restore, so their shadow tables are skipped. */
    val tables: List<RawTableDto> = emptyList()
)

@Serializable
data class RawCellDto(val type: String, val value: String? = null, val bytes: List<Int> = emptyList())

@Serializable
data class RawTableDto(
    val name: String,
    val columns: List<String>,
    val rows: List<List<RawCellDto>> = emptyList()
)

object Backup {
    const val backupFormatVersion = 4
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(file: BackupFile): String = json.encodeToString(file)

    fun decode(text: String): BackupFile = json.decodeFromString<BackupFile>(text).also {
        require(it.schema in 1..backupFormatVersion) { "Unsupported backup format" }
        require(it.app == "sport-system") { "Backup belongs to another app: ${it.app}" }
        require(it.tables.isEmpty() || it.schema == backupFormatVersion) {
            "Raw-table backup must declare schema $backupFormatVersion, was ${it.schema}"
        }
    }

    internal suspend fun restore(db: AppDb, text: String, usualMeals: UsualMealStore? = null) {
        val file = decode(text)
        if (file.tables.isEmpty()) validateLegacy(file)
        val replacement = file.usualMeal.takeIf { file.schema >= 3 }
        val previous = if (replacement != null) usualMeals?.backupItems() else null
        var mayHaveWritten = false
        try {
            db.withTransaction {
                if (file.tables.isNotEmpty()) {
                    restoreRawTables(db.openHelper.writableDatabase, file.tables)
                    if (replacement != null && usualMeals != null) {
                        mayHaveWritten = true
                        usualMeals.replaceFromBackup(replacement)
                    }
                    return@withTransaction
                }
                file.profile?.let { db.profileDao().upsert(toProfile(it)) }
                val foodDao = db.foodDao()
                val stored = foodDao.all().associateBy { it.id }
                val incoming = file.foods.map(::toFood).associateBy { it.id }
                require(incoming.size == file.foods.size) { "Duplicate foods in backup" }
                for (food in incoming.values) {
                    val old = stored[food.id]
                    if (old != null && old != food) {
                        require(!food.id.startsWith("snapshot:")) { "Conflicting backup nutrition snapshot" }
                        val pinned = FoodDatasetUpgrade.snapshot(foodDao, old)
                        db.mealDao().pinNutrition(old.id, pinned)
                    }
                }
                foodDao.insertAll(incoming.values.toList())
                file.meals.forEach {
                    val entry = toMeal(it)
                    val nutritionId = entry.nutritionFoodId ?: entry.foodId
                    val nutrition = requireNotNull(incoming[nutritionId] ?: stored[nutritionId]) { "Missing meal nutrition" }
                    val pinned = entry.nutritionFoodId ?: FoodDatasetUpgrade.snapshot(foodDao, nutrition)
                    db.mealDao().insert(entry.copy(nutritionFoodId = pinned))
                }
                file.weights.forEach { db.weightDao().insert(toWeight(it)) }
                if (replacement != null && usualMeals != null) {
                    mayHaveWritten = true
                    usualMeals.replaceFromBackup(replacement)
                }
            }
        } catch (e: Exception) {
            if (mayHaveWritten && previous != null && usualMeals != null) {
                withContext(NonCancellable) {
                    try { usualMeals.write(previous) } catch (rollback: Exception) { e.addSuppressed(rollback) }
                }
            }
            throw e
        }
    }

    fun build(
        now: Long,
        profile: ProfileEntity?,
        foods: List<FoodEntity>,
        meals: List<MealEntryEntity>,
        weights: List<WeightEntryEntity>,
        datasetVersion: String? = null,
        usualMeal: List<UsualMealItemDto>? = null,
        tables: List<RawTableDto> = emptyList()
    ): BackupFile = BackupFile(
        schema = backupFormatVersion,
        exportedAt = now,
        datasetVersion = datasetVersion,
        usualMeal = usualMeal,
        tables = tables,
        profile = profile?.let {
            ProfileDto(it.sex, it.birthYear, it.heightCm, it.activity, it.goal, it.targetKcalOverride)
        },
        foods = foods.map {
            FoodDto(it.id, it.nameAr, it.nameEn, it.kcal100, it.protein100, it.carbs100, it.fat100,
                it.defaultPortionGrams, it.portionLabel, it.source, it.barcode,
                it.aliasesAr, it.kind, it.sourceNote, it.sourceLabel, it.copyOfId)
        },
        meals = meals.map {
            MealDto(it.id, it.dateEpochDay, it.meal, it.foodId, it.grams, it.loggedAt, it.nutritionFoodId)
        },
        weights = weights.map {
            WeightDto(it.id, it.dateEpochDay, it.weightKg, it.bodyFatPct, it.musclePct, it.waterPct,
                it.boneKg, it.bmrKcal, it.source, it.reportImageUri)
        }
    )


    /** All user tables in the database (37 Room entities incl. 2 FTS virtual tables),
     * excluding sqlite/android/room internals and FTS shadow tables. */
    fun exportTables(db: SupportSQLiteDatabase): List<RawTableDto> {
        val names = mutableListOf<Pair<String, Boolean>>()
        db.query(
            "SELECT name, sql FROM sqlite_master WHERE type='table' " +
                "AND name NOT LIKE 'sqlite_%' AND name NOT IN ('android_metadata','room_master_table') ORDER BY name"
        ).use { c ->
            while (c.moveToNext()) {
                val sql = if (c.isNull(1)) "" else c.getString(1)
                names += c.getString(0) to sql.startsWith("CREATE VIRTUAL TABLE", ignoreCase = true)
            }
        }
        val virtual = names.filter { it.second }.map { it.first }
        return names.filter { (name, _) -> virtual.none { name.startsWith(it + "_") } }.map { (name, _) ->
            db.query("SELECT * FROM ${quote(name)}").use { c ->
                val rows = mutableListOf<List<RawCellDto>>()
                while (c.moveToNext()) {
                    rows += (0 until c.columnCount).map { i ->
                        when (c.getType(i)) {
                            Cursor.FIELD_TYPE_NULL -> RawCellDto("null")
                            Cursor.FIELD_TYPE_INTEGER -> RawCellDto("int", c.getLong(i).toString())
                            Cursor.FIELD_TYPE_FLOAT -> RawCellDto("real", c.getDouble(i).toString())
                            Cursor.FIELD_TYPE_BLOB -> RawCellDto("blob", bytes = c.getBlob(i).map { it.toInt() and 0xff })
                            else -> RawCellDto("text", c.getString(i))
                        }
                    }
                }
                RawTableDto(name, c.columnNames.toList(), rows)
            }
        }
    }

    private fun restoreRawTables(db: SupportSQLiteDatabase, tables: List<RawTableDto>) {
        val current = exportTables(db).associateBy { it.name }
        require(tables.map { it.name }.distinct().size == tables.size) { "Duplicate tables in backup" }
        // DI-01: a raw restore replaces the whole database, so it must carry
        // exactly the expected table set. Reject partial/extra sets before DELETE.
        val missing = current.keys - tables.map { it.name }.toSet()
        val extra = tables.map { it.name }.toSet() - current.keys
        require(missing.isEmpty() && extra.isEmpty()) {
            "Incomplete backup: missing tables ${missing.sorted()}, unknown tables ${extra.sorted()}; nothing was restored"
        }
        for (table in tables) {
            val existing = current.getValue(table.name)
            require(existing.columns == table.columns) { "Column mismatch for ${table.name}" }
            require(table.rows.all { it.size == table.columns.size }) { "Row width mismatch for ${table.name}" }
            table.rows.forEach { row -> row.forEach { validateCell(table.name, it) } }
            validateCriticalRows(table)
        }
        // FTS external-content tables rebuild via sync triggers when content rows change.
        val writable = tables.filterNot { it.name.endsWith("_fts") }
        db.execSQL("PRAGMA defer_foreign_keys = ON")
        writable.asReversed().forEach { db.execSQL("DELETE FROM ${quote(it.name)}") }
        for (table in writable) {
            val cols = table.columns.joinToString(",") { quote(it) }
            val marks = table.columns.joinToString(",") { "?" }
            for (row in table.rows) {
                db.execSQL("INSERT INTO ${quote(table.name)} ($cols) VALUES ($marks)", row.map(::cellValue).toTypedArray())
            }
        }
        db.query("PRAGMA foreign_key_check").use { c ->
            require(!c.moveToFirst()) { "Backup violates foreign keys (${c.getString(0)}); restore rolled back" }
        }
    }

    /** DI-02: every cell must be well-typed before any row is touched. */
    private fun validateCell(table: String, cell: RawCellDto) {
        when (cell.type) {
            "null" -> Unit
            "int" -> require(cell.value?.toLongOrNull() != null) { "Corrupt backup: $table int cell '${cell.value}'" }
            "real" -> require(cell.value?.toDoubleOrNull()?.isFinite() == true) {
                "Corrupt backup: $table real cell '${cell.value}'"
            }
            "blob" -> require(cell.bytes.all { it in 0..255 }) { "Corrupt backup: $table blob byte outside 0..255" }
            "text" -> require(cell.value != null) { "Corrupt backup: $table text cell without value" }
            else -> throw IllegalArgumentException("Corrupt backup: unknown cell type '${cell.type}' in $table")
        }
    }

    private fun numeric(table: RawTableDto, row: List<RawCellDto>, column: String): Double? {
        val i = table.columns.indexOf(column)
        if (i < 0) return null
        val cell = row[i]
        if (cell.type == "null") return null
        require(cell.type == "int" || cell.type == "real") {
            "Corrupt backup: ${table.name}.$column must be numeric, was ${cell.type}"
        }
        return cell.value!!.toDouble()
    }

    private fun range(table: RawTableDto, column: String, min: Double, max: Double, required: Boolean = true) {
        if (column !in table.columns) return
        for (row in table.rows) {
            val v = numeric(table, row, column)
            require(v != null || !required) { "Corrupt backup: ${table.name}.$column is missing" }
            if (v != null) require(v in min..max) {
                "Corrupt backup: ${table.name}.$column=$v outside $min..$max; nothing was restored"
            }
        }
    }

    private fun jsonColumn(table: RawTableDto, column: String, array: Boolean) {
        val i = table.columns.indexOf(column)
        if (i < 0) return
        for (row in table.rows) {
            val cell = row[i]
            if (cell.type == "null") continue
            require(cell.type == "text" && cell.value != null) { "Corrupt backup: ${table.name}.$column must be JSON text" }
            val parsed = runCatching { json.parseToJsonElement(cell.value!!) }.getOrNull()
            val ok = if (array) parsed is JsonArray && parsed.all { it is JsonPrimitive && it.isString }
                else parsed is JsonObject
            require(ok) { "Corrupt backup: ${table.name}.$column is not valid ${if (array) "string-array" else "object"} JSON" }
        }
    }

    /** Domain sanity for the tables whose corrupt values break screens/math. */
    private fun validateCriticalRows(table: RawTableDto) {
        when (table.name) {
            "profile" -> {
                range(table, "birthYear", 1900.0, 2100.0); range(table, "heightCm", 50.0, 300.0)
                range(table, "targetKcalOverride", 0.0, 20000.0, required = false)
            }
            "food" -> {
                range(table, "kcal100", 0.0, 2000.0); range(table, "protein100", 0.0, 200.0)
                range(table, "carbs100", 0.0, 200.0); range(table, "fat100", 0.0, 200.0)
                range(table, "defaultPortionGrams", 0.001, 10000.0, required = false)
                jsonColumn(table, "aliasesAr", array = true)
            }
            "meal_entry" -> {
                range(table, "dateEpochDay", 0.0, 100000.0); range(table, "grams", 0.001, 10000.0)
                range(table, "loggedAt", 0.0, 4102444800000.0)
                listOf("quantity_g", "kcal", "protein_g", "carbs_g", "fat_g")
                    .forEach { range(table, it, 0.0, 100000.0, required = false) }
            }
            "weight_entry" -> {
                range(table, "dateEpochDay", 0.0, 100000.0); range(table, "weightKg", 10.0, 500.0)
                listOf("bodyFatPct", "musclePct", "waterPct").forEach { range(table, it, 0.0, 100.0, required = false) }
                range(table, "boneKg", 0.0, 50.0, required = false)
                range(table, "bmrKcal", 0.0, 10000.0, required = false)
            }
            "food_dataset" -> {
                jsonColumn(table, "sourceDigestsJson", array = false)
                jsonColumn(table, "needsReviewIds", array = true)
            }
            "water_entry" -> range(table, "amount_ml", 1.0, 10000.0)
            "water_goal" -> range(table, "goal_ml", 100.0, 10000.0)
            "fast_protocol" -> {
                range(table, "fast_hours", 0.0, 48.0); range(table, "eat_hours", 0.0, 48.0)
            }
        }
        // Duplicate primary keys in critical tables would silently REPLACE.
        if (table.name in setOf("profile", "food", "meal_entry", "weight_entry") && table.columns.isNotEmpty()) {
            val ids = table.rows.map { it.first().value }
            require(ids.none { it.isNullOrBlank() } && ids.distinct().size == ids.size) {
                "Corrupt backup: duplicate or blank id in ${table.name}"
            }
        }
    }

    /** Legacy DTO path gets the same sanity gate before merging anything. */
    private fun validateLegacy(file: BackupFile) {
        fun finite(v: Double, what: String, min: Double, max: Double) =
            require(v.isFinite() && v in min..max) { "Corrupt backup: $what=$v outside $min..$max; nothing was restored" }
        file.profile?.let {
            require(it.birthYear in 1900..2100) { "Corrupt backup: profile birthYear ${it.birthYear}" }
            finite(it.heightCm, "profile heightCm", 50.0, 300.0)
        }
        require(file.meals.map { it.id }.distinct().size == file.meals.size) { "Duplicate meals in backup" }
        require(file.weights.map { it.id }.distinct().size == file.weights.size) { "Duplicate weights in backup" }
        file.foods.forEach {
            finite(it.kcal100, "food kcal100", 0.0, 2000.0); finite(it.protein100, "food protein100", 0.0, 200.0)
            finite(it.carbs100, "food carbs100", 0.0, 200.0); finite(it.fat100, "food fat100", 0.0, 200.0)
        }
        file.meals.forEach {
            require(it.dateEpochDay in 0..100000) { "Corrupt backup: meal date ${it.dateEpochDay}" }
            finite(it.grams, "meal grams", 0.001, 10000.0)
        }
        file.weights.forEach {
            require(it.dateEpochDay in 0..100000) { "Corrupt backup: weight date ${it.dateEpochDay}" }
            finite(it.weightKg, "weightKg", 10.0, 500.0)
        }
    }

    private fun cellValue(cell: RawCellDto): Any? = when (cell.type) {
        "null" -> null
        "int" -> requireNotNull(cell.value) { "Corrupt backup: int cell without value" }.toLong()
        "real" -> requireNotNull(cell.value) { "Corrupt backup: real cell without value" }.toDouble()
        "blob" -> ByteArray(cell.bytes.size) {
            require(cell.bytes[it] in 0..255) { "Corrupt backup: blob byte outside 0..255" }
            cell.bytes[it].toByte()
        }
        "text" -> cell.value
        else -> error("Unknown backup cell type: ${cell.type}")
    }

    private fun quote(name: String): String {
        require(name.matches(Regex("[A-Za-z0-9_]+"))) { "Unsafe table/column name: $name" }
        return "\"$name\""
    }

    fun toProfile(dto: ProfileDto): ProfileEntity = ProfileEntity(
        1, dto.sex, dto.birthYear, dto.heightCm, dto.activity, dto.goal, dto.targetKcalOverride
    )

    fun toFood(dto: FoodDto): FoodEntity = FoodEntity(
        dto.id, dto.nameAr, dto.nameEn, dto.kcal100, dto.protein100, dto.carbs100, dto.fat100,
        dto.defaultPortionGrams, dto.portionLabel, dto.source, dto.barcode, dto.aliasesAr,
        dto.kind, dto.sourceNote, dto.sourceLabel.ifBlank { "مصدر غير محدد" }, dto.copyOfId
    )

    fun toMeal(dto: MealDto): MealEntryEntity = MealEntryEntity(
        dto.id, dto.dateEpochDay, dto.meal, dto.foodId, dto.grams, dto.loggedAt, dto.nutritionFoodId
    )

    fun toWeight(dto: WeightDto): WeightEntryEntity = WeightEntryEntity(
        dto.id, dto.dateEpochDay, dto.weightKg, dto.bodyFatPct, dto.musclePct, dto.waterPct,
        dto.boneKg, dto.bmrKcal, dto.source, dto.reportImageUri
    )
}
