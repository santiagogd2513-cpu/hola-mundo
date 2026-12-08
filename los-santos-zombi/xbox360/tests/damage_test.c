/* Prueba en el PC del daño por piezas compartido (shared/damage_core.h) con los natives simulados. */
#include <assert.h>
#include <math.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>

enum { INPUT_GAMEPAD_X = 0x4000 };

static uint32_t to_bits(float value) { union { float f; uint32_t u; } x = { .f = value }; return x.u; }
static float from_bits(uint32_t value) { union { uint32_t u; float f; } x = { .u = value }; return x.f; }

/* En el PC los punteros son de 64 bits: se pasan como índices de esta tabla. */
static const void *pointers[256];
static unsigned pointer_count;
static uint32_t pointer_id(const void *pointer)
{
    for (unsigned i = 0; i < pointer_count; ++i) if (pointers[i] == pointer) return i + 1;
    assert(pointer_count < 256);
    pointers[pointer_count++] = pointer;
    return pointer_count;
}
#define DAMAGE_PTR(pointer) pointer_id(pointer)
#define PTR(id) ((const char *)pointers[(id) - 1])

typedef struct { uint32_t x, y, z; } TestVec;
static uint32_t native(uint32_t entry, const uint32_t *args, unsigned count);
static TestVec vector_native(uint32_t entry, const uint32_t *args, unsigned count);
#define CALL(entry, ...) native(entry, (uint32_t[]){__VA_ARGS__}, sizeof((uint32_t[]){__VA_ARGS__}) / sizeof(uint32_t))
#define DVEC(entry, ...) ({ TestVec v_ = vector_native(entry, (uint32_t[]){__VA_ARGS__}, \
    sizeof((uint32_t[]){__VA_ARGS__}) / sizeof(uint32_t)); (DamageVec){v_.x, v_.y, v_.z}; })

static unsigned leaked;
#define DAMAGE_LEAK(car, amount) (leaked += (amount))

#include "../../../shared/damage_core.h"

static const char *const bone_names[DAMAGE_PROBES] = {
    "bumper_f", "engine", "petroltank", "bumper_r", "wheel_lf", "wheel_rf", "wheel_lr", "wheel_rr",
    "door_dside_f", "door_pside_f", "door_dside_r", "door_pside_r", "bonnet",
};
/* Punto local de cada hueso (x a la derecha, y adelante). */
static const float bone_at[DAMAGE_PROBES][2] = {
    {0, 2.3f}, {0, 1.6f}, {0, -1.6f}, {0, -2.3f}, {-0.8f, 1.4f}, {0.8f, 1.4f}, {-0.8f, -1.4f}, {0.8f, -1.4f},
    {-0.9f, 0.6f}, {0.9f, 0.6f}, {-0.9f, -0.5f}, {0.9f, -0.5f}, {0, 1.0f},
};

static struct {
    uint32_t ped, car, vclass, driver;
    bool in_car, has_rear_doors, running, on_fire;
    float dent[DAMAGE_PROBES], engine, tank, player_x, player_y;
    bool tyre_burst[8], tyre_rim[8], door_gone[6], window_ok[8];
    unsigned fixes, set_damages, broken_doors, smashes, tyre_fixes, rects, texts, helps;
    uint32_t max_speed, engine_on, lights;
    bool undriveable;
    char help[256];
} game;

static int bone_of(const char *name)
{
    for (int i = 0; i < DAMAGE_PROBES; ++i)
        if (!strcmp(bone_names[i], name)) return (i == PR_DOOR_RL || i == PR_DOOR_RR) && !game.has_rear_doors ? -1 : i;
    return -1;
}

