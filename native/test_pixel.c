/* clang -O2 -Wall -Wno-misleading-indentation native/test_pixel.c -o /tmp/tp -lm && /tmp/tp
 * Runs the whole of pixel.c against a simulated panel: clock, scan and register of the pixel monitor. */
#include <assert.h>
#include <math.h>
#include <setjmp.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/wait.h>
#include <unistd.h>
#define SIMULATED_PANEL
static long sys(long n, long a, long b, long c);
#include "pixel.c"

static double t, period, cut, power_off, closing;     /* µs */
static double compute_time = 250;                                  /* µs between the last read and the writing of the line: measured on the TV */
static int mx, my, refusal, read_count, reads_while_off, lines, changes, scene; static u32 reg; static char last_line[400];
static double place_time;                                    /* when the place of the video was told, apart from off */
static const char *order = ""; static double order_time; static int bars[2], announcements, place_told, places, kind;      /* what the app writes to the screen reader, and when; bars announced by the early read */
static jmp_buf exit_point; static char found[3][64], *given[8]; static int searches;      /* formats found, those given back on launch, and searches done */
enum { NZ = 9 }; static const u8 R9[4 * NZ] = {0, 128, 40, 255, 0, 0, 40, 128, 0, 0, 85, 38, 85, 0, 170, 38, 170, 0, 255, 38, 215, 0, 255, 128, 215, 128, 255, 255, 215, 128, 255, 255, 0, 128, 40, 255};     /* "2 on the left, 3 at the top, 2 on the right", and 2 bars that take the bottom of the strip */

static int sets = SETS, step = STEP, early_mode, width = 1920, height = 1080, every = 2, heartbeats; static double start3 = 14603, line3 = 3.2751, drift, wave;      /* early_mode: the reader is in early mode; video scanned every <every> images of the panel, start3 µs after an even sync */
/* scene 0: each point has its own color, a value read in the wrong place shows; it is inverted at the cut. 1: a high-contrast scenery that scrolls, of constant average brightness.
 * Other scenes: wall: from top to bottom or nearly, a single color; the same picture as 0, with black bars of nh lines and nv columns; dark: nearly everything is black. */
