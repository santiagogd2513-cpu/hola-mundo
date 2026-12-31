/*
 * Camello 360 V1.14: multas de tránsito (prueba).
 *
 * Solo por cosas que de verdad ponen en peligro, no por bobadas. Te pillan de dos formas:
 *   - la policía: un policía a pie (a menos de 45 m) o una patrulla (a menos de 60 m) cerca de ti: multa de una;
 *   - las fotomultas: cámaras en 12 avenidas de Los Santos (junto a las gasolineras de la ciudad). Sale el flash y
 *     la multa te llega de 1 a 3 minutos después, como en Bogotá.
 * Choque y fuga y atropello y fuga no necesitan policía: los testigos reportan la placa.
 *
 * Infracciones:
 *   velocidad (autopista 110, ciudad 60, carretera 80 km/h, con 15 de margen; 10 en las cámaras);
 *   pasarse el semáforo en rojo (cruzas mientras los carros de tu mismo sentido están parados en el semáforo);
 *   andén o pasto en la ciudad; contravía en autopista; moto sin casco; celular manejando; luces apagadas de noche;
 *   choque y fuga; atropello y fuga.
 * La deuda se suma; se paga a pie en la estación de policía de Mission Row (cruceta izquierda sostenida 1 s; sale en
 * el mapa mientras debas). Con más de $5.000 te suspenden el pase: si la policía te ve manejando, 1 estrella.
 * La deuda dura mientras juegues (no se guarda en la partida).
 *
 * No multa: en misiones, persiguiendo a un ladrón del turno de guardia, con estrellas, en patrulla, en aviones, helicópteros, lanchas o trenes, ni con el LSZ.
 * Sin coma flotante en tiempo de ejecución, como el resto.
 */

#define MUL_NATIVES(X) \
    X(MN_NODE_PROPS, 0x82dad9a8, 0xf82743c5)    /* GET_VEHICLE_NODE_PROPERTIES */ \
    X(MN_ON_ROAD, 0x82dc1290, 0x1f3a5b4f)       /* IS_POINT_ON_ROAD */ \
    X(MN_AT_LIGHTS, 0x82df63f0, 0xcfb4e478)     /* IS_VEHICLE_STOPPED_AT_TRAFFIC_LIGHTS */ \
    X(MN_HEADING, 0x82d774e0, 0x2b74cdf6)       /* GET_ENTITY_HEADING */ \
    X(MN_HELMET, 0x82dd53d8, 0xdb8a1655)        /* IS_PED_WEARING_HELMET */ \
    X(MN_PHONE, 0x82dd42a0, 0x6166f112)         /* IS_PED_RUNNING_MOBILE_PHONE_TASK */ \
    X(MN_LIGHTS, 0x82df4848, 0x915915c0)        /* GET_VEHICLE_LIGHTS_STATE */ \
    X(MN_DAMAGED_BY, 0x82d77100, 0xf663ad25)    /* HAS_ENTITY_BEEN_DAMAGED_BY_ENTITY */ \
    X(MN_CLEAR_DAMAGE, 0x82d780a0, 0xa6b3d874)  /* CLEAR_ENTITY_LAST_DAMAGE_ENTITY */ \
    X(MN_COP_PED, 0x82dae9e8, 0xcf485ada)       /* IS_COP_PED_IN_AREA_3D */ \
    X(MN_COP_CAR, 0x82db9ee0, 0xeded43a6)       /* IS_COP_VEHICLE_IN_AREA_3D */ \
    X(MN_WANTED, 0x82db10d8, 0x30f5aec2)        /* GET_PLAYER_WANTED_LEVEL */ \
    X(MN_SET_WANTED, 0x82db0e40, 0x1cafabae)    /* SET_PLAYER_WANTED_LEVEL */ \
    X(MN_WANTED_NOW, 0x82db0e80, 0x6b38978e)    /* SET_PLAYER_WANTED_LEVEL_NOW */ \
    X(MN_ON_BIKE, 0x82dd1b48, 0x8e1411a0)       /* IS_PED_ON_ANY_BIKE */ \
    X(MN_BICYCLE, 0x82db9d60, 0xf6526bf3)       /* IS_THIS_MODEL_A_BICYCLE */ \
    X(MN_HELI, 0x82db9b88, 0xf6526bf3)          /* IS_THIS_MODEL_A_HELI */ \
    X(MN_PLANE, 0x82db9b00, 0xf6526bf3)         /* IS_THIS_MODEL_A_PLANE */ \
    X(MN_BOAT, 0x82db9a78, 0xf6526bf3)          /* IS_THIS_MODEL_A_BOAT */ \
    X(MN_TRAIN, 0x82db9c98, 0xf6526bf3)         /* IS_THIS_MODEL_A_TRAIN */ \
    X(MN_POLICE_CAR, 0x82dd1ee0, 0x76006420)    /* IS_PED_IN_ANY_POLICE_VEHICLE */ \
    X(MN_MISSION, 0x82d66020, 0x429155a2)       /* GET_MISSION_FLAG */ \
    X(MN_HOURS, 0x82d5a6d8, 0x9b505a3f)         /* GET_CLOCK_HOURS */ \
    X(MN_NEARBY_CARS, 0x82dd6228, 0x915915c0)   /* GET_PED_NEARBY_VEHICLES */ \
    X(MN_NEARBY_PEDS, 0x82dd6268, 0x915915c0)   /* GET_PED_NEARBY_PEDS */ \
    X(MN_VELOCITY, 0x82d778e0, 0xad568bd2)      /* GET_ENTITY_VELOCITY */ \
    X(MN_BLIP_SPRITE, 0x82d61e10, 0x6f49a8de)   /* SET_BLIP_SPRITE */

