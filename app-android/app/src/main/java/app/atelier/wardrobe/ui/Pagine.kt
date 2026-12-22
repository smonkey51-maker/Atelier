package app.atelier.wardrobe.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import app.atelier.wardrobe.Modellino
import app.atelier.wardrobe.R
import app.atelier.wardrobe.dati.*

private val Angoli = RoundedCornerShape(20.dp)

@Composable
private fun Titolo(testo: String) {
    Text(testo, Modifier.padding(bottom = 8.dp), style = MaterialTheme.typography.displaySmall)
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
