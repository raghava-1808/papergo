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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.BrandConfig
import com.example.data.DeletionAuditLog
import com.example.data.PrintOrder
import com.example.data.PrintShop
import com.example.data.SupportTicket
import com.example.ui.theme.ActionOrange
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardWhite
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfaceBackground
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun AdminScreen(
    shops: List<PrintShop>,
    orders: List<PrintOrder>,
    tickets: List<SupportTicket>,
    deletionLogs: List<DeletionAuditLog>,
    onVerifyShop: (String, Boolean) -> Unit,
    onExitAdminMode: () -> Unit
) {
    val gmv = orders.sumOf { it.totalInr }
    val commission = gmv * BrandConfig.COMMISSION_RATE

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBackground)
    ) {
        Surface(color = NavyPrimary) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onExitAdminMode) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column {
                    Text("Platform Admin Console", style = MaterialTheme.typography.titleLarge, color = Color.White)
                    Text("Verification • GMV & Commissions • Security Audits", style = MaterialTheme.typography.bodySmall, color = ActionOrange)
                }
            }
        }

        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Marketplace Overview", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            StatPill("Shops", "${shops.size}")
                            StatPill("Orders", "${orders.size}")
                            StatPill("GMV", "₹${"%.0f".format(gmv)}")
                            StatPill("10% Comm.", "₹${"%.0f".format(commission)}")
                        }
                        Text(
                            "Open Support Tickets: ${tickets.count { it.status == "OPEN" }} • Document Deletion Events: ${deletionLogs.size}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                }
            }

            item {
                Text("Shop Verification Queue", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
            }

            items(shops, key = { it.id }) { shop ->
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
                            Text(shop.name, style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("${shop.area}, ${shop.city} • ${if (shop.pilotSample) "Pilot Sample" else "Registered Merchant"}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                        if (!shop.pilotSample) {
                            if (!shop.verified) {
                                Button(
                                    onClick = { onVerifyShop(shop.id, true) },
                                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen)
                                ) {
                                    Icon(Icons.Filled.VerifiedUser, contentDescription = null)
                                    Spacer(Modifier.width(4.dp))
                                    Text("Approve")
                                }
                            } else {
                                OutlinedButton(onClick = { onVerifyShop(shop.id, false) }) {
                                    Text("Suspend", color = ErrorRed)
                                }
                            }
                        } else {
                            Surface(shape = RoundedCornerShape(8.dp), color = SuccessGreenSoft) {
                                Text(
                                    "Pilot Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = SuccessGreen,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Surface(shape = RoundedCornerShape(10.dp), color = SurfaceBackground) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
            Text(label, style = MaterialTheme.typography.labelSmall, color = TextSecondary)
        }
    }
}
