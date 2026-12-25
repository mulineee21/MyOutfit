package com.example.myoutfit.domain.shop

import com.example.myoutfit.data.local.entity.ClothingCategory

enum class ShopSearchCategory(
    val displayName: String,
    val osmShopTags: Set<String>
) {
    ALL(
        displayName = "Todo",
        osmShopTags = setOf(
            "clothes", "shoes", "boutique", "fashion", "bag",
            "department_store", "second_hand", "leather", "sports", "accessories"
        )
    ),
    FOOTWEAR(
        displayName = "Calzado",
        osmShopTags = setOf("shoes", "sports", "department_store", "clothes")
    ),
    CLOTHING(
        displayName = "Ropa",
        osmShopTags = setOf("clothes", "boutique", "fashion", "department_store", "second_hand")
    ),
    BAGS_ACCESSORIES(
        displayName = "Bolsos y Accesorios",
        osmShopTags = setOf("bag", "leather", "accessories", "jewelry", "boutique", "clothes")
    ),
    SPORTSWEAR(
        displayName = "Deporte",
        osmShopTags = setOf("sports", "outdoor", "shoes", "clothes")
    ),
    VINTAGE_SECOND_HAND(
        displayName = "Vintage / 2ª mano",
        osmShopTags = setOf("second_hand", "charity", "vintage", "boutique", "clothes")
    );

    fun toClothingCategory(): ClothingCategory = when (this) {
        FOOTWEAR -> ClothingCategory.FOOTWEAR
        BAGS_ACCESSORIES -> ClothingCategory.BAGS
        CLOTHING, SPORTSWEAR, VINTAGE_SECOND_HAND, ALL -> ClothingCategory.TOPS
    }
}

data class UserLocation(
    val latitude: Double,
    val longitude: Double,
    val cityLabel: String,
    val isGps: Boolean
)

data class LocalStoreResult(
    val id: String,
    val name: String,
    val osmShopType: String,
    val shopTypeLabel: String,
    val isIndependentLocal: Boolean,
    val address: String,
    val distanceMeters: Int,
    val latitude: Double,
    val longitude: Double,
    val openingHours: String? = null,
    val phone: String? = null,
    val website: String? = null,
    val relevanceScore: Int = 50,
    val matchReason: String = "",
    val mapsUrl: String = ""
) {
    val formattedDistance: String
        get() = if (distanceMeters < 1000) {
            "$distanceMeters m"
        } else {
            val km = distanceMeters / 1000.0
            String.format(java.util.Locale.getDefault(), "%.1f km", km)
        }
}

data class OnlineStoreOption(
    val id: String,
    val name: String,
    val shortCode: String,
    val tagline: String,
    val badgeText: String,
    val searchUrl: String,
    val accentHex: Long,
    val priorityCategories: Set<ShopSearchCategory> = setOf(ShopSearchCategory.ALL)
)
