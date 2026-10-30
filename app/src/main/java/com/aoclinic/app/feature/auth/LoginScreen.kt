package com.aoclinic.app.feature.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoAuthScaffold
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoMessage
import com.aoclinic.app.core.ui.components.AoTextField
import com.aoclinic.app.core.ui.theme.AoCaptionStyle
import com.aoclinic.app.core.ui.theme.AoLabelStyle
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.core.ui.theme.AoTitleStyle
import com.aoclinic.app.core.util.findActivity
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
        footer = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(id = R.string.no_account_prompt),
                    style = AoLabelStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Normal),
                    color = AoTheme.colors.muted
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(id = R.string.create_account),
                    style = AoLabelStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = AoTheme.colors.primary,
                    modifier = Modifier.clickable { onNavigateToSignUp() }
                )
            }
        }
    ) {
        Text(
            text = stringResource(id = R.string.sign_in),
            style = AoTitleStyle,
            color = AoTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(18.dp))

        AoTextField(
            label = stringResource(id = R.string.email),
            value = email,
            onValueChange = {
                email = it
                viewModel.clearError()
            },
            placeholder = "name@example.com",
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

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.CenterEnd
        ) {
            Text(
                text = stringResource(id = R.string.forgot_password),
                style = AoLabelStyle.copy(fontSize = 14.sp),
                color = AoTheme.colors.primary,
                modifier = Modifier.clickable { onNavigateToForgotPassword() }
            )
        }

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

        Spacer(modifier = Modifier.height(18.dp))

        AoButton(
            text = stringResource(id = R.string.sign_in),
            onClick = { viewModel.signInWithEmail(email, password) },
            enabled = isButtonEnabled,
            loading = uiState.isLoading,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(AoTheme.colors.divider)
            )
            Text(
                text = stringResource(id = R.string.or_divider),
                style = AoCaptionStyle.copy(fontSize = 14.sp),
                color = AoTheme.colors.muted,
                modifier = Modifier.padding(horizontal = 12.dp)
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(1.dp)
                    .background(AoTheme.colors.divider)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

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
    }
}
