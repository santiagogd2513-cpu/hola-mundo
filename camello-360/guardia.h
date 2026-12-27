/*
 * Camello 360 V1.14: trabajo de guardia de seguridad (prueba).
 *
 * A pie en la entrada del Maze Bank (Pillbox Hill) o del Pacific Standard (Vinewood), cruceta izquierda sostenida
 * 1 s empieza el turno: ese punto queda como tu puesto y te dan la macana. Cada 1 a 2,5 minutos pasa algo:
 *   - alguien se quiere robar un carro del parqueadero: llega caminando, se sube y arranca. Si llegas antes de que
 *     arranque, se rinde. Si arranca, toca perseguirlo (sacarlo del carro o pararlo como sea);
 *   - viene alguien armado hacia la entrada: acércate y detenlo. Unos se rinden y otros sacan el piu piu;
 *   - un ladrón sale corriendo con algo: alcánzalo o túmbalo.
 * El sospechoso sale en rojo en el mapa. Te pagan $6 por minuto de turno (al final) y bonos al momento:
 * $150 si se rinde o lo atrapas, $75 si queda fuera de combate. Si se escapa o se cuela, no hay bono.
 * Cruceta izquierda sostenida otra vez, o alejarte del puesto (150 m sin nada pasando), acaba el turno.
 * Sin coma flotante en tiempo de ejecución, como el resto.
 */

#define GUA_NATIVES(X) \
    X(GN_HANDS_UP, 0x82de5e98, 0x10f384fc)       /* TASK_HANDS_UP */ \
    X(GN_FLEE, 0x82de6060, 0x5cb7ed98)           /* TASK_SMART_FLEE_PED */ \
    X(GN_COMBAT, 0x82de6a58, 0x6a3ac93a)         /* TASK_COMBAT_PED */ \
    X(GN_GIVE_WEAPON, 0x82dfc6e0, 0x72a4f795)    /* GIVE_WEAPON_TO_PED */ \
    X(GN_USE_WEAPON, 0x82e02ea0, 0x06ad4a75)     /* SET_CURRENT_PED_WEAPON */ \
    X(GN_WANDER, 0x82db8138, 0x10c44e95)         /* TASK_WANDER_STANDARD */ \
    X(GN_WALK_TO, 0x82de60f8, 0x26f45a81)        /* TASK_FOLLOW_NAV_MESH_TO_COORD */ \
    X(GN_DRIVE_WANDER, 0x82de5fb8, 0xe6712408)   /* TASK_VEHICLE_DRIVE_WANDER */ \
    X(GN_ENTER, 0x82de5ee8, 0x89019400)          /* TASK_ENTER_VEHICLE */ \
    X(GN_COMBAT_ATTR, 0x82dd5898, 0xafbd01dc)    /* SET_PED_COMBAT_ATTRIBUTES */ \
    X(GN_SAFE_COORD, 0x82dad808, 0xcec79f96)     /* GET_SAFE_COORD_FOR_PED */ \
    X(GN_IS_RAGDOLL, 0x82dd41e0, 0x61692fa9)     /* IS_PED_RAGDOLL */ \
    X(GN_DOORS_LOCKED, 0x82df4178, 0x0a46ee5e)   /* SET_VEHICLE_DOORS_LOCKED */

#define GUA_ADDRESS(name, address, hash) static const uint32_t name = address;
GUA_NATIVES(GUA_ADDRESS)
#undef GUA_ADDRESS

typedef struct { int16_t x, y, z; uint8_t radius; const char *name; } GuaSite;

static const GuaSite gua_sites[] = {
    {-70, -805, 44, 45, "Maze Bank"},
    {235, 216, 106, 35, "Pacific Standard"},
};
enum { GUA_SITES = sizeof gua_sites / sizeof *gua_sites };

#define GUA_PISTOL UINT32_C(0x1B06D571)     // WEAPON_PISTOL
#define GUA_NIGHTSTICK UINT32_C(0x678B81B1) // WEAPON_NIGHTSTICK

