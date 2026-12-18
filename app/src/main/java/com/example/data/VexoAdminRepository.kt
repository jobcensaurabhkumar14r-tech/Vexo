package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import kotlin.math.abs
import kotlin.math.roundToLong

class VexoAdminRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("Admin must sign in with Google before accessing Firestore.")
    }

    private fun userRoot(uid: String) = db.collection("users").document(uid)

    private fun <T> Flow<T>.handleObserveError(
        uid: String,
        operation: OperationType,
        path: String
    ): Flow<T> = catch { error ->
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, operation, path)
        }
        throw error
    }

    // --- BOOTSTRAP ADMIN PROFILE & SETTINGS ---

    suspend fun ensureWorkspaceInitialized(displayName: String, email: String): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val profileRef = userRoot(uid)
            path = profileRef.path
            val profileSnap = profileRef.get().await()
            if (!profileSnap.exists()) {
                val safeName = displayName.trim().ifBlank { "VEXO Admin" }.take(100)
                val safeEmail = email.trim().take(150)
                profileRef.set(
                    mapOf(
                        "uid" to uid,
                        "name" to safeName,
                        "email" to safeEmail,
                        "preferredLanguage" to AdminLanguage.EN.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            val settingsRef = profileRef.collection("config").document("admin_settings")
            path = settingsRef.path
            val settingsSnap = settingsRef.get().await()
            if (!settingsSnap.exists()) {
                settingsRef.set(
                    mapOf(
                        "cashEnabled" to true,
                        "commissionBasis" to CommissionBasis.SUBTOTAL.name,
                        "adminPercent" to 40L,
                        "providerPercent" to 60L,
                        "taxPercent" to 0.0,
                        "gatewayFeePercent" to 0.0,
                        "preferredLanguage" to AdminLanguage.EN.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- REALTIME OBSERVATION FLOWS ---

    fun observeSettings(userId: String): Flow<AdminSettings> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/config/admin_settings"
        emitAll(
            userRoot(userId).collection("config").document("admin_settings")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObject(
                        AdminSettings::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ) ?: AdminSettings()
                }
                .handleObserveError(userId, OperationType.GET, path)
        )
    }

    fun observeServices(userId: String): Flow<List<SolarService>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/services"
        emitAll(
            userRoot(userId).collection("services")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SolarService::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleObserveError(userId, OperationType.LIST, path)
        )
    }

    fun observeProviders(userId: String): Flow<List<ServiceProvider>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/providers"
        emitAll(
            userRoot(userId).collection("providers")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ServiceProvider::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleObserveError(userId, OperationType.LIST, path)
        )
    }

    fun observeBookings(userId: String): Flow<List<SolarBooking>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/bookings"
        emitAll(
            userRoot(userId).collection("bookings")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SolarBooking::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleObserveError(userId, OperationType.LIST, path)
        )
    }

    fun observeLedger(userId: String): Flow<List<CommissionLedgerEntry>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/commissionLedger"
        emitAll(
            userRoot(userId).collection("commissionLedger")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CommissionLedgerEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleObserveError(userId, OperationType.LIST, path)
        )
    }

    fun observeSupportTickets(userId: String): Flow<List<SupportTicket>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/supportTickets"
        emitAll(
            userRoot(userId).collection("supportTickets")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        SupportTicket::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .handleObserveError(userId, OperationType.LIST, path)
        )
    }

    // --- SETTINGS MUTATIONS ---

    suspend fun updateSettings(
        cashEnabled: Boolean,
        commissionBasis: CommissionBasis,
        taxPercent: Double,
        gatewayFeePercent: Double,
        preferredLanguage: AdminLanguage
    ): Result<Unit> {
        var path = "users/config/admin_settings"
        return try {
            val uid = requireUserId()
            val ref = userRoot(uid).collection("config").document("admin_settings")
            path = ref.path
            val safeTax = taxPercent.coerceIn(0.0, 50.0)
            val safeGateway = gatewayFeePercent.coerceIn(0.0, 20.0)
            val snap = ref.get().await()
            if (snap.exists()) {
                ref.update(
                    mapOf(
                        "cashEnabled" to cashEnabled,
                        "commissionBasis" to commissionBasis.name,
                        "adminPercent" to 40L,
                        "providerPercent" to 60L,
                        "taxPercent" to safeTax,
                        "gatewayFeePercent" to safeGateway,
                        "preferredLanguage" to preferredLanguage.name,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                ref.set(
                    mapOf(
                        "cashEnabled" to cashEnabled,
                        "commissionBasis" to commissionBasis.name,
                        "adminPercent" to 40L,
                        "providerPercent" to 60L,
                        "taxPercent" to safeTax,
                        "gatewayFeePercent" to safeGateway,
                        "preferredLanguage" to preferredLanguage.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- SERVICE CATALOG MUTATIONS ---

    suspend fun saveService(
        existingId: String?,
        title: String,
        category: ServiceCategory,
        description: String,
        active: Boolean,
        quoteRequired: Boolean,
        baseCharge: Double,
        perPanelCharge: Double,
        perKwCharge: Double,
        extraAccessCharge: Double
    ): Result<Unit> {
        var path = "users/services"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim()
            require(cleanTitle.length in 2..100) { "Service title must be between 2 and 100 characters." }
            val cleanDesc = description.trim().take(500)
            val col = userRoot(uid).collection("services")
            if (existingId.isNullOrBlank()) {
                val docRef = col.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "title" to cleanTitle,
                        "category" to category.name,
                        "description" to cleanDesc,
                        "active" to active,
                        "quoteRequired" to quoteRequired,
                        "baseCharge" to baseCharge.coerceIn(0.0, 1_000_000.0),
                        "perPanelCharge" to perPanelCharge.coerceIn(0.0, 100_000.0),
                        "perKwCharge" to perKwCharge.coerceIn(0.0, 100_000.0),
                        "extraAccessCharge" to extraAccessCharge.coerceIn(0.0, 100_000.0),
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = col.document(existingId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "category" to category.name,
                        "description" to cleanDesc,
                        "active" to active,
                        "quoteRequired" to quoteRequired,
                        "baseCharge" to baseCharge.coerceIn(0.0, 1_000_000.0),
                        "perPanelCharge" to perPanelCharge.coerceIn(0.0, 100_000.0),
                        "perKwCharge" to perKwCharge.coerceIn(0.0, 100_000.0),
                        "extraAccessCharge" to extraAccessCharge.coerceIn(0.0, 100_000.0),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleServiceActive(serviceId: String, active: Boolean): Result<Unit> {
        var path = "users/services/$serviceId"
        return try {
            val uid = requireUserId()
            require(serviceId.isNotBlank()) { "Service ID must not be blank" }
            val docRef = userRoot(uid).collection("services").document(serviceId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "active" to active,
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

    suspend fun initializeStandardCatalog(): Result<Unit> {
        var path = "users/services"
        return try {
            val uid = requireUserId()
            val col = userRoot(uid).collection("services")
            path = col.path
            val batch = db.batch()
            val defaults = listOf(
                mapOf(
                    "title" to "Solar Panel Cleaning (Residential)",
                    "category" to ServiceCategory.RESIDENTIAL.name,
                    "description" to "Base visit + panel/kW slab pricing for homes & rooftops with soft brush cleaning.",
                    "active" to true,
                    "quoteRequired" to false,
                    "baseCharge" to 200.0,
                    "perPanelCharge" to 30.0,
                    "perKwCharge" to 0.0,
                    "extraAccessCharge" to 100.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "title" to "Solar Panel Cleaning (Commercial)",
                    "category" to ServiceCategory.COMMERCIAL.name,
                    "description" to "Shops, offices & commercial roofs priced by panel/kW slab or admin estimate.",
                    "active" to true,
                    "quoteRequired" to false,
                    "baseCharge" to 500.0,
                    "perPanelCharge" to 25.0,
                    "perKwCharge" to 40.0,
                    "extraAccessCharge" to 250.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "title" to "Society & Industrial Solar Plant",
                    "category" to ServiceCategory.SOCIETY_INDUSTRIAL.name,
                    "description" to "Multi-block housing societies and factories with site inspection and custom quotation.",
                    "active" to true,
                    "quoteRequired" to true,
                    "baseCharge" to 1500.0,
                    "perPanelCharge" to 20.0,
                    "perKwCharge" to 35.0,
                    "extraAccessCharge" to 500.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ),
                mapOf(
                    "title" to "Custom Solar Service",
                    "category" to ServiceCategory.CUSTOM.name,
                    "description" to "Custom site cleaning, bird-netting check, or specialized access reviewed by Admin.",
                    "active" to true,
                    "quoteRequired" to true,
                    "baseCharge" to 300.0,
                    "perPanelCharge" to 0.0,
                    "perKwCharge" to 0.0,
                    "extraAccessCharge" to 0.0,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            defaults.forEach { payload ->
                batch.set(col.document(), payload)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    // --- SERVICE PROVIDER MUTATIONS ---

    suspend fun saveProvider(
        existingId: String?,
        name: String,
        phone: String,
        serviceAreas: String,
        payoutDetailsReference: String,
        verificationStatus: VerificationStatus,
        active: Boolean
    ): Result<Unit> {
        var path = "users/providers"
        return try {
            val uid = requireUserId()
            val cleanName = name.trim()
            val cleanPhone = phone.trim()
            require(cleanName.length in 2..100) { "Provider name must be between 2 and 100 characters." }
            require(cleanPhone.length in 6..25) { "Valid phone number is required." }
            val col = userRoot(uid).collection("providers")
            if (existingId.isNullOrBlank()) {
                val docRef = col.document()
                path = docRef.path
                docRef.set(
                    mapOf(
                        "name" to cleanName,
                        "phone" to cleanPhone,
                        "serviceAreas" to serviceAreas.trim().take(200),
                        "active" to active,
                        "verificationStatus" to verificationStatus.name,
                        "payoutDetailsReference" to payoutDetailsReference.trim().take(120),
                        "rating" to 5.0,
                        "completedJobs" to 0L,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                val docRef = col.document(existingId)
                path = docRef.path
                docRef.update(
                    mapOf(
                        "name" to cleanName,
                        "phone" to cleanPhone,
                        "serviceAreas" to serviceAreas.trim().take(200),
                        "active" to active,
                        "verificationStatus" to verificationStatus.name,
                        "payoutDetailsReference" to payoutDetailsReference.trim().take(120),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProviderStatus(
        providerId: String,
        verificationStatus: VerificationStatus,
        active: Boolean
    ): Result<Unit> {
        var path = "users/providers/$providerId"
        return try {
            val uid = requireUserId()
            require(providerId.isNotBlank()) { "Provider ID must not be blank" }
            val docRef = userRoot(uid).collection("providers").document(providerId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "verificationStatus" to verificationStatus.name,
                    "active" to active,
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

    // --- BOOKING & DISPATCH MUTATIONS ---

    suspend fun createBooking(
        customerName: String,
        customerPhone: String,
        serviceId: String,
        serviceTitle: String,
        serviceCategory: ServiceCategory,
        panelCount: Int,
        capacityKw: Double,
        roofType: String,
        address: String,
        slotDate: String,
        slotTime: String,
        subtotal: Double,
        discount: Double,
        tax: Double,
        gatewayFee: Double,
        paymentMethod: PaymentMethod,
        provider: ServiceProvider?,
        notes: String
    ): Result<String> {
        var path = "users/bookings"
        return try {
            val uid = requireUserId()
            val cleanCustomer = customerName.trim()
            val cleanPhone = customerPhone.trim()
            val cleanAddress = address.trim()
            val cleanTitle = serviceTitle.trim().ifBlank { "Solar Panel Cleaning" }
            require(cleanCustomer.length in 2..100) { "Customer name must be 2–100 characters." }
            require(cleanPhone.length in 6..25) { "Valid customer phone is required." }
            require(cleanAddress.length in 3..300) { "Complete site address is required." }

            val safeSubtotal = subtotal.coerceAtLeast(0.0)
            val safeDiscount = discount.coerceIn(0.0, safeSubtotal)
            val safeTax = tax.coerceAtLeast(0.0)
            val safeGateway = gatewayFee.coerceAtLeast(0.0)
            val total = (((safeSubtotal - safeDiscount) + safeTax + safeGateway) * 100.0).roundToLong() / 100.0
            val codeSuffix = (10000 + (System.currentTimeMillis() % 89999)).toInt()
            val bookingCode = "VX$codeSuffix"
            val initialStatus = if (provider != null) {
                BookingStatus.PROVIDER_ASSIGNED
            } else {
                BookingStatus.PENDING_CONFIRMATION
            }

            val docRef = userRoot(uid).collection("bookings").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "bookingCode" to bookingCode,
                    "customerName" to cleanCustomer,
                    "customerPhone" to cleanPhone,
                    "serviceId" to serviceId.take(128),
                    "serviceTitle" to cleanTitle.take(100),
                    "serviceCategory" to serviceCategory.name,
                    "panelCount" to panelCount.coerceAtLeast(0).toLong(),
                    "capacityKw" to capacityKw.coerceAtLeast(0.0),
                    "roofType" to roofType.trim().take(60),
                    "address" to cleanAddress,
                    "slotDate" to slotDate.trim().take(40),
                    "slotTime" to slotTime.trim().take(40),
                    "subtotal" to safeSubtotal,
                    "discount" to safeDiscount,
                    "tax" to safeTax,
                    "gatewayFee" to safeGateway,
                    "totalAmount" to total,
                    "paymentMethod" to paymentMethod.name,
                    "paymentStatus" to PaymentStatus.PENDING.name,
                    "paymentReference" to "",
                    "status" to initialStatus.name,
                    "providerId" to (provider?.id ?: ""),
                    "providerName" to (provider?.name ?: ""),
                    "ledgerCreated" to false,
                    "notes" to notes.trim().take(500),
                    "refundReason" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(bookingCode)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun assignProviderToBooking(
        booking: SolarBooking,
        provider: ServiceProvider
    ): Result<Unit> {
        var path = "users/bookings/${booking.id}"
        return try {
            val uid = requireUserId()
            require(booking.id.isNotBlank()) { "Booking ID required" }
            val docRef = userRoot(uid).collection("bookings").document(booking.id)
            path = docRef.path
            val nextStatus = if (booking.statusEnum in listOf(
                    BookingStatus.DRAFT,
                    BookingStatus.PENDING_PAYMENT,
                    BookingStatus.PENDING_CONFIRMATION,
                    BookingStatus.CONFIRMED,
                    BookingStatus.NO_PROVIDER_AVAILABLE
                )
            ) {
                BookingStatus.PROVIDER_ASSIGNED
            } else {
                booking.statusEnum
            }
            docRef.update(
                mapOf(
                    "providerId" to provider.id,
                    "providerName" to provider.name,
                    "status" to nextStatus.name,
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

    suspend fun updateBookingQuote(
        bookingId: String,
        subtotal: Double,
        discount: Double,
        tax: Double,
        gatewayFee: Double
    ): Result<Unit> {
        var path = "users/bookings/$bookingId"
        return try {
            val uid = requireUserId()
            require(bookingId.isNotBlank()) { "Booking ID required" }
            val safeSubtotal = subtotal.coerceAtLeast(0.0)
            val safeDiscount = discount.coerceIn(0.0, safeSubtotal)
            val safeTax = tax.coerceAtLeast(0.0)
            val safeGateway = gatewayFee.coerceAtLeast(0.0)
            val total = (((safeSubtotal - safeDiscount) + safeTax + safeGateway) * 100.0).roundToLong() / 100.0
            val docRef = userRoot(uid).collection("bookings").document(bookingId)
            path = docRef.path
            docRef.update(
                mapOf(
                    "subtotal" to safeSubtotal,
                    "discount" to safeDiscount,
                    "tax" to safeTax,
                    "gatewayFee" to safeGateway,
                    "totalAmount" to total,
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

    suspend fun verifyBookingPayment(
        booking: SolarBooking,
        paymentReference: String,
        settings: AdminSettings
    ): Result<Boolean> {
        var path = "users/bookings/${booking.id}"
        return try {
            val uid = requireUserId()
            require(booking.id.isNotBlank()) { "Booking ID required" }
            val cleanRef = paymentReference.trim().ifBlank { "VERIFIED-${booking.paymentMethod}" }.take(120)
            val bookingRef = userRoot(uid).collection("bookings").document(booking.id)
            path = bookingRef.path

            val shouldCreateLedger = booking.statusEnum == BookingStatus.COMPLETED && !booking.ledgerCreated
            val batch = db.batch()
            val updates = mutableMapOf<String, Any>(
                "paymentStatus" to PaymentStatus.VERIFIED.name,
                "paymentReference" to cleanRef,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (booking.statusEnum == BookingStatus.PENDING_PAYMENT) {
                updates["status"] = BookingStatus.CONFIRMED.name
            }
            if (shouldCreateLedger) {
                updates["ledgerCreated"] = true
                val split = CommissionCalculator.calculateFromBooking(booking, settings)
                val ledgerRef = userRoot(uid).collection("commissionLedger").document("led_${booking.id}")
                batch.set(
                    ledgerRef,
                    mapOf(
                        "bookingId" to booking.id,
                        "bookingCode" to booking.bookingCode,
                        "providerId" to booking.providerId,
                        "providerName" to booking.providerName.ifBlank { "Unassigned" },
                        "grossBasis" to split.grossBasis,
                        "admin40" to split.adminShare,
                        "provider60" to split.providerShare,
                        "gatewayFee" to booking.gatewayFee,
                        "tax" to booking.tax,
                        "refundAmount" to 0.0,
                        "payoutState" to PayoutState.PENDING.name,
                        "payoutReference" to "",
                        "adjustmentEntry" to false,
                        "adjustmentOf" to "",
                        "reason" to "40/60 commission on completed & verified booking ${booking.bookingCode}",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(bookingRef, updates)
            batch.commit().await()
            Result.success(shouldCreateLedger)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Advances booking status. Enforces Blueprint Page 6 rule:
     * Commission ledger entries are ONLY created when status == COMPLETED AND paymentStatus == VERIFIED,
     * with deterministic idempotent doc ID ("led_${booking.id}") so duplicate commission is impossible.
     */
    suspend fun updateBookingStatus(
        booking: SolarBooking,
        newStatus: BookingStatus,
        settings: AdminSettings
    ): Result<Boolean> {
        var path = "users/bookings/${booking.id}"
        return try {
            val uid = requireUserId()
            require(booking.id.isNotBlank()) { "Booking ID required" }
            val bookingRef = userRoot(uid).collection("bookings").document(booking.id)
            path = bookingRef.path

            val shouldGenerateLedger = newStatus == BookingStatus.COMPLETED &&
                booking.paymentStatusEnum == PaymentStatus.VERIFIED &&
                !booking.ledgerCreated

            val batch = db.batch()
            val bookingUpdates = mutableMapOf<String, Any>(
                "status" to newStatus.name,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (shouldGenerateLedger) {
                bookingUpdates["ledgerCreated"] = true
                val split = CommissionCalculator.calculateFromBooking(booking, settings)
                val ledgerRef = userRoot(uid).collection("commissionLedger").document("led_${booking.id}")
                batch.set(
                    ledgerRef,
                    mapOf(
                        "bookingId" to booking.id,
                        "bookingCode" to booking.bookingCode,
                        "providerId" to booking.providerId,
                        "providerName" to booking.providerName.ifBlank { "Unassigned" },
                        "grossBasis" to split.grossBasis,
                        "admin40" to split.adminShare,
                        "provider60" to split.providerShare,
                        "gatewayFee" to booking.gatewayFee,
                        "tax" to booking.tax,
                        "refundAmount" to 0.0,
                        "payoutState" to PayoutState.PENDING.name,
                        "payoutReference" to "",
                        "adjustmentEntry" to false,
                        "adjustmentOf" to "",
                        "reason" to "40/60 commission on completed & verified booking ${booking.bookingCode}",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.update(bookingRef, bookingUpdates)

            // Increment provider completed jobs count when transitioning into COMPLETED
            if (newStatus == BookingStatus.COMPLETED &&
                booking.statusEnum != BookingStatus.COMPLETED &&
                booking.providerId.isNotBlank()
            ) {
                val provRef = userRoot(uid).collection("providers").document(booking.providerId)
                batch.update(
                    provRef,
                    mapOf(
                        "completedJobs" to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(shouldGenerateLedger)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    /**
     * Blueprint Page 6 Refund & Ledger Adjustment Rule:
     * Never silently edit historical ledger entries. Create a reversing/adjustment ledger entry
     * with negative admin40 & provider60 linked via adjustmentOf.
     */
    suspend fun refundBookingWithLedgerAdjustment(
        booking: SolarBooking,
        refundAmount: Double,
        reason: String,
        settings: AdminSettings
    ): Result<Unit> {
        var path = "users/bookings/${booking.id}"
        return try {
            val uid = requireUserId()
            val cleanReason = reason.trim()
            require(cleanReason.length >= 3) { "Please provide a clear refund reason." }
            val safeRefund = refundAmount.coerceIn(0.0, booking.totalAmount.coerceAtLeast(0.0))

            val bookingRef = userRoot(uid).collection("bookings").document(booking.id)
            path = bookingRef.path
            val batch = db.batch()
            batch.update(
                bookingRef,
                mapOf(
                    "status" to BookingStatus.REFUNDED.name,
                    "paymentStatus" to PaymentStatus.REFUNDED.name,
                    "refundReason" to cleanReason.take(300),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            if (booking.ledgerCreated && safeRefund > 0.0) {
                val split = CommissionCalculator.calculate(
                    amount = safeRefund,
                    adminPercent = settings.adminPercent.toInt(),
                    providerPercent = settings.providerPercent.toInt()
                )
                val adjRef = userRoot(uid).collection("commissionLedger").document()
                batch.set(
                    adjRef,
                    mapOf(
                        "bookingId" to booking.id,
                        "bookingCode" to booking.bookingCode,
                        "providerId" to booking.providerId,
                        "providerName" to booking.providerName.ifBlank { "Unassigned" },
                        "grossBasis" to -abs(split.grossBasis),
                        "admin40" to -abs(split.adminShare),
                        "provider60" to -abs(split.providerShare),
                        "gatewayFee" to 0.0,
                        "tax" to 0.0,
                        "refundAmount" to abs(safeRefund),
                        "payoutState" to PayoutState.ADJUSTED.name,
                        "payoutReference" to "REFUND-${booking.bookingCode}",
                        "adjustmentEntry" to true,
                        "adjustmentOf" to "led_${booking.id}",
                        "reason" to "Refund adjustment: ${cleanReason.take(260)}",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- PAYOUT WORKFLOW (PENDING -> APPROVED -> PAID) ---

    suspend fun approvePayout(entryId: String): Result<Unit> {
        var path = "users/commissionLedger/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Ledger entry ID required" }
            val ref = userRoot(uid).collection("commissionLedger").document(entryId)
            path = ref.path
            ref.update(
                mapOf(
                    "payoutState" to PayoutState.APPROVED.name,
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

    suspend fun markPayoutPaid(entryId: String, payoutReference: String): Result<Unit> {
        var path = "users/commissionLedger/$entryId"
        return try {
            val uid = requireUserId()
            require(entryId.isNotBlank()) { "Ledger entry ID required" }
            val cleanRef = payoutReference.trim()
            require(cleanRef.length >= 3) { "Enter a valid UTR / UPI / bank payout reference." }
            val ref = userRoot(uid).collection("commissionLedger").document(entryId)
            path = ref.path
            ref.update(
                mapOf(
                    "payoutState" to PayoutState.PAID.name,
                    "payoutReference" to cleanRef.take(120),
                    "payoutTimestamp" to FieldValue.serverTimestamp(),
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

    // --- SUPPORT TICKETS ---

    suspend fun createSupportTicket(
        customerName: String,
        customerPhone: String,
        bookingCode: String,
        category: TicketCategory,
        message: String
    ): Result<Unit> {
        var path = "users/supportTickets"
        return try {
            val uid = requireUserId()
            val cleanName = customerName.trim()
            val cleanMsg = message.trim()
            require(cleanName.length in 2..100) { "Customer name required." }
            require(cleanMsg.length in 3..600) { "Ticket message required." }
            val ref = userRoot(uid).collection("supportTickets").document()
            path = ref.path
            ref.set(
                mapOf(
                    "customerName" to cleanName,
                    "customerPhone" to customerPhone.trim().take(25),
                    "bookingCode" to bookingCode.trim().take(30),
                    "category" to category.name,
                    "message" to cleanMsg,
                    "status" to TicketStatus.OPEN.name,
                    "adminReply" to "",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateSupportTicket(
        ticketId: String,
        status: TicketStatus,
        adminReply: String
    ): Result<Unit> {
        var path = "users/supportTickets/$ticketId"
        return try {
            val uid = requireUserId()
            require(ticketId.isNotBlank()) { "Ticket ID required" }
            val ref = userRoot(uid).collection("supportTickets").document(ticketId)
            path = ref.path
            ref.update(
                mapOf(
                    "status" to status.name,
                    "adminReply" to adminReply.trim().take(600),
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
}
