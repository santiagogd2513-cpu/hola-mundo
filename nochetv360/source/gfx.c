/*
 * Dibujo directo sobre el framebuffer que deja xenos_init().
 * El framebuffer de Xenos esta "teselado" en bloques de 32x32; la formula
 * de direccion es la misma que usa libxenon en drivers/console/console.c.
 */
#include <stdint.h>
#include <string.h>
#include <ppc/cache.h>
#include <xenos/xenos.h>

/* La fuente 8x16 ya viene dentro de libxenon (driver de consola). */
extern const unsigned char fontdata_8x16[];

#include "gfx.h"

struct ati_info {
	uint32_t unknown1[4];
	uint32_t base;
	uint32_t unknown2[8];
	uint32_t width;
	uint32_t height;
} __attribute__((__packed__));

static uint32_t *fb;
static int fb_pitch;          /* ancho redondeado a 32 */
static int fb_size;           /* en pixeles */
static int off_x, off_y;      /* margen por overscan */
static int vis_w, vis_h;

static inline uint32_t to_native(color_t c)
{
	/* El framebuffer guarda BGRA en big endian: B<<24 | G<<16 | R<<8 */
	uint32_t r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
	return (b << 24) | (g << 16) | (r << 8);
}

static inline void pset_raw(int x, int y, uint32_t v)
{
	int idx = (((y >> 5) * 32 * fb_pitch + ((x >> 5) << 10)
		+ (x & 3) + ((y & 1) << 2) + (((x & 31) >> 2) << 3)
		+ (((y & 31) >> 1) << 6)) ^ ((y & 8) << 2));
	fb[idx] = v;
}

static inline void pset(int x, int y, uint32_t v)
{
	if (x < 0 || y < 0 || x >= vis_w || y >= vis_h)
		return;
	pset_raw(x + off_x, y + off_y, v);
}

void gfx_init(void)
{
	struct ati_info *ai = (struct ati_info *)0xec806100ULL;
	fb = (uint32_t *)(long)(ai->base | 0x80000000);
	fb_pitch = ((ai->width + 31) >> 5) << 5;
	fb_size = fb_pitch * (((ai->height + 31) >> 5) << 5);

	off_x = off_y = 0;
	if (xenos_is_overscan()) {
		off_x = ai->width / 28;
		off_y = ai->height / 28;
	}
	vis_w = ai->width - off_x * 2;
	vis_h = ai->height - off_y * 2;
}

int gfx_width(void)  { return vis_w; }
int gfx_height(void) { return vis_h; }

void gfx_clear(color_t c)
{
	/* Pintamos todo el buffer, incluido el margen de overscan. */
	uint32_t v = to_native(c);
	for (int i = 0; i < fb_size; i++)
		fb[i] = v;
}

void gfx_rect(int x, int y, int w, int h, color_t c)
{
	uint32_t v = to_native(c);
	for (int j = y; j < y + h; j++)
		for (int i = x; i < x + w; i++)
			pset(i, j, v);
}

/* ¿El punto (px,py) cae dentro del rectangulo redondeado? */
static int inside_round(int px, int py, int x, int y, int w, int h, int r)
{
	int cx, cy;
	if (px < x || py < y || px >= x + w || py >= y + h)
		return 0;
	if (px < x + r)          cx = x + r;
	else if (px >= x + w - r)  cx = x + w - r - 1;
	else return 1;
	if (py < y + r)            cy = y + r;
	else if (py >= y + h - r)  cy = y + h - r - 1;
	else return 1;
	int dx = px - cx, dy = py - cy;
	return dx * dx + dy * dy <= r * r;
}

void gfx_round_rect(int x, int y, int w, int h, int r, color_t c)
{
	uint32_t v = to_native(c);
	for (int j = y; j < y + h; j++)
		for (int i = x; i < x + w; i++)
			if (inside_round(i, j, x, y, w, h, r))
				pset(i, j, v);
}

