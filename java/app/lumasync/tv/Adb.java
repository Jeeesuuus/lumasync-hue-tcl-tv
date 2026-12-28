package app.lumasync.tv;

import java.io.*;
import java.math.BigInteger;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.security.*;
import java.security.interfaces.RSAPrivateCrtKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Arrays;
import java.util.Base64;
import java.util.concurrent.TimeUnit;
import javax.crypto.Cipher;

/** Without root: runs a command with the TV's adb account, through its own adb port. The TV asks for permission once, on screen.
 * Closing the output (getOutputStream().close()) closes the command's stdin. Its exit code is unknown: always 0. */
final class Adb extends java.lang.Process {
    static final int CNXN = 0x4e584e43, AUTH = 0x48545541, OPEN = 0x4e45504f, OKAY = 0x59414b4f, CLSE = 0x45534c43, WRTE = 0x45545257;
    private static final byte[] SHA1 = {0x30, 0x21, 0x30, 9, 6, 5, 0x2b, 0x0e, 3, 2, 0x1a, 5, 0, 4, 0x14};      // PKCS#1 header of a SHA-1 digest

    private static final class Message { int command, a, b; byte[] body; }
    private final Socket s = new Socket(); private final DataInputStream in; private final OutputStream out;
    private int remote; private boolean closed;
    /** The TV has asked for permission on screen, with no yes so far (we are not told about a refusal). While this is true we do not ask again: it would pop up over a movie. */
    static volatile boolean asked;

    Adb(int port, File key, String shellCommand) throws IOException {
        try {
            s.connect(new InetSocketAddress("127.0.0.1", port), 2000); s.setTcpNoDelay(true); s.setSoTimeout(60_000);      // time to accept on screen
            in = new DataInputStream(new BufferedInputStream(s.getInputStream())); out = s.getOutputStream();
            RSAPrivateCrtKey k = key(key);
            send(CNXN, 0x01000000, 65536, zeroEnded("host::lumasync"));
            Message m = receive();
            for (int attempt = 0; m.command == AUTH && attempt < 2; attempt++) {                  // first sign with our key; if the TV does not know it, present it
                if (attempt == 1) { if (asked) throw new IOException("permission already asked"); asked = true; }
                send(AUTH, attempt == 0 ? 2 : 3, 0, attempt == 0 ? sign(k, m.body) : zeroEnded(publicKey(k) + " LumaSync"));
                m = receive();
            }
            if (m.command != CNXN) throw new IOException("adb refused the connection");
            asked = false;
            send(OPEN, 1, 0, zeroEnded("exec:" + shellCommand));
            m = receive(); if (m.command != OKAY) throw new IOException("adb refused the command");
            remote = m.a; s.setSoTimeout(0);
        } catch (GeneralSecurityException e) { s.close(); throw new IOException(e); }
        catch (IOException | RuntimeException e) { s.close(); throw e; }
    }
    private static byte[] zeroEnded(String t) { return (t + "\0").getBytes(StandardCharsets.UTF_8); }
    private synchronized void send(int command, int a, int b, byte[] body) throws IOException { send(out, command, a, b, body); }
    private static void send(OutputStream out, int command, int a, int b, byte[] body) throws IOException {
        int sum = 0; for (byte o : body) sum += o & 0xff;
        out.write(ByteBuffer.allocate(24 + body.length).order(ByteOrder.LITTLE_ENDIAN).putInt(command).putInt(a).putInt(b).putInt(body.length).putInt(sum).putInt(~command).put(body).array());
    }
    private Message receive() throws IOException { return receive(in); }
    private static Message receive(DataInputStream in) throws IOException {
        byte[] t = new byte[24]; in.readFully(t); ByteBuffer b = ByteBuffer.wrap(t).order(ByteOrder.LITTLE_ENDIAN);
        Message m = new Message(); m.command = b.getInt(); m.a = b.getInt(); m.b = b.getInt(); int n = b.getInt(); b.getInt();
        if (b.getInt() != ~m.command || n < 0 || n > 1 << 20) throw new IOException("unreadable adb reply");
        m.body = new byte[n]; in.readFully(m.body); return m;
    }

