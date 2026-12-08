/*
 * Daño por piezas, compartido (Los Santos Zombi V2.57; Aether 360 lo puede heredar como la gasolina).
 *
 * Cada vehículo guarda la vida (0-1000) de sus piezas:
 *   internas: motor (la vida del motor del juego), radiador, batería, transmisión y tanque (la del juego);
 *   externas: 4 ruedas, 4 puertas, capó, baúl y ventanas.
 * De dónde sale el daño:
 *   - la abolladura medida en el punto de cada pieza (GET_VEHICLE_DEFORMATION_AT_POS sobre el hueso de la pieza);
 *   - lo que ya lleva el juego: puertas arrancadas, ruedas reventadas, ventanas rotas, vida del motor y del tanque;
 *   - los golpes al motor también reparten daño al radiador, la batería y la transmisión;
 *   - damage_hit(): golpes de quien llame (los zombis sobre el auto).
 * Efectos (solo en el vehículo que manejas):
 *   - radiador bajo: el motor se recalienta y pierde vida (humo); motor en cero: el auto muere;
 *   - batería baja: cuesta arrancar (varios intentos) y las luces parpadean; en cero no arranca;
 *   - transmisión baja: velocidad máxima limitada y tirones;
 *   - tanque dañado: gotea gasolina (DAMAGE_LEAK, si el que incluye tiene sistema de gasolina) y aviso de fuego;
 *   - rueda en cero: revienta y queda en el rin.
 * Mantener X dentro del vehículo: dibujo desde arriba con cada pieza en verde, amarillo o rojo, y la lista de las
 * piezas internas. A pie, con una pieza en las manos junto a la pieza mala: damage_repair_tick() (mantener X).
 *
 * Reparación de puertas, capó y baúl: TU0 no tiene cómo arreglar una sola. Se arregla el auto entero y en el mismo
 * fotograma (no se llega a dibujar) se vuelve a romper lo demás: puertas, ventanas, ruedas, vida del motor y del
 * tanque quedan exactas; las abolladuras se vuelven a hacer con golpes en los mismos puntos (forma parecida).
 *
 * Sin coma flotante (el plugin no la puede usar): todo en enteros y los decimales van como bits de float.
 *
 * Antes de incluir este archivo hay que tener:
 *   CALL(entrada, ...)                    llamada a un native que devuelve uint32_t
 *   DVEC(entrada, ...)                    llamada a un native que devuelve un vector (DamageVec)
 *   INPUT_GAMEPAD_X                       bit del botón X
 * Opcional: DAMAGE_LOG(formato, ...) para el registro; DAMAGE_LEAK(auto, diezmilésimas_de_tanque) para la gasolina
 * (se llama cada DAMAGE_SCAN_MS mientras el tanque esté dañado).
 */
#ifndef SHARED_DAMAGE_CORE_H
#define SHARED_DAMAGE_CORE_H

#include <stdbool.h>
#include <stdint.h>

#ifndef DAMAGE_LOG
#define DAMAGE_LOG(...) ((void)0)
#endif
#ifndef DAMAGE_LEAK
#define DAMAGE_LEAK(car, amount) ((void)(car), (void)(amount))
#endif
#define DAMAGE_FN static __attribute__((unused))
#ifndef DAMAGE_PTR
#define DAMAGE_PTR(pointer) ((uint32_t)(uintptr_t)(pointer))
#endif

typedef struct { uint32_t x, y, z; } DamageVec;

/* Natives de GTA V TU0 (dirección y firma FNV-1a de sus primeros 32 bytes). */
#define DAMAGE_NATIVES(X) \
    X(DN_VEHICLE_IN, 0x82dd1898, 0x3ca9b3c1) \
    X(DN_EXISTS, 0x82d5c598, 0x4bc43005) \
    X(DN_CLASS, 0x82df8878, 0x0b3ab005) \
    X(DN_MODEL, 0x82d8a300, 0x2ada5d55) \
    X(DN_DEFORMATION, 0x82df67d8, 0x33983abe) \
    X(DN_ENGINE_HEALTH, 0x82df6458, 0x27ad203b) \
    X(DN_SET_ENGINE_HEALTH, 0x82df6498, 0xccf0021e) \
    X(DN_TANK_HEALTH, 0x82df6508, 0x9bb0156e) \
    X(DN_SET_TANK_HEALTH, 0x82df6548, 0xccf0021e) \
    X(DN_FIXED, 0x82df5ee8, 0x16d6f21a) \
    X(DN_TYRE_FIXED, 0x82df4ed8, 0xc1848dd2) \
    X(DN_TYRE_BURST, 0x82df4ab0, 0xc12de5c8) \
    X(DN_IS_TYRE_BURST, 0x82df4890, 0xf663ad25) \
    X(DN_DOOR_DAMAGED, 0x82df5cb8, 0x915915c0) \
    X(DN_DOOR_BROKEN, 0x82df59b8, 0x0decc6fe) \
    X(DN_WINDOW_INTACT, 0x82df68c0, 0x915915c0) \
    X(DN_SMASH_WINDOW, 0x82df4bf0, 0x2a7c1194) \
    X(DN_SET_DAMAGE, 0x82df6430, 0x9834cd8b) \
    X(DN_MAX_SPEED, 0x82d784e0, 0x60bf52cf) \
    X(DN_ENGINE_ON, 0x82df5820, 0x1c9f88fa) \
    X(DN_ENGINE_RUNNING, 0x82df7ee0, 0x094c230d) \
    X(DN_ON_FIRE, 0x82d799f0, 0xca7db9da) \
    X(DN_LIGHTS, 0x82df4c30, 0x62c6040c) \
    X(DN_UNDRIVEABLE, 0x82df5850, 0x2befb707) \
    X(DN_BONE_INDEX, 0x82d78060, 0x915915c0) \
    X(DN_BONE_POSITION, 0x82d77938, 0xad568bd2) \
    X(DN_WORLD_TO_LOCAL, 0x82d77600, 0x33983abe) \
    X(DN_DRIVER, 0x82df47c8, 0x915915c0) \
    X(DN_DISABLE_CONTROL, 0x82dad120, 0x9c06c745) \
    X(DN_RECT, 0x82d7bcb8, 0xba7f525c) \
    X(DN_TEXT_BEGIN, 0x82d60c00, 0xfc5336a9) \
    X(DN_TEXT_END, 0x82d60c10, 0xc71d1316) \
    X(DN_TEXT_SCALE, 0x82d615e8, 0x690be2ac) \
    X(DN_TEXT_COLOUR, 0x82d7d078, 0xac565502) \
    X(DN_TEXT_FONT, 0x82d616b8, 0xc6d99d9a) \
    X(DN_TEXT_ADD, 0x82d60e40, 0x09c69394) \
    X(DN_HELP_BEGIN, 0x82d60cd0, 0x4046b858) \
    X(DN_HELP_END, 0x82d60ce0, 0x3538d4a1)

