package com.example.ui.customer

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.OrderEntity
import com.example.model.*
import com.example.ui.components.RatingBadge
import com.example.ui.components.VegNonVegBadge
import com.example.ui.theme.*
import com.example.viewmodel.CustomerUiState
import com.example.viewmodel.MadhiraViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SearchScreen(
    viewModel: MadhiraViewModel,
    customerState: CustomerUiState,
    businesses: List<Business>,
    products: List<Product>,
    onSelectBusiness: (Business) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    var vegOnly by remember { mutableStateOf(false) }

    val filteredBusinesses = remember(businesses, searchQuery) {
        if (searchQuery.isBlank()) emptyList()
        else businesses.filter {
            it.name.contains(searchQuery, ignoreCase = true) ||
                    it.cuisine.contains(searchQuery, ignoreCase = true) ||
                    it.address.contains(searchQuery, ignoreCase = true)
        }
    }

    val filteredProducts = remember(products, searchQuery, vegOnly) {
        if (searchQuery.isBlank()) emptyList()
        else products.filter {
            (it.name.contains(searchQuery, ignoreCase = true) ||
                    it.description.contains(searchQuery, ignoreCase = true) ||
                    it.category.contains(searchQuery, ignoreCase = true)) &&
                    (!vegOnly || it.isVeg)
        }
    }

    val popularSearches = listOf("Biryani", "Gongura Chicken", "Ghee Dosa", "Tomatoes", "Sona Masoori Rice", "Dolo 650", "Electrician", "Shawarma")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search dishes, groceries, services...", fontSize = 13.sp) },
                        singleLine = true,
                        leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MadhiraOrangePrimary) },
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("search_input_field")
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Veg Toggle Filter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = vegOnly,
                    onClick = { vegOnly = !vegOnly },
                    label = { Text("Veg Only", fontSize = 11.sp) },
                    leadingIcon = { VegNonVegBadge(isVeg = true) }
                )
            }

            if (searchQuery.isBlank()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "POPULAR SEARCHES IN MADHIRA",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Slate600,
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(popularSearches) { tag ->
                            SuggestionChip(
                                onClick = { searchQuery = tag },
                                label = { Text(tag) }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (filteredBusinesses.isNotEmpty()) {
                        item {
                            Text(
                                text = "STORES & RESTAURANTS (${filteredBusinesses.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate600,
                                letterSpacing = 1.sp
                            )
                        }
                        items(filteredBusinesses) { biz ->
                            BusinessCardItem(business = biz, onClick = { onSelectBusiness(biz) })
                        }
                    }

                    if (filteredProducts.isNotEmpty()) {
                        item {
                            Text(
                                text = "MATCHING DISHES & PRODUCTS (${filteredProducts.size})",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Slate600,
                                letterSpacing = 1.sp
                            )
                        }
                        items(filteredProducts) { prod ->
                            val biz = businesses.firstOrNull { it.id == prod.businessId }
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { biz?.let { onSelectBusiness(it) } },
                                shape = RoundedCornerShape(10.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        VegNonVegBadge(isVeg = prod.isVeg)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(text = prod.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                        Text(text = "from ${biz?.name ?: "Store"}", fontSize = 12.sp, color = Slate600)
                                        Text(
                                            text = "₹${(prod.discountPrice ?: prod.price).toInt()}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = MadhiraOrangeDark
                                        )
                                    }

                                    Button(
                                        onClick = { biz?.let { viewModel.addToCart(prod, it) } },
                                        colors = ButtonDefaults.buttonColors(containerColor = MadhiraOrangeLight),
                                        shape = RoundedCornerShape(8.dp),
                                        border = androidx.compose.foundation.BorderStroke(1.dp, MadhiraOrangePrimary)
                                    ) {
                                        Text("ADD", fontWeight = FontWeight.Bold, color = MadhiraOrangeDark, fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }

                    if (filteredBusinesses.isEmpty() && filteredProducts.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 40.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(Icons.Default.SearchOff, contentDescription = null, tint = Slate400, modifier = Modifier.size(48.dp))
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text("No matching results for '$searchQuery'", color = Slate600)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrdersHistoryScreen(
    orders: List<OrderEntity>,
    viewModel: MadhiraViewModel,
    onTrackOrder: (OrderEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("My Orders", fontWeight = FontWeight.Bold) }
            )
        }
    ) { innerPadding ->
        if (orders.isEmpty()) {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.ReceiptLong, contentDescription = null, tint = Slate400, modifier = Modifier.size(60.dp))
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("No past orders yet", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Slate700)
                    Text("Your placed orders will appear here for live tracking & 1-tap reorder.", fontSize = 12.sp, color = Slate600)
                }
            }
        } else {
            LazyColumn(
                modifier = modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp),
                contentPadding = PaddingValues(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(orders) { order ->
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(text = order.businessName, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                    Text(text = "Order #${order.id}", fontSize = 11.sp, color = Slate600)
                                }
                                Surface(
                                    color = when (order.orderStatus) {
                                        OrderStatus.DELIVERED.name -> MadhiraGreenLight
                                        OrderStatus.CANCELLED.name -> MadhiraRedLight
                                        else -> MadhiraOrangeLight
                                    },
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = order.orderStatus,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = when (order.orderStatus) {
                                            OrderStatus.DELIVERED.name -> MadhiraGreen
                                            OrderStatus.CANCELLED.name -> MadhiraRed
                                            else -> MadhiraOrangeDark
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Text(text = order.itemsSummary, fontSize = 13.sp, color = Slate700)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Paid ₹${order.grandTotal.toInt()} via ${order.paymentMethod}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Slate900
                            )

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider(color = Slate200)
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                OutlinedButton(
                                    onClick = { onTrackOrder(order) },
                                    shape = RoundedCornerShape(8.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Text("Track / Details", fontSize = 12.sp)
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = { viewModel.reorder(order) },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MadhiraOrangePrimary),
                                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                                ) {
                                    Text("⚡ Reorder", fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerProfileScreen(
    viewModel: MadhiraViewModel,
    savedAddresses: List<UserAddress>,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(title = { Text("My Account", fontWeight = FontWeight.Bold) })
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp),
            contentPadding = PaddingValues(vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Profile Card
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate900)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = androidx.compose.foundation.shape.CircleShape,
                            color = MadhiraOrangePrimary,
                            modifier = Modifier.size(50.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("SM", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp)
                            }
                        }
                        Spacer(modifier = Modifier.width(14.dp))
                        Column {
                            Text(text = "Sai Manindra", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = Color.White)
                            Text(text = "+91 98480 11223 • Madhira", fontSize = 12.sp, color = Slate400)
                            Spacer(modifier = Modifier.height(4.dp))
                            Surface(
                                color = Color(0xFF1E293B),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text(
                                    text = "🪙 250 Madhira Coins (Save ₹25)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFFBBF24),
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Saved Addresses
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = "SAVED ADDRESSES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate600, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        savedAddresses.forEach { addr ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.LocationOn, contentDescription = null, tint = MadhiraOrangePrimary, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Column {
                                    Text(text = addr.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Text(text = addr.fullAddress, fontSize = 11.sp, color = Slate600)
                                }
                            }
                        }
                    }
                }
            }

            // Support & Helpdesk
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = "HELP & PREFERENCES", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate600, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(8.dp))

                        ListItem(
                            headlineContent = { Text("Customer Support & Tickets") },
                            supportingContent = { Text("Report order delays, refund queries or feedback") },
                            leadingContent = { Icon(Icons.Default.SupportAgent, contentDescription = null, tint = MadhiraTeal) },
                            modifier = Modifier.clickable(onClick = onOpenSupport)
                        )
                        HorizontalDivider(color = Slate200)
                        ListItem(
                            headlineContent = { Text("Language: English / తెలుగు (Telugu)") },
                            supportingContent = { Text("Hyperlocal support in Madhira") },
                            leadingContent = { Icon(Icons.Default.Translate, contentDescription = null, tint = MadhiraIndigo) }
                        )
                    }
                }
            }

            // Role Switch & Logout Action
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = "ACCOUNT ACTIONS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate600, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(10.dp))

                        OutlinedButton(
                            onClick = { viewModel.logout() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .testTag("logout_button"),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MadhiraRed)
                        ) {
                            Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Log Out", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}
