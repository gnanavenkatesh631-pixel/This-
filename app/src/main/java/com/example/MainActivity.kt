package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.ShoppingBag
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.Product
import com.example.data.StoreRepository
import com.example.data.UiState
import com.example.data.performSignOut
import com.example.ui.screens.AccountScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CartCheckoutScreen
import com.example.ui.screens.DemoPageScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ShopScreen
import com.example.ui.screens.admin.AdminDashboardScreen
import com.example.ui.theme.TshirtTreasureTheme
import com.example.viewmodel.StoreViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class StoreTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("Home", Icons.Filled.Home, Icons.Outlined.Home),
    SHOP("Shop", Icons.Filled.Storefront, Icons.Outlined.Storefront),
    BAG("Bag", Icons.Filled.ShoppingBag, Icons.Outlined.ShoppingBag),
    ACCOUNT("Account", Icons.Filled.Person, Icons.Outlined.Person),
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            TshirtTreasureTheme {
                AppRoot()
            }
        }
    }
}

@Composable
fun AppRoot() {
    var currentUser by remember { mutableStateOf<FirebaseUser?>(Firebase.auth.currentUser) }
    var showGuestDemo by remember { mutableStateOf(true) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) showGuestDemo = false
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        if (showGuestDemo) {
            Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
                DemoPageScreen(
                    onBack = { showGuestDemo = false },
                    onSignInClick = { showGuestDemo = false },
                    isSignedIn = false,
                    modifier = Modifier.padding(innerPadding),
                )
            }
        } else {
            AuthScreen(
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onOpenDemo = { showGuestDemo = true },
            )
        }
    } else {
        key(user.uid) {
            AuthenticatedStoreApp(user = user)
        }
    }
}

