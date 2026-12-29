package com.clarity.browser.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

enum class ClarityThemePalette(
    val label: String,
    val swatchColor: Color
) {
    EMERALD("Emerald", Color(0xFF008A00)),
    COBALT("Cobalt", Color(0xFF2B579A)),
    TEAL("Teal", Color(0xFF008299)),
    TERRACOTTA("Terracotta", Color(0xFFD24726)),
    PLUM("Plum", Color(0xFF6A00FF));

    companion object {
        fun fromName(name: String?): ClarityThemePalette =
            entries.firstOrNull { it.name.equals(name, ignoreCase = true) } ?: EMERALD
    }
}

object ClarityDimens {
    val ScreenHorizontalPadding = 24.dp
    val FloatingEdgePadding = 24.dp

    val ButtonHeight = 56.dp
    val IconButtonSize = 56.dp
    val ButtonIconSize = 24.dp
    val MaxCornerRadius = 28.dp
    val ErrorButtonRadius = 16.dp

    val GroupedOuterRadius = 28.dp
    val GroupedInnerRadius = 8.dp
    val GroupedItemSpacing = 2.dp

    val ButtonGroupCompactHeight = 48.dp
    val ButtonGroupTallHeight = 80.dp
    val ButtonGroupGap = 4.dp
    val ButtonGroupInnerRadius = 10.dp
}

enum class ClarityButtonRole {
    Primary,
    Secondary,
    Tertiary,
    Error,
    PrimaryContainer,
    SecondaryContainer,
    TertiaryContainer,
    ErrorContainer
}

data class ClarityColorPair(
    val container: Color,
    val content: Color
)

fun ColorScheme.buttonColors(role: ClarityButtonRole): ClarityColorPair = when (role) {
    ClarityButtonRole.Primary -> ClarityColorPair(primary, onPrimary)
    ClarityButtonRole.Secondary -> ClarityColorPair(secondary, onSecondary)
    ClarityButtonRole.Tertiary -> ClarityColorPair(tertiary, onTertiary)
    ClarityButtonRole.Error -> ClarityColorPair(error, onError)
    ClarityButtonRole.PrimaryContainer -> ClarityColorPair(primaryContainer, onPrimaryContainer)
    ClarityButtonRole.SecondaryContainer -> ClarityColorPair(secondaryContainer, onSecondaryContainer)
    ClarityButtonRole.TertiaryContainer -> ClarityColorPair(tertiaryContainer, onTertiaryContainer)
    ClarityButtonRole.ErrorContainer -> ClarityColorPair(errorContainer, onErrorContainer)
}

object ClarityShapes {
    fun buttonShape(role: ClarityButtonRole): Shape = when (role) {
        ClarityButtonRole.Error,
        ClarityButtonRole.ErrorContainer -> RoundedCornerShape(ClarityDimens.ErrorButtonRadius)
        else -> CircleShape
    }

    fun groupedItemShape(index: Int, count: Int): Shape {
        val outer = ClarityDimens.GroupedOuterRadius
        val inner = ClarityDimens.GroupedInnerRadius
        return when {
            count <= 1 -> RoundedCornerShape(outer)
            index == 0 -> RoundedCornerShape(
                topStart = outer,
                topEnd = outer,
                bottomStart = inner,
                bottomEnd = inner
            )
            index == count - 1 -> RoundedCornerShape(
                topStart = inner,
                topEnd = inner,
                bottomStart = outer,
                bottomEnd = outer
            )
            else -> RoundedCornerShape(inner)
        }
    }

    fun buttonGroupItemShape(index: Int, count: Int, selected: Boolean): Shape {
        if (selected || count <= 1) return CircleShape
        val inner = CornerSize(ClarityDimens.ButtonGroupInnerRadius)
        val outer = CornerSize(50)
        return when (index) {
            0 -> RoundedCornerShape(
                topStart = outer,
                bottomStart = outer,
                topEnd = inner,
                bottomEnd = inner
            )
            count - 1 -> RoundedCornerShape(
                topStart = inner,
                bottomStart = inner,
                topEnd = outer,
                bottomEnd = outer
            )
            else -> RoundedCornerShape(ClarityDimens.ButtonGroupInnerRadius)
        }
    }
}

