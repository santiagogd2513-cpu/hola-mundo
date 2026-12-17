#include "phase_one.h"
#include "trace.h"
#include "zombie_clips.h"
#include "travel_audio.h"

#include <stddef.h>
#include "xsdk/plugin.h"

#define PED_IS_PLAYER UINT32_C(0x82DD1488)
#define ENTITY_IS_PED UINT32_C(0x82D77A10)
#define PED_IS_HUMAN UINT32_C(0x82DD1858)
#define PED_IS_ARMED UINT32_C(0x82DFC4D8)
#define TASK_COMBAT UINT32_C(0x82DE6A58)
#define KEEP_TASK UINT32_C(0x82DD3428)
#define BLOCK_PED_EVENTS UINT32_C(0x82DFEB50)
#define SET_FLEE_ATTRIBUTES UINT32_C(0x82DD5B30)
#define DISABLE_PLAYER_FIRE UINT32_C(0x82DB2988)
#define DISABLE_PLAYER_CONTROL UINT32_C(0x82DAD120)
#define PLAYER_MOVE_RATE UINT32_C(0x82DD6168)
#define PED_RAGDOLL_STATE UINT32_C(0x82DD41E0)
#define ENTITY_AT_ENTITY UINT32_C(0x82D77B20)
#define CREATE_PED UINT32_C(0x82DAE978)
#define PED_AS_NO_LONGER_NEEDED UINT32_C(0x82D782D8)
#define GIVE_WEAPON UINT32_C(0x82DFC6E0)
#define FLEE_PED UINT32_C(0x82DE6060)
#define PED_USING_SCENARIO UINT32_C(0x82E08CF8)
#define REQUEST_ANIM_SET UINT32_C(0x82DDD7D8)
#define ANIM_SET_LOADED UINT32_C(0x82DDD7E8)
#define PED_WALK_STYLE UINT32_C(0x82DD3790)
#define RESET_WALK_STYLE UINT32_C(0x82DD37A8)
#define REQUEST_ANIM_DICT UINT32_C(0x82DB6118)
#define ANIM_DICT_LOADED UINT32_C(0x82DB6128)
#define REMOVE_ANIM_DICT UINT32_C(0x82DB6168)
#define PLAY_PED_ANIM UINT32_C(0x82DE62B0)
#define SET_ALTERNATE_ANIM UINT32_C(0x82DD3920)
#define CLEAR_ALTERNATE_ANIM UINT32_C(0x82DD3950)
#define FACE_ENTITY UINT32_C(0x82DE64D8)
#define SET_CONSTRUCTION_SCENARIO UINT32_C(0x82E0A3C0)
#define CONSTRUCTION_SCENARIO_ON UINT32_C(0x82E0A380)
#define PLAYER_ID UINT32_C(0x82DB1EA8)
#define SET_PLAYER_DISPATCH UINT32_C(0x82DB0F20)
#define ENABLE_DISPATCH_SERVICE UINT32_C(0x82D67FF0)
#define SET_RANDOM_COPS UINT32_C(0x82DAEEF8)
#define SET_SCENARIO_COPS UINT32_C(0x82DAEF58)
#define SET_ROAD_COPS UINT32_C(0x82DAEF40)
#define SET_PED_DENSITY UINT32_C(0x82DAEAF8)
#define SET_SCENARIO_DENSITY UINT32_C(0x82DAEB08)
#define SET_VEHICLE_DENSITY UINT32_C(0x82DB9388)
#define SET_RANDOM_VEHICLE_DENSITY UINT32_C(0x82DB93C0)
#define SET_PARKED_DENSITY UINT32_C(0x82DB93E0)
#define PED_VEHICLE UINT32_C(0x82DD1898)
#define VEHICLE_DRIVER UINT32_C(0x82DF47C8)
#define STREET_NAME UINT32_C(0x82DADD48)
#define STREET_LABEL UINT32_C(0x82D611A0)
#define DRIVE_WANDER UINT32_C(0x82DE5FB8)
#define LEAVE_VEHICLE UINT32_C(0x82DE5F10)
#define ENTITY_SPEED UINT32_C(0x82D777F8)
#define GROUND_HEIGHT UINT32_C(0x82D667D8)
#define TASK_GO_TO_ENTITY UINT32_C(0x82E01670)
#define TASK_WANDER_STANDARD UINT32_C(0x82DB8138)
#define IS_VEHICLE_WINDOW_INTACT UINT32_C(0x82DF68C0)
#define SMASH_VEHICLE_WINDOW UINT32_C(0x82DF4BF0)
#define IS_SPHERE_VISIBLE UINT32_C(0x82D59718)
#define CIVILIAN_MODEL UINT32_C(0x6C9B2849)

#define CLEAR_WANTED UINT32_C(0x82DB0FE0)
#define SET_WANTED_MAX UINT32_C(0x82DB1140)
#define GET_WANTED_MAX UINT32_C(0x82DB1968)
#define POLICE_IGNORE_PLAYER UINT32_C(0x82DB1178)
#define GET_SOUND_ID UINT32_C(0x82D545F8)
#define RELEASE_SOUND_ID UINT32_C(0x82D54638)
#define PLAY_FRONTEND_SOUND UINT32_C(0x82D54688)
#define STOP_SOUND UINT32_C(0x82D54730)
#define SOUND_FINISHED UINT32_C(0x82D54850)
#define RADIO_STATION_INDEX UINT32_C(0x82D549A0)
#define RESTORE_RADIO_INDEX UINT32_C(0x82D54B98)
#define SET_VEHICLE_RADIO UINT32_C(0x82D6CEA8)
#define CONTROL_PRESSED UINT32_C(0x82DACBE8)
#define VEHICLE_MODEL_VALID UINT32_C(0x82DB5FC8)
#define CLOSEST_ROAD_NODE UINT32_C(0x82DAD838)
#define IS_POINT_ON_ROAD UINT32_C(0x82DC1290)
#define VEHICLE_NEAR_POINT UINT32_C(0x82E0EE18)
#define ENTITY_HEADING UINT32_C(0x82D774E0)
#define CREATE_VEHICLE UINT32_C(0x82E06618)
#define PLACE_VEHICLE UINT32_C(0x82DF3F40)
#define RELEASE_VEHICLE UINT32_C(0x82D782D8)
// V2.34: autos abandonados con daños y supervivientes más locos (direcciones y firmas comprobadas contra TU0).
#define SET_VEHICLE_DOOR_OPEN UINT32_C(0x82DF4B78)
#define SET_VEHICLE_DOOR_BROKEN UINT32_C(0x82DF59B8)
#define SET_VEHICLE_TYRE_BURST UINT32_C(0x82DF4AB0)
#define SET_VEHICLE_DIRT_LEVEL UINT32_C(0x82DF5788)
#define SET_VEHICLE_ENGINE_HEALTH UINT32_C(0x82DF6498)
#define SET_VEHICLE_DAMAGE UINT32_C(0x82DF6430)
#define GET_WATER_HEIGHT UINT32_C(0x82DF9250)
#define SET_DRIVER_AGGRESSIVENESS UINT32_C(0x82DD4100)
#define SET_DRIVER_ABILITY UINT32_C(0x82DD40F0)
#define SET_ENTITY_HEADING UINT32_C(0x82D783F8)
#define SET_VEHICLE_ENGINE UINT32_C(0x82DF5820)
#define SET_VEHICLE_LOCKS UINT32_C(0x82DF4178)
/* V2.61: variantes de zombis */
#define SET_PED_MAX_HEALTH UINT32_C(0x82DD32D8)
#define SET_ENTITY_HEALTH UINT32_C(0x82D78408)
#define GET_ENTITY_HEALTH UINT32_C(0x82D77520)
#define SET_PED_ARMOUR UINT32_C(0x82DD1750)
#define SET_PED_CRITICAL_HITS UINT32_C(0x82DD1A40)
#define SET_PED_RAGDOLL_FROM_PLAYER UINT32_C(0x82DD5320)
#define SET_PED_TO_RAGDOLL UINT32_C(0x82DD4150)
#define GET_CLOCK_HOURS UINT32_C(0x82D5A6D8)
#define TASK_VEHICLE_MISSION_PED_TARGET UINT32_C(0x82DE6610)
#define SET_ENTITY_INVINCIBLE UINT32_C(0x82D78418)
#define PLAY_PAIN UINT32_C(0x82D83168)
#define SET_ENTITY_COORDS UINT32_C(0x82D78380)
#define GET_PED_LAST_DAMAGE_BONE UINT32_C(0x82DD1DC8)
#define CLEAR_PED_LAST_DAMAGE_BONE UINT32_C(0x82DD1E10)

enum {
    MAX_INFECTED = 700, RURAL_LIMIT = 56, URBAN_LIMIT = 116, URBAN_GROUP_MAX = 100,
    PURSUERS = 20, NEARBY = 20, RESPONDER_COUNT = 4,
    PURSUIT_THRESHOLD = 6, REPLACEMENT_WAVE = 20, ABANDONED_MAX = 24,
};
typedef struct {
    uint32_t id, ready, target, left_at, previous_id, next_task, group, next_protection;
    LszVector last_position;
    bool active, styled, owned, task_assigned, pursuit, story, original_motion, recovering;
    bool loner;  // V2.34: zombi solitario del campo; camina hacia el jugador y solo ataca de cerca
    bool variant_ready, screamed;  // V2.61
    uint8_t transform_stage;
    uint8_t variant;  // V2.61: ZV_* de zombie_variants.h
} Infection;
static Infection infected[MAX_INFECTED];
typedef struct {
    uint32_t actor, ready;
    bool exposed, styled, player, converted, original_motion;
    uint8_t transform_stage;
} StoryInfection;
static StoryInfection story_cases[11];
enum { BITE_DICT, COUGH_DICT, STAGGER_DICT, BITE_SLOTS = 6 };
typedef struct {
    uint32_t attacker, victim, started;
    bool animated, checked;
} Bite;
static Bite bites[BITE_SLOTS];
static bool clips_requested, original_clips_ready;
static uint32_t infected_player, next_player_exit, next_player_style;
static const char *const clip_dicts[] = {
    "melee@unarmed@streamed_core", "anim@fidgets@coughs", "move_m@drunk@verydrunk",
};
static uint32_t responders[RESPONDER_COUNT];
static unsigned infection_count;
static unsigned responder_spawned;
static uint32_t seed_at, next_spread, withdraw_at;
static unsigned scan_cursor, physical_count;
static uint32_t next_regional_wave, next_regional_growth;
static unsigned roaming_reserve;
static uint32_t first_case_at, local_civilians[2], next_window_hit;
static unsigned quiet_ticks, wave_remaining, wave_spawn_slot;
static struct {
    LszVector origin;
    uint32_t random, id, next_wave, next_spawn, expires;
    uint32_t used_cells[4];
    unsigned remaining, placements, direction;
    bool alerted;
} urban_wave;
static unsigned local_limit;
static bool hunting_player, civilian_model_requested, window_hit_started, response_started;
static bool seeded, withdrew, requested_units, world_applied, police_suppressed;
static uint32_t road_drivers[12], leaving_drivers[12];
static unsigned road_cursor, road_actions;
static uint32_t muted_scenarios;
static uint32_t police_player, original_wanted_max, next_police_scan;
static uint32_t radio_vehicle, radio_retry, radio_candidate, radio_changed_at;
static int32_t radio_sound = -1;
static uint32_t last_radio_station;
static bool radio_on, radio_wheel_down;
static uint32_t abandoned[ABANDONED_MAX], parked_model, parked_since, next_abandoned, next_stray;
static unsigned abandoned_cursor;
static uint32_t recent_runners[8];
static unsigned runner_cursor;
static uint32_t next_runner, spawned_runner;

static const char *const construction_scenarios[] = {
    "WORLD_HUMAN_CONST_DRILL", "WORLD_HUMAN_HAMMERING", "WORLD_HUMAN_WELDING"
};
static const char unsteady_walk[] = "move_m@drunk@verydrunk";
static const uint16_t infection_text[] = u"Los Santos Zombi: primer infectado cerca";
static const uint16_t story_exposed_text[] = u"Los Santos Zombi: estuviste expuesto al contagio";
static const uint16_t story_infected_text[] = u"Los Santos Zombi: estas infectado";
static const uint16_t denise_infected_text[] = u"Los Santos Zombi: Denise esta infectada";
static const uint16_t pursuit_text[] = u"Los Santos Zombi: la horda te ha visto";
static const uint16_t response_text[] = u"Los Santos Zombi: llegan los ultimos refuerzos";
static const uint16_t withdraw_text[] = u"Los Santos Zombi: se retiran los refuerzos";
static const uint16_t whispers_text[] = u"Los Santos Zombi: se oyen murmullos cerca";

