#define _GNU_SOURCE
#include "../phase_one.h"

#include <assert.h>
#include <stdarg.h>
#include <pthread.h>
#include <stdio.h>
#include <sys/mman.h>
#include <string.h>

/* V2.62: el reproductor de efectos no existe en la prueba; se cuentan los pedidos. */
#include "../travel_audio.h"
static unsigned effect_requests[LSZ_FX_COUNT];
void lsz_effects_prepare(void) {}
bool lsz_effect_play(unsigned effect, unsigned volume)
{
    assert(effect < LSZ_FX_COUNT && volume && volume <= 256);
    ++effect_requests[effect];
    return true;
}

#define SCENARIO_ENABLED UINT32_C(0x82E0A380)
#define SET_SCENARIO UINT32_C(0x82E0A3C0)
#define ENTITY_IS_PED UINT32_C(0x82D77A10)
#define REQUEST_ANIM_DICT UINT32_C(0x82DB6118)
#define SET_ALTERNATE_ANIM UINT32_C(0x82DD3920)
#define CLEAR_ALTERNATE_ANIM UINT32_C(0x82DD3950)
#define ANIM_DICT_LOADED UINT32_C(0x82DB6128)
#define PLAY_PED_ANIM UINT32_C(0x82DE62B0)
#define ANIM_LOADED UINT32_C(0x82DDD7E8)
#define WALK_STYLE UINT32_C(0x82DD3790)
#define RESET_WALK_STYLE UINT32_C(0x82DD37A8)
#define PED_HUMAN UINT32_C(0x82DD1858)
#define TASK_COMBAT UINT32_C(0x82DE6A58)
#define CREATE_PED UINT32_C(0x82DAE978)
#define SET_COPS UINT32_C(0x82DAEEF8)
#define FLEE_PED UINT32_C(0x82DE6060)
#define GROUND_HEIGHT UINT32_C(0x82D667D8)
#define TASK_GO_TO_ENTITY UINT32_C(0x82E01670)
#define ENTITY_AT_ENTITY UINT32_C(0x82D77B20)
#define PED_VEHICLE UINT32_C(0x82DD1898)
#define WINDOW_INTACT UINT32_C(0x82DF68C0)
#define SMASH_WINDOW UINT32_C(0x82DF4BF0)
#define IS_VISIBLE UINT32_C(0x82D59718)
#define GET_WANTED_MAX UINT32_C(0x82DB1968)
#define SET_WANTED_MAX UINT32_C(0x82DB1140)
#define CLEAR_WANTED UINT32_C(0x82DB0FE0)
#define POLICE_IGNORE UINT32_C(0x82DB1178)
#define ENABLE_DISPATCH UINT32_C(0x82D67FF0)
#define GET_STATION UINT32_C(0x82D549A0)
#define RESTORE_STATION UINT32_C(0x82D54B98)
#define SET_VEHICLE_RADIO UINT32_C(0x82D6CEA8)
#define GET_SOUND UINT32_C(0x82D545F8)
#define PLAY_SOUND UINT32_C(0x82D54688)
#define STOP_SOUND UINT32_C(0x82D54730)
#define RELEASE_SOUND UINT32_C(0x82D54638)
#define MODEL_VALID UINT32_C(0x82DB5FC8)
#define ON_ROAD UINT32_C(0x82DC1290)
#define CREATE_VEHICLE UINT32_C(0x82E06618)
#define SET_ENGINE UINT32_C(0x82DF5820)
#define SET_DENSITY UINT32_C(0x82DAEAF8)
#define BLOCK_PED_EVENTS UINT32_C(0x82DFEB50)
#define PLAYER_RAGDOLL UINT32_C(0x82DD41E0)
#define PLAYER_MOVE_RATE UINT32_C(0x82DD6168)
#define DISABLE_FIRE UINT32_C(0x82DB2988)
#define DISABLE_CONTROL UINT32_C(0x82DAD120)
#define LEAVE_VEHICLE UINT32_C(0x82DE5F10)
#define VEH_DENSITY UINT32_C(0x82DB9388)
#define ENTITY_SPEED UINT32_C(0x82D777F8)

