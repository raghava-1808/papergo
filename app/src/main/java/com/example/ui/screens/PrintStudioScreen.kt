package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AppStrings
import com.example.core.BrandConfig
import com.example.core.PricingAndCapacityEngine
import com.example.core.PrintJobSpec
import com.example.data.PrintOrder
import com.example.data.PrintShop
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
import com.example.ui.viewmodel.PrintAiViewModel

@Composable
fun PrintStudioScreen(
    strings: AppStrings,
    shops: List<PrintShop>,
    selectedShopId: String,
    spec: PrintJobSpec,
    subscriptionPlan: String,
    aiViewModel: PrintAiViewModel,
    onSelectShop: (String) -> Unit,
    onUpdateSpec: ((PrintJobSpec) -> PrintJobSpec) -> Unit,
    onPlaceOrder: (PrintShop, String, (PrintOrder) -> Unit) -> Unit,
    onOrderPlacedNavigate: (PrintOrder) -> Unit
) {
    val context = LocalContext.current
    val selectedShop = shops.firstOrNull { it.id == selectedShopId } ?: shops.first()
    val quote = remember(spec, selectedShop, subscriptionPlan) {
        PricingAndCapacityEngine.calculateQuote(spec, selectedShop, subscriptionPlan)
    }
    var paymentMethod by remember { mutableStateOf("UPI") }
    var fileValidationNote by remember { mutableStateOf<String?>(null) }
    var showAiSheet by remember { mutableStateOf(false) }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val (name, sizeKb) = queryDocumentMetadata(context, uri)
            val ext = name.substringAfterLast('.', "PDF").uppercase()
            if (ext !in listOf("PDF", "JPG", "JPEG", "PNG")) {
                fileValidationNote = "Only PDF, JPG, JPEG, or PNG files are supported."
            } else if (sizeKb > BrandConfig.MAX_UPLOAD_SIZE_MB * 1024L) {
                fileValidationNote = "File exceeds ${BrandConfig.MAX_UPLOAD_SIZE_MB} MB upload limit."
            } else {
                fileValidationNote = null
                val estimatedPages = if (ext == "PDF") ((sizeKb / 65L).toInt().coerceIn(2, 120)) else 1
                onUpdateSpec {
                    it.copy(
                        documentName = name,
                        documentFormat = ext,
                        documentSizeKb = sizeKb.coerceAtLeast(24L),
                        pageCount = estimatedPages
                    )
                }
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            val (name, sizeKb) = queryDocumentMetadata(context, uri)
            fileValidationNote = null
            onUpdateSpec {
                it.copy(
                    documentName = name,
                    documentFormat = "JPG",
                    documentSizeKb = sizeKb.coerceAtLeast(180L),
                    pageCount = 1,
                    colorMode = if (selectedShop.supportedServices.contains("COLOR_PRINT")) "COLOR" else "BW"
                )
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBackground),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Print Studio",
                    style = MaterialTheme.typography.headlineSmall,
                    color = NavyPrimary
                )
                Text(
                    text = "Options tailored to ${selectedShop.name}",
                    style = MaterialTheme.typography.bodySmall,
                    color = TextSecondary
                )
            }
        }

        // Gemini AI Print Advisor Entry Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = NavyPrimary,
                border = BorderStroke(1.dp, ActionOrange.copy(alpha = 0.55f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showAiSheet = true }
                    .testTag("open_ai_advisor_card")
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = ActionOrangeSoft,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.AutoAwesome,
                                contentDescription = "Gemini Print Advisor",
                                tint = ActionOrange,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ask Gemini Print Advisor",
                            style = MaterialTheme.typography.titleSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Get smart paper, binding & cost tips tailored to ${selectedShop.name}",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.8f),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ActionOrange
                    ) {
                        Text(
                            text = "Try AI",
                            style = MaterialTheme.typography.labelMedium,
                            color = NavyDeep,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // Step 1: Document Upload
        item {
            StudioCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StepHeader(step = "1", title = "Document")
                    Surface(shape = RoundedCornerShape(8.dp), color = SuccessGreenSoft) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.Shield, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(12.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Private", style = MaterialTheme.typography.labelSmall, color = SuccessGreen, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceBackground,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(shape = RoundedCornerShape(10.dp), color = CardWhite, modifier = Modifier.size(40.dp)) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.Description, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(22.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = spec.documentName,
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${spec.documentFormat} • ${spec.documentSizeKb} KB • ${spec.pageCount} pages",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                if (fileValidationNote != null) {
                    Text(fileValidationNote!!, style = MaterialTheme.typography.bodySmall, color = ErrorRed)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { docPickerLauncher.launch(arrayOf("application/pdf", "image/jpeg", "image/png")) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pick_pdf_btn")
                    ) {
                        Icon(Icons.Filled.UploadFile, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick PDF", style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
                    }
                    OutlinedButton(
                        onClick = { photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("pick_photo_btn")
                    ) {
                        Icon(Icons.Filled.Image, contentDescription = null, tint = NavyPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Pick Photo", style = MaterialTheme.typography.labelLarge, color = NavyPrimary)
                    }
                }

                HorizontalDivider(color = BorderSubtle, thickness = 0.8.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Page Count", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                        Text("Adjust if needed", style = MaterialTheme.typography.bodySmall, color = TextMuted)
                    }
                    CountStepper(
                        value = spec.pageCount,
                        onDecrement = { if (spec.pageCount > 1) onUpdateSpec { it.copy(pageCount = it.pageCount - 1) } },
                        onIncrement = { onUpdateSpec { it.copy(pageCount = it.pageCount + 1) } },
                        decrementDesc = "Decrease pages",
                        incrementDesc = "Increase pages"
                    )
                }
            }
        }

        // Step 2: Shop Selector
        item {
            StudioCard {
                StepHeader(step = "2", title = "Print Shop")
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(shops.filter { it.openStatus != "CLOSED" }, key = { it.id }) { shop ->
                        val selected = shop.id == selectedShop.id
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selected) NavyPrimary else SurfaceBackground,
                            border = BorderStroke(1.dp, if (selected) NavyPrimary else BorderSubtle),
                            modifier = Modifier
                                .width(188.dp)
                                .clickable { onSelectShop(shop.id) }
                                .testTag("studio_shop_${shop.id}")
                        ) {
                            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = shop.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) Color.White else TextPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${shop.area} • ₹${shop.bwPricePerSide}/side",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (selected) ActionOrange else TextSecondary
                                )
                            }
                        }
                    }
                }
            }
        }

        // Step 3: Print Configuration
        item {
            StudioCard {
                StepHeader(step = "3", title = "Print Settings")

                Text("Colour Mode", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OptionPill(
                        label = "B&W • ₹${selectedShop.bwPricePerSide}/side",
                        selected = spec.colorMode == "BW",
                        onClick = { onUpdateSpec { it.copy(colorMode = "BW") } },
                        modifier = Modifier.weight(1f)
                    )
                    if (selectedShop.supportedServices.contains("COLOR_PRINT")) {
                        OptionPill(
                            label = "Colour • ₹${selectedShop.colorPricePerSide}/side",
                            selected = spec.colorMode == "COLOR",
                            onClick = { onUpdateSpec { it.copy(colorMode = "COLOR") } },
                            selectedBg = ActionOrange,
                            selectedFg = NavyDeep,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("Paper Size", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    selectedShop.supportedSizes.forEach { size ->
                        OptionPill(
                            label = size,
                            selected = spec.paperSize == size,
                            onClick = { onUpdateSpec { it.copy(paperSize = size) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("Orientation", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    listOf("PORTRAIT" to "Portrait", "LANDSCAPE" to "Landscape").forEach { (code, label) ->
                        OptionPill(
                            label = label,
                            selected = spec.orientation == code,
                            onClick = { onUpdateSpec { it.copy(orientation = code) } },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                if (selectedShop.supportsDuplex) {
                    HorizontalDivider(color = BorderSubtle, thickness = 0.8.dp)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Double-Sided (Duplex)", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                            Text(
                                text = "${quote.physicalSheets} sheets for ${quote.printableSides} sides",
                                style = MaterialTheme.typography.bodySmall,
                                color = SuccessGreen
                            )
                        }
                        Switch(
                            checked = spec.duplex,
                            onCheckedChange = { checked -> onUpdateSpec { it.copy(duplex = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = SuccessGreen)
                        )
                    }
                }

                HorizontalDivider(color = BorderSubtle, thickness = 0.8.dp)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Copies", style = MaterialTheme.typography.titleSmall, color = TextPrimary)
                    CountStepper(
                        value = spec.copies,
                        onDecrement = { if (spec.copies > 1) onUpdateSpec { it.copy(copies = it.copies - 1) } },
                        onIncrement = { onUpdateSpec { it.copy(copies = it.copies + 1) } },
                        decrementDesc = "Decrease copies",
                        incrementDesc = "Increase copies"
                    )
                }

                if (selectedShop.supportedServices.contains("SPIRAL_BINDING")) {
                    Text("Binding", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("NONE" to "None", "SPIRAL" to "Spiral ₹${selectedShop.spiralBindingPrice}", "SOFT_COVER" to "Soft Cover").forEach { (code, label) ->
                            OptionPill(
                                label = label,
                                selected = spec.bindingType == code,
                                onClick = { onUpdateSpec { it.copy(bindingType = code) } },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                if (selectedShop.supportedServices.contains("LAMINATION")) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Lamination (+₹${selectedShop.laminationPrice}/copy)", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                        Switch(
                            checked = spec.lamination,
                            onCheckedChange = { checked -> onUpdateSpec { it.copy(lamination = checked) } },
                            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = NavyPrimary)
                        )
                    }
                }

                OutlinedTextField(
                    value = spec.promoCode,
                    onValueChange = { code -> onUpdateSpec { it.copy(promoCode = code) } },
                    label = { Text("Promo Code (STUDENT15 / FIRST20)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NavyPrimary, unfocusedBorderColor = BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Step 4: Order Summary & Checkout
        item {
            StudioCard {
                StepHeader(step = "4", title = "Order Summary")

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ActionOrangeSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Schedule, contentDescription = null, tint = Color(0xFFC25915), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Estimated Ready in ~${quote.estimatedReadyMinutes} mins",
                                style = MaterialTheme.typography.labelLarge,
                                color = NavyPrimary
                            )
                            Text(
                                text = "${quote.queueMinutes}m queue • ${quote.machineSpeedPpm} ppm • non-guaranteed estimate",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                SummaryLine("Printing (${quote.printableSides} sides / ${quote.physicalSheets} sheets)", "₹${quote.printingSubtotalInr}")
                if (quote.finishingInr > 0) SummaryLine("Binding & Finishing", "₹${quote.finishingInr}")
                if (quote.discountInr > 0) SummaryLine("Discount", "-₹${quote.discountInr}", valueColor = SuccessGreen)
                SummaryLine("Platform Fee", "₹${quote.platformFeeInr}")
                SummaryLine("GST (5%)", "₹${quote.gstInr}")
                HorizontalDivider(color = BorderSubtle)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Total Payable", style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
                    Text("₹${quote.totalInr}", style = MaterialTheme.typography.headlineSmall, color = NavyPrimary)
                }

                Text("Payment Method", style = MaterialTheme.typography.labelMedium, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("UPI" to "UPI", "CARD" to "Card", "NET_BANKING" to "NetBanking").forEach { (code, label) ->
                        OptionPill(
                            label = label,
                            selected = paymentMethod == code,
                            onClick = { paymentMethod = code },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SuccessGreenSoft,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Lock, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "Auto-deleted 30 mins after pickup. Cancel anytime before printing starts.",
                            style = MaterialTheme.typography.labelSmall,
                            color = SuccessGreen
                        )
                    }
                }

                Button(
                    onClick = { onPlaceOrder(selectedShop, paymentMethod, onOrderPlacedNavigate) },
                    enabled = selectedShop.openStatus != "CLOSED",
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ActionOrange, contentColor = NavyDeep),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("place_order_pay_btn")
                ) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "${strings.payAndPlaceOrder} • ₹${quote.totalInr}",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    if (showAiSheet) {
        PrintAiAdvisorSheet(
            aiViewModel = aiViewModel,
            currentSpec = spec,
            selectedShop = selectedShop,
            onApplyRecommendation = { rec ->
                onUpdateSpec { current ->
                    current.copy(
                        colorMode = rec.colorMode,
                        paperSize = rec.paperSize,
                        duplex = rec.duplex,
                        orientation = rec.orientation,
                        bindingType = rec.bindingType,
                        lamination = rec.lamination
                    )
                }
            },
            onDismiss = { showAiSheet = false }
        )
    }
}

@Composable
private fun StudioCard(content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(1.dp, BorderSubtle),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun StepHeader(step: String, title: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            shape = CircleShape,
            color = NavyPrimary,
            modifier = Modifier.size(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Text(step, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = Color.White)
            }
        }
        Spacer(Modifier.width(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = NavyPrimary)
    }
}

@Composable
private fun OptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    selectedBg: Color = NavyPrimary,
    selectedFg: Color = Color.White
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) selectedBg else SurfaceBackground,
        border = BorderStroke(1.dp, if (selected) selectedBg else BorderSubtle),
        modifier = modifier
            .height(44.dp)
            .clickable(onClick = onClick)
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = if (selected) selectedFg else TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun CountStepper(
    value: Int,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    decrementDesc: String,
    incrementDesc: String
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceBackground,
        border = BorderStroke(1.dp, BorderSubtle)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onDecrement, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Filled.Remove, contentDescription = decrementDesc, tint = NavyPrimary, modifier = Modifier.size(18.dp))
            }
            Text(
                text = "$value",
                style = MaterialTheme.typography.titleMedium,
                color = NavyPrimary,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
            IconButton(onClick = onIncrement, modifier = Modifier.size(44.dp)) {
                Icon(Icons.Filled.Add, contentDescription = incrementDesc, tint = NavyPrimary, modifier = Modifier.size(18.dp))
            }
        }
    }
}

@Composable
private fun SummaryLine(label: String, value: String, valueColor: Color = TextPrimary) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
        Text(value, style = MaterialTheme.typography.labelLarge, color = valueColor)
    }
}

private fun queryDocumentMetadata(context: android.content.Context, uri: Uri): Pair<String, Long> {
    var name = "Selected_Document.pdf"
    var sizeKb = 512L
    try {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                if (sizeIdx >= 0) sizeKb = (cursor.getLong(sizeIdx) / 1024L).coerceAtLeast(1L)
            }
        }
    } catch (_: Exception) { }
    return name to sizeKb
}
