#include <stdlib.h>
#include <string.h>

#define STB_IMAGE_IMPLEMENTATION
#define STBI_ONLY_JPEG
#define STBI_NO_STDIO
#define STBI_NO_FAILURE_STRINGS
#define STBI_NO_THREAD_LOCALS
#define STBI_NO_HDR
#define STBI_NO_LINEAR
#pragma GCC diagnostic push
#pragma GCC diagnostic ignored "-Wunused-value"
#include <stb_image.h>
#pragma GCC diagnostic pop

#include "http.h"
#include "yt.h"
#include "thumbs.h"

int thumb_load(const char *video_id, thumb_t *t)
{
	char url[160];
	yt_thumb_url(video_id, url, sizeof(url));
	return thumb_load_url(url, t);
}

int thumb_load_url(const char *url, thumb_t *t)
{
	char err[128];
	http_response res;
	thumb_free(t);
	t->state = -1;
	if (http_request("GET", url, NULL, NULL, 0, &res, err, sizeof(err)) != 0)
		return -1;
	if (res.status == 200 && res.len > 0) {
		int w, h, n;
		unsigned char *px = stbi_load_from_memory((const unsigned char *)res.body,
							  (int)res.len, &w, &h, &n, 3);
		if (px) {
			t->rgb = px;
			t->w = w;
			t->h = h;
			t->state = 1;
		}
	}
	http_response_free(&res);
	return t->state == 1 ? 0 : -1;
}

void thumb_free(thumb_t *t)
{
	if (t->rgb) stbi_image_free(t->rgb);
	memset(t, 0, sizeof(*t));
}
