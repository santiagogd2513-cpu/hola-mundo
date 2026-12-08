/*
 * XenonCast (antes NocheTV 360) - hecho con xsdk
 * Un .xex que corre sobre el sistema normal de la consola: usa su red
 * (Wi-Fi o cable), busca en YouTube, muestra miniaturas, tiene Ajustes y el
 * diagnostico de reproduccion de la fase 3.
 */
#include <pthread.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "platform.h"
#include "gfx.h"
#include "input.h"
#include "net.h"
#include "tls.h"
#include "http.h"
#include "config.h"
#include "app.h"
#include "stream.h"
#include "player.h"
#include "history.h"
#include "watched.h"
#include "subs.h"
#include "remote.h"

static app_t app;
static int history_dirty = 1;   /* rehacer la lista de Historial al mostrarla */
static int subs_dirty = 1;      /* volver a pedir lo nuevo de los canales seguidos */
static int quit_armed;   /* Back en el menu: una vez avisa, dos veces sale */

/* --- Estado de red ---------------------------------------------------- */

static void update_net_status(void)
{
	if (net_is_up()) {
		char ip[24];
		net_ip_string(ip, sizeof(ip));
		snprintf(app.net_status, sizeof(app.net_status), "Conectado · %s", ip);
		app.net_ok = 1;
	} else {
		snprintf(app.net_status, sizeof(app.net_status), "Sin conexión");
		app.net_ok = 0;
	}
}

/* --- Resultados ------------------------------------------------------- */

static void results_clear(results_t *r)
{
	for (int i = 0; i < MAX_RESULTS; i++) {
		thumb_free(&r->thumbs[i]);
		r->progress[i] = 0;
	}
	r->count = r->sel = r->scroll = 0;
	r->error[0] = 0;
	r->cont[0] = 0;
	r->loaded = 0;
}

static void load_results(results_t *r, const char *query)
{
	char err[160];
	results_clear(r);
	r->loaded = 1;
	if (!net_is_up()) {
		snprintf(r->error, sizeof(r->error),
			 "La consola no tiene internet. Revisa la conexión (Wi-Fi o cable) en "
			 "los ajustes de red de la Xbox y vuelve a abrir la app.");
		return;
	}
	ui_draw_loading(&app, "Buscando videos...");
	int n = yt_search(query, "es", config_region_code(), r->items, MAX_RESULTS,
			  r->cont, sizeof(r->cont), err, sizeof(err));
	if (n < 0) {
		snprintf(r->error, sizeof(r->error), "%s", err);
		return;
	}
	r->count = n;
}

static void load_home(void)
{
	char q[96];
	snprintf(q, sizeof(q), "tendencias %s", config_region_name());
	snprintf(app.home.title, sizeof(app.home.title), "Inicio");
	snprintf(app.home.subtitle, sizeof(app.home.subtitle), "Populares en %s",
		 config_region_name());
	load_results(&app.home, q);
}

/* Musica: busqueda propia en YouTube Music. */
static void do_music_search(const char *q)
{
	char err[160];
	results_t *r = &app.music;
	snprintf(app.music_query, sizeof(app.music_query), "%s", q);
	hist_add(q);
	hist_save();
	results_clear(r);
	r->loaded = 1;
	if (!net_is_up()) {
		snprintf(r->error, sizeof(r->error), "Sin red: revisa la conexión de la consola.");
		return;
	}
	ui_draw_loading(&app, "Buscando música...");
	int songs = 0;
	int n = yt_music_search(q, "es", config_region_code(), r->items, 40, r->cont, sizeof(r->cont),
				&songs, err, sizeof(err));
	if (n < 0) {
		snprintf(r->error, sizeof(r->error), "%s", err);
		return;
	}
	r->count = n;
	app.music_songs = songs;
	snprintf(r->subtitle, sizeof(r->subtitle), "%d %s para \"%.50s\"", n,
		 songs ? "canciones" : "resultados de música", q);
	app.music_box_focus = n == 0;
}

static void do_search(const char *q)
{
	snprintf(cfg.last_query, sizeof(cfg.last_query), "%s", q);
	config_save();
	hist_add(q);
	hist_save();
	load_results(&app.search, q);
	snprintf(app.search.subtitle, sizeof(app.search.subtitle),
		 "%d resultados para \"%s\"", app.search.count, q);
	app.search_box_focus = app.search.count == 0;
}

/* Pide la pagina siguiente de una lista y la agrega al final (sin repetir). */
static void load_more(results_t *r)
{
	char err[160];
	static yt_video page[40];
	if (!r->cont[0] || r->count >= MAX_RESULTS || !net_is_up()) return;
	ui_draw_loading(&app, "Cargando más videos...");
	int n = r == &app.music
		? yt_music_more(r->cont, "es", config_region_code(), page, 30, r->cont, sizeof(r->cont), err, sizeof(err))
		: (r == &app.channel || r == &app.subs_one)
		? yt_channel_more(r->cont, "es", config_region_code(), page, 30, r->cont, sizeof(r->cont), err, sizeof(err))
		: yt_search_more(r->cont, "es", config_region_code(), page, 30, r->cont, sizeof(r->cont), err, sizeof(err));
	if (n < 0) {
		plat_log("xenoncast: mas resultados: %s", err);
		snprintf(app.toast, sizeof(app.toast), "No se pudieron cargar más videos");
		return;
	}
	int added = 0;
	for (int i = 0; i < n && r->count < MAX_RESULTS; i++) {
		int dup = 0;
		for (int k = 0; k < r->count && !dup; k++)
			dup = !strcmp(r->items[k].id, page[i].id);
		if (dup) continue;
		r->items[r->count] = page[i];
		thumb_free(&r->thumbs[r->count]);
		r->progress[r->count] = 0;
		r->count++;
		added++;
	}
	if (r->count >= MAX_RESULTS || added == 0) r->cont[0] = 0;   /* tope, o ya no da nada nuevo */
	if (r == &app.music)
		snprintf(app.music.subtitle, sizeof(app.music.subtitle), "%d %s para \"%.60s\"", r->count,
			 app.music_songs ? "canciones" : "resultados de música", app.music_query);
	if (r == &app.search)
		snprintf(app.search.subtitle, sizeof(app.search.subtitle),
			 "%d resultados para \"%.60s\"", r->count, cfg.last_query);
}

/* --- Canales y suscripciones ------------------------------------------- */

static void open_channel_id(const char *id, const char *name)
{
	char err[160], chname[96];
	results_t *r = &app.channel;
	snprintf(app.chan_id, sizeof(app.chan_id), "%s", id);
	snprintf(app.chan_name, sizeof(app.chan_name), "%s", name ? name : "");
	app.chan_open = 1;
	results_clear(r);
	r->loaded = 1;
	if (!net_is_up()) {
		snprintf(r->error, sizeof(r->error), "Sin red: revisa la conexión de la consola.");
		return;
	}
	ui_draw_loading(&app, "Abriendo el canal...");
	chname[0] = 0;
	app.chan_avatar[0] = 0;
	int n = yt_channel(id, "es", config_region_code(), r->items, MAX_RESULTS, chname, sizeof(chname),
			   app.chan_avatar, sizeof(app.chan_avatar), r->cont, sizeof(r->cont), err, sizeof(err));
	if (n < 0) {
		snprintf(r->error, sizeof(r->error), "%s", err);
		return;
	}
	r->count = n;
	if (chname[0]) snprintf(app.chan_name, sizeof(app.chan_name), "%s", chname);
}

