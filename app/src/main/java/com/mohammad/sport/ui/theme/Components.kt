package com.mohammad.sport.ui.theme

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBarItemColors
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** نقطة الوصول الوحيدة لرموز التصميم جوه أي Composable. */
object SportTokens {
    val colors: SportExtendedColors
        @Composable get() = LocalSportColors.current
}

/**
 * الكارت القياسي — SparkyFitnessMobile/DESIGN.md:308:
 * `bg-surface rounded-xl p-4 shadow-sm` — سطح surface، زاوية 16dp، حشو 16dp،
 * من غير حد ومن غير ظل (العمق في الداكن بيجي من درجة السطح، DESIGN.md:21).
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
        shape = RoundedCornerShape(SportRadius.md),
        color = containerColor,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}

/** عنوان كارت الداشبورد — 14 bold بلون Slate الثانوي (DESIGN.md:246). */
@Composable
fun SportCardTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/** الشريحة (chip): دائرية بالكامل، خلفية control، نص أساسي (DESIGN.md:40، 283). */
@Composable
fun SportPill(
    text: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val base = modifier
        .clip(CircleShape)
        .background(MaterialTheme.colorScheme.surfaceVariant)
        .let { if (onClick != null) it.clickable(onClick = onClick) else it }
        .padding(horizontal = SportSpacing.lg, vertical = SportSpacing.sm)
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = base
    )
}

/** شريحة Premium — سطح raised بنص PR الذهبي (DESIGN.md:39، 89). */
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

/**
 * شريط ماكرو — SparkyFitnessMobile/src/components/MacroCard.tsx:119–159:
 * ارتفاع 6dp في الوضع المضغوط، زاوية 3dp، مسار progress-track.
 */
@Composable
fun SportProgressBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier,
    track: Color = SportTokens.colors.chartTrack,
    barHeight: Dp = 6.dp
) {
    val clamped = fraction.coerceIn(0f, 1f)
    Box(
        modifier
            .fillMaxWidth()
            .height(barHeight)
            .clip(RoundedCornerShape(3.dp))
            .background(track)
    ) {
        Box(
            Modifier
                .fillMaxWidth(clamped)
                .height(barHeight)
                .clip(RoundedCornerShape(3.dp))
                .background(color)
        )
    }
}

/**
 * حلقة التقدم — SparkyFitnessMobile/src/components/ProgressRing.tsx:31–99:
 * قطر 160، سماكة 12، طرف مستدير (strokeCap round)، بتبدأ من -90°.
 */
@Composable
fun SportRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 160.dp,
    strokeWidth: Dp = 12.dp,
    color: Color = SparkyColor.Calories,
    track: Color = SparkyColor.ProgressTrack,
    content: @Composable () -> Unit = {}
) {
    val clamped = min(max(progress, 0f), 1f)
    Box(contentAlignment = Alignment.Center, modifier = modifier) {
        Canvas(modifier = Modifier.size(size)) {
            val stroke = strokeWidth.toPx()
            drawArc(
                color = track,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                style = Stroke(width = stroke)
            )
            if (clamped > 0f) {
                drawArc(
                    color = color,
                    startAngle = -90f,
                    sweepAngle = 360f * clamped,
                    useCenter = false,
                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                )
            }
        }
        content()
    }
}

/**
 * خلية ماكرو — SparkyFitnessMobile/src/components/MacroCard.tsx:90–175 (الوضع المضغوط):
 * لابل 12 medium أساسي، قيمة 11 ثانوي، شريط 6dp زاوية 3dp، وسطر 11 خفيف تحت.
 */
@Composable
fun SportMacroTile(
    label: String,
    consumed: Int,
    goal: Int,
    color: Color,
    unit: String,
    modifier: Modifier = Modifier
) {
    val fraction = if (goal <= 0) 0f else consumed.toFloat() / goal.toFloat()
    Column(modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                // "96 من 160" مش "96 / 160": الشرطة المايلة في نص عربي بتقلب الترتيب
                // (bidi) فكانت بتتعرض 160 / 96، والهدف بيبان كأنه المتناول.
                text = if (goal > 0) "$consumed من $goal" else "$consumed",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
        Box(Modifier.height(SportSpacing.sm))
        if (goal > 0) {
            SportProgressBar(fraction = fraction, color = color)
            Box(Modifier.height(SportSpacing.xs))
            val diff = goal - consumed
            val caption = when {
                diff > 0 -> "فاضل ${diff}$unit"
                diff < 0 -> "زاد ${-diff}$unit"
                else -> "مكتمل"
            }
            Text(
                text = "${(fraction * 100).roundToInt()}% · $caption",
                style = MaterialTheme.typography.labelSmall,
                fontSize = 10.sp,
                color = SparkyColor.TextMuted,
                maxLines = 1
            )
        }
    }
}

/**
 * الزر الأساسي — DESIGN.md:286، 295: حشو 14 عمودي و16 أفقي، زاوية 16،
 * لابل 16 semibold أبيض على Sparky Blue.
 */
@Composable
fun SportPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(SportRadius.md))
            .background(MaterialTheme.colorScheme.primary)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = SportSpacing.lg, vertical = 14.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onPrimary,
            maxLines = 1
        )
    }
}

/**
 * ألوان التاب — SparkyFitnessMobile/src/components/CustomTabBar.tsx:31–46، 141:
 * خلفية chrome، المختار Sparky Blue، غير المختار #7B899D، ومن غير كبسولة تحت
 * المختار (الشريط عنده خط فاصل رفيع بلون chrome-border بدل الكبسولة).
 */
@Composable
fun sparkyTabColors(): NavigationBarItemColors = NavigationBarItemDefaults.colors(
    selectedIconColor = SparkyColor.TabActive,
    selectedTextColor = SparkyColor.TabActive,
    unselectedIconColor = SparkyColor.TabInactive,
    unselectedTextColor = SparkyColor.TabInactive,
    indicatorColor = Color.Transparent
)

/** حالة تحميل موحدة: مؤشر + نص عربي، بدل شاشة فاضية أثناء قراءة البيانات المحلية. */
@Composable
fun SportLoadingState(text: String = "بنجهز بياناتك…", modifier: Modifier = Modifier) {
    Box(modifier.fillMaxSize().padding(SportSpacing.lg), contentAlignment = Alignment.Center) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(SportSpacing.md)
        ) {
            CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}

/** حالة فاضية/خطأ موحدة مع إجراء اختياري واضح، بنفس هوية الكروت والاتجاه RTL. */
@Composable
fun SportEmptyState(
    title: String,
    body: String? = null,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    isError: Boolean = false,
    modifier: Modifier = Modifier
) {
    Box(modifier.fillMaxSize().padding(SportSpacing.lg), contentAlignment = Alignment.Center) {
        SportCard(
            modifier = Modifier.fillMaxWidth(),
            containerColor = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.surface
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(SportSpacing.sm),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                if (body != null) {
                    Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
                }
                if (actionText != null && onAction != null) {
                    Button(onClick = onAction) { Text(actionText) }
                }
            }
        }
    }
}
