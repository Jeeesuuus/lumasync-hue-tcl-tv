<p align="center">
  <img src="../banner.png" alt="LumaSync TV: los colores del borde de la imagen continúan en la pared detrás del televisor" width="100%">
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
  <b>Español</b> •
  <a href="README.it.md">Italiano</a> •
  <a href="README.pt-BR.md">Português</a> •
  <a href="README.nl.md">Nederlands</a><br>
  <a href="README.pl.md">Polski</a> •
  <a href="README.tr.md">Türkçe</a> •
  <a href="README.ru.md">Русский</a> •
  <a href="README.ja.md">日本語</a> •
  <a href="README.ko.md">한국어</a> •
  <a href="README.zh-CN.md">简体中文</a><br>
  <sub>Traducido de la versión en inglés, que se actualiza primero. Las correcciones son bienvenidas.</sub>
</p>

---

<p align="center">
  <b>Sincroniza las luces Philips Hue con la imagen, todo desde un televisor TCL con Android TV.</b><br>
  Con root, la app también sigue el streaming protegido con DRM (Netflix, Disney+, HBO Max y más)<br>
  y los dispositivos HDMI como consolas, reproductores y TV boxes, con HDCP activado.
</p>

<p align="center">
  <a href="#funciones">Funciones</a> •
  <a href="#capturas-de-pantalla">Capturas de pantalla</a> •
  <a href="#compatibilidad">Compatibilidad</a> •
  <a href="#primeros-pasos">Primeros pasos</a> •
  <a href="#cómo-funciona">Cómo funciona</a> •
  <a href="#solución-de-problemas">Solución de problemas</a> •
  <a href="#colaborar">Colaborar</a>
</p>

---

LumaSync TV lee la imagen que muestra tu televisor y envía los colores correspondientes a tus luces Hue, unas 60 veces por segundo. Cada luz continúa la parte de la imagen que tiene al lado, así que la imagen parece extenderse por la pared.

Todo funciona en el propio televisor. No hay que dejar un ordenador encendido ni comprar una caja HDMI.

<p align="center">
  <img src="../app-wave.webp" alt="Al activar la sincronización, una ola de color sale del botón de encendido y da vida al paisaje en blanco y negro" width="720">
</p>

