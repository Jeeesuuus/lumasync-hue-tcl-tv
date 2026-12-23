/* Couleur du bord de l'image pour chaque lampe. Sans dependance : teste sur le Mac par test_bords.c. */
typedef unsigned int u32; typedef unsigned char u8;
#define INL static inline __attribute__((always_inline))
enum { W = 128, H = 72, NOIR = 10, BARRE_V = 18, BARRE_H = 46 };        /* bandes noires : 25 % en haut/bas, 36 % sur les cotes au plus */

INL int noir(u32 p) { return (p & 255) <= NOIR && (p >> 8 & 255) <= NOIR && (p >> 16 & 255) <= NOIR; }
/* Bande noire en haut et en bas (ou a gauche et a droite). En bas, seuls les cotes comptent : les sous-titres n'annulent pas la bande. */
INL int bande(const volatile u32 *t, int cotes) {
    int max = cotes ? BARRE_H : BARRE_V, lon = cotes ? H : W;
    for (int e = 0; e < max; e++) for (int i = 0; i < lon; i++) {
        if (!noir(cotes ? t[i * W + e] : t[e * W + i])) return e;
        if (!cotes && i >= W / 5 && i < W - W / 5) continue;
        if (!noir(cotes ? t[i * W + W - 1 - e] : t[(H - 1 - e) * W + i])) return e;
    }
    return max;
}
/* Une bande disparait tout de suite, mais n'est admise qu'apres ~1 s : une scene sombre n'en est pas une. */
struct barre { int ici, mini, vues; };
INL void suivre(struct barre *b, int v, int max) {
    if (v >= max) return;                                               /* tout noir : on ne sait pas */
    if (v < b->ici) { b->ici = v; b->mini = max; b->vues = 0; }
    if (v < b->mini) b->mini = v;
    if (++b->vues >= 90) { b->ici = b->mini; b->mini = max; b->vues = 0; }
}
/* Couleur d'un rectangle x0,y0,x1,y1 en 1/255 de l'image utile (hors bandes noires). */
INL u32 couleur(const volatile u32 *t, const u8 *r4, int bh, int bv) {
    int l = W - 2 * bh, h = H - 2 * bv;
    int x0 = bh + r4[0] * l / 255, x1 = bh + r4[2] * l / 255, y0 = bv + r4[1] * h / 255, y1 = bv + r4[3] * h / 255;
    if (x1 <= x0) x1 = x0 + 1; if (y1 <= y0) y1 = y0 + 1;
    u32 s = 0, sr = 0, sg = 0, sb = 0, lum = 0, n = 0;
    for (int y = y0; y < y1; y++) for (int x = x0; x < x1; x++) {
        u32 p = t[y * W + x], r = p & 255, g = p >> 8 & 255, b = p >> 16 & 255;
        u32 mx = r > g ? r : g, mn = r < g ? r : g; if (b > mx) mx = b; if (b < mn) mn = b;
        u32 w = 8 + mx / 2 + (mx - mn) * mx / 64;                       /* les pixels vifs donnent la teinte, le noir ne la ternit pas */
        lum += mx; n++; s += w; sr += w * r; sg += w * g; sb += w * b;
    }
    sr /= s; sg /= s; sb /= s; lum /= n;
    u32 v0 = sr > sg ? sr : sg; if (sb > v0) v0 = sb; if (!v0) return 0;
    u32 v1 = (v0 + (lum < v0 ? lum : v0)) / 2;                          /* luminosite a mi-chemin de la vraie moyenne : le sombre reste sombre */
    return sr * v1 / v0 << 16 | sg * v1 / v0 << 8 | sb * v1 / v0;
}
