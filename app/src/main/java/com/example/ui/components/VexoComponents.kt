package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminLanguage
import com.example.data.BookingStatus
import com.example.data.PaymentStatus
import com.example.data.PayoutState
import com.example.data.TicketStatus
import com.example.data.VerificationStatus
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.VexoEmeraldPrimary
import com.example.ui.theme.VexoError
import com.example.ui.theme.VexoSolarAmber
import com.example.ui.theme.VexoSolarBlue
import com.google.firebase.Timestamp
import java.text.NumberFormat
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

fun lText(lang: AdminLanguage, en: String, hi: String): String =
    if (lang == AdminLanguage.HI) hi else en

fun formatInr(amount: Double): String {
    val formatter = NumberFormat.getNumberInstance(Locale("en", "IN")).apply {
        maximumFractionDigits = if (abs(amount - amount.toLong()) < 0.005) 0 else 2
        minimumFractionDigits = 0
    }
    val prefix = if (amount < 0) "-₹" else "₹"
    return "$prefix${formatter.format(abs(amount))}"
}

fun formatTimestamp(timestamp: Timestamp?): String {
    val date = (timestamp ?: Timestamp.now()).toDate()
    return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(date)
}

@Composable
fun StatusPill(
    label: String,
    color: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        color = color.copy(alpha = 0.14f),
        shape = RoundedCornerShape(50),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(color)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

fun bookingStatusColor(status: BookingStatus): Color = when (status) {
    BookingStatus.COMPLETED -> VexoEmeraldPrimary
    BookingStatus.CONFIRMED,
    BookingStatus.PROVIDER_ASSIGNED,
    BookingStatus.ACCEPTED,
    BookingStatus.ON_THE_WAY,
    BookingStatus.ARRIVED,
    BookingStatus.IN_PROGRESS -> VexoSolarBlue
    BookingStatus.DRAFT,
    BookingStatus.PENDING_PAYMENT,
    BookingStatus.PENDING_CONFIRMATION,
    BookingStatus.REFUND_PENDING -> VexoSolarAmber
    BookingStatus.REJECTED,
    BookingStatus.NO_PROVIDER_AVAILABLE,
    BookingStatus.CANCELLED,
    BookingStatus.REFUNDED -> VexoError
}

fun bookingStatusLabel(status: BookingStatus, lang: AdminLanguage): String = when (status) {
    BookingStatus.DRAFT -> lText(lang, "Draft", "ड्राफ्ट")
    BookingStatus.PENDING_PAYMENT -> lText(lang, "Pending Payment", "भुगतान बाकी")
    BookingStatus.PENDING_CONFIRMATION -> lText(lang, "Pending Confirm", "पुष्टि बाकी")
    BookingStatus.CONFIRMED -> lText(lang, "Confirmed", "कन्फर्म")
    BookingStatus.PROVIDER_ASSIGNED -> lText(lang, "Assigned", "पार्टनर असाइन")
    BookingStatus.ACCEPTED -> lText(lang, "Accepted", "स्वीकृत")
    BookingStatus.ON_THE_WAY -> lText(lang, "On the Way", "रास्ते में")
    BookingStatus.ARRIVED -> lText(lang, "Arrived", "पहुँच गए")
    BookingStatus.IN_PROGRESS -> lText(lang, "In Progress", "काम जारी")
    BookingStatus.COMPLETED -> lText(lang, "Completed", "पूर्ण")
    BookingStatus.REJECTED -> lText(lang, "Rejected", "अस्वीकृत")
    BookingStatus.NO_PROVIDER_AVAILABLE -> lText(lang, "No Provider", "पार्टनर उपलब्ध नहीं")
    BookingStatus.CANCELLED -> lText(lang, "Cancelled", "रद्द")
    BookingStatus.REFUND_PENDING -> lText(lang, "Refund Pending", "रिफंड बाकी")
    BookingStatus.REFUNDED -> lText(lang, "Refunded", "रिफंड हुआ")
}

fun paymentStatusColor(status: PaymentStatus): Color = when (status) {
    PaymentStatus.VERIFIED -> VexoEmeraldPrimary
    PaymentStatus.PENDING -> VexoSolarAmber
    PaymentStatus.FAILED, PaymentStatus.REFUNDED -> VexoError
}

fun verificationColor(status: VerificationStatus): Color = when (status) {
    VerificationStatus.VERIFIED -> VexoEmeraldPrimary
    VerificationStatus.PENDING -> VexoSolarAmber
    VerificationStatus.SUSPENDED -> VexoError
}

fun payoutColor(state: PayoutState): Color = when (state) {
    PayoutState.PAID -> VexoEmeraldPrimary
    PayoutState.APPROVED -> VexoSolarBlue
    PayoutState.PENDING -> VexoSolarAmber
    PayoutState.ADJUSTED -> VexoError
}

fun ticketStatusColor(status: TicketStatus): Color = when (status) {
    TicketStatus.OPEN -> VexoError
    TicketStatus.IN_PROGRESS -> VexoSolarAmber
    TicketStatus.RESOLVED, TicketStatus.CLOSED -> VexoEmeraldPrimary
}

@Composable
fun MetricKpiCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accentColor.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineSmall.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = accentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun CommissionSplitVisualizer(
    adminAmount: Double,
    providerAmount: Double,
    adminPercent: Int,
    providerPercent: Int,
    lang: AdminLanguage,
    modifier: Modifier = Modifier
) {
    val total = (adminAmount + providerAmount).coerceAtLeast(0.0)
    val adminRatio = if (total > 0.0) (adminAmount / total).toFloat().coerceIn(0f, 1f) else (adminPercent / 100f)

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "${lText(lang, "Admin", "एडमिन")} $adminPercent% • ${formatInr(adminAmount)}",
                style = MaterialTheme.typography.labelLarge,
                color = VexoEmeraldPrimary
            )
            Text(
                text = "${lText(lang, "Provider", "पार्टनर")} $providerPercent% • ${formatInr(providerAmount)}",
                style = MaterialTheme.typography.labelLarge,
                color = VexoSolarBlue
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(14.dp)
                .clip(RoundedCornerShape(7.dp))
        ) {
            val adminWidth = size.width * adminRatio
            drawRoundRect(
                color = VexoSolarBlue,
                topLeft = Offset.Zero,
                size = Size(size.width, size.height),
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
            if (adminWidth > 0f) {
                drawRoundRect(
                    color = VexoEmeraldPrimary,
                    topLeft = Offset.Zero,
                    size = Size(adminWidth, size.height),
                    cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
                )
            }
        }
    }
}

@Composable
fun SectionHeaderRow(
    title: String,
    subtitle: String? = null,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            trailing()
        }
    }
}

@Composable
fun EmptyStatePanel(
    icon: ImageVector,
    title: String,
    message: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = onAction,
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
