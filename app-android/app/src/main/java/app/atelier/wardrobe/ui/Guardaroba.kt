package app.atelier.wardrobe.ui

import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.unit.em
import androidx.compose.foundation.text.TextAutoSize
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.selectable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.shape.CircleShape
import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.atelier.wardrobe.Modellino
import app.atelier.wardrobe.R
import app.atelier.wardrobe.dati.*

private class Reparto(val categoria: String, val nome: String, @DrawableRes val foto: Int?)

private val REPARTI = listOf(
    Reparto("Maglieria", "Maglieria", R.drawable.cat_maglieria), Reparto("Camicie e T-shirt", "Camicie", R.drawable.cat_camicie),
    Reparto("Giacche e capispalla", "Capispalla", R.drawable.cat_giacche), Reparto("Pantaloni e jeans", "Pantaloni", R.drawable.cat_pantaloni),
    Reparto("Scarpe", "Scarpe", R.drawable.cat_scarpe), Reparto("Accessori", "Accessori", null),
)

private val STATI = listOf("Disponibili", "In lavatrice", "Pezzi iconici", "Tutti")

/** Il selettore che prende il posto del titolo nelle sezioni raggruppate. */
val LocalSezioni = staticCompositionLocalOf<(@Composable (Modifier) -> Unit)?> { null }

