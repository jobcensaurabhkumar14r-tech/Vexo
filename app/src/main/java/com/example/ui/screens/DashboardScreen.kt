package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.PendingActions
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CommissionCalculator
import com.example.data.SolarBooking
import com.example.ui.components.CommissionSplitVisualizer
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.MetricKpiCard
import com.example.ui.components.SectionHeaderRow
import com.example.ui.components.StatusPill
import com.example.ui.components.bookingStatusColor
import com.example.ui.components.bookingStatusLabel
import com.example.ui.components.formatInr
import com.example.ui.components.lText
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.VexoEmeraldDark
import com.example.ui.theme.VexoEmeraldPrimary
import com.example.ui.theme.VexoError
import com.example.ui.theme.VexoSolarAmber
import com.example.ui.theme.VexoSolarBlue
import com.example.viewmodel.AdminDashboardSnapshot

@Composable
fun DashboardScreen(
    snapshot: AdminDashboardSnapshot,
    adminName: String,
    onOpenBookings: () -> Unit,
    onOpenProviders: () -> Unit,
    onOpenLedger: () -> Unit,
    onOpenCatalog: () -> Unit,
    onSelectBooking: (SolarBooking) -> Unit,
    onQuickCreateBooking: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = snapshot.settings.languageEnum
    val kpi = snapshot.kpi
    val adminPct = snapshot.settings.adminPercent.toInt()
    val providerPct = snapshot.settings.providerPercent.toInt()

    var calcAmountText by remember { mutableStateOf("500") }
    val calcAmount = calcAmountText.toDoubleOrNull() ?: 0.0
    val calcSplit = remember(calcAmount, adminPct, providerPct) {
        CommissionCalculator.calculate(calcAmount, adminPct, providerPct)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // 1. Branded Executive Hero Card
        item {
            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.linearGradient(
                                colors = listOf(VexoEmeraldDark, VexoEmeraldPrimary, VexoSolarBlue)
                            )
                        )
                        .padding(20.dp)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = lText(lang, "VEXO COMMAND CENTER", "VEXO एडमिन कंट्रोल"),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.8f),
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = adminName.ifBlank { "VEXO Admin" },
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Surface(
                                color = Color.White,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.vexo_logo),
                                        contentDescription = "VEXO Logo",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "$adminPct/$providerPct",
                                        style = MaterialTheme.typography.labelLarge.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = VexoEmeraldDark
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            HeroMetricPill(
                                label = lText(lang, "Gross Ledger", "कुल बुकिंग आय"),
                                value = formatInr(kpi.grossBookingValue),
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetricPill(
                                label = lText(lang, "Admin 40%", "एडमिन 40%"),
                                value = formatInr(kpi.netAdminCommission40),
                                modifier = Modifier.weight(1f)
                            )
                            HeroMetricPill(
                                label = lText(lang, "Provider 60%", "पार्टनर 60%"),
                                value = formatInr(kpi.netProviderShare60),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }

        // 2. Financial Breakdown KPI Grid (2x2)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    MetricKpiCard(
                        title = lText(lang, "Pending Payouts", "बाकी भुगतान"),
                        value = formatInr(kpi.pendingPayoutAmount + kpi.approvedPayoutAmount),
                        subtitle = "${lText(lang, "Paid", "भुगतान हुआ")}: ${formatInr(kpi.paidPayoutAmount)}",
                        icon = Icons.Default.Payments,
                        accentColor = VexoSolarAmber,
                        modifier = Modifier.weight(1f)
                    )
                    MetricKpiCard(
                        title = lText(lang, "Completed Jobs", "पूर्ण बुकिंग"),
                        value = kpi.completedBookingsCount.toString(),
                        subtitle = "${lText(lang, "Active", "सक्रिय")}: ${kpi.activeJobsCount} • ${lText(lang, "Pending", "बाकी")}: ${kpi.pendingBookingsCount}",
                        icon = Icons.Default.TrendingUp,
                        accentColor = VexoEmeraldPrimary,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Visual 40/60 Split Card
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        SectionHeaderRow(
                            title = lText(lang, "Commission & Accounting Summary", "कमीशन और लेखा सारांश"),
                            subtitle = lText(
                                lang,
                                "Basis: ${snapshot.settings.commissionBasis} • Tax ${formatInr(kpi.totalTax)} • Fees ${formatInr(kpi.totalGatewayFees)} • Refunds ${formatInr(kpi.totalRefunds)}",
                                "आधार: ${snapshot.settings.commissionBasis} • टैक्स ${formatInr(kpi.totalTax)} • शुल्क ${formatInr(kpi.totalGatewayFees)} • रिफंड ${formatInr(kpi.totalRefunds)}"
                            ),
                            trailing = {
                                TextButton(onClick = onOpenLedger) {
                                    Text(lText(lang, "Ledger", "लेजर"))
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        CommissionSplitVisualizer(
                            adminAmount = kpi.netAdminCommission40,
                            providerAmount = kpi.netProviderShare60,
                            adminPercent = adminPct,
                            providerPercent = providerPct,
                            lang = lang
                        )
                    }
                }
            }
        }

        // 3. Operations Pulse Strip (4 actionable status shortcuts)
        item {
            SectionHeaderRow(
                title = lText(lang, "Operations Queue", "ऑपरेशंस स्थिति"),
                subtitle = lText(lang, "Tap any area to dispatch or review", "प्रबंधन के लिए टैप करें")
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OpsPulseChip(
                    count = kpi.pendingBookingsCount,
                    label = lText(lang, "Pending", "बाकी बुकिंग"),
                    icon = Icons.Default.PendingActions,
                    color = VexoSolarAmber,
                    onClick = onOpenBookings,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pulse_pending_bookings")
                )
                OpsPulseChip(
                    count = kpi.pendingProvidersCount,
                    label = lText(lang, "KYC", "KYC जांच"),
                    icon = Icons.Default.Engineering,
                    color = VexoSolarBlue,
                    onClick = onOpenProviders,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pulse_pending_providers")
                )
                OpsPulseChip(
                    count = kpi.openTicketsCount,
                    label = lText(lang, "Tickets", "शिकायतें"),
                    icon = Icons.Default.SupportAgent,
                    color = VexoError,
                    onClick = onOpenCatalog,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pulse_open_tickets")
                )
                OpsPulseChip(
                    count = kpi.activeServicesCount,
                    label = lText(lang, "Services", "सेवाएं"),
                    icon = Icons.Default.Build,
                    color = VexoEmeraldPrimary,
                    onClick = onOpenCatalog,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("pulse_active_services")
                )
            }
        }

        // 4. Interactive 40/60 Commission Calculator (Blueprint Page 6)
        item {
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Calculate,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = lText(lang, "Quick 40/60 Commission Calculator", "त्वरित 40/60 कमीशन कैलकुलेटर"),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    OutlinedTextField(
                        value = calcAmountText,
                        onValueChange = { input ->
                            if (input.length <= 8 && input.all { it.isDigit() || it == '.' } && input.count { it == '.' } <= 1) {
                                calcAmountText = input
                            }
                        },
                        label = { Text(lText(lang, "Eligible Booking Amount (₹)", "बुकिंग राशि (₹)")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("commission_calc_input")
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("300", "500", "800", "1000", "1500", "2000").forEach { preset ->
                            FilterChip(
                                selected = calcAmountText == preset,
                                onClick = { calcAmountText = preset },
                                label = { Text("₹$preset") }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Surface(
                            color = VexoEmeraldPrimary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "${lText(lang, "Admin", "एडमिन")} ($adminPct%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VexoEmeraldPrimary
                                )
                                Text(
                                    text = formatInr(calcSplit.adminShare),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = VexoEmeraldPrimary
                                )
                            }
                        }
                        Surface(
                            color = VexoSolarBlue.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "${lText(lang, "Provider", "पार्टनर")} ($providerPct%)",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = VexoSolarBlue
                                )
                                Text(
                                    text = formatInr(calcSplit.providerShare),
                                    style = MaterialTheme.typography.titleLarge.copy(
                                        fontFamily = JetBrainsMonoFontFamily,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = VexoSolarBlue
                                )
                            }
                        }
                    }
                }
            }
        }

        // 5. Recent Bookings Feed
        item {
            SectionHeaderRow(
                title = lText(lang, "Recent Bookings", "हाल की बुकिंग"),
                subtitle = "${snapshot.bookings.size} ${lText(lang, "total records", "कुल रिकॉर्ड")}",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedButton(
                            onClick = onQuickCreateBooking,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("dashboard_new_booking_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.AddCircleOutline,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(lText(lang, "New", "नई बुकिंग"))
                        }
                    }
                }
            )
        }

        if (snapshot.bookings.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.ReceiptLong,
                    title = lText(lang, "No Bookings Yet", "अभी कोई बुकिंग नहीं है"),
                    message = lText(
                        lang,
                        "Create your first residential, commercial, or custom solar cleaning booking to start dispatching providers and tracking 40/60 commissions.",
                        "पार्टनर असाइन करने और 40/60 कमीशन ट्रैक करने के लिए अपनी पहली सोलर क्लीनिंग बुकिंग बनाएं।"
                    ),
                    actionLabel = lText(lang, "Create First Booking", "पहली बुकिंग बनाएं"),
                    onAction = onQuickCreateBooking
                )
            }
        } else {
            items(snapshot.bookings.take(5), key = { it.id }) { booking ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectBooking(booking) }
                        .testTag("recent_booking_${booking.bookingCode}")
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "#${booking.bookingCode}",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            StatusPill(
                                label = bookingStatusLabel(booking.statusEnum, lang),
                                color = bookingStatusColor(booking.statusEnum)
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${booking.customerName} • ${booking.serviceTitle}",
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${booking.panelCount} ${lText(lang, "Panels", "पैनल")} • ${booking.capacityKw} kW • ${booking.providerName.ifBlank { lText(lang, "Unassigned", "असाइन नहीं") }}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = formatInr(booking.totalAmount),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontFamily = JetBrainsMonoFontFamily,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
            }

            if (snapshot.bookings.size > 5) {
                item {
                    HorizontalDivider()
                    TextButton(
                        onClick = onOpenBookings,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(lText(lang, "View All Bookings", "सभी बुकिंग देखें"))
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroMetricPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White.copy(alpha = 0.14f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.85f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun OpsPulseChip(
    count: Int,
    label: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        modifier = modifier.clickable(onClick = onClick)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(color.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.titleMedium.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
