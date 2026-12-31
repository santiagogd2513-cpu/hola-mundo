/*
 * Camello 360 V1.6: el metro.
 *
 * Menú rojo (B sostenida manejando cualquier vehículo) → «Metro»: saca el metro de dos vagones en el andén más
 * cercano de las 10 estaciones y te monta en la cabina. Otra vez la misma fila (ya con metro): lo borra.
 * Manejando el metro:
 *   - RT acelera, LT frena (quieto: reversa). Sin gatillos sigue a la misma velocidad. Y: bajarte.
 *     A pie junto al metro, Y te devuelve a la cabina (el juego no deja subirse a un tren).
 *   - X tocada (quieto): abrir / cerrar puertas. X sostenida 0,5 s: rutas. Sostenida hasta 1,5 s: el daño (camello.h).
 *
 * Las puertas son las del propio juego. Cada vagón tiene un «paso» (m_TrainState, CTrain+0xB14):
 *   0 andando, 1 llegando, 2 abriendo puertas, 3 puertas abiertas (sube y baja gente), 4 cerrando, 5 arrancando.
 * El metro normal se pone solo en 1 al llegar a un andén; aquí X lo pone en 2 con la función del juego que cambia el
 * paso (0x82ea3ea0) y el juego hace lo demás: abre, sube y baja gente, anuncia la estación, cierra.
 * Pero el juego solo abre hacia los lados que dicen los bits 6-7 de CTrain+0xADD (0 ninguno, 1 y 2 según el andén,
 * 3 los dos), y esos los llena él cuando su metro llega solo: con el nuestro quedaban en 0. Se ponen en 3.
 *
 * Rutas (V1.6): la vía es una vuelta cerrada (metro_track.h); las rutas son tramos de esa vuelta. La siguiente
 * estación sale en el mapa; hay que parar en el andén (±20 m del punto donde para el metro del juego), abrir y esperar
 * a que el juego cierre. Pago según los km y el horario del juego; propina por esperar bien, descuento por pasarse
 * una estación, por cerrarle la puerta en la cara a la gente o por arrancar con las puertas abiertas.
 *
 * Direcciones del juego (TU0, sacadas del código del juego; se revisan con su huella antes de usarlas):
 *   0x82362db8: número de entidad → dirección (la misma que usan todas las funciones de vehículos).
 *   CTrain+0x644 = 11 (es un tren), +0xAC4 locomotora, +0xACC vagón siguiente, +0xADD lados, +0xB14 paso.
 */

#define METRO_NATIVES(X) \
    X(MN_NEW_TRAIN, 0x82db9560, 0x9f184889)    /* CREATE_MISSION_TRAIN */ \
    X(MN_TRAIN_SPEED, 0x82df4fa0, 0x043ad1ed)  /* SET_TRAIN_SPEED */ \
    X(MN_TRAIN_CRUISE, 0x82df4fb0, 0xadb1368d) /* SET_TRAIN_CRUISE_SPEED */ \
    X(MN_DELETE_TRAIN, 0x82df5638, 0xb8e5c7ed) /* DELETE_MISSION_TRAIN */ \
    X(MN_CARRIAGE, 0x82df55f8, 0x915915c0)     /* GET_TRAIN_CARRIAGE */ \
    X(MN_WARP_INTO, 0x82de6990, 0xf0bc2d49)    /* SET_PED_INTO_VEHICLE */ \
    X(MN_LOCAL_OFFSET, 0x82d77658, 0x33983abe) /* GET_OFFSET_FROM_ENTITY_IN_WORLD_COORDS */ \
    X(MN_SET_COORDS, 0x82d78380, 0xa33a2dea)   /* SET_ENTITY_COORDS */ \
    X(MN_CLOCK_HOURS, 0x82d5a6d8, 0x9b505a3f)  /* GET_CLOCK_HOURS */ \
    X(MN_ENTITY_PTR, 0x82362db8, 0xf4e6b6be)   /* del juego: número de entidad → dirección */ \
    X(MN_TRAIN_STATE, 0x82ea3ea0, 0xb1eba320)  /* del juego: CTrain, cambiar de paso */

#define METRO_ADDRESS(name, address, hash) static const uint32_t name = address;
METRO_NATIVES(METRO_ADDRESS)
#undef METRO_ADDRESS

#include "metro_track.h"
#ifndef MTRACK_AT
#define MTRACK_AT(i) ((int32_t)mtrack_at[i])       /* la TU trae una tabla más corta */
#endif

/* Lo que cambia la title update: cómo se mide el lado del tren, el control de bajarse y los avisos de los botones. */
#ifndef TRAIN_SIDE
#define TRAIN_SIDE(train, at) invoke_with_result(MN_LOCAL_OFFSET, (uint32_t[]){train, bits(3.5f), 0, bits(0.5f)}, 4, at)
#endif
#ifndef TRAIN_EXIT_CONTROL
#define TRAIN_EXIT_CONTROL 75
#endif
#ifndef METRO_KEYS
#define METRO_KEYS "RT/LT manejar   X puertas   X sostenida: rutas   Y bajarte"
#endif

#define METRO_MODEL UINT32_C(0x33c9e158)  // joaat("metrotrain")

