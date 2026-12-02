#ifndef NOCHETV_CONFIG_H
#define NOCHETV_CONFIG_H

#include <stdint.h>

typedef struct {
	int video_quality;   /* indice en quality_labels */
	int display_mode;    /* indice en display_labels */
	int margin;          /* indice en margin_labels */
	int region;          /* indice en region_labels */
	int dns;             /* indice en dns_labels */
	int autoplay;        /* 0 = no, 1 = si */
	char last_query[128];
} config_t;

extern config_t cfg;

/* Tablas de opciones (para la pantalla de Ajustes). */
extern const char *const quality_labels[];  extern const int quality_count;
extern const char *const display_labels[];  extern const int display_count;
extern const char *const margin_labels[];   extern const int margin_count;
extern const char *const region_labels[];   extern const int region_count;
extern const char *const dns_labels[];      extern const int dns_count;

int         config_video_mode(void);     /* VIDEO_MODE_* de libxenon */
int         config_margin_percent(void); /* -1 = automatico */
const char *config_region_code(void);    /* "CO", "MX", ... */
const char *config_region_name(void);
uint32_t    config_dns_ip(void);         /* 0 = router */
int         config_quality_height(void); /* 240, 360, 480, 720 */

void config_defaults(void);
/* Busca una memoria USB y lee nochetv360.cfg. 0 = leido. */
int  config_load(void);
int  config_save(void);
/* Nombre del dispositivo donde se guarda ("uda0") o NULL si no hay USB. */
const char *config_device(void);

#endif
