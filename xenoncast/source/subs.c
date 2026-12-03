#include <stdio.h>
#include <string.h>

#include "subs.h"

#define SUBS_FILE "game:/xenoncast_canales.txt"

static struct {
	char id[32];
	char name[96];
	char avatar[320];
	char seen[16];     /* el video mas nuevo que ya viste */
	char newest[16];   /* el video mas nuevo que tiene el canal (en memoria) */
} items[SUBS_MAX];
static int count;

int subs_count(void) { return count; }
const char *subs_id(int i) { return i >= 0 && i < count ? items[i].id : ""; }
const char *subs_name(int i) { return i >= 0 && i < count ? items[i].name : ""; }
const char *subs_avatar(int i) { return i >= 0 && i < count ? items[i].avatar : ""; }

static void copy_clean(char *dst, int len, const char *src)
{
	int n = 0;
	if (src && src != dst)
		for (; src[n] && n < len - 1; n++)
			dst[n] = (src[n] == '\t' || src[n] == '\n' || src[n] == '\r') ? ' ' : src[n];
	if (src != dst) dst[n] = 0;
}

/* Parte la linea por tabuladores. */
static char *next_field(char **p)
{
	char *s = *p;
	if (!s) return "";
	char *tab = strchr(s, '\t');
	if (tab) { *tab = 0; *p = tab + 1; } else *p = NULL;
	return s;
}

void subs_load(void)
{
	char line[600];
	count = 0;
	FILE *f = fopen(SUBS_FILE, "r");
	if (!f) return;
	while (count < SUBS_MAX && fgets(line, sizeof(line), f)) {
		line[strcspn(line, "\r\n")] = 0;
		char *p = line;
		const char *id = next_field(&p);
		const char *name = next_field(&p);
		const char *avatar = next_field(&p);
		const char *seen = next_field(&p);
		if (!id[0]) continue;
		memset(&items[count], 0, sizeof(items[0]));
		copy_clean(items[count].id, sizeof(items[0].id), id);
		copy_clean(items[count].name, sizeof(items[0].name), name);
		copy_clean(items[count].avatar, sizeof(items[0].avatar), avatar);
		copy_clean(items[count].seen, sizeof(items[0].seen), seen);
		count++;
	}
	fclose(f);
}

int subs_save(void)
{
	FILE *f = fopen(SUBS_FILE, "w");
	if (!f) return -1;
	for (int i = 0; i < count; i++)
		fprintf(f, "%s\t%s\t%s\t%s\n", items[i].id, items[i].name, items[i].avatar, items[i].seen);
	fclose(f);
	return 0;
}

int subs_index(const char *id)
{
	if (!id || !id[0]) return -1;
	for (int i = 0; i < count; i++)
		if (!strcmp(items[i].id, id)) return i;
	return -1;
}

int subs_has(const char *id) { return subs_index(id) >= 0; }

void subs_add(const char *id, const char *name, const char *avatar, const char *newest)
{
	if (!id[0] || subs_has(id) || count >= SUBS_MAX) return;
	memset(&items[count], 0, sizeof(items[0]));
	copy_clean(items[count].id, sizeof(items[0].id), id);
	copy_clean(items[count].name, sizeof(items[0].name), name);
	copy_clean(items[count].avatar, sizeof(items[0].avatar), avatar);
	/* Al seguirlo, lo que ya tiene no cuenta como nuevo. */
	copy_clean(items[count].newest, sizeof(items[0].newest), newest);
	copy_clean(items[count].seen, sizeof(items[0].seen), newest);
	count++;
}

void subs_remove(const char *id)
{
	int i = subs_index(id);
	if (i < 0) return;
	memmove(&items[i], &items[i + 1], sizeof(items[0]) * (count - i - 1));
	count--;
}

void subs_update(int i, const char *name, const char *avatar, const char *newest)
{
	if (i < 0 || i >= count) return;
	if (name && name[0]) copy_clean(items[i].name, sizeof(items[0].name), name);
	if (avatar && avatar[0]) copy_clean(items[i].avatar, sizeof(items[0].avatar), avatar);
	if (newest && newest[0]) {
		copy_clean(items[i].newest, sizeof(items[0].newest), newest);
		/* Canal guardado por una version vieja: empieza sin aviso. */
		if (!items[i].seen[0]) copy_clean(items[i].seen, sizeof(items[0].seen), newest);
	}
}

int subs_is_new(int i)
{
	if (i < 0 || i >= count) return 0;
	return items[i].newest[0] && items[i].seen[0] && strcmp(items[i].newest, items[i].seen) != 0;
}

int subs_any_new(void)
{
	for (int i = 0; i < count; i++)
		if (subs_is_new(i)) return 1;
	return 0;
}

int subs_mark_seen(int i)
{
	if (!subs_is_new(i)) return 0;
	copy_clean(items[i].seen, sizeof(items[0].seen), items[i].newest);
	return 1;
}

int subs_saw_video(const char *channel_id, const char *video_id)
{
	int i = subs_index(channel_id);
	if (i < 0 || !video_id || strcmp(items[i].newest, video_id) != 0) return 0;
	return subs_mark_seen(i);
}
