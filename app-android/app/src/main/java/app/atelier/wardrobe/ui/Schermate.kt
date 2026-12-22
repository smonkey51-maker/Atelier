package app.atelier.wardrobe.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import app.atelier.wardrobe.NuovaBuild
import app.atelier.wardrobe.cercaAggiornamento
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import app.atelier.wardrobe.Modellino
import app.atelier.wardrobe.R
import app.atelier.wardrobe.dati.*

private val Margini = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp)
private val Angoli = RoundedCornerShape(20.dp)

@Composable
private fun Titolo(testo: String, azione: (@Composable () -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(testo, Modifier.weight(1f), style = MaterialTheme.typography.displaySmall)
        azione?.invoke()
    }
}

@Composable
private fun TastoPiu(descrizione: String, onClick: () -> Unit) {
    FilledIconButton(onClick) { Icon(painterResource(R.drawable.ic_piu), descrizione) }
}

@Composable
private fun Riquadro(capo: Capo, m: Modellino, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(modifier.clip(Angoli).background(MaterialTheme.colorScheme.surfaceContainer).clickable(onClick = onClick)) {
        Foto(capo, m.archivio.foto(capo.id), Modifier.fillMaxWidth().aspectRatio(0.8f))
        Text(capo.nome, Modifier.padding(horizontal = 10.dp, vertical = 8.dp), style = MaterialTheme.typography.labelLarge, minLines = 2, maxLines = 2)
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
    nuova?.let { n -> FilledTonalButton({ browser.openUri(n.indirizzo) }, Modifier.fillMaxWidth()) { Text("Aggiorna alla build ${n.numero}") } }
}

@Composable
fun Oggi(g: Guardaroba, m: Modellino, onCapo: (String) -> Unit, onImporta: () -> Unit) {
    var giro by rememberSaveable { mutableIntStateOf(0) }
    val idea = remember(g, giro) { ideaDelGiorno(g.capi, giro) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(Margini), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Titolo("ATELIER")
        AvvisoBuild()
        if (g.capi.isEmpty()) {
            Text("Il tuo guardaroba è vuoto", style = MaterialTheme.typography.headlineMedium)
            Text("Porta qui i capi che avevi sul sito, in due tocchi. Oppure aggiungi il primo capo da Guardaroba.")
            val browser = LocalUriHandler.current
            Button({ browser.openUri("https://atelier-personal-wardrobe.vercel.app/esporta.html") }, Modifier.fillMaxWidth()) { Text("1 · Scarica i capi dal sito") }
            OutlinedButton(onImporta, Modifier.fillMaxWidth()) { Text("2 · Importa il file") }
        } else {
            Text("Idea per oggi", style = MaterialTheme.typography.headlineMedium)
            if (idea.isEmpty()) Text("Servono capi puliti: maglie o camicie, pantaloni e scarpe.")
            else {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    idea.forEach { c -> Riquadro(c, m, Modifier.weight(1f)) { onCapo(c.id) } }
                    repeat(3 - idea.size) { Spacer(Modifier.weight(1f)) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button({ m.indosso(idea.map { it.id }) }) { Text("Indosso questo") }
                    OutlinedButton({ giro++ }) { Text("Altra idea") }
                }
            }
            val lavaggio = g.capi.filter { it.inLavatrice }
            if (lavaggio.isNotEmpty()) {
                Text("In lavatrice", style = MaterialTheme.typography.titleLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(lavaggio, key = { it.id }) { c -> Riquadro(c, m, Modifier.width(120.dp)) { onCapo(c.id) } }
                }
            }
            TextButton(onImporta) { Text("Importa un file di capi") }
        }
    }
}

@Composable
fun GuardarobaSchermata(g: Guardaroba, m: Modellino, onCapo: (String) -> Unit, onNuovo: () -> Unit) {
    var filtro by rememberSaveable { mutableStateOf("Tutti") }
    var cerca by rememberSaveable { mutableStateOf("") }
    val visibili = remember(g, filtro, cerca) {
        g.capi.filter {
            (filtro == "Tutti" || it.categoria == filtro || (filtro == "Preferiti" && it.preferito)) &&
                "${it.tipo} ${it.colore} ${it.materiale}".contains(cerca.trim(), ignoreCase = true)
        }
    }
    LazyVerticalGrid(GridCells.Adaptive(108.dp), Modifier.fillMaxSize(), contentPadding = Margini, horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) { Titolo("Guardaroba") { TastoPiu("Aggiungi un capo", onNuovo) } }
        item(span = { GridItemSpan(maxLineSpan) }) {
            OutlinedTextField(cerca, { cerca = it }, Modifier.fillMaxWidth(), placeholder = { Text("Cerca un capo, colore, materiale") }, singleLine = true, shape = Angoli)
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(listOf("Tutti", "Preferiti") + CATEGORIE) { f -> FilterChip(filtro == f, { filtro = f }, { Text(f) }) }
            }
        }
        items(visibili, key = { it.id }) { c -> Riquadro(c, m, Modifier.animateItem()) { onCapo(c.id) } }
    }
}

