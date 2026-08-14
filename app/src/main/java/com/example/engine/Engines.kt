package com.example.engine

import com.example.model.*
import kotlin.math.*

object PricingEngine {
    private const val FREE_DELIVERY_THRESHOLD = 299.0
    private const val BASE_DELIVERY_FEE = 25.0
    private const val PER_KM_FEE = 6.0
    private const val PLATFORM_FEE = 5.0
    private const val GST_PERCENTAGE = 0.05 // 5% GST

    fun calculatePricing(
        items: List<CartItem>,
        coupon: Coupon? = null,
        distanceKm: Double = 2.5
    ): PricingBreakdown {
        if (items.isEmpty()) {
            return PricingBreakdown(
                subtotal = 0.0,
                itemDiscount = 0.0,
                couponDiscount = 0.0,
                appliedCoupon = null,
                deliveryFee = 0.0,
                platformFee = 0.0,
                taxesAndGst = 0.0,
                grandTotal = 0.0,
                freeDeliveryRemaining = FREE_DELIVERY_THRESHOLD
            )
        }

        var subtotal = 0.0
        var itemDiscount = 0.0

        for (item in items) {
            val basePrice = item.product.price
            val finalUnitPrice = item.unitPrice
            val itemTotal = finalUnitPrice * item.quantity
            subtotal += itemTotal

            if (item.product.discountPrice != null && item.product.discountPrice < basePrice) {
                itemDiscount += (basePrice - item.product.discountPrice) * item.quantity
            }
        }

        // Coupon calculation
        var couponDiscount = 0.0
        var validatedCoupon: Coupon? = null

        if (coupon != null && CouponEngine.isValid(coupon, subtotal)) {
            validatedCoupon = coupon
            if (coupon.code == "FREEDEL") {
                couponDiscount = 0.0 // Handled in delivery fee
            } else if (coupon.flatDiscount > 0) {
                couponDiscount = min(coupon.flatDiscount, subtotal)
            } else if (coupon.discountPercentage > 0) {
                val computed = subtotal * (coupon.discountPercentage / 100.0)
                couponDiscount = min(computed, coupon.maxDiscountAmount)
            }
        }

        // Delivery fee calculation
        val calculatedDelivery = if (subtotal >= FREE_DELIVERY_THRESHOLD || coupon?.code == "FREEDEL") {
            0.0
        } else {
            val distanceCharge = max(0.0, (distanceKm - 2.0) * PER_KM_FEE)
            BASE_DELIVERY_FEE + distanceCharge
        }

        val taxes = (subtotal - couponDiscount) * GST_PERCENTAGE
        val grandTotal = max(0.0, subtotal - couponDiscount + calculatedDelivery + PLATFORM_FEE + taxes)
        val freeDeliveryRemaining = max(0.0, FREE_DELIVERY_THRESHOLD - subtotal)

        return PricingBreakdown(
            subtotal = roundToTwoDecimals(subtotal),
            itemDiscount = roundToTwoDecimals(itemDiscount),
            couponDiscount = roundToTwoDecimals(couponDiscount),
            appliedCoupon = validatedCoupon,
            deliveryFee = roundToTwoDecimals(calculatedDelivery),
            platformFee = PLATFORM_FEE,
            taxesAndGst = roundToTwoDecimals(taxes),
            grandTotal = roundToTwoDecimals(grandTotal),
            freeDeliveryRemaining = roundToTwoDecimals(freeDeliveryRemaining)
        )
    }

    private fun roundToTwoDecimals(value: Double): Double {
        return (value * 100.0).roundToInt() / 100.0
    }
}

object CouponEngine {
    val AVAILABLE_COUPONS = listOf(
        Coupon(
            code = "MADHIRAONE",
            title = "Welcome to Madhira One",
            description = "50% OFF up to ₹100 on orders above ₹199",
            discountPercentage = 50.0,
            minOrderAmount = 199.0,
            maxDiscountAmount = 100.0,
            isFirstOrderOnly = true
        ),
        Coupon(
            code = "FEAST75",
            title = "Madhira Special Feast",
            description = "Flat ₹75 OFF on family meals above ₹399",
            flatDiscount = 75.0,
            minOrderAmount = 399.0,
            maxDiscountAmount = 75.0
        ),
        Coupon(
            code = "SAVER30",
            title = "Daily Quick Saver",
            description = "30% OFF up to ₹60 on all restaurants & grocery",
            discountPercentage = 30.0,
            minOrderAmount = 149.0,
            maxDiscountAmount = 60.0
        ),
        Coupon(
            code = "FREEDEL",
            title = "Zero Delivery Fee",
            description = "Free delivery on orders above ₹149",
            minOrderAmount = 149.0
        )
    )

