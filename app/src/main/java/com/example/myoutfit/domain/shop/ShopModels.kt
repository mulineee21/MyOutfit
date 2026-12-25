package com.example.myoutfit.domain.shop

import com.example.myoutfit.data.local.entity.ClothingCategory

enum class StoreDataSource(val label: String) {
    GOOGLE_PLACES("Google Maps"),
    OPEN_STREET_MAP("OpenStreetMap")
}

enum class ShopSearchCategory(
    val displayName: String,
    val osmShopTags: Set<String>,
    val strictOsmShopTags: Set<String>
) {
    ALL(
        displayName = "Todo",
        osmShopTags = setOf(
            "clothes", "shoes", "boutique", "fashion", "bag",
            "second_hand", "vintage", "leather", "sports", "accessories"
        ),
        strictOsmShopTags = setOf(
            "clothes", "shoes", "boutique", "fashion", "bag",
            "second_hand", "vintage", "leather", "sports", "accessories"
        )
    ),
    FOOTWEAR(
        displayName = "Calzado",
        osmShopTags = setOf("shoes", "sports", "clothes", "boutique"),
        strictOsmShopTags = setOf("shoes", "sports")
    ),
    CLOTHING(
        displayName = "Ropa",
        osmShopTags = setOf("clothes", "boutique", "fashion", "second_hand", "vintage"),
        strictOsmShopTags = setOf("clothes", "boutique", "fashion", "second_hand", "vintage")
    ),
    BAGS_ACCESSORIES(
        displayName = "Bolsos y Accesorios",
        osmShopTags = setOf("bag", "leather", "accessories", "boutique"),
        strictOsmShopTags = setOf("bag", "leather", "accessories")
    ),
    SPORTSWEAR(
        displayName = "Deporte",
        osmShopTags = setOf("sports", "outdoor", "shoes"),
        strictOsmShopTags = setOf("sports", "outdoor")
    ),
    VINTAGE_SECOND_HAND(
        displayName = "Vintage / 2ª mano",
        osmShopTags = setOf("second_hand", "vintage", "boutique"),
        strictOsmShopTags = setOf("second_hand", "vintage")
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
    val mapsUrl: String = "",
    val rating: Double? = null,
    val reviewCount: Int? = null,
    val isOpenNow: Boolean? = null,
    val dataSource: StoreDataSource = StoreDataSource.OPEN_STREET_MAP,
    val tagsSummary: String? = null
) {
    val formattedDistance: String
        get() = if (distanceMeters < 1000) {
            "$distanceMeters m"
        } else {
            val km = distanceMeters / 1000.0
            String.format(java.util.Locale.getDefault(), "%.1f km", km)
        }
}

data class LocalStoreSearchResponse(
    val stores: List<LocalStoreResult>,
    val dataSource: StoreDataSource,
    val fallbackNote: String? = null
)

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
