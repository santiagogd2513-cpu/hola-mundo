#ifndef AETHER_MENU_H
#define AETHER_MENU_H

#include "vehicle_natives.h"
#include "preview_natives.h"
#include "gameplay_natives.h"
#include "chaos_natives.h"
#include "placement_natives.h"
#include "satellite_natives.h"
#include "powers_natives.h"
#include "driving_natives.h"
#include "extras_natives.h"

#define MENU_NATIVES(X) \
    X(CAN_RAGDOLL, 0x82dd4110, 0xb5767fd8) \
    X(SET_RAGDOLL, 0x82dd4280, 0xc29b151e) \
    X(GET_GOD, 0x82db24b8, 0x30f5aec2) \
    X(SET_GOD, 0x82db2460, 0x2306cbb0) \
    X(FILL_SPECIAL, 0x82db2da0, 0x2306cbb0) \
    X(GET_HOUR, 0x82d5a6d8, 0x9b505a3f) \
    X(GET_MINUTE, 0x82d5a6f0, 0x2796b6eb) \
    X(SET_TIME, 0x82d5a608, 0x6190e95d) \
    X(PAUSE_TIME, 0x82d5a658, 0xeee4dab5) \
    X(RECT, 0x82d7bcb8, 0xba7f525c) \
    X(TEXT_BEGIN, 0x82d60c00, 0xfc5336a9) \
    X(TEXT_END, 0x82d60c10, 0xc71d1316) \
    X(TEXT_SCALE, 0x82d615e8, 0x690be2ac) \
    X(TEXT_COLOUR, 0x82d7d078, 0xac565502) \
    X(TEXT_FONT, 0x82d616b8, 0xc6d99d9a) \
    X(TEXT_ADD, 0x82d60e40, 0x09c69394) \
    X(DISABLE_CONTROL, 0x82dad120, 0x9c06c745) \
    X(DISABLE_ALL, 0x82dad140, 0xfc7f7019) \
    X(SET_WEATHER, 0x82d66208, 0x5a4730cc) \
    X(CLEAR_WEATHER, 0x82d50be8, 0xc6ced182) \
    X(ENTITY_EXISTS, 0x82d5c598, 0x4bc43005) \
    X(HELP_BEGIN, 0x82d60cd0, 0x4046b858) \
    X(HELP_END, 0x82d60ce0, 0x3538d4a1) \
    X(FIX_DEFORMATION, 0x82df5ef8, 0x0d299165) \
    X(DIRT_LEVEL, 0x82df5788, 0x7d4d31fc) \
    X(ENGINE_HEALTH, 0x82df6498, 0xccf0021e) \
    X(TANK_HEALTH, 0x82df6548, 0xccf0021e) \
    X(VEHICLE_CLASS, 0x82df8878, 0x0b3ab005) \
    X(ENGINE_RUNNING, 0x82df7ee0, 0x094c230d) \
    X(ENTITY_SPEED, 0x82d777f8, 0x1a9537c6)

#define ADDRESS(name, address, hash) static const uint32_t name = address;
MENU_NATIVES(ADDRESS)
VEHICLE_NATIVES(ADDRESS)
PREVIEW_NATIVES(ADDRESS)
GAMEPLAY_NATIVES(ADDRESS)
CHAOS_NATIVES(ADDRESS)
PLACEMENT_NATIVES(ADDRESS)
SATELLITE_NATIVES(ADDRESS)
POWERS_NATIVES(ADDRESS)
DRIVING_NATIVES(ADDRESS)
EXTRAS_NATIVES(ADDRESS)
#undef ADDRESS

static bool fuel_signatures(bool (*exact_code)(uint32_t, uint32_t));
static bool v214_signatures(bool (*exact_code)(uint32_t, uint32_t));  // trains.h
static bool locuras_signatures(bool (*exact_code)(uint32_t, uint32_t));  // locuras.h

static bool menu_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
#define CHECK(name, address, hash) if (!exact_code(name, hash)) return false;
    MENU_NATIVES(CHECK)
    VEHICLE_NATIVES(CHECK)
    PREVIEW_NATIVES(CHECK)
    GAMEPLAY_NATIVES(CHECK)
    CHAOS_NATIVES(CHECK)
    PLACEMENT_NATIVES(CHECK)
    SATELLITE_NATIVES(CHECK)
    POWERS_NATIVES(CHECK)
    DRIVING_NATIVES(CHECK)
    EXTRAS_NATIVES(CHECK)
#undef CHECK
    return fuel_signatures(exact_code) && v214_signatures(exact_code) && locuras_signatures(exact_code);
}

enum Page { HOME, PLAYER, WORLD, WEATHER, CLOCK, VEHICLES, CATALOG, SHOP, TRAFFIC, CATEGORIES, MECHANICS, WEAPONS, ARM_LIST, AMMO, TELEPORT, FUEL, DRIVING, PAINTS, GARAGE, TRAINS, LOCURAS };
enum ClockMode { NORMAL, DAY, NIGHT };
static const struct { const char *label, *code; } climates[] = {
    {"Clima automático", NULL}, {"Muy soleado", "EXTRASUNNY"}, {"Despejado", "CLEAR"},
    {"Nubes", "CLOUDS"}, {"Cubierto", "OVERCAST"}, {"Niebla", "FOGGY"},
    {"Neblina", "SMOG"}, {"Lluvia", "RAIN"}, {"Tormenta", "THUNDER"},
    {"Aclarando", "CLEARING"}, {"Neutral", "NEUTRAL"}, {"Nieve", "SNOW"},
    {"Ventisca", "BLIZZARD"}, {"Nieve ligera", "SNOWLIGHT"}, {"Nevada festiva", "XMAS"},
};
enum { WEATHER_COUNT = sizeof climates / sizeof *climates, VISIBLE_WEATHER = 6 };

static struct {
    bool x_armed;  // V2.2: X soltada en el catálogo (sin la cruceta) abre el modo colocar
    bool open, holding, consumed, no_ragdoll, god, infinite, previous_ragdoll, previous_god;
    enum Page page;
    enum ClockMode clock;
    unsigned row, weather_choice;
    uint16_t buttons;
    uint32_t held_at, opened_at, last_frame, next_fill, ped, god_player;
    uint64_t held_real;  // V2.9: los 4 segundos se cuentan con el reloj de la consola, no con el del juego
    bool sampled, god_applied;
} menu;

/* V2.11: teclado numérico propio para «Aceleración» y «Velocidad máxima» (X en esas filas). Es del menú, no el
 * teclado del sistema, así que sale aunque la guía de Xbox esté desactivada. */
static const char *const pad_keys[] = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "Borrar", "0", "Listo"};
enum { PAD_KEYS = 12, PAD_DELETE = 9, PAD_ZERO = 10, PAD_DONE = 11, PAD_DIGITS = 6 };
static struct {
    bool open;
    uint8_t row;  // 3: aceleración, 4: velocidad máxima
    uint8_t key, length;
    char text[PAD_DIGITS + 1];
    const char *warning;
} pad;

static uint32_t bits(float f)
{
    union { float value; uint32_t raw; } u = { .value = f };
    return u.raw;
}

/* V2.15: si Camello 360 está cargado (vive en 0x91480000), Aether le cede las direccionales, el carro
   interactivo, el motor prendido al bajarse y el limitador rápido (RB + arriba/abajo, que en Camello son las ventanas). */
static bool camello_on;

#include "colors.h"  // V2.19
#include "vehicle.h"
#include "preview.h"
#include "paint.h"  // V2.19
#include "gameplay.h"
#include "travel.h"
#include "fuel.h"
#include "placement.h"
#include "chaos.h"  // usa cm_bits y place_sine de placement.h
#include "powers.h"
#include "driving.h"
#include "extras.h"
#include "satellite.h"
#include "replay.h"
#include "slowmo.h"
#include "speed.h"
#include "garage.h"
#include "lights.h"  // V2.14
#include "trains.h"  // V2.14
#include "locuras.h"  // V2.16

static void world_hold(void);

static void menu_suspend(void)
{
    preview_clear();
    menu.open = menu.holding = false;
    menu.consumed = true;
}

