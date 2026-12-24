package app.atelier.wardrobe.dati

import android.content.Context
import androidx.core.content.edit
import java.time.LocalDate

/** Città, ultime previsioni e occasione di oggi: servono sia all'app sia al widget. */
class Preferenze(contesto: Context) {
    private val p = contesto.getSharedPreferences("atelier", Context.MODE_PRIVATE)

    var luogo: Luogo?
        get() = p.getString("luogo", null)?.let { runCatching { FormatoJson.decodeFromString<Luogo>(it) }.getOrNull() }
        set(v) = p.edit {
            putString("luogo", v?.let { FormatoJson.encodeToString(Luogo.serializer(), it) })
            remove("previsioni")
        }

    /** Le previsioni di ieri valgono ancora per i giorni che coprono: meglio di niente senza rete. */
    var previsioni: Previsioni?
        get() = p.getString("previsioni", null)?.let { runCatching { FormatoJson.decodeFromString<Previsioni>(it) }.getOrNull() }
        private set(v) = p.edit { putString("previsioni", v?.let { FormatoJson.encodeToString(Previsioni.serializer(), it) }) }

    /** L'occasione vale per il giorno in cui è stata scelta. */
    var occasione: Occasione?
        get() = p.getString("occasione", null)?.split('|')?.takeIf { it.first() == LocalDate.now().toString() }
            ?.let { v -> Occasione.entries.firstOrNull { it.name == v.last() } }
        set(v) = p.edit { putString("occasione", v?.let { "${LocalDate.now()}|${it.name}" }) }

    /** Rilegge il tempo se è passata più di un'ora. Fuori dal thread principale. */
    fun aggiornaMeteo(): Previsioni? {
        val dove = luogo ?: return null
        val ora = previsioni
        if (ora != null && System.currentTimeMillis() - ora.letteIl in 0..3_600_000L) return ora
        val nuove = runCatching { Meteo.leggi(dove) }.getOrNull() ?: return ora
        // Se nel frattempo è cambiata la città, queste previsioni non servono più.
        if (luogo == dove) previsioni = nuove
        return previsioni
    }

    /** La versione dell'app con cui ML Kit è caduto: con quella non si riprova. */
    var mlKitCaduto: Long
        get() = p.getLong("mlkit_caduto", 0)
        set(v) = p.edit { putLong("mlkit_caduto", v) }
}
