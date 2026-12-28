package app.lumasync.tv;

import android.app.*;
import android.content.*;
import android.os.*;
import android.util.Log;
import java.io.*;
import java.util.concurrent.atomic.AtomicBoolean;
import org.bouncycastle.tls.DTLSTransport;

/** Always-on service: reads the picture (with root, the pixel monitor, everything included; without root, the hardware capture through the adb account, except protected video) and streams the colors to the bridge over DTLS. It only reads: nothing is written to the TV's drivers. */
public class SyncService extends Service {
    public static volatile SyncService INSTANCE;
    public static volatile String status = "stopped";
    static final String TAG = "LumaSync";
    static void setStatus(String s){ if (!s.equals(status)) Log.i(TAG, s); status = s; }
    public static volatile boolean rootError;
    static volatile boolean noMonitor, unreadable;             // root granted, but no pixel monitor; neither monitor nor capture: this TV will not do
    static volatile boolean noRoot;                           // su missing, or refused on the last try: the screen says so as long as it is true, even when paused
    public static volatile double fps = 0;
    static final int STYLE = 4;                                  // "Game": the only style that is both fast and without a glow in the dark
    // colors of the landscape from left to right, for the lights while the app is on screen
    static final int[][] LANDSCAPE = {{90,0,170},{150,0,170},{200,20,140},{220,50,90},{240,90,40},{250,140,30},{230,140,60},{60,140,150},{0,130,150}};

    private final HueEngine engine = new HueEngine();
    private volatile long lastImage;                         // nanoTime of the last color read
    private static final String KNOWN_FORMATS = "1920,1080,0,3275,1 1920,1080,0,12796,1 3840,2160,0,6396,1 3840,2160,0,7407,1";      // the last one: a 4K60 HDMI input, at the pace of the cable. Formats measured on an MT5896 TV at 120 Hz: no search on first start; on other TVs, the reader discards them and searches
    private volatile boolean alive, root;
    private static volatile Thread sender;                       // the one of the last sync started
    private volatile int failures;                                 // pixel monitor: starts in a row without a single color; at 3, this TV probably has none
    private volatile java.lang.Process reader;                  // the one for the screen
    private volatile String edges;                               // rectangles of the lights, for the readers; null: not known yet, or the lights are taken
    private volatile boolean resumed;                             // restarted by Android, without anyone asking
    private SharedPreferences prefs;
    private SharedPreferences.OnSharedPreferenceChangeListener prefListener;

    /** Tunes the lights to the picture while a video plays, with root: am startservice --user 0 -n app.lumasync.tv/.SyncService --ei lightLead 90 (smaller if they are ahead of the picture, larger if they lag). */
    @Override public int onStartCommand(Intent i, int flags, int id) {
        if (i != null && i.hasExtra("lightLead")) getSharedPreferences("hue", MODE_PRIVATE).edit().putInt("lightLead", i.getIntExtra("lightLead", 0)).apply();
        if (alive) return START_STICKY;
        resumed = i == null;
        INSTANCE = this; alive = true; setStatus("starting…");
        prefs = getSharedPreferences("hue", MODE_PRIVATE);
        applyPrefs();
        prefListener = (p, k) -> applyPrefs();
        prefs.registerOnSharedPreferenceChangeListener(prefListener);

        NotificationChannel ch = new NotificationChannel("sync", "LumaSync", NotificationManager.IMPORTANCE_LOW);
        getSystemService(NotificationManager.class).createNotificationChannel(ch);
        Notification n = new Notification.Builder(this, "sync")
                .setContentTitle("LumaSync TV").setContentText(getString(R.string.notification))
                .setSmallIcon(R.drawable.icon).build();
        startForeground(1, n);

        new Thread(() -> {
            Thread previous = sender; sender = Thread.currentThread();      // sync turned off then on again right away: the old one first finishes turning off the lights
            if (previous != null) try { previous.join(3000); } catch (InterruptedException e) {}
            root = hasRoot();                                      // before anything else: no need to ask for adb permission if root is there
            new Thread(this::screenLoop, "screen").start();
            new Thread(this::earlyLoop, "early pixels").start();
            new Thread(this::directLoop, "direct capture").start();
            senderLoop();
        }, "sender").start();
        return START_STICKY;
    }

