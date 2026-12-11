package com.example.myfi.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [CategoryEntity::class, TransactionEntity::class, SavingsGoalEntity::class],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun categoryDao(): CategoryDao
    abstract fun transactionDao(): TransactionDao
    abstract fun savingsGoalDao(): SavingsGoalDao

    companion object {
        private const val DATABASE_NAME = "myfi_database"

        @Volatile
        private var instance: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: create(context.applicationContext, DATABASE_NAME).also { instance = it }
            }

        internal fun create(context: Context, name: String): AppDatabase =
            Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, name)
                .addCallback(DefaultCategoriesCallback(DefaultCategoryLoader(context.applicationContext)))
                .build()
    }

    private class DefaultCategoriesCallback(
        private val categoryLoader: DefaultCategoryLoader
    ) : Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            categoryLoader.load().forEach { category ->
                db.execSQL(
                    "INSERT OR IGNORE INTO categories (id, name, type, isDefault) VALUES (?, ?, ?, ?)",
                    arrayOf<Any?>(category.id, category.name, category.type, if (category.isDefault) 1 else 0)
                )
            }
        }
    }
}
