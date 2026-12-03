#ifndef XENONCAST_PLATFORM_H
#define XENONCAST_PLATFORM_H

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

/* 1 si la Guia de la Xbox (o un dialogo del sistema) esta abierta. Mientras
 * lo este, hay que seguir presentando cuadros: el sistema la dibuja encima
 * de los cuadros de la app. */
int      plat_system_ui_open(void);

/* Mueve el hilo que la llama a un hilo de hardware (0-5 en la consola). */
void     plat_thread_place(int hw_thread);
/* Mientras esta activo, los hilos nuevos (p. ej. los de FFmpeg) se reparten
 * entre los nucleos libres en vez de quedarse todos en el mismo. */
void     plat_spread_threads(int on);

/* --- Audio: 48 kHz, estereo, floats intercalados (L, R, L, R...) --- */
#define PLAT_AUDIO_RATE 48000
int      plat_audio_open(void);
void     plat_audio_close(void);
/* Encola hasta frames muestras estereo; devuelve cuantas acepto (0 si esta lleno). */
int      plat_audio_write(const float *lr, int frames);
int      plat_audio_space(void);             /* muestras estereo libres */
int64_t  plat_audio_played(void);            /* muestras que ya sonaron */
void     plat_audio_flush(void);             /* descarta lo encolado */
void     plat_audio_pause(int paused);

/* Escribe una linea en el registro de la app (xenoncast.log junto al .xex). */
void     plat_log(const char *fmt, ...) __attribute__((format(printf, 1, 2)));

#endif
