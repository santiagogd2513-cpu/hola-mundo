/* El sonido: de la capturadora al parlante con la menor espera posible, y una copia para lo que se graba. */
#pragma once
#include "uvc.h"
#include <stdatomic.h>

enum { AN_CAPACIDAD = 1 << 15 };                /* cuadros de sonido (izquierda y derecha): 0,68 s a 48000 */
typedef struct {
    int16_t d[AN_CAPACIDAD * 2];
    _Atomic uint32_t e, l;                      /* escrito y leído; dan la vuelta solos */
} Anillo;
uint32_t an_hay(Anillo *a);
void an_mete(Anillo *a, const int16_t *p, uint32_t n);          /* lo que no cabe se bota */
uint32_t an_saca(Anillo *a, int16_t *p, uint32_t n);

enum { SO_NADA, SO_DIRECTO, SO_ANDROID };

typedef struct {
    Anillo suena, graba;
    _Atomic uint32_t hz;                        /* el de la capturadora */
    _Atomic int fuente;
    _Atomic bool grabando, murio;               /* murio: se desconectó el parlante o los audífonos y hay que abrirlo otra vez */
    _Atomic uint32_t volumen;                   /* de 0 a 200 */
    _Atomic uint32_t vacios, brincos, colchon;  /* colchon: lo que se está esperando, en décimas de milisegundo */
    _Atomic uint64_t llegaron;                  /* cuadros recibidos */
    uint32_t sale_hz;
    double pos, espera, piso;                   /* solo los toca el que saca. piso: de ahí para abajo ya se vio que se corta */
    double suave;
    uint32_t sobra_min, ventana, mezcla, corre; /* lo que sobró siempre en el último medio segundo, y el brinco suave que está en marcha */
    uint64_t sacados, quieto;
    bool sonando;
    uint8_t resto[8];                           /* directo: un pedazo de muestra que quedó partido entre dos paquetes */
    uint32_t restan;
    void *salida, *entrada;
} Audio;

void so_empieza(Audio *s);
void so_paquete(Audio *s, const Sonido *f, const uint8_t *p, uint32_t n);        /* un paquete de la capturadora */
void so_de_android(Audio *s, const int16_t *p, uint32_t n);                       /* lo que trae el camino de Android */
void so_saca(Audio *s, int16_t *p, uint32_t n);                                  /* lo que pide el parlante */
int so_escoge(const Aparato *a);                                                 /* índice en sonido[], o -1 */

/* Android (sonido_android.c); en las pruebas de computador no están */
bool so_abre_salida(Audio *s);
void so_cierra_salida(Audio *s);
bool so_abre_entrada(Audio *s, int aparato);     /* si no se entiende el sonido por USB: por el camino de Android */
void so_cierra_entrada(Audio *s);
