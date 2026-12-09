package com.example.data

import android.content.Context
import com.example.R
import com.example.core.QrCodeGenerator
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class PaprGoRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    // --- USER PROFILE ---

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        val path = "users/$userId"
        emitAll(
            db.collection("users").document(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    } else null
                }
                .catch { error ->
                    logStreamError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    suspend fun ensureUserProfile(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user mismatch." }
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val user = auth.currentUser
                val signedInPhone = user?.phoneNumber?.takeIf { it.isNotBlank() }.orEmpty()
                val signedInWithPhone = signedInPhone.isNotBlank()
                val displayName = user?.displayName?.takeIf { it.isNotBlank() }
                    ?: if (signedInWithPhone) "Customer ${signedInPhone.takeLast(4)}" else "PaprGo Customer"
                val rawHandle = (user?.email?.substringBefore("@")
                    ?: signedInPhone.takeLast(10).takeIf { it.isNotBlank() }
                    ?: displayName)
                    .lowercase()
                    .replace(Regex("[^a-z0-9_]"), "")
                    .take(20)
                    .ifBlank { "user_${uid.take(6)}" }
                val profile = UserProfile(
                    userId = uid,
                    username = rawHandle,
                    fullName = displayName.take(80),
                    email = "",
                    emailVerified = false,
                    phone = signedInPhone,
                    phoneVerified = signedInWithPhone,
                    preferredLanguage = "en",
                    subscriptionPlan = "FREE",
                    acceptedTerms = true
                )
                docRef.set(profile.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfilePreferences(
        userId: String,
        preferredLanguage: String? = null,
        subscriptionPlan: String? = null,
        email: String? = null,
        emailVerified: Boolean? = null,
        phone: String? = null,
        phoneVerified: Boolean? = null
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user update." }
            val updates = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
            if (preferredLanguage != null && preferredLanguage in listOf("en", "ta")) {
                updates["preferredLanguage"] = preferredLanguage
            }
            if (subscriptionPlan != null && subscriptionPlan in listOf("FREE", "STUDENT_PLUS", "PREMIUM", "BUSINESS")) {
                updates["subscriptionPlan"] = subscriptionPlan
            }
            if (email != null) {
                updates["email"] = email.trim().take(120)
            }
            if (emailVerified != null) {
                updates["emailVerified"] = emailVerified
            }
            if (phone != null) {
                updates["phone"] = phone.trim().take(20)
            }
            if (phoneVerified != null) {
                updates["phoneVerified"] = phoneVerified
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun clearSavedContactHistory(userId: String): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Refusing cross-user update." }
            db.collection("users").document(uid).update(
                mapOf(
                    "email" to "",
                    "emailVerified" to false,
                    "phone" to "",
                    "phoneVerified" to false,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- SAVED ADDRESSES ---

    fun observeAddresses(userId: String): Flow<List<SavedAddress>> = flow {
        val path = "users/$userId/addresses"
        emitAll(
            db.collection("users").document(userId).collection("addresses")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(SavedAddress::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun saveAddress(userId: String, address: SavedAddress): Result<Unit> {
        var path = "users/$userId/addresses"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("addresses").document()
            path = docRef.path
            docRef.set(address.copy(userId = uid).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAddress(userId: String, addressId: String): Result<Unit> {
        val path = "users/$userId/addresses/$addressId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("addresses").document(addressId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    // --- SHOPS ---

    fun observeVerifiedShops(userId: String): Flow<List<PrintShop>> = flow {
        val path = "shops"
        emitAll(
            db.collection("shops")
                .whereEqualTo("verified", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PrintShop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeMyMerchantShops(userId: String): Flow<List<PrintShop>> = flow {
        val path = "shops"
        emitAll(
            db.collection("shops")
                .whereEqualTo("ownerUserId", userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PrintShop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun registerMerchantShop(userId: String, shop: PrintShop): Result<String> {
        var path = "shops"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("shops").document()
            path = docRef.path
            val payload = shop.copy(ownerUserId = uid, verified = false).toCreateMap()
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun verifyShopAsAdmin(shopId: String, verified: Boolean): Result<Unit> {
        val path = "shops/$shopId"
        return try {
            requireUserId()
            db.collection("shops").document(shopId).update(
                mapOf(
                    "verified" to verified,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateShopOpenStatus(shopId: String, openStatus: String): Result<Unit> {
        val path = "shops/$shopId"
        return try {
            requireUserId()
            db.collection("shops").document(shopId).update(
                mapOf(
                    "openStatus" to openStatus,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- ORDERS ---

    fun observeOrders(userId: String): Flow<List<PrintOrder>> = flow {
        val path = "users/$userId/orders"
        emitAll(
            db.collection("users").document(userId).collection("orders")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(PrintOrder::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt ?: com.google.firebase.Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun placeOrder(userId: String, order: PrintOrder): Result<PrintOrder> {
        var path = "users/$userId/orders"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("orders").document()
            path = docRef.path
            val otp = Random.nextInt(100000, 999999).toString()
            val rawToken = "PAPRGO|${docRef.id}|$otp|${System.currentTimeMillis()}"
            val tokenHash = QrCodeGenerator.sha256Hex(rawToken)
            val orderNum = "PG-${Random.nextInt(1000, 9999)}"
            val payRef = "RZP_${Random.nextInt(100000, 999999)}"

            val finalOrder = order.copy(
                userId = uid,
                orderNumber = orderNum,
                status = "ORDER_RECEIVED",
                paymentStatus = "CONFIRMED",
                paymentRef = payRef,
                pickupTokenHash = tokenHash,
                pickupOtp = otp,
                pickupTokenUsed = false,
                documentDeleted = false
            )
            docRef.set(finalOrder.toCreateMap()).await()
            Result.success(finalOrder.copy(id = docRef.id))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateOrderStatus(
        userId: String,
        orderId: String,
        newStatus: String,
        rackLabel: String? = null,
        rejectionReason: String? = null
    ): Result<Unit> {
        val path = "users/$userId/orders/$orderId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val updates = mutableMapOf<String, Any>(
                "status" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!rackLabel.isNullOrBlank()) {
                updates["rackLabel"] = rackLabel
            }
            if (!rejectionReason.isNullOrBlank()) {
                updates["rejectionReason"] = rejectionReason
            }
            if (newStatus == "REJECTED" || newStatus == "CANCELLED") {
                updates["paymentStatus"] = "REFUND_PENDING"
            }
            if (newStatus == "COLLECTED") {
                updates["pickupTokenUsed"] = true
            }
            db.collection("users").document(uid).collection("orders").document(orderId)
                .update(updates)
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Completes the 30-minute post-collection document deletion event and records an immutable audit log
     * without retaining any document content.
     */
    suspend fun executeDocumentDeletion(
        userId: String,
        order: PrintOrder,
        policyReason: String = "30-min post-collection auto-purge"
    ): Result<Unit> {
        val orderPath = "users/$userId/orders/${order.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val batch = db.batch()
            val orderRef = db.collection("users").document(uid).collection("orders").document(order.id)
            batch.update(
                orderRef,
                mapOf(
                    "documentDeleted" to true,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            val logRef = db.collection("users").document(uid).collection("deletion_logs").document()
            val log = DeletionAuditLog(
                userId = uid,
                orderId = order.id,
                orderNumber = order.orderNumber,
                documentHash = QrCodeGenerator.sha256Hex("${order.id}:${order.documentName}"),
                policyReason = policyReason
            )
            batch.set(logRef, log.toCreateMap())
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, orderPath)
            Result.failure(e)
        }
    }

    // --- FAVOURITES ---

    fun observeFavourites(userId: String): Flow<List<FavouriteShop>> = flow {
        val path = "users/$userId/favourites"
        emitAll(
            db.collection("users").document(userId).collection("favourites")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(FavouriteShop::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun toggleFavourite(userId: String, shop: PrintShop, currentlyFavourite: Boolean): Result<Unit> {
        val path = "users/$userId/favourites/${shop.id}"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("favourites").document(shop.id)
            if (currentlyFavourite) {
                docRef.delete().await()
            } else {
                val fav = FavouriteShop(
                    userId = uid,
                    shopId = shop.id,
                    shopName = shop.name,
                    area = shop.area
                )
                docRef.set(fav.toCreateMap()).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- MERCHANT MACHINES & RACKS ---

    fun observeMachines(userId: String): Flow<List<PrintMachine>> = flow {
        val path = "users/$userId/machines"
        emitAll(
            db.collection("users").document(userId).collection("machines")
                .snapshots()
                .map { it.toObjects(PrintMachine::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addMachine(userId: String, machine: PrintMachine): Result<Unit> {
        var path = "users/$userId/machines"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("machines").document()
            path = docRef.path
            docRef.set(machine.copy(userId = uid).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateMachineStatus(userId: String, machineId: String, status: String): Result<Unit> {
        val path = "users/$userId/machines/$machineId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("machines").document(machineId)
                .update(mapOf("status" to status, "updatedAt" to FieldValue.serverTimestamp()))
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    fun observeRacks(userId: String): Flow<List<PickupRack>> = flow {
        val path = "users/$userId/racks"
        emitAll(
            db.collection("users").document(userId).collection("racks")
                .snapshots()
                .map { it.toObjects(PickupRack::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun addRackCompartment(userId: String, rack: PickupRack): Result<Unit> {
        var path = "users/$userId/racks"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("racks").document()
            path = docRef.path
            docRef.set(rack.copy(userId = uid).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateRackStatus(
        userId: String,
        rackId: String,
        status: String,
        assignedOrderNumber: String = ""
    ): Result<Unit> {
        val path = "users/$userId/racks/$rackId"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            db.collection("users").document(uid).collection("racks").document(rackId)
                .update(
                    mapOf(
                        "status" to status,
                        "assignedOrderNumber" to assignedOrderNumber,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- REVIEWS ---

    fun observeShopReviews(userId: String, shopId: String): Flow<List<ShopReview>> = flow {
        val path = "shops/$shopId/reviews"
        emitAll(
            db.collection("shops").document(shopId).collection("reviews")
                .whereEqualTo("published", true)
                .snapshots()
                .map { it.toObjects(ShopReview::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun submitReview(userId: String, shopId: String, review: ShopReview): Result<Unit> {
        var path = "shops/$shopId/reviews"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("shops").document(shopId).collection("reviews").document()
            path = docRef.path
            docRef.set(review.copy(userId = uid, published = true).toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- SUPPORT & DELETION LOGS ---

    fun observeSupportTickets(userId: String): Flow<List<SupportTicket>> = flow {
        val path = "users/$userId/support_tickets"
        emitAll(
            db.collection("users").document(userId).collection("support_tickets")
                .snapshots()
                .map { it.toObjects(SupportTicket::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    suspend fun submitSupportTicket(userId: String, ticket: SupportTicket): Result<Unit> {
        var path = "users/$userId/support_tickets"
        return try {
            val uid = requireUserId()
            check(uid == userId)
            val docRef = db.collection("users").document(uid).collection("support_tickets").document()
            path = docRef.path
            docRef.set(ticket.copy(userId = uid, status = "OPEN").toCreateMap()).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    fun observeDeletionLogs(userId: String): Flow<List<DeletionAuditLog>> = flow {
        val path = "users/$userId/deletion_logs"
        emitAll(
            db.collection("users").document(userId).collection("deletion_logs")
                .snapshots()
                .map { it.toObjects(DeletionAuditLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    logStreamError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private fun logStreamError(
        error: Throwable,
        op: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val toLog = firestoreError ?: error
        if (auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(toLog, op, path)
        }
    }
}
