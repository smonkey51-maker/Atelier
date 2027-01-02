package app.atelier.wardrobe.ui

import androidx.activity.compose.BackHandler
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.draw.paint
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import app.atelier.wardrobe.Modellino
import app.atelier.wardrobe.R
import app.atelier.wardrobe.dati.*

/** Dietro a ogni pagina la modella della copertina, appena accennata: i testi restano crema su quasi nero. */
@Composable
fun Modifier.passerella(): Modifier = fillMaxSize().background(MaterialTheme.colorScheme.background)
    .paint(painterResource(R.drawable.campagna), sizeToIntrinsics = false, contentScale = ContentScale.Crop, alpha = .17f)

val Fondo @Composable get() = Modifier.passerella().systemBarsPadding()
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
        Text(valore, fontWeight = FontWeight.SemiBold, maxLines = 3, overflow = TextOverflow.Ellipsis)
    }
}

/** La scheda di un capo: foto grande, caratteristiche a due a due e i comandi sempre a portata di dito. */
@Composable
fun Scheda(capo: Capo, m: Modellino, onIndietro: () -> Unit) {
    var modifica by rememberSaveable(capo.id) { mutableStateOf(false) }
    if (modifica) {
        BackHandler { modifica = false }
        NuovoCapo(m, capo) { modifica = false }
        return
    }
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
                    DropdownMenuItem({ Text("Modifica") }, { menu = false; modifica = true })
                    val senzaSfondo = m.archivio.daMostrare(capo).extension == "webp"
                    if (m.archivio.foto(capo.id).exists()) DropdownMenuItem({ Text(if (senzaSfondo) "Usa la foto originale" else "Togli lo sfondo") }, { menu = false; m.usaOriginale(capo.id, senzaSfondo) })
                    DropdownMenuItem({ Text("Elimina il capo", color = MaterialTheme.colorScheme.error) }, { menu = false; conferma = true })
                }
            }
        }
        BoxWithConstraints(Modifier.weight(1f)) {
            val altezzaFoto = (maxHeight * 0.58f).coerceAtLeast(200.dp)
            Column(Modifier.fillMaxSize().clip(RoundedCornerShape(32.dp)).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val file = m.archivio.daMostrare(capo)
                val piano = if (file.extension == "webp") Modifier.background(Carta).padding(20.dp) else Modifier
                Foto(capo, file, Modifier.compari(0).fillMaxWidth().height(altezzaFoto).clip(RoundedCornerShape(32.dp)).then(piano), lato = 900)
                listOf(
                    "Categoria" to capo.categoria, "Colore" to capo.colore, "Materiale" to capo.materiale, "Vestibilità" to capo.vestibilita,
                    "Stagione" to capo.stagione, "Occasioni" to capo.occasioni,
                ).filter { it.second.isNotBlank() }.chunked(2).forEachIndexed { i, coppia ->
                    Row(Modifier.compari(i + 1).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        coppia.forEach { (nome, valore) -> Dato(nome, valore, Modifier.weight(1f).fillMaxHeight()) }
                    }
                }
                Dato("Indossato", quandoIndossato(capo.indossato), Modifier.compari(4).fillMaxWidth())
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
fun Campo(valore: String, nome: String, modifier: Modifier = Modifier, onCambia: (String) -> Unit) {
    OutlinedTextField(valore, onCambia, modifier.fillMaxWidth(), label = { Text(nome, maxLines = 1, overflow = TextOverflow.Ellipsis) }, singleLine = true, shape = RoundedCornerShape(20.dp))
}

/** Una domanda con le sue risposte a pillole; se ne può scegliere più d'una. */
@Composable
private fun Domanda(testo: String, voci: List<String>, scelta: (String) -> Boolean, onTocca: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(testo, Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleSmall)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
            items(voci) { v -> FilterChip(scelta(v), { onTocca(v) }, { Text(v) }, shape = if (scelta(v)) CircleShape else RoundedCornerShape(12.dp)) }
        }
    }
}

