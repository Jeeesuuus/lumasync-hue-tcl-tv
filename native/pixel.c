#include "edges.h"
/* Reads the colors of the edges of the screen with the TV's pixel monitor (module mtk_pixelmnt): final picture, protected video, HDMI and menus included. As root.
 * Usage: pixel <rectangles, 8 hex digits x0y0x1y1 per light, in 1/255 of the useful picture> /dev/dri/card0. It finds the black bars by itself.
 * With one more argument, "early": reads the video before the TV processes it, ~0.1 s before it is shown. It needs its size and the pace of its scan: a search of 1 to 3 s per format, then a line "G width,height,0,line,1 ..." with all the known formats.
 * Given back on later starts, as arguments, they are no longer searched for: the video is recognized on its first image, and read from the next one. It has its own clock, which the panel takes up to 2 s to catch up with: so the early read only ever locks on to the video.
 * A line "C" at each step: no color, but it is alive.
 * For each video, and whenever it changes: "F 0 g" (not shown yet, or unknown), "F 1 g" (small window, in a menu) or "F 2 g" (full screen), g: 0 up to 1080p, 1 above, 2 interlaced, 3 through an HDMI input; then "B <sides> <top>", the black bars of the screen, in cells. The app writes them to the stdin of the screen reader (closed).
 * Writes a line "P <microseconds> RRRRGGGGBBBB..." per image of the panel ("A" when early, per image of the video), one color per light (white = ff00ff00ff00). Stops as soon as stdin closes or the panel's sync stops.
 * TV on standby: the sync goes on, with the panel off. So it is up to the app to close stdin as soon as Android goes to standby (see SyncService).
 * Code 9: access refused. Code 4: reads refused or too slow. No library: see elf.py. Tested with a simulated panel by test_pixel.c. */
typedef unsigned short u16; typedef unsigned long long u64;
enum { ZONES = 20, WIDTH = 3840, HEIGHT = 2160, CELL = 30, PER_ZONE = 64 };      /* CELL: side on the panel of one cell of the W x H grid of edges.h */
#define SETS 9                                              /* images of the panel to read all the points again. Odd: the TV has a rhythm at 60 Hz, and the same point must not always fall on it */
enum { STEP = 20, SPARSE = 40, WANTED = 60, MAX_POINTS = HEIGHT / STEP + 1, PROBE = ZONES };     /* lines between two reads; beyond SPARSE, too few points for the thin zones (thicken); points wanted per zone; PROBE: a point without a zone, which looks for black bars */
enum { HASTE = 30, SETS_EARLY = 5, SETS_FILM = 3, STAGE = 5, UPSTREAM = 3, START = 267, BEFORE = 24, AFTER = 20, SKIPPED = -1 };   /* final picture; from the sync to line 0, then margins, in µs. START: the middle of what reads right, -25 to +25 (measured on the TV by shifting the clock on purpose) */

#ifndef SIMULATED_PANEL
INL long sys(long n, long a, long b, long c) {
    register long r7 __asm__("r7") = n; register long r0 __asm__("r0") = a; register long r1 __asm__("r1") = b; register long r2 __asm__("r2") = c;
    __asm__ volatile("svc 0" : "+r"(r0) : "r"(r7), "r"(r1), "r"(r2) : "memory"); return r0;
}
/* at the head of the code: entry point */
__attribute__((naked, used)) void _start(void) { __asm__("mov r0, sp\n bic sp, sp, #7\n b start_c"); }
#endif
INL __attribute__((noreturn)) void quit(int code) { sys(1, code, 0, 0); __builtin_unreachable(); }

struct zone { int x, y, l, h, twin; };                   /* in pixels of the panel; twin: the first identical zone (two lights in the same place), read only once */
/* Lays the rectangles out on the useful picture; bh, bv: black bars at the sides and at the top, in cells. */
INL void lay_out(const u8 *r, int zones, int bh, int bv, struct zone *z) {
    int x0 = bh * CELL, y0 = bv * CELL, l = WIDTH - 1 - 2 * x0, h = HEIGHT - 2 * y0;
    for (int i = 0; i < zones; i++, r += 4) {
        z[i].x = x0 + r[0] * l / 255; z[i].l = x0 + r[2] * l / 255 - z[i].x; z[i].y = y0 + r[1] * h / 255; z[i].h = y0 + r[3] * h / 255 - z[i].y;
        int k = 0; while (z[k].x != z[i].x || z[k].y != z[i].y || z[k].l != z[i].l || z[k].h != z[i].h) k++;
        z[i].twin = k;
    }
}
/* At the rate of a film (and likewise for a small video), the early reader only has three images to read everything: 7 points per zone at the top of a 2.39 film, whose color would jump at the slightest motion. So it reads the thin zones one and a half times thicker, towards the center;
 * the engine then brings their tint back to that of the screen. */
INL void thicken(struct zone *z, int zones) { for (int k = 0; k < zones; k++) if (z[k].h < HEIGHT / 8) { int h = z[k].h / 2; if (z[k].y > HEIGHT / 2) z[k].y -= h; z[k].h += h; } }
/* Where to read. The panel scans from top to bottom and a read waits for it to pass: at most one point every <step> lines (STEP, or more), given to the zone that has waited for its own for the most lines.
 * The points are fixed, so that a still image gives a still color, and split into sets read in turn. */
struct point { u16 x, y; u8 zone, rank; };
INL void spread(const struct zone *z, int zones, struct point p[SETS][MAX_POINTS], int *n, int *total, int sets, int step, int lookout) {      /* lookout: one point out of eight watches the side bars. At the rate of a film, the zones take all the lines: once the picture is narrow, nothing would have seen the next, wider one */
    int due[ZONES], every[ZONES];                             /* wait of each zone, and gap wanted between two of its points; in 1/256 of a line */
    for (int k = 0; k < zones; k++) { due[k] = total[k] = 0; every[k] = z[k].h * 256 / WANTED; }
    for (int j = 0; j < sets; j++) n[j] = 0;
    for (int i = 0, y; (y = i * step / sets) < HEIGHT; i++) {
        int j = i % sets, m = -1;
        for (int k = 0; k < zones; k++) {
            if (z[k].twin < k || y < z[k].y || y >= z[k].y + z[k].h) continue;
            due[k] += step * 256 / sets;
            if (due[k] >= every[k] && total[k] < PER_ZONE && (m < 0 || due[k] > due[m])) m = k;
        }
        if (lookout && i % 8 == 5) m = -1; else if (m < 0 && i % 4) continue;      /* free line: a probe, once out of 4 */
        struct point *q = &p[j][n[j]++]; q->y = y; q->x = (i * 40503 & 65535) * WIDTH >> 16; q->zone = PROBE; if (m < 0) continue;
        q->zone = m; q->rank = total[m];
        q->x = z[m].x + ((total[m]++ * 40503 + 16384 & 65535) * z[m].l >> 16);       /* golden ratio step, in the order of the lines: spread over the whole zone, without a hole. The first one at a quarter: starting from the left edge, three to seven points were on average at 28 to 43% of the width, and the top zones of a film in 480 or 720 lines were wrong twice as often (measured on 2026-12-28) */
        due[m] -= every[m];
    }
}
INL int close_to(int a, int b, int d) { return a - b < d && b - a < d; }
/* Black bars: the rules of the capture (follow), based only on the points read. Number of points by distance to the edge of the panel, in cells; the last one counts the whole middle. */
struct edge { int bright_points[BAR_H + 1], all[BAR_H + 1], mute[BAR_H + 1], haste, allowed, denied, logo, held, wait, proof, widest, last_bar, again, inside, vivid, rising, best, np; u8 near[96], where[96]; };      /* near, where, np: the bright points near the edge: how far, and their place along it, out of 256; logo, held: the bar seen under a logo, and for how long; wait: judgments in a row without a bright point near the edge; proof: black points seen where the bar would grow; widest, last_bar, again: the largest bar accepted in this video, that of the previous judgment (of another video, maybe), and for how long we have been seeing it again; inside, vivid: points seen in the accepted bar, and how many are clearly bright there. mute: bright, but identical to the previous point; they do not cancel a bar, but keep us from making one up on an edge of a single color */
/* haste: images where we judge every time, on all the points seen since the start of the video: 12 black points and no bright one are enough, instead of 3 s. allowed: the bar accepted without waiting, given by the early read; -1 if the screen denied it (controls shown on top): it will take 0.2 s without a bright point. denied: times in a row it did so; at a cut, the picture sometimes bleeds into the bar, only once. */
/* A point seen in the accepted bar: if clearly bright, it is no longer a bar. Dark gray, it may be badly encoded; identical to the previous point, it says nothing. */
INL void inside(struct edge *b, u32 c, u32 before) { if (c == before || before == (u32)SKIPPED) return; b->inside++; b->vivid += (c >> 2 & 255) > 3 * BLACK || (c >> 12 & 255) > 3 * BLACK || (c >> 22 & 255) > 3 * BLACK; }
INL void clear(volatile struct edge *b) { for (int i = 0; i <= BAR_H; i++) b->bright_points[i] = b->all[i] = b->mute[i] = 0; b->np = 0; }
INL void note_point(struct edge *b, int d, int max, u32 c, u32 before, int where) {      /* where: its place along the edge. before: the value the register had, SKIPPED if unknown. Bright, and the same to the bit: the scan may have been missed, it says nothing about this place */
    int r = c >> 2 & 255, g = c >> 12 & 255, l = c >> 22 & 255, bright = !black(r | g << 8 | l << 16); d = (d + 4) / CELL; if (d > max) d = max;      /* + 4: the edge of the picture bleeds over one or two lines */
    if (bright && (c == before || before == (u32)SKIPPED)) { b->mute[d] += r > 3 * BLACK || g > 3 * BLACK || l > 3 * BLACK; return; }      /* very dark gray: maybe a badly encoded bar */
    b->all[d]++; b->bright_points[d] += bright; if (bright && d < max && b->np < 96) { b->near[b->np] = d; b->where[b->np++] = where; }
}
/* Where the picture starts, based on the points seen: max if nothing is bright. A single bright point can be a read error: it takes two. wide: the extent they must cover along the edge, not counting the most isolated one on each side;
 * a channel logo placed on the bar does not cover a quarter of it, even with a read error at the other end. */
