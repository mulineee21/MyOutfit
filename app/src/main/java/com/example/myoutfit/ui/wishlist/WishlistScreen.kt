package com.example.myoutfit.ui.wishlist

import android.Manifest
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Checkroom
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.example.myoutfit.data.local.entity.ClothingCategory
import com.example.myoutfit.data.local.entity.WishlistItem
import com.example.myoutfit.domain.ai.ProductAiAnalysis
import com.example.myoutfit.ui.closet.presetColorToComposeColor
import com.example.myoutfit.ui.theme.MyOutfitTheme
import com.example.myoutfit.util.ImageStorageManager
import com.example.myoutfit.util.UriUtils
import java.io.File
import kotlinx.coroutines.delay

private val PRESET_WISHLIST_STYLES = listOf(
    "Gótico",
    "Deporte",
    "Streetwear",
    "Casual",
    "Formal",
    "Vintage",
    "Grunge",
    "Y2K",
    "Elegante"
)

private val PRESET_COLORS = listOf(
    "Negro", "Blanco", "Gris", "Azul", "Rojo", "Verde", "Beige", "Marrón", "Rosa"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishlistScreen(
    viewModel: WishlistViewModel,
    modifier: Modifier = Modifier,
    initialSharedUrl: String? = null,
    onOpenBackup: () -> Unit = {},
    onSearchInStores: ((String) -> Unit)? = null
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    // If an external share URL was passed, trigger open dialog immediately
    LaunchedEffect(initialSharedUrl) {
        if (!initialSharedUrl.isNullOrBlank()) {
            viewModel.openAddDialog(initialSharedUrl)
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
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { viewModel.openAddDialog() },
                icon = { Icon(Icons.Default.Add, contentDescription = null) },
                text = { Text("Añadir Deseo") },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Header
            WishlistHeader(
                searchQuery = uiState.searchQuery,
                onSearchQueryChanged = viewModel::onSearchQueryChanged,
                onOpenBackup = onOpenBackup
            )

            // Filter Chips (Styles & Stores)
            WishlistFilterChips(
                availableTags = uiState.allTags,
                selectedTag = uiState.selectedStyleTag,
                onTagSelected = viewModel::onStyleTagSelected,
                availableStores = uiState.allStores,
                selectedStore = uiState.selectedStore,
                onStoreSelected = viewModel::onStoreSelected
            )

            // Content
            if (uiState.items.isEmpty()) {
                WishlistEmptyState(
                    hasFilters = uiState.selectedStyleTag != null || uiState.selectedStore != null || uiState.searchQuery.isNotBlank(),
                    onAddClick = { viewModel.openAddDialog() }
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 165.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(uiState.items, key = { it.id }) { item ->
                        WishlistItemCard(
                            item = item,
                            onOpenLink = {
                                if (item.productUrl.isNotBlank()) {
                                    try {
                                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(item.productUrl))
                                        context.startActivity(intent)
                                    } catch (_: Exception) {
                                        Toast.makeText(context, "No se puede abrir el enlace", Toast.LENGTH_SHORT).show()
                                    }
                                }
                            },
                            onMoveToCloset = { viewModel.setItemToMoveToCloset(item) },
                            onEdit = { viewModel.setItemToEdit(item) },
                            onDelete = { viewModel.setItemToDelete(item) },
                            onSearchInStores = onSearchInStores?.let { callback ->
                                { callback(item.title) }
                            }
                        )
                    }
                }
            }
        }
    }

    // Dialogs
    if (uiState.isAddDialogOpen) {
        AddWishlistDialog(
            initialUrl = uiState.initialAddUrl,
            isAnalyzing = uiState.isAnalyzing,
            progressText = uiState.analysisProgressText,
            preview = uiState.analyzedPreview,
            onAnalyze = { url -> viewModel.analyzeUrl(url) },
            onDismiss = { viewModel.closeAddDialog() },
            onSave = { title, url, img, desc, tags, cat, col, price, store ->
                viewModel.saveWishlistItem(title, url, img, desc, tags, cat, col, price, store)
            }
        )
    }

    uiState.itemToEdit?.let { item ->
        EditWishlistDialog(
            item = item,
            onDismiss = { viewModel.setItemToEdit(null) },
            onSave = { title, url, img, desc, tags, cat, col, price, store ->
                viewModel.updateWishlistItem(item, title, url, img, desc, tags, cat, col, price, store)
            }
        )
    }

    uiState.itemToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { viewModel.setItemToDelete(null) },
            title = { Text("Eliminar de la lista") },
            text = { Text("¿Deseas eliminar '${item.title}' de tu lista de deseos?") },
            confirmButton = {
                Button(
                    onClick = { viewModel.deleteWishlistItem(item) },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                ) {
                    Text("Eliminar")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setItemToDelete(null) }) {
                    Text("Cancelar")
                }
            }
        )
    }

    uiState.itemToMoveToCloset?.let { item ->
        MoveToClosetDialog(
            item = item,
            onDismiss = { viewModel.setItemToMoveToCloset(null) },
            onConfirm = { cat, col, deleteFromWishlist ->
                viewModel.moveWishlistItemToCloset(context, item, cat, col, deleteFromWishlist)
            }
        )
    }
}

