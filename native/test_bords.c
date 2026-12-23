/* clang -O2 -Wall native/test_bords.c -o /tmp/tb && /tmp/tb */
#include <assert.h>
#include <stdio.h>
#include "bords.h"
static u32 im[W * H];
static void fond(u32 c, int bv, int bh) { for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) im[y * W + x] = y < bv || y >= H - bv || x < bh || x >= W - bh ? 0x030303 : c; }
int main(void) {
    const u8 gauche[4] = {0, 85, 31, 170}, haut[4] = {85, 0, 170, 46};
    u32 rouge = 0x0000ff, vert = 0x00ff00;                              /* memoire : R octet faible */
    /* le bord gauche ne voit pas le centre */
    fond(vert, 0, 0); for (int y = 0; y < H; y++) for (int x = 0; x < 16; x++) im[y * W + x] = rouge;
    assert(couleur(im, gauche, 0, 0) == 0xff0000 && couleur(im, haut, 0, 0) == 0x00ff00);
    /* film 2,39:1 : le haut lit l'image, pas la bande */
    struct barre b = {0, BARRE_V, 0}; fond(vert, 9, 0);
    assert(bande(im, 0) == 9 && bande(im, 1) == 0);
    for (int i = 0; i < 60; i++) suivre(&b, bande(im, 0), BARRE_V); assert(b.ici == 0);      /* pas encore admise */
    for (int i = 0; i < 60; i++) suivre(&b, bande(im, 0), BARRE_V); assert(b.ici == 9);
    assert(couleur(im, haut, 0, b.ici) == 0x00ff00);
    /* sous-titres dans la bande du bas : elle tient */
    for (int x = 50; x < 78; x++) im[67 * W + x] = 0xffffff; assert(bande(im, 0) == 9);
    /* ecran noir : inchangee ; plein ecran : disparait tout de suite */
    fond(0, 0, 0); suivre(&b, bande(im, 0), BARRE_V); assert(b.ici == 9);
    fond(vert, 0, 0); suivre(&b, bande(im, 0), BARRE_V); assert(b.ici == 0);
    /* 4:3 */
    fond(vert, 0, 16); assert(bande(im, 1) == 16 && bande(im, 0) == 0 && couleur(im, gauche, 16, 0) == 0x00ff00);
    puts("test_bords OK"); return 0;
}
