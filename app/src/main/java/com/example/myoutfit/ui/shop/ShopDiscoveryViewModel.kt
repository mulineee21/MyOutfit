package com.example.myoutfit.ui.shop

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.myoutfit.data.local.entity.ClothingCategory
import com.example.myoutfit.data.local.entity.ClothingItem
import com.example.myoutfit.data.local.entity.StorePurchase
import com.example.myoutfit.data.local.entity.WishlistItem
import com.example.myoutfit.data.local.preferences.UserPreferencesRepository
import com.example.myoutfit.data.repository.ClothingRepository
import com.example.myoutfit.data.repository.StorePurchaseRepository
import com.example.myoutfit.data.repository.WishlistRepository
import com.example.myoutfit.domain.shop.HybridNearbyStoreService
import com.example.myoutfit.domain.shop.LocalStoreResult
import com.example.myoutfit.domain.shop.NearbyStoreService
import com.example.myoutfit.domain.shop.OnlineStoreOption
import com.example.myoutfit.domain.shop.ShopSearchCategory
import com.example.myoutfit.domain.shop.StoreDataSource
import com.example.myoutfit.domain.shop.StoreQueryMatcher
import com.example.myoutfit.domain.shop.UserLocation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PurchaseDraft(
    val storeName: String,
    val isOnline: Boolean,
    val storeLocationOrUrl: String = "",
    val suggestedItemName: String = "",
    val suggestedCategory: ClothingCategory = ClothingCategory.TOPS,
    val suggestedColor: String = ""
)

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
    val activeDataSource: StoreDataSource = StoreDataSource.OPEN_STREET_MAP,
    val dataSourceFallbackNote: String? = null,
    val googlePlacesApiKey: String = "",
    val showGooglePlacesDialog: Boolean = false,
    val localErrorMessage: String? = null,
    val userMessage: String? = null,
    val showLocationDialog: Boolean = false,
    val recentSearches: List<String> = emptyList(),
    val purchases: List<StorePurchase> = emptyList(),
    val activePurchaseDraft: PurchaseDraft? = null,
    val showPurchaseHistoryDialog: Boolean = false
) {
    val visibleLocalStores: List<LocalStoreResult>
        get() = if (onlyIndependentLocal) {
            localStores.filter { it.isIndependentLocal }
        } else {
            localStores
        }

    val independentCount: Int
        get() = localStores.count { it.isIndependentLocal }

    val hasGooglePlacesKey: Boolean
        get() = googlePlacesApiKey.isNotBlank()
}

