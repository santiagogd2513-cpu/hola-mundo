#ifndef XENONCAST_PLAYER_H
#define XENONCAST_PLAYER_H

#include <stdint.h>

/*
 * Reproductor: FFmpeg (H.264 + AAC dentro de MP4) en un hilo propio, el
 * audio sale por la consola y su reloj marca cuando mostrar cada cuadro.
 */

typedef enum { PL_LOADING, PL_PLAYING, PL_PAUSED, PL_ENDED, PL_ERROR } pl_state;

/* De donde salen los bytes del MP4 (red o, en las pruebas de PC, un archivo). */
typedef struct {
	void *ctx;
	int     (*read)(void *ctx, uint8_t *buf, int len);   /* >0, 0 = fin, <0 = error */
	int64_t (*seek)(void *ctx, int64_t pos);
	int64_t (*size)(void *ctx);
} pl_source;

typedef struct player player_t;

/* audio: NULL si el audio viene dentro del mismo MP4 del video. */
player_t *player_open(pl_source video, const pl_source *audio, char *err, int errlen);
void      player_close(player_t *p);

/*
 * Llamar en cada vuelta del bucle principal. Si toca mostrar un cuadro nuevo
 * lo dibuja en (x, y, w, h) respetando la proporcion y devuelve 1.
 */
int       player_tick(player_t *p, int x, int y, int w, int h);
/* Vuelve a dibujar el ultimo cuadro (para repintar los controles encima). */
void      player_redraw(player_t *p, int x, int y, int w, int h);

void      player_toggle_pause(player_t *p);
void      player_seek_rel(player_t *p, double seconds);
void      player_seek_abs(player_t *p, double seconds);

pl_state  player_state(player_t *p);
const char *player_error(player_t *p);
double    player_time(player_t *p);       /* segundos */
double    player_duration(player_t *p);
int       player_buffering(player_t *p);  /* 1 = esperando datos */
void      player_video_size(player_t *p, int *w, int *h);

#endif
