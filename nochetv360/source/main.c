/*
 * NocheTV 360 - Fase 1
 * Pantalla de inicio en modo oscuro, navegable con el control.
 * Todavia no hay red ni video: esto prueba que la app compila, arranca
 * en la consola y que la interfaz se ve bien.
 */
#include <stdio.h>
#include <string.h>

#include <xenos/xenos.h>
#include <console/console.h>
#include <input/input.h>
#include <usb/usbmain.h>
#include <time/time.h>
#include <xenon_soc/xenon_power.h>

#include "gfx.h"
#include "theme.h"

#define VERSION "0.1.0"
#define STICK_THRESHOLD 20000

static const char *menu_items[] = {
	"Inicio", "Buscar", "Suscripciones", "Historial", "Ajustes",
};
#define MENU_COUNT (int)(sizeof(menu_items) / sizeof(menu_items[0]))

static const char *demo_titles[] = {
	"Bienvenido a NocheTV",
	"Modo oscuro activado",
	"Próximamente: búsqueda",
	"Próximamente: video 480p",
	"Hecho para la Xbox 360",
	"¿Ves esto? ¡Funciona!",
};
#define GRID_COLS 3
#define GRID_ROWS 2
#define GRID_COUNT (GRID_COLS * GRID_ROWS)

enum zone { ZONE_MENU, ZONE_GRID };

struct ui {
	enum zone zone;
	int menu_sel;
	int grid_sel;
};

/* --- Dibujo ----------------------------------------------------------- */

static void draw_logo(int x, int y, int h)
{
	/* Luna creciente sobre un cuadro violeta oscuro */
	int w = h;
	gfx_round_rect(x, y, w, h, h / 4, COL_ACCENT_DARK);
	int r = h * 3 / 10;
	gfx_circle(x + w / 2, y + h / 2, r, COL_ACCENT);
	gfx_circle(x + w / 2 + r / 2, y + h / 2 - r / 3, r * 4 / 5, COL_ACCENT_DARK);
	gfx_text(x + w + 14, y + (h - 32) / 2, "NocheTV", 2, COL_TEXT);
	gfx_text(x + w + 14 + gfx_text_width("NocheTV", 2) + 8,
		 y + (h - 32) / 2 + 14, "360", 1, COL_TEXT_DIM);
}

/* Iconitos dibujados con rectangulos, para no depender de imagenes. */
static void draw_menu_icon(int idx, int x, int y, color_t c)
{
	switch (idx) {
	case 0: /* casa */
		for (int j = 0; j < 9; j++)          /* techo */
			gfx_rect(x + 9 - j, y + j, j * 2, 1, c);
		gfx_rect(x + 2, y + 9, 14, 9, c);    /* paredes */
		gfx_rect(x + 7, y + 12, 4, 6, COL_SURFACE); /* puerta */
		break;
	case 1: /* lupa */
		gfx_round_rect_outline(x, y, 14, 14, 7, 2, c);
		gfx_rect(x + 12, y + 12, 6, 3, c);
		break;
	case 2: /* suscripciones: pila */
		gfx_round_rect(x, y + 10, 18, 8, 2, c);
		gfx_rect(x + 2, y + 5, 14, 2, c);
		gfx_rect(x + 4, y + 1, 10, 2, c);
		break;
	case 3: /* historial: reloj */
		gfx_round_rect_outline(x, y, 18, 18, 9, 2, c);
		gfx_rect(x + 8, y + 4, 2, 6, c);
		gfx_rect(x + 8, y + 8, 5, 2, c);
		break;
	case 4: /* ajustes: tres lineas */
		gfx_rect(x, y + 2, 18, 2, c);
		gfx_rect(x, y + 8, 18, 2, c);
		gfx_rect(x, y + 14, 18, 2, c);
		break;
	}
}

