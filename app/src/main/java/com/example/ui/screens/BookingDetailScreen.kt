package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.Payments
import androidx.compose.material.icons.filled.Receipt
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.AdminSettings
import com.example.data.BookingStatus
import com.example.data.CommissionCalculator
import com.example.data.PaymentStatus
import com.example.data.ServiceProvider
import com.example.data.SolarBooking
import com.example.data.VerificationStatus
import com.example.ui.components.StatusPill
import com.example.ui.components.bookingStatusColor
import com.example.ui.components.bookingStatusLabel
import com.example.ui.components.formatInr
import com.example.ui.components.formatTimestamp
import com.example.ui.components.lText
import com.example.ui.components.paymentStatusColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.VexoEmeraldPrimary
import com.example.ui.theme.VexoError
import com.example.ui.theme.VexoSolarBlue

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BookingDetailScreen(
    booking: SolarBooking,
    providers: List<ServiceProvider>,
    settings: AdminSettings,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onAssignProvider: (SolarBooking, ServiceProvider) -> Unit,
    onUpdateStatus: (SolarBooking, BookingStatus) -> Unit,
    onVerifyPayment: (SolarBooking, String) -> Unit,
    onUpdateQuote: (String, Double, Double, Double, Double) -> Unit,
    onRefundBooking: (SolarBooking, Double, String) -> Unit
) {
    BackHandler(onBack = onBack)

    val lang = settings.languageEnum
    val verifiedProviders = remember(providers) {
        providers.filter { it.verificationEnum == VerificationStatus.VERIFIED && it.active }
    }
    val splitPreview = remember(booking, settings) {
        CommissionCalculator.calculateFromBooking(booking, settings)
    }

    var showVerifyPayDialog by remember { mutableStateOf(false) }
    var showQuoteDialog by remember { mutableStateOf(false) }
    var showRefundDialog by remember { mutableStateOf(false) }
    var showInvoiceDialog by remember { mutableStateOf(false) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = "#${booking.bookingCode}",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontFamily = JetBrainsMonoFontFamily
                            )
                        )
                        Text(
                            text = booking.customerName,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("booking_detail_back")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    TextButton(
                        onClick = { showInvoiceDialog = true },
                        modifier = Modifier.testTag("view_invoice_button")
                    ) {
                        Icon(Icons.Default.Receipt, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(lText(lang, "Invoice", "इनवॉइस"))
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Booking Overview & Site Specs
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            StatusPill(
                                label = bookingStatusLabel(booking.statusEnum, lang),
                                color = bookingStatusColor(booking.statusEnum)
                            )
                            StatusPill(
                                label = "${booking.paymentMethod} • ${booking.paymentStatus}",
                                color = paymentStatusColor(booking.paymentStatusEnum)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(booking.serviceTitle, style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "${booking.customerName} (${booking.customerPhone})",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Text(
                            text = "${booking.panelCount} Panels • ${booking.capacityKw} kW • ${booking.roofType}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = booking.address,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${lText(lang, "Slot", "समय")}: ${booking.slotDate} • ${booking.slotTime}",
                            style = MaterialTheme.typography.bodySmall,
                            color = VexoSolarBlue
                        )
                        if (booking.notes.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${lText(lang, "Notes", "नोट्स")}: ${booking.notes}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            // 2. Dispatch / Assign Verified Provider
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Engineering,
                                contentDescription = null,
                                tint = VexoEmeraldPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = lText(lang, "Provider Dispatch", "पार्टनर डिस्पैच"),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = if (booking.providerName.isNotBlank()) {
                                "${lText(lang, "Assigned to", "असाइन पार्टनर")}: ${booking.providerName}"
                            } else {
                                lText(lang, "No provider assigned yet. Select a verified partner below:", "अभी कोई पार्टनर असाइन नहीं है। नीचे से चुनें:")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        if (verifiedProviders.isEmpty()) {
                            Text(
                                text = lText(
                                    lang,
                                    "Add and verify a provider in the Providers tab to assign.",
                                    "असाइन करने के लिए पार्टनर्स टैब में वेरिफाइड पार्टनर जोड़ें।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        } else {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                verifiedProviders.forEach { prov ->
                                    FilterChip(
                                        selected = booking.providerId == prov.id,
                                        onClick = { onAssignProvider(booking, prov) },
                                        label = { Text("${prov.name} (${prov.serviceAreas.ifBlank { "All" }})") }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Booking Lifecycle Stepper (Blueprint Page 5)
            item {
                Card(
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = lText(lang, "Service Lifecycle Status", "बुकिंग स्टेटस अपडेट"),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = lText(
                                lang,
                                "Commission 40/60 ledger auto-posts ONLY when Completed AND Payment Verified.",
                                "40/60 कमीशन लेजर केवल काम पूर्ण और भुगतान वेरिफाई होने पर ही बनता है।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BookingStatus.activePipeline.forEach { st ->
                                FilterChip(
                                    selected = booking.statusEnum == st,
                                    enabled = booking.statusEnum != BookingStatus.REFUNDED,
                                    onClick = { onUpdateStatus(booking, st) },
                                    label = { Text(bookingStatusLabel(st, lang)) }
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(
                                BookingStatus.NO_PROVIDER_AVAILABLE,
                                BookingStatus.CANCELLED,
                                BookingStatus.REJECTED
                            ).forEach { alt ->
                                FilterChip(
                                    selected = booking.statusEnum == alt,
                                    enabled = booking.statusEnum != BookingStatus.REFUNDED,
                                    onClick = { onUpdateStatus(booking, alt) },
                                    label = { Text(bookingStatusLabel(alt, lang)) }
                                )
                            }
                        }
                    }
                }
            }

            // 4. Billing, Payment Verification & 40/60 Split Preview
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
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = lText(lang, "Billing & 40/60 Split", "बिलिंग और 40/60 विभाजन"),
                                style = MaterialTheme.typography.titleMedium
                            )
                            if (booking.statusEnum != BookingStatus.REFUNDED && !booking.ledgerCreated) {
                                TextButton(onClick = { showQuoteDialog = true }) {
                                    Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(lText(lang, "Edit Quote", "कोटेशन बदलें"))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        BillLineRow(lText(lang, "Service Subtotal", "सेवा राशि"), formatInr(booking.subtotal))
                        if (booking.discount > 0) {
                            BillLineRow(lText(lang, "Discount", "छूट"), "-${formatInr(booking.discount)}")
                        }
                        BillLineRow(lText(lang, "Tax", "टैक्स"), formatInr(booking.tax))
                        BillLineRow(lText(lang, "Gateway Fee", "गेटवे शुल्क"), formatInr(booking.gatewayFee))
                        HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                        BillLineRow(
                            label = lText(lang, "Total Payable", "कुल देय राशि"),
                            value = formatInr(booking.totalAmount),
                            bold = true
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        Surface(
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = "${lText(lang, "Admin", "एडमिन")} ${settings.adminPercent}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VexoEmeraldPrimary
                                    )
                                    Text(
                                        text = formatInr(splitPreview.adminShare),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = VexoEmeraldPrimary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${lText(lang, "Provider", "पार्टनर")} ${settings.providerPercent}%",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = VexoSolarBlue
                                    )
                                    Text(
                                        text = formatInr(splitPreview.providerShare),
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontFamily = JetBrainsMonoFontFamily,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = VexoSolarBlue
                                    )
                                }
                            }
                        }

                        if (booking.paymentReference.isNotBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "${lText(lang, "Payment Ref", "पेमेंट संदर्भ")}: ${booking.paymentReference}",
                                style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (booking.refundReason.isNotBlank()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "${lText(lang, "Refund Reason", "रिफंड कारण")}: ${booking.refundReason}",
                                style = MaterialTheme.typography.bodySmall,
                                color = VexoError
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (booking.paymentStatusEnum != PaymentStatus.VERIFIED &&
                                booking.statusEnum != BookingStatus.REFUNDED
                            ) {
                                Button(
                                    onClick = { showVerifyPayDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = VexoEmeraldPrimary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("verify_payment_button")
                                ) {
                                    Icon(Icons.Default.Payments, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(lText(lang, "Verify Payment", "भुगतान वेरिफाई"))
                                }
                            }
                            if (booking.statusEnum != BookingStatus.REFUNDED &&
                                booking.paymentStatusEnum == PaymentStatus.VERIFIED
                            ) {
                                OutlinedButton(
                                    onClick = { showRefundDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = VexoError),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("refund_booking_button")
                                ) {
                                    Icon(Icons.Default.Replay, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(lText(lang, "Refund & Adjust", "रिफंड करें"))
                                }
                            }
                        }

                        if (booking.ledgerCreated) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = VexoEmeraldPrimary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = lText(
                                        lang,
                                        "Immutable 40/60 commission entry posted to Ledger (duplicate-protected).",
                                        "40/60 कमीशन लेजर में सुरक्षित रूप से दर्ज हो चुका है।"
                                    ),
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

    if (showVerifyPayDialog) {
        var refText by remember { mutableStateOf(booking.paymentReference.ifBlank { "TXN-${booking.bookingCode}" }) }
        AlertDialog(
            onDismissRequest = { showVerifyPayDialog = false },
            title = { Text(lText(lang, "Verify Customer Payment", "भुगतान सत्यापित करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "${lText(lang, "Amount", "राशि")}: ${formatInr(booking.totalAmount)} (${booking.paymentMethod})",
                        style = MaterialTheme.typography.titleSmall
                    )
                    OutlinedTextField(
                        value = refText,
                        onValueChange = { refText = it.take(120) },
                        label = { Text(lText(lang, "Gateway / UPI / Cash Reference", "ट्रांजैक्शन संदर्भ")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onVerifyPayment(booking, refText)
                        showVerifyPayDialog = false
                    }
                ) {
                    Text(lText(lang, "Mark Verified", "वेरिफाई करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showVerifyPayDialog = false }) {
                    Text(lText(lang, "Cancel", "रद्द करें"))
                }
            }
        )
    }

    if (showQuoteDialog) {
        var subText by remember { mutableStateOf(booking.subtotal.toString()) }
        var discText by remember { mutableStateOf(booking.discount.toString()) }
        var taxText by remember { mutableStateOf(booking.tax.toString()) }
        var feeText by remember { mutableStateOf(booking.gatewayFee.toString()) }
        AlertDialog(
            onDismissRequest = { showQuoteDialog = false },
            title = { Text(lText(lang, "Approve / Edit Quote", "कोटेशन संपादित करें")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = subText,
                        onValueChange = { if (it.all { c -> c.isDigit() || c == '.' } && it.count { c -> c == '.' } <= 1) subText = it.take(9) },
                        label = { Text("Service Subtotal (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = discText,
                        onValueChange = { if (it.all { c -> c.isDigit() || c == '.' } && it.count { c -> c == '.' } <= 1) discText = it.take(9) },
                        label = { Text("Discount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = taxText,
                        onValueChange = { if (it.all { c -> c.isDigit() || c == '.' } && it.count { c -> c == '.' } <= 1) taxText = it.take(9) },
                        label = { Text("Tax (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = feeText,
                        onValueChange = { if (it.all { c -> c.isDigit() || c == '.' } && it.count { c -> c == '.' } <= 1) feeText = it.take(9) },
                        label = { Text("Gateway Fee (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateQuote(
                            booking.id,
                            subText.toDoubleOrNull() ?: booking.subtotal,
                            discText.toDoubleOrNull() ?: 0.0,
                            taxText.toDoubleOrNull() ?: 0.0,
                            feeText.toDoubleOrNull() ?: 0.0
                        )
                        showQuoteDialog = false
                    }
                ) {
                    Text(lText(lang, "Update Bill", "अपडेट करें"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showQuoteDialog = false }) {
                    Text(lText(lang, "Cancel", "रद्द करें"))
                }
            }
        )
    }

    if (showRefundDialog) {
        var amountText by remember { mutableStateOf(booking.totalAmount.toString()) }
        var reasonText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRefundDialog = false },
            title = { Text(lText(lang, "Process Refund & Reversing Entry", "रिफंड और लेजर एडजस्टमेंट")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = lText(
                            lang,
                            "Per VEXO accounting rules, historical ledger rows are never modified. A reversing adjustment entry will be recorded.",
                            "पुराने लेजर को बदला नहीं जाएगा; एक अलग रिवर्सल एडजस्टमेंट एंट्री दर्ज की जाएगी।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = amountText,
                        onValueChange = { if (it.all { c -> c.isDigit() || c == '.' } && it.count { c -> c == '.' } <= 1) amountText = it.take(9) },
                        label = { Text("Refund Amount (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = reasonText,
                        onValueChange = { reasonText = it.take(300) },
                        label = { Text(lText(lang, "Refund Reason *", "रिफंड का कारण *")) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRefundBooking(
                            booking,
                            amountText.toDoubleOrNull() ?: booking.totalAmount,
                            reasonText
                        )
                        showRefundDialog = false
                    },
                    enabled = reasonText.trim().length >= 3,
                    colors = ButtonDefaults.buttonColors(containerColor = VexoError)
                ) {
                    Text(lText(lang, "Confirm Refund", "रिफंड कन्फर्म"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showRefundDialog = false }) {
                    Text(lText(lang, "Cancel", "रद्द करें"))
                }
            }
        )
    }

    if (showInvoiceDialog) {
        AlertDialog(
            onDismissRequest = { showInvoiceDialog = false },
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        shadowElevation = 1.dp,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.vexo_logo),
                            contentDescription = "VEXO Logo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(4.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("VEXO DIGITAL INVOICE", color = VexoEmeraldPrimary, fontWeight = FontWeight.Bold)
                        Text(
                            text = "Invoice #${booking.bookingCode} • ${formatTimestamp(booking.createdAt)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text("VEXO Solar Panel Cleaning Services", style = MaterialTheme.typography.titleSmall)
                    HorizontalDivider()
                    BillLineRow("Customer", booking.customerName)
                    BillLineRow("Phone", booking.customerPhone)
                    BillLineRow("Service", booking.serviceTitle)
                    BillLineRow("System", "${booking.panelCount} Panels / ${booking.capacityKw} kW")
                    BillLineRow("Schedule", "${booking.slotDate}, ${booking.slotTime}")
                    HorizontalDivider()
                    BillLineRow("Subtotal", formatInr(booking.subtotal))
                    BillLineRow("Discount", "-${formatInr(booking.discount)}")
                    BillLineRow("Tax", formatInr(booking.tax))
                    BillLineRow("Gateway Fee", formatInr(booking.gatewayFee))
                    BillLineRow("Amount Paid", formatInr(booking.totalAmount), bold = true)
                    HorizontalDivider()
                    BillLineRow("Admin Commission (${settings.adminPercent}%)", formatInr(splitPreview.adminShare))
                    BillLineRow("Provider Share (${settings.providerPercent}%)", formatInr(splitPreview.providerShare))
                    if (booking.paymentReference.isNotBlank()) {
                        BillLineRow("Payment Ref", booking.paymentReference)
                    }
                }
            },
            confirmButton = {
                Button(onClick = { showInvoiceDialog = false }) {
                    Text(lText(lang, "Close", "बंद करें"))
                }
            }
        )
    }
}

@Composable
private fun BillLineRow(
    label: String,
    value: String,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium,
            color = if (bold) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = (if (bold) MaterialTheme.typography.titleSmall else MaterialTheme.typography.bodyMedium).copy(
                fontFamily = JetBrainsMonoFontFamily,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
            )
        )
    }
}
