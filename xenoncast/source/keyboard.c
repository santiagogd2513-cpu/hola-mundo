#define _GNU_SOURCE
/* Teclado en pantalla para buscar, en modo oscuro. */
#include <stdio.h>
#include <string.h>

#include "gfx.h"
#include "theme.h"
#include "keyboard.h"
#include "history.h"
#include <strings.h>

#define COLS 10
#define ROWS 5   /* 4 filas de letras + fila de acciones */

static const char *const keys[4][COLS] = {
	{ "1", "2", "3", "4", "5", "6", "7", "8", "9", "0" },
	{ "q", "w", "e", "r", "t", "y", "u", "i", "o", "p" },
	{ "a", "s", "d", "f", "g", "h", "j", "k", "l", "ñ" },
	{ "z", "x", "c", "v", "b", "n", "m", ",", ".", "-" },
};

/* Fila de acciones: Espacio (cols 0-3), Borrar (4-6), Buscar (7-9). */
enum { ACT_SPACE, ACT_DEL, ACT_SEARCH };
static int action_at(int col) { return col < 4 ? ACT_SPACE : col < 7 ? ACT_DEL : ACT_SEARCH; }
static int action_first_col(int a) { return a == ACT_SPACE ? 0 : a == ACT_DEL ? 4 : 7; }
static int action_span(int a) { return a == ACT_SPACE ? 4 : 3; }

/* Recientes que coinciden con lo escrito (o todas si no hay texto). */
static int recent_matches(const keyboard_t *kb, int *idx, int max)
{
	int n = 0;
	for (int i = 0; i < hist_count() && n < max; i++) {
		const char *h = hist_get(i);
		if (!kb->text[0] || strcasestr(h, kb->text)) idx[n++] = i;
	}
	return n;
}

void keyboard_open(keyboard_t *kb, const char *initial)
{
	memset(kb, 0, sizeof(*kb));
	snprintf(kb->text, sizeof(kb->text), "%s", initial ? initial : "");
	kb->row = 1;
}

static void append(keyboard_t *kb, const char *s)
{
	if (strlen(kb->text) + strlen(s) < sizeof(kb->text) - 1)
		strcat(kb->text, s);
}

static void backspace(keyboard_t *kb)
{
	int n = strlen(kb->text);
	if (!n) return;
	n--;
	while (n > 0 && ((unsigned char)kb->text[n] & 0xC0) == 0x80) n--;   /* UTF-8 */
	kb->text[n] = 0;
}

int keyboard_handle(keyboard_t *kb, int pressed)
{
	int idx[HIST_MAX];
	int n = recent_matches(kb, idx, HIST_MAX);
	if (kb->in_recent) {
		if (n == 0) { kb->in_recent = 0; return KB_CHANGED; }
		if (kb->rsel >= n) kb->rsel = n - 1;
		if ((pressed & BTN_UP) && kb->rsel > 0) { kb->rsel--; return KB_CHANGED; }
		if ((pressed & BTN_DOWN) && kb->rsel < n - 1) { kb->rsel++; return KB_CHANGED; }
		if (pressed & (BTN_LEFT | BTN_B)) { kb->in_recent = 0; return KB_CHANGED; }
		if (pressed & (BTN_A | BTN_START)) {
			snprintf(kb->text, sizeof(kb->text), "%s", hist_get(idx[kb->rsel]));
			return KB_SUBMIT;
		}
		if (pressed & BTN_Y) {
			hist_remove(idx[kb->rsel]);
			hist_save();
			if (kb->rsel > 0 && kb->rsel >= n - 1) kb->rsel--;
			if (n - 1 == 0) kb->in_recent = 0;
			return KB_CHANGED;
		}
		if (pressed & BTN_BACK) return KB_CANCEL;
		return KB_NONE;
	}
	/* Derecha desde la ultima columna: a la lista de recientes. */
	if ((pressed & BTN_RIGHT) && n > 0 &&
	    ((kb->row < ROWS - 1 && kb->col == COLS - 1) ||
	     (kb->row == ROWS - 1 && action_at(kb->col) == ACT_SEARCH))) {
		kb->in_recent = 1;
		kb->rsel = 0;
		return KB_CHANGED;
	}
	if (pressed & BTN_UP && kb->row > 0) {
		kb->row--;
		return KB_CHANGED;
	}
	if (pressed & BTN_DOWN && kb->row < ROWS - 1) {
		kb->row++;
		if (kb->row == ROWS - 1)
			kb->col = action_first_col(action_at(kb->col));
		return KB_CHANGED;
	}
	if (pressed & BTN_LEFT) {
		if (kb->row == ROWS - 1) {
			int a = action_at(kb->col);
			kb->col = action_first_col(a > 0 ? a - 1 : ACT_SEARCH);
		} else {
			kb->col = (kb->col + COLS - 1) % COLS;
		}
		return KB_CHANGED;
	}
	if (pressed & BTN_RIGHT) {
		if (kb->row == ROWS - 1) {
			int a = action_at(kb->col);
			kb->col = action_first_col(a < ACT_SEARCH ? a + 1 : ACT_SPACE);
		} else {
			kb->col = (kb->col + 1) % COLS;
		}
		return KB_CHANGED;
	}
	if (pressed & BTN_A) {
		if (kb->row < ROWS - 1) {
			append(kb, keys[kb->row][kb->col]);
		} else {
			int a = action_at(kb->col);
			if (a == ACT_SPACE) append(kb, " ");
			else if (a == ACT_DEL) backspace(kb);
			else return kb->text[0] ? KB_SUBMIT : KB_NONE;
		}
		return KB_CHANGED;
	}
	if (pressed & BTN_X) { append(kb, " "); return KB_CHANGED; }
	if (pressed & BTN_START) return kb->text[0] ? KB_SUBMIT : KB_NONE;
	if (pressed & BTN_B) {
		if (!kb->text[0]) return KB_CANCEL;
		backspace(kb);
		return KB_CHANGED;
	}
	if (pressed & BTN_BACK) return KB_CANCEL;
	return KB_NONE;
}

