/* Todo lo que se dibuja. No toca red ni control: solo lee el estado. */
#include <math.h>
#include <stdio.h>
#include <string.h>

#include "gfx.h"
#include "theme.h"
#include "config.h"
#include "app.h"
#include "vid.h"
#include "history.h"
#include "watched.h"
#include "subs.h"
#include "remote.h"
#include "net.h"
#include <qrcodegen.h>

#define TOP_H   72
#define FOOT_H  44
#define GAP     24

static const char *const menu_items[SEC_COUNT] = {
	"Inicio", "Buscar", "Música", "Suscripciones", "Historial", "Ajustes",
};

/* Con los videos en foco el menu se encoge a una franja de iconos (rail),
 * para que quepan 4 videos por fila. */
#define RAIL_W 84
static int rail;
static int side_w(void) { return rail ? RAIL_W : gfx_width() >= 1000 ? 250 : 190; }
static int use_rail(const app_t *a)
{
	if (a->diag_open || a->remote_open) return 0;
	if (a->chan_open) return 1;
	return a->zone == ZONE_CONTENT && a->section != SEC_SETTINGS;
}
static int content_x(void) { return side_w() + 36; }
static int content_w(void) { return gfx_width() - content_x() - 36; }

/* En Suscripciones la cuadricula se corre a la derecha para dejar sitio a
 * la lista de canales. */
static int grid_inset;
static int subs_list_w(void) { return gfx_width() >= 1000 ? 280 : 220; }
static int subs_layout(const app_t *a)
{
	return a->section == SEC_SUBS && !a->chan_open && !a->kb_open && !a->diag_open &&
	       !a->remote_open && subs_count() > 0;
}
static void layout(const app_t *a)
{
	rail = use_rail(a);
	grid_inset = subs_layout(a) ? subs_list_w() + GAP : 0;
}
static int grid_x(void) { return content_x() + grid_inset; }
static int grid_w(void) { return content_w() - grid_inset; }

/* --- Piezas comunes -------------------------------------------------- */

/* Logo de XenonCast: una "X" con un nucleo en el centro (Xenon es el
 * procesador de la Xbox 360), sobre un cuadro violeta oscuro. */
static void draw_logo_icon(int x, int y, int h)
{
	gfx_round_rect(x, y, h, h, h / 4, COL_ACCENT_DARK);
	int c = h / 2, m = h * 25 / 100, w = h * 13 / 100, g = w * 6 / 10;
	if (w < 3) w = 3;
	gfx_line_round(x + m, y + m, x + c - g, y + c - g, w, COL_ACCENT);
	gfx_line_round(x + h - m, y + h - m, x + c + g, y + c + g, w, COL_ACCENT);
	gfx_line_round(x + h - m, y + m, x + c + g, y + c - g, w, COL_ACCENT);
	gfx_line_round(x + m, y + h - m, x + c - g, y + c + g, w, COL_ACCENT);
	gfx_circle(x + c, y + c, h * 9 / 100 + 1, 0xB9A8FF);
}

static void draw_logo(int x, int y, int h, int scale)
{
	draw_logo_icon(x, y, h);
	int ty = y + (h - 16 * scale) / 2;
	gfx_text(x + h + 14, ty, "Xenon", scale, COL_TEXT);
	gfx_text(x + h + 14 + gfx_text_width("Xenon", scale), ty, "Cast", scale, COL_ACCENT);
}

static void draw_menu_icon(int idx, int x, int y, color_t c, color_t bg)
{
	switch (idx) {
	case SEC_HOME:
		for (int j = 0; j < 9; j++)
			gfx_rect(x + 9 - j, y + j, j * 2, 1, c);
		gfx_rect(x + 2, y + 9, 14, 9, c);
		gfx_rect(x + 7, y + 12, 4, 6, bg);
		break;
	case SEC_SEARCH:
		gfx_round_rect_outline(x, y, 14, 14, 7, 2, c);
		gfx_rect(x + 12, y + 12, 6, 3, c);
		break;
	case SEC_MUSIC:   /* nota musical */
		gfx_circle(x + 4, y + 14, 4, c);
		gfx_circle(x + 14, y + 12, 4, c);
		gfx_rect(x + 6, y + 2, 2, 12, c);
		gfx_rect(x + 16, y, 2, 12, c);
		gfx_rect(x + 6, y, 12, 3, c);
		break;
	case SEC_SUBS:
		gfx_round_rect(x, y + 10, 18, 8, 2, c);
		gfx_rect(x + 2, y + 5, 14, 2, c);
		gfx_rect(x + 4, y + 1, 10, 2, c);
		break;
	case SEC_HISTORY:
		gfx_round_rect_outline(x, y, 18, 18, 9, 2, c);
		gfx_rect(x + 8, y + 4, 2, 6, c);
		gfx_rect(x + 8, y + 8, 5, 2, c);
		break;
	case SEC_SETTINGS:
		gfx_rect(x, y + 2, 18, 2, c);
		gfx_rect(x, y + 8, 18, 2, c);
		gfx_rect(x, y + 14, 18, 2, c);
		gfx_circle(x + 5, y + 3, 3, c);
		gfx_circle(x + 13, y + 9, 3, c);
		gfx_circle(x + 7, y + 15, 3, c);
		break;
	}
}

static void draw_chrome(const app_t *a, const char *hints)
{
	int W = gfx_width(), H = gfx_height(), sw = side_w();

	gfx_clear(COL_BG);

	/* Barra superior */
	gfx_rect(0, 0, W, TOP_H, COL_SURFACE);
	gfx_rect(0, TOP_H, W, 1, COL_DIVIDER);
	draw_logo(28, 18, 36, 2);
	int sx = W - 28 - gfx_text_width(a->net_status, 1);
	gfx_circle(sx - 14, 36, 5, a->net_ok ? COL_OK : COL_BAD);
	gfx_text(sx, 28, a->net_status, 1, COL_TEXT_DIM);
	if (a->remote_clients > 0) {   /* celular conectado */
		const char *t = "Celular";
		int px = sx - 40 - gfx_text_width(t, 1) - 20;
		gfx_round_rect(px, 24, gfx_text_width(t, 1) + 38, 26, 13, COL_ACCENT_DARK);
		gfx_round_rect_outline(px + 10, 29, 11, 16, 3, 2, 0xB9A8FF);
		gfx_rect(px + 14, 41, 3, 2, 0xB9A8FF);
		gfx_text(px + 28, 29, t, 1, 0xB9A8FF);
	}

	/* Barra lateral */
	gfx_rect(0, TOP_H + 1, sw, H - TOP_H - 1, COL_SURFACE);
	gfx_rect(sw, TOP_H + 1, 1, H - TOP_H - 1, COL_DIVIDER);
	for (int i = 0; i < SEC_COUNT; i++) {
		int iy = TOP_H + 24 + i * 52;
		int sel = (i == a->section);
		color_t bg = COL_SURFACE;
		if (rail) {
			/* solo iconos; la seccion actual en violeta */
			if (sel) {
				bg = COL_ACCENT_DARK;
				gfx_round_rect(14, iy, sw - 28, 44, 10, bg);
			}
			draw_menu_icon(i, (sw - 18) / 2, iy + 13, sel ? 0xB9A8FF : COL_TEXT_FAINT, bg);
			continue;
		}
		if (sel) {
			bg = COL_SEL_BG;
			gfx_round_rect(12, iy, sw - 24, 44, 10, bg);
			if (a->zone == ZONE_MENU)
				gfx_rect(12, iy + 10, 4, 24, COL_ACCENT);
		}
		color_t c = sel ? COL_TEXT : COL_TEXT_DIM;
		draw_menu_icon(i, 32, iy + 13, c, bg);
		gfx_text(66, iy + 14, menu_items[i], 1, c);
	}
	if (!rail) gfx_text(28, H - 30, "v" APP_VERSION, 1, COL_TEXT_FAINT);

	/* Pie */
	gfx_text(content_x(), H - FOOT_H + 14, hints, 1, COL_TEXT_DIM);
}

