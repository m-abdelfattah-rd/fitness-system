package com.mohammad.sport.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/**
 * رموز التصميم — منقولة من SparkyFitness نفسه، مش بالِت مخترع.
 *
 * المصدر: github.com/CodeWithCJ/SparkyFitness، commit cd9c196، اتقرأ 19 ديسمبر 2026.
 *  - SparkyFitnessMobile/global.css — كتلة @variant dark (سطور 150–215) بقيم HSL الحقيقية.
 *  - SparkyFitnessMobile/DESIGN.md — جدول الرموز بالـhex: 37 لـbackground، 38 لـsurface،
 *    39 لـraised، 40 لـcontrol، 41 لـchrome، 50–52 للحدود، 59–61 للنصوص، 68–73 للأكسنت
 *    والتابات، 72 للـprogress track، 154 للـrail، 89 للـPR، 231–262 لمقياس الخطوط،
 *    282–283 للأنصاف، 286 للزر، 308 لكارت الداشبورد.
 *
 * كل قيمة تحت مكتوب جنبها السطر اللي جت منه. مفيش لون مكتوب بالكود بره الملف ده
 * وباقي مجلد theme/.
 */
object SparkyColor {
    // الأسطح — global.css:151–155
    val Canvas = Color(0xFF0C0E12)        // --color-background   (DESIGN.md:37)
    val Surface = Color(0xFF13161B)       // --color-surface      (DESIGN.md:38)
    val Raised = Color(0xFF1C1F26)        // --color-raised       (DESIGN.md:39)
    val Control = Color(0xFF2A2E37)       // --color-control      (DESIGN.md:40)
    val Chrome = Color(0xFF0E1116)        // --color-chrome       (DESIGN.md:41)

    // الحدود — global.css:157–160
    val BorderSubtle = Color(0xFF1E2229)  // --color-border-subtle
    val Border = Color(0xFF272C35)        // --color-border       (DESIGN.md:50)
    val BorderStrong = Color(0xFF303541)  // --color-border-strong
    val ChromeBorder = Color(0xFF212630)  // --color-chrome-border (DESIGN.md:52)

    // النصوص — global.css:162–164
    val TextPrimary = Color(0xFFE8EAEE)   // Ink Navy  (DESIGN.md:59)
    val TextSecondary = Color(0xFFC7CAD1) // Slate     (DESIGN.md:60)
    val TextMuted = Color(0xFF737B8C)     // Muted     (DESIGN.md:61)

    // الأكسنت — global.css:167–173
    val Accent = Color(0xFF427CF0)        // Sparky Blue (DESIGN.md:68)
    val AccentMuted = Color(0xFF7096E1)
    val AccentText = Color(0xFFF0F5FF)
    val OnAccent = Color(0xFF081430)      // (DESIGN.md:70)
    val Link = Color(0xFF5E8EED)          // (DESIGN.md:62)

    // التابات — global.css:175–176
    val TabActive = Color(0xFF427CF0)     // (DESIGN.md:73)
    val TabInactive = Color(0xFF7B899D)   // (DESIGN.md:74)

    // السعرات والماكروز — global.css:180–187
    val Calories = Color(0xFF8792E3)
    val Protein = Color(0xFFE3AE63)
    val Carbs = Color(0xFF89C88D)
    val Fat = Color(0xFF78C4DD)
    val Fiber = Color(0xFF568F5C)
    val Hydration = Color(0xFF4799C2)
    val Exercise = Color(0xFF3EB68A)

    // مسارات التقدم — global.css:205–207
    val ProgressTrack = Color(0xFF233453) // (DESIGN.md:154)
    val ProgressRail = Color(0xFF18243A)  // (DESIGN.md:155)
    val Overfill = Color(0xFFE16B71)      // (DESIGN.md:156)