    private void applyPrefs() {
        engine.style = prefs.getInt("style", STYLE);
        engine.lightLead = prefs.getInt("lightLead", HueEngine.LIGHT_LEAD);
        engine.gain       = prefs.getInt("brightness", 100) / 100.0;
    }

    static boolean hasRoot() {
        boolean yes = false;
        try { yes = new BufferedReader(new InputStreamReader(new ProcessBuilder("/system/bin/su", "-c", "id").start().getInputStream())).readLine().contains("uid=0"); } catch (Exception e) {}
        noRoot = !yes; return yes;
    }
    /** The screen is read by the pixel monitor: with root, unless this TV has none. */
    private boolean byPixels() { return root && failures < 3; }

    /** Without root: our client of the capture service (Capture.java), started with the TV's adb account. It writes like the two pixel readers; a protected video stays black. */
    private void directLoop() {
        PowerManager screen = getSystemService(PowerManager.class); long pause = 2500; int empties = 0;      // empties: starts in a row without a line, when even a menu gives some
        Adb.asked = false;                                 // sync restarted: permission can be asked again
        while (alive) {
            String b = edges, line; long start = System.nanoTime(); boolean useful = false, got = false; java.lang.Process p = null;
            if (byPixels()) { sleep(500); continue; }
            if (b == null || !screen.isInteractive()) { sleep(200); continue; }
            engine.earlyStart();
            try {
                String cmd = "CLASSPATH=" + getPackageCodePath() + " exec " + getApplicationInfo().nativeLibraryDir + "/libcapture.so " + b
                        + " /dev/dma_heap/mtk_dip_capture_uncached /system/bin/app_process / app.lumasync.tv.Capture 3>/dev/null";
                p = new Adb(5555, new File(getFilesDir(), "adb.key"), cmd);
                BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
                while (alive && !byPixels() && screen.isInteractive() && b.equals(edges) && (line = r.readLine()) != null) {
                    long nano = System.nanoTime();
                    if (engine.pixels(line, nano)) lastImage = nano;
                    else if (!line.equals("X") && !engine.early(line, nano)) { Log.w(TAG, "capture service: " + line); continue; }
                    rootError = unreadable = false; got = true;
                    if (!useful && engine.leadMs(nano) >= 0) { useful = true; Log.i(TAG, "capture service, early read: " + engine.leadMs(nano) + " ms"); }
                }
            } catch (Exception e) { if (alive) { Log.w(TAG, "capture service", e); rootError = true; } }       // neither root nor adb
            empties = got || rootError || !screen.isInteractive() || byPixels() || !b.equals(edges) ? 0 : empties + 1; unreadable = empties >= 3;
            if (p != null) { try { p.getOutputStream().close(); p.waitFor(4, java.util.concurrent.TimeUnit.SECONDS); } catch (Exception e) {} p.destroy(); }      // stdin closed: it gives its capture sessions back
            Log.i(TAG, "capture service stopped after " + (System.nanoTime() - start) / 1_000_000_000L + " s");
            pause = useful ? 2500 : Math.min(60_000, pause * 2);  // a TV without this service: no point in insisting
            boolean refused = Adb.asked; for (long end = System.nanoTime() + pause * 1_000_000L; alive && refused == Adb.asked && System.nanoTime() < end; ) sleep(200);      // the LumaSync screen has just been opened again: ask right away
        }
    }

    /** If the app dies, TCL TVs forbid Android to start it again ("TclAppBoot: forbid restart service", seen on 2026-12-27): sync would stay off until someone opens the app.
     * The reader, started as root, outlives it: it stops by itself, then starts the app again; not if it was stopped on purpose (Force stop). */
    private static final String REVIVE = "; c=$?; if [ ! -d /proc/" + android.os.Process.myPid() + " ]; then sleep 2; case \"$(dumpsys package app.lumasync.tv | grep -m1 'User 0:')\" in *stopped=false*) am start-foreground-service --user 0 -n app.lumasync.tv/.SyncService >/dev/null 2>&1;; esac; fi; exit $c";

