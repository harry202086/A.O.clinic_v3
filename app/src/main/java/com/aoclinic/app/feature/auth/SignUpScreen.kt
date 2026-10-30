package com.aoclinic.app.feature.auth

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoAuthScaffold
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoMessage
import com.aoclinic.app.core.ui.components.AoTextField
import com.aoclinic.app.core.ui.theme.AoCaptionStyle
import com.aoclinic.app.core.ui.theme.AoLabelStyle
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.core.ui.theme.AoTitleStyle
import com.aoclinic.app.domain.model.AuthFailureReason
import org.koin.androidx.compose.koinViewModel

@Composable
fun SignUpScreen(
    onNavigateToLogin: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SignUpViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }

    val isPasswordLengthValid = password.length >= 8
    val doPasswordsMatch = password == confirmPassword
    val isButtonEnabled = !uiState.isLoading && email.isNotBlank() && isPasswordLengthValid && doPasswordsMatch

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
                    text = stringResource(id = R.string.have_account_prompt),
                    style = AoLabelStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.Normal),
                    color = AoTheme.colors.muted
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(id = R.string.sign_in),
                    style = AoLabelStyle.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold),
                    color = AoTheme.colors.primary,
                    modifier = Modifier.clickable { onNavigateToLogin() }
                )
            }
        }
    ) {
        Text(
            text = stringResource(id = R.string.sign_up),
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
            supportingText = if (password.isNotEmpty() && !isPasswordLengthValid) {
                stringResource(id = R.string.password_min_length)
            } else null,
            isError = password.isNotEmpty() && !isPasswordLengthValid,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Next
            )
        )

        Spacer(modifier = Modifier.height(16.dp))

        AoTextField(
            label = stringResource(id = R.string.confirm_password),
            value = confirmPassword,
            onValueChange = {
                confirmPassword = it
                viewModel.clearError()
            },
            isPassword = true,
            supportingText = if (confirmPassword.isNotEmpty() && !doPasswordsMatch) {
                stringResource(id = R.string.passwords_do_not_match)
            } else null,
            isError = confirmPassword.isNotEmpty() && !doPasswordsMatch,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = ImeAction.Done
            ),
            keyboardActions = KeyboardActions(
                onDone = {
                    if (isButtonEnabled) {
                        viewModel.signUpWithEmail(email, password)
                    }
                }
            )
        )

        if (uiState.errorReason != null) {
            val errorMessage = when (uiState.errorReason) {
                AuthFailureReason.EmailAlreadyInUse -> stringResource(id = R.string.error_email_already_in_use)
                AuthFailureReason.WeakPassword -> stringResource(id = R.string.error_weak_password)
                AuthFailureReason.Network -> stringResource(id = R.string.error_network)
                AuthFailureReason.AccountDisabled -> stringResource(id = R.string.error_account_disabled)
                else -> stringResource(id = R.string.error_unknown)
            }
            Spacer(modifier = Modifier.height(12.dp))
            AoMessage(text = errorMessage)
        }

        Spacer(modifier = Modifier.height(24.dp))

        AoButton(
            text = stringResource(id = R.string.sign_up),
            onClick = { viewModel.signUpWithEmail(email, password) },
            enabled = isButtonEnabled,
            loading = uiState.isLoading,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = stringResource(id = R.string.clinic_invitation_note),
            style = AoCaptionStyle,
            color = AoTheme.colors.muted
        )
    }
}
