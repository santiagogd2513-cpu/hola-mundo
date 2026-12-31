/* Lo que la capturadora dice que sabe hacer (sus descriptores) y cómo se arma cada cuadro con los pedacitos que van llegando. */
#pragma once
#include "usb.h"
#include <pthread.h>
#include <stddef.h>

enum { F_MJPEG, F_YUY2, F_UYVY, F_NV12, F_RARO };
enum { MODOS = 256, ALTERNAS = 32, SONIDOS = 16 };

typedef struct {
    uint32_t w, h, cada;            /* cada: centésimas de microsegundo entre cuadros (333333 = 30 por segundo) */
    uint32_t tope;                  /* bytes de un cuadro, según ella */
    uint8_t formato, indice, cuadro, interfaz;
} Modo;

typedef struct { uint32_t cabe; uint8_t interfaz, cual, punto, tipo; } Alterna;

typedef struct {
    uint32_t hz;
    uint16_t cabe;
    uint8_t interfaz, cual, punto, canales, bytes, cambia_hz;
    bool sirve;
} Sonido;

typedef struct {
    uint16_t marca, modelo, version;
    int control;                    /* la interfaz de control del video, o -1 */
    Modo modo[MODOS];
    Alterna alterna[ALTERNAS];
    Sonido sonido[SONIDOS];
    uint32_t modos, alternas, sonidos, raros;
    uint8_t matriz;                 /* color, según ella: 1 = 709, 4 = 601, 0 = no dice */
    bool hay_sonido;                /* tiene sonido, aunque no lo entendamos */
} Aparato;

bool uvc_lee(Aparato *a, const uint8_t *d, size_t n);
const char *uvc_formato(uint8_t f);
uint32_t uvc_fps(const Modo *m);                        /* redondeado */
int uvc_mejor(const Aparato *a, const bool *no);        /* el modo para empezar, sin contar los marcados en «no» (puede ser NULL); -1: ninguno */
int uvc_pacta(Usb *u, const Aparato *a, const Modo *m, uint32_t *paquete, uint32_t *cuadro);     /* 0, o -errno */
int uvc_alterna(const Aparato *a, const Modo *m, uint32_t paquete);      /* índice en alterna[], o -1 */
int uvc_menos(const Aparato *a, int cual);              /* la siguiente más chica de esa interfaz, o -1 */

/* --- los cuadros. Nunca hacen fila: solo se guarda el último completo. */
typedef struct { uint8_t *d; uint32_t n; int modo; uint64_t t, fin; } Cuadro;     /* t: cuándo llegó su primer pedazo; fin: el último */
typedef struct {
    pthread_mutex_t m;
    pthread_cond_t c;
    Cuadro va, listo, lee;          /* el que se está armando, el último completo y el que se está pintando */
    uint32_t cabe, exacto;          /* exacto: los que no son MJPEG tienen que medir justo eso */
    bool nuevo, fin;
    /* cómo va el que se está armando */
    int fid, modo;
    bool roto, sobra, cierra;       /* cierra: (bultos) este envío es el último de su cuadro */
    uint32_t resta;                 /* bultos: lo que falta de este envío */
    uint32_t cabecera_mala;
    /* cuentas */
    uint32_t buenos, rotos, saltados;
    uint64_t bytes;
} Armador;

bool arma_empieza(Armador *a, uint32_t cabe);
void arma_modo(Armador *a, int modo, uint32_t exacto);   /* desde el hilo del USB: lo que venga ahora es de otro modo */
void arma_acaba(Armador *a);
void arma_envio(Armador *a, const uint8_t *p, uint32_t n, bool falla, uint64_t t);       /* un envío completo, con su cabecera */
void arma_bulto(Armador *a, const uint8_t *p, uint32_t n, uint32_t pedido, uint32_t envio, bool falla, uint64_t t);
bool arma_toma(Armador *a, int ms);                     /* true: en a->lee quedó uno nuevo */
void arma_despierta(Armador *a);
uint64_t ahora_ns(void);
