<p align="center">
  <img src="docs/banner.png" alt="LumaSync TV: the colors at the edge of the picture continue on the wall behind the TV" width="100%">
</p>

<p align="center">
  <a href="LICENSE"><img alt="License: MIT" src="https://img.shields.io/badge/license-MIT-blue.svg"></a>
  <img alt="Platform: Android TV 14" src="https://img.shields.io/badge/platform-Android%20TV%2014-3DDC84?logo=android&logoColor=white">
  <img alt="Root required" src="https://img.shields.io/badge/root-required-critical">
  <img alt="Tested on TCL 55C745" src="https://img.shields.io/badge/tested%20on-TCL%2055C745-informational">
  <img alt="Status: experimental" src="https://img.shields.io/badge/status-experimental-orange">
</p>

<p align="center">
  <b>Ambient light sync for Philips Hue, running entirely on a rooted TCL Android TV.</b><br>
  Made for DRM-protected streaming too: Netflix, Prime Video, Disney+, Apple TV, HBO Max and more.
</p>

<p align="center">
  <a href="#features">Features</a> •
  <a href="#compatibility">Compatibility</a> •
  <a href="#getting-started">Getting started</a> •
  <a href="#how-it-works">How it works</a> •
  <a href="#troubleshooting">Troubleshooting</a> •
  <a href="#contributing">Contributing</a>
</p>

---

LumaSync TV reads the picture shown on your TV and streams matching colors to your Hue lights, about 60 times per second. Each light continues the part of the picture it sits next to, so the image seems to spill onto the wall.

Everything runs on the TV itself. There is no computer to leave on and no HDMI box to buy.

