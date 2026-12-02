#ifndef NOCHETV_YT_H
#define NOCHETV_YT_H

typedef struct {
	char id[16];
	char title[200];
	char channel[96];
	char length[16];     /* "14:15" o "" si es en vivo */
	char views[48];
	char published[48];
} yt_video;

/*
 * Busca videos con la API interna de YouTube (cliente movil).
 * hl = idioma ("es"), gl = pais ("CO"). Devuelve cuantos encontro o -1.
 */
int yt_search(const char *query, const char *hl, const char *gl,
	      yt_video *out, int max, char *err, int errlen);

/* URL de la miniatura de 320x180. */
void yt_thumb_url(const char *id, char *out, int len);

#endif
