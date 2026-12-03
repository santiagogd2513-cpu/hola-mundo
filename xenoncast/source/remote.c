/*
 * Servidor web minimo para el control desde el celular.
 *
 * Un hilo acepta conexiones (de a una, "Connection: close") y responde:
 *   GET  /                    la pagina del control (web/remote.html, embebida)
 *   POST /api/pair?code=1234  devuelve un token si el codigo es el de la tele
 *   GET  /api/state           que suena, tiempo, recomendados
 *   POST /api/cmd?c=toggle|rew|fwd|stop|seek&t=123
 *   GET  /api/search?q=...    busca en YouTube (lo hace este mismo hilo)
 *   POST /api/play?id=..&title=..&channel=..&cid=..&len=..
 * Todo menos / y /api/pair pide la cabecera X-Token.
 */
#include <errno.h>
#include <netinet/in.h>
#include <pthread.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/socket.h>
#include <sys/time.h>
#include <unistd.h>

#include "config.h"
#include "platform.h"
#include "remote.h"

extern const char remote_html[];
extern const char remote_html_end[];

#define MAX_TOKENS 4
#define CMD_QUEUE 8

static int listen_fd = -1;
static int running;
static char code[8];
static pthread_t thread;
static pthread_mutex_t lock = PTHREAD_MUTEX_INITIALIZER;

static struct { char tok[24]; uint64_t last_seen; } tokens[MAX_TOKENS];
static remote_cmd queue[CMD_QUEUE];
static int q_head, q_len;
static remote_state state;

int remote_running(void) { return running; }
const char *remote_code(void) { return code; }

int remote_clients(void)
{
	int n = 0;
	uint64_t now = plat_ms();
	pthread_mutex_lock(&lock);
	for (int i = 0; i < MAX_TOKENS; i++)
		if (tokens[i].tok[0] && now - tokens[i].last_seen < 30000) n++;
	pthread_mutex_unlock(&lock);
	return n;
}

int remote_poll(remote_cmd *out)
{
	pthread_mutex_lock(&lock);
	int got = q_len > 0;
	if (got) {
		*out = queue[q_head];
		q_head = (q_head + 1) % CMD_QUEUE;
		q_len--;
	}
	pthread_mutex_unlock(&lock);
	return got;
}

static void push_cmd(const remote_cmd *c)
{
	pthread_mutex_lock(&lock);
	if (q_len < CMD_QUEUE) {
		queue[(q_head + q_len) % CMD_QUEUE] = *c;
		q_len++;
	}
	pthread_mutex_unlock(&lock);
}

void remote_publish(const remote_state *s)
{
	pthread_mutex_lock(&lock);
	state = *s;
	pthread_mutex_unlock(&lock);
}

/* --- Ayudas HTTP ---------------------------------------------------------- */

static void send_all(int fd, const char *p, size_t n)
{
	while (n > 0) {
		int w = send(fd, p, n > 65536 ? 65536 : (int)n, 0);
		if (w <= 0) return;
		p += w;
		n -= (size_t)w;
	}
}

static void respond(int fd, int status, const char *type, const char *body, size_t len)
{
	char head[256];
	const char *msg = status == 200 ? "OK" : status == 403 ? "Forbidden" : status == 404 ? "Not Found" : "Bad Request";
	int n = snprintf(head, sizeof(head),
		"HTTP/1.1 %d %s\r\nContent-Type: %s\r\nContent-Length: %u\r\n"
		"Cache-Control: no-store\r\nConnection: close\r\n\r\n",
		status, msg, type, (unsigned)len);
	send_all(fd, head, n);
	send_all(fd, body, len);
}

static void respond_json(int fd, int status, const char *json)
{
	respond(fd, status, "application/json; charset=utf-8", json, strlen(json));
}

static int hexval(int c)
{
	return c >= '0' && c <= '9' ? c - '0' : c >= 'a' && c <= 'f' ? c - 'a' + 10 :
	       c >= 'A' && c <= 'F' ? c - 'A' + 10 : -1;
}