#define KEY_H 46
#define GAP 8

int keyboard_height(void)
{
	return 60 + ROWS * (KEY_H + GAP) + 30;
}

void keyboard_draw(const keyboard_t *kb, int x, int y, int w)
{
	/* Caja de texto */
	gfx_round_rect(x, y, w, 48, 12, COL_CARD);
	gfx_round_rect_outline(x, y, w, 48, 12, 2, COL_ACCENT);
	gfx_circle(x + 26, y + 22, 8, COL_TEXT_DIM);           /* lupa */
	gfx_circle(x + 26, y + 22, 5, COL_CARD);
	gfx_rect(x + 31, y + 28, 6, 3, COL_TEXT_DIM);
	if (kb->text[0]) {
		gfx_text_fit(x + 48, y + 16, kb->text, 1, COL_TEXT, w - 80);
		int tw = gfx_text_width(kb->text, 1);
		if (tw > w - 80) tw = w - 80;
		gfx_rect(x + 50 + tw, y + 14, 2, 20, COL_ACCENT);   /* cursor */
	} else {
		gfx_text(x + 48, y + 16, "Escribe lo que quieres ver...", 1, COL_TEXT_FAINT);
	}

	int idx[HIST_MAX];
	int n = recent_matches(kb, idx, HIST_MAX);
	int full_w = w;
	if (hist_count() > 0) w = w * 64 / 100;   /* deja sitio a la derecha para Recientes */

	int ky = y + 64;
	int key_w = (w - GAP * (COLS - 1)) / COLS;
	for (int r = 0; r < ROWS - 1; r++) {
		for (int c = 0; c < COLS; c++) {
			int kx = x + c * (key_w + GAP);
			int sel = !kb->in_recent && (r == kb->row && c == kb->col);
			gfx_round_rect(kx, ky, key_w, KEY_H, 9, sel ? COL_ACCENT : COL_CARD);
			const char *k = keys[r][c];
			gfx_text(kx + (key_w - gfx_text_width(k, 1)) / 2, ky + 15, k, 1,
				 sel ? 0x0F0F0F : COL_TEXT);
		}
		ky += KEY_H + GAP;
	}
	static const char *const labels[] = { "Espacio", "Borrar", "Buscar" };
	for (int a = 0; a < 3; a++) {
		int c0 = action_first_col(a), span = action_span(a);
		int kx = x + c0 * (key_w + GAP);
		int kw = span * key_w + (span - 1) * GAP;
		int sel = !kb->in_recent && (kb->row == ROWS - 1 && action_at(kb->col) == a);
		color_t bg = sel ? COL_ACCENT : (a == ACT_SEARCH ? COL_ACCENT_DARK : COL_CARD);
		gfx_round_rect(kx, ky, kw, KEY_H, 9, bg);
		gfx_text(kx + (kw - gfx_text_width(labels[a], 1)) / 2, ky + 15, labels[a], 1,
			 sel ? 0x0F0F0F : COL_TEXT);
	}
	ky += KEY_H + GAP;
	gfx_text(x, ky + 6, kb->in_recent ? "A  Buscar esta    Y  Quitar de la lista    Izq  Volver al teclado"
					  : "A  Escribir    X  Espacio    B  Borrar    Start  Buscar    Back  Cerrar",
		 1, COL_TEXT_FAINT);

	/* Recientes */
	if (hist_count() > 0) {
		int rx = x + w + 24, rw = full_w - w - 24, ry = y + 64;
		gfx_text(rx, ry, kb->text[0] ? "Recientes que coinciden" : "Búsquedas recientes", 1, COL_TEXT_DIM);
		ry += 26;
		if (n == 0)
			gfx_text(rx, ry + 8, "Ninguna coincide", 1, COL_TEXT_FAINT);
		int max_rows = (KEY_H + GAP) * ROWS / 38;
		for (int i = 0; i < n && i < max_rows; i++) {
			int sel = kb->in_recent && i == kb->rsel;
			gfx_round_rect(rx, ry, rw, 32, 8, sel ? COL_ACCENT : COL_CARD);
			/* relojito */
			color_t ic = sel ? 0x0F0F0F : COL_TEXT_FAINT;
			gfx_round_rect_outline(rx + 10, ry + 9, 14, 14, 7, 2, ic);
			gfx_rect(rx + 16, ry + 12, 2, 5, ic);
			gfx_text_fit(rx + 34, ry + 8, hist_get(idx[i]), 1, sel ? 0x0F0F0F : COL_TEXT, rw - 44);
			ry += 38;
		}
	}
}
