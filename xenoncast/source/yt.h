#ifndef XENONCAST_YT_H
#define XENONCAST_YT_H

typedef struct {
	char id[16];
	char title[200];
	char channel[96];
	char length[16];     /* "14:15" o "" si es en vivo */
	char views[48];
	char published[48];
	char channel_id[32]; /* "UC..." (para abrir el canal); "" si no vino */
} yt_video;

/*
 * Busca videos con la API interna de YouTube (cliente movil).
 * hl = idioma ("es"), gl = pais ("CO"). Devuelve cuantos encontro o -1.
 * next: la marca para pedir la pagina siguiente ("" si no hay), o NULL.
 */
int yt_search(const char *query, const char *hl, const char *gl,
	      yt_video *out, int max, char *next, int nextlen, char *err, int errlen);
/* La pagina siguiente de una busqueda. next: la marca para la otra ("" si
 * no hay mas). Puede ser la misma memoria que token. */
int yt_search_more(const char *token, const char *hl, const char *gl,
		   yt_video *out, int max, char *next, int nextlen, char *err, int errlen);

/* Videos de un canal, del mas nuevo al mas viejo. name: el nombre del canal.
 * avatar: URL de su foto pequeña (o NULL). next: marca para la pagina
 * siguiente (o NULL). Devuelve cuantos o -1. */
int yt_channel(const char *channel_id, const char *hl, const char *gl, yt_video *out, int max,
	       char *name, int namelen, char *avatar, int avatarlen,
	       char *next, int nextlen, char *err, int errlen);
int yt_channel_more(const char *token, const char *hl, const char *gl, yt_video *out, int max,
		    char *next, int nextlen, char *err, int errlen);
/* "hace 3 dias" -> segundos aproximados (para ordenar); muy grande si no se entiende. */
long yt_age_seconds(const char *published);

/* Musica: busca en YouTube Music solo canciones (o, si no las da, videos
 * musicales). songs: 1 si son canciones. next: pagina siguiente. */
int yt_music_search(const char *query, const char *hl, const char *gl, yt_video *out, int max,
		    char *next, int nextlen, int *songs, char *err, int errlen);
int yt_music_more(const char *token, const char *hl, const char *gl, yt_video *out, int max,
		  char *next, int nextlen, char *err, int errlen);

/* Videos relacionados con video_id ("que ver despues"). Devuelve cuantos o -1. */
int yt_related(const char *video_id, const char *hl, const char *gl,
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
	char *url;            /* video (o video+audio si audio_url es NULL), malloc */
	char *audio_url;      /* audio aparte (480p/720p), malloc; NULL si va junto */
	int itag, audio_itag; /* formato de YouTube de cada uno (para renovar enlaces) */
	int client;           /* que cliente los consiguio (indice interno) */
	char headers[400];    /* cabeceras para bajarlos (User-Agent del cliente) */
	char client_name[24];
	int height;           /* 360, 480, 720... */
	int fps;
	char title[200];
	int length_s;
} yt_stream;

/*
 * Consigue los enlaces para reproducir con calidad maxima max_height
 * (max_height < 0: solo el audio, para la seccion de musica):
 * hasta 360p usa el MP4 con video y audio juntos; por encima, video H.264
 * y audio AAC por separado. Prueba los clientes en orden.
 */
int  yt_get_stream(const char *video_id, int max_height, yt_stream *out, char *err, int errlen);
/* Pide de nuevo el enlace de un formato (los de YouTube caducan). malloc. */
char *yt_refresh_url(const char *video_id, int client, int itag);
void yt_stream_free(yt_stream *s);

/* URL de la miniatura de 320x180. */
void yt_thumb_url(const char *id, char *out, int len);

#endif
