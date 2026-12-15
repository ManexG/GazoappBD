
package com.example.gazoapp.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ColoresClaros = lightColorScheme(
    primary = VerdePrincipal,
    onPrimary = Color.White,
    primaryContainer = VerdeClaro,
    onPrimaryContainer = VerdeOscuro,

    secondary = AzulPetroleo,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFDCECEF),
    onSecondaryContainer = AzulPetroleo,

    tertiary = DoradoAcento,
    onTertiary = Color(0xFF352000),

    background = FondoClaro,
    onBackground = TextoOscuro,

    surface = SuperficieClara,
    onSurface = TextoOscuro,
    surfaceVariant = VerdeSuave,
    onSurfaceVariant = TextoSecundario,

    outline = BordeClaro,
    error = Color(0xFFBA3434),
    onError = Color.White
)

private val ColoresOscuros = darkColorScheme(
    primary = Color(0xFF75D6A9),
    onPrimary = Color(0xFF003824),
    primaryContainer = VerdeOscuro,
    onPrimaryContainer = VerdeClaro,

    secondary = Color(0xFFA9D0D6),
    onSecondary = AzulPetroleo,
    secondaryContainer = Color(0xFF294B52),
    onSecondaryContainer = Color(0xFFDCECEF),

    tertiary = Color(0xFFF2C477),
    onTertiary = Color(0xFF422C00),

    background = FondoOscuro,
    onBackground = TextoClaro,

    surface = SuperficieOscura,
    onSurface = TextoClaro,
    surfaceVariant = Color(0xFF293B34),
    onSurfaceVariant = TextoSecundarioOscuro,

    outline = Color(0xFF52665C),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

@Composable
fun GazoappTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) {
            ColoresOscuros
        } else {
            ColoresClaros
        },
        typography = Typography,
        content = content
    )
}
