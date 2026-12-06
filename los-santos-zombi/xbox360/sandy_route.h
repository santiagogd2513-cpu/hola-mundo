#ifndef LSZ_SANDY_ROUTE_H
#define LSZ_SANDY_ROUTE_H

// TU0 native handlers verified against the registration table in Media ID 79E465C5.
#define ADD_BLIP_FOR_COORD UINT32_C(0x82D61CE8)
#define SET_BLIP_ROUTE UINT32_C(0x82D613B8)
#define REMOVE_BLIP UINT32_C(0x82D62508)
#define DOES_BLIP_EXIST UINT32_C(0x82D626E8)
#define IS_WAYPOINT_ACTIVE UINT32_C(0x82D62730)
#define SET_BLIP_COLOUR UINT32_C(0x82D62060)
#define BEGIN_TEXT_PRINT UINT32_C(0x82D60B88)
#define ADD_TEXT_SUBSTRING UINT32_C(0x82D60E40)
#define END_TEXT_PRINT UINT32_C(0x82D60B98)
#define GET_PLAYER_GROUP UINT32_C(0x82DB1C40)
#define SET_PED_AS_GROUP_MEMBER UINT32_C(0x82DD2810)
#define IS_PED_GROUP_MEMBER UINT32_C(0x82DD2850)
#define CREATE_STORY_PED UINT32_C(0x82DAE978)
#define ROAD_CAR_MODEL UINT32_C(0x82DB9C10)
#define MOVE_CHOP UINT32_C(0x82D78390)
#define CHOP_MODEL UINT32_C(0x14EC17EA)

static uint32_t mission_blip, blip_retry_at;
static bool route_enabled, objective_seen, arrived, chop_picked_up, chop_requested;
static uint32_t chop, chop_retry_at;
static bool chop_reunion;
static uint32_t storm_started, approach_retry;
static bool sandy_leg;
static bool storm_active, arrival_storm_started;
#define CLEAR_PERSISTENT_WEATHER UINT32_C(0x82D50BE8)
#define SET_WEATHER_NOW UINT32_C(0x82D66270)

/* En las pruebas de Linux la ruta se compila sin el registro: sus eventos no hacen nada. */
#ifndef LSZ_TRACE_H
#define lsz_trace_event(...) ((void)0)
#endif

/* Tiempo sentado al volante antes de empezar el viaje (las pruebas de Linux lo ponen a 0). */
#ifndef LSZ_SEAT_SETTLE_MS
#define LSZ_SEAT_SETTLE_MS 1500
#endif

static uint32_t seated_since;

static void sandy_storm_start(uint32_t time)
{
    if (storm_active) return;
    (void)CALL(SET_WEATHER, (uintptr_t)"THUNDER");
    storm_started = time;
    storm_active = true;
}

static void sandy_storm_update(uint32_t time)
{
    if (!storm_active || time - storm_started < 300000u) return;
    (void)CALL0(CLEAR_PERSISTENT_WEATHER);
    (void)CALL(SET_WEATHER_NOW, (uintptr_t)"CLEAR");
    storm_active = false;
}

static void sandy_objective(const char *text)
{
    (void)CALL(BEGIN_TEXT_PRINT, (uintptr_t)"STRING");
    (void)CALL(ADD_TEXT_SUBSTRING, (uintptr_t)text);
    (void)CALL(END_TEXT_PRINT, 6500, 1);
}

static void sandy_reset(void)
{
    seated_since = 0;
    sandy_leg = false;
    approach_retry = mission_blip = blip_retry_at = storm_started = 0;
    storm_active = arrival_storm_started = false;
    route_enabled = objective_seen = arrived = chop_picked_up = chop_requested = false;
    chop = chop_retry_at = 0;
    chop_reunion = false;
}

static void forget_route(void)
{
    if (mission_blip && CALL(DOES_BLIP_EXIST, mission_blip)) {
        if (route_enabled) (void)CALL(SET_BLIP_ROUTE, mission_blip, 0);
        (void)CALL(REMOVE_BLIP, (uintptr_t)&mission_blip);
    }
    mission_blip = 0;
    route_enabled = false;
    objective_seen = false;
}

