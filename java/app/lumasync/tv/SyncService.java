package app.lumasync.tv;

import android.app.*;
import android.content.*;
import android.os.*;
import android.util.Log;
import java.io.*;
import org.bouncycastle.tls.DTLSTransport;

/** Service toujours actif : lit l'image (capture materielle, ou compteur PQ si elle est protegee ou vient du HDMI ; root) et streame les couleurs au pont en DTLS. */
public class SyncService extends Service {
    public static volatile SyncService INSTANCE;
    public static volatile String status = "arrêté";
    static final String TAG = "LumaSync";
    static void setStatus(String s){ if (!s.equals(status)) Log.i(TAG, s); status = s; }
    public static volatile boolean rootError;
    public static volatile double fps = 0;
    static final String NODE = "/sys/devices/platform/mtk-tvpqu/mtk_dbg_alg/alg_debug";
    static final String RUN  = "/data/local/tmp/lumasync.run";   // sentinelle : le balayage tourne tant qu'elle existe

    // intensite : Subtile, Moderee, Elevee, Extreme = couleurs plus vives et transitions plus rapides (TAU en s)
    static final double[] SATURATION = {1.2, 1.4, 1.6, 2.1}, TAU = {0.25, 0.15, 0.085, 0.05};
    static final double[] SAT_VUE = {0.9, 1.1, 1.3, 1.5}, TAU_VUE = {0.35, 0.2, 0.12, 0.07};   // image entiere : duree des fondus (90 % en ~2,6 x)
    // couleurs du paysage de gauche a droite, pour les lampes quand l'app est a l'ecran
    static final int[][] PAYSAGE = {{90,0,170},{150,0,170},{200,20,140},{220,50,90},{240,90,40},{250,140,30},{230,140,60},{60,140,150},{0,130,150}};

    private final HueEngine engine = new HueEngine();
    private volatile long derniereImage;                         // nanoTime de la derniere couleur lue
    private volatile boolean alive;
    private volatile java.lang.Process su;
    private final java.lang.Process[] captures = new java.lang.Process[2];       // ecran, avance
    private volatile String bords;                               // rectangles des lampes, pour libcapture.so
    private SharedPreferences prefs;
    private SharedPreferences.OnSharedPreferenceChangeListener prefListener;

    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (alive) return START_STICKY;
        INSTANCE = this; alive = true; setStatus("démarrage…");
        prefs = getSharedPreferences("hue", MODE_PRIVATE);
        applyPrefs();
        prefListener = (p, k) -> applyPrefs();
        prefs.registerOnSharedPreferenceChangeListener(prefListener);

        NotificationChannel ch = new NotificationChannel("sync", "LumaSync", NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        Notification n = new Notification.Builder(this, "sync")
                .setContentTitle("LumaSync TV").setContentText("Synchronisation active")
                .setSmallIcon(R.drawable.icon).build();
        startForeground(1, n);

        new Thread(() -> captureLoop(0), "capture").start();
        new Thread(() -> captureLoop(1), "avance").start();
        new Thread(this::sweepLoop, "sweep").start();
        new Thread(this::senderLoop, "sender").start();
        return START_STICKY;
    }

    private void applyPrefs() {
        int n = prefs.getInt("niveau", 2);
        engine.saturation = SATURATION[n];
        double jeu = prefs.getBoolean("jeu", false) ? 0.6 : 1;                         // mode jeu : plus nerveux
        engine.tau = TAU[n] * jeu; engine.tauVue = TAU_VUE[n] * jeu; engine.satVue = SAT_VUE[n];
        engine.gain       = prefs.getInt("luminosite", 100) / 100.0;
    }

    /** Lance une commande root breve et attend la fin. */
    private void exec(String cmd) {
        try { new ProcessBuilder("/system/bin/su", "-c", cmd).start().waitFor(); } catch (Exception e) {}
    }