#define MUL_ADDRESS(name, address, hash) static const uint32_t name = address;
MUL_NATIVES(MUL_ADDRESS)
#undef MUL_ADDRESS

#ifndef MUL_VELOCITY
#define MUL_VELOCITY(car, raw) invoke_with_result(MN_VELOCITY, (uint32_t[]){car}, 1, raw)
#endif

/* Infracciones. */
enum MulKind {
    MUL_K_SPEED, MUL_K_RED, MUL_K_SIDEWALK, MUL_K_WRONG_WAY, MUL_K_HELMET, MUL_K_PHONE, MUL_K_LIGHTS, MUL_K_HIT_CAR, MUL_K_HIT_PED, MUL_K_KINDS
};

static const char *const mul_names[MUL_K_KINDS] = {
    "exceso de velocidad", "pasarse el semáforo en rojo", "manejar por el andén", "contravía en autopista",
    "moto sin casco", "celular manejando", "luces apagadas de noche", "choque y fuga", "atropello y fuga",
};
static const uint16_t mul_amount[MUL_K_KINDS] = {0 /* según cuánto */, 500, 300, 800, 200, 250, 100, 1500, 2500};
static const uint16_t mul_cooldown_s[MUL_K_KINDS] = {45, 30, 30, 60, 60, 60, 120, 0, 0};

/* Las cámaras: las gasolineras de la ciudad de jobs.h (están pegadas a avenidas). */
static const uint8_t mul_camera_places[] = {
    P_LEGION, P_LITTLE_SEOUL, P_VESPUCCI, P_DAVIS, P_STRAWBERRY, P_LA_MESA, P_CHAMBERLAIN, P_MORNINGWOOD,
    P_VINEWOOD, P_MIRROR_PARK, P_STRAWBERRY_WEST, P_EL_BURRO,
};
enum { MUL_CAMERAS = sizeof mul_camera_places / sizeof *mul_camera_places };

/* Estación de policía de Mission Row (la entrada). */
static const int16_t mul_station[3] = {432, -981, 30};

enum {
    MUL_CHECK_MS = 250,
    MUL_LIST_MS = 500,
    MUL_LIST = 16,
    MUL_PENDING = 6,
    MUL_HITS = 4,
    MUL_CAMERA_M = 30,
    MUL_STATION_M = 8,
    MUL_PAY_HOLD_MS = 1000,
    MUL_SUSPEND_DEBT = 5000,
    MUL_STAR_COOLDOWN_MS = 180000,
    MUL_HIT_STOP_M = 25,       // para «arreglar» tienes que parar a menos de esto
    MUL_HIT_STOP_MS = 5000,    // quieto este tiempo
    MUL_HIT_FLEE_M = 120,      // más lejos sin haber parado: fuga
    MUL_HIT_FORGET_MS = 60000,
    MUL_FLASH_MS = 300,
};

