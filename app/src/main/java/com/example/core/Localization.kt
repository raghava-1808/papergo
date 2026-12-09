package com.example.core

data class AppStrings(
    val langCode: String,
    val tagline: String,
    val greetingPrefix: String,
    val searchPlaceholder: String,
    val quickUploadTitle: String,
    val quickUploadSubtitle: String,
    val nearbyShopsTitle: String,
    val servicesTitle: String,
    val recentOrdersTitle: String,
    val retentionBadge: String,
    val navHome: String,
    val navShops: String,
    val navPrint: String,
    val navOrders: String,
    val navProfile: String,
    val orderReceived: String,
    val shopAccepted: String,
    val printingStarted: String,
    val readyForPickup: String,
    val collected: String,
    val rejected: String,
    val cancelled: String,
    val pickupPassTitle: String,
    val payAndPlaceOrder: String,
    val supportShortcut: String
)

object AppLocalization {
    val English = AppStrings(
        langCode = "en",
        tagline = BrandConfig.TAGLINE,
        greetingPrefix = "Vanakkam",
        searchPlaceholder = "Search Xerox, binding, Ramapuram...",
        quickUploadTitle = "Upload & Print in Minutes",
        quickUploadSubtitle = "PDF, JPG, PNG • Print nearby & pick up fast",
        nearbyShopsTitle = "Verified Shops Near You",
        servicesTitle = "Printing & Document Services",
        recentOrdersTitle = "Active Print Orders",
        retentionBadge = "30-Min Post-Pickup Auto-Delete",
        navHome = "Home",
        navShops = "Shops",
        navPrint = "Print",
        navOrders = "Orders",
        navProfile = "Profile",
        orderReceived = "Order Placed",
        shopAccepted = "Shop Accepted",
        printingStarted = "Printing Started",
        readyForPickup = "Ready to Pickup",
        collected = "Collected",
        rejected = "Rejected",
        cancelled = "Cancelled",
        pickupPassTitle = "SINGLE-USE PICKUP QR PASS",
        payAndPlaceOrder = "Pay & Place Pickup Order",
        supportShortcut = "Help & Support"
    )

    val Tamil = AppStrings(
        langCode = "ta",
        tagline = "நீங்கள் வருவதற்கு முன் பிரிண்ட் தயாராகும்.",
        greetingPrefix = "வணக்கம்",
        searchPlaceholder = "ஜெராக்ஸ், பைண்டிங், ராமாபுரம் தேடு...",
        quickUploadTitle = "ஆவணத்தை பதிவேற்றி பிரிண்ட் செய்க",
        quickUploadSubtitle = "PDF, JPG, PNG • அருகிலுள்ள கடையில் விரைவாக பிரிண்ட்",
        nearbyShopsTitle = "அருகிலுள்ள பிரிண்டிங் கடைகள்",
        servicesTitle = "பிரிண்டிங் & ஆவண சேவைகள்",
        recentOrdersTitle = "செயலில் உள்ள ஆர்டர்கள்",
        retentionBadge = "பெற்ற 30 நிமிடத்தில் கோப்பு நீக்கம்",
        navHome = "முகப்பு",
        navShops = "கடைகள்",
        navPrint = "பிரிண்ட்",
        navOrders = "ஆர்டர்கள்",
        navProfile = "சுயவிவரம்",
        orderReceived = "ஆர்டர் பெறப்பட்டது",
        shopAccepted = "கடை ஏற்றுக்கொண்டது",
        printingStarted = "அச்சிடல் தொடங்கியது",
        readyForPickup = "எடுக்கத் தயார்",
        collected = "பெறப்பட்டது",
        rejected = "நிராகரிக்கப்பட்டது",
        cancelled = "ரத்து செய்யப்பட்டது",
        pickupPassTitle = "ஒருமுறை பயன்படுத்தும் QR பாஸ்",
        payAndPlaceOrder = "செலுத்தி ஆர்டர் செய்க",
        supportShortcut = "உதவி மையம்"
    )

    fun forCode(code: String): AppStrings = if (code == "ta") Tamil else English
}
