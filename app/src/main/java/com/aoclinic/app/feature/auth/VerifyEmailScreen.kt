package com.aoclinic.app.feature.auth

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aoclinic.app.R
import com.aoclinic.app.core.ui.components.AoAuthScaffold
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoButtonStyle
import com.aoclinic.app.core.ui.components.AoMessage
import com.aoclinic.app.core.ui.components.AoMessageTone
import com.aoclinic.app.core.ui.theme.AoBodyStyle
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.core.ui.theme.AoTitleStyle
import org.koin.androidx.compose.koinViewModel

@Composable
fun VerifyEmailScreen(
    modifier: Modifier = Modifier,
    viewModel: VerifyEmailViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    AoAuthScaffold(
        modifier = modifier,
        headerContent = {
            Text(
                text = stringResource(id = R.string.verify_email_title),
                style = AoTitleStyle,
                color = Color.White
            )
        }
    ) {
        Text(
            text = stringResource(id = R.string.verify_email_instruction),
            style = AoBodyStyle,
            color = AoTheme.colors.ink
        )

        Spacer(modifier = Modifier.height(24.dp))

        if (uiState.unverifiedNotice) {
            AoMessage(
                text = stringResource(id = R.string.email_not_verified_yet),
                tone = AoMessageTone.Error
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        if (uiState.verificationSent) {
            AoMessage(
                text = stringResource(id = R.string.verification_email_sent),
                tone = AoMessageTone.Success
            )
            Spacer(modifier = Modifier.height(16.dp))
        }

        AoButton(
            text = stringResource(id = R.string.i_verified_it),
            onClick = { viewModel.reloadUser() },
            enabled = !uiState.isLoading,
            loading = uiState.isLoading,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        val resendText = if (uiState.cooldownSeconds > 0) {
            stringResource(id = R.string.resend_email_cooldown, uiState.cooldownSeconds)
        } else {
            stringResource(id = R.string.resend_email)
        }

        AoButton(
            text = resendText,
            onClick = { viewModel.resendVerificationEmail() },
            style = AoButtonStyle.Secondary,
            enabled = !uiState.isLoading && uiState.cooldownSeconds == 0,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(16.dp))

        TextButton(onClick = { viewModel.signOut() }) {
            Text(text = stringResource(id = R.string.sign_out))
        }
    }
}
