#include "sonido.h"
#include <string.h>

uint32_t an_hay(Anillo *a) { return atomic_load_explicit(&a->e, memory_order_acquire) - atomic_load_explicit(&a->l, memory_order_relaxed); }

void an_mete(Anillo *a, const int16_t *p, uint32_t n)
{
    const uint32_t e = atomic_load_explicit(&a->e, memory_order_relaxed), libre = AN_CAPACIDAD - (e - atomic_load_explicit(&a->l, memory_order_acquire));
    if (n > libre) n = libre;
    for (uint32_t i = 0; i < n; ++i) {
        const uint32_t k = (e + i) % AN_CAPACIDAD;
        a->d[k * 2] = p[i * 2];
        a->d[k * 2 + 1] = p[i * 2 + 1];
    }
    atomic_store_explicit(&a->e, e + n, memory_order_release);
}

uint32_t an_saca(Anillo *a, int16_t *p, uint32_t n)
{
    const uint32_t l = atomic_load_explicit(&a->l, memory_order_relaxed), hay = atomic_load_explicit(&a->e, memory_order_acquire) - l;
    if (n > hay) n = hay;
    for (uint32_t i = 0; i < n; ++i) {
        const uint32_t k = (l + i) % AN_CAPACIDAD;
        p[i * 2] = a->d[k * 2];
        p[i * 2 + 1] = a->d[k * 2 + 1];
    }
    atomic_store_explicit(&a->l, l + n, memory_order_release);
    return n;
}

void so_empieza(Audio *s)
{
    memset(s, 0, sizeof *s);
    s->hz = 48000;
    s->sale_hz = 48000;
    s->volumen = 100;
    s->espera = s->piso = .022;
    s->sobra_min = ~0u;
}

int so_escoge(const Aparato *a)
{
    int r = -1, mejor = -1;
    for (uint32_t i = 0; i < a->sonidos; ++i) {
        const Sonido *s = &a->sonido[i];
        if (!s->sirve) continue;
        const int p = (s->canales == 2 ? 8 : 0) + (s->hz == 48000 ? 4 : s->hz == 44100 ? 3 : 0) + (s->bytes == 2 ? 2 : 0);
        if (p > mejor) { mejor = p; r = (int)i; }
    }
    return r;
}

static void llega(Audio *s, const int16_t *p, uint32_t n)
{
    an_mete(&s->suena, p, n);
    if (s->grabando) an_mete(&s->graba, p, n);
    s->llegaron += n;
}

void so_paquete(Audio *s, const Sonido *f, const uint8_t *p, uint32_t n)
{
    const uint32_t cada = (uint32_t)f->canales * f->bytes;      /* a lo más, 8 */
    int16_t b[512];
    uint32_t k = 0;
    while (n) {
        const uint8_t *x = p;
        if (s->restan || n < cada) {
            while (s->restan < cada && n) { s->resto[s->restan++] = *p++; --n; }
            if (s->restan < cada) break;
            s->restan = 0;
            x = s->resto;
        } else { p += cada; n -= cada; }
        /* de 16, 24 o 32 bits, lo que vale es lo de arriba */
        const uint32_t o = f->bytes - 2u;
        const int16_t i = (int16_t)(x[o] | x[o + 1] << 8);
        const uint8_t *y = x + (f->canales == 2 ? f->bytes : 0);
        b[k * 2] = i;
        b[k * 2 + 1] = (int16_t)(y[o] | y[o + 1] << 8);
        if (++k == 256) { llega(s, b, k); k = 0; }
    }
    if (k) llega(s, b, k);
}

/* si el sonido ya llega directo por USB, lo de Android no entra: los dos a la vez se mezclan y suena picado */
void so_de_android(Audio *s, const int16_t *p, uint32_t n)
{
    if (s->fuente != SO_ANDROID) return;
    llega(s, p, n);
}

/* Los relojes de la capturadora y del celular nunca van iguales, así que esto se estira o se encoge un poquitico (menos de medio por ciento, no se
 * oye) para que lo guardado se quede en «espera». Si se atrasa de verdad, se salta lo que sobra pasando suave de un pedazo al otro: mejor eso que ir
 * todo el juego con el sonido tarde. */