INL int start(const struct edge *b, int max, int wide) {
    int v = 0; if (!wide) { for (int hits = b->bright_points[0]; v < max && hits < 2;) hits += b->bright_points[++v]; return v; }
    for (; v < max; v++) {
        int a = 256, a2 = 256, z = -1, z2 = -1, n = 0;      /* the first two and the last two */
        for (int i = 0; i < b->np; i++) if (b->near[i] <= v) { int o = b->where[i]; n++; if (o < a) { a2 = a; a = o; } else if (o < a2) a2 = o; if (o > z) { z2 = z; z = o; } else if (o > z2) z2 = o; }
        if (n > 3 && z2 - a2 >= wide) break;
    }
    return v;
}
/* Is the picture, once the two supposed bars are removed, lit? Three points out of four are not black. Removing a single bar is not enough: with black on all four sides, the one of the other direction passed for a dark scene, and none was ever accepted. */
INL int is_lit(struct point p[SETS][MAX_POINTS], const int *n, int sets, u32 values[ZONES][PER_ZONE], u32 seen[ZONES][PER_ZONE], u32 image, int x0, int y0) {
    int all = 0, bright_points = 0;
    for (int j = 0; j < sets; j++) for (int i = 0; i < n[j]; i++) {
        const struct point *q = &p[j][i]; if (q->zone == PROBE || q->x < x0 || q->x >= WIDTH - x0 || q->y < y0 || q->y >= HEIGHT - y0 || image - seen[q->zone][q->rank] >= 2u * sets) continue;
        u32 c = values[q->zone][q->rank]; all++; bright_points += !black((c >> 2 & 255) | (c >> 12 & 255) << 8 | (c >> 22 & 255) << 16);
    }
    return all >= (sets == SETS_FILM ? 6 : 12) && bright_points * 4 >= all * 3;
}
INL void judge(struct edge *b, struct bar *a, int max, int step, int lit, int wide) {      /* lit: see is_lit. wide: see start. step: 2 when early, where there are half as many images, 5 at the rate of a film: the same caution in seconds */
    int v = start(b, max, 0), w = start(b, max, wide), holds = a->here > b->allowed ? a->here : b->allowed, blacks = 0, mute = 0, logo; for (int i = 0; i < w; i++) { blacks += b->all[i]; mute += b->bright_points[i]; }
    logo = blacks - mute >= 8 && mute * 2 <= blacks; blacks = mute = 0;      /* bright points in the bar, but all in the same place, and black everywhere else: a channel logo, a clock */
    if (logo && v + 1 < holds && w >= holds) v = holds;     /* it stays, and it does not color the lights. One cell from the edge, it is the picture, and the bar was seen too wide */
    if (logo && lit && w < max && v + 1 < w) { if (w < b->logo || !b->held) { if (w < b->logo - 1) b->held = 0; b->logo = w; }      /* few points: the edge is sometimes seen one or two cells too far, never too close */
        b->held += w < b->logo + 3 ? step : b->held > 2 * step ? -2 * step : -b->held; if (b->held > 240) { a->here = b->logo; a->least = max; a->seen = b->held = 0; clear(b); return; } }      /* it was there before the bar: 8 s at the same height, where a dark scene would change */
    for (int i = 0; i < v; i++) { blacks += b->all[i]; mute += b->mute[i]; }
    if (b->vivid > 3 && b->vivid * 4 >= b->inside * 3) { a->here = 0; a->least = max; a->seen = b->vivid = b->inside = 0; clear(b); return; }      /* a leftover of the previous video: never two bright points at once, but nearly all the ones we see there are */
    if (b->inside > 60) { b->inside /= 2; b->vivid /= 2; }
    if (a->here > b->last_bar && a->here > b->widest) b->widest = a->here; b->last_bar = a->here;                 /* IMAX film: the picture changes shape from one scene to the next, and always goes back to the same bar. Already accepted in this video, it is accepted again in 0.8 s instead of 3: the top lights do not go off each time. Only the early read (step > 1) knows when the video changes; it tells the screen reader */
    if (step > 1 && lit && b->widest > a->here + 2 && close_to(v, b->widest, 2)) {      /* + 2: within one cell, it is the same one, seen better */
        if ((b->again += step) > 20) { a->here = b->widest; a->least = max; a->seen = b->again = 0; clear(b); return; } } else if (v < b->widest - 1 && b->again > 0) b->again -= 2 * step;
    if (v >= a->here || v >= b->allowed) b->denied = 0; else if (++b->denied < 3) { clear(b); return; }
    int knows = v <= a->here || (lit && blacks >= mute), d = blacks < 12 ? 0 : v >= max ? (b->allowed > 0 ? b->allowed : 0) : b->haste || v < b->allowed ? v : b->allowed; if (v < a->here && b->allowed > 0) b->allowed = -1;      /* a dark scene teaches nothing: we keep the known bars */
    if (knows) { if (v <= a->here || d > a->here) { a->here = v <= a->here ? v : d; a->least = max; a->seen = 0; } else {
        int before = a->here; for (int i = before; i < v && v < max; i++) b->proof += b->all[i];
        if (v > b->best + 1 || v + 1 < b->best) { b->best = v; b->rising = 0; } else if (v < b->best) b->best = v; b->rising += step;      /* best: the bar seen without a change for rising */
        follow(a, v, max); if (a->here > before && b->proof < 12) a->here = before; if (!a->seen) b->proof = 0; if (b->rising >= 30 && b->best > a->here && (a->least == max || b->best > a->least + 1)) { a->least = b->best; a->seen = b->rising; }      /* for 1 s: what we believed before, in a dark scene, no longer delays it */
             /* nothing bright is not a proof: a small video has almost no point at the very top, and the bar grew there on its own, cell after cell */
        if (a->seen) a->seen += (b->allowed < 0 ? 12 : step - 1) + b->wait; } }
    if (knows && b->haste) b->haste--; else if ((lit && v >= max && b->wait < 60) || (!knows && b->haste && v < max && b->wait < 8)) { b->wait++; return; } else clear(b);      /* at the start of a narrow video, an image only has two or three bright points: we keep eight images. Or else, nothing bright near the edge, but in the middle, yes: a bar almost as wide as we allow. The points add up until we see its end */
    b->wait = 0;
    if (b->haste % 6 == 0) clear(b);                         /* the first images, with a brand new clock, leave wrong points */
}
/* Color of a zone, in 1/4096 of a level: 88/128 of the average of the points, 40/128 of an average where a point counts 1 to 16 times, depending on how colorful it is.
 * A logo, a bright line or a wrong read only touches one point, which must not color the light: the first average leaves out the brightest and the darkest of each component,
 * the second one the most colorful. */
INL void mean(const u32 *values, int n, int *c) {
    u32 colored[3], weight = 0, worst = 0, without = 0; colored[0] = colored[1] = colored[2] = 0;
    for (int i = 0; i < n; i++) {
        u32 r = values[i] & 1023, g = values[i] >> 10 & 1023, b = values[i] >> 20 & 1023, mx = r > g ? r : g, mn = r < g ? r : g; if (b > mx) mx = b; if (b < mn) mn = b;
        u32 w = 1 + (mx - mn) / 64; weight += w; colored[0] += w * r; colored[1] += w * g; colored[2] += w * b; if (w > worst) { worst = w; without = values[i]; }
    }
    if (n > 2) weight -= worst;
    for (int k = 0; k < 3; k++) {
        u32 s = 0, mx = 0, mn = 1023; for (int i = 0; i < n; i++) { u32 v = values[i] >> 10 * k & 1023; s += v; if (v > mx) mx = v; if (v < mn) mn = v; }
        if (n > 2) { s -= mx + mn; colored[k] -= worst * (without >> 10 * k & 1023); }
        c[k] = (88 * (s * 1024 / (n > 2 ? n - 2 : n)) + 40 * (colored[k] * 1024 / weight)) >> 7;
    }
}
/* A zone is only seen by a few dozen points: when the picture moves, their average varies at random, by about sqrt(variance / n). variance: the strongest for ~1 s, in 1/16 of a level². */
INL void gauge(u32 *variance, const u32 *values, int n, const int *c, int fresh) {
    for (int k = 0; k < 3; k++) {
        u32 v = 0; for (int i = 0; i < n; i++) { int d = (int)(values[i] >> 10 * k & 1023) - c[k] / 1024; v += d * d; }
        v = v / n + 144; u32 h = variance[k] - variance[k] / 128; variance[k] = fresh || v > h ? v : h;      /* + 144: 3 levels of margin */
    }
}
/* (gap / chance)², in 1/16, between the tracked color y and the average c of n points; for the worst of the 3 components. */
INL u32 surprise(const int *y, const int *c, int n, const u32 *variance) {
    u32 worst = 0;
    for (int k = 0; k < 3; k++) { int d = (c[k] - y[k]) / 256; u32 v = (u32)(d * d) * n / variance[k]; if (v > worst) worst = v; }
    return worst;
}
/* Follows the color c of a zone without shaking. Below sqrt(threshold) times chance, the gap probably means nothing: followed in <slow> ms. Above, the picture is changing: followed in 15 ms.
 * per: duration of an image of the panel. */
INL void smooth(int *y, const int *c, int n, const u32 *variance, int per, int threshold, int slow) {
    int t = (per + (1 << 19)) >> 20, fast = t > 16 ? 2048 : 128 * t;      /* 8 at 120 Hz, 16 at 60 Hz; beyond, one image is enough. 2048: the whole way, never more: at 50 Hz, it went 119% of it, a fade to black passed below zero, and the light turned white (seen on the TV on 2026-12-27) */
    u32 r = surprise(y, c, n, variance); r = r >= (u32)threshold * 16 ? 256 : r * 16 / threshold; r = r * r >> 8;      /* gradual transition, otherwise a slow fade would move in jerks */
    int g = t * 2048 / slow; for (int k = 0; k < 3; k++) y[k] += (c[k] - y[k]) / 256 * (int)(g + (fast - g) * r / 256) / 8;
}

struct stamp { long s, ns; };
INL struct stamp now(void) { struct stamp t; sys(263, 1, (long)&t, 0); return t; }
INL u32 now_ns(void) { struct stamp t = now(); return (u32)t.s * 1000000000u + (u32)t.ns; }      /* in ns, modulo 2^32 like all the times here */
INL void sleep_us(int us) { long d[2]; d[0] = 0; d[1] = us * 1000; sys(162, (long)d, 0, 0); }
/* A clock that follows a series of times: the least squares line, with a memory of m times. e: gap between the last time and the expected one, n images after the previous one; returns the phase correction. */
INL int adjust(int *per, int m, int e, int n) { if (m > 1) *per += e * 6 / (m * (m + 1)) / n; return e * 2 * (2 * m - 1) / (m * (m + 1)); }
struct panel { u32 num, raw, sync; int per, locked;          /* last image: number, time given by the driver, smoothed time; duration of an image, 0 if not known yet; images since the start */
    int duration, late, doubt, sure; };                     /* of the last image: its duration, how late it is on the clock; late images in a row; images the clock remembers */
/* Moves on to the next image of the panel, or to the current one if it started during the computations. False if it does not come.
 * Measured on the TV: the driver's time is never early, but one image out of two is up to 60 µs late, and one out of 5000, alone, up to 200. So we believe the most punctual of two images in a row.
 * The panel does change its clock for real with each new video: another image duration, or a jump. The clock follows them in 3 images, without the reading stopping. */
