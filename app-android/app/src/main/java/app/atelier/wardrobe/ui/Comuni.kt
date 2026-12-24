package app.atelier.wardrobe.ui

import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.text.TextAutoSize
import android.os.Build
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
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        val pronta = immagine
        if (pronta != null) {
            val velo = remember(chiave) { Animatable(if (giaPronta) 1f else 0f) }
            LaunchedEffect(chiave) { velo.animateTo(1f, tween(180)) }
            Image(pronta, capo.nome, Modifier.matchParentSize().graphicsLayer { alpha = velo.value }, contentScale = ContentScale.Crop)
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

/** Quello che scorre sotto la barra, ridisegnato sfocato: il vetro smerigliato di Android 17. */
class Vetro(val sotto: GraphicsLayer, val sfocato: GraphicsLayer)

@Composable
fun ricordaVetro(): Vetro {
    val sotto = rememberGraphicsLayer()
    val sfocato = rememberGraphicsLayer()
    return remember { Vetro(sotto, sfocato) }
}

/** Da mettere sui contenuti: li disegna e ne tiene una copia per il vetro. */
fun Modifier.sottoIlVetro(vetro: Vetro): Modifier = drawWithContent {
    vetro.sotto.record { this@drawWithContent.drawContent() }
    drawLayer(vetro.sotto)
}

/** Da mettere sulla barra. Prima di Android 12 la sfocatura non esiste: resta il fondo quasi pieno. */
@Composable
private fun Modifier.vetro(vetro: Vetro, tinta: Color): Modifier {
    if (Build.VERSION.SDK_INT < 31) return background(tinta.copy(alpha = 0.97f))
    var dove by remember { mutableStateOf(Offset.Zero) }
    return onGloballyPositioned { dove = it.positionInRoot() }.drawBehind {
        val raggio = 24.dp.toPx()
        vetro.sfocato.renderEffect = BlurEffect(raggio, raggio, TileMode.Clamp)
        vetro.sfocato.record { translate(-dove.x, -dove.y) { drawLayer(vetro.sotto) } }
        drawLayer(vetro.sfocato)
        drawRect(tinta.copy(alpha = 0.62f))
    }
}

data class Voce(val nome: String, @DrawableRes val icona: Int)

/** Barra flottante come sul sito: la voce scelta si allarga in una pillola crema con il suo nome. */
@Composable
fun Barra(voci: List<Voce>, scelta: Int, vetro: Vetro, modifier: Modifier = Modifier, onScegli: (Int) -> Unit) {
    val tocco = LocalHapticFeedback.current
    Row(
        modifier.navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth()
            .clip(CircleShape).vetro(vetro, MaterialTheme.colorScheme.surfaceContainerHigh).border(1.dp, Color.White.copy(alpha = 0.12f), CircleShape)
            .padding(7.dp).selectableGroup(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        voci.forEachIndexed { i, voce ->
            val qui = i == scelta
            val fondo by animateColorAsState(if (qui) Crema else Color.Transparent, tween(220), label = "fondo")
            val tinta by animateColorAsState(if (qui) Inchiostro else MaterialTheme.colorScheme.onSurfaceVariant, tween(220), label = "tinta")
            Row(
                Modifier.height(52.dp).clip(CircleShape).background(fondo).selectable(qui, role = Role.Tab) {
                    if (!qui) tocco.performHapticFeedback(HapticFeedbackType.ContextClick)
                    onScegli(i)
                }
                    // Una sola animazione, senza rimbalzo: la voce si allarga insieme al suo nome.
                    .animateContentSize(spring(stiffness = Spring.StiffnessMediumLow))
                    .padding(horizontal = if (qui) 18.dp else 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(voce.icona), voce.nome, Modifier.size(22.dp), tint = tinta)
                if (qui) Text(voce.nome, Modifier.padding(start = 6.dp), fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = tinta, maxLines = 1, softWrap = false)
            }
        }
    }
}
