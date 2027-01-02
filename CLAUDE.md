# Atelier

App Android nativa in `app-android/` (Kotlin, Jetpack Compose). È l'unica Atelier: non esistono più versioni web o APK che aprono un sito, e non vanno ricreate.

- Si risponde in italiano; anche i nomi nel codice sono in italiano.
- Il repository è pubblico: niente foto o dati personali.
- Quando le modifiche sono finite e le prove passano, si uniscono in `main` e si pubblica la release senza chiedere (scelta del proprietario).
- Ogni app deve potersi aggiornare da sola: all'apertura cerca la build nuova nelle Release e la propone con la finestra «C’è una versione nuova»; con «Aggiorna» resta solo la barra, la scarica e la installa. In più si aggiorna da sola in sottofondo: ogni ora un lavoro di Android (`AggiornaDaSola.kt`) cerca la build nuova, avvisa con una notifica Android («aggiornamento pronto», `AvvisoVersione.kt`) e la installa senza conferme, se l'app è ferma da mezz'ora; non nelle varianti per il Play Store (vale anche per le app future).
