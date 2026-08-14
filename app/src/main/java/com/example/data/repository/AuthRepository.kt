package com.example.data.repository

import android.content.Context
import android.util.Log
import com.example.data.supabase.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * AuthRepository manages Supabase Customer Phone Authentication:
 * - Phone number normalization to E.164 (+91XXXXXXXXXX)
 * - Supabase OTP SMS generation via official Twilio provider backend
 * - Supabase OTP verification & session token management
 * - Customer profile & database identity synchronization
 */
class AuthRepository(
    private val context: Context,
    private val supabaseClient: SupabaseClient = SupabaseClient
) {
    companion object {
        private const val TAG = "AuthRepository"

        /**
         * Normalizes any input Indian phone number to standard E.164 format (+91XXXXXXXXXX).
         * e.g. "9182030946", "+91 9182030946", "09182030946" -> "+919182030946"
         */
        fun normalizePhoneNumber(phone: String): String {
            val digits = phone.filter { it.isDigit() }
            return when {
                phone.startsWith("+91") && digits.length >= 12 -> "+${digits.take(12)}"
                digits.length == 10 -> "+91$digits"
                digits.length == 12 && digits.startsWith("91") -> "+$digits"
                digits.length == 11 && digits.startsWith("0") -> "+91${digits.drop(1)}"
                digits.isNotEmpty() -> "+$digits"
                else -> phone.trim()
            }
        }

        /**
         * Validates whether string is a valid E.164 formatted Indian phone number.
         */
        fun isValidE164(phone: String): Boolean {
            val normalized = normalizePhoneNumber(phone)
            val regex = Regex("^\\+91[6-9]\\d{9}$")
            return regex.matches(normalized)
        }
    }

    private val _verificationPhone = MutableStateFlow<String?>(null)
    val verificationPhone: StateFlow<String?> = _verificationPhone.asStateFlow()

    val currentSession: SupabaseSession?
        get() = supabaseClient.currentSession

    val currentUser: SupabaseUser?
        get() = supabaseClient.currentSession?.user

    val isUserLoggedIn: Boolean
        get() = supabaseClient.isUserLoggedIn

    val currentUserId: String?
        get() = supabaseClient.currentUserId

    val currentAccessToken: String?
        get() = supabaseClient.currentAccessToken

    fun normalizePhoneNumber(phone: String): String = Companion.normalizePhoneNumber(phone)

    fun isValidPhoneNumber(phone: String): Boolean = Companion.isValidE164(phone)

    /**
     * Starts phone number verification by calling Supabase Auth OTP API.
     */
    suspend fun sendPhoneOtp(phoneNumber: String): SupabaseAuthResult {
        val normalized = normalizePhoneNumber(phoneNumber)
        if (!isValidPhoneNumber(normalized)) {
            return SupabaseAuthResult.Error("Enter a valid 10-digit mobile number.", "INVALID_PHONE")
        }
        _verificationPhone.value = normalized
        Log.i(TAG, "AUTH_START: Requesting Supabase OTP for $normalized")
        return supabaseClient.sendPhoneOtp(normalized)
    }

    /**
     * Resends SMS OTP via Supabase Auth API.
     */
    suspend fun resendOtp(phoneNumber: String): SupabaseAuthResult {
        val normalized = normalizePhoneNumber(phoneNumber)
        Log.i(TAG, "AUTH_START: Resending Supabase OTP to $normalized")
        return supabaseClient.sendPhoneOtp(normalized)
    }

    /**
     * Verifies 6-digit OTP code against Supabase Auth.
     */
    suspend fun verifyOtp(
        phoneNumber: String,
        otpCode: String
    ): SupabaseVerifyResult {
        val normalized = normalizePhoneNumber(phoneNumber)
        val token = otpCode.trim()
        if (token.length < 6) {
            return SupabaseVerifyResult.Error("Please enter the complete 6-digit OTP.", "INCOMPLETE_OTP")
        }

        Log.i(TAG, "AUTH_VERIFY_START: Verifying OTP with Supabase Auth for $normalized")
        val result = supabaseClient.verifyPhoneOtp(normalized, token)
        if (result is SupabaseVerifyResult.Success) {
            Log.i(TAG, "AUTH_VERIFY_SUCCESS: Supabase session established (User ID: ${result.session.user.id.take(6)}...)")
        } else if (result is SupabaseVerifyResult.Error) {
            Log.w(TAG, "AUTH_VERIFY_FAILED: Supabase OTP verification failed: ${result.message}")
        }
        return result
    }

    /**
     * Clears current verification state and signs out of Supabase.
     */
    suspend fun signOut() {
        _verificationPhone.value = null
        supabaseClient.signOut()
    }
}