/* Banderas de GET_VEHICLE_NODE_PROPERTIES (las mismas que miran los scripts: taxi, carreras). */
enum { MUL_NODE_OFFROAD = 1, MUL_NODE_HIGHWAY = 64, MUL_NODE_JUNCTION = 128, MUL_NODE_LIGHTS = 256 };

typedef struct { uint8_t kind; uint16_t amount; uint32_t at; uint16_t detail, limit; } MulPending;
typedef struct { uint32_t entity, since, still_since; uint8_t ped; } MulHit;

static struct {
    bool verified, suspended_told;
    uint32_t debt;
    int16_t camera[MUL_CAMERAS][3];
    bool cameras_ready;
    uint32_t next_check, next_list, last_fine[MUL_K_KINDS], star_at, flash_at, hold_since, blip, seed;
    uint32_t sidewalk_since, wrong_since, helmet_since, phone_since, lights_since;
    uint32_t cars[1 + MUL_LIST], peds[1 + MUL_LIST];
    unsigned car_count, ped_count;
    MulPending pending[MUL_PENDING];
    MulHit hits[MUL_HITS];
    uint32_t last_car;
} mul;

static void mul_check_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
    mul.verified = true;
#define MUL_CHECK(name, address, hash) if (!exact_code(name, hash)) mul.verified = false;
    MUL_NATIVES(MUL_CHECK)
#undef MUL_CHECK
}

static uint32_t mul_rand(uint32_t span)
{
    mul.seed = mul.seed * 1103515245u + 12345u;
    return span ? (mul.seed >> 8) % span : 0;
}

static int32_t mul_heading(uint32_t entity) { return fuel_fixed(CALL(MN_HEADING, entity)) / 16; }

/* Diferencia entre dos rumbos, de 0 a 180 grados. */
static int32_t mul_angle_diff(int32_t a, int32_t b)
{
    int32_t d = (a - b) % 360;
    if (d < 0) d += 360;
    return d > 180 ? 360 - d : d;
}

/* La ciudad (para el límite de 60 y el andén): Los Santos grande, sin el campo. */
static bool mul_in_city(const int32_t p[3]) { return p[0] > -2200 && p[0] < 1500 && p[1] > -3500 && p[1] < 900; }

static void mul_blip_update(void)
{
    const bool want = mul.debt > 0;
    if (mul.blip && !CALL(CN_BLIP_EXISTS, mul.blip)) mul.blip = 0;
    if (want && !mul.blip) {
        mul.blip = CALL(CN_BLIP_COORD, fuel_int_f(mul_station[0]), fuel_int_f(mul_station[1]), fuel_int_f(mul_station[2]));
        if (mul.blip) {
            CALL(MN_BLIP_SPRITE, mul.blip, 60);  // la estación de policía
            CALL(CN_BLIP_COLOUR, mul.blip, JOB_BLIP_BLUE);
        }
    } else if (!want && mul.blip) {
        CALL(CN_BLIP_REMOVE, (uintptr_t)&mul.blip);
        mul.blip = 0;
    }
}

static void mul_money(char *text, unsigned *n, unsigned size, uint32_t dollars)
{
    job_append(text, n, size, "$");
    if (dollars >= 1000u) {
        job_append_number(text, n, size, dollars / 1000u);
        job_append(text, n, size, dollars % 1000u < 10u ? ".00" : dollars % 1000u < 100u ? ".0" : ".");
        job_append_number(text, n, size, dollars % 1000u);
    } else {
        job_append_number(text, n, size, dollars);
    }
}

