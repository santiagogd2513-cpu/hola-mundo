/*
 * Pacific Atmosphere Engine: el modelo del clima.
 *
 * Solo enteros y sin nada del juego: se compila igual en la consola (plugin) y en el PC (pruebas de tests/).
 * Unidades: posiciones en metros (las tormentas en decímetros para que avancen suave), temperatura en décimas de °C,
 * humedad en por mil, intensidades de 0 a 1000, tiempo en milisegundos de juego.
 *
 * Qué simula:
 *   - El mapa partido en sectores de 250 m (34 x 48 = 1632). Cada sector recuerda la humedad del suelo, que sube
 *     con la lluvia y se seca según la superficie (asfalto, arena, tierra, pasto, piedra), el sol, el calor y el viento.
 *   - Regiones con su clima: Los Santos, Sandy Shores, Grand Senora, Paleto Bay, Mount Chiliad, Grapeseed, Alamo Sea,
 *     el océano, las colinas y el campo. Temperatura con ciclo de día, altura y estación; humedad propia.
 *   - Tormentas (hasta ATM_MAX_STORMS a la vez) que nacen donde hay calor y humedad (Alamo Sea en la tarde, el monte,
 *     el mar), crecen, maduran, se mueven con el viento y se deshacen, sin importar dónde esté el jugador.
 *     Las eléctricas sueltan rayos en puntos concretos. En el desierto, tormentas de arena.
 *   - Viento dominante que gira despacio, más fuerte en la tarde y con ráfagas de salida delante de cada tormenta.
 */
#ifndef ATMOS_MODEL_H
#define ATMOS_MODEL_H

#include <stdint.h>
#include <stdbool.h>

enum {
    ATM_MAX_STORMS = 6,
    ATM_SECTOR_M = 250,
    ATM_GRID_X0 = -4000, ATM_GRID_Y0 = -4000,
    ATM_GRID_W = 34, ATM_GRID_H = 48,
    ATM_STEP_MS = 1000,          // el modelo avanza de a 1 s de juego
    ATM_SOIL_EVERY = 10,         // el suelo se actualiza cada 10 pasos
    ATM_MAX_STRIKES = 16,
};

enum AtmRegion {
    AR_OCEAN, AR_LOS_SANTOS, AR_HILLS, AR_GRAND_SENORA, AR_SANDY, AR_ALAMO, AR_GRAPESEED, AR_CHILIAD, AR_PALETO,
    AR_COUNTRY, AR_REGIONS
};

enum AtmSurface { AS_WATER, AS_ASPHALT, AS_SAND, AS_DIRT, AS_GRASS, AS_ROCK, AS_SURFACES };

enum AtmStormKind { SK_NONE, SK_RAIN, SK_THUNDER, SK_SAND };
enum AtmStormPhase { SP_FORMING, SP_MATURE, SP_DYING };

typedef struct {
    const char *name;
    int16_t temp;        // décimas de °C a las 12 del día, a la altura base
    int16_t humidity;    // por mil
    int16_t altitude;    // m
    uint8_t genesis;     // ganas de formar tormentas (0 a 10)
    uint8_t fog;         // ganas de niebla (0 a 10)
    uint8_t sand;        // 1: puede haber tormenta de arena
    uint8_t surface;
    uint8_t cloud;       // nubosidad base (0 a 10)
} AtmRegionInfo;

static const AtmRegionInfo atm_regions[AR_REGIONS] = {
    [AR_OCEAN] = {"Océano", 200, 800, 0, 2, 3, 0, AS_WATER, 4},
    [AR_LOS_SANTOS] = {"Los Santos", 260, 450, 40, 1, 2, 0, AS_ASPHALT, 2},
    [AR_HILLS] = {"Colinas", 230, 500, 300, 2, 3, 0, AS_DIRT, 3},
    [AR_GRAND_SENORA] = {"Grand Senora", 330, 200, 300, 1, 0, 1, AS_SAND, 1},
    [AR_SANDY] = {"Sandy Shores", 310, 300, 40, 2, 1, 1, AS_SAND, 2},
    [AR_ALAMO] = {"Alamo Sea", 270, 750, 30, 7, 4, 0, AS_WATER, 4},
    [AR_GRAPESEED] = {"Grapeseed", 240, 600, 40, 4, 5, 0, AS_GRASS, 4},
    [AR_CHILIAD] = {"Mount Chiliad", 140, 700, 600, 5, 7, 0, AS_ROCK, 6},
    [AR_PALETO] = {"Paleto Bay", 180, 750, 20, 4, 6, 0, AS_GRASS, 5},
    [AR_COUNTRY] = {"Campo", 240, 550, 150, 3, 3, 0, AS_DIRT, 3},
};

