package app.atelier.wardrobe.dati

import android.content.Context
import android.graphics.ImageDecoder
import android.graphics.Bitmap
import android.net.Uri
import java.io.File
import java.util.zip.ZipInputStream

/** Tutto resta nel telefono: un file JSON per le schede e una cartella per le foto. */
class Archivio(private val contesto: Context) {
    private val dati = File(contesto.filesDir, "guardaroba.json")
    private val cartellaFoto = File(contesto.filesDir, "foto").apply { mkdirs() }

    fun foto(id: String) = File(cartellaFoto, "${File(id).name}.jpg")

    /** Il capo senza sfondo, accanto alla foto originale che resta sempre. */
    fun ritaglio(id: String) = File(cartellaFoto, "${File(id).name}-ritaglio.webp")

    fun daMostrare(capo: Capo): File = ritaglio(capo.id).takeIf { !capo.fotoOriginale && it.exists() } ?: foto(capo.id)

    fun leggi(): Guardaroba =
        if (dati.exists()) FormatoJson.decodeFromString(dati.readText()) else Guardaroba()

    fun scrivi(g: Guardaroba) {
        // Si scrive a parte e poi si rinomina: un'interruzione non rovina il guardaroba.
        val temporaneo = File(dati.path + ".tmp")
        temporaneo.writeText(FormatoJson.encodeToString(Guardaroba.serializer(), g))
        check(temporaneo.renameTo(dati)) { "Salvataggio non riuscito" }
    }

    /** Ridimensiona la foto scelta (lato lungo 1200) e la raddrizza secondo i dati della fotocamera. */
    fun salvaFoto(id: String, origine: Uri) {
        val immagine = ImageDecoder.decodeBitmap(ImageDecoder.createSource(contesto.contentResolver, origine)) { d, info, _ ->
            val lato = maxOf(info.size.width, info.size.height)
            if (lato > 1200) d.setTargetSize(info.size.width * 1200 / lato, info.size.height * 1200 / lato)
            d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
        foto(id).outputStream().use { immagine.compress(Bitmap.CompressFormat.JPEG, 88, it) }
    }

    fun tieniSoloFoto(ids: List<String>) {
        val servono = ids.flatMap { listOf(foto(it).name, ritaglio(it).name) }.toSet()
        cartellaFoto.listFiles()?.filter { it.name !in servono }?.forEach { it.delete() }
    }

    /** Legge lo zip della cartella ATELIER scaricata da Drive. */
    fun importa(zip: Uri): Guardaroba {
        val capi = mutableListOf<Capo>()
        val look = mutableListOf<Look>()
        contesto.contentResolver.openInputStream(zip)?.use { flusso ->
            ZipInputStream(flusso.buffered()).use { z ->
                generateSequence { z.nextEntry }.forEach { voce ->
                    when (val f = riconosci(voce.name)) {
                        is FileDrive.Foto -> foto(f.id).outputStream().use { z.copyTo(it) }
                        is FileDrive.SchedaCapo -> runCatching { FormatoJson.decodeFromString<Capo>(z.readBytes().decodeToString()) }.onSuccess(capi::add)
                        is FileDrive.SchedaLook -> runCatching { FormatoJson.decodeFromString<Look>(z.readBytes().decodeToString()) }.onSuccess(look::add)
                        null -> Unit
                    }
                }
            }
        }
        return Guardaroba(capi, look)
    }
}
