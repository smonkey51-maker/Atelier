package app.atelier.wardrobe.dati

private const val SEMPRE = "Tutto l'anno"
val STAGIONI = listOf("Primavera", "Estate", "Autunno", "Inverno", SEMPRE)

/** Le schede tengono stagioni e occasioni in una riga sola, separate da virgole: la stessa che legge il sito. */
private fun voci(testo: String) = testo.split(",").map { it.trim() }.filter { it.isNotEmpty() }

fun inElenco(testo: String, voce: String) = voci(testo).any { it.equals(voce, ignoreCase = true) }

/** «Tutto l'anno» esclude le altre, e sceglierne una toglie «Tutto l'anno». */
fun toccaStagione(testo: String, voce: String): String {
    if (inElenco(testo, voce)) return voci(testo).filterNot { it.equals(voce, ignoreCase = true) }.joinToString(", ")
    if (voce == SEMPRE) return SEMPRE
    return STAGIONI.filter { it != SEMPRE && (it == voce || inElenco(testo, it)) }.joinToString(", ")
}

/** Una voce scritta in altro modo («ufficio» per Lavoro) conta come scelta, e toccando la pillola si toglie. */
fun toccaOccasione(testo: String, nome: String): String {
    val o = Occasione.entries.first { it.nome == nome }
    val resto = voci(testo).filterNot { o.parole.containsMatchIn(it) }
    return (if (o.parole.containsMatchIn(testo)) resto else voci(testo) + nome).joinToString(", ")
}
