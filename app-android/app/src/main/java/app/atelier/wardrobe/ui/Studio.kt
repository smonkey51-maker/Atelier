package app.atelier.wardrobe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import app.atelier.wardrobe.Modellino
import app.atelier.wardrobe.dati.*

/** I posti sopravvivono alla rotazione come elenco: identificativo, x, y, scala. */
private val SalvaPosti = listSaver<Map<String, Posto>, Any>(
    save = { posti -> posti.flatMap { (id, p) -> listOf(id, p.x, p.y, p.scala) } },
    restore = { v -> v.chunked(4).associate { (id, x, y, s) -> id as String to Posto(x as Float, y as Float, s as Float) } },
)

/** Si compone un look posando i capi sul piano: si trascinano con un dito e si ingrandiscono con due. */
@Composable
fun Studio(g: Guardaroba, look: Look?, m: Modellino, onChiudi: () -> Unit) {
    var nome by rememberSaveable { mutableStateOf(look?.nome.orEmpty()) }
    // L'ordine è quello di sovrapposizione: l'ultimo toccato sta davanti.
    var scelti by rememberSaveable { mutableStateOf(look?.capi.orEmpty().filter { id -> g.capi.any { it.id == id } }) }
    // Solo i capi spostati a mano; gli altri si sistemano da soli a ogni aggiunta.
    var spostati by rememberSaveable(stateSaver = SalvaPosti) { mutableStateOf(look?.posizioni.orEmpty()) }
    var reparto by rememberSaveable { mutableIntStateOf(0) }
    val perId = remember(g) { g.capi.associateBy { it.id } }
    val capi = scelti.mapNotNull { perId[it] }
    val posti by rememberUpdatedState(remember(scelti.toSet(), spostati) { disponi(capi) + spostati })
    val reparti = remember(g) { CATEGORIE.filter { c -> g.capi.any { it.categoria == c } } }
    Column(Fondo.imePadding().padding(top = 8.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Box(Modifier.padding(horizontal = 16.dp)) {
            TestataPagina(if (look == null) "Studio" else "Modifica", onChiudi) {
                if (spostati.isNotEmpty()) TextButton({ spostati = emptyMap() }) { Text("Riordina") }
            }
        }
        Box(Modifier.weight(1f).padding(horizontal = 16.dp).fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(Carta).padding(10.dp), contentAlignment = Alignment.Center) {
            if (capi.isEmpty()) Text("Tocca i capi qui sotto per posarli,\npoi spostali con il dito.", color = Inchiostro, textAlign = TextAlign.Center)
            else BoxWithConstraints(Modifier.aspectRatio(FORMA_TELA)) {
                val tela = constraints
                capi.forEach { c ->
                    key(c.id) {
                        val p = posti.getValue(c.id)
                        val larghezza = maxWidth * p.scala
                        val altezza = larghezza * ALTEZZA_CAPO
                        Foto(
                            c, m.archivio.daMostrare(c),
                            Modifier.offset(maxWidth * p.x - larghezza / 2, maxHeight * p.y - altezza / 2).size(larghezza, altezza)
                                .pointerInput(c.id, tela) {
                                    detectTransformGestures { _, spostamento, zoom, _ ->
                                        val ora = spostati[c.id] ?: posti[c.id] ?: return@detectTransformGestures
                                        // Al primo movimento si fissano tutti, così gli altri non saltano; il centro resta sul piano.
                                        spostati = posti + spostati + (c.id to Posto(
                                            (ora.x + spostamento.x / tela.maxWidth).coerceIn(0f, 1f),
                                            (ora.y + spostamento.y / tela.maxHeight).coerceIn(0f, 1f),
                                            (ora.scala * zoom).coerceIn(0.12f, 0.95f),
                                        ))
                                        if (scelti.last() != c.id) scelti = scelti - c.id + c.id
                                    }
                                }.clip(RoundedCornerShape(16.dp)),
                        )
                    }
                }
            }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
            items(reparti) { c ->
                val qui = reparti.getOrNull(reparto) == c
                FilterChip(qui, { reparto = reparti.indexOf(c) }, { Text(c) }, shape = if (qui) CircleShape else RoundedCornerShape(12.dp))
            }
        }
        LazyRow(Modifier.height(104.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(horizontal = 16.dp)) {
            items(g.capi.filter { it.categoria == reparti.getOrNull(reparto) }, key = { it.id }) { c ->
                val scelto = c.id in scelti
                Box(
                    Modifier.fillMaxHeight().aspectRatio(0.8f).semantics { contentDescription = c.nome }
                        .toggleable(scelto, role = Role.Checkbox) {
                            scelti = if (scelto) scelti - c.id else scelti + c.id
                            if (scelto) spostati = spostati - c.id
                        },
                ) {
                    Tessera(c, m, Modifier.fillMaxSize(), null)
                    if (scelto) Box(Modifier.matchParentSize().border(3.dp, Salvia, RoundedCornerShape(24.dp)))
                }
            }
        }
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Campo(nome, "Nome del look", Modifier.weight(1.4f)) { nome = it }
            Button(
                { m.salvaLook(look?.id, nome, scelti, spostati.filterKeys { it in scelti }); onChiudi() },
                Modifier.weight(1f).height(56.dp), enabled = nome.isNotBlank() && scelti.isNotEmpty(),
            ) { TestoTasto("Salva") }
        }
    }
}
