package app.atelier.wardrobe

import android.app.Activity
import android.content.Context
import androidx.compose.runtime.Composable

/** Sul Play Store gli aggiornamenti li fa lo store: qui restano solo i nomi che il resto dell'app chiama. */
const val AGGIORNA_DA_SE = false

data class NuovaBuild(val numero: Int, val indirizzo: String)

fun cercaAggiornamento(installata: Long): NuovaBuild? = null

fun ultimaBuild(installata: Long): NuovaBuild? = null

fun installa(contesto: Context, nuova: NuovaBuild) = Unit

@Composable
fun AggiornamentoAutomatico(build: Long, installa: (Context) -> Unit) = Unit

object Sottofondo {
    fun pianifica(ctx: Context) = Unit
    fun chiedi(activity: Activity) = Unit
}
