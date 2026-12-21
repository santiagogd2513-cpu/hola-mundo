/*
 * Pacific Atmosphere Engine: lo que habla con el juego (natives de TU0 con su firma, como Camello).
 *
 * Cada fotograma (modo historia, sin pausa ni cinemática):
 *   - avanza el modelo (atmos_model.h) con el reloj del juego y lee lo que se siente donde está el jugador;
 *   - mezcla dos climas del juego con SET_CURR_WEATHER_STATE (la misma que usa replay_controller), acercándose al
 *     objetivo poco a poco: así el cielo se cierra cuando la tormenta viene y se abre cuando se va;
 *   - viento (velocidad y dirección), capa de nubes (LOAD_CLOUD_HAT «Stormy 01» / «Cirrus» / «Wispy»);
 *   - un modificador de color (niebla, arena, tormenta cerca o suelo mojado) si el RPF los trae;
 *   - efectos de partículas a lo lejos (cortina de lluvia, nube de tormenta, rayo) si el RPF los trae;
 *   - rayos: destello del juego si cae cerca; el trueno (si el RPF trae el sonido) llega con el retraso de la
 *     distancia (343 m/s), sonando en el punto del rayo.
 * Se hace a un lado en misiones (si no dice lo contrario el .ini), con Los Santos Zombi cargado y mientras Camello
 * tenga un huracán o una tormenta de arena suyos.
 */

#ifndef PAE_H
#define PAE_H

#include "atmos_model.h"
#include "pae_config.h"

#define PAE_NATIVES(X) \
    X(PN_COORDS, 0x82d773a0, 0x106364b7)         /* GET_ENTITY_COORDS */ \
    X(PN_WEATHER_STATE, 0x82d66330, 0x693fb367)  /* SET_CURR_WEATHER_STATE (3 args, como en replay_controller) */ \
    X(PN_WIND_SPEED, 0x82d66568, 0x01f0aa06)     /* SET_WIND_SPEED */ \
    X(PN_WIND_DIR, 0x82d665c0, 0xf76dfbd7)       /* SET_WIND_DIRECTION */ \
    X(PN_CLOUD_HAT, 0x82d666a0, 0x73660d4d)      /* LOAD_CLOUD_HAT (nombre, segundos) */ \
    X(PN_TC_SET, 0x82d5f1b8, 0xcc11125d)         /* SET_TIMECYCLE_MODIFIER */ \
    X(PN_TC_STRENGTH, 0x82d5f230, 0xee237c24)    /* SET_TIMECYCLE_MODIFIER_STRENGTH */ \
    X(PN_TC_CLEAR, 0x82d4e6c0, 0x680497a5)       /* CLEAR_TIMECYCLE_MODIFIER */ \
    X(PN_FX_LOOP, 0x82d7c020, 0xcaa0c83f)        /* START_PARTICLE_FX_LOOPED_AT_COORD (12 args) */ \
    X(PN_FX_STOP, 0x82d7c050, 0x309e8e35)        /* STOP_PARTICLE_FX_LOOPED (2) */ \
    X(PN_FX_ALPHA, 0x82d5eac8, 0x1850364d)       /* SET_PARTICLE_FX_LOOPED_ALPHA (2) */ \
    X(PN_FX_SCALE, 0x82d5ead8, 0x50b263ed)       /* SET_PARTICLE_FX_LOOPED_SCALE (2) */ \
    X(PN_FX_ONCE, 0x82d5e980, 0xf61016d5)        /* START_PARTICLE_FX_NON_LOOPED_AT_COORD (11) */ \
    X(PN_SOUND_AT, 0x82d546a8, 0x6bff0f15)       /* PLAY_SOUND_FROM_COORD (9) */ \
    X(PN_LIGHTNING, 0x82d50c08, 0xdaba86b1)      /* FORCE_LIGHTNING_FLASH */ \
    X(PN_HOURS, 0x82d5a6d8, 0x9b505a3f)          /* GET_CLOCK_HOURS */ \
    X(PN_MINUTES, 0x82d5a6f0, 0x2796b6eb)        /* GET_CLOCK_MINUTES */ \
    X(PN_MONTH, 0x82d5a768, 0xbdc1e657)          /* GET_CLOCK_MONTH */ \
    X(PN_MISSION, 0x82d66020, 0x429155a2)        /* GET_MISSION_FLAG */ \
    X(PN_FRAME_TIME, 0x82d666d0, 0x0cee2b33)     /* GET_FRAME_TIME */ \
    X(PN_RECT, 0x82d7bcb8, 0xba7f525c)           /* DRAW_RECT */ \
    X(PN_TEXT_BEGIN, 0x82d60c00, 0xfc5336a9) \
    X(PN_TEXT_END, 0x82d60c10, 0xc71d1316) \
    X(PN_TEXT_SCALE, 0x82d615e8, 0x690be2ac) \
    X(PN_TEXT_COLOUR, 0x82d7d078, 0xac565502) \
    X(PN_TEXT_FONT, 0x82d616b8, 0xc6d99d9a) \
    X(PN_TEXT_ADD, 0x82d60e40, 0x09c69394)