static void draw_toast(const app_t *a)
{
	int H = gfx_height();
	if (a->toast[0]) {
		int tw = gfx_text_width(a->toast, 1);
		int maxw = content_w();
		if (tw > maxw - 40) tw = maxw - 40;
		int bw = tw + 40, bx = content_x() + (maxw - bw) / 2, by = H - FOOT_H - 56;
		gfx_round_rect(bx, by, bw, 40, 20, COL_TOAST);
		gfx_round_rect_outline(bx, by, bw, 40, 20, 1, COL_DIVIDER);
		gfx_text_fit(bx + 20, by + 12, a->toast, 1, COL_TEXT, tw + 8);
	}
}

static void draw_header(const char *title, const char *subtitle)
{
	gfx_text(content_x(), TOP_H + 20, title, 2, COL_TEXT);
	if (subtitle && subtitle[0])
		gfx_text_fit(content_x(), TOP_H + 58, subtitle, 1, COL_TEXT_FAINT, content_w());
}

static void draw_message(int y, const char *title, const char *body)
{
	int x = grid_x(), w = grid_w();
	gfx_round_rect(x, y, w, 120, 16, COL_CARD);
	gfx_text(x + 28, y + 28, title, 1, COL_TEXT);
	gfx_text_wrap(x + 28, y + 56, body, 1, COL_TEXT_DIM, w - 56, 3, 20);
}

/* --- Cuadricula de videos -------------------------------------------- */

static int grid_top(const app_t *a)
{
	return TOP_H + 92 + ((a->section == SEC_SEARCH || a->section == SEC_MUSIC) && !a->chan_open ? 64 : 0);
}

static int card_w_for(int cols)  { return (grid_w() - GAP * (cols - 1)) / cols; }
static int thumb_h_for(int cols) { return card_w_for(cols) * 9 / 16; }
static int card_h_for(int cols)  { return thumb_h_for(cols) + 74; }

static int rows_for(const app_t *a, int cols)
{
	int avail = gfx_height() - FOOT_H - grid_top(a);
	int rows = (avail + GAP) / (card_h_for(cols) + GAP);
	return rows < 1 ? 1 : rows;
}

/* Columnas: lo mas grande posible, pero que quepan al menos 2 filas. */
int ui_grid_cols(const app_t *a)
{
	layout(a);
	int c = grid_w() / 260;
	if (c < 2) c = 2;
	while (c < 4 && rows_for(a, c) < 2) c++;
	return c > 4 ? 4 : c;
}

int ui_grid_rows(const app_t *a) { return rows_for(a, ui_grid_cols(a)); }

static void draw_card(int x, int y, int cols, const yt_video *v, const thumb_t *t, float progress, int focused)
{
	int cw = card_w_for(cols), th = thumb_h_for(cols);
	if (t->state == 1) {
		gfx_image(x, y, cw, th, 12, t->rgb, t->w, t->h);
	} else {
		gfx_round_rect(x, y, cw, th, 12, COL_THUMB);
		gfx_round_rect(x + cw / 2 - 26, y + th / 2 - 18, 52, 36, 9, 0x3A3A3A);
		gfx_triangle_right(x + cw / 2 - 6, y + th / 2 - 8, 16, COL_TEXT_DIM);
	}
	if (v->length[0]) {
		int lw = gfx_text_width(v->length, 1) + 12;
		gfx_round_rect(x + cw - lw - 8, y + th - 30, lw, 22, 5, 0x000000);
		gfx_text(x + cw - lw - 2, y + th - 27, v->length, 1, COL_TEXT);
	}
	if (progress > 0) {   /* historial: cuanto se vio */
		int pw = (int)((cw - 24) * (progress > 1 ? 1 : progress));
		gfx_round_rect(x + 12, y + th - 10, cw - 24, 5, 2, 0x3C3C3C);
		if (pw > 0) gfx_round_rect_hgrad(x + 12, y + th - 10, pw < 5 ? 5 : pw, 5, 2, 0x5B4BD6, 0xB9A8FF);
	}
	if (focused)
		gfx_round_rect_outline(x - 5, y - 5, cw + 10, th + 10, 16, 3, COL_FOCUS);

	gfx_text_wrap(x + 2, y + th + 10, v->title, 1, focused ? COL_TEXT : 0xDDDDDD,
		      cw - 4, 2, 19);
	char meta[200];
	if (v->views[0])
		snprintf(meta, sizeof(meta), "%s · %s", v->channel, v->views);
	else
		snprintf(meta, sizeof(meta), "%s", v->channel);
	gfx_text_fit(x + 2, y + th + 52, meta, 1, COL_TEXT_FAINT, cw - 4);
}

/* Primera fila visible: la guardada, corregida para que el video elegido
 * se vea (al abrir o cerrar el menu cambian las columnas). */
int ui_grid_first_row(const app_t *a, const results_t *r)
{
	int cols = ui_grid_cols(a), rows = ui_grid_rows(a);
	int row = r->sel / cols, first = r->scroll;
	if (row < first) first = row;
	if (row >= first + rows) first = row - rows + 1;
	return first < 0 ? 0 : first;
}