static void open_channel(const yt_video *v)
{
	if (!v->channel_id[0]) {
		snprintf(app.toast, sizeof(app.toast), "Este video no trae el enlace a su canal");
		return;
	}
	open_channel_id(v->channel_id, v->channel);
}

static void close_channel(void)
{
	app.chan_open = 0;
	results_clear(&app.channel);
}

static void toggle_follow(void)
{
	if (!app.chan_id[0]) return;
	if (subs_has(app.chan_id)) {
		subs_remove(app.chan_id);
		snprintf(app.toast, sizeof(app.toast), "Dejaste de seguir a %.80s", app.chan_name);
	} else if (subs_count() >= SUBS_MAX) {
		snprintf(app.toast, sizeof(app.toast), "Ya sigues %d canales, el máximo", SUBS_MAX);
		return;
	} else {
		subs_add(app.chan_id, app.chan_name, app.chan_avatar,
			 app.channel.count ? app.channel.items[0].id : "");
		snprintf(app.toast, sizeof(app.toast), "Ahora sigues a %.80s", app.chan_name);
	}
	subs_save();
	subs_dirty = 1;
}

/* Lo nuevo de los canales seguidos, mezclado del mas reciente al mas viejo. */
#define SUBS_PER_CHANNEL 8
static void load_subs(void)
{
	static yt_video all[SUBS_MAX * SUBS_PER_CHANNEL];
	static yt_video page[30];
	static long age[SUBS_MAX * SUBS_PER_CHANNEL];
	char err[160], msg[96];
	results_t *r = &app.subs;
	int total = 0, failed = 0;

	results_clear(r);
	results_clear(&app.subs_one);
	for (int i = 0; i < SUBS_MAX; i++) thumb_free(&app.avatars[i]);   /* la lista pudo cambiar */
	app.subs_view = 0;
	if (app.subs_list_sel > subs_count()) app.subs_list_sel = 0;
	app.subs_list_scroll = 0;
	r->loaded = 1;
	subs_dirty = 0;
	if (!net_is_up()) {
		snprintf(r->error, sizeof(r->error), "Sin red: revisa la conexión de la consola.");
		return;
	}
	for (int i = 0; i < subs_count(); i++) {
		snprintf(msg, sizeof(msg), "Actualizando suscripciones (%d de %d)...", i + 1, subs_count());
		ui_draw_loading(&app, msg);
		char name[96], avatar[320] = "";
		snprintf(name, sizeof(name), "%s", subs_name(i));
		int n = yt_channel(subs_id(i), "es", config_region_code(), page, 30, name, sizeof(name),
				   avatar, sizeof(avatar), NULL, 0, err, sizeof(err));
		if (n < 0) { failed++; plat_log("xenoncast: canal %s: %s", subs_id(i), err); continue; }
		subs_update(i, name, avatar, n > 0 ? page[0].id : "");
		for (int k = 0; k < n && k < SUBS_PER_CHANNEL; k++) {
			all[total] = page[k];
			age[total] = yt_age_seconds(page[k].published);
			total++;
		}
	}
	/* ordenar por antiguedad (insercion: son pocos) */
	for (int i = 1; i < total; i++) {
		yt_video v = all[i];
		long a = age[i];
		int j = i - 1;
		while (j >= 0 && age[j] > a) { all[j + 1] = all[j]; age[j + 1] = age[j]; j--; }
		all[j + 1] = v;
		age[j + 1] = a;
	}
	r->count = total < MAX_RESULTS ? total : MAX_RESULTS;
	memcpy(r->items, all, sizeof(yt_video) * r->count);
	subs_save();   /* fotos y nombres al dia */
	if (failed && total == 0)
		snprintf(r->error, sizeof(r->error), "No se pudieron cargar tus canales. Pulsa X para reintentar.");
	else if (failed)
		snprintf(app.toast, sizeof(app.toast), "%d canales no respondieron", failed);
}

/* Los videos de un solo canal de la lista, del mas nuevo al mas viejo. */
static void load_subs_one(int i)
{
	char err[160], name[96], avatar[320] = "";
	results_t *r = &app.subs_one;
	results_clear(r);
	r->loaded = 1;
	app.subs_view = i + 1;
	if (subs_mark_seen(i)) subs_save();
	if (!net_is_up()) {
		snprintf(r->error, sizeof(r->error), "Sin red: revisa la conexión de la consola.");
		return;
	}
	char msg[140];
	snprintf(msg, sizeof(msg), "Cargando los videos de %.90s...", subs_name(i));
	ui_draw_loading(&app, msg);
	snprintf(name, sizeof(name), "%s", subs_name(i));
	int n = yt_channel(subs_id(i), "es", config_region_code(), r->items, MAX_RESULTS, name, sizeof(name),
			   avatar, sizeof(avatar), r->cont, sizeof(r->cont), err, sizeof(err));
	if (n < 0) {
		snprintf(r->error, sizeof(r->error), "%s", err);
		return;
	}
	r->count = n;
	subs_update(i, name, avatar, n > 0 ? r->items[0].id : "");
}

/* Rehace la lista de Historial desde lo guardado. */
static void rebuild_history(void)
{
	results_t *r = &app.history;
	results_clear(r);
	r->loaded = 1;
	r->count = watch_count() < MAX_RESULTS ? watch_count() : MAX_RESULTS;
	for (int i = 0; i < r->count; i++) {
		const watch_entry *e = watch_get(i);
		r->items[i] = e->v;
		r->progress[i] = e->dur > 0 ? (float)e->pos / e->dur : 0;
		if (r->progress[i] > 0 && r->progress[i] < 0.02f) r->progress[i] = 0.02f;
	}
	history_dirty = 0;
}

/* Carga una miniatura pendiente que este en pantalla. 1 si cargo algo. */
static int load_next_thumb(void)
{
	results_t *r = NULL;
	if (app.diag_open) return 0;
	if (app.section == SEC_HOME) r = &app.home;
	else if (app.section == SEC_SEARCH && !app.kb_open) r = &app.search;
	else if (app.section == SEC_MUSIC && !app.kb_open) r = &app.music;
	else if (app.section == SEC_HISTORY) r = &app.history;
	else if (app.section == SEC_SUBS) {
		/* primero las fotos de la lista de canales */
		if (!app.chan_open)
			for (int i = 0; i < subs_count(); i++)
				if (app.avatars[i].state == 0 && subs_avatar(i)[0]) {
					thumb_load_url(subs_avatar(i), &app.avatars[i]);
					return 1;
				}
		r = app.subs_view ? &app.subs_one : &app.subs;
	}
	if (app.chan_open) r = &app.channel;
	if (!r || !r->count) return 0;

	int cols = ui_grid_cols(&app), rows = ui_grid_rows(&app);
	int first = ui_grid_first_row(&app, r) * cols;
	int last = first + (rows + 1) * cols;   /* una fila extra de adelanto */
	for (int i = first; i < r->count && i < last; i++) {
		if (r->thumbs[i].state == 0) {
			thumb_load(r->items[i].id, &r->thumbs[i]);
			return 1;
		}
	}
	return 0;
}

