package app.lumasync.tv;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.util.*;
import javax.net.ssl.*;
import org.bouncycastle.tls.*;
import org.bouncycastle.tls.crypto.impl.bc.BcTlsCrypto;

/** REST v2 + DTLS-PSK vers le pont Hue. */
public class HueNet {
    public final String bridge, key, psk, ent;
    public int[] channels = {};
    public double[] posX = {}, posZ = {};   // position de chaque canal, -1..1 : gauche->droite, bas->haut

    public HueNet(String bridge, String key, String psk, String ent) {
        this.bridge = bridge; this.key = key; this.psk = psk; this.ent = ent;
    }
    /** Pont associe depuis les reglages, garde dans les preferences de l'app. */
    static HueNet de(android.content.SharedPreferences p) {
        return new HueNet(p.getString("bridge", ""), p.getString("key", ""), p.getString("psk", ""), p.getString("ent", ""));
    }

    /** Demande des cles au pont : {cle d'application, cle de flux}, ou null tant que son bouton n'est pas presse. */
    public static String[] associe(String bridge) throws Exception {
        org.json.JSONObject r = new org.json.JSONArray(new HueNet(bridge, "", "", "").rest("POST", "/api", "{\"devicetype\":\"lumasync#tv\",\"generateclientkey\":true}")).getJSONObject(0);
        if (r.has("success")) return new String[]{r.getJSONObject("success").getString("username"), r.getJSONObject("success").getString("clientkey")};
        if (r.getJSONObject("error").getInt("type") == 101) return null;
        throw new IOException("association refusee : " + r);
    }

    static byte[] hex(String s) {
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return b;
    }
    static SSLSocketFactory trustAll() throws Exception {
        SSLContext c = SSLContext.getInstance("TLS");
        c.init(null, new TrustManager[]{ new X509TrustManager() {
            public void checkClientTrusted(X509Certificate[] x, String a) {}
            public void checkServerTrusted(X509Certificate[] x, String a) {}
            public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
        }}, new SecureRandom());
        return c.getSocketFactory();
    }
    public String rest(String method, String path, String body) throws Exception {
        HttpsURLConnection u = (HttpsURLConnection) new URL("https://" + bridge + path).openConnection();
        u.setSSLSocketFactory(trustAll());
        u.setHostnameVerifier((h, s) -> true);
        u.setConnectTimeout(5000); u.setReadTimeout(5000);
        u.setRequestMethod(method);
        u.setRequestProperty("hue-application-key", key);
        u.setRequestProperty("Content-Type", "application/json");
        if (body != null) { u.setDoOutput(true); u.getOutputStream().write(body.getBytes()); }
        InputStream in = u.getResponseCode() < 400 ? u.getInputStream() : u.getErrorStream();
        return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }

    /** Zones de divertissement creees dans l'app Hue : {id, nom, nombre de lampes}. */
    public List<String[]> areas() throws Exception {
        org.json.JSONArray d = new org.json.JSONObject(rest("GET", "/clip/v2/resource/entertainment_configuration", null)).getJSONArray("data");
        List<String[]> l = new ArrayList<>();
        for (int i = 0; i < d.length(); i++) {
            org.json.JSONObject z = d.getJSONObject(i); org.json.JSONArray lampes = z.optJSONArray("light_services");
            l.add(new String[]{z.getString("id"), z.getJSONObject("metadata").getString("name"), String.valueOf(lampes == null ? 0 : lampes.length())});
        }
        return l;
    }

    /** Lit les canaux et leur position dans la piece. */
    public void loadChannels() throws Exception {
        org.json.JSONArray c = new org.json.JSONObject(rest("GET", "/clip/v2/resource/entertainment_configuration/" + ent, null))
                .getJSONArray("data").getJSONObject(0).getJSONArray("channels");
        int n = c.length(); channels = new int[n]; posX = new double[n]; posZ = new double[n];
        for (int i = 0; i < n; i++) {
            org.json.JSONObject p = c.getJSONObject(i).getJSONObject("position");
            channels[i] = c.getJSONObject(i).getInt("channel_id"); posX[i] = p.getDouble("x"); posZ[i] = p.getDouble("z");
        }
    }

    public void start() throws Exception { rest("PUT", "/clip/v2/resource/entertainment_configuration/" + ent, "{\"action\":\"start\"}"); }
    public void stop()  { try { rest("PUT", "/clip/v2/resource/entertainment_configuration/" + ent, "{\"action\":\"stop\"}"); } catch (Exception e) {} }

    public DatagramSocket socket;
    public DTLSTransport connect() throws Exception {
        socket = new DatagramSocket();
        socket.connect(InetAddress.getByName(bridge), 2100);
        BcTlsCrypto crypto = new BcTlsCrypto(new SecureRandom());
        TlsPSKIdentity id = new BasicTlsPSKIdentity(key.getBytes(StandardCharsets.US_ASCII), hex(psk));
        PSKTlsClient client = new PSKTlsClient(crypto, id) {
            public int getHandshakeTimeoutMillis() { return 4000; }   // sinon attente infinie si un ancien flux traine
            public ProtocolVersion[] getSupportedVersions() { return ProtocolVersion.DTLSv12.only(); }
            protected int[] getSupportedCipherSuites() { return new int[]{ CipherSuite.TLS_PSK_WITH_AES_128_GCM_SHA256 }; }
        };
        return new DTLSClientProtocol().connect(client, new UDPTransport(socket, 1500));
    }
}
