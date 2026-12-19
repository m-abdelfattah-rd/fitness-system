package com.mohammad.sport.domain

internal fun parseLocalizedDecimal(input: String): Double? {
    val text = input.trim().mapDigitsToAscii()
    if (text.isEmpty()) return null

    val sign = if (text.first() == '-' || text.first() == '+') text.first().toString() else ""
    val unsigned = if (sign.isEmpty()) text else text.drop(1)
    if (unsigned.isEmpty()) return null

    // PR #16 rule: a single comma followed by 1-2 digits is a decimal mark
    // (1,5 = 1.5); a comma followed by exactly 3 digits is thousands (1,234).
    val commaDecimalIndex = unsigned.indexOf(',').takeIf { comma ->
        '.' !in unsigned && '٫' !in unsigned &&
            unsigned.count { it == ',' } == 1 &&
            unsigned.substring(comma + 1).let { it.length in 1..2 && it.all(Char::isAsciiDigit) } &&
            unsigned.substring(0, comma).all { it.isAsciiDigit() || it == '٬' }
    } ?: -1
    val decimalIndex = if (commaDecimalIndex >= 0) commaDecimalIndex
        else unsigned.indexOfAny(charArrayOf('.', '٫'))
    if (decimalIndex >= 0 && unsigned.indexOfAny(charArrayOf('.', '٫'), decimalIndex + 1) >= 0) {
        return null
    }

    val integerPart = if (decimalIndex < 0) unsigned else unsigned.substring(0, decimalIndex)
    val fraction = if (decimalIndex < 0) null else unsigned.substring(decimalIndex + 1)
    if (fraction != null && (fraction.isEmpty() || fraction.any { !it.isAsciiDigit() })) return null
    val normalizedInteger = if (integerPart.isEmpty() && fraction != null) {
        "0"
    } else {
        normalizeGroupedInteger(integerPart) ?: return null
    }

    val normalized = buildString {
        append(sign)
        append(normalizedInteger)
        if (fraction != null) {
            append('.')
            append(fraction)
        }
    }
    return normalized.toDoubleOrNull()?.takeIf(Double::isFinite)
}

internal fun parseLocalizedInteger(input: String): Int? {
    val text = input.trim().mapDigitsToAscii()
    if (text.isEmpty() || text.any { it == '.' || it == '٫' }) return null

    val sign = if (text.first() == '-' || text.first() == '+') text.first().toString() else ""
    val unsigned = if (sign.isEmpty()) text else text.drop(1)
    val normalizedInteger = normalizeGroupedInteger(unsigned) ?: return null
    return (sign + normalizedInteger).toIntOrNull()
}

private fun normalizeGroupedInteger(value: String): String? {
    if (value.isEmpty()) return null
    val groups = value.split(',', '٬')
    if (groups.any { group -> group.isEmpty() || group.any { !it.isAsciiDigit() } }) return null
    if (groups.size > 1 && (groups.first().length !in 1..3 || groups.drop(1).any { it.length != 3 })) {
        return null
    }
    return groups.joinToString("")
}

private fun String.mapDigitsToAscii(): String = map { character ->
    val digit = Character.digit(character, 10)
    if (digit in 0..9) ('0'.code + digit).toChar() else character
}.joinToString("")

private fun Char.isAsciiDigit(): Boolean = this in '0'..'9'