enum {
    METRO_VARIATION = 24, METRO_LOAD_MS = 8000, METRO_MAX_CARS = 6, METRO_TOP = 6667,  // V1.8: 240 km/h (antes 108)
    MT_TYPE = 0x644, MT_ENGINE = 0xAC4, MT_NEXT = 0xACC, MT_SIDES = 0xADD, MT_STATE = 0xB14, MT_IS_TRAIN = 11,
    METRO_BOARD_M = 9,       // a pie, a menos de esto de un vagón: Y te sube
    METRO_ZONE_M = 20,       // el andén: hasta 20 m antes o después del punto donde para el metro del juego
    METRO_PASS_M = 30,       // más de 30 m después sin abrir: te pasaste
    METRO_GOOD_MS = 8000,    // cerrar tú antes de esto: le cerraste la puerta en la cara a alguien
    METRO_TIP = 15, METRO_MISS = 40, METRO_RUDE = 20, METRO_RUSH_OFF = 30,
    MT_L16 = MTRACK_LENGTH * 16,
};

static const char *const metro_names[] = {
    "Strawberry", "Puerto del Sol", "Parqueadero del aeropuerto", "Aeropuerto Terminal 4", "Burton",
    "Portola Drive", "Del Perro", "Little Seoul", "Pillbox Sur", "Davis",
};

/* Los andenes: los nodos de estación de la vía del metro (trains4.dat), en el orden de la vía. */
static const struct { int16_t x, y, z; uint8_t name; } metro_stops[] = {
    {244, -1199, 37, 0},  {-549, -1291, 25, 1}, {-900, -2344, -14, 2}, {-1104, -2729, -9, 3},
    {-1067, -2708, -9, 3}, {-867, -2295, -14, 2}, {-529, -1267, 25, 1}, {285, -1210, 37, 0},
    {-287, -302, 8, 4},   {-849, -148, 18, 5},  {-1343, -495, 13, 6}, {-473, -681, 10, 7},
    {-223, -1045, 28, 8}, {121, -1736, 28, 9},  {107, -1714, 28, 9},  {-204, -1023, 28, 8},
    {-523, -666, 10, 7},  {-1358, -439, 13, 6}, {-789, -131, 18, 5},  {-302, -345, 8, 4},
};
enum { METRO_STOPS = sizeof metro_stops / sizeof *metro_stops };

/* Las rutas: andenes (índices de metro_stops) en el orden en que avanza el metro. */
typedef struct { const char *name; uint8_t count; uint8_t stops[METRO_STOPS]; } MetroRoute;
static const MetroRoute metro_routes[] = {
    {"Davis - Aeropuerto", 10, {14, 15, 16, 17, 18, 19, 0, 1, 2, 3}},
    {"Aeropuerto - Davis", 10, {4, 5, 6, 7, 8, 9, 10, 11, 12, 13}},
    {"Strawberry - Aeropuerto", 4, {0, 1, 2, 3}},
    {"Aeropuerto - Strawberry", 4, {4, 5, 6, 7}},
    {"Burton - Davis", 6, {8, 9, 10, 11, 12, 13}},
    {"Davis - Burton", 6, {14, 15, 16, 17, 18, 19}},
    {"Expreso Davis - Aeropuerto", 5, {14, 16, 19, 0, 3}},
    {"Expreso Aeropuerto - Davis", 5, {4, 7, 8, 10, 13}},
    {"Vuelta completa", 20, {14, 15, 16, 17, 18, 19, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12, 13}},
};
enum { METRO_ROUTES = sizeof metro_routes / sizeof *metro_routes };

/* El horario sale de la hora del juego. */
static const struct { const char *name; uint8_t percent; } metro_shifts[] = {
    {"Mañana, hora pico", 150}, {"Mediodía", 100}, {"Tarde, hora pico", 130}, {"Noche", 120},
};

enum MetroPhase { MP_DRIVE, MP_DOORS };

static struct {
    uint32_t train, load_started, last_time, check_at, status_until;
    int speed;                   // cm/s; negativa = reversa (con game_physics: la real del tren)
    int target;                  // V1.9: la meta en cm/s (solo con game_physics)
    bool pending, y_down;
    int8_t step;                 // paso de la locomotora (-1: no se pudo leer)
    uint8_t station;             // andén más cercano (sin ruta)
    uint16_t station_m;
    const char *status;
    // rutas
    bool menu_open, route_on, closed_by_player, terminal_told;
    uint8_t menu_row, route, leg, shift, tips, misses, rude, rush_off, pending_route;  // pending_route: ruta + 1
    enum MetroPhase phase;
    uint32_t doors_at, blip, base_pay;
    int32_t progress16, left16;  // posición en la vuelta y lo que falta a la estación (dieciseisavos de metro)
    uint16_t track_i;
    bool tracked;
    // la orientación del metro recién sacado (ver metro_calibrate)
    uint8_t cal_tries;
    uint32_t cal_until;
    int32_t cal_from;
} metro;

static bool metro_game_physics;  // V1.9: «Físicas del juego» (no se borra al borrar el metro)
static bool metro_verified;  // las direcciones de arriba coinciden con este juego (si no, la fila no hace nada)
static uint32_t metro_dir_param = 1;  // el 5.º dato de CREATE_MISSION_TRAIN que hace avanzar en el orden de la vía

static void metro_reset(void)
{
    for (unsigned i = 0; i < sizeof metro; ++i) ((unsigned char *)&metro)[i] = 0;
}

static bool metro_alive(void) { return metro.train && CALL(CN_EXISTS, metro.train); }

static void metro_say(uint32_t time, const char *text)
{
    metro.status = text;
    metro.status_until = time + 5000u;
}