static const uint32_t gua_thieves[] = {
    UINT32_C(0xC1C46677),  // a_m_y_skater_01 (el de respaldo)
    UINT32_C(0x2307A353),  // a_m_y_hipster_01
    UINT32_C(0x26EF3426),  // g_m_y_mexgoon_01
    UINT32_C(0x23B88069),  // g_m_y_ballasout_01
    UINT32_C(0x696BE0A9),  // a_m_y_methhead_01
    UINT32_C(0x2DADF4AA),  // a_m_y_downtown_01
};
static const uint32_t gua_cars[] = {
    UINT32_C(0x94204D89),  // asea (el de respaldo)
    UINT32_C(0x8FB66F9B),  // premier
    UINT32_C(0x39DA2754),  // sultan
    UINT32_C(0x71CB2FFB),  // fugitive
    UINT32_C(0x506434F6),  // oracle
    UINT32_C(0xC3DDFDCE),  // tailgater
};

enum GuaEvent { GE_CAR, GE_ARMED, GE_RUNNER, GE_KINDS };
enum GuaStep { GU_OFF, GU_QUIET, GU_LOADING, GU_ACTIVE, GU_DONE };

enum {
    GUA_HOLD_MS = 1000,
    GUA_PAY_PER_MIN = 6,
    GUA_BONUS_CAUGHT = 150,
    GUA_BONUS_DOWN = 75,
    GUA_FIRST_MS = 40000,
    GUA_NEXT_MIN_MS = 60000, GUA_NEXT_SPAN_MS = 90000,
    GUA_LOAD_MS = 10000,
    GUA_FAR_M = 150,           // sin nada pasando
    GUA_CHASE_FAR_M = 450,     // persiguiendo
    GUA_CATCH_M = 3,
    GUA_CATCH_MS = 800,
    GUA_ESCAPE_M = 200,
    GUA_DONE_MS = 8000,        // las manos arriba hasta que «se lo llevan»
    GUA_CAR_GIVE_UP_MS = 45000,
    GUA_ARMED_GIVE_UP_MS = 90000,
};

static struct {
    bool verified;
    enum GuaStep step;
    uint8_t site, event, caught, escaped;
    bool in_car, drew, told;
    int16_t post[3];
    uint32_t suspect, car, blip, suspect_model, car_model;
    uint32_t since, next_at, near_since, hold_since, started, bonus, seed, help_at;
    int16_t spawn[3], car_spot[3];
    uint32_t car_heading;
} gua;

static void gua_check_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
    gua.verified = true;
#define GUA_CHECK(name, address, hash) if (!exact_code(name, hash)) gua.verified = false;
    GUA_NATIVES(GUA_CHECK)
#undef GUA_CHECK
}

static bool gua_active(void) { return gua.step != GU_OFF; }

static uint32_t gua_rand(uint32_t span)
{
    gua.seed = gua.seed * 1103515245u + 12345u;
    return span ? (gua.seed >> 8) % span : 0;
}

static uint32_t gua_meters(uint32_t entity, const int16_t at[3])
{
    int32_t p[3];
    pas_position(entity, p);
    return job_meters(p[0], p[1], at[0], at[1]);
}

static uint32_t gua_between(uint32_t a, uint32_t b)
{
    int32_t p[3], q[3];
    pas_position(a, p);
    pas_position(b, q);
    return job_meters(p[0], p[1], q[0], q[1]);
}