static void menu_reset(void)
{
    // The previous title's entity handles are invalid after a title change.
    for (unsigned i = 0; i < sizeof menu; ++i) ((unsigned char *)&menu)[i] = 0;  // byte a byte: no hay memset
    vehicle_reset();
    paint_reset();
    __builtin_memset(&preview, 0, sizeof preview);
    for (unsigned i = 0; i < sizeof gameplay; ++i) ((unsigned char *)&gameplay)[i] = 0;
    // V2.0: byte a byte; con el struct más grande, __builtin_memset llamaba a memset (que el plugin no tiene).
    for (unsigned i = 0; i < sizeof travel; ++i) ((unsigned char *)&travel)[i] = 0;
    fuel_reset();
    chaos_reset();
    powers_reset();
    drive_reset();
    extras_reset();
    replay_reset();
    slowmo_reset();
    boost_reset();
    car_jump_reset();
    garage_status = NULL;
    lights_reset();
    trains_reset();
    locuras_reset();
    for (unsigned i = 0; i < sizeof pad; ++i) ((unsigned char *)&pad)[i] = 0;
    for (unsigned i = 0; i < sizeof placing; ++i) ((unsigned char *)&placing)[i] = 0;
    for (unsigned i = 0; i < sizeof sat; ++i) ((unsigned char *)&sat)[i] = 0;
}

static void ragdoll_update(uint32_t ped)
{
    if (menu.ped && (!menu.no_ragdoll || menu.ped != ped)) {
        if (CALL(ENTITY_EXISTS, menu.ped)) CALL(SET_RAGDOLL, menu.ped, menu.previous_ragdoll);
        menu.ped = 0;
    }
    if (!menu.no_ragdoll || !ped) return;
    if (!menu.ped) {
        menu.previous_ragdoll = CALL(CAN_RAGDOLL, ped) != 0;
        menu.ped = ped;
    }
    CALL(SET_RAGDOLL, ped, 0);
}

static void player_update(uint32_t time)
{
    if (!menu.no_ragdoll && !menu.ped && !menu.god && !menu.god_applied && !menu.infinite) return;
    uint32_t player = CALL0(PLAYER_ID);
    ragdoll_update(CALL0(PLAYER_PED_ID));
    if (menu.god_applied && (!menu.god || menu.god_player != player)) {
        CALL(SET_GOD, menu.god_player, menu.previous_god);
        menu.god_applied = false;
    }
    if (menu.god) {
        if (!menu.god_applied) {
            menu.previous_god = CALL(GET_GOD, player) != 0;
            menu.god_applied = true;
            menu.god_player = player;
        }
        CALL(SET_GOD, player, 1);
    }
    if (menu.infinite && (int32_t)(time - menu.next_fill) >= 0) {
        CALL(FILL_SPECIAL, player, 0, 0);
        menu.next_fill = time + 250;
    }
}

static unsigned page_size(void)
{
    static const unsigned sizes[] = {6, 15, 4, WEATHER_COUNT, 4, 24, 1, PART_LAST + 1, 7, CATEGORY_COUNT, 6, GROUP_COUNT + 2, 1, 4, PLACE_COUNT, FUEL_ROWS, 3, PAINT_ROWS,
                                     GARAGE_SLOTS + 1, TRAIN_ROWS, LOC_ROWS};
    if (menu.page == CATALOG && vehicles.visible_count) return vehicles.visible_count + 1;  // + «Aparecer montado»
    if (menu.page == ARM_LIST && gameplay.count) return gameplay.count;
    return sizes[menu.page];
}

static void page_open(enum Page page)
{
    menu.page = page;
    menu.row = page == WEATHER ? menu.weather_choice : page == TRAFFIC ? vehicles.traffic : 0;  // V2.13: la 5 es el empuje
    if (page == SHOP && vehicles.car && CALL(NUM_KITS, vehicles.car)) CALL(MOD_KIT, vehicles.car, 0);
}

/* V1.5: cuadro de ayuda del propio juego (el recuadro negro de arriba a la izquierda), con pitido. */
static void help_box(const char *text)
{
    CALL(HELP_BEGIN, (uintptr_t)"STRING");
    CALL(TEXT_ADD, (uintptr_t)text);
    CALL(HELP_END, 0, 0, 1, UINT32_MAX);
}

/* V2.19: la lista de colores, desde el catálogo (la vista previa) o desde Los Santos Customs (el que manejas). */
static void paint_open(bool shop, unsigned part)
{
    if (shop) {
        paint.shop = true;
        paint.on = false;  // se usa la misma pintura: la del catálogo se olvida
        if (!paint_read()) return;
    } else {
        if (!paint_begin()) return;
        paint.back = menu.row;
    }
    paint.part = (uint8_t)part;
    paint.repeat_at = 0;
    page_open(PAINTS);
    menu.row = paint.row[part];
}

static void paint_close(void)
{
    const bool shop = paint.shop;
    paint.shop = false;
    page_open(shop ? SHOP : CATALOG);
    menu.row = shop ? (paint.part ? paint.part - 1u : 0) : paint.back;
}

/* Mantener la cruceta sigue bajando, que son muchos. */
static void paint_input(uint32_t time, uint16_t buttons, uint16_t pressed)
{
    enum { CROSS = INPUT_GAMEPAD_DPAD_UP | INPUT_GAMEPAD_DPAD_DOWN | INPUT_GAMEPAD_DPAD_LEFT | INPUT_GAMEPAD_DPAD_RIGHT };
    int step = pressed & INPUT_GAMEPAD_LEFT_SHOULDER ? -1 : pressed & INPUT_GAMEPAD_RIGHT_SHOULDER ? 1 : 0;
    if (step) {
        paint.part = (uint8_t)wrapped(paint.part, step, PAINT_PARTS);
        menu.row = paint.row[paint.part];
        return;
    }
    uint16_t cross = pressed & CROSS;
    if (cross) paint.repeat_at = time + 450;
    else if ((buttons & CROSS) && paint.repeat_at && (int32_t)(time - paint.repeat_at) >= 0) {
        cross = buttons & CROSS;
        paint.repeat_at = time + (cross & (INPUT_GAMEPAD_DPAD_UP | INPUT_GAMEPAD_DPAD_DOWN) ? 90 : 350);
    }
    if (!(buttons & CROSS)) paint.repeat_at = 0;
    if (!cross) return;
    if (cross & INPUT_GAMEPAD_DPAD_UP) menu.row = wrapped(menu.row, -1, PAINT_ROWS);
    else if (cross & INPUT_GAMEPAD_DPAD_DOWN) menu.row = wrapped(menu.row, 1, PAINT_ROWS);
    else menu.row = paint_jump(menu.row, cross & INPUT_GAMEPAD_DPAD_LEFT ? -1 : 1);
    paint_choose(menu.row);
}

static void repair_vehicle(void)
{
    uint32_t ped = CALL0(PLAYER_PED_ID);
    uint32_t car = ped ? CALL(CURRENT_CAR, ped, 0) : 0;
    if (!car) {
        help_box("Súbete a un vehículo para repararlo.");
        return;
    }
    CALL(FIX_CAR, car);
    CALL(FIX_DEFORMATION, car);
    CALL(DIRT_LEVEL, car, bits(0.0f));
    CALL(ENGINE_HEALTH, car, bits(1000.0f));
    CALL(TANK_HEALTH, car, bits(1000.0f));
    help_box("Vehículo reparado.");
}

static void edit_time(int step)
{
    unsigned hour = CALL0(GET_HOUR) % 24u, minute = CALL0(GET_MINUTE) % 60u;
    if (menu.row == 0) hour = (hour + 24 + step) % 24u;
    else minute = (minute + 60 + step) % 60u;
    if (menu.clock != NORMAL) CALL(PAUSE_TIME, 0);
    menu.clock = NORMAL;
    CALL(SET_TIME, hour, minute, 0);
}

static void pin_clock(enum ClockMode mode)
{
    if (menu.clock == mode) {
        CALL(PAUSE_TIME, 0);
        menu.clock = NORMAL;
    } else {
        CALL(SET_TIME, mode == DAY ? 12 : 0, 0, 0);
        CALL(PAUSE_TIME, 1);
        menu.clock = mode;
    }
}

/* V2.13: el clima elegido y «Siempre de día / de noche» se sostienen solos: si una misión, morir, despertar, dormir
 * o entrar y salir de un lugar los cambia, se vuelven a poner enseguida. Se llama también con el menú y la pantalla
 * ocultos (muerte, arresto, cargas), no solo jugando. */
static uint32_t weather_hash(const char *name)
{
    uint32_t hash = 0;  // joaat, en minúsculas como el juego
    for (; *name; ++name) {
        unsigned char c = (unsigned char)*name;
        hash += c >= 'A' && c <= 'Z' ? c + 32u : c;
        hash += hash << 10;
        hash ^= hash >> 6;
    }
    hash += hash << 3;
    hash ^= hash >> 11;
    return hash + (hash << 15);
}