    // --- image entiere 60/s : libcapture.so (native/capture.c) lit le tampon de l'outil de capture MediaTek ---
    private static final String OUTIL = "/vendor/bin/CaptureCmd.bin", COPIE = "/data/local/tmp/lumasync.cc";
    // L'outil refuse les lectures d'avant traitement quand la liste c2 est vide, meme si la video est connue de l'affichage : sa copie saute ce test (4 octets).
    // La somme de controle garantit le bon outil : apres une mise a jour de la TV, on se passe d'avance (code 9). Puis attente d'une video, jusqu'a la fermeture de stdin.
    private static final String AVANCE = "S='3071558834 102072'; C=" + COPIE + "; [ \"$(cksum < $C)\" = \"$S\" ] || { cp " + OUTIL + " $C; printf '\\257\\363\\000\\200' | dd of=$C bs=1 seek=69214 conv=notrunc; chmod 700 $C; } 2>/dev/null; "
            + "[ \"$(cksum < $C)\" = \"$S\" ] || exit 9; export LD_LIBRARY_PATH=/vendor/lib:/vendor/lib/hw; "
            + "while I=$(" + OUTIL + " -l </dev/null 2>/dev/null | grep -o 'streamUniqueId([0-9]*' | head -1 | grep -o '[0-9]*$'); [ -z \"$I\" ]; do read -t 2 x; [ $? -le 128 ] && exit; done; ";

    /** voie 0 : ce que l'ecran affiche. voie 1 : la meme video, lue ~70 ms plus tot (voir HueEngine.avance). */
    private void captureLoop(int voie) {
        // hors du cgroup de l'app : Android tue tout le groupe net, et la capture doit se fermer proprement (voir quitter() dans capture.c)
        String cmd = "setprop log.tag.CaptureCmd S; echo $$ > /sys/fs/cgroup/cgroup.procs; " + (voie == 1 ? AVANCE : "") + "exec " + getApplicationInfo().nativeLibraryDir + "/libcapture.so @R@ "
                + (voie == 1 ? COPIE + " -p 5 -s $I" : OUTIL + " -p 10")
                + " -m 1 -O 128,72 -f 4 -r 60 -t 100000 -d /dev/null/x 3>/dev/null";      // dossier impossible : rien n'est ecrit sur le disque
        while (alive) {
            String b = bords; long debut = System.nanoTime();
            if (b == null) { sleep(50); continue; }              // positions des lampes pas encore connues
            if (voie == 1) { if (engine.vueMorte()) { sleep(500); continue; } engine.avanceDepart(); }     // video protegee : rien a lire en avance
            java.lang.Process capture = null;
            try {
                captures[voie] = capture = new ProcessBuilder("/system/bin/su", "-c", cmd.replace("@R@", b)).redirectErrorStream(true).start();
                BufferedReader r = new BufferedReader(new InputStreamReader(capture.getInputStream()));
                String line;
                while (alive && b.equals(bords) && (voie == 0 || !engine.avanceFigee(System.nanoTime())) && (line = r.readLine()) != null)
                    if (voie == 1 ? engine.avance(line, System.nanoTime()) : engine.image(line, System.nanoTime())) rootError = false; else Log.w(TAG, "capture : " + line);
            } catch (Exception e) {
                if (alive) Log.w(TAG, "capture", e);
            }
            if (alive) Log.i(TAG, (voie == 1 ? "avance" : "capture") + " relancée après " + (System.nanoTime() - debut) / 1_000_000_000L + " s");
            if (capture != null) { try { capture.getOutputStream().close(); if (capture.waitFor(4, java.util.concurrent.TimeUnit.SECONDS) && capture.exitValue() == 9) { Log.w(TAG, "lecture en avance impossible sur cette TV"); return; } } catch (Exception e) {} capture.destroy(); }   // stdin ferme = arret
            if (alive) sleep(System.nanoTime() - debut < 5_000_000_000L ? 5000 : 100);             // echec immediat : ne pas insister en rafale
        }
    }

