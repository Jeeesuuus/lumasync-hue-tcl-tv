<p align="center">
  <img src="../banner.png" alt="LumaSync TV: kolory z krawędzi obrazu przechodzą na ścianę za telewizorem" width="100%">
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
  <a href="README.nl.md">Nederlands</a><br>
  <b>Polski</b> •
  <a href="README.tr.md">Türkçe</a> •
  <a href="README.ru.md">Русский</a> •
  <a href="README.ja.md">日本語</a> •
  <a href="README.ko.md">한국어</a> •
  <a href="README.zh-CN.md">简体中文</a><br>
  <sub>Przetłumaczono z wersji angielskiej, która jest aktualizowana jako pierwsza. Poprawki są mile widziane.</sub>
</p>

---

<p align="center">
  <b>Synchronizuje światła Philips Hue z obrazem, w całości na telewizorze TCL z Android TV.</b><br>
  Z rootem podąża też za streamingiem chronionym DRM (Netflix, Disney+, HBO Max i inne)<br>
  oraz za urządzeniami HDMI, takimi jak konsole, odtwarzacze i przystawki TV, przy włączonym HDCP.
</p>

<p align="center">
  <a href="#funkcje">Funkcje</a> •
  <a href="#zrzuty-ekranu">Zrzuty ekranu</a> •
  <a href="#zgodność">Zgodność</a> •
  <a href="#pierwsze-kroki">Pierwsze kroki</a> •
  <a href="#jak-to-działa">Jak to działa</a> •
  <a href="#rozwiązywanie-problemów">Rozwiązywanie problemów</a> •
  <a href="#współtworzenie">Współtworzenie</a>
</p>

---

LumaSync TV odczytuje obraz wyświetlany na telewizorze i wysyła pasujące kolory do Twoich świateł Hue, około 60 razy na sekundę. Każde światło przedłuża fragment obrazu, obok którego stoi, więc obraz zdaje się rozlewać na ścianę.

Wszystko działa na samym telewizorze. Nie trzeba zostawiać włączonego komputera ani kupować przystawki HDMI.

<p align="center">
  <img src="../app-wave.webp" alt="Włączanie synchronizacji: fala koloru rozchodzi się od przycisku zasilania i ożywia czarno-biały krajobraz" width="720">
</p>