static void world_hold(void)
{
    static unsigned calls;
    if (menu.clock != NORMAL && !sat.stage) {  // el mapa satelital pone su propia hora mientras está abierto
        unsigned target = menu.clock == DAY ? 12 : 0;
        if (CALL0(GET_HOUR) % 24u != target || CALL0(GET_MINUTE) % 60u > 5) CALL(SET_TIME, target, 0, 0);
        CALL(PAUSE_TIME, 1);
    }
    if (menu.weather_choice && ++calls % 8 == 0) {
        const char *code = climates[menu.weather_choice].code;
        CALL(OVERRIDE_WEATHER, (uintptr_t)code);
        if (CALL0(PREV_WEATHER) != weather_hash(code)) CALL(SET_WEATHER, (uintptr_t)code);
    }
}

static void pad_open(unsigned row)
{
    pad.open = true;
    pad.row = (uint8_t)row;
    pad.key = 0;
    pad.length = 0;
    pad.text[0] = 0;
    pad.warning = NULL;
}

static void pad_finish(void)
{
    if (!pad.length) {  // sin cifras: no cambia nada
        pad.open = false;
        return;
    }
    unsigned value = 0;
    for (unsigned i = 0; i < pad.length; ++i) value = value * 10 + (unsigned)(pad.text[i] - '0');
    if (pad.row == PAD_FALL) {  // V2.16
        if (value < FALL_MIN_M || value > FALL_MAX_M) {
            pad.warning = "Escribe un número de 10 a 999999";
            return;
        }
        loc.fall_m = value;
    } else if (pad.row == 3) {
        if (value < 1 || value > TORQUE_MAX) {
            pad.warning = "Escribe un número de 1 a 1000";
            return;
        }
        vehicles.torque = value;
    } else vehicles.kmh = value;  // 0 = libre
    pad.open = false;
}

static void pad_type(unsigned key)
{
    pad.warning = NULL;
    if (key == PAD_DONE) {
        pad_finish();
        return;
    }
    if (key == PAD_DELETE) {
        if (pad.length) pad.text[--pad.length] = 0;
        return;
    }
    unsigned limit = pad.row == 3 ? 4 : PAD_DIGITS;
    if (pad.length >= limit) {
        pad.warning = pad.row == 3 ? "Máximo 1000" : pad.row == PAD_FALL ? "Máximo 999999 m" : "Máximo 999999 km/h";
        return;
    }
    if (pad.length == 1 && pad.text[0] == '0') pad.length = 0;  // sin ceros a la izquierda
    pad.text[pad.length++] = key == PAD_ZERO ? '0' : (char)('1' + key);
    pad.text[pad.length] = 0;
}

/* Cruceta: moverse por las teclas. A: pulsar. X: borrar. Y: listo. B: cancelar. */
static void pad_input(uint16_t pressed)
{
    if (pressed & INPUT_GAMEPAD_B) {
        pad.open = false;
        return;
    }
    unsigned column = pad.key % 3, line = pad.key / 3;
    if (pressed & INPUT_GAMEPAD_DPAD_LEFT) column = (column + 2) % 3;
    if (pressed & INPUT_GAMEPAD_DPAD_RIGHT) column = (column + 1) % 3;
    if (pressed & INPUT_GAMEPAD_DPAD_UP) line = (line + 3) % 4;
    if (pressed & INPUT_GAMEPAD_DPAD_DOWN) line = (line + 1) % 4;
    pad.key = (uint8_t)(line * 3 + column);
    if (pressed & INPUT_GAMEPAD_A) pad_type(pad.key);
    if (pressed & INPUT_GAMEPAD_X) pad_type(PAD_DELETE);
    if (pressed & INPUT_GAMEPAD_Y) pad_type(PAD_DONE);
}

