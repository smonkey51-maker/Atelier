package app.atelier.wardrobe.dati

import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProposteTest {
    private val inverno = LocalDate.parse("2026-12-24")
    private val gelo = Tempo("2026-12-24", 1, 6, 0, 0)
    private val base = listOf(
        Capo("m1", "Maglieria", colore = "Blu"), Capo("m2", "Camicie e T-shirt", colore = "Rosso"),
        Capo("p1", "Pantaloni e jeans", colore = "Grigio"), Capo("p2", "Pantaloni e jeans", colore = "Verde"),
        Capo("s1", "Scarpe", colore = "Nero"), Capo("s2", "Scarpe", colore = "Bianco"),
        Capo("g1", "Giacche e capispalla", colore = "Nero"),
    )

    private fun ids(g: Guardaroba, occasione: Occasione? = null, tempo: Tempo? = gelo) = proposte(g, inverno, occasione, tempo).map { it.ids }

    @Test fun ogniPropostaHaUnCapoPerRuoloESonoDiverse() {
        val p = proposte(Guardaroba(base), inverno, null, gelo)
        assertEquals(5, p.size)
        assertEquals(5, p.map { it.cuore }.distinct().size)
        p.forEach { assertEquals(it.capi.size, it.capi.map { c -> c.categoria }.distinct().size) }
        assertEquals(p, proposte(Guardaroba(base), inverno, null, gelo))
    }

    @Test fun laGiaccaArrivaConIlFreddoENonConIlCaldo() {
        assertTrue(ids(Guardaroba(base)).all { "g1" in it })
        assertTrue(ids(Guardaroba(base), tempo = Tempo("2026-12-24", 20, 30, 0, 0)).none { "g1" in it })
    }

    @Test fun iCapiInLavatriceRestanoFuori() {
        val g = Guardaroba(base.map { if (it.id == "p1") it.copy(stato = "lavatrice") else it })
        assertTrue(ids(g).none { "p1" in it })
    }

    @Test fun unAbbinamentoScartatoNonTorna() {
        val prima = proposte(Guardaroba(base), inverno, null, gelo).first()
        val dopo = proposte(Guardaroba(base, scartati = listOf(prima.cuore)), inverno, null, gelo)
        assertTrue(dopo.none { it.cuore == prima.cuore })
        val tutti = listOf("m1", "m2").flatMap { m -> listOf("p1", "p2").flatMap { p -> listOf("s1", "s2").map { setOf(m, p, it) } } }
        assertEquals(emptyList<Proposta>(), proposte(Guardaroba(base, scartati = tutti), inverno, null, gelo))
    }

    @Test fun indossareNonCambiaLaPropostaDelGiorno() {
        val prima = proposte(Guardaroba(base), inverno, null, gelo).first()
        val messi = Guardaroba(base.map { if (it.id in prima.ids) it.copy(indossato = listOf(inverno.toString())) else it })
        assertEquals(prima.ids, proposte(messi, inverno, null, gelo).first().ids)
    }

    @Test fun contanoOccasioneStagioneEPioggia() {
        val g = Guardaroba(base.map {
            when (it.id) {
                "m1" -> it.copy(occasioni = "Lavoro, riunioni"); "m2" -> it.copy(occasioni = "Tempo libero")
                "p2" -> it.copy(stagione = "Estate"); "p1" -> it.copy(stagione = "Autunno/Inverno")
                "s1" -> it.copy(materiale = "Camoscio"); else -> it
            }
        })
        val piove = gelo.copy(pioggia = 90, codice = 61)
        val prima = proposte(g, inverno, Occasione.LAVORO, piove).first()
        assertTrue(prima.ids.containsAll(listOf("m1", "p1", "s2")))
        assertTrue(ids(g).none { "p2" in it })
        assertFalse(Occasione.SERATA.parole.containsMatchIn("scena"))
    }

    @Test fun conPocheCoseNonInventa() {
        assertEquals(emptyList<Proposta>(), proposte(Guardaroba(), inverno))
        assertEquals(emptyList<Proposta>(), proposte(Guardaroba(listOf(Capo("s", "Scarpe"))), inverno))
        assertEquals(1, proposte(Guardaroba(listOf(Capo("m", "Maglieria"), Capo("p", "Pantaloni e jeans"))), inverno).size)
    }

    @Test fun iCapiStannoSulPianoSenzaSovrapporsi() {
        val categorie = CATEGORIE.map { Capo(it, it) }
        val gruppi = (1..7).flatMap { n -> listOf(categorie.take(n), categorie.takeLast(n)) } + listOf(
            base.filter { it.id in setOf("m1", "p1", "s1") } + Capo("a", "Accessori"),
            base.filter { it.id in setOf("m1", "p1", "s1", "g1") } + Capo("a", "Accessori"),
            List(13) { Capo("x$it", "Maglieria") },
        )
        gruppi.forEach { capi ->
            val r = disponi(capi).values.map { p ->
                val h = p.scala * ALTEZZA_CAPO * FORMA_TELA
                floatArrayOf(p.x - p.scala / 2, p.y - h / 2, p.x + p.scala / 2, p.y + h / 2)
            }
            assertEquals(capi.size, r.size)
            r.forEach { assertTrue(it.contentToString(), it[0] >= -0.001f && it[1] >= -0.001f && it[2] <= 1.001f && it[3] <= 1.001f) }
            for (i in r.indices) for (j in 0 until i) {
                val (a, b) = r[i] to r[j]
                assertFalse("$capi", minOf(a[2], b[2]) - maxOf(a[0], b[0]) > 0.001f && minOf(a[3], b[3]) - maxOf(a[1], b[1]) > 0.001f)
            }
        }
    }

    @Test fun ilRiquadroSegueIlCapo() {
        val pieno = 0xFF shl 24
        val pixel = IntArray(100 * 100) { i -> if (i % 100 in 40..59 && i / 100 in 20..79) pieno else 0 }
        assertEquals(Riquadro(39, 19, 22, 62), riquadroDelCapo(pixel, 100, 100))
        assertNull(riquadroDelCapo(IntArray(10_000), 100, 100))
        assertNull(riquadroDelCapo(IntArray(10_000) { pieno }, 100, 100))
    }

    @Test fun leggeLeRisposteDelMeteo() {
        val p = leggiPrevisioni("""{"daily":{"time":["2026-12-24","2026-12-25"],"temperature_2m_min":[1.4,null],"temperature_2m_max":[6.6,8],"precipitation_probability_max":[null,10],"weather_code":[71,0]}}""", 5)
        assertEquals(Tempo("2026-12-24", 1, 7, 0, 71), p.del(inverno))
        assertNull(p.del(inverno.plusDays(1)))
        assertEquals("Neve", p.giorni.first().cielo)
        assertEquals(Luogo("Padova", "Veneto, Italia", 45.4, 11.9), leggiLuoghi("""{"results":[{"name":"Padova","admin1":"Veneto","country":"Italia","latitude":45.4,"longitude":11.9}]}""").single())
        assertNotNull(leggiLuoghi("""{"generationtime_ms":1}"""))
    }

    private fun foto(sfondo: (Int, Int) -> Int, capo: (Int, Int) -> Boolean) = IntArray(200 * 240) { i ->
        val x = i % 200
        val y = i / 200
        val grigio = sfondo(x, y).coerceIn(0, 255)
        (0xFF shl 24) or if (capo(x, y)) 0x203A60 else (grigio shl 16) or (grigio shl 8) or grigio
    }

    @Test fun togliePerfinoUnoSfondoSfumato() {
        // Due scarpe su un muro che si scurisce, con un po' di grana.
        val scarpe = { x: Int, y: Int -> y in 80..160 && (x in 30..80 || x in 110..160) }
        val senza = togliSfondoUnito(foto({ x, y -> 230 - x / 5 - y / 6 + (x * 7 + y * 13) % 5 }, scarpe), 200, 240)!!
        assertEquals(0, senza[10 * 200 + 10] ushr 24)
        assertEquals(255, senza[120 * 200 + 50] ushr 24)
        assertEquals(255, senza[120 * 200 + 130] ushr 24)
        assertEquals(0, senza[120 * 200 + 95] ushr 24)
    }

    @Test fun lasciaStareGliSfondiDifficili() {
        val capo = { x: Int, y: Int -> x in 60..140 && y in 60..180 }
        assertNull(togliSfondoUnito(foto({ _, y -> if (y / 10 % 2 == 0) 220 else 120 }, capo), 200, 240))
        assertNull(togliSfondoUnito(foto({ _, _ -> 220 }, { _, _ -> false }), 200, 240))
        assertNull(togliSfondoUnito(foto({ _, y -> if (y % 40 in 0..2) 170 else 200 }, capo), 200, 240))
        assertNull(togliSfondoUnito(foto({ _, _ -> 220 }, { x, _ -> x in 60..140 }), 200, 240))
    }
}
