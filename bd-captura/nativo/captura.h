/* Todo junto: el hilo que oye la capturadora, el que pinta, y lo que la pantalla de la app pregunta y manda. */
#pragma once
#include "pinta.h"
#include "sonido.h"

enum { E_ABRIENDO, E_VIENDO, E_SIN_IMAGEN, E_SE_FUE, E_NO_SIRVE };

/* lo que cuenta «cap_estado», en este orden */
enum { D_ESTADO, D_MODO, D_PINTADOS, D_BUENOS, D_ROTOS, D_SALTADOS, D_DEMORA, D_FUENTE, D_HZ, D_COLCHON, D_VACIOS, D_BRINCOS, D_SONARON, D_GRABADOS,
       D_ERROR, D_PAQUETE, D_CABE, D_CAMBIOS, D_MURIO, D_MALOS, D_AN, D_AL, D_CUANTOS };

typedef struct Captura Captura;
Captura *cap_abre(Usb *u, const uint8_t *descriptores, size_t n, int modo, bool con_sonido);      /* modo: -1 automático. Se queda con «u» */
void cap_cierra(Captura *c);
const Aparato *cap_aparato(const Captura *c);
void cap_modo(Captura *c, int modo);
void cap_imagen(Captura *c, bool llena, bool como_llega, bool negros);
void cap_pantalla(Captura *c, void *ventana);           /* espera a que el pintor suelte la anterior */
bool cap_graba(Captura *c, void *ventana);              /* a dónde va el video que se graba; NULL: parar */
void cap_tamano(const Captura *c, int *w, int *h);      /* con cuánto se graba */
uint32_t cap_oye(Captura *c, int16_t *p, uint32_t n, uint64_t *t);       /* el sonido para grabar y a qué hora sonó */
uint8_t *cap_foto(Captura *c, unsigned long *n);
Audio *cap_audio(Captura *c);
void cap_suelta_sonido(Captura *c);                     /* que lo coja Android */
void cap_estado(Captura *c, int64_t *d);
