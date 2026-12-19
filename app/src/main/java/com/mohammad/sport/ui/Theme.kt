package com.mohammad.sport.ui

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

private val Light = lightColorScheme(
    primary = Color(0xFF1B6B4A),
    secondary = Color(0xFF3F7D5A),
    tertiary = Color(0xFFC97B2C)
)

private val Dark = darkColorScheme(
    primary = Color(0xFF6FD3A2),
    secondary = Color(0xFF9ED8B6),
    tertiary = Color(0xFFE8B071)
)

@Composable
fun SportTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        // الوضع الغامق هو الافتراضي في التطبيق (طلب المستخدم: شكل MyFitnessPal Premium)،
        // مش مربوط بإعداد النظام — الإيموليتور كان فاتح فكل الشاشات كانت بتطلع فاتحة.
        colorScheme = Dark,
    ) {
        // الخلفية لازم تترسم من الثيم نفسه، مش من إعداد النافذة:
        // شاشة البداية (قبل ما البروفايل يتسجل) وأي محتوى بره الـScaffold كان بيطلع على
        // خلفية النافذة البيضا، فالنص الفاتح يبان باهت. ونفس السبب كان بيخلي صور
        // Roborazzi تطلع على خلفية بيضا ورا الكروت الغامقة.
        Surface(
            color = MaterialTheme.colorScheme.background,
            modifier = Modifier.fillMaxSize()
        ) {
            // التطبيق عربي بالكامل، فالاتجاه من اليمين للشمال من نقطة واحدة هنا:
            // كل Row وترتيب الشريط والمحاذاة بتتقلب تلقائيًا مع LayoutDirection.Rtl،
            // بدل ما كل شاشة تتظبط لوحدها (طلب المستخدم: «العربي من اليمين للشمال»).
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                content()
            }
        }
    }
}
