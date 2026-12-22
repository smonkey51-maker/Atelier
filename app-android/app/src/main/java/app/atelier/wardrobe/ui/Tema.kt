package app.atelier.wardrobe.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily

private val Giorno = lightColorScheme(
    primary = Color(0xFF1F1B18), onPrimary = Color(0xFFF7F4EF), background = Color(0xFFF7F4EF), onBackground = Color(0xFF1F1B18),
    surface = Color(0xFFF7F4EF), onSurface = Color(0xFF1F1B18), surfaceContainer = Color(0xFFFFFDF9), surfaceVariant = Color(0xFFEDE7DF),
    onSurfaceVariant = Color(0xFF6F665E), outline = Color(0xFFDDD5CA), secondary = Color(0xFF9A6B36),
    secondaryContainer = Color(0xFFEFE4D2), onSecondaryContainer = Color(0xFF1F1B18),
)
private val Notte = darkColorScheme(
    primary = Color(0xFFF2EEE7), onPrimary = Color(0xFF151311), background = Color(0xFF151311), onBackground = Color(0xFFF2EEE7),
    surface = Color(0xFF151311), onSurface = Color(0xFFF2EEE7), surfaceContainer = Color(0xFF1F1C19), surfaceVariant = Color(0xFF2A2622),
    onSurfaceVariant = Color(0xFFAFA69D), outline = Color(0xFF3A342F), secondary = Color(0xFFD0A46B),
    secondaryContainer = Color(0xFF3A3127), onSecondaryContainer = Color(0xFFF2EEE7),
)

@Composable
fun Tema(contenuto: @Composable () -> Unit) {
    val base = Typography()
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Notte else Giorno,
        typography = base.copy(
            displaySmall = base.displaySmall.copy(fontFamily = FontFamily.Serif),
            headlineMedium = base.headlineMedium.copy(fontFamily = FontFamily.Serif),
            titleLarge = base.titleLarge.copy(fontFamily = FontFamily.Serif),
        ),
        content = contenuto,
    )
}
