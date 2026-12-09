#include <assert.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>

static uint32_t fake_native(uint32_t entry, const uintptr_t *args, unsigned count);
static void xsdk_plugin_log(const char *format, ...);
#define lsz_log xsdk_plugin_log
static void lsz_show(const uint16_t *message);
static void lsz_phase_begin(uint32_t time);

#define LSZ_PHASE_ONE
#define CALL0(entry) fake_native(entry, NULL, 0)
#define CALL(entry, ...) fake_native(entry, (uintptr_t[]){__VA_ARGS__}, \
    sizeof((uintptr_t[]){__VA_ARGS__}) / sizeof(uintptr_t))
#include "../sandy_intro.h"

enum { TEST_PLAYER = 10, TEST_VEHICLE = 20, TEST_DOG = 30 };
static struct {
    uint32_t player, model, ground;
    uint32_t seat, vehicle, phase_time;
    bool accepts_scene, scene_ready, car_loaded, chop_loaded, ground_ready, faded, grounded;
    bool in_vehicle, dead;
    unsigned requested_car, requested_chop, released_car, released_chop, stopped;
    unsigned terrain_checks, created, put_in_seat, passengers, weather, speed, fade_out, fade_in;
    const char *last_log;
    const uint16_t *notice;
} game;

static void reset(void)
{
    memset(&game, 0, sizeof(game));
    game.player = TEST_PLAYER;
    game.model = FRANKLIN;
    game.ground = sandy_z;
    game.vehicle = game.seat = TEST_VEHICLE;
    game.accepts_scene = game.scene_ready = game.car_loaded = game.chop_loaded = true;
    game.ground_ready = game.faded = game.grounded = true;
    streaming = arrived = fading = false;
    scene_start = actor = vehicle_model = fade_start = next_weather = weather_refreshes = 0;
}

static void xsdk_plugin_log(const char *format, ...) { game.last_log = format; }
static void lsz_show(const uint16_t *message) { game.notice = message; }
static void lsz_phase_begin(uint32_t time) { game.phase_time = time; }

static uint32_t fake_native(uint32_t entry, const uintptr_t *args, unsigned count)
{
    switch (entry) {
    case PLAYER_PED_ID: return game.player;
    case ENTITY_DEAD: return game.dead;
    case PED_IN_VEHICLE: return game.in_vehicle;
    case PED_MODEL: return game.model;
    case START_LOAD_SCENE:
        assert(count == 5 && args[0] == sandy_x && args[1] == sandy_y);
        assert(args[2] == sandy_z && args[3] == radius && args[4] == 0);
        return game.accepts_scene;
    case LOAD_SCENE_READY: return game.scene_ready;
    case REQUEST_MODEL:
        if (args[0] == CHOP) ++game.requested_chop;
        else ++game.requested_car;
        return 0;
    case MODEL_LOADED: return args[0] == CHOP ? game.chop_loaded : game.car_loaded;
    case STOP_LOAD_SCENE: return ++game.stopped;
    case RELEASE_MODEL:
        if (args[0] == CHOP) return ++game.released_chop;
        return ++game.released_car;
    case GROUND_HEIGHT:
        assert(count == 5 && args[2] == ground_probe && args[4] == 0);
        ++game.terrain_checks;
        *(uint32_t *)args[3] = game.ground;
        return game.ground_ready;
    case FADE_OUT: return ++game.fade_out;
    case FADE_IN: return ++game.fade_in;
    case SCREEN_FADED_OUT: return game.faded;
    case CREATE_VEHICLE:
        assert(count == 7 && args[0] == (game.model == TREVOR ? BODHI : BUFFALO));
        assert(args[1] == sandy_x && args[2] == sandy_y && args[3] == game.ground);
        ++game.created;
        return game.vehicle;
    case VEHICLE_ON_GROUND: return game.grounded;
    case PUT_PED_INTO_VEHICLE:
        assert(args[0] == TEST_PLAYER && args[1] == TEST_VEHICLE && args[2] == UINT32_MAX);
        return ++game.put_in_seat;
    case PED_VEHICLE: return game.seat;
    case CREATE_PASSENGER:
        assert(count == 6 && args[0] == TEST_VEHICLE && args[2] == CHOP);
        ++game.passengers;
        return TEST_DOG;
    case VEHICLE_FORWARD_SPEED:
        assert(args[1] == trevor_speed);
        return ++game.speed;
    case SET_WEATHER:
        assert(strcmp((const char *)args[0], "THUNDER") == 0);
        return ++game.weather;
    }
    fprintf(stderr, "Llamada de GTA sin simular: %08x\n", (unsigned)entry);
    assert(false);
    return 0;
}