/* Un punto de andén a unos metros del puesto, en una dirección al azar (si no hay, el punto tal cual). */
static void gua_sidewalk(int32_t meters, int16_t out[3])
{
    const unsigned a = gua_rand(256);
    const int32_t x = gua.post[0] + meters * atm_sin(a) / 1024, y = gua.post[1] + meters * atm_cos(a) / 1024;
    uint32_t found[4] = {0};
    out[0] = (int16_t)x;
    out[1] = (int16_t)y;
    out[2] = gua.post[2];
    if (CALL(GN_SAFE_COORD, fuel_int_f(x), fuel_int_f(y), fuel_int_f(gua.post[2]), 1, (uintptr_t)found, 16) ||
        CALL(GN_SAFE_COORD, fuel_int_f(x), fuel_int_f(y), fuel_int_f(gua.post[2]), 1, (uintptr_t)found, 0)) {
        out[0] = (int16_t)(fuel_fixed(found[0]) / 16);
        out[1] = (int16_t)(fuel_fixed(found[1]) / 16);
        out[2] = (int16_t)(fuel_fixed(found[2]) / 16);
    }
}

static void gua_blip_clear(void)
{
    if (gua.blip && CALL(CN_BLIP_EXISTS, gua.blip)) CALL(CN_BLIP_REMOVE, (uintptr_t)&gua.blip);
    gua.blip = 0;
}

/* Suelta al sospechoso y el carro: el juego los borra cuando ya no los ves. */
static void gua_release(void)
{
    gua_blip_clear();
    if (gua.step == GU_LOADING) {
        CALL(CN_RELEASE_MODEL, gua.suspect_model);
        if (gua.car_model) CALL(CN_RELEASE_MODEL, gua.car_model);
    }
    if (gua.suspect && CALL(CN_EXISTS, gua.suspect)) {
        if (!CALL(CN_PED_DEAD, gua.suspect, 1)) {
            CALL(PN_CALM, gua.suspect, 0);
            CALL(PN_KEEP_TASK, gua.suspect, 0);
        }
        CALL(CN_RELEASE_CAR, (uintptr_t)&gua.suspect);  // SET_PED_AS_NO_LONGER_NEEDED es la misma función
    }
    if (gua.car && CALL(CN_EXISTS, gua.car)) CALL(CN_RELEASE_CAR, (uintptr_t)&gua.car);
    gua.suspect = gua.car = 0;
    gua.car_model = 0;
}

static void gua_quiet(uint32_t time)
{
    gua_release();
    gua.step = GU_QUIET;
    gua.next_at = time + GUA_NEXT_MIN_MS + gua_rand(GUA_NEXT_SPAN_MS);
}

static void gua_end(uint32_t time, const char *why, bool pay)
{
    gua_release();
    const bool any = gua.step != GU_OFF;
    gua.step = GU_OFF;
    if (!any || !why) return;
    const uint32_t minutes = (time - gua.started) / 60000u;
    const uint32_t salary = pay ? minutes * GUA_PAY_PER_MIN : 0;
    const uint32_t ped = CALL0(PLAYER_PED_ID);
    if (salary && ped) job_pay(ped, salary);
    static char line[160];
    unsigned n = 0;
    job_append(line, &n, sizeof line, why);
    job_append(line, &n, sizeof line, " ");
    job_append_number(line, &n, sizeof line, minutes);
    job_append(line, &n, sizeof line, minutes == 1 ? " minuto de turno: $" : " minutos de turno: $");
    job_append_number(line, &n, sizeof line, salary);
    job_append(line, &n, sizeof line, ", más $");
    job_append_number(line, &n, sizeof line, gua.bonus);
    job_append(line, &n, sizeof line, " en bonos. Atrapaste ");
    job_append_number(line, &n, sizeof line, gua.caught);
    job_append(line, &n, sizeof line, gua.caught == 1 ? " y se te escapó " : ", se te escaparon ");
    job_append_number(line, &n, sizeof line, gua.escaped);
    job_append(line, &n, sizeof line, ".");
    job_notice(time, line);
}

