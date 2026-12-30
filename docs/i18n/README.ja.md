<p align="center">
  <img src="../banner.png" alt="LumaSync TV: 映像の端の色が、テレビの後ろの壁へと続いています" width="100%">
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
  <b>日本語</b> •
  <a href="README.ko.md">한국어</a> •
  <a href="README.zh-CN.md">简体中文</a><br>
  <sub>英語版からの翻訳です。英語版が先に更新されます。修正の提案を歓迎します。</sub>
</p>

---

<p align="center">
  <b>Philips Hue の照明を映像に連動させるアプリです。すべて TCL の Android TV 上で動きます。</b><br>
  root があれば、DRM で保護された動画配信（Netflix、Disney+、HBO Max など）や、<br>
  HDCP を有効にしたままのゲーム機、プレーヤー、TV ボックスなどの HDMI 機器にも連動します。
</p>

<p align="center">
  <a href="#機能">機能</a> •
  <a href="#スクリーンショット">スクリーンショット</a> •
  <a href="#対応状況">対応状況</a> •
  <a href="#はじめに">はじめに</a> •
  <a href="#仕組み">仕組み</a> •
  <a href="#トラブルシューティング">トラブルシューティング</a> •
  <a href="#貢献する">貢献する</a>
</p>

---

LumaSync TV は、テレビに映っている映像を読み取り、それに合った色を Hue の照明へ毎秒約 60 回送ります。それぞれの照明が、すぐ隣にある映像の続きを映し出すので、映像が壁へ広がっていくように見えます。

すべてがテレビ本体で動きます。つけっぱなしのパソコンも、HDMI ボックスの購入も必要ありません。

<p align="center">
  <img src="../app-wave.webp" alt="連動をオンにする様子: 電源ボタンから色の波が広がり、白黒の風景に命が宿ります" width="720">
</p>

