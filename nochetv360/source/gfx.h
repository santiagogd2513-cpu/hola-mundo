#ifndef NOCHETV_GFX_H
#define NOCHETV_GFX_H

#include <stdint.h>

/* Colores en formato 0xRRGGBB. */
typedef uint32_t color_t;

void gfx_init(void);
int  gfx_width(void);   /* area visible (ya descontado el overscan) */
int  gfx_height(void);

void gfx_clear(color_t c);
void gfx_rect(int x, int y, int w, int h, color_t c);
void gfx_round_rect(int x, int y, int w, int h, int r, color_t c);
void gfx_round_rect_outline(int x, int y, int w, int h, int r, int t, color_t c);
void gfx_circle(int cx, int cy, int r, color_t c);
void gfx_triangle_right(int x, int y, int size, color_t c);

/* Texto UTF-8 (acentos, ñ, ¿, ¡). scale = 1 -> 8x16 px por letra. */
void gfx_text(int x, int y, const char *utf8, int scale, color_t c);
int  gfx_text_width(const char *utf8, int scale);

/* Manda lo dibujado a la pantalla (vacia la cache del CPU). */
void gfx_present(void);

#endif