enum { PATIENCE = 6 };                                      /* images of the screen skipped in a row, at most, when too many points repeat (the end of a drift of the panel spoils three or four, seen on the TV) */
enum { INSIST = 500 };                                     /* when the panel changes frequency (50 Hz video after a 60 Hz one), the TV refuses to give the sync, or gives the same one, usually for 2 ms, sometimes more than 0.1 s: we insist for 1 s, without touching the registers */
INL int next_frame(int fd, struct panel *d) {
    enum { JUMP = 100000, MEMORY = 60 };
    u32 v[4];
    for (int k = 0;; k++) {                                 /* DRM_IOCTL_WAIT_VBLANK, relative: the last sync right away, then the next one if needed */
        if (k == INSIST) return 0;
        v[0] = 1; v[1] = k > 0; v[2] = v[3] = 0; int r = sys(54, fd, 0xc010643a, (long)v); if (r >= 0 && v[1] != d->num) break; if (r < 0 || k) sleep_us(2000);
    }
    u32 t = v[2] * 1000000000u + v[3] * 1000u; int n = v[1] - d->num, duration = (int)(t - d->raw) / n, late = t - (d->sync += (u32)d->per * n), e = late < d->late ? late : d->late, a = 0;
    if (!d->per || (close_to(duration, d->duration, JUMP) && !close_to(duration, d->per, JUMP) && !close_to(d->duration, d->per, JUMP))) {      /* start, or mode change: two durations in a row that agree with each other */
        d->sync = t; d->per = duration > 3000000 && duration < 25000000 ? duration : 0; d->locked = d->sure = d->doubt = late = 0;
    } else {
        d->doubt = e > 25000 ? d->doubt + 1 : 0;
        if (++d->locked > 4 && !close_to(e, 0, JUMP)) { a = e; d->sure = 12; }      /* jump */
        else {
            if (d->sure > 12 && (d->doubt > 1 || e < -15000)) d->sure = 4;      /* another duration: only listen to the last images */
            if (d->sure < MEMORY) d->sure++; if (d->sure > 12 && e > 20000) e = 20000;
            a = adjust(&d->per, d->sure, e, 1);
        }
    }
    d->sync += a; d->late = late - a; d->duration = duration; d->num = v[1]; d->raw = t; return 1;
}
/* layout read in mtk_tv_drm_video_get_pxm_report_ioctl; display = 0: nothing is drawn on the screen */
struct pxm { u32 point; u8 win, measure, display, pad; u16 color[4], x, y; u32 pad2; u64 wait; u16 r, g, b, a; };
_Static_assert(sizeof(struct pxm) == 40, "size expected by command 0xc0286473");
/* Asks for the value of a point. The position is taken right away, the value comes when the scan passes over it, and the kernel sleeps in between. False if the TV refuses. */
INL int request(int fd, const struct point *p, int us, struct pxm *m) {
    for (int k = 0; k < 40; k++) ((volatile u8 *)m)[k] = 0;
    m->point = STAGE; m->measure = 1; m->x = p->x; m->y = p->y; m->wait = us;
    return sys(54, fd, 0xc0286473, (long)m) >= 0;
}
/* Duration of a line, in ns. To change frequency, the TV adds lines and does not slow them down (driver: outputVTT): 2250 at 120 Hz, 2700 at 100 Hz. A 60 Hz panel: 2250 lines, twice as long. */
INL int panel_line(int per) { return per < 8200000 ? per / 2250 : per < 12000000 ? 3704 : 7407; }
/* How many µs before the scan passes over the point; t: the current time. False if the TV refuses.
 * After a pause, the first request takes 25 to 40 µs more and would make us miss the next point: we make a blank one, which ends 150 µs before. */
INL int approach(int fd, u32 line0, int per, const struct point *p, u32 *t, int *wait) {
    u32 passage = line0 + p->y * panel_line(per); *wait = (int)(passage - *t) / 1000;
    if (*wait <= 600 || *wait > per / 1000) return 1;
    struct pxm m; int ok = request(fd, p, *wait - 150, &m);
    *t = now_ns(); *wait = (int)(passage - *t) / 1000; return ok;
}
/* Reads n points during an image of the panel.
 * line0: time of line 0. per: duration of an image. False if the TV refuses. */
INL int read_points(int fd, u32 line0, int per, const struct point *p, int n, int *val) {
    u32 t = now_ns();
    for (int i = 0; i < n; i++) {
        int wait; struct pxm m; if (!approach(fd, line0, per, &p[i], &t, &wait)) return 0;
        val[i] = SKIPPED; if (wait < BEFORE || wait > per / 1000) continue;     /* too late for this image: the point keeps its value */
        if (!request(fd, &p[i], wait + AFTER, &m)) return 0;
        u32 end = now_ns(); int late = (int)(end - t) / 1000 - wait - AFTER; t = end;
        if (late > wait) continue;                     /* an interruption may have delayed taking the position until after the scan passed: it may be the color of the previous point */
        val[i] = m.r | m.g << 10 | m.b << 20;
    }
    return 1;
}
/* --- the picture before processing --- */
/* Size of the video, ns per line, then its clock: time when the scan passes over its line 0, duration of an image, images the clock remembers, images since the last time seen.
 * Measured on the TV on 2026-12-26: it is regular to better than 5 µs from the first image, while the panel takes up to 2 s to drift to it. So we never lock on to the panel. */
struct video { int width, height, line; u32 zero; int per, sure, since, calls, l0, h0, cl, ch, film, field, jump; };      /* jump: the gap of an image that passed at the wrong moment, to be confirmed by the next one; l0, h0: the size chosen when locking on; cl, ch: the frame of the video plane that has refined it since, 0 if none; film: duration of an image if the TV follows the rate of the film, 0 otherwise; field: interlaced video (broadcast TV) */
INL int is_large(const struct video *v) { return v->width > WIDTH / 2 && v->height > HEIGHT / 2; }      /* more than 1080 lines: the screen shows it earlier. The app has a table of delays for each kind */
/* Through an HDMI input, the picture arrives at the pace of the cable: its lines last 96% of the time of an image (16.0 ms at 60 images per second, 8.0 at 120); those of an app's video, 13.8 ms at most. */
INL int cable(const struct video *v) { int t = v->height * v->line / 1000; return t > 15000 || (t > 7900 && t < 8100); }
/* Aims at a point of the video and returns the value the register had: that of the point aimed at just before, if the scan has passed over it. Takes 14 µs. */
INL int aim(int fd, int x, int y, u32 *v) {
    struct pxm m; for (int k = 0; k < 40; k++) ((volatile u8 *)&m)[k] = 0;
    m.point = UPSTREAM; m.measure = 1; m.x = x; m.y = y; if (sys(54, fd, 0xc0286473, (long)&m) < 0) return 0;
    *v = m.r | m.g << 10 | m.b << 20; return 1;
}
/* The same thing without knowing the pace of the video: waits until a whole image has passed (20 ms at 50 Hz). */
INL int aim_slow(int fd, int x, int y, u32 *v) { if (!aim(fd, x, y, v)) return 0; sleep_us(21000); return aim(fd, x, y, v); }
INL int has_turned(u32 a, u32 b) { for (int k = 0; k < 30; k += 10) { int d = (int)(a >> k & 1023) - (int)(b >> k & 1023); if (d > 80 || d < -80) return 1; } return 0; }      /* a point has really changed: more than 20/255 */
INL int differs(u32 a, u32 b) { int s = 0; for (int k = 0; k < 30; k += 10) { int d = (int)(a >> k & 1023) - (int)(b >> k & 1023); s += d < 0 ? -d : d; } return s > 24; }      /* clearly, noise and encoding excluded */
INL int random_to(int n) { return (int)((now_ns() / 1000 * 40503u >> 6 & 1023) * n >> 10); }
/* Cr, Y, Cb on 10 bits -> R, G, B. shortcut: BT.709, exact on an SDR video; in HDR the app corrects the gap with the screen (HueEngine.early), add the PQ curve if that is not enough. */
INL u32 rgb(u32 v) {
    int cr = (int)(v & 1023) - 512, y = ((int)(v >> 10 & 1023) - 64) * 1196, cb = (int)(v >> 20) - 512, c[3]; c[0] = y + 1841 * cr; c[1] = y - 547 * cr - 219 * cb; c[2] = y + 2170 * cb;
    for (int k = 0; k < 3; k++) { c[k] = (c[k] + 512) >> 10; if (c[k] < 0) c[k] = 0; if (c[k] > 1023) c[k] = 1023; }
    return c[0] | c[1] << 10 | c[2] << 20;
}
INL int closed(struct edge *sides, struct edge *top_bottom);
INL void heartbeat(void) { char c[2]; struct edge b; c[0] = 'C'; c[1] = '\n'; if (closed(&b, &b) || sys(4, 1, (long)c, 2) != 2) quit(0); }      /* the app sees that we are still alive, and can stop us */
INL int stopped(int fd) {                                   /* no more sync for 0.1 s: stop touching the registers, wait for it to come back; true after 1 s */
    u32 v[4]; for (int k = 0; k < INSIST; k++) { v[0] = 1; v[1] = v[2] = v[3] = 0; if (sys(54, fd, 0xc010643a, (long)v) >= 0 && (int)(now_ns() - (v[2] * 1000000000u + v[3] * 1000u)) < 100000000) return 0; sleep_us(2000); }
    return 1;
}
/* Outside the video? The register then keeps the value of the point aimed at before: to be checked from two points of different colors. -1: picture too flat to tell. */
INL int silent(int fd, int x, int y) {
    u32 a, b, before = 0; int hits = 0;
    for (int k = 0; k < 12; k++) {
        heartbeat(); if (!aim_slow(fd, random_to(600 * (k % 3 + 1)), random_to(340 * (k % 3 + 1)), &a)) quit(4);      /* everywhere: a dark corner must not stop the search */
        if (stopped(fd)) quit(0);
        if (hits && !differs(a, before)) continue;
        if (!aim_slow(fd, x, y, &b)) return 1;
        if (a != b) return 0;
        before = a; if (++hits == 2) return 1;
    }
    return -1;
}
/* Is the video l x h? -1: picture too flat. */
INL int measure(int fd, int l, int h) {
    int m; if ((m = silent(fd, l - 1, 300))) return m < 0 ? m : 0;
    if ((m = silent(fd, 600, h - 1))) return m < 0 ? m : 0;
    if (l < WIDTH && (m = silent(fd, l, 300)) != 1) return m;
    return h < HEIGHT ? silent(fd, 600, h) : 1;
}
/* First the known size, then the most common ones, finally any. False if the picture is too flat. */
INL int size(int fd, struct video *v) {
    for (int k = 0; k < 4; k++) {
        int l = k == 1 ? WIDTH / 2 : k == 2 ? WIDTH : WIDTH / 3, h = l * 9 / 16; if (!k) { l = v->width; h = v->height; } else if (l == v->width && h == v->height) continue;
        int m = measure(fd, l, h); if (m < 0) return 0;
        if (m) { v->width = l; v->height = h; return 1; }
    }
    int t[2]; for (int k = 0; k < 2; k++) {                 /* width, then height */
        int good = k ? 340 : 630, outside = k ? HEIGHT : WIDTH;      /* the video does not go beyond the panel: outside is measured, unless the video fills it */
        while (outside - good > 1) { int m = (good + outside) / 2, q = silent(fd, k ? 600 : m, k ? m : 300); if (q < 0) return 0; if (q) outside = m; else good = m; }
        t[k] = outside;
    }
    if (t[0] < 640 || t[1] < 360) return 0;
    v->width = t[0]; v->height = t[1]; return 1;
}
/* Waits, without sleeping, for the scan to pass over a point: the register then changes value. *when: the time it passed. Returns the uncertainty, in µs: 16 usually, more if an interruption fell there. 0: nothing changed before <limit> (nothing passes, or the color is that of the previous point); *when: then, the time it started looking. */
INL int watch(int fd, int x, int y, u32 limit, u32 *when) {
    u32 a, b, prior, h, start; if (!aim(fd, x, y, &a)) quit(4);
    start = h = now_ns(); do { prior = h; if (!aim(fd, x, y, &b)) quit(4); h = now_ns(); } while (a == b && (int)(limit - h) > 0);
    *when = a == b ? start : prior + (h - prior) / 2 - 4000; return a == b ? 0 : (h - prior) / 1000 + 1;      /* the value is taken 4 µs before the end of an aim */
}
INL int column(int width) { return width / 6 + random_to(width * 3 / 8); }      /* between the black bars, if any; and no further than 9/16 of the width: a 4:3 video sometimes first passes for a taller 16:9 one, at the same pace */
/* A line below the top black bar (2.39: 13% of the height), and high enough for the two lines used to lock on to pass afterwards in the same image, above the bottom bar. */
INL int upper_line(int bottom) { return bottom * 5 / 36 + random_to(bottom * 2 / 27); }
/* Duration of a line of an unknown format: time between a line at the top and one at the bottom, over 31 images (~0.5 s). False if the tries do not agree, or the picture is too flat. */
enum { TRIES = 31 };
INL int pace(int fd, struct video *v) {
    int e[TRIES], y1 = v->height / 5, y2 = v->height * 4 / 5, s = 0; u32 t1, t2;
    for (int n = 0, failed = 0; n < TRIES;) {
        if ((n + failed) % 4 == 0) heartbeat();
        int f1 = watch(fd, column(v->width), y1, now_ns() + 21000000, &t1), f2 = f1 ? watch(fd, column(v->width), y2, t1 + 21000000, &t2) : 0; if (!f2 || f1 + f2 > 48) { if (++failed > 40) return 0; continue; }
        int q = t2 - t1, i = n++; for (; i && e[i - 1] > q; i--) e[i] = e[i - 1]; e[i] = q;
    }
    if (e[TRIES - 4] - e[3] > 40000) return 0;
    for (int i = 5; i < TRIES - 5; i++) s += e[i];         /* average without the extreme tries: finer than the 14 µs of an aim */
    v->line = s / (TRIES - 10) / (y2 - y1); return v->line >= 500 && v->line * v->height < 20500000;
}
/* Image duration to believe: as long as the clock is young (m times), the closest usual rate (50, 59.94 or 60 Hz, or twice that; the one the TV gives for a film, right within 0.03 µs over 30 s), if the measures do not say otherwise. */
INL int rate(int per, int m, int film) { int k = per < 12000000 ? 2 : 1, n = film ? film : (per * k > 18000000 ? 20000000 : per * k > 16675000 ? 16683333 : 16666667) / k; return m < 60 && close_to(per, n, 100000 / (m * m) + 100) ? n : per; }
/* Phase gap when we believe this rate, n images after the last time: the least squares line turns around the middle of its m times. */
INL int pivot(int per, int m, int n, int film) { return (rate(per, m, film) - per) * (m - 1 + 2 * n) / 2; }
/* Reads n points of the video while it is being scanned. Too close together to sleep in between: each aim collects the previous point. False if the TV refuses.
 * Measured on the TV: an aim must start 9 µs before the value falls, and hold until then; it takes 17 µs, sometimes 25 and more. Too late or too short, the register keeps the value of the previous point:
 * so an identical value is only good if the aim was on time (two points of the same color). And if the read ends after the next passage, we no longer know which one the value belongs to.
 * One point per image, the witness, is watched: the time its value falls keeps the clock of the video up to date.
 * Never at the very top: when the TV enlarges the video at the pace of the panel (YouTube, except in 2160p), the first 16 lines pass all at once, up to 75 µs after the time given by all the others. Their colors are not read either: they would be those of the bottom of the previous image. */
