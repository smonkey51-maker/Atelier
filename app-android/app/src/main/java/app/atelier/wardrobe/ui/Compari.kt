package app.atelier.wardrobe.ui

import android.animation.ValueAnimator
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * Ingresso a cascata come in SELF: la scheda sale e si ingrandisce con una molla, una dopo l'altra. Scorrendo
 * avanti e indietro non si ripete, e con le animazioni di Android spente non si vede. Si legge solo in
 * graphicsLayer: niente ricomposizioni.
 */
@Composable
fun Modifier.compari(indice: Int): Modifier {
    val animato = remember { ValueAnimator.areAnimatorsEnabled() }
    var fatto by rememberSaveable { mutableStateOf(!animato) }
    val avanti = remember { Animatable(if (fatto) 1f else 0f) }
    LaunchedEffect(Unit) {
        if (!fatto) {
            fatto = true
            delay(minOf(indice * 60L, 300L))
        }
        avanti.animateTo(1f, spring(dampingRatio = 0.8f, stiffness = 180f))
    }
    return graphicsLayer {
        val v = avanti.value
        alpha = v.coerceIn(0f, 1f)
        translationY = (1f - v) * 40.dp.toPx()
        scaleX = 0.96f + 0.04f * v
        scaleY = scaleX
    }
}
