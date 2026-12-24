package app.atelier.wardrobe.ui

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import android.graphics.ImageDecoder
import java.util.Locale
import java.time.format.DateTimeFormatter
import java.time.LocalDate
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

private val Fondo @Composable get() = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).systemBarsPadding()
private val LEGGIBILE = DateTimeFormatter.ofPattern("d MMMM", Locale.ITALY)

private fun quandoIndossato(volte: List<String>): String {
    if (volte.isEmpty()) return "Non ancora"
    val ultima = runCatching { LocalDate.parse(volte.last().take(10)).format(LEGGIBILE) }.getOrDefault(volte.last())
    return (if (volte.size == 1) "1 volta" else "${volte.size} volte") + ", l'ultima il $ultima"
}

/** Una caratteristica del capo nella sua mattonella. */
@Composable
private fun Dato(nome: String, valore: String, modifier: Modifier) {
    Column(modifier.clip(RoundedCornerShape(20.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(horizontal = 14.dp, vertical = 10.dp)) {
        Text(nome, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valore, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

/** La scheda di un capo: foto grande, caratteristiche a due a due e i comandi sempre a portata di dito. */
@Composable
fun Scheda(capo: Capo, m: Modellino, onIndietro: () -> Unit) {
    var conferma by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    Column(Fondo.padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TestataPagina(capo.nome, onIndietro) {
            IconToggleButton(capo.preferito, { m.preferito(capo.id) }) {
                Icon(painterResource(R.drawable.ic_cuore), "Preferito", tint = if (capo.preferito) Oro else MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Box {
                IconButton({ menu = true }) { Icon(painterResource(R.drawable.ic_altro), "Altro") }
                DropdownMenu(menu, { menu = false }) {
                    DropdownMenuItem({ Text("Elimina il capo", color = MaterialTheme.colorScheme.error) }, { menu = false; conferma = true })
                }
            }
        }
        BoxWithConstraints(Modifier.weight(1f)) {
            val altezzaFoto = (maxHeight * 0.58f).coerceAtLeast(200.dp)
            Column(Modifier.fillMaxSize().clip(RoundedCornerShape(32.dp)).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Foto(capo, m.archivio.foto(capo.id), Modifier.fillMaxWidth().height(altezzaFoto).clip(RoundedCornerShape(32.dp)), lato = 900)
                listOf(
                    "Categoria" to capo.categoria, "Colore" to capo.colore, "Materiale" to capo.materiale, "Vestibilità" to capo.vestibilita,
                    "Stagione" to capo.stagione, "Occasioni" to capo.occasioni,
                ).filter { it.second.isNotBlank() }.chunked(2).forEach { coppia ->
                    Row(Modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        coppia.forEach { (nome, valore) -> Dato(nome, valore, Modifier.weight(1f).fillMaxHeight()) }
                    }
                }
                Dato("Indossato", quandoIndossato(capo.indossato), Modifier.fillMaxWidth())
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ m.indosso(listOf(capo.id)) }, Modifier.weight(1f).height(56.dp)) { TestoTasto("Indosso oggi") }
            OutlinedButton({ m.lavatrice(capo.id) }, Modifier.weight(1f).height(56.dp)) { TestoTasto(if (capo.inLavatrice) "È pulito" else "In lavatrice") }
        }
    }
    if (conferma) AlertDialog(
        onDismissRequest = { conferma = false },
        title = { Text("Eliminare il capo?") },
        text = { Text("La scheda e la foto vengono cancellate dal telefono.") },
        confirmButton = { TextButton({ conferma = false; m.elimina(capo.id); onIndietro() }) { Text("Elimina") } },
        dismissButton = { TextButton({ conferma = false }) { Text("Annulla") } },
    )
}

/** Anteprima leggera della foto appena scelta. */
@Composable
private fun anteprima(foto: Uri?): ImageBitmap? {
    val contesto = LocalContext.current
    return produceState<ImageBitmap?>(null, foto) {
        value = foto?.let { uri ->
            withContext(Dispatchers.IO) {
                runCatching {
                    ImageDecoder.decodeBitmap(ImageDecoder.createSource(contesto.contentResolver, uri)) { d, info, _ ->
                        val lato = maxOf(info.size.width, info.size.height)
                        if (lato > 900) d.setTargetSize(info.size.width * 900 / lato, info.size.height * 900 / lato)
                    }.asImageBitmap()
                }.getOrNull()
            }
        }
    }.value
}

@Composable
private fun Campo(valore: String, nome: String, modifier: Modifier = Modifier, onCambia: (String) -> Unit) {
    OutlinedTextField(valore, onCambia, modifier.fillMaxWidth(), label = { Text(nome, maxLines = 1, overflow = TextOverflow.Ellipsis) }, singleLine = true, shape = RoundedCornerShape(20.dp))
}

@Composable
fun NuovoCapo(m: Modellino, onChiudi: () -> Unit) {
    var tipo by rememberSaveable { mutableStateOf("") }
    var categoria by rememberSaveable { mutableStateOf(CATEGORIE.first()) }
    var colore by rememberSaveable { mutableStateOf("") }
    var stagione by rememberSaveable { mutableStateOf("") }
    var foto by rememberSaveable { mutableStateOf<Uri?>(null) }
    val scegli = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) foto = it }
    val immagine = anteprima(foto)
    Column(Fondo.imePadding().padding(top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.padding(horizontal = 16.dp)) { TestataPagina("Nuovo capo", onChiudi) }
        BoxWithConstraints(Modifier.weight(1f)) {
            val altezzaFoto = (maxHeight * 0.45f).coerceAtLeast(160.dp)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(altezzaFoto).clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
                        .clickable(role = Role.Button) { scegli.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (immagine != null) Image(immagine, "Foto scelta, tocca per cambiarla", Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                    else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(64.dp).clip(CircleShape).background(Salvia), contentAlignment = Alignment.Center) { Icon(painterResource(R.drawable.ic_piu), null, tint = Inchiostro) }
                        Text("Scegli una foto", fontWeight = FontWeight.SemiBold)
                    }
                }
                Campo(tipo, "Tipo, per esempio Camicia bianca", Modifier.padding(horizontal = 16.dp)) { tipo = it }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
                    items(CATEGORIE) { c -> FilterChip(categoria == c, { categoria = c }, { Text(c) }, shape = if (categoria == c) CircleShape else RoundedCornerShape(12.dp)) }
                }
                Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Campo(colore, "Colore", Modifier.weight(1f)) { colore = it }
                    Campo(stagione, "Stagione", Modifier.weight(1f)) { stagione = it }
                }
            }
        }
        Button({ m.aggiungi(tipo, categoria, colore, stagione, foto); onChiudi() }, Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(56.dp), enabled = tipo.isNotBlank()) { TestoTasto("Salva il capo") }
    }
}