private val EmeraldDarkScheme = darkColorScheme(
    primary = ClarityDarkPrimary,
    onPrimary = ClarityDarkOnPrimary,
    primaryContainer = ClarityDarkPrimaryContainer,
    onPrimaryContainer = ClarityDarkOnPrimaryContainer,
    secondary = ClarityDarkSecondary,
    onSecondary = ClarityDarkOnSecondary,
    secondaryContainer = ClarityDarkSecondaryContainer,
    onSecondaryContainer = ClarityDarkOnSecondaryContainer,
    tertiary = ClarityDarkTertiary,
    onTertiary = ClarityDarkOnTertiary,
    tertiaryContainer = ClarityDarkTertiaryContainer,
    onTertiaryContainer = ClarityDarkOnTertiaryContainer,
    background = ClarityDarkBackground,
    onBackground = ClarityDarkOnBackground,
    surface = ClarityDarkSurface,
    onSurface = ClarityDarkOnSurface,
    onSurfaceVariant = ClarityDarkOnSurfaceVariant,
    surfaceContainerLowest = ClarityDarkSurfaceContainerLowest,
    surfaceContainerLow = ClarityDarkSurfaceContainerLow,
    surfaceContainer = ClarityDarkSurfaceContainer,
    surfaceContainerHigh = ClarityDarkSurfaceContainerHigh,
    surfaceContainerHighest = ClarityDarkSurfaceContainerHighest,
    outline = ClarityDarkOutline,
    outlineVariant = ClarityDarkOutlineVariant,
    error = ClarityDarkError,
    onError = ClarityDarkOnError,
    errorContainer = ClarityDarkErrorContainer,
    onErrorContainer = ClarityDarkOnErrorContainer
)

private val EmeraldLightScheme = lightColorScheme(
    primary = ClarityLightPrimary,
    onPrimary = ClarityLightOnPrimary,
    primaryContainer = ClarityLightPrimaryContainer,
    onPrimaryContainer = ClarityLightOnPrimaryContainer,
    secondary = ClarityLightSecondary,
    onSecondary = ClarityLightOnSecondary,
    secondaryContainer = ClarityLightSecondaryContainer,
    onSecondaryContainer = ClarityLightOnSecondaryContainer,
    tertiary = ClarityLightTertiary,
    onTertiary = ClarityLightOnTertiary,
    tertiaryContainer = ClarityLightTertiaryContainer,
    onTertiaryContainer = ClarityLightOnTertiaryContainer,
    background = ClarityLightBackground,
    onBackground = ClarityLightOnBackground,
    surface = ClarityLightSurface,
    onSurface = ClarityLightOnSurface,
    onSurfaceVariant = ClarityLightOnSurfaceVariant,
    surfaceContainerLowest = ClarityLightSurfaceContainerLowest,
    surfaceContainerLow = ClarityLightSurfaceContainerLow,
    surfaceContainer = ClarityLightSurfaceContainer,
    surfaceContainerHigh = ClarityLightSurfaceContainerHigh,
    surfaceContainerHighest = ClarityLightSurfaceContainerHighest,
    outline = ClarityLightOutline,
    outlineVariant = ClarityLightOutlineVariant,
    error = ClarityLightError,
    onError = ClarityLightOnError,
    errorContainer = ClarityLightErrorContainer,
    onErrorContainer = ClarityLightOnErrorContainer
)

private val CobaltDarkScheme = darkColorScheme(
    primary = CobaltDarkPrimary,
    onPrimary = CobaltDarkOnPrimary,
    primaryContainer = CobaltDarkPrimaryContainer,
    onPrimaryContainer = CobaltDarkOnPrimaryContainer,
    secondary = CobaltDarkSecondary,
    onSecondary = CobaltDarkOnSecondary,
    secondaryContainer = CobaltDarkSecondaryContainer,
    onSecondaryContainer = CobaltDarkOnSecondaryContainer,
    tertiary = CobaltDarkTertiary,
    onTertiary = CobaltDarkOnTertiary,
    tertiaryContainer = CobaltDarkTertiaryContainer,
    onTertiaryContainer = CobaltDarkOnTertiaryContainer,
    background = CobaltDarkBackground,
    onBackground = CobaltDarkOnBackground,
    surface = CobaltDarkSurface,
    onSurface = CobaltDarkOnSurface,
    onSurfaceVariant = CobaltDarkOnSurfaceVariant,
    surfaceContainerLowest = CobaltDarkSurfaceContainerLowest,
    surfaceContainerLow = CobaltDarkSurfaceContainerLow,
    surfaceContainer = CobaltDarkSurfaceContainer,
    surfaceContainerHigh = CobaltDarkSurfaceContainerHigh,
    surfaceContainerHighest = CobaltDarkSurfaceContainerHighest,
    outline = CobaltDarkOutline,
    outlineVariant = CobaltDarkOutlineVariant,
    error = CobaltDarkError,
    onError = CobaltDarkOnError,
    errorContainer = CobaltDarkErrorContainer,
    onErrorContainer = CobaltDarkOnErrorContainer
)

