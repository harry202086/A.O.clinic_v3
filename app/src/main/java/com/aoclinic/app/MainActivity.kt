package com.aoclinic.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aoclinic.app.core.security.DeviceLockRequiredScreen
import com.aoclinic.app.core.security.DeviceSecurityChecker
import com.aoclinic.app.core.security.SecureWindowPolicy
import com.aoclinic.app.core.ui.components.AoBrandMark
import com.aoclinic.app.core.ui.components.AoBrandMarkVariant
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import com.aoclinic.app.core.ui.theme.AoTheme
import com.aoclinic.app.core.ui.theme.AppThemeMode
import com.aoclinic.app.core.ui.theme.ThemePreferences
import com.aoclinic.app.domain.security.SessionCleaner
import com.aoclinic.app.feature.auth.AuthNavigation
import org.koin.android.ext.android.inject

class MainActivity : AppCompatActivity() {

    private var isDeviceSecureState by mutableStateOf(true)
    private val themePreferences: ThemePreferences by inject()
    private val sessionCleaner: SessionCleaner by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (SecureWindowPolicy.enabled) {
            window.setFlags(
                WindowManager.LayoutParams.FLAG_SECURE,
                WindowManager.LayoutParams.FLAG_SECURE
            )
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
        }

        isDeviceSecureState = DeviceSecurityChecker.isDeviceSecure(this)

        enableEdgeToEdge()
        setContent {
            val themeMode by themePreferences.themeMode.collectAsStateWithLifecycle(initialValue = AppThemeMode.SYSTEM)
            val isSigningOut by sessionCleaner.isSigningOut.collectAsStateWithLifecycle(initialValue = false)

            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }

            AOClinicTheme(darkTheme = darkTheme) {
                Scaffold(
                    modifier = Modifier.fillMaxSize(),
                    contentWindowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp)
                ) { innerPadding ->
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (!isDeviceSecureState) {
                            DeviceLockRequiredScreen(
                                onCheckAgain = {
                                    isDeviceSecureState = DeviceSecurityChecker.isDeviceSecure(this@MainActivity)
                                },
                                modifier = Modifier.padding(innerPadding)
                            )
                        } else {
                            AuthNavigation(modifier = Modifier.padding(innerPadding))
                        }

                        if (isSigningOut) {
                            SignOutOverlay()
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        isDeviceSecureState = DeviceSecurityChecker.isDeviceSecure(this)
    }
}

@Composable
private fun SignOutOverlay() {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AoTheme.colors.background)
            .pointerInput(Unit) {},
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(24.dp)
        ) {
            AoBrandMark(variant = AoBrandMarkVariant.Primary)
            Spacer(modifier = Modifier.height(24.dp))
            CircularProgressIndicator(
                color = AoTheme.colors.primary,
                strokeWidth = 3.dp
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(id = R.string.signing_out),
                style = MaterialTheme.typography.bodyLarge,
                color = AoTheme.colors.ink,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
