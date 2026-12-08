/* Prueba en el PC del daño por piezas compartido (shared/damage_core.h) con los natives simulados. */
#include <assert.h>
#include <math.h>
#include <stdlib.h>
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

static bool zombie_near, at_refuge;
static unsigned noise_calls, tank_emptied;
#define MECH_NOISE(time) ((void)(time), ++noise_calls)
#define MECH_ZOMBIE_NEAR(ped) ((void)(ped), zombie_near)
#define MECH_AT_REFUGE(ped) ((void)(ped), at_refuge)
#define MECH_TANK_EMPTY(car) ((void)(car), ++tank_emptied)
#include "../../../shared/mechanic_core.h"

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
    uint32_t ped, car, vclass, driver, ped_model, hp, fires, anims, hood_open;
    bool in_car, has_rear_doors, running, on_fire;
    float dent[DAMAGE_PROBES], engine, tank, player_x, player_y, donor_engine;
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
    if (entry == DN_MODEL) return args[0] == game.ped ? game.ped_model : 0x1234;
    if (entry == DN_ENGINE_HEALTH) return to_bits(args[0] == 101 ? game.donor_engine : game.engine);
    if (entry == DN_SET_ENGINE_HEALTH) {
        if (args[0] == 101) game.donor_engine = from_bits(args[1]); else game.engine = from_bits(args[1]);
        return 0;
    }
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
    if (entry == DN_UNDRIVEABLE) { if (args[0] == game.car) game.undriveable = args[1] != 0; return 0; }
    if (entry == DN_BONE_INDEX) return (uint32_t)bone_of(PTR(args[1]));
    if (entry == DN_DRIVER) return args[0] == game.car ? game.driver : 0;
    if (entry == MN_ON_FOOT) return !game.in_car;
    if (entry == MN_HEALTH) return game.hp;
    if (entry == MN_SPEED) return 0;
    if (entry == MN_CLOSEST_VEHICLE) return game.car;
    if (entry == MN_NEARBY_VEHICLES) { uint32_t *list = (uint32_t *)(uintptr_t)PTR(args[1]); list[1] = 101; return 1; }
    if (entry == MN_FIX_WINDOW) { game.window_ok[args[1]] = true; return 0; }
    if (entry == MN_FIRE) { ++game.fires; return 0; }
    if (entry == MN_DICT_READY) return 1;
    if (entry == MN_PLAY_ANIM) { ++game.anims; return 0; }
    if (entry == MN_DOOR_OPEN) { game.hood_open = 1; return 0; }
    if (entry == MN_DOOR_SHUT) { game.hood_open = 0; return 0; }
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
    if (entry == MN_COORDS) return (TestVec){to_bits(game.player_x), to_bits(game.player_y), to_bits(0.5f)};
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
    game.donor_engine = 900;
    game.ped_model = 0x9B22DBAF;  // Franklin
    game.hp = 200;
    for (unsigned i = 0; i < 8; ++i) game.window_ok[i] = true;
    damage_reset();
    mech_reset();
    zombie_near = at_refuge = false;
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
    game.in_car = true;
    game.driver = game.ped;
    frames(600, 0);
    assert(game.undriveable);
    game.in_car = false;
    game.driver = 0;
    frames(100, 0);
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

/* ---------------------------------------------------------------- el mecánico, con el mando simulado */

static MechPad pad;
static bool carrying;
static int stick_angle;

