package com.example.ui.screens.admin

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.ConfirmationNumber
import androidx.compose.material.icons.outlined.Dashboard
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Inventory
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Coupon
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.StoreConfig
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.ui.components.EditorialImage
import com.example.ui.components.StatusPill
import com.example.ui.components.TreasureBrandMark
import com.example.ui.theme.ErrorRust
import com.example.ui.theme.SuccessSage
import com.example.ui.theme.WarningAmber

enum class AdminSection(val label: String, val icon: ImageVector) {
    OVERVIEW("Overview", Icons.Outlined.Dashboard),
    PRODUCTS("Products", Icons.Outlined.Checkroom),
    ORDERS("Orders", Icons.Outlined.ReceiptLong),
    CUSTOMERS("Customers", Icons.Outlined.Group),
    INVENTORY("Inventory", Icons.Outlined.Inventory),
    COUPONS("Coupons", Icons.Outlined.ConfirmationNumber),
    SETTINGS("Settings", Icons.Outlined.Settings),
}

@Composable
fun AdminDashboardScreen(
    adminEmail: String,
    productsState: UiState<List<Product>>,
    isUsingSeedPreview: Boolean,
    ordersState: UiState<List<Order>>,
    customersState: UiState<List<UserProfile>>,
    coupons: List<Coupon>,
    storeConfig: StoreConfig,
    onExitAdmin: () -> Unit,
    onSeedCatalog: () -> Unit,
    onSaveProduct: (Product, Boolean, () -> Unit) -> Unit,
    onDeleteProduct: (String) -> Unit,
    onUpdateStock: (String, Long) -> Unit,
    onUpdateOrder: (String, OrderStatus, String, String) -> Unit,
    onUpdateCustomerStatus: (String, String) -> Unit,
    onSaveCoupon: (Coupon, Boolean, () -> Unit) -> Unit,
    onDeleteCoupon: (String) -> Unit,
    onSaveConfig: (StoreConfig) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onExitAdmin)

    var section by remember { mutableStateOf(AdminSection.OVERVIEW) }
    var productBeingEdited by remember { mutableStateOf<Product?>(null) }
    var showNewProductDialog by remember { mutableStateOf(false) }

    val products = (productsState as? UiState.Success)?.data ?: emptyList()
    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val customers = (customersState as? UiState.Success)?.data ?: emptyList()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val wideLayout = maxWidth >= 720.dp
        Row(modifier = Modifier.fillMaxSize()) {
            if (wideLayout) {
                // Tablet / Desktop Left Sidebar Navigation
                NavigationRail(
                    modifier = Modifier.fillMaxHeight(),
                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                    header = {
                        Column(
                            modifier = Modifier.padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            IconButton(onClick = onExitAdmin) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back to Store")
                            }
                        }
                    },
                ) {
                    AdminSection.entries.forEach { sec ->
                        NavigationRailItem(
                            selected = section == sec,
                            onClick = { section = sec },
                            icon = { Icon(sec.icon, sec.label) },
                            label = { Text(sec.label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }
            }

            Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                // Top Executive Bar
                Surface(
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!wideLayout) {
                                    IconButton(onClick = onExitAdmin, modifier = Modifier.testTag("admin_back_to_store")) {
                                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back to Store")
                                    }
                                }
                                Column {
                                    Text(
                                        "ADMIN STUDIO",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                    Text(
                                        section.label,
                                        style = MaterialTheme.typography.headlineSmall,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    adminEmail.substringBefore("@"),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                        if (!wideLayout) {
                            LazyRow(
                                contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 10.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                items(AdminSection.entries) { sec ->
                                    FilterChip(
                                        selected = section == sec,
                                        onClick = { section = sec },
                                        leadingIcon = { Icon(sec.icon, null, modifier = Modifier.size(16.dp)) },
                                        label = { Text(sec.label, style = MaterialTheme.typography.labelSmall) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                                        ),
                                    )
                                }
                            }
                        }
                    }
                }

                // Section Body
                when (section) {
                    AdminSection.OVERVIEW -> OverviewBody(
                        products = products,
                        orders = orders,
                        customers = customers,
                        isUsingSeedPreview = isUsingSeedPreview,
                        onSeedCatalog = onSeedCatalog,
                        onOpenProducts = { section = AdminSection.PRODUCTS },
                        onOpenOrders = { section = AdminSection.ORDERS },
                    )
                    AdminSection.PRODUCTS -> LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = { showNewProductDialog = true },
                                    shape = RoundedCornerShape(50),
                                    modifier = Modifier.weight(1f).height(48.dp).testTag("admin_add_product_button"),
                                ) {
                                    Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Add Product")
                                }
                                if (isUsingSeedPreview) {
                                    OutlinedButton(
                                        onClick = onSeedCatalog,
                                        shape = RoundedCornerShape(50),
                                        modifier = Modifier.height(48.dp),
                                    ) { Text("Seed Demo") }
                                }
                            }
                        }
                        items(products, key = { "adm_${it.id}" }) { prod ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    EditorialImage(
                                        imageKey = prod.imageKey,
                                        contentDescription = prod.name,
                                        modifier = Modifier.size(64.dp).clip(RoundedCornerShape(12.dp)),
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(prod.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${formatInr(prod.price)} • ${prod.category} • Stock ${prod.stock}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Text(
                                            if (prod.activeFlag) "Active" else "Inactive",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (prod.activeFlag) SuccessSage else ErrorRust,
                                        )
                                    }
                                    IconButton(onClick = { productBeingEdited = prod }) {
                                        Icon(Icons.Outlined.Edit, "Edit")
                                    }
                                    IconButton(onClick = { onDeleteProduct(prod.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, "Delete", tint = ErrorRust)
                                    }
                                }
                            }
                        }
                    }
                    AdminSection.ORDERS -> AdminOrdersSection(orders = orders, onUpdateOrder = onUpdateOrder)
                    AdminSection.CUSTOMERS -> AdminCustomersSection(customers = customers, onToggleStatus = onUpdateCustomerStatus)
                    AdminSection.INVENTORY -> AdminInventorySection(products = products, onUpdateStock = onUpdateStock)
                    AdminSection.COUPONS -> AdminCouponsSection(coupons = coupons, onSaveCoupon = onSaveCoupon, onDeleteCoupon = onDeleteCoupon)
                    AdminSection.SETTINGS -> AdminSettingsSection(config = storeConfig, onSaveConfig = onSaveConfig)
                }
            }
        }
    }

    if (showNewProductDialog) {
        ProductEditorDialog(
            initial = null,
            onDismiss = { showNewProductDialog = false },
            onSave = { prod, isNew -> onSaveProduct(prod, isNew) { showNewProductDialog = false } },
        )
    }

    productBeingEdited?.let { existing ->
        ProductEditorDialog(
            initial = existing,
            onDismiss = { productBeingEdited = null },
            onSave = { prod, isNew -> onSaveProduct(prod, isNew) { productBeingEdited = null } },
        )
    }
}

