package app.atelier.wardrobe

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import android.os.Build
import android.widget.Toast
import java.net.HttpURLConnection
import java.net.URL

private const val RELEASE = "https://api.github.com/repos/smonkey51-maker/Atelier/releases/latest"

data class NuovaBuild(val numero: Int, val indirizzo: String)

/** Il numero sta nel tag `build-N`; l'APK si installa con il numero di versione 1000 + N. */
fun buildDaTag(tag: String): Int? = Regex("^build-(\\d+)$").find(tag)?.groupValues?.get(1)?.toIntOrNull()

/** La Release più recente, se è più nuova di quella installata. Senza rete non dice nulla. Va chiamata fuori dal thread principale. */
fun cercaAggiornamento(installata: Long): NuovaBuild? = runCatching { ultimaBuild(installata) }.getOrNull()

/** Come sopra, ma se non si riesce a controllare lo dice con un errore. */
fun ultimaBuild(installata: Long): NuovaBuild? {
    val c = URL(RELEASE).openConnection() as HttpURLConnection
    c.connectTimeout = 10_000
    c.readTimeout = 10_000
    val testo = c.inputStream.bufferedReader().use { it.readText() }
    val numero = Regex("\"tag_name\"\\s*:\\s*\"([^\"]+)\"").find(testo)?.groupValues?.get(1)?.let(::buildDaTag) ?: return null
    if (1000 + numero <= installata) return null
    return NuovaBuild(numero, "https://github.com/smonkey51-maker/Atelier/releases/download/build-$numero/Atelier-$numero.apk")
}

/** Scarica l'APK e lo passa all'installatore di Android. Va chiamata fuori dal thread principale.
 * Falso se in sottofondo l'app è stata riaperta nel frattempo: non si installa niente. */
fun installa(contesto: Context, nuova: NuovaBuild, sottofondo: Boolean = false): Boolean {
    val c = URL(nuova.indirizzo).openConnection() as HttpURLConnection
    c.connectTimeout = 15_000
    c.readTimeout = 60_000
    check(c.responseCode == 200) { "Download non riuscito" }
    val installatore = contesto.packageManager.packageInstaller
    val parametri = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
    // Da Android 12 l'aggiornamento di un'app installata da sé stessa può non chiedere conferma.
    if (Build.VERSION.SDK_INT >= 31) parametri.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
    val id = installatore.createSession(parametri)
    installatore.openSession(id).use { sessione ->
        c.inputStream.use { entrata ->
            sessione.openWrite("aggiornamento.apk", 0, -1).use { uscita ->
                entrata.copyTo(uscita)
                sessione.fsync(uscita)
            }
        }
        if (sottofondo && !AggiornaDaSola.ferma(contesto)) {
            sessione.abandon()
            return false
        }
        val esito = PendingIntent.getBroadcast(
            contesto, id, Intent(contesto, EsitoInstallazione::class.java).putExtra(AggiornaDaSola.SOTTOFONDO, sottofondo),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
        )
        sessione.commit(esito.intentSender)
    }
    return true
}

/** Android chiede conferma, oppure spiega perché non ha installato. */
class EsitoInstallazione : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (AggiornaDaSola.gestisce(context, intent)) return
        when (intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1)) {
            PackageInstaller.STATUS_PENDING_USER_ACTION -> {
                val conferma = if (Build.VERSION.SDK_INT >= 33) intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent::class.java)
                else @Suppress("DEPRECATION") intent.getParcelableExtra(Intent.EXTRA_INTENT)
                conferma?.let {
                    it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(it)
                }
            }
            PackageInstaller.STATUS_SUCCESS -> Unit
            else -> {
                Rifiuti.volte++
                Toast.makeText(context, intent.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE) ?: "Installazione non riuscita", Toast.LENGTH_LONG).show()
            }
        }
    }
}
