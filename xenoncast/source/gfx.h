#ifndef XENONCAST_GFX_H
#define XENONCAST_GFX_H

#include <stdint.h>

/* Colores en formato 0xRRGGBB. */
typedef uint32_t color_t;

void gfx_init(void);
/* Margen para teles que cortan los bordes: -1 = automatico, 0..10 = %. */
void gfx_set_margin(int percent);
int  gfx_width(void);   /* area visible (ya descontado el overscan) */
int  gfx_height(void);

void gfx_clear(color_t c);
void gfx_rect(int x, int y, int w, int h, color_t c);
void gfx_round_rect(int x, int y, int w, int h, int r, color_t c);
void gfx_round_rect_outline(int x, int y, int w, int h, int r, int t, color_t c);
void gfx_circle(int cx, int cy, int r, color_t c);
/* Linea gruesa con puntas redondas (de grosor w). */
void gfx_line_round(int x0, int y0, int x1, int y1, int w, color_t c);
/* Rectangulo redondeado con degradado horizontal de c0 (izquierda) a c1 (derecha). */
void gfx_round_rect_hgrad(int x, int y, int w, int h, int r, color_t c0, color_t c1);
void gfx_triangle_right(int x, int y, int size, color_t c);
void gfx_triangle_left(int x, int y, int size, color_t c);

/* Imagen RGB (3 bytes por pixel) escalada a w x h, con esquinas redondeadas. */
void gfx_image(int x, int y, int w, int h, int radius,
               const unsigned char *rgb, int src_w, int src_h);

/* Texto UTF-8 (acentos, ñ, ¿, ¡). scale = 1 -> 8x16 px por letra. */
void gfx_text(int x, int y, const char *utf8, int scale, color_t c);
int  gfx_text_width(const char *utf8, int scale);
/* Texto que se corta con "..." si no cabe en max_w. */
void gfx_text_fit(int x, int y, const char *utf8, int scale, color_t c, int max_w);
/* Texto en varias lineas (corta por palabras). Devuelve lineas usadas. */
int  gfx_text_wrap(int x, int y, const char *utf8, int scale, color_t c,
                   int max_w, int max_lines, int line_h);

/* Manda lo dibujado a la pantalla (vacia la cache del CPU). */
void gfx_present(void);

#endif
