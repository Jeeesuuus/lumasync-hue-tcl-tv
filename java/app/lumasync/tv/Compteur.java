package app.lumasync.tv;

import android.os.IBinder;
import android.os.Parcel;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;

/** Lance en root par app_process (voir SyncService). Sur une entree HDMI, les mesures du compteur PQ n'arrivent pas dans le journal du noyau : on les demande au service image de la TV.
 *  Arguments : une fenetre "x0 x1 y0 y1" par zone. Ecrit une ligne "C microsecondes luma 25 teintes 32 saturations" par mesure. S'arrete quand stdin se ferme. */
public class Compteur {
    /** Empreinte de l'interface du service image de la TV testee. Ailleurs, le code 84 pourrait etre une autre commande : on renonce. */
    private static final String EMPREINTE = "ac4d2e066d56d6dc1b4ff4f673eb8c474e8ac0a3";
    static final int TEINTE = 1, SATURATION = 2, LUMA = 5;
    private static IBinder service; private static String nom;

    /** Les n derniers entiers de la reponse, a partir du mot de rang "de". */
    private static int[] lis(int type, int de, int n) throws Exception {
        Parcel q = Parcel.obtain(service), r = Parcel.obtain();
        try {
            q.writeInterfaceToken(nom); for (int v : new int[]{0, type, 32, 1, 128}) q.writeInt(v);
            if (!service.transact(84, q, r, 0) || r.dataSize() < 4 * (de + n)) throw new Exception("reponse inattendue du service image");
            int[] o = new int[n]; r.setDataPosition(4 * de); for (int i = 0; i < n; i++) o[i] = r.readInt();
            return o;
        } finally { q.recycle(); r.recycle(); }
    }
    private static String empreinte() throws Exception {
        Parcel q = Parcel.obtain(service), r = Parcel.obtain();
        try { q.writeInterfaceToken(nom); return service.transact(0x00fffffe, q, r, 0) && r.readInt() == 0 ? r.readString() : null; }     // getInterfaceHash, commun a toutes les interfaces AIDL
        finally { q.recycle(); r.recycle(); }
    }
    private static void vise(String fenetre) throws Exception {
        try (FileOutputStream f = new FileOutputStream(SyncService.NODE)) { f.write(("PQ_SETYHSLWIN 0 V " + fenetre + "\n").getBytes()); }
    }
    // En HDR, un blanc normal (203 nits) est code 148 sur 255 : sans correction, les lampes seraient trop sombres. La console peut changer de mode d'un jeu a l'autre.
    // shortcut: HDR = BT.2020 annonce sur un des ports HDMI ; a preciser par port si deux appareils allumes n'ont pas le meme mode
    private static volatile double echelle = 1;
    private static void suisHdr() {
        while (true) {
            try { echelle = new String(Files.readAllBytes(Paths.get("/sys/devices/platform/mtk_srccap0/mtk_dbg/hdmirx/HDMI_INFO"))).contains("BT_2020") ? 255 / 148.0 : 1; } catch (Exception e) {}
            SyncService.sleep(3000);
        }
    }
    private static int somme(int[] v) { int s = 0; for (int x : v) s += x; return s; }

    public static void main(String[] f) throws Exception {
        service = (IBinder) Class.forName("android.os.ServiceManager").getMethod("getService", String.class).invoke(null, "vendor.mediatek.hardware.pq.IPq/default");
        if (service == null) System.exit(9);
        nom = service.getInterfaceDescriptor();
        if (!EMPREINTE.equals(empreinte())) System.exit(9);
        boolean[] fin = {false};
        new Thread(() -> { try { while (System.in.read() >= 0) {} } catch (Exception e) {} synchronized (fin) { fin[0] = true; } }).start();
        Thread hdr = new Thread(Compteur::suisHdr); hdr.setDaemon(true); hdr.start();
        int pas = (int) Math.round(f.length * 0.382), z = 0; while (HueEngine.pgcd(pas, f.length) != 1) pas++;      // meme ordre que sweepScript
        int[] avant = {}; long visee = 0;
        try {
            while (true) {
                synchronized (fin) { if (fin[0]) return; }
                int[] h = lis(TEINTE, 8, 25); boolean neuve = !Arrays.equals(h, avant);
                if (neuve) {
                    int[] s = lis(SATURATION, 13, 32), y = lis(LUMA, 7, 1);
                    avant = h;
                    if (somme(h) > 0 && somme(s) == somme(h) && Arrays.equals(h, lis(TEINTE, 8, 25))) {               // sinon : a cheval sur deux images
                        StringBuilder o = new StringBuilder("C ").append(System.nanoTime() / 1000).append(' ').append(Math.min(255, y[0] / 65536.0 * echelle));
                        for (int v : h) o.append(' ').append(v); for (int v : s) o.append(' ').append(v);
                        System.out.println(o); if (System.out.checkError()) return;
                    }
                }
                // une fenetre par image, calee sur l'arrivee des mesures : aucune perdue. La sienne arrive ~4 images plus tard, reconnue a son nombre de pixels
                if (neuve || System.nanoTime() - visee > 30_000_000L) { vise("1 1 " + f[z = (z + pas) % f.length]); visee = System.nanoTime(); }
                Thread.sleep(2);
            }
        } finally { vise("0"); System.exit(0); }
    }
}
