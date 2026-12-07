/*
 * Los Santos Zombi V2.47: «Huida de Sandy Shores», la de Trevor, con cinemáticas y su canción.
 *
 *  1. A los 5 min de brote con Trevor: «Sandy Shores esta perdido». La ruta marca el camión cisterna, estacionado en
 *     la Route 68 (Phantom con remolque «tanker»). Trevor va en lo que tenga; la canción todavía no suena.
 *  2. Al llegar, cinemática de entrada (21 s, alineada con el principio de «The Concrete Turn», que empieza ahí):
 *     plano aéreo, el tanque, Trevor se baja y lo mira, la horda en el horizonte, sube a la cabina y arranca.
 *     B la salta (la canción sigue donde iba).
 *  3. A fondo por la Route 68 con la horda detrás. Si el camión va a menos de 40 km/h más de 2 s, los zombis se le
 *     echan al remolque y lo van rompiendo. El remolque es frágil: con poca salud explota y la misión se reintenta.
 *  4. En el cañón, D-pad izquierda mantenido suelta el remolque (sigue con la velocidad del camión: Newton).
 *  5. Cinemática del disparo, en cámara lenta: Trevor se asoma por la ventana; el jugador solo mueve la mira
 *     (stick derecho) hasta el remolque y dispara (RT). A los 6 s dispara él solo. Explosión en cadena.
 *  6. Cinemática de la partida: el tractor se aleja entre el humo y la cámara sube. Aviso de emergencia: evacuación
 *     a Paleto Bay. Ruta hasta Paleto Bay.
 *
 * V2.48: «Huida de Sandy Shores», la de Franklin, alineada con «Run Through the Ruins».
 *
 *  1. A los 5 min de brote con Franklin: la ruta marca su Buffalo (el último coche que usó; si ya no está, aparece
 *     uno en la carretera). Chop tiene que estar: si no, aparece a su lado. Chop es invencible en la misión.
 *  2. Al llegar, cinemática de entrada (20 s, el principio de la canción): plano aéreo, Chop le ladra al horizonte,
 *     la horda, «Chop, vamonos», suben los dos y arrancan. B la salta.
 *  3. A fondo hacia el norte por Grapeseed. Los zombis salen al camino por delante; si frena, la horda alcanza el
 *     Buffalo (daño y ventanas rotas). Si el Buffalo no aguanta, se reintenta con otro.
 *  4. En Grapeseed, dos camiones en llamas cortan la calle con un hueco en medio: cámara lenta (la habilidad de
 *     Franklin) mientras el jugador pasa por el hueco.
 *  5. Pasada la barricada y con la canción en su pausa (1:41), cinemática: el Buffalo frena y Chop salta detrás de
 *     un zombi. Objetivo: «¡Vuelve por Chop!».
 *  6. Al llegar a Chop, cinemática: Chop vuelve a subir y Franklin: «Tú me vas a matar, perro». Ruta a Paleto Bay
 *     con los zombis todavía saliendo al camino.
 *
 * Las cámaras son las mismas que ya funcionan en la escena del primer infectado (CREATE_CAM + ATTACH_CAM_TO_ENTITY +
 * POINT_CAM_AT_ENTITY); el movimiento se hace con dos cámaras e interpolación. Pase lo que pase (fin, salto, muerte,
 * pausa, fallo) se devuelve la cámara normal, la velocidad normal y los controles.
 *
 * Sin coma flotante en tiempo de ejecución: las distancias se comprueban con cajas (IS_ENTITY_AT_COORD), las
 * velocidades positivas se comparan por sus bits y la mira se lleva en dieciseisavos de metro.
 */
#include <stddef.h>
#include "phase_one.h"
#include "travel_audio.h"

#ifndef LSZ_ESCAPE_TEST
#include "xsdk/plugin.h"
#include "trace.h"
#endif

#ifndef ESCAPE_PTR
#define ESCAPE_PTR(pointer) ((uint32_t)(uintptr_t)(pointer))
#endif

/* Natives de TU0 (dirección y firma de los primeros 32 bytes comprobadas en base.img). */
#define ATTACH_TO_TRAILER UINT32_C(0x82DF4E18)        // ATTACH_VEHICLE_TO_TRAILER         0x2f6f2306
#define DETACH_TRAILER UINT32_C(0x82DF4E68)           // DETACH_VEHICLE_FROM_TRAILER       0xcb7d1c47
#define TRAILER_ATTACHED UINT32_C(0x82DF4E78)         // IS_VEHICLE_ATTACHED_TO_TRAILER    0x0d95cb0b
#define ADD_EXPLOSION UINT32_C(0x82D85CF0)            // ADD_EXPLOSION                     0x6fe63c33
#define EXPLODE_VEHICLE UINT32_C(0x82DF4388)          // EXPLODE_VEHICLE                   0x1c9f88fa
#define ENTITY_HEALTH UINT32_C(0x82D77520)            // GET_ENTITY_HEALTH                 0x77717403
#define SET_HEALTH UINT32_C(0x82D78408)               // SET_ENTITY_HEALTH                 0x42c9c1d0
#define ENTITY_VELOCITY UINT32_C(0x82D778E0)          // GET_ENTITY_VELOCITY               0xad568bd2
#define SET_VELOCITY UINT32_C(0x82D78630)             // SET_ENTITY_VELOCITY               0x088f2086
#define ENTITY_SPEED UINT32_C(0x82D777F8)             // GET_ENTITY_SPEED                  0x1a9537c6
#define SCRIPT_FIRE UINT32_C(0x82D5C8A0)              // START_SCRIPT_FIRE                 0x2d468e04
#define BLIP_FOR_ENTITY UINT32_C(0x82D7D0F0)          // ADD_BLIP_FOR_ENTITY               0x3290524a
#define BLIP_FOR_COORD UINT32_C(0x82D61CE8)           // ADD_BLIP_FOR_COORD                0x232d5336
#define BLIP_ROUTE UINT32_C(0x82D613B8)               // SET_BLIP_ROUTE                    0xb47e0708
#define BLIP_COLOUR UINT32_C(0x82D62060)              // SET_BLIP_COLOUR                   0x4065a1da
#define BLIP_REMOVE UINT32_C(0x82D62508)              // REMOVE_BLIP                       0x67246451
#define CREATE_CAR UINT32_C(0x82E06618)               // CREATE_VEHICLE                    0x0f3d3bd5
#define PLACE_CAR UINT32_C(0x82DF3F40)                // SET_VEHICLE_ON_GROUND_PROPERLY    0x3deec2d7
#define RELEASE_CAR UINT32_C(0x82D782D8)              // SET_VEHICLE_AS_NO_LONGER_NEEDED   0xf528a907
#define ROAD_NODE UINT32_C(0x82DAD838)                // GET_CLOSEST_VEHICLE_NODE_WITH_HEADING 0xef9114b6
#define PED_IN_CAR UINT32_C(0x82DD1258)               // IS_PED_IN_VEHICLE                 0xf663ad25
#define CAR_OF_PED UINT32_C(0x82DD1898)               // GET_VEHICLE_PED_IS_IN             0x3ca9b3c1
#define PUT_IN_CAR UINT32_C(0x82DD1760)               // SET_PED_INTO_VEHICLE              0x028afab0
#define LEAVE_CAR UINT32_C(0x82DE5F10)                // TASK_LEAVE_VEHICLE                0x657dde26
#define WALK_TO UINT32_C(0x82DB8070)                  // TASK_GO_STRAIGHT_TO_COORD         0x373ce846
#define FACE UINT32_C(0x82DE64D8)                     // TASK_TURN_PED_TO_FACE_ENTITY      0xdcb7d39f
#define CLEAR_TASKS UINT32_C(0x82DE6500)              // CLEAR_PED_TASKS                   0x6b24257f
#define DRIVE_TO UINT32_C(0x82E0E0F8)                 // la orden de conducir del viaje    0x637e7b9a
#define AIM_AT UINT32_C(0x82E01788)                   // TASK_AIM_GUN_AT_ENTITY            0x65143549
#define GIVE_GUN UINT32_C(0x82DFC6E0)                 // GIVE_WEAPON_TO_PED                0x72a4f795
#define NO_CONTROL UINT32_C(0x82DAD120)               // DISABLE_CONTROL_ACTION            0x9c06c745
#define NEW_CAM UINT32_C(0x82D58348)                  // CREATE_CAM
#define CAM_ON_ENTITY UINT32_C(0x82D6DFF0)            // ATTACH_CAM_TO_ENTITY
#define CAM_LOOK_ENTITY UINT32_C(0x82D6E050)          // POINT_CAM_AT_ENTITY
#define CAM_LOOK_COORD UINT32_C(0x82D589B0)           // POINT_CAM_AT_COORD                0x6feb2d03
#define CAM_FOV UINT32_C(0x82D588F0)                  // SET_CAM_FOV
#define CAM_NEAR UINT32_C(0x82D58900)                 // SET_CAM_NEAR_CLIP
#define CAM_ACTIVE UINT32_C(0x82D585D0)               // SET_CAM_ACTIVE
#define CAM_INTERP UINT32_C(0x82D89928)               // SET_CAM_ACTIVE_WITH_INTERP        0x33c706e8
#define CAM_RENDER UINT32_C(0x82D58310)               // RENDER_SCRIPT_CAMS
#define CAM_DESTROY UINT32_C(0x82D584E8)              // DESTROY_CAM
#define DRAW_BOX UINT32_C(0x82D7BCB8)                 // DRAW_RECT                         0xba7f525c
#define TIME_SCALE UINT32_C(0x82D65F98)               // SET_TIME_SCALE                    0xeb9bc249
#define HIDE_HUD UINT32_C(0x82D4F978)                 // HIDE_HUD_AND_RADAR_THIS_FRAME     0xafe526c6
#define TEXT_BEGIN UINT32_C(0x82D60B88)               // objetivo abajo
#define TEXT_ADD UINT32_C(0x82D60E40)
#define TEXT_END UINT32_C(0x82D60B98)
#define HELP_START UINT32_C(0x82D60CD0)
#define HELP_FINISH UINT32_C(0x82D60CE0)
/* V2.48: Franklin y Chop. */
#define LAST_VEHICLE UINT32_C(0x82DB1E40)             // GET_PLAYERS_LAST_VEHICLE          0x5bb616cb
#define INVINCIBLE UINT32_C(0x82D78418)               // SET_ENTITY_INVINCIBLE             0xcb7cef18
#define ENTITY_COORDS_SET UINT32_C(0x82D78380)               // SET_ENTITY_COORDS                 0xa33a2dea
#define SET_HEADING UINT32_C(0x82D783F8)              // SET_ENTITY_HEADING                0xeb141917
#define ENTER_CAR UINT32_C(0x82DE5EE8)                // TASK_ENTER_VEHICLE                0x89019400
#define LEAVE_GROUP UINT32_C(0x82DD2840)              // REMOVE_PED_FROM_GROUP             0x17e309fd
#define JOIN_GROUP UINT32_C(0x82DD2810)               // SET_PED_AS_GROUP_MEMBER           0x8abe1935
#define PLAYER_GROUP UINT32_C(0x82DB1C40)             // GET_PLAYER_GROUP                  0x23a4076e
#define PLAYER_INDEX UINT32_C(0x82DB1EA8)             // PLAYER_ID                         0x5d0cb5a3
#define STORY_PED UINT32_C(0x82DAE978)                // CREATE_PED (el mismo que crea a Chop en la ruta)
#define REQUEST_ANIM UINT32_C(0x82DB6118)             // REQUEST_ANIM_DICT                 0x0eb91ee4
#define PLAY_ANIM UINT32_C(0x82DE62B0)                // TASK_PLAY_ANIM                    0x98070f66
#define SMASH_WINDOW UINT32_C(0x82DF4BF0)             // SMASH_VEHICLE_WINDOW              0x2a7c1194
#define KEEP_TASK UINT32_C(0x82DD3428)                // SET_PED_KEEP_TASK                 0x2fd1c98a
#define HALT_CAR UINT32_C(0x82DF48F8)                 // BRING_VEHICLE_TO_HALT             0x570398dd
#define ENTITY_FIRE UINT32_C(0x82D799A0)              // START_ENTITY_FIRE                 0xd27e7209

