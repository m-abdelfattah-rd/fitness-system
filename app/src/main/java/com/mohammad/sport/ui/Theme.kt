package com.mohammad.sport.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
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
 * الافتراضي داكن (أمر محمد 19 ديسمبر: التطبيق بلون MyFitnessPal الداكن).
 * الوضع الفاتح موجود وجاهز لكن مش مفعّل: [darkTheme] = false لو احتجناه.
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
            LocalSportColors provides if (darkTheme) SportDarkExtended else SportLightExtended,
            content = content
        )
    }
}
