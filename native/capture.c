#include "edges.h"
/* Without root: reads the 128x72 pictures that the MediaTek capture service puts in two buffers of ours, and writes one line per picture like pixel.c:
 * "P microseconds RRRRGGGGBBBB..." for the screen, "A ..." for the video before it is processed, "X" if it is protected.
 * Usage: capture <rectangles, 8 hex digits x0y0x1y1 per light, in 1/255 of the picture> /dev/dma_heap/mtk_dip_capture_uncached /system/bin/app_process / app.lumasync.tv.Capture 3>/dev/null
 * Stops (and Capture.java with it) as soon as stdin closes. No library: see elf.py. */
enum { LIGHTS = 20, FRAME = W * H * 4 };

INL long sys(long n, long a, long b, long c, long d, long e, long f) {
    register long r7 __asm__("r7") = n; register long r0 __asm__("r0") = a; register long r1 __asm__("r1") = b;
    register long r2 __asm__("r2") = c; register long r3 __asm__("r3") = d; register long r4 __asm__("r4") = e; register long r5 __asm__("r5") = f;
    __asm__ volatile("svc 0" : "+r"(r0) : "r"(r7), "r"(r1), "r"(r2), "r"(r3), "r"(r4), "r"(r5) : "memory");
    return r0;
}
INL __attribute__((noreturn)) void quit(int code) { sys(1, code, 0, 0, 0, 0, 0); __builtin_unreachable(); }

/* Both buffers are ours, and Capture.java tells us as soon as a picture is written there. One fills up while we read the other. */
INL __attribute__((noreturn)) void direct(char **argv, char **envp, const u8 *rect, int areas) {
    const volatile u32 *picture[2]; int command[2], signal[2], heap = sys(5, (long)argv[2], 02000000, 0, 0, 0, 0);
    if (heap < 0 || sys(42, (long)command, 0, 0, 0, 0, 0) || sys(42, (long)signal, 0, 0, 0, 0, 0)) quit(4);
    for (int i = 0; i < 2; i++) {
        struct { u32 size, size2, fd, options, heap_flags, pad; } d; d.size = FRAME; d.options = 2; d.size2 = d.fd = d.heap_flags = d.pad = 0;      /* DMA_HEAP_IOCTL_ALLOC */
        if (sys(54, heap, 0xc0184800, (long)&d, 0, 0, 0) < 0) quit(4);
        long p = sys(192, 0, FRAME, 1, 1, d.fd, 0); if ((unsigned long)p >= 0xfffff000ul) quit(4);
        picture[i] = (const volatile u32 *)p; if (sys(63, d.fd, 10 + i, 0, 0, 0, 0) < 0) quit(4);
    }
    int child = sys(2, 0, 0, 0, 0, 0, 0);
    if (child == 0) {
        sys(63, command[0], 0, 0, 0, 0, 0); sys(63, signal[1], 1, 0, 0, 0, 0); sys(63, 3, 2, 0, 0, 0, 0);
        sys(6, command[1], 0, 0, 0, 0, 0); sys(6, signal[0], 0, 0, 0, 0, 0);          /* otherwise it would never see us end */
        sys(11, (long)argv[3], (long)(argv + 3), (long)envp, 0, 0, 0); quit(3);
    }
    if (child < 0) quit(3);
    sys(6, command[0], 0, 0, 0, 0, 0); sys(6, signal[1], 0, 0, 0, 0, 0);
    struct bar bars_v[2], bars_h[2]; for (int i = 0; i < 2; i++) { bars_v[i].here = bars_h[i].here = bars_v[i].seen = bars_h[i].seen = 0; bars_v[i].least = BAR_V; bars_h[i].least = BAR_H; }
    for (;;) {
        struct { int fd; short ev, rev; } p[2]; p[0].fd = 0; p[1].fd = signal[0]; p[0].ev = p[1].ev = 1; p[0].rev = p[1].rev = 0; u8 c = 0;
        sys(168, (long)p, 2, -1, 0, 0, 0);
        int over = p[0].rev && sys(3, 0, (long)&c, 1, 0, 0, 0) <= 0;
        if (!over && !p[1].rev) continue;
        char line[LIGHTS * 12 + 16]; int o = 0; line[o++] = 'X';
        if (!over && sys(3, signal[0], (long)&c, 1, 0, 0, 0) <= 0) over = 1;
        if (!over && c < 4) {                               /* bit 0: buffer; bit 1: early */
            const volatile u32 *t = picture[c & 1]; int e = c >> 1; u32 h[2];
            sys(263, 1, (long)h, 0, 0, 0, 0); h[1] /= 1000; line[0] = e ? 'A' : 'P'; line[1] = line[14] = ' '; o = 15;
            for (int i = 13; i > 1; i--) { u32 *q = i > 7 ? h + 1 : h; line[i] = '0' + *q % 10; *q /= 10; }
            follow(&bars_v[e], bar_at(t, 0), BAR_V); follow(&bars_h[e], bar_at(t, 1), BAR_H);
            for (int z = 0; z < areas; z++) {
                u32 m[3]; area_mean(t, rect + 4 * z, bars_h[e].here, bars_v[e].here, m);
                for (int k = 2; k >= 0; k--) for (int d = 12; d >= 0; d -= 4) { u32 q = m[k] >> d & 15; line[o++] = q < 10 ? '0' + q : 'a' + q - 10; }      /* the service gives blue, green, red */
            }
        }
        line[o++] = '\n';
        if (over || sys(4, 1, (long)line, o, 0, 0, 0) != o) {
            int state = 0, exited = 0; sys(6, command[1], 0, 0, 0, 0, 0);             /* its stdin closes: it gives its sessions back and exits. No SIGKILL before 3 s: they would be lost until a reboot */
            for (int i = 0; i < 150 && !(exited = sys(114, child, (long)&state, 1, 0, 0, 0)); i++) sys(168, 0, 0, 20, 0, 0, 0);
            if (!exited) sys(37, child, 9, 0, 0, 0, 0);
            sys(1, state & 127 ? 128 + (state & 127) : state >> 8 & 255, 0, 0, 0, 0, 0);     /* 128 + signal, like a shell */
        }
    }
}

/* at the head of the code: entry point */
__attribute__((naked, used)) void _start(void) { __asm__("mov r0, sp\n bic sp, sp, #7\n b start_c"); }

__attribute__((used, noreturn)) static void start_c(long *stack) {
    int argc = stack[0]; char **argv = (char **)(stack + 1), **envp = argv + argc + 1;
    if (argc < 4) quit(2);
    u8 rect[LIGHTS * 4]; int n4 = 0;
    for (const char *c = argv[1]; c[0] && c[1] && n4 < LIGHTS * 4; c += 2) {
        int a = c[0] <= '9' ? c[0] - '0' : c[0] - 'a' + 10, b = c[1] <= '9' ? c[1] - '0' : c[1] - 'a' + 10;
        rect[n4++] = a << 4 | b;
    }
    if (n4 < 4) quit(2);
    direct(argv, envp, rect, n4 / 4);
}
