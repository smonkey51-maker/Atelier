package app.atelier.wardrobe.ui

import android.animation.ValueAnimator
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.atelier.wardrobe.Modellino
import app.atelier.wardrobe.R

private val VOCI = listOf(
    Voce("Home", R.drawable.ic_oggi), Voce("Guardaroba", R.drawable.ic_guardaroba), Voce("Look", R.drawable.ic_look),
    Voce("Analisi", R.drawable.ic_analisi), Voce("Calendario", R.drawable.ic_calendario),
)

@Composable
fun Atelier(m: Modellino = viewModel()) {
    val g = m.guardaroba.collectAsStateWithLifecycle().value
    if (g == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }
    var sezione by rememberSaveable { mutableIntStateOf(0) }
    // Pagina aperta sopra le sezioni: "capo:<id>", "nuovo", "look" o nessuna.
    var pagina by rememberSaveable { mutableStateOf<String?>(null) }
    var gesto by remember { mutableFloatStateOf(0f) }
    val memoria = rememberSaveableStateHolder()
    val importa = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { if (it != null) m.importa(it) }
    val apriZip = { importa.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) }
    val apri = { id: String -> pagina = "capo:$id" }
    val animato = ValueAnimator.areAnimatorsEnabled()
    val moto = if (animato) tween<IntOffset>(240, easing = FastOutSlowInEasing) else snap()
    val sfuma = if (animato) tween<Float>(180) else snap()

    // Indietro predittivo: la pagina segue il dito e si chiude solo se il gesto viene completato.
    PredictiveBackHandler(pagina != null) { progresso ->
        try {
            progresso.collect { gesto = it.progress }
            pagina = null
        } finally {
            if (pagina != null) gesto = 0f
        }
    }
    PredictiveBackHandler(pagina == null && sezione != 0) { progresso ->
        progresso.collect { }
        sezione = 0
    }
    LaunchedEffect(pagina) { if (pagina != null) gesto = 0f }

    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        Column(Modifier.fillMaxSize()) {
            // La home è a tutto schermo; le altre sezioni hanno la testata con il nome.
            if (sezione != 0) Testata(apriZip)
            AnimatedContent(
                sezione, Modifier.weight(1f),
                transitionSpec = {
                    val verso = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(moto) { verso * it / 10 } + fadeIn(sfuma)) togetherWith fadeOut(if (animato) tween(80) else snap())
                },
                label = "sezione",
            ) { s ->
                memoria.SaveableStateProvider(s) {
                    when (s) {
                        0 -> Home(g, apriZip) { sezione = 1 }
                        1 -> GuardarobaSchermata(g, m, apri) { pagina = "nuovo" }
                        2 -> LookSchermata(g, m, apri) { pagina = "look" }
                        3 -> Analisi(g, apri)
                        else -> Calendario(g, m, apri) { pagina = "look" }
                    }
                }
            }
        }
        Barra(VOCI, sezione, Modifier.align(Alignment.BottomCenter)) { sezione = it }
        AnimatedContent(
            pagina, Modifier.fillMaxSize(),
            transitionSpec = { (slideInHorizontally(moto) { it / 4 } + fadeIn(sfuma)) togetherWith (slideOutHorizontally(moto) { it / 4 } + fadeOut(sfuma)) },
            label = "pagina",
        ) { p ->
            if (p != null) Box(
                Modifier.fillMaxSize().graphicsLayer {
                    scaleX = 1f - 0.08f * gesto
                    scaleY = 1f - 0.08f * gesto
                    translationX = 24.dp.toPx() * gesto
                    shape = RoundedCornerShape((32 * gesto).dp)
                    clip = gesto > 0f
                },
            ) {
                val chiudi = { pagina = null }
                when (p) {
                    "nuovo" -> NuovoCapo(m, chiudi)
                    "look" -> NuovoLook(g, m, chiudi)
                    else -> g.capi.find { "capo:${it.id}" == p }?.let { Scheda(it, m, chiudi) }
                }
            }
        }
    }
}
