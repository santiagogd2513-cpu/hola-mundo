/* La parte que no toca la pantalla, compilada para el procesador del celular: abrir imágenes, leer descriptores y sacar sonido. */
#include "../sonido.h"
#include "../pinta.h"
#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <turbojpeg.h>
_Thread_local volatile char alinea[64] __attribute__((aligned(64), used)) = {1};    /* Android exige esto en los programas sueltos */
int main(void)
{
    enum { W = 1280, H = 720 };
    static uint8_t rgb[W * H * 3];
    for (int y = 0; y < H; ++y) for (int x = 0; x < W; ++x) { uint8_t *p = rgb + (y * W + x) * 3; p[0] = (uint8_t)(x / 6); p[1] = (uint8_t)(y / 3); p[2] = (uint8_t)((x / 40 + y / 40) % 2 * 90 + 60); }
    int malas = alinea[1];
    for (int sub = 0; sub < 3; ++sub) {
        static const int S[] = {TJSAMP_444, TJSAMP_422, TJSAMP_420};
        tjhandle c = tjInitCompress(); uint8_t *d = NULL; unsigned long n = 0;
        tjCompress2(c, rgb, W, 0, H, TJPF_RGB, &d, &n, S[sub], 90, 0);
        Imagen im = {0}; const Modo m = {W, H, 166666, 0, F_MJPEG, 1, 1, 1};
        const uint64_t t = ahora_ns(); bool bien = false;
        for (int i = 0; i < 5; ++i) bien = im_abre(&im, &m, d, (uint32_t)n, 0);
        double e = 0;
        for (int y = 0; y < H; y += 3) for (int x = 0; x < W; x += 3) { const uint8_t *p = rgb + (y * W + x) * 3; e += fabs(im.plano[0][y * im.paso[0] + x] - (.299 * p[0] + .587 * p[1] + .114 * p[2])); }
        e /= (H / 3.) * (W / 3.);
        printf("jpeg %d: %s, diferencia %.2f, %.0f ms cada uno en el procesador de mentiras\n", sub, bien && e < 2 ? "bien" : "MAL", e, (double)(ahora_ns() - t) / 5e6);
        malas += !(bien && e < 2);
        for (unsigned long k = 100; k < n; k += n / 40) im_abre(&im, &m, d, (uint32_t)k, 0);          /* cortados */
        srand(1); for (int k = 0; k < 60; ++k) { d[600 + rand() % (int)(n - 700)] ^= (uint8_t)rand(); im_abre(&im, &m, d, (uint32_t)n, 0); }
        im_acaba(&im); tjFree(d); tjDestroy(c);
    }
    static Audio a; so_empieza(&a); a.hz = 44100;
    const Sonido f = {.hz = 44100, .canales = 2, .bytes = 3, .sirve = true};
    double fase = 0, mide = 0; int cruces = 0; int16_t antes = 0;
    for (int ms = 0; ms < 4000; ++ms) {
        uint8_t p[45 * 6]; const int n = ms % 10 ? 44 : 45;
        for (int i = 0; i < n; ++i) { fase += 2 * M_PI * 500 / 44100; const int v = (int)(9000 * sin(fase)); for (int c = 0; c < 2; ++c) { p[i * 6 + c * 3] = 0; p[i * 6 + c * 3 + 1] = (uint8_t)v; p[i * 6 + c * 3 + 2] = (uint8_t)(v >> 8); } }
        so_paquete(&a, &f, p, (uint32_t)n * 6);
        int16_t s[96]; so_saca(&a, s, 48);
        if (ms >= 1000) for (int i = 0; i < 48; ++i) { if (antes < 0 && s[i * 2] >= 0) ++cruces; antes = s[i * 2]; mide += 1; }
    }
    const double hz = cruces * 48000. / mide; printf("sonido: tono %.1f %s\n", hz, fabs(hz - 500) < 2 ? "bien" : "MAL"); malas += fabs(hz - 500) >= 2;
    return malas;
}
