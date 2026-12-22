package app.atelier.wardrobe.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.atelier.wardrobe.dati.*
import java.time.LocalDate

private val SCHEDE = listOf("Utilizzo", "Colori", "Stagioni", "Insight")

@Composable
private fun Cartella(contenuto: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(18.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp), content = contenuto,
    )
}

@Composable
private fun Barre(titolo: String, voci: List<String>) {
    val conteggi = voci.filter { it.isNotBlank() }.groupingBy { it.trim().lowercase().replaceFirstChar(Char::uppercase) }.eachCount().entries.sortedByDescending { it.value }.take(10)
    Cartella {
        Text(titolo, style = MaterialTheme.typography.titleLarge)
        if (conteggi.isEmpty()) Text("Nessun dato nelle schede.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        conteggi.forEach { (nome, quanti) ->
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text("$nome · $quanti")
                LinearProgressIndicator({ quanti.toFloat() / conteggi.first().value }, Modifier.fillMaxWidth().height(6.dp), color = Salvia, drawStopIndicator = {})
            }
        }
    }
}

@Composable
private fun Numero(quanti: Int, cosa: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$quanti", Modifier.width(44.dp), fontFamily = Cormorant, fontSize = 24.sp)
        Text(cosa, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun Utilizzo(g: Guardaroba, onCapo: (String) -> Unit) {
    val usati = remember(g) { usatiDa(g.capi, LocalDate.now(), 30).size }
    val quota by animateFloatAsState(if (g.capi.isEmpty()) 0f else usati.toFloat() / g.capi.size, label = "quota")
    Cartella {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            val fondo = MaterialTheme.colorScheme.outlineVariant
            Box(Modifier.size(108.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                    val tratto = Stroke(10.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(fondo, 0f, 360f, false, style = tratto)
                    drawArc(Salvia, -90f, 360f * quota, false, style = tratto)
                }
                Text("${(quota * 100).toInt()}%\nin uso", textAlign = TextAlign.Center, fontFamily = Cormorant, fontSize = 20.sp, lineHeight = 22.sp)
            }
            Column {
                Numero(g.capi.size, "Capi totali")
                Numero(usati, "Usati negli ultimi 30 giorni")
                Numero(g.capi.size - usati, "Poco utilizzati")
            }
        }
    }
    Cartella {
        Text("I più indossati", style = MaterialTheme.typography.titleLarge)
        val primi = piuIndossati(g.capi)
        if (primi.isEmpty()) Text("Nessun utilizzo registrato.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        primi.forEach { c ->
            Text(
                "${c.nome} · " + if (c.indossato.size == 1) "1 volta" else "${c.indossato.size} volte",
                Modifier.fillMaxWidth().clickable { onCapo(c.id) }.padding(vertical = 6.dp),
            )
        }
    }
}

@Composable
fun Analisi(g: Guardaroba, onCapo: (String) -> Unit) {
    var scheda by rememberSaveable { mutableIntStateOf(0) }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = SottoBarra + 24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Intestazione("Analisi", null)
        Row(Modifier.fillMaxWidth().clip(CircleShape).background(MaterialTheme.colorScheme.surfaceContainer).padding(4.dp)) {
            SCHEDE.forEachIndexed { i, nome ->
                Box(
                    Modifier.weight(1f).height(42.dp).clip(CircleShape).background(if (i == scheda) Crema else MaterialTheme.colorScheme.surfaceContainer)
                        .selectable(i == scheda, role = Role.Tab) { scheda = i },
                    contentAlignment = Alignment.Center,
                ) { Text(nome, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = if (i == scheda) Inchiostro else MaterialTheme.colorScheme.onSurfaceVariant) }
            }
        }
        when (scheda) {
            0 -> Utilizzo(g, onCapo)
            1 -> Barre("I tuoi colori", g.capi.map { it.colore })
            2 -> Barre("Per stagione", g.capi.map { it.stagione })
            else -> Cartella {
                Text("In breve", style = MaterialTheme.typography.titleLarge)
                Text("Mai indossati: ${g.capi.count { it.indossato.isEmpty() }}")
                Text("In lavatrice: ${g.capi.count { it.inLavatrice }}")
                Text("Pezzi iconici: ${g.capi.count { it.preferito }}")
                Text("Look salvati: ${g.look.size}")
            }
        }
    }
}