class ShopDiscoveryViewModel(
    private val nearbyStoreService: NearbyStoreService,
    private val wishlistRepository: WishlistRepository,
    private val userPreferencesRepository: UserPreferencesRepository? = null,
    private val clothingRepository: ClothingRepository? = null,
    private val storePurchaseRepository: StorePurchaseRepository? = null
) : ViewModel() {

    private val _uiState = MutableStateFlow(ShopDiscoveryUiState())
    val uiState: StateFlow<ShopDiscoveryUiState> = _uiState.asStateFlow()

    // Cached raw OSM nearby stores for the active (lat, lon, radius) so OpenStreetMap filtering is instant
    private var cachedOsmRawStores: List<LocalStoreResult> = emptyList()
    private var cachedOsmLocationKey: String? = null

    init {
        userPreferencesRepository?.let { prefsRepo ->
            viewModelScope.launch {
                prefsRepo.userPreferencesFlow.collect { prefs ->
                    val previousKey = _uiState.value.googlePlacesApiKey
                    val newKey = prefs.googlePlacesApiKey.trim()
                    if (newKey != previousKey) {
                        _uiState.update { it.copy(googlePlacesApiKey = newKey) }
                        val loc = _uiState.value.userLocation
                        if (loc != null && newKey.isNotBlank()) {
                            fetchNearbyStores(loc, _uiState.value.radiusMeters)
                        }
                    }
                }
            }
        }

        storePurchaseRepository?.let { purchaseRepo ->
            viewModelScope.launch {
                purchaseRepo.getAllPurchases().collect { list ->
                    _uiState.update { it.copy(purchases = list) }
                }
            }
        }
    }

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
            // If Google Places is active, query Google Maps directly for the exact search text
            if (_uiState.value.hasGooglePlacesKey) {
                fetchNearbyStores(loc, _uiState.value.radiusMeters)
            } else if (cachedOsmRawStores.isNotEmpty() && cachedOsmLocationKey == locationCacheKey(loc, _uiState.value.radiusMeters)) {
                applyOsmFilteringAndRanking()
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
        val loc = _uiState.value.userLocation
        if (_uiState.value.hasGooglePlacesKey && loc != null) {
            fetchNearbyStores(loc, _uiState.value.radiusMeters)
        } else if (cachedOsmRawStores.isNotEmpty()) {
            applyOsmFilteringAndRanking()
        }
    }

    fun toggleOnlyIndependentLocal() {
        _uiState.update { it.copy(onlyIndependentLocal = !it.onlyIndependentLocal) }
    }

    fun setShowLocationDialog(show: Boolean) {
        _uiState.update { it.copy(showLocationDialog = show) }
    }

    fun setShowGooglePlacesDialog(show: Boolean) {
        _uiState.update { it.copy(showGooglePlacesDialog = show) }
    }

    fun setShowPurchaseHistoryDialog(show: Boolean) {
        _uiState.update { it.copy(showPurchaseHistoryDialog = show) }
    }

    fun openPurchaseDialogForLocalStore(store: LocalStoreResult) {
        val state = _uiState.value
        val suggestedName = state.activeQuery.trim()
        val inferredCategory = StoreQueryMatcher.inferClothingCategoryFromText(
            text = suggestedName,
            fallbackShopCategory = when (store.osmShopType.lowercase()) {
                "shoes", "shoe_store" -> ShopSearchCategory.FOOTWEAR
                "bag", "leather", "accessories" -> ShopSearchCategory.BAGS_ACCESSORIES
                else -> state.selectedCategoryFilter
            }
        )
        _uiState.update {
            it.copy(
                activePurchaseDraft = PurchaseDraft(
                    storeName = store.name,
                    isOnline = false,
                    storeLocationOrUrl = store.address,
                    suggestedItemName = suggestedName,
                    suggestedCategory = inferredCategory,
                    suggestedColor = StoreQueryMatcher.inferColorFromText(suggestedName)
                )
            )
        }
    }

    fun openPurchaseDialogForOnlineStore(option: OnlineStoreOption) {
        val state = _uiState.value
        val suggestedName = state.activeQuery.trim()
        val inferredCategory = StoreQueryMatcher.inferClothingCategoryFromText(
            text = suggestedName,
            fallbackShopCategory = state.selectedCategoryFilter
        )
        _uiState.update {
            it.copy(
                activePurchaseDraft = PurchaseDraft(
                    storeName = option.name,
                    isOnline = true,
                    storeLocationOrUrl = option.searchUrl,
                    suggestedItemName = suggestedName,
                    suggestedCategory = inferredCategory,
                    suggestedColor = StoreQueryMatcher.inferColorFromText(suggestedName)
                )
            )
        }
    }

    fun openManualPurchaseDialog() {
        val state = _uiState.value
        val suggestedName = state.activeQuery.trim()
        _uiState.update {
            it.copy(
                activePurchaseDraft = PurchaseDraft(
                    storeName = "",
                    isOnline = false,
                    storeLocationOrUrl = state.userLocation?.cityLabel.orEmpty(),
                    suggestedItemName = suggestedName,
                    suggestedCategory = StoreQueryMatcher.inferClothingCategoryFromText(
                        suggestedName,
                        state.selectedCategoryFilter
                    ),
                    suggestedColor = StoreQueryMatcher.inferColorFromText(suggestedName)
                )
            )
        }
    }

    fun dismissPurchaseDialog() {
        _uiState.update { it.copy(activePurchaseDraft = null) }
    }

    fun registerStorePurchase(
        storeName: String,
        isOnline: Boolean,
        storeLocationOrUrl: String,
        itemName: String,
        category: ClothingCategory,
        color: String,
        styleTags: List<String>,
        price: String,
        notes: String,
        imagePath: String,
        saveToCloset: Boolean
    ) {
        val cleanStore = storeName.trim()
        val cleanItem = itemName.trim()
        if (cleanStore.isBlank() || cleanItem.isBlank()) {
            _uiState.update { it.copy(userMessage = "Indica el comercio y qué prenda has comprado") }
            return
        }

        viewModelScope.launch {
            val cleanColor = color.trim().ifBlank { "Sin especificar" }
            val cleanPrice = price.trim()
            val cleanNotes = notes.trim()
            val cleanLocation = storeLocationOrUrl.trim()

            var savedClothingId: Long? = null
            val targetClothingRepo = if (saveToCloset) clothingRepository else null
            val actuallySavedToCloset = targetClothingRepo != null

            if (targetClothingRepo != null) {
                val originLabel = if (isOnline) "Online" else "Comercio cercano"
                val description = buildString {
                    append(cleanItem)
                    append(" · Comprado en $cleanStore ($originLabel)")
                    if (cleanPrice.isNotBlank()) append(" · $cleanPrice")
                    if (cleanNotes.isNotBlank()) append(". $cleanNotes")
                }

                val clothingItem = ClothingItem(
                    imagePath = imagePath,
                    category = category,
                    color = cleanColor,
                    styleTags = styleTags.ifEmpty { listOf("Casual") },
                    description = description
                )
                savedClothingId = targetClothingRepo.insertClothingItem(clothingItem)
            }

            val purchase = StorePurchase(
                storeName = cleanStore,
                isOnline = isOnline,
                storeLocationOrUrl = cleanLocation,
                itemName = cleanItem,
                category = category,
                color = cleanColor,
                styleTags = styleTags,
                price = cleanPrice,
                notes = cleanNotes,
                imagePath = imagePath,
                savedToCloset = actuallySavedToCloset,
                clothingItemId = savedClothingId
            )

            storePurchaseRepository?.insertPurchase(purchase)

            _uiState.update {
                it.copy(
                    activePurchaseDraft = null,
                    userMessage = if (actuallySavedToCloset) {
                        "¡Compra registrada en $cleanStore y guardada en tu Armario Digital!"
                    } else {
                        "Visita y compra registrada en $cleanStore"
                    }
                )
            }
        }
    }

    fun saveExistingPurchaseToCloset(purchase: StorePurchase) {
        val repo = clothingRepository ?: return
        if (purchase.savedToCloset) return

        viewModelScope.launch {
            val originLabel = if (purchase.isOnline) "Online" else "Comercio cercano"
            val description = buildString {
                append(purchase.itemName)
                append(" · Comprado en ${purchase.storeName} ($originLabel)")
                if (purchase.price.isNotBlank()) append(" · ${purchase.price}")
                if (purchase.notes.isNotBlank()) append(". ${purchase.notes}")
            }

            val clothingId = repo.insertClothingItem(
                ClothingItem(
                    imagePath = purchase.imagePath,
                    category = purchase.category,
                    color = purchase.color.ifBlank { "Sin especificar" },
                    styleTags = purchase.styleTags.ifEmpty { listOf("Casual") },
                    description = description
                )
            )

            storePurchaseRepository?.updatePurchase(
                purchase.copy(
                    savedToCloset = true,
                    clothingItemId = clothingId
                )
            )

            _uiState.update {
                it.copy(userMessage = "\"${purchase.itemName}\" añadida a tu Armario Digital")
            }
        }
    }

    fun deletePurchase(purchase: StorePurchase) {
        viewModelScope.launch {
            storePurchaseRepository?.deletePurchase(purchase)
            _uiState.update {
                it.copy(userMessage = "Registro de compra eliminado")
            }
        }
    }

    fun saveGooglePlacesApiKey(apiKey: String) {
        val cleanKey = apiKey.trim()
        viewModelScope.launch {
            userPreferencesRepository?.updateGooglePlacesApiKey(cleanKey)
            _uiState.update {
                it.copy(
                    googlePlacesApiKey = cleanKey,
                    showGooglePlacesDialog = false,
                    dataSourceFallbackNote = null,
                    userMessage = if (cleanKey.isNotBlank()) {
                        "Clave de Google Maps guardada. Actualizando comercios cercanos..."
                    } else {
                        "Clave eliminada. Usando OpenStreetMap gratuito."
                    }
                )
            }
            val loc = _uiState.value.userLocation
            if (loc != null) {
                cachedOsmLocationKey = null
                fetchNearbyStores(loc, _uiState.value.radiusMeters)
            }
        }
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
        cachedOsmLocationKey = null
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
            _uiState.update {
                it.copy(
                    isSearchingLocal = true,
                    localErrorMessage = null,
                    dataSourceFallbackNote = null
                )
            }

            val state = _uiState.value
            val categoryForService = if (state.hasGooglePlacesKey) {
                state.selectedCategoryFilter
            } else {
                ShopSearchCategory.ALL
            }

            val result = nearbyStoreService.findNearbyStores(
                latitude = location.latitude,
                longitude = location.longitude,
                radiusMeters = radiusMeters,
                query = state.activeQuery,
                categoryFilter = categoryForService,
                googlePlacesApiKey = state.googlePlacesApiKey
            )

            result.onSuccess { response ->
                if (response.dataSource == StoreDataSource.GOOGLE_PLACES) {
                    _uiState.update {
                        it.copy(
                            isSearchingLocal = false,
                            localErrorMessage = null,
                            localStores = response.stores,
                            activeDataSource = StoreDataSource.GOOGLE_PLACES,
                            dataSourceFallbackNote = response.fallbackNote
                        )
                    }
                } else {
                    cachedOsmRawStores = response.stores
                    cachedOsmLocationKey = locationCacheKey(location, radiusMeters)
                    _uiState.update {
                        it.copy(
                            isSearchingLocal = false,
                            localErrorMessage = null,
                            activeDataSource = StoreDataSource.OPEN_STREET_MAP,
                            dataSourceFallbackNote = response.fallbackNote
                        )
                    }
                    applyOsmFilteringAndRanking()
                }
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

    private fun applyOsmFilteringAndRanking() {
        val state = _uiState.value
        val filter = state.selectedCategoryFilter
        val filtered = StoreQueryMatcher.filterStoresForCategory(
            stores = cachedOsmRawStores,
            categoryFilter = filter,
            query = state.activeQuery
        )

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
    private val nearbyStoreService: NearbyStoreService = HybridNearbyStoreService(),
    private val userPreferencesRepository: UserPreferencesRepository? = null,
    private val clothingRepository: ClothingRepository? = null,
    private val storePurchaseRepository: StorePurchaseRepository? = null
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(ShopDiscoveryViewModel::class.java)) {
            return ShopDiscoveryViewModel(
                nearbyStoreService = nearbyStoreService,
                wishlistRepository = wishlistRepository,
                userPreferencesRepository = userPreferencesRepository,
                clothingRepository = clothingRepository,
                storePurchaseRepository = storePurchaseRepository
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
    }
}