static unsigned entered_combat, spawned, fled, scenario_off, scenario_on, cops_off, cops_on;
static unsigned first_seeds, civilian_spawns, civil_chases, player_chases, vehicle_chases, windows;
static unsigned spawn_failures;
static unsigned heavy_paces, runner_paces, runner_chases, heavy_spawns, armored_spawns;
/* V2.61: variantes. model_of guarda el modelo de cada zombi creado; ledge simula un paso elevado. */
#define SET_MAX_HEALTH UINT32_C(0x82DD32D8)
#define SET_HEALTH UINT32_C(0x82D78408)
#define GET_HEALTH UINT32_C(0x82D77520)
#define LAST_BONE UINT32_C(0x82DD1DC8)
#define TO_RAGDOLL UINT32_C(0x82DD4150)
#define INVINCIBLE UINT32_C(0x82D78418)
#define TELEPORT UINT32_C(0x82D78380)
#define CLOCK_HOURS UINT32_C(0x82D5A6D8)
#define WAYPOINT_OFFSET UINT32_C(0x82D77658)
static uint32_t model_of[256];
static uint32_t damage_bone, clock_hour;
static bool ledge;
static float ledge_deck = 52.0f, player_y;
static unsigned armored_ready, armored_heals, armored_kills, kills, ragdolls, teleports, pepito_hits;
static int invincible_state;
static uint32_t teleport_y, pepito_ped;
static unsigned spider_texts, scream_texts;
static bool runner_far;
#define FACE UINT32_C(0x82DE64D8)
static bool city, urban_zone, fast_traffic, driving, contact, visible, civilian_target_after_threshold, ignore;
static unsigned urban_alerts, urban_positions;
static uint32_t urban_x[100], urban_y[100];
static uint32_t station = 255, wanted_max = 5;
static unsigned dispatch_state = 0x7FFEu, dispatch_bad; /* el juego empieza con los 14 servicios encendidos */
static unsigned wanted_cleared, playing, stopped, released, cars, density_calls, traffic_calls;
static bool road_ready;
static unsigned wrecked_windows, dirt_calls, crash_damage;
#define DIRT_LEVEL UINT32_C(0x82DF5788)
#define VEHICLE_DAMAGE UINT32_C(0x82DF6430)
static uint32_t last_civil_source, last_civil_target;
enum { PLAYER = 1, VEHICLE = 1000, MAX_FAKE_PEDS = 256 };
static bool alive[MAX_FAKE_PEDS], dead[MAX_FAKE_PEDS], window_broken[4];
static uint32_t unload_candidate;
static bool story_mode, travel_far;
static unsigned pursuits_returned, player_styled, denise_styled, resets;
static unsigned fire_blocks, throttle_blocks, enter_blocks, forced_exits, move_updates, protected_peds;
static uint32_t fallen;
static bool custom_bank;
static unsigned dict_requests, alternate[3], alternate_cleared;
static uint32_t custom_name;
static unsigned attacker_clips, victim_clips, transition_clips, player_upper_body;
enum { DENISE = 23 };

