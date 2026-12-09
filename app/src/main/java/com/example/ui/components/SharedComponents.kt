package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Handshake
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.PricingAndCapacityEngine
import com.example.core.QrCodeGenerator
import com.example.data.OrderStatus
import com.example.data.PrintOrder
import com.example.data.PrintShop
import com.example.ui.theme.ActionOrange
import com.example.ui.theme.ActionOrangeSoft
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CardWhite
import com.example.ui.theme.DarkGreenCollected
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.ErrorRedSoft
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.StatusBlue
import com.example.ui.theme.StatusBlueSoft
import com.example.ui.theme.StatusGrey
import com.example.ui.theme.StatusGreySoft
import com.example.ui.theme.StatusPurple
import com.example.ui.theme.StatusPurpleSoft
import com.example.ui.theme.SuccessGreen
import com.example.ui.theme.SuccessGreenSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

@Composable
fun OrderStatusBadge(statusRaw: String, modifier: Modifier = Modifier) {
    val status = OrderStatus.fromRaw(statusRaw)
    val (bg, fg) = when (status) {
        OrderStatus.ORDER_RECEIVED -> StatusBlueSoft to StatusBlue
        OrderStatus.SHOP_ACCEPTED -> StatusPurpleSoft to StatusPurple
        OrderStatus.PRINTING_STARTED -> ActionOrangeSoft to Color(0xFFC25915)
        OrderStatus.READY_FOR_PICKUP -> SuccessGreenSoft to SuccessGreen
        OrderStatus.COLLECTED -> SuccessGreenSoft to DarkGreenCollected
        OrderStatus.REJECTED -> ErrorRedSoft to ErrorRed
        OrderStatus.CANCELLED -> StatusGreySoft to StatusGrey
    }
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg
    ) {
        Text(
            text = status.label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.SemiBold,
            color = fg,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
fun ShopCard(
    shop: PrintShop,
    userLat: Double,
    userLon: Double,
    isFavourite: Boolean,
    onToggleFavourite: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val straightKm = PricingAndCapacityEngine.straightLineKm(userLat, userLon, shop.latitude, shop.longitude)
    val roadKm = PricingAndCapacityEngine.estimatedRoadKm(straightKm)
    val imageRes = if (shop.imageKey == "guindy") R.drawable.img_shop_guindy else R.drawable.img_shop_ramapuram

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("shop_card_${shop.id}"),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, BorderSubtle),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(128.dp)
            ) {
                Image(
                    painter = painterResource(id = imageRes),
                    contentDescription = shop.name,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(128.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    val (openBg, openFg, openLabel) = when (shop.openStatus) {
                        "OPEN" -> Triple(SuccessGreen, Color.White, "Open Now")
                        "BUSY" -> Triple(ActionOrange, NavyPrimary, "High Queue")
                        else -> Triple(ErrorRed, Color.White, "Closed")
                    }
                    Surface(shape = RoundedCornerShape(8.dp), color = openBg) {
                        Text(
                            text = openLabel,
                            color = openFg,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = CardWhite.copy(alpha = 0.94f)
                    ) {
                        IconButton(
                            onClick = onToggleFavourite,
                            modifier = Modifier
                                .size(38.dp)
                                .minimumInteractiveComponentSize()
                                .testTag("fav_btn_${shop.id}")
                        ) {
                            Icon(
                                imageVector = if (isFavourite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (isFavourite) "Remove favourite" else "Add favourite",
                                tint = if (isFavourite) ErrorRed else NavyPrimary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = shop.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (shop.verified) {
                            Spacer(Modifier.width(5.dp))
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Verified Shop",
                                tint = SuccessGreen,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = SuccessGreenSoft
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Star,
                                contentDescription = null,
                                tint = SuccessGreen,
                                modifier = Modifier.size(13.dp)
                            )
                            Spacer(Modifier.width(3.dp))
                            Text(
                                text = "${shop.rating}",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = SuccessGreen
                            )
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.LocationOn,
                            contentDescription = null,
                            tint = TextMuted,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "${shop.area} • ~${roadKm} km",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AccessTime,
                            contentDescription = null,
                            tint = Color(0xFFC25915),
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "~${shop.estimatedPrepMinutes} min ready",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color(0xFFC25915),
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                HorizontalDivider(color = BorderSubtle, thickness = 0.8.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "B&W ₹${shop.bwPricePerSide}/side • Colour ₹${shop.colorPricePerSide}/side",
                            style = MaterialTheme.typography.labelMedium,
                            color = NavyPrimary
                        )
                        Text(
                            text = shop.supportedSizes.joinToString(" · ") + if (shop.supportsDuplex) " · Duplex" else "",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextMuted
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ActionOrangeSoft
                    ) {
                        Text(
                            text = "Select",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFFC25915),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

private data class TimelineNode(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val iconTint: Color,
    val iconBg: Color
)

/**
 * Vertical Order Tracking Stepper modeled after Screenshot 2.
 */
@Composable
fun OrderTimelineStepper(
    statusRaw: String,
    shopName: String,
    rackLabel: String,
    modifier: Modifier = Modifier
) {
    val currentStatus = OrderStatus.fromRaw(statusRaw)
    if (currentStatus == OrderStatus.REJECTED || currentStatus == OrderStatus.CANCELLED) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = ErrorRedSoft,
            border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.3f))
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (currentStatus == OrderStatus.REJECTED) "Order Rejected by Shop" else "Order Cancelled",
                    style = MaterialTheme.typography.titleMedium,
                    color = ErrorRed
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Document access revoked and uploaded files purged. Refund initiated.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextPrimary
                )
            }
        }
        return
    }

    val activeIndex = when (currentStatus) {
        OrderStatus.ORDER_RECEIVED -> 0
        OrderStatus.SHOP_ACCEPTED -> 1
        OrderStatus.PRINTING_STARTED -> 2
        OrderStatus.READY_FOR_PICKUP -> 3
        OrderStatus.COLLECTED -> 4
        else -> 0
    }

    val steps = listOf(
        TimelineNode(
            title = "Order Placed",
            subtitle = "We have received your order & verified payment.",
            icon = Icons.Filled.ReceiptLong,
            iconTint = Color(0xFF4F46E5),
            iconBg = Color(0xFFEEF2FF)
        ),
        TimelineNode(
            title = "Order Confirmed",
            subtitle = "$shopName accepted your print job.",
            icon = Icons.Filled.Handshake,
            iconTint = Color(0xFFB45309),
            iconBg = Color(0xFFFEF3C7)
        ),
        TimelineNode(
            title = "Order Processed",
            subtitle = "Printing in progress on shop machines.",
            icon = Icons.Filled.Print,
            iconTint = Color(0xFFC25915),
            iconBg = ActionOrangeSoft
        ),
        TimelineNode(
            title = "Ready to Pickup",
            subtitle = if (rackLabel.isNotBlank()) "Placed at $rackLabel. Show your QR pass." else "Ready at the shop pickup counter.",
            icon = Icons.Filled.Inventory2,
            iconTint = SuccessGreen,
            iconBg = SuccessGreenSoft
        ),
        TimelineNode(
            title = "Collected",
            subtitle = "Handover verified. 30-minute auto-delete active.",
            icon = Icons.Filled.CheckCircle,
            iconTint = DarkGreenCollected,
            iconBg = SuccessGreenSoft
        )
    )

    Column(modifier = modifier.fillMaxWidth()) {
        steps.forEachIndexed { index, node ->
            val isCompleted = index < activeIndex || (index == activeIndex && currentStatus == OrderStatus.COLLECTED)
            val isCurrent = index == activeIndex && currentStatus != OrderStatus.COLLECTED
            val dotColor = when {
                isCompleted -> SuccessGreen
                isCurrent -> StatusBlue
                else -> Color(0xFFD1D5DB)
            }
            val lineColor = if (index < activeIndex) SuccessGreen else Color(0xFFE5E7EB)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(24.dp)
                        .fillMaxHeight()
                ) {
                    Spacer(Modifier.height(14.dp))
                    Box(
                        modifier = Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(dotColor)
                    )
                    if (index < steps.lastIndex) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .weight(1f)
                                .background(lineColor)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(bottom = if (index < steps.lastIndex) 18.dp else 0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (index <= activeIndex) node.iconBg else StatusGreySoft,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = node.icon,
                                contentDescription = node.title,
                                tint = if (index <= activeIndex) node.iconTint else TextMuted,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = node.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (index <= activeIndex) TextPrimary else TextMuted
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = node.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = if (index <= activeIndex) TextSecondary else TextMuted
                        )
                    }
                }
            }
        }
    }
}

/**
 * Pickup QR Pass card modeled after Screenshot 1 (QR pass aesthetic).
 */
@Composable
fun PickupQrPassCard(
    order: PrintOrder,
    modifier: Modifier = Modifier
) {
    val qrPayload = "PAPRGO|${order.orderNumber}|${order.pickupOtp}|${order.pickupTokenHash.take(16)}"
    val qrBitmap = remember(qrPayload) { QrCodeGenerator.generateQrBitmap(qrPayload, 440) }

    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "PICKUP QR PASS",
                style = MaterialTheme.typography.labelMedium,
                letterSpacing = 1.4.sp,
                fontWeight = FontWeight.Bold,
                color = ErrorRed
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "${order.shopName} • ${order.orderNumber}",
                style = MaterialTheme.typography.bodySmall,
                color = TextSecondary
            )
            Spacer(Modifier.height(16.dp))

            if (order.pickupTokenUsed) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SuccessGreenSoft,
                    border = BorderStroke(1.dp, SuccessGreen)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = SuccessGreen)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Collected • Single-Use Token Locked",
                            style = MaterialTheme.typography.titleSmall,
                            color = DarkGreenCollected
                        )
                    }
                }
            } else if (qrBitmap != null) {
                Box(
                    modifier = Modifier
                        .size(180.dp)
                        .border(2.dp, NavyPrimary, RoundedCornerShape(12.dp))
                        .background(Color.White, RoundedCornerShape(12.dp))
                        .padding(10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = qrBitmap,
                        contentDescription = "Pickup QR code for ${order.orderNumber}",
                        modifier = Modifier.size(160.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ActionOrangeSoft
                ) {
                    Text(
                        text = "OTP: ${order.pickupOtp}",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp,
                        color = Color(0xFFC25915),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                    )
                }
                if (order.rackLabel.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SuccessGreenSoft
                    ) {
                        Text(
                            text = order.rackLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = SuccessGreen,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
