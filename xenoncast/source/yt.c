/*
 * Busqueda en YouTube via InnerTube (la API que usan sus propias apps),
 * haciendonos pasar por el sitio movil (MWEB): respuestas mas livianas.
 */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include <cJSON.h>

#include "http.h"
#include "yt.h"

/* Identificador de visitante que YouTube nos da en la primera busqueda. */
static char visitor_data[160];

#define CLIENT_NAME     "MWEB"
#define CLIENT_ID       "2"
#define CLIENT_VERSION  "2.20251201.01.00"

/* Junta el texto de {"runs":[{"text":..}]} o {"simpleText":..}. */
static void get_text(const cJSON *node, char *out, int len)
{
	out[0] = 0;
	if (!node) return;
	const cJSON *simple = cJSON_GetObjectItemCaseSensitive(node, "simpleText");
	if (cJSON_IsString(simple)) {
		snprintf(out, len, "%s", simple->valuestring);
		return;
	}
	const cJSON *runs = cJSON_GetObjectItemCaseSensitive(node, "runs");
	const cJSON *run;
	int n = 0;
	cJSON_ArrayForEach(run, runs) {
		const cJSON *t = cJSON_GetObjectItemCaseSensitive(run, "text");
		if (cJSON_IsString(t) && n < len - 1)
			n += snprintf(out + n, len - n, "%s", t->valuestring);
	}
}

static void parse_video(const cJSON *r, yt_video *v)
{
	memset(v, 0, sizeof(*v));
	const cJSON *id = cJSON_GetObjectItemCaseSensitive(r, "videoId");
	if (cJSON_IsString(id))
		snprintf(v->id, sizeof(v->id), "%s", id->valuestring);
	get_text(cJSON_GetObjectItemCaseSensitive(r, "headline"), v->title, sizeof(v->title));
	if (!v->title[0])
		get_text(cJSON_GetObjectItemCaseSensitive(r, "title"), v->title, sizeof(v->title));
	get_text(cJSON_GetObjectItemCaseSensitive(r, "shortBylineText"), v->channel, sizeof(v->channel));
	if (!v->channel[0])
		get_text(cJSON_GetObjectItemCaseSensitive(r, "ownerText"), v->channel, sizeof(v->channel));
	get_text(cJSON_GetObjectItemCaseSensitive(r, "lengthText"), v->length, sizeof(v->length));
	get_text(cJSON_GetObjectItemCaseSensitive(r, "shortViewCountText"), v->views, sizeof(v->views));
	if (!v->views[0])
		get_text(cJSON_GetObjectItemCaseSensitive(r, "viewCountText"), v->views, sizeof(v->views));
	get_text(cJSON_GetObjectItemCaseSensitive(r, "publishedTimeText"), v->published, sizeof(v->published));

	/* id del canal: shortBylineText.runs[0].navigationEndpoint.browseEndpoint.browseId */
	const char *keys[] = { "shortBylineText", "ownerText", "longBylineText" };
	for (int k = 0; k < 3 && !v->channel_id[0]; k++) {
		const cJSON *runs = cJSON_GetObjectItemCaseSensitive(cJSON_GetObjectItemCaseSensitive(r, keys[k]), "runs");
		const cJSON *nav = cJSON_GetObjectItemCaseSensitive(cJSON_GetArrayItem(runs, 0), "navigationEndpoint");
		const cJSON *be = cJSON_GetObjectItemCaseSensitive(nav, "browseEndpoint");
		const cJSON *id = cJSON_GetObjectItemCaseSensitive(be, "browseId");
		if (cJSON_IsString(id)) snprintf(v->channel_id, sizeof(v->channel_id), "%s", id->valuestring);
	}
}

/* Recorre todo el JSON buscando tarjetas de video. */
static void walk(const cJSON *node, yt_video *out, int max, int *count)
{
	if (*count >= max || !node) return;
	if (cJSON_IsObject(node)) {
		const cJSON *child;
		cJSON_ArrayForEach(child, node) {
			if (*count >= max) return;
			if (child->string && (!strcmp(child->string, "videoWithContextRenderer") ||
					      !strcmp(child->string, "videoRenderer"))) {
				parse_video(child, &out[*count]);
				if (out[*count].id[0]) (*count)++;
			} else {
				walk(child, out, max, count);
			}
		}
	} else if (cJSON_IsArray(node)) {
		const cJSON *child;
		cJSON_ArrayForEach(child, node) walk(child, out, max, count);
	}
}

static const char *find_any_token(const cJSON *node);

/* Busca la marca de "siguiente pagina": primero la del bloque "cargar mas"
 * (continuationItemRenderer), si no, cualquier continuationCommand.token. */
static const char *find_more_token(const cJSON *node)
{
	if (!node) return NULL;
	if (cJSON_IsObject(node)) {
		const cJSON *ci = cJSON_GetObjectItemCaseSensitive(node, "continuationItemRenderer");
		if (ci) {
			const char *t = find_any_token(ci);
			if (t) return t;
		}
	}
	const cJSON *child;
	cJSON_ArrayForEach(child, node) {
		const char *t = find_more_token(child);
		if (t) return t;
	}
	return NULL;
}

static const char *find_token(const cJSON *node)
{
	const char *t = find_more_token(node);
	return t ? t : find_any_token(node);
}

