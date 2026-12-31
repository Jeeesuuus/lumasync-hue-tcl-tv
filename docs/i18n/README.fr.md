<p align="center">
  <img src="../banner.png" alt="LumaSync TV: the colors at the edge of the picture continue on the wall behind the TV" width="100%">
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
  <b>Français</b> •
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
  <a href="README.zh-CN.md">简体中文</a><br>
  <sub>Traduit depuis la version anglaise, mise à jour en premier. Les corrections sont les bienvenues.</sub>
</p>

---

<p align="center">
  <b>Synchronise vos lampes Philips Hue avec l'image, directement depuis une TV Android de TCL.</b><br>
  Avec le root, l'app suit aussi les contenus protégés par DRM (Netflix, Disney+, HBO Max, etc.)<br>
  et les appareils HDMI comme les consoles, les lecteurs et les box, en laissant le HDCP activé.
</p>

<p align="center">
  <a href="#fonctions">Fonctions</a> •
  <a href="#captures-décran">Captures d'écran</a> •
  <a href="#compatibilité">Compatibilité</a> •
  <a href="#pour-commencer">Pour commencer</a> •
  <a href="#comment-ça-marche">Comment ça marche</a> •
  <a href="#dépannage">Dépannage</a> •
  <a href="#contribuer">Contribuer</a>
</p>

---

LumaSync TV lit l'image affichée par votre TV et envoie les couleurs correspondantes à vos lampes Hue, environ 60 fois par seconde. Chaque lampe prolonge la partie de l'image dont elle est proche : l'image semble déborder sur le mur.

Tout se passe sur la TV elle-même. Il n'y a pas d'ordinateur à laisser allumé, ni de boîtier HDMI à acheter.

<p align="center">
  <img src="../app-wave.webp" alt="Activation de la synchro : une vague de couleur part du bouton et réveille le paysage en noir et blanc" width="720">
</p>