static double bars_at, veil = 1e18, veil_time = 1e6;      /* the picture is full before this moment, and for veil_time from veil on */
static int nh, nv, dark, subtitle, wall, stroke, frame, partial, ends; static u32 bar_color = 0x020103;      /* ends: after the cut, the whole picture has the color of the bars; frame: an edge of a single bright color around the picture; partial: the cut only changes the bottom of the picture; stroke: black screen with the small red line that Netflix shows at the top left at the start of an episode */
static double switch_at = 1e18, start3b, line3b; static int width_b, height_b, all_black, frozen;      /* at this moment, the TV restarts the video: another phase, another size. all_black: the video is black; frozen: it is no longer scanned at all */
static double logo_at = 1e19;                                 /* a channel logo shows up at the top right, in the black bar if there is one */
static u32 screen_pixel(int x, int y, double when) {
    if (when >= logo_at && x >= 3320 && x < 3680 && y >= 80 && y < 220) return 0xe0e0e0;
    if (frame && (x < 768 || x >= 3072 || y < 432 || y >= 1728)) return 0xc80000;
    if (all_black && when < cut) return 0;
    if (ends && when >= cut) return bar_color;
    if (when >= bars_at && !(when >= veil && when < veil + veil_time) && (y < nh || y >= HEIGHT - nh || x < nv || x >= WIDTH - nv)) return subtitle && y > HEIGHT - nh / 2 && x > 1200 && x < 2600 ? 0xffffff : bar_color;
    if (stroke) return x >= 120 && x < 132 && y >= 100 && y < 300 ? 0xe50914 : 0;
    if (wall && y > HEIGHT * 28 / 100) return 0x8a98ac;
    if (dark) return (x / 97 + y / 61) % 5 ? 0x040404 : 0x604020;
    if (scene == 2) return y / 97 % 2 && x / 61 % 9 < 5 ? 0xebebeb : 0;      /* credits: white text on a black background */
    if (scene == 3) { double v = y / 2160. + when * 1.2e-7, l = floor(v / .09); return x > 1152 && x < 2688 && v - l * .09 < .045 && sin(x * .0677 + l * 7) > -.2 ? 0xebebeb : 0; }      /* others, in the middle of the screen, going up */
    if (scene == 1) { u32 h = (u32)((x + (int)(when * .0006)) / 40) * 73856093u ^ (u32)(y / 40) * 19349663u; h = (h ^ h >> 13) * 1274126177u; h ^= h >> 16; h = (h & 127) + 40; return h << 16 | h << 8 | h; }
    u32 c = (x * 255 / 3839) << 16 | (y * 255 / 2159) << 8 | ((x * 7 + y * 13) & 255);
    return when >= cut && (!partial || y >= HEIGHT / 2) ? c ^ 0xffffff : c;
}
/* The line of colors pixel.c must write, based on the true values of all its points, black bars known. */
static void expected_line(char *line, double when, int bh, int bv) {
    struct zone z[ZONES]; struct point p[SETS][MAX_POINTS]; int n[SETS], total[ZONES]; lay_out(R9, NZ, bh, bv, z); if (sets == SETS_FILM || step > SPARSE) thicken(z, NZ); spread(z, NZ, p, n, total, sets, step, sets == SETS_FILM && bh);
    for (int k = 0; k < NZ; k++) {
        u32 values[PER_ZONE], v[PER_ZONE]; char got[PER_ZONE] = {0}; int nb = 0;
        for (int j = 0; j < sets; j++) for (int i = 0; i < n[j]; i++) if (p[j][i].zone == z[k].twin && !(early_mode && line3 * 1000 > width * 2 && p[j][i].y * height / HEIGHT < 17)) { int x = p[j][i].x, y = p[j][i].y; if (early_mode) { x = x * width / 3840 * 3840 / width; y = y * height / 2160 * 2160 / height; } u32 c = screen_pixel(x, y, when); got[p[j][i].rank] = 1; v[p[j][i].rank] = (c >> 16) * 4 | (c >> 8 & 255) * 4 << 10 | (c & 255) * 4 << 20; }
        for (int i = 0; i < PER_ZONE; i++) if (got[i]) values[nb++] = v[i];      /* in the order of the reader: between two equally colorful points, mean leaves out the first */
        int c[3]; mean(values, nb, c); snprintf(line + 12 * k, 13, "%04x%04x%04x", c[0] >> 4, c[1] >> 4, c[2] >> 4);
    }
}
/* Time passes; if the scan crosses the position aimed at, the register takes the color of the moment. */
static u32 video(int x, int y, double when) {              /* stage 3: Cr, Y, Cb on 10 bits */
    u32 c = screen_pixel(x * 3840 / width, y * 2160 / height, when); double r = c >> 16, g = c >> 8 & 255, b = c & 255, l = .2126 * r + .7152 * g + .0722 * b;
    return (u32)(512.5 + (r - l) / 1.5748 / 255 * 896) | (u32)(64.5 + l / 255 * 876) << 10 | (u32)(512.5 + (b - l) / 1.8556 / 255 * 896) << 20;
}
/* The panel follows the clock of the video, not a fixed clock. Recorded on the TV on 2026-12-26: when the video changes it goes from 119.88 to 120 Hz, drifts by -27 or +21 µs per image for 1.5 s, or jumps by 487 µs at once. */
static struct { double from, to, slope, jump; } drifts[4]; static int ndrifts;      /* from the moment <from> to the moment <to>: <slope> µs more per image; at <to>, <jump> µs at once */
static double sync_time(double k) { double s = k * period; for (int i = 0; i < ndrifts; i++) { double x = drifts[i].from / period, y = drifts[i].to / period; s += drifts[i].slope * (k < x ? 0 : k < y ? k - x : y - x) + (k >= y ? drifts[i].jump : 0); } return s; }
static double image_at(double when) { double k = floor(when / period); while (sync_time(k) > when) k--; while (sync_time(k + 1) <= when) k++; return k; }
/* The video starts at any moment: the panel drifts to it the shortest way, then stays locked, line 0 of the video <offset> µs after a sync (measured: 6262 to 6272 in 1080p). */
static void lock_panel(double from, double phase, double per, double offset) {
    double p = per / 2, k = floor(from / period) + 1, gap = fmod(phase - k * period - offset, p); if (gap < 0) gap += p;
    double back = period + 21 - p, forward = period - 27 - p; if (p > 9000) { back = 21; forward = -27; }
    double n1 = gap / back, n2 = (p - gap) / -forward; int direction = n1 < n2; ndrifts = 2;
    drifts[0].from = k * period; drifts[0].slope = (direction ? back : forward) + p - period; drifts[0].to = (k + (direction ? n1 : n2)) * period; drifts[0].jump = 0;
    drifts[1].from = drifts[0].to; drifts[1].to = 1e12; drifts[1].slope = p - period; drifts[1].jump = 0;
}
static double outage;                                         /* at this moment the panel changes frequency: five times in 0.2 s, the TV refuses to give the sync for 2 ms (EINVAL; recorded on the TV on 2026-12-26, video at 60 then 50 Hz) */
static double miss;                                          /* share of the screen points whose register keeps the value of the previous point (0.1% on the TV, in bunches when the panel has just changed frequency) */
static double mute_time;                                        /* ... or it no longer gives it at all, for this long in µs (above 0.1 s about once in twenty, on 2026-12-26) */
static double false_every;                                        /* every <false_every> µs, one sync time read 200 µs too late, only once */
#define HOLDS 3.5                                            /* µs: left earlier after the scan has passed, the point does not leave its value (set to read right from -5.5 to +7 µs, as measured on the TV by shifting the clock on purpose) */
static double crossed; static u32 old_reg;
static double aimed;                                       /* time when the position was last taken. Stage 3: it must come before the scan passes, and hold until then */
static int nv_b = -1, nh_b;                                   /* the bars of the video after the switch, if they change */
static double blank_time, resume_at;                                 /* µs without video after the switch */
static double plane_at = 1e18; static int fields, broadcast;                                      /* fields: the video is interlaced; broadcast: it becomes so at the switch, at 50 fields per second, and its frame shows up 140 ms after the first one */
static double short_time;                                        /* for this long before the switch, the bottom of the picture no longer passes */
static double glitch;                                       /* the switch only lasts this long, in µs */
static double chance2(void) { static unsigned g = 1; g = g * 1103515245 + 12345; return (g >> 16 & 32767) / 32768.; }      /* separate: the draws of the other tests do not change */
static double film_end = 1e18; static int hz = 60000;        /* hz: the rate at which the TV reads the video, in thousandths; film_end: the moment it leaves that of the film for 59.94 */
static double video_per, starts_at;                               /* the video has its own clock: duration of one of its images (0: that of the panel, <every> times); not scanned before starts_at */
/* "Settings" menu of YouTube: the video shrinks into a corner, then comes back. Widths recorded on the TV on 2026-12-26, one per image of 1/60 s; the scan follows them 83 ms late (65 to 100 measured) */
static const short OPENS[] = {3796, 3100, 2930, 2866, 2804, 2704, 2622, 2556, 2502, 2456, 2418, 2386, 2350, 2310, 2300, 2294, 2290, 2288}, CLOSES[] = {2290, 2328, 2500, 2786, 3020, 3188, 3316, 3416, 3498, 3564, 3618, 3664, 3702, 3734, 3760, 3782, 3798, 3812, 3822, 3828, 3832, 3834, 3840};
static double opens_at = 1e18, closes_at; static int netflix;      /* netflix: the pace does not depend on the frame */
static int width_at(double q) { int k = q < opens_at ? -1 : (q - opens_at) / 16683, j = q < closes_at ? -1 : (q - closes_at) / 16683; return j >= 23 ? 3840 : j >= 0 ? CLOSES[j] : k >= 18 ? 2288 : k >= 0 ? OPENS[k] : 3840; }
static int aims, outside_aims, lowest;                          /* since the first line: the aims, those that fall outside the picture, and the lowest one */
static double hiccup;                                       /* share of the images whose top passes 30 to 100 µs too early, without anything telling (one out of 214, by 62 µs, recorded on the TV on 2026-12-28) */
static double too_early(double k, int y) { if (!hiccup) return 0; unsigned h = (unsigned)k * 2654435761u; h ^= h >> 15; h *= 2246822519u; h ^= h >> 13; return (h & 1023) < hiccup * 1024 && y * 1024. < (h >> 10 & 1023) * height ? 30 + (h >> 20 & 1023) * .068 : 0; }
static void elapse(double duration) {
    if (early_mode) {
        if (t >= film_end) { film_end = 1e18; hz = 59940; video_per = 16683.35; }
        if (t >= switch_at) { if (nv_b >= 0) { nv = nv_b; nh = nh_b; } resume_at = t + blank_time; switch_at = glitch ? t + glitch : 1e18; double before = start3; start3 = start3b; if (glitch) start3b = before; glitch = 0; line3 = line3b; width = width_b; height = height_b; if (broadcast) { broadcast = 0; fields = 1; hz = 50000; video_per = 20000; plane_at = resume_at + 140000; } }
        if (opens_at < 1e17 && !netflix) { int w = width_at(floor((t - start3) / video_per) * video_per - 83000); line3 = 13815.4 * (w + 121) / 3961 * w / 3840 / height; }
        if (frozen || t < resume_at || t < starts_at || (t > switch_at - short_time && my > height * 5 / 6)) { t += duration; return; }
        double per = video_per ? video_per : every * period, l = fmod(start3 - (drift ? drift * exp((5000123 - t) / 2.5e7) : 0) + (wave ? wave * sin(t / 3.2e6) : 0), per) + my * line3 + (line3 * 1000 > width * 2 && my < 12 ? 75 : 0), k = floor((t - l) / per) + 1; l -= too_early(k, my);      /* enlarged video: the first lines pass all at once, 75 µs later than the others suggest (measured on the TV on 2026-12-26 in 1080, 720 and 608 lines; nothing like it in 2160p, nor on Netflix) */
        if (k * per + l >= aimed && k * per + l <= t + duration && mx < width && my < height) { if (crossed != k * per + l) { old_reg = reg; crossed = k * per + l; } reg = video(mx, my, k * per + fmod(start3, per)); }      /* the TV scans a whole image at a time: never two shots mixed */
        t += duration; return;
    }
    double line = 275 + my * (period < 12000 ? 3.7037 : 7.4074), k = image_at(t - line) + 1, crossing = sync_time(k) + line;
    if (crossing <= t + duration && !(miss && chance2() < miss)) reg = screen_pixel(mx, my, crossing);
    t += duration;
}
/* The panel's video plane, as on the TV: the fourth one, recognized by INPUT_SOURCE_VFREQ. Off (CRTC_ID zero) until the first image is shown, then 8 x 8 for one image, then in its place. */
static int plane_r[4] = {0, 0, 3840, 2160}, no_plane;
static const char *const NAMES[] = {"type", "CRTC_ID", "CRTC_X", "CRTC_Y", "CRTC_W", "CRTC_H", "INPUT_SOURCE_VFREQ", "FB_ID"};
static long drm(long b, void *c) {
    if (b == 0x4010640d) return 0;                          /* DRM_IOCTL_SET_CLIENT_CAP */
    if (b == 0xc01064b5) { struct planeres *p = c; if (no_plane) return -22; for (int i = 0; i < 4; i++) ((u32 *)(unsigned long)p->ids)[i] = 28 + 10 * i; p->n = 4; return 0; }      /* MODE_GETPLANERESOURCES: 28, 38, 48, 58 */
    if (b == 0xc02064b9) {                                  /* MODE_OBJ_GETPROPERTIES */
        struct props *q = c; int video = q->obj == 58, is_on = video && t >= plane_at, n = video ? 8 : 6; assert(q->type == 0xeeeeeeee && q->n >= 8 && !((q->obj - 28) % 10)); elapse(chance2() < .01 ? 1000 : 55);
        long v[8] = {1, is_on ? 131 : 0, 0, 0, 3840, 2160, hz, is_on}; if (is_on) for (int i = 0; i < 4; i++) v[2 + i] = t < plane_at + 17000 ? (i < 2 ? 0 : 8) : plane_r[i];
        if (is_on && opens_at < 1e17) { int w = width_at(t); v[2] = (3840 - w) / 14; v[3] = (3840 - w) * 438 / 1552; v[4] = w; v[5] = w * 9 / 16; }
        for (int i = 0; i < n; i++) { ((u32 *)(unsigned long)q->ids)[i] = 100 + i; ((u64 *)(unsigned long)q->vals)[i] = v[i]; } q->n = n; return 0;
    }
    if (b == 0xc04064aa) { struct prop *p = c; assert(p->id >= 100 && p->id < 108); strcpy(p->name, NAMES[p->id - 100]); return 0; }      /* MODE_GETPROPERTY */
    return -1;
}
static double chance(double max) { return rand() / (double)RAND_MAX * max; }
/* irregularities measured on the TV: the sync time and the wake-ups are sometimes several dozen µs late */
static double jitter(void) { double h = chance(1); return h < .9 ? chance(12) : h < .98 ? 12 + chance(15) : 27 + chance(43); }
/* how late the sync time is, recorded on the TV during a film (4200 images): quantiles 0, 1, 5, 10, 25, 50, 75, 90, 95, 99 and 100%, even images then odd ones */
static double jitter3(int odd) {
    static const double Q[2][11] = {{0, 2, 6, 7, 10, 14, 19, 23, 27, 37, 60}, {8, 12, 15, 18, 24, 31, 40, 52, 62, 81, 110}}, F[11] = {0, .01, .05, .1, .25, .5, .75, .9, .95, .99, 1.0001};
    double h = chance(1); int i = 0; while (h >= F[i + 1]) i++; return Q[odd][i] + (Q[odd][i + 1] - Q[odd][i]) * (h - F[i]) / (F[i + 1] - F[i]);
}
static double wakeup(double wait) { double h = chance(1); return (h < .9 ? 4 + chance(12) : h < .99 ? 16 + chance(30) : 46 + chance(60)) + (wait > 640 ? 37 : 0); }     /* measured: 37 µs more for the first read after a pause */
static void (*on_line)(const char *);                         /* called for each line written */
/* At the rate of a film, the TV suspends the reader on each image, nearly always at the same two moments: 75 µs usually, 200 once in ten, 800 at worst (recorded on 2026-12-26). An interlaced video, 60 to 440 µs between lines 85 and 125, and once in three 100 to 230 around line 150 (recorded on 2026-12-28) */
static int cores = 15;                                      /* those the reader is allowed on. When interlaced, the TV takes core 3 for 2 ms at each field: if it only has that one, it waits (recorded on 2026-12-28) */
static void work(double duration) {
    double o = fmod(t - start3, video_per ? video_per : 1e9); if (fields && cores == 8 && o >= 0 && o < 500 && o + duration >= 500) duration += 1850 + chance2() * 270; else if (fields && o >= 0) { double n = floor((t - start3) / video_per) * .618, first_stop = 280 + 130 * (n - floor(n)), h = chance2(); if (o < first_stop && o + duration >= first_stop) duration += h < .5 ? 60 + chance2() * 60 : h < .9 ? 120 + chance2() * 180 : 300 + chance2() * 140; if (n * 1.7 - floor(n * 1.7) < .35 && o < 500 && o + duration >= 500) duration += 100 + chance2() * 130; }
    int stops = hz < 48000 && ((o < 300 && o + duration >= 300) || (o < 2100 && o + duration >= 2100)); if (stops) { double h = chance(1); duration += h < .9 ? 45 + chance(60) : h < .98 ? 150 + chance(100) : 800; } elapse(duration);
}
static long sys(long n, long a, long b, long c) {
    elapse(1);
    if (n == 1) longjmp(exit_point, a + 1);
    if (n == 5) return refusal == 1 ? -13 : 3;
    if (n == 263) { struct stamp *h = (struct stamp *)b; h->s = t / 1e6; h->ns = (t - h->s * 1e6) * 1000; }
    if (n == 241) { assert(!a && b == 4); cores = *(u32 *)c; return 0; }
    if (n == 162) { double d = ((long *)a)[1] / 1000.; elapse(d + wakeup(d)); return 0; }
    if (n == 168) return t >= closing || (*order && t >= order_time);      /* poll: stdin has something to say... */
    if (n == 3) { if (t >= closing || !*order) return 0; assert(c == 2); memcpy((char *)b, order, 2); order = ""; return 2; }      /* ... it is closed, or the app gives the black bars */
    if (n == 4) {
        if (*(char *)b == 'C') { heartbeats++; elapse(20); return c; }
        if (*(char *)b == 'G') { char g[400]; memcpy(g, (char *)b, c); g[c - 1] = 0; searches++; found[1][0] = found[2][0] = 0; assert(sscanf(g, "G %63s %63s %63s", found[0], found[1], found[2]) >= 1); elapse(20); return c; }
        if (*(char *)b == 'F') { place_told = ((char *)b)[2] - '0'; kind = ((char *)b)[4] - '0'; places++; if (!place_time && place_told > 0) place_time = t; assert(early_mode && ((char *)b)[3] == ' ' && kind >= 0 && kind < 4 && ((char *)b)[5] == '\n'); b += 6; }      /* place, then bars, in a single write */
        if (*(char *)b == 'B') { assert(early_mode ? sscanf((char *)b, "B %d %d", bars, bars + 1) == 2 : c == 2 && ((char *)b)[1] == '\n'); announcements++; elapse(20); return c; }
        lines++; elapse(compute_time); assert(*(char *)b == (early_mode ? 'A' : 'P'));
        memcpy(last_line, (char *)b, c); last_line[c - 1] = 0; for (const char *q = strrchr(last_line, ' ') + 1; *q; q += 4) assert(q[0] != 'f' || q[1] != 'f' || q[2] < 'd');      /* never more than the TV's white (1023: ffc0): a negative number is written ffff */ if (on_line) on_line(strrchr(last_line, ' ') + 1); return c;
    }
    if (n == 54 && b != 0xc010643a && b != 0xc0286473) { long r = drm(b, (void *)c); assert(r != -1 && early_mode); return r; }
    if (n == 54 && b == 0xc010643a) {
        if (outage && t >= outage && t < outage + 200000 && fmod(t - outage, 40000) < 2000) return -22;
        if (mute_time && t >= outage && t < outage + mute_time) return -22;
        static double num, sync_at; u32 *v = (u32 *)c; double k = image_at(t) + v[1]; assert(v[0] == 1 && v[1] <= 1);       /* v[1]: 0 = the last sync, 1 = wait for the next one */
        if (outage && v[1] && sync_time(k) > outage && sync_time(k) < outage + 200000 && fmod(sync_time(k) - outage, 40000) < 10000) { k--; elapse(3000); }      /* just before this refusal, the wait returns the same sync */
        if (sync_time(k) > power_off) k = image_at(power_off);                /* panel off: the counter no longer moves */
        if (k != num) { num = k; sync_at = sync_time(k) + (early_mode ? jitter3((int)k & 1) : jitter()) + (false_every && fmod(sync_time(k), false_every) < period ? 200 : 0); }
        if (sync_at > t) elapse(sync_at - t + wakeup(sync_at - t));
        v[1] = k; v[2] = sync_at / 1e6; v[3] = sync_at - v[2] * 1e6; return 0;
    }
    if (n == 54 && b == 0xc0286473) {
        struct pxm *m = (struct pxm *)c; read_count++; if (t > power_off || (mute_time && t > outage && t < outage + mute_time)) reads_while_off++;
        assert(m->point == (early_mode ? 3 : 5) && m->measure == 1 && !m->display && m->x < 3840 && m->y < 2160);
        if (refusal == 2) return -22;
        if (early_mode && lines) { aims++; outside_aims += m->x >= width || m->y >= height; if (m->y > lowest) lowest = m->y; }
        if (early_mode) {                                        /* 17 µs usually, one call out of five longer, and interruptions before the position is taken or before the read */
            work(chance(1) < .02 ? 20 + chance(60) : 2); if (mx != m->x || my != m->y) { aimed = t; if (t - crossed < HOLDS) reg = old_reg; } mx = m->x; my = m->y; double h = chance(1);      /* aiming at the same point again disturbs nothing: on the TV, locking on succeeds the first time */
            work(h < .8 ? 8 + chance(5) : h < .98 ? 12 + chance(12) : 30 + chance(60));
            m->r = reg & 1023; m->g = reg >> 10 & 1023; m->b = reg >> 20; elapse(3.5); return 0;
        }
        elapse(chance(1) < .01 ? 30 + chance(60) : 4);         /* an interruption, sometimes, before the position is taken */
        mx = m->x; my = m->y;
        elapse(m->wait + wakeup(m->wait));
        m->r = (reg >> 16) * 4; m->g = (reg >> 8 & 255) * 4; m->b = (reg & 255) * 4; elapse(3);
    }
    return 0;
}
/* Runs pixel.c on the R9 zones; returns its exit code. */
static int launch(double per, double duration, double c, double e) { resume_at = 0;
    static char rect[8 * NZ + 1]; for (int i = 0; i < 4 * NZ; i++) snprintf(rect + 2 * i, 3, "%02x", R9[i]);
    long pile[13] = {early_mode ? 4 : 3, (long)"pixel", (long)rect, (long)"/dev/dri/card0", (long)"early"}; for (int i = 0; early_mode && i < 8 && given[i]; i++) pile[++pile[0]] = (long)given[i];
    t = 5000123; period = per; closing = t + duration; cut = t + c; power_off = t + e; mx = my = read_count = heartbeats = reads_while_off = lines = aims = outside_aims = lowest = changes = announcements = bars[0] = bars[1] = places = 0; place_told = -1; last_line[0] = 0;
    int code = setjmp(exit_point); if (!code) start_c(pile); return code - 1;
}
static const char *colors(void) { char *q = strrchr(last_line, ' '); return q ? q + 1 : ""; }
static int component(const char *l, int i) { unsigned a = 0; if (!*l) return 255 << 16; sscanf((char[5]){l[4 * i], l[4 * i + 1], l[4 * i + 2], l[4 * i + 3]}, "%x", &a); return a; }      /* 0 to 65280 */
static int largest_gap(const char *target) {           /* of a component, out of 255 */
    int max = 0; for (int i = 0; i < 3 * NZ; i++) { int d = abs(component(colors(), i) - component(target, i)) / 256; if (d > max) max = d; }
    return max;
}
/* wrong lines (by 1/255, or 3 when early), 4 s after the launch (5.5 when early: a clock to choose, then a lock to find) */
static char fixed[12 * NZ + 1]; static void count_changes(const char *l) { (void)l; if (t > (early_mode ? 10.5e6 : 9e6) && largest_gap(fixed) >= (early_mode ? 3 : 1)) changes++; }
/* shake of the zone at the top center and of the one at the bottom left, after 2 s */
static double sums[2], squares[2]; static int nt;
static void shake(const char *l) { if (lines < 240) return; nt++; for (int k = 0; k < 2; k++) { double v = component(l, k ? 0 : 10) / 256.; sums[k] += v; squares[k] += v * v; } }
/* bars found, judging by the color at the top center: right if it is that of the useful picture */
static int is_right(int bh, int bv) { char v[12 * NZ + 1]; expected_line(v, t, bh, bv); return largest_gap(v) <= 3; }