static const char *find_any_token(const cJSON *node)
{
	if (!node) return NULL;
	if (cJSON_IsObject(node)) {
		const cJSON *cc = cJSON_GetObjectItemCaseSensitive(node, "continuationCommand");
		const cJSON *tok = cJSON_GetObjectItemCaseSensitive(cc, "token");
		if (cJSON_IsString(tok)) return tok->valuestring;
	}
	const cJSON *child;
	cJSON_ArrayForEach(child, node) {
		const char *t = find_any_token(child);
		if (t) return t;
	}
	return NULL;
}

/* Una pagina de busqueda: con query (la primera) o con token (las siguientes). */
static int search_call(const char *query, const char *token, const char *hl, const char *gl,
		       yt_video *out, int max, char *next, int nextlen, char *err, int errlen)
{
	cJSON *req = cJSON_CreateObject();
	cJSON *ctx = cJSON_AddObjectToObject(req, "context");
	cJSON *client = cJSON_AddObjectToObject(ctx, "client");
	cJSON_AddStringToObject(client, "clientName", CLIENT_NAME);
	cJSON_AddStringToObject(client, "clientVersion", CLIENT_VERSION);
	cJSON_AddStringToObject(client, "hl", hl);
	cJSON_AddStringToObject(client, "gl", gl);
	if (visitor_data[0]) cJSON_AddStringToObject(client, "visitorData", visitor_data);
	if (token) {
		cJSON_AddStringToObject(req, "continuation", token);
	} else {
		cJSON_AddStringToObject(req, "query", query);
		cJSON_AddStringToObject(req, "params", "EgIQAQ==");
	}
	char *body = cJSON_PrintUnformatted(req);
	cJSON_Delete(req);
	if (!body) { snprintf(err, errlen, "Sin memoria"); return -1; }

	http_response res;
	int r = http_request("POST",
		"https://www.youtube.com/youtubei/v1/search?prettyPrint=false",
		"Content-Type: application/json\r\n"
		"Origin: https://m.youtube.com\r\n"
		"X-YouTube-Client-Name: " CLIENT_ID "\r\n"
		"X-YouTube-Client-Version: " CLIENT_VERSION "\r\n",
		body, strlen(body), &res, err, errlen);
	free(body);
	if (r != 0) return -1;
	if (res.status != 200) {
		snprintf(err, errlen, "YouTube respondió %d", res.status);
		http_response_free(&res);
		return -1;
	}

	cJSON *json = cJSON_ParseWithLength(res.body, res.len);
	http_response_free(&res);
	if (!json) { snprintf(err, errlen, "No se entendió la respuesta"); return -1; }

	const cJSON *rc = cJSON_GetObjectItemCaseSensitive(json, "responseContext");
	const cJSON *vd = cJSON_GetObjectItemCaseSensitive(rc, "visitorData");
	if (cJSON_IsString(vd))
		snprintf(visitor_data, sizeof(visitor_data), "%s", vd->valuestring);

	if (next && nextlen > 0) {
		const char *t = find_token(json);
		if (t && strlen(t) < (size_t)nextlen) snprintf(next, nextlen, "%s", t);
		else next[0] = 0;
	}

	int count = 0;
	walk(json, out, max, &count);
	cJSON_Delete(json);
	return count;
}

int yt_search(const char *query, const char *hl, const char *gl,
	      yt_video *out, int max, char *next, int nextlen, char *err, int errlen)
{
	return search_call(query, NULL, hl, gl, out, max, next, nextlen, err, errlen);
}

int yt_search_more(const char *token, const char *hl, const char *gl,
		   yt_video *out, int max, char *next, int nextlen, char *err, int errlen)
{
	return search_call(NULL, token, hl, gl, out, max, next, nextlen, err, errlen);
}

int yt_related(const char *video_id, const char *hl, const char *gl,
	       yt_video *out, int max, char *err, int errlen)
{
	cJSON *req = cJSON_CreateObject();
	cJSON *ctx = cJSON_AddObjectToObject(req, "context");
	cJSON *client = cJSON_AddObjectToObject(ctx, "client");
	cJSON_AddStringToObject(client, "clientName", CLIENT_NAME);
	cJSON_AddStringToObject(client, "clientVersion", CLIENT_VERSION);
	cJSON_AddStringToObject(client, "hl", hl);
	cJSON_AddStringToObject(client, "gl", gl);
	if (visitor_data[0]) cJSON_AddStringToObject(client, "visitorData", visitor_data);
	cJSON_AddStringToObject(req, "videoId", video_id);
	char *body = cJSON_PrintUnformatted(req);
	cJSON_Delete(req);
	if (!body) { snprintf(err, errlen, "Sin memoria"); return -1; }

	http_response res;
	int r = http_request("POST", "https://www.youtube.com/youtubei/v1/next?prettyPrint=false",
		"Content-Type: application/json\r\n"
		"Origin: https://m.youtube.com\r\n"
		"X-YouTube-Client-Name: " CLIENT_ID "\r\n"
		"X-YouTube-Client-Version: " CLIENT_VERSION "\r\n",
		body, strlen(body), &res, err, errlen);
	free(body);
	if (r != 0) return -1;
	if (res.status != 200) {
		snprintf(err, errlen, "YouTube respondió %d", res.status);
		http_response_free(&res);
		return -1;
	}
	cJSON *json = cJSON_ParseWithLength(res.body, res.len);
	http_response_free(&res);
	if (!json) { snprintf(err, errlen, "No se entendió la respuesta"); return -1; }

	/* Mismo formato que la busqueda; se saca el propio video si aparece. */
	int count = 0;
	walk(json, out, max, &count);
	cJSON_Delete(json);
	int k = 0;
	for (int i = 0; i < count; i++)
		if (strcmp(out[i].id, video_id) != 0) out[k++] = out[i];
	return k;
}

