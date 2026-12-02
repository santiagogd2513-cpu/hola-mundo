#include <stdio.h>
#include <string.h>
#include <strings.h>

#include "history.h"

#define HIST_FILE "game:/xenoncast_busquedas.txt"

static char items[HIST_MAX][128];
static int count;

int hist_count(void) { return count; }
const char *hist_get(int i) { return i >= 0 && i < count ? items[i] : ""; }

void hist_load(void)
{
	char line[160];
	count = 0;
	FILE *f = fopen(HIST_FILE, "r");
	if (!f) return;
	while (count < HIST_MAX && fgets(line, sizeof(line), f)) {
		line[strcspn(line, "\r\n")] = 0;
		if (line[0]) snprintf(items[count++], sizeof(items[0]), "%.127s", line);
	}
	fclose(f);
}

int hist_save(void)
{
	FILE *f = fopen(HIST_FILE, "w");
	if (!f) return -1;
	for (int i = 0; i < count; i++) fprintf(f, "%s\n", items[i]);
	fclose(f);
	return 0;
}

void hist_remove(int i)
{
	if (i < 0 || i >= count) return;
	memmove(items[i], items[i + 1], sizeof(items[0]) * (count - i - 1));
	count--;
}

void hist_add(const char *q)
{
	char tmp[128];
	snprintf(tmp, sizeof(tmp), "%s", q);
	for (int i = 0; i < count; i++)
		if (!strcasecmp(items[i], tmp)) { hist_remove(i); break; }
	if (count == HIST_MAX) count--;
	memmove(items[1], items[0], sizeof(items[0]) * count);
	snprintf(items[0], sizeof(items[0]), "%s", tmp);
	count++;
}

void hist_clear(void) { count = 0; }
