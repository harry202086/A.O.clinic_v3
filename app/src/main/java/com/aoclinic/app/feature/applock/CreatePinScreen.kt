package com.aoclinic.app.feature.applock

import androidx.biometric.BiometricManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aoclinic.app.R
import com.aoclinic.app.core.security.PinPolicy
import com.aoclinic.app.core.ui.components.AoButton
import com.aoclinic.app.core.ui.components.AoMessage
import com.aoclinic.app.core.ui.components.AoNumPad
import com.aoclinic.app.core.ui.components.AoPinDots
import com.aoclinic.app.core.ui.theme.AoBodyStyle
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.core.ui.theme.AoTitleStyle

@Composable
fun CreatePinScreen(
    onCreatePin: (pin: String, enableBiometric: Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    var isConfirmStep by remember { mutableStateOf(false) }
    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var enableBiometric by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val currentPin = if (!isConfirmStep) firstPin else confirmPin

    val canUseBiometrics = remember(context) {
        val manager = BiometricManager.from(context)
        manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
    }

    fun onDigit(digit: String) {
        errorMessage = null
        if (!isConfirmStep) {
            if (firstPin.length < PinPolicy.PIN_LENGTH) {
                firstPin += digit
                if (firstPin.length == PinPolicy.PIN_LENGTH) {
                    if (PinPolicy.isTrivialPin(firstPin)) {
                        errorMessage = context.getString(R.string.pin_too_simple)
                        firstPin = ""
                    } else {
                        isConfirmStep = true
                    }
                }
            }
        } else {
            if (confirmPin.length < PinPolicy.PIN_LENGTH) {
                confirmPin += digit
                if (confirmPin.length == PinPolicy.PIN_LENGTH) {
                    if (confirmPin != firstPin) {
                        errorMessage = context.getString(R.string.pin_mismatch)
                        confirmPin = ""
                    }
                }
            }
        }
    }

    fun onBackspace() {
        errorMessage = null
        if (!isConfirmStep) {
            if (firstPin.isNotEmpty()) {
                firstPin = firstPin.dropLast(1)
            }
        } else {
            if (confirmPin.isNotEmpty()) {
                confirmPin = confirmPin.dropLast(1)
            } else {
                isConfirmStep = false
                firstPin = ""
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AoTheme.colors.background)
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(id = R.string.create_pin_title),
            style = AoTitleStyle,
            color = AoTheme.colors.ink
        )

        Spacer(modifier = Modifier.height(8.dp))

        Text(
            text = if (!isConfirmStep) {
                stringResource(id = R.string.create_pin_body)
            } else {
                stringResource(id = R.string.confirm_pin)
            },
            style = AoBodyStyle,
            color = AoTheme.colors.muted
        )

        Spacer(modifier = Modifier.height(24.dp))

        AoPinDots(
            filledCount = currentPin.length,
            length = PinPolicy.PIN_LENGTH
        )

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(16.dp))
            AoMessage(text = errorMessage!!)
        }

        Spacer(modifier = Modifier.height(24.dp))

        AoNumPad(
            onDigit = { onDigit(it) },
            onBackspace = { onBackspace() }
        )

        if (canUseBiometrics) {
            Spacer(modifier = Modifier.height(16.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(id = R.string.enable_biometric),
                    style = AoBodyStyle,
                    color = AoTheme.colors.ink
                )
                Switch(
                    checked = enableBiometric,
                    onCheckedChange = { enableBiometric = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = AoTheme.colors.onPrimary,
                        checkedTrackColor = AoTheme.colors.primary
                    )
                )
            }
        }

        if (isConfirmStep && confirmPin.length == PinPolicy.PIN_LENGTH && errorMessage == null) {
            Spacer(modifier = Modifier.height(24.dp))
            AoButton(
                text = stringResource(id = R.string.save_pin),
                onClick = {
                    onCreatePin(firstPin, enableBiometric && canUseBiometrics)
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
