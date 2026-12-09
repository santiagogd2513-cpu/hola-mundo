#include "../refuges.c"

#include <assert.h>
#include <stdio.h>

enum { PLAYER = 1, CAR = 2 };
static unsigned pulses, lookups;
static bool occupied, nearby_rear = true;
static uint32_t local_y, speed, last_speed, key_status = UINT32_C(0x800710d2);
static PushKeystroke next_key;

uint32_t lsz_native(uint32_t address, const uint32_t *args, unsigned count)
{
    switch (address) {
    case LSZ_EXISTS: return args[0] == CAR;
    case CLOSEST_VEHICLE: ++lookups; return CAR;
    case ENTITY_SPEED: return speed;
    case ENTITY_MODEL: return 123;
    case MODEL_IS_CAR: return args[0] == 123;
    case VEHICLE_PASSENGERS: return 2;
    case GET_OCCUPANT: return args[1] == 1 && occupied;
    case LSZ_ENTITY_AT_COORD: return nearby_rear;
    case BONE_INDEX: return 8;
    case VEHICLE_FORWARD_SPEED:
        assert(args[0] == CAR && count == 2);
        last_speed = args[1];
        return ++pulses;
    default: return 0;
    }
}

LszVector lsz_vector_native(uint32_t address, const uint32_t *args, unsigned count)
{
    (void)args;
    (void)count;
    return (LszVector){0, address == ENTITY_LOCAL_OFFSET ? local_y : lsz_float(9.0f), 0};
}

static uint32_t simulated_key(uint32_t user, uint32_t flags, PushKeystroke *event)
{
    assert(user == 0xff && flags == 2);
    if (!next_key.key) return key_status;
    *event = next_key;
    next_key.key = 0;
    return 0;
}

uint32_t XexGetModuleHandle(const char *name, HANDLE *handle)
{
    assert(name);
    *handle = 1;
    return 0;
}

NTSTATUS XexGetProcedureAddress(HANDLE handle, uint32_t ordinal, void **address)
{
    assert(handle == 1 && ordinal == 0x193);
    *address = (void *)(uintptr_t)simulated_key;
    return 0;
}

int main(void)
{
    local_y = lsz_float(0.5f);   // al costado (puerta): no empuja
    assert(!update_vehicle_push(100, PLAYER, true) && !pulses);
    local_y = lsz_float(2.0f);   // V2.52: delante del capo empuja hacia atras
    next_push_check = 0;
    assert(update_vehicle_push(150, PLAYER, true) && pulses == 1 && last_speed == (lsz_float(0.65f) | 0x80000000u));
    assert(!update_vehicle_push(151, PLAYER, false));
    next_push_check = 0;
    pulses = 0;
    lookups = 0;
    push_vehicle = 0;
    local_y = lsz_float(-2.0f);
    assert(update_vehicle_push(200, PLAYER, true) && pulses == 1 && last_speed == lsz_float(0.65f));
    speed = lsz_float(0.65f);
    assert(update_vehicle_push(299, PLAYER, true) && pulses == 1);
    assert(update_vehicle_push(300, PLAYER, true) && pulses == 2 && last_speed == lsz_float(1.3f));
    assert(lookups == 1);
    assert(!update_vehicle_push(301, PLAYER, false) && pulses == 2);
    occupied = true;
    assert(!update_vehicle_push(400, PLAYER, true) && pulses == 2);
    occupied = false;
    nearby_rear = false;
    assert(!update_vehicle_push(500, PLAYER, true) && pulses == 2);
    nearby_rear = true;
    speed = lsz_float(4.0f);
    assert(!update_vehicle_push(600, PLAYER, true) && pulses == 2);

    next_key = (PushKeystroke){'G', 0, 1, 0, 0};
    assert(read_push_key() && read_push_key());
    next_key = (PushKeystroke){'G', 0, 2, 0, 0};
    assert(!read_push_key());
    next_key = (PushKeystroke){'G', 0, 1, 0, 0};
    assert(read_push_key());
    key_status = 1167;
    assert(!read_push_key());
    puts("Empuje: baul y capo (Y mantenida), velocidad, ocupación, liberación y teclado: OK");
}
