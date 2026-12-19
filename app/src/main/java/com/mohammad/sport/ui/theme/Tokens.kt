package com.mohammad.sport.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * رموز التصميم (design tokens) — منظومتي على بالِت MyFitnessPal Premium الداكن.
 *
 * المصدر: قيم الألوان الحقيقية من كتالوج أصول تطبيق MyFitnessPal (نسخة 26.47.0،
 * مراجعة 13 ديسمبر 2026) عبر 234native.com/tools/color-check/myfitnesspal،
 * وبالِت الموقع myfitnesspal.com (يونيو/أكتوبر 2026). أسماء الرموز في التعليقات
 * هي أسماء الرموز الأصلية عندهم، عشان أي حد يقدر يراجع القيمة من المصدر.
 *
 * القاعدة: مفيش لون مكتوب بالكود بره الملف ده وباقي مجلد theme/.
 * الشاشات بتاخد ألوانها من MaterialTheme.colorScheme وSportTokens.colors.
 */
object MfpColor {
    // ── الأسطح (bgSurfaceDefault / Secondary / Tertiary / Info في الوضع الداكن) ──
    val Canvas = Color(0xFF0B141E)          // bgSurfaceDefault (dark)
    val Surface = Color(0xFF141F2B)         // bgSurfaceSecondary (dark)
    val SurfaceRaised = Color(0xFF1C2836)   // bgSurfaceTertiary (dark)
    val SurfaceInset = Color(0xFF2A3747)    // bgInfoDefault / borderDefault (dark)
    val SurfaceDeep = Color(0xFF071019)     // أغمق من الكانفس، لخلفية الفيديو والفواصل
    val SurfaceHigh = Color(0xFF24303F)     // درجة أعلى من Raised لكروت Material الافتراضية

    // ── المحتوى (content*) ──
    val Content = Color(0xFFFFFFFF)         // contentDefault (dark)
    val ContentSecondary = Color(0xFFBCC4CD) // contentSecondary (dark)
    val ContentTertiary = Color(0xFF99A5B2) // contentTertiary (dark)
    val ContentFaded = Color(0xFF55606D)    // contentFaded (dark)

    // ── البراند ──
    val Brand = Color(0xFF4F9AFF)           // brandPrimary (dark)
    val BrandStrong = Color(0xFF0066EE)     // bgBrandDefault (ثابت في الوضعين)
    val BrandDeep = Color(0xFF052B5C)       // bgActionDefault (dark)
    val BrandSoft = Color(0xFFB8D5F9)       // contentActionDefault (dark)
    val BrandGhost = Color(0xFF053F8A)      // bgBrandGhostBlue (dark) — يُستخدم بـ40%
    val BrandText = Color(0xFF6FACFF)       // brandPrimaryTxt (dark)
    val Purple = Color(0xFF9D95FF)          // contentPremiumPlusAccent (dark)
    val PurpleDeep = Color(0xFF272BAB)      // gradientPremiumPlusStop1 (light) كخلفية غامقة

    // ── Premium (الذهبي) ──
    val Premium = Color(0xFFFFC245)         // contentPremiumAccent / borderPremiumDefault
    val PremiumStrong = Color(0xFFFFC600)   // brandPremium (dark)
    val PremiumInk = Color(0xFF3F290C)      // contentPremiumDefault
    val PremiumContainer = Color(0xFF6C4509) // bgBrandGhostProtein (dark) — أقرب خلفية ذهبية داكنة

    // ── الماكروز (تريو MyFitnessPal الثابت: كارب، بروتين، دهون) ──
    val Carb = Color(0xFF2BB9B0)            // bgBrandCarb / carb (ثابت في الوضعين)
    val CarbContainer = Color(0xFF1B6864)   // bgBrandGhostCarb (dark)
    val CarbText = Color(0xFF65D3CD)        // contentBrandCarb (dark)
    val Protein = Color(0xFFFEB13D)         // bgBrandProtein (ثابت في الوضعين)
    val ProteinContainer = Color(0xFF6C4509) // bgBrandGhostProtein (dark)
    val ProteinText = Color(0xFFFFC670)     // contentBrandProtein (dark)
    val Fat = Color(0xFFC576E1)             // bgBrandFat (dark)
    val FatContainer = Color(0xFF4F1C61)    // bgBrandGhostFat (dark)
    val FatText = Color(0xFFC38ED6)         // contentBrandFat (dark)

