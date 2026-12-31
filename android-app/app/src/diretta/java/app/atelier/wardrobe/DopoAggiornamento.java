package app.atelier.wardrobe;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Dopo l'installazione Android chiude l'app: questa notifica dice che è fatta e la riapre. */
public class DopoAggiornamento extends BroadcastReceiver {
    @Override
    public void onReceive(Context c, Intent intent) {
        if (!Intent.ACTION_MY_PACKAGE_REPLACED.equals(intent.getAction())) return;
        Sottofondo.pianifica(c);
        Intent apri = c.getPackageManager().getLaunchIntentForPackage(c.getPackageName());
        if (apri == null) return;
        Sottofondo.avvisa(c, 77, "ATELIER è aggiornata",
                "Build " + AggiornaActivity.installata(c) + " installata. Tocca per aprire.", apri);
    }
}
