package com.mohammad.sport.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.mohammad.sport.data.repo.AppRepository
import com.mohammad.sport.data.repo.BulkFoodNutritionEdit
import com.mohammad.sport.data.repo.USER_COPY_SOURCE
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.SQLiteMode

/**
 * #208: تعديل جماعي لقيم كذا صنف في حفظ واحد عبر مسار التصحيح الموجود —
 * كتالوج ← نسخة USER_COPY مربوطة والأصل ثابت، MANUAL/نسخة ← في مكانه،
 * وصف غلط واحد يمنع الحفظ كله من غير أي كتابة.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@SQLiteMode(SQLiteMode.Mode.NATIVE)
class BulkFoodEdit208Test {
    private lateinit var db: AppDb
    private lateinit var repository: AppRepository

    @Before
    fun createDatabase() {
        val context: Context = ApplicationProvider.getApplicationContext()
        db = Room.inMemoryDatabaseBuilder(context, AppDb::class.java)
            .addCallback(AppDb.ftsSyncCallback)
            .build()
        repository = AppRepository(context, db)
    }

    @After
    fun closeDatabase() = db.close()

    private fun catalogFood(id: String, name: String, kcal: Double) = FoodEntity(
        id = id,
        nameAr = name,
        kcal100 = kcal,
        protein100 = 10.0,
        carbs100 = 20.0,
        fat100 = 5.0,
        source = FoodDatasetUpgrade.V2_SOURCE,
        kind = "direct",
        sourceLabel = "USDA"
    )

    @Test
    fun bulkEditingTwoCatalogFoodsInsertsTwoLinkedCopiesAndOriginalsStayIdentical() = runBlocking {
        val first = catalogFood("fdc:1", "صنف كتالوج أول", 200.0)
        val second = catalogFood("fdc:2", "صنف كتالوج تاني", 300.0)
        db.foodDao().insertAll(listOf(first, second))

        val result = repository.bulkUpdateFoodNutrition(
            listOf(
                BulkFoodNutritionEdit(first.id, first.nameAr, 180.0, 12.0, 18.0, 4.0),
                BulkFoodNutritionEdit(second.id, second.nameAr, 270.0, 9.0, 25.0, 6.0)
            )
        )

        assertTrue(result.errors.isEmpty())
        assertEquals(listOf("user-copy:${first.id}", "user-copy:${second.id}"), result.savedIds)
        // الأصلان زي ما هما بالحرف، ونسختين مربوطتين بيهم بالقيم الجديدة.
        assertEquals(first, db.foodDao().getById(first.id))
        assertEquals(second, db.foodDao().getById(second.id))
        val copies = db.foodDao().all().filter { it.source == USER_COPY_SOURCE }
        assertEquals(2, copies.size)
        val firstCopy = db.foodDao().userCopyOf(first.id)!!
        val secondCopy = db.foodDao().userCopyOf(second.id)!!
        assertEquals(180.0, firstCopy.kcal100, 0.0)
        assertEquals(12.0, firstCopy.protein100, 0.0)
        assertEquals(270.0, secondCopy.kcal100, 0.0)
        assertEquals(6.0, secondCopy.fat100, 0.0)
        Unit
    }

    @Test
    fun bulkEditingManualAndUserCopyFoodsUpdatesThemInPlace() = runBlocking {
        val manual = FoodEntity(
            id = "manual:1", nameAr = "صنف يدوي",
            kcal100 = 150.0, protein100 = 5.0, carbs100 = 10.0, fat100 = 3.0,
            source = "MANUAL", sourceLabel = "إدخال يدوي"
        )
        val original = catalogFood("fdc:3", "صنف كتالوج", 200.0)
        db.foodDao().insertAll(listOf(manual, original))
        val copyId = repository.updateFoodNutrition(original.id, 190.0, 11.0, 19.0, 4.0)!!
        val countBefore = db.foodDao().count()

        val result = repository.bulkUpdateFoodNutrition(
            listOf(
                BulkFoodNutritionEdit(manual.id, manual.nameAr, 140.0, 6.0, 9.0, 2.0),
                BulkFoodNutritionEdit(copyId, original.nameAr, 185.0, 12.0, 18.0, 4.0)
            )
        )

        assertTrue(result.errors.isEmpty())
        assertEquals(listOf(manual.id, copyId), result.savedIds)
        // نفس الصفين اتحدّثوا في مكانهم: مفيش صفوف جديدة والأصل ثابت.
        assertEquals(countBefore, db.foodDao().count())
        assertEquals(140.0, db.foodDao().getById(manual.id)?.kcal100 ?: 0.0, 0.0)
        assertEquals(185.0, db.foodDao().getById(copyId)?.kcal100 ?: 0.0, 0.0)
        assertEquals(original, db.foodDao().getById(original.id))
        Unit
    }

    @Test
    fun oneInvalidBulkRowPreventsEveryWrite() = runBlocking {
        val catalog = catalogFood("fdc:4", "صنف كتالوج سليم", 200.0)
        val manual = FoodEntity(
            id = "manual:2", nameAr = "صنف يدوي غلط",
            kcal100 = 150.0, protein100 = 5.0, carbs100 = 10.0, fat100 = 3.0,
            source = "MANUAL", sourceLabel = "إدخال يدوي"
        )
        db.foodDao().insertAll(listOf(catalog, manual))
        val before = db.foodDao().all()

        val result = repository.bulkUpdateFoodNutrition(
            listOf(
                BulkFoodNutritionEdit(catalog.id, catalog.nameAr, 180.0, 12.0, 18.0, 4.0),
                BulkFoodNutritionEdit(manual.id, manual.nameAr, 0.0, 6.0, 9.0, 2.0)
            )
        )

        // السبب راجع باسم الصنف الغلط، ومفيش أي كتابة: لا نسخة ولا تحديث.
        assertTrue(result.savedIds.isEmpty())
        assertEquals(setOf(manual.id), result.errors.keys)
        assertTrue(result.errors.getValue(manual.id).contains(manual.nameAr))
        assertEquals(before, db.foodDao().all())
        Unit
    }
}
