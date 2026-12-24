package app.lumasync.tv;

import java.util.*;

/**
 * Logique pure de la synchro.
 * Pas d'Android ici : testable seul sur le Mac (methode selftest).
 * Balaie l'image en N zones via le compteur de couleurs PQ, reconstruit une couleur
 * par zone, puis expose un profil horizontal continu lisse a 50 Hz.
 */
public class HueEngine {
    // Reglages (modifiables en direct depuis l'interface)
    public volatile double saturation = 1.6;   // >1 : couleurs plus vives
    public volatile double luminosite = 0.45;   // <1 : plus lumineux (1 = comme l'image)
    public volatile double sombre     = 0.25;   // sous ce niveau 0-1, les renforts s'effacent
    public volatile double tau        = 0.08;   // lissage en secondes : haut = plus doux mais plus en retard
    public volatile double satVue     = 1.3, tauVue = 0.05;    // memes reglages, pour la capture d'image entiere
    public volatile double gain       = 1;      // luminosite des lampes, 0..1
    public volatile int    zones      = 5;

    // --- fenetres du compteur : x0 x1 y0 y1 sur 32768 ---
    private volatile int[][] fenetres = {};
    /** Un compteur ne lit qu'une fenetre par image : une par bord utile (voir bord), sans doublon, dans l'ordre du tour de l'ecran (voisines correlees dans le filtre).
     *  Surfaces strictement decroissantes : le total de pixels d'une lecture dit de quelle fenetre elle vient. Rend la position 0..1 de chaque lampe dans cet ordre, pour rendu(). */
    public synchronized double[] vise(double[] px, double[] pz) {
        List<int[]> u = new ArrayList<>();
        for (int i = 0; i < px.length; i++) { int[] b = bord(px[i], pz[i]); if (index(u, b) < 0) u.add(b); }
        u.sort(Comparator.comparingDouble(b -> (2 * Math.PI - Math.atan2(b[0] + b[2] - 255, b[1] + b[3] - 255)) % (2 * Math.PI)));      // bas, gauche, haut, droite
        double[] x = new double[px.length]; for (int i = 0; i < x.length; i++) x[i] = u.size() < 2 ? 0 : index(u, bord(px[i], pz[i])) / (u.size() - 1.0);
        if (u.size() == 1) u.add(u.get(0));                    // rendu() interpole entre deux zones au moins
        int[][] f = new int[u.size()][];
        for (int i = 0; i < f.length; i++) {
            int[] b = u.get(i); boolean plat = b[2] - b[0] > b[3] - b[1];
            double l = (plat ? b[2] - b[0] : (b[3] - b[1]) * UTILE) / 255, prof = 0.04 * (1 - 0.02 * i) / l;      // ~11 % de l'ecran en profondeur
            double x0 = b[0] / 255.0, x1 = b[2] / 255.0, y0 = MARGE + UTILE * b[1] / 255, y1 = MARGE + UTILE * b[3] / 255;
            if (plat) { if (b[1] == 0) y1 = y0 + prof; else y0 = y1 - prof; } else if (b[0] == 0) x1 = x0 + prof; else x0 = x1 - prof;
            f[i] = new int[]{(int) Math.round(x0 * 32768), (int) Math.round(x1 * 32768), (int) Math.round(y0 * 32768), (int) Math.round(y1 * 32768)};
        }
        if (!Arrays.deepEquals(f, fenetres)) { fenetres = f; zones = f.length; totals.clear(); }
        return x;
    }
    // shortcut: le compteur ne voit pas les bandes noires, on saute donc toujours celles d'un film 2.39 ; a affiner si le haut d'une image pleine manque
    private static final double MARGE = 0.14, UTILE = 1 - 2 * MARGE;
    private static int index(List<int[]> u, int[] b) { for (int i = 0; i < u.size(); i++) if (Arrays.equals(u.get(i), b)) return i; return -1; }
    public int[][] fenetres() { return fenetres; }

    static int pgcd(int a, int b) { return b == 0 ? a : pgcd(b, a % b); }

    /** Le script shell (root) qui balaie les zones et ecrit les histogrammes dans /dev/kmsg.
     *  Tourne tant que le fichier sentinelle 'run' existe ; l'app le supprime pour l'arreter
     *  (fiable meme si le processus a ete detache). */
    public String sweepScript(String nonce, String run) {
        int[][] f = fenetres; int zones = f.length;
        StringBuilder z = new StringBuilder();
        int pas = (int) Math.round(zones * 0.382);            // zones lues en alternance : tout le tour est vu plus vite
        while (pgcd(pas, zones) != 1) pas++;
        for (int k = 0, i = 0; k < zones; k++, i = (i + pas) % zones) z.append(k > 0 ? " " : "").append('"').append(f[i][0]).append(' ').append(f[i][1]).append(' ').append(f[i][2]).append(' ').append(f[i][3]).append('"');
        return "N=/sys/devices/platform/mtk-tvpqu/mtk_dbg_alg/alg_debug\n"
             + "trap 'echo \"PQ_SETYHSLWIN 0 V 0\" > $N; kill $C 2>/dev/null' EXIT\n"
             + "trap exit INT TERM HUP PIPE\n"
             + "cat /dev/kmsg & C=$!\n"
             + "echo " + nonce + " > /dev/kmsg\n"
             + "while [ -e " + run + " ] && kill -0 $C; do for w in " + z + "; do\n"
             + "echo \"PQ_SETYHSLWIN 0 V 1 1 $w\" > $N\n"
             + "read -t 0.017 x; [ $? -le 128 ] && exit\n"   // stdin ferme = app morte : on s'arrete
             + "for r in HUE SAT LUMA; do echo \"GET${r}REPORT 0 V\" > $N; done\n"
             + "done; done 2>/dev/null";
    }

