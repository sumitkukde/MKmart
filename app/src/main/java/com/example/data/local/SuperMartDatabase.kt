package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.ProductEntity
import com.example.data.model.SaleEntity
import com.example.data.model.UdhariEntity
import com.example.data.model.VyapariBillEntity

@Database(
    entities = [
        ProductEntity::class,
        SaleEntity::class,
        UdhariEntity::class,
        VyapariBillEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class SuperMartDatabase : RoomDatabase() {
    abstract fun superMartDao(): SuperMartDao

    companion object {
        @Volatile
        private var INSTANCE: SuperMartDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE products ADD COLUMN barcode TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE products ADD COLUMN gstRate REAL NOT NULL DEFAULT 5.0")
                db.execSQL("ALTER TABLE sales ADD COLUMN invoiceNumber TEXT NOT NULL DEFAULT ''")
                db.execSQL("ALTER TABLE sales ADD COLUMN gstRate REAL NOT NULL DEFAULT 5.0")
                db.execSQL("ALTER TABLE sales ADD COLUMN customerName TEXT NOT NULL DEFAULT 'Walk-in Customer'")
            }
        }

        fun getInstance(context: Context): SuperMartDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SuperMartDatabase::class.java,
                    "atoz_supermart.db"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
