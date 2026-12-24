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
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
    val previsioni by m.previsioni.collectAsStateWithLifecycle()
    val occasione by m.occasione.collectAsStateWithLifecycle()
    val data = oggi.plusDays(scelto.toLong())
    val tempo = previsioni?.del(data)
    Column(
        Modifier.fillMaxSize().navigationBarsPadding().padding(top = 12.dp, bottom = SottoBarra),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(Modifier.padding(horizontal = 16.dp)) { Intestazione("Calendario", null, "Nuovo look", onNuovo) }
        Text(data.format(MESE).replaceFirstChar(Char::uppercase), Modifier.padding(horizontal = 16.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
        // I giorni come pillole alte: tutta la colonna si tocca, quella scelta è piena.
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            repeat(7) { i ->
                val d = oggi.plusDays(i.toLong())
                val qui = i == scelto
                Column(
                    Modifier.weight(1f).clip(CircleShape).background(if (qui) Salvia else MaterialTheme.colorScheme.surfaceContainer)
                        .selectable(qui, role = Role.Tab) { scelto = i }.padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(d.format(INIZIALE).uppercase(ITALIANO), fontSize = 12.sp, color = if (qui) Inchiostro else MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("${d.dayOfMonth}", fontWeight = FontWeight.SemiBold, color = if (qui) Inchiostro else Crema)
                }
            }
        }
        Text((if (scelto == 0) "Oggi · " else "") + data.format(GIORNO).replaceFirstChar(Char::uppercase), Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.titleLarge)
        if (tempo != null) Text("${tempo.min}–${tempo.max}° · ${tempo.cielo}" + if (tempo.pioggia > 0) " · pioggia ${tempo.pioggia}%" else "", Modifier.padding(horizontal = 16.dp), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ProposteDelGiorno(g, m, data, if (scelto == 0) occasione else null, tempo, onCapo)
    }
}
