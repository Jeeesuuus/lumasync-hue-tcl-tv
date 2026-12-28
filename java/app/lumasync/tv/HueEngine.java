package app.lumasync.tv;

import java.util.*;

/**
 * Pure logic of the sync: from the colors read at the edge of the picture to those of the lights.
 * No Android here: can be tested alone on a computer (main).
 */
public class HueEngine {
    // Settings (can be changed live from the interface)
    public volatile int    style      = 4;      // colors and speed, a row of STYLES
    public volatile double gain       = 1;      // brightness of the lights, 0..1
    private static double clamp(double v) { return Math.max(0, Math.min(1, v)); }

    // --- which edge of the picture for which light ---
    private static final double SCREEN = 0.4;             // the Hue app draws the TV from -0.4 to +0.4, in x as in z
    static double onScreen(double v) { return Math.max(-1, Math.min(1, v / SCREEN)); }
    /** Piece of the edge the light extends: x0,y0,x1,y1 out of 255 (y downwards). Above = top edge; just below the screen = bottom edge; beside it, even placed low = left/right edge.
     * Hue light strip: 7 points, 2 of them exactly in the top corners. They are on the top edge -> 2 on the left, 3 at the top, 2 on the right. */
    static int[] edge(double x, double z) {
        boolean strip = Math.abs(Math.abs(x) - SCREEN) < 0.01, flat = z > Math.abs(x) - 0.01 || z < -SCREEN - 0.01 && Math.abs(x) < SCREEN - 0.01;
        double along = flat ? 1 / 3.0 : 0.5, depth = flat ? 3 / 20. : 5 / 32.;      // 3 rows out of 20, 5 columns out of 32
        double c = flat ? (onScreen(x) + 1) / 2 : z < -0.2 ? 0.75 : strip || z > 0.2 ? 0.25 : 0.5;    // sides: lower half, upper half, or middle
        double a = Math.max(0, Math.min(1 - along, c - along / 2)), p = (flat ? z > 0 : x < 0) ? 0 : 1 - depth;
        double[] r = flat ? new double[]{a, p, a + along, p + depth} : new double[]{p, a, p + depth, a + along};
        int[] o = new int[4]; for (int i = 0; i < 4; i++) o[i] = (int) Math.round(r[i] * 255);
        return o;
    }

    // --- the screen: the final picture, protected video and HDMI included (native/pixel.c), or without root what the TV lets us capture (Capture.java) ---
    /** Three numbers of four hex digits per light, white = ff00. */
    private static double[][] parse(String hex) {
        int n = hex.length() / 12; if (n < 1 || hex.length() != 12 * n) return null;
        double[][] v = new double[n][3];
        try { for (int i = 0; i < 3 * n; i++) v[i / 3][i % 3] = Integer.parseInt(hex.substring(4 * i, 4 * i + 4), 16) / 65280.; }
        catch (NumberFormatException e) { return null; }
        return v;
    }

    private final double[][][] screens = new double[256][][]; private final long[] screensNano = new long[256]; private int nS;      // its last two seconds
    /** What the screen was showing at that moment. */
    private double[][] screenAt(long nano) { int i = nS - 1; while (i > 0 && i > nS - 250 && screensNano[i & 255] > nano) i--; double[][] v = screens[i & 255]; return v != null && v.length == screen.length ? v : screen; }
    /** Its average between these two moments. Read once per image, a cut would always seem to fall just after it, half an image too late; the average tells where it fell. */
    private double[][] screenBetween(long from, long to) {
        double[][] o = new double[screen.length][3]; long stop = to, sum = 0;
        for (int i = nS - 1; i >= 0 && i > nS - 250 && stop > from; i--) {
            double[][] v = screens[i & 255]; long d = Math.max(from, screensNano[i & 255]); if (d >= stop) continue; if (v.length != o.length) break;
            for (int c = 0; c < o.length; c++) for (int k = 0; k < 3; k++) o[c][k] += v[c][k] * (stop - d); sum += stop - d; stop = d;
        }
        if (sum == 0) return screenAt(to); for (double[] c : o) for (int k = 0; k < 3; k++) c[k] /= sum; return o;
    }
    private double[][] screen; private long screenNano; private double screenGap = 10;            // screenGap: ms between two reads of the screen, 8 to 17 with root; 67 to 125 without, when the capture also reads the video early

    /** A line "P microseconds RRRRGGGGBBBB...", one color per light. False if it is not one. */
    public synchronized boolean pixels(String line, long nano) {
        String[] m = line.split(" "); double[][] v = m.length == 3 && m[0].equals("P") ? parse(m[2]) : null; if (v == null) return false;
        if (nano - screenNano < 300_000_000L) screenGap += ((nano - screenNano) / 1e6 - screenGap) * 0.1; screen = v; screenNano = nano; screens[nS & 255] = v; screensNano[nS++ & 255] = nano;
        return true;
    }
    public synchronized boolean byPixels(long nano) { return screen != null && nano - screenNano < 2_500_000_000L; }      // time to restart pixel.c without the lights moving

    // --- the video before the TV processes it, read by a second pixel.c ("early"): it predicts the screen. By how much depends on the picture mode and on the images per second: measured all the time ---
    private static final int STEPS = 22, FRAME = 16_683;                               // lags tried, in images of 1/60 s: the true one (200 ms, 280 with smoothing) and its neighbors (SHARP); duration of an image, in µs
    private final double[][][] earlyP = new double[64][][], screenP = new double[64][][], meanP = new double[64][][]; private final long[] timeP = new long[64]; private int nP;      // timeP: when the TV read each image, in µs; screenP: what the screen was showing then; meanP: its average since the previous image
    private long earlyNano, earlyUs, readUs, firstP, disputedSince;
    private final double[][] crossP = new double[2][STEPS], earlySq = new double[2][STEPS]; private final double[] screenSq = new double[2]; private double[][] gapP;       // changes of the screen (screenSq), of the early read at each lag (earlySq), and their product: a correlation, over ~8 s. In two halves, 1.5 s each in turn (confirmed)
    // The TV takes a fixed time to show an image, whether it reads 24 or 60 per second. Counted in 60 Hz images, it was wrong as soon as the video had 24, 25 or 50, and the lights left 14 to 102 ms before the screen depending on the video (measured on 2026-12-27)
    private double delay = 100_000, step = FRAME; private final double[] known = new double[200]; private int updates; private int kind; private boolean kindChanged;      // delay: from the read to the screen, in µs; step: duration of one lag, in µs: an image of the video, or its half, its third... as close as possible to 1/60 s; known: the last delay measured, by kind of video (place) and duration of an image, in ms (slot)
    /** Until it is measured, at 15, 24, 25, 30, 50, 60 and 120 images per second: up to 1080p, and above. On the TCL C745, within 3 ms on 160 videos (2026-12-28); in 4K, 15 and 25 are deduced. Through an HDMI input (kind 3): a PS5 in 4K60, TV in Game mode, over 7 minutes; the other rates, for lack of better, as for 4K. */
    private static double usualDelay(int ms, int kind) { int i = ms > 60 ? 0 : ms > 40 ? 1 : ms > 36 ? 2 : ms > 28 ? 3 : ms > 18 ? 4 : ms > 12 ? 5 : 6; return 1000 * (kind == 2 ? 169 : kind == 3 && i == 5 ? 98 : kind == 1 || kind == 3 ? new int[]{262, 163, 156, 96, 96, 79, 52}[i] : new int[]{273, 174, 167, 107, 127, 107, 52}[i]); }
    private int slot(double ms) { return 50 * kind + (int) Math.min(49, Math.round(ms)); }
    private int lag = 7, agreed;                                                  // lag: kept from one video to the next; agreed: images where the screen showed what the early read announced
    private int slowLines;                                                                 // lines in a row that came more than one 60 Hz image after the previous one: two, it is a video at 24, 25 or 30 images per second; only one, the reader checking itself
    private boolean proven = true, small; private double trust, doubt; private long trustNano;                          // doubt: accumulated gaps with what was announced; trust: share of the early read in the colors, 0 to 1