> [!WARNING]
> Pour l'instant, LumaSync TV n'a été testée que sur **une seule TV : la TCL 55C745, version X2**. D'autres modèles TCL ont la même puce, mais LumaSync TV n'y a pas été essayée. Le root est nécessaire pour les vidéos protégées et pour la meilleure synchronisation. Lisez [Compatibilité](#compatibilité) avant de commencer.

## Fonctions

- **Des lampes en rythme avec l'image.** L'app lit la vidéo avant que la TV ait fini de la traiter, et envoie chaque couleur un peu en avance pour compenser le retard des lampes. Sur la TV de test, les lampes changent à quelques centièmes de seconde de l'écran.
- **Marche avec les contenus protégés par DRM (root).** Les outils qui capturent l'écran ne voient en général qu'une image noire sur ces vidéos. LumaSync TV lit plutôt les couleurs au bord de l'image finale : vos lampes continuent de suivre le film, quelle que soit l'app.
- **Marche avec les appareils HDMI, HDCP compris (root).** Vos lampes suivent ce qui est branché à la TV : console, lecteur Blu-ray, box ou ordinateur.
- **Des couleurs fidèles aux bords.** Chaque lampe suit le bord de l'image le plus proche d'elle, d'après les positions réglées dans l'app Hue.
- **Tous les formats courants.** De 15 à 60 images par seconde, et 120 en 1080p, de 144p à la 4K, en standard et en HDR, avec des bandes noires en haut, sur les côtés ou tout autour. Voir [Formats testés](#formats-testés).
- **Vraiment noir quand l'image est noire.** Sur un écran noir, les lampes s'éteignent.
- **Association depuis la TV.** L'app trouve votre pont Hue. Appuyez sur son bouton, choisissez un espace de divertissement, et c'est prêt.
- **Lampes éteintes avec la TV.** Éteignez la TV, et les lampes de votre espace de divertissement s'éteignent aussi. Elles reviennent avec l'image.
- **Une interface pensée pour la télécommande.** Une seule barre pour tout : sept styles, la luminosité et vos espaces de divertissement.
- **Petite et autonome.** Du Java simple et un peu de C. Pas de Gradle, pas de NDK, pas de cloud et aucune collecte de données.

> [!NOTE]
> L'app suit la langue de la TV (français, ou anglais partout ailleurs), ou celle que vous choisissez dans ses réglages.

## Captures d'écran

| Accueil | Association |
|---|---|
| <img src="../app-welcome.jpg" alt="Premier démarrage : un paysage en noir et blanc et un bouton pour connecter le pont"> | <img src="../app-pairing.jpg" alt="Attente du bouton du pont : la lumière autour de l'écran montre le temps restant"> |
| **Prêt** | **Réglages** |
| <img src="../app-ready.jpg" alt="Pont connecté : le paysage prend ses couleurs et les lampes sont prêtes"> | <img src="../app-menu.jpg" alt="Menu des styles ouvert au-dessus de la barre de réglages"> |

Les noms du pont et des pièces sont des exemples.

## Compatibilité

| TV | Avec root | Sans root |
|---|---|---|
| **TCL 55C745, version X2**<br>Android 14, `V8-T653T01-LF1V643` | ✅ Testé, avec GhostLock + ReSukiSU | ✅ Testé |
| TCL 55C7K, 55C7L et C8L | ❔ Non testé | ❔ Non testé, très probable : [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture) ou [Universal Ambient Light](https://github.com/vasmarfas/universal-ambient-light) y lit déjà l'image par le même service |
| [Modèles TCL avec la même puce](#modèles-tcl-avec-la-même-puce) | ❔ Non testé | ❔ Non testé, probable |
| TCL C745 et C845, version X1 | ❌ Autre puce, ne devrait pas marcher | ❌ Autre puce, ne devrait pas marcher |
| Autres marques | ❔ Non testé, peu de chances que ça marche tel quel | ❔ Non testé, peu de chances que ça marche tel quel |

**Vérifiez votre TV avant d'installer.** Ouvrez **Paramètres > Système > À propos**. Il faut Android 14 et une version de logiciel qui commence par `V8-T653T01` ou `V8-0012T01`. Les modèles d'Amérique du Nord ont `T02` au lieu de `T01`, et la C8L a `V8-0015T01`. Le nom du modèle ne suffit pas : TCL a vendu la C745 et la C845 avec deux puces différentes, et seule la version X2 a la bonne.

| Source | Avec root | Sans root |
|---|---|---|
| YouTube, Twitch, Molotov et autres vidéos non protégées, standard et HDR | ✅ Marche | ✅ Marche, lampes un peu plus tard |
| Netflix, Disney+, HBO Max, Prime Video, Apple TV, Canal+, Paramount+ (protégés par DRM) | ✅ Marche | ❌ Les lampes restent éteintes |
| Crunchyroll et autres applis protégées | ❔ Devrait marcher pareil, pas essayé | ❌ Les lampes restent éteintes |
| Appareils HDMI, HDCP compris | ✅ Marche. Testé avec une PlayStation 5 en 4K 60 Hz HDR, HDCP 2.2 activé | ❔ Non testé |
| HDMI en 120 Hz ou avec VRR | ❔ Non testé | ❔ Non testé |

LumaSync TV s'appuie sur deux éléments présents dans les TV à puce MediaTek : le moniteur de pixels du pilote d'affichage (avec root) et le service de capture (sans root). Elle leur demande seulement des couleurs, et ne change aucun réglage de la TV. Le plus sûr pour vérifier : installez l'app, lancez une vidéo et regardez les [journaux](#dépannage).

Les couleurs ont été réglées sur la 55C745. Sur une autre dalle, elles peuvent paraître un peu plus ou un peu moins vives.

<!-- tv-reports: written by the Discord bot, a change here is lost -->
### TV vérifiées sur Discord

L’équipe a vérifié ces TV avec les personnes du [serveur Discord](https://discord.gg/dEUrHhsntb). Ce tableau se met à jour tout seul.

| TV | Root | Résultat |
|---|---|---|
| **TCL 55C745**<br>Android TV 14 | Root inconnu | ✅ Marche |
<!-- /tv-reports -->

### Modèles TCL avec la même puce

Des relevés de propriétaires de ces modèles exacts montrent la même puce que la 55C745, et Android 14. LumaSync TV n'a été essayée sur aucun d'eux, donc [votre retour](#contribuer) serait utile.

| Série | Modèles |
|---|---|
| C765, C805, C845, C855, C89 | 55C765X1, 50C805, 55C805, 55C845X2, 75C845X2, 65C855, 85C89B, 65C89K |
| C6K, C7K, C8K | 55C6K, 65C6K, 85C6K, 55C61K, 50C7K, 55C7K, 65C7K, 50C71K, 55C69K, 75C81K, 85C81K |
| C7L, RM7L | 55C7L, 65C7L, 85RM7L |
| Q6C, Q7C, Q7D, QM8B, T8C | 55Q6C, 65Q6C, 98Q6C, 65Q7C, 55Q7D Pro, 65Q7D Pro, 50QM8B, 55QM8B, 85QM8B, 55T8C, 65T8C |
| P745, P8K, P8L, MQLED80 | 98P745, 55P8K, 65P8L, 65P89L, 65MQLED80 |
| Amérique du Nord | 55QM751G, 75QM751G, 65QM7K, 75QM8K, 55Q77K, 75T7, 55A400U (même puce, autre logiciel) |

Les autres tailles ont souvent la même puce, mais pas toujours : la 55P8K l'a, la 75P8K non. Certains modèles se ressemblent mais ont une autre puce, donc ils ne devraient pas marcher : 55C645, 55C655, 55C6KS, 55C735, 65C735, 65C935, 55P6K, 55P7K, 75P8K, 55Q651G, 55Q750G, 55QM5K.

Sources : l'inventaire de [Clean Your TV](https://github.com/Gathin23/cleanyourtv/blob/main/examples/README.md), et le [projet de root](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT/issues) pour la 65C855 et la 98P745.

### Formats testés

Environ 110 vidéos fabriquées pour les tests ont été jouées sur la 55C745, et les lampes comparées à l'image :

- **Cadence :** 15, 24, 25, 30, 48, 50 et 60 images par seconde, et 120 en 1080p
- **Taille :** de 144p à la 4K (2160p)
- **Codec :** H.264, HEVC, VP9, AV1, MPEG-2, VP8, MPEG-4
- **Dynamique :** SDR, HDR10, HLG, BT.2020
- **Forme :** 16:9, 1.85, 2:1, 2.35 à 2.76, 21:9, 32:9, 4:3, 14:9, carrée, verticale, bandes noires sur les quatre côtés, bandes qui changent pendant le film

Dans quelques cas, la lecture en avance n'est pas disponible et les lampes suivent l'écran lui-même, 10 à 20 ms après lui : 15 images par seconde, entrelacé 480i et 576i, et tout ce qui est plus petit que le 480p. L'entrelacé 1080i garde la lecture en avance.

### Rooter la TV

Ce dépôt ne fournit aucune méthode de root. LumaSync TV a été testée avec le travail de [**Philiphall6**](https://github.com/Philiphall6) :

- [ghostlock-tcl-T653T01-ROOT](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT) : root temporaire
- [ReSukiSU_AndroidTV_TCL](https://github.com/Philiphall6/ReSukiSU_AndroidTV_TCL) : gestionnaire des accès root

Ce projet vise officiellement la TCL C855 avec le logiciel `V643`. La 55C745 utilisée ici a la même version de logiciel. Lisez d'abord ses instructions et ses avertissements.

> [!CAUTION]
> Rooter peut faire planter ou abîmer votre TV, et peut annuler sa garantie. Ce root est temporaire : il se perd à chaque redémarrage. Tant que vous n'avez pas rooté la TV de nouveau, LumaSync TV marche comme [sans root](#compatibilité).

## Pour commencer

### Ce qu'il faut

- Une TV compatible, joignable avec `adb` : rootée, ou avec le débogage USB laissé activé
- Un pont Philips Hue qui gère les espaces de divertissement, sur le même réseau que la TV
- Un **espace de divertissement** créé dans l'app Hue, avec vos lampes placées là où elles sont vraiment

### 1. Installer

Téléchargez l'APK de la [dernière version](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/releases/latest), puis installez-le depuis votre ordinateur :

```sh
adb connect TV_IP:5555
adb install --user current LumaSyncTV-v0.2.0.apk
```

Si la connexion est refusée, voyez [Dépannage](#dépannage).

### 2. Donner accès à l'image

- **Avec root :** ouvrez **LumaSync TV** sur la TV, puis autorisez-la dans votre gestionnaire de root.
- **Sans root :** laissez le débogage USB activé. La première fois, la TV demande s'il faut autoriser le débogage : cette demande vient de LumaSync TV elle-même, qui se connecte à la TV sur laquelle elle tourne. Acceptez, et cochez la case pour toujours autoriser.

### 3. Associer votre pont

1. Choisissez **Connecter**. Si vous avez plusieurs ponts, prenez le vôtre dans la liste.
2. Appuyez sur le bouton rond du pont dans la minute. La lumière autour de l'écran montre le temps restant.
3. Vérifiez l'espace de divertissement affiché dans la barre, changez-le si besoin, puis choisissez **Commencer**.

La synchro démarre tout de suite, et redémarre à chaque ouverture de l'app. Vous pouvez désactiver cela dans les réglages, tout à droite de la barre.

> [!NOTE]
> Les clés de votre pont restent dans l'espace privé de l'app, sur la TV. Elles ne sont pas dans l'APK et ne sont jamais envoyées ailleurs.

### Compiler soi-même

Il faut macOS ou Linux (x86-64), avec JDK 17, Python 3, clang, `zip`, `curl` et le SDK Android 34 (build-tools 34.0.0). La compilation est testée sur macOS et Ubuntu 22.04. Sous Windows, WSL marche peut-être, mais ce n'est pas testé.

```sh
git clone https://github.com/Jeeesuuus/lumasync-hue-tcl-tv.git
cd lumasync-hue-tcl-tv
./build.sh                           # fabrique build/LumaSyncTV.apk
TV=TV_IP:5555 ./build.sh install     # fabrique et installe sur la TV
```

Votre version est signée avec votre propre clé. Si la version officielle est déjà installée, désinstallez-la d'abord.

## Comment ça marche

```mermaid
flowchart TB
    V["Vidéo"] --> P["Traitement de l’image par la TV"] --> S["Dalle"]
    V -. "lecture en avance, d’environ 0,1 à 0,2 s" .-> E
    S -. "lecture de l’écran, vraies couleurs" .-> E
    E["Moteur de couleurs"] -->|"DTLS, 60 envois/s"| B["Pont Hue"] --> L(("Lampes"))
```

1. **Deux lectures de la même image.** La lecture de l'écran montre ce que la dalle affiche vraiment. La lecture en avance voit la vidéo avant que la TV l'ait traitée. Le moteur apprend comment l'une devient l'autre, dans le temps et en couleur, et le vérifie à chaque image. Si la lecture en avance se trompe, elle est écartée aussitôt et les lampes suivent l'écran.
2. **Moniteur de pixels (root).** Le pilote d'affichage sait donner la couleur d'un pixel. L'app déplace ce pixel le long des bords, au rythme du balayage de l'écran, et lit plusieurs milliers de points par seconde.
3. **Service de capture (sans root).** L'app demande au service de capture de la TV de toutes petites images de 128 par 72 pixels, avec le compte de débogage de la TV.
4. **Lecture des bords.** Chaque lampe reçoit une bande le long du bord le plus proche : 15 % de la hauteur en haut ou en bas, 16 % de la largeur sur les côtés. Les bandes noires sont repérées et ignorées.
5. **Envoi.** Les couleurs vont au pont par l'API Hue Entertainment, en DTLS.

**À propos du DRM et du HDCP :** LumaSync TV ne contourne pas et ne retire pas la protection contre la copie. Elle lit seulement des points dispersés le long des bords, en fait une couleur moyenne par lampe, et n'enregistre rien.

### Organisation du projet

```text
├── build.sh                 Script de compilation, sans Gradle
├── java/app/lumasync/tv/
│   ├── HueEngine.java       Moteur de couleurs, place des lampes, auto-test
│   ├── HueNet.java          Association, API REST de Hue et envoi en DTLS
│   ├── SyncService.java     Tâches de lecture et d'envoi
│   ├── Capture.java         Parle au service de capture, sans root
│   ├── Adb.java             Petit client adb, sans root
│   └── MainActivity.java    Interface sur la TV
├── native/
│   ├── pixel.c              Lit les bords avec le moniteur de pixels, avec root
│   ├── capture.c            Lit les images du service de capture, sans root
│   ├── edges.h              Couleurs des bords et repérage des bandes noires
│   ├── test_edges.c         Teste edges.h
│   ├── test_pixel.c         Teste pixel.c face à un écran simulé
│   └── elf.py               Petit éditeur de liens, remplace le NDK
├── res/                     Images, icônes et textes de l'app, en anglais et en français
└── docs/                    Images et traductions de cette page
```

### Tests

```sh
# Couleurs des bords et bandes noires
clang -O2 -Wall native/test_edges.c -o /tmp/test_edges && /tmp/test_edges

# Lecteur de pixels, face à un écran simulé (une minute ou deux)
clang -O2 -w native/test_pixel.c -o /tmp/test_pixel -lm && /tmp/test_pixel

# Moteur de couleurs
javac -encoding UTF-8 -d /tmp/lumasync java/app/lumasync/tv/HueEngine.java
java -ea -cp /tmp/lumasync app.lumasync.tv.HueEngine

# Client adb, face à une TV simulée (après ./build.sh)
java -ea -cp build/classes app.lumasync.tv.Adb
```

Chaque test finit par une ligne qui dit `OK`. L'écran simulé est tiré au hasard, donc un contrôle peut rater par malchance : le test du lecteur de pixels recommence alors avec d'autres nombres, huit passages au plus en tout.

## Dépannage

Commencez par les journaux :

```sh
adb logcat -s LumaSync
```

| Message du journal | Ce qu'il veut dire |
|---|---|
| `pixel monitor, early read` | Le meilleur mode : la lecture en avance et celle de l'écran marchent toutes les deux |
| `pixel monitor` | Lecture de l'écran seulement : les lampes réagissent un peu plus tard |
| `capture service`, `capture service, early read` | Les deux mêmes modes, sans root |
| `nothing to read` | Aucune vidéo en cours, vidéo protégée sur une TV non rootée, ou app sans accès à l'image |
| `pixel monitor stopped` … `this TV has none` | Le moniteur de pixels ne marche pas sur cette TV. L'app passe au service de capture |
| `waiting: another app controls the lights` | Une Hue Sync Box ou une autre app utilise les lampes. LumaSync TV reprend la main dès qu'elle s'arrête |
| `reconnecting...` | Le pont est injoignable, ou il ferme encore la session précédente |
| `access removed`, `area deleted` | Le pont ne connaît plus LumaSync TV, ou l'espace a été supprimé dans l'app Hue. L'app dit quoi faire |

<details>
<summary><b>L'ordinateur n'arrive pas à se connecter à la TV</b></summary>

Sur certaines TV, comme la 65Q7D Pro et la 65C8L, le débogage USB seul n'ouvre pas le port 5555. Activez le **débogage sans fil** dans les options pour les développeurs, lancez l'association d'un appareil, puis utilisez le code et les ports affichés sur la TV :

```sh
adb pair TV_IP:PAIRING_PORT
adb connect TV_IP:CONNECTION_PORT
adb tcpip 5555
adb connect TV_IP:5555
```

Sans root, LumaSync TV utilise aussi le port 5555. Si un redémarrage le ferme, recommencez.
</details>

<details>
<summary><b>Les lampes ne réagissent pas du tout</b></summary>

- Vérifiez que la TV est toujours rootée : un root temporaire se perd à chaque redémarrage. L'app le dit en haut de l'écran.
- Vérifiez que LumaSync TV est autorisée dans votre gestionnaire de root.
- Sans root, vérifiez que le débogage USB est activé, que vous avez accepté la demande de la TV (rouvrez LumaSync TV pour la revoir), et que la vidéo n'est pas protégée.
- Arrêtez toute autre app ou tout autre appareil qui se synchronise avec le pont : il n'accepte qu'une synchro à la fois.
</details>

<details>
<summary><b>L'app dit « Lampes déjà utilisées »</b></summary>

Une Hue Sync Box, ou l'app Hue Sync d'un ordinateur, pilote les mêmes lampes. Arrêtez-la : LumaSync TV prend le relais toute seule. En attendant, l'état de la synchro est **En attente**.
</details>

<details>
<summary><b>L'app dit « Télé non compatible »</b></summary>

Ni le moniteur de pixels ni le service de capture ne marchent sur cette TV. [Ouvrez un ticket](https://github.com/Jeeesuuus/lumasync-hue-tcl-tv/issues) avec son modèle, sa version de logiciel et les journaux.
</details>

<details>
<summary><b>La synchro ne revient pas toute seule</b></summary>

- Après un redémarrage de la TV, ouvrez LumaSync TV une fois : rien ne la lance quand la TV démarre. Si votre root est temporaire, rootez d'abord la TV de nouveau. La veille, c'est différent : la synchro revient quand vous rallumez la TV.
- Sans root, les TV TCL peuvent aussi empêcher Android de relancer une app qui a planté. Rouvrez-la, ou cherchez dans l'app de sécurité de TCL **Permission Shield**, puis **Auto Launch Permission**. Ce menu n'a pas été essayé sur la TV de test.
</details>

<details>
<summary><b>L'app ne trouve pas le pont</b></summary>

- Vérifiez que le pont est allumé et sur le même réseau que la TV.
- Choisissez **Saisir l'adresse** et tapez l'adresse du pont. Vous la trouverez dans l'app Hue, dans les réglages du pont.
</details>

<details>
<summary><b>Les lampes sont en avance ou en retard</b></summary>

L'app envoie les couleurs 75 ms avant que l'écran les montre, pour compenser le retard du pont et des lampes. Vous pouvez changer cette valeur pendant une vidéo, avec une TV rootée : un nombre plus grand si les lampes sont en retard, plus petit si elles sont en avance.

```sh
adb shell "su -c 'am startservice --user 0 -n app.lumasync.tv/.SyncService --ei lightLead 75'"
```

Le style compte aussi : **Jeu** est le plus rapide, **Confort** et **Détente** sont lents exprès.
</details>

## Limites connues

- Testée par une seule personne, sur un seul modèle de TV.
- L'app accepte le certificat du pont sans le vérifier. Utilisez-la sur un réseau de confiance.
- Quand une vidéo démarre à 24 ou 25 images par seconde, les lampes suivent l'écran pendant une demi-seconde au plus, avant que la lecture en avance prenne le relais.
- Après plusieurs vidéos fermées juste après leur ouverture, la TV de test affiche les vidéos légères (SDR, jusqu'en 1080p et 30 images par seconde) avec sa puce graphique. La lecture en avance n'y voit rien : les lampes suivent alors l'écran, 10 à 20 ms après lui, jusqu'au redémarrage de la TV.
- Des bandes gris foncé, au lieu de noires, laissent une faible lueur.
- Le Dolby Vision marche, mais ses couleurs n'ont pas été réglées.

## Contribuer

Les tickets et les propositions de code sont les bienvenus. Le plus utile en ce moment :

- **Des retours de compatibilité** sur d'autres modèles TCL : modèle, version du logiciel, méthode de root, et ce que disent les journaux
- **Des traductions** de l'interface : traduisez `res/values/strings.xml` dans `res/values-<language code>/strings.xml`, puis ajoutez la langue au menu des réglages dans `MainActivity.java`
- **Des retours sur les applis de streaming** absentes de [Compatibilité](#compatibilité)
- **Des retours sur les appareils HDMI** : consoles, lecteurs, box, ordinateurs, 120 Hz et VRR

Pour poser une question ou partager vos résultats, rejoignez le [serveur Discord](https://discord.gg/dEUrHhsntb).

Avant de publier des journaux ou des captures, retirez l'adresse de votre pont, vos clés et les noms de vos pièces.

## Auteur

Créée et maintenue par [@Jeeesuuus](https://github.com/Jeeesuuus).

## Remerciements

- [Philiphall6](https://github.com/Philiphall6), pour le root de TCL et le gestionnaire de root utilisés pendant les tests
- [HyperionCapture](https://github.com/PatrikTheDev/HyperionCapture), pour ses notes sur le service de capture de MediaTek, sur lesquelles repose le mode sans root
- [Clean Your TV](https://github.com/Gathin23/cleanyourtv), pour son inventaire des modèles TCL
- [Bouncy Castle](https://www.bouncycastle.org/), pour le DTLS. Il garde sa propre licence, voir [THIRD_PARTY_NOTICES.txt](../../THIRD_PARTY_NOTICES.txt).

## Licence

Publiée sous [licence MIT](../../LICENSE).

LumaSync TV est un projet indépendant. Il n'est ni affilié à Signify, Philips, TCL, MediaTek, Google, aux services de streaming ou aux auteurs des outils de root, ni approuvé par eux. « Philips Hue » et les autres noms de produits sont des marques de leurs propriétaires, citées ici seulement pour décrire la compatibilité.
