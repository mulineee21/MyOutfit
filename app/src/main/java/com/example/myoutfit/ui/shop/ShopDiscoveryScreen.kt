package com.example.myoutfit.ui.shop

import android.Manifest
import android.content.Context
import android.content.Intent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.AddShoppingCart
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.myoutfit.domain.shop.LocalStoreResult
import com.example.myoutfit.domain.shop.OnlineStoreOption
import com.example.myoutfit.domain.shop.ShopSearchCategory
import com.example.myoutfit.domain.shop.StoreDataSource
import com.example.myoutfit.domain.shop.StoreQueryMatcher
import com.example.myoutfit.domain.shop.UserLocation
import com.example.myoutfit.ui.theme.MyOutfitTheme
import com.example.myoutfit.util.LocationHelper
import kotlinx.coroutines.launch

private val QUICK_GARMENT_SUGGESTIONS = listOf(
    "Botas negras" to "🥾",
    "Chaqueta cuero" to "🧥",
    "Vaqueros anchos" to "👖",
    "Vestido fiesta" to "👗",
    "Zapatillas blancas" to "👟",
    "Bolso negro" to "👜",
    "Ropa vintage" to "✨"
)

private val RADIUS_OPTIONS = listOf(
    1000 to "1 km",
    3000 to "3 km",
    5000 to "5 km",
    10000 to "10 km"
)

@Composable
fun ShopDiscoveryScreen(
    viewModel: ShopDiscoveryViewModel,
    modifier: Modifier = Modifier,
    initialSearchQuery: String? = null,
    onInitialQueryConsumed: () -> Unit = {}
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    val requestGpsCoordinates: () -> Unit = {
        coroutineScope.launch {
            viewModel.setLocating(true)
            val coords = LocationHelper.getCurrentCoordinates(context)
            if (coords != null) {
                viewModel.onGpsCoordinatesResolved(coords.first, coords.second)
            } else {
                viewModel.onGpsFailed("No pudimos obtener tu GPS. Puedes activar la ubicación o escribir tu ciudad.")
            }
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val granted = grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (granted) {
            requestGpsCoordinates()
        } else {
            viewModel.onGpsFailed("Permiso de ubicación denegado. Puedes buscar tiendas escribiendo tu ciudad.")
            viewModel.setShowLocationDialog(true)
        }
    }

    val triggerGpsLookup: () -> Unit = {
        if (LocationHelper.hasLocationPermission(context)) {
            requestGpsCoordinates()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.ACCESS_FINE_LOCATION
                )
            )
        }
    }

    // Automatically resolve nearby shops if permission is already granted
    LaunchedEffect(Unit) {
        if (uiState.userLocation == null && LocationHelper.hasLocationPermission(context)) {
            requestGpsCoordinates()
        }
    }

    // Support jumping here from Wishlist or Closet with a pre-filled garment query
    LaunchedEffect(initialSearchQuery) {
        if (!initialSearchQuery.isNullOrBlank()) {
            viewModel.performSearch(initialSearchQuery)
            onInitialQueryConsumed()
        }
    }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUserMessage()
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        ShopDiscoveryContent(
            uiState = uiState,
            onSearchQueryChange = viewModel::onSearchQueryChange,
            onPerformSearch = { viewModel.performSearch(it) },
            onClearSearch = viewModel::clearSearch,
            onSelectCategory = viewModel::onSelectCategoryFilter,
            onToggleIndependentOnly = viewModel::toggleOnlyIndependentLocal,
            onRequestGps = triggerGpsLookup,
            onOpenLocationDialog = { viewModel.setShowLocationDialog(true) },
            onOpenGooglePlacesDialog = { viewModel.setShowGooglePlacesDialog(true) },
            onRetryLocal = viewModel::retryLocalSearch,
            onOpenUrl = { url -> openExternalUrl(context, url) },
            onSaveLocalStore = { store ->
                val itemTitle = if (uiState.activeQuery.isNotBlank()) {
                    "${uiState.activeQuery} (${store.name})"
                } else {
                    store.name
                }
                viewModel.saveStoreIdeaToWishlist(
                    title = itemTitle,
                    storeName = store.name,
                    url = store.website ?: store.mapsUrl,
                    description = "${store.shopTypeLabel} · ${store.address} (${store.formattedDistance})"
                )
            },
            onSaveOnlineOption = { option ->
                val itemTitle = if (uiState.activeQuery.isNotBlank()) {
                    uiState.activeQuery
                } else {
                    "Búsqueda en ${option.name}"
                }
                viewModel.saveStoreIdeaToWishlist(
                    title = itemTitle,
                    storeName = option.name,
                    url = option.searchUrl,
                    description = "Opción online en ${option.name}: ${option.tagline}"
                )
            },
            onRegisterLocalPurchase = viewModel::openPurchaseDialogForLocalStore,
            onRegisterOnlinePurchase = viewModel::openPurchaseDialogForOnlineStore,
            onRegisterManualPurchase = viewModel::openManualPurchaseDialog,
            onOpenPurchaseHistory = { viewModel.setShowPurchaseHistoryDialog(true) },
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        )
    }

    if (uiState.showLocationDialog) {
        LocationAndRadiusDialog(
            currentLocation = uiState.userLocation,
            currentRadiusMeters = uiState.radiusMeters,
            isLocating = uiState.isLocating,
            onUseGps = triggerGpsLookup,
            onSearchCity = viewModel::searchByCityName,
            onSelectRadius = viewModel::onSelectRadius,
            onDismiss = { viewModel.setShowLocationDialog(false) }
        )
    }

    if (uiState.showGooglePlacesDialog) {
        GooglePlacesKeyDialog(
            currentKey = uiState.googlePlacesApiKey,
            onSave = viewModel::saveGooglePlacesApiKey,
            onDismiss = { viewModel.setShowGooglePlacesDialog(false) }
        )
    }

    uiState.activePurchaseDraft?.let { draft ->
        RegisterPurchaseDialog(
            draft = draft,
            onDismiss = viewModel::dismissPurchaseDialog,
            onConfirmPurchase = viewModel::registerStorePurchase
        )
    }

    if (uiState.showPurchaseHistoryDialog) {
        PurchaseHistoryDialog(
            purchases = uiState.purchases,
            onRegisterNewPurchase = {
                viewModel.setShowPurchaseHistoryDialog(false)
                viewModel.openManualPurchaseDialog()
            },
            onSavePurchaseToCloset = viewModel::saveExistingPurchaseToCloset,
            onDeletePurchase = viewModel::deletePurchase,
            onDismiss = { viewModel.setShowPurchaseHistoryDialog(false) }
        )
    }
}