/* Cobra la multa y avisa. detail/limit: para la velocidad (km/h). */
static void mul_charge(uint32_t time, unsigned kind, uint32_t amount, unsigned detail, unsigned limit, const char *who)
{
    const bool was_suspended = mul.debt > MUL_SUSPEND_DEBT;
    mul.debt += amount;
    static char line[200];
    unsigned n = 0;
    job_append(line, &n, sizeof line, "Multa: ");
    job_append(line, &n, sizeof line, mul_names[kind]);
    if (kind == MUL_K_SPEED) {
        job_append(line, &n, sizeof line, " (");
        job_append_number(line, &n, sizeof line, detail);
        job_append(line, &n, sizeof line, " en zona de ");
        job_append_number(line, &n, sizeof line, limit);
        job_append(line, &n, sizeof line, ")");
    }
    job_append(line, &n, sizeof line, " +");
    mul_money(line, &n, sizeof line, amount);
    job_append(line, &n, sizeof line, ". ");
    job_append(line, &n, sizeof line, who);
    job_append(line, &n, sizeof line, "~n~Debes ");
    mul_money(line, &n, sizeof line, mul.debt);
    job_append(line, &n, sizeof line, " (se paga en la estación de Mission Row).");
    if (!was_suspended && mul.debt > MUL_SUSPEND_DEBT) {
        job_append(line, &n, sizeof line, "~n~Debes más de $5.000: ¡pase suspendido!");
    }
    job_notice(time, line);
    mul_blip_update();
}

static unsigned mul_speed_amount(unsigned kmh, unsigned limit)
{
    const unsigned over = kmh - limit;
    return over <= 20u ? 150u : over <= 40u ? 400u : 1000u;
}

/* Fotomulta: llega de 1 a 3 minutos después. */
static void mul_later(uint32_t time, unsigned kind, unsigned amount, unsigned detail, unsigned limit, uint32_t delay)
{
    for (unsigned i = 0; i < MUL_PENDING; ++i) {
        if (mul.pending[i].at) continue;
        mul.pending[i] = (MulPending){(uint8_t)kind, (uint16_t)amount, (time + delay) | 1u, (uint16_t)detail,
                                      (uint16_t)limit};
        return;
    }
}

/* Una infracción: si hay quién la vea, multa. */
static void mul_offense(uint32_t time, unsigned kind, bool cop, bool camera, unsigned amount, unsigned detail,
                        unsigned limit)
{
    if (!cop && !camera) return;
    if (mul.last_fine[kind] && time - mul.last_fine[kind] < mul_cooldown_s[kind] * 1000u) return;
    mul.last_fine[kind] = time ? time : 1;
    if (cop) {
        mul_charge(time, kind, amount, detail, limit, "Te vio la policía.");
    } else {
        mul.flash_at = time ? time : 1;
        mul_later(time, kind, amount, detail, limit, 60000u + mul_rand(120000));
    }
}

static bool mul_cop_near(const int32_t p[3])
{
    const uint32_t ax = fuel_int_f(p[0] - 45), ay = fuel_int_f(p[1] - 45), az = fuel_int_f(p[2] - 15);
    const uint32_t bx = fuel_int_f(p[0] + 45), by = fuel_int_f(p[1] + 45), bz = fuel_int_f(p[2] + 15);
    if (CALL(MN_COP_PED, ax, ay, az, bx, by, bz)) return true;
    return CALL(MN_COP_CAR, fuel_int_f(p[0] - 60), fuel_int_f(p[1] - 60), az, fuel_int_f(p[0] + 60),
                fuel_int_f(p[1] + 60), bz) != 0;
}

static bool mul_camera_near(const int32_t p[3])
{
    if (!mul.cameras_ready) return false;
    for (unsigned i = 0; i < MUL_CAMERAS; ++i)
        if (!job_beyond(p[0], p[1], mul.camera[i][0], mul.camera[i][1], MUL_CAMERA_M) &&
            job_meters(p[0], p[1], mul.camera[i][0], mul.camera[i][1]) <= MUL_CAMERA_M &&
            p[2] - mul.camera[i][2] < 15 && mul.camera[i][2] - p[2] < 15) return true;
    return false;
}

/* Cada cámara, en el punto de la avenida más cercano a su gasolinera (una vez). */
static void mul_place_cameras(void)
{
    for (unsigned i = 0; i < MUL_CAMERAS; ++i) {
        const JobPlace *pl = &job_places[mul_camera_places[i]];
        pas_road(pl->x, pl->y, pl->z, mul.camera[i], NULL);
        if (job_meters(mul.camera[i][0], mul.camera[i][1], pl->x, pl->y) > 80u) {
            mul.camera[i][0] = pl->x;
            mul.camera[i][1] = pl->y;
            mul.camera[i][2] = pl->z;
        }
    }
    mul.cameras_ready = true;
}

