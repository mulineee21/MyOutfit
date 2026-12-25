package com.example.myoutfit.domain.shop

import com.example.myoutfit.data.local.entity.ClothingCategory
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
        "snipes", "sprinter", "courir", "sfera", "parfois", "bimba y lola",
        "merkacalzado", "merkal", "deichmann", "marypaz", "krack", "ulanka"
    )

    // Fashion department stores explicitly allowed if tagged as department_store
    private val ALLOWED_FASHION_DEPARTMENT_STORES = setOf(
        "el corte ingles", "corte ingles", "primark", "sfera", "lefties", "kiabi", "c&a"
    )

    // Non-fashion stores, bazaars, variety shops, grocery stores, and repair services to exclude strictly
    private val EXCLUDED_NON_FASHION_KEYWORDS = listOf(
        "bazar", "multiprecio", "multi precio", "todo a 100", "todo a cien", "todo 100",
        "hiper china", "hiper asia", "hiper orient", "hiper euro", "hiperbazar",
        "hiper hogar", "gran china", "china town", "chinatown", "chino", "oriental",
        "euroshop", "euro shop", "tedi", "action", "dealz", "dollar", "alimentacion",
        "supermercado", "hipermercado", "mercadona", "carrefour", "lidl", "aldi",
        "alcampo", "eroski", "consum", "bonpreu", "ahorramas", "coviran", "fruteria",
        "carniceria", "pescaderia", "panaderia", "pasteleria", "ferreteria", "drogueria",
        "farmacia", "parafarmacia", "estanco", "kiosco", "quiosco", "optica", "audifono",
        "peluqueria", "barberia", "estetica", "depilacion", "manicura", "taller mecanico",
        "taller auto", "taller motos", "lavanderia", "tintoreria", "arreglos de ropa",
        "compostura", "sastreria arreglos", "reparacion de calzado", "zapatero remendon",
        "cerrajeria", "copia de llaves", "merceria", "cortinas", "colchones", "colchoneria",
        "muebles", "sofas", "bricolaje", "leroy merlin", "ikea", "jugueteria", "juguetes",
        "papeleria", "libreria", "informatica", "moviles", "telefonia", "electrodomesticos",
        "bicicleta", "bicicletas", "ciclismo", "pesca", "caza", "armeria", "nautica",
        "mascotas", "veterinaria", "piensos", "floristeria", "inmobiliaria", "autoescuela",
        "clinica", "dentista", "fisioterapia", "restaurante", "cafeteria", "kebab",
        "pizzeria", "hamburgueseria", "gimnasio", "crossfit", "padel club", "piscina",
        "souvenir", "recuerdos", "loteria", "apuestas", "perfumeria",
        "druni", "primor", "sephora", "douglas"
    )

    private val EXCLUDED_SHOP_TYPES = setOf(
        "variety_store", "general", "supermarket", "convenience", "gift", "houseware",
        "hardware", "tailor", "dry_cleaning", "laundry", "shoe_repair", "fabric",
        "curtain", "interior_decoration", "furniture", "cosmetics", "perfumery",
        "chemist", "beauty", "hairdresser", "optician", "bicycle", "fishing",
        "hunting", "weapons", "pet", "toys", "stationery", "electronics", "mobile_phone",
        "charity", "jewelry", "watches"
    )

    private val EXCLUDED_CLOTHES_SUBTAGS = setOf(
        "workwear", "uniform", "uniforms", "costumes", "costume", "military", "hunting"
    )

    fun normalize(text: String): String {
        val decomposed = Normalizer.normalize(text.trim().lowercase(), Normalizer.Form.NFD)
        return decomposed.replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
    }

    /**
     * Strictly validates that a store returned by OpenStreetMap or Google Places is a genuine
     * fashion, clothing, footwear, bag, vintage or sportswear shop — excluding Chinese bazaars,
     * variety stores, supermarkets, repair shops, pharmacies, etc.
     */
    fun isValidFashionStore(
        name: String,
        shopType: String,
        clothesSubtag: String? = null,
        extraTypes: Collection<String> = emptyList(),
        userQuery: String = ""
    ): Boolean {
        val normalizedName = normalize(name)
        val normalizedType = shopType.trim().lowercase()
        val normalizedSubtag = clothesSubtag?.let { normalize(it) }.orEmpty()
        val normalizedQuery = normalize(userQuery)

        if (normalizedName.isBlank()) return false

        // 1. Reject explicitly excluded shop types unless the user specifically searches for jewelry/accessories
        if (normalizedType in EXCLUDED_SHOP_TYPES) {
            val allowJewelry = normalizedType == "jewelry" &&
                (normalizedQuery.contains("joya") || normalizedQuery.contains("collar") ||
                    normalizedQuery.contains("anillo") || normalizedQuery.contains("pendiente") ||
                    normalizedQuery.contains("pulsera"))
            if (!allowJewelry) return false
        }

        // 2. Reject Google Places / OSM extra types that indicate general variety/grocery/home stores
        val blockedExtraTypes = setOf(
            "discount_store", "variety_store", "supermarket", "grocery_store",
            "convenience_store", "home_goods_store", "hardware_store", "furniture_store",
            "pharmacy", "drugstore", "beauty_salon", "hair_care", "laundry", "tailor",
            "bicycle_store", "pet_store", "restaurant", "cafe", "bar", "gym"
        )
        val hasFashionType = normalizedType in setOf(
            "clothes", "shoes", "boutique", "fashion", "bag", "leather",
            "second_hand", "vintage", "sports", "accessories",
            "clothing_store", "shoe_store", "sporting_goods_store"
        ) || extraTypes.any { it.lowercase() in setOf("clothing_store", "shoe_store") }

        if (!hasFashionType && extraTypes.any { it.lowercase() in blockedExtraTypes }) {
            return false
        }

        // 3. Reject department_store unless it's a known fashion department store (many bazaars in Spain are tagged department_store)
        if (normalizedType == "department_store" || normalizedType == "shopping_mall") {
            val isAllowedDept = ALLOWED_FASHION_DEPARTMENT_STORES.any { normalizedName.contains(it) }
            if (!isAllowedDept) return false
        }

        // 4. Reject non-fashion clothes subtags (workwear, uniforms, costumes) unless explicitly searched
        if (normalizedSubtag.isNotBlank() && EXCLUDED_CLOTHES_SUBTAGS.any { normalizedSubtag.contains(it) }) {
            val explicitlyRequested = normalizedQuery.contains("trabajo") ||
                normalizedQuery.contains("uniforme") ||
                normalizedQuery.contains("disfraz")
            if (!explicitlyRequested) return false
        }

        // 5. Reject names containing bazaar/variety/non-fashion keywords
        val matchesExcludedKeyword = EXCLUDED_NON_FASHION_KEYWORDS.any { keyword ->
            containsWholeOrPrefix(normalizedName, keyword)
        }
        if (matchesExcludedKeyword) return false

        return true
    }

    private fun containsWholeOrPrefix(haystack: String, needle: String): Boolean {
        if (!haystack.contains(needle)) return false
        // Short words like "chino" or "bar " should not match inside unrelated words
        if (needle.length <= 5 && !needle.contains(" ")) {
            val tokens = haystack.split(Regex("[^a-z0-9]+")).filter { it.isNotBlank() }
            return tokens.any { it == needle || it.startsWith(needle) }
        }
        return true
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
            "shoes", "shoe_store" -> if (isIndependent) "Zapatería local" else "Zapatería"
            "boutique" -> "Boutique local"
            "second_hand", "vintage" -> "Tienda vintage / 2ª mano"
            "bag", "leather" -> if (isIndependent) "Marroquinería y bolsos" else "Tienda de bolsos"
            "accessories" -> "Complementos y accesorios"
            "sports", "outdoor", "sporting_goods_store" -> "Tienda de deporte"
            "department_store" -> "Grandes almacenes de moda"
            "fashion", "clothes", "clothing_store" -> if (isIndependent) "Comercio local de ropa" else "Tienda de ropa"
            else -> if (isIndependent) "Comercio local de moda" else "Tienda de moda"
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

    /**
     * Filters local stores strictly so searching for boots doesn't fall back to unrelated shops,
     * and strips any non-fashion noise.
     */
    fun filterStoresForCategory(
        stores: List<LocalStoreResult>,
        categoryFilter: ShopSearchCategory,
        query: String
    ): List<LocalStoreResult> {
        val cleaned = stores.filter { store ->
            isValidFashionStore(
                name = store.name,
                shopType = store.osmShopType,
                clothesSubtag = store.tagsSummary,
                userQuery = query
            )
        }

        if (categoryFilter == ShopSearchCategory.ALL) return cleaned

        val normalizedQuery = normalize(query)
        val queryTokens = normalizedQuery.split(" ").filter { it.length >= 3 }

        val strictMatches = cleaned.filter { store ->
            val type = store.osmShopType.lowercase()
            val nameNorm = normalize(store.name)
            val tagsNorm = store.tagsSummary?.let { normalize(it) }.orEmpty()

            type in categoryFilter.strictOsmShopTags ||
                queryTokens.any { token -> nameNorm.contains(token) || tagsNorm.contains(token) } ||
                (categoryFilter == ShopSearchCategory.FOOTWEAR &&
                    (nameNorm.contains("zapat") || nameNorm.contains("calzad") ||
                        nameNorm.contains("bota") || nameNorm.contains("sneaker") ||
                        nameNorm.contains("foot") || tagsNorm.contains("shoes")))
        }

        if (strictMatches.isNotEmpty()) return strictMatches

        // Secondary fashion-compatible match only (never unrelated shops)
        return cleaned.filter { it.osmShopType.lowercase() in categoryFilter.osmShopTags }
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
            .filter { store ->
                isValidFashionStore(
                    name = store.name,
                    shopType = store.osmShopType,
                    clothesSubtag = store.tagsSummary,
                    userQuery = query
                )
            }
            .map { store ->
                var score = 45
                val shopType = store.osmShopType.lowercase()
                val normalizedName = normalize(store.name)
                val normalizedTags = store.tagsSummary?.let { normalize(it) }.orEmpty()

                // 1. Category specialization match (strongest signal)
                val primaryMatch = when (effectiveCategory) {
                    ShopSearchCategory.FOOTWEAR -> shopType == "shoes" || shopType == "shoe_store" ||
                        normalizedName.contains("zapat") || normalizedName.contains("calzad") ||
                        normalizedName.contains("bota") || normalizedName.contains("sneaker")
                    ShopSearchCategory.BAGS_ACCESSORIES -> shopType in setOf("bag", "leather", "accessories")
                    ShopSearchCategory.SPORTSWEAR -> shopType in setOf("sports", "outdoor", "sporting_goods_store")
                    ShopSearchCategory.VINTAGE_SECOND_HAND -> shopType in setOf("second_hand", "vintage") ||
                        normalizedName.contains("vintage")
                    ShopSearchCategory.CLOTHING -> shopType in setOf("clothes", "boutique", "fashion", "clothing_store")
                    ShopSearchCategory.ALL -> shopType in setOf("clothes", "shoes", "boutique", "fashion", "clothing_store", "shoe_store")
                }

                val secondaryMatch = shopType in effectiveCategory.osmShopTags

                if (primaryMatch) {
                    score += 34
                } else if (secondaryMatch) {
                    score += 10
                } else {
                    score -= 18
                }

                // 2. Direct name or subtag match with query
                if (queryTokens.any { token -> normalizedName.contains(token) || normalizedTags.contains(token) }) {
                    score += 20
                }

                // 3. Priority boost for independent local neighborhood commerce
                if (store.isIndependentLocal) {
                    score += 14
                }

                // 4. Proximity score (closer stores get a strong boost)
                score += when {
                    store.distanceMeters <= 400 -> 24
                    store.distanceMeters <= 900 -> 18
                    store.distanceMeters <= 1800 -> 12
                    store.distanceMeters <= 3500 -> 6
                    else -> 0
                }

                // 5. Real rating & open-now signal (when available from Google Maps)
                val rating = store.rating
                if (rating != null && rating >= 4.2) score += 6
                if (store.isOpenNow == true) score += 4

                // 6. Helpful metadata tiebreaker
                if (store.address.isNotBlank() && store.address != "Ver ubicación en el mapa") score += 2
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
                    "Comercio local de moda cercano · \"$cleanQuery\""
                } else {
                    "Tienda de moda cercana · ${effectiveCategory.displayName}"
                }
            }
            store.isIndependentLocal -> "${store.shopTypeLabel} cerca de tu zona"
            else -> "${store.shopTypeLabel} a ${store.formattedDistance}"
        }
    }

    /**
     * Builds the natural-language Spanish query sent to Google Places API (New) Text Search
     * so results mirror real Google Maps searches.
     */
    fun buildGooglePlacesTextQuery(
        query: String,
        category: ShopSearchCategory
    ): String {
        val clean = query.trim()
        val effectiveCategory = if (category == ShopSearchCategory.ALL && clean.isNotBlank()) {
            detectCategoryFromQuery(clean)
        } else {
            category
        }

        if (clean.isNotBlank()) {
            val suffix = when (effectiveCategory) {
                ShopSearchCategory.FOOTWEAR -> "zapateria tienda calzado"
                ShopSearchCategory.BAGS_ACCESSORIES -> "tienda bolsos complementos"
                ShopSearchCategory.SPORTSWEAR -> "tienda ropa deporte"
                ShopSearchCategory.VINTAGE_SECOND_HAND -> "tienda ropa vintage segunda mano"
                ShopSearchCategory.CLOTHING, ShopSearchCategory.ALL -> "tienda de ropa moda"
            }
            return "$clean $suffix"
        }

        return when (effectiveCategory) {
            ShopSearchCategory.FOOTWEAR -> "zapateria tienda de calzado"
            ShopSearchCategory.BAGS_ACCESSORIES -> "tienda de bolsos y complementos"
            ShopSearchCategory.SPORTSWEAR -> "tienda de ropa deportiva"
            ShopSearchCategory.VINTAGE_SECOND_HAND -> "tienda de ropa vintage segunda mano"
            ShopSearchCategory.CLOTHING -> "tienda de ropa boutique moda"
            ShopSearchCategory.ALL -> "tienda de ropa zapateria boutique moda"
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
                tagline = "Moda y recogida rápida en tienda física",
                badgeText = "Click & Collect",
                searchUrl = "https://www.elcorteingles.es/search-nwx/?s=$encodedPlus",
                accentHex = 0xFF007A33,
                priorityCategories = setOf(
                    ShopSearchCategory.CLOTHING,
                    ShopSearchCategory.FOOTWEAR,
                    ShopSearchCategory.BAGS_ACCESSORIES
                )
            ),
            OnlineStoreOption(
                id = "google_shopping",
                name = "Google Shopping",
                shortCode = "GS",
                tagline = "Compara precios en cientos de tiendas web",
                badgeText = "Comparador",
                searchUrl = "https://www.google.com/search?tbm=shop&q=$encodedPlus",
                accentHex = 0xFF4285F4,
                priorityCategories = setOf(ShopSearchCategory.ALL)
            )
        )

        return allStores.sortedByDescending { option ->
            if (category in option.priorityCategories) 1 else 0
        }
    }

    fun buildGoogleMapsNearbySearchUrl(
        query: String,
        userLocation: UserLocation?,
        category: ShopSearchCategory = detectCategoryFromQuery(query)
    ): String {
        val searchTerm = buildGooglePlacesTextQuery(query, category)
        val fullQuery = if (userLocation != null && !userLocation.isGps && userLocation.cityLabel.isNotBlank()) {
            "$searchTerm en ${userLocation.cityLabel}"
        } else if (userLocation != null && userLocation.isGps) {
            "$searchTerm cerca de ${userLocation.latitude},${userLocation.longitude}"
        } else {
            "$searchTerm cerca de mi"
        }

        val encoded = URLEncoder.encode(fullQuery, "UTF-8")
        return "https://www.google.com/maps/search/?api=1&query=$encoded"
    }

    /**
     * Infers the most accurate [ClothingCategory] for a purchased item description (e.g. "Botas negras" -> FOOTWEAR,
     * "Chaqueta cuero" -> OUTERWEAR, "Vaqueros anchos" -> JEANS).
     */
    fun inferClothingCategoryFromText(
        text: String,
        fallbackShopCategory: ShopSearchCategory = ShopSearchCategory.ALL
    ): ClothingCategory {
        val norm = normalize(text)
        if (norm.isBlank()) return fallbackShopCategory.toClothingCategory()

        return when {
            FOOTWEAR_KEYWORDS.any { norm.contains(it) } -> ClothingCategory.FOOTWEAR
            listOf("bolso", "mochila", "bandolera", "cartera", "rinonera", "tote", "maleta").any { norm.contains(it) } ->
                ClothingCategory.BAGS
            listOf("cinturon", "gafas", "bufanda", "gorra", "gorro", "sombrero", "collar", "anillo", "pendiente", "pulsera", "reloj", "joya").any { norm.contains(it) } ->
                ClothingCategory.ACCESSORIES
            listOf("abrigo", "chaqueta", "cazadora", "gabardina", "blazer", "americana", "chaleco", "parka", "plumifero", "chubasquero", "cortavientos").any { norm.contains(it) } ->
                ClothingCategory.OUTERWEAR
            listOf("vestido", "vestidos").any { norm.contains(it) } -> ClothingCategory.DRESSES
            listOf("mono", "monos", "peto").any { norm.contains(it) } -> ClothingCategory.JUMPSUITS
            listOf("vaquero", "vaqueros", "jean", "jeans", "denim").any { norm.contains(it) } -> ClothingCategory.JEANS
            listOf("falda", "faldas", "minifalda").any { norm.contains(it) } -> ClothingCategory.SKIRTS
            listOf("short", "shorts", "bermuda", "bermudas", "pantalon corto").any { norm.contains(it) } -> ClothingCategory.SHORTS
            listOf("pantalon", "pantalones", "legging", "leggings", "mallas", "jogger", "chino", "chandal").any { norm.contains(it) } ->
                ClothingCategory.PANTS
            listOf("sudadera", "sueter", "jersey", "cardigan", "rebeca", "hoodie", "polar").any { norm.contains(it) } ->
                ClothingCategory.SWEATERS
            listOf("camisa", "camisas", "blusa", "blusas", "polo").any { norm.contains(it) } -> ClothingCategory.SHIRTS
            listOf("camiseta", "camisetas", "t-shirt", "tshirt").any { norm.contains(it) } -> ClothingCategory.T_SHIRTS
            listOf("top", "crop", "corset", "body").any { norm.contains(it) } -> ClothingCategory.TOPS
            else -> fallbackShopCategory.toClothingCategory()
        }
    }

    /**
     * Extracts a preset color name from Spanish text (e.g. "Botas negras" -> "Negro").
     */
    fun inferColorFromText(text: String): String {
        val norm = normalize(text)
        return when {
            norm.contains("negr") -> "Negro"
            norm.contains("blanc") || norm.contains("marfil") || norm.contains("crudo") -> "Blanco"
            norm.contains("gris") || norm.contains("plata") -> "Gris"
            norm.contains("roj") || norm.contains("burdeos") || norm.contains("granate") -> "Rojo"
            norm.contains("azul") || norm.contains("marino") || norm.contains("celeste") -> "Azul"
            norm.contains("verde") || norm.contains("caqui") || norm.contains("oliva") -> "Verde"
            norm.contains("amarill") || norm.contains("mostaza") || norm.contains("dorad") -> "Amarillo"
            norm.contains("rosa") || norm.contains("fucsia") -> "Rosa"
            norm.contains("beige") || norm.contains("crema") || norm.contains("arena") || norm.contains("camel") -> "Beige"
            norm.contains("marron") || norm.contains("chocolate") || norm.contains("cuero") -> "Marrón"
            else -> ""
        }
    }
}