static void tick(void)
{
    clock_ms += 33;
    mech_frame(clock_ms, game.ped, &pad, carrying);
}
static void press(uint16_t button)
{
    pad.buttons |= button;
    tick();
    pad.buttons &= (uint16_t)~button;
    tick();
}
static void spin(int direction, int degrees)  // 1: contra el reloj (aflojar); -1: con el reloj (apretar)
{
    for (int a = 0; a <= degrees + 15; a += 15) {
        stick_angle += direction * 15;
        pad.rx = (int16_t)(30000 * cos(stick_angle * 3.14159265 / 180));
        pad.ry = (int16_t)(30000 * sin(stick_angle * 3.14159265 / 180));
        tick();
    }
    pad.rx = pad.ry = 0;
    tick();
}
static void point_left(int degrees)
{
    pad.lx = (int16_t)(30000 * cos(degrees * 3.14159265 / 180));
    pad.ly = (int16_t)(30000 * sin(degrees * 3.14159265 / 180));
    tick();
    pad.lx = pad.ly = 0;
}
static void align(void)  // como un jugador: lleva la pieza al cuadro contra el peso
{
    const unsigned stage = mech.stage;
    for (unsigned i = 0; i < 900 && mech.active && mech.stage == stage; ++i) {
        int32_t dx = (mech.tx - mech.cx) * 120, dy = (mech.ty - mech.cy) * 120;
        int32_t wx = -mech.wx * 36, wy = -mech.wy * 36;  // contrarresta el empuje
        dx += wx; dy += wy;
        pad.lx = (int16_t)(dx > 32000 ? 32000 : dx < -32000 ? -32000 : dx);
        pad.ly = (int16_t)(dy > 32000 ? 32000 : dy < -32000 ? -32000 : dy);
        tick();
    }
    pad.lx = pad.ly = 0;
    assert(!mech.active || mech.stage != stage);
}
static int32_t bar_pos(void)
{
    const MechStage *st = &mech.plan[mech.stage];
    uint32_t t = (clock_ms + 33 - mech.stage_at) * (st->step == MS_CLOSE ? 13u : 11u) / 10u, phase = t % 2000u;
    return (int32_t)(phase < 1000u ? phase : 2000u - phase);
}
static void hit_bar(bool on_target)  // A dentro (o fuera) de lo verde
{
    const MechStage *st = &mech.plan[mech.stage];
    for (unsigned i = 0; i < 400; ++i) {
        int32_t lo = st->step == MS_CLOSE ? 440 : mech.zone_lo, hi = lo + (st->step == MS_CLOSE ? 120 : 150);
        int32_t pos = bar_pos();
        bool inside = pos >= lo + 15 && pos <= hi - 15, far = pos < lo - 100 || pos > hi + 100;
        if (on_target ? inside : far) { pad.buttons |= MECH_A; tick(); pad.buttons &= (uint16_t)~MECH_A; tick(); return; }
        tick();
    }
    assert(0);
}
static void needle(int32_t stop_at)
{
    pad.rt = 255;
    while (mech.active && mech.needle < stop_at) tick();
    pad.rt = 0;
    tick();
}
static void bolts(int direction, unsigned count)
{
    for (unsigned i = 0; i < count; ++i) spin(direction, (int)mech_bolt_degrees());
}

static int spare_until_done(uint32_t car, DamageVec at, unsigned kind, int *part)
{
    int result = mech_spare_tick(clock_ms, game.ped, car, at, kind, true, part);
    return result;
}

