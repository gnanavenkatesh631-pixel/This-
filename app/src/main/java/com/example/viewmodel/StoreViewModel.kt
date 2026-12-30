package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.BOOTSTRAP_ADMIN_EMAIL
import com.example.data.CartItem
import com.example.data.CatalogDefaults
import com.example.data.Coupon
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.PaymentMethod
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.ProductReview
import com.example.data.SavedAddress
import com.example.data.ShopFilterState
import com.example.data.SortOption
import com.example.data.StoreConfig
import com.example.data.StoreRepository
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WishlistItem
import com.example.data.friendlyFirestoreMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class CartTotals(
    val subtotal: Double = 0.0,
    val discountAmount: Double = 0.0,
    val deliveryCharge: Double = 0.0,
    val totalAmount: Double = 0.0,
    val appliedCoupon: Coupon? = null,
    val itemCount: Int = 0,
)

@OptIn(ExperimentalCoroutinesApi::class)
class StoreViewModel(
    private val repository: StoreRepository,
    val currentUserId: String,
    val userEmail: String,
    val userDisplayName: String,
    val userPhotoUrl: String?,
    val emailVerified: Boolean,
) : ViewModel() {

    private val _isAdmin = MutableStateFlow(
        emailVerified && userEmail.equals(BOOTSTRAP_ADMIN_EMAIL, ignoreCase = true)
    )
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    private val _filterState = MutableStateFlow(ShopFilterState())
    val filterState: StateFlow<ShopFilterState> = _filterState.asStateFlow()

    private val _appliedCouponCode = MutableStateFlow<String?>(null)
    val appliedCouponCode: StateFlow<String?> = _appliedCouponCode.asStateFlow()

    private val _lastPlacedOrderId = MutableStateFlow<String?>(null)
    val lastPlacedOrderId: StateFlow<String?> = _lastPlacedOrderId.asStateFlow()

    private val _selectedProductId = MutableStateFlow<String?>(null)
    val selectedProductId: StateFlow<String?> = _selectedProductId.asStateFlow()

    private val _busyFlag = MutableStateFlow(false)
    val busyFlag: StateFlow<Boolean> = _busyFlag.asStateFlow()

    private val _newsletterSubscribed = MutableStateFlow(false)
    val newsletterSubscribed: StateFlow<Boolean> = _newsletterSubscribed.asStateFlow()

    private fun <T> Flow<T>.toSafeUiState(tag: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val fsErr = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (fsErr == null && error is CancellationException) throw error
                val root = fsErr ?: error
                Log.w(TAG, "Stream error [$tag]", root)
                emit(UiState.Error(friendlyFirestoreMessage(root)))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5000L),
                initialValue = UiState.Loading
            )

    val userProfile: StateFlow<UserProfile?> =
        repository.observeUserProfile(currentUserId)
            .catch { e ->
                if (e is CancellationException &&
                    generateSequence<Throwable>(e) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw e
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val storeConfig: StateFlow<StoreConfig> =
        repository.observeStoreConfig(currentUserId)
            .catch { e ->
                if (e is CancellationException &&
                    generateSequence<Throwable>(e) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw e
                emit(CatalogDefaults.defaultConfig)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CatalogDefaults.defaultConfig)

    val productsState: StateFlow<UiState<List<Product>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllProductsForAdmin(currentUserId)
            else repository.observeActiveProducts(currentUserId)
        }.map { list ->
            // Show curated preview catalog cleanly while Firestore is completely unseeded
            if (list.isEmpty()) CatalogDefaults.starterProducts else list
        }.toSafeUiState("products")

    val isUsingSeedPreview: StateFlow<Boolean> =
        isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllProductsForAdmin(currentUserId)
            else repository.observeActiveProducts(currentUserId)
        }.map { it.isEmpty() }
            .catch { e ->
                if (e is CancellationException &&
                    generateSequence<Throwable>(e) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw e
                emit(true)
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val activeProducts: StateFlow<List<Product>> =
        productsState.map { state ->
            when (state) {
                is UiState.Success -> state.data.filter { it.activeFlag }
                else -> CatalogDefaults.starterProducts
            }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CatalogDefaults.starterProducts)

    val filteredProducts: StateFlow<List<Product>> = combine(activeProducts, filterState) { products, filter ->
        val q = filter.query.trim().lowercase()
        val matched = products.filter { p ->
            val matchQuery = q.isEmpty() ||
                p.name.lowercase().contains(q) ||
                p.category.lowercase().contains(q) ||
                p.description.lowercase().contains(q) ||
                p.colors.any { it.lowercase().contains(q) }
            val matchCat = filter.category == ProductCategory.ALL ||
                p.category.equals(filter.category.label, ignoreCase = true) ||
                (filter.category == ProductCategory.PREMIUM && p.category.contains("Premium", ignoreCase = true))
            val matchSize = filter.selectedSizes.isEmpty() ||
                p.sizes.any { it in filter.selectedSizes }
            val matchColor = filter.selectedColors.isEmpty() ||
                p.colors.any { it in filter.selectedColors }
            val matchPrice = p.price <= filter.maxPrice
            matchQuery && matchCat && matchSize && matchColor && matchPrice
        }
        when (filter.sortOption) {
            SortOption.NEWEST -> matched.sortedWith(compareByDescending<Product> { it.newArrivalFlag }.thenByDescending { it.createdAt?.seconds ?: 0L })
            SortOption.PRICE_LOW -> matched.sortedBy { it.price }
            SortOption.PRICE_HIGH -> matched.sortedByDescending { it.price }
            SortOption.POPULAR -> matched.sortedByDescending { it.reviewCount }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CatalogDefaults.starterProducts)

    val cartItems: StateFlow<List<CartItem>> =
        repository.observeCart(currentUserId)
            .catch { e ->
                if (e is CancellationException &&
                    generateSequence<Throwable>(e) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw e
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val wishlistItems: StateFlow<List<WishlistItem>> =
        repository.observeWishlist(currentUserId)
            .catch { e ->
                if (e is CancellationException &&
                    generateSequence<Throwable>(e) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw e
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val savedAddresses: StateFlow<List<SavedAddress>> =
        repository.observeAddresses(currentUserId)
            .catch { e ->
                if (e is CancellationException &&
                    generateSequence<Throwable>(e) { it.cause }.none { it is FirebaseFirestoreException }
                ) throw e
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val customerOrders: StateFlow<UiState<List<Order>>> =
        repository.observeCustomerOrders(currentUserId).toSafeUiState("customerOrders")

    val availableCoupons: StateFlow<List<Coupon>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllCouponsForAdmin(currentUserId)
            else repository.observeActiveCoupons(currentUserId)
        }.map { list ->
            if (list.isEmpty()) CatalogDefaults.starterCoupons else list
        }.catch { e ->
            if (e is CancellationException &&
                generateSequence<Throwable>(e) { it.cause }.none { it is FirebaseFirestoreException }
            ) throw e
            emit(CatalogDefaults.starterCoupons)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CatalogDefaults.starterCoupons)

    val adminOrders: StateFlow<UiState<List<Order>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllOrdersForAdmin(currentUserId)
            else flowOf(emptyList())
        }.toSafeUiState("adminOrders")

    val adminCustomers: StateFlow<UiState<List<UserProfile>>> =
        isAdmin.flatMapLatest { admin ->
            if (admin) repository.observeAllCustomersForAdmin(currentUserId)
            else flowOf(emptyList())
        }.toSafeUiState("adminCustomers")

    val productReviews: StateFlow<List<ProductReview>> =
        selectedProductId.flatMapLatest { prodId ->
            if (prodId.isNullOrBlank()) flowOf(emptyList())
            else repository.observeReviewsForProduct(prodId, currentUserId)
        }.catch { e ->
            if (e is CancellationException &&
                generateSequence<Throwable>(e) { it.cause }.none { it is FirebaseFirestoreException }
            ) throw e
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val cartTotals: StateFlow<CartTotals> = combine(
        cartItems,
        availableCoupons,
        appliedCouponCode,
        storeConfig
    ) { items, coupons, code, config ->
        val subtotal = items.sumOf { it.price * it.quantity }
        val itemCount = items.sumOf { it.quantity.toInt() }
        val coupon = if (!code.isNullOrBlank()) {
            coupons.firstOrNull { it.activeFlag && it.code.equals(code.trim(), ignoreCase = true) }
        } else null
        val eligibleCoupon = coupon?.takeIf { subtotal >= it.minPurchase }
        val discount = when (eligibleCoupon?.discountType) {
            "PERCENT" -> (subtotal * eligibleCoupon.discountValue / 100.0).coerceAtMost(subtotal)
            "FIXED" -> eligibleCoupon.discountValue.toDouble().coerceAtMost(subtotal)
            else -> 0.0
        }
        val afterDiscount = (subtotal - discount).coerceAtLeast(0.0)
        val delivery = when {
            items.isEmpty() -> 0.0
            afterDiscount >= config.freeShippingThreshold -> 0.0
            else -> config.deliveryFee.toDouble()
        }
        CartTotals(
            subtotal = subtotal,
            discountAmount = discount,
            deliveryCharge = delivery,
            totalAmount = afterDiscount + delivery,
            appliedCoupon = eligibleCoupon,
            itemCount = itemCount,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), CartTotals())

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId, userDisplayName, userEmail, userPhotoUrl)
            if (!_isAdmin.value) {
                val hasDoc = repository.checkAdminDocument(currentUserId)
                if (hasDoc) _isAdmin.value = true
            }
            // Automatically seed starter luxury catalog when authorized Admin enters an empty store
            if (_isAdmin.value) {
                repository.seedStarterCatalog()
            }
        }
    }

    fun selectProduct(productId: String?) {
        _selectedProductId.value = productId
    }

    fun updateFilter(transform: (ShopFilterState) -> ShopFilterState) {
        _filterState.value = transform(_filterState.value)
    }

    fun selectCategoryAndBrowse(category: ProductCategory) {
        _filterState.value = _filterState.value.copy(category = category)
    }

    fun clearFilters() {
        _filterState.value = ShopFilterState()
    }

    fun addToCart(product: Product, size: String, color: String, qty: Long = 1L) {
        viewModelScope.launch {
            val res = repository.addToCart(product, size, color, qty)
            res.onSuccess {
                _messages.tryEmit("Added ${product.name} ($size) to your bag")
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    fun updateCartQuantity(itemId: String, qty: Long) {
        viewModelScope.launch {
            repository.updateCartQuantity(itemId, qty).onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    fun removeCartItem(itemId: String) {
        viewModelScope.launch {
            repository.removeCartItem(itemId).onSuccess {
                _messages.tryEmit("Item removed from bag")
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    fun toggleWishlist(product: Product) {
        val saved = wishlistItems.value.any { it.productId == product.id }
        viewModelScope.launch {
            repository.toggleWishlist(product, saved).onSuccess {
                _messages.tryEmit(if (saved) "Removed from wishlist" else "Saved to wishlist")
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    fun applyCoupon(code: String) {
        val trimmed = code.trim().uppercase()
        if (trimmed.isEmpty()) {
            _appliedCouponCode.value = null
            return
        }
        val match = availableCoupons.value.firstOrNull {
            it.activeFlag && it.code.equals(trimmed, ignoreCase = true)
        }
        if (match == null) {
            _messages.tryEmit("Coupon '$trimmed' is invalid or inactive.")
            return
        }
        val subtotal = cartTotals.value.subtotal
        if (subtotal < match.minPurchase) {
            _messages.tryEmit("Add ₹${(match.minPurchase - subtotal).toInt()} more to unlock ${match.code}.")
            return
        }
        _appliedCouponCode.value = match.code
        _messages.tryEmit("Coupon ${match.code} applied!")
    }

    fun removeCoupon() {
        _appliedCouponCode.value = null
        _messages.tryEmit("Coupon removed")
    }

    fun placeOrder(
        paymentMethod: PaymentMethod,
        shippingName: String,
        shippingPhone: String,
        shippingAddress: String,
        onSuccess: (String) -> Unit,
    ) {
        val items = cartItems.value
        val totals = cartTotals.value
        if (items.isEmpty()) {
            _messages.tryEmit("Your bag is empty.")
            return
        }
        viewModelScope.launch {
            _busyFlag.value = true
            val res = repository.placeOrder(
                customerName = userProfile.value?.displayName ?: userDisplayName,
                customerEmail = userEmail,
                cartItems = items,
                subtotal = totals.subtotal,
                discountAmount = totals.discountAmount,
                deliveryCharge = totals.deliveryCharge,
                totalAmount = totals.totalAmount,
                couponCode = totals.appliedCoupon?.code,
                paymentMethod = paymentMethod,
                shippingName = shippingName,
                shippingPhone = shippingPhone,
                shippingAddress = shippingAddress,
            )
            _busyFlag.value = false
            res.onSuccess { orderId ->
                _appliedCouponCode.value = null
                _lastPlacedOrderId.value = orderId
                _messages.tryEmit("Order $orderId confirmed!")
                onSuccess(orderId)
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    fun clearLastOrderId() {
        _lastPlacedOrderId.value = null
    }

    fun cancelOrder(orderId: String) {
        viewModelScope.launch {
            repository.cancelOrderByCustomer(orderId).onSuccess {
                _messages.tryEmit("Order cancelled")
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    fun saveAddress(address: SavedAddress, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveAddress(address).onSuccess {
                _messages.tryEmit("Address saved")
                onDone()
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            repository.deleteAddress(addressId).onSuccess {
                _messages.tryEmit("Address removed")
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    fun updateProfile(displayName: String, phone: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.updateUserProfile(currentUserId, displayName, phone).onSuccess {
                _messages.tryEmit("Profile updated")
                onDone()
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    fun addReview(productId: String, rating: Long, comment: String, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            val author = userProfile.value?.displayName ?: userDisplayName.ifBlank { "Verified Buyer" }
            repository.addReview(productId, author, rating, comment).onSuccess {
                _messages.tryEmit("Thank you for your review!")
                onDone()
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    fun subscribeNewsletter(email: String) {
        viewModelScope.launch {
            repository.subscribeNewsletter(email).onSuccess {
                _newsletterSubscribed.value = true
                _messages.tryEmit("Welcome to The Tshirt Treasure Circle.")
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    // --- Admin Actions ---
    fun seedStarterCatalog() {
        viewModelScope.launch {
            _busyFlag.value = true
            repository.seedStarterCatalog().onSuccess {
                _messages.tryEmit("Luxury starter catalog published to Firestore!")
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
            _busyFlag.value = false
        }
    }

    fun saveProduct(product: Product, isNew: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            _busyFlag.value = true
            repository.saveProduct(product, isNew).onSuccess {
                _messages.tryEmit(if (isNew) "Product published" else "Product updated")
                onDone()
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
            _busyFlag.value = false
        }
    }

    fun updateStock(productId: String, stock: Long) {
        viewModelScope.launch {
            repository.updateProductStock(productId, stock).onSuccess {
                _messages.tryEmit("Stock updated to $stock")
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    fun deleteProduct(productId: String) {
        viewModelScope.launch {
            repository.deleteProduct(productId).onSuccess {
                _messages.tryEmit("Product deleted")
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    fun updateOrderAdmin(orderId: String, status: OrderStatus, paymentStatus: String, tracking: String) {
        viewModelScope.launch {
            repository.updateOrderByAdmin(orderId, status, paymentStatus, tracking).onSuccess {
                _messages.tryEmit("Order updated to ${status.label}")
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    fun saveCoupon(coupon: Coupon, isNew: Boolean, onDone: () -> Unit = {}) {
        viewModelScope.launch {
            repository.saveCoupon(coupon, isNew).onSuccess {
                _messages.tryEmit(if (isNew) "Coupon created" else "Coupon updated")
                onDone()
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    fun deleteCoupon(code: String) {
        viewModelScope.launch {
            repository.deleteCoupon(code).onSuccess {
                _messages.tryEmit("Coupon $code deleted")
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    fun saveStoreConfig(config: StoreConfig) {
        viewModelScope.launch {
            repository.saveStoreConfig(config).onSuccess {
                _messages.tryEmit("Storefront banner & settings saved!")
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    fun updateCustomerStatus(customerId: String, status: String) {
        viewModelScope.launch {
            repository.updateCustomerStatus(customerId, status).onSuccess {
                _messages.tryEmit("Customer status updated to $status")
            }.onFailure {
                _messages.tryEmit(friendlyFirestoreMessage(it))
            }
        }
    }

    private companion object {
        const val TAG = "StoreViewModel"
    }
}
