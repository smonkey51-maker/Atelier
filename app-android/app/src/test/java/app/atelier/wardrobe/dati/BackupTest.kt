package app.atelier.wardrobe.dati

import java.io.ByteArrayOutputStream
import java.io.File
import java.util.zip.ZipInputStream
import org.junit.Assert.assertEquals
import org.junit.Test

class BackupTest {
    @Test
    fun ilBackupSiRiconosceAllImportazione() {
        val foto = File.createTempFile("foto", ".jpg").apply { writeText("x"); deleteOnExit() }
        val uscita = ByteArrayOutputStream()
        scriviBackup(uscita, Guardaroba(listOf(Capo("a")), listOf(Look("b")))) { foto }
        val letti = ZipInputStream(uscita.toByteArray().inputStream()).use { z ->
            generateSequence { z.nextEntry }.map { riconosci(it.name) }.toList()
        }
        assertEquals(listOf(FileDrive.SchedaCapo("a"), FileDrive.Foto("a"), FileDrive.SchedaLook("b")), letti)
    }
}