/* ------------------------------------------------------------------ */
/* Musica (YouTube Music)                                              */
/* ------------------------------------------------------------------ */

#define MUSIC_VERSION      "1.20250101.01.00"
#define MUSIC_SONGS_PARAM  "EgWKAQIIAWoMEAUQBBAVEBAQChAR"   /* filtro "Canciones" */
#define MUSIC_VIDEOS_PARAM "EgWKAQIQAWoMEAUQBBAVEBAQChAR"   /* filtro "Videos" (musicales) */

static int is_duration(const char *t)
{
	int digits = 0, colons = 0;
	for (; *t; t++) {
		if (*t >= '0' && *t <= '9') digits++;
		else if (*t == ':') colons++;
		else return 0;
	}
	return digits >= 2 && colons >= 1 && colons <= 2;
}

/* Una fila de YouTube Music: titulo en la 1a columna; en la 2a, separado
 * por " • ": [tipo •] artista [• album / visualizaciones] [• 3:45]. */
static void parse_music_item(const cJSON *r, yt_video *v)
{
	memset(v, 0, sizeof(*v));
	const cJSON *pid = cJSON_GetObjectItemCaseSensitive(cJSON_GetObjectItemCaseSensitive(r, "playlistItemData"), "videoId");
	if (cJSON_IsString(pid)) snprintf(v->id, sizeof(v->id), "%s", pid->valuestring);

	const cJSON *cols = cJSON_GetObjectItemCaseSensitive(r, "flexColumns");
	for (int c = 0; c < 2; c++) {
		const cJSON *col = cJSON_GetObjectItemCaseSensitive(cJSON_GetArrayItem(cols, c),
								    "musicResponsiveListItemFlexColumnRenderer");
		const cJSON *runs = cJSON_GetObjectItemCaseSensitive(cJSON_GetObjectItemCaseSensitive(col, "text"), "runs");
		if (c == 0) {
			get_text(cJSON_GetObjectItemCaseSensitive(col, "text"), v->title, sizeof(v->title));
			if (!v->id[0]) {
				const cJSON *we = cJSON_GetObjectItemCaseSensitive(cJSON_GetObjectItemCaseSensitive(
					cJSON_GetArrayItem(runs, 0), "navigationEndpoint"), "watchEndpoint");
				const cJSON *id = cJSON_GetObjectItemCaseSensitive(we, "videoId");
				if (cJSON_IsString(id)) snprintf(v->id, sizeof(v->id), "%s", id->valuestring);
			}
			continue;
		}
		/* Partes separadas por " • " (cada parte puede tener varios runs:
		 * "Shakira", " y ", "Carlos Vives"). */
		char part[200] = "";
		int part_no = 0, plen = 0;
		const cJSON *run;
		int n = cJSON_GetArraySize(runs);
		for (int k = 0; k <= n; k++) {
			run = k < n ? cJSON_GetArrayItem(runs, k) : NULL;
			const cJSON *t = run ? cJSON_GetObjectItemCaseSensitive(run, "text") : NULL;
			const char *txt = cJSON_IsString(t) ? t->valuestring : "";
			if (run && strcmp(txt, " • ") != 0) {
				if (plen < (int)sizeof(part) - 1) plen += snprintf(part + plen, sizeof(part) - plen, "%s", txt);
				/* id del artista (para abrir su canal con RB) */
				const cJSON *be = cJSON_GetObjectItemCaseSensitive(cJSON_GetObjectItemCaseSensitive(run,
					"navigationEndpoint"), "browseEndpoint");
				const cJSON *bid = cJSON_GetObjectItemCaseSensitive(be, "browseId");
				if (!v->channel_id[0] && cJSON_IsString(bid) && !strncmp(bid->valuestring, "UC", 2))
					snprintf(v->channel_id, sizeof(v->channel_id), "%s", bid->valuestring);
				continue;
			}
			/* fin de una parte */
			if (plen) {
				if (is_duration(part))
					snprintf(v->length, sizeof(v->length), "%s", part);
				else if (part_no == 0 && (!strcmp(part, "Canción") || !strcmp(part, "Vídeo") ||
							  !strcmp(part, "Video") || !strcmp(part, "Song")))
					;   /* el tipo: no sirve mostrarlo */
				else if (!v->channel[0])
					snprintf(v->channel, sizeof(v->channel), "%.95s", part);
				else if (!v->views[0])
					snprintf(v->views, sizeof(v->views), "%.47s", part);   /* album o visualizaciones */
				part_no++;
			}
			part[0] = 0;
			plen = 0;
		}
	}
}

