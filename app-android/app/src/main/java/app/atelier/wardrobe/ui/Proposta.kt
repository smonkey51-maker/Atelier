package app.atelier.wardrobe.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.atelier.wardrobe.Modellino
import app.atelier.wardrobe.R
import app.atelier.wardrobe.dati.*
import java.time.LocalDate

/** I capi posati sul piano chiaro, dove li ha messi lo Studio oppure da soli. */
@Composable
fun Composizione(capi: List<Capo>, m: Modellino, modifier: Modifier, posizioni: Map<String, Posto> = emptyMap(), onCapo: (String) -> Unit) {
    val posti = remember(capi, posizioni) { disponi(capi) + posizioni }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        // Dove c'è poca altezza i capi stanno in fila, altrimenti diventerebbero minuscoli.
        if (posizioni.isEmpty() && maxWidth > maxHeight * 1.5f) Row(Modifier.fillMaxSize().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            capi.forEach { c ->
                val file = m.archivio.daMostrare(c)
                Foto(c, file, Modifier.weight(1f).fillMaxHeight().rimbalzo().then(if (file.extension == "webp") Modifier else Modifier.clip(RoundedCornerShape(12.dp))).clickable { onCapo(c.id) })
            }
        } else BoxWithConstraints(Modifier.aspectRatio(FORMA_TELA)) {
            capi.forEach { c ->
                val p = posti.getValue(c.id)
                val larghezza = maxWidth * p.scala
                val altezza = larghezza * ALTEZZA_CAPO
                val file = m.archivio.daMostrare(c)
                Foto(
                    c, file,
                    Modifier.offset(maxWidth * p.x - larghezza / 2, maxHeight * p.y - altezza / 2).size(larghezza, altezza)
                        .then(if (file.extension == "webp") Modifier else Modifier.clip(RoundedCornerShape(16.dp))).clickable { onCapo(c.id) },
                )
            }
        }
    }
}

@Composable
private fun Carta(p: Proposta, posto: String, piace: Boolean, m: Modellino, onCapo: (String) -> Unit) {
    Column(Modifier.fillMaxSize().clip(RoundedCornerShape(32.dp)).background(Carta).padding(start = 14.dp, end = 6.dp, top = 10.dp, bottom = 6.dp)) {
        Box(Modifier.weight(1f).fillMaxWidth().padding(end = 8.dp)) {
            Composizione(p.capi, m, Modifier.fillMaxSize(), onCapo = onCapo)
            Text(posto, Modifier.align(Alignment.TopStart), fontSize = 12.sp, color = Inchiostro.copy(alpha = 0.7f))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(p.titolo, style = MaterialTheme.typography.titleLarge, color = Inchiostro, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(p.nota, fontSize = 12.sp, lineHeight = 15.sp, color = Inchiostro.copy(alpha = 0.75f), maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            IconButton({ m.scarta(p) }) { Icon(painterResource(R.drawable.ic_scarta), "Non mi piace", tint = Inchiostro) }
            IconToggleButton(piace, { m.piace(p) }) {
                Icon(painterResource(if (piace) R.drawable.ic_cuore_pieno else R.drawable.ic_cuore), "Mi piace, salva nei look", tint = if (piace) OroScuro else Inchiostro)
            }
        }
    }
}

/** Le proposte di un giorno, una per pagina; oggi quella davanti si può indossare. */
@Composable
fun ColumnScope.ProposteDelGiorno(g: Guardaroba, m: Modellino, data: LocalDate, occasione: Occasione?, tempo: Tempo?, onCapo: (String) -> Unit) {
    val idee = remember(g, data, occasione, tempo) { proposte(g, data, occasione, tempo) }
    if (idee.isEmpty()) {
        Column(Modifier.weight(1f).fillMaxWidth(), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                if (g.scartati.isEmpty()) "Servono capi puliti: maglie o camicie, pantaloni e scarpe." else "Non ci sono altri abbinamenti tra i capi puliti.",
                color = Crema, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            if (g.scartati.isNotEmpty()) TextButton(m::dimenticaScarti) { Text("Riproponi anche quelli scartati") }
        }
        return
    }
    val pagine = rememberPagerState { idee.size }
    LaunchedEffect(data, occasione) { pagine.scrollToPage(0) }
    HorizontalPager(
        pagine, Modifier.weight(1f), contentPadding = PaddingValues(start = 16.dp, end = if (idee.size > 1) 40.dp else 16.dp), pageSpacing = 10.dp,
    ) { i ->
        idee.getOrNull(i)?.let { p -> Box(Modifier.compari(i)) { Carta(p, "${i + 1} di ${idee.size}", g.look.any { it.capi.toSet() == p.ids }, m, onCapo) } }
    }
    if (data == LocalDate.now()) {
        val davanti = idee[pagine.currentPage.coerceIn(idee.indices)]
        val indossato = davanti.capi.all { data.toString() in it.indossato }
        Button({ m.indosso(davanti.capi.map { it.id }) }, Modifier.padding(horizontal = 16.dp).fillMaxWidth().height(56.dp), enabled = !indossato) {
            TestoTasto(if (indossato) "Indossato oggi" else "Indosso questo")
        }
    }
}
