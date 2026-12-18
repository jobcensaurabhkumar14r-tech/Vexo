package com.example.ui.screens

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.AdminLanguage
import com.example.data.CommissionLedgerEntry
import com.example.data.PayoutState
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.components.lText
import com.example.ui.components.payoutColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.VexoEmeraldPrimary
import com.example.ui.theme.VexoError
import com.example.ui.theme.VexoSolarAmber
import com.example.ui.theme.VexoSolarBlue
import com.example.viewmodel.AdminKpiSummary

@Composable
fun LedgerScreen(
    ledger: List<CommissionLedgerEntry>,
    kpi: AdminKpiSummary,
    lang: AdminLanguage,
    onApprovePayout: (String) -> Unit,
    onMarkPayoutPaid: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    var payoutFilter by remember { mutableStateOf<PayoutState?>(null) }
    var payingEntry by remember { mutableStateOf<CommissionLedgerEntry?>(null) }

    val payoutEntries = remember(ledger, payoutFilter) {
        val eligible = ledger.filter { !it.adjustmentEntry }
        if (payoutFilter == null) eligible
        else eligible.filter { it.payoutStateEnum == payoutFilter }
    }

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(lText(lang, "40/60 Ledger", "40/60 लेजर")) },
                icon = { Icon(Icons.Default.History, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(lText(lang, "Provider Payouts", "पार्टनर भुगतान")) },
                icon = { Icon(Icons.Default.AccountBalance, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Top Summary Strip
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SummaryMiniStat(
                                label = lText(lang, "Admin 40%", "एडमिन 40%"),
                                value = formatInr(kpi.netAdminCommission40),
                                color = VexoEmeraldPrimary
                            )
                            SummaryMiniStat(
                                label = lText(lang, "Provider 60%", "पार्टनर 60%"),
                                value = formatInr(kpi.netProviderShare60),
                                color = VexoSolarBlue
                            )
                            SummaryMiniStat(
                                label = lText(lang, "Refunds", "रिफंड"),
                                value = formatInr(kpi.totalRefunds),
                                color = VexoError
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        HorizontalDivider()
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "${lText(lang, "Pending", "बाकी")}: ${formatInr(kpi.pendingPayoutAmount)}  •  ${lText(lang, "Approved", "स्वीकृत")}: ${formatInr(kpi.approvedPayoutAmount)}  •  ${lText(lang, "Paid", "भुगतान")}: ${formatInr(kpi.paidPayoutAmount)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (selectedTab == 0) {
                if (ledger.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Default.AccountBalanceWallet,
                            title = lText(lang, "No Ledger Entries Yet", "अभी कोई लेजर एंट्री नहीं"),
                            message = lText(
                                lang,
                                "Entries are posted automatically and immutably when a booking is Completed and its payment is Verified.",
                                "जब कोई बुकिंग पूर्ण और भुगतान सत्यापित होती है, तब 40/60 कमीशन एंट्री अपने आप दर्ज होती है।"
                            )
                        )
                    }
                } else {
                    items(ledger, key = { it.id }) { entry ->
                        LedgerEntryCard(entry = entry, lang = lang)
                    }
                }
            } else {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = payoutFilter == null,
                            onClick = { payoutFilter = null },
                            label = { Text(lText(lang, "All", "सभी")) }
                        )
                        listOf(PayoutState.PENDING, PayoutState.APPROVED, PayoutState.PAID).forEach { st ->
                            FilterChip(
                                selected = payoutFilter == st,
                                onClick = { payoutFilter = st },
                                label = { Text(st.name) }
                            )
                        }
                    }
                }

                if (payoutEntries.isEmpty()) {
                    item {
                        EmptyStatePanel(
                            icon = Icons.Default.AccountBalance,
                            title = lText(lang, "No Payouts In This Stage", "इस स्थिति में कोई पेआउट नहीं"),
                            message = lText(
                                lang,
                                "Completed bookings generate 60% provider payouts that flow Pending → Approved → Paid.",
                                "पूर्ण बुकिंग से पार्टनर का 60% पेआउट Pending → Approved → Paid चरण में जाता है।"
                            )
                        )
                    }
                } else {
                    items(payoutEntries, key = { it.id }) { entry ->
                        PayoutWorkflowCard(
                            entry = entry,
                            lang = lang,
                            onApprove = { onApprovePayout(entry.id) },
                            onMarkPaid = { payingEntry = entry }
                        )
                    }
                }
            }
        }
    }

    if (payingEntry != null) {
        val target = payingEntry!!
        var refText by remember(target.id) { mutableStateOf("UTR-${target.bookingCode}") }
        AlertDialog(
            onDismissRequest = { payingEntry = null },
            title = { Text(lText(lang, "Mark Provider Payout Paid", "पेआउट भुगतान दर्ज करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${target.providerName} • ${formatInr(target.provider60)}",
                        style = MaterialTheme.typography.titleSmall,
                        color = VexoSolarBlue
                    )
                    OutlinedTextField(
                        value = refText,
                        onValueChange = { refText = it.take(120) },
                        label = { Text(lText(lang, "UTR / UPI / Bank Payout Ref *", "UTR / UPI संदर्भ नंबर *")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onMarkPayoutPaid(target.id, refText)
                        payingEntry = null
                    },
                    enabled = refText.trim().length >= 3,
                    colors = ButtonDefaults.buttonColors(containerColor = VexoEmeraldPrimary)
                ) {
                    Text(lText(lang, "Confirm Paid", "भुगतान कन्फर्म"))
                }
            },
            dismissButton = {
                TextButton(onClick = { payingEntry = null }) {
                    Text(lText(lang, "Cancel", "रद्द करें"))
                }
            }
        )
    }
}

@Composable
private fun SummaryMiniStat(
    label: String,
    value: String,
    color: androidx.compose.ui.graphics.Color
) {
    Column {
        Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = FontWeight.Bold
            ),
            color = color
        )
    }
}

