package com.aoclinic.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aoclinic.app.core.security.DeviceLockRequiredScreen
import com.aoclinic.app.core.security.DeviceSecurityChecker
import com.aoclinic.app.core.security.SecureWindowPolicy
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import com.aoclinic.app.core.ui.theme.AppThemeMode
import com.aoclinic.app.core.ui.theme.ThemePreferences
import com.aoclinic.app.feature.auth.AuthNavigation
import org.koin.android.ext.android.inject

class MainActivity : AppCompatActivity() {

    private var isDeviceSecureState by mutableStateOf(true)
    private val themePreferences: ThemePreferences by inject()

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
                    if (!isDeviceSecureState) {
                        DeviceLockRequiredScreen(
                            onCheckAgain = {
                                isDeviceSecureState = DeviceSecurityChecker.isDeviceSecure(this)
                            },
                            modifier = Modifier.padding(innerPadding)
                        )
                    } else {
                        AuthNavigation(modifier = Modifier.padding(innerPadding))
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
