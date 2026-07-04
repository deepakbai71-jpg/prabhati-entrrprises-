package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.B2BViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DealerDashboard(viewModel: B2BViewModel) {
    val currentDealer by viewModel.currentDealer.collectAsStateWithLifecycle()
    val activeScreen by viewModel.activeScreen.collectAsStateWithLifecycle()
    val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val selectedCategory by viewModel.selectedCategory.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val cart by viewModel.cart.collectAsStateWithLifecycle()
    val notifications by viewModel.dealerNotifications.collectAsStateWithLifecycle()

    // Local tab tracking inside Dealer portal: "catalog", "cart", "orders", "notifications"
    var dealerTab by remember { mutableStateOf("catalog") }

    // Synchronize to cart view if navigation changes from external screens
    LaunchedEffect(activeScreen) {
        if (activeScreen == "cart") {
            dealerTab = "cart"
        } else if (activeScreen == "order_history") {
            dealerTab = "orders"
        } else if (activeScreen == "dealer_dashboard") {
            dealerTab = "catalog"
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = currentDealer?.name ?: "Prabhati Enterprises",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${currentDealer?.city ?: ""} • Dealer Code: ${currentDealer?.dealerCode ?: ""}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.logout() }) {
                        Icon(
                            imageVector = Icons.Default.Logout,
                            contentDescription = "Log out",
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                )
            )
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = dealerTab == "catalog",
                    onClick = {
                        dealerTab = "catalog"
                        viewModel.navigateTo("dealer_dashboard")
                    },
                    icon = { Icon(if (dealerTab == "catalog") Icons.Filled.GridView else Icons.Outlined.GridView, contentDescription = "Catalog") },
                    label = { Text("Catalog") },
                    modifier = Modifier.testTag("nav_catalog")
                )
                NavigationBarItem(
                    selected = dealerTab == "cart",
                    onClick = {
                        dealerTab = "cart"
                        viewModel.navigateTo("cart")
                    },
                    icon = {
                        BadgedBox(
                            badge = {
                                if (cart.isNotEmpty()) {
                                    Badge { Text("${cart.values.sum()}") }
                                }
                            }
                        ) {
                            Icon(if (dealerTab == "cart") Icons.Filled.ShoppingCart else Icons.Outlined.ShoppingCart, contentDescription = "Cart")
                        }
                    },
                    label = { Text("Cart") },
                    modifier = Modifier.testTag("nav_cart")
                )
                NavigationBarItem(
                    selected = dealerTab == "orders",
                    onClick = {
                        dealerTab = "orders"
                        viewModel.navigateTo("order_history")
                    },
                    icon = { Icon(if (dealerTab == "orders") Icons.Filled.History else Icons.Outlined.History, contentDescription = "Orders") },
                    label = { Text("Orders") },
                    modifier = Modifier.testTag("nav_orders")
                )
                NavigationBarItem(
                    selected = dealerTab == "notifications",
                    onClick = { dealerTab = "notifications" },
                    icon = {
                        BadgedBox(
                            badge = {
                                val unreadCount = notifications.count { !it.isRead }
                                if (unreadCount > 0) {
                                    Badge { Text("$unreadCount") }
                                }
                            }
                        ) {
                            Icon(if (dealerTab == "notifications") Icons.Filled.Notifications else Icons.Outlined.Notifications, contentDescription = "Notifications")
                        }
                    },
                    label = { Text("Alerts") },
                    modifier = Modifier.testTag("nav_notifications")
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            when (dealerTab) {
                "catalog" -> CatalogTab(
                    viewModel = viewModel,
                    allProducts = allProducts,
                    searchQuery = searchQuery,
                    selectedCategory = selectedCategory,
                    favoriteIds = favoriteIds
                )
                "cart" -> CartScreen(viewModel)
                "orders" -> OrderHistoryScreen(viewModel)
                "notifications" -> NotificationsTab(viewModel, notifications)
            }
        }
    }
}

