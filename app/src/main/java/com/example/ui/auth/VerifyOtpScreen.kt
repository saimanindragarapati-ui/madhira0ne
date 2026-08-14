package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.*

/**
 * Production-ready VerifyOtpScreen component for Firebase Phone Auth.
 * Accepts verificationId and provides interactive 6-digit OTP fields,
 * supporting cooldown timer, resend SMS, change number, and back navigation.
 */
@Composable
fun VerifyOtpScreen(
    verificationId: String,
    phoneNumber: String,
    otpDigits: String,
    isVerifying: Boolean,
    resendCountdown: Int,
    resendAvailable: Boolean,
    errorMessage: String?,
    onOtpChange: (String) -> Unit,
    onVerify: () -> Unit,
    onResendOtp: () -> Unit,
    onChangeNumber: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .padding(24.dp)
            .testTag("verify_otp_screen")
    ) {
        // Top Navigation Bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .testTag("otp_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back to Login",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            Spacer(modifier = Modifier.weight(1f))
            Surface(
                color = MadhiraOrangeLight,
                shape = RoundedCornerShape(8.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = null,
                        modifier = Modifier.size(12.dp),
                        tint = MadhiraOrangePrimary
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "Secure Supabase Auth",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MadhiraOrangePrimary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Title & Description
        Text(
            text = "Verify OTP",
            fontWeight = FontWeight.Black,
            fontSize = 26.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(modifier = Modifier.height(8.dp))

        val formattedPhone = if (phoneNumber.startsWith("+91")) {
            val digits = phoneNumber.removePrefix("+91").trim()
            if (digits.length == 10) "+91 ${digits.take(5)} ${digits.takeLast(5)}" else phoneNumber
        } else {
            "+91 $phoneNumber"
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.PhoneAndroid,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
                tint = Slate500
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = "OTP sent to: $formattedPhone",
                fontSize = 14.sp,
                color = Slate600,
                fontWeight = FontWeight.Medium
            )
        }

        Spacer(modifier = Modifier.height(32.dp))

        // 6-Digit Interactive OTP Box Field
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            // Hidden basic text field capturing keystrokes
            BasicTextField(
                value = otpDigits,
                onValueChange = { input ->
                    val filtered = input.filter { it.isDigit() }.take(6)
                    onOtpChange(filtered)
                },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier
                    .matchParentSize()
                    .testTag("otp_input_field"),
                decorationBox = { /* Invisible input overlay */ }
            )

            // Visual 6-Digit Cells
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                for (i in 0 until 6) {
                    val char = otpDigits.getOrNull(i)?.toString() ?: ""
                    val isFocused = otpDigits.length == i
                    val isFilled = char.isNotEmpty()

                    Box(
                        modifier = Modifier
                            .size(width = 46.dp, height = 54.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isFocused) MaterialTheme.colorScheme.surface
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            )
                            .border(
                                width = if (isFocused) 2.dp else 1.dp,
                                color = when {
                                    errorMessage != null -> MaterialTheme.colorScheme.error
                                    isFocused -> MadhiraOrangePrimary
                                    isFilled -> MadhiraOrangePrimary.copy(alpha = 0.6f)
                                    else -> MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = RoundedCornerShape(12.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = char,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Error message banner
        AnimatedVisibility(
            visible = !errorMessage.isNullOrBlank(),
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            if (errorMessage != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.ErrorOutline,
                            contentDescription = "Error",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = errorMessage,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Verify & Continue Button
        Button(
            onClick = onVerify,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("verify_otp_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = MadhiraOrangePrimary),
            enabled = otpDigits.length == 6 && !isVerifying
        ) {
            if (isVerifying) {
                CircularProgressIndicator(
                    color = Color.White,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(24.dp)
                )
            } else {
                Text(
                    text = "VERIFY & CONTINUE",
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    letterSpacing = 1.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        // Resend Timer and Actions
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (resendCountdown > 0) {
                    "Resend OTP in 00:${resendCountdown.toString().padStart(2, '0')}"
                } else {
                    "Didn't receive the SMS code?"
                },
                fontSize = 13.sp,
                color = Slate500
            )

            TextButton(
                onClick = onResendOtp,
                enabled = resendAvailable && !isVerifying,
                modifier = Modifier.testTag("resend_otp_button")
            ) {
                Text(
                    text = "Resend SMS",
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = if (resendAvailable && !isVerifying) MadhiraOrangePrimary else Slate400
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Change Number Button
        TextButton(
            onClick = onChangeNumber,
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .testTag("change_number_button")
        ) {
            Text(
                text = "Change Mobile Number",
                color = Slate600,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