#define PAE_ADDRESS(name, address, hash) static const uint32_t name = address;
PAE_NATIVES(PAE_ADDRESS)
#undef PAE_ADDRESS

/* Hashes (joaat) de los climas, en el orden de enum AtmWeather. */
static const uint32_t pae_weather_hash[AW_COUNT] = {
    UINT32_C(0x97AA0A79), UINT32_C(0x36A83D84), UINT32_C(0x30FDAF5C), UINT32_C(0xBB898D2D),  // EXTRASUNNY CLEAR CLOUDS OVERCAST
    UINT32_C(0x54A69840), UINT32_C(0xB677829F), UINT32_C(0x6DB1A50D), UINT32_C(0xAE737644),  // RAIN THUNDER CLEARING FOGGY
};

enum { PAE_FX_SLOTS = 6, PAE_THUNDER_QUEUE = 8, PAE_CAMELLO_BASE = 0x91480000, PAE_CAMELLO_END = 0x91500000 };

typedef struct { uint32_t fx, cloud, storm_id; int32_t x, y; uint32_t started; } PaeFx;
typedef struct { uint32_t due; int32_t x, y, z; } PaeThunder;

static struct {
    bool verified, configured, active, effects_on;
    PaeConfig cfg;
    Atmos model;
    AtmLocal here;
    int32_t px, py, pz;
    int32_t sky;
    uint32_t last_frame, next_sample, next_clock, next_wind, next_fx, next_tc;
    uint32_t strikes_done;
    PaeFx fx[PAE_FX_SLOTS];
    PaeThunder thunder[PAE_THUNDER_QUEUE];
    const char *tc_name, *cloud_hat;
    uint8_t quality, fx_fail, slow_s, fast_s;
    uint32_t frame_avg;     // ms × 16
    uint32_t quality_check;
    volatile uint32_t *camello;  // la bandera de Camello (huracán o arena suyos), si está
    uint32_t camello_check;
} pae;

static bool pae_signatures_ok(bool (*exact_code)(uint32_t, uint32_t))
{
    bool ok = true;
#define PAE_CHECK(name, address, hash) if (!exact_code(name, hash)) ok = false;
    PAE_NATIVES(PAE_CHECK)
#undef PAE_CHECK
    pae.verified = ok;
    return ok;
}

/* ------------------------------------------------------------------ números (sin coma flotante) */

static uint32_t pae_ratio_bits(uint32_t numerator, uint32_t denominator)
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

static uint32_t pae_int_bits(int32_t v)
{
    return v < 0 ? pae_ratio_bits((uint32_t)-v, 1) | UINT32_C(0x80000000) : pae_ratio_bits((uint32_t)v, 1);
}

/* Bits de float a milésimas (1,5 -> 1500), truncado; hasta ±2 millones. */
static int32_t pae_milli(uint32_t raw)
{
    const int e = (int)((raw >> 23) & 255u) - 127;
    if (e < -11) return 0;
    if (e > 20) return raw >> 31 ? -2000000000 : 2000000000;
    const uint32_t mantissa = (raw & 0x7fffffu) | 0x800000u;      // 1.x × 2^23
    // valor × 1000 = mantissa × 1000 × 2^(e-23)
    const uint64_t scaled = (uint64_t)mantissa * 1000u;
    const uint32_t v = (uint32_t)(e >= 23 ? scaled << (e - 23) : scaled >> (23 - e));
    return raw >> 31 ? -(int32_t)v : (int32_t)v;
}

