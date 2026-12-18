package com.example.model

import kotlin.math.roundToInt

data class CartEntry(
    val product: Product,
    val quantity: Int
)

data class BillingSummary(
    val itemCount: Int,
    val mrpTotal: Double,
    val subtotal: Double,
    val couponDiscount: Double,
    val appliedCoupon: String,
    val deliveryFee: Double,
    val handlingFee: Double,
    val tipAmount: Double,
    val grandTotal: Double,
    val totalSavings: Double,
    val freeDeliveryRemaining: Double
) {
    companion object {
        fun calculate(
            entries: List<CartEntry>,
            config: StoreConfig,
            banners: List<Banner>,
            couponCodeInput: String,
            tipAmount: Double
        ): BillingSummary {
            val itemCount = entries.sumOf { it.quantity }
            val mrpTotal = entries.sumOf { maxOf(it.product.mrp, it.product.price) * it.quantity }
            val subtotal = entries.sumOf { it.product.price * it.quantity }
            val normalizedCode = couponCodeInput.trim().uppercase()
            val matchedBanner = banners.firstOrNull {
                it.active && it.promoCode.trim().uppercase() == normalizedCode && it.discountPercent > 0L && normalizedCode.isNotEmpty()
            }
            val couponDiscount = if (matchedBanner != null && subtotal > 0.0) {
                ((subtotal * matchedBanner.discountPercent) / 100.0).coerceAtMost(150.0).roundToInt().toDouble()
            } else {
                0.0
            }
            val freeThreshold = config.freeDeliveryThreshold
            val remaining = (freeThreshold - subtotal).coerceAtLeast(0.0)
            val deliveryFee = if (subtotal == 0.0 || subtotal >= freeThreshold) 0.0 else config.deliveryFee
            val handlingFee = if (subtotal == 0.0) 0.0 else config.handlingFee
            val grandTotal = (subtotal - couponDiscount + deliveryFee + handlingFee + tipAmount).coerceAtLeast(0.0)
            val mrpSavings = (mrpTotal - subtotal).coerceAtLeast(0.0)
            val deliverySavings = if (subtotal >= freeThreshold && subtotal > 0.0) config.deliveryFee else 0.0
            return BillingSummary(
                itemCount = itemCount,
                mrpTotal = mrpTotal,
                subtotal = subtotal,
                couponDiscount = couponDiscount,
                appliedCoupon = if (matchedBanner != null) normalizedCode else "",
                deliveryFee = deliveryFee,
                handlingFee = handlingFee,
                tipAmount = tipAmount,
                grandTotal = grandTotal,
                totalSavings = mrpSavings + couponDiscount + deliverySavings,
                freeDeliveryRemaining = remaining
            )
        }
    }
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

const val OWNER_EMAIL = "aakash525ab@gmail.com"

fun formatRupees(amount: Double): String {
    val rounded = amount.roundToInt()
    return "₹$rounded"
}