static void gua_start(uint32_t time, unsigned site, uint32_t ped)
{
    int32_t p[3];
    pas_position(ped, p);
    gua.site = (uint8_t)site;
    gua.post[0] = (int16_t)p[0];
    gua.post[1] = (int16_t)p[1];
    gua.post[2] = (int16_t)p[2];
    gua.seed ^= time * 2654435761u + 7u;
    gua.caught = gua.escaped = 0;
    gua.bonus = 0;
    gua.started = time;
    gua.step = GU_QUIET;
    gua.next_at = time + GUA_FIRST_MS;
    CALL(GN_GIVE_WEAPON, ped, GUA_NIGHTSTICK, 1, 0, 0);
    static char line[140];
    unsigned n = 0;
    job_append(line, &n, sizeof line, "Turno de guardia en el ");
    job_append(line, &n, sizeof line, gua_sites[site].name);
    job_append(line, &n, sizeof line, ": este es tu puesto. Te dieron la macana. Pendiente de ladrones y gente armada.");
    job_notice(time, line);
}

/* ---------------------------------------------------------------- los problemas */

static void gua_pick(uint32_t time)
{
    gua.event = (uint8_t)gua_rand(GE_KINDS);
    unsigned m = gua_rand(sizeof gua_thieves / sizeof *gua_thieves);
    gua.suspect_model = CALL(CN_MODEL_VALID, gua_thieves[m]) ? gua_thieves[m] : gua_thieves[0];
    gua.car_model = 0;
    if (gua.event == GE_CAR) {
        m = gua_rand(sizeof gua_cars / sizeof *gua_cars);
        gua.car_model = CALL(CN_MODEL_VALID, gua_cars[m]) ? gua_cars[m] : gua_cars[0];
        // El carro, en la vía a unos 30-50 m del puesto; el ladrón, a unos 25 m del carro.
        const unsigned a = gua_rand(256);
        const int32_t d = 30 + (int32_t)gua_rand(21);
        pas_road(gua.post[0] + d * atm_sin(a) / 1024, gua.post[1] + d * atm_cos(a) / 1024, gua.post[2], gua.car_spot,
                 &gua.car_heading);
        CALL(CN_REQUEST_MODEL, gua.car_model);
    }
    gua_sidewalk(gua.event == GE_RUNNER ? 10 : gua.event == GE_ARMED ? 55 : 35, gua.spawn);
    CALL(CN_REQUEST_MODEL, gua.suspect_model);
    gua.step = GU_LOADING;
    gua.since = time;
}

static bool gua_spawn(uint32_t time, uint32_t ped)
{
    if (gua.event == GE_CAR) {
        gua.car = CALL(CN_CREATE_CAR, gua.car_model, fuel_int_f(gua.car_spot[0]), fuel_int_f(gua.car_spot[1]),
                       fuel_int_f(gua.car_spot[2] + 1), gua.car_heading, 0, 0);
        CALL(CN_RELEASE_MODEL, gua.car_model);
        if (!gua.car) { CALL(CN_RELEASE_MODEL, gua.suspect_model); return false; }
        CALL(CN_PLACE_CAR, gua.car);
        CALL(CN_ENGINE_ON, gua.car, 0, 1);
        CALL(GN_DOORS_LOCKED, gua.car, 1);  // abierto
    }
    gua.suspect = CALL(PN_CREATE_PED, 4, gua.suspect_model, fuel_int_f(gua.spawn[0]), fuel_int_f(gua.spawn[1]),
                       fuel_int_f(gua.spawn[2]), 0, 0, 0);
    CALL(CN_RELEASE_MODEL, gua.suspect_model);
    if (!gua.suspect) return false;
    CALL(PN_CALM, gua.suspect, 1);
    CALL(PN_KEEP_TASK, gua.suspect, 1);
    gua.in_car = gua.drew = false;
    gua.near_since = 0;
    switch (gua.event) {
    case GE_CAR:
        CALL(GN_ENTER, gua.suspect, gua.car, 30000, UINT32_MAX, bits(1.0f), 1, 0);
        job_notice(time, "¡Alguien se quiere robar un carro del parqueadero! Llega antes de que arranque.");
        break;
    case GE_ARMED:
        CALL(GN_GIVE_WEAPON, gua.suspect, GUA_PISTOL, 60, 1, 0);  // escondida
        CALL(GN_WALK_TO, gua.suspect, fuel_int_f(gua.post[0]), fuel_int_f(gua.post[1]), fuel_int_f(gua.post[2]),
             bits(1.0f), UINT32_MAX, bits(1.0f), 0, 0);
        job_notice(time, "Ojo: viene alguien armado hacia la entrada. Detenlo antes de que entre.");
        break;
    default:
        CALL(GN_FLEE, gua.suspect, ped, bits(400.0f), UINT32_MAX, 0, 0);
        job_notice(time, "¡Un ladrón sale corriendo con algo! Alcánzalo o túmbalo.");
        break;
    }
    gua.blip = CALL(CN_BLIP_ENTITY, gua.suspect);
    if (gua.blip) CALL(CN_BLIP_COLOUR, gua.blip, 1);  // rojo
    gua.step = GU_ACTIVE;
    gua.since = time;
    return true;
}

