/*
 * Formas, imagenes y texto. Todo pasa por gfx_hw_put(), asi que este
 * archivo se compila igual para la consola y para la vista previa en PC.
 */
#include <stdint.h>
#include <string.h>

#include "gfx.h"
#include "gfx_hw.h"

/* La fuente 8x16 (CP437) ya viene dentro de libxenon (driver de consola). */
extern const unsigned char fontdata_8x16[];

#define pset gfx_hw_put

void gfx_rect(int x, int y, int w, int h, color_t c)
{
	uint32_t v = gfx_hw_native(c);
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
	if (px < x + r)            cx = x + r;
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
	uint32_t v = gfx_hw_native(c);
	for (int j = y; j < y + h; j++)
		for (int i = x; i < x + w; i++)
			if (inside_round(i, j, x, y, w, h, r))
				pset(i, j, v);
}

void gfx_round_rect_outline(int x, int y, int w, int h, int r, int t, color_t c)
{
	uint32_t v = gfx_hw_native(c);
	int ir = r - t > 0 ? r - t : 0;
	for (int j = y; j < y + h; j++)
		for (int i = x; i < x + w; i++)
			if (inside_round(i, j, x, y, w, h, r) &&
			    !inside_round(i, j, x + t, y + t, w - 2 * t, h - 2 * t, ir))
				pset(i, j, v);
}

void gfx_circle(int cx, int cy, int r, color_t c)
{
	uint32_t v = gfx_hw_native(c);
	for (int j = -r; j <= r; j++)
		for (int i = -r; i <= r; i++)
			if (i * i + j * j <= r * r)
				pset(cx + i, cy + j, v);
}

void gfx_triangle_right(int x, int y, int size, color_t c)
{
	uint32_t v = gfx_hw_native(c);
	int half = size / 2;
	for (int j = 0; j < size; j++) {
		int dist = j < half ? j : size - 1 - j;
		int len = (dist * size * 7 / 8) / (half ? half : 1);
		for (int i = 0; i < len; i++)
			pset(x + i, y + j, v);
	}
}

void gfx_image(int x, int y, int w, int h, int radius,
	       const unsigned char *rgb, int sw, int sh)
{
	for (int j = 0; j < h; j++) {
		int sy = j * sh / h;
		const unsigned char *row = rgb + sy * sw * 3;
		for (int i = 0; i < w; i++) {
			if (radius && !inside_round(x + i, y + j, x, y, w, h, radius))
				continue;
			const unsigned char *p = row + (i * sw / w) * 3;
			pset(x + i, y + j, gfx_hw_native(((color_t)p[0] << 16) | (p[1] << 8) | p[2]));
		}
	}
}

/* --- Texto --------------------------------------------------------- */

