package app.atelier.wardrobe.ui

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
    val idea = remember(g, scelto, giro) { ideaDelGiorno(g.capi, scelto + giro) }
    Column(
        Modifier.fillMaxSize().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = SottoBarra),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Intestazione("Calendario", null, "Nuovo look", onNuovo)
        Text(data.format(MESE).replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.titleLarge)
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            repeat(7) { i ->
                val d = oggi.plusDays(i.toLong())
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(d.format(INIZIALE).uppercase(ITALIANO), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Box(
                        Modifier.size(44.dp).clip(CircleShape).background(if (i == scelto) Salvia else Inchiostro)
                            .selectable(i == scelto, role = Role.Tab) { scelto = i; giro = 0 },
                        contentAlignment = Alignment.Center,
                    ) { Text("${d.dayOfMonth}", color = if (i == scelto) Inchiostro else Crema) }
                }
            }
        }
        Text((if (scelto == 0) "Oggi · " else "") + data.format(GIORNO).replaceFirstChar(Char::uppercase), style = MaterialTheme.typography.titleLarge)
        if (idea.isEmpty()) Text("Servono capi puliti: maglie o camicie, pantaloni e scarpe.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        else {
            // Le foto prendono lo spazio che resta, fino alla loro altezza naturale.
            Row(Modifier.weight(1f, fill = false).heightIn(max = 190.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                idea.forEach { c -> Tessera(c, m, Modifier.weight(1f).fillMaxHeight()) { onCapo(c.id) } }
                repeat(3 - idea.size) { Spacer(Modifier.weight(1f)) }
            }
            if (scelto == 0) Button({ m.indosso(idea.map { it.id }) }, Modifier.fillMaxWidth().height(48.dp)) { Text("Indosso questo") }
            OutlinedButton({ giro++ }, Modifier.fillMaxWidth().height(48.dp)) { Text("Cambia look") }
        }
    }
}
