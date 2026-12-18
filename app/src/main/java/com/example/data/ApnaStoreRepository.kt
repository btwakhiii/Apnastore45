package com.example.data

import com.example.model.Banner
import com.example.model.Category
import com.example.model.Order
import com.example.model.OrderLineItem
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.Product
import com.example.model.ProductMargin
import com.example.model.StoreConfig
import com.example.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ApnaStoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    private val estimate = DocumentSnapshot.ServerTimestampBehavior.ESTIMATE

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    // --- Real-time Streams ---

    fun observeStoreConfig(): Flow<StoreConfig> =
        db.collection("store_config").document("main")
            .snapshots()
            .map { snap -> snap.toObject(StoreConfig::class.java, estimate) ?: StoreConfig() }
            .logAndRethrow(OperationType.GET, "store_config/main")

    fun observeCategories(): Flow<List<Category>> =
        db.collection("categories")
            .snapshots()
            .map { snap ->
                snap.toObjects(Category::class.java, estimate)
                    .sortedBy { it.sortOrder }
            }
            .logAndRethrow(OperationType.LIST, "categories")

    fun observeProducts(): Flow<List<Product>> =
        db.collection("products")
            .snapshots()
            .map { snap ->
                snap.toObjects(Product::class.java, estimate)
                    .sortedWith(compareBy<Product> { it.sortOrder }.thenBy { it.name })
            }
            .logAndRethrow(OperationType.LIST, "products")

    fun observeBanners(): Flow<List<Banner>> =
        db.collection("banners")
            .snapshots()
            .map { snap ->
                snap.toObjects(Banner::class.java, estimate)
                    .sortedBy { it.sortOrder }
            }
            .logAndRethrow(OperationType.LIST, "banners")

    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap -> if (snap.exists()) snap.toObject(UserProfile::class.java, estimate) else null }
            .logAndRethrow(OperationType.GET, "users/$userId")

    fun observeCustomerOrders(userId: String): Flow<List<Order>> =
        db.collection("orders")
            .whereEqualTo("userId", userId)
            .snapshots()
            .map { snap ->
                snap.toObjects(Order::class.java, estimate)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logAndRethrow(OperationType.LIST, "orders")

    // Admin-only streams (called only after admin check succeeds)
    fun observeAllOrdersForAdmin(): Flow<List<Order>> =
        db.collection("orders")
            .snapshots()
            .map { snap ->
                snap.toObjects(Order::class.java, estimate)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logAndRethrow(OperationType.LIST, "orders")

    fun observeProductMarginsForAdmin(): Flow<Map<String, ProductMargin>> =
        db.collection("product_margins")
            .snapshots()
            .map { snap ->
                snap.toObjects(ProductMargin::class.java, estimate)
                    .associateBy { it.productId.ifBlank { it.id } }
            }
            .logAndRethrow(OperationType.LIST, "product_margins")

    suspend fun checkAdminDocumentExists(userId: String): Boolean {
        if (userId.isBlank()) return false
        return try {
            db.collection("admins").document(userId).get().await().exists()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.GET, "admins/$userId")
            false
        }
    }

    // --- User Profile Mutations ---

    suspend fun upsertUserProfile(
        displayName: String,
        email: String,
        phone: String,
        addressLabel: String,
        addressLine: String,
        landmark: String
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val ref = db.collection("users").document(uid)
            path = ref.path
            val exists = ref.get().await().exists()
            val safeName = displayName.trim().ifBlank { "Customer" }.take(80)
            if (exists) {
                ref.update(
                    mapOf(
                        "displayName" to safeName,
                        "email" to email.trim().take(160),
                        "phone" to phone.trim().take(24),
                        "addressLabel" to addressLabel.trim().ifBlank { "Home" }.take(32),
                        "addressLine" to addressLine.trim().take(240),
                        "landmark" to landmark.trim().take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "displayName" to safeName,
                        "email" to email.trim().take(160),
                        "phone" to phone.trim().take(24),
                        "addressLabel" to addressLabel.trim().ifBlank { "Home" }.take(32),
                        "addressLine" to addressLine.trim().take(240),
                        "landmark" to landmark.trim().take(120),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Order Placement & Lifecycle ---

    suspend fun placeOrder(
        customerName: String,
        customerEmail: String,
        items: List<OrderLineItem>,
        subtotal: Double,
        discountAmount: Double,
        couponCode: String,
        deliveryFee: Double,
        handlingFee: Double,
        tipAmount: Double,
        grandTotal: Double,
        deliveryAddress: String,
        addressLabel: String,
        paymentMethod: PaymentMethod,
        etaMinutes: Long
    ): Result<String> {
        var path = "orders"
        return try {
            val uid = requireUserId()
            require(items.isNotEmpty() && items.size <= 40) { "Cart must contain 1 to 40 distinct items." }
            require(deliveryAddress.trim().length >= 3) { "Please add a valid delivery address." }
            val ref = db.collection("orders").document()
            path = ref.path
            val orderNum = "AS-${(1000..9999).random()}"
            val itemCount = items.sumOf { it.quantity }
            val payload = mapOf(
                "userId" to uid,
                "customerName" to customerName.trim().ifBlank { "Customer" }.take(100),
                "customerEmail" to customerEmail.trim().take(160),
                "orderNumber" to orderNum,
                "status" to OrderStatus.PLACED.name,
                "items" to items.map { it.toMap() },
                "itemCount" to itemCount,
                "subtotal" to subtotal.coerceAtLeast(0.0),
                "discountAmount" to discountAmount.coerceAtLeast(0.0),
                "couponCode" to couponCode.trim().take(24),
                "deliveryFee" to deliveryFee.coerceAtLeast(0.0),
                "handlingFee" to handlingFee.coerceAtLeast(0.0),
                "tipAmount" to tipAmount.coerceAtLeast(0.0),
                "grandTotal" to grandTotal.coerceAtLeast(0.0),
                "deliveryAddress" to deliveryAddress.trim().take(300),
                "addressLabel" to addressLabel.trim().ifBlank { "Home" }.take(40),
                "paymentMethod" to paymentMethod.name,
                "etaMinutes" to etaMinutes.coerceIn(1L, 240L),
                "deliveryPartner" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun cancelOwnOrder(orderId: String): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            require(orderId.isNotBlank())
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to OrderStatus.CANCELLED.name,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Admin-Only Mutations ---

    suspend fun updateOrderStatusAdmin(
        orderId: String,
        newStatus: OrderStatus,
        etaMinutes: Long,
        deliveryPartner: String
    ): Result<Unit> {
        val path = "orders/$orderId"
        return try {
            requireUserId()
            db.collection("orders").document(orderId).update(
                mapOf(
                    "status" to newStatus.name,
                    "etaMinutes" to etaMinutes.coerceIn(1L, 240L),
                    "deliveryPartner" to deliveryPartner.trim().take(80),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun saveProductWithMarginAdmin(
        existingId: String?,
        product: Product,
        costPrice: Double,
        supplierName: String,
        sku: String
    ): Result<String> {
        var path = "products"
        return try {
            requireUserId()
            require(product.name.trim().isNotEmpty()) { "Product name is required." }
            require(product.categoryId.isNotBlank()) { "Select a category." }
            require(product.price >= 0.0) { "Price cannot be negative." }
            val ref = if (existingId.isNullOrBlank()) {
                db.collection("products").document()
            } else {
                db.collection("products").document(existingId)
            }
            path = ref.path
            val safeMrp = maxOf(product.mrp, product.price)
            val safeCost = costPrice.coerceAtLeast(0.0)
            val marginPct = if (product.price > 0.0) {
                (((product.price - safeCost) / product.price) * 100.0).coerceIn(-100.0, 1000.0)
            } else {
                0.0
            }
            val batch = db.batch()
            if (existingId.isNullOrBlank()) {
                batch.set(
                    ref,
                    mapOf(
                        "name" to product.name.trim().take(100),
                        "categoryId" to product.categoryId.trim(),
                        "unit" to product.unit.trim().ifBlank { "1 unit" }.take(40),
                        "description" to product.description.trim().take(600),
                        "price" to product.price,
                        "mrp" to safeMrp,
                        "stockCount" to product.stockCount.coerceIn(0L, 100000L),
                        "inStock" to product.inStock,
                        "featured" to product.featured,
                        "vegType" to product.vegType,
                        "model3dUrl" to product.model3dUrl.trim().take(600),
                        "model3dFileName" to product.model3dFileName.trim().take(160),
                        "model3dFallbackType" to product.model3dFallbackType.ifBlank { "box" }.take(40),
                        "model3dColorHex" to product.model3dColorHex.ifBlank { "#0C831F" }.take(12),
                        "model3dSecondaryColorHex" to product.model3dSecondaryColorHex.ifBlank { "#F8CB46" }.take(12),
                        "sortOrder" to product.sortOrder.coerceIn(0L, 9999L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.update(
                    ref,
                    mapOf(
                        "name" to product.name.trim().take(100),
                        "categoryId" to product.categoryId.trim(),
                        "unit" to product.unit.trim().ifBlank { "1 unit" }.take(40),
                        "description" to product.description.trim().take(600),
                        "price" to product.price,
                        "mrp" to safeMrp,
                        "stockCount" to product.stockCount.coerceIn(0L, 100000L),
                        "inStock" to product.inStock,
                        "featured" to product.featured,
                        "vegType" to product.vegType,
                        "model3dUrl" to product.model3dUrl.trim().take(600),
                        "model3dFileName" to product.model3dFileName.trim().take(160),
                        "model3dFallbackType" to product.model3dFallbackType.ifBlank { "box" }.take(40),
                        "model3dColorHex" to product.model3dColorHex.ifBlank { "#0C831F" }.take(12),
                        "model3dSecondaryColorHex" to product.model3dSecondaryColorHex.ifBlank { "#F8CB46" }.take(12),
                        "sortOrder" to product.sortOrder.coerceIn(0L, 9999L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            val marginRef = db.collection("product_margins").document(ref.id)
            val marginExists = if (existingId.isNullOrBlank()) false else marginRef.get().await().exists()
            if (marginExists) {
                batch.update(
                    marginRef,
                    mapOf(
                        "costPrice" to safeCost,
                        "marginPercent" to marginPct,
                        "supplierName" to supplierName.trim().take(100),
                        "sku" to sku.trim().take(60),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            } else {
                batch.set(
                    marginRef,
                    mapOf(
                        "productId" to ref.id,
                        "costPrice" to safeCost,
                        "marginPercent" to marginPct,
                        "supplierName" to supplierName.trim().take(100),
                        "sku" to sku.trim().take(60),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProductAdmin(productId: String): Result<Unit> {
        val path = "products/$productId"
        return try {
            requireUserId()
            val batch = db.batch()
            batch.delete(db.collection("products").document(productId))
            batch.delete(db.collection("product_margins").document(productId))
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveBannerAdmin(existingId: String?, banner: Banner): Result<Unit> {
        var path = "banners"
        return try {
            requireUserId()
            require(banner.title.trim().isNotEmpty()) { "Banner title is required." }
            val ref = if (existingId.isNullOrBlank()) {
                db.collection("banners").document()
            } else {
                db.collection("banners").document(existingId)
            }
            path = ref.path
            if (existingId.isNullOrBlank()) {
                ref.set(
                    mapOf(
                        "title" to banner.title.trim().take(80),
                        "subtitle" to banner.subtitle.trim().ifBlank { "Delivered in 10 mins" }.take(140),
                        "badgeText" to banner.badgeText.trim().take(40),
                        "promoCode" to banner.promoCode.trim().uppercase().take(24),
                        "discountPercent" to banner.discountPercent.coerceIn(0L, 95L),
                        "categoryId" to banner.categoryId.trim().take(128),
                        "artworkKey" to banner.artworkKey.ifBlank { "fresh" }.take(40),
                        "bgColorHex" to banner.bgColorHex.ifBlank { "#0C831F" }.take(12),
                        "textColorHex" to banner.textColorHex.ifBlank { "#FFFFFF" }.take(12),
                        "active" to banner.active,
                        "sortOrder" to banner.sortOrder.coerceIn(0L, 9999L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.update(
                    mapOf(
                        "title" to banner.title.trim().take(80),
                        "subtitle" to banner.subtitle.trim().ifBlank { "Delivered in 10 mins" }.take(140),
                        "badgeText" to banner.badgeText.trim().take(40),
                        "promoCode" to banner.promoCode.trim().uppercase().take(24),
                        "discountPercent" to banner.discountPercent.coerceIn(0L, 95L),
                        "categoryId" to banner.categoryId.trim().take(128),
                        "artworkKey" to banner.artworkKey.ifBlank { "fresh" }.take(40),
                        "bgColorHex" to banner.bgColorHex.ifBlank { "#0C831F" }.take(12),
                        "textColorHex" to banner.textColorHex.ifBlank { "#FFFFFF" }.take(12),
                        "active" to banner.active,
                        "sortOrder" to banner.sortOrder.coerceIn(0L, 9999L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteBannerAdmin(bannerId: String): Result<Unit> {
        val path = "banners/$bannerId"
        return try {
            requireUserId()
            db.collection("banners").document(bannerId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveStoreConfigAdmin(config: StoreConfig): Result<Unit> {
        val path = "store_config/main"
        return try {
            requireUserId()
            val ref = db.collection("store_config").document("main")
            val exists = ref.get().await().exists()
            if (exists) {
                ref.update(
                    mapOf(
                        "storeName" to config.storeName.trim().ifBlank { "Apna Store" }.take(60),
                        "deliveryEtaMinutes" to config.deliveryEtaMinutes.coerceIn(1L, 180L),
                        "freeDeliveryThreshold" to config.freeDeliveryThreshold.coerceIn(0.0, 100000.0),
                        "deliveryFee" to config.deliveryFee.coerceIn(0.0, 5000.0),
                        "handlingFee" to config.handlingFee.coerceIn(0.0, 1000.0),
                        "storeOpen" to config.storeOpen,
                        "announcement" to config.announcement.trim().take(160),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "storeName" to config.storeName.trim().ifBlank { "Apna Store" }.take(60),
                        "deliveryEtaMinutes" to config.deliveryEtaMinutes.coerceIn(1L, 180L),
                        "freeDeliveryThreshold" to config.freeDeliveryThreshold.coerceIn(0.0, 100000.0),
                        "deliveryFee" to config.deliveryFee.coerceIn(0.0, 5000.0),
                        "handlingFee" to config.handlingFee.coerceIn(0.0, 1000.0),
                        "storeOpen" to config.storeOpen,
                        "announcement" to config.announcement.trim().take(160),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun seedStarterCatalogAdmin(): Result<Unit> =
        StarterCatalogSeeder.seed(db, auth)

    private fun <T> Flow<T>.logAndRethrow(op: OperationType, path: String): Flow<T> =
        catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            handleFirestoreError(firestoreError ?: error, op, path)
            throw error
        }
}
