package com.example.ui.admin

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.Banner
import com.example.model.Category
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.model.Product
import com.example.model.ProductMargin
import com.example.model.StoreConfig
import com.example.model.UiState
import com.example.model.formatRupees
import com.example.ui.components.bannerDrawableFor
import com.example.ui.orders.StatusChip
import com.example.ui.theme.ApnaAdminDark
import com.example.ui.theme.ApnaBackground
import com.example.ui.theme.ApnaBorder
import com.example.ui.theme.ApnaCardStage
import com.example.ui.theme.ApnaDanger
import com.example.ui.theme.ApnaGreen
import com.example.ui.theme.ApnaGreenSoft
import com.example.ui.theme.ApnaInk
import com.example.ui.theme.ApnaInkMuted
import com.example.ui.theme.ApnaYellow
import com.example.viewer3d.Product3DThumbnail

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminScreen(
    isAdmin: Boolean,
    currentUserId: String,
    currentUserEmail: String,
    storeConfig: StoreConfig,
    categoriesState: UiState<List<Category>>,
    productsState: UiState<List<Product>>,
    bannersState: UiState<List<Banner>>,
    ordersState: UiState<List<Order>>,
    margins: Map<String, ProductMargin>,
    onBack: () -> Unit,
    onSeedCatalog: () -> Unit,
    onSaveProduct: (String?, Product, Double, String, String) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onSaveBanner: (String?, Banner) -> Unit,
    onToggleBanner: (Banner) -> Unit,
    onDeleteBanner: (String) -> Unit,
    onUpdateOrderStatus: (String, OrderStatus, Long, String) -> Unit,
    onSaveStoreConfig: (StoreConfig) -> Unit,
    onNotify: (String) -> Unit
) {
    val context = LocalContext.current

    if (!isAdmin) {
        Scaffold(
            containerColor = ApnaBackground,
            topBar = {
                TopAppBar(
                    title = { Text("/admin Locked") },
                    navigationIcon = {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = ApnaAdminDark, titleContentColor = Color.White, navigationIconContentColor = Color.White)
                )
            }
        ) { pad ->
            Box(
                modifier = Modifier.fillMaxSize().padding(pad).padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = RoundedCornerShape(20.dp), color = Color.White, border = BorderStroke(1.dp, ApnaBorder)) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Rounded.Lock, null, tint = ApnaDanger, modifier = Modifier.size(44.dp))
                        Text("Owner Access Only", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "This /admin panel is locked to the owner's Firebase UID and Firestore admin security rules.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ApnaInkMuted,
                            textAlign = TextAlign.Center
                        )
                        Surface(shape = RoundedCornerShape(10.dp), color = ApnaCardStage) {
                            Text(
                                text = "Your UID: $currentUserId",
                                style = MaterialTheme.typography.labelSmall,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                        Button(onClick = onBack, colors = ButtonDefaults.buttonColors(containerColor = ApnaGreen)) {
                            Text("Return to Store")
                        }
                    }
                }
            }
        }
        return
    }

    val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val banners = (bannersState as? UiState.Success)?.data ?: emptyList()
    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()

    var selectedTab by remember { mutableIntStateOf(0) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }
    var showProductEditor by remember { mutableStateOf(false) }
    var editingBanner by remember { mutableStateOf<Banner?>(null) }
    var showBannerEditor by remember { mutableStateOf(false) }
    var orderFilter by remember { mutableStateOf("ALL") }

    Scaffold(
        containerColor = ApnaBackground,
        topBar = {
            Column {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Rounded.AdminPanelSettings, null, tint = ApnaYellow, modifier = Modifier.size(22.dp))
                            Column {
                                Text("Apna Store /admin", style = MaterialTheme.typography.titleLarge)
                                Text("Owner Console • UID Verified", style = MaterialTheme.typography.labelSmall, color = ApnaYellow)
                            }
                        }
                    },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("admin_back_button")) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to store")
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = ApnaAdminDark,
                        titleContentColor = Color.White,
                        navigationIconContentColor = Color.White
                    )
                )
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = Color.White,
                    contentColor = ApnaGreen
                ) {
                    listOf("Dashboard", "Products", "Banners", "Orders").forEachIndexed { idx, label ->
                        Tab(
                            selected = selectedTab == idx,
                            onClick = { selectedTab = idx },
                            text = { Text(label, style = MaterialTheme.typography.labelLarge) },
                            modifier = Modifier.testTag("admin_tab_${label.lowercase()}")
                        )
                    }
                }
            }
        },
        floatingActionButton = {
            if (selectedTab == 1) {
                FloatingActionButton(
                    onClick = { editingProduct = null; showProductEditor = true },
                    containerColor = ApnaGreen,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("admin_add_product_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add product")
                }
            } else if (selectedTab == 2) {
                FloatingActionButton(
                    onClick = { editingBanner = null; showBannerEditor = true },
                    containerColor = ApnaGreen,
                    contentColor = Color.White,
                    modifier = Modifier.testTag("admin_add_banner_fab")
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = "Add banner")
                }
            }
        }
    ) { pad ->
        when (selectedTab) {
            0 -> AdminDashboardTab(
                modifier = Modifier.padding(pad),
                uid = currentUserId,
                email = currentUserEmail,
                storeConfig = storeConfig,
                products = products,
                orders = orders,
                margins = margins,
                onCopyUid = {
                    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                    cm.setPrimaryClip(ClipData.newPlainText("Firebase UID", currentUserId))
                    onNotify("Firebase UID copied")
                },
                onSeedCatalog = onSeedCatalog,
                onSaveConfig = onSaveStoreConfig
            )

            1 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(pad),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(products, key = { it.id }) { prod ->
                    val margin = margins[prod.id]
                    val catName = categories.firstOrNull { it.id == prod.categoryId }?.shortName ?: "General"
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ApnaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(shape = RoundedCornerShape(10.dp), color = ApnaCardStage, modifier = Modifier.size(54.dp)) {
                                Product3DThumbnail(
                                    fallbackType = prod.model3dFallbackType,
                                    primaryHex = prod.model3dColorHex,
                                    secondaryHex = prod.model3dSecondaryColorHex,
                                    modifier = Modifier.fillMaxSize().padding(4.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(prod.name, style = MaterialTheme.typography.titleSmall, color = ApnaInk)
                                Text("$catName • ${prod.unit} • Stock: ${prod.stockCount}", style = MaterialTheme.typography.bodySmall, color = ApnaInkMuted)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${formatRupees(prod.price)} / MRP ${formatRupees(prod.mrp)}", style = MaterialTheme.typography.labelMedium, color = ApnaInk)
                                    if (margin != null) {
                                        Surface(shape = RoundedCornerShape(4.dp), color = ApnaGreenSoft) {
                                            Text(
                                                text = "M: ${"%.0f".format(margin.marginPercent)}%",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = ApnaGreen,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                            )
                                        }
                                    }
                                    if (prod.model3dUrl.isNotBlank() || prod.model3dFileName.isNotBlank()) {
                                        Surface(shape = RoundedCornerShape(4.dp), color = Color(0xFFEBF1FD)) {
                                            Row(modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.ViewInAr, null, tint = Color(0xFF2B62D9), modifier = Modifier.size(10.dp))
                                                Text(" GLB", style = MaterialTheme.typography.labelSmall, color = Color(0xFF2B62D9))
                                            }
                                        }
                                    }
                                }
                            }
                            IconButton(onClick = { editingProduct = prod; showProductEditor = true }) {
                                Icon(Icons.Rounded.Edit, contentDescription = "Edit product", tint = ApnaInk)
                            }
                            IconButton(onClick = { onDeleteProduct(prod.id) }) {
                                Icon(Icons.Rounded.Delete, contentDescription = "Delete product", tint = ApnaDanger)
                            }
                        }
                    }
                }
            }

            2 -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(pad),
                contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 88.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(banners, key = { it.id }) { ban ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, ApnaBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(78.dp)
                                    .clip(RoundedCornerShape(10.dp))
                            ) {
                                Image(
                                    painter = painterResource(bannerDrawableFor(ban.artworkKey)),
                                    contentDescription = ban.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ban.title, style = MaterialTheme.typography.titleSmall)
                                    Text("${ban.promoCode.ifBlank { "No code" }} • ${ban.discountPercent}% off", style = MaterialTheme.typography.bodySmall, color = ApnaInkMuted)
                                }
                                Switch(checked = ban.active, onCheckedChange = { onToggleBanner(ban) })
                                IconButton(onClick = { editingBanner = ban; showBannerEditor = true }) {
                                    Icon(Icons.Rounded.Edit, contentDescription = "Edit banner")
                                }
                                IconButton(onClick = { onDeleteBanner(ban.id) }) {
                                    Icon(Icons.Rounded.Delete, contentDescription = "Delete banner", tint = ApnaDanger)
                                }
                            }
                        }
                    }
                }
            }

            3 -> Column(modifier = Modifier.fillMaxSize().padding(pad)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf("ALL", "PLACED", "PACKED", "OUT_FOR_DELIVERY", "DELIVERED", "CANCELLED").forEach { key ->
                        FilterChip(
                            selected = orderFilter == key,
                            onClick = { orderFilter = key },
                            label = { Text(if (key == "OUT_FOR_DELIVERY") "On Way" else key.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }
                val filtered = orders.filter { orderFilter == "ALL" || it.status == orderFilter }
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (filtered.isEmpty()) {
                        item {
                            Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                                Text("No orders in this status yet.", color = ApnaInkMuted)
                            }
                        }
                    }
                    items(filtered, key = { it.id }) { order ->
                        AdminOrderCard(order = order, onUpdateStatus = onUpdateOrderStatus)
                    }
                }
            }
        }
    }

    if (showProductEditor) {
        AdminProductEditorSheet(
            existingProduct = editingProduct,
            existingMargin = editingProduct?.let { margins[it.id] },
            categories = categories,
            onDismiss = { showProductEditor = false },
            onSave = { id, prod, cost, supplier, sku ->
                onSaveProduct(id, prod, cost, supplier, sku)
                showProductEditor = false
            }
        )
    }

    if (showBannerEditor) {
        AdminBannerEditorSheet(
            existingBanner = editingBanner,
            categories = categories,
            onDismiss = { showBannerEditor = false },
            onSave = { id, ban ->
                onSaveBanner(id, ban)
                showBannerEditor = false
            }
        )
    }
}

