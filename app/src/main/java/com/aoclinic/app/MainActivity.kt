package com.aoclinic.app

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.aoclinic.app.core.security.DeviceLockRequiredScreen
import com.aoclinic.app.core.security.DeviceSecurityChecker
import com.aoclinic.app.core.security.SecureWindowPolicy
import com.aoclinic.app.core.ui.theme.AOClinicTheme
import com.aoclinic.app.feature.auth.AuthNavigation

class MainActivity : AppCompatActivity() {

    private var isDeviceSecureState by mutableStateOf(true)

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
            AOClinicTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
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
