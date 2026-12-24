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
import app.atelier.wardrobe.dati.Luogo
import app.atelier.wardrobe.dati.Meteo
import app.atelier.wardrobe.dati.Occasione
import app.atelier.wardrobe.dati.Posto
import app.atelier.wardrobe.dati.Preferenze
import app.atelier.wardrobe.dati.Proposta
import app.atelier.wardrobe.dati.Scontorno
import app.atelier.wardrobe.dati.scriviBackup
import app.atelier.wardrobe.dati.unisci
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.filterNotNull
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

    private val preferenze = Preferenze(app)
    private val statoLuogo = MutableStateFlow(preferenze.luogo)
    val luogo = statoLuogo.asStateFlow()
    private val statoPrevisioni = MutableStateFlow(preferenze.previsioni)
    val previsioni = statoPrevisioni.asStateFlow()
    private val statoOccasione = MutableStateFlow(preferenze.occasione)
    val occasione = statoOccasione.asStateFlow()

    /** Quante foto restano senza lo sfondo tolto, mentre il lavoro è in corso. */
    private val statoRitagli = MutableStateFlow(0)
    val daRitagliare = statoRitagli.asStateFlow()
    private val richiesteRitaglio = Channel<Unit>(Channel.CONFLATED)

    /** Il capo per cui si è chiesto a mano di togliere lo sfondo: solo per lui si spiega se non riesce. */
    private var chiesto: String? = null

    init {
        aggiornaMeteo()
        viewModelScope.launch { for (richiesta in richiesteRitaglio) ritagliaTutti() }
        viewModelScope.launch {
            @OptIn(FlowPreview::class)
            combine(stato.filterNotNull(), statoPrevisioni, statoOccasione) { _, _, _ -> }.debounce(1500).collect { aggiornaWidget(getApplication()) }
        }
        viewModelScope.launch {
            turno.withLock {
                stato.value = withContext(Dispatchers.IO) { runCatching { archivio.leggi() } }.getOrElse {
                    avvisa("Il guardaroba salvato non si legge: non lo sovrascrivo")
                    null
                }
                // Le foto dei capi eliminati restano finché si può annullare: si tolgono alla riapertura.
                stato.value?.let { g -> withContext(Dispatchers.IO) { archivio.tieniSoloFoto(g.capi.map { it.id }) } }
                richiesteRitaglio.trySend(Unit)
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
                        // Un capo aggiunto o importato può avere una foto da ritagliare.
                        if (it.capi.size > ora.capi.size) richiesteRitaglio.trySend(Unit)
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

    /** Una foto alla volta, finché ce ne sono. Senza modello o senza Play Services restano le foto originali. */
    private suspend fun ritagliaTutti() {
        val rimandati = mutableSetOf<String>()
        fun rimasti() = stato.value?.capi.orEmpty().filter {
            it.id !in rimandati && !it.fotoOriginale && it.ritaglio != Capo.NON_RIUSCITO && archivio.foto(it.id).exists() && !archivio.ritaglio(it.id).exists()
        }
        try {
            if (withContext(Dispatchers.IO) { rimasti() }.isEmpty()) return
            withContext(Dispatchers.Default) {
                Scontorno(getApplication()).use { scontorno ->
                    if (!scontorno.pronto()) error("Il modello non c'è")
                    while (true) {
                        val capi = rimasti()
                        statoRitagli.value = capi.size
                        val capo = capi.firstOrNull() ?: break
                        val riuscito = try {
                            scontorno.ritaglia(archivio.foto(capo.id), archivio.ritaglio(capo.id))
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                            // Un errore passeggero: si riprova alla prossima apertura, e dopo tre ci si ferma.
                            rimandati += capo.id
                            if (rimandati.size >= 3) break
                            continue
                        }
                        if (capo.id == chiesto) {
                            chiesto = null
                            if (!riuscito) withContext(Dispatchers.Main) { avvisa("In questa foto non distinguo il capo dallo sfondo: tengo l'originale") }
                        }
                        segnaRitaglio(capo.id, if (riuscito) System.currentTimeMillis() else Capo.NON_RIUSCITO)
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // Senza modello o senza rete: ci si riprova da soli alla prossima apertura.
        } finally {
            statoRitagli.value = 0
            if (chiesto != null) avvisa("Ora non riesco a togliere lo sfondo: ci riprovo alla prossima apertura")
            chiesto = null
        }
    }

    /** Non è un'azione dell'utente: non cambia la data di modifica e lascia annullabile l'ultima. */
    private suspend fun segnaRitaglio(id: String, valore: Long) = turno.withLock {
        val ora = stato.value ?: return@withLock
        val dopo = ora.copy(capi = ora.capi.map { if (it.id == id) it.copy(ritaglio = valore) else it })
        withContext(Dispatchers.IO) { runCatching { archivio.scrivi(dopo) } }.onSuccess { stato.value = dopo }
    }

    /** Passa dalla foto originale a quella senza sfondo, e viceversa. */
    fun usaOriginale(id: String, originale: Boolean) {
        modifica { g -> g.conCapo(id) { it.copy(fotoOriginale = originale, ritaglio = if (originale) it.ritaglio else 0) } }
        if (originale) return
        chiesto = id
        viewModelScope.launch { turno.withLock { }; richiesteRitaglio.trySend(Unit) }
    }

    fun aggiornaMeteo() {
        viewModelScope.launch {
            statoPrevisioni.value = withContext(Dispatchers.IO) { preferenze.aggiornaMeteo() }
            statoOccasione.value = preferenze.occasione
        }
    }

    /** Nullo se non c'è rete: diverso da «nessuna città con questo nome». */
    suspend fun cercaLuoghi(nome: String): List<Luogo>? = withContext(Dispatchers.IO) { runCatching { Meteo.cerca(nome) }.getOrNull() }

    fun scegliLuogo(nuovo: Luogo?) {
        preferenze.luogo = nuovo
        statoLuogo.value = nuovo
        statoPrevisioni.value = null
        aggiornaMeteo()
    }

    fun scegliOccasione(nuova: Occasione?) {
        preferenze.occasione = nuova
        statoOccasione.value = nuova
    }

    /** Il cuore su una proposta la tiene tra i look; toccato di nuovo la toglie. */
    fun piace(p: Proposta) = modifica { g ->
        val gia = g.look.filter { it.capi.toSet() == p.ids }
        if (gia.isNotEmpty()) return@modifica g.copy(look = g.look - gia.toSet())
        val adesso = System.currentTimeMillis()
        g.copy(look = g.look + Look(UUID.randomUUID().toString(), p.titolo, capi = p.capi.map { it.id }, preferito = true, createdAt = adesso, updatedAt = adesso))
    }

    fun scarta(p: Proposta) = modifica(fatto = "Non te lo ripropongo") { g -> g.copy(scartati = (g.scartati + listOf(p.cuore)).distinct()) }

    fun dimenticaScarti() = modifica { it.copy(scartati = emptyList()) }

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

    fun indosso(ids: List<String>) = modifica(fatto = "Segnato come indossato oggi") { g ->
        val oggi = LocalDate.now().toString()
        ids.fold(g) { acc, id -> acc.conCapo(id) { if (oggi in it.indossato) it else it.copy(indossato = (it.indossato + oggi).takeLast(60)) } }
    }

    fun elimina(id: String) = modifica(fatto = "Capo eliminato") { g ->
        g.copy(capi = g.capi.filterNot { it.id == id }, look = g.look.map { it.copy(capi = it.capi - id) })
    }

    /** Crea il look, o aggiorna quello con quell'identificativo. */
    fun salvaLook(id: String?, nome: String, capi: List<String>, posizioni: Map<String, Posto>) = modifica { g ->
        val adesso = System.currentTimeMillis()
        if (g.look.any { it.id == id }) g.copy(look = g.look.map { if (it.id == id) it.copy(nome = nome.trim(), capi = capi, posizioni = posizioni, updatedAt = adesso) else it })
        else g.copy(look = g.look + Look(UUID.randomUUID().toString(), nome.trim(), capi = capi, posizioni = posizioni, createdAt = adesso, updatedAt = adesso))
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
