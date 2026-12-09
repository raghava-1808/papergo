package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.BrandConfig
import com.example.data.OrderStatus
import com.example.data.PickupRack
import com.example.data.PrintMachine
import com.example.data.PrintOrder
import com.example.data.PrintShop
import com.example.ui.components.OrderStatusBadge
import com.example.ui.theme.ActionOrange
import com.example.ui.theme.ActionOrangeSoft
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardWhite
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfaceBackground
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun MerchantScreen(
    orders: List<PrintOrder>,
    machines: List<PrintMachine>,
    racks: List<PickupRack>,
    myShops: List<PrintShop>,
    onUpdateOrderStatus: (PrintOrder, String, String?, String?) -> Unit,
    onAddMachine: (PrintMachine) -> Unit,
    onToggleMachineStatus: (PrintMachine) -> Unit,
    onAddRack: (String, String) -> Unit,
    onUpdateRackStatus: (PickupRack, String, String) -> Unit,
    onRegisterShop: (PrintShop) -> Unit,
    onExitMerchantMode: () -> Unit
) {
    var activeTab by remember { mutableStateOf("QUEUE") }
    var showAddMachineDialog by remember { mutableStateOf(false) }
    var showAddRackDialog by remember { mutableStateOf(false) }
    var showRegisterShopDialog by remember { mutableStateOf(false) }
    var verifyOtpOrder by remember { mutableStateOf<PrintOrder?>(null) }

    val grossSales = orders.filter { it.status == "COLLECTED" }.sumOf { it.totalInr }
    val commission = grossSales * BrandConfig.COMMISSION_RATE
    val netEarnings = grossSales - commission
    val totalSidesToday = orders.sumOf { it.pageCount * it.copies }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBackground)
    ) {
        Surface(color = NavyPrimary) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = onExitMerchantMode) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Customer", tint = Color.White)
                        }
                        Column {
                            Text("Merchant Workshop", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            Text("Manual Print Queue • Machines • Pickup Racks", style = MaterialTheme.typography.bodySmall, color = ActionOrange)
                        }
                    }
                    OutlinedButton(
                        onClick = { showRegisterShopDialog = true },
                        border = BorderStroke(1.dp, ActionOrange)
                    ) {
                        Icon(Icons.Filled.Storefront, contentDescription = null, tint = ActionOrange, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Shop", color = ActionOrange, style = MaterialTheme.typography.labelSmall)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("QUEUE" to "Orders (${orders.size})", "MACHINES" to "Machines (${machines.size})", "RACKS" to "Racks (${racks.size})").forEach { (id, label) ->
                        FilterChip(
                            selected = activeTab == id,
                            onClick = { activeTab = id },
                            label = { Text(label, style = MaterialTheme.typography.labelSmall) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ActionOrange,
                                selectedLabelColor = NavyDeep,
                                labelColor = Color.White
                            )
                        )
                    }
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Financial & Daily Capacity Summary
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Column {
                                Text("Gross Completed Sales", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text("₹${"%.2f".format(grossSales)}", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Net Earnings (after 10% comm.)", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                                Text("₹${"%.2f".format(netEarnings)}", style = MaterialTheme.typography.titleMedium, color = SuccessGreen)
                            }
                        }
                        Text("Daily Print Capacity Used: $totalSidesToday / 5,000 sides", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                        LinearProgressIndicator(
                            progress = { (totalSidesToday.toFloat() / 5000f).coerceIn(0f, 1f) },
                            color = ActionOrange,
                            trackColor = SurfaceBackground,
                            modifier = Modifier.fillMaxWidth().height(8.dp)
                        )
                    }
                }
            }

            if (myShops.isNotEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(14.dp),
                        colors = CardDefaults.cardColors(containerColor = CardWhite),
                        border = BorderStroke(1.dp, BorderSubtle)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("My Registered Shops", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                            myShops.forEach { s ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("${s.name} (${s.area})", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                                    Text(
                                        text = if (s.verified) "Verified Live" else "Pending Admin Review",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (s.verified) SuccessGreen else ActionOrange,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            when (activeTab) {
                "QUEUE" -> {
                    if (orders.isEmpty()) {
                        item {
                            Text("No orders in print queue yet. Place an order in Customer mode to manage it here.", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    } else {
                        items(orders, key = { it.id }) { order ->
                            Card(
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = CardWhite),
                                border = BorderStroke(1.dp, BorderSubtle)
                            ) {
                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("${order.orderNumber} • ${order.documentName}", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                        OrderStatusBadge(order.status)
                                    }
                                    Text(
                                        "${order.pageCount} pages × ${order.copies} • ${order.colorMode} ${order.paperSize} • ${if (order.duplex) "Duplex" else "Single"}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = TextSecondary
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        when (OrderStatus.fromRaw(order.status)) {
                                            OrderStatus.ORDER_RECEIVED -> {
                                                Button(
                                                    onClick = { onUpdateOrderStatus(order, "SHOP_ACCEPTED", null, null) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = NavyPrimary),
                                                    modifier = Modifier.testTag("merchant_accept_${order.id}")
                                                ) { Text("Accept") }
                                                OutlinedButton(
                                                    onClick = { onUpdateOrderStatus(order, "REJECTED", null, "Machine maintenance") }
                                                ) { Text("Reject", color = ErrorRed) }
                                            }
                                            OrderStatus.SHOP_ACCEPTED -> {
                                                Button(
                                                    onClick = { onUpdateOrderStatus(order, "PRINTING_STARTED", null, null) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = ActionOrange, contentColor = NavyDeep)
                                                ) { Text("Start Manual Print") }
                                            }
                                            OrderStatus.PRINTING_STARTED -> {
                                                val emptyCompartment = racks.firstOrNull { it.status == "EMPTY" }
                                                val rackLabel = emptyCompartment?.let { "${it.rackName} • ${it.compartmentCode}" } ?: "Rack A • A1"
                                                Button(
                                                    onClick = {
                                                        onUpdateOrderStatus(order, "READY_FOR_PICKUP", rackLabel, null)
                                                        if (emptyCompartment != null) {
                                                            onUpdateRackStatus(emptyCompartment, "OCCUPIED", order.orderNumber)
                                                        }
                                                    },
                                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                                                ) { Text("Assign $rackLabel & Ready") }
                                            }
                                            OrderStatus.READY_FOR_PICKUP -> {
                                                Button(
                                                    onClick = { verifyOtpOrder = order },
                                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                                                    modifier = Modifier.testTag("merchant_verify_pickup_${order.id}")
                                                ) {
                                                    Icon(Icons.Filled.QrCodeScanner, contentDescription = null, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("Verify OTP & Collect")
                                                }
                                            }
                                            else -> {
                                                Text("Workflow finished (${order.status})", style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                "MACHINES" -> {
                    item {
                        Button(
                            onClick = { showAddMachineDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ActionOrange, contentColor = NavyDeep),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Register Printing Machine")
                        }
                    }
                    items(machines, key = { it.id }) { machine ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = CardWhite),
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("${machine.brand} ${machine.model}", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                    Text(machine.category, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                                    Text(
                                        "Rated: ${machine.ratedPpm} PPM • Actual Capacity: ${machine.actualPpm} PPM",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SuccessGreen
                                    )
                                }
                                OutlinedButton(onClick = { onToggleMachineStatus(machine) }) {
                                    Icon(Icons.Filled.Build, contentDescription = null, modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(machine.status, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
                "RACKS" -> {
                    item {
                        Button(
                            onClick = { showAddRackDialog = true },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ActionOrange, contentColor = NavyDeep),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Add Pickup Rack Compartment")
                        }
                    }
                    items(racks, key = { it.id }) { rack ->
                        Card(
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = CardWhite),
                            border = BorderStroke(1.dp, BorderSubtle)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Inventory2, contentDescription = null, tint = NavyPrimary)
                                    Spacer(Modifier.width(10.dp))
                                    Column {
                                        Text("${rack.rackName} • Compartment ${rack.compartmentCode}", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                                        Text(
                                            if (rack.assignedOrderNumber.isNotBlank()) "Order: ${rack.assignedOrderNumber}" else "Available slot",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = TextSecondary
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (rack.status == "EMPTY") SuccessGreenSoft else ActionOrangeSoft
                                ) {
                                    Text(
                                        text = rack.status,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (rack.status == "EMPTY") SuccessGreen else Color(0xFFC25915),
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

    verifyOtpOrder?.let { order ->
        var otpInput by remember { mutableStateOf(order.pickupOtp) }
        var otpError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { verifyOtpOrder = null },
            title = { Text("Verify Customer Pickup (${order.orderNumber})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Scan QR or enter the 6-digit single-use OTP shown on customer's phone.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(
                        value = otpInput,
                        onValueChange = { otpInput = it },
                        label = { Text("6-Digit Pickup OTP") }
                    )
                    if (otpError != null) Text(otpError!!, color = ErrorRed, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (order.pickupTokenUsed) {
                        otpError = "Pickup token already consumed!"
                    } else if (otpInput.trim() == order.pickupOtp) {
                        onUpdateOrderStatus(order, "COLLECTED", order.rackLabel, null)
                        val occupied = racks.firstOrNull { it.assignedOrderNumber == order.orderNumber }
                        if (occupied != null) onUpdateRackStatus(occupied, "EMPTY", "")
                        verifyOtpOrder = null
                    } else {
                        otpError = "Invalid OTP code. Expected ${order.pickupOtp}."
                    }
                }) { Text("Confirm Handover") }
            },
            dismissButton = { TextButton(onClick = { verifyOtpOrder = null }) { Text("Cancel") } }
        )
    }

    if (showAddMachineDialog) {
        var brand by remember { mutableStateOf("Canon") }
        var model by remember { mutableStateOf("imageRUNNER 2630i") }
        var rated by remember { mutableStateOf("35") }
        var actual by remember { mutableStateOf("24") }
        AlertDialog(
            onDismissRequest = { showAddMachineDialog = false },
            title = { Text("Register Printing Machine") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = brand, onValueChange = { brand = it }, label = { Text("Manufacturer / Brand") })
                    OutlinedTextField(value = model, onValueChange = { model = it }, label = { Text("Model") })
                    OutlinedTextField(value = rated, onValueChange = { rated = it }, label = { Text("Rated Speed (PPM)") })
                    OutlinedTextField(value = actual, onValueChange = { actual = it }, label = { Text("Actual Configured Capacity (PPM)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    onAddMachine(
                        PrintMachine(
                            brand = brand.trim(),
                            model = model.trim(),
                            ratedPpm = (rated.toLongOrNull() ?: 30L).coerceIn(1, 300),
                            actualPpm = (actual.toLongOrNull() ?: 22L).coerceIn(1, 300)
                        )
                    )
                    showAddMachineDialog = false
                }) { Text("Save Machine") }
            },
            dismissButton = { TextButton(onClick = { showAddMachineDialog = false }) { Text("Cancel") } }
        )
    }

    if (showAddRackDialog) {
        var rackName by remember { mutableStateOf("Rack A") }
        var code by remember { mutableStateOf("A${racks.size + 1}") }
        AlertDialog(
            onDismissRequest = { showAddRackDialog = false },
            title = { Text("Add Pickup Rack Compartment") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = rackName, onValueChange = { rackName = it }, label = { Text("Rack Name") })
                    OutlinedTextField(value = code, onValueChange = { code = it }, label = { Text("Compartment Code (e.g. A1, B2)") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (rackName.isNotBlank() && code.isNotBlank()) {
                        onAddRack(rackName.trim(), code.trim())
                        showAddRackDialog = false
                    }
                }) { Text("Add") }
            },
            dismissButton = { TextButton(onClick = { showAddRackDialog = false }) { Text("Cancel") } }
        )
    }

    if (showRegisterShopDialog) {
        var name by remember { mutableStateOf("") }
        var area by remember { mutableStateOf("Ramapuram") }
        var address by remember { mutableStateOf("") }
        var pincode by remember { mutableStateOf("600089") }
        AlertDialog(
            onDismissRequest = { showRegisterShopDialog = false },
            title = { Text("Register New Print Shop") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("New shops start unverified until approved by a Platform Admin.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Shop Name") })
                    OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Locality (e.g. Ramapuram)") })
                    OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Physical Address") })
                    OutlinedTextField(value = pincode, onValueChange = { pincode = it }, label = { Text("Pincode") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (name.trim().length >= 2 && address.trim().length >= 5) {
                        onRegisterShop(
                            PrintShop(
                                name = name.trim(),
                                area = area.trim(),
                                address = address.trim(),
                                pincode = pincode.trim(),
                                supportedServices = listOf("BW_PRINT", "COLOR_PRINT", "XEROX", "SPIRAL_BINDING"),
                                supportedSizes = listOf("A4", "A3")
                            )
                        )
                        showRegisterShopDialog = false
                    }
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showRegisterShopDialog = false }) { Text("Cancel") } }
        )
    }
}