static uint32_t string_argument(const char *str) { return (uint32_t)(uintptr_t)str; }

static bool due(uint32_t time, uint32_t deadline) { return (int32_t)(time - deadline) >= 0; }

static bool near_sandy(uint32_t player)
{
    return CALL(LSZ_ENTITY_AT_COORD, player, lsz_float(1710.2f), lsz_float(3256.0f),
                lsz_float(41.1f), lsz_float(1150.0f), lsz_float(1150.0f),
                lsz_float(110.0f), 0, 1, 0) != 0;
}

static bool in_los_santos(uint32_t player)
{
    return CALL(LSZ_ENTITY_AT_COORD, player, lsz_float(120.0f), lsz_float(-1050.0f),
                lsz_float(60.0f), lsz_float(2200.0f), lsz_float(1650.0f),
                lsz_float(220.0f), 0, 1, 0) != 0;
}

static bool is_response(uint32_t model)
{
    switch (model) {
    case 0x5E3DA4A4: // s_m_y_cop_01
    case 0x15F8700D: // s_f_y_cop_01
    case 0xB144F9B9: // s_m_y_sheriff_01
    case 0x4163A158: // s_f_y_sheriff_01
    case 0xB3F3EE34: // s_m_y_marine_01
    case 0xF2DAA2ED: // s_m_y_marine_02
    case 0x72C0CAD2: // s_m_y_marine_03
        return true;
    default: return false;
    }
}

static bool tracked(uint32_t id)
{
    for (unsigned i = 0; i < infection_count; ++i) {
        if (infected[i].id == id) return true;
    }
    return false;
}

static unsigned story_identity(uint32_t model);

static bool susceptible(uint32_t ped, uint32_t player)
{
    return ped && ped != player && !tracked(ped) && CALL(LSZ_EXISTS, ped) && CALL(ENTITY_IS_PED, ped) &&
           CALL(PED_IS_HUMAN, ped) && !CALL(PED_IS_PLAYER, ped) &&
           !CALL(LSZ_DEAD, ped, 0) && !CALL(LSZ_MISSION_ENTITY, ped) &&
           !CALL(LSZ_PED_IN_VEHICLE, ped, 0) &&
           !CALL(PED_IS_ARMED, ped, 7) && !is_response(CALL(LSZ_PED_MODEL, ped)) &&
           !story_identity(CALL(LSZ_PED_MODEL, ped));
}

static unsigned nearby(uint32_t around, uint32_t (*list)[NEARBY + 1])
{
    (*list)[0] = NEARBY;
    const unsigned count = CALL(LSZ_PED_NEARBY, around, (uint32_t)(uintptr_t)list, UINT32_MAX);
    return count < NEARBY ? count : NEARBY;
}

static bool close_to(uint32_t ped, uint32_t target, float distance)
{
    const uint32_t range = lsz_float(distance);
    return CALL(ENTITY_AT_ENTITY, ped, target, range, range, range, 0, 1, 0) != 0;
}

/* V2.62: volumen de un sonido de zombi según lo cerca que esté del jugador (0: demasiado lejos para oírlo). */
static unsigned zombie_volume(uint32_t ped, uint32_t player)
{
    if (!player || !close_to(ped, player, 30.0f)) return 0;
    return close_to(ped, player, 6.0f) ? 256 : close_to(ped, player, 12.0f) ? 180 :
           close_to(ped, player, 20.0f) ? 110 : 60;
}

static void zombie_sound(unsigned effect, uint32_t ped, uint32_t player)
{
    const unsigned volume = zombie_volume(ped, player);
    if (volume) (void)lsz_effect_play(effect, volume);
}

static unsigned story_identity(uint32_t model)
{
    switch (model) {
    case 0x0D7114C9: return 1; // Michael
    case 0x9B22DBAF: return 2; // Franklin
    case 0x9B810FA2: return 3; // Trevor
    case 0x820B33BD: case 0x6F802738: return 4; // Denise
    case 0x65B93076: case 0x45463A0D: return 5; // Lamar
    case 0x6D1E15F7: case 0x95EF18E3: return 6; // Amanda
    case 0x570462B9: case 0xB8CC92B4: return 7; // Jimmy
    case 0xDE352A35: case 0x0609B130: return 8; // Tracey
    case 0x5E86EB06: case 0x24A4C7CE: return 9; // Ron
    case 0x92991B72: case 0xD266D9D6: return 10; // Wade
    case 0x4DA6E849: case 0xB594F5C3: return 11; // Lester
    default: return 0;
    }
}

static void request_infection_clips(void)
{
    if (clips_requested) return;
    for (unsigned i = 0; i < sizeof(clip_dicts) / sizeof(*clip_dicts); ++i) {
        (void)CALL(REQUEST_ANIM_DICT, string_argument(clip_dicts[i]));
    }
    // On this TU0 the request handler returns without queuing an unregistered dictionary.
    (void)CALL(REQUEST_ANIM_DICT, string_argument(LSZ_ZOMBIE_ANIM_DICTIONARY));
    clips_requested = true;
}

static void play_clip(uint32_t ped, const char *dict, const char *clip,
                      uint32_t duration, bool upper_body)
{
    const uint32_t name = string_argument(dict);
    if (!CALL(ANIM_DICT_LOADED, name)) return;
    (void)CALL(PLAY_PED_ANIM, ped, name, string_argument(clip), lsz_float(6.0f),
               lsz_float(-4.0f), duration, upper_body ? 48u : 0u, 0, 0, 0, 0);
}

static void play_infection_clip(uint32_t ped, const char *original, unsigned dict,
                                const char *fallback, uint32_t duration, bool upper_body)
{
    if (original_clips_ready) {
        play_clip(ped, LSZ_ZOMBIE_ANIM_DICTIONARY, original, duration, upper_body);
    } else {
        play_clip(ped, clip_dicts[dict], fallback, duration, upper_body);
    }
}

static void apply_original_motion(uint32_t ped, bool franklin)
{
    const uint32_t dict = string_argument(LSZ_ZOMBIE_ANIM_DICTIONARY);
    const uint32_t blend = lsz_float(0.35f);
    (void)CALL(SET_ALTERNATE_ANIM, ped, 0, dict, string_argument(LSZ_ZOMBIE_IDLE), blend, 1);
    (void)CALL(SET_ALTERNATE_ANIM, ped, 1, dict,
               string_argument(franklin ? LSZ_FRANKLIN_WALK : LSZ_ZOMBIE_WALK), blend, 1);
    (void)CALL(SET_ALTERNATE_ANIM, ped, 2, dict, string_argument(LSZ_ZOMBIE_PURSUIT), blend, 1);
}

static void clear_original_motion(uint32_t ped)
{
    for (unsigned stance = 0; stance < 3; ++stance) {
        (void)CALL(CLEAR_ALTERNATE_ANIM, ped, stance, lsz_float(0.35f));
    }
}

static void animate_transformation(uint32_t time, uint32_t ped, uint32_t ready,
                                   uint8_t *stage, bool upper_body)
{
    if (due(time, ready) || !due(time, ready - 3300) || CALL(LSZ_PED_IN_VEHICLE, ped, 0)) return;
    if (original_clips_ready && !*stage) {
        *stage = 2;
        play_clip(ped, LSZ_ZOMBIE_ANIM_DICTIONARY, LSZ_ZOMBIE_TRANSFORMATION, ready - time, upper_body);
        return;
    }
    const uint8_t next = due(time, ready - 1650) ? 2 : 1;
    if (*stage >= next) return;
    *stage = next;
    const unsigned dict = next == 1 ? COUGH_DICT : STAGGER_DICT;
    const char *clip = next == 1 ? "cough_a" : "idle_intro";
    const uint32_t end = next == 1 ? ready - 1650 : ready;
    play_clip(ped, clip_dicts[dict], clip, end - time, upper_body);
}

/* V2.63: lo que avisa la huida (escape.c) cada fotograma. */
static bool scene_cinematic, scene_escape, scene_shielded;
static uint32_t scene_player;

void lsz_phase_scene(bool cinematic, bool escape_running)
{
    scene_cinematic = cinematic;
    scene_escape = escape_running;
}

/* En una cinemática el jugador no recibe daño; al terminar se le devuelve, solo si se lo quitamos nosotros. */
static void scene_shield(uint32_t player)
{
    if (scene_cinematic && player) {
        if (!scene_shielded || scene_player != player) (void)CALL(SET_ENTITY_INVINCIBLE, player, 1);
        scene_shielded = true;
        scene_player = player;
    } else if (scene_shielded) {
        if (scene_player && CALL(LSZ_EXISTS, scene_player)) (void)CALL(SET_ENTITY_INVINCIBLE, scene_player, 0);
        scene_shielded = false;
        scene_player = 0;
    }
}

/* En una cinemática nadie de la historia (el jugador, los protagonistas, Chop, la familia) puede ser mordido. */
static bool scene_protects(uint32_t victim, uint32_t player)
{
    return scene_cinematic && (victim == player || story_identity(CALL(LSZ_PED_MODEL, victim)) ||
                               CALL(LSZ_MISSION_ENTITY, victim));
}

static bool actors_can_bite(uint32_t attacker, uint32_t victim)
{
    return attacker && victim && CALL(LSZ_EXISTS, attacker) && CALL(LSZ_EXISTS, victim) &&
           !CALL(LSZ_DEAD, attacker, 0) && !CALL(LSZ_DEAD, victim, 0) &&
           !CALL(LSZ_PED_IN_VEHICLE, attacker, 0) && !CALL(LSZ_PED_IN_VEHICLE, victim, 0) &&
           close_to(attacker, victim, 2.0f);
}

static bool bite_in_progress(uint32_t actor)
{
    for (unsigned i = 0; i < BITE_SLOTS; ++i) {
        if (bites[i].attacker && (bites[i].attacker == actor || bites[i].victim == actor)) return true;
    }
    return false;
}

static void begin_bite(uint32_t time, uint32_t attacker, uint32_t victim, uint32_t player)
{
    if (bite_in_progress(attacker) || bite_in_progress(victim) || !actors_can_bite(attacker, victim)) return;
    if (scene_protects(victim, player)) return;  // V2.63
    for (unsigned i = 0; i < BITE_SLOTS; ++i) {
        Bite *bite = &bites[i];
        if (bite->attacker) continue;
        bite->attacker = attacker;
        bite->victim = victim;
        bite->started = time;
        bite->animated = bite->checked = false;
        if (CALL(ANIM_DICT_LOADED, string_argument(clip_dicts[BITE_DICT]))) {
            (void)CALL(FACE_ENTITY, attacker, victim, 210);
            if (victim != player && !CALL(LSZ_MISSION_ENTITY, victim)) {
                (void)CALL(FACE_ENTITY, victim, attacker, 210);
            }
        }
        return;
    }
}

static uint32_t nearby_infectious_actor(uint32_t ped)
{
    for (unsigned i = 0; i < infection_count; ++i) {
        const Infection *source = &infected[i];
        if (source->id && source->id != ped && source->active &&
            !bite_in_progress(source->id) && close_to(source->id, ped, 2.0f)) {
            return source->id;
        }
    }
    return 0;
}

static bool infection_room(void);
static void add_infection(uint32_t id, uint32_t ready, uint32_t target,
                          bool active, bool owned, bool story);

static bool converted_player(uint32_t time, uint32_t player)
{
    if (!player || CALL(LSZ_DEAD, player, 0)) return false;
    const unsigned identity = story_identity(CALL(LSZ_PED_MODEL, player));
    return identity >= 1 && identity <= 3 && story_cases[identity - 1].exposed &&
           due(time, story_cases[identity - 1].ready);
}

static void restrict_infected_player(uint32_t time, uint32_t player, bool full_tick)
{
    if (full_tick) {
        const uint32_t previous = infected_player;
        infected_player = converted_player(time, player) ? player : 0;
        if (infected_player != previous) {
            lsz_trace_event("jugador infectado: %s", infected_player ? "si (se bloquean disparo y vehiculos)" : "no");
            next_player_exit = next_player_style = time;
            next_spread = time;
        }
    }
    if (!player || player != infected_player) return;
    (void)CALL(DISABLE_PLAYER_FIRE, CALL0(PLAYER_ID), 1);
    // Weapon and vehicle inputs, followed by sprint. Walking and leaving the vehicle stay available.
    static const unsigned actions[] = {21, 23, 24, 25, 37, 68, 69, 70, 71, 72, 76, 91, 92, 114, 140, 141, 142, 257};
    for (unsigned i = 0; i < sizeof(actions) / sizeof(*actions); ++i) {
        (void)CALL(DISABLE_PLAYER_CONTROL, 0, actions[i], 1);
    }
    // An uneven cadence under the existing movement clip, without taking away the stick.
    static const float steps[] = {0.68f, 0.78f, 0.83f, 0.71f, 0.55f, 0.63f};
    (void)CALL(PLAYER_MOVE_RATE, player, lsz_float(steps[(time / 125u) % 6u]));
    if (!full_tick) return;
    const uint32_t vehicle = CALL(PED_VEHICLE, player, 0);
    if (vehicle && due(time, next_player_exit)) {
        lsz_trace_event("jugador infectado: se le ordena bajar del vehiculo %08X", (unsigned)vehicle);
        (void)CALL(LEAVE_VEHICLE, player, vehicle, 0);
        next_player_exit = time + 1500;
    }
}