    /** New reader, or new video: we keep the lag and the learned colors, which belong to the TV, and trust it from its first line. It checks itself, and the slightest disagreement with the screen rules it out (doubt). */
    public synchronized void earlyStart() { small = false; nP = 0; agreed = TRUSTED; doubt = 0; gapP = null; proven = true; firstP = 0; sentIndex = -1; frameMs = 0; forget(); }
    private void forget() { measured = false; for (int m = 0; m < 2; m++) { screenSq[m] = 0; Arrays.fill(crossP[m], 0); Arrays.fill(earlySq[m], 0); } }
    /** Where the TV shows the video, according to its video plane: 0 not yet, or unknown; 1 small window, a preview in a menu; 2 full screen. And its kind: 0 up to 1080p, 1 above, 2 interlaced, 3 through an HDMI input; the delay depends on it. The reader says it again for each video. */
    public synchronized void place(int where, int kind) {
        if (kind != this.kind) { this.kind = kind; kindChanged = true; }
        if (small || where == 1) agreed = -120;                                          // after a preview there is probably another one: 2 s without a mistake before trusting it, unless the video announces itself in full screen
        small = where == 1; if (where == 2) { agreed = Math.max(agreed, TRUSTED); doubt = 0; proven = true; }      // full screen: what we read will show up there, even if a menu was hiding it until now
    }
    /** The black bars change (IMAX film): each reader changes areas in turn, and these two jumps would pass for a cut (seen on the TV: 85 ms retained instead of 174). Nothing to measure for one second. */
    public synchronized void barsChanged() { firstP = earlyNano; }
    private static final int TRUSTED = 6; private boolean measured;                      // measured: the lag has been measured on this video; otherwise, we look for the image of the screen among all the latest ones
    // In HDR, the TV transforms the colors between the early read and the screen: we learn this conversion, a single one for all the lights, by least squares. It is only used if it does clearly better than nothing: in SDR, it would only soften
    private static final double[][] NEUTRAL = {{1, 0, 0, 0}, {0, 1, 0, 0}, {0, 0, 1, 0}};
    private final double[][] sums = new double[4][7], learned = {{1, 0, 0, 0}, {0, 1, 0, 0}, {0, 0, 1, 0}}; private double[][] conversion = NEUTRAL; private double errN, errL;       // errN, errL: gap with the screen without conversion, and with it, over ~0.5 s
    private double distance(double[][] w, double[][] images) { double e = 0; for (int c = 0; c < images.length; c++) { double d = 0; for (int k = 0; k < 3; k++) d = Math.max(d, Math.abs(screen[c][k] - conv(w, images[c], k))); e += d / images.length; } return e; }
    private void choose(double[][] images, double weight) {
        boolean absurd = Math.max(learned[0][3], Math.max(learned[1][3], learned[2][3])) > 0.1;      // it would light up black: the TV never does that (0.06 at most in HDR), some colors were badly paired
        errN += (distance(NEUTRAL, images) - errN) * weight; errL += ((absurd ? 1 : distance(learned, images)) - errL) * weight; double here = conversion == NEUTRAL ? errN : errL, other = errN + errL - here;
        if (here < 0.03 || other > 0.7 * here) return;
        double[][] w = conversion == NEUTRAL ? learned : NEUTRAL; for (int c = 0; c < images.length; c++) for (int k = 0; k < 3; k++) gapP[c][k] = screen[c][k] - conv(w, images[c], k); conversion = w; doubt = 0;
    }
    private double conv(double[] x, int k) { return conv(conversion, x, k); }
    private static double conv(double[][] m, double[] x, int k) { double[] w = m[k]; return w[0] * x[0] + w[1] * x[1] + w[2] * x[2] + w[3]; }
    private void learn(double[] x, double[] y) { double[] u = {x[0], x[1], x[2], 1, y[0], y[1], y[2]}; for (int i = 0; i < 4; i++) for (int j = 0; j < 7; j++) sums[i][j] += u[i] * u[j]; }
    private void solve() {
        double[][] m = new double[4][];                                                 // neutral prior (2), forgotten in 11 s; Gauss-Jordan, positive symmetric matrix: no pivot to look for
        for (int i = 0; i < 4; i++) { m[i] = sums[i].clone(); m[i][i] += 2; if (i < 3) m[i][4 + i] += 2; for (int j = 0; j < 7; j++) sums[i][j] *= 0.9985; }
        for (int i = 0; i < 4; i++) for (int l = 0; l < 4; l++) if (l != i) { double f = m[l][i] / m[i][i]; for (int j = i; j < 7; j++) m[l][j] -= f * m[i][j]; }
        for (int k = 0; k < 3; k++) for (int i = 0; i < 4; i++) learned[k][i] = m[i][4 + k] / m[i][i];
    }
    /** A line "A microseconds RRRRGGGGBBBB...", or "C" while it is looking for the video. False if it is not one. */
    public synchronized boolean early(String line, long nano) {
        if (line.equals("C")) return true;
        String[] m = line.split(" "); double[][] v = m.length == 3 && m[0].equals("A") ? parse(m[2]) : null; if (v == null) return false;
        long us; try { us = Long.parseLong(m[1]); } catch (NumberFormatException e) { return false; }
        if (screen == null || screen.length != v.length) return true;
        if (firstP == 0) firstP = nano;
        if (nP > 0 && (us < earlyUs || us - earlyUs > 108_000 || kindChanged)) { nP = 0; sentIndex = -1; frameMs = 0; gapP = null; forget(); proven = true; firstP = nano; if (agreed > 0) agreed = TRUSTED; }      // interruption, or new video: the history no longer follows on
        kindChanged = false; if (nP > 0 && us - readUs > 4000) newImage((us - readUs) / 1000.); readUs = us;      // less than 4 ms: the same image, told twice
        long steps = nP == 0 ? 1 : Math.round((us - earlyUs) / step);                   // steps since the last line: 2 for a film, more if the reader skips images; 0: one line too many
        slowLines = steps > 1 ? slowLines + 1 : 0; boolean film = slowLines > 1;
        if (nP > 0 && steps == 0) { nP--; us = earlyUs; }
        for (int i = 1; i < steps && nP > 0; i++) { earlyP[nP & 63] = earlyP[(nP - 1) & 63]; timeP[nP & 63] = earlyUs + (us - earlyUs) * i / steps; long t = nano - (us - timeP[nP & 63]) * 1000; screenP[nP & 63] = screenAt(t); meanP[nP++ & 63] = screenBetween(t - (long) (step * 1000), t); }
        earlyP[nP & 63] = v; timeP[nP & 63] = us; meanP[nP & 63] = screenBetween(nano - (long) (step * 1000), nano); screenP[nP++ & 63] = screen; earlyNano = nano; earlyUs = us; notifyAll();
        // screen rarely read (without root): a change fell between two reads, in the middle on average; and its last read is already <age> steps old
        double lateBy = screenGap > 30 ? 500 * screenGap : 0; int age = screenGap > 30 ? (int) Math.round((nano - screenNano) / 1000. / step) : 0;
        if (nP >= STEPS + 7 && nano - firstP > 1_000_000_000L) {                     // the first second of a video, each reader discovers the black bars on its own
            int half = (int) (us / 1_500_000 & 1); for (int h = 0; h < 2; h++) { screenSq[h] *= 0.998; for (int d = 0; d < STEPS; d++) { crossP[h][d] *= 0.998; earlySq[h][d] *= 0.998; } }
            int rounds = (int) Math.max(1, Math.min(steps, nP - STEPS - 6)); double share = 1. / rounds;      // at the rate of a film, one line is worth 2 or 3 lags: look at them all, otherwise the measure leans to one side
            for (int n = nP - rounds; n < nP; n++) for (int c = 0; c < v.length; c++) for (int k = 0; k < 3; k++) {
                double e = denoise(meanP[n & 63][c][k] - meanP[(n - 6) & 63][c][k]); screenSq[half] += e * e * share;  // change over 0.1 s
                for (int d = 0; d < STEPS; d++) { double a = denoise(earlyP[(n - d) & 63][c][k] - earlyP[(n - 6 - d) & 63][c][k]); crossP[half][d] += a * e * share; earlySq[half][d] += a * a * share; }
            }
            int d = 0; for (int i = 1; i < STEPS; i++) if (matchP(i) > matchP(d)) d = i;
            double total = screenSq[0] + screenSq[1]; if (total > MOTION) { if (matchP(d) > 0.5) {
                double seen = Math.max(0, step * (d + subStep(d) - 1) - lateBy); boolean jump = Math.abs(seen - delay) > step; proven = true;      // - 1: the average of the screen is one image late
                if (total > 10 * MOTION && matchP(d) - Math.max(matchP(Math.max(0, d - 3)), matchP(Math.min(STEPS - 1, d + 3))) > SHARP && (!jump || confirmed(d, Math.min(STEPS - 1, (int) Math.round((delay + lateBy) / step) + 1)))) {
                    measured = true; updates = jump ? 0 : updates + 1; delay += (seen - delay) * (jump ? 1 : Math.max(0.005, 1 / (20. + updates)));      // the true one does not change during a video: an average that gets steadier and steadier. In a game, without sharp cuts, each measure is off by 10 to 20 ms
                    lag = (int) Math.min(STEPS - 1, Math.round(delay / step)); if (frameMs > 0) known[slot(frameMs)] = delay;
                } } else if (matchP(d) < (film ? 0.2 : 0.35) && total > 40 * MOTION && proven) { proven = false; disputedSince = nano; } }       // other source, menu. At 24 images per second, the right video can drop to 0.30; another one never exceeds 0.14
        }
        if (gapP == null || gapP.length != v.length) gapP = new double[v.length][3];
        if (noise.length != v.length) noise = new double[v.length];
        int here = lag + age; if (nP < here + 4) return true;
        double[][] images = new double[v.length][];                                    // those the screen is showing
        double gap = 0; boolean learnedNow = false;
        // a cut the early read got wrong (only part of the picture), or that the TV converts differently: the true color is on the screen, we rally to it at once instead of in 0.15 s. If only the screen moves, it is a menu
        if (nP > here + 6 && jumps(screen, screenP[(nP - 5) & 63], 0.10) > 2 && jumps(earlyP[(nP - 1 - Math.max(0, here - 2)) & 63], earlyP[(nP - 6 - here) & 63], 0.05) > 1) cutNano = nano;
        for (int c = 0; c < v.length; c++) {
            double[] best = null; double worst = 9, near = 9;                                    // within two images: otherwise each cut would leave a wrong tint
            for (int i = measured ? Math.max(0, here - 2) : 0; i <= (measured ? here + 2 : Math.min(STEPS, nP) - 1); i++) { double[] q = earlyP[(nP - 1 - i) & 63][c]; double e = 0; for (int k = 0; k < 3; k++) e = Math.max(e, Math.abs(screen[c][k] - conv(q, k) - gapP[c][k])); if (e < worst) { worst = e; best = q; } if (Math.abs(i - here) < 3) near = Math.min(near, e); }
            for (int k = 0; k < 3; k++) gapP[c][k] += (screen[c][k] - conv(best, k) - gapP[c][k]) * (worst > 0.03 && nano - cutNano < 250_000_000L ? 1 : film ? 1 - Math.pow(1 - 0.105, steps) : 0.105);      // 0.15 s
            images[c] = best; boolean moves = false; if (nP > 7) for (int k = 0; k < 3; k++) moves |= denoise(screen[c][k] - screenP[(nP - 7) & 63][c][k]) != 0;
            if (moves && errN > 0.03) { learn(best, screen[c]); learnedNow = true; }                                       // a still image teaches nothing, and when paused a menu darkens it: the conversion would be wrong on resuming
            gap += worst / v.length; noise[c] += ((near < 9 ? near : worst) - noise[c]) * (1 - Math.pow(1 - 1 / 60., Math.max(1, steps)));      // 1 s. At the expected moment only: before the delay is measured, the closest of all the images always looks alike, and the error would seem to be zero
        }
        if (learnedNow) solve(); choose(images, nP < here + 10 ? 1 : 0.033);
        doubt = Math.max(0, doubt + gap - 0.06); if (doubt > 1) { agreed = Math.min(agreed, -6); doubt = 1; choose(images, 1); } else if (gap < 0.10) agreed++;      // the screen shows something else than expected (a gap of 0.2 is enough): it will take 0.2 s without a mistake to trust it again
        return true;
    }
    private double[] noise = {};                                                         // usual error of the early read, per light, even after correction: a few badly spread points (target)
    private final double[] gaps = new double[7]; private double frameMs; private int sentIndex = -1;                                     // gaps: the latest ones, between two reads, and frameMs: the duration of an image of the video, in ms; sentIndex: the last one sent to the lights
    /** One more image, readMs after the last one. From the second one of a video, its rate gives the delay the TV had last time: right at once, without waiting for the measure. Until then, a single image: we do not know when it will be shown (target) */
    private void newImage(double readMs) {
        if (frameMs == 0) Arrays.fill(gaps, 9999); System.arraycopy(gaps, 0, gaps, 1, 6); gaps[0] = readMs;
        double[] e = gaps.clone(); Arrays.sort(e); int i = 0; while (i < 2 && e[i] < 14 && e[i + 1] < 9999) i++;      // the shortest of the last seven: the reader skips images, above all at the start. Less than 14 ms: a wrong one, unless there are three (120 images per second)
        double r = e[i] > 75 ? e[i] / 2 : e[i], times = r / frameMs;                     // more than 75 ms: it only reads every other image of the film
        boolean fresh = times < 0.85 || times > 1.15 && (frameMs < 14 || Math.abs(times - Math.rint(times)) > 0.07);      // two or three times longer: skipped images, not a slower video
        if (fresh && frameMs > 0) { forget(); firstP = earlyNano; }      // another video, without an interruption: the matches of the first one say nothing about its delay
        if (fresh) { updates = 0; frameMs = r; delay = known[slot(r)] > 0 ? known[slot(r)] : usualDelay((int) Math.round(r), kind); } else if (Math.abs(readMs - frameMs) < 0.15 * frameMs) frameMs += (readMs - frameMs) * 0.03;
        // an exact fraction of the image: with 1/60 s for all, a film makes 2.5 of them, rounded at random, and the delay wandered by 15 ms (seen on the TV)
        step = 1000 * frameMs / Math.max(1, Math.round(1000 * frameMs / FRAME - 0.1)); lag = (int) Math.min(STEPS - 1, Math.round(delay / step));
    }
    /** The peak of the match falls between two lags: the parabola through its neighbors tells where, from -0.5 to 0.5. */
    private double subStep(int d) { if (d == 0 || d == STEPS - 1) return 0; double a = matchP(d - 1), b = matchP(d), c = matchP(d + 1), e = a - 2 * b + c; return e < 0 ? Math.max(-0.5, Math.min(0.5, 0.5 * (a - c) / e)) : 0; }
    private long cutNano = -1_000_000_000L;                                              // last cut seen both on the screen and early
    private static int jumps(double[][] a, double[][] b, double s) { int n = 0; for (int c = 0; c < a.length; c++) { double d = 0; for (int k = 0; k < 3; k++) d = Math.max(d, Math.abs(a[c][k] - b[c][k])); if (d > s) n++; } return n; }      // lights that changed by more than s
    private static final double MOTION = 0.05;                                       // enough change to judge
    private static final double SHARP = 0.20;                                           // by how much the best lag must exceed its neighbors, 50 ms away: 0.5 for a cut, 0 for a slow scene, where they are all alike. 0.20: the fewest mistakes on 166 videos (2026-12-28)
    private static double denoise(double v) { return Math.signum(v) * Math.max(0, Math.min(0.3, Math.abs(v) - 0.03)); }      // small changes are read noise: on a calm scene, they would pass for a disagreement. Ceiling: a very strong cut would erase all the others
    private double matchP(int d) { return (crossP[0][d] + crossP[1][d]) / Math.sqrt((screenSq[0] + screenSq[1]) * (earlySq[0][d] + earlySq[1][d]) + 1e-12); }
    /** Another delay must show up at two separate moments: the reader sometimes announces a cut one image too late, and a single one was enough to shift the lights for 20 s (Disney+, seen on the TV on 2026-12-28). d, here: the lag found, and that of the current delay. */
    private boolean confirmed(int d, int here) { for (int m = 0; m < 2; m++) { double a = crossP[m][d] / Math.sqrt(screenSq[m] * earlySq[m][d] + 1e-12); if (screenSq[m] < 5 * MOTION || a < 0.7 || a - crossP[m][here] / Math.sqrt(screenSq[m] * earlySq[m][here] + 1e-12) < SHARP / 2) return false; } return true; }
    /** Share of the early read in the colors: goes smoothly from one to the other. If the reader goes silent, its last color is still the one the screen is about to show. */
    private double trust(long nano) {
        double dt = Math.max(0, Math.min(0.1, (nano - trustNano) / 1e9)); trustNano = nano;
        return trust = proven && !small && agreed >= TRUSTED && nano - earlyNano < 70_000_000L ? Math.min(1, trust + dt / 0.08) : Math.max(0, trust - dt / 0.12);
    }
    /** Lead of the early read over the screen, in ms; -1 if it is not in use. */
    public synchronized int leadMs(long nano) { return trust(nano) > 0 ? (int) Math.round(delay / 1000) : -1; }
    /** Why it is not in use, for the log. */
    public synchronized String whyPaused(long nano) {
        if (nano - earlyNano > 60_000_000L) return "no more images"; if (small) return "preview in a menu"; if (proven) return "the screen has other colors";
        int d = 0; for (int i = 1; i < STEPS; i++) if (matchP(i) > matchP(d)) d = i; return String.format(java.util.Locale.ROOT, "the screen moves differently (motion %.1f, match %.2f at %d images)", screenSq[0] + screenSq[1], matchP(d), d);
    }
    /** The screen moves, but the early read does not look like it: last resort, restart the reader. */
    public synchronized boolean earlyLost(long nano) { return !proven && nano - disputedSince > 8_000_000_000L; }
    // The bridge applies a color as soon as it gets it: it must wait here, otherwise the lights run ahead of the screen by the whole lead of the read (~90 ms on YouTube, 174 ms on a film at 24 images per second)
    // shortcut: tuned on an iPhone slow-motion video in film mode only (2026-12-27, 6 cuts, 90 ms and the former count in images: 14 ms after the screen on average). 75 ms with the true times gives the same moment, within 15 ms, for all rates; film it again if a shift shows up (SyncService.onStartCommand)
    static final int LIGHT_LEAD = 75; public volatile int lightLead = LIGHT_LEAD;      // ms between sending a color and seeing it on the lights
    /** When to tell the lights about this image so that they change with the screen, in nanoTime. */
    private long departure(int i) { return earlyNano + (timeP[i & 63] - earlyUs) * 1000 + (long) (delay * 1000) - lightLead * 1_000_000L; }
    /** Images still to wait; 0 if the read does not have enough lead. */
    private int framesToWait(long nano) { int r = 0; while (r < Math.min(nP, 60) - 1 && departure(nP - 1 - r) > nano + 1_500_000) r++; return r; }
    private double[][] target(long nano) {
        double f = trust(nano); int r = framesToWait(nano); sentIndex = nP - 1 - r; if (f <= 0 || nP == 0 || frameMs == 0 || departure(sentIndex) > nano + 1_500_000 || gapP == null || gapP.length != screen.length) return screen;
        double[][] v = earlyP[(nP - 1 - r) & 63], o = new double[v.length][3];
        // Early, a light at the top only has about fifteen points: on black and white end credits, their average varies by 10% for no reason, and the light swung from 7 to 94% (seen on the TV on 2026-12-28).
        // An announced change that does not clearly exceed the usual error of its light is therefore only partly followed. A cut does exceed it: on 3,400 real changes, the moment does not move
        for (int c = 0; c < o.length; c++) {
            double m = 0, margin = 8 * (noise[c] - 0.01); for (int k = 0; k < 3; k++) { o[c][k] = clamp(conv(v[c], k) + gapP[c][k]) - screen[c][k]; m = Math.max(m, Math.abs(o[c][k])); }
            double share = m < margin ? m * m / (margin * margin) : 1; for (int k = 0; k < 3; k++) o[c][k] = screen[c][k] + f * share * o[c][k];
        }
        return o;
    }
    /** Waits for the next color to send: the exact time of the next image when the early read has already seen it, 16 to 22 ms otherwise. */
    public synchronized void awaitNext() {
        long end = System.nanoTime() + (trust > 0 ? 22_000_000L : 16_000_000L);
        for (long here; (here = System.nanoTime()) < end; ) {
            long goal = trust > 0 && sentIndex >= 0 && sentIndex + 1 < nP ? Math.max(sentNano + 5_000_000L, Math.min(end, departure(sentIndex + 1))) : end; if (goal <= here) break;      // never two sends less than 5 ms apart
            try { wait((goal - here) / 1_000_000L, (int) ((goal - here) % 1_000_000L)); } catch (InterruptedException e) { return; }
        }
        sentNano = System.nanoTime();
    }
    private long sentNano;

