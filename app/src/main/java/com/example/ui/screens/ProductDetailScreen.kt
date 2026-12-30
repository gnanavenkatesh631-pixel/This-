package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Straighten
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.COLOR_SWATCH_MAP
import com.example.data.Product
import com.example.data.ProductReview
import com.example.data.WishlistItem
import com.example.data.formatInr
import com.example.data.formatTimestamp
import com.example.ui.components.ColorSwatchDot
import com.example.ui.components.EditorialImage
import com.example.ui.components.ProductCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.SizeGuideDialog
import com.example.ui.theme.CognacAccent
import com.example.ui.theme.ErrorRust
import com.example.ui.theme.SuccessSage
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProductDetailScreen(
    product: Product,
    relatedProducts: List<Product>,
    reviews: List<ProductReview>,
    wishlist: List<WishlistItem>,
    onBack: () -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onAddToCart: (Product, String, String, Long) -> Unit,
    onBuyNow: (Product, String, String, Long) -> Unit,
    onSubmitReview: (Long, String, () -> Unit) -> Unit,
    onSelectRelated: (Product) -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val gallery = remember(product) {
        (listOf(product.imageKey) + product.galleryKeys).distinct().ifEmpty { listOf("cream_oversized") }
    }
    val pagerState = rememberPagerState(pageCount = { gallery.size })
    var selectedSize by remember(product.id) { mutableStateOf(product.sizes.firstOrNull() ?: "M") }
    var selectedColor by remember(product.id) { mutableStateOf(product.colors.firstOrNull() ?: "Cream Ivory") }
    var quantity by remember(product.id) { mutableLongStateOf(1L) }
    var showSizeGuide by remember { mutableStateOf(false) }

    var reviewRating by remember { mutableLongStateOf(5L) }
    var reviewText by remember { mutableStateOf("") }

    val isWishlisted = wishlist.any { it.productId == product.id }
    val wishlistIds = remember(wishlist) { wishlist.map { it.productId }.toSet() }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 110.dp),
        ) {
            // Image Carousel
            item {
                Box(modifier = Modifier.fillMaxWidth().aspectRatio(0.88f)) {
                    HorizontalPager(state = pagerState, modifier = Modifier.fillMaxSize()) { page ->
                        EditorialImage(
                            imageKey = gallery[page],
                            contentDescription = "${product.name} image ${page + 1}",
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    // Top action bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("detail_back_button"),
                        ) {
                            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(38.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                        IconButton(
                            onClick = { onToggleWishlist(product) },
                            modifier = Modifier.testTag("detail_wishlist_button"),
                        ) {
                            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(38.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isWishlisted) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                        contentDescription = "Wishlist",
                                        tint = if (isWishlisted) ErrorRust else MaterialTheme.colorScheme.primary,
                                    )
                                }
                            }
                        }
                    }
                    // Page indicator dots
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        repeat(gallery.size) { index ->
                            Box(
                                modifier = Modifier
                                    .size(if (pagerState.currentPage == index) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (pagerState.currentPage == index) Color.White else Color.White.copy(alpha = 0.5f)
                                    )
                            )
                        }
                    }
                }
            }

            // Product Details body
            item {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "${product.category.uppercase()} • ${product.sku.ifBlank { "TTT-STD" }}",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.3.sp),
                            color = MaterialTheme.colorScheme.secondary,
                        )
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Icon(Icons.Filled.Star, null, tint = CognacAccent, modifier = Modifier.size(16.dp))
                            Text(
                                "${String.format(Locale.US, "%.1f", product.rating)} (${product.reviewCount + reviews.size})",
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    Text(product.name, style = MaterialTheme.typography.headlineLarge)
                    // Pricing
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            formatInr(product.price),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        if (product.originalPrice > product.price) {
                            Text(
                                formatInr(product.originalPrice),
                                style = MaterialTheme.typography.titleMedium.copy(textDecoration = TextDecoration.LineThrough),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (product.discountPercent > 0) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    "${product.discountPercent}% OFF",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    // Availability badge
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(
                            Icons.Outlined.CheckCircle,
                            null,
                            tint = if (product.stock > 5) SuccessSage else if (product.stock > 0) CognacAccent else ErrorRust,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = when {
                                product.stock <= 0 -> "Currently out of stock"
                                product.stock <= 5 -> "Only ${product.stock} left in stock — order soon"
                                else -> "In stock • ${product.fabricNote}"
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (product.stock > 0) MaterialTheme.colorScheme.onSurfaceVariant else ErrorRust,
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Size selector + guide
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Select Size", style = MaterialTheme.typography.titleMedium)
                        TextButton(onClick = { showSizeGuide = true }) {
                            Icon(Icons.Outlined.Straighten, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Size Guide")
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        product.sizes.forEach { size ->
                            val selected = selectedSize == size
                            FilterChip(
                                selected = selected,
                                onClick = { selectedSize = size },
                                label = {
                                    Text(size, modifier = Modifier.padding(horizontal = 6.dp))
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                ),
                                modifier = Modifier.testTag("size_chip_$size"),
                            )
                        }
                    }

                    // Color swatches
                    Text("Color: $selectedColor", style = MaterialTheme.typography.titleMedium)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        product.colors.forEach { colorName ->
                            ColorSwatchDot(
                                colorName = colorName,
                                selected = selectedColor == colorName,
                                colorHex = COLOR_SWATCH_MAP[colorName] ?: 0xFFCDB99E,
                                onClick = { selectedColor = colorName },
                            )
                        }
                    }

                    // Quantity stepper
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Quantity", style = MaterialTheme.typography.titleMedium)
                        Surface(
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            color = MaterialTheme.colorScheme.surface,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = { if (quantity > 1) quantity-- }) {
                                    Icon(Icons.Outlined.Remove, "Decrease quantity")
                                }
                                Text(
                                    "$quantity",
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp),
                                )
                                IconButton(onClick = { if (quantity < 10) quantity++ }) {
                                    Icon(Icons.Outlined.Add, "Increase quantity")
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Description
                    Text("Craftsmanship & Details", style = MaterialTheme.typography.titleMedium)
                    Text(
                        product.description,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Reviews section
                    Text("Customer Reviews (${reviews.size})", style = MaterialTheme.typography.headlineSmall)
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Leave a Review", style = MaterialTheme.typography.titleSmall)
                            Row {
                                (1L..5L).forEach { star ->
                                    IconButton(onClick = { reviewRating = star }) {
                                        Icon(
                                            imageVector = if (star <= reviewRating) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                            contentDescription = "Rate $star stars",
                                            tint = CognacAccent,
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = reviewText,
                                onValueChange = { reviewText = it },
                                placeholder = { Text("Share how the fit and cotton feel...") },
                                modifier = Modifier.fillMaxWidth(),
                                minLines = 2,
                                shape = RoundedCornerShape(12.dp),
                            )
                            Button(
                                onClick = {
                                    onSubmitReview(reviewRating, reviewText) {
                                        reviewText = ""
                                    }
                                },
                                enabled = reviewText.trim().length >= 3,
                                shape = RoundedCornerShape(50),
                            ) { Text("Post Review") }
                        }
                    }
                    reviews.forEach { rev ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(rev.authorName, style = MaterialTheme.typography.titleSmall)
                                    Text(formatTimestamp(rev.createdAt), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Row {
                                    repeat(rev.rating.toInt().coerceIn(1, 5)) {
                                        Icon(Icons.Filled.Star, null, tint = CognacAccent, modifier = Modifier.size(14.dp))
                                    }
                                }
                                Text(rev.comment, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // Related products
            if (relatedProducts.isNotEmpty()) {
                item {
                    SectionHeader(
                        eyebrow = "Complete the Look",
                        title = "You May Also Like",
                        modifier = Modifier.padding(horizontal = 20.dp),
                    )
                    Spacer(Modifier.height(12.dp))
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 20.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        items(relatedProducts, key = { "rel_${it.id}" }) { rel ->
                            ProductCard(
                                product = rel,
                                isWishlisted = rel.id in wishlistIds,
                                onCardClick = { onSelectRelated(rel) },
                                onWishlistClick = { onToggleWishlist(rel) },
                                onAddToCartClick = {
                                    onAddToCart(rel, rel.sizes.firstOrNull() ?: "M", rel.colors.firstOrNull() ?: "Cream Ivory", 1L)
                                },
                                modifier = Modifier.width(185.dp),
                            )
                        }
                    }
                }
            }
        }

        // Sticky Bottom CTA Bar
        Surface(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            color = MaterialTheme.colorScheme.surface,
            shadowElevation = 8.dp,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = { onAddToCart(product, selectedSize, selectedColor, quantity) },
                    enabled = product.stock > 0,
                    shape = RoundedCornerShape(50),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("detail_add_to_cart"),
                ) {
                    Text("Add to Bag")
                }
                Button(
                    onClick = { onBuyNow(product, selectedSize, selectedColor, quantity) },
                    enabled = product.stock > 0,
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                        .testTag("detail_buy_now"),
                ) {
                    Text(if (product.stock > 0) "Buy Now" else "Sold Out")
                }
            }
        }
    }

    if (showSizeGuide) {
        SizeGuideDialog(onDismiss = { showSizeGuide = false })
    }
}