static void pae_append(char *t, unsigned *n, unsigned size, const char *s)
{
    while (*s && *n + 1 < size) t[(*n)++] = *s++;
    t[*n] = 0;
}

static void pae_put_number(char *t, unsigned *n, unsigned size, int32_t v)
{
    char d[12];
    unsigned k = 0;
    if (v < 0) { pae_append(t, n, size, "-"); v = -v; }
    do { d[k++] = (char)('0' + v % 10); v /= 10; } while (v && k < sizeof d);
    while (k && *n + 1 < size) t[(*n)++] = d[--k];
    t[*n] = 0;
}

/* ------------------------------------------------------------------ Camello y Los Santos Zombi */

static bool pae_lsz_loaded(void) { return MmIsAddressValid((const void *)(uintptr_t)UINT32_C(0x91540000)) != 0; }

/* Camello deja {"PAE1", "CAML", bandera, 0} en su imagen: se busca una vez y luego se lee la bandera. */
static bool pae_camello_busy(uint32_t time)
{
    if (pae.camello && (int32_t)(time - pae.camello_check) < 0) return pae.camello[2] != 0;
    pae.camello_check = time + 5000u;
    if (pae.camello && mapped((const void *)pae.camello, 16) && pae.camello[0] == UINT32_C(0x50414531) &&
        pae.camello[1] == UINT32_C(0x43414D4C)) return pae.camello[2] != 0;
    pae.camello = 0;
    if (!MmIsAddressValid((const void *)(uintptr_t)PAE_CAMELLO_BASE)) return false;
    for (uint32_t page = PAE_CAMELLO_BASE; page < PAE_CAMELLO_END; page += 0x1000u) {
        if (!MmIsAddressValid((const void *)(uintptr_t)page)) continue;
        const volatile uint32_t *w = (const volatile uint32_t *)(uintptr_t)page;
        for (unsigned i = 0; i + 3 < 0x1000u / 4u; ++i)
            if (w[i] == UINT32_C(0x50414531) && w[i + 1] == UINT32_C(0x43414D4C)) {
                pae.camello = (volatile uint32_t *)(uintptr_t)&w[i];
                return pae.camello[2] != 0;
            }
    }
    pae.camello_check = time + 60000u;  // Camello sin la marca (antes de V1.13): se vuelve a mirar en 1 min
    return false;
}

/* ------------------------------------------------------------------ efectos */

static void pae_fx_clear(PaeFx *f)
{
    if (f->fx) CALL(PN_FX_STOP, f->fx, 0);
    if (f->cloud) CALL(PN_FX_STOP, f->cloud, 0);
    f->fx = f->cloud = f->storm_id = 0;
}

static void pae_release_effects(void)
{
    for (unsigned i = 0; i < PAE_FX_SLOTS; ++i) pae_fx_clear(&pae.fx[i]);
    if (pae.tc_name) CALL0(PN_TC_CLEAR);
    pae.tc_name = 0;
    pae.effects_on = false;
}

static uint32_t pae_fx_start(const char *name, int32_t x, int32_t y, int32_t z, uint32_t scale_pct)
{
    if (!name[0]) return 0;
    const uint32_t h = CALL(PN_FX_LOOP, (uintptr_t)name, pae_int_bits(x), pae_int_bits(y), pae_int_bits(z), 0, 0, 0,
                            pae_ratio_bits(scale_pct, 100), 0, 0, 0, 0);
    if (!h && pae.fx_fail < 255) ++pae.fx_fail;  // el RPF no trae el efecto: tras varios fallos se apaga
    return h;
}

