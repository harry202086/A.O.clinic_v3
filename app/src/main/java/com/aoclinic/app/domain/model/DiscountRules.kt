package com.aoclinic.app.domain.model

object DiscountRules {
    fun maxDiscount(role: ClinicRole, listAmount: Double): Double {
        return when (role) {
            ClinicRole.OWNER -> listAmount
            ClinicRole.DOCTOR -> listAmount * 0.10
            ClinicRole.ASSISTANT -> 0.0
        }
    }
}
