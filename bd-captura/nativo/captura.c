#include "captura.h"
#include <errno.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/resource.h>
#include <unistd.h>

enum { VUELAN = 32, SUENAN = 12, POR_VIAJE = 16, POR_SONIDO = 4, BULTO = 16384 };

struct Captura {
    Usb *u;
    Aparato a;
    Armador arm;
    Audio audio;
    pthread_t h_usb, h_pinta;
    _Atomic bool fin, se_fue, suelta_sonido;
    _Atomic int estado, pide, va, error;        /* pide: el modo que escogió el usuario (-1 automático); va: el que está puesto */
    _Atomic uint32_t cambia, cambios, malos, paquete, cabe;
    bool probado[MODOS];

    Pedido *v[VUELAN], *s[SUENAN];
    uint32_t vs, ss, envio;
    int itf_video, itf_control;
    int itf_sonido, son;
    uint64_t reintento;

    /* el pintor */
    pthread_mutex_t m;
    pthread_cond_t c;
    void *quiere[2], *tiene[2];                 /* 0: la pantalla; 1: el video que se graba */
    bool cambia_v[2], fallo[2];
    bool pide_foto;
    uint8_t *foto;
    unsigned long foto_n;
    _Atomic bool llena, como_llega, negros;
    _Atomic uint32_t pintados, grabados, demora, an, al;

    uint64_t oido, oido_t;                      /* el reloj del sonido grabado */
};

const Aparato *cap_aparato(const Captura *c) { return &c->a; }
Audio *cap_audio(Captura *c) { return &c->audio; }

/* ---------------------------------------------------------------- el hilo del USB */

static void video_iso(Pedido *p)
{
    Captura *c = p->de;
    const uint64_t t = ahora_ns();
    for (uint32_t i = 0; i < p->paquetes; ++i) {
        const bool mal = p->p[i].estado != 0;
        if (mal) ++c->malos;
        arma_envio(&c->arm, p->datos + (size_t)i * p->cada, p->p[i].llego, mal, t);
    }
}

static void video_bulto(Pedido *p)
{
    Captura *c = p->de;
    if (p->estado) ++c->malos;
    arma_bulto(&c->arm, p->datos, p->llego, p->largo, c->envio, p->estado != 0, ahora_ns());
}

static void sonido_iso(Pedido *p)
{
    Captura *c = p->de;
    for (uint32_t i = 0; i < p->paquetes; ++i) {
        if (p->p[i].estado) { c->audio.restan = 0; continue; }
        so_paquete(&c->audio, &c->a.sonido[c->son], p->datos + (size_t)i * p->cada, p->p[i].llego);
    }
}

/* los que el sistema no quiso volver a recibir por un tropiezo: se mandan otra vez en vez de darlos por perdidos */
static void reintenta(Captura *c)
{
    const uint64_t t = ahora_ns();
    if (t < c->reintento) return;
    c->reintento = t + 20000000u;
    for (int k = 0; k < 2; ++k) {
        Pedido **p = k ? c->s : c->v;
        for (uint32_t i = 0, n = k ? c->ss : c->vs; i < n; ++i) if (!p[i]->volando && !p[i]->quieto) {
            const int r = c->u->manda(c->u, p[i]);
            if (r) { c->error = r; if (r == -ENODEV) c->se_fue = true; break; }
            p[i]->volando = true;
        }
    }
}

/* una vuelta: atiende lo que haya llegado. false: se desconectó */
static bool vuelta(Captura *c, int ms)
{
    Pedido *p = NULL;
    reintenta(c);
    if (c->se_fue) return false;
    const int r = c->u->recoge(c->u, &p, ms);
    if (r < 0) { c->error = r; c->se_fue = true; return false; }
    if (!r) return true;
    p->volando = false;
    if (p->quieto) return true;
    /* un pedido que vuelve con «se apagó» no quiere decir que se desconectó: también pasa si algo le toca la interfaz. Lo dice el sistema al mandar o recoger */
    p->listo(p);
    if (p->estado == -EPIPE && p->tipo == USB_BULTO) c->u->destranca(c->u, p->punto);
    const int q = c->u->manda(c->u, p);
    if (!q) p->volando = true;
    else { c->error = q; if (q == -ENODEV) { c->se_fue = true; return false; } }
    return true;
}

