/*
 * Camello 360 V1.13: el empuje del huracán y de la tormenta de arena.
 *
 * Desde V1.13 el huracán y la arena son parte del clima que se mueve (atmosfera.h): el huracán nace en el mar,
 * camina hacia tierra y lo ves venir; aquí solo se aplica lo que se siente donde estás, igual que en V1.12:
 *   cat. 1 solo mece a la gente; cat. 2 tumba gente y motos; cat. 3 arrastra carros y levanta motos;
 *   cat. 4 levanta carros en las ráfagas; cat. 5 levanta hasta buses y tractomulas (el SITP volador).
 * La fuerza sube al entrar en la pared, en el ojo hay calma y el viento empuja de lado (gira alrededor del ojo).
 * La arena: un empujoncito sin tumbar a nadie.
 *
 * Empuje: se lee la velocidad de cada carro y persona cerca (las listas del juego alrededor tuyo) y se le suma la
 * del viento en centímetros por segundo; nada de coma flotante (los números van a bits con metro_cm_bits).
 */

#define CLIMA_NATIVES(X) \
    X(KN_NEARBY_CARS, 0x82dd6228, 0x915915c0)    /* GET_PED_NEARBY_VEHICLES */ \
    X(KN_NEARBY_PEDS, 0x82dd6268, 0x915915c0)    /* GET_PED_NEARBY_PEDS */ \
    X(KN_RAGDOLL, 0x82dd4150, 0x1d80ea59)        /* SET_PED_TO_RAGDOLL */ \
    X(KN_IS_RAGDOLL, 0x82dd41e0, 0x61692fa9)     /* IS_PED_RAGDOLL */ \
    X(KN_SHAKE, 0x82d594b0, 0x75c9041d)          /* SHAKE_GAMEPLAY_CAM */ \
    X(KN_STOP_SHAKE, 0x82d59570, 0xc44e23fe)     /* STOP_GAMEPLAY_CAM_SHAKING */ \
    X(KN_GET_VELOCITY, 0x82d778e0, 0xad568bd2)   /* GET_ENTITY_VELOCITY */ \
    X(KN_SET_VELOCITY, 0x82d78630, 0x088f2086)   /* SET_ENTITY_VELOCITY */ \
    X(KN_IS_BIKE, 0x82db9d20, 0xa5cf7df3)        /* IS_THIS_MODEL_A_BIKE */ \
    X(KN_HEIGHT, 0x82d775b0, 0x876f4e9c)         /* GET_ENTITY_HEIGHT_ABOVE_GROUND */

#define CLIMA_ADDRESS(name, address, hash) static const uint32_t name = address;
CLIMA_NATIVES(CLIMA_ADDRESS)
#undef CLIMA_ADDRESS

enum KlClass { KC_PED, KC_MOTO, KC_CAR, KC_BIG, KC_CLASSES };
enum KlKind { KK_NONE, KK_HURRICANE, KK_SAND };
enum {
    KL_LIST_MS = 500,           // cada cuánto se piden otra vez las listas de carros y gente
    KL_CARS = 16, KL_PEDS = 16,
    KL_GUST_MS = 7000,          // una ráfaga cada 7 s
    KL_LIFT_MAX_CM = 800,       // no levanta más de 8 m del piso
};

/* Empuje (cm/s²) a ráfaga media, tope de velocidad con el viento (cm/s) y levantón en lo más fuerte de la ráfaga
 * (cm/s², la gravedad es 981: menos que eso no despega). Índice: categoría 1 a 5. */
static const uint16_t kl_push[6][KC_CLASSES] = {
    {0, 0, 0, 0}, {150, 0, 0, 0}, {300, 250, 0, 0}, {500, 450, 250, 0}, {700, 650, 450, 200}, {1000, 900, 700, 450},
};
static const uint16_t kl_cap[6] = {0, 300, 600, 1200, 1800, 2600};
static const uint16_t kl_lift[6][KC_CLASSES] = {
    {0, 0, 0, 0}, {0, 0, 0, 0}, {0, 0, 0, 0}, {1200, 1200, 0, 0}, {1500, 1500, 1300, 0}, {1900, 1900, 1700, 1500},
};
static const uint8_t kl_cat_weight[5] = {35, 25, 20, 13, 7};  // sobre 100

static struct {
    bool verified;
    enum KlKind kind;
    uint8_t cat;
    int8_t wx, wy;              // hacia dónde empuja (sobre 10)
    uint32_t next_list, last_frame;
    bool shaking;
    uint32_t cars[1 + KL_CARS], peds[1 + KL_PEDS];
    unsigned car_count, ped_count;
    uint8_t car_class[KL_CARS];
} kl;

