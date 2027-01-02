package app.atelier.wardrobe.ui

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.CompositionLocalProvider
import android.animation.ValueAnimator
import java.time.LocalDate
import kotlinx.coroutines.delay
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.draw.clip
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.foundation.shape.CircleShape
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.ui.platform.LocalContext
import app.atelier.wardrobe.installa
import app.atelier.wardrobe.cercaAggiornamento
import app.atelier.wardrobe.NuovaBuild
import app.atelier.wardrobe.PropostaAggiornamento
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
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import app.atelier.wardrobe.Modellino
import app.atelier.wardrobe.R

private val VOCI = listOf(
    Voce("Home", R.drawable.ic_oggi), Voce("Guardaroba", R.drawable.ic_guardaroba), Voce("Calendario", R.drawable.ic_calendario),
)

/** Sezioni: 0 Home, 1 Capi, 2 Look, 3 Analisi, 4 Calendario. Le tre in mezzo stanno sotto Guardaroba. */
private val DENTRO = listOf("Capi", "Look", "Analisi")

@Composable
fun Atelier(scorciatoia: String? = null, consumata: () -> Unit = {}, m: Modellino = viewModel()) {
    val g = m.guardaroba.collectAsStateWithLifecycle().value
    val contesto = LocalContext.current
    // A ogni apertura cerca una build nuova e la propone.
    var nuova by remember { mutableStateOf<NuovaBuild?>(null) }
    LaunchedEffect(Unit) {
        nuova = withContext(Dispatchers.IO) {
            cercaAggiornamento(contesto.packageManager.getPackageInfo(contesto.packageName, 0).longVersionCode)
        }
    }
    nuova?.let { n -> PropostaAggiornamento(n.numero.toLong(), { nuova = null }) { installa(it, n) } }
    if (g == null) {
        Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background))
        return
    }
    var sezione by rememberSaveable { mutableIntStateOf(0) }
    var ultima by rememberSaveable { mutableIntStateOf(1) }
    if (sezione in 1..3) ultima = sezione
    // Pagina aperta sopra le sezioni: "capo:<id>", "nuovo", "look" (Studio), "look:<id>" o nessuna.
    var pagina by rememberSaveable { mutableStateOf<String?>(null) }
    var gesto by remember { mutableFloatStateOf(0f) }
    val memoria = rememberSaveableStateHolder()
    val importa = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { if (it != null) m.importa(it) }
    val apriZip = { importa.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream")) }
    val salva = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { if (it != null) m.esporta(it) }
    val salvaBackup = { salva.launch("atelier-backup-${LocalDate.now()}.zip") }
    val apri = { id: String -> pagina = "capo:$id" }
    var vaiAOggi by rememberSaveable { mutableStateOf(false) }
    // Scorciatoie dell'icona.
    LaunchedEffect(scorciatoia) {
        when (scorciatoia) {
            "nuovo" -> { sezione = 1; pagina = "nuovo" }
            "look" -> { sezione = 2; pagina = null }
            "oggi" -> { sezione = 0; pagina = null; vaiAOggi = true }
        }
        if (scorciatoia != null) consumata()
    }
    // Tornando nell'app il giorno o il tempo possono essere cambiati.
    LifecycleResumeEffect(Unit) {
        m.aggiornaMeteo()
        onPauseOrDispose { }
    }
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

    // Con una pagina aperta sopra, quello che c'è sotto non si legge con TalkBack.
    val coperta = if (pagina != null) Modifier.clearAndSetSemantics { } else Modifier
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        // Si cambia sezione in dissolvenza. La testata fa parte di ogni sezione, così la copertina
        // non viene schiacciata mentre sparisce.
        AnimatedContent(
            sezione, Modifier.fillMaxSize().then(coperta),
            transitionSpec = {
                (fadeIn(sfuma) togetherWith fadeOut(sfuma)) using null
            },
            label = "sezione",
        ) { s ->
            memoria.SaveableStateProvider(s) {
                if (s == 0) Home(g, m, apri, apriZip, salvaBackup, vaiAOggi) { vaiAOggi = false }
                else CompositionLocalProvider(
                    LocalProfilo provides { MenuProfilo(apriZip, salvaBackup) },
                    LocalSezioni provides if (s in 1..3) {
                        { modifier -> Unite(DENTRO, s - 1, modifier) { sezione = it + 1 } }
                    } else null,
                ) {
                  Column(Modifier.fillMaxSize().statusBarsPadding()) {
                    when (s) {
                        1 -> GuardarobaSchermata(g, m, pagina == null, apri) { pagina = "nuovo" }
                        2 -> LookSchermata(g, m, apri, { pagina = "look" }) { pagina = "look:$it" }
                        3 -> Analisi(g, m, apri)
                        else -> Calendario(g, m, apri) { pagina = "look" }
                    }
                  }
                }
            }
        }
        val voce = when (sezione) { 0 -> 0; 4 -> 2; else -> 1 }
        Barra(VOCI, voce, coperta.align(Alignment.BottomCenter)) { sezione = when (it) { 0 -> 0; 2 -> 4; else -> ultima } }
        AnimatedContent(
            pagina, Modifier.fillMaxSize(),
            transitionSpec = { ((slideInHorizontally(moto) { it / 4 } + fadeIn(sfuma)) togetherWith (slideOutHorizontally(moto) { it / 4 } + fadeOut(sfuma))) using null },
            label = "pagina",
        ) { p ->
            if (p != null) Box(
                // La pagina ferma i tocchi: nei punti vuoti arrivavano ai capi della sezione sotto.
                Modifier.fillMaxSize().pointerInput(Unit) { detectTapGestures { } }.graphicsLayer {
                    scaleX = 1f - 0.08f * gesto
                    scaleY = 1f - 0.08f * gesto
                    translationX = 24.dp.toPx() * gesto
                    shape = RoundedCornerShape((32 * gesto).dp)
                    clip = gesto > 0f
                },
            ) {
                val chiudi = { pagina = null }
                when (p) {
                    "nuovo" -> NuovoCapo(m, onChiudi = chiudi)
                    "look" -> Studio(g, null, m, chiudi)
                    else -> if (p.startsWith("look:")) g.look.find { "look:${it.id}" == p }?.let { Studio(g, it, m, chiudi) } else g.capi.find { "capo:${it.id}" == p }?.let { Scheda(it, m, chiudi) }
                }
            }
        }
        // Sopra tutto, per qualche secondo: l'ultima azione e il tasto per annullarla.
        val azione = m.annullabile.collectAsStateWithLifecycle().value
        LaunchedEffect(azione) {
            if (azione != null) {
                delay(7000)
                m.dimentica(azione)
            }
        }
        if (azione != null) Row(
            Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(start = 16.dp, end = 16.dp, bottom = SottoBarra)
                .fillMaxWidth().clip(CircleShape).background(Crema).padding(start = 20.dp, end = 6.dp)
                .semantics { liveRegion = LiveRegionMode.Polite },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(azione.testo, Modifier.weight(1f), color = Inchiostro, fontSize = 14.sp)
            TextButton(m::annulla, Modifier.heightIn(min = 48.dp)) { Text("Annulla", color = Inchiostro, fontWeight = FontWeight.Bold) }
        }
    }
}
