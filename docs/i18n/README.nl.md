<p align="center">
  <img src="../banner.png" alt="LumaSync TV: de kleuren aan de rand van het beeld lopen door op de muur achter de tv" width="100%">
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
  <a href="README.it.md">Italiano</a> •
  <a href="README.pt-BR.md">Português</a> •
  <b>Nederlands</b><br>
  <a href="README.pl.md">Polski</a> •
  <a href="README.tr.md">Türkçe</a> •
  <a href="README.ru.md">Русский</a> •
  <a href="README.ja.md">日本語</a> •
  <a href="README.ko.md">한국어</a> •
  <a href="README.zh-CN.md">简体中文</a><br>
  <sub>Vertaald uit de Engelse versie, die als eerste wordt bijgewerkt. Correcties zijn welkom.</sub>
</p>

---

<p align="center">
  <b>Synchroniseert Philips Hue-lampen met het beeld, volledig op een TCL-tv met Android TV.</b><br>
  Met root volgt de app ook streaming met DRM-beveiliging (Netflix, Disney+, HBO Max en meer)<br>
  en HDMI-apparaten zoals consoles, spelers en tv-boxen, terwijl HDCP aan blijft.
</p>

<p align="center">
  <a href="#functies">Functies</a> •
  <a href="#schermafbeeldingen">Schermafbeeldingen</a> •
  <a href="#compatibiliteit">Compatibiliteit</a> •
  <a href="#aan-de-slag">Aan de slag</a> •
  <a href="#zo-werkt-het">Zo werkt het</a> •
  <a href="#problemen-oplossen">Problemen oplossen</a> •
  <a href="#bijdragen">Bijdragen</a>
</p>

---

LumaSync TV leest het beeld op je tv en stuurt bijpassende kleuren naar je Hue-lampen, ongeveer 60 keer per seconde. Elke lamp zet het deel van het beeld voort waar hij naast staat, zodat het beeld op de muur lijkt door te lopen.

Alles draait op de tv zelf. Je hoeft geen computer aan te laten staan en geen HDMI-box te kopen.

<p align="center">
  <img src="../app-wave.webp" alt="Sync aanzetten: een golf van kleur vertrekt vanaf de aan-knop en brengt het zwart-witte landschap tot leven" width="720">
</p>

