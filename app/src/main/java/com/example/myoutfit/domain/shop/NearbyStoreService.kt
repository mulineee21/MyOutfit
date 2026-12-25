package com.example.myoutfit.domain.shop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonObject
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

interface NearbyStoreService {
    suspend fun findNearbyStores(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int,
        query: String,
        categoryFilter: ShopSearchCategory,
        googlePlacesApiKey: String = ""
    ): Result<LocalStoreSearchResponse>

    suspend fun geocodeCity(cityQuery: String): Result<UserLocation>

    suspend fun reverseGeocodeCity(latitude: Double, longitude: Double): String
}

/**
 * Hybrid store discovery engine:
 * - When a Google Places API (New) key is configured, queries Google Maps Places directly so
 *   users get the exact same real stores, ratings, and open status as Google Maps (still ranked
 *   local-commerce first).
 * - Otherwise (or if Google Places fails), uses OpenStreetMap Overpass with strict anti-bazaar
 *   and fashion-only filtering.
 */
class HybridNearbyStoreService(
    private val googlePlacesService: GooglePlacesStoreService = GooglePlacesStoreService(),
    private val openStreetMapService: OpenStreetMapStoreService = OpenStreetMapStoreService()
) : NearbyStoreService {

    override suspend fun findNearbyStores(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int,
        query: String,
        categoryFilter: ShopSearchCategory,
        googlePlacesApiKey: String
    ): Result<LocalStoreSearchResponse> {
        val trimmedKey = googlePlacesApiKey.trim()
        if (trimmedKey.isNotBlank()) {
            val googleResult = googlePlacesService.findNearbyStores(
                latitude = latitude,
                longitude = longitude,
                radiusMeters = radiusMeters,
                query = query,
                categoryFilter = categoryFilter,
                googlePlacesApiKey = trimmedKey
            )
            if (googleResult.isSuccess) {
                return googleResult
            }

            // Fallback seamlessly to OpenStreetMap if Google Places failed (invalid key, quota, etc.)
            val googleErr = googleResult.exceptionOrNull()?.message
            val osmFallback = openStreetMapService.findNearbyStores(
                latitude = latitude,
                longitude = longitude,
                radiusMeters = radiusMeters,
                query = query,
                categoryFilter = categoryFilter
            )
            return osmFallback.map { resp ->
                resp.copy(
                    fallbackNote = "No se pudo conectar con Google Places (${googleErr ?: "revisa tu clave"}). Mostrando OpenStreetMap."
                )
            }
        }

        return openStreetMapService.findNearbyStores(
            latitude = latitude,
            longitude = longitude,
            radiusMeters = radiusMeters,
            query = query,
            categoryFilter = categoryFilter
        )
    }

    override suspend fun geocodeCity(cityQuery: String): Result<UserLocation> =
        openStreetMapService.geocodeCity(cityQuery)

    override suspend fun reverseGeocodeCity(latitude: Double, longitude: Double): String =
        openStreetMapService.reverseGeocodeCity(latitude, longitude)
}

/**
 * Queries Google Places API (New) Text Search (`places:searchText`) for real Google Maps store
 * listings, ratings, opening status, and verified Google Maps URLs.
 */
