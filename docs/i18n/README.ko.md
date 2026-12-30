<p align="center">
  <img src="../banner.png" alt="LumaSync TV: 화면 가장자리의 색이 TV 뒤쪽 벽으로 이어지는 모습" width="100%">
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
  <a href="README.pl.md">Polski</a> •
  <a href="README.tr.md">Türkçe</a> •
  <a href="README.ru.md">Русский</a> •
  <a href="README.ja.md">日本語</a> •
  <b>한국어</b> •
  <a href="README.zh-CN.md">简体中文</a><br>
  <sub>영어 버전을 번역한 문서입니다. 영어 버전이 먼저 업데이트됩니다. 수정 제안을 환영합니다.</sub>
</p>

---

<p align="center">
  <b>Philips Hue 조명을 화면과 동기화하는 앱으로, 모든 것이 TCL Android TV에서 실행됩니다.</b><br>
  루트 권한이 있으면 DRM으로 보호된 스트리밍(Netflix, Disney+, HBO Max 등)은 물론<br>
  HDCP를 켜 둔 채로 콘솔, 플레이어, TV 박스 같은 HDMI 기기의 화면도 따라갑니다.
</p>

<p align="center">
  <a href="#기능">기능</a> •
  <a href="#스크린샷">스크린샷</a> •
  <a href="#호환성">호환성</a> •
  <a href="#시작하기">시작하기</a> •
  <a href="#작동-원리">작동 원리</a> •
  <a href="#문제-해결">문제 해결</a> •
  <a href="#기여하기">기여하기</a>
</p>

---

LumaSync TV는 TV에 표시되는 화면을 읽고 어울리는 색을 초당 약 60번 Hue 조명으로 보냅니다. 각 조명은 바로 옆에 있는 화면의 일부를 이어 주기 때문에, 화면이 벽으로 번져 나가는 것처럼 보입니다.

모든 것이 TV 자체에서 실행됩니다. 켜 두어야 할 컴퓨터도, 따로 사야 할 HDMI 박스도 없습니다.

<p align="center">
  <img src="../app-wave.webp" alt="동기화 켜기: 전원 버튼에서 색의 물결이 퍼져 나가며 흑백 풍경이 살아납니다" width="720">
</p>

