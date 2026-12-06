#define LSZ_SEAT_SETTLE_MS 0
#include "../phase_one.h"

#include <assert.h>
#include <stdio.h>
#include <string.h>

static uint32_t fake_native(uint32_t entry, const uintptr_t *args, unsigned count);

#undef CALL
#undef CALL0
#define CALL0(entry) fake_native(entry, NULL, 0)
#define CALL(entry, ...) fake_native(entry, (uintptr_t[]){__VA_ARGS__}, \
    sizeof((uintptr_t[]){__VA_ARGS__}) / sizeof(uintptr_t))
#define ENTITY_AT_COORD LSZ_ENTITY_AT_COORD
#define ENTITY_DEAD LSZ_DEAD
#define PED_MODEL LSZ_PED_MODEL
#define SET_WEATHER UINT32_C(0x82D66208)
#define PLAYER_ID UINT32_C(0x82DB1EA8)
#define TREVOR UINT32_C(0x9B810FA2)
#define FRANKLIN UINT32_C(0x9B22DBAF)
#include "../sandy_camera.h"
#include "../sandy_route.h"

enum { PLAYER = 51, INFECTED = 52, CAMERA = 203, BLIP = 305, DOG = 53, CIVILIAN = 54, AMANDA = 61, JIMMY = 62, TRACEY = 63 };
static int family_in[3], family_created, family_removed, at_leg;
static int family_index(uintptr_t ped) { return ped >= AMANDA && ped <= TRACEY ? (int)(ped - AMANDA) : -1; }
static struct {
    bool driving, dead, waypoint, blip_available, blip_exists, player_route;
    bool infected_exists, camera_available, rendering;
    bool at_home, group_member, existing_chop, chop_loaded;
    unsigned dogs_created, model_requested;
    uint32_t model, bone, phase_time;
    unsigned markers, colour, route_on, route_off, removed, started, storm, prints;
    unsigned attached, aimed, camera_on, camera_off, destroyed;
    const char *text;
} game;

static void reset(void)
{
    memset(&game, 0, sizeof(game));
    game.model = FRANKLIN;
    game.bone = 9;
    game.blip_available = game.infected_exists = game.camera_available = true;
    sandy_reset();
    arrival_scene = (ArrivalScene){0};
}

void lsz_phase_begin(uint32_t time)
{
    ++game.started;
    game.phase_time = time;
}