@Composable
private fun OverviewBody(
    products: List<Product>,
    orders: List<Order>,
    customers: List<UserProfile>,
    isUsingSeedPreview: Boolean,
    onSeedCatalog: () -> Unit,
    onOpenProducts: () -> Unit,
    onOpenOrders: () -> Unit,
) {
    val totalRevenue = orders.filter { it.orderStatus != "CANCELLED" }.sumOf { it.totalAmount }
    val pendingCount = orders.count { it.orderStatus == "PENDING" }
    val deliveredCount = orders.count { it.orderStatus == "DELIVERED" }
    val lowStockCount = products.count { it.stock in 1..5 }
    val outStockCount = products.count { it.stock <= 0 }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        if (isUsingSeedPreview) {
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Catalog Ready to Publish", style = MaterialTheme.typography.titleSmall)
                            Text("Publish 8 starter luxury T-shirts & 3 coupons to Firestore.", style = MaterialTheme.typography.bodySmall)
                        }
                        Button(onClick = onSeedCatalog, shape = RoundedCornerShape(50)) { Text("Publish") }
                    }
                }
            }
        }

        // 8 KPI Grid
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("Total Revenue", formatInr(totalRevenue), "Gross orders", Modifier.weight(1f))
                    KpiCard("Total Orders", "${orders.size}", "$pendingCount pending", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("Products", "${products.size}", "$lowStockCount low stock", Modifier.weight(1f))
                    KpiCard("Customers", "${customers.size}", "Registered", Modifier.weight(1f))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    KpiCard("Delivered", "$deliveredCount", "Fulfilled", Modifier.weight(1f), highlight = SuccessSage)
                    KpiCard("Out of Stock", "$outStockCount", "Needs restock", Modifier.weight(1f), highlight = if (outStockCount > 0) ErrorRust else WarningAmber)
                }
            }
        }

        // Revenue Analytics Bar Chart
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.BarChart, null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Monthly Revenue Overview", style = MaterialTheme.typography.titleMedium)
                    }
                    Spacer(Modifier.height(6.dp))
                    RevenueBarChart(orders = orders)
                }
            }
        }

        // Recent Orders
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Recent Orders", style = MaterialTheme.typography.headlineSmall)
                OutlinedButton(onClick = onOpenOrders, shape = RoundedCornerShape(50)) { Text("View All") }
            }
        }
        if (orders.isEmpty()) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                ) {
                    Text(
                        "No customer orders placed yet. Orders from the storefront appear here in real time.",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(18.dp),
                    )
                }
            }
        } else {
            items(orders.take(5), key = { "rec_${it.id}" }) { o ->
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
                        Column(modifier = Modifier.weight(1f)) {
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

@Composable
private fun KpiCard(
    label: String,
    value: String,
    sub: String,
    modifier: Modifier = Modifier,
    highlight: androidx.compose.ui.graphics.Color? = null,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(label.uppercase(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = MaterialTheme.typography.headlineSmall, color = highlight ?: MaterialTheme.colorScheme.primary)
            Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
        }
    }
}
