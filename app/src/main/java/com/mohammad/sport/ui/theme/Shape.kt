package com.mohammad.sport.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes

/**
 * أنصاف الأقطار: الكروت 20dp، الحقول 16dp، الشرائح دايرية.
 * أي Card/Surface/TextField بياخد شكله من هنا، مش من الشاشة.
 */
val SportShapes = Shapes(
    extraSmall = RoundedCornerShape(SportRadius.xs),
    small = RoundedCornerShape(SportRadius.sm),
    medium = RoundedCornerShape(SportRadius.md),
    large = RoundedCornerShape(SportRadius.lg),
    extraLarge = RoundedCornerShape(SportRadius.xl)
)
