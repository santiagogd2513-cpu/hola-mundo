/*
 * Los Santos Zombi V2.46: «Huida de Sandy Shores», la de Trevor.
 *
 * Tras unos minutos de brote en Sandy, Trevor recibe el aviso de que Sandy está perdido y aparece un camión cisterna
 * (Phantom con remolque «tanker») en la carretera cerca de él. Con el remolque enganchado va por la Route 68 hacia el
 * oeste mientras la horda sale detrás del camión. El remolque es frágil: si recibe demasiado daño explota (y la misión
 * se reintenta con otro camión). En el cañón al oeste de Harmony se suelta con D-pad izquierda mantenido: el remolque
 * sigue rodando con la velocidad que llevaba (se le copia la del camión al soltarlo) y se queda atrás con la horda
 * encima. Al dispararle, o a los 15 s, explota en cadena. Después, rumbo a Paleto Bay.
 *
 * Sin coma flotante en tiempo de ejecución: las distancias se comprueban con cajas (IS_ENTITY_AT_COORD) y los
 * vectores se pasan tal cual, en bits.
 */
#include <stddef.h>
#include "phase_one.h"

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
#define ENTITY_VELOCITY UINT32_C(0x82D778E0)          // GET_ENTITY_VELOCITY               0xad568bd2
#define SET_VELOCITY UINT32_C(0x82D78630)             // SET_ENTITY_VELOCITY               0x088f2086
#define DAMAGED_BY_PED UINT32_C(0x82D77080)           // HAS_ENTITY_BEEN_DAMAGED_BY_ANY_PED 0x6f8f7c7f
#define CLEAR_DAMAGE UINT32_C(0x82D780A0)             // CLEAR_ENTITY_LAST_DAMAGE_ENTITY   0xa6b3d874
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
#define TEXT_BEGIN UINT32_C(0x82D60B88)               // _SET_TEXT_ENTRY_2 (objetivo abajo)
#define TEXT_ADD UINT32_C(0x82D60E40)
#define TEXT_END UINT32_C(0x82D60B98)
#define HELP_START UINT32_C(0x82D60CD0)
#define HELP_FINISH UINT32_C(0x82D60CE0)

#define TREVOR_MODEL UINT32_C(0x9B810FA2)
#define PHANTOM_MODEL UINT32_C(0x809AA4CB)
#define TANKER_MODEL UINT32_C(0xD46F4737)

enum {
    ESCAPE_DELAY_MS = 300000,     // 5 min de brote antes del aviso
    ESCAPE_RETRY_MS = 20000,      // tras un fallo, otro camión a los 20 s
    TRAILER_FRAGILE = 450,        // salud del remolque por debajo de la cual explota (empieza en 1000)
    IGNITE_DROP = 25,             // daño tras soltarlo que lo hace estallar (un disparo)
    IGNITE_TIMEOUT_MS = 15000,    // fuga: estalla solo a los 15 s de soltarlo
    RELEASE_HOLD_MS = 400,        // D-pad izquierda mantenido
    CHASE_EVERY_MS = 3500,
    CHASE_MAX = 36,
    BLAST_COUNT = 5,
    BLAST_EVERY_MS = 260,
    DPAD_LEFT = 0x0004,
};

typedef enum {
    ESCAPE_IDLE, ESCAPE_SPAWN, ESCAPE_BOARD, ESCAPE_DRIVE, ESCAPE_RELEASED, ESCAPE_BLAST, ESCAPE_FLEE,
    ESCAPE_FAILED, ESCAPE_DONE,
} EscapeStage;

/* Puntos aproximados: el más cercano de la red de carreteras se busca en el juego y se anota en el log. */
typedef struct { float x, y, z; } EscapePoint;
static const EscapePoint canyon_guess = {300.0f, 2650.0f, 50.0f};    // Route 68, en los cerros al oeste de Harmony
static const EscapePoint paleto_guess = {-210.0f, 6220.0f, 31.0f};   // Paleto Bay

static struct {
    EscapeStage stage;
    uint32_t outbreak_since, stage_since, released_at, hold_since, next_chase, next_blast;
    uint32_t truck, trailer, blip;
    LszVector canyon, paleto;
    uint32_t canyon_heading, paleto_heading;
    int32_t release_health;
    unsigned chased, blasts, attempts;
    bool models_requested, canyon_ready, paleto_ready, warned_detach, out_of_truck, prompting;
} escape;

static bool escape_due(uint32_t time, uint32_t deadline) { return (int32_t)(time - deadline) >= 0; }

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