/* Fracción exacta a bits de float (la misma cuenta de Aether, sin coma flotante). */
static uint32_t metro_ratio_bits(unsigned numerator, unsigned denominator)
{
    if (!numerator) return 0;
    int exponent = 0;
    while (numerator >= denominator * 2) { denominator *= 2; ++exponent; }
    while (numerator < denominator) { numerator *= 2; --exponent; }
    uint32_t fraction = 0;
    for (unsigned i = 0, remainder = numerator - denominator; i < 23; ++i) {
        remainder *= 2;
        fraction <<= 1;
        if (remainder >= denominator) { ++fraction; remainder -= denominator; }
    }
    return ((uint32_t)(127 + exponent) << 23) | fraction;
}

static uint32_t metro_cm_bits(int cm)
{
    return cm < 0 ? metro_ratio_bits((unsigned)-cm, 100) | UINT32_C(0x80000000) : metro_ratio_bits((unsigned)cm, 100);
}

#ifdef METRO_OWN_STEPS  // la title update mueve las puertas ella misma
static void metro_set_step(int step);
static int8_t metro_read_step(void);
#else
/* ---------------------------------------------------------------- por dentro del juego */

static uint32_t metro_word(uint32_t address) { return *(volatile uint32_t *)(uintptr_t)address; }

static bool metro_is_train(uint32_t p)
{
    return p && MmIsAddressValid((const void *)(uintptr_t)p) && MmIsAddressValid((const void *)(uintptr_t)(p + MT_STATE)) &&
           metro_word(p + MT_TYPE) == MT_IS_TRAIN;
}

/* Las direcciones de todos los vagones, empezando por la locomotora. */
static unsigned metro_cars(uint32_t out[METRO_MAX_CARS])
{
    if (!metro_alive()) return 0;
    const uint32_t p = ((uint32_t (*)(uint32_t))(uintptr_t)MN_ENTITY_PTR)(metro.train);
    if (!metro_is_train(p)) return 0;
    uint32_t c = metro_word(p + MT_ENGINE);
    if (!metro_is_train(c)) c = p;
    unsigned n = 0;
    while (n < METRO_MAX_CARS && metro_is_train(c)) {
        out[n++] = c;
        c = metro_word(c + MT_NEXT);
    }
    return n;
}

static void metro_set_step(int step)
{
    uint32_t cars[METRO_MAX_CARS];
    const unsigned n = metro_cars(cars);
    for (unsigned i = 0; i < n; ++i) {
        if (step == 2) {
            volatile uint8_t *sides = (volatile uint8_t *)(uintptr_t)(cars[i] + MT_SIDES);
            *sides = (uint8_t)((*sides & 0x3Fu) | 0xC0u);  // abrir a los dos lados (ver arriba)
        }
        ((void (*)(uint32_t, int))(uintptr_t)MN_TRAIN_STATE)(cars[i], step);
    }
}

static int8_t metro_read_step(void)
{
    uint32_t cars[METRO_MAX_CARS];
    return metro_cars(cars) ? (int8_t)metro_word(cars[0] + MT_STATE) : -1;
}

#endif

static bool metro_doors_busy(int8_t step) { return step == 2 || step == 3; }

/* Los vagones como vehículos del juego. */
static unsigned metro_handles(uint32_t out[METRO_MAX_CARS])
{
    unsigned n = 0;
    out[n++] = metro.train;
    for (unsigned i = 1; i < METRO_MAX_CARS && n < METRO_MAX_CARS; ++i) {
        const uint32_t c = CALL(MN_CARRIAGE, metro.train, i);
        if (!c || !CALL(CN_EXISTS, c)) continue;
        bool seen = false;
        for (unsigned k = 0; k < n; ++k) seen = seen || out[k] == c;
        if (!seen) out[n++] = c;
    }
    return n;
}

/* ---------------------------------------------------------------- dónde va en la vía */

/* Diferencia en la vuelta (dieciseisavos), llevada a (-media vuelta, media vuelta]. */
static int32_t metro_wrap(int32_t d)
{
    d %= MT_L16;
    if (d > MT_L16 / 2) d -= MT_L16;
    if (d <= -MT_L16 / 2) d += MT_L16;
    return d;
}

static int32_t metro_stop16(unsigned stop) { return MTRACK_AT(mtrack_stop[stop]) * 16; }

/* Avance en la vuelta (dieciseisavos de metro) de la posición x,y (dieciseisavos). Cerca del último punto conocido,
 * para no saltar a la vía de al lado (en muchas partes las dos vías van pegadas). */
static int32_t metro_locate(int32_t x16, int32_t y16)
{
    unsigned best = metro.track_i;
    int32_t best_d = INT32_MAX;
    const int span = metro.tracked ? 6 : MTRACK_POINTS / 2;
    for (int k = -span; k <= span; ++k) {
        const unsigned i = (unsigned)(((int)metro.track_i + k + MTRACK_POINTS) % MTRACK_POINTS);
        const int32_t dx = x16 / 16 - mtrack_xy[i][0], dy = y16 / 16 - mtrack_xy[i][1];
        if (dx < -3000 || dx > 3000 || dy < -3000 || dy > 3000) continue;
        const int32_t d = dx * dx + dy * dy;
        if (d < best_d) { best_d = d; best = i; }
    }
    metro.track_i = (uint16_t)best;
    metro.tracked = true;
    // Sobre el tramo que sigue (o el anterior si quedó antes del punto).
    for (int back = 0; back < 2; ++back) {
        const unsigned a = back ? (best + MTRACK_POINTS - 1u) % MTRACK_POINTS : best;
        const unsigned b = (a + 1u) % MTRACK_POINTS;
        const int32_t len = b ? MTRACK_AT(b) - MTRACK_AT(a) : MTRACK_LENGTH - MTRACK_AT(a);
        if (len <= 0) continue;
        const int32_t sx = mtrack_xy[b][0] - mtrack_xy[a][0], sy = mtrack_xy[b][1] - mtrack_xy[a][1];
        const int32_t px = x16 - mtrack_xy[a][0] * 16, py = y16 - mtrack_xy[a][1] * 16;
        int32_t t16 = (px * sx + py * sy) / len;  // dieciseisavos sobre el tramo
        if (t16 < 0 && !back) continue;
        if (t16 < 0) t16 = 0;
        if (t16 > len * 16) t16 = len * 16;
        int32_t v = (MTRACK_AT(a) * 16 + t16) % MT_L16;
        return v < 0 ? v + MT_L16 : v;
    }
    return MTRACK_AT(best) * 16;
}

