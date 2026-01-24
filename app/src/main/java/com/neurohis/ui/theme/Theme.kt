package com.neurohis.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/**
 * NeuroHIS Theme
 * 
 * Material Design 3 theme customized for clinical environments.
 * Dark mode is optimized for low-light conditions (ER, ICU).
 */

private val DarkColorScheme = darkColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = PrimaryDark,
    onPrimaryContainer = OnPrimary,
    
    secondary = Secondary,
    onSecondary = OnSecondary,
    secondaryContainer = SecondaryDark,
    onSecondaryContainer = OnSecondary,
    
    tertiary = Tertiary,
    onTertiary = OnTertiary,
    tertiaryContainer = TertiaryDark,
    onTertiaryContainer = OnTertiary,
    
    background = Background,
    onBackground = OnBackground,
    
    surface = Surface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurface,
    
    error = ClinicalColors.Critical,
    onError = ClinicalColors.OnCritical,
    errorContainer = ClinicalColors.CriticalContainer,
    onErrorContainer = ClinicalColors.OnCritical,
    
    outline = OnSurface.copy(alpha = 0.3f),
    outlineVariant = OnSurface.copy(alpha = 0.15f)
)

private val LightColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = PrimaryLight,
    onPrimaryContainer = PrimaryDark,
    
    secondary = Secondary,
    onSecondary = OnSecondary,
    secondaryContainer = SecondaryLight,
    onSecondaryContainer = SecondaryDark,
    
    tertiary = Tertiary,
    onTertiary = OnTertiary,
    tertiaryContainer = TertiaryLight,
    onTertiaryContainer = TertiaryDark,
    
    background = BackgroundLight,
    onBackground = OnBackgroundLight,
    
    surface = SurfaceLight,
    onSurface = OnSurfaceLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = OnSurfaceLight,
    
    error = ClinicalColors.Critical,
    onError = ClinicalColors.OnCritical,
    errorContainer = ClinicalColors.CriticalContainer.copy(alpha = 0.3f),
    onErrorContainer = ClinicalColors.Critical,
    
    outline = OnSurfaceLight.copy(alpha = 0.3f),
    outlineVariant = OnSurfaceLight.copy(alpha = 0.15f)
)

@Composable
fun NeuroHISTheme(
    darkTheme: Boolean = false, // Enforce Light Theme as requested
    content: @Composable () -> Unit
) {
    val colorScheme = LightColorScheme // Always use light scheme
    
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = colorScheme.background.toArgb()
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        shapes = ClinicalShapes,
        content = content
    )
}
