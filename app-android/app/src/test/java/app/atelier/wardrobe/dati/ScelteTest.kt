package app.atelier.wardrobe.dati

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ScelteTest {
    @Test fun leStagioniSiSommanoETuttoLAnnoLeEsclude() {
        assertEquals("Primavera, Estate", toccaStagione("Estate", "Primavera"))
        assertEquals("Tutto l'anno", toccaStagione("Primavera, Estate", "Tutto l'anno"))
        assertEquals("Inverno", toccaStagione("Tutto l'anno", "Inverno"))
        assertEquals("", toccaStagione("Inverno", "Inverno"))
        assertTrue(inElenco("primavera, estate", "Estate"))
    }

    @Test fun leOccasioniScritteInAltroModoSiTolgonoConLaPillola() {
        assertEquals("cerimonia, Lavoro", toccaOccasione("cerimonia", "Lavoro"))
        assertEquals("tempo libero", toccaOccasione("Ufficio, tempo libero", "Lavoro"))
        assertEquals("", toccaOccasione("Weekend", "Weekend"))
    }
}