/* Cortinas de lluvia y nubes de tormenta lejos (las cercanas son la lluvia del juego). */
static void pae_fx_tick(uint32_t time)
{
    const unsigned allowed = pae.cfg.rain_curtains && pae.fx_fail < 6 ? (pae.quality < pae.cfg.max_curtains ? pae.quality : pae.cfg.max_curtains) : 0;
    uint8_t idx[PAE_FX_SLOTS];
    uint32_t dist[PAE_FX_SLOTS];
    const unsigned n = allowed ? atm_curtains(&pae.model, pae.px, pae.py, 600, pae.cfg.curtain_distance,
                                              allowed > PAE_FX_SLOTS ? PAE_FX_SLOTS : allowed, idx, dist) : 0;
    // Quita las que ya no van.
    for (unsigned s = 0; s < PAE_FX_SLOTS; ++s) {
        PaeFx *f = &pae.fx[s];
        if (!f->storm_id) continue;
        bool keep = false;
        for (unsigned k = 0; k < n; ++k) keep = keep || pae.model.storms[idx[k]].id == f->storm_id;
        if (!keep) pae_fx_clear(f);
    }
    for (unsigned k = 0; k < n; ++k) {
        const AtmStorm *st = &pae.model.storms[idx[k]];
        PaeFx *f = 0, *free_slot = 0;
        for (unsigned s = 0; s < PAE_FX_SLOTS; ++s) {
            if (pae.fx[s].storm_id == st->id) f = &pae.fx[s];
            else if (!pae.fx[s].storm_id && !free_slot) free_slot = &pae.fx[s];
        }
        const int32_t x = st->x / 10, y = st->y / 10;
        // Una tormenta se mueve: el efecto se vuelve a poner cada 200 m (los efectos fijos no se mueven).
        if (f && atm_dist(x - f->x, y - f->y) > 200u) pae_fx_clear(f), f = 0;
        if (!f) {
            if (!free_slot) continue;
            f = free_slot;
            f->storm_id = st->id;
            f->x = x;
            f->y = y;
            f->started = time;
            const uint32_t scale = (uint32_t)st->radius * 100u / 500u;  // el efecto está hecho para 500 m
            f->fx = pae_fx_start(pae.cfg.curtain_effect, x, y, pae.pz, scale);
            if (pae.cfg.clouds && pae.quality >= 2) f->cloud = pae_fx_start(pae.cfg.cloud_effect, x, y, pae.pz + 700, scale);
        }
        // Más débil de lejos y cuando la tormenta es floja.
        const uint32_t far = pae.cfg.curtain_distance;
        uint32_t alpha = (uint32_t)st->intensity * (far - (dist[k] < far ? dist[k] : far)) / far;
        if (alpha < 150u) alpha = 150u;
        if (f->fx) CALL(PN_FX_ALPHA, f->fx, pae_ratio_bits(alpha, 1000));
        if (f->cloud) CALL(PN_FX_ALPHA, f->cloud, pae_ratio_bits(alpha, 1000));
    }
}

/* Rayos y truenos. */
static void pae_lightning_tick(uint32_t time)
{
    const Atmos *m = &pae.model;
    if (m->strike_count - pae.strikes_done > ATM_MAX_STRIKES) pae.strikes_done = m->strike_count - ATM_MAX_STRIKES;
    for (; pae.strikes_done < m->strike_count; ++pae.strikes_done) {
        const AtmStrike *k = &m->strikes[pae.strikes_done % ATM_MAX_STRIKES];
        const uint32_t d = atm_dist(k->x - pae.px, k->y - pae.py);
        if (d <= pae.cfg.flash_distance) CALL0(PN_LIGHTNING);
        if (pae.cfg.bolts && pae.quality >= 1 && pae.fx_fail < 6 && pae.cfg.bolt_effect[0] && d <= pae.cfg.curtain_distance &&
            d > 300u)
            CALL(PN_FX_ONCE, (uintptr_t)pae.cfg.bolt_effect, pae_int_bits(k->x), pae_int_bits(k->y), pae_int_bits(pae.pz),
                 0, 0, 0, pae_ratio_bits(1, 1), 0, 0, 0);
        if (pae.cfg.thunder_sound[0] && d <= pae.cfg.thunder_distance) {
            for (unsigned q = 0; q < PAE_THUNDER_QUEUE; ++q) {
                if (pae.thunder[q].due) continue;
                // El sonido sale en la dirección del rayo, a 1,5 km como mucho (más lejos el juego no lo oye).
                int32_t sx = k->x, sy = k->y;
                if (d > 1500u) {
                    sx = pae.px + (k->x - pae.px) * 1500 / (int32_t)d;
                    sy = pae.py + (k->y - pae.py) * 1500 / (int32_t)d;
                }
                pae.thunder[q].due = time + d * 1000u / 343u + 1u;
                pae.thunder[q].x = sx;
                pae.thunder[q].y = sy;
                pae.thunder[q].z = pae.pz + 100;
                break;
            }
        }
    }
    for (unsigned q = 0; q < PAE_THUNDER_QUEUE; ++q) {
        PaeThunder *t = &pae.thunder[q];
        if (!t->due || (int32_t)(time - t->due) < 0) continue;
        CALL(PN_SOUND_AT, UINT32_MAX, (uintptr_t)pae.cfg.thunder_sound, pae_int_bits(t->x), pae_int_bits(t->y),
             pae_int_bits(t->z), pae.cfg.thunder_soundset[0] ? (uintptr_t)pae.cfg.thunder_soundset : 0, 0, 0, 0);
        t->due = 0;
    }
}