static void gua_caught(uint32_t time, uint32_t ped, const char *how)
{
    ++gua.caught;
    gua.bonus += GUA_BONUS_CAUGHT;
    job_pay(ped, GUA_BONUS_CAUGHT);
    gua_blip_clear();
    if (gua.suspect && CALL(CN_EXISTS, gua.suspect) && !CALL(CN_PED_DEAD, gua.suspect, 1))
        CALL(GN_HANDS_UP, gua.suspect, GUA_DONE_MS + 2000u, ped, UINT32_MAX, 0);
    gua.step = GU_DONE;
    gua.since = time;
    static char line[96];
    unsigned n = 0;
    job_append(line, &n, sizeof line, how);
    job_append(line, &n, sizeof line, " +$150");
    job_notice(time, line);
}

static void gua_down(uint32_t time, uint32_t ped)
{
    ++gua.caught;
    gua.bonus += GUA_BONUS_DOWN;
    job_pay(ped, GUA_BONUS_DOWN);
    gua_quiet(time);
    job_notice(time, "Sospechoso fuera de combate. +$75");
}

static void gua_escaped(uint32_t time, const char *why)
{
    ++gua.escaped;
    gua_quiet(time);
    job_notice(time, why);
}

/* ¿Estás pegado al sospechoso (a pie) el tiempo suficiente para que se rinda? */
static bool gua_cornered(uint32_t time, uint32_t ped, bool on_foot, unsigned meters, unsigned ms)
{
    const bool near = on_foot && gua_between(ped, gua.suspect) <= meters;
    if (!near) { gua.near_since = 0; return false; }
    if (!gua.near_since) gua.near_since = time ? time : 1;
    return time - gua.near_since >= ms;
}

