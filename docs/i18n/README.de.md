<p align="center">
  <img src="../banner.png" alt="LumaSync TV: Die Farben am Bildrand setzen sich an der Wand hinter dem Fernseher fort" width="100%">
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
  <b>Deutsch</b> •
  <a href="README.es.md">Español</a> •
  <a href="README.it.md">Italiano</a> •
  <a href="README.pt-BR.md">Português</a> •
  <a href="README.nl.md">Nederlands</a><br>
  <a href="README.pl.md">Polski</a> •
  <a href="README.tr.md">Türkçe</a> •
  <a href="README.ru.md">Русский</a> •
  <a href="README.ja.md">日本語</a> •
  <a href="README.ko.md">한국어</a> •
  <a href="README.zh-CN.md">简体中文</a><br>
  <sub>Übersetzt aus der englischen Version, die zuerst aktualisiert wird. Korrekturen sind willkommen.</sub>
</p>

---

<p align="center">
  <b>Synchronisiert Philips-Hue-Lampen mit dem Bild, direkt auf einem TCL-Fernseher mit Android TV.</b><br>
  Mit Root folgt die App auch DRM-geschütztem Streaming (Netflix, Disney+, HBO Max und mehr)<br>
  und HDMI-Geräten wie Konsolen, Playern und TV-Boxen, ohne HDCP abzuschalten.
</p>

<p align="center">
  <a href="#funktionen">Funktionen</a> •
  <a href="#screenshots">Screenshots</a> •
  <a href="#kompatibilität">Kompatibilität</a> •
  <a href="#erste-schritte">Erste Schritte</a> •
  <a href="#so-funktioniert-es">So funktioniert es</a> •
  <a href="#fehlerbehebung">Fehlerbehebung</a> •
  <a href="#mitmachen">Mitmachen</a>
</p>

---

LumaSync TV liest das Bild, das dein Fernseher zeigt, und schickt passende Farben an deine Hue-Lampen, etwa 60 Mal pro Sekunde. Jede Lampe setzt den Teil des Bildes fort, neben dem sie steht. So scheint das Bild auf die Wand überzugehen.

Alles läuft auf dem Fernseher selbst. Kein Computer muss eingeschaltet bleiben, und du musst keine HDMI-Box kaufen.

<p align="center">
  <img src="../app-wave.webp" alt="Sync einschalten: Eine Farbwelle geht vom Einschaltknopf aus und erweckt die schwarz-weiße Landschaft zum Leben" width="720">
</p>

