#ifndef LSZ_SANDY_CAMERA_H
#define LSZ_SANDY_CAMERA_H

#include "travel_audio.h"

#define CREATE_CAM UINT32_C(0x82D58348)
#define ATTACH_CAM_TO_ENTITY UINT32_C(0x82D6DFF0)
/* V2.31: SET_CAM_ACTIVE es 0x82D585D0. Desde la V2.25 estaba mal escrita (0x82D685D0, en mitad de otra función):
 * esa era la causa real del cuelgue de la cámara del viaje. */
#define SCENE_CAM_ACTIVE UINT32_C(0x82D585D0)
#define SCENE_CINEMATIC_MODE UINT32_C(0x82D5A4A8)
#define SCENE_CINEMATIC_RENDERING UINT32_C(0x82D5A258)
#define POINT_CAM_AT_ENTITY UINT32_C(0x82D6E050)
#define SET_CAM_NEAR_CLIP UINT32_C(0x82D58900)
#define SET_CAM_FOV UINT32_C(0x82D588F0)
#define RENDER_SCRIPT_CAMS UINT32_C(0x82D58310)
#define DESTROY_CAM UINT32_C(0x82D584E8)
#define SCENE_RADIO_STATION UINT32_C(0x82D6CEA8)
#define SCENE_CAR UINT32_C(0x82DD1898)
#define SCENE_DRIVER UINT32_C(0x82DF47C8)
#define SCENE_SPEED UINT32_C(0x82DF48E8)
#define SCENE_DRIVE_TO UINT32_C(0x82E0E0F8)
#define SCENE_APPROACH UINT32_C(0x82DE5F48)
#define SCENE_CLEAR_TASK UINT32_C(0x82DE6500)
#define SCENE_ENTITY_SPEED UINT32_C(0x82D777F8)
#define SCENE_IN_WATER UINT32_C(0x82D77D60)
enum {
    BRAKE_FOR_TRAFFIC = 1, BRAKE_FOR_PEDS = 2, AVOID_MOVING_CARS = 4,
    AVOID_PARKED_CARS = 8, AVOID_PEDS = 16, AVOID_OBJECTS = 32, CHANGE_LANES = 262144,
    ROAD_STYLE = BRAKE_FOR_TRAFFIC | BRAKE_FOR_PEDS | AVOID_MOVING_CARS |
                 AVOID_PARKED_CARS | AVOID_PEDS | AVOID_OBJECTS | CHANGE_LANES,
    /* V2.33: «Franklin loco», el estilo por defecto del viaje. Sin el volantazo de esquivar autos en marcha (4)
     * ni el de esquivar peatones (16), que lo mandaban por los barrancos; sin frenar por el tráfico (1) ni parar en
     * los semáforos. Rodea autos parados (8) y obstáculos (32), puede ir en contravía (512) y cambia de carril
     * para adelantar (524288). Frena por peatones (2). Tampoco usa los atajos de tierra (262144). */
    WRONG_WAY = 512, OVERTAKE = 524288,
    CRAZY_STYLE = BRAKE_FOR_PEDS | AVOID_PARKED_CARS | AVOID_OBJECTS | WRONG_WAY | OVERTAKE
};
static bool scene_dodge;  // flecha izquierda durante el viaje: vuelve al estilo antiguo (esquivar)
#ifndef MICHAEL
#define MICHAEL UINT32_C(0x0D7114C9)
#endif
/* V2.42: Michael va por la costa. El juego elige el camino hacia cada punto: primero la gasolinera de Pacific
 * Bluffs (Great Ocean Highway), luego el cruce con la Ruta 68 en Lago Zancudo y de ahí a Sandy Shores. */
typedef struct { float x, y, z; } SceneLeg;
static const SceneLeg coast_legs[] = {{-2096.0f, -320.0f, 13.0f}, {-2555.0f, 2334.0f, 33.0f}};
static const SceneLeg *scene_legs;
static unsigned scene_leg_count, scene_leg;
static uint32_t family_victim(uint32_t player);  // sandy_route.h: Tracey, si viaja con Michael
#define SCENE_LEAVE UINT32_C(0x82DE5F10)
#define SCENE_WALK UINT32_C(0x82DB8070)
#define SCENE_CONTROL UINT32_C(0x82DAD120)

