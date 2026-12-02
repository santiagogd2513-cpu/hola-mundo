/*
 * Framebuffer de Xenos. Esta "teselado" en bloques de 32x32; la formula
 * de direccion es la misma que usa libxenon en drivers/console/console.c.
 */
#include <stdint.h>
#include <ppc/cache.h>
#include <xenos/xenos.h>

#include "gfx.h"
#include "gfx_hw.h"

struct ati_info {
	uint32_t unknown1[4];
	uint32_t base;
	uint32_t unknown2[8];
	uint32_t width;
	uint32_t height;
} __attribute__((__packed__));

static uint32_t *fb;
static int fb_pitch, fb_size;     /* ancho redondeado a 32; tamaño en pixeles */
static int full_w, full_h;
static int off_x, off_y, vis_w, vis_h;

static void apply_margin(int percent)
{
	if (percent < 0)   /* automatico: lo que diga libxenon */
		percent = xenos_is_overscan() ? 4 : 0;
	off_x = full_w * percent / 100;
	off_y = full_h * percent / 100;
	vis_w = full_w - off_x * 2;
	vis_h = full_h - off_y * 2;
}

void gfx_init(void)
{
	struct ati_info *ai = (struct ati_info *)0xec806100ULL;
	fb = (uint32_t *)(long)(ai->base | 0x80000000);
	full_w = ai->width;
	full_h = ai->height;
	fb_pitch = ((full_w + 31) >> 5) << 5;
	fb_size = fb_pitch * (((full_h + 31) >> 5) << 5);
	apply_margin(-1);
}

void gfx_set_margin(int percent) { apply_margin(percent); }
int gfx_width(void)  { return vis_w; }
int gfx_height(void) { return vis_h; }

uint32_t gfx_hw_native(color_t c)
{
	/* BGRA en big endian: B<<24 | G<<16 | R<<8 */
	uint32_t r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
	return (b << 24) | (g << 16) | (r << 8);
}

void gfx_hw_put(int x, int y, uint32_t v)
{
	if (x < 0 || y < 0 || x >= vis_w || y >= vis_h)
		return;
	x += off_x;
	y += off_y;
	int idx = (((y >> 5) * 32 * fb_pitch + ((x >> 5) << 10)
		+ (x & 3) + ((y & 1) << 2) + (((x & 31) >> 2) << 3)
		+ (((y & 31) >> 1) << 6)) ^ ((y & 8) << 2));
	fb[idx] = v;
}

void gfx_clear(color_t c)
{
	uint32_t v = gfx_hw_native(c);
	for (int i = 0; i < fb_size; i++)
		fb[i] = v;
}

void gfx_present(void)
{
	memdcbst(fb, fb_size * 4);
}
