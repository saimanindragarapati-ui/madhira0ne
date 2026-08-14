package com.example.ui.auth

import android.app.Activity
import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.PartnerApprovalStatus
import com.example.model.Role
import com.example.ui.theme.*
import com.example.viewmodel.AuthUiState
import com.example.viewmodel.MadhiraViewModel

/**
 * Root Auth Controller that routes to one of four completely isolated role flows.
 */
@Composable
fun AuthScreen(
    viewModel: MadhiraViewModel,
    authUiState: AuthUiState,
    modifier: Modifier = Modifier
) {
    when (authUiState.activePortal) {
        Role.CUSTOMER -> CustomerAuthFlow(viewModel = viewModel, authUiState = authUiState, modifier = modifier)
        Role.BUSINESS -> BusinessAuthFlow(viewModel = viewModel, authUiState = authUiState, modifier = modifier)
        Role.DELIVERY -> DeliveryAuthFlow(viewModel = viewModel, authUiState = authUiState, modifier = modifier)
        Role.ADMIN -> AdminAuthFlow(viewModel = viewModel, authUiState = authUiState, modifier = modifier)
    }
}

// =========================================================================
// 1. CUSTOMER AUTHENTICATION FLOW (Consumer Shopping & Delivery)
// =========================================================================
@Composable
fun CustomerAuthFlow(
    viewModel: MadhiraViewModel,
    authUiState: AuthUiState,
    modifier: Modifier = Modifier
) {
    if (!authUiState.isOtpSent) {
        CustomerLoginScreen(viewModel = viewModel, authUiState = authUiState, modifier = modifier)
    } else {
        CustomerOtpScreen(viewModel = viewModel, authUiState = authUiState, modifier = modifier)
    }
}

