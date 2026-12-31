# Scheda del Play Store di ATELIER

## Testi

**Nome** (max 30): `ATELIER – guardaroba`

**Descrizione breve** (max 80): `Fotografa i tuoi capi e trova ogni giorno un look adatto al meteo.`

**Descrizione completa**:

> ATELIER è il tuo guardaroba in tasca.
>
> • Fotografa un capo: lo sfondo viene tolto sul telefono.
> • Ogni giorno un look adatto al meteo e all'occasione.
> • Look salvati, Studio per comporli, calendario e analisi.
> • Widget, e backup in un file.
>
> Senza account e senza pubblicità: le foto restano sul telefono.

**Categoria**: Lifestyle. **Contatto**: l'email dello sviluppatore, che diventa pubblica.

**Informativa privacy**: `https://github.com/smonkey51-maker/Atelier/blob/main/app-android/play-store/privacy.md`

## Grafiche

`icona-512.png`, `grafica-1024x500.png` e `1-home.png`, `2-guardaroba.png`, `3-look.png`, `4-calendario.png` (guardaroba di esempio).

## Contenuti dell'app (moduli di Play Console)

| Modulo | Risposta |
|---|---|
| Accesso alle app | Nessun account richiesto |
| Annunci | No |
| Classificazione contenuti | «No» a violenza, sesso, linguaggio, droghe, gioco d'azzardo, contenuti tra utenti, acquisti |
| Pubblico di destinazione | Dai 18 anni |

## Sicurezza dei dati, con ML Kit

- Foto e video: **non raccolti** (ML Kit lavora sul telefono).
- Posizione: il GPS non è usato; si invia la città scritta dall'utente per il meteo. Dichiararla come posizione approssimativa, facoltativa, per la funzione dell'app, non conservata.
- Statistiche e diagnostica di ML Kit: l'app toglie il servizio che le spedisce (`TransportBackendDiscovery`), e il controllo di avvio lo verifica.
- Cifrati in transito: sì. Condivisi per pubblicità: no.

Prima di confermare, confronta con la [pagina di Google sui dati di ML Kit](https://developers.google.com/ml-kit/android-data-disclosure).
Lo scontorno (Subject Segmentation) per Google è ancora in beta.

## Pacchetto

Flusso «App Android nativa» → artefatto `Atelier-play` (AAB). La chiave del repository è pubblica: con Play App Signing fa solo
da chiave di caricamento, e la firma delle installazioni la genera Google. Sullo stesso telefono si può avere una sola delle due versioni.
