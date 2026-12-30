/* Prueba todo el camino en el computador con capturadoras de mentiras: descriptores, paquetes USB a su hora, daños, desconexiones, sonido y dibujo. */
#include "../captura.h"
#include <EGL/egl.h>
#include <GLES3/gl3.h>
#include <errno.h>
#include <math.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <turbojpeg.h>
#include <unistd.h>

static int malas;
#define ESPERA(c, ...) do { if (!(c)) { ++malas; printf("   MAL (línea %d): ", __LINE__); printf(__VA_ARGS__); puts(""); } } while (0)

/* ------------------------------------------------ descriptores */
typedef struct { uint8_t d[4096]; size_t n; } Desc;
static void B(Desc *x, int n, ...) { __builtin_va_list a; __builtin_va_start(a, n); for (int i = 0; i < n; ++i) x->d[x->n++] = (uint8_t)__builtin_va_arg(a, int); __builtin_va_end(a); }
static void L(Desc *x, uint32_t v, int n) { while (n--) { x->d[x->n++] = (uint8_t)v; v >>= 8; } }
static void aparato(Desc *x) { B(x, 18, 18, 1, 0, 2, 0xef, 2, 1, 64, 0x4d, 0x53, 0x09, 0x21, 0, 1, 1, 2, 3, 1); B(x, 9, 9, 2, 0, 0, 4, 1, 0, 0x80, 250); }
static void interfaz(Desc *x, int n, int alt, int eps, int c, int s) { B(x, 9, 9, 4, n, alt, eps, c, s, 0, 0); }
static void control_de(Desc *x, int ver) { interfaz(x, 0, 0, 0, 14, 1); B(x, 13, 13, 0x24, 1, ver & 255, ver >> 8, 0, 0, 0, 0, 0, 0, 1, 1); }
static void f_mjpeg(Desc *x, int i, int n) { B(x, 11, 11, 0x24, 6, i, n, 1, 1, 0, 0, 0, 0); }
static void f_crudo(Desc *x, int i, int n, const char *cc) { B(x, 5, 27, 0x24, 4, i, n); for (int k = 0; k < 4; ++k) B(x, 1, cc[k]); for (int k = 0; k < 12; ++k) B(x, 1, 0); B(x, 6, 16, 1, 0, 0, 0, 0); }
static void f_cuadro(Desc *x, int tipo, int i, int w, int h, int n, const int *fps)
{
    B(x, 5, 26 + 4 * n, 0x24, tipo, i, 0); L(x, w, 2); L(x, h, 2); L(x, 1000000, 4); L(x, 100000000, 4); L(x, w * h * 2, 4); L(x, 10000000 / fps[0], 4); B(x, 1, n);
    for (int k = 0; k < n; ++k) L(x, 10000000 / fps[k], 4);
}
static void punto(Desc *x, int ep, int attr, int max, int cada) { B(x, 4, 7, 5, ep, attr); L(x, max, 2); B(x, 1, cada); }
static void sonido(Desc *x, int itf, int canales, int bytes, int hz, int cabe)
{
    interfaz(x, itf - 1, 0, 0, 1, 1); interfaz(x, itf, 0, 0, 1, 2); interfaz(x, itf, 1, 1, 1, 2);
    B(x, 7, 7, 0x24, 1, 3, 1, 1, 0); B(x, 8, 11, 0x24, 2, 1, canales, bytes, bytes * 8, 1); L(x, hz, 3);
    B(x, 9, 9, 5, 0x82, 5, cabe & 255, cabe >> 8, 4, 0, 0); B(x, 7, 7, 0x25, 1, 1, 0, 0, 0);
}
static const int alt_hs[] = {128, 512, 1024, 0x0b00, 0x0c00, 0x1380, 0x1400};       /* las de varios por turno, como de verdad */
static void alternas(Desc *x) { for (int i = 0; i < 7; ++i) { interfaz(x, 1, i + 1, 1, 14, 2); punto(x, 0x81, 5, alt_hs[i], 1); } }

static void ms2109(Desc *x)
{
    aparato(x); control_de(x, 0x100); interfaz(x, 1, 0, 0, 14, 2);
    f_mjpeg(x, 1, 3); f_cuadro(x, 7, 1, 1920, 1080, 2, (int[]){30, 25}); f_cuadro(x, 7, 2, 1280, 720, 3, (int[]){60, 50, 30}); f_cuadro(x, 7, 3, 640, 480, 1, (int[]){60});
    f_crudo(x, 2, 2, "YUY2"); f_cuadro(x, 5, 1, 1280, 720, 1, (int[]){10}); f_cuadro(x, 5, 2, 640, 480, 1, (int[]){30});
    B(x, 6, 6, 0x24, 0x0d, 1, 1, 4); alternas(x); sonido(x, 4, 1, 2, 96000, 200);
}
static void vieja(Desc *x)              /* solo 4:3, sin avisar el fin de cuadro */
{
    aparato(x); control_de(x, 0x100); interfaz(x, 1, 0, 0, 14, 2);
    f_mjpeg(x, 1, 2); f_cuadro(x, 7, 1, 960, 720, 1, (int[]){30}); f_cuadro(x, 7, 2, 720, 480, 1, (int[]){30});
    alternas(x); sonido(x, 3, 2, 2, 48000, 196);
}
static void cruda(Desc *x, const char *cc) { aparato(x); control_de(x, 0x110); interfaz(x, 1, 0, 0, 14, 2); f_crudo(x, 1, 1, cc); f_cuadro(x, 5, 1, 640, 480, 1, (int[]){30}); alternas(x); sonido(x, 3, 2, 3, 44100, 288); }
static void bulto(Desc *x) { aparato(x); control_de(x, 0x150); interfaz(x, 1, 0, 1, 14, 2); f_mjpeg(x, 1, 1); f_cuadro(x, 7, 1, 1280, 720, 1, (int[]){60}); punto(x, 0x81, 2, 512, 0); sonido(x, 3, 2, 2, 48000, 196); }

