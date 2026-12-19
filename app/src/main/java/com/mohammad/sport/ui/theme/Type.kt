package com.mohammad.sport.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mohammad.sport.R

/**
 * مقياس الخطوط — عيلة عربية واحدة (Noto Sans Arabic) بكل الأوزان.
 *
 * الخط متضمّن في res/font/noto_sans_arabic.ttf (SIL Open Font License، ملف
 * الرخصة جنبه). الأرقام والعربي واللاتيني كلهم من نفس العيلة، فمفيش قفز
 * في الوزن أو الارتفاع بين سطر عربي وسطر فيه رقم.
 *
 * العربية مش بتاخد letterSpacing، فكل الرموز tracking = 0.
 */
val ArabicFamily = FontFamily(
    Font(R.font.noto_sans_arabic, FontWeight.Normal),
    Font(R.font.noto_sans_arabic, FontWeight.Medium),
    Font(R.font.noto_sans_arabic, FontWeight.SemiBold),
    Font(R.font.noto_sans_arabic, FontWeight.Bold)
)

private fun sportStyle(
    size: Int,
    lineHeight: Int,
    weight: FontWeight
): TextStyle = TextStyle(
    fontFamily = ArabicFamily,
    fontWeight = weight,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    letterSpacing = 0.sp
)

val SportTypography = Typography(
    displayLarge = sportStyle(57, 68, FontWeight.Bold),
    displayMedium = sportStyle(45, 56, FontWeight.Bold),
    displaySmall = sportStyle(34, 44, FontWeight.Bold),
    headlineLarge = sportStyle(30, 40, FontWeight.Bold),
    headlineMedium = sportStyle(28, 38, FontWeight.Bold),
    headlineSmall = sportStyle(24, 34, FontWeight.SemiBold),
    titleLarge = sportStyle(22, 30, FontWeight.SemiBold),
    titleMedium = sportStyle(18, 26, FontWeight.Medium),
    titleSmall = sportStyle(16, 24, FontWeight.Medium),
    bodyLarge = sportStyle(16, 26, FontWeight.Normal),
    bodyMedium = sportStyle(14, 22, FontWeight.Normal),
    bodySmall = sportStyle(12, 20, FontWeight.Normal),
    labelLarge = sportStyle(14, 20, FontWeight.Medium),
    labelMedium = sportStyle(12, 18, FontWeight.Medium),
    // شريط التابات التسعة: 11/16 بسطر واحد من غير أي كسر.
    labelSmall = sportStyle(11, 16, FontWeight.Medium)
)

/**
 * تسمية التاب في الشريط السفلي: 10/14 — أصغر من labelSmall عشان التابات التسعة
 * كلها تكفي على عرض 411dp من غير قص، والخط العربي أعرض من خط النظام القديم.
 */
val NavLabelStyle = TextStyle(
    fontFamily = ArabicFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 10.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.sp
)
