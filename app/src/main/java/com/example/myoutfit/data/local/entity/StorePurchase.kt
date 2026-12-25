package com.example.myoutfit.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "store_purchases")
data class StorePurchase(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val storeName: String,
    val isOnline: Boolean,
    val storeLocationOrUrl: String = "",
    val itemName: String,
    val category: ClothingCategory = ClothingCategory.TOPS,
    val color: String = "",
    val styleTags: List<String> = emptyList(),
    val price: String = "",
    val notes: String = "",
    val imagePath: String = "",
    val savedToCloset: Boolean = true,
    val clothingItemId: Long? = null,
    val purchaseDate: Long = System.currentTimeMillis()
)
