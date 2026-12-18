package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.BillingSummary
import com.example.model.CartEntry
import com.example.model.formatRupees
import com.example.ui.theme.ApnaCardStage
import com.example.ui.theme.ApnaGreen
import com.example.ui.theme.ApnaYellowSoft
import com.example.viewer3d.Product3DThumbnail

@Composable
fun FloatingCartBar(
    entries: List<CartEntry>,
    summary: BillingSummary,
    onViewCartClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = summary.itemCount > 0,
        enter = slideInVertically { it },
        exit = slideOutVertically { it },
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 14.dp, vertical = 10.dp)
    ) {
        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ApnaGreen,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onViewCartClick)
                    .testTag("floating_cart_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Stacked mini 3D thumbnails
                        val preview = entries.take(3)
                        Box(modifier = Modifier.width((26 + (preview.size - 1) * 14).dp)) {
                            preview.forEachIndexed { idx, entry ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ApnaCardStage,
                                    border = BorderStroke(1.5.dp, ApnaGreen),
                                    modifier = Modifier
                                        .offset(x = (idx * 14).dp)
                                        .size(34.dp)
                                ) {
                                    Product3DThumbnail(
                                        fallbackType = entry.product.model3dFallbackType,
                                        primaryHex = entry.product.model3dColorHex,
                                        secondaryHex = entry.product.model3dSecondaryColorHex,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .background(Color.White)
                                            .padding(2.dp)
                                    )
                                }
                            }
                        }

                        Column {
                            Text(
                                text = "${summary.itemCount} ${if (summary.itemCount == 1) "ITEM" else "ITEMS"}  •  ${formatRupees(summary.subtotal)}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color.White
                            )
                            if (summary.totalSavings > 0.0) {
                                Text(
                                    text = "Saving ${formatRupees(summary.totalSavings)} on this order",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ApnaYellowSoft
                                )
                            } else {
                                Text(
                                    text = "Tap to review & checkout",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "View Cart",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Spacer(Modifier.width(2.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowRight,
                            contentDescription = "Open cart",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }
    }
}
