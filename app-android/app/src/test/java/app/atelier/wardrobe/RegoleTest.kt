package app.atelier.wardrobe

import app.atelier.wardrobe.dati.*
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RegoleTest {
    @Test fun riconosceIFileDiDrive() {
        assertEquals(FileDrive.SchedaCapo("a1"), riconosci("ATELIER/Guardaroba/garment-a1.json"))
        assertEquals(FileDrive.SchedaLook("l1"), riconosci("ATELIER/Looks/look-l1.json"))
        assertEquals(FileDrive.Foto("a1"), riconosci("Foto/photo-a1.jpg"))
        assertNull(riconosci("ATELIER/Eliminati/garment-a1.json"))
        assertNull(riconosci("note.txt"))
    }

    @Test fun leggeIlNumeroDiBuildDalTag() {
        assertEquals(7, buildDaTag("build-7"))
        assertNull(buildDaTag("apk-latest"))
    }

    @Test fun leggeUnaSchedaDelSito() {
        val c = FormatoJson.decodeFromString<Capo>("""{"id":"x","categoria":"Scarpe","tipo":"Mocassini","stato":null,"campoNuovo":1,"indossato":["2026-12-01"]}""")
        assertEquals("Mocassini", c.nome)
        assertEquals(listOf("2026-12-01"), c.indossato)
    }

    @Test fun vinceLaModificaPiuRecente() {
        val vecchio = Guardaroba(listOf(Capo("a", tipo = "vecchio", updatedAt = 1)))
        val nuovo = Guardaroba(listOf(Capo("a", tipo = "nuovo", updatedAt = 2)))
        assertEquals("nuovo", unisci(vecchio, nuovo).capi.single().tipo)
        assertEquals("nuovo", unisci(nuovo, vecchio).capi.single().tipo)
    }

    @Test fun lIdeaSaltaICapiInLavatrice() {
        val capi = listOf(Capo("a", "Maglieria", stato = "lavatrice"), Capo("b", "Maglieria"), Capo("c", "Scarpe"))
        assertEquals(listOf("b", "c"), ideaDelGiorno(capi, 0).map { it.id })
    }

    @Test fun indossareIlLookNonLoCambiaFinoADomani() {
        val oggi = java.time.LocalDate.parse("2026-12-24")
        val prima = listOf(Capo("a", "Maglieria"), Capo("b", "Maglieria"), Capo("c", "Scarpe"), Capo("d", "Scarpe"))
        val scelti = ideaDelGiorno(prima, 0, oggi).map { it.id }
        val dopo = prima.map { if (it.id in scelti) it.copy(indossato = listOf("2026-12-24")) else it }
        assertEquals(scelti, ideaDelGiorno(dopo, 0, oggi).map { it.id })
        assertEquals(listOf("b", "d"), ideaDelGiorno(dopo, 0, oggi.plusDays(1)).map { it.id })
    }

    @Test fun contaSoloICapiUsatiDiRecente() {
        val oggi = java.time.LocalDate.parse("2026-12-22")
        val capi = listOf(Capo("a", indossato = listOf("2026-12-01")), Capo("b", indossato = listOf("2026-10-01")), Capo("c"))
        assertEquals(listOf("a"), usatiDa(capi, oggi, 30).map { it.id })
    }
}