    /** With root: the screen, read point by point by the TV's pixel monitor (native/pixel.c). Every video, protected ones and HDMI included. */
    private void screenLoop() {
        long offSince = System.nanoTime() - (resumed ? 0 : 1_000_000_000L);      // last time the TV was on standby; just now, maybe, if Android is restarting us. The panel comes back 0.15 s after waking up: 1 s without reading is enough
        PowerManager screen = getSystemService(PowerManager.class);
        while (alive) {
            if (!root) { sleep(10_000); root = hasRoot(); continue; }          // granted afterwards: switch to the pixel monitor
            String b = edges, line = null; long start = System.nanoTime(); boolean useful = false; int code = -1; java.lang.Process p = null;
            if (!screen.isInteractive()) offSince = start;
            if (b == null || start - offSince < 1_000_000_000L) { sleep(100); continue; }
            try {
                reader = p = new ProcessBuilder("/system/bin/su", "-c", getApplicationInfo().nativeLibraryDir + "/libpixel.so " + b + " /dev/dri/card0" + REVIVE).redirectErrorStream(true).start();
                BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
                // going to standby: stop touching the registers. Android knows 0.6 s before it cuts the panel; ACTION_SCREEN_OFF comes 0.7 s too late, and the panel's sync goes on (measured on 2026-12-25)
                while (alive && b.equals(edges) && screen.isInteractive() && (line = r.readLine()) != null)
                    if (engine.pixels(line, System.nanoTime())) { lastImage = System.nanoTime(); useful = true; rootError = noMonitor = unreadable = false; failures = 0; } else if (line.equals("B")) engine.barsChanged(); else Log.w(TAG, "pixel monitor: " + line);
            } catch (Exception e) { if (alive) Log.w(TAG, "pixel monitor", e); }
            if (p != null) { try { p.getOutputStream().close(); if (p.waitFor(2, java.util.concurrent.TimeUnit.SECONDS)) code = p.exitValue(); } catch (Exception e) {} p.destroy(); }      // stdin closed = stop
            if (!alive) return;
            if (!useful && screen.isInteractive() && b.equals(edges)) { failures = code == 9 ? 3 : failures + 1; if (failures >= 3) { root = hasRoot(); noMonitor = root; } }      // 9: access refused; 4: reads refused or too slow
            Log.i(TAG, "pixel monitor stopped, code " + code + (failures < 3 ? "" : ": this TV has none, or refuses it"));
            for (long end = System.nanoTime() + (failures < 3 ? 800_000_000L : 60_000_000_000L); alive && System.nanoTime() < end; ) sleep(200);      // never restart in a burst
        }
    }