> [!WARNING]
> Do tej pory LumaSync TV sprawdzono tylko na **jednym telewizorze: TCL 55C745 w wersji X2**. Inne modele TCL mają ten sam układ, ale LumaSync TV nie była na nich uruchamiana. Root jest potrzebny do chronionych filmów i do najlepszej synchronizacji. Zanim zaczniesz, przeczytaj [Zgodność](#zgodność).

## Funkcje

- **Światła w rytmie obrazu.** Aplikacja odczytuje wideo, zanim telewizor skończy je przetwarzać, i wysyła każdy kolor trochę wcześniej, żeby wyrównać opóźnienie świateł. Na telewizorze testowym światła zmieniają się w odstępie kilku setnych sekundy od ekranu.
- **Działa z treściami chronionymi DRM (root).** W narzędziach przechwytujących ekran chronione wideo zwykle jest czarne. LumaSync TV odczytuje zamiast tego kolory na krawędzi końcowego obrazu, więc światła dalej podążają za filmem, niezależnie od aplikacji.
- **Działa z urządzeniami HDMI, także z HDCP (root).** Światła podążają za tym, co jest podłączone do telewizora: konsolą, odtwarzaczem Blu-ray, przystawką TV lub komputerem.
- **Kolory wierne krawędziom.** Każde światło podąża za najbliższą krawędzią obrazu, według pozycji ustawionych w aplikacji Hue.
- **Wszystkie popularne formaty.** Od 15 do 60 obrazów na sekundę, a w 1080p także 120, od 144p do 4K, standard i HDR, z czarnymi pasami u góry, po bokach lub dookoła. Zobacz [Sprawdzone formaty](#sprawdzone-formaty).
- **Naprawdę ciemno, gdy obraz jest ciemny.** Przy czarnym ekranie światła gasną.
- **Parowanie na telewizorze.** Aplikacja sama znajduje Hue Bridge. Naciśnij jego przycisk, wybierz strefę rozrywki i gotowe.
- **Światła gasną razem z telewizorem.** Gdy wyłączysz telewizor, zgasną też światła w strefie rozrywki. Wracają razem z obrazem.
- **Interfejs wygodny dla pilota.** Jeden pasek do wszystkiego: siedem stylów, jasność i strefy rozrywki.
- **Mała i samodzielna.** Zwykła Java i odrobina C. Bez Gradle, bez NDK, bez chmury i bez telemetrii.

> [!NOTE]
> Aplikacja używa języka telewizora (francuskiego, a w pozostałych przypadkach angielskiego) albo języka wybranego w jej ustawieniach.

## Zrzuty ekranu

| Powitanie | Parowanie |
|---|---|
| <img src="../app-welcome.jpg" alt="Pierwsze uruchomienie: czarno-biały krajobraz i przycisk Connect"> | <img src="../app-pairing.jpg" alt="Oczekiwanie na przycisk mostka: światło wokół ekranu pokazuje pozostały czas"> |
| **Gotowe** | **Ustawienia** |
| <img src="../app-ready.jpg" alt="Mostek połączony: krajobraz nabiera kolorów, a światła są gotowe"> | <img src="../app-menu.jpg" alt="Menu stylów otwarte nad paskiem ustawień"> |

Nazwy mostka i pokoi są przykładowe.

## Zgodność

| Telewizor | Z rootem | Bez roota |
|---|---|---|
| **TCL 55C745, wersja X2**<br>Android 14, `V8-T653T01-LF1V643` | ✅ Sprawdzone, z GhostLock + ReSukiSU | ✅ Sprawdzone |
| TCL 55C7K, 55C7L i C8L | ❔ Niesprawdzone | ❔ Niesprawdzone, bardzo prawdopodobne: [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture) lub [Universal Ambient Light](https://github.com/vasmarfas/universal-ambient-light) już odczytuje tam obraz przez tę samą usługę |
| [Modele TCL z tym samym układem](#modele-tcl-z-tym-samym-układem) | ❔ Niesprawdzone | ❔ Niesprawdzone, prawdopodobne |
| TCL C745 i C845, wersja X1 | ❌ Inny układ, nie powinno działać | ❌ Inny układ, nie powinno działać |
| Inne marki | ❔ Niesprawdzone, mało prawdopodobne bez zmian | ❔ Niesprawdzone, mało prawdopodobne bez zmian |

**Sprawdź telewizor przed instalacją.** Otwórz **Ustawienia > System > Informacje**. Potrzebny jest Android 14 i wersja oprogramowania zaczynająca się od `V8-T653T01` lub `V8-0012T01`. Modele z Ameryki Północnej mają `T02` zamiast `T01`, a C8L ma `V8-0015T01`. Sama nazwa modelu nie wystarczy: TCL sprzedawał C745 i C845 z dwoma różnymi układami i tylko wersja X2 ma właściwy.

| Źródło | Z rootem | Bez roota |
|---|---|---|
| YouTube, Twitch, Molotov i inne niechronione wideo, standard i HDR | ✅ Działa | ✅ Działa, światła trochę później |
| Netflix, Disney+, HBO Max, Prime Video, Apple TV, Canal+, Paramount+ (chronione DRM) | ✅ Działa | ❌ Światła pozostają zgaszone |
| Crunchyroll i inne chronione aplikacje | ❔ Powinno działać tak samo, niesprawdzone | ❌ Światła pozostają zgaszone |
| Urządzenia HDMI, także z HDCP | ✅ Działa. Sprawdzone z PlayStation 5 w 4K 60 Hz HDR, przy włączonym HDCP 2.2 | ❔ Niesprawdzone |
| HDMI przy 120 Hz lub z VRR | ❔ Niesprawdzone | ❔ Niesprawdzone |

LumaSync TV korzysta z dwóch elementów obecnych w telewizorach z układem MediaTek: monitora pikseli sterownika ekranu (z rootem) i usługi przechwytywania (bez roota). Prosi je tylko o kolory i nie zmienia żadnych ustawień telewizora. Najpewniejszy sposób sprawdzenia: zainstaluj aplikację, włącz film i zajrzyj do [logów](#rozwiązywanie-problemów).

Kolory skalibrowano na 55C745. Na innym panelu mogą wyglądać nieco żywiej lub bladziej.

### Modele TCL z tym samym układem

Dane od właścicieli dokładnie tych modeli pokazują ten sam układ co w 55C745 oraz Androida 14. LumaSync TV nie była uruchamiana na żadnym z nich, więc przyda się [Twoje zgłoszenie](#współtworzenie).

| Seria | Modele |
|---|---|
| C765, C805, C845, C855, C89 | 55C765X1, 50C805, 55C805, 55C845X2, 75C845X2, 65C855, 85C89B, 65C89K |
| C6K, C7K, C8K | 55C6K, 65C6K, 85C6K, 55C61K, 50C7K, 55C7K, 65C7K, 50C71K, 55C69K, 75C81K, 85C81K |
| C7L, RM7L | 55C7L, 65C7L, 85RM7L |
| Q6C, Q7C, Q7D, QM8B, T8C | 55Q6C, 65Q6C, 98Q6C, 65Q7C, 55Q7D Pro, 65Q7D Pro, 50QM8B, 55QM8B, 85QM8B, 55T8C, 65T8C |
| P745, P8K, P8L, MQLED80 | 98P745, 55P8K, 65P8L, 65P89L, 65MQLED80 |
| Ameryka Północna | 55QM751G, 75QM751G, 65QM7K, 75QM8K, 55Q77K, 75T7, 55A400U (ten sam układ, inne oprogramowanie) |

Inne rozmiary często mają ten sam układ, ale nie zawsze: 55P8K go ma, a 75P8K nie. Niektóre modele wyglądają podobnie, ale mają inny układ, więc nie powinny działać: 55C645, 55C655, 55C6KS, 55C735, 65C735, 65C935, 55P6K, 55P7K, 75P8K, 55Q651G, 55Q750G, 55QM5K.

Źródła: spis [Clean Your TV](https://github.com/Gathin23/cleanyourtv/blob/main/examples/README.md) oraz [projekt roota](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT/issues) dla 65C855 i 98P745.

### Sprawdzone formaty

Na 55C745 odtworzono około 110 wygenerowanych filmów testowych i porównano światła z obrazem:

- **Częstotliwość:** 15, 24, 25, 30, 48, 50 i 60 obrazów na sekundę, a w 1080p także 120
- **Rozmiar:** od 144p do 4K (2160p)
- **Kodek:** H.264, HEVC, VP9, AV1, MPEG-2, VP8, MPEG-4
- **Zakres dynamiki:** SDR, HDR10, HLG, BT.2020
- **Kształt:** 16:9, 1.85, 2:1, od 2.35 do 2.76, 21:9, 32:9, 4:3, 14:9, kwadratowy, pionowy, czarne pasy z czterech stron, pasy zmieniające się w trakcie filmu

W kilku przypadkach wczesny odczyt nie jest dostępny i światła podążają za samym ekranem, od 10 do 20 ms po nim: 15 obrazów na sekundę, obraz z przeplotem 480i i 576i oraz wszystko mniejsze niż 480p. Przy 1080i z przeplotem wczesny odczyt działa.

### Rootowanie telewizora

To repozytorium nie zawiera metody rootowania. LumaSync TV sprawdzono z narzędziami, których autorem jest [**Philiphall6**](https://github.com/Philiphall6):

- [ghostlock-tcl-T653T01-ROOT](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT): tymczasowy root
- [ReSukiSU_AndroidTV_TCL](https://github.com/Philiphall6/ReSukiSU_AndroidTV_TCL): menedżer dostępu root

Ten projekt jest oficjalnie przeznaczony dla TCL C855 z oprogramowaniem `V643`. Użyty tutaj 55C745 ma tę samą wersję oprogramowania. Najpierw przeczytaj instrukcje i ostrzeżenia tego projektu.

> [!CAUTION]
> Rootowanie może zawiesić lub uszkodzić telewizor i może unieważnić gwarancję. Ten root jest tymczasowy: znika przy każdym ponownym uruchomieniu. Dopóki nie zrootujesz telewizora ponownie, LumaSync TV działa tak jak [bez roota](#zgodność).

## Pierwsze kroki

### Wymagania

- Zgodny telewizor, dostępny przez `adb`: zrootowany albo ze stale włączonym debugowaniem USB
- Philips Hue Bridge obsługujący strefy rozrywki, w tej samej sieci co telewizor
- **Strefa rozrywki** utworzona w aplikacji Hue, ze światłami ustawionymi tam, gdzie naprawdę się znajdują

### 1. Instalacja

Pobierz plik APK z [najnowszej wersji](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/releases/latest), a potem zainstaluj go z komputera:

```sh
adb connect TV_IP:5555
adb install --user current LumaSyncTV-v0.2.0.apk
```

Jeśli połączenie zostanie odrzucone, zobacz [Rozwiązywanie problemów](#rozwiązywanie-problemów).

### 2. Dostęp do obrazu

- **Z rootem:** otwórz **LumaSync TV** na telewizorze, a potem zezwól jej w menedżerze roota.
- **Bez roota:** zostaw włączone debugowanie USB. Za pierwszym razem telewizor pyta, czy zezwolić na debugowanie: tę prośbę wysyła sama LumaSync TV, która łączy się z telewizorem, na którym działa. Zaakceptuj ją i zaznacz pole, aby zezwalać zawsze.

### 3. Parowanie z mostkiem

1. Wybierz **Connect**. Jeśli masz kilka mostków, wskaż swój na liście.
2. W ciągu minuty naciśnij okrągły przycisk na mostku. Światło wokół ekranu pokazuje pozostały czas.
3. Sprawdź strefę rozrywki widoczną na pasku, w razie potrzeby ją zmień, a potem wybierz **Get started**.

Synchronizacja rusza od razu i włącza się ponownie przy każdym otwarciu aplikacji. Możesz to wyłączyć w ustawieniach, na prawym końcu paska.

> [!NOTE]
> Klucze do mostka pozostają w prywatnej pamięci aplikacji na telewizorze. Nie ma ich w pliku APK i nigdy nie są wysyłane nigdzie indziej.

### Budowanie ze źródeł

Potrzebny jest macOS lub Linux (x86-64) z JDK 17, Python 3, clang, `zip`, `curl` i Android SDK 34 (build-tools 34.0.0). Budowanie sprawdzono na macOS i Ubuntu 22.04. W systemie Windows WSL może zadziałać, ale nie było to sprawdzane.

```sh
git clone https://github.com/Jeeesuuus/lumasync-hue-tcl-tv.git
cd lumasync-hue-tcl-tv
./build.sh                           # tworzy build/LumaSyncTV.apk
TV=TV_IP:5555 ./build.sh install     # tworzy i instaluje na telewizorze
```

Twoja wersja jest podpisana Twoim własnym kluczem. Jeśli opublikowana wersja jest już zainstalowana, najpierw ją odinstaluj.

## Jak to działa

```mermaid
flowchart TB
    V["Wideo"] --> P["Przetwarzanie obrazu w telewizorze"] --> S["Panel"]
    V -. "wczesny odczyt, około 0,1 do 0,2 s wcześniej" .-> E
    S -. "odczyt ekranu, prawdziwe kolory" .-> E
    E["Silnik kolorów"] -->|"DTLS, 60 pakietów/s"| B["Hue Bridge"] --> L(("Światła"))
```

1. **Dwa odczyty tego samego obrazu.** Odczyt ekranu pokazuje to, co panel naprawdę wyświetla. Wczesny odczyt widzi wideo, zanim telewizor je przetworzy. Silnik uczy się, jak jeden przechodzi w drugi, w czasie i w kolorze, i sprawdza to przy każdym obrazie. Jeśli wczesny odczyt się myli, jest od razu odrzucany, a światła podążają za ekranem.
2. **Monitor pikseli (root).** Sterownik ekranu potrafi podać kolor jednego piksela. Aplikacja przesuwa ten piksel wzdłuż krawędzi, w rytmie odświeżania ekranu, i odczytuje kilka tysięcy punktów na sekundę.
3. **Usługa przechwytywania (bez roota).** Aplikacja prosi usługę przechwytywania telewizora o malutkie obrazy 128 na 72 piksele, korzystając z konta debugowania samego telewizora.
4. **Próbkowanie krawędzi.** Każde światło dostaje pas wzdłuż najbliższej krawędzi: 15% wysokości u góry lub u dołu, 16% szerokości po bokach. Czarne pasy są wykrywane i pomijane.
5. **Wysyłanie.** Kolory trafiają do mostka przez Hue Entertainment API, po DTLS.

**O DRM i HDCP:** LumaSync TV nie obchodzi ani nie usuwa zabezpieczeń przed kopiowaniem. Odczytuje tylko rozproszone punkty wzdłuż krawędzi, zamienia je w jeden średni kolor na światło i niczego nie nagrywa.

### Układ projektu

```text
├── build.sh                 Skrypt budowania, Gradle niepotrzebny
├── java/app/lumasync/tv/
│   ├── HueEngine.java       Silnik kolorów, przypisanie świateł, autotest
│   ├── HueNet.java          Parowanie, Hue REST API i wysyłanie przez DTLS
│   ├── SyncService.java     Wątki odczytu i wysyłania
│   ├── Capture.java         Rozmawia z usługą przechwytywania, bez roota
│   ├── Adb.java             Minimalny klient adb, bez roota
│   └── MainActivity.java    Interfejs na telewizorze
├── native/
│   ├── pixel.c              Odczytuje krawędzie monitorem pikseli, z rootem
│   ├── capture.c            Odczytuje obrazy usługi przechwytywania, bez roota
│   ├── edges.h              Kolory krawędzi i wykrywanie czarnych pasów
│   ├── test_edges.c         Testuje edges.h
│   ├── test_pixel.c         Testuje pixel.c na symulowanym ekranie
│   └── elf.py               Minimalny linker, zastępuje NDK
├── res/                     Obrazy, ikony i teksty aplikacji, po angielsku i francusku
└── docs/                    Obrazy i tłumaczenia tej strony
```

### Testy

```sh
# Kolory krawędzi i czarne pasy
clang -O2 -Wall native/test_edges.c -o /tmp/test_edges && /tmp/test_edges

# Czytnik pikseli, na symulowanym ekranie (minuta lub dwie)
clang -O2 -w native/test_pixel.c -o /tmp/test_pixel -lm && /tmp/test_pixel

# Silnik kolorów
javac -encoding UTF-8 -d /tmp/lumasync java/app/lumasync/tv/HueEngine.java
java -ea -cp /tmp/lumasync app.lumasync.tv.HueEngine

# Klient adb, z symulowanym telewizorem (po ./build.sh)
java -ea -cp build/classes app.lumasync.tv.Adb
```

Każdy test kończy się wierszem z napisem `OK`. Symulowany ekran jest losowy, więc sprawdzenie może się przypadkiem nie udać: test czytnika pikseli zaczyna się wtedy od nowa z innymi liczbami, łącznie najwyżej osiem razy.

## Rozwiązywanie problemów

Zacznij od logów:

```sh
adb logcat -s LumaSync
```

| Komunikat w logu | Znaczenie |
|---|---|
| `pixel monitor, early read` | Najlepszy tryb: działają oba odczyty, wczesny i ekranu |
| `pixel monitor` | Tylko odczyt ekranu, więc światła reagują trochę później |
| `capture service`, `capture service, early read` | Te same dwa tryby, bez roota |
| `nothing to read` | Nic nie jest odtwarzane, wideo jest chronione, a telewizor nie jest zrootowany, albo aplikacja nie ma dostępu do obrazu |
| `pixel monitor stopped` … `this TV has none` | Monitor pikseli nie działa na tym telewizorze. Aplikacja przechodzi na usługę przechwytywania |
| `waiting: another app controls the lights` | Hue Sync Box lub inna aplikacja używa świateł. LumaSync TV przejmie je, gdy tylko tamta skończy |
| `reconnecting...` | Mostek jest nieosiągalny albo wciąż zamyka poprzednią sesję |
| `access removed`, `area deleted` | Mostek nie rozpoznaje już LumaSync TV albo strefa została usunięta w aplikacji Hue. Aplikacja podpowiada, co zrobić |

<details>
<summary><b>Komputer nie może połączyć się z telewizorem</b></summary>

Na niektórych telewizorach, takich jak 65Q7D Pro i 65C8L, samo debugowanie USB nie otwiera portu 5555. Włącz **Debugowanie bezprzewodowe** w opcjach programisty, zacznij parowanie urządzenia, a potem użyj kodu i portów pokazanych na telewizorze:

```sh
adb pair TV_IP:PAIRING_PORT
adb connect TV_IP:CONNECTION_PORT
adb tcpip 5555
adb connect TV_IP:5555
```

Bez roota LumaSync TV też używa portu 5555. Jeśli ponowne uruchomienie go zamknie, powtórz te kroki.
</details>

<details>
<summary><b>Światła w ogóle nie reagują</b></summary>

- Sprawdź, czy telewizor nadal jest zrootowany: tymczasowy root znika przy każdym ponownym uruchomieniu. Aplikacja informuje o tym u góry ekranu.
- Sprawdź, czy LumaSync TV ma zezwolenie w menedżerze roota.
- Bez roota sprawdź, czy debugowanie USB jest włączone, czy prośba telewizora została zaakceptowana (otwórz LumaSync TV ponownie, aby znów ją zobaczyć) i czy wideo nie jest chronione.
- Zatrzymaj każdą inną aplikację lub urządzenie, które synchronizuje się z mostkiem. Przyjmuje on tylko jedną sesję synchronizacji naraz.
</details>

<details>
<summary><b>Aplikacja pokazuje „Lights already in use”</b></summary>

Hue Sync Box albo aplikacja Hue Sync na komputerze steruje tymi samymi światłami. Zatrzymaj ją: LumaSync TV przejmie je sama. Do tego czasu stan synchronizacji to **Waiting**.
</details>

<details>
<summary><b>Aplikacja pokazuje „This TV isn't supported”</b></summary>

Na tym telewizorze nie działa ani monitor pikseli, ani usługa przechwytywania. [Otwórz zgłoszenie](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/issues) i podaj model, wersję oprogramowania oraz logi.
</details>

<details>
<summary><b>Synchronizacja nie wraca sama</b></summary>

- Po ponownym uruchomieniu telewizora otwórz raz LumaSync TV: nic nie włącza jej przy starcie systemu. Jeśli root jest tymczasowy, najpierw zrootuj telewizor ponownie. Tryb czuwania działa inaczej: synchronizacja wraca po włączeniu telewizora.
- Bez roota telewizory TCL mogą też nie pozwolić Androidowi wznowić aplikacji, która uległa awarii. Otwórz ją ponownie albo poszukaj w aplikacji zabezpieczeń TCL pozycji **Permission Shield**, a potem **Auto Launch Permission**. Tego menu nie sprawdzono na telewizorze testowym.
</details>

<details>
<summary><b>Aplikacja nie znajduje mostka</b></summary>

- Sprawdź, czy mostek jest włączony i czy jest w tej samej sieci co telewizor.
- Wybierz **Enter address** i wpisz adres mostka. Znajdziesz go w aplikacji Hue, w ustawieniach mostka.
</details>

<details>
<summary><b>Światła zmieniają się za wcześnie lub za późno</b></summary>

Aplikacja wysyła kolory 75 ms przed tym, jak pokaże je ekran, żeby wyrównać opóźnienie mostka i świateł. Na zrootowanym telewizorze możesz to zmienić podczas odtwarzania filmu: użyj większej liczby, jeśli światła się spóźniają, a mniejszej, jeśli się spieszą.

```sh
adb shell "su -c 'am startservice --user 0 -n app.lumasync.tv/.SyncService --ei lightLead 75'"
```

Styl też ma znaczenie: **Game** jest najszybszy, a **Comfort** i **Relax** są celowo powolne.
</details>

## Znane ograniczenia

- Testowane przez jedną osobę, na jednym modelu telewizora.
- Aplikacja akceptuje certyfikat mostka bez sprawdzania go. Używaj jej w sieci, której ufasz.
- Gdy film zaczyna się w 24 lub 25 obrazach na sekundę, światła podążają za ekranem najwyżej przez pół sekundy, zanim włączy się wczesny odczyt.
- Po kilku filmach zamkniętych zaraz po otwarciu telewizor testowy wyświetla lekkie wideo (SDR, do 1080p i 30 obrazów na sekundę) przez układ graficzny. Wczesny odczyt nic tam nie widzi, więc światła podążają za ekranem, od 10 do 20 ms po nim, aż do ponownego uruchomienia telewizora.
- Ciemnoszare pasy, zamiast czarnych, zostawiają słabą poświatę.
- Dolby Vision działa, ale jego kolorów nie skalibrowano.

## Współtworzenie

Zgłoszenia i pull requesty są mile widziane. Obecnie najbardziej przydatne:

- **Zgłoszenia zgodności** innych modeli TCL: model, wersja oprogramowania, metoda rootowania i to, co mówią logi
- **Tłumaczenia** interfejsu: przetłumacz `res/values/strings.xml` do pliku `res/values-<language code>/strings.xml`, a potem dodaj język do menu ustawień w `MainActivity.java`
- **Opinie o aplikacjach streamingowych**, których nie ma w sekcji [Zgodność](#zgodność)
- **Opinie o urządzeniach HDMI**: konsole, odtwarzacze, przystawki TV, komputery, 120 Hz i VRR

Aby zadać pytanie lub podzielić się wynikami, dołącz do [serwera Discord](https://discord.gg/dEUrHhsntb).

Przed opublikowaniem logów lub zrzutów ekranu usuń adres mostka, swoje klucze i nazwy pokoi.

## Autor

Aplikację tworzy i utrzymuje [@Jeeesuuus](https://github.com/Jeeesuuus).

## Podziękowania

- [Philiphall6](https://github.com/Philiphall6), za root dla TCL i menedżer roota użyte podczas testów
- [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture), za notatki o usłudze przechwytywania MediaTek, na której opiera się tryb bez roota
- [Clean Your TV](https://github.com/Gathin23/cleanyourtv), za spis modeli TCL
- [Bouncy Castle](https://www.bouncycastle.org/), za DTLS. Zachowuje własną licencję, zobacz [THIRD_PARTY_NOTICES.txt](../../THIRD_PARTY_NOTICES.txt).

## Licencja

Wydano na [licencji MIT](../../LICENSE).

LumaSync TV to niezależny projekt. Nie jest powiązany z firmami Signify, Philips, TCL, MediaTek, Google, żadnym serwisem streamingowym ani autorami narzędzi do rootowania, ani przez nich wspierany. „Philips Hue” i pozostałe nazwy produktów są znakami towarowymi swoich właścicieli i użyto ich tutaj tylko do opisania zgodności.