/* --- Diagnostico de reproduccion (fase 3a) --- */

#define DIAG_DEFAULT_VIDEO "jNQXAC9IVRw"   /* "Me at the zoo": siempre disponible */

static void run_diag(void)
{
	char msg[96];
	app.diag_open = 1;
	app.diag_count = 0;
	if (!net_is_up()) {
		snprintf(app.toast, sizeof(app.toast), "Sin red: revisa la conexión de la consola");
		app.diag_open = 0;
		return;
	}
	int n = yt_probe_count();
	if (n > (int)(sizeof(app.diag) / sizeof(app.diag[0])))
		n = sizeof(app.diag) / sizeof(app.diag[0]);
	for (int i = 0; i < n; i++) {
		snprintf(msg, sizeof(msg), "Probando cliente %s (%d de %d)...", yt_probe_name(i), i + 1, n);
		ui_draw_loading(&app, msg);
		yt_probe(app.diag_video, i, &app.diag[i]);
		app.diag_count = i + 1;
	}
}

static void open_diag(const char *video_id, const char *title)
{
	snprintf(app.diag_video, sizeof(app.diag_video), "%s", video_id);
	snprintf(app.diag_title, sizeof(app.diag_title), "Video: %.180s", title);
	run_diag();
}

/* --- Reproduccion (fase 3) -------------------------------------------- */

static int src_read(void *c, uint8_t *b, int n) { return stream_read(c, b, n); }
static int64_t src_seek(void *c, int64_t pos) { return stream_seek(c, pos); }
static int64_t src_size(void *c) { return stream_size(c); }

/* Para renovar un enlace caducado: que video, que cliente y que formato. */
struct refresh_ctx { char video_id[16]; int client; int itag; };

static char *refresh_url(void *ctx)
{
	struct refresh_ctx *r = ctx;
	return yt_refresh_url(r->video_id, r->client, r->itag);
}

enum { PLAY_BACK, PLAY_NEXT, PLAY_PICK };

/*
 * Abrir un video tarda unos segundos (pedir el enlace a YouTube, conectarse,
 * leer el inicio del MP4). Eso lo hace un hilo aparte mientras la pantalla
 * de carga se anima, para que no parezca que la app se congelo.
 */
struct open_job {
	const yt_video *v;
	int quality;
	yt_stream ys;
	stream_t *sv, *sa;
	player_t *pl;
	struct refresh_ctx rv, ra;
	char err[160];
	volatile int stage;     /* 0 enlace, 1 conectar, 2 preparar */
	volatile int done;
	int ok;
};

static void *open_worker(void *arg)
{
	struct open_job *j = arg;
	plat_thread_place(1);
	if (yt_get_stream(j->v->id, j->quality, &j->ys, j->err, sizeof(j->err)) != 0) {
		plat_log("xenoncast: sin enlace para %s: %s", j->v->id, j->err);
		goto out;
	}
	plat_log("xenoncast: %s -> %dp%d via %s%s", j->v->id, j->ys.height, j->ys.fps, j->ys.client_name,
		 j->ys.audio_url ? " (audio aparte)" : "");
	j->rv = (struct refresh_ctx){ "", j->ys.client, j->ys.itag };
	j->ra = (struct refresh_ctx){ "", j->ys.client, j->ys.audio_itag };
	snprintf(j->rv.video_id, sizeof(j->rv.video_id), "%s", j->v->id);
	snprintf(j->ra.video_id, sizeof(j->ra.video_id), "%s", j->v->id);

	j->stage = 1;
	j->sv = stream_open(j->ys.url, j->ys.headers, j->err, sizeof(j->err));
	if (j->sv && j->ys.audio_url) {
		j->sa = stream_open(j->ys.audio_url, j->ys.headers, j->err, sizeof(j->err));
		if (!j->sa) { stream_close(j->sv); j->sv = NULL; }
	}
	if (!j->sv) {
		plat_log("xenoncast: stream_open: %s", j->err);
		goto out;
	}
	stream_set_refresh(j->sv, refresh_url, &j->rv);
	if (j->sa) stream_set_refresh(j->sa, refresh_url, &j->ra);

	j->stage = 2;
	pl_source srcv = { j->sv, src_read, src_seek, src_size };
	pl_source srca = { j->sa, src_read, src_seek, src_size };
	j->pl = player_open(srcv, j->sa ? &srca : NULL, j->err, sizeof(j->err));
	if (!j->pl) {
		plat_log("xenoncast: player_open: %s", j->err);
		goto out;
	}
	j->ok = 1;
out:
	j->done = 1;
	return NULL;
}

static void job_free(struct open_job *j)
{
	if (j->pl) player_close(j->pl);
	if (j->sv) stream_close(j->sv);
	if (j->sa) stream_close(j->sa);
	yt_stream_free(&j->ys);
	free(j);
}

/* --- Recomendados (en segundo plano) --- */

#define MAX_RELATED 12

struct related_job {
	char id[16];
	yt_video items[MAX_RELATED];
	thumb_t thumbs[MAX_RELATED];
	int count;
	int state;            /* 0 cargando, 1 listo, -1 fallo */
	int stop;
	int started;
	pthread_t th;
	pthread_mutex_t lock;
};

static void *related_worker(void *arg)
{
	struct related_job *j = arg;
	char err[160];
	yt_video tmp[MAX_RELATED];
	plat_thread_place(1);
	int n = yt_related(j->id, "es", config_region_code(), tmp, MAX_RELATED, err, sizeof(err));
	pthread_mutex_lock(&j->lock);
	if (n < 0) {
		j->state = -1;
		plat_log("xenoncast: recomendados: %s", err);
	} else {
		memcpy(j->items, tmp, sizeof(yt_video) * n);
		j->count = n;
		j->state = 1;
	}
	pthread_mutex_unlock(&j->lock);
	for (int i = 0; i < n && !j->stop; i++) {
		thumb_t t = { 0 };
		thumb_load(tmp[i].id, &t);
		pthread_mutex_lock(&j->lock);
		j->thumbs[i] = t;   /* se publica entera, ya cargada */
		pthread_mutex_unlock(&j->lock);
	}
	return NULL;
}

static struct related_job *related_start(const char *id)
{
	struct related_job *j = calloc(1, sizeof(*j));
	snprintf(j->id, sizeof(j->id), "%s", id);
	pthread_mutex_init(&j->lock, NULL);
	if (pthread_create(&j->th, NULL, related_worker, j) == 0) j->started = 1;
	else j->state = -1;
	return j;
}

