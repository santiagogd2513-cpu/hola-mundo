#ifndef LSZ_PARKOUR_H
#define LSZ_PARKOUR_H

#define START_LEDGE_PROBE UINT32_C(0x82DD91F0)
#define LEDGE_PROBE_RESULT UINT32_C(0x82DD9400)
#define CLIMB_OBSTACLE UINT32_C(0x82DB8348)
#define PED_CLIMBING UINT32_C(0x82DD1FF0)
#define PED_RAGDOLL UINT32_C(0x82DD41E0)
#define PED_JUMPING UINT32_C(0x82DD1FB0)
#define PED_FALLING UINT32_C(0x82DD1F70)

static uint32_t ledge_probes[3], parkour_scan, ledge_time, climb_time;
static bool ledge_ready, climb_used;

static void parkour_reset(void)
{
    for (unsigned i = 0; i < 3; ++i) ledge_probes[i] = 0;
    ledge_ready = climb_used = false;
    parkour_scan = ledge_time = climb_time = 0;
}

static uint32_t ledge_probe(uint32_t player, float from_y, float from_z, float to_y, float to_z)
{
    const LszVector from = VECTOR(LSZ_WAYPOINT_OFFSET, player, 0, lsz_float(from_y), lsz_float(from_z));
    const LszVector to = VECTOR(LSZ_WAYPOINT_OFFSET, player, 0, lsz_float(to_y), lsz_float(to_z));
    return CALL(START_LEDGE_PROBE, from.x, from.y, from.z, to.x, to.y, to.z, 17, player, 7);
}

static bool probe_hit(uint32_t *probe, bool *hit, bool *valid, bool require_floor)
{
    if (!*probe) return true;
    uint32_t collided = 0, entity = 0;
    LszVector position = {0,0,0}, normal = {0,0,0};
    const uint32_t status = CALL(LEDGE_PROBE_RESULT, *probe, (uintptr_t)&collided,
                                (uintptr_t)&position, (uintptr_t)&normal, (uintptr_t)&entity);
    if (status == 1) return false;
    *probe = 0;
    *valid = status == 2;
    *hit = *valid && collided && (!require_floor ||
           (normal.z >= lsz_float(0.56f) && normal.z <= lsz_float(1.01f)));
    return true;
}

static bool parkour_update(uint32_t time, uint32_t player, bool up, bool held, bool pressed,
                           bool touching_air)
{
    static bool hit[3], valid[3];
    if (!held) climb_used = false;
    const bool moving = up || held;
    if (!moving || CALL(PED_RAGDOLL, player) || CALL(PED_CLIMBING, player) ||
        (touching_air && !CALL(PED_JUMPING, player) && !CALL(PED_FALLING, player))) {
        ledge_ready = false;
        return false;
    }
    bool pending = false;
    for (unsigned i = 0; i < 3; ++i) {
        if (!probe_hit(&ledge_probes[i], &hit[i], &valid[i], i == 2)) pending = true;
    }
    if (pending && time - parkour_scan >= 350u) {
        parkour_reset();
        return false;
    }
    if (!pending && (!parkour_scan || time - parkour_scan >= 160u)) {
        ledge_ready = valid[0] && valid[1] && valid[2] &&
                      parkour_scan && time - parkour_scan <= 320u &&
                      hit[0] && !hit[1] && hit[2];
        if (ledge_ready) ledge_time = time;
        parkour_scan = time;
        ledge_probes[0] = ledge_probe(player, 0.12f, -0.25f, 1.35f, -0.25f);
        ledge_probes[1] = ledge_probe(player, 0.12f, 1.05f, 1.35f, 1.05f);
        ledge_probes[2] = ledge_probe(player, 1.25f, 1.04f, 1.25f, -0.15f);
        for (unsigned i = 0; i < 3; ++i) hit[i] = valid[i] = false;
    }
    if (!ledge_ready || time - ledge_time > 200u || climb_used ||
        (climb_time && time - climb_time < 800u)) return false;
    if (pressed || (touching_air && held)) {
        climb_used = true;
        climb_time = time;
        (void)CALL(CLIMB_OBSTACLE, player, 0);
        return true;
    }
    return false;
}

#endif
