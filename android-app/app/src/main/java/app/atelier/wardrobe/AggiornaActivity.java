package app.atelier.wardrobe;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageInfo;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.core.content.FileProvider;

import org.json.JSONObject;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/** Schermata nativa per aggiornare l'app: confronta la build installata con quella sul sito, scarica e installa. */
public class AggiornaActivity extends Activity {
    static final String SITO = "https://atelier-personal-wardrobe.vercel.app/app/";

    private TextView stato;
    private Button azione;
    private long ultimaBuild = -1;
    private String nomeApk;
    private File scaricato;

    static long installata(android.content.Context c) {
        try {
            PackageInfo p = c.getPackageManager().getPackageInfo(c.getPackageName(), 0);
            return Build.VERSION.SDK_INT >= 28 ? p.getLongVersionCode() : p.versionCode;
        } catch (Exception e) {
            return 0;
        }
    }

    /** Copia un flusso in un altro (readAllBytes/transferTo richiedono Android 13). */
    static void copia(InputStream in, OutputStream out) throws java.io.IOException {
        byte[] blocco = new byte[16384];
        int n;
        while ((n = in.read(blocco)) > 0) out.write(blocco, 0, n);
    }

    /** Legge version.json: {"build":14,"apk":"Atelier-14.apk"}. Da chiamare fuori dal thread principale. */
    static JSONObject leggiVersione() throws Exception {
        HttpURLConnection c = (HttpURLConnection) new URL(SITO + "version.json?t=" + System.currentTimeMillis()).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        try (InputStream in = c.getInputStream()) {
            java.io.ByteArrayOutputStream buf = new java.io.ByteArrayOutputStream();
            copia(in, buf);
            return new JSONObject(buf.toString("UTF-8"));
        } finally {
            c.disconnect();
        }
    }

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        int crema = Color.parseColor("#F9F6F3");
        int nero = Color.parseColor("#191A17");
        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        col.setGravity(Gravity.CENTER_VERTICAL);
        col.setBackgroundColor(nero);
        int m = (int) (28 * getResources().getDisplayMetrics().density);
        col.setPadding(m, m, m, m);

        TextView logo = new TextView(this);
        logo.setText("ATELIER");
        logo.setTextColor(crema);
        logo.setTextSize(30);
        logo.setLetterSpacing(0.3f);
        logo.setTypeface(Typeface.SERIF);
        col.addView(logo);

        stato = new TextView(this);
        stato.setTextColor(Color.parseColor("#B9B5AE"));
        stato.setTextSize(16);
        stato.setPadding(0, m / 2, 0, m);
        col.addView(stato);

        azione = new Button(this);
        azione.setAllCaps(false);
        azione.setTextColor(nero);
        azione.setBackgroundColor(crema);
        azione.setOnClickListener(v -> {
            v.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK);
            if (scaricato != null) installa(); else scarica();
        });
        col.addView(azione, new LinearLayout.LayoutParams(-1, (int) (56 * getResources().getDisplayMetrics().density)));
        setContentView(col);
        controlla();
    }

    private void controlla() {
        stato.setText("Controllo gli aggiornamenti…");
        azione.setVisibility(View.GONE);
        new Thread(() -> {
            try {
                JSONObject j = leggiVersione();
                ultimaBuild = j.getLong("build");
                nomeApk = j.optString("apk", "Atelier.apk");
                long mia = installata(this);
                runOnUiThread(() -> {
                    if (ultimaBuild > mia) {
                        stato.setText("Disponibile la build " + ultimaBuild + " (hai la " + mia + ").");
                        azione.setText("Scarica e installa");
                        azione.setVisibility(View.VISIBLE);
                    } else {
                        stato.setText("Sei aggiornato: build " + mia + ".\nIl contenuto dell'app si aggiorna da solo.");
                    }
                });
            } catch (Exception e) {
                runOnUiThread(() -> {
                    stato.setText("Non riesco a controllare: verifica la connessione.");
                    azione.setText("Riprova");
                    azione.setVisibility(View.VISIBLE);
                    azione.setOnClickListener(v -> controlla());
                });
            }
        }).start();
    }

    private void scarica() {
        if (Build.VERSION.SDK_INT >= 26 && !getPackageManager().canRequestPackageInstalls()) {
            stato.setText("Consenti a ATELIER di installare app, poi torna qui.");
            startActivity(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:" + getPackageName())));
            return;
        }
        azione.setEnabled(false);
        stato.setText("Scarico…");
        new Thread(() -> {
            try {
                File dir = new File(getCacheDir(), "aggiornamenti");
                dir.mkdirs();
                File f = new File(dir, "Atelier.apk");
                HttpURLConnection c = (HttpURLConnection) new URL(SITO + nomeApk).openConnection();
                c.setConnectTimeout(10000);
                c.setReadTimeout(30000);
                try (InputStream in = c.getInputStream(); OutputStream out = new FileOutputStream(f)) {
                    copia(in, out);
                } finally {
                    c.disconnect();
                }
                scaricato = f;
                runOnUiThread(this::installa);
            } catch (Exception e) {
                runOnUiThread(() -> {
                    stato.setText("Download non riuscito. Riprova.");
                    azione.setEnabled(true);
                });
            }
        }).start();
    }

    private void installa() {
        Uri uri = FileProvider.getUriForFile(this, getPackageName() + ".aggiornamenti", scaricato);
        Intent i = new Intent(Intent.ACTION_VIEW).setDataAndType(uri, "application/vnd.android.package-archive")
                .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_ACTIVITY_NEW_TASK);
        stato.setText("Conferma l'installazione.");
        azione.setEnabled(true);
        azione.setText("Installa");
        startActivity(i);
    }
}