@Composable
fun Scheda(capo: Capo, m: Modellino, onIndietro: () -> Unit) {
    var conferma by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).systemBarsPadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            IconButton(onIndietro) { Icon(painterResource(R.drawable.ic_indietro), "Indietro") }
            FilledTonalIconToggleButton(capo.preferito, { m.preferito(capo.id) }) { Icon(painterResource(R.drawable.ic_cuore), "Preferito") }
        }
        Foto(capo, m.archivio.foto(capo.id), Modifier.fillMaxWidth().aspectRatio(0.8f).clip(Angoli), lato = 900)
        Text(capo.nome, style = MaterialTheme.typography.headlineMedium)
        listOf(
            "Categoria" to capo.categoria, "Colore" to capo.colore, "Materiale" to capo.materiale, "Vestibilità" to capo.vestibilita,
            "Stagione" to capo.stagione, "Occasioni" to capo.occasioni,
            "Indossato" to if (capo.indossato.isEmpty()) "Non ancora" else "${if (capo.indossato.size == 1) "1 volta" else "${capo.indossato.size} volte"}, l'ultima il ${capo.indossato.last()}",
        ).filter { it.second.isNotBlank() }.forEach { (nome, valore) ->
            Column {
                Text(nome, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(valore)
                HorizontalDivider(Modifier.padding(top = 8.dp))
            }
        }
        Button({ m.indosso(listOf(capo.id)) }, Modifier.fillMaxWidth()) { Text("Indosso oggi") }
        OutlinedButton({ m.lavatrice(capo.id) }, Modifier.fillMaxWidth()) { Text(if (capo.inLavatrice) "Segna come lavato" else "Metti in lavatrice") }
        TextButton({ conferma = true }, Modifier.fillMaxWidth()) { Text("Elimina il capo", color = MaterialTheme.colorScheme.error) }
    }
    if (conferma) AlertDialog(
        onDismissRequest = { conferma = false },
        title = { Text("Eliminare il capo?") },
        text = { Text("La scheda e la foto vengono cancellate dal telefono.") },
        confirmButton = { TextButton({ conferma = false; m.elimina(capo.id); onIndietro() }) { Text("Elimina") } },
        dismissButton = { TextButton({ conferma = false }) { Text("Annulla") } },
    )
}

@Composable
fun NuovoCapo(m: Modellino, onChiudi: () -> Unit) {
    var tipo by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf(CATEGORIE.first()) }
    var colore by rememberSaveable { mutableStateOf("") }
    var stagione by rememberSaveable { mutableStateOf("") }
    var foto by rememberSaveable { mutableStateOf<Uri?>(null) }
    val scegli = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) foto = it }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).verticalScroll(rememberScrollState()).systemBarsPadding().imePadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IconButton(onChiudi) { Icon(painterResource(R.drawable.ic_indietro), "Indietro") }
        Titolo("Nuovo capo")
        OutlinedButton({ scegli.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.fillMaxWidth()) {
            Text(if (foto == null) "Scegli una foto" else "Foto scelta · cambia")
        }
        OutlinedTextField(tipo, { tipo = it }, Modifier.fillMaxWidth(), label = { Text("Tipo, per esempio Camicia bianca") }, singleLine = true)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(CATEGORIE) { c -> FilterChip(categoria == c, { categoria = c }, { Text(c) }) }
        }
        OutlinedTextField(colore, { colore = it }, Modifier.fillMaxWidth(), label = { Text("Colore") }, singleLine = true)
        OutlinedTextField(stagione, { stagione = it }, Modifier.fillMaxWidth(), label = { Text("Stagione") }, singleLine = true)
        Button({ m.aggiungi(tipo, categoria, colore, stagione, foto); onChiudi() }, Modifier.fillMaxWidth(), enabled = tipo.isNotBlank()) { Text("Salva") }
    }
}

