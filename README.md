# Atelier

App Android per il guardaroba personale, scritta in Kotlin e Jetpack Compose. Tutto il codice è in `app-android/`.

I capi e le foto restano sul telefono; dal menu Impostazioni si salva e si importa un backup.

## Installazione e aggiornamenti
L'APK è nell'ultima [Release](https://github.com/smonkey51-maker/Atelier/releases/latest). Dopo la prima installazione l'app cerca la build nuova a ogni apertura e la propone; in Impostazioni c'è anche «Aggiornamenti». Ogni sei ore il controllo gira anche ad app chiusa: se l'app è ferma da mezz'ora e può installare app, la versione nuova si installa da sola.

## Modifiche
A ogni push `.github/workflows/app-nativa.yml` esegue prove, lint e build, apre l'APK su un emulatore e, su `main`, pubblica la Release `build-N`.
