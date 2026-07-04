package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.B2BOrder
import com.example.data.B2BOrderItem
import com.example.ui.B2BViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderHistoryScreen(viewModel: B2BViewModel) {
    val orders by viewModel.dealerOrders.collectAsStateWithLifecycle()
    var selectedInvoiceOrder by remember { mutableStateOf<B2BOrder?>(null) }
    var selectedInvoiceItems by remember { mutableStateOf<List<B2BOrderItem>>(emptyList()) }

    var expandedOrderId by remember { mutableIntStateOf(-1) }

    val scope = rememberCoroutineScope()

    if (selectedInvoiceOrder != null) {
        // Visual High-Fidelity GST Invoice modal dialog!
        InvoicePdfDialog(
            order = selectedInvoiceOrder!!,
            items = selectedInvoiceItems,
            onClose = { selectedInvoiceOrder = null }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        // Header Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.2f))
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.ReceiptLong,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.secondary
                )
                Column {
                    Text(
                        text = "Your Order History",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Track, review invoices, and reorder dispatch packages.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (orders.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.HistoryToggleOff,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        "No orders found",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "Your placed orders will show up here.",
                        fontSize = 12.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
                    )
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(orders) { order ->
                    var orderItems by remember { mutableStateOf<List<B2BOrderItem>>(emptyList()) }
                    val isExpanded = expandedOrderId == order.id

                    // A simpler way: we can fetch items in LaunchedEffect using standard coroutine flow or callback
                    LaunchedEffect(isExpanded) {
                        if (isExpanded) {
                            // Fetch items from ViewModel
                            // Wait, how do we call a suspend function from LaunchedEffect? Just call it!
                            // LaunchedEffect runs in a coroutine scope.
                            try {
                                // Since B2BViewModel has:
                                // `suspend fun updateOrderStatus(...)`
                                // Wait! Let's check if we declared `getOrderItems` in B2BViewModel.
                                // Yes! We have: `suspend fun getOrderItems(orderId: Int): List<B2BOrderItem> = repository.getOrderItems(orderId)`
                                // So we can call it directly:
                                orderItems = viewModel.getOrderItems(order.id)
                            } catch(e: Exception) {
                                // Fallback or empty
                            }
                        }
                    }

                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("order_card_${order.id}"),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp)
                        ) {
                            // Top Row: Order ID, Status
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Order #${order.id}",
                                        fontWeight = FontWeight.Bold,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(order.orderDate))
                                    Text(
                                        text = dateStr,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }

                                StatusChip(status = order.status)
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            // Total and Expand indicator
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "Total Payable Amount (incl. GST)",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = "₹${String.format("%,.2f", order.totalAmount * 1.18)}", // display with GST
                                        fontWeight = FontWeight.ExtraBold,
                                        color = MaterialTheme.colorScheme.primary,
                                        style = MaterialTheme.typography.titleLarge
                                    )
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedButton(
                                        onClick = {
                                            expandedOrderId = if (isExpanded) -1 else order.id
                                        },
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(if (isExpanded) "Hide Details" else "View Details")
                                        Icon(
                                            imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            // Rejection Reason Banner
                            if (order.status == "Rejected" && order.rejectionReason != null) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.2f), RoundedCornerShape(8.dp))
                                        .border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.3f), RoundedCornerShape(8.dp))
                                        .padding(10.dp)
                                ) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Default.Cancel, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                                        Column {
                                            Text("Order Rejected", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = MaterialTheme.colorScheme.error)
                                            Text(order.rejectionReason, fontSize = 11.sp, color = MaterialTheme.colorScheme.onErrorContainer)
                                        }
                                    }
                                }
                            }

                            // Expandable items & invoice details
                            AnimatedVisibility(
                                visible = isExpanded,
                                enter = expandVertically() + fadeIn(),
                                exit = shrinkVertically() + fadeOut()
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    Spacer(modifier = Modifier.height(16.dp))
                                    Divider()
                                    Spacer(modifier = Modifier.height(12.dp))

                                    Text(
                                        text = "ITEMS ORDERED",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )

                                    if (orderItems.isEmpty()) {
                                        CircularProgressIndicator(modifier = Modifier.size(24.dp).align(Alignment.CenterHorizontally))
                                    } else {
                                        orderItems.forEach { item ->
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(vertical = 4.dp),
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = item.productName,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp
                                                    )
                                                    Text(
                                                        text = "Brand: ${item.brand} • Qty: ${item.quantity} ${item.unit}",
                                                        fontSize = 11.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                }

                                                Text(
                                                    text = "₹${String.format("%,.2f", item.priceAtOrder * item.quantity)}",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                            }
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(12.dp))
                                    Divider()
                                    Spacer(modifier = Modifier.height(12.dp))

                                    // Invoice / Reorder Action Buttons
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (order.invoiceNo != null) {
                                            Button(
                                                onClick = {
                                                    selectedInvoiceOrder = order
                                                    selectedInvoiceItems = orderItems
                                                },
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp)
                                                    .testTag("download_invoice_btn_${order.id}"),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                                                ),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("View GST Invoice", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(44.dp)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp))
                                                    .padding(8.dp),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    "Invoice pending admin approval",
                                                    fontSize = 11.sp,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    textAlign = TextAlign.Center
                                                )
                                            }
                                        }

                                        Button(
                                            onClick = { viewModel.reorder(order.id) },
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                                .testTag("reorder_btn_${order.id}"),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Reorder Package", fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
}

