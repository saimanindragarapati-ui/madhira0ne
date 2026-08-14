package com.example.ui.customer

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.engine.CouponEngine
import com.example.engine.MarketplaceRankingEngine
import com.example.engine.RecommendationEngine
import com.example.model.*
import com.example.ui.components.*
import com.example.ui.theme.*
import com.example.viewmodel.CustomerUiState
import com.example.viewmodel.MadhiraViewModel

@Composable
fun CustomerHomeScreen(
    viewModel: MadhiraViewModel,
    customerState: CustomerUiState,
    businesses: List<Business>,
    onOpenSearch: () -> Unit,
    onOpenCart: () -> Unit,
    onOpenServices: () -> Unit,
    modifier: Modifier = Modifier
) {
    val rankedBusinesses = remember(businesses, customerState.selectedCategory) {
        val filtered = if (customerState.selectedCategory == MarketCategory.FOOD) {
            businesses.filter { it.category == MarketCategory.FOOD }
        } else if (customerState.selectedCategory == MarketCategory.GROCERY) {
            businesses.filter { it.category == MarketCategory.GROCERY }
        } else if (customerState.selectedCategory == MarketCategory.MEDICAL) {
            businesses.filter { it.category == MarketCategory.MEDICAL }
        } else {
            businesses
        }
        MarketplaceRankingEngine.rankBusinesses(filtered).map { it.first }
    }

    val topOffers = remember(businesses) { RecommendationEngine.getTopOffers(businesses) }
    val contextual = remember(businesses) { RecommendationEngine.getContextualCollection(businesses) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 90.dp)
        ) {
            // Search Bar Trigger
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(onClick = onOpenSearch)
                        .testTag("search_trigger_bar"),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MadhiraOrangePrimary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Text(
                            text = "Search Biryani, Groceries, Medicines in Madhira...",
                            color = Slate600,
                            fontSize = 14.sp
                        )
                    }
                }
            }

            // Categories Grid / Chips
            item {
                Column(modifier = Modifier.padding(vertical = 6.dp)) {
                    Text(
                        text = "EXPLORE CATEGORIES",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate600,
                        letterSpacing = 1.sp,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )

                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(MarketCategory.values()) { cat ->
                            val isSelected = cat == customerState.selectedCategory
                            FilterChip(
                                selected = isSelected,
                                onClick = {
                                    if (cat == MarketCategory.SERVICES || cat == MarketCategory.WORKERS || cat == MarketCategory.MACHINERY || cat == MarketCategory.DELIVERY) {
                                        viewModel.selectCategory(cat)
                                        onOpenServices()
                                    } else {
                                        viewModel.selectCategory(cat)
                                    }
                                },
                                label = {
                                    Text(
                                        text = cat.displayName,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        fontSize = 12.sp
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = when (cat) {
                                            MarketCategory.FOOD -> Icons.Default.Restaurant
                                            MarketCategory.GROCERY -> Icons.Default.ShoppingCart
                                            MarketCategory.MEDICAL -> Icons.Default.LocalPharmacy
                                            MarketCategory.SHOPPING -> Icons.Default.Storefront
                                            MarketCategory.DELIVERY -> Icons.Default.LocalShipping
                                            MarketCategory.SERVICES -> Icons.Default.Build
                                            MarketCategory.WORKERS -> Icons.Default.Engineering
                                            MarketCategory.MACHINERY -> Icons.Default.Agriculture
                                        },
                                        contentDescription = cat.displayName,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (isSelected) MadhiraOrangePrimary else Slate600
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MadhiraOrangeLight,
                                    selectedLabelColor = MadhiraOrangeDark
                                ),
                                modifier = Modifier.testTag("cat_chip_${cat.name}")
                            )
                        }
                    }
                }
            }

            // Contextual Banner
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MadhiraOrangePrimary
                    )
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(MadhiraOrangePrimary, Color(0xFFFF8A65))
                                )
                            )
                            .padding(16.dp)
                    ) {
                        Column {
                            Surface(
                                shape = RoundedCornerShape(4.dp),
                                color = Color.White.copy(alpha = 0.25f)
                            ) {
                                Text(
                                    text = "MADHIRA SPECIAL",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = contextual.first,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = "Get flat 50% OFF up to ₹100 on your first order. Use code MADHIRAONE",
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                    }
                }
            }

            // Top Offers Carousel
            if (topOffers.isNotEmpty()) {
                item {
                    Column(modifier = Modifier.padding(vertical = 8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "🔥 Top Offers in Town",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(topOffers) { biz ->
                                OfferBusinessCard(
                                    business = biz,
                                    onClick = { viewModel.selectBusiness(biz) }
                                )
                            }
                        }
                    }
                }
            }

            // Ranked Stores Section Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "All Stores & Restaurants",
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "${rankedBusinesses.size} open near you",
                        fontSize = 12.sp,
                        color = Slate600
                    )
                }
            }

            // Ranked Business List
            items(rankedBusinesses) { business ->
                BusinessCardItem(
                    business = business,
                    onClick = { viewModel.selectBusiness(business) },
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
                )
            }
        }

        // Sticky Cart Bar
        if (customerState.cartItems.isNotEmpty()) {
            StickyCartBar(
                cartItemsCount = customerState.cartItems.sumOf { it.quantity },
                subtotal = customerState.pricing.subtotal,
                storeName = customerState.cartBusiness?.name ?: "Cart",
                onViewCart = onOpenCart,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            )
        }
    }
}