@Composable
private fun AdminDashboardTab(
    modifier: Modifier,
    uid: String,
    email: String,
    storeConfig: StoreConfig,
    products: List<Product>,
    orders: List<Order>,
    margins: Map<String, ProductMargin>,
    onCopyUid: () -> Unit,
    onSeedCatalog: () -> Unit,
    onSaveConfig: (StoreConfig) -> Unit
) {
    val revenue = orders.filter { it.resolvedStatus != OrderStatus.CANCELLED }.sumOf { it.grandTotal }
    val avgMargin = if (margins.isEmpty()) 0.0 else margins.values.map { it.marginPercent }.average()
    val lowStock = products.count { it.stockCount <= 15L || !it.inStock }

    var etaText by remember(storeConfig.deliveryEtaMinutes) { mutableStateOf(storeConfig.deliveryEtaMinutes.toString()) }
    var freeThresholdText by remember(storeConfig.freeDeliveryThreshold) { mutableStateOf(storeConfig.freeDeliveryThreshold.toInt().toString()) }
    var feeText by remember(storeConfig.deliveryFee) { mutableStateOf(storeConfig.deliveryFee.toInt().toString()) }
    var announcement by remember(storeConfig.announcement) { mutableStateOf(storeConfig.announcement) }
    var storeOpen by remember(storeConfig.storeOpen) { mutableStateOf(storeConfig.storeOpen) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Security Lock Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = ApnaAdminDark,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Security Lock Active", style = MaterialTheme.typography.titleMedium, color = ApnaYellow)
                    Text("Locked to Owner Email: $email", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.85f))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "UID: ${uid.take(20)}...",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                        IconButton(onClick = onCopyUid) {
                            Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy UID", tint = ApnaYellow, modifier = Modifier.size(18.dp))
                        }
                    }
                    Text(
                        text = "Cost prices & margins are isolated inside /product_margins and blocked for non-admin customers by Firestore rules.",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.7f)
                    )
                }
            }
        }

        // KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("Revenue", formatRupees(revenue), ApnaGreen, Modifier.weight(1f))
                    KpiCard("Orders", orders.size.toString(), ApnaInk, Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    KpiCard("Avg Margin", "${"%.1f".format(avgMargin)}%", ApnaGreen, Modifier.weight(1f))
                    KpiCard("Low Stock", lowStock.toString(), if (lowStock > 0) ApnaDanger else ApnaInk, Modifier.weight(1f))
                }
            }
        }

        // Store Config Editor
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, ApnaBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Store Delivery Settings", style = MaterialTheme.typography.titleMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedTextField(
                            value = etaText,
                            onValueChange = { etaText = it.filter(Char::isDigit).take(3) },
                            label = { Text("ETA (min)") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = freeThresholdText,
                            onValueChange = { freeThresholdText = it.filter(Char::isDigit).take(5) },
                            label = { Text("Free Del ₹") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = feeText,
                            onValueChange = { feeText = it.filter(Char::isDigit).take(4) },
                            label = { Text("Fee ₹") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = announcement,
                        onValueChange = { announcement = it },
                        label = { Text("Store Announcement Strip") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Store Open for Orders", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = storeOpen, onCheckedChange = { storeOpen = it })
                    }
                    Button(
                        onClick = {
                            onSaveConfig(
                                storeConfig.copy(
                                    deliveryEtaMinutes = etaText.toLongOrNull()?.coerceIn(1L, 180L) ?: 10L,
                                    freeDeliveryThreshold = freeThresholdText.toDoubleOrNull() ?: 199.0,
                                    deliveryFee = feeText.toDoubleOrNull() ?: 25.0,
                                    storeOpen = storeOpen,
                                    announcement = announcement.trim()
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = ApnaGreen),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Save Store Settings")
                    }
                }
            }
        }

        // Seed starter catalog helper
        item {
            OutlinedButton(
                onClick = onSeedCatalog,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Text("Seed / Reset Starter Catalog (21 Products)")
            }
        }
    }
}

