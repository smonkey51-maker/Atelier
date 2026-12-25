package app.atelier.wardrobe

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import android.graphics.RectF
import android.os.Build
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.createBitmap
import androidx.core.graphics.withClip
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import app.atelier.wardrobe.dati.ALTEZZA_CAPO
import app.atelier.wardrobe.dati.Archivio
import app.atelier.wardrobe.dati.Capo
import app.atelier.wardrobe.dati.FORMA_TELA
import app.atelier.wardrobe.dati.Preferenze
import app.atelier.wardrobe.dati.disponi
import app.atelier.wardrobe.dati.proposte
import app.atelier.wardrobe.ui.Carta
import app.atelier.wardrobe.ui.Inchiostro
import java.time.LocalDate
import kotlin.math.max
import kotlin.math.min
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext

private class LookDiOggi(val immagine: Bitmap?, val titolo: String, val tempo: String)

/** Cambia a ogni aggiornamento: un widget già aperto da Glance ricompone, ma non rilegge i dati da solo. */
private val giro = MutableStateFlow(0)

suspend fun aggiornaWidget(contesto: Context) {
    giro.value++
    runCatching { LookWidget().updateAll(contesto) }
}

private suspend fun carica(contesto: Context): LookDiOggi = withContext(Dispatchers.IO) {
    runCatching {
        val archivio = Archivio(contesto)
        val preferenze = Preferenze(contesto)
        val oggi = LocalDate.now()
        val tempo = preferenze.aggiornaMeteo()?.del(oggi)
        val idea = proposte(archivio.leggi(), oggi, preferenze.occasione, tempo).firstOrNull()
        LookDiOggi(idea?.let { disegna(it.capi, archivio) }, idea?.titolo ?: "Apri Atelier", tempo?.let { "${it.min}–${it.max}° · ${it.cielo}" }.orEmpty())
    }.getOrElse { LookDiOggi(null, "Apri Atelier", "") }
}

/** La stessa composizione dell'app, disegnata in un'immagine sola. */
private fun disegna(capi: List<Capo>, archivio: Archivio): Bitmap {
    val alto = 640f
    val largo = alto * FORMA_TELA
    val tela = createBitmap(largo.toInt(), alto.toInt())
    val canvas = Canvas(tela)
    val penna = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    val posti = disponi(capi)
    capi.forEach { c ->
        val file = archivio.daMostrare(c)
        val misure = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.path, misure)
        val foto = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = max(1, min(misure.outWidth, misure.outHeight) / 300) }) ?: return@forEach
        val p = posti.getValue(c.id)
        val l = largo * p.scala
        val a = l * ALTEZZA_CAPO
        val r = RectF(largo * p.x - l / 2, alto * p.y - a / 2, largo * p.x + l / 2, alto * p.y + a / 2)
        if (file.extension == "webp") {
            val scala = min(l / foto.width, a / foto.height)
            val dx = foto.width * scala / 2
            val dy = foto.height * scala / 2
            canvas.drawBitmap(foto, null, RectF(r.centerX() - dx, r.centerY() - dy, r.centerX() + dx, r.centerY() + dy), penna)
        } else {
            val scala = max(l / foto.width, a / foto.height)
            val lf = (l / scala).toInt()
            val af = (a / scala).toInt()
            val x = (foto.width - lf) / 2
            val y = (foto.height - af) / 2
            canvas.withClip(Path().apply { addRoundRect(r, 24f, 24f, Path.Direction.CW) }) { drawBitmap(foto, Rect(x, y, x + lf, y + af), r, penna) }
        }
        foto.recycle()
    }
    return tela
}

class LookWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val partenza = giro.value
        val primi = carica(context)
        provideContent {
            val ora by giro.collectAsState()
            val dati by produceState(primi, ora) { if (ora != partenza) value = carica(context) }
            Contenuto(dati)
        }
    }
}

@Composable
private fun Contenuto(d: LookDiOggi) {
    val alto = LocalSize.current.height >= 170.dp
    val angoli = if (Build.VERSION.SDK_INT >= 31) GlanceModifier.cornerRadius(android.R.dimen.system_app_widget_background_radius) else GlanceModifier
    val inchiostro = ColorProvider(Inchiostro)
    Column(
        GlanceModifier.fillMaxSize().then(angoli).background(Carta).padding(12.dp).clickable(actionStartActivity<MainActivity>(actionParametersOf(ActionParameters.Key<String>("apri") to "oggi"))),
        horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically,
    ) {
        if (d.immagine != null) Box(GlanceModifier.defaultWeight().fillMaxWidth(), contentAlignment = Alignment.Center) {
            Image(ImageProvider(d.immagine), "Look di oggi: ${d.titolo}", GlanceModifier.fillMaxSize(), contentScale = ContentScale.Fit)
        }
        if (alto || d.immagine == null) {
            Text(d.titolo, style = TextStyle(inchiostro, 14.sp, FontWeight.Medium), maxLines = 1)
            if (d.tempo.isNotEmpty()) Text(d.tempo, style = TextStyle(inchiostro, 12.sp), maxLines = 1)
        }
    }
}

class LookWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget = LookWidget()
}