uint32_t lsz_native(uint32_t entry, const uint32_t *args, unsigned count)
{
    switch (entry) {
    case BLOCK_PED_EVENTS:
        assert(count == 2);
        if (args[1]) ++protected_peds;
        return 0;
    case PLAYER_RAGDOLL: return args[0] == fallen;
    case DISABLE_FIRE:
        assert(args[1] == 1);
        return ++fire_blocks;
    case DISABLE_CONTROL:
        if (args[1] == 71) ++throttle_blocks;
        if (args[1] == 23) ++enter_blocks;
        return 0;
    case LEAVE_VEHICLE:
        if (args[0] == PLAYER) ++forced_exits;
        return 0;
    case PLAYER_MOVE_RATE:
        if (args[0] != PLAYER) {  // V2.61: ritmo de gorditos (0,78) y velocistas (1,12)
            assert(args[1] == lsz_float(0.78f) || args[1] == lsz_float(1.12f));
            if (args[1] == lsz_float(0.78f)) ++heavy_paces; else ++runner_paces;
            return 0;
        }
        assert(args[1] < lsz_float(1.0f));
        return ++move_updates;
    case GET_WANTED_MAX: return wanted_max;
    case SET_WANTED_MAX: return wanted_max = args[0];
    case CLEAR_WANTED: return ++wanted_cleared;
    case ENABLE_DISPATCH:
        if (args[0] < 1 || args[0] > 14) ++dispatch_bad;
        else if (args[1]) dispatch_state |= 1u << args[0];
        else dispatch_state &= ~(1u << args[0]);
        return 0;
    case POLICE_IGNORE: return ignore = args[1] != 0;
    case GET_STATION: return station;
    case RESTORE_STATION: return station = args[0];
    case SET_VEHICLE_RADIO:
        if (args[0] == VEHICLE) station = 255;
        return 0;
    case GET_SOUND: return 67;
    case PLAY_SOUND:
        assert(args[0] == 67);
        return ++playing;
    case STOP_SOUND: assert(args[0] == 67); return ++stopped;
    case RELEASE_SOUND: assert(args[0] == 67); return ++released;
    case MODEL_VALID: return road_ready;
    case ON_ROAD: return road_ready;
    case CREATE_VEHICLE:
        assert(count == 7 && !args[5] && !args[6]);
        return 1100 + cars++;
    case SET_ENGINE:
        assert(args[0] >= 1100 && !args[1]);
        return 0;
    case SET_DENSITY:
        assert(!args[0]);
        return ++density_calls;
    case VEH_DENSITY:
        assert(args[0] == lsz_float(0.18f));
        return ++traffic_calls;
    case LSZ_PED_NEARBY: {
        assert(count == 3);
        uint32_t *list = (uint32_t *)(uintptr_t)args[1];
        assert(list[0] == 20);
        unsigned n = 0;
        for (uint32_t i = 2; i < MAX_FAKE_PEDS && n < 20; ++i) {
            if (alive[i] && args[0] != i) list[++n] = i;
        }
        return n;
    }
    case LSZ_ENTITY_AT_COORD:
        if (args[4] == lsz_float(2200.0f) && args[5] == lsz_float(1650.0f)) return urban_zone;
        if (args[4] == lsz_float(125.0f)) return 1;
        if (args[4] == lsz_float(24.0f)) return 0;
        if (travel_far && args[4] == lsz_float(260.0f)) return 0;
        if (travel_far && args[4] == lsz_float(650.0f)) return 1;
        return args[1] == (city ? lsz_float(253.0f) : lsz_float(1710.2f));
    case FACE:
        if (args[2] == 4000) pepito_ped = args[0];
        return 0;
    case ENTITY_AT_ENTITY:
        if (args[2] == lsz_float(2.6f) && runner_far) return 0;
        if (args[2] == lsz_float(2.0f)) return contact;
        if (args[2] == lsz_float(33.0f)) return 0;
        if (args[2] == lsz_float(64.0f)) return fast_traffic;
        return 1;
    case LSZ_MODEL_LOADED:
    case PED_HUMAN:
    case SCENARIO_ENABLED:
        return 1;
    case ENTITY_IS_PED: return args[0] < MAX_FAKE_PEDS;
    case LSZ_EXISTS:
        return args[0] == PLAYER || args[0] == VEHICLE || (args[0] >= 1100 && args[0] < 1100 + cars) ||
               (args[0] < MAX_FAKE_PEDS && alive[args[0]]);
    case LSZ_DEAD: return args[0] < MAX_FAKE_PEDS && dead[args[0]];
    case LSZ_PED_MODEL:
        if (story_mode && args[0] == PLAYER) return UINT32_C(0x9B22DBAF);
        if (story_mode && args[0] == DENISE) return UINT32_C(0x820B33BD);
        if (args[0] < MAX_FAKE_PEDS && model_of[args[0]]) return model_of[args[0]];
        return 0x55;
    case CLOCK_HOURS: return clock_hour;
    case SET_MAX_HEALTH: return 0;
    case SET_HEALTH:
        if (args[1] == 1100) ++armored_ready;
        if (!args[1]) {
            ++kills;
            if (args[0] < MAX_FAKE_PEDS && model_of[args[0]] == UINT32_C(0x5E3DA4A4)) ++armored_kills;
            if (args[0] < MAX_FAKE_PEDS) dead[args[0]] = true;
        }
        return 0;
    case GET_HEALTH:
        if (args[0] < MAX_FAKE_PEDS && (model_of[args[0]] == UINT32_C(0x5E3DA4A4) ||
                                        model_of[args[0]] == UINT32_C(0xB144F9B9)) && damage_bone) return 900;
        return 1100;
    case LAST_BONE:
        *(uint32_t *)(uintptr_t)args[1] = damage_bone;
        if (damage_bone != 31086) ++armored_heals;
        return damage_bone != 0;
    case TO_RAGDOLL:
        assert(count == 7);
        return ++ragdolls;
    case INVINCIBLE:
        invincible_state = (int)args[1];
        return 0;
    case TELEPORT:
        assert(count == 8);
        teleport_y = args[2];
        return ++teleports;
    case ANIM_LOADED: return story_mode;
    case REQUEST_ANIM_DICT:
        if (++dict_requests % 4u == 0) custom_name = args[0];
        return 0;
    case ANIM_DICT_LOADED: return args[0] != custom_name || custom_bank;
    case SET_ALTERNATE_ANIM:
        assert(count == 6 && args[1] < 3 && args[2] == custom_name && custom_bank);
        return ++alternate[args[1]];
    case CLEAR_ALTERNATE_ANIM:
        assert(count == 3 && args[1] < 3);
        return ++alternate_cleared;
    case PLAY_PED_ANIM:
        assert(count == 11 && args[5] >= 1 && args[5] <= 1650);
        if (args[0] == PLAYER) {
            assert(args[6] == 48);
            ++player_upper_body;
        }
        if (args[5] == 1050) ++attacker_clips;
        else if (args[5] == 920) ++victim_clips;
        else ++transition_clips;
        return 0;
    case WALK_STYLE:
        if (args[0] == PLAYER) ++player_styled;
        if (args[0] == DENISE) ++denise_styled;
        return 0;
    case RESET_WALK_STYLE:
        if (args[0] == PLAYER || args[0] == DENISE) ++resets;
        return 0;
    case PED_VEHICLE: return driving ? VEHICLE : 0;
    case LSZ_PED_IN_VEHICLE: return args[0] == PLAYER && driving;
    case ENTITY_SPEED: return lsz_float(fast_traffic ? 18.0f : 0.0f);
    case TASK_GO_TO_ENTITY:
        assert(count == 7);
        if (args[1] == PLAYER) {  // V2.61: solo el velocista va corriendo hacia el jugador
            assert(args[4] == lsz_float(3.0f));
            ++runner_chases;
            return 0;
        }
        if (args[1] == VEHICLE) ++vehicle_chases;
        else {
            assert(args[1] != PLAYER && alive[args[1]]);
            last_civil_source = args[0];
            last_civil_target = args[1];
            ++civil_chases;
            civilian_target_after_threshold |= player_chases != 0 || vehicle_chases != 0;
        }
        return 0;
    case TASK_COMBAT:
        assert(count == 4);
        if (args[1] == PLAYER) {
            ++player_chases;
            if (args[0] % 3 != 0) unload_candidate = args[0];
        } else ++entered_combat;
        return 0;
    case IS_VISIBLE: return visible;
    case WINDOW_INTACT:
        assert(args[0] == VEHICLE && args[1] < 4);
        return !window_broken[args[1]];
    case DIRT_LEVEL:
        assert(args[0] >= 1100 && args[0] < 1100 + cars);
        return ++dirt_calls;
    case VEHICLE_DAMAGE:
        if (args[0] == VEHICLE) {  // V2.61: la abolladura de Pepito
            assert(count == 7);
            return 0;
        }
        assert(count == 7 && args[0] >= 1100 && args[0] < 1100 + cars);
        return ++crash_damage;
    case SMASH_WINDOW:
        if (args[0] >= 1100 && args[0] < 1100 + cars) return ++wrecked_windows;  // autos abandonados (V2.34)
        assert(args[0] == VEHICLE && args[1] < 4 && !window_broken[args[1]]);
        window_broken[args[1]] = true;
        return ++windows;
    case GROUND_HEIGHT: {
        float y, height = 39.0f;
        memcpy(&y, &args[1], sizeof(y));
        if (ledge && y >= 90.0f && y <= 104.0f) height = ledge_deck;  // el paso elevado, 90-104 m adelante
        *(uint32_t *)(uintptr_t)args[3] = lsz_float(height);
        return 1;
    }
    case CREATE_PED:
        assert(count == 8 && !args[6] && !args[7]);
        if (args[0] == 4) {
            if (args[1] == UINT32_C(0x61D201B3) || args[1] == UINT32_C(0xFAB48BCB) ||
                args[1] == UINT32_C(0x38BAD33B)) ++heavy_spawns;  // V2.61: gorditos
            else if (args[1] == UINT32_C(0x5E3DA4A4) || args[1] == UINT32_C(0xB144F9B9)) ++armored_spawns;
            else assert(args[1] == UINT32_C(0x6c9b2849));
            if (spawn_failures) { --spawn_failures; return 0; }
            if (urban_zone) {
                assert(urban_positions < 100);
                assert(args[2] >= lsz_float(106.0f) && args[2] <= lsz_float(133.0f));
                assert(args[3] >= lsz_float(-1037.0f) && args[3] <= lsz_float(-1064.0f));
                for (unsigned i = 0; i < urban_positions; ++i) {
                    assert(urban_x[i] != args[2] || urban_y[i] != args[3]);
                }
                urban_x[urban_positions] = args[2];
                urban_y[urban_positions++] = args[3];
            }
            const uint32_t ped = 30 + civilian_spawns++;
            assert(ped < MAX_FAKE_PEDS);
            alive[ped] = true;
            model_of[ped] = args[1];
            return ped;
        }
        assert(args[0] == 6 || args[0] == 29);
        alive[10 + spawned] = true;
        return 10 + spawned++;
    case FLEE_PED:
        ++fled;
        return 0;
    case SET_COPS:
        if (args[0]) ++cops_on; else ++cops_off;
        return 0;
    case SET_SCENARIO:
        if (args[1]) ++scenario_on; else ++scenario_off;
        return 0;
    default:
        return 0;
    }
}

