package com.example.myoutfit.domain.shop

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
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
        categoryFilter: ShopSearchCategory
    ): Result<List<LocalStoreResult>>

    suspend fun geocodeCity(cityQuery: String): Result<UserLocation>

    suspend fun reverseGeocodeCity(latitude: Double, longitude: Double): String
}

class OpenStreetMapStoreService(
    private val httpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(18, TimeUnit.SECONDS)
        .writeTimeout(12, TimeUnit.SECONDS)
        .build()
) : NearbyStoreService {

    companion object {
        private const val USER_AGENT = "MyOutfit-Android/2.0 (Local Fashion Store Discovery)"
        private val OVERPASS_ENDPOINTS = listOf(
            "https://overpass-api.de/api/interpreter",
            "https://overpass.kumi.systems/api/interpreter"
        )
        private const val NOMINATIM_BASE = "https://nominatim.openstreetmap.org"
        private const val SHOP_REGEX =
            "clothes|shoes|boutique|fashion|bag|department_store|second_hand|charity|leather|sports|outdoor|accessories|jewelry"
        private val jsonParser = Json { ignoreUnknownKeys = true }
    }

    override suspend fun findNearbyStores(
        latitude: Double,
        longitude: Double,
        radiusMeters: Int,
        query: String,
        categoryFilter: ShopSearchCategory
    ): Result<List<LocalStoreResult>> = withContext(Dispatchers.IO) {
        val safeRadius = radiusMeters.coerceIn(500, 15000)
        val overpassQuery = """
            [out:json][timeout:15];
            (
              node["shop"~"^($SHOP_REGEX)$"]["name"](around:$safeRadius,$latitude,$longitude);
              way["shop"~"^($SHOP_REGEX)$"]["name"](around:$safeRadius,$latitude,$longitude);
            );
            out center 80;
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
                        originLon = longitude
                    )

                    val effectiveCategory = if (categoryFilter == ShopSearchCategory.ALL && query.isNotBlank()) {
                        StoreQueryMatcher.detectCategoryFromQuery(query)
                    } else {
                        categoryFilter
                    }

                    val filtered = if (categoryFilter != ShopSearchCategory.ALL) {
                        val matches = parsed.filter { it.osmShopType.lowercase() in categoryFilter.osmShopTags }
                        matches.ifEmpty { parsed }
                    } else {
                        parsed
                    }

                    val ranked = StoreQueryMatcher.scoreAndRankLocalStores(
                        rawStores = filtered,
                        query = query,
                        targetCategory = effectiveCategory
                    )
                    return@withContext Result.success(ranked)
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
        originLon: Double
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
                    mapsUrl = mapsUrl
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
