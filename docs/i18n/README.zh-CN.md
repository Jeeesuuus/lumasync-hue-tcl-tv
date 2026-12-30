<p align="center">
  <img src="../banner.png" alt="LumaSync TV：画面边缘的色彩延伸到电视后方的墙面" width="100%">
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
  <a href="README.ko.md">한국어</a> •
  <b>简体中文</b><br>
  <sub>译自英文版，英文版会最先更新。欢迎指正。</sub>
</p>

---

<p align="center">
  <b>让 Philips Hue 灯光与画面同步，完全在搭载 Android TV 的 TCL 电视上运行。</b><br>
  获取 root 后，还能跟随受 DRM 保护的流媒体（Netflix、Disney+、HBO Max 等）<br>
  以及游戏机、播放器、电视盒子等 HDMI 设备，无需关闭 HDCP。
</p>

<p align="center">
  <a href="#功能">功能</a> •
  <a href="#截图">截图</a> •
  <a href="#兼容性">兼容性</a> •
  <a href="#开始使用">开始使用</a> •
  <a href="#工作原理">工作原理</a> •
  <a href="#疑难解答">疑难解答</a> •
  <a href="#参与贡献">参与贡献</a>
</p>

---

LumaSync TV 读取电视上显示的画面，每秒约 60 次把匹配的颜色发送到你的 Hue 灯具。每盏灯都会延续它旁边的那部分画面，看起来就像画面溢出到了墙上。

一切都在电视上运行，不需要一直开着电脑，也不需要购买 HDMI 盒子。

<p align="center">
  <img src="../app-wave.webp" alt="开启同步：一道色彩从电源按钮扩散开来，让黑白风景焕发生机" width="720">
</p>

