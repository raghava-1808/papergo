package com.example.core

import com.example.data.PrintShop
import kotlin.math.atan2
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

data class PrintJobSpec(
    val documentName: String = "Semester_Project_Report.pdf",
    val documentFormat: String = "PDF",
    val documentSizeKb: Long = 1420L,
    val pageCount: Int = 24,
    val copies: Int = 2,
    val colorMode: String = "BW",        // "BW" | "COLOR"
    val paperSize: String = "A4",        // "A4" | "A3" | "LEGAL"
    val duplex: Boolean = true,
    val orientation: String = "PORTRAIT",// "PORTRAIT" | "LANDSCAPE"
    val bindingType: String = "NONE",    // "NONE" | "SPIRAL" | "SOFT_COVER"
    val lamination: Boolean = false,
    val promoCode: String = ""
)

data class PrintQuote(
    val printableSides: Int,
    val physicalSheets: Int,
    val printingSubtotalInr: Double,
    val finishingInr: Double,
    val discountInr: Double,
    val platformFeeInr: Double,
    val gstInr: Double,
    val totalInr: Double,
    val estimatedReadyMinutes: Int,
    val queueMinutes: Int,
    val printingMinutes: Int,
    val finishingMinutes: Int,
    val machineSpeedPpm: Int
)

object PricingAndCapacityEngine {

    fun calculateQuote(
        spec: PrintJobSpec,
        shop: PrintShop,
        subscriptionPlan: String = "FREE"
    ): PrintQuote {
        val safePages = spec.pageCount.coerceIn(1, 5000)
        val safeCopies = spec.copies.coerceIn(1, 500)
        val printableSides = safePages * safeCopies
        val sheetsPerCopy = if (spec.duplex && shop.supportsDuplex) {
            ceil(safePages / 2.0).toInt()
        } else {
            safePages
        }
        val physicalSheets = sheetsPerCopy * safeCopies

        val sizeMultiplier = when (spec.paperSize) {
            "A3" -> 1.8
            "LEGAL" -> 1.2
            else -> 1.0
        }
        val baseRate = if (spec.colorMode == "COLOR") shop.colorPricePerSide else shop.bwPricePerSide
        val duplexDiscount = if (spec.duplex && shop.supportsDuplex) 0.92 else 1.0
        val printingSubtotal = round2(printableSides * baseRate * sizeMultiplier * duplexDiscount)

        var finishing = 0.0
        if (spec.bindingType == "SPIRAL") finishing += shop.spiralBindingPrice * safeCopies
        if (spec.bindingType == "SOFT_COVER") finishing += (shop.spiralBindingPrice + 25.0) * safeCopies
        if (spec.lamination) finishing += shop.laminationPrice * safeCopies
        finishing = round2(finishing)

        val gross = printingSubtotal + finishing
        val promo = spec.promoCode.trim().uppercase()
        var discount = 0.0
        when {
            promo == "STUDENT15" || subscriptionPlan == "STUDENT_PLUS" -> discount = round2(gross * 0.15)
            promo == "FIRST20" -> discount = minOf(20.0, round2(gross * 0.20))
            promo == "RAMAPURAM10" -> discount = round2(gross * 0.10)
            printableSides >= 100 -> discount = round2(gross * 0.05) // bulk order automatic 5%
        }
        discount = minOf(discount, gross)

        val platformFee = if (subscriptionPlan == "PREMIUM") 0.0 else BrandConfig.PLATFORM_FEE_INR
        val taxable = (gross - discount + platformFee).coerceAtLeast(0.0)
        val gst = round2(taxable * 0.05) // 5% composite print service estimate
        val total = round2(taxable + gst)

        // Production capacity & printing-time calculation (Section 7.2)
        val actualMachinePpm = if (spec.colorMode == "COLOR") 18 else 30
        val queueMinutes = when (shop.openStatus) {
            "BUSY" -> 8
            "CLOSED" -> 30
            else -> 2
        }
        val filePrepAndSetupMinutes = 3
        val printingMinutes = ceil(printableSides.toDouble() / actualMachinePpm.toDouble()).toInt().coerceAtLeast(1)
        val finishingMinutes = (if (spec.bindingType != "NONE") 3 else 0) + (if (spec.lamination) 2 else 0)
        val qaMinutes = 1
        val estimatedReady = queueMinutes + filePrepAndSetupMinutes + printingMinutes + finishingMinutes + qaMinutes

        return PrintQuote(
            printableSides = printableSides,
            physicalSheets = physicalSheets,
            printingSubtotalInr = printingSubtotal,
            finishingInr = finishing,
            discountInr = discount,
            platformFeeInr = platformFee,
            gstInr = gst,
            totalInr = total,
            estimatedReadyMinutes = estimatedReady,
            queueMinutes = queueMinutes,
            printingMinutes = printingMinutes,
            finishingMinutes = finishingMinutes,
            machineSpeedPpm = actualMachinePpm
        )
    }

    /**
     * Straight-line Haversine distance in km (explicitly distinguished from road distance per Section 12).
     */
    fun straightLineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) *
            sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return ((r * c) * 10.0).roundToInt() / 10.0
    }

    fun estimatedRoadKm(straightKm: Double): Double =
        ((straightKm * 1.28) * 10.0).roundToInt() / 10.0

    fun estimatedDriveMinutes(roadKm: Double): Int =
        ceil((roadKm / 22.0) * 60.0).toInt().coerceAtLeast(3)

    private fun round2(value: Double): Double = (value * 100.0).roundToInt() / 100.0
}