INL int burst(int fd, struct video *v, const struct point *p, int n, int witness, u32 *val, int gap) {
    int step = gap * v->height / HEIGHT * v->line, holds = step < 60000 ? 7300 : step < 120000 ? step / 3 : 40000;      /* stay a little on a point after the expected time: 7.3: the middle of what reads right, -6 to +6 in 1080p (measured on the TV by shifting the clock on purpose) */
    int tight = step < 28000 ? v->calls++ / SETS_EARLY & 1 : -1;      /* points less than 28 µs apart: a read does not have time. We read the even ranks, then the odd ones on the next round */
    int armed = -1, sharp = 0, fresh = v->sure < 30, ahead = fresh && !v->film ? 100000 : 56000, hits = 0, here = 0, sum = 0, m = v->sure < 80 ? v->sure + 1 : 80, per = v->per; u32 passage = 0, got, prior = 0;
    int first = 0; while (v->line > v->width * 2 && first < n - 1 && p[first].y * v->height / HEIGHT < 17) first++;      /* the first point on time; 1.7 ns per pixel: the TV reads the video as fast as it can, without waiting for it */
    if (!per) {                                             /* image after locking on: we watch its first points, until a sharp measure, which gives the duration of an image */
        u32 t; int y = p[first].y * v->height / HEIGHT, f = watch(fd, column(v->width), y, now_ns() + 21000000, &t);
        for (int k = 0; k < 5 && (!f || f > 20 + 3 * k); k++) f = watch(fd, column(v->width), y = upper_line(v->height) + k * v->height / 16, now_ns() + 21000000, &t);      /* imprecise, or nothing seen: another one, outside the black bars, where black after black cannot be seen passing */
        t -= y * v->line; per = t - v->zero; if (per > 90000000) return 0; per /= per / 20500000 + 1;      /* images may have passed in between; but 6 at 60 Hz last as long as 5 at 50 */
        if (!f || per < 7900000 || per > 20500000) return 0;
        v->zero = t; v->per = per; hits = 1;
    } else { int r = (int)(v->zero + p[0].y * v->height / HEIGHT * v->line - now_ns()) / 1000; if (r > 300) sleep_us(r - 250); }
    int skip = v->height * v->line / 4; if (skip > 600000) skip = 600000; skip /= step;
    u32 expected = v->zero, zero = expected + pivot(per, v->sure, hits ? 0 : v->since, v->film); if (fresh || witness < first) witness = first + (skip * step < 400000 ? random_to(skip) : 0);      /* brand new clock: several witnesses per image, the first one right away, to read the rest properly */
    for (int i = 0; i <= n; i++) {
        #define PASSAGE(i) (zero + p[i].y * v->height / HEIGHT * v->line)
        while (fresh && witness < n && (int)(PASSAGE(witness) - now_ns()) < ahead) witness++;      /* the next one we have time to aim at */
        int k = i < n ? i : n - 1, x = p[k].x * v->width / WIDTH, y = p[k].y * v->height / HEIGHT; u32 due_at = PASSAGE(k);
        if (i < n) {
            val[i] = SKIPPED; if (i < first) continue; if (i != witness && ((tight >= 0 && (i & 1) != tight) || (i < witness && witness < n && (int)(PASSAGE(witness) - due_at) < ahead))) continue;      /* those before the witness make room for it: aimed at early, it also sees a clock that runs late */
            if (armed < 0 && i != witness) while ((int)(due_at - now_ns()) > 60000) { }      /* not too early: a previous image could still pass */
        }
        while (armed >= 0 && (int)(now_ns() - passage) < holds) { }
        if (i == witness && i < n) for (u32 d = due_at - ahead + random_to(16000); (int)(d - now_ns()) > 0;) { }      /* at any moment: always at the same time, the measure would follow the error of the clock instead of correcting it */
        u32 part = 0; if (i == n ? armed < 0 : (armed < 0 || v->film) && (int)(due_at - (part = now_ns())) < 10000) continue;      /* too late. Film: we jump to the first one still within reach, which will collect the pending value. The TV often stops for 50 to 200 µs (measured on 2026-12-26): aiming at all those already passed lost twice as many */
        if (!aim(fd, x, y, &got)) quit(4);
        u32 h = now_ns(); int gap = (int)(h - due_at), done = gap < 0;      /* before the value of the new point falls */
        if (armed >= 0 && (done || i == n) && (sharp || got != prior)) val[armed] = rgb(got);
        prior = got; sharp = gap < -2000; passage = due_at; armed = i < n ? i : -1;
        if (i != witness || i == n) continue;
        u32 b, before = part; int cut_off; armed = -1; if (fresh) witness += skip;      /* the witness: the rest of the image benefits from what it sees */
        do { cut_off = v->film && h - before > 24000; before = h; if (!aim(fd, x, y, &b)) quit(4); h = now_ns(); } while (b == got && (int)(h - due_at) < (ahead > 56000 ? 80000 : 25000));
        if (b == got) continue;                              /* the color of the previous point: it says nothing */
        val[i] = rgb(b); prior = b; if (cut_off || h - before > 24000) continue;      /* cut_off: the TV suspended the previous aim, the value may have fallen during that time. The clock jumped by 30 to 300 µs, and the colors with it, three times per minute of film */
        int e = (int)(before + (h - before) / 2 - 4000 - expected) - y * v->line; if (m > 2 && !hits && !close_to(e, 0, 30000) && !close_to(e, zero - expected, 30000)) {      /* it changed its moment at once, not its duration. Or this image alone passes too early (60 µs, about one out of 200, recorded on the TV on 2026-12-28): the clock settled on it, and took a second to come back. We wait for the next image to confirm it */
            if (here || !v->jump || !close_to(e, v->jump, 30000)) { if (!here) v->jump = e; here = 1; continue; }
            per = rate(per, m - 1, v->film); expected += e; m = 1; e = 0;
        }
        sum += e; hits++; v->per = per; v->zero = expected + adjust(&v->per, m, sum / hits, v->since); zero = v->zero + pivot(v->per, m, 0, v->film);
    }
    if (hits) { v->sure = m; v->since = v->jump = 0; }
    return hits ? 2 : 1;
}
/* Stdin closed: the app is gone. Otherwise it writes there the black bars seen by the early read, two bytes: '0' + cells at the sides, '0' + cells at the top. They are accepted as long as the screen does not deny them. */
INL int closed(struct edge *sides, struct edge *top_bottom) {
    struct { int fd; short ev, rev; } p; p.fd = 0; p.ev = 1; p.rev = 0; if (sys(168, (long)&p, 1, 0) <= 0) return 0;
    u8 c[2]; int n = sys(3, 0, (long)c, 2); if (n == 2) { sides->allowed = c[0] - '0'; top_bottom->allowed = c[1] - '0'; }
    return n <= 0;
}
INL char *put(char *q, u32 n, u32 d) { while (n / 10 >= d) d *= 10; for (; d; d /= 10) *q++ = '0' + n / d % 10; return q; }
INL int hex(char c) { return c <= '9' ? c - '0' : c - 'a' + 10; }

