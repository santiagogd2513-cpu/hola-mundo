/*
 * Ajustes de la app, guardados como texto (clave=valor) en xenoncast.cfg,
 * junto al .xex.
 */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include "config.h"

config_t cfg;

#define COUNT(a) (int)(sizeof(a) / sizeof((a)[0]))

const char *const quality_labels[] = { "240p", "360p", "480p", "720p (experimental)" };
static const int quality_heights[] = { 240, 360, 480, 720 };
const int quality_count = COUNT(quality_labels);

/* Con xsdk la app dibuja a 720p y la consola la escala a la salida que tenga
 * configurada en sus propios ajustes. */
const char *const display_labels[] = { "720p (la consola la escala)" };
const int display_count = COUNT(display_labels);

const char *const margin_labels[] = { "Automático", "Sin margen", "Pequeño (3%)", "Mediano (5%)", "Grande (8%)" };
static const int margin_percents[] = { -1, 0, 3, 5, 8 };
const int margin_count = COUNT(margin_labels);

const char *const region_labels[] = {
	"Colombia", "México", "España", "Argentina", "Chile", "Perú",
	"Venezuela", "Ecuador", "Estados Unidos",
};
static const char *const region_codes[] = { "CO", "MX", "ES", "AR", "CL", "PE", "VE", "EC", "US" };
const int region_count = COUNT(region_labels);

static char device[16];

int config_margin_percent(void)   { return margin_percents[cfg.margin]; }
const char *config_region_code(void) { return region_codes[cfg.region]; }
const char *config_region_name(void) { return region_labels[cfg.region]; }
int config_quality_height(void)   { return quality_heights[cfg.video_quality]; }
const char *config_device(void)   { return device[0] ? device : NULL; }

void config_defaults(void)
{
	memset(&cfg, 0, sizeof(cfg));
	cfg.video_quality = 2;   /* 480p */
	cfg.display_mode = 0;
	cfg.margin = 0;
	cfg.region = 0;          /* Colombia */
	cfg.autoplay = 1;
}

static void clamp(int *v, int count)
{
	if (*v < 0 || *v >= count) *v = 0;
}

/* Los ajustes van junto al .xex: game:/ es la carpeta desde donde se abrio. */
static int find_usb(void)
{
	snprintf(device, sizeof(device), "game");
	return 0;
}

static void cfg_path(char *out, int len)
{
	snprintf(out, len, "%s:/xenoncast.cfg", device);
}

int config_load(void)
{
	char path[64], line[256];
	config_defaults();
	if (find_usb() != 0) return -1;
	cfg_path(path, sizeof(path));
	FILE *f = fopen(path, "r");
	if (!f) f = fopen("game:/nochetv360.cfg", "r");   /* ajustes del nombre anterior */
	if (!f) return -1;
	while (fgets(line, sizeof(line), f)) {
		char *eq = strchr(line, '=');
		if (!eq) continue;
		*eq = 0;
		char *v = eq + 1;
		v[strcspn(v, "\r\n")] = 0;
		if (!strcmp(line, "video_quality")) cfg.video_quality = atoi(v);
		else if (!strcmp(line, "display_mode")) cfg.display_mode = atoi(v);
		else if (!strcmp(line, "margin")) cfg.margin = atoi(v);
		else if (!strcmp(line, "region")) cfg.region = atoi(v);
		else if (!strcmp(line, "autoplay")) cfg.autoplay = atoi(v) ? 1 : 0;
		else if (!strcmp(line, "last_query")) snprintf(cfg.last_query, sizeof(cfg.last_query), "%s", v);
	}
	fclose(f);
	clamp(&cfg.video_quality, quality_count);
	clamp(&cfg.display_mode, display_count);
	clamp(&cfg.margin, margin_count);
	clamp(&cfg.region, region_count);
	return 0;
}

int config_save(void)
{
	char path[64];
	if (!device[0] && find_usb() != 0) return -1;
	cfg_path(path, sizeof(path));
	FILE *f = fopen(path, "w");
	if (!f) return -1;
	fprintf(f, "# XenonCast - ajustes\n");
	fprintf(f, "video_quality=%d\n", cfg.video_quality);
	fprintf(f, "display_mode=%d\n", cfg.display_mode);
	fprintf(f, "margin=%d\n", cfg.margin);
	fprintf(f, "region=%d\n", cfg.region);
	fprintf(f, "autoplay=%d\n", cfg.autoplay);
	fprintf(f, "last_query=%s\n", cfg.last_query);
	fclose(f);
	return 0;
}
