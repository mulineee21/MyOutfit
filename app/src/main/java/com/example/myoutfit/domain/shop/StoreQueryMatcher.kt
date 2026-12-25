package com.example.myoutfit.domain.shop

import java.net.URLEncoder
import java.text.Normalizer
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

object StoreQueryMatcher {

    private val FOOTWEAR_KEYWORDS = listOf(
        "bota", "botas", "botin", "botines", "zapato", "zapatos", "zapatilla", "zapatillas",
        "tacon", "tacones", "sandalia", "sandalias", "mocasin", "mocasines", "chancla",
        "chanclas", "calzado", "sneaker", "sneakers", "loafer", "plataforma", "alpargata",
        "nautico", "deportiva", "deportivas", "bambas", "tenis"
    )

    private val BAGS_ACCESSORIES_KEYWORDS = listOf(
        "bolso", "bolsos", "mochila", "mochilas", "cartera", "carteras", "bandolera",
        "rinonera", "cinturon", "cinturones", "gafas", "bufanda", "gorra", "gorro",
        "sombrero", "joya", "collar", "pendiente", "anillo", "pulsera", "reloj",
        "accesorio", "complemento", "maleta", "tote"
    )

    private val SPORTSWEAR_KEYWORDS = listOf(
        "gym", "gimnasio", "running", "chandal", "legging", "leggings", "mallas",
        "entrenar", "entrenamiento", "deporte", "deportivo", "padel", "futbol",
        "senderismo", "trekking", "cortavientos", "termica", "fitness"
    )

    private val VINTAGE_KEYWORDS = listOf(
        "vintage", "segunda mano", "2a mano", "retro", "thrift", "usado", "y2k"
    )