static void update_story_actor(uint32_t time, uint32_t ped, uint32_t player)
{
    if (!ped || !CALL(LSZ_EXISTS, ped)) return;
    const unsigned identity = story_identity(CALL(LSZ_PED_MODEL, ped));
    if (!identity) return;
    StoryInfection *record = &story_cases[identity - 1];
    if (CALL(LSZ_DEAD, ped, 0)) {
        record->styled = false;
        return;
    }
    const bool active_player = ped == player;
    if (!record->exposed) {
        if (!CALL(LSZ_PED_IN_VEHICLE, ped, 0) && !bite_in_progress(ped)) {
            begin_bite(time, nearby_infectious_actor(ped), ped, player);
        }
        return;
    }
    if (!due(time, record->ready)) return;
    if (!record->converted || record->actor != ped || record->player != active_player) {
        if (record->original_motion && record->actor && CALL(LSZ_EXISTS, record->actor)) {
            clear_original_motion(record->actor);
        }
        record->original_motion = false;
        record->converted = true;
        record->actor = ped;
        record->player = active_player;
        record->styled = false;
        if (active_player) lsz_show(story_infected_text);
        else if (identity == 4) lsz_show(denise_infected_text);
    }
    if (!CALL(LSZ_PED_IN_VEHICLE, ped, 0) && !CALL(PED_RAGDOLL_STATE, ped)) {
        if (active_player && original_clips_ready && !record->original_motion) {
            lsz_trace_event("protagonista convertido: animaciones propias (personaje %u)", identity);
            apply_original_motion(ped, identity == 2);
            record->original_motion = true;
            record->styled = true;
        } else if (!record->original_motion && (!record->styled ||
                   (active_player && due(time, next_player_style))) &&
                   CALL(ANIM_SET_LOADED, string_argument(unsteady_walk))) {
            if (active_player) lsz_trace_event("protagonista convertido: marcha tambaleante");
            (void)CALL(PED_WALK_STYLE, ped, string_argument(unsteady_walk), lsz_float(0.4f));
            record->styled = true;
            if (active_player) next_player_style = time + 2900;
        }
    }
    if (!active_player && !tracked(ped) && infection_room() &&
        !CALL(LSZ_MISSION_ENTITY, ped) && !CALL(PED_IS_PLAYER, ped)) {
        add_infection(ped, time, 0, true, false, true);
    }
}

static void update_story_cases(uint32_t time, uint32_t player)
{
    update_story_actor(time, player, player);
    uint32_t list[NEARBY + 1];
    const unsigned count = nearby(player, &list);
    for (unsigned i = 1; i <= count; ++i) {
        if (list[i] != player) update_story_actor(time, list[i], player);
    }
}

static void keep_infected_behavior(uint32_t ped)
{
    (void)CALL(BLOCK_PED_EVENTS, ped, 1);
    (void)CALL(SET_FLEE_ATTRIBUTES, ped, 1, 0);
    (void)CALL(KEEP_TASK, ped, 1);
}

static void release_pursuer(Infection *entry, uint32_t time, bool live)
{
    entry->previous_id = live ? entry->id : 0;
    if (live && entry->original_motion) clear_original_motion(entry->id);
    if (live && entry->owned) {
        uint32_t ped = entry->id;
        (void)CALL(PED_AS_NO_LONGER_NEEDED, (uintptr_t)&ped);
    }
    entry->owned = entry->original_motion = false;
    entry->id = 0;
    entry->left_at = time;
}

static void prepare_variant(Infection *entry);
static void note_paced(const Infection *entry);
static unsigned paced_count;
static uint32_t entry_player;

static void resolve_infected(uint32_t time, uint32_t player)
{
    const uint32_t walk = string_argument(unsteady_walk);
    const bool style_ready = CALL(ANIM_SET_LOADED, walk);
    unsigned active = 0;
    physical_count = 0;
    paced_count = 0;
    entry_player = player;
    unsigned i = 0;
    while (i < infection_count) {
        Infection *entry = &infected[i];
        if (!entry->id) {
            if (entry->previous_id && CALL(LSZ_EXISTS, entry->previous_id) &&
                CALL(LSZ_DEAD, entry->previous_id, 0)) {
                *entry = infected[--infection_count];
                continue;
            }
            ++i;
            continue;
        }
        const bool live = CALL(LSZ_EXISTS, entry->id) != 0;
        const bool dead = live && CALL(LSZ_DEAD, entry->id, 0);
        if (!live && entry->pursuit && !entry->story) {
            release_pursuer(entry, time, false);
            ++i;
            continue;
        }
        if (!live || dead || entry->id == player || (entry->story && CALL(LSZ_MISSION_ENTITY, entry->id))) {
            if (dead && entry->active && entry->id != player) zombie_sound(LSZ_FX_MUERTE, entry->id, player);  // V2.62
            if (entry->original_motion && live) clear_original_motion(entry->id);
            if (entry->owned && live) {
                uint32_t ped = entry->id;
                (void)CALL(PED_AS_NO_LONGER_NEEDED, (uintptr_t)&ped);
            }
            *entry = infected[--infection_count];
            continue;
        }
        if (entry->pursuit && !entry->story) {
            entry->last_position = VECTOR(LSZ_GET_COORDS, entry->id, 1);
        }
        if (!close_to(entry->id, player, 280.0f)) {
            if (entry->pursuit && !entry->story) {
                release_pursuer(entry, time, true);
                ++i;
            } else {
                if (entry->original_motion) clear_original_motion(entry->id);
                if (entry->owned) {
                    uint32_t ped = entry->id;
                    (void)CALL(PED_AS_NO_LONGER_NEEDED, (uintptr_t)&ped);
                }
                const bool civilian = !entry->story;
                *entry = infected[--infection_count];
                if (civilian) ++roaming_reserve;
            }
            continue;
        }
        ++physical_count;
        if (due(time, entry->ready)) entry->active = true;
        active += entry->active;
        if (entry->active && !entry->variant_ready) prepare_variant(entry);
        if (entry->active) note_paced(entry);
        if (entry->active) {
            if (CALL(PED_RAGDOLL_STATE, entry->id)) {
                entry->task_assigned = entry->styled = false;
                entry->recovering = true;
                ++i;
                continue;
            }
            if (entry->recovering || !entry->task_assigned || due(time, entry->next_protection)) {
                keep_infected_behavior(entry->id);
                entry->next_protection = time + 10500;
            }
        }
        if (entry->active && original_clips_ready) {
            if (!entry->original_motion || !entry->styled) {
                apply_original_motion(entry->id, false);
                entry->original_motion = entry->styled = true;
            }
            if (entry->recovering) {
                play_clip(entry->id, LSZ_ZOMBIE_ANIM_DICTIONARY, LSZ_ZOMBIE_RECOVERY, 1250, true);
            }
        } else if (entry->active && !entry->styled && style_ready) {
            (void)CALL(PED_WALK_STYLE, entry->id, walk, lsz_float(0.4f));
            entry->styled = true;
        }
        entry->recovering = false;
        ++i;
    }
    if (!hunting_player && active >= PURSUIT_THRESHOLD) {
        hunting_player = true;
        lsz_show(pursuit_text);
    }
}

static bool infection_room(void)
{
    return infection_count < MAX_INFECTED && physical_count < local_limit;
}

static void add_infection(uint32_t id, uint32_t ready, uint32_t target,
                          bool active, bool owned, bool story)
{
    if (roaming_reserve) --roaming_reserve;
    Infection *entry = &infected[infection_count++];
    entry->id = id;
    entry->ready = ready;
    entry->target = target;
    entry->left_at = entry->previous_id = entry->next_task = 0;
    entry->group = 0;
    entry->next_protection = ready;
    entry->last_position.x = entry->last_position.y = entry->last_position.z = 0;
    entry->active = active;
    entry->transform_stage = 0;
    entry->styled = entry->pursuit = entry->original_motion = entry->recovering = entry->loner = false;
    entry->variant_ready = entry->screamed = false;
    entry->variant = 0;
    entry->task_assigned = target != 0;
    entry->owned = owned;
    entry->story = story;
    ++physical_count;
    if (active) keep_infected_behavior(id);
}

static bool take_ownership(uint32_t ped);

static void update_bites(uint32_t time, uint32_t player)
{
    for (unsigned i = 0; i < BITE_SLOTS; ++i) {
        Bite *bite = &bites[i];
        if (!bite->attacker) continue;
        const uint32_t elapsed = time - bite->started;
        if (elapsed >= 1500 || (!bite->checked && !actors_can_bite(bite->attacker, bite->victim))) {
            bite->attacker = 0;
            continue;
        }
        const uint32_t victim = bite->victim;
        if (elapsed >= 230 && !bite->animated) {
            bite->animated = true;
            zombie_sound(LSZ_FX_ATAQUE, bite->attacker, player);  // V2.62: el mordisco se oye
            play_infection_clip(bite->attacker, LSZ_ZOMBIE_BITE, BITE_DICT,
                                "plyr_takedown_front_elbow", original_clips_ready ? 1190 : 1050, false);
            play_infection_clip(victim, LSZ_ZOMBIE_BITE_REACTION, BITE_DICT,
                                "victim_takedown_front_elbow", original_clips_ready ? 1430 : 920,
                                victim == player || CALL(LSZ_MISSION_ENTITY, victim));
        }
        if (elapsed < 650 || bite->checked) continue;
        bite->checked = true;
        if (scene_protects(victim, player)) continue;  // V2.63: empezó justo antes de la cinemática
        const unsigned identity = story_identity(CALL(LSZ_PED_MODEL, victim));
        if (identity) {
            StoryInfection *record = &story_cases[identity - 1];
            if (!record->exposed) {
                record->exposed = true;
                record->transform_stage = 0;
                record->actor = victim;
                record->ready = time + 25000;
                if (victim == player) lsz_show(story_exposed_text);
            }
        } else if (infection_room() && susceptible(victim, player)) {
            add_infection(victim, time + 25000, 0, false, take_ownership(victim), false);
        }
    }
}

static void update_transformations(uint32_t time, uint32_t player)
{
    for (unsigned i = 0; i < infection_count; ++i) {
        Infection *entry = &infected[i];
        if (!entry->id || entry->active || !due(time, entry->ready - 3300) ||
            !CALL(LSZ_EXISTS, entry->id) || CALL(LSZ_DEAD, entry->id, 0)) continue;
        animate_transformation(time, entry->id, entry->ready, &entry->transform_stage, false);
    }
    for (unsigned i = 0; i < sizeof(story_cases) / sizeof(*story_cases); ++i) {
        StoryInfection *record = &story_cases[i];
        const uint32_t actor = record->actor;
        if (!record->exposed || !actor || !due(time, record->ready - 3300) ||
            due(time, record->ready) || !CALL(LSZ_EXISTS, actor) ||
            CALL(LSZ_DEAD, actor, 0)) continue;
        animate_transformation(time, actor, record->ready, &record->transform_stage,
                               actor == player || CALL(LSZ_MISSION_ENTITY, actor));
    }
}

static void walk_toward(uint32_t ped, uint32_t target, uint32_t speed)
{
    if (target) {
        (void)CALL(TASK_GO_TO_ENTITY, ped, target, UINT32_MAX, lsz_float(1.1f), speed, 0, 0);
    } else {
        (void)CALL(TASK_WANDER_STANDARD, ped, lsz_float(10.0f), 10);
    }
    (void)CALL(KEEP_TASK, ped, 1);
}

static uint32_t spawn_at(LszVector position, bool unseen, uint32_t model)
{
    uint32_t ground = 0;
    if (!CALL(GROUND_HEIGHT, position.x, position.y, position.z,
              (uint32_t)(uintptr_t)&ground, 0)) return 0;
    if (unseen && CALL(IS_SPHERE_VISIBLE, position.x, position.y, ground, lsz_float(2.0f))) return 0;
    return CALL(CREATE_PED, 4, model, position.x, position.y, ground, 0, 0, 0);
}