static void walk_music(const cJSON *node, yt_video *out, int max, int *count)
{
	if (*count >= max || !node) return;
	const cJSON *child;
	if (cJSON_IsObject(node)) {
		cJSON_ArrayForEach(child, node) {
			if (*count >= max) return;
			if (child->string && !strcmp(child->string, "musicResponsiveListItemRenderer")) {
				parse_music_item(child, &out[*count]);
				if (out[*count].id[0] && out[*count].title[0]) (*count)++;
			} else {
				walk_music(child, out, max, count);
			}
		}
	} else if (cJSON_IsArray(node)) {
		cJSON_ArrayForEach(child, node) walk_music(child, out, max, count);
	}
}

/* "nextContinuationData": {"continuation": "..."} */
static const char *find_music_token(const cJSON *node)
{
	if (!node) return NULL;
	if (cJSON_IsObject(node)) {
		const cJSON *nc = cJSON_GetObjectItemCaseSensitive(node, "nextContinuationData");
		const cJSON *t = cJSON_GetObjectItemCaseSensitive(nc, "continuation");
		if (cJSON_IsString(t)) return t->valuestring;
	}
	const cJSON *child;
	cJSON_ArrayForEach(child, node) {
		const char *t = find_music_token(child);
		if (t) return t;
	}
	return NULL;
}

static int music_call(const char *query, const char *params, const char *token, const char *hl,
		      const char *gl, yt_video *out, int max, char *next, int nextlen, char *err, int errlen)
{
	cJSON *req = cJSON_CreateObject();
	cJSON *ctx = cJSON_AddObjectToObject(req, "context");
	cJSON *client = cJSON_AddObjectToObject(ctx, "client");
	cJSON_AddStringToObject(client, "clientName", "WEB_REMIX");
	cJSON_AddStringToObject(client, "clientVersion", MUSIC_VERSION);
	cJSON_AddStringToObject(client, "hl", hl);
	cJSON_AddStringToObject(client, "gl", gl);
	if (visitor_data[0]) cJSON_AddStringToObject(client, "visitorData", visitor_data);
	if (token) {
		cJSON_AddStringToObject(req, "continuation", token);
	} else {
		cJSON_AddStringToObject(req, "query", query);
		cJSON_AddStringToObject(req, "params", params);
	}
	char *body = cJSON_PrintUnformatted(req);
	cJSON_Delete(req);
	if (!body) { snprintf(err, errlen, "Sin memoria"); return -1; }

	http_response res;
	int r = http_request("POST", "https://music.youtube.com/youtubei/v1/search?prettyPrint=false",
		"Content-Type: application/json\r\n"
		"Origin: https://music.youtube.com\r\n"
		"X-YouTube-Client-Name: 67\r\n"
		"X-YouTube-Client-Version: " MUSIC_VERSION "\r\n",
		body, strlen(body), &res, err, errlen);
	free(body);
	if (r != 0) return -1;
	if (res.status != 200) {
		snprintf(err, errlen, "YouTube Music respondió %d", res.status);
		http_response_free(&res);
		return -1;
	}
	cJSON *json = cJSON_ParseWithLength(res.body, res.len);
	http_response_free(&res);
	if (!json) { snprintf(err, errlen, "No se entendió la respuesta"); return -1; }
	if (next && nextlen > 0) {
		const char *t = find_music_token(json);
		if (t && strlen(t) < (size_t)nextlen) snprintf(next, nextlen, "%s", t);
		else next[0] = 0;
	}
	int count = 0;
	walk_music(json, out, max, &count);
	cJSON_Delete(json);
	return count;
}

int yt_music_search(const char *query, const char *hl, const char *gl, yt_video *out, int max,
		    char *next, int nextlen, int *songs, char *err, int errlen)
{
	/* Primero solo canciones; si YouTube Music no las da (sin cuenta o en
	 * algunos paises no aparecen), videos musicales. */
	int n = music_call(query, MUSIC_SONGS_PARAM, NULL, hl, gl, out, max, next, nextlen, err, errlen);
	if (songs) *songs = n > 0;
	if (n > 0) return n;
	return music_call(query, MUSIC_VIDEOS_PARAM, NULL, hl, gl, out, max, next, nextlen, err, errlen);
}

int yt_music_more(const char *token, const char *hl, const char *gl, yt_video *out, int max,
		  char *next, int nextlen, char *err, int errlen)
{
	return music_call(NULL, NULL, token, hl, gl, out, max, next, nextlen, err, errlen);
}

/* ------------------------------------------------------------------ */
/* Canales                                                             */
/* ------------------------------------------------------------------ */

#define CHANNEL_VIDEOS_TAB "EgZ2aWRlb3PyBgQKAjoA"   /* pestaña "Videos" */