static float una(const Anillo *a, uint32_t l, double pos, uint32_t c)
{
    const uint32_t k = l + (uint32_t)pos, x = k % AN_CAPACIDAD, y = (k + 1) % AN_CAPACIDAD;
    const float q = (float)(pos - (uint32_t)pos);
    return (float)a->d[x * 2 + c] + (float)(a->d[y * 2 + c] - a->d[x * 2 + c]) * q;
}

void so_saca(Audio *s, int16_t *p, uint32_t n)
{
    Anillo *a = &s->suena;
    const uint32_t hz = s->hz, cruce = hz / 150u;               /* 6,7 ms para pasar de un pedazo al otro */
    uint32_t l = atomic_load_explicit(&a->l, memory_order_relaxed);
    const uint32_t hay = atomic_load_explicit(&a->e, memory_order_acquire) - l;
    const uint32_t meta = (uint32_t)((s->espera + (double)n / s->sale_hz) * hz);
    const float v = (float)s->volumen / 100.f;
    s->sacados += n;
    if (!s->sonando) {
        if (hay < meta) { memset(p, 0, n * 4u); return; }
        l += hay - meta;                                        /* se arranca siempre desde lo último */
        atomic_store_explicit(&a->l, l, memory_order_release);
        s->sonando = true;
        s->suave = s->pos = 0;
        s->mezcla = s->ventana = 0;
        s->sobra_min = ~0u;
        so_saca(s, p, n);
        return;
    }
    const uint32_t sobra = hay > meta ? hay - meta : 0;
    if (sobra < s->sobra_min) s->sobra_min = sobra;
    s->ventana += n;
    if (!s->mezcla && (sobra > hz / 12u || (s->ventana >= s->sale_hz / 2u && s->sobra_min > hz / 80u))) {
        s->corre = sobra > hz / 12u ? sobra : s->sobra_min;
        s->mezcla = cruce;
        s->suave = 0;
        ++s->brincos;
        s->ventana = 0;
        s->sobra_min = ~0u;
    } else if (s->ventana >= s->sale_hz / 2u) { s->ventana = 0; s->sobra_min = ~0u; }
    s->quieto += n;
    if (s->quieto > (uint64_t)s->sale_hz * 20u && s->espera > s->piso) { s->espera -= .001; s->quieto = 0; }     /* 20 segundos sin cortes: se puede esperar menos */
    s->suave += ((double)hay - (s->mezcla ? s->corre : 0) - meta - s->suave) * .03;
    double r = s->suave / hz * .12;                             /* 10 ms de más: 0,12 % más rápido */
    if (r > .005) r = .005;
    if (r < -.005) r = -.005;
    const double paso = (double)hz / s->sale_hz * (1. + r);
    s->colchon = (uint32_t)((double)hay * 10000. / hz);
    for (uint32_t i = 0; i < n; ++i) {
        if ((uint32_t)s->pos + 1 + (s->mezcla ? s->corre : 0) >= hay) {      /* se acabó: silencio, y de ahí en adelante se guarda un poquito más */
            memset(p + i * 2, 0, (n - i) * 4u);
            atomic_store_explicit(&a->l, l + hay, memory_order_release);
            s->sonando = false;
            ++s->vacios;
            s->quieto = 0;
            if (s->sacados > s->sale_hz * 3u) {                 /* los primeros segundos no cuentan: todo se está abriendo */
                if (s->espera + .003 > s->piso) s->piso = s->espera + .003;
                if (s->piso > .06) s->piso = .06;
                if (s->espera < .075) s->espera += .008;
            }
            return;
        }
        for (uint32_t c = 0; c < 2; ++c) {
            float w = una(a, l, s->pos, c);
            if (s->mezcla) { const float q = (float)s->mezcla / (float)cruce; w = w * q + una(a, l, s->pos + s->corre, c) * (1.f - q); }
            w *= v;
            p[i * 2 + c] = (int16_t)(w > 32767.f ? 32767.f : w < -32768.f ? -32768.f : w);
        }
        s->pos += paso;
        if (s->mezcla && !--s->mezcla) s->pos += s->corre;
    }
    const uint32_t usados = (uint32_t)s->pos;
    s->pos -= usados;
    atomic_store_explicit(&a->l, l + usados, memory_order_release);
}
