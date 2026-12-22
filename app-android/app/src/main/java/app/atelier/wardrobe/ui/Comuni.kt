package app.atelier.wardrobe.ui

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.annotation.DrawableRes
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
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
    val immagine by produceState(miniature.get(chiave), chiave) {
        if (value == null) value = withContext(Dispatchers.IO) {
            val misure = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(file.path, misure)
            var passo = 1
            while (minOf(misure.outWidth, misure.outHeight) / (passo * 2) >= lato) passo *= 2
            BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = passo })?.asImageBitmap()
        }?.also { miniature.put(chiave, it) }
    }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceVariant), contentAlignment = Alignment.Center) {
        val pronta = immagine
        if (pronta != null) Image(pronta, capo.nome, Modifier.matchParentSize(), contentScale = ContentScale.Crop)
        else Text(capo.nome, Modifier.padding(8.dp), style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
    }
}

data class Voce(val nome: String, @DrawableRes val icona: Int)

/** Barra flottante: la pillola scorre sotto la voce scelta e si disegna soltanto, senza rimisurare nulla. */
@Composable
fun Barra(voci: List<Voce>, scelta: Int, onScegli: (Int) -> Unit) {
    val tocco = LocalHapticFeedback.current
    val posizione = animateFloatAsState(scelta.toFloat(), spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow), label = "pillola")
    val colori = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth().background(colori.background).navigationBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp)) {
        Row(
            Modifier.fillMaxWidth().shadow(8.dp, CircleShape).clip(CircleShape).background(colori.surfaceContainer)
                .border(1.dp, colori.outline, CircleShape).padding(6.dp)
                .drawBehind {
                    val largo = size.width / voci.size
                    drawRoundRect(colori.primary, Offset(posizione.value * largo, 0f), Size(largo, size.height), CornerRadius(size.height / 2f))
                }
                .selectableGroup(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            voci.forEachIndexed { i, voce ->
                val tinta by animateColorAsState(if (i == scelta) colori.onPrimary else colori.onSurfaceVariant, label = "tinta")
                Column(
                    Modifier.weight(1f).height(54.dp).clip(CircleShape).selectable(i == scelta, role = Role.Tab) {
                        if (i != scelta) tocco.performHapticFeedback(HapticFeedbackType.ContextClick)
                        onScegli(i)
                    },
                    verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(painterResource(voce.icona), null, Modifier.size(22.dp), tint = tinta)
                    Text(voce.nome, fontSize = 10.sp, fontWeight = FontWeight.SemiBold, color = tinta, maxLines = 1)
                }
            }
        }
    }
}