static int browse_call(const char *channel_id, const char *token, const char *hl, const char *gl,
		       yt_video *out, int max, char *name, int namelen, char *avatar, int avatarlen,
		       char *next, int nextlen, char *err, int errlen)
{
	cJSON *req = cJSON_CreateObject();
	cJSON *ctx = cJSON_AddObjectToObject(req, "context");
	cJSON *client = cJSON_AddObjectToObject(ctx, "client");
	cJSON_AddStringToObject(client, "clientName", CLIENT_NAME);
	cJSON_AddStringToObject(client, "clientVersion", CLIENT_VERSION);
	cJSON_AddStringToObject(client, "hl", hl);
	cJSON_AddStringToObject(client, "gl", gl);
	if (visitor_data[0]) cJSON_AddStringToObject(client, "visitorData", visitor_data);
	if (token) {
		cJSON_AddStringToObject(req, "continuation", token);
	} else {
		cJSON_AddStringToObject(req, "browseId", channel_id);
		cJSON_AddStringToObject(req, "params", CHANNEL_VIDEOS_TAB);
	}
	char *body = cJSON_PrintUnformatted(req);
	cJSON_Delete(req);
	if (!body) { snprintf(err, errlen, "Sin memoria"); return -1; }

	http_response res;
	int r = http_request("POST", "https://www.youtube.com/youtubei/v1/browse?prettyPrint=false",
		"Content-Type: application/json\r\n"
		"Origin: https://m.youtube.com\r\n"
		"X-YouTube-Client-Name: " CLIENT_ID "\r\n"
		"X-YouTube-Client-Version: " CLIENT_VERSION "\r\n",
		body, strlen(body), &res, err, errlen);
	free(body);
	if (r != 0) return -1;
	if (res.status != 200) {
		snprintf(err, errlen, "YouTube respondió %d", res.status);
		http_response_free(&res);
		return -1;
	}
	cJSON *json = cJSON_ParseWithLength(res.body, res.len);
	http_response_free(&res);
	if (!json) { snprintf(err, errlen, "No se entendió la respuesta"); return -1; }

	if (name && namelen > 0) {
		const cJSON *md = cJSON_GetObjectItemCaseSensitive(cJSON_GetObjectItemCaseSensitive(json, "metadata"),
								   "channelMetadataRenderer");
		const cJSON *t = cJSON_GetObjectItemCaseSensitive(md, "title");
		if (cJSON_IsString(t)) snprintf(name, namelen, "%s", t->valuestring);
	}
	if (avatar && avatarlen > 0) {
		/* metadata.channelMetadataRenderer.avatar.thumbnails[0].url, "...=s900-c-k-..." */
		const cJSON *md = cJSON_GetObjectItemCaseSensitive(cJSON_GetObjectItemCaseSensitive(json, "metadata"),
								   "channelMetadataRenderer");
		const cJSON *th = cJSON_GetObjectItemCaseSensitive(cJSON_GetObjectItemCaseSensitive(md, "avatar"),
								   "thumbnails");
		const cJSON *u = cJSON_GetObjectItemCaseSensitive(cJSON_GetArrayItem(th, 0), "url");
		avatar[0] = 0;
		if (cJSON_IsString(u)) {
			const char *url = u->valuestring;
			const char *eq = strrchr(url, '=');
			const char *slash = strrchr(url, '/');
			int base = eq && eq > slash ? (int)(eq - url) : (int)strlen(url);
			/* Pedirla pequeña (88x88): baja rapido y se decodifica en nada. */
			if (base + 40 < avatarlen)
				snprintf(avatar, avatarlen, "%s%.*s=s88-c-k-c0x00ffffff-no-rj",
					 strncmp(url, "//", 2) ? "" : "https:", base, url);
		}
	}
	if (next && nextlen > 0) {
		const char *t = find_token(json);
		if (t && strlen(t) < (size_t)nextlen) snprintf(next, nextlen, "%s", t);
		else next[0] = 0;
	}
	int count = 0;
	walk(json, out, max, &count);
	cJSON_Delete(json);
	/* En la pagina del canal los videos no traen el canal: se lo ponemos. */
	for (int i = 0; i < count; i++) {
		if (!out[i].channel_id[0] && channel_id)
			snprintf(out[i].channel_id, sizeof(out[i].channel_id), "%s", channel_id);
		if (!out[i].channel[0] && name && name[0])
			snprintf(out[i].channel, sizeof(out[i].channel), "%s", name);
	}
	return count;
}

int yt_channel(const char *channel_id, const char *hl, const char *gl, yt_video *out, int max,
	       char *name, int namelen, char *avatar, int avatarlen,
	       char *next, int nextlen, char *err, int errlen)
{
	return browse_call(channel_id, NULL, hl, gl, out, max, name, namelen, avatar, avatarlen,
			   next, nextlen, err, errlen);
}

int yt_channel_more(const char *token, const char *hl, const char *gl, yt_video *out, int max,
		    char *next, int nextlen, char *err, int errlen)
{
	return browse_call(NULL, token, hl, gl, out, max, NULL, 0, NULL, 0, next, nextlen, err, errlen);
}

long yt_age_seconds(const char *p)
{
	/* "hace 18 horas", "hace 1 día", "hace 2 semanas", "Transmitido hace 3 meses"... */
	const char *s = strstr(p, "hace ");
	if (!s) return 2000000000L;
	s += 5;
	long n = strtol(s, (char **)&s, 10);
	if (n <= 0) n = 1;
	while (*s == ' ') s++;
	static const struct { const char *u; long sec; } units[] = {
		{ "segundo", 1 }, { "minuto", 60 }, { "hora", 3600 }, { "d", 86400 },
		{ "semana", 604800 }, { "mes", 2592000 }, { "año", 31536000 }, { "a", 31536000 },
	};
	for (unsigned i = 0; i < sizeof(units) / sizeof(units[0]); i++)
		if (!strncmp(s, units[i].u, strlen(units[i].u))) return n * units[i].sec;
	return 2000000000L;
}