static void menu_input(uint32_t time, uint16_t buttons)
{
    // V1.4: X + derecha en la cruceta, mantenidos 4 segundos.
    const uint16_t chord = INPUT_GAMEPAD_X | INPUT_GAMEPAD_DPAD_RIGHT;
    const bool held = (buttons & chord) == chord;
    uint16_t pressed = buttons & ~menu.buttons, released = menu.buttons & ~buttons;
    menu.buttons = buttons;
    if (placing.active || sat.stage) return;  // V2.2/V2.3: el mando es del modo colocar o del mapa
    // V2.9: mientras mantienes X + derecha el juego no recibe nada (Michael no salta ni hace nada más).
    if (held) CALL(DISABLE_ALL, 0);
    uint64_t now;
    KeQuerySystemTime(&now);  // en unidades de 100 ns; el reloj del juego se frena con la cámara lenta
    if (!held) menu.holding = menu.consumed = false;
    else if (!menu.holding) {
        menu.holding = true;
        menu.held_at = time;
        menu.held_real = now;
    } else if (!menu.consumed && now - menu.held_real >= UINT64_C(40000000)) {
        menu.consumed = true;
        menu.open = !menu.open;
        pad.open = false;  // V2.11: el teclado no sigue abierto si cierras el menú con el atajo
        if (menu.open) {
            menu.opened_at = time;
            page_open(HOME);
        }
        return;
    }
    if (!menu.open || held) return;
    if (pad.open) {
        // La X se usa para borrar, pero X + derecha es el atajo del menú: solo cuenta al soltar la cruceta.
        pad_input(buttons & INPUT_GAMEPAD_DPAD_RIGHT ? pressed & ~INPUT_GAMEPAD_X : pressed);
        return;
    }
    if (pressed & INPUT_GAMEPAD_B) {
        switch (menu.page) {
        case HOME: menu.open = false; break;
        case WORLD: case PLAYER: case VEHICLES: {
            enum Page previous = menu.page;
            page_open(HOME);
            menu.row = previous == VEHICLES ? 2 : previous == WORLD;
            break;
        }
        case WEATHER: case CLOCK: case TRAFFIC: {
            enum Page previous = menu.page;
            page_open(WORLD);
            menu.row = previous == TRAFFIC ? 2 : previous == CLOCK;
            break;
        }
        case CATALOG: page_open(CATEGORIES); menu.row = vehicles.category; break;
        case CATEGORIES: page_open(VEHICLES); break;
        case SHOP: page_open(VEHICLES); menu.row = 1; break;
        case MECHANICS: page_open(VEHICLES); menu.row = 6; break;
        case TELEPORT: page_open(HOME); menu.row = 3; break;
        case FUEL: page_open(HOME); menu.row = 4; break;
        case DRIVING: page_open(VEHICLES); menu.row = 12; break;
        case PAINTS: paint_close(); break;
        case GARAGE: page_open(VEHICLES); menu.row = 17; break;
        case TRAINS: page_open(VEHICLES); menu.row = 23; break;
        case LOCURAS: page_open(PLAYER); menu.row = 14; break;
        case WEAPONS: page_open(PLAYER); menu.row = 4; break;
        case ARM_LIST: page_open(WEAPONS); menu.row = gameplay.group + 2; break;
        case AMMO: page_open(WEAPONS); menu.row = 1; break;
        }
        return;
    }
    if (menu.page == CATALOG) {
        // V2.2: X sola (sin la cruceta, que con X es el atajo de cerrar el menú) al soltarla: modo colocar.
        if (pressed & INPUT_GAMEPAD_X) menu.x_armed = true;
        if (buttons & INPUT_GAMEPAD_DPAD_RIGHT) menu.x_armed = false;
        if ((released & INPUT_GAMEPAD_X) && menu.x_armed) {
            menu.x_armed = false;
            if (menu.row < vehicles.visible_count && placement_start()) return;
        }
        if ((pressed & INPUT_GAMEPAD_Y) && menu.row < vehicles.visible_count) {  // V2.19
            paint_open(false, PAINT_ALL);
            return;
        }
        // LB/RB: los colores de fábrica de ese modelo y después todos los del juego, en la vista previa.
        int step = pressed & INPUT_GAMEPAD_LEFT_SHOULDER ? -1 : pressed & INPUT_GAMEPAD_RIGHT_SHOULDER ? 1 : 0;
        if (step && menu.row < vehicles.visible_count) paint_cycle(step);
    }
    if (menu.page == VEHICLES && (menu.row == 3 || menu.row == 4)) {
        // V2.11: X sola, al soltarla (con la cruceta derecha es el atajo de cerrar el menú): teclado numérico.
        if (pressed & INPUT_GAMEPAD_X) menu.x_armed = true;
        if (buttons & INPUT_GAMEPAD_DPAD_RIGHT) menu.x_armed = false;
        if ((released & INPUT_GAMEPAD_X) && menu.x_armed) {
            menu.x_armed = false;
            pad_open(menu.row);
            return;
        }
    }
    if (menu.page == LOCURAS && menu.row == LOC_ROW_HEIGHT) {  // V2.16: teclado para la altura
        if (pressed & INPUT_GAMEPAD_X) menu.x_armed = true;
        if (buttons & INPUT_GAMEPAD_DPAD_RIGHT) menu.x_armed = false;
        if ((released & INPUT_GAMEPAD_X) && menu.x_armed) {
            menu.x_armed = false;
            pad_open(PAD_FALL);
            return;
        }
    }
    if (menu.page == PAINTS && !(pressed & INPUT_GAMEPAD_A)) {
        paint_input(time, buttons, pressed);
        return;
    }
    if (menu.page == SHOP && menu.row <= WHEEL_PAINT && (pressed & INPUT_GAMEPAD_Y)) {
        paint_open(true, PAINT_PRIMARY + menu.row);
        return;
    }
    unsigned count = page_size();
    if (pressed & INPUT_GAMEPAD_DPAD_UP) menu.row = (menu.row + count - 1) % count;
    if (pressed & INPUT_GAMEPAD_DPAD_DOWN) menu.row = (menu.row + 1) % count;
    if (menu.page == CLOCK && menu.row < 2) {
        if (pressed & INPUT_GAMEPAD_DPAD_LEFT) edit_time(-1);
        if (pressed & (INPUT_GAMEPAD_DPAD_RIGHT | INPUT_GAMEPAD_A)) edit_time(1);
        return;
    }
    int adjust = pressed & INPUT_GAMEPAD_DPAD_LEFT ? -1 :
                 pressed & INPUT_GAMEPAD_DPAD_RIGHT ? 1 : 0;
    if (menu.page == CATALOG && adjust) menu.row = wrapped(menu.row, 6 * adjust, count);
    if (menu.page == SHOP && (adjust || (pressed & INPUT_GAMEPAD_A))) {
        shop_adjust(menu.row, adjust ? adjust : 1);
        return;
    }
    if (menu.page == GARAGE && menu.row > 0 && (pressed & INPUT_GAMEPAD_Y)) {
        garage_delete(menu.row - 1);
        return;
    }
    if (menu.page == VEHICLES && menu.row == 18 && adjust) {
        car_jump.choice = (uint8_t)wrapped(car_jump.choice, adjust, JUMP_CHOICES);
        return;
    }
    if (menu.page == VEHICLES && menu.row == 8 && adjust) {
        chaos.push = (uint8_t)((chaos.push + 3 + adjust) % 3);
        return;
    }
    if (menu.page == VEHICLES && menu.row >= 19 && menu.row <= 22 && adjust) {  // V2.14
        if (menu.row == 19) light_power_adjust(adjust, (buttons & INPUT_GAMEPAD_RIGHT_SHOULDER) != 0);
        else if (menu.row == 20) light_color_adjust(adjust);
        else if (menu.row == 21) { lights.traffic_off = !lights.traffic_off; lights_changed(); }
        else lights.glue = (uint8_t)wrapped(lights.glue, adjust, 3);
        return;
    }
    if (menu.page == TRAINS && menu.row == TRAIN_ROW_SPEED && adjust) {
        trains.crazy = !trains.crazy;
        return;
    }
    if (menu.page == TRAINS && menu.row == TRAIN_ROW_PHYSICS && adjust) {  // V2.18
        train_physics_toggle();
        return;
    }
    if (menu.page == TRAFFIC && menu.row == 5 && adjust) {  // V2.13
        chaos.traffic_push = (uint8_t)((chaos.traffic_push + 3 + adjust) % 3);
        return;
    }
    if (menu.page == LOCURAS && adjust) {  // V2.16
        switch (menu.row) {
        case LOC_ROW_VOLARE: loc.volare = (uint8_t)wrapped(loc.volare, adjust, 4); return;
        case LOC_ROW_GRAVITY: loc.gravity = (uint8_t)wrapped(loc.gravity, adjust, 4); return;
        case LOC_ROW_CHUTE: loc.chute = (uint8_t)wrapped(loc.chute, adjust, 4); return;
        case LOC_ROW_HEIGHT: fall_adjust(adjust, (buttons & INPUT_GAMEPAD_RIGHT_SHOULDER) != 0); return;
        }
    }
    if (menu.page == PLAYER && (menu.row == 8 || menu.row == 10 || menu.row == 13) && adjust) {
        if (menu.row == 8) jump_adjust(adjust * ((buttons & INPUT_GAMEPAD_RIGHT_SHOULDER) ? 5 : 1));
        else if (menu.row == 13) slowmo_adjust(adjust);
        else run_adjust(adjust);
        return;
    }
    if (menu.page == VEHICLES && menu.row == 10 && adjust) {
        puppy_limit_adjust(adjust);
        return;
    }
    if (menu.page == VEHICLES && (menu.row == 3 || menu.row == 4) && adjust) {
        bool fast = (buttons & INPUT_GAMEPAD_RIGHT_SHOULDER) != 0;
        if (menu.row == 3) {
            int next = (int)vehicles.torque + adjust * (fast ? 50 : 1);
            vehicles.torque = next < 1 ? 1 : next > TORQUE_MAX ? TORQUE_MAX : (unsigned)next;
        } else {
            int next = (int)vehicles.kmh + adjust * (fast ? 50 : 5);
            vehicles.kmh = next < 0 ? 0 : next > KMH_MAX ? KMH_MAX : (unsigned)next;
        }
        return;
    }
    if (!(pressed & INPUT_GAMEPAD_A)) return;
    switch (menu.page) {
    case HOME:
        if (menu.row == 5) {
            satellite_open(time);
            break;
        }
        page_open(menu.row == 4 ? FUEL : menu.row == 3 ? TELEPORT : menu.row == 2 ? VEHICLES : menu.row ? WORLD : PLAYER); break;
    case FUEL:
        if (menu.row == 0) fuel.enabled = !fuel.enabled;
        else if (menu.row == 1) fuel.hud = !fuel.hud;
        else if (menu.row == 2) fuel.mode = (enum FuelMode)((fuel.mode + 1) % 3);
        else if (menu.row == 3) fuel_fill_current();
        else if (menu.row == 4) fuel.infinite = !fuel.infinite;
        else fuel.blips = !fuel.blips;
        break;
    case WORLD:
        if (menu.row == 3) reveal_toggle();  // V2.13
        else page_open(menu.row == 2 ? TRAFFIC : menu.row ? CLOCK : WEATHER);
        break;
    case PLAYER:
        if (menu.row == 0) menu.no_ragdoll = !menu.no_ragdoll;
        else if (menu.row == 1) menu.god = !menu.god;
        else if (menu.row == 2) {
            menu.infinite = !menu.infinite;
            menu.next_fill = time;
        } else if (menu.row == 3) gameplay.no_police = !gameplay.no_police;
        else if (menu.row == 4) page_open(WEAPONS);
        else if (menu.row == 5) powers.punch = !powers.punch;
        else if (menu.row == 6) powers.fire_punch = !powers.fire_punch;
        else if (menu.row == 7) powers.jump = !powers.jump;
        else if (menu.row == 8) powers.jump_m = powers.jump_m >= JUMP_MAX ? JUMP_MIN : powers.jump_m + 1;
        else if (menu.row == 9) powers.run = !powers.run;
        else if (menu.row == 11) replay.enabled = !replay.enabled;
        else if (menu.row == 12) slowmo.on = !slowmo.on;
        else if (menu.row == 14) page_open(LOCURAS);  // V2.16
        else if (menu.row == 13) slowmo_adjust(1);
        else powers.run_kmh = powers.run_kmh >= RUN_MAX ? RUN_MIN : powers.run_kmh + RUN_STEP;
        break;
    case WEATHER:
        menu.weather_choice = menu.row;
        if (menu.row) {
            CALL(OVERRIDE_WEATHER, (uintptr_t)climates[menu.row].code);  // V2.13: forzado
            CALL(SET_WEATHER, (uintptr_t)climates[menu.row].code);
        } else {
            CALL0(CLEAR_OVERRIDE);
            CALL0(CLEAR_WEATHER);
        }
        break;
    case CLOCK: pin_clock(menu.row == 2 ? DAY : NIGHT); break;
    case VEHICLES:
        switch (menu.row) {
        case 0: page_open(CATEGORIES); break;
        case 1: page_open(SHOP); break;
        case 2: vehicles.immortal = !vehicles.immortal; break;
        case 3: vehicles.torque = 1; break;
        case 4: vehicles.kmh = 0; break;
        case 5: autodrive_toggle(); break;
        case 6: page_open(MECHANICS); break;
        case 7: repair_vehicle(); break;
        case 8: chaos.push = (uint8_t)((chaos.push + 1) % 3); break;
        case 9: puppy_toggle(); break;
        case 10: puppy_limit_adjust(1); break;
        case 11: puppy_release_all(); break;
        case 12: page_open(DRIVING); break;
        case 13: extras.repair = !extras.repair; break;
        case 14: extras.chute = !extras.chute; break;
        case 15: extras.eject = !extras.eject; break;
        case 16: extras.rain = !extras.rain; break;
        case 17: garage_status = NULL; page_open(GARAGE); break;
        case 18: car_jump.choice = (uint8_t)wrapped(car_jump.choice, 1, JUMP_CHOICES); break;
        case 19: light_power_adjust(1, false); break;  // V2.14
        case 20: light_color_adjust(1); break;
        case 21: lights.traffic_off = !lights.traffic_off; lights_changed(); break;
        case 22: lights.glue = (uint8_t)wrapped(lights.glue, 1, 3); break;
        case 23: trains.status = NULL; page_open(TRAINS); break;
        }
        break;
    case PAINTS: {
        const bool shop = paint.shop;
        paint_close();
        if (shop) break;  // ya quedó pintado
    }   // sigue: sale con ese color
    __attribute__((fallthrough));
    case CATALOG:
        if (menu.row >= vehicles.visible_count) {  // última fila
            if (vehicles.visible_count) vehicles.mount = !vehicles.mount;
            break;
        }
        if (train_from_catalog(catalog_label(menu.row), time)) {  // V2.14: la locomotora o el metro, en su riel
            preview_clear();
            menu.open = false;
            break;
        }
        vehicles.spawn_combo = preview.car && preview.model == model_hash(catalog_label(menu.row)) ? preview.combo + 1 : 0;
        preview_clear();
        spawn_vehicle(menu.row, time);
        if (vehicles.mount) menu.open = false;  // aparece montado: se cierra todo
        break;
    case CATEGORIES:
        category_filter(menu.row);
        if (vehicles.auto_car) stop_autodrive();
        page_open(CATALOG);
        break;
    case TRAFFIC:
        if (menu.row == 5) chaos.traffic_push = (uint8_t)((chaos.traffic_push + 1) % 3);  // V2.13
        else if (menu.row == 6) crazy_toggle();  // V2.14
        else vehicles.traffic = menu.row;
        break;
    case DRIVING: drive_choose(menu.row); break;
    case LOCURAS:  // V2.16
        if (menu.row == LOC_ROW_SAFE) loc.safe = !loc.safe;
        else if (menu.row == LOC_ROW_PEDS) loc.peds = !loc.peds;
        else if (menu.row == LOC_ROW_METEOR) loc.meteor = !loc.meteor;
        else if (menu.row == LOC_ROW_LAUNCH) free_fall_launch();
        else if (menu.row == LOC_ROW_VOLARE) loc.volare = (uint8_t)wrapped(loc.volare, 1, 4);
        else if (menu.row == LOC_ROW_GRAVITY) loc.gravity = (uint8_t)wrapped(loc.gravity, 1, 4);
        else if (menu.row == LOC_ROW_CHUTE) loc.chute = (uint8_t)wrapped(loc.chute, 1, 4);
        break;
    case TRAINS:  // V2.14
        if (menu.row < TRAIN_KINDS) {
            train_request(menu.row, time);
            menu.open = false;  // sale montado: se cierra el menú
        } else if (menu.row == TRAIN_ROW_SPEED) trains.crazy = !trains.crazy;
        else if (menu.row == TRAIN_ROW_PHYSICS) train_physics_toggle();  // V2.18
        else if (menu.row == TRAIN_ROW_BOARD) {
            train_board();
            if (train_alive()) menu.open = false;
        } else {
            train_delete();
            trains.status = "Tren borrado";
        }
        break;
    case GARAGE:
        if (menu.row == 0) garage_store();
        else if (garage.cars[menu.row - 1].used) {
            preview_clear();
            garage_take(menu.row - 1, time);
            menu.open = false;  // sale montado: se cierra el menú
        }
        break;
    case SHOP: break;
    case TELEPORT:
        teleport_start(time, menu.row);
        menu.open = false;
        break;
    case MECHANICS:
        if (menu.row == 0) gameplay.signals = !gameplay.signals;
        else if (menu.row == 2) gameplay.interactive = !gameplay.interactive;
        else if (menu.row == 3) travel.instant = !travel.instant;
        else if (menu.row == 4) travel.keep = !travel.keep;
        else if (menu.row == 5) travel.quick_limit = !travel.quick_limit;
        else if (vehicles.car && (CALL(VEHICLE_CLASS, vehicles.car) == 15 || CALL(VEHICLE_CLASS, vehicles.car) == 16)) {
            hatch_toggle(vehicles.car);  // V2.7: aviones y helicópteros, todas sus puertas y compuertas
        } else if (vehicles.car) {
            for (unsigned door = 0; door < 6; ++door)
                if (door_bone(vehicles.car, door) >= 0) CALL(DOOR_OPEN, vehicles.car, door, 0, 0);
        }
        break;
    case WEAPONS:
        if (menu.row == 0) {
            uint32_t ped = CALL0(PLAYER_PED_ID);
            for (unsigned i = 0; i < ARM_COUNT; ++i) grant_weapon(ped, i);
        } else if (menu.row == 1) page_open(AMMO);
        else {
            arms_filter(menu.row - 2);
            page_open(ARM_LIST);
        }
        break;
    case ARM_LIST:
        if (menu.row < gameplay.count)
            grant_weapon(CALL0(PLAYER_PED_ID), gameplay.available[menu.row]);
        break;
    case AMMO:
        if (menu.row == 0) gameplay.explosive = !gameplay.explosive;
        else if (menu.row == 1) gameplay.fire = !gameplay.fire;
        else if (menu.row == 2) gameplay.infinite = !gameplay.infinite;
        else { gameplay.rapid = !gameplay.rapid; gameplay.last_shot = time; }
        break;
    }
}

