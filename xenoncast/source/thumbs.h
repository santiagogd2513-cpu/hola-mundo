#ifndef XENONCAST_THUMBS_H
#define XENONCAST_THUMBS_H

typedef struct {
	int state;            /* 0 = sin cargar, 1 = lista, -1 = fallo */
	int w, h;
	unsigned char *rgb;   /* w*h*3 */
} thumb_t;

/* Baja y decodifica la miniatura (JPEG) del video. */
int  thumb_load(const char *video_id, thumb_t *t);
void thumb_free(thumb_t *t);

#endif