void yt_thumb_url(const char *id, char *out, int len)
{
	snprintf(out, len, "https://i.ytimg.com/vi/%s/mqdefault.jpg", id);
}

/* ------------------------------------------------------------------ */
/* Diagnostico de reproduccion                                         */
/* ------------------------------------------------------------------ */

struct client_def {
	const char *label;
	const char *name;
	const char *version;
	const char *id;
	const char *user_agent;
	const char *device_model;   /* NULL si no aplica */
	const char *os_name;
	const char *os_version;
	int android_sdk;            /* 0 si no aplica */
};

static const struct client_def clients[] = {
	{ "Android VR", "ANDROID_VR", "1.65.10", "28",
	  "com.google.android.apps.youtube.vr.oculus/1.65.10 (Linux; U; Android 12L; "
	  "eureka-user Build/SQ3A.220605.009.A1) gzip",
	  "Quest 3", "Android", "12L", 32 },
	{ "iPhone", "IOS", "20.10.4", "5",
	  "com.google.ios.youtube/20.10.4 (iPhone16,2; U; CPU iOS 18_3_2 like Mac OS X;)",
	  "iPhone16,2", "iPhone", "18.3.2.22D82", 0 },
	{ "Android", "ANDROID", "20.10.38", "3",
	  "com.google.android.youtube/20.10.38 (Linux; U; Android 11) gzip",
	  NULL, "Android", "11", 30 },
	{ "TV", "TVHTML5", "7.20250120.19.00", "7",
	  "Mozilla/5.0 (ChromiumStylePlatform) Cobalt/Version",
	  NULL, NULL, NULL, 0 },
	{ "Web móvil", "MWEB", CLIENT_VERSION, CLIENT_ID,
	  NULL, NULL, NULL, NULL, 0 },
	{ "Web incrustado", "WEB_EMBEDDED_PLAYER", "1.20250120.01.00", "56",
	  NULL, NULL, NULL, NULL, 0 },
};
#define CLIENT_COUNT (int)(sizeof(clients) / sizeof(clients[0]))

int yt_probe_count(void) { return CLIENT_COUNT; }
const char *yt_probe_name(int idx) { return clients[idx].label; }

static const char *mime_of(const cJSON *f)
{
	const cJSON *m = cJSON_GetObjectItemCaseSensitive(f, "mimeType");
	return cJSON_IsString(m) ? m->valuestring : "";
}

static int int_of(const cJSON *f, const char *key)
{
	const cJSON *v = cJSON_GetObjectItemCaseSensitive(f, key);
	return cJSON_IsNumber(v) ? v->valueint : 0;
}

/*
 * Le pide a YouTube los datos de reproduccion del video, haciendose pasar por
 * el cliente c. Devuelve el JSON si el video se puede reproducir (status OK);
 * si no, NULL y el motivo en err.
 */
static cJSON *player_call(const char *video_id, const struct client_def *c, char *err, int errlen)
{
	/* Cuerpo de la peticion */
	cJSON *req = cJSON_CreateObject();
	cJSON *ctx = cJSON_AddObjectToObject(req, "context");
	cJSON *cl = cJSON_AddObjectToObject(ctx, "client");
	cJSON_AddStringToObject(cl, "clientName", c->name);
	cJSON_AddStringToObject(cl, "clientVersion", c->version);
	cJSON_AddStringToObject(cl, "hl", "es");
	cJSON_AddStringToObject(cl, "gl", "CO");
	if (c->device_model) cJSON_AddStringToObject(cl, "deviceModel", c->device_model);
	if (c->os_name) cJSON_AddStringToObject(cl, "osName", c->os_name);
	if (c->os_version) cJSON_AddStringToObject(cl, "osVersion", c->os_version);
	if (c->android_sdk) cJSON_AddNumberToObject(cl, "androidSdkVersion", c->android_sdk);
	if (visitor_data[0]) cJSON_AddStringToObject(cl, "visitorData", visitor_data);
	cJSON_AddStringToObject(req, "videoId", video_id);
	cJSON_AddBoolToObject(req, "contentCheckOk", 1);
	cJSON_AddBoolToObject(req, "racyCheckOk", 1);
	char *body = cJSON_PrintUnformatted(req);
	cJSON_Delete(req);
	if (!body) { snprintf(err, errlen, "Sin memoria"); return NULL; }

	char headers[768];
	int n = snprintf(headers, sizeof(headers),
		"Content-Type: application/json\r\n"
		"X-YouTube-Client-Name: %s\r\n"
		"X-YouTube-Client-Version: %s\r\n", c->id, c->version);
	if (c->user_agent)
		n += snprintf(headers + n, sizeof(headers) - n, "User-Agent: %s\r\n", c->user_agent);
	if (visitor_data[0])
		snprintf(headers + n, sizeof(headers) - n, "X-Goog-Visitor-Id: %s\r\n", visitor_data);

	http_response res;
	char herr[160];
	int rr = http_request("POST", "https://www.youtube.com/youtubei/v1/player?prettyPrint=false",
			      headers, body, strlen(body), &res, herr, sizeof(herr));
	free(body);
	if (rr != 0) { snprintf(err, errlen, "Sin respuesta: %.120s", herr); return NULL; }
	if (res.status != 200) {
		snprintf(err, errlen, "YouTube respondió HTTP %d", res.status);
		http_response_free(&res);
		return NULL;
	}
	cJSON *json = cJSON_ParseWithLength(res.body, res.len);
	http_response_free(&res);
	if (!json) { snprintf(err, errlen, "Respuesta ilegible"); return NULL; }

	const cJSON *ps = cJSON_GetObjectItemCaseSensitive(json, "playabilityStatus");
	const cJSON *st = cJSON_GetObjectItemCaseSensitive(ps, "status");
	const cJSON *reason = cJSON_GetObjectItemCaseSensitive(ps, "reason");
	if (!cJSON_IsString(st) || strcmp(st->valuestring, "OK") != 0) {
		const char *s = cJSON_IsString(st) ? st->valuestring : "?";
		if (!strcmp(s, "LOGIN_REQUIRED"))
			snprintf(err, errlen, "Bloqueado: pide iniciar sesión (antibots)");
		else
			snprintf(err, errlen, "%s: %.100s", s,
				 cJSON_IsString(reason) ? reason->valuestring : "sin motivo");
		cJSON_Delete(json);
		return NULL;
	}

	return json;
}