static void draw_grid(const app_t *a, const results_t *r, int focus)
{
	int cols = ui_grid_cols(a), rows = ui_grid_rows(a);
	int top = grid_top(a);
	int first_row = ui_grid_first_row(a, r);
	int first = first_row * cols;
	for (int i = first; i < r->count && i < first + rows * cols; i++) {
		int k = i - first;
		int x = grid_x() + (k % cols) * (card_w_for(cols) + GAP);
		int y = top + (k / cols) * (card_h_for(cols) + GAP);
		draw_card(x, y, cols, &r->items[i], &r->thumbs[i], r->progress[i], focus && i == r->sel);
	}
	/* indicador de que hay mas abajo */
	int total_rows = (r->count + cols - 1) / cols;
	if (first_row + rows < total_rows || r->cont[0]) {
		const char *more = "Más abajo";
		int mx = grid_x() + grid_w() - gfx_text_width(more, 1) - 22;
		int y = gfx_height() - FOOT_H + 14;
		gfx_text(mx, y, more, 1, COL_TEXT_FAINT);
		for (int j = 0; j < 6; j++)
			gfx_rect(mx + gfx_text_width(more, 1) + 10 + j, y + 5 + j, 12 - j * 2, 1, COL_TEXT_FAINT);
	}
}

static void draw_results(const app_t *a, const results_t *r)
{
	int focus = a->chan_open ||
		    (a->zone == ZONE_CONTENT && !(a->section == SEC_SEARCH && a->search_box_focus) &&
		     !(a->section == SEC_MUSIC && a->music_box_focus) &&
		     !(subs_layout(a) && a->subs_focus == 0));
	if (r->error[0])
		draw_message(grid_top(a), "No se pudo cargar", r->error);
	else if (r->loaded && r->count == 0)
		draw_message(grid_top(a), "Sin resultados", "Prueba con otras palabras.");
	else
		draw_grid(a, r, focus);
}

/* --- Lista de canales (Suscripciones) ---------------------------------- */

#define SUBS_ROW_H 64

int ui_subs_list_rows(const app_t *a)
{
	int avail = gfx_height() - FOOT_H - grid_top(a) - 16;
	int rows = avail / SUBS_ROW_H;
	return rows < 1 ? 1 : rows;
}

/* Aviso de video nuevo: una "pantallita" violeta con el boton de play. */
static void draw_new_badge(int x, int y)
{
	gfx_round_rect(x - 3, y - 3, 34, 26, 9, COL_BG);   /* borde para separarlo de la foto */
	gfx_round_rect(x, y, 28, 20, 6, COL_ACCENT);
	gfx_triangle_right(x + 10, y + 4, 12, COL_TEXT);
}

/* Icono de "Todos": cuatro cuadritos dentro de un circulo violeta. */
static void draw_all_icon(int x, int y, int d)
{
	gfx_circle(x + d / 2, y + d / 2, d / 2, COL_ACCENT_DARK);
	int q = d / 5, g = 4, o = (d - 2 * q - g) / 2;
	for (int i = 0; i < 4; i++)
		gfx_round_rect(x + o + (i % 2) * (q + g), y + o + (i / 2) * (q + g), q, q, 3, COL_ACCENT);
}

static void draw_avatar(const app_t *a, int i, int x, int y, int d)
{
	const thumb_t *t = &a->avatars[i];
	if (t->state == 1) {
		gfx_image(x, y, d, d, d / 2, t->rgb, t->w, t->h);
		return;
	}
	/* sin foto: la inicial del nombre */
	gfx_circle(x + d / 2, y + d / 2, d / 2, COL_THUMB);
	char ini[5] = { 0 };
	const unsigned char *n = (const unsigned char *)subs_name(i);
	int len = n[0] < 0x80 ? 1 : n[0] < 0xE0 ? 2 : n[0] < 0xF0 ? 3 : 4;
	memcpy(ini, n, n[0] ? len : 0);
	if (ini[0] >= 'a' && ini[0] <= 'z') ini[0] -= 32;
	gfx_text(x + d / 2 - gfx_text_width(ini, 2) / 2, y + d / 2 - 16, ini, 2, COL_TEXT_DIM);
}

static void draw_subs_list(const app_t *a)
{
	int x = content_x(), w = subs_list_w(), top = grid_top(a) - 8;
	int h = gfx_height() - FOOT_H - top - 8;
	gfx_round_rect(x, top, w, h, 16, COL_SURFACE);

	int rows = ui_subs_list_rows(a), n = subs_count() + 1;
	int focus = a->zone == ZONE_CONTENT && a->subs_focus == 0;
	int d = 44;
	for (int k = 0; k < rows; k++) {
		int i = a->subs_list_scroll + k;   /* 0 = Todos */
		if (i >= n) break;
		int ry = top + 8 + k * SUBS_ROW_H;
		int rx = x + 8, rw = w - 16;
		if (i == a->subs_view)
			gfx_round_rect(rx, ry, rw, SUBS_ROW_H - 6, 12, COL_SEL_BG);
		if (focus && i == a->subs_list_sel)
			gfx_round_rect_outline(rx, ry, rw, SUBS_ROW_H - 6, 12, 3, COL_FOCUS);
		int ax = rx + 10, ay = ry + (SUBS_ROW_H - 6 - d) / 2;
		int tx = ax + d + 14, tw = rx + rw - tx - 10;
		color_t name_col = i == a->subs_view ? COL_TEXT : 0xDDDDDD;
		if (i == 0) {
			draw_all_icon(ax, ay, d);
			gfx_text_fit(tx, ry + 10, "Todos", 1, name_col, tw);
			char sub[48];
			snprintf(sub, sizeof(sub), "%d canales", subs_count());
			gfx_text_fit(tx, ry + 32, sub, 1, COL_TEXT_FAINT, tw);
		} else {
			int c = i - 1;
			draw_avatar(a, c, ax, ay, d);
			int fresh = subs_is_new(c);
			if (fresh) draw_new_badge(ax + d - 16, ay + d - 14);
			gfx_text_fit(tx, ry + 10, subs_name(c), 1, name_col, tw);
			gfx_text_fit(tx, ry + 32, fresh ? "Video nuevo" : "Al día", 1,
				     fresh ? 0xB9A8FF : COL_TEXT_FAINT, tw);
		}
	}
	/* flechitas si hay mas canales arriba o abajo */
	int cx = x + w / 2;
	if (a->subs_list_scroll > 0)
		for (int j = 0; j < 6; j++)
			gfx_rect(cx - j, top + 1 + j, 1 + j * 2, 1, COL_TEXT_FAINT);
	if (a->subs_list_scroll + rows < n)
		for (int j = 0; j < 6; j++)
			gfx_rect(cx - 5 + j, top + h - 9 + j, 11 - j * 2, 1, COL_TEXT_FAINT);
}

/* --- Secciones -------------------------------------------------------- */

