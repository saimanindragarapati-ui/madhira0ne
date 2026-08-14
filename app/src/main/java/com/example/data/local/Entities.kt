package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.model.*

@Entity(tableName = "businesses")
data class BusinessEntity(
    @PrimaryKey val id: String,
    val name: String,
    val tagline: String,
    val category: String,
    val cuisine: String,
    val address: String,
    val latitude: Double,
    val longitude: Double,
    val rating: Double,
    val reviewCount: Int,
    val basePrepTimeMinutes: Int,
    val deliveryRadiusKm: Double,
    val minOrderAmount: Double,
    val isVegOnly: Boolean,
    val isOpen: Boolean,
    val isVerified: Boolean,
    val bannerOffer: String,
    val priceForTwo: Int,
    val imageUrl: String,
    val commissionRate: Double = 0.10
) {
    fun toDomain(): Business {
        return Business(
            id = id,
            name = name,
            tagline = tagline,
            category = try { MarketCategory.valueOf(category) } catch (e: Exception) { MarketCategory.FOOD },
            cuisine = cuisine,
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

    companion object {
        fun fromDomain(b: Business): BusinessEntity {
            return BusinessEntity(
                id = b.id,
                name = b.name,
                tagline = b.tagline,
                category = b.category.name,
                cuisine = b.cuisine,
                address = b.address,
                latitude = b.latitude,
                longitude = b.longitude,
                rating = b.rating,
                reviewCount = b.reviewCount,
                basePrepTimeMinutes = b.basePrepTimeMinutes,
                deliveryRadiusKm = b.deliveryRadiusKm,
                minOrderAmount = b.minOrderAmount,
                isVegOnly = b.isVegOnly,
                isOpen = b.isOpen,
                isVerified = b.isVerified,
                bannerOffer = b.bannerOffer,
                priceForTwo = b.priceForTwo,
                imageUrl = b.imageUrl,
                commissionRate = b.commissionRate
            )
        }
    }
}

@Entity(tableName = "products")
data class ProductEntity(
    @PrimaryKey val id: String,
    val businessId: String,
    val name: String,
    val description: String,
    val category: String,
    val price: Double,
    val discountPrice: Double?,
    val isVeg: Boolean,
    val inStock: Boolean,
    val stockCount: Int,
    val prepTimeMinutes: Int,
    val imageUrl: String,
    val sku: String
) {
    fun toDomain(): Product {
        return Product(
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
            sku = sku
        )
    }

    companion object {
        fun fromDomain(p: Product): ProductEntity {
            return ProductEntity(
                id = p.id,
                businessId = p.businessId,
                name = p.name,
                description = p.description,
                category = p.category,
                price = p.price,
                discountPrice = p.discountPrice,
                isVeg = p.isVeg,
                inStock = p.inStock,
                stockCount = p.stockCount,
                prepTimeMinutes = p.prepTimeMinutes,
                imageUrl = p.imageUrl,
                sku = p.sku
            )
        }
    }
}

@Entity(tableName = "orders")
data class OrderEntity(
    @PrimaryKey val id: String,
    val customerName: String,
    val customerPhone: String,
    val businessId: String,
    val businessName: String,
    val businessAddress: String,
    val itemsSummary: String,
    val subtotal: Double,
    val discount: Double,
    val couponCode: String?,
    val deliveryFee: Double,
    val platformFee: Double,
    val tax: Double,
    val grandTotal: Double,
    val addressTitle: String,
    val addressFull: String,
    val paymentMethod: String,
    val paymentStatus: String,
    val orderStatus: String,
    val driverName: String?,
    val driverPhone: String?,
    val deliveryOtp: String,
    val placedAtTimestamp: Long,
    val estimatedMinutes: Int
)

@Entity(tableName = "saved_addresses")
data class AddressEntity(
    @PrimaryKey val id: String,
    val title: String,
    val fullAddress: String,
    val landmark: String,
    val latitude: Double,
    val longitude: Double,
    val isDefault: Boolean
)

@Entity(tableName = "reviews")
data class ReviewEntity(
    @PrimaryKey val id: String,
    val orderId: String,
    val businessId: String,
    val customerName: String,
    val rating: Int,
    val comment: String,
    val createdAtTimestamp: Long
)

@Entity(tableName = "support_tickets")
data class SupportTicketEntity(
    @PrimaryKey val id: String,
    val orderId: String?,
    val category: String,
    val subject: String,
    val messageText: String,
    val status: String,
    val createdAtTimestamp: Long
)
