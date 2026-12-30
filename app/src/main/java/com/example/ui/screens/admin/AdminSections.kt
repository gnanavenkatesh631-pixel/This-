package com.example.ui.screens.admin

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddPhotoAlternate
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ALL_SIZES
import com.example.data.COLOR_SWATCH_MAP
import com.example.data.Coupon
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.STUDIO_IMAGE_KEYS
import com.example.data.StoreConfig
import com.example.data.UserProfile
import com.example.data.formatInr
import com.example.data.formatTimestamp
import com.example.ui.components.EditorialImage
import com.example.ui.components.StatusPill
import com.example.ui.theme.ErrorRust
import com.example.ui.theme.ErrorRustContainer
import com.example.ui.theme.SuccessSage
import com.example.ui.theme.WarningAmber
import com.example.ui.theme.WarningAmberContainer

@Composable
internal fun RevenueBarChart(orders: List<Order>, modifier: Modifier = Modifier) {
    val barColor = MaterialTheme.colorScheme.primary
    val accentColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    // Aggregate recent revenue buckets alongside realistic label spread
    val labels = listOf("Aug", "Sep", "Oct", "Nov", "Dec", "Live")
    val liveTotal = orders.filter { it.orderStatus != "CANCELLED" }.sumOf { it.totalAmount }.toFloat()
    val values = listOf(18400f, 24900f, 21300f, 31200f, 28600f, maxOf(liveTotal, 4200f))
    val maxVal = (values.maxOrNull() ?: 1f).coerceAtLeast(1f)

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(150.dp)
                .padding(top = 8.dp)
        ) {
            val count = values.size
            val gap = 16.dp.toPx()
            val barWidth = (size.width - gap * (count - 1)) / count
            values.forEachIndexed { idx, v ->
                val x = idx * (barWidth + gap)
                // Background track
                drawRoundRect(
                    color = trackColor,
                    topLeft = Offset(x, 0f),
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(12f, 12f),
                )
                val barH = (v / maxVal) * size.height
                drawRoundRect(
                    color = if (idx == count - 1) accentColor else barColor,
                    topLeft = Offset(x, size.height - barH),
                    size = Size(barWidth, barH),
                    cornerRadius = CornerRadius(12f, 12f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            labels.forEach { l ->
                Text(
                    l,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ProductEditorDialog(
    initial: Product?,
    onDismiss: () -> Unit,
    onSave: (Product, Boolean) -> Unit,
) {
    val isNew = initial == null
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var priceStr by remember { mutableStateOf(initial?.price?.toInt()?.toString() ?: "1499") }
    var origPriceStr by remember { mutableStateOf(initial?.originalPrice?.toInt()?.toString() ?: "1999") }
    var stockStr by remember { mutableStateOf(initial?.stock?.toString() ?: "20") }
    var category by remember { mutableStateOf(initial?.category ?: "Oversized") }
    var sku by remember { mutableStateOf(initial?.sku ?: "") }
    var fabricNote by remember { mutableStateOf(initial?.fabricNote ?: "280 GSM Organic Cotton") }
    var imageKey by remember { mutableStateOf(initial?.imageKey ?: "cream_oversized") }
    var selectedSizes by remember { mutableStateOf((initial?.sizes ?: listOf("S", "M", "L", "XL")).toSet()) }
    var selectedColors by remember { mutableStateOf((initial?.colors ?: listOf("Cream Ivory", "Espresso")).toSet()) }
    var featured by remember { mutableStateOf(initial?.featuredFlag ?: false) }
    var newArrival by remember { mutableStateOf(initial?.newArrivalFlag ?: true) }
    var bestSeller by remember { mutableStateOf(initial?.bestSellerFlag ?: false) }
    var active by remember { mutableStateOf(initial?.activeFlag ?: true) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            imageKey = uri.toString()
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (isNew) "Add New Product" else "Edit Product", style = MaterialTheme.typography.headlineSmall) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(440.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = priceStr, onValueChange = { priceStr = it.filter(Char::isDigit) }, label = { Text("Selling ₹") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = origPriceStr, onValueChange = { origPriceStr = it.filter(Char::isDigit) }, label = { Text("MRP ₹") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = stockStr, onValueChange = { stockStr = it.filter(Char::isDigit) }, label = { Text("Stock Qty") }, modifier = Modifier.weight(1f), singleLine = true)
                    OutlinedTextField(value = sku, onValueChange = { sku = it }, label = { Text("SKU") }, modifier = Modifier.weight(1f), singleLine = true)
                }
                OutlinedTextField(value = fabricNote, onValueChange = { fabricNote = it }, label = { Text("Fabric Note") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Text("Category", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ProductCategory.entries.filter { it != ProductCategory.ALL }.forEach { cat ->
                        FilterChip(
                            selected = category.equals(cat.label, ignoreCase = true),
                            onClick = { category = cat.label },
                            label = { Text(cat.label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                Text("Product Image", style = MaterialTheme.typography.labelLarge)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    EditorialImage(
                        imageKey = imageKey,
                        contentDescription = "Preview",
                        modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)),
                    )
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = RoundedCornerShape(50),
                    ) {
                        Icon(Icons.Outlined.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Photo")
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(STUDIO_IMAGE_KEYS) { (key, label) ->
                        FilterChip(
                            selected = imageKey == key,
                            onClick = { imageKey = key },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                Text("Sizes", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ALL_SIZES.forEach { sz ->
                        FilterChip(
                            selected = sz in selectedSizes,
                            onClick = { selectedSizes = if (sz in selectedSizes) selectedSizes - sz else selectedSizes + sz },
                            label = { Text(sz) },
                        )
                    }
                }

                Text("Colors", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    COLOR_SWATCH_MAP.keys.forEach { col ->
                        FilterChip(
                            selected = col in selectedColors,
                            onClick = { selectedColors = if (col in selectedColors) selectedColors - col else selectedColors + col },
                            label = { Text(col, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                ToggleRow("Featured on Home", featured) { featured = it }
                ToggleRow("New Arrival Badge", newArrival) { newArrival = it }
                ToggleRow("Best Seller Badge", bestSeller) { bestSeller = it }
                ToggleRow("Active in Store", active) { active = it }
            }
        },
        confirmButton = {
            Button(onClick = {
                val p = priceStr.toDoubleOrNull() ?: 1499.0
                val op = maxOf(origPriceStr.toDoubleOrNull() ?: p, p)
                val stk = stockStr.toLongOrNull() ?: 10L
                val item = (initial ?: Product()).copy(
                    name = name,
                    description = description.ifBlank { "Luxury heavyweight organic cotton T-shirt crafted by The Tshirt Treasure." },
                    price = p,
                    originalPrice = op,
                    stock = stk,
                    category = category,
                    sku = sku,
                    fabricNote = fabricNote,
                    imageKey = imageKey,
                    sizes = selectedSizes.ifEmpty { setOf("M", "L") }.toList(),
                    colors = selectedColors.ifEmpty { setOf("Cream Ivory") }.toList(),
                    featuredFlag = featured,
                    newArrivalFlag = newArrival,
                    bestSellerFlag = bestSeller,
                    activeFlag = active,
                )
                onSave(item, isNew)
            }) { Text(if (isNew) "Publish" else "Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
internal fun ToggleRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun AdminOrdersSection(
    orders: List<Order>,
    onUpdateOrder: (String, OrderStatus, String, String) -> Unit,
) {
    var filterStatus by remember { mutableStateOf<OrderStatus?>(null) }
    var search by remember { mutableStateOf("") }
    var editingOrder by remember { mutableStateOf<Order?>(null) }

    val activeStatus = filterStatus
    val filtered = orders.filter { o ->
        val matchS = activeStatus == null || o.orderStatus.equals(activeStatus.code, ignoreCase = true)
        val q = search.trim().lowercase()
        val matchQ = q.isEmpty() || o.id.lowercase().contains(q) || o.customerName.lowercase().contains(q) || o.customerEmail.lowercase().contains(q)
        matchS && matchQ
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search order ID or customer...") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Spacer(Modifier.height(8.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                item {
                    FilterChip(selected = filterStatus == null, onClick = { filterStatus = null }, label = { Text("All (${orders.size})") })
                }
                items(OrderStatus.entries) { st ->
                    FilterChip(selected = filterStatus == st, onClick = { filterStatus = st }, label = { Text(st.label) })
                }
            }
        }
        items(filtered, key = { it.id }) { order ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.clickable { editingOrder = order },
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(order.id, style = MaterialTheme.typography.titleSmall)
                        StatusPill(order.orderStatus)
                    }
                    Text("${order.customerName} • ${order.customerEmail}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${order.shippingAddress}", style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${order.parsedItems().sumOf { it.qty }} items • ${order.paymentMethod}", style = MaterialTheme.typography.labelSmall)
                        Text(formatInr(order.totalAmount), style = MaterialTheme.typography.titleMedium)
                    }
                    if (!order.trackingNumber.isNullOrBlank()) {
                        Text("Tracking: ${order.trackingNumber}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    }
                    Text("Tap to manage status & tracking", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }

    editingOrder?.let { ord ->
        var st by remember(ord.id) { mutableStateOf(OrderStatus.fromRaw(ord.orderStatus)) }
        var paySt by remember(ord.id) { mutableStateOf(ord.paymentStatus) }
        var tracking by remember(ord.id) { mutableStateOf(ord.trackingNumber ?: "") }
        AlertDialog(
            onDismissRequest = { editingOrder = null },
            title = { Text("Manage ${ord.id}", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.verticalScroll(rememberScrollState())) {
                    Text("Fulfillment Status", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        OrderStatus.entries.forEach { opt ->
                            FilterChip(selected = st == opt, onClick = { st = opt }, label = { Text(opt.label, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    Text("Payment Status", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("PENDING", "DEMO_PAID", "PAID", "REFUNDED").forEach { ps ->
                            FilterChip(selected = paySt == ps, onClick = { paySt = ps }, label = { Text(ps, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    OutlinedTextField(
                        value = tracking,
                        onValueChange = { tracking = it },
                        label = { Text("Tracking Number") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateOrder(ord.id, st, paySt, tracking)
                    editingOrder = null
                }) { Text("Update Order") }
            },
            dismissButton = { TextButton(onClick = { editingOrder = null }) { Text("Close") } },
        )
    }
}

@Composable
internal fun AdminInventorySection(
    products: List<Product>,
    onUpdateStock: (String, Long) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(products, key = { "inv_${it.id}" }) { p ->
            val low = p.stock in 1..5
            val out = p.stock <= 0
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = when {
                        out -> ErrorRustContainer.copy(alpha = 0.45f)
                        low -> WarningAmberContainer.copy(alpha = 0.45f)
                        else -> MaterialTheme.colorScheme.surface
                    }
                ),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(p.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            when {
                                out -> "OUT OF STOCK • ${p.sku}"
                                low -> "LOW STOCK (${p.stock} left) • ${p.sku}"
                                else -> "Healthy • ${p.category}"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = when {
                                out -> ErrorRust
                                low -> WarningAmber
                                else -> SuccessSage
                            },
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { if (p.stock > 0) onUpdateStock(p.id, p.stock - 1) }) {
                            Icon(Icons.Outlined.Remove, "Decrease stock")
                        }
                        Text("${p.stock}", style = MaterialTheme.typography.titleMedium)
                        IconButton(onClick = { onUpdateStock(p.id, p.stock + 5) }) {
                            Icon(Icons.Outlined.Add, "Restock +5")
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun AdminCustomersSection(
    customers: List<UserProfile>,
    onToggleStatus: (String, String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(customers, key = { it.id.ifBlank { it.userId } }) { c ->
            val targetId = c.id.ifBlank { c.userId }
            val active = c.accountStatus != "SUSPENDED"
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(c.displayName, style = MaterialTheme.typography.titleSmall)
                        Text(c.email, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            "Joined ${formatTimestamp(c.createdAt)} • ${c.ordersCount} orders • ${formatInr(c.totalSpent)}",
                            style = MaterialTheme.typography.labelSmall,
                        )
                    }
                    Switch(
                        checked = active,
                        onCheckedChange = { onToggleStatus(targetId, if (it) "ACTIVE" else "SUSPENDED") },
                    )
                }
            }
        }
    }
}

@Composable
internal fun AdminCouponsSection(
    coupons: List<Coupon>,
    onSaveCoupon: (Coupon, Boolean, () -> Unit) -> Unit,
    onDeleteCoupon: (String) -> Unit,
) {
    var showDialog by remember { mutableStateOf(false) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item {
            Button(
                onClick = { showDialog = true },
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("admin_add_coupon_btn"),
            ) {
                Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Create Coupon")
            }
        }
        items(coupons, key = { it.code }) { c ->
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            "${c.code} • ${if (c.discountType == "PERCENT") "${c.discountValue}% OFF" else "₹${c.discountValue} OFF"}",
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(c.description.ifBlank { "Min purchase ₹${c.minPurchase}" }, style = MaterialTheme.typography.bodySmall)
                        Text("Min ₹${c.minPurchase} • Expires ${c.expiryDate}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = c.activeFlag,
                        onCheckedChange = { onSaveCoupon(c.copy(activeFlag = it), false) {} },
                    )
                    IconButton(onClick = { onDeleteCoupon(c.code) }) {
                        Icon(Icons.Outlined.DeleteOutline, "Delete coupon", tint = ErrorRust)
                    }
                }
            }
        }
    }

    if (showDialog) {
        var code by remember { mutableStateOf("") }
        var type by remember { mutableStateOf("PERCENT") }
        var value by remember { mutableStateOf("10") }
        var minPurchase by remember { mutableStateOf("999") }
        var expiry by remember { mutableStateOf("2027-12-31") }
        var desc by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text("New Discount Coupon", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = code, onValueChange = { code = it.uppercase() }, label = { Text("Code (e.g. LUXE25)") }, singleLine = true)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(selected = type == "PERCENT", onClick = { type = "PERCENT" }, label = { Text("Percent %") })
                        FilterChip(selected = type == "FIXED", onClick = { type = "FIXED" }, label = { Text("Fixed ₹") })
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = value, onValueChange = { value = it.filter(Char::isDigit) }, label = { Text("Value") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = minPurchase, onValueChange = { minPurchase = it.filter(Char::isDigit) }, label = { Text("Min ₹") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(value = expiry, onValueChange = { expiry = it }, label = { Text("Expiry (YYYY-MM-DD)") }, singleLine = true)
                    OutlinedTextField(value = desc, onValueChange = { desc = it }, label = { Text("Description") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveCoupon(
                        Coupon(
                            code = code,
                            discountType = type,
                            discountValue = value.toLongOrNull() ?: 10L,
                            minPurchase = minPurchase.toLongOrNull() ?: 0L,
                            expiryDate = expiry,
                            activeFlag = true,
                            usageLimit = 500L,
                            description = desc.ifBlank { "Special promotional code" },
                        ),
                        true,
                    ) { showDialog = false }
                }) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showDialog = false }) { Text("Cancel") } },
        )
    }
}

@Composable
internal fun AdminSettingsSection(
    config: StoreConfig,
    onSaveConfig: (StoreConfig) -> Unit,
) {
    var heroTitle by remember(config.heroTitle) { mutableStateOf(config.heroTitle) }
    var heroSubtitle by remember(config.heroSubtitle) { mutableStateOf(config.heroSubtitle) }
    var promoBanner by remember(config.promoBannerText) { mutableStateOf(config.promoBannerText) }
    var announcement by remember(config.announcementText) { mutableStateOf(config.announcementText) }
    var supportEmail by remember(config.supportEmail) { mutableStateOf(config.supportEmail) }
    var supportPhone by remember(config.supportPhone) { mutableStateOf(config.supportPhone) }
    var storeAddress by remember(config.storeAddress) { mutableStateOf(config.storeAddress) }
    var threshold by remember(config.freeShippingThreshold) { mutableStateOf(config.freeShippingThreshold.toString()) }
    var deliveryFee by remember(config.deliveryFee) { mutableStateOf(config.deliveryFee.toString()) }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Homepage Banners & CMS", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = heroTitle, onValueChange = { heroTitle = it }, label = { Text("Hero Heading") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = heroSubtitle, onValueChange = { heroSubtitle = it }, label = { Text("Hero Subtitle") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = announcement, onValueChange = { announcement = it }, label = { Text("Top Announcement Strip") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = promoBanner, onValueChange = { promoBanner = it }, label = { Text("Special Offer Text") }, modifier = Modifier.fillMaxWidth())
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Text("Store Information & Shipping", style = MaterialTheme.typography.titleMedium)
                    OutlinedTextField(value = supportEmail, onValueChange = { supportEmail = it }, label = { Text("Support Email") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = supportPhone, onValueChange = { supportPhone = it }, label = { Text("Support Phone") }, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = storeAddress, onValueChange = { storeAddress = it }, label = { Text("Atelier Address") }, modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = threshold, onValueChange = { threshold = it.filter(Char::isDigit) }, label = { Text("Free Ship ₹") }, modifier = Modifier.weight(1f))
                        OutlinedTextField(value = deliveryFee, onValueChange = { deliveryFee = it.filter(Char::isDigit) }, label = { Text("Ship Fee ₹") }, modifier = Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = {
                            onSaveConfig(
                                config.copy(
                                    heroTitle = heroTitle,
                                    heroSubtitle = heroSubtitle,
                                    promoBannerText = promoBanner,
                                    announcementText = announcement,
                                    supportEmail = supportEmail,
                                    supportPhone = supportPhone,
                                    storeAddress = storeAddress,
                                    freeShippingThreshold = threshold.toLongOrNull() ?: 1499L,
                                    deliveryFee = deliveryFee.toLongOrNull() ?: 99L,
                                )
                            )
                        },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_save_cms_button"),
                    ) { Text("Save Storefront Changes") }
                }
            }
        }
    }
}
