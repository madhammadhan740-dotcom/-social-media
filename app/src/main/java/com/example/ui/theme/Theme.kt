package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DuskSandLight = androidx.compose.ui.graphics.Color(0xFFF1EBE4)

private val DarkColorScheme = darkColorScheme(
    primary = EditorialPrimaryDark,
    secondary = EditorialSecondaryDark,
    tertiary = EditorialTertiaryDark,
    background = EditorialBgDark,
    surface = EditorialSurfaceDark,
    onPrimary = EditorialBgDark,
    onSecondary = EditorialBgDark,
    onTertiary = EditorialBgDark,
    onBackground = EditorialTextDark,
    onSurface = EditorialTextDark,
    primaryContainer = EditorialPrimaryContainerDark,
    onPrimaryContainer = EditorialOnPrimaryContainerDark,
    secondaryContainer = EditorialSecondaryContainerDark,
    onSecondaryContainer = EditorialOnSecondaryContainerDark,
    surfaceVariant = EditorialSurfaceVariantDark,
    onSurfaceVariant = EditorialOnSurfaceVariantDark
)

private val LightColorScheme = lightColorScheme(
    primary = EditorialPrimaryLight,
    secondary = EditorialSecondaryLight,
    tertiary = EditorialTertiaryLight,
    background = EditorialBgLight,
    surface = EditorialSurfaceLight,
    onPrimary = EditorialBgLight,
    onSecondary = EditorialBgLight,
    onTertiary = EditorialBgLight,
    onBackground = EditorialTextLight,
    onSurface = EditorialTextLight,
    primaryContainer = EditorialPrimaryContainerLight,
    onPrimaryContainer = EditorialOnPrimaryContainerLight,
    secondaryContainer = EditorialSecondaryContainerLight,
    onSecondaryContainer = EditorialOnSecondaryContainerLight,
    surfaceVariant = EditorialSurfaceVariantLight,
    onSurfaceVariant = EditorialOnSurfaceVariantLight
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false, // Set to false to enforce our high-quality custom theme colors
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