static int32_t metro_progress(void)
{
    uint32_t at[3];
    fuel_position(metro.train, at);
    return metro_locate(fuel_fixed(at[0]), fuel_fixed(at[1]));
}

/* ---------------------------------------------------------------- sacarlo, bajarse, borrarlo */

static void metro_set_speed(int speed)
{
    metro.speed = speed;
    metro.target = speed;
    CALL(MN_TRAIN_SPEED, metro.train, metro_cm_bits(speed));
    CALL(MN_TRAIN_CRUISE, metro.train, metro_cm_bits(speed));
}

static void metro_leave(uint32_t ped)
{
    uint32_t at[4] = {0};
    TRAIN_SIDE(metro.train, at);
    CALL(MN_SET_COORDS, ped, at[0], at[1], at[2], 0, 0, 0, 1);
    metro_set_speed(0);
}

static void metro_blip_clear(void)
{
    if (metro.blip && CALL(CN_BLIP_EXISTS, metro.blip)) CALL(CN_BLIP_REMOVE, (uintptr_t)&metro.blip);
    metro.blip = 0;
}

static void metro_route_end(void)
{
    metro_blip_clear();
    metro.route_on = false;
}

static void metro_delete(uint32_t ped)
{
    if (metro_alive()) {
        if (ped && CALL(CN_VEHICLE_IN, ped, 0) == metro.train) metro_leave(ped);
        uint32_t train = metro.train;
        CALL(MN_DELETE_TRAIN, (uintptr_t)&train);
    }
    metro.train = 0;
    metro.speed = 0;
    metro.cal_until = 0;
}

static void metro_request(uint32_t time, unsigned route_plus_one)
{
    CALL(CN_REQUEST_MODEL, METRO_MODEL);
    metro.pending = true;
    metro.pending_route = (uint8_t)route_plus_one;
    metro.load_started = time;
}

/* Menú rojo: sin metro lo pide; con metro lo borra (y la ruta, si había). */
static void metro_toggle(uint32_t time)
{
    if (!metro_verified) {
        job_help("El metro no está disponible en esta versión del juego.");
        return;
    }
    if (metro.pending) return;
    if (metro_alive()) {
        metro_route_end();
        metro_delete(CALL0(PLAYER_PED_ID));
        job_help("Metro borrado.");
        return;
    }
    metro_request(time, 0);
    job_help("Sacando el metro en el andén más cercano…");
}

static unsigned metro_nearest(uint32_t entity, uint16_t *meters)
{
    uint32_t here[3];
    fuel_position(entity, here);
    const int x = fuel_fixed(here[0]) / 16, y = fuel_fixed(here[1]) / 16;
    unsigned best = 0;
    uint32_t best_d = UINT32_MAX;
    for (unsigned i = 0; i < METRO_STOPS; ++i) {
        const int dx = x - metro_stops[i].x, dy = y - metro_stops[i].y;
        if (dx < -40000 || dx > 40000 || dy < -40000 || dy > 40000) continue;
        const uint32_t d = (uint32_t)(dx * dx) + (uint32_t)(dy * dy);
        if (d < best_d) { best_d = d; best = i; }
    }
    if (meters) *meters = (uint16_t)(best_d > 65535u * 65535u ? 65535u : job_isqrt(best_d));
    return best;
}

/* Crea el metro en un andén y te monta. Con ruta: además revisa hacia dónde quedó mirando (metro_calibrate). */
static bool metro_place(uint32_t time, uint32_t ped, unsigned s, bool calibrate)
{
    metro_delete(ped);  // uno a la vez
    const uint32_t train = CALL(MN_NEW_TRAIN, METRO_VARIATION, fuel_int_f(metro_stops[s].x), fuel_int_f(metro_stops[s].y),
                                fuel_int_f(metro_stops[s].z), metro_dir_param);
    if (!train || !CALL(CN_EXISTS, train)) return false;
    metro.train = train;
    metro_set_speed(0);
    CALL(MN_WARP_INTO, ped, train, UINT32_MAX);  // a la cabina
    metro.track_i = mtrack_stop[s];
    metro.tracked = true;
    if (calibrate) {
        // Se mueve solito un metro: si avanzó al revés del orden de la vía, se saca otra vez con el otro sentido.
        metro.cal_from = metro_progress();
        metro.cal_until = time + 800u;
        metro_set_speed(150);
        metro_say(time, "Acomodando el metro…");
    }
    return true;
}