    fun isValid(coupon: Coupon, orderSubtotal: Double): Boolean {
        return orderSubtotal >= coupon.minOrderAmount
    }

    fun findCoupon(code: String): Coupon? {
        return AVAILABLE_COUPONS.firstOrNull { it.code.equals(code.trim(), ignoreCase = true) }
    }
}

object MarketplaceRankingEngine {
    data class RankingWeights(
        val distanceWeight: Double = 0.25,
        val ratingWeight: Double = 0.25,
        val etaWeight: Double = 0.20,
        val popularityWeight: Double = 0.15,
        val offerWeight: Double = 0.15
    )

    fun rankBusinesses(
        businesses: List<Business>,
        userLat: Double = 16.9190,
        userLng: Double = 80.3670,
        weights: RankingWeights = RankingWeights()
    ): List<Pair<Business, Double>> {
        return businesses.map { business ->
            val distance = calculateDistanceKm(userLat, userLng, business.latitude, business.longitude)
            val isServiceable = distance <= business.deliveryRadiusKm

            if (!isServiceable || !business.isOpen) {
                business to -1.0
            } else {
                val distScore = max(0.0, 1.0 - (distance / business.deliveryRadiusKm))
                val ratingScore = (business.rating / 5.0).coerceIn(0.0, 1.0)
                val etaMinutes = business.basePrepTimeMinutes + (distance * 2.5).toInt()
                val etaScore = max(0.0, 1.0 - (etaMinutes / 60.0))
                val popScore = (business.reviewCount / 200.0).coerceIn(0.0, 1.0)
                val offerScore = if (business.bannerOffer.isNotEmpty()) 0.8 else 0.2

                val finalScore = (distScore * weights.distanceWeight) +
                        (ratingScore * weights.ratingWeight) +
                        (etaScore * weights.etaWeight) +
                        (popScore * weights.popularityWeight) +
                        (offerScore * weights.offerWeight)

                business to finalScore
            }
        }.filter { it.second >= 0.0 }
            .sortedByDescending { it.second }
    }

    fun calculateDistanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0 // Earth radius km
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
                sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return ((r * c) * 10.0).roundToInt() / 10.0
    }
}

object RecommendationEngine {
    fun getPersonalizedPicks(businesses: List<Business>): List<Business> {
        return businesses.filter { it.isOpen && it.rating >= 4.4 }
            .sortedByDescending { it.rating * it.reviewCount }
            .take(6)
    }

    fun getFastestDeliveryPicks(businesses: List<Business>): List<Business> {
        return businesses.filter { it.isOpen && it.basePrepTimeMinutes <= 20 }
            .sortedBy { it.basePrepTimeMinutes }
            .take(5)
    }

    fun getTopOffers(businesses: List<Business>): List<Business> {
        return businesses.filter { it.isOpen && it.bannerOffer.isNotEmpty() }
            .take(6)
    }

    fun getContextualCollection(businesses: List<Business>, timeHour: Int = 13): Pair<String, List<Business>> {
        return when (timeHour) {
            in 6..11 -> "Breakfast & Tiffins in Madhira" to businesses.filter { it.cuisine.contains("Tiffin", true) || it.cuisine.contains("South", true) }
            in 12..16 -> "Lunch & Biryani Specials" to businesses.filter { it.cuisine.contains("Biryani", true) || it.cuisine.contains("Andhra", true) }
            in 17..20 -> "Evening Snacks & Quick Bites" to businesses.filter { it.cuisine.contains("Fast Food", true) || it.cuisine.contains("Snacks", true) || it.cuisine.contains("Bakery", true) }
            else -> "Late Night Cravings" to businesses.filter { it.isOpen }
        }
    }
}

object ETAEngine {
    fun estimateETA(
        business: Business,
        userLat: Double = 16.9190,
        userLng: Double = 80.3670,
        activeOrdersInQueue: Int = 2
    ): Int {
        val distance = MarketplaceRankingEngine.calculateDistanceKm(
            userLat, userLng, business.latitude, business.longitude
        )
        val transitMinutes = (distance * 2.5).toInt()
        val queueBuffer = activeOrdersInQueue * 2
        val prepTime = business.basePrepTimeMinutes + queueBuffer
        return prepTime + transitMinutes + 5 // 5 mins buffer for driver pickup
    }
}