#define TREVOR_MODEL UINT32_C(0x9B810FA2)
#define PHANTOM_MODEL UINT32_C(0x809AA4CB)
#define TANKER_MODEL UINT32_C(0xD46F4737)
#define PISTOL UINT32_C(0x1B06D571)
#define FRANKLIN_MODEL UINT32_C(0x9B22DBAF)
#define CHOP_MODEL UINT32_C(0x14EC17EA)
#define BUFFALO_MODEL UINT32_C(0x2BEC3CBE)            // buffalo2, el de Franklin
#define MULE_MODEL UINT32_C(0x35ED670B)
#define BENSON_MODEL UINT32_C(0x7A61B330)
#define BARK_DICT "creatures@rottweiler@amb@world_dog_barking@idle_a"

enum {
    ESCAPE_DELAY_MS = 300000,     // 5 min de brote antes del aviso
    ESCAPE_RETRY_MS = 20000,      // tras un fallo, otro camión a los 20 s
    TRAILER_FRAGILE = 450,        // salud del remolque por debajo de la cual explota (empieza en 1000)
    IGNITE_DROP = 25,             // daño tras soltarlo que lo hace estallar
    IGNITE_TIMEOUT_MS = 15000,    // si algo falla en la cinemática del disparo, estalla solo
    RELEASE_HOLD_MS = 400,        // D-pad izquierda mantenido
    CHASE_EVERY_MS = 3500,
    CHASE_MAX = 36,
    BLAST_COUNT = 5,
    BLAST_EVERY_MS = 260,
    SLOW_GRACE_MS = 10000,        // al arrancar el camión tiene 10 s para coger velocidad
    SLOW_LIMIT_MS = 2000,         // lento más de 2 s: los zombis se suben
    SLOW_HIT_EVERY_MS = 600,
    SLOW_HIT = 35,
    AIM_TIMEOUT_MS = 6000,        // Trevor dispara solo
    AIM_LEAN_MS = 1500,           // primero se le ve asomarse
    AIM_TOLERANCE = 24,           // dieciseisavos de metro: 1,5 m
    SPAWN_RANGE = 220,            // el camión se crea cuando el jugador está a esta distancia
    INTRO_RANGE = 30,
    DPAD_LEFT = 0x0004,
    BUTTON_B = 0x2000,
    DRIVE_STYLE = 2 | 8 | 32 | 512 | 524288,  // como el «Franklin loco» del viaje
    /* V2.48: Franklin */
    CAR_FRAGILE = 250,            // salud del Buffalo por debajo de la cual no aguanta más
    AHEAD_EVERY_MS = 2200,        // un zombi sale al camino, por delante, cada 2,2 s
    AHEAD_MAX = 60,
    FETCH_EVERY_MS = 3000,        // zombis alrededor de Chop mientras se le busca
    FETCH_MAX = 8,
    BLOCKADE_SPAWN_RANGE = 250,   // los camiones se crean y se queman antes de que se vean de cerca
    BLOCKADE_SLOW_RANGE = 35,     // cámara lenta dentro de esta caja alrededor de la barricada
    BLOCKADE_SLOW_MS = 7000,
    CHOP_JUMP_SONG_MS = 101000,   // la pausa de la canción (1:41-2:00)
    CHOP_AFTER_BLOCKADE_MS = 2500,
    BLOCKADE_GIVE_UP_MS = 30000,  // si a 2:11 no pasó por la barricada (otra calle), Chop salta igual
    CHOP_REACH = 10,
};

enum { WHO_NONE, WHO_TREVOR, WHO_FRANKLIN };

typedef enum {
    ESCAPE_IDLE, ESCAPE_GOTO, ESCAPE_INTRO, ESCAPE_DRIVE, ESCAPE_AIM, ESCAPE_SHOT, ESCAPE_DEPART, ESCAPE_FLEE,
    ESCAPE_FAILED, ESCAPE_DONE,
    ESCAPE_FR_GOTO, ESCAPE_FR_INTRO, ESCAPE_FR_DRIVE, ESCAPE_FR_CHOP_OUT, ESCAPE_FR_FETCH, ESCAPE_FR_CHOP_BACK,
} EscapeStage;

/* Puntos aproximados: el más cercano de la red de carreteras se busca en el juego y se anota en el log en metros. */
typedef struct { float x, y, z; } EscapePoint;
static const EscapePoint truck_guess = {1060.0f, 2680.0f, 39.0f};    // Route 68, al este de Harmony
static const EscapePoint canyon_guess = {300.0f, 2650.0f, 50.0f};    // Route 68, en los cerros al oeste de Harmony
static const EscapePoint paleto_guess = {-210.0f, 6220.0f, 31.0f};   // Paleto Bay
static const EscapePoint blockade_guess = {1690.0f, 4800.0f, 41.0f}; // V2.48: Grapeseed, la calle principal

/* Una toma: la cámara va de [from] a [to] (respecto a [anchor]) mirando a [target], en [ms] milisegundos. */
/* Con Franklin, «truck» es su Buffalo. */
typedef enum { ON_TRUCK, ON_TRAILER, ON_PLAYER, ON_CHOP } ShotAnchor;
typedef enum { AT_TRUCK, AT_TRAILER, AT_PLAYER, AT_HORIZON, AT_CHOP } ShotTarget;
typedef enum {
    DO_NOTHING, DO_LEAVE_CAR, DO_WALK_TO_TANK, DO_FACE_TANK, DO_HORDE, DO_BOARD, DO_START,
    DO_FR_PREP, DO_BARK, DO_FR_GO, DO_FR_BOARD, DO_FR_START, DO_BRAKE, DO_CHOP_JUMP, DO_CHOP_RUN, DO_CHOP_RETURN,
    DO_FR_LINE,
} ShotAction;
typedef struct {
    uint8_t anchor, target, action;
    float from[3], to[3], fov;
    uint16_t ms;
} Shot;

/* La entrada: 21 s, el principio suave de la canción. */
static const Shot intro_shots[] = {
    {ON_TRUCK, AT_TRUCK, DO_LEAVE_CAR, {40.0f, 60.0f, 35.0f}, {24.0f, 34.0f, 14.0f}, 50.0f, 4000},   // aéreo que baja
    {ON_TRAILER, AT_TRAILER, DO_WALK_TO_TANK, {3.4f, 6.5f, 0.7f}, {3.4f, -6.0f, 0.9f}, 38.0f, 3000}, // a ras del tanque
    {ON_PLAYER, AT_PLAYER, DO_NOTHING, {0.7f, 1.5f, 0.65f}, {0.5f, 1.2f, 0.7f}, 35.0f, 3000},       // la cara de Trevor
    {ON_TRAILER, AT_PLAYER, DO_FACE_TANK, {-3.2f, 0.5f, 1.3f}, {-3.0f, -0.8f, 1.4f}, 40.0f, 3000},  // detrás del tanque
    {ON_PLAYER, AT_HORIZON, DO_HORDE, {0.6f, -1.6f, 0.8f}, {0.6f, -1.9f, 0.9f}, 45.0f, 3000},       // la horda al fondo
    {ON_TRUCK, AT_TRUCK, DO_BOARD, {1.6f, -1.2f, 3.4f}, {1.5f, -0.6f, 3.0f}, 45.0f, 3000},          // sube; el escape
    {ON_TRUCK, AT_TRUCK, DO_START, {-1.6f, 16.0f, 0.4f}, {-1.4f, 9.0f, 0.5f}, 55.0f, 2000},         // arranca
};
/* El disparo (cámara lenta): Trevor asomado; después el primer plano del impacto y el plano amplio. */
static const Shot lean_shot = {ON_TRUCK, AT_PLAYER, DO_NOTHING, {-3.6f, 3.2f, 1.8f}, {-3.4f, 2.6f, 1.9f}, 40.0f, AIM_LEAN_MS};
static const Shot blast_shots[] = {
    {ON_TRAILER, AT_TRAILER, DO_NOTHING, {5.0f, 7.0f, 1.6f}, {5.5f, 8.0f, 2.0f}, 40.0f, 1300},
    {ON_TRAILER, AT_TRAILER, DO_NOTHING, {-28.0f, 30.0f, 14.0f}, {-30.0f, 34.0f, 18.0f}, 55.0f, 2700},
};
/* La partida: el tractor se aleja entre el humo y la cámara sube. */
static const Shot depart_shots[] = {
    {ON_TRUCK, AT_TRUCK, DO_NOTHING, {0.0f, -22.0f, 3.0f}, {0.0f, -45.0f, 4.0f}, 45.0f, 3500},
    {ON_TRUCK, AT_TRUCK, DO_NOTHING, {0.0f, -40.0f, 20.0f}, {0.0f, -70.0f, 60.0f}, 55.0f, 4500},
};

/* V2.48, Franklin. La entrada: 20 s, la introducción de «Run Through the Ruins». */
static const Shot fr_intro_shots[] = {
    {ON_TRUCK, AT_TRUCK, DO_FR_PREP, {30.0f, 40.0f, 30.0f}, {14.0f, 20.0f, 10.0f}, 50.0f, 4000},    // aéreo que baja
    {ON_CHOP, AT_CHOP, DO_BARK, {1.2f, 1.8f, 0.4f}, {0.9f, 1.4f, 0.5f}, 40.0f, 3500},              // Chop ladra
    {ON_PLAYER, AT_HORIZON, DO_HORDE, {0.6f, -1.6f, 0.8f}, {0.6f, -1.9f, 0.9f}, 45.0f, 3500},      // la horda al fondo
    {ON_PLAYER, AT_PLAYER, DO_FR_GO, {0.7f, 1.5f, 0.65f}, {0.5f, 1.2f, 0.7f}, 35.0f, 3000},        // «Chop, vamonos»
    {ON_TRUCK, AT_TRUCK, DO_FR_BOARD, {-4.0f, 1.0f, 1.2f}, {-3.5f, -1.0f, 1.4f}, 45.0f, 3000},     // suben
    {ON_TRUCK, AT_TRUCK, DO_FR_START, {-1.2f, 12.0f, 0.4f}, {-1.0f, 6.0f, 0.5f}, 55.0f, 3000},     // arranca
};
/* Chop salta (6,5 s): el Buffalo frena, Chop sale por la ventana del copiloto y corre tras un zombi. */
static const Shot chop_out_shots[] = {
    {ON_TRUCK, AT_TRUCK, DO_BRAKE, {2.2f, 10.0f, 0.5f}, {1.8f, 7.0f, 0.6f}, 45.0f, 2000},
    {ON_TRUCK, AT_CHOP, DO_CHOP_JUMP, {3.6f, 1.5f, 1.0f}, {4.6f, -1.0f, 1.2f}, 40.0f, 2000},
    {ON_TRUCK, AT_CHOP, DO_CHOP_RUN, {0.0f, -2.6f, 2.0f}, {0.0f, -1.6f, 1.8f}, 50.0f, 2500},
};
/* Chop vuelve (6 s): sube otra vez y Franklin le dice lo suyo. */
static const Shot chop_back_shots[] = {
    {ON_CHOP, AT_CHOP, DO_CHOP_RETURN, {1.6f, 2.4f, 0.5f}, {1.0f, 1.5f, 0.6f}, 40.0f, 2500},
    {ON_PLAYER, AT_PLAYER, DO_FR_LINE, {0.6f, 1.4f, 0.65f}, {0.5f, 1.1f, 0.7f}, 35.0f, 3500},
};

