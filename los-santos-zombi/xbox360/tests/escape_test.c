/* Prueba en el PC de la «Huida de Sandy Shores» de Trevor y de Franklin (escape.c) con los natives simulados. */
#include <assert.h>
#include <stdarg.h>
#include <stdbool.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>

/* En el PC los punteros son de 64 bits: se pasan como índices de esta tabla. */
static void *pointers[256];
static unsigned pointer_count;
static uint32_t pointer_id(const void *pointer)
{
    for (unsigned i = 0; i < pointer_count; ++i) if (pointers[i] == pointer) return i + 1;
    assert(pointer_count < 256);
    pointers[pointer_count++] = (void *)pointer;
    return pointer_count;
}
#define ESCAPE_PTR(pointer) pointer_id((const void *)(pointer))
#define PTR(id) pointers[(id) - 1]

#define LSZ_ESCAPE_TEST
static bool quiet;
static void lsz_trace_event(const char *format, ...)
{
    if (quiet) return;
    va_list args;
    va_start(args, format);
    printf("  [log] ");
    vprintf(format, args);
    printf("\n");
    va_end(args);
}
#include "../escape.c"

enum { CLONE_BASE = 600 };
enum { PLAYER = 10, OWN_CAR = 20, CHOP = 30, AMANDA = 40, JIMMY = 41, TRACEY = 42,
       TRUCK = 500, TRAILER = 501, BUFFALO = 502, MULE = 503, BENSON = 504, PLANE = 505, TORNADO = 506 };
static struct {
    uint32_t model, created, blip_seq, last_velocity_target, speed_bits, next_cam, song, vehicle, chop, last_vehicle;
    int32_t trailer_health, car_health;
    bool own_buffalo_far;  // V2.62: el Buffalo propio se quedó lejos (en la ciudad)
    bool in_truck, in_own_car, attached, near_canyon, near_paleto, near_point, near_truck, near_trailer;
    bool chop_in, blockade_close, in_blockade, invincible, said_line;
    bool music, rendering, slow;
    int live_cams;
    unsigned chasers, explosions, detaches, attaches, routes, fuel, interps, leaves, aims, drives;
    bool chop_in_own;
    unsigned barks, smashed, halts, left_group, joined_group, chop_spawns, exploded_cars, fires, mules;
    /* Michael */
    uint32_t family[3], gear;
    unsigned jet_fuel, family_in_plane, family_in_car, plane_missions, doors_broken, car_damage, infected, tracey_spawns;
    bool in_plane, in_tornado, near_airfield, over_ls, at_mckenzie, in_air, engine, family_guarded, tracey_dead;
    bool said_door, said_alive;
    /* V2.50: el encuentro */
    unsigned clones, visible, frozen, speeches, clock, deleted, chop_runs;
    /* V2.51: la presentación */
    unsigned focus, titles, blacks;
    bool clear_sky, player_frozen, player_invincible;
    char text[256], objective[256], help[256], said[2048];
} game;

static uint32_t bits(float value) { return lsz_float(value); }

