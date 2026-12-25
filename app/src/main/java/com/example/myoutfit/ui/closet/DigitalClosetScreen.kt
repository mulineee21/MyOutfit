package com.example.myoutfit.ui.closet

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SettingsBackupRestore
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.lifecycle.compose.collectAsStateWithLifecycle

import coil.compose.AsyncImage
import com.example.myoutfit.data.local.entity.ClothingCategory
import com.example.myoutfit.data.local.entity.ClothingItem
import com.example.myoutfit.ui.theme.MyOutfitTheme
import com.example.myoutfit.util.UriUtils

val PRESET_COLORS = listOf("Negro", "Blanco", "Gris", "Rojo", "Azul", "Verde", "Amarillo", "Rosa", "Beige", "Marrón")
val PRESET_STYLE_TAGS = listOf("Gótico", "Colorido", "Casual", "Formal", "Streetwear", "Vintage", "Elegante", "Deportivo", "Minimalista")

fun presetColorToComposeColor(colorName: String): Color = when (colorName.trim().lowercase()) {
    "negro" -> Color(0xFF1E1E22)
    "blanco" -> Color(0xFFF6F6F8)
    "gris" -> Color(0xFF8E9199)
    "rojo" -> Color(0xFFD63B40)
    "azul" -> Color(0xFF2E6FD1)
    "verde" -> Color(0xFF2E8B57)
    "amarillo" -> Color(0xFFE9C440)
    "rosa" -> Color(0xFFE667A1)
    "beige" -> Color(0xFFD8C2A2)
    "marrón", "marron" -> Color(0xFF7D4F30)
    else -> Color(0xFF9C89B8)
}

