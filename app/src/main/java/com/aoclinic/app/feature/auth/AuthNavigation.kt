package com.aoclinic.app.feature.auth

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.composable
import com.aoclinic.app.core.security.AppLockManager
import com.aoclinic.app.core.security.AppLockState
import com.aoclinic.app.core.security.PinStore
import com.aoclinic.app.domain.model.ClinicMember
import com.aoclinic.app.feature.applock.CreatePinScreen
import com.aoclinic.app.feature.applock.UnlockScreen
import com.aoclinic.app.feature.clinic.ClinicErrorScreen
import com.aoclinic.app.feature.clinic.ImportAvailableScreen
import com.aoclinic.app.feature.clinic.NoClinicScreen
import com.aoclinic.app.feature.clinic.ResolvingClinicScreen
import com.aoclinic.app.feature.clinic.SuspendedScreen
import com.aoclinic.app.feature.clinic.WaitingForOwnerScreen
import com.aoclinic.app.feature.home.HomeScreen
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel
import org.koin.compose.koinInject

@Composable
fun AuthNavigation(
    modifier: Modifier = Modifier,
    sessionViewModel: SessionViewModel = koinViewModel()
) {
    val gateState by sessionViewModel.gateState.collectAsState()

    when (val state = gateState) {
        is GateState.Loading -> {
            Box(
                modifier = modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }
        is GateState.SignedOut -> {
            SignedOutNavigation(modifier = modifier)
        }
        is GateState.NeedsVerification -> {
            VerifyEmailScreen(modifier = modifier)
        }
        is GateState.ResolvingClinic -> {
            ResolvingClinicScreen(modifier = modifier)
        }
        is GateState.ClinicReady -> {
            AppLockGate(
                member = state.member,
                sessionViewModel = sessionViewModel,
                modifier = modifier
            )
        }
        is GateState.Suspended -> {
            SuspendedScreen(
                onRefresh = { sessionViewModel.refresh() },
                onSignOut = { sessionViewModel.signOutWithCleaner(com.aoclinic.app.domain.security.SignOutReason.Explicit, force = true) },
                modifier = modifier
            )
        }
        is GateState.ImportAvailable -> {
            ImportAvailableScreen(
                legacyClinicId = state.legacyClinicId,
                onSignOut = { sessionViewModel.signOutWithCleaner(com.aoclinic.app.domain.security.SignOutReason.Explicit, force = true) },
                onContinue = { sessionViewModel.refresh() },
                modifier = modifier
            )
        }
        is GateState.WaitingForOwner -> {
            WaitingForOwnerScreen(
                onRefresh = { sessionViewModel.refresh() },
                onSignOut = { sessionViewModel.signOutWithCleaner(com.aoclinic.app.domain.security.SignOutReason.Explicit, force = true) },
                modifier = modifier
            )
        }
        is GateState.NoClinic -> {
            NoClinicScreen(
                onRefresh = { sessionViewModel.refresh() },
                onSignOut = { sessionViewModel.signOutWithCleaner(com.aoclinic.app.domain.security.SignOutReason.Explicit, force = true) },
                modifier = modifier
            )
        }
        is GateState.ClinicError -> {
            ClinicErrorScreen(
                onRefresh = { sessionViewModel.refresh() },
                onSignOut = { sessionViewModel.signOutWithCleaner(com.aoclinic.app.domain.security.SignOutReason.Explicit, force = true) },
                modifier = modifier
            )
        }
    }
}

@Composable
private fun AppLockGate(
    member: ClinicMember,
    sessionViewModel: SessionViewModel,
    modifier: Modifier = Modifier,
    appLockManager: AppLockManager = koinInject(),
    pinStore: PinStore = koinInject()
) {
    val lockState by appLockManager.appLockState.collectAsState()
    val scope = rememberCoroutineScope()

    LaunchedEffect(member.uid) {
        appLockManager.onUserSessionChanged(member.uid)
    }

    when (lockState) {
        is AppLockState.NoPin -> {
            CreatePinScreen(
                onCreatePin = { pin, bioEnabled ->
                    scope.launch {
                        appLockManager.createPin(member.uid, pin, bioEnabled)
                    }
                },
                modifier = modifier
            )
        }
        is AppLockState.Locked -> {
            var bioEnabled by remember { mutableStateOf(false) }
            LaunchedEffect(member.uid) {
                bioEnabled = pinStore.state(member.uid).biometricEnabled
            }

            UnlockScreen(
                uid = member.uid,
                biometricEnabled = bioEnabled,
                onUnlockPin = { pin ->
                    appLockManager.unlockWithPin(member.uid, pin)
                },
                onUnlockBiometricSuccess = {
                    appLockManager.unlockWithBiometricSuccess()
                },
                onForgotPin = {
                    scope.launch {
                        appLockManager.forgotPin(member.uid) {
                            sessionViewModel.signOut()
                        }
                    }
                },
                modifier = modifier
            )
        }
        is AppLockState.Unlocked -> {
            HomeScreen(
                member = member,
                sessionViewModel = sessionViewModel,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun SignedOutNavigation(modifier: Modifier = Modifier) {
    val navController = androidx.navigation.compose.rememberNavController()
    androidx.navigation.compose.NavHost(
        navController = navController,
        startDestination = "login",
        modifier = modifier
    ) {
        composable("login") {
            LoginScreen(
                onNavigateToSignUp = { navController.navigate("signup") },
                onNavigateToForgotPassword = { navController.navigate("forgot_password") }
            )
        }
        composable("signup") {
            SignUpScreen(
                onNavigateToLogin = {
                    navController.navigate("login") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }
        composable("forgot_password") {
            ForgotPasswordScreen(
                onNavigateToLogin = {
                    navController.navigate("login") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }
    }
}