static void metro_calibrate(uint32_t time, uint32_t ped)
{
    if ((int32_t)(time - metro.cal_until) < 0) {
        metro_set_speed(150);
        return;
    }
    metro.cal_until = 0;
    metro_set_speed(0);
    const int32_t moved = metro_wrap(metro_progress() - metro.cal_from);
    if (moved < -4 && metro.cal_tries < 2) {
        ++metro.cal_tries;
        metro_dir_param ^= 1u;
        const unsigned s = metro.route_on ? metro_routes[metro.route].stops[metro.leg] : metro_nearest(ped, NULL);
        CALL(CN_REQUEST_MODEL, METRO_MODEL);  // sigue cargado: se acaba de usar
        if (!metro_place(time, ped, s, true)) metro_say(time, "No se pudo voltear el metro.");
        CALL(CN_RELEASE_MODEL, METRO_MODEL);
        return;
    }
    metro_say(time, metro.route_on ? "Listo: abre las puertas con X." : "Listo.");
}

static void metro_route_blip(void)
{
    metro_blip_clear();
    const unsigned s = metro_routes[metro.route].stops[metro.leg];
    metro.blip = CALL(CN_BLIP_COORD, fuel_int_f(metro_stops[s].x), fuel_int_f(metro_stops[s].y), fuel_int_f(metro_stops[s].z));
    if (metro.blip) CALL(CN_BLIP_COLOUR, metro.blip, JOB_BLIP_BLUE);  // sin ruta de GPS: las calles no llevan al riel
}

static unsigned metro_shift_now(void)
{
    const uint32_t h = CALL0(MN_CLOCK_HOURS);
    return h < 5 ? 3u : h < 11 ? 0u : h < 17 ? 1u : h < 21 ? 2u : 3u;
}

static uint32_t metro_route_meters(const MetroRoute *r)
{
    const int32_t d = metro_wrap(metro_stop16(r->stops[r->count - 1u]) - metro_stop16(r->stops[0]) + MT_L16);
    return (uint32_t)(d < 0 ? d + MT_L16 : d == 0 ? MT_L16 : d) / 16u;
}

static uint32_t metro_route_base(const MetroRoute *r, unsigned shift)
{
    return (metro_route_meters(r) * 90u / 1000u + r->count * 20u) * metro_shifts[shift].percent / 100u;
}

static int32_t metro_route_total(void)
{
    const int32_t pct = metro_shifts[metro.shift].percent;
    const int32_t t = (int32_t)metro.base_pay + metro.tips * METRO_TIP * pct / 100 - metro.misses * METRO_MISS -
                      metro.rude * METRO_RUDE - metro.rush_off * METRO_RUSH_OFF;
    return t < 0 ? 0 : t;
}

static void metro_spawn(uint32_t time, uint32_t ped)
{
    metro.pending = false;
    const unsigned route = metro.pending_route;
    metro.pending_route = 0;
    metro.cal_tries = 0;
    unsigned s = metro_nearest(ped, NULL);
    if (route) {
        metro.route = (uint8_t)(route - 1u);
        metro.leg = 0;
        metro.phase = MP_DRIVE;
        metro.shift = (uint8_t)metro_shift_now();
        metro.base_pay = metro_route_base(&metro_routes[metro.route], metro.shift);
        metro.tips = metro.misses = metro.rude = metro.rush_off = 0;
        metro.terminal_told = false;
        metro.route_on = true;
        s = metro_routes[metro.route].stops[0];
    }
    const bool ok = metro_place(time, ped, s, route != 0);
    CALL(CN_RELEASE_MODEL, METRO_MODEL);
    if (!ok) {
        metro_route_end();
        job_help("No se pudo sacar el metro.");
        return;
    }
    if (route) {
        metro_route_blip();
        gps_event(GPS_INICIO);
        job_help("Ruta aceptada: abre las puertas con X para que suba la gente.");
    } else {
        metro_say(time, metro_names[metro_stops[s].name]);
    }
}

/* ¿Hay un vagón del metro a menos de METRO_BOARD_M? */
static bool metro_near(uint32_t ped)
{
    uint32_t here[3], handles[METRO_MAX_CARS];
    fuel_position(ped, here);
    const unsigned n = metro_handles(handles);
    for (unsigned i = 0; i < n; ++i) {
        uint32_t at[3];
        fuel_position(handles[i], at);
        int32_t d2 = 0;
        bool far = false;
        for (unsigned k = 0; k < 3; ++k) {
            const int32_t d = (fuel_fixed(here[k]) - fuel_fixed(at[k])) / 16;
            if (d < -30 || d > 30) far = true;
            d2 += d * d;
        }
        // Los vagones miden ~20 m: se mide al centro, así que se da la mitad de largo de margen.
        if (!far && d2 <= (METRO_BOARD_M + 10) * (METRO_BOARD_M + 10)) return true;
    }
    return false;
}

/* ---------------------------------------------------------------- manejarlo */

/* V1.9, «Físicas del juego»: RT sube la meta y LT la baja (por debajo de 0, reversa). Solo se le da al juego la
 * velocidad de crucero: el metro acelera y frena solo hacia ella, con su handling (el del mod de físicas).
 * metro.speed queda con la velocidad real (para el andén, las puertas y la pantalla). */
static void metro_drive_game(int dt, int rt, int lt)
{
    const int rate = 560 * dt / 1000;  // la meta cambia ~20 km/h por segundo a fondo
    int target = metro.target + rt * rate / 255 - lt * rate / 255;
    if (target > METRO_TOP) target = METRO_TOP;
    if (target < -1000) target = -1000;
    if (target > -30 && target < 30 && !rt && !lt) target = 0;
    metro.target = target;
    CALL(MN_TRAIN_CRUISE, metro.train, metro_cm_bits(target));
    int real = fuel_fixed(CALL(CN_SPEED, metro.train)) * 100 / 16;  // dieciseisavos de m/s -> cm/s
    if (real < 30) real = 0;
    metro.speed = target < 0 || (target == 0 && metro.speed < 0) ? -real : real;
}

