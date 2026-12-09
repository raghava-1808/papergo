package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class OrderStatus(val label: String) {
    ORDER_RECEIVED("Order Placed"),
    SHOP_ACCEPTED("Shop Accepted"),
    PRINTING_STARTED("Printing Started"),
    READY_FOR_PICKUP("Ready to Pickup"),
    COLLECTED("Collected"),
    REJECTED("Rejected"),
    CANCELLED("Cancelled");

    companion object {
        fun fromRaw(raw: String?): OrderStatus =
            entries.firstOrNull { it.name == raw } ?: ORDER_RECEIVED
    }
}

enum class PaymentStatus(val label: String) {
    PENDING("Pending"),
    CONFIRMED("Confirmed"),
    REFUND_PENDING("Refund Pending"),
    REFUNDED("Refunded");

    companion object {
        fun fromRaw(raw: String?): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: CONFIRMED
    }
}

enum class ShopOpenStatus(val label: String) {
    OPEN("Open Now"),
    BUSY("High Queue"),
    CLOSED("Closed");

    companion object {
        fun fromRaw(raw: String?): ShopOpenStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val fullName: String = "",
    val email: String = "",
    val emailVerified: Boolean = false,
    val phone: String = "",
    val phoneVerified: Boolean = false,
    val preferredLanguage: String = "en",
    val subscriptionPlan: String = "FREE",
    val acceptedTerms: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to userId,
            "username" to username,
            "fullName" to fullName,
            "email" to email.takeIf { it.isNotBlank() },
            "emailVerified" to emailVerified,
            "phone" to phone.takeIf { it.isNotBlank() },
            "phoneVerified" to phoneVerified,
            "preferredLanguage" to preferredLanguage,
            "subscriptionPlan" to subscriptionPlan,
            "acceptedTerms" to acceptedTerms,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class SavedAddress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val label: String = "Home",
    val street: String = "",
    val area: String = "Ramapuram",
    val city: String = "Chennai",
    val district: String = "Chennai",
    val state: String = "Tamil Nadu",
    val pincode: String = "600089",
    val landmark: String = "",
    val latitude: Double = 13.0317,
    val longitude: Double = 80.1817,
    val defaultAddress: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to userId,
            "label" to label,
            "street" to street.takeIf { it.isNotBlank() },
            "area" to area,
            "city" to city,
            "district" to district.takeIf { it.isNotBlank() },
            "state" to state,
            "pincode" to pincode,
            "landmark" to landmark.takeIf { it.isNotBlank() },
            "latitude" to latitude,
            "longitude" to longitude,
            "defaultAddress" to defaultAddress,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class PrintShop(
    @DocumentId val id: String = "",
    val ownerUserId: String = "",
    val name: String = "",
    val area: String = "",
    val city: String = "Chennai",
    val address: String = "",
    val pincode: String = "600089",
    val latitude: Double = 13.0317,
    val longitude: Double = 80.1817,
    val rating: Double = 4.6,
    val reviewCount: Long = 0L,
    val openStatus: String = "OPEN",
    val workingHours: String = "08:00 AM - 09:30 PM",
    val estimatedPrepMinutes: Long = 12L,
    val bwPricePerSide: Double = 1.5,
    val colorPricePerSide: Double = 8.0,
    val spiralBindingPrice: Double = 35.0,
    val laminationPrice: Double = 25.0,
    val supportedServices: List<String> = emptyList(),
    val supportedSizes: List<String> = listOf("A4"),
    val supportsDuplex: Boolean = true,
    val verified: Boolean = false,
    val dailyCapacitySides: Long = 5000L,
    val usedCapacitySides: Long = 800L,
    val imageKey: String = "ramapuram",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
    val pilotSample: Boolean = false
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "ownerUserId" to ownerUserId,
            "name" to name,
            "area" to area,
            "city" to city,
            "address" to address,
            "pincode" to pincode,
            "latitude" to latitude,
            "longitude" to longitude,
            "rating" to rating,
            "reviewCount" to reviewCount,
            "openStatus" to openStatus,
            "workingHours" to workingHours,
            "estimatedPrepMinutes" to estimatedPrepMinutes,
            "bwPricePerSide" to bwPricePerSide,
            "colorPricePerSide" to colorPricePerSide,
            "spiralBindingPrice" to spiralBindingPrice,
            "laminationPrice" to laminationPrice,
            "supportedServices" to supportedServices.take(12),
            "supportedSizes" to supportedSizes.take(8),
            "supportsDuplex" to supportsDuplex,
            "verified" to verified,
            "dailyCapacitySides" to dailyCapacitySides,
            "usedCapacitySides" to usedCapacitySides,
            "imageKey" to imageKey,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class PrintOrder(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val shopId: String = "",
    val shopName: String = "",
    val shopArea: String = "",
    val status: String = "ORDER_RECEIVED",
    val paymentStatus: String = "CONFIRMED",
    val paymentMethod: String = "UPI",
    val paymentRef: String = "",
    val documentName: String = "",
    val documentFormat: String = "PDF",
    val documentSizeKb: Long = 0L,
    val pageCount: Long = 1L,
    val copies: Long = 1L,
    val colorMode: String = "BW",
    val paperSize: String = "A4",
    val duplex: Boolean = false,
    val orientation: String = "PORTRAIT",
    val bindingType: String = "NONE",
    val lamination: Boolean = false,
    val subtotalInr: Double = 0.0,
    val finishingInr: Double = 0.0,
    val discountInr: Double = 0.0,
    val platformFeeInr: Double = 0.0,
    val gstInr: Double = 0.0,
    val totalInr: Double = 0.0,
    val estimatedReadyMinutes: Long = 10L,
    val rackLabel: String = "",
    val pickupTokenHash: String = "",
    val pickupOtp: String = "000000",
    val pickupTokenUsed: Boolean = false,
    val documentDeleted: Boolean = false,
    val rejectionReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to userId,
            "orderNumber" to orderNumber,
            "shopId" to shopId,
            "shopName" to shopName,
            "shopArea" to shopArea,
            "status" to status,
            "paymentStatus" to paymentStatus,
            "paymentMethod" to paymentMethod,
            "paymentRef" to paymentRef,
            "documentName" to documentName,
            "documentFormat" to documentFormat,
            "documentSizeKb" to documentSizeKb,
            "pageCount" to pageCount,
            "copies" to copies,
            "colorMode" to colorMode,
            "paperSize" to paperSize,
            "duplex" to duplex,
            "orientation" to orientation,
            "bindingType" to bindingType,
            "lamination" to lamination,
            "subtotalInr" to subtotalInr,
            "finishingInr" to finishingInr,
            "discountInr" to discountInr,
            "platformFeeInr" to platformFeeInr,
            "gstInr" to gstInr,
            "totalInr" to totalInr,
            "estimatedReadyMinutes" to estimatedReadyMinutes,
            "rackLabel" to rackLabel.takeIf { it.isNotBlank() },
            "pickupTokenHash" to pickupTokenHash,
            "pickupOtp" to pickupOtp,
            "pickupTokenUsed" to pickupTokenUsed,
            "documentDeleted" to documentDeleted,
            "rejectionReason" to rejectionReason.takeIf { it.isNotBlank() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class ShopReview(
    @DocumentId val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val orderId: String = "",
    val rating: Long = 5L,
    val comment: String = "",
    val published: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "authorName" to authorName,
        "orderId" to orderId,
        "rating" to rating,
        "comment" to comment,
        "published" to published,
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class FavouriteShop(
    @DocumentId val id: String = "",
    val userId: String = "",
    val shopId: String = "",
    val shopName: String = "",
    val area: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "shopId" to shopId,
        "shopName" to shopName,
        "area" to area,
        "createdAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class PrintMachine(
    @DocumentId val id: String = "",
    val userId: String = "",
    val brand: String = "",
    val model: String = "",
    val category: String = "Monochrome Laser MFP",
    val ratedPpm: Long = 40L,
    val actualPpm: Long = 30L,
    val supportsColor: Boolean = false,
    val supportsDuplex: Boolean = true,
    val supportsA3: Boolean = false,
    val status: String = "ACTIVE",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "brand" to brand,
        "model" to model,
        "category" to category,
        "ratedPpm" to ratedPpm,
        "actualPpm" to actualPpm,
        "supportsColor" to supportsColor,
        "supportsDuplex" to supportsDuplex,
        "supportsA3" to supportsA3,
        "status" to status,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp()
    )
}

@Keep
@IgnoreExtraProperties
data class PickupRack(
    @DocumentId val id: String = "",
    val userId: String = "",
    val rackName: String = "Rack A",
    val compartmentCode: String = "A1",
    val status: String = "EMPTY",
    val assignedOrderNumber: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to userId,
            "rackName" to rackName,
            "compartmentCode" to compartmentCode,
            "status" to status,
            "assignedOrderNumber" to assignedOrderNumber.takeIf { it.isNotBlank() },
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderNumber: String = "",
    val category: String = "Order Support",
    val subject: String = "",
    val message: String = "",
    val status: String = "OPEN",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> {
        val raw = mapOf<String, Any?>(
            "userId" to userId,
            "orderNumber" to orderNumber.takeIf { it.isNotBlank() },
            "category" to category,
            "subject" to subject,
            "message" to message,
            "status" to status,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        @Suppress("UNCHECKED_CAST")
        return raw.filterValues { it != null } as Map<String, Any>
    }
}

@Keep
@IgnoreExtraProperties
data class DeletionAuditLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val orderId: String = "",
    val orderNumber: String = "",
    val documentHash: String = "",
    val policyReason: String = "30-min post-collection auto-purge",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    fun toCreateMap(): Map<String, Any> = mapOf(
        "userId" to userId,
        "orderId" to orderId,
        "orderNumber" to orderNumber,
        "documentHash" to documentHash,
        "policyReason" to policyReason,
        "createdAt" to FieldValue.serverTimestamp()
    )
}

/**
 * Pilot Chennai sample shops for immediate discovery & end-to-end testing in the Ramapuram pilot zone.
 * Marked with pilotSample = true so they are clearly distinguished as pilot sample entries.
 */
object PilotShopCatalog {
    val chennaiPilotShops: List<PrintShop> = listOf(
        PrintShop(
            id = "pilot_ramapuram_balaji",
            ownerUserId = "pilot_merchant_1",
            name = "Sri Balaji Digital Xerox & Prints",
            area = "Ramapuram",
            city = "Chennai",
            address = "14 Bharathi Salai, Near SRM Easwari Gate, Ramapuram",
            pincode = "600089",
            latitude = 13.0324,
            longitude = 80.1795,
            rating = 4.8,
            reviewCount = 312,
            openStatus = "OPEN",
            workingHours = "07:30 AM - 10:00 PM",
            estimatedPrepMinutes = 9,
            bwPricePerSide = 1.25,
            colorPricePerSide = 7.0,
            spiralBindingPrice = 30.0,
            laminationPrice = 20.0,
            supportedServices = listOf("BW_PRINT", "COLOR_PRINT", "XEROX", "SPIRAL_BINDING", "LAMINATION", "SCANNING", "PROJECT_PRINT"),
            supportedSizes = listOf("A4", "A3", "LEGAL"),
            supportsDuplex = true,
            verified = true,
            dailyCapacitySides = 8000,
            usedCapacitySides = 1420,
            imageKey = "ramapuram",
            pilotSample = true
        ),
        PrintShop(
            id = "pilot_ramapuram_kaveri",
            ownerUserId = "pilot_merchant_2",
            name = "Kaveri Campus Print & Binding",
            area = "Ramapuram",
            city = "Chennai",
            address = "42 Mount Poonamallee High Rd, Ramapuram",
            pincode = "600089",
            latitude = 13.0301,
            longitude = 80.1842,
            rating = 4.6,
            reviewCount = 198,
            openStatus = "OPEN",
            workingHours = "08:00 AM - 09:30 PM",
            estimatedPrepMinutes = 12,
            bwPricePerSide = 1.50,
            colorPricePerSide = 8.0,
            spiralBindingPrice = 35.0,
            laminationPrice = 25.0,
            supportedServices = listOf("BW_PRINT", "COLOR_PRINT", "XEROX", "SPIRAL_BINDING", "LAMINATION", "STATIONERY"),
            supportedSizes = listOf("A4", "LEGAL"),
            supportsDuplex = true,
            verified = true,
            dailyCapacitySides = 5500,
            usedCapacitySides = 1900,
            imageKey = "guindy",
            pilotSample = true
        ),
        PrintShop(
            id = "pilot_guindy_printlab",
            ownerUserId = "pilot_merchant_3",
            name = "Guindy Tech Park Print Studio",
            area = "Guindy",
            city = "Chennai",
            address = "88 Anna Salai, Near Kathipara Flyover, Guindy",
            pincode = "600032",
            latitude = 13.0085,
            longitude = 80.2098,
            rating = 4.9,
            reviewCount = 425,
            openStatus = "OPEN",
            workingHours = "08:00 AM - 09:00 PM",
            estimatedPrepMinutes = 11,
            bwPricePerSide = 1.50,
            colorPricePerSide = 6.5,
            spiralBindingPrice = 40.0,
            laminationPrice = 25.0,
            supportedServices = listOf("BW_PRINT", "COLOR_PRINT", "PROJECT_PRINT", "SPIRAL_BINDING", "LAMINATION", "SCANNING"),
            supportedSizes = listOf("A4", "A3", "LEGAL"),
            supportsDuplex = true,
            verified = true,
            dailyCapacitySides = 12000,
            usedCapacitySides = 3100,
            imageKey = "guindy",
            pilotSample = true
        ),
        PrintShop(
            id = "pilot_vadapalani_metro",
            ownerUserId = "pilot_merchant_4",
            name = "Vadapalani Metro Xerox Hub",
            area = "Vadapalani",
            city = "Chennai",
            address = "21 Arcot Road, Opp Forum Vijaya Mall, Vadapalani",
            pincode = "600026",
            latitude = 13.0500,
            longitude = 80.2121,
            rating = 4.5,
            reviewCount = 164,
            openStatus = "BUSY",
            workingHours = "08:30 AM - 09:30 PM",
            estimatedPrepMinutes = 18,
            bwPricePerSide = 1.00,
            colorPricePerSide = 7.5,
            spiralBindingPrice = 30.0,
            laminationPrice = 20.0,
            supportedServices = listOf("BW_PRINT", "COLOR_PRINT", "XEROX", "SPIRAL_BINDING", "STATIONERY"),
            supportedSizes = listOf("A4", "A3"),
            supportsDuplex = true,
            verified = true,
            dailyCapacitySides = 7000,
            usedCapacitySides = 5200,
            imageKey = "ramapuram",
            pilotSample = true
        ),
        PrintShop(
            id = "pilot_annanagar_scholar",
            ownerUserId = "pilot_merchant_5",
            name = "Anna Nagar Scholar Prints",
            area = "Anna Nagar",
            city = "Chennai",
            address = "104 2nd Avenue, Anna Nagar West",
            pincode = "600040",
            latitude = 13.0850,
            longitude = 80.2101,
            rating = 4.7,
            reviewCount = 240,
            openStatus = "OPEN",
            workingHours = "08:00 AM - 08:30 PM",
            estimatedPrepMinutes = 14,
            bwPricePerSide = 1.75,
            colorPricePerSide = 8.5,
            spiralBindingPrice = 35.0,
            laminationPrice = 30.0,
            supportedServices = listOf("BW_PRINT", "COLOR_PRINT", "PROJECT_PRINT", "SPIRAL_BINDING", "LAMINATION", "SCANNING"),
            supportedSizes = listOf("A4", "A3", "LEGAL"),
            supportsDuplex = true,
            verified = true,
            dailyCapacitySides = 6000,
            usedCapacitySides = 1200,
            imageKey = "guindy",
            pilotSample = true
        ),
        PrintShop(
            id = "pilot_tambaram_classic",
            ownerUserId = "pilot_merchant_6",
            name = "Tambaram Classic Copy Centre",
            area = "Tambaram",
            city = "Chennai",
            address = "19 GST Road, Tambaram Sanatorium",
            pincode = "600047",
            latitude = 12.9249,
            longitude = 80.1180,
            rating = 4.4,
            reviewCount = 119,
            openStatus = "CLOSED",
            workingHours = "09:00 AM - 08:00 PM",
            estimatedPrepMinutes = 15,
            bwPricePerSide = 1.25,
            colorPricePerSide = 7.0,
            spiralBindingPrice = 25.0,
            laminationPrice = 20.0,
            supportedServices = listOf("BW_PRINT", "XEROX", "SPIRAL_BINDING"),
            supportedSizes = listOf("A4"),
            supportsDuplex = false,
            verified = true,
            dailyCapacitySides = 4000,
            usedCapacitySides = 0,
            imageKey = "ramapuram",
            pilotSample = true
        )
    )
}