/* after a restart of the video: wrong colors, and time before the first right one */
static double instant, back_after, worsts[2], first_right; static int wrong;
static int true_h, true_v; static double laid_since; static void note_bars(const char *l) {      /* since when the zones have been well laid out (within two cells: the edge of a bar is seen by few points), and the colors good (very colorful picture: one cell changes everything there) */
    (void)l; if (t < cut) return; if (bars[0] < true_h || bars[0] > true_h + 2 || bars[1] < true_v || bars[1] > true_v + (true_h > 40 ? 6 : 2)) { laid_since = 0; return; } if (!laid_since) laid_since = t;
    char v[12 * NZ + 1]; expected_line(v, t, bars[0], bars[1]); if (!first_right && largest_gap(v) <= 40) first_right = t; }
static void note_end(const char *l) { (void)l; if (t < cut || first_right) return; int e = 0; for (int i = 0; i < 3 * NZ; i++) { int d = abs(component(colors(), i) / 256 - (int)(bar_color >> 16)); if (d > e) e = d; } if (e < 30) first_right = t; }      /* the first line where all the zones have the color of the end */
static double from_time; static void note_accepted(const char *l) { (void)l; if (t < from_time) return; char v[12 * NZ + 1]; expected_line(v, t, true_h, true_v); int e = largest_gap(v); wrong += e > 3; if (e <= 40 && !first_right) first_right = t; }
static void note_misses(const char *l) { (void)l; if (t < 5000123 + 4e6) return; char v[12 * NZ + 1]; expected_line(v, t, true_h, true_v); wrong += largest_gap(v) > 40; }
static void note_far(const char *l) { (void)l; if (t < instant) return; char v[12 * NZ + 1]; expected_line(v, 0, 0, 0); wrong += largest_gap(v) > 8; }
static void after_switch(const char *l) { (void)l; if (t < instant + 1000) return; char v[12 * NZ + 1]; if (scene) { if (!back_after) back_after = t - instant; return; } expected_line(v, 0, 0, 0); int e = largest_gap(v); if (e > 60) wrong++; if (e <= 12 && !back_after && t > instant + 60000) back_after = t - instant; }
static double hole, last_time; static void note_steady(const char *l) { (void)l; if (t < cut) return; if (!first_right || t - last_time > 70000) first_right = t; last_time = t; }      /* beyond 70 ms without a color, the app goes back to the screen: ready means no hole afterwards */
static void note_hole(const char *l) { (void)l; if (last_time && t - last_time > hole) hole = t - last_time; last_time = t; }
static void panel_changes(const char *l) { note_hole(l); if (t > 8e6 && largest_gap(fixed) >= 12) { changes++; if (getenv("DETAIL")) printf("   %.0f ms: gap %d\n", (t - 5000123 - 6e6) / 1000, largest_gap(fixed)); } }
static char old_shot[12 * NZ + 1], new_shot[12 * NZ + 1];         /* film: the colors before the cut, and after. Nothing in between */
static int film_gap(const char *l, const char *w) { int worst = 0; for (int i = 0; i < 3 * NZ; i++) if (i % 3 < 2) { int d = abs(component(l, i) - component(w, i)) >> 8; if (d > worst) worst = d; } return worst; }      /* without blue, which changes completely from one point to the next: a zone at the top only has seven, one or two of which are missing */
static void note_film(const char *l) {
    note_hole(l); if (!first_right) first_right = t; if (t < instant) { hole = 0; return; }
    int a = film_gap(l, old_shot), b = film_gap(l, new_shot); wrong += (a < b ? a : b) > 60 || (back_after && a < b); if (b < a && !back_after) back_after = t - cut;      /* a mix of the two shots would be more than 100 away from both */
}
static int far_off; static void note_far2(const char *l) { char v[12 * NZ + 1]; expected_line(v, 0, bars[0], bars[1]); far_off += film_gap(l, v) > 60; }
static void note_restart(const char *l) { if (t < instant) return; if (film_gap(l, old_shot) > 60) wrong++; else if (switch_at > 1e17 && t > resume_at && !back_after) back_after = t - resume_at; }      /* film restarted elsewhere: the same scene, at another moment */
static void note_fields(const char *l) { (void)l; if (!first_right && kind == 2) first_right = t; }
static void note_first(const char *l) { (void)l; if (!first_right && t > cut) first_right = t; }