    // الحالات — global.css:209–226
    val BgSuccess = Color(0xFF1F4136)
    val BgInfo = Color(0xFF1B2741)
    val BgWarning = Color(0xFF574223)
    val BgDanger = Color(0xFF913639)
    val BgDangerSubtle = Color(0xFF441819)
    val TextSuccess = Color(0xFFC8F9E9)
    val TextInfo = Color(0xFFD1E5FF)
    val TextWarning = Color(0xFFFAE9BD)
    val TextDanger = Color(0xFFFAE5E6)
    val IconSuccess = Color(0xFF3ECC7B)
    val IconWarning = Color(0xFFF5B13D)
    val IconDanger = Color(0xFFED5E63)
    val Pr = Color(0xFFF4C452)            // PR Gold (DESIGN.md:89)

    // الوضع الفاتح — global.css:17–72 (مش مفعّل، محفوظ للمستقبل)
    val LightCanvas = Color(0xFFF2F4F7)
    val LightSurface = Color(0xFFF9FAFB)
    val LightRaised = Color(0xFFFFFFFF)
    val LightTextPrimary = Color(0xFF0F1729)
    val LightTextSecondary = Color(0xFF536379)
    val LightAccent = Color(0xFF5087F7)
}

/** خريطة Material 3 الداكنة — كل شاشة بتورث منها تلقائيًا. */
val SportDarkScheme = darkColorScheme(
    primary = SparkyColor.Accent,
    onPrimary = SparkyColor.OnAccent,    // تباين 4.66:1 على Accent (الأبيض 3.91:1 تحت AA)
    primaryContainer = SparkyColor.BgInfo,
    onPrimaryContainer = SparkyColor.TextInfo,
    secondary = SparkyColor.AccentMuted,
    onSecondary = SparkyColor.Canvas,
    // chips المختارة بتاخد secondaryContainer؛ من غير تعريفها كانت بترجع لبنفسجي Material الافتراضي (P0-6).
    secondaryContainer = SparkyColor.BgInfo,
    onSecondaryContainer = SparkyColor.TextInfo,
    tertiary = SparkyColor.Pr,
    onTertiary = SparkyColor.Canvas,
    background = SparkyColor.Canvas,
    onBackground = SparkyColor.TextPrimary,
    surface = SparkyColor.Surface,
    onSurface = SparkyColor.TextPrimary,
    surfaceVariant = SparkyColor.Raised,
    onSurfaceVariant = SparkyColor.TextSecondary,
    surfaceTint = SparkyColor.Accent,
    inverseSurface = Color(0xFFF2F4F7),
    inverseOnSurface = SparkyColor.Canvas,
    error = SparkyColor.IconDanger,
    onError = SparkyColor.Canvas,
    errorContainer = SparkyColor.BgDanger,
    onErrorContainer = SparkyColor.TextDanger,
    outline = SparkyColor.Border,
    outlineVariant = SparkyColor.BorderSubtle,
    scrim = Color(0xFF000000),
    surfaceBright = SparkyColor.Control,
    surfaceDim = SparkyColor.Canvas,
    surfaceContainerLowest = SparkyColor.Canvas,
    surfaceContainerLow = SparkyColor.Surface,
    surfaceContainer = SparkyColor.Surface,
    surfaceContainerHigh = SparkyColor.Raised,
    surfaceContainerHighest = SparkyColor.Control
)

/** خريطة Material 3 الفاتحة — نفس الرموز، مش مفعّلة افتراضيًا. */
val SportLightScheme = lightColorScheme(
    primary = SparkyColor.LightAccent,
    onPrimary = SparkyColor.OnAccent, // 5.33:1 على LightAccent (الأبيض 3.41:1)
    secondary = SparkyColor.LightAccent,
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFDCE9FF),
    onSecondaryContainer = SparkyColor.LightTextPrimary,
    background = SparkyColor.LightCanvas,
    onBackground = SparkyColor.LightTextPrimary,
    surface = SparkyColor.LightSurface,
    onSurface = SparkyColor.LightTextPrimary,
    surfaceVariant = SparkyColor.LightRaised,
    onSurfaceVariant = SparkyColor.LightTextSecondary,
    outline = Color(0xFFE1E5EA),
    outlineVariant = Color(0xFFEFF1F6)
)

