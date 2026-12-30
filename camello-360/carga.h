/*
 * Camello 360 V1.16: el maquinista del tren de carga.
 *
 * Menú rojo → «Tren de carga»: una lista de rutas por la vía de carga (trains1.dat, la vuelta de ~30 km por todo el
 * mapa). Cada ruta usa un armado de vagones que ya trae el juego (trains.xml: troncos, piedra, contenedores,
 * gasolina o mixto). El tren sale en la estación de origen y te monta en la locomotora; hay que llevarlo hasta la
 * estación de destino, frenar del todo en el patio y esperar a que descarguen. Pago según los km y la carga; la
 * empresa multa por pasarse del límite (la gasolina va más despacio).
 *   - RT acelera, LT frena (quieto: reversa). Sin gatillos sigue a la misma velocidad (pesa: acelera despacio).
 *   - Y: bajarte. A pie junto a la locomotora, Y te devuelve a la cabina.
 *
 * Tanques de gasolina (tankercar): cualquiera cerca de ti, el tuyo o los trenes del juego, revienta con varios tiros,
 * con un golpe fuerte o con una explosión al lado; y si revienta uno, los tanques vecinos revientan en cadena. El tren
 * sigue andando. Apagado durante las misiones.
 *
 * Usa las funciones del metro (metro.h) para sacar, mover y borrar el tren: si esas no coinciden, esto tampoco anda.
 */

#define CARGA_NATIVES(X) \
    X(CG_EXPLODE, 0x82d85cf0, 0x6fe63c33)       /* ADD_EXPLOSION */ \
    X(CG_EXPLOSION_NEAR, 0x82d5ca58, 0x8905d148) /* IS_EXPLOSION_IN_SPHERE */ \
    X(CG_HIT_BY_PED, 0x82d77080, 0x6f8f7c7f)    /* HAS_ENTITY_BEEN_DAMAGED_BY_ANY_PED */ \
    X(CG_HEALTH, 0x82d77520, 0x77717403)        /* GET_ENTITY_HEALTH */ \
    X(CG_CLEAR_HIT, 0x82d780a0, 0xa6b3d874)     /* CLEAR_ENTITY_LAST_DAMAGE_ENTITY */ \
    X(CG_NEARBY_CARS, 0x82dd6228, 0x915915c0)   /* GET_PED_NEARBY_VEHICLES */ \
    X(CG_MISSION, 0x82d66020, 0x429155a2)       /* GET_MISSION_FLAG */

#define CARGA_ADDRESS(name, address, hash) static const uint32_t name = address;
CARGA_NATIVES(CARGA_ADDRESS)
#undef CARGA_ADDRESS

#include "carga_track.h"
#ifndef CTRACK_AT
#define CTRACK_AT(i) ((int32_t)ctrack_at[i])       /* la TU trae una tabla más corta */
#endif

#ifndef CG_NO_ROUTE
#define CG_NO_ROUTE "Sin ruta: menú rojo > Tren de carga"
#define CG_KEYS "RT/LT manejar   Y bajarte"
#endif

/* joaat de los modelos del tren de carga (todos los que salen en los armados). */
static const uint32_t cg_models[] = {
    UINT32_C(0x3d6aaa9b),  // freight (locomotora)
    UINT32_C(0x0afd22a6),  // freightcar (plataforma, la de troncos)
    UINT32_C(0x36dcff98),  // freightcont1
    UINT32_C(0x0e512e79),  // freightcont2
    UINT32_C(0x264d9262),  // freightgrain (piedra)
    UINT32_C(0x22eddc30),  // tankercar (gasolina)
};
enum { CG_MODELS = sizeof cg_models / sizeof *cg_models };
#define CG_TANKER UINT32_C(0x22eddc30)

enum {
    CG_LOAD_MS = 10000, CG_MAX_CARS = 16, CG_TOP = 3611,  // 130 km/h
    CG_BOARD_M = 20,         // a pie, a menos de esto de la locomotora: Y te sube
    CG_ZONE_M = 40,          // el patio: hasta 40 m antes o después del punto de la estación
    CG_PASS_M = 80,          // más allá: te pasaste
    CG_UNLOAD_MS = 10000,    // descargando, quieto
    CG_FAR_M = 600,          // te alejas a pie más que esto: se borra el tren (y la ruta)
    CG_FINE = 50, CG_FINE_EVERY_MS = 15000, CG_OVER_MS = 3000,
    CT_L16 = CTRACK_LENGTH * 16,
    CG_TANKS = 12, CG_SHOTS = 6, CG_DAMAGE = 250,
};

