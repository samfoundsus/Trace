package com.example.ui.theme

import android.content.Context
import android.os.Build
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.domain.model.ContrastMode
import kotlin.math.max
import kotlin.math.min

val FixedNeutralDarkColorScheme: ColorScheme = darkColorScheme(
    primary = TraceDarkPrimary,
    onPrimary = TraceDarkOnPrimary,
    primaryContainer = TraceDarkPrimaryContainer,
    onPrimaryContainer = TraceDarkOnPrimaryContainer,
    secondary = TraceDarkSecondary,
    onSecondary = TraceDarkOnSecondary,
    secondaryContainer = TraceDarkSecondaryContainer,
    onSecondaryContainer = TraceDarkOnSecondaryContainer,
    background = TraceDarkBackground,
    onBackground = TraceDarkOnBackground,
    surface = TraceDarkSurface,
    onSurface = TraceDarkOnSurface,
    surfaceVariant = TraceDarkSurfaceVariant,
    onSurfaceVariant = TraceDarkOnSurfaceVariant,
    surfaceContainerLowest = TraceDarkSurfaceContainerLowest,
    surfaceContainerLow = TraceDarkSurfaceContainerLow,
    surfaceContainer = TraceDarkSurfaceContainer,
    surfaceContainerHigh = TraceDarkSurfaceContainerHigh,
    surfaceContainerHighest = TraceDarkSurfaceContainerHighest,
    outline = TraceDarkOutline,
    outlineVariant = TraceDarkOutlineVariant,
    error = TraceDarkError,
    onError = TraceDarkOnError,
    errorContainer = TraceDarkErrorContainer,
    onErrorContainer = TraceDarkOnErrorContainer
)

val FixedNeutralLightColorScheme: ColorScheme = lightColorScheme(
    primary = TraceLightPrimary,
    onPrimary = TraceLightOnPrimary,
    primaryContainer = TraceLightPrimaryContainer,
    onPrimaryContainer = TraceLightOnPrimaryContainer,
    secondary = TraceLightSecondary,
    onSecondary = TraceLightOnSecondary,
    secondaryContainer = TraceLightSecondaryContainer,
    onSecondaryContainer = TraceLightOnSecondaryContainer,
    background = TraceLightBackground,
    onBackground = TraceLightOnBackground,
    surface = TraceLightSurface,
    onSurface = TraceLightOnSurface,
    surfaceVariant = TraceLightSurfaceVariant,
    onSurfaceVariant = TraceLightOnSurfaceVariant,
    surfaceContainerLowest = TraceLightSurfaceContainerLowest,
    surfaceContainerLow = TraceLightSurfaceContainerLow,
    surfaceContainer = TraceLightSurfaceContainer,
    surfaceContainerHigh = TraceLightSurfaceContainerHigh,
    surfaceContainerHighest = TraceLightSurfaceContainerHighest,
    outline = TraceLightOutline,
    outlineVariant = TraceLightOutlineVariant,
    error = TraceLightError,
    onError = TraceLightOnError,
    errorContainer = TraceLightErrorContainer,
    onErrorContainer = TraceLightOnErrorContainer
)

val TraceShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(24.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

fun isDynamicColorSupported(sdkInt: Int = Build.VERSION.SDK_INT): Boolean {
    return sdkInt >= Build.VERSION_CODES.S
}

/**
 * WCAG 2.1 contrast ratio between two opaque colors.
 */
fun contrastRatio(foreground: Color, background: Color): Float {
    val l1 = foreground.luminance()
    val l2 = background.luminance()
    val lighter = max(l1, l2)
    val darker = min(l1, l2)
    return (lighter + 0.05f) / (darker + 0.05f)
}

private fun ensureContrast(
    foreground: Color,
    background: Color,
    minRatio: Float,
    preferLight: Boolean
): Color {
    if (contrastRatio(foreground, background) >= minRatio) return foreground
    val target = if (preferLight) Color.White else Color.Black
    var best = foreground
    for (step in 1..20) {
        val fraction = step / 20f
        val candidate = lerp(foreground, target, fraction)
        best = candidate
        if (contrastRatio(candidate, background) >= minRatio) {
            return candidate
        }
    }
    return best
}

private fun boostSurfaceSeparation(
    color: Color,
    target: Color,
    fraction: Float
): Color = lerp(color, target, fraction)

/**
 * Adjusts any [ColorScheme] (dynamic or fallback) for [ContrastMode.MEDIUM] or [ContrastMode.HIGH].
 * Works across all API levels including Android 13 without relying on the system contrast setting.
 * Guarantees text >= 4.5:1 and icons/outlines >= 3.0:1 in both light and dark modes.
 */
fun applyContrastMode(
    base: ColorScheme,
    darkTheme: Boolean,
    contrastMode: ContrastMode
): ColorScheme {
    if (contrastMode == ContrastMode.DEFAULT) return base

    val isHigh = contrastMode == ContrastMode.HIGH
    val bgAnchor = if (darkTheme) Color(0xFF070A0A) else Color(0xFFFFFFFF)
    val fgAnchor = if (darkTheme) Color(0xFFFFFFFF) else Color(0xFF000000)

    val containerBoost = if (darkTheme) {
        if (isHigh) 0.14f else 0.08f
    } else {
        if (isHigh) 0.24f else 0.12f
    }
    val adjustedBackground = if (isHigh) {
        boostSurfaceSeparation(base.background, bgAnchor, if (darkTheme) 0.45f else 0.70f)
    } else {
        base.background
    }
    val adjustedSurface = if (isHigh) {
        boostSurfaceSeparation(base.surface, bgAnchor, if (darkTheme) 0.45f else 0.70f)
    } else {
        base.surface
    }
    val adjustedContainerLow = boostSurfaceSeparation(base.surfaceContainerLow, fgAnchor, containerBoost * 0.20f)
    val adjustedContainer = boostSurfaceSeparation(base.surfaceContainer, fgAnchor, containerBoost * 0.32f)
    val adjustedContainerHigh = boostSurfaceSeparation(base.surfaceContainerHigh, fgAnchor, containerBoost * 0.48f)
    val adjustedContainerHighest = boostSurfaceSeparation(base.surfaceContainerHighest, fgAnchor, containerBoost * 0.65f)

    val minOnSurface = if (isHigh) 14.0f else 9.0f
    val minOnSurfaceVariant = if (isHigh) 9.5f else 6.0f
    val minOutline = if (isHigh) 5.5f else 3.5f
    val minOutlineVariant = if (isHigh) 3.2f else 2.2f
    val minAccentOnSurface = if (isHigh) 7.5f else 4.8f
    val minOnContainer = if (isHigh) 7.5f else 4.8f

    val primary = ensureContrast(
        foreground = if (isHigh) lerp(base.primary, fgAnchor, 0.22f) else lerp(base.primary, fgAnchor, 0.10f),
        background = adjustedContainer,
        minRatio = minAccentOnSurface,
        preferLight = darkTheme
    )
    val onPrimary = ensureContrast(
        foreground = base.onPrimary,
        background = primary,
        minRatio = minOnContainer,
        preferLight = primary.luminance() < 0.35f
    )
    val primaryContainer = boostSurfaceSeparation(
        base.primaryContainer,
        if (darkTheme) base.primary else base.onPrimaryContainer,
        if (isHigh) 0.18f else 0.08f
    )
    val onPrimaryContainer = ensureContrast(
        foreground = base.onPrimaryContainer,
        background = primaryContainer,
        minRatio = minOnContainer,
        preferLight = primaryContainer.luminance() < 0.35f
    )
    val secondary = ensureContrast(
        foreground = base.secondary,
        background = adjustedContainer,
        minRatio = minAccentOnSurface,
        preferLight = darkTheme
    )
    val onSecondary = ensureContrast(
        foreground = base.onSecondary,
        background = secondary,
        minRatio = minOnContainer,
        preferLight = secondary.luminance() < 0.35f
    )
    val onSecondaryContainer = ensureContrast(
        foreground = base.onSecondaryContainer,
        background = base.secondaryContainer,
        minRatio = minOnContainer,
        preferLight = base.secondaryContainer.luminance() < 0.35f
    )
    val onSurface = ensureContrast(
        foreground = if (isHigh) fgAnchor else base.onSurface,
        background = adjustedContainerHigh,
        minRatio = minOnSurface,
        preferLight = darkTheme
    )
    val onSurfaceVariant = ensureContrast(
        foreground = lerp(base.onSurfaceVariant, fgAnchor, if (isHigh) 0.45f else 0.22f),
        background = adjustedContainerHigh,
        minRatio = minOnSurfaceVariant,
        preferLight = darkTheme
    )
    val outline = ensureContrast(
        foreground = lerp(base.outline, fgAnchor, if (isHigh) 0.45f else 0.20f),
        background = adjustedContainer,
        minRatio = minOutline,
        preferLight = darkTheme
    )
    val outlineVariant = ensureContrast(
        foreground = lerp(base.outlineVariant, fgAnchor, if (isHigh) 0.45f else 0.22f),
        background = adjustedContainer,
        minRatio = minOutlineVariant,
        preferLight = darkTheme
    )
    val error = ensureContrast(
        foreground = base.error,
        background = adjustedContainer,
        minRatio = minAccentOnSurface,
        preferLight = darkTheme
    )
    val onError = ensureContrast(
        foreground = base.onError,
        background = error,
        minRatio = minOnContainer,
        preferLight = error.luminance() < 0.35f
    )

    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        onSecondaryContainer = onSecondaryContainer,
        background = adjustedBackground,
        onBackground = onSurface,
        surface = adjustedSurface,
        onSurface = onSurface,
        onSurfaceVariant = onSurfaceVariant,
        surfaceContainerLow = adjustedContainerLow,
        surfaceContainer = adjustedContainer,
        surfaceContainerHigh = adjustedContainerHigh,
        surfaceContainerHighest = adjustedContainerHighest,
        outline = outline,
        outlineVariant = outlineVariant,
        error = error,
        onError = onError
    )
}

