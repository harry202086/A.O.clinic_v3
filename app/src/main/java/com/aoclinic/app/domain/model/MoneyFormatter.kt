package com.aoclinic.app.domain.model

import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

object MoneyFormatter {
    fun format(amount: Double, isArabic: Boolean): String {
        val locale = if (isArabic) Locale.forLanguageTag("ar-EG") else Locale.US
        val symbols = DecimalFormatSymbols(locale).apply {
            groupingSeparator = ','
            decimalSeparator = '.'
        }
        val formatter = DecimalFormat("#,##0.##", symbols)
        val formattedNumber = formatter.format(amount)
        val suffix = if (isArabic) "ج.م" else "EGP"
        return "$formattedNumber $suffix"
    }
}