#define DAMAGE_ADDRESS(name, address, hash) static const uint32_t name = address;
DAMAGE_NATIVES(DAMAGE_ADDRESS)
#undef DAMAGE_ADDRESS

DAMAGE_FN bool damage_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
#define DAMAGE_CHECK(name, address, hash) if (!exact_code(name, hash)) return false;
    DAMAGE_NATIVES(DAMAGE_CHECK)
#undef DAMAGE_CHECK
    return true;
}

enum DamagePart {
    DP_ENGINE, DP_RADIATOR, DP_BATTERY, DP_TRANSMISSION, DP_TANK,
    DP_WHEEL_LF, DP_WHEEL_RF, DP_WHEEL_LR, DP_WHEEL_RR,
    DP_DOOR_FL, DP_DOOR_FR, DP_DOOR_RL, DP_DOOR_RR, DP_HOOD, DP_TRUNK, DP_WINDOWS,
    DP_COUNT
};
enum {
    DAMAGE_FULL = 1000, DAMAGE_SLOTS = 16, DAMAGE_GREEN = 600, DAMAGE_YELLOW = 250,
    DAMAGE_SCAN_MS = 250, DAMAGE_SHOW_MS = 350, DAMAGE_REPAIR_MS = 1500, DAMAGE_PROBES = 13,
    DAMAGE_MISSING = 0xFFFF,  // la pieza no existe en este vehículo (sin puertas traseras, sin capó...)
};
/* Puntos de medida (huesos del vehículo). Las piezas sin hueso propio usan otro. */
enum { PR_BUMPER_F, PR_ENGINE, PR_TANK, PR_BUMPER_R, PR_WHEEL_LF, PR_WHEEL_RF, PR_WHEEL_LR, PR_WHEEL_RR,
       PR_DOOR_FL, PR_DOOR_FR, PR_DOOR_RL, PR_DOOR_RR, PR_BONNET };
static const char *const damage_bones[DAMAGE_PROBES] = {
    "bumper_f", "engine", "petroltank", "bumper_r", "wheel_lf", "wheel_rf", "wheel_lr", "wheel_rr",
    "door_dside_f", "door_pside_f", "door_dside_r", "door_pside_r", "bonnet",
};
static const char *const damage_names[DP_COUNT] = {
    "Motor", "Radiador", "Batería", "Transmisión", "Tanque", "Rueda del. izq.", "Rueda del. der.",
    "Rueda tras. izq.", "Rueda tras. der.", "Puerta del. izq.", "Puerta del. der.", "Puerta tras. izq.",
    "Puerta tras. der.", "Capó", "Baúl", "Ventanas",
};
/* Hueso de cada pieza externa y número de rueda o puerta del juego (-1: ninguno). */
static const int8_t damage_probe_of[DP_COUNT] = {
    -1, PR_BUMPER_F, PR_ENGINE, -1, PR_TANK, PR_WHEEL_LF, PR_WHEEL_RF, PR_WHEEL_LR, PR_WHEEL_RR,
    PR_DOOR_FL, PR_DOOR_FR, PR_DOOR_RL, PR_DOOR_RR, PR_BONNET, PR_BUMPER_R, -1,
};
static const int8_t damage_game_index[DP_COUNT] = {
    -1, -1, -1, -1, -1, 0, 1, 4, 5, 0, 1, 2, 3, 4, 5, -1,
};

typedef struct {
    uint32_t car, model;
    uint16_t health[DP_COUNT];
    DamageVec probe[DAMAGE_PROBES];
    uint16_t probe_ok;          // bit por punto con hueso
    int32_t last_engine;        // vida del motor del juego en la última lectura
    uint8_t windows_total;
} DamageCar;

