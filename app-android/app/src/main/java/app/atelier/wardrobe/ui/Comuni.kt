package app.atelier.wardrobe.ui

import androidx.compose.ui.platform.LocalContext
import android.provider.Settings
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.material3.Surface
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Constraints
import kotlin.math.floor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.text.TextAutoSize
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.remember
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.getValue
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.atelier.wardrobe.dati.Capo
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val miniature = object : LruCache<String, ImageBitmap>((Runtime.getRuntime().maxMemory() / 8).toInt()) {
    override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
}

/** Foto di un capo, letta fuori dal thread principale e tenuta in memoria per scorrere senza scatti. */
@Composable
fun Foto(capo: Capo, file: File, modifier: Modifier = Modifier, lato: Int = 400) {
    val chiave = "${file.path}:${file.lastModified()}:$lato"
    val giaPronta = remember(chiave) { miniature.get(chiave) != null }
    // Lo stato riparte a ogni foto: con produceState restava quella del capo mostrato prima nello stesso riquadro.
    var immagine by remember(chiave) { mutableStateOf(miniature.get(chiave)) }
    LaunchedEffect(chiave) {
        if (immagine == null) immagine = withContext(Dispatchers.IO) {
            val misure = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, misure)
            var passo = 1
            while (minOf(misure.outWidth, misure.outHeight) / (passo * 2) >= lato) passo *= 2
            BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = passo })?.asImageBitmap()
        }?.also { miniature.put(chiave, it) }
    }
    // Senza sfondo il capo si vede intero; una foto normale riempie il riquadro.
    val ritagliata = file.extension == "webp"
    Box(modifier.then(if (ritagliata) Modifier else Modifier.background(MaterialTheme.colorScheme.surfaceVariant)), contentAlignment = Alignment.Center) {
        val pronta = immagine
        if (pronta != null) {
            val velo = remember(chiave) { Animatable(if (giaPronta) 1f else 0f) }
            LaunchedEffect(chiave) { velo.animateTo(1f, tween(180)) }
            Image(pronta, capo.nome, Modifier.matchParentSize().graphicsLayer { alpha = velo.value }, contentScale = if (ritagliata) ContentScale.Fit else ContentScale.Crop)
        } else if (!file.exists()) Text(capo.nome, Modifier.padding(8.dp), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}

/** Testo su una riga che si rimpicciolisce invece di tagliarsi, per i tasti con caratteri ingranditi. */
@Composable
fun TestoTasto(testo: String, colore: Color = Color.Unspecified, massimo: TextUnit = 14.sp) {
    Text(
        testo, color = colore, maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold,
        autoSize = TextAutoSize.StepBased(minFontSize = 9.sp, maxFontSize = massimo, stepSize = 0.5.sp),
    )
}

data class Voce(val nome: String, @DrawableRes val icona: Int)

/** Barra a pillola come in App Turni: sotto la voce scelta c'è una goccia che scorre verso la successiva. */
@Composable
fun Barra(voci: List<Voce>, scelta: Int, modifier: Modifier = Modifier, onScegli: (Int) -> Unit) {
    // Con le animazioni di Android spente la goccia salta direttamente sulla voce.
    val risolutore = LocalContext.current.contentResolver
    val anima = remember { Settings.Global.getFloat(risolutore, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f }
    // Dove comincia e finisce ogni voce: si scrive nel disporle e si legge nel disegnare la goccia.
    val sinistre = remember(voci.size) { List(voci.size) { mutableFloatStateOf(0f) } }
    val destre = remember(voci.size) { List(voci.size) { mutableFloatStateOf(0f) } }
    // Il capo davanti della goccia corre, quello dietro lo segue.
    val indice = (scelta).coerceIn(0, voci.size - 1)
    val memoria = remember { intArrayOf(indice, indice) }
    if (memoria[1] != indice) {
        memoria[0] = memoria[1]
        memoria[1] = indice
    }
    val avanti = memoria[1] >= memoria[0]
    val davanti: AnimationSpec<Float> = if (anima) spring(dampingRatio = 0.78f, stiffness = 900f) else snap()
    val dietro: AnimationSpec<Float> = if (anima) spring(dampingRatio = 0.82f, stiffness = 340f) else snap()
    val inizio = animateFloatAsState(indice.toFloat(), if (avanti) dietro else davanti, label = "inizio-goccia")
    val fine = animateFloatAsState(indice + 1f, if (avanti) davanti else dietro, label = "fine-goccia")
    fun tra(bordi: List<State<Float>>, a: Float): Float {
        val i = floor(a).toInt().coerceIn(0, bordi.lastIndex)
        val j = (i + 1).coerceAtMost(bordi.lastIndex)
        return bordi[i].value + (bordi[j].value - bordi[i].value) * (a - i).coerceIn(0f, 1f)
    }
    val colore = Crema
    val su = Inchiostro
    val spento = MaterialTheme.colorScheme.onSurfaceVariant
    Box(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceContainerHigh, shadowElevation = 6.dp) {
            Layout(
                content = {
                    voci.forEachIndexed { i, voce ->
                        VoceGoccia(voce.nome, voce.icona, i == scelta, anima, su, spento, Modifier) { onScegli(i) }
                    }
                },
                modifier = Modifier
                    .padding(6.dp)
                    .selectableGroup()
                    .drawBehind {
                        val sx = tra(sinistre, inizio.value)
                        val dx = tra(destre, fine.value - 1f)
                        drawRoundRect(
                            colore, topLeft = Offset(sx, 0f), size = Size((dx - sx).coerceAtLeast(size.height), size.height),
                            cornerRadius = CornerRadius(size.height / 2f),
                        )
                    },
            ) { misurabili, vincoli ->
                val chiusa = (if (misurabili.size > 4) 48.dp else 54.dp).roundToPx()
                // Lo spazio che avanza va alla voce aperta: al peggio si accorcia il nome.
                val posto = (vincoli.maxWidth - chiusa * (misurabili.size - 1)).coerceAtLeast(chiusa)
                val misurate = misurabili.map { it.measure(Constraints(minWidth = chiusa, maxWidth = posto)) }
                layout(misurate.sumOf { it.width }, misurate.maxOf { it.height }) {
                    var x = 0
                    misurate.forEachIndexed { i, m ->
                        m.place(x, 0)
                        sinistre[i].floatValue = x.toFloat()
                        destre[i].floatValue = (x + m.width).toFloat()
                        x += m.width
                    }
                }
            }
        }
    }
}

/** Una voce della barra: l'icona fa un piccolo rimbalzo e il nome si apre accanto quando è scelta. */
@Composable
private fun VoceGoccia(nome: String, icona: Int, scelta: Boolean, anima: Boolean, su: Color, spento: Color, modifier: Modifier, onClick: () -> Unit) {
    val tinta by animateColorAsState(if (scelta) su else spento, label = "tinta")
    val apertura = animateFloatAsState(if (scelta) 1f else 0f, if (anima) spring(dampingRatio = 0.8f, stiffness = 420f) else snap(), label = "apertura")
    val scala = remember { Animatable(1f) }
    val tocco = LocalHapticFeedback.current
    LaunchedEffect(scelta) {
        if (scelta && anima) {
            scala.animateTo(0.82f, spring(stiffness = 1600f))
            scala.animateTo(1f, spring(dampingRatio = 0.36f, stiffness = 460f))
        }
    }
    Layout(
        content = {
            Icon(painterResource(icona), null, Modifier.size(24.dp).graphicsLayer { scaleX = scala.value; scaleY = scala.value }, tint = tinta)
            Text(
                nome, color = tinta, maxLines = 1, softWrap = false, overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clearAndSetSemantics { },
            )
        },
        modifier = modifier
            .clip(CircleShape)
            .selectable(selected = scelta, role = Role.Tab) {
                if (!scelta) tocco.performHapticFeedback(HapticFeedbackType.ContextClick)
                onClick()
            }
            .semantics { contentDescription = nome },
    ) { (immagine, scritta), vincoli ->
        val chiusa = vincoli.minWidth
        val i = immagine.measure(Constraints())
        val lato = (chiusa - i.width) / 2
        val spazio = 7.dp.roundToPx()
        val dopo = lato + 3.dp.roundToPx()
        val n = scritta.measure(Constraints(maxWidth = (vincoli.maxWidth - lato - i.width - spazio - dopo).coerceAtLeast(0)))
        val piena = lato + i.width + spazio + n.width + dopo
        val larghezza = (chiusa + (piena - chiusa) * apertura.value).toInt().coerceAtLeast(chiusa)
        val altezza = 48.dp.roundToPx()
        layout(larghezza, altezza) {
            i.place(lato, (altezza - i.height) / 2)
            n.placeWithLayer(lato + i.width + spazio, (altezza - n.height) / 2) {
                alpha = ((apertura.value - 0.35f) / 0.65f).coerceIn(0f, 1f)
            }
        }
    }
}
