package com.example.ui.orders

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeliveryDining
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.UiState
import com.example.model.formatRupees
import com.example.ui.theme.ApnaBackground
import com.example.ui.theme.ApnaBorder
import com.example.ui.theme.ApnaCardStage
import com.example.ui.theme.ApnaDanger
import com.example.ui.theme.ApnaDangerSoft
import com.example.ui.theme.ApnaGreen
import com.example.ui.theme.ApnaGreenSoft
import com.example.ui.theme.ApnaInk
import com.example.ui.theme.ApnaInkLight
import com.example.ui.theme.ApnaInkMuted
import com.example.ui.theme.ApnaYellow
import com.example.ui.theme.ApnaYellowTint
import com.example.viewer3d.Product3DThumbnail

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderTrackingScreen(
    ordersState: UiState<List<Order>>,
    onBack: () -> Unit,
    onCancelOrder: (String) -> Unit,
    onReorder: (Order) -> Unit
) {
    Scaffold(
        containerColor = ApnaBackground,
        topBar = {
            TopAppBar(
                title = { Text("My Orders & Live Tracking", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("orders_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        }
    ) { innerPadding ->
        when (ordersState) {
            UiState.Loading -> {
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = ApnaGreen)
                }
            }
            is UiState.Error -> {
                Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(ordersState.message, color = MaterialTheme.colorScheme.error)
                }
            }
            is UiState.Success -> {
                val orders = ordersState.data
                if (orders.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(innerPadding).padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.ReceiptLong, null, tint = ApnaInkLight, modifier = Modifier.size(56.dp))
                            Text("No orders yet", style = MaterialTheme.typography.headlineSmall)
                            Text("Your live 10-minute delivery tracking will appear here once you place an order.", style = MaterialTheme.typography.bodyMedium, color = ApnaInkMuted)
                            Button(
                                onClick = onBack,
                                colors = ButtonDefaults.buttonColors(containerColor = ApnaGreen),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Start Shopping")
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                        contentPadding = PaddingValues(14.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(orders, key = { it.id }) { order ->
                            OrderTrackingCard(
                                order = order,
                                onCancel = { onCancelOrder(order.id) },
                                onReorder = { onReorder(order) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OrderTrackingCard(
    order: Order,
    onCancel: () -> Unit,
    onReorder: () -> Unit
) {
    val status = order.resolvedStatus
    val isActive = status != OrderStatus.DELIVERED && status != OrderStatus.CANCELLED

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(if (isActive) 1.5.dp else 1.dp, if (isActive) ApnaGreen else ApnaBorder),
        shadowElevation = if (isActive) 3.dp else 0.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // Top Status Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Order ${order.orderNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        color = ApnaInk
                    )
                    Text(
                        text = "${order.itemCount} items • ${order.resolvedPaymentMethod.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = ApnaInkMuted
                    )
                }
                StatusChip(status = status)
            }

            // Live ETA Banner for Active Orders
            if (isActive) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ApnaYellowTint,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(
                                imageVector = when (status) {
                                    OrderStatus.PACKED -> Icons.Rounded.Inventory2
                                    OrderStatus.OUT_FOR_DELIVERY -> Icons.Rounded.DeliveryDining
                                    else -> Icons.Rounded.Schedule
                                },
                                contentDescription = null,
                                tint = ApnaGreen
                            )
                            Column {
                                Text(
                                    text = status.label,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ApnaInk
                                )
                                Text(
                                    text = if (order.deliveryPartner.isNotBlank()) {
                                        "Delivery Partner: ${order.deliveryPartner}"
                                    } else {
                                        "Dark store preparing your order"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ApnaInkMuted
                                )
                            }
                        }
                        Surface(shape = RoundedCornerShape(8.dp), color = ApnaYellow) {
                            Text(
                                text = "${order.etaMinutes}m ETA",
                                style = MaterialTheme.typography.labelMedium,
                                color = ApnaInk,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                // 4-step Blinkit tracker
                LiveOrderStepper(currentStep = status.stepIndex)
            }

            HorizontalDivider(color = ApnaBorder.copy(alpha = 0.7f))

            // Items preview
            order.items.take(4).forEach { item ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ApnaCardStage,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Product3DThumbnail(
                            fallbackType = item.model3dFallbackType,
                            primaryHex = item.model3dColorHex,
                            secondaryHex = "#F8CB46",
                            modifier = Modifier.fillMaxSize().padding(3.dp)
                        )
                    }
                    Text(
                        text = "${item.quantity}x ${item.name} (${item.unit})",
                        style = MaterialTheme.typography.bodySmall,
                        color = ApnaInk,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = formatRupees(item.price * item.quantity),
                        style = MaterialTheme.typography.labelMedium,
                        color = ApnaInk
                    )
                }
            }
            if (order.items.size > 4) {
                Text(
                    text = "+ ${order.items.size - 4} more items",
                    style = MaterialTheme.typography.bodySmall,
                    color = ApnaInkMuted
                )
            }

            HorizontalDivider(color = ApnaBorder.copy(alpha = 0.7f))

            // Footer Total + Actions
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Grand Total", style = MaterialTheme.typography.labelSmall, color = ApnaInkMuted)
                    Text(
                        text = formatRupees(order.grandTotal),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = ApnaInk
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (status == OrderStatus.PLACED) {
                        OutlinedButton(
                            onClick = onCancel,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, ApnaDanger.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("cancel_order_${order.id}")
                        ) {
                            Icon(Icons.Rounded.Cancel, null, tint = ApnaDanger, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Cancel", color = ApnaDanger)
                        }
                    }
                    Button(
                        onClick = onReorder,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = ApnaGreen),
                        modifier = Modifier.testTag("reorder_${order.id}")
                    ) {
                        Icon(Icons.Rounded.Replay, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Reorder")
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveOrderStepper(currentStep: Int) {
    val steps = listOf("Placed", "Packed", "On Way", "Delivered")
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        steps.forEachIndexed { idx, label ->
            val reached = idx <= currentStep
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(if (reached) ApnaGreen else ApnaCardStage),
                    contentAlignment = Alignment.Center
                ) {
                    if (reached) {
                        Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
                    }
                }
                Spacer(Modifier.height(3.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (reached) ApnaGreen else ApnaInkLight
                )
            }
            if (idx < steps.lastIndex) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(3.dp)
                        .padding(horizontal = 4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (idx < currentStep) ApnaGreen else ApnaBorder)
                )
            }
        }
    }
}

@Composable
fun StatusChip(status: OrderStatus) {
    val (bg, fg) = when (status) {
        OrderStatus.DELIVERED -> ApnaGreenSoft to ApnaGreen
        OrderStatus.CANCELLED -> ApnaDangerSoft to ApnaDanger
        OrderStatus.OUT_FOR_DELIVERY -> ApnaYellowTint to ApnaInk
        OrderStatus.PACKED -> Color(0xFFEBF1FD) to Color(0xFF2B62D9)
        OrderStatus.PLACED -> ApnaCardStage to ApnaInk
    }
    Surface(shape = RoundedCornerShape(99.dp), color = bg) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}
