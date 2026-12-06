#include "../phase_one.h"

#include <assert.h>
#include <stdio.h>

static uint32_t fake_native(uint32_t entry, const uintptr_t *args, unsigned count);
#undef CALL
#define CALL(entry, ...) fake_native(entry, (uintptr_t[]){__VA_ARGS__}, \
    sizeof((uintptr_t[]){__VA_ARGS__}) / sizeof(uintptr_t))
#include "../parkour.h"

static unsigned handles, climbs;
static bool ceiling, no_floor, invalid, stuck, falling;

LszVector lsz_vector_native(uint32_t entry, const uint32_t *args, unsigned count)
{
    assert(entry == LSZ_WAYPOINT_OFFSET && count == 4);
    return (LszVector){args[1], args[2], args[3]};
}

static uint32_t fake_native(uint32_t entry, const uintptr_t *args, unsigned count)
{
    switch (entry) {
    case PED_RAGDOLL:
    case PED_CLIMBING:
    case PED_JUMPING:
        return 0;
    case PED_FALLING: return falling;
    case START_LEDGE_PROBE:
        assert(count == 9 && args[6] == 17 && args[7] == 21);
        return ++handles;
    case LEDGE_PROBE_RESULT: {
        assert(count == 5 && args[0] >= 1);
        const unsigned ray = (args[0] - 1) % 3;
        *(uint32_t *)args[1] = ray == 0 || (ray == 1 && ceiling) || (ray == 2 && !no_floor);
        ((LszVector *)args[3])->z = lsz_float(1.0f);
        return stuck ? 1 : (invalid && ray == 1 ? 0 : 2);
    }
    case CLIMB_OBSTACLE:
        assert(count == 2 && args[0] == 21 && !args[1]);
        return ++climbs;
    default:
        assert(false);
        return 0;
    }
}

static void probe(uint32_t time)
{
    parkour_reset();
    handles = 0;
    assert(!parkour_update(time, 21, true, false, false, false));
    assert(handles == 3);
}

int main(void)
{
    probe(100);
    assert(parkour_update(270, 21, true, true, true, false));
    assert(!parkour_update(280, 21, true, true, false, false));
    assert(climbs == 1);
    ceiling = true;
    probe(1000);
    assert(!parkour_update(1170, 21, true, true, true, false));
    ceiling = false;
    no_floor = true;
    probe(2000);
    assert(!parkour_update(2170, 21, true, true, true, false));
    no_floor = false;
    invalid = true;
    probe(3000);
    assert(!parkour_update(3170, 21, true, true, true, false));
    invalid = false;
    stuck = true;
    probe(4000);
    assert(!parkour_update(4370, 21, true, true, true, false));
    stuck = false;
    falling = true;
    probe(5000);
    assert(parkour_update(5170, 21, true, true, false, true));
    assert(climbs == 2);
    puts("Parkour: pared, espacio superior, apoyo, espera y agarre asistido: OK");
}
