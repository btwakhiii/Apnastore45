package com.example.ui.admin

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.Banner
import com.example.model.Category
import com.example.ui.components.bannerDrawableFor
import com.example.ui.theme.ApnaDanger
import com.example.ui.theme.ApnaGreen
import com.example.viewer3d.parseHexColor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminBannerEditorSheet(
    existingBanner: Banner?,
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (String?, Banner) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf(existingBanner?.title ?: "") }
    var subtitle by remember { mutableStateOf(existingBanner?.subtitle ?: "") }
    var badgeText by remember { mutableStateOf(existingBanner?.badgeText ?: "LIMITED OFFER") }
    var promoCode by remember { mutableStateOf(existingBanner?.promoCode ?: "") }
    var discountText by remember { mutableStateOf(existingBanner?.discountPercent?.toString() ?: "15") }
    var categoryId by remember { mutableStateOf(existingBanner?.categoryId ?: "") }
    var artworkKey by remember { mutableStateOf(existingBanner?.artworkKey?.ifBlank { "fresh" } ?: "fresh") }
    var bgHex by remember { mutableStateOf(existingBanner?.bgColorHex?.ifBlank { "#0C831F" } ?: "#0C831F") }
    var textHex by remember { mutableStateOf(existingBanner?.textColorHex?.ifBlank { "#FFFFFF" } ?: "#FFFFFF") }
    var active by remember { mutableStateOf(existingBanner?.active ?: true) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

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
                    text = if (existingBanner == null) "Create Promo Banner" else "Edit Banner",
                    style = MaterialTheme.typography.titleLarge
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close")
                }
            }

            // Live Preview
            val bgColor = parseHexColor(bgHex, ApnaGreen)
            val txtColor = parseHexColor(textHex, Color.White)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(bgColor)
            ) {
                Image(
                    painter = painterResource(bannerDrawableFor(artworkKey)),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Brush.horizontalGradient(0f to bgColor.copy(alpha = 0.94f), 0.7f to Color.Transparent))
                )
                Column(
                    modifier = Modifier.align(Alignment.CenterStart).padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(badgeText.ifBlank { "PROMO" }, style = MaterialTheme.typography.labelSmall, color = txtColor.copy(alpha = 0.85f))
                    Text(title.ifBlank { "Banner Headline" }, style = MaterialTheme.typography.titleLarge, color = txtColor, maxLines = 1)
                    Text(subtitle.ifBlank { "Subtitle preview" }, style = MaterialTheme.typography.bodySmall, color = txtColor.copy(alpha = 0.9f), maxLines = 1)
                }
            }

            Text("Artwork Theme", style = MaterialTheme.typography.labelLarge)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    Triple("fresh", "Fresh Produce", "#0C831F" to "#FFFFFF"),
                    Triple("snacks", "Munchies", "#E5A514" to "#1C1C1C"),
                    Triple("home", "Home Care", "#0F5C54" to "#FFFFFF")
                ).forEach { (key, label, colors) ->
                    FilterChip(
                        selected = artworkKey == key,
                        onClick = {
                            artworkKey = key
                            bgHex = colors.first
                            textHex = colors.second
                        },
                        label = { Text(label) }
                    )
                }
            }

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Headline *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it },
                label = { Text("Subtitle *") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                OutlinedTextField(
                    value = badgeText,
                    onValueChange = { badgeText = it },
                    label = { Text("Badge Text") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = promoCode,
                    onValueChange = { promoCode = it.uppercase().take(24) },
                    label = { Text("Promo Code") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = discountText,
                    onValueChange = { discountText = it.filter(Char::isDigit).take(2) },
                    label = { Text("Off %") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(0.7f)
                )
            }

            Text("Target Category (Optional)", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FilterChip(
                    selected = categoryId.isBlank(),
                    onClick = { categoryId = "" },
                    label = { Text("None") }
                )
                categories.forEach { cat ->
                    FilterChip(
                        selected = categoryId == cat.id,
                        onClick = { categoryId = cat.id },
                        label = { Text(cat.shortName.ifBlank { cat.name }) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Active on Store Home", style = MaterialTheme.typography.bodyMedium)
                Switch(checked = active, onCheckedChange = { active = it })
            }

            if (errorMsg != null) {
                Text(errorMsg ?: "", color = ApnaDanger, style = MaterialTheme.typography.bodySmall)
            }

            Button(
                onClick = {
                    if (title.trim().isEmpty()) {
                        errorMsg = "Headline is required."
                        return@Button
                    }
                    onSave(
                        existingBanner?.id,
                        Banner(
                            id = existingBanner?.id ?: "",
                            title = title.trim(),
                            subtitle = subtitle.trim().ifBlank { "Delivered in 10 mins" },
                            badgeText = badgeText.trim(),
                            promoCode = promoCode.trim().uppercase(),
                            discountPercent = discountText.toLongOrNull()?.coerceIn(0L, 95L) ?: 0L,
                            categoryId = categoryId,
                            artworkKey = artworkKey,
                            bgColorHex = bgHex,
                            textColorHex = textHex,
                            active = active,
                            sortOrder = existingBanner?.sortOrder ?: 10L
                        )
                    )
                },
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = ApnaGreen),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_save_banner_button")
            ) {
                Text(if (existingBanner == null) "Publish Banner" else "Save Banner")
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}
