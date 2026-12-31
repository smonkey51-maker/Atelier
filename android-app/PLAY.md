# ATELIER sul Play Store

La build `play` apre il sito senza aggiornamento da sé e senza i permessi che servivano a quello. L'APK del sito resta com'è.

GitHub → Actions → «Pacchetto per Play» → Run workflow (il tasto compare quando il file è sul ramo predefinito).

## Prima di caricarla

- **Spese OpenAI.** Chiunque installi l'app e acceda con Google usa il credito OpenAI del proprietario. Su Vercel impostare `ALLOWED_EMAILS` con gli indirizzi ammessi (i tester), prima di distribuirla.
- **Accesso al calendario.** La lettura degli eventi è un ambito sensibile: per un pubblico aperto Google chiede la verifica della schermata di consenso.
- **Barra dell'indirizzo.** Play firma l'app con una sua chiave: dopo il primo caricamento aggiungere la sua impronta SHA-256 (Play Console → Integrità dell'app) in `assetlinks.json`, accanto a quella che c'è.
- Il nome `app.atelier.wardrobe` dopo il primo caricamento non si cambia più, e sullo stesso telefono si può avere una sola delle due versioni.
- Chi esamina l'app deve poter entrare: serve un account di prova ammesso.
- Servono un'informativa privacy pubblica e il modulo Sicurezza dei dati (foto e schede dei capi vanno a Google Drive e, per l'analisi, a OpenAI).
