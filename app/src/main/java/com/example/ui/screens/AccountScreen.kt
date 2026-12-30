package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.Order
import com.example.data.OrderStatus
import com.example.data.Product
import com.example.data.SavedAddress
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WishlistItem
import com.example.data.formatInr
import com.example.data.formatTimestamp
import com.example.ui.components.EditorialImage
import com.example.ui.components.EmptyStateView
import com.example.ui.components.StatusPill
import com.example.ui.theme.ErrorRust
import com.example.ui.theme.SuccessSage

@Composable
fun AccountScreen(
    userProfile: UserProfile?,
    userEmail: String,
    userDisplayName: String,
    isAdmin: Boolean,
    ordersState: UiState<List<Order>>,
    wishlist: List<WishlistItem>,
    savedAddresses: List<SavedAddress>,
    allProducts: List<Product>,
    onOpenAdmin: () -> Unit,
    onUpdateProfile: (String, String) -> Unit,
    onCancelOrder: (String) -> Unit,
    onOpenProduct: (Product) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onAddToCart: (Product) -> Unit,
    onSaveAddress: (SavedAddress, () -> Unit) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    initialTab: Int = 0,
) {
    var selectedTab by remember(initialTab) { mutableIntStateOf(initialTab) }
    var showEditProfile by remember { mutableStateOf(false) }
    var showAddAddress by remember { mutableStateOf(false) }

    val displayName = userProfile?.displayName?.ifBlank { userDisplayName } ?: userDisplayName.ifBlank { "Member" }
    val phone = userProfile?.phone ?: ""

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Profile Header
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Surface(
                        modifier = Modifier.size(56.dp),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = displayName.take(1).uppercase(),
                                style = MaterialTheme.typography.headlineMedium,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            userEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(onClick = { showEditProfile = true }) {
                        Icon(Icons.Outlined.Edit, "Edit profile", tint = MaterialTheme.colorScheme.onPrimary)
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (isAdmin) {
                        Button(
                            onClick = onOpenAdmin,
                            shape = RoundedCornerShape(50),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                            modifier = Modifier.weight(1f).testTag("open_admin_dashboard_button"),
                        ) {
                            Icon(Icons.Outlined.AdminPanelSettings, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Admin Studio")
                        }
                    }
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.5f)),
                        modifier = Modifier.testTag("sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.Logout, null, tint = MaterialTheme.colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Sign Out", color = MaterialTheme.colorScheme.onPrimary)
                    }
                }
            }
        }

        // Tabs
        val tabs = listOf("Orders", "Wishlist", "Addresses")
        SecondaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.background,
        ) {
            tabs.forEachIndexed { idx, label ->
                Tab(
                    selected = selectedTab == idx,
                    onClick = { selectedTab = idx },
                    text = { Text(label, style = MaterialTheme.typography.titleSmall) },
                )
            }
        }

        // Tab content
        when (selectedTab) {
            0 -> OrdersTab(ordersState = ordersState, onCancelOrder = onCancelOrder)
            1 -> WishlistTab(
                wishlist = wishlist,
                allProducts = allProducts,
                onOpenProduct = onOpenProduct,
                onToggleWishlist = onToggleWishlist,
                onAddToCart = onAddToCart,
            )
            2 -> AddressesTab(
                addresses = savedAddresses,
                onAddClick = { showAddAddress = true },
                onDelete = onDeleteAddress,
            )
        }
    }

    if (showEditProfile) {
        var nameInput by remember { mutableStateOf(displayName) }
        var phoneInput by remember { mutableStateOf(phone) }
        AlertDialog(
            onDismissRequest = { showEditProfile = false },
            title = { Text("Edit Profile", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = nameInput, onValueChange = { nameInput = it }, label = { Text("Display Name") }, singleLine = true)
                    OutlinedTextField(value = phoneInput, onValueChange = { phoneInput = it }, label = { Text("Phone Number") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onUpdateProfile(nameInput, phoneInput)
                    showEditProfile = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditProfile = false }) { Text("Cancel") }
            },
        )
    }

    if (showAddAddress) {
        var label by remember { mutableStateOf("Home") }
        var fullName by remember { mutableStateOf(displayName) }
        var addrPhone by remember { mutableStateOf(phone) }
        var street by remember { mutableStateOf("") }
        var city by remember { mutableStateOf("") }
        var state by remember { mutableStateOf("") }
        var postal by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showAddAddress = false },
            title = { Text("Add Delivery Address", style = MaterialTheme.typography.headlineSmall) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (Home / Work)") }, singleLine = true)
                    OutlinedTextField(value = fullName, onValueChange = { fullName = it }, label = { Text("Full Name") }, singleLine = true)
                    OutlinedTextField(value = addrPhone, onValueChange = { addrPhone = it }, label = { Text("Phone") }, singleLine = true)
                    OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("Street Address") })
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, modifier = Modifier.weight(1f), singleLine = true)
                        OutlinedTextField(value = state, onValueChange = { state = it }, label = { Text("State") }, modifier = Modifier.weight(1f), singleLine = true)
                    }
                    OutlinedTextField(value = postal, onValueChange = { postal = it }, label = { Text("PIN / Postal Code") }, singleLine = true)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSaveAddress(
                        SavedAddress(
                            label = label,
                            fullName = fullName,
                            phone = addrPhone,
                            street = street,
                            city = city,
                            state = state,
                            postalCode = postal,
                            country = "India",
                            defaultFlag = savedAddresses.isEmpty(),
                        )
                    ) { showAddAddress = false }
                }) { Text("Save Address") }
            },
            dismissButton = {
                TextButton(onClick = { showAddAddress = false }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun OrdersTab(
    ordersState: UiState<List<Order>>,
    onCancelOrder: (String) -> Unit,
) {
    when (ordersState) {
        is UiState.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        is UiState.Error -> EmptyStateView(
            icon = Icons.Outlined.Inventory2,
            title = "Couldn't load orders",
            subtitle = ordersState.message,
        )
        is UiState.Success -> {
            if (ordersState.data.isEmpty()) {
                EmptyStateView(
                    icon = Icons.Outlined.LocalShipping,
                    title = "No orders yet",
                    subtitle = "Your placed orders and live delivery tracking will appear here.",
                )
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(ordersState.data, key = { it.id }) { order ->
                        val parsedStatus = OrderStatus.fromRaw(order.orderStatus)
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(order.id, style = MaterialTheme.typography.titleSmall)
                                    StatusPill(order.orderStatus)
                                }
                                Text(
                                    "${formatTimestamp(order.createdAt)} • ${order.paymentMethod} (${order.paymentStatus})",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                // Visual Order Tracking Stepper
                                if (parsedStatus != OrderStatus.CANCELLED) {
                                    val steps = listOf("Pending", "Confirmed", "Shipped", "Delivered")
                                    val activeIndex = when (parsedStatus) {
                                        OrderStatus.PENDING -> 0
                                        OrderStatus.CONFIRMED, OrderStatus.PROCESSING -> 1
                                        OrderStatus.SHIPPED -> 2
                                        OrderStatus.DELIVERED -> 3
                                        OrderStatus.CANCELLED -> -1
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        steps.forEachIndexed { i, label ->
                                            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(10.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (i <= activeIndex) SuccessSage else MaterialTheme.colorScheme.outlineVariant
                                                        )
                                                )
                                                Spacer(Modifier.height(3.dp))
                                                Text(
                                                    label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (i <= activeIndex) SuccessSage else MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                        }
                                    }
                                }
                                if (!order.trackingNumber.isNullOrBlank()) {
                                    Text(
                                        "Tracking #: ${order.trackingNumber}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.secondary,
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                order.parsedItems().forEach { snap ->
                                    Text(
                                        "• ${snap.qty}× ${snap.name} (${snap.size}, ${snap.color})",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(formatInr(order.totalAmount), style = MaterialTheme.typography.titleMedium)
                                    if (parsedStatus == OrderStatus.PENDING || parsedStatus == OrderStatus.CONFIRMED) {
                                        TextButton(onClick = { onCancelOrder(order.id) }) {
                                            Text("Cancel Order", color = ErrorRust)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WishlistTab(
    wishlist: List<WishlistItem>,
    allProducts: List<Product>,
    onOpenProduct: (Product) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onAddToCart: (Product) -> Unit,
) {
    if (wishlist.isEmpty()) {
        EmptyStateView(
            icon = Icons.Outlined.FavoriteBorder,
            title = "Wishlist is empty",
            subtitle = "Tap the heart on any T-shirt to save it for later.",
        )
        return
    }
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        items(wishlist, key = { it.productId }) { item ->
            val resolved = allProducts.firstOrNull { it.id == item.productId }
                ?: Product(
                    id = item.productId,
                    name = item.productName,
                    price = item.price,
                    originalPrice = item.originalPrice,
                    imageKey = item.imageKey,
                    category = item.category,
                    stock = 10,
                )
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOpenProduct(resolved) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    EditorialImage(
                        imageKey = item.imageKey,
                        contentDescription = item.productName,
                        modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.productName, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                        Text(formatInr(item.price), style = MaterialTheme.typography.titleMedium)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        IconButton(onClick = { onToggleWishlist(resolved) }) {
                            Icon(Icons.Outlined.DeleteOutline, "Remove", tint = ErrorRust)
                        }
                        Button(onClick = { onAddToCart(resolved) }, shape = RoundedCornerShape(50), contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                            Text("Add", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddressesTab(
    addresses: List<SavedAddress>,
    onAddClick: () -> Unit,
    onDelete: (String) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            OutlinedButton(
                onClick = onAddClick,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(Icons.Outlined.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add New Address")
            }
        }
        if (addresses.isEmpty()) {
            item {
                EmptyStateView(
                    icon = Icons.Outlined.Place,
                    title = "No saved addresses",
                    subtitle = "Save your home or studio address for faster checkout.",
                )
            }
        } else {
            items(addresses, key = { it.id }) { addr ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top,
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("${addr.label} • ${addr.fullName}", style = MaterialTheme.typography.titleSmall)
                            Text("${addr.street}, ${addr.city}, ${addr.state} ${addr.postalCode}", style = MaterialTheme.typography.bodySmall)
                            Text(addr.phone, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { onDelete(addr.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, "Delete address", tint = ErrorRust)
                        }
                    }
                }
            }
        }
    }
}
