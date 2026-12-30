<p align="center">
  <img src="../banner.png" alt="LumaSync TV: as cores da borda da imagem continuam na parede atrás da TV" width="100%">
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
  <b>Português</b> •
  <a href="README.nl.md">Nederlands</a><br>
  <a href="README.pl.md">Polski</a> •
  <a href="README.tr.md">Türkçe</a> •
  <a href="README.ru.md">Русский</a> •
  <a href="README.ja.md">日本語</a> •
  <a href="README.ko.md">한국어</a> •
  <a href="README.zh-CN.md">简体中文</a><br>
  <sub>Traduzido da versão em inglês, que é atualizada primeiro. Correções são bem-vindas.</sub>
</p>

---

<p align="center">
  <b>Sincroniza as luzes Philips Hue com a imagem, direto em uma TV TCL com Android TV.</b><br>
  Com root, também acompanha o streaming protegido por DRM (Netflix, Disney+, HBO Max e outros)<br>
  e aparelhos HDMI como consoles, players e TV boxes, com o HDCP ligado.
</p>

<p align="center">
  <a href="#recursos">Recursos</a> •
  <a href="#capturas-de-tela">Capturas de tela</a> •
  <a href="#compatibilidade">Compatibilidade</a> •
  <a href="#primeiros-passos">Primeiros passos</a> •
  <a href="#como-funciona">Como funciona</a> •
  <a href="#solução-de-problemas">Solução de problemas</a> •
  <a href="#como-contribuir">Como contribuir</a>
</p>

---

O LumaSync TV lê a imagem exibida na sua TV e envia as cores correspondentes às suas luzes Hue, cerca de 60 vezes por segundo. Cada luz continua a parte da imagem que está ao lado dela, e a imagem parece se espalhar pela parede.

Tudo roda na própria TV. Não é preciso deixar um computador ligado nem comprar uma caixa HDMI.

<p align="center">
  <img src="../app-wave.webp" alt="Ativando a sincronização: uma onda de cor sai do botão de ligar e dá vida à paisagem em preto e branco" width="720">
</p>

