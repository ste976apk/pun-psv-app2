# PUN & PSV — app Android

App autonoma per consultare gli indici energetici italiani PUN (elettrico) e
PSV (gas): medie mensili, andamento degli ultimi 30 giorni e valore corrente.

## Com'è fatta

Una WebView che carica `app/src/main/assets/index.html`, più un ponte nativo
(`Ponte.java`) che esegue le richieste HTTP dal codice Android. È il punto
chiave: una pagina web non può interrogare i siti delle fonti, che non
dichiarano CORS; il codice nativo sì, senza intermediari.

Lo storico da agosto 2022 è incluso in `app/src/main/assets/seed.json`, quindi
l'app è utilizzabile al primo avvio e senza rete. I dati si aggiornano
all'apertura e vengono conservati in un file interno dell'app.

## Fonti

- Medie mensili PUN e PSV: indici pubblicati da Segugio
- Curva giornaliera elettrica: prezzi zonali day-ahead di Utilitarian Spot
  (dati ENTSO-E, CC BY 4.0), con Energy-Charts come riserva
- Curva giornaliera gas: TTF da Yahoo Finance, con EuroOilWatch come riserva

## Compilazione

Ogni push su `main` avvia la compilazione. L'APK firmato finisce fra le
Release. L'esito di ogni tentativo viene scritto in `ESITO.md`.

La chiave di firma è in `chiave.jks.b64`. Non è un segreto: serve solo a far
sì che gli aggiornamenti si installino sopra la versione precedente invece di
richiedere la disinstallazione. Vale per questa app personale e per nient'altro.
