package com.mohammad.sport.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.mohammad.sport.ui.theme.LocalSportColors
import com.mohammad.sport.ui.theme.SportDarkExtended
import com.mohammad.sport.ui.theme.SportDarkScheme
import com.mohammad.sport.ui.theme.SportLightExtended
import com.mohammad.sport.ui.theme.SportLightScheme
import com.mohammad.sport.ui.theme.SportShapes
import com.mohammad.sport.ui.theme.SportTypography

/**
 * ثيم التطبيق الوحيد. كل شاشة بتورث الألوان والخطوط والأشكال من هنا —
 * مفيش شاشة بترسم ألوانها بنفسها.
 *
 * الرموز نفسها في ui/theme/Tokens.kt، منقولة من SparkyFitness (commit cd9c196)
 * ومع كل قيمة سطر مصدرها. الوضع الغامق هو الافتراضي لأن تصميم SparkyFitness
 * الداكن هو المطلوب، مش مربوط بإعداد النظام.
 *
 * الخلفية بتترسم من الثيم نفسه (Surface) عشان أي محتوى بره الـScaffold يطلع على
 * الكانفس الغامق مش على خلفية النافذة البيضا، ولقطات Roborazzi تطلع صح.
 *
 * الاتجاه من اليمين للشمال من نقطة واحدة هنا: كل Row وترتيب الشريط والمحاذاة
 * بتتقلب تلقائيًا مع LayoutDirection.Rtl، بدل ما كل شاشة تتظبط لوحدها.
 */
@Composable
fun SportTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) SportDarkScheme else SportLightScheme,
        typography = SportTypography,
        shapes = SportShapes
    ) {
        CompositionLocalProvider(
            LocalSportColors provides if (darkTheme) SportDarkExtended else SportLightExtended
        ) {
            Surface(
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxSize()
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    content()
                }
            }
        }
    }
}