void yt_probe(const char *video_id, int idx, yt_probe_result *r)
{
	const struct client_def *c = &clients[idx];
	char err[160];
	memset(r, 0, sizeof(*r));
	snprintf(r->client, sizeof(r->client), "%s", c->label);

	cJSON *json = player_call(video_id, c, r->detail, sizeof(r->detail));
	if (!json) return;

	const cJSON *sd = cJSON_GetObjectItemCaseSensitive(json, "streamingData");
	const cJSON *lists[2] = {
		cJSON_GetObjectItemCaseSensitive(sd, "formats"),
		cJSON_GetObjectItemCaseSensitive(sd, "adaptiveFormats"),
	};
	int direct = 0, ciphered = 0, best_adaptive = 0, muxed = 0;
	const char *test_url = NULL;
	for (int k = 0; k < 2; k++) {
		const cJSON *f;
		cJSON_ArrayForEach(f, lists[k]) {
			const cJSON *url = cJSON_GetObjectItemCaseSensitive(f, "url");
			if (cJSON_GetObjectItemCaseSensitive(f, "signatureCipher")) { ciphered++; continue; }
			if (!cJSON_IsString(url)) continue;
			direct++;
			if (!strstr(mime_of(f), "avc1")) continue;
			int h = int_of(f, "height");
			if (k == 0) {                       /* video+audio en un archivo */
				if (h > muxed) { muxed = h; test_url = url->valuestring; }
			} else if (h <= 720 && h > best_adaptive) {
				best_adaptive = h;
				if (!test_url) test_url = url->valuestring;
			}
		}
	}
	int has_hls = cJSON_IsString(cJSON_GetObjectItemCaseSensitive(sd, "hlsManifestUrl"));

	if (!test_url) {
		if (ciphered)
			snprintf(r->detail, sizeof(r->detail), "Enlaces cifrados (%d): hay que descifrarlos", ciphered);
		else if (has_hls)
			snprintf(r->detail, sizeof(r->detail), "Solo HLS (lista de pedazos), sin H.264 directo");
		else
			snprintf(r->detail, sizeof(r->detail), "Sin formatos H.264 directos (%d enlaces)", direct);
		cJSON_Delete(json);
		return;
	}

	/* Prueba real: bajar los primeros 64 KB. */
	char *url = strdup(test_url);
	cJSON_Delete(json);
	char rng[512];
	snprintf(rng, sizeof(rng), "Range: bytes=0-65535\r\n%s%s%s",
		 c->user_agent ? "User-Agent: " : "", c->user_agent ? c->user_agent : "",
		 c->user_agent ? "\r\n" : "");
	http_response res;
	int rr = http_request("GET", url, rng, NULL, 0, &res, err, sizeof(err));
	free(url);
	if (rr != 0) {
		snprintf(r->detail, sizeof(r->detail), "Enlace OK pero la descarga falló: %.100s", err);
		return;
	}
	if (res.status == 200 || res.status == 206) {
		r->ok = 1;
		if (muxed && best_adaptive)
			snprintf(r->detail, sizeof(r->detail),
				 "¡Funciona! %dp en un archivo, y hasta %dp por separado", muxed, best_adaptive);
		else if (muxed)
			snprintf(r->detail, sizeof(r->detail), "¡Funciona! %dp en un archivo", muxed);
		else
			snprintf(r->detail, sizeof(r->detail), "¡Funciona! Video aparte hasta %dp", best_adaptive);
	} else {
		snprintf(r->detail, sizeof(r->detail), "Enlace entregado pero bloqueado (HTTP %d)", res.status);
	}
	http_response_free(&res);
}

/* ------------------------------------------------------------------ */
/* Enlace para reproducir                                              */
/* ------------------------------------------------------------------ */

static const char *str_of(const cJSON *f, const char *key)
{
	const cJSON *v = cJSON_GetObjectItemCaseSensitive(f, key);
	return cJSON_IsString(v) ? v->valuestring : NULL;
}

/* El mejor formato H.264 de la lista con altura <= max_h (30 fps antes que 60
 * a la misma altura). Nota: en la v0.13.1 se probo bajar los de 720p60 a
 * 480p30 y en la consola esa version nunca llego a arrancar. */