static uint32_t native(uint32_t entry, const uint32_t *args, unsigned count)
{
    (void)count;
    if (entry == DN_VEHICLE_IN) return game.in_car ? game.car : 0;
    if (entry == DN_EXISTS) return args[0] != 0;
    if (entry == DN_CLASS) return game.vclass;
    if (entry == DN_MODEL) return 0x1234;
    if (entry == DN_ENGINE_HEALTH) return to_bits(game.engine);
    if (entry == DN_SET_ENGINE_HEALTH) { game.engine = from_bits(args[1]); return 0; }
    if (entry == DN_TANK_HEALTH) return to_bits(game.tank);
    if (entry == DN_SET_TANK_HEALTH) { game.tank = from_bits(args[1]); return 0; }
    if (entry == DN_IS_TYRE_BURST) return args[2] ? game.tyre_rim[args[1]] : game.tyre_burst[args[1]];
    if (entry == DN_TYRE_BURST) { game.tyre_burst[args[1]] = true; game.tyre_rim[args[1]] = args[2] != 0; return 0; }
    if (entry == DN_TYRE_FIXED) { game.tyre_burst[args[1]] = game.tyre_rim[args[1]] = false; ++game.tyre_fixes; return 0; }
    if (entry == DN_DOOR_DAMAGED) return game.door_gone[args[1]];
    if (entry == DN_DOOR_BROKEN) { game.door_gone[args[1]] = true; ++game.broken_doors; return 0; }
    if (entry == DN_WINDOW_INTACT) return game.window_ok[args[1]];
    if (entry == DN_SMASH_WINDOW) { game.window_ok[args[1]] = false; ++game.smashes; return 0; }
    if (entry == DN_FIXED) {
        ++game.fixes;
        for (unsigned i = 0; i < 8; ++i) game.tyre_burst[i] = game.tyre_rim[i] = false, game.window_ok[i] = true;
        for (unsigned i = 0; i < 6; ++i) game.door_gone[i] = false;
        for (unsigned i = 0; i < DAMAGE_PROBES; ++i) game.dent[i] = 0;
        game.engine = game.tank = 1000;
        return 0;
    }
    if (entry == DN_SET_DAMAGE) {
        ++game.set_damages;
        // El golpe abolla el hueso más cercano según su fuerza (como lo hace el juego, más o menos).
        float x = from_bits(args[1]), y = from_bits(args[2]), force = from_bits(args[4]);
        for (unsigned i = 0; i < DAMAGE_PROBES; ++i)
            if (fabsf(bone_at[i][0] - x) < 0.01f && fabsf(bone_at[i][1] - y) < 0.01f) game.dent[i] = force / 6000.0f;
        return 0;
    }
    if (entry == DN_MAX_SPEED) { game.max_speed = args[1]; return 0; }
    if (entry == DN_ENGINE_ON) { game.engine_on = args[1]; return 0; }
    if (entry == DN_ENGINE_RUNNING) return game.running;
    if (entry == DN_ON_FIRE) return game.on_fire;
    if (entry == DN_LIGHTS) { game.lights = args[1]; return 0; }
    if (entry == DN_UNDRIVEABLE) { game.undriveable = args[1] != 0; return 0; }
    if (entry == DN_BONE_INDEX) return (uint32_t)bone_of(PTR(args[1]));
    if (entry == DN_DRIVER) return game.driver;
    if (entry == DN_DISABLE_CONTROL) return 0;
    if (entry == DN_RECT) { ++game.rects; return 0; }
    if (entry == DN_TEXT_END) { ++game.texts; return 0; }
    if (entry == DN_TEXT_ADD) { snprintf(game.help, sizeof game.help, "%s", PTR(args[0])); return 0; }
    if (entry == DN_HELP_END) { ++game.helps; return 0; }
    return 0;
}

static TestVec vector_native(uint32_t entry, const uint32_t *args, unsigned count)
{
    (void)count;
    if (entry == DN_BONE_POSITION) {
        unsigned b = args[1];
        return (TestVec){to_bits(bone_at[b][0]), to_bits(bone_at[b][1]), to_bits(0.5f)};
    }
    if (entry == DN_WORLD_TO_LOCAL) return (TestVec){args[1], args[2], args[3]};  // el auto está en el origen
    if (entry == DN_DEFORMATION) {
        for (unsigned i = 0; i < DAMAGE_PROBES; ++i)
            if (args[1] == to_bits(bone_at[i][0]) && args[2] == to_bits(bone_at[i][1]))
                return (TestVec){to_bits(game.dent[i] * 0.6f), to_bits(-game.dent[i] * 0.4f), 0};
        return (TestVec){0, 0, 0};
    }
    return (TestVec){0, 0, 0};
}

static void new_game(void)
{
    memset(&game, 0, sizeof game);
    game.ped = 50;
    game.car = 100;
    game.vclass = 1;
    game.in_car = true;
    game.driver = game.ped;
    game.has_rear_doors = true;
    game.engine = game.tank = 1000;
    for (unsigned i = 0; i < 8; ++i) game.window_ok[i] = true;
    damage_reset();
    leaked = 0;
}

static uint32_t clock_ms = 1000;
static void frames(unsigned ms, uint16_t buttons)
{
    for (unsigned t = 0; t < ms; t += 33) damage_frame(clock_ms += 33, game.ped, buttons);
}