> [!WARNING]
> Bisher wurde LumaSync TV nur auf **einem einzigen Fernseher getestet: dem TCL 55C745 in der Version X2**. Es gibt weitere TCL-Modelle mit demselben Chip, aber LumaSync TV wurde dort noch nicht ausprobiert. Root ist nötig für geschützte Videos und für das beste Timing. Lies [Kompatibilität](#kompatibilität), bevor du anfängst.

## Funktionen

- **Lampen im Takt mit dem Bild.** Die App liest das Video, bevor der Fernseher es fertig verarbeitet hat, und sendet jede Farbe etwas früher, um die Verzögerung der Lampen auszugleichen. Auf dem Testgerät wechseln die Lampen bis auf wenige Hundertstelsekunden gleichzeitig mit dem Bildschirm.
- **Funktioniert mit DRM-geschützten Inhalten (Root).** Programme, die den Bildschirm aufnehmen, sehen bei geschützten Videos meist nur ein schwarzes Bild. LumaSync TV liest stattdessen die Farben am Rand des fertigen Bildes. Deine Lampen folgen dem Film also weiter, egal in welcher App.
- **Funktioniert mit HDMI-Geräten, auch mit HDCP (Root).** Deine Lampen folgen allem, was am Fernseher angeschlossen ist: Spielkonsole, Blu-ray-Player, TV-Box oder Computer.
- **Genaue Farben am Rand.** Jede Lampe folgt dem Bildrand, der ihr am nächsten ist, nach den Positionen, die du in der Hue-App eingestellt hast.
- **Alle gängigen Formate.** 15 bis 60 Bilder pro Sekunde und 120 in 1080p, von 144p bis 4K, Standard und HDR, mit schwarzen Balken oben, an den Seiten oder rundherum. Siehe [Getestete Formate](#getestete-formate).
- **Wirklich dunkel, wenn das Bild dunkel ist.** Bei schwarzem Bild gehen die Lampen aus.
- **Kopplung am Fernseher.** Die App findet deine Hue Bridge. Drücke ihren Knopf, wähle einen Entertainment-Bereich, fertig.
- **Lampen aus mit dem Fernseher.** Schaltest du den Fernseher aus, gehen auch die Lampen in deinem Entertainment-Bereich aus. Mit dem Bild kommen sie zurück.
- **Für die Fernbedienung gemacht.** Eine Leiste für alles: sieben Stile, die Helligkeit und deine Entertainment-Bereiche.
- **Klein und eigenständig.** Reines Java und ein wenig C. Kein Gradle, kein NDK, keine Cloud und keine Telemetrie.

> [!NOTE]
> Die App folgt der Sprache des Fernsehers (Französisch, überall sonst Englisch) oder der Sprache, die du in ihren Einstellungen wählst.

## Screenshots

| Willkommen | Kopplung |
|---|---|
| <img src="../app-welcome.jpg" alt="Erster Start: eine schwarz-weiße Landschaft und die Schaltfläche „Connect“"> | <img src="../app-pairing.jpg" alt="Warten auf den Knopf der Bridge: Das Licht rund um den Bildschirm zeigt die verbleibende Zeit"> |
| **Bereit** | **Einstellungen** |
| <img src="../app-ready.jpg" alt="Bridge verbunden: Die Landschaft wird farbig, und die Lampen sind bereit"> | <img src="../app-menu.jpg" alt="Stilmenü, geöffnet über der Einstellungsleiste"> |

Die Namen der Bridge und der Räume sind Beispiele.

## Kompatibilität

| Fernseher | Mit Root | Ohne Root |
|---|---|---|
| **TCL 55C745, Version X2**<br>Android 14, `V8-T653T01-LF1V643` | ✅ Getestet, mit GhostLock + ReSukiSU | ✅ Getestet |
| TCL 55C7K, 55C7L und C8L | ❔ Nicht getestet | ❔ Nicht getestet, sehr wahrscheinlich: [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture) oder [Universal Ambient Light](https://github.com/vasmarfas/universal-ambient-light) liest das Bild dort bereits über denselben Dienst |
| [TCL-Modelle mit demselben Chip](#tcl-modelle-mit-demselben-chip) | ❔ Nicht getestet | ❔ Nicht getestet, wahrscheinlich |
| TCL C745 und C845, Version X1 | ❌ Anderer Chip, funktioniert voraussichtlich nicht | ❌ Anderer Chip, funktioniert voraussichtlich nicht |
| Andere Marken | ❔ Nicht getestet, funktioniert so wahrscheinlich nicht | ❔ Nicht getestet, funktioniert so wahrscheinlich nicht |

**Prüfe deinen Fernseher, bevor du installierst.** Öffne **Einstellungen > System > Info**. Du brauchst Android 14 und eine Firmware-Version, die mit `V8-T653T01` oder `V8-0012T01` beginnt. Nordamerikanische Modelle haben `T02` statt `T01`, und der C8L hat `V8-0015T01`. Der Modellname reicht nicht: TCL hat den C745 und den C845 mit zwei verschiedenen Chips verkauft, und nur die Version X2 hat den richtigen.

| Quelle | Mit Root | Ohne Root |
|---|---|---|
| YouTube, Twitch, Molotov und andere ungeschützte Videos, Standard und HDR | ✅ Funktioniert | ✅ Funktioniert, Lampen etwas später |
| Netflix, Disney+, HBO Max, Prime Video, Apple TV, Canal+, Paramount+ (DRM-geschützt) | ✅ Funktioniert | ❌ Lampen bleiben aus |
| Crunchyroll und andere geschützte Apps | ❔ Sollte genauso funktionieren, nicht ausprobiert | ❌ Lampen bleiben aus |
| HDMI-Geräte, auch mit HDCP | ✅ Funktioniert. Getestet mit einer PlayStation 5 in 4K 60 Hz HDR, HDCP 2.2 an | ❔ Nicht getestet |
| HDMI mit 120 Hz oder VRR | ❔ Nicht getestet | ❔ Nicht getestet |

LumaSync TV nutzt zwei Teile, die es in Fernsehern mit MediaTek-Chip gibt: den Pixelmonitor des Displaytreibers (mit Root) und den Aufnahmedienst (ohne Root). Die App fragt dort nur Farben ab und ändert keine Einstellung des Fernsehers. Am sichersten prüfst du es so: App installieren, ein Video starten und in die [Protokolle](#fehlerbehebung) schauen.

Die Farben wurden auf dem 55C745 abgestimmt. Auf einem anderen Panel können sie etwas kräftiger oder blasser wirken.

### TCL-Modelle mit demselben Chip

Berichte von Besitzern genau dieser Modelle zeigen denselben Chip wie im 55C745 und Android 14. LumaSync TV wurde auf keinem davon ausprobiert, [dein Bericht](#mitmachen) würde also helfen.

| Serie | Modelle |
|---|---|
| C765, C805, C845, C855, C89 | 55C765X1, 50C805, 55C805, 55C845X2, 75C845X2, 65C855, 85C89B, 65C89K |
| C6K, C7K, C8K | 55C6K, 65C6K, 85C6K, 55C61K, 50C7K, 55C7K, 65C7K, 50C71K, 55C69K, 75C81K, 85C81K |
| C7L, RM7L | 55C7L, 65C7L, 85RM7L |
| Q6C, Q7C, Q7D, QM8B, T8C | 55Q6C, 65Q6C, 98Q6C, 65Q7C, 55Q7D Pro, 65Q7D Pro, 50QM8B, 55QM8B, 85QM8B, 55T8C, 65T8C |
| P745, P8K, P8L, MQLED80 | 98P745, 55P8K, 65P8L, 65P89L, 65MQLED80 |
| Nordamerika | 55QM751G, 75QM751G, 65QM7K, 75QM8K, 55Q77K, 75T7, 55A400U (gleicher Chip, andere Firmware) |

Andere Größen haben oft denselben Chip, aber nicht immer: Der 55P8K hat ihn, der 75P8K nicht. Manche Modelle klingen ähnlich, haben aber einen anderen Chip und funktionieren deshalb voraussichtlich nicht: 55C645, 55C655, 55C6KS, 55C735, 65C735, 65C935, 55P6K, 55P7K, 75P8K, 55Q651G, 55Q750G, 55QM5K.

Quellen: das Verzeichnis von [Clean Your TV](https://github.com/Gathin23/cleanyourtv/blob/main/examples/README.md) und das [Root-Projekt](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT/issues) für den 65C855 und den 98P745.

### Getestete Formate

Etwa 110 selbst erzeugte Testvideos wurden auf dem 55C745 abgespielt und die Lampen mit dem Bild verglichen:

- **Bildrate:** 15, 24, 25, 30, 48, 50 und 60 Bilder pro Sekunde und 120 in 1080p
- **Größe:** 144p bis 4K (2160p)
- **Codec:** H.264, HEVC, VP9, AV1, MPEG-2, VP8, MPEG-4
- **Dynamikumfang:** SDR, HDR10, HLG, BT.2020
- **Format:** 16:9, 1.85, 2:1, 2.35 bis 2.76, 21:9, 32:9, 4:3, 14:9, quadratisch, hochkant, schwarze Balken an vier Seiten, Balken, die sich während des Films ändern

In einigen Fällen ist das frühe Lesen nicht verfügbar. Die Lampen folgen dann dem Bildschirm selbst, 10 bis 20 ms nach ihm: bei 15 Bildern pro Sekunde, bei 480i und 576i mit Zeilensprung und bei allem unter 480p. Bei 1080i mit Zeilensprung bleibt das frühe Lesen erhalten.

### Den Fernseher rooten

Dieses Repository enthält keine Root-Methode. LumaSync TV wurde mit der Arbeit von [**Philiphall6**](https://github.com/Philiphall6) getestet:

- [ghostlock-tcl-T653T01-ROOT](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT): temporärer Root
- [ReSukiSU_AndroidTV_TCL](https://github.com/Philiphall6/ReSukiSU_AndroidTV_TCL): Verwaltung der Root-Zugriffe

Dieses Projekt ist offiziell für den TCL C855 mit Firmware `V643` gedacht. Der hier verwendete 55C745 hat dieselbe Firmware-Version. Lies zuerst die Anleitung und die Warnungen des Projekts.

> [!CAUTION]
> Rooten kann deinen Fernseher abstürzen lassen oder beschädigen, und du kannst die Garantie verlieren. Dieser Root ist nur vorübergehend: Er geht bei jedem Neustart verloren. Bis du den Fernseher wieder rootest, arbeitet LumaSync TV wie [ohne Root](#kompatibilität).

## Erste Schritte

### Voraussetzungen

- Ein kompatibler Fernseher, der per `adb` erreichbar ist: gerootet oder mit dauerhaft aktivem USB-Debugging
- Eine Philips Hue Bridge, die Entertainment-Bereiche unterstützt, im selben Netzwerk wie der Fernseher
- Ein **Entertainment-Bereich**, den du in der Hue-App angelegt hast, mit deinen Lampen dort, wo sie wirklich stehen

### 1. Installieren

Lade die APK aus der [neuesten Version](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/releases/latest) herunter und installiere sie dann von deinem Computer aus:

```sh
adb connect TV_IP:5555
adb install --user current LumaSyncTV-v0.2.0.apk
```

Wird die Verbindung abgelehnt, lies [Fehlerbehebung](#fehlerbehebung).

### 2. Zugriff auf das Bild erlauben

- **Mit Root:** Öffne **LumaSync TV** auf dem Fernseher und erlaube die App dann in deiner Root-Verwaltung.
- **Ohne Root:** Lass USB-Debugging eingeschaltet. Beim ersten Mal fragt der Fernseher, ob Debugging erlaubt werden soll: Diese Anfrage kommt von LumaSync TV selbst, das sich mit dem Fernseher verbindet, auf dem es läuft. Nimm sie an und setze den Haken, damit sie immer zugelassen wird.

### 3. Mit der Bridge koppeln

1. Wähle **Connect**. Wenn du mehrere Bridges hast, nimm deine aus der Liste.
2. Drücke innerhalb einer Minute den runden Knopf auf der Bridge. Das Licht rund um den Bildschirm zeigt die verbleibende Zeit.
3. Prüfe den Entertainment-Bereich in der Leiste, ändere ihn bei Bedarf und wähle dann **Get started**.

Die Synchronisierung startet sofort und danach jedes Mal, wenn du die App öffnest. Das kannst du in den Einstellungen abschalten, ganz rechts in der Leiste.

> [!NOTE]
> Die Schlüssel deiner Bridge bleiben im privaten Speicher der App auf dem Fernseher. Sie stecken nicht in der APK und werden nie woandershin gesendet.

### Selbst kompilieren

Du brauchst macOS oder Linux (x86-64) mit JDK 17, Python 3, clang, `zip`, `curl` und dem Android SDK 34 (Build-Tools 34.0.0). Getestet wurde auf macOS und Ubuntu 22.04. Unter Windows geht es vielleicht mit WSL, das ist aber nicht getestet.

```sh
git clone https://github.com/Jeeesuuus/lumasync-hue-tcl-tv.git
cd lumasync-hue-tcl-tv
./build.sh                           # erstellt build/LumaSyncTV.apk
TV=TV_IP:5555 ./build.sh install     # erstellt und installiert auf dem Fernseher
```

Deine Version wird mit deinem eigenen Schlüssel signiert. Wenn die veröffentlichte Version schon installiert ist, deinstalliere sie zuerst.

## So funktioniert es

```mermaid
flowchart TB
    V["Video"] --> P["Bildverarbeitung des Fernsehers"] --> S["Panel"]
    V -. "frühes Lesen, etwa 0,1 bis 0,2 s voraus" .-> E
    S -. "Lesen des Bildschirms, echte Farben" .-> E
    E["Farb-Engine"] -->|"DTLS, 60 Pakete/s"| B["Hue Bridge"] --> L(("Lampen"))
```

1. **Zwei Lesungen desselben Bildes.** Das Lesen des Bildschirms zeigt, was das Panel wirklich darstellt. Das frühe Lesen sieht das Video, bevor der Fernseher es verarbeitet hat. Die Engine lernt, wie aus dem einen das andere wird, zeitlich und farblich, und prüft das bei jedem Bild. Liegt das frühe Lesen falsch, wird es sofort verworfen, und die Lampen folgen dem Bildschirm.
2. **Pixelmonitor (Root).** Der Displaytreiber kann die Farbe eines einzelnen Pixels melden. Die App bewegt diesen Pixel im Takt des Bildaufbaus an den Rändern entlang und liest mehrere Tausend Punkte pro Sekunde.
3. **Aufnahmedienst (ohne Root).** Die App bittet den Aufnahmedienst des Fernsehers um winzige Bilder von 128 mal 72 Pixeln und nutzt dafür das Debugging-Konto des Fernsehers.
4. **Abtasten der Ränder.** Jede Lampe bekommt einen Streifen am nächsten Rand: 15 % der Höhe oben oder unten, 16 % der Breite an den Seiten. Schwarze Balken werden erkannt und übersprungen.
5. **Übertragung.** Die Farben gehen über die Hue Entertainment API per DTLS an die Bridge.

**Zu DRM und HDCP:** LumaSync TV umgeht oder entfernt keinen Kopierschutz. Die App liest nur verstreute Punkte an den Rändern, macht daraus eine Durchschnittsfarbe pro Lampe und zeichnet nichts auf.

### Aufbau des Projekts

```text
├── build.sh                 Build-Skript, kein Gradle nötig
├── java/app/lumasync/tv/
│   ├── HueEngine.java       Farb-Engine, Zuordnung der Lampen, Selbsttest
│   ├── HueNet.java          Kopplung, Hue-REST-API und DTLS-Übertragung
│   ├── SyncService.java     Threads zum Lesen und Senden
│   ├── Capture.java         Spricht mit dem Aufnahmedienst, ohne Root
│   ├── Adb.java             Kleiner adb-Client, ohne Root
│   └── MainActivity.java    Oberfläche auf dem Fernseher
├── native/
│   ├── pixel.c              Liest die Ränder mit dem Pixelmonitor, mit Root
│   ├── capture.c            Liest die Bilder des Aufnahmedienstes, ohne Root
│   ├── edges.h              Randfarben und Erkennung schwarzer Balken
│   ├── test_edges.c         Testet edges.h
│   ├── test_pixel.c         Testet pixel.c mit einem simulierten Bildschirm
│   └── elf.py               Kleiner Linker, ersetzt das NDK
├── res/                     Bilder, Icons und Texte der App, auf Englisch und Französisch
└── docs/                    Bilder und Übersetzungen dieser Seite
```

### Tests

```sh
# Randfarben und schwarze Balken
clang -O2 -Wall native/test_edges.c -o /tmp/test_edges && /tmp/test_edges

# Pixelleser, mit einem simulierten Bildschirm (ein bis zwei Minuten)
clang -O2 -w native/test_pixel.c -o /tmp/test_pixel -lm && /tmp/test_pixel

# Farb-Engine
javac -encoding UTF-8 -d /tmp/lumasync java/app/lumasync/tv/HueEngine.java
java -ea -cp /tmp/lumasync app.lumasync.tv.HueEngine

# adb-Client, mit einem simulierten Fernseher (nach ./build.sh)
java -ea -cp build/classes app.lumasync.tv.Adb
```

Jeder Test endet mit einer Zeile, in der `OK` steht. Der simulierte Bildschirm ist zufällig, deshalb kann eine Prüfung durch Pech scheitern: Der Test des Pixellesers beginnt dann mit anderen Zahlen von vorn, insgesamt höchstens acht Mal.

## Fehlerbehebung

Beginne mit den Protokollen:

```sh
adb logcat -s LumaSync
```

| Meldung im Protokoll | Bedeutung |
|---|---|
| `pixel monitor, early read` | Bester Modus: frühes Lesen und Lesen des Bildschirms sind beide aktiv |
| `pixel monitor` | Nur Lesen des Bildschirms, die Lampen reagieren etwas später |
| `capture service`, `capture service, early read` | Dieselben zwei Modi, ohne Root |
| `nothing to read` | Es läuft kein Video, das Video ist geschützt und der Fernseher nicht gerootet, oder die App hat keinen Zugriff auf das Bild |
| `pixel monitor stopped` … `this TV has none` | Der Pixelmonitor funktioniert auf diesem Fernseher nicht. Die App wechselt zum Aufnahmedienst |
| `waiting: another app controls the lights` | Eine Hue Sync Box oder eine andere App nutzt gerade die Lampen. LumaSync TV übernimmt, sobald sie aufhört |
| `reconnecting...` | Die Bridge ist nicht erreichbar oder beendet noch die vorige Sitzung |
| `access removed`, `area deleted` | Die Bridge kennt LumaSync TV nicht mehr, oder der Bereich wurde in der Hue-App gelöscht. Die App sagt, was zu tun ist |

<details>
<summary><b>Der Computer kann sich nicht mit dem Fernseher verbinden</b></summary>

Bei manchen Fernsehern, zum Beispiel dem 65Q7D Pro und dem 65C8L, öffnet USB-Debugging allein den Port 5555 nicht. Schalte in den Entwickleroptionen **Debugging über WLAN** ein, starte die Kopplung eines Geräts und nutze dann den Code und die Ports, die der Fernseher anzeigt:

```sh
adb pair TV_IP:PAIRING_PORT
adb connect TV_IP:CONNECTION_PORT
adb tcpip 5555
adb connect TV_IP:5555
```

Ohne Root nutzt auch LumaSync TV den Port 5555. Wenn ein Neustart ihn schließt, wiederhole diese Schritte.
</details>

<details>
<summary><b>Die Lampen reagieren gar nicht</b></summary>

- Prüfe, ob der Fernseher noch gerootet ist: Ein temporärer Root geht bei jedem Neustart verloren. Die App zeigt das oben auf dem Bildschirm an.
- Prüfe, ob LumaSync TV in deiner Root-Verwaltung erlaubt ist.
- Ohne Root: Prüfe, ob USB-Debugging eingeschaltet ist, ob du die Anfrage des Fernsehers angenommen hast (öffne LumaSync TV erneut, um sie wieder zu sehen) und ob das Video nicht geschützt ist.
- Beende jede andere App und jedes andere Gerät, das sich mit der Bridge synchronisiert. Sie nimmt immer nur eine Sync-Sitzung an.
</details>

<details>
<summary><b>Die App meldet „Lights already in use“</b></summary>

Eine Hue Sync Box oder die Hue-Sync-App auf einem Computer steuert dieselben Lampen. Beende sie: LumaSync TV übernimmt dann von selbst. Bis dahin steht der Sync-Status auf **Waiting**.
</details>

<details>
<summary><b>Die App meldet „This TV isn't supported“</b></summary>

Weder der Pixelmonitor noch der Aufnahmedienst funktioniert auf diesem Fernseher. Bitte [eröffne ein Issue](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/issues) mit Modell, Firmware-Version und den Protokollen.
</details>

<details>
<summary><b>Die Synchronisierung kommt nicht von selbst zurück</b></summary>

- Öffne LumaSync TV nach einem Neustart des Fernsehers einmal: Beim Hochfahren startet nichts die App. Wenn dein Root nur vorübergehend ist, roote den Fernseher zuerst neu. Beim Standby ist das anders: Die Synchronisierung kommt zurück, wenn du den Fernseher einschaltest.
- Ohne Root können TCL-Fernseher Android auch daran hindern, eine abgestürzte App neu zu starten. Öffne sie wieder, oder suche in der Sicherheits-App von TCL nach **Permission Shield** und dann **Auto Launch Permission**. Dieses Menü wurde auf dem Testgerät nicht ausprobiert.
</details>

<details>
<summary><b>Die App findet die Bridge nicht</b></summary>

- Prüfe, ob die Bridge eingeschaltet und im selben Netzwerk wie der Fernseher ist.
- Wähle **Enter address** und gib die Adresse der Bridge ein. Du findest sie in der Hue-App, in den Einstellungen der Bridge.
</details>

<details>
<summary><b>Die Lampen sind zu früh oder zu spät</b></summary>

Die App sendet die Farben 75 ms, bevor der Bildschirm sie zeigt, um die Verzögerung der Bridge und der Lampen auszugleichen. Mit einem gerooteten Fernseher kannst du das ändern, während ein Video läuft: Nimm eine höhere Zahl, wenn die Lampen zu spät sind, und eine kleinere, wenn sie zu früh sind.

```sh
adb shell "su -c 'am startservice --user 0 -n app.lumasync.tv/.SyncService --ei lightLead 75'"
```

Auch der Stil zählt: **Game** ist am schnellsten, **Comfort** und **Relax** sind absichtlich langsam.
</details>

## Bekannte Einschränkungen

- Von einer Person getestet, auf einem einzigen Fernsehermodell.
- Die App akzeptiert das Zertifikat der Bridge, ohne es zu prüfen. Nutze sie in einem Netzwerk, dem du vertraust.
- Wenn ein Video mit 24 oder 25 Bildern pro Sekunde startet, folgen die Lampen bis zu einer halben Sekunde lang dem Bildschirm, bevor das frühe Lesen übernimmt.
- Nach mehreren Videos, die gleich nach dem Öffnen wieder geschlossen wurden, zeigt das Testgerät leichte Videos (SDR, bis 1080p und 30 Bilder pro Sekunde) über seinen Grafikchip. Das frühe Lesen sieht dort nichts. Die Lampen folgen dann dem Bildschirm, 10 bis 20 ms nach ihm, bis der Fernseher neu startet.
- Dunkelgraue statt schwarze Balken hinterlassen ein schwaches Leuchten.
- Dolby Vision funktioniert, aber seine Farben wurden nicht abgestimmt.

## Mitmachen

Issues und Pull Requests sind willkommen. Am nützlichsten sind im Moment:

- **Kompatibilitätsberichte** zu anderen TCL-Modellen: Modell, Firmware-Version, Root-Methode und was in den Protokollen steht
- **Übersetzungen** der Oberfläche: Übersetze `res/values/strings.xml` nach `res/values-<language code>/strings.xml` und füge die Sprache dann in `MainActivity.java` zum Einstellungsmenü hinzu
- **Rückmeldungen zu Streaming-Apps**, die nicht unter [Kompatibilität](#kompatibilität) stehen
- **Rückmeldungen zu HDMI-Geräten**: Konsolen, Player, TV-Boxen, Computer, 120 Hz und VRR

Wenn du eine Frage hast oder deine Ergebnisse teilen möchtest, komm auf den [Discord-Server](https://discord.gg/dEUrHhsntb).

Entferne die Adresse deiner Bridge, deine Schlüssel und die Namen deiner Räume, bevor du Protokolle oder Screenshots veröffentlichst.

## Entwicklung

Erstellt und gepflegt von [@Jeeesuuus](https://github.com/Jeeesuuus).

## Danksagung

- [Philiphall6](https://github.com/Philiphall6) für den TCL-Root und die Root-Verwaltung, die bei den Tests verwendet wurden
- [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture) für die Notizen zum Aufnahmedienst von MediaTek, auf denen der Modus ohne Root beruht
- [Clean Your TV](https://github.com/Gathin23/cleanyourtv) für das Verzeichnis der TCL-Modelle
- [Bouncy Castle](https://www.bouncycastle.org/) für DTLS. Es behält seine eigene Lizenz, siehe [THIRD_PARTY_NOTICES.txt](../../THIRD_PARTY_NOTICES.txt).

## Lizenz

Veröffentlicht unter der [MIT-Lizenz](../../LICENSE).

LumaSync TV ist ein unabhängiges Projekt. Es ist weder mit Signify, Philips, TCL, MediaTek, Google, einem Streaming-Dienst oder den Autoren der Root-Werkzeuge verbunden noch von ihnen unterstützt. „Philips Hue“ und die anderen Produktnamen sind Marken ihrer Eigentümer und werden hier nur genannt, um die Kompatibilität zu beschreiben.