@Composable
fun CatalogTab(
    viewModel: B2BViewModel,
    allProducts: List<Product>,
    searchQuery: String,
    selectedCategory: String?,
    favoriteIds: Set<Int>
) {
    val currentDealer by viewModel.currentDealer.collectAsStateWithLifecycle()
    var filterFavoritesOnly by remember { mutableStateOf(false) }
    var filterFrequentlyOrderedOnly by remember { mutableStateOf(false) }

    // Categories list based on Prabhati Wholesale range
    val categories = listOf("Paints", "Spray Paints", "Metallic Colors", "Door Fittings", "Power Tools", "Sandpaper", "MTO Oil")

    // Filter products
    val filteredProducts = remember(allProducts, searchQuery, selectedCategory, favoriteIds, filterFavoritesOnly, filterFrequentlyOrderedOnly) {
        allProducts.filter { product ->
            val matchesSearch = product.name.contains(searchQuery, ignoreCase = true) ||
                    product.brand.contains(searchQuery, ignoreCase = true) ||
                    product.productCode.contains(searchQuery, ignoreCase = true)
            val matchesCategory = selectedCategory == null || product.category == selectedCategory
            val matchesFav = !filterFavoritesOnly || favoriteIds.contains(product.id)
            val matchesFreq = !filterFrequentlyOrderedOnly || product.isFrequentlyOrdered
            matchesSearch && matchesCategory && matchesFav && matchesFreq
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp)
    ) {
        // 1. Credit Limit Dashboard Widget
        item {
            currentDealer?.let {
                CreditStatusCard(
                    outstanding = it.outstandingBalance,
                    limit = it.creditLimit
                )
            }
        }

        // 2. Search and Scan Bar
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.updateSearchQuery(it) },
                    placeholder = { Text("Search Paint, Tools, Code...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = "Search") },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                Icon(Icons.Default.Clear, contentDescription = "Clear search")
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("product_search_input"),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors()
                )

                // Barcode Scanner trigger
                FilledIconButton(
                    onClick = { viewModel.navigateTo("barcode_scanner") },
                    modifier = Modifier
                        .size(50.dp)
                        .testTag("scanner_button"),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.QrCodeScanner,
                        contentDescription = "Scan Product QR / Barcode"
                    )
                }
            }
        }

        // 3. Quick Filter Tags (Favorites / Frequent)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = filterFavoritesOnly,
                    onClick = { filterFavoritesOnly = !filterFavoritesOnly },
                    label = { Text("Favorites") },
                    leadingIcon = {
                        Icon(
                            imageVector = if (filterFavoritesOnly) Icons.Filled.Star else Icons.Outlined.Star,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("favorites_chip")
                )
                FilterChip(
                    selected = filterFrequentlyOrderedOnly,
                    onClick = { filterFrequentlyOrderedOnly = !filterFrequentlyOrderedOnly },
                    label = { Text("Fast Selling") },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.TrendingUp,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    modifier = Modifier.testTag("frequent_chip")
                )
            }
        }

        // 4. Horizontal Categories
        item {
            Column(modifier = Modifier.padding(vertical = 8.dp)) {
                Text(
                    text = "Categories",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    item {
                        InputChip(
                            selected = selectedCategory == null,
                            onClick = { viewModel.toggleCategory("") }, // will null it in VM
                            label = { Text("All Products") },
                            modifier = Modifier.testTag("cat_all")
                        )
                    }
                    items(categories) { category ->
                        InputChip(
                            selected = selectedCategory == category,
                            onClick = { viewModel.toggleCategory(category) },
                            label = { Text(category) },
                            modifier = Modifier.testTag("cat_$category")
                        )
                    }
                }
            }
        }

        // 5. Products Section Title
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Product Catalog (${filteredProducts.size})",
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
        }

        // 6. Products Grid List
        if (filteredProducts.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(48.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Default.Inbox,
                            contentDescription = null,
                            modifier = Modifier.size(64.dp),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "No matching products found",
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(filteredProducts.chunked(2)) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    pair.forEach { product ->
                        ProductCard(
                            product = product,
                            effectivePrice = viewModel.getEffectivePrice(product),
                            isFav = favoriteIds.contains(product.id),
                            onFavToggle = { viewModel.toggleFavorite(product.id) },
                            onSelect = { viewModel.selectProduct(product) },
                            onAddToCart = { viewModel.addToCart(product, 1) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (pair.size == 1) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
fun CreditStatusCard(outstanding: Double, limit: Double) {
    val available = (limit - outstanding).coerceAtLeast(0.0)
    val usageRatio = (outstanding / limit).toFloat().coerceIn(0f, 1f)
    
    val statusColor = when {
        usageRatio > 0.85f -> MaterialTheme.colorScheme.error
        usageRatio > 0.6f -> Color(0xFFE65100) // Dark orange
        else -> MaterialTheme.colorScheme.primary
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Credit & Outstanding Dashboard",
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    imageVector = Icons.Default.AccountBalanceWallet,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            
            Spacer(modifier = Modifier.height(16.dp))

            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "OUTSTANDING BALANCE",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "₹${String.format("%,.2f", outstanding)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = statusColor
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "AVAILABLE CREDIT LIMIT",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "₹${String.format("%,.2f", available)}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LinearProgressIndicator(
                progress = { usageRatio },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = statusColor,
                trackColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.12f)
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Credit Limit: ₹${String.format("%,.0f", limit)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${String.format("%.1f", usageRatio * 100)}% Used",
                    style = MaterialTheme.typography.labelSmall,
                    color = statusColor,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun ProductCard(
    product: Product,
    effectivePrice: Double,
    isFav: Boolean,
    onFavToggle: () -> Unit,
    onSelect: () -> Unit,
    onAddToCart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isOutOfStock = product.stockQuantity <= 0

    Card(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onSelect() }
            .testTag("product_card_${product.id}"),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f),
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                            )
                        )
                    )
            ) {
                // Category Icon overlay
                Icon(
                    imageVector = getCategoryIcon(product.category),
                    contentDescription = null,
                    modifier = Modifier
                        .size(48.dp)
                        .align(Alignment.Center),
                    tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
                )

                // High-contrast Stock Chip
                Box(
                    modifier = Modifier
                        .padding(6.dp)
                        .background(
                            color = if (isOutOfStock) {
                                MaterialTheme.colorScheme.errorContainer
                            } else if (product.stockQuantity < 10) {
                                Color(0xFFFFECE0)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.8f)
                            },
                            shape = RoundedCornerShape(4.dp)
                        )
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .align(Alignment.TopStart)
                ) {
                    Text(
                        text = if (isOutOfStock) "No Stock" else if (product.stockQuantity < 10) "Low Stock (${product.stockQuantity})" else "Stock: ${product.stockQuantity}",
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isOutOfStock) {
                            MaterialTheme.colorScheme.onErrorContainer
                        } else if (product.stockQuantity < 10) {
                            Color(0xFFD84315)
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        }
                    )
                }

                // Favorite Star
                IconButton(
                    onClick = onFavToggle,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(2.dp)
                ) {
                    Icon(
                        imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.Star,
                        contentDescription = "Favorite product",
                        tint = if (isFav) Color(0xFFFFC107) else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }

                // Brand Badge bottom left
                Box(
                    modifier = Modifier
                        .padding(6.dp)
                        .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                        .align(Alignment.BottomStart)
                ) {
                    Text(
                        text = product.brand,
                        fontSize = 9.sp,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(modifier = Modifier.padding(10.dp)) {
                Text(
                    text = product.name,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Text(
                    text = "Code: ${product.productCode}",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = "₹${String.format("%.1f", effectivePrice)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            if (effectivePrice < product.defaultDealerPrice) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Default.Percent,
                                    contentDescription = "Special pricing active",
                                    tint = Color(0xFF2E7D32),
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        }
                        Text(
                            text = "MRP: ₹${String.format("%.0f", product.mrp)}",
                            fontSize = 9.sp,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }

                    FilledIconButton(
                        onClick = onAddToCart,
                        enabled = !isOutOfStock,
                        modifier = Modifier
                            .size(32.dp)
                            .testTag("add_to_cart_btn_${product.id}"),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Add,
                            contentDescription = "Add to cart",
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

fun getCategoryIcon(category: String): ImageVector {
    return when (category) {
        "Paints" -> Icons.Default.FormatPaint
        "Spray Paints" -> Icons.Default.Brush
        "Metallic Colors" -> Icons.Default.Palette
        "Door Fittings" -> Icons.Default.Hardware
        "Power Tools" -> Icons.Default.Build
        "Sandpaper" -> Icons.Default.GridOn
        "MTO Oil" -> Icons.Default.Science
        else -> Icons.Default.Category
    }
}

@Composable
fun NotificationsTab(viewModel: B2BViewModel, notifications: List<B2BNotification>) {
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f))
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    Icons.Default.Notifications,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Column {
                    Text(
                        "Enterprise Communication Center",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        "Direct dispatch logs, order approvals & price updates",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (notifications.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.Notifications,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text("No notifications received yet.", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(notifications) { notification ->
                    val isFCMWelcome = notification.title.contains("Welcome")
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewModel.markNotificationAsRead(notification.id) }
                            .testTag("notification_card_${notification.id}"),
                        colors = CardDefaults.cardColors(
                            containerColor = if (notification.isRead) {
                                MaterialTheme.colorScheme.surface
                            } else {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.15f)
                            }
                        ),
                        border = if (notification.isRead) null else {
                            androidx.compose.foundation.BorderStroke(
                                1.dp,
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.3f)
                            )
                        }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.Top,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(
                                        if (isFCMWelcome) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer,
                                        CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isFCMWelcome) Icons.Default.Celebration else Icons.Default.Info,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = if (isFCMWelcome) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = notification.title,
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    if (!notification.isRead) {
                                        Badge(modifier = Modifier.size(8.dp)) {}
                                    }
                                }

                                Spacer(modifier = Modifier.height(4.dp))

                                Text(
                                    text = notification.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Spacer(modifier = Modifier.height(6.dp))

                                val relativeTime = android.text.format.DateUtils.getRelativeTimeSpanString(
                                    notification.timestamp,
                                    System.currentTimeMillis(),
                                    android.text.format.DateUtils.MINUTE_IN_MILLIS
                                )
                                Text(
                                    text = relativeTime.toString(),
                                    fontSize = 10.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