enum CgStation {
    CS_ASERRADERO, CS_PALETO, CS_GRAPESEED, CS_CANTERA, CS_PLANTA, CS_CYPRESS, CS_PUERTO, CS_LAMESA, CS_MIRROR,
    CS_SANDY, CS_COUNT
};
static const char *const cg_station_names[CS_COUNT] = {
    "Aserradero de Paleto", "Paleto Bay", "Campos de Grapeseed", "Cantera Davis Quartz", "Planta eléctrica",
    "Cypress Flats", "Terminal del puerto", "Patio de La Mesa", "Mirror Park", "Sandy Shores",
};

enum CgCargo { CC_TRONCOS, CC_PIEDRA, CC_CONTENEDORES, CC_MIXTA, CC_GASOLINA };
static const struct { const char *name; uint8_t percent, limit_kmh; } cg_cargo[] = {
    {"troncos", 100, 80}, {"piedra", 110, 80}, {"contenedores", 120, 80}, {"mixta", 115, 70}, {"gasolina", 150, 60},
};

/* Las rutas siempre van en el orden de la vía. config: el número del armado en trains.xml (0-23). */
typedef struct { const char *name; uint8_t from, to, config, cargo; } CgRoute;
static const CgRoute cg_routes[] = {
    {"Troncos al puerto", CS_ASERRADERO, CS_PUERTO, 22, CC_TRONCOS},          // 12 de troncos
    {"Piedra de la cantera", CS_CANTERA, CS_CYPRESS, 12, CC_PIEDRA},         // piedra con un vagón de troncos
    {"Contenedores a Sandy", CS_PUERTO, CS_SANDY, 11, CC_CONTENEDORES},      // contenedores con uno de troncos
    {"Gasolina a Mirror Park", CS_CYPRESS, CS_MIRROR, 19, CC_GASOLINA},      // dos tanques
    {"Gasolina y troncos a Sandy", CS_LAMESA, CS_SANDY, 16, CC_GASOLINA},    // troncos y 5 tanques
    {"Mixto a Paleto Bay", CS_SANDY, CS_PALETO, 23, CC_MIXTA},               // troncos y contenedores
    {"Mixto a la cantera", CS_PALETO, CS_CANTERA, 6, CC_MIXTA},              // contenedores, troncos, un tanque
    {"Mixto al puerto", CS_PLANTA, CS_PUERTO, 2, CC_MIXTA},                  // de todo un poco
    {"Troncos y gasolina a la planta", CS_GRAPESEED, CS_PLANTA, 13, CC_GASOLINA},
};
enum { CG_ROUTES = sizeof cg_routes / sizeof *cg_routes };

static struct {
    uint32_t train, load_started, last_time, check_at, status_until, blip, unload_at, over_since, fine_at, seed;
    int speed;  // cm/s; negativa = reversa
    bool pending, y_down, route_on, menu_open, unloading, told_pass, tracked, mission;
    uint8_t route, menu_row, pending_route, fines, cal_tries;  // pending_route: ruta + 1
    const char *status;
    int32_t left16;  // lo que falta al destino (dieciseisavos de metro); negativo: te pasaste
    uint16_t track_i;
    uint32_t cal_until;
    int32_t cal_from;
    uint32_t scan_at, tank_at;
} cg;

/* Los tanques de gasolina que se están vigilando (cerca de ti). */
static struct {
    uint32_t car, fuse_at;
    int32_t health;
    uint8_t shots;
    bool done, ours;
} cg_tanks[CG_TANKS];

static bool cg_verified;
static uint32_t cg_dir_param = 1;  // el 5.º dato de CREATE_MISSION_TRAIN que hace avanzar en el orden de la vía

static void cg_reset(void)
{
    for (unsigned i = 0; i < sizeof cg; ++i) ((unsigned char *)&cg)[i] = 0;
    for (unsigned i = 0; i < sizeof cg_tanks; ++i) ((unsigned char *)cg_tanks)[i] = 0;
}

static uint32_t cg_rand(uint32_t span)
{
    cg.seed = cg.seed * 1103515245u + 12345u;
    return span ? (cg.seed >> 8) % span : 0;
}

static bool cg_alive(void) { return cg.train && CALL(CN_EXISTS, cg.train); }

static void cg_say(uint32_t time, const char *text)
{
    cg.status = text;
    cg.status_until = time + 5000u;
}

static int cg_kmh(int cm) { return (cm < 0 ? -cm : cm) * 36 / 1000; }

/* ---------------------------------------------------------------- dónde va en la vía (como metro_locate) */

static int32_t cg_wrap(int32_t d)
{
    d %= CT_L16;
    if (d > CT_L16 / 2) d -= CT_L16;
    if (d <= -CT_L16 / 2) d += CT_L16;
    return d;
}

