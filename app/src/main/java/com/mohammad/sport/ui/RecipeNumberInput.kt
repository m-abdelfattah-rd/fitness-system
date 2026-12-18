package com.mohammad.sport.ui

internal fun parseRecipeDecimal(input: String): Double? {
    val text = input.trim().map { char ->
        val digit = Character.digit(char, 10)
        if (digit in 0..9) ('0'.code + digit).toChar() else char
    }.joinToString("")
    if (text.isEmpty()) return null

    val sign = if (text.first() == '-' || text.first() == '+') text.first().toString() else ""
    val unsigned = if (sign.isEmpty()) text else text.drop(1)
    if (unsigned.isEmpty()) return null

    val decimalIndex = unsigned.indexOfAny(charArrayOf('.', '٫'))
    if (decimalIndex >= 0 && unsigned.indexOfAny(charArrayOf('.', '٫'), decimalIndex + 1) >= 0) return null

    val integerPart = if (decimalIndex < 0) unsigned else unsigned.substring(0, decimalIndex)
    val fraction = if (decimalIndex < 0) null else unsigned.substring(decimalIndex + 1)
    if (fraction != null && (fraction.isEmpty() || fraction.any { it !in '0'..'9' })) return null
    val normalizedInteger = if (integerPart.isEmpty() && fraction != null) {
        "0"
    } else {
        normalizeRecipeInteger(integerPart) ?: return null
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

private fun normalizeRecipeInteger(value: String): String? {
    if (value.isEmpty()) return null
    val groups = value.split(',', '٬')
    if (groups.any { group -> group.isEmpty() || group.any { it !in '0'..'9' } }) return null
    if (groups.size > 1 && (groups.first().length !in 1..3 || groups.drop(1).any { it.length != 3 })) return null
    return groups.joinToString("")
}