static struct {
    bool configured, enabled, showing, fire_told, wheel_knock, driving;
    DamageCar slot[DAMAGE_SLOTS];
    unsigned cursor;
    uint32_t seed, now, current, next_scan, x_since, x_held_car;
    /* batería: arranque */
    uint32_t crank_car, crank_until, next_flicker;
    bool cranking, crank_fails, lights_off, jerk_off;
    /* transmisión */
    uint32_t speed_capped;
    /* reparación */
    uint32_t repair_car, repair_since;
    int repair_part;
    uint32_t next_prompt;
} damage;

/* ---------------------------------------------------------------- utilidades sin coma flotante */

DAMAGE_FN uint32_t damage_f(float value)
{
    union { float real; uint32_t raw; } u = { .real = value };
    return u.raw;
}

DAMAGE_FN uint32_t damage_int_f(int value)
{
    if (!value) return 0;
    uint32_t sign = value < 0 ? UINT32_C(0x80000000) : 0;
    uint32_t magnitude = value < 0 ? (uint32_t)-value : (uint32_t)value;
    unsigned exponent = 31u - (unsigned)__builtin_clz(magnitude);
    uint32_t mantissa = exponent <= 23 ? magnitude << (23 - exponent) : magnitude >> (exponent - 23);
    return sign | ((127u + exponent) << 23) | (mantissa & 0x7fffffu);
}

/* Bits de float multiplicados por 2^scale y truncados a entero (scale 0: parte entera; 10: milésimas de metro). */
DAMAGE_FN int32_t damage_scaled(uint32_t raw, int scale)
{
    int shift = (int)((raw >> 23) & 255u) - 127 + scale - 23;
    if (shift < -24) return 0;
    if (shift > 7) shift = 7;
    uint32_t mantissa = (raw & 0x7fffffu) | 0x800000u;
    int32_t value = shift >= 0 ? (int32_t)(mantissa << shift) : (int32_t)(mantissa >> -shift);
    return raw >> 31 ? -value : value;
}

DAMAGE_FN int32_t damage_abs(int32_t v) { return v < 0 ? -v : v; }

DAMAGE_FN unsigned damage_random(unsigned bound)
{
    uint32_t v = damage.seed;
    v ^= v << 13; v ^= v >> 17; v ^= v << 5;
    damage.seed = v;
    return v % bound;
}

DAMAGE_FN void damage_append(char *text, unsigned *n, unsigned size, const char *add)
{
    while (*add && *n + 1 < size) text[(*n)++] = *add++;
    text[*n] = 0;
}

DAMAGE_FN void damage_append_number(char *text, unsigned *n, unsigned size, unsigned value)
{
    char reversed[12];
    unsigned count = 0;
    do { reversed[count++] = (char)('0' + value % 10u); value /= 10u; } while (value && count < 11);
    while (count && *n + 1 < size) text[(*n)++] = reversed[--count];
    text[*n] = 0;
}

DAMAGE_FN void damage_help(const char *text, bool notice)
{
    CALL(DN_HELP_BEGIN, DAMAGE_PTR("STRING"));
    CALL(DN_TEXT_ADD, DAMAGE_PTR(text));
    CALL(DN_HELP_END, 0, 0, notice ? 1 : 0, notice ? UINT32_MAX : 180);
}

DAMAGE_FN bool damage_due(uint32_t when) { return (int32_t)(damage.now - when) >= 0; }

/* ---------------------------------------------------------------- vehículos y medidas */

DAMAGE_FN void damage_reset(void)
{
    for (unsigned i = 0; i < sizeof damage; ++i) ((unsigned char *)&damage)[i] = 0;
    damage.configured = damage.enabled = true;
    damage.seed = UINT32_C(0x2545f491);
    damage.repair_part = -1;
}

DAMAGE_FN bool damage_supported(uint32_t car)
{
    switch (CALL(DN_CLASS, car)) {
    case 8: case 13: case 14: case 15: case 16: case 21: return false;  // motos, bicis, barcos, aires, trenes
    default: return true;
    }
}

DAMAGE_FN bool damage_is_truck(uint32_t car)
{
    unsigned c = CALL(DN_CLASS, car);
    return c == 10 || c == 17 || c == 20;  // industriales, servicio, comerciales
}

/* Abolladura en un punto local, en milésimas de metro (suma de los tres ejes). */
DAMAGE_FN int32_t damage_dent(uint32_t car, const DamageVec *at)
{
    DamageVec d = DVEC(DN_DEFORMATION, car, at->x, at->y, at->z);
    return damage_abs(damage_scaled(d.x, 10)) + damage_abs(damage_scaled(d.y, 10)) + damage_abs(damage_scaled(d.z, 10));
}

DAMAGE_FN unsigned damage_windows_intact(uint32_t car, unsigned *total)
{
    unsigned intact = 0;
    *total = 0;
    static const uint8_t windows[] = {0, 1, 2, 3, 6, 7};  // laterales, parabrisas y trasero
    for (unsigned i = 0; i < sizeof windows; ++i) {
        ++*total;
        if (CALL(DN_WINDOW_INTACT, car, windows[i])) ++intact;
    }
    return intact;
}