/* UTF-8 -> CP437. 0 = no se dibuja (emojis y simbolos raros). */
static unsigned char cp437(uint32_t u)
{
	if (u >= 0x20 && u < 0x7F) return (unsigned char)u;
	switch (u) {
	case 0xE1: return 0xA0; case 0xE9: return 0x82; case 0xED: return 0xA1;
	case 0xF3: return 0xA2; case 0xFA: return 0xA3; case 0xF1: return 0xA4;
	case 0xD1: return 0xA5; case 0xBF: return 0xA8; case 0xA1: return 0xAD;
	case 0xFC: return 0x81; case 0xDC: return 0x9A; case 0xC9: return 0x90;
	case 0xE0: return 0x85; case 0xE8: return 0x8A; case 0xEC: return 0x8D;
	case 0xF2: return 0x95; case 0xF9: return 0x97; case 0xE2: return 0x83;
	case 0xEA: return 0x88; case 0xEE: return 0x8C; case 0xF4: return 0x93;
	case 0xFB: return 0x96; case 0xE4: return 0x84; case 0xEB: return 0x89;
	case 0xEF: return 0x8B; case 0xF6: return 0x94; case 0xE7: return 0x87;
	case 0xC7: return 0x80; case 0xC4: return 0x8E; case 0xD6: return 0x99;
	case 0xE5: return 0x86; case 0xC5: return 0x8F; case 0xE6: return 0x91;
	case 0xAA: return 0xA6; case 0xBA: return 0xA7; case 0xB0: return 0xF8;
	case 0xAB: return 0xAE; case 0xBB: return 0xAF; case 0xB7: return 0xFA;
	case 0xA3: return 0x9C; case 0xA5: return 0x9D; case 0xB1: return 0xF1;
	/* mayusculas acentuadas que CP437 no tiene: sin tilde */
	case 0xC1: case 0xC0: case 0xC2: return 'A';
	case 0xC8: case 0xCA: return 'E';
	case 0xCD: case 0xCC: case 0xCE: return 'I';
	case 0xD3: case 0xD2: case 0xD4: return 'O';
	case 0xDA: case 0xD9: case 0xDB: return 'U';
	case 0xE3: return 'a'; case 0xF5: return 'o'; case 0xC3: return 'A'; case 0xD5: return 'O';
	case 0x2022: return 0x07;                       /* • */
	case 0x2013: case 0x2014: return '-';           /* – — */
	case 0x2018: case 0x2019: return '\'';
	case 0x201C: case 0x201D: return '"';
	case 0x2026: return 0;                           /* … se expande aparte */
	case 0xA0: case 0x2009: case 0x202F: return ' ';
	case 0x20AC: return 'E';                        /* € */
	default: return 0;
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
	if ((p[0] & 0xF8) == 0xF0 && p[1] && p[2] && p[3]) {
		*out = ((p[0] & 0x07) << 18) | ((p[1] & 0x3F) << 12) |
		       ((p[2] & 0x3F) << 6) | (p[3] & 0x3F);
		return s + 4;
	}
	*out = 0;
	return s + 1;
}

/* Convierte a una cadena de glifos CP437 (sin emojis). */
static int to_glyphs(const char *s, unsigned char *out, int max)
{
	int n = 0;
	uint32_t u;
	while (*s && n < max) {
		s = utf8_next(s, &u);
		if (u == 0x2026) {   /* … */
			for (int k = 0; k < 3 && n < max; k++) out[n++] = '.';
			continue;
		}
		unsigned char g = cp437(u);
		if (!g) continue;
		if (g == ' ' && n == 0) continue;
		out[n++] = g;
	}
	while (n > 0 && out[n - 1] == ' ') n--;
	return n;
}

static void draw_glyphs(int x, int y, const unsigned char *g, int n, int scale, color_t c)
{
	uint32_t v = gfx_hw_native(c);
	for (int k = 0; k < n; k++) {
		const unsigned char *bm = &fontdata_8x16[g[k] * 16];
		for (int ly = 0; ly < 16; ly++) {
			unsigned char row = bm[ly];
			if (!row) continue;
			for (int lx = 0; lx < 8; lx++)
				if ((row >> (7 - lx)) & 1)
					for (int sy = 0; sy < scale; sy++)
						for (int sx = 0; sx < scale; sx++)
							pset(x + lx * scale + sx, y + ly * scale + sy, v);
		}
		x += 8 * scale;
	}
}

#define MAX_GLYPHS 512

int gfx_text_width(const char *s, int scale)
{
	unsigned char g[MAX_GLYPHS];
	return to_glyphs(s, g, MAX_GLYPHS) * 8 * scale;
}

void gfx_text(int x, int y, const char *s, int scale, color_t c)
{
	unsigned char g[MAX_GLYPHS];
	int n = to_glyphs(s, g, MAX_GLYPHS);
	draw_glyphs(x, y, g, n, scale, c);
}

void gfx_text_fit(int x, int y, const char *s, int scale, color_t c, int max_w)
{
	unsigned char g[MAX_GLYPHS];
	int n = to_glyphs(s, g, MAX_GLYPHS);
	int fit = max_w / (8 * scale);
	if (n > fit && fit > 3) {
		n = fit - 3;
		while (n > 0 && g[n - 1] == ' ') n--;
		g[n++] = '.'; g[n++] = '.'; g[n++] = '.';
	}
	draw_glyphs(x, y, g, n, scale, c);
}

int gfx_text_wrap(int x, int y, const char *s, int scale, color_t c,
		  int max_w, int max_lines, int line_h)
{
	unsigned char g[MAX_GLYPHS];
	int n = to_glyphs(s, g, MAX_GLYPHS);
	int per_line = max_w / (8 * scale);
	int pos = 0, line = 0;
	if (per_line < 4) return 0;
	while (pos < n && line < max_lines) {
		int remain = n - pos;
		int take = remain;
		int last = (line == max_lines - 1);
		if (remain > per_line) {
			take = per_line;
			/* cortar en el ultimo espacio */
			for (int k = per_line; k > per_line / 2; k--)
				if (g[pos + k] == ' ') { take = k; break; }
		}
		unsigned char tmp[MAX_GLYPHS];
		memcpy(tmp, g + pos, take);
		int tn = take;
		if (last && pos + take < n) {   /* ultima linea y sobra texto */
			tn = per_line - 3 < take ? per_line - 3 : take;
			while (tn > 0 && tmp[tn - 1] == ' ') tn--;
			tmp[tn++] = '.'; tmp[tn++] = '.'; tmp[tn++] = '.';
		}
		draw_glyphs(x, y + line * line_h, tmp, tn, scale, c);
		pos += take;
		while (pos < n && g[pos] == ' ') pos++;
		line++;
	}
	return line;
}
