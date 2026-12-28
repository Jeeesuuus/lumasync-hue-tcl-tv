package app.lumasync.tv;

import android.os.IBinder;
import android.os.Parcel;
import android.os.ParcelFileDescriptor;
import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.util.Arrays;

/** Asks the MediaTek capture service for pictures, without root: started with the adb account by native/capture.c, which passes it two buffers (descriptors 10 and 11).
 * The service gives 60 pictures per second in all: three out of four are the video before the TV processes it (point 5), which tells in advance what is about to change; the fourth is the screen (point 10).
 * During a film, the screen after every picture: the next one is far away, and read every 125 ms it gave a delay 60 ms off (seen on the TV on 2026-12-28).
 * Writes one byte per picture: bit 0 = buffer filled, bit 1 = early; 4 = protected video. Stops when stdin closes and gives its sessions back: the service only has a few.
 * Request format: HyperionCapture (MIT, PatrikTheDev), docs/mediatek-tv/findings.md. */
public class Capture {
    private static final String NAME = "vendor.mediatek.hardware.capture.ICapture";
    private static final int ONE_IMAGE = 1, CLOSE = 3, OPEN = 7, SETUP = 10, PROTECTED = 31;
    private static final int L = 128, H = 72, BGRA = 4;                     // size read by native/edges.h
    private static final String PICTURE = "vendor.mediatek.hardware.pq.IPq";
    private static IBinder service;
    private static volatile boolean done;

    private interface Fields { void write(Parcel q); }
    /** AIDL object: present, size, fields. */
    private static void object(Parcel q, Fields c) {
        q.writeInt(1); int start = q.dataPosition(); q.writeInt(0); c.write(q);
        int end = q.dataPosition(); q.setDataPosition(start); q.writeInt(end - start); q.setDataPosition(end);
    }
    /** The first integers of the reply. */
    private static int[] call(int code, int count, Fields c) throws Exception { return call(service, NAME, code, count, c); }
    private static int[] call(IBinder service, String NAME, int code, int count, Fields c) throws Exception {
        Parcel q = Parcel.obtain(service), r = Parcel.obtain();
        try {
            q.writeInterfaceToken(NAME); c.write(q);
            if (!service.transact(code, q, r, 0)) throw new Exception("command " + code + " refused");
            r.readException(); int[] o = new int[count]; for (int i = 0; i < count; i++) o[i] = r.readInt();
            return o;
        } finally { q.recycle(); r.recycle(); }
    }
    static void zeros(Parcel q, int n) { for (int i = 0; i < n; i++) q.writeInt(0); }
    /** Width, height, format and path of the picture at this point, according to the picture service; null without a video. */
    private static int[] source(IBinder picture, int point) throws Exception {
        if (point == 10) return new int[]{3840, 2160, 0, 2};             // shortcut: assumes a 4K panel, like HyperionCapture; read it from the TV if a 1080p panel shows up
        int[] v = call(picture, PICTURE, 31, 11, q -> { q.writeInt(0); q.writeInt(point); });
        return v[2] != 0 || v[7] <= 0 || v[8] <= 0 ? null : Arrays.copyOfRange(v, 7, 11);
    }
    /** CaptureInfo, in the order of the service; bytes and booleans take 4 bytes. */
    static void request(Parcel q, int point, int l, int h, int format, int circuit, ParcelFileDescriptor buffer) {
        object(q, p -> {
            p.writeInt(point); p.writeLong(0);                              // picture window: 0 = full screen. NEVER a stream number: the service uses it as an index without checking it, and crashes
            p.writeInt(l); p.writeInt(h); p.writeInt(format); p.writeInt(circuit);
            zeros(p, 2); p.writeInt(60); zeros(p, 4);                       // ?, protected, pictures per second, ?
            object(p, z -> { zeros(z, 2); z.writeInt(l); z.writeInt(h); });    // the whole picture
            p.writeInt(L); p.writeInt(H); zeros(p, 3); p.writeInt(BGRA); zeros(p, 2);
            object(p, z -> { z.writeInt(1); z.writeTypedObject(buffer, 0); z.writeInt(0); });
            object(p, z -> { zeros(z, 4); z.writeLong(0); z.writeInt(0); });
            zeros(p, 4); object(p, z -> zeros(z, 5)); zeros(p, 4); p.writeInt(1);
        });
    }

    private static int open() throws Exception { int[] o = call(OPEN, 4, q -> {}); if (o[3] != 0) throw new Exception("session refused: " + o[3]); return o[2]; }      // present, size, number, result

    public static void main(String[] a) throws Exception {
        java.lang.reflect.Method find = Class.forName("android.os.ServiceManager").getMethod("getService", String.class);
        service = (IBinder) find.invoke(null, NAME + "/default"); IBinder picture = (IBinder) find.invoke(null, PICTURE + "/default");
        if (service == null || !NAME.equals(service.getInterfaceDescriptor())) System.exit(9);
        boolean early = picture != null && PICTURE.equals(picture.getInterfaceDescriptor());
        ParcelFileDescriptor[] buffers = {ParcelFileDescriptor.adoptFd(10), ParcelFileDescriptor.adoptFd(11)};
        FileOutputStream signal = new FileOutputStream(FileDescriptor.out);
        new Thread(() -> { try { while (System.in.read() >= 0) {} } catch (Exception e) {} done = true; }).start();
        int[] sessions = {0, 0}; int code = 0;
        try {
            sessions[0] = open(); if (early) sessions[1] = open();
            int[] video = null; long checked = 0; boolean film = false;             // film: 30 pictures per second at most
            for (int i = 0, failures = 0, sinceScreen = 3, round = 0; !done && failures < 5; ) {      // sinceScreen: pictures of the video since the last one of the screen
                if (early && System.nanoTime() - checked > (video == null ? 50_000_000L : 1_000_000_000L)) { checked = System.nanoTime(); video = source(picture, 5); }      // the video starts, ends or changes size
                long before = System.nanoTime(); int n = i, e = video != null && sinceScreen < (!film ? 3 : round % 8 > 0 ? 1 : 2) ? 1 : 0, s = sessions[e], point = e == 1 ? 5 : 10; int[] v = e == 1 ? video : source(picture, 10);
                int r = call(SETUP, 1, q -> { q.writeInt(s); request(q, point, v[0], v[1], v[2], v[3], buffers[n]); })[0];      // needed again for each picture
                if (r == 0) r = call(ONE_IMAGE, 1, q -> q.writeInt(s))[0];                   // returns once the picture is written, 1 s at most
                if (e == 0) { sinceScreen = 0; round++; } else if (sinceScreen++ > 0) film = System.nanoTime() - before > 26_000_000L;      // only two pictures in a row tell the rate: after one of the screen, the wait is the same at 30 and at 60 pictures per second (seen on the TV)
                if (r == 0) { signal.write(i | e << 1); i ^= 1; failures = 0; }
                else if (r == PROTECTED) { signal.write(4); Thread.sleep(100); }
                else if (e == 1) { video = null; System.err.println("early read refused " + r); }    // video over: the screen alone until the next check
                else { failures++; code = r; System.err.println("refused " + r); Thread.sleep(20); }
            }
        } catch (Exception e) { if (!done) { e.printStackTrace(); code = 1; } }           // done: nobody reads our signals any more
        finally { for (int s : sessions) if (s != 0) call(CLOSE, 1, q -> q.writeInt(s)); System.exit(done ? 0 : code); }
    }
}
