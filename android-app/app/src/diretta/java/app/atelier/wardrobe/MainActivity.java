package app.atelier.wardrobe;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import com.google.androidbrowserhelper.trusted.LauncherActivity;

/**
 * Apre il sito come sempre. Al primo avvio chiede, una finestra per volta, quello che serve per
 * aggiornarsi da sola in background; poi pensa a tutto [Sottofondo].
 */
public class MainActivity extends LauncherActivity {
    private boolean inAttesa;

    @Override
    protected void onCreate(Bundle b) {
        inAttesa = false;
        super.onCreate(b);
        Sottofondo.pianifica(this);
    }

    @Override
    protected boolean shouldLaunchImmediately() {
        inAttesa = daChiedere() != null;
        return !inAttesa;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!inAttesa || isFinishing()) return;
        String cosa = daChiedere();
        if (cosa == null) {
            inAttesa = false;
            launchTwa();
            return;
        }
        getSharedPreferences("aggiornamenti", MODE_PRIVATE).edit().putBoolean(cosa, true).apply();
        try {
            chiedi(cosa);
        } catch (ActivityNotFoundException e) {
            // Il telefono non ha quella schermata: si passa oltre.
            onResume();
        }
    }

    /** La prossima richiesta mai fatta, o null se non ce ne sono. */
    private String daChiedere() {
        SharedPreferences p = getSharedPreferences("aggiornamenti", MODE_PRIVATE);
        if (Build.VERSION.SDK_INT >= 33 && !p.getBoolean("notifiche", false)
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) return "notifiche";
        if (!p.getBoolean("installare", false) && !getPackageManager().canRequestPackageInstalls()) return "installare";
        if (!p.getBoolean("batteria", false)
                && !getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName())) return "batteria";
        return null;
    }

    @SuppressLint({"BatteryLife", "NewApi"})
    private void chiedi(String cosa) {
        Uri pacchetto = Uri.parse("package:" + getPackageName());
        if (cosa.equals("notifiche")) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS}, 71);
        } else if (cosa.equals("installare")) {
            startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, pacchetto));
        } else {
            startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, pacchetto));
        }
    }
}
