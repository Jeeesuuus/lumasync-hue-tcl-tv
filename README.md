# LumaSync TV

*Ambient light sync that runs entirely on a rooted TCL Android TV (tested only on the TCL 55C745): it reads the picture on screen and streams matching colors to Philips Hue lights, with no computer or HDMI box. Documentation and code comments are in French.*

LumaSync TV prolonge l'image de la télé avec tes lampes Hue. Tout tourne sur la télé : pas d'ordinateur, pas de boîtier HDMI.

- Chaque lampe reprend la couleur du bord de l'image qu'elle prolonge, d'après sa position dans l'app Hue.
- Environ 60 envois par seconde, en DTLS (API Hue Entertainment).
- L'image est lue avant la fin du traitement de la télé (environ 70 ms d'avance), pour compenser le fondu.
- Bandes noires détectées, réglages d'intensité et de luminosité, mode jeu.

## Ce qu'il faut

- Une **télé TCL rootée**, sous Android 14, à puce MediaTek. Voir le tableau ci-dessous.
- Un pont Hue et une **zone de divertissement** créée dans l'app Hue.
- Pour compiler : macOS, JDK 17, Android SDK 34 (build-tools 34.0.0), Python 3 et clang. Pas de Gradle ni de NDK.

### Télés compatibles

| Modèle | Système | Root | État |
|---|---|---|---|
| TCL 55C745 | Android 14, `V8-T653T01-LF1V643` | GhostLock + ReSukiSU | testé, fonctionne |
| Autres TCL | – | – | **pas testé** |

**Pour l'instant, le projet n'a été testé que sur ce modèle, avec ce root.** Sur une autre télé, vérifie d'abord que ces deux fichiers existent :

```sh
adb shell "su -c 'ls /vendor/bin/CaptureCmd.bin /sys/devices/platform/mtk-tvpqu/mtk_dbg_alg/alg_debug'"
```

### Rooter la télé

Ce projet ne contient pas de root. Il a été testé avec le travail de **Philiphall6** :

- [ghostlock-tcl-T653T01-ROOT](https://github.com/Philiphall6/ghostlock-tcl-T653T01-ROOT) : le root temporaire ;
- [ReSukiSU_AndroidTV_TCL](https://github.com/Philiphall6/ReSukiSU_AndroidTV_TCL) : l'app qui gère les accès root.

Ce dépôt annonce seulement la TCL C855 avec le système `V643`. La 55C745 testée ici a la même version du système. Lis bien ses consignes et ses avertissements avant de commencer. Le root disparaît à chaque redémarrage de la télé : il faut le refaire pour que la synchro remarche.

## Configuration

1. Appuie sur le bouton du pont, puis dans les 30 secondes :
   ```sh
   curl -k https://ADRESSE_DU_PONT/api -d '{"devicetype":"lumasync#tv","generateclientkey":true}'
   ```
   La réponse donne `username` et `clientkey`.
2. Trouve l'identifiant (`id`) de ta zone de divertissement :
   ```sh
   curl -k -H "hue-application-key: USERNAME" https://ADRESSE_DU_PONT/clip/v2/resource/entertainment_configuration
   ```
3. Copie `config.example.json` vers `config.json` et remplis les quatre valeurs.

> **Ne partage jamais l'APK que tu compiles, ni `config.json`.** Ils contiennent les clés de ton pont.

## Compiler et installer

```sh
./build.sh                          # crée build/LumaSyncTV.apk
TV=adresse_de_la_tele:5555 ./build.sh install
```

Ouvre l'app sur la télé et accepte l'accès root.

## Comment ça marche

| Source | Utilisée pour | Fichiers |
|---|---|---|
| Capture matérielle MediaTek, à la sortie écran et avant traitement | la plupart des vidéos et les menus | `native/capture.c`, `native/bords.h` |
| Compteur de couleurs du processeur d'image, une fenêtre par bord | les vidéos protégées, que la capture ne montre pas | `HueEngine.java` (`vise`, `mesure`) |

- Pour les vidéos protégées, l'app ne lit que des statistiques de couleur par zone, jamais l'image. Elle ne contourne aucune protection et n'enregistre rien.
- Pour la lecture en avance, l'app crée sur la télé une copie de l'outil de capture avec un test sauté (4 octets). Elle vérifie son empreinte : avec une autre version de l'outil, elle se passe d'avance. Aucun binaire du constructeur n'est fourni ici.

## Tests

```sh
clang -O2 -Wall -Wno-misleading-indentation native/test_bords.c -o /tmp/test_bords && /tmp/test_bords
javac -encoding UTF-8 -d /tmp/lumasync java/app/lumasync/tv/HueEngine.java && java -ea -cp /tmp/lumasync app.lumasync.tv.HueEngine
```

## Limites et risques

- Rooter une télé peut la faire planter, l'abîmer ou annuler sa garantie. Tu utilises ce projet à tes risques.
- La télé n'a que 3 circuits de capture. S'ils se bloquent, l'app passe sur le compteur ; redémarrer la télé les libère (le root sera à refaire).
- Le pont n'accepte qu'une synchro à la fois.
- L'app accepte le certificat du pont sans le vérifier : utilise-la sur un réseau de confiance.
- L'avance (`AVANCE`, 68 ms) a été mesurée sur la TCL 55C745 seulement.

## Licence

Code sous licence MIT (voir `LICENSE`). Deux icônes viennent de Material Icons (Google, Apache 2.0). BouncyCastle est téléchargé à la compilation et garde sa propre licence.

Projet indépendant, sans lien avec Signify, Philips, TCL, MediaTek ou les auteurs du root. « Philips Hue » est une marque de son propriétaire, citée seulement pour indiquer la compatibilité.