> [!WARNING]
> Por ahora, LumaSync TV solo se ha probado en **un televisor: el TCL 55C745, versión X2**. Hay otros modelos TCL con el mismo chip, pero LumaSync TV no se ha probado en ellos. El root es necesario para los vídeos protegidos y para la mejor sincronización. Lee [Compatibilidad](#compatibilidad) antes de empezar.

## Funciones

- **Luces al ritmo de la imagen.** La app lee el vídeo antes de que el televisor termine de procesarlo y envía cada color un poco antes para compensar el retraso de las luces. En el televisor de pruebas, las luces cambian a pocas centésimas de segundo de la pantalla.
- **Funciona con contenido protegido con DRM (root).** En las herramientas que capturan la pantalla, los vídeos protegidos suelen verse en negro. LumaSync TV lee los colores en el borde de la imagen final, así que tus luces siguen la película en cualquier app.
- **Funciona con dispositivos HDMI, HDCP incluido (root).** Tus luces siguen lo que conectes al televisor: consola, reproductor Blu-ray, TV box u ordenador.
- **Colores fieles a los bordes.** Cada luz sigue el borde de la imagen más cercano, según las posiciones que pusiste en la app Hue.
- **Todos los formatos habituales.** De 15 a 60 imágenes por segundo, y 120 en 1080p, de 144p a 4K, estándar y HDR, con franjas negras arriba, a los lados o alrededor. Consulta [Formatos probados](#formatos-probados).
- **Oscuridad real cuando la imagen es oscura.** Con la pantalla en negro, las luces se apagan.
- **Vinculación desde el televisor.** La app encuentra tu Hue Bridge. Pulsa su botón, elige un área de entretenimiento y listo.
- **Luces apagadas con el televisor.** Al apagar el televisor, también se apagan las luces de tu área de entretenimiento. Vuelven con la imagen.
- **Interfaz pensada para el mando.** Una sola barra para todo: siete estilos, el brillo y tus áreas de entretenimiento.
- **Pequeña y autónoma.** Java sencillo y un poco de C. Sin Gradle, sin NDK, sin nube y sin telemetría.

> [!NOTE]
> La app sigue el idioma del televisor (francés, o inglés en todos los demás casos), o el que elijas en sus ajustes.

## Capturas de pantalla

| Bienvenida | Vinculación |
|---|---|
| <img src="../app-welcome.jpg" alt="Primer inicio: un paisaje en blanco y negro y el botón Connect"> | <img src="../app-pairing.jpg" alt="Esperando el botón del Bridge: la luz alrededor de la pantalla muestra el tiempo restante"> |
| **Lista** | **Ajustes** |
| <img src="../app-ready.jpg" alt="Bridge conectado: el paisaje toma color y las luces están listas"> | <img src="../app-menu.jpg" alt="Menú de estilos abierto sobre la barra de ajustes"> |

Los nombres del Bridge y de las habitaciones son ejemplos.

## Compatibilidad

| Televisor | Con root | Sin root |
|---|---|---|
| **TCL 55C745, versión X2**<br>Android 14, `V8-T653T01-LF1V643` | ✅ Probado, con GhostLock + ReSukiSU | ✅ Probado |
| TCL 55C7K, 55C7L y C8L | ❔ Sin probar | ❔ Sin probar, muy probable: [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture) o [Universal Ambient Light](https://github.com/vasmarfas/universal-ambient-light) ya lee la imagen ahí a través del mismo servicio |
| [Modelos TCL con el mismo chip](#modelos-tcl-con-el-mismo-chip) | ❔ Sin probar | ❔ Sin probar, probable |
| TCL C745 y C845, versión X1 | ❌ Otro chip, no debería funcionar | ❌ Otro chip, no debería funcionar |
| Otras marcas | ❔ Sin probar, poco probable que funcione tal cual | ❔ Sin probar, poco probable que funcione tal cual |

**Comprueba tu televisor antes de instalar.** Abre **Ajustes > Sistema > Información**. Necesitas Android 14 y una versión de firmware que empiece por `V8-T653T01` o `V8-0012T01`. Los modelos de Norteamérica tienen `T02` en lugar de `T01`, y el C8L tiene `V8-0015T01`. El nombre del modelo no basta: TCL vendió el C745 y el C845 con dos chips distintos, y solo la versión X2 tiene el correcto.

| Fuente | Con root | Sin root |
|---|---|---|
| YouTube, Twitch, Molotov y otros vídeos sin protección, estándar y HDR | ✅ Funciona | ✅ Funciona, con las luces un poco más tarde |
| Netflix, Disney+, HBO Max, Prime Video, Apple TV, Canal+, Paramount+ (protegidos con DRM) | ✅ Funciona | ❌ Las luces se quedan apagadas |
| Crunchyroll y otras apps protegidas | ❔ Debería funcionar igual, sin probar | ❌ Las luces se quedan apagadas |
| Dispositivos HDMI, HDCP incluido | ✅ Funciona. Probado con una PlayStation 5 en 4K 60 Hz HDR, con HDCP 2.2 activado | ❔ Sin probar |
| HDMI a 120 Hz o con VRR | ❔ Sin probar | ❔ Sin probar |

LumaSync TV se apoya en dos elementos presentes en los televisores con chip MediaTek: el monitor de píxeles del controlador de pantalla (con root) y el servicio de captura (sin root). Solo les pide colores y no cambia ningún ajuste del televisor. La comprobación más segura es instalar la app, poner un vídeo y mirar los [registros](#solución-de-problemas).

Los colores se calibraron en el 55C745. En otro panel pueden verse un poco más o un poco menos vivos.

### Modelos TCL con el mismo chip

Los datos publicados por propietarios de estos modelos exactos muestran el mismo chip que el 55C745 y Android 14. LumaSync TV no se ha probado en ninguno de ellos, así que [tu informe](#colaborar) sería útil.

| Serie | Modelos |
|---|---|
| C765, C805, C845, C855, C89 | 55C765X1, 50C805, 55C805, 55C845X2, 75C845X2, 65C855, 85C89B, 65C89K |
| C6K, C7K, C8K | 55C6K, 65C6K, 85C6K, 55C61K, 50C7K, 55C7K, 65C7K, 50C71K, 55C69K, 75C81K, 85C81K |
| C7L, RM7L | 55C7L, 65C7L, 85RM7L |
| Q6C, Q7C, Q7D, QM8B, T8C | 55Q6C, 65Q6C, 98Q6C, 65Q7C, 55Q7D Pro, 65Q7D Pro, 50QM8B, 55QM8B, 85QM8B, 55T8C, 65T8C |
| P745, P8K, P8L, MQLED80 | 98P745, 55P8K, 65P8L, 65P89L, 65MQLED80 |
| Norteamérica | 55QM751G, 75QM751G, 65QM7K, 75QM8K, 55Q77K, 75T7, 55A400U (mismo chip, otro firmware) |

Otros tamaños suelen tener el mismo chip, pero no siempre: el 55P8K lo tiene, el 75P8K no. Algunos modelos se parecen pero tienen otro chip, así que no deberían funcionar: 55C645, 55C655, 55C6KS, 55C735, 65C735, 65C935, 55P6K, 55P7K, 75P8K, 55Q651G, 55Q750G, 55QM5K.

Fuentes: el inventario de [Clean Your TV](https://github.com/Gathin23/cleanyourtv/blob/main/examples/README.md) y el [proyecto de root](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT/issues) para el 65C855 y el 98P745.

### Formatos probados

Se reprodujeron en el 55C745 unos 110 vídeos creados para las pruebas, y se compararon las luces con la imagen:

- **Cadencia:** 15, 24, 25, 30, 48, 50 y 60 imágenes por segundo, y 120 en 1080p
- **Tamaño:** de 144p a 4K (2160p)
- **Códec:** H.264, HEVC, VP9, AV1, MPEG-2, VP8, MPEG-4
- **Rango dinámico:** SDR, HDR10, HLG, BT.2020
- **Forma:** 16:9, 1.85, 2:1, 2.35 a 2.76, 21:9, 32:9, 4:3, 14:9, cuadrada, vertical, franjas negras en los cuatro lados, franjas que cambian durante la película

En algunos casos la lectura anticipada no está disponible y las luces siguen la propia pantalla, entre 10 y 20 ms después: 15 imágenes por segundo, entrelazado 480i y 576i, y todo lo que sea menor que 480p. El entrelazado 1080i mantiene la lectura anticipada.

### Hacer root en el televisor

Este repositorio no incluye ningún método de root. LumaSync TV se probó con el trabajo de [**Philiphall6**](https://github.com/Philiphall6):

- [ghostlock-tcl-T653T01-ROOT](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT): root temporal
- [ReSukiSU_AndroidTV_TCL](https://github.com/Philiphall6/ReSukiSU_AndroidTV_TCL): gestor de accesos root

Ese proyecto está pensado oficialmente para el TCL C855 con el firmware `V643`. El 55C745 usado aquí tiene la misma versión de firmware. Lee primero sus instrucciones y advertencias.

> [!CAUTION]
> Hacer root puede bloquear o dañar tu televisor y puede anular la garantía. Este root es temporal: se pierde en cada reinicio. Hasta que vuelvas a hacer root, LumaSync TV funciona como [sin root](#compatibilidad).

## Primeros pasos

### Requisitos

- Un televisor compatible, accesible con `adb`: con root, o con la depuración por USB siempre activada
- Un Philips Hue Bridge compatible con áreas de entretenimiento, en la misma red que el televisor
- Un **área de entretenimiento** creada en la app Hue, con tus luces colocadas donde están de verdad

### 1. Instalar

Descarga el APK de la [última versión](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/releases/latest) e instálalo desde tu ordenador:

```sh
adb connect TV_IP:5555
adb install --user current LumaSyncTV-v0.2.0.apk
```

Si se rechaza la conexión, consulta [Solución de problemas](#solución-de-problemas).

### 2. Dar acceso a la imagen

- **Con root:** abre **LumaSync TV** en el televisor y autorízala en tu gestor de root.
- **Sin root:** deja activada la depuración por USB. La primera vez, el televisor pregunta si quieres permitir la depuración: la petición viene de la propia LumaSync TV, que se conecta al televisor en el que funciona. Acéptala y marca la casilla para permitirla siempre.

### 3. Vincular tu Bridge

1. Elige **Connect**. Si tienes varios Bridges, escoge el tuyo en la lista.
2. Pulsa el botón redondo del Bridge antes de un minuto. La luz alrededor de la pantalla muestra el tiempo restante.
3. Comprueba el área de entretenimiento que aparece en la barra, cámbiala si hace falta y elige **Get started**.

La sincronización empieza enseguida, y vuelve a empezar cada vez que abres la app. Puedes desactivarlo en los ajustes, en el extremo derecho de la barra.

> [!NOTE]
> Las claves de tu Bridge se quedan en el almacenamiento privado de la app, en el televisor. No están en el APK y nunca se envían a otro sitio.

### Compilar el código

Necesitas macOS o Linux (x86-64), con JDK 17, Python 3, clang, `zip`, `curl` y el SDK de Android 34 (build-tools 34.0.0). La compilación está probada en macOS y Ubuntu 22.04. En Windows quizá funcione con WSL, pero no se ha probado.

```sh
git clone https://github.com/Jeeesuuus/lumasync-hue-tcl-tv.git
cd lumasync-hue-tcl-tv
./build.sh                           # genera build/LumaSyncTV.apk
TV=TV_IP:5555 ./build.sh install     # genera e instala en el televisor
```

Tu versión se firma con tu propia clave. Si ya está instalada la versión publicada, desinstálala primero.

## Cómo funciona

```mermaid
flowchart TB
    V["Vídeo"] --> P["Procesado de imagen del televisor"] --> S["Panel"]
    V -. "lectura anticipada, entre 0,1 y 0,2 s antes" .-> E
    S -. "lectura de la pantalla, colores reales" .-> E
    E["Motor de color"] -->|"DTLS, 60 paquetes/s"| B["Hue Bridge"] --> L(("Luces"))
```

1. **Dos lecturas de la misma imagen.** La lectura de la pantalla muestra lo que el panel enseña de verdad. La lectura anticipada ve el vídeo antes de que el televisor lo procese. El motor aprende cómo una se convierte en la otra, en tiempo y en color, y lo comprueba en cada imagen. Si la lectura anticipada se equivoca, se descarta al instante y las luces siguen la pantalla.
2. **Monitor de píxeles (root).** El controlador de pantalla puede dar el color de un píxel. La app mueve ese píxel por los bordes al ritmo del barrido de la pantalla y lee varios miles de puntos por segundo.
3. **Servicio de captura (sin root).** La app pide al servicio de captura del televisor imágenes diminutas de 128 por 72 píxeles, con la cuenta de depuración del propio televisor.
4. **Muestreo de los bordes.** Cada luz recibe una zona a lo largo del borde más cercano: el 15 % de la altura arriba o abajo, el 16 % de la anchura a los lados. Las franjas negras se detectan y se ignoran.
5. **Envío.** Los colores van al Bridge por la API Hue Entertainment, sobre DTLS.

**Sobre DRM y HDCP:** LumaSync TV no elude ni elimina la protección anticopia. Solo lee puntos dispersos a lo largo de los bordes, los convierte en un color medio por luz y no graba nada.

### Estructura del proyecto

```text
├── build.sh                 Script de compilación, sin Gradle
├── java/app/lumasync/tv/
│   ├── HueEngine.java       Motor de color, reparto de las luces, autotest
│   ├── HueNet.java          Vinculación, API REST de Hue y envío por DTLS
│   ├── SyncService.java     Hilos de lectura y de envío
│   ├── Capture.java         Habla con el servicio de captura, sin root
│   ├── Adb.java             Cliente adb mínimo, sin root
│   └── MainActivity.java    Interfaz en el televisor
├── native/
│   ├── pixel.c              Lee los bordes con el monitor de píxeles, con root
│   ├── capture.c            Lee las imágenes del servicio de captura, sin root
│   ├── edges.h              Colores de los bordes y detección de franjas negras
│   ├── test_edges.c         Prueba edges.h
│   ├── test_pixel.c         Prueba pixel.c con una pantalla simulada
│   └── elf.py               Enlazador mínimo, sustituye al NDK
├── res/                     Imágenes, iconos y textos de la app, en inglés y francés
└── docs/                    Imágenes y traducciones de esta página
```

### Pruebas

```sh
# Colores de los bordes y franjas negras
clang -O2 -Wall native/test_edges.c -o /tmp/test_edges && /tmp/test_edges

# Lector de píxeles, con una pantalla simulada (uno o dos minutos)
clang -O2 -w native/test_pixel.c -o /tmp/test_pixel -lm && /tmp/test_pixel

# Motor de color
javac -encoding UTF-8 -d /tmp/lumasync java/app/lumasync/tv/HueEngine.java
java -ea -cp /tmp/lumasync app.lumasync.tv.HueEngine

# Cliente adb, con un televisor simulado (después de ./build.sh)
java -ea -cp build/classes app.lumasync.tv.Adb
```

Cada prueba termina con una línea que dice `OK`. La pantalla simulada es aleatoria, así que una comprobación puede fallar por azar: la prueba del lector de píxeles vuelve a empezar entonces con otros números, hasta ocho veces en total.

## Solución de problemas

Empieza por los registros:

```sh
adb logcat -s LumaSync
```

| Mensaje del registro | Significado |
|---|---|
| `pixel monitor, early read` | El mejor modo: la lectura anticipada y la de la pantalla están activas |
| `pixel monitor` | Solo lectura de la pantalla: las luces reaccionan un poco más tarde |
| `capture service`, `capture service, early read` | Los mismos dos modos, sin root |
| `nothing to read` | No se está reproduciendo nada, el vídeo está protegido y el televisor no tiene root, o la app no tiene acceso a la imagen |
| `pixel monitor stopped` … `this TV has none` | El monitor de píxeles no funciona en este televisor. La app pasa al servicio de captura |
| `waiting: another app controls the lights` | Una Hue Sync Box u otra app está usando las luces. LumaSync TV toma el control en cuanto se detiene |
| `reconnecting...` | No se puede acceder al Bridge, o todavía está cerrando la sesión anterior |
| `access removed`, `area deleted` | El Bridge ya no reconoce a LumaSync TV, o el área se borró en la app Hue. La app indica qué hacer |

<details>
<summary><b>El ordenador no puede conectarse al televisor</b></summary>

En algunos televisores, como el 65Q7D Pro y el 65C8L, la depuración por USB sola no abre el puerto 5555. Activa **Depuración inalámbrica** en las opciones para desarrolladores, empieza a emparejar un dispositivo y usa el código y los puertos que muestra el televisor:

```sh
adb pair TV_IP:PAIRING_PORT
adb connect TV_IP:CONNECTION_PORT
adb tcpip 5555
adb connect TV_IP:5555
```

Sin root, LumaSync TV también usa el puerto 5555. Si un reinicio lo cierra, repite estos pasos.
</details>

<details>
<summary><b>Las luces no reaccionan</b></summary>

- Comprueba que el televisor sigue con root: un root temporal se pierde en cada reinicio. La app lo indica en la parte superior de la pantalla.
- Comprueba que LumaSync TV está autorizada en tu gestor de root.
- Sin root, comprueba que la depuración por USB está activada, que aceptaste la petición del televisor (abre LumaSync TV otra vez para verla de nuevo) y que el vídeo no está protegido.
- Detén cualquier otra app o dispositivo que se sincronice con el Bridge. Solo acepta una sesión de sincronización a la vez.
</details>

<details>
<summary><b>La app dice "Lights already in use"</b></summary>

Una Hue Sync Box, o la app Hue Sync de un ordenador, está controlando las mismas luces. Detenla: LumaSync TV toma el relevo sola. Hasta entonces, el estado de la sincronización es **Waiting**.
</details>

<details>
<summary><b>La app dice "This TV isn't supported"</b></summary>

Ni el monitor de píxeles ni el servicio de captura funcionan en este televisor. [Abre una incidencia](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/issues) con el modelo, la versión de firmware y los registros.
</details>

<details>
<summary><b>La sincronización no vuelve sola</b></summary>

- Después de reiniciar el televisor, abre LumaSync TV una vez: nada la inicia cuando arranca el televisor. Si tu root es temporal, vuelve a hacer root primero. En reposo es distinto: la sincronización vuelve al encender el televisor.
- Sin root, los televisores TCL también pueden impedir que Android reinicie una app que se ha cerrado por un error. Ábrela de nuevo, o busca en la app de seguridad de TCL **Permission Shield** y luego **Auto Launch Permission**. Este menú no se ha probado en el televisor de pruebas.
</details>

<details>
<summary><b>La app no encuentra el Bridge</b></summary>

- Comprueba que el Bridge está encendido y en la misma red que el televisor.
- Elige **Enter address** y escribe la dirección del Bridge. La encontrarás en la app Hue, en los ajustes del Bridge.
</details>

<details>
<summary><b>Las luces van adelantadas o atrasadas</b></summary>

La app envía los colores 75 ms antes de que la pantalla los muestre, para compensar el retraso del Bridge y de las luces. Puedes cambiarlo mientras se reproduce un vídeo, con un televisor con root: usa un número mayor si las luces van atrasadas y uno menor si van adelantadas.

```sh
adb shell "su -c 'am startservice --user 0 -n app.lumasync.tv/.SyncService --ei lightLead 75'"
```

El estilo también cuenta: **Game** es el más rápido, **Comfort** y **Relax** son lentos a propósito.
</details>

## Limitaciones conocidas

- Probada por una sola persona, en un solo modelo de televisor.
- La app acepta el certificado del Bridge sin verificarlo. Úsala en una red de confianza.
- Cuando un vídeo empieza a 24 o 25 imágenes por segundo, las luces siguen la pantalla durante medio segundo como máximo, hasta que entra la lectura anticipada.
- Después de varios vídeos cerrados justo después de abrirlos, el televisor de pruebas muestra los vídeos ligeros (SDR, hasta 1080p y 30 imágenes por segundo) con su chip gráfico. La lectura anticipada no ve nada ahí, así que las luces siguen la pantalla, entre 10 y 20 ms después, hasta que se reinicia el televisor.
- Las franjas gris oscuro, en lugar de negras, dejan un brillo tenue.
- Dolby Vision funciona, pero sus colores no se han calibrado.

## Colaborar

Las incidencias y los pull requests son bienvenidos. Lo más útil ahora mismo:

- **Informes de compatibilidad** de otros modelos TCL: modelo, versión de firmware, método de root y lo que dicen los registros
- **Traducciones** de la interfaz: traduce `res/values/strings.xml` en `res/values-<language code>/strings.xml` y añade el idioma al menú de ajustes en `MainActivity.java`
- **Comentarios sobre apps de streaming** que no aparecen en [Compatibilidad](#compatibilidad)
- **Comentarios sobre dispositivos HDMI**: consolas, reproductores, TV boxes, ordenadores, 120 Hz y VRR

Para hacer una pregunta o compartir tus resultados, únete al [servidor de Discord](https://discord.gg/dEUrHhsntb).

Antes de publicar registros o capturas, quita la dirección de tu Bridge, tus claves y los nombres de tus habitaciones.

## Autoría

Creada y mantenida por [@Jeeesuuus](https://github.com/Jeeesuuus).

## Agradecimientos

- [Philiphall6](https://github.com/Philiphall6), por el root de TCL y el gestor de root usados en las pruebas
- [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture), por sus notas sobre el servicio de captura de MediaTek, en las que se basa el modo sin root
- [Clean Your TV](https://github.com/Gathin23/cleanyourtv), por su inventario de modelos TCL
- [Bouncy Castle](https://www.bouncycastle.org/), por DTLS. Conserva su propia licencia, consulta [THIRD_PARTY_NOTICES.txt](../../THIRD_PARTY_NOTICES.txt).

## Licencia

Publicada bajo la [licencia MIT](../../LICENSE).

LumaSync TV es un proyecto independiente. No está afiliado a Signify, Philips, TCL, MediaTek, Google, ningún servicio de streaming ni los autores de las herramientas de root, ni cuenta con su respaldo. "Philips Hue" y los demás nombres de productos son marcas de sus propietarios, y se usan aquí solo para describir la compatibilidad.
