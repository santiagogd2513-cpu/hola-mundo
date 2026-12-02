#ifndef XENONCAST_VID_H
#define XENONCAST_VID_H

#include <stdint.h>

/*
 * Copia un cuadro YUV 4:2:0 (lo que entrega el decodificador H.264) a la
 * pantalla, convirtiendo a RGB y escalando para llenar (x, y, w, h) sin
 * deformarlo; lo que sobre queda en negro.
 */
void vid_blit_yuv420(const uint8_t *py, int ys, const uint8_t *pu, int us,
		     const uint8_t *pv, int vs, int sw, int sh,
		     int x, int y, int w, int h);

/* Oscurece un rectangulo (para que los controles se lean sobre el video). */
void vid_darken(int x, int y, int w, int h);

#endif
