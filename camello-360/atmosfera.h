/*
 * Camello 360 V1.13: el clima que se mueve (antes Pacific Atmosphere Engine). Viene solo, sin opción ni .ini.
 *
 * Cada fotograma (modo historia, sin misión ni cinemática, sin Los Santos Zombi):
 *   - avanza el modelo (atmos_model.h) con el reloj del juego y lee lo que se siente donde estás;
 *   - mezcla dos climas del juego con SET_CURR_WEATHER_STATE (la misma que usa replay_controller), acercándose al
 *     objetivo poco a poco: el cielo se cierra cuando la tormenta viene y se abre cuando se va;
 *   - viento (velocidad y dirección), capa de nubes del juego (Stormy 01 / Wispy / Cirrus);
 *   - un modificador de color si tu mod lo trae: camello_arena, camello_niebla, camello_tormenta, camello_mojado;
 *   - efectos lejanos si tu mod los trae (camello_cortina_lluvia, camello_nube_tormenta, camello_rayo);
 *   - rayos donde caen: destello del juego si es a menos de 2,5 km;
 *   - avisos: huracán formándose, llegando, el ojo, yéndose; tormenta de arena; la primera nevada.
 * El empuje del huracán y de la arena es el de V1.12 (clima.h), con la fuerza que da el modelo.
 * La versión «prueba» trae el recuadro de depuración arriba y el clima va 3 veces más rápido.
 */

#ifndef CAMELLO_ATMOSFERA_H
#define CAMELLO_ATMOSFERA_H

#include "atmos_model.h"

#define ATMOS_NATIVES(X) \
    X(AN_WEATHER_STATE, 0x82d66330, 0x693fb367)  /* SET_CURR_WEATHER_STATE (3 args, como en replay_controller) */ \
    X(AN_WIND_SPEED, 0x82d66568, 0x01f0aa06)     /* SET_WIND_SPEED */ \
    X(AN_WIND_DIR, 0x82d665c0, 0xf76dfbd7)       /* SET_WIND_DIRECTION */ \
    X(AN_CLOUD_HAT, 0x82d666a0, 0x73660d4d)      /* LOAD_CLOUD_HAT (nombre, segundos) */ \
    X(AN_TC_SET, 0x82d5f1b8, 0xcc11125d)         /* SET_TIMECYCLE_MODIFIER */ \
    X(AN_TC_STRENGTH, 0x82d5f230, 0xee237c24)    /* SET_TIMECYCLE_MODIFIER_STRENGTH */ \
    X(AN_TC_CLEAR, 0x82d4e6c0, 0x680497a5)       /* CLEAR_TIMECYCLE_MODIFIER */ \
    X(AN_FX_LOOP, 0x82d7c020, 0xcaa0c83f)        /* START_PARTICLE_FX_LOOPED_AT_COORD (12 args) */ \
    X(AN_FX_STOP, 0x82d7c050, 0x309e8e35)        /* STOP_PARTICLE_FX_LOOPED (2) */ \
    X(AN_FX_ALPHA, 0x82d5eac8, 0x1850364d)       /* SET_PARTICLE_FX_LOOPED_ALPHA (2) */ \
    X(AN_FX_ONCE, 0x82d5e980, 0xf61016d5)        /* START_PARTICLE_FX_NON_LOOPED_AT_COORD (11) */ \
    X(AN_LIGHTNING, 0x82d50c08, 0xdaba86b1)      /* FORCE_LIGHTNING_FLASH */ \
    X(AN_HOURS, 0x82d5a6d8, 0x9b505a3f)          /* GET_CLOCK_HOURS */ \
    X(AN_MINUTES, 0x82d5a6f0, 0x2796b6eb)        /* GET_CLOCK_MINUTES */ \
    X(AN_MONTH, 0x82d5a768, 0xbdc1e657)          /* GET_CLOCK_MONTH */ \
    X(AN_MISSION, 0x82d66020, 0x429155a2)        /* GET_MISSION_FLAG */ \
    X(AN_FRAME_TIME, 0x82d666d0, 0x0cee2b33)     /* GET_FRAME_TIME */ \
    X(AN_CLEAR_OVERRIDE, 0x82d50bf8, 0x75a6161c) /* CLEAR_OVERRIDE_WEATHER */ \
    X(AN_CLEAR_PERSIST, 0x82d50be8, 0xc6ced182)  /* CLEAR_WEATHER_TYPE_PERSIST */