static uint32_t spawn_place(uint32_t anchor, unsigned slot, bool unseen, uint32_t model)
{
    const float side = (slot & 1u) ? 9.0f : -9.0f;
    static const float wave_offsets[] = {-34.0f, -41.0f, -48.0f, -55.0f};
    const float back = unseen ? wave_offsets[slot / 2u] : -16.0f;
    const LszVector position = VECTOR(LSZ_WAYPOINT_OFFSET, anchor, lsz_float(side),
                                      lsz_float(back), lsz_float(2.0f));
    return spawn_at(position, unseen, model);
}

static uint32_t spawn_civilian(uint32_t anchor, unsigned slot, bool unseen)
{
    return spawn_place(anchor, slot, unseen, CIVILIAN_MODEL);
}

static uint32_t horde_model(bool city);

/* V2.61: un zombi nuevo de la horda: puede salir gordito o policía (ver horde_model). */
static uint32_t spawn_zombie(uint32_t anchor, unsigned slot)
{
    return spawn_place(anchor, slot, true, horde_model(local_limit == URBAN_LIMIT));
}

static bool load_civilians(void)
{
    if (!civilian_model_requested) {
        (void)CALL(LSZ_REQUEST_MODEL, CIVILIAN_MODEL);
        civilian_model_requested = true;
    }
    return CALL(LSZ_MODEL_LOADED, CIVILIAN_MODEL) != 0;
}

static void release_civilian_model(void)
{
    if (!civilian_model_requested) return;
    (void)CALL(LSZ_RELEASE_MODEL, CIVILIAN_MODEL);
    civilian_model_requested = false;
}

bool lsz_scene_cast(uint32_t *attacker, uint32_t *civilian)
{
    if (!load_civilians()) return false;
    if (!*attacker) *attacker = spawn_at((LszVector){lsz_float(1700),lsz_float(3260),lsz_float(48)}, false, CIVILIAN_MODEL);
    if (!*civilian) *civilian = spawn_at((LszVector){lsz_float(1681),lsz_float(3256),lsz_float(48)}, false, CIVILIAN_MODEL);
    if (*attacker) (void)CALL(BLOCK_PED_EVENTS, *attacker, 1);
    if (*civilian) (void)CALL(BLOCK_PED_EVENTS, *civilian, 1);
    if (!*attacker || !*civilian) return false;
    release_civilian_model();
    request_infection_clips();
    return true;
}

void lsz_scene_release(uint32_t attacker, uint32_t civilian)
{
    uint32_t pair[] = {attacker, civilian};
    for (unsigned i = 0; i < 2; ++i) {
        if (!pair[i] || !CALL(LSZ_EXISTS, pair[i])) continue;
        (void)CALL(BLOCK_PED_EVENTS, pair[i], 0);
        (void)CALL(PED_AS_NO_LONGER_NEEDED, (uintptr_t)&pair[i]);
    }
    release_civilian_model();
}

void lsz_scene_run(uint32_t attacker, uint32_t civilian)
{
    (void)CALL(TASK_GO_TO_ENTITY, attacker, civilian, UINT32_MAX, lsz_float(1), lsz_float(3), 0, 0);
}

bool lsz_scene_contact(uint32_t attacker, uint32_t civilian)
{
    return actors_can_bite(attacker, civilian);
}

void lsz_scene_bite(uint32_t attacker, uint32_t civilian)
{
    original_clips_ready = CALL(ANIM_DICT_LOADED, string_argument(LSZ_ZOMBIE_ANIM_DICTIONARY)) != 0;
    play_infection_clip(attacker, LSZ_ZOMBIE_BITE, BITE_DICT, "plyr_takedown_front_elbow", 1450, false);
    play_infection_clip(civilian, LSZ_ZOMBIE_BITE_REACTION, BITE_DICT, "victim_takedown_front_elbow", 1450, false);
}

void lsz_scene_transform(uint32_t time, uint32_t civilian, uint32_t ready, uint8_t *stage)
{
    animate_transformation(time, civilian, ready, stage, false);
}

void lsz_scene_commit(uint32_t time, uint32_t attacker, uint32_t civilian)
{
    lsz_phase_begin(time);
    seeded = true;
    first_case_at = seed_at = next_spread = time;
    add_infection(attacker, time, 0, true, true, false);
    add_infection(civilian, time, 0, true, true, false);
}

static void fill_local_civilians(uint32_t anchor, uint32_t player)
{
    for (unsigned i = 0; i < 2; ++i) {
        if (local_civilians[i] && !susceptible(local_civilians[i], player)) {
            if (CALL(LSZ_EXISTS, local_civilians[i])) {
                (void)CALL(PED_AS_NO_LONGER_NEEDED, (uint32_t)(uintptr_t)&local_civilians[i]);
            }
            local_civilians[i] = 0;
        }
    }
    if (local_civilians[0] && local_civilians[1]) return;
    if (!load_civilians()) return;
    for (unsigned i = 0; i < 2; ++i) {
        if (!local_civilians[i]) local_civilians[i] = spawn_civilian(anchor, i, false);
    }
    release_civilian_model();
}

static bool take_ownership(uint32_t ped)
{
    for (unsigned i = 0; i < 2; ++i) {
        if (local_civilians[i] == ped) {
            local_civilians[i] = 0;
            return true;
        }
    }
    return false;
}

static void seed_pair(uint32_t time, uint32_t player)
{
    uint32_t pair[2] = {0, 0};
    uint32_t list[NEARBY + 1];
    const unsigned count = nearby(player, &list);
    unsigned found = 0;
    for (unsigned i = 1; i <= count && found < 2; ++i) {
        if (list[i] != pair[0] && susceptible(list[i], player)) pair[found++] = list[i];
    }
    if (found < 2 || local_civilians[0] || local_civilians[1]) {
        fill_local_civilians(player, player);
        pair[0] = local_civilians[0];
        pair[1] = local_civilians[1];
    }
    if (!pair[0] || !pair[1]) return;
    add_infection(pair[0], time, pair[1], true, take_ownership(pair[0]), false);
    walk_toward(pair[0], pair[1], lsz_float(2.0f));
    if (!seeded) {
        seeded = true;
        first_case_at = time;
        lsz_show(infection_text);
        lsz_log("Sandy V2.12: primer infectado siguiendo a un civil.");
    }
}

static uint32_t find_civilian(uint32_t ped, uint32_t player, uint32_t preferred)
{
    if (susceptible(preferred, player) && close_to(ped, preferred, 65.0f)) return preferred;
    uint32_t list[NEARBY + 1];
    const unsigned count = nearby(ped, &list);
    for (unsigned i = 1; i <= count; ++i) {
        if (susceptible(list[i], player)) return list[i];
    }
    for (unsigned i = 0; i < 2; ++i) {
        if (susceptible(local_civilians[i], player) && close_to(ped, local_civilians[i], 65.0f)) {
            return local_civilians[i];
        }
    }
    return 0;
}

static void hit_window(uint32_t time, uint32_t ped, uint32_t vehicle, bool heavy)
{
    if ((window_hit_started && !due(time, next_window_hit)) || !close_to(ped, vehicle, 2.8f)) return;
    for (unsigned window = 0; window < 4; ++window) {
        if (!CALL(IS_VEHICLE_WINDOW_INTACT, vehicle, window)) continue;
        (void)CALL(SMASH_VEHICLE_WINDOW, vehicle, window);
        // V2.57: el golpe también abolla esa puerta (DP_DOOR_FL + ventana). V2.61: el gordito pega más fuerte.
        lsz_damage_hit(vehicle, 9 + window, heavy ? 300 : 120);
        next_window_hit = time + 1500;
        window_hit_started = true;
        break;
    }
}

static bool at_origin(uint32_t player, LszVector origin, float radius)
{
    const uint32_t range = lsz_float(radius);
    return CALL(LSZ_ENTITY_AT_COORD, player, origin.x, origin.y, origin.z,
                range, range, lsz_float(350.0f), 0, 1, 0) != 0;
}

static bool following_can_reach(uint32_t time, uint32_t player, const Infection *entry)
{
    static const float reach[] = {260.0f, 650.0f, 1400.0f, 3000.0f, 6500.0f, 12500.0f};
    static const uint32_t travel[] = {16000, 60000, 130000, 280000, 550000, 860000};
    const uint32_t elapsed = time - entry->left_at;
    for (unsigned i = 0; i < sizeof(reach) / sizeof(*reach); ++i) {
        if (elapsed < travel[i]) return false;
        if (at_origin(player, entry->last_position, reach[i])) return true;
    }
    return true;
}

static void follow_across_map(uint32_t time, uint32_t player)
{
    if (physical_count >= local_limit) return;
    for (unsigned i = 0, resumed = 0; i < infection_count && resumed < 2; ++i) {
        Infection *entry = &infected[i];
        if (entry->id || !entry->pursuit || !following_can_reach(time, player, entry)) continue;
        uint32_t ped = entry->previous_id;
        if (ped && CALL(LSZ_EXISTS, ped)) {
            if (!close_to(ped, player, 90.0f)) continue;
        } else {
            if (!load_civilians()) return;
            ped = spawn_zombie(player, wave_spawn_slot++ % 8u);
            release_civilian_model();
            if (!ped) continue;
            entry->owned = true;
        }
        entry->id = ped;
        entry->previous_id = 0;
        entry->styled = entry->task_assigned = false;
        if (!resumed) lsz_log("LSZ: los perseguidores alcanzaron al jugador.");
        ++resumed;
        if (++physical_count >= local_limit) return;
    }
}

static bool local_infected_at_least(uint32_t player, unsigned limit)
{
    if (physical_count < limit) return false;
    unsigned count = 0;
    for (unsigned i = 0; i < infection_count; ++i) {
        if (infected[i].id && infected[i].active && close_to(infected[i].id, player, 145.0f) &&
            ++count == limit) return true;
    }
    return false;
}

/* V2.34: azar aparte para el mundo (autos abandonados, grupos del campo), para no alterar las oleadas urbanas. */
static uint32_t world_random_state = UINT32_C(0x2545f491);
static unsigned world_random(unsigned bound)
{
    uint32_t value = world_random_state;
    value ^= value << 13;
    value ^= value >> 17;
    value ^= value << 5;
    world_random_state = value;
    return value % bound;
}

static unsigned city_random(unsigned bound)
{
    uint32_t value = urban_wave.random;
    value ^= value << 13;
    value ^= value >> 17;
    value ^= value << 5;
    urban_wave.random = value;
    return value % bound;
}

// World coordinates are small; one-metre grid points can be encoded without soft-float helpers.
static int grid_coordinate(uint32_t bits)
{
    const unsigned exponent = (bits >> 23) & 255u;
    if (exponent < 127u || exponent > 142u) return 0;
    const int magnitude = (int)(((bits & 0x7fffffu) | 0x800000u) >> (150u - exponent));
    return bits & UINT32_C(0x80000000) ? -magnitude : magnitude;
}

static uint32_t grid_float(int value)
{
    if (!value) return 0;
    const unsigned magnitude = value < 0 ? (unsigned)-value : (unsigned)value;
    const unsigned exponent = 31u - (unsigned)__builtin_clz(magnitude);
    const unsigned mantissa = (magnitude << (23u - exponent)) & 0x7fffffu;
    return (value < 0 ? UINT32_C(0x80000000) : 0) | ((exponent + 127u) << 23) | mantissa;
}

static void plan_urban_wave(uint32_t time, uint32_t player)
{
    if (urban_wave.remaining || !due(time, urban_wave.next_wave) ||
        physical_count > URBAN_LIMIT - URBAN_GROUP_MAX || !infection_room()) return;
    if (local_infected_at_least(player, 12)) return;

    const unsigned roll = city_random(100);
    unsigned size = roll < 18 ? 6 + city_random(8) :
                    roll < 50 ? 18 + city_random(19) :
                    roll < 75 ? 40 + city_random(25) :
                    roll < 90 ? 68 + city_random(32) : URBAN_GROUP_MAX;
    const unsigned room = MAX_INFECTED - infection_count;
    if (size > room) size = room;
    urban_wave.origin = VECTOR(LSZ_WAYPOINT_OFFSET, player,
                               grid_float((int)city_random(29) - 14), lsz_float(-60.0f), lsz_float(3.0f));
    urban_wave.remaining = size;
    urban_wave.direction = city_random(2);
    urban_wave.placements = 0;
    for (unsigned i = 0; i < 4; ++i) urban_wave.used_cells[i] = 0;
    urban_wave.alerted = false;
    ++urban_wave.id;
    urban_wave.next_spawn = time;
    urban_wave.expires = time + 28000;
    urban_wave.next_wave = time + 22000 + city_random(22001);
}