DAMAGE_FN void damage_find_probes(DamageCar *s)
{
    s->probe_ok = 0;
    for (unsigned p = 0; p < DAMAGE_PROBES; ++p) {
        int32_t bone = (int32_t)CALL(DN_BONE_INDEX, s->car, DAMAGE_PTR(damage_bones[p]));
        if (bone < 0) continue;
        DamageVec world = DVEC(DN_BONE_POSITION, s->car, (uint32_t)bone);
        s->probe[p] = DVEC(DN_WORLD_TO_LOCAL, s->car, world.x, world.y, world.z);
        s->probe_ok |= (uint16_t)(1u << p);
    }
}

DAMAGE_FN DamageCar *damage_slot(uint32_t car, bool create)
{
    if (!car) return 0;
    uint32_t model = CALL(DN_MODEL, car);
    for (unsigned i = 0; i < DAMAGE_SLOTS; ++i)
        if (damage.slot[i].car == car && damage.slot[i].model == model) return &damage.slot[i];
    if (!create || !damage_supported(car)) return 0;
    unsigned free_slot = DAMAGE_SLOTS;
    for (unsigned i = 0; i < DAMAGE_SLOTS && free_slot == DAMAGE_SLOTS; ++i)
        if (!damage.slot[i].car || !CALL(DN_EXISTS, damage.slot[i].car)) free_slot = i;
    if (free_slot == DAMAGE_SLOTS) free_slot = damage.cursor++ % DAMAGE_SLOTS;
    DamageCar *s = &damage.slot[free_slot];
    for (unsigned i = 0; i < sizeof *s; ++i) ((unsigned char *)s)[i] = 0;
    s->car = car;
    s->model = model;
    damage_find_probes(s);
    for (unsigned p = 0; p < DP_COUNT; ++p) {
        int probe = damage_probe_of[p];
        bool missing = probe >= 0 && probe != PR_BUMPER_F && probe != PR_BUMPER_R && probe != PR_TANK &&
                       probe != PR_ENGINE && !(s->probe_ok & (1u << probe));
        s->health[p] = missing ? DAMAGE_MISSING : DAMAGE_FULL;
    }
    // Los autos abandonados del apocalipsis ya traen desgaste por dentro.
    s->health[DP_RADIATOR] = (uint16_t)(550 + damage_random(451));
    s->health[DP_BATTERY] = (uint16_t)(450 + damage_random(551));
    s->health[DP_TRANSMISSION] = (uint16_t)(650 + damage_random(351));
    s->last_engine = damage_scaled(CALL(DN_ENGINE_HEALTH, car), 0);
    DAMAGE_LOG("danio: auto %08X nuevo, puntos %04X, radiador %u bateria %u transmision %u", (unsigned)car,
               (unsigned)s->probe_ok, s->health[DP_RADIATOR], s->health[DP_BATTERY], s->health[DP_TRANSMISSION]);
    return s;
}

DAMAGE_FN void damage_lower(DamageCar *s, int part, int32_t to)
{
    if (s->health[part] == DAMAGE_MISSING) return;
    if (to < 0) to = 0;
    if (to < s->health[part]) s->health[part] = (uint16_t)to;
}

/* Golpe a una pieza desde fuera (zombis encima, etc.). */
DAMAGE_FN void damage_hit(uint32_t car, int part, unsigned amount)
{
    DamageCar *s = damage_slot(car, true);
    if (!s || part < 0 || part >= DP_COUNT) return;
    damage_lower(s, part, (int32_t)s->health[part] - (int32_t)amount);
}

