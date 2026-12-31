package app.atelier.wardrobe.ui

import androidx.compose.ui.unit.em
import androidx.compose.foundation.text.TextAutoSize
import app.atelier.wardrobe.ultimaBuild
import app.atelier.wardrobe.installa
import app.atelier.wardrobe.NuovaBuild
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.material3.AlertDialog
import android.provider.Settings
import android.net.Uri
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.graphics.graphicsLayer
import kotlinx.coroutines.launch
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import app.atelier.wardrobe.Modellino
import app.atelier.wardrobe.dati.Luogo
import app.atelier.wardrobe.dati.Occasione
import app.atelier.wardrobe.LookWidgetReceiver
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDate
import kotlinx.coroutines.delay
import androidx.compose.runtime.staticCompositionLocalOf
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.atelier.wardrobe.AGGIORNA_DA_SE
import app.atelier.wardrobe.R
import app.atelier.wardrobe.dati.Guardaroba

/** Spazio da lasciare in fondo perché la barra flottante non copra niente. */
val SottoBarra = 84.dp

/** Il menu del profilo sta accanto al titolo di ogni sezione. */
val LocalProfilo = staticCompositionLocalOf<@Composable () -> Unit> { {} }

@Composable
fun MenuProfilo(onImporta: () -> Unit, onSalva: () -> Unit) {
    var aperto by remember { mutableStateOf(false) }
    var cerca by remember { mutableStateOf(false) }
    if (cerca) CercaAggiornamenti { cerca = false }
    val contesto = LocalContext.current
    Box {
        IconButton({ aperto = true }) { Icon(painterResource(R.drawable.ic_impostazioni), "Impostazioni", tint = Crema) }
        DropdownMenu(aperto, { aperto = false }) {
            Text("Impostazioni", Modifier.padding(horizontal = 12.dp, vertical = 8.dp), style = MaterialTheme.typography.titleLarge)
            if (AGGIORNA_DA_SE) DropdownMenuItem({ Text("Cerca aggiornamenti") }, { aperto = false; cerca = true })
            DropdownMenuItem({ Text("Importa un file di capi") }, { aperto = false; onImporta() })
            DropdownMenuItem({ Text("Salva un backup") }, { aperto = false; onSalva() })
            val widget = remember { AppWidgetManager.getInstance(contesto) }
            if (widget.isRequestPinAppWidgetSupported) DropdownMenuItem({ Text("Aggiungi il widget") }, {
                aperto = false
                widget.requestPinAppWidget(ComponentName(contesto, LookWidgetReceiver::class.java), null, null)
            })
        }
    }
}

/** La ricerca chiesta a mano: risponde subito, e dice anche quando non c'è niente di nuovo. */
@Composable
private fun CercaAggiornamenti(onChiudi: () -> Unit) {
    val contesto = LocalContext.current
    val scope = rememberCoroutineScope()
    val installata = remember { contesto.packageManager.getPackageInfo(contesto.packageName, 0).longVersionCode }
    var cercata by remember { mutableStateOf<Result<NuovaBuild?>?>(null) }
    var inCorso by remember { mutableStateOf(false) }
    var errore by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { cercata = withContext(Dispatchers.IO) { runCatching { ultimaBuild(installata) } } }
    val esito = cercata
    val nuova = esito?.getOrNull()
    AlertDialog(
        onDismissRequest = onChiudi,
        title = { Text("Aggiornamenti") },
        text = {
            Text(
                when {
                    errore != null -> errore!!
                    inCorso -> "Scarico e installo: l’app si chiuderà da sola."
                    esito == null -> "Cerco una versione nuova…"
                    esito.isFailure -> "Non riesco a controllare: verifica la connessione."
                    nuova != null -> "C’è la build ${nuova.numero}."
                    else -> "Sei già all’ultima versione (build ${installata - 1000})."
                },
            )
        },
        confirmButton = {
            if (nuova != null && !inCorso) TextButton({
                if (!contesto.packageManager.canRequestPackageInstalls()) {
                    contesto.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${contesto.packageName}")))
                } else {
                    inCorso = true
                    errore = null
                    scope.launch {
                        withContext(Dispatchers.IO) { runCatching { installa(contesto.applicationContext, nuova) } }
                            .onFailure { inCorso = false; errore = "Aggiornamento non riuscito. Riprova." }
                    }
                }
            }) { Text("Aggiorna ora") }
        },
        dismissButton = { TextButton(onChiudi) { Text("Chiudi") } },
    )
}