#define ATMOS_ADDRESS(name, address, hash) static const uint32_t name = address;
ATMOS_NATIVES(ATMOS_ADDRESS)
#undef ATMOS_ADDRESS

/* Hashes (joaat) de los climas, en el orden de enum AtmWeather. */
static const uint32_t at_weather_hash[AW_COUNT] = {
    UINT32_C(0x97AA0A79), UINT32_C(0x36A83D84), UINT32_C(0x30FDAF5C), UINT32_C(0xBB898D2D),  // EXTRASUNNY CLEAR CLOUDS OVERCAST
    UINT32_C(0x54A69840), UINT32_C(0xB677829F), UINT32_C(0x6DB1A50D), UINT32_C(0xAE737644),  // RAIN THUNDER CLEARING FOGGY
    UINT32_C(0x10DCF4B5), UINT32_C(0x23FB812B), UINT32_C(0xEFB6EFF6), UINT32_C(0x27EA2814),  // SMOG SNOWLIGHT SNOW BLIZZARD
};

/* Lo que antes iba en el .ini: fijo en el plugin (nada que perder). */
#ifdef KL_TEST
enum { AT_TIME_SCALE = 300, AT_STORM_RATE = 200, AT_DEBUG = 1 };
#else
enum { AT_TIME_SCALE = 100, AT_STORM_RATE = 100, AT_DEBUG = 0 };
#endif
enum {
    AT_MAX_STORMS = 4, AT_TRANSITION_S = 25, AT_TARGET_FPS = 30, AT_MAX_CURTAINS = 3,
    AT_CURTAIN_M = 9000, AT_FLASH_M = 2500, AT_FX_SLOTS = 6,
};
static const char at_curtain_fx[] = "camello_cortina_lluvia", at_cloud_fx[] = "camello_nube_tormenta",
                  at_bolt_fx[] = "camello_rayo";
static const char at_mod_sand[] = "camello_arena", at_mod_fog[] = "camello_niebla", at_mod_storm[] = "camello_tormenta",
                  at_mod_wet[] = "camello_mojado";

typedef struct { uint32_t fx, cloud, storm_id; int32_t x, y; } AtFx;

static struct {
    bool verified, active, effects_on, yielding;
    Atmos model;
    AtmLocal here;
    int32_t px, py, pz;
    int32_t sky;
    uint32_t last_frame, next_sample, next_clock, next_wind, next_fx, next_tc;
    uint32_t strikes_done;
    AtFx fx[AT_FX_SLOTS];
    const char *tc_name, *cloud_hat;
    uint8_t quality, fx_fail, slow_s, fast_s;
    uint32_t frame_avg, quality_check;
    // avisos
    uint32_t warned_id, arrived_id, eye_id, gone_id;
    bool sand_told, snow_told;
    uint32_t test_hurricane_at;  // versión prueba: cuándo nace el huracán de prueba
} at;

static void at_check_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
    at.verified = true;
#define AT_CHECK(name, address, hash) if (!exact_code(name, hash)) at.verified = false;
    ATMOS_NATIVES(AT_CHECK)
#undef AT_CHECK
}

/* ------------------------------------------------------------------ números (sin coma flotante) */

static uint32_t at_ratio_bits(uint32_t numerator, uint32_t denominator)
{
    if (!numerator || !denominator) return 0;
    int exponent = 0;
    while (numerator >= denominator * 2u && denominator < 0x40000000u) { denominator *= 2u; ++exponent; }
    while (numerator >= denominator * 2u) { numerator /= 2u; ++exponent; }
    while (numerator < denominator) { numerator *= 2u; --exponent; }
    uint32_t fraction = 0;
    for (unsigned i = 0, remainder = numerator - denominator; i < 23; ++i) {
        remainder *= 2u;
        fraction <<= 1;
        if (remainder >= denominator) { ++fraction; remainder -= denominator; }
    }
    return ((uint32_t)(127 + exponent) << 23) | fraction;
}

