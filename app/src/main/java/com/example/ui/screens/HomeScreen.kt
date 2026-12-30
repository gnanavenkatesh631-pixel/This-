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
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.LocalOffer
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Place
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CatalogDefaults
import com.example.data.Coupon
import com.example.data.Product
import com.example.data.ProductCategory
import com.example.data.StoreConfig
import com.example.data.WishlistItem
import com.example.ui.components.EditorialImage
import com.example.ui.components.ProductCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.TreasureBrandMark
import com.example.ui.theme.CognacAccent

@Composable
fun HomeScreen(
    config: StoreConfig,
    products: List<Product>,
    wishlist: List<WishlistItem>,
    coupons: List<Coupon>,
    userEmail: String,
    newsletterSubscribed: Boolean,
    isAdmin: Boolean,
    onShopNow: () -> Unit,
    onSelectCategory: (ProductCategory) -> Unit,
    onProductClick: (Product) -> Unit,
    onToggleWishlist: (Product) -> Unit,
    onAddToCart: (Product) -> Unit,
    onApplyCoupon: (String) -> Unit,
    onSubscribeNewsletter: (String) -> Unit,
    onOpenAdmin: () -> Unit,
    onOpenDemo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val wishlistIds = remember(wishlist) { wishlist.map { it.productId }.toSet() }
    val featured = remember(products) { products.filter { it.featuredFlag }.ifEmpty { products.take(4) } }
    val newArrivals = remember(products) { products.filter { it.newArrivalFlag }.ifEmpty { products.take(4) } }
    val bestSellers = remember(products) { products.filter { it.bestSellerFlag }.ifEmpty { products.take(4) } }
    var emailInput by remember(userEmail) { mutableStateOf(userEmail) }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(bottom = 32.dp),
    ) {
        // Announcement strip
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary)
                    .padding(horizontal = 16.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = config.announcementText.uppercase(),
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        // Top editorial brand bar + search shortcut
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TreasureBrandMark(compact = true)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onOpenDemo)
                            .testTag("home_demo_chip"),
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    ) {
                        Text(
                            text = "DEMO",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        )
                    }
                    if (isAdmin) {
                        Surface(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clickable(onClick = onOpenAdmin)
                                .testTag("home_admin_chip"),
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)),
                        ) {
                            Text(
                                text = "ADMIN",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .size(48.dp)
                            .clickable(onClick = onShopNow)
                            .testTag("home_search_button"),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "Search catalog",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
        }

        // Hero Editorial Campaign Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(340.dp)
                    .clip(RoundedCornerShape(24.dp))
            ) {
                EditorialImage(
                    imageKey = "hero_editorial",
                    contentDescription = "Wear Your Style campaign banner",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0f to Color(0xFF1A120D).copy(alpha = 0.85f),
                                0.58f to Color(0xFF1A120D).copy(alpha = 0.40f),
                                1f to Color.Transparent,
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement = Arrangement.Bottom,
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFFFBF7F2).copy(alpha = 0.18f),
                        border = BorderStroke(1.dp, Color(0xFFFBF7F2).copy(alpha = 0.4f)),
                    ) {
                        Text(
                            text = "AUTUMN / WINTER EDIT",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
                            color = Color(0xFFFBF7F2),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = config.heroTitle,
                        style = MaterialTheme.typography.displayMedium,
                        color = Color(0xFFFBF7F2),
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = config.heroSubtitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = Color(0xFFEFE6DA),
                    )
                    Spacer(Modifier.height(18.dp))
                    Button(
                        onClick = onShopNow,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFFBF7F2),
                            contentColor = Color(0xFF231A14),
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
                        modifier = Modifier.testTag("hero_shop_now_button"),
                    ) {
                        Text("Shop Now", style = MaterialTheme.typography.labelLarge)
                        Spacer(Modifier.width(8.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }

        // Shop by Category
        item {
            SectionHeader(
                eyebrow = "Curated Wardrobe",
                title = "Shop by Category",
                actionLabel = "View All",
                onActionClick = { onSelectCategory(ProductCategory.ALL) },
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(12.dp))
            val categories = listOf(
                Triple(ProductCategory.MENS, "Men's", "espresso_heavy"),
                Triple(ProductCategory.WOMENS, "Women's", "hero_editorial"),
                Triple(ProductCategory.OVERSIZED, "Oversized", "cream_oversized"),
                Triple(ProductCategory.PRINTED, "Printed", "obsidian_graphic"),
                Triple(ProductCategory.GRAPHIC, "Graphic", "obsidian_graphic"),
                Triple(ProductCategory.PLAIN, "Plain", "cream_oversized"),
                Triple(ProductCategory.PREMIUM, "Premium", "collection_banner"),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(categories) { (cat, label, imgKey) ->
                    Card(
                        modifier = Modifier
                            .width(126.dp)
                            .testTag("category_card_${cat.name}")
                            .clickable { onSelectCategory(cat) },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    ) {
                        Column {
                            EditorialImage(
                                imageKey = imgKey,
                                contentDescription = label,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f),
                            )
                            Text(
                                text = label,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }

        // Featured Products
        item {
            SectionHeader(
                eyebrow = "Editorial Picks",
                title = "Featured Pieces",
                actionLabel = "Shop All",
                onActionClick = onShopNow,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(featured, key = { "feat_${it.id}" }) { product ->
                    ProductCard(
                        product = product,
                        isWishlisted = product.id in wishlistIds,
                        onCardClick = { onProductClick(product) },
                        onWishlistClick = { onToggleWishlist(product) },
                        onAddToCartClick = { onAddToCart(product) },
                        modifier = Modifier.width(205.dp),
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
        }

        // Special Offer / Promo Banner
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(
                            imageVector = Icons.Outlined.LocalOffer,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "LIMITED PRIVILEGE OFFER",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.5.sp),
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = config.promoBannerText,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(Modifier.height(14.dp))
                    val promoCoupon = coupons.firstOrNull { it.activeFlag } ?: CatalogDefaults.starterCoupons.first()
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary),
                        ) {
                            Text(
                                text = promoCoupon.code,
                                style = MaterialTheme.typography.labelLarge.copy(letterSpacing = 1.5.sp),
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            )
                        }
                        Button(
                            onClick = { onApplyCoupon(promoCoupon.code) },
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("home_apply_coupon_button"),
                        ) {
                            Text("Apply Code")
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }

        // New Arrivals
        item {
            SectionHeader(
                eyebrow = "Just Landed",
                title = "New Arrivals",
                actionLabel = "Explore",
                onActionClick = onShopNow,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                items(newArrivals, key = { "new_${it.id}" }) { product ->
                    ProductCard(
                        product = product,
                        isWishlisted = product.id in wishlistIds,
                        onCardClick = { onProductClick(product) },
                        onWishlistClick = { onToggleWishlist(product) },
                        onAddToCartClick = { onAddToCart(product) },
                        modifier = Modifier.width(195.dp),
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
        }

        // Heritage Collection Editorial Split Banner
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(200.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .clickable { onSelectCategory(ProductCategory.PREMIUM) }
            ) {
                EditorialImage(
                    imageKey = "collection_banner",
                    contentDescription = "Heritage Quartet Premium Collection",
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to Color.Transparent,
                                1f to Color(0xFF1A120D).copy(alpha = 0.85f),
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(20.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Outlined.AutoAwesome, null, tint = Color(0xFFD9C3A8), modifier = Modifier.size(16.dp))
                        Text(
                            "PREMIUM COLLECTION",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                            color = Color(0xFFD9C3A8),
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "The Heritage Quartet",
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color(0xFFFBF7F2),
                    )
                }
            }
            Spacer(Modifier.height(28.dp))
        }

        // Best Sellers
        item {
            SectionHeader(
                eyebrow = "Most Coveted",
                title = "Best Sellers",
                actionLabel = "See All",
                onActionClick = onShopNow,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(12.dp))
            Column(
                modifier = Modifier.padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                bestSellers.take(4).chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        pair.forEach { prod ->
                            ProductCard(
                                product = prod,
                                isWishlisted = prod.id in wishlistIds,
                                onCardClick = { onProductClick(prod) },
                                onWishlistClick = { onToggleWishlist(prod) },
                                onAddToCartClick = { onAddToCart(prod) },
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (pair.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }

        // Customer Testimonials
        item {
            SectionHeader(
                eyebrow = "Voices of Style",
                title = "Client Testimonials",
                modifier = Modifier.padding(horizontal = 16.dp),
            )
            Spacer(Modifier.height(12.dp))
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(CatalogDefaults.testimonials) { t ->
                    Card(
                        modifier = Modifier.width(270.dp),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                repeat(t.rating) {
                                    Icon(Icons.Filled.Star, null, tint = CognacAccent, modifier = Modifier.size(14.dp))
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = "\"${t.quote}\"",
                                style = MaterialTheme.typography.bodyMedium.copy(fontStyle = FontStyle.Italic),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(12.dp))
                            Text(
                                text = t.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = "${t.city} • Verified Buyer",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }

        // Newsletter Subscription
        item {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary),
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Text(
                        text = "THE TREASURE CIRCLE",
                        style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.6.sp),
                        color = Color(0xFFD9C3A8),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Private drop access & seasonal previews.",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                    )
                    Spacer(Modifier.height(14.dp))
                    if (newsletterSubscribed) {
                        Text(
                            text = "You're subscribed. Expect our next curated lookbook soon.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFE8DCCA),
                        )
                    } else {
                        OutlinedTextField(
                            value = emailInput,
                            onValueChange = { emailInput = it },
                            placeholder = { Text("Enter your email", color = Color(0xFFD8CBB9)) },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = Color(0xFFE8DCCA),
                                unfocusedBorderColor = Color(0xFF6B5849),
                                focusedTextColor = Color(0xFFFBF7F2),
                                unfocusedTextColor = Color(0xFFFBF7F2),
                                cursorColor = Color(0xFFFBF7F2),
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("newsletter_email_input"),
                        )
                        Spacer(Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = { onSubscribeNewsletter(emailInput) },
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, Color(0xFFFBF7F2)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("newsletter_subscribe_button"),
                        ) {
                            Text(
                                "Join the Circle",
                                color = Color(0xFFFBF7F2),
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }
            Spacer(Modifier.height(28.dp))
        }

        // Atelier Footer
        item {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 20.dp, vertical = 24.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                TreasureBrandMark()
                Text(
                    text = "YOUR STYLE. YOUR STORY. YOUR TREASURE.",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.4.sp),
                    color = MaterialTheme.colorScheme.secondary,
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FooterLine(Icons.Outlined.Email, config.supportEmail)
                FooterLine(Icons.Outlined.Phone, config.supportPhone)
                FooterLine(Icons.Outlined.Place, config.storeAddress)
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "© 2026 The Tshirt Treasure Atelier. All rights reserved.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun FooterLine(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
    }
}