@Composable
fun LookSchermata(g: Guardaroba, m: Modellino, onCapo: (String) -> Unit, onNuovo: () -> Unit) {
    val perId = remember(g) { g.capi.associateBy { it.id } }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Margini, verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { Titolo("Look") { TastoPiu("Nuovo look", onNuovo) } }
        if (g.look.isEmpty()) item { Text("Nessun look salvato.") }
        items(g.look, key = { it.id }) { look ->
            Column(Modifier.animateItem().fillMaxWidth().clip(Angoli).background(MaterialTheme.colorScheme.surfaceContainer).padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(look.nome, style = MaterialTheme.typography.titleLarge)
                val capi = look.capi.mapNotNull { perId[it] }
                if (capi.isEmpty()) Text(look.composizione)
                else LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(capi, key = { it.id }) { c -> Foto(c, m.archivio.foto(c.id), Modifier.size(96.dp, 120.dp).clip(RoundedCornerShape(14.dp)).clickable { onCapo(c.id) }, lato = 200) }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (capi.isNotEmpty()) Button({ m.indosso(capi.map { it.id }) }) { Text("Indossa") }
                    TextButton({ m.eliminaLook(look.id) }) { Text("Rimuovi") }
                }
            }
        }
    }
}

@Composable
fun NuovoLook(g: Guardaroba, m: Modellino, onChiudi: () -> Unit) {
    var nome by rememberSaveable { mutableStateOf("") }
    var scelti by rememberSaveable { mutableStateOf(listOf<String>()) }
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding().imePadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        IconButton(onChiudi) { Icon(painterResource(R.drawable.ic_indietro), "Indietro") }
        Titolo("Nuovo look")
        OutlinedTextField(nome, { nome = it }, Modifier.fillMaxWidth(), label = { Text("Nome") }, singleLine = true)
        LazyVerticalGrid(GridCells.Adaptive(96.dp), Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(g.capi, key = { it.id }) { c ->
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Foto(c, m.archivio.foto(c.id), Modifier.fillMaxWidth().aspectRatio(0.8f).clip(RoundedCornerShape(14.dp)).clickable { scelti = if (c.id in scelti) scelti - c.id else scelti + c.id }, lato = 200)
                    Checkbox(c.id in scelti, { scelti = if (it) scelti + c.id else scelti - c.id })
                }
            }
        }
        Button({ m.creaLook(nome, scelti); onChiudi() }, Modifier.fillMaxWidth(), enabled = nome.isNotBlank() && scelti.isNotEmpty()) { Text("Salva il look") }
    }
}

@Composable
fun Analisi(g: Guardaroba) {
    val perCategoria = remember(g) { g.capi.groupingBy { it.categoria }.eachCount().entries.sortedByDescending { it.value } }
    val massimo = perCategoria.firstOrNull()?.value ?: 1
    LazyColumn(Modifier.fillMaxSize(), contentPadding = Margini, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Titolo("Analisi") }
        item { Text("${g.capi.size} capi · ${g.look.size} look · ${g.capi.count { it.indossato.isEmpty() }} mai indossati") }
        item { Text("Per categoria", style = MaterialTheme.typography.titleLarge) }
        items(perCategoria, key = { it.key }) { (categoria, quanti) ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("$categoria · $quanti")
                LinearProgressIndicator({ quanti.toFloat() / massimo }, Modifier.fillMaxWidth().height(8.dp), color = MaterialTheme.colorScheme.secondary)
            }
        }
        item { Text("I più indossati", style = MaterialTheme.typography.titleLarge) }
        val primi = piuIndossati(g.capi)
        if (primi.isEmpty()) item { Text("Nessun utilizzo registrato.") }
        items(primi, key = { "piu-" + it.id }) { Text("${it.nome} · " + if (it.indossato.size == 1) "1 volta" else "${it.indossato.size} volte") }
    }
}