uint32_t lsz_native(uint32_t entry, const uint32_t *args, unsigned count)
{
    (void)count;
    switch (entry) {
    case LSZ_PED_MODEL: return args[0] == BUFFALO ? BUFFALO_MODEL : game.model;
    case LSZ_EXISTS: return args[0] != 0;
    case LSZ_DEAD:
        if (args[0] == TRACEY) return game.tracey_dead;
        return args[0] == TRAILER ? game.trailer_health <= 0 : (args[0] == BUFFALO || args[0] == PLANE) ? game.car_health <= 0 : 0;
    case LAST_VEHICLE: return game.last_vehicle;
    case STORY_PED:
        if (args[1] == TRACEY_MODEL) { ++game.tracey_spawns; game.tracey_dead = false; return TRACEY; }
        ++game.chop_spawns; assert(args[1] == CHOP_MODEL); return CHOP;
    case MEET_CLONE: assert(args[0] == PLAYER); return CLONE_BASE + ++game.clones;
    case MEET_VISIBLE: if (args[1]) ++game.visible; return 0;
    case SHOW_FOCUS: ++game.focus; return 0;
    case SHOW_WEATHER: game.clear_sky = strcmp((const char *)PTR(args[0]), "CLEAR") == 0; return 0;
    case SHOW_CLEAR_WEATHER: game.clear_sky = false; return 0;
    case SHOW_TEXT_BEGIN: ++game.titles; return 0;
    case DRAW_BOX: if (args[3] == bits(1.0f) && args[7] == 255) ++game.blacks; return 0;
    case MEET_FREEZE:
        if (args[0] == PLAYER) { game.player_frozen = args[1] != 0; return 0; }
        if (args[1]) ++game.frozen; else if (game.frozen) --game.frozen; return 0;
    case MEET_SPEECH: assert(strncmp((const char *)PTR(args[1]), "GENERIC_", 8) == 0); ++game.speeches; return 0;
    case MEET_CLOCK: game.clock = args[0]; return 0;
    case MEET_DELETE_PED: ++game.deleted; *(uint32_t *)PTR(args[0]) = 0; return 0;
    case INVINCIBLE:
        if (args[0] > CLONE_BASE) return 0;
        if (args[0] == PLAYER) { game.player_invincible = args[1] != 0; return 0; }
        if (args[0] == AMANDA || args[0] == JIMMY) { game.family_guarded = args[1] != 0; return 0; }
        assert(args[0] == CHOP); game.invincible = args[1] != 0; return 0;
    case IN_AIR: return game.in_air;
    case ENGINE_ON: if (args[0] == PLANE) game.engine = args[1] != 0; return 0;
    case PLANE_MISSION: ++game.plane_missions; return 0;
    case LANDING_GEAR: game.gear = args[1]; return 0;
    case DOOR_BROKEN: assert(args[0] == TORNADO && args[1] == 0); ++game.doors_broken; return 0;
    case CAR_DAMAGE: assert(args[0] == TORNADO); ++game.car_damage; return 0;
    case ANIM_LOADED: return 1;
    case PLAY_ANIM: ++game.barks; return 0;
    case SMASH_WINDOW: ++game.smashed; return 0;
    case HALT_CAR: ++game.halts; return 0;
    case LEAVE_GROUP: ++game.left_group; return 0;
    case JOIN_GROUP: ++game.joined_group; return 0;
    case EXPLODE_VEHICLE: if (args[0] == MULE || args[0] == BENSON) ++game.exploded_cars; return 0;
    case ENTITY_FIRE: ++game.fires; return 0;
    case ENTITY_COORDS_SET: if (args[0] == CHOP) game.chop_in = false; return 0;
    case LSZ_MODEL_LOADED: return 1;
    case ROAD_NODE: {
        LszVector *node = PTR(args[3]);
        node->x = args[0]; node->y = args[1]; node->z = args[2];
        *(uint32_t *)PTR(args[4]) = bits(90.0f);
        return 1;
    }
    case CREATE_CAR:
        ++game.created;
        if (args[0] == MULE_MODEL) ++game.mules;
        return args[0] == PHANTOM_MODEL ? TRUCK : args[0] == TANKER_MODEL ? TRAILER : args[0] == BUFFALO_MODEL ? BUFFALO
             : args[0] == MULE_MODEL ? MULE : args[0] == SHAMAL_MODEL ? PLANE : args[0] == TORNADO_MODEL ? TORNADO : BENSON;
    case ATTACH_TO_TRAILER: ++game.attaches; game.attached = true; return 0;
    case DETACH_TRAILER: ++game.detaches; game.attached = false; return 0;
    case TRAILER_ATTACHED: return game.attached;
    case PED_IN_CAR:
        if (args[0] == AMANDA || args[0] == JIMMY) return 0;  // en la prueba se cuentan al meterlos
        if (args[0] == PLAYER && args[1] == PLANE) return game.in_plane;
        if (args[0] == PLAYER && args[1] == TORNADO) return game.in_tornado;
        if (args[1] == OWN_CAR) return args[0] == PLAYER ? game.in_own_car : args[0] == CHOP && game.chop_in_own;
        return (args[0] == CHOP ? game.chop_in : game.in_truck) && args[1] == game.vehicle;
    case LSZ_PED_IN_VEHICLE:
        return args[0] == CHOP ? game.chop_in : game.in_truck || game.in_own_car || game.in_plane || game.in_tornado;
    case CAR_OF_PED:
        if (args[0] == CHOP) return game.chop_in ? game.vehicle : 0;
        if (args[0] != PLAYER) return 0;
        return game.in_plane ? PLANE : game.in_tornado ? TORNADO : game.in_truck ? game.vehicle : game.in_own_car ? OWN_CAR : 0;
    case PUT_IN_CAR:
        if (args[0] == AMANDA || args[0] == JIMMY) {
            if (args[1] == PLANE) { assert(args[2] >= 1); ++game.family_in_plane; }
            else ++game.family_in_car;
            return 0;
        }
        if (args[0] == CHOP && args[1] == OWN_CAR) { assert(args[2] == 0); game.chop_in_own = true; return 0; }
        assert(args[1] == game.vehicle);
        if (args[0] == CHOP) { assert(args[2] == 0); game.chop_in = true; return 0; }
        game.in_truck = true; game.in_own_car = false; return 0;
    case ENTER_CAR: return 0;  // en la prueba nadie sube solo: lo mete la toma siguiente
    case LEAVE_CAR:
        ++game.leaves;
        if (args[0] == CHOP) game.chop_in = false;
        else if (args[0] != PLAYER) {}
        else if (args[1] == PLANE) game.in_plane = false;
        else if (args[1] == game.vehicle) game.in_truck = false;
        else game.in_own_car = false;
        return 0;
    case AIM_AT: ++game.aims; return 0;
    case DRIVE_TO: ++game.drives; return 0;
    case ENTITY_HEALTH: return (uint32_t)(args[0] == BUFFALO ? game.car_health : game.trailer_health);
    case SET_HEALTH:
        if (args[0] == BUFFALO) game.car_health = (int32_t)args[1];
        else game.trailer_health = (int32_t)args[1];
        return 0;
    case ENTITY_SPEED: return game.speed_bits;
    case SET_VELOCITY: game.last_velocity_target = args[0]; return 0;
    case ADD_EXPLOSION: ++game.explosions; return 0;
    case BLIP_FOR_ENTITY: case BLIP_FOR_COORD: return 900 + ++game.blip_seq;
    case BLIP_ROUTE: game.routes += args[1]; return 0;
    case BLIP_REMOVE: *(uint32_t *)PTR(args[0]) = 0; return 0;
    case RELEASE_CAR: *(uint32_t *)PTR(args[0]) = 0; return 0;
    case NEW_CAM: ++game.live_cams; return 700 + ++game.next_cam;
    case CAM_DESTROY: --game.live_cams; return 0;
    case CAM_RENDER: game.rendering = args[0] != 0; return 0;
    case CAM_INTERP: ++game.interps; return 0;
    case TIME_SCALE: game.slow = args[0] != bits(1.0f); return 0;
    case LSZ_ENTITY_AT_COORD:
        if (args[1] == escape.paleto.x && args[2] == escape.paleto.y) return game.near_paleto;
        if (args[1] == escape.canyon.x && args[2] == escape.canyon.y) return game.near_canyon;
        if (args[1] == escape.truck_point.x && args[2] == escape.truck_point.y) return game.near_point;
        if (args[1] == escape.blockade.x && args[2] == escape.blockade.y)
            return args[4] == bits((float)BLOCKADE_SPAWN_RANGE) ? game.blockade_close : game.in_blockade;
        if (args[1] == bits(airfield_guess.x) && args[2] == bits(airfield_guess.y)) return game.near_airfield;
        if (args[1] == bits(los_santos_guess.x) && args[2] == bits(los_santos_guess.y)) return game.over_ls;
        if (args[1] == bits(mckenzie_guess.x) && args[2] == bits(mckenzie_guess.y)) return game.at_mckenzie;
        if (args[0] == CHOP) return 1;  // Chop está junto al Buffalo
        if (args[4] == bits((float)OWN_BUFFALO_RANGE)) return !game.own_buffalo_far;
        return args[0] == PLAYER ? game.near_truck : game.near_trailer;
    case TEXT_ADD:
        strncpy(game.text, (const char *)PTR(args[0]), sizeof game.text - 1);
        if (strlen(game.said) + strlen(game.text) + 2 < sizeof game.said) {
            strcat(game.said, game.text);
            strcat(game.said, "\n");
        }
        if (strstr(game.text, "Tu me vas a matar, perro")) game.said_line = true;
        if (strstr(game.text, "Claro. Sin puerta.")) game.said_door = true;
        if (strstr(game.text, "seguimos vivos")) game.said_alive = true;
        return 0;
    case TEXT_END: memcpy(game.objective, game.text, sizeof game.objective); return 0;
    case HELP_FINISH: memcpy(game.help, game.text, sizeof game.help); return 0;
    default: return 0;
    }
}

