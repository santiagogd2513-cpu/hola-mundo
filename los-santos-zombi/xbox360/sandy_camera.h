#ifndef LSZ_SANDY_CAMERA_H
#define LSZ_SANDY_CAMERA_H

#include "travel_audio.h"

#define CREATE_CAM UINT32_C(0x82D58348)
#define ATTACH_CAM_TO_ENTITY UINT32_C(0x82D6DFF0)
/* V2.31: SET_CAM_ACTIVE es 0x82D585D0. Desde la V2.25 estaba mal escrita (0x82D685D0, en mitad de otra función):
 * esa era la causa real del cuelgue de la cámara del viaje. */
#define SCENE_CAM_ACTIVE UINT32_C(0x82D585D0)
#define POINT_CAM_AT_ENTITY UINT32_C(0x82D6E050)
#define SET_CAM_NEAR_CLIP UINT32_C(0x82D58900)
#define SET_CAM_FOV UINT32_C(0x82D588F0)
#define RENDER_SCRIPT_CAMS UINT32_C(0x82D58310)
#define DESTROY_CAM UINT32_C(0x82D584E8)
#define SCENE_RADIO_STATION UINT32_C(0x82D6CEA8)
#define SCENE_CAR UINT32_C(0x82DD1898)
#define SCENE_DRIVER UINT32_C(0x82DF47C8)
#define SCENE_SPEED UINT32_C(0x82DF48E8)
#define SCENE_CLEAR_TASK UINT32_C(0x82DE6500)
#define SCENE_ENTITY_SPEED UINT32_C(0x82D777F8)
/* V2.58: GPS del viaje (los mismos natives que el punto de recogida de sandy_route.h). */
#define SCENE_ADD_BLIP UINT32_C(0x82D61CE8)
#define SCENE_BLIP_ROUTE UINT32_C(0x82D613B8)
#define SCENE_REMOVE_BLIP UINT32_C(0x82D62508)
#define SCENE_BLIP_EXISTS UINT32_C(0x82D626E8)
#define SCENE_BLIP_COLOUR UINT32_C(0x82D62060)
#ifndef MICHAEL
#define MICHAEL UINT32_C(0x0D7114C9)
#endif
/* V2.42: Michael va por la costa: primero la gasolinera de Pacific Bluffs (Great Ocean Highway), luego el cruce con
 * la Ruta 68 en Lago Zancudo y de ahí a Sandy Shores. V2.58: ya no hay piloto automático; el GPS marca cada punto. */
typedef struct { float x, y, z; } SceneLeg;
static const SceneLeg coast_legs[] = {{-2096.0f, -320.0f, 13.0f}, {-2555.0f, 2334.0f, 33.0f}};
static const SceneLeg *scene_legs;
static unsigned scene_leg_count, scene_leg;
static uint32_t family_victim(uint32_t player);  // sandy_route.h: Tracey, si viaja con Michael
static void sandy_objective(const char *text);  // sandy_route.h
#define SCENE_LEAVE UINT32_C(0x82DE5F10)
#define SCENE_WALK UINT32_C(0x82DB8070)
#define SCENE_CONTROL UINT32_C(0x82DAD120)
/* V2.63: el viaje vale también por aire y en moto (antes solo en carro). */
#define SCENE_MODEL_CAR UINT32_C(0x82DB9C10)      // IS_THIS_MODEL_A_CAR       0xf6526bf3
#define SCENE_MODEL_PLANE UINT32_C(0x82DB9B00)    // IS_THIS_MODEL_A_PLANE     0xf6526bf3
#define SCENE_MODEL_HELI UINT32_C(0x82DB9B88)     // IS_THIS_MODEL_A_HELI      0xf6526bf3
#define SCENE_MODEL_BIKE UINT32_C(0x82DB9D20)     // IS_THIS_MODEL_A_BIKE      0xa5cf7df3
#define SCENE_MODEL_BICYCLE UINT32_C(0x82DB9D60)  // IS_THIS_MODEL_A_BICYCLE   0xf6526bf3
#define SCENE_MODEL_QUAD UINT32_C(0x82DB9DE8)     // IS_THIS_MODEL_A_QUADBIKE  0xf6526bf3
#define SCENE_IN_AIR UINT32_C(0x82D77CB8)         // IS_ENTITY_IN_AIR          0x791c0190