typedef struct {
    uint8_t kind, phase;
    int32_t x, y;               // decímetros
    int16_t intensity;          // 0 a 1000
    int16_t peak;               // a cuánto llega
    int16_t radius;             // m (núcleo de lluvia)
    uint32_t age, phase_len;    // s
    uint32_t id;
} AtmStorm;

typedef struct { int32_t x, y; uint32_t at; uint32_t storm_id; } AtmStrike;

typedef struct {
    uint16_t storm_rate;     // por ciento: 100 normal, 200 el doble de tormentas
    uint16_t time_scale;     // por ciento: 100 normal; 300: todo pasa 3 veces más rápido
    uint8_t max_storms;      // 1 a ATM_MAX_STORMS
    uint8_t lightning_rate;  // por ciento
    uint8_t sandstorms;      // 0/1
} AtmConfig;

typedef struct {
    AtmConfig cfg;
    uint32_t seed;
    uint32_t now;            // ms de modelo
    uint32_t acc;            // ms que faltan por simular
    uint32_t steps;
    uint8_t hour, minute, month;
    // viento dominante: dirección en 1/256 de vuelta (0 = sopla hacia el norte, +y), velocidad en dm/s
    uint16_t wind_dir;
    int16_t wind_speed;
    int16_t wind_turn;       // giro lento actual
    AtmStorm storms[ATM_MAX_STORMS];
    uint32_t next_id;
    uint8_t soil[ATM_GRID_W * ATM_GRID_H];   // humedad del suelo 0 a 255
    AtmStrike strikes[ATM_MAX_STRIKES];
    uint32_t strike_count;   // total (el anillo guarda los últimos)
} Atmos;

/* Lo que se siente en un punto. */
typedef struct {
    uint8_t region, surface;
    int16_t temp;            // décimas de °C
    int16_t humidity;        // por mil
    int16_t wind;            // dm/s (dominante + ráfagas de tormenta)
    uint16_t wind_dir;       // 1/256 de vuelta
    int16_t rain;            // 0 a 1000 (lluvia encima)
    int16_t cloud;           // 0 a 1000
    int16_t sand;            // 0 a 1000
    int16_t fog;             // 0 a 1000
    int16_t wet;             // 0 a 1000 (suelo)
    bool electric;           // la lluvia encima es de tormenta eléctrica
    bool mud;                // tierra o pasto empapados
    int32_t storm_m;         // distancia al borde de lluvia más cercano (m), -1 sin tormentas
    uint16_t storm_dir;      // hacia dónde está (1/256 de vuelta)
} AtmLocal;

/* ------------------------------------------------------------------ utilidades */

static uint32_t atm_isqrt(uint32_t n)
{
    uint32_t root = 0, bit = UINT32_C(1) << 30;
    while (bit > n) bit >>= 2;
    while (bit) {
        if (n >= root + bit) { n -= root + bit; root = (root >> 1) + bit; }
        else root >>= 1;
        bit >>= 2;
    }
    return root;
}

static uint32_t atm_dist(int32_t dx, int32_t dy)
{
    if (dx < 0) dx = -dx;
    if (dy < 0) dy = -dy;
    // Sin desbordar: más de ~46 km se calcula a escala.
    if (dx > 40000 || dy > 40000) return atm_isqrt((uint32_t)(dx / 16) * (uint32_t)(dx / 16) + (uint32_t)(dy / 16) * (uint32_t)(dy / 16)) * 16u;
    return atm_isqrt((uint32_t)dx * (uint32_t)dx + (uint32_t)dy * (uint32_t)dy);
}

static uint32_t atm_rand(Atmos *a, uint32_t span)
{
    a->seed = a->seed * 1103515245u + 12345u;
    return span ? (a->seed >> 8) % span : 0;
}

/* Seno y coseno de 1/256 de vuelta, escalados a 1024 (tabla de un cuarto de vuelta). */
static const int16_t atm_sin_q[65] = {
    0, 25, 50, 75, 100, 125, 150, 175, 200, 224, 249, 273, 297, 321, 345, 369, 392, 415, 438, 460, 483, 505, 526,
    548, 569, 590, 610, 630, 650, 669, 688, 706, 724, 742, 759, 775, 792, 807, 822, 837, 851, 865, 878, 891, 903,
    915, 926, 936, 946, 955, 964, 972, 980, 987, 993, 999, 1004, 1009, 1013, 1016, 1019, 1021, 1023, 1024, 1024,
};