/* V1.9: cambia de modo sin frenazos: la meta arranca en la velocidad que lleva el metro. */
static void metro_physics_toggle(void)
{
    metro_game_physics = !metro_game_physics;
    metro.target = metro.speed;
    if (!metro_game_physics && metro_alive()) metro_set_speed(metro.speed);
}

static void metro_drive(uint32_t time, int rt, int lt)
{
    int dt = (int)(time - metro.last_time);
    if (dt <= 0 || dt > 100) dt = 16;
    if (metro_game_physics) {
        metro_drive_game(dt, rt, lt);
        return;
    }
    const int push = 350 * dt / 1000, brake = 700 * dt / 1000;  // cm/s por fotograma con el gatillo a fondo
    int speed = metro.speed;
    if (speed >= 0) {
        speed += rt * push / 255;
        if (lt) speed = speed > 0 ? speed - lt * brake / 255 : speed - lt * push / 255;  // quieto: reversa
    } else {
        speed -= lt * push / 255;
        if (rt) speed += rt * brake / 255;
    }
    if (speed > METRO_TOP) speed = METRO_TOP;
    if (speed < -1000) speed = -1000;  // reversa: 36 km/h, como antes
    if (speed > -30 && speed < 30 && !rt && !lt) speed = 0;
    metro_set_speed(speed);
}

/* X tocada en el metro (camello.h). */
static void metro_x_tap(uint32_t time)
{
    if (metro.cal_until) return;
    if (metro.speed) {
        metro_say(time, "Primero frena del todo.");
        return;
    }
    const int8_t step = metro_read_step();
    if (step < 0) {
        metro_say(time, "No se pudo leer el paso del tren.");
        return;
    }
    if (step == 3) {
        metro.closed_by_player = true;
        metro_set_step(4);
        metro_say(time, "Cerrando puertas.");
    } else if (step == 0 || step == 5) {
        metro_set_step(2);
        metro_say(time, "Abriendo puertas.");
    }
}

/* ---------------------------------------------------------------- la ruta */

static void metro_route_finish(uint32_t time, uint32_t ped)
{
    static char line[64];
    unsigned n = 0;
    const int32_t total = metro_route_total();
    job_pay(ped, (uint32_t)total);
    job_append(line, &n, sizeof line, "Ruta terminada: +$");
    job_append_number(line, &n, sizeof line, (unsigned)total);
    metro_route_end();
    metro_say(time, line);
    job_help(line);
}

static void metro_next_leg(uint32_t time, uint32_t ped)
{
    const MetroRoute *r = &metro_routes[metro.route];
    if (++metro.leg >= r->count) {
        metro_route_finish(time, ped);
        return;
    }
    metro.phase = MP_DRIVE;
    metro.terminal_told = false;
    metro_route_blip();
}

static void metro_route_tick(uint32_t time, uint32_t ped)
{
    const MetroRoute *r = &metro_routes[metro.route];
    const unsigned s = r->stops[metro.leg];
    metro.progress16 = metro_progress();
    metro.left16 = metro_wrap(metro_stop16(s) - metro.progress16);
    const bool last = metro.leg + 1u >= r->count;
    const bool in_zone = metro.left16 >= -METRO_ZONE_M * 16 && metro.left16 <= METRO_ZONE_M * 16;
    const int8_t step = metro.step;
    if (metro.phase == MP_DRIVE) {
        if (metro_doors_busy(step)) {
            if (in_zone) {
                metro.phase = MP_DOORS;
                metro.doors_at = time;
                metro.closed_by_player = false;
                gps_event(last ? GPS_TERMINAL : GPS_PARADA);
                metro_say(time, last ? "Terminal: se baja todo el mundo." : "Subiendo y bajando gente…");
            } else if ((int32_t)(time - metro.status_until) >= 0) {
                metro_say(time, "Aquí no hay andén: cierra las puertas (X).");
            }
        } else if (metro.left16 < -METRO_PASS_M * 16) {
            if (last) {
                if (!metro.terminal_told) job_help("Te pasaste la terminal: échale reversa (LT) hasta el andén.");
                metro.terminal_told = true;
            } else {
                ++metro.misses;
                job_help("¡Te pasaste la estación! La gente se quedó esperando. -$40");
                metro_next_leg(time, ped);
            }
        }
        return;
    }
    // MP_DOORS: las puertas abrieron en el andén.
    if (metro.speed && metro_doors_busy(step)) {
        ++metro.rush_off;
        metro_set_step(4);
        job_help("¡Arrancaste con las puertas abiertas! -$30");
        metro_next_leg(time, ped);
        return;
    }
    if (!metro_doors_busy(step)) {
        if (metro.closed_by_player && time - metro.doors_at < METRO_GOOD_MS) {
            ++metro.rude;
            job_help("Le cerraste la puerta en la cara a alguien. -$20");
        } else {
            ++metro.tips;
            job_help("Buen servicio: propina.");
        }
        metro_next_leg(time, ped);
    }
}

/* ---------------------------------------------------------------- menú de rutas (X sostenida en el metro) */

static unsigned metro_menu_rows(void) { return metro.route_on ? 2u : METRO_ROUTES; }

static void metro_menu_open(uint32_t time)
{
    (void)time;
    metro.menu_open = true;
    metro.menu_row = 0;
}

