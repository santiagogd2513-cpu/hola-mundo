#ifndef XENONCAST_WATCHED_H
#define XENONCAST_WATCHED_H

#include "yt.h"

/* Historial de videos vistos (el mas reciente primero) con la posicion en
 * que se dejo cada uno. Se guarda junto a la app (xenoncast_historial.txt). */
#define WATCH_MAX 40

typedef struct {
	yt_video v;
	int pos;   /* segundos donde se dejo */
	int dur;   /* duracion en segundos (0 si no se sabe) */
} watch_entry;

void               watch_load(void);
int                watch_save(void);
int                watch_count(void);
const watch_entry *watch_get(int i);
/* Anota (o actualiza y sube al principio) un video visto hasta pos. */
void               watch_record(const yt_video *v, int pos, int dur);
/* Donde se dejo un video; -1 si no esta en el historial. */
int                watch_position(const char *id, int *dur);
void               watch_remove(int i);
void               watch_clear(void);

#endif