/* Lee el estado del juego y baja la vida de las piezas (nunca sube sola). */
DAMAGE_FN void damage_scan(DamageCar *s)
{
    uint32_t car = s->car;
    for (unsigned p = 0; p < DP_COUNT; ++p) {
        int probe = damage_probe_of[p];
        if (probe < 0 || !(s->probe_ok & (1u << probe))) continue;
        damage_lower(s, (int)p, DAMAGE_FULL - damage_dent(car, &s->probe[probe]) * 4);  // 25 cm: en cero
    }
    // Capó: también los golpes en el parachoques (el hueso del capó está en la bisagra).
    if (s->probe_ok & (1u << PR_BUMPER_F)) damage_lower(s, DP_HOOD, DAMAGE_FULL - damage_dent(car, &s->probe[PR_BUMPER_F]) * 3);
    for (unsigned w = 0; w < 4; ++w) {
        if (s->health[DP_WHEEL_LF + w] == DAMAGE_MISSING) continue;
        if (CALL(DN_IS_TYRE_BURST, car, (uint32_t)damage_game_index[DP_WHEEL_LF + w], 0))
            damage_lower(s, (int)(DP_WHEEL_LF + w), 150);
    }
    for (unsigned d = 0; d < 6; ++d) {
        int part = d < 4 ? (int)(DP_DOOR_FL + d) : (d == 4 ? DP_HOOD : DP_TRUNK);
        if (s->health[part] != DAMAGE_MISSING && CALL(DN_DOOR_DAMAGED, car, d)) s->health[part] = 0;  // arrancada
    }
    unsigned total;
    unsigned intact = damage_windows_intact(car, &total);
    s->windows_total = (uint8_t)total;
    damage_lower(s, DP_WINDOWS, (int32_t)(intact * DAMAGE_FULL / (total ? total : 1)));
    int32_t engine = damage_scaled(CALL(DN_ENGINE_HEALTH, car), 0);
    if (engine < s->last_engine) {
        int32_t drop = s->last_engine - engine;
        damage_lower(s, DP_RADIATOR, (int32_t)s->health[DP_RADIATOR] - drop * 3 / 4);
        damage_lower(s, DP_BATTERY, (int32_t)s->health[DP_BATTERY] - drop / 3);
        damage_lower(s, DP_TRANSMISSION, (int32_t)s->health[DP_TRANSMISSION] - drop / 4);
    }
    s->last_engine = engine;
    s->health[DP_ENGINE] = (uint16_t)(engine < 0 ? 0 : engine > DAMAGE_FULL ? DAMAGE_FULL : engine);
    int32_t tank = damage_scaled(CALL(DN_TANK_HEALTH, car), 0);
    s->health[DP_TANK] = (uint16_t)(tank < 0 ? 0 : tank > DAMAGE_FULL ? DAMAGE_FULL : tank);
    // Rueda sin vida: revienta y queda en el rin. Con wheel_knock (prueba), además un golpe fuerte en su punto
    // por si el juego la suelta, como en los choques fuertes.
    for (unsigned w = 0; w < 4; ++w) {
        int part = (int)(DP_WHEEL_LF + w);
        if (s->health[part] != 0) continue;
        uint32_t index = (uint32_t)damage_game_index[part];
        if (!CALL(DN_IS_TYRE_BURST, car, index, 1)) {
            CALL(DN_TYRE_BURST, car, index, 1, damage_f(1000.0f));
            DAMAGE_LOG("danio: rueda %u sin vida, queda en el rin", w);
            if (damage.wheel_knock && (s->probe_ok & (1u << (PR_WHEEL_LF + w)))) {
                const DamageVec *at = &s->probe[PR_WHEEL_LF + w];
                CALL(DN_SET_DAMAGE, car, at->x, at->y, at->z, damage_f(1500.0f), damage_f(0.35f), 1);
            }
        }
    }
}

DAMAGE_FN unsigned damage_color(unsigned health, unsigned *r, unsigned *g, unsigned *b)
{
    if (health == DAMAGE_MISSING) { *r = 90; *g = 90; *b = 90; return 0; }
    if (health >= DAMAGE_GREEN) { *r = 70; *g = 200; *b = 90; return 2; }
    if (health >= DAMAGE_YELLOW) { *r = 240; *g = 200; *b = 60; return 1; }
    *r = 230; *g = 60; *b = 60;
    return 0;
}

/* ---------------------------------------------------------------- efectos en el auto que manejas */

/* Cada escaneo (DAMAGE_SCAN_MS): lo que va despacio. */
DAMAGE_FN void damage_effects_scan(DamageCar *s, bool driver)
{
    uint32_t car = s->car;
    bool running = CALL(DN_ENGINE_RUNNING, car) != 0;
    // Motor en cero: el auto muere.
    if (s->health[DP_ENGINE] == 0 && s->last_engine <= 0) {
        CALL(DN_ENGINE_ON, car, 0, 1);
        CALL(DN_UNDRIVEABLE, car, 1);
    }
    // Radiador: recalienta y el motor pierde vida (humo). Rojo: de 1000 a 150 en unos 35 s; amarillo, en 2 min.
    if (running && s->health[DP_RADIATOR] < 400 && s->last_engine > 150) {
        int32_t loss = s->health[DP_RADIATOR] < DAMAGE_YELLOW ? 6 : 2;
        int32_t engine = s->last_engine - loss;
        CALL(DN_SET_ENGINE_HEALTH, car, damage_int_f(engine));
        s->last_engine = engine;  // pérdida propia: no reparte más daño
        s->health[DP_ENGINE] = (uint16_t)engine;
    }
    // Tanque: gotea y se descuenta de la gasolina. Rojo: un tanque lleno se vacía en ~3 min; amarillo, en ~10.
    if (s->health[DP_TANK] < DAMAGE_GREEN) DAMAGE_LEAK(car, s->health[DP_TANK] < DAMAGE_YELLOW ? 14u : 4u);
    if (CALL(DN_ON_FIRE, car)) {
        if (!damage.fire_told && driver) {
            damage.fire_told = true;
            damage_help("¡Fuego en el auto! ¡Bájate!", true);
        }
    } else {
        damage.fire_told = false;
    }
    if (!driver) return;
    // Transmisión: velocidad máxima limitada.
    unsigned gearbox = s->health[DP_TRANSMISSION];
    uint32_t cap = gearbox >= DAMAGE_GREEN ? 0 : gearbox >= DAMAGE_YELLOW ? 28 : gearbox ? 15 : 6;  // m/s
    if (cap != damage.speed_capped) {
        CALL(DN_MAX_SPEED, car, damage_int_f(cap ? (int)cap : 500));
        damage.speed_capped = cap;
    }
}