static void metro_menu_input(uint32_t time, uint16_t pressed)
{
    const unsigned rows = metro_menu_rows();
    if (pressed & INPUT_GAMEPAD_B) { metro.menu_open = false; return; }
    if (pressed & INPUT_GAMEPAD_DPAD_UP) metro.menu_row = (uint8_t)(metro.menu_row ? metro.menu_row - 1u : rows - 1u);
    if (pressed & INPUT_GAMEPAD_DPAD_DOWN) metro.menu_row = (uint8_t)((metro.menu_row + 1u) % rows);
    if (!(pressed & INPUT_GAMEPAD_A)) return;
    metro.menu_open = false;
    if (metro.route_on) {
        if (metro.menu_row == 0) {
            metro_route_end();
            job_help("Ruta cancelada. No te pagaron nada.");
        }
        return;
    }
    if (!metro_verified || metro.pending) return;
    metro_request(time, metro.menu_row + 1u);
    job_help("Llevando el metro a la primera estación…");
}

static void metro_draw_menu(uint32_t time)
{
    const unsigned rows = metro_menu_rows();
    const unsigned visible = rows < 6 ? rows : 6;
    const unsigned start = metro.menu_row >= 6 ? metro.menu_row - 5u : 0u;
    job_box(bits(.13f), bits(.120f), bits(.24f), bits(.080f), 0, 0, 0, 255);
    job_box(bits(.13f), bits(.405f), bits(.24f), bits(.490f), 0, 0, 0, 220);
    job_text(bits(.018f), bits(.090f), bits(.53f), JOB_BRAND, 241, 247, 255);
    job_text(bits(.018f), bits(.168f), bits(.36f), metro.route_on ? "Ruta en curso" : "Rutas de metro", 114, 219, 255);
    static const float text_y[] = {.212f, .244f, .276f, .308f, .340f, .372f};
    static const float band_y[] = {.228f, .260f, .292f, .324f, .356f, .388f};
    for (unsigned i = 0; i < visible; ++i) {
        const unsigned r = start + i;
        const char *name = metro.route_on ? (r == 0 ? "Cancelar ruta" : "Seguir trabajando") : metro_routes[r].name;
        if (r == metro.menu_row) {
            job_box(bits(.13f), bits(band_y[i]), bits(.236f), bits(.030f), 12, 24, 59, 255);
            job_text_selected(bits(.018f), bits(text_y[i]), bits(.34f), name, time);
        } else {
            job_text(bits(.018f), bits(text_y[i]), bits(.34f), name, 241, 247, 255);
        }
    }
    char a[64], b[64], c[64];
    unsigned na = 0, nb = 0, nc = 0;
    a[0] = b[0] = c[0] = 0;
    if (metro.route_on) {
        job_append(a, &na, 64, "Si cancelas no te pagan.");
    } else {
        const MetroRoute *r = &metro_routes[metro.menu_row];
        const unsigned shift = metro_shift_now();
        job_append(a, &na, 64, metro_names[metro_stops[r->stops[0]].name]);
        job_append(a, &na, 64, " -> ");
        job_append(a, &na, 64, metro_names[metro_stops[r->stops[r->count - 1u]].name]);
        job_append_number(b, &nb, 64, r->count);
        job_append(b, &nb, 64, " estaciones  ");
        job_append_km(b, &nb, 64, metro_route_meters(r));
        job_append(c, &nc, 64, "Pago: $");
        job_append_number(c, &nc, 64, metro_route_base(r, shift));
        job_append(c, &nc, 64, "  (");
        job_append(c, &nc, 64, metro_shifts[shift].name);
        job_append(c, &nc, 64, ")");
    }
    job_text(bits(.018f), bits(.440f), bits(.30f), a, 241, 247, 255);
    job_text(bits(.018f), bits(.470f), bits(.30f), b, 241, 247, 255);
    job_text(bits(.018f), bits(.505f), bits(.30f), c, 120, 230, 140);
    job_text(bits(.018f), bits(.600f), bits(.28f), metro.route_on ? "A: elegir   B: cerrar" : "Arriba/abajo: elegir   A: aceptar   B: cerrar",
             170, 180, 200);
}

/* ---------------------------------------------------------------- en pantalla */

/* V1.9: con «Físicas del juego» también se ve la meta. */
static void metro_append_goal(char *s, unsigned *n, unsigned size)
{
    if (!metro_game_physics) return;
    job_append(s, n, size, " (meta ");
    job_append_number(s, n, size, (unsigned)((metro.target < 0 ? -metro.target : metro.target) * 36 / 1000));
    job_append(s, n, size, ")");
}

