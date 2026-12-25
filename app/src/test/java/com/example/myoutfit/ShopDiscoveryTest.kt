package com.example.myoutfit

import android.content.Context
import com.example.myoutfit.data.local.entity.ClothingCategory
import com.example.myoutfit.data.local.entity.ClothingItem
import com.example.myoutfit.data.local.entity.StorePurchase
import com.example.myoutfit.data.local.entity.WishlistItem
import com.example.myoutfit.data.repository.ClothingRepository
import com.example.myoutfit.data.repository.StorePurchaseRepository
import com.example.myoutfit.data.repository.WishlistRepository
import com.example.myoutfit.domain.shop.GooglePlacesStoreService
import com.example.myoutfit.domain.shop.LocalStoreResult
import com.example.myoutfit.domain.shop.LocalStoreSearchResponse
import com.example.myoutfit.domain.shop.NearbyStoreService
import com.example.myoutfit.domain.shop.OpenStreetMapStoreService
import com.example.myoutfit.domain.shop.ShopSearchCategory
import com.example.myoutfit.domain.shop.StoreDataSource
import com.example.myoutfit.domain.shop.StoreQueryMatcher
import com.example.myoutfit.domain.shop.UserLocation
import com.example.myoutfit.ui.shop.ShopDiscoveryViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShopDiscoveryTest {

    private val testDispatcher = StandardTestDispatcher()

    @Before
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    // -------------------------------------------------------------------------
    // StoreQueryMatcher tests
    // -------------------------------------------------------------------------

    @Test
    fun detectCategoryFromQuery_identifiesFootwearBagsVintageSportsAndClothing() {
        assertEquals(ShopSearchCategory.FOOTWEAR, StoreQueryMatcher.detectCategoryFromQuery("botas negras"))
        assertEquals(ShopSearchCategory.FOOTWEAR, StoreQueryMatcher.detectCategoryFromQuery("Zapatillas blancas plataforma"))
        assertEquals(ShopSearchCategory.BAGS_ACCESSORIES, StoreQueryMatcher.detectCategoryFromQuery("bolso piel negro"))
        assertEquals(ShopSearchCategory.VINTAGE_SECOND_HAND, StoreQueryMatcher.detectCategoryFromQuery("chaqueta vintage 90s"))
        assertEquals(ShopSearchCategory.SPORTSWEAR, StoreQueryMatcher.detectCategoryFromQuery("leggings gym running"))
        assertEquals(ShopSearchCategory.CLOTHING, StoreQueryMatcher.detectCategoryFromQuery("abrigo lana camel"))
        assertEquals(ShopSearchCategory.ALL, StoreQueryMatcher.detectCategoryFromQuery("   "))
    }

    @Test
    fun isValidFashionStore_excludesChineseBazaarsVarietyStoresAndNonFashionShops() {
        // Bazaars & variety shops MUST be excluded even if tagged as clothes or department_store
        assertFalse(StoreQueryMatcher.isValidFashionStore("Bazar Chino Gran Asia", "department_store"))
        assertFalse(StoreQueryMatcher.isValidFashionStore("Bazar Oriental", "clothes"))
        assertFalse(StoreQueryMatcher.isValidFashionStore("Hiper Euro Multiprecio", "department_store"))
        assertFalse(StoreQueryMatcher.isValidFashionStore("Todo a 100 Centro", "clothes"))
        assertFalse(StoreQueryMatcher.isValidFashionStore("Hiper China Hogar", "clothes"))
        assertFalse(StoreQueryMatcher.isValidFashionStore("Tedi", "department_store"))
        assertFalse(StoreQueryMatcher.isValidFashionStore("Ferretería López", "hardware"))
        assertFalse(StoreQueryMatcher.isValidFashionStore("Arreglos de Ropa María", "clothes"))
        assertFalse(StoreQueryMatcher.isValidFashionStore("Ropa Laboral Uniformes Pro", "clothes", clothesSubtag = "workwear"))

        // Real fashion shops MUST be accepted
        assertTrue(StoreQueryMatcher.isValidFashionStore("Zapatería Artesanal Sol", "shoes"))
        assertTrue(StoreQueryMatcher.isValidFashionStore("Boutique La Esquina", "boutique"))
        assertTrue(StoreQueryMatcher.isValidFashionStore("Moda Urbana Valencia", "clothes"))
        assertTrue(StoreQueryMatcher.isValidFashionStore("El Corte Inglés", "department_store"))
    }

    @Test
    fun isIndependentLocalShop_distinguishesLocalShopsFromLargeChains() {
        assertTrue(StoreQueryMatcher.isIndependentLocalShop("Calzados Artesanales Sol"))
        assertTrue(StoreQueryMatcher.isIndependentLocalShop("Boutique La Esquina"))
        assertFalse(StoreQueryMatcher.isIndependentLocalShop("Zara"))
        assertFalse(StoreQueryMatcher.isIndependentLocalShop("JD Sports Centro"))
        assertFalse(StoreQueryMatcher.isIndependentLocalShop("Tienda Moda", brand = "Bershka"))
    }

    @Test
    fun filterStoresForCategory_doesNotFallbackToUnrelatedShopsWhenSearchingBoots() {
        val bagShop = LocalStoreResult(
            id = "n_bag",
            name = "Marroquinería Centro",
            osmShopType = "bag",
            shopTypeLabel = "Marroquinería y bolsos",
            isIndependentLocal = true,
            address = "Calle Mayor, 4",
            distanceMeters = 150,
            latitude = 40.4168,
            longitude = -3.7038
        )

        val filtered = StoreQueryMatcher.filterStoresForCategory(
            stores = listOf(bagShop),
            categoryFilter = ShopSearchCategory.FOOTWEAR,
            query = "botas negras"
        )

        assertTrue(filtered.isEmpty())
    }

    @Test
    fun scoreAndRankLocalStores_prioritizesNearbyIndependentSpecializedShopForBoots() {
        val localShoeShop = LocalStoreResult(
            id = "n_1",
            name = "Zapatería Artesanal Valverde",
            osmShopType = "shoes",
            shopTypeLabel = "Zapatería local",
            isIndependentLocal = true,
            address = "Calle Mayor, 14",
            distanceMeters = 280,
            latitude = 40.4168,
            longitude = -3.7038,
            mapsUrl = "https://maps.google.com/?q=1"
        )
        val distantChainShoes = LocalStoreResult(
            id = "n_2",
            name = "Foot Locker Gran Vía",
            osmShopType = "shoes",
            shopTypeLabel = "Zapatería",
            isIndependentLocal = false,
            address = "Gran Vía, 50",
            distanceMeters = 2400,
            latitude = 40.4200,
            longitude = -3.7050,
            mapsUrl = "https://maps.google.com/?q=2"
        )
        val nearbyClothesChain = LocalStoreResult(
            id = "n_3",
            name = "Zara",
            osmShopType = "clothes",
            shopTypeLabel = "Tienda de ropa",
            isIndependentLocal = false,
            address = "Calle Preciados, 10",
            distanceMeters = 300,
            latitude = 40.4170,
            longitude = -3.7040,
            mapsUrl = "https://maps.google.com/?q=3"
        )

        val ranked = StoreQueryMatcher.scoreAndRankLocalStores(
            rawStores = listOf(nearbyClothesChain, distantChainShoes, localShoeShop),
            query = "botas negras",
            targetCategory = ShopSearchCategory.FOOTWEAR
        )

        assertEquals("Zapatería Artesanal Valverde", ranked.first().name)
        assertTrue(ranked.first().relevanceScore > ranked[1].relevanceScore)
    }

    @Test
    fun buildOnlineStoreOptions_generatesEncodedSearchUrlsForMajorRetailers() {
        val options = StoreQueryMatcher.buildOnlineStoreOptions(
            query = "botas negras",
            category = ShopSearchCategory.FOOTWEAR
        )

        val names = options.map { it.name }
        assertTrue(names.contains("Amazon"))
        assertTrue(names.contains("SHEIN"))
        assertTrue(names.contains("Zalando"))
        assertTrue(names.contains("Vinted"))

        val amazon = options.first { it.id == "amazon" }
        assertTrue(amazon.searchUrl.contains("amazon.es/s?k="))
        assertTrue(amazon.searchUrl.contains("botas+negras"))

        val shein = options.first { it.id == "shein" }
        assertTrue(shein.searchUrl.contains("shein.com"))
        assertTrue(shein.searchUrl.contains("botas"))
    }

    // -------------------------------------------------------------------------
    // OpenStreetMap Overpass parser test (including anti-bazaar filtering)
    // -------------------------------------------------------------------------

    @Test
    fun parseOverpassResponse_parsesNodesWaysDeduplicatesNormalizesWebsitesAndFiltersBazaars() {
        val sampleJson = """
            {
              "elements": [
                {
                  "type": "node",
                  "id": 101,
                  "lat": 40.4170,
                  "lon": -3.7035,
                  "tags": {
                    "name": "Zapatería El Taller",
                    "shop": "shoes",
                    "addr:street": "Calle Fuencarral",
                    "addr:housenumber": "22",
                    "addr:city": "Madrid",
                    "opening_hours": "Mo-Sa 10:00-20:30",
                    "website": "www.eltallerzapatos.es"
                  }
                },
                {
                  "type": "way",
                  "id": 102,
                  "center": { "lat": 40.41701, "lon": -3.70351 },
                  "tags": {
                    "name": "Zapatería El Taller",
                    "shop": "shoes"
                  }
                },
                {
                  "type": "node",
                  "id": 150,
                  "lat": 40.4172,
                  "lon": -3.7036,
                  "tags": {
                    "name": "Bazar Chino Gran Dragón",
                    "shop": "department_store"
                  }
                },
                {
                  "type": "node",
                  "id": 151,
                  "lat": 40.4173,
                  "lon": -3.7037,
                  "tags": {
                    "name": "Hiper Asia Multiprecio",
                    "shop": "clothes"
                  }
                },
                {
                  "type": "way",
                  "id": 202,
                  "center": { "lat": 40.4200, "lon": -3.7010 },
                  "tags": {
                    "name": "Zara",
                    "shop": "clothes",
                    "brand": "Zara",
                    "addr:street": "Gran Vía",
                    "addr:housenumber": "34"
                  }
                }
              ]
            }
        """.trimIndent()

        val service = OpenStreetMapStoreService()
        val stores = service.parseOverpassResponse(
            jsonBody = sampleJson,
            originLat = 40.4168,
            originLon = -3.7038
        )

        // Both Chinese bazaars must be excluded, and Zapatería El Taller node+way deduplicated
        assertEquals(2, stores.size)
        assertTrue(stores.none { it.name.contains("Bazar") || it.name.contains("Multiprecio") })

        val localShoe = stores.first { it.name == "Zapatería El Taller" }
        assertTrue(localShoe.isIndependentLocal)
        assertEquals("Zapatería local", localShoe.shopTypeLabel)
        assertEquals("Calle Fuencarral, 22 · Madrid", localShoe.address)
        assertEquals("https://www.eltallerzapatos.es", localShoe.website)
        assertEquals("Mo-Sa 10:00-20:30", localShoe.openingHours)

        val zara = stores.first { it.name == "Zara" }
        assertFalse(zara.isIndependentLocal)
        assertEquals("Tienda de ropa", zara.shopTypeLabel)
    }

    // -------------------------------------------------------------------------
    // Google Places API (New) parser test
    // -------------------------------------------------------------------------

    @Test
    fun parseGooglePlacesResponse_extractsRatingsOpenStatusMapsUriAndFiltersBazaars() {
        val sampleGoogleJson = """
            {
              "places": [
                {
                  "id": "ChIJ123",
                  "displayName": { "text": "Calzados Artesanales Norte" },
                  "shortFormattedAddress": "C/ Mayor, 12, Madrid",
                  "location": { "latitude": 40.4171, "longitude": -3.7036 },
                  "primaryType": "shoe_store",
                  "primaryTypeDisplayName": { "text": "Zapatería" },
                  "types": ["shoe_store", "store"],
                  "rating": 4.7,
                  "userRatingCount": 134,
                  "regularOpeningHours": { "openNow": true },
                  "websiteUri": "https://calzadosnorte.es",
                  "googleMapsUri": "https://maps.google.com/?cid=12345"
                },
                {
                  "id": "ChIJ999",
                  "displayName": { "text": "Bazar Chino Estrella" },
                  "shortFormattedAddress": "C/ Alcalá, 50, Madrid",
                  "location": { "latitude": 40.4175, "longitude": -3.7039 },
                  "primaryType": "department_store",
                  "types": ["department_store", "discount_store"],
                  "rating": 3.8
                }
              ]
            }
        """.trimIndent()

        val googleService = GooglePlacesStoreService()
        val results = googleService.parseGooglePlacesResponse(
            jsonBody = sampleGoogleJson,
            originLat = 40.4168,
            originLon = -3.7038,
            userQuery = "botas negras"
        )

        assertEquals(1, results.size)
        val store = results.first()
        assertEquals("Calzados Artesanales Norte", store.name)
        assertEquals(StoreDataSource.GOOGLE_PLACES, store.dataSource)
        assertEquals(4.7, store.rating!!, 0.01)
        assertEquals(134, store.reviewCount)
        assertEquals(true, store.isOpenNow)
        assertEquals("Abierto ahora", store.openingHours)
        assertEquals("https://maps.google.com/?cid=12345", store.mapsUrl)
        assertTrue(store.isIndependentLocal)
    }

    // -------------------------------------------------------------------------
    // ShopDiscoveryViewModel tests
    // -------------------------------------------------------------------------

    @Test
    fun viewModel_searchByCityAndQuery_ranksLocalStoresFirstAndSupportsLocalOnlyFilter() = runTest {
        val fakeService = FakeNearbyStoreService()
        val fakeWishlist = FakeWishlistRepository()
        val viewModel = ShopDiscoveryViewModel(fakeService, fakeWishlist)

        viewModel.searchByCityName("Madrid")
        advanceUntilIdle()

        val afterCity = viewModel.uiState.value
        assertNotNull(afterCity.userLocation)
        assertEquals("Madrid", afterCity.userLocation?.cityLabel)
        assertEquals(2, afterCity.localStores.size)

        // Search for boots -> detects FOOTWEAR and ranks local shoe shop first
        viewModel.performSearch("botas negras")
        advanceUntilIdle()

        val afterSearch = viewModel.uiState.value
        assertEquals(ShopSearchCategory.FOOTWEAR, afterSearch.detectedCategory)
        assertEquals("Zapatería del Barrio", afterSearch.visibleLocalStores.first().name)
        assertTrue(afterSearch.onlineOptions.any { it.id == "amazon" && it.searchUrl.contains("botas+negras") })

        // Toggle "Solo comercio local" -> hides chains
        viewModel.toggleOnlyIndependentLocal()
        assertTrue(viewModel.uiState.value.onlyIndependentLocal)
        assertEquals(1, viewModel.uiState.value.visibleLocalStores.size)
        assertTrue(viewModel.uiState.value.visibleLocalStores.all { it.isIndependentLocal })
    }

    @Test
    fun viewModel_saveStoreIdeaToWishlist_persistsWishlistItem() = runTest {
        val fakeService = FakeNearbyStoreService()
        val fakeWishlist = FakeWishlistRepository()
        val viewModel = ShopDiscoveryViewModel(fakeService, fakeWishlist)

        viewModel.performSearch("botas negras")
        viewModel.saveStoreIdeaToWishlist(
            title = "botas negras (Zapatería del Barrio)",
            storeName = "Zapatería del Barrio",
            url = "https://maps.google.com/?q=zapateria",
            description = "Zapatería local · Calle Sol, 5 (250 m)"
        )
        advanceUntilIdle()

        assertEquals(1, fakeWishlist.insertedItems.size)
        val saved = fakeWishlist.insertedItems.first()
        assertEquals("Zapatería del Barrio", saved.storeName)
        assertEquals(ClothingCategory.FOOTWEAR.displayName, saved.category)
        assertTrue(viewModel.uiState.value.userMessage?.contains("Lista de Deseos") == true)
    }

    @Test
    fun inferClothingCategoryAndColorFromText_extractsAccurateDefaults() {
        assertEquals(
            ClothingCategory.FOOTWEAR,
            StoreQueryMatcher.inferClothingCategoryFromText("botas negras de piel")
        )
        assertEquals("Negro", StoreQueryMatcher.inferColorFromText("botas negras de piel"))

        assertEquals(
            ClothingCategory.JEANS,
            StoreQueryMatcher.inferClothingCategoryFromText("vaqueros azules rectos")
        )
        assertEquals("Azul", StoreQueryMatcher.inferColorFromText("vaqueros azules rectos"))

        assertEquals(
            ClothingCategory.OUTERWEAR,
            StoreQueryMatcher.inferClothingCategoryFromText("abrigo camel oversize")
        )
        assertEquals("Beige", StoreQueryMatcher.inferColorFromText("abrigo camel oversize"))

        assertEquals(
            ClothingCategory.DRESSES,
            StoreQueryMatcher.inferClothingCategoryFromText("vestido rojo satinado")
        )
        assertEquals("Rojo", StoreQueryMatcher.inferColorFromText("vestido rojo satinado"))

        assertEquals(
            ClothingCategory.BAGS,
            StoreQueryMatcher.inferClothingCategoryFromText("bolso marrón")
        )
        assertEquals("Marrón", StoreQueryMatcher.inferColorFromText("bolso marrón"))

        assertEquals(
            ClothingCategory.ACCESSORIES,
            StoreQueryMatcher.inferClothingCategoryFromText("cinturón negro")
        )
    }

    @Test
    fun viewModel_registerLocalPurchaseWithAutoCloset_persistsPurchaseAndClothingItem() = runTest {
        val fakeService = FakeNearbyStoreService()
        val fakeWishlist = FakeWishlistRepository()
        val fakeCloset = FakeClothingRepository()
        val fakePurchases = FakeStorePurchaseRepository()
        val viewModel = ShopDiscoveryViewModel(
            nearbyStoreService = fakeService,
            wishlistRepository = fakeWishlist,
            clothingRepository = fakeCloset,
            storePurchaseRepository = fakePurchases
        )

        viewModel.searchByCityName("Madrid")
        advanceUntilIdle()
        viewModel.performSearch("botas negras")
        advanceUntilIdle()

        val localStore = viewModel.uiState.value.visibleLocalStores.first()
        viewModel.openPurchaseDialogForLocalStore(localStore)
        val draft = viewModel.uiState.value.activePurchaseDraft
        assertNotNull(draft)
        assertEquals("Zapatería del Barrio", draft?.storeName)
        assertFalse(draft!!.isOnline)
        assertEquals(ClothingCategory.FOOTWEAR, draft.suggestedCategory)
        assertEquals("Negro", draft.suggestedColor)

        viewModel.registerStorePurchase(
            storeName = draft.storeName,
            isOnline = false,
            storeLocationOrUrl = draft.storeLocationOrUrl,
            itemName = "Botas Chelsea negras",
            category = ClothingCategory.FOOTWEAR,
            color = "Negro",
            styleTags = listOf("Urbano", "Casual"),
            price = "79,90 €",
            notes = "Muy cómodas, talla 41",
            imagePath = "",
            saveToCloset = true
        )
        advanceUntilIdle()

        assertEquals(1, fakeCloset.items.size)
        assertEquals(1, fakePurchases.items.size)

        val clothing = fakeCloset.items.first()
        val purchase = fakePurchases.items.first()

        assertEquals(ClothingCategory.FOOTWEAR, clothing.category)
        assertEquals("Negro", clothing.color)
        assertTrue(clothing.description.contains("Botas Chelsea negras"))
        assertTrue(clothing.description.contains("Zapatería del Barrio"))
        assertTrue(clothing.description.contains("Comercio cercano"))
        assertTrue(clothing.description.contains("79,90 €"))

        assertTrue(purchase.savedToCloset)
        assertEquals(clothing.id, purchase.clothingItemId)
        assertFalse(purchase.isOnline)
        assertEquals(1, viewModel.uiState.value.purchases.size)
        assertTrue(viewModel.uiState.value.userMessage?.contains("Armario Digital") == true)
    }

    @Test
    fun viewModel_registerOnlinePurchaseWithoutClosetThenMoveToClosetAndDelete() = runTest {
        val fakeService = FakeNearbyStoreService()
        val fakeWishlist = FakeWishlistRepository()
        val fakeCloset = FakeClothingRepository()
        val fakePurchases = FakeStorePurchaseRepository()
        val viewModel = ShopDiscoveryViewModel(
            nearbyStoreService = fakeService,
            wishlistRepository = fakeWishlist,
            clothingRepository = fakeCloset,
            storePurchaseRepository = fakePurchases
        )

        viewModel.performSearch("abrigo camel")
        advanceUntilIdle()
        val onlineOption = viewModel.uiState.value.onlineOptions.first { it.id == "amazon" }
        viewModel.openPurchaseDialogForOnlineStore(onlineOption)

        val draft = viewModel.uiState.value.activePurchaseDraft
        assertNotNull(draft)
        assertTrue(draft!!.isOnline)
        assertEquals("Amazon", draft.storeName)
        assertEquals(ClothingCategory.OUTERWEAR, draft.suggestedCategory)
        assertEquals("Beige", draft.suggestedColor)

        viewModel.registerStorePurchase(
            storeName = draft.storeName,
            isOnline = true,
            storeLocationOrUrl = draft.storeLocationOrUrl,
            itemName = "Abrigo de paño camel",
            category = ClothingCategory.OUTERWEAR,
            color = "Beige",
            styleTags = listOf("Formal"),
            price = "59 €",
            notes = "",
            imagePath = "",
            saveToCloset = false
        )
        advanceUntilIdle()

        assertEquals(0, fakeCloset.items.size)
        assertEquals(1, fakePurchases.items.size)
        assertFalse(fakePurchases.items.first().savedToCloset)

        // Move existing purchase into the digital closet
        viewModel.saveExistingPurchaseToCloset(fakePurchases.items.first())
        advanceUntilIdle()

        assertEquals(1, fakeCloset.items.size)
        assertTrue(fakeCloset.items.first().description.contains("Amazon (Online)"))
        assertTrue(fakePurchases.items.first().savedToCloset)
        assertEquals(fakeCloset.items.first().id, fakePurchases.items.first().clothingItemId)

        // Delete purchase history entry
        viewModel.deletePurchase(fakePurchases.items.first())
        advanceUntilIdle()
        assertTrue(fakePurchases.items.isEmpty())
    }

    // -------------------------------------------------------------------------
    // Fakes
    // -------------------------------------------------------------------------

    private class FakeNearbyStoreService : NearbyStoreService {
        private val sampleStores = listOf(
            LocalStoreResult(
                id = "n_1",
                name = "Zapatería del Barrio",
                osmShopType = "shoes",
                shopTypeLabel = "Zapatería local",
                isIndependentLocal = true,
                address = "Calle Sol, 5",
                distanceMeters = 250,
                latitude = 40.417,
                longitude = -3.703,
                mapsUrl = "https://maps.google.com/?q=1"
            ),
            LocalStoreResult(
                id = "n_2",
                name = "Zara Centro",
                osmShopType = "clothes",
                shopTypeLabel = "Tienda de ropa",
                isIndependentLocal = false,
                address = "Gran Vía, 30",
                distanceMeters = 600,
                latitude = 40.420,
                longitude = -3.705,
                mapsUrl = "https://maps.google.com/?q=2"
            )
        )

        override suspend fun findNearbyStores(
            latitude: Double,
            longitude: Double,
            radiusMeters: Int,
            query: String,
            categoryFilter: ShopSearchCategory,
            googlePlacesApiKey: String
        ): Result<LocalStoreSearchResponse> = Result.success(
            LocalStoreSearchResponse(
                stores = sampleStores,
                dataSource = if (googlePlacesApiKey.isNotBlank()) {
                    StoreDataSource.GOOGLE_PLACES
                } else {
                    StoreDataSource.OPEN_STREET_MAP
                }
            )
        )

        override suspend fun geocodeCity(cityQuery: String): Result<UserLocation> =
            Result.success(UserLocation(40.4168, -3.7038, cityQuery, isGps = false))

        override suspend fun reverseGeocodeCity(latitude: Double, longitude: Double): String = "Centro, Madrid"
    }

    private class FakeWishlistRepository : WishlistRepository {
        val insertedItems = mutableListOf<WishlistItem>()
        private val flow = MutableStateFlow<List<WishlistItem>>(emptyList())

        override fun getAllWishlistItems(): Flow<List<WishlistItem>> = flow
        override suspend fun getWishlistItemById(id: Long): WishlistItem? = insertedItems.find { it.id == id }
        override suspend fun insertWishlistItem(item: WishlistItem): Long {
            val saved = item.copy(id = (insertedItems.size + 1).toLong())
            insertedItems.add(saved)
            flow.value = insertedItems.toList()
            return saved.id
        }
        override suspend fun updateWishlistItem(item: WishlistItem) {}
        override suspend fun deleteWishlistItem(item: WishlistItem) {}
        override suspend fun moveToCloset(
            context: Context,
            item: WishlistItem,
            clothingRepository: ClothingRepository,
            category: ClothingCategory,
            color: String,
            deleteFromWishlist: Boolean
        ): ClothingItem = throw UnsupportedOperationException()
    }

    private class FakeClothingRepository : ClothingRepository {
        val items = mutableListOf<ClothingItem>()
        private val flow = MutableStateFlow<List<ClothingItem>>(emptyList())
        private var nextId = 1L

        override fun getAllClothingItems(): Flow<List<ClothingItem>> = flow
        override suspend fun getClothingItemById(id: Long): ClothingItem? = items.find { it.id == id }
        override fun getClothingItemsByCategory(category: ClothingCategory): Flow<List<ClothingItem>> =
            MutableStateFlow(items.filter { it.category == category })
        override fun searchClothingItems(query: String): Flow<List<ClothingItem>> = flow
        override suspend fun insertClothingItem(item: ClothingItem): Long {
            val saved = item.copy(id = nextId++)
            items.add(saved)
            flow.value = items.toList()
            return saved.id
        }
        override suspend fun updateClothingItem(item: ClothingItem) {
            val idx = items.indexOfFirst { it.id == item.id }
            if (idx >= 0) items[idx] = item
            flow.value = items.toList()
        }
        override suspend fun deleteClothingItem(item: ClothingItem) {
            items.removeAll { it.id == item.id }
            flow.value = items.toList()
        }
        override suspend fun deleteClothingItemById(id: Long) {
            items.removeAll { it.id == id }
            flow.value = items.toList()
        }
    }

    private class FakeStorePurchaseRepository : StorePurchaseRepository {
        val items = mutableListOf<StorePurchase>()
        private val flow = MutableStateFlow<List<StorePurchase>>(emptyList())
        private var nextId = 1L

        override fun getAllPurchases(): Flow<List<StorePurchase>> = flow
        override suspend fun insertPurchase(purchase: StorePurchase): Long {
            val saved = purchase.copy(id = nextId++)
            items.add(saved)
            flow.value = items.toList()
            return saved.id
        }
        override suspend fun updatePurchase(purchase: StorePurchase) {
            val idx = items.indexOfFirst { it.id == purchase.id }
            if (idx >= 0) items[idx] = purchase
            flow.value = items.toList()
        }
        override suspend fun deletePurchase(purchase: StorePurchase) {
            items.removeAll { it.id == purchase.id }
            flow.value = items.toList()
        }
    }
}