/* Un solo modificador de color a la vez (TU0 no tiene el «extra»): manda el más fuerte. */
static void pae_modifier_tick(void)
{
    if (!pae.cfg.modifiers) return;
    const AtmLocal *l = &pae.here;
    const char *name = 0;
    int32_t strength = 0;
    if (l->sand > 100) { name = pae.cfg.sand_modifier; strength = l->sand; }
    else if (l->fog > 150) { name = pae.cfg.fog_modifier; strength = l->fog; }
    else if (l->cloud > 650 || l->rain > 0) { name = pae.cfg.storm_modifier; strength = (l->cloud - 500) * 2 + l->rain / 2; }
    else if (l->wet > 300) { name = pae.cfg.wet_modifier; strength = (l->wet - 300) * 10 / 7; }
    if (name && !name[0]) name = 0;
    if (strength > 1000) strength = 1000;
    if (!name || strength <= 0) {
        if (pae.tc_name) CALL0(PN_TC_CLEAR);
        pae.tc_name = 0;
        return;
    }
    if (pae.tc_name != name) { CALL(PN_TC_SET, (uintptr_t)name); pae.tc_name = name; }
    CALL(PN_TC_STRENGTH, pae_ratio_bits((uint32_t)strength, 1000));
}

static void pae_cloud_hat_tick(void)
{
    const AtmLocal *l = &pae.here;
    const char *hat = l->rain > 0 || l->cloud > 650 ? "Stormy 01" : l->cloud > 300 ? "Wispy" : "Cirrus";
    if (hat == pae.cloud_hat) return;
    CALL(PN_CLOUD_HAT, (uintptr_t)hat, pae_int_bits(30));
    pae.cloud_hat = hat;
}

/* Calidad automática: 3 (todo) a 0 (sin efectos lejanos), según el tiempo de cada fotograma. */
static void pae_quality_tick(uint32_t time)
{
    const int32_t ms = pae_milli(CALL0(PN_FRAME_TIME));
    if (ms > 0 && ms < 500) pae.frame_avg = (pae.frame_avg * 15u + (uint32_t)ms * 16u) / 16u;
    if (!pae.cfg.auto_quality) { pae.quality = 3; return; }
    if ((int32_t)(time - pae.quality_check) < 0) return;
    pae.quality_check = time + 1000u;
    const uint32_t budget = 1000u / pae.cfg.target_fps;  // 33 ms a 30 FPS
    const uint32_t avg = pae.frame_avg / 16u;
    if (avg > budget + 3u) { pae.fast_s = 0; if (++pae.slow_s >= 4 && pae.quality) { --pae.quality; pae.slow_s = 0; } }
    else if (avg + 3u < budget) { pae.slow_s = 0; if (++pae.fast_s >= 20 && pae.quality < 3) { ++pae.quality; pae.fast_s = 0; } }
    else pae.slow_s = pae.fast_s = 0;
}

/* ------------------------------------------------------------------ pantalla de depuración */

static void pae_text(uint32_t x, uint32_t y, const char *s)
{
    CALL(PN_TEXT_FONT, 0);
    CALL(PN_TEXT_SCALE, pae_ratio_bits(30, 100), pae_ratio_bits(30, 100));
    CALL(PN_TEXT_COLOUR, 220, 235, 255, 255);
    CALL(PN_TEXT_BEGIN, (uintptr_t)"STRING");
    CALL(PN_TEXT_ADD, (uintptr_t)s);
    CALL(PN_TEXT_END, x, y, 0);
}

