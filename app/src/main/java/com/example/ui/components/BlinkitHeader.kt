package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.BakeryDining
import androidx.compose.material.icons.rounded.CleaningServices
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.Eco
import androidx.compose.material.icons.rounded.Egg
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocalCafe
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.Category
import com.example.ui.theme.ApnaBorder
import com.example.ui.theme.ApnaGreen
import com.example.ui.theme.ApnaGreenSoft
import com.example.ui.theme.ApnaInk
import com.example.ui.theme.ApnaInkLight
import com.example.ui.theme.ApnaInkMuted
import com.example.ui.theme.ApnaYellow
import com.example.ui.theme.ApnaYellowSoft
import com.example.viewer3d.parseHexColor

fun categoryIconFor(key: String): ImageVector = when (key.lowercase()) {
    "eco" -> Icons.Rounded.Eco
    "egg" -> Icons.Rounded.Egg
    "cookie" -> Icons.Rounded.Cookie
    "local_cafe" -> Icons.Rounded.LocalCafe
    "bakery_dining" -> Icons.Rounded.BakeryDining
    "cleaning_services" -> Icons.Rounded.CleaningServices
    "spa" -> Icons.Rounded.Spa
    else -> Icons.Rounded.GridView
}

@Composable
fun BlinkitStickyHeader(
    storeName: String,
    etaMinutes: Long,
    addressLabel: String,
    addressLine: String,
    searchQuery: String,
    categories: List<Category>,
    selectedCategoryId: String,
    activeOrderCount: Int,
    isAdmin: Boolean,
    userEmail: String,
    onSearchChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onAddressClick: () -> Unit,
    onOrdersClick: () -> Unit,
    onAdminClick: () -> Unit,
    onSignOutClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var profileMenuOpen by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ApnaYellow, ApnaYellowSoft.copy(alpha = 0.9f), Color.White)
                )
            )
            .windowInsetsPadding(WindowInsets.statusBars)
    ) {
        // Top delivery-time row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .minimumInteractiveComponentSize()
                    .clickable(onClick = onAddressClick)
                    .testTag("delivery_address_button")
            ) {
                Text(
                    text = "$storeName in".uppercase(),
                    style = MaterialTheme.typography.labelMedium,
                    color = ApnaInk.copy(alpha = 0.85f)
                )
                Text(
                    text = "$etaMinutes minutes",
                    style = MaterialTheme.typography.headlineMedium,
                    color = ApnaInk
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = "$addressLabel - ",
                        style = MaterialTheme.typography.labelLarge,
                        color = ApnaInk
                    )
                    Text(
                        text = addressLine,
                        style = MaterialTheme.typography.bodySmall,
                        color = ApnaInk.copy(alpha = 0.78f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = "Change delivery address",
                        tint = ApnaInk,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Orders quick icon with live badge
            Box(contentAlignment = Alignment.Center) {
                IconButton(
                    onClick = onOrdersClick,
                    modifier = Modifier.testTag("header_orders_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.9f),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.ReceiptLong,
                                contentDescription = "Track orders",
                                tint = ApnaInk,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                if (activeOrderCount > 0) {
                    Surface(
                        shape = CircleShape,
                        color = ApnaGreen,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 6.dp)
                            .size(16.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = activeOrderCount.coerceAtMost(9).toString(),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            // Account / Admin menu
            Box {
                IconButton(
                    onClick = { profileMenuOpen = true },
                    modifier = Modifier.testTag("header_profile_button")
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (isAdmin) ApnaGreen else ApnaInk,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isAdmin) Icons.Rounded.AdminPanelSettings else Icons.Rounded.Person,
                                contentDescription = "Account menu",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }
                DropdownMenu(
                    expanded = profileMenuOpen,
                    onDismissRequest = { profileMenuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = if (isAdmin) "Owner Account" else "Customer Account",
                                    style = MaterialTheme.typography.labelLarge
                                )
                                Text(
                                    text = userEmail.ifBlank { "Signed in with Google" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ApnaInkMuted
                                )
                            }
                        },
                        onClick = { profileMenuOpen = false }
                    )
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("My Orders & Tracking") },
                        leadingIcon = { Icon(Icons.Outlined.ReceiptLong, null) },
                        onClick = {
                            profileMenuOpen = false
                            onOrdersClick()
                        }
                    )
                    if (isAdmin) {
                        DropdownMenuItem(
                            text = { Text("Owner /admin Panel", color = ApnaGreen, fontWeight = FontWeight.Bold) },
                            leadingIcon = { Icon(Icons.Rounded.AdminPanelSettings, null, tint = ApnaGreen) },
                            onClick = {
                                profileMenuOpen = false
                                onAdminClick()
                            }
                        )
                    }
                    HorizontalDivider()
                    DropdownMenuItem(
                        text = { Text("Sign Out", color = MaterialTheme.colorScheme.error) },
                        onClick = {
                            profileMenuOpen = false
                            onSignOutClick()
                        }
                    )
                }
            }
        }

        // Instant Search Bar
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color.White,
            shadowElevation = 2.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 6.dp)
                .border(1.dp, ApnaBorder, RoundedCornerShape(12.dp))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = "Search",
                    tint = ApnaInk,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = "Search \"mango\", \"milk\", \"chips\", \"soap\"",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ApnaInkLight,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(color = ApnaInk),
                        cursorBrush = SolidColor(ApnaGreen),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("instant_search_input")
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchChange("") },
                        modifier = Modifier.testTag("clear_search_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Clear search",
                            tint = ApnaInkMuted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Horizontal Category Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 12.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CategoryPill(
                label = "All",
                icon = Icons.Rounded.GridView,
                tint = ApnaGreenSoft,
                selected = selectedCategoryId == "ALL",
                onClick = { onCategorySelected("ALL") },
                testTag = "category_pill_all"
            )
            categories.filter { it.active }.forEach { cat ->
                CategoryPill(
                    label = cat.shortName.ifBlank { cat.name },
                    icon = categoryIconFor(cat.iconKey),
                    tint = parseHexColor(cat.tintHex, ApnaGreenSoft),
                    selected = selectedCategoryId == cat.id,
                    onClick = { onCategorySelected(cat.id) },
                    testTag = "category_pill_${cat.id}"
                )
            }
        }
        HorizontalDivider(color = ApnaBorder.copy(alpha = 0.7f))
    }
}

@Composable
private fun CategoryPill(
    label: String,
    icon: ImageVector,
    tint: Color,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String
) {
    Column(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag(testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(if (selected) ApnaGreen else tint)
                .border(
                    width = if (selected) 2.dp else 1.dp,
                    color = if (selected) ApnaGreen else ApnaBorder.copy(alpha = 0.6f),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) Color.White else ApnaInk.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) ApnaGreen else ApnaInkMuted,
            maxLines = 1
        )
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(24.dp)
                .height(2.5.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(if (selected) ApnaGreen else Color.Transparent)
        )
    }
}