LszVector lsz_vector_native(uint32_t entry, const uint32_t *args, unsigned count)
{
    (void)entry; (void)args; (void)count;
    return (LszVector){bits(1.0f), bits(20.0f), 0};
}

bool lsz_phase_chaser(uint32_t time, uint32_t anchor, uint32_t player, float side, float back)
{
    (void)time; (void)side; (void)back;
    assert(anchor && player == PLAYER);
    ++game.chasers;
    return true;
}

static bool scene_cinematic_seen, scene_escape_seen;
void lsz_phase_scene(bool cinematic, bool escape_running)
{
    scene_cinematic_seen = cinematic;
    scene_escape_seen = escape_running;
}

bool lsz_phase_infect(uint32_t time, uint32_t ped, uint32_t player)
{
    (void)time;
    assert(ped == TRACEY && player == PLAYER);
    ++game.infected;
    return true;
}

void lsz_fuel_set(uint32_t car, unsigned percent)
{
    assert(car == TRUCK || car == BUFFALO || car == PLANE || car == TORNADO);
    if (car == PLANE) game.jet_fuel = percent;
    else game.fuel = percent;
}
void lsz_travel_audio_set(bool playing) { game.music = playing; }
void lsz_travel_audio_song(unsigned song) { game.song = song; }

static void run_input(uint32_t *time, uint32_t until, uint16_t buttons, int stick_x, int stick_y, bool trigger)
{
    for (; *time < until; *time += 33) escape_frame(*time, PLAYER, &game.chop, game.family, buttons, stick_x, stick_y, trigger);
}
static void run(uint32_t *time, uint32_t until, uint16_t buttons) { run_input(time, until, buttons, 0, 0, false); }

static void setup(void)
{
    lsz_escape_reset();  // primero: suelta las cámaras de la prueba anterior
    memset(&game, 0, sizeof game);
    game.model = TREVOR_MODEL;
    game.trailer_health = 1000;
    game.speed_bits = bits(25.0f);
    game.in_own_car = true;
    game.vehicle = TRUCK;
    game.car_health = 1000;
}

static void setup_franklin(void)
{
    setup();
    game.model = FRANKLIN_MODEL;
    game.vehicle = BUFFALO;
    game.chop = CHOP;
}

static void setup_michael(void)
{
    setup();
    game.model = MICHAEL_MODEL;
    game.vehicle = TRUCK;
    game.family[0] = AMANDA;
    game.family[1] = JIMMY;
    game.family[2] = TRACEY;  // ya contagiada
}

/* Michael: del aviso hasta el jet cargado con la familia dentro. */
static void reach_mi_ready(uint32_t *time, bool skip)
{
    run(time, *time + ESCAPE_DELAY_MS + 1000, 0);
    assert(escape.stage == ESCAPE_MI_GOTO && strstr(game.objective, "aerodromo") && game.family_guarded);
    run(time, *time + 500, 0);
    assert(game.created == 0);
    game.near_airfield = true;
    run(time, *time + 100, 0);
    assert(game.created == 3 && escape.plane == PLANE && game.jet_fuel == JET_START_FUEL && game.attached);
    assert(!game.engine && !game.music);
    game.near_truck = true;
    run(time, *time + 100, 0);
    assert(escape.stage == ESCAPE_MI_INTRO && game.music && game.song == LSZ_SONG_MICHAEL_ESCAPE && game.rendering);
    if (skip) {
        run(time, *time + 3000, 0);
        run(time, *time + 100, BUTTON_B);
    } else {
        run(time, *time + 22500, 0);
        assert(game.interps == 6 && game.chasers == 4);  // 6 tomas; la horda en el horizonte
    }
    assert(escape.stage == ESCAPE_MI_FUEL && !game.rendering && game.live_cams == 0);
    assert(strstr(game.objective, "cisterna de Jet A1") && strstr(game.help, "La horda llega en"));
    /* Sube a la cisterna, la acerca, se baja y mantiene cruceta derecha. */
    game.near_truck = false;
    game.in_truck = true;
    run(time, *time + 1000, 0);
    game.near_trailer = true;
    run(time, *time + 500, 0);
    assert(strstr(game.help, "Bajate junto al jet"));
    game.in_truck = false;
    game.near_truck = true;
    run(time, *time + 300, 0);
    assert(strstr(game.help, "Manten -> para cargar Jet A1") && game.jet_fuel == JET_START_FUEL);
    run(time, *time + 3000, DPAD_RIGHT);
    assert(game.jet_fuel > 20 && strstr(game.help, "Cargando Jet A1"));
    const unsigned partial = game.jet_fuel;
    run(time, *time + 1000, 0);  // soltar: se para
    assert(game.jet_fuel == partial && escape.stage == ESCAPE_MI_FUEL);
    run(time, *time + 13000, DPAD_RIGHT);
    assert(escape.stage == ESCAPE_MI_READY && game.jet_fuel >= JET_READY_FUEL && strstr(game.objective, "Sube al jet"));
    game.in_plane = true;
    run(time, *time + 200, 0);
    assert(game.family_in_plane == 2 && !game.engine && strstr(game.help, "Espera"));
}

