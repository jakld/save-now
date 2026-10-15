package com.example.savenow.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp

private val Default = Typography()

/** System font with tighter headlines and airy labels. */
val SaveNowTypography = Typography(
    displaySmall = Default.displaySmall.copy(
        fontWeight = FontWeight.SemiBold,
        fontSize = 40.sp,
        lineHeight = 44.sp,
        letterSpacing = (-0.03).em,
    ),
    titleLarge = Default.titleLarge.copy(
        fontWeight = FontWeight.Medium,
        letterSpacing = (-0.01).em,
    ),
    bodyLarge = Default.bodyLarge.copy(
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.sp,
    ),
    bodyMedium = Default.bodyMedium.copy(letterSpacing = 0.sp),
    labelMedium = TextStyle(
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.12.em,
    ),
)