static void draw_search_box(const app_t *a)
{
	int x = content_x(), y = TOP_H + 92, w = content_w();
	if (a->section == SEC_MUSIC) {
		int focus = a->zone == ZONE_CONTENT && a->music_box_focus;
		gfx_round_rect(x, y, w, 44, 22, COL_CARD);
		if (focus) gfx_round_rect_outline(x, y, w, 44, 22, 2, COL_FOCUS);
		/* nota musical pequeña en vez de lupa */
		gfx_circle(x + 24, y + 28, 4, COL_ACCENT);
		gfx_rect(x + 26, y + 12, 2, 16, COL_ACCENT);
		gfx_rect(x + 26, y + 12, 8, 3, COL_ACCENT);
		if (a->music_query[0] && a->music.loaded)
			gfx_text_fit(x + 50, y + 14, a->music_query, 1, COL_TEXT, w - 70);
		else
			gfx_text(x + 50, y + 14, "Buscar canciones o artistas", 1, COL_TEXT_FAINT);
		return;
	}
	int focus = a->zone == ZONE_CONTENT && a->search_box_focus;
	gfx_round_rect(x, y, w, 44, 22, COL_CARD);
	if (focus)
		gfx_round_rect_outline(x, y, w, 44, 22, 2, COL_FOCUS);
	gfx_round_rect_outline(x + 20, y + 13, 14, 14, 7, 2, COL_TEXT_DIM);
	gfx_rect(x + 32, y + 25, 6, 3, COL_TEXT_DIM);
	if (cfg.last_query[0] && a->search.loaded)
		gfx_text_fit(x + 50, y + 14, cfg.last_query, 1, COL_TEXT, w - 70);
	else
		gfx_text(x + 50, y + 14, "Buscar videos", 1, COL_TEXT_FAINT);
}

static const char *setting_name(int i)
{
	switch (i) {
	case SET_QUALITY:  return "Calidad de video";
	case SET_DISPLAY:  return "Resolución de pantalla";
	case SET_MARGIN:   return "Margen de pantalla";
	case SET_REGION:   return "Región";
	case SET_AUTOPLAY: return "Reproducción automática";
	case SET_REMOTE:   return "Control desde el celular";
	case SET_CLEAR_HIST: return "Borrar búsquedas recientes";
	case SET_CLEAR_WATCH: return "Borrar historial de videos";
	case SET_PLAYTEST: return "Probar reproducción";
	case SET_TEST:     return "Probar conexión";
	}
	return "";
}

static const char *a_remote_value(void)
{
	return remote_running() ? "Pulsa A" : "No disponible";
}

static const char *setting_value(int i)
{
	switch (i) {
	case SET_QUALITY:  return quality_labels[cfg.video_quality];
	case SET_DISPLAY:  return display_labels[cfg.display_mode];
	case SET_MARGIN:   return margin_labels[cfg.margin];
	case SET_REGION:   return region_labels[cfg.region];
	case SET_AUTOPLAY: return cfg.autoplay ? "Sí" : "No";
	case SET_REMOTE:   return a_remote_value();
	case SET_CLEAR_HIST: { static char b[32]; snprintf(b, sizeof(b), "%d guardadas", hist_count()); return b; }
	case SET_CLEAR_WATCH: { static char b[32]; snprintf(b, sizeof(b), "%d videos", watch_count()); return b; }
	case SET_PLAYTEST: return "Pulsa A";
	case SET_TEST:     return "Pulsa A";
	}
	return "";
}

static const char *setting_note(int i)
{
	switch (i) {
	case SET_QUALITY:  return "720p puede ir a saltos (experimental)";
	case SET_DISPLAY:  return "La salida (HDMI, 1080p...) se elige en los ajustes de la Xbox";
	case SET_MARGIN:   return "Súbelo si tu tele corta los bordes";
	case SET_REGION:   return "Idioma y videos de Inicio";
	case SET_AUTOPLAY: return "Al terminar, sigue con el siguiente de la lista";
	case SET_REMOTE:   return "Busca y controla los videos desde el teléfono";
	case SET_CLEAR_HIST: return "Las que salen al lado del teclado";
	case SET_CLEAR_WATCH: return "La sección Historial y \"seguir donde lo dejaste\"";
	case SET_PLAYTEST: return "¿YouTube deja descargar videos desde tu casa?";
	case SET_TEST:     return "Revisa red, DNS y conexión segura";
	}
	return "";
}

static void draw_settings(const app_t *a)
{
	int x = content_x(), w = content_w();
	int y = TOP_H + 96;
	int row_h = 38;
	for (int i = 0; i < SET_COUNT; i++) {
		int sel = (i == a->set_sel);
		int focus = sel && a->zone == ZONE_CONTENT;
		if (sel) {
			gfx_round_rect(x - 12, y, w + 24, row_h - 6, 10, focus ? COL_SEL_BG : COL_SURFACE);
			if (focus) gfx_rect(x - 12, y + 10, 4, row_h - 26, COL_ACCENT);
		}
		gfx_text(x + 8, y + 6, setting_name(i), 1, sel ? COL_TEXT : 0xDDDDDD);
		gfx_text(x + 8, y + 24, setting_note(i), 1, COL_TEXT_FAINT);

		const char *val = setting_value(i);
		int vw = gfx_text_width(val, 1);
		int vx = x + w - vw - 28;
		color_t vc = focus ? COL_ACCENT : COL_TEXT_DIM;
		if (i != SET_TEST && i != SET_PLAYTEST && i != SET_DISPLAY && i != SET_CLEAR_HIST && i != SET_CLEAR_WATCH && i != SET_REMOTE && focus) {
			gfx_text(vx - 20, y + 14, "<", 1, vc);
			gfx_text(x + w - 16, y + 14, ">", 1, vc);
		}
		gfx_text(vx, y + 14, val, 1, focus ? COL_TEXT : COL_TEXT_DIM);
		y += row_h;
	}

	/* Acerca de: version y autor */
	y += 10;
	gfx_rect(x, y, w, 1, COL_DIVIDER);
	y += 18;
	int bh = 92;
	gfx_round_rect(x, y, w, bh, 14, COL_CARD);
	draw_logo(x + 20, y + 20, 52, 2);
	int ix = x + w / 2;
	gfx_text(ix, y + 18, "Versión " APP_VERSION, 1, COL_TEXT);
	gfx_text(ix, y + 40, "Autor: " APP_AUTHOR, 1, COL_TEXT);
	char store[96];
	snprintf(store, sizeof(store), "Ajustes guardados junto a la app");
	gfx_text_fit(ix, y + 62, store, 1, COL_TEXT_FAINT, w / 2 - 20);
}