/**
 * رموز زيادة على Material: الماكروز والـPremium والحالات وحدود الكروت.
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
    success = SparkyColor.IconSuccess,
    onSuccess = SparkyColor.Canvas,
    successContainer = SparkyColor.BgSuccess,
    onSuccessContainer = SparkyColor.TextSuccess,
    warning = SparkyColor.IconWarning,
    warningContainer = SparkyColor.BgWarning,
    danger = SparkyColor.IconDanger,
    dangerContainer = SparkyColor.BgDanger,
    // SparkyFitness ماعندهاش رمز Premium؛ الشريحة بتقعد على سطح raised بنص PR الذهبي
    // (الاتنين قيم Sparky: --color-raised و--color-pr).
    premium = SparkyColor.Pr,
    premiumStrong = SparkyColor.Pr,
    premiumContainer = SparkyColor.Raised,
    onPremiumContainer = SparkyColor.Pr,
    macroCarb = SparkyColor.Carbs,
    macroCarbContainer = SparkyColor.Control,
    macroCarbText = SparkyColor.Carbs,
    macroProtein = SparkyColor.Protein,
    macroProteinContainer = SparkyColor.Control,
    macroProteinText = SparkyColor.Protein,
    macroFat = SparkyColor.Fat,
    macroFatContainer = SparkyColor.Control,
    macroFatText = SparkyColor.Fat,
    cardBorder = SparkyColor.Border,
    divider = SparkyColor.BorderSubtle,
    chartTrack = SparkyColor.ProgressTrack,
    pillBackground = SparkyColor.Accent,
    pillText = SparkyColor.OnAccent, // نفس إصلاح تباين الزر الأساسي
    videoSurface = SparkyColor.Canvas,
    onVideoSurface = SparkyColor.TextPrimary
)

val SportLightExtended = SportDarkExtended.copy(
    success = Color(0xFF146B48),
    successContainer = Color(0xFFDCF5E8),
    warning = Color(0xFF8A5A12),
    warningContainer = Color(0xFFFBEFD5),
    danger = Color(0xFFB3242A),
    dangerContainer = Color(0xFFFBE3E3),
    premium = Color(0xFFD78509),
    premiumContainer = Color(0xFFFFFFFF),
    onPremiumContainer = Color(0xFF7C4C03),
    macroCarb = Color(0xFF2E8A46),
    macroProtein = Color(0xFFB87333),
    macroFat = Color(0xFF2A7A9B),
    cardBorder = Color(0xFFE1E5EA),
    divider = Color(0xFFEFF1F6),
    chartTrack = Color(0xFFE5E9F1),
    pillBackground = SparkyColor.LightAccent,
    pillText = SparkyColor.OnAccent, // نفس إصلاح تباين الزر الأساسي
    videoSurface = Color(0xFFF2F4F7),
    onVideoSurface = Color(0xFF0F1729)
)

val LocalSportColors = staticCompositionLocalOf { SportDarkExtended }

/** المسافات — global.css:6–9 (4/8/12/16) وباقي السلم الموجود. */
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

/**
 * الأنصاف — SparkyFitness ماعندهاش غير تلات: 8 للحاجات الصغيرة، 12 للحقول
 * والأدوات، 16 للكروت والأزرار والشيتات (DESIGN.md:282). فالسلّم القديم
 * (20/28) بيتطبق على 16 بدل ما يفضل مخترع.
 */
object SportRadius {
    val xs = 8.dp
    val sm = 12.dp
    val md = 16.dp
    val lg = 16.dp
    val xl = 16.dp
    val pill = 999.dp
}

/** الظلال — الوضع الداكن في SparkyFitness بيعمل العمق بدرجات السطح مش بظل. */
object SportElevation {
    val level0 = 0.dp
    val level1 = 0.dp
    val level2 = 0.dp
    val level3 = 0.dp
}
