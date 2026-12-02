#ifndef NOCHETV_PLATFORM_H
#define NOCHETV_PLATFORM_H

#include <stdint.h>

/*
 * Lo que depende de la consola (pantalla, mando, tiempo) vive detras de
 * estas funciones. La version para la Xbox 360 esta en source/xsdk/.
 */

/* Abre la GPU y la pantalla. 0 = ok; si falla, deja el motivo en err. */
int      plat_init(char *err, int errlen);
void     plat_shutdown(void);

/* Botones apretados ahora mismo en cualquier mando (mascara BTN_* de input.h). */
int      plat_buttons(void);

uint64_t plat_ms(void);          /* milisegundos desde algun momento fijo */
void     plat_sleep_ms(int ms);

/* Escribe una linea en el registro de la app (nochetv360.log junto al .xex). */
void     plat_log(const char *fmt, ...) __attribute__((format(printf, 1, 2)));

#endif