static void draw_diag(const app_t *a)
{
	int x = content_x(), w = content_w();
	draw_header("Prueba de reproducción", a->diag_title);
	int y = TOP_H + 96;
	int oks = 0;
	for (int i = 0; i < a->diag_count; i++) {
		const yt_probe_result *r = &a->diag[i];
		oks += r->ok;
		gfx_round_rect(x, y, w, 46, 10, COL_CARD);
		gfx_circle(x + 22, y + 23, 6, r->ok ? COL_OK : COL_BAD);
		gfx_text(x + 42, y + 15, r->client, 1, COL_TEXT);
		gfx_text_fit(x + 200, y + 15, r->detail, 1, r->ok ? COL_TEXT : COL_TEXT_DIM, w - 220);
		y += 54;
	}
	y += 8;
	gfx_round_rect(x, y, w, 84, 14, oks ? 0x1C2A22 : 0x2A1C1C);
	if (oks) {
		gfx_text(x + 24, y + 18, "¡Buenas noticias! YouTube deja descargar videos desde tu red.", 1, COL_TEXT);
		gfx_text_wrap(x + 24, y + 44, "La fase 3 (reproducir) es posible con los clientes en verde. "
			      "Mándale una foto de esta pantalla a Claude.", 1, COL_TEXT_DIM, w - 48, 2, 18);
	} else if (a->diag_count) {
		gfx_text(x + 24, y + 18, "YouTube no entregó videos a ningún cliente.", 1, COL_TEXT);
		gfx_text_wrap(x + 24, y + 44, "Toca buscar otra salida antes de hacer el reproductor. "
			      "Mándale una foto de esta pantalla a Claude.", 1, COL_TEXT_DIM, w - 48, 2, 18);
	}
}

/* Pantalla "Control desde el celular": QR, direccion y codigo. */
static void draw_remote(const app_t *a)
{
	int x = content_x(), w = content_w(), y = TOP_H + 96;
	draw_header("Control desde el celular", "Busca y controla los videos con el teclado de tu teléfono");
	if (!remote_running()) {
		draw_message(y, "El control desde el celular no pudo arrancar",
			     a->remote_err[0] ? a->remote_err : "Revisa que la consola tenga red y vuelve a abrir la app.");
		return;
	}
	char ip[24], url[64];
	net_ip_string(ip, sizeof(ip));
	snprintf(url, sizeof(url), "http://%s:%d", ip, REMOTE_PORT);

	/* QR con la direccion (negro sobre blanco: asi lo leen todas las camaras) */
	static uint8_t qr[qrcodegen_BUFFER_LEN_FOR_VERSION(6)], tmp[qrcodegen_BUFFER_LEN_FOR_VERSION(6)];
	int qs = 0;
	if (qrcodegen_encodeText(url, tmp, qr, qrcodegen_Ecc_MEDIUM, 1, 6, qrcodegen_Mask_AUTO, true))
		qs = qrcodegen_getSize(qr);
	int box = 300;
	gfx_round_rect(x, y, box, box, 16, 0xFFFFFF);
	if (qs > 0) {
		int mod = (box - 40) / qs, ox = x + (box - mod * qs) / 2, oy = y + (box - mod * qs) / 2;
		for (int j = 0; j < qs; j++)
			for (int i = 0; i < qs; i++)
				if (qrcodegen_getModule(qr, i, j))
					gfx_rect(ox + i * mod, oy + j * mod, mod, mod, 0x111111);
	}

	/* Pasos */
	int tx = x + box + 40, tw = w - box - 40;
	gfx_text(tx, y + 4, "1. Conecta el celular al mismo Wi-Fi que la Xbox.", 1, COL_TEXT);
	gfx_text(tx, y + 34, "2. Escanea el código con la cámara, o abre:", 1, COL_TEXT);
	gfx_round_rect(tx, y + 60, tw, 40, 10, COL_CARD);
	gfx_text(tx + 16, y + 72, url, 1, 0xB9A8FF);
	gfx_text(tx, y + 122, "3. Escribe este código en el celular:", 1, COL_TEXT);
	const char *code = remote_code();
	for (int i = 0; i < 4 && code[i]; i++) {
		int cx = tx + i * 70;
		gfx_round_rect(cx, y + 150, 58, 72, 12, COL_ACCENT_DARK);
		char d[2] = { code[i], 0 };
		gfx_text(cx + 13, y + 154, d, 4, COL_TEXT);
	}
	char st[96];
	if (a->remote_clients > 0)
		snprintf(st, sizeof(st), "%d %s conectado%s", a->remote_clients,
			 a->remote_clients == 1 ? "celular" : "celulares", a->remote_clients == 1 ? "" : "s");
	else
		snprintf(st, sizeof(st), "Esperando un celular...");
	gfx_circle(tx + 6, y + 258, 5, a->remote_clients > 0 ? COL_OK : COL_TEXT_FAINT);
	gfx_text(tx + 20, y + 250, st, 1, COL_TEXT_DIM);
	gfx_text_wrap(x, y + box + 26, "El código cambia cada vez que abres XenonCast. Solo funciona dentro de tu casa: "
		      "el celular le habla directo a la Xbox, sin servidores de nadie.", 1, COL_TEXT_FAINT, w, 2, 20);
}

