/*
 * Pacific Atmosphere Engine: la configuración (pacific_atmosphere.ini). Sin nada del juego: se prueba en el PC.
 * Formato: «clave = valor», una por línea; «#» o «;» son comentarios; las [secciones] son solo para leer mejor.
 */
#ifndef PAE_CONFIG_H
#define PAE_CONFIG_H

#include <stdint.h>
#include <stdbool.h>

enum { PAE_NAME = 48 };

typedef struct {
    uint8_t enabled, debug_hud, missions_keep, sandstorms, rain_curtains, clouds, bolts, modifiers, auto_quality;
    uint8_t max_storms, max_curtains, target_fps;
    uint16_t storm_rate, time_scale, lightning_rate, transition_seconds;
    uint32_t seed;
    uint16_t curtain_distance, flash_distance, thunder_distance;
    char curtain_effect[PAE_NAME], cloud_effect[PAE_NAME], bolt_effect[PAE_NAME];
    char thunder_sound[PAE_NAME], thunder_soundset[PAE_NAME];
    char fog_modifier[PAE_NAME], sand_modifier[PAE_NAME], storm_modifier[PAE_NAME], wet_modifier[PAE_NAME];
} PaeConfig;

static void pae_copy(char *out, const char *text, unsigned n)
{
    unsigned i = 0;
    while (i + 1 < PAE_NAME && i < n && text[i]) { out[i] = text[i]; ++i; }
    out[i] = 0;
}

static void pae_config_defaults(PaeConfig *c)
{
    for (unsigned i = 0; i < sizeof *c; ++i) ((unsigned char *)c)[i] = 0;
    c->enabled = 1;
    c->sandstorms = c->rain_curtains = c->clouds = c->bolts = c->modifiers = c->auto_quality = 1;
    c->max_storms = 4;
    c->max_curtains = 3;
    c->target_fps = 30;
    c->storm_rate = c->time_scale = c->lightning_rate = 100;
    c->transition_seconds = 25;
    c->curtain_distance = 9000;
    c->flash_distance = 2500;
    c->thunder_distance = 12000;
    pae_copy(c->curtain_effect, "pae_rain_curtain", PAE_NAME);
    pae_copy(c->cloud_effect, "pae_storm_cloud", PAE_NAME);
    pae_copy(c->bolt_effect, "pae_lightning_bolt", PAE_NAME);
    pae_copy(c->fog_modifier, "pae_fog", PAE_NAME);
    pae_copy(c->sand_modifier, "pae_sand", PAE_NAME);
    pae_copy(c->storm_modifier, "pae_storm", PAE_NAME);
    pae_copy(c->wet_modifier, "pae_wet", PAE_NAME);
}

static bool pae_same(const char *a, unsigned n, const char *b)
{
    unsigned i = 0;
    for (; i < n; ++i) {
        char x = a[i], y = b[i];
        if (x >= 'A' && x <= 'Z') x = (char)(x - 'A' + 'a');
        if (x != y) return false;
    }
    return b[i] == 0;
}

static uint32_t pae_number(const char *v, unsigned n, uint32_t lo, uint32_t hi, uint32_t fallback)
{
    uint32_t x = 0;
    unsigned i = 0;
    if (n >= 2 && (pae_same(v, n, "si") || pae_same(v, n, "yes") || pae_same(v, n, "on"))) return 1 < lo ? lo : 1;
    if (pae_same(v, n, "no") || pae_same(v, n, "off")) return 0 < lo ? lo : 0;
    for (; i < n && v[i] >= '0' && v[i] <= '9'; ++i) {
        x = x * 10u + (uint32_t)(v[i] - '0');
        if (x > 100000000u) return fallback;
    }
    if (!i) return fallback;
    return x < lo ? lo : x > hi ? hi : x;
}

static void pae_config_line(PaeConfig *c, const char *k, unsigned kn, const char *v, unsigned vn)
{
#define NUM(key, field, lo, hi) if (pae_same(k, kn, key)) { c->field = (__typeof__(c->field))pae_number(v, vn, lo, hi, c->field); return; }
#define TXT(key, field) if (pae_same(k, kn, key)) { pae_copy(c->field, v, vn); return; }
    NUM("enabled", enabled, 0, 1)
    NUM("debug_hud", debug_hud, 0, 1)
    NUM("missions_keep", missions_keep, 0, 1)
    NUM("sandstorms", sandstorms, 0, 1)
    NUM("rain_curtains", rain_curtains, 0, 1)
    NUM("clouds", clouds, 0, 1)
    NUM("bolts", bolts, 0, 1)
    NUM("modifiers", modifiers, 0, 1)
    NUM("auto_quality", auto_quality, 0, 1)
    NUM("max_storms", max_storms, 1, 6)
    NUM("max_curtains", max_curtains, 0, 6)
    NUM("target_fps", target_fps, 15, 60)
    NUM("storm_rate", storm_rate, 0, 1000)
    NUM("time_scale", time_scale, 10, 1000)
    NUM("lightning_rate", lightning_rate, 0, 255)
    NUM("transition_seconds", transition_seconds, 3, 600)
    NUM("seed", seed, 0, 4000000000u)
    NUM("curtain_distance", curtain_distance, 1000, 20000)
    NUM("flash_distance", flash_distance, 0, 20000)
    NUM("thunder_distance", thunder_distance, 0, 30000)
    TXT("curtain_effect", curtain_effect)
    TXT("cloud_effect", cloud_effect)
    TXT("bolt_effect", bolt_effect)
    TXT("thunder_sound", thunder_sound)
    TXT("thunder_soundset", thunder_soundset)
    TXT("fog_modifier", fog_modifier)
    TXT("sand_modifier", sand_modifier)
    TXT("storm_modifier", storm_modifier)
    TXT("wet_modifier", wet_modifier)
#undef NUM
#undef TXT
}

static bool pae_space(char ch) { return ch == ' ' || ch == '\t' || ch == '\r'; }

/* Lee el texto del .ini sobre los valores que ya tenga c. */
static void pae_config_text(PaeConfig *c, const char *text)
{
    const char *p = text;
    while (*p) {
        const char *line = p;
        while (*p && *p != '\n') ++p;
        const char *end = p;
        if (*p) ++p;
        while (line < end && pae_space(*line)) ++line;
        if (line == end || *line == '#' || *line == ';' || *line == '[') continue;
        const char *eq = line;
        while (eq < end && *eq != '=') ++eq;
        if (eq == end) continue;
        const char *ke = eq;
        while (ke > line && pae_space(ke[-1])) --ke;
        const char *v = eq + 1, *ve = end;
        while (v < ve && pae_space(*v)) ++v;
        // Comentario al final de la línea.
        for (const char *q = v; q < ve; ++q) if (*q == '#' || *q == ';') { ve = q; break; }
        while (ve > v && pae_space(ve[-1])) --ve;
        pae_config_line(c, line, (unsigned)(ke - line), v, (unsigned)(ve - v));
    }
}

#endif
