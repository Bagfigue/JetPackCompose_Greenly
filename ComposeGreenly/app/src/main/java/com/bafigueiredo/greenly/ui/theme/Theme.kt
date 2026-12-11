package com.bafigueiredo.greenly.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

/** O design do Greenly é sempre escuro/verde; por isso só existe o esquema escuro. */
private val GreenlyColorScheme = darkColorScheme(
    primary = Lavanda,
    onPrimary = RoxoEscuro,
    primaryContainer = VerdeContador,
    onPrimaryContainer = TextoPrimario,
    secondary = VerdeValor,
    onSecondary = VerdeSuperficie,
    secondaryContainer = Lavanda,
    onSecondaryContainer = RoxoEscuro,
    background = VerdeFundo,
    onBackground = TextoPrimario,
    surface = VerdeSuperficie,
    onSurface = TextoPrimario,
    surfaceVariant = VerdeTrilho,
    onSurfaceVariant = TextoSecundario,
    outline = TextoSecundario,
    outlineVariant = VerdeContador,
    error = ErroTexto
)

@Composable
fun GreenlyTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GreenlyColorScheme,
        typography = GreenlyTypography,
        content = content
    )
}
