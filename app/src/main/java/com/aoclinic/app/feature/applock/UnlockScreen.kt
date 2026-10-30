package com.aoclinic.app.feature.applock

import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import com.aoclinic.app.R
import com.aoclinic.app.core.util.findActivity
import com.aoclinic.app.core.security.PinPolicy
import com.aoclinic.app.core.security.VerifyResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun UnlockScreen(
    uid: String,
    biometricEnabled: Boolean,
    onUnlockPin: suspend (pin: String) -> VerifyResult,
    onUnlockBiometricSuccess: () -> Unit,
    onForgotPin: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var pin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var lockoutSeconds by remember { mutableIntStateOf(0) }

    val canUseBiometrics = remember(context, biometricEnabled) {
        if (!biometricEnabled) false else {
            val manager = BiometricManager.from(context)
            manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_STRONG) == BiometricManager.BIOMETRIC_SUCCESS
        }
    }

    fun showBiometricPrompt() {
        val activity = context.findActivity() as? FragmentActivity ?: return
        val executor = ContextCompat.getMainExecutor(context)

        val promptInfo = BiometricPrompt.PromptInfo.Builder()
            .setTitle(context.getString(R.string.biometric_title))
            .setNegativeButtonText(context.getString(R.string.use_pin))
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_STRONG)
            .build()

        val biometricPrompt = BiometricPrompt(
            activity,
            executor,
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    super.onAuthenticationSucceeded(result)
                    onUnlockBiometricSuccess()
                }
            }
        )

        biometricPrompt.authenticate(promptInfo)
    }

    LaunchedEffect(canUseBiometrics) {
        if (canUseBiometrics) {
            showBiometricPrompt()
        }
    }

    LaunchedEffect(lockoutSeconds) {
        if (lockoutSeconds > 0) {
            while (lockoutSeconds > 0) {
                delay(1000L)
                lockoutSeconds--
            }
            errorMessage = null
        }
    }

    fun submitPin(enteredPin: String) {
        scope.launch {
            when (val result = onUnlockPin(enteredPin)) {
                is VerifyResult.Success -> {
                    pin = ""
                    errorMessage = null
                }
                is VerifyResult.WrongPin -> {
                    pin = ""
                    errorMessage = context.getString(R.string.wrong_pin, result.attemptsLeft)
                }
                is VerifyResult.LockedOut -> {
                    pin = ""
                    lockoutSeconds = result.remainingSeconds
                    errorMessage = context.getString(R.string.locked_wait, lockoutSeconds)
                }
                is VerifyResult.ResetAndSignedOut -> {
                    pin = ""
                    onForgotPin()
                }
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(id = R.string.unlock_title),
            style = MaterialTheme.typography.headlineMedium
        )

        Spacer(modifier = Modifier.height(24.dp))

        OutlinedTextField(
            value = pin,
            onValueChange = {
                if (lockoutSeconds <= 0 && it.length <= PinPolicy.PIN_LENGTH && it.all { char -> char.isDigit() }) {
                    pin = it
                    errorMessage = null
                    if (pin.length == PinPolicy.PIN_LENGTH) {
                        submitPin(pin)
                    }
                }
            },
            enabled = lockoutSeconds <= 0,
            label = { Text(text = stringResource(id = R.string.enter_pin)) },
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(12.dp))
            val textToDisplay = if (lockoutSeconds > 0) {
                stringResource(id = R.string.locked_wait, lockoutSeconds)
            } else {
                errorMessage!!
            }
            Text(
                text = textToDisplay,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall
            )
        }

        Spacer(modifier = Modifier.height(24.dp))

        if (canUseBiometrics) {
            Button(
                onClick = { showBiometricPrompt() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(text = stringResource(id = R.string.use_biometric))
            }
            Spacer(modifier = Modifier.height(12.dp))
        }

        TextButton(
            onClick = onForgotPin,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(text = stringResource(id = R.string.forgot_pin))
        }
    }
}