    // ── الدلالات ──
    val Success = Color(0xFF36C682)         // brandTertiary (dark)
    val SuccessContainer = Color(0xFF175739) // brandTertiaryBG (dark)
    val SuccessText = Color(0xFF67E7AA)     // brandTertiaryTxt (dark)
    val Warning = Color(0xFFE8B931)         // borderWarningDefault (dark)
    val WarningContainer = Color(0xFF522504) // bgWarningDefault (dark)
    val Danger = Color(0xFFF4776A)          // borderDangerDefault / contentDangerAccent (dark)
    val DangerContainer = Color(0xFF4D0B0A) // bgDangerDefault (dark)
    val DangerText = Color(0xFFFDD3D0)      // contentDangerDefault (dark)

    // ── الحدود والفواصل ──
    val Border = Color(0xFF2A3747)          // borderDefault (dark)
    val BorderSoft = Color(0xFF22303F)      // أهدأ من Border للفواصل الداخلية

    // ── الوضع الفاتح (مش مستخدم دلوقتي، محفوظ للمستقبل) ──
    val LightCanvas = Color(0xFFF6F7F9)
    val LightSurface = Color(0xFFFFFFFF)
    val LightSurfaceRaised = Color(0xFFE7EAEF)
    val LightContent = Color(0xFF0B141E)
    val LightContentSecondary = Color(0xFF1C2836)
}

/** خريطة Material 3 الداكنة — كل شاشة بتورث منها تلقائيًا. */
val SportDarkScheme = darkColorScheme(
    primary = MfpColor.Brand,
    onPrimary = MfpColor.Canvas,
    primaryContainer = MfpColor.BrandDeep,
    onPrimaryContainer = MfpColor.BrandSoft,
    inversePrimary = MfpColor.BrandStrong,
    secondary = MfpColor.Purple,
    onSecondary = MfpColor.Canvas,
    secondaryContainer = MfpColor.PurpleDeep,
    onSecondaryContainer = Color(0xFFE9EBFB),
    tertiary = MfpColor.Premium,
    onTertiary = MfpColor.PremiumInk,
    tertiaryContainer = MfpColor.PremiumContainer,
    onTertiaryContainer = Color(0xFFFFE6A8),
    background = MfpColor.Canvas,
    onBackground = MfpColor.Content,
    surface = MfpColor.Surface,
    onSurface = MfpColor.Content,
    surfaceVariant = MfpColor.SurfaceRaised,
    onSurfaceVariant = MfpColor.ContentSecondary,
    surfaceTint = MfpColor.Brand,
    inverseSurface = Color(0xFFF6F7F9),
    inverseOnSurface = MfpColor.Surface,
    error = MfpColor.Danger,
    onError = MfpColor.Canvas,
    errorContainer = MfpColor.DangerContainer,
    onErrorContainer = MfpColor.DangerText,
    outline = MfpColor.Border,
    outlineVariant = MfpColor.BorderSoft,
    scrim = Color(0xFF000000),
    surfaceBright = MfpColor.SurfaceHigh,
    surfaceDim = MfpColor.Canvas,
    surfaceContainer = MfpColor.Surface,
    surfaceContainerHigh = MfpColor.SurfaceRaised,
    surfaceContainerHighest = MfpColor.SurfaceHigh,
    surfaceContainerLow = Color(0xFF101A26),
    surfaceContainerLowest = MfpColor.Canvas
)

/** خريطة Material 3 الفاتحة — نفس الرموز، مش مفعّلة افتراضيًا. */
val SportLightScheme = lightColorScheme(
    primary = MfpColor.BrandStrong,
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = MfpColor.BrandSoft,
    onPrimaryContainer = Color(0xFF003D8F),
    secondary = Color(0xFF9383FB),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE9EBFB),
    onSecondaryContainer = Color(0xFF131C6C),
    tertiary = MfpColor.PremiumStrong,
    onTertiary = MfpColor.PremiumInk,
    tertiaryContainer = Color(0xFFFBE38E),
    onTertiaryContainer = MfpColor.PremiumInk,
    background = MfpColor.LightCanvas,
    onBackground = MfpColor.LightContent,
    surface = MfpColor.LightSurface,
    onSurface = MfpColor.LightContent,
    surfaceVariant = MfpColor.LightSurfaceRaised,
    onSurfaceVariant = MfpColor.LightContentSecondary,
    error = Color(0xFFBB0F0C),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFDD3D0),
    onErrorContainer = Color(0xFF690807),
    outline = Color(0xFFBCC4CD),
    outlineVariant = Color(0xFFDDE3EA)
)

