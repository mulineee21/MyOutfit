package com.example.myoutfit.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.myoutfit.data.local.converters.Converters
import com.example.myoutfit.data.local.dao.ClothingDao
import com.example.myoutfit.data.local.dao.InspirationDao
import com.example.myoutfit.data.local.dao.LoggedOutfitDao
import com.example.myoutfit.data.local.dao.OutfitDao
import com.example.myoutfit.data.local.dao.StorePurchaseDao
import com.example.myoutfit.data.local.dao.WishlistDao
import com.example.myoutfit.data.local.entity.ClothingItem
import com.example.myoutfit.data.local.entity.InspirationItem
import com.example.myoutfit.data.local.entity.LoggedOutfit
import com.example.myoutfit.data.local.entity.Outfit
import com.example.myoutfit.data.local.entity.StorePurchase
import com.example.myoutfit.data.local.entity.WishlistItem

@Database(
    entities = [
        ClothingItem::class,
        Outfit::class,
        InspirationItem::class,
        LoggedOutfit::class,
        WishlistItem::class,
        StorePurchase::class
    ],
    version = 3,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class MyOutfitDatabase : RoomDatabase() {

    abstract fun clothingDao(): ClothingDao
    abstract fun outfitDao(): OutfitDao
    abstract fun inspirationDao(): InspirationDao
    abstract fun loggedOutfitDao(): LoggedOutfitDao
    abstract fun wishlistDao(): WishlistDao
    abstract fun storePurchaseDao(): StorePurchaseDao

    companion object {
        @Volatile
        private var INSTANCE: MyOutfitDatabase? = null

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `store_purchases` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `storeName` TEXT NOT NULL,
                        `isOnline` INTEGER NOT NULL,
                        `storeLocationOrUrl` TEXT NOT NULL,
                        `itemName` TEXT NOT NULL,
                        `category` TEXT NOT NULL,
                        `color` TEXT NOT NULL,
                        `styleTags` TEXT NOT NULL,
                        `price` TEXT NOT NULL,
                        `notes` TEXT NOT NULL,
                        `imagePath` TEXT NOT NULL,
                        `savedToCloset` INTEGER NOT NULL,
                        `clothingItemId` INTEGER,
                        `purchaseDate` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getDatabase(context: Context): MyOutfitDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    MyOutfitDatabase::class.java,
                    "my_outfit_database"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration(true)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