static int32_t atm_sin(unsigned a)
{
    a &= 255u;
    if (a <= 64u) return atm_sin_q[a];
    if (a <= 128u) return atm_sin_q[128u - a];
    if (a <= 192u) return -atm_sin_q[a - 128u];
    return -atm_sin_q[256u - a];
}
static int32_t atm_cos(unsigned a) { return atm_sin(a + 64u); }

/* Dirección (1/256 de vuelta, 0 = +y, 64 = +x) de un vector. Busca en la tabla: basta con un grado y medio. */
static uint16_t atm_angle(int32_t dx, int32_t dy)
{
    if (!dx && !dy) return 0;
    while (dx > 60000 || dx < -60000 || dy > 60000 || dy < -60000) { dx /= 2; dy /= 2; }
    uint32_t best = 0;
    int32_t best_dot = INT32_MIN;
    for (unsigned a = 0; a < 256u; ++a) {
        const int32_t dot = dx * atm_sin(a) + dy * atm_cos(a);
        if (dot > best_dot) { best_dot = dot; best = a; }
    }
    return (uint16_t)best;
}

/* ------------------------------------------------------------------ geografía */

typedef struct { int16_t x0, y0, x1, y1; uint8_t region; } AtmBox;

/* Cajas aproximadas, en orden: la primera que contiene el punto manda. Lo que no cae en ninguna tierra es mar. */
static const AtmBox atm_boxes[] = {
    {-200, 3700, 1900, 4500, AR_ALAMO},          // Alamo Sea (el agua)
    {-500, 5000, 1500, 6000, AR_CHILIAD},        // Mount Chiliad
    {1300, 3300, 2300, 4000, AR_SANDY},          // Sandy Shores (orilla sur del Alamo)
    {1500, 4400, 2900, 5400, AR_GRAPESEED},      // Grapeseed
    {-800, 6000, 500, 7000, AR_PALETO},          // Paleto Bay
    {200, 1500, 3700, 3300, AR_GRAND_SENORA},    // desierto de Grand Senora
    {-2100, -3700, 1800, 700, AR_LOS_SANTOS},    // la ciudad y el puerto
    {-2500, 700, 1500, 1500, AR_HILLS},          // Vinewood Hills, Tongva
    {-3300, 700, 3900, 6600, AR_COUNTRY},        // el resto de tierra del centro
    {-1000, 6600, 3300, 7300, AR_COUNTRY},       // la punta norte
};

static enum AtmRegion atm_region_at(int32_t x, int32_t y)
{
    for (unsigned i = 0; i < sizeof atm_boxes / sizeof *atm_boxes; ++i) {
        const AtmBox *b = &atm_boxes[i];
        if (x >= b->x0 && x < b->x1 && y >= b->y0 && y < b->y1) return (enum AtmRegion)b->region;
    }
    return AR_OCEAN;
}

static int atm_sector_of(int32_t x, int32_t y)
{
    const int32_t sx = (x - ATM_GRID_X0) / ATM_SECTOR_M, sy = (y - ATM_GRID_Y0) / ATM_SECTOR_M;
    if (x < ATM_GRID_X0 || y < ATM_GRID_Y0 || sx >= ATM_GRID_W || sy >= ATM_GRID_H) return -1;
    return (int)(sy * ATM_GRID_W + sx);
}

static void atm_sector_center(int s, int32_t *x, int32_t *y)
{
    *x = ATM_GRID_X0 + (s % ATM_GRID_W) * ATM_SECTOR_M + ATM_SECTOR_M / 2;
    *y = ATM_GRID_Y0 + (s / ATM_GRID_W) * ATM_SECTOR_M + ATM_SECTOR_M / 2;
}

/* ------------------------------------------------------------------ temperatura y humedad */

/* Ciclo del día: -50 (5 a. m.) a +60 (15 h) décimas; triángulo. */
static int32_t atm_diurnal(unsigned hour, unsigned minute)
{
    const int32_t t = (int32_t)(hour % 24u) * 60 + (int32_t)minute;  // minutos
    const int32_t cold = 5 * 60, hot = 15 * 60;
    if (t >= cold && t <= hot) return -50 + 110 * (t - cold) / (hot - cold);
    const int32_t since = t > hot ? t - hot : t + 24 * 60 - hot;
    return 60 - 110 * since / (24 * 60 - (hot - cold));
}