    /** While the pixel monitor reads the screen: the same video, read before the TV processes it (HueEngine.early). Optional: without it, the lights follow the screen. */
    private void earlyLoop() {
        PowerManager screen = getSystemService(PowerManager.class); long pause = 500; boolean first = !resumed;      // first: started by the user, so the TV is on: no need to wait for the first color of the screen
        while (alive) {
            String b = edges, line; long start = System.nanoTime(), stoppedAt = start, firstColor = 0; boolean useful = false; int losses = 0; java.lang.Process p = null;      // stoppedAt: since when the early read has been unused, 0 if it is in use; firstColor: first color since then
            if (!root || b == null || !screen.isInteractive() || !(engine.byPixels(start) || first)) { sleep(50); continue; }
            engine.earlyStart(); long deadline = start + (first ? 2_000_000_000L : 0); first = false;
            try {
                // Android limits the app to some cores, too busy to time this read to a few microseconds: we take them all
                p = new ProcessBuilder("/system/bin/su", "-c", "echo $$ > /dev/cpuset/cgroup.procs; exec " + getApplicationInfo().nativeLibraryDir + "/libpixel.so " + b + " /dev/dri/card0 early " + KNOWN_FORMATS + " " + prefs.getString("formats", "")).redirectErrorStream(true).start();
                BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
                while (alive && b.equals(edges) && screen.isInteractive() && (engine.byPixels(System.nanoTime()) || System.nanoTime() < deadline) && (line = r.readLine()) != null) {
                    if (engine.earlyLost(System.nanoTime())) { if (++losses > 3) break; engine.earlyStart(); }      // a menu hid the video for a long time: trusting it again is enough, without restarting the reader
                    if (line.matches("G( \\d+(,\\d+){4}){1,16}")) { prefs.edit().putString("formats", line.substring(2)).apply(); Log.i(TAG, "new video format: " + line); }      // given back on the next start: recognized from the first image
                    else if (line.matches("F [0-2] [0-3]")) engine.place(line.charAt(2) - '0', line.charAt(4) - '0');
                    else if (line.matches("B \\d\\d? \\d\\d?")) bars(line.split(" "));
                    else if (!engine.early(line, System.nanoTime())) Log.w(TAG, "early read: " + line);
                    long nano = System.nanoTime(); int ms = engine.leadMs(nano);
                    if (line.equals("C")) firstColor = 0; else if (firstColor == 0) firstColor = nano;
                    if (ms < 0) { if (stoppedAt == 0) { stoppedAt = nano; firstColor = 0; Log.i(TAG, "early read paused: " + engine.whyPaused(nano)); } }
                    else if (stoppedAt != 0) { useful = true; Log.i(TAG, "early read: " + ms + " ms ahead, lights told " + Math.min(ms, engine.lightLead) + " ms before the screen, " + (firstColor == 0 ? 0 : nano - firstColor) / 1_000_000 + " ms after the first color, " + (nano - stoppedAt) / 1_000_000 + " ms after it stopped"); stoppedAt = 0; }
                }
            } catch (Exception e) { if (alive) Log.w(TAG, "early read", e); }
            int code = -1;
            if (p != null) { try { p.getOutputStream().close(); if (p.waitFor(2, java.util.concurrent.TimeUnit.SECONDS)) code = p.exitValue(); } catch (Exception e) {} p.destroy(); }      // stdin closed = stop
            Log.i(TAG, "early read stopped after " + (System.nanoTime() - start) / 1_000_000_000L + " s, code " + code);
            if (code == 9) return;                               // access refused: no point in insisting
            pause = useful || code == 0 ? 500 : Math.min(60_000, pause * 2);      // code 0: stopped by us (menu, other source); otherwise the TV refuses
            for (long end = System.nanoTime() + pause * 1_000_000L; alive && System.nanoTime() < end; ) sleep(200);
        }
    }

    /** The black bars the early read has just seen, for the screen reader: two bytes, '0' + cells on the sides, then at the top (see closed in native/pixel.c). */
    private void bars(String[] b) {
        engine.barsChanged(); try { java.io.OutputStream o = reader.getOutputStream(); o.write(new byte[]{(byte) ('0' + Integer.parseInt(b[1])), (byte) ('0' + Integer.parseInt(b[2]))}); o.flush(); }
        catch (Exception e) { Log.i(TAG, "black bars not passed on: " + e.getMessage()); }      // reader being restarted: it will find them by itself
    }

    /** While streaming: gives the lights back as soon as the bridge no longer gives them to us. */
    private void watch(HueNet net, AtomicBoolean yielded) {
        for (int i = 1; alive && !yielded.get(); i++) {
            sleep(1000);
            if (yielded.get() || net.networkCut()) continue;
            if (i % 3 == 0) try { if (!net.isOurs()) yielded.set(true); } catch (Exception e) {}      // bridge silent: we keep them
        }
    }