> [!WARNING]
> 지금까지 LumaSync TV는 **단 한 대의 TV(TCL 55C745, X2 버전)에서만** 테스트했습니다. 같은 칩을 쓰는 다른 TCL 모델도 있지만, 그 모델에서는 LumaSync TV를 실행해 보지 않았습니다. 보호된 동영상과 가장 정확한 타이밍에는 루트 권한이 필요합니다. 시작하기 전에 [호환성](#호환성)을 읽어 주세요.

## 기능

- **화면과 함께 바뀌는 조명.** 앱은 TV가 처리를 끝내기 전에 동영상을 읽고, 조명의 지연을 보완하기 위해 각 색을 조금 일찍 보냅니다. 테스트한 TV에서는 조명이 화면과 백분의 몇 초 차이로 바뀝니다.
- **DRM으로 보호된 콘텐츠 지원(루트).** 화면을 캡처하는 방식의 도구에서는 보호된 동영상이 대개 검게 나옵니다. LumaSync TV는 그 대신 최종 화면 가장자리의 색을 읽기 때문에, 어떤 앱에서든 조명이 영화를 계속 따라갑니다.
- **HDCP를 포함한 HDMI 기기 지원(루트).** 게임 콘솔, Blu-ray 플레이어, TV 박스, 컴퓨터 등 TV에 연결된 기기의 화면을 조명이 따라갑니다.
- **가장자리에 충실한 색.** Hue 앱에서 설정한 위치를 바탕으로, 각 조명이 가장 가까운 화면 가장자리를 따라갑니다.
- **널리 쓰이는 모든 형식.** 초당 15에서 60프레임(1080p에서는 120프레임도), 144p부터 4K까지, 일반 영상과 HDR을 지원하며, 위아래, 양옆 또는 사방의 검은 띠도 처리합니다. [테스트한 형식](#테스트한-형식)을 참고하세요.
- **어두운 화면에서는 정말 어둡게.** 화면이 검으면 조명이 꺼집니다.
- **TV에서 바로 페어링.** 앱이 Hue Bridge를 찾아 줍니다. 브리지의 버튼을 누르고 엔터테인먼트 영역을 선택하면 끝입니다.
- **TV와 함께 꺼지는 조명.** TV를 끄면 엔터테인먼트 영역의 조명도 꺼집니다. 화면이 돌아오면 조명도 다시 켜집니다.
- **리모컨에 맞춘 인터페이스.** 막대 하나로 모두 조작합니다: 일곱 가지 스타일, 밝기, 엔터테인먼트 영역.
- **작고 독립적인 앱.** 평범한 Java와 약간의 C로 만들었습니다. Gradle도, NDK도, 클라우드도, 원격 측정도 없습니다.

> [!NOTE]
> 앱은 TV의 언어(프랑스어, 그 밖에는 모두 영어) 또는 앱 설정에서 선택한 언어를 따릅니다.

## 스크린샷

| 환영 화면 | 페어링 |
|---|---|
| <img src="../app-welcome.jpg" alt="첫 실행: 흑백 풍경과 Connect 버튼"> | <img src="../app-pairing.jpg" alt="브리지 버튼을 기다리는 중: 화면 둘레의 빛이 남은 시간을 보여 줍니다"> |
| **준비 완료** | **설정** |
| <img src="../app-ready.jpg" alt="브리지 연결됨: 풍경에 색이 돌아오고 조명이 준비되었습니다"> | <img src="../app-menu.jpg" alt="설정 막대 위에 열린 스타일 메뉴"> |

브리지와 방 이름은 예시입니다.

## 호환성

| TV | 루트 있음 | 루트 없음 |
|---|---|---|
| **TCL 55C745, X2 버전**<br>Android 14, `V8-T653T01-LF1V643` | ✅ 테스트함, GhostLock + ReSukiSU 사용 | ✅ 테스트함 |
| TCL 55C7K, 55C7L, C8L | ❔ 테스트 안 함 | ❔ 테스트 안 함, 작동할 가능성이 매우 높음: [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture) 또는 [Universal Ambient Light](https://github.com/vasmarfas/universal-ambient-light)가 그 TV에서 이미 같은 서비스로 화면을 읽고 있습니다 |
| [같은 칩을 쓰는 TCL 모델](#같은-칩을-쓰는-tcl-모델) | ❔ 테스트 안 함 | ❔ 테스트 안 함, 작동할 가능성이 높음 |
| TCL C745와 C845, X1 버전 | ❌ 칩이 달라 작동하지 않을 것으로 예상 | ❌ 칩이 달라 작동하지 않을 것으로 예상 |
| 다른 브랜드 | ❔ 테스트 안 함, 그대로는 작동하기 어려움 | ❔ 테스트 안 함, 그대로는 작동하기 어려움 |

**설치하기 전에 TV를 확인하세요.** **설정 > 시스템 > 정보**를 여세요. Android 14와 `V8-T653T01` 또는 `V8-0012T01`로 시작하는 펌웨어 버전이 필요합니다. 북미 모델은 `T01` 대신 `T02`이고, C8L은 `V8-0015T01`입니다. 모델 이름만으로는 알 수 없습니다. TCL은 C745와 C845를 서로 다른 두 가지 칩으로 판매했고, X2 버전에만 맞는 칩이 들어 있습니다.

| 영상 소스 | 루트 있음 | 루트 없음 |
|---|---|---|
| YouTube, Twitch, Molotov 등 보호되지 않은 동영상, 일반 및 HDR | ✅ 작동함 | ✅ 작동함, 조명이 조금 늦음 |
| Netflix, Disney+, HBO Max, Prime Video, Apple TV, Canal+, Paramount+ (DRM 보호) | ✅ 작동함 | ❌ 조명이 꺼진 채로 유지됨 |
| Crunchyroll 등 보호된 다른 앱 | ❔ 똑같이 작동할 것으로 보이나 시험하지 않음 | ❌ 조명이 꺼진 채로 유지됨 |
| HDCP를 포함한 HDMI 기기 | ✅ 작동함. PlayStation 5의 4K 60Hz HDR에서 HDCP 2.2를 켠 상태로 테스트함 | ❔ 테스트 안 함 |
| 120Hz 또는 VRR을 쓰는 HDMI | ❔ 테스트 안 함 | ❔ 테스트 안 함 |

LumaSync TV는 MediaTek 칩을 쓰는 TV에 있는 두 가지 요소를 이용합니다. 디스플레이 드라이버의 픽셀 모니터(루트 필요)와 캡처 서비스(루트 불필요)입니다. 앱은 색만 요청하며 TV 설정은 전혀 바꾸지 않습니다. 가장 확실한 확인 방법은 앱을 설치하고 동영상을 재생한 뒤 [로그](#문제-해결)를 보는 것입니다.

색은 55C745에서 보정했습니다. 다른 패널에서는 조금 더 선명하거나 조금 더 옅게 보일 수 있습니다.

### 같은 칩을 쓰는 TCL 모델

정확히 이 모델을 가진 사용자들의 자료에서 55C745와 같은 칩과 Android 14를 확인했습니다. 이 중 어떤 모델에서도 LumaSync TV를 실행해 보지 않았으므로 [여러분의 제보](#기여하기)가 도움이 됩니다.

| 시리즈 | 모델 |
|---|---|
| C765, C805, C845, C855, C89 | 55C765X1, 50C805, 55C805, 55C845X2, 75C845X2, 65C855, 85C89B, 65C89K |
| C6K, C7K, C8K | 55C6K, 65C6K, 85C6K, 55C61K, 50C7K, 55C7K, 65C7K, 50C71K, 55C69K, 75C81K, 85C81K |
| C7L, RM7L | 55C7L, 65C7L, 85RM7L |
| Q6C, Q7C, Q7D, QM8B, T8C | 55Q6C, 65Q6C, 98Q6C, 65Q7C, 55Q7D Pro, 65Q7D Pro, 50QM8B, 55QM8B, 85QM8B, 55T8C, 65T8C |
| P745, P8K, P8L, MQLED80 | 98P745, 55P8K, 65P8L, 65P89L, 65MQLED80 |
| 북미 | 55QM751G, 75QM751G, 65QM7K, 75QM8K, 55Q77K, 75T7, 55A400U (같은 칩, 다른 펌웨어) |

다른 크기도 같은 칩을 쓰는 경우가 많지만 항상 그렇지는 않습니다. 55P8K에는 있지만 75P8K에는 없습니다. 비슷해 보여도 칩이 다른 모델이 있으며, 다음 모델은 작동하지 않을 것으로 예상됩니다: 55C645, 55C655, 55C6KS, 55C735, 65C735, 65C935, 55P6K, 55P7K, 75P8K, 55Q651G, 55Q750G, 55QM5K.

출처: [Clean Your TV](https://github.com/Gathin23/cleanyourtv/blob/main/examples/README.md) 목록, 그리고 65C855와 98P745용 [루트 프로젝트](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT/issues).

### 테스트한 형식

테스트용으로 만든 동영상 약 110개를 55C745에서 재생하고 조명과 화면을 비교했습니다:

- **프레임 속도:** 초당 15, 24, 25, 30, 48, 50, 60프레임, 1080p에서는 120프레임도
- **크기:** 144p부터 4K(2160p)까지
- **코덱:** H.264, HEVC, VP9, AV1, MPEG-2, VP8, MPEG-4
- **다이내믹 레인지:** SDR, HDR10, HLG, BT.2020
- **화면 모양:** 16:9, 1.85, 2:1, 2.35에서 2.76, 21:9, 32:9, 4:3, 14:9, 정사각형, 세로, 사방의 검은 띠, 영화 도중에 바뀌는 띠

몇몇 경우에는 미리 읽기를 쓸 수 없어 조명이 화면 자체를 10에서 20ms 뒤에 따라갑니다. 초당 15프레임, 비월 주사 방식의 480i와 576i, 480p보다 작은 영상이 여기에 해당합니다. 비월 주사 방식의 1080i에서는 미리 읽기가 유지됩니다.

### TV 루팅하기

이 저장소에는 루팅 방법이 들어 있지 않습니다. LumaSync TV는 [**Philiphall6**](https://github.com/Philiphall6)의 작업물로 테스트했습니다:

- [ghostlock-tcl-T653T01-ROOT](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT): 임시 루트
- [ReSukiSU_AndroidTV_TCL](https://github.com/Philiphall6/ReSukiSU_AndroidTV_TCL): 루트 권한 관리자

이 프로젝트의 공식 대상은 펌웨어 `V643`을 쓰는 TCL C855입니다. 여기서 사용한 55C745도 펌웨어 버전이 같습니다. 먼저 해당 프로젝트의 안내와 경고를 읽어 주세요.

> [!CAUTION]
> 루팅하면 TV가 멈추거나 손상될 수 있고 보증이 무효가 될 수 있습니다. 이 루트는 임시입니다. 다시 시작할 때마다 사라집니다. TV를 다시 루팅할 때까지 LumaSync TV는 [루트 없음](#호환성) 상태와 똑같이 작동합니다.

## 시작하기

### 필요한 것

- `adb`로 접속할 수 있는 호환 TV: 루팅했거나 USB 디버깅을 계속 켜 둔 것
- 엔터테인먼트 영역을 지원하며 TV와 같은 네트워크에 있는 Philips Hue Bridge
- Hue 앱에서 만든 **엔터테인먼트 영역**(조명은 실제 위치에 배치)

### 1. 설치

[최신 릴리스](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/releases/latest)에서 APK를 내려받은 다음 컴퓨터에서 설치하세요:

```sh
adb connect TV_IP:5555
adb install --user current LumaSyncTV-v0.2.0.apk
```

연결이 거부되면 [문제 해결](#문제-해결)을 참고하세요.

### 2. 화면 접근 권한 주기

- **루트 있음:** TV에서 **LumaSync TV**를 연 다음 루트 관리자에서 허용하세요.
- **루트 없음:** USB 디버깅을 켜 두세요. 처음에는 TV가 디버깅을 허용할지 묻습니다. 이 요청은 자신이 실행 중인 TV에 연결하는 LumaSync TV가 보낸 것입니다. 수락하고, 항상 허용하도록 확인란을 선택하세요.

### 3. 브리지와 페어링하기

1. **Connect**를 선택하세요. 브리지가 여러 개라면 목록에서 본인의 브리지를 고르세요.
2. 1분 안에 브리지의 둥근 버튼을 누르세요. 화면 둘레의 빛이 남은 시간을 보여 줍니다.
3. 막대에 표시된 엔터테인먼트 영역을 확인하고, 필요하면 바꾼 다음 **Get started**를 선택하세요.

동기화가 바로 시작되며, 이후 앱을 열 때마다 다시 시작됩니다. 막대 오른쪽 끝의 설정에서 이 기능을 끌 수 있습니다.

> [!NOTE]
> 브리지 키는 TV에 있는 앱 전용 저장 공간에 남습니다. APK에는 들어 있지 않으며 다른 곳으로 전송되지 않습니다.

### 소스에서 빌드하기

JDK 17, Python 3, clang, `zip`, `curl`, Android SDK 34(build-tools 34.0.0)가 설치된 macOS 또는 Linux(x86-64)가 필요합니다. 빌드는 macOS와 Ubuntu 22.04에서 테스트했습니다. Windows에서는 WSL로 될 수도 있지만 테스트하지 않았습니다.

```sh
git clone https://github.com/Jeeesuuus/lumasync-hue-tcl-tv.git
cd lumasync-hue-tcl-tv
./build.sh                           # build/LumaSyncTV.apk 빌드
TV=TV_IP:5555 ./build.sh install     # 빌드하고 TV에 설치
```

직접 빌드한 버전은 본인의 키로 서명됩니다. 공개된 버전이 이미 설치되어 있다면 먼저 제거하세요.

## 작동 원리

```mermaid
flowchart TB
    V["동영상"] --> P["TV 영상 처리"] --> S["패널"]
    V -. "미리 읽기, 약 0.1에서 0.2초 먼저" .-> E
    S -. "화면 읽기, 실제 색" .-> E
    E["색 엔진"] -->|"DTLS, 초당 60패킷"| B["Hue Bridge"] --> L(("조명"))
```

1. **같은 화면을 두 번 읽기.** 화면 읽기는 패널이 실제로 보여 주는 것을 알려 줍니다. 미리 읽기는 TV가 처리하기 전의 동영상을 봅니다. 엔진은 하나가 다른 하나로 어떻게 바뀌는지 시간과 색 모두에서 학습하고, 프레임마다 확인합니다. 미리 읽기가 틀리면 즉시 버리고 조명은 화면을 따라갑니다.
2. **픽셀 모니터(루트).** 디스플레이 드라이버는 픽셀 하나의 색을 알려 줄 수 있습니다. 앱은 화면 주사에 맞춰 이 픽셀을 가장자리를 따라 움직이며 초당 수천 개의 점을 읽습니다.
3. **캡처 서비스(루트 없음).** 앱은 TV 자체의 디버깅 계정을 이용해 TV의 캡처 서비스에 가로 128, 세로 72픽셀의 아주 작은 이미지를 요청합니다.
4. **가장자리 읽기.** 각 조명은 가장 가까운 가장자리를 따라 띠 하나를 맡습니다. 위나 아래는 높이의 15%, 양옆은 너비의 16%입니다. 검은 띠는 찾아내어 건너뜁니다.
5. **전송.** 색은 Hue Entertainment API를 통해 DTLS로 브리지에 전달됩니다.

**DRM과 HDCP에 대하여:** LumaSync TV는 복제 방지를 우회하거나 제거하지 않습니다. 가장자리를 따라 흩어진 점만 읽어 조명마다 하나의 평균 색으로 바꾸며, 아무것도 녹화하지 않습니다.

### 프로젝트 구성

```text
├── build.sh                 빌드 스크립트, Gradle 불필요
├── java/app/lumasync/tv/
│   ├── HueEngine.java       색 엔진, 조명 배정, 자체 테스트
│   ├── HueNet.java          페어링, Hue REST API, DTLS 전송
│   ├── SyncService.java     읽기 및 전송 스레드
│   ├── Capture.java         캡처 서비스와 통신, 루트 없음
│   ├── Adb.java             최소한의 adb 클라이언트, 루트 없음
│   └── MainActivity.java    TV 인터페이스
├── native/
│   ├── pixel.c              픽셀 모니터로 가장자리 읽기, 루트 있음
│   ├── capture.c            캡처 서비스의 이미지 읽기, 루트 없음
│   ├── edges.h              가장자리 색과 검은 띠 감지
│   ├── test_edges.c         edges.h 테스트
│   ├── test_pixel.c         가상 화면으로 pixel.c 테스트
│   └── elf.py               최소한의 링커, NDK를 대신함
├── res/                     앱의 이미지, 아이콘, 텍스트(영어와 프랑스어)
└── docs/                    이 페이지의 이미지와 번역
```

### 테스트

```sh
# 가장자리 색과 검은 띠
clang -O2 -Wall native/test_edges.c -o /tmp/test_edges && /tmp/test_edges

# 픽셀 읽기, 가상 화면 사용(1분에서 2분)
clang -O2 -w native/test_pixel.c -o /tmp/test_pixel -lm && /tmp/test_pixel

# 색 엔진
javac -encoding UTF-8 -d /tmp/lumasync java/app/lumasync/tv/HueEngine.java
java -ea -cp /tmp/lumasync app.lumasync.tv.HueEngine

# adb 클라이언트, 가상 TV 사용(./build.sh 이후)
java -ea -cp build/classes app.lumasync.tv.Adb
```

각 테스트는 `OK`라고 적힌 줄로 끝납니다. 가상 화면은 무작위라서 우연히 실패할 수 있습니다. 그러면 픽셀 읽기 테스트가 다른 숫자로 처음부터 다시 시작하며, 모두 합쳐 최대 여덟 번 실행됩니다.

## 문제 해결

먼저 로그를 확인하세요:

```sh
adb logcat -s LumaSync
```

| 로그 메시지 | 의미 |
|---|---|
| `pixel monitor, early read` | 가장 좋은 모드: 미리 읽기와 화면 읽기가 모두 작동 중 |
| `pixel monitor` | 화면 읽기만 작동하므로 조명이 조금 늦게 반응함 |
| `capture service`, `capture service, early read` | 같은 두 모드, 루트 없음 |
| `nothing to read` | 재생 중인 것이 없거나, 동영상이 보호되어 있는데 TV가 루팅되지 않았거나, 앱이 화면에 접근할 수 없음 |
| `pixel monitor stopped` … `this TV has none` | 이 TV에서는 픽셀 모니터가 작동하지 않음. 앱이 캡처 서비스로 전환함 |
| `waiting: another app controls the lights` | Hue Sync Box나 다른 앱이 조명을 사용 중. 그 사용이 끝나는 즉시 LumaSync TV가 이어받음 |
| `reconnecting...` | 브리지에 연결할 수 없거나 브리지가 아직 이전 세션을 닫는 중 |
| `access removed`, `area deleted` | 브리지가 더 이상 LumaSync TV를 알아보지 못하거나 Hue 앱에서 영역이 삭제됨. 앱이 해결 방법을 알려 줌 |

<details>
<summary><b>컴퓨터가 TV에 연결되지 않을 때</b></summary>

65Q7D Pro와 65C8L 같은 일부 TV에서는 USB 디버깅만으로 5555번 포트가 열리지 않습니다. 개발자 옵션에서 **무선 디버깅**을 켜고 기기 페어링을 시작한 다음, TV에 표시되는 코드와 포트를 사용하세요:

```sh
adb pair TV_IP:PAIRING_PORT
adb connect TV_IP:CONNECTION_PORT
adb tcpip 5555
adb connect TV_IP:5555
```

루트가 없으면 LumaSync TV도 5555번 포트를 사용합니다. 다시 시작해서 포트가 닫히면 이 과정을 다시 하세요.
</details>

<details>
<summary><b>조명이 전혀 반응하지 않을 때</b></summary>

- TV가 아직 루팅된 상태인지 확인하세요. 임시 루트는 다시 시작할 때마다 사라집니다. 그럴 때는 앱이 화면 위쪽에 알려 줍니다.
- 루트 관리자에서 LumaSync TV가 허용되어 있는지 확인하세요.
- 루트가 없다면 USB 디버깅이 켜져 있는지, TV의 요청을 수락했는지(다시 보려면 LumaSync TV를 다시 여세요), 동영상이 보호되어 있지 않은지 확인하세요.
- 브리지와 동기화하는 다른 앱이나 기기를 모두 멈추세요. 브리지는 한 번에 하나의 동기화 세션만 받습니다.
</details>

<details>
<summary><b>앱에 "Lights already in use"가 표시될 때</b></summary>

Hue Sync Box 또는 컴퓨터의 Hue Sync 앱이 같은 조명을 제어하고 있습니다. 그것을 멈추면 LumaSync TV가 자동으로 이어받습니다. 그때까지 동기화 상태는 **Waiting**입니다.
</details>

<details>
<summary><b>앱에 "This TV isn't supported"가 표시될 때</b></summary>

이 TV에서는 픽셀 모니터도 캡처 서비스도 작동하지 않습니다. 모델, 펌웨어 버전, 로그를 적어 [이슈를 열어 주세요](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/issues).
</details>

<details>
<summary><b>동기화가 저절로 돌아오지 않을 때</b></summary>

- TV를 다시 시작한 뒤에는 LumaSync TV를 한 번 여세요. TV가 부팅될 때 앱을 자동으로 시작해 주는 것은 없습니다. 루트가 임시라면 먼저 TV를 다시 루팅하세요. 대기 모드는 다릅니다. TV를 켜면 동기화가 돌아옵니다.
- 루트가 없으면 TCL TV가 비정상 종료된 앱을 Android가 되살리지 못하게 막을 수도 있습니다. 앱을 다시 열거나, TCL의 보안 앱에서 **Permission Shield**, 이어서 **Auto Launch Permission**을 찾아보세요. 이 메뉴는 테스트용 TV에서 시험하지 않았습니다.
</details>

<details>
<summary><b>앱이 브리지를 찾지 못할 때</b></summary>

- 브리지가 켜져 있고 TV와 같은 네트워크에 있는지 확인하세요.
- **Enter address**를 선택하고 브리지 주소를 입력하세요. 주소는 Hue 앱의 브리지 설정에서 확인할 수 있습니다.
</details>

<details>
<summary><b>조명이 빠르거나 늦을 때</b></summary>

앱은 브리지와 조명의 지연을 보완하기 위해 화면에 표시되기 75ms 전에 색을 보냅니다. 루팅한 TV에서는 동영상을 재생하는 동안 이 값을 바꿀 수 있습니다. 조명이 늦으면 더 큰 숫자를, 빠르면 더 작은 숫자를 쓰세요.

```sh
adb shell "su -c 'am startservice --user 0 -n app.lumasync.tv/.SyncService --ei lightLead 75'"
```

스타일도 영향을 줍니다. **Game**이 가장 빠르고, **Comfort**와 **Relax**는 일부러 느리게 만들었습니다.
</details>

## 알려진 제한 사항

- 한 사람이 TV 모델 하나에서만 테스트했습니다.
- 앱은 브리지의 인증서를 검증하지 않고 받아들입니다. 신뢰하는 네트워크에서 사용하세요.
- 동영상이 초당 24 또는 25프레임으로 시작되면, 미리 읽기가 이어받기 전까지 최대 0.5초 동안 조명이 화면을 따라갑니다.
- 동영상을 열자마자 닫는 일을 여러 번 되풀이하면, 테스트한 TV는 가벼운 동영상(SDR, 1080p와 초당 30프레임까지)을 그래픽 칩으로 표시합니다. 미리 읽기는 거기서 아무것도 보지 못하므로, TV를 다시 시작할 때까지 조명이 화면을 10에서 20ms 뒤에 따라갑니다.
- 검은색이 아닌 짙은 회색 띠는 희미한 빛을 남깁니다.
- Dolby Vision은 작동하지만 색을 보정하지 않았습니다.

## 기여하기

이슈와 풀 리퀘스트를 환영합니다. 지금 가장 도움이 되는 것은 다음과 같습니다:

- 다른 TCL 모델의 **호환성 제보**: 모델, 펌웨어 버전, 루팅 방법, 로그 내용
- 인터페이스 **번역**: `res/values/strings.xml`을 `res/values-<language code>/strings.xml`로 번역한 다음 `MainActivity.java`의 설정 메뉴에 언어를 추가하세요
- [호환성](#호환성)에 없는 **스트리밍 앱에 대한 의견**
- **HDMI 기기에 대한 의견**: 콘솔, 플레이어, TV 박스, 컴퓨터, 120Hz, VRR

질문이 있거나 결과를 나누고 싶다면 [Discord 서버](https://discord.gg/dEUrHhsntb)에 참여하세요.

로그나 스크린샷을 올리기 전에 브리지 주소, 키, 방 이름을 지우세요.

## 만든 사람

[@Jeeesuuus](https://github.com/Jeeesuuus)가 만들고 관리합니다.

## 감사의 말

- [Philiphall6](https://github.com/Philiphall6): 테스트에 사용한 TCL 루트와 루트 관리자
- [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture): 루트 없는 모드가 이용하는 MediaTek 캡처 서비스에 관한 자료
- [Clean Your TV](https://github.com/Gathin23/cleanyourtv): TCL 모델 목록
- [Bouncy Castle](https://www.bouncycastle.org/): DTLS. 자체 라이선스를 따릅니다. [THIRD_PARTY_NOTICES.txt](../../THIRD_PARTY_NOTICES.txt)를 참고하세요.

## 라이선스

[MIT 라이선스](../../LICENSE)로 배포됩니다.

LumaSync TV는 독립 프로젝트입니다. Signify, Philips, TCL, MediaTek, Google, 어떤 스트리밍 서비스나 루트 도구 제작자와도 제휴 관계가 없으며 이들의 보증을 받지 않습니다. "Philips Hue"와 그 밖의 제품 이름은 각 소유자의 상표이며, 여기서는 호환성을 설명하기 위해서만 사용합니다.