/* Valor de un parametro de la consulta (?a=1&b=2), ya decodificado. */
static int query_get(const char *query, const char *key, char *out, int len)
{
	size_t kl = strlen(key);
	const char *p = query;
	out[0] = 0;
	while (p && *p) {
		if (!strncmp(p, key, kl) && p[kl] == '=') {
			p += kl + 1;
			int n = 0;
			while (*p && *p != '&' && n < len - 1) {
				if (*p == '+') { out[n++] = ' '; p++; }
				else if (*p == '%' && hexval(p[1]) >= 0 && hexval(p[2]) >= 0) {
					out[n++] = (char)(hexval(p[1]) * 16 + hexval(p[2]));
					p += 3;
				} else out[n++] = *p++;
			}
			out[n] = 0;
			return 1;
		}
		p = strchr(p, '&');
		if (p) p++;
	}
	return 0;
}

/* Agrega texto a un JSON escapando comillas, barras y controles. */
static int json_str(char *out, int len, const char *s)
{
	int n = 0;
	if (n < len - 1) out[n++] = '"';
	for (; *s && n < len - 8; s++) {
		unsigned char c = (unsigned char)*s;
		if (c == '"' || c == '\\') { out[n++] = '\\'; out[n++] = c; }
		else if (c < 0x20) n += snprintf(out + n, len - n, "\\u%04x", c);
		else out[n++] = c;
	}
	if (n < len - 1) out[n++] = '"';
	out[n] = 0;
	return n;
}

static int json_video(char *out, int len, const yt_video *v)
{
	int n = snprintf(out, len, "{\"id\":");
	n += json_str(out + n, len - n, v->id);
	n += snprintf(out + n, len - n, ",\"title\":");
	n += json_str(out + n, len - n, v->title);
	n += snprintf(out + n, len - n, ",\"channel\":");
	n += json_str(out + n, len - n, v->channel);
	n += snprintf(out + n, len - n, ",\"cid\":");
	n += json_str(out + n, len - n, v->channel_id);
	n += snprintf(out + n, len - n, ",\"len\":");
	n += json_str(out + n, len - n, v->length);
	n += snprintf(out + n, len - n, "}");
	return n;
}

/* --- Sesiones ----------------------------------------------------------------- */

static int token_ok(const char *tok)
{
	if (!tok[0]) return 0;
	int ok = 0;
	pthread_mutex_lock(&lock);
	for (int i = 0; i < MAX_TOKENS; i++)
		if (tokens[i].tok[0] && !strcmp(tokens[i].tok, tok)) {
			tokens[i].last_seen = plat_ms();
			ok = 1;
		}
	pthread_mutex_unlock(&lock);
	return ok;
}

static void new_token(char *out, int len)
{
	unsigned char rnd[8];
	if (getentropy(rnd, sizeof(rnd)) != 0)
		for (int i = 0; i < 8; i++) rnd[i] = (unsigned char)(plat_ms() >> (i * 3));
	snprintf(out, len, "%02x%02x%02x%02x%02x%02x%02x%02x",
		 rnd[0], rnd[1], rnd[2], rnd[3], rnd[4], rnd[5], rnd[6], rnd[7]);
	pthread_mutex_lock(&lock);
	int slot = 0;
	for (int i = 1; i < MAX_TOKENS; i++)   /* el libre o el mas viejo */
		if (tokens[i].last_seen < tokens[slot].last_seen) slot = i;
	snprintf(tokens[slot].tok, sizeof(tokens[0].tok), "%s", out);
	tokens[slot].last_seen = plat_ms();
	pthread_mutex_unlock(&lock);
}

/* --- Rutas --------------------------------------------------------------------- */