static void spawn_urban_wave(uint32_t time, uint32_t player)
{
    if (!urban_wave.remaining) return;
    if (local_limit != URBAN_LIMIT || due(time, urban_wave.expires) ||
        !at_origin(player, urban_wave.origin, 125.0f)) {
        urban_wave.remaining = 0;
        return;
    }
    if (!due(time, urban_wave.next_spawn) || !infection_room()) return;
    urban_wave.next_spawn = time + 400;
    if (load_civilians()) {
        for (unsigned attempt = 0; attempt < 4 && urban_wave.remaining && infection_room(); ++attempt) {
            // Try a different point before retrying a spot that was visible or blocked.
            const unsigned cell = (urban_wave.placements++ * 37u) % URBAN_GROUP_MAX;
            const uint32_t mask = UINT32_C(1) << (cell % 32u);
            if (urban_wave.used_cells[cell / 32u] & mask) continue;
            const int across = (int)(cell % 10u) * 3 - 14;
            const int depth = (int)(cell / 10u) * 3 - 14;
            const LszVector position = {
                grid_float(grid_coordinate(urban_wave.origin.x) + (urban_wave.direction ? depth : across)),
                grid_float(grid_coordinate(urban_wave.origin.y) + (urban_wave.direction ? across : depth)),
                urban_wave.origin.z,
            };
            if (at_origin(player, position, 24.0f)) continue;
            const uint32_t ped = spawn_at(position, true, horde_model(true));
            if (!ped) continue;
            urban_wave.used_cells[cell / 32u] |= mask;
            add_infection(ped, time, 0, true, true, false);
            infected[infection_count - 1].group = urban_wave.id;
            if (--urban_wave.remaining == 0) next_stray = time + 11000;
        }
    }
    release_civilian_model();
}

static void advance_regional_population(uint32_t time)
{
    if (!seeded || !due(time, next_regional_growth)) return;
    next_regional_growth = time + 18500;
    const unsigned space = MAX_INFECTED - (infection_count + roaming_reserve);
    roaming_reserve += space < 20 ? space : 20;
}

static void replenish_wave(uint32_t time, uint32_t player)
{
    if (!wave_remaining && (!physical_count ||
        (due(time, next_regional_wave) && !local_infected_at_least(player, 8)))) {
        next_regional_wave = time + 95000;
        // V2.34: en el campo los grupos grandes son raros: 1 de cada 5 intentos y nunca fuera de la carretera
        // (montañas, monte). Si sale uno, el siguiente tarda de 4 a 6 minutos. Sin zombis, sí llega siempre.
        bool group = true;
        if (physical_count) {
            const LszVector here = VECTOR(LSZ_GET_COORDS, player, 1);
            group = CALL(IS_POINT_ON_ROAD, here.x, here.y, here.z, 0) && world_random(5) == 0;
            if (group) next_regional_wave = time + 240000 + world_random(120001);
        }
        if (group) {
            lsz_trace_event("campo: llega un grupo grande");
            wave_remaining = REPLACEMENT_WAVE;
        }
    }
    if (!wave_remaining || !infection_room() || !load_civilians()) return;
    for (unsigned spawned = 0; spawned < 2 && wave_remaining && infection_room(); ++spawned) {
        const uint32_t ped = spawn_zombie(player, wave_spawn_slot++ % 8u);
        if (!ped) continue;
        add_infection(ped, time, 0, true, true, false);
        if (!--wave_remaining) next_stray = time + 11000;
    }
    release_civilian_model();
}

/* V2.60: el ruido del mecánico: durante 1,5 s los zombis oyen desde más lejos. */
static uint32_t noise_until;

#include "zombie_variants.h"

void lsz_phase_noise(uint32_t time) { noise_until = time + 1500u; }

/* V2.60: ¿hay un zombi encima del jugador (a menos de 4 m)? */
bool lsz_phase_zombie_near(uint32_t player)
{
    for (unsigned i = 0; i < infection_count; ++i) {
        const Infection *entry = &infected[i];
        if (!entry->active || !entry->id || entry->id == player || entry->recovering) continue;
        if (!CALL(LSZ_EXISTS, entry->id) || CALL(LSZ_DEAD, entry->id, 0)) continue;
        if (close_to(entry->id, player, 4.0f)) return true;
    }
    return false;
}

static void spread(uint32_t time, uint32_t player)
{
    next_spread = time + 3500;
    resolve_infected(time, player);
    advance_regional_population(time);
    if (seeded) update_story_cases(time, player);
    if (hunting_player) {
        if (infected_player != player) follow_across_map(time, player);
        if (local_limit == URBAN_LIMIT) {
            wave_remaining = 0;
            plan_urban_wave(time, player);
        } else {
            replenish_wave(time, player);
        }
    }
    if (!physical_count) {
        if (!seeded && (near_sandy(player) || time - seed_at >= 45000u)) seed_pair(time, player);
        else if (seeded && !hunting_player && near_sandy(player)) seed_pair(time, player);
        return;
    }

    const bool immune = infected_player == player;
    const uint32_t vehicle = hunting_player && !immune ? CALL(PED_VEHICLE, player, 0) : 0;
    const float alert_range = !due(time, scream_until) ? 90.0f :  // V2.61: grito del gritón
                              !due(time, noise_until) ? 70.0f :  // V2.60: reparando hace ruido
                              local_limit == URBAN_LIMIT && vehicle &&
                              CALL(ENTITY_SPEED, vehicle) > lsz_float(12.0f) ? 64.0f : 33.0f;
    const unsigned existing = infection_count;
    unsigned pursuit_count = 0;
    for (unsigned i = 0; i < existing; ++i) pursuit_count += infected[i].pursuit;
    bool civilian_found = false;
    uint32_t anchor = 0;
    const unsigned budget = local_limit == URBAN_LIMIT ? 60 : 40;
    const unsigned scan_limit = immune || existing < budget ? existing : budget;
    unsigned growls = 0;  // V2.62: como mucho dos gruñidos por vuelta, que no suenen todos a la vez
    for (unsigned scanned = 0; scanned < scan_limit; ++scanned) {
        Infection *entry = &infected[(scan_cursor + scanned) % existing];
        if (!entry->active || !entry->id || entry->id == player ||
            entry->recovering || bite_in_progress(entry->id)) continue;
        const uint32_t ped = entry->id;
        if (pepito_holding(ped)) continue;  // V2.61: Pepito espera en su borde
        if (entry->variant == ZV_VOLANTE && volante_busy(ped, player)) continue;
        const bool city_group = entry->group != 0;
        const bool current_group = city_group && entry->group == urban_wave.id;
        if (!immune && current_group && !urban_wave.alerted && close_to(ped, player, alert_range)) {
            urban_wave.alerted = true;
            lsz_show(whispers_text);
        }
        const bool keeps_civilian = !city_group || ped % 3u == 0 || immune;
        const uint32_t civilian = keeps_civilian ? find_civilian(ped, player, entry->target) : 0;
        civilian_found |= civilian != 0;
        if (!anchor) anchor = ped;
        if (civilian && infection_room() && close_to(ped, civilian, 2.0f)) {
            begin_bite(time, ped, civilian, player);
            if (bite_in_progress(ped)) {
                entry->task_assigned = false;
                continue;
            }
        }
        const bool alert = entry->loner ? close_to(ped, player, 40.0f) :
                           !city_group || (current_group && urban_wave.alerted) ||
                           close_to(ped, player, alert_range);
        const bool pursue_player = !immune && (entry->pursuit ||
                                  (hunting_player && alert && (!civilian || ped % 3u != 0)));
        if (!immune && hunting_player && alert) griton_scream(time, entry, player);
        if (growls < 2 && entry->variant != ZV_GRITON && world_random(4) == 0) {
            const unsigned volume = zombie_volume(ped, player);
            static const unsigned char growl_sounds[] = { LSZ_FX_GRUNIDO_1, LSZ_FX_GRUNIDO_2, LSZ_FX_GEMIDO };
            const unsigned first = world_random(3);
            for (unsigned k = 0; volume && k < 3; ++k) {
                if (lsz_effect_play(growl_sounds[(first + k) % 3], volume)) {  // si falta uno, suena otro
                    ++growls;
                    break;
                }
            }
        }
        if (pursue_player && ped % 3u != 0 && !entry->pursuit && !entry->story && pursuit_count < PURSUERS) {
            entry->pursuit = true;
            entry->last_position = VECTOR(LSZ_GET_COORDS, ped, 1);
            ++pursuit_count;
        }
        uint32_t target = pursue_player ? (vehicle ? vehicle : player) : civilian;
        // El solitario que aún está lejos camina despacio hacia el jugador (o su vehículo).
        if (!target && entry->loner && hunting_player && !immune) target = vehicle ? vehicle : player;
        if (target != entry->target || !entry->task_assigned || due(time, entry->next_task)) {
            const bool lunges = target != entry->target || !entry->task_assigned;  // V2.62: no en cada refresco
            entry->target = target;
            entry->task_assigned = true;
            entry->next_task = time + (city_group ? 8500u : 3500u);
            if (pursue_player && !vehicle && !scene_cinematic &&
                (entry->variant != ZV_VELOCISTA || close_to(ped, player, 2.6f))) {
                if (lunges && close_to(ped, player, 8.0f)) zombie_sound(LSZ_FX_ATAQUE, ped, player);  // V2.62: se lanza
                (void)CALL(TASK_COMBAT, ped, player, 0, 16);
                (void)CALL(KEEP_TASK, ped, 1);
            } else {
                walk_toward(ped, target, chase_speed(entry));  // V2.61: el velocista llega corriendo
            }
        }
        if (pursue_player && vehicle && !scene_cinematic) hit_window(time, ped, vehicle, entry->variant == ZV_GORDITO);
    }
    scan_cursor = (scan_cursor + scan_limit) % existing;
    if (civilian_found || !anchor) {
        quiet_ticks = 0;
    } else if (!wave_remaining && infection_count < REPLACEMENT_WAVE &&
               near_sandy(player) && close_to(anchor, player, 65.0f) &&
               ++quiet_ticks >= 3) {
        fill_local_civilians(anchor, player);
        quiet_ticks = 0;
    }
}

static uint32_t active_target(void)
{
    for (unsigned i = 0; i < infection_count; ++i) {
        if (infected[i].active && infected[i].id) return infected[i].id;
    }
    return 0;
}

static void fight(uint32_t time, uint32_t player, uint32_t target)
{
    const uint32_t cop = UINT32_C(0x5E3DA4A4);
    const uint32_t military = UINT32_C(0xB3F3EE34);
    if (!target) return;
    if (!requested_units) {
        (void)CALL(LSZ_REQUEST_MODEL, cop);
        (void)CALL(LSZ_REQUEST_MODEL, military);
        requested_units = true;
    }
    if (responder_spawned < RESPONDER_COUNT && time - (withdraw_at - 125000) < 15000) {
        const uint32_t model = (responder_spawned & 1u) ? military : cop;
        if (CALL(LSZ_MODEL_LOADED, model)) {
            const float side = (responder_spawned & 1u) ? 6.0f : -6.0f;
            const LszVector position = VECTOR(LSZ_WAYPOINT_OFFSET, player, lsz_float(side),
                                              lsz_float(-24.0f), 0);
            uint32_t ground;
            if (CALL(GROUND_HEIGHT, position.x, position.y, position.z,
                     (uint32_t)(uintptr_t)&ground, 0)) {
                const uint32_t unit = CALL(CREATE_PED, (responder_spawned & 1u) ? 29u : 6u, model,
                                           position.x, position.y, ground, 0, 0, 0);
                if (unit) {
                    responders[responder_spawned++] = unit;
                    (void)CALL(GIVE_WEAPON, unit, UINT32_C(0x1B06D571), 30, 0, 1);
                    (void)CALL(TASK_COMBAT, unit, target, 0, 16);
                    if (responder_spawned == 1) lsz_show(response_text);
                }
            }
        }
    }

}

static void withdraw(uint32_t player)
{
    for (unsigned i = 0; i < responder_spawned; ++i) {
        uint32_t unit = responders[i];
        if (unit && CALL(LSZ_EXISTS, unit)) {
            if (!CALL(LSZ_DEAD, unit, 0)) (void)CALL(FLEE_PED, unit, player, lsz_float(300.0f),
                                                    25000, 0, 0);
            (void)CALL(PED_AS_NO_LONGER_NEEDED, (uint32_t)(uintptr_t)&unit);
        }
    }
    if (requested_units) {
        (void)CALL(LSZ_RELEASE_MODEL, UINT32_C(0x5E3DA4A4));
        (void)CALL(LSZ_RELEASE_MODEL, UINT32_C(0xB3F3EE34));
    }
    withdrew = true;
    lsz_show(withdraw_text);
}

static bool word_at(const char *text, const char *word, unsigned remaining)
{
    for (; *word; ++word, ++text, --remaining) {
        if (!remaining || *text != *word) return false;
    }
    return true;
}

