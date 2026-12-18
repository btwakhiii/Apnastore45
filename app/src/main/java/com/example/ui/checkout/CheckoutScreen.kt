package com.example.ui.checkout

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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Receipt
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.model.Banner
import com.example.model.BillingSummary
import com.example.model.CartEntry
import com.example.model.PaymentMethod
import com.example.model.Product
import com.example.model.StoreConfig
import com.example.model.UserProfile
import com.example.model.formatRupees
import com.example.ui.components.AddToStepperControl
import com.example.ui.theme.ApnaBackground
import com.example.ui.theme.ApnaBorder
import com.example.ui.theme.ApnaCardStage
import com.example.ui.theme.ApnaGreen
import com.example.ui.theme.ApnaGreenSoft
import com.example.ui.theme.ApnaInk
import com.example.ui.theme.ApnaInkLight
import com.example.ui.theme.ApnaInkMuted
import com.example.ui.theme.ApnaYellowTint
import com.example.viewer3d.Product3DThumbnail

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CheckoutScreen(
    entries: List<CartEntry>,
    summary: BillingSummary,
    storeConfig: StoreConfig,
    banners: List<Banner>,
    userProfile: UserProfile?,
    couponCode: String,
    tipAmount: Double,
    paymentMethod: PaymentMethod,
    isSubmitting: Boolean,
    onBack: () -> Unit,
    onAddClick: (Product) -> Unit,
    onDecrementClick: (String) -> Unit,
    onProductClick: (Product) -> Unit,
    onCouponChange: (String) -> Unit,
    onTipSelect: (Double) -> Unit,
    onPaymentMethodSelect: (PaymentMethod) -> Unit,
    onPlaceOrder: () -> Unit
) {
    val activeCoupons = banners.filter { it.active && it.promoCode.isNotBlank() && it.discountPercent > 0L }

    Scaffold(
        containerColor = ApnaBackground,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Checkout", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "${summary.itemCount} items • Delivery in ${storeConfig.deliveryEtaMinutes} mins",
                            style = MaterialTheme.typography.bodySmall,
                            color = ApnaInkMuted
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("checkout_back_button")) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.White)
            )
        },
        bottomBar = {
            if (entries.isNotEmpty()) {
                Surface(
                    color = Color.White,
                    shadowElevation = 10.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(Icons.Rounded.Payments, null, tint = ApnaGreen, modifier = Modifier.size(18.dp))
                                Text(
                                    text = paymentMethod.label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ApnaInk
                                )
                            }
                            Text(
                                text = "Total ${formatRupees(summary.grandTotal)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = ApnaInk
                            )
                        }
                        Button(
                            onClick = onPlaceOrder,
                            enabled = !isSubmitting,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ApnaGreen),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("place_order_button")
                        ) {
                            if (isSubmitting) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.5.dp, modifier = Modifier.size(22.dp))
                            } else {
                                Text(
                                    text = "Place Order  •  ${formatRupees(summary.grandTotal)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (entries.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.ShoppingBag, null, tint = ApnaInkLight, modifier = Modifier.size(56.dp))
                    Text("Your cart is empty", style = MaterialTheme.typography.headlineSmall)
                    Text("Add groceries or essentials to place a 10-minute order.", style = MaterialTheme.typography.bodyMedium, color = ApnaInkMuted)
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = ApnaGreen),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Browse Apna Store")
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
                // Savings strip
                if (summary.totalSavings > 0.0) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ApnaGreenSoft,
                            border = BorderStroke(1.dp, ApnaGreen.copy(alpha = 0.25f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = ApnaGreen, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "You're saving ${formatRupees(summary.totalSavings)} on this order!",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ApnaGreen
                                )
                            }
                        }
                    }
                }

                // Free delivery progress bar
                item {
                    val threshold = storeConfig.freeDeliveryThreshold.coerceAtLeast(1.0)
                    val progress = (summary.subtotal / threshold).toFloat().coerceIn(0f, 1f)
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ApnaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Bolt, null, tint = ApnaGreen, modifier = Modifier.size(20.dp))
                                Text(
                                    text = if (summary.freeDeliveryRemaining <= 0.0) {
                                        "FREE delivery unlocked!"
                                    } else {
                                        "Add ${formatRupees(summary.freeDeliveryRemaining)} more for FREE delivery"
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = ApnaInk
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progress },
                                color = ApnaGreen,
                                trackColor = ApnaCardStage,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(99.dp))
                            )
                        }
                    }
                }

                // Cart Items Card
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ApnaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("Shipment of ${summary.itemCount} items", style = MaterialTheme.typography.titleMedium)
                            entries.forEachIndexed { idx, entry ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ApnaCardStage,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clickable { onProductClick(entry.product) }
                                    ) {
                                        Product3DThumbnail(
                                            fallbackType = entry.product.model3dFallbackType,
                                            primaryHex = entry.product.model3dColorHex,
                                            secondaryHex = entry.product.model3dSecondaryColorHex,
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(4.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.product.name, style = MaterialTheme.typography.labelLarge, color = ApnaInk)
                                        Text(entry.product.unit, style = MaterialTheme.typography.bodySmall, color = ApnaInkMuted)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                formatRupees(entry.product.price * entry.quantity),
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            if (entry.product.mrp > entry.product.price) {
                                                Text(
                                                    formatRupees(entry.product.mrp * entry.quantity),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = ApnaInkLight,
                                                    textDecoration = TextDecoration.LineThrough
                                                )
                                            }
                                        }
                                    }
                                    AddToStepperControl(
                                        productId = "checkout_${entry.product.id}",
                                        quantity = entry.quantity,
                                        enabled = entry.product.inStock,
                                        onAdd = { onAddClick(entry.product) },
                                        onDecrement = { onDecrementClick(entry.product.id) }
                                    )
                                }
                                if (idx < entries.lastIndex) HorizontalDivider(color = ApnaBorder.copy(alpha = 0.6f))
                            }
                        }
                    }
                }

                // Coupons
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ApnaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.LocalOffer, null, tint = ApnaGreen, modifier = Modifier.size(18.dp))
                                Text("Offers & Promo Code", style = MaterialTheme.typography.titleMedium)
                            }
                            OutlinedTextField(
                                value = couponCode,
                                onValueChange = onCouponChange,
                                label = { Text("Enter promo code") },
                                singleLine = true,
                                trailingIcon = {
                                    if (summary.appliedCoupon.isNotBlank()) {
                                        Text(
                                            "APPLIED",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ApnaGreen,
                                            modifier = Modifier.padding(end = 10.dp)
                                        )
                                    }
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("coupon_code_input")
                            )
                            if (activeCoupons.isNotEmpty()) {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    items(activeCoupons, key = { it.id }) { ban ->
                                        FilterChip(
                                            selected = summary.appliedCoupon == ban.promoCode.uppercase(),
                                            onClick = { onCouponChange(ban.promoCode) },
                                            label = { Text("${ban.promoCode} (${ban.discountPercent}%)") }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Delivery Partner Tip
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ApnaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Tip your delivery partner", style = MaterialTheme.typography.titleMedium)
                            Text("100% goes to your rider for quick 10-minute doorstep delivery.", style = MaterialTheme.typography.bodySmall, color = ApnaInkMuted)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(0.0 to "None", 20.0 to "₹20", 30.0 to "₹30", 50.0 to "₹50").forEach { (amt, lbl) ->
                                    FilterChip(
                                        selected = tipAmount == amt,
                                        onClick = { onTipSelect(amt) },
                                        label = { Text(lbl) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Bill Details
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ApnaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Rounded.Receipt, null, tint = ApnaInk, modifier = Modifier.size(18.dp))
                                Text("Bill details", style = MaterialTheme.typography.titleMedium)
                            }
                            BillRow("Items total", formatRupees(summary.subtotal))
                            if (summary.couponDiscount > 0.0) {
                                BillRow("Promo (${summary.appliedCoupon})", "-${formatRupees(summary.couponDiscount)}", valueColor = ApnaGreen)
                            }
                            BillRow(
                                "Delivery charge",
                                if (summary.deliveryFee == 0.0) "FREE" else formatRupees(summary.deliveryFee),
                                valueColor = if (summary.deliveryFee == 0.0) ApnaGreen else ApnaInk
                            )
                            BillRow("Handling charge", formatRupees(summary.handlingFee))
                            if (summary.tipAmount > 0.0) {
                                BillRow("Delivery tip", formatRupees(summary.tipAmount))
                            }
                            HorizontalDivider(color = ApnaBorder)
                            BillRow("Grand total", formatRupees(summary.grandTotal), bold = true)
                        }
                    }
                }

                // Delivery Address Card
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = ApnaYellowTint,
                        border = BorderStroke(1.dp, ApnaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Rounded.LocationOn, null, tint = ApnaGreen)
                            Column {
                                Text(
                                    text = "Delivering to ${userProfile?.addressLabel?.ifBlank { "Home" } ?: "Home"}",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = userProfile?.addressLine?.ifBlank { "42, Indiranagar 100ft Road, Bengaluru" }
                                        ?: "42, Indiranagar 100ft Road, Bengaluru",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ApnaInkMuted
                                )
                            }
                        }
                    }
                }

                // Pay-on-delivery Method Selector
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ApnaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Payment on Delivery", style = MaterialTheme.typography.titleMedium)
                            PaymentMethod.entries.forEach { method ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable { onPaymentMethodSelect(method) }
                                        .padding(vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = paymentMethod == method,
                                        onClick = { onPaymentMethodSelect(method) }
                                    )
                                    Column {
                                        Text(method.label, style = MaterialTheme.typography.labelLarge)
                                        Text(method.subtitle, style = MaterialTheme.typography.bodySmall, color = ApnaInkMuted)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BillRow(
    label: String,
    value: String,
    bold: Boolean = false,
    valueColor: Color = ApnaInk
) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            color = if (bold) ApnaInk else ApnaInkMuted
        )
        Text(
            text = value,
            style = if (bold) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.SemiBold,
            color = valueColor
        )
    }
}