/* Busca en la red de carreteras el nodo más cercano a un punto aproximado (una sola vez). */
static bool snap_point(EscapePoint guess, LszVector *out, uint32_t *heading)
{
    LszVector node = {0, 0, 0};
    uint32_t h = 0;
    if (!CALL(ROAD_NODE, lsz_float(guess.x), lsz_float(guess.y), lsz_float(guess.z), ESCAPE_PTR(&node),
              ESCAPE_PTR(&h), 1, lsz_float(3.0f), 0)) return false;
    *out = node;
    *heading = h;
    return true;
}

static void prepare_points(void)
{
    if (!escape.canyon_ready && snap_point(canyon_guess, &escape.canyon, &escape.canyon_heading)) {
        escape.canyon_ready = true;
        lsz_trace_event("huida: punto del canon en la carretera = %08X %08X %08X (bits)",
                        (unsigned)escape.canyon.x, (unsigned)escape.canyon.y, (unsigned)escape.canyon.z);
    }
    if (!escape.paleto_ready && snap_point(paleto_guess, &escape.paleto, &escape.paleto_heading)) {
        escape.paleto_ready = true;
        lsz_trace_event("huida: destino en Paleto Bay = %08X %08X %08X (bits)",
                        (unsigned)escape.paleto.x, (unsigned)escape.paleto.y, (unsigned)escape.paleto.z);
    }
}

/* Explosión en cadena a lo largo del remolque: delante, centro, detrás... */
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
    // tipo 9 (surtidor de gasolina) y 7 (auto), alternados; fuerza 1, se oye, visible, sacude la cámara.
    (void)CALL(ADD_EXPLOSION, at.x, at.y, at.z, (escape.blasts & 1u) ? 7 : 9, lsz_float(1.0f), 1, 0,
               lsz_float(escape.blasts == 0 ? 1.5f : 0.7f));
    if (escape.blasts == 1 || escape.blasts == 3) (void)CALL(SCRIPT_FIRE, at.x, at.y, at.z, 10, 1);
    ++escape.blasts;
    escape.next_blast = time + BLAST_EVERY_MS;
    lsz_trace_event("huida: explosion %u del remolque", escape.blasts);
}

static void fail(uint32_t time, const char *why)
{
    lsz_trace_event("huida: mision fallida (%s); otro camion en %u s", why, (unsigned)(ESCAPE_RETRY_MS / 1000));
    escape_objective("El remolque exploto. Sandy sigue perdido: busca otro camion.");
    drop_blip();
    escape.blasts = 0;
    escape.next_blast = time;
    set_stage(time, ESCAPE_FAILED);
}

static void begin_spawn(uint32_t time)
{
    ++escape.attempts;
    escape.chased = 0;
    escape.warned_detach = escape.out_of_truck = false;
    lsz_trace_event("huida: aviso de huida (intento %u)", escape.attempts);
    escape_objective(escape.attempts == 1 ? "Sandy Shores esta perdido. Consigue el camion cisterna."
                                          : "Hay otro camion cisterna cerca. Consiguelo.");
    set_stage(time, ESCAPE_SPAWN);
}

