package app.atelier.wardrobe.dati

import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.ln

private const val TOP_CALDO = "Maglieria"
private const val TOP_LEGGERO = "Camicie e T-shirt"
private const val SOTTO = "Pantaloni e jeans"
private const val FUORI = "Giacche e capispalla"
private const val SCARPE = "Scarpe"
private const val ACCESSORI = "Accessori"

/** Parole all'inizio di una parola: «cene» vale per «cena», «scena» no. */
private fun iniziano(vararg parole: String) = Regex("(?<![a-zàèéìòù])(?:" + parole.joinToString("|") + ")", RegexOption.IGNORE_CASE)

/** Le stesse parole con cui il sito leggeva il campo «occasioni» dei capi. */
enum class Occasione(val nome: String, val parole: Regex) {
    LAVORO("Lavoro", iniziano("lavoro", "ufficio", "business", "formal", "elegan", "riunion", "smart", "professional")),
    SERATA("Serata", iniziano("serata", "cena", "aperitiv", "elegan", "event", "festa", "formal", "sera", "uscita", "cerimoni")),
    WEEKEND("Weekend", iniziano("casual", "quotidian", "tempo libero", "comod", "relax", "weekend", "informal", "viaggio")),
}

/** Un abbinamento già pronto, con un titolo e il motivo in una riga. */
data class Proposta(val capi: List<Capo>, val titolo: String, val nota: String) {
    val ids: Set<String> = capi.mapTo(mutableSetOf()) { it.id }

    /** Sopra, sotto e scarpe: è l'abbinamento che si scarta, comunque si completi con giacca e accessori. */
    val cuore: Set<String> = capi.filter { it.categoria != FUORI && it.categoria != ACCESSORI }.mapTo(mutableSetOf()) { it.id }
}

private fun stagioniDi(data: LocalDate, tempo: Tempo?): List<String> = if (tempo != null) when {
    tempo.max < 12 -> listOf("inverno", "autunno")
    tempo.max < 19 -> listOf("autunno", "primavera")
    tempo.max < 26 -> listOf("primavera", "estate")
    else -> listOf("estate")
} else when (data.monthValue) {
    12, 1, 2 -> listOf("inverno")
    3, 4, 5 -> listOf("primavera")
    6, 7, 8 -> listOf("estate")
    else -> listOf("autunno")
}

private val OGNI_STAGIONE = Regex("non determinabile|tutt|ogni|quattro")

/** 3 se è la stagione giusta, 1 se la scheda non lo dice, 0 se è un'altra stagione. */
private fun perStagione(c: Capo, stagioni: List<String>): Double {
    val s = c.stagione.lowercase()
    return if (s.isBlank() || OGNI_STAGIONE.containsMatchIn(s)) 1.0 else if (stagioni.any { it in s }) 3.0 else 0.0
}

private fun perOccasione(c: Capo, occasione: Occasione?): Double = when {
    occasione == null || c.occasioni.isBlank() || "non determinabile" in c.occasioni.lowercase() -> 1.0
    occasione.parole.containsMatchIn(c.occasioni) -> 2.0
    else -> 0.25
}

/** Chi è appena stato indossato riposa, chi è dimenticato torna. Il giorno stesso non conta, o la proposta cambierebbe appena confermata. */
private fun perRiposo(c: Capo, data: LocalDate): Double {
    val ultima = c.indossato.filter { it.take(10) < data.toString() }.maxOrNull()?.let { runCatching { LocalDate.parse(it.take(10)) }.getOrNull() }
    val giorni = ultima?.let { ChronoUnit.DAYS.between(it, data) }
    val riposo = when {
        giorni == null -> 1.3
        giorni < 2 -> 0.35
        giorni < 5 -> 0.7
        giorni >= 60 -> 2.2
        giorni >= 21 -> 1.5
        else -> 1.0
    }
    return riposo * if (c.preferito) 1.5 else 1.0
}

private val SCARPE_DELICATE = Regex("camoscio|suede|nabuk|nubuk|scamosciat|tela\\b|canvas|velluto|raso\\b|lino\\b", RegexOption.IGNORE_CASE)
private val IMPERMEABILE = Regex("impermeabil|waterproof|gore-?tex|antipioggia|k-?way|trench|cerat", RegexOption.IGNORE_CASE)

private fun perPioggia(c: Capo, piove: Boolean): Double {
    val testo = "${c.tipo} ${c.materiale} ${c.texture} ${c.compatibilita}"
    return when {
        !piove -> 1.0
        c.categoria == SCARPE && SCARPE_DELICATE.containsMatchIn(testo) -> 0.12
        c.categoria == FUORI && IMPERMEABILE.containsMatchIn(testo) -> 2.5
        else -> 1.0
    }
}