static void kl_check_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
    kl.verified = true;
#define KL_CHECK(name, address, hash) if (!exact_code(name, hash)) kl.verified = false;
    CLIMA_NATIVES(KL_CHECK)
#undef KL_CHECK
}

/* Ráfaga: 0 a 100, sube y baja cada KL_GUST_MS (diente de sierra suavizado a triángulo). */
static unsigned kl_gust(uint32_t time)
{
    const uint32_t t = time % KL_GUST_MS;
    return t < KL_GUST_MS / 2u ? t * 200u / KL_GUST_MS : 200u - t * 200u / KL_GUST_MS;
}

static void kl_stop(void)
{
    if (kl.shaking) CALL(KN_STOP_SHAKE, 1);
    kl.shaking = false;
    kl.kind = KK_NONE;
    kl.car_count = kl.ped_count = 0;
}

/* La clase de un vehículo según su modelo: moto, normal o grande (buses, camiones, tractomulas, maquinaria). */
static uint8_t kl_class_of(uint32_t car)
{
    const uint32_t model = CALL(CN_MODEL, car);
    if (CALL(KN_IS_BIKE, model)) return KC_MOTO;
    for (unsigned i = 0; i < sizeof job_bus_models / sizeof *job_bus_models; ++i) if (model == job_bus_models[i]) return KC_BIG;
    for (unsigned i = 0; i < sizeof job_tractor_models / sizeof *job_tractor_models; ++i) if (model == job_tractor_models[i]) return KC_BIG;
    for (unsigned i = 0; i < sizeof job_truck_models / sizeof *job_truck_models; ++i) if (model == job_truck_models[i]) return KC_BIG;
    for (unsigned i = 0; i < GAS_CARS; ++i) if (model == gas_cars[i].model && gas_cars[i].kind == GK_SLOW) return KC_BIG;
    return KC_CAR;
}

static void kl_lists(uint32_t ped)
{
    kl.cars[0] = KL_CARS;
    unsigned n = CALL(KN_NEARBY_CARS, ped, (uintptr_t)kl.cars);
    kl.car_count = n > KL_CARS ? KL_CARS : n;
    for (unsigned i = 0; i < kl.car_count; ++i) kl.car_class[i] = kl_class_of(kl.cars[1 + i]);
    kl.peds[0] = KL_PEDS;
    n = CALL(KN_NEARBY_PEDS, ped, (uintptr_t)kl.peds, UINT32_MAX);
    kl.ped_count = n > KL_PEDS ? KL_PEDS : n;
    // Tu carro también (la lista del juego no siempre lo trae).
    const uint32_t mine = CALL(CN_VEHICLE_IN, ped, 0);
    if (mine) {
        bool listed = false;
        for (unsigned i = 0; i < kl.car_count; ++i) listed = listed || kl.cars[1 + i] == mine;
        if (!listed) {
            if (kl.car_count == KL_CARS) --kl.car_count;
            kl.cars[1 + kl.car_count] = mine;
            kl.car_class[kl.car_count++] = kl_class_of(mine);
        }
    }
}

/* Le suma el viento a la velocidad de una cosa. push y lift en cm/s², dt en ms. */
static void kl_blow(uint32_t entity, unsigned push, unsigned cap, unsigned lift, uint32_t dt)
{
    if (!entity || !CALL(CN_EXISTS, entity) || CALL(CN_ENTITY_DEAD, entity)) return;
    uint32_t raw[3] = {0};
    invoke_with_result(KN_GET_VELOCITY, (uint32_t[]){entity}, 1, raw);
    int32_t v[3];
    for (unsigned i = 0; i < 3; ++i) v[i] = fuel_fixed(raw[i]) * 100 / 16;  // cm/s
    const int32_t wx = kl.wx, wy = kl.wy;
    const int32_t along = (v[0] * wx + v[1] * wy) / 10;
    bool changed = false;
    if (push && along < (int32_t)cap) {
        const int32_t dv = (int32_t)(push * dt / 1000u);
        v[0] += dv * wx / 10;
        v[1] += dv * wy / 10;
        changed = dv != 0;
    }
    if (lift && fuel_fixed(CALL(KN_HEIGHT, entity)) * 100 / 16 < KL_LIFT_MAX_CM) {
        v[2] += (int32_t)(lift * dt / 1000u);
        changed = true;
    }
    if (changed) CALL(KN_SET_VELOCITY, entity, metro_cm_bits(v[0]), metro_cm_bits(v[1]), metro_cm_bits(v[2]));
}

