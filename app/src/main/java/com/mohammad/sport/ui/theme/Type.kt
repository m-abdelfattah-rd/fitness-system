package com.mohammad.sport.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mohammad.sport.R

/**
 * مقياس الخطوط — من SparkyFitnessMobile/DESIGN.md:231–262.
 *
 * المقاسات هي مقاسات Tailwind الافتراضية اللي SparkyFitness بيستخدمها
 * (DESIGN.md:231): 12 و14 و16 هي اللي شايلة الواجهة، والأوزان: semibold هو
 * التشديد الافتراضي، وبعده medium وbold (DESIGN.md:234). مفيش letterSpacing
 * في أي دور (Tailwind مابيحطش tracking افتراضيًا)، والعربي مش بياخده أصلًا.
 *
 * دور واحد مختلف عن المصدر: عيلة الخط. SparkyFitness بيستخدم خط النظام
 * (DESIGN.md:231)؛ إحنا محتاجين عيلة عربية متضمّنة فبنستخدم Noto Sans Arabic
 * (SIL OFL، res/font/noto_sans_arabic.ttf). المقاسات والأوزان زي المصدر بالظبط.
 */
val ArabicFamily = FontFamily(
    Font(R.font.noto_sans_arabic, FontWeight.Normal),
    Font(R.font.noto_sans_arabic, FontWeight.Medium),
    Font(R.font.noto_sans_arabic, FontWeight.SemiBold),
    Font(R.font.noto_sans_arabic, FontWeight.Bold)
)

private fun sparkyStyle(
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
    // عناوين كبيرة — DESIGN.md:238–245 (24 hero، 30 تفاصيل، 36 أقصى)
    displayLarge = sparkyStyle(36, 44, FontWeight.Bold),
    displayMedium = sparkyStyle(30, 38, FontWeight.Bold),
    displaySmall = sparkyStyle(24, 32, FontWeight.Bold),
    headlineLarge = sparkyStyle(30, 38, FontWeight.Bold),
    headlineMedium = sparkyStyle(24, 32, FontWeight.Bold), // قيمة وسط الحلقة (DESIGN.md:261)
    headlineSmall = sparkyStyle(24, 32, FontWeight.Bold),  // عنوان الشاشة (DESIGN.md:241)
    titleLarge = sparkyStyle(20, 28, FontWeight.SemiBold), // قيمة إحصائية (DESIGN.md:262)
    titleMedium = sparkyStyle(16, 24, FontWeight.SemiBold), // عنوان صف + لابل زر (DESIGN.md:250، 286)
    titleSmall = sparkyStyle(14, 20, FontWeight.SemiBold),  // عنوان كارت الداشبورد 14 (DESIGN.md:246)
    bodyLarge = sparkyStyle(16, 24, FontWeight.Normal),     // نص الحقول (DESIGN.md:255)
    bodyMedium = sparkyStyle(14, 20, FontWeight.Normal),    // النص العادي (DESIGN.md:253)
    bodySmall = sparkyStyle(12, 16, FontWeight.Normal),     // كابشن (DESIGN.md:257)
    labelLarge = sparkyStyle(14, 20, FontWeight.Medium),    // لابل حقل (DESIGN.md:254)
    labelMedium = sparkyStyle(12, 16, FontWeight.Medium),   // overline / لابل تاب (DESIGN.md:258)
    labelSmall = sparkyStyle(11, 14, FontWeight.Medium)     // مايكرو كابشن (DESIGN.md:259)
)

/**
 * تسمية التاب في الشريط السفلي: 10/14.
 *
 * SparkyFitness بيستخدم 12 للتاب (DESIGN.md:258) لأن عنده 5 تابات؛ إحنا عندنا
 * تسعة، والخط العربي أعرض من خط النظام، فـ12 بتكسر السطر أو تقص الاسم. الفرق
 * الوحيد عن المصدر هو المقاس، والوزن زي المصدر (medium، وsemibold للمختار).
 */
val NavLabelStyle = TextStyle(
    fontFamily = ArabicFamily,
    fontWeight = FontWeight.Medium,
    fontSize = 10.sp,
    lineHeight = 14.sp,
    letterSpacing = 0.sp
)