static int32_t cg_locate(int32_t x16, int32_t y16)
{
    unsigned best = cg.track_i;
    int32_t best_d = INT32_MAX;
    const int span = cg.tracked ? 6 : CTRACK_POINTS / 2;
    for (int k = -span; k <= span; ++k) {
        const unsigned i = (unsigned)(((int)cg.track_i + k + CTRACK_POINTS) % CTRACK_POINTS);
        const int32_t dx = x16 / 16 - ctrack_xy[i][0], dy = y16 / 16 - ctrack_xy[i][1];
        if (dx < -3000 || dx > 3000 || dy < -3000 || dy > 3000) continue;
        const int32_t d = dx * dx + dy * dy;
        if (d < best_d) { best_d = d; best = i; }
    }
    cg.track_i = (uint16_t)best;
    cg.tracked = true;
    for (int back = 0; back < 2; ++back) {
        const unsigned a = back ? (best + CTRACK_POINTS - 1u) % CTRACK_POINTS : best;
        const unsigned b = (a + 1u) % CTRACK_POINTS;
        const int32_t len = b ? CTRACK_AT(b) - CTRACK_AT(a) : CTRACK_LENGTH - CTRACK_AT(a);
        if (len <= 0) continue;
        const int32_t sx = ctrack_xy[b][0] - ctrack_xy[a][0], sy = ctrack_xy[b][1] - ctrack_xy[a][1];
        const int32_t px = x16 - ctrack_xy[a][0] * 16, py = y16 - ctrack_xy[a][1] * 16;
        int32_t t16 = (px * sx + py * sy) / len;
        if (t16 < 0 && !back) continue;
        if (t16 < 0) t16 = 0;
        if (t16 > len * 16) t16 = len * 16;
        int32_t v = (CTRACK_AT(a) * 16 + t16) % CT_L16;
        return v < 0 ? v + CT_L16 : v;
    }
    return CTRACK_AT(best) * 16;
}

static int32_t cg_progress(void)
{
    uint32_t at[3];
    fuel_position(cg.train, at);
    return cg_locate(fuel_fixed(at[0]), fuel_fixed(at[1]));
}

static uint32_t cg_route_meters(const CgRoute *r)
{
    int32_t d = (int32_t)ctrack_stops[r->to].at - (int32_t)ctrack_stops[r->from].at;
    if (d <= 0) d += CTRACK_LENGTH;
    return (uint32_t)d;
}

static uint32_t cg_route_base(const CgRoute *r)
{
    return cg_route_meters(r) * 120u / 1000u * cg_cargo[r->cargo].percent / 100u + 150u;
}

static int32_t cg_route_total(void)
{
    const int32_t t = (int32_t)cg_route_base(&cg_routes[cg.route]) - cg.fines * CG_FINE;
    return t < 0 ? 0 : t;
}

/* ---------------------------------------------------------------- sacarlo, bajarse, borrarlo */

static void cg_set_speed(int speed)
{
    cg.speed = speed;
    CALL(MN_TRAIN_SPEED, cg.train, metro_cm_bits(speed));
    CALL(MN_TRAIN_CRUISE, cg.train, metro_cm_bits(speed));
}

static void cg_leave(uint32_t ped)
{
    uint32_t at[4] = {0};
    TRAIN_SIDE(cg.train, at);
    CALL(MN_SET_COORDS, ped, at[0], at[1], at[2], 0, 0, 0, 1);
    cg_set_speed(0);
}

static void cg_blip_clear(void)
{
    if (cg.blip && CALL(CN_BLIP_EXISTS, cg.blip)) CALL(CN_BLIP_REMOVE, (uintptr_t)&cg.blip);
    cg.blip = 0;
}

static void cg_route_end(void)
{
    cg_blip_clear();
    cg.route_on = false;
    cg.unloading = false;
}

static void cg_delete(uint32_t ped)
{
    if (cg_alive()) {
        if (ped && CALL(CN_VEHICLE_IN, ped, 0) == cg.train) cg_leave(ped);
        uint32_t train = cg.train;
        CALL(MN_DELETE_TRAIN, (uintptr_t)&train);
    }
    cg.train = 0;
    cg.speed = 0;
    cg.cal_until = 0;
    for (unsigned i = 0; i < CG_TANKS; ++i) cg_tanks[i].ours = false;
}

static void cg_models_request(void)
{
    for (unsigned i = 0; i < CG_MODELS; ++i) CALL(CN_REQUEST_MODEL, cg_models[i]);
}

static void cg_models_release(void)
{
    for (unsigned i = 0; i < CG_MODELS; ++i) CALL(CN_RELEASE_MODEL, cg_models[i]);
}

static bool cg_models_loaded(void)
{
    for (unsigned i = 0; i < CG_MODELS; ++i)
        if (!CALL(CN_MODEL_LOADED, cg_models[i])) return false;
    return true;
}

