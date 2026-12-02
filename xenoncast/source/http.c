/*
 * Cliente HTTP/1.1 minimo sobre TLS: Content-Length, chunked, gzip,
 * redirecciones y conexiones reutilizables (keep-alive).
 */
#define _GNU_SOURCE
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <strings.h>
#include <zlib.h>
#include <pthread.h>

#include "http.h"
#include "tls.h"

#define MAX_BODY (8 * 1024 * 1024)
#define POOL 4
#define USER_AGENT "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 " \
		   "(KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"

struct conn {
	char host[128];
	tls_conn *tls;
	unsigned char buf[16384];
	int pos, len;
	unsigned last_use;
};

static struct conn pool[POOL];
static pthread_mutex_t http_lock = PTHREAD_MUTEX_INITIALIZER;
static unsigned use_counter;

/* --- Utilidades de lectura ------------------------------------------ */

static int fill(struct conn *c)
{
	if (c->pos > 0 && c->pos == c->len)
		c->pos = c->len = 0;
	if (c->len == (int)sizeof(c->buf)) {
		memmove(c->buf, c->buf + c->pos, c->len - c->pos);
		c->len -= c->pos;
		c->pos = 0;
	}
	int r = tls_read(c->tls, c->buf + c->len, sizeof(c->buf) - c->len);
	if (r > 0) c->len += r;
	return r;
}

static int read_line(struct conn *c, char *out, int max)
{
	int n = 0;
	for (;;) {
		while (c->pos < c->len) {
			char ch = c->buf[c->pos++];
			if (ch == '\n') {
				if (n > 0 && out[n - 1] == '\r') n--;
				out[n] = 0;
				return n;
			}
			if (n < max - 1) out[n++] = ch;
		}
		if (fill(c) <= 0) return -1;
	}
}

static int read_exact(struct conn *c, char *out, size_t n)
{
	size_t got = 0;
	while (got < n) {
		if (c->pos == c->len && fill(c) <= 0) return -1;
		size_t avail = c->len - c->pos;
		size_t take = n - got < avail ? n - got : avail;
		memcpy(out + got, c->buf + c->pos, take);
		c->pos += take;
		got += take;
	}
	return 0;
}

/* Lee hasta que el servidor cierre. */
static int read_to_eof(struct conn *c, char **body, size_t *len, size_t *cap)
{
	for (;;) {
		if (c->pos == c->len) {
			int r = fill(c);
			if (r == 0) return 0;
			if (r < 0) return *len > 0 ? 0 : -1;
		}
		size_t avail = c->len - c->pos;
		if (*len + avail + 1 > *cap) {
			size_t nc = (*cap ? *cap * 2 : 65536);
			while (nc < *len + avail + 1) nc *= 2;
			if (nc > MAX_BODY) return -1;
			char *nb = realloc(*body, nc);
			if (!nb) return -1;
			*body = nb; *cap = nc;
		}
		memcpy(*body + *len, c->buf + c->pos, avail);
		*len += avail;
		c->pos += avail;
	}
}

/* --- Pool de conexiones ---------------------------------------------- */

static void conn_drop(struct conn *c)
{
	if (c->tls) tls_close(c->tls);
	c->tls = NULL;
	c->host[0] = 0;
	c->pos = c->len = 0;
}

void http_close_all(void)
{
	pthread_mutex_lock(&http_lock);
	for (int i = 0; i < POOL; i++)
		conn_drop(&pool[i]);
	pthread_mutex_unlock(&http_lock);
}

static struct conn *conn_get(const char *host, int fresh, char *err, int errlen)
{
	struct conn *c = NULL;
	for (int i = 0; i < POOL; i++)
		if (pool[i].tls && !strcmp(pool[i].host, host)) { c = &pool[i]; break; }
	if (c && fresh) { conn_drop(c); }
	if (!c || !c->tls) {
		if (!c) {
			/* la libre o la menos usada */
			c = &pool[0];
			for (int i = 0; i < POOL; i++) {
				if (!pool[i].tls) { c = &pool[i]; break; }
				if (pool[i].last_use < c->last_use) c = &pool[i];
			}
			conn_drop(c);
		}
		c->tls = tls_open(host, 443, err, errlen);
		if (!c->tls) return NULL;
		snprintf(c->host, sizeof(c->host), "%s", host);
		c->pos = c->len = 0;
	}
	c->last_use = ++use_counter;
	return c;
}

