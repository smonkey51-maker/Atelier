package app.atelier.wardrobe.dati

import java.io.File
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/** Il backup ha gli stessi nomi della cartella ATELIER di Drive: si riapre con «Importa un file di capi». */
fun scriviBackup(uscita: OutputStream, g: Guardaroba, foto: (String) -> File) {
    ZipOutputStream(uscita.buffered()).use { z ->
        fun voce(nome: String, contenuto: ByteArray) {
            z.putNextEntry(ZipEntry(nome))
            z.write(contenuto)
            z.closeEntry()
        }
        g.capi.forEach { c ->
            voce("garment-${c.id}.json", FormatoJson.encodeToString(Capo.serializer(), c).toByteArray())
            val immagine = foto(c.id)
            if (immagine.exists()) voce("photo-${c.id}.jpg", immagine.readBytes())
        }
        g.look.forEach { voce("look-${it.id}.json", FormatoJson.encodeToString(Look.serializer(), it).toByteArray()) }
    }
}