/* ramp: 0 a 100 de fuerza donde estás (la da el modelo). */
static void kl_storm_tick(uint32_t time, uint32_t ped, unsigned ramp)
{
    uint32_t dt = time - kl.last_frame;
    kl.last_frame = time;
    if (dt > 100u) dt = 100u;
    const unsigned gust = kl_gust(time);
    const unsigned cat = kl.cat;
    if (kl.kind == KK_HURRICANE && cat >= 4 && ramp >= 50u && !kl.shaking) {
        CALL(KN_SHAKE, (uintptr_t)"HAND_SHAKE", bits(cat >= 5 ? 0.6f : 0.3f));
        kl.shaking = true;
    } else if (kl.shaking && ramp < 40u) {
        CALL(KN_STOP_SHAKE, 1);
        kl.shaking = false;
    }

    // Empuje. La ráfaga va de la mitad al 150 % del empuje; lo más fuerte (más de 80) levanta.
    if ((int32_t)(time - kl.next_list) >= 0) {
        kl.next_list = time + KL_LIST_MS;
        kl_lists(ped);
    }
    const unsigned scale = ramp * (50u + gust) / 100u;  // 0 a 150
    const bool peak = gust > 80u && ramp >= 70u;
    const unsigned use_cat = kl.kind == KK_SAND ? 1u : cat;
    for (unsigned i = 0; i < kl.car_count; ++i) {
        const unsigned c = kl.car_class[i];
        kl_blow(kl.cars[1 + i], kl_push[use_cat][c] * scale / 100u, kl_cap[use_cat], peak ? kl_lift[use_cat][c] : 0u, dt);
    }
    // Gente (y tú, a pie): para que el viento la mueva tiene que estar tumbada. Arena: solo un empujoncito, sin tumbar.
    const uint32_t me = ped;
    for (unsigned i = 0; i <= kl.ped_count; ++i) {
        const uint32_t p = i < kl.ped_count ? kl.peds[1 + i] : me;
        if (!p || !CALL(CN_EXISTS, p) || CALL(CN_PED_DEAD, p, 1) || CALL(CN_VEHICLE_IN, p, 0)) continue;
        const unsigned push = kl_push[use_cat][KC_PED] * scale / 100u;
        if (!push) continue;
        const bool knock = kl.kind == KK_HURRICANE && use_cat >= (p == me ? 3u : 2u) && gust > 60u && ramp >= 50u;
        if (knock && !CALL(KN_IS_RAGDOLL, p)) CALL(KN_RAGDOLL, p, 2000, 3000, 0, 1, 1, 0);
        if (knock || kl.kind == KK_SAND || CALL(KN_IS_RAGDOLL, p))
            kl_blow(p, push, kl_cap[use_cat], peak && knock ? kl_lift[use_cat][KC_PED] : 0u, dt);
    }
}

/* active: el clima está mandando (no hay misión ni Los Santos Zombi). here: lo que se siente donde estás. */
static void kl_tick(uint32_t time, uint32_t ped, bool active, const AtmLocal *here)
{
    if (!kl.verified) return;
    unsigned ramp = 0;
    enum KlKind kind = KK_NONE;
    uint16_t dir = here->wind_dir;
    if (active && ped) {
        if (here->hurricane_cat && here->hurricane_force) {
            kind = KK_HURRICANE;
            ramp = here->hurricane_force;
            kl.cat = here->hurricane_cat;
            dir = here->hurricane_dir;
        } else if (here->sand > 100) {
            kind = KK_SAND;
            ramp = (unsigned)here->sand / 10u;
            kl.cat = 1;
        }
    }
    if (kind == KK_NONE) {
        if (kl.kind != KK_NONE) kl_stop();
        kl.last_frame = time;
        return;
    }
    kl.kind = kind;
    kl.wx = (int8_t)(atm_sin(dir) * 10 / 1024);
    kl.wy = (int8_t)(atm_cos(dir) * 10 / 1024);
    kl_storm_tick(time, ped, ramp > 100u ? 100u : ramp);
}

static void kl_reset(void)
{
    const bool verified = kl.verified;
    for (unsigned i = 0; i < sizeof kl; ++i) ((unsigned char *)&kl)[i] = 0;
    kl.verified = verified;
}
