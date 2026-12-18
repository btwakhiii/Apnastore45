package com.example.ui.store

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.AddBusiness
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalOffer
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material.icons.rounded.ShoppingBasket
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.Banner
import com.example.model.BillingSummary
import com.example.model.CartEntry
import com.example.model.Category
import com.example.model.Product
import com.example.model.StoreConfig
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.BlinkitProductCard
import com.example.ui.components.BlinkitStickyHeader
import com.example.ui.components.FloatingCartBar
import com.example.ui.components.PromoBannerCarousel
import com.example.ui.theme.ApnaBackground
import com.example.ui.theme.ApnaBorder
import com.example.ui.theme.ApnaGreen
import com.example.ui.theme.ApnaGreenSoft
import com.example.ui.theme.ApnaInk
import com.example.ui.theme.ApnaInkMuted
import com.example.ui.theme.ApnaYellowTint

@Composable
fun StoreHomeScreen(
    storeConfig: StoreConfig,
    categoriesState: UiState<List<Category>>,
    productsState: UiState<List<Product>>,
    bannersState: UiState<List<Banner>>,
    userProfile: UserProfile?,
    userEmail: String,
    searchQuery: String,
    selectedCategoryId: String,
    cartQuantities: Map<String, Int>,
    cartEntries: List<CartEntry>,
    billingSummary: BillingSummary,
    activeOrderCount: Int,
    isAdmin: Boolean,
    isSubmitting: Boolean,
    onSearchChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onProductClick: (Product) -> Unit,
    onAddClick: (Product) -> Unit,
    onDecrementClick: (String) -> Unit,
    onBannerClick: (Banner) -> Unit,
    onViewCartClick: () -> Unit,
    onOrdersClick: () -> Unit,
    onAdminClick: () -> Unit,
    onSaveAddress: (String, String, String, String) -> Unit,
    onSeedCatalog: () -> Unit,
    onSignOutClick: () -> Unit
) {
    var showAddressSheet by remember { mutableStateOf(false) }

    val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val banners = (bannersState as? UiState.Success)?.data ?: emptyList()

    val isLoading = categoriesState is UiState.Loading || productsState is UiState.Loading
    val errorMsg = (productsState as? UiState.Error)?.message ?: (categoriesState as? UiState.Error)?.message

    val filteredProducts = remember(products, searchQuery, selectedCategoryId) {
        val q = searchQuery.trim().lowercase()
        products.filter { prod ->
            val matchesCat = selectedCategoryId == "ALL" || prod.categoryId == selectedCategoryId
            val matchesSearch = q.isEmpty() ||
                prod.name.lowercase().contains(q) ||
                prod.unit.lowercase().contains(q) ||
                prod.description.lowercase().contains(q)
            matchesCat && matchesSearch
        }
    }

    val groupedByCategory = remember(categories, filteredProducts) {
        categories.filter { it.active }.mapNotNull { cat ->
            val items = filteredProducts.filter { it.categoryId == cat.id }
            if (items.isEmpty()) null else cat to items
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(ApnaBackground)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky Golden Blinkit Header + Instant Search + Horizontal Category Pills
            BlinkitStickyHeader(
                storeName = storeConfig.storeName,
                etaMinutes = storeConfig.deliveryEtaMinutes,
                addressLabel = userProfile?.addressLabel?.ifBlank { "Home" } ?: "Home",
                addressLine = userProfile?.addressLine?.ifBlank { "42, Indiranagar 100ft Road, Bengaluru" }
                    ?: "42, Indiranagar 100ft Road, Bengaluru",
                searchQuery = searchQuery,
                categories = categories,
                selectedCategoryId = selectedCategoryId,
                activeOrderCount = activeOrderCount,
                isAdmin = isAdmin,
                userEmail = userEmail,
                onSearchChange = onSearchChange,
                onCategorySelected = onCategorySelected,
                onAddressClick = { showAddressSheet = true },
                onOrdersClick = onOrdersClick,
                onAdminClick = onAdminClick,
                onSignOutClick = onSignOutClick
            )

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val columns = when {
                    maxWidth >= 900.dp -> 5
                    maxWidth >= 600.dp -> 4
                    else -> 3
                }

                when {
                    isLoading -> {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                CircularProgressIndicator(color = ApnaGreen)
                                Text("Stocking Apna Store...", style = MaterialTheme.typography.bodyMedium, color = ApnaInkMuted)
                            }
                        }
                    }

                    errorMsg != null -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, ApnaBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("Could not load catalog", style = MaterialTheme.typography.titleMedium)
                                    Text(errorMsg, style = MaterialTheme.typography.bodySmall, color = ApnaInkMuted, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    }

                    products.isEmpty() -> {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, ApnaBorder),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isAdmin) Icons.Rounded.AddBusiness else Icons.Rounded.ShoppingBasket,
                                        contentDescription = null,
                                        tint = ApnaGreen,
                                        modifier = Modifier.size(44.dp)
                                    )
                                    Text(
                                        text = if (isAdmin) "Welcome, Store Owner!" else "Store is being stocked",
                                        style = MaterialTheme.typography.headlineSmall,
                                        color = ApnaInk
                                    )
                                    Text(
                                        text = if (isAdmin) {
                                            "Load 7 categories, 21 products with 3D previews, pricing margins, and 3 promo banners in one tap."
                                        } else {
                                            "Fresh groceries and essentials will appear here shortly."
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = ApnaInkMuted,
                                        textAlign = TextAlign.Center
                                    )
                                    if (isAdmin) {
                                        Button(
                                            onClick = onSeedCatalog,
                                            enabled = !isSubmitting,
                                            colors = ButtonDefaults.buttonColors(containerColor = ApnaGreen),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(48.dp)
                                                .testTag("seed_catalog_button")
                                        ) {
                                            if (isSubmitting) {
                                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                                            } else {
                                                Text("Load Starter Catalog")
                                            }
                                        }
                                        TextButton(onClick = onAdminClick) {
                                            Icon(Icons.Rounded.AdminPanelSettings, null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text("Open /admin Panel")
                                        }
                                    }
                                }
                            }
                        }
                    }

                    else -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxSize()
                                .testTag("store_catalog_list"),
                            contentPadding = PaddingValues(top = 10.dp, bottom = if (billingSummary.itemCount > 0) 96.dp else 24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Owner Quick Strip
                            if (isAdmin && searchQuery.isBlank() && selectedCategoryId == "ALL") {
                                item(key = "admin_quick_strip") {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = ApnaGreenSoft,
                                        border = BorderStroke(1.dp, ApnaGreen.copy(alpha = 0.25f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable(onClick = onAdminClick)
                                            .testTag("owner_admin_strip")
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Rounded.AdminPanelSettings, null, tint = ApnaGreen, modifier = Modifier.size(18.dp))
                                                Text(
                                                    text = "Owner Mode • Manage Catalog, 3D & Orders",
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = ApnaGreen
                                                )
                                            }
                                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, null, tint = ApnaGreen, modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            // Promo Announcement
                            if (storeConfig.announcement.isNotBlank() && searchQuery.isBlank() && selectedCategoryId == "ALL") {
                                item(key = "announcement") {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = ApnaYellowTint,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(Icons.Rounded.LocalOffer, null, tint = ApnaGreen, modifier = Modifier.size(14.dp))
                                            Text(
                                                text = storeConfig.announcement,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = ApnaInk
                                            )
                                        }
                                    }
                                }
                            }

                            // Promo Banner Carousel (when browsing all)
                            if (searchQuery.isBlank() && selectedCategoryId == "ALL" && banners.any { it.active }) {
                                item(key = "promo_banners") {
                                    PromoBannerCarousel(
                                        banners = banners,
                                        onBannerClick = onBannerClick
                                    )
                                }
                            }

                            // Empty search state
                            if (filteredProducts.isEmpty()) {
                                item(key = "no_results") {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(36.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.SearchOff, null, tint = ApnaInkMuted, modifier = Modifier.size(44.dp))
                                        Text("No items match \"$searchQuery\"", style = MaterialTheme.typography.titleMedium)
                                        Text("Try searching milk, mango, chips, or clear filters.", style = MaterialTheme.typography.bodySmall, color = ApnaInkMuted)
                                        TextButton(onClick = {
                                            onSearchChange("")
                                            onCategorySelected("ALL")
                                        }) {
                                            Text("Clear search")
                                        }
                                    }
                                }
                            } else {
                                // Strictly grouped by category sections
                                groupedByCategory.forEach { (cat, catProducts) ->
                                    item(key = "header_${cat.id}") {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(start = 14.dp, end = 8.dp, top = 4.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    text = cat.name,
                                                    style = MaterialTheme.typography.titleLarge,
                                                    color = ApnaInk
                                                )
                                                Text(
                                                    text = "${catProducts.size} items • Tap any card for 3D view",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = ApnaInkMuted
                                                )
                                            }
                                            if (selectedCategoryId == "ALL") {
                                                TextButton(
                                                    onClick = { onCategorySelected(cat.id) },
                                                    modifier = Modifier.testTag("see_all_${cat.id}")
                                                ) {
                                                    Text("See all", color = ApnaGreen, fontWeight = FontWeight.Bold)
                                                }
                                            } else {
                                                TextButton(onClick = { onCategorySelected("ALL") }) {
                                                    Text("All categories", color = ApnaGreen, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }

                                    val chunkedRows = catProducts.chunked(columns)
                                    items(
                                        items = chunkedRows,
                                        key = { row -> "row_${cat.id}_${row.first().id}" }
                                    ) { rowProducts ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 12.dp),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            rowProducts.forEach { product ->
                                                BlinkitProductCard(
                                                    product = product,
                                                    quantity = cartQuantities[product.id] ?: 0,
                                                    etaMinutes = storeConfig.deliveryEtaMinutes,
                                                    onCardClick = { onProductClick(product) },
                                                    onAddClick = { onAddClick(product) },
                                                    onDecrementClick = { onDecrementClick(product.id) },
                                                    modifier = Modifier.weight(1f)
                                                )
                                            }
                                            repeat(columns - rowProducts.size) {
                                                Spacer(Modifier.weight(1f))
                                            }
                                        }
                                    }
                                }
                            }

                            item(key = "bottom_inset") {
                                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
                            }
                        }
                    }
                }
            }
        }

        // Signature Floating Emerald Bottom Cart Bar
        FloatingCartBar(
            entries = cartEntries,
            summary = billingSummary,
            onViewCartClick = onViewCartClick,
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }

    if (showAddressSheet) {
        AddressEditorSheet(
            initialLabel = userProfile?.addressLabel?.ifBlank { "Home" } ?: "Home",
            initialAddress = userProfile?.addressLine?.ifBlank { "42, Indiranagar 100ft Road, Bengaluru" }
                ?: "42, Indiranagar 100ft Road, Bengaluru",
            initialLandmark = userProfile?.landmark ?: "",
            initialPhone = userProfile?.phone ?: "",
            onDismiss = { showAddressSheet = false },
            onSave = { label, line, landmark, phone ->
                onSaveAddress(label, line, landmark, phone)
                showAddressSheet = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddressEditorSheet(
    initialLabel: String,
    initialAddress: String,
    initialLandmark: String,
    initialPhone: String,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var label by remember { mutableStateOf(initialLabel) }
    var address by remember { mutableStateOf(initialAddress) }
    var landmark by remember { mutableStateOf(initialLandmark) }
    var phone by remember { mutableStateOf(initialPhone) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.LocationOn, null, tint = ApnaGreen)
                    Text("Delivery Address", style = MaterialTheme.typography.titleLarge)
                }
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Home", "Work", "Other").forEach { option ->
                    FilterChip(
                        selected = label.equals(option, ignoreCase = true),
                        onClick = { label = option },
                        label = { Text(option) }
                    )
                }
            }

            OutlinedTextField(
                value = address,
                onValueChange = { address = it },
                label = { Text("Flat / House No., Street, Area") },
                singleLine = false,
                minLines = 2,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = landmark,
                onValueChange = { landmark = it },
                label = { Text("Landmark (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = phone,
                onValueChange = { phone = it.filter { ch -> ch.isDigit() || ch == '+' }.take(15) },
                label = { Text("Contact Phone") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Button(
                onClick = { onSave(label, address, landmark, phone) },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ApnaGreen),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_address_button")
            ) {
                Text("Save Address")
            }
            Spacer(Modifier.height(6.dp))
        }
    }
}