/* Franklin: del aviso hasta el volante con Chop. */
static void reach_fr_drive(uint32_t *time, bool skip)
{
    run(time, *time + ESCAPE_DELAY_MS + 1000, 0);
    assert(escape.stage == ESCAPE_FR_GOTO && strstr(game.objective, "Sube al Buffalo con Chop"));
    assert(escape.truck == BUFFALO && game.invincible && !game.music);
    /* V2.63: Franklin se sube a su carro antes de llegar al Buffalo: Chop sube también (a los 3 s, metido). */
    game.in_own_car = true;
    game.chop_in_own = false;
    run(time, *time + 100, 0);
    assert(!game.chop_in_own && escape.follow_car == OWN_CAR);
    run(time, *time + FOLLOW_WARP_MS + 100, 0);
    assert(game.chop_in_own);
    game.chop_in_own = false;
    game.near_truck = true;
    run(time, *time + 100, 0);
    assert(escape.stage == ESCAPE_FR_INTRO && game.music && game.song == LSZ_SONG_FRANKLIN_ESCAPE);
    assert(game.rendering && !game.in_own_car);  // primera toma: se baja de lo que lleve
    if (skip) {
        run(time, *time + 3000, 0);
        run(time, *time + 100, BUTTON_B);
    } else {
        run(time, *time + 20500, 0);
        assert(game.interps == 6 && game.chasers == 4 && game.barks == 1);  // 6 tomas, Chop ladra, la horda
        assert(game.drives == 1);  // arranca solo en la última toma
    }
    assert(escape.stage == ESCAPE_FR_DRIVE && game.in_truck && game.chop_in && !game.rendering && game.live_cams == 0);
    assert(strstr(game.objective, "A fondo hacia el norte"));
    game.near_truck = false;
}

/* Del aviso hasta Trevor al volante, sin saltar la cinemática. */
static void reach_drive(uint32_t *time, bool skip)
{
    run(time, *time + ESCAPE_DELAY_MS + 1000, 0);
    assert(escape.stage == ESCAPE_GOTO && strstr(game.objective, "camion cisterna de la Route 68") && game.routes == 1);
    run(time, *time + 500, 0);
    assert(game.created == 0);  // lejos: todavía no se crea
    game.near_point = true;
    run(time, *time + 100, 0);
    assert(game.created == 2 && game.attached && game.fuel == 85);
    assert(escape.stage == ESCAPE_GOTO && !game.music);  // la canción no suena de camino
    assert(scene_escape_seen && !scene_cinematic_seen);  // V2.63: sin Pepito en la huida, zombis normales
    game.near_truck = true;
    run(time, *time + 100, 0);
    assert(escape.stage == ESCAPE_INTRO && game.music && game.song == LSZ_SONG_TREVOR_ESCAPE);
    assert(game.rendering && game.leaves == 1);  // primera toma: se baja de su camioneta
    assert(scene_cinematic_seen && scene_escape_seen);  // V2.63: en la cinemática los zombis no muerden
    if (skip) {
        run(time, *time + 3000, 0);
        run(time, *time + 100, BUTTON_B);
    } else {
        run(time, *time + 21500, 0);
        assert(game.interps == 7 && game.chasers == 4);  // 7 tomas; la horda en el horizonte
    }
    assert(escape.stage == ESCAPE_DRIVE && game.in_truck && !game.rendering && game.live_cams == 0);
    assert(game.music && strstr(game.objective, "A fondo por la Route 68"));
}

