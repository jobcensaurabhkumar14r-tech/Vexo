package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AdminLanguage
import com.example.data.AdminSettings
import com.example.data.CommissionBasis
import com.example.data.ServiceCategory
import com.example.data.SolarService
import com.example.data.SupportTicket
import com.example.data.TicketCategory
import com.example.data.TicketStatus
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.components.lText
import com.example.ui.components.ticketStatusColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.VexoEmeraldPrimary
import com.example.ui.theme.VexoError
import com.example.ui.theme.VexoSolarBlue

@Composable
fun CatalogOpsScreen(
    services: List<SolarService>,
    tickets: List<SupportTicket>,
    settings: AdminSettings,
    adminName: String,
    adminEmail: String,
    onInitStandardCatalog: () -> Unit,
    onSaveService: (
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
    ) -> Unit,
    onToggleServiceActive: (String, Boolean) -> Unit,
    onCreateTicket: (String, String, String, TicketCategory, String) -> Unit,
    onUpdateTicket: (String, TicketStatus, String) -> Unit,
    onSaveSettings: (Boolean, CommissionBasis, Double, Double, AdminLanguage) -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = settings.languageEnum
    var selectedTab by remember { mutableIntStateOf(0) }
    var editingService by remember { mutableStateOf<SolarService?>(null) }
    var showCreateService by remember { mutableStateOf(false) }
    var showCreateTicket by remember { mutableStateOf(false) }
    var editingTicket by remember { mutableStateOf<SupportTicket?>(null) }

    Column(modifier = modifier.fillMaxSize()) {
        PrimaryTabRow(selectedTabIndex = selectedTab) {
            Tab(
                selected = selectedTab == 0,
                onClick = { selectedTab = 0 },
                text = { Text(lText(lang, "Services", "सेवाएं")) },
                icon = { Icon(Icons.Default.Build, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedTab == 1,
                onClick = { selectedTab = 1 },
                text = { Text(lText(lang, "Support", "शिकायतें")) },
                icon = { Icon(Icons.Default.SupportAgent, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
            Tab(
                selected = selectedTab == 2,
                onClick = { selectedTab = 2 },
                text = { Text(lText(lang, "Settings", "सेटिंग्स")) },
                icon = { Icon(Icons.Default.Settings, contentDescription = null, modifier = Modifier.size(18.dp)) }
            )
        }

        when (selectedTab) {
            0 -> ServicesCatalogTab(
                services = services,
                lang = lang,
                onInitStandardCatalog = onInitStandardCatalog,
                onAddService = { showCreateService = true },
                onEditService = { editingService = it },
                onToggleActive = onToggleServiceActive
            )
            1 -> SupportTicketsTab(
                tickets = tickets,
                lang = lang,
                onAddTicket = { showCreateTicket = true },
                onSelectTicket = { editingTicket = it }
            )
            2 -> AdminSettingsTab(
                settings = settings,
                adminName = adminName,
                adminEmail = adminEmail,
                onSaveSettings = onSaveSettings,
                onSignOut = onSignOut
            )
        }
    }

    if (showCreateService || editingService != null) {
        ServiceEditorDialog(
            existing = editingService,
            lang = lang,
            onDismiss = {
                showCreateService = false
                editingService = null
            },
            onSave = { title, category, desc, active, quoteReq, base, perPanel, perKw, extra ->
                onSaveService(editingService?.id, title, category, desc, active, quoteReq, base, perPanel, perKw, extra)
                showCreateService = false
                editingService = null
            }
        )
    }

    if (showCreateTicket) {
        CreateTicketDialog(
            lang = lang,
            onDismiss = { showCreateTicket = false },
            onCreate = { name, phone, code, cat, msg ->
                onCreateTicket(name, phone, code, cat, msg)
                showCreateTicket = false
            }
        )
    }

    if (editingTicket != null) {
        val tkt = editingTicket!!
        var status by remember(tkt.id) { mutableStateOf(tkt.statusEnum) }
        var reply by remember(tkt.id) { mutableStateOf(tkt.adminReply) }
        AlertDialog(
            onDismissRequest = { editingTicket = null },
            title = { Text("${lText(lang, "Resolve Ticket", "शिकायत समाधान")} • ${tkt.customerName}") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(tkt.message, style = MaterialTheme.typography.bodyMedium)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TicketStatus.entries.forEach { st ->
                            FilterChip(
                                selected = status == st,
                                onClick = { status = st },
                                label = { Text(st.name.replace('_', ' ')) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = reply,
                        onValueChange = { reply = it.take(600) },
                        label = { Text(lText(lang, "Admin Resolution Note", "एडमिन उत्तर")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateTicket(tkt.id, status, reply)
                        editingTicket = null
                    }
                ) {
                    Text(lText(lang, "Save", "सेव करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTicket = null }) {
                    Text(lText(lang, "Cancel", "रद्द करें"))
                }
            }
        )
    }
}

@Composable
private fun ServicesCatalogTab(
    services: List<SolarService>,
    lang: AdminLanguage,
    onInitStandardCatalog: () -> Unit,
    onAddService: () -> Unit,
    onEditService: (SolarService) -> Unit,
    onToggleActive: (String, Boolean) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onAddService,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("add_service_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(lText(lang, "Add Service", "नई सेवा जोड़ें"))
                }
                if (services.isEmpty()) {
                    OutlinedButton(
                        onClick = onInitStandardCatalog,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("load_vexo_catalog_button")
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(lText(lang, "Load VEXO 4", "स्टैंडर्ड 4 सेवाएं"))
                    }
                }
            }
        }

        if (services.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.Build,
                    title = lText(lang, "Service Catalog Is Empty", "सेवा कैटलॉग खाली है"),
                    message = lText(
                        lang,
                        "Admin controls live pricing here. Tap 'Load VEXO 4' to set up Residential, Commercial, Society/Industrial, and Custom pricing slabs.",
                        "एडमिन यहीं से लाइव कीमतें नियंत्रित करता है। स्टैंडर्ड 4 सेवाएं जोड़ें या अपनी सेवा बनाएं।"
                    ),
                    actionLabel = lText(lang, "Load VEXO Standard Services", "VEXO स्टैंडर्ड सेवाएं जोड़ें"),
                    onAction = onInitStandardCatalog
                )
            }
        } else {
            items(services, key = { it.id }) { svc ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(svc.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                StatusPill(
                                    label = svc.category.replace('_', ' '),
                                    color = VexoSolarBlue,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                            Switch(
                                checked = svc.active,
                                onCheckedChange = { onToggleActive(svc.id, it) }
                            )
                            IconButton(onClick = { onEditService(svc) }) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Service", modifier = Modifier.size(20.dp))
                            }
                        }
                        if (svc.description.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = svc.description,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Base ${formatInr(svc.baseCharge)} • Panel ${formatInr(svc.perPanelCharge)} • kW ${formatInr(svc.perKwCharge)} • Access +${formatInr(svc.extraAccessCharge)}",
                            style = MaterialTheme.typography.labelSmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            color = VexoEmeraldPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SupportTicketsTab(
    tickets: List<SupportTicket>,
    lang: AdminLanguage,
    onAddTicket: () -> Unit,
    onSelectTicket: (SupportTicket) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Button(
                onClick = onAddTicket,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("add_ticket_button")
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(lText(lang, "Log Customer Support Ticket", "नई ग्राहक शिकायत दर्ज करें"))
            }
        }

        if (tickets.isEmpty()) {
            item {
                EmptyStatePanel(
                    icon = Icons.Default.SupportAgent,
                    title = lText(lang, "No Support Tickets", "कोई शिकायत नहीं है"),
                    message = lText(
                        lang,
                        "Track late-arrival escalations, refund inquiries, and service quality complaints here.",
                        "ग्राहकों की शिकायतें, देरी और रिफंड अनुरोध यहाँ ट्रैक करें।"
                    )
                )
            }
        } else {
            items(tickets, key = { it.id }) { ticket ->
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onSelectTicket(ticket) }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${ticket.customerName} ${if (ticket.bookingCode.isNotBlank()) "(#${ticket.bookingCode})" else ""}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            StatusPill(
                                label = ticket.statusEnum.name.replace('_', ' '),
                                color = ticketStatusColor(ticket.statusEnum)
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${ticket.category.replace('_', ' ')} • ${formatTimestamp(ticket.createdAt)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = VexoSolarBlue
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(ticket.message, style = MaterialTheme.typography.bodyMedium)
                        if (ticket.adminReply.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Admin: ${ticket.adminReply}",
                                style = MaterialTheme.typography.bodySmall,
                                color = VexoEmeraldPrimary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminSettingsTab(
    settings: AdminSettings,
    adminName: String,
    adminEmail: String,
    onSaveSettings: (Boolean, CommissionBasis, Double, Double, AdminLanguage) -> Unit,
    onSignOut: () -> Unit
) {
    val lang = settings.languageEnum
    var cashEnabled by remember(settings) { mutableStateOf(settings.cashEnabled) }
    var basis by remember(settings) { mutableStateOf(settings.basisEnum) }
    var taxText by remember(settings) { mutableStateOf(settings.taxPercent.toString()) }
    var feeText by remember(settings) { mutableStateOf(settings.gatewayFeePercent.toString()) }
    var preferredLang by remember(settings) { mutableStateOf(settings.languageEnum) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = lText(lang, "Accounting & Payment Rules", "लेखा और भुगतान नियम"),
                        style = MaterialTheme.typography.titleMedium
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(lText(lang, "Allow Cash on Delivery", "कैश भुगतान अनुमति"), style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = lText(lang, "Enable cash collection & reconciliation", "कैश कलेक्शन चालू या बंद करें"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = cashEnabled, onCheckedChange = { cashEnabled = it })
                    }

                    HorizontalDivider()

                    Text(
                        text = lText(lang, "40/60 Commission Basis (Blueprint Rule)", "40/60 कमीशन गणना आधार"),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = basis == CommissionBasis.SUBTOTAL,
                            onClick = { basis = CommissionBasis.SUBTOTAL },
                            label = { Text("Service Subtotal (Rec.)") }
                        )
                        FilterChip(
                            selected = basis == CommissionBasis.TOTAL,
                            onClick = { basis = CommissionBasis.TOTAL },
                            label = { Text("Customer Total") }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = taxText,
                            onValueChange = { if (it.all { c -> c.isDigit() || c == '.' } && it.count { c -> c == '.' } <= 1) taxText = it.take(6) },
                            label = { Text("Tax %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = feeText,
                            onValueChange = { if (it.all { c -> c.isDigit() || c == '.' } && it.count { c -> c == '.' } <= 1) feeText = it.take(6) },
                            label = { Text("Gateway Fee %") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Text(
                        text = lText(lang, "Admin App Language", "ऐप भाषा"),
                        style = MaterialTheme.typography.titleSmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = preferredLang == AdminLanguage.EN,
                            onClick = { preferredLang = AdminLanguage.EN },
                            label = { Text("English") }
                        )
                        FilterChip(
                            selected = preferredLang == AdminLanguage.HI,
                            onClick = { preferredLang = AdminLanguage.HI },
                            label = { Text("हिन्दी (Hindi)") }
                        )
                    }

                    Button(
                        onClick = {
                            onSaveSettings(
                                cashEnabled,
                                basis,
                                taxText.toDoubleOrNull() ?: 0.0,
                                feeText.toDoubleOrNull() ?: 0.0,
                                preferredLang
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_settings_button")
                    ) {
                        Text(lText(lang, "Save Admin Rules", "नियम सेव करें"))
                    }
                }
            }
        }

        item {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(lText(lang, "Admin Session", "एडमिन खाता"), style = MaterialTheme.typography.titleMedium)
                    Text(adminName.ifBlank { "VEXO Admin" }, style = MaterialTheme.typography.titleSmall)
                    if (adminEmail.isNotBlank()) {
                        Text(adminEmail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    OutlinedButton(
                        onClick = onSignOut,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = VexoError),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("sign_out_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(lText(lang, "Sign Out", "लॉग आउट"))
                    }
                }
            }
        }
    }
}

@Composable
private fun ServiceEditorDialog(
    existing: SolarService?,
    lang: AdminLanguage,
    onDismiss: () -> Unit,
    onSave: (String, ServiceCategory, String, Boolean, Boolean, Double, Double, Double, Double) -> Unit
) {
    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var category by remember(existing) { mutableStateOf(existing?.categoryEnum ?: ServiceCategory.RESIDENTIAL) }
    var desc by remember(existing) { mutableStateOf(existing?.description ?: "") }
    var active by remember(existing) { mutableStateOf(existing?.active ?: true) }
    var quoteRequired by remember(existing) { mutableStateOf(existing?.quoteRequired ?: false) }
    var base by remember(existing) { mutableStateOf((existing?.baseCharge ?: 200.0).toString()) }
    var perPanel by remember(existing) { mutableStateOf((existing?.perPanelCharge ?: 30.0).toString()) }
    var perKw by remember(existing) { mutableStateOf((existing?.perKwCharge ?: 0.0).toString()) }
    var extra by remember(existing) { mutableStateOf((existing?.extraAccessCharge ?: 100.0).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (existing == null) lText(lang, "Add Solar Service", "नई सेवा जोड़ें") else lText(lang, "Edit Service Pricing", "सेवा संपादित करें")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it.take(100) }, label = { Text("Title *") }, singleLine = true)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ServiceCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.name.replace('_', ' ')) }
                        )
                    }
                }
                OutlinedTextField(value = desc, onValueChange = { desc = it.take(500) }, label = { Text("Description") })
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = base, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' } && it.count { c -> c == '.' } <= 1) base = it.take(9) }, label = { Text("Base ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = perPanel, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' } && it.count { c -> c == '.' } <= 1) perPanel = it.take(9) }, label = { Text("/Panel ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = perKw, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' } && it.count { c -> c == '.' } <= 1) perKw = it.take(9) }, label = { Text("/kW ₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = extra, onValueChange = { if (it.all { c -> c.isDigit() || c == '.' } && it.count { c -> c == '.' } <= 1) extra = it.take(9) }, label = { Text("Access +₹") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true, modifier = Modifier.weight(1f)
                    )
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Custom Quote Required")
                    Switch(checked = quoteRequired, onCheckedChange = { quoteRequired = it })
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        title, category, desc, active, quoteRequired,
                        base.toDoubleOrNull() ?: 0.0,
                        perPanel.toDoubleOrNull() ?: 0.0,
                        perKw.toDoubleOrNull() ?: 0.0,
                        extra.toDoubleOrNull() ?: 0.0
                    )
                },
                enabled = title.trim().length >= 2
            ) {
                Text(lText(lang, "Save", "सेव करें"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(lText(lang, "Cancel", "रद्द करें")) }
        }
    )
}

@Composable
private fun CreateTicketDialog(
    lang: AdminLanguage,
    onDismiss: () -> Unit,
    onCreate: (String, String, String, TicketCategory, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var bookingCode by remember { mutableStateOf("") }
    var category by remember { mutableStateOf(TicketCategory.LATE_ARRIVAL) }
    var message by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(lText(lang, "Log Support Ticket", "शिकायत दर्ज करें")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it.take(100) }, label = { Text("Customer Name *") }, singleLine = true)
                OutlinedTextField(value = phone, onValueChange = { phone = it.take(25) }, label = { Text("Phone") }, singleLine = true)
                OutlinedTextField(value = bookingCode, onValueChange = { bookingCode = it.take(30) }, label = { Text("Booking Code (e.g. VX12345)") }, singleLine = true)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TicketCategory.entries.forEach { cat ->
                        FilterChip(
                            selected = category == cat,
                            onClick = { category = cat },
                            label = { Text(cat.name.replace('_', ' ')) }
                        )
                    }
                }
                OutlinedTextField(value = message, onValueChange = { message = it.take(600) }, label = { Text("Issue Details *") })
            }
        },
        confirmButton = {
            Button(
                onClick = { onCreate(name, phone, bookingCode, category, message) },
                enabled = name.trim().length >= 2 && message.trim().length >= 3
            ) {
                Text(lText(lang, "Submit", "दर्ज करें"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(lText(lang, "Cancel", "रद्द करें")) }
        }
    )
}