static void box(float x, float y, float w, float h, unsigned r, unsigned g, unsigned b, unsigned a)
{
    CALL(RECT, bits(x), bits(y), bits(w), bits(h), r, g, b, a, 0);
}

// Un cuadrito de ese color, con borde para que los oscuros no se pierdan en el fondo.
static void swatch(float x, float y, uint32_t rgb)
{
    box(x, y, .0135f, .024f, 210, 214, 224, 255);
    box(x, y, .0113f, .020f, rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255);
}

static void caption_color(float x, float y, float size, const char *text,
                          unsigned r, unsigned g, unsigned b)
{
    CALL(TEXT_FONT, 0);
    CALL(TEXT_SCALE, bits(size), bits(size));
    CALL(TEXT_COLOUR, r, g, b, 255);
    CALL(TEXT_BEGIN, (uintptr_t)"STRING");
    CALL(TEXT_ADD, (uintptr_t)text);
    CALL(TEXT_END, bits(x), bits(y), 0);
}

static void caption(float x, float y, float size, const char *text, bool accent)
{
    caption_color(x, y, size, text, accent ? 114 : 241, accent ? 219 : 247, 255);
}

static void selected_caption(float x, float y, float size, const char *text, uint32_t time)
{
    static const int colors[][3] = {
        {255,125,205}, {216,125,255}, {165,112,241}, {102,153,255}, {95,240,255}
    };
    unsigned phase = (time / 360u) % 8u;
    unsigned start = phase < 4 ? phase : 8 - phase;
    unsigned end = phase < 4 ? start + 1 : start - 1;
    int progress = (int)(time % 360u);
    unsigned rgb[3];
    for (unsigned i = 0; i < 3; ++i)
        rgb[i] = colors[start][i] + (colors[end][i] - colors[start][i]) * progress / 360;
    caption_color(x, y, size, text, rgb[0], rgb[1], rgb[2]);
}