static void calla(Captura *c, Pedido **p, uint32_t *n)
{
    for (uint32_t i = 0; i < *n; ++i) { p[i]->quieto = true; if (p[i]->volando) c->u->cancela(c->u, p[i]); }
    const uint64_t tope = ahora_ns() + 600000000u;
    for (;;) {
        bool falta = false;
        for (uint32_t i = 0; i < *n; ++i) falta |= p[i]->volando;
        if (!falta || c->se_fue || ahora_ns() > tope || !vuelta(c, 20)) break;
    }
    bool todos = true;
    for (uint32_t i = 0; i < *n; ++i) todos &= !p[i]->volando;
    /* si alguno sigue en el aire, su memoria no se toca: el sistema todavía puede escribirle */
    for (uint32_t i = 0; i < *n; ++i) { if (todos || !p[i]->volando) pedido_borra(p[i]); p[i] = NULL; }
    *n = 0;
}

static void video_cierra(Captura *c)
{
    calla(c, c->v, &c->vs);
    if (c->itf_video >= 0) {
        if (!c->se_fue) c->u->alterna(c->u, c->itf_video, 0);
        c->u->suelta(c->u, c->itf_video);
    }
    c->itf_video = -1;
}

static bool video_abre(Captura *c, int cual)
{
    const Modo *m = &c->a.modo[cual];
    if (c->itf_control < 0 && c->a.control >= 0 && !c->u->reclama(c->u, c->a.control)) c->itf_control = c->a.control;
    int r = c->u->reclama(c->u, m->interfaz);
    if (r) { c->error = r; return false; }
    c->itf_video = m->interfaz;
    c->u->alterna(c->u, m->interfaz, 0);
    uint32_t paquete = 0, cuadro = 0;
    r = uvc_pacta(c->u, &c->a, m, &paquete, &cuadro);
    if (r) { c->error = r; video_cierra(c); return false; }
    int al = uvc_alterna(&c->a, m, paquete);
    if (al < 0) { c->error = -ENOENT; video_cierra(c); return false; }
    c->paquete = paquete;
    c->va = cual;
    arma_modo(&c->arm, cual, m->formato == F_MJPEG ? 0 : m->formato == F_NV12 ? m->w * m->h * 3 / 2 : m->w * m->h * 2);
    if (c->a.alterna[al].tipo == USB_BULTO) {
        const Alterna *x = &c->a.alterna[al];
        c->u->destranca(c->u, x->punto);
        c->envio = paquete;
        c->cabe = x->cabe;
        for (uint32_t i = 0; i < 12; ++i) {
            Pedido *p = pedido_nuevo(USB_BULTO, x->punto, BULTO, 0);
            if (!p) break;
            p->de = c;
            p->listo = video_bulto;
            r = c->u->manda(c->u, p);
            if (r) { pedido_borra(p); break; }
            p->volando = true;
            c->v[c->vs++] = p;
        }
        if (!c->vs) { c->error = r; video_cierra(c); return false; }
        return true;
    }
    for (; al >= 0; al = uvc_menos(&c->a, al)) {        /* si no cabe en el cable, la siguiente más chica */
        const Alterna *x = &c->a.alterna[al];
        r = c->u->alterna(c->u, x->interfaz, x->cual);
        if (r) { c->error = r; if (r == -ENODEV) break; continue; }
        c->cabe = x->cabe;
        for (uint32_t i = 0; i < VUELAN; ++i) {
            Pedido *p = pedido_nuevo(USB_ISO, x->punto, x->cabe, POR_VIAJE);
            if (!p) break;
            p->de = c;
            p->listo = video_iso;
            r = c->u->manda(c->u, p);
            if (r) { pedido_borra(p); c->error = r; break; }
            p->volando = true;
            c->v[c->vs++] = p;
        }
        if (c->vs >= 4) return true;
        calla(c, c->v, &c->vs);
    }
    video_cierra(c);
    return false;
}

static void sonido_cierra(Captura *c)
{
    calla(c, c->s, &c->ss);
    if (c->itf_sonido >= 0) {
        if (!c->se_fue) c->u->alterna(c->u, c->itf_sonido, 0);
        c->u->suelta(c->u, c->itf_sonido);              /* y vuelve a quedar para Android */
    }
    c->itf_sonido = -1;
    if (c->audio.fuente == SO_DIRECTO) c->audio.fuente = SO_NADA;
}

