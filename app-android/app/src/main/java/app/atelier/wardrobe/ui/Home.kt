package app.atelier.wardrobe.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.atelier.wardrobe.NuovaBuild
import app.atelier.wardrobe.R
import app.atelier.wardrobe.cercaAggiornamento
import app.atelier.wardrobe.dati.Guardaroba
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Spazio da lasciare in fondo perché la barra flottante non copra niente. */
val SottoBarra = 96.dp

private const val SITO_ESPORTA = "https://atelier-personal-wardrobe.vercel.app/esporta.html"

/** Testata delle sezioni: il nome spaziato e il menu del profilo. */
@Composable
fun Testata(onImporta: () -> Unit) {
    Column(Modifier.fillMaxWidth().statusBarsPadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("ATELIER.", Modifier.weight(1f), fontFamily = Cormorant, fontSize = 20.sp, letterSpacing = 6.sp)
            MenuProfilo(onImporta)
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}

@Composable
private fun MenuProfilo(onImporta: () -> Unit) {
    var aperto by remember { mutableStateOf(false) }
    val browser = LocalUriHandler.current
    Box {
        IconButton({ aperto = true }) { Icon(painterResource(R.drawable.ic_profilo), "Profilo", tint = Crema) }
        DropdownMenu(aperto, { aperto = false }) {
            DropdownMenuItem({ Text("Importa un file di capi") }, { aperto = false; onImporta() })
            DropdownMenuItem({ Text("Scarica i capi dal sito") }, { aperto = false; browser.openUri(SITO_ESPORTA) })
        }
    }
}

/** Se su GitHub c'è una build più nuova, un tocco scarica l'APK. */
@Composable
private fun AvvisoBuild() {
    val contesto = LocalContext.current
    val browser = LocalUriHandler.current
    val nuova by produceState<NuovaBuild?>(null) {
        value = withContext(Dispatchers.IO) {
            cercaAggiornamento(contesto.packageManager.getPackageInfo(contesto.packageName, 0).longVersionCode)
        }
    }
    nuova?.let { n -> FilledTonalButton({ browser.openUri(n.indirizzo) }) { Text("Aggiorna alla build ${n.numero}") } }
}

@Composable
private fun Filetto() {
    Box(Modifier.width(56.dp).height(1.dp).background(Color.White.copy(alpha = 0.7f)))
}

/** La copertina: la campagna a tutto schermo, il titolo e un solo invito. */
@Composable
fun Home(g: Guardaroba, onImporta: () -> Unit, onEsplora: () -> Unit) {
    Box(Modifier.fillMaxSize()) {
        Image(painterResource(R.drawable.campagna), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0f to Color(0x66000000), 0.2f to Color.Transparent, 0.48f to Color.Transparent, 0.72f to Color(0xCC10100E), 1f to Inchiostro),
            ),
        )
        Row(Modifier.fillMaxWidth().statusBarsPadding().padding(start = 24.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Filetto()
                Text("ATELIER", Modifier.padding(start = 16.dp, end = 6.dp), fontFamily = Cormorant, fontSize = 30.sp, letterSpacing = 10.sp, color = Color.White, maxLines = 1)
                Filetto()
            }
            MenuProfilo(onImporta)
        }
        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding().padding(bottom = SottoBarra),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            AvvisoBuild()
            Text("IL TUO", fontSize = 13.sp, letterSpacing = 6.sp, color = Crema.copy(alpha = 0.85f))
            Text("Guardaroba\nIntelligente", fontFamily = Cormorant, fontWeight = FontWeight.Medium, fontSize = 52.sp, lineHeight = 50.sp, textAlign = TextAlign.Center, color = Crema)
            Text("Capi, look e consigli su misura, per ogni occasione.", fontFamily = Cormorant, fontStyle = FontStyle.Italic, fontSize = 20.sp, lineHeight = 24.sp, textAlign = TextAlign.Center, color = Crema)
            Box(Modifier.padding(vertical = 4.dp).width(48.dp).height(2.dp).background(Oro))
            Button(
                if (g.capi.isEmpty()) onImporta else onEsplora,
                Modifier.fillMaxWidth().height(58.dp).background(Brush.verticalGradient(listOf(Color(0xFFF6ECDB), Color(0xFFE8D6BA))), CircleShape),
                colors = ButtonDefaults.buttonColors(containerColor = Color.Transparent, contentColor = Inchiostro),
            ) { Text(if (g.capi.isEmpty()) "Importa i tuoi capi   →" else "Esplora il guardaroba   →", fontSize = 16.sp) }
        }
    }
}
