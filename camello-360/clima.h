/*
 * Camello 360 V1.12: desastres naturales (prueba). Vienen solos, sin opción en el menú.
 *
 * Huracán (todo el mapa): de vez en cuando (unos 1 de cada 8 chequeos de 10 min, nunca en misión) llega uno de
 * categoría 1 a 5 al azar, con las mismas proporciones de la vida real (los 1 son los más comunes, los 5 los más raros).
 *   1. Alerta (1 min): el cielo se cierra y sube el viento.
 *   2. Huracán (3 a 5 min): lluvia o tormenta eléctrica, viento al máximo y ráfagas que empujan:
 *        cat. 1 solo mece a la gente; cat. 2 tumba gente y motos; cat. 3 arrastra carros y levanta motos;
 *        cat. 4 levanta carros en las ráfagas; cat. 5 levanta hasta buses y tractomulas (el SITP volador).
 *   3. Calma (1 min): baja el viento y el juego vuelve a su clima.
 * Tormenta de arena (solo en el desierto de Senora / Sandy Shores): a veces, si estás por allá y no hay huracán.
 * Niebla, viento fuerte y el modificador «camello_arena» si lo agregas a tu mod (si no existe, no pasa nada).
 * Saliendo del desierto se va. El empuje es poquito (no tumba a nadie).
 *
 * Empuje: se lee la velocidad de cada carro y persona cerca (las listas del juego alrededor tuyo) y se le suma la
 * del viento en centímetros por segundo; nada de coma flotante (los números van a bits con metro_cm_bits).
 */

#define CLIMA_NATIVES(X) \
    X(KN_WEATHER_NOW, 0x82d66208, 0x5a4730cc)    /* SET_WEATHER_TYPE_NOW_PERSIST */ \
    X(KN_WEATHER_OVERRIDE, 0x82d663a0, 0x5a4730cc) /* SET_OVERRIDE_WEATHER */ \
    X(KN_CLEAR_OVERRIDE, 0x82d50bf8, 0x75a6161c) /* CLEAR_OVERRIDE_WEATHER */ \
    X(KN_CLEAR_PERSIST, 0x82d50be8, 0xc6ced182)  /* CLEAR_WEATHER_TYPE_PERSIST */ \
    X(KN_WEATHER_OVERTIME, 0x82d662d0, 0xf5b79b47) /* SET_WEATHER_TYPE_OVERTIME_PERSIST */ \
    X(KN_WIND, 0x82d66550, 0xa146eca9)           /* SET_WIND */ \
    X(KN_WIND_SPEED, 0x82d66568, 0x01f0aa06)     /* SET_WIND_SPEED */ \
    X(KN_WIND_DIR, 0x82d665c0, 0xf76dfbd7)       /* SET_WIND_DIRECTION */ \
    X(KN_TC_SET, 0x82d5f1b8, 0xcc11125d)         /* SET_TIMECYCLE_MODIFIER */ \
    X(KN_TC_CLEAR, 0x82d4e6c0, 0x680497a5)       /* CLEAR_TIMECYCLE_MODIFIER */ \
    X(KN_TC_STRENGTH, 0x82d5f230, 0xee237c24)    /* SET_TIMECYCLE_MODIFIER_STRENGTH */ \
    X(KN_NEARBY_CARS, 0x82dd6228, 0x915915c0)    /* GET_PED_NEARBY_VEHICLES */ \
    X(KN_NEARBY_PEDS, 0x82dd6268, 0x915915c0)    /* GET_PED_NEARBY_PEDS */ \
    X(KN_RAGDOLL, 0x82dd4150, 0x1d80ea59)        /* SET_PED_TO_RAGDOLL */ \
    X(KN_IS_RAGDOLL, 0x82dd41e0, 0x61692fa9)     /* IS_PED_RAGDOLL */ \
    X(KN_LIGHTNING, 0x82d50c08, 0xdaba86b1)      /* FORCE_LIGHTNING_FLASH */ \
    X(KN_SHAKE, 0x82d594b0, 0x75c9041d)          /* SHAKE_GAMEPLAY_CAM */ \
    X(KN_STOP_SHAKE, 0x82d59570, 0xc44e23fe)     /* STOP_GAMEPLAY_CAM_SHAKING */ \
    X(KN_GET_VELOCITY, 0x82d778e0, 0xad568bd2)   /* GET_ENTITY_VELOCITY */ \
    X(KN_SET_VELOCITY, 0x82d78630, 0x088f2086)   /* SET_ENTITY_VELOCITY */ \
    X(KN_IS_BIKE, 0x82db9d20, 0xa5cf7df3)        /* IS_THIS_MODEL_A_BIKE */ \
    X(KN_HEIGHT, 0x82d775b0, 0x876f4e9c)         /* GET_ENTITY_HEIGHT_ABOVE_GROUND */ \
    X(KN_MISSION, 0x82d66020, 0x429155a2)        /* GET_MISSION_FLAG */

