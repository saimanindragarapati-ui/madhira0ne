package com.example.ui.customer

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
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
import com.example.model.*
import com.example.ui.components.SimulatedTrackingMap
import com.example.ui.theme.*
import com.example.viewmodel.MadhiraViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LiveTrackingScreen(
    order: Order,
    viewModel: MadhiraViewModel,
    onBack: () -> Unit,
    onOpenSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showReviewDialog by remember { mutableStateOf(false) }
    var ratingScore by remember { mutableStateOf(5) }
    var reviewComment by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Live Order Tracking", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text("Order #${order.id}", fontSize = 12.sp, color = Slate600)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(onClick = onOpenSupport) {
                        Text("Need Help?", color = MadhiraOrangeDark)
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Live Status Banner
            item {
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = when (order.orderStatus) {
                            OrderStatus.DELIVERED -> MadhiraGreenLight
                            OrderStatus.OUT_FOR_DELIVERY, OrderStatus.ARRIVED -> Color(0xFFE0F2FE)
                            else -> MadhiraOrangeLight
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    when (order.orderStatus) {
                                        OrderStatus.DELIVERED -> MadhiraGreen
                                        OrderStatus.OUT_FOR_DELIVERY, OrderStatus.ARRIVED -> Color(0xFF0284C7)
                                        else -> MadhiraOrangePrimary
                                    }
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when (order.orderStatus) {
                                    OrderStatus.DELIVERED -> Icons.Default.CheckCircle
                                    OrderStatus.OUT_FOR_DELIVERY, OrderStatus.ARRIVED -> Icons.Default.DeliveryDining
                                    OrderStatus.PREPARING -> Icons.Default.SoupKitchen
                                    else -> Icons.Default.Storefront
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column {
                            Text(
                                text = order.orderStatus.label,
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp,
                                color = Slate900
                            )
                            Text(
                                text = if (order.orderStatus == OrderStatus.DELIVERED)
                                    "Delivered to ${order.deliveryAddress.title}"
                                else
                                    "Estimated arrival in ${order.estimatedDeliveryMinutes} mins",
                                fontSize = 12.sp,
                                color = Slate700
                            )
                        }
                    }
                }
            }

            // Live Route Map Canvas
            item {
                SimulatedTrackingMap(
                    orderStatus = order.orderStatus,
                    driverName = order.driverName,
                    driverPhone = order.driverPhone
                )
            }

            // Delivery OTP Card
            if (order.orderStatus != OrderStatus.DELIVERED && order.orderStatus != OrderStatus.CANCELLED) {
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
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
                                Text(
                                    text = "SECURE DELIVERY OTP",
                                    color = Slate400,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )
                                Text(
                                    text = "Share with delivery partner upon arrival",
                                    color = Slate200,
                                    fontSize = 11.sp
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MadhiraOrangePrimary
                            ) {
                                Text(
                                    text = order.deliveryOtp,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 20.sp,
                                    color = Color.White,
                                    letterSpacing = 4.sp,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Driver Card
            if (order.driverName != null) {
                item {
                    Card(
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFE0F2FE),
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Default.Person,
                                            contentDescription = null,
                                            tint = Color(0xFF0284C7)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = order.driverName,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "Madhira Delivery Fleet • 4.9 ★",
                                        fontSize = 12.sp,
                                        color = Slate600
                                    )
                                }
                            }

                            Button(
                                onClick = { viewModel.showToast("Calling ${order.driverName} (${order.driverPhone})...") },
                                colors = ButtonDefaults.buttonColors(containerColor = MadhiraGreen),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Default.Phone, contentDescription = "Call", modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Call", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // Timeline Steps
            item {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = "ORDER TIMELINE",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = Slate600,
                            letterSpacing = 1.sp
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        val steps = listOf(
                            OrderStatus.PLACED to "Order received by system",
                            OrderStatus.ACCEPTED to "${order.businessName} confirmed order",
                            OrderStatus.PREPARING to "Chef preparing in kitchen",
                            OrderStatus.READY to "Package packed & ready for pickup",
                            OrderStatus.PICKED_UP to "Driver picked up package",
                            OrderStatus.OUT_FOR_DELIVERY to "Driver on the way to your doorstep",
                            OrderStatus.DELIVERED to "Delivered to you"
                        )

                        steps.forEachIndexed { index, pair ->
                            val isCompleted = order.orderStatus.stepIndex >= pair.first.stepIndex
                            val isCurrent = order.orderStatus == pair.first

                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isCompleted) MadhiraGreen
                                            else Slate200
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isCompleted) {
                                        Icon(
                                            imageVector = Icons.Default.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = pair.first.label,
                                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 13.sp,
                                        color = if (isCompleted) Slate900 else Slate400
                                    )
                                    Text(
                                        text = pair.second,
                                        fontSize = 11.sp,
                                        color = if (isCompleted) Slate600 else Slate400
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Review Prompt if delivered
            if (order.orderStatus == OrderStatus.DELIVERED) {
                item {
                    Button(
                        onClick = { showReviewDialog = true },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = MadhiraOrangePrimary),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("⭐ Rate & Review Order")
                    }
                }
            }
        }
    }

    if (showReviewDialog) {
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("Rate your experience") },
            text = {
                Column {
                    Text("How was your food and delivery from ${order.businessName}?")
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center
                    ) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { ratingScore = star }) {
                                Icon(
                                    imageVector = if (star <= ratingScore) Icons.Default.Star else Icons.Default.StarBorder,
                                    contentDescription = "$star stars",
                                    tint = if (star <= ratingScore) Color(0xFFEAB308) else Slate400,
                                    modifier = Modifier.size(32.dp)
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedTextField(
                        value = reviewComment,
                        onValueChange = { reviewComment = it },
                        label = { Text("Write a comment (optional)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.submitReview(order.id, order.businessId, ratingScore, reviewComment)
                        showReviewDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MadhiraOrangePrimary)
                ) {
                    Text("Submit Review")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") }
            }
        )
    }
}