static uint32_t find_chop(uint32_t player)
{
    enum { SEARCH_LIMIT = 20 };
    uint32_t list[SEARCH_LIMIT + 1];
    list[0] = SEARCH_LIMIT;
    const unsigned count = CALL(LSZ_PED_NEARBY, player, (uintptr_t)list, UINT32_MAX);
    for (unsigned i = 1; i <= count && i <= SEARCH_LIMIT; ++i) {
        const uint32_t ped = list[i];
        if (ped && CALL(PED_MODEL, ped) == CHOP_MODEL && !CALL(ENTITY_DEAD, ped, 0) &&
            !CALL(LSZ_MISSION_ENTITY, ped)) return ped;
    }
    return 0;
}

static bool recruit_chop(uint32_t time, uint32_t player, bool beside_player)
{
    if (chop_retry_at && (int32_t)(time - chop_retry_at) < 0) return false;
    chop_retry_at = time + 1000;
    if (chop && (!CALL(LSZ_EXISTS, chop) || CALL(ENTITY_DEAD, chop, 0))) chop = 0;
    if (!chop) chop = find_chop(player);
    if (!chop) {
        if (!chop_requested) {
            (void)CALL(LSZ_REQUEST_MODEL, CHOP_MODEL);
            chop_requested = true;
        }
        if (!CALL(LSZ_MODEL_LOADED, CHOP_MODEL)) return false;
        if (beside_player) {
            // En Vinewood aparece junto a Franklin (la mansión no tiene la caseta de Strawberry).
            LszVector at = VECTOR(LSZ_WAYPOINT_OFFSET, player, lsz_float(1.5f), lsz_float(-2.0f), 0);
            chop = CALL(CREATE_STORY_PED, 28, CHOP_MODEL, at.x, at.y, at.z, lsz_float(90.0f), 0, 0);
        } else {
            chop = CALL(CREATE_STORY_PED, 28, CHOP_MODEL, lsz_float(-13.3f), lsz_float(-1440.6f),
                        lsz_float(31.1f), lsz_float(90.0f), 0, 0);
        }
        if (!chop) return false;
    }
    if (chop_requested) {
        (void)CALL(LSZ_RELEASE_MODEL, CHOP_MODEL);
        chop_requested = false;
    }
    const uint32_t group = CALL(GET_PLAYER_GROUP, CALL0(PLAYER_ID));
    if ((int32_t)group < 0) return false;
    if (!CALL(IS_PED_GROUP_MEMBER, chop, group)) {
        (void)CALL(SET_PED_AS_GROUP_MEMBER, chop, group);
    }
    return CALL(IS_PED_GROUP_MEMBER, chop, group) != 0;
}

static void reunite_chop(uint32_t player)
{
    if (!chop_reunion || !scene_alive(player) || CALL(PED_MODEL, player) != FRANKLIN ||
        CALL(LSZ_PED_IN_VEHICLE, player, 1)) return;
    LszVector point = VECTOR(LSZ_WAYPOINT_OFFSET, player, lsz_float(1.5f), lsz_float(-2.0f), 0);
    if (!scene_alive(chop)) {
        if (!chop_requested) {
            (void)CALL(LSZ_REQUEST_MODEL, CHOP_MODEL);
            chop_requested = true;
        }
        if (!CALL(LSZ_MODEL_LOADED, CHOP_MODEL)) return;
        chop = CALL(CREATE_STORY_PED, 28, CHOP_MODEL, point.x, point.y, point.z, 0, 0, 0);
        if (!chop) return;
        (void)CALL(LSZ_RELEASE_MODEL, CHOP_MODEL);
        chop_requested = false;
        uint32_t group = CALL(GET_PLAYER_GROUP, CALL0(PLAYER_ID));
        if ((int32_t)group >= 0) (void)CALL(SET_PED_AS_GROUP_MEMBER, chop, group);
    } else if (!CALL(LSZ_PED_IN_VEHICLE, chop, 1)) {
        (void)CALL(MOVE_CHOP, chop, point.x, point.y, point.z, 0, 0, 0, 0);
    } else return;
    chop_reunion = false;
}


