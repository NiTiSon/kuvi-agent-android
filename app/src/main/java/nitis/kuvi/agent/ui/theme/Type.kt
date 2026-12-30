@file:OptIn(androidx.compose.ui.text.ExperimentalTextApi::class)

package nitis.kuvi.agent.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import nitis.kuvi.agent.R

private fun inter(weight: Int, opticalSize: Float): Font = Font(
    resId = R.font.inter_variable,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(
        FontVariation.weight(weight),
        FontVariation.Setting("opsz", opticalSize),
    ),
)

private val InterDisplay = FontFamily(inter(700, 32f))
private val InterHeadline = FontFamily(inter(700, 26f))
private val InterTitle = FontFamily(inter(600, 20f))
private val InterSubtitle = FontFamily(inter(600, 17f))
private val InterBody = FontFamily(inter(400, 16f))
private val InterSecondary = FontFamily(inter(400, 14f))
private val InterLabel = FontFamily(inter(600, 15f))
private val InterTab = FontFamily(inter(400, 13f))
private val InterCaption = FontFamily(inter(400, 12f))

/**
 * Kuvi's complete type scale. The values mirror the UI contract in AGENTS.md.
 */
object KuviType {
    val display = TextStyle(
        fontFamily = InterDisplay,
        fontWeight = FontWeight.Bold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-0.4).sp,
    )

    val headline = TextStyle(
        fontFamily = InterHeadline,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.3).sp,
    )

    val title = TextStyle(
        fontFamily = InterTitle,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.1).sp,
    )

    val subtitle = TextStyle(
        fontFamily = InterSubtitle,
        fontWeight = FontWeight.SemiBold,
        fontSize = 17.sp,
        lineHeight = 24.sp,
    )

    val body = TextStyle(
        fontFamily = InterBody,
        fontWeight = FontWeight.Normal,
        fontSize = 16.sp,
        lineHeight = 24.sp,
    )

    val secondary = TextStyle(
        fontFamily = InterSecondary,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    )

    val label = TextStyle(
        fontFamily = InterLabel,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    )

    val tabChip = TextStyle(
        fontFamily = InterTab,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    )

    val caption = TextStyle(
        fontFamily = InterCaption,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.1.sp,
    )
}

val KuviTypography = Typography(
    displayLarge = KuviType.display,
    headlineMedium = KuviType.headline,
    titleLarge = KuviType.title,
    titleMedium = KuviType.subtitle,
    bodyLarge = KuviType.body,
    bodyMedium = KuviType.secondary,
    bodySmall = KuviType.caption,
    labelLarge = KuviType.label,
    labelMedium = KuviType.tabChip,
    labelSmall = KuviType.caption,
)