static void sonido_abre(Captura *c)
{
    c->son = so_escoge(&c->a);
    if (c->son < 0) return;
    const Sonido *s = &c->a.sonido[c->son];
    if (c->u->reclama(c->u, s->interfaz)) return;
    c->itf_sonido = s->interfaz;
    c->u->alterna(c->u, s->interfaz, 0);
    if (c->u->alterna(c->u, s->interfaz, s->cual)) { sonido_cierra(c); return; }
    if (s->cambia_hz) { uint8_t hz[3] = {(uint8_t)s->hz, (uint8_t)(s->hz >> 8), (uint8_t)(s->hz >> 16)}; c->u->control(c->u, 0x22, 0x01, 0x0100, s->punto, hz, 3); }
    c->audio.hz = s->hz;
    c->audio.restan = 0;
    for (uint32_t i = 0; i < SUENAN; ++i) {
        Pedido *p = pedido_nuevo(USB_ISO, s->punto, s->cabe, POR_SONIDO);
        if (!p) break;
        p->de = c;
        p->listo = sonido_iso;
        if (c->u->manda(c->u, p)) { pedido_borra(p); break; }
        p->volando = true;
        c->s[c->ss++] = p;
    }
    if (c->ss) c->audio.fuente = SO_DIRECTO;
    else sonido_cierra(c);
}

/* un rato sin video, pero sin dejar de atender el sonido */
static void espera(Captura *c, int ms)
{
    const uint64_t t = ahora_ns() + (uint64_t)ms * 1000000u;
    const uint32_t g = c->cambia;
    while (!c->fin && !c->se_fue && c->cambia == g && ahora_ns() < t) { if (c->ss) vuelta(c, 20); else usleep(20000); }
}

static void *hilo_usb(void *de)
{
    Captura *c = de;
    setpriority(PRIO_PROCESS, 0, -16);                  /* que un pico de trabajo del celular no le haga perder paquetes */
    if (c->audio.fuente != SO_ANDROID) sonido_abre(c);
    uint32_t visto = c->cambia, intentos = 0;
    int fijo = -1;                                      /* en automático, el que ya dio imagen: de ahí no se mueve, aunque la consola pase un rato apagada */
    while (!c->fin && !c->se_fue) {
        int cual = c->pide;
        if (cual < 0) cual = fijo >= 0 ? fijo : uvc_mejor(&c->a, c->probado);
        if (cual < 0) {                                 /* ya se probaron todos: otra vez desde el principio */
            memset(c->probado, 0, sizeof c->probado);
            c->estado = E_SIN_IMAGEN;
            espera(c, 1500);
            if (c->cambia != visto) { visto = c->cambia; fijo = -1; }
            continue;
        }
        if (c->estado != E_SIN_IMAGEN) c->estado = E_ABRIENDO;
        ++c->cambios;
        const bool abrio = video_abre(c, cual);
        uint32_t buenos = c->arm.buenos;
        uint64_t ultimo = ahora_ns();
        bool dio = false;
        while (abrio && !c->fin && c->cambia == visto) {
            if (!vuelta(c, 100)) break;
            if (c->suelta_sonido) { c->suelta_sonido = false; sonido_cierra(c); c->audio.fuente = SO_ANDROID; }
            const uint64_t t = ahora_ns();
            if (c->arm.buenos != buenos) { buenos = c->arm.buenos; ultimo = t; dio = true; intentos = 0; c->estado = E_VIENDO; continue; }
            if (dio && t - ultimo > 2000000000u) c->estado = E_SIN_IMAGEN;
            if (t - ultimo > (dio ? 2500000000u : 4000000000u)) break;     /* nada: se vuelve a empezar */
        }
        video_cierra(c);
        if (c->fin || c->se_fue) break;
        if (c->cambia != visto) { visto = c->cambia; intentos = 0; fijo = -1; memset(c->probado, 0, sizeof c->probado); c->estado = E_ABRIENDO; continue; }
        if (dio) { if (c->pide < 0) fijo = cual; }
        else {
            if (++intentos >= 2) c->estado = E_SIN_IMAGEN;
            if (c->pide < 0 && fijo < 0) c->probado[cual] = true;
        }
        espera(c, abrio ? 150 : 400);
    }
    video_cierra(c);
    sonido_cierra(c);
    if (c->itf_control >= 0) c->u->suelta(c->u, c->itf_control);
    if (c->se_fue) c->estado = E_SE_FUE;
    return NULL;
}

/* ---------------------------------------------------------------- el hilo que pinta */

static double forma(Captura *c, const Imagen *im) { return c->como_llega && im->h ? (double)im->w / im->h : 16. / 9.; }

void cap_tamano(const Captura *c, int *w, int *h)
{
    int al = (int)c->al, an = (int)c->an;
    if (!al) { al = 720; an = 1280; }
    if (al > 1080) { an = an * 1080 / al; al = 1080; }
    if (!c->como_llega) an = (al * 16 + 8) / 9;
    *w = (an + 1) & ~1;
    *h = al & ~1;
}

