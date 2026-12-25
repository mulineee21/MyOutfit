package com.example.myoutfit

import android.content.Context
import com.example.myoutfit.data.local.entity.ClothingCategory
import com.example.myoutfit.data.local.entity.ClothingItem
import com.example.myoutfit.data.local.entity.WishlistItem
import com.example.myoutfit.data.repository.ClothingRepository
import com.example.myoutfit.data.repository.WishlistRepository
import com.example.myoutfit.domain.shop.LocalStoreResult
import com.example.myoutfit.domain.shop.NearbyStoreService
import com.example.myoutfit.domain.shop.OpenStreetMapStoreService
import com.example.myoutfit.domain.shop.ShopSearchCategory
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
    fun isIndependentLocalShop_distinguishesLocalShopsFromLargeChains() {
        assertTrue(StoreQueryMatcher.isIndependentLocalShop("Calzados Artesanales Sol"))
        assertTrue(StoreQueryMatcher.isIndependentLocalShop("Boutique La Esquina"))
        assertFalse(StoreQueryMatcher.isIndependentLocalShop("Zara"))
        assertFalse(StoreQueryMatcher.isIndependentLocalShop("JD Sports Centro"))
        assertFalse(StoreQueryMatcher.isIndependentLocalShop("Tienda Moda", brand = "Bershka"))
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
    // OpenStreetMap Overpass parser test
    // -------------------------------------------------------------------------

    @Test
    fun parseOverpassResponse_parsesNodesWaysDeduplicatesAndNormalizesWebsites() {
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

        // Node + way with identical name at same location should deduplicate to 1
        assertEquals(2, stores.size)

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
            categoryFilter: ShopSearchCategory
        ): Result<List<LocalStoreResult>> = Result.success(sampleStores)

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
}