fun ClothingCategory.getDisplayName(): String = this.displayName

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DigitalClosetScreen(
    viewModel: DigitalClosetViewModel,
    modifier: Modifier = Modifier,
    onOpenBackup: () -> Unit = {},
    onOpenProfile: () -> Unit = {}
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.userMessage) {
        uiState.userMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearUserMessage()
        }
    }

    Scaffold(
        modifier = modifier,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.Checkroom,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Armario Digital",
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = onOpenProfile) {
                        Icon(
                            imageVector = Icons.Default.AccountCircle,
                            contentDescription = "Mi Perfil",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(onClick = onOpenBackup) {
                        Icon(
                            imageVector = Icons.Default.SettingsBackupRestore,
                            contentDescription = "Copia de Seguridad y Migración",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { viewModel.setAddDialogOpen(true) },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(imageVector = Icons.Default.Add, contentDescription = "Añadir Prenda")
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search Bar
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = { viewModel.onSearchQueryChanged(it) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text("Buscar por color, etiqueta o descripción...") },
                leadingIcon = {
                    Icon(imageVector = Icons.Default.Search, contentDescription = "Buscar")
                },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onSearchQueryChanged("") }) {
                            Icon(imageVector = Icons.Default.Clear, contentDescription = "Limpiar")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp)
            )

            // Category Chips Selector
            CategorySelectorRow(
                selectedCategory = uiState.selectedCategory,
                onCategorySelected = { viewModel.onCategorySelected(it) }
            )

            Spacer(modifier = Modifier.height(8.dp))

            // Closet Items Grid
            if (uiState.items.isEmpty()) {
                EmptyClosetView(
                    searchQuery = uiState.searchQuery,
                    selectedCategory = uiState.selectedCategory,
                    onAddClick = { viewModel.setAddDialogOpen(true) }
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 160.dp),
                    contentPadding = PaddingValues(16.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(
                        items = uiState.items,
                        key = { it.id }
                    ) { clothingItem ->
                        ClothingItemCard(
                            item = clothingItem,
                            onEditClick = { viewModel.setItemToEdit(clothingItem) },
                            onDeleteClick = { viewModel.setItemToDelete(clothingItem) }
                        )
                    }
                }
            }
        }
    }

    // Add Clothing Dialog
    if (uiState.isAddDialogOpen) {
        AddClothingDialog(
            isAiCategorizing = uiState.isAiCategorizing,
            aiCategorizationMessage = uiState.aiCategorizationMessage,
            isAiCategorizationEnabled = uiState.isAiCategorizationEnabled,
            onToggleAiCategorization = viewModel::toggleAiCategorization,
            onCategorizeWithAi = { uri, onResult ->
                viewModel.categorizeImageWithAi(context, uri, onResult)
            },
            onDismiss = { viewModel.setAddDialogOpen(false) },
            onSave = { imageUri, category, color, styleTags, description ->
                viewModel.addClothingItem(context, imageUri, category, color, styleTags, description)
            }
        )
    }

    // Edit Clothing Dialog
    uiState.itemToEdit?.let { item ->
        EditClothingDialog(
            item = item,
            onDismiss = { viewModel.setItemToEdit(null) },
            onSave = { newImageUri, category, color, styleTags, description ->
                viewModel.updateClothingItem(
                    context = context,
                    originalItem = item,
                    newImageUri = newImageUri,
                    category = category,
                    color = color,
                    styleTags = styleTags,
                    description = description
                )
            }
        )
    }

    // Delete Confirmation Dialog
    uiState.itemToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { viewModel.setItemToDelete(null) },
            title = { Text("Eliminar prenda") },
            text = { Text("¿Estás seguro de que deseas eliminar esta prenda del armario?") },
            confirmButton = {
                TextButton(
                    onClick = { viewModel.deleteClothingItem(item) }
                ) {
                    Text("Eliminar", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.setItemToDelete(null) }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
fun CategorySelectorRow(
    selectedCategory: ClothingCategory?,
    onCategorySelected: (ClothingCategory?) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        item {
            FilterChip(
                selected = selectedCategory == null,
                onClick = { onCategorySelected(null) },
                label = { Text("Todos") },
                leadingIcon = if (selectedCategory == null) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else null
            )
        }
        items(ClothingCategory.entries.toTypedArray()) { category ->
            FilterChip(
                selected = selectedCategory == category,
                onClick = { onCategorySelected(category) },
                label = { Text(category.getDisplayName()) },
                leadingIcon = if (selectedCategory == category) {
                    { Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else null
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ClothingItemCard(
    item: ClothingItem,
    onEditClick: () -> Unit,
    onDeleteClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    ElevatedCard(
        onClick = onEditClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                AsyncImage(
                    model = item.imagePath,
                    contentDescription = item.description.ifEmpty { item.category.getDisplayName() },
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                // Category badge overlay
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                    modifier = Modifier
                        .padding(8.dp)
                        .align(Alignment.TopStart)
                ) {
                    Text(
                        text = item.category.getDisplayName(),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }

                // Edit and Delete buttons overlay
                Row(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier
                            .size(32.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                shape = CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Edit,
                            contentDescription = "Editar prenda",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    IconButton(
                        onClick = onDeleteClick,
                        modifier = Modifier
                            .size(32.dp)
                            .background(
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                shape = CircleShape
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Eliminar prenda",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp)
            ) {
                if (item.color.isNotEmpty()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(bottom = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Palette,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = item.color,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (item.description.isNotEmpty()) {
                    Text(
                        text = item.description,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }

                // Style tags chips
                if (item.styleTags.isNotEmpty()) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        item.styleTags.take(3).forEach { tag ->
                            AssistChip(
                                onClick = {},
                                label = {
                                    Text(
                                        text = "#$tag",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = AssistChipDefaults.assistChipColors(
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    labelColor = MaterialTheme.colorScheme.onSecondaryContainer
                                ),
                                modifier = Modifier.height(24.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun EmptyClosetView(
    searchQuery: String,
    selectedCategory: ClothingCategory?,
    onAddClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Checkroom,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(72.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (searchQuery.isNotEmpty()) {
                    "No se encontraron prendas con \"$searchQuery\""
                } else if (selectedCategory != null) {
                    "No hay prendas en la categoría ${selectedCategory.getDisplayName()}"
                } else {
                    "Tu armario está vacío"
                },
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Añade tus prendas para empezar a armar tus outfits.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.outline,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(24.dp))
            Button(onClick = onAddClick) {
                Icon(imageVector = Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Añadir primera prenda")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AddClothingDialog(
    isAiCategorizing: Boolean = false,
    aiCategorizationMessage: String? = null,
    isAiCategorizationEnabled: Boolean = true,
    onToggleAiCategorization: (Boolean) -> Unit = {},
    onCategorizeWithAi: (Uri, (ClothingCategory, String, List<String>, String) -> Unit) -> Unit = { _, _ -> },
    onDismiss: () -> Unit,
    onSave: (
        imageUri: Uri?,
        category: ClothingCategory,
        color: String,
        styleTags: List<String>,
        description: String
    ) -> Unit
) {
    val context = LocalContext.current
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    var selectedCategory by remember { mutableStateOf(ClothingCategory.T_SHIRTS) }
    var selectedColor by remember { mutableStateOf("") }
    var customColorInput by remember { mutableStateOf("") }

    val selectedStyleTags = remember { mutableStateListOf<String>() }
    var customTagInput by remember { mutableStateOf("") }

    var description by remember { mutableStateOf("") }
    var aiAutoFilledSummary by remember { mutableStateOf<String?>(null) }

    val runAiCategorization: (Uri) -> Unit = { uri ->
        onCategorizeWithAi(uri) { cat, col, tags, desc ->
            selectedCategory = cat
            if (col.isNotBlank()) {
                val matchedPreset = PRESET_COLORS.firstOrNull { it.equals(col.trim(), ignoreCase = true) }
                if (matchedPreset != null) {
                    selectedColor = matchedPreset
                    customColorInput = ""
                } else {
                    selectedColor = col.trim()
                    customColorInput = col.trim()
                }
            }
            selectedStyleTags.clear()
            selectedStyleTags.addAll(tags)
            if (desc.isNotBlank()) description = desc
            val summaryParts = buildList {
                add(cat.getDisplayName())
                if (col.isNotBlank()) add(col.trim())
                if (tags.isNotEmpty()) add("#${tags.first()}")
            }
            aiAutoFilledSummary = summaryParts.joinToString(" · ")
        }
    }

    val onImageChosen: (Uri) -> Unit = { uri ->
        selectedImageUri = uri
        aiAutoFilledSummary = null
        if (isAiCategorizationEnabled) {
            runAiCategorization(uri)
        }
    }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUri != null) {
            onImageChosen(tempCameraUri!!)
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onImageChosen(uri)
        }
    }

    ClothingStudioModal(
        title = "Nueva prenda",
        saveLabel = "Guardar prenda",
        imageModel = selectedImageUri,
        hasPhoto = selectedImageUri != null,
        selectedCategory = selectedCategory,
        onSelectCategory = { selectedCategory = it },
        selectedColor = selectedColor,
        customColorInput = customColorInput,
        onSelectPresetColor = { colorName ->
            if (selectedColor.equals(colorName, ignoreCase = true)) {
                selectedColor = ""
            } else {
                selectedColor = colorName
                customColorInput = ""
            }
        },
        onCustomColorChange = {
            customColorInput = it
            selectedColor = it
        },
        selectedStyleTags = selectedStyleTags,
        customTagInput = customTagInput,
        onCustomTagInputChange = { customTagInput = it },
        onToggleTag = { tag ->
            if (selectedStyleTags.contains(tag)) selectedStyleTags.remove(tag) else selectedStyleTags.add(tag)
        },
        onAddCustomTag = {
            val trimmed = customTagInput.trim().removePrefix("#")
            if (trimmed.isNotBlank() && selectedStyleTags.none { it.equals(trimmed, ignoreCase = true) }) {
                selectedStyleTags.add(trimmed)
                customTagInput = ""
            }
        },
        description = description,
        onDescriptionChange = { description = it },
        onTakePhoto = {
            val uri = UriUtils.createTempImageUri(context)
            tempCameraUri = uri
            cameraLauncher.launch(uri)
        },
        onPickGallery = {
            galleryLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        showAiSection = true,
        isAiCategorizing = isAiCategorizing,
        aiCategorizationMessage = aiCategorizationMessage,
        isAiCategorizationEnabled = isAiCategorizationEnabled,
        aiAutoFilledSummary = aiAutoFilledSummary,
        onToggleAiCategorization = onToggleAiCategorization,
        onTriggerAiCategorization = {
            selectedImageUri?.let { runAiCategorization(it) }
        },
        onDismiss = onDismiss,
        onSaveClick = {
            if (selectedImageUri == null) {
                Toast.makeText(context, "Debes seleccionar o tomar una foto", Toast.LENGTH_SHORT).show()
            } else {
                val finalColor = selectedColor.ifEmpty { customColorInput }
                onSave(
                    selectedImageUri,
                    selectedCategory,
                    finalColor,
                    selectedStyleTags.toList(),
                    description
                )
            }
        }
    )
}

@Composable
fun EditClothingDialog(
    item: ClothingItem,
    onDismiss: () -> Unit,
    onSave: (
        newImageUri: Uri?,
        category: ClothingCategory,
        color: String,
        styleTags: List<String>,
        description: String
    ) -> Unit
) {
    val context = LocalContext.current
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var tempCameraUri by remember { mutableStateOf<Uri?>(null) }

    var selectedCategory by remember { mutableStateOf(item.category) }

    val isExistingColorPreset = PRESET_COLORS.any { it.equals(item.color, ignoreCase = true) }
    var selectedColor by remember { mutableStateOf(if (isExistingColorPreset) item.color else "") }
    var customColorInput by remember { mutableStateOf(if (!isExistingColorPreset) item.color else "") }

    val selectedStyleTags = remember { mutableStateListOf<String>().apply { addAll(item.styleTags) } }
    var customTagInput by remember { mutableStateOf("") }

    var description by remember { mutableStateOf(item.description) }

    val cameraLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicture()
    ) { success ->
        if (success && tempCameraUri != null) {
            selectedImageUri = tempCameraUri
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
        }
    }

    ClothingStudioModal(
        title = "Editar prenda",
        saveLabel = "Guardar cambios",
        imageModel = selectedImageUri ?: item.imagePath,
        hasPhoto = true,
        selectedCategory = selectedCategory,
        onSelectCategory = { selectedCategory = it },
        selectedColor = selectedColor,
        customColorInput = customColorInput,
        onSelectPresetColor = { colorName ->
            if (selectedColor.equals(colorName, ignoreCase = true)) {
                selectedColor = ""
            } else {
                selectedColor = colorName
                customColorInput = ""
            }
        },
        onCustomColorChange = {
            customColorInput = it
            if (it.isNotEmpty()) selectedColor = ""
        },
        selectedStyleTags = selectedStyleTags,
        customTagInput = customTagInput,
        onCustomTagInputChange = { customTagInput = it },
        onToggleTag = { tag ->
            if (selectedStyleTags.contains(tag)) selectedStyleTags.remove(tag) else selectedStyleTags.add(tag)
        },
        onAddCustomTag = {
            val trimmed = customTagInput.trim().removePrefix("#")
            if (trimmed.isNotBlank() && selectedStyleTags.none { it.equals(trimmed, ignoreCase = true) }) {
                selectedStyleTags.add(trimmed)
                customTagInput = ""
            }
        },
        description = description,
        onDescriptionChange = { description = it },
        onTakePhoto = {
            val uri = UriUtils.createTempImageUri(context)
            tempCameraUri = uri
            cameraLauncher.launch(uri)
        },
        onPickGallery = {
            galleryLauncher.launch(
                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
            )
        },
        showAiSection = false,
        isAiCategorizing = false,
        aiCategorizationMessage = null,
        isAiCategorizationEnabled = false,
        aiAutoFilledSummary = null,
        onToggleAiCategorization = {},
        onTriggerAiCategorization = {},
        onDismiss = onDismiss,
        onSaveClick = {
            val finalColor = selectedColor.ifEmpty { customColorInput }
            onSave(
                selectedImageUri,
                selectedCategory,
                finalColor,
                selectedStyleTags.toList(),
                description
            )
        }
    )
}

private data class ClothingStepMeta(
    val title: String,
    val subtitle: String,
    val icon: ImageVector
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClothingStudioModal(
    title: String,
    saveLabel: String,
    imageModel: Any?,
    hasPhoto: Boolean,
    selectedCategory: ClothingCategory,
    onSelectCategory: (ClothingCategory) -> Unit,
    selectedColor: String,
    customColorInput: String,
    onSelectPresetColor: (String) -> Unit,
    onCustomColorChange: (String) -> Unit,
    selectedStyleTags: List<String>,
    customTagInput: String,
    onCustomTagInputChange: (String) -> Unit,
    onToggleTag: (String) -> Unit,
    onAddCustomTag: () -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    showAiSection: Boolean,
    isAiCategorizing: Boolean,
    aiCategorizationMessage: String?,
    isAiCategorizationEnabled: Boolean,
    aiAutoFilledSummary: String?,
    onToggleAiCategorization: (Boolean) -> Unit,
    onTriggerAiCategorization: () -> Unit,
    onDismiss: () -> Unit,
    onSaveClick: () -> Unit,
    wrapInDialog: Boolean = true
) {
    var currentStep by remember { mutableIntStateOf(0) }
    val steps = remember {
        listOf(
            ClothingStepMeta("Foto", "Captura o sube la prenda", Icons.Default.PhotoCamera),
            ClothingStepMeta("Prenda", "Categoría y color principal", Icons.Outlined.Category),
            ClothingStepMeta("Estilo", "Etiquetas y notas finales", Icons.Default.Style)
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
                // Editorial Gradient Header
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                                    MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Checkroom,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "Paso ${currentStep + 1} de ${steps.size} · ${steps[currentStep].subtitle}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            FilledTonalIconButton(
                                onClick = onDismiss,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.8f)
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

                        // Interactive Step Pill Selector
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
                                        else -> MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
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
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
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
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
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
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Step Cards Area
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                    label = "clothing_step_cards"
                ) { step ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        when (step) {
                            0 -> PhotoAndAiStepCard(
                                imageModel = imageModel,
                                hasPhoto = hasPhoto,
                                showAiSection = showAiSection,
                                isAiCategorizing = isAiCategorizing,
                                aiCategorizationMessage = aiCategorizationMessage,
                                isAiCategorizationEnabled = isAiCategorizationEnabled,
                                aiAutoFilledSummary = aiAutoFilledSummary,
                                onTakePhoto = onTakePhoto,
                                onPickGallery = onPickGallery,
                                onToggleAiCategorization = onToggleAiCategorization,
                                onTriggerAiCategorization = onTriggerAiCategorization,
                                onJumpToDetails = { currentStep = 1 }
                            )

                            1 -> CategoryAndColorStepCard(
                                selectedCategory = selectedCategory,
                                onSelectCategory = onSelectCategory,
                                selectedColor = selectedColor,
                                customColorInput = customColorInput,
                                onSelectPresetColor = onSelectPresetColor,
                                onCustomColorChange = onCustomColorChange
                            )

                            2 -> StyleAndNotesStepCard(
                                imageModel = imageModel,
                                hasPhoto = hasPhoto,
                                selectedCategory = selectedCategory,
                                effectiveColor = selectedColor.ifEmpty { customColorInput },
                                selectedStyleTags = selectedStyleTags,
                                customTagInput = customTagInput,
                                onCustomTagInputChange = onCustomTagInputChange,
                                onToggleTag = onToggleTag,
                                onAddCustomTag = onAddCustomTag,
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
                        if (currentStep < steps.lastIndex && hasPhoto) {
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
                                onClick = onSaveClick,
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
private fun PhotoAndAiStepCard(
    imageModel: Any?,
    hasPhoto: Boolean,
    showAiSection: Boolean,
    isAiCategorizing: Boolean,
    aiCategorizationMessage: String?,
    isAiCategorizationEnabled: Boolean,
    aiAutoFilledSummary: String?,
    onTakePhoto: () -> Unit,
    onPickGallery: () -> Unit,
    onToggleAiCategorization: (Boolean) -> Unit,
    onTriggerAiCategorization: () -> Unit,
    onJumpToDetails: () -> Unit
) {
    // Primary Photo Studio Card
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
        ),
        border = BorderStroke(
            width = 1.dp,
            color = if (hasPhoto) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
            else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(235.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.35f)
                            )
                        )
                    )
                    .clickable(onClick = onTakePhoto),
                contentAlignment = Alignment.Center
            ) {
                if (hasPhoto && imageModel != null) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = "Foto de la prenda",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    // Bottom gradient scrim for quick replace actions
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(74.dp)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.68f))
                                )
                            )
                    )

                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = onTakePhoto,
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.PhotoCamera,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Repetir",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White
                                )
                            }
                        }

                        Surface(
                            onClick = onPickGallery,
                            shape = RoundedCornerShape(12.dp),
                            color = Color.Black.copy(alpha = 0.55f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Image,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Cambiar",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = Color.White
                                )
                            }
                        }
                    }

                    // Analyzing Overlay
                    if (isAiCategorizing) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.58f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    CircularProgressIndicator(
                                        strokeWidth = 2.5.dp,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text(
                                        text = aiCategorizationMessage ?: "Analizando con Gemini...",
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold)
                                    )
                                }
                            }
                        }
                    } else if (aiAutoFilledSummary != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.94f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "IA lista",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(20.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddAPhoto,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(32.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = "Sube una foto de tu prenda",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Una foto nítida ayuda a reconocer color, estilo y combinarla mejor",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }

            if (!hasPhoto) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = onTakePhoto,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.PhotoCamera,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Cámara", fontWeight = FontWeight.SemiBold)
                    }

                    OutlinedButton(
                        onClick = onPickGallery,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(vertical = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Image,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Galería", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }

    // Secondary Card: Gemini Auto-Categorization
    if (showAiSection) {
        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.32f)
            ),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Autocompletar con Gemini IA",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                            Text(
                                text = if (isAiCategorizationEnabled)
                                    "Detecta categoría, color y etiquetas al subir la foto"
                                else
                                    "Modo manual activo",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = isAiCategorizationEnabled,
                        onCheckedChange = onToggleAiCategorization
                    )
                }

                AnimatedVisibility(visible = aiAutoFilledSummary != null) {
                    Surface(
                        onClick = onJumpToDetails,
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Detectado automáticamente",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = aiAutoFilledSummary.orEmpty(),
                                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "Revisar →",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (isAiCategorizationEnabled && hasPhoto) {
                    Spacer(modifier = Modifier.height(10.dp))
                    FilledTonalButton(
                        onClick = onTriggerAiCategorization,
                        enabled = !isAiCategorizing,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (isAiCategorizing) {
                            CircularProgressIndicator(
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(aiCategorizationMessage ?: "Analizando con Gemini...")
                        } else {
                            Icon(
                                imageVector = Icons.Default.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = if (aiAutoFilledSummary != null) "Volver a analizar con Gemini" else "Analizar foto con Gemini",
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CategoryAndColorStepCard(
    selectedCategory: ClothingCategory,
    onSelectCategory: (ClothingCategory) -> Unit,
    selectedColor: String,
    customColorInput: String,
    onSelectPresetColor: (String) -> Unit,
    onCustomColorChange: (String) -> Unit
) {
    val categoryGroups = remember {
        listOf(
            "Superiores" to ClothingCategory.entries.filter { it.isTop },
            "Inferiores" to ClothingCategory.entries.filter { it.isBottom },
            "Cuerpo entero" to ClothingCategory.entries.filter { it.isOnePiece },
            "Abrigos, calzado y complementos" to ClothingCategory.entries.filter {
                it.isOuterwear || it.isFootwear || it.isAccessory
            }
        )
    }

    // Secondary Card 1: Grouped Categories
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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

                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = selectedCategory.getDisplayName(),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            categoryGroups.forEachIndexed { groupIdx, (groupTitle, items) ->
                if (groupIdx > 0) Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = groupTitle.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSelectCategory(cat) },
                            shape = RoundedCornerShape(12.dp),
                            label = {
                                Text(
                                    text = cat.getDisplayName(),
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
            }
        }
    }

    // Secondary Card 2: Visual Color Swatches
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.42f)
        ),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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

                val activeColorLabel = selectedColor.ifEmpty { customColorInput }
                if (activeColorLabel.isNotBlank()) {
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
                                    .background(presetColorToComposeColor(activeColorLabel))
                                    .border(0.75.dp, MaterialTheme.colorScheme.outline, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = activeColorLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                PRESET_COLORS.forEach { colorName ->
                    val swatchColor = presetColorToComposeColor(colorName)
                    val isSelected = selectedColor.equals(colorName, ignoreCase = true)
                    val checkTint = if (swatchColor.luminance() > 0.55f) Color(0xFF1A1A1A) else Color.White

                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .width(56.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPresetColor(colorName) }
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

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = customColorInput,
                onValueChange = onCustomColorChange,
                label = { Text("Otro tono o estampado") },
                placeholder = { Text("Ej. Azul marino, burdeos, cuadros...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StyleAndNotesStepCard(
    imageModel: Any?,
    hasPhoto: Boolean,
    selectedCategory: ClothingCategory,
    effectiveColor: String,
    selectedStyleTags: List<String>,
    customTagInput: String,
    onCustomTagInputChange: (String) -> Unit,
    onToggleTag: (String) -> Unit,
    onAddCustomTag: () -> Unit,
    description: String,
    onDescriptionChange: (String) -> Unit
) {
    // Combine preset tags with any custom/AI tags so everything is visible & toggleable
    val allTags = remember(selectedStyleTags.toList()) {
        (PRESET_STYLE_TAGS + selectedStyleTags).distinctBy { it.lowercase() }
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
        Column(modifier = Modifier.padding(14.dp)) {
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
                        text = "Estilos y ocasiones",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                    )
                }

                if (selectedStyleTags.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = "${selectedStyleTags.size} elegidos",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                allTags.forEach { tag ->
                    val isSelected = selectedStyleTags.any { it.equals(tag, ignoreCase = true) }
                    FilterChip(
                        selected = isSelected,
                        onClick = { onToggleTag(tag) },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        label = { Text("#$tag") },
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

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = customTagInput,
                    onValueChange = onCustomTagInputChange,
                    label = { Text("Etiqueta personalizada") },
                    placeholder = { Text("Ej. Y2K, oficina, verano...") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f)
                )
                Spacer(modifier = Modifier.width(8.dp))
                FilledTonalIconButton(
                    onClick = onAddCustomTag,
                    enabled = customTagInput.isNotBlank(),
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(imageVector = Icons.Default.Add, contentDescription = "Añadir etiqueta")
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
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Description,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Notas y detalles",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = description,
                onValueChange = onDescriptionChange,
                placeholder = { Text("Ej. Camiseta de algodón grueso, fit oversized, cuello redondo") },
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 4
            )
        }
    }

    // Secondary Card 3: Live Summary Preview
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
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(58.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                if (hasPhoto && imageModel != null) {
                    AsyncImage(
                        model = imageModel,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(
                        imageVector = Icons.Outlined.Checkroom,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Resumen de tu prenda",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = buildString {
                        append(selectedCategory.getDisplayName())
                        if (effectiveColor.isNotBlank()) append(" · $effectiveColor")
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (selectedStyleTags.isNotEmpty()) {
                    Text(
                        text = selectedStyleTags.take(4).joinToString(" ") { "#$it" },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                } else {
                    Text(
                        text = if (hasPhoto) "Lista para guardar en tu armario" else "Recuerda añadir una foto en el Paso 1",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
fun DigitalClosetCardPreview() {
    MyOutfitTheme {
        ClothingItemCard(
            item = ClothingItem(
                id = 1,
                imagePath = "",
                category = ClothingCategory.TOPS,
                color = "Negro",
                styleTags = listOf("Gótico", "Streetwear"),
                description = "Chaqueta de cuero negra con cierres metálicos"
            ),
            onEditClick = {},
            onDeleteClick = {}
        )
    }
}

@Preview(name = "Add Clothing Modal Dark", showBackground = true, heightDp = 760)
@Composable
private fun AddClothingModalPreview() {
    MyOutfitTheme(darkTheme = true, dynamicColor = false) {
        ClothingStudioModal(
            title = "Nueva prenda",
            saveLabel = "Guardar prenda",
            imageModel = null,
            hasPhoto = false,
            selectedCategory = ClothingCategory.OUTERWEAR,
            onSelectCategory = {},
            selectedColor = "Negro",
            customColorInput = "",
            onSelectPresetColor = {},
            onCustomColorChange = {},
            selectedStyleTags = listOf("Streetwear", "Urbano"),
            customTagInput = "",
            onCustomTagInputChange = {},
            onToggleTag = {},
            onAddCustomTag = {},
            description = "Chaqueta bomber ligera",
            onDescriptionChange = {},
            onTakePhoto = {},
            onPickGallery = {},
            showAiSection = true,
            isAiCategorizing = false,
            aiCategorizationMessage = null,
            isAiCategorizationEnabled = true,
            aiAutoFilledSummary = null,
            onToggleAiCategorization = {},
            onTriggerAiCategorization = {},
            onDismiss = {},
            onSaveClick = {},
            wrapInDialog = false
        )
    }
}
