package app.atelier.wardrobe.ui

import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import app.atelier.wardrobe.R

val Cormorant = FontFamily(Font(R.font.cormorant_500, FontWeight.Medium), Font(R.font.cormorant_600, FontWeight.SemiBold))

val Crema = Color(0xFFF2EFE8)
/** Il piano chiaro su cui si posano i capi senza sfondo. */
val Carta = Color(0xFFEDE8DD)
/** L’accento dei comandi scelti: bianco, come nelle altre app. */
val Salvia = Color(0xFFF2F3F5)
val Oro = Color(0xFFC5A066)
/** L'oro per i segni sulla carta chiara, dove quello normale si vede poco. */
val OroScuro = Color(0xFF8F6A2C)
val Inchiostro = Color(0xFF000000)

// Fondo nero, superfici antracite, testi crema e comandi bianchi.
private val Colori = darkColorScheme(
    primary = Salvia, onPrimary = Inchiostro, background = Inchiostro, onBackground = Crema,
    surface = Inchiostro, onSurface = Crema, surfaceContainer = Color(0xFF141519), surfaceContainerHigh = Color(0xFF1D1F24),
    surfaceContainerHighest = Color(0xFF23252B), surfaceVariant = Color(0xFF1D1F24), onSurfaceVariant = Color(0xFFA8ACB6),
    outline = Color(0xFF3A3D45), outlineVariant = Color(0xFF2A2C33), secondary = Oro,
    secondaryContainer = Crema, onSecondaryContainer = Inchiostro,
)

@Composable
fun Tema(contenuto: @Composable () -> Unit) {
    val base = Typography()
    fun serif(s: androidx.compose.ui.text.TextStyle) = s.copy(fontFamily = Cormorant, fontWeight = FontWeight.Medium)
    MaterialTheme(
        colorScheme = Colori,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(14.dp), small = RoundedCornerShape(16.dp), medium = RoundedCornerShape(24.dp),
            large = RoundedCornerShape(28.dp), extraLarge = RoundedCornerShape(32.dp),
        ),
        typography = base.copy(
            displayLarge = serif(base.displayLarge), displaySmall = serif(base.displaySmall).copy(fontSize = base.displaySmall.fontSize * 1.15f),
            headlineMedium = serif(base.headlineMedium), titleLarge = serif(base.titleLarge).copy(fontSize = base.titleLarge.fontSize * 1.15f),
        ),
    ) {
        // Il colore dei testi vale anche dove non c'è un contenitore Material.
        CompositionLocalProvider(LocalContentColor provides Crema, content = contenuto)
    }
}