/* Cada fotograma, solo si manejas: batería (arranque y luces) y tirones de la transmisión. */
DAMAGE_FN void damage_effects_frame(DamageCar *s)
{
    uint32_t car = s->car;
    // Batería: al subirte, el motor tarda en arrancar (y a veces no arranca); en cero, nunca.
    unsigned battery = s->health[DP_BATTERY];
    if (damage.crank_car != car) {
        damage.crank_car = car;
        damage.cranking = battery < DAMAGE_GREEN && !CALL(DN_ENGINE_RUNNING, car);  // si ya anda, no se apaga
        damage.crank_fails = battery < DAMAGE_YELLOW && damage_random(3) != 0;
        damage.crank_until = damage.now + (battery < DAMAGE_YELLOW ? 2500u + damage_random(2000) : 900u + damage_random(900));
        if (damage.cranking) damage_help(battery == 0 ? "La batería está muerta: el motor no arranca." :
                                         "La batería no da: intentando arrancar...", true);
    }
    if (battery == 0) {
        CALL(DN_ENGINE_ON, car, 0, 1);
    } else if (damage.cranking) {
        CALL(DN_ENGINE_ON, car, 0, 1);
        if (damage_due(damage.crank_until)) {
            if (damage.crank_fails) {
                damage.crank_fails = damage_random(3) == 0;  // otro intento
                damage.crank_until = damage.now + 2000u + damage_random(1500);
                damage_help("No arrancó. Otro intento...", true);
            } else {
                damage.cranking = false;
                CALL(DN_ENGINE_ON, car, 1, 0);
            }
        }
    }
    if (battery < DAMAGE_YELLOW && damage_due(damage.next_flicker)) {
        damage.lights_off = !damage.lights_off && damage_random(2) == 0;
        CALL(DN_LIGHTS, car, damage.lights_off ? 1u : 0u);  // 1: apagadas, 0: normal
        damage.next_flicker = damage.now + 150u + damage_random(500);
    } else if (battery >= DAMAGE_YELLOW && damage.lights_off) {
        damage.lights_off = false;
        CALL(DN_LIGHTS, car, 0);
    }
    // Transmisión en rojo: tirones (el motor se corta un instante cada ~3 s).
    if (s->health[DP_TRANSMISSION] < DAMAGE_YELLOW && battery && !damage.cranking) {
        bool off = (damage.now % 3100u) < 180u;
        if (off != damage.jerk_off) {
            damage.jerk_off = off;
            CALL(DN_ENGINE_ON, car, off ? 0u : 1u, 1);
        }
    }
}

/* Deja el auto que manejabas como el juego lo tenía (al bajarte o al pausar). */
DAMAGE_FN void damage_release(void)
{
    uint32_t car = damage.current;
    if (car && CALL(DN_EXISTS, car)) {
        if (damage.speed_capped) CALL(DN_MAX_SPEED, car, damage_int_f(500));
        if (damage.lights_off) CALL(DN_LIGHTS, car, 0);
        if (damage.jerk_off) CALL(DN_ENGINE_ON, car, 1, 1);
    }
    damage.current = 0;
    damage.speed_capped = 0;
    damage.lights_off = damage.jerk_off = damage.driving = false;
    damage.crank_car = 0;
    damage.x_since = 0;
    damage.showing = false;
}

/* ---------------------------------------------------------------- el dibujo (mantener X dentro) */

/* Bits de float de m/1000 (0 <= m), sin coma flotante: división larga bit a bit. */
DAMAGE_FN uint32_t damage_milli(unsigned m)
{
    if (!m) return 0;
    int exponent = 0;
    uint32_t rem = m;
    while (rem < 1000u) { rem <<= 1; --exponent; }
    while (rem >= 2000u) { rem = (rem + 1u) >> 1; ++exponent; }
    rem -= 1000u;  // bit implícito
    uint32_t mantissa = 0;
    for (unsigned i = 0; i < 23; ++i) {
        rem <<= 1;
        mantissa <<= 1;
        if (rem >= 1000u) { rem -= 1000u; mantissa |= 1u; }
    }
    return ((uint32_t)(127 + exponent) << 23) | mantissa;
}

/* Rectángulo de una pieza; posiciones y tamaños en milésimas de pantalla. */
DAMAGE_FN void damage_rect(unsigned x, unsigned y, unsigned w, unsigned h, unsigned health)
{
    unsigned r, g, b;
    damage_color(health, &r, &g, &b);
    CALL(DN_RECT, damage_milli(x), damage_milli(y), damage_milli(w), damage_milli(h), r, g, b,
         health == DAMAGE_MISSING ? 120u : 235u, 0);
}

DAMAGE_FN void damage_label(unsigned x, unsigned y, const char *text, unsigned health)
{
    unsigned r, g, b;
    damage_color(health, &r, &g, &b);
    CALL(DN_TEXT_FONT, 0);
    CALL(DN_TEXT_SCALE, damage_milli(300), damage_milli(300));
    CALL(DN_TEXT_COLOUR, r, g, b, 255);
    CALL(DN_TEXT_BEGIN, DAMAGE_PTR("STRING"));
    CALL(DN_TEXT_ADD, DAMAGE_PTR(text));
    CALL(DN_TEXT_END, damage_milli(x), damage_milli(y), 0);
}

