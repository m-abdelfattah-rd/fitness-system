package com.mohammad.sport.data

import android.content.Context
import androidx.room.Room
import androidx.room.migration.AutoMigrationSpec
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import com.mohammad.sport.data.repo.AppRepository
import com.mohammad.sport.data.repo.BarcodeRepository
import com.mohammad.sport.data.repo.USER_COPY_SOURCE
import com.mohammad.sport.domain.MappedFood
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

/**
 * #202 (data/repo بس): تعديل صنف كتالوج/OFF بيكتب نسخة USER_COPY مربوطة بالأصل،
 * والأصل ما بيتلمسش، والترقية ما بتغطيش النسخة ولا بتمسحها، وبحث الباركود
 * يرجّع النسخة وحدها، والوجبة المسجلة بتحتفظ بقيمها.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class UserCopy202Test {
    private lateinit var context: Context
    private lateinit var db: AppDb
    private lateinit var repository: AppRepository

    @Before
    fun createDatabase() {
        context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .addCallback(AppDb.ftsSyncCallback)
            .build()
        repository = AppRepository(context, db)
    }

    @After
    fun closeDatabase() = db.close()

    private fun catalogFood(kcal: Double = 200.0) = FoodEntity(
        id = "fdc:1",
        nameAr = "منتج كتالوج",
        nameEn = "Catalog product",
        kcal100 = kcal,
        protein100 = 10.0,
        carbs100 = 20.0,
        fat100 = 5.0,
        defaultPortionGrams = 50.0,
        source = FoodDatasetUpgrade.V2_SOURCE,
        barcode = "12345670",
        kind = "direct",
        sourceLabel = "USDA"
    )

    @Test
    fun editingCatalogFoodInsertsLinkedUserCopyAndOriginalStaysIdentical() = runBlocking {
        val original = catalogFood()
        db.foodDao().insertAll(listOf(original))

        assertEquals("user-copy:${original.id}", repository.updateFoodNutrition(original.id, 180.0, 12.0, 18.0, 4.0))
        // تعديل تاني لنفس الأصل يحدّث نفس النسخة، مش يعمل نسخة تانية.
        assertEquals("user-copy:${original.id}", repository.updateFoodNutrition(original.id, 175.0, 12.0, 18.0, 4.0))

        assertEquals("الأصل زي ما هو بالحرف", original, db.foodDao().getById(original.id))
        val copies = db.foodDao().all().filter { it.source == USER_COPY_SOURCE }
        assertEquals(1, copies.size)
        val copy = copies.single()
        assertEquals("user-copy:${original.id}", copy.id)
        assertEquals(original.id, copy.copyOfId)
        assertEquals(175.0, copy.kcal100, 0.0)
        assertEquals(original.nameAr, copy.nameAr)
        assertEquals(original.barcode, copy.barcode)
        assertFalse(FoodDatasetUpgrade.isDeprecated(copy))
        Unit
    }

    @Test
    fun datasetUpgradeAndRoomMigrationKeepTheUserCopy() = runBlocking {
        val original = catalogFood()
        FoodDatasetUpgrade.install(db, emptyList(), FoodCatalog("v1", listOf(original)))
        assertEquals("user-copy:${original.id}", repository.updateFoodNutrition(original.id, 180.0, 12.0, 18.0, 4.0))
        val copyBefore = db.foodDao().userCopyOf(original.id)
        assertNotNull(copyBefore)

        // ترقية كتالوج بقيم جديدة للأصل: الأصل يتحدّث والنسخة ما تتغطاش ولا تتمسح.
        FoodDatasetUpgrade.install(db, emptyList(), FoodCatalog("v2", listOf(catalogFood(kcal = 210.0))))
        assertEquals(210.0, db.foodDao().getById(original.id)?.kcal100 ?: 0.0, 0.0)
        assertEquals(copyBefore, db.foodDao().userCopyOf(original.id))
        assertFalse(FoodDatasetUpgrade.isDeprecated(db.foodDao().userCopyOf(original.id)!!))

        // Room 5→6: صف قديم على 5 يفضل موجود وcopyOfId بتاعه NULL.
        val name = "user-copy-migration-5-6"
        context.deleteDatabase(name)
        val helper = MigrationTestHelper(
            InstrumentationRegistry.getInstrumentation(),
            AppDb::class.java,
            emptyList<AutoMigrationSpec>(),
            FrameworkSQLiteOpenHelperFactory()
        )
        helper.createDatabase(name, 5).apply {
            execSQL(
                "INSERT INTO food (id, nameAr, kcal100, protein100, carbs100, fat100, source, aliasesAr, kind, sourceLabel) " +
                    "VALUES ('old1', 'قديم', 100.0, 1.0, 2.0, 3.0, 'SEED_V2', '[]', 'direct', 'USDA')"
            )
            close()
        }
        val migrated = helper.runMigrationsAndValidate(name, 6, true, *AppDb.MIGRATIONS)
        try {
            migrated.query("SELECT kcal100, copyOfId FROM food WHERE id = 'old1'").use { cursor ->
                assertTrue(cursor.moveToFirst())
                assertEquals(100.0, cursor.getDouble(0), 0.0)
                assertTrue(cursor.isNull(1))
            }
        } finally {
            migrated.close()
            context.deleteDatabase(name)
        }
        Unit
    }

    @Test
    fun barcodeSearchReturnsOnlyTheUserCopy() = runBlocking {
        val barcodes = BarcodeRepository(db) { 123L }
        barcodes.save(
            MappedFood(
                id = "off:12345670", nameAr = "منتج", nameEn = "Product",
                kcal100 = 231.5, protein100 = 4.0, carbs100 = 20.0, fat100 = 12.0,
                defaultPortionGrams = 42.0, source = "OPEN_FOOD_FACTS",
                barcode = "12345670", sourceLabel = "Open Food Facts (ODbL)", kind = "PRODUCT_LABEL"
            )
        )
        assertEquals(231.5, barcodes.find("12345670")?.kcal100 ?: 0.0, 0.0)

        // تعديل قيم الباركود: نسخة مربوطة بـoff:<barcode> وصف OFF الأصلي ما بيتلمسش.
        assertEquals("user-copy:off:12345670", repository.updateFoodNutrition("off:12345670", 200.0, 5.0, 19.0, 11.0))
        assertEquals(231.5, db.offProductDao().get("12345670")?.kcal100g ?: 0.0, 0.0)
        assertNull(db.foodDao().getById("off:12345670"))

        val found = barcodes.find("12345670")
        assertNotNull(found)
        assertEquals("user-copy:off:12345670", found?.id)
        assertEquals(USER_COPY_SOURCE, found?.source)
        assertEquals(200.0, found?.kcal100 ?: 0.0, 0.0)
        assertEquals(
            1,
            db.foodDao().all().count { it.barcode == "12345670" }
        )
        Unit
    }

    @Test
    fun mealLoggedWithUserCopyKeepsItsValuesAfterLaterEdits() = runBlocking {
        val original = catalogFood()
        db.foodDao().insertAll(listOf(original))
        assertEquals("user-copy:${original.id}", repository.updateFoodNutrition(original.id, 180.0, 12.0, 18.0, 4.0))
        val copy = db.foodDao().userCopyOf(original.id)!!

        repository.addMeal(
            day = 20000L, meal = "lunch", food = copy, grams = 100.0,
            loggedAt = 1L, id = "meal-copy-1"
        )
        val before = repository.dayNutrition(20000L).first()
        assertEquals(180.0, before.kcal, 0.001)

        // تعديل النسخة بعد التسجيل ما يحرّكش مجموع اليوم المسجل.
        assertEquals(copy.id, repository.updateFoodNutrition(copy.id, 90.0, 6.0, 9.0, 2.0))
        val after = repository.dayNutrition(20000L).first()
        assertEquals(before.kcal, after.kcal, 0.001)
        assertEquals(180.0, after.kcal, 0.001)
        Unit
    }

    @Test
    fun correctedCatalogValuesReachTheLoggedMeal() = runBlocking {
        val original = catalogFood(kcal = 200.0)
        db.foodDao().insertAll(listOf(original))

        // زي الفورم بالظبط: صحّح، خد المعرّف الراجع، سجّل بيه 100 جم.
        val useId = repository.updateFoodNutrition(original.id, 180.0, 12.0, 18.0, 4.0)
        assertNotNull(useId)
        val foodToLog = db.foodDao().getById(useId!!)!!
        repository.addMeal(
            day = 20001L, meal = "lunch", food = foodToLog, grams = 100.0,
            loggedAt = 1L, id = "meal-corrected-1"
        )
        assertEquals(180.0, repository.dayNutrition(20001L).first().kcal, 0.001)
        // الأصل لسه بقيمه، وصنف مش موجود يرجّع null.
        assertEquals(200.0, db.foodDao().getById(original.id)?.kcal100 ?: 0.0, 0.0)
        assertNull(repository.updateFoodNutrition("off:00000000", 100.0, 1.0, 2.0, 3.0))
        Unit
    }
}