/* Copia el recomendado i (y su miniatura) para reproducirlo despues. */
static void related_pick(struct related_job *j, int i, yt_video *out, thumb_t *out_thumb)
{
	pthread_mutex_lock(&j->lock);
	*out = j->items[i];
	memset(out_thumb, 0, sizeof(*out_thumb));
	if (j->thumbs[i].state == 1) {
		size_t sz = (size_t)j->thumbs[i].w * j->thumbs[i].h * 3;
		out_thumb->rgb = malloc(sz);
		if (out_thumb->rgb) {
			memcpy(out_thumb->rgb, j->thumbs[i].rgb, sz);
			out_thumb->w = j->thumbs[i].w;
			out_thumb->h = j->thumbs[i].h;
			out_thumb->state = 1;
		}
	}
	pthread_mutex_unlock(&j->lock);
}

static void related_stop(struct related_job *j)
{
	j->stop = 1;
	if (j->started) pthread_join(j->th, NULL);
	for (int i = 0; i < MAX_RELATED; i++) thumb_free(&j->thumbs[i]);
	pthread_mutex_destroy(&j->lock);
	free(j);
}

/* Reproduce un video. next: el que sigue en la lista (o NULL). Si se elige un
 * recomendado, queda en out_pick/out_thumb y devuelve PLAY_PICK. */
/* 1 mientras suena algo de la seccion Musica: se baja solo el audio. */
static int music_mode;

