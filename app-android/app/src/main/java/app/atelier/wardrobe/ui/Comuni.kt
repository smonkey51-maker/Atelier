package app.atelier.wardrobe.ui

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

/** Barra a pillola come in App Turni: compatta e al centro, la voce scelta si allarga con il suo nome. */
@Composable
fun Barra(voci: List<Voce>, scelta: Int, modifier: Modifier = Modifier, onScegli: (Int) -> Unit) {
    val tocco = LocalHapticFeedback.current
    Box(modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 8.dp), contentAlignment = Alignment.Center) {
        Row(
            Modifier.shadow(8.dp, RoundedCornerShape(32.dp)).clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(6.dp).selectableGroup(),
            horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.CenterVertically,
        ) {
            voci.forEachIndexed { i, voce ->
                val qui = i == scelta
                val fondo by animateColorAsState(if (qui) Crema else Color.Transparent, label = "fondo")
                val tinta by animateColorAsState(if (qui) Inchiostro else MaterialTheme.colorScheme.onSurfaceVariant, label = "tinta")
                val scala = remember { Animatable(1f) }
                LaunchedEffect(qui) {
                    if (qui) {
                        scala.snapTo(1f)
                        scala.animateTo(1.28f, spring(dampingRatio = 0.4f, stiffness = 600f))
                        scala.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 400f))
                    }
                }
                Row(
                    Modifier.then(if (qui) Modifier.weight(1f, fill = false) else Modifier).clip(CircleShape).background(fondo)
                        .selectable(qui, role = Role.Tab) {
                            if (!qui) tocco.performHapticFeedback(HapticFeedbackType.ContextClick)
                            onScegli(i)
                        }
                        .semantics { contentDescription = voce.nome }
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                        .animateContentSize(spring(dampingRatio = 0.8f, stiffness = 400f)),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(painterResource(voce.icona), null, Modifier.size(24.dp).graphicsLayer { scaleX = scala.value; scaleY = scala.value }, tint = tinta)
                    if (qui) Text(voce.nome, Modifier.padding(start = 6.dp), color = tinta, maxLines = 1, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