/* Con qué se puede viajar a Sandy: carro; helicóptero o avión; o, solo para quien viaja sin nadie, moto, bicicleta o
 * cuatrimoto. Barcos y trenes no sirven. */
enum { TRIP_NONE, TRIP_ROAD, TRIP_AIR, TRIP_SOLO };
static unsigned trip_kind(uint32_t model)
{
    if (CALL(SCENE_MODEL_CAR, model)) return TRIP_ROAD;
    if (CALL(SCENE_MODEL_HELI, model) || CALL(SCENE_MODEL_PLANE, model)) return TRIP_AIR;
    if (CALL(SCENE_MODEL_BIKE, model) || CALL(SCENE_MODEL_BICYCLE, model) || CALL(SCENE_MODEL_QUAD, model))
        return TRIP_SOLO;
    return TRIP_NONE;
}

typedef struct {
    uint32_t camera, player, car, attacker, civilian, start;
    unsigned shot;
    uint8_t transform_stage;
    bool parked, walking, turned, scripted_task, final_leg, bitten, by_air;
    uint32_t parked_at, walk_at, bitten_at, radio_at;
} ArrivalScene;
static ArrivalScene arrival_scene;
static bool exploring;
static uint32_t explore_started, cast_retry;
enum { WALK_TIME = 10000, EXPLORE_TIME = 25000, ATTACK_TIMEOUT = 15000 };

static bool scene_alive(uint32_t entity)
{
    return entity && CALL(LSZ_EXISTS, entity) && !CALL(LSZ_DEAD, entity, 0);
}

#ifndef LSZ_TRACE_H
#define lsz_trace_event(...) ((void)0)
#endif

#ifndef LSZ_TRACE_H
#define lsz_trace_window(ms) ((void)0)
#define LSZ_STEP(name) ((void)0)
#endif

/* V2.31: el viaje y la llegada no crean cámara propia. Solo la escena del primer infectado usa una cámara de guion
 * (una sola, que se recoloca en cada toma). Con -DLSZ_NO_SCENE_CAMERA tampoco se crea esa.
 * V2.58: sin piloto automático ni cámara cinematográfica: el jugador maneja como quiera hasta Sandy Shores. */
#define LSZ_DUMMY_CAMERA UINT32_C(1)
static uint32_t scene_desert_at;  // cuándo entró al desierto (para la tormenta)
static uint32_t scene_blip;

static void scene_blip_clear(void)
{
    if (scene_blip && CALL(SCENE_BLIP_EXISTS, scene_blip)) {
        (void)CALL(SCENE_BLIP_ROUTE, scene_blip, 0);
        (void)CALL(SCENE_REMOVE_BLIP, (uintptr_t)&scene_blip);
    }
    scene_blip = 0;
}

static void scene_clear(bool transfer)
{
    if (arrival_scene.car) lsz_travel_audio_set(false);
    scene_blip_clear();
    scene_desert_at = 0;
    if (arrival_scene.scripted_task && scene_alive(arrival_scene.player))
        (void)CALL(SCENE_CLEAR_TASK, arrival_scene.player);
    if (arrival_scene.camera) {
        if (arrival_scene.camera != LSZ_DUMMY_CAMERA) {
            lsz_trace_event("escena: se quita la camara %08X", (unsigned)arrival_scene.camera);
            (void)CALL(RENDER_SCRIPT_CAMS, 0, 0, 0, 1, 0);
            (void)CALL(DESTROY_CAM, arrival_scene.camera, 0);
        }
    }
    if (!transfer) lsz_scene_release(arrival_scene.attacker, arrival_scene.civilian);
    arrival_scene = (ArrivalScene){0};
}

