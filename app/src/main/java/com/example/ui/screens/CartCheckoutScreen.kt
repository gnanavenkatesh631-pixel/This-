package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.ShoppingBag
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
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CartItem
import com.example.data.Coupon
import com.example.data.PaymentMethod
import com.example.data.SavedAddress
import com.example.data.formatInr
import com.example.ui.components.EditorialImage
import com.example.ui.components.EmptyStateView
import com.example.ui.theme.ErrorRust
import com.example.ui.theme.SuccessSage
import com.example.viewmodel.CartTotals

@Composable
fun CartCheckoutScreen(
    cartItems: List<CartItem>,
    totals: CartTotals,
    coupons: List<Coupon>,
    savedAddresses: List<SavedAddress>,
    defaultName: String,
    defaultPhone: String,
    busy: Boolean,
    lastPlacedOrderId: String?,
    onUpdateQty: (String, Long) -> Unit,
    onRemoveItem: (String) -> Unit,
    onApplyCoupon: (String) -> Unit,
    onRemoveCoupon: () -> Unit,
    onPlaceOrder: (PaymentMethod, String, String, String) -> Unit,
    onContinueShopping: () -> Unit,
    onViewOrders: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showCheckoutForm by remember { mutableStateOf(false) }
    var couponInput by remember { mutableStateOf("") }
    var selectedPayment by remember { mutableStateOf(PaymentMethod.COD) }
    var shipName by remember(defaultName) { mutableStateOf(defaultName) }
    var shipPhone by remember(defaultPhone) { mutableStateOf(defaultPhone) }
    var shipAddress by remember(savedAddresses) {
        mutableStateOf(
            savedAddresses.firstOrNull()?.let { "${it.street}, ${it.city}, ${it.state} ${it.postalCode}" } ?: ""
        )
    }

    if (showCheckoutForm) {
        BackHandler { showCheckoutForm = false }
    }

    // Order confirmation screen
    if (lastPlacedOrderId != null) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                modifier = Modifier.size(84.dp),
                shape = CircleShape,
                color = SuccessSage.copy(alpha = 0.14f),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.CheckCircle, null, tint = SuccessSage, modifier = Modifier.size(44.dp))
                }
            }
            Spacer(Modifier.height(18.dp))
            Text("Order Confirmed", style = MaterialTheme.typography.displaySmallSafe())
            Spacer(Modifier.height(8.dp))
            Text(
                "Thank you for choosing The Tshirt Treasure. Your order has been sent to our fulfillment studio.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(16.dp))
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer,
            ) {
                Text(
                    text = "ORDER ID: $lastPlacedOrderId",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                )
            }
            Spacer(Modifier.height(28.dp))
            Button(
                onClick = onViewOrders,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text("Track My Order") }
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = onContinueShopping,
                shape = RoundedCornerShape(50),
                modifier = Modifier.fillMaxWidth().height(50.dp),
            ) { Text("Continue Shopping") }
        }
        return
    }

    if (cartItems.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center,
        ) {
            EmptyStateView(
                icon = Icons.Outlined.ShoppingBag,
                title = "Your bag is empty",
                subtitle = "Explore our curated collection of heavyweight organic cotton T-shirts.",
                actionLabel = "Explore Collection",
                onAction = onContinueShopping,
            )
        }
        return
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp, 14.dp, 16.dp, 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text("CHECKOUT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.secondary)
                    Text(
                        if (showCheckoutForm) "Shipping & Payment" else "Shopping Bag (${totals.itemCount})",
                        style = MaterialTheme.typography.headlineMedium,
                    )
                }
                if (showCheckoutForm) {
                    TextButton(onClick = { showCheckoutForm = false }) { Text("Edit Bag") }
                }
            }
        }

        if (!showCheckoutForm) {
            items(cartItems, key = { it.id }) { item ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(modifier = Modifier.padding(12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        EditorialImage(
                            imageKey = item.imageKey,
                            contentDescription = item.productName,
                            modifier = Modifier
                                .size(86.dp)
                                .clip(RoundedCornerShape(12.dp)),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.Top,
                            ) {
                                Text(
                                    item.productName,
                                    style = MaterialTheme.typography.titleSmall,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                IconButton(
                                    onClick = { onRemoveItem(item.id) },
                                    modifier = Modifier.testTag("remove_cart_${item.id}"),
                                ) {
                                    Icon(Icons.Outlined.DeleteOutline, "Remove", tint = ErrorRust, modifier = Modifier.size(18.dp))
                                }
                            }
                            Text(
                                "${item.selectedSize} • ${item.selectedColor}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(formatInr(item.price * item.quantity), style = MaterialTheme.typography.titleMedium)
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        IconButton(onClick = { onUpdateQty(item.id, item.quantity - 1) }) {
                                            Icon(Icons.Outlined.Remove, "Decrease", modifier = Modifier.size(16.dp))
                                        }
                                        Text("${item.quantity}", style = MaterialTheme.typography.labelLarge)
                                        IconButton(onClick = { onUpdateQty(item.id, item.quantity + 1) }) {
                                            Icon(Icons.Outlined.Add, "Increase", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Coupon section
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.LocalOffer, null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                            Text("Promo Code", style = MaterialTheme.typography.titleSmall)
                        }
                        if (totals.appliedCoupon != null) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = SuccessSage.copy(alpha = 0.12f),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        "${totals.appliedCoupon.code} applied (-${formatInr(totals.discountAmount)})",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = SuccessSage,
                                    )
                                    IconButton(onClick = onRemoveCoupon) {
                                        Icon(Icons.Outlined.Close, "Remove coupon", tint = SuccessSage, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        } else {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedTextField(
                                    value = couponInput,
                                    onValueChange = { couponInput = it.uppercase() },
                                    placeholder = { Text("Enter code") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f).testTag("coupon_input"),
                                )
                                Button(
                                    onClick = { onApplyCoupon(couponInput) },
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.height(52.dp).testTag("coupon_apply_button"),
                                ) { Text("Apply") }
                            }
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(coupons.filter { it.activeFlag }) { c ->
                                    Surface(
                                        onClick = {
                                            couponInput = c.code
                                            onApplyCoupon(c.code)
                                        },
                                        shape = RoundedCornerShape(50),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                    ) {
                                        Text(
                                            c.code,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Shipping Address form
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Delivery Details", style = MaterialTheme.typography.titleMedium)
                        if (savedAddresses.isNotEmpty()) {
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(savedAddresses) { addr ->
                                    Surface(
                                        onClick = {
                                            shipName = addr.fullName
                                            shipPhone = addr.phone
                                            shipAddress = "${addr.street}, ${addr.city}, ${addr.state} ${addr.postalCode}"
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer,
                                    ) {
                                        Text(
                                            "${addr.label}: ${addr.city}",
                                            style = MaterialTheme.typography.labelSmall,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        )
                                    }
                                }
                            }
                        }
                        OutlinedTextField(
                            value = shipName,
                            onValueChange = { shipName = it },
                            label = { Text("Full Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = shipPhone,
                            onValueChange = { shipPhone = it },
                            label = { Text("Phone Number") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        OutlinedTextField(
                            value = shipAddress,
                            onValueChange = { shipAddress = it },
                            label = { Text("Complete Address, City & PIN") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            // Payment Method Selection
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Payment Method", style = MaterialTheme.typography.titleMedium)
                        Text(
                            "Live Razorpay payment verification requires server-side merchant keys; Cash on Delivery & preview confirmations are active now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.height(4.dp))
                        PaymentMethod.entries.forEach { method ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { selectedPayment = method }
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(
                                    selected = selectedPayment == method,
                                    onClick = { selectedPayment = method },
                                )
                                Spacer(Modifier.width(4.dp))
                                Column {
                                    Text(method.label, style = MaterialTheme.typography.titleSmall)
                                    Text(method.subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Order Summary Card
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Order Summary", style = MaterialTheme.typography.titleMedium)
                    SummaryRow("Subtotal", formatInr(totals.subtotal))
                    if (totals.discountAmount > 0) {
                        SummaryRow("Discount", "-${formatInr(totals.discountAmount)}")
                    }
                    SummaryRow(
                        "Delivery",
                        if (totals.deliveryCharge == 0.0) "Complimentary" else formatInr(totals.deliveryCharge),
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Total", style = MaterialTheme.typography.titleLarge)
                        Text(formatInr(totals.totalAmount), style = MaterialTheme.typography.titleLarge)
                    }
                    Spacer(Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (!showCheckoutForm) {
                                showCheckoutForm = true
                            } else {
                                onPlaceOrder(selectedPayment, shipName, shipPhone, shipAddress)
                            }
                        },
                        enabled = !busy,
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("checkout_primary_button"),
                    ) {
                        if (busy) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        } else {
                            Text(
                                if (!showCheckoutForm) "Proceed to Checkout" else "Place Order • ${formatInr(totals.totalAmount)}",
                                style = MaterialTheme.typography.titleSmall,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(value, style = MaterialTheme.typography.titleSmall)
    }
}

@Composable
private fun androidx.compose.material3.Typography.displaySmallSafe() = headlineLarge
