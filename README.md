<p align="center">
  <img src="docs/banner.png" alt="LumaSync TV: the colors at the edge of the picture continue on the wall behind the TV" width="100%">
</p>

<p align="center">
  <a href="https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/releases/latest"><img alt="Download the latest release" src="https://img.shields.io/github/v/release/Jeeesuuus/lumasync-hue-tcl-tv?label=download&color=8A3FFC"></a>
  <a href="LICENSE"><img alt="License: MIT" src="https://img.shields.io/badge/license-MIT-blue.svg"></a>
  <img alt="Platform: Android TV 14" src="https://img.shields.io/badge/platform-Android%20TV%2014-3DDC84?logo=android&logoColor=white">
  <img alt="Root required" src="https://img.shields.io/badge/root-required-critical">
  <img alt="Tested on TCL 55C745" src="https://img.shields.io/badge/tested%20on-TCL%2055C745-informational">
  <img alt="Status: experimental" src="https://img.shields.io/badge/status-experimental-orange">
</p>

<p align="center">
  <b>Ambient light sync for Philips Hue, running entirely on a rooted TCL Android TV.</b><br>
  Made for DRM-protected streaming too: Netflix, Prime Video, Disney+, Apple TV, HBO Max and more.<br>
  Also follows HDMI devices such as consoles, players and TV boxes, with HDCP left on.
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
> **You need a rooted TCL TV.** So far, LumaSync TV has been tested on **one model only: the TCL 55C745**. Read [Compatibility](#compatibility) before you start.

## Features

- **Works with DRM-protected content.** Protected video usually shows up as a black screen in capture-based tools. LumaSync TV switches to the TV's own color statistics, so your lights keep following the movie. This does not depend on the app, so it covers Netflix, Prime Video, Disney+, Apple TV, HBO Max, Paramount+, Canal+, Crunchyroll and others. See [Compatibility](#compatibility).
- **Works with HDMI devices, HDCP included.** Your lights follow what is plugged into the TV: game console, Blu-ray player, TV box or computer. The app reads the TV's own color statistics, so it does not depend on the device. See [Compatibility](#compatibility) for what has been tested.
- **Edge-accurate colors.** Each light follows the edge of the picture closest to it, using the positions you set in the Hue app.
- **Low latency.** In the TV's own apps, the picture is read about 70 ms before it reaches the panel, which offsets the color fade. Protected video and HDMI do not have this early read.
- **Smooth fades.** Scene cuts blend quickly instead of snapping.
- **Black bar detection.** Widescreen movies keep their colors.
- **Pairing on the TV.** The app finds your Hue Bridge. Press its button, choose an entertainment area, and you are done.
- **Remote-friendly interface.** One bar for everything: four intensity levels, brightness, film and game modes, and your entertainment areas.
- **Small and self-contained.** Plain Java and a little C. No Gradle, no NDK, no cloud and no telemetry.

> [!NOTE]
> The app interface, build messages and code comments are currently in French. Translations are welcome.

## Screenshots

| Welcome | Pairing |
|---|---|
| <img src="docs/app-welcome.jpg" alt="First start: a black and white landscape and a Connect button"> | <img src="docs/app-pairing.jpg" alt="Waiting for the bridge button: the light around the screen shows the time left"> |
| **Ready** | **Settings** |
| <img src="docs/app-ready.jpg" alt="Bridge connected: the landscape turns to color and the lights are ready"> | <img src="docs/app-menu.jpg" alt="Intensity menu open above the settings bar"> |

Bridge and room names are examples.

## Compatibility

| TV | Firmware | Root | Status |
|---|---|---|---|
| **TCL 55C745** | Android 14, `V8-T653T01-LF1V643` | GhostLock + ReSukiSU | ✅ Tested |
| Other TCL models | – | – | ❔ Not tested |
| Other brands | – | – | ❔ Not tested, unlikely to work as is |

| Source | Status |
|---|---|
| YouTube, HDR and standard | ✅ Works |
| Netflix, Prime Video, Disney+, Apple TV, HBO Max, Paramount+, Canal+, Crunchyroll (DRM-protected) | ✅ Supported, with less detail than YouTube |
| HDMI devices, HDCP included | ✅ Supported, with less detail than YouTube. Tested with a PlayStation 5 in 4K 60 Hz HDR, HDCP 2.2 on |
| HDMI at 120 Hz or with VRR | ❔ Not tested |

LumaSync TV relies on two MediaTek components. To check that your TV has them:

```sh
adb shell "su -c 'ls /vendor/bin/CaptureCmd.bin /sys/devices/platform/mtk-tvpqu/mtk_dbg_alg/alg_debug'"
```

If either file is missing, LumaSync TV will not work fully on your TV.

### Rooting the TV

This repository does not include a root method. LumaSync TV was tested with the work of [**Philiphall6**](https://github.com/Philiphall6):

- [ghostlock-tcl-T653T01-ROOT](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT): temporary root
- [ReSukiSU_AndroidTV_TCL](https://github.com/Philiphall6/ReSukiSU_AndroidTV_TCL): root access manager

That project officially targets the TCL C855 on firmware `V643`. The 55C745 used here runs the same firmware version. Read its instructions and warnings first.

> [!CAUTION]
> Rooting can crash or damage your TV and may void its warranty. This root is temporary: it is lost at every reboot, and sync stops until you root the TV again.

## Getting started

### Requirements

- A compatible rooted TV, reachable with `adb`
- A Philips Hue Bridge that supports entertainment areas, on the same network as the TV
- An **entertainment area** created in the Hue app, with your lights placed where they really are

### 1. Install

Download `LumaSyncTV-v0.1.1.apk` from the [latest release](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/releases/latest), then install it from your computer:

```sh
adb connect TV_IP:5555
adb install --user current LumaSyncTV-v0.1.1.apk
```

### 2. Grant root access

Open **LumaSync TV** on the TV, then allow it in your root manager.

### 3. Pair with your bridge

1. Choose **Connecter**. If you have several bridges, pick yours in the list.
2. Press the round button on the bridge within a minute. The light around the screen shows the time left.
3. Check the entertainment area shown in the bar, change it if needed, then choose **Commencer**.

Sync starts right away, and starts again each time you open the app. You can turn that off in the options, at the right end of the bar.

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
    V -. "early read, about 70 ms ahead" .-> E
    S -. "screen read, true colors" .-> E
    P -. "zone statistics, protected video and HDMI" .-> E
    E[Color engine] -->|"DTLS, 60 packets/s"| B[Hue Bridge] --> L((Lights))
```

1. **Two reads of the same picture.** The early read tells the engine when a color changes. The screen read shows what the panel really displays. The engine uses the second to correct the first.
2. **Edge sampling.** Each light gets a band along the closest edge: 18% of the height at the top or bottom, 10% of the width on the sides. Vivid pixels weigh more than dull ones.
3. **Fallback.** If the picture is protected, the TV's color statistics are read one edge at a time. A seven-zone setup refreshes in about 125 ms, and a Kalman filter fills the gaps.
4. **HDMI.** The same statistics are used, but they never reach the kernel log on an HDMI input, so the app asks the TV's picture service for them. It aims at a new edge on every frame, shortens the fade to make up for the longer path, and corrects the brightness of HDR signals.
5. **Streaming.** Colors go to the bridge through the Hue Entertainment API over DTLS.

**About DRM and HDCP:** LumaSync TV does not bypass or remove copy protection. It only reads color statistics for each zone, never the picture, and it does not record anything.

**About the HDMI read:** it uses a numbered command of the TV's picture service, and that number could mean something else on another TV. The app first compares the fingerprint of the service with the one from the tested TV. If they differ, it sends nothing and HDMI stays unsupported.

**About the early read:** the TV's capture tool refuses it in some cases. The app makes a local copy of that tool and skips one check (4 bytes). It verifies the checksum first and does without the early read if the tool is a different version. No vendor binary is distributed here.

### Project layout

```text
├── build.sh                 Build script, no Gradle needed
├── java/app/lumasync/tv/
│   ├── HueEngine.java       Color engine, light mapping, self-test
│   ├── HueNet.java          Pairing, Hue REST API and DTLS streaming
│   ├── SyncService.java     Capture, fallback and streaming threads
│   ├── Compteur.java        Color statistics for HDMI inputs, runs as root
│   └── MainActivity.java    TV interface
├── native/
│   ├── capture.c            Reads frames from the capture hardware
│   ├── bords.h              Edge colors and black bar detection
│   └── elf.py               Minimal linker, replaces the NDK
├── res/                     App images and icons
└── docs/                    Images for this page
```

### Tests

```sh
# Edge colors and black bars
clang -O2 -Wall -Wno-misleading-indentation native/test_bords.c -o /tmp/test_bords && /tmp/test_bords

# Color engine
javac -encoding UTF-8 -d /tmp/lumasync java/app/lumasync/tv/HueEngine.java
java -ea -cp /tmp/lumasync app.lumasync.tv.HueEngine
```

## Troubleshooting

Start with the logs:

```sh
adb logcat -s LumaSync
```

| Log message | Meaning |
|---|---|
| `image entière en avance` | Best mode: early read and screen read are both active |
| `image entière` | Screen read only, so lights react slightly later |
| `vidéo protégée ou absente` | Fallback mode (protected video or HDMI), or nothing is playing |
| `journal vide : lecture par le service image` | HDMI input detected, switching to the HDMI read |
| `lecture HDMI impossible sur cette TV` | The picture service is not the one that was tested, so HDMI is not supported |
| `reconnexion...` | The bridge is unreachable or still closing the previous session |

<details>
<summary><b>The lights don't react at all</b></summary>

- Check that the TV is still rooted. Root is lost at every reboot.
- Check that LumaSync TV is allowed in your root manager.
- Stop any other app or device that syncs with the bridge. It only accepts one sync session at a time.
</details>

<details>
<summary><b>Colors are wrong right after switching to HDMI</b></summary>

Wait up to 10 seconds. The app needs that time to notice that the usual capture does not work on this input. If the colors stay wrong, check the logs for `lecture HDMI impossible sur cette TV`.
</details>

<details>
<summary><b>The app does not find the bridge</b></summary>

- Check that the bridge is powered on and on the same network as the TV.
- Choose **Saisir l’adresse** and enter the bridge address. You can find it in the Hue app, in the bridge settings.
</details>

<details>
<summary><b>Colors are less precise in every app, even YouTube</b></summary>

The TV only has three capture circuits, and they can get stuck. Reboot the TV to free them, then root it again. You can also try restarting the capture service, which worked on the 55C745:

```sh
adb shell "su -c 'setprop ctl.restart capture-hal-1-0'"
```
</details>

<details>
<summary><b>The lights are early or late</b></summary>

Try another intensity level first: higher levels fade faster. The 68 ms lead was measured on the 55C745, so other models may need a different value for `AVANCE` in `HueEngine.java`.
</details>

## Known limitations

- Tested by one person, on one TV model.
- The app accepts the bridge's certificate without verifying it. Use it on a network you trust.
- HDMI was tested with one device, and only works on TVs with the same picture service as the 55C745.
- Over HDMI, one edge is measured per frame, so lights react a little later than with YouTube.
- In fallback mode and over HDMI, black bars are not detected. The top and bottom 14% of the screen are always skipped.

## Contributing

Issues and pull requests are welcome. The most useful contributions right now:

- **Compatibility reports** for other TCL models: model, firmware version, root method, and the result of the check above
- **Translations** of the interface
- **Feedback on streaming apps** other than Netflix and YouTube
- **Feedback on HDMI devices**: consoles, players, TV boxes, computers, 120 Hz and VRR

Before posting logs or screenshots, remove your bridge address, your keys and the names of your rooms.

## Author

Created and maintained by [@Jeeesuuus](https://github.com/Jeeesuuus).

## Acknowledgments

- [Philiphall6](https://github.com/Philiphall6), for the TCL root and root manager used during testing
- [Bouncy Castle](https://www.bouncycastle.org/), for DTLS. It keeps its own license, see [THIRD_PARTY_NOTICES.txt](THIRD_PARTY_NOTICES.txt).

## License

Released under the [MIT License](LICENSE).

LumaSync TV is an independent project. It is not affiliated with or endorsed by Signify, Philips, TCL, MediaTek, Google, any streaming service or the authors of the root tools. "Philips Hue" and the other product names are trademarks of their owners, used here only to describe compatibility.
