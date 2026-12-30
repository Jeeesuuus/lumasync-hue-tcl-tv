<p align="center">
  <img src="../banner.png" alt="LumaSync TV: görüntünün kenarındaki renkler televizyonun arkasındaki duvarda devam ediyor" width="100%">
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
  <b>Türkçe</b> •
  <a href="README.ru.md">Русский</a> •
  <a href="README.ja.md">日本語</a> •
  <a href="README.ko.md">한국어</a> •
  <a href="README.zh-CN.md">简体中文</a><br>
  <sub>İngilizce sürümden çevrilmiştir; önce İngilizce sürüm güncellenir. Düzeltmeleriniz memnuniyetle karşılanır.</sub>
</p>

---

<p align="center">
  <b>Philips Hue ışıklarını görüntüyle eşitler, tamamen Android TV'li bir TCL televizyonda çalışır.</b><br>
  Root ile DRM korumalı yayınları (Netflix, Disney+, HBO Max ve daha fazlası)<br>
  ve HDCP açık kalırken konsol, oynatıcı, TV kutusu gibi HDMI cihazlarını da takip eder.
</p>

<p align="center">
  <a href="#özellikler">Özellikler</a> •
  <a href="#ekran-görüntüleri">Ekran görüntüleri</a> •
  <a href="#uyumluluk">Uyumluluk</a> •
  <a href="#başlarken">Başlarken</a> •
  <a href="#nasıl-çalışır">Nasıl çalışır</a> •
  <a href="#sorun-giderme">Sorun giderme</a> •
  <a href="#katkıda-bulunma">Katkıda bulunma</a>
</p>

---

LumaSync TV, televizyonunuzda gösterilen görüntüyü okur ve eşleşen renkleri saniyede yaklaşık 60 kez Hue ışıklarınıza gönderir. Her ışık, yanında durduğu görüntü bölümünü devam ettirir; böylece görüntü duvara taşıyormuş gibi görünür.

Her şey televizyonun kendisinde çalışır. Açık bırakılacak bir bilgisayar ya da satın alınacak bir HDMI kutusu yoktur.

<p align="center">
  <img src="../app-wave.webp" alt="Eşitleme açılıyor: güç düğmesinden bir renk dalgası yayılıyor ve siyah beyaz manzarayı canlandırıyor" width="720">
</p>