typedef struct {
    uint32_t camera, player, car, attacker, civilian, start;
    unsigned shot;
    uint8_t transform_stage;
    bool parked, walking, turned, scripted_task, final_leg, bitten;
    uint32_t parked_at, walk_at, bitten_at, radio_at;
} ArrivalScene;
static ArrivalScene arrival_scene;
static bool exploring;
static uint32_t explore_started, cast_retry;
enum { DRIVE_TIMEOUT = 420000, WALK_TIME = 10000, EXPLORE_TIME = 25000, ATTACK_TIMEOUT = 15000 };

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

/* V2.31: el viaje y la llegada no crean cámara propia: el jugador mira libremente y, al entrar en el desierto,
 * se activa la cámara cinematográfica del propio juego (la de mantener B en un vehículo), que cambia sola de toma.
 * Solo la escena del primer infectado usa una cámara de guion (una sola, que se recoloca en cada toma).
 * Con -DLSZ_NO_SCENE_CAMERA tampoco se crea esa. */
#define LSZ_DUMMY_CAMERA UINT32_C(1)
static bool scene_cinematic_on, scene_cinematic_logged;
static uint32_t scene_cinematic_at;

static void scene_cinematic(bool on, uint32_t time)
{
    if (scene_cinematic_on == on) return;
    scene_cinematic_on = on;
    scene_cinematic_logged = false;
    scene_cinematic_at = time;
    lsz_trace_event(on ? "viaje: llegando al desierto; camara cinematografica del juego activada"
                       : "viaje: camara cinematografica del juego desactivada");
    (void)CALL(SCENE_CINEMATIC_MODE, on ? 1 : 0);
}