@Composable
private fun AuthenticatedStoreApp(user: FirebaseUser) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val viewModel: StoreViewModel = viewModel(
        key = user.uid,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                StoreViewModel(
                    repository = StoreRepository(db),
                    currentUserId = user.uid,
                    userEmail = user.email.orEmpty(),
                    userDisplayName = user.displayName.orEmpty(),
                    userPhotoUrl = user.photoUrl?.toString(),
                    emailVerified = user.isEmailVerified,
                )
            }
        }
    )

    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val storeConfig by viewModel.storeConfig.collectAsStateWithLifecycle()
    val productsState by viewModel.productsState.collectAsStateWithLifecycle()
    val isUsingSeedPreview by viewModel.isUsingSeedPreview.collectAsStateWithLifecycle()
    val activeProducts by viewModel.activeProducts.collectAsStateWithLifecycle()
    val filteredProducts by viewModel.filteredProducts.collectAsStateWithLifecycle()
    val filterState by viewModel.filterState.collectAsStateWithLifecycle()
    val cartItems by viewModel.cartItems.collectAsStateWithLifecycle()
    val cartTotals by viewModel.cartTotals.collectAsStateWithLifecycle()
    val wishlist by viewModel.wishlistItems.collectAsStateWithLifecycle()
    val savedAddresses by viewModel.savedAddresses.collectAsStateWithLifecycle()
    val customerOrders by viewModel.customerOrders.collectAsStateWithLifecycle()
    val availableCoupons by viewModel.availableCoupons.collectAsStateWithLifecycle()
    val adminOrders by viewModel.adminOrders.collectAsStateWithLifecycle()
    val adminCustomers by viewModel.adminCustomers.collectAsStateWithLifecycle()
    val productReviews by viewModel.productReviews.collectAsStateWithLifecycle()
    val lastPlacedOrderId by viewModel.lastPlacedOrderId.collectAsStateWithLifecycle()
    val busy by viewModel.busyFlag.collectAsStateWithLifecycle()
    val newsletterSubscribed by viewModel.newsletterSubscribed.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(StoreTab.HOME) }
    var accountInitialTab by remember { mutableIntStateOf(0) }
    var detailProduct by remember { mutableStateOf<Product?>(null) }
    var showAdminDashboard by remember { mutableStateOf(false) }
    var showDemoPage by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    if (showDemoPage) {
        Scaffold(contentWindowInsets = WindowInsets.safeDrawing) { innerPadding ->
            DemoPageScreen(
                onBack = { showDemoPage = false },
                onSignInClick = { showDemoPage = false },
                isSignedIn = true,
                modifier = Modifier.padding(innerPadding),
            )
        }
        return
    }

    // Separate full-screen Role-Protected Admin Studio
    if (showAdminDashboard && isAdmin) {
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { innerPadding ->
            AdminDashboardScreen(
                adminEmail = user.email.orEmpty(),
                productsState = productsState,
                isUsingSeedPreview = isUsingSeedPreview,
                ordersState = adminOrders,
                customersState = adminCustomers,
                coupons = availableCoupons,
                storeConfig = storeConfig,
                onExitAdmin = { showAdminDashboard = false },
                onSeedCatalog = viewModel::seedStarterCatalog,
                onSaveProduct = viewModel::saveProduct,
                onDeleteProduct = viewModel::deleteProduct,
                onUpdateStock = viewModel::updateStock,
                onUpdateOrder = viewModel::updateOrderAdmin,
                onUpdateCustomerStatus = viewModel::updateCustomerStatus,
                onSaveCoupon = viewModel::saveCoupon,
                onDeleteCoupon = viewModel::deleteCoupon,
                onSaveConfig = viewModel::saveStoreConfig,
                modifier = Modifier.padding(innerPadding),
            )
        }
        return
    }

    // Product Detail overlay
    detailProduct?.let { product ->
        val liveProduct = activeProducts.firstOrNull { it.id == product.id } ?: product
        val related = activeProducts.filter { it.id != liveProduct.id }.take(6)
        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
        ) { innerPadding ->
            ProductDetailScreen(
                product = liveProduct,
                relatedProducts = related,
                reviews = productReviews,
                wishlist = wishlist,
                onBack = {
                    detailProduct = null
                    viewModel.selectProduct(null)
                },
                onToggleWishlist = viewModel::toggleWishlist,
                onAddToCart = { p, sz, col, qty -> viewModel.addToCart(p, sz, col, qty) },
                onBuyNow = { p, sz, col, qty ->
                    viewModel.addToCart(p, sz, col, qty)
                    detailProduct = null
                    viewModel.selectProduct(null)
                    viewModel.clearLastOrderId()
                    currentTab = StoreTab.BAG
                },
                onSubmitReview = { rating, comment, onDone ->
                    viewModel.addReview(liveProduct.id, rating, comment, onDone)
                },
                onSelectRelated = { rel ->
                    detailProduct = rel
                    viewModel.selectProduct(rel.id)
                },
                modifier = Modifier.padding(innerPadding),
            )
        }
        return
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        tonalElevation = androidx.compose.ui.unit.Dp(2f),
                    ) {
                        StoreTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (tab != StoreTab.BAG) viewModel.clearLastOrderId()
                                    currentTab = tab
                                },
                                icon = {
                                    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (tab == StoreTab.BAG && cartTotals.itemCount > 0) {
                                        BadgedBox(badge = { Badge { Text("${cartTotals.itemCount}") } }) {
                                            Icon(icon, tab.label)
                                        }
                                    } else {
                                        Icon(icon, tab.label)
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                ),
                                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                            )
                        }
                    }
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface,
                    ) {
                        StoreTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (tab != StoreTab.BAG) viewModel.clearLastOrderId()
                                    currentTab = tab
                                },
                                icon = {
                                    val icon = if (selected) tab.selectedIcon else tab.unselectedIcon
                                    if (tab == StoreTab.BAG && cartTotals.itemCount > 0) {
                                        BadgedBox(badge = { Badge { Text("${cartTotals.itemCount}") } }) {
                                            Icon(icon, tab.label)
                                        }
                                    } else {
                                        Icon(icon, tab.label)
                                    }
                                },
                                label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedContent(
                        targetState = currentTab,
                        transitionSpec = { fadeIn() togetherWith fadeOut() },
                        label = "store_tab_transition",
                    ) { tab ->
                        when (tab) {
                            StoreTab.HOME -> HomeScreen(
                                config = storeConfig,
                                products = activeProducts,
                                wishlist = wishlist,
                                coupons = availableCoupons,
                                userEmail = user.email.orEmpty(),
                                newsletterSubscribed = newsletterSubscribed,
                                isAdmin = isAdmin,
                                onShopNow = { currentTab = StoreTab.SHOP },
                                onSelectCategory = { cat ->
                                    viewModel.selectCategoryAndBrowse(cat)
                                    currentTab = StoreTab.SHOP
                                },
                                onProductClick = { prod ->
                                    detailProduct = prod
                                    viewModel.selectProduct(prod.id)
                                },
                                onToggleWishlist = viewModel::toggleWishlist,
                                onAddToCart = { p ->
                                    viewModel.addToCart(
                                        p,
                                        p.sizes.firstOrNull() ?: "M",
                                        p.colors.firstOrNull() ?: "Cream Ivory",
                                        1L,
                                    )
                                },
                                onApplyCoupon = { code ->
                                    viewModel.applyCoupon(code)
                                    currentTab = StoreTab.BAG
                                },
                                onSubscribeNewsletter = viewModel::subscribeNewsletter,
                                onOpenAdmin = { if (isAdmin) showAdminDashboard = true },
                                onOpenDemo = { showDemoPage = true },
                            )
                            StoreTab.SHOP -> ShopScreen(
                                products = filteredProducts,
                                wishlist = wishlist,
                                filterState = filterState,
                                onUpdateFilter = viewModel::updateFilter,
                                onClearFilters = viewModel::clearFilters,
                                onProductClick = { prod ->
                                    detailProduct = prod
                                    viewModel.selectProduct(prod.id)
                                },
                                onToggleWishlist = viewModel::toggleWishlist,
                                onAddToCart = { p ->
                                    viewModel.addToCart(
                                        p,
                                        p.sizes.firstOrNull() ?: "M",
                                        p.colors.firstOrNull() ?: "Cream Ivory",
                                        1L,
                                    )
                                },
                            )
                            StoreTab.BAG -> CartCheckoutScreen(
                                cartItems = cartItems,
                                totals = cartTotals,
                                coupons = availableCoupons,
                                savedAddresses = savedAddresses,
                                defaultName = userProfile?.displayName ?: user.displayName.orEmpty(),
                                defaultPhone = userProfile?.phone.orEmpty(),
                                busy = busy,
                                lastPlacedOrderId = lastPlacedOrderId,
                                onUpdateQty = viewModel::updateCartQuantity,
                                onRemoveItem = viewModel::removeCartItem,
                                onApplyCoupon = viewModel::applyCoupon,
                                onRemoveCoupon = viewModel::removeCoupon,
                                onPlaceOrder = { method, name, phone, address ->
                                    viewModel.placeOrder(method, name, phone, address) {}
                                },
                                onContinueShopping = {
                                    viewModel.clearLastOrderId()
                                    currentTab = StoreTab.SHOP
                                },
                                onViewOrders = {
                                    viewModel.clearLastOrderId()
                                    accountInitialTab = 0
                                    currentTab = StoreTab.ACCOUNT
                                },
                            )
                            StoreTab.ACCOUNT -> AccountScreen(
                                userProfile = userProfile,
                                userEmail = user.email.orEmpty(),
                                userDisplayName = user.displayName.orEmpty(),
                                isAdmin = isAdmin,
                                ordersState = customerOrders,
                                wishlist = wishlist,
                                savedAddresses = savedAddresses,
                                allProducts = activeProducts,
                                initialTab = accountInitialTab,
                                onOpenAdmin = { if (isAdmin) showAdminDashboard = true },
                                onUpdateProfile = { name, phone -> viewModel.updateProfile(name, phone) },
                                onCancelOrder = viewModel::cancelOrder,
                                onOpenProduct = { prod ->
                                    detailProduct = prod
                                    viewModel.selectProduct(prod.id)
                                },
                                onToggleWishlist = viewModel::toggleWishlist,
                                onAddToCart = { p ->
                                    viewModel.addToCart(
                                        p,
                                        p.sizes.firstOrNull() ?: "M",
                                        p.colors.firstOrNull() ?: "Cream Ivory",
                                        1L,
                                    )
                                },
                                onSaveAddress = viewModel::saveAddress,
                                onDeleteAddress = viewModel::deleteAddress,
                                onSignOut = {
                                    performSignOut(credentialManager, scope)
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}
