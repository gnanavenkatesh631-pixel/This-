package com.example.data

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
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

class StoreRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("Please sign in with Google to continue.")

    private fun <T> Flow<T>.logFirestoreErrors(
        operationType: OperationType,
        path: String,
        expectedUid: String? = null,
    ): Flow<T> = catch { error ->
        val fsErr = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (fsErr == null && error is CancellationException) throw error
        val exToLog = fsErr ?: (error as? Exception)
        if (exToLog != null && (expectedUid == null || auth.currentUser?.uid == expectedUid)) {
            handleFirestoreError(exToLog, operationType, path)
        }
        throw error
    }

    // --- User Profile & Admin Check ---
    suspend fun checkAdminDocument(uid: String): Boolean = try {
        val snap = db.collection("admins").document(uid).get().await()
        snap.exists()
    } catch (e: CancellationException) {
        throw e
    } catch (_: Exception) {
        false
    }

    suspend fun ensureUserProfile(
        uid: String,
        displayName: String,
        email: String,
        photoUrl: String?,
    ): Result<Unit> = try {
        requireUserId()
        val ref = db.collection("users").document(uid)
        val snap = ref.get().await()
        if (!snap.exists()) {
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "displayName" to displayName.ifBlank { email.substringBefore("@").ifBlank { "Member" } }.take(80),
                "email" to email.ifBlank { "member@thetshirttreasure.com" }.take(160),
                "photoUrl" to photoUrl?.take(600),
                "accountStatus" to "ACTIVE",
                "totalSpent" to 0L,
                "ordersCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>
            ref.set(payload).await()
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "users/$uid")
        Result.failure(e)
    }

    fun observeUserProfile(uid: String): Flow<UserProfile?> =
        db.collection("users").document(uid)
            .snapshots()
            .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.GET, "users/$uid", uid)

    suspend fun updateUserProfile(uid: String, displayName: String, phone: String): Result<Unit> = try {
        val current = requireUserId()
        check(current == uid) { "Cannot edit another user's profile." }
        val cleanName = displayName.trim()
        require(cleanName.length in 1..80) { "Name must be between 1 and 80 characters." }
        val payload = mutableMapOf<String, Any?>(
            "displayName" to cleanName,
            "phone" to phone.trim().takeIf { it.isNotEmpty() }?.take(24),
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null } as Map<String, Any>
        db.collection("users").document(uid).update(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$uid")
        Result.failure(e)
    }

    // --- Catalog Products ---
    fun observeActiveProducts(uid: String): Flow<List<Product>> =
        db.collection("products")
            .whereEqualTo("activeFlag", true)
            .snapshots()
            .map { snap ->
                snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "products", uid)

    fun observeAllProductsForAdmin(uid: String): Flow<List<Product>> =
        db.collection("products")
            .snapshots()
            .map { snap ->
                snap.toObjects(Product::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "products", uid)

    suspend fun saveProduct(product: Product, isNew: Boolean): Result<Unit> {
        val docId = if (isNew || product.id.isBlank()) {
            "prod_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        } else {
            product.id
        }
        val path = "products/$docId"
        return try {
            requireUserId()
            require(product.name.trim().length in 2..120) { "Product name must be 2–120 characters." }
            require(product.description.trim().length in 5..1200) { "Description must be 5–1200 characters." }
            require(product.price > 0) { "Selling price must be greater than zero." }
            require(product.originalPrice >= product.price) { "Original price must be at least the selling price." }

            val discount = if (product.originalPrice > 0) {
                (((product.originalPrice - product.price) / product.originalPrice) * 100.0)
                    .toLong().coerceIn(0L, 95L)
            } else 0L

            val ref = db.collection("products").document(docId)
            val baseMap = mutableMapOf<String, Any?>(
                "name" to product.name.trim().take(120),
                "description" to product.description.trim().take(1200),
                "price" to product.price,
                "originalPrice" to product.originalPrice,
                "discountPercent" to discount,
                "category" to product.category.trim().ifBlank { "Plain" }.take(60),
                "sizes" to product.sizes.ifEmpty { listOf("S", "M", "L", "XL") }.take(8),
                "colors" to product.colors.ifEmpty { listOf("Cream Ivory") }.take(8),
                "stock" to product.stock.coerceIn(0L, 100000L),
                "rating" to product.rating.coerceIn(0.0, 5.0),
                "reviewCount" to product.reviewCount.coerceAtLeast(0L),
                "imageKey" to product.imageKey.ifBlank { "cream_oversized" }.take(600),
                "galleryKeys" to product.galleryKeys.take(6).takeIf { it.isNotEmpty() },
                "sku" to product.sku.trim().take(40).takeIf { it.isNotEmpty() },
                "fabricNote" to product.fabricNote.trim().take(200).takeIf { it.isNotEmpty() },
                "featuredFlag" to product.featuredFlag,
                "newArrivalFlag" to product.newArrivalFlag,
                "bestSellerFlag" to product.bestSellerFlag,
                "activeFlag" to product.activeFlag,
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as MutableMap<String, Any>

            if (isNew || product.id.isBlank()) {
                baseMap["createdAt"] = FieldValue.serverTimestamp()
                ref.set(baseMap).await()
            } else {
                ref.update(baseMap).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, if (isNew) OperationType.CREATE else OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProductStock(productId: String, newStock: Long): Result<Unit> = try {
        requireUserId()
        require(productId.isNotBlank()) { "Product ID required." }
        db.collection("products").document(productId)
            .update(
                mapOf(
                    "stock" to newStock.coerceIn(0L, 100000L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "products/$productId")
        Result.failure(e)
    }

    suspend fun deleteProduct(productId: String): Result<Unit> = try {
        requireUserId()
        db.collection("products").document(productId).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "products/$productId")
        Result.failure(e)
    }

    suspend fun seedStarterCatalog(): Result<Unit> = try {
        requireUserId()
        CatalogDefaults.starterProducts.forEach { prod ->
            val ref = db.collection("products").document(prod.id)
            val snap = ref.get().await()
            if (!snap.exists()) {
                val map = mutableMapOf<String, Any?>(
                    "name" to prod.name,
                    "description" to prod.description,
                    "price" to prod.price,
                    "originalPrice" to prod.originalPrice,
                    "discountPercent" to prod.discountPercent,
                    "category" to prod.category,
                    "sizes" to prod.sizes,
                    "colors" to prod.colors,
                    "stock" to prod.stock,
                    "rating" to prod.rating,
                    "reviewCount" to prod.reviewCount,
                    "imageKey" to prod.imageKey,
                    "galleryKeys" to prod.galleryKeys,
                    "sku" to prod.sku,
                    "fabricNote" to prod.fabricNote,
                    "featuredFlag" to prod.featuredFlag,
                    "newArrivalFlag" to prod.newArrivalFlag,
                    "bestSellerFlag" to prod.bestSellerFlag,
                    "activeFlag" to prod.activeFlag,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ).filterValues { it != null } as Map<String, Any>
                ref.set(map).await()
            }
        }
        CatalogDefaults.starterCoupons.forEach { coupon ->
            val ref = db.collection("coupons").document(coupon.code)
            val snap = ref.get().await()
            if (!snap.exists()) {
                ref.set(
                    mapOf(
                        "code" to coupon.code,
                        "discountType" to coupon.discountType,
                        "discountValue" to coupon.discountValue,
                        "minPurchase" to coupon.minPurchase,
                        "expiryDate" to coupon.expiryDate,
                        "activeFlag" to coupon.activeFlag,
                        "usageLimit" to coupon.usageLimit,
                        "description" to coupon.description,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
        }
        val cfgRef = db.collection("store_config").document("homepage")
        if (!cfgRef.get().await().exists()) {
            saveStoreConfig(CatalogDefaults.defaultConfig)
        }
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "products")
        Result.failure(e)
    }

    // --- Cart ---
    fun observeCart(uid: String): Flow<List<CartItem>> = flow {
        val path = "users/$uid/cart"
        emitAll(
            db.collection("users").document(uid).collection("cart")
                .snapshots()
                .map { snap -> snap.toObjects(CartItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .logFirestoreErrors(OperationType.LIST, path, uid)
        )
    }

    suspend fun addToCart(
        product: Product,
        size: String,
        color: String,
        qty: Long = 1L,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val safeKey = "${product.id}_${size}_${color}".replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(120)
        val ref = db.collection("users").document(uid).collection("cart").document(safeKey)
        return try {
            val snap = ref.get().await()
            if (snap.exists()) {
                val existingQty = snap.getLong("quantity") ?: 1L
                ref.update(
                    mapOf(
                        "quantity" to (existingQty + qty).coerceIn(1L, 20L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "productId" to product.id.ifBlank { "prod_custom" }.take(128),
                        "productName" to product.name.take(120),
                        "imageKey" to product.imageKey.take(300),
                        "price" to product.price,
                        "originalPrice" to product.originalPrice,
                        "selectedSize" to size.take(12),
                        "selectedColor" to color.take(40),
                        "quantity" to qty.coerceIn(1L, 20L),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun updateCartQuantity(cartItemId: String, qty: Long): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val ref = db.collection("users").document(uid).collection("cart").document(cartItemId)
        return try {
            if (qty <= 0L) {
                ref.delete().await()
            } else {
                ref.update(
                    mapOf(
                        "quantity" to qty.coerceIn(1L, 20L),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun removeCartItem(cartItemId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val ref = db.collection("users").document(uid).collection("cart").document(cartItemId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun clearCart(items: List<CartItem>): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        return try {
            val batch = db.batch()
            items.forEach { item ->
                if (item.id.isNotBlank()) {
                    batch.delete(db.collection("users").document(uid).collection("cart").document(item.id))
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid/cart")
            Result.failure(e)
        }
    }

    // --- Wishlist ---
    fun observeWishlist(uid: String): Flow<List<WishlistItem>> =
        db.collection("users").document(uid).collection("wishlist")
            .snapshots()
            .map { snap -> snap.toObjects(WishlistItem::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/wishlist", uid)

    suspend fun toggleWishlist(product: Product, currentlySaved: Boolean): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val safeId = product.id.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(128)
        val ref = db.collection("users").document(uid).collection("wishlist").document(safeId)
        return try {
            if (currentlySaved) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "userId" to uid,
                        "productId" to safeId,
                        "productName" to product.name.take(120),
                        "imageKey" to product.imageKey.take(300),
                        "price" to product.price,
                        "originalPrice" to product.originalPrice,
                        "category" to product.category.take(60),
                        "createdAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    // --- Saved Addresses ---
    fun observeAddresses(uid: String): Flow<List<SavedAddress>> =
        db.collection("users").document(uid).collection("addresses")
            .snapshots()
            .map { snap -> snap.toObjects(SavedAddress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "users/$uid/addresses", uid)

    suspend fun saveAddress(address: SavedAddress): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val addrId = address.id.ifBlank { "addr_${UUID.randomUUID().toString().replace("-", "").take(10)}" }
        val ref = db.collection("users").document(uid).collection("addresses").document(addrId)
        return try {
            require(address.fullName.trim().length in 1..100) { "Full name required." }
            require(address.phone.trim().length in 5..24) { "Valid phone number required." }
            require(address.street.trim().length in 3..200) { "Street address required." }
            require(address.city.trim().isNotEmpty() && address.state.trim().isNotEmpty()) { "City and state required." }
            require(address.postalCode.trim().length in 3..20) { "Postal code required." }

            val payload = mapOf(
                "userId" to uid,
                "label" to address.label.trim().ifBlank { "Home" }.take(40),
                "fullName" to address.fullName.trim().take(100),
                "phone" to address.phone.trim().take(24),
                "street" to address.street.trim().take(200),
                "city" to address.city.trim().take(80),
                "state" to address.state.trim().take(80),
                "postalCode" to address.postalCode.trim().take(20),
                "country" to address.country.trim().ifBlank { "India" }.take(60),
                "defaultFlag" to address.defaultFlag,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun deleteAddress(addressId: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val ref = db.collection("users").document(uid).collection("addresses").document(addressId)
        return try {
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, ref.path)
            Result.failure(e)
        }
    }

    // --- Orders ---
    fun observeCustomerOrders(uid: String): Flow<List<Order>> =
        db.collection("orders")
            .whereEqualTo("userId", uid)
            .snapshots()
            .map { snap ->
                snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "orders", uid)

    fun observeAllOrdersForAdmin(uid: String): Flow<List<Order>> =
        db.collection("orders")
            .snapshots()
            .map { snap ->
                snap.toObjects(Order::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "orders", uid)

    suspend fun placeOrder(
        customerName: String,
        customerEmail: String,
        cartItems: List<CartItem>,
        subtotal: Double,
        discountAmount: Double,
        deliveryCharge: Double,
        totalAmount: Double,
        couponCode: String?,
        paymentMethod: PaymentMethod,
        shippingName: String,
        shippingPhone: String,
        shippingAddress: String,
    ): Result<String> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val orderId = "TTT_${UUID.randomUUID().toString().replace("-", "").take(10).uppercase()}"
        val ref = db.collection("orders").document(orderId)
        return try {
            require(cartItems.isNotEmpty()) { "Your bag is empty." }
            require(shippingName.trim().isNotEmpty()) { "Recipient name required." }
            require(shippingPhone.trim().length in 5..24) { "Valid phone number required." }
            require(shippingAddress.trim().length >= 5) { "Complete shipping address required." }

            val itemMaps = cartItems.take(25).map { item ->
                mapOf(
                    "productId" to item.productId,
                    "name" to item.productName.take(100),
                    "size" to item.selectedSize,
                    "color" to item.selectedColor,
                    "qty" to item.quantity,
                    "price" to item.price,
                    "imageKey" to item.imageKey,
                )
            }
            val paymentStatus = if (paymentMethod == PaymentMethod.COD) "PENDING" else "DEMO_PAID"
            val payload = mutableMapOf<String, Any?>(
                "userId" to uid,
                "customerName" to customerName.ifBlank { shippingName }.take(100),
                "customerEmail" to customerEmail.ifBlank { "customer@thetshirttreasure.com" }.take(160),
                "items" to itemMaps,
                "subtotal" to subtotal,
                "discountAmount" to discountAmount,
                "deliveryCharge" to deliveryCharge,
                "totalAmount" to totalAmount,
                "couponCode" to couponCode?.takeIf { it.isNotBlank() }?.take(32),
                "paymentMethod" to paymentMethod.code,
                "paymentStatus" to paymentStatus,
                "orderStatus" to OrderStatus.PENDING.code,
                "shippingName" to shippingName.trim().take(100),
                "shippingPhone" to shippingPhone.trim().take(24),
                "shippingAddress" to shippingAddress.trim().take(400),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ).filterValues { it != null } as Map<String, Any>

            ref.set(payload).await()
            clearCart(cartItems)
            Result.success(orderId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, ref.path)
            Result.failure(e)
        }
    }

    suspend fun cancelOrderByCustomer(orderId: String): Result<Unit> = try {
        requireUserId()
        db.collection("orders").document(orderId)
            .update(
                mapOf(
                    "orderStatus" to OrderStatus.CANCELLED.code,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
        Result.failure(e)
    }

    suspend fun updateOrderByAdmin(
        orderId: String,
        newStatus: OrderStatus,
        paymentStatus: String,
        trackingNumber: String,
    ): Result<Unit> = try {
        requireUserId()
        val payload = mutableMapOf<String, Any?>(
            "orderStatus" to newStatus.code,
            "paymentStatus" to paymentStatus,
            "trackingNumber" to trackingNumber.trim().take(80).takeIf { it.isNotEmpty() },
            "updatedAt" to FieldValue.serverTimestamp(),
        ).filterValues { it != null } as Map<String, Any>
        db.collection("orders").document(orderId).update(payload).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "orders/$orderId")
        Result.failure(e)
    }

    // --- Coupons ---
    fun observeActiveCoupons(uid: String): Flow<List<Coupon>> =
        db.collection("coupons")
            .whereEqualTo("activeFlag", true)
            .snapshots()
            .map { snap -> snap.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "coupons", uid)

    fun observeAllCouponsForAdmin(uid: String): Flow<List<Coupon>> =
        db.collection("coupons")
            .snapshots()
            .map { snap -> snap.toObjects(Coupon::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
            .logFirestoreErrors(OperationType.LIST, "coupons", uid)

    suspend fun saveCoupon(coupon: Coupon, isNew: Boolean): Result<Unit> {
        val code = coupon.code.trim().uppercase().replace(Regex("[^A-Z0-9_\\-]"), "").take(24)
        return try {
            requireUserId()
            require(code.length in 3..24) { "Coupon code must be 3–24 characters." }
            require(coupon.discountValue in 1..100000) { "Discount value must be positive." }
            val ref = db.collection("coupons").document(code)
            val payload = mutableMapOf<String, Any>(
                "code" to code,
                "discountType" to if (coupon.discountType == "FIXED") "FIXED" else "PERCENT",
                "discountValue" to coupon.discountValue,
                "minPurchase" to coupon.minPurchase.coerceAtLeast(0L),
                "expiryDate" to coupon.expiryDate.ifBlank { "2027-12-31" }.take(20),
                "activeFlag" to coupon.activeFlag,
                "usageLimit" to coupon.usageLimit.coerceAtLeast(1L),
                "description" to coupon.description.trim().take(200),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (isNew) {
                payload["createdAt"] = FieldValue.serverTimestamp()
                ref.set(payload).await()
            } else {
                ref.update(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "coupons/$code")
            Result.failure(e)
        }
    }

    suspend fun deleteCoupon(code: String): Result<Unit> = try {
        requireUserId()
        db.collection("coupons").document(code).delete().await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.DELETE, "coupons/$code")
        Result.failure(e)
    }

    // --- Store CMS Config ---
    fun observeStoreConfig(uid: String): Flow<StoreConfig> =
        db.collection("store_config").document("homepage")
            .snapshots()
            .map { snap ->
                snap.toObject(StoreConfig::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: CatalogDefaults.defaultConfig
            }
            .logFirestoreErrors(OperationType.GET, "store_config/homepage", uid)

    suspend fun saveStoreConfig(config: StoreConfig): Result<Unit> = try {
        requireUserId()
        db.collection("store_config").document("homepage").set(
            mapOf(
                "heroTitle" to config.heroTitle.trim().ifBlank { "WEAR YOUR STYLE" }.take(80),
                "heroSubtitle" to config.heroSubtitle.trim().ifBlank { "Discover Your Perfect T-Shirt" }.take(140),
                "promoBannerText" to config.promoBannerText.trim().take(160),
                "announcementText" to config.announcementText.trim().take(160),
                "supportEmail" to config.supportEmail.trim().ifBlank { "concierge@thetshirttreasure.com" }.take(120),
                "supportPhone" to config.supportPhone.trim().take(30),
                "storeAddress" to config.storeAddress.trim().take(240),
                "freeShippingThreshold" to config.freeShippingThreshold.coerceAtLeast(0L),
                "deliveryFee" to config.deliveryFee.coerceAtLeast(0L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
        ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.WRITE, "store_config/homepage")
        Result.failure(e)
    }

    // --- Customers (Admin) ---
    fun observeAllCustomersForAdmin(uid: String): Flow<List<UserProfile>> =
        db.collection("users")
            .snapshots()
            .map { snap ->
                snap.toObjects(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "users", uid)

    suspend fun updateCustomerStatus(customerId: String, status: String): Result<Unit> = try {
        requireUserId()
        db.collection("users").document(customerId)
            .update(
                mapOf(
                    "accountStatus" to if (status == "SUSPENDED") "SUSPENDED" else "ACTIVE",
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
        Result.success(Unit)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        handleFirestoreError(e, OperationType.UPDATE, "users/$customerId")
        Result.failure(e)
    }

    // --- Reviews ---
    fun observeReviewsForProduct(productId: String, uid: String): Flow<List<ProductReview>> =
        db.collection("reviews")
            .whereEqualTo("productId", productId)
            .snapshots()
            .map { snap ->
                snap.toObjects(ProductReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    .sortedByDescending { it.createdAt?.seconds ?: 0L }
            }
            .logFirestoreErrors(OperationType.LIST, "reviews", uid)

    suspend fun addReview(
        productId: String,
        authorName: String,
        rating: Long,
        comment: String,
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val docId = "rev_${UUID.randomUUID().toString().replace("-", "").take(10)}"
        return try {
            val cleanComment = comment.trim()
            require(cleanComment.length in 3..600) { "Review must be at least 3 characters." }
            db.collection("reviews").document(docId).set(
                mapOf(
                    "productId" to productId.take(128),
                    "userId" to uid,
                    "authorName" to authorName.trim().ifBlank { "Verified Buyer" }.take(80),
                    "rating" to rating.coerceIn(1L, 5L),
                    "comment" to cleanComment,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "reviews/$docId")
            Result.failure(e)
        }
    }

    // --- Newsletter ---
    suspend fun subscribeNewsletter(email: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Sign in required."))
        val clean = email.trim().lowercase()
        val safeId = "sub_${uid.take(24)}"
        return try {
            require(clean.contains("@") && clean.length in 5..160) { "Please enter a valid email address." }
            db.collection("newsletter").document(safeId).set(
                mapOf(
                    "userId" to uid,
                    "email" to clean,
                    "subscribedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "newsletter/$safeId")
            Result.failure(e)
        }
    }
}
