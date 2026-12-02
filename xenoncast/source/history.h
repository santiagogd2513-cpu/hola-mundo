#ifndef XENONCAST_HISTORY_H
#define XENONCAST_HISTORY_H

/* Busquedas recientes, la mas nueva primero. Se guardan junto a la app
 * (xenoncast_busquedas.txt). */
#define HIST_MAX 12

void        hist_load(void);
int         hist_save(void);
int         hist_count(void);
const char *hist_get(int i);
void        hist_add(const char *query);   /* la sube al principio, sin repetir */
void        hist_remove(int i);
void        hist_clear(void);

#endif