private val CobaltLightScheme = lightColorScheme(
    primary = CobaltLightPrimary,
    onPrimary = CobaltLightOnPrimary,
    primaryContainer = CobaltLightPrimaryContainer,
    onPrimaryContainer = CobaltLightOnPrimaryContainer,
    secondary = CobaltLightSecondary,
    onSecondary = CobaltLightOnSecondary,
    secondaryContainer = CobaltLightSecondaryContainer,
    onSecondaryContainer = CobaltLightOnSecondaryContainer,
    tertiary = CobaltLightTertiary,
    onTertiary = CobaltLightOnTertiary,
    tertiaryContainer = CobaltLightTertiaryContainer,
    onTertiaryContainer = CobaltLightOnTertiaryContainer,
    background = CobaltLightBackground,
    onBackground = CobaltLightOnBackground,
    surface = CobaltLightSurface,
    onSurface = CobaltLightOnSurface,
    onSurfaceVariant = CobaltLightOnSurfaceVariant,
    surfaceContainerLowest = CobaltLightSurfaceContainerLowest,
    surfaceContainerLow = CobaltLightSurfaceContainerLow,
    surfaceContainer = CobaltLightSurfaceContainer,
    surfaceContainerHigh = CobaltLightSurfaceContainerHigh,
    surfaceContainerHighest = CobaltLightSurfaceContainerHighest,
    outline = CobaltLightOutline,
    outlineVariant = CobaltLightOutlineVariant,
    error = CobaltLightError,
    onError = CobaltLightOnError,
    errorContainer = CobaltLightErrorContainer,
    onErrorContainer = CobaltLightOnErrorContainer
)

private val TealDarkScheme = darkColorScheme(
    primary = TealDarkPrimary,
    onPrimary = TealDarkOnPrimary,
    primaryContainer = TealDarkPrimaryContainer,
    onPrimaryContainer = TealDarkOnPrimaryContainer,
    secondary = TealDarkSecondary,
    onSecondary = TealDarkOnSecondary,
    secondaryContainer = TealDarkSecondaryContainer,
    onSecondaryContainer = TealDarkOnSecondaryContainer,
    tertiary = TealDarkTertiary,
    onTertiary = TealDarkOnTertiary,
    tertiaryContainer = TealDarkTertiaryContainer,
    onTertiaryContainer = TealDarkOnTertiaryContainer,
    background = TealDarkBackground,
    onBackground = TealDarkOnBackground,
    surface = TealDarkSurface,
    onSurface = TealDarkOnSurface,
    onSurfaceVariant = TealDarkOnSurfaceVariant,
    surfaceContainerLowest = TealDarkSurfaceContainerLowest,
    surfaceContainerLow = TealDarkSurfaceContainerLow,
    surfaceContainer = TealDarkSurfaceContainer,
    surfaceContainerHigh = TealDarkSurfaceContainerHigh,
    surfaceContainerHighest = TealDarkSurfaceContainerHighest,
    outline = TealDarkOutline,
    outlineVariant = TealDarkOutlineVariant,
    error = TealDarkError,
    onError = TealDarkOnError,
    errorContainer = TealDarkErrorContainer,
    onErrorContainer = TealDarkOnErrorContainer
)

