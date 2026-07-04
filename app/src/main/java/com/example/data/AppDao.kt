package com.example.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface B2BDao {

    // --- Products ---
    @Query("SELECT * FROM products ORDER BY name ASC")
    fun getAllProductsFlow(): Flow<List<Product>>

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getProductById(id: Int): Product?

    @Query("SELECT * FROM products WHERE productCode = :code")
    suspend fun getProductByCode(code: String): Product?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProduct(product: Product): Long

    @Update
    suspend fun updateProduct(product: Product)

    @Delete
    suspend fun deleteProduct(product: Product)

    // --- Dealers ---
    @Query("SELECT * FROM dealers ORDER BY name ASC")
    fun getAllDealersFlow(): Flow<List<Dealer>>

    @Query("SELECT * FROM dealers WHERE id = :id")
    suspend fun getDealerById(id: Int): Dealer?

    @Query("SELECT * FROM dealers WHERE mobile = :mobile")
    suspend fun getDealerByMobile(mobile: String): Dealer?

    @Query("SELECT * FROM dealers WHERE dealerCode = :code")
    suspend fun getDealerByCode(code: String): Dealer?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDealer(dealer: Dealer): Long

    @Update
    suspend fun updateDealer(dealer: Dealer)

    @Delete
    suspend fun deleteDealer(dealer: Dealer)

    // --- Dealer Specific Pricing ---
    @Query("SELECT customPrice FROM dealer_specific_prices WHERE dealerId = :dealerId AND productId = :productId LIMIT 1")
    suspend fun getSpecificPrice(dealerId: Int, productId: Int): Double?

    @Query("SELECT * FROM dealer_specific_prices WHERE dealerId = :dealerId")
    suspend fun getPricesForDealer(dealerId: Int): List<DealerSpecificPrice>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpecificPrice(price: DealerSpecificPrice)

    @Query("DELETE FROM dealer_specific_prices WHERE dealerId = :dealerId AND productId = :productId")
    suspend fun deleteSpecificPrice(dealerId: Int, productId: Int)

    @Query("DELETE FROM dealer_specific_prices WHERE productId = :productId")
    suspend fun deletePricesForProduct(productId: Int)

    // --- Orders ---
    @Query("SELECT * FROM orders ORDER BY orderDate DESC")
    fun getAllOrdersFlow(): Flow<List<B2BOrder>>

    @Query("SELECT * FROM orders WHERE dealerId = :dealerId ORDER BY orderDate DESC")
    fun getOrdersForDealerFlow(dealerId: Int): Flow<List<B2BOrder>>

    @Query("SELECT * FROM orders WHERE id = :id")
    suspend fun getOrderById(id: Int): B2BOrder?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrder(order: B2BOrder): Long

    @Update
    suspend fun updateOrder(order: B2BOrder)

    // --- Order Items ---
    @Query("SELECT * FROM order_items WHERE orderId = :orderId")
    suspend fun getItemsForOrder(orderId: Int): List<B2BOrderItem>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrderItem(item: B2BOrderItem)

    // --- Notifications ---
    @Query("SELECT * FROM notifications WHERE dealerId = :dealerId OR dealerId = -2 ORDER BY timestamp DESC")
    fun getNotificationsForDealerFlow(dealerId: Int): Flow<List<B2BNotification>>

    @Query("SELECT * FROM notifications WHERE dealerId = -1 ORDER BY timestamp DESC")
    fun getNotificationsForAdminFlow(): Flow<List<B2BNotification>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNotification(notification: B2BNotification)

    @Query("UPDATE notifications SET isRead = 1 WHERE id = :id")
    suspend fun markNotificationAsRead(id: Int)
}
