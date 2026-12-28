/* Color of the edge of the picture for each light. No dependency: tested on a computer by test_edges.c. */
typedef unsigned int u32; typedef unsigned char u8;
#define INL static inline __attribute__((always_inline))
enum { W = 128, H = 72, BLACK = 10, BAR_V = 18, BAR_H = 46 };        /* black bars: 25% at the top/bottom, 36% on the sides at most */

INL int black(u32 p) { return (p & 255) <= BLACK && (p >> 8 & 255) <= BLACK && (p >> 16 & 255) <= BLACK; }
/* Black bar at the top and bottom (or left and right). At the bottom, only the sides count: subtitles do not cancel the bar. */
INL int bar_at(const volatile u32 *t, int sides) {
    int max = sides ? BAR_H : BAR_V, along = sides ? H : W;
    for (int e = 0; e < max; e++) for (int i = 0; i < along; i++) {
        if (!black(sides ? t[i * W + e] : t[e * W + i])) return e;
        if (!sides && i >= W / 5 && i < W - W / 5) continue;
        if (!black(sides ? t[i * W + W - 1 - e] : t[(H - 1 - e) * W + i])) return e;
    }
    return max;
}
/* A bar goes away at once, but is only accepted after ~1 s: a dark scene is not one. */
struct bar { int here, least, seen; };
INL void follow(struct bar *b, int v, int max) {
    if (v >= max) return;                                               /* all black: we cannot tell */
    if (v < b->here) { b->here = v; b->least = max; b->seen = 0; }
    if (v < b->least) b->least = v;
    if (++b->seen >= 90) { b->here = b->least; b->least = max; b->seen = 0; }
}
/* Average of a rectangle x0,y0,x1,y1, in 1/255 of the useful picture (black bars excluded), like Hyperion: three components on 16 bits (255 = 65280), in the order of the picture. */
INL void area_mean(const volatile u32 *t, const u8 *r4, int bh, int bv, u32 *o) {
    int l = W - 2 * bh, h = H - 2 * bv;
    int x0 = bh + r4[0] * l / 255, x1 = bh + r4[2] * l / 255, y0 = bv + r4[1] * h / 255, y1 = bv + r4[3] * h / 255;
    if (x1 <= x0) x1 = x0 + 1; if (y1 <= y0) y1 = y0 + 1;
    u32 a = 0, b = 0, c = 0, n = (x1 - x0) * (y1 - y0);
    for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) { u32 p = t[y * W + x]; a += p & 255; b += p >> 8 & 255; c += p >> 16 & 255; }
    o[0] = (a << 8) / n; o[1] = (b << 8) / n; o[2] = (c << 8) / n;          /* W * H * 255 * 256 fits in 32 bits */
}
