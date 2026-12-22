package app.atelier.wardrobe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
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
import app.atelier.wardrobe.dati.Capo
import app.atelier.wardrobe.dati.Guardaroba
import app.atelier.wardrobe.dati.Look

/** Il mosaico del sito: il primo capo a sinistra, gli altri due impilati a destra. */
@Composable
private fun Mosaico(capi: List<Capo>, m: Modellino, onCapo: (String) -> Unit) {
    @Composable
    fun Pezzo(c: Capo, modifier: Modifier) =
        Foto(c, m.archivio.foto(c.id), modifier.clip(RoundedCornerShape(14.dp)).clickable { onCapo(c.id) })
    Row(Modifier.fillMaxWidth().aspectRatio(0.95f), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        Pezzo(capi.first(), Modifier.weight(1f).aspectRatio(0.75f))
        if (capi.size > 1) Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            capi.drop(1).take(2).forEach { Pezzo(it, Modifier.weight(1f).fillMaxWidth()) }
        }
    }
}

@Composable
private fun SchedaLook(look: Look, capi: List<Capo>, m: Modellino, onCapo: (String) -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box {
                    IconButton({ menu = true }) { Icon(painterResource(R.drawable.ic_altro), "Altro") }
                    DropdownMenu(menu, { menu = false }) { DropdownMenuItem({ Text("Rimuovi il look") }, { menu = false; m.eliminaLook(look.id) }) }
                }
                IconToggleButton(look.preferito, { m.preferitoLook(look.id) }) {
                    Icon(painterResource(R.drawable.ic_cuore), "Preferito", tint = if (look.preferito) Oro else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            if (capi.isEmpty()) Text(look.composizione, Modifier.fillMaxWidth().padding(8.dp)) else Mosaico(capi, m, onCapo)
        }
        Text(look.nome, style = MaterialTheme.typography.titleLarge, maxLines = 1)
        Text(if (capi.size == 1) "1 capo" else "${capi.size} capi", color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ m.indosso(capi.map { it.id }) }, Modifier.weight(1f).height(48.dp), enabled = capi.isNotEmpty()) { Text("Indossa") }
            OutlinedButton({ m.duplicaLook(look.id) }, Modifier.weight(1f).height(48.dp)) { Text("Duplica") }
        }
    }
}

@Composable
fun LookSchermata(g: Guardaroba, m: Modellino, onCapo: (String) -> Unit, onNuovo: () -> Unit) {
    var cerca by rememberSaveable { mutableStateOf("") }
    val perId = remember(g) { g.capi.associateBy { it.id } }
    val visibili = remember(g, cerca) { g.look.filter { it.nome.contains(cerca.trim(), ignoreCase = true) } }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 20.dp, bottom = SottoBarra + 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Intestazione("Look", g.look.size, "Nuovo look", onNuovo)
            OutlinedTextField(
                cerca, { cerca = it }, Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(14.dp),
                placeholder = { Text("Cerca look…") }, leadingIcon = { Icon(painterResource(R.drawable.ic_cerca), null) },
            )
            if (visibili.isEmpty()) Text("Nessun look: creane uno con il più.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val pagine = rememberPagerState { visibili.size }
        HorizontalPager(pagine, contentPadding = PaddingValues(start = 16.dp, end = 72.dp), pageSpacing = 12.dp, verticalAlignment = Alignment.Top) { i ->
            visibili.getOrNull(i)?.let { look -> SchedaLook(look, look.capi.mapNotNull { perId[it] }, m, onCapo) }
        }
    }
}
