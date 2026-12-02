#ifndef XENONCAST_GFX_HW_H
#define XENONCAST_GFX_HW_H

#include <stdint.h>
#include "gfx.h"

/* Lo unico que depende del hardware. Hay otra version para la vista previa en PC. */
uint32_t gfx_hw_native(color_t c);
void     gfx_hw_put(int x, int y, uint32_t native);   /* sin recorte */
/* Puntero a la fila y del area visible (x = 0), para copiar video rapido. */
uint32_t *gfx_hw_row(int y);

#endif
