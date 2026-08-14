package com.example.data.repository

import com.example.data.local.*
import com.example.data.supabase.SupabaseMarketplaceService
import com.example.model.*
import kotlinx.coroutines.flow.*

class MarketplaceRepository(
    private val dao: MarketplaceDao,
    val supabase: SupabaseMarketplaceService = SupabaseMarketplaceService(),
    val supabaseClient: com.example.data.supabase.SupabaseClient = com.example.data.supabase.SupabaseClient
) {

    val businesses: Flow<List<Business>> = dao.getAllBusinesses().map { list ->
        list.map { it.toDomain() }
    }

    val products: Flow<List<Product>> = dao.getAllProducts().map { list ->
        list.map { it.toDomain() }
    }

    val orders: Flow<List<OrderEntity>> = dao.getAllOrders()

    val savedAddresses: Flow<List<AddressEntity>> = dao.getSavedAddresses()

    val supportTickets: Flow<List<SupportTicketEntity>> = dao.getAllSupportTickets()

    suspend fun checkCloudSyncHealth(): Pair<Boolean, String> {
        return supabase.checkConnectionHealth()
    }

    suspend fun getProductsForBusiness(businessId: String): List<Product> {
        return dao.getProductsByBusiness(businessId).first().map { it.toDomain() }
    }

    suspend fun insertBusiness(business: Business) {
        dao.insertBusiness(BusinessEntity.fromDomain(business))
    }

    suspend fun setBusinessOpenStatus(businessId: String, isOpen: Boolean) {
        dao.setBusinessOpenStatus(businessId, isOpen)
    }

    suspend fun insertProduct(product: Product) {
        dao.insertProduct(ProductEntity.fromDomain(product))
    }

    suspend fun updateProduct(product: Product) {
        dao.updateProduct(ProductEntity.fromDomain(product))
    }

    suspend fun deleteProduct(product: Product) {
        dao.deleteProduct(ProductEntity.fromDomain(product))
    }

    suspend fun setProductStockStatus(productId: String, inStock: Boolean) {
        dao.setProductStockStatus(productId, inStock)
    }

    suspend fun insertOrder(order: Order) {
        val entity = OrderEntity(
            id = order.id,
            customerName = order.customerName,
            customerPhone = order.customerPhone,
            businessId = order.businessId,
            businessName = order.businessName,
            businessAddress = order.businessAddress,
            itemsSummary = order.items.joinToString(", ") { "${it.quantity}x ${it.product.name}" },
            subtotal = order.pricing.subtotal,
            discount = order.pricing.itemDiscount + order.pricing.couponDiscount,
            couponCode = order.pricing.appliedCoupon?.code,
            deliveryFee = order.pricing.deliveryFee,
            platformFee = order.pricing.platformFee,
            tax = order.pricing.taxesAndGst,
            grandTotal = order.pricing.grandTotal,
            addressTitle = order.deliveryAddress.title,
            addressFull = order.deliveryAddress.fullAddress,
            paymentMethod = order.paymentMethod.name,
            paymentStatus = order.paymentStatus.name,
            orderStatus = order.orderStatus.name,
            driverName = order.driverName,
            driverPhone = order.driverPhone,
            deliveryOtp = order.deliveryOtp,
            placedAtTimestamp = order.placedAtTimestamp,
            estimatedMinutes = order.estimatedDeliveryMinutes
        )
        dao.insertOrder(entity)
        // Cloud Sync to Supabase in background
        supabase.syncOrderToSupabase(order)
    }

    suspend fun updateOrderStatus(orderId: String, status: OrderStatus) {
        dao.updateOrderStatus(orderId, status.name)
        supabase.updateOrderStatusInSupabase(orderId, status.name)
    }

    suspend fun assignDriverToOrder(orderId: String, driver: DeliveryPartner) {
        dao.assignDriverToOrder(orderId, driver.name, driver.phone, OrderStatus.DRIVER_ASSIGNED.name)
        supabase.assignDriverInSupabase(orderId, driver.name, driver.phone)
        supabase.updateDriverTelemetry(driver.id, driver.currentLat, driver.currentLng, driver.isOnline)
    }

    suspend fun reassignDriver(orderId: String, driverName: String, driverPhone: String) {
        dao.assignDriverToOrder(orderId, driverName, driverPhone, OrderStatus.DRIVER_ASSIGNED.name)
        supabase.assignDriverInSupabase(orderId, driverName, driverPhone)
    }

    suspend fun processOrderRefund(orderId: String) {
        dao.updateOrderPaymentAndStatus(orderId, PaymentStatus.REFUNDED.name, OrderStatus.REFUNDED.name)
        supabase.updateOrderStatusInSupabase(orderId, OrderStatus.REFUNDED.name)
    }

    /**
     * Real-time synchronization pulling latest orders and states from Supabase live database
     */
    suspend fun syncOrdersFromSupabase() {
        val remoteOrders = supabase.fetchOrdersFromSupabase()
        if (remoteOrders.isNotEmpty()) {
            for (order in remoteOrders) {
                dao.insertOrder(order)
            }
        }
    }

    suspend fun syncAllWithSupabase(): Pair<Boolean, String> {
        val health = supabase.checkConnectionHealth()
        syncOrdersFromSupabase()
        val remoteBiz = supabase.fetchBusinessesFromSupabase()
        if (remoteBiz.isNotEmpty()) {
            dao.insertBusinesses(remoteBiz.map { BusinessEntity.fromDomain(it) })
        }
        return health
    }

    suspend fun updateBusinessCommission(businessId: String, commissionRate: Double) {
        dao.updateBusinessCommission(businessId, commissionRate)
    }

    suspend fun updateBusinessVerification(businessId: String, isVerified: Boolean) {
        dao.updateBusinessVerification(businessId, isVerified)
    }

    suspend fun insertAddress(address: UserAddress) {
        dao.insertAddress(
            AddressEntity(
                id = address.id,
                title = address.title,
                fullAddress = address.fullAddress,
                landmark = address.landmark,
                latitude = address.latitude,
                longitude = address.longitude,
                isDefault = address.isDefault
            )
        )
    }

    suspend fun insertReview(review: Review) {
        dao.insertReview(
            ReviewEntity(
                id = review.id,
                orderId = review.orderId,
                businessId = review.businessId,
                customerName = review.customerName,
                rating = review.rating,
                comment = review.comment,
                createdAtTimestamp = review.createdAtTimestamp
            )
        )
    }

    suspend fun insertSupportTicket(ticket: SupportTicket) {
        dao.insertSupportTicket(
            SupportTicketEntity(
                id = ticket.id,
                orderId = ticket.orderId,
                category = ticket.category,
                subject = ticket.subject,
                messageText = ticket.messages.firstOrNull()?.message ?: "",
                status = ticket.status,
                createdAtTimestamp = ticket.createdAtTimestamp
            )
        )
    }

    suspend fun updateTicketStatus(ticketId: String, status: String) {
        dao.updateTicketStatus(ticketId, status)
    }

    // Default static services, workers, and machinery listings
    val defaultServices = listOf(
        ServiceItem(
            id = "s1",
            title = "Madhira Expert Electrical Works",
            category = MarketCategory.SERVICES,
            providerName = "Koteswara Rao (Licensed Wireman)",
            experienceYears = 12,
            rating = 4.8,
            reviewCount = 142,
            baseRate = "₹150 inspection / visiting",
            phone = "+91 98480 12345",
            skills = listOf("Inverter Setup", "Motor Pump Rewinding", "House Wiring", "Fan Fitting"),
            description = "Quick 30-min response across Madhira town and surrounding villages."
        ),
        ServiceItem(
            id = "s2",
            title = "Sri Sai Plumbing & Sanitary Services",
            category = MarketCategory.SERVICES,
            providerName = "Venkata Narayana",
            experienceYears = 9,
            rating = 4.7,
            reviewCount = 98,
            baseRate = "₹180 visiting fee",
            phone = "+91 98480 23456",
            skills = listOf("Borewell Submersible Fix", "Leakage Repair", "Bathroom Sanitary", "Tank Cleaning"),
            description = "Reliable plumbing solutions with genuine replacement parts."
        ),
        ServiceItem(
            id = "s3",
            title = "Madhira Express Hyperlocal Delivery & Parcel Runner",
            category = MarketCategory.DELIVERY,
            providerName = "Madhira One Fleet",
            experienceYears = 3,
            rating = 4.9,
            reviewCount = 520,
            baseRate = "₹35 base (up to 3 km)",
            phone = "+91 98480 34567",
            skills = listOf("Medicine Pickup", "Document Courier", "Keys/Lunch Box Delivery", "Shopping Pickup"),
            description = "Send or receive anything anywhere in Madhira in 20 minutes."
        )
    )

    val defaultWorkers = listOf(
        ServiceItem(
            id = "w1",
            title = "Building & Masonry Craftsman",
            category = MarketCategory.WORKERS,
            providerName = "Samba Siva Rao",
            experienceYears = 15,
            rating = 4.8,
            reviewCount = 87,
            baseRate = "₹850 / Day",
            phone = "+91 98480 45678",
            skills = listOf("Brick Wall Construction", "Plastering", "Tile Laying", "Roof Waterproofing"),
            description = "Expert mason for home extensions, compound walls and structural repairs."
        ),
        ServiceItem(
            id = "w2",
            title = "Paddy & Farm Labor Team (10-15 Members)",
            category = MarketCategory.WORKERS,
            providerName = "Nageswara Rao (Team Leader)",
            experienceYears = 20,
            rating = 4.9,
            reviewCount = 135,
            baseRate = "₹500 / Worker / Day",
            phone = "+91 98480 56789",
            skills = listOf("Paddy Transplantation", "Chilli Harvesting", "Cotton Picking", "Weeding"),
            description = "Hardworking, disciplined agriculture workforce available for seasonal farm operations."
        ),
        ServiceItem(
            id = "w3",
            title = "Woodwork & Furniture Carpenter",
            category = MarketCategory.WORKERS,
            providerName = "Koteswara Chary",
            experienceYears = 14,
            rating = 4.7,
            reviewCount = 64,
            baseRate = "₹800 / Day",
            phone = "+91 98480 67890",
            skills = listOf("Door Fixing", "Cupboards & Wardrobes", "Cot Making", "Window Repairs"),
            description = "Custom woodwork, kitchen cabinet repairs, and new teakwood fittings."
        )
    )

    val defaultMachinery = listOf(
        ServiceItem(
            id = "m1",
            title = "Mahindra 575 DI Tractor + Rotavator",
            category = MarketCategory.MACHINERY,
            providerName = "Sri Anjaneya Agri Machinery",
            experienceYears = 10,
            rating = 4.9,
            reviewCount = 194,
            baseRate = "₹950 / Hour (with Diesel & Driver)",
            phone = "+91 98480 78901",
            skills = listOf("Deep Ploughing", "Rotavator Tilling", "Trolley Haulage", "Laser Levelling"),
            description = "Heavy-duty 45HP tractor available on hourly or acre-based contract."
        ),
        ServiceItem(
            id = "m2",
            title = "Combine Paddy Harvester & Thresher",
            category = MarketCategory.MACHINERY,
            providerName = "Rythu Mitra Harvesters",
            experienceYears = 7,
            rating = 4.8,
            reviewCount = 112,
            baseRate = "₹2,400 / Acre",
            phone = "+91 98480 89012",
            skills = listOf("Paddy Cutting", "Threshing & Cleaning", "Wet Field Harvesting"),
            description = "High efficiency track-type combine harvester for fast kharif/rabi harvest."
        ),
        ServiceItem(
            id = "m3",
            title = "JCB 3DX Excavator & Earth Mover",
            category = MarketCategory.MACHINERY,
            providerName = "Kakatiya Earth Movers",
            experienceYears = 8,
            rating = 4.7,
            reviewCount = 76,
            baseRate = "₹1,400 / Hour",
            phone = "+91 98480 90123",
            skills = listOf("Foundation Trenching", "Pond Digging", "Bush Clearing", "Site Levelling"),
            description = "Heavy machine for construction excavation and agricultural bund creation."
        )
    )

    val defaultDrivers = listOf(
        DeliveryPartner(
            id = "drv_1",
            name = "Suresh Kumar",
            phone = "+91 98481 11223",
            vehicleNumber = "TS 04 EA 4892",
            vehicleType = "Bajaj Pulsar 150",
            rating = 4.9,
            totalDeliveries = 480,
            isOnline = true,
            isAvailable = true,
            currentLat = 16.9190,
            currentLng = 80.3670,
            reliabilityScore = 0.98,
            todayEarnings = 940.0
        ),
        DeliveryPartner(
            id = "drv_2",
            name = "Ravi Teja",
            phone = "+91 98481 22334",
            vehicleNumber = "TS 04 EC 7109",
            vehicleType = "Honda Activa 6G",
            rating = 4.8,
            totalDeliveries = 310,
            isOnline = true,
            isAvailable = true,
            currentLat = 16.9215,
            currentLng = 80.3695,
            reliabilityScore = 0.95,
            todayEarnings = 720.0
        ),
        DeliveryPartner(
            id = "drv_3",
            name = "Prasad Rao",
            phone = "+91 98481 33445",
            vehicleNumber = "TS 04 FB 9081",
            vehicleType = "Hero Splendor Plus",
            rating = 4.7,
            totalDeliveries = 240,
            isOnline = true,
            isAvailable = true,
            currentLat = 16.9160,
            currentLng = 80.3650,
            reliabilityScore = 0.92,
            todayEarnings = 560.0
        )
    )
}
