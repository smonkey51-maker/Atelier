# Scheda del Play Store di ATELIER

## Testi

**Nome** (max 30): `ATELIER – guardaroba`

**Descrizione breve** (max 80): `Fotografa i tuoi capi e trova ogni giorno un look per meteo e impegni.`

**Descrizione completa**:

> ATELIER è il tuo guardaroba in tasca.
>
> • Fotografa un capo: lo sfondo uniforme viene tolto e il colore riconosciuto sul telefono. Il tipo lo scegli con un tocco.
> • Ogni giorno un look adatto al meteo e agli impegni.
> • Look salvati, calendario della settimana, lavatrice e statistiche.
> • Sincronizzazione facoltativa con il tuo Google Drive.
>
> Niente pubblicità, niente intelligenza artificiale: le tue foto restano tue.

**Categoria**: Lifestyle. **Contatto**: l'email dello sviluppatore, che diventa pubblica.

**Informativa privacy**: `https://atelier-personal-wardrobe.vercel.app/privacy.html`

## Grafiche (questa cartella)

`icona-512.png`, `grafica-1024x500.png`, `1-oggi.png`, `2-guardaroba.png`, `3-look.png`, `4-settimana.png`.

## Contenuti dell'app (moduli di Play Console)

| Modulo | Risposta |
|---|---|
| Accesso alle app | Nessun account richiesto: l'accesso Google è facoltativo |
| Annunci | No |
| Classificazione contenuti | «No» a tutte le domande su violenza, sesso, linguaggio, droghe, gioco d'azzardo, contenuti tra utenti, acquisti |
| Pubblico di destinazione | Dai 18 anni |

## Sicurezza dei dati

- Cifrati in transito: **sì**. Venduti o condivisi per pubblicità: **no**.
- Indirizzo email: facoltativo, funzione dell'app e gestione account.
- Foto e altri contenuti dell'utente: facoltativo, funzione dell'app (copia sul Drive dell'utente).
- Eventi del calendario: facoltativo, funzione dell'app (sola lettura).
- Posizione approssimativa: facoltativa, funzione dell'app (meteo), non conservata.
- Cancellazione: vedi l'informativa.

## Prima di aprirla a tutti

Il permesso del calendario (`calendar.events.readonly`) per Google è «sensibile»: senza la verifica della schermata di consenso
OAuth gli utenti vedono l'avviso «app non verificata» e c'è un limite di 100 utenti. La verifica si chiede da Google Cloud →
Google Auth Platform → Centro di verifica. Drive (`drive.file`) non la richiede.
