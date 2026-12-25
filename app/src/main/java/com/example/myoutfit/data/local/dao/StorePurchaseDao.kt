package com.example.myoutfit.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.example.myoutfit.data.local.entity.StorePurchase
import kotlinx.coroutines.flow.Flow

@Dao
interface StorePurchaseDao {

    @Query("SELECT * FROM store_purchases ORDER BY purchaseDate DESC")
    fun getAllPurchases(): Flow<List<StorePurchase>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPurchase(purchase: StorePurchase): Long

    @Update
    suspend fun updatePurchase(purchase: StorePurchase)

    @Delete
    suspend fun deletePurchase(purchase: StorePurchase)
}
