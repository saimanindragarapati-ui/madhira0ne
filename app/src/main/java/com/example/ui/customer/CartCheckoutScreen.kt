package com.example.ui.customer

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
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
import com.example.engine.CouponEngine
import com.example.model.*
import com.example.ui.components.QuantityStepper
import com.example.ui.components.VegNonVegBadge
import com.example.ui.theme.*
import com.example.viewmodel.CustomerUiState
import com.example.viewmodel.MadhiraViewModel

enum class CheckoutStep(val stepNumber: Int, val title: String) {
    CART_ITEMS(1, "Items & Instructions"),
    DELIVERY_ADDRESS(2, "Delivery Address"),
    PAYMENT_METHOD(3, "Payment & Coupons"),
    ORDER_REVIEW(4, "Order Summary")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CartCheckoutScreen(
    customerState: CustomerUiState,
    viewModel: MadhiraViewModel,
    savedAddresses: List<UserAddress>,
    onBack: () -> Unit,
    onOrderPlaced: (Order) -> Unit,
    modifier: Modifier = Modifier
) {
    val pricing = customerState.pricing
    var currentStep by remember { mutableStateOf(CheckoutStep.CART_ITEMS) }
    var selectedPaymentMethod by remember { mutableStateOf(PaymentMethod.UPI) }
    var promoInput by remember { mutableStateOf("") }
    var deliveryInstructions by remember { mutableStateOf("") }
    var isPlacingOrder by remember { mutableStateOf(false) }

    // Stepper Back Handler: Pops step or exits checkout
    BackHandler {
        when (currentStep) {
            CheckoutStep.ORDER_REVIEW -> currentStep = CheckoutStep.PAYMENT_METHOD
            CheckoutStep.PAYMENT_METHOD -> currentStep = CheckoutStep.DELIVERY_ADDRESS
            CheckoutStep.DELIVERY_ADDRESS -> currentStep = CheckoutStep.CART_ITEMS
            CheckoutStep.CART_ITEMS -> onBack()
        }
    }

    if (customerState.cartItems.isEmpty()) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Your Cart", fontWeight = FontWeight.Bold) },
                    navigationIcon = {
                        IconButton(onClick = onBack, modifier = Modifier.testTag("cart_back_button")) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                        }
                    }
                )
            }
        ) { innerPadding ->
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(24.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.RemoveShoppingCart,
                        contentDescription = null,
                        tint = Slate400,
                        modifier = Modifier.size(72.dp)
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Your cart is empty", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                    Text("Explore top local restaurants and shops in Madhira", fontSize = 13.sp, color = Slate600)
                    Spacer(modifier = Modifier.height(20.dp))
                    Button(
                        onClick = onBack,
                        colors = ButtonDefaults.buttonColors(containerColor = MadhiraOrangePrimary),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Browse Marketplace")
                    }
                }
            }
        }
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Checkout (${currentStep.stepNumber}/4)", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(currentStep.title, fontSize = 11.sp, color = Slate600)
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            when (currentStep) {
                                CheckoutStep.ORDER_REVIEW -> currentStep = CheckoutStep.PAYMENT_METHOD
                                CheckoutStep.PAYMENT_METHOD -> currentStep = CheckoutStep.DELIVERY_ADDRESS
                                CheckoutStep.DELIVERY_ADDRESS -> currentStep = CheckoutStep.CART_ITEMS
                                CheckoutStep.CART_ITEMS -> onBack()
                            }
                        },
                        modifier = Modifier.testTag("checkout_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Previous / Back")
                    }
                },
                actions = {
                    TextButton(onClick = { viewModel.clearCart() }) {
                        Text("Clear", color = MadhiraRed, fontSize = 12.sp)
                    }
                }
            )
        },
        bottomBar = {
            Surface(
                tonalElevation = 8.dp,
                shadowElevation = 12.dp,
                color = MaterialTheme.colorScheme.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    // Mini summary bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "${customerState.cartItems.sumOf { it.quantity }} items • ₹${pricing.grandTotal.toInt()}",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Delivering to: ${customerState.selectedAddress.title}",
                                fontSize = 11.sp,
                                color = Slate600
                            )
                        }

                        if (pricing.freeDeliveryRemaining <= 0) {
                            Surface(
                                color = MadhiraGreenLight,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = "FREE DELIVERY",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MadhiraGreen,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Step Navigation Controls (Previous & Next / Place Order)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Previous Button (Enabled on Steps 2, 3, 4)
                        OutlinedButton(
                            onClick = {
                                when (currentStep) {
                                    CheckoutStep.ORDER_REVIEW -> currentStep = CheckoutStep.PAYMENT_METHOD
                                    CheckoutStep.PAYMENT_METHOD -> currentStep = CheckoutStep.DELIVERY_ADDRESS
                                    CheckoutStep.DELIVERY_ADDRESS -> currentStep = CheckoutStep.CART_ITEMS
                                    CheckoutStep.CART_ITEMS -> onBack()
                                }
                            },
                            modifier = Modifier
                                .weight(0.4f)
                                .height(50.dp)
                                .testTag("checkout_prev_button"),
                            shape = RoundedCornerShape(12.dp),
                            enabled = !isPlacingOrder
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(if (currentStep == CheckoutStep.CART_ITEMS) "Back" else "Previous", fontSize = 13.sp)
                        }

                        // Next / Continue / Place Order Button
                        Button(
                            onClick = {
                                when (currentStep) {
                                    CheckoutStep.CART_ITEMS -> currentStep = CheckoutStep.DELIVERY_ADDRESS
                                    CheckoutStep.DELIVERY_ADDRESS -> currentStep = CheckoutStep.PAYMENT_METHOD
                                    CheckoutStep.PAYMENT_METHOD -> currentStep = CheckoutStep.ORDER_REVIEW
                                    CheckoutStep.ORDER_REVIEW -> {
                                        if (!isPlacingOrder) {
                                            isPlacingOrder = true
                                            val placed = viewModel.placeOrder(selectedPaymentMethod)
                                            if (placed != null) {
                                                onOrderPlaced(placed)
                                            }
                                        }
                                    }
                                }
                            },
                            modifier = Modifier
                                .weight(0.6f)
                                .height(50.dp)
                                .testTag("checkout_next_button"),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (currentStep == CheckoutStep.ORDER_REVIEW) MadhiraGreen else MadhiraOrangePrimary
                            ),
                            enabled = !isPlacingOrder
                        ) {
                            if (isPlacingOrder) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp))
                            } else {
                                Text(
                                    text = when (currentStep) {
                                        CheckoutStep.CART_ITEMS -> "Continue to Address"
                                        CheckoutStep.DELIVERY_ADDRESS -> "Continue to Payment"
                                        CheckoutStep.PAYMENT_METHOD -> "Review Summary"
                                        CheckoutStep.ORDER_REVIEW -> "Place Order • ₹${pricing.grandTotal.toInt()}"
                                    },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = if (currentStep == CheckoutStep.ORDER_REVIEW) Icons.Default.CheckCircle else Icons.AutoMirrored.Filled.ArrowForward,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                    }
                }
            }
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
            // Stepper Visual Indicator
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CheckoutStep.values().forEachIndexed { index, step ->
                        val isPassedOrCurrent = step.stepNumber <= currentStep.stepNumber
                        val isCurrent = step == currentStep

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isCurrent) MadhiraOrangePrimary else if (isPassedOrCurrent) MadhiraGreen else Slate300
                                    )
                                    .clickable {
                                        // Allow jump back to already validated steps
                                        if (step.stepNumber < currentStep.stepNumber) {
                                            currentStep = step
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (step.stepNumber < currentStep.stepNumber) {
                                    Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                } else {
                                    Text(
                                        text = "${step.stepNumber}",
                                        color = if (isPassedOrCurrent) Color.White else Slate700,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp
                                    )
                                }
                            }

                            if (index < CheckoutStep.values().size - 1) {
                                Spacer(modifier = Modifier.width(6.dp))
                                HorizontalDivider(
                                    modifier = Modifier.width(36.dp),
                                    thickness = 2.dp,
                                    color = if (step.stepNumber < currentStep.stepNumber) MadhiraGreen else Slate300
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                            }
                        }
                    }
                }
            }

            // Step Content Switcher
            when (currentStep) {
                CheckoutStep.CART_ITEMS -> {
                    // Free delivery notification
                    if (pricing.freeDeliveryRemaining > 0) {
                        item {
                            Surface(
                                color = Color(0xFFFEF3C7),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "🛵 Add items worth ₹${pricing.freeDeliveryRemaining.toInt()} more for FREE Delivery!",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF92400E),
                                    modifier = Modifier.padding(10.dp)
                                )
                            }
                        }
                    }

                    // Order items list
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "ITEMS FROM ${customerState.cartBusiness?.name ?: "STORE"}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate600,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                customerState.cartItems.forEach { item ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            VegNonVegBadge(isVeg = item.product.isVeg)
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(
                                                    text = item.product.name,
                                                    fontWeight = FontWeight.SemiBold,
                                                    fontSize = 14.sp
                                                )
                                                Text(
                                                    text = "₹${item.unitPrice.toInt()} each",
                                                    fontSize = 12.sp,
                                                    color = Slate600
                                                )
                                            }
                                        }

                                        QuantityStepper(
                                            quantity = item.quantity,
                                            onIncrease = { viewModel.updateCartItemQuantity(item, 1) },
                                            onDecrease = { viewModel.updateCartItemQuantity(item, -1) }
                                        )

                                        Spacer(modifier = Modifier.width(12.dp))
                                        Text(
                                            text = "₹${item.totalPrice.toInt()}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Cooking / Delivery Notes
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "SPECIAL INSTRUCTIONS",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate600,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = deliveryInstructions,
                                    onValueChange = { deliveryInstructions = it },
                                    placeholder = { Text("e.g. Less spicy, leave at door, call before delivery...", fontSize = 12.sp) },
                                    modifier = Modifier.fillMaxWidth(),
                                    maxLines = 2
                                )
                            }
                        }
                    }
                }

                CheckoutStep.DELIVERY_ADDRESS -> {
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "CHOOSE DELIVERY DESTINATION",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate600,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                savedAddresses.forEach { addr ->
                                    val isSelected = addr.id == customerState.selectedAddress.id
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp)
                                            .clickable { viewModel.setSelectedAddress(addr) },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) MadhiraOrangeLight else Slate100,
                                        border = if (isSelected) androidx.compose.foundation.BorderStroke(1.5.dp, MadhiraOrangePrimary) else null
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = isSelected,
                                                onClick = { viewModel.setSelectedAddress(addr) },
                                                colors = RadioButtonDefaults.colors(selectedColor = MadhiraOrangePrimary)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Column {
                                                Text(text = addr.title, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                                Text(text = addr.fullAddress, fontSize = 12.sp, color = Slate700)
                                                if (addr.landmark.isNotBlank()) {
                                                    Text(text = "Landmark: ${addr.landmark}", fontSize = 11.sp, color = Slate500)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                CheckoutStep.PAYMENT_METHOD -> {
                    // Coupons
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "OFFERS & COUPONS",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate600,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                if (pricing.appliedCoupon != null) {
                                    Surface(
                                        color = MadhiraGreenLight,
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(
                                                    text = "✅ '${pricing.appliedCoupon.code}' Applied",
                                                    fontWeight = FontWeight.Bold,
                                                    color = MadhiraGreen,
                                                    fontSize = 13.sp
                                                )
                                                Text(
                                                    text = "Saved ₹${pricing.couponDiscount.toInt()}!",
                                                    fontSize = 11.sp,
                                                    color = Slate700
                                                )
                                            }
                                            TextButton(onClick = { viewModel.removeCoupon() }) {
                                                Text("Remove", color = MadhiraRed, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedTextField(
                                            value = promoInput,
                                            onValueChange = { promoInput = it.uppercase() },
                                            placeholder = { Text("Code (e.g. MADHIRAONE)", fontSize = 12.sp) },
                                            modifier = Modifier.weight(1f),
                                            singleLine = true
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Button(
                                            onClick = {
                                                viewModel.applyCoupon(promoInput)
                                                promoInput = ""
                                            },
                                            colors = ButtonDefaults.buttonColors(containerColor = MadhiraOrangePrimary)
                                        ) {
                                            Text("Apply")
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(8.dp))
                                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        items(CouponEngine.AVAILABLE_COUPONS) { c ->
                                            SuggestionChip(
                                                onClick = { viewModel.applyCoupon(c.code) },
                                                label = { Text("🏷️ ${c.code}") }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Payment method options
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "SELECT PAYMENT MODE",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate600,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(8.dp))

                                PaymentMethod.values().forEach { method ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedPaymentMethod = method }
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        RadioButton(
                                            selected = selectedPaymentMethod == method,
                                            onClick = { selectedPaymentMethod = method },
                                            colors = RadioButtonDefaults.colors(selectedColor = MadhiraOrangePrimary)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Column {
                                            Text(text = method.title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                                            Text(
                                                text = when (method) {
                                                    PaymentMethod.UPI -> "Google Pay, PhonePe, Paytm, BHIM"
                                                    PaymentMethod.CARD -> "Credit & Debit Cards (Visa, Mastercard, RuPay)"
                                                    PaymentMethod.COD -> "Pay cash upon arrival"
                                                },
                                                fontSize = 11.sp,
                                                color = Slate500
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                CheckoutStep.ORDER_REVIEW -> {
                    // Final summary card
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(
                                    text = "FINAL ORDER BREAKDOWN",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Slate600,
                                    letterSpacing = 1.sp
                                )
                                Spacer(modifier = Modifier.height(10.dp))

                                BillRow("Item Subtotal", "₹${pricing.subtotal.toInt()}")
                                if (pricing.couponDiscount > 0) {
                                    BillRow("Coupon Savings", "-₹${pricing.couponDiscount.toInt()}", isGreen = true)
                                }
                                BillRow(
                                    label = "Delivery Fee (Madhira Town)",
                                    value = if (pricing.deliveryFee == 0.0) "FREE" else "₹${pricing.deliveryFee.toInt()}",
                                    isGreen = pricing.deliveryFee == 0.0
                                )
                                BillRow("Platform Fee", "₹${pricing.platformFee.toInt()}")
                                BillRow("Taxes & GST (5%)", "₹${pricing.taxesAndGst.toInt()}")

                                HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = Slate200)

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "Total Payable Amount",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 15.sp,
                                        color = Slate900
                                    )
                                    Text(
                                        text = "₹${pricing.grandTotal.toInt()}",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 18.sp,
                                        color = MadhiraOrangeDark
                                    )
                                }
                            }
                        }
                    }

                    // Destination & Mode Recap Card
                    item {
                        Card(
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Slate100)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(text = "📍 Delivering To: ${customerState.selectedAddress.title}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text(text = customerState.selectedAddress.fullAddress, fontSize = 12.sp, color = Slate600)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(text = "💳 Payment Mode: ${selectedPaymentMethod.title}", fontWeight = FontWeight.SemiBold, fontSize = 12.sp, color = MadhiraIndigo)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BillRow(label: String, value: String, isGreen: Boolean = false) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 13.sp, color = Slate700)
        Text(
            text = value,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = if (isGreen) MadhiraGreen else Slate900
        )
    }
}