static bool scene_shot(unsigned shot, uint32_t anchor, uint32_t target,
                       float x, float y, float z, float fov)
{
    if (arrival_scene.shot == shot) return true;
#ifdef LSZ_NO_SCENE_CAMERA
    const bool scripted = false;
#else
    const bool scripted = arrival_scene.attacker != 0;  // solo la escena del primer infectado
#endif
    if (!scripted) {
        (void)anchor; (void)target; (void)x; (void)y; (void)z; (void)fov;
        if (!arrival_scene.camera) arrival_scene.camera = LSZ_DUMMY_CAMERA;
        arrival_scene.shot = shot;
        return true;
    }
    uint32_t camera = arrival_scene.camera;
    bool first = !camera;
    lsz_trace_event("escena: toma %u%s", shot, first ? " (se crea la camara)" : "");
    if (first) {
        camera = CALL(CREATE_CAM, (uintptr_t)"DEFAULT_SCRIPTED_CAMERA", 0);
        lsz_trace_event("escena: camara creada %08X", (unsigned)camera);
        if (!camera || camera == UINT32_MAX) return false;
    }
    (void)CALL(ATTACH_CAM_TO_ENTITY, camera, anchor, lsz_float(x), lsz_float(y), lsz_float(z), 1);
    (void)CALL(POINT_CAM_AT_ENTITY, camera, target, 0, 0, lsz_float(.7f), 1);
    (void)CALL(SET_CAM_FOV, camera, lsz_float(fov));
    if (first) {
        (void)CALL(SET_CAM_NEAR_CLIP, camera, lsz_float(.2f));
        (void)CALL(SCENE_CAM_ACTIVE, camera, 1);
        lsz_trace_event("escena: activando la camara en pantalla");
        (void)CALL(RENDER_SCRIPT_CAMS, 1, 0, 0, 1, 0);
        lsz_trace_event("escena: camara en pantalla");
    }
    arrival_scene.camera = camera;
    arrival_scene.shot = shot;
    return true;
}

static void scene_radio_off(uint32_t time, uint32_t car)
{
    (void)CALL(SCENE_RADIO_STATION, car, (uintptr_t)"OFF");
    arrival_scene.radio_at = time + 2000u;
}

/* Destino del viaje: el estacionamiento de Sandy Shores. */
#define SANDY_X 1745.0f
#define SANDY_Y 3240.0f
#define SANDY_Z 41.1f

/* El GPS apunta al siguiente punto de la ruta del personaje (Michael: la costa) o a Sandy Shores. */
static void scene_guide(void)
{
    scene_blip_clear();
    const bool leg = scene_leg < scene_leg_count;
    const float x = leg ? scene_legs[scene_leg].x : SANDY_X, y = leg ? scene_legs[scene_leg].y : SANDY_Y,
                z = leg ? scene_legs[scene_leg].z : SANDY_Z;
    scene_blip = CALL(SCENE_ADD_BLIP, lsz_float(x), lsz_float(y), lsz_float(z));
    if (!scene_blip) return;
    (void)CALL(SCENE_BLIP_COLOUR, scene_blip, 5);
    (void)CALL(SCENE_BLIP_ROUTE, scene_blip, 1);
}

static bool scene_start(uint32_t time, uint32_t player, uint32_t car)
{
    lsz_trace_window(30000);  // 30 s de pasos detallados desde que empieza el viaje.
    if (!scene_shot(1, car, car, -8, -12, 7, 58)) return false;
    arrival_scene.player = player;
    arrival_scene.car = car;
    arrival_scene.start = time;
    arrival_scene.scripted_task = false;
    arrival_scene.by_air = trip_kind(CALL(PED_MODEL, car)) == TRIP_AIR;
    const uint32_t driver_model = CALL(PED_MODEL, player);
    const SceneLeg *legs = driver_model == MICHAEL ? coast_legs : NULL;
    if (legs != scene_legs) scene_leg = 0;  // si se retoma el viaje, el GPS sigue donde iba
    scene_legs = legs;
    scene_leg_count = legs ? sizeof coast_legs / sizeof *coast_legs : 0;
    scene_radio_off(time, car);
    lsz_trace_event("viaje: radio apagada; se pide la cancion del viaje");
    lsz_fuel_set(car, 70);  // V2.40: el auto del viaje llega con gasolina de sobra
    lsz_travel_audio_song(driver_model == FRANKLIN ? LSZ_SONG_FRANKLIN :
                          driver_model == MICHAEL ? LSZ_SONG_MICHAEL : LSZ_SONG_TREVOR);
    lsz_travel_audio_set(true);
    scene_guide();
    lsz_trace_event("viaje: el jugador maneja hasta Sandy (conductor %08X, vehiculo %08X, punto %u de %u)",
                    (unsigned)player, (unsigned)car, scene_leg, scene_leg_count);
    return true;
}

