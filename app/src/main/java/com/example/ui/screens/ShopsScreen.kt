package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.PricingAndCapacityEngine
import com.example.data.PrintShop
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
import com.example.ui.viewmodel.ShopFilterState
import com.example.ui.viewmodel.ShopSortOption

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopsScreen(
    location: LocationContext,
    filterState: ShopFilterState,
    shops: List<PrintShop>,
    favouriteShopIds: Set<String>,
    onUpdateFilter: ((ShopFilterState) -> ShopFilterState) -> Unit,
    onToggleFavourite: (PrintShop, Boolean) -> Unit,
    onPrintAtShop: (PrintShop) -> Unit
) {
    var detailShop by remember { mutableStateOf<PrintShop?>(null) }
    var sortMenuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBackground)
    ) {
        // Streamlined Header & Search
        Surface(color = CardWhite, shadowElevation = 1.dp) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Print Shops",
                            style = MaterialTheme.typography.titleLarge,
                            color = NavyPrimary
                        )
                        Text(
                            text = "${shops.size} shops near ${location.areaName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }

                    Box {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SurfaceBackground,
                            border = BorderStroke(1.dp, BorderSubtle),
                            modifier = Modifier.clickable { sortMenuExpanded = true }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Sort: ${filterState.sortBy.label}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = NavyPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(Icons.Filled.KeyboardArrowDown, contentDescription = "Sort options", modifier = Modifier.size(16.dp), tint = NavyPrimary)
                            }
                        }
                        DropdownMenu(
                            expanded = sortMenuExpanded,
                            onDismissRequest = { sortMenuExpanded = false }
                        ) {
                            ShopSortOption.entries.forEach { sort ->
                                DropdownMenuItem(
                                    text = { Text(sort.label) },
                                    onClick = {
                                        onUpdateFilter { it.copy(sortBy = sort) }
                                        sortMenuExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = filterState.query,
                    onValueChange = { q -> onUpdateFilter { it.copy(query = q) } },
                    placeholder = { Text("Search shop name or area...", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = NavyPrimary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = SurfaceBackground,
                        unfocusedContainerColor = SurfaceBackground,
                        focusedBorderColor = NavyPrimary,
                        unfocusedBorderColor = BorderSubtle
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("shops_search_field")
                )

                // Single Clean Filter Row
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        FilterChip(
                            selected = filterState.openOnly,
                            onClick = { onUpdateFilter { it.copy(openOnly = !it.openOnly) } },
                            label = { Text("Open Now") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                    item {
                        FilterChip(
                            selected = filterState.favouritesOnly,
                            onClick = { onUpdateFilter { it.copy(favouritesOnly = !it.favouritesOnly) } },
                            label = { Text("Saved") },
                            leadingIcon = {
                                Icon(Icons.Filled.Favorite, contentDescription = null, modifier = Modifier.size(15.dp))
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = NavyPrimary,
                                selectedLabelColor = Color.White
                            )
                        )
                    }
                    items(listOf(2.0, 5.0, 10.0, 25.0)) { km ->
                        val label = if (km >= 25.0) "All Chennai" else "≤ ${km.toInt()} km"
                        FilterChip(
                            selected = filterState.maxDistanceKm == km,
                            onClick = { onUpdateFilter { it.copy(maxDistanceKm = km) } },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = ActionOrangeSoft,
                                selectedLabelColor = Color(0xFFC25915)
                            )
                        )
                    }
                }
            }
        }

        if (shops.isEmpty()) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Filled.Print, contentDescription = null, tint = TextMuted, modifier = Modifier.size(56.dp))
                Spacer(Modifier.height(12.dp))
                Text("No matching print shops", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    "Try selecting All Chennai or clearing active filters.",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                items(shops, key = { it.id }) { shop ->
                    ShopCard(
                        shop = shop,
                        userLat = location.latitude,
                        userLon = location.longitude,
                        isFavourite = favouriteShopIds.contains(shop.id),
                        onToggleFavourite = { onToggleFavourite(shop, favouriteShopIds.contains(shop.id)) },
                        onClick = { detailShop = shop }
                    )
                }
            }
        }
    }

    detailShop?.let { shop ->
        val straightKm = PricingAndCapacityEngine.straightLineKm(location.latitude, location.longitude, shop.latitude, shop.longitude)
        val roadKm = PricingAndCapacityEngine.estimatedRoadKm(straightKm)
        val imgRes = if (shop.imageKey == "guindy") R.drawable.img_shop_guindy else R.drawable.img_shop_ramapuram

        ModalBottomSheet(
            onDismissRequest = { detailShop = null },
            containerColor = CardWhite
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp)
            ) {
                Image(
                    painter = painterResource(id = imgRes),
                    contentDescription = shop.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(160.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = shop.name,
                        style = MaterialTheme.typography.titleLarge,
                        color = NavyPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(shape = RoundedCornerShape(8.dp), color = SuccessGreenSoft) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Star, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("${shop.rating} (${shop.reviewCount})", style = MaterialTheme.typography.labelMedium, color = SuccessGreen)
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${shop.address} • ~$roadKm km road ($straightKm km straight)", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.AccessTime, contentDescription = null, tint = TextMuted, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("${shop.workingHours} • Est. ready ~${shop.estimatedPrepMinutes} mins", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                }

                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = BorderSubtle)
                Spacer(Modifier.height(14.dp))

                Text("Pricing & Capabilities", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                Spacer(Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceBackground,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        PriceRow("B&W Printing / Xerox", "₹${shop.bwPricePerSide} / side")
                        PriceRow("Colour Printing", "₹${shop.colorPricePerSide} / side")
                        PriceRow("Spiral Binding", "₹${shop.spiralBindingPrice} / copy")
                        PriceRow("Lamination", "₹${shop.laminationPrice} / doc")
                        PriceRow("Paper Sizes", shop.supportedSizes.joinToString(", "))
                        PriceRow("Double-Sided", if (shop.supportsDuplex) "Supported" else "Single-sided only")
                    }
                }

                Spacer(Modifier.height(12.dp))
                val remaining = (shop.dailyCapacitySides - shop.usedCapacitySides).coerceAtLeast(0)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Daily Capacity Remaining: $remaining sides",
                        style = MaterialTheme.typography.bodySmall,
                        color = SuccessGreen,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                Spacer(Modifier.height(18.dp))
                Button(
                    onClick = {
                        detailShop = null
                        onPrintAtShop(shop)
                    },
                    enabled = shop.openStatus != "CLOSED",
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ActionOrange, contentColor = NavyDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("detail_print_at_shop_btn")
                ) {
                    Text(
                        text = if (shop.openStatus == "CLOSED") "Shop Currently Closed" else "Print at This Shop",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun PriceRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
    }
}
