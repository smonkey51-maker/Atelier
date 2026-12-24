package app.atelier.wardrobe.dati

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.os.Build
import com.google.android.gms.common.moduleinstall.ModuleInstall
import com.google.android.gms.common.moduleinstall.ModuleInstallRequest
import com.google.android.gms.tasks.Task
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.segmentation.subject.SubjectSegmentation
import com.google.mlkit.vision.segmentation.subject.SubjectSegmenterOptions
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.delay
import kotlinx.coroutines.suspendCancellableCoroutine

private suspend fun <T> Task<T>.attendi(): T = suspendCancellableCoroutine { c ->
    addOnSuccessListener { c.resume(it) }
    addOnFailureListener { c.resumeWithException(it) }
    addOnCanceledListener { c.cancel() }
}

data class Riquadro(val x: Int, val y: Int, val larghezza: Int, val altezza: Int)

/**
 * Il rettangolo che contiene il capo, con un filo di margine. Nulla se è rimasto quasi niente o quasi tutto:
 * vuol dire che il capo non si distingue dallo sfondo.
 */
fun riquadroDelCapo(pixel: IntArray, larghezza: Int, altezza: Int): Riquadro? {
    var sinistra = larghezza; var destra = -1; var sopra = altezza; var sotto = -1; var pieni = 0
    for (y in 0 until altezza) for (x in 0 until larghezza) if (pixel[y * larghezza + x] ushr 24 > 128) {
        pieni++
        if (x < sinistra) sinistra = x
        if (x > destra) destra = x
        if (y < sopra) sopra = y
        if (y > sotto) sotto = y
    }
    if (pieni.toFloat() / pixel.size !in 0.03f..0.95f) return null
    val margine = maxOf(destra - sinistra, sotto - sopra) / 50
    val x = (sinistra - margine).coerceAtLeast(0)
    val y = (sopra - margine).coerceAtLeast(0)
    return Riquadro(x, y, minOf(destra + margine + 1, larghezza) - x, minOf(sotto + margine + 1, altezza) - y)
}

/**
 * Toglie lo sfondo dalle foto dentro il telefono, con ML Kit. Il modello lo scarica Google Play Services
 * la prima volta; la foto originale non si tocca.
 */
class Scontorno(contesto: Context) {
    private val segmentatore = SubjectSegmentation.getClient(SubjectSegmenterOptions.Builder().enableForegroundBitmap().build())
    private val moduli = ModuleInstall.getClient(contesto)

    /** Aspetta che il modello ci sia, chiedendolo se manca. Falso se non arriva: si riproverà alla prossima apertura. */
    suspend fun pronto(): Boolean {
        if (moduli.areModulesAvailable(segmentatore).attendi().areModulesAvailable()) return true
        moduli.installModules(ModuleInstallRequest.newBuilder().addApi(segmentatore).build()).attendi()
        repeat(60) {
            delay(3000)
            if (moduli.areModulesAvailable(segmentatore).attendi().areModulesAvailable()) return true
        }
        return false
    }

    /** Vero se il ritaglio è stato salvato, falso se il capo non si distingue. Gli altri errori si propagano. */
    suspend fun ritaglia(foto: File, destinazione: File): Boolean {
        val letta = BitmapFactory.decodeFile(foto.path) ?: return false
        // Sotto i 512 pixel il riconoscimento peggiora.
        val corto = minOf(letta.width, letta.height)
        val origine = if (corto >= 512) letta else Bitmap.createScaledBitmap(letta, letta.width * 512 / corto, letta.height * 512 / corto, true)
        val capo = segmentatore.process(InputImage.fromBitmap(origine, 0)).attendi().foregroundBitmap ?: return false
        return salvaRitaglio(capo, destinazione)
    }
}

/** Salva il capo stretto nel suo riquadro. Falso se non si distingue. */
private fun salvaRitaglio(capo: Bitmap, destinazione: File): Boolean {
    val pixel = IntArray(capo.width * capo.height)
    capo.getPixels(pixel, 0, capo.width, 0, 0, capo.width, capo.height)
    val r = riquadroDelCapo(pixel, capo.width, capo.height) ?: return false
    val temporaneo = File(destinazione.path + ".tmp")
    temporaneo.outputStream().use {
        @Suppress("DEPRECATION")
        val formato = if (Build.VERSION.SDK_INT >= 30) Bitmap.CompressFormat.WEBP_LOSSY else Bitmap.CompressFormat.WEBP
        Bitmap.createBitmap(capo, r.x, r.y, r.larghezza, r.altezza).compress(formato, 90, it)
    }
    return temporaneo.renameTo(destinazione)
}

/** Senza ML Kit: [togliSfondoUnito] su una copia di lato al massimo 800. */
fun ritagliaSfondoUnito(foto: File, destinazione: File): Boolean {
    val letta = BitmapFactory.decodeFile(foto.path) ?: return false
    val lungo = maxOf(letta.width, letta.height)
    val copia = if (lungo <= 800) letta else Bitmap.createScaledBitmap(letta, letta.width * 800 / lungo, letta.height * 800 / lungo, true)
    val pixel = IntArray(copia.width * copia.height)
    copia.getPixels(pixel, 0, copia.width, 0, 0, copia.width, copia.height)
    val senza = togliSfondoUnito(pixel, copia.width, copia.height) ?: return false
    return salvaRitaglio(Bitmap.createBitmap(senza, copia.width, copia.height, Bitmap.Config.ARGB_8888), destinazione)
}