/* Estación: Los Santos casi no cambia; -1,5 °C en enero, +1,5 °C en julio. */
static int32_t atm_season(unsigned month)
{
    static const int8_t m[12] = {-15, -12, -6, 0, 6, 12, 15, 15, 9, 3, -6, -12};
    return m[month % 12u];
}

static int16_t atm_temp_at(const Atmos *a, enum AtmRegion r, int32_t z)
{
    const AtmRegionInfo *ri = &atm_regions[r];
    int32_t t = ri->temp + atm_diurnal(a->hour, a->minute) + atm_season(a->month);
    if (r == AR_OCEAN || r == AR_ALAMO) t = ri->temp + atm_diurnal(a->hour, a->minute) / 3;  // el agua no cambia tanto
    if (z > ri->altitude) t -= (z - ri->altitude) * 65 / 1000;  // 6,5 °C por km
    return (int16_t)t;
}

static int16_t atm_humidity_at(const Atmos *a, enum AtmRegion r, int sector)
{
    int32_t h = atm_regions[r].humidity;
    // De noche sube; en la tarde baja.
    h -= atm_diurnal(a->hour, a->minute) * 2;
    if (sector >= 0) h += a->soil[sector] * 2;  // suelo mojado: el aire también
    if (h < 50) h = 50;
    if (h > 1000) h = 1000;
    return (int16_t)h;
}

/* ------------------------------------------------------------------ tormentas */

static AtmStorm *atm_free_slot(Atmos *a)
{
    const unsigned max = a->cfg.max_storms ? a->cfg.max_storms : 1u;
    for (unsigned i = 0; i < max && i < ATM_MAX_STORMS; ++i)
        if (a->storms[i].kind == SK_NONE) return &a->storms[i];
    return 0;
}

static int16_t atm_storm_radius(const AtmStorm *s)
{
    // Núcleo de lluvia: 250 m recién formada, hasta 1050 m madura (arena: el doble).
    int32_t r = 250 + s->intensity * 8 / 10;
    if (s->kind == SK_SAND) r *= 2;
    return (int16_t)r;
}

/* Nace una tormenta en (x, y). kind: SK_RAIN, SK_THUNDER o SK_SAND. Devuelve el hueco o 0 si no cabe. */
static AtmStorm *atm_spawn_storm(Atmos *a, int32_t x, int32_t y, enum AtmStormKind kind, int peak)
{
    AtmStorm *s = atm_free_slot(a);
    if (!s) return 0;
    s->kind = (uint8_t)kind;
    s->phase = SP_FORMING;
    s->x = x * 10;
    s->y = y * 10;
    s->intensity = 50;
    s->peak = (int16_t)(peak < 200 ? 200 : peak > 1000 ? 1000 : peak);
    s->age = 0;
    s->phase_len = 180u + atm_rand(a, 300);   // 3 a 8 min formándose
    s->id = ++a->next_id;
    s->radius = atm_storm_radius(s);
    return s;
}

/* Ganas de formar tormenta en un sector ahora (0 a ~1000). */
static int32_t atm_instability(const Atmos *a, int sector)
{
    int32_t x, y;
    atm_sector_center(sector, &x, &y);
    const enum AtmRegion r = atm_region_at(x, y);
    const AtmRegionInfo *ri = &atm_regions[r];
    const int32_t t = atm_temp_at(a, r, ri->altitude), h = atm_humidity_at(a, r, sector);
    // Calor + humedad, más en la tarde (convección), algo de noche en el mar.
    int32_t v = ri->genesis * 60;
    v += (t - 200) * 2;            // cada grado sobre 20 °C suma
    v += (h - 500) * 3 / 5;
    if (a->hour >= 13 && a->hour <= 19) v += 150;
    if (r == AR_OCEAN && (a->hour >= 22 || a->hour <= 6)) v += 100;
    return v;
}

static void atm_try_genesis(Atmos *a)
{
    // Una vez por minuto: se miran 12 sectores al azar y nace en el más inestable si pasa el umbral.
    int best = -1;
    int32_t best_v = 0;
    for (unsigned k = 0; k < 12u; ++k) {
        const int s = (int)atm_rand(a, ATM_GRID_W * ATM_GRID_H);
        const int32_t v = atm_instability(a, s);
        if (v > best_v) { best_v = v; best = s; }
    }
    if (best < 0) return;
    // Probabilidad: inestabilidad sobre 1000, por la tasa de la configuración.
    const uint32_t chance = (uint32_t)(best_v > 0 ? best_v : 0) * a->cfg.storm_rate / 100u;
    if (atm_rand(a, 40000) >= chance) return;
    int32_t x, y;
    atm_sector_center(best, &x, &y);
    const enum AtmRegion r = atm_region_at(x, y);
    const bool electric = best_v > 600 || atm_rand(a, 3) == 0;
    atm_spawn_storm(a, x, y, electric ? SK_THUNDER : SK_RAIN, 400 + (int)atm_rand(a, 600));
    (void)r;
}