> [!WARNING]
> LumaSync TV is tot nu toe getest op **één tv: de TCL 55C745, versie X2**. Er zijn meer TCL-modellen met dezelfde chip, maar daarop is LumaSync TV niet geprobeerd. Root is nodig voor beveiligde video en voor de beste timing. Lees [Compatibiliteit](#compatibiliteit) voordat je begint.

## Functies

- **Lampen gelijk met het beeld.** De app leest de video voordat de tv klaar is met de verwerking en stuurt elke kleur iets eerder, om de vertraging van de lampen op te vangen. Op de testtv veranderen de lampen binnen enkele honderdsten van een seconde van het scherm.
- **Werkt met inhoud met DRM-beveiliging (root).** In programma's die het scherm opnemen, is beveiligde video meestal zwart. LumaSync TV leest in plaats daarvan de kleuren aan de rand van het uiteindelijke beeld, dus je lampen blijven de film volgen, in welke app dan ook.
- **Werkt met HDMI-apparaten, ook met HDCP (root).** Je lampen volgen wat er op de tv is aangesloten: spelconsole, blu-rayspeler, tv-box of computer.
- **Kleuren die kloppen met de rand.** Elke lamp volgt de dichtstbijzijnde rand van het beeld, op basis van de posities die je in de Hue-app hebt ingesteld.
- **Alle gangbare formaten.** 15 tot 60 beelden per seconde, en 120 in 1080p, van 144p tot 4K, standaard en HDR, met zwarte balken boven, aan de zijkanten of rondom. Zie [Geteste formaten](#geteste-formaten).
- **Echt donker als het beeld donker is.** Bij een zwart scherm gaan de lampen uit.
- **Koppelen op de tv.** De app vindt je Hue Bridge. Druk op de knop, kies een entertainmentruimte en je bent klaar.
- **Lampen uit met de tv.** Zet je de tv uit, dan gaan ook de lampen in je entertainmentruimte uit. Ze komen terug met het beeld.
- **Gemaakt voor de afstandsbediening.** Eén balk voor alles: zeven stijlen, de helderheid en je entertainmentruimtes.
- **Klein en zelfstandig.** Gewoon Java en een beetje C. Geen Gradle, geen NDK, geen cloud en geen telemetrie.

> [!NOTE]
> De app volgt de taal van de tv (Frans, en overal anders Engels), of de taal die je in de instellingen kiest.

## Schermafbeeldingen

| Welkom | Koppelen |
|---|---|
| <img src="../app-welcome.jpg" alt="Eerste start: een zwart-wit landschap en de knop Connect"> | <img src="../app-pairing.jpg" alt="Wachten op de knop van de bridge: het licht rond het scherm toont de resterende tijd"> |
| **Klaar** | **Instellingen** |
| <img src="../app-ready.jpg" alt="Bridge verbonden: het landschap krijgt kleur en de lampen zijn klaar"> | <img src="../app-menu.jpg" alt="Stijlmenu geopend boven de instellingenbalk"> |

De namen van de bridge en de kamers zijn voorbeelden.

## Compatibiliteit

| Tv | Met root | Zonder root |
|---|---|---|
| **TCL 55C745, versie X2**<br>Android 14, `V8-T653T01-LF1V643` | ✅ Getest, met GhostLock + ReSukiSU | ✅ Getest |
| TCL 55C7K, 55C7L en C8L | ❔ Niet getest | ❔ Niet getest, zeer waarschijnlijk: [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture) of [Universal Ambient Light](https://github.com/vasmarfas/universal-ambient-light) leest daar het beeld al via dezelfde dienst |
| [TCL-modellen met dezelfde chip](#tcl-modellen-met-dezelfde-chip) | ❔ Niet getest | ❔ Niet getest, waarschijnlijk |
| TCL C745 en C845, versie X1 | ❌ Andere chip, werkt naar verwachting niet | ❌ Andere chip, werkt naar verwachting niet |
| Andere merken | ❔ Niet getest, werkt waarschijnlijk niet zonder aanpassing | ❔ Niet getest, werkt waarschijnlijk niet zonder aanpassing |

**Controleer je tv voordat je installeert.** Open **Instellingen > Systeem > Over**. Je hebt Android 14 nodig en een firmwareversie die begint met `V8-T653T01` of `V8-0012T01`. Noord-Amerikaanse modellen hebben `T02` in plaats van `T01`, en de C8L heeft `V8-0015T01`. De modelnaam is niet genoeg: TCL verkocht de C745 en de C845 met twee verschillende chips, en alleen de versie X2 heeft de juiste.

| Bron | Met root | Zonder root |
|---|---|---|
| YouTube, Twitch, Molotov en andere onbeveiligde video, standaard en HDR | ✅ Werkt | ✅ Werkt, lampen iets later |
| Netflix, Disney+, HBO Max, Prime Video, Apple TV, Canal+, Paramount+ (met DRM-beveiliging) | ✅ Werkt | ❌ Lampen blijven uit |
| Crunchyroll en andere beveiligde apps | ❔ Zou hetzelfde moeten werken, niet geprobeerd | ❌ Lampen blijven uit |
| HDMI-apparaten, ook met HDCP | ✅ Werkt. Getest met een PlayStation 5 in 4K 60 Hz HDR, HDCP 2.2 aan | ❔ Niet getest |
| HDMI op 120 Hz of met VRR | ❔ Niet getest | ❔ Niet getest |

LumaSync TV gebruikt twee onderdelen die in tv's met een MediaTek-chip zitten: de pixelmonitor van de schermdriver (met root) en de opnamedienst (zonder root). De app vraagt ze alleen om kleuren en verandert geen enkele instelling van de tv. De zekerste controle: installeer de app, start een video en bekijk de [logs](#problemen-oplossen).

De kleuren zijn afgesteld op de 55C745. Op een ander paneel kunnen ze iets feller of iets fletser lijken.

### TCL-modellen met dezelfde chip

Meldingen van eigenaars van precies deze modellen tonen dezelfde chip als de 55C745, en Android 14. LumaSync TV is op geen van deze modellen geprobeerd, dus [jouw melding](#bijdragen) zou helpen.

| Serie | Modellen |
|---|---|
| C765, C805, C845, C855, C89 | 55C765X1, 50C805, 55C805, 55C845X2, 75C845X2, 65C855, 85C89B, 65C89K |
| C6K, C7K, C8K | 55C6K, 65C6K, 85C6K, 55C61K, 50C7K, 55C7K, 65C7K, 50C71K, 55C69K, 75C81K, 85C81K |
| C7L, RM7L | 55C7L, 65C7L, 85RM7L |
| Q6C, Q7C, Q7D, QM8B, T8C | 55Q6C, 65Q6C, 98Q6C, 65Q7C, 55Q7D Pro, 65Q7D Pro, 50QM8B, 55QM8B, 85QM8B, 55T8C, 65T8C |
| P745, P8K, P8L, MQLED80 | 98P745, 55P8K, 65P8L, 65P89L, 65MQLED80 |
| Noord-Amerika | 55QM751G, 75QM751G, 65QM7K, 75QM8K, 55Q77K, 75T7, 55A400U (dezelfde chip, andere firmware) |

Andere maten hebben vaak dezelfde chip, maar niet altijd: de 55P8K heeft hem, de 75P8K niet. Sommige modellen lijken erop maar hebben een andere chip, dus die werken naar verwachting niet: 55C645, 55C655, 55C6KS, 55C735, 65C735, 65C935, 55P6K, 55P7K, 75P8K, 55Q651G, 55Q750G, 55QM5K.

Bronnen: de inventaris van [Clean Your TV](https://github.com/Gathin23/cleanyourtv/blob/main/examples/README.md), en het [rootproject](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT/issues) voor de 65C855 en de 98P745.

### Geteste formaten

Ongeveer 110 zelfgemaakte testvideo's zijn op de 55C745 afgespeeld, en de lampen zijn met het beeld vergeleken:

- **Beeldsnelheid:** 15, 24, 25, 30, 48, 50 en 60 beelden per seconde, en 120 in 1080p
- **Grootte:** 144p tot 4K (2160p)
- **Codec:** H.264, HEVC, VP9, AV1, MPEG-2, VP8, MPEG-4
- **Dynamisch bereik:** SDR, HDR10, HLG, BT.2020
- **Vorm:** 16:9, 1.85, 2:1, 2.35 tot 2.76, 21:9, 32:9, 4:3, 14:9, vierkant, verticaal, zwarte balken aan vier kanten, balken die tijdens de film veranderen

In enkele gevallen is de vroege uitlezing niet beschikbaar en volgen de lampen het scherm zelf, 10 tot 20 ms erachter: 15 beelden per seconde, interlaced 480i en 576i, en alles kleiner dan 480p. Interlaced 1080i houdt de vroege uitlezing.

### De tv rooten

Deze repository bevat geen rootmethode. LumaSync TV is getest met het werk van [**Philiphall6**](https://github.com/Philiphall6):

- [ghostlock-tcl-T653T01-ROOT](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT): tijdelijke root
- [ReSukiSU_AndroidTV_TCL](https://github.com/Philiphall6/ReSukiSU_AndroidTV_TCL): beheer van roottoegang

Dat project is officieel bedoeld voor de TCL C855 met firmware `V643`. De 55C745 die hier is gebruikt, heeft dezelfde firmwareversie. Lees eerst de instructies en waarschuwingen van dat project.

> [!CAUTION]
> Rooten kan je tv laten crashen of beschadigen en kan de garantie laten vervallen. Deze root is tijdelijk: hij verdwijnt bij elke herstart. Tot je de tv opnieuw root, werkt LumaSync TV zoals [zonder root](#compatibiliteit).

## Aan de slag

### Vereisten

- Een compatibele tv, bereikbaar met `adb`: geroot, of met USB-foutopsporing die aan blijft staan
- Een Philips Hue Bridge die entertainmentruimtes ondersteunt, op hetzelfde netwerk als de tv
- Een **entertainmentruimte** die je in de Hue-app hebt gemaakt, met je lampen op hun echte plek

### 1. Installeren

Download de APK van de [nieuwste versie](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/releases/latest) en installeer die vanaf je computer:

```sh
adb connect TV_IP:5555
adb install --user current LumaSyncTV-v0.2.0.apk
```

Wordt de verbinding geweigerd, zie dan [Problemen oplossen](#problemen-oplossen).

### 2. Toegang geven tot het beeld

- **Met root:** open **LumaSync TV** op de tv en sta de app toe in je rootbeheer.
- **Zonder root:** laat USB-foutopsporing aanstaan. De eerste keer vraagt de tv of foutopsporing is toegestaan: die vraag komt van LumaSync TV zelf, dat verbinding maakt met de tv waarop het draait. Accepteer de vraag en vink het vakje aan om dit altijd toe te staan.

### 3. Koppelen met je bridge

1. Kies **Connect**. Heb je meerdere bridges, kies dan de jouwe in de lijst.
2. Druk binnen een minuut op de ronde knop van de bridge. Het licht rond het scherm toont de resterende tijd.
3. Controleer de entertainmentruimte in de balk, verander die als dat nodig is en kies dan **Get started**.

De synchronisatie start meteen, en start opnieuw elke keer dat je de app opent. Je kunt dat uitzetten in de instellingen, helemaal rechts in de balk.

> [!NOTE]
> De sleutels van je bridge blijven in de privéopslag van de app op de tv. Ze zitten niet in de APK en worden nooit ergens anders naartoe gestuurd.

### Zelf compileren

Je hebt macOS of Linux (x86-64) nodig, met JDK 17, Python 3, clang, `zip`, `curl` en Android SDK 34 (build-tools 34.0.0). Het compileren is getest op macOS en Ubuntu 22.04. Op Windows werkt WSL misschien, maar dat is niet getest.

```sh
git clone https://github.com/Jeeesuuus/lumasync-hue-tcl-tv.git
cd lumasync-hue-tcl-tv
./build.sh                           # maakt build/LumaSyncTV.apk
TV=TV_IP:5555 ./build.sh install     # maakt en installeert op de tv
```

Jouw versie wordt ondertekend met je eigen sleutel. Is de uitgebrachte versie al geïnstalleerd, verwijder die dan eerst.

## Zo werkt het

```mermaid
flowchart TB
    V["Video"] --> P["Beeldverwerking van de tv"] --> S["Paneel"]
    V -. "vroege uitlezing, ongeveer 0,1 tot 0,2 s vooraf" .-> E
    S -. "schermuitlezing, echte kleuren" .-> E
    E["Kleurengine"] -->|"DTLS, 60 pakketten/s"| B["Hue Bridge"] --> L(("Lampen"))
```

1. **Twee uitlezingen van hetzelfde beeld.** De schermuitlezing toont wat het paneel echt weergeeft. De vroege uitlezing ziet de video voordat de tv die heeft verwerkt. De engine leert hoe de ene in de andere overgaat, in tijd en in kleur, en controleert dat bij elk beeld. Klopt de vroege uitlezing niet, dan wordt die meteen losgelaten en volgen de lampen het scherm.
2. **Pixelmonitor (root).** De schermdriver kan de kleur van één pixel doorgeven. De app beweegt die pixel langs de randen, in de maat van de beeldopbouw, en leest enkele duizenden punten per seconde.
3. **Opnamedienst (zonder root).** De app vraagt de opnamedienst van de tv om piepkleine beelden van 128 bij 72 pixels, via het eigen foutopsporingsaccount van de tv.
4. **Randen aflezen.** Elke lamp krijgt een strook langs de dichtstbijzijnde rand: 15% van de hoogte boven of onder, 16% van de breedte aan de zijkanten. Zwarte balken worden herkend en overgeslagen.
5. **Versturen.** De kleuren gaan via de Hue Entertainment API, over DTLS, naar de bridge.

**Over DRM en HDCP:** LumaSync TV omzeilt of verwijdert geen kopieerbeveiliging. De app leest alleen verspreide punten langs de randen, maakt daar één gemiddelde kleur per lamp van en neemt niets op.

### Opbouw van het project

```text
├── build.sh                 Buildscript, geen Gradle nodig
├── java/app/lumasync/tv/
│   ├── HueEngine.java       Kleurengine, toewijzing van lampen, zelftest
│   ├── HueNet.java          Koppelen, Hue REST API en versturen via DTLS
│   ├── SyncService.java     Threads voor lezen en versturen
│   ├── Capture.java         Praat met de opnamedienst, zonder root
│   ├── Adb.java             Kleine adb-client, zonder root
│   └── MainActivity.java    Interface op de tv
├── native/
│   ├── pixel.c              Leest de randen met de pixelmonitor, met root
│   ├── capture.c            Leest de beelden van de opnamedienst, zonder root
│   ├── edges.h              Randkleuren en herkenning van zwarte balken
│   ├── test_edges.c         Test edges.h
│   ├── test_pixel.c         Test pixel.c met een gesimuleerd scherm
│   └── elf.py               Kleine linker, vervangt de NDK
├── res/                     Afbeeldingen, iconen en teksten van de app (Engels en Frans)
└── docs/                    Afbeeldingen en vertalingen van deze pagina
```

### Tests

```sh
# Randkleuren en zwarte balken
clang -O2 -Wall native/test_edges.c -o /tmp/test_edges && /tmp/test_edges

# Pixellezer, met een gesimuleerd scherm (een minuut of twee)
clang -O2 -w native/test_pixel.c -o /tmp/test_pixel -lm && /tmp/test_pixel

# Kleurengine
javac -encoding UTF-8 -d /tmp/lumasync java/app/lumasync/tv/HueEngine.java
java -ea -cp /tmp/lumasync app.lumasync.tv.HueEngine

# adb-client, met een gesimuleerde tv (na ./build.sh)
java -ea -cp build/classes app.lumasync.tv.Adb
```

Elke test eindigt met een regel waarin `OK` staat. Het gesimuleerde scherm is willekeurig, dus een controle kan door toeval mislukken: de test van de pixellezer begint dan opnieuw met andere getallen, in totaal hooguit acht keer.

## Problemen oplossen

Begin met de logs:

```sh
adb logcat -s LumaSync
```

| Logbericht | Betekenis |
|---|---|
| `pixel monitor, early read` | Beste modus: vroege uitlezing en schermuitlezing zijn allebei actief |
| `pixel monitor` | Alleen schermuitlezing, dus de lampen reageren iets later |
| `capture service`, `capture service, early read` | Dezelfde twee modi, zonder root |
| `nothing to read` | Er speelt niets, de video is beveiligd en de tv is niet geroot, of de app heeft geen toegang tot het beeld |
| `pixel monitor stopped` … `this TV has none` | De pixelmonitor werkt niet op deze tv. De app schakelt over op de opnamedienst |
| `waiting: another app controls the lights` | Een Hue Sync Box of een andere app gebruikt de lampen. LumaSync TV neemt het over zodra die stopt |
| `reconnecting...` | De bridge is niet bereikbaar of sluit de vorige sessie nog af |
| `access removed`, `area deleted` | De bridge kent LumaSync TV niet meer, of de ruimte is verwijderd in de Hue-app. De app zegt wat je moet doen |

<details>
<summary><b>De computer kan geen verbinding maken met de tv</b></summary>

Op sommige tv's, zoals de 65Q7D Pro en de 65C8L, opent USB-foutopsporing alleen poort 5555 niet. Zet **Draadloze foutopsporing** aan in de ontwikkelaarsopties, begin een apparaat te koppelen en gebruik dan de code en de poorten die de tv toont:

```sh
adb pair TV_IP:PAIRING_PORT
adb connect TV_IP:CONNECTION_PORT
adb tcpip 5555
adb connect TV_IP:5555
```

Zonder root gebruikt LumaSync TV ook poort 5555. Sluit een herstart die poort, doe dit dan opnieuw.
</details>

<details>
<summary><b>De lampen reageren helemaal niet</b></summary>

- Controleer of de tv nog geroot is: een tijdelijke root verdwijnt bij elke herstart. De app meldt dat boven aan het scherm.
- Controleer of LumaSync TV is toegestaan in je rootbeheer.
- Zonder root: controleer of USB-foutopsporing aanstaat, of je de vraag van de tv hebt geaccepteerd (open LumaSync TV opnieuw om die weer te zien) en of de video niet beveiligd is.
- Stop elke andere app of elk ander apparaat dat met de bridge synchroniseert. De bridge accepteert maar één syncsessie tegelijk.
</details>

<details>
<summary><b>De app zegt "Lights already in use"</b></summary>

Een Hue Sync Box, of de Hue Sync-app op een computer, bestuurt dezelfde lampen. Stop die: LumaSync TV neemt het vanzelf over. Tot dan is de syncstatus **Waiting**.
</details>

<details>
<summary><b>De app zegt "This TV isn't supported"</b></summary>

De pixelmonitor en de opnamedienst werken allebei niet op deze tv. [Open een issue](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/issues) met het model, de firmwareversie en de logs.
</details>

<details>
<summary><b>De synchronisatie komt niet vanzelf terug</b></summary>

- Open LumaSync TV één keer nadat de tv opnieuw is opgestart: niets start de app bij het opstarten van de tv. Is je root tijdelijk, root de tv dan eerst opnieuw. Stand-by is anders: de synchronisatie komt terug als je de tv aanzet.
- Zonder root kunnen TCL-tv's ook voorkomen dat Android een gecrashte app opnieuw start. Open de app opnieuw, of zoek in de beveiligingsapp van TCL naar **Permission Shield** en dan **Auto Launch Permission**. Dit menu is niet geprobeerd op de testtv.
</details>

<details>
<summary><b>De app vindt de bridge niet</b></summary>

- Controleer of de bridge aanstaat en op hetzelfde netwerk zit als de tv.
- Kies **Enter address** en typ het adres van de bridge. Je vindt het in de Hue-app, bij de instellingen van de bridge.
</details>

<details>
<summary><b>De lampen zijn te vroeg of te laat</b></summary>

De app stuurt kleuren 75 ms voordat het scherm ze toont, om de vertraging van de bridge en de lampen op te vangen. Met een geroote tv kun je dit aanpassen terwijl er een video speelt: gebruik een hoger getal als de lampen te laat zijn, een lager getal als ze te vroeg zijn.

```sh
adb shell "su -c 'am startservice --user 0 -n app.lumasync.tv/.SyncService --ei lightLead 75'"
```

De stijl telt ook mee: **Game** is het snelst, **Comfort** en **Relax** zijn met opzet traag.
</details>

## Bekende beperkingen

- Getest door één persoon, op één tv-model.
- De app accepteert het certificaat van de bridge zonder het te controleren. Gebruik de app op een netwerk dat je vertrouwt.
- Als een video start met 24 of 25 beelden per seconde, volgen de lampen hooguit een halve seconde het scherm voordat de vroege uitlezing het overneemt.
- Na meerdere video's die meteen na het openen zijn gesloten, toont de testtv lichte video (SDR, tot 1080p en 30 beelden per seconde) via zijn grafische chip. De vroege uitlezing ziet daar niets, dus volgen de lampen het scherm, 10 tot 20 ms erachter, tot de tv opnieuw opstart.
- Donkergrijze balken, in plaats van zwarte, laten een zwakke gloed achter.
- Dolby Vision werkt, maar de kleuren ervan zijn niet afgesteld.

## Bijdragen

Issues en pull requests zijn welkom. Het nuttigst op dit moment:

- **Meldingen over compatibiliteit** van andere TCL-modellen: model, firmwareversie, rootmethode en wat de logs zeggen
- **Vertalingen** van de interface: vertaal `res/values/strings.xml` naar `res/values-<language code>/strings.xml` en voeg de taal toe aan het instellingenmenu in `MainActivity.java`
- **Ervaringen met streamingapps** die niet bij [Compatibiliteit](#compatibiliteit) staan
- **Ervaringen met HDMI-apparaten**: consoles, spelers, tv-boxen, computers, 120 Hz en VRR

Wil je een vraag stellen of je resultaten delen, kom dan naar de [Discord-server](https://discord.gg/dEUrHhsntb).

Verwijder het adres van je bridge, je sleutels en de namen van je kamers voordat je logs of schermafbeeldingen plaatst.

## Auteur

Gemaakt en onderhouden door [@Jeeesuuus](https://github.com/Jeeesuuus).

## Met dank aan

- [Philiphall6](https://github.com/Philiphall6), voor de TCL-root en het rootbeheer die tijdens het testen zijn gebruikt
- [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture), voor de aantekeningen over de opnamedienst van MediaTek, waarop de modus zonder root steunt
- [Clean Your TV](https://github.com/Gathin23/cleanyourtv), voor de inventaris van TCL-modellen
- [Bouncy Castle](https://www.bouncycastle.org/), voor DTLS. Het behoudt zijn eigen licentie, zie [THIRD_PARTY_NOTICES.txt](../../THIRD_PARTY_NOTICES.txt).

## Licentie

Uitgebracht onder de [MIT-licentie](../../LICENSE).

LumaSync TV is een onafhankelijk project. Het is niet verbonden met of goedgekeurd door Signify, Philips, TCL, MediaTek, Google, een streamingdienst of de makers van de roottools. "Philips Hue" en de andere productnamen zijn merken van hun eigenaars en worden hier alleen gebruikt om de compatibiliteit te beschrijven.
