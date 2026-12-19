package com.mohammad.sport.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

/**
 * أنصاف الأقطار — 8 / 12 / 16 بس، زي SparkyFitness (DESIGN.md:282).
 * 16 للكروت والأزرار والشيتات، 12 للحقول والأدوات، 8 للحاجات الصغيرة.
 */
val SportShapes = Shapes(
    extraSmall = RoundedCornerShape(SportRadius.xs),
    small = RoundedCornerShape(SportRadius.sm),
    medium = RoundedCornerShape(SportRadius.md),
    large = RoundedCornerShape(SportRadius.lg),
    extraLarge = RoundedCornerShape(SportRadius.xl)
)
