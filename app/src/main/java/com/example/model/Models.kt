package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class VegType(val label: String) {
    VEG("Veg"),
    NON_VEG("Non-Veg"),
    NONE("General");

    companion object {
        fun fromRaw(raw: String?): VegType =
            entries.firstOrNull { it.name == raw } ?: NONE
    }
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
    PLACED("Order Placed", 0),
    PACKED("Packing Order", 1),
    OUT_FOR_DELIVERY("Out for Delivery", 2),
    DELIVERED("Delivered", 3),
    CANCELLED("Cancelled", -1);

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: PLACED
    }
}

enum class PaymentMethod(val label: String, val subtitle: String) {
    COD("Cash on Delivery", "Pay cash to rider at doorstep"),
    UPI_ON_DELIVERY("UPI on Delivery", "Scan rider QR upon arrival"),
    CARD_ON_DELIVERY("Card on Delivery", "Tap or swipe card at doorstep");

    companion object {
        fun fromRaw(raw: String?): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: COD
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val phone: String = "",
    val addressLabel: String = "Home",
    val addressLine: String = "42, Indiranagar 100ft Road, Bengaluru",
    val landmark: String = "Near Metro Station",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class StoreConfig(
    @DocumentId val id: String = "main",
    val storeName: String = "Apna Store",
    val deliveryEtaMinutes: Long = 10L,
    val freeDeliveryThreshold: Double = 199.0,
    val deliveryFee: Double = 25.0,
    val handlingFee: Double = 5.0,
    val storeOpen: Boolean = true,
    val announcement: String = "Free delivery on orders above ₹199",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Category(
    @DocumentId val id: String = "",
    val name: String = "",
    val shortName: String = "",
    val iconKey: String = "eco",
    val tintHex: String = "#E8F5E9",
    val sortOrder: Long = 0L,
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val categoryId: String = "",
    val unit: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val mrp: Double = 0.0,
    val stockCount: Long = 0L,
    val inStock: Boolean = true,
    val featured: Boolean = false,
    val vegType: String = VegType.VEG.name,
    val model3dUrl: String = "",
    val model3dFileName: String = "",
    val model3dFallbackType: String = "box",
    val model3dColorHex: String = "#0C831F",
    val model3dSecondaryColorHex: String = "#F8CB46",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val discountPercent: Int
        get() = if (mrp > price && mrp > 0.0) (((mrp - price) / mrp) * 100.0).toInt() else 0

    val resolvedVegType: VegType
        get() = VegType.fromRaw(vegType)
}

@Keep
@IgnoreExtraProperties
data class ProductMargin(
    @DocumentId val id: String = "",
    val productId: String = "",
    val costPrice: Double = 0.0,
    val marginPercent: Double = 0.0,
    val supplierName: String = "",
    val sku: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Banner(
    @DocumentId val id: String = "",
    val title: String = "",
    val subtitle: String = "",
    val badgeText: String = "",
    val promoCode: String = "",
    val discountPercent: Long = 0L,
    val categoryId: String = "",
    val artworkKey: String = "fresh",
    val bgColorHex: String = "#0C831F",
    val textColorHex: String = "#FFFFFF",
    val active: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class OrderLineItem(
    val productId: String = "",
    val name: String = "",
    val unit: String = "",
    val price: Double = 0.0,
    val mrp: Double = 0.0,
    val quantity: Long = 1L,
    val model3dFallbackType: String = "box",
    val model3dColorHex: String = "#0C831F"
) {
    fun toMap(): Map<String, Any> = mapOf(
        "productId" to productId,
        "name" to name,
        "unit" to unit,
        "price" to price,
        "mrp" to mrp,
        "quantity" to quantity,
        "model3dFallbackType" to model3dFallbackType,
        "model3dColorHex" to model3dColorHex
    )
}

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val orderNumber: String = "",
    val status: String = OrderStatus.PLACED.name,
    val items: List<OrderLineItem> = emptyList(),
    val itemCount: Long = 0L,
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val couponCode: String = "",
    val deliveryFee: Double = 0.0,
    val handlingFee: Double = 0.0,
    val tipAmount: Double = 0.0,
    val grandTotal: Double = 0.0,
    val deliveryAddress: String = "",
    val addressLabel: String = "Home",
    val paymentMethod: String = PaymentMethod.COD.name,
    val etaMinutes: Long = 10L,
    val deliveryPartner: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val resolvedStatus: OrderStatus
        get() = OrderStatus.fromRaw(status)

    val resolvedPaymentMethod: PaymentMethod
        get() = PaymentMethod.fromRaw(paymentMethod)
}
