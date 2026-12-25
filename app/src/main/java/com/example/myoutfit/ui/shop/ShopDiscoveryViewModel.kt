package com.example.myoutfit.ui.shop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myoutfit.data.local.entity.WishlistItem
import com.example.myoutfit.data.repository.WishlistRepository
import com.example.myoutfit.domain.shop.LocalStoreResult
import com.example.myoutfit.domain.shop.NearbyStoreService
import com.example.myoutfit.domain.shop.OnlineStoreOption
import com.example.myoutfit.domain.shop.OpenStreetMapStoreService
import com.example.myoutfit.domain.shop.ShopSearchCategory
import com.example.myoutfit.domain.shop.StoreQueryMatcher
import com.example.myoutfit.domain.shop.UserLocation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ShopDiscoveryUiState(
    val searchQuery: String = "",
    val activeQuery: String = "",
    val detectedCategory: ShopSearchCategory = ShopSearchCategory.ALL,
    val selectedCategoryFilter: ShopSearchCategory = ShopSearchCategory.ALL,
    val radiusMeters: Int = 3000,
    val onlyIndependentLocal: Boolean = false,
    val userLocation: UserLocation? = null,
    val isLocating: Boolean = false,
    val isSearchingLocal: Boolean = false,
    val localStores: List<LocalStoreResult> = emptyList(),
    val onlineOptions: List<OnlineStoreOption> = StoreQueryMatcher.buildOnlineStoreOptions(""),
    val localErrorMessage: String? = null,
    val userMessage: String? = null,
    val showLocationDialog: Boolean = false,
    val recentSearches: List<String> = emptyList()
) {
    val visibleLocalStores: List<LocalStoreResult>
        get() = if (onlyIndependentLocal) {
            localStores.filter { it.isIndependentLocal }
        } else {
            localStores
        }

    val independentCount: Int
        get() = localStores.count { it.isIndependentLocal }
}

