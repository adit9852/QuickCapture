package com.example.quickcapture.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.quickcapture.R

/** One weight of the bundled Google Sans Flex variable font, with its roundness axis turned up. */
@OptIn(ExperimentalTextApi::class)
private fun flex(weight: Int) = Font(
    resId = R.font.google_sans_flex,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight),
        FontVariation.Setting("ROND", 100f),
    ),
)

val QcFontFamily = FontFamily(flex(400), flex(500), flex(600))

private fun style(size: Int, line: Int, weight: Int) = TextStyle(
    fontFamily = QcFontFamily,
    fontWeight = FontWeight(weight),
    fontSize = size.sp,
    lineHeight = line.sp,
)

val QcTypography = Typography(
    displaySmall = style(32, 40, 600),
    headlineMedium = style(28, 36, 600),
    headlineSmall = style(24, 32, 600),
    titleLarge = style(22, 28, 600),
    titleMedium = style(18, 24, 600),
    titleSmall = style(14, 20, 600),
    bodyLarge = style(16, 24, 400),
    bodyMedium = style(14, 20, 400),
    bodySmall = style(12, 16, 400),
    labelLarge = style(14, 20, 600),
    labelMedium = style(12, 16, 500),
    labelSmall = style(12, 16, 500),
)

/** The big text style of the quick-write field. */
val QuickWriteTextStyle = style(22, 30, 500)