    // --- key: created once, kept in the app's private folder ---
    private static synchronized RSAPrivateCrtKey key(File f) throws IOException, GeneralSecurityException {
        if (!f.exists()) {
            KeyPairGenerator g = KeyPairGenerator.getInstance("RSA"); g.initialize(2048);
            File fresh = new File(f.getPath() + ".new"); Files.write(fresh.toPath(), g.generateKeyPair().getPrivate().getEncoded());
            if (!fresh.renameTo(f)) throw new IOException("adb key not saved");
        }
        return (RSAPrivateCrtKey) KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(Files.readAllBytes(f.toPath())));
    }
    private static byte[] sign(PrivateKey k, byte[] token) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance("RSA/ECB/PKCS1Padding"); c.init(Cipher.ENCRYPT_MODE, k); c.update(SHA1); return c.doFinal(token);
    }
    /** Android's format: size in words, -1/n mod 2^32, n, 2^4096 mod n, exponent; little-endian. */
    static String publicKey(RSAPrivateCrtKey k) {
        BigInteger n = k.getModulus(), word = BigInteger.ONE.shiftLeft(32);
        return Base64.getEncoder().encodeToString(ByteBuffer.allocate(524).order(ByteOrder.LITTLE_ENDIAN).putInt(64).putInt(n.modInverse(word).negate().intValue())
                .put(reversed(n)).put(reversed(BigInteger.ONE.shiftLeft(4096).mod(n))).putInt(k.getPublicExponent().intValue()).array());
    }
    private static byte[] reversed(BigInteger v) { byte[] g = v.toByteArray(), o = new byte[256]; for (int i = 0; i < 256 && i < g.length; i++) o[i] = g[g.length - 1 - i]; return o; }

    // --- the running command, seen as an ordinary program ---
    private final InputStream output = new InputStream() {
        private byte[] received = {}; private int used;
        @Override public int read() throws IOException { byte[] o = new byte[1]; return read(o, 0, 1) < 0 ? -1 : o[0] & 0xff; }
        @Override public int read(byte[] o, int from, int n) throws IOException {
            while (used == received.length) {
                Message m; try { m = receive(); } catch (IOException e) { if (closed) return -1; throw e; }
                if (m.command == CLSE) { destroy(); return -1; }
                if (m.command == WRTE) { received = m.body; used = 0; send(OKAY, 1, remote, new byte[0]); }
            }
            int k = Math.min(n, received.length - used); System.arraycopy(received, used, o, from, k); used += k; return k;
        }
    };
    private final OutputStream input = new OutputStream() {
        @Override public void write(int b) throws IOException { throw new IOException("unexpected direction"); }
        @Override public void close() { destroy(); }
    };
    @Override public InputStream getInputStream() { return output; }
    @Override public InputStream getErrorStream() { return new ByteArrayInputStream(new byte[0]); }
    @Override public OutputStream getOutputStream() { return input; }
    @Override public int waitFor() throws InterruptedException { while (!closed) Thread.sleep(50); return 0; }
    @Override public boolean waitFor(long t, TimeUnit u) throws InterruptedException { for (long f = System.nanoTime() + u.toNanos(t); !closed && System.nanoTime() < f; ) Thread.sleep(50); return closed; }
    @Override public int exitValue() { if (!closed) throw new IllegalThreadStateException(); return 0; }
    @Override public void destroy() {
        if (closed) return; closed = true;
        try { send(CLSE, 1, remote, new byte[0]); } catch (IOException e) {}
        try { s.close(); } catch (IOException e) {}
    }

    /** Self-test, against a fake TV: java -ea -cp build/classes app.lumasync.tv.Adb [key.pk8 key.pub, made by "adb keygen"]. */
    public static void main(String[] a) throws Exception {
        File f = File.createTempFile("lumasync", ".key"); f.delete();
        for (boolean known : new boolean[]{true, false}) try (ServerSocket tv = new ServerSocket(0)) {
            byte[] token = new byte[20]; new SecureRandom().nextBytes(token); Throwable[] failed = {null};
            Thread t = new Thread(() -> { try (Socket c = tv.accept()) {
                DataInputStream i = new DataInputStream(c.getInputStream()); OutputStream o = c.getOutputStream();
                assert receive(i).command == CNXN; send(o, AUTH, 1, 0, token);
                Message m = receive(i); RSAPrivateCrtKey k = key(f);
                Cipher v = Cipher.getInstance("RSA/ECB/PKCS1Padding"); v.init(Cipher.DECRYPT_MODE, KeyFactory.getInstance("RSA").generatePublic(new java.security.spec.RSAPublicKeySpec(k.getModulus(), k.getPublicExponent())));
                byte[] plain = v.doFinal(m.body); assert m.command == AUTH && m.a == 2 && plain.length == 35 && Arrays.equals(Arrays.copyOfRange(plain, 15, 35), token);
                if (!known) { send(o, AUTH, 1, 0, token); m = receive(i); assert m.a == 3 && new String(m.body).equals(publicKey(k) + " LumaSync\0"); }
                send(o, CNXN, 0x01000001, 1 << 20, "device::".getBytes());
                m = receive(i); assert m.command == OPEN && new String(m.body).equals("exec:echo\0"); send(o, OKAY, 77, 1, new byte[0]);
                for (String x : new String[]{"good", "bye\nend", "\n"}) { send(o, WRTE, 77, 1, x.getBytes()); m = receive(i); assert m.command == OKAY && m.a == 1 && m.b == 77; }
                m = receive(i); assert m.command == CLSE && m.b == 77;
            } catch (Throwable e) { failed[0] = e; } }); t.start();
            Adb p = new Adb(tv.getLocalPort(), f, "echo"); BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()));
            assert r.readLine().equals("goodbye") && r.readLine().equals("end") && !p.waitFor(10, TimeUnit.MILLISECONDS);
            p.getOutputStream().close(); assert p.waitFor(1, TimeUnit.SECONDS) && p.exitValue() == 0 && r.readLine() == null;
            t.join(2000); if (failed[0] != null) throw new AssertionError(failed[0]);
        }
        try (ServerSocket tv = new ServerSocket(0)) {                                    // a TV that never says yes
            int[] prompts = {0};
            new Thread(() -> { while (!tv.isClosed()) try (Socket c = tv.accept()) {
                DataInputStream i = new DataInputStream(c.getInputStream()); OutputStream o = c.getOutputStream();
                receive(i); send(o, AUTH, 1, 0, new byte[20]); receive(i); send(o, AUTH, 1, 0, new byte[20]); if (receive(i).a == 3) prompts[0]++;
            } catch (IOException e) {} }).start();
            for (int k = 0; k < 4; k++) {
                if (k == 3) asked = false;                                                // the LumaSync screen is opened again
                try { new Adb(tv.getLocalPort(), f, "echo"); assert false; } catch (IOException e) { assert asked; }
                assert prompts[0] == (k < 3 ? 1 : 2) : prompts[0] + " prompts on screen after " + (k + 1) + " attempts";
            }
        }
        f.delete();
        if (a.length == 2) assert new String(Files.readAllBytes(new File(a[1]).toPath())).startsWith(publicKey(key(new File(a[0]))) + " ");
        System.out.println("adb self-test OK");
    }
}