static void number(char text[14], unsigned n, unsigned width, const char *suffix)
{
    char reversed[10];
    unsigned count = 0, i = 0;
    do {
        reversed[count++] = '0' + n % 10;
        n /= 10;
    } while (n);
    while (count < width) reversed[count++] = '0';
    while (count) text[i++] = reversed[--count];
    while (*suffix && i < 13) text[i++] = *suffix++;
    text[i] = 0;
}

static void centered(float x, float y, float size, const char *text, bool selected, uint32_t time)
{
    CALL(TEXT_CENTRE, 1);
    if (selected) selected_caption(x, y, size, text, time);
    else caption(x, y, size, text, false);
}

/* El teclado ocupa el sitio de las filas: arriba lo escrito y debajo las 12 teclas en 4 filas de 3. */
static void draw_pad(unsigned slide, uint32_t elapsed)
{
    static const float center[] = {.12f, .18f, .215f, .23f}, left[] = {-.043f, .017f, .052f, .067f};
    static const float key_y[] = {.311f, .360f, .409f, .458f}, label_y[] = {.294f, .343f, .392f, .441f};
    char line[24];
    const char *name = pad.row == 3 ? "Aceleración: " : pad.row == PAD_FALL ? "Altura: " : "Velocidad: ";
    unsigned n = 0;
    for (; name[n]; ++n) line[n] = name[n];
    for (unsigned i = 0; pad.text[i]; ++i) line[n++] = pad.text[i];
    line[n++] = (elapsed / 400u) % 2u ? ' ' : '_';
    const char *unit = pad.row == 3 ? "x" : pad.row == PAD_FALL ? " m" : " km/h";
    for (unsigned i = 0; unit[i] && n < sizeof line - 1; ++i) line[n++] = unit[i];
    line[n] = 0;
    box(center[slide], .262f, .354f, .046f, 12, 24, 59, 255);
    caption(left[slide], .245f, .37f, line, false);
    for (unsigned k = 0; k < PAD_KEYS; ++k) {
        // Sin coma flotante en tiempo de ejecución: las columnas van en tabla por cada paso de la animación.
        static const float column_x[4][3] = {{.002f, .12f, .238f}, {.062f, .18f, .298f},
                                             {.097f, .215f, .333f}, {.112f, .23f, .348f}};
        float x = column_x[slide][k % 3];
        if (k == pad.key) box(x, key_y[k / 3], .112f, .044f, 12, 24, 59, 255);
        centered(x, label_y[k / 3], .37f, pad_keys[k], k == pad.key, elapsed);
    }
    caption(left[slide], .500f, .31f, pad.warning ? pad.warning :
            pad.row == 3 ? "De 1 a 1000" : pad.row == PAD_FALL ? "De 10 a 999999 m" : "0 = libre. Sin límite: hasta 999999 km/h", true);
    caption(left[slide], .550f, .31f, "A: pulsar  X: borrar  Y: listo  B: cancelar", false);
}