    // --- colors of the lights, computed in integers ---
    /** The seven styles, in the order of the menu: contrast, share of the luma, saturation (dark, bright), threshold of dark areas, floor, then speeds, as ranks in SPEEDS: luma and color going up, luma and color going down. */
    static final int[][] STYLES = {
        {140,  85, 50,  64, 10000, 3000,  7, 10,  9, 10}, {150, 100, 50,  64, 50000,  100,  7, 10,  9, 10}, {170, 128, 56,  80, 38000,  600,  8, 11, 10, 11}, {255, 128, 96, 128,  9800, 6000,  8, 11, 10, 11},
        {150, 128, 50,  80, 50000,    0, 14, 13, 14, 13}, {100,  50, 35,  50, 16000, 7000,  4,  7,  5,  7}, {110,   0, 40,  55, 16000,  110,  0,  8,  4,  8}};
    private static final int[] SPEEDS = {16, 32, 43, 64, 85, 128, 171, 256, 341, 410, 512, 683, 1024, 1365, 2048, 4096};      // share of the way covered in 20 ms, out of 4096
    private static final int WHITE = 65280;
    private static int clamp(int v, int a, int b) { return Math.max(a, Math.min(b, v)); }
    private static int strongest(int[] c) { return Math.max(c[0], Math.max(c[1], c[2])); }
    private static int luma(int[] c) { return 0x2646 * c[0] + 0x4B23 * c[1] + 0xE98 * c[2] + 16384 >> 15; }
    /** 0 to 256: light skin color, boosted less than the others. */
    private static int skin(int[] c, int y) {
        int u = -0x1598 * c[0] - 0x2A68 * c[1] + 16384 * c[2] + 16384 >> 15, v = 16384 * c[0] - 0x3598 * c[1] - 0xA68 * c[2] + 16384 >> 15;
        return (y >= 40960 && y < 49152 ? 256 - (y - 40960 >> 5) : 0) * clamp(-(u >> 5), 0, 256) * clamp(v >> 5, 0, 256) >> 16;
    }
    private static void limitToWhite(int[] c) { int m = strongest(c); if (m > WHITE) for (int k = 0; k < 3; k++) c[k] = Integer.divideUnsigned(c[k] * 0x3FC0, m >> 2); }
    /** Color of the picture, as a code 0..WHITE -> light of the lamp, 0..WHITE: contrast, squaring, saturation, dark areas. */
    static int[] light(int[] image, int[] p, int floor) {
        int[] c = image.clone();
        int y = luma(c), f = skin(c, y), g = (y > 0 ? ((128 - p[1]) * WHITE + p[1] * y >> 7) * 64 / y : 64) * p[0] / 64;
        if (g > 64) g = (256 - f) * g + f * (64 + ((g - 64) * (p[0] + 1) >> 8)) >> 8;
        for (int k = 0; k < 3; k++) c[k] = c[k] * Math.min(255, g) >> 6;
        limitToWhite(c);
        for (int k = 0; k < 3; k++) c[k] = (c[k] * c[k] >>> 16) * 0x8081 >> 15;
        y = luma(c); f = skin(c, y); int s = Math.min(p[3], p[2] + (510 * (p[3] - p[2]) >> 8)), low = 0;
        if (s > 64 && p[3] < 128) s = (256 - f) * s + 64 * f >> 8;
        for (int k = 0; k < 3; k++) { c[k] = s * c[k] + (64 - s) * y >> 6; low = Math.min(low, c[k]); }
        for (int k = 0; k < 3; k++) c[k] -= low;
        limitToWhite(c);
        int m = strongest(c); if (m < p[4]) { int share = m * 4096 / p[4]; for (int k = 0; k < 3; k++) c[k] = c[k] * share + floor * (4096 - share) >> 12; }
        return c;
    }
    // The TV converts the colors of the video for its panel, richer than the standard: a pure red becomes a less pure code there. The lights expect the color of the video: reverse conversion, in linear light. Measured on a test pattern and two videos (2026-12-27); grays do not change
    // shortcut: specific to this TV; also applied to menus, which the TV does not convert (3% too vivid at most); measure again on another model
    private static final double[][] PANEL = {{1.154, -.155, .001}, {-.037, 1.028, .009}, {-.006, -.026, 1.032}};
    private static int[] video(double[] c) {
        double[] l = new double[3]; int[] o = new int[3]; for (int k = 0; k < 3; k++) l[k] = Math.pow(c[k], 2.2);
        for (int k = 0; k < 3; k++) o[k] = (int) Math.round(Math.pow(clamp(PANEL[k][0] * l[0] + PANEL[k][1] * l[1] + PANEL[k][2] * l[2]), 1 / 2.2) * WHITE);
        return o;
    }
    private static double[] yuv(double r, double g, double b) { return new double[]{(0x4C9 * r + 0x964 * g + 0x1D3 * b) / 4096, (-0x2B3 * r - 0x54D * g + 2048 * b) / 4096, (2048 * r - 0x6B3 * g - 0x14D * b) / 4096}; }
    private final double[][] tracked = new double[64][3], sent = new double[64][3]; private final boolean[] litUp = new boolean[64];      // tracked: current color of each light, in linear light (luma, two colors); sent: the last one sent
    /** The fade, luma and color apart, whatever the pace of the sends; then the square root: the bridge expects a screen code, not linear light.
     * Full black = light off: the floor (a glow in the dark, in six styles) fades out below 8/255, and a tiny light is cut. */
    private double[][] renderImage(double[][] picture, double dt) {
        int[] p = STYLES[style]; double[][] out = new double[picture.length][3];
        for (int i = 0; i < out.length; i++) {
            int[] v = video(picture[i]), l = light(v, p, (int) (p[5] * clamp((strongest(v) / 256. - 2.5) / 5.5)));
            double[] goal = yuv(l[0], l[1], l[2]), e = tracked[i];
            for (int k = 0; k < 3; k++) e[k] += (goal[k] - e[k]) * (1 - Math.pow(1 - SPEEDS[p[(goal[k] > e[k] ? 6 : 8) + (k > 0 ? 1 : 0)]] / 4096., dt / 0.02));
            double[] c = {e[0] + 0x166E * e[2] / 4096, e[0] - (0x582 * e[1] + 0xB6E * e[2]) / 4096, e[0] + 0x1C5A * e[1] / 4096};
            litUp[i] = Math.max(c[0], Math.max(c[1], c[2])) > (litUp[i] ? 9 : 25);      // 3 and 5/255 as a code: two thresholds, otherwise it would flicker between the two
            for (int k = 0; k < 3; k++) sent[i][k] = out[i][k] = litUp[i] ? Math.sqrt(clamp(c[k] / WHITE)) * gain : 0;
        }
        return out;
    }