> [!WARNING]
> LumaSync TV şimdiye kadar **yalnızca tek bir televizyonda test edildi: TCL 55C745, X2 sürümü**. Aynı çipe sahip başka TCL modelleri de var, ancak LumaSync TV onlarda denenmedi. Korumalı videolar ve en iyi zamanlama için root gerekir. Başlamadan önce [Uyumluluk](#uyumluluk) bölümünü okuyun.

## Özellikler

- **Görüntüyle aynı anda değişen ışıklar.** Uygulama, videoyu televizyon işlemeyi bitirmeden önce okur ve ışıkların gecikmesini telafi etmek için her rengi biraz erken gönderir. Test televizyonunda ışıklar, ekranla arasında saniyenin yalnızca birkaç yüzde biri kadar farkla değişir.
- **DRM korumalı içerikle çalışır (root).** Ekranı yakalayan araçlarda korumalı videolar genellikle siyah görünür. LumaSync TV bunun yerine son görüntünün kenarındaki renkleri okur; böylece ışıklarınız hangi uygulamada olursa olsun filmi takip etmeyi sürdürür.
- **HDCP dahil HDMI cihazlarıyla çalışır (root).** Işıklarınız televizyona bağlı olanı takip eder: oyun konsolu, Blu-ray oynatıcı, TV kutusu veya bilgisayar.
- **Kenarlara sadık renkler.** Her ışık, Hue uygulamasında ayarladığınız konumlara göre görüntünün kendisine en yakın kenarını takip eder.
- **Tüm yaygın biçimler.** Saniyede 15 ila 60 kare, 1080p'de 120 kare; 144p'den 4K'ya, standart ve HDR; üstte, yanlarda veya dört yanda siyah şeritlerle. Bkz. [Test edilen biçimler](#test-edilen-biçimler).
- **Görüntü karanlıksa gerçekten karanlık.** Siyah ekranda ışıklar söner.
- **Televizyondan eşleştirme.** Uygulama Hue Bridge'inizi bulur. Düğmesine basın, bir eğlence alanı seçin, hepsi bu.
- **Işıklar televizyonla birlikte kapanır.** Televizyonu kapattığınızda eğlence alanınızdaki ışıklar da kapanır. Görüntüyle birlikte geri gelirler.
- **Kumandaya uygun arayüz.** Her şey için tek çubuk: yedi stil, parlaklık ve eğlence alanlarınız.
- **Küçük ve kendi kendine yeten.** Sade Java ve biraz C. Gradle yok, NDK yok, bulut yok, telemetri yok.

> [!NOTE]
> Uygulama televizyonun dilini (Fransızca, diğer tüm durumlarda İngilizce) veya ayarlarında seçtiğiniz dili kullanır.

## Ekran görüntüleri

| Karşılama | Eşleştirme |
|---|---|
| <img src="../app-welcome.jpg" alt="İlk açılış: siyah beyaz bir manzara ve Connect düğmesi"> | <img src="../app-pairing.jpg" alt="Köprü düğmesi bekleniyor: ekranın çevresindeki ışık kalan süreyi gösteriyor"> |
| **Hazır** | **Ayarlar** |
| <img src="../app-ready.jpg" alt="Köprü bağlandı: manzara renkleniyor ve ışıklar hazır"> | <img src="../app-menu.jpg" alt="Ayar çubuğunun üzerinde açık stil menüsü"> |

Köprü ve oda adları örnektir.

## Uyumluluk

| Televizyon | Root ile | Root olmadan |
|---|---|---|
| **TCL 55C745, X2 sürümü**<br>Android 14, `V8-T653T01-LF1V643` | ✅ Test edildi, GhostLock + ReSukiSU ile | ✅ Test edildi |
| TCL 55C7K, 55C7L ve C8L | ❔ Test edilmedi | ❔ Test edilmedi, çalışması çok olası: [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture) veya [Universal Ambient Light](https://github.com/vasmarfas/universal-ambient-light) orada görüntüyü aynı hizmet üzerinden zaten okuyor |
| [Aynı çipe sahip TCL modelleri](#aynı-çipe-sahip-tcl-modelleri) | ❔ Test edilmedi | ❔ Test edilmedi, çalışması olası |
| TCL C745 ve C845, X1 sürümü | ❌ Farklı çip, çalışması beklenmiyor | ❌ Farklı çip, çalışması beklenmiyor |
| Diğer markalar | ❔ Test edilmedi, bu hâliyle çalışması pek olası değil | ❔ Test edilmedi, bu hâliyle çalışması pek olası değil |

**Kurmadan önce televizyonunuzu kontrol edin.** **Ayarlar > Sistem > Hakkında** bölümünü açın. Android 14 ve `V8-T653T01` veya `V8-0012T01` ile başlayan bir yazılım sürümü gerekir. Kuzey Amerika modellerinde `T01` yerine `T02`, C8L'de ise `V8-0015T01` bulunur. Model adı yeterli değildir: TCL, C745 ve C845'i iki farklı çiple sattı ve yalnızca X2 sürümünde doğru çip var.

| Kaynak | Root ile | Root olmadan |
|---|---|---|
| YouTube, Twitch, Molotov ve diğer korumasız videolar, standart ve HDR | ✅ Çalışıyor | ✅ Çalışıyor, ışıklar biraz daha geç |
| Netflix, Disney+, HBO Max, Prime Video, Apple TV, Canal+, Paramount+ (DRM korumalı) | ✅ Çalışıyor | ❌ Işıklar kapalı kalır |
| Crunchyroll ve diğer korumalı uygulamalar | ❔ Aynı şekilde çalışması gerekir, denenmedi | ❌ Işıklar kapalı kalır |
| HDCP dahil HDMI cihazları | ✅ Çalışıyor. 4K 60 Hz HDR'de, HDCP 2.2 açıkken PlayStation 5 ile test edildi | ❔ Test edilmedi |
| 120 Hz veya VRR ile HDMI | ❔ Test edilmedi | ❔ Test edilmedi |

LumaSync TV, MediaTek çipli televizyonlarda bulunan iki parçaya dayanır: ekran sürücüsünün piksel izleyicisi (root ile) ve yakalama hizmeti (root olmadan). Onlardan yalnızca renk ister ve televizyonun hiçbir ayarını değiştirmez. En kesin kontrol, uygulamayı kurup bir video başlatmak ve [günlüklere](#sorun-giderme) bakmaktır.

Renkler 55C745 üzerinde kalibre edildi. Başka bir panelde biraz daha canlı veya biraz daha soluk görünebilir.

### Aynı çipe sahip TCL modelleri

Tam olarak bu modellerin sahiplerinden gelen raporlar, 55C745 ile aynı çipi ve Android 14'ü gösteriyor. LumaSync TV bunların hiçbirinde denenmedi, bu yüzden [sizin raporunuz](#katkıda-bulunma) yardımcı olur.

| Seri | Modeller |
|---|---|
| C765, C805, C845, C855, C89 | 55C765X1, 50C805, 55C805, 55C845X2, 75C845X2, 65C855, 85C89B, 65C89K |
| C6K, C7K, C8K | 55C6K, 65C6K, 85C6K, 55C61K, 50C7K, 55C7K, 65C7K, 50C71K, 55C69K, 75C81K, 85C81K |
| C7L, RM7L | 55C7L, 65C7L, 85RM7L |
| Q6C, Q7C, Q7D, QM8B, T8C | 55Q6C, 65Q6C, 98Q6C, 65Q7C, 55Q7D Pro, 65Q7D Pro, 50QM8B, 55QM8B, 85QM8B, 55T8C, 65T8C |
| P745, P8K, P8L, MQLED80 | 98P745, 55P8K, 65P8L, 65P89L, 65MQLED80 |
| Kuzey Amerika | 55QM751G, 75QM751G, 65QM7K, 75QM8K, 55Q77K, 75T7, 55A400U (aynı çip, farklı yazılım) |

Diğer boyutlarda da çoğu zaman aynı çip bulunur, ama her zaman değil: 55P8K'de var, 75P8K'de yok. Bazı modeller benzer görünür ama farklı bir çipe sahiptir, bu yüzden çalışmaları beklenmez: 55C645, 55C655, 55C6KS, 55C735, 65C735, 65C935, 55P6K, 55P7K, 75P8K, 55Q651G, 55Q750G, 55QM5K.

Kaynaklar: [Clean Your TV](https://github.com/Gathin23/cleanyourtv/blob/main/examples/README.md) envanteri ve 65C855 ile 98P745 için [root projesi](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT/issues).

### Test edilen biçimler

55C745'te, test için üretilmiş yaklaşık 110 video oynatıldı ve ışıklar görüntüyle karşılaştırıldı:

- **Hız:** saniyede 15, 24, 25, 30, 48, 50 ve 60 kare, 1080p'de 120 kare
- **Boyut:** 144p'den 4K'ya (2160p)
- **Kodek:** H.264, HEVC, VP9, AV1, MPEG-2, VP8, MPEG-4
- **Dinamik aralık:** SDR, HDR10, HLG, BT.2020
- **Şekil:** 16:9, 1.85, 2:1, 2.35 ila 2.76, 21:9, 32:9, 4:3, 14:9, kare, dikey, dört yanda siyah şeritler, film sırasında değişen şeritler

Birkaç durumda erken okuma kullanılamaz ve ışıklar, 10 ila 20 ms gecikmeyle ekranın kendisini takip eder: saniyede 15 kare, geçmeli (interlaced) 480i ve 576i ve 480p'den küçük her şey. Geçmeli 1080i'de erken okuma çalışır.

### Televizyonu rootlamak

Bu depoda bir root yöntemi yoktur. LumaSync TV, [**Philiphall6**](https://github.com/Philiphall6) tarafından geliştirilen şu araçlarla test edildi:

- [ghostlock-tcl-T653T01-ROOT](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT): geçici root
- [ReSukiSU_AndroidTV_TCL](https://github.com/Philiphall6/ReSukiSU_AndroidTV_TCL): root erişim yöneticisi

Bu proje resmî olarak `V643` yazılımlı TCL C855 içindir. Burada kullanılan 55C745 aynı yazılım sürümünü çalıştırır. Önce projenin talimatlarını ve uyarılarını okuyun.

> [!CAUTION]
> Root işlemi televizyonunuzu çökertebilir veya ona zarar verebilir ve garantisini geçersiz kılabilir. Bu root geçicidir: her yeniden başlatmada kaybolur. Televizyonu yeniden rootlayana kadar LumaSync TV [root olmadan](#uyumluluk) olduğu gibi çalışır.

## Başlarken

### Gereksinimler

- `adb` ile erişilebilen uyumlu bir televizyon: rootlu ya da USB hata ayıklaması sürekli açık
- Eğlence alanlarını destekleyen, televizyonla aynı ağda bir Philips Hue Bridge
- Hue uygulamasında oluşturulmuş, ışıklarınızın gerçek yerlerine yerleştirildiği bir **eğlence alanı**

### 1. Kurulum

APK dosyasını [en son sürümden](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/releases/latest) indirin, ardından bilgisayarınızdan kurun:

```sh
adb connect TV_IP:5555
adb install --user current LumaSyncTV-v0.2.0.apk
```

Bağlantı reddedilirse [Sorun giderme](#sorun-giderme) bölümüne bakın.

### 2. Görüntüye erişim verme

- **Root ile:** televizyonda **LumaSync TV**'yi açın, ardından root yöneticinizde izin verin.
- **Root olmadan:** USB hata ayıklamasını açık bırakın. İlk seferde televizyon hata ayıklamaya izin verilip verilmeyeceğini sorar: bu istek, çalıştığı televizyona bağlanan LumaSync TV'nin kendisinden gelir. Kabul edin ve her zaman izin vermek için kutuyu işaretleyin.

### 3. Köprüyle eşleştirme

1. **Connect** seçeneğini seçin. Birden fazla köprünüz varsa listeden sizinkini seçin.
2. Bir dakika içinde köprünün üzerindeki yuvarlak düğmeye basın. Ekranın çevresindeki ışık kalan süreyi gösterir.
3. Çubukta gösterilen eğlence alanını kontrol edin, gerekirse değiştirin, ardından **Get started** seçeneğini seçin.

Eşitleme hemen başlar ve uygulamayı her açtığınızda yeniden başlar. Bunu, çubuğun sağ ucundaki ayarlardan kapatabilirsiniz.

> [!NOTE]
> Köprünüzün anahtarları televizyonda, uygulamanın özel depolama alanında kalır. APK içinde yer almazlar ve asla başka bir yere gönderilmezler.

### Kaynaktan derleme

JDK 17, Python 3, clang, `zip`, `curl` ve Android SDK 34 (build-tools 34.0.0) ile macOS veya Linux (x86-64) gerekir. Derleme macOS ve Ubuntu 22.04'te test edildi. Windows'ta WSL çalışabilir, ancak test edilmedi.

```sh
git clone https://github.com/Jeeesuuus/lumasync-hue-tcl-tv.git
cd lumasync-hue-tcl-tv
./build.sh                           # build/LumaSyncTV.apk dosyasını oluşturur
TV=TV_IP:5555 ./build.sh install     # oluşturur ve televizyona kurar
```

Sizin sürümünüz kendi anahtarınızla imzalanır. Yayınlanan sürüm zaten kuruluysa önce onu kaldırın.

## Nasıl çalışır

```mermaid
flowchart TB
    V["Video"] --> P["Televizyonun görüntü işlemesi"] --> S["Panel"]
    V -. "erken okuma, yaklaşık 0,1 ila 0,2 s önce" .-> E
    S -. "ekran okuması, gerçek renkler" .-> E
    E["Renk motoru"] -->|"DTLS, saniyede 60 paket"| B["Hue Bridge"] --> L(("Işıklar"))
```

1. **Aynı görüntünün iki okuması.** Ekran okuması, panelin gerçekte gösterdiğini verir. Erken okuma, videoyu televizyon işlemeden önce görür. Motor, birinin diğerine zaman ve renk açısından nasıl dönüştüğünü öğrenir ve bunu her karede kontrol eder. Erken okuma yanlışsa hemen bırakılır ve ışıklar ekranı takip eder.
2. **Piksel izleyicisi (root).** Ekran sürücüsü tek bir pikselin rengini bildirebilir. Uygulama bu pikseli, ekran taramasıyla aynı tempoda kenarlar boyunca hareket ettirir ve saniyede birkaç bin nokta okur.
3. **Yakalama hizmeti (root olmadan).** Uygulama, televizyonun kendi hata ayıklama hesabını kullanarak yakalama hizmetinden 128'e 72 piksellik minik görüntüler ister.
4. **Kenar örnekleme.** Her ışığa en yakın kenar boyunca bir şerit düşer: üstte veya altta yüksekliğin %15'i, yanlarda genişliğin %16'sı. Siyah şeritler bulunur ve atlanır.
5. **Gönderim.** Renkler köprüye DTLS üzerinden Hue Entertainment API ile gider.

**DRM ve HDCP hakkında:** LumaSync TV kopya korumasını aşmaz veya kaldırmaz. Yalnızca kenarlar boyunca dağınık noktaları okur, bunları her ışık için tek bir ortalama renge dönüştürür ve hiçbir şey kaydetmez.

### Proje yapısı

```text
├── build.sh                 Derleme betiği, Gradle gerekmez
├── java/app/lumasync/tv/
│   ├── HueEngine.java       Renk motoru, ışık eşlemesi, öz sınama
│   ├── HueNet.java          Eşleştirme, Hue REST API ve DTLS gönderimi
│   ├── SyncService.java     Okuma ve gönderme iş parçacıkları
│   ├── Capture.java         Yakalama hizmetiyle konuşur, root olmadan
│   ├── Adb.java             Küçük adb istemcisi, root olmadan
│   └── MainActivity.java    Televizyon arayüzü
├── native/
│   ├── pixel.c              Kenarları piksel izleyicisiyle okur, root ile
│   ├── capture.c            Yakalama hizmetinin görüntülerini okur, root olmadan
│   ├── edges.h              Kenar renkleri ve siyah şerit algılama
│   ├── test_edges.c         edges.h dosyasını test eder
│   ├── test_pixel.c         pixel.c dosyasını simüle bir ekranla test eder
│   └── elf.py               Küçük bağlayıcı, NDK'nin yerini alır
├── res/                     Uygulama görselleri, simgeleri, metinleri (İngilizce, Fransızca)
└── docs/                    Bu sayfanın görselleri ve çevirileri
```

### Testler

```sh
# Kenar renkleri ve siyah şeritler
clang -O2 -Wall native/test_edges.c -o /tmp/test_edges && /tmp/test_edges

# Piksel okuyucu, simüle bir ekranla (bir iki dakika)
clang -O2 -w native/test_pixel.c -o /tmp/test_pixel -lm && /tmp/test_pixel

# Renk motoru
javac -encoding UTF-8 -d /tmp/lumasync java/app/lumasync/tv/HueEngine.java
java -ea -cp /tmp/lumasync app.lumasync.tv.HueEngine

# adb istemcisi, simüle bir televizyonla (./build.sh sonrasında)
java -ea -cp build/classes app.lumasync.tv.Adb
```

Her test, `OK` yazan bir satırla biter. Simüle ekran rastgeledir, bu yüzden bir kontrol şans eseri başarısız olabilir: piksel okuyucu testi o zaman başka sayılarla yeniden başlar, toplamda en fazla sekiz kez.

## Sorun giderme

Günlüklerle başlayın:

```sh
adb logcat -s LumaSync
```

| Günlük mesajı | Anlamı |
|---|---|
| `pixel monitor, early read` | En iyi mod: erken okuma ve ekran okuması birlikte etkin |
| `pixel monitor` | Yalnızca ekran okuması, bu yüzden ışıklar biraz daha geç tepki verir |
| `capture service`, `capture service, early read` | Aynı iki mod, root olmadan |
| `nothing to read` | Hiçbir şey oynatılmıyor, video korumalı ve televizyon rootlu değil ya da uygulamanın görüntüye erişimi yok |
| `pixel monitor stopped` … `this TV has none` | Piksel izleyicisi bu televizyonda çalışmıyor. Uygulama yakalama hizmetine geçer |
| `waiting: another app controls the lights` | Bir Hue Sync Box veya başka bir uygulama ışıkları kullanıyor. LumaSync TV, o durur durmaz devralır |
| `reconnecting...` | Köprüye ulaşılamıyor veya köprü hâlâ önceki oturumu kapatıyor |
| `access removed`, `area deleted` | Köprü artık LumaSync TV'yi tanımıyor ya da alan Hue uygulamasında silinmiş. Uygulama ne yapılacağını söyler |

<details>
<summary><b>Bilgisayar televizyona bağlanamıyor</b></summary>

65Q7D Pro ve 65C8L gibi bazı televizyonlarda USB hata ayıklaması tek başına 5555 numaralı bağlantı noktasını açmaz. Geliştirici seçeneklerinde **Kablosuz hata ayıklama** özelliğini açın, bir cihazı eşleştirmeye başlayın, ardından televizyonda gösterilen kodu ve bağlantı noktalarını kullanın:

```sh
adb pair TV_IP:PAIRING_PORT
adb connect TV_IP:CONNECTION_PORT
adb tcpip 5555
adb connect TV_IP:5555
```

Root olmadan LumaSync TV de 5555 numaralı bağlantı noktasını kullanır. Yeniden başlatma onu kapatırsa bu adımları tekrarlayın.
</details>

<details>
<summary><b>Işıklar hiç tepki vermiyor</b></summary>

- Televizyonun hâlâ rootlu olduğunu kontrol edin: geçici root her yeniden başlatmada kaybolur. Uygulama bunu ekranın üst kısmında belirtir.
- LumaSync TV'ye root yöneticinizde izin verildiğini kontrol edin.
- Root olmadan; USB hata ayıklamasının açık olduğunu, televizyonun isteğini kabul ettiğinizi (yeniden görmek için LumaSync TV'yi tekrar açın) ve videonun korumalı olmadığını kontrol edin.
- Köprüyle eşitlenen diğer tüm uygulama ve cihazları durdurun. Köprü aynı anda yalnızca bir eşitleme oturumu kabul eder.
</details>

<details>
<summary><b>Uygulama "Lights already in use" diyor</b></summary>

Bir Hue Sync Box veya bir bilgisayardaki Hue Sync uygulaması aynı ışıkları kontrol ediyor. Onu durdurun: LumaSync TV kendiliğinden devralır. O zamana kadar eşitleme durumu **Waiting** olur.
</details>

<details>
<summary><b>Uygulama "This TV isn't supported" diyor</b></summary>

Bu televizyonda ne piksel izleyicisi ne de yakalama hizmeti çalışıyor. Lütfen model, yazılım sürümü ve günlüklerle birlikte [bir issue açın](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/issues).
</details>

<details>
<summary><b>Eşitleme kendiliğinden geri gelmiyor</b></summary>

- Televizyon yeniden başladıktan sonra LumaSync TV'yi bir kez açın: televizyon açılırken onu hiçbir şey başlatmaz. Root'unuz geçiciyse önce televizyonu yeniden rootlayın. Bekleme modu farklıdır: televizyonu açtığınızda eşitleme geri gelir.
- Root olmadan TCL televizyonlar, Android'in çöken bir uygulamayı yeniden başlatmasını da engelleyebilir. Uygulamayı yeniden açın veya TCL'nin güvenlik uygulamasında **Permission Shield**, ardından **Auto Launch Permission** seçeneğini arayın. Bu menü test televizyonunda denenmedi.
</details>

<details>
<summary><b>Uygulama köprüyü bulamıyor</b></summary>

- Köprünün açık ve televizyonla aynı ağda olduğunu kontrol edin.
- **Enter address** seçeneğini seçin ve köprünün adresini yazın. Adresi Hue uygulamasında, köprü ayarlarında bulabilirsiniz.
</details>

<details>
<summary><b>Işıklar erken veya geç</b></summary>

Uygulama, köprünün ve ışıkların gecikmesini telafi etmek için renkleri ekran göstermeden 75 ms önce gönderir. Rootlu bir televizyonda bunu bir video oynarken değiştirebilirsiniz: ışıklar geç kalıyorsa daha büyük, erken geliyorsa daha küçük bir sayı kullanın.

```sh
adb shell "su -c 'am startservice --user 0 -n app.lumasync.tv/.SyncService --ei lightLead 75'"
```

Stil de önemlidir: **Game** en hızlısıdır, **Comfort** ve **Relax** bilerek yavaştır.
</details>

## Bilinen sınırlamalar

- Tek bir kişi tarafından, tek bir televizyon modelinde test edildi.
- Uygulama köprünün sertifikasını doğrulamadan kabul eder. Güvendiğiniz bir ağda kullanın.
- Bir video saniyede 24 veya 25 kareyle başladığında, erken okuma devreye girene kadar ışıklar en fazla yarım saniye boyunca ekranı takip eder.
- Açıldıktan hemen sonra kapatılan birkaç videodan sonra test televizyonu hafif videoları (SDR, 1080p ve saniyede 30 kareye kadar) grafik çipi üzerinden gösterir. Erken okuma orada hiçbir şey görmez; bu yüzden ışıklar, televizyon yeniden başlayana kadar ekranı 10 ila 20 ms gecikmeyle takip eder.
- Siyah yerine koyu gri şeritler hafif bir parıltı bırakır.
- Dolby Vision çalışır, ancak renkleri kalibre edilmedi.

## Katkıda bulunma

Issue ve pull request'ler memnuniyetle karşılanır. Şu anda en yararlı katkılar:

- Diğer TCL modelleri için **uyumluluk raporları**: model, yazılım sürümü, root yöntemi ve günlüklerin söyledikleri
- Arayüz **çevirileri**: `res/values/strings.xml` dosyasını `res/values-<language code>/strings.xml` olarak çevirin, ardından dili `MainActivity.java` içindeki ayar menüsüne ekleyin
- [Uyumluluk](#uyumluluk) bölümünde yer almayan **yayın uygulamaları hakkında geri bildirim**
- **HDMI cihazları hakkında geri bildirim**: konsollar, oynatıcılar, TV kutuları, bilgisayarlar, 120 Hz ve VRR

Soru sormak veya sonuçlarınızı paylaşmak için [Discord sunucusuna](https://discord.gg/dEUrHhsntb) katılın.

Günlük veya ekran görüntüsü paylaşmadan önce köprünüzün adresini, anahtarlarınızı ve odalarınızın adlarını silin.

## Geliştiren

[@Jeeesuuus](https://github.com/Jeeesuuus) tarafından geliştirilmiştir ve sürdürülmektedir.

## Teşekkürler

- [Philiphall6](https://github.com/Philiphall6): testler sırasında kullanılan TCL root'u ve root yöneticisi için
- [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture): root olmadan çalışan modun dayandığı MediaTek yakalama hizmeti hakkındaki notları için
- [Clean Your TV](https://github.com/Gathin23/cleanyourtv): TCL modelleri envanteri için
- [Bouncy Castle](https://www.bouncycastle.org/): DTLS için. Kendi lisansını korur, bkz. [THIRD_PARTY_NOTICES.txt](../../THIRD_PARTY_NOTICES.txt).

## Lisans

[MIT Lisansı](../../LICENSE) ile yayınlanmıştır.

LumaSync TV bağımsız bir projedir. Signify, Philips, TCL, MediaTek, Google, herhangi bir yayın hizmeti veya root araçlarının yazarları ile bağlantılı değildir ve onlar tarafından desteklenmez. "Philips Hue" ve diğer ürün adları sahiplerinin ticari markalarıdır ve burada yalnızca uyumluluğu açıklamak için kullanılmıştır.