/* Saca el tren de la ruta en su estación de origen, te monta y revisa hacia dónde quedó mirando. */
static bool cg_place(uint32_t time, uint32_t ped)
{
    cg_delete(ped);
    const CgRoute *r = &cg_routes[cg.route];
    const unsigned s = r->from;
    const uint32_t train = CALL(MN_NEW_TRAIN, r->config, fuel_int_f(ctrack_stops[s].x), fuel_int_f(ctrack_stops[s].y),
                                fuel_int_f(ctrack_stops[s].z), cg_dir_param);
    if (!train || !CALL(CN_EXISTS, train)) return false;
    cg.train = train;
    cg_set_speed(0);
    CALL(MN_WARP_INTO, ped, train, UINT32_MAX);
    cg.track_i = ctrack_stops[s].point;
    cg.tracked = true;
    // Se mueve solito un poquito: si avanzó al revés del orden de la vía, se saca otra vez con el otro sentido.
    cg.cal_from = cg_progress();
    cg.cal_until = time + 900u;
    cg_set_speed(150);
    cg_say(time, "Acomodando el tren…");
    return true;
}

static void cg_route_blip(void)
{
    cg_blip_clear();
    const unsigned s = cg_routes[cg.route].to;
    cg.blip = CALL(CN_BLIP_COORD, fuel_int_f(ctrack_stops[s].x), fuel_int_f(ctrack_stops[s].y), fuel_int_f(ctrack_stops[s].z));
    if (cg.blip) CALL(CN_BLIP_COLOUR, cg.blip, JOB_BLIP_BLUE);
}

static void cg_calibrate(uint32_t time, uint32_t ped)
{
    if ((int32_t)(time - cg.cal_until) < 0) {
        cg_set_speed(150);
        return;
    }
    cg.cal_until = 0;
    cg_set_speed(0);
    const int32_t moved = cg_wrap(cg_progress() - cg.cal_from);
    if (moved < -4 && cg.cal_tries < 2) {
        ++cg.cal_tries;
        cg_dir_param ^= 1u;
        cg_models_request();  // siguen cargados: se acaban de usar
        if (!cg_place(time, ped)) {
            cg_route_end();
            cg_say(time, "No se pudo voltear el tren.");
        }
        cg_models_release();
        return;
    }
    cg_say(time, "Listo: arranca con RT.");
}

static void cg_spawn(uint32_t time, uint32_t ped)
{
    cg.pending = false;
    const unsigned route = cg.pending_route;
    cg.pending_route = 0;
    cg.cal_tries = 0;
    metro_route_end();
    metro_delete(ped);  // un tren tuyo a la vez
    cg.route = (uint8_t)(route - 1u);
    cg.fines = 0;
    cg.unloading = cg.told_pass = false;
    cg.over_since = 0;
    cg.route_on = true;
    const bool ok = cg_place(time, ped);
    cg_models_release();
    if (!ok) {
        cg_route_end();
        job_help("No se pudo sacar el tren de carga.");
        return;
    }
    cg_route_blip();
    gps_event(GPS_INICIO);
    job_help("Ruta aceptada: lleva la carga hasta la estación del mapa y frena del todo en el patio.");
}

/* ---------------------------------------------------------------- manejarlo */

static void cg_drive(uint32_t time, int rt, int lt)
{
    int dt = (int)(time - cg.last_time);
    if (dt <= 0 || dt > 100) dt = 16;
    const int push = 180 * dt / 1000, brake = 450 * dt / 1000;  // pesa más que el metro
    int speed = cg.speed;
    if (speed >= 0) {
        speed += rt * push / 255;
        if (lt) speed = speed > 0 ? speed - lt * brake / 255 : speed - lt * push / 255;
    } else {
        speed -= lt * push / 255;
        if (rt) speed += rt * brake / 255;
    }
    if (speed > CG_TOP) speed = CG_TOP;
    if (speed < -800) speed = -800;
    if (speed > -30 && speed < 30 && !rt && !lt) speed = 0;
    cg_set_speed(speed);
}

/* ---------------------------------------------------------------- la ruta */

static void cg_route_finish(uint32_t time, uint32_t ped)
{
    static char line[64];
    unsigned n = 0;
    const int32_t total = cg_route_total();
    job_pay(ped, (uint32_t)total);
    job_append(line, &n, sizeof line, "Carga entregada: +$");
    job_append_number(line, &n, sizeof line, (unsigned)total);
    cg_route_end();
    gps_event(GPS_DESTINO);
    cg_say(time, line);
    job_help(line);
}