static void atm_try_sandstorm(Atmos *a)
{
    if (!a->cfg.sandstorms || a->hour < 11 || a->hour > 19) return;
    if (a->wind_speed < 50) return;  // con menos de 5 m/s no se levanta la arena
    for (unsigned i = 0; i < ATM_MAX_STORMS; ++i) if (a->storms[i].kind == SK_SAND) return;  // una a la vez
    const int s = (int)atm_rand(a, ATM_GRID_W * ATM_GRID_H);
    int32_t x, y;
    atm_sector_center(s, &x, &y);
    const enum AtmRegion r = atm_region_at(x, y);
    if (!atm_regions[r].sand || a->soil[s] > 40) return;  // arena seca
    if (atm_humidity_at(a, r, s) > 350) return;
    if (atm_rand(a, 100) >= 3u * a->cfg.storm_rate / 100u) return;
    atm_spawn_storm(a, x, y, SK_SAND, 500 + (int)atm_rand(a, 500));
}

static void atm_strike(Atmos *a, const AtmStorm *s)
{
    // Un rayo en un punto al azar del núcleo (más cerca del centro).
    const unsigned ang = atm_rand(a, 256);
    const int32_t d = (int32_t)atm_rand(a, (uint32_t)s->radius) * (int32_t)atm_rand(a, 1000) / 1000;
    AtmStrike *k = &a->strikes[a->strike_count % ATM_MAX_STRIKES];
    k->x = s->x / 10 + d * atm_sin(ang) / 1024;
    k->y = s->y / 10 + d * atm_cos(ang) / 1024;
    k->at = a->now;
    k->storm_id = s->id;
    ++a->strike_count;
}

static void atm_storm_step(Atmos *a, AtmStorm *s)
{
    ++s->age;
    switch (s->phase) {
    case SP_FORMING:
        s->intensity = (int16_t)(50 + (s->peak - 50) * (int32_t)s->age / (int32_t)s->phase_len);
        if (s->age >= s->phase_len) { s->phase = SP_MATURE; s->age = 0; s->phase_len = 300u + atm_rand(a, 600); }
        break;
    case SP_MATURE:
        // Madura: pulsa un poquito.
        s->intensity = (int16_t)(s->peak - (int32_t)atm_rand(a, 60));
        if (s->age >= s->phase_len) { s->phase = SP_DYING; s->age = 0; s->phase_len = 180u + atm_rand(a, 300); }
        break;
    case SP_DYING:
        s->intensity = (int16_t)(s->peak - s->peak * (int32_t)s->age / (int32_t)s->phase_len);
        if (s->age >= s->phase_len || s->intensity <= 0) { s->kind = SK_NONE; return; }
        break;
    }
    // La arena fuera del desierto se deshace rápido; la lluvia sobre el desierto caliente también se debilita.
    const enum AtmRegion r = atm_region_at(s->x / 10, s->y / 10);
    if (s->kind == SK_SAND && !atm_regions[r].sand && s->phase != SP_DYING) { s->phase = SP_DYING; s->age = 0; s->phase_len = 90; }
    s->radius = atm_storm_radius(s);
    // Se mueve con el viento dominante, a la mitad (el mapa es chiquito: así se alcanza a verla venir).
    const int32_t speed = a->wind_speed / 2;  // dm/s
    s->x += speed * atm_sin(a->wind_dir) / 1024;
    s->y += speed * atm_cos(a->wind_dir) / 1024;
    // Fuera del mapa (más de 6 km del borde): se olvida.
    if (s->x < (ATM_GRID_X0 - 6000) * 10 || s->y < (ATM_GRID_Y0 - 6000) * 10 ||
        s->x > (ATM_GRID_X0 + ATM_GRID_W * ATM_SECTOR_M + 6000) * 10 ||
        s->y > (ATM_GRID_Y0 + ATM_GRID_H * ATM_SECTOR_M + 6000) * 10) { s->kind = SK_NONE; return; }
    // Rayos: hasta uno cada ~8 s en lo más fuerte.
    if (s->kind == SK_THUNDER && s->intensity > 450) {
        const uint32_t chance = (uint32_t)(s->intensity - 400) * a->cfg.lightning_rate / 100u;  // sobre 5000
        if (atm_rand(a, 5000) < chance) atm_strike(a, s);
    }
}

