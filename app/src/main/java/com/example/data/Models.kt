package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "dealers")
data class Dealer(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val mobile: String,
    val passwordHash: String, // Plaintext or simple hash for demo/mock auth
    val city: String,
    val outstandingBalance: Double,
    val creditLimit: Double,
    val dealerCode: String
)

@Entity(tableName = "products")
data class Product(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val brand: String,
    val category: String,
    val productCode: String,
    val description: String,
    val unit: String,
    val mrp: Double,
    val defaultDealerPrice: Double,
    val stockQuantity: Int,
    val imageName: String,
    val isFavorite: Boolean = false,
    val isFrequentlyOrdered: Boolean = false
)

@Entity(tableName = "dealer_specific_prices")
data class DealerSpecificPrice(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dealerId: Int,
    val productId: Int,
    val customPrice: Double
)

@Entity(tableName = "orders")
data class B2BOrder(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dealerId: Int,
    val dealerName: String,
    val dealerCity: String,
    val orderDate: Long = System.currentTimeMillis(),
    val status: String, // "Pending", "Accepted", "Processing", "Dispatched", "Delivered"
    val totalAmount: Double,
    val creditLimitAtOrder: Double,
    val outstandingAtOrder: Double,
    val invoiceNo: String? = null,
    val invoiceDate: Long? = null,
    val rejectionReason: String? = null
)

@Entity(tableName = "order_items")
data class B2BOrderItem(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val orderId: Int,
    val productId: Int,
    val productName: String,
    val brand: String,
    val quantity: Int,
    val priceAtOrder: Double,
    val unit: String
)

@Entity(tableName = "notifications")
data class B2BNotification(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val dealerId: Int, // -1: Admin, -2: All Dealers, positive: specific dealer ID
    val title: String,
    val message: String,
    val timestamp: Long = System.currentTimeMillis(),
    val isRead: Boolean = false
)