private val TealLightScheme = lightColorScheme(
    primary = TealLightPrimary,
    onPrimary = TealLightOnPrimary,
    primaryContainer = TealLightPrimaryContainer,
    onPrimaryContainer = TealLightOnPrimaryContainer,
    secondary = TealLightSecondary,
    onSecondary = TealLightOnSecondary,
    secondaryContainer = TealLightSecondaryContainer,
    onSecondaryContainer = TealLightOnSecondaryContainer,
    tertiary = TealLightTertiary,
    onTertiary = TealLightOnTertiary,
    tertiaryContainer = TealLightTertiaryContainer,
    onTertiaryContainer = TealLightOnTertiaryContainer,
    background = TealLightBackground,
    onBackground = TealLightOnBackground,
    surface = TealLightSurface,
    onSurface = TealLightOnSurface,
    onSurfaceVariant = TealLightOnSurfaceVariant,
    surfaceContainerLowest = TealLightSurfaceContainerLowest,
    surfaceContainerLow = TealLightSurfaceContainerLow,
    surfaceContainer = TealLightSurfaceContainer,
    surfaceContainerHigh = TealLightSurfaceContainerHigh,
    surfaceContainerHighest = TealLightSurfaceContainerHighest,
    outline = TealLightOutline,
    outlineVariant = TealLightOutlineVariant,
    error = TealLightError,
    onError = TealLightOnError,
    errorContainer = TealLightErrorContainer,
    onErrorContainer = TealLightOnErrorContainer
)

private val TerracottaDarkScheme = darkColorScheme(
    primary = TerracottaDarkPrimary,
    onPrimary = TerracottaDarkOnPrimary,
    primaryContainer = TerracottaDarkPrimaryContainer,
    onPrimaryContainer = TerracottaDarkOnPrimaryContainer,
    secondary = TerracottaDarkSecondary,
    onSecondary = TerracottaDarkOnSecondary,
    secondaryContainer = TerracottaDarkSecondaryContainer,
    onSecondaryContainer = TerracottaDarkOnSecondaryContainer,
    tertiary = TerracottaDarkTertiary,
    onTertiary = TerracottaDarkOnTertiary,
    tertiaryContainer = TerracottaDarkTertiaryContainer,
    onTertiaryContainer = TerracottaDarkOnTertiaryContainer,
    background = TerracottaDarkBackground,
    onBackground = TerracottaDarkOnBackground,
    surface = TerracottaDarkSurface,
    onSurface = TerracottaDarkOnSurface,
    onSurfaceVariant = TerracottaDarkOnSurfaceVariant,
    surfaceContainerLowest = TerracottaDarkSurfaceContainerLowest,
    surfaceContainerLow = TerracottaDarkSurfaceContainerLow,
    surfaceContainer = TerracottaDarkSurfaceContainer,
    surfaceContainerHigh = TerracottaDarkSurfaceContainerHigh,
    surfaceContainerHighest = TerracottaDarkSurfaceContainerHighest,
    outline = TerracottaDarkOutline,
    outlineVariant = TerracottaDarkOutlineVariant,
    error = TerracottaDarkError,
    onError = TerracottaDarkOnError,
    errorContainer = TerracottaDarkErrorContainer,
    onErrorContainer = TerracottaDarkOnErrorContainer
)

private val TerracottaLightScheme = lightColorScheme(
    primary = TerracottaLightPrimary,
    onPrimary = TerracottaLightOnPrimary,
    primaryContainer = TerracottaLightPrimaryContainer,
    onPrimaryContainer = TerracottaLightOnPrimaryContainer,
    secondary = TerracottaLightSecondary,
    onSecondary = TerracottaLightOnSecondary,
    secondaryContainer = TerracottaLightSecondaryContainer,
    onSecondaryContainer = TerracottaLightOnSecondaryContainer,
    tertiary = TerracottaLightTertiary,
    onTertiary = TerracottaLightOnTertiary,
    tertiaryContainer = TerracottaLightTertiaryContainer,
    onTertiaryContainer = TerracottaLightOnTertiaryContainer,
    background = TerracottaLightBackground,
    onBackground = TerracottaLightOnBackground,
    surface = TerracottaLightSurface,
    onSurface = TerracottaLightOnSurface,
    onSurfaceVariant = TerracottaLightOnSurfaceVariant,
    surfaceContainerLowest = TerracottaLightSurfaceContainerLowest,
    surfaceContainerLow = TerracottaLightSurfaceContainerLow,
    surfaceContainer = TerracottaLightSurfaceContainer,
    surfaceContainerHigh = TerracottaLightSurfaceContainerHigh,
    surfaceContainerHighest = TerracottaLightSurfaceContainerHighest,
    outline = TerracottaLightOutline,
    outlineVariant = TerracottaLightOutlineVariant,
    error = TerracottaLightError,
    onError = TerracottaLightOnError,
    errorContainer = TerracottaLightErrorContainer,
    onErrorContainer = TerracottaLightOnErrorContainer
)

