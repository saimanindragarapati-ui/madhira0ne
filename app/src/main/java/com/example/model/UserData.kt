package com.example.model

/**
 * UserData represents the platform's four-role user identity model
 * compatible with Firestore and Supabase authentication & user tables.
 */
data class UserData(
    val uid: String,
    val role: String = "CUSTOMER", // CUSTOMER, BUSINESS, DELIVERY, ADMIN
    val status: String = "ACTIVE", // ACTIVE, PENDING, SUSPENDED, BLOCKED
    val phoneNumber: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val businessId: String? = null,
    val vehicleNumber: String? = null,
    val fcmToken: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
) : java.io.Serializable {
    fun toRole(): Role {
        return when (role.uppercase()) {
            "BUSINESS", "BUSINESS_OWNER", "BUSINESS_STAFF", "MERCHANT" -> Role.BUSINESS
            "DELIVERY", "DELIVERY_PARTNER", "RIDER", "DRIVER" -> Role.DELIVERY
            "ADMIN", "SUPER_ADMIN", "OPERATIONS_ADMIN" -> Role.ADMIN
            else -> Role.CUSTOMER
        }
    }

    companion object {
        fun fromRole(
            uid: String,
            role: Role,
            phoneNumber: String,
            displayName: String = "",
            email: String = ""
        ): UserData {
            return UserData(
                uid = uid,
                role = role.name,
                status = "ACTIVE",
                phoneNumber = phoneNumber,
                displayName = displayName,
                email = email
            )
        }
    }
}
