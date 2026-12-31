/* Prueba en el PC del sistema de gasolina compartido (shared/fuel_core.h) con los natives simulados. */
#include <assert.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>

enum { INPUT_GAMEPAD_DPAD_RIGHT = 0x0008 };

static struct {
    uint32_t ped, car, pump, vclass, model, nozzle;
    int32_t cash, cash_set, stat_sets;
    int ped_x16, car_x16;  // posición x en dieciseisavos de metro
    unsigned anims, stops, deletes, blips, attaches;
    char help[256], text[256];
} game;

static uint32_t to_bits(float value) { union { float f; uint32_t u; } x = { .f = value }; return x.u; }

/* En el PC los punteros son de 64 bits: se pasan como índices de esta tabla. */
static void *pointers[64];
static unsigned pointer_count;
static uint32_t pointer_id(void *pointer)
{
    for (unsigned i = 0; i < pointer_count; ++i) if (pointers[i] == pointer) return i + 1;
    assert(pointer_count < 64);
    pointers[pointer_count++] = pointer;
    return pointer_count;
}
#define FUEL_PTR(pointer) pointer_id((void *)(pointer))
#define PTR(id) pointers[(id) - 1]

static uint32_t native(uint32_t entry, const uint32_t *args, unsigned count);
#define CALL(entry, ...) native(entry, (uint32_t[]){__VA_ARGS__}, sizeof((uint32_t[]){__VA_ARGS__}) / sizeof(uint32_t))

static void fuel_position(uint32_t entity, uint32_t out[3])
{
    int x = entity == game.car ? game.car_x16 : game.ped_x16;
    out[0] = to_bits((float)x / 16.0f);
    out[1] = to_bits(100.0f);
    out[2] = to_bits(30.0f);
}

#define FUEL_PAID 1
#define FUEL_FOUND_MIN 20
#define FUEL_FOUND_SPAN 1
#include "../../../shared/fuel_core.h"

static uint32_t native(uint32_t entry, const uint32_t *args, unsigned count)
{
    (void)count;
    if (entry == FN_VEHICLE_IN) return args[1] ? game.car : 0;  // a pie: solo el último vehículo
    if (entry == FN_ON_FOOT) return 1;
    if (entry == FN_DEAD) return 0;
    if (entry == FN_EXISTS) return args[0] != 0;
    if (entry == FN_MODEL) return game.model;
    if (entry == FN_CLASS) return game.vclass;
    if (entry == FN_CLOSEST_OBJECT) return args[4] == 0x885C12C7 ? game.pump : 0;
    if (entry == FN_DICT_LOADED || entry == FN_MODEL_LOADED) return 1;
    if (entry == FN_CREATE_OBJECT) return game.nozzle = 777;
    if (entry == FN_ATTACH) { ++game.attaches; return 0; }
    if (entry == FN_PLAY_ANIM) { ++game.anims; return 0; }
    if (entry == FN_STOP_ANIM) { ++game.stops; return 0; }
    if (entry == FN_DELETE_OBJECT) { ++game.deletes; *(uint32_t *)PTR(args[0]) = 0; return 0; }
    if (entry == FN_ADD_BLIP) return 500 + ++game.blips;
    if (entry == FN_STAT_GET) { *(int32_t *)PTR(args[1]) = game.cash; return 1; }
    if (entry == FN_STAT_SET) { game.cash_set = (int32_t)args[1]; ++game.stat_sets; return 1; }
    if (entry == FN_TEXT_ADD) { strncpy(game.text, (const char *)PTR(args[0]), sizeof game.text - 1); return 0; }
    if (entry == FN_HELP_END) { memcpy(game.help, game.text, sizeof game.help); return 0; }
    return 0;
}

static unsigned percent(void) { return *fuel_slot(game.car, true) / FUEL_PERCENT; }

static void run(uint32_t *time, uint32_t until, uint16_t buttons)
{
    for (; *time < until; *time += 33) fuel_frame(*time, game.ped, buttons, true);
}