static void draw(const struct ui *ui)
{
	int W = gfx_width(), H = gfx_height();
	int top_h = 72;
	int side_w = W >= 1000 ? 250 : 190;
	int foot_h = 44;

	gfx_clear(COL_BG);

	/* Barra superior */
	gfx_rect(0, 0, W, top_h, COL_SURFACE);
	gfx_rect(0, top_h, W, 1, COL_DIVIDER);
	draw_logo(28, 18, 36);
	const char *ver = "v" VERSION;
	gfx_text(W - 28 - gfx_text_width(ver, 1), 28, ver, 1, COL_TEXT_FAINT);

	/* Barra lateral */
	gfx_rect(0, top_h + 1, side_w, H - top_h - 1, COL_SURFACE);
	gfx_rect(side_w, top_h + 1, 1, H - top_h - 1, COL_DIVIDER);
	for (int i = 0; i < MENU_COUNT; i++) {
		int iy = top_h + 24 + i * 52;
		int sel = (i == ui->menu_sel);
		if (sel) {
			gfx_round_rect(12, iy, side_w - 24, 44, 10, COL_SEL_BG);
			if (ui->zone == ZONE_MENU)
				gfx_rect(12, iy + 10, 4, 24, COL_ACCENT);
		}
		color_t c = sel ? COL_TEXT : COL_TEXT_DIM;
		draw_menu_icon(i, 32, iy + 13, c);
		gfx_text(66, iy + 14, menu_items[i], 1, c);
	}

	/* Contenido: titulo de la seccion */
	int cx = side_w + 36;
	int cw = W - cx - 36;
	gfx_text(cx, top_h + 26, menu_items[ui->menu_sel], 2, COL_TEXT);
	gfx_text(cx, top_h + 66, "Fase 1 · prueba de interfaz", 1, COL_TEXT_FAINT);

	/* Cuadricula de tarjetas */
	int gap = 24;
	int card_w = (cw - gap * (GRID_COLS - 1)) / GRID_COLS;
	int thumb_h = card_w * 9 / 16;
	int card_h = thumb_h + 64;
	int gy = top_h + 104;
	for (int i = 0; i < GRID_COUNT; i++) {
		int col = i % GRID_COLS, row = i / GRID_COLS;
		int x = cx + col * (card_w + gap);
		int y = gy + row * (card_h + gap);
		if (y + card_h > H - foot_h)
			break;
		int focused = (ui->zone == ZONE_GRID && i == ui->grid_sel);

		gfx_round_rect(x, y, card_w, thumb_h, 12, COL_THUMB);
		/* boton de play en el centro de la miniatura */
		gfx_round_rect(x + card_w / 2 - 26, y + thumb_h / 2 - 18, 52, 36, 9,
			       focused ? COL_ACCENT : 0x3A3A3A);
		gfx_triangle_right(x + card_w / 2 - 6, y + thumb_h / 2 - 8, 16, COL_TEXT);
		/* duracion falsa */
		gfx_round_rect(x + card_w - 58, y + thumb_h - 30, 48, 22, 5, 0x000000);
		gfx_text(x + card_w - 54, y + thumb_h - 27, "8:00", 1, COL_TEXT);

		gfx_text(x + 4, y + thumb_h + 12, demo_titles[i], 1,
			 focused ? COL_TEXT : 0xDDDDDD);
		gfx_text(x + 4, y + thumb_h + 34, "NocheTV · ahora", 1, COL_TEXT_FAINT);

		if (focused)
			gfx_round_rect_outline(x - 5, y - 5, card_w + 10, thumb_h + 10,
					       16, 3, COL_FOCUS);
	}

	/* Pie con ayuda de botones */
	gfx_rect(side_w + 1, H - foot_h, W - side_w - 1, foot_h, COL_BG);
	gfx_text(cx, H - foot_h + 14,
		 "A  Abrir    B  Volver    Cruceta  Moverse    Guía  Salir",
		 1, COL_TEXT_DIM);

	gfx_present();
}

/* --- Entrada ---------------------------------------------------------- */

enum { BTN_UP = 1, BTN_DOWN = 2, BTN_LEFT = 4, BTN_RIGHT = 8,
       BTN_A = 16, BTN_B = 32, BTN_GUIDE = 64 };

static int read_buttons(void)
{
	struct controller_data_s pad;
	memset(&pad, 0, sizeof(pad));
	get_controller_data(&pad, 0);
	int b = 0;
	if (pad.up    || pad.s1_y >  STICK_THRESHOLD) b |= BTN_UP;
	if (pad.down  || pad.s1_y < -STICK_THRESHOLD) b |= BTN_DOWN;
	if (pad.left  || pad.s1_x < -STICK_THRESHOLD) b |= BTN_LEFT;
	if (pad.right || pad.s1_x >  STICK_THRESHOLD) b |= BTN_RIGHT;
	if (pad.a)    b |= BTN_A;
	if (pad.b)    b |= BTN_B;
	if (pad.logo) b |= BTN_GUIDE;
	return b;
}

/* Devuelve 1 si hay que redibujar. */
static int handle(struct ui *ui, int pressed)
{
	if (ui->zone == ZONE_MENU) {
		if ((pressed & BTN_UP) && ui->menu_sel > 0) { ui->menu_sel--; return 1; }
		if ((pressed & BTN_DOWN) && ui->menu_sel < MENU_COUNT - 1) { ui->menu_sel++; return 1; }
		if (pressed & (BTN_RIGHT | BTN_A)) { ui->zone = ZONE_GRID; return 1; }
	} else {
		int col = ui->grid_sel % GRID_COLS, row = ui->grid_sel / GRID_COLS;
		if (pressed & BTN_LEFT) {
			if (col == 0) ui->zone = ZONE_MENU; else ui->grid_sel--;
			return 1;
		}
		if ((pressed & BTN_RIGHT) && col < GRID_COLS - 1) { ui->grid_sel++; return 1; }
		if ((pressed & BTN_UP) && row > 0) { ui->grid_sel -= GRID_COLS; return 1; }
		if ((pressed & BTN_DOWN) && row < GRID_ROWS - 1) { ui->grid_sel += GRID_COLS; return 1; }
		if (pressed & BTN_B) { ui->zone = ZONE_MENU; return 1; }
	}
	return 0;
}

int main(void)
{
	xenos_init(VIDEO_MODE_AUTO);
	console_init();            /* por si algo falla, printf sale en pantalla */
	xenon_make_it_faster(XENON_SPEED_FULL);
	usb_init();
	usb_do_poll();

	gfx_init();

	struct ui ui = { ZONE_MENU, 0, 0 };
	draw(&ui);

	int prev = 0;
	int hold = 0;
	for (;;) {
		usb_do_poll();
		int now = read_buttons();
		int pressed = now & ~prev;

		/* repeticion al mantener una direccion */
		int dirs = now & (BTN_UP | BTN_DOWN | BTN_LEFT | BTN_RIGHT);
		if (dirs && dirs == (prev & dirs)) {
			if (++hold > 25 && hold % 6 == 0)
				pressed |= dirs;
		} else {
			hold = 0;
		}
		prev = now;

		if (pressed & BTN_GUIDE)
			return 0;   /* vuelve a XeLL */

		if (pressed && handle(&ui, pressed))
			draw(&ui);

		mdelay(16);
	}
	return 0;
}
