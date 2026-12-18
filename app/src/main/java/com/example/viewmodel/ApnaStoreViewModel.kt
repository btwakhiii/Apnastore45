package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ApnaStoreRepository
import com.example.model.Banner
import com.example.model.BillingSummary
import com.example.model.CartEntry
import com.example.model.Category
import com.example.model.OWNER_EMAIL
import com.example.model.Order
import com.example.model.OrderLineItem
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.Product
import com.example.model.ProductMargin
import com.example.model.StoreConfig
import com.example.model.UiState
import com.example.model.UserProfile
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ApnaStoreViewModel(
    private val repository: ApnaStoreRepository,
    val currentUserId: String,
    val currentUserEmail: String,
    val currentUserDisplayName: String,
    val isEmailVerified: Boolean
) : ViewModel() {

    private val _hasAdminDoc = MutableStateFlow(false)

    val isAdmin: StateFlow<Boolean> = _hasAdminDoc
        .map { hasDoc ->
            hasDoc || (isEmailVerified && currentUserEmail.equals(OWNER_EMAIL, ignoreCase = true))
        }
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            isEmailVerified && currentUserEmail.equals(OWNER_EMAIL, ignoreCase = true)
        )

    init {
        viewModelScope.launch {
            _hasAdminDoc.value = repository.checkAdminDocumentExists(currentUserId)
        }
    }

    // --- Real-time Firestore StateFlows with Two-Tier Unwrapping ---

    val storeConfig: StateFlow<StoreConfig> = repository.observeStoreConfig()
        .catch { error -> unwrapOrRethrow(error, "storeConfig") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), StoreConfig())

    val categoriesState: StateFlow<UiState<List<Category>>> =
        repository.observeCategories().asUiState("categories")

    val productsState: StateFlow<UiState<List<Product>>> =
        repository.observeProducts().asUiState("products")

    val bannersState: StateFlow<UiState<List<Banner>>> =
        repository.observeBanners().asUiState("banners")

    val userProfile: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error -> unwrapOrRethrow(error, "userProfile") }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val customerOrdersState: StateFlow<UiState<List<Order>>> =
        repository.observeCustomerOrders(currentUserId).asUiState("customerOrders")

    // Admin-only streams gated behind isAdmin
    val adminOrdersState: StateFlow<UiState<List<Order>>> = isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeAllOrdersForAdmin().asUiStateFlow("adminOrders")
            else flowOf(UiState.Success(emptyList()))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val adminMargins: StateFlow<Map<String, ProductMargin>> = isAdmin
        .flatMapLatest { admin ->
            if (admin) repository.observeProductMarginsForAdmin()
                .catch { error -> unwrapOrRethrow(error, "adminMargins") }
            else flowOf(emptyMap())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyMap())

    // --- Local UI & Cart State ---

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedCategoryId = MutableStateFlow("ALL")
    val selectedCategoryId: StateFlow<String> = _selectedCategoryId.asStateFlow()

    private val _cartQuantities = MutableStateFlow<Map<String, Int>>(emptyMap())
    val cartQuantities: StateFlow<Map<String, Int>> = _cartQuantities.asStateFlow()

    private val _couponCode = MutableStateFlow("")
    val couponCode: StateFlow<String> = _couponCode.asStateFlow()

    private val _tipAmount = MutableStateFlow(0.0)
    val tipAmount: StateFlow<Double> = _tipAmount.asStateFlow()

    private val _paymentMethod = MutableStateFlow(PaymentMethod.COD)
    val paymentMethod: StateFlow<PaymentMethod> = _paymentMethod.asStateFlow()

    private val _selectedPreviewProduct = MutableStateFlow<Product?>(null)
    val selectedPreviewProduct: StateFlow<Product?> = _selectedPreviewProduct.asStateFlow()

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    val cartEntries: StateFlow<List<CartEntry>> = combine(
        productsState,
        _cartQuantities
    ) { state, qtyMap ->
        val products = (state as? UiState.Success)?.data ?: return@combine emptyList()
        qtyMap.entries.mapNotNull { (prodId, qty) ->
            if (qty <= 0) null
            else products.firstOrNull { it.id == prodId }?.let { CartEntry(it, qty) }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val billingSummary: StateFlow<BillingSummary> = combine(
        cartEntries,
        storeConfig,
        bannersState,
        _couponCode,
        _tipAmount
    ) { entries, config, banState, coupon, tip ->
        val banners = (banState as? UiState.Success)?.data ?: emptyList()
        BillingSummary.calculate(entries, config, banners, coupon, tip)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        BillingSummary.calculate(emptyList(), StoreConfig(), emptyList(), "", 0.0)
    )

    val activeCustomerOrderCount: StateFlow<Int> = customerOrdersState
        .map { state ->
            val list = (state as? UiState.Success)?.data ?: return@map 0
            list.count { it.resolvedStatus != OrderStatus.DELIVERED && it.resolvedStatus != OrderStatus.CANCELLED }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0)

    // --- UI Actions ---

    fun updateSearchQuery(query: String) { _searchQuery.value = query }
    fun selectCategory(categoryId: String) { _selectedCategoryId.value = categoryId }
    fun updateCouponCode(code: String) { _couponCode.value = code.uppercase().take(24) }
    fun selectTip(amount: Double) { _tipAmount.value = amount }
    fun selectPaymentMethod(method: PaymentMethod) { _paymentMethod.value = method }
    fun open3DPreview(product: Product) { _selectedPreviewProduct.value = product }
    fun dismiss3DPreview() { _selectedPreviewProduct.value = null }
    fun clearMessage() { _actionMessage.value = null }

    fun addToCart(product: Product) {
        if (!product.inStock) {
            _actionMessage.value = "${product.name} is currently out of stock"
            return
        }
        val current = _cartQuantities.value
        val nextQty = (current[product.id] ?: 0) + 1
        if (nextQty > product.stockCount.coerceAtLeast(1L)) {
            _actionMessage.value = "Only ${product.stockCount} left in stock"
            return
        }
        _cartQuantities.value = current + (product.id to nextQty)
    }

    fun decrementCart(productId: String) {
        val current = _cartQuantities.value
        val qty = current[productId] ?: return
        _cartQuantities.value = if (qty <= 1) current - productId else current + (productId to (qty - 1))
    }

    fun reorderItems(order: Order) {
        val next = _cartQuantities.value.toMutableMap()
        order.items.forEach { line ->
            next[line.productId] = (next[line.productId] ?: 0) + line.quantity.toInt().coerceAtLeast(1)
        }
        _cartQuantities.value = next
        _actionMessage.value = "Added items from ${order.orderNumber} to cart"
    }

    fun saveAddress(label: String, addressLine: String, landmark: String, phone: String) {
        if (addressLine.trim().length < 5) {
            _actionMessage.value = "Please enter a complete delivery address"
            return
        }
        viewModelScope.launch {
            val result = repository.upsertUserProfile(
                displayName = userProfile.value?.displayName?.ifBlank { currentUserDisplayName } ?: currentUserDisplayName,
                email = currentUserEmail,
                phone = phone,
                addressLabel = label,
                addressLine = addressLine,
                landmark = landmark
            )
            _actionMessage.value = result.fold(
                onSuccess = { "Delivery address saved" },
                onFailure = { it.localizedMessage ?: "Failed to save address" }
            )
        }
    }

    fun placeOrder(onSuccess: (String) -> Unit) {
        val entries = cartEntries.value
        val summary = billingSummary.value
        val profile = userProfile.value
        val address = profile?.addressLine?.takeIf { it.isNotBlank() }
            ?: "42, Indiranagar 100ft Road, Bengaluru"
        val label = profile?.addressLabel?.takeIf { it.isNotBlank() } ?: "Home"
        if (entries.isEmpty()) {
            _actionMessage.value = "Your cart is empty"
            return
        }
        viewModelScope.launch {
            _isSubmitting.value = true
            val lineItems = entries.map { entry ->
                OrderLineItem(
                    productId = entry.product.id,
                    name = entry.product.name,
                    unit = entry.product.unit,
                    price = entry.product.price,
                    mrp = maxOf(entry.product.mrp, entry.product.price),
                    quantity = entry.quantity.toLong(),
                    model3dFallbackType = entry.product.model3dFallbackType,
                    model3dColorHex = entry.product.model3dColorHex
                )
            }
            val result = repository.placeOrder(
                customerName = profile?.displayName?.ifBlank { currentUserDisplayName } ?: currentUserDisplayName.ifBlank { "Customer" },
                customerEmail = currentUserEmail,
                items = lineItems,
                subtotal = summary.subtotal,
                discountAmount = summary.couponDiscount,
                couponCode = summary.appliedCoupon,
                deliveryFee = summary.deliveryFee,
                handlingFee = summary.handlingFee,
                tipAmount = summary.tipAmount,
                grandTotal = summary.grandTotal,
                deliveryAddress = address,
                addressLabel = label,
                paymentMethod = _paymentMethod.value,
                etaMinutes = storeConfig.value.deliveryEtaMinutes
            )
            _isSubmitting.value = false
            result.fold(
                onSuccess = { orderId ->
                    _cartQuantities.value = emptyMap()
                    _couponCode.value = ""
                    _tipAmount.value = 0.0
                    _actionMessage.value = "Order placed! Tracking live updates."
                    onSuccess(orderId)
                },
                onFailure = {
                    _actionMessage.value = it.localizedMessage ?: "Failed to place order"
                }
            )
        }
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            val result = repository.cancelOwnOrder(orderId)
            _actionMessage.value = result.fold(
                onSuccess = { "Order cancelled" },
                onFailure = { it.localizedMessage ?: "Could not cancel order" }
            )
        }
    }

    // --- Admin Actions ---

    fun seedStarterCatalog() {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.seedStarterCatalogAdmin()
            _isSubmitting.value = false
            _actionMessage.value = result.fold(
                onSuccess = { "Starter catalog loaded (21 products, 7 categories, 3 banners)" },
                onFailure = { it.localizedMessage ?: "Could not seed catalog" }
            )
        }
    }

    fun saveProduct(
        existingId: String?,
        product: Product,
        costPrice: Double,
        supplierName: String,
        sku: String,
        onDone: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.saveProductWithMarginAdmin(existingId, product, costPrice, supplierName, sku)
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _actionMessage.value = if (existingId.isNullOrBlank()) "Product added" else "Product updated"
                    onDone()
                },
                onFailure = { _actionMessage.value = it.localizedMessage ?: "Failed to save product" }
            )
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            val result = repository.deleteProductAdmin(productId)
            _actionMessage.value = result.fold(
                onSuccess = { "Product removed" },
                onFailure = { it.localizedMessage ?: "Failed to delete product" }
            )
        }
    }

    fun saveBanner(existingId: String?, banner: Banner, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _isSubmitting.value = true
            val result = repository.saveBannerAdmin(existingId, banner)
            _isSubmitting.value = false
            result.fold(
                onSuccess = {
                    _actionMessage.value = if (existingId.isNullOrBlank()) "Banner created" else "Banner updated"
                    onDone()
                },
                onFailure = { _actionMessage.value = it.localizedMessage ?: "Failed to save banner" }
            )
        }
    }

    fun toggleBannerActive(banner: Banner) {
        saveBanner(banner.id, banner.copy(active = !banner.active))
    }

    fun deleteBanner(bannerId: String) {
        viewModelScope.launch {
            val result = repository.deleteBannerAdmin(bannerId)
            _actionMessage.value = result.fold(
                onSuccess = { "Banner deleted" },
                onFailure = { it.localizedMessage ?: "Failed to delete banner" }
            )
        }
    }

    fun updateOrderStatus(orderId: String, status: OrderStatus, etaMinutes: Long, partner: String) {
        viewModelScope.launch {
            val result = repository.updateOrderStatusAdmin(orderId, status, etaMinutes, partner)
            _actionMessage.value = result.fold(
                onSuccess = { "Order marked ${status.label}" },
                onFailure = { it.localizedMessage ?: "Failed to update order status" }
            )
        }
    }

    fun saveStoreConfig(config: StoreConfig) {
        viewModelScope.launch {
            val result = repository.saveStoreConfigAdmin(config)
            _actionMessage.value = result.fold(
                onSuccess = { "Store settings updated" },
                onFailure = { it.localizedMessage ?: "Failed to update store settings" }
            )
        }
    }

    private fun <T> Flow<T>.asUiState(label: String): StateFlow<UiState<T>> =
        asUiStateFlow(label).stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    private fun <T> Flow<T>.asUiStateFlow(label: String): Flow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Unable to load $label"))
            }

    private fun unwrapOrRethrow(error: Throwable, label: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        Log.w(TAG, "Stream error on $label", firestoreError ?: error)
    }

    private companion object {
        const val TAG = "ApnaStoreVM"
        const val STOP_TIMEOUT_MS = 5000L
    }
}
