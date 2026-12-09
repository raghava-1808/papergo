package com.example.ui.screens

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.AppStrings
import com.example.core.BrandConfig
import com.example.data.OrderStatus
import com.example.data.PrintOrder
import com.example.data.PrintShop
import com.example.data.SavedAddress
import com.example.ui.components.OrderStatusBadge
import com.example.ui.components.ShopCard
import com.example.ui.theme.ActionOrange
import com.example.ui.theme.ActionOrangeSoft
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardWhite
import com.example.ui.theme.NavyDeep
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.SurfaceBackground
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.viewmodel.LocationContext
import com.google.android.gms.location.LocationServices

private data class ServiceQuickItem(
    val code: String,
    val label: String,
    val icon: ImageVector,
    val tint: Color,
    val bg: Color
)

private val CHENNAI_ZONES = listOf(
    Triple("Ramapuram", 13.0317, 80.1817),
    Triple("Guindy", 13.0067, 80.2206),
    Triple("Vadapalani", 13.0500, 80.2121),
    Triple("Anna Nagar", 13.0850, 80.2101),
    Triple("Tambaram", 12.9249, 80.1000),
    Triple("Taramani", 12.9863, 80.2432)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    strings: AppStrings,
    userName: String,
    subscriptionPlan: String,
    location: LocationContext,
    shops: List<PrintShop>,
    favouriteShopIds: Set<String>,
    savedAddresses: List<SavedAddress>,
    recentOrders: List<PrintOrder>,
    onLocationSelected: (String, Double, Double, Boolean) -> Unit,
    onSearchQuery: (String) -> Unit,
    onServiceSelected: (String) -> Unit,
    onShopClick: (PrintShop) -> Unit,
    onToggleFavourite: (PrintShop, Boolean) -> Unit,
    onQuickUploadClick: () -> Unit,
    onOrderClick: (PrintOrder) -> Unit,
    onOpenSupport: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val context = LocalContext.current
    var showLocationSheet by remember { mutableStateOf(false) }
    var searchText by remember { mutableStateOf("") }

    val locationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            fetchCoarseLocation(context) { lat, lon ->
                onLocationSelected("Current GPS (Chennai)", lat, lon, true)
                showLocationSheet = false
            }
        }
    }

    val services = remember {
        listOf(
            ServiceQuickItem("XEROX", "Xerox", Icons.Filled.ContentCopy, NavyPrimary, Color(0xFFEBF0F5)),
            ServiceQuickItem("BW_PRINT", "B&W Print", Icons.Filled.Print, Color(0xFF1E3A8A), Color(0xFFEFF6FF)),
            ServiceQuickItem("COLOR_PRINT", "Colour", Icons.Filled.ColorLens, Color(0xFFC25915), ActionOrangeSoft),
            ServiceQuickItem("PROJECT_PRINT", "Projects", Icons.Filled.Book, Color(0xFF6D28D9), Color(0xFFF3E8FF)),
            ServiceQuickItem("SPIRAL_BINDING", "Binding", Icons.Filled.Description, SuccessGreen, SuccessGreenSoft),
            ServiceQuickItem("LAMINATION", "Laminate", Icons.Filled.Layers, Color(0xFF0F766E), Color(0xFFCCFBF1)),
            ServiceQuickItem("SCANNING", "Scan", Icons.Filled.DocumentScanner, Color(0xFFB45309), Color(0xFFFEF3C7)),
            ServiceQuickItem("STATIONERY", "Stationery", Icons.Filled.EditNote, Color(0xFFBE123C), Color(0xFFFFE4E6))
        )
    }

    val activeOrder = recentOrders.firstOrNull {
        it.status !in listOf("COLLECTED", "REJECTED", "CANCELLED")
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Clean Header: Location Pill + Profile / Help
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CardWhite,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { showLocationSheet = true }
                            .testTag("location_selector")
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.LocationOn,
                                contentDescription = "Selected Location",
                                tint = ActionOrange,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = "${location.areaName}, ${location.city}",
                                style = MaterialTheme.typography.labelLarge,
                                color = NavyPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = Icons.Filled.KeyboardArrowDown,
                                contentDescription = "Change Location",
                                tint = TextSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "${strings.greetingPrefix}, ${userName.substringBefore(" ")}",
                        style = MaterialTheme.typography.titleLarge,
                        color = NavyPrimary
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = CardWhite,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenSupport)
                            .testTag("home_support_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.HelpOutline,
                                contentDescription = strings.supportShortcut,
                                tint = NavyPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = NavyPrimary,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(CircleShape)
                            .clickable(onClick = onOpenProfile)
                            .testTag("home_profile_btn")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = userName.firstOrNull()?.uppercase() ?: "P",
                                style = MaterialTheme.typography.titleMedium,
                                color = ActionOrange
                            )
                        }
                    }
                }
            }
        }

        // Clean Search Bar
        item {
            OutlinedTextField(
                value = searchText,
                onValueChange = { searchText = it },
                placeholder = {
                    Text(
                        text = strings.searchPlaceholder,
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextMuted
                    )
                },
                leadingIcon = {
                    Icon(Icons.Filled.Search, contentDescription = null, tint = NavyPrimary)
                },
                trailingIcon = {
                    if (searchText.isNotBlank()) {
                        TextButton(onClick = { onSearchQuery(searchText) }) {
                            Text("Search", color = ActionOrange, fontWeight = FontWeight.Bold)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = CardWhite,
                    unfocusedContainerColor = CardWhite,
                    focusedBorderColor = NavyPrimary,
                    unfocusedBorderColor = BorderSubtle
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("home_search_input")
            )
        }

        // Hero Banner Card (Clean layout with generous spacing)
        item {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = NavyPrimary),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_banner),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        alpha = 0.22f,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.horizontalGradient(
                                    listOf(NavyDeep.copy(alpha = 0.92f), NavyPrimary.copy(alpha = 0.72f))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ActionOrangeSoft.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = BrandConfig.BRAND_NAME.uppercase(),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = ActionOrange,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }

                        Text(
                            text = strings.quickUploadTitle,
                            style = MaterialTheme.typography.headlineSmall,
                            color = Color.White
                        )
                        Text(
                            text = strings.quickUploadSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )

                        Spacer(Modifier.height(2.dp))
                        Button(
                            onClick = onQuickUploadClick,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ActionOrange,
                                contentColor = NavyDeep
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("home_quick_upload_btn")
                        ) {
                            Icon(Icons.Filled.UploadFile, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Upload Document & Print",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Active Order Live Card (if any)
        if (activeOrder != null) {
            item {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOrderClick(activeOrder) }
                        .testTag("home_active_order_card"),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = CardWhite),
                    border = BorderStroke(1.5.dp, ActionOrange.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                OrderStatusBadge(activeOrder.status)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = activeOrder.orderNumber,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = NavyPrimary
                                )
                            }
                            Text(
                                text = activeOrder.shopName,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (activeOrder.status == OrderStatus.READY_FOR_PICKUP.name) {
                                    "Ready for pickup • Tap for QR Pass"
                                } else {
                                    "Est. ready in ~${activeOrder.estimatedReadyMinutes} mins • Tap to track"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = ActionOrangeSoft,
                            modifier = Modifier.size(46.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.QrCode2, contentDescription = "Pickup QR", tint = Color(0xFFC25915))
                            }
                        }
                    }
                }
            }
        }

        // Services Quick Strip
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = strings.servicesTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(services) { svc ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = CardWhite,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier
                                .width(84.dp)
                                .clickable { onServiceSelected(svc.code) }
                                .testTag("service_chip_${svc.code}")
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = svc.bg,
                                    modifier = Modifier.size(40.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(svc.icon, contentDescription = svc.label, tint = svc.tint, modifier = Modifier.size(20.dp))
                                    }
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = svc.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Medium,
                                    color = TextPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        }

        // Nearby Verified Shops Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = strings.nearbyShopsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary
                    )
                    Text(
                        text = "Use code STUDENT15 or FIRST20 at checkout • Plan: $subscriptionPlan",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                }
                TextButton(onClick = { onSearchQuery("") }) {
                    Text("See all", color = ActionOrange, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Top 3 Shops
        items(shops.take(3), key = { it.id }) { shop ->
            ShopCard(
                shop = shop,
                userLat = location.latitude,
                userLon = location.longitude,
                isFavourite = favouriteShopIds.contains(shop.id),
                onToggleFavourite = { onToggleFavourite(shop, favouriteShopIds.contains(shop.id)) },
                onClick = { onShopClick(shop) }
            )
        }
    }

    if (showLocationSheet) {
        ModalBottomSheet(
            onDismissRequest = { showLocationSheet = false },
            containerColor = CardWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Text(
                    text = "Select Search Area",
                    style = MaterialTheme.typography.titleLarge,
                    color = NavyPrimary
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Search print shops near your campus, office, or saved address.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
                Spacer(Modifier.height(14.dp))

                Button(
                    onClick = {
                        val granted = ContextCompat.checkSelfPermission(
                            context, Manifest.permission.ACCESS_COARSE_LOCATION
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            fetchCoarseLocation(context) { lat, lon ->
                                onLocationSelected("Current GPS (Chennai)", lat, lon, true)
                                showLocationSheet = false
                            }
                        } else {
                            locationLauncher.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ActionOrange, contentColor = NavyDeep),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Icon(Icons.Filled.MyLocation, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Use Current Location", style = MaterialTheme.typography.labelLarge)
                }

                if (savedAddresses.isNotEmpty()) {
                    Spacer(Modifier.height(14.dp))
                    Text("Saved Addresses", style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
                    Spacer(Modifier.height(6.dp))
                    savedAddresses.forEach { addr ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable {
                                    onLocationSelected("${addr.label} (${addr.area})", addr.latitude, addr.longitude, false)
                                    showLocationSheet = false
                                },
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceBackground
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Filled.LocationOn, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("${addr.label} • ${addr.area}, ${addr.pincode}", style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))
                Text("Chennai Pilot Areas", style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
                Spacer(Modifier.height(6.dp))
                CHENNAI_ZONES.forEach { (area, lat, lon) ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable {
                                onLocationSelected(area, lat, lon, false)
                                showLocationSheet = false
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = if (location.areaName == area) ActionOrangeSoft else SurfaceBackground
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("$area, Chennai", style = MaterialTheme.typography.bodyMedium, color = NavyPrimary)
                            if (location.areaName == area) {
                                Text("Active", style = MaterialTheme.typography.labelSmall, color = Color(0xFFC25915), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@SuppressLint("MissingPermission")
private fun fetchCoarseLocation(
    context: android.content.Context,
    onResult: (Double, Double) -> Unit
) {
    try {
        LocationServices.getFusedLocationProviderClient(context)
            .lastLocation
            .addOnSuccessListener { loc ->
                if (loc != null) onResult(loc.latitude, loc.longitude)
                else onResult(13.0317, 80.1817)
            }
            .addOnFailureListener {
                onResult(13.0317, 80.1817)
            }
    } catch (_: Exception) {
        onResult(13.0317, 80.1817)
    }
}