    // --- colorsys (identique a Python) ---
    static double[] rgbToHsv(double r, double g, double b) {
        double mx = Math.max(r, Math.max(g, b)), mn = Math.min(r, Math.min(g, b)), v = mx;
        if (mx == mn) return new double[]{0, 0, v};
        double s = (mx - mn) / mx, rc = (mx - r) / (mx - mn), gc = (mx - g) / (mx - mn), bc = (mx - b) / (mx - mn), h;
        if (r == mx) h = bc - gc; else if (g == mx) h = 2 + rc - bc; else h = 4 + gc - rc;
        h = (h / 6) % 1; if (h < 0) h += 1;
        return new double[]{h, s, v};
    }
    static double[] hsvToRgb(double h, double s, double v) {
        if (s == 0) return new double[]{v, v, v};
        int i = (int) (h * 6); double f = h * 6 - i; i = ((i % 6) + 6) % 6;
        double p = v * (1 - s), q = v * (1 - s * f), t = v * (1 - s * (1 - f));
        switch (i) {
            case 0: return new double[]{v, t, p};
            case 1: return new double[]{q, v, p};
            case 2: return new double[]{p, v, t};
            case 3: return new double[]{p, q, v};
            case 4: return new double[]{t, p, v};
            default: return new double[]{v, p, q};
        }
    }

    /** Couleur moyenne d'une zone : hue[25] (0=gris, 24 teintes), sat[32], luma 0-255. */
    public static int[] histColor(int[] hue, int[] sat, double luma) {
        int sumSat = 0; for (int x : sat) sumSat += x;
        if (luma <= 0 || sumSat == 0) return new int[]{0, 0, 0};
        int colored = 0; for (int k = 1; k < 25; k++) colored += hue[k];
        double s = 0;
        if (colored > 0) { double num = 0; for (int k = 0; k < sat.length; k++) num += (double) k * sat[k]; s = num / sumSat / 31; }
        double[] mix = {0, 0, 0};
        for (int k = 1; k < 25; k++) { double[] c = hsvToRgb((k - 0.5) / 24, 1, 1); for (int i = 0; i < 3; i++) mix[i] += hue[k] * c[i]; }
        double[] hsv = rgbToHsv(mix[0], mix[1], mix[2]);
        double[] rgb = hsvToRgb(hsv[0], s * Math.sqrt(hsv[1]), 1);   // racine : le melange ternit moins
        double gain = luma / (0.2126 * rgb[0] + 0.7152 * rgb[1] + 0.0722 * rgb[2]);
        int[] out = new int[3];
        for (int i = 0; i < 3; i++) out[i] = (int) Math.min(255, Math.round(rgb[i] * gain));
        return out;
    }

    /** Renfort vivacite/luminosite ; s'efface dans les zones presque noires (bruit). */
    public double[] boost(double r, double g, double b) {          // 0..1
        double[] hsv = rgbToHsv(r, g, b);
        double k = Math.min(1, (r + g + b) / 3 / sombre);
        return hsvToRgb(hsv[0], Math.min(1, hsv[1] * saturation * k), Math.pow(hsv[2], 1 - (1 - luminosite) * k) * gain);
    }

    // --- lecture du flux kmsg -> (zone, couleur) ---
    private final Deque<Integer> totals = new ArrayDeque<>();
    private int[] hue, sat, y;
    public interface ZoneSink { void color(int zone, int[] rgb, double t); }   // t = horloge noyau, en s

    private int vides;
    private volatile boolean hdmi;                      // mesures de Compteur : elles arrivent plus tard, le rendu compense (fondu plus court, legere anticipation)
    /** Le journal du noyau ne donne que des mesures vides (entree HDMI) : passer par Compteur. */
    public boolean journalVide() { return vides >= 60; }

