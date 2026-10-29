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
    viewModel: AuthViewModel = koinViewModel()
) {
    val user by viewModel.authState.collectAsState(initial = viewModel.currentUser)

    val isGoogleUser = user?.providerData?.any { it.providerId == "google.com" } == true
    val isEmailVerified = user?.isEmailVerified == true || isGoogleUser

    val targetRoute = when {
        user == null -> "login"
        !isEmailVerified -> "verify_email"
        else -> "signed_in"
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(user, isEmailVerified, targetRoute) {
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
                viewModel = viewModel,
                onNavigateToSignUp = { navController.navigate("signup") },
                onNavigateToForgotPassword = { navController.navigate("forgot_password") }
            )
        }
        composable("signup") {
            SignUpScreen(
                viewModel = viewModel,
                onNavigateToLogin = {
                    navController.navigate("login") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }
        composable("forgot_password") {
            ForgotPasswordScreen(
                viewModel = viewModel,
                onNavigateToLogin = {
                    navController.navigate("login") {
                        popUpTo("login") { inclusive = true }
                    }
                }
            )
        }
        composable("verify_email") {
            VerifyEmailScreen(
                viewModel = viewModel
            )
        }
        composable("signed_in") {
            HomeScreen(
                viewModel = viewModel
            )
        }
    }
}
