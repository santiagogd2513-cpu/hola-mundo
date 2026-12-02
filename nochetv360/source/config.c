/*
 * Ajustes de la app, guardados como texto (clave=valor) en la raiz de la
 * memoria USB: nochetv360.cfg
 */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include <xenos/xenos.h>

#include "config.h"
#include "net.h"

config_t cfg;

#define COUNT(a) (int)(sizeof(a) / sizeof((a)[0]))

const char *const quality_labels[] = { "240p", "360p", "480p", "720p (experimental)" };
static const int quality_heights[] = { 240, 360, 480, 720 };
const int quality_count = COUNT(quality_labels);

const char *const display_labels[] = {
	"Automática", "720p (HDMI)", "720p (componente)", "480p (componente)",
	"VGA 1280x720", "VGA 640x480",
};
static const int display_modes[] = {
	VIDEO_MODE_AUTO, VIDEO_MODE_HDMI_720P, VIDEO_MODE_YUV_720P,
	VIDEO_MODE_YUV_480P, VIDEO_MODE_VGA_1280x720, VIDEO_MODE_VGA_640x480,
};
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

const char *const dns_labels[] = { "Router", "Cloudflare (1.1.1.1)", "Google (8.8.8.8)", "Quad9 (9.9.9.9)" };
static const uint32_t dns_ips[] = { 0, NET_IP(1, 1, 1, 1), NET_IP(8, 8, 8, 8), NET_IP(9, 9, 9, 9) };
const int dns_count = COUNT(dns_labels);

static char device[16];

int config_video_mode(void)       { return display_modes[cfg.display_mode]; }
int config_margin_percent(void)   { return margin_percents[cfg.margin]; }
const char *config_region_code(void) { return region_codes[cfg.region]; }
const char *config_region_name(void) { return region_labels[cfg.region]; }
uint32_t config_dns_ip(void)      { return dns_ips[cfg.dns]; }
int config_quality_height(void)   { return quality_heights[cfg.video_quality]; }
const char *config_device(void)   { return device[0] ? device : NULL; }

void config_defaults(void)
{
	memset(&cfg, 0, sizeof(cfg));
	cfg.video_quality = 2;   /* 480p */
	cfg.display_mode = 0;
	cfg.margin = 0;
	cfg.region = 0;          /* Colombia */
	cfg.dns = 1;             /* Cloudflare */
	cfg.autoplay = 1;
}

static void clamp(int *v, int count)
{
	if (*v < 0 || *v >= count) *v = 0;
}

int bdev_enum(int handle, const char **name);   /* libxenon (newlib.c) */

static int find_usb(void)
{
	const char *name;
	int h = -1;
	device[0] = 0;
	while ((h = bdev_enum(h, &name)) >= 0) {
		if (!strncmp(name, "ud", 2)) {
			snprintf(device, sizeof(device), "%s", name);
			return 0;
		}
	}
	return -1;
}

static void cfg_path(char *out, int len)
{
	snprintf(out, len, "%s:/nochetv360.cfg", device);
}

int config_load(void)
{
	char path[64], line[256];
	config_defaults();
	if (find_usb() != 0) return -1;
	cfg_path(path, sizeof(path));
	FILE *f = fopen(path, "r");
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
		else if (!strcmp(line, "dns")) cfg.dns = atoi(v);
		else if (!strcmp(line, "autoplay")) cfg.autoplay = atoi(v) ? 1 : 0;
		else if (!strcmp(line, "last_query")) snprintf(cfg.last_query, sizeof(cfg.last_query), "%s", v);
	}
	fclose(f);
	clamp(&cfg.video_quality, quality_count);
	clamp(&cfg.display_mode, display_count);
	clamp(&cfg.margin, margin_count);
	clamp(&cfg.region, region_count);
	clamp(&cfg.dns, dns_count);
	return 0;
}

int config_save(void)
{
	char path[64];
	if (!device[0] && find_usb() != 0) return -1;
	cfg_path(path, sizeof(path));
	FILE *f = fopen(path, "w");
	if (!f) return -1;
	fprintf(f, "# NocheTV 360 - ajustes\n");
	fprintf(f, "video_quality=%d\n", cfg.video_quality);
	fprintf(f, "display_mode=%d\n", cfg.display_mode);
	fprintf(f, "margin=%d\n", cfg.margin);
	fprintf(f, "region=%d\n", cfg.region);
	fprintf(f, "dns=%d\n", cfg.dns);
	fprintf(f, "autoplay=%d\n", cfg.autoplay);
	fprintf(f, "last_query=%s\n", cfg.last_query);
	fclose(f);
	return 0;
}