static void gua_event_tick(uint32_t time, uint32_t ped, bool on_foot)
{
    if (!CALL(CN_EXISTS, gua.suspect)) { gua_escaped(time, "Se perdió el sospechoso."); return; }
    if (CALL(CN_PED_DEAD, gua.suspect, 1)) { gua_down(time, ped); return; }
    const uint32_t from_you = gua_between(ped, gua.suspect);

    switch (gua.event) {
    case GE_CAR: {
        const bool car_ok = gua.car && CALL(CN_EXISTS, gua.car) && !CALL(CN_ENTITY_DEAD, gua.car);
        const bool inside = car_ok && CALL(PN_PED_IN_CAR, gua.suspect, gua.car, 0);
        if (inside && !gua.in_car) {
            gua.in_car = true;
            CALL(CN_ENGINE_ON, gua.car, 1, 1);
            CALL(GN_DRIVE_WANDER, gua.suspect, gua.car, bits(30.0f), 786468);
            job_notice(time, "¡Arrancó con el carro! Persíguelo.");
        }
        if (gua.in_car) {
            if (!car_ok) { gua_down(time, ped); return; }
            if (!inside) { gua_caught(time, ped, "¡Lo sacaste del carro! Se rindió."); return; }
            if (from_you > GUA_ESCAPE_M + 50u && gua_meters(gua.suspect, gua.post) > GUA_ESCAPE_M) {
                gua_escaped(time, "Se escapó con el carro.");
                return;
            }
        } else {
            if (gua_cornered(time, ped, on_foot, GUA_CATCH_M + 1u, GUA_CATCH_MS)) { gua_caught(time, ped, "¡Lo pillaste antes de arrancar! Se rindió."); return; }
            if (time - gua.since > GUA_CAR_GIVE_UP_MS) { gua_quiet(time); job_notice(time, "El ladrón se arrepintió y se fue."); return; }
        }
        break;
    }
    case GE_ARMED:
        if (!gua.drew && gua_cornered(time, ped, on_foot, GUA_CATCH_M + 1u, GUA_CATCH_MS)) {
            if (gua_rand(100) < 60u) { gua_caught(time, ped, "Lo detuviste: entregó el arma y se rindió."); return; }
            gua.drew = true;
            CALL(GN_USE_WEAPON, gua.suspect, GUA_PISTOL, 1);
            CALL(GN_COMBAT_ATTR, gua.suspect, 46, 1);  // pelea hasta el final
            CALL(GN_COMBAT, gua.suspect, ped, 0, 16);
            job_notice(time, "¡Sacó el arma! Cúbrete.");
            break;
        }
        if (gua.drew) {
            if (from_you > GUA_ESCAPE_M) { gua_escaped(time, "El armado se escapó."); return; }
            break;
        }
        if (gua_meters(gua.suspect, gua.post) <= 4u && from_you > 12u) {
            ++gua.escaped;
            CALL(PN_CALM, gua.suspect, 0);
            CALL(GN_WANDER, gua.suspect, bits(10.0f), 10);
            gua_quiet(time);
            job_notice(time, "Se coló alguien armado: no alcanzaste a detenerlo.");
            return;
        }
        if (time - gua.since > GUA_ARMED_GIVE_UP_MS) { gua_quiet(time); job_notice(time, "El sospechoso se fue."); return; }
        break;
    default:  // el que sale corriendo
        if (CALL(GN_IS_RAGDOLL, gua.suspect)) { gua_caught(time, ped, "¡Lo tumbaste! Devolvió lo que se robó."); return; }
        if (gua_cornered(time, ped, on_foot, GUA_CATCH_M, GUA_CATCH_MS / 2u)) { gua_caught(time, ped, "¡Lo alcanzaste! Devolvió lo que se robó."); return; }
        if (from_you > GUA_ESCAPE_M) { gua_escaped(time, "El ladrón se te perdió."); return; }
        break;
    }
}

/* ---------------------------------------------------------------- cada fotograma */

static int gua_site_here(uint32_t ped)
{
    int32_t p[3];
    pas_position(ped, p);
    for (unsigned i = 0; i < GUA_SITES; ++i) {
        const GuaSite *s = &gua_sites[i];
        const int32_t dz = p[2] - s->z;
        if (!job_beyond(p[0], p[1], s->x, s->y, s->radius) && job_meters(p[0], p[1], s->x, s->y) <= s->radius && dz < 20 && dz > -20) return (int)i;
    }
    return -1;
}