LszVector lsz_vector_native(uint32_t entry, const uint32_t *args, unsigned count)
{
    (void)count;
    if (ledge && entry == WAYPOINT_OFFSET) return (LszVector){args[1], args[2], args[3]};  // el carro en el origen
    if (ledge) return (LszVector){0, lsz_float(player_y), lsz_float(40.0f)};
    if (urban_zone) return (LszVector){lsz_float(120.0f), lsz_float(-1050.0f), lsz_float(39.0f)};
    return (LszVector){0x44d5c666, 0x454b8000, 0x42246666};
}

static unsigned damage_hits;
void lsz_damage_hit(uint32_t car, unsigned part, unsigned amount)
{
    (void)car;
    if (part == 0 || part == 13 || part == 15) {  // V2.61: Pepito cae sobre el motor/capó o el techo
        assert(amount > 0);
        ++pepito_hits;
        return;
    }
    assert(part >= 9 && part <= 12 && amount > 0);
    ++damage_hits;
}

void lsz_show(const uint16_t *message)
{
    assert(message);
    static const uint16_t spider[] = u"Los Santos Zombi: sobrevivio a la caida";
    static const uint16_t scream[] = u"Los Santos Zombi: un griton llamo a la horda";
    if (!memcmp(message, spider, sizeof(spider))) ++spider_texts;
    if (!memcmp(message, scream, sizeof(scream))) ++scream_texts;
    static const uint16_t whisper[] = u"Los Santos Zombi: se oyen murmullos cerca";
    for (unsigned i = 0; i < sizeof(whisper) / sizeof(*whisper); ++i) {
        if (message[i] != whisper[i]) return;
    }
    ++urban_alerts;
}
void xsdk_plugin_log(const char *format, ...)
{
    assert(format);
    char line[512];  // V2.62: el mod pasa sus líneas ya formadas (lsz_log); se mira el texto final
    va_list args;
    va_start(args, format);
    (void)vsnprintf(line, sizeof line, format, args);
    va_end(args);
    if (strstr(line, "primer infectado siguiendo")) ++first_seeds;
    if (strstr(line, "perseguidores alcanzaron")) ++pursuits_returned;
}
static void tick(uint32_t time)
{
    lsz_phase_update(time, PLAYER, true);
    lsz_phase_update(time + 300, PLAYER, true);
    lsz_phase_update(time + 700, PLAYER, true);
}

