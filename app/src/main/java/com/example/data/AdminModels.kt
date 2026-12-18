package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlin.math.roundToLong

enum class AdminLanguage {
    EN, HI;

    companion object {
        fun fromRaw(raw: String): AdminLanguage =
            entries.firstOrNull { it.name == raw } ?: EN
    }
}

enum class CommissionBasis {
    SUBTOTAL, TOTAL;

    companion object {
        fun fromRaw(raw: String): CommissionBasis =
            entries.firstOrNull { it.name == raw } ?: SUBTOTAL
    }
}

enum class ServiceCategory {
    RESIDENTIAL, COMMERCIAL, SOCIETY_INDUSTRIAL, CUSTOM;

    companion object {
        fun fromRaw(raw: String): ServiceCategory =
            entries.firstOrNull { it.name == raw } ?: RESIDENTIAL
    }
}

enum class VerificationStatus {
    PENDING, VERIFIED, SUSPENDED;

    companion object {
        fun fromRaw(raw: String): VerificationStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class PaymentMethod {
    UPI, GATEWAY, CASH;

    companion object {
        fun fromRaw(raw: String): PaymentMethod =
            entries.firstOrNull { it.name == raw } ?: UPI
    }
}

enum class PaymentStatus {
    PENDING, VERIFIED, FAILED, REFUNDED;

    companion object {
        fun fromRaw(raw: String): PaymentStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class BookingStatus {
    DRAFT,
    PENDING_PAYMENT,
    PENDING_CONFIRMATION,
    CONFIRMED,
    PROVIDER_ASSIGNED,
    ACCEPTED,
    ON_THE_WAY,
    ARRIVED,
    IN_PROGRESS,
    COMPLETED,
    REJECTED,
    NO_PROVIDER_AVAILABLE,
    CANCELLED,
    REFUND_PENDING,
    REFUNDED;

    companion object {
        fun fromRaw(raw: String): BookingStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING_CONFIRMATION

        val activePipeline: List<BookingStatus> = listOf(
            PENDING_CONFIRMATION,
            CONFIRMED,
            PROVIDER_ASSIGNED,
            ACCEPTED,
            ON_THE_WAY,
            ARRIVED,
            IN_PROGRESS,
            COMPLETED
        )
    }
}

enum class PayoutState {
    PENDING, APPROVED, PAID, ADJUSTED;

    companion object {
        fun fromRaw(raw: String): PayoutState =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class TicketCategory {
    LATE_ARRIVAL, QUALITY_ISSUE, PAYMENT_REFUND, RESCHEDULE, GENERAL;

    companion object {
        fun fromRaw(raw: String): TicketCategory =
            entries.firstOrNull { it.name == raw } ?: GENERAL
    }
}

enum class TicketStatus {
    OPEN, IN_PROGRESS, RESOLVED, CLOSED;

    companion object {
        fun fromRaw(raw: String): TicketStatus =
            entries.firstOrNull { it.name == raw } ?: OPEN
    }
}

@Keep
@IgnoreExtraProperties
data class AdminSettings(
    @DocumentId val id: String = "admin_settings",
    val cashEnabled: Boolean = true,
    val commissionBasis: String = CommissionBasis.SUBTOTAL.name,
    val adminPercent: Long = 40L,
    val providerPercent: Long = 60L,
    val taxPercent: Double = 0.0,
    val gatewayFeePercent: Double = 0.0,
    val preferredLanguage: String = AdminLanguage.EN.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val languageEnum: AdminLanguage get() = AdminLanguage.fromRaw(preferredLanguage)
    val basisEnum: CommissionBasis get() = CommissionBasis.fromRaw(commissionBasis)
}

@Keep
@IgnoreExtraProperties
data class SolarService(
    @DocumentId val id: String = "",
    val title: String = "",
    val category: String = ServiceCategory.RESIDENTIAL.name,
    val description: String = "",
    val active: Boolean = true,
    val quoteRequired: Boolean = false,
    val baseCharge: Double = 0.0,
    val perPanelCharge: Double = 0.0,
    val perKwCharge: Double = 0.0,
    val extraAccessCharge: Double = 0.0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: ServiceCategory get() = ServiceCategory.fromRaw(category)

    fun estimateSubtotal(panels: Int, capacityKw: Double, includeExtraAccess: Boolean): Double {
        val raw = baseCharge + (panels * perPanelCharge) + (capacityKw * perKwCharge) +
            if (includeExtraAccess) extraAccessCharge else 0.0
        return (raw * 100.0).roundToLong() / 100.0
    }
}

@Keep
@IgnoreExtraProperties
data class ServiceProvider(
    @DocumentId val id: String = "",
    val name: String = "",
    val phone: String = "",
    val serviceAreas: String = "",
    val active: Boolean = true,
    val verificationStatus: String = VerificationStatus.PENDING.name,
    val payoutDetailsReference: String = "",
    val rating: Double = 5.0,
    val completedJobs: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val verificationEnum: VerificationStatus get() = VerificationStatus.fromRaw(verificationStatus)
}

@Keep
@IgnoreExtraProperties
data class SolarBooking(
    @DocumentId val id: String = "",
    val bookingCode: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val serviceId: String = "",
    val serviceTitle: String = "",
    val serviceCategory: String = ServiceCategory.RESIDENTIAL.name,
    val panelCount: Long = 0L,
    val capacityKw: Double = 0.0,
    val roofType: String = "",
    val address: String = "",
    val slotDate: String = "",
    val slotTime: String = "",
    val subtotal: Double = 0.0,
    val discount: Double = 0.0,
    val tax: Double = 0.0,
    val gatewayFee: Double = 0.0,
    val totalAmount: Double = 0.0,
    val paymentMethod: String = PaymentMethod.UPI.name,
    val paymentStatus: String = PaymentStatus.PENDING.name,
    val paymentReference: String = "",
    val status: String = BookingStatus.PENDING_CONFIRMATION.name,
    val providerId: String = "",
    val providerName: String = "",
    val ledgerCreated: Boolean = false,
    val notes: String = "",
    val refundReason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val statusEnum: BookingStatus get() = BookingStatus.fromRaw(status)
    val categoryEnum: ServiceCategory get() = ServiceCategory.fromRaw(serviceCategory)
    val paymentMethodEnum: PaymentMethod get() = PaymentMethod.fromRaw(paymentMethod)
    val paymentStatusEnum: PaymentStatus get() = PaymentStatus.fromRaw(paymentStatus)
}

@Keep
@IgnoreExtraProperties
data class CommissionLedgerEntry(
    @DocumentId val id: String = "",
    val bookingId: String = "",
    val bookingCode: String = "",
    val providerId: String = "",
    val providerName: String = "",
    val grossBasis: Double = 0.0,
    val admin40: Double = 0.0,
    val provider60: Double = 0.0,
    val gatewayFee: Double = 0.0,
    val tax: Double = 0.0,
    val refundAmount: Double = 0.0,
    val payoutState: String = PayoutState.PENDING.name,
    val payoutReference: String = "",
    val payoutTimestamp: Timestamp? = null,
    val adjustmentEntry: Boolean = false,
    val adjustmentOf: String = "",
    val reason: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val payoutStateEnum: PayoutState get() = PayoutState.fromRaw(payoutState)
}

@Keep
@IgnoreExtraProperties
data class SupportTicket(
    @DocumentId val id: String = "",
    val customerName: String = "",
    val customerPhone: String = "",
    val bookingCode: String = "",
    val category: String = TicketCategory.GENERAL.name,
    val message: String = "",
    val status: String = TicketStatus.OPEN.name,
    val adminReply: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val categoryEnum: TicketCategory get() = TicketCategory.fromRaw(category)
    val statusEnum: TicketStatus get() = TicketStatus.fromRaw(status)
}

data class CommissionSplit(
    val grossBasis: Double,
    val adminShare: Double,
    val providerShare: Double
)

object CommissionCalculator {
    fun calculate(
        amount: Double,
        adminPercent: Int = 40,
        providerPercent: Int = 60
    ): CommissionSplit {
        val safeBasis = amount.coerceAtLeast(0.0)
        val admin = ((safeBasis * adminPercent) / 100.0 * 100.0).roundToLong() / 100.0
        val provider = ((safeBasis - admin) * 100.0).roundToLong() / 100.0
        return CommissionSplit(
            grossBasis = (safeBasis * 100.0).roundToLong() / 100.0,
            adminShare = admin,
            providerShare = provider
        )
    }

    fun calculateFromBooking(booking: SolarBooking, settings: AdminSettings): CommissionSplit {
        val netSubtotal = (booking.subtotal - booking.discount).coerceAtLeast(0.0)
        val basis = when (settings.basisEnum) {
            CommissionBasis.SUBTOTAL -> netSubtotal
            CommissionBasis.TOTAL -> booking.totalAmount
        }
        return calculate(
            amount = basis,
            adminPercent = settings.adminPercent.toInt().coerceIn(0, 100),
            providerPercent = settings.providerPercent.toInt().coerceIn(0, 100)
        )
    }
}