/**
 * رموز زيادة على Material: الماكروز، الـPremium، الحالات، وحدود الكروت.
 * بتتقرأ من [SportTokens.colors] جوه أي Composable.
 */
@Immutable
data class SportExtendedColors(
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val danger: Color,
    val dangerContainer: Color,
    val premium: Color,
    val premiumStrong: Color,
    val premiumContainer: Color,
    val onPremiumContainer: Color,
    val macroCarb: Color,
    val macroCarbContainer: Color,
    val macroCarbText: Color,
    val macroProtein: Color,
    val macroProteinContainer: Color,
    val macroProteinText: Color,
    val macroFat: Color,
    val macroFatContainer: Color,
    val macroFatText: Color,
    val cardBorder: Color,
    val divider: Color,
    val chartTrack: Color,
    val pillBackground: Color,
    val pillText: Color,
    val videoSurface: Color,
    val onVideoSurface: Color
)

val SportDarkExtended = SportExtendedColors(
    success = MfpColor.Success,
    onSuccess = MfpColor.Canvas,
    successContainer = MfpColor.SuccessContainer,
    onSuccessContainer = MfpColor.SuccessText,
    warning = MfpColor.Warning,
    warningContainer = MfpColor.WarningContainer,
    danger = MfpColor.Danger,
    dangerContainer = MfpColor.DangerContainer,
    premium = MfpColor.Premium,
    premiumStrong = MfpColor.PremiumStrong,
    premiumContainer = MfpColor.PremiumContainer,
    onPremiumContainer = Color(0xFFFFE6A8),
    macroCarb = MfpColor.Carb,
    macroCarbContainer = MfpColor.CarbContainer,
    macroCarbText = MfpColor.CarbText,
    macroProtein = MfpColor.Protein,
    macroProteinContainer = MfpColor.ProteinContainer,
    macroProteinText = MfpColor.ProteinText,
    macroFat = MfpColor.Fat,
    macroFatContainer = MfpColor.FatContainer,
    macroFatText = MfpColor.FatText,
    cardBorder = MfpColor.Border,
    divider = MfpColor.BorderSoft,
    chartTrack = MfpColor.SurfaceInset,
    pillBackground = MfpColor.BrandDeep,
    pillText = MfpColor.BrandSoft,
    videoSurface = MfpColor.SurfaceDeep,
    onVideoSurface = MfpColor.Content
)

val SportLightExtended = SportDarkExtended.copy(
    success = Color(0xFF009951),
    onSuccess = Color(0xFFFFFFFF),
    successContainer = Color(0xFFCFF7D3),
    onSuccessContainer = Color(0xFF02542D),
    warning = Color(0xFFBF6A02),
    warningContainer = Color(0xFFFFF1C2),
    danger = Color(0xFFBB0F0C),
    dangerContainer = Color(0xFFFDD3D0),
    premium = Color(0xFFFFC245),
    premiumStrong = Color(0xFFFDDA1C),
    premiumContainer = Color(0xFFFFE6CB),
    onPremiumContainer = MfpColor.PremiumInk,
    cardBorder = Color(0xFFDDE3EA),
    divider = Color(0xFFEEF1F5),
    chartTrack = Color(0xFFE5E9F0),
    pillBackground = MfpColor.BrandSoft,
    pillText = Color(0xFF003D8F),
    videoSurface = Color(0xFF000000),
    onVideoSurface = Color(0xFFFFFFFF)
)

val LocalSportColors = staticCompositionLocalOf { SportDarkExtended }

/** شبكة المسافات — كل مسافة في التطبيق من المضاعفات دي. */
object SportSpacing {
    val xxs = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 20.dp
    val xxl = 24.dp
    val xxxl = 32.dp
}

/** أنصاف أقطار الزوايا — الكروت 20، الشرائح (pills) دايرية بالكامل. */
object SportRadius {
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 28.dp
    val pill = 999.dp
}

/** ارتفاعات — الوضع الداكن بيعتمد على اللون والحدود أكتر من الظل. */
object SportElevation {
    val level0 = 0.dp
    val level1 = 1.dp
    val level2 = 3.dp
    val level3 = 6.dp
}