@Composable
fun StatusChip(status: String) {
    val (bgColor, textColor) = when (status) {
        "Pending" -> Color(0xFFFFF3E0) to Color(0xFFE65100) // Orange
        "Accepted" -> Color(0xFFE1F5FE) to Color(0xFF01579B) // Light Blue
        "Processing" -> Color(0xFFE8EAF6) to Color(0xFF1A237E) // Indigo Blue
        "Dispatched" -> Color(0xFFE8F5E9) to Color(0xFF1B5E20) // Light Green
        "Delivered" -> Color(0xFFC8E6C9) to Color(0xFF004D40) // Bold Green
        "Rejected" -> Color(0xFFFFEBEE) to Color(0xFFB71C1C) // Red
        else -> Color.Gray to Color.White
    }

    Box(
        modifier = Modifier
            .background(bgColor, RoundedCornerShape(6.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = status,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = textColor
        )
    }
}

@Composable
fun InvoicePdfDialog(
    order: B2BOrder,
    items: List<B2BOrderItem>,
    onClose: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onClose,
        confirmButton = {
            Button(onClick = onClose) {
                Text("Close Invoice Preview")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = {
                // share simulated click
            }) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Share / Save PDF")
            }
        },
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("GST Tax Invoice", fontWeight = FontWeight.Bold)
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.error)
            }
        },
        text = {
            val dateStr = SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()).format(Date(order.invoiceDate ?: order.orderDate))
            
            // Subtotal math
            val subtotal = items.sumOf { it.priceAtOrder * it.quantity }
            val gstRate = 0.18
            val gstTotal = subtotal * gstRate
            val cgst = gstTotal / 2
            val sgst = gstTotal / 2
            val grandTotal = subtotal + gstTotal

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .border(1.dp, Color.LightGray, RoundedCornerShape(4.dp))
                    .background(Color.White)
                    .padding(12.dp)
            ) {
                // Sender / Wholesale info
                Text(
                    text = "PRABHATI ENTERPRISES",
                    fontWeight = FontWeight.ExtraBold,
                    color = Color.Black,
                    fontSize = 14.sp
                )
                Text(
                    text = "Wholesale Paints, Hardware & Power Tools Dist.",
                    fontSize = 10.sp,
                    color = Color.DarkGray
                )
                Text(
                    text = "Plot No. 44, Industrial Area, Phase-2, Mumbai",
                    fontSize = 9.sp,
                    color = Color.Gray
                )
                Text(
                    text = "GSTIN: 27AAAAP8812D1Z0 (Mumbai)",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Black,
                    fontFamily = FontFamily.Monospace
                )

                Spacer(modifier = Modifier.height(10.dp))
                Divider()
                Spacer(modifier = Modifier.height(10.dp))

                // Invoice metadata
                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("INVOICE NO:", fontSize = 9.sp, color = Color.Gray)
                        Text(order.invoiceNo ?: "MOCK-INV", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.Black)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text("DATE:", fontSize = 9.sp, color = Color.Gray)
                        Text(dateStr, fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.Black)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Recipient / Dealer metadata
                Text("BILLED TO / DEALER:", fontSize = 9.sp, color = Color.Gray)
                Text(order.dealerName, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.Black)
                Text("City: ${order.dealerCity}", fontSize = 10.sp, color = Color.DarkGray)
                Text("B2B Dealer ID: ${order.dealerId}", fontSize = 9.sp, color = Color.Gray)

                Spacer(modifier = Modifier.height(12.dp))
                Divider()
                Spacer(modifier = Modifier.height(8.dp))

                // Table Header
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Item Description", fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color.Black, modifier = Modifier.weight(2f))
                    Text("Qty", fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color.Black, modifier = Modifier.weight(0.5f), textAlign = TextAlign.Center)
                    Text("Price", fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color.Black, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                    Text("Total", fontWeight = FontWeight.Bold, fontSize = 10.sp, color = Color.Black, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                }

                Spacer(modifier = Modifier.height(4.dp))
                Divider()
                Spacer(modifier = Modifier.height(6.dp))

                // Table Items
                items.forEach { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(2f)) {
                            Text(item.productName, fontSize = 10.sp, color = Color.Black, fontWeight = FontWeight.Medium)
                            Text("Code: ${item.brand}", fontSize = 8.sp, color = Color.Gray)
                        }
                        Text("${item.quantity}", fontSize = 10.sp, color = Color.Black, modifier = Modifier.weight(0.5f), textAlign = TextAlign.Center)
                        Text("₹${String.format("%.1f", item.priceAtOrder)}", fontSize = 10.sp, color = Color.Black, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                        Text("₹${String.format("%.1f", item.priceAtOrder * item.quantity)}", fontSize = 10.sp, color = Color.Black, modifier = Modifier.weight(1f), textAlign = TextAlign.End)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Divider()
                Spacer(modifier = Modifier.height(8.dp))

                // Tax Summary
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Taxable Subtotal:", fontSize = 10.sp, color = Color.DarkGray)
                        Text("₹${String.format("%,.2f", subtotal)}", fontSize = 10.sp, color = Color.Black)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("CGST @ 9.0%:", fontSize = 10.sp, color = Color.DarkGray)
                        Text("₹${String.format("%,.2f", cgst)}", fontSize = 10.sp, color = Color.Black)
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("SGST @ 9.0%:", fontSize = 10.sp, color = Color.DarkGray)
                        Text("₹${String.format("%,.2f", sgst)}", fontSize = 10.sp, color = Color.Black)
                    }
                    
                    Divider(modifier = Modifier.padding(vertical = 4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Total Invoice Amount:", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color.Black)
                        Text("₹${String.format("%,.2f", grandTotal)}", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Color(0xFF1B5E20))
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Text(
                    text = "This is a computer-generated GST Tax Invoice. Authorized for Prabhati Enterprises.",
                    fontSize = 8.sp,
                    color = Color.LightGray,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        shape = RoundedCornerShape(12.dp)
    )
}