/* ------------------------------------------------ la capturadora de mentiras */
typedef struct {
    Usb u;
    Aparato a;
    bool fin_avisa, muda, no_cabe, se_va, raro;     /* raro: contesta mal al ponerse de acuerdo */
    double pierde, reloj;                           /* fracción de paquetes con error; reloj del sonido (1 = igual) */
    int trabado;                                    /* índice de formato que no da imagen, o 0 */
    uint64_t apaga, prende, muere;                  /* ns desde que empezó */
    /* estado */
    uint64_t t0, t_v, t_s;
    uint8_t probe[48];
    int alt[8];
    const Modo *m;
    Pedido *cola[2][64];
    int nc[2];
    uint8_t *jj[MODOS][4], **jpg; unsigned long nn[MODOS][4], *nj;
    uint32_t numero, o, fid; bool en; uint64_t t_cuadro;
    double fase; double muestras;
    uint32_t reclamadas;
    int destrancadas;
    uint64_t tropieza;                              /* desde ahí, por 300 ms: los pedidos vuelven «apagados» y no recibe nuevos */
    int tropiezos;
    unsigned azar;
} Falsa;
static Falsa *F;

/* el dibujo: cuatro cuartos de color y una franja en el centro que dice qué cuadro es */
static const uint8_t COL[4][3] = {{220, 40, 40}, {40, 200, 60}, {50, 70, 220}, {230, 220, 60}};
static void dibujo(uint8_t *p, int w, int h, int n)
{
    for (int y = 0; y < h; ++y) for (int x = 0; x < w; ++x) {
        const uint8_t *c = COL[(y >= h / 2) * 2 + (x >= w / 2)];
        uint8_t *q = p + (y * w + x) * 3;
        if (abs(y - h / 2) < h / 16) { q[0] = q[1] = q[2] = (uint8_t)(n * 60 + 30); } else memcpy(q, c, 3);
    }
}
static void prepara(Falsa *f)
{
    const Modo *m = f->m;
    const int cual = (int)(m - f->a.modo);
    f->jpg = f->jj[cual]; f->nj = f->nn[cual];
    if (f->jpg[0]) return;
    uint8_t *p = malloc((size_t)m->w * m->h * 3);
    for (int i = 0; i < 4; ++i) {
        dibujo(p, (int)m->w, (int)m->h, i);
        if (m->formato == F_MJPEG) {
            tjhandle c = tjInitCompress(); uint8_t *d = NULL;
            tjCompress2(c, p, (int)m->w, 0, (int)m->h, TJPF_RGB, &d, &f->nj[i], TJSAMP_422, 85, 0);
            /* sin tablas de Huffman, como las mandan muchas */
            uint8_t *q = malloc(f->nj[i]); unsigned long n = 0, o = 2; memcpy(q, d, 2); n = 2;
            while (d[o + 1] != 0xda) { const unsigned long l = 2 + (d[o + 2] << 8 | d[o + 3]); if (d[o + 1] != 0xc4) { memcpy(q + n, d + o, l); n += l; } o += l; }
            memcpy(q + n, d + o, f->nj[i] - o); n += f->nj[i] - o;
            f->jpg[i] = q; f->nj[i] = n; tjFree(d); tjDestroy(c);
        } else {
            const uint32_t w = m->w, h = m->h; f->nj[i] = m->formato == F_NV12 ? w * h * 3 / 2 : w * h * 2; f->jpg[i] = malloc(f->nj[i]);
            for (uint32_t y = 0; y < h; ++y) for (uint32_t x = 0; x < w; ++x) {
                const uint8_t *c = p + (y * w + x) * 3; const double r = c[0], g = c[1], b = c[2];
                const uint8_t Y = (uint8_t)(16.5 + .257 * r + .504 * g + .098 * b), U = (uint8_t)(128.5 - .148 * r - .291 * g + .439 * b), V = (uint8_t)(128.5 + .439 * r - .368 * g - .071 * b);
                uint8_t *q = f->jpg[i];
                if (m->formato == F_NV12) { q[y * w + x] = Y; q[w * h + (y / 2) * w + (x & ~1u) + (x & 1)] = x & 1 ? V : U; }
                else { const int l = m->formato == F_UYVY; q[(y * w + x) * 2 + l] = Y; q[(y * w + x) * 2 + !l] = x & 1 ? V : U; }
            }
        }
    }
    free(p);
}
static int f_control(Usb *u, uint8_t t, uint8_t q, uint16_t v, uint16_t i, void *d, uint16_t n)
{
    Falsa *f = (Falsa *)u;
    if (t == 0x21 && q == 1) {
        memcpy(f->probe, d, n);
        for (uint32_t k = 0; k < f->a.modos; ++k) { const Modo *m = &f->a.modo[k]; const uint8_t *p = f->probe;
            if (m->indice == p[2] && m->cuadro == p[3] && m->cada == (p[4] | (uint32_t)p[5] << 8 | (uint32_t)p[6] << 16)) f->m = m; }
        const uint32_t c = f->m->w * f->m->h * 2, e = f->m->formato == F_MJPEG && f->m->h < 1080 ? 2048 : 3072;
        for (int k = 0; k < 4; ++k) { f->probe[18 + k] = (uint8_t)(c >> k * 8); f->probe[22 + k] = (uint8_t)((f->a.alterna[0].tipo == USB_BULTO ? 40000 : e) >> k * 8); }
        if (v == 0x200) { prepara(f); f->en = false; f->o = 0; }
        return n;
    }
    if (t == 0xa1 && q == 0x81) { if (f->raro) return -EPIPE; memcpy(d, f->probe, n); return n; }
    (void)i;
    return n;
}
static int f_reclama(Usb *u, int i) { ((Falsa *)u)->reclamadas |= 1u << i; return 0; }
static int f_suelta(Usb *u, int i) { ((Falsa *)u)->reclamadas &= ~(1u << i); return 0; }
static int f_alterna(Usb *u, int i, int c) { Falsa *f = (Falsa *)u; if (f->no_cabe && i == 1 && c >= 6) return -ENOSPC; f->alt[i] = c; return 0; }
static int f_destranca(Usb *u, uint8_t p) { (void)p; ++((Falsa *)u)->destrancadas; return 0; }
static int f_manda(Usb *u, Pedido *p)
{
    Falsa *f = (Falsa *)u; const int k = p->punto == 0x82;
    if (f->muere && ahora_ns() - f->t0 > f->muere) return -ENODEV;
    if (f->tropieza && ahora_ns() - f->t0 > f->tropieza && ahora_ns() - f->t0 < f->tropieza + 300000000u) { ++f->tropiezos; return -EINVAL; }
    if (!f->nc[k]) { if (k) f->t_s = ahora_ns(); else f->t_v = ahora_ns(); }
    f->cola[k][f->nc[k]++] = p; return 0;
}
static int f_cancela(Usb *u, Pedido *p) { (void)u; p->estado = -ENOENT; p->largo |= 0x80000000u; return 0; }
static int saca(Falsa *f, int k, int i, Pedido **p) { *p = f->cola[k][i]; memmove(&f->cola[k][i], &f->cola[k][i + 1], sizeof(Pedido *) * (size_t)(--f->nc[k] - i)); return 1; }