static uint32_t at_int_bits(int32_t v)
{
    return v < 0 ? at_ratio_bits((uint32_t)-v, 1) | UINT32_C(0x80000000) : at_ratio_bits((uint32_t)v, 1);
}

/* Bits de float a milésimas (truncado). */
static int32_t at_milli(uint32_t raw)
{
    const int e = (int)((raw >> 23) & 255u) - 127;
    if (e < -11) return 0;
    if (e > 20) return raw >> 31 ? -2000000000 : 2000000000;
    const uint64_t scaled = (uint64_t)((raw & 0x7fffffu) | 0x800000u) * 1000u;
    const uint32_t v = (uint32_t)(e >= 23 ? scaled << (e - 23) : scaled >> (23 - e));
    return raw >> 31 ? -(int32_t)v : (int32_t)v;
}

/* ------------------------------------------------------------------ efectos */

static void at_fx_clear(AtFx *f)
{
    if (f->fx) CALL(AN_FX_STOP, f->fx, 0);
    if (f->cloud) CALL(AN_FX_STOP, f->cloud, 0);
    f->fx = f->cloud = f->storm_id = 0;
}

static void at_release_effects(void)
{
    for (unsigned i = 0; i < AT_FX_SLOTS; ++i) at_fx_clear(&at.fx[i]);
    if (at.tc_name) CALL0(AN_TC_CLEAR);
    at.tc_name = 0;
    at.effects_on = false;
}

static uint32_t at_fx_start(const char *name, int32_t x, int32_t y, int32_t z, uint32_t scale_pct)
{
    const uint32_t h = CALL(AN_FX_LOOP, (uintptr_t)name, at_int_bits(x), at_int_bits(y), at_int_bits(z), 0, 0, 0,
                            at_ratio_bits(scale_pct, 100), 0, 0, 0, 0);
    if (!h && at.fx_fail < 255) ++at.fx_fail;  // tu mod no trae el efecto: tras 6 fallos no se pide más
    return h;
}

/* Cortinas de lluvia y nubes de tormenta lejos (las cercanas son la lluvia del juego). */
static void at_fx_tick(void)
{
    const unsigned allowed = at.fx_fail < 6 ? (at.quality < AT_MAX_CURTAINS ? at.quality : AT_MAX_CURTAINS) : 0;
    uint8_t idx[AT_FX_SLOTS];
    uint32_t dist[AT_FX_SLOTS];
    const unsigned n = allowed ? atm_curtains(&at.model, at.px, at.py, 600, AT_CURTAIN_M, allowed, idx, dist) : 0;
    for (unsigned s = 0; s < AT_FX_SLOTS; ++s) {
        AtFx *f = &at.fx[s];
        if (!f->storm_id) continue;
        bool keep = false;
        for (unsigned k = 0; k < n; ++k) keep = keep || at.model.storms[idx[k]].id == f->storm_id;
        if (!keep) at_fx_clear(f);
    }
    for (unsigned k = 0; k < n; ++k) {
        const AtmStorm *st = &at.model.storms[idx[k]];
        AtFx *f = 0, *free_slot = 0;
        for (unsigned s = 0; s < AT_FX_SLOTS; ++s) {
            if (at.fx[s].storm_id == st->id) f = &at.fx[s];
            else if (!at.fx[s].storm_id && !free_slot) free_slot = &at.fx[s];
        }
        const int32_t x = st->x / 10, y = st->y / 10;
        // Los efectos fijos no se mueven: se vuelven a poner cada 200 m que avanza la tormenta.
        if (f && atm_dist(x - f->x, y - f->y) > 200u) { at_fx_clear(f); free_slot = f; f = 0; }
        if (!f) {
            if (!free_slot) continue;
            f = free_slot;
            f->storm_id = st->id;
            f->x = x;
            f->y = y;
            const uint32_t scale = (uint32_t)st->radius * 100u / 500u;  // el efecto está hecho para 500 m
            f->fx = at_fx_start(at_curtain_fx, x, y, at.pz, scale);
            if (at.quality >= 2) f->cloud = at_fx_start(at_cloud_fx, x, y, at.pz + 700, scale);
        }
        uint32_t alpha = (uint32_t)st->intensity * (AT_CURTAIN_M - (dist[k] < AT_CURTAIN_M ? dist[k] : AT_CURTAIN_M)) / AT_CURTAIN_M;
        if (alpha < 150u) alpha = 150u;
        if (f->fx) CALL(AN_FX_ALPHA, f->fx, at_ratio_bits(alpha, 1000));
        if (f->cloud) CALL(AN_FX_ALPHA, f->cloud, at_ratio_bits(alpha, 1000));
    }
}

