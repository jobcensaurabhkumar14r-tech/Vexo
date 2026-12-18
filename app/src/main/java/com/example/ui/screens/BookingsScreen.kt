package com.example.ui.screens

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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AdminLanguage
import com.example.data.AdminSettings
import com.example.data.BookingStatus
import com.example.data.PaymentMethod
import com.example.data.ServiceCategory
import com.example.data.ServiceProvider
import com.example.data.SolarBooking
import com.example.data.SolarService
import com.example.data.VerificationStatus
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.StatusPill
import com.example.ui.components.bookingStatusColor
import com.example.ui.components.bookingStatusLabel
import com.example.ui.components.formatInr
import com.example.ui.components.lText
import com.example.ui.components.paymentStatusColor
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.VexoEmeraldPrimary
import com.example.ui.theme.VexoSolarBlue
import kotlin.math.roundToLong

private enum class BookingFilterTab {
    ALL, PENDING, ACTIVE, COMPLETED, CANCELLED
}

@Composable
fun BookingsScreen(
    bookings: List<SolarBooking>,
    services: List<SolarService>,
    providers: List<ServiceProvider>,
    settings: AdminSettings,
    showCreateDialogExternal: Boolean,
    onDismissExternalCreate: () -> Unit,
    onSelectBooking: (SolarBooking) -> Unit,
    onCreateBooking: (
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
    ) -> Unit,
    modifier: Modifier = Modifier
) {
    val lang = settings.languageEnum
    var selectedTab by remember { mutableStateOf(BookingFilterTab.ALL) }
    var searchQuery by remember { mutableStateOf("") }
    var showCreateLocal by remember { mutableStateOf(false) }

    val pendingSet = setOf(
        BookingStatus.DRAFT,
        BookingStatus.PENDING_PAYMENT,
        BookingStatus.PENDING_CONFIRMATION,
        BookingStatus.NO_PROVIDER_AVAILABLE
    )
    val activeSet = setOf(
        BookingStatus.CONFIRMED,
        BookingStatus.PROVIDER_ASSIGNED,
        BookingStatus.ACCEPTED,
        BookingStatus.ON_THE_WAY,
        BookingStatus.ARRIVED,
        BookingStatus.IN_PROGRESS
    )
    val cancelledSet = setOf(
        BookingStatus.REJECTED,
        BookingStatus.CANCELLED,
        BookingStatus.REFUND_PENDING,
        BookingStatus.REFUNDED
    )

    val filtered = remember(bookings, selectedTab, searchQuery) {
        val byTab = when (selectedTab) {
            BookingFilterTab.ALL -> bookings
            BookingFilterTab.PENDING -> bookings.filter { it.statusEnum in pendingSet }
            BookingFilterTab.ACTIVE -> bookings.filter { it.statusEnum in activeSet }
            BookingFilterTab.COMPLETED -> bookings.filter { it.statusEnum == BookingStatus.COMPLETED }
            BookingFilterTab.CANCELLED -> bookings.filter { it.statusEnum in cancelledSet }
        }
        val q = searchQuery.trim().lowercase()
        if (q.isBlank()) byTab
        else byTab.filter {
            it.bookingCode.lowercase().contains(q) ||
                it.customerName.lowercase().contains(q) ||
                it.providerName.lowercase().contains(q) ||
                it.address.lowercase().contains(q)
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 88.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(lText(lang, "Search #VX ID, customer, area...", "#VX कोड, ग्राहक या पता खोजें..."))
                    },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("bookings_search_input")
                )
            }

            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BookingFilterTab.entries.forEach { tab ->
                        val label = when (tab) {
                            BookingFilterTab.ALL -> lText(lang, "All", "सभी")
                            BookingFilterTab.PENDING -> lText(lang, "Pending", "बाकी")
                            BookingFilterTab.ACTIVE -> lText(lang, "Active", "सक्रिय")
                            BookingFilterTab.COMPLETED -> lText(lang, "Completed", "पूर्ण")
                            BookingFilterTab.CANCELLED -> lText(lang, "Cancel/Refund", "रद्द/रिफंड")
                        }
                        FilterChip(
                            selected = selectedTab == tab,
                            onClick = { selectedTab = tab },
                            label = { Text(label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    EmptyStatePanel(
                        icon = Icons.Default.ReceiptLong,
                        title = lText(lang, "No Matching Bookings", "कोई बुकिंग नहीं मिली"),
                        message = lText(
                            lang,
                            "Log a customer booking or custom solar plant quotation to assign providers and manage payments.",
                            "पार्टनर असाइन करने और भुगतान प्रबंधित करने के लिए नई बुकिंग या कस्टम कोटेशन जोड़ें।"
                        ),
                        actionLabel = lText(lang, "New Booking", "नई बुकिंग"),
                        onAction = { showCreateLocal = true }
                    )
                }
            } else {
                items(filtered, key = { it.id }) { booking ->
                    BookingListCard(
                        booking = booking,
                        lang = lang,
                        onClick = { onSelectBooking(booking) }
                    )
                }
            }
        }

        FloatingActionButton(
            onClick = { showCreateLocal = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("create_booking_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Create Booking")
        }
    }

    if (showCreateLocal || showCreateDialogExternal) {
        CreateBookingDialog(
            services = services.filter { it.active },
            verifiedProviders = providers.filter {
                it.verificationEnum == VerificationStatus.VERIFIED && it.active
            },
            settings = settings,
            onDismiss = {
                showCreateLocal = false
                onDismissExternalCreate()
            },
            onCreate = { customerName, customerPhone, serviceId, serviceTitle, serviceCategory,
                         panelCount, capacityKw, roofType, address, slotDate, slotTime,
                         subtotal, discount, tax, gatewayFee, paymentMethod, provider, notes ->
                onCreateBooking(
                    customerName, customerPhone, serviceId, serviceTitle, serviceCategory,
                    panelCount, capacityKw, roofType, address, slotDate, slotTime,
                    subtotal, discount, tax, gatewayFee, paymentMethod, provider, notes
                )
                showCreateLocal = false
                onDismissExternalCreate()
            }
        )
    }
}