/* ------------------------------------------------------------------ suelo */

static void atm_soil_step(Atmos *a, unsigned seconds)
{
    const bool day = a->hour >= 7 && a->hour <= 18;
    for (int s = 0; s < ATM_GRID_W * ATM_GRID_H; ++s) {
        int32_t x, y;
        atm_sector_center(s, &x, &y);
        // Lluvia encima: moja según la intensidad (núcleo completo: lleno en ~4 min).
        int32_t wet_add = 0;
        for (unsigned i = 0; i < ATM_MAX_STORMS; ++i) {
            const AtmStorm *st = &a->storms[i];
            if (st->kind != SK_RAIN && st->kind != SK_THUNDER) continue;
            const uint32_t d = atm_dist(x - st->x / 10, y - st->y / 10);
            if (d >= (uint32_t)st->radius) continue;
            const int32_t here = st->intensity * (int32_t)((uint32_t)st->radius - d) / st->radius;
            const int32_t add = here * (int32_t)seconds / 240;
            if (add > wet_add) wet_add = add;
        }
        int32_t m = a->soil[s] + wet_add;
        if (!wet_add) {
            // Secado por minuto según la superficie; el sol y el calor lo apuran.
            static const uint8_t dry_per_min[AS_SURFACES] = {0, 12, 9, 3, 4, 10};
            const enum AtmRegion r = atm_region_at(x, y);
            const AtmRegionInfo *ri = &atm_regions[r];
            int32_t rate = dry_per_min[ri->surface] * (int32_t)seconds;
            rate = rate * (day ? 3 : 1) / 2;
            const int32_t t = atm_temp_at(a, r, ri->altitude);
            rate = rate * (t > 0 ? t + 100 : 100) / 350;
            rate += a->wind_speed / 40 * (int32_t)seconds;   // el viento seca
            m -= rate / 60;
            if (ri->surface == AS_WATER) m = 255;
        }
        a->soil[s] = (uint8_t)(m < 0 ? 0 : m > 255 ? 255 : m);
    }
}

/* ------------------------------------------------------------------ viento */

static void atm_wind_step(Atmos *a)
{
    // La dirección gira despacio (deriva aleatoria acotada); la velocidad sigue el día.
    if (atm_rand(a, 120) == 0) a->wind_turn = (int16_t)((int)atm_rand(a, 3) - 1);
    if (atm_rand(a, 30) == 0) a->wind_dir = (uint16_t)((a->wind_dir + 256 + a->wind_turn) & 255);
    int32_t target = 30 + (atm_diurnal(a->hour, a->minute) + 50) * 40 / 110;  // 3 a 7 m/s
    if (a->wind_speed < target) ++a->wind_speed;
    else if (a->wind_speed > target) --a->wind_speed;
}

/* ------------------------------------------------------------------ API */

static void atm_init(Atmos *a, uint32_t seed, const AtmConfig *cfg)
{
    for (unsigned i = 0; i < sizeof *a; ++i) ((unsigned char *)a)[i] = 0;
    a->cfg.storm_rate = cfg->storm_rate;
    a->cfg.time_scale = cfg->time_scale;
    a->cfg.max_storms = cfg->max_storms;
    a->cfg.lightning_rate = cfg->lightning_rate;
    a->cfg.sandstorms = cfg->sandstorms;
    if (!a->cfg.max_storms || a->cfg.max_storms > ATM_MAX_STORMS) a->cfg.max_storms = ATM_MAX_STORMS;
    if (!a->cfg.time_scale) a->cfg.time_scale = 100;
    a->seed = seed | 1u;
    a->hour = 12;
    a->month = 6;
    a->wind_dir = (uint16_t)atm_rand(a, 256);
    a->wind_speed = 40;
    for (int s = 0; s < ATM_GRID_W * ATM_GRID_H; ++s) {
        int32_t x, y;
        atm_sector_center(s, &x, &y);
        a->soil[s] = atm_regions[atm_region_at(x, y)].surface == AS_WATER ? 255 : 20;
    }
}

static void atm_set_clock(Atmos *a, unsigned hour, unsigned minute, unsigned month)
{
    a->hour = (uint8_t)(hour % 24u);
    a->minute = (uint8_t)(minute % 60u);
    a->month = (uint8_t)(month % 12u);
}