static void sandy_route_update(uint32_t time, uint32_t player)
{
    if (arrived || !player || CALL(ENTITY_DEAD, player, 0)) return;
    const uint32_t model = CALL(PED_MODEL, player);
    if (model != FRANKLIN && model != TREVOR) return;
    const uint32_t x = lsz_float(-14.38f), y = lsz_float(-1438.51f), z = lsz_float(31.2f);

    if (model == FRANKLIN && chop_picked_up && !scene_alive(chop)) chop_picked_up = false;
    // Chop se recoge en la casa de Strawberry o, desde la V2.30, también en la mansión de Vinewood.
    const bool at_vinewood = CALL(ENTITY_AT_COORD, player, lsz_float(7.0f), lsz_float(536.0f), lsz_float(176.0f),
                                  lsz_float(45), lsz_float(45), lsz_float(15), 0, 1, 0) != 0;
    if (model == FRANKLIN && !chop_picked_up && objective_seen &&
        (at_vinewood || CALL(ENTITY_AT_COORD, player, x, y, z, lsz_float(18), lsz_float(18),
                             lsz_float(8), 0, 1, 0)) && recruit_chop(time, player, at_vinewood)) {
        lsz_trace_event("ruta: Chop recogido en %s", at_vinewood ? "Vinewood" : "Strawberry");
        chop_picked_up = true;
    }

    bool ready_to_board = model == TREVOR || chop_picked_up;
    if (ready_to_board != sandy_leg) {
        forget_route();
        sandy_leg = ready_to_board;
        approach_retry = 0;
    }
    if (!objective_seen) {
        sandy_objective(ready_to_board ? "Sube al vehiculo." : "Recoge a Chop.");
        objective_seen = true;
        blip_retry_at = time;
    }
    if (ready_to_board) {
        uint32_t car = CALL(SCENE_CAR, player, 0);
        // V2.26: el viaje no empieza mientras el jugador se está subiendo (animación de entrar, sacar al taxista…).
        // Solo cuando ya está sentado del todo al volante y sigue así durante 1,5 s.
        const bool seated = car && CALL(LSZ_PED_IN_VEHICLE, player, 0) && CALL(SCENE_DRIVER, car, UINT32_MAX) == player;
        if (!seated) {
            if (seated_since) lsz_trace_event("ruta: el jugador ya no esta sentado al volante");
            seated_since = 0;
            return;
        }
        if (!seated_since) {
            seated_since = time ? time : 1;
            lsz_trace_event("ruta: jugador sentado al volante de %08X (modelo %08X); espera %u ms", (unsigned)car,
                            (unsigned)CALL(PED_MODEL, car), (unsigned)LSZ_SEAT_SETTLE_MS);
            if (LSZ_SEAT_SETTLE_MS) return;
        }
        if ((int32_t)(time - seated_since) < LSZ_SEAT_SETTLE_MS) return;
        if (!CALL(ROAD_CAR_MODEL, CALL(PED_MODEL, car))) return;
        if (approach_retry && (int32_t)(time - approach_retry) < 0) return;
        approach_retry = time + 2000;
        lsz_trace_event("ruta: empieza el viaje automatico");
        if (scene_start(time, player, car)) {
            arrival_storm_started = false;
            forget_route();
            sandy_objective("Rumbo al desierto de Trevor.");
        }
        return;
    }
    if (mission_blip && !CALL(DOES_BLIP_EXIST, mission_blip)) {
        mission_blip = 0;
        route_enabled = false;
    }
    if (!mission_blip && (int32_t)(time - blip_retry_at) >= 0) {
        blip_retry_at = time + 2500;
        mission_blip = CALL(ADD_BLIP_FOR_COORD, x, y, z);
        if (mission_blip) (void)CALL(SET_BLIP_COLOUR, mission_blip, 5);
    }
    if (!mission_blip) return;
    const bool show_route = !CALL0(IS_WAYPOINT_ACTIVE);
    if (show_route != route_enabled) {
        (void)CALL(SET_BLIP_ROUTE, mission_blip, show_route);
        route_enabled = show_route;
    }
}

#endif