#define CLIMA_ADDRESS(name, address, hash) static const uint32_t name = address;
CLIMA_NATIVES(CLIMA_ADDRESS)
#undef CLIMA_ADDRESS

enum KlClass { KC_PED, KC_MOTO, KC_CAR, KC_BIG, KC_CLASSES };
enum KlStep { KS_IDLE, KS_WARN, KS_STORM, KS_CALM };
enum KlKind { KK_NONE, KK_HURRICANE, KK_SAND };

#ifdef KL_TEST  // versión de prueba: huracán al minuto y cada 7 min; arena cada minuto en el desierto
enum { KL_CHECK_MS = 420000, KL_FIRST_MS = 60000, KL_CHANCE = 1, KL_SAND_CHECK_MS = 60000, KL_SAND_CHANCE = 1 };
#else
enum {
    KL_CHECK_MS = 600000,       // cada 10 min se tira el dado del huracán
    KL_FIRST_MS = KL_CHECK_MS,
    KL_CHANCE = 8,              // 1 de cada 8
    KL_SAND_CHECK_MS = 300000,  // en el desierto, cada 5 min el de la arena
    KL_SAND_CHANCE = 5,
};
#endif
enum {
    KL_WARN_MS = 60000,
    KL_CALM_MS = 60000,
    KL_STORM_MIN_MS = 180000, KL_STORM_SPAN_MS = 120000,
    KL_SAND_MIN_MS = 150000, KL_SAND_SPAN_MS = 90000,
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

/* 8 direcciones: x, y (sobre 10) y el ángulo para el juego (radianes, constantes). */
static const int8_t kl_dir[8][2] = {{0, 10}, {7, 7}, {10, 0}, {7, -7}, {0, -10}, {-7, -7}, {-10, 0}, {-7, 7}};
static const float kl_dir_rad[8] = {0.0f, 0.785f, 1.571f, 2.356f, 3.142f, 3.927f, 4.712f, 5.498f};

static const char *const kl_weather_for[6] = {"", "RAIN", "RAIN", "THUNDER", "THUNDER", "THUNDER"};

static struct {
    bool verified;
    enum KlStep step;
    enum KlKind kind;
    uint8_t cat, dir;
    uint32_t since, length, next_check, next_sand_check, next_list, next_flash, next_turn, next_weather, last_frame;
    uint32_t seed;
    bool shaking, tc_on;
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

static uint32_t kl_rand(uint32_t span)
{
    kl.seed = kl.seed * 1103515245u + 12345u;
    return span ? (kl.seed >> 8) % span : 0;
}

/* Desierto de Senora, Sandy Shores y alrededores (caja aproximada, metros). */
static bool kl_in_desert(uint32_t ped)
{
    int32_t p[3];
    pas_position(ped, p);
    return p[0] > 200 && p[0] < 3000 && p[1] > 2400 && p[1] < 3700;
}

/* 0 a 100 de fuerza del desastre ahora mismo (sube en la alerta, baja en la calma). */
static unsigned kl_ramp(uint32_t time)
{
    const uint32_t t = time - kl.since;
    switch (kl.step) {
    case KS_WARN: return t * 100u / KL_WARN_MS / 2u;  // en la alerta llega a la mitad
    case KS_STORM: return t < 10000u ? 50u + t / 200u : 100u;
    case KS_CALM: return t >= KL_CALM_MS ? 0u : 100u - t * 100u / KL_CALM_MS;
    default: return 0;
    }
}

/* Ráfaga: 0 a 100, sube y baja cada KL_GUST_MS (diente de sierra suavizado a triángulo). */
static unsigned kl_gust(uint32_t time)
{
    const uint32_t t = time % KL_GUST_MS;
    return t < KL_GUST_MS / 2u ? t * 200u / KL_GUST_MS : 200u - t * 200u / KL_GUST_MS;
}

static void kl_weather(const char *name)
{
    CALL(KN_WEATHER_OVERRIDE, (uintptr_t)name);
    CALL(KN_WEATHER_NOW, (uintptr_t)name);
}

static void kl_stop_effects(void)
{
    if (kl.shaking) CALL(KN_STOP_SHAKE, 1);
    kl.shaking = false;
    if (kl.tc_on) CALL0(KN_TC_CLEAR);
    kl.tc_on = false;
}

/* Fin: el juego vuelve a su clima de siempre. */
static void kl_finish(void)
{
    kl_stop_effects();
    if (kl.step != KS_IDLE) {
        CALL0(KN_CLEAR_OVERRIDE);
        CALL0(KN_CLEAR_PERSIST);
        CALL(KN_WIND, 0);
    }
    kl.step = KS_IDLE;
    kl.kind = KK_NONE;
    kl.car_count = kl.ped_count = 0;
}

static void kl_begin(uint32_t time, enum KlKind kind)
{
    kl.kind = kind;
    kl.step = KS_WARN;
    kl.since = time;
    kl.dir = (uint8_t)kl_rand(8);
    kl.next_turn = time + 40000u;
    kl.next_flash = time + 20000u;
    kl.next_weather = time;
    static char line[96];
    unsigned n = 0;
    if (kind == KK_HURRICANE) {
        uint32_t r = kl_rand(100);
        unsigned c = 0;
        while (c < 4u && r >= kl_cat_weight[c]) r -= kl_cat_weight[c++];
        kl.cat = (uint8_t)(c + 1u);
        kl.length = KL_STORM_MIN_MS + kl_rand(KL_STORM_SPAN_MS);
        CALL(KN_WEATHER_OVERTIME, (uintptr_t)kl_weather_for[kl.cat], bits(45.0f));
        job_append(line, &n, sizeof line, "ALERTA: huracán categoría ");
        job_append_number(line, &n, sizeof line, kl.cat);
        job_append(line, &n, sizeof line, kl.cat >= 4 ? " en camino. ¡Busca refugio YA!" : " en camino. Busca refugio.");
    } else {
        kl.cat = 1;
        kl.length = KL_SAND_MIN_MS + kl_rand(KL_SAND_SPAN_MS);
        CALL(KN_WEATHER_OVERTIME, (uintptr_t)"FOGGY", bits(40.0f));
        job_append(line, &n, sizeof line, "Se viene una tormenta de arena en el desierto.");
    }
    job_notice(time, line);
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
    const int32_t wx = kl_dir[kl.dir][0], wy = kl_dir[kl.dir][1];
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

static void kl_storm_tick(uint32_t time, uint32_t ped)
{
    uint32_t dt = time - kl.last_frame;
    kl.last_frame = time;
    if (dt > 100u) dt = 100u;
    const unsigned ramp = kl_ramp(time), gust = kl_gust(time);
    const unsigned cat = kl.cat;

    // Clima y viento (cada medio segundo; en la alerta, el cambio lento ya lo pidió kl_begin).
    if ((int32_t)(time - kl.next_weather) >= 0) {
        kl.next_weather = time + 500u;
        if (kl.step == KS_STORM) kl_weather(kl.kind == KK_SAND ? "FOGGY" : kl_weather_for[cat]);
        // SET_WIND va de 0 a 1: en tabla para no calcular floats (0, 0,25, 0,5, 0,75, 1).
        static const float wind[5] = {0.0f, 0.25f, 0.5f, 0.75f, 1.0f};
        static const uint8_t cat_wind[6] = {0, 1, 2, 3, 4, 4};
        unsigned level = kl.kind == KK_SAND ? 3u : cat_wind[cat];
        level = level * ramp / 100u;
        CALL(KN_WIND, bits(wind[level > 4 ? 4 : level]));
        CALL(KN_WIND_DIR, bits(kl_dir_rad[kl.dir]));
        if (kl.kind == KK_SAND) {
            static const float strength[5] = {0.0f, 0.25f, 0.5f, 0.75f, 1.0f};
            if (!kl.tc_on) { CALL(KN_TC_SET, (uintptr_t)"camello_arena"); kl.tc_on = true; }
            CALL(KN_TC_STRENGTH, bits(strength[ramp * 4u / 100u]));
        }
    }
    if (kl.step == KS_STORM && (int32_t)(time - kl.next_turn) >= 0) {  // el viento va girando despacio
        kl.dir = (uint8_t)((kl.dir + (kl_rand(2) ? 1u : 7u)) % 8u);
        kl.next_turn = time + 40000u + kl_rand(20000);
    }
    if (kl.kind == KK_HURRICANE && cat >= 3 && kl.step == KS_STORM && (int32_t)(time - kl.next_flash) >= 0) {
        CALL0(KN_LIGHTNING);
        kl.next_flash = time + 5000u + kl_rand(10000);
    }
    if (kl.kind == KK_HURRICANE && cat >= 4 && kl.step == KS_STORM && !kl.shaking) {
        CALL(KN_SHAKE, (uintptr_t)"HAND_SHAKE", bits(cat >= 5 ? 0.6f : 0.3f));
        kl.shaking = true;
    }

    // Empuje. La ráfaga va de la mitad al 150 % del empuje; lo más fuerte (más de 80) levanta.
    if ((int32_t)(time - kl.next_list) >= 0) {
        kl.next_list = time + KL_LIST_MS;
        kl_lists(ped);
    }
    const unsigned scale = ramp * (50u + gust) / 100u;  // 0 a 150
    const bool peak = gust > 80u && kl.step == KS_STORM;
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
        const bool knock = kl.kind == KK_HURRICANE && use_cat >= (p == me ? 3u : 2u) && gust > 60u;
        if (knock && !CALL(KN_IS_RAGDOLL, p)) CALL(KN_RAGDOLL, p, 2000, 3000, 0, 1, 1, 0);
        if (knock || kl.kind == KK_SAND || CALL(KN_IS_RAGDOLL, p))
            kl_blow(p, push, kl_cap[use_cat], peak && knock ? kl_lift[use_cat][KC_PED] : 0u, dt);
    }
}

static void kl_tick(uint32_t time, uint32_t ped, bool paused)
{
    if (!kl.verified) return;
    if (!kl.seed) kl.seed = time | 1u;
    if (paused || !ped) {  // Los Santos Zombi cargado o sin personaje: nada de desastres
        if (kl.step != KS_IDLE) kl_finish();
        kl.last_frame = time;
        return;
    }
    if (!kl.next_check) { kl.next_check = time + KL_FIRST_MS; kl.next_sand_check = time + KL_SAND_CHECK_MS; }

    if (kl.step == KS_IDLE) {
        kl.last_frame = time;
        const bool mission = CALL0(KN_MISSION) != 0;
        if ((int32_t)(time - kl.next_check) >= 0) {
            kl.next_check = time + KL_CHECK_MS;
            if (!mission && kl_rand(KL_CHANCE) == 0) { kl_begin(time, KK_HURRICANE); return; }
        }
        if ((int32_t)(time - kl.next_sand_check) >= 0) {
            kl.next_sand_check = time + KL_SAND_CHECK_MS;
            if (!mission && kl_in_desert(ped) && kl_rand(KL_SAND_CHANCE) == 0) kl_begin(time, KK_SAND);
        }
        return;
    }

    const uint32_t t = time - kl.since;
    switch (kl.step) {
    case KS_WARN:
        if (t >= KL_WARN_MS) {
            kl.step = KS_STORM;
            kl.since = time;
            if (kl.kind == KK_HURRICANE) {
                static char line[64];
                unsigned n = 0;
                job_append(line, &n, sizeof line, "¡Llegó el huracán categoría ");
                job_append_number(line, &n, sizeof line, kl.cat);
                job_append(line, &n, sizeof line, "!");
                job_notice(time, line);
            }
        }
        break;
    case KS_STORM:
        // En misión o saliendo del desierto (la arena): a la calma de una vez.
        if (t >= kl.length || CALL0(KN_MISSION) || (kl.kind == KK_SAND && !kl_in_desert(ped))) {
            kl.step = KS_CALM;
            kl.since = time;
            kl_stop_effects();
            CALL(KN_WEATHER_OVERTIME, (uintptr_t)"CLEARING", bits(50.0f));
            job_notice(time, kl.kind == KK_HURRICANE ? "El huracán se está yendo." : "La tormenta de arena se está calmando.");
        }
        break;
    case KS_CALM:
        if (t >= KL_CALM_MS) { kl_finish(); return; }
        break;
    default:
        break;
    }
    if (kl.step != KS_IDLE) kl_storm_tick(time, ped);
}

static void kl_reset(void)
{
    const bool verified = kl.verified;
    const uint32_t seed = kl.seed;
    for (unsigned i = 0; i < sizeof kl; ++i) ((unsigned char *)&kl)[i] = 0;
    kl.verified = verified;
    kl.seed = seed;
}
