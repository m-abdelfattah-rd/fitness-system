package com.mohammad.sport.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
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
 * الوضع الغامق هو الافتراضي (طلب المستخدم: شكل MyFitnessPal Premium)، مش مربوط
 * بإعداد النظام. الوضع الفاتح جاهز لكن مش مفعّل: [darkTheme] = false لو احتجناه.
 *
 * الخلفية بتترسم من الثيم نفسه (Surface) عشان أي محتوى بره الـScaffold يطلع على
 * الكانفس الغامق مش على خلفية النافذة البيضا، ولقطات Roborazzi تطلع صح.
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
                content()
            }
        }
    }
}
