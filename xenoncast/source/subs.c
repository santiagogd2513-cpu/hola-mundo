#include <stdio.h>
#include <string.h>

#include "subs.h"

#define SUBS_FILE "game:/xenoncast_canales.txt"

static struct { char id[32]; char name[96]; } items[SUBS_MAX];
static int count;

int subs_count(void) { return count; }
const char *subs_id(int i) { return i >= 0 && i < count ? items[i].id : ""; }
const char *subs_name(int i) { return i >= 0 && i < count ? items[i].name : ""; }

void subs_load(void)
{
	char line[200];
	count = 0;
	FILE *f = fopen(SUBS_FILE, "r");
	if (!f) return;
	while (count < SUBS_MAX && fgets(line, sizeof(line), f)) {
		line[strcspn(line, "\r\n")] = 0;
		char *tab = strchr(line, '\t');
		if (!tab) continue;
		*tab = 0;
		snprintf(items[count].id, sizeof(items[0].id), "%.31s", line);
		snprintf(items[count].name, sizeof(items[0].name), "%.95s", tab + 1);
		if (items[count].id[0]) count++;
	}
	fclose(f);
}

int subs_save(void)
{
	FILE *f = fopen(SUBS_FILE, "w");
	if (!f) return -1;
	for (int i = 0; i < count; i++) fprintf(f, "%s\t%s\n", items[i].id, items[i].name);
	fclose(f);
	return 0;
}

int subs_has(const char *id)
{
	for (int i = 0; i < count; i++)
		if (!strcmp(items[i].id, id)) return 1;
	return 0;
}

void subs_add(const char *id, const char *name)
{
	if (!id[0] || subs_has(id) || count >= SUBS_MAX) return;
	snprintf(items[count].id, sizeof(items[0].id), "%.31s", id);
	snprintf(items[count].name, sizeof(items[0].name), "%.95s", name);
	for (char *p = items[count].name; *p; p++) if (*p == '\t') *p = ' ';
	count++;
}

void subs_remove(const char *id)
{
	for (int i = 0; i < count; i++)
		if (!strcmp(items[i].id, id)) {
			memmove(&items[i], &items[i + 1], sizeof(items[0]) * (count - i - 1));
			count--;
			return;
		}
}