/* Lleva la cuenta de cuánto tiempo seguido se cumple algo. */
static bool mul_for(uint32_t *since, bool now, uint32_t time, uint32_t ms)
{
    if (!now) { *since = 0; return false; }
    if (!*since) *since = time ? time : 1;
    return time - *since >= ms;
}

/* ---------------------------------------------------------------- choque y fuga */

static void mul_hit_add(uint32_t time, uint32_t entity, bool ped)
{
    for (unsigned i = 0; i < MUL_HITS; ++i) if (mul.hits[i].entity == entity) return;
    for (unsigned i = 0; i < MUL_HITS; ++i) {
        if (mul.hits[i].entity) continue;
        mul.hits[i] = (MulHit){entity, time ? time : 1, 0, ped};
        return;
    }
}

static void mul_hits_scan(uint32_t time, uint32_t ped, uint32_t car)
{
    for (unsigned i = 0; i < mul.car_count; ++i) {
        const uint32_t other = mul.cars[1 + i];
        if (!other || other == car || !CALL(CN_EXISTS, other)) continue;
        if (!CALL(MN_DAMAGED_BY, other, car, 1)) continue;
        CALL(MN_CLEAR_DAMAGE, other);
        const uint32_t driver = CALL(CN_DRIVER, other, UINT32_MAX);
        if (driver && driver != ped) mul_hit_add(time, other, false);  // solo carros con conductor
    }
    for (unsigned i = 0; i < mul.ped_count; ++i) {
        const uint32_t other = mul.peds[1 + i];
        if (!other || other == ped || other == gua.suspect || !CALL(CN_EXISTS, other)) continue;
        if (!CALL(MN_DAMAGED_BY, other, car, 1)) continue;
        CALL(MN_CLEAR_DAMAGE, other);
        if (!CALL(CN_VEHICLE_IN, other, 0)) mul_hit_add(time, other, true);  // a pie: atropello
    }
}

/* ¿Paraste a arreglar o te fuiste? */
static void mul_hits_tick(uint32_t time, uint32_t ped, uint32_t car, const int32_t p[3])
{
    for (unsigned i = 0; i < MUL_HITS; ++i) {
        MulHit *h = &mul.hits[i];
        if (!h->entity) continue;
        int32_t q[3] = {p[0], p[1], p[2]};
        const bool exists = CALL(CN_EXISTS, h->entity) != 0;
        if (exists) pas_position(h->entity, q);
        const uint32_t d = job_meters(p[0], p[1], q[0], q[1]);
        const bool stopped = (!car || job_still(car)) && d <= MUL_HIT_STOP_M;
        if (stopped) {
            if (!h->still_since) h->still_since = time ? time : 1;
            if (time - h->still_since >= MUL_HIT_STOP_MS) {
                job_notice(time, h->ped ? "Paraste a auxiliar a la persona: sin multa." : "Paraste y arreglaste con el otro conductor: sin multa.");
                h->entity = 0;
                continue;
            }
        } else {
            h->still_since = 0;
        }
        if (d > MUL_HIT_FLEE_M || (!exists && time - h->since > 3000u)) {
            const unsigned kind = h->ped ? MUL_K_HIT_PED : MUL_K_HIT_CAR;
            mul_later(time, kind, mul_amount[kind], 0, 0, 30000u + mul_rand(60000));
            h->entity = 0;
            continue;
        }
        if (time - h->since > MUL_HIT_FORGET_MS) h->entity = 0;
    }
    (void)ped;
}

/* ---------------------------------------------------------------- las revisiones */

static void mul_lists(uint32_t ped)
{
    mul.cars[0] = MUL_LIST;
    unsigned n = CALL(MN_NEARBY_CARS, ped, (uintptr_t)mul.cars);
    mul.car_count = n > MUL_LIST ? MUL_LIST : n;
    mul.peds[0] = MUL_LIST;
    n = CALL(MN_NEARBY_PEDS, ped, (uintptr_t)mul.peds, UINT32_MAX);
    mul.ped_count = n > MUL_LIST ? MUL_LIST : n;
}

