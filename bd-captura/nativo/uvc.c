#include "uvc.h"
#include <errno.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>

static uint32_t r16(const uint8_t *p) { return p[0] | (uint32_t)p[1] << 8; }
static uint32_t r24(const uint8_t *p) { return r16(p) | (uint32_t)p[2] << 16; }
static uint32_t r32(const uint8_t *p) { return r16(p) | r16(p + 2) << 16; }
static void e16(uint8_t *p, uint32_t v) { p[0] = (uint8_t)v; p[1] = (uint8_t)(v >> 8); }
static void e32(uint8_t *p, uint32_t v) { e16(p, v); e16(p + 2, v >> 16); }

uint64_t ahora_ns(void)
{
    struct timespec t;
    clock_gettime(CLOCK_MONOTONIC, &t);
    return (uint64_t)t.tv_sec * 1000000000u + (uint64_t)t.tv_nsec;
}

/* ---------------------------------------------------------------- lo que sabe hacer */

const char *uvc_formato(uint8_t f)
{
    static const char *const n[] = {"MJPEG", "YUY2", "UYVY", "NV12", "otro"};
    return n[f < F_RARO ? f : F_RARO];
}

uint32_t uvc_fps(const Modo *m) { return m->cada ? (10000000u + m->cada / 2u) / m->cada : 0; }

static void pon_modo(Aparato *a, uint8_t formato, uint8_t indice, uint8_t interfaz, const uint8_t *p, uint32_t cada, uint32_t tope)
{
    const uint32_t w = r16(p + 5), h = r16(p + 7);
    if (formato == F_RARO || !w || !h || w > 4096 || h > 4096 || cada < 41666u || cada > 10000000u) { ++a->raros; return; }
    for (uint32_t i = 0; i < a->modos; ++i) {
        const Modo *m = &a->modo[i];
        if (m->formato == formato && m->w == w && m->h == h && uvc_fps(m) == (10000000u + cada / 2u) / cada) return;
    }
    if (a->modos < MODOS) a->modo[a->modos++] = (Modo){w, h, cada, tope, formato, indice, p[3], interfaz};
}

static void cuadros(Aparato *a, uint8_t formato, uint8_t indice, uint8_t interfaz, const uint8_t *p, uint32_t n)
{
    if (n < 26) return;
    const uint32_t tope = r32(p + 17), cuantos = p[25];
    if (cuantos) {
        for (uint32_t i = 0; i < cuantos && 30 + i * 4 <= n; ++i) pon_modo(a, formato, indice, interfaz, p, r32(p + 26 + i * 4), tope);
        return;
    }
    if (n < 38) return;
    const uint32_t menos = r32(p + 26), mas = r32(p + 30);          /* de tanto a tanto: se ofrecen los de siempre que quepan */
    static const uint32_t van[] = {166666, 200000, 333333, 400000};
    bool hubo = false;
    for (uint32_t i = 0; i < 4; ++i) if (van[i] + 1 >= menos && van[i] <= mas + 1) { pon_modo(a, formato, indice, interfaz, p, van[i], tope); hubo = true; }
    if (!hubo) pon_modo(a, formato, indice, interfaz, p, r32(p + 21), tope);
}

