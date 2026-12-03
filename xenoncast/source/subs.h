#ifndef XENONCAST_SUBS_H
#define XENONCAST_SUBS_H

/* Canales que sigues (sin cuenta de Google). Se guardan junto a la app
 * (xenoncast_canales.txt): id, nombre, foto y el ultimo video que ya viste. */
#define SUBS_MAX 40

void        subs_load(void);
int         subs_save(void);
int         subs_count(void);
int         subs_index(const char *channel_id);   /* -1 si no lo sigues */
const char *subs_id(int i);
const char *subs_name(int i);
const char *subs_avatar(int i);                   /* URL de la foto ("" si no hay) */
int         subs_has(const char *channel_id);
void        subs_add(const char *channel_id, const char *name, const char *avatar, const char *newest);
void        subs_remove(const char *channel_id);

/* Datos frescos del canal: nombre, foto y su video mas nuevo. */
void        subs_update(int i, const char *name, const char *avatar, const char *newest);
/* 1 si el canal subio algo que todavia no has mirado. */
int         subs_is_new(int i);
int         subs_any_new(void);
/* Marcar lo nuevo como visto (al abrir el canal en la lista). 1 si cambio. */
int         subs_mark_seen(int i);
/* Si video_id es lo mas nuevo de su canal, se da por visto. 1 si cambio. */
int         subs_saw_video(const char *channel_id, const char *video_id);

#endif
