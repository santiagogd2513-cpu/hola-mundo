/*
 * Formas, imagenes y texto. Todo pasa por gfx_hw_put(), asi que este
 * archivo se compila igual para la consola y para la vista previa en PC.
 */
#include <stdint.h>
#include <string.h>

#include "gfx.h"
#include "gfx_hw.h"

/* Fuente X11 misc-fixed 8x13 (dominio publico) en celdas de 8x16: font.h */
#include "font.h"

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

void gfx_line_round(int x0, int y0, int x1, int y1, int w, color_t c)
{
	int dx = x1 - x0, dy = y1 - y0;
	int steps = (dx < 0 ? -dx : dx) > (dy < 0 ? -dy : dy) ? (dx < 0 ? -dx : dx) : (dy < 0 ? -dy : dy);
	int r = w / 2 > 0 ? w / 2 : 1;
	for (int i = 0; i <= steps; i++) {
		int x = steps ? x0 + dx * i / steps : x0, y = steps ? y0 + dy * i / steps : y0;
		gfx_circle(x, y, r, c);
	}
}

void gfx_round_rect_hgrad(int x, int y, int w, int h, int r, color_t c0, color_t c1)
{
	if (w <= 0) return;
	int r0 = (c0 >> 16) & 255, g0 = (c0 >> 8) & 255, b0 = c0 & 255;
	int r1 = (c1 >> 16) & 255, g1 = (c1 >> 8) & 255, b1 = c1 & 255;
	for (int i = x; i < x + w; i++) {
		int t = w > 1 ? (i - x) * 256 / (w - 1) : 0;
		color_t c = ((color_t)(r0 + (r1 - r0) * t / 256) << 16) |
			    ((g0 + (g1 - g0) * t / 256) << 8) | (b0 + (b1 - b0) * t / 256);
		uint32_t v = gfx_hw_native(c);
		for (int j = y; j < y + h; j++)
			if (inside_round(i, j, x, y, w, h, r))
				pset(i, j, v);
	}
}

void gfx_triangle_left(int x, int y, int size, color_t c)
{
	uint32_t v = gfx_hw_native(c);
	int half = size / 2;
	for (int j = 0; j < size; j++) {
		int dist = j < half ? j : size - 1 - j;
		int len = (dist * size * 7 / 8) / (half ? half : 1);
		for (int i = 0; i < len; i++)
			pset(x + size * 7 / 8 - 1 - i, y + j, v);
	}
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

typedef uint16_t glyph_t;   /* indice en font_rows */
#define NO_GLYPH 0xFFFF

static glyph_t glyph_of(uint32_t u)
{
	if (u > 0xFFFF) return NO_GLYPH;   /* emojis y demas: no se dibujan */
	int lo = 0, hi = FONT_GLYPHS - 1;
	while (lo <= hi) {
		int mid = (lo + hi) / 2;
		if (font_points[mid] == u) return (glyph_t)mid;
		if (font_points[mid] < u) lo = mid + 1; else hi = mid - 1;
	}
	return NO_GLYPH;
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

#define MAX_GLYPHS 512

/* Convierte UTF-8 a letras de la fuente (lo que no exista, como emojis, se salta). */
static int to_glyphs(const char *s, glyph_t *out, int max)
{
	glyph_t space = glyph_of(' ');
	int n = 0;
	uint32_t u;
	while (*s && n < max) {
		s = utf8_next(s, &u);
		if (u == 0xA0 || u == 0x2009 || u == 0x202F) u = ' ';   /* espacios raros */
		glyph_t g = glyph_of(u);
		if (g == NO_GLYPH) continue;
		if (g == space && n == 0) continue;
		out[n++] = g;
	}
	while (n > 0 && out[n - 1] == space) n--;
	return n;
}

static void draw_glyphs(int x, int y, const glyph_t *g, int n, int scale, color_t c)
{
	uint32_t v = gfx_hw_native(c);
	for (int k = 0; k < n; k++) {
		const uint8_t *bm = font_rows[g[k]];
		for (int ly = 0; ly < 16; ly++) {
			uint8_t row = bm[ly];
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

static int add_dots(glyph_t *g, int n)
{
	glyph_t dot = glyph_of('.');
	g[n++] = dot; g[n++] = dot; g[n++] = dot;
	return n;
}

int gfx_text_width(const char *s, int scale)
{
	glyph_t g[MAX_GLYPHS];
	return to_glyphs(s, g, MAX_GLYPHS) * 8 * scale;
}

void gfx_text(int x, int y, const char *s, int scale, color_t c)
{
	glyph_t g[MAX_GLYPHS];
	int n = to_glyphs(s, g, MAX_GLYPHS);
	draw_glyphs(x, y, g, n, scale, c);
}

void gfx_text_fit(int x, int y, const char *s, int scale, color_t c, int max_w)
{
	glyph_t g[MAX_GLYPHS + 3];
	glyph_t space = glyph_of(' ');
	int n = to_glyphs(s, g, MAX_GLYPHS);
	int fit = max_w / (8 * scale);
	if (n > fit && fit > 3) {
		n = fit - 3;
		while (n > 0 && g[n - 1] == space) n--;
		n = add_dots(g, n);
	}
	draw_glyphs(x, y, g, n, scale, c);
}

int gfx_text_wrap(int x, int y, const char *s, int scale, color_t c,
		  int max_w, int max_lines, int line_h)
{
	glyph_t g[MAX_GLYPHS];
	glyph_t space = glyph_of(' ');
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
				if (g[pos + k] == space) { take = k; break; }
		}
		glyph_t tmp[MAX_GLYPHS + 3];
		memcpy(tmp, g + pos, take * sizeof(glyph_t));
		int tn = take;
		if (last && pos + take < n) {   /* ultima linea y sobra texto */
			tn = per_line - 3 < take ? per_line - 3 : take;
			while (tn > 0 && tmp[tn - 1] == space) tn--;
			tn = add_dots(tmp, tn);
		}
		draw_glyphs(x, y + line * line_h, tmp, tn, scale, c);
		pos += take;
		while (pos < n && g[pos] == space) pos++;
		line++;
	}
	return line;
}