static struct {
    EscapeStage stage;
    uint32_t outbreak_since, stage_since, released_at, hold_since, next_chase, next_blast;
    uint32_t truck, trailer, blip, own_car;
    LszVector truck_point, canyon, paleto;
    uint32_t truck_heading, canyon_heading, paleto_heading;
    int32_t release_health;
    unsigned chased, blasts, attempts;
    bool models_requested, points_ready, warned_detach, out_of_truck, prompting;
    /* cinemática */
    uint32_t cam, cam_to, shot_since;
    int shot;
    bool rendering, slow_motion, fired, interrupted;
    /* velocidad */
    uint32_t drive_since, slow_since, next_hit;
    bool slow_warned;
    /* mira, en dieciseisavos de metro respecto al remolque */
    int aim_x, aim_z;
    bool trigger_down;
    /* V2.48: quién hace la huida, y lo de Franklin */
    uint8_t who;
    bool done_trevor, done_franklin;
    uint32_t chop, board_car, song_start, blockade_a, blockade_b, slow_at, passed_at, blockade_since;
    LszVector blockade;
    uint32_t blockade_heading;
    unsigned fetch_chased, smashed;
    bool fr_points, own_buffalo, buffalo_requested, blockade_requested, chop_model, chop_guarded;
    bool fr_slow, passed, chop_running;
} escape;

static bool escape_due(uint32_t time, uint32_t deadline) { return (int32_t)(time - deadline) >= 0; }

/* Entero (en dieciseisavos) a los bits de un float, sin operaciones de coma flotante. */
static uint32_t sixteenths_bits(int value)
{
    if (!value) return 0;
    uint32_t sign = value < 0 ? UINT32_C(0x80000000) : 0;
    uint32_t magnitude = (uint32_t)(value < 0 ? -value : value);
    unsigned power = 31u - (unsigned)__builtin_clz(magnitude);
    uint32_t mantissa = power > 23 ? magnitude >> (power - 23) : magnitude << (23 - power);
    return sign | ((127u + power - 4u) << 23) | (mantissa & 0x7fffffu);
}

/* Bits de un float a metros enteros (truncado), solo para el log. */
static int meters(uint32_t bits)
{
    const int exponent = (int)((bits >> 23) & 0xffu) - 127;
    if (exponent < 0) return 0;
    const uint32_t mantissa = (bits & 0x7fffffu) | 0x800000u;
    const int whole = exponent > 23 ? (int)(mantissa << (exponent - 23)) : (int)(mantissa >> (23 - exponent));
    return (bits & UINT32_C(0x80000000)) ? -whole : whole;
}

static void escape_objective(const char *text)
{
    (void)CALL(TEXT_BEGIN, ESCAPE_PTR("STRING"));
    (void)CALL(TEXT_ADD, ESCAPE_PTR(text));
    (void)CALL(TEXT_END, 7000, 1);
}

static void escape_help(const char *text)
{
    (void)CALL(HELP_START, ESCAPE_PTR("STRING"));
    (void)CALL(TEXT_ADD, ESCAPE_PTR(text));
    (void)CALL(HELP_FINISH, 0, 0, 0, 180);
}

static bool alive(uint32_t entity) { return entity && CALL(LSZ_EXISTS, entity) && !CALL(LSZ_DEAD, entity, 0); }

static bool near_point(uint32_t entity, LszVector at, float size)
{
    const uint32_t s = lsz_float(size);
    return CALL(LSZ_ENTITY_AT_COORD, entity, at.x, at.y, at.z, s, s, s, 0, 1, 0) != 0;
}

static bool near_entity(uint32_t entity, uint32_t other, float size)
{
    if (!alive(other)) return false;
    const LszVector at = VECTOR(LSZ_GET_COORDS, other, 1);
    return near_point(entity, at, size);
}

static void drop_blip(void)
{
    if (escape.blip) (void)CALL(BLIP_REMOVE, ESCAPE_PTR(&escape.blip));
    escape.blip = 0;
}

static void blip_entity(uint32_t entity, unsigned colour)
{
    drop_blip();
    escape.blip = CALL(BLIP_FOR_ENTITY, entity);
    if (escape.blip) (void)CALL(BLIP_COLOUR, escape.blip, colour);
}

static void blip_route(LszVector at)
{
    drop_blip();
    escape.blip = CALL(BLIP_FOR_COORD, at.x, at.y, at.z);
    if (!escape.blip) return;
    (void)CALL(BLIP_COLOUR, escape.blip, 5);
    (void)CALL(BLIP_ROUTE, escape.blip, 1);
}

static void release_entity(uint32_t *entity)
{
    if (*entity && CALL(LSZ_EXISTS, *entity)) (void)CALL(RELEASE_CAR, ESCAPE_PTR(entity));
    *entity = 0;
}

static void release_models(void)
{
    if (!escape.models_requested) return;
    (void)CALL(LSZ_RELEASE_MODEL, PHANTOM_MODEL);
    (void)CALL(LSZ_RELEASE_MODEL, TANKER_MODEL);
    escape.models_requested = false;
}

static void set_stage(uint32_t time, EscapeStage stage)
{
    escape.stage = stage;
    escape.stage_since = time;
}

/* ---------------------------------------------------------------- cinemática */

static void cine_destroy(uint32_t *cam)
{
    if (*cam) (void)CALL(CAM_DESTROY, *cam, 0);
    *cam = 0;
}

static void cine_slow(bool on)
{
    if (escape.slow_motion == on) return;
    escape.slow_motion = on;
    (void)CALL(TIME_SCALE, lsz_float(on ? 0.3f : 1.0f));
}

/* Deja todo como estaba: cámara del juego, velocidad normal. Se llama siempre que una cinemática termina. */
static void cine_stop(void)
{
    if (escape.rendering) (void)CALL(CAM_RENDER, 0, 0, 0, 1, 0);
    escape.rendering = false;
    cine_destroy(&escape.cam);
    cine_destroy(&escape.cam_to);
    cine_slow(false);
    escape.shot = -1;
}

static uint32_t shot_entity(uint8_t which, uint32_t player)
{
    switch (which) {
    case ON_TRUCK: return escape.truck;
    case ON_TRAILER: return escape.trailer;
    case ON_CHOP: return escape.chop;
    default: return player;
    }
}

static uint32_t new_camera(const Shot *shot, const float *offset, uint32_t player)
{
    const uint32_t anchor = shot_entity(shot->anchor, player);
    if (!anchor || !CALL(LSZ_EXISTS, anchor)) return 0;
    const uint32_t cam = CALL(NEW_CAM, ESCAPE_PTR("DEFAULT_SCRIPTED_CAMERA"), 0);
    if (!cam || cam == UINT32_MAX) return 0;
    (void)CALL(CAM_ON_ENTITY, cam, anchor, lsz_float(offset[0]), lsz_float(offset[1]), lsz_float(offset[2]), 1);
    if (shot->target == AT_HORIZON) {
        const LszVector far = VECTOR(LSZ_WAYPOINT_OFFSET, escape.truck, 0, lsz_float(-120.0f), lsz_float(3.0f));
        (void)CALL(CAM_LOOK_COORD, cam, far.x, far.y, far.z);
    } else {
        const uint32_t target = shot->target == AT_TRUCK ? escape.truck
                              : shot->target == AT_TRAILER ? escape.trailer
                              : shot->target == AT_CHOP ? escape.chop : player;
        (void)CALL(CAM_LOOK_ENTITY, cam, target, 0, 0, lsz_float(shot->target == AT_CHOP ? 0.3f : 0.7f), 1);
    }
    (void)CALL(CAM_FOV, cam, lsz_float(shot->fov));
    (void)CALL(CAM_NEAR, cam, lsz_float(0.2f));
    return cam;
}

static void franklin_action(uint8_t action, uint32_t player);

static void shot_action(uint8_t action, uint32_t player)
{
    if (action >= DO_FR_PREP) {
        franklin_action(action, player);
        return;
    }
    switch (action) {
    case DO_LEAVE_CAR: {
        const uint32_t car = CALL(CAR_OF_PED, player, 0);
        if (car && car != escape.truck) {
            escape.own_car = car;
            (void)CALL(LEAVE_CAR, player, car, 0);
        }
        break;
    }
    case DO_WALK_TO_TANK: {
        const LszVector side = VECTOR(LSZ_WAYPOINT_OFFSET, escape.trailer, lsz_float(2.6f), lsz_float(1.0f), 0);
        (void)CALL(WALK_TO, player, side.x, side.y, side.z, lsz_float(1.0f), 4000, lsz_float(400.0f), lsz_float(0.2f));
        break;
    }
    case DO_FACE_TANK:
        (void)CALL(FACE, player, escape.trailer, 2500);
        break;
    case DO_HORDE:
    {
        static const float sides[] = {-8.0f, 8.0f, -14.0f, 12.0f};
        static const float backs[] = {-110.0f, -116.0f, -122.0f, -128.0f};
        for (unsigned i = 0; i < 4; ++i) {
            if (lsz_phase_chaser(escape.shot_since, escape.truck, player, sides[i], backs[i])) ++escape.chased;
        }
    }
        break;
    case DO_BOARD:
        (void)CALL(CLEAR_TASKS, player);
        (void)CALL(PUT_IN_CAR, player, escape.truck, UINT32_MAX);  // -1: al volante
        break;
    case DO_START:
        (void)CALL(DRIVE_TO, player, escape.truck, escape.canyon.x, escape.canyon.y, escape.canyon.z,
                   lsz_float(14.0f), DRIVE_STYLE, lsz_float(5.0f));
        break;
    default:
        break;
    }
}

