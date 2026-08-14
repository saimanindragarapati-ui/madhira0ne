package com.example.ui.delivery

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import com.example.model.Order
import com.example.model.OrderStatus
import com.example.ui.components.SimulatedTrackingMap
import com.example.ui.theme.*
import com.example.viewmodel.MadhiraViewModel

enum class DeliveryTripPhase(val stepNumber: Int, val title: String) {
    TO_STORE(1, "Go to Restaurant"),
    PICKUP(2, "Confirm Pickup"),
    TO_CUSTOMER(3, "Navigate to Drop"),
    VERIFY_OTP(4, "OTP & Complete")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryDashboardScreen(
    viewModel: MadhiraViewModel,
    orders: List<OrderEntity>,
    modifier: Modifier = Modifier
) {
    val isOnline by viewModel.isDriverOnline.collectAsState()
    val incomingRequest by viewModel.incomingDeliveryRequest.collectAsState()
    val activeDriverOrder by viewModel.activeDriverOrder.collectAsState()
    val earnings by viewModel.driverEarnings.collectAsState()

    var enteredOtp by remember { mutableStateOf("") }
    var tripPhase by remember { mutableStateOf(DeliveryTripPhase.TO_STORE) }
    var verifiedItemsCount by remember { mutableStateOf(setOf<Int>()) }

    val completedTripsCount = remember(orders) {
        orders.count { it.driverName?.contains("Suresh", ignoreCase = true) == true && it.orderStatus == OrderStatus.DELIVERED.name }
    }
    LaunchedEffect(activeDriverOrder?.orderStatus) {
        val status = activeDriverOrder?.orderStatus
        if (status == OrderStatus.PICKED_UP || status == OrderStatus.OUT_FOR_DELIVERY) {
            tripPhase = DeliveryTripPhase.TO_CUSTOMER
        } else if (status == OrderStatus.ARRIVED) {
            tripPhase = DeliveryTripPhase.VERIFY_OTP
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Madhira Delivery Fleet", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Rider: Suresh Kumar (TS 04 EA 4892)", fontSize = 11.sp, color = Slate600)
                    }
                },
                actions = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isOnline) "ON DUTY" else "OFF DUTY",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isOnline) MadhiraGreen else MadhiraRed
                        )
                        Switch(
                            checked = isOnline,
                            onCheckedChange = { viewModel.toggleDriverOnline() },
                            modifier = Modifier.padding(start = 6.dp, end = 2.dp)
                        )
                    }
                    IconButton(onClick = { viewModel.logout() }) {
                        Icon(Icons.Default.Logout, contentDescription = "Log out", tint = Slate600)
                    }
                }
            )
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
            // Earnings Header
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Slate900)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(text = "TODAY'S EARNINGS", color = Slate400, fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
                            Text(text = "₹${earnings.toInt()}", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.ExtraBold)
                            Text(text = "$completedTripsCount Completed Deliveries • Active Fleet", color = MadhiraGreenLight, fontSize = 11.sp)
                        }

                        Surface(
                            shape = CircleShape,
                            color = MadhiraIndigo,
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.TwoWheeler, contentDescription = null, tint = Color.White)
                            }
                        }
                    }
                }
            }

            // Incoming Dispatch Request Flash
            if (incomingRequest != null) {
                val req = incomingRequest!!
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFEF3C7)),
                        border = androidx.compose.foundation.BorderStroke(2.dp, MadhiraAmber)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = Color(0xFFD97706),
                                    shape = RoundedCornerShape(4.dp)
                                ) {
                                    Text(
                                        text = "⚡ INCOMING DELIVERY DISPATCH",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                                Text(
                                    text = "Earn ₹50",
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 16.sp,
                                    color = Color(0xFF92400E)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text(text = "Pickup: ${req.businessName}", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Slate900)
                            Text(text = "Drop: ${req.deliveryAddress.fullAddress}", fontSize = 12.sp, color = Slate700)
                            Text(text = "Items: ${req.items.size} item(s) • Est: 18 mins", fontSize = 11.sp, color = Slate600)

                            Spacer(modifier = Modifier.height(12.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                OutlinedButton(
                                    onClick = { viewModel.declineDeliveryRequest() },
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Decline")
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Button(
                                    onClick = {
                                        viewModel.acceptDeliveryRequest(req)
                                        tripPhase = DeliveryTripPhase.TO_STORE
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MadhiraGreen),
                                    modifier = Modifier.testTag("accept_dispatch_button")
                                ) {
                                    Text("Accept Trip")
                                }
                            }
                        }
                    }
                }
            }

            // Active Trip Stepper & Control Flow
            if (activeDriverOrder != null) {
                val activeOrder = activeDriverOrder!!
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "ACTIVE TRIP: Order #${activeOrder.id}",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MadhiraIndigo
                                )
                                Surface(
                                    color = MadhiraIndigoLight,
                                    shape = RoundedCornerShape(6.dp)
                                ) {
                                    Text(
                                        text = "Step ${tripPhase.stepNumber}/4: ${tripPhase.title}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = MadhiraIndigo,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            // Live Map
                            SimulatedTrackingMap(
                                orderStatus = activeOrder.orderStatus,
                                driverName = "Suresh Kumar",
                                driverPhone = "+91 98481 11223"
                            )

                            Spacer(modifier = Modifier.height(12.dp))

                            // Trip Stepper Controls
                            when (tripPhase) {
                                DeliveryTripPhase.TO_STORE -> {
                                    Surface(color = Slate100, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(text = "📍 Pickup Location:", fontSize = 11.sp, color = Slate600, fontWeight = FontWeight.Bold)
                                            Text(text = activeOrder.businessName, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            Text(text = activeOrder.businessAddress, fontSize = 12.sp, color = Slate700)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Button(
                                        onClick = {
                                            tripPhase = DeliveryTripPhase.PICKUP
                                            viewModel.showToast("Arrived at ${activeOrder.businessName}")
                                        },
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = MadhiraIndigo)
                                    ) {
                                        Text("I Have Arrived at Store", fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                    }
                                }

                                DeliveryTripPhase.PICKUP -> {
                                    Surface(color = Slate100, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(text = "📦 Verify items with merchant:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate700)
                                            Spacer(modifier = Modifier.height(6.dp))
                                            activeOrder.items.forEachIndexed { idx, itm ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            verifiedItemsCount = if (verifiedItemsCount.contains(idx)) {
                                                                verifiedItemsCount - idx
                                                            } else {
                                                                verifiedItemsCount + idx
                                                            }
                                                        }
                                                        .padding(vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Checkbox(
                                                        checked = verifiedItemsCount.contains(idx),
                                                        onCheckedChange = { isChecked ->
                                                            verifiedItemsCount = if (isChecked) verifiedItemsCount + idx else verifiedItemsCount - idx
                                                        }
                                                    )
                                                    Spacer(modifier = Modifier.width(4.dp))
                                                    Text("${itm.quantity}x ${itm.product.name}", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                                }
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { tripPhase = DeliveryTripPhase.TO_STORE },
                                            modifier = Modifier.weight(0.4f).height(48.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Previous")
                                        }

                                        Button(
                                            onClick = {
                                                viewModel.updateBusinessOrderStatus(activeOrder.id, OrderStatus.PICKED_UP)
                                                tripPhase = DeliveryTripPhase.TO_CUSTOMER
                                                viewModel.showToast("Order picked up! Ride safely to destination.")
                                            },
                                            modifier = Modifier.weight(0.6f).height(48.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = MadhiraTeal)
                                        ) {
                                            Text("Start Delivery Ride", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                DeliveryTripPhase.TO_CUSTOMER -> {
                                    Surface(color = Slate100, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                                        Column(modifier = Modifier.padding(10.dp)) {
                                            Text(text = "🏠 Customer Destination:", fontSize = 11.sp, color = Slate600, fontWeight = FontWeight.Bold)
                                            Text(text = "${activeOrder.customerName} (${activeOrder.customerPhone})", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            Text(text = activeOrder.deliveryAddress.fullAddress, fontSize = 12.sp, color = Slate700)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { tripPhase = DeliveryTripPhase.PICKUP },
                                            modifier = Modifier.weight(0.4f).height(48.dp),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Previous")
                                        }

                                        Button(
                                            onClick = {
                                                tripPhase = DeliveryTripPhase.VERIFY_OTP
                                                viewModel.updateBusinessOrderStatus(activeOrder.id, OrderStatus.ARRIVED)
                                                viewModel.showToast("Arrived at customer location")
                                            },
                                            modifier = Modifier.weight(0.6f).height(48.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = MadhiraIndigo)
                                        ) {
                                            Text("I Have Arrived", fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                DeliveryTripPhase.VERIFY_OTP -> {
                                    Column {
                                        Text(text = "Enter Customer 4-digit Delivery OTP:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate700)
                                        Spacer(modifier = Modifier.height(6.dp))
                                        OutlinedTextField(
                                            value = enteredOtp,
                                            onValueChange = { if (it.length <= 4) enteredOtp = it },
                                            placeholder = { Text("4-digit OTP (Hint: ${activeOrder.deliveryOtp})") },
                                            modifier = Modifier.fillMaxWidth(),
                                            singleLine = true
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))

                                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            OutlinedButton(
                                                onClick = { tripPhase = DeliveryTripPhase.TO_CUSTOMER },
                                                modifier = Modifier.weight(0.35f).height(48.dp),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text("Previous")
                                            }

                                            Button(
                                                onClick = {
                                                    viewModel.verifyDeliveryOtpAndComplete(activeOrder.id, enteredOtp, activeOrder.deliveryOtp)
                                                    enteredOtp = ""
                                                },
                                                modifier = Modifier.weight(0.65f).height(48.dp).testTag("verify_otp_complete_button"),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = MadhiraGreen),
                                                enabled = enteredOtp.length == 4
                                            ) {
                                                Text("Complete Delivery", fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Demand Heatmap / Zone Alerts in Madhira
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(text = "🔥 HIGH DEMAND ZONES (MADHIRA)", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Slate600, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.height(8.dp))

                        val zones = listOf(
                            "Madhira Railway Station Road" to "🔥 SURGE +₹15 (24 Active Orders)",
                            "Old Bus Stand & Market Yard" to "⚡ HIGH DEMAND +₹10",
                            "Wyra Road Residential Layouts" to "🟢 Normal Demand"
                        )
                        zones.forEach { zone ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(text = zone.first, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(text = zone.second, fontSize = 12.sp, color = MadhiraOrangeDark, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
