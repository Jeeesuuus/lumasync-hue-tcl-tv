/* clang -O2 -Wall native/test_edges.c -o /tmp/te && /tmp/te */
#include <assert.h>
#include <stdio.h>
#include "edges.h"
static u32 im[W * H];
static void fill(u32 c, int bv, int bh) { for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) im[y * W + x] = y < bv || y >= H - bv || x < bh || x >= W - bh ? 0x030303 : c; }
int main(void) {
    const u8 left[4] = {0, 85, 31, 170}, top[4] = {85, 0, 170, 46};
    u32 red = 0x0000ff, green = 0x00ff00, m[3];                        /* in memory: R is the low byte */
    /* the left edge does not see the center */
    fill(green, 0, 0); for (int y = 0; y < H; y++) for (int x = 0; x < 16; x++) im[y * W + x] = red;
    area_mean(im, left, 0, 0, m); assert(m[0] == 65280 && !m[1] && !m[2]); area_mean(im, top, 0, 0, m); assert(!m[0] && m[1] == 65280);
    /* 2.39:1 film: the top reads the picture, not the bar */
    struct bar b = {0, BAR_V, 0}; fill(green, 9, 0);
    assert(bar_at(im, 0) == 9 && bar_at(im, 1) == 0);
    for (int i = 0; i < 60; i++) follow(&b, bar_at(im, 0), BAR_V); assert(b.here == 0);      /* not accepted yet */
    for (int i = 0; i < 60; i++) follow(&b, bar_at(im, 0), BAR_V); assert(b.here == 9);
    area_mean(im, top, 0, b.here, m); assert(m[1] == 65280);
    /* subtitles in the bottom bar: it holds */
    for (int x = 50; x < 78; x++) im[67 * W + x] = 0xffffff; assert(bar_at(im, 0) == 9);
    /* black screen: unchanged; full screen: goes away at once */
    fill(0, 0, 0); follow(&b, bar_at(im, 0), BAR_V); assert(b.here == 9);
    fill(green, 0, 0); follow(&b, bar_at(im, 0), BAR_V); assert(b.here == 0);
    /* 4:3 */
    fill(green, 0, 16); assert(bar_at(im, 1) == 16 && bar_at(im, 0) == 0 ); area_mean(im, left, 16, 0, m); assert(m[1] == 65280);
    /* plain average: half bright red, half black = half of the red; all white = 65280, without overflow */
    { u8 all[4] = {0, 0, 255, 255}; fill(0, 0, 0); for (int i = 0; i < W * H / 2; i++) im[i] = 0xff0000c8;
      area_mean(im, all, 0, 0, m); assert(m[0] == 200 * 128 && m[1] == 0 && m[2] == 0);
      fill(0xffffff, 0, 0); area_mean(im, all, 0, 0, m); assert(m[0] == 65280 && m[1] == 65280 && m[2] == 65280);
      area_mean(im, top, 0, 9, m); assert(m[2] == 65280); }
    puts("test_edges OK"); return 0;
}