static void metro_draw(uint32_t time)
{
    char a[96], b[96];
    unsigned na = 0, nb = 0;
    a[0] = b[0] = 0;
    const int kmh = (metro.speed < 0 ? -metro.speed : metro.speed) * 36 / 1000;
    if (metro.route_on) {
        const MetroRoute *r = &metro_routes[metro.route];
        job_append(a, &na, sizeof a, r->name);
        job_append(a, &na, sizeof a, "  ");
        job_append_number(a, &na, sizeof a, metro.leg + 1u);
        job_append(a, &na, sizeof a, "/");
        job_append_number(a, &na, sizeof a, r->count);
        job_append(a, &na, sizeof a, "   $");
        job_append_number(a, &na, sizeof a, (unsigned)metro_route_total());
        job_append(a, &na, sizeof a, "   ");
        job_append_number(a, &na, sizeof a, (unsigned)kmh);
        job_append(a, &na, sizeof a, " km/h");
        metro_append_goal(a, &na, sizeof a);
        if (metro.phase == MP_DOORS) {
            job_append(b, &nb, sizeof b, "Puertas abiertas: subiendo y bajando gente");
        } else {
            const int32_t left = metro.left16 / 16;
            job_append(b, &nb, sizeof b, left < -METRO_ZONE_M ? "Te pasaste de " : "Próxima: ");
            job_append(b, &nb, sizeof b, metro_names[metro_stops[r->stops[metro.leg]].name]);
            if (left >= -METRO_ZONE_M && left <= METRO_ZONE_M) {
                job_append(b, &nb, sizeof b, metro.speed ? "  ¡Frena, ya estás en el andén!" : "  En el andén: X abre las puertas");
            } else {
                job_append(b, &nb, sizeof b, " a ");
                job_append_number(b, &nb, sizeof b, (unsigned)(left < 0 ? -left : left));
                job_append(b, &nb, sizeof b, " m");
            }
        }
    } else {
        job_append(a, &na, sizeof a, "Metro: ");
        job_append_number(a, &na, sizeof a, (unsigned)kmh);
        job_append(a, &na, sizeof a, metro.speed < 0 ? " km/h en reversa" : " km/h");
        metro_append_goal(a, &na, sizeof a);
        job_append(a, &na, sizeof a, "   ");
        job_append(a, &na, sizeof a, metro_names[metro_stops[metro.station].name]);
        job_append(a, &na, sizeof a, " a ");
        job_append_number(a, &na, sizeof a, metro.station_m);
        job_append(a, &na, sizeof a, " m");
        job_append(b, &nb, sizeof b, metro_doors_busy(metro.step) ? "Puertas abiertas" :
                                     metro.step == 4 ? "Cerrando puertas" : "Puertas cerradas");
    }
    job_box(bits(.50f), bits(.885f), bits(.62f), bits(.115f), 0, 0, 0, 170);
    job_text(bits(.20f), bits(.832f), bits(.36f), a, 120, 200, 255);
    job_text(bits(.20f), bits(.862f), bits(.32f), b, 240, 240, 240);
    const bool fresh = metro.status && (int32_t)(metro.status_until - time) > 0;
    job_text(bits(.20f), bits(.892f), bits(.30f),
             fresh ? metro.status : METRO_KEYS, 255, 220, 120);
}

/* ---------------------------------------------------------------- cada fotograma */

static bool metro_riding(uint32_t ped, uint32_t car) { return metro.train && ped && car == metro.train; }

static void metro_tick(uint32_t time, uint32_t ped, uint32_t car, uint16_t buttons, int rt, int lt, bool free_play)
{
    if (metro.pending && ped) {
        if (CALL(CN_MODEL_LOADED, METRO_MODEL)) metro_spawn(time, ped);
        else if ((int32_t)(time - metro.load_started) > METRO_LOAD_MS) {
            metro.pending = false;
            metro.pending_route = 0;
            CALL(CN_RELEASE_MODEL, METRO_MODEL);
            job_help("No se pudo cargar el metro.");
        }
    }
    if (metro.train && !CALL(CN_EXISTS, metro.train)) {
        metro.train = 0;
        if (metro.route_on) {
            metro_route_end();
            job_help("El metro desapareció. Ruta perdida.");
        }
    }
    if (metro.route_on && ped && CALL(CN_PED_DEAD, ped, 1)) {
        metro_route_end();
        job_help("Ruta perdida.");
    }
    const bool riding = metro_riding(ped, car);
    if (!riding) {
#ifndef METRO_MENU_ANYWHERE  // en la title update se abre desde el celular
        metro.menu_open = false;
#endif
        // A pie junto al metro: el juego no deja subirse a un tren, así que Y te pone en la cabina.
        const bool y = free_play && (buttons & INPUT_GAMEPAD_Y);
        if (metro.train && ped && !car && free_play && metro_near(ped)) {
            CALL(CN_DISABLE_CONTROL, 0, 23, 1);
            if (y && !metro.y_down) {
                CALL(MN_WARP_INTO, ped, metro.train, UINT32_MAX);
                metro_say(time, "De vuelta en la cabina.");
            } else if ((int32_t)(time - metro.check_at) >= 0) {
                metro.check_at = time + 1000u;
                job_help("Y: subirte a la cabina del metro.");
            }
        }
        metro.y_down = y;
        metro.last_time = time;
        return;
    }
    CALL(CN_DISABLE_CONTROL, 0, TRAIN_EXIT_CONTROL, 1);  // salir del vehículo: lo hace la Y de aquí
    const bool y = free_play && (buttons & INPUT_GAMEPAD_Y);
    if (metro.cal_until) {
        metro_calibrate(time, ped);
    } else if (y && !metro.y_down) {
        metro_leave(ped);
    } else {
        metro_drive(time, free_play ? rt : 0, free_play ? lt : 0);
        if ((int32_t)(time - metro.check_at) >= 0) {
            metro.check_at = time + 250u;
            metro.step = metro_read_step();
            if (metro.route_on) metro_route_tick(time, ped);
            else metro.station = (uint8_t)metro_nearest(metro.train, &metro.station_m);
        }
    }
    if (free_play && !metro.menu_open) metro_draw(time);
    metro.y_down = y;
    metro.last_time = time;
}

static bool metro_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
#define METRO_CHECK(name, address, hash) if (!exact_code(name, hash)) return false;
    METRO_NATIVES(METRO_CHECK)
#undef METRO_CHECK
    return true;
}

static void metro_check_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
    metro_verified = metro_signatures(exact_code);
}