static void test_floats(void)
{
    for (unsigned m = 1; m < 5000; m += 7) assert(fabsf(from_bits(damage_milli(m)) - (float)m / 1000.0f) < 1e-5f * (float)m);
    assert(damage_milli(0) == 0);
    for (int v = -3000; v <= 3000; v += 13) assert(from_bits(damage_int_f(v)) == (float)v);
    assert(damage_scaled(to_bits(742.9f), 0) == 742);
    assert(damage_scaled(to_bits(0.25f), 10) == 256);
    assert(damage_scaled(to_bits(-0.5f), 10) == -512);
    assert(damage_scaled(to_bits(0.0001f), 0) == 0);
}

static void test_scan(void)
{
    new_game();
    frames(300, 0);
    DamageCar *s = damage_slot(game.car, false);
    assert(s && s->probe_ok == (1u << DAMAGE_PROBES) - 1);
    for (unsigned p = DP_WHEEL_LF; p <= DP_WINDOWS; ++p) assert(s->health[p] == DAMAGE_FULL);
    assert(s->health[DP_RADIATOR] >= 550 && s->health[DP_BATTERY] >= 450 && s->health[DP_TRANSMISSION] >= 650);

    // Choque de frente: parachoques hundido 10 cm (suma de ejes) baja el radiador y el capó.
    game.dent[PR_BUMPER_F] = 0.1f;
    game.dent[PR_DOOR_FL] = 0.3f;  // 30 cm: puerta en cero
    game.tyre_burst[1] = true;
    game.door_gone[3] = true;
    game.window_ok[0] = game.window_ok[1] = false;
    game.engine = 700;
    const unsigned radiator = s->health[DP_RADIATOR], battery = s->health[DP_BATTERY];
    frames(300, 0);
    assert(s->health[DP_RADIATOR] < radiator);
    assert(s->health[DP_HOOD] < DAMAGE_FULL);
    assert(s->health[DP_DOOR_FL] == 0);
    assert(s->health[DP_WHEEL_RF] == 150);
    assert(s->health[DP_DOOR_RR] == 0);
    assert(s->health[DP_WINDOWS] == 666);
    assert(s->health[DP_ENGINE] == 700);
    assert(s->health[DP_BATTERY] == battery - 100);
    // Nunca sube sola.
    game.dent[PR_DOOR_FL] = 0;
    frames(300, 0);
    assert(s->health[DP_DOOR_FL] == 0);
    printf("Medidas: abolladuras, puertas, ruedas, ventanas y golpes al motor repartidos: OK\n");

    // Auto de dos puertas: las traseras no existen.
    new_game();
    game.has_rear_doors = false;
    frames(300, 0);
    s = damage_slot(game.car, false);
    assert(s->health[DP_DOOR_RL] == DAMAGE_MISSING && s->health[DP_DOOR_RR] == DAMAGE_MISSING);
}

static void test_effects(void)
{
    new_game();
    frames(300, 0);
    DamageCar *s = damage_slot(game.car, false);
    // Transmisión en amarillo: tope de 28 m/s; al bajarse, se quita.
    s->health[DP_TRANSMISSION] = 400;
    frames(300, 0);
    assert(from_bits(game.max_speed) == 28.0f);
    s->health[DP_TRANSMISSION] = 100;
    frames(300, 0);
    assert(from_bits(game.max_speed) == 15.0f);
    game.in_car = false;
    frames(100, 0);
    assert(from_bits(game.max_speed) == 500.0f);

    // Radiador en rojo con el motor andando: el motor pierde vida.
    game.in_car = true;
    game.running = true;
    frames(300, 0);
    s->health[DP_RADIATOR] = 100;
    frames(2600, 0);
    assert(game.engine < 1000 && game.engine > 900);

    // Tanque dañado: gotea.
    game.tank = 200;
    frames(1000, 0);
    assert(leaked >= 14 * 3);

    // Batería muerta: el motor no arranca.
    new_game();
    game.in_car = false;
    frames(100, 0);
    DamageCar *t = damage_slot(game.car, true);
    t->health[DP_BATTERY] = 0;
    game.in_car = true;
    game.engine_on = 1;
    frames(500, 0);
    assert(game.engine_on == 0 && strstr(game.help, "muerta"));

    // Batería débil: tarda pero arranca.
    new_game();
    game.in_car = false;
    frames(100, 0);
    t = damage_slot(game.car, true);
    t->health[DP_BATTERY] = 500;
    game.in_car = true;
    frames(300, 0);
    assert(damage.cranking && game.engine_on == 0);
    frames(2000, 0);
    assert(!damage.cranking && game.engine_on == 1);

    // Motor en cero: el auto muere.
    new_game();
    game.engine = 0;
    frames(600, 0);
    assert(game.undriveable);
    printf("Efectos: transmisión, radiador, fuga, batería (muerta y débil) y motor muerto: OK\n");
}

