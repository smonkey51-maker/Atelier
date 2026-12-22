package app.atelier.wardrobe

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun memoria(c: Context) = c.getSharedPreferences("auto_aggiornamento", Context.MODE_PRIVATE)

/**
 * Appena c'è una build nuova la scarica e la installa da sola, dicendolo. Ci prova da sé una volta
 * per build: se l'installazione viene annullata, poi propone il tasto invece di insistere.
 * `installa` scarica e consegna l'APK ad Android; gira fuori dal thread principale.
 */
@Composable
fun AggiornamentoAutomatico(build: Long, installa: (Context) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var consentito by remember { mutableStateOf(context.packageManager.canRequestPackageInstalls()) }
    var inCorso by remember { mutableStateOf(false) }
    var errore by remember { mutableStateOf<String?>(null) }
    var chiuso by remember(build) { mutableStateOf(false) }
    // Si torna dalle Impostazioni di Android con il permesso appena dato.
    LifecycleResumeEffect(Unit) {
        consentito = context.packageManager.canRequestPackageInstalls()
        onPauseOrDispose { }
    }

    fun avvia() {
        if (inCorso) return
        inCorso = true
        errore = null
        chiuso = false
        scope.launch {
            withContext(Dispatchers.IO) { runCatching { installa(context.applicationContext) } }
                .onSuccess { memoria(context).edit().putLong("tentata", build).apply() }
                .onFailure { errore = it.message ?: "Aggiornamento non riuscito"; inCorso = false }
        }
    }

    LaunchedEffect(build, consentito) {
        if (consentito && memoria(context).getLong("tentata", 0) < build) avvia()
    }

    if (chiuso) return
    AlertDialog(
        onDismissRequest = { if (!inCorso) chiuso = true },
        title = { Text(if (inCorso) "Sto aggiornando Atelier" else "Nuova versione di Atelier") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    when {
                        inCorso -> "Scarico e installo la build $build. L’app si chiuderà da sola: la riapri dalla notifica o dall’icona."
                        errore != null -> "$errore"
                        !consentito -> "Per aggiornarsi da sola, Atelier ha bisogno del permesso di installare app. Si dà una volta sola."
                        else -> "La build $build è pronta da installare."
                    },
                )
                if (inCorso) LinearProgressIndicator(Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            if (!inCorso) TextButton({
                if (consentito) avvia()
                else context.startActivity(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))
            }) { Text(if (consentito) "Aggiorna ora" else "Consenti") }
        },
        dismissButton = { TextButton({ chiuso = true }) { Text(if (inCorso) "Nascondi" else "Più tardi") } },
    )
}

/** Dopo l'installazione Android chiude l'app: questa notifica dice che è fatta e la riapre. */
class DopoAggiornamento : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED || Build.VERSION.SDK_INT < 26) return
        if (Build.VERSION.SDK_INT >= 33 && context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return
        val apri = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        val versione = context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
        val gestore = context.getSystemService(NotificationManager::class.java)
        gestore.createNotificationChannel(NotificationChannel("aggiornata", "App aggiornata", NotificationManager.IMPORTANCE_DEFAULT))
        gestore.notify(
            77,
            Notification.Builder(context, "aggiornata").setSmallIcon(R.drawable.ic_guardaroba)
                .setContentTitle("Atelier è aggiornata").setContentText("Versione $versione installata. Tocca per aprire.")
                .setContentIntent(PendingIntent.getActivity(context, 77, apri, PendingIntent.FLAG_IMMUTABLE))
                .setAutoCancel(true).build(),
        )
    }
}