/* Desierto de Trevor: Grand Senora y Sandy Shores, de x 500 a 2300 y de y 2450 a 3650. */
static bool scene_in_desert(uint32_t car)
{
    return CALL(LSZ_ENTITY_AT_COORD, car, lsz_float(1400), lsz_float(3050), lsz_float(40),
                lsz_float(900), lsz_float(600), lsz_float(300), 0, 1, 0) != 0;
}

static void drive_shot(uint32_t time, uint32_t car)
{
    if (!scene_desert_at && scene_in_desert(car)) {
        scene_desert_at = time ? time : 1;
        lsz_trace_event("viaje: entra al desierto");
    }
}

static void scene_controls(void)
{
    static const unsigned char controls[] = {21, 22, 23, 24, 25, 30, 31, 59, 60, 63, 64, 71, 72, 75, 76};
    // V2.58: mientras maneja, solo se bloquea la rueda de radio (suena la canción del viaje).
    if (arrival_scene.car && !arrival_scene.parked) {
        (void)CALL(SCENE_CONTROL, 0, 85, 1);
        return;
    }
    for (unsigned i = 0; i < sizeof controls; ++i) (void)CALL(SCENE_CONTROL, 0, controls[i], 1);
}

/* true cuando el jugador detuvo el auto en Sandy Shores. Los puntos de la ruta solo mueven el GPS: si el jugador
 * se salta uno, vale el siguiente, y llegar a Sandy por otro camino también vale. */
static bool scene_drive(uint32_t car)
{
    for (unsigned next = scene_leg; next < scene_leg_count; ++next) {
        const SceneLeg *leg = &scene_legs[next];
        if (CALL(LSZ_ENTITY_AT_COORD, car, lsz_float(leg->x), lsz_float(leg->y), lsz_float(leg->z),
                 lsz_float(45), lsz_float(45), lsz_float(25), 0, 1, 0)) {
            scene_leg = next + 1;
            lsz_trace_event("viaje: punto de paso %u de %u alcanzado", scene_leg, scene_leg_count);
            scene_guide();
            break;
        }
    }
    // V2.63: por aire vale aterrizar en cualquier parte del aeródromo de Sandy Shores (el punto está en su extremo).
    if (arrival_scene.by_air
            ? !CALL(LSZ_ENTITY_AT_COORD, car, lsz_float(SANDY_X), lsz_float(SANDY_Y), lsz_float(SANDY_Z),
                    lsz_float(400), lsz_float(200), lsz_float(40), 0, 1, 0)
            : !CALL(LSZ_ENTITY_AT_COORD, car, lsz_float(SANDY_X), lsz_float(SANDY_Y), lsz_float(SANDY_Z),
                    lsz_float(40), lsz_float(40), lsz_float(10), 0, 1, 0)) return false;
    if (!arrival_scene.final_leg) {
        arrival_scene.final_leg = true;
        lsz_trace_event("viaje: llego a Sandy Shores; falta detenerse");
        sandy_objective(arrival_scene.by_air ? "Aterriza y detente." : "Deten el vehiculo.");
    }
    if (arrival_scene.by_air && CALL(SCENE_IN_AIR, car)) return false;  // sobrevolando no cuenta
    if (CALL(SCENE_ENTITY_SPEED, car) > lsz_float(2)) return false;
    (void)CALL(SCENE_SPEED, car, 0);
    return true;
}

static void walk_and_look(uint32_t player, int leg)
{
    LszVector point = VECTOR(LSZ_WAYPOINT_OFFSET, player, lsz_float(leg ? -5 : 3),
                             lsz_float(leg ? 6 : 7), 0);
    (void)CALL(SCENE_WALK, player, point.x, point.y, point.z, lsz_float(1),
               4800, lsz_float(400), lsz_float(.2f));
}

