package app.atelier.wardrobe

import android.app.Application
import android.net.Uri
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import app.atelier.wardrobe.dati.Archivio
import app.atelier.wardrobe.dati.Capo
import app.atelier.wardrobe.dati.Guardaroba
import app.atelier.wardrobe.dati.Look
import app.atelier.wardrobe.dati.scriviBackup
import app.atelier.wardrobe.dati.unisci
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** L'ultima azione, con il guardaroba com'era prima: si può ancora annullare. */
class Annullabile(val testo: String, val prima: Guardaroba)

class Modellino(app: Application) : AndroidViewModel(app) {
    private val ultima = MutableStateFlow<Annullabile?>(null)
    val annullabile = ultima.asStateFlow()
    val archivio = Archivio(app)
    private val stato = MutableStateFlow<Guardaroba?>(null)
    val guardaroba = stato.asStateFlow()
    private val turno = Mutex()

    init {
        viewModelScope.launch {
            turno.withLock {
                stato.value = withContext(Dispatchers.IO) { runCatching { archivio.leggi() } }.getOrElse {
                    avvisa("Il guardaroba salvato non si legge: non lo sovrascrivo")
                    null
                }
                // Le foto dei capi eliminati restano finché si può annullare: si tolgono alla riapertura.
                stato.value?.let { g -> withContext(Dispatchers.IO) { archivio.tieniSoloFoto(g.capi.map { it.id }) } }
            }
        }
    }

    private fun avvisa(testo: String) = Toast.makeText(getApplication(), testo, Toast.LENGTH_LONG).show()

    /** Una modifica alla volta, salvata prima di mostrarla. Senza dati letti non si scrive nulla. */
    private fun modifica(errore: String = "Salvataggio non riuscito", fatto: String? = null, cambia: (Guardaroba) -> Guardaroba) {
        viewModelScope.launch {
            turno.withLock {
                val ora = stato.value ?: return@withLock
                withContext(Dispatchers.IO) { runCatching { cambia(ora).also(archivio::scrivi) } }
                    .onSuccess {
                        stato.value = it
                        ultima.value = fatto?.let { testo -> Annullabile(testo, ora) }
                    }
                    .onFailure { avvisa(errore) }
            }
        }
    }

    fun annulla() {
        val azione = ultima.value ?: return
        ultima.value = null
        modifica { azione.prima }
    }

    fun dimentica(azione: Annullabile) {
        ultima.compareAndSet(azione, null)
    }

    private fun Guardaroba.conCapo(id: String, f: (Capo) -> Capo) =
        copy(capi = capi.map { if (it.id == id) f(it).copy(updatedAt = System.currentTimeMillis()) else it })

    fun aggiungi(tipo: String, categoria: String, colore: String, stagione: String, foto: Uri?) =
        modifica("Non sono riuscito a salvare il capo") {
            val id = UUID.randomUUID().toString()
            if (foto != null) archivio.salvaFoto(id, foto)
            val adesso = System.currentTimeMillis()
            it.copy(capi = it.capi + Capo(id, categoria, tipo.trim(), colore.trim(), stagione = stagione.trim(), createdAt = adesso, updatedAt = adesso))
        }

    fun preferito(id: String) = modifica { g -> g.conCapo(id) { it.copy(preferito = !it.preferito) } }

    fun lavatrice(id: String) = modifica(fatto = if (stato.value?.capi?.find { it.id == id }?.inLavatrice == true) "Segnato come lavato" else "Messo in lavatrice") { g ->
        g.conCapo(id) { if (it.inLavatrice) it.copy(stato = "", curatoIl = LocalDate.now().toString()) else it.copy(stato = "lavatrice") }
    }

    /** Bucato fatto: tutti i capi in lavatrice tornano disponibili. */
    fun tuttiPuliti() = modifica(fatto = "Bucato fatto") { g ->
        g.capi.filter { it.inLavatrice }.fold(g) { acc, c -> acc.conCapo(c.id) { it.copy(stato = "", curatoIl = LocalDate.now().toString()) } }
    }

    fun indosso(ids: List<String>) = modifica(fatto = "Segnato come indossato oggi") { g ->
        val oggi = LocalDate.now().toString()
        ids.fold(g) { acc, id -> acc.conCapo(id) { if (oggi in it.indossato) it else it.copy(indossato = (it.indossato + oggi).takeLast(60)) } }
    }

    fun elimina(id: String) = modifica(fatto = "Capo eliminato") { g ->
        g.copy(capi = g.capi.filterNot { it.id == id }, look = g.look.map { it.copy(capi = it.capi - id) })
    }

    fun creaLook(nome: String, capi: List<String>) = modifica { g ->
        val adesso = System.currentTimeMillis()
        g.copy(look = g.look + Look(UUID.randomUUID().toString(), nome.trim(), capi = capi, createdAt = adesso, updatedAt = adesso))
    }

    fun preferitoLook(id: String) = modifica { g -> g.copy(look = g.look.map { if (it.id == id) it.copy(preferito = !it.preferito, updatedAt = System.currentTimeMillis()) else it }) }

    fun duplicaLook(id: String) = modifica(fatto = "Look duplicato") { g ->
        val originale = g.look.find { it.id == id } ?: return@modifica g
        val adesso = System.currentTimeMillis()
        g.copy(look = g.look + originale.copy(id = UUID.randomUUID().toString(), nome = originale.nome + " · copia", createdAt = adesso, updatedAt = adesso))
    }

    fun eliminaLook(id: String) = modifica(fatto = "Look rimosso") { g -> g.copy(look = g.look.filterNot { it.id == id }) }

    fun esporta(destinazione: Uri) {
        viewModelScope.launch {
            turno.withLock {
                val ora = stato.value ?: return@withLock
                withContext(Dispatchers.IO) {
                    runCatching { getApplication<Application>().contentResolver.openOutputStream(destinazione)!!.use { scriviBackup(it, ora, archivio::foto) } }
                }.onSuccess { avvisa("Backup salvato") }.onFailure { avvisa("Backup non riuscito") }
            }
        }
    }

    fun importa(zip: Uri) = modifica("Importazione non riuscita: scegli il file atelier-capi.zip") { g ->
        val nuovi = archivio.importa(zip)
        require(nuovi.capi.isNotEmpty() || nuovi.look.isNotEmpty())
        unisci(g, nuovi)
    }
}