static void test_draw(void)
{
    new_game();
    frames(300, 0);
    frames(200, INPUT_GAMEPAD_X);
    assert(!game.rects);
    frames(300, INPUT_GAMEPAD_X);
    assert(game.rects >= 15 && game.texts >= 6);
    const unsigned rects = game.rects;
    frames(100, 0);
    frames(100, 0);
    assert(game.rects == rects);
    printf("Dibujo: X mantenida dentro del auto, piezas y lista: OK\n");
}

static void test_repair(void)
{
    new_game();
    frames(300, 0);
    DamageCar *s = damage_slot(game.car, false);
    // Daño en varias partes; se cambia solo la puerta delantera izquierda.
    game.door_gone[0] = true;   // puerta del. izq. arrancada
    game.door_gone[1] = true;   // puerta del. der. arrancada (se debe quedar así)
    game.tyre_burst[4] = game.tyre_rim[4] = true;
    game.window_ok[2] = false;
    game.dent[PR_BUMPER_R] = 0.15f;
    game.engine = 640;
    game.tank = 820;
    frames(300, 0);
    assert(s->health[DP_DOOR_FL] == 0 && s->health[DP_DOOR_FR] == 0);
    game.in_car = false;
    frames(100, 0);

    // Franklin a pie junto a la puerta del. izq. con una puerta en las manos.
    const DamageVec at = {to_bits(-1.6f), to_bits(0.6f), to_bits(0.5f)};
    assert(damage_repair_tick(clock_ms, game.car, at, 2, false) == 0);  // capó: el capó está bien
    assert(damage_repair_tick(clock_ms, game.car, at, 1, false) == 1 && strstr(game.help, "Puerta del. izq."));
    int result = 0;
    unsigned held = 0;
    while ((result = damage_repair_tick(clock_ms += 33, game.car, at, 1, true)) == 1) held += 33;
    assert(result == 2 && held >= DAMAGE_REPAIR_MS - 33 && held <= DAMAGE_REPAIR_MS + 33);
    assert(game.fixes == 1);
    assert(!game.door_gone[0] && game.door_gone[1]);
    assert(game.tyre_burst[4] && game.tyre_rim[4]);
    assert(!game.window_ok[2] && game.window_ok[0]);
    assert(game.engine == 640 && game.tank == 820);
    assert(game.dent[PR_BUMPER_R] > 0.1f);  // la abolladura se volvió a hacer
    assert(s->health[DP_DOOR_FL] == DAMAGE_FULL);

    // Soltar X a medias empieza de nuevo.
    const DamageVec wheel = {to_bits(-1.3f), to_bits(-1.4f), to_bits(0.5f)};
    frames(300, 0);
    assert(s->health[DP_WHEEL_LR] == 150);
    for (unsigned i = 0; i < 20; ++i) assert(damage_repair_tick(clock_ms += 33, game.car, wheel, 4, true) == 1);
    assert(damage_repair_tick(clock_ms += 33, game.car, wheel, 4, false) == 1);
    assert(damage.repair_since == 0);
    while ((result = damage_repair_tick(clock_ms += 33, game.car, wheel, 4, true)) == 1) {}
    assert(result == 2 && game.tyre_fixes == 1 && game.fixes == 1 && !game.tyre_burst[4]);

    // Lejos (más de 1,6 m): nada.
    const DamageVec far = {to_bits(-4.0f), to_bits(0.6f), to_bits(0.5f)};
    game.door_gone[0] = true;
    frames(300, 0);
    assert(damage_repair_tick(clock_ms, game.car, far, 1, true) == 0);
    printf("Reparación: solo la pieza elegida, lo demás se queda roto, mantener 1,5 s, soltar y distancia: OK\n");
}

static void test_hit(void)
{
    new_game();
    frames(300, 0);
    damage_hit(game.car, DP_DOOR_FR, 300);
    assert(damage_slot(game.car, false)->health[DP_DOOR_FR] == 700);
    damage_hit(game.car, DP_DOOR_FR, 900);
    assert(damage_slot(game.car, false)->health[DP_DOOR_FR] == 0);
    printf("Golpes de zombis a las puertas: OK\n");
}

int main(void)
{
    test_floats();
    test_scan();
    test_effects();
    test_draw();
    test_repair();
    test_hit();
    printf("Daño por piezas: OK\n");
    return 0;
}
