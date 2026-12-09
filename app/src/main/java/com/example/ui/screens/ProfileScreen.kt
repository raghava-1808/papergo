package com.example.ui.screens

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AddLocationAlt
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.core.BrandConfig
import com.example.data.DeletionAuditLog
import com.example.data.FavouriteShop
import com.example.data.SavedAddress
import com.example.data.SupportTicket
import com.example.data.UserProfile
import com.example.data.signOut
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
import com.example.ui.viewmodel.UiState
import com.example.ui.viewmodel.WorkspaceMode

@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    addresses: List<SavedAddress>,
    favourites: List<FavouriteShop>,
    tickets: List<SupportTicket>,
    deletionLogs: List<DeletionAuditLog>,
    workspaceMode: WorkspaceMode,
    onSwitchWorkspaceMode: (WorkspaceMode) -> Unit,
    onSetLanguage: (String) -> Unit,
    onVerifyPhone: (String) -> Unit,
    onUpdateSubscription: (String) -> Unit,
    onSaveAddress: (SavedAddress) -> Unit,
    onDeleteAddress: (String) -> Unit,
    onSubmitSupportTicket: (orderNumber: String, category: String, subject: String, message: String) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    val profile = (profileState as? UiState.Success)?.data
    var showAddressDialog by remember { mutableStateOf(false) }
    var showPhoneDialog by remember { mutableStateOf(false) }
    var showSupportDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // User Identity Card
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NavyPrimary)
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = ActionOrange,
                            modifier = Modifier.size(52.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = profile?.fullName?.firstOrNull()?.uppercase() ?: "P",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = NavyDeep
                                )
                            }
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile?.fullName ?: "PaprGo User", style = MaterialTheme.typography.titleLarge, color = Color.White)
                            Text("@${profile?.username ?: "user"}", style = MaterialTheme.typography.bodySmall, color = ActionOrange)
                            if (!profile?.email.isNullOrBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = profile?.email ?: "",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White.copy(alpha = 0.85f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (profile?.emailVerified == true) {
                                        Spacer(Modifier.width(4.dp))
                                        Icon(Icons.Filled.Verified, contentDescription = "Email Verified", tint = Color(0xFF6EE7B7), modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = Color.White.copy(alpha = 0.16f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Filled.PhoneAndroid, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (!profile?.phone.isNullOrBlank()) {
                                    "${profile?.phone} (${if (profile?.phoneVerified == true) "Verified" else "Unverified"})"
                                } else {
                                    "Add mobile for pickup alerts"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.9f)
                            )
                        }
                        TextButton(onClick = { showPhoneDialog = true }) {
                            Text(if (profile?.phone.isNullOrBlank()) "Verify" else "Edit", color = ActionOrange)
                        }
                    }
                }
            }
        }

        // Workspace Role Switcher
        item {
            ProfileSectionCard {
                Text("Workspace Mode", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                Text(
                    text = "Switch between Customer, Merchant Workshop, and Admin views.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WorkspaceMode.entries.forEach { mode ->
                        val selected = workspaceMode == mode
                        val icon = when (mode) {
                            WorkspaceMode.CUSTOMER -> Icons.Filled.Verified
                            WorkspaceMode.MERCHANT -> Icons.Filled.Storefront
                            WorkspaceMode.ADMIN -> Icons.Filled.AdminPanelSettings
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) NavyPrimary else SurfaceBackground,
                            border = BorderStroke(1.dp, if (selected) NavyPrimary else BorderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clickable { onSwitchWorkspaceMode(mode) }
                                .testTag("workspace_${mode.name}")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(icon, contentDescription = null, tint = if (selected) ActionOrange else NavyPrimary, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = mode.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Preferred Language
        item {
            ProfileSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Language", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text("English & தமிழ்", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("en" to "English", "ta" to "தமிழ்").forEach { (code, label) ->
                            val selected = (profile?.preferredLanguage ?: "en") == code
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) ActionOrangeSoft else SurfaceBackground,
                                border = BorderStroke(1.dp, if (selected) ActionOrange else BorderSubtle),
                                modifier = Modifier
                                    .height(40.dp)
                                    .clickable { onSetLanguage(code) }
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 12.dp)) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (selected) Color(0xFFC25915) else TextPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // Subscription Plans
        item {
            ProfileSectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.WorkspacePremium, contentDescription = null, tint = ActionOrange, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Subscription Plans", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                }
                val currentPlan = profile?.subscriptionPlan ?: "FREE"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("FREE" to "Free", "STUDENT_PLUS" to "Student+ 15%", "PREMIUM" to "Premium ₹0 Fee").forEach { (plan, label) ->
                        val selected = currentPlan == plan
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) NavyPrimary else SurfaceBackground,
                            border = BorderStroke(1.dp, if (selected) NavyPrimary else BorderSubtle),
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .clickable { onUpdateSubscription(plan) }
                        ) {
                            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 6.dp)) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (selected) Color.White else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Saved Addresses
        item {
            ProfileSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Saved Addresses (${addresses.size})", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    TextButton(onClick = { showAddressDialog = true }, modifier = Modifier.testTag("add_address_btn")) {
                        Icon(Icons.Filled.AddLocationAlt, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add")
                    }
                }
                if (addresses.isEmpty()) {
                    Text("Save your Ramapuram hostel, home, or office.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                } else {
                    addresses.forEach { addr ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${addr.label} • ${addr.area}", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                                Text("${addr.street}, ${addr.city} - ${addr.pincode}", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            IconButton(onClick = { onDeleteAddress(addr.id) }) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete address", tint = ErrorRed, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        // Favourites & Deletion Audit Logs
        item {
            ProfileSectionCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.Favorite, contentDescription = null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Favourite Shops (${favourites.size})", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                }
                if (favourites.isEmpty()) {
                    Text("Tap the heart icon on any shop to save it here.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                } else {
                    favourites.forEach { fav ->
                        Text("• ${fav.shopName} (${fav.area})", style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                    }
                }

                HorizontalDivider(color = BorderSubtle)

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.DeleteSweep, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Deletion Audit Logs (${deletionLogs.size})", style = MaterialTheme.typography.titleSmall, color = NavyPrimary)
                }
                if (deletionLogs.isEmpty()) {
                    Text("No deletion events logged yet.", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                } else {
                    deletionLogs.take(4).forEach { log ->
                        Surface(shape = RoundedCornerShape(8.dp), color = SuccessGreenSoft, modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "${log.orderNumber} • ${log.policyReason} • ${log.documentHash.take(10)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = SuccessGreen,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                            )
                        }
                    }
                }
            }
        }

        // Support Centre
        item {
            ProfileSectionCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.SupportAgent, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Help & Support (${tickets.size})", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    }
                    OutlinedButton(
                        onClick = { showSupportDialog = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(40.dp).testTag("new_support_ticket_btn")
                    ) {
                        Text("New Ticket", style = MaterialTheme.typography.labelMedium)
                    }
                }
                Text(
                    "Documents auto-delete 30 mins after collection. Instant refunds for shop rejections.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                tickets.take(3).forEach { t ->
                    Surface(shape = RoundedCornerShape(10.dp), color = SurfaceBackground, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("${t.category}: ${t.subject}", style = MaterialTheme.typography.labelMedium, color = TextPrimary)
                            Text("Status: ${t.status}", style = MaterialTheme.typography.labelSmall, color = ActionOrange)
                        }
                    }
                }
            }
        }

        // Sign Out
        item {
            OutlinedButton(
                onClick = {
                    context.applicationContext
                        .getSharedPreferences("paprgo_onboarding_prefs", android.content.Context.MODE_PRIVATE)
                        .edit()
                        .putBoolean("onboarding_completed_v3", false)
                        .apply()
                    signOut(credentialManager, scope)
                },
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("sign_out_btn")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = ErrorRed)
                Spacer(Modifier.width(8.dp))
                Text("Sign Out", color = ErrorRed, style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showAddressDialog) {
        var label by remember { mutableStateOf("Hostel") }
        var street by remember { mutableStateOf("Bharathi Salai") }
        var area by remember { mutableStateOf("Ramapuram") }
        var pincode by remember { mutableStateOf("600089") }
        AlertDialog(
            onDismissRequest = { showAddressDialog = false },
            title = { Text("Save Chennai Address") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = label, onValueChange = { label = it }, label = { Text("Label (Home/College/Office)") })
                    OutlinedTextField(value = street, onValueChange = { street = it }, label = { Text("Street / Building") })
                    OutlinedTextField(value = area, onValueChange = { area = it }, label = { Text("Locality / Area") })
                    OutlinedTextField(value = pincode, onValueChange = { pincode = it }, label = { Text("Pincode") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (label.isNotBlank() && area.length >= 2 && pincode.length >= 4) {
                        onSaveAddress(SavedAddress(label = label, street = street, area = area, pincode = pincode))
                        showAddressDialog = false
                    }
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showAddressDialog = false }) { Text("Cancel") } }
        )
    }

    if (showPhoneDialog) {
        var phone by remember { mutableStateOf(profile?.phone ?: "+91 ") }
        AlertDialog(
            onDismissRequest = { showPhoneDialog = false },
            title = { Text("Mobile Verification") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Enter your mobile number for SMS pickup alerts.", style = MaterialTheme.typography.bodySmall)
                    OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Mobile Number") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (phone.trim().length >= 8) {
                        onVerifyPhone(phone.trim())
                        showPhoneDialog = false
                    }
                }) { Text("Save & Verify") }
            },
            dismissButton = { TextButton(onClick = { showPhoneDialog = false }) { Text("Cancel") } }
        )
    }

    if (showSupportDialog) {
        var orderNum by remember { mutableStateOf("") }
        var category by remember { mutableStateOf("Order Support") }
        var subject by remember { mutableStateOf("") }
        var message by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showSupportDialog = false },
            title = { Text("Submit Support Request") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") })
                    OutlinedTextField(value = orderNum, onValueChange = { orderNum = it }, label = { Text("Order Number (optional)") })
                    OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") })
                    OutlinedTextField(value = message, onValueChange = { message = it }, label = { Text("Details") })
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (subject.trim().length >= 3 && message.trim().length >= 5) {
                        onSubmitSupportTicket(orderNum.trim(), category.trim(), subject.trim(), message.trim())
                        showSupportDialog = false
                    }
                }) { Text("Submit") }
            },
            dismissButton = { TextButton(onClick = { showSupportDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun ProfileSectionCard(content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            content()
        }
    }
}