static bool highway(uint32_t vehicle)
{
    const LszVector pos = VECTOR(LSZ_GET_COORDS, vehicle, 1);
    uint32_t street = 0, crossing = 0;
    (void)CALL(STREET_NAME, pos.x, pos.y, pos.z, (uint32_t)(uintptr_t)&street,
               (uint32_t)(uintptr_t)&crossing);
    if (!street) return false;
    const char *label = (const char *)(uintptr_t)CALL(STREET_LABEL, street);
    if (!label) return false;
    for (unsigned i = 0; i < 60 && label[i]; ++i) {
        if (word_at(label + i, "Fwy", 60 - i) || word_at(label + i, "Hwy", 60 - i) ||
            word_at(label + i, "Freeway", 60 - i) || word_at(label + i, "Highway", 60 - i) ||
            word_at(label + i, "Autopista", 60 - i)) return true;
    }
    return false;
}

static void manage_traffic(uint32_t time, uint32_t player)
{
    for (unsigned i = 0; i < sizeof(leaving_drivers) / sizeof(*leaving_drivers); ++i) {
        const uint32_t driver = leaving_drivers[i];
        if (!driver) continue;
        if (!CALL(LSZ_EXISTS, driver)) leaving_drivers[i] = 0;
        else if (!CALL(LSZ_PED_IN_VEHICLE, driver, 0)) {
            (void)CALL(FLEE_PED, driver, player, lsz_float(180.0f), 15000, 0, 0);
            leaving_drivers[i] = 0;
        }
    }
    uint32_t list[NEARBY + 1];
    const unsigned count = nearby(player, &list);
    for (unsigned i = 1; i <= count; ++i) {
        const uint32_t driver = list[i];
        if (!driver || !CALL(LSZ_EXISTS, driver) || CALL(PED_IS_PLAYER, driver) ||
            CALL(LSZ_MISSION_ENTITY, driver) || is_response(CALL(LSZ_PED_MODEL, driver)) ||
            !CALL(LSZ_PED_IN_VEHICLE, driver, 0)) continue;
        bool seen = false;
        for (unsigned j = 0; j < sizeof(road_drivers) / sizeof(*road_drivers); ++j) {
            if (road_drivers[j] == driver) seen = true;
        }
        if (seen) continue;
        const uint32_t car = CALL(PED_VEHICLE, driver, 0);
        if (!car || CALL(LSZ_MISSION_ENTITY, car) || CALL(VEHICLE_DRIVER, car, UINT32_MAX) != driver) {
            continue;
        }
        const unsigned index = road_cursor++ % (sizeof(road_drivers) / sizeof(*road_drivers));
        if (volante_driver(time, driver, car, player)) {  // V2.61: conductor infectado que embiste
            road_drivers[index] = driver;
            break;
        }
        if (highway(car) && CALL(ENTITY_SPEED, car) < lsz_float(1.8f) && road_actions % 4 == 0) {
            (void)CALL(LEAVE_VEHICLE, driver, car, 0);
            leaving_drivers[index] = driver;
        } else {
            // V2.34: solo 1 de cada 3 conductores es un superviviente loco (unos 160 km/h, agresividad y
            // habilidad al máximo, adelanta por donde sea); los demás abandonan el vehículo y huyen.
            if (driver % 3u == 0) {
                (void)CALL(SET_DRIVER_AGGRESSIVENESS, driver, lsz_float(1.0f));
                (void)CALL(SET_DRIVER_ABILITY, driver, lsz_float(1.0f));
                (void)CALL(DRIVE_WANDER, driver, car, lsz_float(45.0f), 786468);
            } else {
                (void)CALL(LEAVE_VEHICLE, driver, car, 0);
                leaving_drivers[index] = driver;
            }
        }
        road_drivers[index] = driver;
        ++road_actions;
        break;
    }
}

static void stop_static(void)
{
    if (radio_sound < 0) return;
    (void)CALL(STOP_SOUND, (uint32_t)radio_sound);
    (void)CALL(RELEASE_SOUND_ID, (uint32_t)radio_sound);
    radio_sound = -1;
}

static void update_radio(uint32_t time, uint32_t player)
{
    uint32_t vehicle = CALL(PED_VEHICLE, player, 0);
    if (vehicle && (!CALL(LSZ_PED_IN_VEHICLE, player, 1) || !CALL(LSZ_EXISTS, vehicle))) vehicle = 0;
    if (vehicle != radio_candidate) {
        radio_candidate = vehicle;
        radio_changed_at = time;
    }
    if (time - radio_changed_at < 600u) return;
    if (vehicle != radio_vehicle) {
        stop_static();
        radio_vehicle = vehicle;
        radio_on = radio_wheel_down = false;
        radio_retry = time;
    }
    if (!vehicle) return;
    const bool wheel = CALL(CONTROL_PRESSED, 0, 85) != 0;
    const uint32_t station = CALL0(RADIO_STATION_INDEX);
    if ((int32_t)station >= 0 && station < 255) {
        radio_on = true;
        last_radio_station = station;
        (void)CALL(SET_VEHICLE_RADIO, vehicle, string_argument("OFF"));
    } else if (radio_wheel_down && !wheel) {
        radio_on = false;
    }
    radio_wheel_down = wheel;
    if (!radio_on) {
        stop_static();
        return;
    }
    if (radio_sound >= 0 && !CALL(SOUND_FINISHED, (uint32_t)radio_sound)) return;
    if (!due(time, radio_retry)) return;
    stop_static();
    radio_retry = time + 1000;
    radio_sound = (int32_t)CALL0(GET_SOUND_ID);
    if (radio_sound >= 0) {
        (void)CALL(PLAY_FRONTEND_SOUND, (uint32_t)radio_sound, string_argument("HUD_Static_Loop"), 0, 1);
    }
}

/* Servicios de emergencia del juego (1-14): patrullas, helicópteros, bomberos, SWAT, ambulancias, motos,
 * bloqueos, pandillas, barcos y ejército. En el apocalipsis no viene nadie a recoger a los muertos. */
static void set_emergency_dispatch(uint32_t enabled)
{
    for (uint32_t service = 1; service < 15; ++service) (void)CALL(ENABLE_DISPATCH_SERVICE, service, enabled);
}

static void suppress_police(uint32_t player)
{
    const uint32_t index = CALL0(PLAYER_ID);
    if (!police_suppressed) {
        original_wanted_max = CALL0(GET_WANTED_MAX);
        (void)CALL(SET_WANTED_MAX, 0);
        (void)CALL(SET_RANDOM_COPS, 0);
        (void)CALL(SET_SCENARIO_COPS, 0);
        (void)CALL(SET_ROAD_COPS, 0);
        set_emergency_dispatch(0);
        police_player = UINT32_MAX;
        police_suppressed = true;
    }
    if (police_player != player) {
        (void)CALL(SET_PLAYER_DISPATCH, index, 0);
        (void)CALL(POLICE_IGNORE_PLAYER, index, 1);
        police_player = player;
    }
    (void)CALL(CLEAR_WANTED, index);
}

static bool tracked_responder(uint32_t ped)
{
    for (unsigned n = 0; n < responder_spawned; ++n) {
        if (responders[n] == ped) return true;
    }
    return false;
}

static void disperse_cops(uint32_t player)
{
    uint32_t list[NEARBY + 1];
    const unsigned count = nearby(player, &list);
    for (unsigned i = 1; i <= count; ++i) {
        const uint32_t ped = list[i];
        if (ped && CALL(LSZ_EXISTS, ped) && !CALL(LSZ_DEAD, ped, 0) &&
            !CALL(LSZ_MISSION_ENTITY, ped) && !tracked_responder(ped) &&
            is_response(CALL(LSZ_PED_MODEL, ped))) {
            if (CALL(LSZ_PED_IN_VEHICLE, ped, 0)) {
                const uint32_t vehicle = CALL(PED_VEHICLE, ped, 0);
                if (vehicle) (void)CALL(LEAVE_VEHICLE, ped, vehicle, 0);
            } else {
                (void)CALL(FLEE_PED, ped, player, lsz_float(220.0f), 20000, 0, 0);
            }
        }
    }
}

static void release_car_model(void)
{
    if (!parked_model) return;
    (void)CALL(LSZ_RELEASE_MODEL, parked_model);
    parked_model = 0;
}

/* V2.34: cada auto abandonado queda distinto. 0-1 puertas abiertas, 2-3 sin puertas, 4 sin capó y maletero
 * abierto, 5-6 chatarra (ventanas rotas, llantas pinchadas, motor humeando), 7-9 estrellado (frente destrozado
 * y humo; colocado fuera de la carretera, ladeado, o dentro del agua si hay un río o lago al lado). */
enum { WRECK_CRASHED = 7, WRECK_KINDS = 10 };

static void wreck_vehicle(uint32_t car, unsigned kind)
{
    (void)CALL(SET_VEHICLE_DIRT_LEVEL, car, lsz_float(kind >= 5 ? 15.0f : 9.0f));
    switch (kind) {
    case 0: case 1:
        for (unsigned door = 0; door < 4; ++door) {
            if (world_random(3)) (void)CALL(SET_VEHICLE_DOOR_OPEN, car, door, 0, 1);
        }
        break;
    case 2: case 3:
        for (unsigned door = 0; door < 4; ++door) {
            if (world_random(2)) (void)CALL(SET_VEHICLE_DOOR_BROKEN, car, door, 1);
        }
        (void)CALL(SET_VEHICLE_DOOR_OPEN, car, 0, 0, 1);
        break;
    case 4:
        (void)CALL(SET_VEHICLE_DOOR_BROKEN, car, 4, 1);
        (void)CALL(SET_VEHICLE_DOOR_OPEN, car, 5, 0, 1);
        break;
    case 5: case 6:
        for (unsigned window = 0; window < 4; ++window) (void)CALL(SMASH_VEHICLE_WINDOW, car, window);
        for (unsigned tyre = 0; tyre < 4; ++tyre) {
            if (world_random(2)) (void)CALL(SET_VEHICLE_TYRE_BURST, car, tyre, 1, lsz_float(1000.0f));
        }
        if (world_random(2)) (void)CALL(SET_VEHICLE_DOOR_BROKEN, car, 4, 1);
        (void)CALL(SET_VEHICLE_ENGINE_HEALTH, car, lsz_float(300.0f));
        break;
    default:
        (void)CALL(SET_VEHICLE_DAMAGE, car, 0, lsz_float(1.6f), lsz_float(0.2f),
                   lsz_float(1000.0f), lsz_float(250.0f), 1);
        (void)CALL(SET_VEHICLE_DAMAGE, car, lsz_float(-0.5f), lsz_float(1.2f), lsz_float(0.4f),
                   lsz_float(700.0f), lsz_float(180.0f), 1);
        (void)CALL(SMASH_VEHICLE_WINDOW, car, 0);
        (void)CALL(SET_VEHICLE_DOOR_OPEN, car, 0, 0, 1);
        (void)CALL(SET_VEHICLE_ENGINE_HEALTH, car, lsz_float(220.0f));
        break;
    }
}

/* Sitio para un auto estrellado: a un lado de la carretera, fuera del asfalto. Si ahí hay agua, dentro. */
static bool crash_site(uint32_t player, unsigned candidate, LszVector *at, uint32_t *ground, bool *in_water)
{
    static const float sides[] = {-14.0f, 15.0f, -22.0f, 21.0f, -12.0f, 13.0f};
    static const float ahead[] = {-48.0f, -60.0f, 70.0f, 82.0f, -75.0f, 64.0f};
    *at = VECTOR(LSZ_WAYPOINT_OFFSET, player, lsz_float(sides[candidate]), lsz_float(ahead[candidate]),
                 lsz_float(5.0f));
    uint32_t water = 0;
    *in_water = CALL(GET_WATER_HEIGHT, at->x, at->y, at->z, (uintptr_t)&water) != 0;
    if (*in_water) {
        *ground = water;
        return true;
    }
    if (!CALL(GROUND_HEIGHT, at->x, at->y, at->z, (uintptr_t)ground, 0)) return false;
    return !CALL(IS_POINT_ON_ROAD, at->x, at->y, *ground, 0);
}

