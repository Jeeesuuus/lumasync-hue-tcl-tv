<p align="center">
  <img src="docs/banner.png" alt="LumaSync TV: the colors at the edge of the picture continue on the wall behind the TV" width="100%">
</p>

<p align="center">
  <a href="https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/releases/latest"><img alt="Download the latest release" src="https://img.shields.io/github/v/release/Jeeesuuus/lumasync-hue-tcl-tv?label=download&color=8A3FFC"></a>
  <a href="https://discord.gg/dEUrHhsntb"><img alt="Join the Discord server" src="https://img.shields.io/badge/discord-join-5865F2?logo=discord&logoColor=white"></a><br>
  <a href="LICENSE"><img alt="License: MIT" src="https://img.shields.io/badge/license-MIT-blue.svg"></a>
  <img alt="Platform: Android TV 14" src="https://img.shields.io/badge/platform-Android%20TV%2014-3DDC84?logo=android&logoColor=white">
  <img alt="Root recommended" src="https://img.shields.io/badge/root-recommended-important">
  <img alt="Tested on TCL 55C745" src="https://img.shields.io/badge/tested%20on-TCL%2055C745-informational">
  <img alt="Status: experimental" src="https://img.shields.io/badge/status-experimental-orange">
</p>

<p align="center">
  <b>English</b> •
  <a href="docs/i18n/README.fr.md">Français</a> •
  <a href="docs/i18n/README.de.md">Deutsch</a> •
  <a href="docs/i18n/README.es.md">Español</a> •
  <a href="docs/i18n/README.it.md">Italiano</a> •
  <a href="docs/i18n/README.pt-BR.md">Português</a> •
  <a href="docs/i18n/README.nl.md">Nederlands</a><br>
  <a href="docs/i18n/README.pl.md">Polski</a> •
  <a href="docs/i18n/README.tr.md">Türkçe</a> •
  <a href="docs/i18n/README.ru.md">Русский</a> •
  <a href="docs/i18n/README.ja.md">日本語</a> •
  <a href="docs/i18n/README.ko.md">한국어</a> •
  <a href="docs/i18n/README.zh-CN.md">简体中文</a>
</p>

---

<p align="center">
  <b>Ambient light sync for Philips Hue, running entirely on a TCL Android TV.</b><br>
  With root, it also follows DRM-protected streaming (Netflix, Disney+, HBO Max and more)<br>
  and HDMI devices such as consoles, players and TV boxes, with HDCP left on.
</p>

<p align="center">
  <a href="#features">Features</a> •
  <a href="#screenshots">Screenshots</a> •
  <a href="#compatibility">Compatibility</a> •
  <a href="#getting-started">Getting started</a> •
  <a href="#how-it-works">How it works</a> •
  <a href="#troubleshooting">Troubleshooting</a> •
  <a href="#contributing">Contributing</a>
</p>

---

LumaSync TV reads the picture shown on your TV and streams matching colors to your Hue lights, about 60 times per second. Each light continues the part of the picture it sits next to, so the image seems to spill onto the wall.

Everything runs on the TV itself. There is no computer to leave on and no HDMI box to buy.

<p align="center">
  <img src="docs/app-wave.webp" alt="Turning sync on: a wave of color spreads from the power button and brings the black and white landscape to life" width="720">
</p>

