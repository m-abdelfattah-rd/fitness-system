package com.mohammad.sport.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** نقطة الوصول الوحيدة لرموز التصميم جوه أي Composable. */
object SportTokens {
    val colors: SportExtendedColors
        @Composable get() = LocalSportColors.current
}

/**
 * الكارت القياسي: سطح #141F2B، زاوية 20dp، حد 1dp — نفس لغة كروت
 * MyFitnessPal الداكنة (السطح بيفصل نفسه بحد ودرجة لون، مش بظل).
 */
@Composable
fun SportCard(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surface,
    contentPadding: Dp = SportSpacing.lg,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.large,
        color = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.dp, SportTokens.colors.cardBorder),
        tonalElevation = SportElevation.level1
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

/** الشريحة (pill): دائرية بالكامل، خلفية #052B5C ونص #B8D5F9. */
@Composable
fun SportPill(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val base = modifier
        .clip(CircleShape)
        .background(SportTokens.colors.pillBackground)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(horizontal = SportSpacing.lg, vertical = SportSpacing.sm)
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = SportTokens.colors.pillText,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = base
    )
}

/** شريحة Premium ذهبية — بتعلّم الميزة المقفولة من غير ما تبقى زر أساسي. */
@Composable
fun SportPremiumPill(text: String, modifier: Modifier = Modifier) {
    val base = modifier
        .clip(CircleShape)
        .background(SportTokens.colors.premiumContainer)
        .padding(horizontal = SportSpacing.md, vertical = SportSpacing.xs)
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium,
        color = SportTokens.colors.premium,
        maxLines = 1,
        modifier = base
    )
}

/** شريط تقدم قياسي: مسار #2A3747، تعبئة بلون الدور، أطراف دايرية. */
@Composable
fun SportProgressBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    track: Color = SportTokens.colors.chartTrack,
    barHeight: Dp = 10.dp
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .height(barHeight)
            .clip(CircleShape)
            .background(track)
    ) {
        Box(
            Modifier
                .fillMaxWidth(clamped)
                .height(barHeight)
                .clip(CircleShape)
                .background(color)
        )
    }
}