static void *hilo_pinta(void *de)
{
    Captura *c = de;
    setpriority(PRIO_PROCESS, 0, -8);
    Pintor p;
    Imagen im = {0};
    const bool sirve = pi_empieza(&p);
    if (!sirve) c->estado = E_NO_SIRVE;
    void *s[2] = {NULL, NULL};
    bool a = c->llena, b = c->como_llega, d = c->negros;
    while (!c->fin) {
        const bool nuevo = arma_toma(&c->arm, 50);
        bool repinta = false;
        pthread_mutex_lock(&c->m);
        for (int i = 0; i < 2; ++i) if (c->cambia_v[i]) {
            if (s[i]) { pi_quita(&p, s[i]); s[i] = NULL; }
            if (c->quiere[i] && sirve) s[i] = pi_ventana(&p, c->quiere[i], i);
            c->fallo[i] = c->quiere[i] && !s[i];
            c->tiene[i] = c->quiere[i];
            c->cambia_v[i] = false;
            repinta |= !i;
            pthread_cond_broadcast(&c->c);
        }
        const bool foto = c->pide_foto;
        pthread_mutex_unlock(&c->m);
        if (a != c->llena || b != c->como_llega || d != c->negros) { a = c->llena; b = c->como_llega; d = c->negros; repinta = true; }
        if (sirve && nuevo && (s[0] || s[1] || foto)) {
            const Cuadro *q = &c->arm.lee;
            if (im_abre(&im, &c->a.modo[q->modo], q->d, q->n, c->a.matriz)) {
                c->an = (uint32_t)im.w;
                c->al = (uint32_t)im.h;
                pi_sube(&p, &im);
                if (s[0] && pi_pinta(&p, s[0], forma(c, &im), a, d, 0)) {
                    ++c->pintados;
                    const uint32_t us = (uint32_t)((ahora_ns() - q->fin) / 1000u);
                    c->demora = c->demora ? (c->demora * 15 + us) / 16 : us;
                }
                if (s[1] && pi_pinta(&p, s[1], forma(c, &im), false, d, q->t)) ++c->grabados;
                repinta = false;
            }
        }
        if (repinta && s[0]) pi_pinta(&p, s[0], forma(c, &im), a, d, 0);
        if (foto) {
            int w, h;
            unsigned long n = 0;
            cap_tamano(c, &w, &h);
            uint8_t *f = sirve ? pi_foto(&p, w, h, d, &n) : NULL;
            pthread_mutex_lock(&c->m);
            c->foto = f;
            c->foto_n = n;
            c->pide_foto = false;
            pthread_cond_broadcast(&c->c);
            pthread_mutex_unlock(&c->m);
        }
    }
    pthread_mutex_lock(&c->m);
    for (int i = 0; i < 2; ++i) { if (s[i]) pi_quita(&p, s[i]); c->tiene[i] = NULL; c->cambia_v[i] = false; }
    pthread_cond_broadcast(&c->c);
    pthread_mutex_unlock(&c->m);
    im_acaba(&im);
    if (p.d) pi_acaba(&p);
    return NULL;
}

/* ---------------------------------------------------------------- lo que manda la app */

Captura *cap_abre(Usb *u, const uint8_t *d, size_t n, int modo, bool con_sonido)
{
    Captura *c = calloc(1, sizeof *c);
    if (!c) { u->cierra(u); return NULL; }
    c->u = u;
    c->itf_video = c->itf_control = c->itf_sonido = -1;
    c->va = -1;
    so_empieza(&c->audio);
    pthread_mutex_init(&c->m, NULL);
    pthread_cond_init(&c->c, NULL);
    const bool sirve = uvc_lee(&c->a, d, n);
    if (!con_sonido) c->audio.fuente = SO_ANDROID;
    c->pide = modo >= 0 && (uint32_t)modo < c->a.modos ? modo : -1;
    uint32_t cabe = 4u << 20;
    for (uint32_t i = 0; i < c->a.modos; ++i) if (c->a.modo[i].w * c->a.modo[i].h * 2 > cabe) cabe = c->a.modo[i].w * c->a.modo[i].h * 2;
    if (!arma_empieza(&c->arm, cabe) || !sirve) { c->estado = E_NO_SIRVE; return c; }
    pthread_create(&c->h_pinta, NULL, hilo_pinta, c);
    pthread_create(&c->h_usb, NULL, hilo_usb, c);
    return c;
}

