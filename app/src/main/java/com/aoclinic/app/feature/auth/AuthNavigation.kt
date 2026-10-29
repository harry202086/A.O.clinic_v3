package com.aoclinic.app.feature.auth

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.compose.composable
import com.aoclinic.app.feature.clinic.ClinicErrorScreen
import com.aoclinic.app.feature.clinic.ImportAvailableScreen
import com.aoclinic.app.feature.clinic.NoClinicScreen
import com.aoclinic.app.feature.clinic.ResolvingClinicScreen
import com.aoclinic.app.feature.clinic.SuspendedScreen
import com.aoclinic.app.feature.clinic.WaitingForOwnerScreen
import com.aoclinic.app.feature.home.HomeScreen
import org.koin.androidx.compose.koinViewModel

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
            HomeScreen(
                member = state.member,
                sessionViewModel = sessionViewModel,
                modifier = modifier
            )
        }
        is GateState.Suspended -> {
            SuspendedScreen(
                onRefresh = { sessionViewModel.refresh() },
                onSignOut = { sessionViewModel.signOut() },
                modifier = modifier
            )
        }
        is GateState.ImportAvailable -> {
            ImportAvailableScreen(
                legacyClinicId = state.legacyClinicId,
                onSignOut = { sessionViewModel.signOut() },
                onContinue = { sessionViewModel.refresh() },
                modifier = modifier
            )
        }
        is GateState.WaitingForOwner -> {
            WaitingForOwnerScreen(
                onRefresh = { sessionViewModel.refresh() },
                onSignOut = { sessionViewModel.signOut() },
                modifier = modifier
            )
        }
        is GateState.NoClinic -> {
            NoClinicScreen(
                onRefresh = { sessionViewModel.refresh() },
                onSignOut = { sessionViewModel.signOut() },
                modifier = modifier
            )
        }
        is GateState.ClinicError -> {
            ClinicErrorScreen(
                onRefresh = { sessionViewModel.refresh() },
                onSignOut = { sessionViewModel.signOut() },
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