static int play_video(const yt_video *v, const thumb_t *thumb, const yt_video *next,
		      yt_video *out_pick, thumb_t *out_thumb)
{
	if (!net_is_up()) {
		snprintf(app.toast, sizeof(app.toast), "Sin red: revisa la conexión de la consola");
		return PLAY_BACK;
	}
	struct open_job *job = calloc(1, sizeof(*job));
	if (!job) return PLAY_BACK;
	job->v = v;
	job->quality = music_mode ? -1 : config_quality_height();

	pthread_t th;
	if (pthread_create(&th, NULL, open_worker, job) != 0) {
		free(job);
		return PLAY_BACK;
	}

	/* Pantalla de carga animada; B cancela. */
	static const char *const steps[] = {
		"Buscando el video en YouTube", "Conectando con el servidor de video", "Preparando la reproducción",
	};
	int cancelled = 0, lprev = plat_buttons(), frame = 0;
	while (!job->done) {
		int now = plat_buttons();
		if ((now & ~lprev) & (BTN_B | BTN_BACK)) cancelled = 1;
		lprev = now;
		ui_draw_video_loading(v->title, v->channel, thumb, cancelled ? "Cancelando..." : steps[job->stage],
				      job->stage, frame++);
		plat_sleep_ms(40);
	}
	pthread_join(th, NULL);

	if (cancelled || !job->ok) {
		if (!cancelled && !job->ys.url)
			snprintf(app.toast, sizeof(app.toast), "No se pudo: %.110s · prueba Ajustes > Probar reproducción", job->err);
		else if (!cancelled)
			snprintf(app.toast, sizeof(app.toast), "No se pudo abrir el video: %.120s", job->err);
		job_free(job);
		return PLAY_BACK;
	}
	player_t *pl = job->pl;
	stream_t *sv = job->sv;
	yt_stream ys = job->ys;   /* copia para leer (los punteros siguen siendo del job) */

	/* Recomendados: se piden en segundo plano apenas arranca el video. */
	struct related_job *rel = related_start(v->id);

	int W = gfx_width(), H = gfx_height();
	player_ui u;
	char info[64];
	memset(&u, 0, sizeof(u));
	u.title = v->title[0] ? v->title : ys.title;
	u.channel = v->channel;
	u.info = info;
	u.focus = PF_PLAY;

	/* Seguir donde lo dejaste (si no estaba casi al principio ni al final). */
	char notice[64] = "";
	int saved_dur = 0, saved = watch_position(v->id, &saved_dur);
	if (saved > 10 && (saved_dur <= 0 || saved < saved_dur - 15)) {
		player_seek_abs(pl, saved);
		snprintf(notice, sizeof(notice), "Seguimos desde %d:%02d", saved / 60, saved % 60);
		u.notice = notice;
	}
	uint64_t notice_until = plat_ms() + 6000;

	gfx_clear(0x000000);
	/* Los controles salen al pulsar un boton (o en pausa), no solos. Al
	 * empezar solo si hay aviso ("Seguimos desde 3:21"). */
	uint64_t overlay_until = notice[0] ? plat_ms() + 4000 : 0, last_overlay = 0, ended_at = 0;
	int prev = plat_buttons(), hold = 0, overlay_was = 0, result = PLAY_BACK;
	int autoplay = cfg.autoplay;
	uint64_t last_publish = 0, opened_at = plat_ms();
	int got_frame = 0;
	for (;;) {
		/* Guia abierta: pausar el video y seguir presentando cuadros para
		 * que el sistema la pueda dibujar (si no, todo parece congelado). */
		if (plat_system_ui_open()) {
			if (player_state(pl) == PL_PLAYING) player_toggle_pause(pl);
			player_tick(pl, 0, 0, W, H);
			gfx_present();
			plat_sleep_ms(16);
			prev = plat_buttons();
			overlay_until = plat_ms() + 4000;
			last_overlay = 0;
			continue;
		}
		int now = plat_buttons();
		int pressed = now & ~prev;
		int dirs = now & (BTN_LEFT | BTN_RIGHT);
		if (dirs && dirs == (prev & dirs)) {
			hold++;
			if (hold > 20 && hold % 6 == 0) pressed |= dirs;   /* repetir al mantener */
		} else {
			hold = 0;
		}
		prev = now;

		pl_state stt = player_state(pl);
		double dur = player_duration(pl) > 0 ? player_duration(pl) : ys.length_s;

		/* El que sigue: el de la lista o, si no hay, el primer recomendado. */
		const yt_video *auto_next = next;
		pthread_mutex_lock(&rel->lock);
		u.related_state = rel->state;
		u.related_count = rel->count;
		if (!auto_next && rel->state == 1 && rel->count > 0) auto_next = &rel->items[0];
		pthread_mutex_unlock(&rel->lock);
		int counting = autoplay && auto_next && stt == PL_ENDED;
		int visible = plat_ms() < overlay_until || stt == PL_PAUSED || stt == PL_ENDED || stt == PL_ERROR ||
			      u.panel_open || u.scrubbing;

		if (pressed) {
			overlay_until = plat_ms() + 4000;
			if (counting) {
				if (pressed & (BTN_A | BTN_START)) { result = PLAY_NEXT; break; }
				if (pressed & (BTN_B | BTN_BACK)) { autoplay = 0; pressed = 0; }
			}
			if (pressed & BTN_LB) player_seek_rel(pl, -60);
			if (pressed & BTN_RB) player_seek_rel(pl, +60);

			if (!visible) {
				/* controles escondidos: atajos directos */
				if (pressed & (BTN_B | BTN_BACK)) break;
				if (pressed & (BTN_A | BTN_START)) player_toggle_pause(pl);
				if (pressed & BTN_LEFT)  player_seek_rel(pl, -10);
				if (pressed & BTN_RIGHT) player_seek_rel(pl, +10);
				if (pressed & BTN_DOWN) u.panel_open = 1;
				u.focus = PF_PLAY;
			} else if (u.panel_open) {
				int n = u.related_count;
				if ((pressed & BTN_LEFT) && u.related_sel > 0) u.related_sel--;
				if ((pressed & BTN_RIGHT) && u.related_sel < n - 1) u.related_sel++;
				if (pressed & (BTN_B | BTN_BACK | BTN_UP)) u.panel_open = 0;
				if ((pressed & BTN_A) && u.related_state == 1 && u.related_sel < n) {
					related_pick(rel, u.related_sel, out_pick, out_thumb);
					result = PLAY_PICK;
					break;
				}
			} else if (u.scrubbing) {
				double step = hold > 60 ? 30 : hold > 20 ? 15 : 5;
				if (pressed & BTN_LEFT)  u.scrub_time -= step;
				if (pressed & BTN_RIGHT) u.scrub_time += step;
				if (u.scrub_time < 0) u.scrub_time = 0;
				if (u.scrub_time > dur - 1) u.scrub_time = dur - 1;
				if (pressed & (BTN_A | BTN_START)) { player_seek_abs(pl, u.scrub_time); u.scrubbing = 0; }
				if (pressed & (BTN_B | BTN_BACK)) u.scrubbing = 0;
				if (pressed & BTN_DOWN) { u.scrubbing = 0; u.focus = PF_PLAY; }
			} else if (u.focus == PF_BAR) {
				if (pressed & (BTN_LEFT | BTN_RIGHT | BTN_A)) {
					u.scrubbing = 1;
					u.scrub_time = player_time(pl);
					if (pressed & BTN_LEFT)  u.scrub_time -= 5;
					if (pressed & BTN_RIGHT) u.scrub_time += 5;
					if (u.scrub_time < 0) u.scrub_time = 0;
				}
				if (pressed & (BTN_DOWN | BTN_B | BTN_BACK)) u.focus = PF_PLAY;
			} else {
				if ((pressed & BTN_LEFT) && u.focus > PF_REW) u.focus--;
				if ((pressed & BTN_RIGHT) && u.focus < PF_FWD) u.focus++;
				if (pressed & BTN_UP) u.focus = PF_BAR;
				if (pressed & BTN_DOWN) u.panel_open = 1;
				if (pressed & (BTN_A | BTN_START)) {
					if (u.focus == PF_REW) player_seek_rel(pl, -10);
					else if (u.focus == PF_FWD) player_seek_rel(pl, +10);
					else player_toggle_pause(pl);
				}
				if (pressed & (BTN_B | BTN_BACK)) break;
			}
		}

		if (u.notice && plat_ms() > notice_until) u.notice = NULL;
		/* Ordenes del celular */
		remote_cmd rc;
		int remote_exit = 0;
		while (remote_poll(&rc)) {
			if (rc.type == RC_TOGGLE) player_toggle_pause(pl);
			else if (rc.type == RC_REW) player_seek_rel(pl, -10);
			else if (rc.type == RC_FWD) player_seek_rel(pl, +10);
			else if (rc.type == RC_SEEK) player_seek_abs(pl, rc.t);
			else if (rc.type == RC_STOP) { result = PLAY_BACK; remote_exit = 1; }
			else if (rc.type == RC_PLAY) {
				*out_pick = rc.video;
				memset(out_thumb, 0, sizeof(*out_thumb));
				result = PLAY_PICK;
				remote_exit = 1;
			}
			overlay_until = plat_ms() + 4000;
		}
		if (remote_exit) break;
		if (plat_ms() - last_publish > 500) {
			remote_state rs;
			memset(&rs, 0, sizeof(rs));
			rs.active = 1;
			rs.paused = player_state(pl) == PL_PAUSED;
			rs.time = player_time(pl);
			rs.duration = player_duration(pl) > 0 ? player_duration(pl) : ys.length_s;
			rs.video = *v;
			pthread_mutex_lock(&rel->lock);
			for (int i = 0; i < rel->count && i < REMOTE_RELATED; i++) rs.related[i] = rel->items[i];
			rs.related_count = rel->count < REMOTE_RELATED ? rel->count : REMOTE_RELATED;
			pthread_mutex_unlock(&rel->lock);
			remote_publish(&rs);
			last_publish = plat_ms();
		}

		int drew = player_tick(pl, 0, 0, W, H);
		if (drew) got_frame = 1;
		stt = player_state(pl);
		u.time = player_time(pl);
		u.duration = dur;
		int64_t size = stream_size(sv);
		u.buffered = size > 0 && dur > 0 ? u.time + (double)stream_buffered_ahead(sv) * dur / size : u.time;
		u.paused = stt == PL_PAUSED;
		u.ended = stt == PL_ENDED;
		u.buffering = player_buffering(pl) && !u.ended;
		/* 25 s sin ningun cuadro: avisar en vez de cargar para siempre */
		u.stalled = (music_mode ? stt == PL_LOADING : !got_frame) && stt != PL_ERROR &&
			    plat_ms() - opened_at > 25000;
		u.error = stt == PL_ERROR ? player_error(pl) : NULL;
		if (music_mode)
			snprintf(info, sizeof(info), "Solo audio · %d KB/s", stream_speed_kbs(sv));
		else
			snprintf(info, sizeof(info), "%dp · %d KB/s", ys.height, stream_speed_kbs(sv));

		/* Reproduccion automatica: 5 segundos y al siguiente. */
		u.next_title = NULL;
		if (u.ended && autoplay && auto_next) {
			if (!ended_at) ended_at = plat_ms();
			int left = 5 - (int)((plat_ms() - ended_at) / 1000);
			if (left <= 0) { result = PLAY_NEXT; break; }
			u.next_title = auto_next->title;
			u.countdown = left;
		} else if (!u.ended) {
			ended_at = 0;
		}

		int full = music_mode || plat_ms() < overlay_until || stt == PL_PAUSED || stt == PL_ENDED || stt == PL_ERROR ||
			   u.panel_open || u.scrubbing;
		int show = full || u.buffering;
		u.minimal = !full;          /* cargando sin tocar nada: solo la burbuja */
		show = show ? (full ? 1 : 2) : 0;   /* 2: cambia el dibujo aunque siga visible */
		uint64_t t = plat_ms();
		if (drew || show != overlay_was || (show && t - last_overlay > 200)) {
			if (music_mode) ui_draw_music_screen(thumb);   /* no hay video: la portada */
			else if (!drew) player_redraw(pl, 0, 0, W, H);
			if (show) {
				pthread_mutex_lock(&rel->lock);
				u.related = rel->items;
				u.related_thumbs = rel->thumbs;
				ui_draw_player_overlay(&u);
				pthread_mutex_unlock(&rel->lock);
			}
			gfx_present();
			last_overlay = t;
			overlay_was = show;
		}
		plat_sleep_ms(2);
	}

	/* Si sigue con un recomendado (no hay siguiente en la lista). */
	if (result == PLAY_NEXT && !next) {
		pthread_mutex_lock(&rel->lock);
		int ok = rel->state == 1 && rel->count > 0;
		pthread_mutex_unlock(&rel->lock);
		if (ok) { related_pick(rel, 0, out_pick, out_thumb); result = PLAY_PICK; }
		else result = PLAY_BACK;
	}

	/* Anotar en el historial hasta donde se vio (completo si termino). */
	{
		double dur_t = player_duration(pl) > 0 ? player_duration(pl) : ys.length_s;
		double end_t = player_time(pl);
		if (player_state(pl) == PL_ENDED || result == PLAY_NEXT) end_t = dur_t;
		if (end_t >= 1 || saved >= 0) {
			watch_record(v, (int)end_t, (int)dur_t);
			watch_save();
			history_dirty = 1;
		}
	}

	{
		remote_state idle;
		memset(&idle, 0, sizeof(idle));
		remote_publish(&idle);
	}
	related_stop(rel);
	job_free(job);
	return result;
}

