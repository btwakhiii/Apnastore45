package com.example.data

import com.example.model.VegType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

private data class SeedProduct(
    val id: String,
    val name: String,
    val categoryId: String,
    val unit: String,
    val description: String,
    val price: Double,
    val mrp: Double,
    val cost: Double,
    val stock: Long,
    val featured: Boolean,
    val vegType: VegType,
    val shape: String,
    val colorHex: String,
    val accentHex: String,
    val sortOrder: Long
)

object StarterCatalogSeeder {
    suspend fun seed(db: FirebaseFirestore, auth: FirebaseAuth): Result<Unit> {
        return try {
            check(auth.currentUser != null) { "Sign in required before seeding." }
            val batch = db.batch()
            val now = FieldValue.serverTimestamp()

            // Store config
            batch.set(
                db.collection("store_config").document("main"),
                mapOf(
                    "storeName" to "Apna Store",
                    "deliveryEtaMinutes" to 10L,
                    "freeDeliveryThreshold" to 199.0,
                    "deliveryFee" to 25.0,
                    "handlingFee" to 5.0,
                    "storeOpen" to true,
                    "announcement" to "Free delivery above ₹199 • Use code FRESH20",
                    "createdAt" to now,
                    "updatedAt" to now
                )
            )

            // 7 strictly organized categories
            val categories = listOf(
                Triple("cat_fruits", "Fruits & Vegetables", Triple("Fruits", "eco", "#E6F4EA")),
                Triple("cat_dairy", "Dairy & Eggs", Triple("Dairy", "egg", "#E8F0FE")),
                Triple("cat_munchies", "Munchies & Snacks", Triple("Snacks", "cookie", "#FEF3C7")),
                Triple("cat_drinks", "Cold Drinks & Coffee", Triple("Drinks", "local_cafe", "#EDE9FE")),
                Triple("cat_bakery", "Bakery & Bread", Triple("Bakery", "bakery_dining", "#FFEDD5")),
                Triple("cat_home", "Home Essentials", Triple("Home", "cleaning_services", "#E0F2F1")),
                Triple("cat_care", "Personal Care", Triple("Care", "spa", "#FCE7F3"))
            )
            categories.forEachIndexed { idx, (id, name, meta) ->
                batch.set(
                    db.collection("categories").document(id),
                    mapOf(
                        "name" to name,
                        "shortName" to meta.first,
                        "iconKey" to meta.second,
                        "tintHex" to meta.third,
                        "sortOrder" to (idx + 1).toLong(),
                        "active" to true,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }

            // 3 promo banners matching generated drawable artwork
            val banners = listOf(
                mapOf(
                    "id" to "ban_fresh",
                    "title" to "Farm-Fresh Produce",
                    "subtitle" to "Handpicked mangoes, veggies & dairy in 10 mins",
                    "badgeText" to "FLAT 20% OFF",
                    "promoCode" to "FRESH20",
                    "discountPercent" to 20L,
                    "categoryId" to "cat_fruits",
                    "artworkKey" to "fresh",
                    "bgColorHex" to "#0C831F",
                    "textColorHex" to "#FFFFFF",
                    "active" to true,
                    "sortOrder" to 1L
                ),
                mapOf(
                    "id" to "ban_snacks",
                    "title" to "Late Night Cravings?",
                    "subtitle" to "Kettle chips, cookies & iced coffee at doorstep",
                    "badgeText" to "SAVE 15%",
                    "promoCode" to "SNACK15",
                    "discountPercent" to 15L,
                    "categoryId" to "cat_munchies",
                    "artworkKey" to "snacks",
                    "bgColorHex" to "#E5A514",
                    "textColorHex" to "#1C1C1C",
                    "active" to true,
                    "sortOrder" to 2L
                ),
                mapOf(
                    "id" to "ban_home",
                    "title" to "Sparkling Home Care",
                    "subtitle" to "Eco soaps, kitchen towels & bath essentials",
                    "badgeText" to "SAVE 10%",
                    "promoCode" to "HOME10",
                    "discountPercent" to 10L,
                    "categoryId" to "cat_home",
                    "artworkKey" to "home",
                    "bgColorHex" to "#0F5C54",
                    "textColorHex" to "#FFFFFF",
                    "active" to true,
                    "sortOrder" to 3L
                )
            )
            banners.forEach { b ->
                val id = b["id"] as String
                batch.set(
                    db.collection("banners").document(id),
                    b.filterKeys { it != "id" } + mapOf("createdAt" to now, "updatedAt" to now)
                )
            }

            // 21 curated Apna Store products with realistic pricing, margins & 3D geometry presets
            val products = listOf(
                SeedProduct("prod_mango", "Alphonso Mango", "cat_fruits", "1 kg (4 pcs)", "Naturally ripened Ratnagiri Alphonso mangoes with rich aroma and sweet golden pulp.", 249.0, 320.0, 178.0, 36, true, VegType.VEG, "mango", "#F5A623", "#2E7D32", 1),
                SeedProduct("prod_tomato", "Hybrid Red Tomato", "cat_fruits", "500 g", "Firm, juicy vine-ripened red tomatoes sourced fresh from local farms every morning.", 34.0, 45.0, 21.0, 82, false, VegType.VEG, "tomato", "#E53935", "#388E3C", 2),
                SeedProduct("prod_avocado", "Imported Avocado", "cat_fruits", "1 pc (200 g)", "Creamy Hass avocado perfect for toast, guacamole, and breakfast bowls.", 119.0, 165.0, 84.0, 24, true, VegType.VEG, "avocado", "#8BC34A", "#5D4037", 3),
                SeedProduct("prod_apple", "Shimla Red Apple", "cat_fruits", "4 pcs (550 g)", "Crisp, sweet Himalayan apples rich in fiber and antioxidants.", 135.0, 175.0, 96.0, 48, false, VegType.VEG, "apple", "#C62828", "#4CAF50", 4),

                SeedProduct("prod_milk", "Fresh Farm A2 Milk", "cat_dairy", "1 L", "Pure glass-bottled A2 cow milk chilled directly from nearby dairy farms.", 86.0, 95.0, 64.0, 54, true, VegType.VEG, "bottle", "#F9FBF9", "#0C831F", 5),
                SeedProduct("prod_eggs", "Free-Range Brown Eggs", "cat_dairy", "6 pcs", "Protein-rich farm fresh brown eggs packed safely in recyclable tray.", 78.0, 95.0, 55.0, 40, false, VegType.NON_VEG, "egg_tray", "#C8956C", "#EFE6D8", 6),
                SeedProduct("prod_butter", "Cultured Table Butter", "cat_dairy", "200 g", "Smooth salted dairy butter churned for morning toast and baking.", 112.0, 130.0, 85.0, 32, false, VegType.VEG, "box", "#F8CB46", "#D84315", 7),

                SeedProduct("prod_chips", "Sea Salt Kettle Chips", "cat_munchies", "110 g", "Small-batch thick-cut potato chips cooked crunchy with Himalayan sea salt.", 65.0, 80.0, 40.0, 64, true, VegType.VEG, "pouch", "#E5A514", "#1C1C1C", 8),
                SeedProduct("prod_almonds", "Roasted Salted Almonds", "cat_munchies", "180 g", "California almonds lightly roasted in olive oil with black pepper.", 219.0, 275.0, 154.0, 28, false, VegType.VEG, "pouch", "#6D4C41", "#F8CB46", 9),
                SeedProduct("prod_peanutbutter", "Crunchy Peanut Butter", "cat_munchies", "340 g", "100% roasted peanuts with zero refined sugar or palm oil.", 179.0, 225.0, 122.0, 30, true, VegType.VEG, "jar", "#B87333", "#1C1C1C", 10),

                SeedProduct("prod_coldcoffee", "Classic Cold Coffee", "cat_drinks", "250 ml", "Slow-brewed Arabica espresso blended chilled with silky milk.", 60.0, 75.0, 36.0, 70, true, VegType.VEG, "can", "#5D4037", "#F8CB46", 11),
                SeedProduct("prod_icedtea", "Peach Sparkling Tea", "cat_drinks", "330 ml", "Crisp sparkling brew infused with juicy orchard peach notes.", 48.0, 60.0, 28.0, 58, false, VegType.VEG, "can", "#FB8C00", "#FFF3E0", 12),
                SeedProduct("prod_matcha", "Oat Matcha Latte", "cat_drinks", "240 ml", "Ceremonial-grade green tea whisked with creamy barista oat milk.", 95.0, 120.0, 62.0, 20, false, VegType.VEG, "cup", "#43A047", "#E8F5E9", 13),

                SeedProduct("prod_sourdough", "Multigrain Loaf", "cat_bakery", "400 g", "Soft artisan loaf baked daily with flax, oats, and sunflower seeds.", 72.0, 85.0, 46.0, 22, true, VegType.VEG, "loaf", "#C68642", "#8D5524", 14),
                SeedProduct("prod_honey", "Wild Forest Honey", "cat_bakery", "250 g", "Unprocessed raw multifloral honey harvested sustainably.", 189.0, 240.0, 124.0, 18, false, VegType.VEG, "jar", "#F9A825", "#3E2723", 15),
                SeedProduct("prod_croissant", "Butter Croissant Box", "cat_bakery", "2 pcs", "Flaky laminated French-style butter croissants ready to warm.", 115.0, 140.0, 74.0, 14, false, VegType.VEG, "box", "#E6A23C", "#4E342E", 16),

                SeedProduct("prod_handwash", "Ceramic Hand Wash", "cat_home", "300 ml", "Gentle eucalyptus & aloe foaming hand wash in a matte refillable pump.", 149.0, 199.0, 92.0, 34, true, VegType.NONE, "pump", "#ECE8DF", "#0F5C54", 17),
                SeedProduct("prod_dishliquid", "Citrus Dish Gel", "cat_home", "500 ml", "Plant-based grease-cutting dishwash gel with fresh lemon peel scent.", 99.0, 125.0, 62.0, 46, false, VegType.NONE, "bottle", "#26A69A", "#F8CB46", 18),
                SeedProduct("prod_storage", "Pantry Storage Box", "cat_home", "1.5 L", "Airtight modular kitchen canister keeping grains crisp.", 169.0, 229.0, 108.0, 19, false, VegType.NONE, "box", "#546E7A", "#CFD8DC", 19),

                SeedProduct("prod_shampoo", "Argan Repair Shampoo", "cat_care", "250 ml", "Sulfate-free nourishing cleanser for smooth, shiny everyday hair.", 249.0, 329.0, 162.0, 26, false, VegType.NONE, "pump", "#C2185B", "#FCE4EC", 20),
                SeedProduct("prod_lotion", "Shea Body Lotion", "cat_care", "200 ml", "Fast-absorbing moisture barrier lotion with cocoa & shea butter.", 185.0, 240.0, 118.0, 29, false, VegType.NONE, "bottle", "#8E24AA", "#F3E5F5", 21)
            )

            products.forEach { p ->
                val marginPct = if (p.price > 0.0) ((p.price - p.cost) / p.price) * 100.0 else 0.0
                batch.set(
                    db.collection("products").document(p.id),
                    mapOf(
                        "name" to p.name,
                        "categoryId" to p.categoryId,
                        "unit" to p.unit,
                        "description" to p.description,
                        "price" to p.price,
                        "mrp" to p.mrp,
                        "stockCount" to p.stock,
                        "inStock" to true,
                        "featured" to p.featured,
                        "vegType" to p.vegType.name,
                        "model3dUrl" to "",
                        "model3dFileName" to "",
                        "model3dFallbackType" to p.shape,
                        "model3dColorHex" to p.colorHex,
                        "model3dSecondaryColorHex" to p.accentHex,
                        "sortOrder" to p.sortOrder,
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
                batch.set(
                    db.collection("product_margins").document(p.id),
                    mapOf(
                        "productId" to p.id,
                        "costPrice" to p.cost,
                        "marginPercent" to marginPct,
                        "supplierName" to "Apna Direct Farms",
                        "sku" to "APNA-${p.sortOrder.toString().padStart(3, '0')}",
                        "createdAt" to now,
                        "updatedAt" to now
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "starter_catalog_seed")
            Result.failure(e)
        }
    }
}