/* el siguiente pedazo del cuadro, con su cabecera */
static uint32_t trozo(Falsa *f, uint8_t *d, uint32_t cabe, uint64_t t)
{
    const uint64_t paso = (uint64_t)f->m->cada * 100;
    const uint64_t e = t - f->t0;
    if (f->apaga && e > f->apaga && e < f->prende) return 0;
    if (f->trabado == f->m->indice) return 0;
    if (!f->en) {
        if (t < f->t_cuadro + paso) { if (f->fin_avisa) { d[0] = 12; memset(d + 1, 0, 11); d[1] = (uint8_t)(0x80 | f->fid); return 12; } return 0; }
        f->t_cuadro = t > f->t_cuadro + 3 * paso ? t : f->t_cuadro + paso;
        f->en = true; f->o = 0; ++f->numero; f->fid ^= 1;
    }
    const uint32_t i = f->numero & 3, n = (uint32_t)f->nj[i];
    uint32_t c = cabe - 12; if (c > n - f->o) c = n - f->o;
    d[0] = 12; memset(d + 1, 0, 11); d[1] = (uint8_t)(0x80 | f->fid);
    memcpy(d + 12, f->jpg[i] + f->o, c); f->o += c;
    if (f->o == n) { f->en = false; if (f->fin_avisa) d[1] |= 2; }
    return c + 12;
}
static int f_recoge(Usb *u, Pedido **q, int ms)
{
    Falsa *f = (Falsa *)u; const uint64_t tope = ahora_ns() + (uint64_t)ms * 1000000u;
    for (;;) {
        const uint64_t t = ahora_ns();
        if (f->muere && t - f->t0 > f->muere) return -ENODEV;
        for (int k = 0; k < 2; ++k) for (int i = 0; i < f->nc[k]; ++i) if (f->cola[k][i]->largo & 0x80000000u) { f->cola[k][i]->largo &= 0x7fffffffu; return saca(f, k, i, q); }
        if (f->tropieza && t - f->t0 > f->tropieza && t - f->t0 < f->tropieza + 300000000u) for (int k = 0; k < 2; ++k) if (f->nc[k]) { Pedido *p = f->cola[k][0]; p->estado = -ESHUTDOWN; p->llego = 0; for (uint32_t i = 0; i < p->paquetes; ++i) { p->p[i].llego = 0; p->p[i].estado = -ESHUTDOWN; } return saca(f, k, 0, q); }
        if (f->nc[1] && t >= f->t_s + 4000000u) {
            Pedido *p = f->cola[1][0]; f->t_s += 4000000u; if (t > f->t_s + 200000000u) f->t_s = t;
            const Sonido *s = &f->a.sonido[0]; const uint32_t cada = (uint32_t)s->canales * s->bytes;
            for (uint32_t i = 0; i < p->paquetes; ++i) {
                f->muestras += s->hz / 1000. * f->reloj; const uint32_t n = (uint32_t)f->muestras; f->muestras -= n;
                for (uint32_t j = 0; j < n; ++j) { f->fase += 2 * M_PI * 1000. / s->hz; const int v = f->muda ? 0 : (int)(12000 * sin(f->fase));
                    for (uint32_t c = 0; c < s->canales; ++c) { uint8_t *b = p->datos + i * p->cada + j * cada + c * s->bytes; memset(b, 0, s->bytes); b[s->bytes - 2] = (uint8_t)(c ? -v : v); b[s->bytes - 1] = (uint8_t)((c ? -v : v) >> 8); } }
                p->p[i].llego = n * cada; p->p[i].estado = 0;
            }
            p->estado = 0; return saca(f, 1, 0, q);
        }
        if (f->nc[0]) {
            Pedido *p = f->cola[0][0];
            if (p->tipo == USB_ISO && t >= f->t_v + p->paquetes * 125000u) {
                for (uint32_t i = 0; i < p->paquetes; ++i) {
                    p->p[i].llego = trozo(f, p->datos + i * p->cada, p->cada, f->t_v + i * 125000u);
                    p->p[i].estado = rand_r(&f->azar) < f->pierde * RAND_MAX ? -EPROTO : 0;
                }
                f->t_v += p->paquetes * 125000u; if (t > f->t_v + 200000000u) f->t_v = t;
                p->estado = 0; return saca(f, 0, 0, q);
            }
            if (p->tipo == USB_BULTO) {                         /* un envío de 40000 partido en pedidos de 16384 */
                static uint8_t e[40000]; static uint32_t n, o;
                if (o >= n) { n = trozo(f, e, 40000, t); o = 0; }
                if (n > 12 || o) { const uint32_t c = n - o < p->largo ? n - o : p->largo; memcpy(p->datos, e + o, c); o += c; p->llego = c; p->estado = 0; return saca(f, 0, 0, q); }
                o = n = 0;
            }
        }
        if (t >= tope) return 0;
        usleep(400);
    }
}
static void f_cierra(Usb *u) { (void)u; }
static void falsa(Falsa *f, const Desc *x)
{
    memset(f, 0, sizeof *f);
    f->u = (Usb){f_control, f_reclama, f_suelta, f_alterna, f_destranca, f_manda, f_cancela, f_recoge, f_cierra};
    uvc_lee(&f->a, x->d, x->n);
    f->reloj = 1; f->fin_avisa = true; for (uint32_t i = 0; i < f->a.modos; ++i) { f->m = &f->a.modo[i]; prepara(f); } f->t0 = ahora_ns(); f->azar = 7;
    F = f;
}
static void suelta(Falsa *f) { for (int i = 0; i < MODOS; ++i) for (int k = 0; k < 4; ++k) free(f->jj[i][k]); }

