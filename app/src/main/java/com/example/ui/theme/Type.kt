package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

val PlusJakartaSansFamily = FontFamily(
    Font(R.font.plus_jakarta_sans, FontWeight.Normal),
    Font(R.font.plus_jakarta_sans, FontWeight.Medium),
    Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
    Font(R.font.plus_jakarta_sans, FontWeight.Bold),
)

val InterFamily = FontFamily(
    Font(R.font.inter, FontWeight.Normal),
    Font(R.font.inter, FontWeight.Medium),
    Font(R.font.inter, FontWeight.SemiBold),
    Font(R.font.inter, FontWeight.Bold),
)

val SpaceGroteskFamily = FontFamily(
    Font(R.font.space_grotesk, FontWeight.Normal),
    Font(R.font.space_grotesk, FontWeight.Medium),
    Font(R.font.space_grotesk, FontWeight.SemiBold),
    Font(R.font.space_grotesk, FontWeight.Bold),
)

val JetBrainsMonoFamily = FontFamily(
    Font(R.font.jetbrains_mono, FontWeight.Normal),
    Font(R.font.jetbrains_mono, FontWeight.Medium),
)

val KoriTypography = buildTypography(
    displayFont = PlusJakartaSansFamily,
    bodyFont = PlusJakartaSansFamily,
    labelFont = JetBrainsMonoFamily,
    boldShift = false,
)

fun typographyForStyle(style: AppVisualStyle): Typography = when (style) {
    AppVisualStyle.GLASSMORPHISM -> buildTypography(
        displayFont = InterFamily,
        bodyFont = InterFamily,
        labelFont = JetBrainsMonoFamily,
        boldShift = false,
        displayTracking = (-0.45).sp,
    )

    AppVisualStyle.NEOBRUTALISM -> buildTypography(
        displayFont = SpaceGroteskFamily,
        bodyFont = SpaceGroteskFamily,
        labelFont = JetBrainsMonoFamily,
        boldShift = true,
        displayTracking = (-0.6).sp,
    )

    AppVisualStyle.MATERIAL_3 -> buildTypography(
        displayFont = PlusJakartaSansFamily,
        bodyFont = PlusJakartaSansFamily,
        labelFont = JetBrainsMonoFamily,
        boldShift = false,
        displayTracking = (-0.25).sp,
    )

    AppVisualStyle.HOLOGRAPHIC -> buildTypography(
        displayFont = SpaceGroteskFamily,
        bodyFont = InterFamily,
        labelFont = JetBrainsMonoFamily,
        boldShift = false,
        displayTracking = (-0.35).sp,
    )

    AppVisualStyle.OBSIDIAN -> buildTypography(
        displayFont = InterFamily,
        bodyFont = PlusJakartaSansFamily,
        labelFont = JetBrainsMonoFamily,
        boldShift = false,
        displayTracking = (-0.30).sp,
    )
}

private fun buildTypography(
    displayFont: FontFamily,
    bodyFont: FontFamily,
    labelFont: FontFamily,
    boldShift: Boolean,
    displayTracking: androidx.compose.ui.unit.TextUnit = (-0.3).sp,
): Typography {
    val headingWeight = if (boldShift) FontWeight.ExtraBold else FontWeight.SemiBold
    val titleWeight = if (boldShift) FontWeight.Bold else FontWeight.SemiBold
    val labelLargeWeight = if (boldShift) FontWeight.Bold else FontWeight.SemiBold
    val labelSmallWeight = if (boldShift) FontWeight.Medium else FontWeight.Normal

    return Typography(
        displaySmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = FontWeight.Bold,
            fontSize = 26.sp,
            lineHeight = 32.sp,
            letterSpacing = displayTracking,
        ),
        headlineSmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = headingWeight,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = if (boldShift) (-0.3).sp else 0.sp,
        ),
        titleLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = titleWeight,
            fontSize = 18.sp,
            lineHeight = 24.sp,
            letterSpacing = if (boldShift) (-0.2).sp else 0.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = displayFont,
            fontWeight = titleWeight,
            fontSize = 16.sp,
            lineHeight = 22.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = displayFont,
            fontWeight = if (boldShift) FontWeight.Bold else FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 15.sp,
            lineHeight = 22.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = bodyFont,
            fontWeight = FontWeight.Normal,
            fontSize = 13.sp,
            lineHeight = 19.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = displayFont,
            fontWeight = labelLargeWeight,
            fontSize = 14.sp,
            lineHeight = 18.sp,
            letterSpacing = if (boldShift) 0.1.sp else 0.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = labelFont,
            fontWeight = labelSmallWeight,
            fontSize = 12.sp,
            lineHeight = 16.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = labelFont,
            fontWeight = labelSmallWeight,
            fontSize = 11.sp,
            lineHeight = 14.sp,
        ),
    )
}
