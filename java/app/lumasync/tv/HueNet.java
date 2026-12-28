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

/** REST v2 and DTLS-PSK to the Hue Bridge. */
public class HueNet {
    public final String bridge, key, psk, ent;
    public int[] channels = {};
    public double[] posX = {}, posZ = {};   // position of each channel, -1..1: left->right, bottom->top

    public HueNet(String bridge, String key, String psk, String ent) {
        this.bridge = bridge; this.key = key; this.psk = psk; this.ent = ent;
    }
    /** Bridge paired from the settings, kept in the app's preferences. */
    static HueNet from(android.content.SharedPreferences p) {
        return new HueNet(p.getString("bridge", ""), p.getString("key", ""), p.getString("psk", ""), p.getString("ent", ""));
    }

    /** Asks the bridge for keys: {application key, stream key}, or null until its button is pressed. */
    public static String[] pair(String bridge) throws Exception {
        org.json.JSONObject r = new org.json.JSONArray(new HueNet(bridge, "", "", "").rest("POST", "/api", "{\"devicetype\":\"lumasync#tv\",\"generateclientkey\":true}")).getJSONObject(0);
        if (r.has("success")) return new String[]{r.getJSONObject("success").getString("username"), r.getJSONObject("success").getString("clientkey")};
        if (r.getJSONObject("error").getInt("type") == 101) return null;
        throw new IOException("pairing refused: " + r);
    }

    static byte[] hex(String s) {
        byte[] b = new byte[s.length() / 2];
        for (int i = 0; i < b.length; i++) b[i] = (byte) Integer.parseInt(s.substring(2 * i, 2 * i + 2), 16);
        return b;
    }
    private static volatile SSLSocketFactory tls;     // shared: connections stay open from one read to the next
    static SSLSocketFactory trustAll() throws Exception {
        if (tls != null) return tls;
        SSLContext c = SSLContext.getInstance("TLS");
        c.init(null, new TrustManager[]{ new X509TrustManager() {
            public void checkClientTrusted(X509Certificate[] x, String a) {}
            public void checkServerTrusted(X509Certificate[] x, String a) {}
            public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
        }}, new SecureRandom());
        return tls = c.getSocketFactory();
    }
    public String rest(String method, String path, String body) throws Exception { return read(open(method, path, body)); }
    private HttpsURLConnection open(String method, String path, String body) throws Exception {
        HttpsURLConnection u = (HttpsURLConnection) new URL("https://" + bridge + path).openConnection();
        u.setSSLSocketFactory(trustAll());
        u.setHostnameVerifier((h, s) -> true);
        u.setConnectTimeout(5000); u.setReadTimeout(5000);
        u.setRequestMethod(method);
        u.setRequestProperty("hue-application-key", key);
        u.setRequestProperty("Content-Type", "application/json");
        if (body != null) { u.setDoOutput(true); u.getOutputStream().write(body.getBytes()); }
        return u;
    }
    /** Last question the bridge refused: 403, it no longer knows the app; 404, the area is gone. 0: it answered, or said nothing. */
    volatile int refusal;
    private String read(HttpsURLConnection u) throws Exception {
        int code = u.getResponseCode(); if (u.getRequestMethod().equals("GET")) refusal = code < 400 ? 0 : code;      // an order (PUT) can be refused for another reason
        InputStream in = code < 400 ? u.getInputStream() : u.getErrorStream();
        return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }

    /** Entertainment areas created in the Hue app: {id, name, number of lights}. */
    public List<String[]> areas() throws Exception {
        org.json.JSONArray d = new org.json.JSONObject(rest("GET", "/clip/v2/resource/entertainment_configuration", null)).getJSONArray("data");
        List<String[]> l = new ArrayList<>();
        for (int i = 0; i < d.length(); i++) {
            org.json.JSONObject z = d.getJSONObject(i); org.json.JSONArray lights = z.optJSONArray("light_services");
            l.add(new String[]{z.getString("id"), z.getJSONObject("metadata").getString("name"), String.valueOf(lights == null ? 0 : lights.length())});
        }
        return l;
    }