static void abandoned_cars(uint32_t time, uint32_t player)
{
    if (!due(time, next_abandoned)) return;
    next_abandoned = time + 1200;
    unsigned slot = ABANDONED_MAX, present = 0;
    for (unsigned i = 0; i < ABANDONED_MAX; ++i) {
        uint32_t car = abandoned[i];
        if (car && !CALL(LSZ_EXISTS, car)) {
            lsz_trace_event("abandonado: el juego borro el auto %08X", (unsigned)car);
            abandoned[i] = 0;
        } else if (car && !close_to(player, car, 190.0f)) {
            lsz_trace_event("abandonado: se suelta el auto %08X (a mas de 190 m)", (unsigned)car);
            (void)CALL(RELEASE_VEHICLE, (uintptr_t)&car);
            abandoned[i] = 0;
        }
        if (abandoned[i]) ++present;
        else if (slot == ABANDONED_MAX) slot = i;
    }

    // V2.34: muchos en la ciudad, pocos en las afueras y casi ninguno en el campo abierto.
    const bool city = in_los_santos(player);
    const bool on_highway = highway(player);
    const LszVector here = VECTOR(LSZ_GET_COORDS, player, 1);
    const bool on_road = CALL(IS_POINT_ON_ROAD, here.x, here.y, here.z, 0) != 0;
    const unsigned limit = city ? 22 : on_highway ? 3 : on_road ? 2 : 1;
    if (present >= limit || slot == ABANDONED_MAX) {
        release_car_model();
        next_abandoned = time + 5500;
        return;
    }
    // Ciudad: los 7 de siempre, autobuses, camiones y chatarra oxidada. Fuera: pickups, furgonetas y chatarra.
    static const uint32_t city_models[] = {
        UINT32_C(0x94204d89), UINT32_C(0xa7ede74d), UINT32_C(0x6210cbb0), UINT32_C(0x98171bd3),
        UINT32_C(0xfefd644f), UINT32_C(0x809aa4cb), UINT32_C(0x02e19879),
        UINT32_C(0xd577c962) /* bus */, UINT32_C(0x84718d34) /* coach */, UINT32_C(0x35ed670b) /* mule */,
        UINT32_C(0x7a61b330) /* benson */, UINT32_C(0x7de35e7d) /* pounder */,
        UINT32_C(0x8fc3aadc) /* emperor2 */, UINT32_C(0x690a4153) /* tornado3 */,
        UINT32_C(0x86cf7cdd) /* tornado4 */, UINT32_C(0x1f3766e3) /* voodoo2 */,
    };
    static const uint32_t rural_models[] = {
        UINT32_C(0xfefd644f) /* bison */, UINT32_C(0xdc434e51) /* sadler */, UINT32_C(0xb802dd46) /* rebel */,
        UINT32_C(0xd83c13ce) /* ratloader */, UINT32_C(0xaa699bb6) /* bodhi2 */, UINT32_C(0xb1d80e06) /* surfer2 */,
        UINT32_C(0x8fc3aadc) /* emperor2 */, UINT32_C(0x690a4153) /* tornado3 */,
    };
    if (!parked_model) {
        const uint32_t model = city ? city_models[world_random(sizeof city_models / sizeof *city_models)]
                                    : rural_models[world_random(sizeof rural_models / sizeof *rural_models)];
        if (!CALL(VEHICLE_MODEL_VALID, model)) return;
        parked_model = model;
        parked_since = time;
        (void)CALL(LSZ_REQUEST_MODEL, model);
        return;
    }
    if (time - parked_since > 7000u) {
        release_car_model();
        return;
    }
    if (!CALL(LSZ_MODEL_LOADED, parked_model)) return;

    const unsigned kind = world_random(WRECK_KINDS);
    const unsigned candidate = abandoned_cursor++ % 6u;
    LszVector at;
    uint32_t ground = 0, heading = CALL(ENTITY_HEADING, player);
    bool in_water = false;
    if (kind >= WRECK_CRASHED) {
        if (!crash_site(player, candidate, &at, &ground, &in_water)) return;
        static const float crash_headings[] = {35.0f, 80.0f, 145.0f, 200.0f, 260.0f, 320.0f};
        heading = lsz_float(crash_headings[world_random(6)]);
    } else {
        static const float distances[] = {-42.0f, -55.0f, -69.0f, 68.0f, 85.0f, -80.0f};
        static const float shoulders[] = {-4.0f, 4.0f, -8.0f, 8.0f, 2.0f, -2.0f};
        at = VECTOR(LSZ_WAYPOINT_OFFSET, player, lsz_float(shoulders[candidate]),
                    lsz_float(distances[candidate]), lsz_float(5.0f));
        if (!CALL(GROUND_HEIGHT, at.x, at.y, at.z, (uintptr_t)&ground, 0) ||
            !CALL(IS_POINT_ON_ROAD, at.x, at.y, ground, 0)) {
            if (!CALL(CLOSEST_ROAD_NODE, at.x, at.y, at.z, (uintptr_t)&at,
                      (uintptr_t)&heading, 1, lsz_float(3.0f), 0)) return;
            const uint32_t near = lsz_float(30.0f), far = lsz_float(118.0f);
            if (CALL(LSZ_ENTITY_AT_COORD, player, at.x, at.y, at.z, near, near, near, 0, 1, 0) ||
                !CALL(LSZ_ENTITY_AT_COORD, player, at.x, at.y, at.z, far, far, far, 0, 1, 0)) return;
            ground = at.z;
        }
    }
    if (CALL(IS_SPHERE_VISIBLE, at.x, at.y, ground, lsz_float(5.0f)) ||
        CALL(VEHICLE_NEAR_POINT, at.x, at.y, ground, lsz_float(8.0f))) return;
    const uint32_t model = parked_model;
    const uint32_t car = CALL(CREATE_VEHICLE, model, at.x, at.y, ground, heading, 0, 0);
    release_car_model();
    if (!car) return;
    abandoned[slot] = car;
    if (!in_water) (void)CALL(PLACE_VEHICLE, car);
    (void)CALL(SET_VEHICLE_ENGINE, car, 0, 1, 1);
    (void)CALL(SET_VEHICLE_LOCKS, car, 1);
    (void)CALL(SET_VEHICLE_RADIO, car, string_argument("OFF"));
    wreck_vehicle(car, kind);
    lsz_trace_event("abandonado: modelo %08X, tipo %u%s", (unsigned)model, kind,
                    in_water ? ", en el agua" : "");
    next_abandoned = time + (city ? 2500u : on_highway ? 6000u : on_road ? 9000u : 16000u);
}

static void stray_zombie(uint32_t time, uint32_t player)
{
    if (!seeded || wave_remaining || urban_wave.remaining || !infection_room() ||
        !due(time, next_stray) || (physical_count < 2 && near_sandy(player)) ||
        local_infected_at_least(player, 26)) return;
    const bool rural = local_limit != URBAN_LIMIT;
    // V2.34: en el campo salen más solitarios (cada 6,5 s), pero lejos (110-150 m), y caminan hacia ti.
    next_stray = time + (rural ? (hunting_player ? 6500u : 12000u) : (hunting_player ? 11000u : 19500u));
    if (!load_civilians()) {
        next_stray = time + 3500;
        return;
    }
    uint32_t ped;
    if (rural) {
        static const float far_back[] = {-110.0f, -125.0f, -140.0f, -150.0f, 115.0f, 135.0f};
        static const float far_side[] = {-35.0f, 30.0f, -15.0f, 40.0f, -40.0f, 20.0f};
        const unsigned pick = wave_spawn_slot++ % 6u;
        const LszVector position = VECTOR(LSZ_WAYPOINT_OFFSET, player, lsz_float(far_side[pick]),
                                          lsz_float(far_back[pick]), lsz_float(2.0f));
        ped = spawn_at(position, true, horde_model(false));
    } else {
        ped = spawn_zombie(player, wave_spawn_slot++ % 8u);
    }
    release_civilian_model();
    if (ped) {
        add_infection(ped, time, 0, true, true, false);
        infected[infection_count - 1].loner = rural;
    }
}

/* V2.46: la horda que sale detrás del camión cisterna de Trevor (escape.c). Va directa a por el jugador. */
bool lsz_phase_chaser(uint32_t time, uint32_t anchor, uint32_t player, float side, float back)
{
    if (!infection_room() || !load_civilians()) return false;
    const LszVector position = VECTOR(LSZ_WAYPOINT_OFFSET, anchor, lsz_float(side), lsz_float(back), lsz_float(2.0f));
    const uint32_t ped = spawn_at(position, false, CIVILIAN_MODEL);
    if (!ped) return false;
    add_infection(ped, time, player, true, true, false);
    lsz_trace_event("huida: zombi %08X sale al camino", (unsigned)ped);
    return true;
}

/* V2.49: convierte en zombi a alguien que ya existe (Tracey en la pista), si no lo es ya. */
bool lsz_phase_infect(uint32_t time, uint32_t ped, uint32_t player)
{
    if (!ped) return false;
    if (tracked(ped)) return true;
    if (!infection_room()) return false;
    add_infection(ped, time, player, true, false, false);
    lsz_trace_event("huida: %08X ahora es zombi", (unsigned)ped);
    return true;
}

static void civilian_runner(uint32_t time, uint32_t player)
{
    uint32_t list[NEARBY + 1];
    const unsigned count = nearby(player, &list);
    const uint32_t threat = active_target();
    if (!threat) return;
    for (unsigned i = 1; i <= count; ++i) {
        const uint32_t pedestrian = list[i];
        if (!susceptible(pedestrian, player) || pedestrian % 5u != 0 ||
            pedestrian == local_civilians[0] || pedestrian == local_civilians[1] ||
            !close_to(pedestrian, threat, 45.0f)) continue;
        bool seen = false;
        for (unsigned n = 0; n < 8; ++n) seen |= recent_runners[n] == pedestrian;
        if (seen) continue;
        recent_runners[runner_cursor++ % 8u] = pedestrian;
        (void)CALL(FLEE_PED, pedestrian, threat, lsz_float(75.0f), 14000, 0, 0);
        return;
    }
    if (!due(time, next_runner) || !close_to(player, threat, 80.0f) || wave_remaining || urban_wave.remaining ||
        (spawned_runner && CALL(LSZ_EXISTS, spawned_runner) && !CALL(LSZ_DEAD, spawned_runner, 0))) return;
    if (!load_civilians()) return;
    next_runner = time + 45000;
    spawned_runner = spawn_civilian(player, wave_spawn_slot++ % 8u, true);
    release_civilian_model();
    if (spawned_runner) {
        (void)CALL(FLEE_PED, spawned_runner, threat, lsz_float(75.0f), 14000, 0, 0);
        uint32_t runner = spawned_runner;
        (void)CALL(PED_AS_NO_LONGER_NEEDED, (uintptr_t)&runner);
    }
}

static void dismiss_construction_workers(uint32_t player)
{
    uint32_t list[NEARBY + 1];
    const unsigned count = nearby(player, &list);
    for (unsigned i = 1; i <= count; ++i) {
        const uint32_t ped = list[i];
        if (!ped || ped == player || !CALL(LSZ_EXISTS, ped) ||
            CALL(LSZ_MISSION_ENTITY, ped) || tracked(ped)) continue;
        for (unsigned j = 0; j < sizeof(construction_scenarios) / sizeof(*construction_scenarios); ++j) {
            if (CALL(PED_USING_SCENARIO, ped, string_argument(construction_scenarios[j]))) {
                (void)CALL(FLEE_PED, ped, player, lsz_float(120.0f), 15000, 0, 0);
                break;
            }
        }
    }
}