static void at_lightning_tick(void)
{
    const Atmos *m = &at.model;
    if (m->strike_count - at.strikes_done > ATM_MAX_STRIKES) at.strikes_done = m->strike_count - ATM_MAX_STRIKES;
    for (; at.strikes_done < m->strike_count; ++at.strikes_done) {
        const AtmStrike *k = &m->strikes[at.strikes_done % ATM_MAX_STRIKES];
        const uint32_t d = atm_dist(k->x - at.px, k->y - at.py);
        if (d <= AT_FLASH_M) CALL0(AN_LIGHTNING);
        if (at.quality >= 1 && at.fx_fail < 6 && d <= AT_CURTAIN_M && d > 300u)
            CALL(AN_FX_ONCE, (uintptr_t)at_bolt_fx, at_int_bits(k->x), at_int_bits(k->y), at_int_bits(at.pz), 0, 0, 0,
                 at_ratio_bits(1, 1), 0, 0, 0);
    }
}

/* Un solo modificador de color a la vez (TU0 no tiene el «extra»): manda el más fuerte. */
static void at_modifier_tick(void)
{
    const AtmLocal *l = &at.here;
    const char *name = 0;
    int32_t strength = 0;
    if (l->sand > 100) { name = at_mod_sand; strength = l->sand; }
    else if (l->fog > 150) { name = at_mod_fog; strength = l->fog; }
    else if (l->cloud > 650 || l->rain > 0) { name = at_mod_storm; strength = (l->cloud - 500) * 2 + l->rain / 2; }
    else if (l->wet > 300) { name = at_mod_wet; strength = (l->wet - 300) * 10 / 7; }
    if (strength > 1000) strength = 1000;
    if (!name || strength <= 0) {
        if (at.tc_name) CALL0(AN_TC_CLEAR);
        at.tc_name = 0;
        return;
    }
    if (at.tc_name != name) { CALL(AN_TC_SET, (uintptr_t)name); at.tc_name = name; }
    CALL(AN_TC_STRENGTH, at_ratio_bits((uint32_t)strength, 1000));
}

static void at_cloud_hat_tick(void)
{
    const AtmLocal *l = &at.here;
    const char *hat = l->rain > 0 || l->cloud > 650 ? "Stormy 01" : l->cloud > 300 ? "Wispy" : "Cirrus";
    if (hat == at.cloud_hat) return;
    CALL(AN_CLOUD_HAT, (uintptr_t)hat, at_int_bits(30));
    at.cloud_hat = hat;
}

/* Calidad automática de los efectos lejanos: 3 (todo) a 0 (nada), según el tiempo de cada fotograma. */
static void at_quality_tick(uint32_t time)
{
    const int32_t ms = at_milli(CALL0(AN_FRAME_TIME));
    if (ms > 0 && ms < 500) at.frame_avg = (at.frame_avg * 15u + (uint32_t)ms * 16u) / 16u;
    if ((int32_t)(time - at.quality_check) < 0) return;
    at.quality_check = time + 1000u;
    const uint32_t budget = 1000u / AT_TARGET_FPS, avg = at.frame_avg / 16u;
    if (avg > budget + 3u) { at.fast_s = 0; if (++at.slow_s >= 4 && at.quality) { --at.quality; at.slow_s = 0; } }
    else if (avg + 3u < budget) { at.slow_s = 0; if (++at.fast_s >= 20 && at.quality < 3) { ++at.quality; at.fast_s = 0; } }
    else at.slow_s = at.fast_s = 0;
}