/* Pone una toma: dos cámaras (desde y hasta) y la interpolación entre ellas. false si no se pudo. */
static bool cine_shot(uint32_t time, const Shot *shot, uint32_t player, int index)
{
    escape.shot_since = time;
    escape.shot = index;
    shot_action(shot->action, player);
    const uint32_t from = new_camera(shot, shot->from, player);
    const uint32_t to = from ? new_camera(shot, shot->to, player) : 0;
    lsz_trace_event("huida: toma %d (camaras %08X -> %08X)", index, (unsigned)from, (unsigned)to);
    cine_destroy(&escape.cam);
    cine_destroy(&escape.cam_to);
    if (!from) return false;
    escape.cam = from;
    escape.cam_to = to;
    (void)CALL(CAM_ACTIVE, from, 1);
    if (!escape.rendering) {
        (void)CALL(CAM_RENDER, 1, 0, 0, 1, 0);
        escape.rendering = true;
    }
    if (to) (void)CALL(CAM_INTERP, to, from, shot->ms, 1, 1);
    return true;
}

/* Cada fotograma de una cinemática: barras negras, sin HUD y sin controles del juego. */
static void cine_bars(void)
{
    (void)CALL(DRAW_BOX, lsz_float(0.5f), lsz_float(0.06f), lsz_float(1.0f), lsz_float(0.12f), 0, 0, 0, 255);
    (void)CALL(DRAW_BOX, lsz_float(0.5f), lsz_float(0.94f), lsz_float(1.0f), lsz_float(0.12f), 0, 0, 0, 255);
}

static void cine_frame(void)
{
    static const uint8_t controls[] = {21, 22, 23, 24, 25, 30, 31, 59, 60, 63, 64, 69, 70, 71, 72, 75, 76, 85, 92};
    for (unsigned i = 0; i < sizeof controls; ++i) (void)CALL(NO_CONTROL, 0, controls[i], 1);
    (void)CALL(HIDE_HUD);
    cine_bars();
}

/* Avanza una lista de tomas. Devuelve true cuando terminó (o cuando una toma no se pudo poner). */
static bool cine_run(uint32_t time, const Shot *shots, int count, uint32_t player)
{
    if (escape.shot < 0) return !cine_shot(time, &shots[0], player, 0);
    if (time - escape.shot_since < shots[escape.shot].ms) return false;
    const int next = escape.shot + 1;
    if (next >= count) return true;
    if (!cine_shot(time, &shots[next], player, next)) return true;
    return false;
}

/* ---------------------------------------------------------------- misión */

static bool snap_point(EscapePoint guess, LszVector *out, uint32_t *heading, const char *what)
{
    LszVector node = {0, 0, 0};
    uint32_t h = 0;
    if (!CALL(ROAD_NODE, lsz_float(guess.x), lsz_float(guess.y), lsz_float(guess.z), ESCAPE_PTR(&node),
              ESCAPE_PTR(&h), 1, lsz_float(3.0f), 0)) return false;
    *out = node;
    *heading = h;
    lsz_trace_event("huida: %s en la carretera = %d, %d, %d (metros)", what, meters(node.x), meters(node.y),
                    meters(node.z));
    return true;
}

static bool prepare_points(void)
{
    if (escape.points_ready) return true;
    LszVector truck, canyon, paleto;
    uint32_t a, b, c;
    if (!snap_point(truck_guess, &truck, &a, "camion") || !snap_point(canyon_guess, &canyon, &b, "canon") ||
        !snap_point(paleto_guess, &paleto, &c, "Paleto Bay")) return false;
    escape.truck_point = truck;
    escape.canyon = canyon;
    escape.paleto = paleto;
    escape.truck_heading = a;
    escape.canyon_heading = b;
    escape.paleto_heading = c;
    escape.points_ready = true;
    return true;
}

static void blast_step(uint32_t time)
{
    static const float along[BLAST_COUNT] = {0.0f, 4.5f, -4.5f, 2.0f, -2.5f};
    if (!escape_due(time, escape.next_blast) || escape.blasts >= BLAST_COUNT) return;
    const uint32_t source = escape.trailer && CALL(LSZ_EXISTS, escape.trailer) ? escape.trailer : 0;
    if (!source) {
        escape.blasts = BLAST_COUNT;
        return;
    }
    const LszVector at = VECTOR(LSZ_WAYPOINT_OFFSET, source, 0, lsz_float(along[escape.blasts]), lsz_float(0.8f));
    if (escape.blasts == 0) (void)CALL(EXPLODE_VEHICLE, source, 1, 0);
    // tipo 9 (surtidor de gasolina) y 7 (auto), alternados; se oye, visible, sacude la cámara.
    (void)CALL(ADD_EXPLOSION, at.x, at.y, at.z, (escape.blasts & 1u) ? 7 : 9, lsz_float(1.0f), 1, 0,
               lsz_float(escape.blasts == 0 ? 1.5f : 0.7f));
    if (escape.blasts == 1 || escape.blasts == 3) (void)CALL(SCRIPT_FIRE, at.x, at.y, at.z, 10, 1);
    ++escape.blasts;
    escape.next_blast = time + BLAST_EVERY_MS;
    lsz_trace_event("huida: explosion %u del remolque", escape.blasts);
}

static void start_blast(uint32_t time)
{
    escape.blasts = 0;
    escape.next_blast = time;
}

static void fail(uint32_t time, const char *why)
{
    lsz_trace_event("huida: mision fallida (%s); otro intento en %u s", why, (unsigned)(ESCAPE_RETRY_MS / 1000));
    cine_stop();
    lsz_travel_audio_set(false);
    drop_blip();
    start_blast(time);
    if (escape.who == WHO_FRANKLIN) {
        escape.blasts = BLAST_COUNT;  // Franklin va dentro: aquí no explota nada
        escape.fr_slow = false;
        escape_objective("El Buffalo no aguanto. Sandy sigue perdido: busca otro coche con Chop.");
    } else {
        escape_objective("El remolque exploto. Sandy sigue perdido: vuelve por otro camion.");
    }
    set_stage(time, ESCAPE_FAILED);
}

static void begin_goto(uint32_t time)
{
    ++escape.attempts;
    escape.who = WHO_TREVOR;
    escape.chased = 0;
    escape.warned_detach = escape.out_of_truck = escape.fired = false;
    lsz_trace_event("huida: aviso de huida (intento %u)", escape.attempts);
    escape_objective(escape.attempts == 1 ? "Sandy Shores esta perdido. Ve por el camion cisterna de la Route 68."
                                          : "Hay otro camion cisterna en la Route 68. Ve por el.");
    blip_route(escape.truck_point);
    set_stage(time, ESCAPE_GOTO);
}

static bool spawn_truck(uint32_t time)
{
    if (!escape.models_requested) {
        (void)CALL(LSZ_REQUEST_MODEL, PHANTOM_MODEL);
        (void)CALL(LSZ_REQUEST_MODEL, TANKER_MODEL);
        escape.models_requested = true;
        escape.stage_since = time;
    }
    if (!CALL(LSZ_MODEL_LOADED, PHANTOM_MODEL) || !CALL(LSZ_MODEL_LOADED, TANKER_MODEL)) {
        if (time - escape.stage_since > 30000u) {
            lsz_trace_event("huida: los modelos del camion no cargaron en 30 s; se reintenta");
            release_models();
        }
        return false;
    }
    const LszVector at = escape.truck_point;
    escape.truck = CALL(CREATE_CAR, PHANTOM_MODEL, at.x, at.y, at.z, escape.truck_heading, 0, 0);
    if (!escape.truck) return false;
    (void)CALL(PLACE_CAR, escape.truck);
    const LszVector behind = VECTOR(LSZ_WAYPOINT_OFFSET, escape.truck, 0, lsz_float(-9.5f), lsz_float(0.5f));
    escape.trailer = CALL(CREATE_CAR, TANKER_MODEL, behind.x, behind.y, behind.z, escape.truck_heading, 0, 0);
    release_models();
    if (!escape.trailer) {
        lsz_trace_event("huida: no se pudo crear el remolque; se suelta el camion");
        release_entity(&escape.truck);
        return false;
    }
    (void)CALL(PLACE_CAR, escape.trailer);
    (void)CALL(ATTACH_TO_TRAILER, escape.truck, escape.trailer, lsz_float(1.1f));
    lsz_fuel_set(escape.truck, 85);
    lsz_trace_event("huida: camion %08X y remolque %08X creados (enganchado = %u)", (unsigned)escape.truck,
                    (unsigned)escape.trailer, (unsigned)CALL(TRAILER_ATTACHED, escape.truck));
    blip_entity(escape.truck, 5);
    return true;
}

static void begin_intro(uint32_t time)
{
    lsz_trace_event("huida: llega al camion; cinematica de entrada y cancion");
    drop_blip();
    lsz_travel_audio_song(LSZ_SONG_TREVOR_ESCAPE);
    lsz_travel_audio_set(true);
    escape.shot = -1;
    set_stage(time, ESCAPE_INTRO);
}

static void begin_drive(uint32_t time, uint32_t player)
{
    cine_stop();
    if (!CALL(PED_IN_CAR, player, escape.truck, 0)) {
        (void)CALL(CLEAR_TASKS, player);
        (void)CALL(PUT_IN_CAR, player, escape.truck, UINT32_MAX);
    }
    (void)CALL(CLEAR_TASKS, player);  // el jugador toma el volante
    if (!CALL(TRAILER_ATTACHED, escape.truck)) (void)CALL(ATTACH_TO_TRAILER, escape.truck, escape.trailer, lsz_float(1.1f));
    blip_route(escape.canyon);
    escape_objective("A fondo por la Route 68 hacia el oeste. Si frenas, la horda alcanza el remolque.");
    escape.next_chase = time + 4000;
    escape.drive_since = time;
    escape.slow_since = 0;
    escape.slow_warned = false;
    lsz_trace_event("huida: Trevor al volante del camion");
    set_stage(time, ESCAPE_DRIVE);
}

static void chase(uint32_t time, uint32_t player)
{
    if (escape.chased >= CHASE_MAX || !escape_due(time, escape.next_chase)) return;
    escape.next_chase = time + CHASE_EVERY_MS;
    static const float sides[] = {-7.0f, 6.0f, -3.0f, 9.0f};
    static const float backs[] = {-45.0f, -52.0f, -60.0f, -48.0f};
    const unsigned pick = escape.chased % 4u;
    if (lsz_phase_chaser(time, escape.truck, player, sides[pick], backs[pick])) ++escape.chased;
}

/* Si va lento, la horda alcanza [victim] (el remolque o el Buffalo) y lo va rompiendo. */
static void slow_penalty(uint32_t time, bool exempt, uint32_t victim, const char *warning)
{
    if (time - escape.drive_since < SLOW_GRACE_MS || exempt) {
        escape.slow_since = 0;
        return;
    }
    const uint32_t speed = CALL(ENTITY_SPEED, escape.truck);  // m/s, positivo: se compara por sus bits
    if (speed >= lsz_float(11.0f)) {  // 40 km/h
        escape.slow_since = 0;
        escape.slow_warned = false;
        return;
    }
    if (!escape.slow_since) escape.slow_since = time;
    if (time - escape.slow_since < SLOW_LIMIT_MS) return;
    escape.prompting = true;
    escape_help(warning);
    if (!escape.slow_warned) {
        escape.slow_warned = true;
        escape.next_hit = time;
        lsz_trace_event("huida: va lento; la horda lo alcanza");
    }
    if (!escape_due(time, escape.next_hit)) return;
    escape.next_hit = time + SLOW_HIT_EVERY_MS;
    const int32_t health = (int32_t)CALL(ENTITY_HEALTH, victim);
    (void)CALL(SET_HEALTH, victim, (uint32_t)(health - SLOW_HIT));
    if (escape.who == WHO_FRANKLIN && escape.smashed < 4) (void)CALL(SMASH_WINDOW, victim, escape.smashed++);
}

