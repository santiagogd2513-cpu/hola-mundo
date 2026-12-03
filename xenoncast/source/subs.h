#ifndef XENONCAST_SUBS_H
#define XENONCAST_SUBS_H

/* Canales que sigues (sin cuenta de Google). Se guardan junto a la app
 * (xenoncast_canales.txt). */
#define SUBS_MAX 40

void        subs_load(void);
int         subs_save(void);
int         subs_count(void);
const char *subs_id(int i);
const char *subs_name(int i);
int         subs_has(const char *channel_id);
void        subs_add(const char *channel_id, const char *name);
void        subs_remove(const char *channel_id);

#endif