static void pae_draw_debug(void)
{
    static const char *const sky_names[AW_COUNT] = {"Muy soleado", "Despejado", "Nubes", "Cubierto", "Lluvia", "Tormenta", "Aclarando", "Niebla"};
    static const char *const surfaces[AS_SURFACES] = {"agua", "asfalto", "arena", "tierra", "pasto", "piedra"};
    const AtmLocal *l = &pae.here;
    char a[96], b[96], c[96];
    unsigned na = 0, nb = 0, nc = 0;
    a[0] = b[0] = c[0] = 0;
    pae_append(a, &na, sizeof a, "PAE  ");
    pae_append(a, &na, sizeof a, atm_regions[l->region].name);
    pae_append(a, &na, sizeof a, "  ");
    pae_put_number(a, &na, sizeof a, l->temp / 10);
    pae_append(a, &na, sizeof a, " C  humedad ");
    pae_put_number(a, &na, sizeof a, l->humidity / 10);
    pae_append(a, &na, sizeof a, "%  viento ");
    pae_put_number(a, &na, sizeof a, l->wind / 10);
    pae_append(a, &na, sizeof a, " m/s");
    const AtmBlend bl = atm_blend(pae.sky, l);
    pae_append(b, &nb, sizeof b, sky_names[bl.a]);
    pae_append(b, &nb, sizeof b, " > ");
    pae_append(b, &nb, sizeof b, sky_names[bl.b]);
    pae_append(b, &nb, sizeof b, " ");
    pae_put_number(b, &nb, sizeof b, bl.pct / 10);
    pae_append(b, &nb, sizeof b, "%  lluvia ");
    pae_put_number(b, &nb, sizeof b, l->rain / 10);
    pae_append(b, &nb, sizeof b, "  nubes ");
    pae_put_number(b, &nb, sizeof b, l->cloud / 10);
    pae_append(b, &nb, sizeof b, "  niebla ");
    pae_put_number(b, &nb, sizeof b, l->fog / 10);
    pae_append(b, &nb, sizeof b, "  arena ");
    pae_put_number(b, &nb, sizeof b, l->sand / 10);
    pae_append(c, &nc, sizeof c, "suelo ");
    pae_append(c, &nc, sizeof c, surfaces[l->surface]);
    pae_append(c, &nc, sizeof c, l->mud ? " (barro) " : " ");
    pae_put_number(c, &nc, sizeof c, l->wet / 10);
    pae_append(c, &nc, sizeof c, "%  tormenta ");
    if (l->storm_m < 0) pae_append(c, &nc, sizeof c, "ninguna");
    else {
        static const char *const dirs[8] = {"N", "NE", "E", "SE", "S", "SO", "O", "NO"};
        pae_put_number(c, &nc, sizeof c, l->storm_m);
        pae_append(c, &nc, sizeof c, " m al ");
        pae_append(c, &nc, sizeof c, dirs[((l->storm_dir + 16u) & 255u) / 32u]);
    }
    pae_append(c, &nc, sizeof c, "  calidad ");
    pae_put_number(c, &nc, sizeof c, pae.quality);
    CALL(PN_RECT, pae_ratio_bits(50, 100), pae_ratio_bits(48, 1000), pae_ratio_bits(60, 100), pae_ratio_bits(9, 100), 0, 0, 0, 150);
    pae_text(pae_ratio_bits(21, 100), pae_ratio_bits(8, 1000), a);
    pae_text(pae_ratio_bits(21, 100), pae_ratio_bits(36, 1000), b);
    pae_text(pae_ratio_bits(21, 100), pae_ratio_bits(64, 1000), c);
}

/* ------------------------------------------------------------------ cada fotograma */

static void pae_configure(void)
{
    if (!pae.configured) pae_config_defaults(&pae.cfg);
    pae.configured = true;
}