/* ¿Hay un carro de tu mismo sentido parado en el semáforo detrás tuyo (o a tu lado)? Entonces está en rojo. */
static bool mul_ran_red(uint32_t car, const int32_t p[3])
{
    uint32_t raw[3] = {0};
    MUL_VELOCITY(car, raw);
    const int32_t vx = fuel_fixed(raw[0]), vy = fuel_fixed(raw[1]);
    const int32_t mine = mul_heading(car);
    for (unsigned i = 0; i < mul.car_count; ++i) {
        const uint32_t other = mul.cars[1 + i];
        if (!other || other == car || !CALL(CN_EXISTS, other)) continue;
        if (!CALL(MN_AT_LIGHTS, other)) continue;
        if (mul_angle_diff(mine, mul_heading(other)) > 35) continue;
        int32_t q[3];
        pas_position(other, q);
        const int32_t dx = q[0] - p[0], dy = q[1] - p[1];
        if (dx * dx + dy * dy > 40 * 40) continue;
        if (dx * vx + dy * vy <= 0) return true;  // quedó atrás o a tu lado
    }
    return false;
}

static void mul_driving_checks(uint32_t time, uint32_t ped, uint32_t car, const int32_t p[3])
{
    const unsigned kmh = (unsigned)(fuel_fixed(CALL(CN_SPEED, car)) * 36 / 160);
    const bool cop = mul_cop_near(p);
    const bool camera = mul_camera_near(p);
    const uint32_t model = CALL(CN_MODEL, car);
    const bool bike = CALL(MN_ON_BIKE, ped) != 0;
    const bool bicycle = bike && CALL(MN_BICYCLE, model);

    int32_t density = 0, flags = 0;
    const bool node = CALL(MN_NODE_PROPS, fuel_int_f(p[0]), fuel_int_f(p[1]), fuel_int_f(p[2]), (uintptr_t)&density,
                           (uintptr_t)&flags) != 0;
    const bool highway = node && (flags & MUL_NODE_HIGHWAY);
    const bool city = mul_in_city(p);

    // Pase suspendido: la policía te ve manejando.
    if (mul.debt > MUL_SUSPEND_DEBT && cop && kmh > 5u && !bicycle &&
        (!mul.star_at || time - mul.star_at >= MUL_STAR_COOLDOWN_MS)) {
        mul.star_at = time ? time : 1;
        const uint32_t player = CALL0(PLAYER_ID);
        CALL(MN_SET_WANTED, player, 1, 0);
        CALL(MN_WANTED_NOW, player, 0);
        job_notice(time, "La policía te pilló manejando con el pase suspendido.");
        return;
    }
    if (bicycle) return;  // a la cicla no le ponemos multas

    // Velocidad.
    const unsigned limit = highway ? 110u : city ? 60u : 80u;
    if (kmh > limit + (camera && !cop ? 10u : 15u))
        mul_offense(time, MUL_K_SPEED, cop, camera, mul_speed_amount(kmh, limit), kmh, limit);

    // Semáforo en rojo: en el cruce, andando.
    if (node && (flags & (MUL_NODE_LIGHTS | MUL_NODE_JUNCTION)) && kmh > 15u && mul_ran_red(car, p))
        mul_offense(time, MUL_K_RED, cop, camera, mul_amount[MUL_K_RED], 0, 0);

    // Andén o pasto en la ciudad.
    const bool off = city && kmh > 20u && !(node && (flags & MUL_NODE_OFFROAD)) &&
                     !CALL(MN_ON_ROAD, fuel_int_f(p[0]), fuel_int_f(p[1]), fuel_int_f(p[2]), car);
    if (mul_for(&mul.sidewalk_since, off, time, 2000)) mul_offense(time, MUL_K_SIDEWALK, cop, false, mul_amount[MUL_K_SIDEWALK], 0, 0);

    // Contravía en autopista: la vía más cercana va al revés.
    bool wrong = false;
    if (highway && kmh > 40u) {
        uint32_t nodepos[4] = {0}, h = 0;
        if (CALL(CN_ROAD_NODE, fuel_int_f(p[0]), fuel_int_f(p[1]), fuel_int_f(p[2]), (uintptr_t)nodepos, (uintptr_t)&h, 1,
                 bits(3.0f), 0))
            wrong = mul_angle_diff(mul_heading(car), fuel_fixed(h) / 16) > 150;
    }
    if (mul_for(&mul.wrong_since, wrong, time, 4000)) mul_offense(time, MUL_K_WRONG_WAY, cop, false, mul_amount[MUL_K_WRONG_WAY], 0, 0);

    // Moto sin casco.
    const bool helmet = bike && kmh > 15u && !CALL(MN_HELMET, ped);
    if (mul_for(&mul.helmet_since, helmet, time, 3000)) mul_offense(time, MUL_K_HELMET, cop, false, mul_amount[MUL_K_HELMET], 0, 0);

    // Celular manejando.
    const bool phone = kmh > 10u && CALL(MN_PHONE, ped);
    if (mul_for(&mul.phone_since, phone, time, 5000)) mul_offense(time, MUL_K_PHONE, cop, false, mul_amount[MUL_K_PHONE], 0, 0);

    // Luces apagadas de noche (de 8 p. m. a 6 a. m.).
    const unsigned hour = CALL0(MN_HOURS);
    bool dark = false;
    if ((hour >= 20u || hour < 6u) && kmh > 15u) {
        uint32_t on = 1, high = 0;
        CALL(MN_LIGHTS, car, (uintptr_t)&on, (uintptr_t)&high);
        dark = !on && !high;
    }
    if (mul_for(&mul.lights_since, dark, time, 5000)) mul_offense(time, MUL_K_LIGHTS, cop, false, mul_amount[MUL_K_LIGHTS], 0, 0);
}

