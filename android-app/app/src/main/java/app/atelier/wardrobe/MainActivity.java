package app.atelier.wardrobe;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Toast;

import com.google.androidbrowserhelper.trusted.LauncherActivity;

/** Apre il sito come sempre; in più, al massimo ogni 12 ore, controlla in silenzio se c'è un'app nuova. */
public class MainActivity extends LauncherActivity {
    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        SharedPreferences p = getSharedPreferences("aggiornamenti", MODE_PRIVATE);
        long ora = System.currentTimeMillis();
        if (ora - p.getLong("controllo", 0) < 12L * 3600_000) return;
        p.edit().putLong("controllo", ora).apply();
        new Thread(() -> {
            try {
                long nuova = AggiornaActivity.leggiVersione().getLong("build");
                if (nuova > AggiornaActivity.installata(getApplicationContext())) {
                    runOnUiThread(() -> Toast.makeText(this,
                            "ATELIER: c'è un aggiornamento. Tieni premuta l'icona → Aggiorna app.", Toast.LENGTH_LONG).show());
                }
            } catch (Exception ignored) {
                // offline: niente da dire
            }
        }).start();
    }
}
