package com.openbeat.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.openbeat.app.R
import com.openbeat.app.data.ThemeChoice

val LocalPalette = staticCompositionLocalOf { Ember }

@Composable
fun isDark(choice: ThemeChoice): Boolean = when (choice) {
    ThemeChoice.SYSTEM -> isSystemInDarkTheme()
    ThemeChoice.LIGHT -> false
    ThemeChoice.DARK -> true
}

@Composable
fun OpenBeatTheme(dark: Boolean, content: @Composable () -> Unit) {
    val palette = if (dark) Ember else Lilac
    CompositionLocalProvider(LocalPalette provides palette) {
        MaterialTheme(
            colorScheme = palette.toColorScheme(dark),
            typography = AppTypography,
            content = content,
        )
    }
}

/** Tells the standard Material buttons, fields and dialogs to use our colours. */
private fun Palette.toColorScheme(dark: Boolean): ColorScheme {
    val base = if (dark) darkColorScheme() else lightColorScheme()
    return base.copy(
        primary = accent,
        onPrimary = onAccent,
        primaryContainer = bar,
        onPrimaryContainer = text,
        secondaryContainer = bar,
        onSecondaryContainer = text,
        background = background,
        onBackground = text,
        surface = background,
        onSurface = text,
        surfaceVariant = surface,
        onSurfaceVariant = muted,
        surfaceContainerLowest = sheet,
        surfaceContainerLow = sheet,
        surfaceContainer = sheet,
        surfaceContainerHigh = sheet,
        surfaceContainerHighest = surface,
        outline = muted,
        outlineVariant = handle,
        error = error,
    )
}

// Manrope is one file that can draw every weight. Hindi text falls back to the phone's font.
@OptIn(ExperimentalTextApi::class)
private fun manrope(weight: FontWeight) = Font(
    R.font.manrope,
    weight = weight,
    variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
)

private val Manrope = FontFamily(
    manrope(FontWeight.Normal),
    manrope(FontWeight.Medium),
    manrope(FontWeight.SemiBold),
    manrope(FontWeight.Bold),
    manrope(FontWeight.ExtraBold),
)

private val AppTypography = Typography().run {
    fun TextStyle.app(weight: FontWeight = fontWeight ?: FontWeight.Normal) =
        copy(fontFamily = Manrope, fontWeight = weight)
    copy(
        headlineMedium = headlineMedium.app(FontWeight.ExtraBold),
        headlineSmall = headlineSmall.app(FontWeight.ExtraBold),
        titleLarge = titleLarge.app(FontWeight.ExtraBold),
        titleMedium = titleMedium.app(FontWeight.ExtraBold),
        titleSmall = titleSmall.app(FontWeight.Bold),
        bodyLarge = bodyLarge.app(FontWeight.Bold),
        bodyMedium = bodyMedium.app(FontWeight.Medium),
        bodySmall = bodySmall.app(FontWeight.Medium),
        labelLarge = labelLarge.app(FontWeight.Bold),
        labelMedium = labelMedium.app(FontWeight.Bold),
        labelSmall = labelSmall.app(FontWeight.Bold),
    )
}
