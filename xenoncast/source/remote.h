#ifndef XENONCAST_REMOTE_H
#define XENONCAST_REMOTE_H

#include "yt.h"

/*
 * Control desde el celular: un mini servidor web dentro de XenonCast.
 * El celular abre http://<ip de la Xbox>:8360, escribe el codigo de 4
 * numeros que muestra la tele y desde ahi manda ordenes.
 */
#define REMOTE_PORT 8360

int         remote_start(char *err, int errlen);
int         remote_running(void);
const char *remote_code(void);        /* codigo de emparejamiento, "4821" */
int         remote_clients(void);     /* celulares activos (ultimos 30 s) */

/* Ordenes que llegan del celular (las ejecuta el hilo principal). */
enum { RC_NONE, RC_PLAY, RC_TOGGLE, RC_REW, RC_FWD, RC_SEEK, RC_STOP };
typedef struct {
	int type;
	yt_video video;   /* RC_PLAY */
	double t;         /* RC_SEEK: segundos */
} remote_cmd;
int remote_poll(remote_cmd *out);     /* 1 si saco una orden */

/* Lo que el celular muestra en "Ahora en la tele". */
#define REMOTE_RELATED 8
typedef struct {
	int active;                 /* 1 = hay un video abierto */
	int paused;
	double time, duration;
	yt_video video;
	int related_count;
	yt_video related[REMOTE_RELATED];
} remote_state;
void remote_publish(const remote_state *s);

#endif
