package com.aoclinic.app.domain.model

object PriceInput {
    fun sanitizeWhole(text: String): String {
        val cut = text.takeWhile { it != '.' && it != '\u066B' }
        val ascii = cut.map { c -> if (c in '\u0660'..'\u0669') ('0' + (c - '\u0660')) else c }
        return ascii.filter { it in '0'..'9' }.joinToString("").take(7)
    }
}
