#ifndef XENONCAST_CONFIG_H
#define XENONCAST_CONFIG_H

#include <stdint.h>

typedef struct {
	int video_quality;   /* indice en quality_labels */
	int display_mode;    /* indice en display_labels */
	int margin;          /* indice en margin_labels */
	int region;          /* indice en region_labels */
	int autoplay;        /* 0 = no, 1 = si */
	char last_query[128];
} config_t;

extern config_t cfg;

/* Tablas de opciones (para la pantalla de Ajustes). */
extern const char *const quality_labels[];  extern const int quality_count;
extern const char *const display_labels[];  extern const int display_count;
extern const char *const margin_labels[];   extern const int margin_count;
extern const char *const region_labels[];   extern const int region_count;

int         config_margin_percent(void); /* -1 = automatico */
const char *config_region_code(void);    /* "CO", "MX", ... */
const char *config_region_name(void);
int         config_quality_height(void); /* 240, 360, 480, 720 */

void config_defaults(void);
/* Lee xenoncast.cfg de la carpeta de la app. 0 = leido. */
int  config_load(void);
int  config_save(void);
/* Donde se guardan los ajustes ("game" = carpeta de la app). */
const char *config_device(void);

#endif