bool lsz_phase_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
    return exact_code(SET_VEHICLE_DOOR_OPEN, 0x1f83c511) && exact_code(SET_VEHICLE_DOOR_BROKEN, 0x0decc6fe) &&
           exact_code(SET_VEHICLE_TYRE_BURST, 0xc12de5c8) && exact_code(SET_VEHICLE_DIRT_LEVEL, 0x7d4d31fc) &&
           exact_code(SET_VEHICLE_ENGINE_HEALTH, 0xccf0021e) && exact_code(SET_VEHICLE_DAMAGE, 0x9834cd8b) &&
           exact_code(GET_WATER_HEIGHT, 0x5349b7b5) && exact_code(SET_DRIVER_AGGRESSIVENESS, 0xa43eef28) &&
           exact_code(SET_DRIVER_ABILITY, 0xd124830d) && exact_code(SET_ENTITY_HEADING, 0xeb141917) &&
           exact_code(SET_ALTERNATE_ANIM, 0x1ca5e8ea) && exact_code(CLEAR_ALTERNATE_ANIM, 0x9cd00c2f) &&
           exact_code(BLOCK_PED_EVENTS, 0xc128253b) &&
           exact_code(SET_FLEE_ATTRIBUTES, 0x65f06118) &&
           exact_code(DISABLE_PLAYER_FIRE, 0xfb5761ef) &&
           exact_code(DISABLE_PLAYER_CONTROL, 0x9c06c745) &&
           exact_code(PLAYER_MOVE_RATE, 0xa1f16b14) &&
           exact_code(PED_RAGDOLL_STATE, 0x61692fa9) &&
           exact_code(REQUEST_ANIM_DICT, 0x0eb91ee4) && exact_code(ANIM_DICT_LOADED, 0xfa8ffa22) &&
           exact_code(REMOVE_ANIM_DICT, 0x3309cc46) && exact_code(PLAY_PED_ANIM, 0x98070f66) &&
           exact_code(FACE_ENTITY, 0xdcb7d39f) &&
           exact_code(RESET_WALK_STYLE, 0x34cb77c6) && exact_code(ENTITY_IS_PED, 0x4f5dad53) && exact_code(TASK_GO_TO_ENTITY, 0x05300ad1) &&
           exact_code(TASK_WANDER_STANDARD, 0x10c44e95) &&
           exact_code(IS_VEHICLE_WINDOW_INTACT, 0x915915c0) &&
           exact_code(SMASH_VEHICLE_WINDOW, 0x2a7c1194) &&
           exact_code(IS_SPHERE_VISIBLE, 0x02edbdb8) &&
           exact_code(CLEAR_WANTED, 0xb47a9b93) &&
           exact_code(SET_WANTED_MAX, 0xeeff63cc) &&
           exact_code(GET_WANTED_MAX, 0xa26a1164) &&
           exact_code(POLICE_IGNORE_PLAYER, 0x75ba11e6) &&
           exact_code(SET_PLAYER_DISPATCH, 0x2306cbb0) &&
           exact_code(ENABLE_DISPATCH_SERVICE, 0x322203fa) &&
           exact_code(ENABLE_DISPATCH_SERVICE + 0x20, 0x575c4936) &&
           exact_code(GET_SOUND_ID, 0x959122b9) &&
           exact_code(RELEASE_SOUND_ID, 0x6f48981e) &&
           exact_code(PLAY_FRONTEND_SOUND, 0x70a9d813) &&
           exact_code(STOP_SOUND, 0xa94ded27) &&
           exact_code(SOUND_FINISHED, 0xeeb4eea4) &&
           exact_code(RADIO_STATION_INDEX, 0xe3f668a6) &&
           exact_code(RESTORE_RADIO_INDEX, 0x9d11c582) &&
           exact_code(SET_VEHICLE_RADIO, 0xa5b766a1) &&
           exact_code(CONTROL_PRESSED, 0x915915c0) &&
           exact_code(VEHICLE_MODEL_VALID, 0x005d75ff) &&
           exact_code(IS_POINT_ON_ROAD, 0x1f3a5b4f) &&
           exact_code(CLOSEST_ROAD_NODE, 0xef9114b6) &&
           exact_code(VEHICLE_NEAR_POINT, 0x48934313) &&
           exact_code(CREATE_VEHICLE, 0x0f3d3bd5) &&
           exact_code(PLACE_VEHICLE, 0x3deec2d7) &&
           exact_code(RELEASE_VEHICLE, 0xf528a907) &&
           exact_code(SET_VEHICLE_ENGINE, 0x1c9f88fa) &&
           exact_code(SET_VEHICLE_LOCKS, 0x0a46ee5e) &&
           exact_code(SET_PED_MAX_HEALTH, 0x02f07ac6) && exact_code(SET_ENTITY_HEALTH, 0x42c9c1d0) &&
           exact_code(GET_ENTITY_HEALTH, 0x77717403) && exact_code(SET_PED_ARMOUR, 0x91a91291) &&
           exact_code(SET_PED_CRITICAL_HITS, 0x762d158c) && exact_code(SET_PED_RAGDOLL_FROM_PLAYER, 0x7186a9b1) &&
           exact_code(SET_PED_TO_RAGDOLL, 0x1d80ea59) && exact_code(GET_CLOCK_HOURS, 0x9b505a3f) &&
           exact_code(TASK_VEHICLE_MISSION_PED_TARGET, 0x0cbd1134) &&
           exact_code(SET_ENTITY_INVINCIBLE, 0xcb7cef18) && exact_code(PLAY_PAIN, 0x86ebe137) &&
           exact_code(SET_ENTITY_COORDS, 0xa33a2dea) && exact_code(GET_PED_LAST_DAMAGE_BONE, 0x915915c0) &&
           exact_code(CLEAR_PED_LAST_DAMAGE_BONE, 0x2f9c73df);
}

static void apply_world(void)
{
    for (unsigned i = 0; i < sizeof(construction_scenarios) / sizeof(*construction_scenarios); ++i) {
        const uint32_t arg = string_argument(construction_scenarios[i]);
        if (CALL(CONSTRUCTION_SCENARIO_ON, arg)) {
            (void)CALL(SET_CONSTRUCTION_SCENARIO, arg, 0);
            muted_scenarios |= 1u << i;
        }
    }
    world_applied = true;
}

void lsz_phase_reset(void)
{
    scene_cinematic = scene_escape = false;
    scene_shield(0);
    infection_count = physical_count = roaming_reserve = 0;
    clips_requested = original_clips_ready = false;
    infected_player = next_player_exit = next_player_style = 0;
    for (unsigned i = 0; i < BITE_SLOTS; ++i) bites[i].attacker = 0;
    for (unsigned i = 0; i < sizeof(story_cases) / sizeof(*story_cases); ++i) {
        story_cases[i].exposed = story_cases[i].styled = story_cases[i].converted = false;
        story_cases[i].original_motion = false;
        story_cases[i].actor = 0;
    }
    responder_spawned = 0;
    scan_cursor = 0;
    local_civilians[0] = local_civilians[1] = 0;
    quiet_ticks = wave_remaining = wave_spawn_slot = 0;
    local_limit = RURAL_LIMIT;
    urban_wave.remaining = urban_wave.id = 0;
    hunting_player = civilian_model_requested = window_hit_started = response_started = false;
    noise_until = 0;
    variants_reset();
    seeded = false;
    radio_sound = -1;
    radio_vehicle = radio_retry = radio_candidate = radio_changed_at = 0;
    radio_on = radio_wheel_down = false;
    parked_model = abandoned_cursor = runner_cursor = spawned_runner = 0;
    for (unsigned i = 0; i < 8; ++i) recent_runners[i] = 0;
    for (unsigned i = 0; i < ABANDONED_MAX; ++i) abandoned[i] = 0;
    withdrew = false;
    requested_units = false;
    world_applied = false;
    police_suppressed = false;
    muted_scenarios = 0;
    road_cursor = 0;
    road_actions = 0;
    for (unsigned i = 0; i < sizeof(road_drivers) / sizeof(*road_drivers); ++i) {
        road_drivers[i] = 0;
        leaving_drivers[i] = 0;
    }
}

void lsz_phase_begin(uint32_t time)
{
    urban_wave.random = time ^ UINT32_C(0x9e3779b9);
    if (!urban_wave.random) urban_wave.random = 1;
    urban_wave.next_wave = time + 60000;
    next_abandoned = next_stray = next_police_scan = time;
    next_runner = next_regional_wave = time + 150000;
    next_regional_growth = time + 50000;
    seed_at = time + 45000;
    next_spread = seed_at;
    request_infection_clips();
    (void)CALL(REQUEST_ANIM_SET, string_argument(unsteady_walk));
}

void lsz_phase_update(uint32_t time, uint32_t player, bool full_tick)
{
    LSZ_STEP("fase: densidades");
    (void)CALL(SET_PED_DENSITY, 0);
    (void)CALL(SET_SCENARIO_DENSITY, 0, 0);
    (void)CALL(SET_VEHICLE_DENSITY, lsz_float(0.18f));
    (void)CALL(SET_RANDOM_VEHICLE_DENSITY, lsz_float(0.16f));
    (void)CALL(SET_PARKED_DENSITY, lsz_float(0.08f));
    LSZ_STEP("fase: restringir jugador infectado");
    restrict_infected_player(time, player, full_tick);
    if (player) pace_variants(player, hunting_player && infected_player != player);  // V2.61: cada fotograma
    if (!full_tick || !player) return;
    lsz_effects_prepare();  // V2.62: carga los sonidos de los zombis la primera vez (en el hilo del audio)
    LSZ_STEP("fase: policia");
    suppress_police(player);
    LSZ_STEP("fase: radio");
    update_radio(time, player);
    if (time - next_police_scan >= 1500u) {
        next_police_scan = time;
        set_emergency_dispatch(0); /* por si una misión del juego los vuelve a encender */
        disperse_cops(player);
    }
    if (!due(time, seed_at)) return;
    LSZ_STEP("fase: autos abandonados");
    abandoned_cars(time, player);
    if (!seeded && !near_sandy(player) && time - seed_at < 45000u) return;

    const bool work_due = due(time, next_spread);
    if (work_due || urban_wave.remaining) local_limit = in_los_santos(player) ? URBAN_LIMIT : RURAL_LIMIT;
    LSZ_STEP("fase: clips de infeccion");
    request_infection_clips();
    original_clips_ready = CALL(ANIM_DICT_LOADED, string_argument(LSZ_ZOMBIE_ANIM_DICTIONARY)) != 0;
    scene_shield(player);
    LSZ_STEP("fase: mordidas");
    update_bites(time, player);
    LSZ_STEP("fase: transformaciones");
    update_transformations(time, player);
    if (work_due) { LSZ_STEP("fase: contagio"); spread(time, player); }
    if (!seeded) return;
    LSZ_STEP("fase: oleada urbana");
    spawn_urban_wave(time, player);
    LSZ_STEP("fase: pepito");
    update_pepito(time, player);
    LSZ_STEP("fase: refuerzos");
    if (work_due && !withdrew) {
        if (!response_started && time - first_case_at >= 45000u && active_target()) {
            response_started = true;
            withdraw_at = time + 125000;
        }
        if (response_started) {
            if (due(time, withdraw_at)) withdraw(player);
            else fight(time, player, active_target());
        }
    }
    if (!world_applied) { LSZ_STEP("fase: aplicar mundo"); apply_world(); }
    if (work_due) {
        LSZ_STEP("fase: obreros, trafico, corredores");
        dismiss_construction_workers(player);
        manage_traffic(time, player);
        if (hunting_player) civilian_runner(time, player);
        stray_zombie(time, player);
    }
}

void lsz_phase_pause(void)
{
    lsz_trace_event("fase: pausa (se limpian tareas y animaciones de los infectados)");
    scene_cinematic = false;
    scene_shield(0);
    infected_player = 0;
    for (unsigned i = 0; i < infection_count; ++i) {
        Infection *entry = &infected[i];
        if (entry->id && entry->active && CALL(LSZ_EXISTS, entry->id)) {
            (void)CALL(BLOCK_PED_EVENTS, entry->id, 0);
            if (entry->original_motion) clear_original_motion(entry->id);
            entry->original_motion = entry->styled = entry->task_assigned = false;
        }
    }
    for (unsigned i = 0; i < BITE_SLOTS; ++i) bites[i].attacker = 0;
    if (clips_requested) {
        for (unsigned i = 0; i < sizeof(clip_dicts) / sizeof(*clip_dicts); ++i) {
            (void)CALL(REMOVE_ANIM_DICT, string_argument(clip_dicts[i]));
        }
        if (original_clips_ready) {
            (void)CALL(REMOVE_ANIM_DICT, string_argument(LSZ_ZOMBIE_ANIM_DICTIONARY));
        }
        clips_requested = original_clips_ready = false;
    }
    for (unsigned i = 0; i < sizeof(story_cases) / sizeof(*story_cases); ++i) {
        StoryInfection *entry = &story_cases[i];
        if (entry->styled && entry->actor && CALL(LSZ_EXISTS, entry->actor)) {
            if (entry->original_motion) clear_original_motion(entry->actor);
            else (void)CALL(RESET_WALK_STYLE, entry->actor, lsz_float(0.4f));
        }
        entry->styled = entry->original_motion = false;
    }
    release_civilian_model();
    variants_pause();
    release_car_model();
    if (radio_vehicle && radio_on && CALL(LSZ_EXISTS, radio_vehicle)) {
        (void)CALL(RESTORE_RADIO_INDEX, last_radio_station);
    }
    stop_static();
    radio_on = radio_wheel_down = false;
    radio_vehicle = radio_candidate = radio_changed_at = 0;
    if (police_suppressed) {
        (void)CALL(SET_RANDOM_COPS, 1);
        (void)CALL(SET_SCENARIO_COPS, 1);
        (void)CALL(SET_ROAD_COPS, 1);
        set_emergency_dispatch(1);
        const uint32_t index = CALL0(PLAYER_ID);
        (void)CALL(SET_PLAYER_DISPATCH, index, 1);
        (void)CALL(POLICE_IGNORE_PLAYER, index, 0);
        (void)CALL(SET_WANTED_MAX, original_wanted_max);
        police_suppressed = false;
    }
    for (unsigned i = 0; i < sizeof(construction_scenarios) / sizeof(*construction_scenarios); ++i) {
        if (muted_scenarios & (1u << i)) {
            (void)CALL(SET_CONSTRUCTION_SCENARIO, string_argument(construction_scenarios[i]), 1);
        }
    }
    muted_scenarios = 0;
    world_applied = false;
}