static void cg_route_tick(uint32_t time, uint32_t ped)
{
    const CgRoute *r = &cg_routes[cg.route];
    cg.left16 = cg_wrap((int32_t)ctrack_stops[r->to].at * 16 - cg_progress());
    const bool in_zone = cg.left16 >= -CG_ZONE_M * 16 && cg.left16 <= CG_ZONE_M * 16;
    // El límite de la empresa.
    const int limit = cg_cargo[r->cargo].limit_kmh;
    if (cg_kmh(cg.speed) > limit + 10) {
        if (!cg.over_since) cg.over_since = time ? time : 1;
        if (time - cg.over_since >= CG_OVER_MS && (int32_t)(time - cg.fine_at) >= 0) {
            static char line[64];
            unsigned n = 0;
            ++cg.fines;
            cg.fine_at = time + CG_FINE_EVERY_MS;
            job_append(line, &n, sizeof line, "La empresa te multó: máximo ");
            job_append_number(line, &n, sizeof line, (unsigned)limit);
            job_append(line, &n, sizeof line, " km/h. -$50");
            job_help(line);
        }
    } else {
        cg.over_since = 0;
    }
    if (cg.unloading) {
        if (cg.speed) {
            cg.unloading = false;
            cg_say(time, "¡Quieto mientras descargan!");
        } else if (time - cg.unload_at >= CG_UNLOAD_MS) {
            cg_route_finish(time, ped);
        }
        return;
    }
    if (in_zone && !cg.speed) {
        cg.unloading = true;
        cg.unload_at = time;
        gps_event(GPS_TERMINAL);
        cg_say(time, "Descargando…");
        return;
    }
    if (cg.left16 < -CG_PASS_M * 16 && !cg.told_pass) {
        cg.told_pass = true;
        job_help("Te pasaste del patio: échale reversa (LT) hasta la estación.");
    }
    if (cg.left16 >= -CG_ZONE_M * 16) cg.told_pass = false;
}

/* ---------------------------------------------------------------- menú (desde el menú rojo) */

static unsigned cg_menu_rows(void) { return cg.route_on ? 2u : CG_ROUTES + (cg_alive() ? 1u : 0u); }

static void cg_menu_open(void)
{
    if (!cg_verified) {
        job_help("El tren de carga no está disponible en esta versión del juego.");
        return;
    }
    cg.menu_open = true;
    cg.menu_row = 0;
}

static void cg_menu_input(uint32_t time, uint16_t pressed, uint32_t ped)
{
    const unsigned rows = cg_menu_rows();
    if (pressed & INPUT_GAMEPAD_B) { cg.menu_open = false; return; }
    if (pressed & INPUT_GAMEPAD_DPAD_UP) cg.menu_row = (uint8_t)(cg.menu_row ? cg.menu_row - 1u : rows - 1u);
    if (pressed & INPUT_GAMEPAD_DPAD_DOWN) cg.menu_row = (uint8_t)((cg.menu_row + 1u) % rows);
    if (!(pressed & INPUT_GAMEPAD_A)) return;
    cg.menu_open = false;
    if (cg.route_on) {
        if (cg.menu_row == 0) {
            cg_route_end();
            job_help("Ruta cancelada. No te pagaron nada.");
        }
        return;
    }
    if (cg.menu_row >= CG_ROUTES) {
        cg_delete(ped);
        job_help("Tren de carga borrado.");
        return;
    }
    if (cg.pending) return;
    cg_models_request();
    cg.pending = true;
    cg.pending_route = (uint8_t)(cg.menu_row + 1u);
    cg.load_started = time;
    job_help("Armando el tren en la estación de origen…");
}

static const char *cg_row_name(unsigned r)
{
    if (cg.route_on) return r == 0 ? "Cancelar ruta" : "Seguir trabajando";
    return r < CG_ROUTES ? cg_routes[r].name : "Borrar el tren";
}

