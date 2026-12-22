package app.atelier.wardrobe

import java.net.HttpURLConnection
import java.net.URL

private const val RELEASE = "https://api.github.com/repos/smonkey51-maker/Atelier/releases/latest"

data class NuovaBuild(val numero: Int, val indirizzo: String)

/** Il numero sta nel tag `build-N`; l'APK si installa con il numero di versione 1000 + N. */
fun buildDaTag(tag: String): Int? = Regex("^build-(\\d+)$").find(tag)?.groupValues?.get(1)?.toIntOrNull()

/** La Release più recente, se è più nuova di quella installata. Senza rete non dice nulla. Va chiamata fuori dal thread principale. */
fun cercaAggiornamento(installata: Long): NuovaBuild? = runCatching {
    val c = URL(RELEASE).openConnection() as HttpURLConnection
    c.connectTimeout = 10_000
    c.readTimeout = 10_000
    val testo = c.inputStream.bufferedReader().use { it.readText() }
    val numero = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"").find(testo)?.groupValues?.get(1)?.let(::buildDaTag) ?: return null
    if (1000 + numero <= installata) return null
    NuovaBuild(numero, "https://github.com/smonkey51-maker/Atelier/releases/download/build-$numero/Atelier-$numero.apk")
}.getOrNull()