class GooglePlacesStoreService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()
) : NearbyStoreService {

    companion object {
        private const val PLACES_SEARCH_TEXT_URL = "https://places.googleapis.com/v1/places:searchText"
        private const val FIELD_MASK =
            "places.id,places.displayName,places.formattedAddress,places.shortFormattedAddress," +
                "places.location,places.primaryType,places.primaryTypeDisplayName,places.types," +
                "places.rating,places.userRatingCount,places.regularOpeningHours.openNow," +
                "places.websiteUri,places.googleMapsUri,places.nationalPhoneNumber"
        private val jsonParser = Json { ignoreUnknownKeys = true }
    }

    override suspend fun findNearbyStores(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int,
        query: String,
        categoryFilter: ShopSearchCategory,
        googlePlacesApiKey: String
    ): Result<LocalStoreSearchResponse> = withContext(Dispatchers.IO) {
        val apiKey = googlePlacesApiKey.trim()
        if (apiKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Clave de Google Places no configurada"))
        }

        try {
            val safeRadius = radiusMeters.coerceIn(500, 15000).toDouble()
            val effectiveCategory = if (categoryFilter == ShopSearchCategory.ALL && query.isNotBlank()) {
                StoreQueryMatcher.detectCategoryFromQuery(query)
            } else {
                categoryFilter
            }
            val textQuery = StoreQueryMatcher.buildGooglePlacesTextQuery(query, effectiveCategory)

            val payload = buildJsonObject {
                put("textQuery", textQuery)
                put("languageCode", "es")
                put("maxResultCount", 20)
                putJsonObject("locationBias") {
                    putJsonObject("circle") {
                        putJsonObject("center") {
                            put("latitude", latitude)
                            put("longitude", longitude)
                        }
                        put("radius", safeRadius)
                    }
                }
            }.toString()

            val request = Request.Builder()
                .url(PLACES_SEARCH_TEXT_URL)
                .header("Content-Type", "application/json; charset=utf-8")
                .header("X-Goog-Api-Key", apiKey)
                .header("X-Goog-FieldMask", FIELD_MASK)
                .post(payload.toRequestBody("application/json; charset=utf-8".toMediaType()))
                .build()

            httpClient.newCall(request).execute().use { response ->
                val body = response.body.string()
                if (!response.isSuccessful) {
                    val apiMsg = extractGoogleApiError(body) ?: "HTTP ${response.code}"
                    return@withContext Result.failure(IllegalStateException(apiMsg))
                }

                val parsed = parseGooglePlacesResponse(
                    jsonBody = body,
                    originLat = latitude,
                    originLon = longitude,
                    maxDistanceMeters = (radiusMeters * 1.6).toInt().coerceAtLeast(radiusMeters + 1500),
                    userQuery = query
                )

                val ranked = StoreQueryMatcher.scoreAndRankLocalStores(
                    rawStores = parsed,
                    query = query,
                    targetCategory = effectiveCategory
                )

                Result.success(
                    LocalStoreSearchResponse(
                        stores = ranked,
                        dataSource = StoreDataSource.GOOGLE_PLACES
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    internal fun parseGooglePlacesResponse(
        jsonBody: String,
        originLat: Double,
        originLon: Double,
        maxDistanceMeters: Int = 15000,
        userQuery: String = ""
    ): List<LocalStoreResult> {
        val root = jsonParser.parseToJsonElement(jsonBody).jsonObject
        val places = root["places"] as? JsonArray ?: return emptyList()
        val results = mutableListOf<LocalStoreResult>()

        places.forEachIndexed { idx, element ->
            val place = element as? JsonObject ?: return@forEachIndexed
            val displayNameObj = place["displayName"] as? JsonObject
            val name = displayNameObj?.get("text")?.jsonPrimitive?.contentOrNull?.trim().orEmpty()
            if (name.isBlank()) return@forEachIndexed

            val locObj = place["location"] as? JsonObject ?: return@forEachIndexed
            val lat = locObj["latitude"]?.jsonPrimitive?.doubleOrNull ?: return@forEachIndexed
            val lon = locObj["longitude"]?.jsonPrimitive?.doubleOrNull ?: return@forEachIndexed

            val distance = StoreQueryMatcher.computeDistanceMeters(originLat, originLon, lat, lon)
            if (distance > maxDistanceMeters) return@forEachIndexed

            val primaryType = place["primaryType"]?.jsonPrimitive?.contentOrNull?.lowercase().orEmpty()
            val extraTypes = (place["types"] as? JsonArray)
                ?.mapNotNull { it.jsonPrimitive.contentOrNull?.lowercase() }
                .orEmpty()

            val mappedShopType = mapGoogleTypeToShopType(primaryType, extraTypes, name)

            if (!StoreQueryMatcher.isValidFashionStore(
                    name = name,
                    shopType = mappedShopType,
                    extraTypes = extraTypes + listOfNotNull(primaryType.takeIf { it.isNotBlank() }),
                    userQuery = userQuery
                )
            ) {
                return@forEachIndexed
            }

            val isIndependent = StoreQueryMatcher.isIndependentLocalShop(name)
            val googleTypeDisplay = (place["primaryTypeDisplayName"] as? JsonObject)
                ?.get("text")?.jsonPrimitive?.contentOrNull?.trim()
            val shopTypeLabel = googleTypeDisplay?.takeIf { it.isNotBlank() }
                ?: StoreQueryMatcher.shopTypeToSpanishLabel(mappedShopType, isIndependent)

            val address = place["shortFormattedAddress"]?.jsonPrimitive?.contentOrNull?.trim()
                ?.takeIf { it.isNotBlank() }
                ?: place["formattedAddress"]?.jsonPrimitive?.contentOrNull?.trim()
                ?: "Ver ubicación en Google Maps"

            val rating = place["rating"]?.jsonPrimitive?.doubleOrNull
            val reviewCount = place["userRatingCount"]?.jsonPrimitive?.intOrNull
            val isOpenNow = (place["regularOpeningHours"] as? JsonObject)
                ?.get("openNow")?.jsonPrimitive?.booleanOrNull

            val website = place["websiteUri"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            val phone = place["nationalPhoneNumber"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
            val mapsUrl = place["googleMapsUri"]?.jsonPrimitive?.contentOrNull?.trim()?.takeIf { it.isNotBlank() }
                ?: "https://www.google.com/maps/search/?api=1&query=${URLEncoder.encode("$name $address", "UTF-8")}"

            val placeId = place["id"]?.jsonPrimitive?.contentOrNull ?: "gp_$idx"

            results.add(
                LocalStoreResult(
                    id = "gp_$placeId",
                    name = name,
                    osmShopType = mappedShopType,
                    shopTypeLabel = shopTypeLabel,
                    isIndependentLocal = isIndependent,
                    address = address,
                    distanceMeters = distance,
                    latitude = lat,
                    longitude = lon,
                    openingHours = when (isOpenNow) {
                        true -> "Abierto ahora"
                        false -> "Cerrado ahora"
                        null -> null
                    },
                    phone = phone,
                    website = website,
                    mapsUrl = mapsUrl,
                    rating = rating,
                    reviewCount = reviewCount,
                    isOpenNow = isOpenNow,
                    dataSource = StoreDataSource.GOOGLE_PLACES,
                    tagsSummary = googleTypeDisplay
                )
            )
        }

        return results
    }

    private fun mapGoogleTypeToShopType(
        primaryType: String,
        extraTypes: List<String>,
        name: String
    ): String {
        val normName = StoreQueryMatcher.normalize(name)
        return when {
            primaryType == "shoe_store" || "shoe_store" in extraTypes -> "shoes"
            primaryType == "sporting_goods_store" -> "sports"
            normName.contains("vintage") || normName.contains("segunda mano") -> "second_hand"
            normName.contains("bolso") || normName.contains("marroquineria") -> "bag"
            primaryType == "boutique" || normName.contains("boutique") -> "boutique"
            primaryType == "clothing_store" || "clothing_store" in extraTypes -> "clothes"
            primaryType == "department_store" -> "department_store"
            else -> primaryType.ifBlank { "clothes" }
        }
    }

    private fun extractGoogleApiError(body: String): String? {
        return try {
            val root = jsonParser.parseToJsonElement(body).jsonObject
            (root["error"] as? JsonObject)?.get("message")?.jsonPrimitive?.contentOrNull
        } catch (_: Exception) {
            null
        }
    }

    override suspend fun geocodeCity(cityQuery: String): Result<UserLocation> =
        Result.failure(UnsupportedOperationException("Use OpenStreetMapStoreService for geocoding"))

    override suspend fun reverseGeocodeCity(latitude: Double, longitude: Double): String =
        "Tu ubicación actual"
}

class OpenStreetMapStoreService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()
) : NearbyStoreService {

    companion object {
        private const val USER_AGENT = "MyOutfit-Android/2.1 (Local Fashion Store Discovery)"
        private val OVERPASS_ENDPOINTS = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter"
        )
        private const val NOMINATIM_BASE = "https://nominatim.openstreetmap.org"
        // Strict fashion-only OSM shop tags (explicitly excluding department_store/variety_store/charity that bring in bazaars)
        private const val SHOP_REGEX =
            "clothes|shoes|boutique|fashion|bag|second_hand|vintage|leather|sports|outdoor|accessories"
        private val jsonParser = Json { ignoreUnknownKeys = true }
    }

    override suspend fun findNearbyStores(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int,
        query: String,
        categoryFilter: ShopSearchCategory,
        googlePlacesApiKey: String
    ): Result<LocalStoreSearchResponse> = withContext(Dispatchers.IO) {
        val safeRadius = radiusMeters.coerceIn(500, 15000)
        val overpassQuery = """
            [out:json][timeout:15];
            (
              node["shop"~"^($SHOP_REGEX)$"]["name"](around:$safeRadius,$latitude,$longitude);
              way["shop"~"^($SHOP_REGEX)$"]["name"](around:$safeRadius,$latitude,$longitude);
            );
            out center 90;
        """.trimIndent()

        var lastError: Throwable? = null

        for (endpoint in OVERPASS_ENDPOINTS) {
            try {
                val formBody = ("data=" + URLEncoder.encode(overpassQuery, "UTF-8"))
                    .toRequestBody("application/x-www-form-urlencoded; charset=utf-8".toMediaType())

                val request = Request.Builder()
                    .url(endpoint)
                    .header("User-Agent", USER_AGENT)
                    .header("Accept", "application/json")
                    .post(formBody)
                    .build()

                httpClient.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) {
                        lastError = IllegalStateException("HTTP ${response.code} en $endpoint")
                        return@use
                    }

                    val body = response.body.string()
                    val parsed = parseOverpassResponse(
                        jsonBody = body,
                        originLat = latitude,
                        originLon = longitude,
                        userQuery = query
                    )

                    val effectiveCategory = if (categoryFilter == ShopSearchCategory.ALL && query.isNotBlank()) {
                        StoreQueryMatcher.detectCategoryFromQuery(query)
                    } else {
                        categoryFilter
                    }

                    val filtered = StoreQueryMatcher.filterStoresForCategory(
                        stores = parsed,
                        categoryFilter = categoryFilter,
                        query = query
                    )

                    val ranked = StoreQueryMatcher.scoreAndRankLocalStores(
                        rawStores = filtered,
                        query = query,
                        targetCategory = effectiveCategory
                    )
                    return@withContext Result.success(
                        LocalStoreSearchResponse(
                            stores = ranked,
                            dataSource = StoreDataSource.OPEN_STREET_MAP
                        )
                    )
                }
            } catch (e: Exception) {
                lastError = e
            }
        }

        Result.failure(
            lastError ?: IllegalStateException("No se pudo conectar con el mapa de comercios cercanos")
        )
    }

    override suspend fun geocodeCity(cityQuery: String): Result<UserLocation> = withContext(Dispatchers.IO) {
        try {
            val encoded = URLEncoder.encode(cityQuery.trim(), "UTF-8")
            val url = "$NOMINATIM_BASE/search?format=json&limit=1&addressdetails=1&q=$encoded"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept-Language", "es")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    return@withContext Result.failure(IllegalStateException("Error buscando ciudad (${response.code})"))
                }
                val body = response.body.string()
                val array = jsonParser.parseToJsonElement(body).jsonArray
                if (array.isEmpty()) {
                    return@withContext Result.failure(IllegalArgumentException("No encontramos \"$cityQuery\". Prueba con otra ciudad o código postal."))
                }

                val first = array[0].jsonObject
                val lat = first["lat"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()
                    ?: return@withContext Result.failure(IllegalStateException("Coordenadas inválidas"))
                val lon = first["lon"]?.jsonPrimitive?.contentOrNull?.toDoubleOrNull()
                    ?: return@withContext Result.failure(IllegalStateException("Coordenadas inválidas"))
                val label = extractShortCityLabel(first) ?: cityQuery.trim()

                Result.success(
                    UserLocation(
                        latitude = lat,
                        longitude = lon,
                        cityLabel = label,
                        isGps = false
                    )
                )
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun reverseGeocodeCity(latitude: Double, longitude: Double): String = withContext(Dispatchers.IO) {
        try {
            val url = "$NOMINATIM_BASE/reverse?format=json&zoom=14&addressdetails=1&lat=$latitude&lon=$longitude"
            val request = Request.Builder()
                .url(url)
                .header("User-Agent", USER_AGENT)
                .header("Accept-Language", "es")
                .get()
                .build()

            httpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) return@withContext "Tu ubicación actual"
                val obj = jsonParser.parseToJsonElement(response.body.string()).jsonObject
                extractShortCityLabel(obj) ?: "Tu ubicación actual"
            }
        } catch (_: Exception) {
            "Tu ubicación actual"
        }
    }

    internal fun parseOverpassResponse(
        jsonBody: String,
        originLat: Double,
        originLon: Double,
        userQuery: String = ""
    ): List<LocalStoreResult> {
        val root = jsonParser.parseToJsonElement(jsonBody).jsonObject
        val elements = root["elements"] as? JsonArray ?: return emptyList()
        val seenKeys = mutableSetOf<String>()
        val results = mutableListOf<LocalStoreResult>()

        elements.forEachIndexed { index, element ->
            val el = element as? JsonObject ?: return@forEachIndexed
            val tags = el["tags"] as? JsonObject ?: return@forEachIndexed
            val name = tags.str("name").trim()
            if (name.isBlank()) return@forEachIndexed

            val shopType = tags.str("shop").ifBlank { "clothes" }.trim().lowercase()
            val clothesSubtag = tags.str("clothes").trim().takeIf { it.isNotBlank() }
            val descriptionTag = tags.str("description").trim().takeIf { it.isNotBlank() }

            // Strictly discard Chinese bazaars, variety stores, workwear, supermarkets, repair shops, etc.
            if (!StoreQueryMatcher.isValidFashionStore(
                    name = name,
                    shopType = shopType,
                    clothesSubtag = listOfNotNull(clothesSubtag, descriptionTag).joinToString(" "),
                    userQuery = userQuery
                )
            ) {
                return@forEachIndexed
            }

            val center = el["center"] as? JsonObject
            val lat = el["lat"]?.jsonPrimitive?.doubleOrNull
                ?: center?.get("lat")?.jsonPrimitive?.doubleOrNull
                ?: Double.NaN
            val lon = el["lon"]?.jsonPrimitive?.doubleOrNull
                ?: center?.get("lon")?.jsonPrimitive?.doubleOrNull
                ?: Double.NaN
            if (lat.isNaN() || lon.isNaN()) return@forEachIndexed

            val distance = StoreQueryMatcher.computeDistanceMeters(originLat, originLon, lat, lon)
            // Deduplicate identical store names located at virtually the same spot (node + building way)
            val dedupKey = "${StoreQueryMatcher.normalize(name)}_${distance / 80}"
            if (!seenKeys.add(dedupKey)) return@forEachIndexed

            val brand = tags.str("brand").takeIf { it.isNotBlank() }
            val isIndependent = StoreQueryMatcher.isIndependentLocalShop(name, brand)
            val typeLabel = StoreQueryMatcher.shopTypeToSpanishLabel(shopType, isIndependent)

            val street = tags.str("addr:street").trim()
            val houseNum = tags.str("addr:housenumber").trim()
            val city = tags.str("addr:city").trim()
            val address = buildString {
                if (street.isNotBlank()) {
                    append(street)
                    if (houseNum.isNotBlank()) append(", $houseNum")
                    if (city.isNotBlank()) append(" · $city")
                } else if (city.isNotBlank()) {
                    append(city)
                } else {
                    append("Ver ubicación en el mapa")
                }
            }

            val openingHours = tags.str("opening_hours").trim().takeIf { it.isNotBlank() }
            val phone = tags.str("phone")
                .ifBlank { tags.str("contact:phone") }
                .trim()
                .takeIf { it.isNotBlank() }

            val rawWebsite = tags.str("website")
                .ifBlank { tags.str("contact:website") }
                .trim()
            val website = rawWebsite.takeIf { it.isNotBlank() }?.let { url ->
                if (url.startsWith("http://") || url.startsWith("https://")) url else "https://$url"
            }

            val encodedStoreQuery = URLEncoder.encode("$name $street".trim(), "UTF-8")
            val mapsUrl = "https://www.google.com/maps/search/?api=1&query=$encodedStoreQuery"

            val elementType = el.str("type").ifBlank { "n" }
            val elementId = el["id"]?.jsonPrimitive?.longOrNull ?: index.toLong()

            results.add(
                LocalStoreResult(
                    id = "${elementType}_$elementId",
                    name = name,
                    osmShopType = shopType,
                    shopTypeLabel = typeLabel,
                    isIndependentLocal = isIndependent,
                    address = address,
                    distanceMeters = distance,
                    latitude = lat,
                    longitude = lon,
                    openingHours = openingHours,
                    phone = phone,
                    website = website,
                    mapsUrl = mapsUrl,
                    dataSource = StoreDataSource.OPEN_STREET_MAP,
                    tagsSummary = clothesSubtag
                )
            )
        }

        return results
    }

    private fun extractShortCityLabel(nominatimObj: JsonObject): String? {
        val address = nominatimObj["address"] as? JsonObject
        if (address != null) {
            val neighbourhood = address.str("suburb")
                .ifBlank { address.str("neighbourhood") }
                .ifBlank { address.str("quarter") }
            val city = address.str("city")
                .ifBlank { address.str("town") }
                .ifBlank { address.str("village") }
                .ifBlank { address.str("municipality") }
            if (neighbourhood.isNotBlank() && city.isNotBlank() && !neighbourhood.equals(city, ignoreCase = true)) {
                return "$neighbourhood, $city"
            }
            if (city.isNotBlank()) return city
        }
        val display = nominatimObj.str("display_name").trim()
        return display.split(",").take(2).joinToString(",").trim().takeIf { it.isNotBlank() }
    }

    private fun JsonObject.str(key: String): String {
        return this[key]?.jsonPrimitive?.contentOrNull.orEmpty()
    }
}
