package com.mohammad.sport.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [ProfileEntity::class, FoodEntity::class, MealEntryEntity::class, WeightEntryEntity::class, FoodDatasetEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(FoodConverters::class)
abstract class AppDb : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun foodDao(): FoodDao
    abstract fun mealDao(): MealDao
    abstract fun weightDao(): WeightDao
    abstract fun foodDatasetDao(): FoodDatasetDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE food ADD COLUMN aliasesAr TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE food ADD COLUMN kind TEXT NOT NULL DEFAULT 'legacy'")
                db.execSQL("ALTER TABLE food ADD COLUMN sourceNote TEXT")
                db.execSQL("ALTER TABLE food ADD COLUMN sourceLabel TEXT NOT NULL DEFAULT 'إدخال يدوي'")
                db.execSQL("ALTER TABLE meal_entry ADD COLUMN nutritionFoodId TEXT")
                db.execSQL("CREATE TABLE IF NOT EXISTS food_dataset (id INTEGER NOT NULL PRIMARY KEY, version TEXT NOT NULL, sourceDigestsJson TEXT NOT NULL, needsReviewIds TEXT NOT NULL)")
            }
        }

        @Volatile
        private var instance: AppDb? = null

        fun get(context: Context): AppDb = instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                AppDb::class.java,
                "sport.db"
            ).addMigrations(MIGRATION_1_2).build().also { instance = it }
        }
    }
}