void ui_draw(const app_t *a)
{
	layout(a);
	if (a->diag_open) {
		draw_chrome(a, "A  Repetir prueba    B  Volver");
		draw_diag(a);
		draw_toast(a);
		gfx_present();
		return;
	}

	if (a->remote_open) {
		draw_chrome(a, "B  Volver");
		draw_remote(a);
		draw_toast(a);
		gfx_present();
		return;
	}
	if (a->chan_open) {
		int following = subs_has(a->chan_id);
		draw_chrome(a, following ? "A  Ver video    Y  Dejar de seguir    X  Recargar    B  Volver"
					 : "A  Ver video    Y  Seguir canal    X  Recargar    B  Volver");
		char sub[96];
		snprintf(sub, sizeof(sub), "%s", following ? "Siguiendo · sus videos nuevos salen en Suscripciones"
						     : "Canal · pulsa Y para seguirlo");
		draw_header(a->chan_name[0] ? a->chan_name : "Canal", sub);
		if (following) {
			int tw = gfx_text_width(a->chan_name[0] ? a->chan_name : "Canal", 2);
			int bx = content_x() + tw + 18;
			gfx_round_rect(bx, TOP_H + 22, 108, 28, 14, COL_ACCENT_DARK);
			gfx_text(bx + 14, TOP_H + 28, "Siguiendo", 1, 0xB9A8FF);
		}
		draw_results(a, &a->channel);
		draw_toast(a);
		gfx_present();
		return;
	}

	const char *hints;
	if (a->kb_open)
		hints = "";
	else if (a->zone == ZONE_MENU)
		hints = "A  Entrar    Cruceta  Moverse    Back  Salir";
	else if (a->section == SEC_SETTINGS)
		hints = "Izq/Der  Cambiar    A  Siguiente opción    B  Volver";
	else if (a->section == SEC_HISTORY)
		hints = "A  Seguir viendo    RB  Canal    X  Quitar del historial    B  Volver";
	else if (a->section == SEC_SUBS)
		hints = !subs_count() ? "B  Volver"
			: a->subs_focus == 0 ? "A  Ver sus videos    RB  Abrir canal    X  Actualizar    B  Volver"
			: "A  Ver video    RB  Canal    X  Actualizar    B  Lista de canales";
	else if (a->section == SEC_MUSIC)
		hints = a->music_box_focus || !a->music.count ? "A  Buscar música    B  Volver"
			: "A  Escuchar    Y  Buscar    X  Recargar    B  Volver";
	else if (a->section == SEC_HOME || a->section == SEC_SEARCH)
		hints = "A  Ver video    RB  Canal    Y  Buscar    X  Recargar    B  Volver";
	else
		hints = "B  Volver";

	draw_chrome(a, hints);

	switch (a->section) {
	case SEC_HOME:
		draw_header(a->home.title[0] ? a->home.title : "Inicio", a->home.subtitle);
		draw_results(a, &a->home);
		break;
	case SEC_SEARCH:
		draw_header("Buscar", a->search.loaded && !a->search.error[0] ? a->search.subtitle
						      : "Escribe con el teclado en pantalla");
		if (a->kb_open) {
			keyboard_draw(&a->kb, content_x(), TOP_H + 92, content_w());
		} else {
			draw_search_box(a);
			if (a->search.loaded) draw_results(a, &a->search);
		}
		break;
	case SEC_MUSIC:
		draw_header("Música", a->music.loaded && !a->music.error[0] && a->music.count ? a->music.subtitle
			    : "Solo música · suena solo el audio, así gasta muy poco internet");
		if (a->kb_open) {
			keyboard_draw(&a->kb, content_x(), TOP_H + 92, content_w());
		} else {
			draw_search_box(a);
			if (a->music.loaded) draw_results(a, &a->music);
			else draw_message(grid_top(a), "Busca tu música",
					  "Pulsa A y escribe una canción o un artista. Al escucharla suena solo el "
					  "audio con la portada en pantalla: carga rápido aunque el internet esté lento.");
		}
		break;
	case SEC_SUBS:
		if (subs_count() == 0) {
			draw_header("Suscripciones", "Los canales que sigues, sin cuenta de Google");
			draw_message(TOP_H + 100, "Todavía no sigues ningún canal",
				     "En cualquier video pulsa RB para abrir su canal, y ahí pulsa Y para seguirlo. "
				     "Lo nuevo de tus canales aparecerá aquí.");
		} else {
			char sub[160];
			if (a->subs_view)
				snprintf(sub, sizeof(sub), "Videos de %.90s, del más nuevo al más viejo",
					 subs_name(a->subs_view - 1));
			else
				snprintf(sub, sizeof(sub), "Lo nuevo de los %d canales que sigues", subs_count());
			draw_header("Suscripciones", sub);
			draw_subs_list(a);
			draw_results(a, a->subs_view ? &a->subs_one : &a->subs);
		}
		break;
	case SEC_HISTORY:
		draw_header("Historial", a->history.count ? "Lo último que viste · la barrita muestra hasta dónde llegaste"
							 : "Lo último que viste");
		if (a->history.count == 0)
			draw_message(TOP_H + 100, "Todavía no has visto videos",
				     "Los videos que reproduzcas aparecerán aquí, y podrás seguir donde los dejaste.");
		else
			draw_results(a, &a->history);
		break;
	case SEC_SETTINGS:
		draw_header("Ajustes", "Configura XenonCast a tu gusto");
		draw_settings(a);
		break;
	}
	draw_toast(a);
	gfx_present();
}

void ui_draw_loading(const app_t *a, const char *msg)
{
	ui_draw(a);
	int w = gfx_text_width(msg, 1) + 80;
	int x = content_x() + (content_w() - w) / 2;
	int y = gfx_height() / 2 - 40;
	gfx_round_rect(x, y, w, 80, 18, COL_SURFACE);
	gfx_round_rect_outline(x, y, w, 80, 18, 2, COL_ACCENT_DARK);
	for (int i = 0; i < 3; i++)
		gfx_circle(x + w / 2 - 16 + i * 16, y + 24, 4, i == 1 ? COL_ACCENT : COL_TEXT_FAINT);
	gfx_text(x + 40, y + 44, msg, 1, COL_TEXT);
	gfx_present();
}

void ui_draw_splash(const char *msg, const char *detail)
{
	int W = gfx_width(), H = gfx_height();
	gfx_clear(COL_BG);
	int lw = 72 + 14 + gfx_text_width("XenonCast", 3);
	draw_logo((W - lw) / 2, H / 2 - 80, 72, 3);
	gfx_text((W - gfx_text_width(msg, 1)) / 2, H / 2 + 30, msg, 1, COL_TEXT_DIM);
	if (detail && detail[0])
		gfx_text((W - gfx_text_width(detail, 1)) / 2, H / 2 + 56, detail, 1, COL_TEXT_FAINT);
	gfx_text((W - gfx_text_width("v" APP_VERSION " · " APP_AUTHOR, 1)) / 2, H - 50,
		 "v" APP_VERSION " · " APP_AUTHOR, 1, COL_TEXT_FAINT);
	gfx_present();
}

/* --- Controles del reproductor --------------------------------------------- */

static void fmt_time(double t, char *out, int len)
{
	if (t < 0) t = 0;
	int s = (int)t, h = s / 3600, m = (s / 60) % 60;
	if (h) snprintf(out, len, "%d:%02d:%02d", h, m, s % 60);
	else snprintf(out, len, "%d:%02d", m, s % 60);
}

#define BAR_C0 0x5B4BD6   /* degradado de la barra: violeta oscuro... */
#define BAR_C1 0xB9A8FF   /* ...a lila */

static void draw_round_button(int cx, int cy, int r, int focused)
{
	if (focused) {
		gfx_circle(cx, cy, r + 5, 0x3A3270);
		gfx_circle(cx, cy, r, COL_ACCENT);
	} else {
		gfx_circle(cx, cy, r, 0x2A2A2A);
	}
}

static void draw_skip_icon(int cx, int cy, int forward, color_t c)
{
	/* dos triangulos y un "10" debajo */
	if (forward) {
		gfx_triangle_right(cx - 11, cy - 13, 12, c);
		gfx_triangle_right(cx - 1, cy - 13, 12, c);
	} else {
		gfx_triangle_left(cx - 11, cy - 13, 12, c);
		gfx_triangle_left(cx - 1, cy - 13, 12, c);
	}
	gfx_text(cx - 8, cy + 1, "10", 1, c);
}