static void cg_draw_menu(uint32_t time)
{
    const unsigned rows = cg_menu_rows();
    const unsigned visible = rows < 6 ? rows : 6;
    const unsigned start = cg.menu_row >= 6 ? cg.menu_row - 5u : 0u;
    job_box(bits(.13f), bits(.120f), bits(.24f), bits(.080f), 0, 0, 0, 255);
    job_box(bits(.13f), bits(.405f), bits(.24f), bits(.490f), 0, 0, 0, 220);
    job_text(bits(.018f), bits(.090f), bits(.53f), JOB_BRAND, 241, 247, 255);
    job_text(bits(.018f), bits(.168f), bits(.36f), cg.route_on ? "Ruta en curso" : "Tren de carga", 255, 190, 90);
    static const float text_y[] = {.212f, .244f, .276f, .308f, .340f, .372f};
    static const float band_y[] = {.228f, .260f, .292f, .324f, .356f, .388f};
    for (unsigned i = 0; i < visible; ++i) {
        const unsigned r = start + i;
        if (r == cg.menu_row) {
            job_box(bits(.13f), bits(band_y[i]), bits(.236f), bits(.030f), 59, 34, 8, 255);
            job_text_selected(bits(.018f), bits(text_y[i]), bits(.34f), cg_row_name(r), time);
        } else {
            job_text(bits(.018f), bits(text_y[i]), bits(.34f), cg_row_name(r), 241, 247, 255);
        }
    }
    char a[64], b[64], c[64];
    unsigned na = 0, nb = 0, nc = 0;
    a[0] = b[0] = c[0] = 0;
    if (cg.route_on) {
        job_append(a, &na, 64, "Si cancelas no te pagan.");
    } else if (cg.menu_row >= CG_ROUTES) {
        job_append(a, &na, 64, "Quita el tren de la vía.");
    } else {
        const CgRoute *r = &cg_routes[cg.menu_row];
        job_append(a, &na, 64, cg_station_names[r->from]);
        job_append(a, &na, 64, " - ");
        job_append(a, &na, 64, cg_station_names[r->to]);
        job_append(b, &nb, 64, "Carga ");
        job_append(b, &nb, 64, cg_cargo[r->cargo].name);
        job_append(b, &nb, 64, "  ");
        job_append_km(b, &nb, 64, cg_route_meters(r));
        job_append(b, &nb, 64, "  máx. ");
        job_append_number(b, &nb, 64, cg_cargo[r->cargo].limit_kmh);
        job_append(b, &nb, 64, " km/h");
        job_append(c, &nc, 64, "Pago: $");
        job_append_number(c, &nc, 64, cg_route_base(r));
    }
    job_text(bits(.018f), bits(.440f), bits(.30f), a, 241, 247, 255);
    job_text(bits(.018f), bits(.470f), bits(.30f), b, 241, 247, 255);
    job_text(bits(.018f), bits(.505f), bits(.30f), c, 120, 230, 140);
    job_text(bits(.018f), bits(.600f), bits(.28f), cg.route_on ? "A: elegir   B: cerrar" : "Arriba/abajo: elegir   A: aceptar   B: cerrar",
             170, 180, 200);
}

/* ---------------------------------------------------------------- en pantalla */

static void cg_draw(uint32_t time)
{
    char a[96], b[96];
    unsigned na = 0, nb = 0;
    a[0] = b[0] = 0;
    if (cg.route_on) {
        const CgRoute *r = &cg_routes[cg.route];
        job_append(a, &na, sizeof a, r->name);
        job_append(a, &na, sizeof a, "   $");
        job_append_number(a, &na, sizeof a, (unsigned)cg_route_total());
        job_append(a, &na, sizeof a, "   ");
        job_append_number(a, &na, sizeof a, (unsigned)cg_kmh(cg.speed));
        job_append(a, &na, sizeof a, " km/h (máx. ");
        job_append_number(a, &na, sizeof a, cg_cargo[r->cargo].limit_kmh);
        job_append(a, &na, sizeof a, ")");
        const int32_t left = cg.left16 / 16;
        if (cg.unloading) {
            const uint32_t gone = time - cg.unload_at;
            job_append(b, &nb, sizeof b, "Descargando: quieto ");
            job_append_number(b, &nb, sizeof b, (unsigned)((CG_UNLOAD_MS - (gone < CG_UNLOAD_MS ? gone : CG_UNLOAD_MS)) / 1000u + 1u));
            job_append(b, &nb, sizeof b, " s");
        } else {
            job_append(b, &nb, sizeof b, left < -CG_ZONE_M ? "Te pasaste de " : "Destino: ");
            job_append(b, &nb, sizeof b, cg_station_names[r->to]);
            if (left >= -CG_ZONE_M && left <= CG_ZONE_M) {
                job_append(b, &nb, sizeof b, "  ¡En el patio: frena del todo!");
            } else {
                const uint32_t far = (uint32_t)(left < 0 ? -left : left);
                job_append(b, &nb, sizeof b, " a ");
#ifdef CG_METERS  // cerca, en metros: con «0,0 km» no se sabe dónde frenar
                if (far < 1000u) {
                    job_append_number(b, &nb, sizeof b, far);
                    job_append(b, &nb, sizeof b, " m");
                } else
#endif
                    job_append_km(b, &nb, sizeof b, far);
            }
        }
    } else {
        job_append(a, &na, sizeof a, "Tren de carga: ");
        job_append_number(a, &na, sizeof a, (unsigned)cg_kmh(cg.speed));
        job_append(a, &na, sizeof a, cg.speed < 0 ? " km/h en reversa" : " km/h");
        job_append(b, &nb, sizeof b, CG_NO_ROUTE);
    }
    job_box(bits(.50f), bits(.885f), bits(.62f), bits(.115f), 0, 0, 0, 170);
    job_text(bits(.20f), bits(.832f), bits(.36f), a, 255, 190, 90);
    job_text(bits(.20f), bits(.862f), bits(.32f), b, 240, 240, 240);
    const bool fresh = cg.status && (int32_t)(cg.status_until - time) > 0;
    job_text(bits(.20f), bits(.892f), bits(.30f), fresh ? cg.status : CG_KEYS, 255, 220, 120);
}