@Composable
fun CustomerLoginScreen(
    viewModel: MadhiraViewModel,
    authUiState: AuthUiState,
    modifier: Modifier = Modifier
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(scrollState)
    ) {
        // Consumer Hero Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(280.dp)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            MadhiraOrangePrimary,
                            Color(0xFFFF7043),
                            Color(0xFFFF8A65)
                        )
                    )
                )
                .statusBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            Column {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    modifier = Modifier.size(52.dp),
                    shadowElevation = 4.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Fastfood,
                            contentDescription = "Madhira One",
                            tint = MadhiraOrangePrimary,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "MADHIRA ONE",
                    fontWeight = FontWeight.Black,
                    fontSize = 28.sp,
                    color = Color.White,
                    letterSpacing = 1.5.sp
                )
                Text(
                    text = "Everything Madhira Needs, In One Place.",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.95f)
                )
                Text(
                    text = "మధిర సూపర్ యాప్ • Food, Groceries & Local Services",
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
            }
        }

        // Login Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = "Enter your mobile number",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "We will send an SMS OTP for verification",
                    fontSize = 13.sp,
                    color = Slate600
                )

                Spacer(modifier = Modifier.height(20.dp))

                OutlinedTextField(
                    value = authUiState.phoneNumber,
                    onValueChange = { if (it.length <= 10) viewModel.setAuthPhoneNumber(it) },
                    label = { Text("Mobile Number") },
                    placeholder = { Text("98480 11223") },
                    leadingIcon = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(start = 12.dp, end = 6.dp)
                        ) {
                            Text("🇮🇳 +91", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(6.dp))
                            VerticalDivider(modifier = Modifier.height(20.dp), color = Slate300)
                        }
                    },
                    trailingIcon = {
                        if (authUiState.phoneNumber.isNotEmpty()) {
                            IconButton(onClick = { viewModel.setAuthPhoneNumber("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                            }
                        }
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("customer_phone_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                if (authUiState.authError != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = authUiState.authError,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                val context = LocalContext.current
                val activity = context as? Activity

                Button(
                    onClick = { viewModel.sendCustomerOtp(activity) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("customer_continue_btn"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MadhiraOrangePrimary),
                    enabled = authUiState.phoneNumber.length >= 10 && !authUiState.isVerifying
                ) {
                    if (authUiState.isVerifying) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text("CONTINUE", fontWeight = FontWeight.Bold, fontSize = 15.sp, letterSpacing = 1.sp)
                        Spacer(modifier = Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(18.dp))
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "By continuing, you agree to our Terms of Service & Privacy Policy",
                    fontSize = 11.sp,
                    color = Slate500,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        // Partner & Admin Portals Footer
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Partner with Madhira One",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Slate600
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    TextButton(onClick = { viewModel.selectPortal(Role.BUSINESS) }) {
                        Icon(Icons.Default.Storefront, contentDescription = null, modifier = Modifier.size(16.dp), tint = MadhiraTeal)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Merchant Hub", fontSize = 12.sp, color = MadhiraTeal, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { viewModel.selectPortal(Role.DELIVERY) }) {
                        Icon(Icons.Default.TwoWheeler, contentDescription = null, modifier = Modifier.size(16.dp), tint = MadhiraIndigo)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delivery Fleet", fontSize = 12.sp, color = MadhiraIndigo, fontWeight = FontWeight.Bold)
                    }
                    TextButton(onClick = { viewModel.selectPortal(Role.ADMIN) }) {
                        Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.size(16.dp), tint = MadhiraRed)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Admin", fontSize = 12.sp, color = MadhiraRed, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CustomerOtpScreen(
    viewModel: MadhiraViewModel,
    authUiState: AuthUiState,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity

    VerifyOtpScreen(
        verificationId = authUiState.verificationId,
        phoneNumber = authUiState.phoneNumber,
        otpDigits = authUiState.otpDigits,
        isVerifying = authUiState.isVerifying,
        resendCountdown = authUiState.resendCountdown,
        resendAvailable = authUiState.resendAvailable,
        errorMessage = authUiState.authError,
        onOtpChange = { viewModel.setOtpDigits(it) },
        onVerify = { viewModel.verifyCustomerOtp() },
        onResendOtp = { viewModel.resendCustomerOtp(activity) },
        onChangeNumber = { viewModel.resetAuthFlow() },
        onBack = { viewModel.resetAuthFlow() },
        modifier = modifier
    )
}

// =========================================================================
// 2. BUSINESS AUTHENTICATION FLOW (Merchant / Store Partner)
// =========================================================================
@Composable
fun BusinessAuthFlow(
    viewModel: MadhiraViewModel,
    authUiState: AuthUiState,
    modifier: Modifier = Modifier
) {
    if (!authUiState.isOtpSent) {
        BusinessLoginScreen(viewModel = viewModel, authUiState = authUiState, modifier = modifier)
    } else {
        BusinessOtpScreen(viewModel = viewModel, authUiState = authUiState, modifier = modifier)
    }
}

@Composable
fun BusinessLoginScreen(
    viewModel: MadhiraViewModel,
    authUiState: AuthUiState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Merchant Header
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .background(Brush.verticalGradient(listOf(MadhiraTeal, Color(0xFF00796B))))
                .statusBarsPadding()
                .padding(20.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { viewModel.selectPortal(Role.CUSTOMER) },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White.copy(alpha = 0.2f)
                    ) {
                        Text(
                            text = "MERCHANT PORTAL",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "MADHIRA ONE BUSINESS",
                    fontWeight = FontWeight.Black,
                    fontSize = 24.sp,
                    color = Color.White
                )
                Text(
                    text = "Manage your restaurant, grocery, or shop in Madhira",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.9f)
                )
            }
        }

        // Login Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(
                    text = "Merchant Mobile Number",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
                Text(
                    text = "Enter your registered store owner phone number",
                    fontSize = 12.sp,
                    color = Slate600
                )
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = authUiState.phoneNumber,
                    onValueChange = { if (it.length <= 10) viewModel.setAuthPhoneNumber(it) },
                    label = { Text("Business Phone") },
                    leadingIcon = { Text("🇮🇳 +91 ", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("business_phone_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                if (authUiState.authError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(authUiState.authError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { viewModel.sendBusinessOtp() },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("business_continue_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MadhiraTeal),
                    enabled = authUiState.phoneNumber.length >= 10 && !authUiState.isVerifying
                ) {
                    if (authUiState.isVerifying) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text("CONTINUE TO VERIFY", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun BusinessOtpScreen(
    viewModel: MadhiraViewModel,
    authUiState: AuthUiState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(24.dp)
    ) {
        IconButton(onClick = { viewModel.resetAuthFlow() }) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text("Verify Merchant Account", fontWeight = FontWeight.Black, fontSize = 22.sp)
        Text("Enter OTP sent to registered number +91 ${authUiState.phoneNumber}", fontSize = 13.sp, color = Slate600)
        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = authUiState.otpDigits,
            onValueChange = { if (it.length <= 6) viewModel.setOtpDigits(it) },
            label = { Text("6-Digit OTP") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth().testTag("business_otp_input"),
            shape = RoundedCornerShape(12.dp)
        )

        if (authUiState.authError != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(authUiState.authError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { viewModel.verifyBusinessOtp() },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("business_verify_btn"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MadhiraTeal),
            enabled = authUiState.otpDigits.length == 6 && !authUiState.isVerifying
        ) {
            if (authUiState.isVerifying) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
            } else {
                Text("VERIFY & OPEN DASHBOARD", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// =========================================================================
// 3. DELIVERY AUTHENTICATION FLOW (Rider / Fleet Partner)
// =========================================================================
@Composable
fun DeliveryAuthFlow(
    viewModel: MadhiraViewModel,
    authUiState: AuthUiState,
    modifier: Modifier = Modifier
) {
    if (!authUiState.isOtpSent) {
        DeliveryLoginScreen(viewModel = viewModel, authUiState = authUiState, modifier = modifier)
    } else {
        DeliveryOtpScreen(viewModel = viewModel, authUiState = authUiState, modifier = modifier)
    }
}

@Composable
fun DeliveryLoginScreen(
    viewModel: MadhiraViewModel,
    authUiState: AuthUiState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .background(Brush.verticalGradient(listOf(MadhiraIndigo, Color(0xFF283593))))
                .statusBarsPadding()
                .padding(20.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.selectPortal(Role.CUSTOMER) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = Color.White.copy(alpha = 0.2f)) {
                        Text(
                            text = "DELIVERY FLEET",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text("MADHIRA ONE DELIVERY", fontWeight = FontWeight.Black, fontSize = 24.sp, color = Color.White)
                Text("Deliver smarter and earn with Madhira One", fontSize = 13.sp, color = Color.White.copy(alpha = 0.9f))
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Rider Mobile Number", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Enter registered delivery partner phone number", fontSize = 12.sp, color = Slate600)
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = authUiState.phoneNumber,
                    onValueChange = { if (it.length <= 10) viewModel.setAuthPhoneNumber(it) },
                    label = { Text("Rider Phone") },
                    leadingIcon = { Text("🇮🇳 +91 ", fontWeight = FontWeight.Bold, modifier = Modifier.padding(start = 12.dp)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("delivery_phone_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                if (authUiState.authError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(authUiState.authError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { viewModel.sendDeliveryOtp() },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("delivery_continue_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MadhiraIndigo),
                    enabled = authUiState.phoneNumber.length >= 10 && !authUiState.isVerifying
                ) {
                    if (authUiState.isVerifying) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text("CONTINUE TO VERIFY", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun DeliveryOtpScreen(
    viewModel: MadhiraViewModel,
    authUiState: AuthUiState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(24.dp)
    ) {
        IconButton(onClick = { viewModel.resetAuthFlow() }) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text("Verify Rider Account", fontWeight = FontWeight.Black, fontSize = 22.sp)
        Text("Enter OTP sent to +91 ${authUiState.phoneNumber}", fontSize = 13.sp, color = Slate600)
        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = authUiState.otpDigits,
            onValueChange = { if (it.length <= 6) viewModel.setOtpDigits(it) },
            label = { Text("6-Digit OTP") },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth().testTag("delivery_otp_input"),
            shape = RoundedCornerShape(12.dp)
        )

        if (authUiState.authError != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(authUiState.authError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { viewModel.verifyDeliveryOtp() },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("delivery_verify_btn"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MadhiraIndigo),
            enabled = authUiState.otpDigits.length == 6 && !authUiState.isVerifying
        ) {
            if (authUiState.isVerifying) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
            } else {
                Text("VERIFY & OPEN RIDER DASHBOARD", fontWeight = FontWeight.Bold)
            }
        }
    }
}

// =========================================================================
// 4. ADMIN AUTHENTICATION FLOW (Platform Control Center)
// =========================================================================
@Composable
fun AdminAuthFlow(
    viewModel: MadhiraViewModel,
    authUiState: AuthUiState,
    modifier: Modifier = Modifier
) {
    if (!authUiState.isMfaStep) {
        AdminLoginScreen(viewModel = viewModel, authUiState = authUiState, modifier = modifier)
    } else {
        AdminMfaScreen(viewModel = viewModel, authUiState = authUiState, modifier = modifier)
    }
}

@Composable
fun AdminLoginScreen(
    viewModel: MadhiraViewModel,
    authUiState: AuthUiState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(240.dp)
                .background(Brush.verticalGradient(listOf(MadhiraRed, Color(0xFFB71C1C))))
                .statusBarsPadding()
                .padding(20.dp),
            contentAlignment = Alignment.BottomStart
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { viewModel.selectPortal(Role.CUSTOMER) }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = Color.White.copy(alpha = 0.2f)) {
                        Text(
                            text = "SECURE OPERATIONS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
                Text("MADHIRA ONE", fontWeight = FontWeight.Black, fontSize = 24.sp, color = Color.White)
                Text("ADMIN CONTROL CENTER", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                Text("Operations, Commission, Support & Platform Management", fontSize = 12.sp, color = Color.White.copy(alpha = 0.85f))
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth().padding(20.dp),
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Administrator Login", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text("Enter your authorized operations credentials", fontSize = 12.sp, color = Slate600)
                Spacer(modifier = Modifier.height(16.dp))

                OutlinedTextField(
                    value = authUiState.adminEmail,
                    onValueChange = { viewModel.setAdminEmail(it) },
                    label = { Text("Admin Email") },
                    leadingIcon = { Icon(Icons.Default.Email, contentDescription = null, tint = MadhiraRed) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_email_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = authUiState.adminPassword,
                    onValueChange = { viewModel.setAdminPassword(it) },
                    label = { Text("Master Password") },
                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, tint = MadhiraRed) },
                    visualTransformation = PasswordVisualTransformation(),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("admin_password_input"),
                    shape = RoundedCornerShape(12.dp)
                )

                if (authUiState.authError != null) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(authUiState.authError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                }

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = { viewModel.verifyAdminPassword() },
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_continue_btn"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MadhiraRed),
                    enabled = !authUiState.isVerifying
                ) {
                    if (authUiState.isVerifying) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
                    } else {
                        Text("CONTINUE TO 2FA / MFA", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun AdminMfaScreen(
    viewModel: MadhiraViewModel,
    authUiState: AuthUiState,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(24.dp)
    ) {
        IconButton(onClick = { viewModel.resetAuthFlow() }) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
        }
        Spacer(modifier = Modifier.height(20.dp))
        Text("Two-Factor Authentication", fontWeight = FontWeight.Black, fontSize = 22.sp)
        Text("Enter the 6-digit authenticator code from your hardware / app token", fontSize = 13.sp, color = Slate600)
        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = authUiState.adminMfaCode,
            onValueChange = { if (it.length <= 6) viewModel.setAdminMfaCode(it) },
            label = { Text("6-Digit MFA Token") },
            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null, tint = MadhiraRed) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            modifier = Modifier.fillMaxWidth().testTag("admin_mfa_input"),
            shape = RoundedCornerShape(12.dp)
        )

        if (authUiState.authError != null) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(authUiState.authError, color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = { viewModel.verifyAdminMfaAndLogin() },
            modifier = Modifier.fillMaxWidth().height(50.dp).testTag("admin_mfa_verify_btn"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MadhiraRed),
            enabled = authUiState.adminMfaCode.length == 6 && !authUiState.isVerifying
        ) {
            if (authUiState.isVerifying) {
                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(24.dp))
            } else {
                Text("AUTHENTICATE ADMIN CONSOLE", fontWeight = FontWeight.Bold)
            }
        }
    }
}
