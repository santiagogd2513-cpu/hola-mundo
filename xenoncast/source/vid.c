#include <stdlib.h>
#include <string.h>

#include "gfx.h"
#include "gfx_hw.h"
#include "vid.h"

static inline int clamp255(int v) { return v < 0 ? 0 : v > 255 ? 255 : v; }

void vid_blit_yuv420(const uint8_t *py, int ys, const uint8_t *pu, int us,
		     const uint8_t *pv, int vs, int sw, int sh,
		     int x, int y, int w, int h)
{
	static uint32_t *line;      /* una fila de la fuente ya en RGB */
	static int line_cap;
	static int *xmap;           /* columna de origen de cada columna de destino */
	static int xmap_w, xmap_sw;

	if (sw <= 0 || sh <= 0 || w <= 0 || h <= 0) return;

	/* Rectangulo destino con la proporcion del video. */
	int dw = w, dh = (int)((int64_t)w * sh / sw);
	if (dh > h) { dh = h; dw = (int)((int64_t)h * sw / sh); }
	int dx = x + (w - dw) / 2, dy = y + (h - dh) / 2;

	if (line_cap < sw) {
		free(line);
		line = malloc(sizeof(uint32_t) * sw);
		line_cap = sw;
	}
	if (xmap_w != dw || xmap_sw != sw) {
		free(xmap);
		xmap = malloc(sizeof(int) * dw);
		for (int i = 0; i < dw; i++) xmap[i] = (int)((int64_t)i * sw / dw);
		xmap_w = dw;
		xmap_sw = sw;
	}
	if (!line || !xmap) return;

	uint32_t black = gfx_hw_native(0x000000);
	int last_sy = -1;
	uint32_t *prev_row = NULL;

	for (int row = y; row < y + h; row++) {
		uint32_t *out = gfx_hw_row(row);
		if (!out) continue;
		if (row < dy || row >= dy + dh) {
			for (int i = x; i < x + w; i++) out[i] = black;
			continue;
		}
		for (int i = x; i < dx; i++) out[i] = black;
		for (int i = dx + dw; i < x + w; i++) out[i] = black;

		int sy = (int)((int64_t)(row - dy) * sh / dh);
		if (sy == last_sy && prev_row) {
			memcpy(out + dx, prev_row + dx, sizeof(uint32_t) * dw);
			continue;
		}
		/* Convertir la fila de origen una sola vez (BT.601, rango limitado). */
		const uint8_t *yl = py + sy * ys, *ul = pu + (sy / 2) * us, *vl = pv + (sy / 2) * vs;
		for (int i = 0; i < sw; i++) {
			int c = (yl[i] - 16) * 298;
			int d = ul[i >> 1] - 128, e = vl[i >> 1] - 128;
			int r = clamp255((c + 409 * e + 128) >> 8);
			int g = clamp255((c - 100 * d - 208 * e + 128) >> 8);
			int b = clamp255((c + 516 * d + 128) >> 8);
			line[i] = gfx_hw_native(((color_t)r << 16) | (g << 8) | b);
		}
		for (int i = 0; i < dw; i++) out[dx + i] = line[xmap[i]];
		last_sy = sy;
		prev_row = out;
	}
}

void vid_darken(int x, int y, int w, int h)
{
	uint32_t keep = gfx_hw_native(0x000000);   /* bits que no son color (alfa) */
	for (int row = y; row < y + h; row++) {
		uint32_t *out = gfx_hw_row(row);
		if (!out) continue;
		for (int i = x < 0 ? 0 : x; i < x + w && i < gfx_width(); i++)
			out[i] = ((out[i] >> 1) & 0x7F7F7F7F) | keep;
	}
}