/* ------------------------------------------------ lo que se ve y lo que se oye */
static struct { int w, h, n, ultimo, atras; uint8_t *d; uint64_t hora; bool foto; } ve[2];
static pthread_mutex_t mv = PTHREAD_MUTEX_INITIALIZER;
void prueba_mira(int w, int h, uint64_t hora)
{
    const int i = hora != 0;
    uint8_t c[4];
    glReadPixels(w / 2, h / 2, 1, 1, GL_RGBA, GL_UNSIGNED_BYTE, c);
    const int n = ((int)c[0] - 30 + 30) / 60;
    pthread_mutex_lock(&mv);
    ve[i].w = w; ve[i].h = h; ++ve[i].n;
    if (hora) { if (hora <= ve[i].hora) ++ve[i].atras; ve[i].hora = hora; }
    ve[i].ultimo = n;
    if (ve[i].foto) { free(ve[i].d); ve[i].d = malloc((size_t)w * (size_t)h * 4); glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, ve[i].d); ve[i].foto = false; }
    pthread_mutex_unlock(&mv);
}
static uint8_t *mira(int i, int *w, int *h)
{
    pthread_mutex_lock(&mv); ve[i].foto = true; free(ve[i].d); ve[i].d = NULL; pthread_mutex_unlock(&mv);
    for (int k = 0; k < 100; ++k) { usleep(10000); pthread_mutex_lock(&mv); const bool ya = !ve[i].foto; pthread_mutex_unlock(&mv); if (ya) break; }
    *w = ve[i].w; *h = ve[i].h; return ve[i].d;
}
static bool es(const uint8_t *d, int w, int x, int y, int r, int g, int b, int m)
{
    const uint8_t *p = d + (y * w + x) * 4;
    const bool si = abs(p[0] - r) <= m && abs(p[1] - g) <= m && abs(p[2] - b) <= m;
    if (!si) printf("   en %d,%d hay %d %d %d y debía ser %d %d %d\n", x, y, p[0], p[1], p[2], r, g, b);
    return si;
}
static void colores(const uint8_t *d, int w, int h, int x0, int x1, int m)      /* glReadPixels va de abajo para arriba */
{
    if (!d) { ESPERA(false, "no se dibujó"); return; }
    const int a = x0 + (x1 - x0) / 4, b = x0 + (x1 - x0) * 3 / 4;
    ESPERA(es(d, w, a, h * 3 / 4, 220, 40, 40, m) && es(d, w, b, h * 3 / 4, 40, 200, 60, m) && es(d, w, a, h / 4, 50, 70, 220, m) && es(d, w, b, h / 4, 230, 220, 60, m), "colores");
}