/* Where the video is shown: the state of the panel's video plane (DRM), read only. Measured on the TV: 40 to 80 µs, 1 ms at worst. It turns on when the first image is shown, 40 to 100 ms after the first color read early. */
struct cap { u64 cap, val; }; struct planeres { u64 ids; u32 n, pad; }; struct props { u64 ids, vals; u32 n, obj, type, pad; }; struct prop { u64 vals, enums; u32 id, flags; char name[32]; u32 num_vals, num_enums; };
enum { PROPS = 128 }; struct plane { u32 id; int rank[6]; };  /* rank: the place of CRTC_ID, CRTC_X, CRTC_Y, CRTC_W, CRTC_H and INPUT_SOURCE_VFREQ in the reply; id 0: no video plane recognized */
INL int read_props(int fd, u32 plane, u32 *ids, u64 *vals) { struct props q; q.ids = (unsigned long)ids; q.vals = (unsigned long)vals; q.n = PROPS; q.obj = plane; q.type = 0xeeeeeeee; q.pad = 0; return sys(54, fd, 0xc02064b9, (long)&q) < 0 || q.n > PROPS ? 0 : q.n; }
INL void find_plane(int fd, struct plane *p) {
    u32 planes[64], ids[PROPS]; u64 vals[PROPS]; struct cap c; c.val = 1; for (c.cap = 2; c.cap < 4; c.cap++) sys(54, fd, 0x4010640d, (long)&c);      /* see all the planes, and their properties */
    struct planeres r; r.ids = (unsigned long)planes; r.n = 64; r.pad = 0; p->id = 0; if (sys(54, fd, 0xc01064b5, (long)&r) < 0) return;
    for (u32 i = 0; i < r.n && i < 64 && !p->id; i++) {
        int n = read_props(fd, planes[i], ids, vals), hits = 0;
        for (int j = 0; j < n; j++) {
            struct prop t; t.vals = t.enums = 0; t.id = ids[j]; t.flags = t.num_vals = t.num_enums = 0; if (sys(54, fd, 0xc04064aa, (long)&t) < 0) continue;
            u32 x = 5381; for (const char *a = t.name; *a; a++) x = x * 33 ^ (u8)*a;      /* the names, by their hash: no string to relocate. The last one: INPUT_SOURCE_VFREQ, which only video planes have */
            int k = x == 0x3f6f7fb1u ? 0 : x == 0xa4d4d544u ? 1 : x == 0xa4d4d545u ? 2 : x == 0xa4d4d54bu ? 3 : x == 0xa4d4d554u ? 4 : x == 0x6527718u ? 5 : 6; hits |= 1 << k; if (k < 6) p->rank[k] = j;
        }
        if ((hits & 63) == 63) p->id = planes[i];
    }
}
/* r: x, y, width, height on the panel, and images read per second, in thousandths. 0: off, or unknown. 1: small window, a preview in a menu. 2: full screen, black bars aside. */
INL int place(int fd, const struct plane *p, int *r) {
    u32 ids[PROPS]; u64 v[PROPS]; if (!p->id || !read_props(fd, p->id, ids, v) || !v[p->rank[0]]) return 0;
    for (int k = 0; k < 5; k++) r[k] = (int)v[p->rank[k + 1]];
    for (int k = 0; k < 2; k++) { int excess = r[k] + r[k + 2] - (k ? HEIGHT : WIDTH); if (r[k] > 0 && excess > 0) r[k] -= excess; }      /* impossible: the position is still that of the previous video (after a 4:3 one, seen on the TV on 2026-12-28) */
    return r[2] < 64 ? 0 : r[2] >= WIDTH || r[3] >= HEIGHT ? 2 : 1;      /* it turns on as 8 x 8, for the time of one image */
}
/* When an app sets the TV to the rate of the film (24 to 30 Hz; HBO Max, seen on 2026-12-26), each image is read only once, instead of at 50 or 60 Hz: its duration, in ns. 0 otherwise. */
INL int film(const int *r) { return r[4] > 5000 && r[4] < 49000 ? 1000000000 / r[4] * 1000 + 1000000000 % r[4] * 1000 / r[4] : 0; }
INL int round_time(int film) { return film ? film + 2000000 : 21000000; }      /* time to be sure that a whole image has passed */
/* The formats already seen, the last one used first. */
enum { FORMATS = 16 };
struct memory { struct video v[FORMATS]; int n, attempt, told, shorts, field, cores, duration, below; };      /* duration: the last one measured for a small video, below: it has more than 500 lines (lock_on); cores: those it is allowed on (quiet_core). told: the bars the app knows, based on the frame of a video we cannot read. attempt: where to look for a video at the rate of the film (lock_on). shorts: times in a row we locked on to a video that seems to be 1080p but was not seen below line 540; field: the last one was interlaced */
/* Film: the early read on core 3, where the TV suspends it for much less time than elsewhere (90% of the stops below 0.1 ms, against 0.25 to 1.6; measured on 2026-12-28). At other rates, wherever the kernel wants: for an interlaced video, the TV takes this core for 2 ms at each field, and the early read could no longer measure anything there. Refused (other TV): nothing changes */
INL void quiet_core(struct memory *m, int film) { u32 c = film ? 8 : ~0u; if (m->cores != (int)c) { m->cores = c; sys(241, 0, 4, (long)&c); } }
INL void remember(struct memory *m, struct video v, int k) { for (; k > 0; k--) m->v[k] = m->v[k - 1]; m->v[0] = v; }      /* k: the place it had, or the one being freed */
INL int rank(const struct memory *m, const struct video *v) { int q = 0; while (q < m->n && !(m->v[q].width == v->width && m->v[q].height == v->height && close_to(m->v[q].line, v->line, 250))) q++; return q; }      /* where is this format? The same size can have several paces: 3.3 µs per line on Netflix in 1080p, 12.8 on YouTube */
INL void next_image(struct video *v) { do { v->zero += v->per; v->since++; } while ((int)(v->zero - now_ns()) < 60000); }
/* Does the scan go from one point to the other, at the right speed? 1: yes. 0: no. -1: we did not see it pass over the first one. The color of the second one must differ. */
INL int links(int fd, const struct video *v, int x1, int y1, int x2, int y2, int film) {
    u32 t1, t2; int l = (y2 - y1) * v->line; if (!watch(fd, x1, y1, now_ns() + round_time(film), &t1)) return -1;
    return watch(fd, x2, y2, t1 + l + 60000, &t2) && close_to(t2 - t1, l, 60000);
}
/* Does the scan go down to line y? Three tries, one per image. */
INL int reaches(int fd, const struct video *v, int y, int film) { for (int k = 0; k < 3; k++) if (links(fd, v, column(v->width), v->height * 3 / 10 + random_to(v->height * 4 / 10), column(v->width), y, film) > 0) return 1; return 0; }
/* The size of a video whose line duration, l, is known, as well as the frame where it is shown. The TV enlarges it at a fixed number of pixels per second: a panel line lasts the width of the frame in pixels, plus 121. Measured on 2026-12-26 to within 1%, from 360 to 2160 lines, in 16:9, in 4:3 and in a small window. fast at 2: the duration was only measured over about a hundred lines, to within 6%.
 * So a single known format gives all the others, without a search. Less than 12 ms per full-screen image: the other mode (fast: Netflix, and the first 60 ms of YouTube), where the TV reads the video without waiting for the panel. The same law holds there for the width of the video, instead of the frame: measured on 2026-12-27 from 640 to 1920 pixels, to within 1%. False if nothing fits.
 * shortcut: YouTube goes down to 144 lines; below 360, locking on sees nothing, and the screen alone gives the colors. */
INL int standard_height(int j, int fast) {                            /* the heights in 16:9: those of YouTube, 2160 (never faster than the panel), 1440, 1080, 720, 608, 480 and 360 lines; at the other pace, 1440, 1080, 936 (Twitch), 900, 720, 576, 540 and 480, then 0. No array: nothing to relocate */
    return fast ? ((j < 4 ? 360 | 270 << 10 | 234 << 20 : j < 7 ? 225 | 180 << 10 | 144 << 20 : 135 | 120 << 10) >> 10 * ((j - 1) % 3) & 1023) * 4 : ((j < 3 ? 270 | 180 << 10 | 135 << 20 : j < 6 ? 90 | 76 << 10 | 60 << 20 : 45) >> 10 * (j % 3) & 1023) * 8;
}
INL int deduce(const struct memory *m, int l, int wide, int tall, struct video *e, int fast) {
    int worst = l / (fast > 1 ? 12 : 32), seen = 0, big = wide * 9 / 16 > tall ? wide * 9 / 16 : tall;
    for (int i = 0; i < m->n; i++) {
        const struct video *c = &m->v[i]; int g = c->width * 9 / 16, duration = (g > c->height ? g : c->height) * c->line; if (!fast != duration >= 12000000 || (fast && !close_to(c->line * 10, (c->width + 121) * 16, c->width / 2))) continue;      /* neither one nor the other: a small window */
        duration = duration / 64 * (wide + 121) / (WIDTH + 121) * big / HEIGHT * 64;
        for (int j = fast ? 1 : 0; j < (fast ? 9 : 7); j++) {
            int h = standard_height(j, fast);
            int width = (wide * h / big + 1) & ~1, height = tall * h / big; if (tall > wide) { width = h; height = (h * tall / wide + 1) & ~1; if (height > HEIGHT) continue; } else if (close_to(wide * 9, tall * 16, tall / 4)) { width = fast ? h * 16 / 9 & ~7 : (h * 16 / 9 + 1) & ~1; height = h; }      /* upright, like a phone: 1080 is its width. 16:9: apart from the rounding of the frame; 480 lines: 854 wide on YouTube, 848 on Disney+, where reading further would return the color of the previous point */
            int t = fast ? c->line * (width + 121) / (c->width + 121) : duration / (tall > wide ? height : h), d = l - t; if (d < 0) d = -d;
            if (d < worst) { worst = d; seen = 1; e->width = width < WIDTH ? width : WIDTH; e->height = height; e->line = t; }
        }
    }
    return seen;
}
/* Small video at the fast pace: 540 or 576 lines, 900 or 936, pass almost as fast, and the measure of one image is only right within 5%. So we try from the tallest to the lowest, until the one whose scan reaches the last line. e: the closest one. fast: 2 if the measure is short, so less certain. Returns 1 if there was no doubt, more if we had to look, 0 if none fits. */
INL int settle(int fd, int l, int wide, int tall, struct video *e, int slow, int fast) {
    int big = wide * 9 / 16 > tall ? wide * 9 / 16 : tall, n = 0, j; struct video c = *e;
    for (j = 3; j < 9; j++) { int width = wide * standard_height(j, 1) / big & ~7; n += close_to(e->line * (width + 121) / (e->width + 121), l, fast > 1 ? l / 8 : l / 10); }
    if (n < 2 && fast < 2) return 1;
    for (j = 3, n = 1; j < 9; j++) {
        c.width = wide * standard_height(j, 1) / big & ~7; c.height = tall * standard_height(j, 1) / big; c.line = e->line * (c.width + 121) / (e->width + 121);
        if (close_to(c.line, l, fast > 1 ? l / 8 : l / 10) && n++ && (reaches(fd, &c, c.height - 4, slow) || reaches(fd, &c, c.height - 4, slow))) { *e = c; return n; }      /* twice: one interruption too many, and we would think it is less tall */
    }
    return 0;
}
/* Locks on to the video in one image: the time between two lines tells the duration of a line, hence the format, among those already seen. y: the line the scan has just passed; otherwise, any line at the top.
 * slow: the duration of an image of the film, 0 otherwise. 1: locked on, only the duration of an image is missing (burst), except for a film. 0: nothing passes, or the picture is too flat. Negative, unknown format: the opposite of the duration of a line. */
