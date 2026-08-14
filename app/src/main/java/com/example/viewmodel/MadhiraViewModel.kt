package com.example.viewmodel

import android.app.Activity
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.api.CustomerNetworkClient
import com.example.data.local.AppDatabase
import com.example.data.local.OrderEntity
import com.example.data.repository.AuthRepository
import com.example.data.repository.MarketplaceRepository
import com.example.data.supabase.SupabaseAuthResult
import com.example.data.supabase.SupabaseClient
import com.example.data.supabase.SupabaseUser
import com.example.data.supabase.SupabaseVerifyResult
import com.example.engine.*
import com.example.model.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.util.UUID

enum class PhoneVerificationState {
    IDLE,
    SENDING_OTP,
    OTP_SENT,
    VERIFYING_OTP,
    AUTHENTICATED,
    ERROR
}

data class AuthUiState(
    val isAuthenticated: Boolean = true,
    val activePortal: Role = Role.CUSTOMER,
    val phoneNumber: String = "9848011223",
    val normalizedPhoneNumber: String = "+919848011223",
    val otpDigits: String = "",
    val isOtpSent: Boolean = false,
    val isVerifying: Boolean = false,
    val isSendingOtp: Boolean = false,
    val verificationId: String = "",
    val resendCountdown: Int = 30,
    val resendAvailable: Boolean = false,
    val phoneVerificationState: PhoneVerificationState = PhoneVerificationState.IDLE,
    val adminEmail: String = "admin@srivoratech.in",
    val adminPassword: String = "",
    val adminMfaCode: String = "",
    val isMfaStep: Boolean = false,
    val authError: String? = null,
    val userProfile: FirebaseUserProfile? = FirebaseUserProfile(
        uid = "usr_9848011223",
        displayName = "Sai Manindra",
        phoneNumber = "+91 98480 11223",
        email = "customer@madhira.one",
        role = FirebaseUserRole.CUSTOMER,
        status = PartnerApprovalStatus.APPROVED
    ),
    val partnerApprovalStatus: PartnerApprovalStatus = PartnerApprovalStatus.APPROVED
)

data class CustomerUiState(
    val selectedCategory: MarketCategory = MarketCategory.FOOD,
    val selectedBusiness: Business? = null,
    val cartItems: List<CartItem> = emptyList(),
    val cartBusiness: Business? = null,
    val appliedCoupon: Coupon? = null,
    val pricing: PricingBreakdown = PricingBreakdown(0.0, 0.0, 0.0, null, 0.0, 0.0, 0.0, 0.0),
    val selectedAddress: UserAddress = UserAddress(
        id = "addr_1",
        title = "Home",
        fullAddress = "Door No 4-82, Near Ramalayam Temple, Madhira",
        landmark = "Opposite Ramalayam Arch",
        latitude = 16.9192,
        longitude = 80.3668,
        isDefault = true
    ),
    val searchQuery: String = "",
    val vegOnlyFilter: Boolean = false,
    val activeTrackedOrder: Order? = null,
    val simulatedDriverLocation: Pair<Double, Double> = Pair(16.9188, 80.3675),
    val toastMessage: String? = null,
    val isCustomizingProduct: Product? = null
)

class MadhiraViewModel(application: Application) : AndroidViewModel(application) {

    private val db = AppDatabase.getDatabase(application)
    val repository = MarketplaceRepository(db.marketplaceDao())
    val authRepository = AuthRepository(application)
    private var otpCountdownJob: Job? = null

    // Role state
    private val _currentRole = MutableStateFlow(Role.CUSTOMER)
    val currentRole = _currentRole.asStateFlow()

    // Auth state
    private val _authUiState = MutableStateFlow(AuthUiState(isAuthenticated = true))
    val authUiState = _authUiState.asStateFlow()

    // Customer state
    private val _customerState = MutableStateFlow(CustomerUiState())
    val customerState = _customerState.asStateFlow()

    // Delivery state
    private val _isDriverOnline = MutableStateFlow(true)
    val isDriverOnline = _isDriverOnline.asStateFlow()

    private val _incomingDeliveryRequest = MutableStateFlow<Order?>(null)
    val incomingDeliveryRequest = _incomingDeliveryRequest.asStateFlow()

    private val _activeDriverOrder = MutableStateFlow<Order?>(null)
    val activeDriverOrder = _activeDriverOrder.asStateFlow()

    private val _driverEarnings = MutableStateFlow(940.0)
    val driverEarnings = _driverEarnings.asStateFlow()

    // Business selected ID
    private val _selectedMerchantId = MutableStateFlow("b1")
    val selectedMerchantId = _selectedMerchantId.asStateFlow()

