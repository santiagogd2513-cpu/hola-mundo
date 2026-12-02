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

int yt_search(const char *query, const char *hl, const char *gl,
	      yt_video *out, int max, char *err, int errlen)
{
	cJSON *req = cJSON_CreateObject();
	cJSON *ctx = cJSON_AddObjectToObject(req, "context");
	cJSON *client = cJSON_AddObjectToObject(ctx, "client");
	cJSON_AddStringToObject(client, "clientName", CLIENT_NAME);
	cJSON_AddStringToObject(client, "clientVersion", CLIENT_VERSION);
	cJSON_AddStringToObject(client, "hl", hl);
	cJSON_AddStringToObject(client, "gl", gl);
	cJSON_AddStringToObject(req, "query", query);
	cJSON_AddStringToObject(req, "params", "EgIQAQ==");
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
		snprintf(err, errlen, "YouTube respondio %d", res.status);
		http_response_free(&res);
		return -1;
	}

	cJSON *json = cJSON_ParseWithLength(res.body, res.len);
	http_response_free(&res);
	if (!json) { snprintf(err, errlen, "No se entendio la respuesta"); return -1; }

	int count = 0;
	walk(json, out, max, &count);
	cJSON_Delete(json);
	return count;
}

void yt_thumb_url(const char *id, char *out, int len)
{
	snprintf(out, len, "https://i.ytimg.com/vi/%s/mqdefault.jpg", id);
}