> [!WARNING]
> So far, LumaSync TV has been tested on **one TV only: the TCL 55C745, X2 version**. Other TCL models have the same chip, but LumaSync TV has not been tried on them. Root is needed for protected video and for the best timing. Read [Compatibility](#compatibility) before you start.

## Features

- **Lights in time with the picture.** The app reads the video before the TV has finished processing it, and sends each color a little early to make up for the delay of the lights. On the test TV, the lights change within a few hundredths of a second of the screen.
- **Works with DRM-protected content (root).** Protected video usually shows up as a black screen in capture-based tools. LumaSync TV reads colors at the edge of the final picture instead, so your lights keep following the movie, whatever the app.
- **Works with HDMI devices, HDCP included (root).** Your lights follow what is plugged into the TV: game console, Blu-ray player, TV box or computer.
- **Edge-accurate colors.** Each light follows the edge of the picture closest to it, using the positions you set in the Hue app.
- **Every common format.** 15 to 60 images per second, and 120 in 1080p, from 144p to 4K, standard and HDR, with black bars at the top, on the sides or all around. See [Tested formats](#tested-formats).
- **Really dark when the picture is dark.** On a black screen, the lights go out.
- **Pairing on the TV.** The app finds your Hue Bridge. Press its button, choose an entertainment area, and you are done.
- **Lights off with the TV.** Turn the TV off and the lights in your entertainment area go off too. They come back with the picture.
- **Remote-friendly interface.** One bar for everything: seven styles, brightness, and your entertainment areas.
- **Small and self-contained.** Plain Java and a little C. No Gradle, no NDK, no cloud and no telemetry.

> [!NOTE]
> The app follows the language of the TV (French, or English everywhere else), or the one you choose in its settings.

## Screenshots

| Welcome | Pairing |
|---|---|
| <img src="docs/app-welcome.jpg" alt="First start: a black and white landscape and a Connect button"> | <img src="docs/app-pairing.jpg" alt="Waiting for the bridge button: the light around the screen shows the time left"> |
| **Ready** | **Settings** |
| <img src="docs/app-ready.jpg" alt="Bridge connected: the landscape turns to color and the lights are ready"> | <img src="docs/app-menu.jpg" alt="Style menu open above the settings bar"> |

Bridge and room names are examples.

## Compatibility

| TV | With root | Without root |
|---|---|---|
| **TCL 55C745, X2 version**<br>Android 14, `V8-T653T01-LF1V643` | ✅ Tested, with GhostLock + ReSukiSU | ✅ Tested |
| TCL 55C7K, 55C7L and C8L | ❔ Not tested | ❔ Not tested, very likely to work: [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture) or [Universal Ambient Light](https://github.com/vasmarfas/universal-ambient-light) already reads the picture there through the same service |
| [TCL models with the same chip](#tcl-models-with-the-same-chip) | ❔ Not tested | ❔ Not tested, likely to work |
| TCL C745 and C845, X1 version | ❌ Different chip, not expected to work | ❌ Different chip, not expected to work |
| Other brands | ❔ Not tested, unlikely to work as is | ❔ Not tested, unlikely to work as is |

**Check your TV before you install.** Open **Settings > System > About**. You need Android 14 and a firmware version that starts with `V8-T653T01` or `V8-0012T01`. North American models have `T02` instead of `T01`, and the C8L has `V8-0015T01`. The model name is not enough: TCL sold the C745 and the C845 with two different chips, and only the X2 version has the right one.

| Source | With root | Without root |
|---|---|---|
| YouTube, Twitch, Molotov and other unprotected video, standard and HDR | ✅ Works | ✅ Works, lights a little later |
| Netflix, Disney+, HBO Max, Prime Video, Apple TV, Canal+, Paramount+ (DRM-protected) | ✅ Works | ❌ Lights stay off |
| Crunchyroll and other protected apps | ❔ Should work the same way, not tried | ❌ Lights stay off |
| HDMI devices, HDCP included | ✅ Works. Tested with a PlayStation 5 in 4K 60 Hz HDR, HDCP 2.2 on | ❔ Not tested |
| HDMI at 120 Hz or with VRR | ❔ Not tested | ❔ Not tested |

LumaSync TV relies on two parts found in MediaTek TVs: the pixel monitor of the display driver (with root) and the capture service (without root). It only asks them for colors, and changes none of the TV's settings. The surest check is to install the app, start a video and look at the [logs](#troubleshooting).

Colors were calibrated on the 55C745. On another panel, they may look slightly more or less vivid.

<!-- tv-reports: written by the Discord bot, a change here is lost -->
### TVs checked on Discord

The team checked these TVs with the people of the [Discord server](https://discord.gg/dEUrHhsntb). This table updates by itself.

| TV | Root | Result |
|---|---|---|
| **TCL 55C745**<br>Android TV 14 | Root unknown | ✅ Works |
<!-- /tv-reports -->

### TCL models with the same chip

Reports from owners of these exact models show the same chip as the 55C745, and Android 14. LumaSync TV has not been tried on any of them, so [your report](#contributing) would help.

| Series | Models |
|---|---|
| C765, C805, C845, C855, C89 | 55C765X1, 50C805, 55C805, 55C845X2, 75C845X2, 65C855, 85C89B, 65C89K |
| C6K, C7K, C8K | 55C6K, 65C6K, 85C6K, 55C61K, 50C7K, 55C7K, 65C7K, 50C71K, 55C69K, 75C81K, 85C81K |
| C7L, RM7L | 55C7L, 65C7L, 85RM7L |
| Q6C, Q7C, Q7D, QM8B, T8C | 55Q6C, 65Q6C, 98Q6C, 65Q7C, 55Q7D Pro, 65Q7D Pro, 50QM8B, 55QM8B, 85QM8B, 55T8C, 65T8C |
| P745, P8K, P8L, MQLED80 | 98P745, 55P8K, 65P8L, 65P89L, 65MQLED80 |
| North America | 55QM751G, 75QM751G, 65QM7K, 75QM8K, 55Q77K, 75T7, 55A400U (same chip, different firmware) |

Other sizes often have the same chip, but not always: the 55P8K has it, the 75P8K does not. Some models look close but have a different chip, so they are not expected to work: 55C645, 55C655, 55C6KS, 55C735, 65C735, 65C935, 55P6K, 55P7K, 75P8K, 55Q651G, 55Q750G, 55QM5K.

Sources: the [Clean Your TV](https://github.com/Gathin23/cleanyourtv/blob/main/examples/README.md) inventory, and the [root project](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT/issues) for the 65C855 and the 98P745.

### Tested formats

About 110 generated test videos were played on the 55C745, and the lights compared with the picture:

- **Rate:** 15, 24, 25, 30, 48, 50 and 60 images per second, and 120 in 1080p
- **Size:** 144p to 4K (2160p)
- **Codec:** H.264, HEVC, VP9, AV1, MPEG-2, VP8, MPEG-4
- **Range:** SDR, HDR10, HLG, BT.2020
- **Shape:** 16:9, 1.85, 2:1, 2.35 to 2.76, 21:9, 32:9, 4:3, 14:9, square, vertical, black bars on four sides, bars that change during the movie

In a few cases the early read is not available, and the lights follow the screen itself, 10 to 20 ms behind it: 15 images per second, interlaced 480i and 576i, and anything smaller than 480p. Interlaced 1080i keeps the early read.

### Rooting the TV

This repository does not include a root method. LumaSync TV was tested with the work of [**Philiphall6**](https://github.com/Philiphall6):

- [ghostlock-tcl-T653T01-ROOT](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT): temporary root
- [ReSukiSU_AndroidTV_TCL](https://github.com/Philiphall6/ReSukiSU_AndroidTV_TCL): root access manager

That project officially targets the TCL C855 on firmware `V643`. The 55C745 used here runs the same firmware version. Read its instructions and warnings first.

> [!CAUTION]
> Rooting can crash or damage your TV and may void its warranty. This root is temporary: it is lost at every reboot. Until you root the TV again, LumaSync TV works as it does [without root](#compatibility).

## Getting started

### Requirements

- A compatible TV, reachable with `adb`: rooted, or with USB debugging left on
- A Philips Hue Bridge that supports entertainment areas, on the same network as the TV
- An **entertainment area** created in the Hue app, with your lights placed where they really are

### 1. Install

Download the APK from the [latest release](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/releases/latest), then install it from your computer:

```sh
adb connect TV_IP:5555
adb install --user current LumaSyncTV-v0.2.0.apk
```

If the connection is refused, see [Troubleshooting](#troubleshooting).

### 2. Give access to the picture

- **With root:** open **LumaSync TV** on the TV, then allow it in your root manager.
- **Without root:** leave USB debugging on. The first time, the TV asks whether to allow debugging: this request comes from LumaSync TV itself, which connects to the TV it runs on. Accept it, and tick the box to always allow.

### 3. Pair with your bridge

1. Choose **Connect**. If you have several bridges, pick yours in the list.
2. Press the round button on the bridge within a minute. The light around the screen shows the time left.
3. Check the entertainment area shown in the bar, change it if needed, then choose **Get started**.

Sync starts right away, and starts again each time you open the app. You can turn that off in the settings, at the right end of the bar.

> [!NOTE]
> The keys to your bridge stay in the app's private storage on the TV. They are not in the APK and are never sent anywhere else.

### Build from source

You need macOS or Linux (x86-64), with JDK 17, Python 3, clang, `zip`, `curl` and Android SDK 34 (build-tools 34.0.0). Builds are tested on macOS and Ubuntu 22.04. On Windows, WSL may work but is untested.

```sh
git clone https://github.com/Jeeesuuus/lumasync-hue-tcl-tv.git
cd lumasync-hue-tcl-tv
./build.sh                           # builds build/LumaSyncTV.apk
TV=TV_IP:5555 ./build.sh install     # builds and installs on the TV
```

Your build is signed with your own key. If the release version is already installed, uninstall it first.

## How it works

```mermaid
flowchart TB
    V[Video] --> P[TV picture processing] --> S[Panel]
    V -. "early read, about 0.1 to 0.2 s ahead" .-> E
    S -. "screen read, true colors" .-> E
    E[Color engine] -->|"DTLS, 60 packets/s"| B[Hue Bridge] --> L((Lights))
```

1. **Two reads of the same picture.** The screen read shows what the panel really displays. The early read sees the video before the TV has processed it. The engine learns how one becomes the other, both in time and in color, and checks it on every image. If the early read is wrong, it is dropped at once and the lights follow the screen.
2. **Pixel monitor (root).** The display driver can report the color of one pixel. The app moves this pixel along the edges in step with the scan of the screen, and reads several thousand points per second.
3. **Capture service (no root).** The app asks the TV's capture service for tiny pictures of 128 by 72 pixels, using the TV's own debugging account.
4. **Edge sampling.** Each light gets a band along the closest edge: 15% of the height at the top or bottom, 16% of the width on the sides. Black bars are found and skipped.
5. **Streaming.** Colors go to the bridge through the Hue Entertainment API over DTLS.

**About DRM and HDCP:** LumaSync TV does not bypass or remove copy protection. It only reads scattered points along the edges, turns them into one average color per light, and does not record anything.

### Project layout

```text
├── build.sh                 Build script, no Gradle needed
├── java/app/lumasync/tv/
│   ├── HueEngine.java       Color engine, light mapping, self-test
│   ├── HueNet.java          Pairing, Hue REST API and DTLS streaming
│   ├── SyncService.java     Reading and streaming threads
│   ├── Capture.java         Talks to the capture service, without root
│   ├── Adb.java             Minimal adb client, without root
│   └── MainActivity.java    TV interface
├── native/
│   ├── pixel.c              Reads the edges with the pixel monitor, with root
│   ├── capture.c            Reads the pictures of the capture service, without root
│   ├── edges.h              Edge colors and black bar detection
│   ├── test_edges.c         Tests edges.h
│   ├── test_pixel.c         Tests pixel.c against a simulated screen
│   └── elf.py               Minimal linker, replaces the NDK
├── res/                     App images, icons and texts, in English and French
└── docs/                    Images and translations of this page
```

### Tests

```sh
# Edge colors and black bars
clang -O2 -Wall native/test_edges.c -o /tmp/test_edges && /tmp/test_edges

# Pixel reader, against a simulated screen (a minute or two)
clang -O2 -w native/test_pixel.c -o /tmp/test_pixel -lm && /tmp/test_pixel

# Color engine
javac -encoding UTF-8 -d /tmp/lumasync java/app/lumasync/tv/HueEngine.java
java -ea -cp /tmp/lumasync app.lumasync.tv.HueEngine

# adb client, against a simulated TV (after ./build.sh)
java -ea -cp build/classes app.lumasync.tv.Adb
```

Each test ends with a line that says `OK`. The simulated screen is random, so a check can fail by chance: the pixel reader test then starts again with other numbers, up to eight runs in all.

## Troubleshooting

Start with the logs:

```sh
adb logcat -s LumaSync
```

| Log message | Meaning |
|---|---|
| `pixel monitor, early read` | Best mode: early read and screen read are both active |
| `pixel monitor` | Screen read only, so lights react slightly later |
| `capture service`, `capture service, early read` | The same two modes, without root |
| `nothing to read` | Nothing is playing, the video is protected and the TV is not rooted, or the app has no access to the picture |
| `pixel monitor stopped` … `this TV has none` | The pixel monitor does not work on this TV. The app falls back to the capture service |
| `waiting: another app controls the lights` | A Hue Sync Box or another app is using the lights. LumaSync TV takes over as soon as it stops |
| `reconnecting...` | The bridge is unreachable or still closing the previous session |
| `access removed`, `area deleted` | The bridge no longer knows LumaSync TV, or the area was deleted in the Hue app. The app says what to do |

<details>
<summary><b>The computer cannot connect to the TV</b></summary>

On some TVs, such as the 65Q7D Pro and the 65C8L, USB debugging alone does not open port 5555. Turn on **Wireless debugging** in the developer options, start pairing a device, then use the code and the ports shown on the TV:

```sh
adb pair TV_IP:PAIRING_PORT
adb connect TV_IP:CONNECTION_PORT
adb tcpip 5555
adb connect TV_IP:5555
```

Without root, LumaSync TV uses port 5555 too. If a restart closes it, do this again.
</details>

<details>
<summary><b>The lights don't react at all</b></summary>

- Check that the TV is still rooted: a temporary root is lost at every reboot. The app says so at the top of the screen.
- Check that LumaSync TV is allowed in your root manager.
- Without root, check that USB debugging is on, that you accepted the TV's request (open LumaSync TV again to get it back), and that the video is not protected.
- Stop any other app or device that syncs with the bridge. It only accepts one sync session at a time.
</details>

<details>
<summary><b>The app says "Lights already in use"</b></summary>

A Hue Sync Box, or the Hue Sync app on a computer, is controlling the same lights. Stop it: LumaSync TV takes over by itself. Until then, the sync status is **Waiting**.
</details>

<details>
<summary><b>The app says "This TV isn't supported"</b></summary>

Neither the pixel monitor nor the capture service works on this TV. Please [open an issue](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/issues) with its model, its firmware version and the logs.
</details>

<details>
<summary><b>Sync does not come back by itself</b></summary>

- After the TV restarts, open LumaSync TV once: nothing starts it when the TV boots. If your root is temporary, root the TV again first. Standby is different: sync comes back when you turn the TV on.
- Without root, TCL TVs can also keep Android from reviving an app that crashed. Open it again, or look in TCL's security app for **Permission Shield**, then **Auto Launch Permission**. This menu has not been tried on the test TV.
</details>

<details>
<summary><b>The app does not find the bridge</b></summary>

- Check that the bridge is powered on and on the same network as the TV.
- Choose **Enter address** and type the bridge address. You can find it in the Hue app, in the bridge settings.
</details>

<details>
<summary><b>The lights are early or late</b></summary>

The app sends colors 75 ms before the screen shows them, to make up for the delay of the bridge and of the lights. You can change this while a video is playing, with a rooted TV: use a higher number if the lights are late, a lower one if they are early.

```sh
adb shell "su -c 'am startservice --user 0 -n app.lumasync.tv/.SyncService --ei lightLead 75'"
```

The style matters too: **Game** is the fastest, **Comfort** and **Relax** are slow on purpose.
</details>

## Known limitations

- Tested by one person, on one TV model.
- The app accepts the bridge's certificate without verifying it. Use it on a network you trust.
- When a video starts at 24 or 25 images per second, the lights follow the screen for up to half a second before the early read takes over.
- After several videos closed right after opening, the test TV shows light video (SDR, up to 1080p and 30 images per second) through its graphics chip. The early read sees nothing there, so the lights follow the screen, 10 to 20 ms behind it, until the TV restarts.
- Dark grey bars, instead of black ones, leave a faint glow.
- Dolby Vision works, but its colors were not calibrated.

## Contributing

Issues and pull requests are welcome. The most useful contributions right now:

- **Compatibility reports** for other TCL models: model, firmware version, root method, and what the logs say
- **Translations** of the interface: translate `res/values/strings.xml` into `res/values-<language code>/strings.xml`, then add the language to the settings menu in `MainActivity.java`
- **Feedback on streaming apps** not listed in [Compatibility](#compatibility)
- **Feedback on HDMI devices**: consoles, players, TV boxes, computers, 120 Hz and VRR

To ask a question or share your results, join the [Discord server](https://discord.gg/dEUrHhsntb).

Before posting logs or screenshots, remove your bridge address, your keys and the names of your rooms.

## Author

Created and maintained by [@Jeeesuuus](https://github.com/Jeeesuuus).

## Acknowledgments

- [Philiphall6](https://github.com/Philiphall6), for the TCL root and root manager used during testing
- [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture), for its notes on the MediaTek capture service, which the mode without root relies on
- [Clean Your TV](https://github.com/Gathin23/cleanyourtv), for its inventory of TCL models
- [Bouncy Castle](https://www.bouncycastle.org/), for DTLS. It keeps its own license, see [THIRD_PARTY_NOTICES.txt](THIRD_PARTY_NOTICES.txt).

## License

Released under the [MIT License](LICENSE).

LumaSync TV is an independent project. It is not affiliated with or endorsed by Signify, Philips, TCL, MediaTek, Google, any streaming service or the authors of the root tools. "Philips Hue" and the other product names are trademarks of their owners, used here only to describe compatibility.
