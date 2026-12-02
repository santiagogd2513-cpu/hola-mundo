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

/* --- Diagnostico de reproduccion (fase 3a) --- */

typedef struct {
	char client[24];     /* nombre amigable del cliente */
	int ok;              /* 1 = entrego enlace y se pudo descargar */
	char detail[160];
} yt_probe_result;

int  yt_probe_count(void);
const char *yt_probe_name(int idx);
/* Pide el video haciendose pasar por el cliente idx y prueba la descarga. */
void yt_probe(const char *video_id, int idx, yt_probe_result *r);

/* --- Reproduccion (fase 3) --- */

typedef struct {
	char *url;            /* enlace directo al MP4 (malloc) */
	char headers[400];    /* cabeceras para bajarlo (User-Agent del cliente) */
	char client[24];      /* que cliente lo consiguio */
	int height;           /* 360, por ejemplo */
	char title[200];
	int length_s;
} yt_stream;

/*
 * Consigue un enlace de video+audio en un solo MP4 (H.264 + AAC), probando
 * los clientes en orden. Por ahora solo ese formato (YouTube lo da en 360p).
 */
int  yt_get_stream(const char *video_id, yt_stream *out, char *err, int errlen);
void yt_stream_free(yt_stream *s);

/* URL de la miniatura de 320x180. */
void yt_thumb_url(const char *id, char *out, int len);

#endif