static void gua_tick(uint32_t time, uint32_t ped, uint32_t car, uint16_t buttons, bool active, bool paused)
{
    if (!gua.verified || !pas.verified) return;
    if (gua.step != GU_OFF && (paused || !ped || CALL(CN_PED_DEAD, ped, 1))) {
        gua_end(time, ped && CALL(CN_PED_DEAD, ped, 1) ? "Te tumbaron: turno perdido." : NULL, false);
        return;
    }
    if (!ped) return;
    const bool on_foot = !car && CALL(FN_ON_FOOT, ped);

    bool held = false;
    if (active && on_foot && (buttons & INPUT_GAMEPAD_DPAD_LEFT)) {
        if (!gua.hold_since) gua.hold_since = time ? time : 1;
        if (time - gua.hold_since >= GUA_HOLD_MS && gua.hold_since != 1u) {
            held = true;
            gua.hold_since = 1;  // hasta que suelte
        }
    } else {
        gua.hold_since = 0;
    }

    if (gua.step == GU_OFF) {
        const int site = on_foot ? gua_site_here(ped) : -1;
        if (site < 0) return;
        if (job.active || gas_active() || pas.step != PS_IDLE || mech.near_car || mech.menu || fuel.stage != FUEL_IDLE) return;
        if (active && (int32_t)(time - gua.help_at) >= 0) {
            pas_help("Cruceta izquierda sostenida: turno de guardia", false);
            gua.help_at = time + 5000u;
        }
        if (held) gua_start(time, (unsigned)site, ped);
        return;
    }
    if (held && gua.step != GU_ACTIVE) { gua_end(time, "Turno terminado.", true); return; }
    const uint32_t far = gua.step == GU_ACTIVE ? GUA_CHASE_FAR_M : GUA_FAR_M;
    if (gua_meters(ped, gua.post) > far) { gua_end(time, "Dejaste el puesto: turno terminado.", true); return; }

    switch (gua.step) {
    case GU_QUIET:
        if ((int32_t)(time - gua.next_at) >= 0) gua_pick(time);
        break;
    case GU_LOADING:
        if (!CALL(CN_MODEL_LOADED, gua.suspect_model) || (gua.car_model && !CALL(CN_MODEL_LOADED, gua.car_model))) {
            if (time - gua.since > GUA_LOAD_MS) gua_quiet(time);
            break;
        }
        if (!gua_spawn(time, ped)) { gua.step = GU_QUIET; gua_quiet(time); }
        break;
    case GU_ACTIVE:
        gua_event_tick(time, ped, on_foot);
        break;
    case GU_DONE:
        if (time - gua.since >= GUA_DONE_MS) { gua_quiet(time); job_notice(time, "La policía se llevó al sospechoso."); }
        break;
    default:
        break;
    }
}

static void gua_draw_hud(uint32_t time)
{
    if (!gua_active() || job.active || gas_active()) return;
    char top[64], bottom[64];
    unsigned nt = 0, nb = 0;
    top[0] = bottom[0] = 0;
    job_append(top, &nt, 64, "Guardia  ");
    job_append(top, &nt, 64, gua_sites[gua.site].name);
    const uint32_t s = (time - gua.started) / 1000u;
    job_append(bottom, &nb, 64, "Turno ");
    job_append_number(bottom, &nb, 64, s / 60u);
    job_append(bottom, &nb, 64, s % 60u < 10u ? ":0" : ":");
    job_append_number(bottom, &nb, 64, s % 60u);
    job_append(bottom, &nb, 64, "   atrapados ");
    job_append_number(bottom, &nb, 64, gua.caught);
    if (gua.step == GU_ACTIVE) job_append(bottom, &nb, 64, "   ¡ALERTA!");
    job_box(bits(.13f), bits(.715f), bits(.24f), bits(.064f), 0, 0, 0, 170);
    job_text(bits(.016f), bits(.687f), bits(.32f), top, 241, 247, 255);
    if (gua.step == GU_ACTIVE) job_text(bits(.016f), bits(.715f), bits(.30f), bottom, 255, 110, 110);
    else job_text(bits(.016f), bits(.715f), bits(.30f), bottom, 114, 219, 255);
}

static void gua_reset(void)
{
    const bool verified = gua.verified;
    const uint32_t seed = gua.seed;
    for (unsigned i = 0; i < sizeof gua; ++i) ((unsigned char *)&gua)[i] = 0;
    gua.verified = verified;
    gua.seed = seed;
}