    // --- DTLS sending at 60 Hz ---
    private void senderLoop() {
        PowerManager screen = getSystemService(PowerManager.class);
        while (alive && !screen.isInteractive()) sleep(100);              // restarted by Android, TV off: do not turn the lights on
        while (alive) {
            HueNet net = HueNet.from(prefs);                               // bridge and area chosen in the app
            DTLSTransport dtls = null; boolean requested = false; AtomicBoolean yielded = new AtomicBoolean();
            try {
                if (net.takenByOther()) {
                    edges = null; fps = 0; setStatus("waiting: another app controls the lights");      // edges: also stops the reading
                    for (int i = 0; i < 20 && screen.isInteractive(); i++) sleep(50);      // TV off: do not wait
                    continue;
                }
                net.loadChannels();
                double[] x = new double[net.posX.length]; StringBuilder b = new StringBuilder();
                for (int i = 0; i < x.length; i++) { x[i] = (HueEngine.onScreen(net.posX[i]) + 1) / 2; for (int v : HueEngine.edge(net.posX[i], net.posZ[i])) b.append(String.format("%02x", v)); }
                edges = b.toString();                                 // before reaching the bridge: the readers are ready when it answers
                requested = true; net.start();
                dtls = net.connect();
                new Thread(() -> watch(net, yielded), "watch").start();
                setStatus("connected (" + net.channels.length + " channels)");
                long t = System.nanoTime(), previous = t; int frames = 0;
                while (alive && !yielded.get() && screen.isInteractive() && net.ent.equals(prefs.getString("ent", ""))) {
                    long now = System.nanoTime();
                    if (now - lastImage > 1_000_000_000L) engine.still(MainActivity.visible ? LANDSCAPE : null);   // no video: the landscape inside the app, otherwise off
                    byte[] p = HueEngine.packet(net.ent, net.channels, engine.render(x, (now - previous) / 1e9, now));
                    previous = now;
                    dtls.send(p, 0, p.length);
                    frames++;
                    if (now - t > 1_000_000_000L) { fps = frames * 1e9 / (now - t); frames = 0; t = now; setStatus("sync " + Math.round(fps) + " Hz, " + (!engine.byPixels(now) ? "nothing to read" : (byPixels() ? "pixel monitor" : "capture service") + (engine.leadMs(now) < 0 ? "" : ", early read")));
                        if (Log.isLoggable(TAG, Log.DEBUG)) Log.d(TAG, "areas " + engine.state()); }   // adb shell setprop log.tag.LumaSync DEBUG
                    engine.awaitNext();
                }
            } catch (Exception e) {
                Log.w(TAG, "sender", e);
                setStatus(net.refusal == 403 ? "access removed" : net.refusal == 404 ? "area deleted" : "reconnecting..."); sleep(1000);      // the first two do not fix themselves: the screen says what to do
            } finally {
                try { if (dtls != null) dtls.close(); } catch (Exception e) {}
                boolean other = yielded.getAndSet(true); long cutTime = System.nanoTime();      // stops the watch: on waking up, it would delay the return
                boolean standby = !screen.isInteractive();
                // TV off, or sync turned off in the app while we controlled the lights. Quickly: on standby, Android cuts the network 1.2 s later
                if ((standby || !alive && requested && !other) && !net.networkCut()) try { net.turnOff(); if (standby) setStatus("TV off, lights off"); else Log.i(TAG, "sync turned off, lights off"); } catch (Exception e) { Log.w(TAG, "turning off", e); }
                while (alive && (!screen.isInteractive() || net.networkCut())) sleep(100);      // TV on standby: an attempt would be stuck for 5 s, and the wake-up would wait for it to end
                if (requested && System.nanoTime() - cutTime < 10_000_000_000L) net.stop();      // otherwise the bridge refuses the next connection; after 10 s, it has freed the place by itself
                if (net.socket != null) net.socket.close();
                if (other) sleep(2000);                                 // lets the other app take the place
            }
        }
    }

    static void sleep(long ms) { try { Thread.sleep(ms); } catch (InterruptedException e) {} }

    @Override public void onDestroy() {
        alive = false; INSTANCE = null; status = "stopped"; fps = 0;
        if (prefs != null && prefListener != null) prefs.unregisterOnSharedPreferenceChangeListener(prefListener);
        if (reader != null) reader.destroy();
        super.onDestroy();
    }
    @Override protected void attachBaseContext(Context c) { super.attachBaseContext(MainActivity.localized(c)); }
    @Override public IBinder onBind(Intent i) { return null; }
}