> [!WARNING]
> 到目前为止，LumaSync TV 只在 **一台电视上测试过：TCL 55C745，X2 版**。其他一些 TCL 型号使用相同的芯片，但还没有在它们上面试过 LumaSync TV。受保护的视频和最佳的同步效果都需要 root。开始之前请先阅读[兼容性](#兼容性)。

## 功能

- **灯光与画面同步。** 应用会在电视处理完视频之前读取视频，并提前一点发送每种颜色，以弥补灯具的延迟。在测试用的电视上，灯光变化与屏幕只相差百分之几秒。
- **支持受 DRM 保护的内容（root）。** 在截取屏幕的工具里，受保护的视频通常是一片黑。LumaSync TV 读取的是最终画面边缘的颜色，所以无论使用哪个应用，灯光都能继续跟随影片。
- **支持 HDMI 设备，包括 HDCP（root）。** 灯光会跟随接在电视上的设备：游戏机、蓝光播放器、电视盒子或电脑。
- **边缘颜色准确。** 每盏灯根据你在 Hue 应用中设置的位置，跟随离它最近的画面边缘。
- **支持所有常见格式。** 每秒 15 到 60 帧，1080p 下还支持 120 帧，从 144p 到 4K，标准和 HDR，黑边在上方、两侧或四周都可以。参见[测试过的格式](#测试过的格式)。
- **画面暗时，灯光也真正暗下来。** 屏幕全黑时，灯会熄灭。
- **在电视上配对。** 应用会找到你的 Hue Bridge。按下它的按钮，选择一个娱乐区域，就完成了。
- **灯随电视一起关闭。** 关闭电视时，娱乐区域里的灯也会关闭。画面恢复时，灯也会恢复。
- **适合遥控器的界面。** 一个控制栏搞定一切：七种风格、亮度和你的娱乐区域。
- **小巧独立。** 只有简单的 Java 和少量 C。没有 Gradle，没有 NDK，没有云端，也没有遥测。

> [!NOTE]
> 应用会跟随电视的语言（法语，其他情况均为英语），也可以在应用设置中选择语言。

## 截图

| 欢迎 | 配对 |
|---|---|
| <img src="../app-welcome.jpg" alt="首次启动：黑白风景和 Connect 按钮"> | <img src="../app-pairing.jpg" alt="等待按下桥接器按钮：屏幕四周的光显示剩余时间"> |
| **准备就绪** | **设置** |
| <img src="../app-ready.jpg" alt="桥接器已连接：风景变为彩色，灯光准备就绪"> | <img src="../app-menu.jpg" alt="控制栏上方打开的风格菜单"> |

桥接器和房间的名称仅为示例。

## 兼容性

| 电视 | 有 root | 无 root |
|---|---|---|
| **TCL 55C745，X2 版**<br>Android 14，`V8-T653T01-LF1V643` | ✅ 已测试，使用 GhostLock + ReSukiSU | ✅ 已测试 |
| TCL 55C7K、55C7L 和 C8L | ❔ 未测试 | ❔ 未测试，很可能可用：[HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture) 或 [Universal Ambient Light](https://github.com/vasmarfas/universal-ambient-light) 已经通过同一服务在这些电视上读取画面 |
| [使用相同芯片的 TCL 型号](#使用相同芯片的-tcl-型号) | ❔ 未测试 | ❔ 未测试，可能可用 |
| TCL C745 和 C845，X1 版 | ❌ 芯片不同，预计无法使用 | ❌ 芯片不同，预计无法使用 |
| 其他品牌 | ❔ 未测试，直接使用的可能性很小 | ❔ 未测试，直接使用的可能性很小 |

**安装之前先检查你的电视。** 打开 **设置 > 系统 > 关于**。需要 Android 14，以及以 `V8-T653T01` 或 `V8-0012T01` 开头的固件版本。北美型号是 `T02` 而不是 `T01`，C8L 则是 `V8-0015T01`。只看型号名称是不够的：TCL 销售的 C745 和 C845 有两种不同的芯片，只有 X2 版使用的是合适的芯片。

| 来源 | 有 root | 无 root |
|---|---|---|
| YouTube、Twitch、Molotov 和其他未受保护的视频，标准和 HDR | ✅ 可用 | ✅ 可用，灯光稍晚一点 |
| Netflix、Disney+、HBO Max、Prime Video、Apple TV、Canal+、Paramount+（受 DRM 保护） | ✅ 可用 | ❌ 灯保持熄灭 |
| Crunchyroll 和其他受保护的应用 | ❔ 应该同样可用，尚未试过 | ❌ 灯保持熄灭 |
| HDMI 设备，包括 HDCP | ✅ 可用。已用 PlayStation 5 在 4K 60 Hz HDR、HDCP 2.2 开启的情况下测试 | ❔ 未测试 |
| 120 Hz 或 VRR 的 HDMI | ❔ 未测试 | ❔ 未测试 |

LumaSync TV 依靠采用 MediaTek 芯片的电视中的两个组件：显示驱动的像素监视器（需要 root）和捕获服务（无需 root）。它只向它们查询颜色，不会更改电视的任何设置。最可靠的检查方法是安装应用，播放一段视频，然后查看[日志](#疑难解答)。

颜色是在 55C745 上校准的。在其他面板上，颜色可能会稍微鲜艳一些或稍微淡一些。

### 使用相同芯片的 TCL 型号

来自这些型号机主的数据显示，它们使用与 55C745 相同的芯片，系统为 Android 14。LumaSync TV 还没有在其中任何一款上试过，所以[你的反馈](#参与贡献)会很有帮助。

| 系列 | 型号 |
|---|---|
| C765, C805, C845, C855, C89 | 55C765X1, 50C805, 55C805, 55C845X2, 75C845X2, 65C855, 85C89B, 65C89K |
| C6K, C7K, C8K | 55C6K, 65C6K, 85C6K, 55C61K, 50C7K, 55C7K, 65C7K, 50C71K, 55C69K, 75C81K, 85C81K |
| C7L, RM7L | 55C7L, 65C7L, 85RM7L |
| Q6C, Q7C, Q7D, QM8B, T8C | 55Q6C, 65Q6C, 98Q6C, 65Q7C, 55Q7D Pro, 65Q7D Pro, 50QM8B, 55QM8B, 85QM8B, 55T8C, 65T8C |
| P745, P8K, P8L, MQLED80 | 98P745, 55P8K, 65P8L, 65P89L, 65MQLED80 |
| 北美 | 55QM751G、75QM751G、65QM7K、75QM8K、55Q77K、75T7、55A400U（芯片相同，固件不同） |

其他尺寸通常使用相同的芯片，但并非总是如此：55P8K 是，75P8K 不是。有些型号看起来很接近，但芯片不同，因此预计无法使用：55C645、55C655、55C6KS、55C735、65C735、65C935、55P6K、55P7K、75P8K、55Q651G、55Q750G、55QM5K。

资料来源：[Clean Your TV](https://github.com/Gathin23/cleanyourtv/blob/main/examples/README.md) 的型号清单，以及面向 65C855 和 98P745 的 [root 项目](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT/issues)。

### 测试过的格式

在 55C745 上播放了约 110 段专门生成的测试视频，并将灯光与画面进行了对比：

- **帧率：** 每秒 15、24、25、30、48、50 和 60 帧，1080p 下还有 120 帧
- **尺寸：** 144p 到 4K（2160p）
- **编码：** H.264、HEVC、VP9、AV1、MPEG-2、VP8、MPEG-4
- **动态范围：** SDR、HDR10、HLG、BT.2020
- **画面比例：** 16:9、1.85、2:1、2.35 到 2.76、21:9、32:9、4:3、14:9、方形、竖屏、四周黑边、影片中途变化的黑边

少数情况下无法提前读取，灯光会跟随屏幕本身，延迟 10 到 20 毫秒：每秒 15 帧、隔行扫描的 480i 和 576i，以及小于 480p 的所有视频。隔行扫描的 1080i 仍可提前读取。

### 获取电视的 root 权限

本仓库不包含任何 root 方法。LumaSync TV 使用 [**Philiphall6**](https://github.com/Philiphall6) 的成果进行测试：

- [ghostlock-tcl-T653T01-ROOT](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT)：临时 root
- [ReSukiSU_AndroidTV_TCL](https://github.com/Philiphall6/ReSukiSU_AndroidTV_TCL)：root 权限管理器

该项目官方针对的是固件为 `V643` 的 TCL C855。这里使用的 55C745 固件版本相同。请先阅读该项目的说明和警告。

> [!CAUTION]
> 获取 root 可能导致电视死机或损坏，也可能使保修失效。这种 root 是临时的：每次重启都会失效。在重新获取 root 之前，LumaSync TV 会像[无 root](#兼容性) 时一样工作。

## 开始使用

### 要求

- 一台可以通过 `adb` 连接的兼容电视：已获取 root，或一直开启 USB 调试
- 一个支持娱乐区域的 Philips Hue Bridge，与电视在同一网络中
- 一个在 Hue 应用中创建的 **娱乐区域**，灯具按实际位置摆放

### 1. 安装

从[最新版本](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/releases/latest)下载 APK，然后从电脑安装到电视：

```sh
adb connect TV_IP:5555
adb install --user current LumaSyncTV-v0.2.0.apk
```

如果连接被拒绝，请参见[疑难解答](#疑难解答)。

### 2. 允许访问画面

- **有 root：** 在电视上打开 **LumaSync TV**，然后在 root 管理器中允许它。
- **无 root：** 保持 USB 调试开启。第一次使用时，电视会询问是否允许调试：这个请求来自 LumaSync TV 本身，它会连接到自己所在的电视。请接受，并勾选始终允许。

### 3. 与桥接器配对

1. 选择 **Connect**。如果有多个桥接器，请在列表中选择你的那个。
2. 在一分钟内按下桥接器上的圆形按钮。屏幕四周的光显示剩余时间。
3. 查看控制栏中显示的娱乐区域，需要时进行更改，然后选择 **Get started**。

同步会立即开始，以后每次打开应用也会自动开始。可以在控制栏最右端的设置中关闭这一功能。

> [!NOTE]
> 桥接器的密钥保存在电视上应用的私有存储中。它们不在 APK 里，也绝不会发送到其他任何地方。

### 从源代码构建

需要 macOS 或 Linux（x86-64），并安装 JDK 17、Python 3、clang、`zip`、`curl` 和 Android SDK 34（build-tools 34.0.0）。构建已在 macOS 和 Ubuntu 22.04 上测试。在 Windows 上，WSL 也许可用，但未经测试。

```sh
git clone https://github.com/Jeeesuuus/lumasync-hue-tcl-tv.git
cd lumasync-hue-tcl-tv
./build.sh                           # 构建 build/LumaSyncTV.apk
TV=TV_IP:5555 ./build.sh install     # 构建并安装到电视
```

你构建的版本使用你自己的密钥签名。如果已经安装了发布版本，请先将其卸载。

## 工作原理

```mermaid
flowchart TB
    V["视频"] --> P["电视画面处理"] --> S["面板"]
    V -. "提前读取，约早 0.1 到 0.2 秒" .-> E
    S -. "屏幕读取，真实颜色" .-> E
    E["颜色引擎"] -->|"DTLS，每秒 60 个数据包"| B["Hue Bridge"] --> L(("灯具"))
```

1. **同一画面读取两次。** 屏幕读取得到的是面板真正显示的内容。提前读取看到的是电视处理之前的视频。引擎会学习两者在时间和颜色上的对应关系，并在每一帧上进行检查。如果提前读取有误，会立即弃用，灯光改为跟随屏幕。
2. **像素监视器（root）。** 显示驱动可以报告单个像素的颜色。应用让这个像素随着屏幕扫描沿边缘移动，每秒读取数千个点。
3. **捕获服务（无 root）。** 应用使用电视自身的调试账户，向电视的捕获服务请求 128 × 72 像素的小图像。
4. **边缘取样。** 每盏灯分配到最近边缘的一条区域：上方或下方为高度的 15%，两侧为宽度的 16%。黑边会被识别并跳过。
5. **传输。** 颜色通过 Hue Entertainment API，经由 DTLS 发送到桥接器。

**关于 DRM 和 HDCP：** LumaSync TV 不会绕过或移除防拷贝保护。它只读取边缘上分散的点，把它们变成每盏灯的一个平均颜色，并且不录制任何内容。

### 项目结构

```text
├── build.sh                 构建脚本，无需 Gradle
├── java/app/lumasync/tv/
│   ├── HueEngine.java       颜色引擎、灯具分配、自检
│   ├── HueNet.java          配对、Hue REST API 和 DTLS 传输
│   ├── SyncService.java     读取和传输线程
│   ├── Capture.java         与捕获服务通信，无需 root
│   ├── Adb.java             精简的 adb 客户端，无需 root
│   └── MainActivity.java    电视界面
├── native/
│   ├── pixel.c              用像素监视器读取边缘，需要 root
│   ├── capture.c            读取捕获服务的图像，无需 root
│   ├── edges.h              边缘颜色和黑边检测
│   ├── test_edges.c         测试 edges.h
│   ├── test_pixel.c         用模拟屏幕测试 pixel.c
│   └── elf.py               精简的链接器，代替 NDK
├── res/                     应用的图片、图标和文字，英语和法语
└── docs/                    本页面的图片和翻译
```

### 测试

```sh
# 边缘颜色和黑边
clang -O2 -Wall native/test_edges.c -o /tmp/test_edges && /tmp/test_edges

# 像素读取器，使用模拟屏幕（一两分钟）
clang -O2 -w native/test_pixel.c -o /tmp/test_pixel -lm && /tmp/test_pixel

# 颜色引擎
javac -encoding UTF-8 -d /tmp/lumasync java/app/lumasync/tv/HueEngine.java
java -ea -cp /tmp/lumasync app.lumasync.tv.HueEngine

# adb 客户端，使用模拟电视（在 ./build.sh 之后）
java -ea -cp build/classes app.lumasync.tv.Adb
```

每项测试都以一行 `OK` 结束。模拟屏幕是随机的，所以某项检查可能碰巧失败：这时像素读取器测试会换一组数字重新开始，总共最多运行八次。

## 疑难解答

先查看日志：

```sh
adb logcat -s LumaSync
```

| 日志消息 | 含义 |
|---|---|
| `pixel monitor, early read` | 最佳模式：提前读取和屏幕读取均已启用 |
| `pixel monitor` | 仅屏幕读取，因此灯光反应稍晚 |
| `capture service`, `capture service, early read` | 同样的两种模式，无 root |
| `nothing to read` | 没有播放内容；或视频受保护而电视没有 root；或应用无法访问画面 |
| `pixel monitor stopped` … `this TV has none` | 像素监视器在这台电视上不可用。应用改用捕获服务 |
| `waiting: another app controls the lights` | Hue Sync Box 或其他应用正在使用这些灯。一旦它停止，LumaSync TV 就会接管 |
| `reconnecting...` | 无法连接桥接器，或桥接器仍在关闭上一个会话 |
| `access removed`, `area deleted` | 桥接器不再识别 LumaSync TV，或该区域已在 Hue 应用中被删除。应用会提示该怎么做 |

<details>
<summary><b>电脑无法连接到电视</b></summary>

在某些电视上，例如 65Q7D Pro 和 65C8L，仅开启 USB 调试不会打开 5555 端口。请在开发者选项中开启 **无线调试**，开始配对设备，然后使用电视上显示的代码和端口：

```sh
adb pair TV_IP:PAIRING_PORT
adb connect TV_IP:CONNECTION_PORT
adb tcpip 5555
adb connect TV_IP:5555
```

没有 root 时，LumaSync TV 也使用 5555 端口。如果重启后端口关闭，请重复以上步骤。
</details>

<details>
<summary><b>灯完全没有反应</b></summary>

- 检查电视是否仍有 root：临时 root 每次重启都会失效。应用会在屏幕顶部提示。
- 检查 root 管理器中是否已允许 LumaSync TV。
- 没有 root 时，检查 USB 调试是否开启、是否已接受电视的请求（重新打开 LumaSync TV 可再次看到），以及视频是否未受保护。
- 停止与桥接器同步的其他所有应用或设备。桥接器一次只接受一个同步会话。
</details>

<details>
<summary><b>应用显示“Lights already in use”</b></summary>

Hue Sync Box 或电脑上的 Hue Sync 应用正在控制同一批灯。请将其停止：LumaSync TV 会自动接管。在此之前，同步状态为 **Waiting**。
</details>

<details>
<summary><b>应用显示“This TV isn't supported”</b></summary>

像素监视器和捕获服务在这台电视上都不可用。请[提交 issue](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/issues)，并附上型号、固件版本和日志。
</details>

<details>
<summary><b>同步没有自动恢复</b></summary>

- 电视重启后，请打开一次 LumaSync TV：电视启动时不会自动运行它。如果你的 root 是临时的，请先重新获取 root。待机则不同：打开电视后同步会自动恢复。
- 没有 root 时，TCL 电视还可能阻止 Android 重新启动崩溃的应用。请重新打开它，或在 TCL 的安全应用中查找 **Permission Shield**，然后是 **Auto Launch Permission**。这个菜单没有在测试用的电视上试过。
</details>

<details>
<summary><b>应用找不到桥接器</b></summary>

- 检查桥接器是否已通电，并与电视在同一网络中。
- 选择 **Enter address**，输入桥接器的地址。可以在 Hue 应用的桥接器设置中找到它。
</details>

<details>
<summary><b>灯光过早或过晚</b></summary>

应用会在屏幕显示之前 75 毫秒发送颜色，以弥补桥接器和灯具的延迟。在已获取 root 的电视上，可以在播放视频时修改这个数值：灯光偏晚就用更大的数字，偏早就用更小的数字。

```sh
adb shell "su -c 'am startservice --user 0 -n app.lumasync.tv/.SyncService --ei lightLead 75'"
```

风格也有影响：**Game** 最快，**Comfort** 和 **Relax** 有意设计得较慢。
</details>

## 已知限制

- 仅由一个人在一款电视上测试。
- 应用接受桥接器的证书，但不做验证。请在你信任的网络中使用。
- 当视频以每秒 24 或 25 帧开始播放时，灯光会先跟随屏幕，最多半秒后切换为提前读取。
- 如果多次在打开视频后立即关闭，测试用的电视会改用图形芯片显示轻量视频（SDR，最高 1080p、每秒 30 帧）。提前读取在那里什么也看不到，所以灯光会跟随屏幕，延迟 10 到 20 毫秒，直到电视重启。
- 深灰色而非黑色的边条会留下微弱的光。
- Dolby Vision 可用，但其颜色未经校准。

## 参与贡献

欢迎提交 issue 和 pull request。目前最有用的贡献：

- 其他 TCL 型号的 **兼容性报告**：型号、固件版本、root 方法和日志内容
- 界面 **翻译**：将 `res/values/strings.xml` 翻译为 `res/values-<language code>/strings.xml`，然后在 `MainActivity.java` 的设置菜单中添加该语言
- 对[兼容性](#兼容性)中未列出的 **流媒体应用的反馈**
- **HDMI 设备的反馈**：游戏机、播放器、电视盒子、电脑、120 Hz 和 VRR

如需提问或分享结果，欢迎加入 [Discord 服务器](https://discord.gg/dEUrHhsntb)。

发布日志或截图之前，请删除桥接器的地址、你的密钥和房间名称。

## 作者

由 [@Jeeesuuus](https://github.com/Jeeesuuus) 创建和维护。

## 致谢

- [Philiphall6](https://github.com/Philiphall6)：提供测试中使用的 TCL root 和 root 管理器
- [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture)：提供关于 MediaTek 捕获服务的说明，无 root 模式正是依靠该服务
- [Clean Your TV](https://github.com/Gathin23/cleanyourtv)：提供 TCL 型号清单
- [Bouncy Castle](https://www.bouncycastle.org/)：提供 DTLS。它保留自己的许可证，参见 [THIRD_PARTY_NOTICES.txt](../../THIRD_PARTY_NOTICES.txt)。

## 许可证

基于 [MIT 许可证](../../LICENSE)发布。

LumaSync TV 是一个独立项目，与 Signify、Philips、TCL、MediaTek、Google、任何流媒体服务或 root 工具的作者均无关联，也未获得其认可。“Philips Hue”及其他产品名称是其所有者的商标，此处仅用于说明兼容性。
