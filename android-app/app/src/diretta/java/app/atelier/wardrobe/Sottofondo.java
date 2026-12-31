package app.atelier.wardrobe;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.job.JobInfo;
import android.app.job.JobParameters;
import android.app.job.JobScheduler;
import android.app.job.JobService;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageInstaller;
import android.os.Build;
import org.json.JSONObject;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;

/**
 * Come in SELF: ogni ora, anche ad app chiusa, cerca la build nuova sul sito e la installa da sola.
 * Se Android non lo permette (prima di Android 12, o manca il consenso) avvisa una volta per build.
 */
public class Sottofondo extends JobService {
    private static final long OGNI = 3600_000L;

    static void pianifica(Context c) {
        JobScheduler lavori = c.getSystemService(JobScheduler.class);
        if (lavori.getPendingJob(1) != null) return;
        lavori.schedule(new JobInfo.Builder(1, new ComponentName(c, Sottofondo.class))
                .setPeriodic(OGNI)
                .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                .setPersisted(true)
                .build());
    }

    @Override
    public boolean onStartJob(JobParameters p) {
        new Thread(() -> {
            try {
                controlla();
            } catch (Exception ignorato) {
                // offline: si riprova al giro dopo
            }
            jobFinished(p, false);
        }).start();
        return true;
    }

    @Override
    public boolean onStopJob(JobParameters p) {
        return false;
    }

    private void controlla() throws Exception {
        JSONObject j = AggiornaActivity.leggiVersione();
        long nuova = j.getLong("build");
        if (nuova <= AggiornaActivity.installata(this)) return;
        SharedPreferences memoria = getSharedPreferences("aggiornamenti", MODE_PRIVATE);
        if (Build.VERSION.SDK_INT >= 31 && getPackageManager().canRequestPackageInstalls()
                && memoria.getLong("tentata", 0) < nuova) {
            // Installando l'app si chiude: non mentre la si sta usando.
            if (inPrimoPiano()) return;
            try {
                installa(this, scarica(this, j.optString("apk", "Atelier.apk")));
                memoria.edit().putLong("tentata", nuova).apply();
                return;
            } catch (IOException ignorato) {
                // si ripiega sull'avviso
            }
        }
        if (memoria.getLong("avvisata", 0) >= nuova) return;
        avvisa(this, 73, "Nuova versione di ATELIER", "Build " + nuova + " disponibile: tocca per aggiornare.",
                new Intent(this, AggiornaActivity.class));
        memoria.edit().putLong("avvisata", nuova).apply();
    }

    static File scarica(Context c, String nome) throws IOException {
        File cartella = new File(c.getCacheDir(), "aggiornamenti");
        cartella.mkdirs();
        File file = new File(cartella, "Atelier.apk");
        HttpURLConnection rete = (HttpURLConnection) new URL(AggiornaActivity.SITO + nome).openConnection();
        rete.setConnectTimeout(10000);
        rete.setReadTimeout(30000);
        try (InputStream in = rete.getInputStream(); OutputStream out = new FileOutputStream(file)) {
            AggiornaActivity.copia(in, out);
        } finally {
            rete.disconnect();
        }
        return file;
    }

    /** Consegna l'APK all'installatore di Android: così l'app risulta installata da sé stessa. */
    static void installa(Context c, File apk) throws IOException {
        PackageInstaller installatore = c.getPackageManager().getPackageInstaller();
        PackageInstaller.SessionParams parametri =
                new PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL);
        parametri.setAppPackageName(c.getPackageName());
        if (Build.VERSION.SDK_INT >= 31) {
            parametri.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED);
        }
        int id = installatore.createSession(parametri);
        try (PackageInstaller.Session sessione = installatore.openSession(id)) {
            try (InputStream in = new FileInputStream(apk);
                 OutputStream out = sessione.openWrite("aggiornamento.apk", 0, apk.length())) {
                AggiornaActivity.copia(in, out);
                sessione.fsync(out);
            }
            int opzioni = PendingIntent.FLAG_UPDATE_CURRENT
                    | (Build.VERSION.SDK_INT >= 31 ? PendingIntent.FLAG_MUTABLE : 0);
            sessione.commit(PendingIntent.getBroadcast(c, id, new Intent(c, Esito.class), opzioni).getIntentSender());
        } catch (IOException e) {
            installatore.abandonSession(id);
            throw e;
        }
    }

    static boolean inPrimoPiano() {
        ActivityManager.RunningAppProcessInfo stato = new ActivityManager.RunningAppProcessInfo();
        ActivityManager.getMyMemoryState(stato);
        return stato.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND;
    }

    static void avvisa(Context c, int id, String titolo, String testo, Intent apri) {
        NotificationManager gestore = c.getSystemService(NotificationManager.class);
        if (!gestore.areNotificationsEnabled()) return;
        gestore.createNotificationChannel(new NotificationChannel(
                "aggiornamenti", "Aggiornamenti dell’app", NotificationManager.IMPORTANCE_DEFAULT));
        PendingIntent tocco = PendingIntent.getActivity(c, id, apri,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        gestore.notify(id, new Notification.Builder(c, "aggiornamenti")
                .setSmallIcon(android.R.drawable.stat_sys_download_done)
                .setContentTitle(titolo).setContentText(testo)
                .setContentIntent(tocco).setAutoCancel(true).build());
    }
}