static bool contact;
static unsigned runs, bites, releases, clears, casts, leaves, walks, reunions;
static bool seated, music;
void lsz_travel_audio_set(bool playing) { music = playing; }
static unsigned song = 99;
void lsz_travel_audio_song(unsigned which) { song = which; }
void lsz_fuel_set(uint32_t car, unsigned percent) { (void)car; (void)percent; }
bool lsz_scene_cast(uint32_t *a, uint32_t *b) { ++casts; *a=INFECTED; if (!*b) *b=CIVILIAN; return true; }
void lsz_scene_release(uint32_t a, uint32_t b) { (void)a; (void)b; }
void lsz_scene_run(uint32_t a, uint32_t b) { assert(a==INFECTED && (b==CIVILIAN || b==TRACEY)); ++runs; }
void lsz_scene_bite(uint32_t a, uint32_t b) { assert(a==INFECTED && b==CIVILIAN); ++bites; }
bool lsz_scene_contact(uint32_t a, uint32_t b) { (void)a; (void)b; return contact; }
void lsz_scene_transform(uint32_t time, uint32_t civilian, uint32_t ready, uint8_t *stage) {
    assert(civilian == CIVILIAN && ready == 67700 && stage && time >= 62500);
}
static int ahead, drive_orders, stopped;
static unsigned radio_off, camera_id, active_camera, live_cameras;
static int desert, cinematic, cinematic_calls, chop_in, enter_orders, warps;
LszVector lsz_vector_native(uint32_t entry, const uint32_t *args, unsigned count)
{
    assert(entry == LSZ_WAYPOINT_OFFSET && count == 4 && (args[0] == PLAYER || args[0] == 99));
    return (LszVector){lsz_float(1709), lsz_float(3258), lsz_float(41.1f)};
}
static uint32_t fake_native(uint32_t entry, const uintptr_t *args, unsigned count)
{
    switch (entry) {
    case SCENE_RADIO_STATION:
        assert(count == 2 && args[0] == 99 && strcmp((const char *)args[1], "OFF") == 0);
        return ++radio_off;
    case SCENE_CAR: return game.driving ? 99 : 0;
    case SCENE_DRIVER: return args[1] == UINT32_MAX ? PLAYER : 0;
    case CHOP_SEATS: assert(args[0] == 99); return 3;
    case CHOP_IN_VEHICLE:
        if (family_index(args[0]) >= 0) return (uint32_t)family_in[family_index(args[0])];
        assert(args[0] == DOG && args[1] == 99); return (uint32_t)chop_in;
    case CHOP_ENTER_VEHICLE:
        if (family_index(args[0]) >= 0) {  // Amanda delante, Jimmy y Tracey detrás
            assert(count == 7 && args[1] == 99 && args[3] == (uintptr_t)family_index(args[0]));
            return (uint32_t)++enter_orders;
        }
        assert(count == 7 && args[0] == DOG && args[1] == 99 && args[3] == 0);
        return (uint32_t)++enter_orders;
    case CHOP_PUT_IN_VEHICLE:
        if (family_index(args[0]) >= 0) {
            assert(count == 3 && args[1] == 99 && args[2] == (uintptr_t)family_index(args[0]));
            family_in[family_index(args[0])] = 1;
            return (uint32_t)++warps;
        }
        assert(count == 3 && args[0] == DOG && args[1] == 99 && args[2] == 0);
        chop_in = 1;
        return (uint32_t)++warps;
    case REMOVE_PED_FROM_GROUP: assert(args[0] == TRACEY); return (uint32_t)++family_removed;
    case ROAD_CAR_MODEL: return 1;
    case MOVE_CHOP:
        assert(count == 8 && args[0] == DOG && args[1] == lsz_float(1709));
        return ++reunions;
    case SCENE_APPROACH:
        assert(count==11 && args[5]==lsz_float(9) && args[8]==262207 && args[10]==lsz_float(40));
        ++drive_orders;
        return 0;
    case SCENE_DRIVE_TO:
        assert(count==8 && args[0]==PLAYER && args[1]==99 && args[6]==(!scene_dodge ? CRAZY_STYLE : 262207));
        assert(args[5]==lsz_float(28));
        assert(args[2]==lsz_float(1745) || args[2]==lsz_float(-2096) || args[2]==lsz_float(-2555));
        if (args[2]==lsz_float(-2096)) assert(scene_leg==0);
        if (args[2]==lsz_float(-2555)) assert(scene_leg==1);
        ++drive_orders;
        return 0;
    case LSZ_PED_IN_VEHICLE: return seated;
    case SCENE_LEAVE:
        assert(count == 3 && args[0] == PLAYER && args[1] == 99);
        return ++leaves;
    case SCENE_WALK:
        assert(count == 8 && args[0] == PLAYER && args[4] == lsz_float(1));
        return ++walks;
    case SCENE_CLEAR_TASK: ++stopped; return 0;
    case SCENE_IN_WATER: return 0;
    case SCENE_CINEMATIC_MODE:
        assert(count == 1 && args[0] != (uintptr_t)cinematic);
        cinematic = (int)args[0];
        return (uint32_t)++cinematic_calls;
    case SCENE_CINEMATIC_RENDERING: return (uint32_t)cinematic;
    case SCENE_ENTITY_SPEED: return ahead ? lsz_float(16) : 0;
    case SCENE_SPEED: assert(args[1]==0); return 0;
    case SCENE_CONTROL: return 0;
    case ENTITY_DEAD: return game.dead;
    case PED_MODEL:
        if (family_index(args[0]) >= 0) return family_models[family_index(args[0])];
        return args[0] == DOG ? CHOP_MODEL : game.model;
    case LSZ_EXISTS: return game.infected_exists;
    case ENTITY_AT_COORD:
        if (args[0]==99 && args[1]==lsz_float(1400)) {
            assert(args[4]==lsz_float(900) && args[5]==lsz_float(600));
            return desert;
        }
        if (args[0]==99 && (args[1]==lsz_float(-2096) || args[1]==lsz_float(-2555))) return at_leg;
        if (args[0]==99) return !ahead;
        assert(count == 10 && args[0] == PLAYER);
        // V2.30: también se pregunta por la mansión de Vinewood (x = 7); en estas pruebas Franklin no está allí.
        if (args[1] == lsz_float(7.0f)) return 0;
        assert(args[1] == lsz_float(-14.38f) || (game.model == MICHAEL && args[1] == lsz_float(-817.0f)));
        return game.at_home;
    case LSZ_PED_NEARBY: {
        uint32_t *peds = (uint32_t *)args[1];
        assert(peds[0] == 20);
        if (!game.existing_chop) return 0;
        peds[1] = DOG;
        return 1;
    }
    case LSZ_MISSION_ENTITY: return 0;
    case LSZ_REQUEST_MODEL: return ++game.model_requested;
    case LSZ_MODEL_LOADED: return game.chop_loaded;
    case LSZ_RELEASE_MODEL: return 0;
    case CREATE_STORY_PED:
        for (unsigned i = 0; i < 3; ++i) if (args[1] == family_models[i]) {
            assert(count == 8 && args[0] == (i == 1 ? 4u : 5u));
            ++family_created;
            return AMANDA + i;
        }
        assert(count == 8 && args[0] == 28 && args[1] == CHOP_MODEL);
        ++game.dogs_created;
        return DOG;
    case PLAYER_ID: return 0;
    case GET_PLAYER_GROUP: return 14;
    case IS_PED_GROUP_MEMBER:
        if (family_index(args[0]) >= 0) return 0;
        assert(args[0] == DOG && args[1] == 14);
        return game.group_member;
    case SET_PED_AS_GROUP_MEMBER:
        if (family_index(args[0]) >= 0) return 0;
        assert(args[0] == DOG && args[1] == 14);
        game.group_member = true;
        return 0;
    case ADD_BLIP_FOR_COORD:
        assert(count == 3 && (args[0] == lsz_float(-14.38f) || args[0] == lsz_float(-817.0f)));
        ++game.markers;
        game.blip_exists = game.blip_available;
        return game.blip_exists ? BLIP : 0;
    case SET_BLIP_COLOUR:
        assert(args[0] == BLIP);
        return ++game.colour;
    case DOES_BLIP_EXIST:
        assert(args[0] == BLIP);
        return game.blip_exists;
    case IS_WAYPOINT_ACTIVE: return game.waypoint;
    case SET_BLIP_ROUTE:
        assert(args[0] == BLIP);
        game.player_route = args[1];
        return game.player_route ? ++game.route_on : ++game.route_off;
    case REMOVE_BLIP:
        assert(*(uint32_t *)args[0] == BLIP);
        *(uint32_t *)args[0] = 0;
        game.blip_exists = false;
        return ++game.removed;
    case BEGIN_TEXT_PRINT:
        assert(strcmp((const char *)args[0], "STRING") == 0);
        return 0;
    case ADD_TEXT_SUBSTRING: game.text = (const char *)args[0]; return 0;
    case END_TEXT_PRINT:
        assert(count == 2 && args[0] > 0);
        return ++game.prints;
    case CLEAR_PERSISTENT_WEATHER: assert(count==0); return ++releases;
    case SET_WEATHER_NOW:
        assert(count==1 && strcmp((const char *)args[0],"CLEAR")==0 && clears < releases);
        return ++clears;
    case SET_WEATHER:
        assert(strcmp((const char *)args[0], "THUNDER") == 0);
        return ++game.storm;
    case CREATE_CAM:
        assert(strcmp((const char *)args[0], "DEFAULT_SCRIPTED_CAMERA") == 0 && !args[1]);
        if (!game.camera_available) return UINT32_MAX;
        ++live_cameras;
        return CAMERA + ++camera_id;
    case SCENE_CAM_ACTIVE:
        assert(args[0] == CAMERA + camera_id && args[1] == 1);
        active_camera = args[0];
        return 0;
    case ATTACH_CAM_TO_ENTITY:
        assert(count == 6 && args[0] == CAMERA + camera_id);
        return ++game.attached;
    case POINT_CAM_AT_ENTITY:
        assert(count == 6 && args[0] == CAMERA + camera_id);
        return ++game.aimed;
    case SET_CAM_NEAR_CLIP:
    case SET_CAM_FOV:
        assert(count == 2 && args[0] == CAMERA + camera_id);
        return 0;
    case RENDER_SCRIPT_CAMS:
        game.rendering = args[0];
        return game.rendering ? ++game.camera_on : ++game.camera_off;
    case DESTROY_CAM:
        assert(live_cameras && (!game.rendering || args[0] != active_camera));
        --live_cameras;
        return ++game.destroyed;
    }
    fprintf(stderr, "Llamada de GTA sin simular: %08x\n", (unsigned)entry);
    assert(false);
    return 0;
}