/* Reproduce desde la posicion idx de una lista. Sigue con el siguiente (o con
 * un recomendado) si la reproduccion automatica esta activada. */
static void play_from_list(results_t *r, int idx)
{
	static yt_video picked[2];      /* dos, para no pisar el que se esta usando */
	static thumb_t picked_thumb[2];
	int slot = 0, in_list = 1;
	const yt_video *cur = &r->items[idx];
	const thumb_t *cur_thumb = &r->thumbs[idx];
	music_mode = r == &app.music;   /* desde Musica: solo audio, tambien lo que siga */

	for (;;) {
		const yt_video *next = in_list && idx + 1 < r->count ? &r->items[idx + 1] : NULL;
		int s2 = slot ^ 1;
		thumb_free(&picked_thumb[s2]);
		if (subs_saw_video(cur->channel_id, cur->id)) subs_save();   /* ya vio lo nuevo */
		int act = play_video(cur, cur_thumb, next, &picked[s2], &picked_thumb[s2]);
		if (act == PLAY_NEXT && next) {
			idx++;
			cur = &r->items[idx];
			cur_thumb = &r->thumbs[idx];
			r->sel = idx;
			int cols = ui_grid_cols(&app), rows = ui_grid_rows(&app), row = idx / cols;
			if (row >= r->scroll + rows) r->scroll = row - rows + 1;
		} else if (act == PLAY_PICK) {
			slot = s2;
			cur = &picked[slot];
			cur_thumb = &picked_thumb[slot];
			in_list = 0;
		} else {
			break;
		}
	}
}

/* --- Ajustes ---------------------------------------------------------- */

static void connection_test(void)
{
	char err[160];
	uint32_t ip;
	if (!net_is_up()) {
		snprintf(app.toast, sizeof(app.toast), "Sin red: revisa la conexión de la consola");
		return;
	}
	ui_draw_loading(&app, "Probando conexión...");
	uint64_t t0 = plat_ms();
	if (net_resolve("www.youtube.com", &ip, 4000) != 0) {
		snprintf(app.toast, sizeof(app.toast), "DNS falló: no se encontró www.youtube.com");
		return;
	}
	unsigned dns_ms = (unsigned)(plat_ms() - t0);
	t0 = plat_ms();
	http_close_all();
	http_response res;
	if (http_request("GET", "https://www.youtube.com/generate_204", NULL, NULL, 0,
			 &res, err, sizeof(err)) != 0) {
		snprintf(app.toast, sizeof(app.toast), "%s", err);
		return;
	}
	unsigned tls_ms = (unsigned)(plat_ms() - t0);
	snprintf(app.toast, sizeof(app.toast), "Todo bien · DNS %u ms · HTTPS %u ms · respuesta %d",
		 dns_ms, tls_ms, res.status);
	http_response_free(&res);
}

static int cycle(int v, int count, int dir)
{
	return (v + dir + count) % count;
}

static void change_setting(int dir)
{
	int region_before = cfg.region;
	switch (app.set_sel) {
	case SET_QUALITY:  cfg.video_quality = cycle(cfg.video_quality, quality_count, dir); break;
	case SET_DISPLAY:
		snprintf(app.toast, sizeof(app.toast),
			 "La resolución de salida se cambia en Ajustes del sistema de la Xbox");
		return;
	case SET_MARGIN:
		cfg.margin = cycle(cfg.margin, margin_count, dir);
		gfx_set_margin(config_margin_percent());
		break;
	case SET_REGION:   cfg.region = cycle(cfg.region, region_count, dir); break;
	case SET_AUTOPLAY: cfg.autoplay = !cfg.autoplay; break;
	case SET_TEST:     connection_test(); return;
	case SET_REMOTE:
		app.remote_open = 1;
		return;
	case SET_CLEAR_WATCH:
		watch_clear();
		watch_save();
		history_dirty = 1;
		snprintf(app.toast, sizeof(app.toast), "Historial de videos borrado");
		return;
	case SET_CLEAR_HIST:
		hist_clear();
		hist_save();
		snprintf(app.toast, sizeof(app.toast), "Búsquedas recientes borradas");
		return;
	case SET_PLAYTEST:
		if (app.home.count)
			open_diag(app.home.items[0].id, app.home.items[0].title);
		else
			open_diag(DIAG_DEFAULT_VIDEO, "Me at the zoo");
		return;
	}
	if (cfg.region != region_before)
		app.home.loaded = 0;   /* se recarga al volver a Inicio */

	if (config_save() != 0)
		snprintf(app.toast, sizeof(app.toast), "No se pudieron guardar los ajustes");
	else
		app.toast[0] = 0;
}

/* --- Entrada por seccion ---------------------------------------------- */

/* El teclado: en Musica busca musica; desde cualquier otra parte, videos. */
static void open_keyboard(void)
{
	if (app.section != SEC_MUSIC) app.section = SEC_SEARCH;
	app.kb_section = app.section;
	app.zone = ZONE_CONTENT;
	app.kb_open = 1;
	if (app.section == SEC_MUSIC)
		keyboard_open(&app.kb, app.music.loaded ? app.music_query : "");
	else
		keyboard_open(&app.kb, app.search.loaded ? cfg.last_query : "");
}

enum { GRID_HOME, GRID_SEARCH, GRID_MUSIC, GRID_HISTORY, GRID_SUBS, GRID_SUBS_ONE, GRID_CHANNEL };