static void atm_one_step(Atmos *a)
{
    a->now += ATM_STEP_MS;
    ++a->steps;
    atm_wind_step(a);
    for (unsigned i = 0; i < ATM_MAX_STORMS; ++i) if (a->storms[i].kind != SK_NONE) atm_storm_step(a, &a->storms[i]);
    if (a->steps % 60u == 0) atm_try_genesis(a);
    if (a->steps % 30u == 15u) atm_try_sandstorm(a);
    if (a->steps % ATM_SOIL_EVERY == 0) atm_soil_step(a, ATM_SOIL_EVERY);
}

/* Avanza dt ms de juego (multiplicado por la escala de tiempo). Como mucho 10 s de una vez. */
static void atm_advance(Atmos *a, uint32_t dt)
{
    if (dt > 10000u) dt = 10000u;
    a->acc += dt * a->cfg.time_scale / 100u;
    while (a->acc >= ATM_STEP_MS) {
        a->acc -= ATM_STEP_MS;
        atm_one_step(a);
    }
}

/* Lo que se siente en (x, y, z). */
static void atm_sample(const Atmos *a, int32_t x, int32_t y, int32_t z, AtmLocal *out)
{
    const enum AtmRegion r = atm_region_at(x, y);
    const AtmRegionInfo *ri = &atm_regions[r];
    const int sector = atm_sector_of(x, y);
    out->region = (uint8_t)r;
    out->surface = ri->surface;
    out->temp = atm_temp_at(a, r, z);
    out->humidity = atm_humidity_at(a, r, sector);
    out->rain = out->sand = 0;
    out->electric = false;
    out->storm_m = -1;
    out->storm_dir = 0;
    int32_t cloud = ri->cloud * 40 + (out->humidity - 400) / 2;
    int32_t gust = 0;
    for (unsigned i = 0; i < ATM_MAX_STORMS; ++i) {
        const AtmStorm *s = &a->storms[i];
        if (s->kind == SK_NONE) continue;
        const int32_t dx = s->x / 10 - x, dy = s->y / 10 - y;
        const uint32_t d = atm_dist(dx, dy);
        const int32_t edge = (int32_t)d - s->radius;
        if (s->kind != SK_SAND && (out->storm_m < 0 || edge < out->storm_m)) {
            out->storm_m = edge < 0 ? 0 : edge;
            out->storm_dir = atm_angle(dx, dy);
        }
        if (d < (uint32_t)s->radius) {
            // Dentro del núcleo: lleno en el centro, se va aflojando hacia el borde (el último 40 %).
            const int32_t inner = s->radius * 6 / 10;
            int32_t here = d <= (uint32_t)inner ? s->intensity
                                                : s->intensity * (s->radius - (int32_t)d) / (s->radius - inner);
            if (s->kind == SK_SAND) { if (here > out->sand) out->sand = (int16_t)here; }
            else if (here > out->rain) { out->rain = (int16_t)here; out->electric = s->kind == SK_THUNDER; }
        }
        // Nubes: el yunque llega a 2,5 veces el núcleo.
        const uint32_t anvil = (uint32_t)s->radius * 5u / 2u;
        if (s->kind != SK_SAND && d < anvil) {
            const int32_t c = s->intensity * (int32_t)(anvil - d) / (int32_t)anvil + 200;
            if (c > cloud) cloud = c;
        }
        // Ráfagas de salida: delante de la tormenta, hasta 1,8 veces el núcleo.
        const uint32_t front = (uint32_t)s->radius * 9u / 5u;
        if (d < front) {
            const int32_t g = s->intensity * (int32_t)(front - d) / (int32_t)front / (s->kind == SK_SAND ? 7 : 10);
            if (g > gust) gust = g;
        }
    }
    out->cloud = (int16_t)(cloud < 0 ? 0 : cloud > 1000 ? 1000 : cloud);
    out->wind = (int16_t)(a->wind_speed + gust);
    out->wind_dir = a->wind_dir;
    out->wet = (int16_t)(sector >= 0 ? a->soil[sector] * 1000 / 255 : 1000);
    if (ri->surface == AS_WATER) out->wet = 0;  // en el agua no hay charcos que mostrar
    out->mud = (ri->surface == AS_DIRT || ri->surface == AS_GRASS) && out->wet > 600;
    // Niebla: humedad alta, madrugada, poco viento, y en la montaña cuando las nubes tocan el suelo.
    int32_t fog = (out->humidity - 700) * ri->fog / 3;
    if (a->hour >= 4 && a->hour <= 9) fog = fog * 2;
    else fog = fog / 2;
    if (z > 450 && out->cloud > 500) fog += (z - 450) * 2 + (out->cloud - 500);
    fog -= out->wind * 3;
    out->fog = (int16_t)(fog < 0 ? 0 : fog > 1000 ? 1000 : fog);
}

