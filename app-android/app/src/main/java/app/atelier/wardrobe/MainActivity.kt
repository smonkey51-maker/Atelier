package app.atelier.wardrobe

import android.Manifest
import android.content.Intent
import android.os.Build
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.atelier.wardrobe.ui.Atelier
import app.atelier.wardrobe.ui.Tema

class MainActivity : ComponentActivity() {
    private var scorciatoia by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        // L'app è sempre scura, come il sito: icone di sistema chiare.
        enableEdgeToEdge(SystemBarStyle.dark(Color.TRANSPARENT), SystemBarStyle.dark(Color.TRANSPARENT))
        super.onCreate(savedInstanceState)
        // Serve per dire che l'app si è aggiornata.
        if (savedInstanceState == null && Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        if (savedInstanceState == null) scorciatoia = intent?.getStringExtra("apri")
        setContent { Tema { Atelier(scorciatoia, { scorciatoia = null }) } }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        scorciatoia = intent.getStringExtra("apri")
    }
}
