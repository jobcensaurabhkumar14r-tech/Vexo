package com.example.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Wallet
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AdminLanguage
import com.example.data.CommissionLedgerEntry
import com.example.data.PayoutState
import com.example.data.ServiceProvider
import com.example.data.VerificationStatus
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.lText
import com.example.ui.components.verificationColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.VexoEmeraldPrimary
import com.example.ui.theme.VexoError
import com.example.ui.theme.VexoSolarBlue

@Composable
fun ProvidersScreen(
    providers: List<ServiceProvider>,
    ledger: List<CommissionLedgerEntry>,
    lang: AdminLanguage,
    onSaveProvider: (
        existingId: String?,
        name: String,
        phone: String,
        serviceAreas: String,
        payoutRef: String,
        verificationStatus: VerificationStatus,
        active: Boolean
    ) -> Unit,
    onUpdateProviderStatus: (String, VerificationStatus, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedFilter by remember { mutableStateOf<VerificationStatus?>(null) }
    var editingProvider by remember { mutableStateOf<ServiceProvider?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    val filtered = remember(providers, selectedFilter) {
        if (selectedFilter == null) providers
        else providers.filter { it.verificationEnum == selectedFilter }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedFilter == null,
                        onClick = { selectedFilter = null },
                        label = { Text("${lText(lang, "All", "सभी")} (${providers.size})") }
                    )
                    VerificationStatus.entries.forEach { st ->
                        val count = providers.count { it.verificationEnum == st }
                        FilterChip(
                            selected = selectedFilter == st,
                            onClick = { selectedFilter = st },
                            label = { Text("${st.name} ($count)") }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Default.Engineering,
                        title = lText(lang, "No Service Partners Found", "कोई सर्विस पार्टनर नहीं मिला"),
                        message = lText(
                            lang,
                            "Register verified solar cleaning technicians with their service areas and UPI/bank payout references.",
                            "सोलर क्लीनिंग पार्टनर्स को उनके एरिया और UPI/बैंक पेआउट जानकारी के साथ जोड़ें।"
                        ),
                        actionLabel = lText(lang, "Add Service Partner", "पार्टनर जोड़ें"),
                        onAction = { showCreateDialog = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { provider ->
                    val providerEntries = ledger.filter { it.providerId == provider.id }
                    val earned60 = providerEntries.sumOf { it.provider60 }
                    val pendingPayout = providerEntries
                        .filter { !it.adjustmentEntry && (it.payoutStateEnum == PayoutState.PENDING || it.payoutStateEnum == PayoutState.APPROVED) }
                        .sumOf { it.provider60 }

                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("provider_card_${provider.id}")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = provider.name,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Phone,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text(
                                            text = provider.phone,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                StatusPill(
                                    label = provider.verificationEnum.name,
                                    color = verificationColor(provider.verificationEnum)
                                )
                                IconButton(
                                    onClick = { editingProvider = provider },
                                    modifier = Modifier.testTag("edit_provider_${provider.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Edit,
                                        contentDescription = "Edit Provider",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (provider.serviceAreas.isNotBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.LocationOn,
                                        contentDescription = null,
                                        tint = VexoSolarBlue,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = provider.serviceAreas,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            if (provider.payoutDetailsReference.isNotBlank()) {
                                Spacer(modifier = Modifier.height(4.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Default.Wallet,
                                        contentDescription = null,
                                        tint = VexoEmeraldPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${lText(lang, "Payout", "पेआउट")}: ${provider.payoutDetailsReference}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            HorizontalDivider()
                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = "${provider.completedJobs} ${lText(lang, "Jobs", "काम")} • ${lText(lang, "60% Earned", "60% आय")}: ${formatInr(earned60)}",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily
                                        ),
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                    Text(
                                        text = "${lText(lang, "Pending Payout", "बाकी भुगतान")}: ${formatInr(pendingPayout)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = VexoSolarBlue
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = if (provider.active) lText(lang, "Active", "सक्रिय") else lText(lang, "Paused", "रोका गया"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Switch(
                                        checked = provider.active,
                                        onCheckedChange = { checked ->
                                            onUpdateProviderStatus(provider.id, provider.verificationEnum, checked)
                                        }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (provider.verificationEnum != VerificationStatus.VERIFIED) {
                                    Button(
                                        onClick = {
                                            onUpdateProviderStatus(provider.id, VerificationStatus.VERIFIED, true)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = VexoEmeraldPrimary),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.CheckCircle,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(lText(lang, "Verify Partner", "वेरिफाई करें"))
                                    }
                                }
                                if (provider.verificationEnum != VerificationStatus.SUSPENDED) {
                                    OutlinedButton(
                                        onClick = {
                                            onUpdateProviderStatus(provider.id, VerificationStatus.SUSPENDED, false)
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = VexoError),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Block,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(lText(lang, "Suspend", "निलंबित"))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_provider_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Provider")
        }
    }

    if (showCreateDialog || editingProvider != null) {
        ProviderEditorDialog(
            existing = editingProvider,
            lang = lang,
            onDismiss = {
                showCreateDialog = false
                editingProvider = null
            },
            onSave = { name, phone, areas, payoutRef, status, active ->
                onSaveProvider(editingProvider?.id, name, phone, areas, payoutRef, status, active)
                showCreateDialog = false
                editingProvider = null
            }
        )
    }
}

@Composable
private fun ProviderEditorDialog(
    existing: ServiceProvider?,
    lang: AdminLanguage,
    onDismiss: () -> Unit,
    onSave: (String, String, String, String, VerificationStatus, Boolean) -> Unit
) {
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var phone by remember(existing) { mutableStateOf(existing?.phone ?: "") }
    var areas by remember(existing) { mutableStateOf(existing?.serviceAreas ?: "") }
    var payoutRef by remember(existing) { mutableStateOf(existing?.payoutDetailsReference ?: "") }
    var status by remember(existing) { mutableStateOf(existing?.verificationEnum ?: VerificationStatus.VERIFIED) }
    var active by remember(existing) { mutableStateOf(existing?.active ?: true) }

    val isValid = name.trim().length >= 2 && phone.trim().length >= 6

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing == null) lText(lang, "Add Service Partner", "नया पार्टनर जोड़ें")
                else lText(lang, "Edit Service Partner", "पार्टनर संपादित करें")
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(100) },
                    label = { Text(lText(lang, "Full Name *", "पूरा नाम *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it.take(25) },
                    label = { Text(lText(lang, "Mobile Number *", "मोबाइल नंबर *")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = areas,
                    onValueChange = { areas = it.take(200) },
                    label = { Text(lText(lang, "Service Areas (City/Zones)", "सेवा क्षेत्र")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = payoutRef,
                    onValueChange = { payoutRef = it.take(120) },
                    label = { Text(lText(lang, "Payout UPI / Bank Reference", "पेआउट UPI / बैंक विवरण")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = lText(lang, "KYC Verification Status", "KYC स्थिति"),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VerificationStatus.entries.forEach { st ->
                        FilterChip(
                            selected = status == st,
                            onClick = { status = st },
                            label = { Text(st.name) }
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(lText(lang, "Active for Dispatch", "डिस्पैच के लिए सक्रिय"))
                    Switch(checked = active, onCheckedChange = { active = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(name, phone, areas, payoutRef, status, active) },
                enabled = isValid
            ) {
                Text(lText(lang, "Save", "सेव करें"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(lText(lang, "Cancel", "रद्द करें"))
            }
        }
    )
}
