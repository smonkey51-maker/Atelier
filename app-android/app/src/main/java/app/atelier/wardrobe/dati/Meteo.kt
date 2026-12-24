package app.atelier.wardrobe.dati

import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.serialization.Serializable

@Serializable
data class Luogo(val nome: String, val dettaglio: String = "", val lat: Double, val lon: Double)

/** Il tempo di un giorno: minima, massima, probabilità di pioggia e codice del cielo. */
@Serializable
data class Tempo(val data: String, val min: Int, val max: Int, val pioggia: Int, val codice: Int) {
    val piove: Boolean get() = pioggia >= 50
    val cielo: String get() = when (codice) {
        0, 1 -> "Sereno"
        2 -> "Poco nuvoloso"
        3 -> "Nuvoloso"
        45, 48 -> "Nebbia"
        in 71..77, 85, 86 -> "Neve"
        in 95..99 -> "Temporale"
        in 51..67, in 80..82 -> "Pioggia"
        else -> "Variabile"
    }
}

@Serializable
data class Previsioni(val letteIl: Long, val giorni: List<Tempo>) {
    fun del(data: LocalDate): Tempo? = giorni.firstOrNull { it.data == data.toString() }
}

@Serializable
private data class Risultati(val results: List<Trovato> = emptyList())

@Serializable
private data class Trovato(val name: String, val admin1: String? = null, val country: String? = null, val latitude: Double, val longitude: Double)

@Serializable
private data class Risposta(val daily: Giorni)

@Serializable
private data class Giorni(
    val time: List<String>, val temperature_2m_min: List<Double?>, val temperature_2m_max: List<Double?>,
    val precipitation_probability_max: List<Int?> = emptyList(), val weather_code: List<Int?> = emptyList(),
)

fun leggiLuoghi(testo: String): List<Luogo> = FormatoJson.decodeFromString<Risultati>(testo).results.map {
    Luogo(it.name, listOfNotNull(it.admin1, it.country).joinToString(", "), it.latitude, it.longitude)
}

fun leggiPrevisioni(testo: String, adesso: Long): Previsioni {
    val g = FormatoJson.decodeFromString<Risposta>(testo).daily
    return Previsioni(adesso, g.time.mapIndexedNotNull { i, data ->
        val min = g.temperature_2m_min.getOrNull(i) ?: return@mapIndexedNotNull null
        val max = g.temperature_2m_max.getOrNull(i) ?: return@mapIndexedNotNull null
        Tempo(data, min.roundToInt(), max.roundToInt(), g.precipitation_probability_max.getOrNull(i) ?: 0, g.weather_code.getOrNull(i) ?: -1)
    })
}

/**
 * Open-Meteo, gratuito e senza chiave, come in App Turni. Esce solo il nome della città cercata e poi le sue
 * coordinate: niente GPS. Da chiamare fuori dal thread principale.
 */
object Meteo {
    fun cerca(nome: String): List<Luogo> =
        leggiLuoghi(scarica("https://geocoding-api.open-meteo.com/v1/search?count=5&language=it&format=json&name=" + URLEncoder.encode(nome.trim(), "UTF-8")))

    fun leggi(luogo: Luogo): Previsioni = leggiPrevisioni(
        scarica(
            "https://api.open-meteo.com/v1/forecast?latitude=%.3f&longitude=%.3f".format(Locale.US, luogo.lat, luogo.lon) +
                "&daily=weather_code,temperature_2m_max,temperature_2m_min,precipitation_probability_max&forecast_days=7&timezone=auto",
        ),
        System.currentTimeMillis(),
    )

    private fun scarica(indirizzo: String): String {
        val c = URL(indirizzo).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 10_000
        return try { c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
    }
}