int main(void)
{
    /* Huida completa con todas las cinemáticas. */
    setup();
    uint32_t time = 1000;
    reach_drive(&time, false);
    unsigned before = game.chasers;
    run(&time, time + 4000 + 4 * CHASE_EVERY_MS, 0);
    assert(game.chasers >= before + 4);  // la horda sale detrás del camión

    /* Frenar: a los 2 s la horda alcanza el remolque y lo va rompiendo. */
    game.speed_bits = bits(5.0f);
    run(&time, time + 1500, 0);
    assert(game.trailer_health == 1000);
    run(&time, time + 2000, 0);
    assert(game.trailer_health < 1000 && strstr(game.help, "No frenes"));
    game.speed_bits = bits(25.0f);
    const int32_t kept = game.trailer_health;
    run(&time, time + 2000, 0);
    assert(game.trailer_health == kept && escape.stage == ESCAPE_DRIVE);

    /* El cañón: soltar el remolque y cinemática del disparo. */
    game.near_canyon = true;
    run(&time, time + 100, 0);
    assert(escape.prompting && strstr(game.help, "soltar el remolque"));
    run(&time, time + 500, DPAD_LEFT);
    assert(game.detaches == 1 && escape.stage == ESCAPE_AIM && game.slow && game.aims == 1);
    assert(game.last_velocity_target == TRAILER);  // Newton
    run(&time, time + AIM_LEAN_MS + 100, 0);
    assert(game.rendering && strstr(game.help, "Apunta al remolque"));
    run_input(&time, time + 300, 0, 0, 0, true);  // disparar sin apuntar no hace nada
    assert(escape.stage == ESCAPE_AIM);
    run_input(&time, time + 2000, 0, -32000, -32000, false);  // mover la mira hasta el remolque
    assert(escape.aim_x < 0 || escape.aim_z < 0);
    escape.aim_x = 3;
    escape.aim_z = -2;
    run_input(&time, time + 66, 0, 0, 0, true);
    assert(escape.stage == ESCAPE_SHOT && escape.fired);
    run(&time, time + 4200, 0);
    assert(game.explosions == BLAST_COUNT && escape.stage == ESCAPE_DEPART && !game.slow);
    assert(game.drives >= 2);  // Trevor arranca hacia Paleto solo
    run(&time, time + 8200, 0);
    assert(escape.stage == ESCAPE_FLEE && !game.rendering && game.live_cams == 0);
    assert(strstr(game.objective, "Evacuacion: Paleto Bay") && escape.trailer == 0);
    game.near_paleto = true;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_DONE && strstr(game.objective, "Bienvenido a Paleto Bay") && !game.music);

    /* Saltar la entrada con B; sin apuntar, Trevor dispara solo a los 6 s. */
    setup();
    time = 1000;
    reach_drive(&time, true);
    game.near_canyon = true;
    run(&time, time + 600, DPAD_LEFT);
    assert(escape.stage == ESCAPE_AIM);
    run(&time, time + AIM_TIMEOUT_MS + 200, 0);
    assert(escape.stage == ESCAPE_SHOT);

    /* Pausa a mitad de la cinemática: se devuelve la cámara y al volver se sigue jugando. */
    setup();
    time = 1000;
    run(&time, time + ESCAPE_DELAY_MS + 1000, 0);
    game.near_point = game.near_truck = true;
    run(&time, time + 3000, 0);
    assert(escape.stage == ESCAPE_INTRO && game.rendering);
    lsz_escape_pause();
    assert(!game.rendering && game.live_cams == 0);
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_DRIVE && game.in_truck);

    /* Remolque frágil: se rompe por el camino; a los 20 s otra vez al punto del camión. */
    setup();
    time = 1000;
    quiet = true;
    reach_drive(&time, true);
    quiet = false;
    game.trailer_health = TRAILER_FRAGILE - 1;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_FAILED && strstr(game.objective, "El remolque exploto") && !game.music);
    game.trailer_health = 1000;
    game.near_point = game.near_truck = false;  // Trevor sigue lejos del punto del camión
    run(&time, time + ESCAPE_RETRY_MS + 2000, 0);
    assert(escape.attempts == 2 && escape.stage == ESCAPE_GOTO && game.explosions == BLAST_COUNT);

    /* Con otro personaje no aparece ninguna. */
    setup();
    game.model = 0x12345678;
    time = 1000;
    run(&time, time + ESCAPE_DELAY_MS + 5000, 0);
    assert(escape.stage == ESCAPE_IDLE && game.created == 0);

    /* ---------------- Franklin: huida completa. Su Buffalo ya no existe: aparece uno. */
    setup_franklin();
    time = 1000;
    reach_fr_drive(&time, false);
    assert(game.created == 1 && game.fuel == 90);
    const uint32_t song_start = escape.song_start;
    before = game.chasers;
    run(&time, time + 3000 + 4 * AHEAD_EVERY_MS, 0);
    assert(game.chasers >= before + 4);  // zombis al camino, por delante

    /* Frenar: la horda alcanza el Buffalo (daño y ventanas). */
    game.speed_bits = bits(5.0f);
    run(&time, time + 3500, 0);
    assert(game.car_health < 1000 && game.smashed > 0 && strstr(game.help, "La horda alcanza el Buffalo"));
    game.speed_bits = bits(25.0f);

    /* La barricada en llamas y la cámara lenta mientras pasa por el hueco. */
    game.blockade_close = true;
    run(&time, time + 100, 0);
    assert(game.mules == 1 && game.exploded_cars == 2 && game.fires == 2 && escape.blockade_b == BENSON);
    game.in_blockade = true;
    run(&time, time + 1500, 0);
    assert(game.slow && escape.fr_slow && strstr(game.help, "Habilidad de Franklin") && escape.stage == ESCAPE_FR_DRIVE);
    game.in_blockade = false;
    run(&time, time + 100, 0);
    assert(!game.slow && escape.passed && strstr(game.objective, "Sigue hacia Paleto"));

    /* Chop no salta antes de la pausa de la canción (1:41). */
    run(&time, song_start + CHOP_JUMP_SONG_MS - 100, 0);
    assert(escape.stage == ESCAPE_FR_DRIVE && game.chop_in);
    unsigned drives = game.drives;
    run(&time, time + 300, 0);
    assert(escape.stage == ESCAPE_FR_CHOP_OUT && game.rendering);
    assert(game.halts == 0 && game.drives == drives + 1);  // V2.63: sin frenazo, Franklin sigue manejando
    run(&time, time + 2100, 0);
    assert(!game.chop_in && game.left_group == 1);  // Chop ya fuera, corriendo
    unsigned barks = game.barks;
    run(&time, time + 5000, 0);
    assert(escape.stage == ESCAPE_FR_FETCH && !game.chop_in && game.left_group == 1 && !game.rendering);
    run(&time, time + CHOP_BARK_MS + 100, 0);
    assert(game.barks == barks + 1);  // V2.63: se planta a ladrar, no se queda como estatua
    assert(strstr(game.objective, "Vuelve por Chop") && game.invincible);
    run(&time, time + 4 * FETCH_EVERY_MS, 0);
    assert(escape.fetch_chased >= 3);  // zombis alrededor de Chop

    /* Llega a Chop: sube otra vez y la frase de Franklin. */
    game.near_truck = true;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_FR_CHOP_BACK && escape.board_car == BUFFALO);
    run(&time, time + 6500, 0);
    assert(escape.stage == ESCAPE_FLEE && game.said_line && game.chop_in && game.live_cams == 0);
    assert(strstr(game.objective, "Evacuacion: Paleto Bay"));
    before = game.chasers;
    run(&time, time + 3 * AHEAD_EVERY_MS, 0);
    assert(game.chasers > before);  // hasta Paleto siguen saliendo
    game.near_paleto = true;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_DONE && escape.done_franklin && !game.music);
    assert(game.invincible && game.clones == 1 && game.left_group >= 2);  // Chop espera protegido junto a su clon
    assert(strstr(game.objective, "con Chop") && escape.truck == 0);
    run(&time, time + 5000, 0);
    assert(escape.stage == ESCAPE_DONE);  // no se repite

    /* Sin Chop: aparece al lado de Franklin. Su propio Buffalo se usa y no se crea otro. */
    setup_franklin();
    game.chop = 0;
    game.last_vehicle = BUFFALO;
    time = 1000;
    quiet = true;
    reach_fr_drive(&time, true);
    quiet = false;
    assert(game.chop == CHOP && game.chop_spawns == 1 && game.created == 0);

    /* No pasa por la barricada (otra calle): a 2:11 Chop salta igual. Pausa a mitad: al volver, a buscarlo. */
    run(&time, escape.song_start + CHOP_JUMP_SONG_MS + 5000, 0);
    assert(escape.stage == ESCAPE_FR_DRIVE);
    quiet = true;
    run(&time, escape.song_start + CHOP_JUMP_SONG_MS + BLOCKADE_GIVE_UP_MS + 100, 0);
    quiet = false;
    assert(escape.stage == ESCAPE_FR_CHOP_OUT);
    lsz_escape_pause();
    assert(!game.rendering && game.live_cams == 0);
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_FR_FETCH && !game.chop_in);

    /* El Buffalo no aguanta: a los 20 s, otro intento. */
    setup_franklin();
    time = 1000;
    quiet = true;
    reach_fr_drive(&time, true);
    quiet = false;
    game.car_health = CAR_FRAGILE - 1;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_FAILED && strstr(game.objective, "El Buffalo no aguanto") && !game.music);
    assert(game.explosions == 0);  // con Franklin dentro no explota nada
    game.car_health = 1000;
    game.near_truck = false;
    run(&time, time + ESCAPE_RETRY_MS + 2000, 0);
    assert(escape.attempts == 2 && escape.stage == ESCAPE_FR_GOTO && strstr(game.objective, "otro Buffalo"));

    /* Pausa con la cámara lenta de la barricada: se devuelve la velocidad y cuenta como pasada. */
    setup_franklin();
    time = 1000;
    quiet = true;
    reach_fr_drive(&time, true);
    quiet = false;
    game.blockade_close = game.in_blockade = true;
    run(&time, time + 200, 0);
    assert(game.slow);
    lsz_escape_pause();
    assert(!game.slow);
    run(&time, time + 100, 0);
    assert(escape.passed && !escape.fr_slow && !game.slow);

    assert(heading_plus(bits(90.0f), 100) == bits(190.0f) && heading_plus(bits(300.0f), 75) == bits(15.0f));

    /* ---------------- Michael: huida completa, dejando atrás a Tracey. */
    setup_michael();
    time = 1000;
    reach_mi_ready(&time, false);
    const uint32_t mi_song = escape.song_start;
    run(&time, mi_song + HORDE_SONG_MS - 200, 0);
    assert(escape.stage == ESCAPE_MI_READY && !game.engine);
    run(&time, time + 400, 0);
    assert(escape.stage == ESCAPE_MI_TRACEY && game.rendering);
    run(&time, time + 13500, 0);  // tres tomas y la de la decisión
    assert(game.infected == 1 && strstr(game.help, "RT: despegar sin ella") && !game.engine);
    run_input(&time, time + 100, 0, 0, 0, true);
    assert(escape.left_tracey && escape.stage == ESCAPE_MI_TRACEY);  // espera al clímax
    run(&time, mi_song + TAKEOFF_SONG_MS - 300, 0);
    assert(escape.stage == ESCAPE_MI_TRACEY);
    run(&time, time + 400, 0);
    assert(escape.stage == ESCAPE_MI_TAKEOFF && game.plane_missions == 1 && game.engine);
    game.in_air = true;
    run(&time, time + 14500, 0);
    assert(escape.stage == ESCAPE_MI_FLY && !game.rendering && game.live_cams == 0 && game.gear == 1);
    assert(strstr(game.objective, "Sobrevuela Los Santos"));
    const unsigned booms = game.explosions;
    game.over_ls = true;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_MI_REARVIEW && game.explosions == booms + 4);
    game.over_ls = false;
    run(&time, time + 6500, 0);
    assert(escape.stage == ESCAPE_MI_LAND && strstr(game.objective, "McKenzie"));
    game.at_mckenzie = true;
    run(&time, time + 200, 0);
    assert(game.gear == 2 && escape.stage == ESCAPE_MI_LAND);  // el tren baja solo
    game.in_air = false;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_MI_LANDED && escape.car == TORNADO && game.doors_broken == 1 && game.car_damage == 1);
    run(&time, time + 24000, 0);
    assert(escape.stage == ESCAPE_FLEE && game.said_door && !game.said_alive && game.live_cams == 0);
    assert(!game.in_plane);
    game.in_tornado = true;
    run(&time, time + 100, 0);
    assert(game.family_in_car == 2 && escape.car_boarded);
    game.near_paleto = true;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_DONE && escape.done_michael && !game.music && game.family_guarded);
    assert(strstr(game.objective, "con tu familia"));

    /* Esperar a Tracey: la horda alcanza el jet y hay que despegar a mano. Tracey ya no estaba: aparece. */
    setup_michael();
    game.tracey_dead = true;
    time = 1000;
    quiet = true;
    reach_mi_ready(&time, true);
    run(&time, escape.song_start + HORDE_SONG_MS + 13600, 0);
    quiet = false;
    assert(escape.stage == ESCAPE_MI_TRACEY && game.tracey_spawns == 1 && game.family[2] == TRACEY);
    before = game.chasers;
    run(&time, time + 100, BUTTON_B);
    assert(escape.stage == ESCAPE_MI_SWARM && game.chasers >= before + 6 && game.engine && !escape.left_tracey);
    assert(strstr(game.help, "Despega") && !game.rendering);
    game.in_air = true;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_MI_FLY && game.plane_missions == 0);

    /* Sin cargar a tiempo: a la 1:17 llega la horda. Si el jet se destruye, otro intento. */
    setup_michael();
    time = 1000;
    quiet = true;
    run(&time, time + ESCAPE_DELAY_MS + 1000, 0);
    game.near_airfield = game.near_truck = true;
    run(&time, time + 200, 0);
    run(&time, time + 100, BUTTON_B);
    quiet = false;
    assert(escape.stage == ESCAPE_MI_FUEL);
    run(&time, escape.song_start + HORDE_SONG_MS + 6000, 0);
    assert(escape.horde_count >= 2 && strstr(game.help, "La horda llego"));
    game.car_health = 0;  // el jet
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_FAILED && strstr(game.objective, "El jet no lo logro") && !game.music);
    game.car_health = 1000;
    game.near_airfield = game.near_truck = false;
    run(&time, time + ESCAPE_RETRY_MS + 2000, 0);
    assert(escape.attempts == 2 && escape.stage == ESCAPE_MI_GOTO && escape.plane == 0);

    /* Pausa durante Tracey: al volver, el jugador pilota (sin repetir la escena). */
    setup_michael();
    time = 1000;
    quiet = true;
    reach_mi_ready(&time, true);
    run(&time, escape.song_start + HORDE_SONG_MS + 2000, 0);
    quiet = false;
    assert(escape.stage == ESCAPE_MI_TRACEY && game.rendering);
    lsz_escape_pause();
    assert(!game.rendering && game.live_cams == 0);
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_MI_FLY && game.engine && escape.left_tracey);

    /* ---------------- V2.50: el encuentro. Trevor llega primero, Franklin segundo y Michael el último. */
    setup();
    time = 1000;
    assert(prepare_points());
    escape.outbreak_since = time;
    escape.who = WHO_TREVOR;
    set_stage(time, ESCAPE_FLEE);
    game.near_paleto = true;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_DONE && escape.done_trevor && strstr(game.objective, "Bienvenido a Paleto Bay"));
    assert(game.clones == 1 && escape.clone[WHO_TREVOR] == CLONE_BASE + 1 && game.visible == 0);  // invisible aún
    run(&time, time + SWITCH_PROMPT_MS + 100, 0);
    assert(strstr(game.objective, "Mientras tanto, en Sandy Shores"));
    assert(strcmp(game.help, "Cruceta abajo: cambia a Franklin o a Michael.") == 0);
    game.model = FRANKLIN_MODEL;  // el cambio de personaje del juego
    game.chop = CHOP;
    game.near_paleto = false;
    run(&time, time + 100, 0);
    assert(game.visible == 1 && game.frozen >= 1 && escape.stage == ESCAPE_DONE);
    escape.who = WHO_FRANKLIN;
    set_stage(time, ESCAPE_FLEE);
    game.near_paleto = true;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_DONE && escape.done_franklin && game.clones == 2 && !game.rendering);
    run(&time, time + SWITCH_PROMPT_MS + 100, 0);
    assert(strcmp(game.help, "Cruceta abajo: cambia a Michael.") == 0);
    game.model = MICHAEL_MODEL;
    game.family[0] = AMANDA;
    game.family[1] = JIMMY;
    game.near_paleto = false;
    run(&time, time + 100, 0);
    assert(game.visible == 2);
    escape.who = WHO_MICHAEL;
    escape.left_tracey = true;  // despegó sin ella
    set_stage(time, ESCAPE_FLEE);
    game.in_own_car = false;
    game.in_tornado = true;
    game.near_paleto = true;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_MEET && escape.meet_last == WHO_MICHAEL && escape.meet_car == TORNADO);
    assert(game.music && game.song == LSZ_SONG_MEET_MICHAEL && game.rendering && game.clock == 19 && game.frozen == 0);
    assert(game.doors_broken >= 1);  // un solo faro y sin puerta
    const uint32_t meet_song = escape.song_start;
    run(&time, meet_song + 32900, 0);
    assert(strstr(game.said, "~o~Trevor:~s~ Y la puerta, Mikey?") && strstr(game.said, "~b~Michael:~s~ No preguntes."));
    assert(strstr(game.said, "~g~Franklin:~s~ Ese carro esta peor que tu, viejo."));
    assert(strstr(game.said, "Y la princesa?") && strstr(game.said, "No quiero hablar de eso."));
    assert(strstr(game.said, "~y~Jimmy:~s~ Alguien sabe si aqui hay wifi?") && !strstr(game.said, "La esperamos"));
    assert(!strstr(game.said, "Gratis") && game.halts >= 1);
    run(&time, meet_song + 33200, 0);  // el chiste, en el bajón de la canción
    assert(strstr(game.said, "~o~Trevor:~s~ Gratis. Por fin algo bueno del apocalipsis."));
    run(&time, meet_song + 61000, 0);
    assert(escape.stage == ESCAPE_SHOWCASE && escape.meet_done && game.speeches == 7 && game.interps == 9);  // 8 del encuentro + la primera de la presentación
    assert(!game.family_guarded && !game.invincible);

    /* V2.51: «Cómo quedó todo», de noche y despejado; Tracey sigue en la pista (la dejó). */
    assert(game.music && game.song == LSZ_SONG_SHOWCASE && game.clock == 21 && game.clear_sky);
    assert(game.player_frozen && game.player_invincible);
    const uint32_t show_song = escape.song_start;
    const unsigned show_booms = game.explosions, infected_before = game.infected;
    run(&time, show_song + 20900, 0);
    assert(escape.shot == 1 && game.focus == 2 && game.rendering);  // Paleto y el Chiliad, con el piano
    run(&time, show_song + 21200, 0);
    assert(escape.shot == 2 && game.explosions == show_booms + 3);  // el golpe de entrada: Grapeseed ardiendo
    run(&time, show_song + 32000, 0);
    assert(escape.shot == 3 && game.infected == infected_before + 1);  // Tracey en la pista
    run(&time, show_song + 64100, 0);
    assert(escape.shot == 6);  // el clímax: Los Santos
    run(&time, show_song + 85100, 0);
    assert(escape.shot == 11 && game.focus == 12 && game.exploded_cars >= 1);  // el Maze Bank; el avión ardió
    run(&time, show_song + 94000, 0);
    assert(game.titles == 0 && game.blacks > 0);
    run(&time, show_song + 97000, 0);
    assert(game.titles > 0 && escape.shot == SHOW_TITLE_SHOT);
    run(&time, show_song + 107500, 0);
    assert(escape.stage == ESCAPE_DONE && escape.showcase_done && !game.rendering && game.live_cams == 0 && !game.music);
    assert(strstr(game.objective, "Los tres llegaron a Paleto Bay") && !game.clear_sky && !game.player_frozen);
    assert(!game.player_invincible);
    run(&time, time + 10000, 0);
    assert(escape.stage == ESCAPE_DONE && !game.rendering);  // no se repite

    /* Franklin el último; Tracey se esperó (Amanda lo dice). Chop corre hacia Trevor. B salta. */
    setup_franklin();
    time = 1000;
    assert(prepare_points());
    escape.done_trevor = escape.done_michael = true;
    escape.meet_count = 2;
    escape.meet_order[0] = WHO_TREVOR;
    escape.meet_order[1] = WHO_MICHAEL;
    escape.clone[WHO_TREVOR] = CLONE_BASE + 1;
    escape.clone[WHO_MICHAEL] = CLONE_BASE + 2;
    escape.left_tracey = false;
    game.family[0] = AMANDA;
    game.family[1] = JIMMY;
    escape.outbreak_since = time;
    escape.who = WHO_FRANKLIN;
    set_stage(time, ESCAPE_FLEE);
    game.in_own_car = false;
    game.in_truck = game.chop_in = true;  // en el Buffalo con Chop
    game.near_paleto = true;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_MEET && game.song == LSZ_SONG_MEET_FRANKLIN && escape.meet_car == BUFFALO);
    assert(game.smashed == 4);
    run(&time, escape.song_start + 25000, 0);
    assert(!game.chop_in && strstr(game.said, "Mira, el perro llego antes que tu."));
    assert(strstr(game.said, "~p~Amanda:~s~ La esperamos... de verdad que la esperamos.") && !strstr(game.said, "princesa"));
    run(&time, time + 100, BUTTON_B);
    assert(escape.stage == ESCAPE_SHOWCASE && escape.meet_done && game.song == LSZ_SONG_SHOWCASE);  // sigue la presentación
    run(&time, time + 1500, 0);
    run(&time, time + 100, BUTTON_B);  // B también salta la presentación
    assert(escape.stage == ESCAPE_DONE && escape.showcase_done && !game.rendering && game.live_cams == 0 && !game.music);
    assert(!game.clear_sky && !game.player_frozen && game.focus == 1);

    /* Trevor el último, sin Jimmy; pausa a mitad: se devuelve la cámara y el encuentro se da por terminado. */
    setup();
    time = 1000;
    assert(prepare_points());
    escape.done_franklin = escape.done_michael = true;
    escape.meet_count = 2;
    escape.meet_order[0] = WHO_FRANKLIN;
    escape.meet_order[1] = WHO_MICHAEL;
    escape.clone[WHO_FRANKLIN] = CLONE_BASE + 1;
    escape.clone[WHO_MICHAEL] = CLONE_BASE + 2;
    escape.left_tracey = true;
    game.family[0] = AMANDA;
    escape.outbreak_since = time;
    escape.who = WHO_TREVOR;
    set_stage(time, ESCAPE_FLEE);
    game.in_own_car = false;
    game.in_truck = true;
    game.near_paleto = true;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_MEET && game.song == LSZ_SONG_MEET_TREVOR && escape.meet_car == TRUCK);
    run(&time, escape.song_start + 22000, 0);
    assert(strstr(game.said, "Que? Esperaban a alguien mas guapo?") && strstr(game.said, "Lo hice volar."));
    assert(strstr(game.said, "Y la princesa?") && !strstr(game.said, "wifi"));
    lsz_escape_pause();
    assert(!game.rendering && game.live_cams == 0);
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_DONE && escape.meet_done && !game.music);
    lsz_escape_reset();
    assert(game.deleted == 2 && escape.clone[WHO_FRANKLIN] == 0);

    /* Texto con números sin librería. */
    char line[32];
    char *end = put_number(put_text(line, line + 31, "jet al "), line + 31, 63);
    *end = 0;
    assert(strcmp(line, "jet al 63") == 0);

    /* Conversión de enteros a bits de float para la mira. */
    assert(sixteenths_bits(16) == bits(1.0f) && sixteenths_bits(-24) == bits(-1.5f) && sixteenths_bits(11) == bits(0.6875f));
    assert(meters(bits(1060.7f)) == 1060 && meters(bits(-210.2f)) == -210);

    /* V2.53: el avance que se guarda en la partida de GTA. */
    {
        const uint32_t value = lsz_story_make(4095, LSZ_STORY_FRANKLIN | LSZ_STORY_LEFT_TRACEY);
        assert(lsz_story_valid(value) && (int32_t)value > 0 && lsz_story_id(value) == 4095);
        assert(lsz_story_flags(value) == (LSZ_STORY_STARTED | LSZ_STORY_FRANKLIN | LSZ_STORY_LEFT_TRACEY));
        assert(!lsz_story_valid(0) && !lsz_story_valid(3) && !lsz_story_valid(UINT32_C(0x5A000000)));
        for (uint32_t seed = 0; seed < 5000; ++seed) {
            const uint32_t id = lsz_story_new_id(seed);
            assert(id >= 1 && id <= 4095);
        }
        lsz_escape_restore(LSZ_STORY_FRANKLIN);
        assert(lsz_escape_story() == LSZ_STORY_FRANKLIN && escape.stage == ESCAPE_IDLE);
        lsz_escape_restore(LSZ_STORY_TREVOR | LSZ_STORY_FRANKLIN | LSZ_STORY_MICHAEL | LSZ_STORY_LEFT_TRACEY);
        assert(lsz_escape_story() == (LSZ_STORY_TREVOR | LSZ_STORY_FRANKLIN | LSZ_STORY_MICHAEL | LSZ_STORY_MEET |
                                      LSZ_STORY_SHOWCASE | LSZ_STORY_LEFT_TRACEY));
        lsz_escape_restore(0);
        assert(lsz_escape_story() == 0);
    }
    printf("Guardado en la partida: marca, numero de apocalipsis, avance y retomar huidas: OK\n");
    printf("Huida de Sandy Shores: ruta al camion, cinematica de entrada con la cancion, persecucion, frenar, "
           "soltar en el canon, disparo apuntado, explosion, partida, pausa, fallo y reintento: OK\n");
    printf("Huida de Michael: aerodromo, jet al 3 %%, cinematica con la cancion, cisterna, carga de Jet A1, la horda "
           "a la 1:17, Tracey en la pista y la decision, despegue con el climax, Los Santos, aterrizaje en McKenzie, "
           "el carro sin puerta, la familia, pausas y reintento: OK\n");
    printf("Encuentro en Paleto Bay: el que llega espera (clon), mientras tanto y cambio de personaje, las tres "
           "llegadas con su cancion, subtitulos de colores, Tracey, Jimmy, el chiste en el bajon, saltar y pausa; presentacion de noche despejada, 12 tomas, negro y titulo: OK\n");
    /* V2.62: Franklin llegó a Sandy sin carro y su Buffalo quedó en la ciudad: uno nuevo cerca, con la ruta del GPS. */
    {
        uint32_t t2 = 1000;
        setup_franklin();
        game.last_vehicle = BUFFALO;
        game.own_buffalo_far = true;
        quiet = true;
        run(&t2, t2 + ESCAPE_DELAY_MS + 1000, 0);
        quiet = false;
        assert(escape.stage == ESCAPE_FR_GOTO && game.created == 1 && !escape.own_buffalo && game.routes >= 1);
        game.own_buffalo_far = false;
    }
    printf("Huida de Franklin: Buffalo, Chop invencible, entrada con la cancion, zombis al camino, frenar, barricada "
           "en camara lenta, Chop salta en la pausa de la cancion, vuelve, frase, Paleto, pausas y reintento: OK\n");
    return 0;
}