/** Un capo nuovo, oppure quello già nel guardaroba da correggere. */
@Composable
fun NuovoCapo(m: Modellino, daCorreggere: Capo? = null, onChiudi: () -> Unit) {
    var tipo by rememberSaveable { mutableStateOf(daCorreggere?.tipo.orEmpty()) }
    var categoria by rememberSaveable { mutableStateOf(daCorreggere?.categoria ?: CATEGORIE.first()) }
    var colore by rememberSaveable { mutableStateOf(daCorreggere?.colore.orEmpty()) }
    var stagione by rememberSaveable { mutableStateOf(daCorreggere?.stagione.orEmpty()) }
    var occasioni by rememberSaveable { mutableStateOf(daCorreggere?.occasioni.orEmpty()) }
    var foto by rememberSaveable { mutableStateOf<Uri?>(null) }
    val scegli = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) foto = it }
    val immagine = anteprima(foto)
    Column(Fondo.imePadding().padding(top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.padding(horizontal = 16.dp)) { TestataPagina(if (daCorreggere == null) "Nuovo capo" else "Modifica il capo", onChiudi) }
        BoxWithConstraints(Modifier.weight(1f)) {
            val altezzaFoto = (maxHeight * 0.45f).coerceAtLeast(160.dp)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(
                    Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(altezzaFoto).clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.surfaceContainer)
                        .clickable(role = Role.Button) { scegli.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                    contentAlignment = Alignment.Center,
                ) {
                    if (immagine != null) Image(immagine, "Foto scelta, tocca per cambiarla", Modifier.matchParentSize(), contentScale = ContentScale.Crop)
                    else if (daCorreggere != null && m.archivio.daMostrare(daCorreggere).exists()) {
                        Foto(daCorreggere, m.archivio.daMostrare(daCorreggere), Modifier.matchParentSize(), lato = 900)
                        Text(
                            "Tocca per cambiare foto",
                            Modifier.align(Alignment.BottomCenter).padding(12.dp).clip(CircleShape).background(Inchiostro.copy(alpha = 0.8f)).padding(horizontal = 14.dp, vertical = 6.dp),
                            color = Crema, style = MaterialTheme.typography.labelMedium,
                        )
                    } else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(Modifier.size(64.dp).clip(CircleShape).background(Salvia), contentAlignment = Alignment.Center) { Icon(painterResource(R.drawable.ic_piu), null, tint = Inchiostro) }
                        Text("Scegli una foto", fontWeight = FontWeight.SemiBold)
                    }
                }
                if (immagine != null) Text("Dopo il salvataggio tolgo lo sfondo. L'originale resta.", Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Campo(tipo, "Che capo è? Es. Camicia bianca", Modifier.padding(horizontal = 16.dp)) { tipo = it }
                Domanda("Dove lo metti?", CATEGORIE, { it == categoria }) { categoria = it }
                Campo(colore, "Colore", Modifier.padding(horizontal = 16.dp)) { colore = it }
                Domanda("Quando lo porti?", STAGIONI, { inElenco(stagione, it) }) { stagione = toccaStagione(stagione, it) }
                Domanda("Per quali occasioni?", Occasione.entries.map { it.nome }, { o -> Occasione.entries.first { it.nome == o }.parole.containsMatchIn(occasioni) }) { occasioni = toccaOccasione(occasioni, it) }
            }
        }
        if (tipo.isBlank()) Text("Scrivi che capo è, poi puoi salvarlo.", Modifier.padding(horizontal = 24.dp), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Button({ m.salvaCapo(daCorreggere?.id, tipo, categoria, colore, stagione, occasioni, foto); onChiudi() }, Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(56.dp), enabled = tipo.isNotBlank()) { TestoTasto(if (daCorreggere == null) "Salva il capo" else "Salva le modifiche") }
    }
}