/* ------------------------------------------------------------------ avisos */

static const char *at_compass(uint16_t dir)
{
    static const char *const names[8] = {"norte", "noreste", "este", "sureste", "sur", "suroeste", "oeste", "noroeste"};
    return names[((dir + 16u) & 255u) / 32u];
}

static void at_notices(uint32_t time)
{
    static char line[112];
    unsigned n = 0;
    for (unsigned i = 0; i < ATM_MAX_SYSTEMS; ++i) {
        const AtmStorm *s = &at.model.storms[i];
        if (s->kind != SK_HURRICANE) continue;
        const int32_t dx = s->x / 10 - at.px, dy = s->y / 10 - at.py;
        const uint32_t d = atm_dist(dx, dy);
        if (at.warned_id != s->id && s->phase != SP_DYING) {
            at.warned_id = s->id;
            job_append(line, &n, sizeof line, "ALERTA: huracán categoría ");
            job_append_number(line, &n, sizeof line, s->cat);
            job_append(line, &n, sizeof line, " a ");
            job_append_km(line, &n, sizeof line, d);
            job_append(line, &n, sizeof line, " al ");
            job_append(line, &n, sizeof line, at_compass(atm_angle(dx, dy)));
            job_append(line, &n, sizeof line, s->cat >= 4 ? ". ¡Busca refugio YA!" : ". Busca refugio.");
            job_notice(time, line);
            return;
        }
        if (at.here.hurricane_force > 0 && at.arrived_id != s->id) {
            at.arrived_id = s->id;
            job_append(line, &n, sizeof line, "¡Llegó el huracán categoría ");
            job_append_number(line, &n, sizeof line, s->cat);
            job_append(line, &n, sizeof line, "!");
            job_notice(time, line);
            return;
        }
        if (at.arrived_id == s->id && at.eye_id != s->id && d < (uint32_t)s->radius / 8u) {
            at.eye_id = s->id;
            job_notice(time, "Estás en el ojo del huracán: calma... por ahora. Ya viene la otra pared.");
            return;
        }
        if (at.arrived_id == s->id && at.gone_id != s->id && d > (uint32_t)s->radius) {
            at.gone_id = s->id;
            job_notice(time, "El huracán se está yendo.");
            return;
        }
    }
    if (at.here.sand > 200 && !at.sand_told) { at.sand_told = true; job_notice(time, "Llegó la tormenta de arena."); return; }
    if (at.here.sand == 0) at.sand_told = false;
    if (at.here.snow && at.here.rain > 100 && !at.snow_told) { at.snow_told = true; job_notice(time, "¡Está nevando!"); return; }
}

/* ------------------------------------------------------------------ recuadro de depuración (versión prueba) */

