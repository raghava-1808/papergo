package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.PrintJobSpec
import com.example.data.OrderStatus
import com.example.data.PrintOrder
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.OrderTimelineStepper
import com.example.ui.components.PickupQrPassCard
import com.example.ui.theme.ActionOrange
import com.example.ui.theme.ActionOrangeSoft
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardWhite
import com.example.ui.theme.DarkGreenCollected
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfaceBackground
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.UiState

@Composable
fun OrdersScreen(
    ordersState: UiState<List<PrintOrder>>,
    selectedOrderId: String?,
    onSelectOrder: (String?) -> Unit,
    onCancelOrder: (PrintOrder) -> Unit,
    onTriggerDeletion: (PrintOrder) -> Unit,
    onSubmitReview: (shopId: String, orderId: String, rating: Int, comment: String) -> Unit,
    onReorder: (String, PrintJobSpec) -> Unit,
    onGoToUpload: () -> Unit
) {
    var tabFilter by remember { mutableStateOf("ALL") }

    val orders = (ordersState as? UiState.Success)?.data ?: emptyList()
    val detailOrder = orders.firstOrNull { it.id == selectedOrderId }

    if (detailOrder != null) {
        BackHandler { onSelectOrder(null) }
        OrderDetailTrackingView(
            order = detailOrder,
            onBack = { onSelectOrder(null) },
            onCancelOrder = { onCancelOrder(detailOrder) },
            onTriggerDeletion = { onTriggerDeletion(detailOrder) },
            onSubmitReview = { rating, comment ->
                onSubmitReview(detailOrder.shopId, detailOrder.id, rating, comment)
            },
            onReorder = {
                onReorder(
                    detailOrder.shopId,
                    PrintJobSpec(
                        documentName = detailOrder.documentName,
                        documentFormat = detailOrder.documentFormat,
                        documentSizeKb = detailOrder.documentSizeKb,
                        pageCount = detailOrder.pageCount.toInt(),
                        copies = detailOrder.copies.toInt(),
                        colorMode = detailOrder.colorMode,
                        paperSize = detailOrder.paperSize,
                        duplex = detailOrder.duplex,
                        orientation = detailOrder.orientation,
                        bindingType = detailOrder.bindingType,
                        lamination = detailOrder.lamination
                    )
                )
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBackground)
    ) {
        Surface(color = CardWhite) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                Text("My Print Orders", style = MaterialTheme.typography.headlineSmall, color = NavyPrimary)
                Spacer(Modifier.height(2.dp))
                Text("Live timeline, QR pickup pass & receipts", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                Spacer(Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL" to "All", "ACTIVE" to "Active", "COMPLETED" to "Completed").forEach { (code, label) ->
                        val selected = tabFilter == code
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) NavyPrimary else SurfaceBackground,
                            border = BorderStroke(1.dp, if (selected) NavyPrimary else BorderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .height(40.dp)
                                .clickable { tabFilter = code }
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (selected) Color.White else TextPrimary
                                )
                            }
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = BorderSubtle, thickness = 0.8.dp)

        when (ordersState) {
            is UiState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = NavyPrimary)
                }
            }
            is UiState.Error -> {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text(ordersState.message, color = ErrorRed, style = MaterialTheme.typography.bodyMedium)
                }
            }
            is UiState.Success -> {
                val filtered = when (tabFilter) {
                    "ACTIVE" -> orders.filter { it.status !in listOf("COLLECTED", "REJECTED", "CANCELLED") }
                    "COMPLETED" -> orders.filter { it.status in listOf("COLLECTED", "REJECTED", "CANCELLED") }
                    else -> orders
                }
                if (filtered.isEmpty()) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Surface(shape = RoundedCornerShape(16.dp), color = CardWhite, border = BorderStroke(1.dp, BorderSubtle)) {
                            Box(modifier = Modifier.padding(18.dp)) {
                                Icon(Icons.Filled.Receipt, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(40.dp))
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("No print orders yet", style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "Upload a PDF or photo and pick it up when it's ready.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(Modifier.height(18.dp))
                        Button(
                            onClick = onGoToUpload,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ActionOrange, contentColor = NavyDeep),
                            modifier = Modifier.height(48.dp)
                        ) {
                            Text("Create Print Order", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filtered, key = { it.id }) { order ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSelectOrder(order.id) }
                                    .testTag("order_card_${order.id}"),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = CardWhite),
                                border = BorderStroke(1.dp, BorderSubtle)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(order.orderNumber, style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
                                        OrderStatusBadge(order.status)
                                    }

                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = order.shopName,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${order.documentName} • ${order.pageCount}p × ${order.copies} • ${order.colorMode} ${order.paperSize}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }

                                    HorizontalDivider(color = BorderSubtle, thickness = 0.8.dp)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "₹${order.totalInr} • ${order.paymentMethod}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = NavyPrimary
                                        )
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (order.documentDeleted) SuccessGreenSoft else ActionOrangeSoft
                                        ) {
                                            Text(
                                                text = if (order.documentDeleted) "Doc Purged" else "Track & QR →",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = if (order.documentDeleted) SuccessGreen else Color(0xFFC25915),
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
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
private fun OrderDetailTrackingView(
    order: PrintOrder,
    onBack: () -> Unit,
    onCancelOrder: () -> Unit,
    onTriggerDeletion: () -> Unit,
    onSubmitReview: (Int, String) -> Unit,
    onReorder: () -> Unit
) {
    var showReviewDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBackground)
    ) {
        Surface(color = CardWhite) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.testTag("order_detail_back_btn")) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to orders", tint = NavyPrimary)
                    }
                    Column {
                        Text(order.orderNumber, style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
                        Text(
                            text = "${order.shopName} • ${order.shopArea}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                OrderStatusBadge(order.status, modifier = Modifier.padding(end = 8.dp))
            }
        }
        HorizontalDivider(color = BorderSubtle, thickness = 0.8.dp)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Order Tracking Stepper
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Order Timeline", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    Spacer(Modifier.height(14.dp))
                    OrderTimelineStepper(
                        statusRaw = order.status,
                        shopName = order.shopName,
                        rackLabel = order.rackLabel
                    )
                }
            }

            if (order.status !in listOf("REJECTED", "CANCELLED")) {
                PickupQrPassCard(order = order)
            }

            // 30-Minute Document Privacy & Deletion Card
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (order.documentDeleted) SuccessGreenSoft else ActionOrangeSoft
                ),
                border = BorderStroke(
                    1.dp,
                    if (order.documentDeleted) SuccessGreen.copy(alpha = 0.35f) else ActionOrange.copy(alpha = 0.35f)
                )
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.DeleteSweep,
                            contentDescription = null,
                            tint = if (order.documentDeleted) DarkGreenCollected else Color(0xFFC25915),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (order.documentDeleted) "Document Permanently Deleted" else "30-Min Auto-Deletion Active",
                            style = MaterialTheme.typography.titleSmall,
                            color = if (order.documentDeleted) DarkGreenCollected else NavyPrimary
                        )
                    }
                    Text(
                        text = if (order.documentDeleted) {
                            "Original upload & working copies purged. Invoice metadata retained."
                        } else if (order.status == OrderStatus.COLLECTED.name) {
                            "Collected! Your 30-minute auto-purge timer is running. Verify instant purge below."
                        } else {
                            "Stored privately and deleted 30 minutes after pickup."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = TextPrimary
                    )
                    if (!order.documentDeleted && order.status == OrderStatus.COLLECTED.name) {
                        OutlinedButton(
                            onClick = onTriggerDeletion,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.height(44.dp).testTag("purge_document_now_btn")
                        ) {
                            Text("Purge Now & Log Event", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }

            // Invoice / Receipt Summary
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = CardWhite),
                border = BorderStroke(1.dp, BorderSubtle)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Receipt & Details", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    ReceiptRow("Document", "${order.documentName} (${order.documentFormat})")
                    ReceiptRow("Print Spec", "${order.pageCount}p × ${order.copies} • ${order.colorMode} ${order.paperSize}")
                    ReceiptRow("Finishing", "${if (order.duplex) "Duplex" else "Single-sided"} • ${order.bindingType}")
                    ReceiptRow("Payment", "${order.paymentMethod} • ${order.paymentStatus}", valueColor = SuccessGreen)
                    HorizontalDivider(color = BorderSubtle, modifier = Modifier.padding(vertical = 2.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Total Paid", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                        Text("₹${order.totalInr}", style = MaterialTheme.typography.titleLarge, color = NavyPrimary)
                    }
                }
            }

            // Action Buttons
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (order.status == OrderStatus.ORDER_RECEIVED.name) {
                    OutlinedButton(
                        onClick = onCancelOrder,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("cancel_order_btn")
                    ) {
                        Text("Cancel Order", color = ErrorRed, style = MaterialTheme.typography.labelLarge)
                    }
                }
                if (order.status == OrderStatus.COLLECTED.name) {
                    Button(
                        onClick = { showReviewDialog = true },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("leave_review_btn")
                    ) {
                        Icon(Icons.Filled.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Rate Shop", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Button(
                    onClick = onReorder,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ActionOrange, contentColor = NavyDeep),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("reorder_btn")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Reorder", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showReviewDialog) {
        var rating by remember { mutableIntStateOf(5) }
        var comment by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReviewDialog = false },
            title = { Text("Rate ${order.shopName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        (1..5).forEach { star ->
                            IconButton(onClick = { rating = star }) {
                                Icon(
                                    imageVector = Icons.Filled.Star,
                                    contentDescription = "$star stars",
                                    tint = if (star <= rating) ActionOrange else BorderSubtle
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = comment,
                        onValueChange = { comment = it },
                        label = { Text("Print quality & pickup experience") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (comment.trim().length >= 2) {
                            onSubmitReview(rating, comment.trim())
                            showReviewDialog = false
                        }
                    }
                ) { Text("Submit") }
            },
            dismissButton = {
                TextButton(onClick = { showReviewDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ReceiptRow(label: String, value: String, valueColor: Color = TextPrimary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Spacer(Modifier.width(12.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Medium,
            color = valueColor,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
