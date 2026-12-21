/* Pruebas del modelo en el PC: cc -O2 -Wall -Wextra -o /tmp/t tests/test_model.c && /tmp/t */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <time.h>
#include "../atmos_model.h"

static int failures;
#define CHECK(cond, ...) do { if (!(cond)) { ++failures; printf("FALLA: "); printf(__VA_ARGS__); printf("\n"); } } while (0)

static const char *const weather_names[AW_COUNT] = {"EXTRASUNNY", "CLEAR", "CLOUDS", "OVERCAST", "RAIN", "THUNDER", "CLEARING", "FOGGY"};

static void test_regions(void)
{
    struct { int x, y, r; } p[] = {
        {2005, 3774, AR_SANDY}, {900, 4100, AR_ALAMO}, {200, -900, AR_LOS_SANTOS}, {-276, 6226, AR_PALETO},
        {500, 5600, AR_CHILIAD}, {1687, 4929, AR_GRAPESEED}, {2540, 2594, AR_GRAND_SENORA}, {-4000, -3000, AR_OCEAN},
        {621, 1100, AR_HILLS}, {-2555, 2334, AR_COUNTRY},
    };
    for (unsigned i = 0; i < sizeof p / sizeof *p; ++i)
        CHECK(atm_region_at(p[i].x, p[i].y) == (enum AtmRegion)p[i].r, "región de (%d,%d): %s", p[i].x, p[i].y,
              atm_regions[atm_region_at(p[i].x, p[i].y)].name);
}

static void test_trig(void)
{
    for (unsigned a = 0; a < 256; a += 7) {
        const int32_t s = atm_sin(a), c = atm_cos(a);
        const int32_t r2 = s * s + c * c;
        CHECK(r2 > 1000000 && r2 < 1100000, "sen²+cos² en %u = %d", a, r2);
        const uint16_t back = atm_angle(s * 10, c * 10);
        CHECK(((back - a + 256) & 255) <= 1 || ((a - back + 256) & 255) <= 1, "ángulo %u volvió %u", a, back);
    }
}

/* Sandy Shores: estacionado, una tormenta eléctrica nace sobre el Alamo Sea y viene. */
static void test_sandy(void)
{
    AtmConfig cfg = {0, 100, 6, 100, 0};  // sin tormentas al azar: solo la de la prueba
    Atmos *a = calloc(1, sizeof *a);
    atm_init(a, 1234, &cfg);
    atm_set_clock(a, 15, 0, 7);
    const int32_t px = 2005, py = 3774, pz = 32;
    const int32_t sx = 0, sy = 4300;  // oeste del Alamo Sea, ~2,1 km del jugador
    a->wind_dir = atm_angle(px - sx, py - sy);
    a->wind_speed = 60;  // 6 m/s
    AtmStorm *s = atm_spawn_storm(a, sx, sy, SK_THUNDER, 950);
    CHECK(s != 0, "no nació la tormenta");
    if (!s) return;
    AtmLocal l;
    atm_sample(a, px, py, pz, &l);
    printf("Sandy: %s %d,%d °C humedad %d %% viento %d m/s; tormenta a %d m\n", atm_regions[l.region].name,
           l.temp / 10, l.temp % 10, l.humidity / 10, l.wind / 10, l.storm_m);
    int32_t sky = atm_sky_target(&l), last_sky = sky;
    int first_curtain = -1, rain_at = -1, max_jump = 0, strikes_seen = 0, flashes = 0;
    uint32_t last_strikes = a->strike_count;
    int max_rain = 0;
    const char *phases = "";
    for (int t = 0; t < 3600; ++t) {
        atm_advance(a, 1000);
        atm_sample(a, px, py, pz, &l);
        sky = atm_smooth(sky, atm_sky_target(&l), 1000, 4);  // 100 puntos de escalera en 25 s
        const int jump = abs(sky - last_sky);
        if (jump > max_jump) max_jump = jump;
        last_sky = sky;
        uint8_t idx[4];
        uint32_t dist[4];
        const unsigned n = atm_curtains(a, px, py, 600, 9000, 3, idx, dist);
        if (n && first_curtain < 0) first_curtain = t;
        if (l.rain > 0 && rain_at < 0) {
            rain_at = t;
            phases = s->phase == SP_FORMING ? "formándose" : s->phase == SP_MATURE ? "madura" : "deshaciéndose";
        }
        if (l.rain > max_rain) max_rain = l.rain;
        while (last_strikes < a->strike_count) {
            const AtmStrike *k = &a->strikes[last_strikes % ATM_MAX_STRIKES];
            const uint32_t d = atm_dist(k->x - px, k->y - py);
            const uint32_t delay = d * 1000u / 343u;
            if (strikes_seen < 6)
                printf("  t=%4d s rayo a %5u m: %s, trueno %u,%u s después\n", t, d, d < 2500 ? "destello" : "solo se ve de lejos",
                       delay / 1000, delay % 1000 / 100);
            if (d < 2500) ++flashes;
            ++strikes_seen;
            ++last_strikes;
        }
        if (t % 300 == 0) {
            const AtmBlend b = atm_blend(sky, &l);
            printf("  t=%2d min tormenta %s int %d radio %d m, borde a %d m; aquí lluvia %d nubes %d viento %d m/s suelo %d -> %s/%s %d%%\n",
                   t / 60, s->kind ? "viva" : "acabada", s->intensity, s->radius, l.storm_m, l.rain, l.cloud, l.wind / 10, l.wet,
                   weather_names[b.a], weather_names[b.b], b.pct / 10);
        }
    }
    printf("Sandy: cortina visible desde t=%d s; llueve encima desde t=%d s (tormenta %s); lluvia máx %d; rayos %d (%d cerca)\n",
           first_curtain, rain_at, phases, max_rain, strikes_seen, flashes);
    CHECK(first_curtain >= 0 && first_curtain < 120, "la cortina debía verse al principio (t=%d)", first_curtain);
    CHECK(rain_at > 60 && rain_at < 1800, "la lluvia debía llegar en 1 a 30 min (t=%d)", rain_at);
    CHECK(max_rain > 400, "debía llover fuerte (%d)", max_rain);
    CHECK(strikes_seen > 3, "debía haber rayos (%d)", strikes_seen);
    CHECK(max_jump <= 4, "el cielo debía cambiar suave (salto %d)", max_jump);
    CHECK(l.wet < 1000, "suelo");
    free(a);
}