/** Titolo di sezione con il conteggio accanto e il più in salvia. */
@Composable
fun Intestazione(titolo: String, quanti: Int?, descrizione: String = "", onPiu: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        val sezioni = LocalSezioni.current
        if (sezioni != null) sezioni(Modifier.weight(1f).padding(end = 8.dp))
        else {
            Text(titolo, style = MaterialTheme.typography.displaySmall, maxLines = 1)
            if (quanti != null) Text("$quanti", Modifier.padding(start = 8.dp, top = 10.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
        }
        LocalProfilo.current()
        if (onPiu != null) FilledIconButton(onPiu, Modifier.padding(start = 4.dp).size(52.dp), shape = CircleShape) { Icon(painterResource(R.drawable.ic_piu), descrizione) }
    }
}

@Composable
private fun Casella(reparto: Reparto, scelta: Boolean, modifier: Modifier, onCambia: () -> Unit) {
    val forma = if (scelta) CircleShape else RoundedCornerShape(20.dp)
    Box(
        modifier.height(56.dp).clip(forma).background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(2.dp, if (scelta) Salvia else Color.Transparent, forma)
            .toggleable(scelta, role = Role.Checkbox) { onCambia() },
        contentAlignment = Alignment.Center,
    ) {
        reparto.foto?.let {
            Image(painterResource(it), null, Modifier.matchParentSize(), contentScale = ContentScale.Crop, alpha = if (scelta) 0.6f else 0.38f)
        }
        Text(reparto.nome, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Crema)
    }
}

/** `libero`: nessuna pagina è aperta sopra, quindi Indietro può richiudere l'elenco completo. */
@Composable
fun GuardarobaSchermata(g: Guardaroba, m: Modellino, libero: Boolean, onCapo: (String) -> Unit, onNuovo: () -> Unit) {
    var reparto by rememberSaveable { mutableStateOf<String?>(null) }
    var stato by rememberSaveable { mutableStateOf(STATI.first()) }
    var cerca by rememberSaveable { mutableStateOf("") }
    var tutti by rememberSaveable { mutableStateOf(false) }
    BackHandler(tutti && libero) { tutti = false }
    val visibili = remember(g, reparto, stato, cerca) {
        g.capi.filter {
            (reparto == null || it.categoria == reparto) &&
                when (stato) {
                    "Disponibili" -> !it.inLavatrice
                    "In lavatrice" -> it.inLavatrice
                    "Pezzi iconici" -> it.preferito
                    else -> true
                } &&
                "${it.tipo} ${it.colore} ${it.materiale}".contains(cerca.trim(), ignoreCase = true)
        }
    }
    val daLavare = remember(g) { g.capi.count { it.inLavatrice } }
    val vuoto = if (g.capi.isEmpty()) "Il guardaroba è vuoto. Tocca + in alto e fotografa il primo capo." else if (stato == "In lavatrice" && daLavare == 0) "Niente in lavatrice." else "Nessun capo con questi filtri."
    val riga: androidx.compose.foundation.lazy.grid.LazyGridItemSpanScope.() -> GridItemSpan = { GridItemSpan(maxLineSpan) }
    if (tutti) {
        LazyVerticalGrid(
            GridCells.Fixed(3), Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = SottoBarra + 24.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item(span = riga) { TestataPagina(reparto ?: "Tutti i capi", { tutti = false }) { Text("${visibili.size}", color = MaterialTheme.colorScheme.onSurfaceVariant) } }
            if (visibili.isEmpty()) item(span = riga) { Text(vuoto, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            items(visibili, key = { it.id }) { c -> Tessera(c, m, Modifier.animateItem().aspectRatio(0.72f)) { onCapo(c.id) } }
        }
        return
    }
    Column(
        Modifier.fillMaxSize().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = SottoBarra),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Intestazione("Guardaroba", g.capi.size, "Aggiungi un capo", onNuovo)
        val foto by m.daRitagliare.collectAsStateWithLifecycle()
        if (foto > 0) Text(if (foto == 1) "Tolgo lo sfondo da una foto…" else "Tolgo lo sfondo da $foto foto…", fontSize = 12.sp, color = Salvia, maxLines = 1)
        OutlinedTextField(
            cerca, { cerca = it }, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape,
            placeholder = { Text("Cerca nel guardaroba…", maxLines = 1) },
            leadingIcon = { Icon(painterResource(R.drawable.ic_cerca), null) },
        )
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            REPARTI.forEach { r -> Casella(r, reparto == r.categoria, Modifier.width(104.dp)) { reparto = if (reparto == r.categoria) null else r.categoria } }
        }
        Unite(listOf("Disponibili", if (daLavare > 0) "Lavatrice $daLavare" else "Lavatrice", "Iconici", "Tutti"), STATI.indexOf(stato), tenue = true) { stato = STATI[it] }
        if (visibili.isEmpty()) Text(vuoto, color = MaterialTheme.colorScheme.onSurfaceVariant)
        else BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
            val righe = if (maxHeight >= 340.dp) 2 else 1
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val mostrati = visibili.take(righe * 3).chunked(3)
                repeat(righe) { i ->
                    Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val fila = mostrati.getOrNull(i).orEmpty()
                        fila.forEachIndexed { j, c -> Tessera(c, m, Modifier.weight(1f).fillMaxHeight().compari(i * 3 + j)) { onCapo(c.id) } }
                        repeat(3 - fila.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
                // Conta tutto il bucato, anche i capi nascosti da reparto o ricerca: il tasto dice quanti sono.
                if (stato == "In lavatrice") Button(m::tuttiPuliti, Modifier.fillMaxWidth().height(56.dp)) {
                    TestoTasto(if (daLavare == 1) "Bucato fatto: 1 capo pulito" else "Bucato fatto: $daLavare capi puliti")
                }
                if (visibili.size > righe * 3) TextButton({ tutti = true }, Modifier.fillMaxWidth().height(48.dp)) { Text("Vedi tutti i ${visibili.size} capi  →") }
            }
        }
    }
}

/**
 * Tasti uniti di Android 17: quello scelto diventa una pillola, gli altri restano squadrati.
 * `tenue` è per il secondo livello, così non compete con quello sopra.
 */
@Composable
fun Unite(voci: List<String>, scelta: Int, modifier: Modifier = Modifier, tenue: Boolean = false, onScegli: (Int) -> Unit) {
    val tocco = LocalHapticFeedback.current
    Row(modifier.fillMaxWidth().selectableGroup(), horizontalArrangement = Arrangement.spacedBy(if (tenue) 0.dp else 2.dp)) {
        voci.forEachIndexed { i, voce ->
            val qui = i == scelta
            val dentro by animateDpAsState(if (qui || tenue) 24.dp else 6.dp, spring(dampingRatio = 0.6f), label = "angoli")
            val inizio = if (i == 0) 24.dp else dentro
            val fine = if (i == voci.lastIndex) 24.dp else dentro
            val fondo = when {
                qui && tenue -> MaterialTheme.colorScheme.surfaceContainerHigh
                qui -> Salvia
                tenue -> Color.Transparent
                else -> MaterialTheme.colorScheme.surfaceContainerHigh
            }
            Box(
                Modifier.weight(if (qui) 1.3f else 1f).height(48.dp).clip(RoundedCornerShape(inizio.coerceAtLeast(0.dp), fine.coerceAtLeast(0.dp), fine.coerceAtLeast(0.dp), inizio.coerceAtLeast(0.dp)))
                    .background(fondo)
                    .selectable(qui, role = Role.Tab) {
                        if (!qui) tocco.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onScegli(i)
                    }.padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                TestoTasto(voce, when { qui && tenue -> Salvia; qui -> Inchiostro; tenue -> MaterialTheme.colorScheme.onSurfaceVariant; else -> Crema }, 13.sp)
            }
        }
    }
}

/** Un capo: la foto riempie la tessera e il nome sta sopra, in basso, su un velo scuro. */
@Composable
fun Tessera(capo: Capo, m: Modellino, modifier: Modifier = Modifier, onClick: (() -> Unit)?) {
    Box(modifier.then(if (onClick != null) Modifier.rimbalzo() else Modifier).clip(RoundedCornerShape(24.dp)).then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)) {
        val file = m.archivio.daMostrare(capo)
        if (file.extension == "webp") {
            Column(Modifier.fillMaxSize().background(Carta).padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Foto(capo, file, Modifier.weight(1f).fillMaxWidth())
                Text(
                    capo.nome, Modifier.padding(top = 6.dp, bottom = 2.dp).clearAndSetSemantics { }, fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold,
                    color = Inchiostro, textAlign = TextAlign.Center, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
            return@Box
        }
        Foto(capo, file, Modifier.fillMaxSize())
        Text(
            capo.nome,
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().clearAndSetSemantics { }
                .background(Brush.verticalGradient(listOf(Color.Transparent, Inchiostro.copy(alpha = 0.55f), Inchiostro.copy(alpha = 0.85f))))
                .padding(start = 10.dp, end = 10.dp, top = 26.dp, bottom = 10.dp),
            fontSize = 12.sp, lineHeight = 15.sp, fontWeight = FontWeight.SemiBold, color = Crema,
            textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis,
        )
    }
}

/** Testata delle pagine che si aprono sopra le sezioni: indietro, titolo e, a destra, i comandi. */
@Composable
fun TestataPagina(titolo: String, onIndietro: () -> Unit, comandi: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        FilledTonalIconButton(
            onIndietro, Modifier.size(48.dp),
            colors = IconButtonDefaults.filledTonalIconButtonColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh, contentColor = Crema),
        ) { Icon(painterResource(R.drawable.ic_indietro), "Indietro") }
        // Un nome lungo si rimpicciolisce e va su due righe prima di tagliarsi.
        Text(
            titolo, Modifier.weight(1f).heightIn(max = 56.dp), style = MaterialTheme.typography.headlineMedium, lineHeight = 1.05.em, maxLines = 2, overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = 28.sp, stepSize = 1.sp),
        )
        comandi()
    }
}
