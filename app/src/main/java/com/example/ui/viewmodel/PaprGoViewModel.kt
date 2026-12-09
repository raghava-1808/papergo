package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AppLocalization
import com.example.core.AppStrings
import com.example.core.PrintJobSpec
import com.example.core.PricingAndCapacityEngine
import com.example.data.DeletionAuditLog
import com.example.data.FavouriteShop
import com.example.data.PaprGoRepository
import com.example.data.PickupRack
import com.example.data.PilotShopCatalog
import com.example.data.PrintMachine
import com.example.data.PrintOrder
import com.example.data.PrintShop
import com.example.data.SavedAddress
import com.example.data.ShopReview
import com.example.data.SupportTicket
import com.example.data.UserProfile
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class ShopSortOption(val label: String) {
    RECOMMENDED("Recommended"),
    NEAREST("Nearest"),
    LOWEST_PRICE("Lowest Price"),
    HIGHEST_RATING("Highest Rating"),
    EARLIEST_PICKUP("Earliest Pickup")
}

enum class WorkspaceMode(val label: String) {
    CUSTOMER("Customer App"),
    MERCHANT("Merchant Workshop"),
    ADMIN("Platform Admin")
}

data class LocationContext(
    val areaName: String = "Ramapuram",
    val city: String = "Chennai",
    val latitude: Double = 13.0317,
    val longitude: Double = 80.1817,
    val usingDeviceGps: Boolean = false
)

data class ShopFilterState(
    val query: String = "",
    val maxDistanceKm: Double = 25.0,
    val openOnly: Boolean = false,
    val serviceFilter: String? = null,
    val favouritesOnly: Boolean = false,
    val sortBy: ShopSortOption = ShopSortOption.RECOMMENDED
)