bool uvc_lee(Aparato *a, const uint8_t *d, size_t n)
{
    memset(a, 0, sizeof *a);
    a->control = -1;
    uint8_t itf = 0, alt = 0, clase = 0, sub = 0, prot = 0, formato = F_RARO, indice = 0;
    Sonido s = {0};
    uint32_t hz[8] = {0}, hzs = 0, de = 0, a_hz = 0;
    Alterna *ultima = NULL;
    int configuracion = 0;
    for (size_t o = 0; o + 2 <= n;) {
        const uint8_t *p = d + o;
        const uint32_t l = p[0];
        if (l < 2 || o + l > n) break;
        o += l;
        if (p[1] == 1 && l >= 14) { a->marca = (uint16_t)r16(p + 8); a->modelo = (uint16_t)r16(p + 10); }
        else if (p[1] == 2) { if (++configuracion > 1) break; }                 /* solo la primera configuración, que es la que está puesta */
        else if (p[1] == 4 && l >= 9) {
            itf = p[2]; alt = p[3]; clase = p[5]; sub = p[6]; prot = p[7];
            ultima = NULL;
            if (clase == 14 && sub == 1 && a->control < 0) a->control = itf;
            if (clase == 1 && sub == 2) { a->hay_sonido = true; s = (Sonido){.interfaz = itf, .cual = alt}; hzs = de = a_hz = 0; }
        } else if (p[1] == 0x24 && l >= 3 && clase == 14 && sub == 1) {
            if (p[2] == 1 && l >= 5 && !a->version) a->version = (uint16_t)r16(p + 3);
        } else if (p[1] == 0x24 && l >= 3 && clase == 14 && sub == 2) {
            switch (p[2]) {
            case 4:                                     /* sin comprimir: el formato va en las cuatro primeras letras */
                if (l < 27) break;
                indice = p[3];
                formato = !memcmp(p + 5, "YUY2", 4) || !memcmp(p + 5, "YUYV", 4) ? F_YUY2 : !memcmp(p + 5, "UYVY", 4) ? F_UYVY : !memcmp(p + 5, "NV12", 4) ? F_NV12 : F_RARO;
                break;
            case 6: if (l >= 5) { formato = F_MJPEG; indice = p[3]; } break;
            case 0x10: formato = F_RARO; break;         /* H.264 y parecidos: su cuadro es distinto y no se ofrece */
            case 5: case 7: cuadros(a, formato, indice, itf, p, l); break;
            case 0x11: ++a->raros; break;
            case 0x0d: if (l >= 6 && !a->matriz) a->matriz = p[5]; break;
            }
        } else if (p[1] == 5 && l >= 7) {
            const uint32_t m = r16(p + 4), cabe = (m & 0x7ff) * (1 + (m >> 11 & 3));
            ultima = NULL;
            if (clase == 14 && sub == 2 && p[2] & 0x80 && ((p[3] & 3) == 1 || (p[3] & 3) == 2) && a->alternas < ALTERNAS) {
                ultima = &a->alterna[a->alternas++];
                *ultima = (Alterna){cabe, itf, alt, p[2], (p[3] & 3) == 1 ? USB_ISO : USB_BULTO};
            }
            if (clase == 1 && sub == 2 && p[2] & 0x80 && (p[3] & 3) == 1) {
                s.punto = p[2];
                s.cabe = (uint16_t)cabe;
                s.sirve = prot == 0 && s.canales >= 1 && s.canales <= 2 && s.bytes >= 2 && s.bytes <= 4 && (hzs || de);
                if (!hzs && de) for (uint32_t k = 0; k < 3; ++k) { const uint32_t v = (uint32_t[]){48000, 44100, 32000}[k]; if (v >= de && v <= a_hz) hz[hzs++] = v; }
                for (uint32_t k = 0; k < (hzs ? hzs : 1) && a->sonidos < SONIDOS; ++k) {
                    s.hz = hzs ? hz[k] : 0;
                    Sonido x = s;
                    if (!x.hz) x.sirve = false;
                    /* las MS2109, que son casi todas las baratas, dicen «un canal a 96000» y en realidad mandan dos a 48000 */
                    if (x.sirve && x.canales == 1 && x.hz == 96000 && x.bytes == 2) { x.canales = 2; x.hz = 48000; }
                    a->sonido[a->sonidos++] = x;
                }
            }
        } else if (p[1] == 0x30 && l >= 6 && ultima) {
            const uint32_t v = r16(p + 4);              /* USB 3: lo que cabe por turno */
            if (ultima->tipo == USB_ISO && v) ultima->cabe = v;
        } else if (p[1] == 0x24 && l >= 3 && clase == 1 && sub == 2) {
            if (p[2] == 2 && l >= 8 && p[3] == 1 && prot == 0) {
                s.canales = p[4];
                s.bytes = p[5];
                hzs = 0;
                if (p[7]) for (uint32_t k = 0; k < p[7] && k < 8 && 11 + k * 3 <= l; ++k) hz[hzs++] = r24(p + 8 + k * 3);
                else if (l >= 14) { de = r24(p + 8); a_hz = r24(p + 11); }
            }
        } else if (p[1] == 0x25 && l >= 4 && clase == 1 && sub == 2 && p[2] == 1) {
            for (uint32_t k = 0; k < a->sonidos; ++k) if (a->sonido[k].interfaz == itf && a->sonido[k].cual == alt) a->sonido[k].cambia_hz = p[3] & 1;
        }
    }
    return a->modos && a->alternas;
}

