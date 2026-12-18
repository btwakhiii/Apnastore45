package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Product
import com.example.model.VegType
import com.example.model.formatRupees
import com.example.ui.theme.ApnaBorder
import com.example.ui.theme.ApnaCardStage
import com.example.ui.theme.ApnaDiscountBlue
import com.example.ui.theme.ApnaGreen
import com.example.ui.theme.ApnaGreenSoft
import com.example.ui.theme.ApnaInk
import com.example.ui.theme.ApnaInkLight
import com.example.ui.theme.ApnaInkMuted
import com.example.ui.theme.ApnaNonVegRed
import com.example.ui.theme.ApnaVegGreen
import com.example.viewer3d.Product3DThumbnail

@Composable
fun BlinkitProductCard(
    product: Product,
    quantity: Int,
    etaMinutes: Long,
    onCardClick: () -> Unit,
    onAddClick: () -> Unit,
    onDecrementClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val discount = product.discountPercent
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ApnaBorder),
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onCardClick)
            .testTag("product_card_${product.id}")
    ) {
        Column(modifier = Modifier.padding(6.dp)) {
            // Square 3D Preview Stage
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(ApnaCardStage)
            ) {
                Product3DThumbnail(
                    fallbackType = product.model3dFallbackType,
                    primaryHex = product.model3dColorHex,
                    secondaryHex = product.model3dSecondaryColorHex,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(6.dp)
                )

                // Top-left blue discount ribbon
                if (discount >= 5) {
                    Surface(
                        shape = RoundedCornerShape(topStart = 8.dp, bottomEnd = 8.dp),
                        color = ApnaDiscountBlue,
                        modifier = Modifier.align(Alignment.TopStart)
                    ) {
                        Text(
                            text = "$discount%\nOFF",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                        )
                    }
                }

                // Bottom-left Veg/Non-Veg indicator
                if (product.resolvedVegType != VegType.NONE) {
                    val dotColor = if (product.resolvedVegType == VegType.VEG) ApnaVegGreen else ApnaNonVegRed
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(5.dp)
                            .size(12.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(Color.White)
                            .border(1.dp, dotColor, RoundedCornerShape(2.dp)),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(dotColor)
                        )
                    }
                }

                // Bottom-right 3D badge
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = Color.White.copy(alpha = 0.92f),
                    border = BorderStroke(0.8.dp, ApnaGreen.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ViewInAr,
                            contentDescription = "Interactive 3D preview available",
                            tint = ApnaGreen,
                            modifier = Modifier.size(10.dp)
                        )
                        Text(
                            text = if (product.model3dUrl.isNotBlank() || product.model3dFileName.isNotBlank()) "GLB" else "3D",
                            style = MaterialTheme.typography.labelSmall,
                            color = ApnaGreen
                        )
                    }
                }

                if (!product.inStock) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.White.copy(alpha = 0.72f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ApnaInk
                        ) {
                            Text(
                                text = "OUT OF STOCK",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(5.dp))

            // ETA mini pill
            Surface(
                shape = RoundedCornerShape(4.dp),
                color = ApnaCardStage
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        tint = ApnaInkMuted,
                        modifier = Modifier.size(9.dp)
                    )
                    Text(
                        text = "$etaMinutes MINS",
                        style = MaterialTheme.typography.labelSmall,
                        color = ApnaInkMuted
                    )
                }
            }

            Spacer(Modifier.height(3.dp))

            // Product title (strict 2-line height for uniform Blinkit density)
            Text(
                text = product.name,
                style = MaterialTheme.typography.labelLarge,
                color = ApnaInk,
                maxLines = 2,
                minLines = 2,
                overflow = TextOverflow.Ellipsis
            )

            Text(
                text = product.unit,
                style = MaterialTheme.typography.bodySmall,
                color = ApnaInkMuted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(Modifier.height(5.dp))

            // Price + ADD / Stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatRupees(product.price),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = ApnaInk,
                        maxLines = 1
                    )
                    if (product.mrp > product.price) {
                        Text(
                            text = formatRupees(product.mrp),
                            style = MaterialTheme.typography.labelSmall,
                            color = ApnaInkLight,
                            textDecoration = TextDecoration.LineThrough,
                            maxLines = 1
                        )
                    }
                }

                AddToStepperControl(
                    productId = product.id,
                    quantity = quantity,
                    enabled = product.inStock,
                    onAdd = onAddClick,
                    onDecrement = onDecrementClick
                )
            }
        }
    }
}

@Composable
fun AddToStepperControl(
    productId: String,
    quantity: Int,
    enabled: Boolean,
    onAdd: () -> Unit,
    onDecrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedContent(
        targetState = quantity > 0,
        transitionSpec = {
            (fadeIn() + scaleIn(initialScale = 0.85f)) togetherWith
                (fadeOut() + scaleOut(targetScale = 0.85f))
        },
        label = "add_stepper",
        modifier = modifier
    ) { inCart ->
        if (!inCart) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = if (enabled) ApnaGreenSoft else ApnaCardStage,
                border = BorderStroke(1.dp, if (enabled) ApnaGreen else ApnaBorder),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clickable(enabled = enabled, onClick = onAdd)
                    .testTag("add_button_$productId")
            ) {
                Text(
                    text = "ADD",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (enabled) ApnaGreen else ApnaInkLight,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        } else {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = ApnaGreen
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(22.dp)
                            .clickable(onClick = onDecrement)
                            .testTag("stepper_minus_$productId"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = "Decrease quantity",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = quantity.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(22.dp)
                            .clickable(enabled = enabled, onClick = onAdd)
                            .testTag("stepper_plus_$productId"),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = "Increase quantity",
                            tint = Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }
        }
    }
}
