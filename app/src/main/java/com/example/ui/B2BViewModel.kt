package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class B2BViewModel(
    application: Application,
    private val repository: B2BRepository
) : AndroidViewModel(application) {

    // --- Authentication State ---
    private val _currentDealer = MutableStateFlow<Dealer?>(null)
    val currentDealer: StateFlow<Dealer?> = _currentDealer.asStateFlow()

    private val _isAdminLoggedIn = MutableStateFlow(false)
    val isAdminLoggedIn: StateFlow<Boolean> = _isAdminLoggedIn.asStateFlow()

    // --- Core Database Flows ---
    val allProducts: StateFlow<List<Product>> = repository.allProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allDealers: StateFlow<List<Dealer>> = repository.allDealers
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allOrders: StateFlow<List<B2BOrder>> = repository.allOrders
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // --- Navigation & UI State ---
    private val _activeScreen = MutableStateFlow("login")
    val activeScreen: StateFlow<String> = _activeScreen.asStateFlow()

    private val _selectedCategory = MutableStateFlow<String?>(null)
    val selectedCategory: StateFlow<String?> = _selectedCategory.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedProduct = MutableStateFlow<Product?>(null)
    val selectedProduct: StateFlow<Product?> = _selectedProduct.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    // Favorites
    private val _favoriteIds = MutableStateFlow<Set<Int>>(emptySet())
    val favoriteIds: StateFlow<Set<Int>> = _favoriteIds.asStateFlow()

    // --- Dealer Specific Pricing Cache ---
    private val _dealerPrices = MutableStateFlow<Map<Int, Double>>(emptyMap()) // ProductId -> CustomPrice
    val dealerPrices: StateFlow<Map<Int, Double>> = _dealerPrices.asStateFlow()

    // --- Cart State ---
    private val _cart = MutableStateFlow<Map<Product, Int>>(emptyMap())
    val cart: StateFlow<Map<Product, Int>> = _cart.asStateFlow()

    // --- Notifications ---
    val dealerNotifications: StateFlow<List<B2BNotification>> = _currentDealer
        .flatMapLatest { dealer ->
            if (dealer != null) {
                repository.getNotificationsForDealer(dealer.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val adminNotifications: StateFlow<List<B2BNotification>> = repository.getNotificationsForAdmin()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Filtered orders for dealer
    val dealerOrders: StateFlow<List<B2BOrder>> = _currentDealer
        .flatMapLatest { dealer ->
            if (dealer != null) {
                repository.getOrdersForDealer(dealer.id)
            } else {
                flowOf(emptyList())
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            // Seed database on startup
            repository.prepopulateDatabase()
            // Set initial favorites from seeded products
            val seededFavs = repository.allProducts.firstOrNull()
                ?.filter { it.isFavorite }
                ?.map { it.id }
                ?.toSet() ?: emptySet()
            _favoriteIds.value = seededFavs
        }
    }

    // --- Auth Actions ---
    fun loginAsDealer(mobile: String, passwordOrOtp: String) {
        viewModelScope.launch {
            val dealer = repository.getDealerByMobile(mobile)
            if (dealer != null && (dealer.passwordHash == passwordOrOtp || passwordOrOtp == "123456")) {
                _currentDealer.value = dealer
                _isAdminLoggedIn.value = false
                _toastMessage.value = "Welcome back, ${dealer.name}!"
                _activeScreen.value = "dealer_dashboard"
                clearCart()
                loadDealerPrices(dealer.id)
            } else {
                _toastMessage.value = "Invalid mobile number or password."
            }
        }
    }

    fun loginAsAdmin(password: String) {
        if (password == "admin") {
            _isAdminLoggedIn.value = true
            _currentDealer.value = null
            _toastMessage.value = "Welcome Admin!"
            _activeScreen.value = "admin_dashboard"
            clearCart()
        } else {
            _toastMessage.value = "Invalid Admin Credentials."
        }
    }

    fun logout() {
        _currentDealer.value = null
        _isAdminLoggedIn.value = false
        clearCart()
        _toastMessage.value = "Logged out successfully."
        _activeScreen.value = "login"
    }

    // --- Dealer Prices ---
    private suspend fun loadDealerPrices(dealerId: Int) {
        val specific = repository.getPricesForDealer(dealerId)
        val priceMap = specific.associate { it.productId to it.customPrice }
        _dealerPrices.value = priceMap
    }

    fun getEffectivePrice(product: Product): Double {
        return _dealerPrices.value[product.id] ?: product.defaultDealerPrice
    }

    // --- Cart Actions ---
    fun addToCart(product: Product, quantity: Int) {
        val currentMap = _cart.value.toMutableMap()
        val currentQty = currentMap[product] ?: 0
        val newQty = (currentQty + quantity).coerceAtMost(product.stockQuantity)
        
        if (newQty <= 0) {
            currentMap.remove(product)
        } else {
            currentMap[product] = newQty
        }
        _cart.value = currentMap
        _toastMessage.value = "${product.name} added to cart."
    }

    fun updateCartQuantity(product: Product, quantity: Int) {
        val currentMap = _cart.value.toMutableMap()
        if (quantity <= 0) {
            currentMap.remove(product)
        } else {
            currentMap[product] = quantity.coerceAtMost(product.stockQuantity)
        }
        _cart.value = currentMap
    }

    fun removeFromCart(product: Product) {
        val currentMap = _cart.value.toMutableMap()
        currentMap.remove(product)
        _cart.value = currentMap
    }

    fun clearCart() {
        _cart.value = emptyMap()
    }

    fun getCartTotal(): Double {
        return _cart.value.entries.sumOf { (product, qty) ->
            getEffectivePrice(product) * qty
        }
    }

    // --- Order Actions ---
    fun placeOrder() {
        val dealer = _currentDealer.value ?: return
        val itemsInCart = _cart.value
        if (itemsInCart.isEmpty()) {
            _toastMessage.value = "Cart is empty!"
            return
        }

        val totalAmount = getCartTotal()
        
        // Validation: Outstanding + New Order Total must be within Credit Limit!
        val hypotheticalOutstanding = dealer.outstandingBalance + totalAmount
        if (hypotheticalOutstanding > dealer.creditLimit) {
            _toastMessage.value = "Order limit exceeded! Outstanding + New Order (₹${String.format("%.2f", hypotheticalOutstanding)}) exceeds your Credit Limit (₹${String.format("%.2f", dealer.creditLimit)})."
            return
        }

        viewModelScope.launch {
            val orderItems = itemsInCart.map { (product, qty) ->
                B2BOrderItem(
                    orderId = 0, // Will be replaced by inserted order ID
                    productId = product.id,
                    productName = product.name,
                    brand = product.brand,
                    quantity = qty,
                    priceAtOrder = getEffectivePrice(product),
                    unit = product.unit
                )
            }

            val orderId = repository.placeOrder(
                dealerId = dealer.id,
                dealerName = dealer.name,
                dealerCity = dealer.city,
                totalAmount = totalAmount,
                creditLimitAtOrder = dealer.creditLimit,
                outstandingAtOrder = dealer.outstandingBalance,
                items = orderItems
            )

            if (orderId > 0) {
                // Refresh current dealer info since placing order doesn't immediately change balance (it changes on accept),
                // but let's notify they successfully sent it.
                _toastMessage.value = "Order #$orderId placed successfully!"
                clearCart()
                _activeScreen.value = "order_history"
            } else {
                _toastMessage.value = "Failed to place order. Try again."
            }
        }
    }

    suspend fun getOrderItems(orderId: Int): List<B2BOrderItem> {
        return repository.getOrderItems(orderId)
    }

    fun reorder(orderId: Int) {
        viewModelScope.launch {
            val items = repository.getOrderItems(orderId)
            val currentProducts = repository.allProducts.firstOrNull() ?: emptyList()
            var addedCount = 0

            val newCart = _cart.value.toMutableMap()
            items.forEach { item ->
                val match = currentProducts.find { it.id == item.productId }
                if (match != null && match.stockQuantity > 0) {
                    val targetQty = item.quantity.coerceAtMost(match.stockQuantity)
                    newCart[match] = targetQty
                    addedCount++
                }
            }

            _cart.value = newCart
            if (addedCount > 0) {
                _toastMessage.value = "$addedCount items added to your cart from Order #$orderId."
                _activeScreen.value = "cart"
            } else {
                _toastMessage.value = "Could not reorder. Items are out of stock."
            }
        }
    }

    // --- Admin Operations ---
    fun updateOrderStatus(orderId: Int, status: String, rejectionReason: String? = null) {
        viewModelScope.launch {
            repository.updateOrderStatus(orderId, status, rejectionReason)
            _toastMessage.value = "Order #$orderId status updated to $status."
            
            // If we are logged in as dealer, and we updated ourselves (simulate real-time), update balance
            val currentD = _currentDealer.value
            if (currentD != null) {
                val updatedD = repository.getDealerById(currentD.id)
                if (updatedD != null) {
                    _currentDealer.value = updatedD
                }
            }
        }
    }

    fun addProduct(product: Product) {
        viewModelScope.launch {
            repository.insertProduct(product)
            _toastMessage.value = "${product.name} added successfully."
        }
    }

    fun updateProduct(product: Product) {
        viewModelScope.launch {
            repository.updateProduct(product)
            _toastMessage.value = "${product.name} updated successfully."
        }
    }

    fun deleteProduct(product: Product) {
        viewModelScope.launch {
            repository.deleteProduct(product)
            _toastMessage.value = "${product.name} deleted successfully."
        }
    }

    fun addDealer(dealer: Dealer) {
        viewModelScope.launch {
            repository.insertDealer(dealer)
            _toastMessage.value = "${dealer.name} added successfully."
        }
    }

    fun updateDealer(dealer: Dealer) {
        viewModelScope.launch {
            repository.updateDealer(dealer)
            _toastMessage.value = "${dealer.name} updated successfully."
            
            // Sync with current dealer view if edited
            if (_currentDealer.value?.id == dealer.id) {
                _currentDealer.value = dealer
            }
        }
    }

    fun setDealerPrice(dealerId: Int, productId: Int, customPrice: Double) {
        viewModelScope.launch {
            repository.saveDealerSpecificPrice(dealerId, productId, customPrice)
            _toastMessage.value = "Dealer-specific price updated successfully."
            
            // Sync current dealer price cache if logged in
            val currentD = _currentDealer.value
            if (currentD != null && currentD.id == dealerId) {
                loadDealerPrices(dealerId)
            }
        }
    }

    // --- Navigation Utilities ---
    fun navigateTo(screen: String) {
        _activeScreen.value = screen
    }

    fun selectProduct(product: Product) {
        _selectedProduct.value = product
        _activeScreen.value = "product_detail"
    }

    fun toggleCategory(category: String) {
        if (_selectedCategory.value == category) {
            _selectedCategory.value = null
        } else {
            _selectedCategory.value = category
        }
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleFavorite(productId: Int) {
        val currentFavs = _favoriteIds.value.toMutableSet()
        if (currentFavs.contains(productId)) {
            currentFavs.remove(productId)
        } else {
            currentFavs.add(productId)
        }
        _favoriteIds.value = currentFavs
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun markNotificationAsRead(id: Int) {
        viewModelScope.launch {
            repository.markNotificationAsRead(id)
        }
    }

    // Barcode Scanner Mock Action
    fun scanAndProcessBarcode(scannedCode: String): Boolean {
        val prod = allProducts.value.find { it.productCode.equals(scannedCode, ignoreCase = true) }
        if (prod != null) {
            selectProduct(prod)
            _toastMessage.value = "Product found! ${prod.name}"
            return true
        } else {
            _toastMessage.value = "No product found with code: $scannedCode"
            return false
        }
    }
}

class B2BViewModelFactory(
    private val application: Application,
    private val repository: B2BRepository
) : ViewModelProvider.Factory {
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(B2BViewModel::class.java)) {
            @Suppress("UNCHECKED_CAST")
            return B2BViewModel(application, repository) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
