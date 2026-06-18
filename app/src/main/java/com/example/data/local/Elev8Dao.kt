package com.example.data.local

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface Elev8Dao {
    // --- Cart ---
    @Query("SELECT * FROM cart_items")
    fun getCartItems(): Flow<List<CartItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCartItem(item: CartItem)

    @Update
    suspend fun updateCartItem(item: CartItem)

    @Delete
    suspend fun deleteCartItem(item: CartItem)

    @Query("DELETE FROM cart_items")
    suspend fun clearCart()

    // --- Wishlist ---
    @Query("SELECT * FROM wishlist_items")
    fun getWishlistItems(): Flow<List<WishlistItem>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWishlistItem(item: WishlistItem)

    @Delete
    suspend fun deleteWishlistItem(item: WishlistItem)

    @Query("SELECT EXISTS(SELECT 1 FROM wishlist_items WHERE productId = :productId)")
    fun isWishlisted(productId: String): Flow<Boolean>

    // --- Addresses ---
    @Query("SELECT * FROM saved_addresses")
    fun getAddresses(): Flow<List<SavedAddress>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAddress(address: SavedAddress)

    @Query("UPDATE saved_addresses SET isDefault = 0")
    suspend fun resetDefaultAddresses()

    @Transaction
    suspend fun setDefaultAddressTx(address: SavedAddress) {
        if (address.isDefault) {
            resetDefaultAddresses()
        }
        insertAddress(address)
    }

    @Delete
    suspend fun deleteAddress(address: SavedAddress)

    // --- Orders ---
    @Query("SELECT * FROM order_history ORDER BY timestamp DESC")
    fun getOrders(): Flow<List<OrderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: OrderEntity)

    @Query("UPDATE order_history SET status = :status, trackingStage = :stage WHERE orderId = :orderId")
    suspend fun updateOrderStatus(orderId: String, status: String, stage: Int)

    // --- Profile ---
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun getUserProfile(): Flow<UserProfile?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUserProfile(profile: UserProfile)

    @Query("UPDATE user_profile SET loyaltyPoints = loyaltyPoints + :points WHERE id = 1")
    suspend fun addLoyaltyPoints(points: Int)

    @Query("UPDATE user_profile SET loyaltyPoints = loyaltyPoints - :points WHERE id = 1")
    suspend fun deductLoyaltyPoints(points: Int)
}
