package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AdminLanguage
import com.example.data.AdminSettings
import com.example.data.BookingStatus
import com.example.data.CommissionBasis
import com.example.data.CommissionLedgerEntry
import com.example.data.PaymentMethod
import com.example.data.PayoutState
import com.example.data.ServiceCategory
import com.example.data.ServiceProvider
import com.example.data.SolarBooking
import com.example.data.SolarService
import com.example.data.SupportTicket
import com.example.data.TicketCategory
import com.example.data.TicketStatus
import com.example.data.VerificationStatus
import com.example.data.VexoAdminRepository
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class AdminKpiSummary(
    val grossBookingValue: Double = 0.0,
    val netAdminCommission40: Double = 0.0,
    val netProviderShare60: Double = 0.0,
    val totalGatewayFees: Double = 0.0,
    val totalTax: Double = 0.0,
    val totalRefunds: Double = 0.0,
    val pendingPayoutAmount: Double = 0.0,
    val approvedPayoutAmount: Double = 0.0,
    val paidPayoutAmount: Double = 0.0,
    val pendingBookingsCount: Int = 0,
    val activeJobsCount: Int = 0,
    val completedBookingsCount: Int = 0,
    val pendingProvidersCount: Int = 0,
    val verifiedProvidersCount: Int = 0,
    val openTicketsCount: Int = 0,
    val activeServicesCount: Int = 0
)

data class AdminDashboardSnapshot(
    val settings: AdminSettings = AdminSettings(),
    val services: List<SolarService> = emptyList(),
    val providers: List<ServiceProvider> = emptyList(),
    val bookings: List<SolarBooking> = emptyList(),
    val ledger: List<CommissionLedgerEntry> = emptyList(),
    val tickets: List<SupportTicket> = emptyList(),
    val kpi: AdminKpiSummary = AdminKpiSummary()
)

