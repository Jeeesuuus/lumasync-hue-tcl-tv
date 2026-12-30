<p align="center">
  <img src="../banner.png" alt="LumaSync TV: i colori ai bordi dell'immagine continuano sulla parete dietro la TV" width="100%">
</p>

<p align="center">
  <a href="https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/releases/latest"><img alt="Download the latest release" src="https://img.shields.io/github/v/release/Jeeesuuus/lumasync-hue-tcl-tv?label=download&color=8A3FFC"></a>
  <a href="https://discord.gg/dEUrHhsntb"><img alt="Join the Discord server" src="https://img.shields.io/badge/discord-join-5865F2?logo=discord&logoColor=white"></a><br>
  <a href="../../LICENSE"><img alt="License: MIT" src="https://img.shields.io/badge/license-MIT-blue.svg"></a>
  <img alt="Platform: Android TV 14" src="https://img.shields.io/badge/platform-Android%20TV%2014-3DDC84?logo=android&logoColor=white">
  <img alt="Root recommended" src="https://img.shields.io/badge/root-recommended-important">
  <img alt="Tested on TCL 55C745" src="https://img.shields.io/badge/tested%20on-TCL%2055C745-informational">
  <img alt="Status: experimental" src="https://img.shields.io/badge/status-experimental-orange">
</p>

<p align="center">
  <a href="../../README.md">English</a> •
  <a href="README.fr.md">Français</a> •
  <a href="README.de.md">Deutsch</a> •
  <a href="README.es.md">Español</a> •
  <b>Italiano</b> •
  <a href="README.pt-BR.md">Português</a> •
  <a href="README.nl.md">Nederlands</a><br>
  <a href="README.pl.md">Polski</a> •
  <a href="README.tr.md">Türkçe</a> •
  <a href="README.ru.md">Русский</a> •
  <a href="README.ja.md">日本語</a> •
  <a href="README.ko.md">한국어</a> •
  <a href="README.zh-CN.md">简体中文</a><br>
  <sub>Tradotto dalla versione inglese, che viene aggiornata per prima. Le correzioni sono benvenute.</sub>
</p>

---

<p align="center">
  <b>Sincronizza le luci Philips Hue con l'immagine, direttamente da una TV TCL con Android TV.</b><br>
  Con il root segue anche lo streaming protetto da DRM (Netflix, Disney+, HBO Max e altri)<br>
  e i dispositivi HDMI come console, lettori e TV box, lasciando attivo l'HDCP.
</p>

<p align="center">
  <a href="#funzioni">Funzioni</a> •
  <a href="#schermate">Schermate</a> •
  <a href="#compatibilità">Compatibilità</a> •
  <a href="#per-iniziare">Per iniziare</a> •
  <a href="#come-funziona">Come funziona</a> •
  <a href="#risoluzione-dei-problemi">Risoluzione dei problemi</a> •
  <a href="#contribuire">Contribuire</a>
</p>

---

LumaSync TV legge l'immagine mostrata dalla tua TV e invia i colori corrispondenti alle tue luci Hue, circa 60 volte al secondo. Ogni luce prolunga la parte dell'immagine a cui è vicina, così l'immagine sembra espandersi sulla parete.

Tutto avviene sulla TV stessa. Non c'è un computer da lasciare acceso né un box HDMI da comprare.

<p align="center">
  <img src="../app-wave.webp" alt="Attivazione della sincronizzazione: un'onda di colore parte dal pulsante di accensione e dà vita al paesaggio in bianco e nero" width="720">
</p>

