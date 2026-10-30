package com.aoclinic.app.core.security

import com.aoclinic.app.BuildConfig

object SecureWindowPolicy {
    // Will later be driven by a clinic setting; debug builds allow screenshots for design review
    val enabled: Boolean get() = !BuildConfig.DEBUG
}
