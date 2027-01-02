package app.atelier.wardrobe.ui

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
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

@Composable
private fun SchedaLook(look: Look, capi: List<Capo>, m: Modellino, onCapo: (String) -> Unit, onModifica: () -> Unit) {
    var menu by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Column(Modifier.weight(1f).clip(RoundedCornerShape(32.dp)).background(Carta).padding(10.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Box {
                    IconButton({ menu = true }) { Icon(painterResource(R.drawable.ic_altro), "Altro", tint = Inchiostro) }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem({ Text("Duplica") }, { menu = false; m.duplicaLook(look.id) })
                        DropdownMenuItem({ Text("Rimuovi il look") }, { menu = false; m.eliminaLook(look.id) })
                    }
                }
                IconToggleButton(look.preferito, { m.preferitoLook(look.id) }) {
                    Icon(painterResource(if (look.preferito) R.drawable.ic_cuore_pieno else R.drawable.ic_cuore), "Preferito", tint = if (look.preferito) OroScuro else Inchiostro)
                }
            }
            if (capi.isEmpty()) Text(look.composizione, Modifier.fillMaxWidth().padding(8.dp), color = Inchiostro) else Composizione(capi, m, Modifier.fillMaxWidth().weight(1f), look.posizioni, onCapo)
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(look.nome, Modifier.weight(1f), style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(if (capi.size == 1) "1 capo" else "${capi.size} capi", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button({ m.indosso(capi.map { it.id }) }, Modifier.weight(1f).height(56.dp), enabled = capi.isNotEmpty()) { TestoTasto("Indossa") }
            OutlinedButton(onModifica, Modifier.weight(1f).height(56.dp)) { TestoTasto("Modifica") }
        }
    }
}

@Composable
fun LookSchermata(g: Guardaroba, m: Modellino, onCapo: (String) -> Unit, onNuovo: () -> Unit, onModifica: (String) -> Unit) {
    var cerca by rememberSaveable { mutableStateOf("") }
    val perId = remember(g) { g.capi.associateBy { it.id } }
    val visibili = remember(g, cerca) { g.look.filter { it.nome.contains(cerca.trim(), ignoreCase = true) } }
    Column(Modifier.fillMaxSize().navigationBarsPadding().padding(top = 12.dp, bottom = SottoBarra), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Intestazione("Look", g.look.size, "Nuovo look", onNuovo)
            OutlinedTextField(
                cerca, { cerca = it }, Modifier.fillMaxWidth(), singleLine = true, shape = CircleShape,
                placeholder = { Text("Cerca look…") }, leadingIcon = { Icon(painterResource(R.drawable.ic_cerca), null) },
            )
            if (visibili.isEmpty()) Text("Ancora nessun look. Tocca + in alto e mettine insieme uno con i tuoi capi.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val pagine = rememberPagerState { visibili.size }
        HorizontalPager(pagine, Modifier.weight(1f), contentPadding = PaddingValues(start = 16.dp, end = if (visibili.size > 1) 56.dp else 16.dp), pageSpacing = 12.dp, verticalAlignment = Alignment.Top) { i ->
            visibili.getOrNull(i)?.let { look -> Box(Modifier.compari(i)) { SchedaLook(look, look.capi.mapNotNull { perId[it] }, m, onCapo) { onModifica(look.id) } } }
        }
    }
}