private enum class Tinta(val parole: Regex) {
    NEUTRA(iniziano("ner[oaie]", "bianc", "grigi", "panna", "crema", "beige", "sabbia", "antracite", "avorio", "ecr", "tortora", "navy", "blu", "denim", "jeans", "indaco", "marron", "cuoio", "cammello", "kaki")),
    VERDE(iniziano("verd", "oliva", "salvia", "militare")),
    ROSSA(iniziano("ross", "bordeaux", "vinaccia", "mattone", "rosa", "fucsia")),
    CALDA(iniziano("giall", "senape", "arancion", "ocra", "ruggine")),
    FREDDA(iniziano("azzurr", "celeste", "turchese", "viola", "lilla", "petrolio")),
}

private fun tinta(c: Capo): Tinta? = Tinta.entries.filter { it.parole.containsMatchIn(c.colore) }
    .minByOrNull { it.parole.find(c.colore)!!.range.first }

/** I neutri stanno con tutto; due colori accesi diversi si contendono l'occhio; lo stesso tono si richiama. */
private fun accordo(a: Tinta?, b: Tinta?): Double = when {
    a == null || b == null -> 1.0
    a == Tinta.NEUTRA && b == Tinta.NEUTRA -> 1.1
    a == Tinta.NEUTRA || b == Tinta.NEUTRA -> 1.25
    a == b -> 1.0
    else -> 0.45
}

/** Il primo colore scritto nella scheda: «Blu notte, righe bianche» diventa «blu notte». */
private fun coloreBreve(c: Capo): String = c.colore.split(',', '/', '(', ';').first().split(" con ", " e ").first().trim().lowercase().takeIf { it.length in 2..16 && it != "non determinabile" }.orEmpty()

private fun titolo(capi: List<Capo>): String {
    val colori = capi.map(::coloreBreve).filter { it.isNotEmpty() }.distinct().take(2)
    val primo = colori.firstOrNull()?.replaceFirstChar(Char::uppercase)
    return when (colori.size) {
        0 -> capi.first().nome
        1 -> "Tutto ${colori.first()}"
        else -> "$primo e ${colori.last()}"
    }
}

private fun <T> pesati(voci: List<Pair<T, Double>>, quanti: Int) = voci.sortedByDescending { it.second }.take(quanti)

/**
 * Le proposte di un giorno, dalla migliore. A parità di guardaroba, giorno, tempo e occasione sono sempre le stesse:
 * Home, Calendario e widget mostrano la stessa cosa.
 */
