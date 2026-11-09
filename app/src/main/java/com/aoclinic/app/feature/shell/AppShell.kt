package com.aoclinic.app.feature.shell

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.People
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.aoclinic.app.BuildConfig
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoBottomBar
import com.aoclinic.app.core.ui.components.BottomBarItem
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.domain.model.ClinicRole
import com.aoclinic.app.domain.model.PriceSyncEvent
import com.aoclinic.app.domain.repository.PatientRepository
import com.aoclinic.app.domain.repository.PatientSyncEvent
import com.aoclinic.app.domain.repository.PriceRepository
import com.aoclinic.app.feature.auth.SessionViewModel
import com.aoclinic.app.feature.home.HomeDashboard
import com.aoclinic.app.feature.more.MoreScreen
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

@Composable
fun AppShell(
    member: ClinicMember,
    sessionViewModel: SessionViewModel,
    modifier: Modifier = Modifier,
    patientRepository: PatientRepository = koinInject(),
    priceRepository: PriceRepository = koinInject()
) {
    var debugRoleOverride by remember { mutableStateOf<ClinicRole?>(null) }
    val effectiveRole = if (BuildConfig.DEBUG) (debugRoleOverride ?: member.role) else member.role

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: "home"

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val comingSoonToastMessage = stringResource(id = R.string.coming_soon_toast)

    DisposableEffect(member.clinicId) {
        patientRepository.startObservingPatients(member.clinicId)
        priceRepository.startObserving(member.clinicId)
        onDispose {
            patientRepository.stopObservingPatients()
            priceRepository.stopObserving()
        }
    }

    LaunchedEffect(Unit) {
        patientRepository.syncEvents.collect { event ->
            when (event) {
                is PatientSyncEvent.Rejected -> {
                    val msg = if (BuildConfig.DEBUG) {
                        context.getString(
                            R.string.patient_sync_failed_with_reason,
                            event.patientName,
                            event.reason ?: "UNKNOWN"
                        )
                    } else {
                        context.getString(R.string.patient_sync_failed, event.patientName)
                    }
                    snackbarHostState.showSnackbar(
                        message = msg,
                        duration = SnackbarDuration.Long
                    )
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        priceRepository.syncEvents.collect { event ->
            when (event) {
                is PriceSyncEvent.Rejected -> {
                    val msg = if (BuildConfig.DEBUG) {
                        context.getString(R.string.price_save_failed) + " (${event.reason ?: "UNKNOWN"})"
                    } else {
                        context.getString(R.string.price_save_failed)
                    }
                    snackbarHostState.showSnackbar(
                        message = msg,
                        duration = SnackbarDuration.Long
                    )
                }
            }
        }
    }

    val onShowComingSoon: () -> Unit = {
        scope.launch {
            snackbarHostState.showSnackbar(comingSoonToastMessage)
        }
    }

    val tabs = when (effectiveRole) {
        ClinicRole.OWNER -> listOf(
            BottomBarItem("home", Icons.Default.Home, stringResource(R.string.nav_home)),
            BottomBarItem("appointments", Icons.Default.CalendarMonth, stringResource(R.string.nav_appointments)),
            BottomBarItem("patients", Icons.Default.People, stringResource(R.string.nav_patients)),
            BottomBarItem("accounts", Icons.Default.AccountBalanceWallet, stringResource(R.string.nav_accounts)),
            BottomBarItem("more", Icons.Default.MoreHoriz, stringResource(R.string.nav_more))
        )
        ClinicRole.DOCTOR -> listOf(
            BottomBarItem("home", Icons.Default.Home, stringResource(R.string.nav_home)),
            BottomBarItem("schedule", Icons.Default.CalendarMonth, stringResource(R.string.nav_schedule)),
            BottomBarItem("my_patients", Icons.Default.People, stringResource(R.string.nav_my_patients)),
            BottomBarItem("more", Icons.Default.MoreHoriz, stringResource(R.string.nav_more))
        )
        ClinicRole.ASSISTANT -> listOf(
            BottomBarItem("home", Icons.Default.Home, stringResource(R.string.nav_home)),
            BottomBarItem("appointments", Icons.Default.CalendarMonth, stringResource(R.string.nav_appointments)),
            BottomBarItem("patients", Icons.Default.People, stringResource(R.string.nav_patients)),
            BottomBarItem("collect", Icons.Default.AccountBalanceWallet, stringResource(R.string.nav_collect)),
            BottomBarItem("more", Icons.Default.MoreHoriz, stringResource(R.string.nav_more))
        )
    }

    LaunchedEffect(effectiveRole) {
        if (tabs.none { it.route == currentRoute } &&
            !currentRoute.startsWith("add_patient") &&
            !currentRoute.startsWith("patient/") &&
            !currentRoute.startsWith("import_patients") &&
            !currentRoute.startsWith("price_list") &&
            !currentRoute.startsWith("price_family/")
        ) {
            navController.navigate("home") {
                popUpTo(navController.graph.startDestinationId) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    BackHandler(enabled = currentRoute != "home") {
        navController.navigate("home") {
            popUpTo(navController.graph.startDestinationId) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AoTheme.colors.background)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.statusBars)
            ) {
                NavHost(
                    navController = navController,
                    startDestination = "home",
                    modifier = Modifier.fillMaxSize()
                ) {
                    composable("home") {
                        HomeDashboard(
                            member = member,
                            effectiveRole = effectiveRole,
                            onShowComingSoon = onShowComingSoon,
                            onNavigateToAddPatient = { navController.navigate("add_patient") }
                        )
                    }
                    composable(
                        route = "add_patient?query={query}",
                        arguments = listOf(
                            navArgument("query") {
                                type = NavType.StringType
                                nullable = true
                                defaultValue = null
                            }
                        )
                    ) { backStackEntry ->
                        val initialQuery = backStackEntry.arguments?.getString("query")
                        com.aoclinic.app.feature.patients.AddPatientScreen(
                            member = member,
                            initialQuery = initialQuery,
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToPatientCenter = { patientId ->
                                navController.popBackStack()
                                navController.navigate("patient/$patientId")
                            },
                            onPatientSaved = { addResult ->
                                val savedId = addResult.patient.id
                                scope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = context.getString(R.string.patient_saved),
                                        actionLabel = context.getString(R.string.patient_view),
                                        duration = SnackbarDuration.Short
                                    )
                                    if (result == SnackbarResult.ActionPerformed) {
                                        navController.navigate("patient/$savedId")
                                    }
                                }
                                navController.popBackStack()
                            }
                        )
                    }
                    composable(
                        route = "patient/{patientId}",
                        arguments = listOf(
                            navArgument("patientId") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val patientId = backStackEntry.arguments?.getString("patientId") ?: ""
                        com.aoclinic.app.feature.patients.PatientCenterScreen(
                            patientId = patientId,
                            member = member,
                            effectiveRole = effectiveRole,
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToPatient = { nextId -> navController.navigate("patient/$nextId") },
                            onShowComingSoon = onShowComingSoon,
                            onShowSnackbarMessage = { msg ->
                                scope.launch {
                                    snackbarHostState.showSnackbar(msg)
                                }
                            }
                        )
                    }
                    composable("appointments") {
                        ComingSoonScreen(icon = Icons.Default.CalendarMonth)
                    }
                    composable("schedule") {
                        ComingSoonScreen(icon = Icons.Default.CalendarMonth)
                    }
                    composable("patients") {
                        com.aoclinic.app.feature.patients.PatientListScreen(
                            member = member,
                            onNavigateToAddPatient = { query ->
                                val route = if (!query.isNullOrBlank()) "add_patient?query=$query" else "add_patient"
                                navController.navigate(route)
                            },
                            onPatientClick = { patient ->
                                navController.navigate("patient/${patient.id}")
                            }
                        )
                    }
                    composable("my_patients") {
                        com.aoclinic.app.feature.patients.PatientListScreen(
                            member = member,
                            onNavigateToAddPatient = { query ->
                                val route = if (!query.isNullOrBlank()) "add_patient?query=$query" else "add_patient"
                                navController.navigate(route)
                            },
                            onPatientClick = { patient ->
                                navController.navigate("patient/${patient.id}")
                            }
                        )
                    }
                    composable("accounts") {
                        ComingSoonScreen(icon = Icons.Default.AccountBalanceWallet)
                    }
                    composable("collect") {
                        ComingSoonScreen(icon = Icons.Default.AccountBalanceWallet)
                    }
                    composable("more") {
                        MoreScreen(
                            member = member,
                            sessionViewModel = sessionViewModel,
                            effectiveRole = effectiveRole,
                            onRolePreviewChange = { debugRoleOverride = it },
                            onNavigateToImportPatients = { navController.navigate("import_patients") },
                            onNavigateToPriceList = { navController.navigate("price_list") },
                            onNavigateToLicenses = { navController.navigate("licenses") }
                        )
                    }
                    composable("licenses") {
                        com.aoclinic.app.feature.more.LicensesScreen(
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                    composable("import_patients") {
                        com.aoclinic.app.feature.patients.PatientImportScreen(
                            member = member,
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToPatients = {
                                navController.navigate("patients") {
                                    popUpTo("home") { saveState = true }
                                }
                            }
                        )
                    }
                    composable("price_list") {
                        com.aoclinic.app.feature.prices.PriceListScreen(
                            member = member,
                            effectiveRole = effectiveRole,
                            onNavigateBack = { navController.popBackStack() },
                            onNavigateToFamily = { familyId ->
                                navController.navigate("price_family/$familyId")
                            }
                        )
                    }
                    composable(
                        route = "price_family/{familyId}",
                        arguments = listOf(
                            navArgument("familyId") { type = NavType.StringType }
                        )
                    ) { backStackEntry ->
                        val familyId = backStackEntry.arguments?.getString("familyId") ?: ""
                        com.aoclinic.app.feature.prices.PriceFamilyScreen(
                            familyId = familyId,
                            member = member,
                            effectiveRole = effectiveRole,
                            onNavigateBack = { navController.popBackStack() }
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.fillMaxWidth()
            )

            val isSubRoute = currentRoute.startsWith("add_patient") ||
                    currentRoute.startsWith("patient/") ||
                    currentRoute.startsWith("import_patients") ||
                    currentRoute.startsWith("price_list") ||
                    currentRoute.startsWith("price_family/")

            if (!isSubRoute) {
                AoBottomBar(
                    items = tabs,
                    currentRoute = currentRoute,
                    onItemSelected = { selectedTab ->
                        if (currentRoute != selectedTab.route) {
                            navController.navigate(selectedTab.route) {
                                popUpTo(navController.graph.startDestinationId) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        }
                    }
                )
            }
        }
    }
}

@Composable
fun ComingSoonScreen(
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(AoTheme.colors.tealTint),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AoTheme.colors.primary,
                modifier = Modifier.size(36.dp)
            )
        }
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(id = R.string.coming_soon_title),
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = AoTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(id = R.string.coming_soon_body),
            fontSize = 14.sp,
            color = AoTheme.colors.muted
        )
    }
}