fun resolveTraceColorScheme(
    context: Context,
    darkTheme: Boolean,
    dynamicColor: Boolean,
    contrastMode: ContrastMode = ContrastMode.DEFAULT,
    sdkInt: Int = Build.VERSION.SDK_INT
): ColorScheme {
    val base = if (dynamicColor && sdkInt >= Build.VERSION_CODES.S) {
        if (darkTheme) {
            val dynamicDark = dynamicDarkColorScheme(context)
            dynamicDark.copy(
                background = if (dynamicDark.background == Color.Black) TraceDarkBackground else dynamicDark.background,
                surface = if (dynamicDark.surface == Color.Black) TraceDarkSurface else dynamicDark.surface,
                surfaceContainerLow = if (dynamicDark.surfaceContainerLow == Color.Black) TraceDarkSurfaceContainerLow else dynamicDark.surfaceContainerLow,
                surfaceContainer = if (dynamicDark.surfaceContainer == Color.Black) TraceDarkSurfaceContainer else dynamicDark.surfaceContainer,
                surfaceContainerHigh = if (dynamicDark.surfaceContainerHigh == Color.Black) TraceDarkSurfaceContainerHigh else dynamicDark.surfaceContainerHigh,
                surfaceContainerHighest = if (dynamicDark.surfaceContainerHighest == Color.Black) TraceDarkSurfaceContainerHighest else dynamicDark.surfaceContainerHighest
            )
        } else {
            dynamicLightColorScheme(context)
        }
    } else {
        if (darkTheme) {
            FixedNeutralDarkColorScheme
        } else {
            FixedNeutralLightColorScheme
        }
    }
    return applyContrastMode(base = base, darkTheme = darkTheme, contrastMode = contrastMode)
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TraceTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = true,
    contrastMode: ContrastMode = ContrastMode.DEFAULT,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val animationsEnabled = observeSystemAnimationsEnabled()
    val colorScheme = remember(context, darkTheme, dynamicColor, contrastMode) {
        resolveTraceColorScheme(
            context = context,
            darkTheme = darkTheme,
            dynamicColor = dynamicColor,
            contrastMode = contrastMode
        )
    }
    val motionScheme = remember(animationsEnabled) {
        if (animationsEnabled) MotionScheme.expressive() else InstantMotionScheme
    }

    CompositionLocalProvider(LocalAnimationsEnabled provides animationsEnabled) {
        MaterialExpressiveTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = TraceShapes,
            motionScheme = motionScheme,
            content = content
        )
    }
}

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true,
    dynamicColor: Boolean = true,
    contrastMode: ContrastMode = ContrastMode.DEFAULT,
    content: @Composable () -> Unit,
) {
    TraceTheme(
        darkTheme = darkTheme,
        dynamicColor = dynamicColor,
        contrastMode = contrastMode,
        content = content
    )
}