@Composable
private fun BookingListCard(
    booking: SolarBooking,
    lang: AdminLanguage,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("booking_card_${booking.bookingCode}")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "#${booking.bookingCode}",
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = JetBrainsMonoFontFamily,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    StatusPill(
                        label = booking.paymentStatusEnum.name,
                        color = paymentStatusColor(booking.paymentStatusEnum)
                    )
                }
                StatusPill(
                    label = bookingStatusLabel(booking.statusEnum, lang),
                    color = bookingStatusColor(booking.statusEnum)
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = booking.customerName,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "${booking.serviceTitle} • ${booking.panelCount} ${lText(lang, "Panels", "पैनल")} / ${booking.capacityKw} kW",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            Spacer(modifier = Modifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.LocationOn,
                    contentDescription = null,
                    tint = VexoSolarBlue,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = booking.address,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.CalendarToday,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "${booking.slotDate} • ${booking.slotTime}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    text = formatInr(booking.totalAmount),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = VexoEmeraldPrimary
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider()
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Engineering,
                        contentDescription = null,
                        tint = if (booking.providerId.isBlank()) MaterialTheme.colorScheme.tertiary else VexoEmeraldPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = booking.providerName.ifBlank {
                            lText(lang, "Unassigned — Tap to Dispatch", "असाइन नहीं — टैप करें")
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (booking.providerId.isBlank()) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurface
                    )
                }
                if (booking.ledgerCreated) {
                    Text(
                        text = "40/60 POSTED",
                        style = MaterialTheme.typography.labelSmall,
                        color = VexoEmeraldPrimary,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CreateBookingDialog(
    services: List<SolarService>,
    verifiedProviders: List<ServiceProvider>,
    settings: AdminSettings,
    onDismiss: () -> Unit,
    onCreate: (
        String, String, String, String, ServiceCategory,
        Int, Double, String, String, String, String,
        Double, Double, Double, Double, PaymentMethod, ServiceProvider?, String
    ) -> Unit
) {
    val lang = settings.languageEnum
    var customerName by remember { mutableStateOf("") }
    var customerPhone by remember { mutableStateOf("+91 ") }
    var selectedService by remember(services) { mutableStateOf(services.firstOrNull()) }
    var customServiceTitle by remember { mutableStateOf("Solar Panel Cleaning (Residential)") }
    var selectedCategory by remember { mutableStateOf(ServiceCategory.RESIDENTIAL) }
    var panelsText by remember { mutableStateOf("10") }
    var kwText by remember { mutableStateOf("5") }
    var includeExtraAccess by remember { mutableStateOf(false) }
    var roofType by remember { mutableStateOf("Flat Concrete Roof") }
    var address by remember { mutableStateOf("") }
    var slotDate by remember { mutableStateOf("18 Dec 2026") }
    var slotTime by remember { mutableStateOf("10:00 AM - 12:00 PM") }
    var manualSubtotalText by remember { mutableStateOf("") }
    var discountText by remember { mutableStateOf("0") }
    var paymentMethod by remember { mutableStateOf(PaymentMethod.UPI) }
    var selectedProvider by remember { mutableStateOf<ServiceProvider?>(null) }
    var notes by remember { mutableStateOf("") }

    val panels = panelsText.toIntOrNull() ?: 0
    val kw = kwText.toDoubleOrNull() ?: 0.0
    val autoSubtotal = selectedService?.estimateSubtotal(panels, kw, includeExtraAccess) ?: 500.0
    val subtotal = manualSubtotalText.toDoubleOrNull() ?: autoSubtotal
    val discount = (discountText.toDoubleOrNull() ?: 0.0).coerceIn(0.0, subtotal)
    val netAfterDiscount = (subtotal - discount).coerceAtLeast(0.0)
    val tax = ((netAfterDiscount * settings.taxPercent) / 100.0 * 100.0).roundToLong() / 100.0
    val gatewayFee = if (paymentMethod == PaymentMethod.CASH) 0.0
    else ((netAfterDiscount * settings.gatewayFeePercent) / 100.0 * 100.0).roundToLong() / 100.0
    val total = (((netAfterDiscount + tax + gatewayFee) * 100.0).roundToLong()) / 100.0

    val allowedMethods = if (settings.cashEnabled) {
        PaymentMethod.entries
    } else {
        listOf(PaymentMethod.UPI, PaymentMethod.GATEWAY)
    }

    val isValid = customerName.trim().length >= 2 &&
        customerPhone.trim().length >= 6 &&
        address.trim().length >= 3

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(lText(lang, "New Solar Cleaning Booking", "नई सोलर क्लीनिंग बुकिंग")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = customerName,
                    onValueChange = { customerName = it.take(100) },
                    label = { Text(lText(lang, "Customer Name *", "ग्राहक का नाम *")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = customerPhone,
                    onValueChange = { customerPhone = it.take(25) },
                    label = { Text(lText(lang, "Customer Phone *", "मोबाइल नंबर *")) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (services.isNotEmpty()) {
                    Text(
                        text = lText(lang, "Select Service", "सेवा चुनें"),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        services.forEach { svc ->
                            FilterChip(
                                selected = selectedService?.id == svc.id,
                                onClick = {
                                    selectedService = svc
                                    selectedCategory = svc.categoryEnum
                                    manualSubtotalText = ""
                                },
                                label = { Text(svc.title) }
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = customServiceTitle,
                        onValueChange = { customServiceTitle = it.take(100) },
                        label = { Text(lText(lang, "Service Title", "सेवा का नाम")) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = panelsText,
                        onValueChange = { if (it.all(Char::isDigit)) panelsText = it.take(5) },
                        label = { Text(lText(lang, "Panels", "पैनल")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = kwText,
                        onValueChange = { if (it.all { c -> c.isDigit() || c == '.' } && it.count { c -> c == '.' } <= 1) kwText = it.take(6) },
                        label = { Text("kW") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if ((selectedService?.extraAccessCharge ?: 0.0) > 0.0) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(
                            checked = includeExtraAccess,
                            onCheckedChange = { includeExtraAccess = it }
                        )
                        Text(
                            text = "${lText(lang, "Difficult/High Roof Access", "कठिन छत शुल्क")} (+${formatInr(selectedService?.extraAccessCharge ?: 0.0)})",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it.take(300) },
                    label = { Text(lText(lang, "Site Address *", "साइट का पता *")) },
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = slotDate,
                        onValueChange = { slotDate = it.take(40) },
                        label = { Text(lText(lang, "Date", "तारीख")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = slotTime,
                        onValueChange = { slotTime = it.take(40) },
                        label = { Text(lText(lang, "Time Slot", "समय")) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = roofType,
                    onValueChange = { roofType = it.take(60) },
                    label = { Text(lText(lang, "Roof / Site Type", "छत का प्रकार")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = manualSubtotalText,
                        onValueChange = { if (it.all { c -> c.isDigit() || c == '.' } && it.count { c -> c == '.' } <= 1) manualSubtotalText = it.take(8) },
                        label = { Text("Subtotal (${formatInr(autoSubtotal)})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = discountText,
                        onValueChange = { if (it.all { c -> c.isDigit() || c == '.' } && it.count { c -> c == '.' } <= 1) discountText = it.take(7) },
                        label = { Text(lText(lang, "Discount ₹", "छूट ₹")) },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    text = lText(lang, "Payment Method", "भुगतान माध्यम"),
                    style = MaterialTheme.typography.labelLarge
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    allowedMethods.forEach { method ->
                        FilterChip(
                            selected = paymentMethod == method,
                            onClick = { paymentMethod = method },
                            label = { Text(method.name) }
                        )
                    }
                }

                if (verifiedProviders.isNotEmpty()) {
                    Text(
                        text = lText(lang, "Assign Verified Provider (Optional)", "वेरिफाइड पार्टनर असाइन करें"),
                        style = MaterialTheme.typography.labelLarge
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedProvider == null,
                            onClick = { selectedProvider = null },
                            label = { Text(lText(lang, "Later", "बाद में")) }
                        )
                        verifiedProviders.forEach { prov ->
                            FilterChip(
                                selected = selectedProvider?.id == prov.id,
                                onClick = { selectedProvider = prov },
                                label = { Text(prov.name) }
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(500) },
                    label = { Text(lText(lang, "Access / Admin Notes", "नोट्स")) },
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "${lText(lang, "Estimated Total", "कुल अनुमानित राशि")}: ${formatInr(total)}",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = JetBrainsMonoFontFamily,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        Text(
                            text = "Subtotal ${formatInr(subtotal)} - Disc ${formatInr(discount)} + Tax ${formatInr(tax)} + Fee ${formatInr(gatewayFee)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val svc = selectedService
                    onCreate(
                        customerName,
                        customerPhone,
                        svc?.id ?: "",
                        svc?.title ?: customServiceTitle,
                        svc?.categoryEnum ?: selectedCategory,
                        panels,
                        kw,
                        roofType,
                        address,
                        slotDate,
                        slotTime,
                        subtotal,
                        discount,
                        tax,
                        gatewayFee,
                        paymentMethod,
                        selectedProvider,
                        notes
                    )
                },
                enabled = isValid
            ) {
                Text(lText(lang, "Create Booking", "बुकिंग बनाएं"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(lText(lang, "Cancel", "रद्द करें"))
            }
        }
    )
}