static void draw_menu(uint32_t elapsed)
{
    static const char *const paint_hints[2][PAINT_PARTS] = {
        {"LB/RB: todo el carro   Izq/der: grupo   A: generar", "LB/RB: color principal   Izq/der: grupo   A: generar",
         "LB/RB: color secundario   Izq/der: grupo   A: generar", "LB/RB: perlado   Izq/der: grupo   A: generar",
         "LB/RB: rines   Izq/der: grupo   A: generar"},
        {"LB/RB: todo el carro   Izq/der: grupo   A: listo", "LB/RB: color principal   Izq/der: grupo   A: listo",
         "LB/RB: color secundario   Izq/der: grupo   A: listo", "LB/RB: perlado   Izq/der: grupo   A: listo",
         "LB/RB: rines   Izq/der: grupo   A: listo"},
    };
    static const char *const titles[] = {"Menú principal","Jugador","Mundo","Climas","Tiempo","Vehículos","Aparecer vehículo","Los Santos Customs","Tráfico","Categorías","Mecánicas","Armas","Elegir arma","Balas","Teletransporte","Gasolina","Conducción","Colores","Garaje","Trenes","Locuras"};
    static const char *const home[] = {"Jugador", "Mundo", "Vehículos", "Teletransporte", "Gasolina", "Mapa satelital"};
    static const char *const player[] = {"Sin caídas físicas", "Invulnerabilidad", "Habilidad especial infinita","Sin policía","Armas",
                                         "Súper puño", "Puño de fuego", "Súper salto", "Altura del salto",
                                         "Súper corrida", "Velocidad de la corrida", "Rebobinado",
                                         "Cámara lenta", "Velocidad de cámara lenta", "Locuras"};
    static const char *const world[] = {"Climas", "Tiempo", "Tráfico", "Revelar todo el mapa"};
    static const char *const clock[] = {"Hora", "Minutos", "Siempre de día", "Siempre de noche"};
    static const float y[] = {.245f,.294f,.343f,.392f,.441f,.490f};
    static const float row_y[] = {.262f,.311f,.360f,.409f,.458f,.507f};
    static const float center[] = {.12f,.18f,.215f,.23f};
    static const float left[] = {-.043f,.017f,.052f,.067f};
    static const float swatch_x[] = {-.036f,.024f,.059f,.074f}, paint_x[] = {-.024f,.036f,.071f,.086f};  // left + .007 y + .019
    static const float right[] = {.196f,.256f,.291f,.306f};
    static const float rail[] = {-.055f,.005f,.040f,.055f};
    unsigned slide = elapsed < 160 ? elapsed / 40 : 3;
    box(center[slide], .338f, .36f, .515f, 0, 0, 0, 255);
    box(center[slide], .124f, .36f, .086f, 0, 0, 0, 255);
    caption(left[slide], .096f, .53f, "AETHER 360", false);
    caption(left[slide], .181f, .38f, titles[menu.page], true);
    if (pad.open) {
        draw_pad(slide, elapsed);
        return;
    }
    unsigned start = menu.row >= VISIBLE_WEATHER ?
                     menu.row - VISIBLE_WEATHER + 1 : 0;
    for (unsigned i = start; i < page_size() && i < start + VISIBLE_WEATHER; ++i) {
        unsigned slot = i - start;
        if (i == menu.row) {
            box(center[slide], row_y[slot], .354f, .046f, 12, 24, 59, 255);
            box(rail[slide], row_y[slot], .006f, .046f, 12, 24, 59, 255);
        }
        const char *label = NULL, *value = NULL;
        char digits[14];
        float label_x = left[slide];
        switch (menu.page) {
        case HOME: label = home[i]; break;
        case PLAYER:
            label = player[i];
            if (i < 4) value = (i == 0 ? menu.no_ragdoll : i == 1 ? menu.god :
                               i == 2 ? menu.infinite : gameplay.no_police) ? "Sí" : "No";
            if (i == 5 || i == 6 || i == 7 || i == 9)
                value = (i == 5 ? powers.punch : i == 6 ? powers.fire_punch : i == 7 ? powers.jump : powers.run) ? "Sí" : "No";
            if (i == 8) { number(digits, powers.jump_m, 1, " m"); value = digits; }
            if (i == 10) { number(digits, powers.run_kmh, 1, " km/h"); value = digits; }
            if (i == 11) value = replay.enabled ? "Sí" : "No";
            if (i == 12) value = slowmo.on ? "Sí" : "No";
            if (i == 13) { number(digits, slow_levels[slowmo.level].percent, 1, " %"); value = digits; }
            break;
        case WORLD:
            label = world[i];
            if (i == 3) {
                number(digits, reveal_percent(), 1, " %");
                value = reveal.done ? "Listo" : reveal.active || reveal.next ? digits : "No";
            }
            break;
        case WEATHER:
            label = climates[i].label;
            if (i == menu.weather_choice) value = "Elegido";
            break;
        case VEHICLES:
            label = vehicle_names[i];
            if (i == 2) value = vehicles.immortal ? "Sí" : "No";
            if (i == 3) { number(digits, vehicles.torque, 1, "x"); value = digits; }
            if (i == 4) {
                number(digits, vehicles.kmh, 1, " km/h");
                value = vehicles.kmh && !vehicles.auto_car ? digits : "Libre";
            }
            if (i == 5) value = !vehicles.auto_car ? "No" : vehicles.auto_mode == 2 ? "Cerdo" : "Normal";
            if (i == 8) value = push_names[chaos.push];
            if (i == 9) value = chaos.puppy ? "Sí" : "No";
            if (i == 10) { number(digits, chaos.puppy_limit, 1, ""); value = digits; }
            if (i == 11) { number(digits, chaos.puppy_count, 1, " ahora"); value = digits; }
            if (i == 18) {
                number(digits, jump_heights[car_jump.choice], 1, " m");
                value = car_jump.choice ? digits : "No";
            }
            if (i == 19) {  // V2.14
                number(digits, light_steps[lights.power], 1, "x");
                value = lights.power ? digits : "Normal";
            }
            if (i == 20) value = light_colors[lights.color].label;
            if (i == 21) value = lights.traffic_off ? "No" : "Sí";
            if (i == 22) value = glue_names[lights.glue];
            if (i >= 13 && i <= 16)
                value = (i == 13 ? extras.repair : i == 14 ? extras.chute : i == 15 ? extras.eject : extras.rain) ? "Sí" : "No";
            break;
        case MECHANICS:
            label = mechanical_names[i];
            if (i != 1) value = (i == 0 ? gameplay.signals : i == 2 ? gameplay.interactive : i == 3 ? travel.instant :
                                 i == 4 ? travel.keep : travel.quick_limit) ? "Sí" : "No";
            break;
        case TELEPORT: label = places[i].label; break;
        case GARAGE:
            if (i == 0) { label = "Guardar el vehículo actual"; break; }
            label = garage_name(i - 1);
            number(digits, i, 1, "");
            value = digits;
            break;
        case DRIVING:
            label = drive_names[i];
            value = drive.mode == i + 1 ? "Sí" : "No";
            break;
        case FUEL:
            label = fuel_rows[i];
            if (i == 2) value = fuel_mode_names[fuel.mode];
            else if (i != 3) value = (i == 0 ? fuel.enabled : i == 1 ? fuel.hud : i == 4 ? fuel.infinite : fuel.blips) ? "Sí" : "No";
            break;
        case WEAPONS: label = i == 0 ? "Dar todas las armas" : i == 1 ? "Balas" : weapon_groups[i - 2]; break;
        case ARM_LIST:
            label = i < gameplay.count ? arms[gameplay.available[i]].label : "Sin armas disponibles";
            break;
        case AMMO:
            label = ammo_names[i];
            value = (i == 0 ? gameplay.explosive : i == 1 ? gameplay.fire :
                     i == 2 ? gameplay.infinite : gameplay.rapid) ? "Sí" : "No";
            break;
        case CATALOG:
            if (vehicles.visible_count && i == vehicles.visible_count) {
                label = "Aparecer montado";
                value = vehicles.mount ? "Sí" : "No";
                break;
            }
            label = catalog_label(i);
            if (i == menu.row && preview.car && paint_chosen(preview.model)) {
                value = paint_row_label(paint.row[PAINT_ALL]);
                break;
            }
            if (i == menu.row && preview.car && preview.colors > 1) {
                number(digits, preview.combo + 1u, 1, "");
                unsigned n = 0;
                while (digits[n]) ++n;
                static const char of[] = " de ";
                for (unsigned k = 0; of[k] && n < 13; ++k) digits[n++] = of[k];
                char total[14];
                number(total, preview.colors, 1, "");
                for (unsigned k = 0; total[k] && n < 13; ++k) digits[n++] = total[k];
                digits[n] = 0;
                value = digits;
            }
            break;
        case CATEGORIES: label = categories[i]; break;
        case PAINTS:
            label = paint_row_label(i);
            value = paint_groups[paints[i].group];
            swatch(swatch_x[slide], row_y[slot], paint_rgb[paints[i].color]);  // V2.20
            label_x = paint_x[slide];
            break;
        case LOCURAS:  // V2.16
            label = locuras_rows[i];
            if (i == LOC_ROW_VOLARE) value = volare_names[loc.volare];
            if (i == LOC_ROW_SAFE) value = loc.safe ? "Sí" : "No";
            if (i == LOC_ROW_PEDS) value = loc.peds ? "Sí" : "No";
            if (i == LOC_ROW_GRAVITY) value = gravity_names[loc.gravity];
            if (i == LOC_ROW_CHUTE) value = chute_names[loc.chute];
            if (i == LOC_ROW_HEIGHT) { number(digits, loc.fall_m, 1, " m"); value = digits; }
            if (i == LOC_ROW_METEOR) value = loc.meteor ? "Sí" : "No";
            break;
        case TRAINS:
            label = i < TRAIN_KINDS ? train_kinds[i].label : train_rows[i - TRAIN_KINDS];
            if (i == TRAIN_ROW_SPEED) value = trains.crazy ? "Loca" : "Normal";
            if (i == TRAIN_ROW_PHYSICS) value = trains.game_physics ? "Sí" : "No";
            if (i == TRAIN_ROW_BOARD || i == TRAIN_ROW_DELETE) if (!train_alive()) value = "Sin tren";
            break;
        case TRAFFIC:
            if (i == 6) {
                label = "Tráfico alocado";
                value = lights.crazy ? "Sí" : "No";
                break;
            }
            if (i == 5) {
                label = "Empuje del tráfico";
                value = push_names[chaos.traffic_push];
                break;
            }
            label = traffic_names[i];
            if (vehicles.traffic == i) value = "Elegido";
            break;
        case SHOP: {
            int count;
            int current = shop_value(vehicles.car, i, &count);
            label = part_label(i);
            if (count <= 0) value = "—";
            else if (i == TURBO || i == XENON || (i >= EXTRA_FIRST && i <= EXTRA_LAST))
                value = current ? "Sí" : "No";
            else {
                number(digits, current < 0 ? 0 : (unsigned)current, 1, "");
                const char *paint = i <= WHEEL_PAINT ? paint_label(current) : NULL;
                value = paint ? paint : digits;
            }
            break;
        }
        case CLOCK:
            label = clock[i];
            if (i < 2) {
                number(digits, i ? CALL0(GET_MINUTE) % 60u : CALL0(GET_HOUR) % 24u, 2, "");
                value = digits;
            } else value = menu.clock == (i == 2 ? DAY : NIGHT) ? "Sí" : "No";
            break;
        }
        if (i == menu.row) {
            selected_caption(label_x, y[slot], .37f, label, elapsed);
            if (value) selected_caption(right[slide], y[slot], .34f, value, elapsed);
        } else {
            caption(label_x, y[slot], .37f, label, false);
            if (value) caption(right[slide], y[slot], .34f, value, true);
        }
    }
    const char *hint = menu.page == MECHANICS ? (menu.row == 0 ? "RB + izquierda / derecha" :
                       menu.row == 2 ? "Mantén Y cerca de una puerta" :
                       menu.row == 3 ? "Arranca sin esperar al subirte" :
                       menu.row == 4 ? "El motor y las luces siguen al bajarte" :
                       menu.row == 5 ? "Al volante: RB + arriba / abajo" :
                       vehicles.car ? "A: abrir las puertas (aviones: abrir o cerrar todas)" : "Ponte al volante para abrir las puertas") :
                       menu.page == CATALOG ? (vehicles.status ? vehicles.status :
                                              menu.row >= vehicles.visible_count ? "A: Sí / No (al generar, quedas al volante)" :
                                              "Y: colores  LB/RB: otro color  X: colocar  A: generar") :
                       menu.page == PAINTS ? paint_hints[paint.shop][paint.part] :
                       menu.page == SHOP ? (vehicles.car ? (menu.row <= WHEEL_PAINT ? "Y: lista de colores   Izq/der: ajustar" : "Izq/der: ajustar   B: volver") : "Ponte al volante para personalizar") :
                       menu.page == VEHICLES && menu.row == 5 ? "Va al destino del GPS. Freno o volante: tomar control" :
                       menu.page == VEHICLES && menu.row == 7 ? "A: reparar el vehículo" :
                       menu.page == VEHICLES && menu.row == 8 ? "Lo que tengas delante sale disparado" :
                       menu.page == VEHICLES && menu.row == 9 ? "Tus últimos carros te siguen solos" :
                       menu.page == VEHICLES && menu.row == 10 ? "Izq/der: de 1 a 10" :
                       menu.page == VEHICLES && menu.row == 11 ? "A: dejan de seguirte" :
                       menu.page == TELEPORT ? "A: ir   B: volver" :
                       menu.page == TRAFFIC && menu.row == 6 ? "Se pasan semáforos, adelantan y van a fondo (como en Bogotá)" :
                       menu.page == VEHICLES && menu.row == 19 ? "Izq/der: de 1 a 1000000 (RB: paso grande). Prende las luces" :
                       menu.page == VEHICLES && menu.row == 20 ? "Faros y neón de color (izq/der para elegir)" :
                       menu.page == VEHICLES && menu.row == 21 ? "La potencia y los colores también al tráfico" :
                       menu.page == VEHICLES && menu.row == 22 ? "En el aire se van al suelo (menos los barcos)" :
                       menu.page == VEHICLES && menu.row == 23 ? "Trenes de verdad en el riel, para manejarlos" :
                       menu.page == TRAINS ? (trains.status ? trains.status :
                                              menu.row < TRAIN_KINDS ? "A: sacarlo en el riel más cercano y montarte" :
                                              menu.row == TRAIN_ROW_SPEED ? "Normal: carga 150 km/h, metro 240. Loca: 540 km/h" :
                                              menu.row == TRAIN_ROW_PHYSICS ? "Sí: los gatillos ponen la meta y el tren acelera y frena con tu handling" :
                                              menu.row == TRAIN_ROW_BOARD ? "A: volver a la cabina" : "A: borrar el tren") :
                       menu.page == TRAFFIC && menu.row == 5 ? "Los carros empujan lo que tengan delante (a ti también)" :
                       menu.page == WORLD && menu.row == 3 ? (reveal.active ? "Revelando… A: pausar" :
                                                             reveal.done ? "Listo. Guarda la partida. A: otra vez" :
                                                             "A: empezar (unos 6 min; puedes seguir jugando)") :
                       menu.page == GARAGE ? (garage_status ? garage_status :
                                              menu.row == 0 ? "Guarda colores, piezas y placa (10 puestos)" :
                                              garage.cars[menu.row - 1].used ? "A: sacarlo y montarte   Y: borrar" :
                                              "Puesto vacío") :
                       menu.page == VEHICLES && menu.row == 17 ? "Tus vehículos guardados, aunque apagues" :
                       menu.page == VEHICLES && menu.row == 18 ? "Al volante, L3 (hundir el stick izquierdo): saltar" :
                       menu.page == VEHICLES && menu.row == 12 ? "Aire, paredes y agua" :
                       menu.page == VEHICLES && menu.row == 13 ? "Tu vehículo se repara solo" :
                       menu.page == VEHICLES && menu.row == 14 ? "En el aire, A: abrir o cortar el paracaídas" :
                       menu.page == VEHICLES && menu.row == 15 ? "A más de 15 m del suelo, Y: saltar con paracaídas" :
                       menu.page == VEHICLES && menu.row == 16 ? "Caen carros del cielo a tu alrededor" :
                       menu.page == DRIVING ? (menu.row == 0 ? "RT/LT: acelerar/frenar  Stick: girar, subir y bajar" :
                                               menu.row == 1 ? "Maneja de frente contra una pared para subirte" :
                                               "Al entrar al agua: RT/LT y el stick") :
                       menu.page == PLAYER && menu.row == 5 ? "Tu golpe lanza lejísimos lo que tengas delante" :
                       menu.page == PLAYER && menu.row == 6 ? "Lo que golpees se prende (a ti no te quema)" :
                       menu.page == PLAYER && menu.row == 7 ? "Salta con X; la caída no te hace daño" :
                       menu.page == PLAYER && menu.row == 8 ? "Izq/der: de 2 a 40 m (RB: de 5 en 5)" :
                       menu.page == PLAYER && menu.row == 9 ? "Corre (A) a la velocidad elegida" :
                       menu.page == PLAYER && menu.row == 10 ? "Izq/der: de 10 a 80 km/h" :
                       menu.page == PLAYER && menu.row == 11 ? "Mantén LB+RB: hasta 30 s atrás" :
                       menu.page == PLAYER && menu.row == 12 ? "Todo el juego más despacio (el menú va normal)" :
                       menu.page == PLAYER && menu.row == 13 ? "Izq/der: 80, 60, 40, 20 o 10 %" :
                       menu.page == PLAYER && menu.row == 14 ? "Volaré, gravedad, paracaídas loco, caída libre…" :
                       menu.page == LOCURAS ? (menu.row == LOC_ROW_VOLARE ? "Al salir volando sigues de largo. Izq/der: nivel" :
                                               menu.row == LOC_ROW_SAFE ? "No te haces daño mientras vuelas" :
                                               menu.row == LOC_ROW_PEDS ? "Los peatones cerca de ti también vuelan" :
                                               menu.row == LOC_ROW_GRAVITY ? "Sobre todo carros y objetos. Izq/der: elegir" :
                                               menu.row == LOC_ROW_CHUTE ? "Con el paracaídas abierto. Izq/der: elegir" :
                                               menu.row == LOC_ROW_HEIGHT ? "Izq/der: 100 m (RB: 10000). X: escribirla" :
                                               menu.row == LOC_ROW_LAUNCH ? "A: subir a esa altura (con vehículo si vas en uno)" :
                                               "Cae sin límite, te prendes y explotas al llegar") :
                       menu.page == FUEL ? (menu.row == 2 ? "A: cambiar (Realista gasta más)" :
                                            menu.row == 3 ? "A: llenar el tanque del vehículo actual" :
                                            menu.row == 5 ? "Iconos de las 27 gasolineras" :
                                            "A: elegir   B: volver") :
                       menu.page == VEHICLES && (menu.row == 3 || menu.row == 4) ? "X: teclado  RB: paso grande  A: restablecer" :
                       menu.page == CLOCK ? "Cruceta: ajustar   B: volver" : "A: elegir   B: volver";
    if (menu.page == CATALOG && menu.row < vehicles.visible_count && !preview.camera)
        caption(left[slide], .600f, .31f,
                preview.failed ? "Vista previa no disponible" : "Preparando vista previa…", true);
    caption(left[slide], .550f, .31f, hint, false);
}