static int grid_input(results_t *r, int pressed, int mode)
{
	int cols = ui_grid_cols(&app), rows = ui_grid_rows(&app);
	int is_search = mode == GRID_SEARCH || mode == GRID_MUSIC;
	int *box_focus = mode == GRID_MUSIC ? &app.music_box_focus : &app.search_box_focus;

	if (mode == GRID_CHANNEL) {
		if (pressed & (BTN_B | BTN_BACK)) { close_channel(); return 1; }
		if (pressed & BTN_Y) { toggle_follow(); return 1; }
		if (pressed & BTN_X) { open_channel_id(app.chan_id, app.chan_name); return 1; }
	} else {
		if ((pressed & BTN_RB) && r->count && !r->error[0]) { open_channel(&r->items[r->sel]); return 1; }
		if (pressed & BTN_Y) { open_keyboard(); return 1; }
	}
	int in_subs = mode == GRID_SUBS || mode == GRID_SUBS_ONE;
	if (pressed & BTN_X) {
		if (mode == GRID_SUBS) {
			load_subs();
		} else if (mode == GRID_SUBS_ONE) {
			load_subs_one(app.subs_view - 1);
		} else if (mode == GRID_HISTORY) {
			if (r->count) {
				watch_remove(r->sel);
				watch_save();
				int keep = r->sel;
				rebuild_history();
				r->sel = keep < r->count ? keep : r->count - 1;
				if (r->sel < 0) r->sel = 0;
				snprintf(app.toast, sizeof(app.toast), "Quitado del historial");
			}
		} else if (mode == GRID_MUSIC) {
			if (app.music_query[0]) do_music_search(app.music_query);
		} else if (is_search) {
			if (cfg.last_query[0]) do_search(cfg.last_query);
		} else {
			load_home();
		}
		return 1;
	}
	if (pressed & BTN_B) {
		if (in_subs) app.subs_focus = 0;   /* vuelve a la lista de canales */
		else app.zone = ZONE_MENU;
		return 1;
	}
	if (r->error[0] || r->count == 0) {
		if (mode == GRID_CHANNEL) return 0;
		if (pressed & BTN_A) {
			if (is_search) open_keyboard();
			else if (mode == GRID_HOME) load_home();
			return 1;
		}
		if (pressed & BTN_LEFT) {
			if (in_subs) app.subs_focus = 0;
			else app.zone = ZONE_MENU;
			return 1;
		}
		if (is_search && (pressed & BTN_UP)) { *box_focus = 1; return 1; }
		return 0;
	}

	int row = r->sel / cols;
	int moved = 0;
	r->scroll = ui_grid_first_row(&app, r);
	if (pressed & BTN_LEFT) {
		/* Izquierda sigue de corrido: del primero de una fila al ultimo de la
		 * de arriba. Solo desde el primer video de todos se sale al menu. */
		if (r->sel == 0) {
			if (mode == GRID_CHANNEL) return 0;
			if (in_subs) { app.subs_focus = 0; return 1; }
			app.zone = ZONE_MENU;
			return 1;
		}
		r->sel--; moved = 1;
	} else if (pressed & BTN_RIGHT) {
		/* Derecha sigue de corrido: al final de una fila pasa a la siguiente. */
		if (r->sel + 1 < r->count) { r->sel++; moved = 1; }
	} else if (pressed & BTN_UP) {
		if (row > 0) { r->sel -= cols; moved = 1; }
		else if (is_search) { *box_focus = 1; return 1; }
	} else if (pressed & BTN_DOWN) {
		if (r->sel + cols < r->count) { r->sel += cols; moved = 1; }
		else if ((r->count - 1) / cols > row) { r->sel = r->count - 1; moved = 1; }
	} else if (pressed & BTN_A) {
		play_from_list(r, r->sel);
		return 1;
	}
	if (moved) {
		row = r->sel / cols;
		if (row < r->scroll) r->scroll = row;
		if (row >= r->scroll + rows) r->scroll = row - rows + 1;
		/* En la ultima fila: pedir 20 mas (si YouTube tiene). */
		if (mode != GRID_HISTORY && mode != GRID_SUBS && row >= (r->count - 1) / cols)
			load_more(r);
	}
	return moved;
}

/* Suscripciones: la lista de canales de la izquierda. */
static int subs_input(int pressed)
{
	int n = subs_count() + 1;   /* + "Todos" */
	if (app.subs_focus == 1) {
		results_t *r = app.subs_view ? &app.subs_one : &app.subs;
		return grid_input(r, pressed, app.subs_view ? GRID_SUBS_ONE : GRID_SUBS);
	}
	int moved = 0;
	if ((pressed & BTN_UP) && app.subs_list_sel > 0) { app.subs_list_sel--; moved = 1; }
	else if ((pressed & BTN_DOWN) && app.subs_list_sel < n - 1) { app.subs_list_sel++; moved = 1; }
	if (moved) {
		int rows = ui_subs_list_rows(&app);
		if (app.subs_list_sel < app.subs_list_scroll) app.subs_list_scroll = app.subs_list_sel;
		if (app.subs_list_sel >= app.subs_list_scroll + rows) app.subs_list_scroll = app.subs_list_sel - rows + 1;
		return 1;
	}
	if (pressed & BTN_A) {
		int k = app.subs_list_sel;
		if (k != app.subs_view || (k && !app.subs_one.loaded)) {
			if (k == 0) { app.subs_view = 0; results_clear(&app.subs_one); }
			else load_subs_one(k - 1);
		}
		app.subs_focus = 1;
		return 1;
	}
	if (pressed & BTN_RIGHT) { app.subs_focus = 1; return 1; }
	if (pressed & (BTN_LEFT | BTN_B)) { app.zone = ZONE_MENU; return 1; }
	if (pressed & BTN_X) { load_subs(); return 1; }
	if (pressed & BTN_Y) { open_keyboard(); return 1; }
	if ((pressed & BTN_RB) && app.subs_list_sel > 0) {
		int i = app.subs_list_sel - 1;
		open_channel_id(subs_id(i), subs_name(i));
		return 1;
	}
	return 0;
}

