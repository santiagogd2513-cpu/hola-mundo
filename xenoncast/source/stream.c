/*
 * Lectura de un archivo remoto por pedazos ("chunks") de 1 MB.
 *
 * Se guardan en memoria hasta CACHE pedazos. Un hilo de descarga mira la
 * posicion de lectura y baja los PREFETCH pedazos siguientes que falten; si
 * hay que tirar uno, tira el que este mas lejos de donde se esta leyendo.
 */
#include <pthread.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "http.h"
#include "platform.h"
#include "stream.h"

#define CHUNK     (1024 * 1024)
#define CACHE     24          /* 24 MB como maximo en memoria */
#define PREFETCH  10          /* cuantos pedazos adelantarse */

struct slot {
	int64_t index;            /* -1 = vacio */
	uint8_t *data;
	int len;
};

struct stream {
	char *url;
	char *headers;
	int64_t size;
	int64_t pos;              /* posicion de lectura */

	struct slot slots[CACHE];
	int64_t loading;          /* pedazo que se esta bajando, -1 ninguno */
	int error;                /* fallo una descarga que alguien espera */
	char errmsg[160];

	int stop;
	pthread_t thread;
	pthread_mutex_t lock;
	pthread_cond_t changed;

	stream_refresh_fn refresh;
	void *refresh_ctx;

	uint64_t speed_t0;
	int64_t speed_bytes;
	int speed_kbs;
};

static struct slot *find(stream_t *s, int64_t index)
{
	for (int i = 0; i < CACHE; i++)
		if (s->slots[i].index == index) return &s->slots[i];
	return NULL;
}

static int64_t chunk_count(stream_t *s)
{
	return (s->size + CHUNK - 1) / CHUNK;
}

/* Baja un pedazo (sin el candado tomado). */
static int fetch(stream_t *s, int64_t index, uint8_t **out, int *out_len, char *err, int errlen)
{
	int64_t start = index * CHUNK;
	int64_t end = start + CHUNK - 1;
	if (s->size > 0 && end >= s->size) end = s->size - 1;

	char *hdr = malloc(strlen(s->headers) + 64);
	if (!hdr) return -1;
	sprintf(hdr, "%sRange: bytes=%lld-%lld\r\n", s->headers, (long long)start, (long long)end);
	http_response res;
	uint64_t t0 = plat_ms();
	int r = http_request("GET", s->url, hdr, NULL, 0, &res, err, errlen);
	free(hdr);
	if (r != 0) return -1;
	if (res.status != 206 && res.status != 200) {
		snprintf(err, errlen, "El servidor de video respondió %d", res.status);
		http_response_free(&res);
		return -1;
	}
	*out = (uint8_t *)res.body;   /* nos quedamos con el bufer */
	*out_len = (int)res.len;
	res.body = NULL;

	uint64_t dt = plat_ms() - t0;
	pthread_mutex_lock(&s->lock);
	s->speed_bytes = res.len;
	s->speed_kbs = dt ? (int)(res.len / dt) : 0;   /* bytes/ms == KB/s aprox. */
	pthread_mutex_unlock(&s->lock);
	return 0;
}

/* Que pedazo conviene bajar ahora: el primero que falte desde la lectura. */
static int64_t next_wanted(stream_t *s)
{
	int64_t first = s->pos / CHUNK;
	int64_t total = chunk_count(s);
	for (int64_t i = first; i < first + PREFETCH && i < total; i++)
		if (!find(s, i)) return i;
	return -1;
}

static struct slot *victim(stream_t *s)
{
	int64_t cur = s->pos / CHUNK;
	struct slot *best = NULL;
	int64_t best_score = -1;
	for (int i = 0; i < CACHE; i++) {
		struct slot *sl = &s->slots[i];
		if (sl->index < 0) return sl;
		/* lo que ya quedo atras pesa mas que lo de adelante */
		int64_t d = sl->index < cur ? (cur - sl->index) * 4 : sl->index - cur;
		if (d > best_score) { best_score = d; best = sl; }
	}
	return best;
}

static void *downloader(void *arg)
{
	stream_t *s = arg;
	char err[160];
	plat_thread_place(1);
	pthread_mutex_lock(&s->lock);
	while (!s->stop) {
		int64_t want = next_wanted(s);
		if (want < 0) {
			pthread_cond_wait(&s->changed, &s->lock);
			continue;
		}
		s->loading = want;
		pthread_mutex_unlock(&s->lock);

		uint8_t *data = NULL;
		int len = 0;
		int r = -1;
		for (int attempt = 0; attempt < 4 && r != 0 && !s->stop; attempt++) {
			if (attempt == 2 && s->refresh) {
				/* dos fallos seguidos: probablemente caduco el enlace */
				char *fresh = s->refresh(s->refresh_ctx);
				if (fresh) {
					plat_log("xenoncast: enlace renovado para el pedazo %lld", (long long)want);
					free(s->url);
					s->url = fresh;
				}
			}
			if (attempt > 0) plat_sleep_ms(500 * attempt);
			r = fetch(s, want, &data, &len, err, sizeof(err));
		}

		pthread_mutex_lock(&s->lock);
		s->loading = -1;
		if (r == 0) {
			struct slot *sl = victim(s);
			free(sl->data);
			sl->index = want;
			sl->data = data;
			sl->len = len;
		} else if (!s->stop) {
			s->error = 1;
			snprintf(s->errmsg, sizeof(s->errmsg), "%s", err);
			plat_log("xenoncast: fallo el pedazo %lld: %s", (long long)want, err);
			pthread_cond_broadcast(&s->changed);
			/* esperar a que alguien mueva la lectura antes de reintentar */
			pthread_cond_wait(&s->changed, &s->lock);
			s->error = 0;
			continue;
		}
		pthread_cond_broadcast(&s->changed);
	}
	pthread_mutex_unlock(&s->lock);
	return NULL;
}