static void at_draw_debug(uint32_t time)
{
    static const char *const sky[AW_COUNT] = {"Muy soleado", "Despejado", "Nubes", "Cubierto", "Lluvia", "Tormenta",
                                              "Aclarando", "Niebla", "Smog", "Nieve suave", "Nieve", "Ventisca"};
    static const char *const surfaces[AS_SURFACES] = {"agua", "asfalto", "arena", "tierra", "pasto", "piedra"};
    if (!at.active || at.yielding) return;
    const AtmLocal *l = &at.here;
    static char a[112], b[112], c[112];
    unsigned na = 0, nb = 0, nc = 0;
    a[0] = b[0] = c[0] = 0;
    job_append(a, &na, sizeof a, atm_regions[l->region].name);
    job_append(a, &na, sizeof a, l->temp < 0 ? "  -" : "  ");
    job_append_number(a, &na, sizeof a, (unsigned)(l->temp < 0 ? -l->temp : l->temp) / 10u);
    job_append(a, &na, sizeof a, " C  humedad ");
    job_append_number(a, &na, sizeof a, (unsigned)l->humidity / 10u);
    job_append(a, &na, sizeof a, "%  viento ");
    job_append_number(a, &na, sizeof a, (unsigned)(l->wind > 0 ? l->wind : 0) / 10u);
    job_append(a, &na, sizeof a, " m/s ");
    job_append(a, &na, sizeof a, at_compass(l->wind_dir));
    const AtmBlend bl = atm_blend(at.sky, l);
    job_append(b, &nb, sizeof b, sky[bl.a]);
    job_append(b, &nb, sizeof b, " > ");
    job_append(b, &nb, sizeof b, sky[bl.b]);
    job_append(b, &nb, sizeof b, " ");
    job_append_number(b, &nb, sizeof b, bl.pct / 10u);
    job_append(b, &nb, sizeof b, "%  cae ");
    job_append_number(b, &nb, sizeof b, (unsigned)l->rain / 10u);
    job_append(b, &nb, sizeof b, "  nubes ");
    job_append_number(b, &nb, sizeof b, (unsigned)l->cloud / 10u);
    job_append(b, &nb, sizeof b, "  niebla ");
    job_append_number(b, &nb, sizeof b, (unsigned)l->fog / 10u);
    job_append(b, &nb, sizeof b, "  arena ");
    job_append_number(b, &nb, sizeof b, (unsigned)l->sand / 10u);
    job_append(c, &nc, sizeof c, "suelo ");
    job_append(c, &nc, sizeof c, surfaces[l->surface]);
    job_append(c, &nc, sizeof c, l->mud ? " (barro) " : " ");
    job_append_number(c, &nc, sizeof c, (unsigned)l->wet / 10u);
    job_append(c, &nc, sizeof c, "%  ");
    if (l->hurricane_cat) {
        job_append(c, &nc, sizeof c, "HURACAN cat ");
        job_append_number(c, &nc, sizeof c, l->hurricane_cat);
        job_append(c, &nc, sizeof c, " fuerza ");
        job_append_number(c, &nc, sizeof c, l->hurricane_force);
        job_append(c, &nc, sizeof c, "%");
    } else if (l->storm_m < 0) job_append(c, &nc, sizeof c, "sin tormentas");
    else {
        job_append(c, &nc, sizeof c, "tormenta a ");
        job_append_km(c, &nc, sizeof c, (uint32_t)l->storm_m);
        job_append(c, &nc, sizeof c, " al ");
        job_append(c, &nc, sizeof c, at_compass(l->storm_dir));
    }
    (void)time;
    job_box(at_ratio_bits(50, 100), at_ratio_bits(48, 1000), at_ratio_bits(62, 100), at_ratio_bits(9, 100), 0, 0, 0, 150);
    job_text(at_ratio_bits(20, 100), at_ratio_bits(8, 1000), at_ratio_bits(30, 100), a, 220, 235, 255);
    job_text(at_ratio_bits(20, 100), at_ratio_bits(36, 1000), at_ratio_bits(30, 100), b, 220, 235, 255);
    job_text(at_ratio_bits(20, 100), at_ratio_bits(64, 1000), at_ratio_bits(30, 100), c, 220, 235, 255);
}

/* ------------------------------------------------------------------ cada fotograma */

static void at_reset(void)
{
    const bool verified = at.verified;
    for (unsigned i = 0; i < sizeof at; ++i) ((unsigned char *)&at)[i] = 0;
    at.verified = verified;
}

/* Al hacerse a un lado (misión, Los Santos Zombi): se quitan los efectos y el juego vuelve a su clima. */
static void at_yield(void)
{
    if (at.effects_on) {
        at_release_effects();
        CALL0(AN_CLEAR_OVERRIDE);
        CALL0(AN_CLEAR_PERSIST);
    }
    at.sky = -1;
    at.yielding = true;
}