static bool hold_release(uint32_t time, uint16_t buttons)
{
    if (!(buttons & DPAD_LEFT)) {
        escape.hold_since = 0;
        return false;
    }
    if (!escape.hold_since) escape.hold_since = time;
    return time - escape.hold_since >= RELEASE_HOLD_MS;
}

static void release_trailer(uint32_t time, uint32_t player)
{
    const LszVector speed = VECTOR(ENTITY_VELOCITY, escape.truck);
    (void)CALL(DETACH_TRAILER, escape.truck);
    // Newton: el remolque se va con la velocidad que llevaba el camión y frena él solo por rozamiento.
    (void)CALL(SET_VELOCITY, escape.trailer, speed.x, speed.y, speed.z);
    escape.release_health = (int32_t)CALL(ENTITY_HEALTH, escape.trailer);
    escape.released_at = time;
    drop_blip();
    lsz_trace_event("huida: remolque suelto en el canon (salud %d); cinematica del disparo", (int)escape.release_health);
    // Cinemática del disparo: cámara lenta, Trevor se asoma con la pistola.
    (void)CALL(GIVE_GUN, player, PISTOL, 60, 0, 1);
    (void)CALL(AIM_AT, player, escape.trailer, 10000, 0);
    escape.aim_x = 7 * 16;   // la mira empieza a 7 m a un lado y 4 m arriba del remolque
    escape.aim_z = 4 * 16;
    escape.trigger_down = true;  // hay que soltar RT antes de disparar
    escape.fired = false;
    escape.shot = -1;
    cine_slow(true);
    set_stage(time, ESCAPE_AIM);
}

static void drive(uint32_t time, uint32_t player, uint16_t buttons)
{
    if (!alive(escape.truck)) {
        fail(time, "el camion quedo destruido");
        return;
    }
    if (!alive(escape.trailer) || (int32_t)CALL(ENTITY_HEALTH, escape.trailer) < TRAILER_FRAGILE) {
        fail(time, "el remolque recibio demasiado dano");
        return;
    }
    if (!CALL(PED_IN_CAR, player, escape.truck, 0)) {
        if (!escape.out_of_truck) {
            escape.out_of_truck = true;
            blip_entity(escape.truck, 5);
            escape_objective("Vuelve al camion.");
        }
        return;
    }
    if (escape.out_of_truck) {
        escape.out_of_truck = false;
        escape.warned_detach = false;
        blip_route(escape.canyon);
    }
    if (!CALL(TRAILER_ATTACHED, escape.truck)) {
        if (near_entity(escape.truck, escape.trailer, 11.0f)) {
            (void)CALL(ATTACH_TO_TRAILER, escape.truck, escape.trailer, lsz_float(1.1f));
            lsz_trace_event("huida: remolque enganchado otra vez");
            escape.warned_detach = false;
            blip_route(escape.canyon);
        } else if (!escape.warned_detach) {
            escape.warned_detach = true;
            blip_entity(escape.trailer, 1);
            escape_objective("Se solto el remolque. Retrocede hasta engancharlo.");
            lsz_trace_event("huida: el remolque se solto antes del canon");
        }
        return;
    }
    chase(time, player);
    const bool at_canyon = near_point(escape.truck, escape.canyon, 70.0f);
    slow_penalty(time, at_canyon, escape.trailer, "No frenes! Los zombis se suben al remolque.");
    if (at_canyon) {
        escape.prompting = true;
        escape_help("Manten D-pad izquierda para soltar el remolque.");
        if (hold_release(time, buttons)) release_trailer(time, player);
    } else {
        escape.hold_since = 0;
    }
}

/* Apuntado: la cámara mira al remolque desde la cabina; el stick derecho mueve la mira y RT dispara. */
static void aim(uint32_t time, uint32_t player, int stick_x, int stick_y, bool trigger)
{
    cine_frame();
    if (escape.shot < 0) {
        (void)cine_shot(time, &lean_shot, player, 0);
        return;
    }
    if (escape.shot == 0) {
        if (time - escape.shot_since < AIM_LEAN_MS) return;
        // Segunda toma: sobre el hombro de Trevor, mirando atrás al remolque.
        static const Shot over_shoulder = {ON_TRUCK, AT_TRAILER, DO_NOTHING, {-2.7f, 0.6f, 2.4f}, {-2.7f, 0.6f, 2.4f}, 45.0f, 0};
        const uint32_t cam = new_camera(&over_shoulder, over_shoulder.from, player);
        cine_destroy(&escape.cam);
        cine_destroy(&escape.cam_to);
        escape.cam = cam;
        if (cam) (void)CALL(CAM_ACTIVE, cam, 1);
        escape.shot = 1;
        escape.shot_since = time;
        lsz_trace_event("huida: apuntado (camara %08X)", (unsigned)cam);
    }
    // Stick derecho: hasta medio metro por fotograma.
    const int dead = 7000;
    if (stick_x > dead || stick_x < -dead) escape.aim_x += stick_x / 4096;
    if (stick_y > dead || stick_y < -dead) escape.aim_z += stick_y / 4096;
    if (escape.aim_x > 256) escape.aim_x = 256;
    if (escape.aim_x < -256) escape.aim_x = -256;
    if (escape.aim_z > 160) escape.aim_z = 160;
    if (escape.aim_z < -96) escape.aim_z = -96;
    if (escape.cam && alive(escape.trailer)) {
        (void)CALL(CAM_LOOK_ENTITY, escape.cam, escape.trailer, sixteenths_bits(escape.aim_x), 0,
                   sixteenths_bits(escape.aim_z + 11), 1);
    }
    // La mira: una cruz pequeña en el centro.
    (void)CALL(DRAW_BOX, lsz_float(0.5f), lsz_float(0.5f), lsz_float(0.02f), lsz_float(0.003f), 255, 255, 255, 220);
    (void)CALL(DRAW_BOX, lsz_float(0.5f), lsz_float(0.5f), lsz_float(0.0018f), lsz_float(0.035f), 255, 255, 255, 220);
    escape_help("Apunta al remolque con el stick derecho y dispara con RT.");
    escape.prompting = true;
    const bool on_target = escape.aim_x <= AIM_TOLERANCE && escape.aim_x >= -AIM_TOLERANCE &&
                           escape.aim_z <= AIM_TOLERANCE && escape.aim_z >= -AIM_TOLERANCE;
    const bool pressed = trigger && !escape.trigger_down;
    escape.trigger_down = trigger;
    const bool timeout = time - escape.stage_since >= AIM_TIMEOUT_MS;
    if ((pressed && on_target) || timeout) {
        lsz_trace_event("huida: disparo al remolque (%s)", timeout ? "Trevor dispara solo" : "el jugador");
        escape.fired = true;
        (void)CALL(CLEAR_TASKS, player);
        start_blast(time);
        escape.shot = -1;
        set_stage(time, ESCAPE_SHOT);
    }
}


/* ---------------------------------------------------------------- Franklin (V2.48) */

static bool chop_alive(void) { return alive(escape.chop); }

static void chop_join_group(void)
{
    if (!chop_alive()) return;
    const uint32_t group = CALL(PLAYER_GROUP, CALL0(PLAYER_INDEX));
    if ((int32_t)group >= 0) (void)CALL(JOIN_GROUP, escape.chop, group);
}

static void chop_guard(bool on)
{
    if (escape.chop_guarded == on || !chop_alive()) return;
    escape.chop_guarded = on;
    (void)CALL(INVINCIBLE, escape.chop, on ? 1 : 0);
    lsz_trace_event("huida: Chop %s", on ? "invencible durante la mision" : "vuelve a ser normal");
}

/* Chop tiene que estar: si murió o nunca se recogió, aparece al lado de Franklin. */
static bool ensure_chop(uint32_t player)
{
    if (chop_alive()) return true;
    escape.chop = 0;
    escape.chop_guarded = false;
    if (!escape.chop_model) {
        (void)CALL(LSZ_REQUEST_MODEL, CHOP_MODEL);
        escape.chop_model = true;
    }
    if (!CALL(LSZ_MODEL_LOADED, CHOP_MODEL)) return false;
    const LszVector at = VECTOR(LSZ_WAYPOINT_OFFSET, player, lsz_float(1.5f), lsz_float(-2.0f), 0);
    escape.chop = CALL(STORY_PED, 28, CHOP_MODEL, at.x, at.y, at.z, 0, 0, 0);
    (void)CALL(LSZ_RELEASE_MODEL, CHOP_MODEL);
    escape.chop_model = false;
    if (!escape.chop) return false;
    chop_join_group();
    lsz_trace_event("huida: Chop no estaba; aparece junto a Franklin (%08X)", (unsigned)escape.chop);
    return true;
}

/* Grados enteros sumados a un rumbo, sin coma flotante. */
static uint32_t heading_plus(uint32_t heading, int degrees)
{
    int value = (meters(heading) + degrees) % 360;
    if (value < 0) value += 360;
    return sixteenths_bits(value * 16);
}

static void put_chop_beside_car(void)
{
    if (!chop_alive() || !alive(escape.truck)) return;
    const LszVector at = VECTOR(LSZ_WAYPOINT_OFFSET, escape.truck, lsz_float(2.5f), lsz_float(-1.5f), 0);
    (void)CALL(ENTITY_COORDS_SET, escape.chop, at.x, at.y, at.z, 0, 0, 0, 0);
}

/* El Buffalo de Franklin: el último coche que usó si es su Buffalo; si no, uno nuevo en la carretera. */
static bool find_buffalo(uint32_t time, uint32_t player)
{
    const uint32_t last = CALL0(LAST_VEHICLE);
    if (alive(last) && (uint32_t)CALL(LSZ_PED_MODEL, last) == BUFFALO_MODEL) {
        escape.truck = last;
        escape.own_buffalo = true;
        lsz_trace_event("huida: el Buffalo de Franklin sigue ahi (%08X)", (unsigned)last);
        return true;
    }
    if (!escape.buffalo_requested) {
        (void)CALL(LSZ_REQUEST_MODEL, BUFFALO_MODEL);
        escape.buffalo_requested = true;
        escape.stage_since = time;
    }
    if (!CALL(LSZ_MODEL_LOADED, BUFFALO_MODEL)) {
        if (time - escape.stage_since > 30000u) {
            lsz_trace_event("huida: el modelo del Buffalo no cargo en 30 s; se reintenta");
            (void)CALL(LSZ_RELEASE_MODEL, BUFFALO_MODEL);
            escape.buffalo_requested = false;
        }
        return false;
    }
    const LszVector ahead = VECTOR(LSZ_WAYPOINT_OFFSET, player, 0, lsz_float(14.0f), 0);
    LszVector node = ahead;
    uint32_t heading = 0;
    (void)CALL(ROAD_NODE, ahead.x, ahead.y, ahead.z, ESCAPE_PTR(&node), ESCAPE_PTR(&heading), 1, lsz_float(3.0f), 0);
    escape.truck = CALL(CREATE_CAR, BUFFALO_MODEL, node.x, node.y, node.z, heading, 0, 0);
    (void)CALL(LSZ_RELEASE_MODEL, BUFFALO_MODEL);
    escape.buffalo_requested = false;
    if (!escape.truck) return false;
    (void)CALL(PLACE_CAR, escape.truck);
    lsz_fuel_set(escape.truck, 90);
    escape.own_buffalo = false;
    lsz_trace_event("huida: Buffalo nuevo %08X en %d, %d, %d", (unsigned)escape.truck, meters(node.x), meters(node.y),
                    meters(node.z));
    return true;
}

