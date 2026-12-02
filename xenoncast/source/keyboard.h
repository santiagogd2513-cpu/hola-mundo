#ifndef XENONCAST_KEYBOARD_H
#define XENONCAST_KEYBOARD_H

#include "input.h"

enum { KB_NONE, KB_CHANGED, KB_SUBMIT, KB_CANCEL };

typedef struct {
	char text[128];   /* UTF-8 */
	int row, col;
	int in_recent;    /* 1 = el foco esta en la lista de recientes */
	int rsel;         /* recientes: cual esta elegida (entre las que coinciden) */
} keyboard_t;

void keyboard_open(keyboard_t *kb, const char *initial);
int  keyboard_handle(keyboard_t *kb, int pressed);   /* devuelve KB_* */
void keyboard_draw(const keyboard_t *kb, int x, int y, int w);
int  keyboard_height(void);

#endif
