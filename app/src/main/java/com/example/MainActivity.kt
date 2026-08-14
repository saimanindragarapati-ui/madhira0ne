package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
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
import com.example.model.*
import com.example.ui.admin.AdminDashboardScreen
import com.example.ui.auth.AuthScreen
import com.example.ui.business.BusinessDashboardScreen
import com.example.ui.components.AppHeader
import com.example.ui.customer.*
import com.example.ui.delivery.DeliveryDashboardScreen
import com.example.ui.theme.*
import com.example.viewmodel.MadhiraViewModel

enum class CustomerScreen {
    HOME,
    SERVICES,
    ORDERS,
    PROFILE,
    RESTAURANT_DETAIL,
    CART,
    LIVE_TRACKING,
    SEARCH
}

class MainActivity : ComponentActivity() {

    private val viewModel: MadhiraViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MadhiraOneTheme {
                MadhiraApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
fun MadhiraApp(viewModel: MadhiraViewModel) {
    val authUiState by viewModel.authUiState.collectAsState()
    val currentRole by viewModel.currentRole.collectAsState()
    val customerState by viewModel.customerState.collectAsState()
    val businesses by viewModel.businesses.collectAsState()
    val products by viewModel.products.collectAsState()
    val orders by viewModel.orders.collectAsState()
    val savedAddresses by viewModel.savedAddresses.collectAsState()

    var activeCustomerScreen by remember { mutableStateOf(CustomerScreen.HOME) }
    var showAddressDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }
    var supportOrderId by remember { mutableStateOf<String?>(null) }

    // If user is not authenticated, show Zomato/Swiggy-class Auth Screen
    if (!authUiState.isAuthenticated) {
        AuthScreen(viewModel = viewModel, authUiState = authUiState)
        return
    }

    // Synchronize selectedBusiness to RESTAURANT_DETAIL screen
    LaunchedEffect(customerState.selectedBusiness) {
        if (customerState.selectedBusiness != null && activeCustomerScreen != CustomerScreen.CART) {
            activeCustomerScreen = CustomerScreen.RESTAURANT_DETAIL
        }
    }

    // Synchronize activeTrackedOrder to LIVE_TRACKING screen
    LaunchedEffect(customerState.activeTrackedOrder) {
        if (customerState.activeTrackedOrder != null) {
            activeCustomerScreen = CustomerScreen.LIVE_TRACKING
        }
    }

    // Handle Back Press in Customer nested views
    BackHandler(enabled = currentRole == Role.CUSTOMER && activeCustomerScreen != CustomerScreen.HOME) {
        when (activeCustomerScreen) {
            CustomerScreen.RESTAURANT_DETAIL -> {
                viewModel.selectBusiness(null)
                activeCustomerScreen = CustomerScreen.HOME
            }
            CustomerScreen.CART -> {
                activeCustomerScreen = if (customerState.selectedBusiness != null) CustomerScreen.RESTAURANT_DETAIL else CustomerScreen.HOME
            }
            CustomerScreen.LIVE_TRACKING -> {
                activeCustomerScreen = CustomerScreen.HOME
            }
            CustomerScreen.SEARCH -> {
                activeCustomerScreen = CustomerScreen.HOME
            }
            CustomerScreen.SERVICES, CustomerScreen.ORDERS, CustomerScreen.PROFILE -> {
                activeCustomerScreen = CustomerScreen.HOME
            }
            CustomerScreen.HOME -> {}
        }
    }

    Scaffold(
        topBar = {
            if (currentRole == Role.CUSTOMER &&
                activeCustomerScreen != CustomerScreen.CART &&
                activeCustomerScreen != CustomerScreen.LIVE_TRACKING &&
                activeCustomerScreen != CustomerScreen.SEARCH &&
                activeCustomerScreen != CustomerScreen.SERVICES
            ) {
                AppHeader(
                    selectedAddress = customerState.selectedAddress,
                    onAddressClick = { showAddressDialog = true }
                )
            }
        },
        bottomBar = {
            if (currentRole == Role.CUSTOMER &&
                activeCustomerScreen != CustomerScreen.CART &&
                activeCustomerScreen != CustomerScreen.LIVE_TRACKING &&
                activeCustomerScreen != CustomerScreen.SEARCH
            ) {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surface,
                    tonalElevation = 8.dp
                ) {
                    NavigationBarItem(
                        selected = activeCustomerScreen == CustomerScreen.HOME || activeCustomerScreen == CustomerScreen.RESTAURANT_DETAIL,
                        onClick = {
                            viewModel.selectBusiness(null)
                            activeCustomerScreen = CustomerScreen.HOME
                        },
                        icon = {
                            BadgedBox(
                                badge = {
                                    if (customerState.cartItems.isNotEmpty()) {
                                        Badge { Text("${customerState.cartItems.sumOf { it.quantity }}") }
                                    }
                                }
                            ) {
                                Icon(Icons.Default.Storefront, contentDescription = "Home")
                            }
                        },
                        label = { Text("Stores") },
                        modifier = Modifier.testTag("nav_home")
                    )

                    NavigationBarItem(
                        selected = activeCustomerScreen == CustomerScreen.SERVICES,
                        onClick = { activeCustomerScreen = CustomerScreen.SERVICES },
                        icon = { Icon(Icons.Default.Engineering, contentDescription = "Services") },
                        label = { Text("Services") },
                        modifier = Modifier.testTag("nav_services")
                    )

                    NavigationBarItem(
                        selected = activeCustomerScreen == CustomerScreen.ORDERS,
                        onClick = { activeCustomerScreen = CustomerScreen.ORDERS },
                        icon = {
                            BadgedBox(
                                badge = {
                                    val liveCount = orders.count { it.orderStatus != OrderStatus.DELIVERED.name && it.orderStatus != OrderStatus.CANCELLED.name }
                                    if (liveCount > 0) {
                                        Badge(containerColor = MadhiraOrangePrimary) { Text("$liveCount") }
                                    }
                                }
                            ) {
                                Icon(Icons.Default.ReceiptLong, contentDescription = "Orders")
                            }
                        },
                        label = { Text("My Orders") },
                        modifier = Modifier.testTag("nav_orders")
                    )

                    NavigationBarItem(
                        selected = activeCustomerScreen == CustomerScreen.PROFILE,
                        onClick = { activeCustomerScreen = CustomerScreen.PROFILE },
                        icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                        label = { Text("Account") },
                        modifier = Modifier.testTag("nav_profile")
                    )
                }
            }
        },
        snackbarHost = {
            if (customerState.toastMessage != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        color = Slate900,
                        shape = RoundedCornerShape(12.dp),
                        shadowElevation = 8.dp
                    ) {
                        Text(
                            text = customerState.toastMessage ?: "",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (currentRole) {
                Role.CUSTOMER -> {
                    when (activeCustomerScreen) {
                        CustomerScreen.HOME -> {
                            CustomerHomeScreen(
                                viewModel = viewModel,
                                customerState = customerState,
                                businesses = businesses,
                                onOpenSearch = { activeCustomerScreen = CustomerScreen.SEARCH },
                                onOpenCart = { activeCustomerScreen = CustomerScreen.CART },
                                onOpenServices = { activeCustomerScreen = CustomerScreen.SERVICES }
                            )
                        }

                        CustomerScreen.RESTAURANT_DETAIL -> {
                            val selectedBiz = customerState.selectedBusiness ?: businesses.firstOrNull()
                            if (selectedBiz != null) {
                                RestaurantDetailScreen(
                                    business = selectedBiz,
                                    products = products,
                                    customerState = customerState,
                                    viewModel = viewModel,
                                    onBack = {
                                        viewModel.selectBusiness(null)
                                        activeCustomerScreen = CustomerScreen.HOME
                                    },
                                    onOpenCart = { activeCustomerScreen = CustomerScreen.CART }
                                )
                            } else {
                                activeCustomerScreen = CustomerScreen.HOME
                            }
                        }

                        CustomerScreen.CART -> {
                            CartCheckoutScreen(
                                customerState = customerState,
                                viewModel = viewModel,
                                savedAddresses = savedAddresses,
                                onBack = {
                                    activeCustomerScreen = if (customerState.selectedBusiness != null) CustomerScreen.RESTAURANT_DETAIL else CustomerScreen.HOME
                                },
                                onOrderPlaced = { order ->
                                    activeCustomerScreen = CustomerScreen.LIVE_TRACKING
                                }
                            )
                        }

                        CustomerScreen.LIVE_TRACKING -> {
                            val activeOrder = customerState.activeTrackedOrder
                            if (activeOrder != null) {
                                LiveTrackingScreen(
                                    order = activeOrder,
                                    viewModel = viewModel,
                                    onBack = { activeCustomerScreen = CustomerScreen.HOME },
                                    onOpenSupport = {
                                        supportOrderId = activeOrder.id
                                        showSupportDialog = true
                                    }
                                )
                            } else {
                                activeCustomerScreen = CustomerScreen.ORDERS
                            }
                        }

                        CustomerScreen.SERVICES -> {
                            ServicesMarketplaceScreen(
                                viewModel = viewModel,
                                initialCategory = customerState.selectedCategory,
                                onBack = { activeCustomerScreen = CustomerScreen.HOME }
                            )
                        }

                        CustomerScreen.ORDERS -> {
                            OrdersHistoryScreen(
                                orders = orders,
                                viewModel = viewModel,
                                onTrackOrder = { orderEntity ->
                                    viewModel.trackOrderEntity(orderEntity)
                                    activeCustomerScreen = CustomerScreen.LIVE_TRACKING
                                }
                            )
                        }

                        CustomerScreen.PROFILE -> {
                            CustomerProfileScreen(
                                viewModel = viewModel,
                                savedAddresses = savedAddresses,
                                onOpenSupport = {
                                    supportOrderId = null
                                    showSupportDialog = true
                                }
                            )
                        }

                        CustomerScreen.SEARCH -> {
                            SearchScreen(
                                viewModel = viewModel,
                                customerState = customerState,
                                businesses = businesses,
                                products = products,
                                onSelectBusiness = { biz ->
                                    viewModel.selectBusiness(biz)
                                    activeCustomerScreen = CustomerScreen.RESTAURANT_DETAIL
                                },
                                onBack = { activeCustomerScreen = CustomerScreen.HOME }
                            )
                        }
                    }
                }

                Role.BUSINESS -> {
                    BusinessDashboardScreen(
                        viewModel = viewModel,
                        businesses = businesses,
                        products = products,
                        orders = orders
                    )
                }

                Role.DELIVERY -> {
                    DeliveryDashboardScreen(
                        viewModel = viewModel,
                        orders = orders
                    )
                }

                Role.ADMIN -> {
                    AdminDashboardScreen(
                        viewModel = viewModel,
                        businesses = businesses,
                        orders = orders
                    )
                }
            }
        }
    }

    // Global Address Selector Dialog
    if (showAddressDialog) {
        AlertDialog(
            onDismissRequest = { showAddressDialog = false },
            title = { Text("Select Delivery Location", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    savedAddresses.forEach { addr ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp)),
                            color = if (addr.id == customerState.selectedAddress.id) MadhiraOrangeLight else Slate100,
                            onClick = {
                                viewModel.setSelectedAddress(addr)
                                showAddressDialog = false
                            }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(text = addr.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(text = addr.fullAddress, fontSize = 12.sp, color = Slate600)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAddressDialog = false }) { Text("Done") }
            }
        )
    }

    // Global Support Dialog
    if (showSupportDialog) {
        SupportTicketDialog(
            viewModel = viewModel,
            orderId = supportOrderId,
            onDismiss = { showSupportDialog = false }
        )
    }
}