static void drop_buffalo(void)
{
    if (escape.own_buffalo) escape.truck = 0;  // el coche del jugador no se suelta
    else release_entity(&escape.truck);
    escape.own_buffalo = false;
}

static void drop_blockade(void)
{
    release_entity(&escape.blockade_a);
    release_entity(&escape.blockade_b);
    if (escape.blockade_requested) {
        (void)CALL(LSZ_RELEASE_MODEL, MULE_MODEL);
        (void)CALL(LSZ_RELEASE_MODEL, BENSON_MODEL);
        escape.blockade_requested = false;
    }
}

static bool prepare_fr_points(void)
{
    if (escape.fr_points) return true;
    LszVector at;
    uint32_t heading;
    if (!snap_point(blockade_guess, &at, &heading, "barricada de Grapeseed")) return false;
    escape.blockade = at;
    escape.blockade_heading = heading;
    escape.fr_points = true;
    return true;
}

static void begin_fr_goto(uint32_t time)
{
    ++escape.attempts;
    escape.who = WHO_FRANKLIN;
    escape.chased = escape.fetch_chased = escape.smashed = 0;
    escape.out_of_truck = escape.fr_slow = escape.passed = escape.chop_running = false;
    escape.board_car = 0;
    chop_join_group();
    lsz_trace_event("huida: aviso de huida de Franklin (intento %u)", escape.attempts);
    escape_objective(escape.attempts == 1 ? "Sandy Shores esta perdido. Sube al Buffalo con Chop y sal hacia el norte."
                                          : "Hay otro Buffalo cerca. Subete con Chop.");
    set_stage(time, ESCAPE_FR_GOTO);
}

static void begin_fr_intro(uint32_t time)
{
    lsz_trace_event("huida: Franklin llega al Buffalo; cinematica de entrada y cancion");
    drop_blip();
    (void)CALL(REQUEST_ANIM, ESCAPE_PTR(BARK_DICT));
    lsz_travel_audio_song(LSZ_SONG_FRANKLIN_ESCAPE);
    lsz_travel_audio_set(true);
    escape.song_start = time;
    escape.shot = -1;
    set_stage(time, ESCAPE_FR_INTRO);
}

static void chop_into(uint32_t car)
{
    if (!chop_alive() || !car || CALL(PED_IN_CAR, escape.chop, car, 0)) return;
    (void)CALL(CLEAR_TASKS, escape.chop);
    (void)CALL(PUT_IN_CAR, escape.chop, car, 0);  // copiloto
}

static void begin_fr_drive(uint32_t time, uint32_t player)
{
    cine_stop();
    if (!CALL(PED_IN_CAR, player, escape.truck, 0)) {
        (void)CALL(CLEAR_TASKS, player);
        (void)CALL(PUT_IN_CAR, player, escape.truck, UINT32_MAX);
    }
    (void)CALL(CLEAR_TASKS, player);  // el jugador toma el volante
    chop_into(escape.truck);
    blip_route(escape.passed ? escape.paleto : escape.blockade);
    escape_objective("A fondo hacia el norte por Grapeseed. Si frenas, la horda alcanza el Buffalo.");
    escape.next_chase = time + 3000;
    escape.drive_since = time;
    escape.slow_since = 0;
    escape.slow_warned = false;
    lsz_trace_event("huida: Franklin al volante con Chop");
    set_stage(time, ESCAPE_FR_DRIVE);
}

/* Los zombis salen al camino por delante y se tiran contra el coche. */
static void zombies_ahead(uint32_t time, uint32_t anchor, uint32_t player)
{
    if (escape.chased >= AHEAD_MAX || !escape_due(time, escape.next_chase) || !anchor) return;
    escape.next_chase = time + AHEAD_EVERY_MS;
    static const float sides[] = {-4.0f, 5.0f, -7.0f, 2.0f, 8.0f, -1.0f};
    static const float fronts[] = {70.0f, 82.0f, 90.0f, 76.0f, 86.0f, 95.0f};
    const unsigned pick = escape.chased % 6u;
    if (lsz_phase_chaser(time, anchor, player, sides[pick], fronts[pick])) ++escape.chased;
}

static bool spawn_blockade(uint32_t time, uint32_t player)
{
    if (!escape.blockade_requested) {
        (void)CALL(LSZ_REQUEST_MODEL, MULE_MODEL);
        (void)CALL(LSZ_REQUEST_MODEL, BENSON_MODEL);
        escape.blockade_requested = true;
        escape.blockade_since = time;
    }
    if (!CALL(LSZ_MODEL_LOADED, MULE_MODEL) || !CALL(LSZ_MODEL_LOADED, BENSON_MODEL)) {
        if (time - escape.blockade_since > 30000u) {
            lsz_trace_event("huida: los camiones de la barricada no cargaron en 30 s; se reintenta");
            drop_blockade();
        }
        return false;
    }
    const LszVector c = escape.blockade;
    escape.blockade_a = CALL(CREATE_CAR, MULE_MODEL, c.x, c.y, c.z, escape.blockade_heading, 0, 0);
    if (!escape.blockade_a) return false;
    // Uno a cada lado, cruzados, con un hueco de unos 4 m en medio.
    const LszVector left = VECTOR(LSZ_WAYPOINT_OFFSET, escape.blockade_a, lsz_float(-5.5f), 0, 0);
    const LszVector right = VECTOR(LSZ_WAYPOINT_OFFSET, escape.blockade_a, lsz_float(5.5f), lsz_float(1.5f), 0);
    (void)CALL(ENTITY_COORDS_SET, escape.blockade_a, left.x, left.y, left.z, 0, 0, 0, 0);
    (void)CALL(SET_HEADING, escape.blockade_a, heading_plus(escape.blockade_heading, 100));
    escape.blockade_b = CALL(CREATE_CAR, BENSON_MODEL, right.x, right.y, right.z,
                             heading_plus(escape.blockade_heading, 75), 0, 0);
    (void)CALL(LSZ_RELEASE_MODEL, MULE_MODEL);
    (void)CALL(LSZ_RELEASE_MODEL, BENSON_MODEL);
    escape.blockade_requested = false;
    const uint32_t trucks[2] = {escape.blockade_a, escape.blockade_b};
    for (unsigned i = 0; i < 2; ++i) {
        if (!trucks[i]) continue;
        (void)CALL(PLACE_CAR, trucks[i]);
        (void)CALL(EXPLODE_VEHICLE, trucks[i], 1, 0);
        (void)CALL(ENTITY_FIRE, trucks[i]);
    }
    static const float sides[] = {-3.0f, 4.0f, 9.0f};
    static const float backs[] = {6.0f, 9.0f, 3.0f};
    for (unsigned i = 0; i < 3; ++i) {
        if (lsz_phase_chaser(time, escape.blockade_a, player, sides[i], backs[i])) ++escape.chased;
    }
    lsz_trace_event("huida: barricada en llamas en Grapeseed (%08X, %08X)", (unsigned)escape.blockade_a,
                    (unsigned)escape.blockade_b);
    return true;
}

static void end_blockade(uint32_t time)
{
    cine_slow(false);
    escape.fr_slow = false;
    escape.passed = true;
    escape.passed_at = time;
    drop_blockade();
    blip_route(escape.paleto);
    escape_objective("Sigue hacia Paleto Bay. No sueltes el acelerador.");
    lsz_trace_event("huida: barricada pasada (cancion en %u s)", (unsigned)((time - escape.song_start) / 1000));
}

/* La barricada: al entrar en su caja, cámara lenta (la habilidad de Franklin); el jugador sigue conduciendo. */
static void blockade(uint32_t time, uint32_t player)
{
    if (escape.passed) return;
    if (!escape.blockade_a) {
        if (near_point(player, escape.blockade, (float)BLOCKADE_SPAWN_RANGE)) (void)spawn_blockade(time, player);
        return;
    }
    const bool inside = near_point(escape.truck, escape.blockade, (float)BLOCKADE_SLOW_RANGE);
    if (!escape.fr_slow) {
        if (!inside) return;
        escape.fr_slow = true;
        escape.slow_at = time;
        cine_slow(true);
        lsz_trace_event("huida: camara lenta en la barricada");
    }
    cine_bars();
    escape.prompting = true;
    escape_help("Habilidad de Franklin: el tiempo se frena. Pasa por el hueco!");
    if (!inside || time - escape.slow_at >= BLOCKADE_SLOW_MS) end_blockade(time);
}

static void begin_chop_out(uint32_t time, uint32_t player)
{
    if (!ensure_chop(player)) return;
    chop_into(escape.truck);
    lsz_trace_event("huida: Chop ve un zombi y salta del Buffalo (cancion en %u s)",
                    (unsigned)((time - escape.song_start) / 1000));
    escape.chop_running = false;
    escape.shot = -1;
    set_stage(time, ESCAPE_FR_CHOP_OUT);
}

static void fr_drive(uint32_t time, uint32_t player)
{
    if (!alive(escape.truck)) {
        fail(time, "el Buffalo quedo destruido");
        return;
    }
    if ((int32_t)CALL(ENTITY_HEALTH, escape.truck) < CAR_FRAGILE) {
        fail(time, "el Buffalo no aguanto mas");
        return;
    }
    if (!CALL(PED_IN_CAR, player, escape.truck, 0)) {
        if (escape.fr_slow) end_blockade(time);
        if (!escape.out_of_truck) {
            escape.out_of_truck = true;
            blip_entity(escape.truck, 2);
            escape_objective("Vuelve al Buffalo. Chop te espera.");
        }
        return;
    }
    if (escape.out_of_truck) {
        escape.out_of_truck = false;
        chop_into(escape.truck);
        blip_route(escape.passed ? escape.paleto : escape.blockade);
    }
    zombies_ahead(time, escape.truck, player);
    blockade(time, player);
    slow_penalty(time, escape.fr_slow, escape.truck, "No frenes! La horda alcanza el Buffalo.");
    const uint32_t song = time - escape.song_start;
    if (!escape.passed && song >= CHOP_JUMP_SONG_MS + BLOCKADE_GIVE_UP_MS) {
        lsz_trace_event("huida: no paso por la barricada; Chop salta igual");
        escape.passed = true;
        escape.passed_at = time - CHOP_AFTER_BLOCKADE_MS;
        drop_blockade();
        blip_route(escape.paleto);
    }
    if (escape.passed && time - escape.passed_at >= CHOP_AFTER_BLOCKADE_MS && song >= CHOP_JUMP_SONG_MS)
        begin_chop_out(time, player);
}

