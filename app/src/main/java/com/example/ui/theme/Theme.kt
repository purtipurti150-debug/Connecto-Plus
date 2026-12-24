package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ConnectoDarkColorScheme = darkColorScheme(
    primary = ConnectoPrimary,
    onPrimary = ConnectoTextPrimary,
    primaryContainer = ConnectoSurfaceElevated,
    onPrimaryContainer = ConnectoAccent,
    secondary = ConnectoSecondary,
    onSecondary = ConnectoTextPrimary,
    secondaryContainer = ColorTokens.SecondaryContainer,
    onSecondaryContainer = ConnectoTextPrimary,
    tertiary = ConnectoAccent,
    onTertiary = ConnectoBackground,
    background = ConnectoBackground,
    onBackground = ConnectoTextPrimary,
    surface = ConnectoSurface,
    onSurface = ConnectoTextPrimary,
    surfaceVariant = ConnectoSurfaceElevated,
    onSurfaceVariant = ConnectoTextSecondary,
    surfaceContainerLowest = ConnectoSurfaceLowest,
    surfaceContainerLow = ConnectoSurface,
    surfaceContainer = ConnectoSurface,
    surfaceContainerHigh = ConnectoSurfaceElevated,
    outline = ConnectoOutline,
    outlineVariant = ConnectoOutlineVariant,
    error = ConnectoErrorCoral,
    onError = ConnectoBackground,
    errorContainer = ConnectoErrorContainer,
    onErrorContainer = ConnectoTextPrimary
)

private object ColorTokens {
    val SecondaryContainer = androidx.compose.ui.graphics.Color(0xFF3E236E)
}

val ConnectoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

@Composable
fun ConnectoPlusTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ConnectoDarkColorScheme,
        typography = ConnectoTypography,
        shapes = ConnectoShapes,
        content = content
    )
}