/* Devuelve true si el clima está activo (para el empuje del huracán y la arena). */
static bool at_tick(uint32_t time, uint32_t ped, bool lsz)
{
    if (!at.verified || !ped) return false;
    if (!at.active) {
        const AtmConfig mc = {AT_STORM_RATE, AT_TIME_SCALE, AT_MAX_STORMS, 100, 1, 1, 1};
        atm_init(&at.model, time * 2654435761u + 1u, &mc);
        at.active = true;
        at.quality = 3;
        at.last_frame = time;
        at.sky = -1;
        at.strikes_done = at.model.strike_count;
    }
    uint32_t dt = time - at.last_frame;
    at.last_frame = time;
    if (dt > 10000u) dt = 10000u;

    if ((int32_t)(time - at.next_clock) >= 0) {
        at.next_clock = time + 1000u;
        atm_set_clock(&at.model, CALL0(AN_HOURS), CALL0(AN_MINUTES), CALL0(AN_MONTH));
    }
    atm_advance(&at.model, dt);  // las tormentas siguen su vida aunque no las mires
#ifdef KL_TEST
    // Versión prueba: al minuto nace un huracán a 7 km, del lado del mar, que viene directo hacia ti.
    if (!at.test_hurricane_at) at.test_hurricane_at = time + 60000u;
    if (at.test_hurricane_at != 1u && (int32_t)(time - at.test_hurricane_at) >= 0 && at.px | at.py) {
        at.test_hurricane_at = 1u;
        const unsigned from = 160u, cat = 1u + atm_rand(&at.model, 5);  // del suroeste
        AtmStorm *h = atm_spawn(&at.model, at.px + 7000 * atm_sin(from) / 1024, at.py + 7000 * atm_cos(from) / 1024,
                                SK_HURRICANE, 550 + (int)cat * 90, 100);
        if (h) { h->cat = (uint8_t)cat; h->heading = (uint8_t)((from + 128u) & 255u); }
    }
#endif

    if ((int32_t)(time - at.next_sample) >= 0) {
        at.next_sample = time + 250u;
        int32_t p[3];
        pas_position(ped, p);
        at.px = p[0];
        at.py = p[1];
        at.pz = p[2];
        atm_sample(&at.model, at.px, at.py, at.pz, &at.here);
    }
    if (lsz || CALL0(AN_MISSION)) {
        if (!at.yielding) at_yield();
        at.strikes_done = at.model.strike_count;
        return false;
    }
    at.yielding = false;
    at.effects_on = true;

    const int32_t target = atm_sky_target(&at.here);
    if (at.sky < 0) at.sky = target;
    at.sky = atm_smooth(at.sky, target, dt, 100 / AT_TRANSITION_S + 1);
    const AtmBlend b = atm_blend(at.sky, &at.here);
    // Cada fotograma: si no, el ciclo del juego se lo lleva.
    CALL(AN_WEATHER_STATE, at_weather_hash[b.a], at_weather_hash[b.b], at_ratio_bits(b.pct, 1000));

    if ((int32_t)(time - at.next_wind) >= 0) {
        at.next_wind = time + 500u;
        CALL(AN_WIND_SPEED, at_ratio_bits((uint32_t)(at.here.wind > 0 ? at.here.wind : 0), 10));
        // Modelo: 0 = hacia +y, en el sentido del reloj. Juego: radianes contra el reloj desde el norte.
        CALL(AN_WIND_DIR, at_ratio_bits((256u - at.here.wind_dir) % 256u * 6283u, 256000u));
        at_cloud_hat_tick();
        at_notices(time);
    }
    if ((int32_t)(time - at.next_tc) >= 0) {
        at.next_tc = time + 250u;
        at_modifier_tick();
    }
    at_quality_tick(time);
    if ((int32_t)(time - at.next_fx) >= 0) {
        at.next_fx = time + 1000u;
        at_fx_tick();
    }
    at_lightning_tick();
    return true;
}

/* Pausa, cinemática o cambio de personaje: se quitan los efectos; el clima queda como esté. */
static void at_suspend(void)
{
    if (at.effects_on) at_release_effects();
}

#endif