class ShopDiscoveryViewModel(
    private val nearbyStoreService: NearbyStoreService,
    private val wishlistRepository: WishlistRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShopDiscoveryUiState())
    val uiState: StateFlow<ShopDiscoveryUiState> = _uiState.asStateFlow()

    // Cached raw nearby stores for the active (lat, lon, radius) so query/category switches are instant
    private var cachedRawStores: List<LocalStoreResult> = emptyList()
    private var cachedLocationKey: String? = null

    fun onSearchQueryChange(newQuery: String) {
        _uiState.update { it.copy(searchQuery = newQuery) }
    }

    fun performSearch(queryOverride: String? = null) {
        val rawQuery = (queryOverride ?: _uiState.value.searchQuery).trim()
        val detected = StoreQueryMatcher.detectCategoryFromQuery(rawQuery)
        val online = StoreQueryMatcher.buildOnlineStoreOptions(rawQuery, detected)

        _uiState.update { state ->
            val updatedRecent = if (rawQuery.isNotBlank()) {
                (listOf(rawQuery) + state.recentSearches.filterNot { it.equals(rawQuery, ignoreCase = true) }).take(6)
            } else {
                state.recentSearches
            }
            state.copy(
                searchQuery = rawQuery,
                activeQuery = rawQuery,
                detectedCategory = detected,
                selectedCategoryFilter = if (rawQuery.isBlank()) ShopSearchCategory.ALL else detected,
                onlineOptions = online,
                recentSearches = updatedRecent
            )
        }

        val loc = _uiState.value.userLocation
        if (loc != null) {
            if (cachedRawStores.isNotEmpty() && cachedLocationKey == locationCacheKey(loc, _uiState.value.radiusMeters)) {
                applyLocalFilteringAndRanking()
            } else {
                fetchNearbyStores(loc, _uiState.value.radiusMeters)
            }
        }
    }

    fun clearSearch() {
        performSearch("")
    }

    fun onSelectCategoryFilter(category: ShopSearchCategory) {
        val query = _uiState.value.activeQuery
        val online = StoreQueryMatcher.buildOnlineStoreOptions(query, category)
        _uiState.update {
            it.copy(
                selectedCategoryFilter = category,
                onlineOptions = online
            )
        }
        if (cachedRawStores.isNotEmpty()) {
            applyLocalFilteringAndRanking()
        }
    }

    fun toggleOnlyIndependentLocal() {
        _uiState.update { it.copy(onlyIndependentLocal = !it.onlyIndependentLocal) }
    }

    fun setShowLocationDialog(show: Boolean) {
        _uiState.update { it.copy(showLocationDialog = show) }
    }

    fun setLocating(locating: Boolean) {
        _uiState.update { it.copy(isLocating = locating) }
    }

    fun onGpsCoordinatesResolved(latitude: Double, longitude: Double) {
        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLocating = false,
                    userLocation = UserLocation(
                        latitude = latitude,
                        longitude = longitude,
                        cityLabel = "Tu ubicación actual",
                        isGps = true
                    ),
                    localErrorMessage = null,
                    showLocationDialog = false
                )
            }

            // Start fetching nearby stores right away while also resolving the city name in parallel
            val radius = _uiState.value.radiusMeters
            launch {
                val cityName = nearbyStoreService.reverseGeocodeCity(latitude, longitude)
                _uiState.update { state ->
                    val current = state.userLocation
                    if (current != null && current.isGps) {
                        state.copy(userLocation = current.copy(cityLabel = cityName))
                    } else state
                }
            }

            fetchNearbyStores(
                location = UserLocation(latitude, longitude, "Tu ubicación actual", isGps = true),
                radiusMeters = radius
            )
        }
    }

    fun onGpsFailed(message: String) {
        _uiState.update {
            it.copy(
                isLocating = false,
                userMessage = message
            )
        }
    }

    fun searchByCityName(cityQuery: String) {
        val cleanCity = cityQuery.trim()
        if (cleanCity.isBlank()) {
            _uiState.update { it.copy(userMessage = "Escribe una ciudad, barrio o código postal") }
            return
        }

        viewModelScope.launch {
            _uiState.update { it.copy(isLocating = true, localErrorMessage = null) }
            val geoResult = nearbyStoreService.geocodeCity(cleanCity)
            geoResult.onSuccess { location ->
                _uiState.update {
                    it.copy(
                        isLocating = false,
                        userLocation = location,
                        showLocationDialog = false
                    )
                }
                fetchNearbyStores(location, _uiState.value.radiusMeters)
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isLocating = false,
                        userMessage = err.message ?: "No se pudo localizar \"$cleanCity\""
                    )
                }
            }
        }
    }

    fun onSelectRadius(radiusMeters: Int) {
        if (_uiState.value.radiusMeters == radiusMeters) return
        _uiState.update { it.copy(radiusMeters = radiusMeters) }
        val loc = _uiState.value.userLocation ?: return
        fetchNearbyStores(loc, radiusMeters)
    }

    fun retryLocalSearch() {
        val loc = _uiState.value.userLocation ?: return
        cachedLocationKey = null
        fetchNearbyStores(loc, _uiState.value.radiusMeters)
    }

    fun saveStoreIdeaToWishlist(
        title: String,
        storeName: String,
        url: String,
        description: String
    ) {
        viewModelScope.launch {
            val state = _uiState.value
            val cleanTitle = title.ifBlank {
                if (state.activeQuery.isNotBlank()) state.activeQuery else "Prenda en $storeName"
            }
            val item = WishlistItem(
                title = cleanTitle,
                productUrl = url,
                description = description,
                styleTags = listOfNotNull(
                    state.selectedCategoryFilter.takeIf { it != ShopSearchCategory.ALL }?.displayName
                ),
                category = state.selectedCategoryFilter.toClothingCategory().displayName,
                storeName = storeName
            )
            wishlistRepository.insertWishlistItem(item)
            _uiState.update {
                it.copy(userMessage = "Guardado en tu Lista de Deseos ($storeName)")
            }
        }
    }

    fun clearUserMessage() {
        _uiState.update { it.copy(userMessage = null) }
    }

    private fun fetchNearbyStores(location: UserLocation, radiusMeters: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSearchingLocal = true, localErrorMessage = null) }

            val result = nearbyStoreService.findNearbyStores(
                latitude = location.latitude,
                longitude = location.longitude,
                radiusMeters = radiusMeters,
                query = _uiState.value.activeQuery,
                categoryFilter = ShopSearchCategory.ALL
            )

            result.onSuccess { stores ->
                cachedRawStores = stores
                cachedLocationKey = locationCacheKey(location, radiusMeters)
                _uiState.update { it.copy(isSearchingLocal = false, localErrorMessage = null) }
                applyLocalFilteringAndRanking()
            }.onFailure { err ->
                _uiState.update {
                    it.copy(
                        isSearchingLocal = false,
                        localErrorMessage = err.message
                            ?: "No pudimos cargar los comercios cercanos ahora mismo."
                    )
                }
            }
        }
    }

    private fun applyLocalFilteringAndRanking() {
        val state = _uiState.value
        val filter = state.selectedCategoryFilter
        val filtered = if (filter != ShopSearchCategory.ALL) {
            val exact = cachedRawStores.filter { it.osmShopType.lowercase() in filter.osmShopTags }
            exact.ifEmpty { cachedRawStores }
        } else {
            cachedRawStores
        }

        val ranked = StoreQueryMatcher.scoreAndRankLocalStores(
            rawStores = filtered,
            query = state.activeQuery,
            targetCategory = if (filter == ShopSearchCategory.ALL) state.detectedCategory else filter
        )

        _uiState.update { it.copy(localStores = ranked) }
    }

    private fun locationCacheKey(location: UserLocation, radiusMeters: Int): String {
        val latRound = (location.latitude * 1000).toInt()
        val lonRound = (location.longitude * 1000).toInt()
        return "${latRound}_${lonRound}_$radiusMeters"
    }
}

class ShopDiscoveryViewModelFactory(
    private val wishlistRepository: WishlistRepository,
    private val nearbyStoreService: NearbyStoreService = OpenStreetMapStoreService()
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ShopDiscoveryViewModel::class.java)) {
            return ShopDiscoveryViewModel(
                nearbyStoreService = nearbyStoreService,
                wishlistRepository = wishlistRepository
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