static void pae_reset(void)
{
    // Cambio de título: los números de los efectos ya no valen; el modelo vuelve a empezar.
    // Se borra todo menos la configuración (va primero) y las banderas.
    const bool verified = pae.verified, configured = pae.configured;
    unsigned char *start = (unsigned char *)&pae.model, *end = (unsigned char *)(&pae + 1);
    while (start < end) *start++ = 0;
    pae.active = pae.effects_on = false;
    pae.verified = verified;
    pae.configured = configured;
}

/* Pausa, cinemática o cambio de personaje: se quitan los efectos; el clima queda como esté. */
static void pae_suspend(void)
{
    if (pae.effects_on) pae_release_effects();
}

static void pae_frame(uint32_t time, uint32_t ped)
{
    pae_configure();
    if (!pae.verified || !pae.cfg.enabled || !ped) return;
    if (!pae.active) {
        const AtmConfig mc = {pae.cfg.storm_rate, pae.cfg.time_scale, pae.cfg.max_storms, (uint8_t)pae.cfg.lightning_rate,
                              pae.cfg.sandstorms};
        atm_init(&pae.model, pae.cfg.seed ? pae.cfg.seed : time * 2654435761u + 1u, &mc);
        pae.active = true;
        pae.quality = 3;
        pae.last_frame = time;
        pae.sky = -1;
        pae.strikes_done = 0;
    }
    uint32_t dt = time - pae.last_frame;
    pae.last_frame = time;
    if (dt > 10000u) dt = 10000u;

    if ((int32_t)(time - pae.next_clock) >= 0) {
        pae.next_clock = time + 1000u;
        atm_set_clock(&pae.model, CALL0(PN_HOURS), CALL0(PN_MINUTES), CALL0(PN_MONTH));
    }
    atm_advance(&pae.model, dt);  // las tormentas siguen su vida aunque no las mires

    const bool yield = pae_lsz_loaded() || pae_camello_busy(time) || (!pae.cfg.missions_keep && CALL0(PN_MISSION));
    if (yield) {
        if (pae.effects_on) pae_release_effects();
        pae.sky = -1;  // al volver, arranca desde lo que haya
        return;
    }
    pae.effects_on = true;

    if ((int32_t)(time - pae.next_sample) >= 0) {
        pae.next_sample = time + 250u;
        uint32_t pos[3] = {0};
        invoke_with_result(PN_COORDS, (uint32_t[]){ped, 0}, 2, pos);
        pae.px = pae_milli(pos[0]) / 1000;
        pae.py = pae_milli(pos[1]) / 1000;
        pae.pz = pae_milli(pos[2]) / 1000;
        atm_sample(&pae.model, pae.px, pae.py, pae.pz, &pae.here);
    }
    const int32_t target = atm_sky_target(&pae.here);
    if (pae.sky < 0) pae.sky = target;
    pae.sky = atm_smooth(pae.sky, target, dt, 100 / (int32_t)(pae.cfg.transition_seconds ? pae.cfg.transition_seconds : 1) + 1);
    const AtmBlend b = atm_blend(pae.sky, &pae.here);
    // Cada fotograma: si no, el ciclo del juego se lo lleva.
    CALL(PN_WEATHER_STATE, pae_weather_hash[b.a], pae_weather_hash[b.b], pae_ratio_bits(b.pct, 1000));

    if ((int32_t)(time - pae.next_wind) >= 0) {
        pae.next_wind = time + 500u;
        CALL(PN_WIND_SPEED, pae_ratio_bits((uint32_t)(pae.here.wind > 0 ? pae.here.wind : 0), 10));
        // Modelo: 0 = hacia +y, en el sentido del reloj. Juego: radianes contra el reloj desde el norte.
        CALL(PN_WIND_DIR, pae_ratio_bits((256u - pae.here.wind_dir) % 256u * 6283u, 256000u));
        pae_cloud_hat_tick();
    }
    if ((int32_t)(time - pae.next_tc) >= 0) {
        pae.next_tc = time + 250u;
        pae_modifier_tick();
    }
    pae_quality_tick(time);
    if ((int32_t)(time - pae.next_fx) >= 0) {
        pae.next_fx = time + 1000u;
        pae_fx_tick(time);
    }
    pae_lightning_tick(time);
    if (pae.cfg.debug_hud) pae_draw_debug();
}

#endif