@Composable
private fun LedgerEntryCard(
    entry: CommissionLedgerEntry,
    lang: AdminLanguage
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ledger_entry_${entry.bookingCode}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "#${entry.bookingCode}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    if (entry.adjustmentEntry) {
                        Spacer(modifier = Modifier.width(8.dp))
                        StatusPill(label = "REVERSAL", color = VexoError)
                    }
                }
                StatusPill(
                    label = entry.payoutStateEnum.name,
                    color = payoutColor(entry.payoutStateEnum)
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "${entry.providerName} • ${formatTimestamp(entry.createdAt)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    SummaryMiniStat(lText(lang, "Gross", "राशि"), formatInr(entry.grossBasis), MaterialTheme.colorScheme.onSurface)
                    SummaryMiniStat("Admin 40%", formatInr(entry.admin40), VexoEmeraldPrimary)
                    SummaryMiniStat("Provider 60%", formatInr(entry.provider60), VexoSolarBlue)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Tax ${formatInr(entry.tax)} • Gateway Fee ${formatInr(entry.gatewayFee)}" +
                    if (entry.refundAmount > 0) " • Refund ${formatInr(entry.refundAmount)}" else "",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (entry.reason.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = entry.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun PayoutWorkflowCard(
    entry: CommissionLedgerEntry,
    lang: AdminLanguage,
    onApprove: () -> Unit,
    onMarkPaid: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("payout_card_${entry.id}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(entry.providerName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = "#${entry.bookingCode} • Gross ${formatInr(entry.grossBasis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                StatusPill(
                    label = entry.payoutStateEnum.name,
                    color = payoutColor(entry.payoutStateEnum)
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = lText(lang, "Provider 60% Payout", "पार्टनर 60% देय"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatInr(entry.provider60),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = VexoSolarBlue
                    )
                }

                when (entry.payoutStateEnum) {
                    PayoutState.PENDING -> {
                        Button(
                            onClick = onApprove,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VexoSolarAmber)
                        ) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(lText(lang, "Approve", "स्वीकृत करें"))
                        }
                    }
                    PayoutState.APPROVED -> {
                        Button(
                            onClick = onMarkPaid,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VexoEmeraldPrimary)
                        ) {
                            Icon(Icons.Default.DoneAll, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(lText(lang, "Mark Paid", "भुगतान दर्ज"))
                        }
                    }
                    PayoutState.PAID -> {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = entry.payoutReference,
                                style = MaterialTheme.typography.labelSmall,
                                color = VexoEmeraldPrimary,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = formatTimestamp(entry.payoutTimestamp ?: entry.updatedAt),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    PayoutState.ADJUSTED -> Unit
                }
            }
        }
    }
}
