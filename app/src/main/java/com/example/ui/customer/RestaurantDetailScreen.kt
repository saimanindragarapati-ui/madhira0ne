package com.example.ui.customer

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CustomerUiState
import com.example.viewmodel.MadhiraViewModel

@Composable
fun RestaurantDetailScreen(
    business: Business,
    products: List<Product>,
    customerState: CustomerUiState,
    viewModel: MadhiraViewModel,
    onBack: () -> Unit,
    onOpenCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val businessProducts = remember(products, business.id) {
        products.filter { it.businessId == business.id }
    }

    val categories = remember(businessProducts) {
        businessProducts.map { it.category }.distinct()
    }

    var selectedMenuCategory by remember { mutableStateOf(categories.firstOrNull() ?: "") }
    var vegOnlyFilter by remember { mutableStateOf(false) }

    val displayedProducts = remember(businessProducts, selectedMenuCategory, vegOnlyFilter) {
        businessProducts.filter {
            (selectedMenuCategory.isEmpty() || it.category == selectedMenuCategory) &&
                    (!vegOnlyFilter || it.isVeg)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            // Hero Header
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(Slate900, Slate800)
                            )
                        )
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(8.dp)
                            .testTag("back_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp)
                    ) {
                        Text(
                            text = business.name,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${business.cuisine} • ${business.address}",
                            fontSize = 12.sp,
                            color = Slate200
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            RatingBadge(rating = business.rating, reviewCount = business.reviewCount)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "⏱️ ${business.basePrepTimeMinutes} mins delivery",
                                fontSize = 12.sp,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            // Offers Banner inside store
            if (business.bannerOffer.isNotEmpty()) {
                item {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        color = MadhiraOrangeLight,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🎁 OFFER: ${business.bannerOffer}. Apply code MADHIRAONE at checkout.",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MadhiraOrangeDark
                            )
                        }
                    }
                }
            }

            // Filters & Menu Categories Tabs
            item {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "MENU ITEMS",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Slate700
                        )

                        // Veg Only Toggle
                        FilterChip(
                            selected = vegOnlyFilter,
                            onClick = { vegOnlyFilter = !vegOnlyFilter },
                            label = { Text("Veg Only", fontSize = 11.sp) },
                            leadingIcon = { VegNonVegBadge(isVeg = true) },
                            modifier = Modifier.testTag("veg_only_filter")
                        )
                    }

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedMenuCategory.isEmpty(),
                                onClick = { selectedMenuCategory = "" },
                                label = { Text("All (${businessProducts.size})") }
                            )
                        }
                        items(categories) { cat ->
                            FilterChip(
                                selected = selectedMenuCategory == cat,
                                onClick = { selectedMenuCategory = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }

            // Products List
            items(displayedProducts) { product ->
                val cartItem = customerState.cartItems.firstOrNull { it.product.id == product.id }
                ProductRowItem(
                    product = product,
                    cartQuantity = cartItem?.quantity ?: 0,
                    onAddToCart = { viewModel.addToCart(product, business) },
                    onIncrease = { cartItem?.let { viewModel.updateCartItemQuantity(it, 1) } ?: viewModel.addToCart(product, business) },
                    onDecrease = { cartItem?.let { viewModel.updateCartItemQuantity(it, -1) } },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
                HorizontalDivider(color = Slate200, modifier = Modifier.padding(horizontal = 16.dp))
            }
        }

        // Sticky Bottom Cart Bar
        if (customerState.cartItems.isNotEmpty()) {
            StickyCartBar(
                cartItemsCount = customerState.cartItems.sumOf { it.quantity },
                subtotal = customerState.pricing.subtotal,
                storeName = customerState.cartBusiness?.name ?: business.name,
                onViewCart = onOpenCart,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            )
        }
    }
}

@Composable
fun ProductRowItem(
    product: Product,
    cartQuantity: Int,
    onAddToCart: () -> Unit,
    onIncrease: () -> Unit,
    onDecrease: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            VegNonVegBadge(isVeg = product.isVeg)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = product.name,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (product.discountPrice != null && product.discountPrice < product.price) {
                    Text(
                        text = "₹${product.discountPrice.toInt()}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MadhiraOrangeDark
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "₹${product.price.toInt()}",
                        fontSize = 12.sp,
                        color = Slate400,
                        textDecoration = TextDecoration.LineThrough
                    )
                } else {
                    Text(
                        text = "₹${product.price.toInt()}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Slate900
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = product.description,
                fontSize = 12.sp,
                color = Slate600,
                maxLines = 2
            )
        }

        Spacer(modifier = Modifier.width(16.dp))

        // Add / Stepper CTA
        Box(
            modifier = Modifier.width(100.dp),
            contentAlignment = Alignment.Center
        ) {
            if (cartQuantity > 0) {
                QuantityStepper(
                    quantity = cartQuantity,
                    onIncrease = onIncrease,
                    onDecrease = onDecrease
                )
            } else {
                Button(
                    onClick = onAddToCart,
                    colors = ButtonDefaults.buttonColors(containerColor = MadhiraOrangeLight),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, MadhiraOrangePrimary),
                    modifier = Modifier.testTag("add_button_${product.id}")
                ) {
                    Text(
                        text = "ADD",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = MadhiraOrangeDark
                    )
                }
            }
        }
    }
}
