#ifndef LSZ_SANDY_INTRO_H
#define LSZ_SANDY_INTRO_H

#include <stdbool.h>
#include <stdint.h>

// Included after the native-call and logging adapters for Xbox or the host tests.
#define PLAYER_PED_ID UINT32_C(0x82DB2118)
#define SCREEN_FADED_OUT UINT32_C(0x82D590A8)
#define FADE_OUT UINT32_C(0x82D59198)
#define FADE_IN UINT32_C(0x82D59188)
#define ENTITY_DEAD UINT32_C(0x82D77C78)
#define PED_IN_VEHICLE UINT32_C(0x82DD12F8)
#define PED_MODEL UINT32_C(0x82D8A300)
#define REQUEST_MODEL UINT32_C(0x82DB5E68)
#define MODEL_LOADED UINT32_C(0x82DB5E98)
#define RELEASE_MODEL UINT32_C(0x82DB5EE8)
#define START_LOAD_SCENE UINT32_C(0x82DB6448)
#define LOAD_SCENE_READY UINT32_C(0x82DB64A8)
#define STOP_LOAD_SCENE UINT32_C(0x82D9FF10)
#define GROUND_HEIGHT UINT32_C(0x82D667D8)
#define CREATE_VEHICLE UINT32_C(0x82E06618)
#define VEHICLE_ON_GROUND UINT32_C(0x82DF3F40)
#define PUT_PED_INTO_VEHICLE UINT32_C(0x82DD1760)
#define VEHICLE_FORWARD_SPEED UINT32_C(0x82DF48E8)
#define SET_WEATHER UINT32_C(0x82D66208)
#define CREATE_PASSENGER UINT32_C(0x82E04AB8)
#define PED_VEHICLE UINT32_C(0x82DD1898)
#define TREVOR UINT32_C(0x9B810FA2)
#define FRANKLIN UINT32_C(0x9B22DBAF)
#define BODHI UINT32_C(0xAA699BB6)
#define BUFFALO UINT32_C(0x2BEC3CBE)
#define CHOP UINT32_C(0x14EC17EA)

// The RAGE script ABI uses four-byte slots, including for floating-point values.
static const uint32_t sandy_x = UINT32_C(0x44D5C666); // 1710.2
static const uint32_t sandy_y = UINT32_C(0x454B8000); // 3256.0
static const uint32_t sandy_z = UINT32_C(0x42246666); // 41.1
static const uint32_t radius = UINT32_C(0x42A00000);  // 80.0
static const uint32_t ground_probe = UINT32_C(0x42C80000); // 100.0
static const uint32_t runway_heading = UINT32_C(0x43988000); // 305 degrees
static const uint32_t trevor_speed = UINT32_C(0x41B00000); // 22 m/s


static uint32_t scene_start;
static uint32_t actor;
static uint32_t vehicle_model;
static bool streaming;
static bool arrived;
#ifdef LSZ_PHASE_ONE
static bool fading;
static uint32_t fade_start, next_weather;
static unsigned weather_refreshes;
static const uint16_t loading_text[] = u"Los Santos Zombi: preparando Sandy Shores";
#else
static uint32_t outbreak_search;
#endif
static const uint16_t actor_text[] = u"Los Santos Zombi: usa a Franklin o Trevor, a pie";
static const uint16_t cancel_text[] = u"Los Santos Zombi: no se pudo cargar Sandy Shores";
static const uint16_t arrive_text[] = u"Los Santos Zombi: tormenta en Sandy Shores";

static void stop_loading(void)
{
    (void)CALL0(STOP_LOAD_SCENE);
    (void)CALL(RELEASE_MODEL, vehicle_model);
    if (vehicle_model == BUFFALO) (void)CALL(RELEASE_MODEL, CHOP);
    streaming = false;
#ifdef LSZ_PHASE_ONE
    if (fading) {
        (void)CALL(FADE_IN, 850);
        fading = false;
    }
#endif
}

