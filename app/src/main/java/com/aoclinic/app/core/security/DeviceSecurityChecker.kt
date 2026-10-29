package com.aoclinic.app.core.security

import android.app.KeyguardManager
import android.content.Context

object DeviceSecurityChecker {
    fun isDeviceSecure(context: Context): Boolean {
        val keyguardManager = context.getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
        return keyguardManager?.isDeviceSecure == true
    }
}
