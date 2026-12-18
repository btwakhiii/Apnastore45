package com.example.ui.navigation

import android.widget.Toast
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.ApnaStoreRepository
import com.example.model.UiState
import com.example.ui.admin.AdminScreen
import com.example.ui.auth.signOutUser
import com.example.ui.checkout.CheckoutScreen
import com.example.ui.components.Product3DPreviewSheet
import com.example.ui.orders.OrderTrackingScreen
import com.example.ui.store.StoreHomeScreen
import com.example.viewmodel.ApnaStoreViewModel
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.firestore.FirebaseFirestore

object Routes {
    const val HOME = "home"
    const val CHECKOUT = "checkout"
    const val ORDERS = "orders"
    const val ADMIN = "admin"
}

@Composable
fun ApnaStoreApp(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: ApnaStoreViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY])
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ApnaStoreViewModel(
                    repository = ApnaStoreRepository(db),
                    currentUserId = user.uid,
                    currentUserEmail = user.email ?: "",
                    currentUserDisplayName = user.displayName ?: "Customer",
                    isEmailVerified = user.isEmailVerified
                )
            }
        }
    )

    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val categoriesState by viewModel.categoriesState.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val bannersState by viewModel.bannersState.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val customerOrdersState by viewModel.customerOrdersState.collectAsStateWithLifecycle()
    val adminOrdersState by viewModel.adminOrdersState.collectAsStateWithLifecycle()
    val adminMargins by viewModel.adminMargins.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()

    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategoryId by viewModel.selectedCategoryId.collectAsStateWithLifecycle()
    val cartQuantities by viewModel.cartQuantities.collectAsStateWithLifecycle()
    val cartEntries by viewModel.cartEntries.collectAsStateWithLifecycle()
    val billingSummary by viewModel.billingSummary.collectAsStateWithLifecycle()
    val activeOrderCount by viewModel.activeCustomerOrderCount.collectAsStateWithLifecycle()
    val couponCode by viewModel.couponCode.collectAsStateWithLifecycle()
    val tipAmount by viewModel.tipAmount.collectAsStateWithLifecycle()
    val paymentMethod by viewModel.paymentMethod.collectAsStateWithLifecycle()
    val previewProduct by viewModel.selectedPreviewProduct.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()
    val isSubmitting by viewModel.isSubmitting.collectAsStateWithLifecycle()

    LaunchedEffect(actionMessage) {
        actionMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    val categories = (categoriesState as? UiState.Success)?.data ?: emptyList()
    val banners = (bannersState as? UiState.Success)?.data ?: emptyList()

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = Modifier.fillMaxSize()
    ) { _ ->
        NavHost(
            navController = navController,
            startDestination = Routes.HOME,
            modifier = Modifier.fillMaxSize()
        ) {
            composable(Routes.HOME) {
                StoreHomeScreen(
                    storeConfig = storeConfig,
                    categoriesState = categoriesState,
                    productsState = productsState,
                    bannersState = bannersState,
                    userProfile = userProfile,
                    userEmail = user.email ?: "",
                    searchQuery = searchQuery,
                    selectedCategoryId = selectedCategoryId,
                    cartQuantities = cartQuantities,
                    cartEntries = cartEntries,
                    billingSummary = billingSummary,
                    activeOrderCount = activeOrderCount,
                    isAdmin = isAdmin,
                    isSubmitting = isSubmitting,
                    onSearchChange = viewModel::updateSearchQuery,
                    onCategorySelected = viewModel::selectCategory,
                    onProductClick = viewModel::open3DPreview,
                    onAddClick = viewModel::addToCart,
                    onDecrementClick = viewModel::decrementCart,
                    onBannerClick = { banner ->
                        if (banner.promoCode.isNotBlank()) {
                            viewModel.updateCouponCode(banner.promoCode)
                            Toast.makeText(context, "Promo ${banner.promoCode} ready for checkout!", Toast.LENGTH_SHORT).show()
                        }
                        if (banner.categoryId.isNotBlank()) {
                            viewModel.selectCategory(banner.categoryId)
                        }
                    },
                    onViewCartClick = { navController.navigate(Routes.CHECKOUT) },
                    onOrdersClick = { navController.navigate(Routes.ORDERS) },
                    onAdminClick = { navController.navigate(Routes.ADMIN) },
                    onSaveAddress = viewModel::saveAddress,
                    onSeedCatalog = viewModel::seedStarterCatalog,
                    onSignOutClick = {
                        signOutUser(credentialManager, scope)
                    }
                )
            }

            composable(Routes.CHECKOUT) {
                CheckoutScreen(
                    entries = cartEntries,
                    summary = billingSummary,
                    storeConfig = storeConfig,
                    banners = banners,
                    userProfile = userProfile,
                    couponCode = couponCode,
                    tipAmount = tipAmount,
                    paymentMethod = paymentMethod,
                    isSubmitting = isSubmitting,
                    onBack = { navController.popBackStack() },
                    onAddClick = viewModel::addToCart,
                    onDecrementClick = viewModel::decrementCart,
                    onProductClick = viewModel::open3DPreview,
                    onCouponChange = viewModel::updateCouponCode,
                    onTipSelect = viewModel::selectTip,
                    onPaymentMethodSelect = viewModel::selectPaymentMethod,
                    onPlaceOrder = {
                        viewModel.placeOrder {
                            navController.navigate(Routes.ORDERS) {
                                popUpTo(Routes.HOME)
                            }
                        }
                    }
                )
            }

            composable(Routes.ORDERS) {
                OrderTrackingScreen(
                    ordersState = customerOrdersState,
                    onBack = { navController.popBackStack() },
                    onCancelOrder = viewModel::cancelOrder,
                    onReorder = { order ->
                        viewModel.reorderItems(order)
                        navController.navigate(Routes.CHECKOUT)
                    }
                )
            }

            composable(Routes.ADMIN) {
                AdminScreen(
                    isAdmin = isAdmin,
                    currentUserId = user.uid,
                    currentUserEmail = user.email ?: "",
                    storeConfig = storeConfig,
                    categoriesState = categoriesState,
                    productsState = productsState,
                    bannersState = bannersState,
                    ordersState = adminOrdersState,
                    margins = adminMargins,
                    onBack = { navController.popBackStack() },
                    onSeedCatalog = viewModel::seedStarterCatalog,
                    onSaveProduct = { id, prod, cost, supplier, sku ->
                        viewModel.saveProduct(id, prod, cost, supplier, sku)
                    },
                    onDeleteProduct = viewModel::deleteProduct,
                    onSaveBanner = { id, ban ->
                        viewModel.saveBanner(id, ban)
                    },
                    onToggleBanner = viewModel::toggleBannerActive,
                    onDeleteBanner = viewModel::deleteBanner,
                    onUpdateOrderStatus = viewModel::updateOrderStatus,
                    onSaveStoreConfig = viewModel::saveStoreConfig,
                    onNotify = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                )
            }
        }
    }

    // Shared Interactive 3D Product Preview Sheet
    previewProduct?.let { product ->
        val catName = categories.firstOrNull { it.id == product.categoryId }?.name ?: ""
        Product3DPreviewSheet(
            product = product,
            categoryName = catName,
            quantity = cartQuantities[product.id] ?: 0,
            etaMinutes = storeConfig.deliveryEtaMinutes,
            onDismiss = viewModel::dismiss3DPreview,
            onAddClick = { viewModel.addToCart(product) },
            onDecrementClick = { viewModel.decrementCart(product.id) }
        )
    }
}
