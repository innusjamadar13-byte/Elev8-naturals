package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "cart_items")
data class CartItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val productId: String,
    val productName: String,
    val price: Double,
    val weight: String,
    val quantity: Int,
    val discountPercent: Int,
    val imageResName: String // Since we have dynamic images we can reference by name (e.g., img_gift_hamper)
)

@Entity(tableName = "wishlist_items")
data class WishlistItem(
    @PrimaryKey val productId: String,
    val productName: String,
    val price: Double,
    val category: String,
    val discountPercent: Int,
    val imageResName: String
)

@Entity(tableName = "saved_addresses")
data class SavedAddress(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val recipientName: String,
    val phoneNumber: String,
    val street: String,
    val city: String,
    val zipCode: String,
    val isDefault: Boolean = false
)

@Entity(tableName = "order_history")
data class OrderEntity(
    @PrimaryKey val orderId: String,
    val timestamp: Long,
    val status: String, // Ordered, Packed, Out for Delivery, Delivered
    val totalAmount: Double,
    val paymentMethod: String, // UPI, Credit Card, Net Banking, COD
    val itemsSummary: String, // JSON or descriptive string
    val trackingStage: Int // 1 to 4
)

@Entity(tableName = "user_profile")
data class UserProfile(
    @PrimaryKey val id: Int = 1, // Single profile row
    val name: String,
    val email: String,
    val phone: String,
    val loyaltyPoints: Int,
    val isReferralClaimed: Boolean = false
)