/* Chop sale del coche y corre atrás, hacia los zombis. */
static void chop_run(uint32_t time, uint32_t player)
{
    if (escape.chop_running || !chop_alive() || !alive(escape.truck)) return;
    escape.chop_running = true;
    if (CALL(PED_IN_CAR, escape.chop, escape.truck, 0)) put_chop_beside_car();
    const LszVector target = VECTOR(LSZ_WAYPOINT_OFFSET, escape.truck, 0, lsz_float(-45.0f), 0);
    (void)CALL(WALK_TO, escape.chop, target.x, target.y, target.z, lsz_float(3.0f), 20000, lsz_float(0.0f),
               lsz_float(0.5f));
    (void)CALL(KEEP_TASK, escape.chop, 1);
    static const float sides[] = {-6.0f, 5.0f, 1.0f};
    static const float backs[] = {-50.0f, -56.0f, -44.0f};
    for (unsigned i = 0; i < 3; ++i) {
        if (lsz_phase_chaser(time, escape.truck, player, sides[i], backs[i])) ++escape.chased;
    }
}

static void franklin_action(uint8_t action, uint32_t player)
{
    switch (action) {
    case DO_FR_PREP: {
        const uint32_t car = CALL(CAR_OF_PED, player, 0);
        if (car) (void)CALL(LEAVE_CAR, player, car, 0);
        if (!chop_alive()) break;
        const uint32_t chop_car = CALL(CAR_OF_PED, escape.chop, 0);
        if (chop_car) (void)CALL(LEAVE_CAR, escape.chop, chop_car, 0);
        else if (!near_entity(escape.chop, escape.truck, 25.0f)) put_chop_beside_car();
        break;
    }
    case DO_BARK:
        if (!chop_alive()) break;
        if (CALL(LSZ_PED_IN_VEHICLE, escape.chop, 1)) put_chop_beside_car();
        (void)CALL(CLEAR_TASKS, escape.chop);
        (void)CALL(PLAY_ANIM, escape.chop, ESCAPE_PTR(BARK_DICT), ESCAPE_PTR("idle_a"), lsz_float(8.0f),
                   lsz_float(-8.0f), UINT32_MAX, 1, 0, 0, 0, 0);
        lsz_trace_event("huida: Chop le ladra al horizonte");
        break;
    case DO_FR_GO:
        if (chop_alive()) (void)CALL(CLEAR_TASKS, escape.chop);
        escape_objective("Franklin: Chop, vamonos. Ya!");
        break;
    case DO_FR_BOARD:
        (void)CALL(ENTER_CAR, player, escape.truck, 4000, UINT32_MAX, lsz_float(2.0f), 1, 0);
        if (chop_alive()) (void)CALL(ENTER_CAR, escape.chop, escape.truck, 4000, 0, lsz_float(2.0f), 1, 0);
        break;
    case DO_FR_START:
        if (!CALL(PED_IN_CAR, player, escape.truck, 0)) {
            (void)CALL(CLEAR_TASKS, player);
            (void)CALL(PUT_IN_CAR, player, escape.truck, UINT32_MAX);
        }
        chop_into(escape.truck);
        (void)CALL(DRIVE_TO, player, escape.truck, escape.blockade.x, escape.blockade.y, escape.blockade.z,
                   lsz_float(20.0f), DRIVE_STYLE, lsz_float(5.0f));
        break;
    case DO_BRAKE:
        (void)CALL(HALT_CAR, escape.truck, lsz_float(6.0f), 2, 0);
        break;
    case DO_CHOP_JUMP:
        if (!chop_alive()) break;
        (void)CALL(LEAVE_GROUP, escape.chop);
        (void)CALL(LEAVE_CAR, escape.chop, escape.truck, 0);
        break;
    case DO_CHOP_RUN:
        chop_run(escape.shot_since, player);
        break;
    case DO_CHOP_RETURN:
        if (!chop_alive()) break;
        (void)CALL(KEEP_TASK, escape.chop, 0);
        (void)CALL(CLEAR_TASKS, escape.chop);
        if (escape.board_car) {
            (void)CALL(ENTER_CAR, escape.chop, escape.board_car, 4000, 0, lsz_float(2.0f), 1, 0);
        } else {
            const LszVector at = VECTOR(LSZ_WAYPOINT_OFFSET, player, lsz_float(1.0f), lsz_float(-1.0f), 0);
            (void)CALL(WALK_TO, escape.chop, at.x, at.y, at.z, lsz_float(3.0f), 4000, lsz_float(0.0f), lsz_float(0.5f));
        }
        break;
    case DO_FR_LINE:
        chop_into(escape.board_car);
        chop_join_group();
        escape_objective("Franklin: Tu me vas a matar, perro.");
        lsz_trace_event("huida: Franklin: Tu me vas a matar, perro");
        break;
    default:
        break;
    }
}

static void begin_fetch(uint32_t time, uint32_t player)
{
    cine_stop();
    chop_run(time, player);
    (void)CALL(CLEAR_TASKS, player);
    if (chop_alive()) blip_entity(escape.chop, 2);
    escape_objective("Chop salto tras un zombi. Vuelve por Chop!");
    escape.next_chase = time + 2000;
    escape.fetch_chased = 0;
    lsz_trace_event("huida: vuelve por Chop");
    set_stage(time, ESCAPE_FR_FETCH);
}

static void begin_chop_back(uint32_t time, uint32_t player)
{
    escape.board_car = CALL(CAR_OF_PED, player, 0);
    if (!escape.board_car && alive(escape.truck) && near_entity(player, escape.truck, 25.0f)) escape.board_car = escape.truck;
    drop_blip();
    lsz_trace_event("huida: Franklin llega a Chop (coche %08X); cinematica", (unsigned)escape.board_car);
    escape.shot = -1;
    set_stage(time, ESCAPE_FR_CHOP_BACK);
}

static void fetch(uint32_t time, uint32_t player)
{
    if (!ensure_chop(player)) return;
    chop_guard(true);
    if (near_entity(player, escape.chop, (float)CHOP_REACH)) {
        begin_chop_back(time, player);
        return;
    }
    if (escape.fetch_chased >= FETCH_MAX || !escape_due(time, escape.next_chase)) return;
    escape.next_chase = time + FETCH_EVERY_MS;
    static const float sides[] = {-9.0f, 10.0f, -6.0f, 7.0f};
    static const float backs[] = {-12.0f, 8.0f, 14.0f, -10.0f};
    const unsigned pick = escape.fetch_chased % 4u;
    if (lsz_phase_chaser(time, escape.chop, player, sides[pick], backs[pick])) ++escape.fetch_chased;
}

static void begin_flee(uint32_t time, uint32_t player);

static void finish_chop_back(uint32_t time, uint32_t player)
{
    chop_into(escape.board_car);
    chop_join_group();
    begin_flee(time, player);
}

static void franklin_frame(uint32_t time, uint32_t player, uint16_t buttons, bool franklin)
{
    switch (escape.stage) {
    case ESCAPE_FR_GOTO:
        if (!franklin || !ensure_chop(player)) return;
        chop_guard(true);
        if (escape.truck && !alive(escape.truck)) {
            drop_blip();
            escape.truck = 0;
            escape.own_buffalo = false;
        }
        if (!escape.truck) {
            if (find_buffalo(time, player)) blip_entity(escape.truck, 2);
            return;
        }
        if (near_entity(player, escape.truck, (float)INTRO_RANGE)) begin_fr_intro(time);
        return;
    case ESCAPE_FR_INTRO:
        cine_frame();
        if (!alive(escape.truck)) {
            fail(time, "el Buffalo se destruyo en la cinematica");
            return;
        }
        if ((buttons & BUTTON_B) && escape.shot >= 0) {
            lsz_trace_event("huida: cinematica de Franklin saltada en la toma %d", escape.shot);
            begin_fr_drive(time, player);
            return;
        }
        if (cine_run(time, fr_intro_shots, (int)(sizeof fr_intro_shots / sizeof *fr_intro_shots), player) ||
            time - escape.stage_since > 28000u) begin_fr_drive(time, player);
        return;
    case ESCAPE_FR_DRIVE:
        fr_drive(time, player);
        return;
    case ESCAPE_FR_CHOP_OUT:
        cine_frame();
        if (!alive(escape.truck) ||
            cine_run(time, chop_out_shots, (int)(sizeof chop_out_shots / sizeof *chop_out_shots), player) ||
            time - escape.stage_since > 9000u) begin_fetch(time, player);
        return;
    case ESCAPE_FR_FETCH:
        fetch(time, player);
        return;
    case ESCAPE_FR_CHOP_BACK:
        cine_frame();
        if (cine_run(time, chop_back_shots, (int)(sizeof chop_back_shots / sizeof *chop_back_shots), player) ||
            time - escape.stage_since > 9000u) finish_chop_back(time, player);
        return;
    default:
        return;
    }
}

static void begin_depart(uint32_t time, uint32_t player)
{
    cine_slow(false);
    escape.shot = -1;
    (void)CALL(DRIVE_TO, player, escape.truck, escape.paleto.x, escape.paleto.y, escape.paleto.z,
               lsz_float(22.0f), DRIVE_STYLE, lsz_float(5.0f));
    lsz_trace_event("huida: cinematica de la partida");
    set_stage(time, ESCAPE_DEPART);
}

static void begin_flee(uint32_t time, uint32_t player)
{
    cine_stop();
    (void)CALL(CLEAR_TASKS, player);
    release_entity(&escape.trailer);
    blip_route(escape.paleto);
    escape_objective("AVISO DE EMERGENCIA: Los Santos y Blaine estan perdidos. Evacuacion: Paleto Bay.");
    lsz_trace_event("huida: camino a Paleto Bay");
    set_stage(time, ESCAPE_FLEE);
}