    private org.json.JSONObject area() throws Exception {
        return new org.json.JSONObject(rest("GET", "/clip/v2/resource/entertainment_configuration/" + ent, null)).getJSONArray("data").getJSONObject(0);
    }
    /** Reads the channels and their position in the room. */
    public void loadChannels() throws Exception {
        org.json.JSONArray c = area().getJSONArray("channels");
        int n = c.length(); channels = new int[n]; posX = new double[n]; posZ = new double[n];
        for (int i = 0; i < n; i++) {
            org.json.JSONObject p = c.getJSONObject(i).getJSONObject("position");
            channels[i] = c.getJSONObject(i).getInt("channel_id"); posX[i] = p.getDouble("x"); posZ[i] = p.getDouble("z");
        }
    }

    public void start() throws Exception { rest("PUT", "/clip/v2/resource/entertainment_configuration/" + ent, "{\"action\":\"start\"}"); }
    public void stop()  { try { if (!takenByOther()) rest("PUT", "/clip/v2/resource/entertainment_configuration/" + ent, "{\"action\":\"stop\"}"); } catch (Exception e) {} }

    /** Turns off the lights of the area. Streaming stops first: the next image would turn them on again while the bridge believes they are off. */
    // shortcut: old bridge API, a single order for the whole area (v2 has none); if it goes away, one order per light in light_services
    void turnOff() throws Exception {
        stop();
        String r = rest("PUT", "/api/" + key + area().getString("id_v1") + "/action", "{\"on\":false}");
        if (!r.contains("success")) throw new IOException("lights not turned off: " + r);
    }

    /** Who controls the lights right now, according to the bridge: "" if nobody. */
    private String controller() throws Exception {
        org.json.JSONArray d = new org.json.JSONObject(rest("GET", "/clip/v2/resource/entertainment_configuration", null)).getJSONArray("data");
        for (int i = 0; i < d.length(); i++) if (d.getJSONObject(i).has("active_streamer")) return d.getJSONObject(i).getJSONObject("active_streamer").getString("rid");
        return "";
    }
    private String ourId;
    private String ourId() throws Exception {
        if (ourId == null) { HttpsURLConnection u = open("GET", "/auth/v1", null); read(u); ourId = String.valueOf(u.getHeaderField("hue-application-id")); }
        return ourId;
    }
    boolean isOurs() throws Exception { return controller().equals(ourId()); }
    /** Another app controls the lights: a "stop" from us would cut its stream. */
    boolean takenByOther() throws Exception { String p = controller(); return !p.isEmpty() && !p.equals(ourId()); }

    /** On standby, and until about 1 s after waking up, Android cuts the network of apps: a send then fails at once (EPERM), while a connection would wait silently. */
    boolean networkCut() {
        try (DatagramSocket s = new DatagramSocket()) { s.send(new DatagramPacket(new byte[0], 0, InetAddress.getByName(bridge), 2100)); return false; }
        catch (Exception e) { return String.valueOf(e.getMessage()).contains("EPERM"); }
    }

    public DatagramSocket socket;
    public DTLSTransport connect() throws Exception {
        socket = new DatagramSocket();
        socket.connect(InetAddress.getByName(bridge), 2100);
        BcTlsCrypto crypto = new BcTlsCrypto(new SecureRandom());
        TlsPSKIdentity id = new BasicTlsPSKIdentity(key.getBytes(StandardCharsets.US_ASCII), hex(psk));
        PSKTlsClient client = new PSKTlsClient(crypto, id) {
            public int getHandshakeTimeoutMillis() { return 4000; }   // otherwise it waits forever if an old stream lingers
            public ProtocolVersion[] getSupportedVersions() { return ProtocolVersion.DTLSv12.only(); }
            protected int[] getSupportedCipherSuites() { return new int[]{ CipherSuite.TLS_PSK_WITH_AES_128_GCM_SHA256 }; }
        };
        return new DTLSClientProtocol().connect(client, new UDPTransport(socket, 1500));
    }
}