static void menu_frame(uint32_t time)
{
    if (menu.sampled && time == menu.last_frame) return;
    menu.sampled = true;
    menu.last_frame = time;
    INPUT_STATE state;
    bool connected = XamInputGetState(0, 0, &state) == 0;
    vehicle_tick(time);
    world_hold();  // V2.13
    if (connected) menu_input(time, state.gamepad.buttons);
    else menu_suspend();
    player_update(time);
    police_tick();
    slowmo_tick();  // V2.10
    speed_tick(connected && !menu.open && !placing.active && !sat.stage ? &state.gamepad : NULL);  // V2.11
    // V2.3: el mapa satelital (con su cinemática) tiene el mando mientras está abierto.
    if (satellite_tick(time, connected ? &state.gamepad : NULL)) return;
    // V2.2: mientras se coloca un vehículo, el mando es del modo colocar.
    const bool free_play = connected && !menu.open && !placing.active;
    const uint16_t free_buttons = free_play ? state.gamepad.buttons : 0;
    camello_on = MmIsAddressValid((const void *)0x91480000);
    mechanics_tick(time, free_buttons, free_play);
    travel_tick(time, free_buttons, free_play);
    ammo_tick(time, free_play);
    fuel_frame(time, CALL0(PLAYER_PED_ID), free_buttons, free_play);
    chaos_tick(time);
    lights_tick(time);  // V2.14
    train_tick(time, connected ? &state.gamepad : NULL, free_play);
    powers_tick(time);
    locuras_tick(time);  // V2.16
    drive_tick(time, connected ? &state.gamepad : NULL);
    extras_tick(time, free_buttons, free_play);
    car_jump_tick(time, free_buttons, free_play);  // V2.12
    replay_tick(time, free_buttons, free_play);
    if (placing.active) {
        placement_tick(time, connected ? &state.gamepad : NULL);
        return;
    }
    const bool painting = menu.page == PAINTS && !paint.shop;  // la lista de colores sigue con la vista previa
    if (!menu.open || (menu.page != CATALOG && !painting)) preview_clear();
    if (!menu.open) return;
    CALL(DISABLE_ALL, 0);  // V2.9: con el menú abierto, el juego no recibe nada del mando
    if (menu.page == CATEGORIES || menu.page == CATALOG) catalog_scan();
    if (menu.page == CATALOG || painting) {
        uint32_t model = painting ? paint.model : menu.row < vehicles.visible_count ? model_hash(catalog_label(menu.row)) : 0;
        preview_tick(time, model);
        if (preview.camera) {
            static const uint8_t driving[] = {24, 25, 30, 31, 59, 60, 71, 72};
            for (unsigned i = 0; i < sizeof driving; ++i) CALL(DISABLE_CONTROL, 0, driving[i], 1);
        }
    }
    draw_menu(time - menu.opened_at);
}

#endif