static struct { _Atomic bool fin; Audio *a; double hz; uint32_t clics, ceros, n; int16_t max; } oye;
static void *parlante(void *x)
{
    (void)x; int16_t b[192 * 2]; int16_t antes = 0; uint32_t cruces = 0, desde = 0, i = 0; uint64_t t = ahora_ns();
    while (!oye.fin) {
        t += 4000000; const int64_t f = (int64_t)(t - ahora_ns()); if (f > 0) usleep((useconds_t)(f / 1000));
        so_saca(oye.a, b, 192);
        for (int k = 0; k < 192; ++k, ++i) {
            if (i < 96000) { antes = b[k * 2]; continue; }                      /* los dos primeros segundos son para acomodarse */
            if (abs(b[k * 2] - antes) > 2600) ++oye.clics;                      /* el tono salta a lo más 1570 entre muestra y muestra */
            if (b[k * 2] > oye.max) oye.max = b[k * 2];
            if (abs(b[k * 2] + b[k * 2 + 1]) > 3) ++oye.ceros;                  /* el derecho es el izquierdo al revés */
            if (antes < 0 && b[k * 2] >= 0) { ++cruces; if (!desde) desde = i; oye.hz = (cruces - 1) * 48000. / (i - desde + 1e-9); }
            antes = b[k * 2]; ++oye.n;
        }
    }
    return NULL;
}
static pthread_t h_oye;
static void suena(Captura *c) { memset(&oye, 0, sizeof oye); oye.a = cap_audio(c); pthread_create(&h_oye, NULL, parlante, NULL); }
static void calla_ya(void) { oye.fin = true; pthread_join(h_oye, NULL); }
static void duerme(double s) { usleep((useconds_t)(s * 1e6)); }
static int64_t st[D_CUANTOS];
static int tam[2] = {2340, 1080}, vid[2];

static void acaba(Captura *c) { cap_cierra(c); ESPERA(!F->reclamadas || F->muere, "quedaron interfaces cogidas: %x", F->reclamadas); ESPERA(!F->nc[0] && (!F->nc[1] || F->muere), "quedaron pedidos en el aire"); }

static void buen_sonido(double hz)
{
    ESPERA(fabs(oye.hz - hz) < 1.5, "tono %.1f", oye.hz); ESPERA(oye.clics == 0, "%u clics", oye.clics); ESPERA(oye.ceros == 0, "%u muestras con los lados mal", oye.ceros);
    ESPERA(oye.max > 11000 && oye.max < 12100, "volumen %d", oye.max); ESPERA(st[D_VACIOS] <= 1 && st[D_BRINCOS] <= 3, "vacíos %d brincos %d", (int)st[D_VACIOS], (int)st[D_BRINCOS]);
    printf("   sonido: tono %.1f Hz, espera %.1f ms\n", oye.hz, st[D_COLCHON] / 10.);
}