> [!WARNING]
> Finora LumaSync TV è stata testata su **una sola TV: la TCL 55C745, versione X2**. Altri modelli TCL hanno lo stesso chip, ma LumaSync TV non è stata provata su di essi. Il root serve per i video protetti e per la sincronizzazione migliore. Leggi [Compatibilità](#compatibilità) prima di iniziare.

## Funzioni

- **Luci a tempo con l'immagine.** L'app legge il video prima che la TV abbia finito di elaborarlo e invia ogni colore un po' in anticipo per compensare il ritardo delle luci. Sulla TV di prova, le luci cambiano a pochi centesimi di secondo dallo schermo.
- **Funziona con i contenuti protetti da DRM (root).** Negli strumenti che catturano lo schermo, i video protetti di solito appaiono neri. LumaSync TV legge invece i colori ai bordi dell'immagine finale, così le tue luci continuano a seguire il film, qualunque sia l'app.
- **Funziona con i dispositivi HDMI, HDCP compreso (root).** Le tue luci seguono ciò che è collegato alla TV: console, lettore Blu-ray, TV box o computer.
- **Colori fedeli ai bordi.** Ogni luce segue il bordo dell'immagine più vicino, in base alle posizioni impostate nell'app Hue.
- **Tutti i formati comuni.** Da 15 a 60 immagini al secondo, e 120 in 1080p, da 144p a 4K, standard e HDR, con bande nere in alto, ai lati o tutto intorno. Vedi [Formati testati](#formati-testati).
- **Buio vero quando l'immagine è buia.** Con lo schermo nero, le luci si spengono.
- **Associazione dalla TV.** L'app trova il tuo Hue Bridge. Premi il suo pulsante, scegli un'area di intrattenimento ed è fatta.
- **Luci spente con la TV.** Quando spegni la TV, si spengono anche le luci della tua area di intrattenimento. Tornano con l'immagine.
- **Interfaccia pensata per il telecomando.** Una sola barra per tutto: sette stili, la luminosità e le tue aree di intrattenimento.
- **Piccola e autonoma.** Semplice Java e un po' di C. Niente Gradle, niente NDK, niente cloud e nessuna telemetria.

> [!NOTE]
> L'app segue la lingua della TV (francese, oppure inglese in tutti gli altri casi) o quella che scegli nelle sue impostazioni.

## Schermate

| Schermata iniziale | Associazione |
|---|---|
| <img src="../app-welcome.jpg" alt="Primo avvio: un paesaggio in bianco e nero e il pulsante Connect"> | <img src="../app-pairing.jpg" alt="In attesa del pulsante del bridge: la luce intorno allo schermo mostra il tempo rimasto"> |
| **Tutto pronto** | **Impostazioni** |
| <img src="../app-ready.jpg" alt="Bridge collegato: il paesaggio prende colore e le luci sono pronte"> | <img src="../app-menu.jpg" alt="Menu degli stili aperto sopra la barra delle impostazioni"> |

I nomi del bridge e delle stanze sono esempi.

## Compatibilità

| TV | Con root | Senza root |
|---|---|---|
| **TCL 55C745, versione X2**<br>Android 14, `V8-T653T01-LF1V643` | ✅ Testato, con GhostLock + ReSukiSU | ✅ Testato |
| TCL 55C7K, 55C7L e C8L | ❔ Non testato | ❔ Non testato, molto probabile: [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture) o [Universal Ambient Light](https://github.com/vasmarfas/universal-ambient-light) legge già l'immagine su queste TV tramite lo stesso servizio |
| [Modelli TCL con lo stesso chip](#modelli-tcl-con-lo-stesso-chip) | ❔ Non testato | ❔ Non testato, probabile |
| TCL C745 e C845, versione X1 | ❌ Chip diverso, non dovrebbe funzionare | ❌ Chip diverso, non dovrebbe funzionare |
| Altre marche | ❔ Non testato, difficile che funzioni così com'è | ❔ Non testato, difficile che funzioni così com'è |

**Controlla la tua TV prima di installare.** Apri **Impostazioni > Sistema > Informazioni**. Servono Android 14 e una versione del firmware che inizi con `V8-T653T01` o `V8-0012T01`. I modelli nordamericani hanno `T02` al posto di `T01`, e la C8L ha `V8-0015T01`. Il nome del modello non basta: TCL ha venduto la C745 e la C845 con due chip diversi, e solo la versione X2 ha quello giusto.

| Sorgente | Con root | Senza root |
|---|---|---|
| YouTube, Twitch, Molotov e altri video non protetti, standard e HDR | ✅ Funziona | ✅ Funziona, luci un po' più tardi |
| Netflix, Disney+, HBO Max, Prime Video, Apple TV, Canal+, Paramount+ (protetti da DRM) | ✅ Funziona | ❌ Le luci restano spente |
| Crunchyroll e altre app protette | ❔ Dovrebbe funzionare allo stesso modo, non provato | ❌ Le luci restano spente |
| Dispositivi HDMI, HDCP compreso | ✅ Funziona. Testato con una PlayStation 5 in 4K 60 Hz HDR, HDCP 2.2 attivo | ❔ Non testato |
| HDMI a 120 Hz o con VRR | ❔ Non testato | ❔ Non testato |

LumaSync TV si basa su due componenti presenti nelle TV con chip MediaTek: il monitor dei pixel del driver dello schermo (con root) e il servizio di cattura (senza root). Chiede loro solo dei colori e non cambia nessuna impostazione della TV. Il controllo più sicuro è installare l'app, avviare un video e guardare i [log](#risoluzione-dei-problemi).

I colori sono stati calibrati sulla 55C745. Su un altro pannello possono sembrare un po' più o un po' meno vivaci.

### Modelli TCL con lo stesso chip

I dati pubblicati da chi possiede questi modelli esatti mostrano lo stesso chip della 55C745 e Android 14. LumaSync TV non è stata provata su nessuno di essi, quindi [la tua segnalazione](#contribuire) sarebbe utile.

| Serie | Modelli |
|---|---|
| C765, C805, C845, C855, C89 | 55C765X1, 50C805, 55C805, 55C845X2, 75C845X2, 65C855, 85C89B, 65C89K |
| C6K, C7K, C8K | 55C6K, 65C6K, 85C6K, 55C61K, 50C7K, 55C7K, 65C7K, 50C71K, 55C69K, 75C81K, 85C81K |
| C7L, RM7L | 55C7L, 65C7L, 85RM7L |
| Q6C, Q7C, Q7D, QM8B, T8C | 55Q6C, 65Q6C, 98Q6C, 65Q7C, 55Q7D Pro, 65Q7D Pro, 50QM8B, 55QM8B, 85QM8B, 55T8C, 65T8C |
| P745, P8K, P8L, MQLED80 | 98P745, 55P8K, 65P8L, 65P89L, 65MQLED80 |
| Nord America | 55QM751G, 75QM751G, 65QM7K, 75QM8K, 55Q77K, 75T7, 55A400U (stesso chip, firmware diverso) |

Le altre dimensioni hanno spesso lo stesso chip, ma non sempre: la 55P8K ce l'ha, la 75P8K no. Alcuni modelli sembrano simili ma hanno un chip diverso, quindi non dovrebbero funzionare: 55C645, 55C655, 55C6KS, 55C735, 65C735, 65C935, 55P6K, 55P7K, 75P8K, 55Q651G, 55Q750G, 55QM5K.

Fonti: l'inventario di [Clean Your TV](https://github.com/Gathin23/cleanyourtv/blob/main/examples/README.md) e il [progetto di root](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT/issues) per la 65C855 e la 98P745.

### Formati testati

Circa 110 video creati per le prove sono stati riprodotti sulla 55C745, confrontando le luci con l'immagine:

- **Frequenza:** 15, 24, 25, 30, 48, 50 e 60 immagini al secondo, e 120 in 1080p
- **Dimensione:** da 144p a 4K (2160p)
- **Codec:** H.264, HEVC, VP9, AV1, MPEG-2, VP8, MPEG-4
- **Gamma dinamica:** SDR, HDR10, HLG, BT.2020
- **Forma:** 16:9, 1.85, 2:1, da 2.35 a 2.76, 21:9, 32:9, 4:3, 14:9, quadrata, verticale, bande nere sui quattro lati, bande che cambiano durante il film

In alcuni casi la lettura anticipata non è disponibile e le luci seguono lo schermo stesso, da 10 a 20 ms dopo: 15 immagini al secondo, interlacciato 480i e 576i, e tutto ciò che è più piccolo di 480p. L'interlacciato 1080i mantiene la lettura anticipata.

### Fare il root della TV

Questo repository non include alcun metodo di root. LumaSync TV è stata testata con il lavoro di [**Philiphall6**](https://github.com/Philiphall6):

- [ghostlock-tcl-T653T01-ROOT](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT): root temporaneo
- [ReSukiSU_AndroidTV_TCL](https://github.com/Philiphall6/ReSukiSU_AndroidTV_TCL): gestore degli accessi root

Quel progetto è pensato ufficialmente per la TCL C855 con firmware `V643`. La 55C745 usata qui ha la stessa versione del firmware. Leggi prima le sue istruzioni e i suoi avvertimenti.

> [!CAUTION]
> Il root può bloccare o danneggiare la TV e può invalidare la garanzia. Questo root è temporaneo: si perde a ogni riavvio. Finché non rifai il root, LumaSync TV funziona come [senza root](#compatibilità).

## Per iniziare

### Requisiti

- Una TV compatibile, raggiungibile con `adb`: con root, oppure con il debug USB lasciato attivo
- Un Philips Hue Bridge che supporta le aree di intrattenimento, sulla stessa rete della TV
- Un'**area di intrattenimento** creata nell'app Hue, con le luci posizionate dove si trovano davvero

### 1. Installare

Scarica l'APK dall'[ultima versione](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/releases/latest), poi installalo dal computer:

```sh
adb connect TV_IP:5555
adb install --user current LumaSyncTV-v0.2.0.apk
```

Se la connessione viene rifiutata, vedi [Risoluzione dei problemi](#risoluzione-dei-problemi).

### 2. Dare accesso all'immagine

- **Con root:** apri **LumaSync TV** sulla TV, poi autorizzala nel tuo gestore di root.
- **Senza root:** lascia attivo il debug USB. La prima volta la TV chiede se consentire il debug: la richiesta viene da LumaSync TV stessa, che si collega alla TV su cui è in esecuzione. Accettala e spunta la casella per consentire sempre.

### 3. Associare il bridge

1. Scegli **Connect**. Se hai più bridge, seleziona il tuo nell'elenco.
2. Premi il pulsante rotondo sul bridge entro un minuto. La luce intorno allo schermo mostra il tempo rimasto.
3. Controlla l'area di intrattenimento mostrata nella barra, cambiala se serve, poi scegli **Get started**.

La sincronizzazione parte subito, e riparte ogni volta che apri l'app. Puoi disattivare questa opzione nelle impostazioni, all'estremità destra della barra.

> [!NOTE]
> Le chiavi del bridge restano nella memoria privata dell'app, sulla TV. Non sono nell'APK e non vengono mai inviate altrove.

### Compilare dal sorgente

Servono macOS o Linux (x86-64), con JDK 17, Python 3, clang, `zip`, `curl` e Android SDK 34 (build-tools 34.0.0). La compilazione è testata su macOS e Ubuntu 22.04. Su Windows, WSL potrebbe funzionare, ma non è stato testato.

```sh
git clone https://github.com/Jeeesuuus/lumasync-hue-tcl-tv.git
cd lumasync-hue-tcl-tv
./build.sh                           # crea build/LumaSyncTV.apk
TV=TV_IP:5555 ./build.sh install     # crea e installa sulla TV
```

La tua versione è firmata con la tua chiave. Se la versione pubblicata è già installata, disinstallala prima.

## Come funziona

```mermaid
flowchart TB
    V["Video"] --> P["Elaborazione dell'immagine della TV"] --> S["Pannello"]
    V -. "lettura anticipata, da 0,1 a 0,2 s prima" .-> E
    S -. "lettura dello schermo, colori reali" .-> E
    E["Motore dei colori"] -->|"DTLS, 60 pacchetti/s"| B["Hue Bridge"] --> L(("Luci"))
```

1. **Due letture della stessa immagine.** La lettura dello schermo mostra ciò che il pannello visualizza davvero. La lettura anticipata vede il video prima che la TV lo elabori. Il motore impara come l'una diventa l'altra, nel tempo e nel colore, e lo verifica a ogni immagine. Se la lettura anticipata sbaglia, viene scartata subito e le luci seguono lo schermo.
2. **Monitor dei pixel (root).** Il driver dello schermo può fornire il colore di un pixel. L'app sposta questo pixel lungo i bordi, al ritmo della scansione dello schermo, e legge diverse migliaia di punti al secondo.
3. **Servizio di cattura (senza root).** L'app chiede al servizio di cattura della TV immagini minuscole di 128 per 72 pixel, usando l'account di debug della TV stessa.
4. **Campionamento dei bordi.** Ogni luce riceve una fascia lungo il bordo più vicino: il 15% dell'altezza in alto o in basso, il 16% della larghezza ai lati. Le bande nere vengono rilevate e saltate.
5. **Invio.** I colori arrivano al bridge tramite l'API Hue Entertainment, su DTLS.

**A proposito di DRM e HDCP:** LumaSync TV non aggira né rimuove la protezione anticopia. Legge solo punti sparsi lungo i bordi, li trasforma in un colore medio per ogni luce e non registra nulla.

### Struttura del progetto

```text
├── build.sh                 Script di compilazione, senza Gradle
├── java/app/lumasync/tv/
│   ├── HueEngine.java       Motore dei colori, assegnazione delle luci, autotest
│   ├── HueNet.java          Associazione, API REST di Hue e invio in DTLS
│   ├── SyncService.java     Thread di lettura e di invio
│   ├── Capture.java         Parla con il servizio di cattura, senza root
│   ├── Adb.java             Client adb minimo, senza root
│   └── MainActivity.java    Interfaccia sulla TV
├── native/
│   ├── pixel.c              Legge i bordi con il monitor dei pixel, con root
│   ├── capture.c            Legge le immagini del servizio di cattura, senza root
│   ├── edges.h              Colori dei bordi e rilevamento delle bande nere
│   ├── test_edges.c         Testa edges.h
│   ├── test_pixel.c         Testa pixel.c con uno schermo simulato
│   └── elf.py               Linker minimo, sostituisce l'NDK
├── res/                     Immagini, icone e testi dell'app, in inglese e francese
└── docs/                    Immagini e traduzioni di questa pagina
```

### Test

```sh
# Colori dei bordi e bande nere
clang -O2 -Wall native/test_edges.c -o /tmp/test_edges && /tmp/test_edges

# Lettore di pixel, con uno schermo simulato (un minuto o due)
clang -O2 -w native/test_pixel.c -o /tmp/test_pixel -lm && /tmp/test_pixel

# Motore dei colori
javac -encoding UTF-8 -d /tmp/lumasync java/app/lumasync/tv/HueEngine.java
java -ea -cp /tmp/lumasync app.lumasync.tv.HueEngine

# Client adb, con una TV simulata (dopo ./build.sh)
java -ea -cp build/classes app.lumasync.tv.Adb
```

Ogni test finisce con una riga che dice `OK`. Lo schermo simulato è casuale, quindi un controllo può fallire per caso: il test del lettore di pixel ricomincia allora con altri numeri, fino a otto esecuzioni in tutto.

## Risoluzione dei problemi

Comincia dai log:

```sh
adb logcat -s LumaSync
```

| Messaggio nel log | Significato |
|---|---|
| `pixel monitor, early read` | La modalità migliore: lettura anticipata e lettura dello schermo sono entrambe attive |
| `pixel monitor` | Solo lettura dello schermo: le luci reagiscono un po' più tardi |
| `capture service`, `capture service, early read` | Le stesse due modalità, senza root |
| `nothing to read` | Non c'è nulla in riproduzione, il video è protetto e la TV non ha il root, oppure l'app non ha accesso all'immagine |
| `pixel monitor stopped` … `this TV has none` | Il monitor dei pixel non funziona su questa TV. L'app passa al servizio di cattura |
| `waiting: another app controls the lights` | Una Hue Sync Box o un'altra app sta usando le luci. LumaSync TV prende il controllo appena si ferma |
| `reconnecting...` | Il bridge non è raggiungibile o sta ancora chiudendo la sessione precedente |
| `access removed`, `area deleted` | Il bridge non riconosce più LumaSync TV, oppure l'area è stata eliminata nell'app Hue. L'app dice cosa fare |

<details>
<summary><b>Il computer non riesce a collegarsi alla TV</b></summary>

Su alcune TV, come la 65Q7D Pro e la 65C8L, il debug USB da solo non apre la porta 5555. Attiva **Debug wireless** nelle opzioni sviluppatore, avvia l'accoppiamento di un dispositivo, poi usa il codice e le porte mostrati sulla TV:

```sh
adb pair TV_IP:PAIRING_PORT
adb connect TV_IP:CONNECTION_PORT
adb tcpip 5555
adb connect TV_IP:5555
```

Anche LumaSync TV, senza root, usa la porta 5555. Se un riavvio la chiude, ripeti questi passaggi.
</details>

<details>
<summary><b>Le luci non reagiscono affatto</b></summary>

- Controlla che la TV abbia ancora il root: un root temporaneo si perde a ogni riavvio. L'app lo indica in alto sullo schermo.
- Controlla che LumaSync TV sia autorizzata nel tuo gestore di root.
- Senza root, controlla che il debug USB sia attivo, di aver accettato la richiesta della TV (riapri LumaSync TV per rivederla) e che il video non sia protetto.
- Ferma qualsiasi altra app o dispositivo che si sincronizza con il bridge. Accetta una sola sessione di sincronizzazione alla volta.
</details>

<details>
<summary><b>L'app dice "Lights already in use"</b></summary>

Una Hue Sync Box, o l'app Hue Sync su un computer, sta controllando le stesse luci. Fermala: LumaSync TV subentra da sola. Fino ad allora, lo stato della sincronizzazione è **Waiting**.
</details>

<details>
<summary><b>L'app dice "This TV isn't supported"</b></summary>

Su questa TV non funzionano né il monitor dei pixel né il servizio di cattura. [Apri una segnalazione](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/issues) con il modello, la versione del firmware e i log.
</details>

<details>
<summary><b>La sincronizzazione non riparte da sola</b></summary>

- Dopo il riavvio della TV, apri LumaSync TV una volta: niente la avvia all'accensione del sistema. Se il tuo root è temporaneo, rifai prima il root della TV. Lo standby è diverso: la sincronizzazione riprende quando riaccendi la TV.
- Senza root, le TV TCL possono anche impedire ad Android di riavviare un'app andata in crash. Riaprila, oppure cerca nell'app di sicurezza di TCL **Permission Shield** e poi **Auto Launch Permission**. Questo menu non è stato provato sulla TV di prova.
</details>

<details>
<summary><b>L'app non trova il bridge</b></summary>

- Controlla che il bridge sia acceso e sulla stessa rete della TV.
- Scegli **Enter address** e scrivi l'indirizzo del bridge. Lo trovi nell'app Hue, nelle impostazioni del bridge.
</details>

<details>
<summary><b>Le luci sono in anticipo o in ritardo</b></summary>

L'app invia i colori 75 ms prima che lo schermo li mostri, per compensare il ritardo del bridge e delle luci. Puoi cambiare questo valore durante la riproduzione di un video, con una TV con root: usa un numero più alto se le luci sono in ritardo, più basso se sono in anticipo.

```sh
adb shell "su -c 'am startservice --user 0 -n app.lumasync.tv/.SyncService --ei lightLead 75'"
```

Conta anche lo stile: **Game** è il più veloce, **Comfort** e **Relax** sono lenti di proposito.
</details>

## Limiti noti

- Testata da una sola persona, su un solo modello di TV.
- L'app accetta il certificato del bridge senza verificarlo. Usala su una rete di cui ti fidi.
- Quando un video parte a 24 o 25 immagini al secondo, le luci seguono lo schermo per mezzo secondo al massimo, prima che subentri la lettura anticipata.
- Dopo diversi video chiusi subito dopo l'apertura, la TV di prova mostra i video leggeri (SDR, fino a 1080p e 30 immagini al secondo) tramite il suo chip grafico. Lì la lettura anticipata non vede nulla, quindi le luci seguono lo schermo, da 10 a 20 ms dopo, finché la TV non viene riavviata.
- Le bande grigio scuro, invece che nere, lasciano un leggero bagliore.
- Dolby Vision funziona, ma i suoi colori non sono stati calibrati.

## Contribuire

Segnalazioni e pull request sono benvenute. Le più utili in questo momento:

- **Segnalazioni di compatibilità** per altri modelli TCL: modello, versione del firmware, metodo di root e cosa dicono i log
- **Traduzioni** dell'interfaccia: traduci `res/values/strings.xml` in `res/values-<language code>/strings.xml`, poi aggiungi la lingua al menu delle impostazioni in `MainActivity.java`
- **Riscontri sulle app di streaming** non elencate in [Compatibilità](#compatibilità)
- **Riscontri sui dispositivi HDMI**: console, lettori, TV box, computer, 120 Hz e VRR

Per fare una domanda o condividere i tuoi risultati, entra nel [server Discord](https://discord.gg/dEUrHhsntb).

Prima di pubblicare log o schermate, togli l'indirizzo del bridge, le tue chiavi e i nomi delle tue stanze.

## Sviluppo

Creata e mantenuta da [@Jeeesuuus](https://github.com/Jeeesuuus).

## Ringraziamenti

- [Philiphall6](https://github.com/Philiphall6), per il root di TCL e il gestore di root usati durante i test
- [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture), per le sue note sul servizio di cattura di MediaTek, su cui si basa la modalità senza root
- [Clean Your TV](https://github.com/Gathin23/cleanyourtv), per il suo inventario dei modelli TCL
- [Bouncy Castle](https://www.bouncycastle.org/), per DTLS. Mantiene la propria licenza, vedi [THIRD_PARTY_NOTICES.txt](../../THIRD_PARTY_NOTICES.txt).

## Licenza

Pubblicata con [licenza MIT](../../LICENSE).

LumaSync TV è un progetto indipendente. Non è affiliato a Signify, Philips, TCL, MediaTek, Google, ad alcun servizio di streaming o agli autori degli strumenti di root, né approvato da loro. "Philips Hue" e gli altri nomi di prodotto sono marchi dei rispettivi proprietari, usati qui solo per descrivere la compatibilità.