static void escape_step(uint32_t time, uint32_t player, uint16_t buttons, int stick_x, int stick_y, bool trigger)
{
    escape.prompting = false;
    if (!player) return;
    if (CALL(LSZ_DEAD, player, 0)) {
        if (escape.rendering || escape.slow_motion) {
            lsz_trace_event("huida: el jugador murio en una cinematica; se devuelve la camara");
            cine_stop();
        }
        if (escape.fr_slow) end_blockade(time);
        return;
    }
    if (!escape.outbreak_since) escape.outbreak_since = time ? time : 1;
    const uint32_t model = (uint32_t)CALL(LSZ_PED_MODEL, player);
    const bool trevor = model == TREVOR_MODEL, franklin = model == FRANKLIN_MODEL;
    if (escape.interrupted) {
        // Al volver de una pausa no se repite la cinemática que se cortó: se salta al juego.
        escape.interrupted = false;
        if (escape.fr_slow) end_blockade(time);
        if (escape.stage == ESCAPE_FR_INTRO && alive(escape.truck)) {
            begin_fr_drive(time, player);
            return;
        }
        if (escape.stage == ESCAPE_FR_CHOP_OUT) {
            begin_fetch(time, player);
            return;
        }
        if (escape.stage == ESCAPE_FR_CHOP_BACK) {
            finish_chop_back(time, player);
            return;
        }
        if (escape.stage == ESCAPE_INTRO && alive(escape.truck) && alive(escape.trailer)) {
            begin_drive(time, player);
            return;
        }
        if (escape.stage == ESCAPE_AIM || escape.stage == ESCAPE_SHOT || escape.stage == ESCAPE_DEPART) {
            start_blast(time);
            while (escape.blasts < BLAST_COUNT && escape.trailer) blast_step(escape.next_blast);
            begin_flee(time, player);
            return;
        }
    }
    if (escape.stage >= ESCAPE_FR_GOTO) {
        franklin_frame(time, player, buttons, franklin);
        return;
    }
    switch (escape.stage) {
    case ESCAPE_IDLE:
    case ESCAPE_DONE:
        // Cada personaje tiene su huida; al terminar una, la del otro puede empezar si se cambia de personaje.
        if (time - escape.outbreak_since < ESCAPE_DELAY_MS) return;
        if (trevor && !escape.done_trevor) {
            if (prepare_points()) begin_goto(time);
        } else if (franklin && !escape.done_franklin) {
            if (prepare_points() && prepare_fr_points()) begin_fr_goto(time);
        }
        return;
    case ESCAPE_GOTO:
        if (!trevor) return;
        if (!escape.truck) {
            if (near_point(player, escape.truck_point, (float)SPAWN_RANGE)) (void)spawn_truck(time);
            return;
        }
        if (!alive(escape.truck) || !alive(escape.trailer)) {
            fail(time, "el camion o el remolque se destruyeron antes de llegar");
            return;
        }
        if (near_entity(player, escape.truck, (float)INTRO_RANGE)) begin_intro(time);
        return;
    case ESCAPE_INTRO:
        cine_frame();
        if (!alive(escape.truck) || !alive(escape.trailer)) {
            fail(time, "el camion o el remolque se destruyeron en la cinematica");
            return;
        }
        if ((buttons & BUTTON_B) && escape.shot >= 0) {
            lsz_trace_event("huida: cinematica de entrada saltada en la toma %d", escape.shot);
            begin_drive(time, player);
            return;
        }
        if (cine_run(time, intro_shots, (int)(sizeof intro_shots / sizeof *intro_shots), player) ||
            time - escape.stage_since > 30000u) begin_drive(time, player);
        return;
    case ESCAPE_DRIVE:
        drive(time, player, buttons);
        return;
    case ESCAPE_AIM:
        if (!alive(escape.trailer) && !escape.fired) {
            start_blast(time);
            escape.shot = -1;
            set_stage(time, ESCAPE_SHOT);
            return;
        }
        aim(time, player, stick_x, stick_y, trigger);
        return;
    case ESCAPE_SHOT:
        cine_frame();
        blast_step(time);
        if (cine_run(time, blast_shots, (int)(sizeof blast_shots / sizeof *blast_shots), player) ||
            time - escape.stage_since > 8000u) {
            while (escape.blasts < BLAST_COUNT) blast_step(escape.next_blast);
            begin_depart(time, player);
        }
        return;
    case ESCAPE_DEPART:
        cine_frame();
        if (!alive(escape.truck) || cine_run(time, depart_shots, (int)(sizeof depart_shots / sizeof *depart_shots), player) ||
            time - escape.stage_since > 12000u) begin_flee(time, player);
        return;
    case ESCAPE_FLEE:
        if (escape.who == WHO_FRANKLIN) {
            const uint32_t car = CALL(CAR_OF_PED, player, 0);
            zombies_ahead(time, car ? car : player, player);  // hasta Paleto le siguen saliendo
        }
        if (near_point(player, escape.paleto, 45.0f)) {
            drop_blip();
            lsz_travel_audio_set(false);
            if (escape.who == WHO_FRANKLIN) {
                drop_buffalo();
                chop_guard(false);
                escape.done_franklin = true;
                escape_objective("Escapaste de Sandy Shores con Chop. Bienvenido a Paleto Bay.");
                lsz_trace_event("huida: Franklin y Chop llegaron a Paleto Bay; huida completada");
            } else {
                release_entity(&escape.truck);
                escape.done_trevor = true;
                escape_objective("Escapaste de Sandy Shores. Bienvenido a Paleto Bay.");
                lsz_trace_event("huida: Trevor llego a Paleto Bay; huida completada");
            }
            escape.who = WHO_NONE;
            escape.attempts = 0;
            set_stage(time, ESCAPE_DONE);
        }
        return;
    case ESCAPE_FAILED:
        blast_step(time);
        if (escape.blasts >= BLAST_COUNT && time - escape.stage_since >= ESCAPE_RETRY_MS) {
            release_entity(&escape.trailer);
            if (escape.who == WHO_FRANKLIN) {
                drop_buffalo();
                drop_blockade();
                if (franklin) begin_fr_goto(time);
            } else {
                release_entity(&escape.truck);
                if (trevor) begin_goto(time);
            }
        }
        return;
    default:
        return;
    }
}

/* [chop] es el Chop de la ruta (sandy_route.h): si la misión crea uno nuevo, se devuelve ahí. */
static void escape_frame(uint32_t time, uint32_t player, uint32_t *chop, uint16_t buttons, int stick_x, int stick_y,
                         bool trigger)
{
    if (chop) escape.chop = *chop;
    escape_step(time, player, buttons, stick_x, stick_y, trigger);
    if (chop) *chop = escape.chop;
}

bool lsz_escape_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
    return exact_code(ATTACH_TO_TRAILER, 0x2f6f2306) && exact_code(DETACH_TRAILER, 0xcb7d1c47) &&
           exact_code(TRAILER_ATTACHED, 0x0d95cb0b) && exact_code(ADD_EXPLOSION, 0x6fe63c33) &&
           exact_code(EXPLODE_VEHICLE, 0x1c9f88fa) && exact_code(ENTITY_HEALTH, 0x77717403) &&
           exact_code(SET_HEALTH, 0x42c9c1d0) && exact_code(ENTITY_SPEED, 0x1a9537c6) &&
           exact_code(ENTITY_VELOCITY, 0xad568bd2) && exact_code(SET_VELOCITY, 0x088f2086) &&
           exact_code(SCRIPT_FIRE, 0x2d468e04) && exact_code(BLIP_FOR_ENTITY, 0x3290524a) &&
           exact_code(BLIP_FOR_COORD, 0x232d5336) && exact_code(BLIP_ROUTE, 0xb47e0708) &&
           exact_code(BLIP_COLOUR, 0x4065a1da) && exact_code(BLIP_REMOVE, 0x67246451) &&
           exact_code(CREATE_CAR, 0x0f3d3bd5) && exact_code(PLACE_CAR, 0x3deec2d7) &&
           exact_code(RELEASE_CAR, 0xf528a907) && exact_code(ROAD_NODE, 0xef9114b6) &&
           exact_code(PED_IN_CAR, 0xf663ad25) && exact_code(CAR_OF_PED, 0x3ca9b3c1) &&
           exact_code(PUT_IN_CAR, 0x028afab0) && exact_code(LEAVE_CAR, 0x657dde26) &&
           exact_code(WALK_TO, 0x373ce846) && exact_code(FACE, 0xdcb7d39f) &&
           exact_code(CLEAR_TASKS, 0x6b24257f) && exact_code(DRIVE_TO, 0x637e7b9a) &&
           exact_code(AIM_AT, 0x65143549) && exact_code(GIVE_GUN, 0x72a4f795) &&
           exact_code(NO_CONTROL, 0x9c06c745) && exact_code(CAM_LOOK_COORD, 0x6feb2d03) &&
           exact_code(CAM_INTERP, 0x33c706e8) && exact_code(DRAW_BOX, 0xba7f525c) &&
           exact_code(TIME_SCALE, 0xeb9bc249) && exact_code(HIDE_HUD, 0xafe526c6) &&
           exact_code(LAST_VEHICLE, 0x5bb616cb) && exact_code(INVINCIBLE, 0xcb7cef18) &&
           exact_code(ENTITY_COORDS_SET, 0xa33a2dea) && exact_code(SET_HEADING, 0xeb141917) &&
           exact_code(ENTER_CAR, 0x89019400) && exact_code(LEAVE_GROUP, 0x17e309fd) &&
           exact_code(JOIN_GROUP, 0x8abe1935) && exact_code(PLAYER_GROUP, 0x23a4076e) &&
           exact_code(PLAYER_INDEX, 0x5d0cb5a3) && exact_code(REQUEST_ANIM, 0x0eb91ee4) &&
           exact_code(PLAY_ANIM, 0x98070f66) && exact_code(SMASH_WINDOW, 0x2a7c1194) &&
           exact_code(KEEP_TASK, 0x2fd1c98a) && exact_code(HALT_CAR, 0x570398dd) &&
           exact_code(ENTITY_FIRE, 0xd27e7209);
}

void lsz_escape_reset(void)
{
    cine_stop();
    drop_blip();
    release_entity(&escape.trailer);
    if (escape.who == WHO_FRANKLIN) drop_buffalo();
    else release_entity(&escape.truck);
    drop_blockade();
    if (escape.buffalo_requested) (void)CALL(LSZ_RELEASE_MODEL, BUFFALO_MODEL);
    if (escape.chop_model) (void)CALL(LSZ_RELEASE_MODEL, CHOP_MODEL);
    escape.buffalo_requested = escape.chop_model = false;
    chop_guard(false);
    escape.chop = escape.board_car = 0;
    escape.who = WHO_NONE;
    escape.done_trevor = escape.done_franklin = escape.fr_points = escape.own_buffalo = false;
    escape.fr_slow = escape.passed = escape.chop_running = false;
    escape.chop_guarded = false;
    release_models();
    escape.stage = ESCAPE_IDLE;
    escape.outbreak_since = escape.stage_since = escape.released_at = 0;
    escape.hold_since = escape.next_chase = escape.next_blast = 0;
    escape.chased = escape.blasts = escape.attempts = 0;
    escape.points_ready = escape.warned_detach = escape.out_of_truck = false;
    escape.prompting = escape.fired = escape.interrupted = false;
    escape.own_car = 0;
}

/* Pausa (menú, cinemática del juego, carga): nunca se queda la cámara de la misión ni la cámara lenta. */
void lsz_escape_pause(void)
{
    escape.prompting = false;
    escape.hold_since = 0;
    if (escape.rendering || escape.slow_motion) {
        lsz_trace_event("huida: pausa durante una cinematica; se devuelve la camara");
        cine_stop();
    }
    escape.interrupted = true;
}

bool lsz_escape_prompting(void) { return escape.prompting; }

#ifndef LSZ_ESCAPE_TEST
void lsz_escape_update(uint32_t time, uint32_t player, uint32_t *chop)
{
    INPUT_STATE input;
    const bool controller = XamInputGetState(0, 0, &input) == 0;
    escape_frame(time, player, chop, controller ? input.gamepad.buttons : 0,
                 controller ? input.gamepad.thumb_rx : 0, controller ? input.gamepad.thumb_ry : 0,
                 controller && input.gamepad.right_trigger > 128);
}
#endif