@Composable
private fun ShopDiscoveryContent(
    uiState: ShopDiscoveryUiState,
    onSearchQueryChange: (String) -> Unit,
    onPerformSearch: (String?) -> Unit,
    onClearSearch: () -> Unit,
    onSelectCategory: (ShopSearchCategory) -> Unit,
    onToggleIndependentOnly: () -> Unit,
    onRequestGps: () -> Unit,
    onOpenLocationDialog: () -> Unit,
    onOpenGooglePlacesDialog: () -> Unit,
    onRetryLocal: () -> Unit,
    onOpenUrl: (String) -> Unit,
    onSaveLocalStore: (LocalStoreResult) -> Unit,
    onSaveOnlineOption: (OnlineStoreOption) -> Unit,
    onRegisterLocalPurchase: (LocalStoreResult) -> Unit,
    onRegisterOnlinePurchase: (OnlineStoreOption) -> Unit,
    onRegisterManualPurchase: () -> Unit,
    onOpenPurchaseHistory: () -> Unit,
    modifier: Modifier = Modifier
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    var showAllLocalStores by remember(uiState.activeQuery, uiState.userLocation, uiState.selectedCategoryFilter) {
        mutableStateOf(false)
    }

    val visibleStores = uiState.visibleLocalStores
    val displayedStores = if (showAllLocalStores) visibleStores else visibleStores.take(6)

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Editorial Search & Location Hero Card
        item(key = "hero_search") {
            ShopSearchHeroCard(
                searchQuery = uiState.searchQuery,
                activeQuery = uiState.activeQuery,
                userLocation = uiState.userLocation,
                radiusMeters = uiState.radiusMeters,
                isLocating = uiState.isLocating,
                onSearchQueryChange = onSearchQueryChange,
                onSubmitSearch = {
                    keyboardController?.hide()
                    onPerformSearch(null)
                },
                onQuickSuggestionClick = { suggestion ->
                    keyboardController?.hide()
                    onPerformSearch(suggestion)
                },
                onClearSearch = onClearSearch,
                onOpenLocationDialog = onOpenLocationDialog
            )
        }

        // 1b. Quick Purchase Check-In & History Strip
        item(key = "purchase_checkin_bar") {
            PurchaseCheckInBar(
                purchaseCount = uiState.purchases.size,
                onRegisterManualPurchase = onRegisterManualPurchase,
                onOpenPurchaseHistory = onOpenPurchaseHistory
            )
        }

        // 2. PRIORITY SECTION: Local Nearby Clothing Stores
        item(key = "local_header") {
            LocalStoresSectionHeader(
                activeQuery = uiState.activeQuery,
                totalCount = visibleStores.size,
                independentCount = uiState.independentCount,
                selectedCategory = uiState.selectedCategoryFilter,
                onlyIndependentLocal = uiState.onlyIndependentLocal,
                activeDataSource = uiState.activeDataSource,
                hasGooglePlacesKey = uiState.hasGooglePlacesKey,
                fallbackNote = uiState.dataSourceFallbackNote,
                onSelectCategory = onSelectCategory,
                onToggleIndependentOnly = onToggleIndependentOnly,
                onOpenGooglePlacesDialog = onOpenGooglePlacesDialog
            )
        }

        when {
            uiState.userLocation == null && !uiState.isLocating -> {
                item(key = "location_prompt") {
                    LocationActivationCard(
                        activeQuery = uiState.activeQuery,
                        onRequestGps = onRequestGps,
                        onChooseCity = onOpenLocationDialog
                    )
                }
            }

            uiState.isLocating || uiState.isSearchingLocal -> {
                item(key = "local_loading") {
                    LocalStoresLoadingCard(
                        query = uiState.activeQuery,
                        cityLabel = uiState.userLocation?.cityLabel
                    )
                }
            }

            uiState.localErrorMessage != null -> {
                item(key = "local_error") {
                    LocalStoresErrorCard(
                        errorMessage = uiState.localErrorMessage,
                        onRetry = onRetryLocal,
                        onOpenMaps = {
                            onOpenUrl(
                                StoreQueryMatcher.buildGoogleMapsNearbySearchUrl(
                                    uiState.activeQuery,
                                    uiState.userLocation,
                                    uiState.selectedCategoryFilter
                                )
                            )
                        }
                    )
                }
            }

            visibleStores.isEmpty() -> {
                item(key = "local_empty") {
                    LocalStoresEmptyCard(
                        activeQuery = uiState.activeQuery,
                        radiusMeters = uiState.radiusMeters,
                        onlyIndependentLocal = uiState.onlyIndependentLocal,
                        activeDataSource = uiState.activeDataSource,
                        onDisableIndependentFilter = onToggleIndependentOnly,
                        onChangeLocationOrRadius = onOpenLocationDialog,
                        onOpenGooglePlacesDialog = onOpenGooglePlacesDialog,
                        onOpenMaps = {
                            onOpenUrl(
                                StoreQueryMatcher.buildGoogleMapsNearbySearchUrl(
                                    uiState.activeQuery,
                                    uiState.userLocation,
                                    uiState.selectedCategoryFilter
                                )
                            )
                        }
                    )
                }
            }

            else -> {
                items(displayedStores, key = { it.id }) { store ->
                    LocalStoreCard(
                        store = store,
                        onDirectionsClick = { onOpenUrl(store.mapsUrl) },
                        onWebsiteClick = { store.website?.let(onOpenUrl) },
                        onRegisterPurchaseClick = { onRegisterLocalPurchase(store) },
                        onSaveWishlistClick = { onSaveLocalStore(store) }
                    )
                }

                if (visibleStores.size > 6) {
                    item(key = "expand_local_stores") {
                        OutlinedButton(
                            onClick = { showAllLocalStores = !showAllLocalStores },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (showAllLocalStores) {
                                    "Mostrar menos tiendas cercanas"
                                } else {
                                    "Ver todas las tiendas cercanas (${visibleStores.size})"
                                },
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }

        // Direct Google Maps Explore Strip for additional hyper-local coverage
        item(key = "maps_fallback_strip") {
            MapsExploreBanner(
                activeQuery = uiState.activeQuery,
                cityLabel = uiState.userLocation?.cityLabel,
                onOpenMaps = {
                    onOpenUrl(
                        StoreQueryMatcher.buildGoogleMapsNearbySearchUrl(
                            uiState.activeQuery,
                            uiState.userLocation
                        )
                    )
                }
            )
        }

        // 3. SECONDARY SECTION: Online Stores (Amazon, Shein, Zalando, Vinted, Zara, etc.)
        item(key = "online_divider") {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(top = 4.dp)
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.secondaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "También en tiendas online",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (uiState.activeQuery.isNotBlank()) {
                                    "Resultados directos para \"${uiState.activeQuery}\""
                                } else {
                                    "Explora catálogo web, tallas y comparadores"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "ONLINE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        val onlineRows = uiState.onlineOptions.chunked(2)
        items(onlineRows, key = { row -> row.joinToString("_") { it.id } }) { rowOptions ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                rowOptions.forEach { option ->
                    OnlineStoreCard(
                        option = option,
                        activeQuery = uiState.activeQuery,
                        onOpenStore = { onOpenUrl(option.searchUrl) },
                        onRegisterPurchase = { onRegisterOnlinePurchase(option) },
                        onSaveToWishlist = { onSaveOnlineOption(option) },
                        modifier = Modifier.weight(1f)
                    )
                }
                if (rowOptions.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun ShopSearchHeroCard(
    searchQuery: String,
    activeQuery: String,
    userLocation: UserLocation?,
    radiusMeters: Int,
    isLocating: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    onQuickSuggestionClick: (String) -> Unit,
    onClearSearch: () -> Unit,
    onOpenLocationDialog: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(26.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                            MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.22f),
                            MaterialTheme.colorScheme.surface
                        )
                    )
                )
                .padding(16.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Column {
                            Text(
                                text = "Buscar ropa en tiendas",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Text(
                                text = "Primero comercios cercanos · Luego online",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                // Search Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        placeholder = { Text("Ej. botas negras, abrigo, bolso...") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        },
                        trailingIcon = if (searchQuery.isNotBlank()) {
                            {
                                IconButton(onClick = onClearSearch) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Limpiar búsqueda",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        } else null,
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                        keyboardActions = KeyboardActions(onSearch = { onSubmitSearch() }),
                        shape = RoundedCornerShape(16.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                        ),
                        modifier = Modifier.weight(1f)
                    )

                    FilledTonalIconButton(
                        onClick = onSubmitSearch,
                        modifier = Modifier.size(54.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Buscar prenda"
                        )
                    }
                }

                // Quick Garment Suggestions
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(QUICK_GARMENT_SUGGESTIONS) { (label, emoji) ->
                        val isActive = activeQuery.equals(label, ignoreCase = true)
                        Surface(
                            onClick = { onQuickSuggestionClick(label) },
                            shape = RoundedCornerShape(50),
                            color = if (isActive) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isActive) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
                            )
                        ) {
                            Text(
                                text = "$emoji $label",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isActive) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Location & Radius Selector Pill
                Surface(
                    onClick = onOpenLocationDialog,
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isLocating) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(16.dp)
                                )
                            } else {
                                Icon(
                                    imageVector = if (userLocation?.isGps == true) Icons.Default.MyLocation else Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            val radiusLabel = RADIUS_OPTIONS.firstOrNull { it.first == radiusMeters }?.second
                                ?: "${radiusMeters / 1000} km"

                            Text(
                                text = when {
                                    isLocating -> "Detectando tu ubicación..."
                                    userLocation != null -> "${userLocation.cityLabel} · Radio $radiusLabel"
                                    else -> "Elegir ubicación o activar GPS"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Zona",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LocalStoresSectionHeader(
    activeQuery: String,
    totalCount: Int,
    independentCount: Int,
    selectedCategory: ShopSearchCategory,
    onlyIndependentLocal: Boolean,
    activeDataSource: StoreDataSource,
    hasGooglePlacesKey: Boolean,
    fallbackNote: String?,
    onSelectCategory: (ShopSearchCategory) -> Unit,
    onToggleIndependentOnly: () -> Unit,
    onOpenGooglePlacesDialog: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Comercios cercanos",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primary
                    ) {
                        Text(
                            text = "PRIORIDAD",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.6.sp
                            ),
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                val subtitle = when {
                    totalCount > 0 && activeQuery.isNotBlank() ->
                        "$totalCount tiendas para \"$activeQuery\" ($independentCount comercio local)"
                    totalCount > 0 ->
                        "$totalCount tiendas de moda cerca · $independentCount comercio local"
                    activeQuery.isNotBlank() ->
                        "Tiendas físicas cercanas para \"$activeQuery\""
                    else ->
                        "Apoya a las tiendas y zapaterías de tu barrio"
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Data source transparency bar (Google Maps Places vs OpenStreetMap)
        Surface(
            onClick = onOpenGooglePlacesDialog,
            shape = RoundedCornerShape(14.dp),
            color = if (activeDataSource == StoreDataSource.GOOGLE_PLACES) {
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            },
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (activeDataSource == StoreDataSource.GOOGLE_PLACES) Icons.Default.Map else Icons.Default.Key,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (activeDataSource == StoreDataSource.GOOGLE_PLACES) {
                            "Fuente: Google Maps (resultados en vivo)"
                        } else if (hasGooglePlacesKey) {
                            "Fuente: OpenStreetMap (revisa clave Google Maps)"
                        } else {
                            "Fuente: OpenStreetMap · Conecta Google Maps para más tiendas"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Text(
                    text = if (hasGooglePlacesKey) "Ajustar" else "Conectar",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 8.dp)
                )
            }
        }

        if (!fallbackNote.isNullOrBlank()) {
            Text(
                text = fallbackNote,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }

        // Category & Local Commerce Filter Ribbon
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            item(key = "only_local_chip") {
                FilterChip(
                    selected = onlyIndependentLocal,
                    onClick = onToggleIndependentOnly,
                    shape = RoundedCornerShape(50),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onTertiaryContainer
                    ),
                    leadingIcon = {
                        Icon(
                            imageVector = if (onlyIndependentLocal) Icons.Default.Check else Icons.Default.Storefront,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "Solo comercio local",
                            fontWeight = if (onlyIndependentLocal) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                )
            }

            items(ShopSearchCategory.entries) { category ->
                val isSelected = selectedCategory == category
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectCategory(category) },
                    shape = RoundedCornerShape(50),
                    leadingIcon = if (isSelected) {
                        {
                            Icon(
                                imageVector = Icons.Default.Check,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        }
                    } else null,
                    label = {
                        Text(
                            text = category.displayName,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                )
            }
        }
    }
}

@Composable
private fun LocationActivationCard(
    activeQuery: String,
    onRequestGps: () -> Unit,
    onChooseCity: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Outlined.Explore,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }

            Text(
                text = if (activeQuery.isNotBlank()) {
                    "Descubre dónde comprar \"$activeQuery\" cerca de ti"
                } else {
                    "Encuentra comercios de ropa cerca de ti"
                },
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )

            Text(
                text = "Activa tu ubicación GPS o elige tu ciudad para ver primero zapaterías, boutiques y tiendas de tu barrio antes que las tiendas online.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onRequestGps,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Usar GPS", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onChooseCity,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Elegir ciudad", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun LocalStoresLoadingCard(
    query: String,
    cityLabel: String?
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            CircularProgressIndicator(
                strokeWidth = 3.dp,
                modifier = Modifier.size(28.dp)
            )
            Column {
                Text(
                    text = if (query.isNotBlank()) {
                        "Buscando comercios para \"$query\"..."
                    } else {
                        "Buscando tiendas cercanas..."
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
                Text(
                    text = cityLabel?.let { "Explorando zona de $it" } ?: "Consultando comercios locales cercanos",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun LocalStoresErrorCard(
    errorMessage: String,
    onRetry: () -> Unit,
    onOpenMaps: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.35f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "No pudimos cargar el listado local ahora mismo",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = errorMessage,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                    onClick = onRetry,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Reintentar")
                }
                OutlinedButton(
                    onClick = onOpenMaps,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver en Maps")
                }
            }
        }
    }
}

@Composable
private fun LocalStoresEmptyCard(
    activeQuery: String,
    radiusMeters: Int,
    onlyIndependentLocal: Boolean,
    activeDataSource: StoreDataSource,
    onDisableIndependentFilter: () -> Unit,
    onChangeLocationOrRadius: () -> Unit,
    onOpenGooglePlacesDialog: () -> Unit,
    onOpenMaps: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Sin tiendas de esta categoría en ${radiusMeters / 1000} km (${activeDataSource.label})",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            Text(
                text = when {
                    onlyIndependentLocal ->
                        "Prueba desactivar el filtro 'Solo comercio local', ampliar el radio o buscar directamente en Google Maps."
                    activeDataSource == StoreDataSource.OPEN_STREET_MAP ->
                        "OpenStreetMap no tiene registradas todas las tiendas locales de cada barrio. Abre Google Maps directamente o conecta tu clave gratuita de Google Places para ver exactamente los mismos comercios que en Google Maps."
                    else ->
                        "Amplía el radio de búsqueda o abre Google Maps para explorar más tiendas${if (activeQuery.isNotBlank()) " con \"$activeQuery\"" else ""} en tu zona."
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onOpenMaps,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Ver en Google Maps")
                }
                if (onlyIndependentLocal) {
                    FilledTonalButton(
                        onClick = onDisableIndependentFilter,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Ver todas")
                    }
                } else {
                    OutlinedButton(
                        onClick = onChangeLocationOrRadius,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Ampliar radio")
                    }
                }
            }
            if (activeDataSource == StoreDataSource.OPEN_STREET_MAP) {
                TextButton(
                    onClick = onOpenGooglePlacesDialog,
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                ) {
                    Icon(Icons.Default.Key, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Conectar resultados en vivo de Google Maps")
                }
            }
        }
    }
}

@Composable
private fun LocalStoreCard(
    store: LocalStoreResult,
    onDirectionsClick: () -> Unit,
    onWebsiteClick: () -> Unit,
    onRegisterPurchaseClick: () -> Unit,
    onSaveWishlistClick: () -> Unit
) {
    val storeIcon: ImageVector = when (store.osmShopType.lowercase()) {
        "bag", "leather", "accessories", "jewelry" -> Icons.Default.ShoppingBag
        "clothes", "boutique", "fashion" -> Icons.Outlined.Checkroom
        else -> Icons.Default.Storefront
    }

    ElevatedCard(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Row: Store Icon, Name, Local Badge & Distance
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (store.isIndependentLocal) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.secondaryContainer
                                }
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = storeIcon,
                            contentDescription = null,
                            tint = if (store.isIndependentLocal) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            },
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(
                            text = store.name,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (store.isIndependentLocal) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = "Comercio local",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Text(
                                text = store.shopTypeLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Distance Pill
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text(
                        text = store.formattedDistance,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Match Reason Highlight
            if (store.matchReason.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = store.matchReason,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                    )
                }
            }

            // Address & Hours
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = store.address,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (!store.openingHours.isNullOrBlank() || store.rating != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (store.rating != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    tint = Color(0xFFFFB300),
                                    modifier = Modifier.size(15.dp)
                                )
                                val ratingText = buildString {
                                    append(String.format(java.util.Locale.US, "%.1f", store.rating))
                                    if (store.reviewCount != null && store.reviewCount > 0) {
                                        append(" (${store.reviewCount})")
                                    }
                                }
                                Text(
                                    text = ratingText,
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        if (!store.openingHours.isNullOrBlank()) {
                            val hoursColor = when (store.isOpenNow) {
                                true -> Color(0xFF2E7D32)
                                false -> MaterialTheme.colorScheme.error
                                null -> MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                modifier = Modifier.weight(1f, fill = false)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Schedule,
                                    contentDescription = null,
                                    tint = hoursColor,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = store.openingHours,
                                    style = MaterialTheme.typography.bodySmall.copy(
                                        fontWeight = if (store.isOpenNow != null) FontWeight.SemiBold else FontWeight.Normal
                                    ),
                                    color = hoursColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            // Action Buttons (Primary: Cómo llegar + Compré aquí -> guardar en armario)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilledTonalButton(
                        onClick = onDirectionsClick,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .semantics { contentDescription = "Cómo llegar a ${store.name}" }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Directions,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Cómo llegar", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    Button(
                        onClick = onRegisterPurchaseClick,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .weight(1f)
                            .semantics { contentDescription = "Registrar compra en ${store.name}" }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Checkroom,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text("Compré aquí", fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }

                    FilledTonalIconButton(
                        onClick = onSaveWishlistClick,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = "Guardar ${store.name} en Lista de Deseos",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                if (!store.website.isNullOrBlank()) {
                    OutlinedButton(
                        onClick = onWebsiteClick,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { contentDescription = "Abrir web de ${store.name}" }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Visitar web oficial", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun MapsExploreBanner(
    activeQuery: String,
    cityLabel: String?,
    onOpenMaps: () -> Unit
) {
    Surface(
        onClick = onOpenMaps,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.Map,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = if (activeQuery.isNotBlank()) {
                            "Ver \"$activeQuery\" en Google Maps"
                        } else {
                            "Explorar más comercios en Google Maps"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = cityLabel?.let { "Mapa interactivo de tiendas en $it" }
                            ?: "Abre el mapa con reseñas, fotos y horarios",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Icon(
                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun PurchaseCheckInBar(
    purchaseCount: Int,
    onRegisterManualPurchase: () -> Unit,
    onOpenPurchaseHistory: () -> Unit
) {
    ElevatedCard(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.34f)
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 0.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f),
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.AddShoppingCart,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "¿Fuiste de compras?",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Registra qué compraste en una tienda local u online y guárdalo al instante en tu armario",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilledTonalButton(
                    onClick = onRegisterManualPurchase,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1.25f)
                ) {
                    Icon(
                        imageVector = Icons.Default.Checkroom,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Registrar compra",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                OutlinedButton(
                    onClick = onOpenPurchaseHistory,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (purchaseCount > 0) "Historial ($purchaseCount)" else "Historial",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun OnlineStoreCard(
    option: OnlineStoreOption,
    activeQuery: String,
    onOpenStore: () -> Unit,
    onRegisterPurchase: () -> Unit,
    onSaveToWishlist: () -> Unit,
    modifier: Modifier = Modifier
) {
    val brandColor = Color(option.accentHex)
    val badgeTextColor = if (brandColor.luminance() > 0.30f) Color(0xFF1A1A1A) else Color.White

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
        modifier = modifier.clickable(onClick = onOpenStore)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(brandColor),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = option.shortCode,
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = badgeTextColor
                    )
                }

                IconButton(
                    onClick = onSaveToWishlist,
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkAdd,
                        contentDescription = "Guardar búsqueda de ${option.name} en deseos",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = option.name,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                ) {
                    Text(
                        text = option.badgeText,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = option.tagline,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = onOpenStore,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (activeQuery.isNotBlank()) "Ver resultados" else "Explorar web",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Surface(
                    onClick = onRegisterPurchase,
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Checkroom,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(5.dp))
                        Text(
                            text = "Compré aquí",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LocationAndRadiusDialog(
    currentLocation: UserLocation?,
    currentRadiusMeters: Int,
    isLocating: Boolean,
    onUseGps: () -> Unit,
    onSearchCity: (String) -> Unit,
    onSelectRadius: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    var cityInput by remember { mutableStateOf(if (currentLocation?.isGps == false) currentLocation.cityLabel else "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(26.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Text("Ubicación y radio", fontWeight = FontWeight.Bold)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Button(
                    onClick = onUseGps,
                    enabled = !isLocating,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isLocating) {
                        CircularProgressIndicator(
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Localizando...")
                    } else {
                        Icon(
                            imageVector = Icons.Default.MyLocation,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Usar mi ubicación GPS", fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Text(
                    text = "O busca comercios en una ciudad o barrio:",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )

                OutlinedTextField(
                    value = cityInput,
                    onValueChange = { cityInput = it },
                    placeholder = { Text("Ej. Madrid, Valencia, Gràcia...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSearchCity(cityInput) }),
                    modifier = Modifier.fillMaxWidth()
                )

                FilledTonalButton(
                    onClick = { onSearchCity(cityInput) },
                    enabled = cityInput.isNotBlank() && !isLocating,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Buscar en esta zona", fontWeight = FontWeight.SemiBold)
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                Text(
                    text = "Radio de búsqueda local:",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RADIUS_OPTIONS.forEach { (meters, label) ->
                        val isSelected = currentRadiusMeters == meters
                        Surface(
                            onClick = { onSelectRadius(meters) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimary
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 9.dp)
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cerrar")
            }
        }
    )
}

@Composable
private fun GooglePlacesKeyDialog(
    currentKey: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var apiKeyInput by remember(currentKey) { mutableStateOf(currentKey) }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Default.Map,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        },
        title = {
            Text(
                text = "Conectar Google Maps (Places API)",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Por defecto MyOutfit usa OpenStreetMap (gratis), pero algunos comercios locales solo aparecen en Google Maps. Si pegas tu clave de Google Places API (New), verás exactamente los mismos comercios, estrellas y horarios que en Google Maps (manteniendo la prioridad local).",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                OutlinedTextField(
                    value = apiKeyInput,
                    onValueChange = { apiKeyInput = it },
                    label = { Text("Google Places API Key") },
                    placeholder = { Text("AIzaSy...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text(
                    text = "Cómo conseguirla: Google Cloud Console → Habilitar 'Places API (New)' → Credenciales → Crear clave de API (incluye capa gratuita mensual).",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(apiKeyInput) },
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(if (apiKeyInput.isBlank()) "Usar OpenStreetMap" else "Guardar y activar")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}

private fun openExternalUrl(context: Context, url: String) {
    try {
        val intent = Intent(Intent.ACTION_VIEW, url.toUri())
        context.startActivity(intent)
    } catch (_: Exception) {
        Toast.makeText(context, "No se pudo abrir el enlace", Toast.LENGTH_SHORT).show()
    }
}

@Preview(name = "Shop Discovery Local First Dark", showBackground = true, heightDp = 1080)
@Composable
private fun ShopDiscoveryContentPreview() {
    MyOutfitTheme(darkTheme = true, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            ShopDiscoveryContent(
                uiState = ShopDiscoveryUiState(
                    searchQuery = "Botas negras",
                    activeQuery = "Botas negras",
                    detectedCategory = ShopSearchCategory.FOOTWEAR,
                    selectedCategoryFilter = ShopSearchCategory.FOOTWEAR,
                    activeDataSource = StoreDataSource.GOOGLE_PLACES,
                    googlePlacesApiKey = "demo",
                    userLocation = UserLocation(40.4168, -3.7038, "Malasaña, Madrid", isGps = true),
                    localStores = listOf(
                        LocalStoreResult(
                            id = "1",
                            name = "Zapatería Artesanal Valverde",
                            osmShopType = "shoes",
                            shopTypeLabel = "Zapatería local",
                            isIndependentLocal = true,
                            address = "Calle de Valverde, 18 · Madrid",
                            distanceMeters = 280,
                            latitude = 40.42,
                            longitude = -3.70,
                            openingHours = "Abierto ahora",
                            website = "https://example.com",
                            relevanceScore = 98,
                            matchReason = "Comercio local especializado ideal para \"Botas negras\"",
                            mapsUrl = "https://maps.google.com",
                            rating = 4.8,
                            reviewCount = 142,
                            isOpenNow = true,
                            dataSource = StoreDataSource.GOOGLE_PLACES
                        ),
                        LocalStoreResult(
                            id = "2",
                            name = "Calzados Fuencarral",
                            osmShopType = "shoes",
                            shopTypeLabel = "Zapatería local",
                            isIndependentLocal = true,
                            address = "Calle de Fuencarral, 42 · Madrid",
                            distanceMeters = 640,
                            latitude = 40.42,
                            longitude = -3.70,
                            openingHours = "Mo-Sa 10:30-21:00",
                            relevanceScore = 92,
                            matchReason = "Comercio local especializado ideal para \"Botas negras\"",
                            mapsUrl = "https://maps.google.com"
                        )
                    ),
                    onlineOptions = StoreQueryMatcher.buildOnlineStoreOptions(
                        "Botas negras",
                        ShopSearchCategory.FOOTWEAR
                    )
                ),
                onSearchQueryChange = {},
                onPerformSearch = {},
                onClearSearch = {},
                onSelectCategory = {},
                onToggleIndependentOnly = {},
                onRequestGps = {},
                onOpenLocationDialog = {},
                onOpenGooglePlacesDialog = {},
                onRetryLocal = {},
                onOpenUrl = {},
                onSaveLocalStore = {},
                onSaveOnlineOption = {},
                onRegisterLocalPurchase = {},
                onRegisterOnlinePurchase = {},
                onRegisterManualPurchase = {},
                onOpenPurchaseHistory = {}
            )
        }
    }
}