> [!WARNING]
> LumaSync TV をこれまでにテストしたのは **1 台のテレビだけ（TCL 55C745、X2 版）** です。同じチップを積んだ TCL の機種はほかにもありますが、そこでは試していません。保護された動画と、最も正確なタイミングには root が必要です。始める前に[対応状況](#対応状況)をお読みください。

## 機能

- **映像とぴったり合う照明。** テレビが映像の処理を終える前にアプリが動画を読み取り、照明の遅れを補うために、それぞれの色を少し早めに送ります。テスト用のテレビでは、画面と照明の変化のずれは百分の数秒ほどです。
- **DRM で保護されたコンテンツに対応（root）。** 画面を取り込む方式のツールでは、保護された動画はたいてい真っ黒になります。LumaSync TV は代わりに、最終的な映像の端の色を読み取るので、どのアプリでも照明が映画に連動し続けます。
- **HDCP を含む HDMI 機器に対応（root）。** ゲーム機、Blu-ray プレーヤー、TV ボックス、パソコンなど、テレビにつないだ機器に照明が連動します。
- **端の色を正確に再現。** Hue アプリで設定した位置をもとに、それぞれの照明が、いちばん近い映像の端に連動します。
- **一般的な形式すべてに対応。** 毎秒 15～60 フレーム（1080p では 120 も）、144p から 4K まで、標準と HDR。上下、左右、四辺の黒帯にも対応します。[テスト済みの形式](#テスト済みの形式)をご覧ください。
- **暗い映像では、本当に暗く。** 画面が真っ黒になると、照明も消えます。
- **テレビの上でペアリング。** アプリが Hue Bridge を見つけます。そのボタンを押し、エンターテイメントエリアを選べば完了です。
- **テレビと一緒に消灯。** テレビを消すと、エンターテイメントエリアの照明も消えます。映像が戻ると、照明も戻ります。
- **リモコンで使いやすい画面。** 操作はひとつのバーにまとまっています。7 種類のスタイル、明るさ、エンターテイメントエリアを選べます。
- **小さくて自己完結。** シンプルな Java と少しの C だけ。Gradle も NDK もクラウドもテレメトリもありません。

> [!NOTE]
> アプリの言語はテレビの言語に従います（フランス語、それ以外はすべて英語）。アプリの設定で選ぶこともできます。

## スクリーンショット

| ようこそ | ペアリング |
|---|---|
| <img src="../app-welcome.jpg" alt="最初の起動: 白黒の風景と Connect ボタン"> | <img src="../app-pairing.jpg" alt="ブリッジのボタンを待っている画面: 画面を囲む光が残り時間を示します"> |
| **準備完了** | **設定** |
| <img src="../app-ready.jpg" alt="ブリッジに接続: 風景に色がつき、照明の準備が整いました"> | <img src="../app-menu.jpg" alt="設定バーの上に開いたスタイルのメニュー"> |

ブリッジと部屋の名前は一例です。

## 対応状況

| テレビ | root あり | root なし |
|---|---|---|
| **TCL 55C745、X2 版**<br>Android 14、`V8-T653T01-LF1V643` | ✅ テスト済み（GhostLock + ReSukiSU を使用） | ✅ テスト済み |
| TCL 55C7K、55C7L、C8L | ❔ 未テスト | ❔ 未テスト、動く可能性がとても高い: [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture) または [Universal Ambient Light](https://github.com/vasmarfas/universal-ambient-light) が、同じサービスを通じてすでに映像を読み取っています |
| [同じチップを積んだ TCL の機種](#同じチップを積んだ-tcl-の機種) | ❔ 未テスト | ❔ 未テスト、動く可能性が高い |
| TCL C745 と C845、X1 版 | ❌ チップが違うため、動かない見込み | ❌ チップが違うため、動かない見込み |
| ほかのメーカー | ❔ 未テスト、そのままでは動かない可能性が高い | ❔ 未テスト、そのままでは動かない可能性が高い |

**インストールの前にテレビを確認してください。** **設定 > システム > デバイス情報** を開きます。Android 14 と、`V8-T653T01` または `V8-0012T01` で始まるファームウェアが必要です。北米の機種は `T01` の代わりに `T02`、C8L は `V8-0015T01` です。機種名だけでは判断できません。TCL は C745 と C845 を 2 種類のチップで販売しており、対応するチップを積んでいるのは X2 版だけです。

| 再生元 | root あり | root なし |
|---|---|---|
| YouTube、Twitch、Molotov など、保護されていない動画（標準と HDR） | ✅ 動作します | ✅ 動作します（照明は少し遅れます） |
| Netflix、Disney+、HBO Max、Prime Video、Apple TV、Canal+、Paramount+（DRM で保護） | ✅ 動作します | ❌ 照明は消えたままです |
| Crunchyroll など、保護されたほかのアプリ | ❔ 同じように動くはずですが、試していません | ❌ 照明は消えたままです |
| HDCP を含む HDMI 機器 | ✅ 動作します。PlayStation 5 の 4K 60 Hz HDR、HDCP 2.2 有効でテスト済み | ❔ 未テスト |
| 120 Hz または VRR の HDMI | ❔ 未テスト | ❔ 未テスト |

LumaSync TV は、MediaTek チップのテレビにある 2 つの仕組みを使います。ディスプレイドライバーのピクセルモニター（root あり）と、キャプチャーサービス（root なし）です。アプリは色を問い合わせるだけで、テレビの設定は一切変更しません。いちばん確実な確認方法は、アプリを入れて動画を再生し、[ログ](#トラブルシューティング)を見ることです。

色は 55C745 で調整しました。ほかのパネルでは、少し鮮やかに、または少し淡く見えることがあります。

### 同じチップを積んだ TCL の機種

次の機種の所有者による報告から、55C745 と同じチップと Android 14 を確認しています。LumaSync TV はどの機種でも試していないので、[あなたの報告](#貢献する)が役に立ちます。

| シリーズ | 機種 |
|---|---|
| C765, C805, C845, C855, C89 | 55C765X1, 50C805, 55C805, 55C845X2, 75C845X2, 65C855, 85C89B, 65C89K |
| C6K, C7K, C8K | 55C6K, 65C6K, 85C6K, 55C61K, 50C7K, 55C7K, 65C7K, 50C71K, 55C69K, 75C81K, 85C81K |
| C7L, RM7L | 55C7L, 65C7L, 85RM7L |
| Q6C, Q7C, Q7D, QM8B, T8C | 55Q6C, 65Q6C, 98Q6C, 65Q7C, 55Q7D Pro, 65Q7D Pro, 50QM8B, 55QM8B, 85QM8B, 55T8C, 65T8C |
| P745, P8K, P8L, MQLED80 | 98P745, 55P8K, 65P8L, 65P89L, 65MQLED80 |
| 北米 | 55QM751G、75QM751G、65QM7K、75QM8K、55Q77K、75T7、55A400U（同じチップ、別のファームウェア） |

ほかのサイズも同じチップであることが多いのですが、例外もあります。55P8K には載っていますが、75P8K には載っていません。よく似ていてもチップが違う機種があり、次の機種は動かない見込みです: 55C645、55C655、55C6KS、55C735、65C735、65C935、55P6K、55P7K、75P8K、55Q651G、55Q750G、55QM5K。

出典: [Clean Your TV](https://github.com/Gathin23/cleanyourtv/blob/main/examples/README.md) の機種一覧と、65C855 と 98P745 向けの [root プロジェクト](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT/issues)。

### テスト済みの形式

テスト用に作った約 110 本の動画を 55C745 で再生し、照明と映像を比べました。

- **フレームレート:** 毎秒 15、24、25、30、48、50、60 フレーム、1080p では 120 も
- **サイズ:** 144p から 4K（2160p）まで
- **コーデック:** H.264、HEVC、VP9、AV1、MPEG-2、VP8、MPEG-4
- **ダイナミックレンジ:** SDR、HDR10、HLG、BT.2020
- **画面の形:** 16:9、1.85、2:1、2.35～2.76、21:9、32:9、4:3、14:9、正方形、縦長、四辺の黒帯、映画の途中で変わる黒帯

一部の場合、先読みが使えず、照明は画面そのものに 10～20 ms 遅れて連動します。毎秒 15 フレーム、インターレースの 480i と 576i、480p より小さい映像がこれにあたります。インターレースの 1080i では先読みが使えます。

### テレビを root 化する

このリポジトリに root 化の方法は含まれていません。LumaSync TV は [**Philiphall6**](https://github.com/Philiphall6) の成果物を使ってテストしました。

- [ghostlock-tcl-T653T01-ROOT](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT): 一時的な root
- [ReSukiSU_AndroidTV_TCL](https://github.com/Philiphall6/ReSukiSU_AndroidTV_TCL): root 権限の管理アプリ

このプロジェクトの正式な対象は、ファームウェア `V643` の TCL C855 です。ここで使った 55C745 のファームウェアも同じバージョンです。先にプロジェクトの説明と警告をお読みください。

> [!CAUTION]
> root 化すると、テレビが停止したり壊れたりするおそれがあり、保証が無効になることもあります。この root は一時的なもので、再起動のたびに失われます。もう一度 root 化するまで、LumaSync TV は [root なし](#対応状況)のときと同じように動きます。

## はじめに

### 必要なもの

- `adb` で接続できる対応テレビ: root 化済み、または USB デバッグを常に有効にしたもの
- エンターテイメントエリアに対応した Philips Hue Bridge（テレビと同じネットワーク上）
- Hue アプリで作成した **エンターテイメントエリア**（照明は実際の位置に配置）

### 1. インストール

[最新リリース](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/releases/latest)から APK をダウンロードし、パソコンからインストールします。

```sh
adb connect TV_IP:5555
adb install --user current LumaSyncTV-v0.2.0.apk
```

接続が拒否された場合は、[トラブルシューティング](#トラブルシューティング)をご覧ください。

### 2. 映像へのアクセスを許可する

- **root あり:** テレビで **LumaSync TV** を開き、root 管理アプリで許可します。
- **root なし:** USB デバッグを有効のままにします。初回に、デバッグを許可するかどうかをテレビが尋ねます。この要求は、自分が動いているテレビに接続しようとする LumaSync TV 自身によるものです。許可し、常に許可するチェックボックスにもチェックを入れてください。

### 3. ブリッジとペアリングする

1. **Connect** を選びます。ブリッジが複数ある場合は、一覧から自分のものを選びます。
2. 1 分以内にブリッジの丸いボタンを押します。画面を囲む光が残り時間を示します。
3. バーに表示されたエンターテイメントエリアを確認し、必要なら変更してから **Get started** を選びます。

連動はすぐに始まり、次からはアプリを開くたびに始まります。バーの右端にある設定でオフにできます。

> [!NOTE]
> ブリッジのキーは、テレビ内のアプリ専用の領域に保存されます。APK には含まれず、ほかの場所に送られることもありません。

### ソースからビルドする

JDK 17、Python 3、clang、`zip`、`curl`、Android SDK 34（build-tools 34.0.0）を入れた macOS または Linux（x86-64）が必要です。ビルドは macOS と Ubuntu 22.04 でテストしています。Windows では WSL で動くかもしれませんが、テストしていません。

```sh
git clone https://github.com/Jeeesuuus/lumasync-hue-tcl-tv.git
cd lumasync-hue-tcl-tv
./build.sh                           # build/LumaSyncTV.apk を作成
TV=TV_IP:5555 ./build.sh install     # 作成してテレビにインストール
```

自分でビルドした版は、自分の鍵で署名されます。公開版がすでに入っている場合は、先にアンインストールしてください。

## 仕組み

```mermaid
flowchart TB
    V["動画"] --> P["テレビの映像処理"] --> S["パネル"]
    V -. "先読み、約 0.1～0.2 秒前" .-> E
    S -. "画面の読み取り、実際の色" .-> E
    E["色エンジン"] -->|"DTLS、毎秒 60 パケット"| B["Hue Bridge"] --> L(("照明"))
```

1. **同じ映像を二度読み取る。** 画面の読み取りは、パネルが実際に表示しているものを示します。先読みは、テレビが処理する前の動画を見ます。エンジンは、一方がもう一方へどう変わるかを、時間と色の両方で学び、フレームごとに確かめます。先読みが間違っていればすぐに捨て、照明は画面に連動します。
2. **ピクセルモニター（root）。** ディスプレイドライバーは、1 つのピクセルの色を教えてくれます。アプリは画面の走査に合わせてこのピクセルを端に沿って動かし、毎秒数千点を読み取ります。
3. **キャプチャーサービス（root なし）。** アプリは、テレビ自身のデバッグ用アカウントを使い、テレビのキャプチャーサービスに 128 × 72 ピクセルの小さな画像を要求します。
4. **端の読み取り。** それぞれの照明に、いちばん近い端に沿った帯を割り当てます。上下は高さの 15%、左右は幅の 16% です。黒帯は検出して飛ばします。
5. **送信。** 色は Hue Entertainment API を通じ、DTLS でブリッジに送られます。

**DRM と HDCP について:** LumaSync TV はコピー防止を回避も解除もしません。端に沿って散らばった点を読み取り、照明ごとに 1 つの平均色にするだけで、何も記録しません。

### プロジェクトの構成

```text
├── build.sh                 ビルドスクリプト、Gradle は不要
├── java/app/lumasync/tv/
│   ├── HueEngine.java       色エンジン、照明の割り当て、自己テスト
│   ├── HueNet.java          ペアリング、Hue REST API、DTLS 送信
│   ├── SyncService.java     読み取りと送信のスレッド
│   ├── Capture.java         キャプチャーサービスとの通信、root なし
│   ├── Adb.java             最小限の adb クライアント、root なし
│   └── MainActivity.java    テレビの画面
├── native/
│   ├── pixel.c              ピクセルモニターで端を読み取る、root あり
│   ├── capture.c            キャプチャーサービスの画像を読み取る、root なし
│   ├── edges.h              端の色と黒帯の検出
│   ├── test_edges.c         edges.h のテスト
│   ├── test_pixel.c         擬似画面を使った pixel.c のテスト
│   └── elf.py               最小限のリンカー、NDK の代わり
├── res/                     アプリの画像、アイコン、テキスト（英語とフランス語）
└── docs/                    このページの画像と翻訳
```

### テスト

```sh
# 端の色と黒帯
clang -O2 -Wall native/test_edges.c -o /tmp/test_edges && /tmp/test_edges

# ピクセルの読み取り、擬似画面を使用（1～2 分）
clang -O2 -w native/test_pixel.c -o /tmp/test_pixel -lm && /tmp/test_pixel

# 色エンジン
javac -encoding UTF-8 -d /tmp/lumasync java/app/lumasync/tv/HueEngine.java
java -ea -cp /tmp/lumasync app.lumasync.tv.HueEngine

# adb クライアント、擬似テレビを使用（./build.sh の後）
java -ea -cp build/classes app.lumasync.tv.Adb
```

どのテストも `OK` と書かれた行で終わります。擬似画面はランダムなので、偶然に失敗することがあります。その場合、ピクセル読み取りのテストは別の数値で最初からやり直します（合計で最大 8 回）。

## トラブルシューティング

まずログを確認します。

```sh
adb logcat -s LumaSync
```

| ログのメッセージ | 意味 |
|---|---|
| `pixel monitor, early read` | 最良のモード: 先読みと画面の読み取りの両方が有効 |
| `pixel monitor` | 画面の読み取りのみ。照明の反応が少し遅れます |
| `capture service`, `capture service, early read` | 同じ 2 つのモード、root なし |
| `nothing to read` | 何も再生していない、動画が保護されていてテレビが root 化されていない、またはアプリが映像にアクセスできない |
| `pixel monitor stopped` … `this TV has none` | このテレビではピクセルモニターが動きません。アプリはキャプチャーサービスに切り替えます |
| `waiting: another app controls the lights` | Hue Sync Box または別のアプリが照明を使っています。それが止まるとすぐに LumaSync TV が引き継ぎます |
| `reconnecting...` | ブリッジに接続できないか、前のセッションをまだ終了しています |
| `access removed`, `area deleted` | ブリッジが LumaSync TV を認識しなくなったか、Hue アプリでエリアが削除されました。対処方法はアプリが表示します |

<details>
<summary><b>パソコンからテレビに接続できない</b></summary>

65Q7D Pro や 65C8L など一部のテレビでは、USB デバッグだけではポート 5555 が開きません。開発者向けオプションで **ワイヤレス デバッグ** を有効にし、デバイスのペアリングを始めてから、テレビに表示されるコードとポートを使います。

```sh
adb pair TV_IP:PAIRING_PORT
adb connect TV_IP:CONNECTION_PORT
adb tcpip 5555
adb connect TV_IP:5555
```

root なしの場合、LumaSync TV もポート 5555 を使います。再起動でポートが閉じたら、この手順をもう一度行ってください。
</details>

<details>
<summary><b>照明がまったく反応しない</b></summary>

- テレビの root がまだ有効か確認してください。一時的な root は再起動のたびに失われます。その場合、アプリが画面の上部に表示します。
- root 管理アプリで LumaSync TV が許可されているか確認してください。
- root なしの場合は、USB デバッグが有効か、テレビの要求を許可したか（LumaSync TV を開き直すともう一度表示されます）、動画が保護されていないかを確認してください。
- ブリッジと連動しているほかのアプリや機器をすべて止めてください。ブリッジが受け付ける連動セッションは一度に 1 つだけです。
</details>

<details>
<summary><b>アプリに「Lights already in use」と表示される</b></summary>

Hue Sync Box、またはパソコンの Hue Sync アプリが同じ照明を操作しています。それを止めると、LumaSync TV が自動的に引き継ぎます。それまで連動の状態は **Waiting** のままです。
</details>

<details>
<summary><b>アプリに「This TV isn't supported」と表示される</b></summary>

このテレビでは、ピクセルモニターもキャプチャーサービスも動きません。機種名、ファームウェアのバージョン、ログを添えて [issue を作成](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/issues)してください。
</details>

<details>
<summary><b>連動が自動で再開しない</b></summary>

- テレビを再起動したら、LumaSync TV を一度開いてください。テレビの起動時に自動で始まることはありません。root が一時的なものなら、先にもう一度 root 化してください。スタンバイは別で、テレビをつければ連動も再開します。
- root なしの TCL テレビでは、異常終了したアプリを Android が再起動できないこともあります。アプリをもう一度開くか、TCL のセキュリティアプリで **Permission Shield**、続いて **Auto Launch Permission** を探してください。このメニューはテスト用のテレビでは試していません。
</details>

<details>
<summary><b>アプリがブリッジを見つけられない</b></summary>

- ブリッジの電源が入っていて、テレビと同じネットワークにあるか確認してください。
- **Enter address** を選び、ブリッジのアドレスを入力します。アドレスは Hue アプリのブリッジの設定で確認できます。
</details>

<details>
<summary><b>照明が早すぎる、または遅すぎる</b></summary>

ブリッジと照明の遅れを補うため、アプリは画面に表示される 75 ms 前に色を送ります。root 化したテレビなら、動画の再生中にこの値を変えられます。照明が遅いときは大きい数、早いときは小さい数にしてください。

```sh
adb shell "su -c 'am startservice --user 0 -n app.lumasync.tv/.SyncService --ei lightLead 75'"
```

スタイルも影響します。**Game** がいちばん速く、**Comfort** と **Relax** はあえてゆっくりです。
</details>

## 既知の制限

- テストしたのは 1 人、テレビも 1 機種だけです。
- アプリはブリッジの証明書を検証せずに受け入れます。信頼できるネットワークで使ってください。
- 動画が毎秒 24 または 25 フレームで始まると、先読みに切り替わるまで、最大 0.5 秒ほど照明は画面に連動します。
- 動画を開いてすぐ閉じることを何度か繰り返すと、テスト用のテレビは軽い動画（SDR、1080p・毎秒 30 フレームまで）をグラフィックチップで表示するようになります。そこでは先読みに何も映らないため、テレビを再起動するまで、照明は画面に 10～20 ms 遅れて連動します。
- 黒ではなく濃い灰色の帯では、かすかな光が残ります。
- Dolby Vision は動きますが、色の調整はしていません。

## 貢献する

issue と pull request を歓迎します。今、特に役立つものは次のとおりです。

- TCL のほかの機種の **対応報告**: 機種名、ファームウェアのバージョン、root 化の方法、ログの内容
- 画面の **翻訳**: `res/values/strings.xml` を `res/values-<language code>/strings.xml` に翻訳し、`MainActivity.java` の設定メニューにその言語を追加します
- [対応状況](#対応状況)に載っていない **動画配信アプリの報告**
- **HDMI 機器の報告**: ゲーム機、プレーヤー、TV ボックス、パソコン、120 Hz、VRR

質問や結果の共有は、[Discord サーバー](https://discord.gg/dEUrHhsntb)へどうぞ。

ログやスクリーンショットを投稿する前に、ブリッジのアドレス、キー、部屋の名前を消してください。

## 作者

[@Jeeesuuus](https://github.com/Jeeesuuus) が作成し、保守しています。

## 謝辞

- [Philiphall6](https://github.com/Philiphall6): テストで使った TCL の root と root 管理アプリ
- [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture): root なしのモードが利用する MediaTek のキャプチャーサービスに関する資料
- [Clean Your TV](https://github.com/Gathin23/cleanyourtv): TCL の機種一覧
- [Bouncy Castle](https://www.bouncycastle.org/): DTLS。独自のライセンスが適用されます。[THIRD_PARTY_NOTICES.txt](../../THIRD_PARTY_NOTICES.txt) をご覧ください。

## ライセンス

[MIT ライセンス](../../LICENSE)で公開しています。

LumaSync TV は独立したプロジェクトです。Signify、Philips、TCL、MediaTek、Google、動画配信サービス各社、root ツールの作者とは提携しておらず、その承認も受けていません。「Philips Hue」やその他の製品名は各所有者の商標で、ここでは対応状況を説明するためだけに使っています。
