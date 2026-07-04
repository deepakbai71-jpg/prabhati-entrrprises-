package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class B2BRepository(private val dao: B2BDao) {

    // --- Products ---
    val allProducts: Flow<List<Product>> = dao.getAllProductsFlow()

    suspend fun getProductById(id: Int): Product? = dao.getProductById(id)
    
    suspend fun getProductByCode(code: String): Product? = dao.getProductByCode(code)

    suspend fun insertProduct(product: Product): Long = dao.insertProduct(product)

    suspend fun updateProduct(product: Product) = dao.updateProduct(product)

    suspend fun deleteProduct(product: Product) {
        dao.deletePricesForProduct(product.id)
        dao.deleteProduct(product)
    }

    // --- Dealers ---
    val allDealers: Flow<List<Dealer>> = dao.getAllDealersFlow()

    suspend fun getDealerById(id: Int): Dealer? = dao.getDealerById(id)

    suspend fun getDealerByMobile(mobile: String): Dealer? = dao.getDealerByMobile(mobile)

    suspend fun getDealerByCode(code: String): Dealer? = dao.getDealerByCode(code)

    suspend fun insertDealer(dealer: Dealer): Long = dao.insertDealer(dealer)

    suspend fun updateDealer(dealer: Dealer) = dao.updateDealer(dealer)

    suspend fun deleteDealer(dealer: Dealer) = dao.deleteDealer(dealer)

    // --- Dealer Specific Prices ---
    suspend fun getDealerSpecificPrice(dealerId: Int, productId: Int): Double? {
        return dao.getSpecificPrice(dealerId, productId)
    }

    suspend fun getPricesForDealer(dealerId: Int): List<DealerSpecificPrice> {
        return dao.getPricesForDealer(dealerId)
    }

    suspend fun saveDealerSpecificPrice(dealerId: Int, productId: Int, customPrice: Double) {
        if (customPrice <= 0.0) {
            dao.deleteSpecificPrice(dealerId, productId)
        } else {
            dao.insertSpecificPrice(DealerSpecificPrice(dealerId = dealerId, productId = productId, customPrice = customPrice))
        }
    }

    // --- Orders ---
    val allOrders: Flow<List<B2BOrder>> = dao.getAllOrdersFlow()

    fun getOrdersForDealer(dealerId: Int): Flow<List<B2BOrder>> = dao.getOrdersForDealerFlow(dealerId)

    suspend fun getOrderById(id: Int): B2BOrder? = dao.getOrderById(id)

    suspend fun placeOrder(
        dealerId: Int,
        dealerName: String,
        dealerCity: String,
        totalAmount: Double,
        creditLimitAtOrder: Double,
        outstandingAtOrder: Double,
        items: List<B2BOrderItem>
    ): Long {
        val newOrder = B2BOrder(
            dealerId = dealerId,
            dealerName = dealerName,
            dealerCity = dealerCity,
            status = "Pending",
            totalAmount = totalAmount,
            creditLimitAtOrder = creditLimitAtOrder,
            outstandingAtOrder = outstandingAtOrder
        )
        val orderId = dao.insertOrder(newOrder).toInt()
        
        // Insert items
        items.forEach { item ->
            dao.insertOrderItem(item.copy(orderId = orderId))
            // Update stock quantity
            val product = dao.getProductById(item.productId)
            if (product != null) {
                val newStock = (product.stockQuantity - item.quantity).coerceAtLeast(0)
                dao.updateProduct(product.copy(stockQuantity = newStock))
            }
        }

        // Send Notification to Admin
        dao.insertNotification(
            B2BNotification(
                dealerId = -1, // Admin notification
                title = "New Order Received",
                message = "Order #$orderId of ₹${String.format("%.2f", totalAmount)} placed by $dealerName ($dealerCity)."
            )
        )

        return orderId.toLong()
    }

    suspend fun updateOrderStatus(orderId: Int, status: String, rejectionReason: String? = null) {
        val order = dao.getOrderById(orderId) ?: return
        var updatedOrder = order.copy(status = status, rejectionReason = rejectionReason)
        
        // If accepted and we generate invoice
        if (status == "Accepted" && order.invoiceNo == null) {
            val nextInvoiceNum = "GST-${System.currentTimeMillis().toString().takeLast(5)}"
            updatedOrder = updatedOrder.copy(invoiceNo = nextInvoiceNum, invoiceDate = System.currentTimeMillis())
            
            // Add invoice to dealer's outstanding balance
            val dealer = dao.getDealerById(order.dealerId)
            if (dealer != null) {
                val newBalance = dealer.outstandingBalance + order.totalAmount
                dao.updateDealer(dealer.copy(outstandingBalance = newBalance))
            }
        }

        dao.updateOrder(updatedOrder)

        // Send Notification to Dealer
        val notificationTitle = when (status) {
            "Accepted" -> "Order Accepted & Invoice Ready"
            "Processing" -> "Order Under Processing"
            "Dispatched" -> "Order Dispatched"
            "Delivered" -> "Order Delivered"
            "Rejected" -> "Order Rejected"
            else -> "Order Status Updated"
        }

        val notificationMsg = when (status) {
            "Accepted" -> "Your Order #$orderId has been accepted! GST Invoice ${updatedOrder.invoiceNo} has been generated."
            "Dispatched" -> "Great news! Order #$orderId has been dispatched for delivery."
            "Delivered" -> "Order #$orderId has been successfully delivered. Thank you for choosing Prabhati Enterprises!"
            "Rejected" -> "Order #$orderId was rejected. Reason: ${rejectionReason ?: "N/A"}"
            else -> "The status of your Order #$orderId is now: $status."
        }

        dao.insertNotification(
            B2BNotification(
                dealerId = order.dealerId,
                title = notificationTitle,
                message = notificationMsg
            )
        )
    }

    suspend fun getOrderItems(orderId: Int): List<B2BOrderItem> = dao.getItemsForOrder(orderId)

    // --- Notifications ---
    fun getNotificationsForDealer(dealerId: Int): Flow<List<B2BNotification>> = dao.getNotificationsForDealerFlow(dealerId)

    fun getNotificationsForAdmin(): Flow<List<B2BNotification>> = dao.getNotificationsForAdminFlow()

    suspend fun insertNotification(notification: B2BNotification) = dao.insertNotification(notification)

    suspend fun markNotificationAsRead(id: Int) = dao.markNotificationAsRead(id)


    // --- Seeding Data ---
    suspend fun prepopulateDatabase() {
        val existingProducts = dao.getAllProductsFlow().firstOrNull() ?: emptyList()
        if (existingProducts.isNotEmpty()) {
            return // Database already populated
        }

        // Seed products
        val seedProducts = listOf(
            Product(
                name = "Asian Paints Royale Luxury Emulsion (White)",
                brand = "Asian Paints",
                category = "Paints",
                productCode = "AP-ROY-20L",
                description = "High washability, eco-friendly interior paint offering luxurious soft sheen finish. Excellent stain resistance.",
                unit = "Bucket (20L)",
                mrp = 7800.0,
                defaultDealerPrice = 6200.0,
                stockQuantity = 55,
                imageName = "paint_royale",
                isFavorite = true,
                isFrequentlyOrdered = true
            ),
            Product(
                name = "Berger Easy Clean Emulsion (White)",
                brand = "Berger",
                category = "Paints",
                productCode = "BP-EC-10L",
                description = "Cross-linking polymers ensure stains wipe away easily without losing color vibrancy. Ideal for households with children.",
                unit = "Bucket (10L)",
                mrp = 4100.0,
                defaultDealerPrice = 3250.0,
                stockQuantity = 40,
                imageName = "paint_easyclean",
                isFavorite = false,
                isFrequentlyOrdered = true
            ),
            Product(
                name = "Dulux Velvet Touch Pearl Glo",
                brand = "Dulux",
                category = "Paints",
                productCode = "DP-VT-1L",
                description = "Ultra-premium interior wall paint featuring exquisite smooth pearl finish. Excellent coverage and coverage rates.",
                unit = "Can (1L)",
                mrp = 650.0,
                defaultDealerPrice = 510.0,
                stockQuantity = 115,
                imageName = "paint_velvet",
                isFavorite = true,
                isFrequentlyOrdered = false
            ),
            Product(
                name = "Abro Spray Paint (Glossy Black)",
                brand = "Abro",
                category = "Spray Paints",
                productCode = "AB-SP-GB",
                description = "Fast drying acrylic spray paint for indoor/outdoor use. Provides tough, professional, weather-resistant finish.",
                unit = "Can (400ml)",
                mrp = 250.0,
                defaultDealerPrice = 175.0,
                stockQuantity = 220,
                imageName = "spray_black",
                isFavorite = false,
                isFrequentlyOrdered = true
            ),
            Product(
                name = "Bosny Metallic Spray (Gold)",
                brand = "Bosny",
                category = "Metallic Colors",
                productCode = "BO-SP-GD",
                description = "Premium metallic spray finish for wood, metals, plastics. High reflection and authentic bright golden tone.",
                unit = "Can (400ml)",
                mrp = 320.0,
                defaultDealerPrice = 220.0,
                stockQuantity = 135,
                imageName = "spray_gold",
                isFavorite = true,
                isFrequentlyOrdered = false
            ),
            Product(
                name = "Godrej Mortise Door Lock Set",
                brand = "Godrej",
                category = "Door Fittings",
                productCode = "GD-ML-BR",
                description = "Elegant double-acting mortise lockset with solid brass finish, high-security 6-pin cylinder and 3 keys.",
                unit = "Set",
                mrp = 2450.0,
                defaultDealerPrice = 1850.0,
                stockQuantity = 38,
                imageName = "lock_brass",
                isFavorite = true,
                isFrequentlyOrdered = true
            ),
            Product(
                name = "Stainless Steel Butt Hinges (4\" x 3\")",
                brand = "Sleek",
                category = "Door Fittings",
                productCode = "SL-BH-43",
                description = "High-grade SS 304 hinges with anti-friction bearings for quiet, frictionless door movement. Pack of 10 pairs.",
                unit = "Pack of 10 Pairs",
                mrp = 850.0,
                defaultDealerPrice = 580.0,
                stockQuantity = 95,
                imageName = "hinge_ss",
                isFavorite = false,
                isFrequentlyOrdered = true
            ),
            Product(
                name = "Hardwyn Hydraulic Door Closer",
                brand = "Hardwyn",
                category = "Door Fittings",
                productCode = "HW-DC-HD",
                description = "Adjustable closing and latching speed closer. Perfect for heavy B2B entrance doors up to 80kg.",
                unit = "Piece",
                mrp = 1800.0,
                defaultDealerPrice = 1250.0,
                stockQuantity = 24,
                imageName = "door_closer",
                isFavorite = false,
                isFrequentlyOrdered = false
            ),
            Product(
                name = "Bosch GSB 500 RE Impact Drill Kit",
                brand = "Bosch",
                category = "Power Tools",
                productCode = "BO-ID-500",
                description = "Complete power tool kit including 500W impact hammer drill, masonry drill bits, screwdriving bits, and carry case.",
                unit = "Kit",
                mrp = 4950.0,
                defaultDealerPrice = 3600.0,
                stockQuantity = 18,
                imageName = "tool_drill",
                isFavorite = true,
                isFrequentlyOrdered = true
            ),
            Product(
                name = "Makita 4-Inch Angle Grinder",
                brand = "Makita",
                category = "Power Tools",
                productCode = "MA-AG-4",
                description = "High performance 850W angle grinder with tool-free wheel guard and spindle lock for quick accessory replacement.",
                unit = "Piece",
                mrp = 3500.0,
                defaultDealerPrice = 2650.0,
                stockQuantity = 22,
                imageName = "tool_grinder",
                isFavorite = false,
                isFrequentlyOrdered = false
            ),
            Product(
                name = "Waterproof Sandpaper Sheet Grit 120",
                brand = "Prabhati Premium",
                category = "Sandpaper",
                productCode = "PE-SP-120",
                description = "Professional silicon carbide abrasive sandpaper. Ideal for wet sanding of fillers, primer, varnish, and metals.",
                unit = "Pack of 50 Sheets",
                mrp = 600.0,
                defaultDealerPrice = 380.0,
                stockQuantity = 280,
                imageName = "sandpaper",
                isFavorite = true,
                isFrequentlyOrdered = true
            ),
            Product(
                name = "Mineral Turpentine Oil (MTO)",
                brand = "Prabhati Pure",
                category = "MTO Oil",
                productCode = "PE-MTO-5L",
                description = "Highly filtered mineral solvent for thinning oil-based paints, varnishes, cleaning brushes and paint splatters.",
                unit = "Can (5 Litre)",
                mrp = 750.0,
                defaultDealerPrice = 520.0,
                stockQuantity = 85,
                imageName = "mto_can",
                isFavorite = false,
                isFrequentlyOrdered = true
            )
        )

        seedProducts.forEach { dao.insertProduct(it) }

        // Seed dealers
        val seedDealers = listOf(
            Dealer(
                name = "Mahalaxmi Paint House",
                mobile = "9876543210",
                passwordHash = "dealer123",
                city = "Mumbai",
                outstandingBalance = 35400.0,
                creditLimit = 150000.0,
                dealerCode = "DLR-101"
            ),
            Dealer(
                name = "Krishna Hardware & Paints",
                mobile = "9876543211",
                passwordHash = "dealer123",
                city = "Pune",
                outstandingBalance = 12500.0,
                creditLimit = 200000.0,
                dealerCode = "DLR-102"
            ),
            Dealer(
                name = "Pioneer BuildTech Mart",
                mobile = "9876543212",
                passwordHash = "dealer123",
                city = "Nashik",
                outstandingBalance = 84000.0,
                creditLimit = 300000.0,
                dealerCode = "DLR-103"
            )
        )

        seedDealers.forEach { dao.insertDealer(it) }

        // Seed some specific dealer pricing for some products to demonstrate the feature!
        // Mahalaxmi Paint House gets Bosch drill kit for ₹3450 instead of ₹3600 default
        dao.insertSpecificPrice(DealerSpecificPrice(dealerId = 1, productId = 9, customPrice = 3450.0))
        // Mahalaxmi Paint House gets Asian Paints bucket for ₹6000 instead of ₹6200 default
        dao.insertSpecificPrice(DealerSpecificPrice(dealerId = 1, productId = 1, customPrice = 6000.0))
        
        // Krishna Hardware gets Sleek Hinges for ₹550 instead of ₹580 default
        dao.insertSpecificPrice(DealerSpecificPrice(dealerId = 2, productId = 7, customPrice = 550.0))

        // Seed initial general notification
        dao.insertNotification(
            B2BNotification(
                dealerId = -2, // All dealers
                title = "Welcome to Prabhati Enterprises!",
                message = "Explore our wide range of premium paints, hardware, door fittings and power tools. Place your orders directly from the app and track status in real-time!"
            )
        )
    }
}
