package com.aoclinic.app.core.security

object PinPolicy {
    const val PIN_LENGTH = 6
    const val AUTO_LOCK_TIMEOUT_MS = 60_000L
    const val SALT_LENGTH_BYTES = 16
    const val HASH_ITERATIONS = 120_000
    const val HASH_OUTPUT_BITS = 256

    fun isTrivialPin(pin: String): Boolean {
        if (pin.length != PIN_LENGTH) return true

        val firstChar = pin[0]
        if (pin.all { it == firstChar }) return true

        var isAscending = true
        for (i in 0 until pin.length - 1) {
            if (pin[i + 1] - pin[i] != 1) {
                isAscending = false
                break
            }
        }
        if (isAscending) return true

        var isDescending = true
        for (i in 0 until pin.length - 1) {
            if (pin[i] - pin[i + 1] != 1) {
                isDescending = false
                break
            }
        }
        if (isDescending) return true

        return false
    }

    fun calculateLockoutSeconds(failedAttempts: Int): Int {
        return when {
            failedAttempts in 1..4 -> 0
            failedAttempts in 5..9 -> 30 * (failedAttempts - 4)
            else -> 0
        }
    }
}