object DispatchEngine {
    fun selectBestDriver(
        drivers: List<DeliveryPartner>,
        merchantLat: Double,
        merchantLng: Double
    ): DeliveryPartner? {
        val available = drivers.filter { it.isOnline && it.isAvailable }
        if (available.isEmpty()) return null

        return available.minByOrNull { driver ->
            val dist = MarketplaceRankingEngine.calculateDistanceKm(
                driver.currentLat, driver.currentLng, merchantLat, merchantLng
            )
            // Composite score: distance (lower better) - (reliability * 2)
            dist - (driver.reliabilityScore * 2.0)
        }
    }
}

data class DemandZone(
    val id: String,
    val zoneName: String,
    val centerLat: Double,
    val centerLng: Double,
    val demandLevel: String, // "HIGH", "MEDIUM", "SURGE"
    val expectedEarningsMultiplier: Double,
    val activeOrdersCount: Int,
    val recommendedRidersNeeded: Int
)

object DemandHeatmapEngine {
    val MADHIRA_ZONES = listOf(
        DemandZone("z1", "Madhira Main Market & Station Road", 16.9192, 80.3668, "SURGE", 1.4, 18, 5),
        DemandZone("z2", "Wyra Road Commercial Hub", 16.9230, 80.3640, "HIGH", 1.2, 12, 3),
        DemandZone("z3", "Dendukuru Bypass & Agriculture Market", 16.9120, 80.3750, "HIGH", 1.2, 9, 2),
        DemandZone("z4", "Siripuram Residential Sector", 16.9280, 80.3600, "MEDIUM", 1.0, 5, 1)
    )

    fun getRecommendedHotspots(): List<DemandZone> {
        return MADHIRA_ZONES.sortedByDescending { it.expectedEarningsMultiplier }
    }
}

object SearchEngine {
    data class SearchResult(
        val matchedBusinesses: List<Business>,
        val matchedProducts: List<Pair<Product, String>>, // Product to Business Name
        val matchedServices: List<ServiceItem>,
        val matchedMachinery: List<ServiceItem>,
        val suggestions: List<String>
    )

    fun executeSearch(
        query: String,
        businesses: List<Business>,
        products: List<Product>,
        services: List<ServiceItem>,
        machinery: List<ServiceItem>
    ): SearchResult {
        val trimmed = query.trim().lowercase()
        if (trimmed.isEmpty()) {
            return SearchResult(
                matchedBusinesses = emptyList(),
                matchedProducts = emptyList(),
                matchedServices = emptyList(),
                matchedMachinery = emptyList(),
                suggestions = listOf("Biryani", "Groceries", "Tractor Rental", "Electrician", "Milk & Dairy", "Dosa")
            )
        }

        // Business Matching
        val matchedBiz = businesses.filter { biz ->
            biz.name.lowercase().contains(trimmed) ||
            biz.cuisine.lowercase().contains(trimmed) ||
            biz.category.name.lowercase().contains(trimmed) ||
            biz.tagline.lowercase().contains(trimmed)
        }.sortedByDescending { it.rating }

        // Product Matching
        val bizMap = businesses.associateBy { it.id }
        val matchedProds = products.filter { prod ->
            prod.name.lowercase().contains(trimmed) ||
            prod.description.lowercase().contains(trimmed) ||
            prod.category.lowercase().contains(trimmed)
        }.map { prod ->
            prod to (bizMap[prod.businessId]?.name ?: "Madhira Store")
        }

        // Services Matching
        val matchedServ = services.filter { serv ->
            serv.title.lowercase().contains(trimmed) ||
            serv.providerName.lowercase().contains(trimmed) ||
            serv.description.lowercase().contains(trimmed) ||
            serv.skills.any { it.lowercase().contains(trimmed) }
        }

        // Machinery Matching
        val matchedMach = machinery.filter { mach ->
            mach.title.lowercase().contains(trimmed) ||
            mach.providerName.lowercase().contains(trimmed) ||
            mach.description.lowercase().contains(trimmed) ||
            mach.skills.any { it.lowercase().contains(trimmed) }
        }

        val suggestions = mutableListOf<String>()
        if (matchedBiz.isNotEmpty()) suggestions.add(matchedBiz.first().name)
        if (matchedProds.isNotEmpty()) suggestions.add(matchedProds.first().first.name)
        if (matchedServ.isNotEmpty()) suggestions.add(matchedServ.first().title)

        return SearchResult(
            matchedBusinesses = matchedBiz,
            matchedProducts = matchedProds,
            matchedServices = matchedServ,
            matchedMachinery = matchedMach,
            suggestions = suggestions.distinct().take(4)
        )
    }
}
