package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.data.model.AppointmentEntity
import com.example.data.model.ClientEntity
import com.example.domain.WhatsAppMessageKind
import com.example.ui.components.BarberiaLogo
import com.example.ui.components.WhatsAppConfirmationDialog
import com.example.ui.screens.AppointmentFormModal
import com.example.ui.screens.AppointmentsScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.ClientFormDialog
import com.example.ui.screens.ClientsScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.ManagementHubScreen
import com.example.ui.screens.RatingDeepLinkScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.ServicesScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.WhatsAppComposerModal
import com.example.ui.theme.BarberiaPalette
import com.example.ui.viewmodel.BarberiaViewModel
import com.example.ui.viewmodel.RatingScreenState

object BarberiaRoutes {
    const val DASHBOARD = "dashboard"
    const val APPOINTMENTS = "appointments"
    const val CLIENTS = "clients"
    const val CALENDAR = "calendar"
    const val HUB = "hub"
    const val SERVICES = "services"
    const val REPORTS = "reports"
    const val SETTINGS = "settings"
}

private data class NavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

@Composable
fun BarberiaApp(viewModel: BarberiaViewModel) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    val isBootstrapping by viewModel.isBootstrapping.collectAsStateWithLifecycle()
    val shopConfig by viewModel.shopConfig.collectAsStateWithLifecycle()
    val schedules by viewModel.schedules.collectAsStateWithLifecycle()
    val services by viewModel.services.collectAsStateWithLifecycle()
    val clients by viewModel.clients.collectAsStateWithLifecycle()
    val appointments by viewModel.appointments.collectAsStateWithLifecycle()
    val recentActivities by viewModel.recentActivities.collectAsStateWithLifecycle()
    val dashboardSummary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val reportsSummary by viewModel.reportsSummary.collectAsStateWithLifecycle()
    val feedback by viewModel.feedback.collectAsStateWithLifecycle()
    val postActionOffer by viewModel.postActionWhatsAppOffer.collectAsStateWithLifecycle()
    val pendingWaConfirmation by viewModel.pendingWhatsAppConfirmation.collectAsStateWithLifecycle()
    val ratingScreenState by viewModel.ratingScreenState.collectAsStateWithLifecycle()

    LaunchedEffect(feedback?.id) {
        val current = feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(current.message)
        viewModel.clearFeedback()
    }

    // 1. Deep Link Rating Screen (opened exclusively from individual WhatsApp link)
    if (ratingScreenState !is RatingScreenState.Idle) {
        BackHandler { viewModel.closeRatingDeepLink() }
        RatingDeepLinkScreen(
            state = ratingScreenState,
            logoPath = shopConfig?.logoPath,
            onSubmitRating = { stars, comment -> viewModel.submitRating(stars, comment) },
            onClose = { viewModel.closeRatingDeepLink() }
        )
        return
    }

    // 2. Loading Bootstrap
    if (isBootstrapping) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(BarberiaPalette.ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            CircularProgressIndicator(color = BarberiaPalette.CrimsonPrimary)
        }
        return
    }

    // 3. Main Adaptive App
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: BarberiaRoutes.DASHBOARD

    var showAppointmentModal by remember { mutableStateOf(false) }
    var editingAppointment by remember { mutableStateOf<AppointmentEntity?>(null) }
    var preselectedDateIso by remember { mutableStateOf<String?>(null) }

    var showClientDialog by remember { mutableStateOf(false) }
    var editingClient by remember { mutableStateOf<ClientEntity?>(null) }

    var showWhatsAppModal by remember { mutableStateOf(false) }
    var waInitialAppointment by remember { mutableStateOf<AppointmentEntity?>(null) }
    var waInitialClient by remember { mutableStateOf<ClientEntity?>(null) }

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val compactNavItems = listOf(
        NavDestination(BarberiaRoutes.DASHBOARD, "Inicio", Icons.Filled.Home),
        NavDestination(BarberiaRoutes.APPOINTMENTS, "Turnos", Icons.Filled.EventNote),
        NavDestination(BarberiaRoutes.CLIENTS, "Clientes", Icons.Filled.Groups),
        NavDestination(BarberiaRoutes.CALENDAR, "Agenda", Icons.Filled.CalendarMonth),
        NavDestination(BarberiaRoutes.HUB, "Gestión", Icons.Filled.Tune)
    )

    val railNavItems = listOf(
        NavDestination(BarberiaRoutes.DASHBOARD, "Inicio", Icons.Filled.Home),
        NavDestination(BarberiaRoutes.APPOINTMENTS, "Turnos", Icons.Filled.EventNote),
        NavDestination(BarberiaRoutes.CLIENTS, "Clientes", Icons.Filled.Groups),
        NavDestination(BarberiaRoutes.CALENDAR, "Agenda", Icons.Filled.CalendarMonth),
        NavDestination(BarberiaRoutes.SERVICES, "Servicios", Icons.Filled.ContentCut),
        NavDestination(BarberiaRoutes.REPORTS, "Reportes", Icons.Filled.BarChart),
        NavDestination(BarberiaRoutes.SETTINGS, "Ajustes", Icons.Filled.Settings)
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(BarberiaPalette.ObsidianBg)
    ) {
        val isWideScreen = maxWidth >= 700.dp

        Scaffold(
            containerColor = BarberiaPalette.ObsidianBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = BarberiaPalette.CharcoalElevated,
                        contentColor = BarberiaPalette.PureWhite,
                        actionColor = BarberiaPalette.CrimsonPrimary
                    )
                }
            },
            bottomBar = {
                if (!isWideScreen) {
                    NavigationBar(
                        containerColor = BarberiaPalette.CharcoalSurface,
                        contentColor = BarberiaPalette.PureWhite,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        compactNavItems.forEach { item ->
                            val selected = currentRoute == item.route ||
                                (item.route == BarberiaRoutes.HUB && currentRoute in setOf(
                                    BarberiaRoutes.SERVICES,
                                    BarberiaRoutes.REPORTS,
                                    BarberiaRoutes.SETTINGS
                                ))
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = BarberiaPalette.PureWhite,
                                    selectedTextColor = BarberiaPalette.PureWhite,
                                    indicatorColor = BarberiaPalette.CrimsonPrimary,
                                    unselectedIconColor = BarberiaPalette.TextSecondary,
                                    unselectedTextColor = BarberiaPalette.TextSecondary
                                )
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
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = BarberiaPalette.CharcoalSurface,
                        contentColor = BarberiaPalette.PureWhite,
                        modifier = Modifier
                            .fillMaxHeight()
                            .width(96.dp),
                        header = {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.padding(vertical = 12.dp)
                            ) {
                                BarberiaLogo(logoPath = shopConfig?.logoPath, size = 48.dp)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = (shopConfig?.shopName ?: "ValenBarbers").take(12),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = BarberiaPalette.PureWhite
                                )
                            }
                        }
                    ) {
                        railNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTop(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = BarberiaPalette.PureWhite,
                                    selectedTextColor = BarberiaPalette.PureWhite,
                                    indicatorColor = BarberiaPalette.CrimsonPrimary,
                                    unselectedIconColor = BarberiaPalette.TextSecondary,
                                    unselectedTextColor = BarberiaPalette.TextSecondary
                                )
                            )
                        }
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = BarberiaRoutes.DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(BarberiaRoutes.DASHBOARD) {
                        DashboardScreen(
                            shopConfig = shopConfig,
                            schedules = schedules,
                            summary = dashboardSummary,
                            recentActivities = recentActivities,
                            onNewAppointment = {
                                editingAppointment = null
                                preselectedDateIso = null
                                showAppointmentModal = true
                            },
                            onNewClient = {
                                editingClient = null
                                showClientDialog = true
                            },
                            onViewCalendar = { navigateTop(BarberiaRoutes.CALENDAR) },
                            onOpenManualWhatsApp = {
                                waInitialAppointment = null
                                waInitialClient = null
                                showWhatsAppModal = true
                            },
                            onOpenClients = { navigateTop(BarberiaRoutes.CLIENTS) },
                            onOpenAppointments = { navigateTop(BarberiaRoutes.APPOINTMENTS) },
                            onEditAppointment = { appt ->
                                editingAppointment = appt
                                preselectedDateIso = null
                                showAppointmentModal = true
                            },
                            onCancelAppointment = { appt -> viewModel.cancelAppointment(appt) },
                            onWhatsAppAppointment = { appt ->
                                waInitialAppointment = appt
                                waInitialClient = null
                                showWhatsAppModal = true
                            }
                        )
                    }

                    composable(BarberiaRoutes.APPOINTMENTS) {
                        AppointmentsScreen(
                            appointments = appointments,
                            clients = clients,
                            services = services,
                            onNewAppointment = {
                                editingAppointment = null
                                preselectedDateIso = null
                                showAppointmentModal = true
                            },
                            onEditAppointment = { appt ->
                                editingAppointment = appt
                                preselectedDateIso = null
                                showAppointmentModal = true
                            },
                            onConfirmAppointment = { viewModel.confirmAppointment(it) },
                            onFinishAppointment = { viewModel.finishAppointment(it) },
                            onCancelAppointment = { viewModel.cancelAppointment(it) },
                            onOpenWhatsAppOptions = { appt ->
                                waInitialAppointment = appt
                                waInitialClient = null
                                showWhatsAppModal = true
                            }
                        )
                    }

                    composable(BarberiaRoutes.CLIENTS) {
                        ClientsScreen(
                            clients = clients,
                            appointments = appointments,
                            onNewClient = {
                                editingClient = null
                                showClientDialog = true
                            },
                            onEditClient = { cl ->
                                editingClient = cl
                                showClientDialog = true
                            },
                            onWhatsAppClient = { cl ->
                                waInitialAppointment = null
                                waInitialClient = cl
                                showWhatsAppModal = true
                            },
                            onCheckDeleteImpact = { id, cb -> viewModel.checkClientDeleteImpact(id, cb) },
                            onDeactivateClient = { viewModel.deactivateClient(it) },
                            onReactivateClient = { viewModel.reactivateClient(it) },
                            onDeleteClientPermanently = { viewModel.deleteClientPermanently(it) }
                        )
                    }

                    composable(BarberiaRoutes.CALENDAR) {
                        CalendarScreen(
                            appointments = appointments,
                            onNewAppointmentForDate = { dateIso ->
                                editingAppointment = null
                                preselectedDateIso = dateIso
                                showAppointmentModal = true
                            },
                            onEditAppointment = { appt ->
                                editingAppointment = appt
                                preselectedDateIso = null
                                showAppointmentModal = true
                            },
                            onCancelAppointment = { viewModel.cancelAppointment(it) },
                            onFinishAppointment = { viewModel.finishAppointment(it) },
                            onWhatsAppAppointment = { appt ->
                                waInitialAppointment = appt
                                waInitialClient = null
                                showWhatsAppModal = true
                            }
                        )
                    }

                    composable(BarberiaRoutes.HUB) {
                        ManagementHubScreen(
                            activeServicesCount = services.count { it.active },
                            averageRating = reportsSummary.averageRating,
                            totalRatings = reportsSummary.totalRatings,
                            onOpenServices = { navController.navigate(BarberiaRoutes.SERVICES) },
                            onOpenReports = { navController.navigate(BarberiaRoutes.REPORTS) },
                            onOpenSettings = { navController.navigate(BarberiaRoutes.SETTINGS) }
                        )
                    }

                    composable(BarberiaRoutes.SERVICES) {
                        ServicesScreen(
                            services = services,
                            onSaveService = { id, name, desc, price, dur, active ->
                                viewModel.saveService(id, name, desc, price, dur, active)
                            },
                            onToggleActive = { viewModel.toggleServiceActive(it) },
                            onDeleteService = { viewModel.deleteService(it) }
                        )
                    }

                    composable(BarberiaRoutes.REPORTS) {
                        ReportsScreen(reports = reportsSummary)
                    }

                    composable(BarberiaRoutes.SETTINGS) {
                        SettingsScreen(
                            shopConfig = shopConfig,
                            schedules = schedules,
                            onSaveShopInfo = { name, phone, wa, logo ->
                                viewModel.saveShopInfo(name, phone, wa, logo)
                            },
                            onImportLogoUri = { uri -> viewModel.importCustomLogo(uri) },
                            onClearLogo = { viewModel.clearCustomLogo() },
                            onSaveSchedules = { viewModel.saveSchedules(it) },
                            onSaveTemplates = { c, x, r, s -> viewModel.saveTemplates(c, x, r, s) },
                            onOpenServicesManager = { navController.navigate(BarberiaRoutes.SERVICES) }
                        )
                    }
                }
            }
        }
    }

    // Global Appointment Form Modal
    if (showAppointmentModal) {
        AppointmentFormModal(
            editingAppointment = editingAppointment,
            initialDateIso = preselectedDateIso,
            clients = clients,
            services = services,
            computeSlots = { dateIso, dur, editId ->
                viewModel.computeAvailableSlots(dateIso, dur, editId)
            },
            onQuickCreateClient = { name, phone, wa, notes, onCreated ->
                viewModel.saveClient(null, name, phone, wa, notes) { created ->
                    onCreated(created)
                }
            },
            onSaveAppointment = { editId, clientId, serviceId, dateIso, startMin, status, notes ->
                viewModel.saveAppointment(editId, clientId, serviceId, dateIso, startMin, status, notes) {
                    showAppointmentModal = false
                }
            },
            onDismiss = { showAppointmentModal = false }
        )
    }

    // Global Client Dialog
    if (showClientDialog) {
        ClientFormDialog(
            editingClient = editingClient,
            onSave = { id, name, phone, wa, notes ->
                viewModel.saveClient(id, name, phone, wa, notes) {
                    showClientDialog = false
                }
            },
            onDismiss = { showClientDialog = false }
        )
    }

    // Global WhatsApp Composer Modal
    if (showWhatsAppModal) {
        WhatsAppComposerModal(
            clients = clients,
            initialAppointment = waInitialAppointment,
            initialClient = waInitialClient,
            shopName = shopConfig?.shopName ?: "ValenBarbers",
            buildTemplateMessage = { appt, kind -> viewModel.buildMessageForAppointment(appt, kind) },
            onSend = { apptId, clientId, clientName, phone, kind, msg ->
                showWhatsAppModal = false
                viewModel.launchWhatsAppDispatch(context, apptId, clientId, clientName, phone, kind, msg)
            },
            onDismiss = { showWhatsAppModal = false }
        )
    }

    // Post-Action Automatic WhatsApp Offer (on Create / Cancel / Finish)
    postActionOffer?.let { (appt, kind) ->
        val prepared = remember(appt, kind) { viewModel.buildMessageForAppointment(appt, kind) }
        val title = when (kind) {
            WhatsAppMessageKind.CONFIRMATION -> "Enviar confirmación por WhatsApp"
            WhatsAppMessageKind.CANCELLATION -> "Avisar cancelación por WhatsApp"
            WhatsAppMessageKind.RATING -> "Enviar enlace de calificación"
            else -> "Enviar WhatsApp"
        }
        AlertDialog(
            onDismissRequest = { viewModel.dismissWhatsAppOffer() },
            containerColor = BarberiaPalette.CharcoalCard,
            title = { Text(title, color = BarberiaPalette.PureWhite) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Mensaje preparado para ${appt.clientNameSnapshot}:",
                        style = MaterialTheme.typography.labelMedium,
                        color = BarberiaPalette.TextSecondary
                    )
                    Text(
                        text = prepared,
                        style = MaterialTheme.typography.bodySmall,
                        color = BarberiaPalette.PureWhite
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.dismissWhatsAppOffer()
                        viewModel.launchWhatsAppDispatch(
                            context = context,
                            appointmentId = appt.id,
                            clientId = appt.clientId,
                            clientName = appt.clientNameSnapshot,
                            phoneNumber = appt.clientWhatsappSnapshot,
                            kind = kind,
                            message = prepared
                        )
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = BarberiaPalette.WhatsAppGreen,
                        contentColor = BarberiaPalette.ObsidianBg
                    )
                ) {
                    Icon(Icons.Filled.Chat, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Abrir WhatsApp", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissWhatsAppOffer() }) {
                    Text("Omitir", color = BarberiaPalette.TextSecondary)
                }
            }
        )
    }

    // Explicit Admin Confirmation After Returning From WhatsApp
    pendingWaConfirmation?.let { pending ->
        WhatsAppConfirmationDialog(
            pending = pending,
            onConfirmSent = { viewModel.confirmWhatsAppSent(true) },
            onMarkNotSent = { viewModel.confirmWhatsAppSent(false) }
        )
    }
}