    public void feed(String line, ZoneSink sink) {
        if (line.startsWith("C ")) {                                           // ligne de Compteur
            String[] m = line.split(" "); if (m.length != 60) return;
            int[] h = new int[25], s = new int[32]; double luma, t;
            try { t = Long.parseLong(m[1]) / 1e6; luma = Double.parseDouble(m[2]); for (int i = 0; i < 25; i++) h[i] = Integer.parseInt(m[3 + i]); for (int i = 0; i < 32; i++) s[i] = Integer.parseInt(m[28 + i]); }
            catch (NumberFormatException e) { return; }
            int n = 0; for (int v : h) n += v; vides = 0; hdmi = true;
            classe(n, h, s, luma, t, sink); return;
        }
        int b = line.indexOf(';'); double t = 0;
        if (b >= 0) {                                                          // prefixe kmsg "p,seq,microsecondes,-;"
            String[] h = line.substring(0, b).split(",");
            try { t = Long.parseLong(h[2]) / 1e6; } catch (RuntimeException e) { return; }
            line = line.substring(b + 1);
        }
        String kind; int[] vals;
        if (line.contains("HueNonColor")) { hue = new int[25]; hue[0] = intAfter(line, "="); sat = new int[32]; y = new int[128]; fillLen = new int[]{1, 0, 0}; return; }
        else if (line.contains("HueHist")) { kind = "h"; vals = nums(line); }
        else if (line.contains("SatHist")) { kind = "s"; vals = nums(line); }
        else if (line.contains("YHist"))   { kind = "y"; vals = nums(line); }
        else return;
        if (hue == null) return;
        if (kind.equals("h")) { for (int v : vals) if (fillLen[0] < 25) hue[fillLen[0]++] = v; }
        else if (kind.equals("s")) { for (int v : vals) if (fillLen[1] < 32) sat[fillLen[1]++] = v; }
        else { for (int v : vals) if (fillLen[2] < 128) y[fillLen[2]++] = v; }
        if (!(kind.equals("y") && line.contains("[124"))) return;
        int sh = 0, ss = 0, sy = 0;
        for (int v : hue) sh += v; for (int v : sat) ss += v; for (int v : y) sy += v;
        int[] localHue = hue, localSat = sat, localY = y; hue = null;                 // mesure terminee
        vides = sh + ss + sy == 0 ? vides + 1 : 0;
        if (sh == 0 || sh != ss || sh != sy) return;                                  // a cheval sur 2 images
        hdmi = false;
        double luma = 0; for (int i = 0; i < 128; i++) luma += (2.0 * i + 1) * localY[i];
        classe(sh, localHue, localSat, luma / sh, t, sink);
    }
    /** Le nombre de pixels d'une mesure dit de quelle zone elle vient. */
    private void classe(int sh, int[] hue, int[] sat, double luma, double t, ZoneSink sink) {
        if (totals.size() >= 60) totals.removeFirst();
        totals.addLast(sh);
        List<Integer> top = topN(zones);
        int zone = top.indexOf(sh);
        if (top.size() == zones && zone >= 0) sink.color(zone, histColor(hue, sat, luma), t);
    }
    private int[] fillLen = new int[3];
    private List<Integer> topN(int n) {
        Map<Integer, Integer> c = new HashMap<>();
        for (int t : totals) c.merge(t, 1, Integer::sum);
        List<Integer> keys = new ArrayList<>(c.keySet());
        keys.sort((a, b) -> c.get(b) - c.get(a));             // par frequence
        if (keys.size() > n) keys = keys.subList(0, n);
        keys.sort(Collections.reverseOrder());                // total decroissant = gauche->droite
        return keys;
    }
    static int intAfter(String s, String sep) { return Integer.parseInt(s.substring(s.lastIndexOf(sep) + 1).trim()); }
    static int[] nums(String s) {
        String t = s.substring(s.indexOf('=') + 1).trim();
        String[] p = t.split("\\s*,\\s*"); int[] r = new int[p.length];
        for (int i = 0; i < p.length; i++) r[i] = Integer.parseInt(p[i].trim());
        return r;
    }

    // --- rendu fluide : une seule zone est lue par image, le reste est predit -------------------
    // Filtre de Kalman position + vitesse, une ligne par zone, zones voisines correlees. Il prolonge le
    // mouvement entre deux lectures (158 ms avec 9 zones) au lieu de sauter a chaque lecture. Deux grosses
    // surprises de suite = changement de plan : on oublie la vitesse et on rattrape vite.
    // Reglages choisis sur banc d'essai (saccades / 6, retard un peu plus court que l'ancien lissage).
    private static final double PORTEE = 0.3, ACCEL = 5, DERIVE = 0.05, BRUIT = 6e-4, MEMOIRE = 0.35, SURPRISE = 0.12;
    private double[][] pos = {}, vit, cov;              // pos/vit [zone][rgb], cov [2n][2n] (positions puis vitesses)
    private final double[][] s1 = new double[64][3], s2 = new double[64][3];
    private double tMesure, tCoupe = -9;                // horloge noyau
    private long recu;                                  // nanoTime de la derniere lecture
    private int surprises;

    private void taille(int n) {
        if (pos.length == n) return;
        pos = new double[n][3]; vit = new double[n][3]; cov = new double[2 * n][2 * n]; tMesure = 0;
    }
    private static double voisin(int i, int j, int n, double portee) { return Math.exp(-Math.abs(i - j) / (n * portee)); }
    private static double borne(double v) { return Math.max(0, Math.min(1, v)); }

    /** Nouvelle lecture d'une zone : rgb 0-255, t en secondes (horloge noyau). */
    public synchronized void mesure(int m, int[] rgb, double t, long nano) {
        int n = zones, N = 2 * n; if (m >= n) return;
        taille(n); surveille(m, rgb, nano);
        double dt = tMesure == 0 ? 0.02 : Math.max(0.001, Math.min(1, t - tMesure)), oubli = Math.exp(-dt / MEMOIRE);
        tMesure = t; recu = nano;
        // prediction
        for (int i = 0; i < n; i++) for (int k = 0; k < 3; k++) { pos[i][k] = borne(pos[i][k] + vit[i][k] * dt); vit[i][k] *= oubli; }
        for (int i = 0; i < n; i++) for (int j = 0; j < N; j++) { cov[i][j] += dt * cov[n + i][j]; cov[n + i][j] *= oubli; }
        for (int i = 0; i < N; i++) for (int j = 0; j < n; j++) { cov[i][j] += dt * cov[i][n + j]; cov[i][n + j] *= oubli; }
        for (int i = 0; i < n; i++) for (int j = 0; j < n; j++) {
            double c = voisin(i, j, n, PORTEE); cov[i][j] += DERIVE * dt * c; cov[n + i][n + j] += ACCEL * dt * c;
        }
        // changement de plan ?
        double e = 0; for (int k = 0; k < 3; k++) e = Math.max(e, Math.abs(rgb[k] / 255.0 - pos[m][k]));
        surprises = e > SURPRISE ? surprises + 1 : 0;
        if (surprises == 2 && t - tCoupe > 0.3) {
            tCoupe = t; cov = new double[N][N];
            for (int i = 0; i < n; i++) { Arrays.fill(vit[i], 0); cov[n + i][n + i] = 0.01; for (int j = 0; j < n; j++) cov[i][j] = voisin(i, j, n, 0.6); }
        }
        // correction : la zone lue, et ses voisines en proportion
        double[] ligne = cov[m].clone(), g = new double[N];
        for (int i = 0; i < N; i++) g[i] = cov[i][m] / (cov[m][m] + BRUIT);
        for (int k = 0; k < 3; k++) {
            double d = rgb[k] / 255.0 - pos[m][k];
            for (int i = 0; i < n; i++) { pos[i][k] = borne(pos[i][k] + g[i] * d); vit[i][k] += g[n + i] * d; }
        }
        for (int i = 0; i < N; i++) for (int j = 0; j < N; j++) cov[i][j] -= g[i] * ligne[j];
    }