    /** Nothing to read: these fixed colors (0 to 255, from left to right), or black if null. */
    public synchronized void still(int[][] rgb) { idle = rgb; }
    private int[][] idle;
    /** Colors 0..1 of the lights. x: place of each one, 0 on the left, 1 on the right. dt = time elapsed since the last send. */
    public synchronized double[][] render(double[] x, double dt, long nano) {
        if (byPixels(nano) && screen.length == x.length) return renderImage(target(nano), dt);
        double[][] o = new double[x.length][3]; if (idle != null) for (int c = 0; c < o.length; c++) for (int k = 0; k < 3; k++) o[c][k] = idle[(int) Math.round(clamp(x[c]) * (idle.length - 1))][k] / 255.;
        return renderImage(o, dt);
    }
    public synchronized String state() {
        StringBuilder b = new StringBuilder();
        double[][] z = screen == null ? new double[0][] : target(System.nanoTime());
        for (double[] p : z) b.append(String.format(Locale.ROOT, "%.0f,%.0f,%.0f ", p[0] * 255, p[1] * 255, p[2] * 255));
        b.append("-> "); for (int i = 0; i < z.length; i++) b.append(String.format(Locale.ROOT, "%.0f,%.0f,%.0f ", sent[i][0] * 255, sent[i][1] * 255, sent[i][2] * 255));      // what the lights receive
        return b.toString();
    }