static void caso(int n)
{
    Desc x = {0}; static Falsa f; int w, h; uint8_t *d;
    switch (n) {
    case 0: {                                       /* los descriptores */
        Aparato a;
        ms2109(&x); ESPERA(uvc_lee(&a, x.d, x.n), "no la leyó"); ESPERA(a.modos == 8 && a.alternas == 7 && a.sonidos == 1, "%u %u %u", a.modos, a.alternas, a.sonidos);
        const Modo *m = &a.modo[uvc_mejor(&a, NULL)]; ESPERA(m->w == 1280 && uvc_fps(m) == 60 && m->formato == F_MJPEG, "escogió %ux%u a %u", m->w, m->h, uvc_fps(m));
        ESPERA(a.sonido[0].canales == 2 && a.sonido[0].hz == 48000, "el sonido de la MS2109"); ESPERA(a.alterna[6].cabe == 3072 && a.alterna[4].cabe == 2048, "%u %u", a.alterna[6].cabe, a.alterna[4].cabe);
        ESPERA(a.marca == 0x534d && a.modelo == 0x2109 && a.version == 0x100 && a.matriz == 4, "datos");
        for (size_t k = 0; k <= x.n; ++k) uvc_lee(&a, x.d, k);      /* cortados en cualquier parte */
        unsigned z = 3; for (int k = 0; k < 200000; ++k) { Desc y = x; for (int j = 0; j < 6; ++j) y.d[(unsigned)rand_r(&z) % y.n] = (uint8_t)rand_r(&z); uint8_t *p = malloc(y.n); memcpy(p, y.d, y.n); uvc_lee(&a, p, y.n); const int g = uvc_mejor(&a, NULL); if (g >= 0) uvc_alterna(&a, &a.modo[g], 3000); free(p); }
        x.n = 0; aparato(&x); interfaz(&x, 0, 0, 1, 0xff, 0); punto(&x, 0x81, 5, 0x1400, 1); ESPERA(!uvc_lee(&a, x.d, x.n), "esa no es de video");
        break; }
    case 1: case 2: {                               /* lo normal: ver, oír, llenar, foto, grabar */
        n == 1 ? ms2109(&x) : vieja(&x); falsa(&f, &x); f.fin_avisa = n == 1;
        Captura *c = cap_abre(&f.u, x.d, x.n, -1, true); cap_pantalla(c, tam); suena(c); duerme(2);
        d = mira(0, &w, &h); colores(d, w, h, 210, 2130, 12); ESPERA(d && es(d, w, 100, 540, 0, 0, 0, 0) && es(d, w, 2240, 540, 0, 0, 0, 0), "las franjas");
        cap_imagen(c, true, false, false); duerme(.15); d = mira(0, &w, &h); colores(d, w, h, 0, 2340, 12);
        cap_imagen(c, false, true, false); duerme(.15); d = mira(0, &w, &h); const int an = n == 1 ? 1920 : 1440; colores(d, w, h, 1170 - an / 2, 1170 + an / 2, 12); ESPERA(d && es(d, w, 1170 - an / 2 - 20, 540, 0, 0, 0, 0), "como llega");
        cap_imagen(c, false, false, false); duerme(.1);
        unsigned long nf; uint8_t *j = cap_foto(c, &nf); int jw = 0, jh = 0, js, jc; tjhandle t = tjInitDecompress(); ESPERA(j && !tjDecompressHeader3(t, j, nf, &jw, &jh, &js, &jc) && jw == 1280 && jh == 720, "foto %dx%d", jw, jh); if (j) pi_foto_suelta(j); tjDestroy(t);
        cap_tamano(c, &vid[0], &vid[1]); ESPERA(vid[0] == 1280 && vid[1] == 720, "video %dx%d", vid[0], vid[1]);
        ESPERA(cap_graba(c, vid), "grabar"); const uint64_t g0 = ahora_ns(); uint64_t ta = 0, u = 0; uint64_t oidos = 0; int16_t b[2048];
        while (ahora_ns() - g0 < 2000000000u) { uint32_t k; while ((k = cap_oye(c, b, 1024, &u))) { ESPERA(u > ta, "la hora del sonido se devolvió"); ta = u; oidos += k; } usleep(10000); }
        d = mira(1, &w, &h); colores(d, w, h, 0, w, 12);
        cap_estado(c, st); cap_graba(c, NULL); ESPERA(ve[1].atras == 0, "la hora del video se devolvió"); ESPERA(st[D_GRABADOS] > 8, "grabados %d", (int)st[D_GRABADOS]);     /* cuántos alcanza depende de lo lento que dibuje este computador; el caso 17 mide que no se pierdan */
        ESPERA(llabs((long long)oidos - 96000) < 1500, "sonido grabado %d", (int)oidos); ESPERA(llabs((long long)(ta - ve[1].hora)) < 80000000, "sonido y video a %lld ms", (long long)(ta - ve[1].hora) / 1000000);
        duerme(.3); calla_ya(); cap_estado(c, st);
        ESPERA(st[D_ESTADO] == E_VIENDO && st[D_ROTOS] == 0 && st[D_CAMBIOS] == 1, "estado %d, rotos %d, cambios %d", (int)st[D_ESTADO], (int)st[D_ROTOS], (int)st[D_CAMBIOS]);
        printf("   imagen: %d cuadros en %.1f s, la app demora %.1f ms\n", (int)st[D_BUENOS], (ahora_ns() - f.t0) / 1e9, st[D_DEMORA] / 1000.); ESPERA(st[D_FUENTE] == SO_DIRECTO, "sonido directo"); buen_sonido(1000); acaba(c); break; }
    case 3: case 4: case 5: case 6: {               /* sin comprimir, y por bulto */
        static const char *const cc[] = {"YUY2", "UYVY", "NV12"}; if (n < 6) cruda(&x, cc[n - 3]); else bulto(&x);
        falsa(&f, &x); Captura *c = cap_abre(&f.u, x.d, x.n, -1, true); cap_pantalla(c, tam); suena(c); duerme(4); d = mira(0, &w, &h); colores(d, w, h, 210, 2130, 12); calla_ya(); cap_estado(c, st);
        ESPERA(st[D_ESTADO] == E_VIENDO && st[D_BUENOS] > (n == 6 ? 150 : 90) && st[D_ROTOS] == 0, "estado %d, buenos %d, rotos %d", (int)st[D_ESTADO], (int)st[D_BUENOS], (int)st[D_ROTOS]); buen_sonido(1000); acaba(c); break; }
    case 7: case 8: {                               /* los relojes no van iguales */
        ms2109(&x); falsa(&f, &x); f.reloj = n == 7 ? 1.002 : .998; Captura *c = cap_abre(&f.u, x.d, x.n, -1, true); cap_pantalla(c, tam); suena(c); duerme(12); calla_ya(); cap_estado(c, st);
        ESPERA(st[D_COLCHON] < 600, "el sonido se fue atrasando: %d", (int)st[D_COLCHON]); buen_sonido(1000 * f.reloj); acaba(c); break; }
    case 9: {                                       /* cable malo: se pierden paquetes; los cuadros dañados no se muestran */
        ms2109(&x); falsa(&f, &x); f.pierde = .003; Captura *c = cap_abre(&f.u, x.d, x.n, -1, true); cap_pantalla(c, tam); duerme(2.5); d = mira(0, &w, &h); colores(d, w, h, 210, 2130, 12); cap_estado(c, st);
        ESPERA(st[D_ROTOS] > 3 && st[D_BUENOS] > 40, "buenos %d, rotos %d", (int)st[D_BUENOS], (int)st[D_ROTOS]); ESPERA(st[D_PINTADOS] <= st[D_BUENOS], "pintó dañados"); acaba(c); break; }
    case 10: {                                      /* la consola se apaga y se vuelve a prender */
        ms2109(&x); falsa(&f, &x); f.apaga = 1500000000u; f.prende = 5000000000u; Captura *c = cap_abre(&f.u, x.d, x.n, -1, true); cap_pantalla(c, tam); duerme(1.2); cap_estado(c, st); ESPERA(st[D_ESTADO] == E_VIENDO, "1");
        duerme(2.8); cap_estado(c, st); ESPERA(st[D_ESTADO] == E_SIN_IMAGEN, "debía avisar que no llega: %d", (int)st[D_ESTADO]); duerme(2); cap_estado(c, st); ESPERA(st[D_ESTADO] == E_VIENDO, "debía volver sola: %d", (int)st[D_ESTADO]); acaba(c); break; }
    case 11: {                                      /* se desconecta en plena marcha */
        ms2109(&x); falsa(&f, &x); f.muere = 1200000000u; Captura *c = cap_abre(&f.u, x.d, x.n, -1, true); cap_pantalla(c, tam); duerme(1.6); cap_estado(c, st); ESPERA(st[D_ESTADO] == E_SE_FUE, "estado %d", (int)st[D_ESTADO]); cap_pantalla(c, NULL); f.nc[0] = f.nc[1] = 0; cap_cierra(c); break; }
    case 12: {                                      /* el modo que escoge no da imagen: pasa solo a otro */
        ms2109(&x); falsa(&f, &x); f.trabado = 1; Captura *c = cap_abre(&f.u, x.d, x.n, -1, true); cap_pantalla(c, tam); for (int k = 0; k < 40; ++k) { duerme(1); cap_estado(c, st); if (st[D_ESTADO] == E_VIENDO) break; }
        ESPERA(st[D_ESTADO] == E_VIENDO && f.m->formato == F_YUY2, "estado %d", (int)st[D_ESTADO]); acaba(c); break; }
    case 13: {                                      /* cambiar de calidad andando, muchas veces, y girar la pantalla */
        ms2109(&x); falsa(&f, &x); Captura *c = cap_abre(&f.u, x.d, x.n, 0, true); suena(c); static int otra[2] = {1080, 2340};
        for (int k = 0; k < 8; ++k) { cap_pantalla(c, k & 1 ? otra : tam); cap_modo(c, k); duerme(.7); cap_estado(c, st); ESPERA(st[D_MODO] == k && st[D_ESTADO] == E_VIENDO, "modo %d: %d estado %d", k, (int)st[D_MODO], (int)st[D_ESTADO]); cap_pantalla(c, NULL); }
        cap_pantalla(c, tam); d = mira(0, &w, &h); colores(d, w, h, 210, 2130, 12); calla_ya(); cap_estado(c, st); buen_sonido(1000); acaba(c); break; }
    case 14: {                                      /* no cabe en el cable la más grande, y contesta mal al ponerse de acuerdo */
        ms2109(&x); falsa(&f, &x); f.no_cabe = f.raro = true; Captura *c = cap_abre(&f.u, x.d, x.n, 0, true); cap_pantalla(c, tam); duerme(2); cap_estado(c, st); ESPERA(st[D_ESTADO] == E_VIENDO && st[D_CABE] < 2700, "estado %d cabe %d", (int)st[D_ESTADO], (int)st[D_CABE]); acaba(c); break; }
    case 15: {                                      /* abrir y cerrar seguido; y el sonido para Android */
        ms2109(&x); for (int k = 0; k < 15; ++k) { falsa(&f, &x); Captura *c = cap_abre(&f.u, x.d, x.n, -1, true); if (k & 1) cap_pantalla(c, tam); usleep((useconds_t)(k * 9000)); acaba(c); suelta(&f); }
        falsa(&f, &x); Captura *c = cap_abre(&f.u, x.d, x.n, -1, true); duerme(.5); cap_suelta_sonido(c); duerme(.5); cap_estado(c, st); ESPERA(st[D_FUENTE] == SO_ANDROID && !(f.reclamadas & 16) && st[D_ESTADO] == E_VIENDO, "sonido %d", (int)st[D_FUENTE]); acaba(c); break; }
    case 17: {                                      /* grabando no se pierden cuadros (pantalla chiquita y 480 líneas, para que el dibujo no sea lo que frena) */
        ms2109(&x); falsa(&f, &x); static int chica[2] = {390, 180}; Captura *c = cap_abre(&f.u, x.d, x.n, 5, true); cap_pantalla(c, chica); duerme(1); cap_estado(c, st); ESPERA(st[D_AL] == 480, "modo de %d líneas", (int)st[D_AL]); cap_tamano(c, &vid[0], &vid[1]);
        cap_graba(c, vid); cap_estado(c, st); const int64_t g = st[D_GRABADOS], b = st[D_BUENOS]; duerme(2.5); cap_estado(c, st); cap_graba(c, NULL);
        const int van = (int)(st[D_GRABADOS] - g), son = (int)(st[D_BUENOS] - b); printf("   grabados %d de %d\n", van, son); ESPERA(van >= son - 3 && son > 140, "se perdieron"); acaba(c); break; }
    case 18: {                                      /* un tropiezo que no es una desconexión: sigue sola y en el mismo sitio */
        ms2109(&x); falsa(&f, &x); f.tropieza = 1200000000u; Captura *c = cap_abre(&f.u, x.d, x.n, 5, true); duerme(1.4); cap_estado(c, st); ESPERA(st[D_ESTADO] == E_VIENDO, "en el tropiezo: %d", (int)st[D_ESTADO]);
        duerme(.5); cap_estado(c, st); const int64_t b = st[D_BUENOS], s = st[D_SONARON]; duerme(1); cap_estado(c, st);
        ESPERA(f.tropiezos > 5 && st[D_ESTADO] == E_VIENDO && st[D_CAMBIOS] == 1, "tropiezos %d estado %d cambios %d", f.tropiezos, (int)st[D_ESTADO], (int)st[D_CAMBIOS]);
        ESPERA(st[D_BUENOS] - b > 50 && st[D_SONARON] - s > 45000, "volvió a medias: %d cuadros, %d de sonido", (int)(st[D_BUENOS] - b), (int)(st[D_SONARON] - s)); acaba(c); break; }
    case 19: {                                      /* la consola pasa un buen rato apagada: vuelve sola y con la misma calidad */
        ms2109(&x); falsa(&f, &x); f.apaga = 1000000000u; f.prende = 17000000000u; Captura *c = cap_abre(&f.u, x.d, x.n, -1, true); duerme(.9); cap_estado(c, st); const int64_t m = st[D_MODO]; duerme(19); cap_estado(c, st);
        ESPERA(st[D_ESTADO] == E_VIENDO && st[D_MODO] == m, "estado %d, modo %d y era %d", (int)st[D_ESTADO], (int)st[D_MODO], (int)m); acaba(c); break; }
    case 20: {                                      /* lo que le pasó al usuario: el camino de Android metiendo silencio encima del sonido directo */
        ms2109(&x); falsa(&f, &x); Captura *c = cap_abre(&f.u, x.d, x.n, 5, true); suena(c); static const int16_t nada[384]; uint64_t t = ahora_ns();
        for (int k = 0; k < 1000; ++k) { t += 4000000; const int64_t q = (int64_t)(t - ahora_ns()); if (q > 0) usleep((useconds_t)(q / 1000)); so_de_android(cap_audio(c), nada, 192); }
        calla_ya(); cap_estado(c, st); ESPERA(st[D_SONARON] < 48000 * 4.6, "llegó el doble: %d", (int)st[D_SONARON]); buen_sonido(1000); acaba(c); break; }
    case 16: {                                      /* una que no es de video */
        aparato(&x); interfaz(&x, 0, 0, 1, 0xff, 0); punto(&x, 0x81, 5, 0x1400, 1); falsa(&f, &x); Captura *c = cap_abre(&f.u, x.d, x.n, -1, true); cap_pantalla(c, tam); unsigned long nf = 0; ESPERA(!cap_foto(c, &nf), "foto"); cap_estado(c, st); ESPERA(st[D_ESTADO] == E_NO_SIRVE, "estado"); cap_cierra(c); break; }
    }
}

int main(int c, char **v)
{
    for (int i = 1; i < c; ++i) { const int antes = malas; caso(atoi(v[i])); printf("caso %s: %s\n", v[i], malas == antes ? "bien" : "MAL"); fflush(stdout); }
    return malas != 0;
}