    // Large international retail chains so independent neighborhood stores get a clear local-commerce badge & priority boost
    private val LARGE_CHAINS = setOf(
        "zara", "h&m", "hm", "pull&bear", "pull and bear", "bershka", "stradivarius",
        "mango", "primark", "massimo dutti", "oysho", "lefties", "uniqlo", "nike",
        "adidas", "puma", "decathlon", "el corte ingles", "springfield", "cortefiel",
        "women'secret", "womensecret", "kiabi", "c&a", "desigual", "guess", "levi's",
        "levis", "calvin klein", "tommy hilfiger", "jd sports", "foot locker",
        "snipes", "sprinter", "courir", "sfera", "parfois", "bimba y lola"
    )

    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.trim().lowercase(), Normalizer.Form.NFD)
        return decomposed.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
    }

    fun detectCategoryFromQuery(query: String): ShopSearchCategory {
        val normalized = normalize(query)
        if (normalized.isBlank()) return ShopSearchCategory.ALL

        return when {
            VINTAGE_KEYWORDS.any { normalized.contains(it) } -> ShopSearchCategory.VINTAGE_SECOND_HAND
            FOOTWEAR_KEYWORDS.any { normalized.contains(it) } -> ShopSearchCategory.FOOTWEAR
            BAGS_ACCESSORIES_KEYWORDS.any { normalized.contains(it) } -> ShopSearchCategory.BAGS_ACCESSORIES
            SPORTSWEAR_KEYWORDS.any { normalized.contains(it) } -> ShopSearchCategory.SPORTSWEAR
            else -> ShopSearchCategory.CLOTHING
        }
    }

    fun isIndependentLocalShop(storeName: String, brand: String? = null): Boolean {
        val normalizedName = normalize(storeName)
        val normalizedBrand = brand?.let { normalize(it) }.orEmpty()
        return LARGE_CHAINS.none { chain ->
            normalizedName.contains(chain) || (normalizedBrand.isNotBlank() && normalizedBrand.contains(chain))
        }
    }

    fun shopTypeToSpanishLabel(osmShopType: String, isIndependent: Boolean): String {
        return when (osmShopType.lowercase()) {
            "shoes" -> if (isIndependent) "Zapatería local" else "Zapatería"
            "boutique" -> "Boutique local"
            "second_hand", "charity", "vintage" -> "Tienda vintage / 2ª mano"
            "bag", "leather" -> if (isIndependent) "Marroquinería y bolsos" else "Tienda de bolsos"
            "accessories", "jewelry" -> "Complementos y accesorios"
            "sports", "outdoor" -> "Tienda de deporte"
            "department_store" -> "Grandes almacenes"
            "fashion", "clothes" -> if (isIndependent) "Comercio local de ropa" else "Tienda de ropa"
            else -> if (isIndependent) "Comercio cercano" else "Tienda de moda"
        }
    }

    fun computeDistanceMeters(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double
    ): Int {
        val earthRadiusMeters = 6371000.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (earthRadiusMeters * c).roundToInt()
    }

    fun scoreAndRankLocalStores(
        rawStores: List<LocalStoreResult>,
        query: String,
        targetCategory: ShopSearchCategory
    ): List<LocalStoreResult> {
        val normalizedQuery = normalize(query)
        val queryTokens = normalizedQuery.split(" ").filter { it.length >= 3 }
        val effectiveCategory = if (targetCategory == ShopSearchCategory.ALL && normalizedQuery.isNotBlank()) {
            detectCategoryFromQuery(query)
        } else {
            targetCategory
        }

        return rawStores
            .map { store ->
                var score = 50
                val shopType = store.osmShopType.lowercase()
                val normalizedName = normalize(store.name)

                // 1. Category specialization match (strongest signal)
                val primaryMatch = when (effectiveCategory) {
                    ShopSearchCategory.FOOTWEAR -> shopType == "shoes"
                    ShopSearchCategory.BAGS_ACCESSORIES -> shopType in setOf("bag", "leather", "accessories", "jewelry")
                    ShopSearchCategory.SPORTSWEAR -> shopType in setOf("sports", "outdoor")
                    ShopSearchCategory.VINTAGE_SECOND_HAND -> shopType in setOf("second_hand", "charity", "vintage")
                    ShopSearchCategory.CLOTHING -> shopType in setOf("clothes", "boutique", "fashion")
                    ShopSearchCategory.ALL -> shopType in setOf("clothes", "shoes", "boutique", "fashion")
                }

                val secondaryMatch = shopType in effectiveCategory.osmShopTags

                if (primaryMatch) {
                    score += 32
                } else if (secondaryMatch) {
                    score += 12
                } else {
                    score -= 15
                }

                // 2. Direct name match with query (e.g. searching "zara" or "calzado" or "vintage")
                if (queryTokens.any { token -> normalizedName.contains(token) }) {
                    score += 20
                }

                // 3. Priority boost for independent local neighborhood commerce
                if (store.isIndependentLocal) {
                    score += 12
                }

                // 4. Proximity score (closer stores get a significant boost)
                score += when {
                    store.distanceMeters <= 400 -> 24
                    store.distanceMeters <= 900 -> 18
                    store.distanceMeters <= 1800 -> 12
                    store.distanceMeters <= 3500 -> 6
                    else -> 0
                }

                // 5. Helpful metadata tiebreaker
                if (store.address.isNotBlank() && store.address != "Ver ubicación en el mapa") score += 3
                if (!store.openingHours.isNullOrBlank()) score += 2
                if (!store.website.isNullOrBlank()) score += 2

                val clampedScore = score.coerceIn(10, 100)
                val reason = buildMatchReason(
                    store = store,
                    query = query,
                    effectiveCategory = effectiveCategory,
                    isPrimaryMatch = primaryMatch
                )

                store.copy(
                    relevanceScore = clampedScore,
                    matchReason = reason
                )
            }
            .sortedWith(
                compareByDescending<LocalStoreResult> { it.relevanceScore }
                    .thenBy { it.distanceMeters }
            )
    }

    private fun buildMatchReason(
        store: LocalStoreResult,
        query: String,
        effectiveCategory: ShopSearchCategory,
        isPrimaryMatch: Boolean
    ): String {
        val cleanQuery = query.trim()
        return when {
            cleanQuery.isNotBlank() && isPrimaryMatch -> {
                val prefix = if (store.isIndependentLocal) "Comercio local especializado" else "Tienda especializada"
                "$prefix ideal para \"$cleanQuery\""
            }
            cleanQuery.isNotBlank() -> {
                if (store.isIndependentLocal) {
                    "Comercio cercano donde consultar por \"$cleanQuery\""
                } else {
                    "Tienda cercana con catálogo de ${effectiveCategory.displayName.lowercase()}"
                }
            }
            store.isIndependentLocal -> "${store.shopTypeLabel} cerca de tu zona"
            else -> "${store.shopTypeLabel} a ${store.formattedDistance}"
        }
    }

    fun buildOnlineStoreOptions(
        query: String,
        category: ShopSearchCategory = detectCategoryFromQuery(query)
    ): List<OnlineStoreOption> {
        val effectiveQuery = query.trim().ifBlank { "ropa de moda" }
        val encodedPlus = URLEncoder.encode(effectiveQuery, "UTF-8")
        val encodedPath = encodedPlus.replace("+", "%20")

        val allStores = listOf(
            OnlineStoreOption(
                id = "amazon",
                name = "Amazon",
                shortCode = "AZ",
                tagline = "Gran variedad de marcas y envío rápido",
                badgeText = "Envío rápido",
                searchUrl = "https://www.amazon.es/s?k=$encodedPlus&i=fashion",
                accentHex = 0xFFFF9900,
                priorityCategories = setOf(
                    ShopSearchCategory.ALL,
                    ShopSearchCategory.FOOTWEAR,
                    ShopSearchCategory.CLOTHING,
                    ShopSearchCategory.BAGS_ACCESSORIES,
                    ShopSearchCategory.SPORTSWEAR
                )
            ),
            OnlineStoreOption(
                id = "shein",
                name = "SHEIN",
                shortCode = "SH",
                tagline = "Tendencias actuales a precios económicos",
                badgeText = "Económico",
                searchUrl = "https://es.shein.com/pdsearch/$encodedPath/",
                accentHex = 0xFF222222,
                priorityCategories = setOf(
                    ShopSearchCategory.ALL,
                    ShopSearchCategory.CLOTHING,
                    ShopSearchCategory.FOOTWEAR,
                    ShopSearchCategory.BAGS_ACCESSORIES
                )
            ),
            OnlineStoreOption(
                id = "zalando",
                name = "Zalando",
                shortCode = "ZL",
                tagline = "Especialistas en calzado, ropa y marcas",
                badgeText = "Moda y calzado",
                searchUrl = "https://www.zalando.es/catalogo/?q=$encodedPlus",
                accentHex = 0xFFFF6900,
                priorityCategories = setOf(
                    ShopSearchCategory.FOOTWEAR,
                    ShopSearchCategory.CLOTHING,
                    ShopSearchCategory.SPORTSWEAR,
                    ShopSearchCategory.ALL
                )
            ),
            OnlineStoreOption(
                id = "vinted",
                name = "Vinted",
                shortCode = "VN",
                tagline = "Segunda mano y prendas únicas sostenibles",
                badgeText = "2ª mano",
                searchUrl = "https://www.vinted.es/catalog?search_text=$encodedPlus",
                accentHex = 0xFF007782,
                priorityCategories = setOf(
                    ShopSearchCategory.VINTAGE_SECOND_HAND,
                    ShopSearchCategory.CLOTHING,
                    ShopSearchCategory.FOOTWEAR,
                    ShopSearchCategory.BAGS_ACCESSORIES
                )
            ),
            OnlineStoreOption(
                id = "zara",
                name = "Zara",
                shortCode = "ZR",
                tagline = "Colección actual y recogida en tienda",
                badgeText = "Tendencia",
                searchUrl = "https://www.zara.com/es/es/search?searchTerm=$encodedPlus",
                accentHex = 0xFF3A3A3C,
                priorityCategories = setOf(
                    ShopSearchCategory.CLOTHING,
                    ShopSearchCategory.FOOTWEAR,
                    ShopSearchCategory.BAGS_ACCESSORIES
                )
            ),
            OnlineStoreOption(
                id = "asos",
                name = "ASOS",
                shortCode = "AS",
                tagline = "Streetwear, estilos alternativos y tallas",
                badgeText = "Multimarca",
                searchUrl = "https://www.asos.com/es/search/?q=$encodedPlus",
                accentHex = 0xFF2D2D2D,
                priorityCategories = setOf(
                    ShopSearchCategory.CLOTHING,
                    ShopSearchCategory.FOOTWEAR,
                    ShopSearchCategory.SPORTSWEAR
                )
            ),
            OnlineStoreOption(
                id = "elcorteingles",
                name = "El Corte Inglés",
                shortCode = "EC",
                tagline = "Marcas clásicas con opción de recogida física",
                badgeText = "Click & Collect",
                searchUrl = "https://www.elcorteingles.es/moda/search/?s=$encodedPlus",
                accentHex = 0xFF00843D,
                priorityCategories = setOf(
                    ShopSearchCategory.FOOTWEAR,
                    ShopSearchCategory.BAGS_ACCESSORIES,
                    ShopSearchCategory.CLOTHING
                )
            ),
            OnlineStoreOption(
                id = "google_shopping",
                name = "Google Shopping",
                shortCode = "GS",
                tagline = "Compara precios en decenas de tiendas web",
                badgeText = "Comparador",
                searchUrl = "https://www.google.com/search?tbm=shop&q=$encodedPlus",
                accentHex = 0xFF4285F4,
                priorityCategories = setOf(ShopSearchCategory.ALL)
            )
        )

        // Sort so the stores most relevant to the searched category float to the top
        return allStores.sortedByDescending { option ->
            var weight = 0
            if (category in option.priorityCategories) weight += 10
            if (category == ShopSearchCategory.VINTAGE_SECOND_HAND && option.id == "vinted") weight += 20
            if (category == ShopSearchCategory.FOOTWEAR && option.id in setOf("zalando", "amazon", "shein")) weight += 8
            if (option.id in setOf("amazon", "shein")) weight += 5
            weight
        }
    }

    fun buildGoogleMapsNearbySearchUrl(query: String, location: UserLocation?): String {
        val searchPhrase = if (query.isBlank()) {
            if (location != null && !location.isGps && location.cityLabel.isNotBlank()) {
                "tiendas de ropa ${location.cityLabel}"
            } else {
                "tiendas de ropa cerca de mi"
            }
        } else {
            val base = "tienda $query"
            if (location != null && !location.isGps && location.cityLabel.isNotBlank()) {
                "$base ${location.cityLabel}"
            } else {
                "$base cerca de mi"
            }
        }
        val encoded = URLEncoder.encode(searchPhrase, "UTF-8")
        return "https://www.google.com/maps/search/?api=1&query=$encoded"
    }
}