/* --- gzip ------------------------------------------------------------ */

static int gunzip(char **body, size_t *len)
{
	z_stream zs;
	memset(&zs, 0, sizeof(zs));
	if (inflateInit2(&zs, 16 + MAX_WBITS) != Z_OK) return -1;
	size_t cap = *len * 6 + 4096, out_len = 0;
	char *out = malloc(cap);
	if (!out) { inflateEnd(&zs); return -1; }
	zs.next_in = (Bytef *)*body;
	zs.avail_in = *len;
	int r;
	do {
		if (cap - out_len < 4096) {
			if (cap * 2 > MAX_BODY) { r = Z_MEM_ERROR; break; }
			char *nb = realloc(out, cap * 2);
			if (!nb) { r = Z_MEM_ERROR; break; }
			out = nb; cap *= 2;
		}
		zs.next_out = (Bytef *)out + out_len;
		zs.avail_out = cap - out_len - 1;
		r = inflate(&zs, Z_NO_FLUSH);
		out_len = cap - 1 - zs.avail_out;
	} while (r == Z_OK);
	inflateEnd(&zs);
	if (r != Z_STREAM_END) { free(out); return -1; }
	out[out_len] = 0;
	free(*body);
	*body = out;
	*len = out_len;
	return 0;
}

/* --- URL ------------------------------------------------------------- */

static int split_url(const char *url, char *host, int hlen, const char **path)
{
	if (strncmp(url, "https://", 8) != 0) return -1;
	const char *h = url + 8;
	const char *slash = strchr(h, '/');
	int n = slash ? (int)(slash - h) : (int)strlen(h);
	if (n <= 0 || n >= hlen) return -1;
	memcpy(host, h, n);
	host[n] = 0;
	*path = slash ? slash : "/";
	return 0;
}

/* --- Una peticion sobre una conexion -------------------------------- */

/* 0 = ok, -1 = fallo de conexion (reintentable), -2 = respuesta invalida */
static int do_request(struct conn *c, const char *method, const char *host,
		      const char *path, const char *extra, const void *body,
		      size_t body_len, http_response *res, char *location, int loclen,
		      int *keep_alive)
{
	static char line[8192];
	char *req = malloc(2048 + strlen(path) + (extra ? strlen(extra) : 0));
	if (!req) return -2;
	int n = sprintf(req,
		"%s %s HTTP/1.1\r\n"
		"Host: %s\r\n"
		"Accept: */*\r\n"
		"Accept-Encoding: gzip\r\n"
		"Accept-Language: es-419,es;q=0.9\r\n"
		"Connection: keep-alive\r\n",
		method, path, host);
	/* Cada cliente de YouTube se presenta distinto: respetar el suyo. */
	if (!extra || !strcasestr(extra, "User-Agent:"))
		n += sprintf(req + n, "User-Agent: " USER_AGENT "\r\n");
	if (body) n += sprintf(req + n, "Content-Length: %u\r\n", (unsigned)body_len);
	if (extra) n += sprintf(req + n, "%s", extra);
	n += sprintf(req + n, "\r\n");
	int w = tls_write_all(c->tls, req, n);
	free(req);
	if (w < 0) return -1;
	if (body && body_len && tls_write_all(c->tls, body, (int)body_len) < 0)
		return -1;

	/* Linea de estado */
	if (read_line(c, line, sizeof(line)) < 0) return -1;
	if (sscanf(line, "HTTP/%*d.%*d %d", &res->status) != 1) return -2;

	long content_length = -1;
	int chunked = 0, gz = 0;
	*keep_alive = 1;
	location[0] = 0;
	for (;;) {
		int l = read_line(c, line, sizeof(line));
		if (l < 0) return -1;
		if (l == 0) break;
		char *colon = strchr(line, ':');
		if (!colon) continue;
		*colon = 0;
		char *v = colon + 1;
		while (*v == ' ') v++;
		if (!strcasecmp(line, "Content-Length")) content_length = atol(v);
		else if (!strcasecmp(line, "Transfer-Encoding") && strcasestr(v, "chunked")) chunked = 1;
		else if (!strcasecmp(line, "Content-Encoding") && strcasestr(v, "gzip")) gz = 1;
		else if (!strcasecmp(line, "Connection") && strcasestr(v, "close")) *keep_alive = 0;
		else if (!strcasecmp(line, "Location")) snprintf(location, loclen, "%s", v);
		else if (!strcasecmp(line, "Content-Type")) snprintf(res->content_type, sizeof(res->content_type), "%s", v);
		else if (!strcasecmp(line, "Content-Range")) {
			const char *slash = strchr(v, '/');
			if (slash && slash[1] != '*') res->total_size = atoll(slash + 1);
		}
	}

	size_t len = 0, cap = 0;
	char *buf = NULL;
	if (!strcmp(method, "HEAD") || res->status == 204 || res->status == 304) {
		/* sin cuerpo */
	} else if (chunked) {
		for (;;) {
			if (read_line(c, line, sizeof(line)) < 0) { free(buf); return -1; }
			size_t sz = strtoul(line, NULL, 16);
			if (sz == 0) {
				while (read_line(c, line, sizeof(line)) > 0) {}   /* trailers */
				break;
			}
			if (len + sz + 1 > MAX_BODY) { free(buf); return -2; }
			if (len + sz + 1 > cap) {
				cap = (len + sz + 1) * 2;
				char *nb = realloc(buf, cap);
				if (!nb) { free(buf); return -2; }
				buf = nb;
			}
			if (read_exact(c, buf + len, sz) < 0) { free(buf); return -1; }
			len += sz;
			read_line(c, line, sizeof(line));   /* \r\n tras el bloque */
		}
	} else if (content_length >= 0) {
		if (content_length > MAX_BODY) return -2;
		cap = content_length + 1;
		buf = malloc(cap);
		if (!buf) return -2;
		if (read_exact(c, buf, content_length) < 0) { free(buf); return -1; }
		len = content_length;
	} else {
		*keep_alive = 0;
		if (read_to_eof(c, &buf, &len, &cap) < 0) { free(buf); return -1; }
	}

	if (!buf) { buf = malloc(1); len = 0; }
	buf[len] = 0;
	if (gz && len > 0 && gunzip(&buf, &len) != 0) { free(buf); return -2; }
	res->body = buf;
	res->len = len;
	return 0;
}