@Composable
private fun Filetto() {
    Box(Modifier.width(56.dp).height(1.dp).background(Color.White.copy(alpha = 0.7f)))
}

/** Dove sei: solo il nome della città, scritto a mano. */
@Composable
private fun SceltaCitta(m: Modellino, attuale: Luogo?, onChiudi: () -> Unit) {
    var nome by rememberSaveable { mutableStateOf("") }
    var trovati by remember { mutableStateOf<List<Luogo>>(emptyList()) }
    var esito by remember { mutableStateOf("") }
    LaunchedEffect(nome) {
        trovati = emptyList()
        esito = ""
        if (nome.trim().length < 2) return@LaunchedEffect
        delay(400)
        val risposta = m.cercaLuoghi(nome)
        trovati = risposta.orEmpty()
        esito = when { risposta == null -> "Non riesco a cercare: controlla la rete."; risposta.isEmpty() -> "Nessuna città con questo nome."; else -> "" }
    }
    AlertDialog(
        onDismissRequest = onChiudi,
        title = { Text("La tua città") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Serve per proporti capi adatti al tempo che fa.")
                Campo(nome, "Città") { nome = it }
                if (esito.isNotEmpty()) Text(esito, color = MaterialTheme.colorScheme.onSurfaceVariant)
                trovati.forEach { l ->
                    Column(Modifier.fillMaxWidth().rimbalzo().clip(RoundedCornerShape(16.dp)).clickable { m.scegliLuogo(l); onChiudi() }.padding(horizontal = 12.dp, vertical = 8.dp)) {
                        Text(l.nome, fontWeight = FontWeight.SemiBold)
                        if (l.dettaglio.isNotEmpty()) Text(l.dettaglio, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        },
        confirmButton = { TextButton(onChiudi) { Text("Chiudi") } },
        dismissButton = { if (attuale != null) TextButton({ m.scegliLuogo(null); onChiudi() }) { Text("Togli ${attuale.nome}") } },
    )
}

/**
 * La copertina: la campagna a tutto schermo con il titolo. Scorrendo verso l'alto si arriva ai look di oggi
 * (o, a guardaroba vuoto, al tasto per importare i capi).
 */
@Composable
fun Home(
    g: Guardaroba, m: Modellino, onCapo: (String) -> Unit, onImporta: () -> Unit, onSalva: () -> Unit,
    vaiAOggi: Boolean = false, onAOggi: () -> Unit = {},
) {
    val pagine = rememberPagerState { 2 }
    val scope = rememberCoroutineScope()
    // La scorciatoia «Oggi» e il widget saltano la copertina.
    LaunchedEffect(vaiAOggi) {
        if (vaiAOggi) {
            pagine.scrollToPage(1)
            onAOggi()
        }
    }
    BackHandler(pagine.currentPage == 1) { scope.launch { pagine.animateScrollToPage(0) } }
    Box(Modifier.fillMaxSize()) {
        Image(painterResource(R.drawable.campagna), null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        Box(
            Modifier.fillMaxSize().background(
                Brush.verticalGradient(0f to Color(0x66000000), 0.2f to Color.Transparent, 0.48f to Color.Transparent, 0.72f to Color(0xCC000000), 1f to Inchiostro),
            ),
        )
        // Verso i look la foto si scurisce, seguendo il dito.
        Box(
            Modifier.fillMaxSize()
                .graphicsLayer { alpha = (pagine.currentPage + pagine.currentPageOffsetFraction).coerceIn(0f, 1f) }
                .background(Brush.verticalGradient(0f to Color(0x33000000), 0.2f to Color(0x66000000), 0.42f to Color(0xD9000000), 0.7f to Inchiostro)),
        )
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(bottom = SottoBarra)) {
            Row(Modifier.fillMaxWidth().padding(start = 24.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Row(Modifier.weight(1f), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    Filetto()
                    // Sugli schermi stretti il nome si rimpicciolisce invece di perdere lettere.
                    Text(
                        "ATELIER", Modifier.weight(1f, fill = false).padding(start = 16.dp, end = 6.dp), fontFamily = Cormorant, letterSpacing = 0.33.em, color = Color.White,
                        maxLines = 1, softWrap = false, autoSize = TextAutoSize.StepBased(minFontSize = 16.sp, maxFontSize = 30.sp, stepSize = 1.sp),
                    )
                    Filetto()
                }
                MenuProfilo(onImporta, onSalva)
            }
            VerticalPager(pagine, Modifier.weight(1f).fillMaxWidth()) { p ->
                Column(Modifier.fillMaxSize()) {
                    when {
                        p == 0 -> Titolo()
                        vuoto(g) -> Invito(onImporta)
                        else -> Oggi(g, m, onCapo)
                    }
                }
            }
        }
    }
}

private fun vuoto(g: Guardaroba) = g.capi.isEmpty()

@Composable
private fun ColumnScope.Titolo() {
    Spacer(Modifier.weight(1f))
    Column(
        Modifier.fillMaxWidth().padding(start = 24.dp, end = 24.dp, bottom = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text("IL TUO", fontSize = 14.sp, letterSpacing = 8.sp, color = Crema.copy(alpha = 0.85f))
        Text("Guardaroba\nIntelligente", fontFamily = Cormorant, fontWeight = FontWeight.Medium, fontSize = 52.sp, lineHeight = 50.sp, textAlign = TextAlign.Center, color = Crema)
        Text("Capi, look e consigli su misura, per ogni occasione.", fontFamily = Cormorant, fontStyle = FontStyle.Italic, fontSize = 22.sp, lineHeight = 27.sp, textAlign = TextAlign.Center, color = Crema)
    }
}

@Composable
private fun ColumnScope.Oggi(g: Guardaroba, m: Modellino, onCapo: (String) -> Unit) {
    val oggi = LocalDate.now()
    val luogo by m.luogo.collectAsStateWithLifecycle()
    val previsioni by m.previsioni.collectAsStateWithLifecycle()
    val occasione by m.occasione.collectAsStateWithLifecycle()
    val tempo = previsioni?.del(oggi)
    var citta by rememberSaveable { mutableStateOf(false) }
    if (citta) SceltaCitta(m, luogo) { citta = false }
    BoxWithConstraints(Modifier.weight(1f)) {
        // La foto si vede sopra il look solo dove lo schermo è alto abbastanza.
        val aria = ((maxHeight - 480.dp) * 0.6f).coerceIn(0.dp, 150.dp)
        Column(Modifier.fillMaxSize().padding(top = aria), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.padding(start = 20.dp, end = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Oggi", Modifier.weight(1f), style = MaterialTheme.typography.displaySmall, color = Crema, maxLines = 1)
                TextButton({ citta = true }) {
                    Icon(painterResource(R.drawable.ic_meteo), null, Modifier.size(20.dp), tint = Crema)
                    Text(
                        when { luogo == null -> "Aggiungi la città"; tempo == null -> luogo!!.nome; else -> "${tempo.min}–${tempo.max}° · ${tempo.cielo}" },
                        Modifier.padding(start = 8.dp), color = Crema, maxLines = 1, overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Occasione.entries.forEach { o ->
                    val qui = occasione == o
                    Box(
                        Modifier.weight(1f).height(48.dp).clip(if (qui) CircleShape else RoundedCornerShape(16.dp)).background(if (qui) Salvia else MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.85f))
                            .toggleable(qui, role = Role.Checkbox) { m.scegliOccasione(if (qui) null else o) }.padding(horizontal = 6.dp),
                        contentAlignment = Alignment.Center,
                    ) { TestoTasto(o.nome, if (qui) Inchiostro else Crema) }
                }
            }
            ProposteDelGiorno(g, m, oggi, occasione, tempo, onCapo)
        }
    }
}

@Composable
private fun ColumnScope.Invito(onImporta: () -> Unit) {
    Spacer(Modifier.weight(1f))
    Button(
        onImporta,
        Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(58.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Inchiostro),
    ) { Text("Importa i tuoi capi   →", fontSize = 16.sp) }
}