    /** Pas de video : couleurs fixes (0-255), sans mouvement ; la prochaine lecture sera prise telle quelle. */
    public synchronized void fixe(int[][] rgb) {
        int n = zones; taille(n);
        for (int i = 0; i < n; i++) for (int k = 0; k < 3; k++) { pos[i][k] = rgb == null ? 0 : rgb[i * (rgb.length - 1) / (n - 1)][k] / 255.0; vit[i][k] = 0; }
    }

    // --- quel bord de l'image pour quelle lampe ---
    private static final double ECRAN = 0.4;             // l'app Hue dessine la TV de -0.4 a +0.4, en x comme en z
    static double surEcran(double v) { return Math.max(-1, Math.min(1, v / ECRAN)); }
    /** Morceau de bord que la lampe prolonge : x0,y0,x1,y1 sur 255 (y vers le bas). Au-dessus = bord haut ; juste sous l'ecran = bord bas ; a cote, meme posee bas = bord gauche/droit.
     *  Ruban Hue : 7 points, dont 2 pile dans les coins du haut. Ils sont sur le bord haut -> 2 a gauche, 3 en haut, 2 a droite. */
    static int[] bord(double x, double z) {
        boolean ruban = Math.abs(Math.abs(x) - ECRAN) < 0.01, plat = z > Math.abs(x) - 0.01 || z < -ECRAN - 0.01 && Math.abs(x) < ECRAN - 0.01;
        double lon = plat ? 1 / 3.0 : 0.5, prof = plat ? 0.18 : 0.10;     // meme epaisseur a l'ecran dans les deux cas (16:9)
        double c = plat ? (surEcran(x) + 1) / 2 : z < -0.2 ? 0.75 : ruban || z > 0.2 ? 0.25 : 0.5;    // cotes : moitie basse, haute, ou milieu
        double a = Math.max(0, Math.min(1 - lon, c - lon / 2)), p = (plat ? z > 0 : x < 0) ? 0 : 1 - prof;
        double[] r = plat ? new double[]{a, p, a + lon, p + prof} : new double[]{p, a, p + prof, a + lon};
        int[] o = new int[4]; for (int i = 0; i < 4; i++) o[i] = (int) Math.round(r[i] * 255);
        return o;
    }

    // --- image entiere (capture materielle, 60/s) : source normale ; le compteur ne sert que si elle est noire (video protegee) ---
    private static final double NOIR = 0.02;
    private double[][] vue; private long vueNano, vueChange, vueNoire;                 // vueNoire = derniere image noire depuis assez longtemps
    private long noireDepuis;
    // Video protegee (Netflix) : la capture ne donne pas toujours du noir, elle peut rester sur une vieille image. Morte = figee alors que le compteur voit l'ecran changer.
    private boolean morte; private double[][] repere; private int ecarts;
    private boolean vueFigee(long nano) { return nano - vueChange > 1_000_000_000L; }
    private void surveille(int m, int[] rgb, long nano) {
        if (vue == null || morte || !vueFigee(nano)) return;
        if (repere == null || repere.length != zones) { repere = new double[zones][]; ecarts = 0; }
        if (repere[m] == null) { repere[m] = new double[]{rgb[0], rgb[1], rgb[2]}; return; }
        double e = 0; for (int k = 0; k < 3; k++) e = Math.max(e, Math.abs(rgb[k] - repere[m][k]));
        if (e > 20 && ++ecarts >= 3) morte = true;
    }

    /** Une ligne "RRGGBB..." par image, une couleur par lampe. Faux si ce n'en est pas une. */
    public synchronized boolean image(String hexa, long nano) {
        double[][] v = lire(hexa); if (v == null) return false;
        double max = 0; for (double[] c : v) for (double x : c) max = Math.max(max, x);
        if (!Arrays.deepEquals(v, vue)) { if (nano - vueChange < 500_000_000L) morte = false; vueChange = nano; repere = null; }
        corrige(v, nano); vue = v; vueNano = nano;
        if (max > NOIR) noireDepuis = 0; else if (noireDepuis == 0) noireDepuis = nano;
        if (noireDepuis != 0 && nano - noireDepuis > 500_000_000L) vueNoire = nano;
        return true;
    }
    private static double[][] lire(String hexa) {
        int n = hexa.length() / 6; if (n < 1 || hexa.length() % 6 != 0) return null;
        double[][] v = new double[n][3];
        try { for (int i = 0; i < 3 * n; i++) v[i / 3][i % 3] = Integer.parseInt(hexa.substring(2 * i, 2 * i + 2), 16) / 255.0; }
        catch (NumberFormatException e) { return null; }
        return v;
    }

    // --- avance : la meme image, lue avant le traitement de la TV. Elle dit quand et vers quoi la couleur change ; la lecture ecran en corrige la teinte ---
    private static final long AVANCE = 68_000_000L;       // shortcut: mesuree sur YouTube HDR 24 i/s, a remesurer si un mode d'image change le delai de la TV
    private final double[][][] amont = new double[64][][]; private final long[] amontNano = new long[64];
    private int amontN; private long amontChange, ecartNano; private double[][] ecart, vueAlors;       // vueAlors = ecran au dernier changement de l'amont

