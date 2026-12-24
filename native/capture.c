#include "bords.h"
/* Lit les images 128x72 que la capture materielle MediaTek depose 60 fois par seconde dans un tampon partage,
 * et ecrit une ligne hexa "RRGGBB..." par image (une couleur par lampe).
 * Usage : capture <rectangles, 8 chiffres hexa x0y0x1y1 par lampe, en 1/255 de l'image> /vendor/bin/CaptureCmd.bin <options...> 3>/dev/null
 * S'arrete (et l'outil de capture avec lui) des que stdin se ferme. Aucune bibliotheque : voir elf.py. */
enum { LAMPES = 20, TRAME = W * H * 4, TAILLE = 3 * TRAME };

INL long sys(long n, long a, long b, long c, long d, long e, long f) {
    register long r7 __asm__("r7") = n; register long r0 __asm__("r0") = a; register long r1 __asm__("r1") = b;
    register long r2 __asm__("r2") = c; register long r3 __asm__("r3") = d; register long r4 __asm__("r4") = e; register long r5 __asm__("r5") = f;
    __asm__ volatile("svc 0" : "+r"(r0) : "r"(r7), "r"(r1), "r"(r2), "r"(r3), "r"(r4), "r"(r5) : "memory");
    return r0;
}
/* L'outil doit finir par SIGINT : tue net, il garde un des 3 circuits de capture de la TV jusqu'au redemarrage. */
INL __attribute__((noreturn)) void quitter(int code, int fils) {
    if (fils > 0) {
        sys(37, fils, 2, 0, 0, 0, 0);
        for (int i = 0; i < 150 && !sys(114, fils, 0, 1, 0, 0, 0); i++) sys(168, 0, 0, 20, 0, 0, 0);
        sys(37, fils, 9, 0, 0, 0, 0);                       /* sans effet s'il est deja sorti */
    }
    sys(1, code, 0, 0, 0, 0, 0); __builtin_unreachable();
}
/* attend ms millisecondes ; vrai si stdin est ferme */
INL int pause_ms(int ms) {
    struct { int fd; short ev, rev; } p; p.fd = 0; p.ev = 1; p.rev = 0; char c;
    return sys(168, (long)&p, 1, ms, 0, 0, 0) > 0 && sys(3, 0, (long)&c, 1, 0, 0, 0) <= 0;
}
/* echantillon epars : change des que la trame est reecrite */
INL u32 empreinte(const volatile u32 *t) { u32 h = 0; for (int i = 37; i < W * H; i += 61) h = h * 31 + t[i]; return h; }

/* en tete du code : point d'entree */
__attribute__((naked, used)) void _start(void) { __asm__("mov r0, sp\n bic sp, sp, #7\n b principal"); }

__attribute__((used, noreturn)) static void principal(long *pile) {
    int argc = pile[0]; char **argv = (char **)(pile + 1), **envp = argv + argc + 1;
    if (argc < 3) quitter(2, 0);
    u8 rect[LAMPES * 4]; int n4 = 0;
    for (const char *c = argv[1]; c[0] && c[1] && n4 < LAMPES * 4; c += 2) {
        int a = c[0] <= '9' ? c[0] - '0' : c[0] - 'a' + 10, b = c[1] <= '9' ? c[1] - '0' : c[1] - 'a' + 10;
        rect[n4++] = a << 4 | b;
    }
    if (n4 < 4) quitter(2, 0);

    int fils = sys(2, 0, 0, 0, 0, 0, 0);
    if (fils == 0) {
        sys(172, 1, 2, 0, 0, 0, 0);                         /* PR_SET_PDEATHSIG = SIGINT : ni orphelin, ni circuit bloque */
        sys(63, 3, 0, 0, 0, 0, 0);                          /* l'outil passe son stdin au service de capture : SELinux refuse le tube de l'app, et le tampon n'est jamais rempli */
        sys(63, 3, 1, 0, 0, 0, 0); sys(63, 3, 2, 0, 0, 0, 0);
        sys(11, (long)argv[2], (long)(argv + 2), (long)envp, 0, 0, 0); quitter(3, 0);
    }
    if (fils < 0) quitter(3, 0);

    /* recupere le tampon partage de l'outil : seul descripteur de cette taille */
    int pidfd = sys(434, fils, 0, 0, 0, 0, 0); long base = -1;
    for (int essai = 0; essai < 100 && base == -1; essai++) {
        if (pause_ms(20)) quitter(0, fils);
        for (int n = 3; n < 40 && base == -1; n++) {
            int fd = sys(438, pidfd, n, 0, 0, 0, 0); if (fd < 0) continue;
            if (sys(19, fd, 0, 2, 0, 0, 0) == TAILLE) {
                long p = sys(192, 0, TAILLE, 1, 1, fd, 0);
                if ((unsigned long)p < 0xfffff000ul) base = p;
            }
            sys(6, fd, 0, 0, 0, 0, 0);
        }
    }
    if (base == -1) quitter(4, fils);

    u32 vu[3]; vu[0] = vu[1] = vu[2] = 0;
    int dernier = 0, muet = 0;
    struct barre bv, bh; bv.ici = bh.ici = bv.vues = bh.vues = 0; bv.mini = BARRE_V; bh.mini = BARRE_H;
    for (;;) {
        if (pause_ms(4)) quitter(0, fils);
        int neuf = -1;
        for (int k = 1; k <= 3; k++) {                      /* ordre de l'anneau : le dernier change est le plus recent */
            int i = dernier + k; if (i > 2) i -= 3;
            u32 h = empreinte((const volatile u32 *)(base + i * TRAME));
            if (h != vu[i]) { vu[i] = h; neuf = i; }
        }
        if (neuf >= 0) { dernier = neuf; if (pause_ms(2)) quitter(0, fils); }   /* laisse finir l'ecriture */
        else if (++muet % 12) continue;                     /* image fixe : un rappel toutes les ~50 ms */
        if (neuf >= 0) muet = 0; else if (muet > 2400) quitter(0, fils);      /* figee 10 s : capture peut-etre morte, l'app relance */
        const volatile u32 *t = (const volatile u32 *)(base + dernier * TRAME);
        if (neuf >= 0) { suivre(&bv, bande(t, 0), BARRE_V); suivre(&bh, bande(t, 1), BARRE_H); }
        char ligne[LAMPES * 6 + 1]; int o = 0;
        for (int z = 0; z < n4 / 4; z++) {
            u32 c = couleur(t, rect + 4 * z, bh.ici, bv.ici);
            for (int d = 20; d >= 0; d -= 4) { u32 q = c >> d & 15; ligne[o++] = q < 10 ? '0' + q : 'a' + q - 10; }
        }
        ligne[o++] = '\n';
        if (sys(4, 1, (long)ligne, o, 0, 0, 0) != o) quitter(0, fils);
    }
}
