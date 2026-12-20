package app.calmly.study.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

@Composable
fun CalmlyTheme(
    useDynamicColor: Boolean = true,
    pastelPaletteIndex: Int = 0,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val accent = CalmlyPastels.accentFor(pastelPaletteIndex)
    val softContainer = CalmlyPastels.cardTint(pastelPaletteIndex, darkTheme)

    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> darkColorScheme(
            primary = Color(0xFFCBBFFF).takeIf { pastelPaletteIndex == 0 } ?: accent,
            onPrimary = Color(0xFF1F1836),
            primaryContainer = softContainer,
            onPrimaryContainer = InkDark,
            secondary = CalmlyPastels.MintCard,
            secondaryContainer = CalmlyPastels.DarkMintCard,
            background = SurfaceDark,
            onBackground = InkDark,
            surface = SurfaceDark,
            onSurface = InkDark,
            surfaceContainerLow = SurfaceContainerDark,
            surfaceContainer = Color(0xFF282438),
            onSurfaceVariant = InkMutedDark,
        )

        else -> lightColorScheme(
            primary = accent,
            onPrimary = Color.White,
            primaryContainer = softContainer,
            onPrimaryContainer = InkLight,
            secondary = CalmlyPastels.MintAccent,
            secondaryContainer = CalmlyPastels.MintCard,
            onSecondaryContainer = InkLight,
            tertiary = CalmlyPastels.PeachAccent,
            tertiaryContainer = CalmlyPastels.PeachCard,
            background = SurfaceLight,
            onBackground = InkLight,
            surface = SurfaceLight,
            onSurface = InkLight,
            surfaceContainerLow = Color(0xFFF6F4FC),
            surfaceContainer = Color(0xFFEEEAF7),
            onSurfaceVariant = InkMutedLight,
        )
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = CalmlyTypography,
        content = content,
    )
}