void cap_cierra(Captura *c)
{
    if (!c) return;
    c->fin = true;
    arma_despierta(&c->arm);
    if (c->h_usb) pthread_join(c->h_usb, NULL);
    if (c->h_pinta) pthread_join(c->h_pinta, NULL);
    arma_acaba(&c->arm);
    if (c->foto) pi_foto_suelta(c->foto);
    pthread_mutex_destroy(&c->m);
    pthread_cond_destroy(&c->c);
    c->u->cierra(c->u);
    free(c);
}

void cap_modo(Captura *c, int modo) { c->pide = modo >= 0 && (uint32_t)modo < c->a.modos ? modo : -1; ++c->cambia; }
void cap_imagen(Captura *c, bool llena, bool como_llega, bool negros) { c->llena = llena; c->como_llega = como_llega; c->negros = negros; }

static bool ventana(Captura *c, int i, void *v)
{
    if (!c->h_pinta) return false;
    pthread_mutex_lock(&c->m);
    c->quiere[i] = v;
    c->cambia_v[i] = true;
    arma_despierta(&c->arm);
    while (c->cambia_v[i] && !c->fin) pthread_cond_wait(&c->c, &c->m);
    const bool bien = !c->fallo[i];
    pthread_mutex_unlock(&c->m);
    return bien;
}

void cap_pantalla(Captura *c, void *v) { ventana(c, 0, v); }

bool cap_graba(Captura *c, void *v)
{
    if (!v) { c->audio.grabando = false; return ventana(c, 1, NULL); }
    atomic_store(&c->audio.graba.l, atomic_load(&c->audio.graba.e));
    c->oido = c->oido_t = 0;
    if (!ventana(c, 1, v)) return false;
    c->audio.grabando = true;
    return true;
}

/* La hora de cada pedazo sale de contar muestras, corregida de a poquitos con el reloj del celular: así un video de horas no se desfasa */
uint32_t cap_oye(Captura *c, int16_t *p, uint32_t n, uint64_t *t)
{
    const uint32_t hz = c->audio.hz, hay = an_hay(&c->audio.graba);
    const uint64_t real = ahora_ns() - (uint64_t)hay * 1000000000u / hz;
    n = an_saca(&c->audio.graba, p, n);
    if (!n) return 0;
    if (!c->oido_t) { c->oido_t = real; c->oido = 0; }
    const int64_t falta = (int64_t)(real - (c->oido_t + c->oido * 1000000000u / hz));
    c->oido_t += (uint64_t)(falta > 80000000 || falta < -80000000 ? falta : falta / 256);
    *t = c->oido_t + c->oido * 1000000000u / hz;
    c->oido += n;
    return n;
}

uint8_t *cap_foto(Captura *c, unsigned long *n)
{
    if (!c->h_pinta) return NULL;
    pthread_mutex_lock(&c->m);
    c->pide_foto = true;
    arma_despierta(&c->arm);
    while (c->pide_foto && !c->fin) pthread_cond_wait(&c->c, &c->m);
    uint8_t *f = c->foto;
    *n = c->foto_n;
    c->foto = NULL;
    pthread_mutex_unlock(&c->m);
    return f;
}

void cap_suelta_sonido(Captura *c) { c->suelta_sonido = true; }

void cap_estado(Captura *c, int64_t *d)
{
    d[D_ESTADO] = c->estado;
    d[D_MODO] = c->va;
    d[D_PINTADOS] = c->pintados;
    pthread_mutex_lock(&c->arm.m);
    d[D_BUENOS] = c->arm.buenos;
    d[D_ROTOS] = c->arm.rotos;
    d[D_SALTADOS] = c->arm.saltados;
    pthread_mutex_unlock(&c->arm.m);
    d[D_DEMORA] = c->demora;
    d[D_FUENTE] = c->audio.fuente;
    d[D_HZ] = c->audio.hz;
    d[D_COLCHON] = c->audio.colchon;
    d[D_VACIOS] = c->audio.vacios;
    d[D_BRINCOS] = c->audio.brincos;
    d[D_SONARON] = (int64_t)c->audio.llegaron;
    d[D_GRABADOS] = c->grabados;
    d[D_ERROR] = c->error;
    d[D_PAQUETE] = c->paquete;
    d[D_CABE] = c->cabe;
    d[D_CAMBIOS] = c->cambios;
    d[D_MURIO] = c->audio.murio;
    d[D_MALOS] = c->malos;
    d[D_AN] = c->an;
    d[D_AL] = c->al;
}