class VexoAdminViewModel(
    private val repository: VexoAdminRepository,
    private val currentUserId: String,
    val adminDisplayName: String,
    val adminEmail: String
) : ViewModel() {

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureWorkspaceInitialized(
                displayName = adminDisplayName,
                email = adminEmail
            ).onFailure { err ->
                Log.w(TAG, "Workspace bootstrap notice: ${err.message}")
            }
        }
    }

    private val coreStreams = combine(
        repository.observeSettings(currentUserId),
        repository.observeServices(currentUserId),
        repository.observeProviders(currentUserId),
        repository.observeBookings(currentUserId)
    ) { settings, services, providers, bookings ->
        QuadData(settings, services, providers, bookings)
    }

    val dashboardState: StateFlow<UiState<AdminDashboardSnapshot>> = combine(
        coreStreams,
        repository.observeLedger(currentUserId),
        repository.observeSupportTickets(currentUserId)
    ) { core, ledger, tickets ->
        val kpi = computeKpiSummary(
            services = core.services,
            providers = core.providers,
            bookings = core.bookings,
            ledger = ledger,
            tickets = tickets
        )
        AdminDashboardSnapshot(
            settings = core.settings,
            services = core.services,
            providers = core.providers,
            bookings = core.bookings,
            ledger = ledger,
            tickets = tickets,
            kpi = kpi
        )
    }
        .map<AdminDashboardSnapshot, UiState<AdminDashboardSnapshot>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing VEXO Admin workspace", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to sync VEXO Admin data"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    private fun computeKpiSummary(
        services: List<SolarService>,
        providers: List<ServiceProvider>,
        bookings: List<SolarBooking>,
        ledger: List<CommissionLedgerEntry>,
        tickets: List<SupportTicket>
    ): AdminKpiSummary {
        val gross = ledger.sumOf { it.grossBasis }
        val admin40 = ledger.sumOf { it.admin40 }
        val provider60 = ledger.sumOf { it.provider60 }
        val fees = ledger.sumOf { it.gatewayFee }
        val tax = ledger.sumOf { it.tax }
        val refunds = ledger.sumOf { it.refundAmount }

        val pendingPayout = ledger
            .filter { !it.adjustmentEntry && it.payoutStateEnum == PayoutState.PENDING }
            .sumOf { it.provider60 }
        val approvedPayout = ledger
            .filter { !it.adjustmentEntry && it.payoutStateEnum == PayoutState.APPROVED }
            .sumOf { it.provider60 }
        val paidPayout = ledger
            .filter { !it.adjustmentEntry && it.payoutStateEnum == PayoutState.PAID }
            .sumOf { it.provider60 }

        val pendingStatuses = setOf(
            BookingStatus.DRAFT,
            BookingStatus.PENDING_PAYMENT,
            BookingStatus.PENDING_CONFIRMATION,
            BookingStatus.NO_PROVIDER_AVAILABLE
        )
        val activeStatuses = setOf(
            BookingStatus.CONFIRMED,
            BookingStatus.PROVIDER_ASSIGNED,
            BookingStatus.ACCEPTED,
            BookingStatus.ON_THE_WAY,
            BookingStatus.ARRIVED,
            BookingStatus.IN_PROGRESS
        )

        return AdminKpiSummary(
            grossBookingValue = gross,
            netAdminCommission40 = admin40,
            netProviderShare60 = provider60,
            totalGatewayFees = fees,
            totalTax = tax,
            totalRefunds = refunds,
            pendingPayoutAmount = pendingPayout,
            approvedPayoutAmount = approvedPayout,
            paidPayoutAmount = paidPayout,
            pendingBookingsCount = bookings.count { it.statusEnum in pendingStatuses },
            activeJobsCount = bookings.count { it.statusEnum in activeStatuses },
            completedBookingsCount = bookings.count { it.statusEnum == BookingStatus.COMPLETED },
            pendingProvidersCount = providers.count { it.verificationEnum == VerificationStatus.PENDING },
            verifiedProvidersCount = providers.count { it.verificationEnum == VerificationStatus.VERIFIED },
            openTicketsCount = tickets.count {
                it.statusEnum == TicketStatus.OPEN || it.statusEnum == TicketStatus.IN_PROGRESS
            },
            activeServicesCount = services.count { it.active }
        )
    }

    private fun runMutation(
        successMessage: String,
        block: suspend () -> Result<Any>
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                val result = block()
                result.onSuccess {
                    if (successMessage.isNotBlank()) {
                        _snackbarEvents.tryEmit(successMessage)
                    }
                }.onFailure { err ->
                    _snackbarEvents.tryEmit(err.localizedMessage ?: "Action failed. Please try again.")
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    // --- SETTINGS ---

    fun toggleLanguage(currentSettings: AdminSettings) {
        val nextLang = if (currentSettings.languageEnum == AdminLanguage.EN) {
            AdminLanguage.HI
        } else {
            AdminLanguage.EN
        }
        runMutation(
            successMessage = if (nextLang == AdminLanguage.HI) "भाषा हिन्दी में बदली गई" else "Language switched to English"
        ) {
            repository.updateSettings(
                cashEnabled = currentSettings.cashEnabled,
                commissionBasis = currentSettings.basisEnum,
                taxPercent = currentSettings.taxPercent,
                gatewayFeePercent = currentSettings.gatewayFeePercent,
                preferredLanguage = nextLang
            )
        }
    }

    fun saveSettings(
        cashEnabled: Boolean,
        commissionBasis: CommissionBasis,
        taxPercent: Double,
        gatewayFeePercent: Double,
        preferredLanguage: AdminLanguage
    ) {
        runMutation("Admin settings updated") {
            repository.updateSettings(
                cashEnabled = cashEnabled,
                commissionBasis = commissionBasis,
                taxPercent = taxPercent,
                gatewayFeePercent = gatewayFeePercent,
                preferredLanguage = preferredLanguage
            )
        }
    }

    // --- SERVICES ---

    fun initializeStandardCatalog() {
        runMutation("Standard VEXO service catalog added") {
            repository.initializeStandardCatalog()
        }
    }

    fun saveService(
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
    ) {
        runMutation(if (existingId == null) "Service added to catalog" else "Service pricing updated") {
            repository.saveService(
                existingId = existingId,
                title = title,
                category = category,
                description = description,
                active = active,
                quoteRequired = quoteRequired,
                baseCharge = baseCharge,
                perPanelCharge = perPanelCharge,
                perKwCharge = perKwCharge,
                extraAccessCharge = extraAccessCharge
            )
        }
    }

    fun toggleServiceActive(serviceId: String, active: Boolean) {
        runMutation(if (active) "Service enabled" else "Service paused") {
            repository.toggleServiceActive(serviceId, active)
        }
    }

    // --- PROVIDERS ---

    fun saveProvider(
        existingId: String?,
        name: String,
        phone: String,
        serviceAreas: String,
        payoutDetailsReference: String,
        verificationStatus: VerificationStatus,
        active: Boolean
    ) {
        runMutation(if (existingId == null) "Provider added" else "Provider updated") {
            repository.saveProvider(
                existingId = existingId,
                name = name,
                phone = phone,
                serviceAreas = serviceAreas,
                payoutDetailsReference = payoutDetailsReference,
                verificationStatus = verificationStatus,
                active = active
            )
        }
    }

    fun updateProviderStatus(
        providerId: String,
        verificationStatus: VerificationStatus,
        active: Boolean
    ) {
        runMutation("Provider status updated to ${verificationStatus.name}") {
            repository.updateProviderStatus(providerId, verificationStatus, active)
        }
    }

    // --- BOOKINGS ---

    fun createBooking(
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
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                repository.createBooking(
                    customerName = customerName,
                    customerPhone = customerPhone,
                    serviceId = serviceId,
                    serviceTitle = serviceTitle,
                    serviceCategory = serviceCategory,
                    panelCount = panelCount,
                    capacityKw = capacityKw,
                    roofType = roofType,
                    address = address,
                    slotDate = slotDate,
                    slotTime = slotTime,
                    subtotal = subtotal,
                    discount = discount,
                    tax = tax,
                    gatewayFee = gatewayFee,
                    paymentMethod = paymentMethod,
                    provider = provider,
                    notes = notes
                ).onSuccess { code ->
                    _snackbarEvents.tryEmit("Booking #$code created")
                }.onFailure { err ->
                    _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to create booking")
                }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun assignProvider(booking: SolarBooking, provider: ServiceProvider) {
        runMutation("Assigned ${provider.name} to #${booking.bookingCode}") {
            repository.assignProviderToBooking(booking, provider)
        }
    }

    fun updateBookingQuote(
        bookingId: String,
        subtotal: Double,
        discount: Double,
        tax: Double,
        gatewayFee: Double
    ) {
        runMutation("Booking quote & bill updated") {
            repository.updateBookingQuote(bookingId, subtotal, discount, tax, gatewayFee)
        }
    }

    fun verifyPayment(booking: SolarBooking, paymentReference: String, settings: AdminSettings) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                repository.verifyBookingPayment(booking, paymentReference, settings)
                    .onSuccess { ledgerCreated ->
                        val msg = if (ledgerCreated) {
                            "Payment verified & 40/60 commission ledger posted"
                        } else {
                            "Payment marked Verified"
                        }
                        _snackbarEvents.tryEmit(msg)
                    }.onFailure { err ->
                        _snackbarEvents.tryEmit(err.localizedMessage ?: "Failed to verify payment")
                    }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun updateBookingStatus(
        booking: SolarBooking,
        newStatus: BookingStatus,
        settings: AdminSettings
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            try {
                repository.updateBookingStatus(booking, newStatus, settings)
                    .onSuccess { ledgerCreated ->
                        val msg = if (ledgerCreated) {
                            "Job Completed — 40/60 commission ledger entry created!"
                        } else if (newStatus == BookingStatus.COMPLETED && booking.paymentStatusEnum != com.example.data.PaymentStatus.VERIFIED) {
                            "Marked Completed. Verify payment to post 40/60 commission ledger."
                        } else {
                            "Booking #${booking.bookingCode} → ${newStatus.name.replace('_', ' ')}"
                        }
                        _snackbarEvents.tryEmit(msg)
                    }.onFailure { err ->
                        _snackbarEvents.tryEmit(err.localizedMessage ?: "Status update failed")
                    }
            } finally {
                _isMutating.value = false
            }
        }
    }

    fun refundBooking(
        booking: SolarBooking,
        refundAmount: Double,
        reason: String,
        settings: AdminSettings
    ) {
        runMutation("Booking refunded & reversing ledger adjustment recorded") {
            repository.refundBookingWithLedgerAdjustment(booking, refundAmount, reason, settings)
        }
    }

    // --- PAYOUTS ---

    fun approvePayout(entryId: String) {
        runMutation("Provider payout approved") {
            repository.approvePayout(entryId)
        }
    }

    fun markPayoutPaid(entryId: String, reference: String) {
        runMutation("Payout marked Paid ($reference)") {
            repository.markPayoutPaid(entryId, reference)
        }
    }

    // --- SUPPORT TICKETS ---

    fun createSupportTicket(
        customerName: String,
        customerPhone: String,
        bookingCode: String,
        category: TicketCategory,
        message: String
    ) {
        runMutation("Support ticket logged") {
            repository.createSupportTicket(customerName, customerPhone, bookingCode, category, message)
        }
    }

    fun updateSupportTicket(ticketId: String, status: TicketStatus, adminReply: String) {
        runMutation("Ticket updated to ${status.name.replace('_', ' ')}") {
            repository.updateSupportTicket(ticketId, status, adminReply)
        }
    }

    private data class QuadData(
        val settings: AdminSettings,
        val services: List<SolarService>,
        val providers: List<ServiceProvider>,
        val bookings: List<SolarBooking>
    )

    private companion object {
        const val TAG = "VexoAdminVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
