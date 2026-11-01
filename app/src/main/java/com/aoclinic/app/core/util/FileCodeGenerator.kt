package com.aoclinic.app.core.util

/**
 * Generates sequential 5-character alphanumeric file codes without 'I' and 'O'
 * Alphabet: 0-9, A-Z excluding I, O (34 symbols total)
 * Pattern: 00001, 00002 ... 00009, 0000A, 0000B ...
 */
object FileCodeGenerator {

    private const val ALPHABET = "0123456789ABCDEFGHJKLMNPQRSTUVWXYZ"
    private const val CODE_LENGTH = 5

    fun fromNumber(sequence: Long): String {
        require(sequence > 0) { "Sequence number must be positive" }
        val base = ALPHABET.length
        var num = sequence
        val sb = StringBuilder()

        while (num > 0) {
            val rem = (num % base).toInt()
            sb.append(ALPHABET[rem])
            num /= base
        }

        val raw = sb.reverse().toString()
        return raw.padStart(CODE_LENGTH, '0')
    }
}