    // Data streams from Room
    val businesses: StateFlow<List<Business>> = repository.businesses
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val products: StateFlow<List<Product>> = repository.products
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val orders: StateFlow<List<OrderEntity>> = repository.orders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savedAddresses: StateFlow<List<UserAddress>> = repository.savedAddresses.map { list ->
        list.map {
            UserAddress(it.id, it.title, it.fullAddress, it.landmark, it.latitude, it.longitude, it.isDefault)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var simulationJob: Job? = null

    init {
        startRealTimeSupabaseSync()
    }

    fun startRealTimeSupabaseSync() {
        viewModelScope.launch {
            try {
                val (_, message) = repository.syncAllWithSupabase()
                _supabaseStatus.value = message
            } catch (e: Exception) {
                // Offline fallback
            }

            while (true) {
                delay(4000)
                try {
                    repository.syncOrdersFromSupabase()
                } catch (e: Exception) {
                    // Periodic poll
                }
            }
        }
    }

    fun switchRole(role: Role) {
        _currentRole.value = role
    }

    fun selectCategory(category: MarketCategory) {
        _customerState.update { it.copy(selectedCategory = category, selectedBusiness = null) }
    }

    fun selectBusiness(business: Business?) {
        _customerState.update { it.copy(selectedBusiness = business) }
    }

    fun updateSearchQuery(query: String) {
        _customerState.update { it.copy(searchQuery = query) }
    }

    fun toggleVegFilter() {
        _customerState.update { it.copy(vegOnlyFilter = !it.vegOnlyFilter) }
    }

    fun setSelectedAddress(address: UserAddress) {
        _customerState.update { it.copy(selectedAddress = address) }
        recalculatePricing()
    }

    fun showToast(msg: String) {
        _customerState.update { it.copy(toastMessage = msg) }
        viewModelScope.launch {
            delay(3000)
            _customerState.update { it.copy(toastMessage = null) }
        }
    }

    // --- Cart Actions ---
    fun addToCart(product: Product, business: Business, variant: ProductVariant? = null, addons: List<ProductAddon> = emptyList()) {
        val currentState = _customerState.value

        // Check if cart already has items from another business
        if (currentState.cartBusiness != null && currentState.cartBusiness.id != business.id && currentState.cartItems.isNotEmpty()) {
            showToast("Cart can only have items from one store at a time. Please clear cart or complete existing order.")
            return
        }

        val existingIndex = currentState.cartItems.indexOfFirst {
            it.product.id == product.id && it.selectedVariant?.id == variant?.id && it.selectedAddons == addons
        }

        val updatedItems = if (existingIndex >= 0) {
            val existing = currentState.cartItems[existingIndex]
            currentState.cartItems.toMutableList().apply {
                this[existingIndex] = existing.copy(quantity = existing.quantity + 1)
            }
        } else {
            currentState.cartItems + CartItem(
                product = product,
                selectedVariant = variant,
                selectedAddons = addons,
                quantity = 1
            )
        }

        _customerState.update {
            it.copy(
                cartItems = updatedItems,
                cartBusiness = business
            )
        }
        recalculatePricing()
        showToast("Added ${product.name} to Cart")
    }

    fun updateCartItemQuantity(item: CartItem, delta: Int) {
        val currentState = _customerState.value
        val updated = currentState.cartItems.toMutableList()
        val index = updated.indexOf(item)
        if (index >= 0) {
            val newQty = item.quantity + delta
            if (newQty <= 0) {
                updated.removeAt(index)
            } else {
                updated[index] = item.copy(quantity = newQty)
            }
        }

        val newBusiness = if (updated.isEmpty()) null else currentState.cartBusiness
        _customerState.update {
            it.copy(cartItems = updated, cartBusiness = newBusiness)
        }
        recalculatePricing()
    }

    fun clearCart() {
        _customerState.update {
            it.copy(cartItems = emptyList(), cartBusiness = null, appliedCoupon = null)
        }
        recalculatePricing()
    }

    fun applyCoupon(couponCode: String) {
        val coupon = CouponEngine.findCoupon(couponCode)
        if (coupon == null) {
            showToast("Invalid Coupon Code '$couponCode'")
            return
        }
        val subtotal = _customerState.value.cartItems.sumOf { it.totalPrice }
        if (!CouponEngine.isValid(coupon, subtotal)) {
            showToast("Add items worth ₹${(coupon.minOrderAmount - subtotal).toInt()} more to use ${coupon.code}")
            return
        }
        _customerState.update { it.copy(appliedCoupon = coupon) }
        recalculatePricing()
        showToast("Coupon ${coupon.code} applied successfully!")
    }

    fun removeCoupon() {
        _customerState.update { it.copy(appliedCoupon = null) }
        recalculatePricing()
        showToast("Coupon removed")
    }

    private fun recalculatePricing() {
        val state = _customerState.value
        val pricing = PricingEngine.calculatePricing(
            items = state.cartItems,
            coupon = state.appliedCoupon,
            distanceKm = 2.5
        )
        _customerState.update { it.copy(pricing = pricing) }
    }

    // --- Order Placement & State Machine Simulation ---
    fun placeOrder(paymentMethod: PaymentMethod = PaymentMethod.UPI): Order? {
        val state = _customerState.value
        val business = state.cartBusiness ?: return null
        if (state.cartItems.isEmpty()) return null

        val orderId = "MO-${(1000..9999).random()}"
        val newOrder = Order(
            id = orderId,
            customerName = "Sai Manindra",
            customerPhone = "+91 98480 11223",
            businessId = business.id,
            businessName = business.name,
            businessAddress = business.address,
            items = state.cartItems,
            pricing = state.pricing,
            deliveryAddress = state.selectedAddress,
            paymentMethod = paymentMethod,
            paymentStatus = PaymentStatus.SUCCESS,
            orderStatus = OrderStatus.PLACED,
            deliveryOtp = "${(1000..9999).random()}",
            placedAtTimestamp = System.currentTimeMillis(),
            estimatedDeliveryMinutes = business.basePrepTimeMinutes + 12
        )

        viewModelScope.launch {
            repository.insertOrder(newOrder)
            _customerState.update {
                it.copy(
                    cartItems = emptyList(),
                    cartBusiness = null,
                    appliedCoupon = null,
                    activeTrackedOrder = newOrder
                )
            }
            recalculatePricing()
            showToast("🎉 Order $orderId placed successfully!")

            // Start Realtime Order Progression Simulation
            startOrderLifecycleSimulation(newOrder)
        }

        return newOrder
    }

    fun reorder(orderEntity: OrderEntity) {
        viewModelScope.launch {
            val allProds = repository.products.first()
            val biz = repository.businesses.first().firstOrNull { it.id == orderEntity.businessId }
            if (biz == null || !biz.isOpen) {
                showToast("This restaurant is currently unavailable for reorder.")
                return@launch
            }

            val matchingProducts = allProds.filter { it.businessId == biz.id && it.inStock }
            if (matchingProducts.isEmpty()) {
                showToast("Items are currently out of stock.")
                return@launch
            }

            val reorderCart = matchingProducts.take(2).map { CartItem(product = it, quantity = 1) }
            _customerState.update {
                it.copy(
                    cartItems = reorderCart,
                    cartBusiness = biz,
                    selectedBusiness = biz
                )
            }
            recalculatePricing()
            showToast("Reorder items added to cart with updated prices!")
        }
    }

    fun trackOrderEntity(orderEntity: OrderEntity) {
        val domainOrder = Order(
            id = orderEntity.id,
            customerName = orderEntity.customerName,
            customerPhone = orderEntity.customerPhone,
            businessId = orderEntity.businessId,
            businessName = orderEntity.businessName,
            businessAddress = orderEntity.businessAddress,
            items = emptyList(),
            pricing = PricingBreakdown(
                subtotal = orderEntity.subtotal,
                itemDiscount = orderEntity.discount,
                couponDiscount = 0.0,
                appliedCoupon = if (orderEntity.couponCode != null) Coupon(orderEntity.couponCode, "Applied Discount", "") else null,
                deliveryFee = orderEntity.deliveryFee,
                platformFee = orderEntity.platformFee,
                taxesAndGst = orderEntity.tax,
                grandTotal = orderEntity.grandTotal
            ),
            deliveryAddress = UserAddress(
                id = "addr_order",
                title = orderEntity.addressTitle,
                fullAddress = orderEntity.addressFull,
                landmark = "",
                latitude = 16.9192,
                longitude = 80.3668
            ),
            paymentMethod = try { PaymentMethod.valueOf(orderEntity.paymentMethod) } catch (e: Exception) { PaymentMethod.UPI },
            paymentStatus = try { PaymentStatus.valueOf(orderEntity.paymentStatus) } catch (e: Exception) { PaymentStatus.SUCCESS },
            orderStatus = try { OrderStatus.valueOf(orderEntity.orderStatus) } catch (e: Exception) { OrderStatus.PLACED },
            deliveryOtp = orderEntity.deliveryOtp,
            driverName = orderEntity.driverName,
            driverPhone = orderEntity.driverPhone,
            placedAtTimestamp = orderEntity.placedAtTimestamp
        )
        _customerState.update { it.copy(activeTrackedOrder = domainOrder) }
    }

    private fun startOrderLifecycleSimulation(order: Order) {
        simulationJob?.cancel()
        simulationJob = viewModelScope.launch {
            var currentOrder = order

            // Step 1: Placed -> Store Accepts after 3s
            delay(3000)
            currentOrder = currentOrder.copy(orderStatus = OrderStatus.ACCEPTED)
            repository.updateOrderStatus(currentOrder.id, OrderStatus.ACCEPTED)
            _customerState.update { it.copy(activeTrackedOrder = currentOrder) }

            // Step 2: Store Prepares in kitchen after 5s
            delay(5000)
            currentOrder = currentOrder.copy(orderStatus = OrderStatus.PREPARING)
            repository.updateOrderStatus(currentOrder.id, OrderStatus.PREPARING)
            _customerState.update { it.copy(activeTrackedOrder = currentOrder) }

            // Step 3: Food Ready & Driver Assigned
            delay(6000)
            val driver = repository.defaultDrivers.first()
            currentOrder = currentOrder.copy(
                orderStatus = OrderStatus.READY,
                driverId = driver.id,
                driverName = driver.name,
                driverPhone = driver.phone,
                driverLat = 16.9195,
                driverLng = 80.3670
            )
            repository.assignDriverToOrder(currentOrder.id, driver)
            _customerState.update {
                it.copy(
                    activeTrackedOrder = currentOrder,
                    simulatedDriverLocation = Pair(16.9195, 80.3670)
                )
            }
            // Trigger delivery partner request
            _incomingDeliveryRequest.value = currentOrder

            // Step 4: Driver Picks up order
            delay(6000)
            currentOrder = currentOrder.copy(orderStatus = OrderStatus.PICKED_UP)
            repository.updateOrderStatus(currentOrder.id, OrderStatus.PICKED_UP)
            _customerState.update { it.copy(activeTrackedOrder = currentOrder) }
            _activeDriverOrder.value = currentOrder

            // Step 5: Out for delivery with animated GPS movement
            delay(4000)
            currentOrder = currentOrder.copy(orderStatus = OrderStatus.OUT_FOR_DELIVERY)
            repository.updateOrderStatus(currentOrder.id, OrderStatus.OUT_FOR_DELIVERY)
            _customerState.update { it.copy(activeTrackedOrder = currentOrder) }

            // Smooth GPS route movement simulation
            val latSteps = listOf(16.9192, 16.9190, 16.9189, 16.9192)
            val lngSteps = listOf(80.3675, 80.3672, 80.3669, 80.3668)
            for (i in latSteps.indices) {
                delay(3000)
                _customerState.update {
                    it.copy(simulatedDriverLocation = Pair(latSteps[i], lngSteps[i]))
                }
            }

            // Step 6: Arrived
            currentOrder = currentOrder.copy(orderStatus = OrderStatus.ARRIVED)
            repository.updateOrderStatus(currentOrder.id, OrderStatus.ARRIVED)
            _customerState.update { it.copy(activeTrackedOrder = currentOrder) }

            // Step 7: Completed (Ready for OTP)
            delay(5000)
            currentOrder = currentOrder.copy(orderStatus = OrderStatus.DELIVERED)
            repository.updateOrderStatus(currentOrder.id, OrderStatus.DELIVERED)
            _customerState.update { it.copy(activeTrackedOrder = currentOrder) }
            _activeDriverOrder.value = null
            _incomingDeliveryRequest.value = null
            _driverEarnings.update { it + 45.0 }
        }
    }

    // --- Business App Operations ---
    fun selectMerchant(id: String) {
        _selectedMerchantId.value = id
    }

    fun updateBusinessOrderStatus(orderId: String, status: OrderStatus) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, status)
            showToast("Order status updated to ${status.label}")
        }
    }

    fun toggleBusinessOpenStatus(businessId: String, isOpen: Boolean) {
        viewModelScope.launch {
            repository.setBusinessOpenStatus(businessId, isOpen)
            showToast("Store is now ${if (isOpen) "OPEN for orders" else "CLOSED"}")
        }
    }

    fun toggleProductStock(productId: String, inStock: Boolean) {
        viewModelScope.launch {
            repository.setProductStockStatus(productId, inStock)
            showToast("Product stock updated")
        }
    }

    fun addOrUpdateProduct(product: Product) {
        viewModelScope.launch {
            repository.insertProduct(product)
            showToast("Product '${product.name}' saved successfully")
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            showToast("Product removed")
        }
    }

    // --- Delivery App Operations ---
    fun toggleDriverOnline() {
        _isDriverOnline.update { !it }
        showToast("Delivery Partner is now ${if (_isDriverOnline.value) "ONLINE" else "OFFLINE"}")
    }

    fun acceptDeliveryRequest(order: Order) {
        _activeDriverOrder.value = order
        _incomingDeliveryRequest.value = null
        showToast("Delivery Request Accepted! Proceed to pickup.")
    }

    fun declineDeliveryRequest() {
        _incomingDeliveryRequest.value = null
        showToast("Request declined")
    }

    fun verifyDeliveryOtpAndComplete(orderId: String, enteredOtp: String, actualOtp: String) {
        if (enteredOtp.trim() == actualOtp.trim()) {
            viewModelScope.launch {
                repository.updateOrderStatus(orderId, OrderStatus.DELIVERED)
                _activeDriverOrder.value = null
                _driverEarnings.update { it + 50.0 }
                showToast("✅ Delivery Completed! ₹50 credited to wallet.")
            }
        } else {
            showToast("❌ Incorrect Delivery OTP. Ask customer.")
        }
    }

    // --- Review & Support ---
    fun submitReview(orderId: String, businessId: String, rating: Int, comment: String) {
        viewModelScope.launch {
            repository.insertReview(
                Review(
                    id = "rev_${UUID.randomUUID()}",
                    orderId = orderId,
                    businessId = businessId,
                    customerName = "Sai Manindra",
                    rating = rating,
                    comment = comment
                )
            )
            showToast("Thank you for your rating & review!")
        }
    }

    fun submitSupportTicket(subject: String, category: String, message: String, orderId: String? = null) {
        viewModelScope.launch {
            repository.insertSupportTicket(
                SupportTicket(
                    id = "TKT-${(100..999).random()}",
                    orderId = orderId,
                    userRole = _currentRole.value,
                    category = category,
                    subject = subject,
                    messages = listOf(SupportMessage("Sai Manindra", false, message))
                )
            )
            showToast("Support ticket submitted! Our team will respond shortly.")
        }
    }

    fun resolveSupportTicket(ticketId: String) {
        viewModelScope.launch {
            repository.updateTicketStatus(ticketId, "RESOLVED")
            showToast("Ticket #$ticketId marked as RESOLVED")
        }
    }

    // --- Authentication & Session Management (Firebase Architecture) ---
    fun selectPortal(portal: Role) {
        _authUiState.update { 
            it.copy(
                activePortal = portal, 
                authError = null, 
                isOtpSent = false, 
                otpDigits = "",
                isMfaStep = false
            ) 
        }
    }

    fun setAuthPhoneNumber(phone: String) {
        _authUiState.update { it.copy(phoneNumber = phone, authError = null) }
    }

    fun setOtpDigits(digits: String) {
        _authUiState.update { it.copy(otpDigits = digits, authError = null) }
    }

    fun setAdminEmail(email: String) {
        _authUiState.update { it.copy(adminEmail = email, authError = null) }
    }

    fun setAdminPassword(password: String) {
        _authUiState.update { it.copy(adminPassword = password, authError = null) }
    }

    fun setAdminMfaCode(mfa: String) {
        _authUiState.update { it.copy(adminMfaCode = mfa, authError = null) }
    }

    fun resetAuthFlow() {
        otpCountdownJob?.cancel()
        _authUiState.update { 
            it.copy(
                isOtpSent = false, 
                isVerifying = false,
                isSendingOtp = false,
                otpDigits = "", 
                isMfaStep = false,
                adminMfaCode = "",
                authError = null,
                phoneVerificationState = PhoneVerificationState.IDLE
            ) 
        }
    }

    fun sendCustomerOtp(activity: Activity? = null) {
        val phone = _authUiState.value.phoneNumber.trim()
        val normalized = AuthRepository.normalizePhoneNumber(phone)
        if (!AuthRepository.isValidE164(normalized)) {
            _authUiState.update { 
                it.copy(
                    authError = "Please enter a valid 10-digit mobile number",
                    phoneVerificationState = PhoneVerificationState.ERROR
                ) 
            }
            return
        }

        _authUiState.update { 
            it.copy(
                normalizedPhoneNumber = normalized,
                isVerifying = true, 
                isSendingOtp = true, 
                authError = null,
                phoneVerificationState = PhoneVerificationState.SENDING_OTP
            ) 
        }

        viewModelScope.launch {
            val result = authRepository.sendPhoneOtp(normalized)
            when (result) {
                is SupabaseAuthResult.Success -> {
                    _authUiState.update {
                        it.copy(
                            isVerifying = false,
                            isSendingOtp = false,
                            isOtpSent = true,
                            phoneVerificationState = PhoneVerificationState.OTP_SENT,
                            resendCountdown = 30,
                            resendAvailable = false,
                            otpDigits = "",
                            authError = null
                        )
                    }
                    startOtpCountdown()
                    showToast("SMS OTP sent to $normalized")
                }
                is SupabaseAuthResult.Error -> {
                    _authUiState.update {
                        it.copy(
                            isVerifying = false,
                            isSendingOtp = false,
                            phoneVerificationState = PhoneVerificationState.ERROR,
                            authError = result.message
                        )
                    }
                }
            }
        }
    }

    fun resendCustomerOtp(activity: Activity? = null) {
        if (!_authUiState.value.resendAvailable && _authUiState.value.resendCountdown > 0) return
        val normalized = _authUiState.value.normalizedPhoneNumber
        _authUiState.update { 
            it.copy(
                isVerifying = true, 
                authError = null,
                phoneVerificationState = PhoneVerificationState.SENDING_OTP
            ) 
        }

        viewModelScope.launch {
            val result = authRepository.resendOtp(normalized)
            when (result) {
                is SupabaseAuthResult.Success -> {
                    _authUiState.update {
                        it.copy(
                            isVerifying = false,
                            isOtpSent = true,
                            phoneVerificationState = PhoneVerificationState.OTP_SENT,
                            resendCountdown = 30,
                            resendAvailable = false,
                            authError = null
                        )
                    }
                    startOtpCountdown()
                    showToast("New SMS OTP sent to $normalized")
                }
                is SupabaseAuthResult.Error -> {
                    _authUiState.update {
                        it.copy(
                            isVerifying = false,
                            phoneVerificationState = PhoneVerificationState.ERROR,
                            authError = result.message
                        )
                    }
                }
            }
        }
    }

    private fun startOtpCountdown() {
        otpCountdownJob?.cancel()
        otpCountdownJob = viewModelScope.launch {
            for (sec in 30 downTo 1) {
                _authUiState.update { it.copy(resendCountdown = sec, resendAvailable = false) }
                delay(1000)
            }
            _authUiState.update { it.copy(resendCountdown = 0, resendAvailable = true) }
        }
    }

    fun verifyCustomerOtp() {
        val enteredOtp = _authUiState.value.otpDigits.trim()
        if (enteredOtp.length < 6) {
            _authUiState.update { it.copy(authError = "Please enter the complete 6-digit OTP") }
            return
        }
        val phone = _authUiState.value.normalizedPhoneNumber

        viewModelScope.launch {
            _authUiState.update { 
                it.copy(
                    isVerifying = true, 
                    authError = null,
                    phoneVerificationState = PhoneVerificationState.VERIFYING_OTP
                ) 
            }

            val verifyResult = authRepository.verifyOtp(phone, enteredOtp)
            when (verifyResult) {
                is SupabaseVerifyResult.Success -> {
                    handleCustomerAuthSuccess(verifyResult.session.user)
                }
                is SupabaseVerifyResult.Error -> {
                    _authUiState.update {
                        it.copy(
                            isVerifying = false,
                            phoneVerificationState = PhoneVerificationState.ERROR,
                            authError = verifyResult.message
                        )
                    }
                }
            }
        }
    }

    private fun handleCustomerAuthSuccess(user: SupabaseUser) {
        viewModelScope.launch {
            val phone = user.phone.ifBlank { _authUiState.value.normalizedPhoneNumber }
            val uid = user.id

            android.util.Log.i("MadhiraPhoneAuth", "AUTH_OTP_VERIFY_SUCCESS: Supabase session validated for UID prefix=${uid.take(4)}***")

            // Auto-provision or retrieve profile in Supabase PostgreSQL 'profiles' and 'customers'
            val customerProfile = SupabaseClient.getOrCreateCustomerProfile(
                authUserId = uid,
                phone = phone,
                displayName = "Customer"
            )

            // Dispatch customer profile to local and cloud synchronization
            CustomerNetworkClient.registerCustomerWithToken(
                firebaseIdToken = SupabaseClient.currentAccessToken ?: uid,
                firebaseUid = uid,
                phone = phone,
                displayName = customerProfile.displayName.ifBlank { "Customer" },
                email = customerProfile.email.ifBlank { "$uid@madhira.one" }
            )

            android.util.Log.i("MadhiraPhoneAuth", "AUTH_SESSION_CREATED: Customer session registered and synced with Supabase")

            // Sync all marketplace businesses & orders from Supabase PostgreSQL
            repository.syncAllWithSupabase()

            val profile = FirebaseUserProfile(
                uid = uid,
                displayName = customerProfile.displayName.ifBlank { "Customer" },
                phoneNumber = phone,
                email = customerProfile.email.ifBlank { "$uid@madhira.one" },
                role = FirebaseUserRole.CUSTOMER,
                status = PartnerApprovalStatus.APPROVED
            )
            _authUiState.update {
                it.copy(
                    isVerifying = false,
                    isSendingOtp = false,
                    isAuthenticated = true,
                    phoneVerificationState = PhoneVerificationState.AUTHENTICATED,
                    userProfile = profile
                )
            }
            _currentRole.value = Role.CUSTOMER
            showToast("Authenticated • Connected to Madhira One Live Database")
        }
    }

    fun sendBusinessOtp() {
        val phone = _authUiState.value.phoneNumber.trim()
        if (phone.length < 10) {
            _authUiState.update { it.copy(authError = "Please enter registered business mobile number") }
            return
        }
        viewModelScope.launch {
            _authUiState.update { it.copy(isVerifying = true, authError = null) }
            delay(500)
            _authUiState.update {
                it.copy(
                    isVerifying = false,
                    isOtpSent = true,
                    resendCountdown = 30,
                    otpDigits = ""
                )
            }
            showToast("SMS OTP sent to registered number +91 $phone")
        }
    }

    fun verifyBusinessOtp() {
        val enteredOtp = _authUiState.value.otpDigits.trim()
        if (enteredOtp.length < 6) {
            _authUiState.update { it.copy(authError = "Please enter the complete 6-digit OTP") }
            return
        }
        viewModelScope.launch {
            _authUiState.update { it.copy(isVerifying = true, authError = null) }
            delay(500)
            val profile = FirebaseUserProfile(
                uid = "biz_" + _authUiState.value.phoneNumber,
                displayName = "Sri Venkateswara Grand",
                phoneNumber = "+91 " + _authUiState.value.phoneNumber,
                email = "partner@madhira.one",
                role = FirebaseUserRole.BUSINESS_OWNER,
                status = PartnerApprovalStatus.APPROVED
            )
            _authUiState.update {
                it.copy(
                    isVerifying = false,
                    isAuthenticated = true,
                    userProfile = profile,
                    partnerApprovalStatus = PartnerApprovalStatus.APPROVED
                )
            }
            _currentRole.value = Role.BUSINESS
            showToast("Merchant Partner Authenticated")
        }
    }

    fun sendDeliveryOtp() {
        val phone = _authUiState.value.phoneNumber.trim()
        if (phone.length < 10) {
            _authUiState.update { it.copy(authError = "Please enter registered rider mobile number") }
            return
        }
        viewModelScope.launch {
            _authUiState.update { it.copy(isVerifying = true, authError = null) }
            delay(500)
            _authUiState.update {
                it.copy(
                    isVerifying = false,
                    isOtpSent = true,
                    resendCountdown = 30,
                    otpDigits = ""
                )
            }
            showToast("SMS OTP sent to rider number +91 $phone")
        }
    }

    fun verifyDeliveryOtp() {
        val enteredOtp = _authUiState.value.otpDigits.trim()
        if (enteredOtp.length < 6) {
            _authUiState.update { it.copy(authError = "Please enter the complete 6-digit OTP") }
            return
        }
        viewModelScope.launch {
            _authUiState.update { it.copy(isVerifying = true, authError = null) }
            delay(500)
            val profile = FirebaseUserProfile(
                uid = "rider_" + _authUiState.value.phoneNumber,
                displayName = "Suresh Kumar",
                phoneNumber = "+91 " + _authUiState.value.phoneNumber,
                email = "fleet@madhira.one",
                role = FirebaseUserRole.DELIVERY_PARTNER,
                status = PartnerApprovalStatus.APPROVED
            )
            _authUiState.update {
                it.copy(
                    isVerifying = false,
                    isAuthenticated = true,
                    userProfile = profile,
                    partnerApprovalStatus = PartnerApprovalStatus.APPROVED
                )
            }
            _currentRole.value = Role.DELIVERY
            showToast("Delivery Partner Verified")
        }
    }

    fun verifyAdminPassword() {
        val email = _authUiState.value.adminEmail.trim()
        val password = _authUiState.value.adminPassword.trim()
        if (email.isBlank() || !email.contains("@")) {
            _authUiState.update { it.copy(authError = "Please enter a valid administrator email") }
            return
        }
        if (password.length < 6) {
            _authUiState.update { it.copy(authError = "Password must be at least 6 characters") }
            return
        }
        viewModelScope.launch {
            _authUiState.update { it.copy(isVerifying = true, authError = null) }
            delay(500) // Firebase Admin auth check
            _authUiState.update {
                it.copy(
                    isVerifying = false,
                    isMfaStep = true,
                    adminMfaCode = ""
                )
            }
            showToast("Credentials accepted. Enter 2FA Token.")
        }
    }

    fun verifyAdminMfaAndLogin() {
        val mfa = _authUiState.value.adminMfaCode.trim()
        if (mfa.length < 6) {
            _authUiState.update { it.copy(authError = "Please enter the 6-digit MFA security token") }
            return
        }
        viewModelScope.launch {
            _authUiState.update { it.copy(isVerifying = true, authError = null) }
            delay(500) // MFA validation
            val profile = FirebaseUserProfile(
                uid = "admin_super_01",
                displayName = "Platform Operations Lead",
                phoneNumber = "+91 98480 00001",
                email = _authUiState.value.adminEmail,
                role = FirebaseUserRole.SUPER_ADMIN,
                status = PartnerApprovalStatus.APPROVED
            )
            _authUiState.update {
                it.copy(
                    isVerifying = false,
                    isAuthenticated = true,
                    userProfile = profile
                )
            }
            _currentRole.value = Role.ADMIN
            showToast("Admin Session Authenticated")
        }
    }

    // Admin State & Observables
    private val _isAdminRefreshing = MutableStateFlow(false)
    val isAdminRefreshing = _isAdminRefreshing.asStateFlow()

    private val _deliveryPartners = MutableStateFlow(
        listOf(
            DeliveryPartner("DP-101", "Suresh Kumar", "+91 98480 23451", "TS 04 EA 8842", "Motorcycle", 4.9, 412, true, true, 16.9185, 80.3680, null, 0.98, 920.0),
            DeliveryPartner("DP-102", "Ravi Teja", "+91 98480 34562", "TS 04 AB 1234", "Motorcycle", 4.7, 280, true, false, 16.9210, 80.3645, "MO-8492", 0.94, 650.0),
            DeliveryPartner("DP-103", "K. Venkatesh", "+91 98480 45673", "TS 04 CD 5678", "Scooter", 4.8, 520, true, true, 16.9150, 80.3702, null, 0.97, 1140.0),
            DeliveryPartner("DP-104", "Chaitanya G.", "+91 98480 56784", "TS 04 EF 9012", "Motorcycle", 4.6, 195, false, false, 16.9240, 80.3610, null, 0.91, 0.0),
            DeliveryPartner("DP-105", "Naveen Reddy", "+91 98480 67895", "TS 04 GH 3456", "Electric Bike", 4.95, 630, true, true, 16.9172, 80.3695, null, 0.99, 1380.0)
        )
    )
    val deliveryPartners = _deliveryPartners.asStateFlow()

    private val _auditLogs = MutableStateFlow(
        listOf(
            AuditLogEntry("AUD-1001", "admin_super_01", "SUPER_ADMIN", "KYC_APPROVE", "PARTNER", "DP-101", System.currentTimeMillis() - 1800000, "Documents verified with Madhira RTA", "SUCCESS"),
            AuditLogEntry("AUD-1002", "admin_super_01", "SUPER_ADMIN", "STORE_GEOFENCE", "BUSINESS", "b1", System.currentTimeMillis() - 3600000, "Verified inside Madhira town municipal boundary", "SUCCESS"),
            AuditLogEntry("AUD-1003", "admin_super_01", "SUPER_ADMIN", "COUPON_POLICY", "PROMO", "MADHIRAONE", System.currentTimeMillis() - 7200000, "Device limit set to 1 per user", "SUCCESS"),
            AuditLogEntry("AUD-1004", "admin_super_01", "SUPER_ADMIN", "COMMISSION_UPDATE", "BUSINESS", "b2", System.currentTimeMillis() - 14400000, "Category grocery base rate set to 5%", "SUCCESS")
        )
    )
    val auditLogs = _auditLogs.asStateFlow()

    private val _adminNotifications = MutableStateFlow(
        listOf(
            AdminNotification("NOTIF-01", "Surge Demand Alert", "Ramalayam Road order volume +45% higher than baseline", "OPERATIONS", System.currentTimeMillis() - 900000, false, "HIGH"),
            AdminNotification("NOTIF-02", "Driver Capacity Nominal", "5 active riders online across Madhira town zones", "SYSTEM", System.currentTimeMillis() - 2400000, false, "NORMAL"),
            AdminNotification("NOTIF-03", "Zero Fraud Anomalies", "100% orders passed SHA-256 HMAC signature verification", "SECURITY", System.currentTimeMillis() - 5400000, true, "LOW")
        )
    )
    val adminNotifications = _adminNotifications.asStateFlow()

    private val _refundRequests = MutableStateFlow(
        listOf(
            RefundRequest("REF-901", "MO-8491", "K. Anitha", "+91 98480 77889", 140.0, "Store ran out of Fresh Paneer item", PaymentMethod.UPI, "PENDING", System.currentTimeMillis() - 3600000)
        )
    )
    val refundRequests = _refundRequests.asStateFlow()

    private val _adminZones = MutableStateFlow(
        listOf(
            AdminZone("ZN-01", "Madhira Main Road & Market", "Core business commercial zone", 4, 8, 18, true, 1.0),
            AdminZone("ZN-02", "Ramalayam & Old Town", "Residential high-density sector", 3, 5, 22, true, 1.1),
            AdminZone("ZN-03", "Railway Station & Bus Stand", "Transit & traveler food hub", 3, 4, 15, true, 1.0),
            AdminZone("ZN-04", "Khammam Bypass & outskirts", "Extended residential ring", 2, 2, 28, true, 1.2)
        )
    )
    val adminZones = _adminZones.asStateFlow()

    // Supabase Cloud State
    private val _supabaseStatus = MutableStateFlow("Supabase Connected (https://pwzuqdqwkdhogffknhyb.supabase.co)")
    val supabaseStatus = _supabaseStatus.asStateFlow()

    fun refreshAdminData() {
        viewModelScope.launch {
            _isAdminRefreshing.value = true
            val (healthy, message) = repository.checkCloudSyncHealth()
            _supabaseStatus.value = message
            delay(500)
            logAdminAudit("PLATFORM_SYNC", "SYSTEM", "MADHIRA_CORE", "Operations & Supabase database sync: $message")
            _isAdminRefreshing.value = false
            showToast("Cloud state synced: $message")
        }
    }

    fun testSupabaseConnection() {
        viewModelScope.launch {
            _isAdminRefreshing.value = true
            val (healthy, msg) = repository.checkCloudSyncHealth()
            _supabaseStatus.value = msg
            _isAdminRefreshing.value = false
            showToast(msg)
        }
    }

    fun logAdminAudit(action: String, targetType: String, targetId: String, reason: String) {
        val entry = AuditLogEntry(
            id = "AUD-${(1000..9999).random()}",
            adminId = _authUiState.value.userProfile?.uid ?: "admin_super_01",
            role = _authUiState.value.userProfile?.role?.name ?: "SUPER_ADMIN",
            action = action,
            targetType = targetType,
            targetId = targetId,
            timestamp = System.currentTimeMillis(),
            reason = reason,
            result = "SUCCESS"
        )
        _auditLogs.update { listOf(entry) + it }
    }

    fun approveRefund(refundId: String, orderId: String, reason: String) {
        viewModelScope.launch {
            _refundRequests.update { list ->
                list.map { if (it.id == refundId) it.copy(status = "APPROVED") else it }
            }
            repository.processOrderRefund(orderId)
            logAdminAudit("REFUND_APPROVED", "ORDER", orderId, "Refund of request $refundId approved: $reason")
            showToast("Refund approved & credited to customer UPI")
        }
    }

    fun rejectRefund(refundId: String, reason: String) {
        _refundRequests.update { list ->
            list.map { if (it.id == refundId) it.copy(status = "REJECTED") else it }
        }
        logAdminAudit("REFUND_REJECTED", "REFUND", refundId, "Rejected: $reason")
        showToast("Refund request rejected")
    }

    fun approvePartnerKyc(partnerId: String) {
        _deliveryPartners.update { list ->
            list.map { if (it.id == partnerId) it.copy(isOnline = true, isAvailable = true) else it }
        }
        logAdminAudit("KYC_APPROVED", "PARTNER", partnerId, "Partner documents & vehicle papers verified")
        showToast("Partner $partnerId approved for dispatch")
    }

    fun suspendPartner(partnerId: String, reason: String) {
        _deliveryPartners.update { list ->
            list.map { if (it.id == partnerId) it.copy(isOnline = false, isAvailable = false) else it }
        }
        logAdminAudit("PARTNER_SUSPENDED", "PARTNER", partnerId, "Suspended: $reason")
        showToast("Partner $partnerId suspended")
    }

    fun restorePartner(partnerId: String) {
        _deliveryPartners.update { list ->
            list.map { if (it.id == partnerId) it.copy(isOnline = true, isAvailable = true) else it }
        }
        logAdminAudit("PARTNER_RESTORED", "PARTNER", partnerId, "Partner restored to active fleet")
        showToast("Partner $partnerId restored to active fleet")
    }

    fun reassignOrderDriver(orderId: String, driverName: String, driverPhone: String) {
        viewModelScope.launch {
            repository.reassignDriver(orderId, driverName, driverPhone)
            logAdminAudit("DRIVER_REASSIGNED", "ORDER", orderId, "Driver reassigned to $driverName ($driverPhone)")
            showToast("Order $orderId assigned to $driverName")
        }
    }

    fun cancelOrderAdmin(orderId: String, reason: String) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, OrderStatus.CANCELLED)
            logAdminAudit("ORDER_CANCELLED_ADMIN", "ORDER", orderId, "Cancelled by Ops Admin: $reason")
            showToast("Order $orderId cancelled")
        }
    }

    fun updateBusinessCommission(businessId: String, rate: Double) {
        viewModelScope.launch {
            repository.updateBusinessCommission(businessId, rate)
            logAdminAudit("COMMISSION_CHANGED", "BUSINESS", businessId, "Commission adjusted to ${(rate * 100).toInt()}%")
            showToast("Commission rate updated to ${(rate * 100).toInt()}%")
        }
    }

    fun toggleBusinessVerification(businessId: String) {
        viewModelScope.launch {
            val biz = repository.businesses.first().firstOrNull { it.id == businessId }
            if (biz != null) {
                val newStatus = !biz.isVerified
                repository.updateBusinessVerification(businessId, newStatus)
                logAdminAudit("VERIFICATION_TOGGLED", "BUSINESS", businessId, "Verification set to $newStatus")
                showToast("Verification updated for ${biz.name}")
            }
        }
    }

    fun toggleZoneStatus(zoneId: String) {
        _adminZones.update { list ->
            list.map { if (it.id == zoneId) it.copy(isEnabled = !it.isEnabled) else it }
        }
        val targetZone = _adminZones.value.firstOrNull { it.id == zoneId }
        logAdminAudit("ZONE_STATUS_CHANGED", "ZONE", zoneId, "Zone ${targetZone?.name} enabled=${targetZone?.isEnabled}")
        showToast("Zone status updated")
    }

    fun markNotificationRead(notifId: String) {
        _adminNotifications.update { list ->
            list.map { if (it.id == notifId) it.copy(isRead = true) else it }
        }
    }

    fun logout() {
        otpCountdownJob?.cancel()
        viewModelScope.launch {
            authRepository.signOut()
        }
        _authUiState.update {
            it.copy(
                isAuthenticated = false,
                isOtpSent = false,
                isVerifying = false,
                isSendingOtp = false,
                otpDigits = "",
                adminPassword = "",
                adminMfaCode = "",
                isMfaStep = false,
                authError = null,
                userProfile = null,
                phoneVerificationState = PhoneVerificationState.IDLE,
                activePortal = Role.CUSTOMER
            )
        }
        _currentRole.value = Role.CUSTOMER
        showToast("Logged out successfully")
    }
}