/* ------------------------------------------------------------------ del modelo al clima del juego */

/* Los climas del juego que usa el plugin (en este orden; el plugin tiene sus hashes). */
enum AtmWeather { AW_EXTRASUNNY, AW_CLEAR, AW_CLOUDS, AW_OVERCAST, AW_RAIN, AW_THUNDER, AW_CLEARING, AW_FOGGY, AW_COUNT };

/* Escalera del cielo: 0 = muy soleado ... 500 = tormenta eléctrica. */
static int32_t atm_sky_target(const AtmLocal *l)
{
    if (l->rain > 0) {
        // Con lluvia: de cubierto (300) a lluvia (400); eléctrica fuerte sube a tormenta (500).
        int32_t v = 300 + l->rain / 4;   // 1000 -> 550
        if (v > 400 && !l->electric) v = 400;
        if (v > 500) v = 500;
        return v;
    }
    return l->cloud * 3 / 10;  // 0 a 300
}

/* Acerca el valor del cielo al objetivo como mucho rate por segundo (transiciones progresivas). */
static int32_t atm_smooth(int32_t current, int32_t target, uint32_t dt, int32_t per_second)
{
    const int32_t step = per_second * (int32_t)(dt > 10000u ? 10000u : dt) / 1000;
    const int32_t s = step < 1 ? 1 : step;
    if (current < target) return current + s > target ? target : current + s;
    if (current > target) return current - s < target ? target : current - s;
    return current;
}

typedef struct { uint8_t a, b; uint16_t pct; } AtmBlend;   // pct: 0 a 1000 de b

/* La mezcla de dos climas del juego para un valor del cielo, la niebla, la arena y el suelo mojado. */
static AtmBlend atm_blend(int32_t sky, const AtmLocal *l)
{
    static const uint8_t ladder[6] = {AW_EXTRASUNNY, AW_CLEAR, AW_CLOUDS, AW_OVERCAST, AW_RAIN, AW_THUNDER};
    if (sky < 0) sky = 0;
    if (sky > 500) sky = 500;
    unsigned i = (unsigned)sky / 100u;
    AtmBlend b = {ladder[i], ladder[i < 5 ? i + 1 : 5], (uint16_t)((sky % 100) * 10)};
    if (i >= 5) b.pct = 0;
    // Arena o niebla mandan sobre un cielo sin lluvia: mezcla hacia FOGGY.
    const int32_t haze = l->sand > l->fog ? l->sand : l->fog;
    if (l->rain == 0 && haze > 100) {
        b.a = ladder[i];
        b.b = AW_FOGGY;
        b.pct = (uint16_t)(haze > 1000 ? 1000 : haze);
        return b;
    }
    // Sin lluvia y el suelo mojado: «aclarando» (calles brillantes y charcos) en vez de nubes/cubierto.
    if (l->rain == 0 && l->wet > 300 && sky >= 100) {
        b.a = ladder[i < 3 ? i : 3];
        b.b = AW_CLEARING;
        b.pct = (uint16_t)(l->wet > 900 ? 1000 : (l->wet - 300) * 1000 / 600);
    }
    return b;
}

/* Cortinas de lluvia que se ven de lejos: las tormentas de lluvia entre near y far metros, de la más cerca a la
 * más lejos. Devuelve cuántas puso en out (índices de tormenta). */
static unsigned atm_curtains(const Atmos *a, int32_t x, int32_t y, int32_t near, int32_t far, unsigned max,
                             uint8_t *out, uint32_t *dist)
{
    unsigned n = 0;
    for (unsigned i = 0; i < ATM_MAX_STORMS; ++i) {
        const AtmStorm *s = &a->storms[i];
        if ((s->kind != SK_RAIN && s->kind != SK_THUNDER) || s->intensity < 200) continue;
        const uint32_t d = atm_dist(s->x / 10 - x, s->y / 10 - y);
        if ((int32_t)d < near + s->radius || (int32_t)d > far) continue;
        // Ordenado por distancia (inserción).
        unsigned k = n < max ? n++ : max;
        if (k == max && (k == 0 || dist[k - 1] <= d)) continue;
        if (k == max) --k;
        while (k > 0 && dist[k - 1] > d) { out[k] = out[k - 1]; dist[k] = dist[k - 1]; --k; }
        out[k] = (uint8_t)i;
        dist[k] = d;
    }
    return n;
}

#endif
