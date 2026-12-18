package com.example.ui.admin

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.Category
import com.example.model.Product
import com.example.model.ProductMargin
import com.example.model.VegType
import com.example.ui.theme.ApnaBorder
import com.example.ui.theme.ApnaCardStage
import com.example.ui.theme.ApnaDanger
import com.example.ui.theme.ApnaGreen
import com.example.ui.theme.ApnaGreenSoft
import com.example.ui.theme.ApnaInk
import com.example.ui.theme.ApnaInkMuted
import com.example.viewer3d.FallbackGeometry
import com.example.viewer3d.Interactive3DViewer
import com.example.viewer3d.Model3DLoader
import com.example.viewer3d.ModelLoadState
import com.example.viewer3d.parseHexColor
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

private val SwatchHexes = listOf(
    "#0C831F", "#F5A623", "#E53935", "#2B62D9",
    "#8E24AA", "#0F5C54", "#6D4C41", "#1C1C1C",
    "#F8CB46", "#8BC34A", "#ECE8DF", "#26A69A"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminProductEditorSheet(
    existingProduct: Product?,
    existingMargin: ProductMargin?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (String?, Product, Double, String, String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(existingProduct?.name ?: "") }
    var categoryId by remember {
        mutableStateOf(existingProduct?.categoryId?.ifBlank { categories.firstOrNull()?.id ?: "" } ?: categories.firstOrNull()?.id ?: "")
    }
    var unit by remember { mutableStateOf(existingProduct?.unit ?: "500 g") }
    var description by remember { mutableStateOf(existingProduct?.description ?: "") }
    var priceText by remember { mutableStateOf(existingProduct?.price?.let { if (it > 0) it.toString() else "" } ?: "") }
    var mrpText by remember { mutableStateOf(existingProduct?.mrp?.let { if (it > 0) it.toString() else "" } ?: "") }
    var costText by remember { mutableStateOf(existingMargin?.costPrice?.let { if (it > 0) it.toString() else "" } ?: "") }
    var supplierName by remember { mutableStateOf(existingMargin?.supplierName ?: "") }
    var sku by remember { mutableStateOf(existingMargin?.sku ?: "") }
    var stockText by remember { mutableStateOf(existingProduct?.stockCount?.toString() ?: "25") }
    var inStock by remember { mutableStateOf(existingProduct?.inStock ?: true) }
    var featured by remember { mutableStateOf(existingProduct?.featured ?: false) }
    var vegType by remember { mutableStateOf(existingProduct?.resolvedVegType ?: VegType.VEG) }
    var model3dUrl by remember { mutableStateOf(existingProduct?.model3dUrl ?: "") }
    var model3dFileName by remember { mutableStateOf(existingProduct?.model3dFileName ?: "") }
    var fallbackType by remember { mutableStateOf(existingProduct?.model3dFallbackType?.ifBlank { "box" } ?: "box") }
    var primaryHex by remember { mutableStateOf(existingProduct?.model3dColorHex?.ifBlank { "#0C831F" } ?: "#0C831F") }
    var secondaryHex by remember { mutableStateOf(existingProduct?.model3dSecondaryColorHex?.ifBlank { "#F8CB46" } ?: "#F8CB46") }

    var modelImportMessage by remember { mutableStateOf<String?>(null) }
    var modelImportError by remember { mutableStateOf(false) }
    var formError by remember { mutableStateOf<String?>(null) }

    var previewState by remember { mutableStateOf<ModelLoadState>(ModelLoadState.Loading) }
    LaunchedEffect(model3dUrl, model3dFileName, fallbackType, primaryHex, secondaryHex) {
        previewState = Model3DLoader.loadLazyModel(
            context = context,
            modelUrl = model3dUrl,
            localFileName = model3dFileName,
            fallbackType = fallbackType,
            primaryHex = primaryHex,
            secondaryHex = secondaryHex
        )
    }

    val glbPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val displayName = queryDisplayName(context, uri) ?: "product_model.glb"
            scope.launch {
                val res = Model3DLoader.importLocalModel(context, uri, displayName)
                res.fold(
                    onSuccess = { (savedName, triCount) ->
                        model3dFileName = savedName
                        modelImportError = false
                        modelImportMessage = "Imported $savedName ($triCount tris) — previews locally on this device."
                    },
                    onFailure = { err ->
                        modelImportError = true
                        modelImportMessage = err.localizedMessage ?: "Invalid .glb/.gltf file"
                    }
                )
            }
        }
    }

    val priceVal = priceText.toDoubleOrNull() ?: 0.0
    val costVal = costText.toDoubleOrNull() ?: 0.0
    val profit = priceVal - costVal
    val marginPct = if (priceVal > 0.0) (profit / priceVal) * 100.0 else 0.0

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White,
        dragHandle = null
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 18.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (existingProduct == null) "Add New Product" else "Edit Product & 3D",
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            // Live 3D Preview Box
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(ApnaCardStage),
                contentAlignment = Alignment.Center
            ) {
                val mesh = when (val s = previewState) {
                    is ModelLoadState.ReadyGlb -> s.mesh
                    is ModelLoadState.Fallback -> s.mesh
                    else -> Model3DLoader.getFallbackMesh(fallbackType, primaryHex, secondaryHex)
                }
                Interactive3DViewer(mesh = mesh, autoRotate = true, modifier = Modifier.fillMaxSize())
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (previewState is ModelLoadState.ReadyGlb) ApnaGreen else ApnaInk,
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp)
                ) {
                    Text(
                        text = if (previewState is ModelLoadState.ReadyGlb) "REAL GLB MESH" else "3D FALLBACK",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                    )
                }
            }

            // 3D Model Uploader Controls
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = ApnaGreenSoft,
                border = BorderStroke(1.dp, ApnaGreen.copy(alpha = 0.25f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.ViewInAr, null, tint = ApnaGreen, modifier = Modifier.size(18.dp))
                        Text("3D Model (.glb / .gltf)", style = MaterialTheme.typography.titleSmall, color = ApnaInk)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { glbPicker.launch(arrayOf("*/*")) },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).testTag("pick_glb_file_button")
                        ) {
                            Icon(Icons.Rounded.UploadFile, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (model3dFileName.isNotBlank()) "Replace GLB" else "Pick .glb/.gltf")
                        }
                        if (model3dFileName.isNotBlank()) {
                            OutlinedButton(
                                onClick = { model3dFileName = ""; modelImportMessage = "Removed local 3D file" },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Clear", color = ApnaDanger)
                            }
                        }
                    }
                    if (modelImportMessage != null) {
                        Text(
                            text = modelImportMessage ?: "",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (modelImportError) ApnaDanger else ApnaGreen
                        )
                    }
                    OutlinedTextField(
                        value = model3dUrl,
                        onValueChange = { model3dUrl = it },
                        label = { Text("HTTPS .glb / .gltf URL (syncs to all shoppers)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = "Tip: Local picked files preview on this device; HTTPS URLs stream lazily for every customer.",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApnaInkMuted
                    )
                }
            }

            // Fallback Shape Selector
            Text("Fallback 3D Geometry", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FallbackGeometry.presetLabels.forEach { (key, label) ->
                    FilterChip(
                        selected = fallbackType == key,
                        onClick = { fallbackType = key },
                        label = { Text(label) }
                    )
                }
            }

            // Colors
            Text("Primary & Accent Colors", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SwatchHexes.forEach { hex ->
                    val selected = primaryHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(hex))
                            .border(if (selected) 3.dp else 1.dp, if (selected) ApnaInk else ApnaBorder, CircleShape)
                            .clickable { primaryHex = hex }
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SwatchHexes.forEach { hex ->
                    val selected = secondaryHex.equals(hex, ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(parseHexColor(hex))
                            .border(if (selected) 3.dp else 1.dp, if (selected) ApnaInk else ApnaBorder, CircleShape)
                            .clickable { secondaryHex = hex }
                    )
                }
            }

            HorizontalDivider(color = ApnaBorder)

            // Product Fields
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Product Name *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("admin_product_name_input")
            )

            Text("Category", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                categories.forEach { cat ->
                    FilterChip(
                        selected = categoryId == cat.id,
                        onClick = { categoryId = cat.id },
                        label = { Text(cat.shortName.ifBlank { cat.name }) }
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = unit,
                    onValueChange = { unit = it },
                    label = { Text("Unit / Weight") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = stockText,
                    onValueChange = { stockText = it.filter(Char::isDigit).take(5) },
                    label = { Text("Stock Qty") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            // Pricing & Owner-Only Margin Section
            Text("Pricing & Owner Margin (Isolated Collection)", style = MaterialTheme.typography.titleSmall, color = ApnaGreen)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Sell Price ₹") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = mrpText,
                    onValueChange = { mrpText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("MRP ₹") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = costText,
                    onValueChange = { costText = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    label = { Text("Cost ₹") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    modifier = Modifier.weight(1f)
                )
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (profit >= 0.0) ApnaGreenSoft else MaterialTheme.colorScheme.errorContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Unit Profit: ₹${profit.roundToInt()}",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (profit >= 0.0) ApnaGreen else ApnaDanger
                    )
                    Text(
                        text = "Margin: ${"%.1f".format(marginPct)}%",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (profit >= 0.0) ApnaGreen else ApnaDanger
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = supplierName,
                    onValueChange = { supplierName = it },
                    label = { Text("Supplier") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = sku,
                    onValueChange = { sku = it },
                    label = { Text("SKU") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                VegType.entries.forEach { vt ->
                    FilterChip(
                        selected = vegType == vt,
                        onClick = { vegType = vt },
                        label = { Text(vt.label) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("In Stock", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = inStock, onCheckedChange = { inStock = it })
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Featured Product", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = featured, onCheckedChange = { featured = it })
            }

            if (formError != null) {
                Text(formError ?: "", color = ApnaDanger, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    val trimmedUrl = model3dUrl.trim()
                    if (name.trim().isEmpty()) {
                        formError = "Enter a product name."
                        return@Button
                    }
                    if (categoryId.isBlank()) {
                        formError = "Select a category."
                        return@Button
                    }
                    if (priceVal <= 0.0) {
                        formError = "Enter a valid selling price."
                        return@Button
                    }
                    if (trimmedUrl.isNotEmpty() && !Model3DLoader.isAllowedRemoteModelUrl(trimmedUrl)) {
                        formError = "3D model URL must use https://."
                        return@Button
                    }
                    val mrpVal = (mrpText.toDoubleOrNull() ?: priceVal).coerceAtLeast(priceVal)
                    val updated = Product(
                        id = existingProduct?.id ?: "",
                        name = name.trim(),
                        categoryId = categoryId,
                        unit = unit.trim().ifBlank { "1 unit" },
                        description = description.trim(),
                        price = priceVal,
                        mrp = mrpVal,
                        stockCount = (stockText.toLongOrNull() ?: 25L),
                        inStock = inStock,
                        featured = featured,
                        vegType = vegType.name,
                        model3dUrl = trimmedUrl,
                        model3dFileName = model3dFileName,
                        model3dFallbackType = fallbackType,
                        model3dColorHex = primaryHex,
                        model3dSecondaryColorHex = secondaryHex,
                        sortOrder = existingProduct?.sortOrder ?: 50L
                    )
                    onSave(existingProduct?.id, updated, costVal, supplierName, sku)
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ApnaGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("admin_save_product_button")
            ) {
                Text(if (existingProduct == null) "Create Product" else "Save Changes")
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

private fun queryDisplayName(context: android.content.Context, uri: Uri): String? {
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
            if (c.moveToFirst()) c.getString(0) else null
        }
    } catch (_: Exception) {
        null
    }
}
