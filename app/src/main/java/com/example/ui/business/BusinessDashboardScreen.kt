package com.example.ui.business

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import com.example.ui.components.VegNonVegBadge
import com.example.ui.theme.*
import com.example.viewmodel.MadhiraViewModel

enum class AddProductWizardStep(val stepNumber: Int, val title: String) {
    BASIC_INFO(1, "Basic Info"),
    PRICING_OPTIONS(2, "Pricing & Category"),
    REVIEW_SUBMIT(3, "Review & Publish")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessDashboardScreen(
    viewModel: MadhiraViewModel,
    businesses: List<Business>,
    products: List<Product>,
    orders: List<OrderEntity>,
    modifier: Modifier = Modifier
) {
    val selectedMerchantId by viewModel.selectedMerchantId.collectAsState()
    val merchant = businesses.firstOrNull { it.id == selectedMerchantId } ?: businesses.firstOrNull()

    var activeTab by remember { mutableStateOf("ORDERS") } // ORDERS, PRODUCTS, ANALYTICS
    var orderFilterTab by remember { mutableStateOf(OrderStatus.PLACED.name) }
    var showAddProductDialog by remember { mutableStateOf(false) }

    // Multi-step product wizard state
    var wizardStep by remember { mutableStateOf(AddProductWizardStep.BASIC_INFO) }
    var newProdName by remember { mutableStateOf("") }
    var newProdDesc by remember { mutableStateOf("") }
    var newProdCategory by remember { mutableStateOf("Main Course") }
    var newProdPrice by remember { mutableStateOf("150") }
    var newProdIsVeg by remember { mutableStateOf(true) }
    var newProdStock by remember { mutableStateOf(true) }
    var wizardError by remember { mutableStateOf<String?>(null) }

    val merchantOrders = remember(orders, merchant?.id) {
        orders.filter { it.businessId == merchant?.id }
    }

    val merchantProducts = remember(products, merchant?.id) {
        products.filter { it.businessId == merchant?.id }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = merchant?.name ?: "Business Portal",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "Merchant ID: ${merchant?.id} • Madhira",
                            fontSize = 11.sp,
                            color = Slate600
                        )
                    }
                },
                actions = {
                    merchant?.let { b ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = if (b.isOpen) "STORE OPEN" else "CLOSED",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (b.isOpen) MadhiraGreen else MadhiraRed
                            )
                            Switch(
                                checked = b.isOpen,
                                onCheckedChange = { viewModel.toggleBusinessOpenStatus(b.id, it) },
                                modifier = Modifier.padding(start = 6.dp, end = 2.dp)
                            )
                        }
                    }
                    IconButton(onClick = { viewModel.logout() }) {
                        Icon(Icons.Default.Logout, contentDescription = "Log out", tint = Slate600)
                    }
                }
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = activeTab == "ORDERS",
                    onClick = { activeTab = "ORDERS" },
                    icon = { Icon(Icons.Default.Receipt, contentDescription = null) },
                    label = { Text("Kitchen Orders") }
                )
                NavigationBarItem(
                    selected = activeTab == "PRODUCTS",
                    onClick = { activeTab = "PRODUCTS" },
                    icon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                    label = { Text("Menu / Stock") }
                )
                NavigationBarItem(
                    selected = activeTab == "ANALYTICS",
                    onClick = { activeTab = "ANALYTICS" },
                    icon = { Icon(Icons.Default.Insights, contentDescription = null) },
                    label = { Text("Analytics") }
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Store Switcher
            LazyRow(
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(businesses) { b ->
                    FilterChip(
                        selected = b.id == selectedMerchantId,
                        onClick = { viewModel.selectMerchant(b.id) },
                        label = { Text(b.name, fontSize = 12.sp) }
                    )
                }
            }

            when (activeTab) {
                "ORDERS" -> {
                    val statusTabs = listOf(
                        OrderStatus.PLACED.name to "New",
                        OrderStatus.ACCEPTED.name to "Accepted",
                        OrderStatus.PREPARING.name to "Preparing",
                        OrderStatus.READY.name to "Ready",
                        OrderStatus.DELIVERED.name to "Completed"
                    )

                    LazyRow(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(statusTabs) { tab ->
                            val count = merchantOrders.count { it.orderStatus == tab.first }
                            FilterChip(
                                selected = orderFilterTab == tab.first,
                                onClick = { orderFilterTab = tab.first },
                                label = { Text("${tab.second} ($count)") }
                            )
                        }
                    }

                    val filteredOrders = merchantOrders.filter { it.orderStatus == orderFilterTab }

                    if (filteredOrders.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text("No orders in this status", color = Slate600)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(filteredOrders) { order ->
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
                                            Text(text = "Order #${order.id}", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                            Text(
                                                text = "₹${order.grandTotal.toInt()}",
                                                fontWeight = FontWeight.ExtraBold,
                                                fontSize = 16.sp,
                                                color = MadhiraOrangeDark
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(text = "👤 ${order.customerName} (${order.customerPhone})", fontSize = 12.sp, color = Slate700)
                                        Text(text = "📍 Deliver to: ${order.addressFull}", fontSize = 11.sp, color = Slate600)

                                        Spacer(modifier = Modifier.height(8.dp))
                                        Surface(
                                            color = Slate100,
                                            shape = RoundedCornerShape(6.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = order.itemsSummary,
                                                modifier = Modifier.padding(8.dp),
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp
                                            )
                                        }

                                        Spacer(modifier = Modifier.height(10.dp))

                                        // Kitchen State Machine Actions
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.End
                                        ) {
                                            when (order.orderStatus) {
                                                OrderStatus.PLACED.name -> {
                                                    OutlinedButton(
                                                        onClick = { viewModel.updateBusinessOrderStatus(order.id, OrderStatus.CANCELLED) },
                                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MadhiraRed)
                                                    ) {
                                                        Text("Reject")
                                                    }
                                                    Spacer(modifier = Modifier.width(8.dp))
                                                    Button(
                                                        onClick = { viewModel.updateBusinessOrderStatus(order.id, OrderStatus.ACCEPTED) },
                                                        colors = ButtonDefaults.buttonColors(containerColor = MadhiraGreen)
                                                    ) {
                                                        Text("Accept Order")
                                                    }
                                                }
                                                OrderStatus.ACCEPTED.name -> {
                                                    Button(
                                                        onClick = { viewModel.updateBusinessOrderStatus(order.id, OrderStatus.PREPARING) },
                                                        colors = ButtonDefaults.buttonColors(containerColor = MadhiraOrangePrimary)
                                                    ) {
                                                        Text("🍳 Start Cooking")
                                                    }
                                                }
                                                OrderStatus.PREPARING.name -> {
                                                    Button(
                                                        onClick = { viewModel.updateBusinessOrderStatus(order.id, OrderStatus.READY) },
                                                        colors = ButtonDefaults.buttonColors(containerColor = MadhiraTeal)
                                                    ) {
                                                        Text("✅ Food Ready for Pickup")
                                                    }
                                                }
                                                OrderStatus.READY.name -> {
                                                    Text(
                                                        text = "🛵 Awaiting Driver Pickup (${order.driverName ?: "Dispatching..."})",
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MadhiraIndigo
                                                    )
                                                }
                                                else -> {
                                                    Text(text = "Status: ${order.orderStatus}", fontSize = 12.sp, color = Slate600)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "PRODUCTS" -> {
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(text = "Store Menu (${merchantProducts.size} Items)", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                            Button(
                                onClick = {
                                    wizardStep = AddProductWizardStep.BASIC_INFO
                                    wizardError = null
                                    showAddProductDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = MadhiraOrangePrimary),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Add Item (Wizard)", fontSize = 12.sp)
                            }
                        }

                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(merchantProducts) { prod ->
                                Card(
                                    shape = RoundedCornerShape(10.dp),
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                    elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                VegNonVegBadge(isVeg = prod.isVeg)
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text(text = prod.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            }
                                            Text(text = "₹${prod.price.toInt()} • Category: ${prod.category}", fontSize = 12.sp, color = Slate600)
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(
                                                text = if (prod.inStock) "In Stock" else "Sold Out",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (prod.inStock) MadhiraGreen else MadhiraRed
                                            )
                                            Switch(
                                                checked = prod.inStock,
                                                onCheckedChange = { viewModel.toggleProductStock(prod.id, it) },
                                                modifier = Modifier.padding(start = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                "ANALYTICS" -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val totalSales = merchantOrders.filter { it.orderStatus == OrderStatus.DELIVERED.name }.sumOf { it.grandTotal }
                        val deliveredCount = merchantOrders.count { it.orderStatus == OrderStatus.DELIVERED.name }
                        val aov = if (deliveredCount > 0) totalSales / deliveredCount else 0.0

                        item {
                            Card(
                                shape = RoundedCornerShape(14.dp),
                                colors = CardDefaults.cardColors(containerColor = Slate900)
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text(text = "TODAY'S METRICS", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Column {
                                            Text(text = "₹${totalSales.toInt()}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                                            Text(text = "Gross Revenue", color = Slate400, fontSize = 11.sp)
                                        }
                                        Column {
                                            Text(text = "$deliveredCount", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                                            Text(text = "Orders Delivered", color = Slate400, fontSize = 11.sp)
                                        }
                                        Column {
                                            Text(text = "₹${aov.toInt()}", color = Color.White, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp)
                                            Text(text = "Avg Order Value", color = Slate400, fontSize = 11.sp)
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            Card(
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Text(text = "PERFORMANCE SIGNALS", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate600, letterSpacing = 1.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(text = "⭐ Customer Rating: ${merchant?.rating ?: 4.7} / 5.0 (${merchant?.reviewCount ?: 200}+ reviews)", fontSize = 13.sp)
                                    Text(text = "⏱️ Avg Kitchen Prep Time: ${merchant?.basePrepTimeMinutes ?: 20} mins", fontSize = 13.sp)
                                    Text(text = "🛵 Delivery Coverage Radius: ${merchant?.deliveryRadiusKm ?: 8.0} km", fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add Product Multi-Step Wizard Dialog
    if (showAddProductDialog && merchant != null) {
        AlertDialog(
            onDismissRequest = { showAddProductDialog = false },
            title = {
                Column {
                    Text("Add Item (${wizardStep.stepNumber}/3): ${wizardStep.title}", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text("Store: ${merchant.name}", fontSize = 11.sp, color = Slate600)
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (wizardStep) {
                        AddProductWizardStep.BASIC_INFO -> {
                            OutlinedTextField(
                                value = newProdName,
                                onValueChange = {
                                    newProdName = it
                                    wizardError = null
                                },
                                label = { Text("Item / Dish Name") },
                                placeholder = { Text("e.g. Special Chicken Biryani") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            OutlinedTextField(
                                value = newProdDesc,
                                onValueChange = { newProdDesc = it },
                                label = { Text("Description & Ingredients") },
                                placeholder = { Text("e.g. Fragrant basmati rice with tender spices") },
                                modifier = Modifier.fillMaxWidth(),
                                maxLines = 2
                            )
                        }

                        AddProductWizardStep.PRICING_OPTIONS -> {
                            OutlinedTextField(
                                value = newProdPrice,
                                onValueChange = {
                                    newProdPrice = it
                                    wizardError = null
                                },
                                label = { Text("Selling Price (₹)") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            OutlinedTextField(
                                value = newProdCategory,
                                onValueChange = { newProdCategory = it },
                                label = { Text("Menu Category") },
                                placeholder = { Text("e.g. Starters, Main Course, Drinks") },
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true
                            )

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(checked = newProdIsVeg, onCheckedChange = { newProdIsVeg = it })
                                Text("Pure Vegetarian", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            }
                        }

                        AddProductWizardStep.REVIEW_SUBMIT -> {
                            Surface(color = Slate100, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(text = "Name: $newProdName", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(text = "Price: ₹$newProdPrice", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = MadhiraOrangeDark)
                                    Text(text = "Category: $newProdCategory", fontSize = 12.sp, color = Slate700)
                                    Text(text = "Type: ${if (newProdIsVeg) "Veg" else "Non-Veg"}", fontSize = 12.sp, color = if (newProdIsVeg) MadhiraGreen else MadhiraRed)
                                    Text(text = "Desc: ${newProdDesc.ifBlank { "Authentic special freshly prepared in Madhira" }}", fontSize = 11.sp, color = Slate600)
                                }
                            }
                        }
                    }

                    if (wizardError != null) {
                        Text(wizardError ?: "", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (wizardStep != AddProductWizardStep.BASIC_INFO) {
                        OutlinedButton(
                            onClick = {
                                wizardStep = when (wizardStep) {
                                    AddProductWizardStep.REVIEW_SUBMIT -> AddProductWizardStep.PRICING_OPTIONS
                                    AddProductWizardStep.PRICING_OPTIONS -> AddProductWizardStep.BASIC_INFO
                                    AddProductWizardStep.BASIC_INFO -> AddProductWizardStep.BASIC_INFO
                                }
                            }
                        ) {
                            Text("Previous")
                        }
                    }

                    Button(
                        onClick = {
                            when (wizardStep) {
                                AddProductWizardStep.BASIC_INFO -> {
                                    if (newProdName.trim().length < 2) {
                                        wizardError = "Please enter a valid item name"
                                    } else {
                                        wizardStep = AddProductWizardStep.PRICING_OPTIONS
                                    }
                                }
                                AddProductWizardStep.PRICING_OPTIONS -> {
                                    val p = newProdPrice.toDoubleOrNull()
                                    if (p == null || p <= 0) {
                                        wizardError = "Please enter a valid price greater than 0"
                                    } else {
                                        wizardStep = AddProductWizardStep.REVIEW_SUBMIT
                                    }
                                }
                                AddProductWizardStep.REVIEW_SUBMIT -> {
                                    val priceVal = newProdPrice.toDoubleOrNull() ?: 100.0
                                    val newProd = Product(
                                        id = "p_${System.currentTimeMillis()}",
                                        businessId = merchant.id,
                                        name = newProdName.trim(),
                                        description = newProdDesc.ifBlank { "Authentic special dish freshly prepared in Madhira." },
                                        category = newProdCategory.ifBlank { "Special" },
                                        price = priceVal,
                                        isVeg = newProdIsVeg,
                                        inStock = true,
                                        sku = "SKU-${System.currentTimeMillis() % 1000}"
                                    )
                                    viewModel.addOrUpdateProduct(newProd)
                                    showAddProductDialog = false
                                    newProdName = ""
                                    newProdDesc = ""
                                }
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MadhiraOrangePrimary)
                    ) {
                        Text(
                            when (wizardStep) {
                                AddProductWizardStep.BASIC_INFO -> "Next"
                                AddProductWizardStep.PRICING_OPTIONS -> "Next"
                                AddProductWizardStep.REVIEW_SUBMIT -> "Publish Item"
                            }
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddProductDialog = false }) { Text("Cancel") }
            }
        )
    }
}
