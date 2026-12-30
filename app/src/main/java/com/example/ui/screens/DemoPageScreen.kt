package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.ShoppingBag
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.COLOR_SWATCH_MAP
import com.example.data.CatalogDefaults
import com.example.data.Order
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.formatInr
import com.example.ui.components.ColorSwatchDot
import com.example.ui.components.EditorialImage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.ProductCard
import com.example.ui.components.StatusPill
import com.example.ui.components.TreasureBrandMark
import com.example.ui.screens.admin.RevenueBarChart
import com.example.ui.theme.ErrorRust
import com.example.ui.theme.SuccessSage
import java.util.Locale

private data class DemoCartEntry(
    val product: Product,
    val size: String,
    val color: String,
    val qty: Int,
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun DemoPageScreen(
    onBack: () -> Unit,
    onSignInClick: () -> Unit,
    modifier: Modifier = Modifier,
    isSignedIn: Boolean = false,
) {
    BackHandler(onBack = onBack)

    val demoProducts = remember { CatalogDefaults.starterProducts }
    val demoCoupons = remember { CatalogDefaults.starterCoupons }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedCategory by remember { mutableStateOf(ProductCategory.ALL) }
    var wishlistedIds by remember { mutableStateOf(setOf("ttt_atelier_cream")) }
    val demoBag = remember {
        mutableStateListOf(
            DemoCartEntry(
                product = CatalogDefaults.starterProducts.first(),
                size = "L",
                color = "Cream Ivory",
                qty = 1,
            )
        )
    }
    var appliedCouponCode by remember { mutableStateOf<String?>(null) }
    var placedDemoOrderId by remember { mutableStateOf<String?>(null) }
    var quickViewProduct by remember { mutableStateOf<Product?>(null) }

    val filteredProducts = remember(selectedCategory) {
        if (selectedCategory == ProductCategory.ALL) demoProducts
        else demoProducts.filter {
            it.category.equals(selectedCategory.label, ignoreCase = true) ||
                (selectedCategory == ProductCategory.PREMIUM && it.category.contains("Premium", ignoreCase = true))
        }
    }

    val subtotal = demoBag.sumOf { it.product.price * it.qty }
    val activeCoupon = demoCoupons.firstOrNull {
        it.code.equals(appliedCouponCode, ignoreCase = true) && subtotal >= it.minPurchase
    }
    val discount = when (activeCoupon?.discountType) {
        "PERCENT" -> (subtotal * activeCoupon.discountValue / 100.0).coerceAtMost(subtotal)
        "FIXED" -> activeCoupon.discountValue.toDouble().coerceAtMost(subtotal)
        else -> 0.0
    }
    val afterDiscount = (subtotal - discount).coerceAtLeast(0.0)
    val delivery = if (demoBag.isEmpty() || afterDiscount >= 1499.0) 0.0 else 99.0
    val total = afterDiscount + delivery
    val totalQty = demoBag.sumOf { it.qty }

    fun addItem(product: Product, size: String, color: String) {
        placedDemoOrderId = null
        val idx = demoBag.indexOfFirst {
            it.product.id == product.id && it.size == size && it.color == color
        }
        if (idx >= 0) {
            demoBag[idx] = demoBag[idx].copy(qty = (demoBag[idx].qty + 1).coerceAtMost(10))
        } else {
            demoBag.add(DemoCartEntry(product, size, color, 1))
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Top Demo Notice Banner
        Surface(color = MaterialTheme.colorScheme.primary) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("demo_back_button")) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onPrimary,
                        )
                    }
                    Column {
                        Text(
                            text = "INTERACTIVE DEMO PAGE",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                            color = Color(0xFFD9C3A8),
                        )
                        Text(
                            text = "Preview storefront, bag & admin analytics",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (!isSignedIn) {
                    Surface(
                        onClick = onSignInClick,
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFBF7F2),
                        modifier = Modifier.testTag("demo_sign_in_chip"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Outlined.AccountCircle, null, tint = Color(0xFF231A14), modifier = Modifier.size(16.dp))
                            Text(
                                text = "Sign In",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color(0xFF231A14),
                            )
                        }
                    }
                }
            }
        }

        // Demo Section Tabs
        val tabs = listOf(
            "Storefront" to Icons.Outlined.Storefront,
            "Bag ($totalQty)" to Icons.Outlined.ShoppingBag,
            "Admin Preview" to Icons.Outlined.Dashboard,
        )
        SecondaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            tabs.forEachIndexed { idx, (label, icon) ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(icon, null, modifier = Modifier.size(16.dp))
                            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    },
                    modifier = Modifier.testTag("demo_tab_$idx"),
                )
            }
        }

        when (selectedTab) {
            0 -> {
                LazyColumn(
                    contentPadding = PaddingValues(bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    // Demo Hero Banner
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp)
                                .height(220.dp)
                                .clip(RoundedCornerShape(22.dp))
                        ) {
                            EditorialImage(
                                imageKey = "hero_editorial",
                                contentDescription = "The Tshirt Treasure demo hero banner",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.horizontalGradient(
                                            0f to Color(0xFF1A120D).copy(alpha = 0.88f),
                                            0.65f to Color(0xFF1A120D).copy(alpha = 0.35f),
                                            1f to Color.Transparent,
                                        )
                                    )
                            )
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.SpaceBetween,
                            ) {
                                TreasureBrandMark(compact = true, tint = Color(0xFFFBF7F2))
                                Column {
                                    Text(
                                        text = "WEAR YOUR STYLE",
                                        style = MaterialTheme.typography.headlineLarge,
                                        color = Color(0xFFFBF7F2),
                                    )
                                    Text(
                                        text = "Sample catalog — add items, apply TREASURE15 & test checkout.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFFE8DCCA),
                                    )
                                }
                            }
                        }
                    }

                    // Category filter strip
                    item {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(ProductCategory.entries) { cat ->
                                FilterChip(
                                    selected = selectedCategory == cat,
                                    onClick = { selectedCategory = cat },
                                    label = { Text(cat.label, style = MaterialTheme.typography.labelMedium) },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                )
                            }
                        }
                    }

                    // Adaptive Product Rows
                    item {
                        BoxWithConstraints(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            val columns = if (maxWidth >= 680.dp) 3 else 2
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                filteredProducts.chunked(columns).forEach { rowItems ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        rowItems.forEach { product ->
                                            ProductCard(
                                                product = product,
                                                isWishlisted = product.id in wishlistedIds,
                                                onCardClick = { quickViewProduct = product },
                                                onWishlistClick = {
                                                    wishlistedIds = if (product.id in wishlistedIds) {
                                                        wishlistedIds - product.id
                                                    } else {
                                                        wishlistedIds + product.id
                                                    }
                                                },
                                                onAddToCartClick = {
                                                    addItem(
                                                        product,
                                                        product.sizes.firstOrNull() ?: "M",
                                                        product.colors.firstOrNull() ?: "Cream Ivory",
                                                    )
                                                },
                                                modifier = Modifier.weight(1f),
                                            )
                                        }
                                        repeat(columns - rowItems.size) {
                                            Spacer(Modifier.weight(1f))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Subtle on-device note
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Demo mode runs locally on-device. Sign in with Google to save live orders & sync cloud inventory.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f),
                                )
                                if (!isSignedIn) {
                                    Spacer(Modifier.width(10.dp))
                                    Button(onClick = onSignInClick, shape = RoundedCornerShape(50)) {
                                        Text("Sign In")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                if (placedDemoOrderId != null) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Surface(
                            modifier = Modifier.size(78.dp),
                            shape = CircleShape,
                            color = SuccessSage.copy(alpha = 0.14f),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.CheckCircle, null, tint = SuccessSage, modifier = Modifier.size(40.dp))
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("Demo Order Placed!", style = MaterialTheme.typography.headlineLarge)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Order $placedDemoOrderId simulated successfully. Sign in with Google to place live orders tracked in Firestore.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(22.dp))
                        Button(
                            onClick = {
                                placedDemoOrderId = null
                                selectedTab = 0
                            },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.fillMaxWidth().height(50.dp),
                        ) { Text("Back to Demo Catalog") }
                    }
                } else if (demoBag.isEmpty()) {
                    EmptyStateView(
                        icon = Icons.Outlined.ShoppingBag,
                        title = "Demo bag is empty",
                        subtitle = "Add any T-shirt from the Demo Storefront tab to try coupons & checkout.",
                        actionLabel = "Browse Demo",
                        onAction = { selectedTab = 0 },
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(demoBag, key = { "${it.product.id}_${it.size}_${it.color}" }) { entry ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    EditorialImage(
                                        imageKey = entry.product.imageKey,
                                        contentDescription = entry.product.name,
                                        modifier = Modifier.size(74.dp).clip(RoundedCornerShape(12.dp)),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(entry.product.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${entry.size} • ${entry.color}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(formatInr(entry.product.price * entry.qty), style = MaterialTheme.typography.titleMedium)
                                    }
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = {
                                            val idx = demoBag.indexOf(entry)
                                            if (idx >= 0) {
                                                if (entry.qty <= 1) demoBag.removeAt(idx)
                                                else demoBag[idx] = entry.copy(qty = entry.qty - 1)
                                            }
                                        }) {
                                            Icon(if (entry.qty <= 1) Icons.Outlined.DeleteOutline else Icons.Outlined.Remove, "Decrease", tint = if (entry.qty <= 1) ErrorRust else MaterialTheme.colorScheme.onSurface)
                                        }
                                        Text("${entry.qty}", style = MaterialTheme.typography.labelLarge)
                                        IconButton(onClick = {
                                            val idx = demoBag.indexOf(entry)
                                            if (idx >= 0 && entry.qty < 10) demoBag[idx] = entry.copy(qty = entry.qty + 1)
                                        }) {
                                            Icon(Icons.Outlined.Add, "Increase")
                                        }
                                    }
                                }
                            }
                        }

                        // Quick Demo Coupons
                        item {
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Icon(Icons.Outlined.LocalOffer, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                                        Text("Tap to Test Coupon", style = MaterialTheme.typography.titleSmall)
                                    }
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(demoCoupons) { c ->
                                            FilterChip(
                                                selected = appliedCouponCode == c.code,
                                                onClick = {
                                                    appliedCouponCode = if (appliedCouponCode == c.code) null else c.code
                                                },
                                                label = { Text("${c.code} (Min ₹${c.minPurchase})", style = MaterialTheme.typography.labelSmall) },
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Demo Summary
                        item {
                            Card(
                                shape = RoundedCornerShape(18.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                            ) {
                                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text("Demo Order Summary", style = MaterialTheme.typography.titleMedium)
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                        Text("Subtotal", style = MaterialTheme.typography.bodyMedium)
                                        Text(formatInr(subtotal), style = MaterialTheme.typography.titleSmall)
                                    }
                                    if (discount > 0) {
                                        Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                            Text("Coupon (${activeCoupon?.code})", style = MaterialTheme.typography.bodyMedium, color = SuccessSage)
                                            Text("-${formatInr(discount)}", style = MaterialTheme.typography.titleSmall, color = SuccessSage)
                                        }
                                    }
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                        Text("Delivery", style = MaterialTheme.typography.bodyMedium)
                                        Text(if (delivery == 0.0) "Complimentary" else formatInr(delivery), style = MaterialTheme.typography.titleSmall)
                                    }
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween) {
                                        Text("Total", style = MaterialTheme.typography.titleLarge)
                                        Text(formatInr(total), style = MaterialTheme.typography.titleLarge)
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Button(
                                        onClick = {
                                            placedDemoOrderId = "DEMO-TTT-${(1000..9999).random()}"
                                            demoBag.clear()
                                            appliedCouponCode = null
                                        },
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("demo_place_order_button"),
                                    ) { Text("Simulate Checkout • ${formatInr(total)}") }
                                }
                            }
                        }
                    }
                }
            }

            else -> {
                // Admin Studio Preview (sample analytics, zero DB reads)
                val sampleOrders = remember {
                    listOf(
                        Order(id = "DEMO_9041", customerName = "Aarav Mehta", totalAmount = 2998.0, orderStatus = "DELIVERED"),
                        Order(id = "DEMO_9042", customerName = "Ananya Rao", totalAmount = 1699.0, orderStatus = "SHIPPED"),
                        Order(id = "DEMO_9043", customerName = "Rohan Kapoor", totalAmount = 3999.0, orderStatus = "CONFIRMED"),
                        Order(id = "DEMO_9044", customerName = "Meera Nair", totalAmount = 1499.0, orderStatus = "PENDING"),
                    )
                }
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item {
                        Text("Sample Admin Studio Preview", style = MaterialTheme.typography.headlineSmall)
                        Text(
                            "Preview of the real-time dashboard unlocked for authorized admin accounts.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DemoKpi("Revenue (Demo)", formatInr(128400.0), Modifier.weight(1f))
                            DemoKpi("Products", "${demoProducts.size}", Modifier.weight(1f))
                        }
                    }
                    item {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            DemoKpi("Open Orders", "4", Modifier.weight(1f))
                            DemoKpi("Low Stock Alerts", "2", Modifier.weight(1f))
                        }
                    }
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Outlined.BarChart, null, tint = MaterialTheme.colorScheme.secondary)
                                    Text("Monthly Revenue Chart (Sample)", style = MaterialTheme.typography.titleMedium)
                                }
                                RevenueBarChart(orders = sampleOrders)
                            }
                        }
                    }
                    items(sampleOrders) { o ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text("${o.customerName} • ${o.id}", style = MaterialTheme.typography.titleSmall)
                                    Text(formatInr(o.totalAmount), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusPill(o.orderStatus)
                            }
                        }
                    }
                }
            }
        }
    }

    quickViewProduct?.let { prod ->
        var sz by remember(prod.id) { mutableStateOf(prod.sizes.firstOrNull() ?: "M") }
        var col by remember(prod.id) { mutableStateOf(prod.colors.firstOrNull() ?: "Cream Ivory") }
        ModalBottomSheet(
            onDismissRequest = { quickViewProduct = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    EditorialImage(
                        imageKey = prod.imageKey,
                        contentDescription = prod.name,
                        modifier = Modifier.size(86.dp).clip(RoundedCornerShape(14.dp)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prod.name, style = MaterialTheme.typography.titleMedium)
                        Text("${formatInr(prod.price)} • ${String.format(Locale.US, "%.1f", prod.rating)} ★", style = MaterialTheme.typography.bodySmall)
                        Text(prod.fabricNote, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                }
                Text(prod.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Size", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    prod.sizes.forEach { s ->
                        FilterChip(selected = sz == s, onClick = { sz = s }, label = { Text(s) })
                    }
                }
                Text("Color: $col", style = MaterialTheme.typography.titleSmall)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    prod.colors.forEach { c ->
                        ColorSwatchDot(c, col == c, COLOR_SWATCH_MAP[c] ?: 0xFFCDB99E, { col = c })
                    }
                }
                Button(
                    onClick = {
                        addItem(prod, sz, col)
                        quickViewProduct = null
                        selectedTab = 1
                    },
                    enabled = prod.stock > 0,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier.fillMaxWidth().height(50.dp),
                ) {
                    Text(if (prod.stock > 0) "Add to Demo Bag" else "Sold Out")
                }
            }
        }
    }
}

@Composable
private fun DemoKpi(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(label.uppercase(Locale.ROOT), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        }
    }
}