@Composable
fun NuovoLook(g: Guardaroba, m: Modellino, onChiudi: () -> Unit) {
    var nome by rememberSaveable { mutableStateOf("") }
    var scelti by rememberSaveable { mutableStateOf(listOf<String>()) }
    Column(Fondo.imePadding().padding(horizontal = 16.dp).padding(top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        TestataPagina("Nuovo look", onChiudi)
        Campo(nome, "Nome del look") { nome = it }
        LazyVerticalGrid(
            GridCells.Fixed(3), Modifier.weight(1f).clip(RoundedCornerShape(24.dp)),
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(g.capi, key = { it.id }) { c ->
                val posto = scelti.indexOf(c.id)
                val scelto = posto >= 0
                // Si tocca la foto: il bordo e il numero dicono quali capi ci sono e in che ordine.
                Box(
                    Modifier.aspectRatio(0.78f).semantics { contentDescription = c.nome }
                        .toggleable(scelto, role = Role.Checkbox) { scelti = if (scelto) scelti - c.id else scelti + c.id },
                ) {
                    Tessera(c, m, Modifier.fillMaxSize(), null)
                    if (scelto) {
                        Box(Modifier.matchParentSize().border(3.dp, Salvia, RoundedCornerShape(24.dp)))
                        Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(28.dp).clip(CircleShape).background(Salvia), contentAlignment = Alignment.Center) {
                            Text("${posto + 1}", color = Inchiostro, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        Button({ m.creaLook(nome, scelti); onChiudi() }, Modifier.fillMaxWidth().height(56.dp), enabled = nome.isNotBlank() && scelti.isNotEmpty()) {
            TestoTasto(when { scelti.isEmpty() -> "Scegli i capi"; nome.isBlank() -> "Dai un nome al look"; else -> "Salva il look" })
        }
    }
}