static void check_failed(void)
{
    assert(!streaming && !arrived && !fading);
    assert(game.notice == cancel_text && game.weather == 0 && game.phase_time == 0);
}

static void check_arrived(uint32_t time)
{
    assert(!streaming && arrived && !fading);
    assert(game.notice == arrive_text && game.weather == 1 && game.phase_time == time);
    assert(game.fade_in == 1 && game.stopped == 1);
    assert(game.released_car == 1 && next_weather == time + 2000 && weather_refreshes == 8);
}

int main(void)
{
    reset();
    game.accepts_scene = false;
    start_loading(100);
    check_failed();
    assert(strstr(game.last_log, "rechazo") && !game.requested_car && !game.stopped);

    reset();
    game.scene_ready = game.car_loaded = game.chop_loaded = game.ground_ready = game.faded = false;
    start_loading(100);
    assert(streaming && game.notice == loading_text && game.requested_car == 1 && game.requested_chop == 1);
    finish_loading(200);
    game.scene_ready = true;
    finish_loading(300);
    game.car_loaded = true;
    finish_loading(400);
    assert(!game.terrain_checks && !game.fade_out && !game.created);
    game.chop_loaded = true;
    finish_loading(500);
    game.ground_ready = true;
    game.ground = 0;
    finish_loading(600);
    assert(game.terrain_checks == 2 && !game.fade_out && !game.created);
    game.ground = sandy_z;
    finish_loading(700);
    finish_loading(800);
    assert(game.fade_out == 1 && !game.created);
    game.faded = true;
    finish_loading(900);
    check_arrived(900);
    assert(game.passengers == 1 && game.released_chop == 1 && !game.speed);

    reset();
    game.model = TREVOR;
    game.chop_loaded = false;
    start_loading(100);
    finish_loading(200);
    finish_loading(300);
    check_arrived(300);
    assert(game.speed == 1 && !game.requested_chop && !game.passengers && !game.released_chop);

    const uint32_t start = UINT32_MAX - 100;
    bool *const readiness[] = { &game.scene_ready, &game.car_loaded, &game.chop_loaded, &game.ground_ready };
    for (unsigned i = 0; i < sizeof(readiness) / sizeof(*readiness); ++i) {
        reset();
        *readiness[i] = false;
        start_loading(start);
        finish_loading(start + 14999u);
        assert(streaming && !game.stopped && !game.created);
        finish_loading(start + 15000u);
        check_failed();
        assert(strstr(game.last_log, "carga cancelada") && game.stopped == 1 && game.released_chop == 1);
    }

    reset();
    start_loading(100);
    finish_loading(200);
    game.player++;
    finish_loading(300);
    check_failed();
    assert(!game.created && game.fade_in == 1);

    for (unsigned failure = 0; failure < 3; ++failure) {
        reset();
        if (failure == 0) game.vehicle = 0;
        if (failure == 1) game.grounded = false;
        if (failure == 2) game.seat = 0;
        start_loading(100);
        finish_loading(200);
        finish_loading(300);
        check_failed();
        assert(game.created == 1 && game.stopped == 1 && game.fade_in == 1);
        assert(game.put_in_seat == (failure == 2));
        assert(strstr(game.last_log, "asiento del conductor"));
    }

    puts("Sandy Shores: carga, terreno, tiempo límite, cambio de personaje, vehículo y tormenta: OK");
}