static const cJSON *pick_video(const cJSON *list, int max_h)
{
	const cJSON *f, *best = NULL;
	int best_h = 0, best_fps = 0;
	cJSON_ArrayForEach(f, list) {
		const char *mime = mime_of(f);
		if (!str_of(f, "url") || !strstr(mime, "video/mp4") || !strstr(mime, "avc1")) continue;
		int h = int_of(f, "height"), fps = int_of(f, "fps");
		if (h > max_h || h <= 0) continue;
		if (h > best_h || (h == best_h && fps < best_fps)) {
			best = f; best_h = h; best_fps = fps;
		}
	}
	return best;
}

/* Audio AAC en MP4 (el itag 140, 128 kb/s, si esta). */
static const cJSON *pick_audio(const cJSON *list)
{
	const cJSON *f, *best = NULL;
	cJSON_ArrayForEach(f, list) {
		if (!str_of(f, "url") || !strstr(mime_of(f), "audio/mp4")) continue;
		if (int_of(f, "itag") == 140) return f;
		if (!best) best = f;
	}
	return best;
}

int yt_get_stream(const char *video_id, int max_height, yt_stream *out, char *err, int errlen)
{
	char why[160] = "";
	memset(out, 0, sizeof(*out));
	for (int i = 0; i < CLIENT_COUNT; i++) {
		const struct client_def *c = &clients[i];
		char e[160];
		cJSON *json = player_call(video_id, c, e, sizeof(e));
		if (!json) {
			if (!why[0]) snprintf(why, sizeof(why), "%s: %.120s", c->label, e);
			continue;
		}
		const cJSON *sd = cJSON_GetObjectItemCaseSensitive(json, "streamingData");
		const cJSON *muxed_list = cJSON_GetObjectItemCaseSensitive(sd, "formats");
		const cJSON *adaptive = cJSON_GetObjectItemCaseSensitive(sd, "adaptiveFormats");
		if (max_height < 0) {   /* musica: solo el audio (unos 16 KB/s) */
			const cJSON *a = pick_audio(adaptive);
			if (!a) {
				if (!why[0]) snprintf(why, sizeof(why), "%s: sin audio AAC", c->label);
				cJSON_Delete(json);
				continue;
			}
			out->url = strdup(str_of(a, "url"));
			out->itag = int_of(a, "itag");
			out->height = 0;
			out->fps = 0;
			goto found;
		}
		const cJSON *muxed = pick_video(muxed_list, max_height);
		const cJSON *vid = NULL, *aud = NULL;
		if (max_height > 360 || !muxed) {
			vid = pick_video(adaptive, max_height);
			aud = pick_audio(adaptive);
			if (vid && aud && muxed && int_of(vid, "height") <= int_of(muxed, "height"))
				vid = aud = NULL;   /* no gana calidad: mejor el archivo junto */
		}
		if (!(vid && aud) && !muxed) {
			if (!why[0]) snprintf(why, sizeof(why), "%s: sin formatos H.264 directos", c->label);
			cJSON_Delete(json);
			continue;
		}
		if (vid && aud) {
			out->url = strdup(str_of(vid, "url"));
			out->itag = int_of(vid, "itag");
			out->audio_url = strdup(str_of(aud, "url"));
			out->audio_itag = int_of(aud, "itag");
			out->height = int_of(vid, "height");
			out->fps = int_of(vid, "fps");
		} else {
			out->url = strdup(str_of(muxed, "url"));
			out->itag = int_of(muxed, "itag");
			out->height = int_of(muxed, "height");
			out->fps = int_of(muxed, "fps");
		}
found:
		out->client = i;
		snprintf(out->client_name, sizeof(out->client_name), "%s", c->label);
		if (c->user_agent)
			snprintf(out->headers, sizeof(out->headers), "User-Agent: %s\r\n", c->user_agent);
		const cJSON *vd = cJSON_GetObjectItemCaseSensitive(json, "videoDetails");
		const char *t = str_of(vd, "title"), *l = str_of(vd, "lengthSeconds");
		if (t) snprintf(out->title, sizeof(out->title), "%s", t);
		if (l) out->length_s = atoi(l);
		cJSON_Delete(json);
		return 0;
	}
	snprintf(err, errlen, "%s", why[0] ? why : "Ningún cliente dio el video");
	return -1;
}

char *yt_refresh_url(const char *video_id, int client, int itag)
{
	char e[160];
	if (client < 0 || client >= CLIENT_COUNT) return NULL;
	cJSON *json = player_call(video_id, &clients[client], e, sizeof(e));
	if (!json) return NULL;
	const cJSON *sd = cJSON_GetObjectItemCaseSensitive(json, "streamingData");
	const char *lists[2] = { "formats", "adaptiveFormats" };
	char *url = NULL;
	for (int k = 0; k < 2 && !url; k++) {
		const cJSON *f;
		cJSON_ArrayForEach(f, cJSON_GetObjectItemCaseSensitive(sd, lists[k]))
			if (int_of(f, "itag") == itag && str_of(f, "url")) { url = strdup(str_of(f, "url")); break; }
	}
	cJSON_Delete(json);
	return url;
}

void yt_stream_free(yt_stream *s)
{
	free(s->url);
	free(s->audio_url);
	s->url = s->audio_url = NULL;
}