@Composable
private fun WishlistHeader(
    searchQuery: String,
    onSearchQueryChanged: (String) -> Unit,
    onOpenBackup: () -> Unit = {}
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Default.CardGiftcard,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Lista de Deseos",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold)
                    )
                    Text(
                        text = "Ropa deseada con enlace (SHEIN, Amazon, Zara...)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            IconButton(onClick = onOpenBackup) {
                Icon(
                    imageVector = Icons.Default.SettingsBackupRestore,
                    contentDescription = "Copia de Seguridad y Migración",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChanged,
            placeholder = { Text("Buscar en deseos...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChanged("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Limpiar")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )
    }
}

@Composable
private fun WishlistFilterChips(
    availableTags: List<String>,
    selectedTag: String?,
    onTagSelected: (String?) -> Unit,
    availableStores: List<String>,
    selectedStore: String?,
    onStoreSelected: (String?) -> Unit
) {
    val displayTags = (PRESET_WISHLIST_STYLES + availableTags).distinct()

    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            FilterChip(
                selected = selectedTag == null && selectedStore == null,
                onClick = {
                    onTagSelected(null)
                    onStoreSelected(null)
                },
                label = { Text("Todos") }
            )
        }

        // Stores
        availableStores.forEach { store ->
            item {
                FilterChip(
                    selected = selectedStore.equals(store, ignoreCase = true),
                    onClick = { onStoreSelected(store) },
                    label = { Text("🛍️ $store") }
                )
            }
        }

        // Style Tags
        displayTags.forEach { tag ->
            item {
                FilterChip(
                    selected = selectedTag.equals(tag, ignoreCase = true),
                    onClick = { onTagSelected(tag) },
                    label = { Text("#$tag") }
                )
            }
        }
    }
}

