package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Autorenew
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GridOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.model.Product
import com.example.model.formatRupees
import com.example.ui.theme.ApnaBorder
import com.example.ui.theme.ApnaCardStage
import com.example.ui.theme.ApnaDiscountBlue
import com.example.ui.theme.ApnaGreen
import com.example.ui.theme.ApnaGreenSoft
import com.example.ui.theme.ApnaInk
import com.example.ui.theme.ApnaInkLight
import com.example.ui.theme.ApnaInkMuted
import com.example.viewer3d.Interactive3DViewer
import com.example.viewer3d.Model3DLoader
import com.example.viewer3d.ModelLoadState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Product3DPreviewSheet(
    product: Product,
    categoryName: String,
    quantity: Int,
    etaMinutes: Long,
    onDismiss: () -> Unit,
    onAddClick: () -> Unit,
    onDecrementClick: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var loadState by remember(product.id, product.model3dUrl, product.model3dFileName, product.model3dFallbackType) {
        mutableStateOf<ModelLoadState>(ModelLoadState.Loading)
    }
    var autoRotate by remember { mutableStateOf(true) }
    var wireframe by remember { mutableStateOf(false) }
    var zoomMultiplier by remember { mutableFloatStateOf(1f) }
    var resetCounter by remember { mutableIntStateOf(0) }

    LaunchedEffect(product.id, product.model3dUrl, product.model3dFileName, product.model3dFallbackType, product.model3dColorHex, product.model3dSecondaryColorHex) {
        loadState = ModelLoadState.Loading
        loadState = Model3DLoader.loadLazyModel(
            context = context,
            modelUrl = product.model3dUrl,
            localFileName = product.model3dFileName,
            fallbackType = product.model3dFallbackType,
            primaryHex = product.model3dColorHex,
            secondaryHex = product.model3dSecondaryColorHex
        )
    }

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
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            // Header row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ApnaGreenSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Rounded.ViewInAr, null, tint = ApnaGreen, modifier = Modifier.size(14.dp))
                            Text(
                                text = "Interactive 3D",
                                style = MaterialTheme.typography.labelMedium,
                                color = ApnaGreen
                            )
                        }
                    }
                    if (categoryName.isNotBlank()) {
                        Text(
                            text = categoryName,
                            style = MaterialTheme.typography.bodySmall,
                            color = ApnaInkMuted
                        )
                    }
                }
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("close_3d_preview_button")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close 3D preview", tint = ApnaInk)
                }
            }

            // 3D Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(ApnaCardStage),
                contentAlignment = Alignment.Center
            ) {
                when (val state = loadState) {
                    ModelLoadState.Idle, ModelLoadState.Loading -> {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CircularProgressIndicator(color = ApnaGreen, strokeWidth = 2.5.dp, modifier = Modifier.size(30.dp))
                            Text("Loading 3D preview...", style = MaterialTheme.typography.bodySmall, color = ApnaInkMuted)
                        }
                    }
                    is ModelLoadState.ReadyGlb -> {
                        Interactive3DViewer(
                            mesh = state.mesh,
                            autoRotate = autoRotate,
                            wireframe = wireframe,
                            externalZoomMultiplier = zoomMultiplier,
                            resetKey = resetCounter,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("interactive_3d_canvas")
                        )
                        StatusPill(
                            text = "GLB Loaded • ${state.mesh.triangles.size} tris",
                            color = ApnaGreen,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        )
                    }
                    is ModelLoadState.Fallback -> {
                        Interactive3DViewer(
                            mesh = state.mesh,
                            autoRotate = autoRotate,
                            wireframe = wireframe,
                            externalZoomMultiplier = zoomMultiplier,
                            resetKey = resetCounter,
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("interactive_3d_canvas")
                        )
                        StatusPill(
                            text = state.note ?: "3D Preview Geometry",
                            color = ApnaInk,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(10.dp)
                        )
                    }
                }

                // Bottom-center drag hint
                Surface(
                    shape = RoundedCornerShape(99.dp),
                    color = Color.White.copy(alpha = 0.88f),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 10.dp)
                ) {
                    Text(
                        text = "Drag to orbit 360° • Pinch to zoom",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApnaInkMuted,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(Modifier.height(8.dp))

            // 3D Control Chips
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = autoRotate,
                    onClick = { autoRotate = !autoRotate },
                    label = { Text("Spin", style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = { Icon(Icons.Rounded.Autorenew, null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("toggle_3d_spin")
                )
                FilterChip(
                    selected = wireframe,
                    onClick = { wireframe = !wireframe },
                    label = { Text("Mesh", style = MaterialTheme.typography.labelMedium) },
                    leadingIcon = { Icon(Icons.Rounded.GridOn, null, modifier = Modifier.size(16.dp)) },
                    modifier = Modifier.testTag("toggle_3d_wireframe")
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = { zoomMultiplier = (zoomMultiplier - 0.2f).coerceAtLeast(0.7f) }) {
                    Icon(Icons.Rounded.Remove, contentDescription = "Zoom out 3D model")
                }
                IconButton(onClick = { zoomMultiplier = (zoomMultiplier + 0.2f).coerceAtMost(1.8f) }) {
                    Icon(Icons.Rounded.Add, contentDescription = "Zoom in 3D model")
                }
                IconButton(onClick = {
                    zoomMultiplier = 1f
                    resetCounter++
                }) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset 3D view")
                }
            }

            Spacer(Modifier.height(10.dp))

            // Product Metadata
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(shape = RoundedCornerShape(4.dp), color = ApnaCardStage) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(Icons.Rounded.Schedule, null, tint = ApnaInkMuted, modifier = Modifier.size(12.dp))
                        Text("$etaMinutes MINS", style = MaterialTheme.typography.labelSmall, color = ApnaInkMuted)
                    }
                }
                if (product.discountPercent > 0) {
                    Surface(shape = RoundedCornerShape(4.dp), color = ApnaDiscountBlue.copy(alpha = 0.12f)) {
                        Text(
                            text = "${product.discountPercent}% OFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApnaDiscountBlue,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = product.name,
                style = MaterialTheme.typography.headlineSmall,
                color = ApnaInk
            )
            Text(
                text = product.unit,
                style = MaterialTheme.typography.bodyMedium,
                color = ApnaInkMuted
            )
            if (product.description.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    text = product.description,
                    style = MaterialTheme.typography.bodySmall,
                    color = ApnaInk.copy(alpha = 0.82f)
                )
            }

            Spacer(Modifier.height(16.dp))

            // Price + CTA row
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = ApnaCardStage,
                border = BorderStroke(1.dp, ApnaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = formatRupees(product.price),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApnaInk
                            )
                            if (product.mrp > product.price) {
                                Text(
                                    text = formatRupees(product.mrp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ApnaInkLight,
                                    textDecoration = TextDecoration.LineThrough
                                )
                            }
                        }
                        Text(
                            text = "Inclusive of all taxes",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApnaInkMuted
                        )
                    }

                    if (quantity > 0) {
                        AddToStepperControl(
                            productId = "${product.id}_sheet",
                            quantity = quantity,
                            enabled = product.inStock,
                            onAdd = onAddClick,
                            onDecrement = onDecrementClick
                        )
                    } else {
                        Button(
                            onClick = onAddClick,
                            enabled = product.inStock,
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ApnaGreen),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("sheet_add_to_cart_button")
                        ) {
                            Text(if (product.inStock) "Add to cart" else "Out of stock")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusPill(
    text: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.9f),
        modifier = modifier
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}
