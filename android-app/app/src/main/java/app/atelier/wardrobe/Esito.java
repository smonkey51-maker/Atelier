package app.atelier.wardrobe;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageInstaller;
import android.os.Build;
import android.widget.Toast;

/** Riceve l'esito dell'installazione: chiede la conferma quando serve, o avvisa dell'errore. */
public class Esito extends BroadcastReceiver {
    @Override
    @SuppressWarnings("deprecation")
    public void onReceive(Context c, Intent intent) {
        int stato = intent.getIntExtra(PackageInstaller.EXTRA_STATUS, -1);
        if (stato == PackageInstaller.STATUS_PENDING_USER_ACTION) {
            Intent conferma = Build.VERSION.SDK_INT >= 33
                    ? intent.getParcelableExtra(Intent.EXTRA_INTENT, Intent.class)
                    : (Intent) intent.getParcelableExtra(Intent.EXTRA_INTENT);
            if (conferma == null) return;
            conferma.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            // Da chiusa l'app non può aprire finestre.
            if (Sottofondo.inPrimoPiano()) c.startActivity(conferma);
            else Sottofondo.avvisa(c, 72, "Aggiornamento di ATELIER pronto", "Tocca per confermare l’installazione.", conferma);
        } else if (stato != PackageInstaller.STATUS_SUCCESS) {
            Toast.makeText(c, "Aggiornamento non riuscito", Toast.LENGTH_LONG).show();
        }
    }
}