static char first_line[400]; static void note_line(const char *l) { strcpy(first_line, l); first_right = t; longjmp(exit_point, 1); }
int main(void) {
    /* the simulated panel is random: on correct code, a check still fails by chance in about one run out of two. Another run draws other numbers; a real defect fails them all */
    for (int run = 1, failed; ; run++) {
        fflush(stdout); if (!fork()) { srand(run); break; }
        wait(&failed); if (!failed) return 0;
        if (run == 8) { puts("test_pixel FAILED, eight runs in a row"); return 1; }
        printf("run %d failed, starting again with other random numbers\n", run);
    }
    /* spreading: each point in its zone, in the order of the scan, far enough apart, and no zone forgotten, even with 20 lights at the top or with black bars */
    for (int variant = 0; variant < 3; variant++) {
        u8 r[80]; int nz = variant == 1 ? 20 : NZ, probes = 0; struct zone z[ZONES]; struct point p[SETS][MAX_POINTS]; int n[SETS], total[ZONES], counts[ZONES + 1] = {0};
        if (variant == 1) for (int i = 0; i < 20; i++) { r[4 * i] = i * 8; r[4 * i + 1] = 0; r[4 * i + 2] = i * 8 + 85; r[4 * i + 3] = 46; } else memcpy(r, R9, sizeof R9);
        lay_out(r, nz, variant == 2 ? 16 : 0, variant == 2 ? 9 : 0, z); spread(z, nz, p, n, total, SETS, STEP, 0);
        for (int j = 0; j < SETS; j++) for (int i = 0; i < n[j]; i++) {
            const struct point *a = &p[j][i]; counts[a->zone]++; assert(n[j] <= MAX_POINTS && (!i || a->y - a[-1].y >= STEP));
            if (a->zone == PROBE) { probes++; continue; }
            const struct zone *q = &z[a->zone]; assert(a->x >= q->x && a->x <= q->x + q->l && a->y >= q->y && a->y < q->y + q->h && (variant < 2 || (a->x >= 480 && a->x < 3360 && a->y >= 270 && a->y < 1890)));
        }
        printf("points per zone:"); fflush(stdout); for (int i = 0; i < nz; i++) { assert(counts[i] == total[i] && (z[i].twin < i ? !total[i] : total[i] >= (variant == 1 ? 2 : 15)) && total[i] <= PER_ZONE); printf(" %d", total[i]); }
        printf(", probes: %d; reads per image of the panel: %d\n", probes, (probes + counts[0] + counts[1] + counts[2] + counts[3] + counts[4] + counts[5] + counts[6]) / SETS); assert(probes > 60);
        /* well spread: at least one point in each of the 3 x 3 cells of a zone (otherwise, on a busy picture, the light takes the color of a corner) */
        if (variant != 1) for (int k = 0; k < 7; k++) {
            int cells = 0; for (int j = 0; j < SETS; j++) for (int i = 0; i < n[j]; i++) if (p[j][i].zone == k) cells |= 1 << ((int)((p[j][i].x - z[k].x) * 2.999 / z[k].l) + 3 * (int)((p[j][i].y - z[k].y) * 2.999 / z[k].h));
            if (cells != 511) printf("zone %d: empty cells, %03x instead of 1ff\n", k, cells); assert(cells == 511);
        }
    }
    /* a dark scene, then a film with bars: what we believed in the first one does not delay the bar of the second one by more than a second */
    for (int step = 1; step < 6; step += step == 1 ? 1 : 3) {
        struct edge q; memset(&q, 0, sizeof q); struct bar r = {0, BAR_V, 0}; int k = 0;
        for (; k < 400 && r.here != 9; k++) { int edge = k * step < 60 ? 1 : 9; for (int i = 0; i <= BAR_V; i++) { q.all[i] += 6; if (i >= edge) q.bright_points[i] += 4; } judge(&q, &r, BAR_V, step, 1, 0); }
        printf("bar after a dark scene, step %d: accepted in %.1f s\n", step, (k * step - 60) / 30.); assert(k * step - 60 <= 105);
    }
    /* a tracked color never goes beyond its goal, at any rate: at 50 images per second it went 119% of the way, a fade to black passed below zero, and the light turned white (seen on the TV on 2026-12-27) */
    for (int k = 0; k < 6; k++) for (int from = 0; from < 5; from++) for (int a = 0; a < 5; a++) {
        const int per[6] = {8341500, 10000000, 16683350, 20000000, 33366700, 41708375}, val[5] = {0, 900, 30000, 400000, 1047552}; int y[3] = {val[from], val[from], val[from]}, c[3] = {val[a], val[a], val[a]}; u32 v[3] = {144, 144, 144};
        for (int i = 0; i < 30; i++) { int before = y[0]; smooth(y, c, 40, v, per[k], 6, 1000); assert(y[0] == y[1] && (c[0] >= before ? y[0] >= before && y[0] <= c[0] : y[0] <= before && y[0] >= c[0])); }
        assert(abs(y[0] - c[0]) < 9000);                    /* and it gets there, within 2/255: the rest counts as chance */
    }
    /* at the rate of a film, everything is read again in three images: a thin zone keeps enough points not to shake, and stays inside the picture */
    for (int bottom = 0; bottom < 2; bottom++) {
        u8 r[4 * NZ]; memcpy(r, R9, sizeof r); if (bottom) for (int k = 2; k < 5; k++) { r[4 * k + 1] = 235; r[4 * k + 3] = 255; }
        struct zone z[ZONES]; struct point p[SETS][MAX_POINTS]; int n[SETS], total[ZONES]; lay_out(r, NZ, 0, 0, z); thicken(z, NZ); spread(z, NZ, p, n, total, SETS_FILM, 25, 0);
        printf("points per zone at the rate of a film:"); for (int k = 0; k < NZ; k++) printf(" %d", total[k]); puts(""); for (int k = 0; k < NZ; k++) assert((z[k].twin < k || total[k] >= 8) && z[k].y >= 0 && z[k].y + z[k].h <= HEIGHT);
    }
    /* all the values come from the right point, at 120, 100 and 60 Hz, and a still picture gives a still color */
    char target[12 * NZ + 1]; cut = 1e18; expected_line(target, 0, 0, 0); memcpy(fixed, target, sizeof fixed); on_line = count_changes;
    for (int i = 0; i < 3; i++) {
        double per = (double[]){8341.5, 10000, 16683}[i];
        int code = launch(per, 2e7, 1e9, 1e9); printf("%.0f Hz: %d lines/s, %d reads/s, %d changes on a still picture\n", 1e6 / per, lines / 20, read_count / 20, changes);
        assert(code == 0 && largest_gap(target) == 0 && lines >= 2e7 / per - 60 && !changes);
    }
    /* at the start, the first line does not keep us waiting */
    on_line = note_first; double wait = 0; for (int k = 0; k < 20; k++) { first_right = 0; launch(8341.5 + k * .4, 3e5, 0, 1e9); assert(first_right); if (first_right - cut > wait) wait = first_right - cut; }
    printf("start: first line in %.0f ms at worst\n", wait / 1000); assert(wait < 100000);
    on_line = 0;
    /* the panel changes its clock, or the driver gives a wrong time: the reading does not stop, and stays right */
    for (int i = 0; i < 7; i++) {
        double d = 5000123 + 6e6; ndrifts = i > 0; outage = i == 6 ? d : 0; false_every = i == 0 || i == 5 ? 1.7e6 : 0;
        drifts[0].from = d; drifts[0].to = i == 2 || i == 6 ? 1e12 : d + 1.8e6; drifts[0].slope = (double[]){0, -27, -8.34, 21, 0, -27, 1666.67}[i]; drifts[0].jump = i == 4 ? 487 : 0;
        hole = last_time = 0; changes = 0; on_line = panel_changes; int code = launch(8341.67, 1.4e7, 1e9, 1e9); on_line = 0;
        printf("panel, %s: %d lines, longest gap %.0f ms, %d wrong\n", (const char *[]){"isolated wrong time", "drift of -27 µs per image", "from 119.88 to 120 Hz", "drift of +21 µs per image", "jump of 487 µs", "drift and wrong times", "from 120 to 100 Hz, sync refused"}[i], lines, hole / 1000, changes);
        assert(code == 0 && t > closing - 1e5 && hole < (i == 6 ? 200000 : 60000) && changes <= 10);      /* a drift lasts 216 images */
    }
    ndrifts = 0; false_every = outage = 0;
    for (int k = 0; k < 10; k++) { outage = 5000123 + 2e6 + k * 917; mute_time = 1e5 + k * 5e4; hole = last_time = 0; on_line = note_hole; int code = launch(8341.5, 5e6, 1e9, 1e9); on_line = 0; if (k % 3 == 0) printf("panel, no more sync for %.0f ms: code %d, longest gap %.0f ms, %d reads during that time\n", mute_time / 1000, code, hole / 1000, reads_while_off); assert(code == 0 && t > closing - 1e5 && hole < mute_time + 120000 && reads_while_off <= MAX_POINTS); }
    outage = mute_time = 0;
    /* a high-contrast scenery that scrolls, the worst case: at the top (k = 0), the scan only lets us read 40 points per zone, against 59 on the sides */
    scene = 1; on_line = shake; launch(8341.5, 2e7, 1e9, 1e9); on_line = 0; scene = 0;
    for (int k = 0; k < 2; k++) { double m = sums[k] / nt, e = sqrt(squares[k] / nt - m * m); printf("scrolling scenery: shake %.1f/255 around %.0f\n", e, m); assert(e < (k ? 4 : 7) && m > 80); }
    /* a cut, wherever it falls in the image, is followed in 50 ms despite the skipped reads, and ends on the exact color */
    expected_line(target, 1e18, 0, 0); int worst = 0, sum = 0;
    for (int i = 0; i < 50; i++) { launch(8341.5, 2000000 + i * 167 + 6 * 8341.5, 2000000 + i * 167, 1e9); int e = largest_gap(target); sum += e; if (e > worst) worst = e; }
    printf("50 ms after a cut: %d/255 from the final color on average, %d at worst\n", sum / 50, worst); assert(sum / 50 <= 20 && worst <= 45);      /* the worst of the zones, on a very colorful picture */
    launch(8341.5, 2200000, 2000000, 1e9); worst = largest_gap(target); launch(8341.5, 6000000, 2000000, 1e9); printf("200 ms after: %d away; 4 s after: %d away\n", worst, largest_gap(target)); assert(worst <= 12 && largest_gap(target) <= 1);
    /* a cut to black, or to a flat picture, does not take longer than the others: all its points repeat, as with a badly set clock, and it waited for five images (seen on the TV on 2026-12-28: screen not read for 50 ms at each cut to black) */
    ends = 1; for (int k = 0; k < 2; k++) { bar_color = k ? 0xf0f0f0 : 0x020103; double q = 0, max = 0; on_line = note_end; for (int i = 0; i < 40; i++) { first_right = 0; launch(8341.5, 2.2e6, 2e6 + i * 209, 1e9); double d = first_right ? (first_right - cut) / 1000 : 1e9; q += d / 40; if (d > max) max = d; }
        on_line = 0; printf("cut to a %s picture: followed in %.0f ms on average, %.0f at worst\n", k ? "white" : "black", q, max); assert(q < 25 && max < 34); }
    ends = 0; bar_color = 0x020103;
    /* the time of the line is in microseconds, on the clock of the kernel */
    double us = atof(last_line + 2); assert(fabs(us - t) < 10000);
    /* black bars: found within a few seconds (film in 2.39 and in 2:1, old series in 4:3), subtitles included; a full picture has none */
    const int variant[][4] = {{0, 0, 0, 0}, {277, 0, 9, 0}, {120, 0, 4, 0}, {0, 480, 0, 16}, {277, 0, 9, 1}, {270, 480, 9, 0}, {476, 480, 16, 0}, {0, 1312, 0, 43}};      /* the last but two and the last but one: bars on all four sides, a 16:9 or 2.39 picture inside 4:3 (seen on the TV on 2026-12-27); the last one: a phone video */
    for (int i = 0; i < 8; i++) {
        nh = variant[i][0]; nv = variant[i][1]; subtitle = variant[i][3] == 1; int code = launch(8341.5, 8e6, 1e9, 1e9), bv = variant[i][2], bh = nv / CELL; char l[12 * NZ + 1]; expected_line(l, t, bh, bv); int good = largest_gap(l) <= (i == 6 ? 5 : 3);      /* the smallest picture: fewer points along its edge */
        printf("bars of %d lines, %d columns%s: %s\n", nh, nv, subtitle ? ", subtitles" : "", good ? "found" : "MISSED"); assert(code == 0 && good && (!(nh + nv) || !is_right(0, 0)));
    }
    /* a video with bars starts on the screen: the app gives them 0.1 s before, or 0.2 s after; accepted almost at once. When wrong (menu on top of a video), they change nothing */
    for (int i = 0; i < 6; i++) for (int k = 0; k < 10; k++) {
        int real_ones = i < 4, late_by = i & 1; nh = real_ones && i < 2 ? 277 : 0; nv = real_ones && i > 1 ? 480 : 0; true_v = nh ? 9 : 0; true_h = nv ? 16 : 0; order = i < 2 || i == 4 ? "09" : "@0"; from_time = bars_at = 5000123 + 1e6 + k * 3917; order_time = bars_at + (late_by ? 2e5 : -1e5);
        cut = 1e18; first_right = 0; wrong = 0; on_line = note_accepted; launch(8341.5, 2.5e6, 1e9, 1e9); on_line = 0; double q = first_right ? (first_right - (late_by ? order_time : bars_at)) / 1000 : 1e9; if (!k) worsts[0] = worsts[1] = 0; if (q > worsts[0]) worsts[0] = q; if (wrong > worsts[1]) worsts[1] = wrong;
        if (k == 9) { if (real_ones) printf("screen, bars of %d lines and %d columns given %s: right in %.0f ms at worst\n", nh, nv, late_by ? "after" : "before", worsts[0]); else printf("screen, bars wrongly given: %.0f wrong lines\n", worsts[1]); }
        assert(!*order && is_right(true_h, true_v) && (real_ones ? first_right && q < 300 : !wrong)); }
    worsts[0] = 0;
    /* controls show up on the bar for a second, then go away: it is taken back well before the usual 3 s */
    nh = 277; nv = 0; true_v = 9; true_h = 0; for (int k = 0; k < 10; k++) {
        bars_at = 5000123 + 1e6 + k * 3917; order_time = bars_at - 1e5; order = "09"; veil = bars_at + 1e6; from_time = veil + 1e6; first_right = 0; on_line = note_accepted; launch(8341.5, 4.5e6, 1e9, 1e9); on_line = 0; double q = first_right ? (first_right - from_time) / 1000 : 1e9; if (q > worsts[0]) worsts[0] = q; }
    printf("screen, controls shown on the bar: resumed in %.0f ms at worst\n", worsts[0]); assert(worsts[0] < 900);
    /* seen on the TV on 2026-12-26: at a cut, the picture bleeds into the bar for one image of the panel. The early read gave this bar: it does not move */
    veil_time = 9000; worsts[1] = 0; for (int k = 0; k < 10; k++) { bars_at = 5000123 + 1e6 + k * 3917; order_time = bars_at - 1e5; order = "09"; veil = 5000123 + 5e6 + k * 8341.5; wrong = 0; on_line = note_misses; launch(8341.5, 6e6, 1e9, 1e9); on_line = 0; if (wrong > worsts[1]) worsts[1] = wrong; }
    printf("screen, the picture bleeds into the bar once: %.0f wrong lines\n", worsts[1]); assert(!worsts[1]); veil_time = 1e6;
    veil = 1e18; bars_at = worsts[0] = worsts[1] = 0;
    /* seen on the TV on 2026-12-26: some points of the bar keep the value of the previous point, in mid-picture. Two were enough to believe the bar was gone, and the lights next to it dropped by half for 0.3 s */
    order = ""; cut = 1e18; miss = .02; for (int i = 0; i < 2; i++) { nh = i ? 277 : 0; nv = i ? 0 : 480; true_v = i ? 9 : 0; true_h = i ? 0 : 16; wrong = 0; on_line = note_misses; launch(8341.5, 1.4e7, 1e9, 1e9); on_line = 0; printf("screen, missed points, bars of %d lines and %d columns: %d wrong lines out of 1200\n", nh, nv, wrong); assert(!wrong); }
    miss = 0;
    order = ""; cut = 1e18;
    subtitle = nv = 0;
    /* a channel logo in the bar: there from the start, the bar is found anyway, in 10 s; shown later, the bar does not move, and the logo does not color the light next to it. On a full picture, it changes nothing */
    for (int i = 0; i < 3; i++) { nh = i < 2 ? 277 : 0; true_v = nh ? 9 : 0; true_h = 0; logo_at = i == 1 ? 5000123 + 6e6 : 0; wrong = 0; on_line = i == 1 ? note_misses : 0; launch(8341.5, 1.3e7, 1e9, 1e9); on_line = 0; logo_at = 1e19; char l[12 * NZ + 1]; expected_line(l, 0, 0, nh ? 9 : 0); printf("screen, logo %s: gap %d, %d wrong lines\n", i == 2 ? "on a full picture" : i ? "shown on the bar" : "in the bar from the start", film_gap(colors(), l), wrong); assert(!wrong && film_gap(colors(), l) <= (i == 2 ? 60 : 3)); }
    /* a nearly black scene does not make up a bar */
    nh = 0; dark = 1; launch(8341.5, 8e6, 1e9, 1e9); assert(is_right(0, 0)); dark = 0;
    /* nor does an edge of a single color: filmed on 2026-12-27, the top lights were reading the middle of the picture and flickering. A dark gray bar (badly encoded black) is still a bar */
    frame = scene = 1; launch(8341.5, 8e6, 1e9, 1e9); printf("screen, edge of a single color: %s\n", is_right(0, 0) ? "no bar" : "BAR MADE UP"); assert(is_right(0, 0)); frame = scene = 0;
    nh = 277; bar_color = 0x101010; launch(8341.5, 8e6, 1e9, 1e9); printf("screen, dark gray bars: %s\n", is_right(0, 8) ? "found" : "MISSED"); assert(is_right(0, 8) && announcements > 0 && announcements < 4);      /* and it tells the engine that its zones have changed */ nh = 0; bar_color = 0x020103;      /* within one cell */
    /* a tiny detail does not color the light: with the formula of the capture, it went up to 76 */
    stroke = 1; launch(8341.5, 4e6, 1e9, 1e9); worst = 0; for (int i = 0; i < 3 * NZ; i++) if (component(colors(), i) > worst) worst = component(colors(), i); stroke = 0;
    printf("small red line on a black background: light at %d/255 at most\n", worst / 256); assert(worst < 3 * 256);
    /* panel turned off in mid-image: it finishes this image (7 ms at most) then stops cleanly */
    for (int i = 0; i < 20; i++) assert(launch(8341.5, 1e9, 1e9, 600000 + i * 417) == 0 && lines > 20 && reads_while_off <= MAX_POINTS && t < power_off + 1.3e6);
    assert(launch(8341.5, 1e9, 1e9, 0) == 0 && lines == 0 && read_count == 0);       /* already off at launch */
    /* access or read refused */
    refusal = 1; assert(launch(8341.5, 1e6, 1e9, 1e9) == 9 && !read_count); refusal = 2; assert(launch(8341.5, 1e6, 1e9, 1e9) == 4 && read_count == 1); refusal = 0;
    /* early: size and scan of the video found by itself, right colors (2/255: rounding of the trip through Cr, Y, Cb), cut followed; every: the video comes every 1 or 2 images of the panel */
    early_mode = 1; sets = SETS_EARLY;
    for (int i = 0; i < 5; i++) {
        width = (int[]){1920, 3840, 1280, 1920, 1920}[i]; height = (int[]){1080, 2160, 720, 960, 1080}[i]; every = i == 4 ? 1 : 2; start3 = (double[]){14603, 3100, 900, 16000, 5000}[i]; line3 = i == 1 ? 6.397 : 3537. / height;
        int code = launch(8341.5, 14e6, 1e9, 1e9), l = lines; expected_line(target, 0, 0, 0); int e = largest_gap(target);
        expected_line(target, 1e18, 0, 0); int c[3] = {0}, m[3] = {0}; for (int j = 0; j < 3; j++) for (int k = 0; k < 40; k++) { launch(8341.5, 5e6 + k * 417 + (int[]){60000, 100000, 200000}[j], 5e6 + k * 417, 1e9); int q = largest_gap(target); m[j] += q; if (q > c[j]) c[j] = q; }
        printf("early, video %dx%d, one image out of %d: %d lines, %d signs of life, gap %d/255; after a cut, wherever it falls, on average and at worst: %d and %d at 60 ms, %d and %d at 100 ms, %d and %d at 200 ms\n", width, height, every, l, heartbeats, e, m[0] / 40, c[0], m[1] / 40, c[1], m[2] / 40, c[2]);
        assert(code == 0 && e <= 2 && l > 300 && m[0] / 40 <= 60 && m[1] / 40 <= 30 && m[2] / 40 <= 14 && c[2] <= 90);      /* very colorful picture, with the lost reads of the real TV */
    }
    width = 1920; height = 1080; every = 2; start3 = 14603; line3 = 3.2751;
    expected_line(fixed, 0, 0, 0); on_line = count_changes; for (int i = 0; i < 8; i++) { launch(8341.5, 14e6, 1e9, 1e9); worsts[0] += changes; worsts[1] += lines; } on_line = 0; printf("early: %.0f lines 3/255 or more from the truth, out of %.0f\n", worsts[0], worsts[1]); assert(worsts[0] < worsts[1] / 100); worsts[0] = worsts[1] = 0;
    nh = 120; launch(8341.5, 2e7, 1e9, 1e9); printf("early, bars of 120 lines: %s\n", is_right(0, 4) ? "found" : "MISSED"); assert(is_right(0, 4)); nh = 0;
    frame = scene = 1; launch(8341.5, 2e7, 1e9, 1e9); printf("early, edge of a single color: bars %d %d\n", bars[0], bars[1]); assert(!bars[0] && !bars[1]); frame = scene = 0;
    for (int i = 0; i < 2; i++) { nh = 277; nv = i ? 480 : 0; logo_at = i ? 1e18 : 0; launch(8341.5, 2.5e7, 1e9, 1e9); printf("early, bars of %d lines and %d columns%s: %d %d\n", nh, nv, i ? "" : ", logo inside", bars[0], bars[1]); assert(bars[0] >= nv / CELL && bars[0] <= nv / CELL + 1 && bars[1] >= 9 && bars[1] <= 10); } nh = nv = 0; logo_at = 1e19;
    /* a video with bars follows another one, wider, narrower, or on all four sides, at 60 images per second and at the rate of a film: the right bars in less than 1.5 s, within one cell (seen on the TV on 2026-12-27: a vertical video kept those of the square video before it, and its top light was reading black) */
    for (int i = 0; i < 6; i++) for (int k = 0; k < 2; k++) {
        const int V[6][4] = {{840, 0, 1312, 0}, {1312, 0, 480, 0}, {480, 0, 480, 270}, {0, 277, 1312, 0}, {1312, 0, 0, 277}, {480, 270, 0, 0}}, L[6][4] = {{480, 0, 0, 277}, {0, 277, 480, 0}, {480, 0, 480, 270}, {0, 277, 0, 120}, {480, 0, 0, 0}, {480, 270, 0, 0}}, (*C)[4] = k ? L : V;      /* at the rate of a film, never a vertical video */ double here = 0, worst = 0, sum = 0; int failed = 0;
        for (int q = 0; q < 6; q++) {
            memcpy(plane_r, (int[]){0, 0, 3840, 2160}, sizeof plane_r); hz = k ? 29970 : 59940; video_per = 1e9 / hz; start3 = chance(video_per); start3b = chance(video_per); line3b = line3; width_b = width; height_b = height; given[0] = "1920,1080,0,3275,1"; given[1] = 0; starts_at = 5000123 + 5e5; plane_at = starts_at + 80000; nv = C[i][0]; nh = C[i][1]; nv_b = C[i][2]; nh_b = C[i][3]; true_h = nv_b / CELL; true_v = (nh_b + 4) / CELL; blank_time = 3e5;
            laid_since = first_right = 0; switch_at = 5000123 + 5e6 + q * 3917; on_line = note_bars; launch(k ? 8341.67 : 8341.67, 9e6, 5.3e6 + q * 3917, 1e9); on_line = 0; here = laid_since ? (laid_since - cut) / 1000 : 1e9; if (here > worst) worst = here; sum += here / 6; failed += here > 4000 || bars[0] > true_h + 2 || bars[1] > true_v + (true_h > 40 ? 4 : 2);      /* one cell: 1.4% of the height */ if (getenv("DETAIL")) printf("  %.0f ms: %d %d\n", here, bars[0], bars[1]); }
        printf("early at %.0f images per second, bars %d/%d then %d/%d: right in %.0f ms on average, %.0f at worst, %d failed out of 6\n", hz / 1000., C[i][0], C[i][1], C[i][2], C[i][3], sum, worst, failed); fflush(stdout); if (!getenv("DETAIL")) assert(!failed && sum < 1500);
    }
    nv_b = -1; nv = nh = 0; hz = 60000; blank_time = 0; starts_at = video_per = 0; plane_at = switch_at = 1e18; given[0] = 0; start3 = 14603;
    /* IMAX film: the picture grows for 4 s, then goes back to its bar. The first time, it takes 3 s to believe it; afterwards, usually one second */
    nh = 277; true_v = 9; true_h = 0; cut = 1e18; veil_time = 4e6; worsts[0] = worsts[1] = 0; for (int k = 0; k < 6; k++) { veil = 5000123 + 8e6 + k * 3917; from_time = veil + veil_time; first_right = 0; wrong = 0; on_line = note_accepted; launch(8341.5, 1.7e7, 1e9, 1e9); on_line = 0; double q = first_right ? (first_right - from_time) / 1000 : 1e9; if (q > worsts[0]) worsts[0] = q; worsts[1] += q / 6; }
    printf("early, IMAX film: bar found again in %.0f ms on average, %.0f at worst\n", worsts[1], worsts[0]); assert(worsts[1] < 2000 && worsts[0] < 4500); worsts[1] = 0; nh = 0; veil = 1e18; veil_time = 1e6; worsts[0] = 0;
    /* seen on YouTube on 2026-12-26: a 4:3 video or a 2.39 trailer starts, after a full video: its bars are found from the first images, announced to the app, and forgotten at the next full video */
    for (int i = 0; i < 3; i++) {
        double p[2] = {0}, m[2] = {0}; int failed = 0; true_h = i == 1 ? 16 : 0; true_v = i == 0 ? 9 : i == 2 ? 4 : 0; nh = (int[]){277, 0, 120}[i]; nv = i == 1 ? 480 : 0; given[0] = "1920,1080,0,3275,1";
        for (int k = 0; k < 20; k++) {
            starts_at = 5000123 + 1e6 + k * 4917; video_per = k & 1 ? 20000 : 16666.67; laid_since = first_right = 0; on_line = note_bars; launch(8341.67, 4e6, starts_at - 5000123, 1e9); on_line = 0;
            for (int j = 0; j < 2; j++) { double x = j ? first_right : laid_since, q = x ? (x - cut) / 1000 : 1e9; m[j] += q / 20; if (q > p[j]) p[j] = q; }
            expected_line(target, t, bars[0], bars[1]); failed += bars[0] > true_h + 1 || bars[1] > true_v + 1 || announcements > 9 || largest_gap(target) > 20; if (getenv("DETAIL")) printf("  bars %.0f ms, colors %.0f ms, %d announcements: %d %d, gap %d, %d failed\n", (laid_since - cut) / 1000, (first_right - cut) / 1000, announcements, bars[0], bars[1], largest_gap(target), failed); }
        printf("early, a video with bars of %d lines and %d columns starts: bars in %.0f ms on average, %.0f at worst, colors in %.0f and %.0f, %d failed out of 20\n", nh, nv, m[0], p[0], m[1], p[1], failed); assert(!failed && m[0] < 150 && p[0] < 500 && m[1] < 200);      /* zones of 15%, taller than the former ones: a bar of 120 lines is found 25 ms later than with zones of 8%, but counts less there, and the colors are right 25 ms earlier */
    }
    starts_at = video_per = nh = nv = 0; given[0] = 0; cut = 1e18;
    /* where the video is shown: full screen, preview in a menu (seen on YouTube on 2026-12-26), cropped film (bars outside the video), zoom of the TV (the video goes beyond the panel); told as soon as the plane turns on, only once. Without a known video plane, nothing wrong is told; and the position of a 4:3 video that remains for the next one does not count (seen on the TV on 2026-12-28) */
    for (int i = 0; i < 6; i++) for (int k = 0; k < 10; k++) {
        const int R[6][4] = {{0, 0, 3840, 2160}, {312, 486, 1440, 810}, {0, 276, 3840, 1608}, {0, 0, 3840, 2160}, {-480, -270, 4800, 2700}, {480, 0, 3840, 2160}}; memcpy(plane_r, R[i], sizeof plane_r); no_plane = i == 3; given[0] = "1920,1080,0,3275,1";
        height = i == 2 ? 804 : 1080; starts_at = 5000123 + 1e6 + k * 4917; plane_at = starts_at + 80000; video_per = 16666.67; place_time = 0; launch(8341.67, 2.5e6, starts_at - 5000123, 1e9);
        double q = place_time ? (place_time - plane_at) / 1000 : 1e9; if (getenv("DETAIL")) printf("  place %d: %.0f ms\n", i, q); if (!k) worsts[0] = 0; if (q > worsts[0]) worsts[0] = q; assert(largest_gap((expected_line(target, t, 0, 0), target)) <= 12);
        if (k == 9) { printf("place of the video, %s: %d, told %.0f ms at worst after it is shown, bars %d %d, %d announcements\n", (const char *[]){"full screen", "preview", "cropped film", "unknown plane", "zoom", "previous position"}[i], place_told, worsts[0], bars[0], bars[1], places);
            assert(i == 3 ? place_told < 1 : place_told == (i == 1 ? 1 : 2) && worsts[0] < 70 && places <= 3 && !bars[0] && bars[1] == (i == 2 ? 9 : 0)); worsts[0] = 0; } }
    height = 1080; starts_at = video_per = no_plane = 0; plane_at = 1e18; given[0] = 0; cut = 1e18; memcpy(plane_r, (int[]){0, 0, 3840, 2160}, sizeof plane_r);
    /* the TV restarts the video without warning (Netflix creates its decoder again, changes quality...): no wrong color, and the early read is back quickly. Seen on the TV on 2026-12-25 */
    on_line = after_switch;
    for (int i = 0; i < 8; i++) for (int k = 0; k < 6; k++) {
        width = 1920; height = 1080; every = 2; start3 = 14603; line3 = 3.2751; frozen = 0; scene = i == 6; instant = switch_at = 5000123 + 8e6 + k * 2917;
        width_b = i == 3 ? 1280 : i == 4 ? 3840 : 1920; height_b = i == 3 ? 720 : i == 4 ? 2160 : i == 5 ? 800 : 1080; line3b = i == 3 ? 3537. / height_b : i == 4 ? 6.397 : 3.2751;
        glitch = i == 7 ? 80000 : 0; start3b = i == 0 || i == 6 ? 14603 - 8341.5 : i == 1 || i == 7 ? 14663 : i == 2 ? 9000 + k * 1300 : 14603;
        wrong = 0; back_after = 0; int code = launch(8341.5, 13e6, 1e9, 1e9); if (wrong > worsts[0]) worsts[0] = wrong; if (!back_after) back_after = 1e9; if (back_after > worsts[1]) worsts[1] = back_after;
        if (k == 5) { printf("video restarted, %s: %d wrong lines at most, back in %.2f s at most\n", (const char *[]){"picture shifted by one notch", "60 µs later", "at any moment", "in 1280x720", "in 3840x2160", "in 1920x800", "scrolling scenery", "80 ms glitch"}[i], (int)worsts[0], worsts[1] / 1e6);
            assert(code == 0 && worsts[0] <= (i == 5 ? 30 : 12) && worsts[1] < (i == 5 ? 5e6 : i == 3 || i == 4 ? 2.5e6 : i == 7 ? 1.5e6 : 1.2e6));      /* right: all the points read again, on a very colorful picture */ worsts[0] = worsts[1] = 0; }
    }
    width = 1920; height = 1080; start3 = 14603; line3 = 3.2751; switch_at = 1e18; scene = 0; on_line = 0;
    /* known formats (here 1080p and 2160p): no search. The video that starts, or changes format, is followed almost at once */
    char two[2][64]; searches = 0; launch(8341.5, 5e6, 1e9, 1e9); int measured; assert(searches == 1 && sscanf(found[0], "1920,1080,0,%d,1", &measured) == 1 && abs(measured - 3275) <= 12); strcpy(two[0], "1920,1080,0,3275,1");      /* for what follows: the exact value, the one the app gives; 7 ns less make it read the bottom lines too early */
    width = 3840; height = 2160; line3 = 6.397; start3 = 3100; searches = 0; launch(8341.5, 5e6, 1e9, 1e9); assert(searches == 1); strcpy(two[1], found[0]);
    given[0] = two[0]; given[1] = two[1]; searches = 0; on_line = note_first;
    for (int f = 0; f < 2; f++) {
        width = f ? 3840 : 1920; height = f ? 2160 : 1080; start3 = f ? 3100 : 14603; line3 = f ? 6.397 : 3.2751; worsts[0] = worsts[1] = 0;
        for (int k = 0; k < 40; k++) { all_black = 1; first_right = 0; launch(8341.5, 4e6, 3e6 + k * 4917, 1e9); all_black = 0; expected_line(target, 1e18, 0, 0); double q = first_right ? (first_right - cut) / 1000 : 1e9; worsts[0] += q / 40; if (q > worsts[1]) worsts[1] = q; assert(!searches && largest_gap(target) <= 20); }
        /* seen on the TV on 2026-12-26: the video starts 20 to 45 µs too early and comes back slowly; and the format may have been recorded at that moment */
        double dec[2] = {0}; int failed = 0; for (int k = 0; k < 24; k++) { drift = (double[]){45, 36, 28, 20, -20, -45}[k % 6]; all_black = 1; first_right = 0; launch(8341.5, 9e6, 3e6 + k * 4917, 1e9); all_black = 0; expected_line(target, 1e18, 0, 0);
            double q = first_right ? (first_right - cut) / 1000 : 1e9; dec[0] += q / 24; if (q > dec[1]) dec[1] = q; failed += searches > 0 || largest_gap(target) > 12; searches = 0; if (getenv("DETAIL")) printf("  drift %.0f: %.0f ms, gap %d, failed %d\n", drift, q, largest_gap(target), failed); }
        drift = 0; printf("known format %dx%d, shifted phase: early in %.0f ms on average, %.0f at worst, %d failed out of 24\n", width, height, dec[0], dec[1], failed); assert(!failed && dec[0] < 80 && dec[1] < 116);
        /* seen on YouTube on 2026-12-26: the passage time wavers by ±50 µs, up to 15 µs per second; the early read must follow without a hole */
        wave = 50; searches = 0; hole = last_time = 0; on_line = note_hole; launch(8341.5, 4e7, 1e9, 1e9); on_line = note_first; expected_line(target, 0, 0, 0); wave = 0;
        printf("known format %dx%d, wavering passage: %d lines in 40 s, longest gap %.0f ms, gap %d/255\n", width, height, lines, hole / 1000, largest_gap(target)); assert(!searches && lines > 2200 && hole < 60000 && largest_gap(target) <= 12);
        printf("known format %dx%d, the video starts: early in %.0f ms on average, %.0f at worst\n", width, height, worsts[0], worsts[1]); assert(worsts[0] < 80 && worsts[1] < 116);
    }
    /* real launch, based on the traces of 2026-12-26: the video starts at any moment, on its own clock, and the panel takes 1.8 s to drift to it. "0 s": ready in less than 7 images (116 ms), before the screen shows the first one */
    for (int f = 0; f < 4; f++) {
        width = f & 1 ? 3840 : 1920; height = f & 1 ? 2160 : 1080; line3 = f & 1 ? 6.397 : 3.2751; worsts[0] = worsts[1] = 0; int failed = 0, late_by = 0;
        for (int k = 0; k < 40; k++) {
            starts_at = 5000123 + 2e6 + k * 4917; video_per = k % 8 == 7 ? 20000 : k & 1 ? 16666.67 : 16683.35; start3 = chance(video_per); period = 8341.67; lock_panel(starts_at + chance(50000), start3, video_per, f & 1 ? 3100 : 6261.5);
            all_black = 1; first_right = 0; searches = 0; double black = f > 1 ? chance(400000) : 0; launch(8341.67, 4.4e6, starts_at - 5000123 + black, 1e9); all_black = 0; expected_line(target, 1e18, 0, 0);
            double q = first_right ? (first_right - cut) / 1000 : 1e9; worsts[0] += q / 40; if (q > worsts[1]) worsts[1] = q; late_by += q > 116; failed += searches > 0 || largest_gap(target) > 12; if (getenv("DETAIL") && *getenv("DETAIL")) printf("  %.0f ms, gap %d, %d searches\n", q, largest_gap(target), searches);
        }
        printf("real launch in %dx%d%s: early in %.0f ms on average, %.0f at worst, %d failed out of 40\n", width, height, f > 1 ? ", after black" : "", worsts[0], worsts[1], failed); assert(!failed && late_by < 2 && worsts[1] < 150);      /* one launch out of 400 exceeds the 116 ms, slightly: two interruptions in a row while locking on */
    }
    video_per = starts_at = ndrifts = 0; worsts[0] = worsts[1] = 0; searches = 0;
    on_line = after_switch; width = 1920; height = 1080; start3 = 14603; line3 = 3.2751; width_b = 3840; height_b = 2160; start3b = 3100; line3b = 6.397; worsts[0] = worsts[1] = 0; glitch = 0;
    for (int k = 0; k < 20; k++) { width = 1920; height = 1080; start3 = 14603; line3 = 3.2751; instant = switch_at = 5000123 + 3e6 + k * 4917; wrong = 0; back_after = 0; launch(8341.5, 5e6, 1e9, 1e9); if (wrong > worsts[0]) worsts[0] = wrong; if (!back_after) back_after = 1e9; if (back_after > worsts[1]) worsts[1] = back_after; }
    printf("from one known format to the other: %.0f wrong lines at most, back in %.2f s at most\n", worsts[0], worsts[1] / 1e6); assert(worsts[0] <= 6 && worsts[1] < 1.2e6 && !searches);
    /* seen on the TV on 2026-12-26: the video stops in mid-image, another one starts a second later. The bottom repeats the same point: it is not a lower format, nothing to search for */
    blank_time = 1e6; width_b = 1920; height_b = 1080; start3b = 1500; line3b = 12.796; given[2] = "1920,1080,0,12796,1";
    for (int c = 0; c < 2; c++) {                           /* the second time, as twice out of forty on the TV, it still passes five images without their bottom: the search starts, but does not hold for the next video */
    worsts[0] = worsts[1] = 0; short_time = c * 83e3;
    for (int k = 0; k < 20; k++) { width = 1920; height = 1080; start3 = 14603; line3 = 3.2751; instant = switch_at = 5000123 + 3e6 + 14603 + 1200 + k * 100; switch_at -= fmod(switch_at, 16683) - fmod(14603 + 500 + k * 140, 16683); instant = switch_at; wrong = 0; back_after = 0; launch(8341.5, 5.5e6, 1e9, 1e9); if (wrong > worsts[0]) worsts[0] = wrong; if (!back_after) back_after = 1e9; if (back_after > worsts[1]) worsts[1] = back_after; }
    printf("video stopped in mid-image, then another one: %d searches, %.0f wrong lines at most, back in %.2f s at most\n", searches, worsts[0], (worsts[1] - blank_time) / 1e6); assert(!searches && worsts[0] <= 6 + 6 * c && worsts[1] - blank_time < 0.6e6);
    }
    short_time = 0;
    /* seen on the TV on 2026-12-26: a nearly plain gray wall down to the bottom. The format is the right one, there is nothing to check for more than one image, and nothing to search for */
    switch_at = 1e18; width = 3840; height = 2160; start3 = 1500; line3 = 6.396; wall = 1; hole = last_time = 0; on_line = note_hole; launch(8341.5, 1.2e7, 1e9, 1e9); expected_line(target, 0, 0, 0);
    printf("a plain wall down to the bottom: %d searches, longest gap %.0f ms, gap %d/255\n", searches, hole / 1000, largest_gap(target)); assert(!searches && hole < 90000 && largest_gap(target) <= 12); wall = 0; on_line = after_switch;
    /* YouTube 1080p, whose first lines pass late: the clock ignores them, and no light takes the color of another point */
    width = 1920; height = 1080; start3 = 1500; line3 = 12.796; worsts[0] = 0; for (int k = 0; k < 10; k++) { starts_at = 5000123 + 1e6 + k * 4917; video_per = 16666.67; instant = starts_at + 3e5; wrong = 0; on_line = note_far; launch(8341.67, 6e6, 1e9, 1e9); if (wrong > worsts[0]) worsts[0] = wrong; } expected_line(target, 0, 0, 0);
    printf("first lines late: %.0f wrong lines at most, gap %d/255 at the end\n", worsts[0], largest_gap(target)); assert(!searches && worsts[0] <= 1); on_line = after_switch; starts_at = video_per = 0;
    /* seen on the TV on 2026-12-26, YouTube videos in 1080p: 60 ms at the fast pace, then four times slower, without changing size. Both paces are known: nothing to search for */
    worsts[0] = worsts[1] = blank_time = 0;
    for (int k = 0; k < 40; k++) { width = 1920; height = 1080; start3 = 14603; line3 = 3.25; starts_at = 5000123 + 1e6 + k * 4917; instant = switch_at = starts_at + 50000 + k * 1370; video_per = 16666.67; wrong = 0; back_after = 0; launch(8341.67, 2.5e6, 1e9, 1e9); if (wrong > worsts[0]) worsts[0] = wrong; if (!back_after) back_after = 1e9; if (back_after > worsts[1]) worsts[1] = back_after; }
    printf("video that starts fast then slows down: %d searches, %.0f wrong lines at most, back in %.0f ms at most\n", searches, worsts[0], worsts[1] / 1000); assert(!searches && worsts[0] <= 6 && worsts[1] < 0.3e6);
    starts_at = video_per = 0;
    given[2] = 0; blank_time = 0;
    /* all the common sizes of YouTube, without ever having seen them: the TV scans a full-screen video in 13.815 ms whatever its size (measured on 2026-12-26 from 360 to 2160 lines, to better than 1 in 1000), a single known format gives them all.
     * Then a 4K film in 2.39, whose top is black, with a small window format in memory; then 21:9 and 4:3 videos never seen: the frame of the video plane gives their size as soon as it turns on.
     * In 4:3, the frame is less wide and each line passes faster: 9692 ns in 1080 lines (measured), nearly as much as in full-screen 1440p, which only the frame tells apart.
     * Every other launch starts, as on the TV, with 40 to 65 ms at the fast pace, which depends on the width of the video: 1.6045 ns per pixel, plus 121 pixels. Not 4K: it would be slower than the panel */
    given[2] = 0; blank_time = 0; on_line = note_steady;
    for (int i = 0; i < 13; i++) {
        height = (int[]){2160, 1440, 720, 608, 480, 360, 2160, 804, 1080, 1440, 720, 480, 1080}[i]; width = (int[]){3840, 2560, 1280, 1080, 854, 640, 3840, 1920, 1440, 1920, 960, 640, 1920}[i]; line3b = i < 7 || i == 12 ? 13815.4 / height : i == 7 ? 12.796 : 10467.4 / height; width_b = width; height_b = height; nh = i == 6 || i == 12 ? 277 : 0; cut = 1e18;
        given[0] = "1920,1080,0,12796,1"; given[1] = i == 6 ? "1080,608,0,8240,1" : i == 1 ? "1440,1080,0,9692,1" : i == 8 ? "2560,1440,0,9591,1" : "1920,1080,0,3275,1"; given[2] = i == 6 ? "3840,2160,0,6396,1" : 0; int frame = i > 6 && i < 12; memcpy(plane_r, !frame ? (int[]){0, 0, 3840, 2160} : i == 7 ? (int[]){0, 276, 3840, 1608} : (int[]){480, 0, 2880, 2160}, sizeof plane_r);
        double m = 0, worst = 0; int failed = 0, late_by = 0;
        for (int k = 0; k < 30; k++) {
            int fast = k & 2 && width < 3840; starts_at = 5000123 + 1e6 + k * 4917; video_per = k % 8 == 7 ? 20000 : k & 1 ? 16666.67 : 16683.35; start3 = chance(video_per); line3 = line3b; switch_at = 1e18; if (fast) { switch_at = starts_at + 40000 + chance(25000); start3b = chance(video_per); line3 = (width + 121) * .0016045; } plane_at = starts_at + 80000; first_right = 0; searches = 0; launch(8341.67, 2.6e6, frame ? plane_at - 5000123 : starts_at - 5000123, 1e9); expected_line(target, 1e18, 0, nh ? 9 : 0);
            double q = first_right ? (first_right - cut) / 1000 : 1e9; m += q / 30; if (q > worst) worst = q; late_by += q > (fast ? 150 : 116); failed += searches > 0 || largest_gap(target) > (nh ? 30 : 12); if (getenv("DETAIL")) printf("  %s%.0f ms, gap %d, %d searches, bars %d %d\n", fast ? "fast " : "", q, largest_gap(target), searches, bars[0], bars[1]);
        }
        assert(kind == (width > 1920 && height > 1080)); printf("size never seen, %dx%d%s: early in %.0f ms on average, %.0f at worst, %d late, %d failed out of 30\n", width, height, nh ? " with bars" : frame && i > 7 ? " in 4:3" : "", m, worst, late_by, failed); assert(!failed && m < 100 && late_by < 4 && worst < 300);      /* "0 s": ready before the screen, which shows the first image 83 to 116 ms later; when the pace changes along the way, 150 */
    }
    /* an HDMI input (PS5 in 4K60, seen on the TV on 2026-12-28): the picture scrolls at the pace of the cable, 2160 lines out of 2250. The app gives this format in advance: otherwise, as long as the TV shows nothing, it passed for 1440p in 4:3, every other time. Never taken for an app's video (kind 3): the screen does not show it with the same delay */
    memcpy(plane_r, (int[]){0, 0, 3840, 2160}, sizeof plane_r); nh = 0; switch_at = 1e18; width = 3840; height = 2160; on_line = note_first; given[0] = "1920,1080,0,3275,1"; given[1] = "1920,1080,0,12796,1"; given[2] = "3840,2160,0,6396,1"; given[3] = "3840,2160,0,7407,1"; given[4] = 0;
    double hdmi = 0, longest_ms = 0; int wrong_count = 0;
    for (int k = 0; k < 30; k++) {
        starts_at = 5000123 + 1e6 + k * 4917; video_per = k & 1 ? 16666.67 : 16683.35; line3 = video_per / 2250; start3 = chance(video_per); plane_at = k % 3 ? starts_at + 80000 : 0; first_right = 0; searches = 0;
        launch(8341.67, 2.6e6, starts_at - 5000123, 1e9); expected_line(target, 1e18, 0, 0); double q = first_right ? (first_right - starts_at) / 1000 : 1e9; hdmi += q / 30; if (q > longest_ms) longest_ms = q; wrong_count += searches > 0 || kind != 3 || largest_gap(target) > 12; if (getenv("DETAIL")) printf("  %.0f ms, kind %d, gap %d, %d searches\n", q, kind, largest_gap(target), searches);
    }
    printf("HDMI input, 4K60: early %.0f ms after the first image on average, %.0f at worst, %d failed out of 30\n", hdmi, longest_ms, wrong_count); assert(!wrong_count && hdmi < 100 && longest_ms < 300); given[3] = 0;
    /* small videos at the fast pace (Netflix, Twitch, live TV): their size is deduced from the duration of a line, without a search, 540 and 576 lines included, whose paces only differ by 6%. Picture 0 is regular in red and green */
    memcpy(plane_r, (int[]){0, 0, 3840, 2160}, sizeof plane_r); nh = 0; switch_at = 1e18; given[0] = "1920,1080,0,3275,1"; given[1] = "3840,2160,0,6396,1"; given[2] = 0;
    for (int i = 0; i < 7; i++) {                           /* the last one is interlaced, like broadcast TV: 50 fields per second, of every other line */
        width = (int[]){1920, 1664, 1600, 1280, 1024, 960, 1920}[i]; height = i == 6 ? 540 : width * 9 / 16; line3 = (width + 121) * .0016045; fields = i == 6; int failed = 0; double m = 0, worst = 0; on_line = note_first;
        for (int k = 0; k < 20; k++) {
            starts_at = 5000123 + 1e6 + k * 4917; video_per = k % 4 == 3 || i == 6 ? 20000 : 16683.35; start3 = chance(video_per); plane_at = starts_at + 80000; first_right = 0; searches = 0; int q = (int)(line3 * 1000 + .5); step = STEP * height / HEIGHT * q < 13000 ? (31000 / q + 1) * HEIGHT / height + 1 : STEP;
            launch(8341.67, 3e6, starts_at - 5000123, 1e9); expected_line(target, 1e18, 0, 0); double w = first_right ? (first_right - plane_at) / 1000 : 1e9; m += w / 20; if (w > worst) worst = w; int e = film_gap(colors(), target); failed += searches > 0 || e > 12; if (getenv("DETAIL")) printf("  %.0f ms, gap %d, %d searches\n", w, e, searches);
        }
        assert(kind == (i == 6 ? 2 : 0)); printf("fast pace, %dx%d: early %.0f ms after it is shown on average, %.0f at worst, %d failed out of 20\n", width, height, m, worst, failed); assert(!failed && m < (i == 6 ? 380 : 450) && worst < 1700);
    }
    /* the same one, right after a film: locking on, still at the rate of the film, only looks above line 531 and takes it for 1080p (seen on the TV on 2026-12-28: never early, every other time) */
    { int failed = 0; double m = 0, worst = 0; on_line = note_fields; for (int k = 0; k < 20; k++) {
        fields = 0; broadcast = 1; width = width_b = 1920; height = 1080; height_b = 540; line3 = line3b = 3.2751; hz = 23976; video_per = 1e9 / hz; start3 = chance(video_per); start3b = chance(20000); starts_at = 5000123 + 5e5; plane_at = starts_at + 80000; switch_at = 5000123 + 2.5e6 + k * 4917; blank_time = 1e6; first_right = 0; searches = 0;
        launch(8341.67, 6e6, 1e9, 1e9); step = STEP * height / HEIGHT * 3275 < 13000 ? (31000 / 3275 + 1) * HEIGHT / height + 1 : STEP; expected_line(target, 0, 0, 0); double w = first_right ? (first_right - plane_at) / 1000 : 1e9; int e = film_gap(colors(), target); m += w / 20; if (w > worst) worst = w; failed += !first_right || e > 12; if (getenv("DETAIL")) printf("  %.0f ms, gap %d, %d searches\n", w, e, searches); }
      printf("interlaced after a film: early %.0f ms after it is shown on average, %.0f at worst, %d failed out of 20\n", m, worst, failed); assert(!failed && m < 450 && worst < 1700); switch_at = 1e18; blank_time = 0; hz = 60000; }
    fields = 0;
    /* credits: a zone only has a few points yet, all white by chance. The first color is then pulled towards that of the whole picture (seen on the TV on 2026-12-27: a white flash; and on the 28th, a light at 93% instead of 2, for two white points that agreed with each other) */
    width = 1920; height = 1080; line3 = 3.2751; step = STEP; on_line = note_line; for (scene = 2; scene < 4; scene++) { int worst = 0, seen = 0, wild = 0; double m = 0;
        for (int k = 0; k < 144; k++) { starts_at = 5000123 + 1e6 + k * 20833; video_per = 16683.35; start3 = chance(video_per); plane_at = starts_at + 80000; *first_line = 0; launch(8341.67, 1e7, 1e9, 1e9); if (!*first_line) continue; expected_line(target, first_right, 0, 0); int e = film_gap(first_line, target); if (e > worst) worst = e; m += e; seen++; wild += e > 100; if (getenv("DETAIL")) printf("  first line %.0f ms after, gap %d\n", (first_right - starts_at) / 1000, e); }
        printf("credits%s: first color within %.0f/255 on average, %d at worst, wild %d times out of %d\n", scene == 3 ? " going up" : "", m / seen, worst, wild, seen); assert(seen > 72 && m / seen < 60 && wild * 16 < seen); } scene = 0; on_line = note_first;
    step = STEP;
    /* a small window (YouTube settings open): the TV scans it at another pace, which depends on the window. Nothing to search for or to remember */
    memcpy(plane_r, (int[]){110, 438, 2290, 1288}, sizeof plane_r); width = 1080; height = 608; line3 = 8.24; on_line = note_first; switch_at = 1e18; starts_at = 5000123 + 1e6; plane_at = starts_at + 30000; searches = 0; launch(8341.67, 6e6, 1e9, 1e9); printf("small window, unknown pace: %d searches\n", searches); assert(!searches);
    memcpy(plane_r, (int[]){0, 0, 3840, 2160}, sizeof plane_r); plane_at = 1e18; nh = 0; starts_at = video_per = 0; given[0] = two[0]; given[1] = two[1]; given[2] = 0; cut = 1e18; searches = 0; on_line = after_switch;
    /* the Settings menu of YouTube opens, the quality is changed, it closes: pace and frame change on each image, one 83 ms after the other. Once the video is back in full screen, the right colors, at once and for good.
     * Seen on the TV on 2026-12-26: 30 s of colors from elsewhere in the picture. In memory, the formats of that TV */
    for (int i = 0; i < 8; i++) given[i] = (char *[]){"2560,1440,0,9592,1", "1920,1080,0,3275,1", "1920,1080,0,12796,1", "3840,2160,0,6396,1", "1440,1080,0,9692,1", "1920,1080,0,4660,1", "1080,608,0,22727,1", "1080,608,0,8248,1"}[i];
    for (int i = 0; i < 7; i++) {
        const int T[7][4] = {{1920, 1080, 1920, 1080}, {1080, 608, 1920, 1080}, {1920, 1080, 1080, 608}, {426, 240, 1920, 1080}, {2560, 1440, 1280, 720}, {640, 360, 3840, 2160}, {1920, 1080, 1920, 1080}}; netflix = i == 6; line3 = 3.275; int failed = 0, wrong_count = 0; double m = 0, worst = 0;
        for (int k = 0; k < 16; k++) {
            width = T[i][0]; height = T[i][1]; width_b = T[i][2]; height_b = T[i][3]; video_per = k & 1 ? 16666.67 : 16683.35; start3 = chance(video_per); start3b = chance(video_per); starts_at = 5000123 + 1e6; plane_at = starts_at + 80000;
            opens_at = 5000123 + 2.5e6 + k * 4917; closes_at = opens_at + 2.5e6 + chance(16683); switch_at = closes_at - 1.2e6 + chance(1e6); blank_time = 2e5; instant = closes_at + 23 * 16683 + 83000; if (netflix) { switch_at = 1e18; instant = closes_at; } wrong = 0; back_after = 0; searches = 0; launch(8341.67, 8e6, 1e9, 1e9); expected_line(target, 0, 0, 0);
            double q = back_after ? back_after / 1000 : 1e9; m += q / 16; if (q > worst) worst = q; wrong_count += wrong; failed += searches > 0 || largest_gap(target) > 12; if (getenv("DETAIL")) printf("  %.0f ms, %d wrong lines, gap %d, %d searches\n", q, wrong, largest_gap(target), searches);
        }
        printf("%s, from %d to %d lines: colors right in %.0f ms on average, %.0f at worst, %d wrong lines, %d failed out of 16\n", netflix ? "Netflix preview enlarged" : "menu closed", T[i][1], T[i][3], m, worst, wrong_count, failed); assert(!failed && wrong_count < 33 && worst < (netflix ? 100 : 300));      /* one line or two on the way back, as long as not all the points have been read again */
    }
    opens_at = 1e18; netflix = 0; for (int i = 0; i < 8; i++) given[i] = i < 2 ? two[i] : 0; plane_at = 1e18; starts_at = video_per = blank_time = 0; cut = switch_at = 1e18; searches = 0;
    /* two formats at the same pace, one of them wider than 16:9: only the height tells them apart */
    char pair[2][64]; int g[5]; sscanf(two[0], "%d,%d,%d,%d,%d", g, g + 1, g + 2, g + 3, g + 4); snprintf(pair[0], 64, "1920,800,%d,%d,%d", g[2], g[3], g[4]); strcpy(pair[1], two[0]);
    blank_time = 1e6;                                             /* on the TV, several seconds without video between two playbacks */
    for (int direction = 0; direction < 2; direction++) for (int alone = 0; alone < 2; alone++) {      /* alone: the new format is unknown */
        given[0] = pair[!direction]; given[1] = alone ? 0 : pair[direction]; worsts[0] = worsts[1] = 0;
        for (int k = 0; k < 10; k++) { width = width_b = 1920; height = direction ? 800 : 1080; height_b = direction ? 1080 : 800; start3 = start3b = 14603; line3 = line3b = 3.2751; instant = switch_at = 5000123 + 3e6 + k * 4917; wrong = 0; back_after = 0; launch(8341.5, 9e6, 1e9, 1e9); if (wrong > worsts[0]) worsts[0] = wrong; if (!back_after) back_after = 1e9; if (back_after > worsts[1]) worsts[1] = back_after; }
        printf("from 1920x%d to 1920x%d, %s: %.0f wrong lines at most, back in %.2f s at most\n", direction ? 800 : 1080, direction ? 1080 : 800, alone ? "unknown" : "known", worsts[0], (worsts[1] - blank_time) / 1e6); assert(worsts[0] <= 60 && worsts[1] - blank_time < 5e6);      /* assumed: an identical pace has never been seen on the TV */
    }
    blank_time = 0;
    for (int k = 0; k < 10; k++) { outage = 5000123 + 3e6 + k * 1917; mute_time = 1e5 + k * 5e4; hole = last_time = 0; on_line = note_hole; int code = launch(8341.5, 5e6, 1e9, 1e9); on_line = 0; if (k % 3 == 0) printf("early, no more sync for %.0f ms: code %d, longest gap %.0f ms, %d reads during that time\n", mute_time / 1000, code, hole / 1000, reads_while_off); assert(code == 0 && t > closing - 1e5 && hole < mute_time + 120000 && reads_while_off <= MAX_POINTS); }
    mute_time = 0;
    outage = 5000123 + 3e6; hole = last_time = 0; on_line = note_hole; int code = launch(8341.5, 6e6, 1e9, 1e9); printf("early, panel sync refused for 2 ms: code %d, %d lines, longest gap %.0f ms\n", code, lines, hole / 1000); assert(code == 0 && t > closing - 1e5 && hole < 60000); outage = 0;
    given[0] = two[0]; given[1] = two[1]; searches = 0;
    switch_at = 1e18; width = 1920; height = 1080; start3 = 14603; line3 = 3.2751; on_line = 0;
    /* two paces for the same size (seen on the TV: 3.26 µs per line on Netflix, 12.8 on YouTube, in 1080p): the new one does not erase the old one, and a format given back twice only counts once */
    for (int k = 0; k < 2; k++) {
        given[0] = "1920,1080,0,3275,1"; given[1] = k ? given[0] : 0; given[2] = 0; line3 = 12.796; start3 = 1500; searches = 0; launch(8341.5, 6e6, 1e9, 1e9); expected_line(target, 0, 0, 0); printf("same size, other pace: %d search, gap %d/255, formats \"%s\" \"%s\" \"%s\"\n", searches, largest_gap(target), found[0], found[1], found[2]);
        assert(searches == 1 && largest_gap(target) <= 3 && !strncmp(found[0], "1920,1080,0,12", 14) && !strcmp(found[1], "1920,1080,0,3275,1") && !found[2][0]);
    }
    line3 = 3.2751; start3 = 14603; searches = 0;
    /* formats that have become wrong (other TV, other picture mode) or damaged: it searches, as without them */
    given[0] = "1920,1080,0,4100,1"; given[1] = 0; launch(8341.5, 7e6, 1e9, 1e9); expected_line(target, 0, 0, 0); assert(searches == 1 && largest_gap(target) <= 3);
    given[0] = "1920,1080,1,3252"; given[1] = "99999999999,1080,1,3252,2"; searches = 0; launch(8341.5, 6e6, 1e9, 1e9); assert(searches == 1 && lines > 100); given[0] = given[1] = 0; worsts[0] = worsts[1] = 0;
    /* black picture: it waits, without ever giving up, and starts again as soon as the picture is back. Black in the middle of a film: the early read goes on */
    all_black = 1; assert(launch(8341.5, 2e7, 1e9, 1e9) == 0 && !lines && heartbeats > 60 && read_count < 60000); int l0 = read_count;
    first_right = 0; on_line = note_first; launch(8341.5, 12e6, 9e6, 1e9); on_line = 0; printf("black picture: %d reads in 20 s; the picture comes back: early read back in %.2f s\n", l0, (first_right - cut) / 1e6); assert(first_right && first_right - cut < 2e6); all_black = 0;
    /* video removed (menu, pause that frees the decoder): nothing wrong, it waits */
    frozen = 1; assert(launch(8341.5, 5e6, 1e9, 1e9) == 0 && !lines); frozen = 0;
    /* the TV follows the rate of the film (HBO Max, seen on 2026-12-26): panel at 96 Hz, video read only once every 41.7 ms. The reader thought it was read three times; as soon as a corner was black it gave wrong colors, in jerks, and the lights flickered.
     * It must follow it without a hole, despite the stops of the TV; at a cut, go from the old colors to the new ones at once, two images after seeing it, only one above 1080p: the engine relies on it, based on the kind announced; find a video restarted elsewhere; and start again when the rate goes back to normal. A format unknown at this pace: nothing, rather than wrong */
    given[0] = "1920,1080,0,3275,1"; given[1] = "3840,2160,0,6396,1"; given[2] = 0;
    for (int k = 0; k < 36; k++) {
        const int F[12][6] = {{1920, 873, 0, 206, 3840, 1746}, {1920, 1080, 0, 0, 3840, 2160}, {1920, 804, 0, 276, 3840, 1608}, {1440, 1080, 0, 0, 3840, 2160}, {3840, 2160, 0, 0, 3840, 2160}, {3840, 1608, 0, 276, 3840, 1608}, {2560, 1440, 0, 0, 3840, 2160}, {1280, 720, 0, 0, 3840, 2160}, {1280, 536, 0, 276, 3840, 1608}, {1024, 576, 0, 0, 3840, 2160}, {k < 24 ? 960 : 848, k < 12 ? 402 : k < 24 ? 540 : 480, k < 24 ? 0 : 12, k < 12 ? 276 : 0, k < 24 ? 3840 : 3816, k < 12 ? 1608 : 2160}, {2560, 1072, 0, 276, 3840, 1608}}, *f = F[k % 12], is_unknown = k % 12 == 3, big = f[0] > 1920 && f[1] > 1080, tolerated = f[1] < 600 ? 10 : f[1] < 800 ? 3 : 0; double delay = f[1] < 600 ? 3e5 : 0;      /* unknown: stretched 1440x1080. Below 600 lines, a zone sometimes goes three images without a single point, and locking on takes a few more images */
        width = f[0]; height = f[1]; line3 = width > 1920 ? 13815.4 * 16 / 9 / width : (width + 121) * .0016045;      /* measured on the TV on 2026-12-27: at the pace of the panel from 1440 lines up */
        memcpy(plane_r, f + 2, sizeof plane_r); hz = (int[]){23976, 25000, 29970}[(k + k / 12) % 3]; video_per = 1e9 / hz; start3 = chance(video_per); dark = k > 23 && k < 29 && !is_unknown; starts_at = 5000123 + 1e6 + k * 4917; plane_at = starts_at + 80000;
        sets = SETS_FILM; step = (31000 / (int)(line3 * 1000 + .5) + 1) * HEIGHT / height + 1; if (step < STEP) step = STEP; int tight = STEP * height / HEIGHT * (int)(line3 * 1000 + .5) < 13000; expected_line(old_shot, -1, 0, 0); expected_line(new_shot, 1e18, 0, 0);
        first_right = place_time = back_after = hole = last_time = 0; searches = wrong = 0; instant = plane_at + 6e5; on_line = note_film; int code = launch(1e9 / hz / 4, 8e6, 5e6 + k * 4917, 1e9);
        if (is_unknown) { printf("film at %.2f Hz, %dx%d, unknown format: %d lines, %d signs of life in 8 s\n", hz / 1000., width, height, lines, heartbeats); assert(code == 0 && !searches && !lines && heartbeats > 16); sets = SETS_EARLY; step = STEP; continue; }
        double image = floor((cut - start3) / video_per + 1) * video_per + start3, hits = back_after ? (cut + back_after - image) / video_per : 0;      /* the first image of the new shot */
        printf("film at %.2f Hz, %dx%d, %s: colors %.0f ms after it is shown, longest gap %.0f ms, %d wrong, cut followed %.1f images after being read, final gap %d, bars %d %d told in %.0f ms", hz / 1000., width, height, dark ? "dark" : "bright", (first_right - plane_at) / 1000, hole / 1000, wrong, hits, film_gap(colors(), new_shot), bars[0], bars[1], (place_time - plane_at) / 1000);
        assert(code == 0 && !searches && wrong <= tolerated && (dark || (first_right && bars[0] <= (height < 600) && bars[1] >= (f[3] + 4) / CELL && bars[1] <= (f[3] + 4) / CELL + (height < 800) && place_time < plane_at + 5e5 + delay && first_right < plane_at + 7e5 + delay && film_gap(colors(), new_shot) <= 20 && hole < 90000 && kind == big && hits > 2 - big && hits < (height < 600 ? 5.3 : height < 800 ? 3.3 : 2.6 - big))));      /* nearly all black, in two colors only: it may not lock on to it, but makes nothing up */
        if (!dark) { switch_at = 5000123 + 4e6; start3b = chance(video_per); line3b = line3; width_b = width; height_b = height; blank_time = 3e5; back_after = 0; wrong = 0; on_line = note_restart; launch(1e9 / hz / 4, 6e6, 1e9, 1e9); blank_time = 0; printf("; restarted: %.0f ms, %d wrong", back_after / 1000, wrong); assert(back_after > 0 && back_after < 7e5 + delay && wrong <= tolerated); }      /* below 800 lines, only a few points per zone: an image or two can be wrong at a restart */
        sets = SETS_EARLY; if (!tight) step = STEP; dark = 0; film_end = 5000123 + 4e6 + k * 4917; hole = last_time = 0; on_line = note_hole; launch(8341.67, 7e6, 1e9, 1e9); expected_line(target, 0, 0, 0); { int e = tight ? film_gap(colors(), target) : largest_gap(target); printf("; then at 60 Hz: %.0f ms without a color, gap %d\n", hole / 1000, e); assert(hole > 0 && hole < (tight ? 8e5 : 5e5) + delay && e <= (tight ? 30 : 12)); } step = STEP;
    }
    dark = 0;
    /* only the bottom of the picture changes, two zones out of seven (filmed on 2026-12-27): at once too, without an intermediate color */
    width = 1920; height = 1080; line3 = 3.2751; memcpy(plane_r, (int[]){0, 0, 3840, 2160}, sizeof plane_r); hz = 23976; video_per = 1e9 / hz; sets = SETS_FILM; step = 31000 / 3275 * 2 + 3; partial = 1; expected_line(old_shot, -1, 0, 0); expected_line(new_shot, 1e18, 0, 0);
    for (int k = 0; k < 6; k++) { start3 = chance(video_per); starts_at = 5000123 + 1e6; plane_at = starts_at + 80000; first_right = back_after = hole = last_time = 0; wrong = 0; instant = plane_at + 6e5; on_line = note_film; int code = launch(1e9 / hz / 4, 7e6, 5e6 + k * 6917, 1e9); double image = floor((cut - start3) / video_per + 1) * video_per + start3, hits = back_after ? (cut + back_after - image) / video_per : 0; printf("film, partial cut: %d intermediate lines, followed %.1f images after being read\n", wrong, hits); assert(code == 0 && !wrong && hits > 2 && hits < 2.6); }
    partial = 0;
    /* 480 (start of a video on Disney+), 540 and 576 lines, with the black bars of a 2.39 film in the picture: the bottom is black, nothing can be seen passing there. Only the duration of a line tells them apart */
    { int wrong_count = 0, ready = 0; nh = 277; bars_at = 0; on_line = 0; for (int k = 0; k < 30; k++) {
        width = (int[]){960, 1024, 848}[k % 3]; height = (int[]){540, 576, 480}[k % 3]; line3 = (width + 121) * .0016045; hz = k & 2 ? 25000 : 23976; video_per = 1e9 / hz; start3 = chance(video_per); starts_at = 5000123 + 1e6 + k * 4917; plane_at = starts_at + 80000; step = (31000 / (int)(line3 * 1000 + .5) + 1) * HEIGHT / height + 1;
        int code = launch(1e9 / hz / 4, 5e6, 1e9, 1e9); expected_line(target, 0, bars[0], bars[1]); int e = lines ? film_gap(colors(), target) : 255; wrong_count += e > 30; ready += lines > 40; assert(code == 0); if (e > 30) printf("%d lines, black bars: gap %d, %d lines of colors\n", height, e, lines); }
      printf("480, 540 and 576 lines with black bars: %d ready out of 30, %d wrong\n", ready, wrong_count); assert(wrong_count < 5 && ready > 27); nh = 0; }
    /* a line sometimes passes too early: the measured duration is wrong, and nothing tells. A 480-line video passed for a 540-line one, and its bottom zones took the colors of the top (seen on the TV on 2026-12-28). Too small for the early read, 354 lines: never anything, even after a hundred attempts */
    { int wrong_count = 0; hiccup = .02; for (int k = 0; k < 160; k++) {
        const int F[4][4] = {{848, 354, 276, 1608}, {848, 480, 0, 2160}, {1024, 576, 0, 2160}, {960, 402, 276, 1608}}, *q = F[k % 4]; width = q[0]; height = q[1]; plane_r[1] = q[2]; plane_r[3] = q[3]; nh = k & 8 && !q[2] ? 277 : 0;
        line3 = (width + 121) * .0016045; hz = 23976; video_per = 1e9 / hz; start3 = chance(video_per); starts_at = 5000123 + 5e5 + chance(4e6); plane_at = starts_at + 80000;
        int code = launch(1e9 / hz / 4, starts_at - 5000123 + (k % 4 ? 1.5e6 : 4e6), 1e9, 1e9); assert(code == 0); if (height < 400 ? lines : lines < 10 || outside_aims * 20 > aims || lowest < height * 93 / 100) { wrong_count++; printf("%dx%d, launch %d: %d lines, %d aims outside the picture out of %d, the lowest at %d\n", width, height, k, lines, outside_aims, aims, lowest); } }
      hiccup = 0; plane_r[1] = 0; plane_r[3] = 2160; printf("lines passed too early: %d wrong sizes out of 160 launches\n", wrong_count); assert(!wrong_count); }
    /* small picture and black bars: the time is checked on points that change color, and there was only one per image, often in the black. The clock drifted by 6 to 17 µs, and each point took the color of the previous one */
    { int all_lines = 0; far_off = 0; nh = 277; on_line = note_far2; width = 848; height = 480; line3 = (width + 121) * .0016045; video_per = 1e9 / hz; step = (31000 / (int)(line3 * 1000 + .5) + 1) * HEIGHT / height + 1;
      for (int k = 0; k < 240; k++) { start3 = chance(video_per); starts_at = 5000123 + 5e5 + chance(4e6); plane_at = starts_at + 80000; int code = launch(1e9 / hz / 4, starts_at - 5000123 + 1.5e6, 1e9, 1e9); assert(code == 0); all_lines += lines; }
      on_line = 0; printf("480 lines and black bars: %d wrong lines out of %d\n", far_off, all_lines); assert(far_off * 50 < all_lines); }
    /* the black bar of a film, then a video without a bar: it goes away. In 480 lines, only the first point of each image falls high enough to deny it (seen on the TV on 2026-12-28: 90 pixels of it were left) */
    nh = 277; veil = 5000123 + 3e6; veil_time = 1e12; for (int k = 0; k < 3; k++) {
        width = (int[]){848, 960, 1024}[k]; height = (int[]){480, 540, 576}[k]; line3 = (width + 121) * .0016045; hz = 23976; video_per = 1e9 / hz; start3 = chance(video_per); starts_at = 5000123 + 5e5; plane_at = starts_at + 80000; step = (31000 / (int)(line3 * 1000 + .5) + 1) * HEIGHT / height + 1;
        int code = launch(1e9 / hz / 4, 7.5e6, 1e9, 1e9); printf("%d lines, previous bar: %d %d at the end\n", height, bars[0], bars[1]); assert(code == 0 && bars[0] <= 1 && bars[1] <= 1); }
    veil = 1e18; veil_time = 1e6; nh = 0;
    sets = SETS_EARLY; step = STEP;
    hz = 60000; video_per = starts_at = 0; plane_at = 1e18; memcpy(plane_r, (int[]){0, 0, 3840, 2160}, sizeof plane_r); width = 1920; height = 1080; start3 = 14603; line3 = 3.2751; given[0] = 0; cut = 1e18; on_line = 0;
    refusal = 2; assert(launch(8341.5, 14e6, 1e9, 1e9) == 4); refusal = 0; assert(launch(8341.5, 3e5, 1e9, 1e9) == 0 && !lines);      /* stopped during its search */
    puts("test_pixel OK"); return 0;
}