INL int lock_on(int fd, struct video *v, struct memory *m, int y, const struct plane *plane, int slow) {
    int side = WIDTH / 2, k = -1, y1, y2, f1, f2, f[5], small = 0; u32 t1, t2; y1 = (y < 0 ? upper_line(HEIGHT / 2) : y) + 360; y2 = y1 + 200;      /* small: film, the lines a video 960 pixels wide would have in this frame, 540 in 16:9 */
    if (slow) {                                             /* film: on the next image, between the two moments when the TV stops (300 and 2,000 µs after the first line), at all sizes of at least 530 lines. Or, depending on the previous attempt: 1, at the very top, before the first of these moments, for a lower video; 2, below the black bar of a very wide 4K film */
        if (place(fd, plane, f) && f[2] > WIDTH - 64) small = f[3] / 4;      /* 848 x 480 is not quite 16:9: some apps show it 3816 pixels wide */
        y1 = m->attempt == 1 ? 80 + random_to(8) : m->attempt ? 400 + random_to(80) : 290 + random_to(15); y2 = m->attempt == 2 ? y1 + 300 : (m->attempt && small ? small * 8 / 9 - small / 7 : 520) + random_to(11);      /* 8/9: 480 lines for 540, the smallest one we read */
    }
    if (!(f1 = watch(fd, slow ? 320 + random_to(530) : column(side), y1, now_ns() + (y < 0 || slow ? round_time(slow) : 6000000), &t1)) || !(f2 = watch(fd, slow ? 320 + random_to(530) : column(side), y2, t1 + 5000000, &t2))) {
        if (slow) { m->attempt = f1 ? !m->attempt : 2 - m->attempt / 2 * 2; return 0; }      /* film: one more image, and the app would do without the early read. Seen passing at the top and not at the bottom: maybe a small video; not seen at all: a black bar */
        side = 640; y1 = 185 + random_to(27); y2 = y1 + (f1 ? 290 : 96);      /* nothing: at the very top, a smaller video. If the scan went down to the first line aimed at, it has more than 500: the measure can be three times longer, and more accurate */
        if (!(f1 = watch(fd, column(side), y1, now_ns() + round_time(slow), &t1)) || !(f2 = watch(fd, column(side), y2, t1 + 9000000, &t2))) return 0;
    }
    if (slow ? f1 > 30 || f2 > 30 : f1 > 30 && f2 > 30) return 0;      /* two interruptions: on to the next image. Film: a single one is enough, they are long there and would change the format */
    int l = (int)(t2 - t1) / (y2 - y1), margin = 250 + l / 64, where, fast = y2 - y1 < 150 ? 2 : 1; struct video e;
    if (small && l > 1450 && l < 1950) {                   /* film in 480, 540 or 576 lines (Disney+ at the start, Paramount+, live TV). The duration alone is not enough: 6 to 12% between them, and a line sometimes passes 60 µs too early without anything telling; a 480-line video then passed for a 540-line one, and its bottom zones took the colors of the top (seen on the TV on 2026-12-28). Lower in the same image, does the scan pass line 500, 572, 620? If they disagree: on to the next image. Nothing to see there (black bottom), or too late: it takes two similar durations in a row */
        int d = l < 1645 ? 1555 : l < 1785 ? 1734 : 1837, i = m->below, s = i ? 1734 : 1555, certain = 1, before = m->duration, x = 320 + random_to(530); u32 t, c;
        for (; i < 3; i++) {
            int bottom = small * (125 + 18 * i - (i > 1) * 6) / 135, seen = i ? i > 1 ? 2248 : 1837 : 1734; if (bottom < y2) { s = seen; continue; }
            if (!aim(fd, x, bottom, &c)) quit(4);
            if (watch(fd, x, bottom, t2 + (bottom - y2) * 1837 + 40000, &t)) s = seen; else if ((int)(t - t2) > (bottom - y2) * 1734) return 0; else { certain = (c >> 10 & 1023) > 80; break; }
        }
        m->duration = close_to(l, 1645, 30) || close_to(l, 1785, 25) ? 0 : d; if (!certain && i == 1 && !m->below) { m->attempt = m->below = 1; return 0; }      /* a black bar hides line 572: on the next image, we aim at it without going through the bar */
        m->below = 0; if (certain || i > 1 ? d != s : !before || m->duration != before) return 0; l = d;
    }
    where = place(fd, plane, f);
    if (!where) { f[2] = WIDTH; f[3] = HEIGHT; }            /* not shown yet: probably 16:9, the frame will tell later */
    if ((slow = where ? film(f) : 0)) { if ((!deduce(m, l, f[2], f[3], &e, fast) && !deduce(m, l, f[2], f[3], &e, 0)) || (e.width < 840 && e.height < 700) || e.height < 400 || slow > 50000000) return -l; }      /* fast up to 1080p; beyond, the same as at 60 Hz, whether the panel is at 96, 100 or 120 Hz (measured on 2026-12-27 in 1440p and 2160p, at 24, 25 and 30 images per second). Below 480 lines in 16:9 (400 in 2.39), three images only give two points to the top zones; below 20 images per second, the lead would be over before we had read everything again: the screen alone is enough */
    else if (!deduce(m, l, f[2], f[3], &e, 0) && !(where && deduce(m, l, f[2], f[3], &e, fast))) {
        for (int i = 0; i < m->n; i++) if (close_to(l, m->v[i].line, margin) && (k < 0 || m->v[i].height < m->v[k].height)) k = i;
        int wide = 0; while (k >= 0 && m->v[k].height * 16 < m->v[k].width * 9 && (wide = 1) && reaches(fd, &m->v[k], m->v[k].height + 4, slow)) {      /* wider than 16:9: a taller format may have the same pace */
            int q = -1; for (int i = 0; i < m->n; i++) if (close_to(l, m->v[i].line, margin) && m->v[i].height > m->v[k].height && (q < 0 || m->v[i].height < m->v[q].height)) q = i;
            k = q;
        }
        if (k >= 0) e = m->v[k]; else if ((where || !deduce(m, l, HEIGHT * 4 / 3, HEIGHT, &e, 0)) && !deduce(m, l, f[2], f[3], &e, fast) && (where || !deduce(m, l, HEIGHT * 4 / 3, HEIGHT, &e, fast))) return -l;
        if (wide && (!(f1 = watch(fd, column(side), y1, now_ns() + round_time(slow), &t1)) || !(f2 = watch(fd, column(side), y2, t1 + 5000000, &t2)))) return 0;      /* images have passed */
    }
    int field = 0; if (side == WIDTH / 2) m->shorts = 0;
    else if (!slow && e.width == WIDTH / 2 && e.height == HEIGHT / 2 && e.line < 4000 && (m->field || ++m->shorts > 3)) {      /* interlaced (broadcast TV, 1080i): the TV receives 50 fields of 540 lines per second, at the same pace as in 1080p, and only turns them into images afterwards (measured on 2026-12-27) */
        struct video c = e; c.height = HEIGHT / 4; m->shorts = 0; m->field = field = reaches(fd, &c, c.height - 8, 0) && !reaches(fd, &c, c.height + 60, 0);
        if (field) { e = c; fast = 1; y1 = 250 + random_to(30); y2 = 450; /* the TV stops at each field, between lines 85 and 230 */ if (!(f1 = watch(fd, column(e.width), y1, now_ns() + round_time(0), &t1)) || !(f2 = watch(fd, column(e.width), y2, t1 + (y2 - y1) * e.line + 60000, &t2)) || f1 + f2 > 60) return 0; }      /* images have passed */
    }
    if (!slow && !field && ((f1 + f2 > 44 && (f1 + f2 > (y2 - y1) * e.line / 4000 || !close_to(l, e.line, e.line / 50))) || (fast > 1 && e.width == WIDTH / 2))) return 0;      /* measure interrupted, or short, and far from the mark: 936 lines would pass for 1080. Interrupted for more than a quarter of its duration, it is only right by chance: broadcast TV passed for 1440p, and lost half a second each time (seen on the TV on 2026-12-28) */
    if (k < 0 && e.width < 1900 && e.line < 3000 && !(small && e.width < 1100)) {
        if (plane->id && !where) return 0;                      /* not shown yet: YouTube starts with three or four images at this pace, then takes that of the panel. We wait and see */
        int n = fast > 1 && f1 + f2 > 44 ? 0 : settle(fd, l, f[2], f[3], &e, slow, fast); if (!n) return 0;
        if (n > 1) { y1 = 430000 / e.line; if (y1 < e.height / 5) y1 = e.height / 5; y1 += random_to(e.height / 16); y2 = e.height * 5 / 6; if (!(f1 = watch(fd, column(e.width), y1, now_ns() + round_time(slow), &t1)) || !(f2 = watch(fd, column(e.width), y2, t1 + (y2 - y1) * e.line + 60000, &t2)) || f1 + f2 > 60) return 0; }      /* images have passed. 430 µs: after the first stop of the TV */
    }
    e.zero = t1 - y1 * e.line; e.zero += (int)(t2 - y2 * e.line - e.zero) / (f1 + f2) * f1; e.per = e.film = slow; e.sure = 1; e.since = 1; e.calls = e.jump = 0; e.l0 = e.width; e.h0 = e.height; e.cl = e.ch = 0; e.field = field;
    *v = e; if (k >= 0) remember(m, e, k); return 1;
}
/* Waits for a video, for as long as it takes, sleeping: the point aimed at changes value when the scan passes over it. Full search, 1 to 3 s, only for a format unknown six times in a row (unknown: 6 if we already know it is): YouTube starts with three or four images at another pace. */
INL void search(int fd, struct video *v, struct memory *m, int unknown, const struct plane *plane) {
    m->duration = m->below = 0;
    for (int k = 0, before = 0;; k++) {
        u32 a, b; int y = 282 + random_to(78), x = k & 1 ? 320 + random_to(320) : column(WIDTH / 2), r, f[5]; if (k % 8 == 6) y += 180;      /* where there is a picture at all sizes, from 360 to 2160 lines: the top of a 4K film in 2.39 is black down to line 277; in 2.76, down to 389 */
        if (k % 6 == 0) heartbeat(); if (stopped(fd)) quit(0);
        int where = place(fd, plane, f), slow = where ? film(f) : 0, left = slow ? 44 : 21; quiet_core(m, slow);      /* left: time for an image to pass, in ms */
        if (where == 2) {                                      /* we may not be able to read it, but we know where it is: the screen alone would take 3 s to find its bars */
            int h = f[0] > 0 ? (f[0] + 4) / CELL : 0, b = f[1] > 0 ? (f[1] + 4) / CELL : 0;
            if (m->told != (h << 8 | b)) { char o[12], *w = o; m->told = h << 8 | b; *w++ = 'B'; *w++ = ' '; w = put(w, h, 1); *w++ = ' '; w = put(w, b, 1); *w++ = '\n'; if (sys(4, 1, (long)o, w - o) != w - o) quit(0); }
        }
        if (!aim(fd, x, y, &a)) quit(4);
        do { sleep_us(1000); if (!aim(fd, x, y, &b)) quit(4); } while (a == b && --left);
        if (a == b) { if (unknown > 5) unknown = 0; continue; }      /* nothing passes any more: what follows may be another video, of a known format */
        r = 0; for (int i = slow ? 3 : 1; unknown < 6 && i && !r; i--) r = lock_on(fd, v, m, y, plane, slow);      /* film: a failed attempt starts again on the next image; going back through the wait above would cost one more */
        if (unknown < 6 && !r) continue;
        if (unknown < 6 && r > 0) return;
        if (unknown < 6) { unknown = close_to(r, before, 200 - r / 64) ? unknown + 1 : 0; before = r; if (unknown < 5) continue; }      /* an attempt can be wrong */
        if (slow || place(fd, plane, f) == 1) { unknown = 0; sleep_us(50000); continue; }      /* small window (preview, settings): a pace that depends on its size, and the app does not take early colors from it. Film: the search relies on at least 50 images per second, the screen alone gives the colors */
        if (!size(fd, v) || !pace(fd, v) || place(fd, plane, f) == 1) { unknown = 0; continue; }      /* otherwise we would do it again endlessly: it cannot measure an interlaced video, which locking on recognizes (seen on the TV on 2026-12-28) */
        v->per = v->sure = v->field = v->jump = 0; unknown = 0; k = 0;
        int q = rank(m, v); if (q == m->n) { if (q < FORMATS) m->n++; else q--; }
        remember(m, *v, q);
        char o[FORMATS * 48 + 4], *w = o; *w++ = 'G';
        for (int i = 0; i < m->n; i++) { int t[5]; t[0] = m->v[i].width; t[1] = m->v[i].height; t[2] = 0; t[3] = m->v[i].line; t[4] = 1; for (int j = 0; j < 5; j++) { *w++ = j ? ',' : ' '; w = put(w, t[j], 1); } }      /* 0 and 1: place of the lock on the panel, no longer used */
        *w++ = '\n'; if (sys(4, 1, (long)o, w - o) != w - o) quit(0);
    }
}
/* A format given back by the app. False if it is damaged. */
INL int parse_format(const char *c, struct video *v) {
    int t[5], k = 0; for (; k < 5; k++) { t[k] = 0; if (*c < '0' || *c > '9') return 0; while (*c >= '0' && *c <= '9') { if (t[k] > 99999999) return 0; t[k] = t[k] * 10 + *c++ - '0'; } if (*c && *c++ != ',') return 0; }
    if (*c || t[0] < 640 || t[0] > WIDTH || t[1] < 360 || t[1] > HEIGHT || t[2] > 25000000 || t[3] < 500 || t[3] > 60000 || t[4] < 1 || t[4] > 2) return 0;
    v->width = t[0]; v->height = t[1]; v->line = t[3]; return 1;
}