static void *run(void *arg)
{
    (void)arg;
    lsz_phase_reset();
    lsz_phase_begin(1000);
    tick(1001);
    assert(cops_off == 1 && wanted_max == 0 && ignore && wanted_cleared >= 1);
    assert(dispatch_state == 0 && !dispatch_bad);
    driving = true;
    station = 5;
    tick(2100);
    assert(playing == 1 && station == 255);
    driving = false;
    lsz_phase_update(3300, PLAYER, true);
    lsz_phase_update(3899, PLAYER, true);
    assert(!stopped && !released);
    lsz_phase_update(3900, PLAYER, true);
    assert(stopped == 1 && released == 1);
    lsz_phase_update(45999, PLAYER, true);
    assert(!civilian_spawns && !first_seeds);
    spawn_failures = 1;
    tick(46000);
    assert(civilian_spawns == 1 && !first_seeds);
    tick(49500);
    assert(civilian_spawns == 2 && first_seeds == 1 && civil_chases == 1);
    assert(!player_chases && !spawned && !windows && scenario_off == 3);
    alive[last_civil_source] = false;
    tick(53000);
    assert(first_seeds == 1 && civilian_spawns == 3 && civil_chases == 2);
    assert(!player_chases && !spawned);

    // Residents can be exposed only by contact, followed by a delay.
    alive[4] = alive[5] = alive[6] = alive[7] = alive[8] = alive[9] = true;
    for (uint32_t time = 56500; time <= 91500; time += 3500) tick(time);
    assert(!player_chases && !vehicle_chases);
    contact = true;
    driving = true;
    for (uint32_t time = 95000; time <= 119500; time += 3500) tick(time);
    assert(!vehicle_chases && !windows);
    for (uint32_t time = 123000; time <= 200000 && !windows; time += 3500) tick(time);
    assert(vehicle_chases && windows == 1);
    assert(spawned == 4 && entered_combat == 4);
    driving = false;
    tick(205000);
    assert(player_chases);
    alive[19] = true;
    contact = false;
    tick(210000);
    assert(civilian_target_after_threshold);
    assert(protected_peds);
    fallen = unload_candidate;
    assert(fallen);
    tick(210300);
    fallen = 0;

    // Once the horde is established, an empty population starts a replacement wave.
    for (unsigned i = 2; i < MAX_FAKE_PEDS; ++i) {
        if (alive[i]) dead[i] = true;
    }
    const unsigned before = civilian_spawns;
    visible = true;
    tick(214000);
    assert(civilian_spawns == before);
    visible = false;
    for (uint32_t time = 218000; time <= 258000; time += 4000) tick(time);
    assert(civilian_spawns >= before + 20 && civilian_spawns <= before + 21 && first_seeds == 1);
    assert(cops_off == 1);
    city = true;
    road_ready = true;
    visible = true;
    tick(260000);
    tick(261500);
    assert(!cars && cops_off == 1 && density_calls && traffic_calls);
    visible = false;
    tick(263000);
    assert(cars == 1);
    lsz_phase_pause();
    assert(wanted_max == 5 && !ignore);
    assert(dispatch_state == 0x7FFEu && !dispatch_bad);
    assert(cops_on == 1 && scenario_on == 3);
    lsz_phase_pause();
    assert(cops_on == 1 && scenario_on == 3);

    // A living pursuer that leaves streaming range returns only after its travel delay.
    tick(266500);
    const uint32_t traveler = unload_candidate;
    assert(traveler >= 30 && alive[traveler]);
    alive[traveler] = false;
    travel_far = true;
    tick(270000);
    tick(300000);
    assert(!pursuits_returned);
    tick(330000);
    assert(pursuits_returned == 1);
    travel_far = false;

    // Story characters keep their exposure by identity, and the player keeps control.
    memset(alive, 0, sizeof(alive));
    memset(dead, 0, sizeof(dead));
    lsz_phase_reset();
    lsz_phase_begin(400000);
    city = false;
    story_mode = true;
    road_ready = false;
    alive[2] = alive[3] = alive[DENISE] = true;
    tick(445000);
    assert(first_seeds == 2 && last_civil_source == 2 && last_civil_target == 3);
    contact = true;
    const unsigned before_bites = attacker_clips;
    tick(448500);
    tick(452000);
    assert(attacker_clips > before_bites && attacker_clips == victim_clips);
    assert(!player_styled && !denise_styled);
    const unsigned before_transition = transition_clips;
    tick(471000);
    tick(473000);
    tick(474500);
    tick(476500);
    tick(479500);
    assert(transition_clips > before_transition && player_upper_body);
    assert(player_styled >= 1 && denise_styled >= 1);
    assert(fire_blocks && throttle_blocks && enter_blocks && move_updates);
    driving = true;
    tick(481000);
    assert(forced_exits == 1);
    const unsigned old_fire = fire_blocks;
    lsz_phase_update(482000, PLAYER, false);
    assert(fire_blocks == old_fire + 1);
    const unsigned old_chases = player_chases + vehicle_chases;
    driving = false;
    for (unsigned i = 4; i < 10; ++i) alive[i] = true;
    for (uint32_t time = 486500; time < 590000; time += 3500) tick(time);
    assert(player_chases + vehicle_chases == old_chases);
    lsz_phase_pause();
    assert(resets == 2 && !alternate[0] && !alternate[1] && !alternate[2]);
    custom_bank = true;
    tick(594500);
    assert(alternate[0] && alternate[0] == alternate[1] && alternate[0] == alternate[2]);
    lsz_phase_pause();
    assert(alternate_cleared >= 3 && alternate_cleared % 3 == 0);

    // Start on a seed that rolls a full 100-member group. First establish the outbreak in Sandy.
    memset(alive, 0, sizeof(alive));
    memset(dead, 0, sizeof(dead));
    city = driving = custom_bank = story_mode = false;
    contact = true;
    civilian_spawns = spawned = 0;
    lsz_phase_reset();
    lsz_phase_begin(700001);
    for (unsigned i = 2; i < 10; ++i) alive[i] = true;
    const unsigned previous_chases = player_chases;
    for (uint32_t time = 745001; time < 827000; time += 3500) tick(time);
    assert(player_chases > previous_chases);
    for (unsigned i = 2; i < MAX_FAKE_PEDS; ++i) dead[i] = alive[i];

    urban_zone = city = visible = true;
    contact = false;
    const unsigned before_urban = civilian_spawns;
    tick(829001);
    lsz_phase_update(829501, PLAYER, true);
    assert(civilian_spawns == before_urban);
    visible = false;
    spawn_failures = 8;
    const unsigned silent_chases = player_chases;
    for (uint32_t time = 830001; time < 844001; time += 100) {
        lsz_phase_update(time, PLAYER, true);
    }
    assert(civilian_spawns == before_urban + 100 && urban_positions == 100);
    assert(!urban_alerts && player_chases == silent_chases);
    driving = fast_traffic = true;
    const unsigned quiet_vehicle = vehicle_chases;
    tick(845001);
    tick(849001);
    assert(urban_alerts == 1 && vehicle_chases > quiet_vehicle);
    assert(urban_positions == 100);

    driving = fast_traffic = false;
    for (unsigned i = 2; i < MAX_FAKE_PEDS; ++i) dead[i] = alive[i];
    urban_positions = 0;
    for (uint32_t time = 857001; time < 863001; time += 100) {
        lsz_phase_update(time, PLAYER, true);
    }
    assert(urban_positions >= 18 && urban_positions <= 36 && urban_alerts == 1);
    lsz_phase_pause();
    assert(cars > 0 && dirt_calls == cars);  // V2.34: cada abandonado recibe su desgaste
    fprintf(stderr, "abandonados: %u, ventanas rotas: %u, golpes de choque: %u\n", cars, wrecked_windows, crash_damage);
    // V2.61: el acorazado. Tiros al cuerpo: se le devuelve la vida. En la cabeza: cae.
    {
        city = urban_zone = visible = driving = fast_traffic = contact = false;
        lsz_phase_reset();
        lsz_phase_begin(900000);
        memset(alive, 0, sizeof(alive));
        memset(dead, 0, sizeof(dead));
        const uint32_t cop = 200;
        alive[cop] = true;
        model_of[cop] = UINT32_C(0x5E3DA4A4);
        assert(lsz_phase_infect(900001, cop, PLAYER));
        lsz_phase_update(950000, PLAYER, true);  // seed_at + resolve: se prepara la variante
        tick(953500);
        assert(armored_ready >= 1);
        damage_bone = 24816;  // columna
        lsz_phase_update(953600, PLAYER, false);
        assert(armored_heals >= 1 && !armored_kills && !dead[cop]);
        damage_bone = 31086;  // cabeza
        lsz_phase_update(953700, PLAYER, false);
        assert(armored_kills == 1 && dead[cop]);
        damage_bone = 0;
    }
    // V2.61: Pepito. Un paso elevado 90-104 m adelante, 13 m por encima de la vía; el carro va a 18 m/s.
    {
        city = urban_zone = visible = contact = false;
        driving = fast_traffic = ledge = true;
        player_y = 0.0f;
        lsz_phase_reset();
        memset(alive, 0, sizeof(alive));
        memset(dead, 0, sizeof(dead));
        for (uint32_t ped = 201; ped <= 206; ++ped) alive[ped] = true;
        lsz_scene_commit(1000000, 201, 202);
        for (uint32_t ped = 203; ped <= 206; ++ped) assert(lsz_phase_infect(1000000, ped, PLAYER));
        uint32_t time = 1000100;
        for (; time < 1030000 && !pepito_ped; time += 100) lsz_phase_update(time, PLAYER, true);
        assert(pepito_ped && !teleports);
        const unsigned hits_before = pepito_hits;
        for (; time < 1040000 && !teleports; time += 100) {
            player_y += 1.8f;
            lsz_phase_update(time, PLAYER, true);
        }
        // Salta cuando al carro le falta lo que tarda en caer (1,6 s a 18 m/s = 29 m, más 3 m).
        assert(teleports == 1 && teleport_y == lsz_float(88.0f) && ragdolls >= 1);
        assert(player_y >= 55.0f && player_y <= 60.0f);
        assert(invincible_state == 1);  // 13 m: sobrevive
        for (uint32_t end = time + 3500; time < end; time += 100) lsz_phase_update(time, PLAYER, true);
        assert(pepito_hits > hits_before && invincible_state == 0 && !dead[pepito_ped]);

        // Desde 30 m: se revienta, salvo el 1 de cada 10 («Camila Spider-Man»).
        const uint32_t first = pepito_ped;
        pepito_ped = 0;
        ledge_deck = 69.0f;
        player_y = 0.0f;
        for (; time < 1140000 && !pepito_ped; time += 100) lsz_phase_update(time, PLAYER, true);
        assert(pepito_ped && pepito_ped != first);
        for (; time < 1150000 && teleports == 1; time += 100) {
            player_y += 1.8f;
            lsz_phase_update(time, PLAYER, true);
        }
        assert(teleports == 2);
        for (uint32_t end = time + 4500; time < end; time += 100) lsz_phase_update(time, PLAYER, true);
        assert(dead[pepito_ped] || spider_texts == 1);
        fprintf(stderr, "pepito: golpes al carro %u, segundo salto %s\n", pepito_hits,
                dead[pepito_ped] ? "murio" : "Camila Spider-Man");
        ledge = driving = fast_traffic = false;
    }
    // V2.61: de noche los velocistas llegan corriendo y el gritón llama a la horda.
    {
        clock_hour = 23;
        runner_far = true;
        lsz_phase_reset();
        memset(alive, 0, sizeof(alive));
        memset(dead, 0, sizeof(dead));
        for (uint32_t ped = 201; ped <= 206; ++ped) alive[ped] = true;
        lsz_scene_commit(1200000, 201, 202);
        for (uint32_t ped = 203; ped <= 206; ++ped) assert(lsz_phase_infect(1200000, ped, PLAYER));
        const unsigned runs_before = runner_chases;
        for (uint32_t time = 1200100; time < 1320000; time += 100) lsz_phase_update(time, PLAYER, (time / 100) % 3 == 0);
        assert(runner_chases > runs_before);
        runner_far = false;
        clock_hour = 0;
    }
    assert(scream_texts > 0);
    fprintf(stderr, "griton: %u gritos\n", scream_texts);
    // V2.62: el gritón usa sus propios gritos y la horda gruñe (con el reproductor de efectos).
    const unsigned griton_sounds = effect_requests[LSZ_FX_GRITON_1] + effect_requests[LSZ_FX_GRITON_2] +
                                   effect_requests[LSZ_FX_GRITON_3] + effect_requests[LSZ_FX_GRITON_4];
    const unsigned growl_sounds = effect_requests[LSZ_FX_GRUNIDO_1] + effect_requests[LSZ_FX_GRUNIDO_2] +
                                  effect_requests[LSZ_FX_GEMIDO];
    assert(griton_sounds == scream_texts && growl_sounds > 0);
    fprintf(stderr, "efectos: gritos %u, grunidos %u, ataques %u, muertes %u\n", griton_sounds, growl_sounds,
            effect_requests[LSZ_FX_ATAQUE], effect_requests[LSZ_FX_MUERTE]);
    fprintf(stderr, "variantes: gorditos %u, policias %u, ritmo gordito %u, ritmo velocista %u, carreras %u\n",
            heavy_spawns, armored_spawns, heavy_paces, runner_paces, runner_chases);
    puts("V2.12: brote, banco de animaciones y horda urbana de 100 con alerta y aparicion oculta: OK");
    return NULL;
}

int main(void)
{
    // Xbox natives receive 32-bit pointers. Use a low stack for the host-side fake.
    const size_t size = 1024 * 1024;
    void *stack = mmap((void *)(uintptr_t)0x21000000u, size, PROT_READ | PROT_WRITE,
                       MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
    assert(stack != MAP_FAILED && (uintptr_t)stack <= UINT32_MAX - size);
    pthread_attr_t attr;
    pthread_t thread;
    assert(!pthread_attr_init(&attr));
    assert(!pthread_attr_setstack(&attr, stack, size));
    assert(!pthread_create(&thread, &attr, run, NULL));
    assert(!pthread_join(thread, NULL));
    pthread_attr_destroy(&attr);
    munmap(stack, size);
}
