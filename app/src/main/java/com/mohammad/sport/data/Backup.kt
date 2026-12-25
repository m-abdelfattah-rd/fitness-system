package com.mohammad.sport.data

import android.database.Cursor
import androidx.room.withTransaction
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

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
    val tables: List<RawTableDto> = emptyList(),
    /** Schema 4: إعدادات المستخدم من DataStore (اختياري). ملف من غيرها بيسيب الإعدادات الحالية زي ما هي. */
    val settings: SettingsDto? = null
)

/** إعدادات المستخدم زي ما هي في DataStore، عشان النسخة ترجّعها مش ترجّع الجداول بس.
 *  ملف من غير الحقل ده بيسيب الإعدادات الحالية زي ما هي، مش بيرجّعها لقيمها الافتراضية. */
@Serializable
data class SettingsDto(
    val showArabicNames: Boolean = true,
    val hijriYearOffsets: List<HijriYearOffset> = emptyList()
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
    /** 4 لسه: الحقل الجديد اختياري (null = قيم افتراضية)، فملف جديد يتقري على نسخة أقدم
     *  من غير ما ترفضه، وملف قديم يتقري هنا ويسيب الإعدادات على قيمها. رفع الرقم كان
     *  هيخلي أي APK أقدم يرفض النسخة كلها. */
    const val backupFormatVersion = 4
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(file: BackupFile): String = json.encodeToString(file)

    fun decode(text: String): BackupFile = json.decodeFromString<BackupFile>(text).also {
        require(it.schema in 1..backupFormatVersion) { "Unsupported backup format" }
    }

    internal suspend fun restore(
        db: AppDb,
        text: String,
        usualMeals: UsualMealStore? = null,
        settings: SettingsStore? = null
    ) {
        val file = decode(text)
        // الإعدادات بتتحقق قبل أي كتابة: ملف بإزاحة هجرية غلط بيترفض كله، بدل ما يتكتب
        // في DataStore وبعدها كل قراءة ترمي CorruptionException من AppSettingsSerializer.
        val incomingSettings = file.settings?.let {
            AppSettings(showArabicNames = it.showArabicNames, hijriYearOffsets = it.hijriYearOffsets)
        }
        require(incomingSettings == null || incomingSettings.hasValidHijriOffsets()) {
            "Backup carries an invalid Hijri offset"
        }
        val previousSettings = if (incomingSettings != null) settings?.snapshot() else null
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
        if (incomingSettings != null && settings != null && previousSettings != null) {
            // الجداول بتتكتب في transaction، والإعدادات ليها نفس الضمان: لو الكتابة فشلت
            // الإعدادات القديمة ترجع زي ما كانت بدل ما تسيب نص استعادة.
            try {
                settings.replaceWith(incomingSettings)
            } catch (e: Exception) {
                withContext(NonCancellable) {
                    try { settings.replaceWith(previousSettings) } catch (rollback: Exception) { e.addSuppressed(rollback) }
                }
                throw e
            }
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
        tables: List<RawTableDto> = emptyList(),
        settings: SettingsDto? = null
    ): BackupFile = BackupFile(
        schema = backupFormatVersion,
        exportedAt = now,
        datasetVersion = datasetVersion,
        usualMeal = usualMeal,
        tables = tables,
        settings = settings,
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
        for (table in tables) {
            val existing = requireNotNull(current[table.name]) { "Unknown table in backup: ${table.name}" }
            require(existing.columns == table.columns) { "Column mismatch for ${table.name}" }
            require(table.rows.all { it.size == table.columns.size }) { "Row width mismatch for ${table.name}" }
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
    }

    private fun cellValue(cell: RawCellDto): Any? = when (cell.type) {
        "null" -> null
        "int" -> cell.value!!.toLong()
        "real" -> cell.value!!.toDouble()
        "blob" -> ByteArray(cell.bytes.size) { cell.bytes[it].toByte() }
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
