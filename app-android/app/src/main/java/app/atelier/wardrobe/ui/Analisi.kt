package app.atelier.wardrobe.ui

import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import app.atelier.wardrobe.Modellino
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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

private val SCHEDE = listOf("Utilizzo", "Colori", "Stagioni", "Numeri")

@Composable
private fun Cartella(modifier: Modifier = Modifier, inEvidenza: Boolean = false, contenuto: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxWidth()
            .then(if (inEvidenza) Modifier.alone(Color(0xFFD9B98A)) else Modifier.clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.surfaceContainer))
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp), content = contenuto,
    )
}

@Composable
private fun Barre(titolo: String, voci: List<String>, modifier: Modifier) {
    val conteggi = voci.filter { it.isNotBlank() }.groupingBy { it.trim().lowercase().replaceFirstChar(Char::uppercase) }.eachCount().entries.sortedByDescending { it.value }.take(6)
    Cartella(modifier) {
        Text(titolo, style = MaterialTheme.typography.titleLarge)
        if (conteggi.isEmpty()) Text("Nessun dato nelle schede.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        // Poche voci restano in alto, tante si stringono: la scheda è alta quanto serve.
        conteggi.forEach { (nome, quanti) ->
            Column(Modifier.weight(1f, fill = false).heightIn(max = 68.dp).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    campione(nome)?.let { Box(Modifier.padding(end = 10.dp).size(18.dp).clip(CircleShape).background(it).border(1.dp, Crema.copy(alpha = 0.3f), CircleShape)) }
                    Text(nome, Modifier.weight(1f), fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("$quanti", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                LinearProgressIndicator(
                    { quanti.toFloat() / conteggi.first().value }, Modifier.fillMaxWidth().height(10.dp),
                    color = Salvia, trackColor = MaterialTheme.colorScheme.outlineVariant, drawStopIndicator = {},
                )
            }
        }
    }
}

/** Il pallino accanto al nome del colore, per i nomi più comuni. */
private fun campione(nome: String): Color? = CAMPIONI.firstOrNull { nome.startsWith(it.first, ignoreCase = true) }?.second

private val CAMPIONI = listOf(
    "Blu" to Color(0xFF2B4A7F), "Azzurr" to Color(0xFF8DB7DB), "Celeste" to Color(0xFFA9CFE8), "Navy" to Color(0xFF1C2A48), "Bianc" to Color(0xFFF7F5F0),
    "Panna" to Color(0xFFE8DCC4), "Crema" to Color(0xFFF0E4C8), "Beige" to Color(0xFFD3BD98), "Sabbia" to Color(0xFFCDB88F), "Cammello" to Color(0xFFB98B55),
    "Marron" to Color(0xFF6B4A32), "Cuoio" to Color(0xFF9A5B32), "Grigi" to Color(0xFF8A8A8A), "Antracite" to Color(0xFF3B3D40), "Ner" to Color(0xFF111111),
    "Verd" to Color(0xFF3F6B4C), "Oliva" to Color(0xFF6B6B3A), "Kaki" to Color(0xFF8C8255), "Ross" to Color(0xFFA83232), "Bordeaux" to Color(0xFF5E1F2D),
    "Rosa" to Color(0xFFE3AFBA), "Arancion" to Color(0xFFD9803A), "Giall" to Color(0xFFE0BE4A), "Viola" to Color(0xFF6B4A84), "Lilla" to Color(0xFFBDA5D0),
)

@Composable
private fun Numero(quanti: Int, cosa: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("$quanti", Modifier.widthIn(min = 36.dp).padding(end = 8.dp), fontSize = 28.sp, style = Cifre)
        Text(cosa, fontSize = 13.sp, lineHeight = 17.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun ColumnScope.Utilizzo(g: Guardaroba, m: Modellino, onCapo: (String) -> Unit) {
    val usati = remember(g) { usatiDa(g.capi, LocalDate.now(), 30).size }
    val quota by animateFloatAsState(if (g.capi.isEmpty()) 0f else usati.toFloat() / g.capi.size, label = "quota")
    Cartella(inEvidenza = true) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            val fondo = MaterialTheme.colorScheme.outlineVariant
            Box(Modifier.size(108.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize().padding(6.dp)) {
                    val tratto = Stroke(13.dp.toPx(), cap = StrokeCap.Round)
                    drawArc(fondo, 0f, 360f, false, style = tratto)
                    drawArc(Salvia, -90f, 360f * quota, false, style = tratto)
                }
                Text("${(quota * 100).toInt()}%\nin uso", textAlign = TextAlign.Center, style = Cifre, fontSize = 21.sp, lineHeight = 23.sp)
            }
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Numero(g.capi.size, "Capi totali")
                Numero(usati, "Usati in 30 giorni")
                Numero(g.capi.size - usati, "Poco utilizzati")
            }
        }
    }
    Cartella(Modifier.weight(1f)) {
        Text("I più indossati", style = MaterialTheme.typography.titleLarge)
        val primi = piuIndossati(g.capi).take(3)
        if (primi.isEmpty()) Text("Nessun utilizzo registrato.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        else Row(Modifier.weight(1f).fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            primi.forEach { c ->
                Column(Modifier.weight(1f).fillMaxHeight(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Tessera(c, m, Modifier.weight(1f).fillMaxWidth()) { onCapo(c.id) }
                    Text(if (c.indossato.size == 1) "1 volta" else "${c.indossato.size} volte", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            repeat(3 - primi.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

/** Cifre alte tutte uguali: quelle "all'antica" del carattere sembrano di misure diverse. */
private val Cifre = TextStyle(fontFamily = Cormorant, fontFeatureSettings = "lnum")

/** Un numero grande nella sua mattonella. */
@Composable
private fun Mattonella(quanti: Int, cosa: String, modifier: Modifier) {
    Column(
        modifier.clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.surfaceContainer).padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween,
    ) {
        Text("$quanti", fontSize = 84.sp, lineHeight = 84.sp, color = Salvia, style = Cifre)
        TestoTasto(cosa, MaterialTheme.colorScheme.onSurfaceVariant, 16.sp)
    }
}

@Composable
fun Analisi(g: Guardaroba, m: Modellino, onCapo: (String) -> Unit) {
    var scheda by rememberSaveable { mutableIntStateOf(0) }
    Column(
        Modifier.fillMaxSize().navigationBarsPadding().padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = SottoBarra),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Intestazione("Analisi", null)
        Unite(SCHEDE, scheda, tenue = true) { scheda = it }
        when (scheda) {
            0 -> Utilizzo(g, m, onCapo)
            1 -> Barre("I tuoi colori", g.capi.map { it.colore }, Modifier.weight(1f, fill = false))
            2 -> Barre("Per stagione", g.capi.map { it.stagione }, Modifier.weight(1f, fill = false))
            else -> {
                listOf(
                    listOf(g.capi.count { it.indossato.isEmpty() } to "Mai indossati", g.capi.count { it.inLavatrice } to "In lavatrice"),
                    listOf(g.capi.count { it.preferito } to "Pezzi iconici", g.look.size to "Look salvati"),
                ).forEachIndexed { i, fila ->
                    Row(Modifier.weight(1f).compari(i), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        fila.forEach { (quanti, cosa) -> Mattonella(quanti, cosa, Modifier.weight(1f).fillMaxHeight()) }
                    }
                }
            }
        }
    }
}
