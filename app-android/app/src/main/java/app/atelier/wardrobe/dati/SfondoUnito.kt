package app.atelier.wardrobe.dati

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** Termini della superficie quadratica che descrive il fondale: segue sfumature e angoli più scuri. */
private const val TERMINI = 6

private class Fondale(val larghezza: Int, val altezza: Int, val coefficienti: Array<DoubleArray>) {
    fun distanza(pixel: IntArray, p: Int): Double {
        val f = termini(p % larghezza, p / larghezza, larghezza, altezza)
        var somma = 0.0
        for (canale in 0 until 3) {
            var atteso = 0.0
            for (k in 0 until TERMINI) atteso += coefficienti[canale][k] * f[k]
            val d = canaleDi(pixel[p], canale) - atteso
            somma += d * d
        }
        return sqrt(somma)
    }
}

private fun canaleDi(colore: Int, canale: Int) = (colore shr (16 - 8 * canale)) and 0xFF

private fun termini(x: Int, y: Int, larghezza: Int, altezza: Int): DoubleArray {
    val u = x.toDouble() / max(larghezza - 1, 1) * 2 - 1
    val v = y.toDouble() / max(altezza - 1, 1) * 2 - 1
    return doubleArrayOf(1.0, u, v, u * u, u * v, v * v)
}

private fun risolvi(a: Array<DoubleArray>, b: DoubleArray): DoubleArray? {
    val n = b.size
    for (i in 0 until n) {
        val m = (i until n).maxBy { abs(a[it][i]) }
        a[i] = a[m].also { a[m] = a[i] }
        b[i] = b[m].also { b[m] = b[i] }
        if (abs(a[i][i]) < 1e-9) return null
        for (r in i + 1 until n) {
            val f = a[r][i] / a[i][i]
            for (k in i until n) a[r][k] -= f * a[i][k]
            b[r] -= f * b[i]
        }
    }
    val x = DoubleArray(n)
    for (i in n - 1 downTo 0) x[i] = (b[i] - (i + 1 until n).sumOf { a[i][it] * x[it] }) / a[i][i]
    return x
}

private fun adatta(pixel: IntArray, larghezza: Int, altezza: Int, punti: List<Int>): Fondale? {
    val a = Array(3) { Array(TERMINI) { DoubleArray(TERMINI) } }
    val b = Array(3) { DoubleArray(TERMINI) }
    for (p in punti) {
        val f = termini(p % larghezza, p / larghezza, larghezza, altezza)
        for (c in 0 until 3) for (r in 0 until TERMINI) {
            b[c][r] += f[r] * canaleDi(pixel[p], c)
            for (k in 0 until TERMINI) a[c][r][k] += f[r] * f[k]
        }
    }
    val soluzioni = (0 until 3).mapNotNull { risolvi(a[it], b[it]) }
    return if (soluzioni.size == 3) Fondale(larghezza, altezza, soluzioni.toTypedArray()) else null
}

/**
 * Il ritaglio del sito, senza servizi esterni: impara il fondale dal bordo della foto e tiene ciò che se ne stacca.
 * Restituisce i pixel con lo sfondo trasparente, o nullo se il fondale non è uniforme o il capo tocca il bordo.
 */
