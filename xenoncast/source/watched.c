#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "watched.h"

#define WATCH_FILE "game:/xenoncast_historial.txt"

static watch_entry items[WATCH_MAX];
static int count;

int watch_count(void) { return count; }
const watch_entry *watch_get(int i) { return i >= 0 && i < count ? &items[i] : NULL; }

/* Los campos van separados por tabuladores: quitarlos de los textos. */
static void clean(char *s)
{
	for (; *s; s++)
		if (*s == '\t' || *s == '\n' || *s == '\r') *s = ' ';
}

static char *field(char **p)
{
	char *s = *p, *t = strchr(s, '\t');
	if (t) { *t = 0; *p = t + 1; } else { *p = s + strlen(s); }
	return s;
}

void watch_load(void)
{
	static char line[1024];
	count = 0;
	FILE *f = fopen(WATCH_FILE, "r");
	if (!f) return;
	while (count < WATCH_MAX && fgets(line, sizeof(line), f)) {
		line[strcspn(line, "\r\n")] = 0;
		char *p = line;
		watch_entry *e = &items[count];
		memset(e, 0, sizeof(*e));
		snprintf(e->v.id, sizeof(e->v.id), "%s", field(&p));
		e->pos = atoi(field(&p));
		e->dur = atoi(field(&p));
		snprintf(e->v.length, sizeof(e->v.length), "%s", field(&p));
		snprintf(e->v.title, sizeof(e->v.title), "%s", field(&p));
		snprintf(e->v.channel, sizeof(e->v.channel), "%s", field(&p));
		snprintf(e->v.channel_id, sizeof(e->v.channel_id), "%s", field(&p));
		if (e->v.id[0]) count++;
	}
	fclose(f);
}

int watch_save(void)
{
	FILE *f = fopen(WATCH_FILE, "w");
	if (!f) return -1;
	for (int i = 0; i < count; i++) {
		const watch_entry *e = &items[i];
		fprintf(f, "%s\t%d\t%d\t%s\t%s\t%s\t%s\n", e->v.id, e->pos, e->dur,
			e->v.length, e->v.title, e->v.channel, e->v.channel_id);
	}
	fclose(f);
	return 0;
}

void watch_remove(int i)
{
	if (i < 0 || i >= count) return;
	memmove(&items[i], &items[i + 1], sizeof(items[0]) * (count - i - 1));
	count--;
}

void watch_record(const yt_video *v, int pos, int dur)
{
	for (int i = 0; i < count; i++)
		if (!strcmp(items[i].v.id, v->id)) { watch_remove(i); break; }
	if (count == WATCH_MAX) count--;
	memmove(&items[1], &items[0], sizeof(items[0]) * count);
	watch_entry *e = &items[0];
	memset(e, 0, sizeof(*e));
	e->v = *v;
	e->v.views[0] = e->v.published[0] = 0;   /* eso cambia: no lo guardamos */
	clean(e->v.title);
	clean(e->v.channel);
	clean(e->v.length);
	e->pos = pos < 0 ? 0 : pos;
	e->dur = dur < 0 ? 0 : dur;
	count++;
}

int watch_position(const char *id, int *dur)
{
	for (int i = 0; i < count; i++)
		if (!strcmp(items[i].v.id, id)) {
			if (dur) *dur = items[i].dur;
			return items[i].pos;
		}
	return -1;
}

void watch_clear(void) { count = 0; }