private val PlumDarkScheme = darkColorScheme(
    primary = PlumDarkPrimary,
    onPrimary = PlumDarkOnPrimary,
    primaryContainer = PlumDarkPrimaryContainer,
    onPrimaryContainer = PlumDarkOnPrimaryContainer,
    secondary = PlumDarkSecondary,
    onSecondary = PlumDarkOnSecondary,
    secondaryContainer = PlumDarkSecondaryContainer,
    onSecondaryContainer = PlumDarkOnSecondaryContainer,
    tertiary = PlumDarkTertiary,
    onTertiary = PlumDarkOnTertiary,
    tertiaryContainer = PlumDarkTertiaryContainer,
    onTertiaryContainer = PlumDarkOnTertiaryContainer,
    background = PlumDarkBackground,
    onBackground = PlumDarkOnBackground,
    surface = PlumDarkSurface,
    onSurface = PlumDarkOnSurface,
    onSurfaceVariant = PlumDarkOnSurfaceVariant,
    surfaceContainerLowest = PlumDarkSurfaceContainerLowest,
    surfaceContainerLow = PlumDarkSurfaceContainerLow,
    surfaceContainer = PlumDarkSurfaceContainer,
    surfaceContainerHigh = PlumDarkSurfaceContainerHigh,
    surfaceContainerHighest = PlumDarkSurfaceContainerHighest,
    outline = PlumDarkOutline,
    outlineVariant = PlumDarkOutlineVariant,
    error = PlumDarkError,
    onError = PlumDarkOnError,
    errorContainer = PlumDarkErrorContainer,
    onErrorContainer = PlumDarkOnErrorContainer
)

private val PlumLightScheme = lightColorScheme(
    primary = PlumLightPrimary,
    onPrimary = PlumLightOnPrimary,
    primaryContainer = PlumLightPrimaryContainer,
    onPrimaryContainer = PlumLightOnPrimaryContainer,
    secondary = PlumLightSecondary,
    onSecondary = PlumLightOnSecondary,
    secondaryContainer = PlumLightSecondaryContainer,
    onSecondaryContainer = PlumLightOnSecondaryContainer,
    tertiary = PlumLightTertiary,
    onTertiary = PlumLightOnTertiary,
    tertiaryContainer = PlumLightTertiaryContainer,
    onTertiaryContainer = PlumLightOnTertiaryContainer,
    background = PlumLightBackground,
    onBackground = PlumLightOnBackground,
    surface = PlumLightSurface,
    onSurface = PlumLightOnSurface,
    onSurfaceVariant = PlumLightOnSurfaceVariant,
    surfaceContainerLowest = PlumLightSurfaceContainerLowest,
    surfaceContainerLow = PlumLightSurfaceContainerLow,
    surfaceContainer = PlumLightSurfaceContainer,
    surfaceContainerHigh = PlumLightSurfaceContainerHigh,
    surfaceContainerHighest = PlumLightSurfaceContainerHighest,
    outline = PlumLightOutline,
    outlineVariant = PlumLightOutlineVariant,
    error = PlumLightError,
    onError = PlumLightOnError,
    errorContainer = PlumLightErrorContainer,
    onErrorContainer = PlumLightOnErrorContainer
)

fun ClarityThemePalette.toColorScheme(darkTheme: Boolean): ColorScheme = when (this) {
    ClarityThemePalette.EMERALD -> if (darkTheme) EmeraldDarkScheme else EmeraldLightScheme
    ClarityThemePalette.COBALT -> if (darkTheme) CobaltDarkScheme else CobaltLightScheme
    ClarityThemePalette.TEAL -> if (darkTheme) TealDarkScheme else TealLightScheme
    ClarityThemePalette.TERRACOTTA -> if (darkTheme) TerracottaDarkScheme else TerracottaLightScheme
    ClarityThemePalette.PLUM -> if (darkTheme) PlumDarkScheme else PlumLightScheme
}

@Composable
fun BrowserTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    palette: ClarityThemePalette = ClarityThemePalette.EMERALD,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> palette.toColorScheme(darkTheme)
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}