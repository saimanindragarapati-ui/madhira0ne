package com.example.data.firestore

import android.util.Log
import com.example.data.auth.FirebaseAuthService
import com.example.model.*
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

/**
 * Service to interface with Cloud Firestore collections:
 * - businesses
 * - products
 * - services
 * - workers
 * - machinery
 * - orders
 * - bookings
 * - users
 */
class FirestoreMarketplaceService {
    companion object {
        private const val TAG = "FirestoreMarketplace"
        const val COLLECTION_BUSINESSES = "businesses"
        const val COLLECTION_PRODUCTS = "products"
        const val COLLECTION_SERVICES = "services"
        const val COLLECTION_WORKERS = "workers"
        const val COLLECTION_MACHINERY = "machinery"
        const val COLLECTION_ORDERS = "orders"
        const val COLLECTION_BOOKINGS = "bookings"
        const val COLLECTION_USERS = "users"
        const val COLLECTION_SUPPORT_TICKETS = "supportTickets"
    }

    private val firestore: FirebaseFirestore by lazy {
        val app = if (FirebaseApp.getApps(FirebaseApp.getInstance().applicationContext).isEmpty()) {
            FirebaseApp.getInstance()
        } else {
            FirebaseApp.getInstance()
        }
        FirebaseFirestore.getInstance(app)
    }

    // ==========================================
    // 1. BUSINESS LISTINGS (Food, Groceries, Medical, Shopping)
    // ==========================================

    fun observeBusinesses(categoryFilter: String? = null): Flow<List<FirestoreBusiness>> = callbackFlow {
        var query: Query = firestore.collection(COLLECTION_BUSINESSES)
            .whereEqualTo("verificationStatus", "APPROVED")

        if (!categoryFilter.isNullOrBlank() && categoryFilter != "ALL") {
            query = query.whereEqualTo("category", categoryFilter)
        }

        val listener = query.addSnapshotListener { snapshot, error ->
            if (error != null) {
                Log.e(TAG, "Failed to observe businesses: ${error.message}")
                trySend(emptyList())
                return@addSnapshotListener
            }
            val list = snapshot?.documents?.mapNotNull { doc ->
                doc.toObject(FirestoreBusiness::class.java)?.copy(id = doc.id)
            } ?: emptyList()
            trySend(list)
        }

        awaitClose { listener.remove() }
    }

    suspend fun createOrUpdateBusiness(business: FirestoreBusiness): Result<Unit> {
        return try {
            firestore.collection(COLLECTION_BUSINESSES)
                .document(business.id)
                .set(business, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error updating business: ${e.message}")
            Result.failure(e)
        }
    }

    // ==========================================
    // 2. PRODUCTS / MENU ITEMS
    // ==========================================

    fun observeProductsForBusiness(businessId: String): Flow<List<FirestoreProduct>> = callbackFlow {
        val listener = firestore.collection(COLLECTION_PRODUCTS)
            .whereEqualTo("businessId", businessId)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Failed to observe products: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(FirestoreProduct::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun createOrUpdateProduct(product: FirestoreProduct): Result<Unit> {
        return try {
            firestore.collection(COLLECTION_PRODUCTS)
                .document(product.id)
                .set(product, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error saving product: ${e.message}")
            Result.failure(e)
        }
    }

    // ==========================================
    // 3. ORDERS LIFECYCLE
    // ==========================================

    fun observeUserOrders(userId: String): Flow<List<FirestoreOrder>> = callbackFlow {
        val listener = firestore.collection(COLLECTION_ORDERS)
            .whereEqualTo("customerId", userId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Failed to observe user orders: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(FirestoreOrder::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun observeMerchantOrders(businessId: String): Flow<List<FirestoreOrder>> = callbackFlow {
        val listener = firestore.collection(COLLECTION_ORDERS)
            .whereEqualTo("businessId", businessId)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Failed to observe merchant orders: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(FirestoreOrder::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    fun observeDeliveryOrders(): Flow<List<FirestoreOrder>> = callbackFlow {
        val listener = firestore.collection(COLLECTION_ORDERS)
            .whereIn("orderStatus", listOf("ACCEPTED", "PREPARING", "READY_FOR_PICKUP", "PICKED_UP", "OUT_FOR_DELIVERY"))
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    Log.e(TAG, "Failed to observe delivery orders: ${error.message}")
                    trySend(emptyList())
                    return@addSnapshotListener
                }
                val list = snapshot?.documents?.mapNotNull { doc ->
                    doc.toObject(FirestoreOrder::class.java)?.copy(id = doc.id)
                } ?: emptyList()
                trySend(list)
            }
        awaitClose { listener.remove() }
    }

    suspend fun placeOrder(order: FirestoreOrder): Result<String> {
        return try {
            firestore.collection(COLLECTION_ORDERS)
                .document(order.id)
                .set(order)
                .await()
            Result.success(order.id)
        } catch (e: Exception) {
            Log.e(TAG, "Error placing order: ${e.message}")
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        orderId: String,
        newStatus: String,
        driverId: String? = null,
        driverName: String? = null,
        driverPhone: String? = null
    ): Result<Unit> {
        return try {
            val updates = mutableMapOf<String, Any>(
                "orderStatus" to newStatus,
                "updatedAt" to System.currentTimeMillis()
            )
            if (driverId != null) updates["driverId"] = driverId
            if (driverName != null) updates["driverName"] = driverName
            if (driverPhone != null) updates["driverPhone"] = driverPhone

            firestore.collection(COLLECTION_ORDERS)
                .document(orderId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error updating order status: ${e.message}")
            Result.failure(e)
        }
    }

    // ==========================================
    // 4. USER PROFILES & AUTH MAPPING
    // ==========================================

    suspend fun getUserProfile(userId: String): FirebaseUserProfile? {
        return try {
            val doc = firestore.collection(COLLECTION_USERS).document(userId).get().await()
            doc.toObject(FirebaseUserProfile::class.java)
        } catch (e: Exception) {
            Log.e(TAG, "Error fetching user profile: ${e.message}")
            null
        }
    }

    suspend fun saveUserProfile(profile: FirebaseUserProfile): Result<Unit> {
        return try {
            firestore.collection(COLLECTION_USERS)
                .document(profile.uid)
                .set(profile, SetOptions.merge())
                .await()
            Result.success(Unit)
        } catch (e: Exception) {
            Log.e(TAG, "Error saving user profile: ${e.message}")
            Result.failure(e)
        }
    }
}