    /** Une ligne "RRGGBB..." de la lecture en avance. */
    public synchronized boolean avance(String hexa, long nano) {
        double[][] v = lire(hexa); if (v == null) return false;
        if (amontN == 0 || !Arrays.deepEquals(v, amont[(amontN - 1) & 63])) { amontChange = nano; vueAlors = vue; }
        amont[amontN & 63] = v; amontNano[amontN++ & 63] = nano;
        return true;
    }
    /** Suit l'ecart de teinte entre l'ecran et l'image en avance qui lui correspond. */
    private void corrige(double[][] v, long nano) {
        int i = amontN - 1; while (i >= 0 && i > amontN - 64 && nano - amontNano[i & 63] < AVANCE) i--;
        if (i < 0 || amont[i & 63].length != v.length || nano - amontNano[i & 63] > 500_000_000L) { ecart = null; return; }
        double a = ecart == null ? 1 : 1 - Math.exp(-(nano - ecartNano) / 0.15e9); ecartNano = nano;
        if (ecart == null) ecart = new double[v.length][3];
        for (int c = 0; c < v.length; c++) for (int k = 0; k < 3; k++) ecart[c][k] += (v[c][k] - amont[i & 63][c][k] - ecart[c][k]) * a;
    }
    /** L'ecran a nettement change depuis le dernier changement de l'amont. Un bord immobile, au bruit pres, n'en est pas un. */
    private boolean diverge() {
        if (vue == null || vueAlors == null || vue.length != vueAlors.length) return false;
        for (int c = 0; c < vue.length; c++) for (int k = 0; k < 3; k++) if (Math.abs(vue[c][k] - vueAlors[c][k]) > 0.06) return true;
        return false;
    }
    public synchronized boolean enAvance(long nano) { return ecart != null && (nano - amontChange < 300_000_000L || !diverge()); }   // sinon figee ou absente (menu, pause) : lecture ecran seule
    /** Nouvelle lecture en avance : oublie l'ancienne, sinon elle passerait pour figee avant sa premiere image. */
    public synchronized void avanceDepart() { amontN = 0; ecart = null; }
    public synchronized boolean vueMorte() { return morte; }
    /** L'ecran bouge mais plus la lecture en avance : la TV a recree la video (reprise apres pause), il faut relancer la lecture. */
    public synchronized boolean avanceFigee(long nano) { return amontN > 0 && nano - amontChange > 1_000_000_000L && nano - vueChange < 200_000_000L && diverge(); }
    /** Couleurs a viser maintenant. */
    private double[][] cible(long nano) {
        if (!enAvance(nano)) return vue;
        double[][] d = amont[(amontN - 1) & 63], o = new double[d.length][3]; if (d.length != ecart.length) return vue;
        for (int c = 0; c < o.length; c++) for (int k = 0; k < 3; k++) o[c][k] = borne(d[c][k] + ecart[c][k]);
        return o;
    }
    private boolean vueFraiche(long nano) { return vue != null && nano - vueNano < 2_500_000_000L; }
    /** Faut-il faire tourner le compteur ? Oui sans capture, si elle est figee (pause ou video protegee : lui seul peut trancher), ou noire il y a moins de 10 s. */
    public synchronized boolean compteurUtile(long nano) { return !vueFraiche(nano) || morte || vueFigee(nano) || vueNoire != 0 && nano - vueNoire < 10_000_000_000L; }
    /** Vrai = on affiche la capture. Le compteur l'emporte s'il voit nettement plus de lumiere qu'elle (video protegee, sous-titres compris). */
    public synchronized boolean surImage(long nano) {
        if (!vueFraiche(nano)) return false;
        return nano - recu > 500_000_000L || !morte && clarte(pos) < 2 * clarte(vue) + 0.03;
    }
    private static double clarte(double[][] z) { double s = 0; for (double[] c : z) s += Math.max(c[0], Math.max(c[1], c[2])); return z.length == 0 ? 0 : s / z.length; }
    private double[] boostVue(double[] c) {
        double[] h = rgbToHsv(c[0], c[1], c[2]); double k = Math.min(1, h[2] / sombre);
        return hsvToRgb(h[0], Math.min(1, h[1] * satVue * Math.sqrt(k)), Math.pow(h[2], 1 - (1 - luminosite) * k) * gain);
    }
    /** Fondu qui part vite (tauVue / 4) et se pose en douceur (tauVue) : une coupe ne claque pas, sans retard au depart. */
    private double[][] renduImage(double dt, long nano) {
        double[][] vue = cible(nano); int n = vue.length; double[][] z = new double[n][], out = new double[n][3];
        for (int i = 0; i < n; i++) z[i] = boostVue(vue[i]);
        double vif = 1 - Math.exp(-dt * 4 / tauVue), doux = 1 - Math.exp(-dt / tauVue);
        for (int c = 0; c < n; c++) for (int k = 0; k < 3; k++) {
            s1[c][k] += (z[c][k] - s1[c][k]) * vif; s2[c][k] += (s1[c][k] - s2[c][k]) * doux; out[c][k] = s2[c][k];
        }
        return out;
    }