> [!WARNING]
> **You need a rooted TCL TV.** So far, LumaSync TV has been tested on **one model only: the TCL 55C745**. Read [Compatibility](#compatibility) before you start.

## Features

- **Works with DRM-protected content.** Protected video usually shows up as a black screen in capture-based tools. LumaSync TV switches to the TV's own color statistics, so your lights keep following the movie. This does not depend on the app, so it should cover Netflix, Prime Video, Disney+, Apple TV, HBO Max, Paramount+, Canal+, Crunchyroll and others. See [what has been tested](#compatibility).
- **Edge-accurate colors.** Each light follows the edge of the picture closest to it, using the positions you set in the Hue app.
- **Low latency.** The picture is read about 70 ms before it reaches the panel, which offsets the color fade.
- **Smooth fades.** Scene cuts blend quickly instead of snapping.
- **Black bar detection.** Widescreen movies keep their colors.
- **Remote-friendly interface.** Four intensity levels, brightness, video and game modes.
- **Small and self-contained.** Plain Java and a little C. No Gradle, no NDK, no cloud and no telemetry.

> [!NOTE]
> The app interface, build messages and code comments are currently in French. Translations are welcome.

## Compatibility

| TV | Firmware | Root | Status |
|---|---|---|---|
| **TCL 55C745** | Android 14, `V8-T653T01-LF1V643` | GhostLock + ReSukiSU | ✅ Tested |
| Other TCL models | – | – | ❔ Not tested |
| Other brands | – | – | ❔ Not tested, unlikely to work as is |

| Source | Status |
|---|---|
| YouTube, HDR and standard | ✅ Works |
| Netflix (DRM-protected) | ✅ Works, with less detail than YouTube |
| Prime Video, Disney+, Apple TV, HBO Max, Paramount+, Canal+, Crunchyroll | ❔ Expected to work like Netflix, not tested yet |
| HDMI inputs, game consoles | ❔ Not tested |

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
- A Philips Hue Bridge that supports entertainment areas
- An **entertainment area** created in the Hue app, with your lights placed where they really are
- macOS or Linux (x86-64), with JDK 17, Python 3, clang, `zip`, `curl` and Android SDK 34 (build-tools 34.0.0)

Builds are tested on macOS and Ubuntu 22.04. On Windows, WSL may work but is untested.

### 1. Get the code

```sh
git clone https://github.com/Jeeesuuus/lumasync-hue-tcl-tv.git
cd lumasync-hue-tcl-tv
```

### 2. Pair with your bridge

Press the button on the bridge, then run this within 30 seconds:

```sh
curl -k https://BRIDGE_IP/api -d '{"devicetype":"lumasync#tv","generateclientkey":true}'
```

The response contains your `username` and `clientkey`. Use the username to find the `id` of your entertainment area:

```sh
curl -k -H "hue-application-key: USERNAME" https://BRIDGE_IP/clip/v2/resource/entertainment_configuration
```

### 3. Configure

```sh
cp config.example.json config.json
```

| Key | Value |
|---|---|
| `bridge` | IP address of your Hue Bridge |
| `username` | Application key from step 2 |
| `clientkey` | Streaming key from step 2 |
| `ent_config` | `id` of your entertainment area |

### 4. Build and install

```sh
./build.sh                           # builds build/LumaSyncTV.apk
TV=TV_IP:5555 ./build.sh install     # builds and installs on the TV
```

Open **LumaSync TV** on the TV and grant root access when asked.

> [!IMPORTANT]
> **Never share `config.json` or the APK you build.** Both contain the keys to your bridge. This is also why no prebuilt APK is provided.

## How it works

```mermaid
flowchart TB
    V[Video] --> P[TV picture processing] --> S[Panel]
    V -. "early read, about 70 ms ahead" .-> E
    S -. "screen read, true colors" .-> E
    P -. "zone statistics, protected video" .-> E
    E[Color engine] -->|"DTLS, 60 packets/s"| B[Hue Bridge] --> L((Lights))
```

1. **Two reads of the same picture.** The early read tells the engine when a color changes. The screen read shows what the panel really displays. The engine uses the second to correct the first.
2. **Edge sampling.** Each light gets a band along the closest edge: 18% of the height at the top or bottom, 10% of the width on the sides. Vivid pixels weigh more than dull ones.
3. **Fallback.** If the picture is protected, the TV's color statistics are read one edge at a time. A seven-zone setup refreshes in about 125 ms, and a Kalman filter fills the gaps.
4. **Streaming.** Colors go to the bridge through the Hue Entertainment API over DTLS.

**About DRM-protected content:** LumaSync TV does not bypass or remove copy protection. It only reads color statistics for each zone, never the picture, and it does not record anything.

**About the early read:** the TV's capture tool refuses it in some cases. The app makes a local copy of that tool and skips one check (4 bytes). It verifies the checksum first and does without the early read if the tool is a different version. No vendor binary is distributed here.

### Project layout

```text
├── build.sh                 Build script, no Gradle needed
├── config.example.json      Configuration template
├── java/app/lumasync/tv/
│   ├── HueEngine.java       Color engine, light mapping, self-test
│   ├── HueNet.java          Hue REST API and DTLS streaming
│   ├── SyncService.java     Capture, fallback and streaming threads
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
| `vidéo protégée ou absente` | Fallback mode, or nothing is playing |
| `reconnexion...` | The bridge is unreachable or still closing the previous session |

<details>
<summary><b>The lights don't react at all</b></summary>

- Check that the TV is still rooted. Root is lost at every reboot.
- Check that LumaSync TV is allowed in your root manager.
- Stop any other app or device that syncs with the bridge. It only accepts one sync session at a time.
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
- The bridge keys are built into the APK, so changing bridge means building again.
- In fallback mode, black bars are not detected. The top and bottom 14% of the screen are always skipped.

## Contributing

Issues and pull requests are welcome. The most useful contributions right now:

- **Compatibility reports** for other TCL models: model, firmware version, root method, and the result of the check above
- **Translations** of the interface
- **Tests with other streaming apps** (Prime Video, Disney+, Apple TV...) and HDMI inputs

Before posting logs or screenshots, remove your bridge address, your keys and the names of your rooms.

## Author

Created and maintained by [@Jeeesuuus](https://github.com/Jeeesuuus).

## Acknowledgments

- [Philiphall6](https://github.com/Philiphall6), for the TCL root and root manager used during testing
- [Bouncy Castle](https://www.bouncycastle.org/), for DTLS. It is downloaded at build time and keeps its own license.
- [Material Icons](https://github.com/google/material-design-icons) by Google, for two icons (Apache 2.0)

## License

Released under the [MIT License](LICENSE).

LumaSync TV is an independent project. It is not affiliated with or endorsed by Signify, Philips, TCL, MediaTek, Google, any streaming service or the authors of the root tools. "Philips Hue" and the other product names are trademarks of their owners, used here only to describe compatibility.