static void scene_clear(bool transfer)
{
    if (arrival_scene.car) lsz_travel_audio_set(false);
    scene_cinematic(false, 0);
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

/* V2.30: 28 m/s (unos 100 km/h) para los dos; antes 44 (Franklin) y 38 (Trevor) y no le daba tiempo a esquivar. */
#define SCENE_SPEED_MS 28.0f

static uint32_t scene_slow_since, scene_retries;

static void scene_order_drive(uint32_t player, uint32_t car)
{
    if (scene_leg < scene_leg_count) {
        const SceneLeg *leg = &scene_legs[scene_leg];
        (void)CALL(SCENE_DRIVE_TO, player, car, lsz_float(leg->x), lsz_float(leg->y), lsz_float(leg->z),
                   lsz_float(SCENE_SPEED_MS), scene_dodge ? ROAD_STYLE : CRAZY_STYLE, lsz_float(5));
        return;
    }
    (void)CALL(SCENE_DRIVE_TO, player, car, lsz_float(1745), lsz_float(3240), lsz_float(41.1f),
               lsz_float(SCENE_SPEED_MS), scene_dodge ? ROAD_STYLE : CRAZY_STYLE, lsz_float(5));
}

static bool scene_start(uint32_t time, uint32_t player, uint32_t car)
{
    lsz_trace_window(30000);  // 30 s de pasos detallados desde que empieza el viaje.
    if (!scene_shot(1, car, car, -8, -12, 7, 58)) return false;
    arrival_scene.player = player;
    arrival_scene.car = car;
    arrival_scene.start = time;
    arrival_scene.scripted_task = true;
    scene_slow_since = scene_retries = 0;
    const uint32_t driver_model = CALL(PED_MODEL, player);
    scene_legs = driver_model == MICHAEL ? coast_legs : NULL;
    scene_leg_count = driver_model == MICHAEL ? sizeof coast_legs / sizeof *coast_legs : 0;
    scene_leg = 0;
    scene_radio_off(time, car);
    lsz_trace_event("viaje: camara puesta, radio apagada; se pide la cancion del viaje");
    lsz_fuel_set(car, 70);  // V2.40: el auto del viaje llega con gasolina de sobra
    lsz_travel_audio_song(driver_model == FRANKLIN ? LSZ_SONG_FRANKLIN :
                          driver_model == MICHAEL ? LSZ_SONG_MICHAEL : LSZ_SONG_TREVOR);
    lsz_travel_audio_set(true);
    lsz_trace_event("viaje: orden de conducir hasta Sandy (conductor %08X, vehiculo %08X)", (unsigned)player, (unsigned)car);
    scene_order_drive(player, car);
    lsz_trace_event("viaje: orden de conducir aceptada");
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
    if (!scene_cinematic_on && scene_in_desert(car)) scene_cinematic(true, time);
    if (scene_cinematic_on && !scene_cinematic_logged && (int32_t)(time - scene_cinematic_at) >= 1500) {
        scene_cinematic_logged = true;
        lsz_trace_event("viaje: camara cinematografica en pantalla = %u",
                        (unsigned)CALL0(SCENE_CINEMATIC_RENDERING));
    }
}

static void scene_controls(void)
{
    static const unsigned char controls[] = {21, 22, 23, 24, 25, 30, 31, 59, 60, 63, 64, 71, 72, 75, 76};
    for (unsigned i = 0; i < sizeof controls; ++i) (void)CALL(SCENE_CONTROL, 0, controls[i], 1);
    if (arrival_scene.car && !arrival_scene.parked) (void)CALL(SCENE_CONTROL, 0, 85, 1);
}

static bool scene_drive(uint32_t car)
{
    uint32_t player = arrival_scene.player;
    if (scene_leg < scene_leg_count) {
        const SceneLeg *leg = &scene_legs[scene_leg];
        if (CALL(LSZ_ENTITY_AT_COORD, car, lsz_float(leg->x), lsz_float(leg->y), lsz_float(leg->z),
                 lsz_float(45), lsz_float(45), lsz_float(25), 0, 1, 0)) {
            ++scene_leg;
            lsz_trace_event("viaje: punto de paso %u de %u alcanzado", scene_leg, scene_leg_count);
            scene_order_drive(player, car);
        }
        return false;
    }
    if (!arrival_scene.final_leg) {
        if (CALL(LSZ_ENTITY_AT_COORD, car, lsz_float(1745), lsz_float(3240), lsz_float(41.1f),
                 lsz_float(32), lsz_float(32), lsz_float(8), 0, 1, 0)) {
            arrival_scene.final_leg = true;
            lsz_trace_event("viaje: tramo final, maniobra para estacionar");
            (void)CALL(SCENE_APPROACH, player, car, lsz_float(1710.2f), lsz_float(3256), lsz_float(41.1f),
                       lsz_float(9), 0, CALL(PED_MODEL, car), ROAD_STYLE, lsz_float(4), lsz_float(40));
        }
    } else if (CALL(LSZ_ENTITY_AT_COORD, car, lsz_float(1710.2f), lsz_float(3256), lsz_float(41.1f),
                    lsz_float(8), lsz_float(8), lsz_float(4), 0, 1, 0) &&
               CALL(SCENE_ENTITY_SPEED, car) <= lsz_float(2)) {
        (void)CALL(SCENE_CLEAR_TASK, player);
        arrival_scene.scripted_task = false;
        (void)CALL(SCENE_SPEED, car, 0);
        return true;
    }
    return false;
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
    uint32_t elapsed = time - arrival_scene.start;
    LSZ_STEP("escena: comprobar jugador");
    if (player != arrival_scene.player || !scene_alive(player)) {
        lsz_trace_event("escena: termina, el jugador cambio o murio");
        return -1;
    }
    if (!arrival_scene.parked) {
        // Por la costa el viaje es casi el doble de largo: 15 minutos en vez de 7.
        const uint32_t timeout = scene_leg_count ? 900000u : (uint32_t)DRIVE_TIMEOUT;
        if (elapsed >= timeout || !scene_alive(car) || CALL(SCENE_DRIVER, car, UINT32_MAX) != player)
            return -1;
        // Al agua: se cancela el viaje y el jugador recupera el control.
        if (CALL(SCENE_IN_WATER, car)) {
            lsz_trace_event("viaje: el vehiculo cayo al agua; se cancela");
            return -1;
        }
        // Atascado: si va casi parado 5 s sin haber llegado, se repite la orden; tras 3 intentos, se cancela.
        if (!arrival_scene.final_leg) {
            if (CALL(SCENE_ENTITY_SPEED, car) <= lsz_float(1.5f)) {
                if (!scene_slow_since) scene_slow_since = time ? time : 1;
                else if ((int32_t)(time - scene_slow_since) >= 5000) {
                    scene_slow_since = 0;
                    if (++scene_retries > 3) {
                        lsz_trace_event("viaje: atascado tras 3 intentos; se cancela");
                        return -1;
                    }
                    lsz_trace_event("viaje: atascado; se repite la orden de conducir (intento %u)", (unsigned)scene_retries);
                    scene_order_drive(player, car);
                }
            } else {
                scene_slow_since = 0;
            }
        }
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
        scene_cinematic(false, time);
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