    /** Couleurs 0..1 des canaux, places en fraction x (0=gauche, 1=droite). dt = temps ecoule depuis le dernier envoi. */
    public synchronized double[][] rendu(double[] x, double dt, long nano) {
        if (surImage(nano) && vue.length == x.length) return renduImage(dt, nano);
        int n = zones; taille(n);
        double h = Math.max(0, Math.min(0.1, (nano - recu) / 1e9)) + (hdmi ? 0.03 : 0), tau = hdmi ? this.tau * 0.4 : this.tau;    // rejoue sur de vraies couleurs : retard 100 -> 67 ms
        double[][] z = new double[n][], out = new double[x.length][3];
        for (int i = 0; i < n; i++) z[i] = boost(borne(pos[i][0] + vit[i][0] * h), borne(pos[i][1] + vit[i][1] * h), borne(pos[i][2] + vit[i][2] * h));
        double vif = 1 - Math.exp(-dt * 4 / tau), doux = 1 - Math.exp(-dt / tau);           // meme fondu que renduImage
        for (int c = 0; c < x.length; c++) {
            int i = Math.min(n - 2, (int) (x[c] * (n - 1))); double f = x[c] * (n - 1) - i;
            for (int k = 0; k < 3; k++) {
                s1[c][k] += (z[i][k] * (1 - f) + z[i + 1][k] * f - s1[c][k]) * vif;
                s2[c][k] += (s1[c][k] - s2[c][k]) * doux;
                out[c][k] = s2[c][k];
            }
        }
        return out;
    }
    public synchronized String etat() {
        StringBuilder b = new StringBuilder();
        for (double[] p : surImage(System.nanoTime()) ? cible(System.nanoTime()) : pos) b.append(String.format(Locale.ROOT, "%.0f,%.0f,%.0f ", p[0] * 255, p[1] * 255, p[2] * 255));
        return b.toString();
    }

    /** Paquet HueStream v2. chans = ids, rgb = couleurs 0..1, envoyees sur 16 bits. */
    public static byte[] packet(String entId, int[] chans, double[][] rgb) {
        byte[] head = entId.getBytes();
        byte[] p = new byte[16 + head.length + chans.length * 7];
        System.arraycopy("HueStream".getBytes(), 0, p, 0, 9);
        p[9] = 2;                                   // version
        System.arraycopy(head, 0, p, 16, head.length);
        int o = 16 + head.length;
        for (int i = 0; i < chans.length; i++) {
            p[o++] = (byte) chans[i];
            for (int k = 0; k < 3; k++) { int v = (int) Math.round(rgb[i][k] * 65535); p[o++] = (byte) (v >> 8); p[o++] = (byte) (v & 0xff); }
        }
        return p;
    }