/* Para jugar: primero que sea fluido, después que sea 720p (el tamaño al que dibuja la Xbox 360) y, si empatan, el que menos aprieta el cable */
int uvc_mejor(const Aparato *a, const bool *no)
{
    int gana = -1;
    int32_t puntos = -1;
    for (uint32_t i = 0; i < a->modos; ++i) {
        if (no && no[i]) continue;
        const Modo *m = &a->modo[i];
        const uint32_t fps = uvc_fps(m);
        const uint64_t cable = m->formato == F_MJPEG ? 0 : (uint64_t)m->w * m->h * (m->formato == F_NV12 ? 3 : 4) / 2 * fps;
        if (cable > 40000000u) continue;                /* por USB 2 no pasa entero, aunque ella diga que sí */
        const bool ancho = m->w * 9 == m->h * 16;
        const int32_t tamano = m->h == 720 ? 500 : m->h > 720 && m->h <= 1080 ? 400 : m->h > 1080 ? 200 : (int32_t)(m->h * 300 / 720);
        const int32_t p = (fps >= 50 ? 600 : fps >= 29 ? 500 : (int32_t)fps * 8) + tamano + (ancho ? 150 : 0) + (m->formato == F_MJPEG ? 0 : 20);
        if (p > puntos) { puntos = p; gana = (int)i; }
    }
    return gana;
}

/* ---------------------------------------------------------------- ponerse de acuerdo en un modo */

int uvc_pacta(Usb *u, const Aparato *a, const Modo *m, uint32_t *paquete, uint32_t *cuadro)
{
    const uint16_t n = a->version >= 0x150 ? 48 : a->version >= 0x110 ? 34 : 26;
    uint8_t p[48] = {0};
    e16(p, 1);                                          /* lo que no se negocia es la velocidad */
    p[2] = m->indice;
    p[3] = m->cuadro;
    e32(p + 4, m->cada);
    int r = 0;
    for (int vez = 0; vez < 2; ++vez) {
        r = u->control(u, 0x21, 0x01, 0x0100, m->interfaz, p, n);
        if (r < 0 && r != -EPIPE) return r;
        uint8_t q[48] = {0};
        r = u->control(u, 0xa1, 0x81, 0x0100, m->interfaz, q, n);
        if (r < 26) break;                              /* algunas no contestan bien: se sigue con lo pedido */
        memcpy(p, q, n);
        if (p[2] != m->indice || p[3] != m->cuadro) { p[2] = m->indice; p[3] = m->cuadro; e32(p + 4, m->cada); }
    }
    r = u->control(u, 0x21, 0x01, 0x0200, m->interfaz, p, n);
    if (r < 0) return r;
    uint32_t c = r32(p + 18), e = r32(p + 22);
    if ((e & 0xffff0000u) == 0xffff0000u) e &= 0xffffu;
    const uint32_t crudo = m->formato == F_MJPEG ? 0 : m->formato == F_NV12 ? m->w * m->h * 3 / 2 : m->w * m->h * 2;
    if (crudo) c = crudo;
    else if (c < m->w * m->h / 2 || c > 32u << 20) c = m->w * m->h * 2;
    *cuadro = c;
    *paquete = e;
    return 0;
}

int uvc_alterna(const Aparato *a, const Modo *m, uint32_t paquete)
{
    int justa = -1, grande = -1;
    for (uint32_t i = 0; i < a->alternas; ++i) {
        const Alterna *x = &a->alterna[i];
        if (x->interfaz != m->interfaz) continue;
        if (x->tipo == USB_BULTO) return (int)i;
        if (!x->cabe) continue;
        if (grande < 0 || x->cabe > a->alterna[grande].cabe) grande = (int)i;
        if (paquete && x->cabe >= paquete && (justa < 0 || x->cabe < a->alterna[justa].cabe)) justa = (int)i;
    }
    return justa >= 0 ? justa : grande;
}

int uvc_menos(const Aparato *a, int cual)
{
    int r = -1;
    for (uint32_t i = 0; i < a->alternas; ++i) {
        const Alterna *x = &a->alterna[i];
        if (x->interfaz == a->alterna[cual].interfaz && x->tipo == USB_ISO && x->cabe && x->cabe < a->alterna[cual].cabe && (r < 0 || x->cabe > a->alterna[r].cabe)) r = (int)i;
    }
    return r;
}

/* ---------------------------------------------------------------- armar los cuadros */

bool arma_empieza(Armador *a, uint32_t cabe)
{
    memset(a, 0, sizeof *a);
    pthread_condattr_t t;
    pthread_condattr_init(&t);
    pthread_condattr_setclock(&t, CLOCK_MONOTONIC);
    pthread_mutex_init(&a->m, NULL);
    pthread_cond_init(&a->c, &t);
    pthread_condattr_destroy(&t);
    a->cabe = cabe;
    arma_modo(a, -1, 0);
    a->va.d = malloc(cabe);
    a->listo.d = malloc(cabe);
    a->lee.d = malloc(cabe);
    return a->va.d && a->listo.d && a->lee.d;
}

void arma_modo(Armador *a, int modo, uint32_t exacto)
{
    a->modo = modo;
    a->exacto = exacto;
    a->fid = -1;
    a->sobra = true;                                    /* el primero casi siempre se coge empezado */
    a->roto = a->cierra = false;
    a->resta = a->va.n = 0;
}