/* ---------------------------------------------------------------- pagar en Mission Row */

static void mul_pay(uint32_t time, uint32_t ped)
{
    static char line[120];
    unsigned n;
    const uint32_t stat = fuel_cash_stat(ped);
    const int32_t cash = fuel_read_cash(stat);
    uint32_t paid = mul.debt;
    if (stat && cash >= 0) {
        if ((uint32_t)cash < paid) paid = (uint32_t)cash;
        CALL(CN_STAT_SET, stat, (uint32_t)(cash - (int32_t)paid), 1);
    }
    if (!paid) { job_notice(time, "No tienes plata para pagar las multas."); return; }
    mul.debt -= paid;
    n = 0;
    job_append(line, &n, sizeof line, "Pagaste ");
    mul_money(line, &n, sizeof line, paid);
    if (mul.debt) {
        job_append(line, &n, sizeof line, ". Todavía debes ");
        mul_money(line, &n, sizeof line, mul.debt);
        job_append(line, &n, sizeof line, ".");
    } else {
        job_append(line, &n, sizeof line, ". ¡Quedaste a paz y salvo!");
    }
    if (mul.debt <= MUL_SUSPEND_DEBT && mul.debt + paid > MUL_SUSPEND_DEBT) job_append(line, &n, sizeof line, " Te devolvieron el pase.");
    job_notice(time, line);
    mul_blip_update();
}

static void mul_station_tick(uint32_t time, uint32_t ped, uint32_t car, uint16_t buttons, bool active)
{
    if (!mul.debt || car || mech.near_car || mech.menu) { mul.hold_since = 0; return; }  // junto a tu carro: el taller
    int32_t p[3];
    pas_position(ped, p);
    if (job_meters(p[0], p[1], mul_station[0], mul_station[1]) > MUL_STATION_M) { mul.hold_since = 0; return; }
    if (!active) return;
    static char line[120];
    unsigned n = 0;
    job_append(line, &n, sizeof line, "Debes ");
    mul_money(line, &n, sizeof line, mul.debt);
    job_append(line, &n, sizeof line, " en multas.~n~Cruceta izquierda sostenida: pagar");
    if (!(buttons & INPUT_GAMEPAD_DPAD_LEFT)) {
        mul.hold_since = 0;
        pas_help(line, false);
        return;
    }
    if (!mul.hold_since) mul.hold_since = time ? time : 1;
    if (mul.hold_since == 1u || time - mul.hold_since < MUL_PAY_HOLD_MS) return;
    mul.hold_since = 1;  // hasta que suelte
    mul_pay(time, ped);
}

