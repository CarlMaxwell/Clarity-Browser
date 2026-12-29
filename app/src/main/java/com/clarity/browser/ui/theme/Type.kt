package com.clarity.browser.ui.theme

import android.os.Build
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.clarity.browser.R

@OptIn(ExperimentalTextApi::class)
val GoogleSansFlex: FontFamily = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
    FontFamily(
        Font(
            resId = R.font.google_sans_flex,
            weight = FontWeight.Normal,
            variationSettings = FontVariation.Settings(FontVariation.weight(400))
        ),
        Font(
            resId = R.font.google_sans_flex,
            weight = FontWeight.Medium,
            variationSettings = FontVariation.Settings(FontVariation.weight(500))
        ),
        Font(
            resId = R.font.google_sans_flex,
            weight = FontWeight.SemiBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(600))
        ),
        Font(
            resId = R.font.google_sans_flex,
            weight = FontWeight.Bold,
            variationSettings = FontVariation.Settings(FontVariation.weight(700))
        ),
        Font(
            resId = R.font.google_sans_flex,
            weight = FontWeight.ExtraBold,
            variationSettings = FontVariation.Settings(FontVariation.weight(800))
        ),
        Font(
            resId = R.font.google_sans_flex,
            weight = FontWeight.Black,
            variationSettings = FontVariation.Settings(FontVariation.weight(900))
        )
    )
} else {
    FontFamily.SansSerif
}

object ClarityType {
    val LargeTitle = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 56.sp,
        lineHeight = 58.sp,
        letterSpacing = (-0.06).em
    )
    val Title1 = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.SemiBold,
        fontSize = 32.sp,
        lineHeight = 36.sp,
        letterSpacing = (-0.04).em
    )
    val Title2 = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.03).em
    )
    val Heading = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.Medium,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = TextUnit.Unspecified
    )
    val Body = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        letterSpacing = TextUnit.Unspecified
    )
    val Caption = TextStyle(
        fontFamily = GoogleSansFlex,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 18.sp,
        letterSpacing = TextUnit.Unspecified
    )
}

private val DefaultM3 = Typography()

val Typography = Typography(
    displayLarge = DefaultM3.displayLarge.copy(fontFamily = GoogleSansFlex),
    displayMedium = DefaultM3.displayMedium.copy(fontFamily = GoogleSansFlex),
    displaySmall = DefaultM3.displaySmall.copy(fontFamily = GoogleSansFlex),
    headlineLarge = DefaultM3.headlineLarge.copy(fontFamily = GoogleSansFlex),
    headlineMedium = DefaultM3.headlineMedium.copy(fontFamily = GoogleSansFlex),
    headlineSmall = DefaultM3.headlineSmall.copy(fontFamily = GoogleSansFlex),
    titleLarge = DefaultM3.titleLarge.copy(fontFamily = GoogleSansFlex),
    titleMedium = DefaultM3.titleMedium.copy(fontFamily = GoogleSansFlex),
    titleSmall = DefaultM3.titleSmall.copy(fontFamily = GoogleSansFlex),
    bodyLarge = DefaultM3.bodyLarge.copy(fontFamily = GoogleSansFlex),
    bodyMedium = DefaultM3.bodyMedium.copy(fontFamily = GoogleSansFlex),
    bodySmall = DefaultM3.bodySmall.copy(fontFamily = GoogleSansFlex),
    labelLarge = DefaultM3.labelLarge.copy(fontFamily = GoogleSansFlex),
    labelMedium = DefaultM3.labelMedium.copy(fontFamily = GoogleSansFlex),
    labelSmall = DefaultM3.labelSmall.copy(fontFamily = GoogleSansFlex)
)