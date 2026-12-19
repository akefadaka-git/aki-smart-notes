package com.akitech.akismartnotes.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AkiInk = Color(0xFF172033)
private val AkiBlue = Color(0xFF3157D5)
private val AkiTeal = Color(0xFF087F8C)
private val AkiCanvas = Color(0xFFF5F7FC)
private val AkiSurface = Color(0xFFFFFFFF)
private val AkiDarkCanvas = Color(0xFF101522)
private val AkiDarkSurface = Color(0xFF1A2333)
private val AkiDarkBlue = Color(0xFF9DB2FF)

private val LightColors = lightColorScheme(
    primary = AkiBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4EAFF),
    onPrimaryContainer = Color(0xFF152B78),
    secondary = AkiTeal,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD8F2F1),
    onSecondaryContainer = Color(0xFF063F45),
    background = AkiCanvas,
    onBackground = AkiInk,
    surface = AkiSurface,
    onSurface = AkiInk,
    surfaceVariant = Color(0xFFE9EDF5),
    onSurfaceVariant = Color(0xFF586277),
    outline = Color(0xFF8993A7),
    outlineVariant = Color(0xFFD9DFEA),
    error = Color(0xFFB3261E),
)

private val DarkColors = darkColorScheme(
    primary = AkiDarkBlue,
    onPrimary = Color(0xFF14265F),
    primaryContainer = Color(0xFF293D7D),
    onPrimaryContainer = Color(0xFFE1E7FF),
    secondary = Color(0xFF79D3D0),
    onSecondary = Color(0xFF003739),
    secondaryContainer = Color(0xFF15575A),
    onSecondaryContainer = Color(0xFFB9F0ED),
    background = AkiDarkCanvas,
    onBackground = Color(0xFFE7EAF2),
    surface = AkiDarkSurface,
    onSurface = Color(0xFFE7EAF2),
    surfaceVariant = Color(0xFF283246),
    onSurfaceVariant = Color(0xFFB7C0D2),
    outline = Color(0xFF77839A),
    outlineVariant = Color(0xFF3A465C),
    error = Color(0xFFFFB4AB),
)

@Composable
fun AkiSmartNotesTheme(
    darkTheme: Boolean = androidx.compose.foundation.isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = androidx.compose.material3.Typography(),
        content = content,
    )
}