static void draw_related_panel(const player_ui *u, int W, int H)
{
	int ph = 330, py = H - ph;
	vid_darken(0, py, W, ph);
	vid_darken(0, py, W, ph);
	vid_darken(0, py, W, ph);
	gfx_text(40, py + 18, "Recomendados", 2, COL_TEXT);
	if (u->related_state == 0) {
		gfx_text(40, py + 70, "Cargando recomendados...", 1, COL_TEXT_DIM);
	} else if (u->related_state < 0 || u->related_count == 0) {
		gfx_text(40, py + 70, "No se pudieron cargar los recomendados.", 1, COL_TEXT_DIM);
	} else {
		int cw = 256, chh = 144, gap = 20;
		int per_screen = (W - 80 + gap) / (cw + gap);
		int first = u->related_sel - per_screen + 1;
		if (first < 0) first = 0;
		for (int k = 0; k < per_screen && first + k < u->related_count; k++) {
			int i = first + k;
			int x = 40 + k * (cw + gap), y = py + 58;
			const thumb_t *t = &u->related_thumbs[i];
			if (t->state == 1) gfx_image(x, y, cw, chh, 10, t->rgb, t->w, t->h);
			else gfx_round_rect(x, y, cw, chh, 10, COL_THUMB);
			const yt_video *v = &u->related[i];
			if (v->length[0]) {
				int lw = gfx_text_width(v->length, 1) + 10;
				gfx_round_rect(x + cw - lw - 6, y + chh - 26, lw, 20, 5, 0x000000);
				gfx_text(x + cw - lw - 1, y + chh - 24, v->length, 1, COL_TEXT);
			}
			if (i == u->related_sel)
				gfx_round_rect_outline(x - 5, y - 5, cw + 10, chh + 10, 14, 3, COL_FOCUS);
			gfx_text_wrap(x, y + chh + 10, v->title, 1, i == u->related_sel ? COL_TEXT : 0xCCCCCC,
				      cw, 2, 18);
			gfx_text_fit(x, y + chh + 46, v->channel, 1, COL_TEXT_FAINT, cw);
		}
	}
	gfx_text(40, H - 28, "A  Ver    Izq/Der  Moverse    B  Cerrar", 1, COL_TEXT_DIM);
}

void ui_draw_player_overlay(const player_ui *u)
{
	int W = gfx_width(), H = gfx_height();
	if (u->minimal) goto center;   /* cargando: solo la burbuja, sin tapar el video */

	/* Arriba: titulo y canal sobre una franja oscurecida */
	vid_darken(0, 0, W, 76);
	vid_darken(0, 0, W, 76);
	gfx_text_fit(40, 18, u->title ? u->title : "", 1, COL_TEXT, W - 80);
	if (u->notice && u->notice[0]) {
		int nw = gfx_text_width(u->notice, 1) + 24;
		gfx_round_rect(40, 40, nw, 26, 13, COL_ACCENT_DARK);
		gfx_text(52, 45, u->notice, 1, 0xB9A8FF);
	} else if (u->channel && u->channel[0]) {
		gfx_text_fit(40, 42, u->channel, 1, COL_TEXT_DIM, W - 80);
	}

	if (u->panel_open) {
		draw_related_panel(u, W, H);
		return;
	}

	/* Abajo: barra, tiempos, botones */
	int by = H - 150;
	vid_darken(0, by, W, H - by);
	vid_darken(0, by, W, H - by);
	int bx = 40, bw = W - 80, bar_y = by + 30;
	int bar_focus = u->focus == PF_BAR;
	int th = bar_focus ? 10 : 6;
	double dur = u->duration > 0 ? u->duration : 1;
	double shown = u->scrubbing ? u->scrub_time : u->time;
	double f_cur = shown / dur, f_buf = u->buffered / dur;
	if (f_cur < 0) f_cur = 0;
	if (f_cur > 1) f_cur = 1;
	if (f_buf < f_cur) f_buf = f_cur;
	if (f_buf > 1) f_buf = 1;

	gfx_round_rect(bx, bar_y - th / 2, bw, th, th / 2, 0x3C3C3C);                   /* lo que falta */
	gfx_round_rect(bx, bar_y - th / 2, (int)(bw * f_buf), th, th / 2, 0x6E6E6E);    /* ya bajado */
	int px = bx + (int)(bw * (u->scrubbing ? u->time / dur : f_cur));
	if (u->scrubbing) {
		/* al elegir un momento: lo visto sigue donde va, la burbuja marca el destino */
		if (px - bx > 0) gfx_round_rect_hgrad(bx, bar_y - th / 2, px - bx, th, th / 2, BAR_C0, BAR_C1);
		int sx = bx + (int)(bw * f_cur);
		char t[16];
		fmt_time(u->scrub_time, t, sizeof(t));
		int tw = gfx_text_width(t, 1) + 24;
		gfx_round_rect(sx - tw / 2, bar_y - 52, tw, 30, 10, 0x232323);
		gfx_round_rect_outline(sx - tw / 2, bar_y - 52, tw, 30, 10, 2, BAR_C1);
		gfx_text(sx - tw / 2 + 12, bar_y - 45, t, 1, COL_TEXT);
		gfx_rect(sx - 1, bar_y - 22, 2, 14, BAR_C1);
		gfx_circle(sx, bar_y, 9, BAR_C1);
		gfx_circle(sx, bar_y, 6, 0x232323);
	} else if (px - bx > 0) {
		gfx_round_rect_hgrad(bx, bar_y - th / 2, px - bx, th, th / 2, BAR_C0, BAR_C1);
	}
	if (bar_focus) gfx_circle(px, bar_y, 17, 0x3A3270);
	gfx_circle(px, bar_y, bar_focus ? 11 : 8, 0xFFFFFF);

	char t1[16], t2[16];
	fmt_time(u->time, t1, sizeof(t1));
	fmt_time(u->duration, t2, sizeof(t2));
	gfx_text(bx, bar_y + 18, t1, 1, COL_TEXT);
	gfx_text(bx + bw - gfx_text_width(t2, 1), bar_y + 18, t2, 1, COL_TEXT_DIM);

	/* Botones: retroceder 10 · pausa/reproducir · adelantar 10 */
	int cy = bar_y + 66, cx = W / 2;
	draw_round_button(cx - 96, cy, 26, u->focus == PF_REW);
	draw_skip_icon(cx - 96, cy, 0, COL_TEXT);
	draw_round_button(cx, cy, 32, u->focus == PF_PLAY);
	if (u->paused || u->ended) gfx_triangle_right(cx - 8, cy - 14, 28, COL_TEXT);
	else { gfx_rect(cx - 11, cy - 13, 8, 26, COL_TEXT); gfx_rect(cx + 3, cy - 13, 8, 26, COL_TEXT); }
	draw_round_button(cx + 96, cy, 26, u->focus == PF_FWD);
	draw_skip_icon(cx + 96, cy, 1, COL_TEXT);

	if (u->info && u->info[0])
		gfx_text(bx + bw - gfx_text_width(u->info, 1), cy - 8, u->info, 1, COL_TEXT_FAINT);
	const char *hints = u->scrubbing ? "Izq/Der  Elegir momento    A  Ir ahí    B  Cancelar"
			  : bar_focus ? "Izq/Der  Elegir momento    Abajo  Botones"
			  : "Arriba  Barra    Abajo  Recomendados    B  Volver";
	if (!(u->ended && u->next_title))
		gfx_text(bx, cy - 8, hints, 1, COL_TEXT_DIM);

	/* Centro: cargando, fin, siguiente o error */
center:;
	int mx = W / 2, my = H / 2 - 40;
	if (u->error && u->error[0]) {
		int w = gfx_text_width(u->error, 1) + 60;
		if (w > W - 80) w = W - 80;
		gfx_round_rect(mx - w / 2, my - 30, w, 60, 18, COL_SURFACE);
		gfx_round_rect_outline(mx - w / 2, my - 30, w, 60, 18, 2, COL_BAD);
		gfx_text_fit(mx - w / 2 + 30, my - 8, u->error, 1, COL_TEXT, w - 60);
	} else if (u->ended && u->next_title) {
		int w = W * 2 / 3, h = 120;
		gfx_round_rect(mx - w / 2, my - h / 2, w, h, 18, COL_SURFACE);
		gfx_round_rect_outline(mx - w / 2, my - h / 2, w, h, 18, 2, COL_ACCENT_DARK);
		char line[64];
		snprintf(line, sizeof(line), "A continuación, en %d s", u->countdown);
		gfx_text(mx - w / 2 + 28, my - h / 2 + 20, line, 1, COL_ACCENT);
		gfx_text_fit(mx - w / 2 + 28, my - h / 2 + 46, u->next_title, 1, COL_TEXT, w - 56);
		gfx_text(mx - w / 2 + 28, my - h / 2 + 82, "A  Ver ya    B  Cancelar", 1, COL_TEXT_DIM);
	} else if (u->ended) {
		const char *m = "Terminó";
		gfx_round_rect(mx - 90, my - 30, 180, 60, 18, COL_SURFACE);
		gfx_text(mx - gfx_text_width(m, 2) / 2, my - 16, m, 2, COL_TEXT);
	} else if (u->stalled) {
		/* no llega nada: decirlo en vez de cargar para siempre */
		char line[96];
		snprintf(line, sizeof(line), "El video no llega (%s)", u->info ? u->info : "");
		const char *tip = "Pulsa B y prueba otra calidad en Ajustes, u otro video.";
		int w = gfx_text_width(tip, 1) + 60;
		if (w > W - 80) w = W - 80;
		gfx_round_rect(mx - w / 2, my - 40, w, 80, 18, COL_SURFACE);
		gfx_round_rect_outline(mx - w / 2, my - 40, w, 80, 18, 2, COL_BAD);
		gfx_text_fit(mx - w / 2 + 30, my - 24, line, 1, COL_TEXT, w - 60);
		gfx_text_fit(mx - w / 2 + 30, my + 4, tip, 1, COL_TEXT_DIM, w - 60);
	} else if (u->buffering) {
		/* con la velocidad, para saber si estan llegando datos */
		char m[96];
		snprintf(m, sizeof(m), "Cargando...  %s", u->info ? u->info : "");
		int w = gfx_text_width(m, 1) + 70;
		gfx_round_rect(mx - w / 2, my - 26, w, 52, 26, COL_SURFACE);
		gfx_circle(mx - w / 2 + 28, my, 6, COL_ACCENT);
		gfx_text(mx - w / 2 + 46, my - 8, m, 1, COL_TEXT);
	}
}