/* Después de la lluvia el suelo se seca: el asfalto antes que la tierra. */
static void test_soil(void)
{
    AtmConfig cfg = {0, 100, 6, 0, 0};
    Atmos *a = calloc(1, sizeof *a);
    atm_init(a, 7, &cfg);
    atm_set_clock(a, 13, 0, 7);
    const int ls = atm_sector_of(200, -900), dirt = atm_sector_of(-2555, 2334);
    a->soil[ls] = a->soil[dirt] = 255;
    int t_ls = -1, t_dirt = -1;
    for (int t = 0; t < 4 * 3600; ++t) {
        atm_advance(a, 1000);
        if (t_ls < 0 && a->soil[ls] < 40) t_ls = t;
        if (t_dirt < 0 && a->soil[dirt] < 40) t_dirt = t;
    }
    printf("Suelo: asfalto de Los Santos seco en %d min, tierra del campo en %d min\n", t_ls / 60, t_dirt / 60);
    CHECK(t_ls > 0 && (t_dirt < 0 || t_ls < t_dirt), "el asfalto debía secarse antes");
    free(a);
}

/* Dos días de juego con tormentas al azar: dónde nacen. */
static void test_climate(void)
{
    AtmConfig cfg = {100, 100, 6, 100, 1};
    Atmos *a = calloc(1, sizeof *a);
    atm_init(a, 99, &cfg);
    unsigned born[AR_REGIONS] = {0}, sand = 0, total = 0;
    uint32_t seen[64] = {0};
    unsigned seen_n = 0;
    clock_t c0 = clock();
    for (int t = 0; t < 2 * 24 * 3600; ++t) {
        atm_set_clock(a, (unsigned)(t / 3600 % 24), (unsigned)(t / 60 % 60), 6);
        atm_advance(a, 1000);
        for (unsigned i = 0; i < ATM_MAX_STORMS; ++i) {
            const AtmStorm *s = &a->storms[i];
            if (s->kind == SK_NONE) continue;
            bool known = false;
            for (unsigned k = 0; k < seen_n; ++k) known = known || seen[k] == s->id;
            if (known) continue;
            if (seen_n < 64) seen[seen_n++] = s->id;
            else { memmove(seen, seen + 1, 63 * sizeof *seen); seen[63] = s->id; }
            ++born[atm_region_at(s->x / 10, s->y / 10)];
            if (s->kind == SK_SAND) ++sand;
            ++total;
        }
    }
    const double ms = (double)(clock() - c0) * 1000.0 / CLOCKS_PER_SEC;
    printf("Dos días: %u tormentas (%u de arena). Por región:", total, sand);
    for (unsigned r = 0; r < AR_REGIONS; ++r) printf(" %s %u;", atm_regions[r].name, born[r]);
    printf("\nCosto: %.3f ms de PC por cada segundo de juego simulado\n", ms / (2 * 24 * 3600));
    CHECK(total > 5, "debían nacer tormentas en dos días (%u)", total);
    free(a);
}

static void test_blend(void)
{
    AtmLocal l;
    memset(&l, 0, sizeof l);
    AtmBlend b = atm_blend(0, &l);
    CHECK(b.a == AW_EXTRASUNNY && b.pct == 0, "cielo 0");
    b = atm_blend(250, &l);
    CHECK(b.a == AW_CLOUDS && b.b == AW_OVERCAST && b.pct == 500, "cielo 250 -> nubes/cubierto 50%%");
    l.rain = 800; l.electric = true;
    CHECK(atm_sky_target(&l) == 500, "lluvia eléctrica fuerte -> tormenta");
    l.electric = false;
    CHECK(atm_sky_target(&l) == 400, "lluvia sin rayos no pasa de lluvia");
    l.rain = 0; l.wet = 900;
    b = atm_blend(150, &l);
    CHECK(b.b == AW_CLEARING, "suelo mojado -> aclarando");
    l.wet = 0; l.sand = 700;
    b = atm_blend(100, &l);
    CHECK(b.b == AW_FOGGY && b.pct == 700, "arena -> niebla 70%%");
}

static void test_determinism(void)
{
    AtmConfig cfg = {150, 100, 6, 100, 1};
    Atmos *a = calloc(1, sizeof *a), *b = calloc(1, sizeof *b);
    atm_init(a, 42, &cfg);
    atm_init(b, 42, &cfg);
    for (int t = 0; t < 7200; ++t) { atm_advance(a, 1000); atm_advance(b, 1000); }
    CHECK(memcmp(a, b, sizeof *a) == 0, "mismo comienzo, mismo resultado");
    free(a);
    free(b);
}

int main(void)
{
    test_regions();
    test_trig();
    test_blend();
    test_sandy();
    test_soil();
    test_climate();
    test_determinism();
    printf(failures ? "\n%d pruebas fallaron\n" : "\nTodas las pruebas pasaron\n", failures);
    return failures != 0;
}