> [!WARNING]
> Até agora, o LumaSync TV foi testado em **uma única TV: a TCL 55C745, versão X2**. Outros modelos da TCL têm o mesmo chip, mas o LumaSync TV não foi testado neles. O root é necessário para vídeos protegidos e para a melhor sincronia. Leia [Compatibilidade](#compatibilidade) antes de começar.

## Recursos

- **Luzes no ritmo da imagem.** O app lê o vídeo antes de a TV terminar de processá-lo e envia cada cor um pouco antes para compensar o atraso das luzes. Na TV de teste, as luzes mudam com poucos centésimos de segundo de diferença em relação à tela.
- **Funciona com conteúdo protegido por DRM (root).** Nas ferramentas que capturam a tela, os vídeos protegidos costumam aparecer pretos. O LumaSync TV lê as cores na borda da imagem final, então suas luzes continuam acompanhando o filme, em qualquer app.
- **Funciona com aparelhos HDMI, com HDCP (root).** Suas luzes acompanham o que estiver ligado à TV: console, player de Blu-ray, TV box ou computador.
- **Cores fiéis às bordas.** Cada luz acompanha a borda da imagem mais próxima dela, de acordo com as posições definidas no app Hue.
- **Todos os formatos comuns.** De 15 a 60 imagens por segundo, e 120 em 1080p, de 144p a 4K, padrão e HDR, com barras pretas em cima, nas laterais ou em toda a volta. Veja [Formatos testados](#formatos-testados).
- **Escuro de verdade quando a imagem é escura.** Com a tela preta, as luzes se apagam.
- **Pareamento pela TV.** O app encontra o seu Hue Bridge. Aperte o botão dele, escolha uma área de entretenimento e pronto.
- **Luzes apagadas com a TV.** Ao desligar a TV, as luzes da sua área de entretenimento também se apagam. Elas voltam com a imagem.
- **Interface feita para o controle remoto.** Uma única barra para tudo: sete estilos, o brilho e as suas áreas de entretenimento.
- **Pequeno e independente.** Java simples e um pouco de C. Sem Gradle, sem NDK, sem nuvem e sem telemetria.

> [!NOTE]
> O app segue o idioma da TV (francês, ou inglês em todos os outros casos), ou o que você escolher nas configurações dele.

## Capturas de tela

| Boas-vindas | Pareamento |
|---|---|
| <img src="../app-welcome.jpg" alt="Primeira abertura: uma paisagem em preto e branco e o botão Connect"> | <img src="../app-pairing.jpg" alt="Aguardando o botão do Bridge: a luz em volta da tela mostra o tempo restante"> |
| **Tudo pronto** | **Configurações** |
| <img src="../app-ready.jpg" alt="Bridge conectado: a paisagem ganha cor e as luzes estão prontas"> | <img src="../app-menu.jpg" alt="Menu de estilos aberto acima da barra de configurações"> |

Os nomes do Bridge e dos cômodos são exemplos.

## Compatibilidade

| TV | Com root | Sem root |
|---|---|---|
| **TCL 55C745, versão X2**<br>Android 14, `V8-T653T01-LF1V643` | ✅ Testado, com GhostLock + ReSukiSU | ✅ Testado |
| TCL 55C7K, 55C7L e C8L | ❔ Não testado | ❔ Não testado, muito provável: o [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture) ou o [Universal Ambient Light](https://github.com/vasmarfas/universal-ambient-light) já lê a imagem nessas TVs pelo mesmo serviço |
| [Modelos TCL com o mesmo chip](#modelos-tcl-com-o-mesmo-chip) | ❔ Não testado | ❔ Não testado, provável |
| TCL C745 e C845, versão X1 | ❌ Outro chip, não deve funcionar | ❌ Outro chip, não deve funcionar |
| Outras marcas | ❔ Não testado, pouco provável que funcione como está | ❔ Não testado, pouco provável que funcione como está |

**Confira sua TV antes de instalar.** Abra **Configurações > Sistema > Sobre**. É preciso ter o Android 14 e uma versão de firmware que comece com `V8-T653T01` ou `V8-0012T01`. Os modelos da América do Norte têm `T02` em vez de `T01`, e a C8L tem `V8-0015T01`. O nome do modelo não basta: a TCL vendeu a C745 e a C845 com dois chips diferentes, e só a versão X2 tem o certo.

| Fonte | Com root | Sem root |
|---|---|---|
| YouTube, Twitch, Molotov e outros vídeos sem proteção, padrão e HDR | ✅ Funciona | ✅ Funciona, com as luzes um pouco depois |
| Netflix, Disney+, HBO Max, Prime Video, Apple TV, Canal+, Paramount+ (protegidos por DRM) | ✅ Funciona | ❌ As luzes ficam apagadas |
| Crunchyroll e outros apps protegidos | ❔ Deve funcionar do mesmo jeito, não testado | ❌ As luzes ficam apagadas |
| Aparelhos HDMI, com HDCP | ✅ Funciona. Testado com um PlayStation 5 em 4K 60 Hz HDR, com HDCP 2.2 ligado | ❔ Não testado |
| HDMI a 120 Hz ou com VRR | ❔ Não testado | ❔ Não testado |

O LumaSync TV depende de dois componentes presentes nas TVs com chip MediaTek: o monitor de pixels do driver da tela (com root) e o serviço de captura (sem root). Ele só pede cores a esses componentes e não muda nenhuma configuração da TV. O jeito mais seguro de conferir é instalar o app, iniciar um vídeo e olhar os [logs](#solução-de-problemas).

As cores foram calibradas na 55C745. Em outro painel, podem parecer um pouco mais ou um pouco menos vivas.

### Modelos TCL com o mesmo chip

Relatos de donos exatamente destes modelos mostram o mesmo chip da 55C745 e o Android 14. O LumaSync TV não foi testado em nenhum deles, então [o seu relato](#como-contribuir) ajudaria.

| Série | Modelos |
|---|---|
| C765, C805, C845, C855, C89 | 55C765X1, 50C805, 55C805, 55C845X2, 75C845X2, 65C855, 85C89B, 65C89K |
| C6K, C7K, C8K | 55C6K, 65C6K, 85C6K, 55C61K, 50C7K, 55C7K, 65C7K, 50C71K, 55C69K, 75C81K, 85C81K |
| C7L, RM7L | 55C7L, 65C7L, 85RM7L |
| Q6C, Q7C, Q7D, QM8B, T8C | 55Q6C, 65Q6C, 98Q6C, 65Q7C, 55Q7D Pro, 65Q7D Pro, 50QM8B, 55QM8B, 85QM8B, 55T8C, 65T8C |
| P745, P8K, P8L, MQLED80 | 98P745, 55P8K, 65P8L, 65P89L, 65MQLED80 |
| América do Norte | 55QM751G, 75QM751G, 65QM7K, 75QM8K, 55Q77K, 75T7, 55A400U (mesmo chip, outro firmware) |

Outros tamanhos costumam ter o mesmo chip, mas nem sempre: a 55P8K tem, a 75P8K não. Alguns modelos parecem iguais, mas têm outro chip, então não devem funcionar: 55C645, 55C655, 55C6KS, 55C735, 65C735, 65C935, 55P6K, 55P7K, 75P8K, 55Q651G, 55Q750G, 55QM5K.

Fontes: o inventário do [Clean Your TV](https://github.com/Gathin23/cleanyourtv/blob/main/examples/README.md) e o [projeto de root](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT/issues) para a 65C855 e a 98P745.

### Formatos testados

Cerca de 110 vídeos criados para os testes foram reproduzidos na 55C745, e as luzes comparadas com a imagem:

- **Taxa:** 15, 24, 25, 30, 48, 50 e 60 imagens por segundo, e 120 em 1080p
- **Tamanho:** de 144p a 4K (2160p)
- **Codec:** H.264, HEVC, VP9, AV1, MPEG-2, VP8, MPEG-4
- **Faixa dinâmica:** SDR, HDR10, HLG, BT.2020
- **Formato:** 16:9, 1.85, 2:1, 2.35 a 2.76, 21:9, 32:9, 4:3, 14:9, quadrado, vertical, barras pretas nos quatro lados, barras que mudam durante o filme

Em alguns casos, a leitura antecipada não está disponível e as luzes acompanham a própria tela, de 10 a 20 ms depois: 15 imagens por segundo, entrelaçado 480i e 576i, e tudo o que for menor que 480p. O entrelaçado 1080i mantém a leitura antecipada.

### Fazer root na TV

Este repositório não inclui nenhum método de root. O LumaSync TV foi testado com o trabalho de [**Philiphall6**](https://github.com/Philiphall6):

- [ghostlock-tcl-T653T01-ROOT](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT): root temporário
- [ReSukiSU_AndroidTV_TCL](https://github.com/Philiphall6/ReSukiSU_AndroidTV_TCL): gerenciador de acesso root

Esse projeto é feito oficialmente para a TCL C855 com o firmware `V643`. A 55C745 usada aqui tem a mesma versão de firmware. Leia primeiro as instruções e os avisos dele.

> [!CAUTION]
> Fazer root pode travar ou danificar a TV e pode anular a garantia. Este root é temporário: ele se perde a cada reinicialização. Até você fazer o root de novo, o LumaSync TV funciona como [sem root](#compatibilidade).

## Primeiros passos

### Requisitos

- Uma TV compatível, acessível por `adb`: com root, ou com a depuração USB sempre ativada
- Um Philips Hue Bridge compatível com áreas de entretenimento, na mesma rede da TV
- Uma **área de entretenimento** criada no app Hue, com as luzes posicionadas onde elas realmente estão

### 1. Instalar

Baixe o APK da [versão mais recente](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/releases/latest) e instale-o pelo computador:

```sh
adb connect TV_IP:5555
adb install --user current LumaSyncTV-v0.2.0.apk
```

Se a conexão for recusada, veja [Solução de problemas](#solução-de-problemas).

### 2. Dar acesso à imagem

- **Com root:** abra o **LumaSync TV** na TV e autorize-o no seu gerenciador de root.
- **Sem root:** deixe a depuração USB ativada. Na primeira vez, a TV pergunta se deve permitir a depuração: o pedido vem do próprio LumaSync TV, que se conecta à TV em que está rodando. Aceite e marque a caixa para permitir sempre.

### 3. Parear com o Bridge

1. Escolha **Connect**. Se você tiver vários Bridges, selecione o seu na lista.
2. Aperte o botão redondo do Bridge em até um minuto. A luz em volta da tela mostra o tempo restante.
3. Confira a área de entretenimento mostrada na barra, mude se for preciso e escolha **Get started**.

A sincronização começa na hora, e recomeça sempre que você abre o app. Dá para desativar isso nas configurações, na ponta direita da barra.

> [!NOTE]
> As chaves do seu Bridge ficam no armazenamento privado do app, na TV. Elas não estão no APK e nunca são enviadas para outro lugar.

### Compilar o código

É preciso ter macOS ou Linux (x86-64), com JDK 17, Python 3, clang, `zip`, `curl` e o Android SDK 34 (build-tools 34.0.0). A compilação foi testada no macOS e no Ubuntu 22.04. No Windows, o WSL talvez funcione, mas não foi testado.

```sh
git clone https://github.com/Jeeesuuus/lumasync-hue-tcl-tv.git
cd lumasync-hue-tcl-tv
./build.sh                           # gera build/LumaSyncTV.apk
TV=TV_IP:5555 ./build.sh install     # gera e instala na TV
```

A sua versão é assinada com a sua própria chave. Se a versão publicada já estiver instalada, desinstale-a primeiro.

## Como funciona

```mermaid
flowchart TB
    V["Vídeo"] --> P["Processamento de imagem da TV"] --> S["Painel"]
    V -. "leitura antecipada, de 0,1 a 0,2 s antes" .-> E
    S -. "leitura da tela, cores reais" .-> E
    E["Motor de cores"] -->|"DTLS, 60 pacotes/s"| B["Hue Bridge"] --> L(("Luzes"))
```

1. **Duas leituras da mesma imagem.** A leitura da tela mostra o que o painel realmente exibe. A leitura antecipada vê o vídeo antes de a TV processá-lo. O motor aprende como uma se transforma na outra, no tempo e na cor, e confere isso a cada imagem. Se a leitura antecipada errar, ela é descartada na hora e as luzes acompanham a tela.
2. **Monitor de pixels (root).** O driver da tela pode informar a cor de um pixel. O app move esse pixel pelas bordas, no ritmo da varredura da tela, e lê vários milhares de pontos por segundo.
3. **Serviço de captura (sem root).** O app pede ao serviço de captura da TV imagens minúsculas de 128 por 72 pixels, usando a conta de depuração da própria TV.
4. **Amostragem das bordas.** Cada luz recebe uma faixa ao longo da borda mais próxima: 15% da altura em cima ou embaixo, 16% da largura nas laterais. As barras pretas são detectadas e ignoradas.
5. **Envio.** As cores vão para o Bridge pela API Hue Entertainment, sobre DTLS.

**Sobre DRM e HDCP:** o LumaSync TV não contorna nem remove a proteção contra cópia. Ele só lê pontos espalhados pelas bordas, transforma-os em uma cor média por luz e não grava nada.

### Estrutura do projeto

```text
├── build.sh                 Script de compilação, sem Gradle
├── java/app/lumasync/tv/
│   ├── HueEngine.java       Motor de cores, distribuição das luzes, autoteste
│   ├── HueNet.java          Pareamento, API REST do Hue e envio por DTLS
│   ├── SyncService.java     Threads de leitura e de envio
│   ├── Capture.java         Fala com o serviço de captura, sem root
│   ├── Adb.java             Cliente adb mínimo, sem root
│   └── MainActivity.java    Interface na TV
├── native/
│   ├── pixel.c              Lê as bordas com o monitor de pixels, com root
│   ├── capture.c            Lê as imagens do serviço de captura, sem root
│   ├── edges.h              Cores das bordas e detecção de barras pretas
│   ├── test_edges.c         Testa edges.h
│   ├── test_pixel.c         Testa pixel.c com uma tela simulada
│   └── elf.py               Linker mínimo, substitui o NDK
├── res/                     Imagens, ícones e textos do app, em inglês e francês
└── docs/                    Imagens e traduções desta página
```

### Testes

```sh
# Cores das bordas e barras pretas
clang -O2 -Wall native/test_edges.c -o /tmp/test_edges && /tmp/test_edges

# Leitor de pixels, com uma tela simulada (um ou dois minutos)
clang -O2 -w native/test_pixel.c -o /tmp/test_pixel -lm && /tmp/test_pixel

# Motor de cores
javac -encoding UTF-8 -d /tmp/lumasync java/app/lumasync/tv/HueEngine.java
java -ea -cp /tmp/lumasync app.lumasync.tv.HueEngine

# Cliente adb, com uma TV simulada (depois de ./build.sh)
java -ea -cp build/classes app.lumasync.tv.Adb
```

Cada teste termina com uma linha que diz `OK`. A tela simulada é aleatória, então uma verificação pode falhar por acaso: o teste do leitor de pixels recomeça com outros números, até oito execuções no total.

## Solução de problemas

Comece pelos logs:

```sh
adb logcat -s LumaSync
```

| Mensagem do log | Significado |
|---|---|
| `pixel monitor, early read` | Melhor modo: a leitura antecipada e a leitura da tela estão ativas |
| `pixel monitor` | Só leitura da tela: as luzes reagem um pouco depois |
| `capture service`, `capture service, early read` | Os mesmos dois modos, sem root |
| `nothing to read` | Nada está sendo reproduzido, o vídeo é protegido e a TV não tem root, ou o app não tem acesso à imagem |
| `pixel monitor stopped` … `this TV has none` | O monitor de pixels não funciona nesta TV. O app passa a usar o serviço de captura |
| `waiting: another app controls the lights` | Uma Hue Sync Box ou outro app está usando as luzes. O LumaSync TV assume assim que o outro parar |
| `reconnecting...` | O Bridge está inacessível ou ainda está encerrando a sessão anterior |
| `access removed`, `area deleted` | O Bridge não reconhece mais o LumaSync TV, ou a área foi excluída no app Hue. O app diz o que fazer |

<details>
<summary><b>O computador não consegue se conectar à TV</b></summary>

Em algumas TVs, como a 65Q7D Pro e a 65C8L, a depuração USB sozinha não abre a porta 5555. Ative **Depuração por Wi-Fi** nas opções do desenvolvedor, comece a parear um dispositivo e use o código e as portas mostrados na TV:

```sh
adb pair TV_IP:PAIRING_PORT
adb connect TV_IP:CONNECTION_PORT
adb tcpip 5555
adb connect TV_IP:5555
```

Sem root, o LumaSync TV também usa a porta 5555. Se uma reinicialização a fechar, repita estes passos.
</details>

<details>
<summary><b>As luzes não reagem</b></summary>

- Confira se a TV ainda está com root: um root temporário se perde a cada reinicialização. O app avisa isso no alto da tela.
- Confira se o LumaSync TV está autorizado no seu gerenciador de root.
- Sem root, confira se a depuração USB está ativada, se você aceitou o pedido da TV (abra o LumaSync TV de novo para vê-lo outra vez) e se o vídeo não é protegido.
- Pare qualquer outro app ou aparelho que sincronize com o Bridge. Ele só aceita uma sessão de sincronização por vez.
</details>

<details>
<summary><b>O app diz "Lights already in use"</b></summary>

Uma Hue Sync Box, ou o app Hue Sync em um computador, está controlando as mesmas luzes. Pare esse controle: o LumaSync TV assume sozinho. Até lá, o status da sincronização é **Waiting**.
</details>

<details>
<summary><b>O app diz "This TV isn't supported"</b></summary>

Nem o monitor de pixels nem o serviço de captura funcionam nesta TV. [Abra uma issue](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/issues) com o modelo, a versão do firmware e os logs.
</details>

<details>
<summary><b>A sincronização não volta sozinha</b></summary>

- Depois que a TV reiniciar, abra o LumaSync TV uma vez: nada o inicia quando a TV arranca. Se o seu root for temporário, faça primeiro o root de novo. No modo de espera é diferente: a sincronização volta quando você liga a TV.
- Sem root, as TVs TCL também podem impedir o Android de reabrir um app que travou. Abra-o de novo ou procure, no app de segurança da TCL, **Permission Shield** e depois **Auto Launch Permission**. Esse menu não foi testado na TV de teste.
</details>

<details>
<summary><b>O app não encontra o Bridge</b></summary>

- Confira se o Bridge está ligado e na mesma rede da TV.
- Escolha **Enter address** e digite o endereço do Bridge. Ele aparece no app Hue, nas configurações do Bridge.
</details>

<details>
<summary><b>As luzes estão adiantadas ou atrasadas</b></summary>

O app envia as cores 75 ms antes de a tela mostrá-las, para compensar o atraso do Bridge e das luzes. Dá para mudar isso durante um vídeo, em uma TV com root: use um número maior se as luzes estiverem atrasadas e um menor se estiverem adiantadas.

```sh
adb shell "su -c 'am startservice --user 0 -n app.lumasync.tv/.SyncService --ei lightLead 75'"
```

O estilo também conta: **Game** é o mais rápido, **Comfort** e **Relax** são lentos de propósito.
</details>

## Limitações conhecidas

- Testado por uma só pessoa, em um só modelo de TV.
- O app aceita o certificado do Bridge sem verificá-lo. Use-o em uma rede de confiança.
- Quando um vídeo começa a 24 ou 25 imagens por segundo, as luzes acompanham a tela por até meio segundo, antes de a leitura antecipada assumir.
- Depois de vários vídeos fechados logo após a abertura, a TV de teste mostra vídeos leves (SDR, até 1080p e 30 imagens por segundo) pelo chip gráfico. A leitura antecipada não vê nada ali, então as luzes acompanham a tela, de 10 a 20 ms depois, até a TV reiniciar.
- Barras cinza-escuras, em vez de pretas, deixam um brilho fraco.
- O Dolby Vision funciona, mas as cores dele não foram calibradas.

## Como contribuir

Issues e pull requests são bem-vindos. As contribuições mais úteis no momento:

- **Relatos de compatibilidade** de outros modelos TCL: modelo, versão do firmware, método de root e o que dizem os logs
- **Traduções** da interface: traduza `res/values/strings.xml` para `res/values-<language code>/strings.xml` e adicione o idioma ao menu de configurações em `MainActivity.java`
- **Relatos sobre apps de streaming** que não estão em [Compatibilidade](#compatibilidade)
- **Relatos sobre aparelhos HDMI**: consoles, players, TV boxes, computadores, 120 Hz e VRR

Para fazer uma pergunta ou mostrar seus resultados, entre no [servidor do Discord](https://discord.gg/dEUrHhsntb).

Antes de publicar logs ou capturas, remova o endereço do seu Bridge, as suas chaves e os nomes dos seus cômodos.

## Autoria

Criado e mantido por [@Jeeesuuus](https://github.com/Jeeesuuus).

## Agradecimentos

- [Philiphall6](https://github.com/Philiphall6), pelo root da TCL e pelo gerenciador de root usados nos testes
- [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture), pelas notas sobre o serviço de captura da MediaTek, base do modo sem root
- [Clean Your TV](https://github.com/Gathin23/cleanyourtv), pelo inventário de modelos TCL
- [Bouncy Castle](https://www.bouncycastle.org/), pelo DTLS. Ele mantém a própria licença, veja [THIRD_PARTY_NOTICES.txt](../../THIRD_PARTY_NOTICES.txt).

## Licença

Publicado sob a [licença MIT](../../LICENSE).

O LumaSync TV é um projeto independente. Ele não é afiliado à Signify, Philips, TCL, MediaTek, Google, a nenhum serviço de streaming nem aos autores das ferramentas de root, nem endossado por eles. "Philips Hue" e os outros nomes de produtos são marcas de seus donos, usadas aqui apenas para descrever a compatibilidade.
