package app.atelier.wardrobe.dati

import kotlinx.serialization.Serializable

val CATEGORIE = listOf("Maglieria", "Camicie e T-shirt", "Pantaloni e jeans", "Giacche e capispalla", "Scarpe", "Accessori", "Altro")

/** Un capo, con gli stessi nomi di campo delle schede che il sito salva su Drive. */
@Serializable
data class Capo(
    val id: String,
    val categoria: String = "Altro",
    val tipo: String = "",
    val colore: String = "",
    val materiale: String = "",
    val texture: String = "",
    val vestibilita: String = "",
    val stagione: String = "",
    val occasioni: String = "",
    val compatibilita: String = "",
    val preferito: Boolean = false,
    val stato: String = "",
    val indossato: List<String> = emptyList(),
    val curatoIl: String = "",
    /** Si mostra la foto com'è stata scattata, anche se c'è il ritaglio. */
    val fotoOriginale: Boolean = false,
    /** Quando lo sfondo è stato tolto; [NON_RIUSCITO] se non si distingue il capo. */
    val ritaglio: Long = 0,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
) {
    val nome: String get() = tipo.ifBlank { categoria }
    val inLavatrice: Boolean get() = stato == "lavatrice"

    companion object {
        const val NON_RIUSCITO = -1L
    }
}

/** Dove sta un capo nella composizione: centro e larghezza, in frazioni della tela. */
@Serializable
data class Posto(val x: Float, val y: Float, val scala: Float)

@Serializable
data class Look(
    val id: String,
    val nome: String = "",
    val composizione: String = "",
    val capi: List<String> = emptyList(),
    /** Composizione fatta a mano nello Studio; vuota se i capi si dispongono da soli. */
    val posizioni: Map<String, Posto> = emptyMap(),
    val preferito: Boolean = false,
    val createdAt: Long = 0,
    val updatedAt: Long = 0,
)

@Serializable
data class Guardaroba(
    val capi: List<Capo> = emptyList(),
    val look: List<Look> = emptyList(),
    /** Abbinamenti che non piacciono, ciascuno come insieme di identificativi: non si ripropongono. */
    val scartati: List<Set<String>> = emptyList(),
)