static void start_loading(uint32_t time)
{
    actor = CALL0(PLAYER_PED_ID);
    if (!actor || CALL(ENTITY_DEAD, actor, 0) || CALL(PED_IN_VEHICLE, actor, 0)) {
        lsz_show(actor_text);
        return;
    }
    const uint32_t model = CALL(PED_MODEL, actor);
    if (model != FRANKLIN && model != TREVOR) {
        lsz_show(actor_text);
        return;
    }
    vehicle_model = model == TREVOR ? BODHI : BUFFALO;
    if (!CALL(START_LOAD_SCENE, sandy_x, sandy_y, sandy_z, radius, 0)) {
        xsdk_plugin_log("Sandy: el juego rechazo la solicitud de cargar el aerodromo.");
        lsz_show(cancel_text);
        return;
    }
    (void)CALL(REQUEST_MODEL, vehicle_model);
    if (vehicle_model == BUFFALO) (void)CALL(REQUEST_MODEL, CHOP);
    scene_start = time;
    streaming = true;
#ifdef LSZ_PHASE_ONE
    lsz_show(loading_text);
    xsdk_plugin_log("Sandy: cargando con modelo de protagonista %08X.", (unsigned)model);
#endif
}

static void finish_loading(uint32_t time)
{
    if (time - scene_start >= 15000u || actor != CALL0(PLAYER_PED_ID) ||
        CALL(ENTITY_DEAD, actor, 0) || CALL(PED_IN_VEHICLE, actor, 0)) {
        xsdk_plugin_log("Sandy: carga cancelada tras %u ms.", (unsigned)(time - scene_start));
        stop_loading();
        lsz_show(cancel_text);
        return;
    }
    if (!CALL0(LOAD_SCENE_READY) || !CALL(MODEL_LOADED, vehicle_model) ||
        (vehicle_model == BUFFALO && !CALL(MODEL_LOADED, CHOP))) return;
    uint32_t ground = 0;
    if (!CALL(GROUND_HEIGHT, sandy_x, sandy_y, ground_probe, (uintptr_t)&ground, 0) ||
        ground < UINT32_C(0x42000000) || ground > UINT32_C(0x42400000)) return;

#ifdef LSZ_PHASE_ONE
    if (!fading) {
        fade_start = time;
        fading = true;
        (void)CALL(FADE_OUT, 550);
        return;
    }
    if (!CALL0(SCREEN_FADED_OUT) && time - fade_start < 1100u) return;
#endif

    const uint32_t vehicle = CALL(CREATE_VEHICLE, vehicle_model, sandy_x, sandy_y, ground,
                                  runway_heading, 0, 0);
    if (vehicle && CALL(VEHICLE_ON_GROUND, vehicle)) {
        (void)CALL(PUT_PED_INTO_VEHICLE, actor, vehicle, UINT32_MAX);
        if (CALL(PED_VEHICLE, actor, 0) == vehicle) {
            if (vehicle_model == BODHI) {
                (void)CALL(VEHICLE_FORWARD_SPEED, vehicle, trevor_speed);
            } else {
                const uint32_t chop = CALL(CREATE_PASSENGER, vehicle, 28, CHOP, 0, 0, 0);
                if (!chop) xsdk_plugin_log("Sandy TU0: GTA V no creo el asiento de Chop.");
            }
            (void)CALL(SET_WEATHER, (uintptr_t)"THUNDER");
            arrived = true;
#ifdef LSZ_PHASE_ONE
            lsz_phase_begin(time);
            next_weather = time + 2000;
            weather_refreshes = 8;
            xsdk_plugin_log("Sandy: llegada confirmada; tormenta solicitada.");
#else
            outbreak_search = time + 45000;
#endif
            lsz_show(arrive_text);
        }
    }
    if (!arrived) {
        xsdk_plugin_log("Sandy: no se pudo confirmar el asiento del conductor.");
        lsz_show(cancel_text);
    }
    stop_loading();
}

#endif
