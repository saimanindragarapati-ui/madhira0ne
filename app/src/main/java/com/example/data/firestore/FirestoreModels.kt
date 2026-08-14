package com.example.data.firestore

import com.example.model.MarketCategory
import com.example.model.OrderStatus
import com.example.model.PaymentMethod
import com.example.model.PaymentStatus
import com.example.model.Role

/**
 * Cloud Firestore Data Models for Madhira One Hyperlocal Marketplace.
 * Designed with default constructor values for seamless Firebase deserialization.
 */

// ==========================================
// 1. BUSINESS & LISTINGS (Food, Groceries, Retail)
// ==========================================

data class FirestoreBusiness(
    val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val tagline: String = "",
    val category: String = MarketCategory.FOOD.name, // FOOD, GROCERY, MEDICAL, SHOPPING
    val cuisineOrType: String = "", // e.g. "South Indian, Biryani", "Organic Produce", "Pharmacy"
    val address: String = "",
    val landmark: String = "",
    val latitude: Double = 16.9192,
    val longitude: Double = 80.3668,
    val rating: Double = 4.5,
    val reviewCount: Int = 0,
    val basePrepTimeMinutes: Int = 20,
    val deliveryRadiusKm: Double = 10.0,
    val minOrderAmount: Double = 100.0,
    val isVegOnly: Boolean = false,
    val isOpen: Boolean = true,
    val isVerified: Boolean = true,
    val verificationStatus: String = "APPROVED", // PENDING, APPROVED, REJECTED, SUSPENDED
    val bannerOffer: String = "Up to 30% OFF",
    val priceForTwo: Int = 250,
    val imageUrl: String = "",
    val commissionRate: Double = 0.10,
    val phone: String = "",
    val email: String = "",
    val fssaiLicense: String = "",
    val gstNumber: String = "",
    val serviceZones: List<String> = listOf("Madhira Town", "Dendukuru", "Siripuram"),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class FirestoreProductVariant(
    val id: String = "",
    val name: String = "", // "Half", "Full", "1 Kg", "500g", "Strip of 10"
    val price: Double = 0.0,
    val inStock: Boolean = true
)

data class FirestoreProductAddon(
    val id: String = "",
    val name: String = "", // "Extra Gravy", "Double Cheese", "Express Delivery"
    val price: Double = 0.0
)

data class FirestoreProduct(
    val id: String = "",
    val businessId: String = "",
    val name: String = "",
    val description: String = "",
    val category: String = "", // Subcategory: "Biryani", "Dairy", "Ayurvedic", "Snacks"
    val price: Double = 0.0,
    val discountPrice: Double? = null,
    val isVeg: Boolean = true,
    val inStock: Boolean = true,
    val stockCount: Int = 100,
    val prepTimeMinutes: Int = 15,
    val imageUrl: String = "",
    val sku: String = "",
    val unit: String = "item", // "kg", "pack", "plate", "litre", "strip"
    val variants: List<FirestoreProductVariant> = emptyList(),
    val addons: List<FirestoreProductAddon> = emptyList(),
    val isAvailable: Boolean = true,
    val tags: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// ==========================================
// 2. SERVICES & SKILLED WORKERS & MACHINERY
// ==========================================

data class FirestoreServiceListing(
    val id: String = "",
    val providerUid: String = "",
    val title: String = "", // "Rapid Home Electrical Repair", "Plumbing & Borewell Fix"
    val category: String = MarketCategory.SERVICES.name,
    val subCategory: String = "Electrician", // Electrician, Plumber, AC Repair, Masonry, Carpenter
    val providerName: String = "",
    val experienceYears: Int = 5,
    val rating: Double = 4.8,
    val reviewCount: Int = 0,
    val baseRate: String = "₹200 visit charge",
    val rateAmount: Double = 200.0,
    val phone: String = "",
    val isAvailable: Boolean = true,
    val location: String = "Madhira & surrounding mandals",
    val latitude: Double = 16.9192,
    val longitude: Double = 80.3668,
    val skills: List<String> = emptyList(),
    val description: String = "",
    val verificationStatus: String = "APPROVED",
    val idProofVerified: Boolean = true,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class FirestoreWorkerListing(
    val id: String = "",
    val providerUid: String = "",
    val workerOrTeamName: String = "",
    val workType: String = "Harvesting & Sowing Labor Team", // Farm Labor, Masonry, Painting, Centering
    val category: String = MarketCategory.WORKERS.name,
    val teamSize: Int = 10,
    val dailyRatePerPerson: Double = 600.0,
    val rating: Double = 4.7,
    val reviewCount: Int = 0,
    val phone: String = "",
    val location: String = "Madhira rural mandals",
    val isAvailable: Boolean = true,
    val experienceYears: Int = 8,
    val skills: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class FirestoreMachineryListing(
    val id: String = "",
    val ownerUid: String = "",
    val machineryName: String = "", // "Mahindra 575 DI Tractor with Rotavator", "Paddy Combine Harvester"
    val machineryType: String = "Tractor", // Tractor, Combine Harvester, JCB Excavator, Drone Sprayer, Rotavator
    val category: String = MarketCategory.MACHINERY.name,
    val ownerName: String = "",
    val hourlyRate: Double = 1200.0,
    val rateUnit: String = "per hour with driver & fuel",
    val rating: Double = 4.9,
    val reviewCount: Int = 0,
    val phone: String = "",
    val location: String = "Madhira Agriculture Hub",
    val isAvailable: Boolean = true,
    val specs: Map<String, String> = emptyMap(), // {"HP": "45", "Fuel": "Diesel Included"}
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// ==========================================
// 3. BOOKINGS (Services, Workers, Machinery)
// ==========================================

data class FirestoreBooking(
    val id: String = "",
    val customerUid: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val listingId: String = "",
    val listingTitle: String = "",
    val listingType: String = "SERVICE", // SERVICE, WORKER, MACHINERY
    val providerUid: String = "",
    val providerName: String = "",
    val providerPhone: String = "",
    val scheduledDate: String = "",
    val scheduledTimeSlot: String = "",
    val serviceAddress: String = "",
    val notes: String = "",
    val estimatedAmount: Double = 0.0,
    val bookingStatus: String = "REQUESTED", // REQUESTED, ACCEPTED, IN_PROGRESS, COMPLETED, CANCELLED
    val paymentStatus: String = "PENDING",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// ==========================================
// 4. ORDERS & DELIVERIES
// ==========================================

data class FirestoreOrderItem(
    val productId: String = "",
    val productName: String = "",
    val variantName: String? = null,
    val addonNames: List<String> = emptyList(),
    val unitPrice: Double = 0.0,
    val quantity: Int = 1,
    val totalPrice: Double = 0.0,
    val specialInstructions: String = ""
)

data class FirestorePricing(
    val subtotal: Double = 0.0,
    val itemDiscount: Double = 0.0,
    val couponDiscount: Double = 0.0,
    val couponCode: String? = null,
    val deliveryFee: Double = 0.0,
    val platformFee: Double = 5.0,
    val taxesAndGst: Double = 0.0,
    val grandTotal: Double = 0.0
)

data class FirestoreOrder(
    val id: String = "",
    val customerUid: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val businessId: String = "",
    val businessName: String = "",
    val businessAddress: String = "",
    val items: List<FirestoreOrderItem> = emptyList(),
    val pricing: FirestorePricing = FirestorePricing(),
    val deliveryAddressTitle: String = "Home",
    val deliveryAddressFull: String = "",
    val deliveryAddressLat: Double = 16.9192,
    val deliveryAddressLng: Double = 80.3668,
    val paymentMethod: String = PaymentMethod.UPI.name,
    val paymentStatus: String = PaymentStatus.SUCCESS.name,
    val orderStatus: String = OrderStatus.PLACED.name,
    val driverUid: String? = null,
    val driverName: String? = null,
    val driverPhone: String? = null,
    val driverLat: Double? = null,
    val driverLng: Double? = null,
    val deliveryOtp: String = "4892",
    val placedAtTimestamp: Long = System.currentTimeMillis(),
    val estimatedDeliveryMinutes: Int = 30,
    val cancellationReason: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class FirestoreDeliveryAssignment(
    val assignmentId: String = "",
    val orderId: String = "",
    val driverUid: String = "",
    val businessId: String = "",
    val pickupAddress: String = "",
    val deliveryAddress: String = "",
    val pickupLat: Double = 16.9192,
    val pickupLng: Double = 80.3668,
    val dropLat: Double = 16.9200,
    val dropLng: Double = 80.3700,
    val status: String = "OFFERED", // OFFERED, ACCEPTED, PICKED_UP, DELIVERED, REJECTED, TIMEOUT
    val estimatedEarnings: Double = 60.0,
    val deliveryOtp: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// ==========================================
// 5. USER PROFILES & ADDRESSES
// ==========================================

data class FirestoreUserProfile(
    val uid: String = "",
    val phone: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = Role.CUSTOMER.name, // CUSTOMER, BUSINESS, DELIVERY, ADMIN
    val businessId: String? = null,
    val accountStatus: String = "ACTIVE", // ACTIVE, PENDING_APPROVAL, SUSPENDED
    val fcmToken: String? = null,
    val preferredLanguage: String = "te", // Telugu default for Madhira, English fallback
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class FirestoreUserAddress(
    val id: String = "",
    val uid: String = "",
    val title: String = "Home",
    val fullAddress: String = "",
    val landmark: String = "",
    val latitude: Double = 16.9192,
    val longitude: Double = 80.3668,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

// ==========================================
// 6. SUPPORT & REVIEWS & OFFERS
// ==========================================

data class FirestoreReview(
    val id: String = "",
    val orderId: String = "",
    val businessId: String = "",
    val customerUid: String = "",
    val customerName: String = "",
    val rating: Int = 5,
    val comment: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class FirestoreSupportTicket(
    val id: String = "",
    val userUid: String = "",
    val orderId: String? = null,
    val userRole: String = Role.CUSTOMER.name,
    val category: String = "Order Delay",
    val subject: String = "",
    val messageText: String = "",
    val status: String = "OPEN", // OPEN, IN_PROGRESS, RESOLVED, CLOSED
    val priority: String = "NORMAL",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class FirestoreCoupon(
    val code: String = "",
    val title: String = "",
    val description: String = "",
    val discountPercentage: Double = 0.0,
    val flatDiscount: Double = 0.0,
    val minOrderAmount: Double = 0.0,
    val maxDiscountAmount: Double = 100.0,
    val isFirstOrderOnly: Boolean = false,
    val businessId: String? = null,
    val isActive: Boolean = true,
    val validUntilTimestamp: Long = Long.MAX_VALUE
)

// ==========================================
// Extension Mappers between Firestore & Domain
// ==========================================

fun FirestoreBusiness.toDomain(): com.example.model.Business {
    return com.example.model.Business(
        id = id,
        name = name,
        tagline = tagline,
        category = try { MarketCategory.valueOf(category) } catch (e: Exception) { MarketCategory.FOOD },
        cuisine = cuisineOrType,
        address = address,
        latitude = latitude,
        longitude = longitude,
        rating = rating,
        reviewCount = reviewCount,
        basePrepTimeMinutes = basePrepTimeMinutes,
        deliveryRadiusKm = deliveryRadiusKm,
        minOrderAmount = minOrderAmount,
        isVegOnly = isVegOnly,
        isOpen = isOpen,
        isVerified = isVerified,
        bannerOffer = bannerOffer,
        priceForTwo = priceForTwo,
        imageUrl = imageUrl,
        commissionRate = commissionRate
    )
}

fun com.example.model.Business.toFirestore(ownerUid: String = ""): FirestoreBusiness {
    return FirestoreBusiness(
        id = id,
        ownerUid = ownerUid,
        name = name,
        tagline = tagline,
        category = category.name,
        cuisineOrType = cuisine,
        address = address,
        latitude = latitude,
        longitude = longitude,
        rating = rating,
        reviewCount = reviewCount,
        basePrepTimeMinutes = basePrepTimeMinutes,
        deliveryRadiusKm = deliveryRadiusKm,
        minOrderAmount = minOrderAmount,
        isVegOnly = isVegOnly,
        isOpen = isOpen,
        isVerified = isVerified,
        bannerOffer = bannerOffer,
        priceForTwo = priceForTwo,
        imageUrl = imageUrl,
        commissionRate = commissionRate
    )
}

fun FirestoreProduct.toDomain(): com.example.model.Product {
    return com.example.model.Product(
        id = id,
        businessId = businessId,
        name = name,
        description = description,
        category = category,
        price = price,
        discountPrice = discountPrice,
        isVeg = isVeg,
        inStock = inStock,
        stockCount = stockCount,
        prepTimeMinutes = prepTimeMinutes,
        imageUrl = imageUrl,
        variants = variants.map { com.example.model.ProductVariant(it.id, it.name, it.price) },
        addons = addons.map { com.example.model.ProductAddon(it.id, it.name, it.price) },
        sku = sku
    )
}

fun com.example.model.Product.toFirestore(): FirestoreProduct {
    return FirestoreProduct(
        id = id,
        businessId = businessId,
        name = name,
        description = description,
        category = category,
        price = price,
        discountPrice = discountPrice,
        isVeg = isVeg,
        inStock = inStock,
        stockCount = stockCount,
        prepTimeMinutes = prepTimeMinutes,
        imageUrl = imageUrl,
        variants = variants.map { FirestoreProductVariant(it.id, it.name, it.price) },
        addons = addons.map { FirestoreProductAddon(it.id, it.name, it.price) },
        sku = sku
    )
}

fun FirestoreServiceListing.toDomain(): com.example.model.ServiceItem {
    return com.example.model.ServiceItem(
        id = id,
        title = title,
        category = try { MarketCategory.valueOf(category) } catch (e: Exception) { MarketCategory.SERVICES },
        providerName = providerName,
        experienceYears = experienceYears,
        rating = rating,
        reviewCount = reviewCount,
        baseRate = baseRate,
        phone = phone,
        isAvailable = isAvailable,
        location = location,
        skills = skills,
        description = description
    )
}

