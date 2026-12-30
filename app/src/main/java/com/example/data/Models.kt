package com.example.data

import androidx.annotation.DrawableRes
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale

const val BOOTSTRAP_ADMIN_EMAIL = "gnanavenkatesh631@gmail.com"

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ProductCategory(val label: String) {
    ALL("All"),
    MENS("Men's"),
    WOMENS("Women's"),
    OVERSIZED("Oversized"),
    PRINTED("Printed"),
    GRAPHIC("Graphic"),
    PLAIN("Plain"),
    PREMIUM("Premium Collection"),
}

enum class SortOption(val label: String) {
    NEWEST("Newest"),
    PRICE_LOW("Price: Low to High"),
    PRICE_HIGH("Price: High to Low"),
    POPULAR("Popular"),
}

enum class OrderStatus(val code: String, val label: String) {
    PENDING("PENDING", "Pending"),
    CONFIRMED("CONFIRMED", "Confirmed"),
    PROCESSING("PROCESSING", "Processing"),
    SHIPPED("SHIPPED", "Shipped"),
    DELIVERED("DELIVERED", "Delivered"),
    CANCELLED("CANCELLED", "Cancelled");

    companion object {
        fun fromRaw(raw: String): OrderStatus =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: PENDING
    }
}

enum class PaymentMethod(val code: String, val label: String, val subtitle: String) {
    COD("COD", "Cash on Delivery", "Pay safely when your order arrives"),
    UPI("UPI", "UPI (Demo Flow)", "GPay, PhonePe, Paytm — preview confirmation"),
    CARD("CARD", "Credit / Debit Card (Demo)", "Visa, Mastercard, RuPay — preview confirmation"),
    NET_BANKING("NET_BANKING", "Net Banking (Demo)", "All major banks — preview confirmation"),
    RAZORPAY("RAZORPAY", "Razorpay Gateway (Ready)", "Server-side verification required for live charge");

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: COD
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val phone: String? = null,
    val accountStatus: String = "ACTIVE",
    val totalSpent: Double = 0.0,
    val ordersCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Product(
    @DocumentId val id: String = "",
    val name: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val discountPercent: Long = 0L,
    val category: String = "Plain",
    val sizes: List<String> = listOf("S", "M", "L", "XL", "XXL"),
    val colors: List<String> = listOf("Cream Ivory", "Espresso"),
    val stock: Long = 0L,
    val rating: Double = 4.8,
    val reviewCount: Long = 0L,
    val imageKey: String = "cream_oversized",
    val galleryKeys: List<String> = emptyList(),
    val sku: String = "",
    val fabricNote: String = "280 GSM Organic Cotton",
    val featuredFlag: Boolean = false,
    val newArrivalFlag: Boolean = false,
    val bestSellerFlag: Boolean = false,
    val activeFlag: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class CartItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val imageKey: String = "cream_oversized",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val selectedSize: String = "M",
    val selectedColor: String = "Cream Ivory",
    val quantity: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class WishlistItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val productId: String = "",
    val productName: String = "",
    val imageKey: String = "cream_oversized",
    val price: Double = 0.0,
    val originalPrice: Double = 0.0,
    val category: String = "Plain",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SavedAddress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "Home",
    val fullName: String = "",
    val phone: String = "",
    val street: String = "",
    val city: String = "",
    val state: String = "",
    val postalCode: String = "",
    val country: String = "India",
    val defaultFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class OrderItemSnapshot(
    val productId: String = "",
    val name: String = "",
    val size: String = "M",
    val color: String = "Cream Ivory",
    val qty: Long = 1L,
    val price: Double = 0.0,
    val imageKey: String = "cream_oversized",
)

@Keep
@IgnoreExtraProperties
data class Order(
    @DocumentId val id: String = "",
    val userId: String = "",
    val customerName: String = "",
    val customerEmail: String = "",
    val items: List<Map<String, Any>> = emptyList(),
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val deliveryCharge: Double = 0.0,
    val totalAmount: Double = 0.0,
    val couponCode: String? = null,
    val paymentMethod: String = "COD",
    val paymentStatus: String = "PENDING",
    val orderStatus: String = "PENDING",
    val trackingNumber: String? = null,
    val shippingName: String = "",
    val shippingPhone: String = "",
    val shippingAddress: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedItems(): List<OrderItemSnapshot> = items.map { map ->
        OrderItemSnapshot(
            productId = map["productId"] as? String ?: "",
            name = map["name"] as? String ?: "T-Shirt",
            size = map["size"] as? String ?: "M",
            color = map["color"] as? String ?: "Cream Ivory",
            qty = (map["qty"] as? Number)?.toLong() ?: 1L,
            price = (map["price"] as? Number)?.toDouble() ?: 0.0,
            imageKey = map["imageKey"] as? String ?: "cream_oversized",
        )
    }
}

@Keep
@IgnoreExtraProperties
data class Coupon(
    @DocumentId val id: String = "",
    val code: String = "",
    val discountType: String = "PERCENT",
    val discountValue: Long = 10L,
    val minPurchase: Long = 0L,
    val expiryDate: String = "2027-12-31",
    val activeFlag: Boolean = true,
    val usageLimit: Long = 500L,
    val description: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StoreConfig(
    @DocumentId val id: String = "homepage",
    val heroTitle: String = "WEAR YOUR STYLE",
    val heroSubtitle: String = "Discover Your Perfect T-Shirt",
    val promoBannerText: String = "Complimentary shipping on orders above ₹1,499",
    val announcementText: String = "THE ARCHIVE DROP — 280 GSM ORGANIC COTTON",
    val supportEmail: String = "concierge@thetshirttreasure.com",
    val supportPhone: String = "+91 98765 43210",
    val storeAddress: String = "100 Feet Road, Indiranagar, Bengaluru 560038",
    val freeShippingThreshold: Long = 1499L,
    val deliveryFee: Long = 99L,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ProductReview(
    @DocumentId val id: String = "",
    val productId: String = "",
    val userId: String = "",
    val authorName: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Testimonial(
    val name: String,
    val city: String,
    val quote: String,
    val rating: Int,
)

data class ShopFilterState(
    val query: String = "",
    val category: ProductCategory = ProductCategory.ALL,
    val selectedSizes: Set<String> = emptySet(),
    val selectedColors: Set<String> = emptySet(),
    val maxPrice: Float = 5000f,
    val sortOption: SortOption = SortOption.NEWEST,
)

fun formatInr(amount: Double): String {
    val formatter = NumberFormat.getCurrencyInstance(Locale("en", "IN"))
    formatter.maximumFractionDigits = 0
    return formatter.format(amount)
}

fun formatTimestamp(timestamp: Timestamp?): String {
    val date = (timestamp ?: Timestamp.now()).toDate()
    return SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(date)
}

@DrawableRes
fun resolveProductDrawable(imageKey: String): Int = when (imageKey.lowercase(Locale.ROOT)) {
    "cream_oversized", "cream", "ivory" -> R.drawable.img_tee_cream_oversized
    "espresso_heavy", "espresso", "brown" -> R.drawable.img_tee_espresso_heavy
    "obsidian_graphic", "black", "obsidian", "graphic" -> R.drawable.img_tee_obsidian_graphic
    "collection_banner", "flatlay", "folded" -> R.drawable.img_collection_banner
    "hero_editorial", "hero" -> R.drawable.img_hero_editorial
    else -> R.drawable.img_tee_cream_oversized
}

fun resolveImageModel(imageKey: String): Any =
    if (imageKey.startsWith("content://") || imageKey.startsWith("http://") || imageKey.startsWith("https://")) {
        imageKey
    } else {
        resolveProductDrawable(imageKey)
    }

val STUDIO_IMAGE_KEYS = listOf(
    "cream_oversized" to "Cream Oversized",
    "espresso_heavy" to "Espresso Classic",
    "obsidian_graphic" to "Obsidian Graphic",
    "collection_banner" to "Atelier Stack",
    "hero_editorial" to "Campaign Look",
)

val ALL_SIZES = listOf("S", "M", "L", "XL", "XXL")

val COLOR_SWATCH_MAP = mapOf(
    "Cream Ivory" to 0xFFF2E8D8,
    "Espresso" to 0xFF3A281E,
    "Obsidian Black" to 0xFF1A1715,
    "Warm Sand" to 0xFFCDB99E,
    "Taupe" to 0xFF8C7A6B,
    "Cognac" to 0xFF8C6239,
    "Alabaster" to 0xFFFAF7F2,
    "Charcoal" to 0xFF3D3B38,
)
