/* Capturas de pantalla a BMP, igual en la consola y en Linux. */
#ifndef FTP_CAPTURE_H
#define FTP_CAPTURE_H

#include "platform.h"

typedef struct {
    const uint8_t *pixels;           /* la imagen que se ve, 4 bytes por punto */
    uint32_t width, height, pitch;   /* pitch: puntos por fila en memoria */
    bool tiled;                      /* en las baldosas de 32x32 de la GPU */
    uint8_t blue, green, red;        /* en qué byte de cada punto va cada color */
    uint32_t address;                /* la imagen que se está leyendo */
    uint32_t (*shown)(void);         /* cuál imagen muestra la tele ahora; 0 si la plataforma no sabe */
    void (*release)(void);           /* V1.8: suelta el juego congelado en cuanto la imagen ya está copiada; 0 si no */
} Screen;

/* Índice de un punto dentro de las baldosas de 32x32 de la GPU (el de libxenon, probado en la consola por xsdk). */
uint32_t tiled_index(uint32_t x, uint32_t y, uint32_t width);
uint64_t capture_bytes(uint32_t width, uint32_t height);
/* El primer nombre libre: Capturas/captura-NNNN.bmp (o .jpg si [jpeg]) de la primera unidad escribible. Mira el disco,
   que puede tardar: se llama antes de congelar el juego. */
bool capture_name(char *path, unsigned capacity, bool jpeg);
/* Guarda la pantalla en [path]. unsure: cuántas franjas de 32 filas no se pudieron leer mientras esa imagen estaba en
   la tele (0: limpia). */
bool capture_save(const Screen *screen, bool jpeg, const char *path, uint32_t *unsure);
/* V1.5: lo que pesó el último JPG (0 si aún no hay); el listado lo muestra como tamaño de «captura.jpg». */
extern uint32_t capture_jpeg_bytes;
/* De la última captura: cuánto tardó la copia entera de un tirón y cuántas veces se intentó (para el log). */
extern uint32_t capture_copy_ms, capture_copy_tries;
/* false: siempre por franjas (las pruebas lo usan para probar ese camino). */
extern bool capture_whole;

#endif