/* ---------------------------------------------------------------- los tanques de gasolina */

static void cg_tank_add(uint32_t car, bool ours)
{
    int free_slot = -1;
    for (unsigned i = 0; i < CG_TANKS; ++i) {
        if (cg_tanks[i].car == car) {
            cg_tanks[i].ours = cg_tanks[i].ours || ours;
            return;
        }
        if (!cg_tanks[i].car && free_slot < 0) free_slot = (int)i;
    }
    if (free_slot < 0) return;
    cg_tanks[free_slot].car = car;
    cg_tanks[free_slot].health = (int32_t)CALL(CG_HEALTH, car);
    cg_tanks[free_slot].shots = 0;
    cg_tanks[free_slot].fuse_at = 0;
    cg_tanks[free_slot].done = false;
    cg_tanks[free_slot].ours = ours;
    CALL(CG_CLEAR_HIT, car);
}

static int32_t cg_meters_between(const uint32_t a[3], const uint32_t b[3])
{
    int32_t d2 = 0;
    for (unsigned k = 0; k < 3; ++k) {
        const int32_t d = (fuel_fixed(a[k]) - fuel_fixed(b[k])) / 16;
        if (d < -2000 || d > 2000) return 2000;
        d2 += d * d;
    }
    return (int32_t)job_isqrt((uint32_t)d2);
}

static void cg_tank_scan(uint32_t ped)
{
    uint32_t here[3];
    fuel_position(ped, here);
    for (unsigned i = 0; i < CG_TANKS; ++i) {
        const uint32_t c = cg_tanks[i].car;
        if (!c) continue;
        uint32_t at[3];
        if (!CALL(CN_EXISTS, c)) { cg_tanks[i].car = 0; continue; }
        fuel_position(c, at);
        if (cg_meters_between(here, at) > 300) cg_tanks[i].car = 0;
    }
    uint32_t list[1 + 16];
    list[0] = 16;
    unsigned n = CALL(CG_NEARBY_CARS, ped, (uintptr_t)list);
    if (n > 16) n = 16;
    for (unsigned i = 0; i < n; ++i) {
        const uint32_t c = list[1 + i];
        if (c && CALL(CN_EXISTS, c) && CALL(CN_MODEL, c) == CG_TANKER) cg_tank_add(c, false);
    }
    if (cg_alive()) {
        for (unsigned i = 1; i < CG_MAX_CARS; ++i) {
            const uint32_t c = CALL(MN_CARRIAGE, cg.train, i);
            if (c && CALL(CN_EXISTS, c) && CALL(CN_MODEL, c) == CG_TANKER) cg_tank_add(c, true);
        }
    }
}

static void cg_tank_boom(uint32_t time, unsigned t, uint32_t ped)
{
    uint32_t at[3];
    const uint32_t c = cg_tanks[t].car;
    cg_tanks[t].done = true;
    cg_tanks[t].fuse_at = 0;
    fuel_position(c, at);
    const uint32_t top = fuel_int_f(fuel_fixed(at[2]) / 16 + 1);
    CALL(CG_EXPLODE, at[0], at[1], top, 26, bits(1.0f), 1, 0, bits(1.0f));  // la del tren
    CALL(CG_EXPLODE, at[0], at[1], at[2], 9, bits(1.0f), 1, 0, bits(0.5f));  // la de surtidor: deja fuego
    // En cadena: los tanques de al lado revientan uno tras otro.
    for (unsigned i = 0; i < CG_TANKS; ++i) {
        if (i == t || !cg_tanks[i].car || cg_tanks[i].done || cg_tanks[i].fuse_at) continue;
        uint32_t other[3];
        fuel_position(cg_tanks[i].car, other);
        if (cg_meters_between(at, other) <= 26) cg_tanks[i].fuse_at = time + 900u + cg_rand(1400);
    }
    if (cg_tanks[t].ours && cg.route_on) {
        cg_route_end();
        job_help("¡Se voló la carga! Ruta perdida.");
    }
    (void)ped;
}

