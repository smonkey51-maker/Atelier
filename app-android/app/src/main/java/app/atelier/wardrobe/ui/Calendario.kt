package app.atelier.wardrobe.ui

import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import app.atelier.wardrobe.Modellino
import app.atelier.wardrobe.dati.Guardaroba
import app.atelier.wardrobe.dati.ideaDelGiorno
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val ITALIANO = Locale.ITALY
private val MESE = DateTimeFormatter.ofPattern("MMMM yyyy", ITALIANO)
private val GIORNO = DateTimeFormatter.ofPattern("EEEE d MMMM", ITALIANO)
private val INIZIALE = DateTimeFormatter.ofPattern("EEEEE", ITALIANO)

/** La settimana che arriva, con una proposta di look per ogni giorno. */
@Composable
fun Calendario(g: Guardaroba, m: Modellino, onCapo: (String) -> Unit, onNuovo: () -> Unit) {
    val oggi = LocalDate.now()
    var scelto by rememberSaveable { mutableIntStateOf(0) }
    var giro by rememberSaveable { mutableIntStateOf(0) }
    val data = oggi.plusDays(scelto.toLong())
    val idea = remember(g, scelto, giro, oggi) { ideaDelGiorno(g.capi, scelto + giro, oggi) }
    val indossato = scelto == 0 && idea.isNotEmpty() && idea.all { oggi.toString() in it.indossato }
    Column(
        Modifier.fillMaxSize().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = SottoBarra),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Intestazione("Calendario", null, "Nuovo look", onNuovo)
        Text(data.format(MESE).replaceFirstChar(Char::uppercase), color = MaterialTheme.colorScheme.onSurfaceVariant)
        // I giorni come pillole alte: tutta la colonna si tocca, quella scelta è piena.
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(7) { i ->
                val d = oggi.plusDays(i.toLong())
                val qui = i == scelto
                Column(
                    Modifier.weight(1f).clip(CircleShape).background(if (qui) Salvia else MaterialTheme.colorScheme.surfaceContainer)
                        .selectable(qui, role = Role.Tab) { scelto = i; giro = 0 }.padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(d.format(INIZIALE).uppercase(ITALIANO), fontSize = 12.sp, color = if (qui) Inchiostro else MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${d.dayOfMonth}", fontWeight = FontWeight.SemiBold, color = if (qui) Inchiostro else Crema)
                }
            }
        }
        Text((if (scelto == 0) "Oggi · " else "") + data.format(GIORNO).replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.titleLarge)
        if (idea.isEmpty()) Text("Servono capi puliti: maglie o camicie, pantaloni e scarpe.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        else {
            // Il look del giorno occupa tutto quello che resta: un capo grande, gli altri impilati accanto.
            Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tessera(idea.first(), m, Modifier.weight(1.2f).fillMaxHeight()) { onCapo(idea.first().id) }
                if (idea.size > 1) Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    idea.drop(1).forEach { c -> Tessera(c, m, Modifier.weight(1f).fillMaxWidth()) { onCapo(c.id) } }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (scelto == 0) Button({ m.indosso(idea.map { it.id }) }, Modifier.weight(1f).height(56.dp), enabled = !indossato) { TestoTasto(if (indossato) "Indossato oggi" else "Indosso questo") }
                OutlinedButton({ giro++ }, Modifier.weight(1f).height(56.dp)) { TestoTasto("Cambia look") }
            }
        }
    }
}
