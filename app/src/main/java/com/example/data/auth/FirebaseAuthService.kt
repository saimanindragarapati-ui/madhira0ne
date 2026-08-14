package com.example.data.auth

import android.app.Activity
import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseException
import com.google.firebase.FirebaseOptions
import com.google.firebase.FirebaseTooManyRequestsException
import com.google.firebase.auth.*
import kotlinx.coroutines.tasks.await
import java.util.concurrent.TimeUnit

sealed class PhoneAuthResult {
    data class CodeSent(
        val verificationId: String,
        val token: PhoneAuthProvider.ForceResendingToken
    ) : PhoneAuthResult()

    data class VerificationCompleted(val user: FirebaseUser) : PhoneAuthResult()
    data class VerificationFailed(val errorMessage: String, val rawError: String?) : PhoneAuthResult()
    data class AutoRetrievalTimeout(val verificationId: String) : PhoneAuthResult()
}

class FirebaseAuthService(
    private val context: Context
) {
    companion object {
        private const val TAG = "MadhiraPhoneAuth"

        fun ensureFirebaseInitialized(context: Context): FirebaseApp? {
            return try {
                if (FirebaseApp.getApps(context).isEmpty()) {
                    FirebaseApp.initializeApp(context)
                } else {
                    FirebaseApp.getInstance()
                }
            } catch (e: Exception) {
                Log.e(TAG, "AUTH_VERIFICATION_FAILED: FirebaseApp initialization error: ${e.message}")
                null
            }
        }

        /**
         * Normalizes phone number to E.164 format.
         * Default to India (+91) if 10-digit number without country prefix is provided.
         * Example: "9848011223" -> "+919848011223"
         */
        fun normalizePhoneNumber(input: String): String {
            val digitsOnly = input.replace(Regex("[^0-9+]"), "")
            return when {
                digitsOnly.startsWith("+91") && digitsOnly.length == 13 -> digitsOnly
                digitsOnly.startsWith("+") -> digitsOnly
                digitsOnly.length == 10 -> "+91$digitsOnly"
                digitsOnly.length == 11 && digitsOnly.startsWith("0") -> "+91${digitsOnly.substring(1)}"
                digitsOnly.length == 12 && digitsOnly.startsWith("91") -> "+$digitsOnly"
                else -> "+91$digitsOnly"
            }
        }

        fun isValidE164(phone: String): Boolean {
            return phone.matches(Regex("^\\+91[6-9]\\d{9}$")) || phone.matches(Regex("^\\+[1-9]\\d{9,14}$"))
        }

        fun mapFirebaseException(e: Exception): String {
            val msg = e.message ?: ""
            return when {
                msg.contains("API key not valid", ignoreCase = true) || msg.contains("API_KEY_INVALID", ignoreCase = true) || msg.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) -> {
                    "Authentication configuration is unavailable. Please try again later."
                }
                e is FirebaseAuthInvalidCredentialsException || msg.contains("INVALID_VERIFICATION_CODE", ignoreCase = true) || msg.contains("invalid code", ignoreCase = true) -> {
                    if (msg.contains("verification code", ignoreCase = true) || msg.contains("sms", ignoreCase = true) || msg.contains("otp", ignoreCase = true)) {
                        "Incorrect verification code."
                    } else {
                        "Enter a valid mobile number."
                    }
                }
                msg.contains("SESSION_EXPIRED", ignoreCase = true) || msg.contains("EXPIRED_CODE", ignoreCase = true) -> {
                    "Verification code expired. Request a new code."
                }
                e is FirebaseTooManyRequestsException || msg.contains("TOO_MANY_REQUESTS", ignoreCase = true) || msg.contains("QUOTA_EXCEEDED", ignoreCase = true) -> {
                    "Too many attempts. Please wait and try again."
                }
                msg.contains("NETWORK", ignoreCase = true) || msg.contains("network_error", ignoreCase = true) || msg.contains("offline", ignoreCase = true) -> {
                    "Check your internet connection and try again."
                }
                msg.contains("APP_NOT_AUTHORIZED", ignoreCase = true) || msg.contains("UNAUTHORIZED_DOMAIN", ignoreCase = true) -> {
                    "Authentication configuration is unavailable. Please try again later."
                }
                msg.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) -> {
                    "Authentication configuration is unavailable. Please try again later."
                }
                else -> {
                    "Authentication configuration is unavailable. Please try again later."
                }
            }
        }
    }

    private val auth: FirebaseAuth? by lazy {
        val app = ensureFirebaseInitialized(context)
        if (app != null) {
            FirebaseAuth.getInstance(app)
        } else {
            try {
                FirebaseAuth.getInstance()
            } catch (e: Exception) {
                Log.e(TAG, "AUTH_VERIFICATION_FAILED: FirebaseAuth instance unavailable: ${e.message}")
                null
            }
        }
    }

    val currentUser: FirebaseUser?
        get() = try { auth?.currentUser } catch (e: Exception) { null }

    /**
     * Sends verification SMS OTP to E.164 formatted phone number.
     */
    fun startPhoneNumberVerification(
        phoneNumber: String,
        activity: Activity?,
        resendingToken: PhoneAuthProvider.ForceResendingToken? = null,
        onResult: (PhoneAuthResult) -> Unit
    ) {
        val normalized = normalizePhoneNumber(phoneNumber)
        Log.i(TAG, "AUTH_START: Initiating phone verification")
        Log.i(TAG, "AUTH_PHONE_VALIDATED: Length=${normalized.length}")

        if (!isValidE164(normalized)) {
            Log.w(TAG, "AUTH_VERIFICATION_FAILED: Invalid phone format")
            onResult(PhoneAuthResult.VerificationFailed("Enter a valid mobile number.", "INVALID_FORMAT"))
            return
        }

        val authInstance = auth
        if (authInstance == null) {
            Log.e(TAG, "AUTH_VERIFICATION_FAILED: FirebaseAuth instance is null")
            onResult(PhoneAuthResult.VerificationFailed("Authentication configuration is unavailable. Please try again later.", "AUTH_UNAVAILABLE"))
            return
        }

        val callbacks = object : PhoneAuthProvider.OnVerificationStateChangedCallbacks() {
            override fun onVerificationCompleted(credential: PhoneAuthCredential) {
                Log.i(TAG, "AUTH_VERIFICATION_COMPLETED: Instant verification or auto-retrieval completed")
                // Sign in with the retrieved credential
                authInstance.signInWithCredential(credential)
                    .addOnSuccessListener { authResult ->
                        val user = authResult.user
                        if (user != null) {
                            Log.i(TAG, "AUTH_OTP_VERIFY_SUCCESS: Instant sign-in succeeded")
                            onResult(PhoneAuthResult.VerificationCompleted(user))
                        } else {
                            onResult(PhoneAuthResult.VerificationFailed("Authentication configuration is unavailable. Please try again later.", null))
                        }
                    }
                    .addOnFailureListener { ex ->
                        Log.e(TAG, "AUTH_VERIFICATION_FAILED: Sign-in failure: ${ex.message}")
                        onResult(PhoneAuthResult.VerificationFailed(mapFirebaseException(ex), ex.message))
                    }
            }

            override fun onVerificationFailed(e: FirebaseException) {
                Log.e(TAG, "AUTH_VERIFICATION_FAILED: Verification failed: ${e.message}")
                val userMessage = mapFirebaseException(e)
                onResult(PhoneAuthResult.VerificationFailed(userMessage, e.message))
            }

            override fun onCodeSent(
                verificationId: String,
                token: PhoneAuthProvider.ForceResendingToken
            ) {
                Log.i(TAG, "AUTH_CODE_SENT: SMS OTP dispatched successfully")
                onResult(PhoneAuthResult.CodeSent(verificationId, token))
            }

            override fun onCodeAutoRetrievalTimeOut(verificationId: String) {
                Log.i(TAG, "AUTH_AUTO_RETRIEVAL_TIMEOUT")
                onResult(PhoneAuthResult.AutoRetrievalTimeout(verificationId))
            }
        }

        val optionsBuilder = PhoneAuthOptions.newBuilder(authInstance)
            .setPhoneNumber(normalized)
            .setTimeout(60L, TimeUnit.SECONDS)
            .setCallbacks(callbacks)

        if (activity != null) {
            optionsBuilder.setActivity(activity)
        }

        if (resendingToken != null) {
            optionsBuilder.setForceResendingToken(resendingToken)
        }

        try {
            PhoneAuthProvider.verifyPhoneNumber(optionsBuilder.build())
        } catch (e: Exception) {
            Log.e(TAG, "AUTH_VERIFICATION_FAILED: PhoneAuthProvider exception: ${e.message}")
            onResult(PhoneAuthResult.VerificationFailed(mapFirebaseException(e), e.message))
        }
    }

    /**
     * Verifies the 6-digit OTP entered by the user against the verificationId.
     */
    suspend fun verifyOtpCode(
        verificationId: String,
        otpCode: String
    ): Result<FirebaseUser> {
        Log.i(TAG, "AUTH_OTP_VERIFY_STARTED")
        val authInstance = auth ?: return Result.failure(Exception("Authentication configuration is unavailable. Please try again later."))
        return try {
            val credential = PhoneAuthProvider.getCredential(verificationId, otpCode.trim())
            val authResult = authInstance.signInWithCredential(credential).await()
            val user = authResult.user
            if (user != null) {
                Log.i(TAG, "AUTH_OTP_VERIFY_SUCCESS")
                Result.success(user)
            } else {
                Log.e(TAG, "AUTH_OTP_VERIFY_FAILED: User object was null")
                Result.failure(Exception("Could not retrieve user credentials."))
            }
        } catch (e: Exception) {
            Log.e(TAG, "AUTH_OTP_VERIFY_FAILED: ${e.message}")
            Result.failure(e)
        }
    }

    /**
     * Retrieves the Firebase ID Token for sending in Authorization Bearer headers to backend APIs.
     */
    suspend fun getIdToken(forceRefresh: Boolean = false): String? {
        return try {
            auth?.currentUser?.getIdToken(forceRefresh)?.await()?.token
        } catch (e: Exception) {
            Log.e(TAG, "Failed to retrieve Firebase ID Token: ${e.message}")
            null
        }
    }

    /**
     * Signs out the current user session.
     */
    fun signOut() {
        try {
            auth?.signOut()
        } catch (e: Exception) {
            Log.w(TAG, "signOut error: ${e.message}")
        }
    }
}