fun togliSfondoUnito(pixel: IntArray, larghezza: Int, altezza: Int): IntArray? {
    if (larghezza < 40 || altezza < 40) return null
    val totale = larghezza * altezza
    val bordo = (0 until totale).filter { p ->
        val x = p % larghezza
        val y = p / larghezza
        (x < 6 || y < 6 || x >= larghezza - 6 || y >= altezza - 6) && (x + y) % 2 == 0
    }
    var punti = bordo
    var fondale = adatta(pixel, larghezza, altezza, punti) ?: return null
    repeat(2) {
        // Si scarta ciò che sul bordo non è sfondo, e si riprova.
        val distanze = punti.map { fondale.distanza(pixel, it) }
        val soglia = max(10.0, distanze.sorted()[distanze.size / 2] * 3)
        punti = punti.filterIndexed { i, _ -> distanze[i] <= soglia }
        if (punti.size < bordo.size / 2) return null
        fondale = adatta(pixel, larghezza, altezza, punti) ?: return null
    }
    val scarto = sqrt(punti.sumOf { p -> fondale.distanza(pixel, p).let { it * it } } / punti.size)
    if (scarto > 20) return null
    val soglia = min(34.0, max(15.0, scarto * 3))

    val grezza = BooleanArray(totale) { fondale.distanza(pixel, it) > soglia }
    // Righe, piastrelle o assi arrivano fino al bordo: il fondale non è uniforme e resterebbero attorno al capo.
    if (bordo.count { grezza[it] } > bordo.size * 0.02) return null
    // Via i puntini: un pixel resta se la maggior parte dei vicini è capo.
    val maschera = BooleanArray(totale)
    for (y in 2 until altezza - 2) for (x in 2 until larghezza - 2) {
        var n = 0
        for (dy in -2..2) for (dx in -2..2) if (grezza[(y + dy) * larghezza + x + dx]) n++
        maschera[y * larghezza + x] = n >= 13
    }

    val pila = IntArray(totale)
    fun allaga(da: Int, libero: (Int) -> Boolean, segna: (Int) -> Unit): Int {
        var cima = 0
        var area = 0
        segna(da)
        pila[cima++] = da
        while (cima > 0) {
            val q = pila[--cima]
            area++
            val x = q % larghezza
            fun prova(p: Int) { if (libero(p)) { segna(p); pila[cima++] = p } }
            if (x > 0) prova(q - 1)
            if (x < larghezza - 1) prova(q + 1)
            if (q >= larghezza) prova(q - larghezza)
            if (q < totale - larghezza) prova(q + larghezza)
        }
        return area
    }

    // Il pezzo più grande e quelli almeno un decimo (l'altra scarpa); le macchie isolate no.
    val etichette = IntArray(totale)
    val aree = mutableListOf(0)
    for (p in 0 until totale) if (maschera[p] && etichette[p] == 0) {
        val nuova = aree.size
        aree += allaga(p, { maschera[it] && etichette[it] == 0 }, { etichette[it] = nuova })
    }
    val massima = aree.max()
    if (massima < totale * 0.04) return null
    val tenuti = BooleanArray(totale) { etichette[it] > 0 && aree[etichette[it]] >= massima * 0.1 }

    // Ciò che dal bordo non si raggiunge è dentro il capo, anche se ha il colore dello sfondo.
    val fuori = BooleanArray(totale)
    for (p in bordo) if (!tenuti[p] && !fuori[p]) allaga(p, { !tenuti[it] && !fuori[it] }, { fuori[it] = true })
    if (fuori.count { !it }.toDouble() / totale !in 0.05..0.88) return null
    // Se il capo arriva al bordo il ritaglio verrebbe tronco, e un disegno sul fondale passerebbe per capo.
    if (bordo.count { p ->
            val x = (p % larghezza).coerceIn(4, larghezza - 5)
            val y = (p / larghezza).coerceIn(4, altezza - 5)
            !fuori[y * larghezza + x]
        } > bordo.size * 0.02
    ) return null

    // Un pixel in meno toglie l'alone, la media dei vicini ammorbidisce il contorno.
    val stretta = BooleanArray(totale)
    for (y in 1 until altezza - 1) for (x in 1 until larghezza - 1) {
        val p = y * larghezza + x
        stretta[p] = !fuori[p] && !fuori[p - 1] && !fuori[p + 1] && !fuori[p - larghezza] && !fuori[p + larghezza]
    }
    return IntArray(totale) { p ->
        val x = p % larghezza
        val y = p / larghezza
        var n = 0
        if (x in 1 until larghezza - 1 && y in 1 until altezza - 1) for (dy in -1..1) for (dx in -1..1) if (stretta[p + dy * larghezza + dx]) n++
        (255 * n / 9 shl 24) or (pixel[p] and 0xFFFFFF)
    }
}
