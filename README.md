# Atelier

App Android per il guardaroba personale, scritta in Kotlin e Jetpack Compose. Tutto il codice è in `app-android/`.

I capi e le foto restano sul telefono; dal menu Impostazioni si salva e si importa un backup.

## Installazione e aggiornamenti
L'APK è nell'ultima [Release](https://github.com/smonkey51-maker/Atelier/releases/latest). Dopo la prima installazione l'app si aggiorna da sola; in Impostazioni c'è anche «Cerca aggiornamenti».

## Modifiche
A ogni push `.github/workflows/app-nativa.yml` esegue prove, lint e build, apre l'APK su un emulatore e, su `main`, pubblica la Release `build-N`.
