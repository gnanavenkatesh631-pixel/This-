package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val LightAtelierColorScheme = lightColorScheme(
    primary = EspressoPrimary,
    onPrimary = OnEspresso,
    primaryContainer = WarmSandContainer,
    onPrimaryContainer = OnWarmSand,
    secondary = CognacAccent,
    onSecondary = OnCognac,
    secondaryContainer = ChampagneContainer,
    onSecondaryContainer = OnChampagne,
    tertiary = SuccessSage,
    onTertiary = OnEspresso,
    tertiaryContainer = SuccessSageContainer,
    onTertiaryContainer = SuccessSage,
    background = CreamBackground,
    onBackground = CharcoalText,
    surface = IvorySurface,
    onSurface = CharcoalText,
    surfaceVariant = LinenSurfaceVariant,
    onSurfaceVariant = MutedUmber,
    surfaceContainerLowest = IvorySurface,
    surfaceContainerLow = CreamBackground,
    surfaceContainer = LinenSurfaceVariant,
    surfaceContainerHigh = WarmSandContainer,
    surfaceContainerHighest = ChampagneContainer,
    outline = TaupeOutline,
    outlineVariant = TaupeOutlineVariant,
    error = ErrorRust,
    onError = OnEspresso,
    errorContainer = ErrorRustContainer,
    onErrorContainer = ErrorRust,
)

private val DarkAtelierColorScheme = darkColorScheme(
    primary = SandPrimaryDark,
    onPrimary = OnSandDark,
    primaryContainer = EspressoContainer,
    onPrimaryContainer = WarmIvoryText,
    secondary = CognacAccent,
    onSecondary = WarmIvoryText,
    secondaryContainer = NoirSurfaceVariant,
    onSecondaryContainer = SandPrimaryDark,
    tertiary = SuccessSage,
    onTertiary = WarmIvoryText,
    background = NoirBackground,
    onBackground = WarmIvoryText,
    surface = NoirSurface,
    onSurface = WarmIvoryText,
    surfaceVariant = NoirSurfaceVariant,
    onSurfaceVariant = SandPrimaryDark,
    outline = NoirOutline,
    outlineVariant = NoirOutlineVariant,
    error = ErrorRust,
    onError = WarmIvoryText,
)

val AtelierShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun TshirtTreasureTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkAtelierColorScheme else LightAtelierColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AtelierShapes,
        content = content
    )
}