DAMAGE_FN void damage_draw(const DamageCar *s, bool truck)
{
    const uint16_t *h = s->health;
    // Vista desde arriba, el frente arriba. Los camiones salen más largos y con un eje más.
    const unsigned top = truck ? 250 : 310, len = truck ? 460 : 340;
    damage_rect(800, 500, 300, truck ? 560 : 440, DAMAGE_MISSING);              // fondo
    CALL(DN_RECT, damage_milli(730), damage_milli(top + len / 2), damage_milli(70), damage_milli(len), 40, 40, 40, 235, 0);
    damage_rect(730, top + 30, 60, 50, h[DP_HOOD]);
    damage_rect(730, top + 70, 55, 14, h[DP_WINDOWS]);                          // parabrisas
    const unsigned door1 = top + 115, door2 = top + (truck ? 165 : 175);
    damage_rect(693, door1, 8, 55, h[DP_DOOR_FL]);
    damage_rect(767, door1, 8, 55, h[DP_DOOR_FR]);
    damage_rect(693, door2, 8, 55, h[DP_DOOR_RL]);
    damage_rect(767, door2, 8, 55, h[DP_DOOR_RR]);
    const unsigned rear = top + len - 35;
    damage_rect(730, rear, 60, 40, h[DP_TRUNK]);
    const unsigned wf = top + 45, wr = rear - 10;
    damage_rect(680, wf, 14, 45, h[DP_WHEEL_LF]);
    damage_rect(780, wf, 14, 45, h[DP_WHEEL_RF]);
    damage_rect(680, wr, 14, 45, h[DP_WHEEL_LR]);
    damage_rect(780, wr, 14, 45, h[DP_WHEEL_RR]);
    if (truck) {
        damage_rect(680, wr - 60, 14, 45, h[DP_WHEEL_LR]);
        damage_rect(780, wr - 60, 14, 45, h[DP_WHEEL_RR]);
    }
    // Lista de las piezas internas, con su porcentaje.
    static const int list[] = {DP_ENGINE, DP_RADIATOR, DP_BATTERY, DP_TRANSMISSION, DP_TANK, DP_WINDOWS};
    for (unsigned i = 0; i < 6; ++i) {
        char text[48];
        unsigned n = 0;
        unsigned health = h[list[i]];
        damage_append(text, &n, sizeof text, damage_names[list[i]]);
        damage_append(text, &n, sizeof text, " ");
        damage_append_number(text, &n, sizeof text, health == DAMAGE_MISSING ? 0 : health / 10u);
        damage_append(text, &n, sizeof text, " %");
        damage_label(830, 320 + 40 * i + (i == 5 ? 10 : 0), text, health);
    }
}

/* ---------------------------------------------------------------- reparación */

/* Arregla solo una pieza: el auto entero y, en el mismo fotograma, se vuelve a romper lo demás. */
DAMAGE_FN void damage_fix_only(DamageCar *s, int part)
{
    uint32_t car = s->car;
    bool door_gone[6], tyre_burst[8], tyre_rim[8], window_ok[8];
    int32_t dent[DAMAGE_PROBES];
    for (unsigned d = 0; d < 6; ++d) door_gone[d] = CALL(DN_DOOR_DAMAGED, car, d) != 0;
    for (unsigned w = 0; w < 8; ++w) {
        tyre_burst[w] = CALL(DN_IS_TYRE_BURST, car, w, 0) != 0;
        tyre_rim[w] = CALL(DN_IS_TYRE_BURST, car, w, 1) != 0;
        window_ok[w] = CALL(DN_WINDOW_INTACT, car, w) != 0;
    }
    for (unsigned p = 0; p < DAMAGE_PROBES; ++p)
        dent[p] = (s->probe_ok & (1u << p)) ? damage_dent(car, &s->probe[p]) : 0;
    uint32_t engine = CALL(DN_ENGINE_HEALTH, car), tank = CALL(DN_TANK_HEALTH, car);
    int fixed_door = damage_game_index[part] >= 0 && part >= DP_DOOR_FL ? damage_game_index[part] : -1;
    int fixed_probe = damage_probe_of[part];

    CALL(DN_FIXED, car);

    for (unsigned d = 0; d < 6; ++d)
        if (door_gone[d] && (int)d != fixed_door) CALL(DN_DOOR_BROKEN, car, d, 1);
    for (unsigned w = 0; w < 8; ++w) {
        if (tyre_burst[w]) CALL(DN_TYRE_BURST, car, w, tyre_rim[w] ? 1u : 0u, damage_f(1000.0f));
        if (!window_ok[w]) CALL(DN_SMASH_WINDOW, car, w);
    }
    CALL(DN_SET_ENGINE_HEALTH, car, engine);
    CALL(DN_SET_TANK_HEALTH, car, tank);
    for (unsigned p = 0; p < DAMAGE_PROBES; ++p) {
        if ((int)p == fixed_probe || dent[p] < 20) continue;
        if (part == DP_HOOD && p == PR_BUMPER_F) continue;
        if (part == DP_TRUNK && p == PR_BUMPER_R) continue;
        // Golpe en el mismo punto: más fuerte cuanto más hundido estaba (ajustar en la consola con el registro).
        CALL(DN_SET_DAMAGE, car, s->probe[p].x, s->probe[p].y, s->probe[p].z, damage_int_f(dent[p] * 6), damage_f(0.4f), 1);
    }
    DAMAGE_LOG("danio: arreglada solo la pieza %d (truco del arreglo completo)", part);
}

DAMAGE_FN void damage_repair(DamageCar *s, int part)
{
    if (part >= DP_WHEEL_LF && part <= DP_WHEEL_RR) {
        CALL(DN_TYRE_FIXED, s->car, (uint32_t)damage_game_index[part]);  // la rueda sí tiene arreglo propio
    } else {
        damage_fix_only(s, part);
    }
    s->health[part] = DAMAGE_FULL;
}