stream_t *stream_open(const char *url, const char *extra_headers, char *err, int errlen)
{
	stream_t *s = calloc(1, sizeof(*s));
	if (!s) { snprintf(err, errlen, "Sin memoria"); return NULL; }
	s->url = strdup(url);
	s->headers = strdup(extra_headers ? extra_headers : "");
	for (int i = 0; i < CACHE; i++) s->slots[i].index = -1;
	s->loading = -1;
	pthread_mutex_init(&s->lock, NULL);
	pthread_cond_init(&s->changed, NULL);

	/* Primer pedazo a mano: asi sabemos el tamaño total (Content-Range). */
	char *hdr = malloc(strlen(s->headers) + 64);
	sprintf(hdr, "%sRange: bytes=0-%d\r\n", s->headers, CHUNK - 1);
	http_response res;
	int r = http_request("GET", url, hdr, NULL, 0, &res, err, errlen);
	free(hdr);
	if (r != 0) { stream_close(s); return NULL; }
	if (res.status != 206 && res.status != 200) {
		snprintf(err, errlen, "El servidor de video respondió %d", res.status);
		http_response_free(&res);
		stream_close(s);
		return NULL;
	}
	s->size = res.total_size > 0 ? res.total_size : (int64_t)res.len;
	s->slots[0].index = 0;
	s->slots[0].data = (uint8_t *)res.body;
	s->slots[0].len = (int)res.len;
	res.body = NULL;

	if (pthread_create(&s->thread, NULL, downloader, s) != 0) {
		snprintf(err, errlen, "No se pudo crear el hilo de descarga");
		stream_close(s);
		return NULL;
	}
	return s;
}

void stream_set_refresh(stream_t *s, stream_refresh_fn fn, void *ctx)
{
	pthread_mutex_lock(&s->lock);
	s->refresh = fn;
	s->refresh_ctx = ctx;
	pthread_mutex_unlock(&s->lock);
}

void stream_close(stream_t *s)
{
	if (!s) return;
	if (s->thread) {
		pthread_mutex_lock(&s->lock);
		s->stop = 1;
		pthread_cond_broadcast(&s->changed);
		pthread_mutex_unlock(&s->lock);
		pthread_join(s->thread, NULL);
	}
	for (int i = 0; i < CACHE; i++) free(s->slots[i].data);
	pthread_mutex_destroy(&s->lock);
	pthread_cond_destroy(&s->changed);
	free(s->url);
	free(s->headers);
	free(s);
}

int64_t stream_size(stream_t *s) { return s->size; }

int stream_read(stream_t *s, uint8_t *buf, int len)
{
	pthread_mutex_lock(&s->lock);
	for (;;) {
		if (s->stop) { pthread_mutex_unlock(&s->lock); return -1; }
		if (s->pos >= s->size) { pthread_mutex_unlock(&s->lock); return 0; }
		int64_t index = s->pos / CHUNK;
		struct slot *sl = find(s, index);
		if (sl) {
			int off = (int)(s->pos - index * CHUNK);
			int n = sl->len - off;
			if (n > len) n = len;
			if (n <= 0) { pthread_mutex_unlock(&s->lock); return 0; }
			memcpy(buf, sl->data + off, n);
			int64_t old_chunk = index;
			s->pos += n;
			if (s->pos / CHUNK != old_chunk)
				pthread_cond_broadcast(&s->changed);   /* el descargador avanza */
			pthread_mutex_unlock(&s->lock);
			return n;
		}
		if (s->error) { pthread_mutex_unlock(&s->lock); return -1; }
		pthread_cond_broadcast(&s->changed);
		pthread_cond_wait(&s->changed, &s->lock);
	}
}

int64_t stream_seek(stream_t *s, int64_t pos)
{
	pthread_mutex_lock(&s->lock);
	if (pos < 0) pos = 0;
	if (pos > s->size) pos = s->size;
	s->pos = pos;
	s->error = 0;
	pthread_cond_broadcast(&s->changed);
	pthread_mutex_unlock(&s->lock);
	return pos;
}

int64_t stream_tell(stream_t *s)
{
	pthread_mutex_lock(&s->lock);
	int64_t p = s->pos;
	pthread_mutex_unlock(&s->lock);
	return p;
}

int64_t stream_buffered_ahead(stream_t *s)
{
	pthread_mutex_lock(&s->lock);
	int64_t p = s->pos, idx = p / CHUNK, ahead = 0;
	struct slot *sl;
	while ((sl = find(s, idx)) != NULL) {
		ahead += (idx + 1) * CHUNK - (idx == p / CHUNK ? p : idx * CHUNK);
		idx++;
	}
	pthread_mutex_unlock(&s->lock);
	return ahead;
}

int stream_speed_kbs(stream_t *s)
{
	pthread_mutex_lock(&s->lock);
	int k = s->speed_kbs;
	pthread_mutex_unlock(&s->lock);
	return k;
}
