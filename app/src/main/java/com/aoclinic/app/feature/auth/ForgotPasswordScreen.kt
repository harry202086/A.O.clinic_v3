package com.aoclinic.app.feature.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoAuthScaffold
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoMessage
import com.aoclinic.app.core.ui.components.AoMessageTone
import com.aoclinic.app.core.ui.components.AoTextField
import com.aoclinic.app.core.ui.theme.AoBodyStyle
import com.aoclinic.app.core.ui.theme.AoLabelStyle
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.core.ui.theme.AoTitleStyle
import com.aoclinic.app.domain.model.AuthFailureReason
import org.koin.androidx.compose.koinViewModel

@Composable
fun ForgotPasswordScreen(
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ForgotPasswordViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var email by remember { mutableStateOf("") }
    val isButtonEnabled = !uiState.isLoading && email.isNotBlank()

    AoAuthScaffold(
        modifier = modifier,
        footer = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(id = R.string.back_to_login),
                    style = AoLabelStyle.copy(fontSize = 14.sp),
                    color = AoTheme.colors.primary,
                    modifier = Modifier.clickable { onNavigateToLogin() }
                )
            }
        }
    ) {
        Text(
            text = stringResource(id = R.string.forgot_password_title),
            style = AoTitleStyle,
            color = AoTheme.colors.ink
        )
        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = stringResource(id = R.string.forgot_password_instruction),
            style = AoBodyStyle,
            color = AoTheme.colors.ink
        )

        Spacer(modifier = Modifier.height(24.dp))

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
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (isButtonEnabled) {
                        viewModel.sendPasswordReset(email)
                    }
                }
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        if (uiState.resetEmailSent) {
            AoMessage(
                text = stringResource(id = R.string.reset_link_sent_neutral),
                tone = AoMessageTone.Info
            )
            Spacer(modifier = Modifier.height(16.dp))
        } else if (uiState.errorReason != null) {
            val errorMessage = when (uiState.errorReason) {
                AuthFailureReason.TooManyRequests -> stringResource(id = R.string.error_too_many_requests)
                AuthFailureReason.Network -> stringResource(id = R.string.error_network)
                AuthFailureReason.AccountDisabled -> stringResource(id = R.string.error_account_disabled)
                else -> stringResource(id = R.string.error_unknown)
            }
            AoMessage(
                text = errorMessage,
                tone = AoMessageTone.Error
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        AoButton(
            text = stringResource(id = R.string.send_reset_link),
            onClick = { viewModel.sendPasswordReset(email) },
            enabled = isButtonEnabled,
            loading = uiState.isLoading,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