@Composable
private fun KpiCard(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ApnaBorder),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = ApnaInkMuted)
            Text(value, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold, color = color)
        }
    }
}

@Composable
private fun AdminOrderCard(
    order: Order,
    onUpdateStatus: (String, OrderStatus, Long, String) -> Unit
) {
    val status = order.resolvedStatus
    var partner by remember(order.id, order.deliveryPartner) {
        mutableStateOf(order.deliveryPartner.ifBlank { "Vikram S." })
    }
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ApnaBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column {
                    Text("${order.orderNumber} • ${order.customerName}", style = MaterialTheme.typography.titleSmall)
                    Text("${order.itemCount} items • ${formatRupees(order.grandTotal)} • ${order.resolvedPaymentMethod.label}", style = MaterialTheme.typography.bodySmall, color = ApnaInkMuted)
                }
                StatusChip(status)
            }
            Text(order.deliveryAddress, style = MaterialTheme.typography.bodySmall, color = ApnaInkMuted)
            HorizontalDivider(color = ApnaBorder.copy(alpha = 0.7f))
            if (status != OrderStatus.DELIVERED && status != OrderStatus.CANCELLED) {
                OutlinedTextField(
                    value = partner,
                    onValueChange = { partner = it },
                    label = { Text("Delivery Partner Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    when (status) {
                        OrderStatus.PLACED -> {
                            Button(
                                onClick = { onUpdateStatus(order.id, OrderStatus.PACKED, 8L, partner) },
                                colors = ButtonDefaults.buttonColors(containerColor = ApnaGreen),
                                modifier = Modifier.weight(1f)
                            ) { Text("Accept & Pack") }
                        }
                        OrderStatus.PACKED -> {
                            Button(
                                onClick = { onUpdateStatus(order.id, OrderStatus.OUT_FOR_DELIVERY, 5L, partner) },
                                colors = ButtonDefaults.buttonColors(containerColor = ApnaGreen),
                                modifier = Modifier.weight(1f)
                            ) { Text("Dispatch Rider") }
                        }
                        OrderStatus.OUT_FOR_DELIVERY -> {
                            Button(
                                onClick = { onUpdateStatus(order.id, OrderStatus.DELIVERED, 1L, partner) },
                                colors = ButtonDefaults.buttonColors(containerColor = ApnaGreen),
                                modifier = Modifier.weight(1f)
                            ) { Text("Mark Delivered") }
                        }
                        else -> {}
                    }
                    OutlinedButton(
                        onClick = { onUpdateStatus(order.id, OrderStatus.CANCELLED, order.etaMinutes, partner) }
                    ) {
                        Text("Cancel", color = ApnaDanger)
                    }
                }
            }
        }
    }
}