static void setup(int32_t cash)
{
    memset(&game, 0, sizeof game);
    pointer_count = 0;
    game.ped = 100; game.car = 200; game.pump = 300; game.vclass = 1;
    game.model = 0x9B22DBAF;  // Franklin
    game.cash = cash;
    game.car_x16 = 3 * 16;
    fuel_reset();
}

int main(void)
{
    /* Carga completa y cobro. */
    setup(5000);
    uint32_t time = 1000;
    run(&time, 1500, 0);
    assert(game.blips == FUEL_STATIONS);
    assert(fuel.prompting && strstr(game.help, "Cargar gasolina (tanque al 20 %)") && strstr(game.help, "$1 por cada 1 %"));
    fuel_frame(time, game.ped, INPUT_GAMEPAD_DPAD_RIGHT, true);  // pulsar
    time += 33;
    run(&time, time + 200, 0);
    assert(fuel.stage == FUEL_FILLING && game.anims == 1 && game.attaches == 1 && game.nozzle);
    run(&time, time + 600 + 10 * FUEL_STEP_MS, 0);
    assert(percent() >= 29 && percent() <= 33 && strstr(game.help, "Cargando: "));
    for (unsigned guard = 0; fuel.stage != FUEL_IDLE && guard < 1000; ++guard, time += 33) fuel_frame(time, game.ped, 0, true);
    assert(fuel.stage == FUEL_IDLE && percent() == 100);
    assert(game.stat_sets == 1 && game.cash_set == 5000 - 80);
    assert(strstr(game.help, "Tanque lleno.") && strstr(game.help, "Pagaste $80."));
    assert(game.stops == 1 && game.deletes == 1);
    run(&time, time + 2500, 0);
    assert(strstr(game.help, "Pagaste $80."));  // el aviso dura
    run(&time, time + 800, 0);
    assert(strstr(game.help, "El tanque ya está lleno."));

    /* Alejarse corta la carga y cobra lo cargado. Diésel: $2 por cada 1 %. */
    setup(5000);
    game.vclass = 20;
    time = 1000;
    run(&time, 1300, 0);
    assert(strstr(game.help, "Cargar diésel"));
    fuel_frame(time, game.ped, INPUT_GAMEPAD_DPAD_RIGHT, true);
    time += 33;
    run(&time, time + 600 + 5 * FUEL_STEP_MS + 100, 0);
    unsigned got = percent() - 20;
    game.ped_x16 += 3 * 16;
    run(&time, time + 100, 0);
    assert(fuel.stage == FUEL_IDLE && strstr(game.help, "Dejaste la manguera."));
    assert(got >= 4 && game.cash_set == 5000 - 2 * (int32_t)(percent() - 20));

    /* Sin dinero suficiente para todo: para al acabarse. */
    setup(10);
    time = 1000;
    run(&time, 1300, 0);
    fuel_frame(time, game.ped, INPUT_GAMEPAD_DPAD_RIGHT, true);
    time += 33;
    run(&time, time + 600 + 30 * FUEL_STEP_MS, 0);
    assert(fuel.stage == FUEL_IDLE && percent() == 30 && game.cash_set == 0);
    assert(strstr(game.help, "Se te acabó el dinero."));

    /* Pulsar otra vez para; el auto lejos (más de 8 m) no ofrece cargar; los aviones esperan a la fase 3. */
    setup(5000);
    time = 1000;
    run(&time, 1300, 0);
    fuel_frame(time, game.ped, INPUT_GAMEPAD_DPAD_RIGHT, true);
    time += 33;
    run(&time, time + 900, 0);
    fuel_frame(time, game.ped, INPUT_GAMEPAD_DPAD_RIGHT, true);
    assert(fuel.stage == FUEL_IDLE && strstr(game.help, "Paraste de cargar."));
    setup(5000);
    game.car_x16 = 9 * 16;
    time = 1000;
    run(&time, 1500, 0);
    assert(!fuel.prompting);
    setup(5000);
    game.vclass = 16;
    time = 1000;
    run(&time, 1500, 0);
    assert(!fuel.prompting);

    puts("Gasolina: surtidor, animacion, manguera, cobro, diesel, alejarse, sin dinero y parar: OK");
    return 0;
}