__attribute__((used, noreturn)) static void start_c(long *pile) {
    int argc = pile[0]; char **argv = (char **)(pile + 1);
    u8 rect[ZONES * 4]; int zones = 0;
    if (argc >= 3) for (const char *c = argv[1]; c[0] && c[1] && zones < ZONES * 4; c += 2) rect[zones++] = hex(c[0]) << 4 | hex(c[1]);
    zones /= 4; if (!zones) quit(2);
    int early = argc >= 4, sets = early ? SETS_EARLY : SETS;
    int fd = sys(5, (long)argv[2], 2, 0), prio = 1;
    u32 cores = ~8u; if (!early) sys(241, 0, 4, (long)&cores);      /* the screen leaves core 3 to the early read (quiet_core): two readers of equal priority on one core would wait for each other */
    if (fd < 0 || sys(156, 0, 1, (long)&prio) < 0) quit(9);      /* SCHED_FIFO: otherwise the kernel oversleeps by up to 1 ms, and the value is that of another point */

    struct zone z[ZONES]; struct point p[SETS][MAX_POINTS]; int n[SETS], total[ZONES], val[MAX_POINTS], y[ZONES][3], known = 0, mutes = 0, repeats = 256, skipped = 0;     /* y, known: tracked colors, and how many; repeats: usual share, out of 256, of the screen points that repeat the previous one; skipped: images in a row that have more of them */
    u32 score = 0, variance[ZONES][3]; int repeated = 0, parts[8]; for (int i = 0; i < 8; i++) ((volatile int *)parts)[i] = 100;       /* score of a cut, on the previous image; repeated: the last cut already followed another one; parts: film, points that really change, in %, on the last images */
    u32 values[ZONES][PER_ZONE], prior[ZONES][PER_ZONE], seen[ZONES][PER_ZONE], cut = 0, laid = -1000; for (int i = 0; i < ZONES * PER_ZONE; i++) { ((volatile u32 *)seen)[i] = -1000; ((volatile u32 *)values)[i] = 0; }      /* value of each point, that of the previous read, and the image when it was read */
    struct bar bv, bh; bv.here = bh.here = bv.seen = bh.seen = 0; bv.least = BAR_V; bh.least = BAR_H; int ph = 0, pv = 0;      /* ph, pv: the bars the zones are laid out for */
    struct edge top_bottom, sides; clear(&top_bottom); clear(&sides); top_bottom.haste = sides.haste = HASTE; top_bottom.allowed = sides.allowed = top_bottom.denied = sides.denied = top_bottom.logo = sides.logo = top_bottom.held = sides.held = top_bottom.wait = sides.wait = top_bottom.proof = sides.proof = top_bottom.widest = sides.widest = top_bottom.last_bar = sides.last_bar = top_bottom.again = sides.again = top_bottom.inside = sides.inside = top_bottom.vivid = sides.vivid = top_bottom.rising = sides.rising = top_bottom.best = sides.best = top_bottom.np = sides.np = 0; lay_out(rect, zones, 0, 0, z); spread(z, zones, p, n, total, sets, STEP, 0);
    struct panel d; d.num = d.raw = d.sync = 0; d.per = d.locked = d.duration = d.late = d.doubt = d.sure = 0;
    struct video v; v.width = WIDTH / 2; v.height = HEIGHT / 2; v.film = v.field = 0; int flats = 0, step = STEP; u32 checked = -1000, bottom_at = -1000, on_time = 0;      /* last images: lock checked, height checked, witness on time */
    struct memory formats; formats.n = formats.attempt = formats.shorts = formats.field = formats.cores = 0; formats.told = -1; for (int i = 4; i < argc && formats.n < FORMATS; i++) if (parse_format(argv[i], &formats.v[formats.n]) && rank(&formats, &formats.v[formats.n]) == formats.n) formats.n++;
    struct plane plane; int told = -1; u32 born = 0, prev = SKIPPED; int low = 0, changed = 0, moving = 0; if (early) { find_plane(fd, &plane); search(fd, &v, &formats, 0, &plane); }      /* told: the place and the bars the app knows; to be told again for each video */
    for (u32 image = 0;; image++) {
        int where = 0; if (early) {
            if (closed(&sides, &top_bottom) || stopped(fd)) quit(0);      /* no more sync, or no more app: stop touching the registers */
            int f[5]; where = place(fd, &plane, f); if (where && film(f) != v.film) { search(fd, &v, &formats, 0, &plane); changed = 1; continue; }      /* the TV has just taken the rate of the film, or left it */
            if (!where) v.cl = 0;                              /* off: next, it will be another video */
            else if (f[2] != v.cl || f[3] != v.ch) {
                if (v.cl && (v.line > v.width * 2 || v.width == WIDTH)) moving = 7;      /* a menu opens or closes: the pace follows its frame, 5 images later (except the other mode, which does not depend on it) */
                else {                                      /* it has just been shown: its frame refines its size. If the pace is that of another mode, it at least tells whether it is less tall (21:9) or less wide (4:3) than 16:9 */
                    struct video e = v; int d = f[2] * 9 - f[3] * 16;
                    if (!deduce(&formats, v.line, f[2], f[3], &e, 0) && !deduce(&formats, v.line, f[2], f[3], &e, 1) && where == 2 && close_to(v.l0 * 9, v.h0 * 16, v.h0 / 4)) { e.width = d < -400 ? v.h0 * f[2] / f[3] : v.l0; e.height = d > 400 ? v.l0 * f[3] / f[2] : v.h0; }
                    if (!v.field && (!close_to(e.width, v.width, 3) || !close_to(e.height, v.height, 3))) { v.zero += (v.line - e.line) * (v.height / 2); v.width = e.width; v.height = e.height; v.line = e.line; changed = 1; }
                }
                v.cl = f[2]; v.ch = f[3];
            }
            if (moving && !--moving) { search(fd, &v, &formats, 0, &plane); changed = 1; }      /* stable frame, and pace too: everything has to be measured again */
            /* Film: a single read per image, not to be wasted. At least 31 µs between two points (less: more attempts, but no more points read, measured on the TV), and everything read again in three images. */
            int q = v.film || STEP * v.height / HEIGHT * v.line < 13000 ? (31000 / v.line + 1) * HEIGHT / v.height + 1 : STEP;      /* likewise below 720 lines, scanned in 1 ms */
             if (q < STEP) q = STEP; if (q != step || sets != (v.film ? SETS_FILM : SETS_EARLY)) { step = q; sets = v.film ? SETS_FILM : SETS_EARLY; lay_out(rect, zones, ph, pv, z); if (v.film || step > SPARSE) thicken(z, zones); spread(z, zones, p, n, total, sets, step, v.film && ph); changed = 1; }
            if (changed) { changed = 0; told = -1; born = image; prev = SKIPPED; low = 0; known = flats = 0; on_time = checked = image; bottom_at = image - 1000; top_bottom.haste = sides.haste = HASTE; top_bottom.widest = sides.widest = 0; for (int i = 0; i < ZONES * PER_ZONE; i++) ((volatile u32 *)seen)[i] = image - 1000; }      /* another video, or another size: nothing we have read holds any more */
            int h = where == 1 ? 0 : bh.here, k = where == 1 ? 0 : bv.here; if (where == 2) { h = (f[0] + h * CELL * f[2] / WIDTH + 4) / CELL; k = (f[1] + k * CELL * f[3] / HEIGHT + 4) / CELL; if (h < 0) h = 0; if (k < 0) k = 0; }      /* the bars of the screen: those around the video, and those it contains; none if it overflows (zoom of the TV) */
            int spot = where | (v.field ? 2 : cable(&v) ? 3 : is_large(&v)) << 2;      /* and its kind: the delay of the screen depends on it; 2560 x 1080 and 1080 x 1920 behave like 1080p (measured on 2026-12-28) */
            if (told != (spot << 16 | h << 8 | k)) { formats.told = -1;           /* the app gives the bars to the screen reader, so that both look at the same zones, and the place to the engine */
                char o[24], *w = o; if (told < 0 || told >> 16 != spot) { *w++ = 'F'; *w++ = ' '; *w++ = '0' + where; *w++ = ' '; *w++ = '0' + (spot >> 2); *w++ = '\n'; }
                *w++ = 'B'; *w++ = ' '; w = put(w, h, 1); *w++ = ' '; w = put(w, k, 1); *w++ = '\n'; if (sys(4, 1, (long)o, w - o) != w - o) quit(0);
                told = spot << 16 | h << 8 | k;
            }
            if (moving) { heartbeat(); sleep_us(16000); continue; }
            quiet_core(&formats, v.film); if (v.per) next_image(&v);
        }
        else do if (!next_frame(fd, &d) || closed(&sides, &top_bottom)) quit(0); while (d.locked < 6);
        int j = image % sets, reads = 0;
        for (int i = 0; i < n[j]; i++) if (p[j][i].zone == PROBE) p[j][i].x = (image * 40503 + p[j][i].y * 25214 & 65535) * WIDTH >> 16;      /* never twice in the same place */
        int witness = 0, jump = v.film ? 56000 / (step * v.height / HEIGHT * v.line) + 1 : 1; if (early) for (int k = 0; k < (v.film ? 16 : 6); k++) {      /* the witness: a point whose color is not that of the previous point, according to the last read. Film: the last one aimed at before it, at least 56 µs earlier */
            const struct point *w = &p[j][witness = jump + random_to(n[j] - jump)], *u = w - jump; if (w->zone != PROBE && u->zone != PROBE && differs(values[w->zone][w->rank], values[u->zone][u->rank])) break;
        }
        int outcome = early ? burst(fd, &v, p[j], n[j], witness, (u32 *)val, step) : read_points(fd, d.sync + START * 1000, d.per, p[j], n[j], val); if (!outcome && early) { search(fd, &v, &formats, 0, &plane); changed = 1; continue; } if (!outcome) quit(4);
        if (!early) {                                      /* The clock has just changed, or is about to: badly set, it returns the value of the previous point. If more points than usual repeat, we keep the colors for one more image; but not for long, the picture may have become flat. Reliable clock: it is even almost certain, a single image is enough (seen on the TV on 2026-12-28: each cut to black waited 50 ms). */
            int good = 0, equal = 0, before = 0, doubt = d.sure < 16 || !close_to(d.late, 15000, 30000), enough = doubt ? PATIENCE : 2; for (int i = 0; i < n[j]; i++) if (val[i] != SKIPPED) { equal += good++ && val[i] == val[before]; before = i; }
            int part = equal * 256 / (good + 1); if (part > repeats + (doubt ? 16 : 64) && ++skipped < enough) continue;
            repeats = skipped < enough ? repeats + (part - repeats) / 4 : part; skipped = 0;
        }
        if (early) {                                       /* Still locked on? Otherwise the register does not change from one point to the next; but a flat picture gives the same thing: we then watch the scan pass. */
            int good = 0, equal = 0, run = 0, longest = 0, before = 0, other = 0, t = 0, hidden = plane.id && !where && image - born < 20;      /* run: equal points in a row; t: the end of the longest run; other: the last point of a different color than the one after it; hidden: not shown yet, its frame will soon tell its size */
            for (int i = 0; i < n[j]; i++) if (val[i] != SKIPPED) { if (good++ && val[i] == val[before]) { equal++; if (++run >= longest) { longest = run; t = i; } } else { run = 0; other = before; } before = i; }
            int flat = good > 4 && equal == good - 1, lost = v.film ? good > 4 && (equal * 16 >= (good - 1) * 15 || run > 9) : equal * 4 >= (good - 1) * 3, dark = black((val[t] >> 2 & 255) | (val[t] >> 12 & 255) << 8 | (val[t] >> 22 & 255) << 16);
            if (outcome > 1) on_time = image;
            flats = flat ? flats + 1 : 0;
            if (low && !hidden) { low = 0; bottom_at = image - 1000; }
            if (flats > 30) { search(fd, &v, &formats, 0, &plane); changed = 1; }      /* nothing for 0.5 s: video removed, or long black picture */
            else if (on_time != image && equal * 4 >= good && (lost || image - on_time > 5) && image - checked > (v.sure < 8 || (v.film && lost && !dark) ? 0 : v.film ? 4 : 10)) {      /* the witness did not fall, and the points repeat: lost? Film: on each image as long as we get no color from it */
                struct video w = v; int r = lock_on(fd, &w, &formats, -1, &plane, v.film); checked = image;
                if (r > 0) { int e = (int)(w.zero - v.zero) % v.per; if (e > v.per / 2) e -= v.per; if (e < -v.per / 2) e += v.per; if (w.l0 != v.l0 || w.h0 != v.h0 || !close_to(w.line, v.line, 250) || !close_to(e, 0, 20000)) { v = w; changed = 1; } }      /* restarted: another moment, or another format */
                else if (r < 0) { search(fd, &v, &formats, 0, &plane); changed = 1; }
            } else if (!low && image - on_time < 2 && run > 5 && !dark && image - bottom_at > 120) {      /* the bottom repeats the same point: flat picture, or a video less tall than expected */
                struct video w = v; const struct point *a = &p[j][other], *b = &p[j][before]; int r = 0, shorts = 0; bottom_at = image;
                for (int k = 0; k < (hidden ? 1 : 3) && r < 1; k++) { u32 q; if (shorts) watch(fd, column(v.width), v.height / 5, now_ns() + round_time(v.film), &q); r = links(fd, &v, a->x * v.width / WIDTH, a->y * v.height / HEIGHT, b->x * v.width / WIDTH, b->y * v.height / HEIGHT, v.film); shorts += !r; }      /* after a short attempt, the register kept the color of the first point: another one first, otherwise we would not see it pass again */
                if (r < 1 && hidden) low = 1;
                else if (r < 1 && shorts > 1) {                   /* twice: the video is less tall, of another pace, or interlaced: after a film, locking on only looked above line 531 (shorts) */
                    formats.shorts = 3; r = lock_on(fd, &w, &formats, -1, &plane, v.film); changed = 1; if (r > 0 && (w.l0 != v.l0 || w.h0 != v.h0 || w.film != v.film || !close_to(w.line, v.line, 250))) v = w;
                    else search(fd, &v, &formats, r > 0 ? 6 : 0, &plane);      /* r < 0: a single measure, maybe spoiled by an interruption; the full search takes 3 s */
                }
            }
            if (changed || low || (on_time != image && lost && !dark)) { heartbeat(); continue; }      /* lost: no color, rather than a wrong one */
        }
        if (!early) prev = SKIPPED; for (int i = 0; i < n[j]; i++) if (val[i] == SKIPPED) prev = early ? prev : SKIPPED; else {      /* when early, a skipped point was not aimed at, and the value before the first one is that of the last one of the previous image: without it, nothing denied a 90-pixel bar left by a film in a 480-line video, whose second point is lower (seen on the TV on 2026-12-28) */
            const struct point *q = &p[j][i]; int bottom = q->y >= HEIGHT / 2, dx = q->x < WIDTH / 2 ? q->x : WIDTH - 1 - q->x, dy = bottom ? HEIGHT - 1 - q->y : q->y; reads++;
            if (dx >= bh.here * CELL && (!bottom || dx < WIDTH / 5)) note_point(&top_bottom, dy, BAR_V, val[i], prev, q->x / 15);      /* at the bottom, only the sides count: subtitles do not cancel the bar */
            if (dy >= bv.here * CELL) note_point(&sides, dx, BAR_H, val[i], prev, q->y / 9);
            if (dx < bh.here * CELL && dy >= bv.here * CELL) inside(&sides, val[i], prev); else if (dx >= bh.here * CELL && dy < bv.here * CELL && (!bottom || dx < WIDTH / 5)) inside(&top_bottom, val[i], prev); prev = val[i];
            if (q->zone == PROBE) continue;
            prior[q->zone][q->rank] = values[q->zone][q->rank]; values[q->zone][q->rank] = val[i]; seen[q->zone][q->rank] = image;
        }
        if (image % 4 == 0 || top_bottom.haste || sides.haste) {
            int lh = 64 - start(&top_bottom, BAR_V, 0) * W / H, lv = 64 - start(&sides, BAR_H, 0);      /* a quarter of the useful picture: a vertical video only takes a third of the screen */
            int lit = is_lit(p, n, sets, values, seen, image, start(&sides, BAR_H, lh) * CELL, start(&top_bottom, BAR_V, lv) * CELL);
            if (image % 4 == 0 || top_bottom.haste) judge(&top_bottom, &bv, BAR_V, early && v.film ? 5 : 1 + early, lit, lv); if (image % 4 == 0 || sides.haste) judge(&sides, &bh, BAR_H, early && v.film ? 5 : 1 + early, lit, lh);
        }
        if (ph != bh.here || pv != bv.here) {
            if (!early && (!close_to(ph, bh.here, 3) || !close_to(pv, bv.here, 3))) { char o[2]; o[0] = 'B'; o[1] = '\n'; if (sys(4, 1, (long)o, 2) != 2) quit(0); }      /* the screen found its bars by itself: the engine must not take this jump for a cut (seen on the TV on 2026-12-28: early read lost for 3.6 s) */
            if (!close_to(ph, bh.here, 3) || !close_to(pv, bv.here, 3)) { cut = image; for (int i = 0; i < ZONES * PER_ZONE; i++) ((volatile u32 *)seen)[i] = image - 1000; }      /* other zones: the previous colors are worth nothing any more. A bar corrected by one or two cells: nearly the same points */
            laid = image; ph = bh.here; pv = bv.here; clear(&top_bottom); clear(&sides); lay_out(rect, zones, ph, pv, z); if (v.film || step > SPARSE) thicken(z, zones); spread(z, zones, p, n, total, sets, step, v.film && ph);
        }

        /* A cut? The points just read, compared with the tracked color and also with their own previous value (still picture: no gap), all zones together.
         * The score is 0.2 when the picture moves, and 4 to 10 at a cut that changes the colors (72 s of film). Above 3.75 on average over two images in a row, the previous values are worth nothing any more. */
        u32 sum = 0, counted = 0, before = score; int compared = 0, turned = 0, real = 0;
        for (int k = 0; k < zones && known == zones; k++) {
            u32 recent[PER_ZONE], old[PER_ZONE]; int nf = 0, c[3], cv[3]; if (z[k].twin < k) continue;
            for (int i = 0; i < total[k]; i++) if (seen[k][i] == image) { compared++; turned += has_turned(values[k][i], prior[k][i]); old[nf] = prior[k][i]; recent[nf++] = values[k][i]; }
            if (!nf) continue;
            mean(recent, nf, c); mean(old, nf, cv); u32 a = surprise(y[k], c, nf, variance[k]), b = surprise(cv, c, nf, variance[k]);
            if (b < a) a = b; real |= a > 150; sum += a > 256 ? 256 : a; counted++;      /* no zone decides alone */
        }
        score = counted ? sum / counted : 0;
        /* Partial cut of a film (filmed on 2026-12-27): when only the sides change, the score, an average of all the zones, does not see it, and the color came in small steps, 0.4 s too late. But many more points change, at once, than on any image of the last two rounds; a motion, on the other hand, rises little by little.
         * On three films, and partial cuts taken from them: 60% recognized instead of 11, 3 more false ones per minute. */
        int part = compared ? turned * 100 / compared : 100, most = 0; for (int i = 1; i <= 2 * SETS_FILM; i++) if (parts[(image - i) & 7] > most) most = parts[(image - i) & 7];
        parts[image & 7] = part; int together = real && part > most + 15;
        if (known < zones) cut = v.film ? born : image;
        else if (v.film ? (score > 110 || together) && image - cut >= SETS_FILM : score + before > 2 * 60 && (image - cut > 12 || (image - cut == 1 && !repeated))) { repeated = image - cut == 1; cut = image; score = 0; }      /* == 1: the cut fell in the middle of the previous image, whose top still showed the old shot. Only once: judged on the few points of one image, a cut would see another one on each image */

        /* Film: the TV shows the image ~200 ms after reading it (116 ms at 60 Hz), much more than the delay of the lights. So a cut waits until all the points have been read again: it goes out right the first time, still ~120 ms before the screen. At the start, likewise: nothing before everything has been read. */
        int waiting = v.film && image - cut < SETS_FILM - 1 - is_large(&v);      /* in 4K and 1440p, scanned at the pace of the panel, the lead is 40 to 50 ms shorter (measured on 2026-12-27): one image less, otherwise the lights drag at 30 images per second. Two thirds of the points are enough, the rest refines */
        struct stamp t = now(); char line[24 + ZONES * 12], *q = line;
        *q++ = early ? 'A' : 'P'; *q++ = ' '; q = put(put(q, t.s, 1), t.ns / 1000, 100000); *q++ = ' ';
        u32 all[MAX_POINTS], divided[3]; int nt = 0, common[3]; if (early && image - born < (u32)sets) for (int i = 0; i < n[j]; i++) if (val[i] != SKIPPED) all[nt++] = val[i];
        if (nt) { mean(all, nt, common); gauge(divided, all, nt, common, 1); }      /* the very start: the color of the whole picture, and its contrast */
        for (int k = 0; k < zones; k++) {
            u32 good[PER_ZONE]; int nb = 0, *c = y[z[k].twin];
            if (z[k].twin == k) for (int i = 0; i < total[k]; i++) if (image - seen[k][i] < 6 * sets && (int)(seen[k][i] - cut) >= 0) good[nb++] = values[k][i];      /* a skipped point keeps its value, but not for long */
            if (nb && !waiting) { int m[3], fresh = known == k || image - cut < sets || image - laid < 2u * sets || (early && (v.sure < (v.film ? 6 : 20) || (nb < total[k] && image - cut < (v.film ? 2 : 6) * sets)));      /* when early, one read out of five is lost: direct as long as points are missing, the clock is new, or the zones have just moved */
                mean(good, nb, m); gauge(variance[k], good, nb, m, fresh);
                if (nt && nb < total[k]) {                  /* so few points, and contradicting each other (credits, white on black), make a random average (seen on the TV on 2026-12-28: a light at 93% for two points): it is pulled towards that of the whole picture, all the more as they are few and divided. Waiting for the others would cost 17 ms per image at launch */
                    const u32 *e = nb < 4 ? divided : variance[k]; u32 w = e[0] > e[1] ? e[0] : e[1]; if (e[2] > w) w = e[2];      /* 19600 (35/255, squared): by how much the zones of one picture usually differ */
                    int part = nb * 4096 / (nb * 16 + (int)(w / 1225) * (total[k] - nb) / total[k]); for (int i = 0; i < 3; i++) m[i] = common[i] + (m[i] - common[i]) / 256 * part;
                }
                if (fresh) for (int i = 0; i < 3; i++) c[i] = m[i]; else smooth(c, m, nb, variance[k], early ? v.per : d.per, v.film ? 10 : early ? 6 : 4, early ? 1000 : 250);      /* when early, only real changes count: the app takes the rest from the screen */ }
            if (known == k && !waiting && (z[k].twin < k || (v.film && image - born < 9 ? nb && nb * 2 >= total[k] : nb))) known++;      /* film: at least half of its points, if it does not take too long */
            for (int i = 0; i < 3; i++) for (int b = 12; b >= 0; b -= 4) { u32 h = c[i] >> 4 >> b & 15; *q++ = h < 10 ? '0' + h : 'a' + h - 10; }
        }
        if (known < zones || !reads) { if (++mutes > 100) quit(4); continue; }
        mutes = 0; *q++ = '\n';
        if (sys(4, 1, (long)line, q - line) != q - line) quit(0);
    }
}