    /** HueStream v2 packet. chans = ids, rgb = colors 0..1, sent on 16 bits. */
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

    // --- self-test (on a computer) ---
    private static String lineP(double v) { return String.format("%04x", (int) (clamp(v) * 65280)).repeat(27); }
    public static void main(String[] a) {
        // colors of the styles, references: style, color of the picture, expected light
        for (int[] t : new int[][]{{0, 51200, 12800, 5120, 65280, 4079, 652}, {1, 0, 0, 0, 100, 100, 100}, {3, 7680, 20480, 40960, 0, 14535, 65280}, {3, 52000, 44000, 38000, 65281, 34881, 15405}, {4, 51200, 12800, 5120, 65280, 3461, 0}, {4, 512, 512, 512, 0, 0, 0}, {5, 46080, 35840, 30720, 61064, 40915, 32730}, {6, 2560, 1280, 640, 234, 140, 116}})
            assert Arrays.equals(light(new int[]{t[1], t[2], t[3]}, STYLES[t[0]], STYLES[t[0]][5]), new int[]{t[4], t[5], t[6]}) : Arrays.toString(t);
        // full black, or nearly (the screen often gives 1 or 2/255 for black): lights off for good, in every style; a gray stays neutral, and the light comes back
        for (int st = 0; st < 7; st++) for (double night = 0; night < 3; night += 1.2) {
            HueEngine nc = new HueEngine(); nc.style = st; long tn = 1_000_000_000L; double[][] on = null; int offAt = -1;
            for (int i = 0; i < 1500; i++) {
                tn += 16_683_000L; nc.pixels("P 1 " + lineP(i < 600 || i >= 1440 ? .5 : night / 255), tn); on = nc.render(new double[9], .016683, tn);
                for (double[] c9 : on) assert Math.abs(c9[0] - c9[1]) < .002 && Math.abs(c9[1] - c9[2]) < .002 : st + " " + Arrays.toString(c9);
                if (i == 599 || i == 1499) assert on[4][0] > .3 : st + " " + i + " " + on[4][0]; if (i > 600 && offAt < 0 && on[4][0] == 0) offAt = i - 600; if (offAt >= 0 && i < 1440) assert on[4][0] == 0 : i;
            }
            assert offAt > 0 && offAt < (st == 4 ? 20 : 600) : st + " " + night + " " + offAt;
            if (night == 0) System.out.println("full black, style " + (st + 1) + ": lights off in " + Math.round(offAt * 16.683) + " ms");
        }
        // edges: light strip around the TV + bars on the sides
        for (double[] t : new double[][]{{-.4, -.4, 0, 128, 40, 255}, {-.4, 0, 0, 0, 40, 128}, {-.4, .4, 0, 0, 85, 38}, {0, .4, 85, 0, 170, 38}, {.4, .4, 170, 0, 255, 38}, {.4, 0, 215, 0, 255, 128},      // strip: bottom left, top left, top at the left, center, right, top right
                {.75, 0, 215, 64, 255, 191}, {-.5, -.8, 0, 128, 40, 255}, {.5, -.8, 215, 128, 255, 255}, {0, -.8, 85, 217, 170, 255}})                                                           // light placed on the right, at mid-height; bars: like the bottom of the strip; below the screen: the bottom
            assert Arrays.equals(edge(t[0], t[1]), new int[]{(int) t[2], (int) t[3], (int) t[4], (int) t[5]}) : t[0] + " " + t[1] + " " + Arrays.toString(edge(t[0], t[1]));

        // packet: header + 1 channel on 16 bits
        byte[] pk = packet("x".repeat(36), new int[]{3}, new double[][]{{1, 0, 0}});
        assert pk.length == 16 + 36 + 7 && pk[9] == 2 && (pk[52] & 0xff) == 3 && (pk[53] & 0xff) == 255 && (pk[54] & 0xff) == 255;

        HueEngine next = null;
        // lead of the pixel monitor: lag found by itself, colors early and with the tint of the screen; interruptions, skipped images, video at 120 Hz; dropped if it no longer looks like the screen
        HueEngine ap = new HueEngine(); Random ha = new Random(4); long ta = 1_000_000_000_000L, ua = 5_000_000; double[] scenes = new double[4000]; for (int i = 1; i < 4000; i++) scenes[i] = i % 40 == 0 ? ha.nextDouble() * 0.8 : scenes[i - 1];
        double largestStep = 0; double[][] beforeP = null;
        for (int i = 10; i < 2400; i++) {
            ta += 16_683_000L; ua += 16_683; boolean hole = i > 1000 && i < 1020, checking = i % 97 < 2, menu = i > 1500 && i < 1560;       // hole: the reader is locking on again; checking: it checks itself; menu: the screen shows something else
            assert ap.pixels("P 1 " + lineP(menu ? 1 - scenes[i] : scenes[i - 7] + 0.05), ta) && ap.early("C", ta) && !ap.early("A 1 12", ta) && !ap.early("A x " + lineP(0), ta) && !ap.early("error", ta);
            if (i > 1800) assert ap.early("A " + (ua - 8341) + " " + lineP(scenes[i]), ta);                                          // video at 120 Hz: one more line per image, 8 ms earlier; another rate, so the delay is measured again, as soon as two separate cuts confirm it
            if (!hole && !checking) assert ap.early("A " + ua + " " + lineP(scenes[i]), ta);
            int av = ap.leadMs(ta); double[][] cp = ap.target(ta);
            if (i > 300 && !hole && !(i >= 1020 && i < 1040) && !(i >= 1500 && i < 1640) && !(i > 1800 && i < 2000)) { assert Math.abs(av - (i > 1800 ? 125 : 117)) < 6 && !ap.earlyLost(ta) : i + " " + av; if (i % 40 > 30 && !checking) assert Math.abs(cp[4][1] - scenes[i] - 0.05) < 0.01 : i + " " + cp[4][1] + " " + scenes[i]; }
            if (i == 1015 || i == 1540) assert av < 0 : i; if (i == 1040) assert Math.abs(av - 117) < 6;                                              // cut within 0.25 s, back 0.3 s after the reader returns
            if (hole && beforeP != null && i % 40 > 5) largestStep = Math.max(largestStep, Math.abs(cp[4][1] - beforeP[4][1])); beforeP = cp;
        }
        assert largestStep < 0.2 : largestStep;
        for (int i = 2400; i < 3999; i++) { ta += 16_683_000L; ua += 16_683; ap.pixels("P 1 " + lineP(scenes[i - 7]), ta); ap.early("A " + ua + " " + lineP(scenes[3999 - i]), ta); ap.leadMs(ta); }
        assert ap.leadMs(ta) < 0 && ap.earlyLost(ta) && ap.target(ta) == ap.screen; ap.earlyStart(); assert !ap.earlyLost(ta);
        // the lights are told LIGHT_LEAD before the screen, within half an image, whether the read has 7 images of lead (video at 60 images per second) or 11 (film at 24); at the start of a video, not before either
        for (int d = 7; d <= 11; d += 4) {
            HueEngine re = new HueEngine(); re.earlyStart(); Arrays.fill(re.known, d * FRAME); int r = (int) Math.ceil(d - (LIGHT_LEAD + 1.5) / 16.683), seenCount = 0;
            for (int i = 20; i < 1200; i++) {
                ta += 16_683_000L; ua += 16_683; re.pixels("P 1 " + lineP(scenes[i - d]), ta); if (d == 7 || i % 5 == 0 || i % 5 == 3) re.early("A " + ua + " " + lineP(scenes[i]), ta);
                re.leadMs(ta); double[][] c1 = re.target(ta); if (i < 20 + r) assert c1 == re.screen : d + " " + i; else if (i > 40) assert Math.abs(c1[4][1] - scenes[i - r]) < .01 : d + " " + i + " " + c1[4][1] + " " + scenes[i - r]; if (i > 40 && scenes[i - r] != scenes[i - d]) seenCount++;
            }
            assert seenCount > 100 && re.lag == d : seenCount + " " + re.lag; assert Math.abs(re.delay - d * FRAME) < 3000 : re.delay; re.lightLead = 500; assert re.framesToWait(ta) == 0;      // lights slower than the lead: right away
        }
        // one cut out of five badly read: the early read only shows 45% of it, then drags; the lights still finish with the screen, within 4 images
        HueEngine cutTest = new HueEngine(); cutTest.earlyStart(); Arrays.fill(cutTest.known, 11 * FRAME); double smeared = 0;
        for (int i = 20; i < 1200; i++) {
            ta += 16_683_000L; ua += 16_683; smeared += (scenes[i] - smeared) * (i / 40 % 5 != 4 ? 1 : i % 40 == 0 ? .45 : .02); cutTest.pixels("P 1 " + lineP(scenes[i - 11]), ta); if (i % 5 == 0 || i % 5 == 3) cutTest.early("A " + ua + " " + lineP(smeared), ta);
            cutTest.leadMs(ta); double c2 = cutTest.target(ta)[4][1]; if (i > 100 && i % 40 > 14) assert Math.abs(c2 - scenes[i - 11]) < .08 : i + " " + c2 + " " + scenes[i - 11];
        }
        // film at 24 images per second: read with fewer points, the early read only partly looks like the screen, and is still used; another video is ruled out
        for (int other = 0; other < 2; other++) {
            HueEngine fi = new HueEngine(); Random hf = new Random(7); double[][] b = new double[3][3000]; for (double[] x : b) for (int i = 1; i < 3000; i++) x[i] = i % 7 == 0 ? hf.nextDouble() * 0.12 - 0.06 : x[i - 1]; int cutCount = 0;
            for (int i = 20; i < 3000; i++) {
                ta += 16_683_000L; ua += 16_683; fi.pixels("P 1 " + lineP(.4 + .75 * b[0][i - 10] + b[1][i]), ta);
                if (i % 5 == 0 || i % 5 == 3) fi.early("A " + ua + " " + lineP(.4 + .75 * b[other * 2][i] + b[2][i]), ta);      // an image of the film lasts 2 or 3 images of the screen
                if (fi.leadMs(ta) < 0 && i > 300) cutCount++;
            }
            assert other == 0 ? cutCount == 0 : cutCount > 1500 : other + " " + cutCount;
        }
        // and its tint catches up with that of the screen as fast as at 60 images per second: 0.3 s is enough
        HueEngine tint = new HueEngine(); for (int i = 0; i < 138; i++) { ta += 16_683_000L; ua += 16_683; tint.pixels("P 1 " + lineP(i < 120 ? .4 : .45), ta); if (i % 5 == 0 || i % 5 == 3) tint.early("A " + ua + " " + lineP(.4), ta); tint.leadMs(ta); }
        assert tint.leadMs(ta) >= 0 && tint.target(ta) != tint.screen && tint.target(ta)[0][1] > .44 : tint.leadMs(ta) + " " + tint.target(ta)[0][1];
        // YouTube or Netflix opening: 3 s after the start, an animated menu hides the video for 6 s. The reader is not restarted (3 s lost), and the early read is used from the next video on
        HueEngine menuTest = new HueEngine(); int back = -1;
        for (int i = 10; i < 760; i++) {
            ta += 16_683_000L; ua += 16_683; boolean menu = i >= 200 && i < 560, silent = i >= 500 && i < 560;
            menuTest.pixels("P 1 " + lineP(menu ? .4 + .35 * Math.sin(i / 8.) : scenes[i - 7]), ta); if (!silent) menuTest.early("A " + ua + " " + lineP(scenes[i]), ta); int av = menuTest.leadMs(ta);
            assert !menuTest.earlyLost(ta) : i; if (i == 480) assert av < 0; if (i >= 560 && av >= 0 && back < 0) back = i - 560;
        }
        assert back >= 0 && back <= 20 : back;
        // the TV tells where the video is shown: a preview in a menu does not color the lights, nor does the next one; a real video is used as soon as it is shown, whatever the disagreement before
        HueEngine placeTest = new HueEngine(); int[] previews = new int[2]; back = -1;
        for (int i = 10; i < 900; i++) {
            ta += 16_683_000L; ua += 16_683; int startV = i < 200 ? 10 : i < 400 ? 260 : i < 600 ? 460 : 660; boolean full = startV == 10 || startV == 660, closing = i >= 400 && i < 440;      // closing: the preview goes off, its read goes on a little
            placeTest.pixels("P 1 " + lineP(full && i >= startV + 7 ? scenes[i - 7] : .1), ta); if (i >= startV || closing) { if (i == startV || i == 400) placeTest.place(0, 0); if (i == startV + 5) placeTest.place(full ? 2 : 1, 0); placeTest.early("A " + ua + " " + lineP(full ? scenes[i] : .4), ta); }
            int av = placeTest.leadMs(ta); if (!full && av >= 0 && (i >= startV || closing)) previews[startV == 260 ? 0 : 1]++; if (startV == 660 && i >= 660) { if (av >= 0 && back < 0) back = i - 660; if (back >= 0) assert av >= 0 : i; }
        }
        assert previews[0] <= 14 && previews[1] == 0 && back >= 0 && back <= 6 : previews[0] + " " + previews[1] + " " + back;
        placeTest.place(1, 0); placeTest.place(0, 0); for (int i = 900; i < 1200; i++) { ta += 16_683_000L; ua += 16_683; placeTest.pixels("P 1 " + lineP(scenes[i - 7]), ta); placeTest.early("A " + ua + " " + lineP(scenes[i]), ta); int av = placeTest.leadMs(ta); assert i < 910 || i > 1000 || av < 0 : i; }
        assert placeTest.leadMs(ta) >= 0;                                                     // the place stays unknown (other source?): the early read ends up being used
        // a video with black bars follows another: the screen finds the bars 0.2 s after the early read. These two jumps say nothing about the delay of the screen: the lead stays right, and does not doubt at the next cuts
        HueEngine bn = new HueEngine();
        for (int i = 10; i < 1000; i++) {
            ta += 16_683_000L; ua += 16_683; double va = i >= 460 && i < 560 ? .6 : scenes[i], ve = i >= 465 && i < 565 ? .6 : scenes[i - 5];
            bn.pixels("P 1 " + lineP(i >= 465 && i < 483 ? ve / 2 : ve).substring(0, 36) + lineP(ve).substring(36), ta); if (i < 400 || i >= 460) bn.early("A " + ua + " " + lineP(i >= 460 && i < 466 ? va / 2 : va).substring(0, 36) + lineP(va).substring(36), ta);
            int av = bn.leadMs(ta); if (i > 300 && i < 400 || i >= 500) assert Math.abs(av - 83) < 6 : i + " " + av;
        }
        // HDR: the TV changes the colors between the early read and the screen; the conversion is learned, the early read is never cut and announces the right color
        HueEngine hc = new HueEngine(); double[][] truth = {{1.5, -.4, 0, -.05}, {-.15, 1.3, 0, -.05}, {0, -.1, 1.25, -.05}}; double[][][] film = new double[1800][9][3]; double worstC = 0;
        for (int i = 0; i < 1800; i++) for (int z = 0; z < 9; z++) for (int k = 0; k < 3; k++) film[i][z][k] = i % 40 == 0 ? .1 + .6 * ha.nextDouble() : i == 0 ? 0 : film[i - 1][z][k];
        for (int i = 5; i < 1800; i++) {
            ta += 16_683_000L; ua += 16_683; StringBuilder av = new StringBuilder(), ec = new StringBuilder(); double[] expected = new double[27];
            for (int z = 0; z < 9; z++) for (int k = 0; k < 3; k++) {
                av.append(String.format("%04x", Math.round(film[i][z][k] * 65280)));
                for (int e2 = 0; e2 < 2; e2++) { double[] x = film[e2 == 0 ? i - 5 : i][z]; double y = clamp(truth[k][0] * x[0] + truth[k][1] * x[1] + truth[k][2] * x[2] + truth[k][3]); if (e2 == 0) ec.append(String.format("%04x", Math.round(y * 65280))); else expected[z * 3 + k] = y; }
            }
            assert hc.pixels("P 1 " + ec, ta) && hc.early("A " + ua + " " + av, ta); int a2 = hc.leadMs(ta);
            if (i > 1200) { assert Math.abs(a2 - 83) < 6 : i + " " + a2; double[][] c2 = hc.target(ta); for (int j = 0; j < 27; j++) worstC += Math.abs(c2[j / 3][j % 3] - expected[j]) / 27 / 599; }
        }
        assert worstC < 0.03 : worstC;
        // the next video, in the same colors: the early read is used from its first line, with the right tint. Then a pause darkened by a menu: on resuming, the early read is back in less than 0.3 s
        for (int attempt = 0; attempt < 3; attempt++) {
            if (attempt == 0) hc.earlyStart(); else ua += 2_000_000; ta += 2_000_000_000L; int lost = 0, startP = 0; double worstD = 0;
            for (int i = 5; i < 900; i++) {
                ta += 16_683_000L; ua += 16_683; StringBuilder av = new StringBuilder(), ec = new StringBuilder(); boolean pause = attempt == 2 && i > 300 && i < 700; int fi = pause ? 300 : i > 699 && attempt == 2 ? i - 400 : i; double[] expected = new double[27];
                for (int z = 0; z < 9; z++) for (int k = 0; k < 3; k++) {
                    av.append(String.format("%04x", Math.round(film[fi][z][k] * 65280)));
                    for (int e2 = 0; e2 < 2; e2++) { double[] x = film[e2 == 0 ? Math.max(0, pause && i > 305 ? 300 : fi - 5) : fi][z]; double y = clamp(truth[k][0] * x[0] + truth[k][1] * x[1] + truth[k][2] * x[2] + truth[k][3]); if (e2 == 0) ec.append(String.format("%04x", Math.round(y * (pause && i > 305 ? .5 : 1) * 65280))); else expected[z * 3 + k] = y; }
                }
                assert hc.pixels("P 1 " + ec, ta) && hc.early("A " + ua + " " + av, ta); int a2 = hc.leadMs(ta);
                if (i == 10) { double[][] c2 = hc.target(ta); for (int j = 0; j < 27; j++) worstD += Math.abs(c2[j / 3][j % 3] - expected[j]) / 27; }
                if (attempt < 2 && a2 < 0) lost++; if (attempt == 2 && i >= 700 && a2 < 0) lost++;
            }
            assert worstD < 0.04 && lost <= (attempt < 2 ? 0 : 18) : attempt + " " + worstD + " " + lost;
        }
        // the true delay of the TV, in ms, whatever the rate of the video: a cut leaves LIGHT_LEAD before the screen, within 9 ms (one round of sending), at 24, 25, 30, 50 and 60 images per second; and the next video, at the same rate, is right from its start
        for (double[] rate : new double[][]{{41.708, 200}, {40, 196}, {33.367, 130}, {20, 137}, {16.683, 104}, {16.683, 84}, {41.708, 163, 1}, {41.708, 154, 1}, {41.708, 172, 1}, {40, 158, 1}}) for (int times = 0; times < 2; times++) {
            HueEngine vd = times == 0 ? new HueEngine() : next; next = vd; vd.earlyStart(); if (rate.length > 2) vd.place(2, 1); long tv = ta += 5_000_000_000L; double frameNs = rate[0] * 1e6, mean = 0; int cuts = 0, k = -1, seenE = 0; double beforeV = -1; Random hv = new Random(11 + times); double[] shots = new double[60]; for (int i = 0; i < 60; i++) shots[i] = (i % 2 == 0 ? .15 : .55) + .2 * hv.nextDouble();
            for (long qv = 0; qv < 24_000_000_000L; qv += 1_000_000) {
                long nv = tv + qv; int im = (int) (qv / frameNs), ie = (int) ((qv - rate[1] * 1e6) / frameNs), perShot = (int) (800 / rate[0]);
                if (qv % 8_000_000 == 0) vd.pixels("P 1 " + lineP(qv < rate[1] * 1e6 ? 0 : shots[ie / perShot % 60]), nv);
                if (im != k) { k = im; vd.early("A " + nv / 1000 + " " + lineP(shots[im / perShot % 60]), nv); }
                vd.leadMs(nv); if (qv < (times == 0 ? 9_000_000_000L : 300_000_000L)) continue;
                double cv = vd.target(nv)[4][1]; if (beforeV >= 0 && Math.abs(cv - beforeV) > .1) { double screenAt = Math.round((qv / 1e6 - rate[1]) / (perShot * rate[0]) + .4) * perShot * rate[0] + rate[1]; mean += screenAt - qv / 1e6; cuts++; } beforeV = cv;
            }
            assert cuts > 15 && Math.abs(mean / cuts - LIGHT_LEAD) < 9 : rate[0] + " ms, round " + times + " : " + cuts + " cuts, " + mean / cuts + " ms before the screen, delay " + vd.delay;
        }
        // a video that resumes on a slow scene says nothing about the delay, all its images look alike: the one from the last cuts remains (seen on the TV: 163 ms turned into 223 in a trailer, 280 in a news program, and late lights)
        HueEngine slowScene = new HueEngine(); slowScene.earlyStart(); long tl = ta += 5_000_000_000L; double worstL = 0; for (int i = 0; i < 2400; i++) {
            long ql = tl + i * 16_683_000L + (i < 600 ? 0 : 3_000_000_000L); double[] vl = new double[2]; for (int e2 = 0; e2 < 2; e2++) { int j = Math.max(0, i - e2 * 9); vl[e2] = (j < 600 ? j / 48 % 2 == 0 ? .2 : .6 : .4 + .3 * Math.sin((j - 600) / 30.)) + .008 * ha.nextGaussian(); }
            slowScene.pixels("P 1 " + lineP(vl[1]), ql); slowScene.early("A " + ql / 1000 + " " + lineP(vl[0]), ql); if (i > 500) worstL = Math.max(worstL, Math.abs(slowScene.delay - 9 * FRAME));
        }
        assert worstL < 25_000 : worstL;
        // the TV reads a film every 41.7 ms, within 0.2 ms: 2.5 images of 60 Hz, which rounding took for 2 or 3, at random. The delay wandered by 15 ms, or stayed stuck (seen on the TV: 121 ms instead of 163 during a whole video)
        for (double exact = 100; exact < 220; exact += 8) {
            HueEngine fl = new HueEngine(); fl.earlyStart(); Random hf = new Random((long) exact); double[] shots = new double[500]; for (int i = 0; i < 500; i++) shots[i] = i % 48 > 0 ? shots[i - 1] : .1 + .7 * hf.nextDouble();
            int k = 0; double hk = 0; long tf = ta += 20_000_000_000L; for (double x = 3; x < 20_000; x += 8.34) {
                while (hk <= x) { long q = tf + (long) (hk * 1e6); fl.early("A " + q / 1000 + " " + lineP(shots[k]), q); hk = ++k * 41.708 + .15 * hf.nextGaussian(); }
                fl.pixels("P 1 " + lineP(x < exact ? 0 : shots[(int) ((x - exact) / 41.708)]), tf + (long) (x * 1e6));
            }
            assert Math.abs(fl.delay / 1000 - exact) < 12 : exact + " " + fl.delay;
        }
        // the reader sometimes announces a cut one image too late: a single one, stronger than the others, must not change the delay (Disney+, seen on the TV: 143 ms instead of 174 for 20 s)
        for (double exact : new double[]{167, 174}) {
            HueEngine ta1 = new HueEngine(); ta1.earlyStart(); Random hf = new Random(3); double[] shots = new double[700]; for (int i = 0, p = 0; i < 700; i++) shots[i] = i % 40 > 0 ? shots[i - 1] : (p++ % 2 == 0 ? .3 : .45) + .05 * hf.nextDouble() + (i == 240 ? .5 : 0);
            int k = 0; long tf = ta += 20_000_000_000L; double worst = 0; for (double x = 3; x < 25_000; x += 8.34) {
                for (; k * 41.708 <= x; k++) { long q = tf + (long) (k * 41.708e6); ta1.early("A " + q / 1000 + " " + lineP(shots[k == 240 ? k - 1 : k]), q); }
                ta1.pixels("P 1 " + lineP(x < exact ? 0 : shots[(int) ((x - exact) / 41.708)]), tf + (long) (x * 1e6)); if (x > 9000) worst = Math.max(worst, Math.abs(ta1.delay / 1000 - exact));
            }
            assert worst < 15 : exact + " " + worst;
        }
        // a game on an HDMI input: right from the start, then changes that each show up one image too early or too late. The delay settles on their average, instead of following the last one (PS5, seen on the TV on 2026-12-28: 76 to 118 ms announced, for 98)
        for (int trial = 0; trial < 4; trial++) {
            HueEngine game = new HueEngine(); game.earlyStart(); Random hf = new Random(trial); int n = 7200; double[] readColor = new double[n], picture = new double[n]; double worst = 0; for (int i = 0, p = 0; i < n; i++) {
                if (i % 50 == 0) { double v = p++ % 2 == 0 ? .2 : .6; int lateBy = 6 + hf.nextInt(3) - 1; for (int j = i; j < n; j++) readColor[j] = v; for (int j = i + lateBy; j < n; j++) picture[j] = v; } }
            long tj = ta += 200_000_000_000L; for (int i = 0; i < n; i++) { long q = tj + i * 16_683_000L; if (i == 0) game.place(2, 3); game.pixels("P 1 " + lineP(picture[i]), q); game.early("A " + q / 1000 + " " + lineP(readColor[i]), q); if (i == 2) assert Math.abs(game.delay - 98_000) < 1 : game.delay; if (i > 3600) worst = Math.max(worst, Math.abs(game.delay / 1000 - 100)); }
            assert worst < 10.5 : trial + " " + worst;                                       // 11.4 to 12 without the average
        }
        // without root, the capture reads the screen far less often: every 67 ms at 60 images per second, and once per image of a film (Capture.java). A change shows up there half a wait too late on average, and the measured delay was off by as much (seen on the TV: 82 ms instead of 40)
        for (double[] rate : new double[][]{{41.708, 160, 41.708, 5}, {41.708, 160, 41.708, 20}, {41.708, 140, 41.708, 35}, {40, 156, 40, 12}, {16.683, 44, 66.73, 3}, {16.683, 44, 66.73, 12}, {33.367, 100, 66.73, 8}, {33.367, 100, 66.73, 25}}) {
            HueEngine sr = new HueEngine(); sr.earlyStart(); Random hf = new Random(5); double[] shots = new double[1000]; int perShot = (int) (2000 / rate[0]); for (int i = 0; i < 1000; i++) shots[i] = i % perShot > 0 ? Math.max(.05, Math.min(.95, shots[i - 1] + .02 * hf.nextGaussian())) : .1 + .7 * hf.nextDouble();
            long tf = ta += 20_000_000_000L; double hp = rate[3]; for (int i = 0; i * rate[0] < 14_000; i++) {
                double x = i * rate[0]; for (; hp <= x; hp += rate[2]) sr.pixels("P 1 " + lineP(hp < rate[1] ? 0 : shots[(int) ((hp - rate[1]) / rate[0])]), tf + (long) (hp * 1e6));
                long q = tf + (long) (x * 1e6); sr.early("A " + q / 1000 + " " + lineP(shots[i]), q); if (x > 9000) assert Math.abs(sr.delay / 1000 - rate[1]) < 0.55 * rate[2] && sr.leadMs(q) >= 0 : Arrays.toString(rate) + " " + sr.delay;
            }
        }
        // what hardly looks like a cut does not move the delay (0: a flash, seven lights out of nine only, 230 ms later; seen on the TV: 298 ms retained instead of 167), nor does a change of black bars, which each reader follows in turn, 60 ms after the other (1)
        for (int variant = 0; variant < 2; variant++) { HueEngine flash = new HueEngine(); flash.earlyStart(); ta += 5_000_000_000L; for (int i = 0; i < 400; i++) {
            long q = ta + i * 16_683_000L; double readColor = i < 200 ? .2 : .6, shown = i < (variant == 0 ? 214 : 204) ? .2 : .6; if (variant == 1 && i == 200) flash.barsChanged();
            flash.pixels("P 1 " + lineP(shown).substring(24) + lineP(variant == 0 ? .8 - shown : shown).substring(0, 24), q); flash.early("A " + q / 1000 + " " + lineP(readColor), q); assert i == 0 || Math.abs(flash.delay - 107_000) < 3000 : variant + " " + i + " " + flash.delay;
        } }
        // a 4K video after a 1080-line one, at the same rate and without an interruption: the delay of its kind, from its second image; and the former one on the way back
        HueEngine gr = new HueEngine(); for (int i = 0, g = 0; i < 9; i++) { if (i % 3 == 0) gr.place(2, g = i / 3 % 2); long q = ta + i * 41_708_000L; gr.pixels("P 1 " + lineP(.4), q); gr.early("A " + q / 1000 + " " + lineP(.4), q); if (i % 3 > 0) assert gr.delay == (g == 1 ? 163_000 : 174_000) : i + " " + gr.delay; }
        // the reader often skips lines at the start of a video: its rate comes from the shortest gap, not from the first (seen on the TV: 50 ms instead of 20 at seven starts out of fourteen, and lights 50 ms late for one second)
        HueEngine ca = new HueEngine(); ca.earlyStart(); for (int i : new int[]{0, 3, 4}) { long q = ta + i * 16_683_000L; ca.pixels("P 1 " + lineP(.4), q); ca.early("A " + q / 1000 + " " + lineP(.4), q); } assert Math.abs(ca.delay - usualDelay(17, 0)) < 1 && Math.abs(ca.step - FRAME) < 1 : ca.delay + " " + ca.step;
        // a reader that skips one image out of four does not slow the video down: otherwise the delay of 60 images per second passed for that of 50 (seen on the TV); nor does a gap that is too short, on its own, speed it up. But 60 then 24 images per second, without an interruption: the new rate in less than 0.3 s
        HueEngine sa = new HueEngine(); long tr = ta; for (int i = 0; i < 300; i++) { tr += i < 200 ? i % 4 == 3 ? 33_366_000L : i == 101 ? 8_000_000L : 16_683_000L : 41_708_000L; sa.pixels("P 1 " + lineP(.4), tr); sa.early("A " + tr / 1000 + " " + lineP(.4), tr); if (i > 1 && i < 200 || i > 206) assert Math.abs(sa.frameMs - (i < 200 ? 16.683 : 41.708)) < .5 && Math.abs(sa.delay - usualDelay(i < 200 ? 17 : 42, 0)) < 1 : i + " " + sa.frameMs + " " + sa.delay; }
        // 120 images per second: every other read falls in the same image of the screen, but the rate stays that of the video
        HueEngine cv = new HueEngine(); for (int i = 0; i < 200; i++) { long q = ta + i * 8_340_000L + i % 3 * 9_000L; cv.pixels("P 1 " + lineP(.4), q); cv.early("A " + q / 1000 + " " + lineP(.4), q); if (i > 8) assert Math.abs(cv.frameMs - 8.34) < .3 && Math.abs(cv.delay - usualDelay(8, 0)) < 1 : i + " " + cv.frameMs + " " + cv.delay; }
        // a strobe: the screen, read over several images, is gray when the early read is white or black. Nothing to learn: an announced black must stay black (seen on the TV: all the lights at 20% at the start of the next credits)
        HueEngine sb = new HueEngine(); for (int i = 10; i < 400; i++) { ta += 16_683_000L; ua += 16_683; sb.pixels("P 1 " + lineP(.5 + .1 * Math.sin(i / 2.)), ta); sb.early("A " + ua + " " + lineP(i / 2 % 2), ta); assert i < 60 || sb.conv(new double[3], 0) < .1 : i + " " + sb.conv(new double[3], 0); }
        // scrolling credits: the early read has too few points and varies for no reason, as measured on the TV (8%, in 0.3 s). The lights stay calm, and the real cut always leaves before the screen
        HueEngine ge = new HueEngine(); double wrong = 0, calm = 0; for (int i = 10; i < 720; i++) {
            ta += 16_683_000L; ua += 16_683; wrong = i < 700 ? .95 * wrong + .025 * ha.nextGaussian() : 0; ge.pixels("P 1 " + lineP(i - 7 < 700 ? .25 : .8), ta); ge.early("A " + ua + " " + lineP((i < 700 ? .25 : .8) + wrong), ta); ge.leadMs(ta);
            double cg = ge.target(ta)[4][1]; if (i > 200 && i < 700) calm += Math.abs(cg - .25) / 499; if (i == 704) assert cg > .7 : cg;
        }
        assert calm < .035 : calm;                                                   // 0.065 without the share in target, 0.027 with it
        // sending follows the time of the next image, without ever racing or sleeping more than 22 ms
        HueEngine en = new HueEngine(); long n0 = System.nanoTime() - 700_000_000L; for (int i = 0; i < 42; i++) { long qv = n0 + i * 16_683_000L; en.pixels("P 1 " + lineP(.4), qv); en.early("A " + qv / 1000 + " " + lineP(.4), qv); en.leadMs(qv); }
        for (int i = 0; i < 6; i++) { en.target(System.nanoTime()); long at = System.nanoTime(); en.awaitNext(); long slept = System.nanoTime() - at; assert i == 0 || slept > 3_000_000L && slept < 40_000_000L : i + " " + slept; }
        // damaged lines ignored; a cut is a fade, neither a snap nor a trail; nothing to read: fixed colors, from left to right, then black
        HueEngine px = new HueEngine(); double[] x9 = {0, 0, .25, .5, .75, 1, 1, 1, 0}; double[][] op = null; long T = 1_000_000_000L; double blue = 0, largestRise = 0; int half = 0, end = 0;
        for (String ln : new String[]{"P 5 ", "P 5", "P 5 " + "00".repeat(20), "P 5 " + "zzzz".repeat(27), "X", "refused 12"}) assert !px.pixels(ln, T) && !px.byPixels(T);
        for (int i = 0; i < 240; i++) {                                         // cut at image 120 of the panel; 120 reads per second, rendered at 60
            T += 8_341_500; assert px.pixels("P " + T / 1000 + " " + (i < 120 ? "c00020001000" : "10003000c000").repeat(9), T); if (i % 2 == 0) continue;
            op = px.render(x9, .016683, T); if (i > 120) { int ms = (i - 119) * 1000 / 120; largestRise = Math.max(largestRise, op[4][2] - blue); if (half == 0 && op[4][2] > .5) half = ms; if (end == 0 && op[4][2] > .9) end = ms; } blue = op[4][2];
        }
        assert largestRise < .75 && half <= 34 && end >= 48 && end <= 134 && op[0][2] > op[0][0] : "steps " + largestRise + ", half " + half + " ms, end " + end + " ms";
        T += 3_000_000_000L; assert !px.byPixels(T); px.still(new int[][]{{200, 0, 0}, {0, 200, 0}, {0, 0, 200}}); for (int i = 0; i < 120; i++) op = px.render(x9, .0167, T); assert op[0][0] > .3 && op[0][2] < .05 && op[3][1] > .3 && op[5][2] > .3 && op[5][0] < .05 : Arrays.deepToString(op);
        px.still(null); for (int i = 0; i < 120; i++) op = px.render(x9, .0167, T); for (double[] c9 : op) assert c9[0] + c9[1] + c9[2] == 0;
        System.out.println("self-test OK: cut halfway in " + half + " ms, 90% in " + end + " ms");
    }
}
