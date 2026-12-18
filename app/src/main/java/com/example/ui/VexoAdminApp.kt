package com.example.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Engineering
import androidx.compose.material.icons.filled.ReceiptLong
import androidx.compose.material.icons.filled.SolarPower
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.data.AdminLanguage
import com.example.data.VexoAdminRepository
import com.example.ui.auth.AuthScreen
import com.example.ui.auth.signOutAdmin
import com.example.ui.components.EmptyStatePanel
import com.example.ui.components.lText
import com.example.ui.screens.BookingDetailScreen
import com.example.ui.screens.BookingsScreen
import com.example.ui.screens.CatalogOpsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.screens.ProvidersScreen
import com.example.viewmodel.UiState
import com.example.viewmodel.VexoAdminViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class AdminDestination(val icon: ImageVector) {
    DASHBOARD(Icons.Default.Dashboard),
    BOOKINGS(Icons.Default.ReceiptLong),
    PROVIDERS(Icons.Default.Engineering),
    LEDGER(Icons.Default.AccountBalanceWallet),
    CATALOG(Icons.Default.Tune)
}

@Composable
fun VexoAdminRoot() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            VexoAdminWorkspace(
                currentUserId = user.uid,
                adminDisplayName = user.displayName ?: "VEXO Admin",
                adminEmail = user.email ?: ""
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VexoAdminWorkspace(
    currentUserId: String,
    adminDisplayName: String,
    adminEmail: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: VexoAdminViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                VexoAdminViewModel(
                    repository = VexoAdminRepository(db),
                    currentUserId = currentUserId,
                    adminDisplayName = adminDisplayName,
                    adminEmail = adminEmail
                )
            }
        }
    )

    val uiState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    var currentDestination by remember { mutableStateOf(AdminDestination.DASHBOARD) }
    var selectedBookingId by remember { mutableStateOf<String?>(null) }
    var triggerCreateBooking by remember { mutableStateOf(false) }

    val snapshot = (uiState as? UiState.Success)?.data
    val lang = snapshot?.settings?.languageEnum ?: AdminLanguage.EN

    // If a specific booking is open, show full detail overlay with BackHandler
    val activeBooking = remember(snapshot, selectedBookingId) {
        if (selectedBookingId == null) null
        else snapshot?.bookings?.firstOrNull { it.id == selectedBookingId }
    }

    if (activeBooking != null && snapshot != null) {
        BookingDetailScreen(
            booking = activeBooking,
            providers = snapshot.providers,
            settings = snapshot.settings,
            snackbarHostState = snackbarHostState,
            onBack = { selectedBookingId = null },
            onAssignProvider = viewModel::assignProvider,
            onUpdateStatus = { bk, st -> viewModel.updateBookingStatus(bk, st, snapshot.settings) },
            onVerifyPayment = { bk, ref -> viewModel.verifyPayment(bk, ref, snapshot.settings) },
            onUpdateQuote = viewModel::updateBookingQuote,
            onRefundBooking = { bk, amt, reason -> viewModel.refundBooking(bk, amt, reason, snapshot.settings) }
        )
        return
    }

    fun navLabel(dest: AdminDestination): String = when (dest) {
        AdminDestination.DASHBOARD -> lText(lang, "Dashboard", "डैशबोर्ड")
        AdminDestination.BOOKINGS -> lText(lang, "Bookings", "बुकिंग")
        AdminDestination.PROVIDERS -> lText(lang, "Providers", "पार्टनर")
        AdminDestination.LEDGER -> lText(lang, "40/60", "40/60")
        AdminDestination.CATALOG -> lText(lang, "Ops", "प्रबंधन")
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Color.White,
                                shadowElevation = 1.dp,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Image(
                                    painter = painterResource(id = R.drawable.vexo_logo),
                                    contentDescription = "VEXO Logo",
                                    contentScale = ContentScale.Fit,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(3.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "VEXO Admin",
                                    style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = navLabel(currentDestination),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    },
                    actions = {
                        if (snapshot != null) {
                            IconButton(
                                onClick = { viewModel.toggleLanguage(snapshot.settings) },
                                modifier = Modifier.testTag("toggle_language_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Translate,
                                    contentDescription = "Switch Language English / Hindi"
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        AdminDestination.entries.forEach { dest ->
                            NavigationBarItem(
                                selected = currentDestination == dest,
                                onClick = { currentDestination = dest },
                                icon = { Icon(dest.icon, contentDescription = navLabel(dest)) },
                                label = { Text(navLabel(dest), maxLines = 1) },
                                modifier = Modifier.testTag("nav_${dest.name.lowercase()}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(modifier = Modifier.fillMaxHeight()) {
                        AdminDestination.entries.forEach { dest ->
                            NavigationRailItem(
                                selected = currentDestination == dest,
                                onClick = { currentDestination = dest },
                                icon = { Icon(dest.icon, contentDescription = navLabel(dest)) },
                                label = { Text(navLabel(dest)) },
                                modifier = Modifier.testTag("rail_${dest.name.lowercase()}")
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (isMutating) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth().height(3.dp))
                    }

                    when (val state = uiState) {
                        UiState.Loading -> {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    CircularProgressIndicator()
                                    Spacer(modifier = Modifier.height(12.dp))
                                    Text(
                                        text = "Syncing VEXO Admin Workspace...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        is UiState.Error -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                EmptyStatePanel(
                                    icon = Icons.Default.SolarPower,
                                    title = "Connection Issue",
                                    message = state.message
                                )
                            }
                        }

                        is UiState.Success -> {
                            val data = state.data
                            when (currentDestination) {
                                AdminDestination.DASHBOARD -> DashboardScreen(
                                    snapshot = data,
                                    adminName = adminDisplayName,
                                    onOpenBookings = { currentDestination = AdminDestination.BOOKINGS },
                                    onOpenProviders = { currentDestination = AdminDestination.PROVIDERS },
                                    onOpenLedger = { currentDestination = AdminDestination.LEDGER },
                                    onOpenCatalog = { currentDestination = AdminDestination.CATALOG },
                                    onSelectBooking = { selectedBookingId = it.id },
                                    onQuickCreateBooking = {
                                        currentDestination = AdminDestination.BOOKINGS
                                        triggerCreateBooking = true
                                    }
                                )

                                AdminDestination.BOOKINGS -> BookingsScreen(
                                    bookings = data.bookings,
                                    services = data.services,
                                    providers = data.providers,
                                    settings = data.settings,
                                    showCreateDialogExternal = triggerCreateBooking,
                                    onDismissExternalCreate = { triggerCreateBooking = false },
                                    onSelectBooking = { selectedBookingId = it.id },
                                    onCreateBooking = viewModel::createBooking
                                )

                                AdminDestination.PROVIDERS -> ProvidersScreen(
                                    providers = data.providers,
                                    ledger = data.ledger,
                                    lang = data.settings.languageEnum,
                                    onSaveProvider = viewModel::saveProvider,
                                    onUpdateProviderStatus = viewModel::updateProviderStatus
                                )

                                AdminDestination.LEDGER -> LedgerScreen(
                                    ledger = data.ledger,
                                    kpi = data.kpi,
                                    lang = data.settings.languageEnum,
                                    onApprovePayout = viewModel::approvePayout,
                                    onMarkPayoutPaid = viewModel::markPayoutPaid
                                )

                                AdminDestination.CATALOG -> CatalogOpsScreen(
                                    services = data.services,
                                    tickets = data.tickets,
                                    settings = data.settings,
                                    adminName = adminDisplayName,
                                    adminEmail = adminEmail,
                                    onInitStandardCatalog = viewModel::initializeStandardCatalog,
                                    onSaveService = viewModel::saveService,
                                    onToggleServiceActive = viewModel::toggleServiceActive,
                                    onCreateTicket = viewModel::createSupportTicket,
                                    onUpdateTicket = viewModel::updateSupportTicket,
                                    onSaveSettings = viewModel::saveSettings,
                                    onSignOut = {
                                        signOutAdmin(
                                            credentialManager = credentialManager,
                                            scope = scope
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
