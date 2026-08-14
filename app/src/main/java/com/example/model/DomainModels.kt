package com.example.model

enum class Role {
    CUSTOMER,
    BUSINESS,
    DELIVERY,
    ADMIN
}

enum class FirebaseUserRole {
    CUSTOMER,
    BUSINESS_OWNER,
    BUSINESS_STAFF,
    DELIVERY_PARTNER,
    ADMIN,
    OPERATIONS_ADMIN,
    FINANCE_ADMIN,
    SUPPORT_ADMIN,
    CATALOG_ADMIN,
    SUPER_ADMIN
}

enum class PartnerApprovalStatus {
    PENDING,
    VERIFICATION_REQUIRED,
    APPROVED,
    REJECTED,
    SUSPENDED
}

data class FirebaseUserProfile(
    val uid: String,
    val displayName: String,
    val phoneNumber: String,
    val email: String,
    val role: FirebaseUserRole,
    val status: PartnerApprovalStatus = PartnerApprovalStatus.APPROVED,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

enum class MarketCategory(val displayName: String, val iconName: String) {
    FOOD("Food & Dining", "restaurant"),
    GROCERY("Quick Grocery", "shopping_cart"),
    MEDICAL("Pharmacy & Health", "local_pharmacy"),
    SHOPPING("Local Shopping", "storefront"),
    DELIVERY("Send Packages", "local_shipping"),
    SERVICES("Home Services", "build"),
    WORKERS("Skilled Workers", "engineering"),
    MACHINERY("Agri & Machinery", "agriculture")
}

enum class OrderStatus(val label: String, val stepIndex: Int) {
    PLACED("Order Placed", 0),
    ACCEPTED("Store Accepted", 1),
    PREPARING("Preparing in Kitchen", 2),
    READY("Ready for Pickup", 3),
    DRIVER_ASSIGNED("Driver Assigned", 4),
    PICKED_UP("Order Picked Up", 5),
    OUT_FOR_DELIVERY("Out for Delivery", 6),
    ARRIVED("Driver Arrived at Doorstep", 7),
    DELIVERED("Delivered Successfully", 8),
    CANCELLED("Order Cancelled", -1),
    REFUNDED("Refund Processed", -2)
}

enum class PaymentMethod(val title: String) {
    UPI("UPI / PhonePe / GPay"),
    CARD("Credit / Debit Card"),
    COD("Cash on Delivery")
}

enum class PaymentStatus {
    PENDING,
    SUCCESS,
    FAILED,
    REFUNDED
}

data class UserAddress(
    val id: String,
    val title: String, // "Home", "Work", "Shop"
    val fullAddress: String,
    val landmark: String,
    val latitude: Double,
    val longitude: Double,
    val isDefault: Boolean = false
)

data class ProductVariant(
    val id: String,
    val name: String, // "Regular", "Large", "1 Kg", "500g"
    val price: Double
)

data class ProductAddon(
    val id: String,
    val name: String, // "Extra Raita", "Double Egg", "Extra Cheese"
    val price: Double
)

data class Product(
    val id: String,
    val businessId: String,
    val name: String,
    val description: String,
    val category: String, // "Biryani", "Starters", "Beverages", "Essentials"
    val price: Double,
    val discountPrice: Double? = null,
    val isVeg: Boolean = true,
    val inStock: Boolean = true,
    val stockCount: Int = 50,
    val prepTimeMinutes: Int = 15,
    val imageUrl: String = "",
    val variants: List<ProductVariant> = emptyList(),
    val addons: List<ProductAddon> = emptyList(),
    val sku: String = ""
)

data class Business(
    val id: String,
    val name: String,
    val tagline: String,
    val category: MarketCategory,
    val cuisine: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val rating: Double,
    val reviewCount: Int,
    val basePrepTimeMinutes: Int,
    val deliveryRadiusKm: Double,
    val minOrderAmount: Double,
    val isVegOnly: Boolean = false,
    val isOpen: Boolean = true,
    val isVerified: Boolean = true,
    val bannerOffer: String = "Up to 40% OFF",
    val priceForTwo: Int = 250,
    val imageUrl: String = "",
    val commissionRate: Double = 0.10
)

data class CartItem(
    val product: Product,
    val selectedVariant: ProductVariant? = null,
    val selectedAddons: List<ProductAddon> = emptyList(),
    val quantity: Int = 1,
    val specialInstructions: String = ""
) {
    val unitPrice: Double
        get() = (selectedVariant?.price ?: (product.discountPrice ?: product.price)) + selectedAddons.sumOf { it.price }

    val totalPrice: Double
        get() = unitPrice * quantity
}

data class Coupon(
    val code: String,
    val title: String,
    val description: String,
    val discountPercentage: Double = 0.0,
    val flatDiscount: Double = 0.0,
    val minOrderAmount: Double = 0.0,
    val maxDiscountAmount: Double = 100.0,
    val isFirstOrderOnly: Boolean = false,
    val businessId: String? = null
)

data class PricingBreakdown(
    val subtotal: Double,
    val itemDiscount: Double,
    val couponDiscount: Double,
    val appliedCoupon: Coupon?,
    val deliveryFee: Double,
    val platformFee: Double,
    val taxesAndGst: Double,
    val grandTotal: Double,
    val freeDeliveryRemaining: Double = 0.0
)

data class Order(
    val id: String,
    val customerName: String,
    val customerPhone: String,
    val businessId: String,
    val businessName: String,
    val businessAddress: String,
    val items: List<CartItem>,
    val pricing: PricingBreakdown,
    val deliveryAddress: UserAddress,
    val paymentMethod: PaymentMethod,
    val paymentStatus: PaymentStatus,
    val orderStatus: OrderStatus,
    val driverId: String? = null,
    val driverName: String? = null,
    val driverPhone: String? = null,
    val driverLat: Double? = null,
    val driverLng: Double? = null,
    val deliveryOtp: String = "4892",
    val placedAtTimestamp: Long = System.currentTimeMillis(),
    val estimatedDeliveryMinutes: Int = 30,
    val cancellationReason: String? = null
)

data class DeliveryPartner(
    val id: String,
    val name: String,
    val phone: String,
    val vehicleNumber: String,
    val vehicleType: String = "Motorcycle",
    val rating: Double = 4.8,
    val totalDeliveries: Int = 342,
    val isOnline: Boolean = true,
    val isAvailable: Boolean = true,
    val currentLat: Double = 16.9185,
    val currentLng: Double = 80.3680,
    val activeOrderId: String? = null,
    val reliabilityScore: Double = 0.96,
    val todayEarnings: Double = 850.0
)

data class ServiceItem(
    val id: String,
    val title: String,
    val category: MarketCategory,
    val providerName: String,
    val experienceYears: Int,
    val rating: Double,
    val reviewCount: Int,
    val baseRate: String,
    val phone: String,
    val isAvailable: Boolean = true,
    val location: String = "Madhira Town",
    val skills: List<String> = emptyList(),
    val description: String = ""
)

data class Review(
    val id: String,
    val orderId: String,
    val businessId: String,
    val customerName: String,
    val rating: Int,
    val comment: String,
    val createdAtTimestamp: Long = System.currentTimeMillis()
)

data class SupportTicket(
    val id: String,
    val orderId: String?,
    val userRole: Role,
    val category: String, // "Order Delay", "Payment Issue", "Food Quality", "General"
    val subject: String,
    val messages: List<SupportMessage>,
    val status: String = "OPEN", // OPEN, RESOLVED
    val createdAtTimestamp: Long = System.currentTimeMillis()
)

data class SupportMessage(
    val senderName: String,
    val isSupportAgent: Boolean,
    val message: String,
    val timestamp: Long = System.currentTimeMillis()
)

data class ZoneDemand(
    val zoneName: String,
    val demandLevel: String, // HIGH, NORMAL, SURGE
    val activeOrdersCount: Int,
    val availableDriversCount: Int,
    val surgeMultiplier: Double = 1.0
)

data class AuditLogEntry(
    val id: String,
    val adminId: String,
    val role: String,
    val action: String,
    val targetType: String,
    val targetId: String,
    val timestamp: Long = System.currentTimeMillis(),
    val reason: String,
    val result: String = "SUCCESS"
)

data class AdminNotification(
    val id: String,
    val title: String,
    val message: String,
    val type: String, // "SECURITY", "OPERATIONS", "PAYMENT", "SYSTEM"
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false,
    val priority: String = "HIGH"
)

data class RefundRequest(
    val id: String,
    val orderId: String,
    val customerName: String,
    val customerPhone: String,
    val amount: Double,
    val reason: String,
    val paymentMethod: PaymentMethod,
    val status: String = "PENDING", // "PENDING", "APPROVED", "REJECTED"
    val requestedAt: Long = System.currentTimeMillis()
)

data class AdminZone(
    val id: String,
    val name: String,
    val description: String,
    val activeRidersCount: Int,
    val activeOrdersCount: Int,
    val avgDeliveryMins: Int,
    val isEnabled: Boolean = true,
    val surgeMultiplier: Double = 1.0
)