class PaprGoViewModel(
    private val repository: PaprGoRepository,
    val currentUserId: String
) : ViewModel() {

    private val _toastMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val toastMessage = _toastMessage.asSharedFlow()

    private val _location = MutableStateFlow(LocationContext())
    val location: StateFlow<LocationContext> = _location.asStateFlow()

    private val _filterState = MutableStateFlow(ShopFilterState())
    val filterState: StateFlow<ShopFilterState> = _filterState.asStateFlow()

    private val _printSpec = MutableStateFlow(PrintJobSpec())
    val printSpec: StateFlow<PrintJobSpec> = _printSpec.asStateFlow()

    private val _selectedShopId = MutableStateFlow(PilotShopCatalog.chennaiPilotShops.first().id)
    val selectedShopId: StateFlow<String> = _selectedShopId.asStateFlow()

    private val _workspaceMode = MutableStateFlow(WorkspaceMode.CUSTOMER)
    val workspaceMode: StateFlow<WorkspaceMode> = _workspaceMode.asStateFlow()

    val userProfile: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .toUiState("Failed to load profile")

    val strings: StateFlow<AppStrings> = userProfile
        .map { state ->
            val lang = (state as? UiState.Success)?.data?.preferredLanguage ?: "en"
            AppLocalization.forCode(lang)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), AppLocalization.English)

    val addresses: StateFlow<UiState<List<SavedAddress>>> = repository.observeAddresses(currentUserId)
        .toUiState("Failed to load addresses")

    val orders: StateFlow<UiState<List<PrintOrder>>> = repository.observeOrders(currentUserId)
        .toUiState("Failed to load orders")

    val favourites: StateFlow<UiState<List<FavouriteShop>>> = repository.observeFavourites(currentUserId)
        .toUiState("Failed to load favourites")

    val machines: StateFlow<UiState<List<PrintMachine>>> = repository.observeMachines(currentUserId)
        .toUiState("Failed to load machines")

    val racks: StateFlow<UiState<List<PickupRack>>> = repository.observeRacks(currentUserId)
        .toUiState("Failed to load racks")

    val supportTickets: StateFlow<UiState<List<SupportTicket>>> = repository.observeSupportTickets(currentUserId)
        .toUiState("Failed to load support tickets")

    val deletionLogs: StateFlow<UiState<List<DeletionAuditLog>>> = repository.observeDeletionLogs(currentUserId)
        .toUiState("Failed to load deletion audit logs")

    val myMerchantShops: StateFlow<UiState<List<PrintShop>>> = repository.observeMyMerchantShops(currentUserId)
        .toUiState("Failed to load merchant shops")

    val allShops: StateFlow<List<PrintShop>> = combine(
        repository.observeVerifiedShops(currentUserId).catch { emit(emptyList()) },
        myMerchantShops.map { (it as? UiState.Success)?.data ?: emptyList() }
    ) { verifiedRemote, myShops ->
        val merged = linkedMapOf<String, PrintShop>()
        PilotShopCatalog.chennaiPilotShops.forEach { merged[it.id] = it }
        verifiedRemote.forEach { merged[it.id] = it }
        myShops.forEach { merged[it.id] = it }
        merged.values.toList()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = PilotShopCatalog.chennaiPilotShops
    )

    val filteredShops: StateFlow<List<PrintShop>> = combine(
        allShops,
        _filterState,
        _location,
        favourites
    ) { shops, filter, loc, favState ->
        val favIds = (favState as? UiState.Success)?.data?.map { it.shopId }?.toSet() ?: emptySet()
        val matching = shops.filter { shop ->
            val dist = PricingAndCapacityEngine.straightLineKm(
                loc.latitude, loc.longitude, shop.latitude, shop.longitude
            )
            val matchesQuery = filter.query.isBlank() ||
                shop.name.contains(filter.query, ignoreCase = true) ||
                shop.area.contains(filter.query, ignoreCase = true) ||
                shop.address.contains(filter.query, ignoreCase = true)
            val matchesDistance = dist <= filter.maxDistanceKm
            val matchesOpen = !filter.openOnly || shop.openStatus != "CLOSED"
            val matchesService = filter.serviceFilter == null || shop.supportedServices.contains(filter.serviceFilter)
            val matchesFav = !filter.favouritesOnly || favIds.contains(shop.id)
            matchesQuery && matchesDistance && matchesOpen && matchesService && matchesFav
        }
        when (filter.sortBy) {
            ShopSortOption.NEAREST -> matching.sortedBy {
                PricingAndCapacityEngine.straightLineKm(loc.latitude, loc.longitude, it.latitude, it.longitude)
            }
            ShopSortOption.LOWEST_PRICE -> matching.sortedBy { it.bwPricePerSide }
            ShopSortOption.HIGHEST_RATING -> matching.sortedByDescending { it.rating }
            ShopSortOption.EARLIEST_PICKUP -> matching.sortedBy {
                if (it.openStatus == "CLOSED") 999L else it.estimatedPrepMinutes
            }
            ShopSortOption.RECOMMENDED -> matching.sortedByDescending { shop ->
                val dist = PricingAndCapacityEngine.straightLineKm(loc.latitude, loc.longitude, shop.latitude, shop.longitude)
                val openBonus = if (shop.openStatus == "OPEN") 2.0 else if (shop.openStatus == "BUSY") 0.8 else -5.0
                shop.rating + openBonus - (dist * 0.25)
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), PilotShopCatalog.chennaiPilotShops)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserId)
        }
    }

    fun selectShop(shopId: String) {
        _selectedShopId.value = shopId
        val shop = allShops.value.firstOrNull { it.id == shopId } ?: return
        val current = _printSpec.value
        val validSize = if (shop.supportedSizes.contains(current.paperSize)) current.paperSize else shop.supportedSizes.firstOrNull() ?: "A4"
        val validColor = if (current.colorMode == "COLOR" && !shop.supportedServices.contains("COLOR_PRINT")) "BW" else current.colorMode
        val validDuplex = current.duplex && shop.supportsDuplex
        val validBinding = if (current.bindingType != "NONE" && !shop.supportedServices.contains("SPIRAL_BINDING")) "NONE" else current.bindingType
        val validLamination = current.lamination && shop.supportedServices.contains("LAMINATION")
        _printSpec.value = current.copy(
            paperSize = validSize,
            colorMode = validColor,
            duplex = validDuplex,
            bindingType = validBinding,
            lamination = validLamination
        )
    }

    fun updatePrintSpec(transform: (PrintJobSpec) -> PrintJobSpec) {
        _printSpec.value = transform(_printSpec.value)
    }

    fun updateFilter(transform: (ShopFilterState) -> ShopFilterState) {
        _filterState.value = transform(_filterState.value)
    }

    fun setLocation(areaName: String, lat: Double, lon: Double, usingGps: Boolean = false) {
        _location.value = LocationContext(
            areaName = areaName,
            city = "Chennai",
            latitude = lat,
            longitude = lon,
            usingDeviceGps = usingGps
        )
    }

    fun setWorkspaceMode(mode: WorkspaceMode) {
        _workspaceMode.value = mode
    }

    fun setLanguage(langCode: String) {
        viewModelScope.launch {
            repository.updateProfilePreferences(currentUserId, preferredLanguage = langCode)
                .onSuccess { emitToast(if (langCode == "ta") "மொழி தமிழ் என மாற்றப்பட்டது" else "Language switched to English") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update language") }
        }
    }

    fun updateSubscriptionPlan(plan: String) {
        viewModelScope.launch {
            repository.updateProfilePreferences(currentUserId, subscriptionPlan = plan)
                .onSuccess { emitToast("Subscription updated to $plan") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update subscription") }
        }
    }

    fun verifyPhoneNumber(phone: String) {
        viewModelScope.launch {
            repository.updateProfilePreferences(currentUserId, phone = phone, phoneVerified = true)
                .onSuccess { emitToast("Mobile number verified for pickup alerts") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update phone") }
        }
    }

    fun completeContactVerification(
        email: String,
        emailVerified: Boolean,
        phone: String,
        phoneVerified: Boolean,
        onComplete: () -> Unit = {}
    ) {
        viewModelScope.launch {
            repository.updateProfilePreferences(
                userId = currentUserId,
                email = email,
                emailVerified = emailVerified,
                phone = phone,
                phoneVerified = phoneVerified
            ).onSuccess {
                emitToast("Email & mobile number verified!")
                onComplete()
            }.onFailure {
                emitToast(it.localizedMessage ?: "Failed to save verification details")
            }
        }
    }

    fun wipePreviousContactHistory(onDone: () -> Unit) {
        viewModelScope.launch {
            val user = com.google.firebase.Firebase.auth.currentUser
            val isPhoneOnlySignIn = user != null &&
                user.providerData.none { it.providerId == "google.com" } &&
                !user.phoneNumber.isNullOrBlank()
            if (!isPhoneOnlySignIn) {
                try {
                    if (user != null && user.providerData.any { it.providerId == "phone" }) {
                        try {
                            user.unlink("phone").await()
                        } catch (_: Exception) { }
                    }
                } catch (_: Exception) { }
                repository.ensureUserProfile(currentUserId)
                repository.clearSavedContactHistory(currentUserId)
            } else {
                repository.ensureUserProfile(currentUserId)
                val verifiedPhone = user?.phoneNumber.orEmpty()
                if (verifiedPhone.isNotBlank()) {
                    repository.updateProfilePreferences(
                        userId = currentUserId,
                        phone = verifiedPhone,
                        phoneVerified = true
                    )
                }
            }
            onDone()
        }
    }

    fun saveAddress(address: SavedAddress) {
        viewModelScope.launch {
            repository.saveAddress(currentUserId, address)
                .onSuccess { emitToast("Address saved") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to save address") }
        }
    }

    fun deleteAddress(addressId: String) {
        viewModelScope.launch {
            repository.deleteAddress(currentUserId, addressId)
                .onSuccess { emitToast("Address deleted") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to delete address") }
        }
    }

    fun toggleFavourite(shop: PrintShop, currentlyFav: Boolean) {
        viewModelScope.launch {
            repository.toggleFavourite(currentUserId, shop, currentlyFav)
                .onSuccess {
                    emitToast(if (currentlyFav) "Removed from favourites" else "Saved ${shop.name} to favourites")
                }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update favourites") }
        }
    }

    fun placePrintOrder(
        shop: PrintShop,
        paymentMethod: String,
        onOrderCreated: (PrintOrder) -> Unit
    ) {
        val spec = _printSpec.value
        val plan = (userProfile.value as? UiState.Success)?.data?.subscriptionPlan ?: "FREE"
        val quote = PricingAndCapacityEngine.calculateQuote(spec, shop, plan)
        val order = PrintOrder(
            userId = currentUserId,
            shopId = shop.id,
            shopName = shop.name,
            shopArea = shop.area,
            paymentMethod = paymentMethod,
            documentName = spec.documentName,
            documentFormat = spec.documentFormat,
            documentSizeKb = spec.documentSizeKb,
            pageCount = spec.pageCount.toLong(),
            copies = spec.copies.toLong(),
            colorMode = spec.colorMode,
            paperSize = spec.paperSize,
            duplex = spec.duplex,
            orientation = spec.orientation,
            bindingType = spec.bindingType,
            lamination = spec.lamination,
            subtotalInr = quote.printingSubtotalInr,
            finishingInr = quote.finishingInr,
            discountInr = quote.discountInr,
            platformFeeInr = quote.platformFeeInr,
            gstInr = quote.gstInr,
            totalInr = quote.totalInr,
            estimatedReadyMinutes = quote.estimatedReadyMinutes.toLong()
        )
        viewModelScope.launch {
            repository.placeOrder(currentUserId, order)
                .onSuccess { created ->
                    emitToast("Order ${created.orderNumber} confirmed! Payment verified.")
                    onOrderCreated(created)
                }
                .onFailure {
                    emitToast(it.localizedMessage ?: "Failed to place order")
                }
        }
    }

    fun updateOrderStatus(
        order: PrintOrder,
        newStatus: String,
        rackLabel: String? = null,
        rejectionReason: String? = null
    ) {
        viewModelScope.launch {
            repository.updateOrderStatus(
                userId = currentUserId,
                orderId = order.id,
                newStatus = newStatus,
                rackLabel = rackLabel,
                rejectionReason = rejectionReason
            ).onSuccess {
                emitToast("Order ${order.orderNumber} -> ${newStatus.replace('_', ' ')}")
                if (newStatus == "REJECTED" || newStatus == "CANCELLED") {
                    repository.executeDocumentDeletion(
                        userId = currentUserId,
                        order = order,
                        policyReason = "Immediate purge after ${newStatus.lowercase()}"
                    )
                }
            }.onFailure {
                emitToast(it.localizedMessage ?: "Status update failed")
            }
        }
    }

    fun trigger30MinDocumentDeletion(order: PrintOrder) {
        viewModelScope.launch {
            repository.executeDocumentDeletion(currentUserId, order)
                .onSuccess { emitToast("Document purged & deletion audit recorded") }
                .onFailure { emitToast(it.localizedMessage ?: "Deletion failed") }
        }
    }

    fun submitShopReview(shopId: String, orderId: String, rating: Int, comment: String) {
        val name = (userProfile.value as? UiState.Success)?.data?.fullName ?: "PaprGo User"
        viewModelScope.launch {
            repository.submitReview(
                userId = currentUserId,
                shopId = shopId,
                review = ShopReview(
                    userId = currentUserId,
                    authorName = name,
                    orderId = orderId,
                    rating = rating.toLong(),
                    comment = comment
                )
            ).onSuccess { emitToast("Review submitted! Thank you.") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to submit review") }
        }
    }

    fun submitSupportTicket(orderNumber: String, category: String, subject: String, message: String) {
        viewModelScope.launch {
            repository.submitSupportTicket(
                userId = currentUserId,
                ticket = SupportTicket(
                    userId = currentUserId,
                    orderNumber = orderNumber,
                    category = category,
                    subject = subject,
                    message = message
                )
            ).onSuccess { emitToast("Support ticket created") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to create ticket") }
        }
    }

    fun addMerchantMachine(machine: PrintMachine) {
        viewModelScope.launch {
            repository.addMachine(currentUserId, machine)
                .onSuccess { emitToast("Machine ${machine.brand} ${machine.model} added") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to add machine") }
        }
    }

    fun toggleMachineStatus(machine: PrintMachine) {
        val next = when (machine.status) {
            "ACTIVE" -> "MAINTENANCE"
            "MAINTENANCE" -> "OFFLINE"
            else -> "ACTIVE"
        }
        viewModelScope.launch {
            repository.updateMachineStatus(currentUserId, machine.id, next)
                .onSuccess { emitToast("${machine.model} set to $next") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update machine") }
        }
    }

    fun addRackCompartment(rackName: String, code: String) {
        viewModelScope.launch {
            repository.addRackCompartment(
                currentUserId,
                PickupRack(rackName = rackName, compartmentCode = code, status = "EMPTY")
            ).onSuccess { emitToast("Added compartment $rackName • $code") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to add compartment") }
        }
    }

    fun updateRackStatus(rack: PickupRack, status: String, orderNumber: String = "") {
        viewModelScope.launch {
            repository.updateRackStatus(currentUserId, rack.id, status, orderNumber)
                .onSuccess { emitToast("Compartment ${rack.compartmentCode} -> $status") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update rack") }
        }
    }

    fun registerMerchantShop(shop: PrintShop) {
        viewModelScope.launch {
            repository.registerMerchantShop(currentUserId, shop)
                .onSuccess { emitToast("${shop.name} submitted for admin verification") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to register shop") }
        }
    }

    fun verifyShopAsAdmin(shopId: String, verified: Boolean) {
        viewModelScope.launch {
            repository.verifyShopAsAdmin(shopId, verified)
                .onSuccess { emitToast(if (verified) "Shop verified and live!" else "Shop suspended") }
                .onFailure { emitToast(it.localizedMessage ?: "Admin verification requires admin role") }
        }
    }

    fun updateShopOpenStatus(shopId: String, status: String) {
        viewModelScope.launch {
            repository.updateShopOpenStatus(shopId, status)
                .onSuccess { emitToast("Shop status updated to $status") }
                .onFailure { emitToast(it.localizedMessage ?: "Failed to update shop status") }
        }
    }

    private fun emitToast(msg: String) {
        _toastMessage.tryEmit(msg)
    }

    private fun <T> Flow<T>.toUiState(errorFallback: String): StateFlow<UiState<T>> =
        this.map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w("PaprGoVM", errorFallback, rootError)
                emit(UiState.Error(rootError.message ?: errorFallback))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    companion object {
        private const val STOP_TIMEOUT_MS = 5000L
    }
}