@Composable
fun OfferBusinessCard(
    business: Business,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .width(240.dp)
            .clickable(onClick = onClick)
            .testTag("offer_card_${business.id}"),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(
                        Brush.linearGradient(
                            listOf(MadhiraTeal, Color(0xFF065F46))
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(12.dp)
                ) {
                    Surface(
                        color = Color(0xFFFEF08A),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = business.bannerOffer,
                            color = Color(0xFF854D0E),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = business.name,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${business.basePrepTimeMinutes} mins • ₹${business.priceForTwo} for two",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 11.sp
                    )
                }
            }
        }
    }
}

@Composable
fun BusinessCardItem(
    business: Business,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("business_card_${business.id}"),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Icon Avatar / Banner
            Surface(
                modifier = Modifier
                    .size(76.dp)
                    .clip(RoundedCornerShape(10.dp)),
                color = when (business.category) {
                    MarketCategory.FOOD -> MadhiraOrangeLight
                    MarketCategory.GROCERY -> MadhiraGreenLight
                    MarketCategory.MEDICAL -> MadhiraTealLight
                    else -> Color(0xFFE0E7FF)
                }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = when (business.category) {
                            MarketCategory.FOOD -> Icons.Default.Restaurant
                            MarketCategory.GROCERY -> Icons.Default.LocalGroceryStore
                            MarketCategory.MEDICAL -> Icons.Default.LocalPharmacy
                            else -> Icons.Default.Storefront
                        },
                        contentDescription = null,
                        modifier = Modifier.size(36.dp),
                        tint = when (business.category) {
                            MarketCategory.FOOD -> MadhiraOrangePrimary
                            MarketCategory.GROCERY -> MadhiraGreen
                            MarketCategory.MEDICAL -> MadhiraTeal
                            else -> MadhiraIndigo
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Details
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = business.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    RatingBadge(rating = business.rating, reviewCount = business.reviewCount)
                }

                Spacer(modifier = Modifier.height(2.dp))

                Text(
                    text = business.cuisine,
                    fontSize = 12.sp,
                    color = Slate600,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Schedule,
                        contentDescription = null,
                        tint = Slate600,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(3.dp))
                    Text(
                        text = "${business.basePrepTimeMinutes} mins",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Slate700
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = "•", fontSize = 11.sp, color = Slate400)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "₹${business.priceForTwo} for two",
                        fontSize = 11.sp,
                        color = Slate700
                    )
                }

                if (business.bannerOffer.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Surface(
                        color = MadhiraOrangeLight,
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            text = "🏷️ ${business.bannerOffer}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MadhiraOrangeDark,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun StickyCartBar(
    cartItemsCount: Int,
    subtotal: Double,
    storeName: String,
    onViewCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onViewCart)
            .testTag("sticky_cart_bar"),
        color = MadhiraOrangePrimary,
        shape = RoundedCornerShape(16.dp),
        shadowElevation = 8.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "$cartItemsCount ITEMS • ₹${subtotal.toInt()}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp
                )
                Text(
                    text = "From $storeName",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 11.sp
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "VIEW CART",
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.width(4.dp))
                Icon(
                    imageVector = Icons.Default.ArrowForward,
                    contentDescription = "View Cart",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