static void try_spawn(uint32_t time, uint32_t player)
{
    if (!escape.models_requested) {
        (void)CALL(LSZ_REQUEST_MODEL, PHANTOM_MODEL);
        (void)CALL(LSZ_REQUEST_MODEL, TANKER_MODEL);
        escape.models_requested = true;
    }
    if (time - escape.stage_since > 30000u) {
        lsz_trace_event("huida: los modelos del camion no cargaron en 30 s; se reintenta");
        release_models();
        escape.stage_since = time;
        return;
    }
    if (!CALL(LSZ_MODEL_LOADED, PHANTOM_MODEL) || !CALL(LSZ_MODEL_LOADED, TANKER_MODEL)) return;
    // En la carretera, unos 70 m delante del jugador.
    const LszVector ahead = VECTOR(LSZ_WAYPOINT_OFFSET, player, 0, lsz_float(70.0f), 0);
    LszVector node = {0, 0, 0};
    uint32_t heading = 0;
    if (!CALL(ROAD_NODE, ahead.x, ahead.y, ahead.z, ESCAPE_PTR(&node), ESCAPE_PTR(&heading), 1,
              lsz_float(3.0f), 0)) return;
    escape.truck = CALL(CREATE_CAR, PHANTOM_MODEL, node.x, node.y, node.z, heading, 0, 0);
    if (!escape.truck) return;
    (void)CALL(PLACE_CAR, escape.truck);
    const LszVector behind = VECTOR(LSZ_WAYPOINT_OFFSET, escape.truck, 0, lsz_float(-9.5f), lsz_float(0.5f));
    escape.trailer = CALL(CREATE_CAR, TANKER_MODEL, behind.x, behind.y, behind.z, heading, 0, 0);
    release_models();
    if (!escape.trailer) {
        lsz_trace_event("huida: no se pudo crear el remolque; se suelta el camion");
        release_entity(&escape.truck);
        return;
    }
    (void)CALL(PLACE_CAR, escape.trailer);
    (void)CALL(ATTACH_TO_TRAILER, escape.truck, escape.trailer, lsz_float(1.1f));
    lsz_fuel_set(escape.truck, 85);
    lsz_trace_event("huida: camion %08X y remolque %08X creados (enganchado = %u)", (unsigned)escape.truck,
                    (unsigned)escape.trailer, (unsigned)CALL(TRAILER_ATTACHED, escape.truck));
    blip_entity(escape.truck, 5);
    set_stage(time, ESCAPE_BOARD);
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

static bool hold_release(uint32_t time, uint16_t buttons)
{
    if (!(buttons & DPAD_LEFT)) {
        escape.hold_since = 0;
        return false;
    }
    if (!escape.hold_since) escape.hold_since = time;
    return time - escape.hold_since >= RELEASE_HOLD_MS;
}

static void release_trailer(uint32_t time)
{
    const LszVector speed = VECTOR(ENTITY_VELOCITY, escape.truck);
    (void)CALL(DETACH_TRAILER, escape.truck);
    // Newton: el remolque se va con la velocidad que llevaba el camión y frena él solo por rozamiento.
    (void)CALL(SET_VELOCITY, escape.trailer, speed.x, speed.y, speed.z);
    (void)CALL(CLEAR_DAMAGE, escape.trailer);
    escape.release_health = (int32_t)CALL(ENTITY_HEALTH, escape.trailer);
    escape.released_at = time;
    drop_blip();
    blip_entity(escape.trailer, 1);
    lsz_trace_event("huida: remolque suelto en el canon (salud %d, velocidad %08X %08X)",
                    (int)escape.release_health, (unsigned)speed.x, (unsigned)speed.y);
    escape_objective("Dispara al remolque cuando la horda lo alcance.");
    set_stage(time, ESCAPE_RELEASED);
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
    const bool inside = CALL(PED_IN_CAR, player, escape.truck, 0) != 0;
    if (!inside) {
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
        if (escape.canyon_ready) blip_route(escape.canyon);
    }
    if (!CALL(TRAILER_ATTACHED, escape.truck)) {
        if (near_entity(escape.truck, escape.trailer, 11.0f)) {
            (void)CALL(ATTACH_TO_TRAILER, escape.truck, escape.trailer, lsz_float(1.1f));
            lsz_trace_event("huida: remolque enganchado otra vez");
            escape.warned_detach = false;
            if (escape.canyon_ready) blip_route(escape.canyon);
        } else if (!escape.warned_detach) {
            escape.warned_detach = true;
            blip_entity(escape.trailer, 1);
            escape_objective("Se solto el remolque. Retrocede hasta engancharlo.");
            lsz_trace_event("huida: el remolque se solto antes del canon");
        }
        return;
    }
    chase(time, player);
    if (escape.canyon_ready && near_point(escape.truck, escape.canyon, 70.0f)) {
        escape.prompting = true;
        escape_help("Manten D-pad izquierda para soltar el remolque.");
        if (hold_release(time, buttons)) release_trailer(time);
    } else {
        escape.hold_since = 0;
    }
}

static void released(uint32_t time)
{
    if (!escape.trailer || !CALL(LSZ_EXISTS, escape.trailer)) {
        set_stage(time, ESCAPE_BLAST);
        return;
    }
    const int32_t health = (int32_t)CALL(ENTITY_HEALTH, escape.trailer);
    const bool shot = CALL(DAMAGED_BY_PED, escape.trailer) != 0 || health <= escape.release_health - IGNITE_DROP;
    const bool leak = time - escape.released_at >= IGNITE_TIMEOUT_MS;
    if (!shot && !leak) return;
    lsz_trace_event("huida: el remolque estalla (%s)", shot ? "disparo o golpe" : "fuga a los 15 s");
    drop_blip();
    escape.blasts = 0;
    escape.next_blast = time;
    set_stage(time, ESCAPE_BLAST);
}

static void escape_frame(uint32_t time, uint32_t player, uint16_t buttons)
{
    escape.prompting = false;
    if (!player || CALL(LSZ_DEAD, player, 0)) return;
    if (!escape.outbreak_since) escape.outbreak_since = time ? time : 1;
    const bool trevor = (uint32_t)CALL(LSZ_PED_MODEL, player) == TREVOR_MODEL;
    switch (escape.stage) {
    case ESCAPE_IDLE:
        if (!trevor || time - escape.outbreak_since < ESCAPE_DELAY_MS) return;
        prepare_points();
        if (escape.canyon_ready && escape.paleto_ready) begin_spawn(time);
        return;
    case ESCAPE_SPAWN:
        if (trevor) try_spawn(time, player);
        return;
    case ESCAPE_BOARD:
        if (!alive(escape.truck) || !alive(escape.trailer)) {
            fail(time, "el camion o el remolque se destruyeron antes de subir");
            return;
        }
        if (CALL(PED_IN_CAR, player, escape.truck, 0)) {
            lsz_trace_event("huida: Trevor sube al camion");
            blip_route(escape.canyon);
            escape_objective("Llevate el combustible por la Route 68 hacia el oeste. Cuidado con el remolque.");
            escape.next_chase = time + 6000;
            set_stage(time, ESCAPE_DRIVE);
        }
        return;
    case ESCAPE_DRIVE:
        drive(time, player, buttons);
        return;
    case ESCAPE_RELEASED:
        released(time);
        return;
    case ESCAPE_BLAST:
        blast_step(time);
        if (escape.blasts >= BLAST_COUNT) {
            release_entity(&escape.trailer);
            blip_route(escape.paleto);
            escape_objective("La horda arde. Sigue hasta Paleto Bay.");
            lsz_trace_event("huida: camino a Paleto Bay");
            set_stage(time, ESCAPE_FLEE);
        }
        return;
    case ESCAPE_FLEE:
        if (near_point(player, escape.paleto, 45.0f)) {
            drop_blip();
            release_entity(&escape.truck);
            escape_objective("Escapaste de Sandy Shores.");
            lsz_trace_event("huida: Trevor llego a Paleto Bay; huida completada");
            set_stage(time, ESCAPE_DONE);
        }
        return;
    case ESCAPE_FAILED:
        blast_step(time);
        if (escape.blasts >= BLAST_COUNT && time - escape.stage_since >= ESCAPE_RETRY_MS) {
            release_entity(&escape.trailer);
            release_entity(&escape.truck);
            if (trevor) begin_spawn(time);
        }
        return;
    case ESCAPE_DONE:
        return;
    }
}

bool lsz_escape_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
    return exact_code(ATTACH_TO_TRAILER, 0x2f6f2306) && exact_code(DETACH_TRAILER, 0xcb7d1c47) &&
           exact_code(TRAILER_ATTACHED, 0x0d95cb0b) && exact_code(ADD_EXPLOSION, 0x6fe63c33) &&
           exact_code(EXPLODE_VEHICLE, 0x1c9f88fa) && exact_code(ENTITY_HEALTH, 0x77717403) &&
           exact_code(ENTITY_VELOCITY, 0xad568bd2) && exact_code(SET_VELOCITY, 0x088f2086) &&
           exact_code(DAMAGED_BY_PED, 0x6f8f7c7f) && exact_code(CLEAR_DAMAGE, 0xa6b3d874) &&
           exact_code(SCRIPT_FIRE, 0x2d468e04) && exact_code(BLIP_FOR_ENTITY, 0x3290524a) &&
           exact_code(BLIP_FOR_COORD, 0x232d5336) && exact_code(BLIP_ROUTE, 0xb47e0708) &&
           exact_code(BLIP_COLOUR, 0x4065a1da) && exact_code(BLIP_REMOVE, 0x67246451) &&
           exact_code(CREATE_CAR, 0x0f3d3bd5) && exact_code(PLACE_CAR, 0x3deec2d7) &&
           exact_code(RELEASE_CAR, 0xf528a907) && exact_code(ROAD_NODE, 0xef9114b6) &&
           exact_code(PED_IN_CAR, 0xf663ad25);
}

void lsz_escape_reset(void)
{
    drop_blip();
    release_entity(&escape.trailer);
    release_entity(&escape.truck);
    release_models();
    escape.stage = ESCAPE_IDLE;
    escape.outbreak_since = escape.stage_since = escape.released_at = 0;
    escape.hold_since = escape.next_chase = escape.next_blast = 0;
    escape.chased = escape.blasts = escape.attempts = 0;
    escape.canyon_ready = escape.paleto_ready = escape.warned_detach = escape.out_of_truck = false;
    escape.prompting = false;
}

void lsz_escape_pause(void)
{
    escape.prompting = false;
    escape.hold_since = 0;
}

bool lsz_escape_prompting(void) { return escape.prompting; }

#ifndef LSZ_ESCAPE_TEST
void lsz_escape_update(uint32_t time, uint32_t player)
{
    INPUT_STATE input;
    const bool controller = XamInputGetState(0, 0, &input) == 0;
    escape_frame(time, player, controller ? input.gamepad.buttons : 0);
}
#endif