static int http_request_unlocked(const char *method, const char *url, const char *extra_headers,
		 const void *body, size_t body_len, http_response *res,
		 char *err, int errlen)
{
	static char cur[8192], location[8192];
	char host[128];
	snprintf(cur, sizeof(cur), "%s", url);
	memset(res, 0, sizeof(*res));
	res->total_size = -1;

	for (int redirects = 0; redirects < 4; redirects++) {
		const char *path;
		if (split_url(cur, host, sizeof(host), &path) != 0) {
			snprintf(err, errlen, "URL no soportada");
			return -1;
		}
		int r = -1, keep = 0;
		for (int attempt = 0; attempt < 2 && r == -1; attempt++) {
			struct conn *c = conn_get(host, attempt > 0, err, errlen);
			if (!c) return -1;
			memset(res, 0, sizeof(*res));
			res->total_size = -1;
			r = do_request(c, method, host, path, extra_headers, body, body_len,
				       res, location, sizeof(location), &keep);
			if (r != 0 || !keep) conn_drop(c);
		}
		if (r != 0) {
			snprintf(err, errlen, r == -1 ? "Se corto la conexion con %s"
						      : "Respuesta rara de %s", host);
			return -1;
		}
		if (res->status >= 300 && res->status < 400 && location[0]) {
			http_response_free(res);
			if (location[0] == '/')
				snprintf(cur, sizeof(cur), "https://%s%s", host, location);
			else
				snprintf(cur, sizeof(cur), "%s", location);
			if (res->status != 307 && res->status != 308) {
				method = "GET";
				body = NULL;
				body_len = 0;
			}
			continue;
		}
		return 0;
	}
	snprintf(err, errlen, "Demasiadas redirecciones");
	return -1;
}

int http_request(const char *method, const char *url, const char *extra_headers,
		 const void *body, size_t body_len, http_response *res,
		 char *err, int errlen)
{
	pthread_mutex_lock(&http_lock);
	int r = http_request_unlocked(method, url, extra_headers, body, body_len, res, err, errlen);
	pthread_mutex_unlock(&http_lock);
	return r;
}

void http_response_free(http_response *res)
{
	free(res->body);
	res->body = NULL;
	res->len = 0;
}