    // --- secours : lecture des zones via le compteur PQ (root) ---
    private void sweepLoop() {
        sleep(2500);                                             // laisse sa chance a la capture
        boolean direct = false, possible = true;                 // direct : journal du noyau vide (HDMI), lecture par Compteur
        while (alive) {
            int[][] fenetres = engine.fenetres();
            if (fenetres.length == 0 || !engine.compteurUtile(System.nanoTime())) { sleep(100); continue; }
            boolean seen = false;
            try {
                exec("echo 'PQ_SETYHSLWIN 0 V 0' > " + NODE + "; rm -f " + RUN);  // arrete tout balayage anterieur
                Thread.sleep(300);
                exec(": > " + RUN);                                              // (re)cree la sentinelle
                String nonce = "lumasync-" + System.nanoTime();
                su = new ProcessBuilder("/system/bin/su", "-c", direct ? compteur(nonce, fenetres) : engine.sweepScript(nonce, RUN)).redirectErrorStream(true).start();
                BufferedReader r = new BufferedReader(new InputStreamReader(su.getInputStream()));
                String line = null;
                while (alive && (line = r.readLine()) != null) {
                    if (!seen) { if (line.contains(nonce)) { seen = true; rootError = false; } continue; }
                    engine.feed(line, (z, rgb, t) -> { derniereImage = System.nanoTime(); engine.mesure(z, rgb, t, derniereImage); });
                    if (engine.fenetres() != fenetres || !engine.compteurUtile(System.nanoTime())) { direct = false; break; }   // a relancer, ou plus utile
                    if (!direct && possible && engine.journalVide()) { direct = true; Log.i(TAG, "journal vide : lecture par le service image"); break; }
                }
                if (direct && line == null) {                                        // Compteur s'est arrete seul
                    direct = false;
                    if (alive && su.waitFor(2, java.util.concurrent.TimeUnit.SECONDS) && su.exitValue() == 9) { possible = false; Log.w(TAG, "lecture HDMI impossible sur cette TV"); }
                }
                su.destroy();
            } catch (Exception e) {
                if (alive) Log.w(TAG, "sweep", e);
            }
            if (alive && !seen) rootError = true;    // su absent ou refuse : le repere n'est jamais arrive
            if (alive) sleep(800);   // jamais de relance en rafale
        }
        exec("rm -f " + RUN + "; echo 'PQ_SETYHSLWIN 0 V 0' > " + NODE);   // le balayage s'arrete, fenetre normale
        if (su != null) su.destroy();
    }

    private String compteur(String nonce, int[][] fenetres) {
        StringBuilder b = new StringBuilder("echo " + nonce + "; CLASSPATH=" + getPackageCodePath() + " exec app_process / app.lumasync.tv.Compteur");
        for (int[] f : fenetres) b.append(" '").append(f[0]).append(' ').append(f[1]).append(' ').append(f[2]).append(' ').append(f[3]).append('\'');
        return b.toString();
    }

    // --- envoi DTLS 60 Hz ---
    private void senderLoop() {
        while (alive) {
            HueNet net = HueNet.de(prefs);                               // pont et zone choisis dans l'app
            DTLSTransport dtls = null;
            try {
                net.loadChannels();
                net.start();
                dtls = net.connect();
                setStatus("connecté (" + net.channels.length + " canaux)");
                double[] x = engine.vise(net.posX, net.posZ); StringBuilder b = new StringBuilder();
                for (int i = 0; i < x.length; i++) for (int v : HueEngine.bord(net.posX[i], net.posZ[i])) b.append(String.format("%02x", v));
                bords = b.toString();
                long t = System.nanoTime(), avant = t; int frames = 0;
                while (alive && net.ent.equals(prefs.getString("ent", ""))) {
                    long now = System.nanoTime();
                    if (now - derniereImage > 1_000_000_000L) engine.fixe(MainActivity.visible ? PAYSAGE : null);   // aucune video : paysage dans l'app, sinon eteint
                    byte[] p = HueEngine.packet(net.ent, net.channels, engine.rendu(x, (now - avant) / 1e9, now));
                    avant = now;
                    dtls.send(p, 0, p.length);
                    frames++;
                    if (now - t > 1_000_000_000L) { fps = frames * 1e9 / (now - t); frames = 0; t = now; setStatus("synchro " + Math.round(fps) + " Hz, " + (engine.surImage(now) ? engine.enAvance(now) ? "image entière en avance" : "image entière" : "vidéo protégée ou absente"));
                        if (Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, "zones " + engine.etat()); }   // adb shell setprop log.tag.LumaSync DEBUG
                    sleep(16);
                }
            } catch (Exception e) {
                Log.w(TAG, "sender", e);
                setStatus("reconnexion..."); sleep(1000);
            } finally {
                try { if (dtls != null) dtls.close(); } catch (Exception e) {}
                net.stop();
                if (net.socket != null) net.socket.close();
            }
        }
    }

    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) {} }

    @Override public void onDestroy() {
        alive = false; INSTANCE = null; status = "arrêté"; fps = 0;
        if (prefs != null && prefListener != null) prefs.unregisterOnSharedPreferenceChangeListener(prefListener);
        if (su != null) su.destroy();
        for (java.lang.Process c : captures) if (c != null) c.destroy();
        super.onDestroy();
    }
    @Override public IBinder onBind(Intent i) { return null; }
}