int main(void)
{
    reset();
    game.model = 0;
    sandy_route_update(10, PLAYER);
    game.model = FRANKLIN;
    game.dead = true;
    sandy_route_update(20, PLAYER);
    assert(!game.markers && !game.prints);
    game.dead = false;
    game.waypoint = true;
    sandy_route_update(30, PLAYER);
    assert(game.markers == 1 && game.colour == 1 && game.prints == 1);
    assert(strstr(game.text, "Chop") && !game.player_route);
    game.waypoint = false;
    sandy_route_update(40, PLAYER);
    assert(game.route_on == 1 && game.player_route);
    game.waypoint = true;
    sandy_route_update(50, PLAYER);
    assert(game.route_off == 1 && !game.player_route);
    game.waypoint = false;
    sandy_route_update(60, PLAYER);
    game.driving = true;
    sandy_route_update(100, PLAYER);
    assert(!arrival_scene.camera && !game.storm);
    game.driving = false;
    game.at_home = true;
    game.existing_chop = true;
    sandy_route_update(2000, PLAYER);
    assert(game.group_member && !game.dogs_created && game.removed == 1);
    assert(strstr(game.text, "Sube al vehiculo") && !game.player_route);
    game.at_home = false;
    game.driving = true;
    seated = true;  // V2.26: el viaje solo empieza con el jugador ya sentado al volante.
    // V2.33: no arranca hasta que Chop esté dentro; orden al instante y, a los 2 s, se le mete en el asiento.
    sandy_route_update(2100, PLAYER);
    assert(enter_orders == 1 && !warps && !arrival_scene.camera);
    sandy_route_update(4099, PLAYER);
    assert(!warps && !arrival_scene.camera);
    sandy_route_update(4100, PLAYER);
    assert(warps == 1 && chop_in && !arrival_scene.camera);
    sandy_route_update(4500, PLAYER);
    seated = false;
    assert(arrival_scene.camera && !reunions && !game.storm && !arrived);
    assert(game.removed == 1 && game.route_off == 2);
    ahead = 1;
    assert(radio_off == 1 && music && song == LSZ_SONG_FRANKLIN);
    assert(scene_tick(4501,PLAYER)==0 && !arrival_scene.parked && radio_off == 1);
    scene_controls();
    // V2.31: el viaje no crea cámara; al entrar en el desierto se activa la cinematográfica del juego.
    assert(scene_tick(7100,PLAYER)==0 && radio_off==2 && !live_cameras && !cinematic);
    desert = 1;
    assert(scene_tick(9700,PLAYER)==0 && cinematic && cinematic_calls==1 && !live_cameras);
    assert(scene_tick(9800,PLAYER)==0 && cinematic_calls==1);
    const int orders_before = drive_orders;
    scene_dodge_toggle();  // flecha izquierda: esquivar
    assert(scene_dodge && drive_orders==orders_before+1);
    scene_dodge_toggle();  // y de vuelta al modo loco
    assert(!scene_dodge && drive_orders==orders_before+2);
    assert(scene_tick(12400,PLAYER)==0 && cinematic_calls==1 && !live_cameras && !game.rendering);
    ahead = 0;
    assert(scene_tick(22900,PLAYER)==0 && arrival_scene.final_leg);
    seated = true;
    assert(scene_tick(23000,PLAYER)==0 && arrival_scene.parked && arrival_scene.shot==3);
    assert(!cinematic && cinematic_calls==2 && !live_cameras);
    assert(leaves==1 && !walks && !casts && !music);
    seated = false;
    assert(scene_tick(24000,PLAYER)==0 && walks==1 && arrival_scene.shot==4);
    assert(scene_tick(29000,PLAYER)==0 && walks==2 && arrival_scene.shot==5);
    assert(scene_tick(33999,PLAYER)==0 && casts==0);
    assert(scene_tick(34000,PLAYER)==1 && drive_orders==orders_before+3);
    scene_clear(false);
    assert(!game.rendering && !live_cameras && stopped==2);
    chop_reunion = true;
    seated = true;
    reunite_chop(PLAYER);
    assert(!reunions && chop_reunion);
    seated = false;
    reunite_chop(PLAYER);
    reunite_chop(PLAYER);
    assert(reunions == 1 && !chop_reunion);
    explore_begin(34000);
    assert(exploring && !infection_scene_begin(58999,PLAYER) && casts==0);
    assert(infection_scene_begin(59000,PLAYER) && casts==1 && runs==1);
    assert(live_cameras==1 && game.rendering && active_camera);  // la escena del infectado sí usa cámara
    assert(infection_scene_tick(62499,PLAYER)==0 && bites==0 && arrival_scene.shot==17);
    contact = true;
    assert(infection_scene_tick(62500,PLAYER)==0 && bites==1 && arrival_scene.shot==7);
    assert(infection_scene_tick(67699,PLAYER)==0 && arrival_scene.shot==8);
    assert(infection_scene_tick(67700,PLAYER)==1);
    scene_clear(true);
    assert(!game.rendering && !live_cameras);
    reset();
    game.model=TREVOR;
    sandy_route_update(5,PLAYER);
    assert(!game.group_member && strstr(game.text,"Sube al vehiculo"));
    game.driving=true;
    seated=true;
    sandy_route_update(100,PLAYER);
    seated=false;
    assert(arrival_scene.camera && !game.markers);
    assert(scene_tick(101,PLAYER+1)==-1);
    ahead=1;
    assert(scene_tick(180100,PLAYER)==0 && scene_tick(420100,PLAYER)==-1);
    scene_clear(false);
    assert(!game.rendering && !music);
    sandy_storm_start(100);
    sandy_storm_start(220000); // Retrying the arrival keeps the original deadline.
    sandy_storm_update(300099);
    assert(storm_active && releases == 0 && game.storm == 1);
    sandy_storm_update(300100);
    sandy_storm_update(300200);
    assert(!storm_active && releases == 1 && clears == 1);
    uint32_t start = UINT32_MAX - 1000;
    sandy_storm_start(start);
    sandy_storm_update(start + 299999u);
    assert(storm_active && clears == 1);
    sandy_storm_update(start + 300000u);
    assert(!storm_active && clears == 2);

    /* V2.42: Michael recoge a la familia en la mansión, suben los tres, van por la costa y Tracey es la primera. */
    reset();
    memset(family_in, 0, sizeof family_in);
    enter_orders = warps = 0;
    game.model = MICHAEL;
    game.chop_loaded = true;
    sandy_route_update(10, PLAYER);
    assert(strstr(game.text, "familia") && game.markers == 1);
    game.at_home = true;
    sandy_route_update(20, PLAYER);
    assert(family_created == 3 && family_picked_up);
    game.at_home = false;
    sandy_route_update(30, PLAYER);
    assert(strstr(game.text, "Sube al vehiculo"));
    game.driving = true;
    seated = true;
    sandy_route_update(100, PLAYER);
    assert(enter_orders == 3 && !warps && !arrival_scene.camera && strstr(game.text, "familia"));
    family_in[0] = 1;  // Amanda sube sola
    sandy_route_update(2100, PLAYER);
    assert(warps == 2 && family_in[1] && family_in[2] && !arrival_scene.camera);
    sandy_route_update(2200, PLAYER);
    seated = false;
    assert(arrival_scene.camera && song == LSZ_SONG_MICHAEL && scene_leg_count == 2 && scene_leg == 0);
    assert(strstr(game.text, "costa"));
    ahead = 1;
    assert(scene_tick(2300, PLAYER) == 0 && scene_leg == 0);
    at_leg = 1;
    assert(scene_tick(2400, PLAYER) == 0 && scene_leg == 1);   // Pacific Bluffs
    assert(scene_tick(2500, PLAYER) == 0 && scene_leg == 2);   // cruce con la Ruta 68
    at_leg = 0;
    assert(scene_tick(2600, PLAYER) == 0 && !arrival_scene.final_leg);
    assert(scene_tick(600000, PLAYER) == 0);                   // la costa tiene 15 minutos, no 7
    scene_clear(false);
    family_in[2] = 0;  // Tracey ya se bajó
    explore_begin(700000);
    assert(infection_scene_begin(725000, PLAYER) && arrival_scene.civilian == TRACEY && family_removed == 1);
    scene_clear(true);
    puts("Michael: familia, asientos, costa en dos tramos y Tracey como primera contagiada: OK");
    puts("Sandy Shores: rutas, conduccion, cortes con una sola camara, salida del auto, paseo de 10 s, exploracion de 25 s y primer contagio: OK");
}
