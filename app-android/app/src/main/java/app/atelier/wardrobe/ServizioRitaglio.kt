package app.atelier.wardrobe

import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.Process
import app.atelier.wardrobe.dati.Scontorno
import com.google.mlkit.common.MlKit
import java.io.File
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

enum class Esito { RIUSCITO, NON_DISTINTO, NON_PRONTO, ERRORE, CADUTO }

private const val PREPARA = 1
private const val RITAGLIA = 2

/**
 * ML Kit lavora in un processo a parte: su alcuni dispositivi un suo errore interno chiude il processo,
 * e così non chiude l'app.
 */
class ServizioRitaglio : Service() {
    private val ambito = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val scontorno by lazy { Scontorno(this) }

    override fun onCreate() {
        super.onCreate()
        Thread.setDefaultUncaughtExceptionHandler { _, _ -> Process.killProcess(Process.myPid()) }
        // I provider delle librerie partono solo nel processo principale.
        MlKit.initialize(this)
    }

    private val ricevitore = Messenger(Handler(Looper.getMainLooper()) { m ->
        val risposta = m.replyTo
        val numero = m.arg1
        val cosa = m.what
        val foto = m.data.getString("foto")
        val ritaglio = m.data.getString("ritaglio")
        ambito.launch {
            val esito = try {
                when {
                    cosa == PREPARA -> if (scontorno.pronto()) Esito.RIUSCITO else Esito.NON_PRONTO
                    scontorno.ritaglia(File(foto!!), File(ritaglio!!)) -> Esito.RIUSCITO
                    else -> Esito.NON_DISTINTO
                }
            } catch (_: Exception) {
                if (cosa == PREPARA) Esito.NON_PRONTO else Esito.ERRORE
            }
            runCatching { risposta.send(Message.obtain(null, cosa, numero, esito.ordinal)) }
        }
        true
    })

    override fun onBind(intent: Intent?): IBinder = ricevitore.binder

    override fun onDestroy() {
        ambito.cancel()
        super.onDestroy()
    }
}

/** La parte dell'app che parla con [ServizioRitaglio]. Una richiesta alla volta. */
class Ritagliatore(private val contesto: Context) {
    private var attesa: CompletableDeferred<Esito>? = null
    private var numero = 0
    private val collegato = CompletableDeferred<Messenger?>()
    private var caduto = false
    private val risposte = Messenger(Handler(Looper.getMainLooper()) { m ->
        if (m.arg1 == numero) attesa?.complete(Esito.entries[m.arg2])
        true
    })
    private val filo = object : ServiceConnection {
        override fun onServiceConnected(nome: ComponentName, binder: IBinder) {
            collegato.complete(Messenger(binder))
        }

        override fun onServiceDisconnected(nome: ComponentName) {
            caduto = true
            attesa?.complete(Esito.CADUTO)
        }
    }

    init {
        if (!contesto.bindService(Intent(contesto, ServizioRitaglio::class.java), filo, Context.BIND_AUTO_CREATE)) collegato.complete(null)
    }

    private suspend fun chiedi(cosa: Int, limite: Long, dati: Bundle = Bundle.EMPTY): Esito = withContext(Dispatchers.Main) {
        val servizio = withTimeoutOrNull(15_000) { collegato.await() } ?: return@withContext Esito.NON_PRONTO
        if (caduto) return@withContext Esito.CADUTO
        val risposta = CompletableDeferred<Esito>()
        attesa = risposta
        numero++
        val inviato = runCatching { servizio.send(Message.obtain(null, cosa, numero, 0).apply { data = dati; replyTo = risposte }) }.isSuccess
        if (!inviato) return@withContext Esito.CADUTO
        withTimeoutOrNull(limite) { risposta.await() } ?: if (cosa == PREPARA) Esito.NON_PRONTO else Esito.ERRORE
    }

    suspend fun prepara(): Esito = chiedi(PREPARA, 200_000)

    suspend fun ritaglia(foto: File, ritaglio: File): Esito = chiedi(RITAGLIA, 60_000, Bundle().apply { putString("foto", foto.path); putString("ritaglio", ritaglio.path) })

    fun chiudi() = contesto.unbindService(filo)
}
