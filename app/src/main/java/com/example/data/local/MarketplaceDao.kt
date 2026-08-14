package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MarketplaceDao {
    // Businesses
    @Query("SELECT * FROM businesses")
    fun getAllBusinesses(): Flow<List<BusinessEntity>>

    @Query("SELECT * FROM businesses WHERE category = :category")
    fun getBusinessesByCategory(category: String): Flow<List<BusinessEntity>>

    @Query("SELECT * FROM businesses WHERE id = :businessId")
    suspend fun getBusinessById(businessId: String): BusinessEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBusinesses(businesses: List<BusinessEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBusiness(business: BusinessEntity)

    @Update
    suspend fun updateBusiness(business: BusinessEntity)

    @Query("UPDATE businesses SET isOpen = :isOpen WHERE id = :businessId")
    suspend fun setBusinessOpenStatus(businessId: String, isOpen: Boolean)

    // Products
    @Query("SELECT * FROM products")
    fun getAllProducts(): Flow<List<ProductEntity>>

    @Query("SELECT * FROM products WHERE businessId = :businessId")
    fun getProductsByBusiness(businessId: String): Flow<List<ProductEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProducts(products: List<ProductEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: ProductEntity)

    @Update
    suspend fun updateProduct(product: ProductEntity)

    @Delete
    suspend fun deleteProduct(product: ProductEntity)

    @Query("UPDATE products SET inStock = :inStock WHERE id = :productId")
    suspend fun setProductStockStatus(productId: String, inStock: Boolean)

    // Orders
    @Query("SELECT * FROM orders ORDER BY placedAtTimestamp DESC")
    fun getAllOrders(): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE businessId = :businessId ORDER BY placedAtTimestamp DESC")
    fun getOrdersForBusiness(businessId: String): Flow<List<OrderEntity>>

    @Query("SELECT * FROM orders WHERE id = :orderId")
    suspend fun getOrderById(orderId: String): OrderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderEntity)

    @Query("UPDATE orders SET orderStatus = :status WHERE id = :orderId")
    suspend fun updateOrderStatus(orderId: String, status: String)

    @Query("UPDATE orders SET driverName = :driverName, driverPhone = :driverPhone, orderStatus = :status WHERE id = :orderId")
    suspend fun assignDriverToOrder(orderId: String, driverName: String, driverPhone: String, status: String)

    @Query("UPDATE orders SET paymentStatus = :paymentStatus, orderStatus = :orderStatus WHERE id = :orderId")
    suspend fun updateOrderPaymentAndStatus(orderId: String, paymentStatus: String, orderStatus: String)

    @Query("UPDATE businesses SET commissionRate = :commissionRate WHERE id = :businessId")
    suspend fun updateBusinessCommission(businessId: String, commissionRate: Double)

    @Query("UPDATE businesses SET isVerified = :isVerified WHERE id = :businessId")
    suspend fun updateBusinessVerification(businessId: String, isVerified: Boolean)

    // Saved Addresses
    @Query("SELECT * FROM saved_addresses")
    fun getSavedAddresses(): Flow<List<AddressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAddress(address: AddressEntity)

    // Reviews
    @Query("SELECT * FROM reviews WHERE businessId = :businessId ORDER BY createdAtTimestamp DESC")
    fun getReviewsForBusiness(businessId: String): Flow<List<ReviewEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReview(review: ReviewEntity)

    // Support Tickets
    @Query("SELECT * FROM support_tickets ORDER BY createdAtTimestamp DESC")
    fun getAllSupportTickets(): Flow<List<SupportTicketEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSupportTicket(ticket: SupportTicketEntity)

    @Query("UPDATE support_tickets SET status = :status WHERE id = :ticketId")
    suspend fun updateTicketStatus(ticketId: String, status: String)
}