static void cg_tank_tick(uint32_t time, uint32_t ped, bool allowed)
{
    if (!allowed || CALL0(CG_MISSION)) {
        // En misión no se toca nada: se olvida la lista (al volver se arma de nuevo).
        for (unsigned i = 0; i < CG_TANKS; ++i) cg_tanks[i].car = 0;
        return;
    }
    if ((int32_t)(time - cg.scan_at) >= 0) {
        cg.scan_at = time + 500u;
        cg_tank_scan(ped);
    }
    if ((int32_t)(time - cg.tank_at) < 0) return;
    cg.tank_at = time + 100u;
    for (unsigned i = 0; i < CG_TANKS; ++i) {
        const uint32_t c = cg_tanks[i].car;
        if (!c || cg_tanks[i].done) continue;
        if (!CALL(CN_EXISTS, c)) { cg_tanks[i].car = 0; continue; }
        if (cg_tanks[i].fuse_at) {
            if ((int32_t)(time - cg_tanks[i].fuse_at) >= 0) cg_tank_boom(time, i, ped);
            continue;
        }
        if (CALL(CG_HIT_BY_PED, c)) {
            ++cg_tanks[i].shots;
            CALL(CG_CLEAR_HIT, c);
        }
        const int32_t health = (int32_t)CALL(CG_HEALTH, c);
        uint32_t at[3];
        fuel_position(c, at);
        if (CALL(CG_EXPLOSION_NEAR, UINT32_MAX, at[0], at[1], at[2], bits(8.0f))) {
            cg_tanks[i].fuse_at = time + 500u + cg_rand(800);
        } else if (cg_tanks[i].shots >= CG_SHOTS || cg_tanks[i].health - health >= CG_DAMAGE) {
            cg_tanks[i].fuse_at = time + 1500u;
            uint32_t here[3];
            fuel_position(ped, here);
            if (cg_meters_between(here, at) < 80) job_help("¡El tanque de gasolina se está regando! ¡Aléjate!");
        }
    }
}

/* ---------------------------------------------------------------- cada fotograma */

static bool cg_riding(uint32_t ped, uint32_t car) { return cg.train && ped && car == cg.train; }

static void cg_tick(uint32_t time, uint32_t ped, uint32_t car, uint16_t buttons, int rt, int lt, bool free_play, bool lsz)
{
    cg_tank_tick(time, ped, ped && cg_verified && !lsz);
    if (cg.pending && ped) {
        if (cg_models_loaded()) {
            cg_spawn(time, ped);
            cg.last_time = time;
            return;  // en este fotograma todavía no se sabe que ya estás en la locomotora
        } else if ((int32_t)(time - cg.load_started) > CG_LOAD_MS) {
            cg.pending = false;
            cg.pending_route = 0;
            cg_models_release();
            job_help("No se pudo cargar el tren de carga.");
        }
    }
    if (cg.train && !CALL(CN_EXISTS, cg.train)) {
        cg.train = 0;
        if (cg.route_on) {
            cg_route_end();
            job_help("El tren desapareció. Ruta perdida.");
        }
    }
    if (cg.route_on && ped && CALL(CN_PED_DEAD, ped, 1)) {
        cg_route_end();
        job_help("Ruta perdida.");
    }
    const bool riding = cg_riding(ped, car);
    if (!riding) {
        const bool y = free_play && (buttons & INPUT_GAMEPAD_Y);
        if (cg.train && ped && !car && free_play) {
            uint32_t here[3], at[3];
            fuel_position(ped, here);
            fuel_position(cg.train, at);
            const int32_t m = cg_meters_between(here, at);
            if (m > CG_FAR_M) {
                if (cg.route_on) job_help("Dejaste el tren de carga botado. Ruta perdida.");
                cg_route_end();
                cg_delete(ped);
            } else if (m <= CG_BOARD_M) {
                CALL(CN_DISABLE_CONTROL, 0, 23, 1);
                if (y && !cg.y_down) {
                    CALL(MN_WARP_INTO, ped, cg.train, UINT32_MAX);
                    cg_say(time, "De vuelta en la locomotora.");
                } else if ((int32_t)(time - cg.check_at) >= 0) {
                    cg.check_at = time + 1000u;
                    job_help("Y: subirte a la locomotora.");
                }
            }
        }
        cg.y_down = y;
        cg.last_time = time;
        return;
    }
    CALL(CN_DISABLE_CONTROL, 0, TRAIN_EXIT_CONTROL, 1);  // salir del vehículo: lo hace la Y de aquí
    const bool y = free_play && (buttons & INPUT_GAMEPAD_Y);
    if (cg.cal_until) {
        cg_calibrate(time, ped);
    } else if (y && !cg.y_down) {
        cg_leave(ped);
    } else {
        cg_drive(time, free_play ? rt : 0, free_play ? lt : 0);
        if ((int32_t)(time - cg.check_at) >= 0) {
            cg.check_at = time + 250u;
            if (cg.route_on) cg_route_tick(time, ped);
        }
    }
    if (free_play && !cg.menu_open) cg_draw(time);
    cg.y_down = y;
    cg.last_time = time;
}

static bool cg_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
#define CARGA_CHECK(name, address, hash) if (!exact_code(name, hash)) return false;
    CARGA_NATIVES(CARGA_CHECK)
#undef CARGA_CHECK
    return true;
}

static void cg_check_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
    cg_verified = cg_signatures(exact_code) && metro_verified;  // metro_check_signatures va antes
}
