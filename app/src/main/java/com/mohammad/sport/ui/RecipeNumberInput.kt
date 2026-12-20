package com.mohammad.sport.ui

import com.mohammad.sport.domain.parseLocalizedDecimal

/**
 * قراءة أرقام شاشة الوصفات (الجرامات وعدد الحصص). المنطق كله في domain/LocalizedNumber.kt:
 * أرقام عربية وفارسية، فاصلة عشرية وفاصلة ألفية، وnull لو النص مش رقم.
 *
 * الاسم هنا تاريخي (من فرع الوصفات)، ومفيش نسخة تانية من القواعد في الملف ده.
 */
internal fun parseRecipeDecimal(input: String): Double? = parseLocalizedDecimal(input)
