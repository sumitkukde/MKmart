package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class SemanticColors(
    val profit: Color = Emerald500,
    val profitDark: Color = Emerald700,
    val profitSoft: Color = EmeraldSoft,
    val profitBorder: Color = EmeraldBorder,
    val warning: Color = Amber500,
    val warningDark: Color = Amber700,
    val warningSoft: Color = AmberSoft,
    val warningBorder: Color = AmberBorder,
    val danger: Color = Coral500,
    val dangerDark: Color = Coral700,
    val dangerSoft: Color = CoralSoft,
    val dangerBorder: Color = CoralBorder,
    val border: Color = BorderSlate,
    val borderStrong: Color = BorderStrong,
    val surfaceMuted: Color = SurfaceMuted,
    val surfaceSubtle: Color = SoftSlate,
    val royalSoft: Color = RoyalBlueSoft,
    val royalBorder: Color = RoyalBlueBorder
)

val LocalSemanticColors = staticCompositionLocalOf { SemanticColors() }

val SuperMartLightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = PureWhite,
    primaryContainer = RoyalBlueSoft,
    onPrimaryContainer = RoyalBlueDark,
    secondary = Emerald500,
    onSecondary = PureWhite,
    secondaryContainer = EmeraldSoft,
    onSecondaryContainer = Emerald700,
    tertiary = Amber500,
    onTertiary = PureWhite,
    tertiaryContainer = AmberSoft,
    onTertiaryContainer = Amber700,
    error = Coral500,
    onError = PureWhite,
    errorContainer = CoralSoft,
    onErrorContainer = Coral700,
    background = SoftSlate,
    onBackground = Slate900,
    surface = PureWhite,
    onSurface = Slate900,
    surfaceVariant = SurfaceMuted,
    onSurfaceVariant = Slate500,
    outline = BorderSlate,
    outlineVariant = BorderStrong
)

val AppShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

object SuperMartTheme {
    val semantic: SemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSemanticColors.current
}

@Composable
fun AToZSuperMartTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
                WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = true
            }
        }
    }

    CompositionLocalProvider(LocalSemanticColors provides SemanticColors()) {
        MaterialTheme(
            colorScheme = SuperMartLightColorScheme,
            typography = AppTypography,
            shapes = AppShapes,
            content = content
        )
    }
}