void gfx_round_rect_outline(int x, int y, int w, int h, int r, int t, color_t c)
{
	uint32_t v = to_native(c);
	int ir = r - t > 0 ? r - t : 0;
	for (int j = y; j < y + h; j++)
		for (int i = x; i < x + w; i++)
			if (inside_round(i, j, x, y, w, h, r) &&
			    !inside_round(i, j, x + t, y + t, w - 2 * t, h - 2 * t, ir))
				pset(i, j, v);
}

void gfx_circle(int cx, int cy, int r, color_t c)
{
	uint32_t v = to_native(c);
	for (int j = -r; j <= r; j++)
		for (int i = -r; i <= r; i++)
			if (i * i + j * j <= r * r)
				pset(cx + i, cy + j, v);
}

void gfx_triangle_right(int x, int y, int size, color_t c)
{
	uint32_t v = to_native(c);
	for (int j = 0; j < size; j++) {
		int half = size / 2;
		int dist = j < half ? j : size - 1 - j;
		int len = (dist * size * 7 / 8) / (half ? half : 1);
		for (int i = 0; i < len; i++)
			pset(x + i, y + j, v);
	}
}

/* --- Texto --------------------------------------------------------- */

/* La fuente de libxenon es la clasica CP437: mapeamos lo que usa el
 * espanol. Lo que no conozcamos sale como '?'. */
static unsigned char cp437(uint32_t u)
{
	if (u < 0x80) return (unsigned char)u;
	switch (u) {
	case 0xE1: return 0xA0; /* á */
	case 0xE9: return 0x82; /* é */
	case 0xED: return 0xA1; /* í */
	case 0xF3: return 0xA2; /* ó */
	case 0xFA: return 0xA3; /* ú */
	case 0xF1: return 0xA4; /* ñ */
	case 0xD1: return 0xA5; /* Ñ */
	case 0xBF: return 0xA8; /* ¿ */
	case 0xA1: return 0xAD; /* ¡ */
	case 0xFC: return 0x81; /* ü */
	case 0xC9: return 0x90; /* É */
	case 0xB7: return 0xFA; /* · */
	case 0x2022: return 0x07; /* • */
	default: return '?';
	}
}

static const char *utf8_next(const char *s, uint32_t *out)
{
	const unsigned char *p = (const unsigned char *)s;
	if (p[0] < 0x80) { *out = p[0]; return s + 1; }
	if ((p[0] & 0xE0) == 0xC0 && p[1]) {
		*out = ((p[0] & 0x1F) << 6) | (p[1] & 0x3F); return s + 2;
	}
	if ((p[0] & 0xF0) == 0xE0 && p[1] && p[2]) {
		*out = ((p[0] & 0x0F) << 12) | ((p[1] & 0x3F) << 6) | (p[2] & 0x3F);
		return s + 3;
	}
	*out = '?';
	return s + 1;
}

int gfx_text_width(const char *s, int scale)
{
	int n = 0;
	uint32_t u;
	while (*s) { s = utf8_next(s, &u); n++; }
	return n * 8 * scale;
}

void gfx_text(int x, int y, const char *s, int scale, color_t c)
{
	uint32_t v = to_native(c);
	uint32_t u;
	while (*s) {
		s = utf8_next(s, &u);
		unsigned char ch = cp437(u);
		for (int ly = 0; ly < 16; ly++) {
			unsigned char row = fontdata_8x16[ch * 16 + ly];
			for (int lx = 0; lx < 8; lx++)
				if ((row >> (7 - lx)) & 1)
					for (int sy = 0; sy < scale; sy++)
						for (int sx = 0; sx < scale; sx++)
							pset(x + lx * scale + sx, y + ly * scale + sy, v);
		}
		x += 8 * scale;
	}
}

void gfx_present(void)
{
	memdcbst(fb, fb_size * 4);
}
