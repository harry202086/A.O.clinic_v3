package com.aoclinic.app.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.aoclinic.app.R
import com.aoclinic.app.core.util.findActivity
import com.aoclinic.app.core.ui.components.AoAuthScaffold
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoMessage
import com.aoclinic.app.core.ui.components.AoTextField
import com.aoclinic.app.core.ui.theme.AoTitleStyle
import com.aoclinic.app.domain.model.AuthFailureReason
import org.koin.androidx.compose.koinViewModel

@Composable
fun LoginScreen(
    onNavigateToSignUp: () -> Unit,
    onNavigateToForgotPassword: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LoginViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }

    val isButtonEnabled = !uiState.isLoading && email.isNotBlank() && password.isNotBlank()

    AoAuthScaffold(
        modifier = modifier,
        headerContent = {
            Text(
                text = stringResource(id = R.string.sign_in),
                style = AoTitleStyle,
                color = Color.White
            )
        }
    ) {
        AoTextField(
            label = stringResource(id = R.string.email),
            value = email,
            onValueChange = {
                email = it
                viewModel.clearError()
            },
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email,
                imeAction = ImeAction.Next
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        AoTextField(
            label = stringResource(id = R.string.password),
            value = password,
            onValueChange = {
                password = it
                viewModel.clearError()
            },
            isPassword = true,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (isButtonEnabled) {
                        viewModel.signInWithEmail(email, password)
                    }
                }
            )
        )

        if (uiState.errorReason != null && uiState.errorReason != AuthFailureReason.Cancelled) {
            val errorMessage = when (uiState.errorReason) {
                AuthFailureReason.InvalidCredentials -> stringResource(id = R.string.error_invalid_credentials)
                AuthFailureReason.TooManyRequests -> stringResource(id = R.string.error_too_many_requests)
                AuthFailureReason.Network -> stringResource(id = R.string.error_network)
                AuthFailureReason.AccountDisabled -> stringResource(id = R.string.error_account_disabled)
                AuthFailureReason.NoGoogleAccount -> stringResource(id = R.string.error_no_google_account)
                else -> stringResource(id = R.string.error_unknown)
            }
            Spacer(modifier = Modifier.height(12.dp))
            AoMessage(text = errorMessage)
        }

        Spacer(modifier = Modifier.height(24.dp))

        AoButton(
            text = stringResource(id = R.string.sign_in),
            onClick = { viewModel.signInWithEmail(email, password) },
            enabled = isButtonEnabled,
            loading = uiState.isLoading,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        AoButton(
            text = stringResource(id = R.string.continue_with_google),
            onClick = {
                val activity = context.findActivity()
                if (activity != null) {
                    viewModel.signInWithGoogle(activity)
                }
            },
            style = AoButtonStyle.Secondary,
            enabled = !uiState.isLoading,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            TextButton(onClick = onNavigateToForgotPassword) {
                Text(text = stringResource(id = R.string.forgot_password))
            }
            TextButton(onClick = onNavigateToSignUp) {
                Text(text = stringResource(id = R.string.create_account))
            }
        }
    }
}