/* --- Musica: fondo de "sonando ahora" ----------------------------------------- */

void ui_draw_music_screen(const thumb_t *thumb)
{
	int W = gfx_width(), H = gfx_height();
	if (thumb && thumb->state == 1) {
		/* la portada en grande y oscurecida de fondo, y nitida al centro */
		gfx_image(0, 0, W, H, 0, thumb->rgb, thumb->w, thumb->h);
		vid_darken(0, 0, W, H);
		vid_darken(0, 0, W, H);
		vid_darken(0, 0, W, H);
		int cw = W * 44 / 100, ch = cw * 9 / 16;
		gfx_image((W - cw) / 2, 120, cw, ch, 18, thumb->rgb, thumb->w, thumb->h);
	} else {
		gfx_clear(COL_BG);
		int d = 200;
		gfx_round_rect((W - d) / 2, 140, d, d, 30, COL_ACCENT_DARK);
		/* nota musical grande */
		int x = (W - d) / 2 + 60, y = 190;
		gfx_circle(x + 14, y + 86, 16, COL_ACCENT);
		gfx_circle(x + 70, y + 76, 16, COL_ACCENT);
		gfx_rect(x + 24, y + 10, 7, 76, COL_ACCENT);
		gfx_rect(x + 80, y, 7, 76, COL_ACCENT);
		gfx_rect(x + 24, y, 63, 14, COL_ACCENT);
	}
}

/* --- Pantalla de carga de un video ------------------------------------------ */

void ui_draw_video_loading(const char *title, const char *channel, const thumb_t *thumb,
			   const char *step_text, int step, int frame)
{
	int W = gfx_width(), H = gfx_height();
	gfx_clear(COL_BG);

	/* Miniatura grande y oscurecida de fondo, si la tenemos. */
	int tw = W * 9 / 20, th = tw * 9 / 16;
	int tx = (W - tw) / 2, ty = H / 2 - th / 2 - 70;
	if (thumb && thumb->state == 1) {
		gfx_image(tx, ty, tw, th, 18, thumb->rgb, thumb->w, thumb->h);
		vid_darken(tx, ty, tw, th);
		vid_darken(tx, ty, tw, th);
	} else {
		gfx_round_rect(tx, ty, tw, th, 18, COL_THUMB);
	}

	/* Rueda de carga: 10 puntos, uno brillante que gira. */
	int cx = W / 2, cy = ty + th / 2, R = 34;
	gfx_circle(cx, cy, R + 22, COL_SURFACE);
	for (int i = 0; i < 10; i++) {
		double a = i * 2 * M_PI / 10 - M_PI / 2;
		int d = ((frame / 2) - i) % 10;
		if (d < 0) d += 10;
		color_t c = d == 0 ? COL_ACCENT : d == 1 ? 0x6A5FC0 : d == 2 ? 0x4A437F : 0x3A3A3A;
		gfx_circle(cx + (int)(R * cos(a)), cy + (int)(R * sin(a)), d == 0 ? 7 : 5, c);
	}

	/* Titulo, canal y paso actual */
	int y = ty + th + 28;
	if (title) gfx_text_wrap(tx, y, title, 1, COL_TEXT, tw, 2, 20);
	if (channel && channel[0]) gfx_text_fit(tx, y + 44, channel, 1, COL_TEXT_DIM, tw);

	char line[96];
	int dots = (frame / 8) % 4;
	snprintf(line, sizeof(line), "%s%.*s", step_text ? step_text : "", dots, "...");
	gfx_text(tx, y + 82, line, 1, COL_ACCENT);

	/* Barrita de pasos (1 de 3, 2 de 3, 3 de 3) */
	int bw = (tw - 16) / 3;
	for (int i = 0; i < 3; i++)
		gfx_round_rect(tx + i * (bw + 8), y + 110, bw, 6, 3, i <= step ? COL_ACCENT : 0x333333);

	gfx_text(tx, H - 40, "B  Cancelar", 1, COL_TEXT_FAINT);
	gfx_present();
}