static void handle(int fd, const char *method, const char *path, const char *query, const char *tok)
{
	static char buf[24 * 1024];
	char val[256];

	if (!strcmp(path, "/") || !strcmp(path, "/index.html")) {
		respond(fd, 200, "text/html; charset=utf-8", remote_html,
			(size_t)(remote_html_end - remote_html) - 1);
		return;
	}
	if (!strcmp(path, "/api/pair")) {
		query_get(query, "code", val, sizeof(val));
		if (strcmp(val, code) != 0) {
			respond_json(fd, 403, "{\"error\":\"Ese código no coincide con el de la tele.\"}");
			return;
		}
		char t[24];
		new_token(t, sizeof(t));
		snprintf(buf, sizeof(buf), "{\"token\":\"%s\"}", t);
		respond_json(fd, 200, buf);
		plat_log("xenoncast: celular emparejado");
		return;
	}
	if (!strncmp(path, "/api/", 5) && !token_ok(tok)) {
		respond_json(fd, 403, "{\"error\":\"pair\"}");
		return;
	}

	if (!strcmp(path, "/api/state")) {
		remote_state s;
		pthread_mutex_lock(&lock);
		s = state;
		pthread_mutex_unlock(&lock);
		int n = snprintf(buf, sizeof(buf), "{\"active\":%d,\"paused\":%d,\"time\":%.1f,\"duration\":%.1f,\"video\":",
				 s.active, s.paused, s.time, s.duration);
		n += json_video(buf + n, sizeof(buf) - n, &s.video);
		n += snprintf(buf + n, sizeof(buf) - n, ",\"related\":[");
		for (int i = 0; i < s.related_count && n < (int)sizeof(buf) - 1200; i++) {
			if (i) buf[n++] = ',';
			n += json_video(buf + n, sizeof(buf) - n, &s.related[i]);
		}
		snprintf(buf + n, sizeof(buf) - n, "]}");
		respond_json(fd, 200, buf);
		return;
	}
	if (!strcmp(path, "/api/cmd") && !strcmp(method, "POST")) {
		remote_cmd c;
		memset(&c, 0, sizeof(c));
		query_get(query, "c", val, sizeof(val));
		if (!strcmp(val, "toggle")) c.type = RC_TOGGLE;
		else if (!strcmp(val, "rew")) c.type = RC_REW;
		else if (!strcmp(val, "fwd")) c.type = RC_FWD;
		else if (!strcmp(val, "stop")) c.type = RC_STOP;
		else if (!strcmp(val, "seek")) {
			c.type = RC_SEEK;
			query_get(query, "t", val, sizeof(val));
			c.t = atof(val);
		}
		if (c.type == RC_NONE) { respond_json(fd, 400, "{\"error\":\"orden desconocida\"}"); return; }
		push_cmd(&c);
		respond_json(fd, 200, "{\"ok\":1}");
		return;
	}
	if (!strcmp(path, "/api/play") && !strcmp(method, "POST")) {
		remote_cmd c;
		memset(&c, 0, sizeof(c));
		c.type = RC_PLAY;
		query_get(query, "id", c.video.id, sizeof(c.video.id));
		query_get(query, "title", c.video.title, sizeof(c.video.title));
		query_get(query, "channel", c.video.channel, sizeof(c.video.channel));
		query_get(query, "cid", c.video.channel_id, sizeof(c.video.channel_id));
		query_get(query, "len", c.video.length, sizeof(c.video.length));
		if (!c.video.id[0]) { respond_json(fd, 400, "{\"error\":\"falta el video\"}"); return; }
		push_cmd(&c);
		respond_json(fd, 200, "{\"ok\":1}");
		return;
	}
	if (!strcmp(path, "/api/search")) {
		static yt_video res[20];
		char err[160];
		query_get(query, "q", val, sizeof(val));
		int k = val[0] ? yt_search(val, "es", config_region_code(), res, 20, NULL, 0, err, sizeof(err)) : 0;
		if (k < 0) {
			int n = snprintf(buf, sizeof(buf), "{\"error\":");
			json_str(buf + n, sizeof(buf) - n, err);
			strncat(buf, "}", sizeof(buf) - strlen(buf) - 1);
			respond_json(fd, 200, buf);
			return;
		}
		int n = snprintf(buf, sizeof(buf), "{\"results\":[");
		for (int i = 0; i < k && n < (int)sizeof(buf) - 1200; i++) {
			if (i) buf[n++] = ',';
			n += json_video(buf + n, sizeof(buf) - n, &res[i]);
		}
		snprintf(buf + n, sizeof(buf) - n, "]}");
		respond_json(fd, 200, buf);
		return;
	}
	respond_json(fd, 404, "{\"error\":\"no existe\"}");
}