static void test_mechanic(void)
{
    assert(mech_angle(32767, 0) == 0 && mech_angle(0, 32767) == 90 && mech_angle(-32767, 0) == 180);
    assert(mech_angle(0, -32767) == 270 && mech_angle(1000, 1000) == 45 && abs(mech_angle(-1000, -1732) - 240) <= 5);

    // Puerta con el repuesto en las manos (Franklin): alinear y 2 tornillos.
    new_game();
    frames(300, 0);
    game.door_gone[0] = game.door_gone[1] = true;
    frames(300, 0);
    game.in_car = false;
    game.driver = 0;
    frames(100, 0);
    carrying = true;
    const DamageVec at = {to_bits(-1.6f), to_bits(0.6f), to_bits(0.5f)};
    int part = -1;
    assert(mech_spare_tick(clock_ms, game.ped, game.car, at, 1, false, &part) == 1 && strstr(game.help, "Puerta del. izq."));
    for (unsigned i = 0; i < 14 && !mech.active; ++i) { clock_ms += 33; (void)spare_until_done(game.car, at, 1, &part); }
    assert(mech.active && mech.job == MJ_DOOR && mech.who == MW_FRANKLIN && mech.part == DP_DOOR_FL);
    align();
    assert(mech.stage == 1);
    spin(1, 360);  // al revés no aprieta
    assert(mech.turn[0] == 0);
    bolts(-1, 2);
    assert(!mech.active && mech.spare_done && noise_calls > 0 && game.anims == 1);
    assert(mech_spare_tick(clock_ms, game.ped, game.car, at, 1, false, &part) == 2 && part == DP_DOOR_FL);
    assert(!game.door_gone[0] && game.door_gone[1] && damage_slot(game.car, false)->health[DP_DOOR_FL] == DAMAGE_FULL);
    printf("Mecánico: puerta (alinear con peso y 2 tornillos), el repuesto se gasta, lo demás sigue roto: OK\n");

    // Rueda (Michael): 5 tuercas; en estrella queda bien, fuera de orden queda floja.
    for (int round = 0; round < 2; ++round) {
        new_game();
        game.ped_model = 0x0D7114C9;  // Michael
        game.tyre_burst[4] = true;
        frames(300, 0);
        game.in_car = false;
        game.driver = 0;
        frames(100, 0);
        const DamageVec wheel = {to_bits(-1.3f), to_bits(-1.4f), to_bits(0.5f)};
        assert(mech_begin(clock_ms, game.ped, game.car, MJ_WHEEL, DP_WHEEL_LR, -1, true));
        assert(mech_bolt_degrees() == 540);
        static const int star[5] = {0, 2, 4, 1, 3}, wrong[5] = {0, 1, 2, 3, 4};
        for (int n = 0; n < 5; ++n) { point_left(mech_nut_angle[n]); spin(1, 540); }
        assert(mech.stage == 1);
        press(MECH_X);
        assert(mech.stage == 2);
        for (int n = 0; n < 5; ++n) {
            int nut = round ? wrong[n] : star[n];
            point_left(mech_nut_angle[nut]);
            assert(mech.bolt == nut);
            spin(-1, 540);
        }
        assert(!mech.active && mech.spare_done);
        assert(!game.tyre_burst[4]);
        assert(damage_slot(game.car, false)->health[DP_WHEEL_LR] == (round ? 600 : DAMAGE_FULL));
        (void)wheel;
    }
    printf("Mecánico: rueda de 5 tuercas en estrella (bien) y fuera de orden (floja, amarilla): OK\n");

    // Capó (Franklin): mal cerrado queda en 50 %.
    new_game();
    game.dent[PR_BONNET] = 0.2f;
    frames(300, 0);
    game.in_car = false;
    game.driver = 0;
    assert(mech_begin(clock_ms, game.ped, game.car, MJ_HOOD, DP_HOOD, -1, true));
    align();
    bolts(-1, 2);
    assert(mech.stage == 2);
    hit_bar(false);
    assert(!mech.active && damage_slot(game.car, false)->health[DP_HOOD] == 500);
    printf("Mecánico: capó cerrado fuera de tiempo, mal cerrado: OK\n");

    // Trevor: tres cuartos de vuelta por tornillo; si pasa de rosca uno, la pieza queda amarilla.
    new_game();
    game.ped_model = 0x9B810FA2;
    game.door_gone[1] = true;
    frames(300, 0);
    game.in_car = false;
    game.driver = 0;
    unsigned crossed = 0;
    for (int tries = 0; tries < 40 && !crossed; ++tries) {
        game.door_gone[1] = true;
        damage_slot(game.car, false)->health[DP_DOOR_FR] = 0;
        assert(mech_begin(clock_ms, game.ped, game.car, MJ_DOOR, DP_DOOR_FR, -1, true) && mech_bolt_degrees() == 270);
        align();
        bolts(-1, 2);
        assert(!mech.active);
        const unsigned health = damage_slot(game.car, false)->health[DP_DOOR_FR];
        assert(health == DAMAGE_FULL || health == 600);
        if (health == 600) crossed = 1;
    }
    assert(crossed && strstr(mech.quip, "rosca"));
    printf("Mecánico: Trevor rápido, pero a veces pasa de rosca (amarillo): OK\n");

    // Soltar la llave (B) a mitad: lo apretado se queda; zombis encima también la sueltan.
    new_game();
    game.door_gone[2] = true;
    frames(300, 0);
    game.in_car = false;
    game.driver = 0;
    assert(mech_begin(clock_ms, game.ped, game.car, MJ_DOOR, DP_DOOR_RL, -1, true));
    align();
    spin(-1, 360);  // primer tornillo
    assert(mech.done_mask & 1);
    press(MECH_B);
    assert(!mech.active && mech.saved.car == game.car && strstr(game.help, "apretado"));
    assert(mech_begin(clock_ms, game.ped, game.car, MJ_DOOR, DP_DOOR_RL, -1, true));
    assert(mech.stage == 1 && (mech.done_mask & 1) && mech.bolt == 1);
    zombie_near = true;
    for (unsigned i = 0; i < 20 && mech.active; ++i) tick();
    assert(!mech.active && strstr(game.help, "Zombis"));
    zombie_near = false;
    assert(mech_begin(clock_ms, game.ped, game.car, MJ_DOOR, DP_DOOR_RL, -1, true) && mech.stage == 1);
    game.hp = 150;  // un golpe
    tick();
    assert(!mech.active && strstr(game.help, "atacan"));
    printf("Mecánico: soltar la llave con B, zombis encima o golpe; se retoma donde iba: OK\n");

    // El taller: frente al auto, cruceta izquierda; sacar la batería y volver a ponerla.
    new_game();
    frames(300, 0);
    game.in_car = false;
    game.driver = 0;
    carrying = false;
    game.player_x = 0;
    game.player_y = 2.9f;  // frente al parachoques
    DamageCar *s = damage_slot(game.car, false);
    s->health[DP_BATTERY] = 640;
    tick();
    assert(mech.near_car == game.car);
    press(MECH_DPAD_LEFT);
    assert(mech.menu && mech.menu_count >= 1);
    int take = -1;
    for (unsigned i = 0; i < mech.menu_count; ++i) if (mech.menu_job[i] == MJ_TAKE_BATTERY) take = (int)i;
    assert(take >= 0);
    for (int i = 0; i < take; ++i) press(MECH_DPAD_DOWN);
    assert(mech.menu_sel == take);
    press(MECH_A);
    assert(mech.active && mech.job == MJ_TAKE_BATTERY && game.hood_open);
    bolts(1, 2);
    assert(!mech.active && !game.hood_open && mech.spares[MK_BATTERY] == 1 && mech.spare[MK_BATTERY][0] == 640);
    assert(s->health[DP_BATTERY] == 0);
    tick();
    press(MECH_DPAD_LEFT);
    assert(mech.menu && mech.menu_job[0] != MJ_TAKE_BATTERY);
    int put = -1;
    for (unsigned i = 0; i < mech.menu_count; ++i) if (mech.menu_job[i] == MJ_PUT_BATTERY) put = (int)i;
    assert(put >= 0);
    for (int i = 0; i < put; ++i) press(MECH_DPAD_DOWN);
    press(MECH_A);
    assert(mech.job == MJ_PUT_BATTERY);
    bolts(1, 2);
    bolts(-1, 2);
    assert(mech.plan[mech.stage].step == MS_WIRE);
    press(mech.wire_plus_left ? MECH_DPAD_RIGHT : MECH_DPAD_LEFT);  // el negativo: chispazo
    assert(mech.active && mech.penalty == 150);
    press(mech.wire_plus_left ? MECH_DPAD_LEFT : MECH_DPAD_RIGHT);
    assert(!mech.active && mech.spares[MK_BATTERY] == 0 && s->health[DP_BATTERY] == 490);
    printf("Mecánico: taller frente al auto, sacar la batería y ponerla (con chispazo): OK\n");

    // Parche del motor (ritmo) y del tanque (aguja).
    game.engine = 300;
    frames(300, 0);
    assert(mech_begin(clock_ms, game.ped, game.car, MJ_ENGINE_PATCH, -1, 0, false));
    tick();  // lo que estaba pulsado al empezar no cuenta
    hit_bar(false);
    assert(mech.misses == 1 && mech.hits == 0);
    for (int i = 0; i < 6; ++i) hit_bar(true);
    assert(!mech.active && game.engine == 720);
    game.tank = 200;
    frames(300, 0);
    assert(mech_begin(clock_ms, game.ped, game.car, MJ_TANK_PATCH, -1, 0, false));
    needle(300);  // muy poco
    assert(mech.active && mech.needle == 0);
    needle(760);
    assert(!mech.active && game.tank == 450);
    assert(mech_begin(clock_ms, game.ped, game.car, MJ_TANK_PATCH, -1, 0, false));
    needle(2000);  // se pasa
    assert(!mech.active && game.tank == 450 && strstr(mech.quip, "pasaste"));  // la ayuda la pisa el texto de después
    printf("Mecánico: parche del motor (ritmo, máx. 75 %%) y del tanque (aguja; poco y pasarse): OK\n");

    // Vidrios: toques de X y alinear.
    game.window_ok[1] = game.window_ok[6] = false;
    frames(300, 0);
    assert(mech_begin(clock_ms, game.ped, game.car, MJ_WINDOWS, -1, 0, false));
    for (unsigned i = 0; i < 40 && mech.stage == 0; ++i) press(MECH_X);
    align();
    assert(!mech.active && game.window_ok[1] && game.window_ok[6] && s->health[DP_WINDOWS] == DAMAGE_FULL);

    // Trevor arranca el tanque a la fuerza (sin vaciarlo); el tanque nuevo llega vacío.
    game.ped_model = 0x9B810FA2;
    game.tank = 900;
    frames(300, 0);
    assert(mech_begin(clock_ms, game.ped, game.car, MJ_TAKE_TANK, -1, 0, false) && mech.plan[0].step == MS_RIP);
    pad.buttons = MECH_X;
    for (unsigned i = 0; i < 60 && mech.active; ++i) tick();
    pad.buttons = 0;
    assert(!mech.active && mech.spares[MK_TANK] == 1 && mech.spare[MK_TANK][0] == 720);
    game.ped_model = 0x9B22DBAF;
    assert(mech_begin(clock_ms, game.ped, game.car, MJ_PUT_TANK, -1, 0, false));
    align();
    bolts(-1, 2);
    needle(760);
    assert(!mech.active && game.tank == 720 && tank_emptied == 1 && !mech.spares[MK_TANK]);
    printf("Mecánico: vidrios, Trevor arrancando el tanque y tanque nuevo (vacío): OK\n");

    // Trasplante en un refugio: el motor del donante pasa al auto.
    game.engine = 0;
    game.in_car = true;
    game.driver = game.ped;
    frames(600, 0);
    assert(game.undriveable);
    game.in_car = false;
    game.driver = 0;
    frames(100, 0);
    at_refuge = true;
    tick();
    press(MECH_DPAD_LEFT);
    int transplant = -1;
    for (unsigned i = 0; i < mech.menu_count; ++i) if (mech.menu_job[i] == MJ_TRANSPLANT) transplant = (int)i;
    assert(transplant >= 0 && mech.donor == 101);
    for (unsigned i = 0; i < mech.menu_count; ++i) assert(mech.menu_job[i] != MJ_ENGINE_PATCH);  // muerto: no se parcha
    for (int i = 0; i < transplant; ++i) press(MECH_DPAD_DOWN);
    press(MECH_A);
    assert(mech.job == MJ_TRANSPLANT);
    bolts(1, 4);
    for (int i = 0; i < 3; ++i) hit_bar(true);
    bolts(-1, 4);
    assert(!mech.active && game.engine == 900 && game.donor_engine == 0 && !game.undriveable);
    printf("Mecánico: trasplante de motor en un refugio con un donante: OK\n");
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
    test_mechanic();
    test_hit();
    printf("Daño por piezas: OK\n");
    return 0;
}