void arma_acaba(Armador *a)
{
    free(a->va.d);
    free(a->listo.d);
    free(a->lee.d);
    a->va.d = a->listo.d = a->lee.d = NULL;
    pthread_cond_destroy(&a->c);
    pthread_mutex_destroy(&a->m);
}

static void entrega(Armador *a)
{
    const uint32_t n = a->va.n;
    if (a->sobra || !n) { a->va.n = 0; a->roto = a->sobra = false; return; }
    const bool bien = !a->roto && (a->exacto ? n == a->exacto : n > 100 && a->va.d[0] == 0xff && a->va.d[1] == 0xd8);
    pthread_mutex_lock(&a->m);
    if (bien) {
        a->va.modo = a->modo;
        a->va.fin = ahora_ns();
        const Cuadro c = a->listo;
        a->listo = a->va;
        a->va = c;
        if (a->nuevo) ++a->saltados;                    /* el anterior no alcanzó a pintarse: se bota, que lo que vale es el último */
        a->nuevo = true;
        ++a->buenos;
        pthread_cond_signal(&a->c);
    } else ++a->rotos;
    pthread_mutex_unlock(&a->m);
    a->va.n = 0;
    a->roto = false;
}

static void echa(Armador *a, const uint8_t *p, uint32_t n)
{
    if (!n) return;
    if (a->va.n + n > a->cabe) { a->roto = true; n = a->cabe - a->va.n; }
    memcpy(a->va.d + a->va.n, p, n);
    a->va.n += n;
    a->bytes += n;
}

/* devuelve lo que mide la cabecera, o 0 si no es una */
static uint32_t cabecera(Armador *a, const uint8_t *p, uint32_t n, uint64_t t)
{
    const uint32_t l = n ? p[0] : 0;
    if (n < 2 || l < 2 || l > n || l > 64) { if (n) { ++a->cabecera_mala; a->roto = true; } return 0; }
    const int fid = p[1] & 1;
    if (fid != a->fid) {                                /* empezó otro */
        if (a->fid >= 0) entrega(a);
        else a->sobra = true;
        a->fid = fid;
        a->va.n = 0;
        a->va.t = t;
        a->roto = false;
    }
    if (p[1] & 0x40) a->roto = true;
    return l;
}

void arma_envio(Armador *a, const uint8_t *p, uint32_t n, bool falla, uint64_t t)
{
    if (falla) { a->roto = true; return; }
    if (!n) return;
    const uint32_t l = cabecera(a, p, n, t);
    if (!l) return;
    if (!a->va.n) a->va.t = t;
    echa(a, p + l, n - l);
    if (p[1] & 2) entrega(a);                           /* ella avisa que ese era el último pedazo: no hay que esperar al siguiente cuadro */
}

void arma_bulto(Armador *a, const uint8_t *p, uint32_t n, uint32_t pedido, uint32_t envio, bool falla, uint64_t t)
{
    if (falla) { a->roto = true; a->resta = 0; a->cierra = false; return; }
    if (!a->resta) {
        if (!n) return;
        const uint32_t l = cabecera(a, p, n, t);
        if (!l) return;
        if (!a->va.n) a->va.t = t;
        a->resta = envio > n ? envio : n;
        a->cierra = (p[1] & 2) != 0;
        echa(a, p + l, n - l);
    } else echa(a, p, n);
    a->resta -= n < a->resta ? n : a->resta;
    if (n < pedido || !a->resta) {                      /* llegó corto: se acabó el envío */
        a->resta = 0;
        if (a->cierra) entrega(a);
        a->cierra = false;
    }
}

bool arma_toma(Armador *a, int ms)
{
    pthread_mutex_lock(&a->m);
    if (!a->nuevo && !a->fin && ms > 0) {
        struct timespec t;
        clock_gettime(CLOCK_MONOTONIC, &t);
        t.tv_nsec += (long)(ms % 1000) * 1000000;
        t.tv_sec += ms / 1000 + t.tv_nsec / 1000000000;
        t.tv_nsec %= 1000000000;
        pthread_cond_timedwait(&a->c, &a->m, &t);
    }
    const bool hay = a->nuevo;
    if (hay) {
        const Cuadro c = a->lee;
        a->lee = a->listo;
        a->listo = c;
        a->nuevo = false;
    }
    pthread_mutex_unlock(&a->m);
    return hay;
}

void arma_despierta(Armador *a)
{
    pthread_mutex_lock(&a->m);
    pthread_cond_signal(&a->c);
    pthread_mutex_unlock(&a->m);
}
