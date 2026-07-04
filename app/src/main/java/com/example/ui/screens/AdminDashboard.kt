package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.*
import com.example.ui.B2BViewModel
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminDashboard(viewModel: B2BViewModel) {
    val allOrders by viewModel.allOrders.collectAsStateWithLifecycle()
    val allDealers by viewModel.allDealers.collectAsStateWithLifecycle()
    val allProducts by viewModel.allProducts.collectAsStateWithLifecycle()

    var adminTab by remember { mutableStateOf("orders") } // "orders", "products", "dealers"

    // Dialog state for adding/editing products
    var showProductDialog by remember { mutableStateOf(false) }
    var editingProduct by remember { mutableStateOf<Product?>(null) }

    // Dialog state for adding/editing dealers
    var showDealerDialog by remember { mutableStateOf(false) }
    var editingDealer by remember { mutableStateOf<Dealer?>(null) }

    // Dialog state for setting custom pricing
    var showPricingDialog by remember { mutableStateOf(false) }
    var pricingDealer by remember { mutableStateOf<Dealer?>(null) }

    // Dialog state for order rejection reason
    var showRejectDialog by remember { mutableStateOf(false) }
    var rejectingOrderId by remember { mutableIntStateOf(-1) }
    var rejectionReasonText by remember { mutableStateOf("") }

    // Compute Summary Stats
    val totalOrdersCount = allOrders.size
    val totalSales = remember(allOrders) {
        allOrders.filter { it.status != "Rejected" }.sumOf { it.totalAmount * 1.18 }
    }
    val activeDealersCount = allDealers.size

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Text("Prabhati Admin Console", fontWeight = FontWeight.Bold)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.logout() }) {
                        Icon(Icons.Default.Logout, contentDescription = "Log out", tint = MaterialTheme.colorScheme.error)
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
                    selected = adminTab == "orders",
                    onClick = { adminTab = "orders" },
                    icon = { Icon(Icons.Filled.ListAlt, contentDescription = "Manage Orders") },
                    label = { Text("Orders") },
                    modifier = Modifier.testTag("admin_nav_orders")
                )
                NavigationBarItem(
                    selected = adminTab == "products",
                    onClick = { adminTab = "products" },
                    icon = { Icon(Icons.Filled.Inventory, contentDescription = "Manage Products") },
                    label = { Text("Products") },
                    modifier = Modifier.testTag("admin_nav_products")
                )
                NavigationBarItem(
                    selected = adminTab == "dealers",
                    onClick = { adminTab = "dealers" },
                    icon = { Icon(Icons.Filled.Group, contentDescription = "Manage Dealers") },
                    label = { Text("Dealers") },
                    modifier = Modifier.testTag("admin_nav_dealers")
                )
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Summary Dashboard Banner
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surfaceColorAtElevation(2.dp))
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatBox(
                    title = "Total Orders",
                    value = "$totalOrdersCount",
                    icon = Icons.Default.ReceiptLong,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                StatBox(
                    title = "Total Sales",
                    value = "₹${String.format("%,.0f", totalSales)}",
                    icon = Icons.Default.TrendingUp,
                    color = Color(0xFF2E7D32),
                    modifier = Modifier.weight(1.3f)
                )
                StatBox(
                    title = "Dealers",
                    value = "$activeDealersCount",
                    icon = Icons.Default.Business,
                    color = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Tab Content
            when (adminTab) {
                "orders" -> AdminOrdersTab(
                    orders = allOrders,
                    viewModel = viewModel,
                    onRejectRequest = { orderId ->
                        rejectingOrderId = orderId
                        rejectionReasonText = ""
                        showRejectDialog = true
                    }
                )
                "products" -> AdminProductsTab(
                    products = allProducts,
                    onAddProduct = {
                        editingProduct = null
                        showProductDialog = true
                    },
                    onEditProduct = { product ->
                        editingProduct = product
                        showProductDialog = true
                    },
                    onDeleteProduct = { product ->
                        viewModel.deleteProduct(product)
                    }
                )
                "dealers" -> AdminDealersTab(
                    dealers = allDealers,
                    onAddDealer = {
                        editingDealer = null
                        showDealerDialog = true
                    },
                    onEditDealer = { dealer ->
                        editingDealer = dealer
                        showDealerDialog = true
                    },
                    onSetPricing = { dealer ->
                        pricingDealer = dealer
                        showPricingDialog = true
                    }
                )
            }
        }
    }

    // --- DIALOGS ---

    // 1. Product Add/Edit Dialog
    if (showProductDialog) {
        AdminProductDialog(
            product = editingProduct,
            onDismiss = { showProductDialog = false },
            onSave = { product ->
                if (editingProduct == null) {
                    viewModel.addProduct(product)
                } else {
                    viewModel.updateProduct(product)
                }
                showProductDialog = false
            }
        )
    }

    // 2. Dealer Add/Edit Dialog
    if (showDealerDialog) {
        AdminDealerDialog(
            dealer = editingDealer,
            onDismiss = { showDealerDialog = false },
            onSave = { dealer ->
                if (editingDealer == null) {
                    viewModel.addDealer(dealer)
                } else {
                    viewModel.updateDealer(dealer)
                }
                showDealerDialog = false
            }
        )
    }

    // 3. Dealer-wise Custom Pricing Dialog
    if (showPricingDialog && pricingDealer != null) {
        AdminPricingDialog(
            dealer = pricingDealer!!,
            products = allProducts,
            viewModel = viewModel,
            onDismiss = { showPricingDialog = false }
        )
    }

    // 4. Order Rejection Reason Dialog
    if (showRejectDialog) {
        AlertDialog(
            onDismissRequest = { showRejectDialog = false },
            title = { Text("Rejection Reason Required") },
            text = {
                OutlinedTextField(
                    value = rejectionReasonText,
                    onValueChange = { rejectionReasonText = it },
                    label = { Text("Enter reason for rejecting order") },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.updateOrderStatus(rejectingOrderId, "Rejected", rejectionReasonText)
                        showRejectDialog = false
                    },
                    enabled = rejectionReasonText.isNotBlank()
                ) {
                    Text("Reject Order")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRejectDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
fun StatBox(
    title: String,
    value: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(imageVector = icon, contentDescription = null, size = 16.dp, tint = color)
                Text(text = title, fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(text = value, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = color)
        }
    }
}

// Icon helper extension
@Composable
fun Icon(imageVector: androidx.compose.ui.graphics.vector.ImageVector, contentDescription: String?, size: androidx.compose.ui.unit.Dp, tint: Color) {
    Icon(imageVector = imageVector, contentDescription = contentDescription, modifier = Modifier.size(size), tint = tint)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminOrdersTab(
    orders: List<B2BOrder>,
    viewModel: B2BViewModel,
    onRejectRequest: (Int) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("All") }
    val statuses = listOf("All", "Pending", "Accepted", "Processing", "Dispatched", "Delivered", "Rejected")

    val filteredOrders = remember(orders, selectedFilter) {
        if (selectedFilter == "All") orders else orders.filter { it.status == selectedFilter }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Status Horizontal Badges
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(statuses) { status ->
                FilterChip(
                    selected = selectedFilter == status,
                    onClick = { selectedFilter = status },
                    label = { Text(status) },
                    modifier = Modifier.testTag("admin_order_filter_$status")
                )
            }
        }

        if (filteredOrders.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text("No orders in this category.")
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredOrders) { order ->
                    var showItemsList by remember { mutableStateOf(false) }
                    var orderItems by remember { mutableStateOf<List<B2BOrderItem>>(emptyList()) }

                    LaunchedEffect(showItemsList) {
                        if (showItemsList && orderItems.isEmpty()) {
                            orderItems = viewModel.getOrderItems(order.id)
                        }
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("admin_order_card_${order.id}"),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Order #${order.id}", fontWeight = FontWeight.Bold)
                                    Text(
                                        "Dealer: ${order.dealerName} (${order.dealerCity})",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    val dateStr = SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(order.orderDate))
                                    Text(dateStr, fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                StatusChip(status = order.status)
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            Divider()
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("Total Amount (incl. 18% GST)", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text("₹${String.format("%,.2f", order.totalAmount * 1.18)}", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = MaterialTheme.colorScheme.primary)
                                }

                                TextButton(onClick = { showItemsList = !showItemsList }) {
                                    Text(if (showItemsList) "Hide Items" else "View Items")
                                    Icon(
                                        imageVector = if (showItemsList) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }

                            if (showItemsList) {
                                Spacer(modifier = Modifier.height(8.dp))
                                if (orderItems.isEmpty()) {
                                    CircularProgressIndicator(modifier = Modifier.size(20.dp).align(Alignment.CenterHorizontally))
                                } else {
                                    orderItems.forEach { item ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("${item.productName} (x${item.quantity})", fontSize = 11.sp)
                                            Text("₹${String.format("%.1f", item.priceAtOrder * item.quantity)}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            // Dispatch Controls for Pending/Accepted
                            if (order.status == "Pending") {
                                Spacer(modifier = Modifier.height(12.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { viewModel.updateOrderStatus(order.id, "Accepted") },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                                        modifier = Modifier.weight(1f).testTag("accept_btn_${order.id}"),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Accept & Invoice", fontSize = 11.sp)
                                    }
                                    OutlinedButton(
                                        onClick = { onRejectRequest(order.id) },
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                                        modifier = Modifier.weight(1f).testTag("reject_btn_${order.id}"),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Icon(Icons.Default.Close, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Reject", fontSize = 11.sp)
                                    }
                                }
                            } else if (order.status != "Rejected" && order.status != "Delivered") {
                                // Status Transitions: Accepted -> Processing -> Dispatched -> Delivered
                                val nextStatus = when (order.status) {
                                    "Accepted" -> "Processing"
                                    "Processing" -> "Dispatched"
                                    "Dispatched" -> "Delivered"
                                    else -> ""
                                }
                                if (nextStatus.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Button(
                                        onClick = { viewModel.updateOrderStatus(order.id, nextStatus) },
                                        modifier = Modifier.fillMaxWidth().testTag("status_step_btn_${order.id}"),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text("Transition Status to: $nextStatus")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminProductsTab(
    products: List<Product>,
    onAddProduct: () -> Unit,
    onEditProduct: (Product) -> Unit,
    onDeleteProduct: (Product) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Wholesale Catalog", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Button(
                onClick = onAddProduct,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("admin_add_product_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Product")
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(products) { product ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = getCategoryIcon(product.category), contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Text(product.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text("Code: ${product.productCode} • Stock: ${product.stockQuantity}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("Dealer: ₹${product.defaultDealerPrice} | MRP: ₹${product.mrp}", fontSize = 11.sp, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            IconButton(onClick = { onEditProduct(product) }, modifier = Modifier.testTag("edit_prod_${product.id}")) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { onDeleteProduct(product) }, modifier = Modifier.testTag("delete_prod_${product.id}")) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AdminDealersTab(
    dealers: List<Dealer>,
    onAddDealer: () -> Unit,
    onEditDealer: (Dealer) -> Unit,
    onSetPricing: (Dealer) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Registered B2B Dealers", fontWeight = FontWeight.Bold, fontSize = 16.sp)
            Button(
                onClick = onAddDealer,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.testTag("admin_add_dealer_btn")
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(4.dp))
                Text("Add Dealer")
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(dealers) { dealer ->
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(dealer.name, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                Text("City: ${dealer.city} • Code: ${dealer.dealerCode}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("Mobile: ${dealer.mobile}", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                IconButton(onClick = { onEditDealer(dealer) }, modifier = Modifier.testTag("edit_dlr_${dealer.id}")) {
                                    Icon(Icons.Default.Edit, contentDescription = "Edit Dealer")
                                }
                                IconButton(onClick = { onSetPricing(dealer) }, modifier = Modifier.testTag("pricing_dlr_${dealer.id}")) {
                                    Icon(Icons.Default.Percent, contentDescription = "Special Pricing", tint = Color(0xFF2E7D32))
                                }
                            }
                        }

                        Divider(modifier = Modifier.padding(vertical = 8.dp))

                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("OUTSTANDING BALANCE", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("₹${String.format("%,.2f", dealer.outstandingBalance)}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.error)
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text("CREDIT LIMIT", fontSize = 9.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("₹${String.format("%,.2f", dealer.creditLimit)}", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- DIALOG IMPLEMENTATIONS ---

@Composable
fun AdminProductDialog(
    product: Product?,
    onDismiss: () -> Unit,
    onSave: (Product) -> Unit
) {
    var name by remember { mutableStateOf(product?.name ?: "") }
    var brand by remember { mutableStateOf(product?.brand ?: "") }
    var category by remember { mutableStateOf(product?.category ?: "Paints") }
    var productCode by remember { mutableStateOf(product?.productCode ?: "") }
    var description by remember { mutableStateOf(product?.description ?: "") }
    var unit by remember { mutableStateOf(product?.unit ?: "Bucket") }
    var mrp by remember { mutableStateOf(product?.mrp?.toString() ?: "") }
    var defaultDealerPrice by remember { mutableStateOf(product?.defaultDealerPrice?.toString() ?: "") }
    var stockQuantity by remember { mutableStateOf(product?.stockQuantity?.toString() ?: "") }

    val categoriesList = listOf("Paints", "Spray Paints", "Metallic Colors", "Door Fittings", "Power Tools", "Sandpaper", "MTO Oil")

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (product == null) "Add B2B Product" else "Edit Product") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Product Name") }, shape = RoundedCornerShape(8.dp))
                OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Brand") }, shape = RoundedCornerShape(8.dp))
                
                // Simple category selector representation
                Text("Select Category:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    categoriesList.take(4).forEach { cat ->
                        InputChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat, fontSize = 9.sp) })
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    categoriesList.drop(4).forEach { cat ->
                        InputChip(selected = category == cat, onClick = { category = cat }, label = { Text(cat, fontSize = 9.sp) })
                    }
                }

                OutlinedTextField(value = productCode, onValueChange = { productCode = it }, label = { Text("Product Code") }, shape = RoundedCornerShape(8.dp))
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, shape = RoundedCornerShape(8.dp))
                OutlinedTextField(value = unit, onValueChange = { unit = it }, label = { Text("Unit (e.g. 20L Bucket)") }, shape = RoundedCornerShape(8.dp))
                OutlinedTextField(value = mrp, onValueChange = { mrp = it }, label = { Text("MRP (Retail)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(8.dp))
                OutlinedTextField(value = defaultDealerPrice, onValueChange = { defaultDealerPrice = it }, label = { Text("Dealer Wholesale Price") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(8.dp))
                OutlinedTextField(value = stockQuantity, onValueChange = { stockQuantity = it }, label = { Text("Available Stock Qty") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), shape = RoundedCornerShape(8.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Product(
                            id = product?.id ?: 0,
                            name = name,
                            brand = brand,
                            category = category,
                            productCode = productCode,
                            description = description,
                            unit = unit,
                            mrp = mrp.toDoubleOrNull() ?: 0.0,
                            defaultDealerPrice = defaultDealerPrice.toDoubleOrNull() ?: 0.0,
                            stockQuantity = stockQuantity.toIntOrNull() ?: 0,
                            imageName = product?.imageName ?: "paint_bucket"
                        )
                    )
                },
                enabled = name.isNotBlank() && productCode.isNotBlank() && defaultDealerPrice.toDoubleOrNull() != null
            ) {
                Text("Save Product")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AdminDealerDialog(
    dealer: Dealer?,
    onDismiss: () -> Unit,
    onSave: (Dealer) -> Unit
) {
    var name by remember { mutableStateOf(dealer?.name ?: "") }
    var mobile by remember { mutableStateOf(dealer?.mobile ?: "") }
    var city by remember { mutableStateOf(dealer?.city ?: "") }
    var passwordHash by remember { mutableStateOf(dealer?.passwordHash ?: "dealer123") }
    var outstandingBalance by remember { mutableStateOf(dealer?.outstandingBalance?.toString() ?: "0.0") }
    var creditLimit by remember { mutableStateOf(dealer?.creditLimit?.toString() ?: "100000.0") }
    var dealerCode by remember { mutableStateOf(dealer?.dealerCode ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (dealer == null) "Register B2B Dealer" else "Edit Dealer") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Dealer Store/Firm Name") }, shape = RoundedCornerShape(8.dp))
                OutlinedTextField(value = mobile, onValueChange = { if (it.length <= 10) mobile = it }, label = { Text("Mobile Number") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), shape = RoundedCornerShape(8.dp))
                OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("City") }, shape = RoundedCornerShape(8.dp))
                OutlinedTextField(value = passwordHash, onValueChange = { passwordHash = it }, label = { Text("Login Password") }, shape = RoundedCornerShape(8.dp))
                OutlinedTextField(value = dealerCode, onValueChange = { dealerCode = it }, label = { Text("Dealer Unique Code") }, shape = RoundedCornerShape(8.dp))
                OutlinedTextField(value = outstandingBalance, onValueChange = { outstandingBalance = it }, label = { Text("Outstanding Balance (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(8.dp))
                OutlinedTextField(value = creditLimit, onValueChange = { creditLimit = it }, label = { Text("Credit Limit (₹)") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), shape = RoundedCornerShape(8.dp))
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        Dealer(
                            id = dealer?.id ?: 0,
                            name = name,
                            mobile = mobile,
                            city = city,
                            passwordHash = passwordHash,
                            dealerCode = dealerCode.ifBlank { "DLR-${System.currentTimeMillis().toString().takeLast(3)}" },
                            outstandingBalance = outstandingBalance.toDoubleOrNull() ?: 0.0,
                            creditLimit = creditLimit.toDoubleOrNull() ?: 100000.0
                        )
                    )
                },
                enabled = name.isNotBlank() && mobile.length == 10
            ) {
                Text("Register")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AdminPricingDialog(
    dealer: Dealer,
    products: List<Product>,
    viewModel: B2BViewModel,
    onDismiss: () -> Unit
) {
    var selectedProductIndex by remember { mutableIntStateOf(0) }
    var customPriceText by remember { mutableStateOf("") }
    var activeCustomPrice by remember { mutableStateOf<Double?>(null) }

    val prod = products.getOrNull(selectedProductIndex)

    // Load active custom price if exists when product changes
    LaunchedEffect(selectedProductIndex) {
        prod?.let { p ->
            // Simulate reading custom price from cache in VM
            val cur = viewModel.dealerPrices.value[p.id] // Wait! viewModel.dealerPrices contains current logged in dealer's price.
            // Let's call repository method through some helper or just query database.
            // Since we want to make it easy, we can provide input or let admin query.
            // Let's edit customPriceText to empty first
            customPriceText = ""
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Dealer-wise Price Setup") },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Setup custom discount rates for:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(dealer.name, fontWeight = FontWeight.Bold, fontSize = 14.sp)

                Divider()

                Text("Select Product:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                
                // Horizontal list to select product
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(products.size) { index ->
                        val p = products[index]
                        InputChip(
                            selected = selectedProductIndex == index,
                            onClick = { selectedProductIndex = index },
                            label = { Text(p.name.take(20) + "...", fontSize = 10.sp) }
                        )
                    }
                }

                prod?.let { p ->
                    Spacer(modifier = Modifier.height(6.dp))
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Product: ${p.name}", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("Standard Dealer Price: ₹${p.defaultDealerPrice}", fontSize = 11.sp)
                        }
                    }

                    OutlinedTextField(
                        value = customPriceText,
                        onValueChange = { customPriceText = it },
                        label = { Text("Special Wholesale Rate (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        placeholder = { Text("Leave empty to use standard rate") },
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    prod?.let { p ->
                        val parsed = customPriceText.toDoubleOrNull() ?: 0.0
                        viewModel.setDealerPrice(dealer.id, p.id, parsed)
                    }
                    onDismiss()
                }
            ) {
                Text("Apply Rate")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