/*
 * A pie, con una pieza en las manos. kind: 1 puerta, 2 capó, 3 baúl, 4 rueda (0: nada que sirva).
 * at: posición del personaje (bits de float); car: el vehículo más cercano. Devuelve 0 si no hay a qué ponerle la
 * pieza (que el sistema de refugios siga con lo suyo), 1 si se está reparando o se muestra el aviso, 2 al terminar
 * (la pieza se gastó: el que llama la quita de las manos).
 */
DAMAGE_FN int damage_repair_tick(uint32_t time, uint32_t car, DamageVec at, unsigned kind, bool x_down)
{
    damage.now = time;
    if (!damage.enabled || !kind || !car || !CALL(DN_EXISTS, car)) { damage.repair_since = 0; return 0; }
    DamageCar *s = damage_slot(car, true);
    if (!s) return 0;
    DamageVec local = DVEC(DN_WORLD_TO_LOCAL, car, at.x, at.y, at.z);
    int32_t lx = damage_scaled(local.x, 4), ly = damage_scaled(local.y, 4);
    int best = -1;
    int32_t best_d = 26 * 26;  // 1,6 m, en dieciseisavos
    for (int p = 0; p < DP_COUNT; ++p) {
        int probe = damage_probe_of[p];
        bool fits = (kind == 1 && p >= DP_DOOR_FL && p <= DP_DOOR_RR) || (kind == 2 && p == DP_HOOD) ||
                    (kind == 3 && p == DP_TRUNK) || (kind == 4 && p >= DP_WHEEL_LF && p <= DP_WHEEL_RR);
        if (!fits || probe < 0 || !(s->probe_ok & (1u << probe))) continue;
        if (s->health[p] == DAMAGE_MISSING || s->health[p] >= DAMAGE_FULL) continue;
        int32_t dx = damage_scaled(s->probe[probe].x, 4) - lx, dy = damage_scaled(s->probe[probe].y, 4) - ly;
        int32_t d = dx * dx + dy * dy;
        if (d < best_d) { best_d = d; best = p; }
    }
    if (best < 0) { damage.repair_since = 0; return 0; }
    CALL(DN_DISABLE_CONTROL, 0, 22, 1);  // que X no salte
    if (best != damage.repair_part || car != damage.repair_car) {
        damage.repair_part = best;
        damage.repair_car = car;
        damage.repair_since = 0;
    }
    if (!x_down) {
        damage.repair_since = 0;
        if (damage_due(damage.next_prompt)) {
            char text[96];
            unsigned n = 0;
            damage_append(text, &n, sizeof text, "Mantén ~INPUT_JUMP~ para cambiar: ");
            damage_append(text, &n, sizeof text, damage_names[best]);
            damage_help(text, false);
            damage.next_prompt = time + 120;
        }
        return 1;
    }
    if (!damage.repair_since) damage.repair_since = time ? time : 1;
    if (time - damage.repair_since < DAMAGE_REPAIR_MS) {
        if (damage_due(damage.next_prompt)) {
            char text[64];
            unsigned n = 0;
            damage_append(text, &n, sizeof text, "Cambiando: ");
            damage_append_number(text, &n, sizeof text, (time - damage.repair_since) * 100u / DAMAGE_REPAIR_MS);
            damage_append(text, &n, sizeof text, " %");
            damage_help(text, false);
            damage.next_prompt = time + 120;
        }
        return 1;
    }
    damage_repair(s, best);
    damage.repair_since = 0;
    char text[64];
    unsigned n = 0;
    damage_append(text, &n, sizeof text, damage_names[best]);
    damage_append(text, &n, sizeof text, ": como nueva.");
    damage_help(text, true);
    return 2;
}

/* ---------------------------------------------------------------- cada fotograma */

/* ped: el jugador; buttons: el mando (0 si hay menús abiertos). */
DAMAGE_FN void damage_frame(uint32_t time, uint32_t ped, uint16_t buttons)
{
    if (!damage.configured) damage_reset();
    damage.now = time;
    uint32_t car = (damage.enabled && ped) ? CALL(DN_VEHICLE_IN, ped, 0) : 0;
    DamageCar *s = car ? damage_slot(car, true) : 0;
    if (car != damage.current) {
        damage_release();
        damage.current = car;
        damage.next_scan = time;
    }
    if (!s) return;
    if (damage_due(damage.next_scan)) {
        damage.next_scan = time + DAMAGE_SCAN_MS;
        damage.driving = CALL(DN_DRIVER, car, UINT32_MAX) == ped;
        damage_scan(s);
        damage_effects_scan(s, damage.driving);
    }
    if (damage.driving) damage_effects_frame(s);
    // Mantener X: el dibujo. En el auto, X es agacharse (control 73): se desactiva mientras se mira.
    if (buttons & INPUT_GAMEPAD_X) {
        if (!damage.x_since) damage.x_since = time ? time : 1;
        CALL(DN_DISABLE_CONTROL, 0, 73, 1);
        damage.showing = time - damage.x_since >= DAMAGE_SHOW_MS;
    } else {
        damage.x_since = 0;
        damage.showing = false;
    }
    if (damage.showing) damage_draw(s, damage_is_truck(car));
}

#endif