/* ---------------------------------------------------------------- cada fotograma */

static void mul_tick(uint32_t time, uint32_t ped, uint32_t car, bool driver, uint16_t buttons, bool active, bool paused)
{
    if (!mul.verified || !ped) return;
    mul_station_tick(time, ped, car, buttons, active);

    // Las fotomultas que llegan.
    for (unsigned i = 0; i < MUL_PENDING; ++i) {
        MulPending *f = &mul.pending[i];
        if (!f->at || (int32_t)(time - f->at) < 0) continue;
        f->at = 0;
        const bool hit = f->kind == MUL_K_HIT_CAR || f->kind == MUL_K_HIT_PED;
        mul_charge(time, f->kind, f->amount, f->detail, f->limit,
                   hit ? "Los testigos reportaron tu placa." : "Llegó la fotomulta.");
        break;  // una por vez
    }

    if (paused || (int32_t)(time - mul.next_check) < 0) return;
    mul.next_check = time + MUL_CHECK_MS;
    if (!mul.cameras_ready) mul_place_cameras();
    mul.seed ^= time;

    // Persiguiendo a un ladrón del turno de guardia tampoco.
    const bool exempt = gua.step == GU_ACTIVE || CALL0(MN_MISSION) || CALL(MN_WANTED, CALL0(PLAYER_ID)) || CALL(CN_PED_DEAD, ped, 1);
    if (exempt || !car || !driver || CALL(MN_POLICE_CAR, ped)) {
        mul.sidewalk_since = mul.wrong_since = mul.helmet_since = mul.phone_since = mul.lights_since = 0;
        if (exempt) for (unsigned i = 0; i < MUL_HITS; ++i) mul.hits[i].entity = 0;
        if (!car && !exempt) {  // a pie: los choques pendientes siguen contando (te bajaste a arreglar o huiste a pie)
            int32_t p[3];
            pas_position(ped, p);
            mul_hits_tick(time, ped, 0, p);
        }
        return;
    }
    const uint32_t model = CALL(CN_MODEL, car);
    if (CALL(MN_HELI, model) || CALL(MN_PLANE, model) || CALL(MN_BOAT, model) || CALL(MN_TRAIN, model)) return;
    mul.last_car = car;

    int32_t p[3];
    pas_position(car, p);
    if ((int32_t)(time - mul.next_list) >= 0) {
        mul.next_list = time + MUL_LIST_MS;
        mul_lists(ped);
        mul_hits_scan(time, ped, car);
    }
    mul_hits_tick(time, ped, car, p);
    mul_driving_checks(time, ped, car, p);
}

/* El flash de la cámara: pantalla blanca un instante. */
static void mul_draw(uint32_t time)
{
    if (!mul.flash_at) return;
    const uint32_t t = time - mul.flash_at;
    if (t >= MUL_FLASH_MS) { mul.flash_at = 0; return; }
    job_box(bits(.5f), bits(.5f), bits(1.0f), bits(1.0f), 255, 255, 255, 200u - 200u * t / MUL_FLASH_MS);
    if (t < 60u) job_text(bits(.44f), bits(.12f), bits(.7f), "¡FLASH!", 255, 255, 255);
}

static void mul_reset(void)
{
    // La deuda y las multas que vienen en camino se conservan (es la misma partida); las entidades no.
    const bool verified = mul.verified;
    const uint32_t debt = mul.debt, seed = mul.seed;
    MulPending pending[MUL_PENDING];
    for (unsigned i = 0; i < MUL_PENDING; ++i) pending[i] = mul.pending[i];
    for (unsigned i = 0; i < sizeof mul; ++i) ((unsigned char *)&mul)[i] = 0;
    mul.verified = verified;
    mul.debt = debt;
    mul.seed = seed;
    for (unsigned i = 0; i < MUL_PENDING; ++i) { mul.pending[i] = pending[i]; mul.pending[i].at = pending[i].at ? 1u : 0u; }
}