static int handle_input(int pressed)
{
	if (app.diag_open) {
		if (pressed & (BTN_B | BTN_BACK)) { app.diag_open = 0; return 1; }
		if (pressed & BTN_A) { run_diag(); return 1; }
		return 0;
	}

	if (app.kb_open) {
		int r = keyboard_handle(&app.kb, pressed);
		if (r == KB_SUBMIT) {
			app.kb_open = 0;
			if (app.kb_section == SEC_MUSIC) do_music_search(app.kb.text);
			else do_search(app.kb.text);
			return 1;
		}
		if (r == KB_CANCEL) {
			app.kb_open = 0;
			if (!(app.kb_section == SEC_MUSIC ? app.music.loaded : app.search.loaded)) app.zone = ZONE_MENU;
			return 1;
		}
		return r == KB_CHANGED;
	}

	if (app.remote_open) {
		if (pressed & (BTN_B | BTN_BACK | BTN_A)) { app.remote_open = 0; return 1; }
		return 0;
	}
	if (app.chan_open)
		return grid_input(&app.channel, pressed, GRID_CHANNEL);

	if (app.zone == ZONE_MENU) {
		if ((pressed & BTN_UP) && app.section > 0) { app.section--; return 1; }
		if ((pressed & BTN_DOWN) && app.section < SEC_COUNT - 1) { app.section++; return 1; }
		if (pressed & (BTN_RIGHT | BTN_A)) {
			app.zone = ZONE_CONTENT;
			if (app.section == SEC_SUBS) app.subs_focus = 0;   /* empieza en la lista */
			if (app.section == SEC_SEARCH && !app.search.loaded) {
				open_keyboard();
			} else if (app.section == SEC_SEARCH) {
				app.search_box_focus = app.search.count == 0;
			} else if (app.section == SEC_MUSIC && !app.music.loaded) {
				open_keyboard();
			} else if (app.section == SEC_MUSIC) {
				app.music_box_focus = app.music.count == 0;
			}
			return 1;
		}
		if (pressed & BTN_Y) { open_keyboard(); return 1; }
		if (pressed & BTN_BACK) {
			if (quit_armed) return -1;   /* salir */
			quit_armed = 1;
			snprintf(app.toast, sizeof(app.toast), "Pulsa Back otra vez para salir de XenonCast");
			return 1;
		}
		return 0;
	}

	switch (app.section) {
	case SEC_HOME:
		return grid_input(&app.home, pressed, GRID_HOME);
	case SEC_SEARCH:
		if (app.search_box_focus) {
			if (pressed & (BTN_A | BTN_Y)) { open_keyboard(); return 1; }
			if ((pressed & BTN_DOWN) && app.search.count) { app.search_box_focus = 0; return 1; }
			if (pressed & (BTN_B | BTN_LEFT)) { app.zone = ZONE_MENU; return 1; }
			return 0;
		}
		return grid_input(&app.search, pressed, GRID_SEARCH);
	case SEC_MUSIC:
		if (app.music_box_focus || !app.music.loaded) {
			if (pressed & (BTN_A | BTN_Y)) { open_keyboard(); return 1; }
			if ((pressed & BTN_DOWN) && app.music.count) { app.music_box_focus = 0; return 1; }
			if (pressed & (BTN_B | BTN_LEFT)) { app.zone = ZONE_MENU; return 1; }
			return 0;
		}
		return grid_input(&app.music, pressed, GRID_MUSIC);
	case SEC_SETTINGS:
		if ((pressed & BTN_UP) && app.set_sel > 0) { app.set_sel--; return 1; }
		if ((pressed & BTN_DOWN) && app.set_sel < SET_COUNT - 1) { app.set_sel++; return 1; }
		if (pressed & BTN_RIGHT) { change_setting(+1); return 1; }
		if (pressed & BTN_A) { change_setting(+1); return 1; }
		if (pressed & BTN_LEFT) {
			if (app.set_sel == SET_TEST || app.set_sel == SET_PLAYTEST || app.set_sel == SET_DISPLAY ||
			    app.set_sel == SET_CLEAR_HIST || app.set_sel == SET_CLEAR_WATCH || app.set_sel == SET_REMOTE) {
				app.zone = ZONE_MENU;
				return 1;
			}
			change_setting(-1);
			return 1;
		}
		if (pressed & BTN_B) { app.zone = ZONE_MENU; return 1; }
		return 0;
	case SEC_HISTORY:
		return grid_input(&app.history, pressed, GRID_HISTORY);
	case SEC_SUBS:
		if (subs_count() == 0) {
			if (pressed & (BTN_B | BTN_LEFT)) { app.zone = ZONE_MENU; return 1; }
			return 0;
		}
		return subs_input(pressed);
	default:
		if (pressed & (BTN_B | BTN_LEFT)) { app.zone = ZONE_MENU; return 1; }
		return 0;
	}
}

/* --- Arranque --------------------------------------------------------- */

int main(void)
{
	char err[160];

	plat_log("xenoncast: XenonCast v" APP_VERSION " arrancando");
	config_load();
	hist_load();
	watch_load();
	subs_load();
	if (plat_init(err, sizeof(err)) != 0) {
		plat_log("xenoncast: %s", err);
		return 1;
	}
	gfx_init();
	gfx_set_margin(config_margin_percent());

	ui_draw_splash("Conectando a la red...", "Usa la conexión de la consola (Wi-Fi o cable)");
	net_start();
	update_net_status();

	if (net_is_up()) {
		ui_draw_splash("Preparando conexión segura...", "");
		if (tls_global_init(err, sizeof(err)) != 0) {
			plat_log("xenoncast: HTTPS: %s", err);
			snprintf(app.toast, sizeof(app.toast), "Error HTTPS: %s", err);
		}
		if (remote_start(app.remote_err, sizeof(app.remote_err)) != 0)
			plat_log("xenoncast: control remoto: %s", app.remote_err);
	}

	app.section = SEC_HOME;
	app.zone = ZONE_MENU;
	load_home();
	ui_draw(&app);

	int prev = plat_buttons(), hold = 0;
	for (;;) {
		/* Guia abierta: solo seguir presentando para que el sistema la dibuje. */
		if (plat_system_ui_open()) {
			gfx_present();
			plat_sleep_ms(16);
			prev = plat_buttons();
			continue;
		}
		int now = plat_buttons();
		int pressed = now & ~prev;

		/* repetir al mantener una direccion */
		int dirs = now & BTN_DIRS;
		if (dirs && dirs == (prev & dirs)) {
			if (++hold > 25 && hold % 5 == 0) pressed |= dirs;
		} else {
			hold = 0;
		}
		prev = now;

		if (pressed) {
			int had_toast = app.toast[0] != 0;
			app.toast[0] = 0;
			int r = handle_input(pressed);
			if (r < 0) break;                     /* salir */
			if (!(pressed & BTN_BACK)) quit_armed = 0;
			if (app.section == SEC_HOME && !app.home.loaded)
				load_home();
			if (app.section == SEC_HISTORY && history_dirty) {
				rebuild_history();
				r = 1;
			}
			if (app.section == SEC_SUBS && app.zone == ZONE_CONTENT && !app.chan_open &&
			    subs_count() > 0 && subs_dirty) {
				load_subs();
				r = 1;
			}
			if (r || had_toast) ui_draw(&app);
			continue;
		}

		/* Ordenes del celular con la app en el menu: solo "ver este video". */
		{
			remote_cmd rc;
			int any = 0;
			while (remote_poll(&rc)) {
				if (rc.type == RC_PLAY) {
					static results_t one;
					results_clear(&one);
					one.items[0] = rc.video;
					one.count = 1;
					app.remote_open = 0;
					play_from_list(&one, 0);
					results_clear(&one);
					any = 1;
				}
			}
			int cl = remote_running() ? remote_clients() : 0;
			if (cl != app.remote_clients) { app.remote_clients = cl; any = 1; }
			if (any) { ui_draw(&app); continue; }
		}

		if (load_next_thumb()) {
			ui_draw(&app);
			continue;
		}
		plat_sleep_ms(16);
	}

	plat_log("xenoncast: saliendo");
	http_close_all();
	plat_shutdown();
	return 0;
}
