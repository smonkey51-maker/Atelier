package app.atelier.wardrobe.dati

import java.time.LocalDate
import kotlinx.serialization.json.Json

val FormatoJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    isLenient = true
}

private val SCHEDA = Regex("""^(garment|look)-(.+)\.json$""")
private val FOTO = Regex("""^photo-(.+)\.jpg$""")

/** Che cosa è un file della cartella ATELIER di Drive, dal suo nome. */
sealed interface FileDrive {
    data class SchedaCapo(val id: String) : FileDrive
    data class SchedaLook(val id: String) : FileDrive
    data class Foto(val id: String) : FileDrive
}

fun riconosci(percorso: String): FileDrive? {
    // Le schede eliminate non vanno importate.
    if (percorso.contains("Eliminati/")) return null
    val nome = percorso.substringAfterLast('/')
    // L'identificativo diventa un nome di file: niente separatori.
    FOTO.find(nome)?.let { return FileDrive.Foto(it.groupValues[1]) }
    val m = SCHEDA.find(nome) ?: return null
    return if (m.groupValues[1] == "garment") FileDrive.SchedaCapo(m.groupValues[2]) else FileDrive.SchedaLook(m.groupValues[2])
}

/** Unisce quanto importato: a parità di identificativo vince la modifica più recente. */
fun unisci(ora: Guardaroba, nuovi: Guardaroba): Guardaroba = Guardaroba(
    (ora.capi + nuovi.capi).groupBy { it.id }.map { (_, v) -> v.maxBy { it.updatedAt } }.sortedBy { it.createdAt },
    (ora.look + nuovi.look).groupBy { it.id }.map { (_, v) -> v.maxBy { it.updatedAt } }.sortedBy { it.createdAt },
)

/**
 * Idea del giorno: un capo pulito per ruolo, preferendo chi riposa da più tempo. [giro] ne propone un altro.
 * Quello che si segna oggi non conta fino a domani, altrimenti "Indosso questo" cambierebbe il look appena scelto.
 */
fun ideaDelGiorno(capi: List<Capo>, giro: Int, oggi: LocalDate = LocalDate.now()): List<Capo> =
    listOf(listOf("Maglieria", "Camicie e T-shirt"), listOf("Pantaloni e jeans"), listOf("Scarpe")).mapNotNull { ruolo ->
        val adatti = capi.filter { it.categoria in ruolo && !it.inLavatrice }.sortedBy { c -> c.indossato.lastOrNull { it < oggi.toString() }.orEmpty() }
        if (adatti.isEmpty()) null else adatti[Math.floorMod(giro, adatti.size)]
    }

fun piuIndossati(capi: List<Capo>, quanti: Int = 5): List<Capo> =
    capi.filter { it.indossato.isNotEmpty() }.sortedByDescending { it.indossato.size }.take(quanti)

/** Capi indossati almeno una volta negli ultimi [giorni] (le date sono in formato ISO, quindi ordinabili). */
fun usatiDa(capi: List<Capo>, oggi: LocalDate, giorni: Long): List<Capo> {
    val limite = oggi.minusDays(giorni).toString()
    return capi.filter { c -> c.indossato.any { it > limite } }
}