fun proposte(g: Guardaroba, data: LocalDate, occasione: Occasione? = null, tempo: Tempo? = null, quante: Int = 5): List<Proposta> {
    val stagioni = stagioniDi(data, tempo)
    val piove = tempo?.piove == true
    fun peso(c: Capo): Double {
        // Un po' di caso, fisso per quel giorno, così domani cambia anche a parità di tutto il resto.
        val caso = 0.75 + Math.floorMod("$data${c.id}".hashCode() * 31 + data.dayOfYear * 7919, 1000) / 2000.0
        return perStagione(c, stagioni) * perOccasione(c, occasione) * perRiposo(c, data) * perPioggia(c, piove) * caso
    }
    val puliti = g.capi.filterNot { it.inLavatrice }
    fun candidati(quanti: Int, obbligo: Boolean, vararg categorie: String): List<Pair<Capo, Double>> {
        val tutti = puliti.filter { it.categoria in categorie }.map { it to peso(it) }
        val adatti = tutti.filter { it.second > 0 }
        // Meglio un capo fuori stagione che uscire senza pantaloni; una giacca o un accessorio invece si può evitare.
        return pesati(if (adatti.isEmpty() && obbligo) tutti.map { it.first to 0.05 } else adatti, quanti)
    }
    val caldo = tempo != null && tempo.max >= 26
    val freddo = tempo != null && tempo.max < 12
    val sopra = candidati(12, true, TOP_CALDO, TOP_LEGGERO)
        .map { (c, p) -> c to if ((caldo && c.categoria == TOP_CALDO) || (freddo && c.categoria == TOP_LEGGERO)) p * 0.3 else p }
    val ruoli = listOf(sopra, candidati(10, true, SOTTO), candidati(8, true, SCARPE)).filter { it.isNotEmpty() }
    if (ruoli.size < 2) return emptyList()

    var insiemi = listOf(emptyList<Capo>() to 0.0)
    for (ruolo in ruoli) insiemi = insiemi.flatMap { (capi, punti) ->
        ruolo.map { (c, p) -> (capi + c) to punti + ln(p) + capi.sumOf { ln(accordo(tinta(it), tinta(c))) } }
    }
    val rimasti = insiemi.mapNotNull { (capi, punti) ->
        val ids = capi.mapTo(mutableSetOf()) { it.id }
        if (g.scartati.any { it == ids }) null
        // Un abbinamento quasi uguale a uno scartato si propone, ma dopo gli altri.
        else Triple(capi, ids, punti - 0.6 * g.scartati.count { s -> (s intersect ids).size == ids.size - 1 && s.size == ids.size })
    }.toMutableList()

    val fuori = when {
        tempo == null -> data.monthValue in listOf(1, 2, 3, 10, 11, 12)
        tempo.max < 12 -> true
        tempo.max < 19 -> tempo.min < 12 || piove
        tempo.max < 26 -> piove
        else -> false
    }
    val giacche = if (fuori) candidati(6, false, FUORI) else emptyList()
    val accessori = candidati(6, false, ACCESSORI)
    val scelte = mutableListOf<Proposta>()
    val usati = mutableMapOf<String, Int>()
    while (scelte.size < quante && rimasti.isNotEmpty()) {
        // Ogni capo già proposto pesa meno: scorrendo si vedono abbinamenti davvero diversi.
        val prossimo = rimasti.maxBy { (_, ids, punti) -> punti - ids.sumOf { 1.2 * (usati[it] ?: 0) } }
        rimasti -= prossimo
        val base = prossimo.first
        fun compagno(voci: List<Pair<Capo, Double>>) = voci.maxByOrNull { (c, p) -> ln(p) + base.sumOf { ln(accordo(tinta(it), tinta(c))) } - 0.8 * (usati[c.id] ?: 0) }?.first
        val capi = listOfNotNull(compagno(giacche)) + base + listOfNotNull(compagno(accessori))
        capi.forEach { usati[it.id] = (usati[it.id] ?: 0) + 1 }
        val scarpe = base.firstOrNull { it.categoria == SCARPE }
        val nota = when {
            piove && scarpe != null && perPioggia(scarpe, true) < 1 -> "Piove: queste scarpe soffrono l'acqua."
            fuori && giacche.isEmpty() && tempo != null -> if (piove) "Piove, ma non c'è una giacca pulita adatta." else "Fa freddo, ma non c'è una giacca pulita adatta."
            piove -> "Con la pioggia prevista, meglio coprirsi."
            base.any { it.indossato.isEmpty() } -> "${base.first { it.indossato.isEmpty() }.nome}: non l'hai ancora messo."
            occasione != null && base.all { perOccasione(it, occasione) > 1 } -> "Tutto adatto a: ${occasione.nome.lowercase()}."
            else -> {
                val fermo = base.minBy { it.indossato.maxOrNull().orEmpty() }
                val giorni = runCatching { ChronoUnit.DAYS.between(LocalDate.parse(fermo.indossato.max().take(10)), data) }.getOrDefault(0)
                if (giorni >= 14) "${fermo.nome}: non lo metti da $giorni giorni." else "Scelto tra i capi puliti."
            }
        }
        scelte += Proposta(capi, titolo(base), nota)
    }
    return scelte
}

private fun ruolo(c: Capo): Int = when (c.categoria) { FUORI -> 0; TOP_CALDO, TOP_LEGGERO -> 1; SOTTO -> 2; SCARPE -> 3; ACCESSORI -> 4; else -> 5 }

/** Altezza di un capo rispetto alla sua larghezza, e larghezza della tela rispetto alla sua altezza. */
const val ALTEZZA_CAPO = 1.2f
const val FORMA_TELA = 0.8f

/** Dispone i capi come su un tavolo, senza sovrapporli: giacca e maglia in alto, pantaloni di lato, scarpe in basso. */
fun disponi(capi: List<Capo>): Map<String, Posto> {
    val ruoli = capi.map(::ruolo)
    if (capi.size > 5 || 5 in ruoli || ruoli.distinct().size != ruoli.size) {
        var colonne = 1
        while (colonne * colonne < capi.size) colonne++
        val righe = (capi.size + colonne - 1) / colonne.coerceAtLeast(1)
        // Ogni riquadro sta nella sua cella sia in larghezza sia in altezza.
        val scala = minOf(0.92f / colonne, 0.92f / (righe * ALTEZZA_CAPO * FORMA_TELA))
        return capi.sortedBy(::ruolo).mapIndexed { i, c -> c.id to Posto((i % colonne + 0.5f) / colonne, (i / colonne + 0.5f) / righe, scala) }.toMap()
    }
    val conGiacca = 0 in ruoli
    return capi.associate { c ->
        c.id to when (ruolo(c)) {
            0 -> Posto(0.27f, 0.27f, 0.48f)
            1 -> if (conGiacca) Posto(0.75f, 0.24f, 0.44f) else Posto(0.27f, 0.28f, 0.48f)
            2 -> if (conGiacca) Posto(0.75f, 0.73f, 0.48f) else Posto(0.75f, 0.32f, 0.48f)
            3 -> if (conGiacca) Posto(0.25f, 0.68f, 0.34f) else Posto(0.28f, 0.76f, 0.42f)
            else -> if (conGiacca) Posto(0.25f, 0.92f, 0.15f) else Posto(0.75f, 0.77f, 0.36f)
        }
    }
}
