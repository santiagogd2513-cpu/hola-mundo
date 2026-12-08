#ifndef XENONCAST_APP_H
#define XENONCAST_APP_H

#include "yt.h"
#include "thumbs.h"
#include "keyboard.h"
#include "subs.h"

#define APP_VERSION "0.14.0"
#define APP_AUTHOR  "Santiago"

#define MAX_RESULTS 100

typedef struct {
	yt_video items[MAX_RESULTS];
	thumb_t thumbs[MAX_RESULTS];
	float progress[MAX_RESULTS];   /* historial: cuanto se vio (0..1), 0 = nada */
	char cont[4096];               /* marca para pedir mas resultados ("" = no hay) */
	int count, sel, scroll;
	char title[96];
	char subtitle[96];
	char error[160];
	int loaded;
} results_t;

enum { SEC_HOME, SEC_SEARCH, SEC_MUSIC, SEC_SUBS, SEC_HISTORY, SEC_SETTINGS, SEC_COUNT };
enum { ZONE_MENU, ZONE_CONTENT };

enum {
	SET_QUALITY, SET_DISPLAY, SET_MARGIN, SET_REGION, SET_AUTOPLAY,
	SET_REMOTE, SET_CLEAR_HIST, SET_CLEAR_WATCH, SET_PLAYTEST, SET_TEST, SET_COUNT
};

typedef struct {
	int section, zone;
	results_t home, search, history, subs, channel;

	/* Musica: buscador propio, solo canciones; suena solo el audio */
	results_t music;
	char music_query[128];
	int music_box_focus;
	int music_songs;               /* 1 = canciones, 0 = videos musicales */
	int kb_section;                /* para que seccion es el teclado */

	/* Suscripciones: a la izquierda la lista de canales ("Todos" arriba),
	 * a la derecha los videos del que este elegido. */
	results_t subs_one;            /* videos de un solo canal */
	int subs_focus;                /* 0 = lista de canales, 1 = videos */
	int subs_list_sel;             /* 0 = Todos, 1.. = canal (indice + 1) */
	int subs_list_scroll;
	int subs_view;                 /* lo que se ve: 0 = Todos, k = canal k-1 */
	thumb_t avatars[SUBS_MAX];     /* fotos de los canales */

	/* Control desde el celular */
	int remote_open;        /* pantalla con el QR y el codigo */
	int remote_clients;     /* celulares conectados */
	char remote_err[120];   /* si el servidor no pudo arrancar */

	/* Pagina de un canal (se abre encima de la seccion actual) */
	int chan_open;
	char chan_id[32];
	char chan_name[96];
	char chan_avatar[320];
	int search_box_focus;
	int kb_open;
	keyboard_t kb;
	int set_sel;
	char toast[200];
	int net_ok;
	char net_status[64];

	/* Diagnostico de reproduccion (fase 3a) */
	int diag_open;
	char diag_title[200];
	char diag_video[16];
	yt_probe_result diag[8];
	int diag_count;
} app_t;

/* Lo que muestran los controles del reproductor. */
enum { PF_BAR, PF_REW, PF_PLAY, PF_FWD };   /* que control tiene el foco */

typedef struct {
	const char *title;
	const char *channel;
	const char *info;       /* "480p · 512 KB/s" */
	double time, duration;
	double buffered;        /* hasta donde ya esta bajado (segundos) */
	int paused, buffering, ended;
	const char *error;      /* NULL si no hay */
	const char *next_title; /* reproduccion automatica: lo que sigue */
	const char *notice;     /* aviso corto bajo el titulo ("Seguimos desde 3:21") */
	int countdown;          /* segundos para pasar al siguiente */
	int minimal;            /* solo el aviso del centro (cargando), sin controles */
	int stalled;            /* lleva mucho sin llegar ningun cuadro */

	int focus;              /* PF_* */
	int scrubbing;          /* eligiendo un momento en la barra */
	double scrub_time;

	/* Panel de recomendados (flecha abajo) */
	int panel_open;
	int related_state;      /* 0 cargando, 1 listo, -1 fallo */
	const yt_video *related;
	const thumb_t *related_thumbs;
	int related_count, related_sel;
} player_ui;

/* ui.c */
void ui_draw_player_overlay(const player_ui *u);
/* Fondo de "sonando ahora" (musica: no hay video que mostrar). */
void ui_draw_music_screen(const thumb_t *thumb);
/* Pantalla de carga al abrir un video (step 0-2, frame para animar). */
void ui_draw_video_loading(const char *title, const char *channel, const thumb_t *thumb,
			   const char *step_text, int step, int frame);
void ui_draw(const app_t *a);
void ui_draw_loading(const app_t *a, const char *msg);
void ui_draw_splash(const char *msg, const char *detail);
int  ui_grid_cols(const app_t *a);
int  ui_grid_rows(const app_t *a);
int  ui_grid_first_row(const app_t *a, const results_t *r);
int  ui_subs_list_rows(const app_t *a);   /* canales que caben en la lista */

#endif