    // --- auto-test (Mac) ---
    public static void main(String[] a) {
        // mire : gris pur -> gris ; une teinte pure concentree reste vive
        int[] gris = new int[25]; gris[0] = 1000; int[] satBas = new int[32]; satBas[0] = 1000;
        int[] c = histColor(gris, satBas, 152);
        assert Math.abs(c[0] - c[1]) <= 2 && Math.abs(c[1] - c[2]) <= 2 && Math.abs(c[0] - 152) <= 6 : Arrays.toString(c);

        HueEngine e = new HueEngine();
        assert Arrays.equals(e.boost(0, 0, 0), new double[3]);                       // noir reste noir
        double[] gr = e.boost(.35, .35, .35); assert gr[0] == gr[1] && gr[1] == gr[2];     // gris reste neutre
        double plein = e.boost(.8, .3, .15)[0]; e.gain = 0.5;                        // luminosite 50 % : moitie moins
        assert Math.abs(e.boost(.8, .3, .15)[0] - plein / 2) < 1e-9; e.gain = 1;
        double[] sombre = e.boost(.18, .043, .12);                                   // zone presque noire : pas de magenta vif
        assert sombre[0] < .32 && sombre[1] > .06 : Arrays.toString(sombre);

        // fluidite : fondu lineaire sur 9 zones lues une par une -> aucun palier ; puis coupe -> rattrapee vite
        HueEngine q = new HueEngine(); q.zones = 9; q.tau = .05; double[] xs = {0, .5, 1}; double prec = 0, saut = 0, moyen = 0; int nb = 0, coupe = -1, lu = 0;
        for (int i = 0; i < 150; i++) {
            double now = 1 + i * .02;
            while (1 + lu * .0176 <= now) { double tl = 1 + lu * .0176; int v = (int) (tl < 3 ? 40 + 70 * (tl - 1) : 20); q.mesure(lu * 4 % 9, new int[]{v, v, v}, tl, (long) (tl * 1e9)); lu++; }
            double o = q.rendu(xs, .02, (long) (now * 1e9))[1][1];
            if (now > 1.6 && now < 2.95) { saut = Math.max(saut, Math.abs(o - prec)); moyen += o - prec; nb++; }
            if (now > 3 && coupe < 0 && o < .25) coupe = (int) Math.round((now - 3) * 1000);
            prec = o;
        }
        assert saut < 2 * moyen / nb : "palier " + saut + " pour " + moyen / nb;
        assert coupe > 0 && coupe <= 200 : "coupe " + coupe + " ms";

        // bords : ruban autour de la TV + barres sur les cotes
        assert Arrays.equals(bord(-.4, -.4), new int[]{0, 128, 26, 255}) : Arrays.toString(bord(-.4, -.4));   // ruban gauche, bas
        assert Arrays.equals(bord(-.4, 0), new int[]{0, 0, 26, 128}) : Arrays.toString(bord(-.4, 0));         // ruban gauche, haut
        assert Arrays.equals(bord(-.4, .4), new int[]{0, 0, 85, 46}) : Arrays.toString(bord(-.4, .4));        // ruban haut, a gauche
        assert Arrays.equals(bord(.4, .4), new int[]{170, 0, 255, 46}) : Arrays.toString(bord(.4, .4));       // ruban haut, a droite
        assert Arrays.equals(bord(.75, 0), new int[]{230, 64, 255, 191}) : Arrays.toString(bord(.75, 0));     // lampe posee a droite, a mi-hauteur
        assert Arrays.equals(bord(0, .4), new int[]{85, 0, 170, 46}) : Arrays.toString(bord(0, .4));         // haut, centre
        assert Arrays.equals(bord(-.5, -.8), bord(-.4, -.4)) && Arrays.equals(bord(.5, -.8), bord(.4, -.4)); // barres : comme le bas du ruban
        assert Arrays.equals(bord(0, -.8), new int[]{85, 209, 170, 255}) : Arrays.toString(bord(0, -.8));       // sous l'ecran -> bas

        // image entiere : une coupe est un fondu (ni claquement, ni trainee), repli sur le compteur si l'image est noire
        HueEngine v = new HueEngine(); v.zones = 3; v.tauVue = .1; double[] x3 = {0, .5, 1}; long T = 1_000_000_000L, ms = 1_000_000L;
        assert !v.image("texte", T) && !v.image("12345", T) && !v.surImage(T) && v.compteurUtile(T);
        for (int i = 0; i < 60; i++) { v.image("ff0000" + "00ff00" + "0000ff", T + i * 16 * ms); v.rendu(x3, .016, T + i * 16 * ms); }
        T += 960 * ms; assert v.surImage(T) && !v.compteurUtile(T);
        double bleu = 0, pasMax = 0; int moitie = 0, fin = 0;
        for (int i = 1; i < 40; i++) {
            T += 16 * ms; v.image("0000ff" + "0000ff" + "ff0000", T); double b = v.rendu(x3, .016, T)[0][2];
            pasMax = Math.max(pasMax, b - bleu); bleu = b;
            if (moitie == 0 && b > .5) moitie = i * 16; if (fin == 0 && b > .9) fin = i * 16;
        }
        assert pasMax < .15 && moitie <= 112 && fin >= 200 && fin <= 300 : "pas " + pasMax + ", moitie " + moitie + " ms, fin " + fin + " ms";
        System.out.println("fondu Intense : moitie " + moitie + " ms, 90 % " + fin + " ms, plus grand pas " + Math.round(pasMax * 100) + " %");
        // image figee : en pause on la garde, mais si le compteur voit l'ecran changer elle est morte, jusqu'a ce qu'elle rebouge pour de bon
        HueEngine f0 = new HueEngine(); f0.zones = 3; f0.image("808080808080808080", T); assert !f0.compteurUtile(T);
        for (int i = 0; i < 90; i++) { T += 17 * ms; f0.image("808080808080808080", T); if (i > 60) f0.mesure(i % 3, new int[]{128, 128, 128}, 20 + i * .0176, T); }
        assert f0.compteurUtile(T) && f0.surImage(T);
        for (int i = 0; i < 12; i++) { T += 17 * ms; f0.image("808080808080808080", T); f0.mesure(i % 3, new int[]{30, 60, 160}, 22 + i * .0176, T); }
        assert !f0.surImage(T) && f0.compteurUtile(T);
        T += 900 * ms; f0.image("707070707070707070", T); f0.mesure(0, new int[]{30, 60, 160}, 23, T); assert !f0.surImage(T);       // relance : une seule image, encore vieille
        T += 17 * ms; f0.image("717070707070707070", T); assert f0.surImage(T) && !f0.compteurUtile(T);
        // lecture en avance : une coupe part avant l'ecran, la teinte finale est celle de l'ecran, et un amont fige ne gene pas
        HueEngine w = new HueEngine(); w.tauVue = .07; w.satVue = 1; double[] x1 = {0}; double[][] o = null; int vers = 0;
        for (int i = 0; i < 200; i++) {                                                         // amont : 40 -> a0 a l'image 100 ; ecran : 64 -> c4, 4 images plus tard
            T += 16 * ms; w.avance(i < 100 ? "404040" : "a0a0a0", T); if (i % 7 == 0) w.avance(i < 100 ? "414040" : "a1a0a0", T);
            w.image(i < 104 ? "646464" : "c4c4c4", T); o = w.rendu(x1, .016, T); if (vers == 0 && i >= 100 && o[0][1] > .6) vers = i;
        }
        assert w.enAvance(T) && vers > 0 && vers <= 104 : "coupe suivie a l'image " + vers;
        HueEngine seul = new HueEngine(); seul.tauVue = .07; seul.satVue = 1; double[][] ref = null;
        for (int i = 0; i < 100; i++) { seul.image("c4c4c4", T); ref = seul.rendu(x1, .016, T); }
        assert Math.abs(o[0][1] - ref[0][1]) < .01 : o[0][1] + " au lieu de " + ref[0][1];
        for (int i = 0; i < 100; i++) { T += 16 * ms; w.avance("a0a0a0", T); w.image("202020", T); o = w.rendu(x1, .016, T); seul.image("202020", T); ref = seul.rendu(x1, .016, T); }
        assert !w.enAvance(T) && Math.abs(o[0][1] - ref[0][1]) < .01 && !w.avance("x", T);
        assert !w.avanceFigee(T); w.image("404040", T); assert w.avanceFigee(T); w.avance("a1a0a0", T); assert !w.avanceFigee(T);     // tout est fige = pause, rien a relancer
        for (int i = 0; i < 30; i++) { T += 50 * ms; w.avance("a1a0a0", T); w.image("424140", T); } assert !w.avanceFigee(T) && w.enAvance(T);                                 // bord immobile, simple bruit
        w.image("606060", T); assert w.avanceFigee(T); w.avanceDepart(); assert !w.avanceFigee(T) && !w.enAvance(T);     // relance : on lui laisse le temps de demarrer
        w.image("808080", T); w.rendu(x1, .016, T); T += 1500 * ms; w.image("a0a0a0", T); assert !w.avanceFigee(T);
        for (int i = 0; i < 60; i++) { T += 16 * ms; v.image("000000000000000000", T); }
        assert v.compteurUtile(T);
        for (int i = 0; i < 9; i++) v.mesure(i % 3, new int[]{0, 200, 0}, 10 + i * .0176, T);
        assert !v.surImage(T) && v.rendu(x3, .5, T)[1][1] > .8;                                 // video protegee
        v.image("00aa00" + "00aa00" + "00aa00", T); assert v.surImage(T);                       // l'image revient

        // fenetres du compteur : 9 lampes -> 7 bords, les barres comme le bas du ruban, surfaces decroissantes, hors bandes noires
        HueEngine fe = new HueEngine(); double[] lx = {-.4, -.4, -.4, 0, .4, .4, .4, .5, -.5}, lz = {-.4, 0, .4, .4, .4, 0, -.4, -.8, -.8}, rang = fe.vise(lx, lz);
        assert fe.zones == 7 && rang[0] == 0 && rang[8] == 0 && rang[6] == 1 && rang[7] == 1 && Math.abs(rang[3] - .5) < 1e-9 : Arrays.toString(rang);
        long aire = Long.MAX_VALUE;
        for (int[] g : fe.fenetres()) { long A = (long) (g[1] - g[0]) * (g[3] - g[2]); assert A < aire && g[0] >= 0 && g[1] <= 32768 && g[2] > 4500 && g[3] < 28200 : Arrays.toString(g); aire = A; }
        assert fe.fenetres()[0][2] == 16448 || fe.fenetres()[0][2] >= 16300 && fe.fenetres()[1][3] <= 16500 : Arrays.deepToString(fe.fenetres());       // bas et haut du cote gauche
        assert fe.vise(new double[]{0}, new double[]{.4}).length == 1 && fe.zones == 2;                 // une seule lampe : pas de division par zero

        // paquet : en-tete + 1 canal sur 16 bits
        byte[] pk = packet("x".repeat(36), new int[]{3}, new double[][]{{1, 0, 0}});
        assert pk.length == 16 + 36 + 7 && pk[9] == 2 && (pk[52] & 0xff) == 3 && (pk[53] & 0xff) == 255 && (pk[54] & 0xff) == 255;

        // flux kmsg simule : une mesure complete d'une zone connue
        HueEngine f = new HueEngine(); f.zones = 1;
        final int[][] got = {null};
        String[] L = {
            "6,1,1,-;[HueNonColor] = 0",
            "6,2,1,-;[HueHist][0 - 3] = 0, 500, 0, 0", "6,3,1,-;[HueHist][4 - 7] = 0, 0, 0, 0",
            "6,4,1,-;[HueHist][8 - 11] = 0, 0, 0, 0", "6,5,1,-;[HueHist][12 - 15] = 0, 0, 0, 0",
            "6,6,1,-;[HueHist][16 - 19] = 0, 0, 0, 0", "6,7,1,-;[HueHist][20 - 23] = 0, 0, 0, 0",
            "6,8,1,-;[HueHist][24 - 27] = 0, 0, 0, 0", "6,9,1,-;[HueHist][28 - 31] = 0, 0, 0, 0",
        };
        StringBuilder sat = new StringBuilder();
        List<String> all = new ArrayList<>(Arrays.asList(L));
        for (int i = 0; i < 32; i += 4) all.add("6,1,1,-;[SatHist][" + i + " - " + (i + 3) + "] = " + (i == 28 ? "500, 0, 0, 0" : "0, 0, 0, 0"));
        for (int i = 0; i < 128; i += 4) all.add("6,1,1,-;[YHist][" + i + " - " + (i + 3) + "] = " + (i == 124 ? "0, 0, 0, 500" : "0, 0, 0, 0"));
        for (String ln : all) f.feed(ln, (z, rgb, t) -> got[0] = rgb);
        assert got[0] != null : "aucune couleur";   // teinte bin 1 = rouge-orange : R >= V >= B
        assert got[0][0] >= got[0][1] && got[0][1] >= got[0][2] : Arrays.toString(got[0]);
        // entree HDMI : journal vide -> Compteur, dont les lignes donnent les memes couleurs
        HueEngine hd = new HueEngine(); hd.zones = 2; int[][] zc = new int[2][];
        for (int i = 0; i < 60; i++) { assert !hd.journalVide(); for (String ln : all) hd.feed(ln.replace("500", "0"), (z, rgb, t) -> { assert false; }); }
        assert hd.journalVide();
        String t24 = " 0".repeat(23), s31 = " 0".repeat(31);
        for (int i = 0; i < 4; i++) hd.feed("C " + i + (i % 2 == 0 ? " 40 0 900" + t24 + s31 + " 900" : " 80 700 0" + t24 + " 700" + s31), (z, rgb, t) -> zc[z] = rgb);
        assert hd.hdmi && !hd.journalVide() && zc[0][0] > zc[0][2] && zc[1][0] == 80 && zc[1][2] == 80 : Arrays.deepToString(zc);
        for (String ln : all) hd.feed(ln, (z, rgb, t) -> {}); assert !hd.hdmi;                      // retour a une app de la TV : reglages d'origine
        hd.feed("C 5 40 1 2", (z, rgb, t) -> { assert false; }); hd.feed("C 5 x" + " 1".repeat(57), (z, rgb, t) -> { assert false; });
        System.out.println("auto-test OK : gris=" + Arrays.toString(c) + " sombre=" + Arrays.toString(sombre) + " zone=" + Arrays.toString(got[0]) + " coupe=" + coupe + " ms");
    }
}