static int scene_tick(uint32_t time, uint32_t player)
{
    uint32_t car = arrival_scene.car;
    LSZ_STEP("escena: comprobar jugador");
    if (player != arrival_scene.player || !scene_alive(player)) {
        lsz_trace_event("escena: termina, el jugador cambio o murio");
        return -1;
    }
    if (!arrival_scene.parked) {
        // V2.58: sin límite de tiempo ni rescates: si se baja del auto o lo pierde, el viaje se retoma al volver a
        // sentarse al volante (sandy_route.h).
        if (!scene_alive(car) || CALL(SCENE_DRIVER, car, UINT32_MAX) != player) return -1;
        LSZ_STEP("escena: radio");
        if ((int32_t)(time - arrival_scene.radio_at) >= 0) scene_radio_off(time, car);
        LSZ_STEP("escena: conduccion");
        if (!scene_drive(car)) {
            LSZ_STEP("escena: toma del viaje");
            drive_shot(time, car);
            LSZ_STEP("escena: fin del fotograma del viaje");
            return 0;
        }
        lsz_trace_event("escena: estacionado; el jugador se baja");
        arrival_scene.parked = true;
        scene_blip_clear();
        lsz_travel_audio_set(false);
        arrival_scene.parked_at = time;
        arrival_scene.scripted_task = true;
        (void)CALL(SCENE_LEAVE, player, car, 0);
        scene_shot(3, player, player, -3, -4, 2, 55);
    }

    if (CALL(LSZ_PED_IN_VEHICLE, player, 1))
        return time - arrival_scene.parked_at >= 6000 ? 1 : 0;
    if (!arrival_scene.walking) {
        arrival_scene.walking = true;
        arrival_scene.walk_at = time;
        walk_and_look(player, 0);
        scene_shot(4, player, player, 3, -5, 2, 54);
    }
    uint32_t walked = time - arrival_scene.walk_at;
    if (walked >= WALK_TIME) return 1;
    if (walked >= 7500) scene_shot(16, player, player, -4, -3, 4, 60);
    else if (walked >= 5000) {
        if (!arrival_scene.turned) {
            walk_and_look(player, 1);
            arrival_scene.turned = true;
        }
        scene_shot(5, player, player, -4, 0, 2, 60);
    } else if (walked >= 2500) scene_shot(15, player, player, 2, 4, 2, 54);
    return 0;
}

static void explore_begin(uint32_t time)
{
    explore_started = time;
    cast_retry = time + EXPLORE_TIME;
    exploring = true;
}

static bool infection_scene_begin(uint32_t time, uint32_t player)
{
    if (!scene_alive(player) || (int32_t)(time - cast_retry) < 0) return false;
    cast_retry = time + 500;
    // V2.42: con Michael, la primera contagiada es Tracey (si llegó con él).
    if (!arrival_scene.civilian) arrival_scene.civilian = family_victim(player);
    if (!lsz_scene_cast(&arrival_scene.attacker, &arrival_scene.civilian)) return false;
    uint32_t attacker = arrival_scene.attacker;
    if (!scene_shot(6, attacker, attacker, 1, -4, 2, 60)) {
        scene_clear(false);
        return false;
    }
    arrival_scene.player = player;
    arrival_scene.start = time;
    lsz_scene_run(attacker, arrival_scene.civilian);
    return true;
}

static int infection_scene_tick(uint32_t time, uint32_t player)
{
    uint32_t a = arrival_scene.attacker, b = arrival_scene.civilian;
    if (player != arrival_scene.player || !scene_alive(player) || !scene_alive(a) || !scene_alive(b))
        return -1;
    if (!arrival_scene.bitten) {
        if (!lsz_scene_contact(a, b)) {
            uint32_t chase = time - arrival_scene.start;
            if (chase >= ATTACK_TIMEOUT) return -1;
            if (chase >= 5600) scene_shot(19, a, b, 4, -3, 2, 62);
            else if (chase >= 2800) scene_shot(17, a, a, 3, 3, 1.7f, 55);
            return 0;
        }
        arrival_scene.bitten = true;
        arrival_scene.bitten_at = time;
        scene_shot(7, b, a, 3, -3, 1.6f, 50);
        lsz_scene_bite(a, b);
    }
    uint32_t since_bite = time - arrival_scene.bitten_at;
    if (since_bite >= 5200) return 1;
    if (since_bite >= 1700) scene_shot(8, b, b, -3, 2, 1.5f, 48);
    lsz_scene_transform(time, b, arrival_scene.bitten_at + 5200, &arrival_scene.transform_stage);
    return 0;
}
#endif