@Composable
private fun WishlistEmptyState(
    hasFilters: Boolean,
    onAddClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                shape = CircleShape,
                modifier = Modifier.size(90.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ShoppingBag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(46.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (hasFilters) "Sin resultados con estos filtros" else "Tu Lista de Deseos está vacía",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = if (hasFilters) "Prueba a cambiar el estilo o término de búsqueda"
                else "Pega el enlace de una prenda en SHEIN, Amazon o tu tienda favorita, o compártelo hacia MyOutfit para que la IA extraiga la foto, descripción y estilo (#gótico, #deporte...) automáticamente.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(20.dp))

            if (!hasFilters) {
                Button(
                    onClick = onAddClick,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Añadir Primera Prenda")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WishlistItemCard(
    item: WishlistItem,
    onOpenLink: () -> Unit,
    onMoveToCloset: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onSearchInStores: (() -> Unit)? = null
) {
    val context = LocalContext.current

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Image with Store and Price Badges
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                if (item.imageUrl.isNotBlank()) {
                    val imageModel: Any = if (item.imageUrl.startsWith("/")) {
                        File(item.imageUrl)
                    } else {
                        item.imageUrl
                    }
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(imageModel)
                            .crossfade(true)
                            .build(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f),
                            modifier = Modifier.size(48.dp)
                        )
                    }
                }

                // Store badge top-left
                if (item.storeName.isNotBlank()) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.75f),
                        shape = RoundedCornerShape(bottomEnd = 10.dp, topStart = 16.dp),
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = item.storeName,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                // Price badge top-right
                if (item.price.isNotBlank()) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(bottomStart = 10.dp, topEnd = 16.dp),
                        modifier = Modifier.align(Alignment.TopEnd)
                    ) {
                        Text(
                            text = item.price,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            // Body Info
            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (item.category.isNotBlank()) {
                    Text(
                        text = item.category,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Style Tags
                if (item.styleTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        item.styleTags.take(3).forEach { tag ->
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)
                            ) {
                                Text(
                                    text = "#$tag",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }

                if (item.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Spacer(modifier = Modifier.height(6.dp))

                // Actions row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Search in nearby local & online stores
                    if (onSearchInStores != null) {
                        IconButton(
                            onClick = onSearchInStores,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Storefront,
                                contentDescription = "Buscar en comercios cercanos",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Open in Store button
                    if (item.productUrl.isNotBlank()) {
                        IconButton(
                            onClick = onOpenLink,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Ver en tienda",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    // Move to Closet
                    IconButton(
                        onClick = onMoveToCloset,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Checkroom,
                            contentDescription = "Mover a mi armario",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Edit
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    // Delete
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

private val QUICK_WISHLIST_STORES = listOf(
    "Tienda local",
    "Zara",
    "SHEIN",
    "Amazon",
    "Vinted",
    "Zalando"
)

private data class WishlistStepMeta(
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

@Composable
private fun AddWishlistDialog(
    initialUrl: String? = null,
    isAnalyzing: Boolean,
    progressText: String?,
    preview: ProductAiAnalysis?,
    onAnalyze: (String) -> Unit,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        url: String,
        imageUrl: String,
        description: String,
        styleTags: List<String>,
        category: String,
        color: String,
        price: String,
        storeName: String
    ) -> Unit
) {
    val context = LocalContext.current
    var urlInput by remember { mutableStateOf(initialUrl ?: "") }
    var lastAnalyzedUrl by remember { mutableStateOf(initialUrl ?: "") }
    var title by remember { mutableStateOf("") }
    var imageUrl by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var storeName by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Moda") }
    var color by remember { mutableStateOf("") }
    var price by remember { mutableStateOf("") }
    val styleTags = remember { mutableStateListOf<String>() }
    var customTagInput by remember { mutableStateOf("") }
    var aiAutoFilledSummary by remember { mutableStateOf<String?>(null) }

    // Automatic trigger: whenever user types or pastes a valid link, fetch metadata & photo automatically
    LaunchedEffect(urlInput) {
        val trimmed = urlInput.trim()
        val isValidUrl = trimmed.isNotBlank() && (
            trimmed.startsWith("http://", ignoreCase = true) ||
                trimmed.startsWith("https://", ignoreCase = true) ||
                trimmed.contains("shein", ignoreCase = true) ||
                trimmed.contains("amazon", ignoreCase = true) ||
                trimmed.contains("zara", ignoreCase = true) ||
                trimmed.contains("aliexpress", ignoreCase = true) ||
                trimmed.contains("pullandbear", ignoreCase = true) ||
                trimmed.contains("bershka", ignoreCase = true) ||
                trimmed.contains("stradivarius", ignoreCase = true) ||
                trimmed.contains("asos", ignoreCase = true) ||
                trimmed.contains(".com", ignoreCase = true) ||
                trimmed.contains(".es", ignoreCase = true)
            )

        if (isValidUrl && trimmed != lastAnalyzedUrl && !isAnalyzing) {
            if (trimmed.length > 25) {
                delay(200)
            } else {
                delay(600)
            }
            if (trimmed != lastAnalyzedUrl) {
                lastAnalyzedUrl = trimmed
                onAnalyze(trimmed)
            }
        }
    }

    // When product is analyzed, update image and fields automatically
    LaunchedEffect(preview) {
        preview?.let { p ->
            title = p.title
            if (p.imageUrl.isNotBlank()) imageUrl = p.imageUrl
            if (p.description.isNotBlank()) description = p.description
            if (p.storeName.isNotBlank()) storeName = p.storeName
            if (p.category.isNotBlank()) category = p.category
            if (p.color.isNotBlank()) color = p.color
            if (p.price.isNotBlank()) price = p.price
            if (p.productUrl.isNotBlank() && urlInput.isBlank()) {
                urlInput = p.productUrl
            }
            styleTags.clear()
            styleTags.addAll(p.styleTags)
            aiAutoFilledSummary = listOfNotNull(
                p.storeName.takeIf { it.isNotBlank() },
                p.category.takeIf { it.isNotBlank() },
                p.price.takeIf { it.isNotBlank() }
            ).joinToString(" · ").ifBlank { "Datos rellenados con IA" }
        }
    }

    WishlistStudioModal(
        modalTitle = "Nuevo deseo",
        saveLabel = "Guardar deseo",
        urlInput = urlInput,
        onUrlInputChange = { urlInput = it },
        title = title,
        onTitleChange = { title = it },
        imageUrl = imageUrl,
        onImageUrlChange = { imageUrl = it },
        storeName = storeName,
        onStoreNameChange = { storeName = it },
        price = price,
        onPriceChange = { price = it },
        category = category,
        onCategoryChange = { category = it },
        color = color,
        onColorChange = { color = it },
        styleTags = styleTags,
        customTagInput = customTagInput,
        onCustomTagInputChange = { customTagInput = it },
        onToggleStyleTag = { tag ->
            if (styleTags.any { it.equals(tag, ignoreCase = true) }) {
                styleTags.removeAll { it.equals(tag, ignoreCase = true) }
            } else {
                styleTags.add(tag)
            }
        },
        onAddCustomStyleTag = {
            val trimmed = customTagInput.trim()
            if (trimmed.isNotBlank() && styleTags.none { it.equals(trimmed, ignoreCase = true) }) {
                styleTags.add(trimmed)
                customTagInput = ""
            }
        },
        description = description,
        onDescriptionChange = { description = it },
        showAiAnalyze = true,
        isAnalyzing = isAnalyzing,
        progressText = progressText,
        aiAutoFilledSummary = aiAutoFilledSummary,
        onPasteUrlAndAnalyze = { pasted ->
            urlInput = pasted
            lastAnalyzedUrl = pasted
            if (pasted.isNotBlank()) onAnalyze(pasted)
        },
        onAnalyzeClick = {
            val trimmed = urlInput.trim()
            if (trimmed.isNotBlank()) {
                lastAnalyzedUrl = trimmed
                onAnalyze(trimmed)
            }
        },
        onDismiss = onDismiss,
        onSaveClick = {
            if (title.isBlank()) {
                Toast.makeText(context, "Añade el nombre de la prenda en el paso 2", Toast.LENGTH_SHORT).show()
            } else {
                onSave(
                    title.trim(),
                    urlInput.trim(),
                    imageUrl.trim(),
                    description.trim(),
                    styleTags.toList(),
                    category.trim().ifBlank { "Moda" },
                    color.trim(),
                    price.trim(),
                    storeName.trim()
                )
            }
        }
    )
}

@Composable
private fun EditWishlistDialog(
    item: WishlistItem,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        url: String,
        imageUrl: String,
        description: String,
        styleTags: List<String>,
        category: String,
        color: String,
        price: String,
        storeName: String
    ) -> Unit
) {
    val context = LocalContext.current
    var title by remember(item.id) { mutableStateOf(item.title) }
    var productUrl by remember(item.id) { mutableStateOf(item.productUrl) }
    var imageUrl by remember(item.id) { mutableStateOf(item.imageUrl) }
    var description by remember(item.id) { mutableStateOf(item.description) }
    var storeName by remember(item.id) { mutableStateOf(item.storeName) }
    var category by remember(item.id) { mutableStateOf(item.category) }
    var color by remember(item.id) { mutableStateOf(item.color) }
    var price by remember(item.id) { mutableStateOf(item.price) }
    val styleTags = remember(item.id) { mutableStateListOf<String>().apply { addAll(item.styleTags) } }
    var customTagInput by remember(item.id) { mutableStateOf("") }

    WishlistStudioModal(
        modalTitle = "Editar deseo",
        saveLabel = "Guardar cambios",
        urlInput = productUrl,
        onUrlInputChange = { productUrl = it },
        title = title,
        onTitleChange = { title = it },
        imageUrl = imageUrl,
        onImageUrlChange = { imageUrl = it },
        storeName = storeName,
        onStoreNameChange = { storeName = it },
        price = price,
        onPriceChange = { price = it },
        category = category,
        onCategoryChange = { category = it },
        color = color,
        onColorChange = { color = it },
        styleTags = styleTags,
        customTagInput = customTagInput,
        onCustomTagInputChange = { customTagInput = it },
        onToggleStyleTag = { tag ->
            if (styleTags.any { it.equals(tag, ignoreCase = true) }) {
                styleTags.removeAll { it.equals(tag, ignoreCase = true) }
            } else {
                styleTags.add(tag)
            }
        },
        onAddCustomStyleTag = {
            val trimmed = customTagInput.trim()
            if (trimmed.isNotBlank() && styleTags.none { it.equals(trimmed, ignoreCase = true) }) {
                styleTags.add(trimmed)
                customTagInput = ""
            }
        },
        description = description,
        onDescriptionChange = { description = it },
        showAiAnalyze = false,
        isAnalyzing = false,
        progressText = null,
        aiAutoFilledSummary = null,
        onPasteUrlAndAnalyze = { pasted -> productUrl = pasted },
        onAnalyzeClick = {},
        onDismiss = onDismiss,
        onSaveClick = {
            if (title.isBlank()) {
                Toast.makeText(context, "El nombre de la prenda es obligatorio", Toast.LENGTH_SHORT).show()
            } else {
                onSave(
                    title.trim(),
                    productUrl.trim(),
                    imageUrl.trim(),
                    description.trim(),
                    styleTags.toList(),
                    category.trim().ifBlank { "Moda" },
                    color.trim(),
                    price.trim(),
                    storeName.trim()
                )
            }
        }
    )
}

@Composable
private fun WishlistStudioModal(
    modalTitle: String,
    saveLabel: String,
    urlInput: String,
    onUrlInputChange: (String) -> Unit,
    title: String,
    onTitleChange: (String) -> Unit,
    imageUrl: String,
    onImageUrlChange: (String) -> Unit,
    storeName: String,
    onStoreNameChange: (String) -> Unit,
    price: String,
    onPriceChange: (String) -> Unit,
    category: String,
    onCategoryChange: (String) -> Unit,
    color: String,
    onColorChange: (String) -> Unit,
    styleTags: List<String>,
    customTagInput: String,
    onCustomTagInputChange: (String) -> Unit,
    onToggleStyleTag: (String) -> Unit,
    onAddCustomStyleTag: () -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    showAiAnalyze: Boolean,
    isAnalyzing: Boolean,
    progressText: String?,
    aiAutoFilledSummary: String?,
    onPasteUrlAndAnalyze: (String) -> Unit,
    onAnalyzeClick: () -> Unit,
    onDismiss: () -> Unit,
    onSaveClick: () -> Unit,
    initialStep: Int = 0,
    wrapInDialog: Boolean = true
) {
    val context = LocalContext.current
    var currentStep by remember { mutableIntStateOf(initialStep) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            val savedPath = ImageStorageManager.saveUri(context, uri, "wishlist")
            if (savedPath != null) {
                onImageUrlChange(savedPath)
            } else {
                Toast.makeText(context, "No se pudo guardar la imagen", Toast.LENGTH_SHORT).show()
            }
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        val uri = tempCameraUri
        if (success && uri != null) {
            val savedPath = ImageStorageManager.saveUri(context, uri, "wishlist")
            if (savedPath != null) {
                onImageUrlChange(savedPath)
            }
        }
    }

    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val uri = UriUtils.createTempImageUri(context)
            tempCameraUri = uri
            cameraLauncher.launch(uri)
        } else {
            Toast.makeText(context, "Permiso de cámara denegado", Toast.LENGTH_SHORT).show()
        }
    }

    val steps = remember {
        listOf(
            WishlistStepMeta("Foto y link", "Enlace inteligente o foto", Icons.Default.AutoAwesome),
            WishlistStepMeta("Prenda", "Nombre, tienda y color", Icons.Outlined.Category),
            WishlistStepMeta("Estilo", "Etiquetas y notas", Icons.Default.Style)
        )
    }

    val modalContent: @Composable () -> Unit = {
        Surface(
            modifier = Modifier
                .fillMaxWidth(if (wrapInDialog) 0.94f else 1f)
                .heightIn(max = 760.dp),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp,
            shadowElevation = 16.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Editorial Gradient Header (matching Armario Digital & Lookbook)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                                    MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.38f)
                                )
                            )
                        )
                        .padding(horizontal = 20.dp, vertical = 16.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CardGiftcard,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = modalTitle,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Paso ${currentStep + 1} de ${steps.size} · ${steps[currentStep].subtitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            FilledTonalIconButton(
                                onClick = onDismiss,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f)
                                ),
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Cerrar",
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Interactive 3-Step Pill Bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            steps.forEachIndexed { index, stepMeta ->
                                val isActive = currentStep == index
                                val isCompleted = index < currentStep
                                Surface(
                                    onClick = { currentStep = index },
                                    shape = RoundedCornerShape(14.dp),
                                    color = when {
                                        isActive -> MaterialTheme.colorScheme.primary
                                        isCompleted -> MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.74f)
                                    },
                                    border = if (!isActive) {
                                        BorderStroke(
                                            1.dp,
                                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                        )
                                    } else null,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = if (isCompleted) Icons.Default.Check else stepMeta.icon,
                                            contentDescription = null,
                                            tint = when {
                                                isActive -> MaterialTheme.colorScheme.onPrimary
                                                isCompleted -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = stepMeta.title,
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            color = when {
                                                isActive -> MaterialTheme.colorScheme.onPrimary
                                                isCompleted -> MaterialTheme.colorScheme.primary
                                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Animated Step Content
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    label = "wishlist_step_cards"
                ) { step ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (step) {
                            0 -> WishlistLinkAndPhotoStepCard(
                                urlInput = urlInput,
                                onUrlInputChange = onUrlInputChange,
                                imageUrl = imageUrl,
                                onImageUrlChange = onImageUrlChange,
                                storeName = storeName,
                                price = price,
                                showAiAnalyze = showAiAnalyze,
                                isAnalyzing = isAnalyzing,
                                progressText = progressText,
                                aiAutoFilledSummary = aiAutoFilledSummary,
                                onPasteFromClipboard = {
                                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                    val clip = clipboard.primaryClip
                                    val pasted = clip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.text?.toString()?.trim().orEmpty()
                                    if (pasted.isNotBlank()) {
                                        onPasteUrlAndAnalyze(pasted)
                                    } else {
                                        Toast.makeText(context, "El portapapeles está vacío", Toast.LENGTH_SHORT).show()
                                    }
                                },
                                onAnalyzeClick = onAnalyzeClick,
                                onTakePhoto = { cameraPermissionLauncher.launch(Manifest.permission.CAMERA) },
                                onPickGallery = { galleryLauncher.launch("image/*") },
                                onJumpToDetails = { currentStep = 1 }
                            )

                            1 -> WishlistProductDetailsStepCard(
                                title = title,
                                onTitleChange = onTitleChange,
                                storeName = storeName,
                                onStoreNameChange = onStoreNameChange,
                                price = price,
                                onPriceChange = onPriceChange,
                                category = category,
                                onCategoryChange = onCategoryChange,
                                color = color,
                                onColorChange = onColorChange
                            )

                            2 -> WishlistStyleAndSummaryStepCard(
                                title = title,
                                imageUrl = imageUrl,
                                storeName = storeName,
                                price = price,
                                category = category,
                                color = color,
                                styleTags = styleTags,
                                customTagInput = customTagInput,
                                onCustomTagInputChange = onCustomTagInputChange,
                                onToggleStyleTag = onToggleStyleTag,
                                onAddCustomStyleTag = onAddCustomStyleTag,
                                description = description,
                                onDescriptionChange = onDescriptionChange
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Sticky Footer Actions
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (currentStep == 0) {
                        TextButton(onClick = onDismiss) {
                            Text("Cancelar")
                        }
                    } else {
                        TextButton(onClick = { currentStep -= 1 }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Anterior")
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (currentStep < steps.lastIndex && title.isNotBlank()) {
                            TextButton(onClick = onSaveClick) {
                                Text(
                                    text = "Guardar ya",
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        if (currentStep < steps.lastIndex) {
                            Button(
                                onClick = { currentStep += 1 },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp)
                            ) {
                                Text("Siguiente", fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            Button(
                                onClick = {
                                    if (title.isBlank()) {
                                        currentStep = 1
                                    }
                                    onSaveClick()
                                },
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(saveLabel, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }

    if (wrapInDialog) {
        Dialog(
            onDismissRequest = onDismiss,
            properties = DialogProperties(usePlatformDefaultWidth = false),
            content = modalContent
        )
    } else {
        modalContent()
    }
}

@Composable
private fun WishlistLinkAndPhotoStepCard(
    urlInput: String,
    onUrlInputChange: (String) -> Unit,
    imageUrl: String,
    onImageUrlChange: (String) -> Unit,
    storeName: String,
    price: String,
    showAiAnalyze: Boolean,
    isAnalyzing: Boolean,
    progressText: String?,
    aiAutoFilledSummary: String?,
    onPasteFromClipboard: () -> Unit,
    onAnalyzeClick: () -> Unit,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onJumpToDetails: () -> Unit
) {
    val context = LocalContext.current
    var showManualPhotoUrl by remember { mutableStateOf(false) }

    // Secondary Card 1: Smart Product Link + AI Magic Extraction
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Link,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Enlace del producto",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "SHEIN, Zara, Amazon, Vinted o cualquier web",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            OutlinedTextField(
                value = urlInput,
                onValueChange = onUrlInputChange,
                placeholder = {
                    Text(
                        "Pega aquí el enlace de la prenda...",
                        style = MaterialTheme.typography.bodySmall
                    )
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (urlInput.isNotBlank()) {
                            IconButton(
                                onClick = { onUrlInputChange("") },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Default.Clear,
                                    contentDescription = "Limpiar enlace",
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = onPasteFromClipboard,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                Icons.Default.ContentPaste,
                                contentDescription = "Pegar enlace",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            )

            if (showAiAnalyze) {
                Button(
                    onClick = onAnalyzeClick,
                    enabled = urlInput.isNotBlank() && !isAnalyzing,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 11.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (isAnalyzing) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = progressText ?: "Obteniendo foto y detalles con IA...",
                            style = MaterialTheme.typography.labelLarge
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Analizar enlace con IA",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }

                if (!aiAutoFilledSummary.isNullOrBlank() && !isAnalyzing) {
                    Surface(
                        onClick = onJumpToDetails,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Detectado: $aiAutoFilledSummary",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Revisar →",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }

    // Secondary Card 2: Editorial Photo Studio Card (Auto-fetched, Camera, Gallery or URL)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Image,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Foto de la prenda",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                if (imageUrl.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Text(
                            text = "Lista",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(185.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.surface,
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                        shape = RoundedCornerShape(18.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                when {
                    imageUrl.isNotBlank() -> {
                        val imageModel: Any = if (imageUrl.startsWith("/")) {
                            File(imageUrl)
                        } else {
                            imageUrl
                        }
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(imageModel)
                                .crossfade(true)
                                .build(),
                            contentDescription = "Foto prenda deseada",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        if (storeName.isNotBlank()) {
                            Surface(
                                color = Color.Black.copy(alpha = 0.72f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = storeName,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (price.isNotBlank()) {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = price,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                )
                            }
                        }

                        FilledTonalIconButton(
                            onClick = { onImageUrlChange("") },
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = Color.Black.copy(alpha = 0.58f),
                                contentColor = Color.White
                            ),
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(10.dp)
                                .size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Quitar foto",
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    isAnalyzing -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(16.dp)
                        ) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(28.dp)
                            )
                            Text(
                                text = "Obteniendo la imagen del producto...",
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    else -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(18.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.ShoppingBag,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Text(
                                text = "Sin foto todavía",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = "Pega un enlace arriba para extraerla o súbela desde tu móvil",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }

            // Camera + Gallery Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilledTonalButton(
                    onClick = onTakePhoto,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoCamera,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Cámara", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }

                OutlinedButton(
                    onClick = onPickGallery,
                    shape = RoundedCornerShape(14.dp),
                    contentPadding = PaddingValues(vertical = 10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.PhotoLibrary,
                        contentDescription = null,
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Galería", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                TextButton(
                    onClick = { showManualPhotoUrl = !showManualPhotoUrl },
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = if (showManualPhotoUrl) "Ocultar URL de imagen" else "Pegar URL de imagen manualmente",
                        style = MaterialTheme.typography.labelSmall
                    )
                }
            }

            AnimatedVisibility(visible = showManualPhotoUrl) {
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = onImageUrlChange,
                    label = { Text("URL directa de la imagen") },
                    placeholder = { Text("https://...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WishlistProductDetailsStepCard(
    title: String,
    onTitleChange: (String) -> Unit,
    storeName: String,
    onStoreNameChange: (String) -> Unit,
    price: String,
    onPriceChange: (String) -> Unit,
    category: String,
    onCategoryChange: (String) -> Unit,
    color: String,
    onColorChange: (String) -> Unit
) {
    // Secondary Card 1: Name, Store & Price
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Storefront,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Datos de la prenda",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }

            OutlinedTextField(
                value = title,
                onValueChange = onTitleChange,
                label = { Text("Nombre de la prenda *") },
                placeholder = { Text("Ej. Botas Chelsea negras de piel") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = storeName,
                    onValueChange = onStoreNameChange,
                    label = { Text("Tienda") },
                    placeholder = { Text("Ej. Zara, local...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1.25f)
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = onPriceChange,
                    label = { Text("Precio") },
                    placeholder = { Text("39,95 €") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(0.95f)
                )
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(QUICK_WISHLIST_STORES) { quickStore ->
                    val selected = storeName.equals(quickStore, ignoreCase = true)
                    FilterChip(
                        selected = selected,
                        onClick = { onStoreNameChange(quickStore) },
                        shape = RoundedCornerShape(12.dp),
                        label = {
                            Text(
                                text = quickStore,
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    )
                }
            }
        }
    }

    // Secondary Card 2: Category Chips
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Category,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Categoría",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                if (category.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = category,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ClothingCategory.entries.forEach { cat ->
                    val isSelected = category.equals(cat.displayName, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = { onCategoryChange(cat.displayName) },
                        shape = RoundedCornerShape(12.dp),
                        label = {
                            Text(
                                text = cat.displayName,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        } else null
                    )
                }
            }

            OutlinedTextField(
                value = category,
                onValueChange = onCategoryChange,
                label = { Text("Categoría personalizada") },
                placeholder = { Text("Ej. Botas, Trench, Bolso...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    // Secondary Card 3: Visual Color Swatches (same style as DigitalClosetScreen)
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Palette,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Color principal",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                if (color.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(presetColorToComposeColor(color))
                                    .border(0.75.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = color,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PRESET_COLORS.forEach { colorName ->
                    val swatchColor = presetColorToComposeColor(colorName)
                    val isSelected = color.equals(colorName, ignoreCase = true)
                    val checkTint = if (swatchColor.luminance() > 0.55f) Color(0xFF1A1A1A) else Color.White

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onColorChange(colorName) }
                            .padding(vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .then(
                                    if (isSelected) {
                                        Modifier
                                            .border(2.5.dp, MaterialTheme.colorScheme.primary, CircleShape)
                                            .padding(3.dp)
                                    } else {
                                        Modifier.border(
                                            1.dp,
                                            MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                                            CircleShape
                                        )
                                    }
                                )
                                .clip(CircleShape)
                                .background(swatchColor),
                            contentAlignment = Alignment.Center
                        ) {
                            if (isSelected) {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    tint = checkTint,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = colorName,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            ),
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            OutlinedTextField(
                value = color,
                onValueChange = onColorChange,
                label = { Text("Otro tono o estampado") },
                placeholder = { Text("Ej. Burdeos, camel, cuadros...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WishlistStyleAndSummaryStepCard(
    title: String,
    imageUrl: String,
    storeName: String,
    price: String,
    category: String,
    color: String,
    styleTags: List<String>,
    customTagInput: String,
    onCustomTagInputChange: (String) -> Unit,
    onToggleStyleTag: (String) -> Unit,
    onAddCustomStyleTag: () -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit
) {
    val context = LocalContext.current
    val allTags = remember(styleTags.toList()) {
        (PRESET_WISHLIST_STYLES + styleTags).distinctBy { it.lowercase() }
    }

    // Secondary Card 1: Style Tags
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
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
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Style,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Estilos y vibras",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                if (styleTags.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${styleTags.size} elegidos",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                allTags.forEach { style ->
                    val isSelected = styleTags.any { it.equals(style, ignoreCase = true) }
                    FilterChip(
                        selected = isSelected,
                        onClick = { onToggleStyleTag(style) },
                        shape = RoundedCornerShape(12.dp),
                        label = {
                            Text(
                                text = "#$style",
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                        leadingIcon = if (isSelected) {
                            {
                                Icon(
                                    imageVector = Icons.Default.Check,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        } else null
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = customTagInput,
                    onValueChange = onCustomTagInputChange,
                    label = { Text("Añadir otro estilo") },
                    placeholder = { Text("Ej. Minimalista, Fiesta...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalIconButton(
                    onClick = onAddCustomStyleTag,
                    enabled = customTagInput.isNotBlank(),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Añadir estilo")
                }
            }
        }
    }

    // Secondary Card 2: Notes
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = "Notas personales",
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
            )
            OutlinedTextField(
                value = description,
                onValueChange = onDescriptionChange,
                placeholder = { Text("Talla recomendada, con qué combinarla, rebajas...") },
                maxLines = 3,
                minLines = 2,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    // Secondary Card 3: Live Editorial Summary Preview
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surface),
                contentAlignment = Alignment.Center
            ) {
                if (imageUrl.isNotBlank()) {
                    val imageModel: Any = if (imageUrl.startsWith("/")) {
                        File(imageUrl)
                    } else {
                        imageUrl
                    }
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(imageModel)
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.CardGiftcard,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "RESUMEN DE TU DESEO",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = title.ifBlank { "Sin nombre todavía" },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val metaText = listOfNotNull(
                    storeName.takeIf { it.isNotBlank() },
                    category.takeIf { it.isNotBlank() },
                    color.takeIf { it.isNotBlank() },
                    price.takeIf { it.isNotBlank() }
                ).joinToString(" · ")
                if (metaText.isNotBlank()) {
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Preview(name = "Wishlist Studio Modal - Paso 1", showBackground = true)
@Composable
private fun AddWishlistStudioPreview() {
    MyOutfitTheme(darkTheme = true, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.padding(12.dp)) {
                WishlistStudioModal(
                    modalTitle = "Nuevo deseo",
                    saveLabel = "Guardar deseo",
                    urlInput = "https://www.zara.com/es/botas-piel-negras",
                    onUrlInputChange = {},
                    title = "Botas Chelsea de piel negras",
                    onTitleChange = {},
                    imageUrl = "",
                    onImageUrlChange = {},
                    storeName = "Zara",
                    onStoreNameChange = {},
                    price = "69,95 €",
                    onPriceChange = {},
                    category = "Calzado",
                    onCategoryChange = {},
                    color = "Negro",
                    onColorChange = {},
                    styleTags = listOf("Streetwear", "Casual"),
                    customTagInput = "",
                    onCustomTagInputChange = {},
                    onToggleStyleTag = {},
                    onAddCustomStyleTag = {},
                    description = "",
                    onDescriptionChange = {},
                    showAiAnalyze = true,
                    isAnalyzing = false,
                    progressText = null,
                    aiAutoFilledSummary = "Zara · Calzado · 69,95 €",
                    onPasteUrlAndAnalyze = {},
                    onAnalyzeClick = {},
                    onDismiss = {},
                    onSaveClick = {},
                    initialStep = 0,
                    wrapInDialog = false
                )
            }
        }
    }
}

@Preview(name = "Wishlist Studio Modal - Paso 2", showBackground = true)
@Composable
private fun AddWishlistDetailsStepPreview() {
    MyOutfitTheme(darkTheme = true, dynamicColor = false) {
        Surface(color = MaterialTheme.colorScheme.background) {
            Box(modifier = Modifier.padding(12.dp)) {
                WishlistStudioModal(
                    modalTitle = "Nuevo deseo",
                    saveLabel = "Guardar deseo",
                    urlInput = "https://www.zara.com/es/botas-piel-negras",
                    onUrlInputChange = {},
                    title = "Botas Chelsea de piel negras",
                    onTitleChange = {},
                    imageUrl = "",
                    onImageUrlChange = {},
                    storeName = "Zara",
                    onStoreNameChange = {},
                    price = "69,95 €",
                    onPriceChange = {},
                    category = "Calzado",
                    onCategoryChange = {},
                    color = "Negro",
                    onColorChange = {},
                    styleTags = listOf("Streetwear", "Casual"),
                    customTagInput = "",
                    onCustomTagInputChange = {},
                    onToggleStyleTag = {},
                    onAddCustomStyleTag = {},
                    description = "",
                    onDescriptionChange = {},
                    showAiAnalyze = true,
                    isAnalyzing = false,
                    progressText = null,
                    aiAutoFilledSummary = null,
                    onPasteUrlAndAnalyze = {},
                    onAnalyzeClick = {},
                    onDismiss = {},
                    onSaveClick = {},
                    initialStep = 1,
                    wrapInDialog = false
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MoveToClosetDialog(
    item: WishlistItem,
    onDismiss: () -> Unit,
    onConfirm: (category: ClothingCategory, color: String, deleteFromWishlist: Boolean) -> Unit
) {
    var selectedCategory by remember {
        mutableStateOf(
            ClothingCategory.entries.firstOrNull {
                it.displayName.contains(item.category, ignoreCase = true) || item.category.contains(it.name, ignoreCase = true)
            } ?: ClothingCategory.TOPS
        )
    }
    var selectedColor by remember { mutableStateOf(item.color.ifBlank { "Negro" }) }
    var deleteFromWishlist by remember { mutableStateOf(true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Checkroom,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text("¡Comprado! Mover al Armario", style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold))
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    text = "Vas a añadir '${item.title}' a tus prendas reales del armario para crear conjuntos.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "Selecciona la Categoría en tu Armario:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ClothingCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.displayName) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Color Principal:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PRESET_COLORS.forEach { col ->
                        FilterChip(
                            selected = selectedColor.equals(col, ignoreCase = true),
                            onClick = { selectedColor = col },
                            label = { Text(col) }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { deleteFromWishlist = !deleteFromWishlist }
                        .padding(4.dp)
                ) {
                    Checkbox(
                        checked = deleteFromWishlist,
                        onCheckedChange = { deleteFromWishlist = it }
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Eliminar de la Lista de Deseos al pasar al armario",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(selectedCategory, selectedColor, deleteFromWishlist) }
            ) {
                Text("Añadir a mi Armario")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancelar")
            }
        }
    )
}
