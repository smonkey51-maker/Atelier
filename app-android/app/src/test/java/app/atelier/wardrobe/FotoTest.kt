package app.atelier.wardrobe

import android.graphics.Bitmap
import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.Modifier
import app.atelier.wardrobe.dati.Capo
import app.atelier.wardrobe.dati.Guardaroba
import app.atelier.wardrobe.ui.Analisi
import app.atelier.wardrobe.ui.Calendario
import app.atelier.wardrobe.ui.GuardarobaSchermata
import app.atelier.wardrobe.ui.LookSchermata
import app.atelier.wardrobe.ui.Tema
import app.atelier.wardrobe.ui.passerella
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Le foto delle schermate con dati inventati, per guardarle: ./gradlew :app:testDebugUnitTest -Pfoto=cartella */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "it-w411dp-h891dp-xhdpi", application = android.app.Application::class)
class FotoTest {
    @get:Rule val regola = createAndroidComposeRule<ComponentActivity>()
    private val cartella: String? = System.getProperty("foto")

    @Before fun soloSuRichiesta() = assumeTrue(cartella != null)

    private fun foto(nome: String, contenuto: @Composable () -> Unit) {
        regola.mainClock.autoAdvance = false
        regola.setContent(contenuto)
        regola.mainClock.advanceTimeBy(2_000)
        File(cartella!!).mkdirs()
        File(cartella, "$nome.png").outputStream().use { regola.onRoot().captureToImage().asAndroidBitmap().compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    @Composable private fun Pagina(c: @Composable () -> Unit) = Tema { Box(Modifier.passerella()) { Column { c() } } }

    private val vuoto = Guardaroba()
    private fun modellino() = Modellino(regola.activity.application)

    @Test fun guardaroba() = foto("1-guardaroba") { Pagina { GuardarobaSchermata(vuoto, modellino(), true, {}) {} } }
    @Test fun look() = foto("2-look") { Pagina { LookSchermata(vuoto, modellino(), {}, {}) {} } }
    @Test fun analisi() = foto("3-analisi") { Pagina { Analisi(vuoto, modellino()) {} } }
    @Test fun calendario() = foto("4-calendario") { Pagina { Calendario(vuoto, modellino(), {}) {} } }
}
