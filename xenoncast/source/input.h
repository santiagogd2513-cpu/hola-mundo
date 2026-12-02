#ifndef XENONCAST_INPUT_H
#define XENONCAST_INPUT_H

enum {
	BTN_UP = 1 << 0, BTN_DOWN = 1 << 1, BTN_LEFT = 1 << 2, BTN_RIGHT = 1 << 3,
	BTN_A = 1 << 4, BTN_B = 1 << 5, BTN_X = 1 << 6, BTN_Y = 1 << 7,
	BTN_START = 1 << 8, BTN_BACK = 1 << 9, BTN_GUIDE = 1 << 10,
	BTN_LB = 1 << 11, BTN_RB = 1 << 12,
};

#define BTN_DIRS (BTN_UP | BTN_DOWN | BTN_LEFT | BTN_RIGHT)

#endif
