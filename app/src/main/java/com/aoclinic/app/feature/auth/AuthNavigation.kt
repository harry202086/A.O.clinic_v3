package com.aoclinic.app.feature.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aoclinic.app.feature.home.HomeScreen
import org.koin.androidx.compose.koinViewModel

@Composable
fun AuthNavigation(
    modifier: Modifier = Modifier,
    sessionViewModel: SessionViewModel = koinViewModel()
) {
    val session by sessionViewModel.sessionState.collectAsState(initial = sessionViewModel.currentSession)

    val targetRoute = when {
        session == null -> "login"
        !session!!.isEmailVerified -> "verify_email"
        else -> "signed_in"
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(session, targetRoute) {
        if (targetRoute == "login" && currentRoute in listOf("signup", "forgot_password")) {
            return@LaunchedEffect
        }
        if (currentRoute != targetRoute) {
            navController.navigate(targetRoute) {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = targetRoute,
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
        composable("verify_email") {
            VerifyEmailScreen()
        }
        composable("signed_in") {
            HomeScreen(
                sessionViewModel = sessionViewModel
            )
        }
    }
}