/* Lee la peticion (solo la cabecera: todo va en la URL) y la atiende. */
static void serve(int fd)
{
	char req[4096];
	int n = 0;
	struct timeval tv = { 5, 0 };
	setsockopt(fd, SOL_SOCKET, SO_RCVTIMEO, &tv, sizeof(tv));
	while (n < (int)sizeof(req) - 1) {
		int r = recv(fd, req + n, sizeof(req) - 1 - n, 0);
		if (r <= 0) break;
		n += r;
		req[n] = 0;
		if (strstr(req, "\r\n\r\n")) break;
	}
	req[n] = 0;
	char method[8] = "", target[2048] = "";
	if (sscanf(req, "%7s %2047s", method, target) != 2) return;
	char *query = strchr(target, '?');
	if (query) *query++ = 0;
	else query = (char *)"";
	char tok[24] = "";
	const char *h = strstr(req, "\r\nX-Token: ");
	if (!h) h = strstr(req, "\r\nx-token: ");
	if (h) sscanf(h + 11, "%23[0-9a-f]", tok);
	handle(fd, method, target, query, tok);
}

static void *server_main(void *arg)
{
	(void)arg;
	plat_thread_place(5);
	while (running) {
		struct sockaddr_in peer;
		socklen_t plen = sizeof(peer);
		int fd = accept(listen_fd, (struct sockaddr *)&peer, &plen);
		if (fd < 0) {
			if (errno == EINTR) continue;
			plat_sleep_ms(100);
			continue;
		}
		serve(fd);
		close(fd);
	}
	return NULL;
}

int remote_start(char *err, int errlen)
{
	if (running) return 0;
	unsigned char r[2];
	if (getentropy(r, 2) != 0) { r[0] = (unsigned char)plat_ms(); r[1] = (unsigned char)(plat_ms() >> 8); }
	snprintf(code, sizeof(code), "%04u", (unsigned)((r[0] << 8 | r[1]) % 10000));

	listen_fd = socket(AF_INET, SOCK_STREAM, 0);
	if (listen_fd < 0) { snprintf(err, errlen, "No se pudo crear el servidor (%d)", errno); return -1; }
	int one = 1;
	setsockopt(listen_fd, SOL_SOCKET, SO_REUSEADDR, &one, sizeof(one));
	struct sockaddr_in sa;
	memset(&sa, 0, sizeof(sa));
	sa.sin_family = AF_INET;
	sa.sin_port = htons(REMOTE_PORT);
	sa.sin_addr.s_addr = htonl(INADDR_ANY);
	if (bind(listen_fd, (struct sockaddr *)&sa, sizeof(sa)) != 0 || listen(listen_fd, 4) != 0) {
		snprintf(err, errlen, "No se pudo abrir el puerto %d (%d)", REMOTE_PORT, errno);
		close(listen_fd);
		listen_fd = -1;
		return -1;
	}
	running = 1;
	if (pthread_create(&thread, NULL, server_main, NULL) != 0) {
		running = 0;
		close(listen_fd);
		listen_fd = -1;
		snprintf(err, errlen, "No se pudo crear el hilo del servidor");
		return -1;
	}
	plat_log("xenoncast: control remoto en el puerto %d, codigo %s", REMOTE_PORT, code);
	return 0;
}
