#include "phase_one.h"
#include "storage.h"
#include "pickup_hold.h"
#include "trace.h"

#include <stddef.h>
#include "xsdk/plugin.h"

#define ENTITY_MODEL UINT32_C(0x82D8A300)
#define ENTITY_HEADING UINT32_C(0x82D774E0)
#define SET_HEADING UINT32_C(0x82D783F8)
#define SET_COORDS UINT32_C(0x82D78390)
#define CLOSEST_OBJECT UINT32_C(0x82DC04E0)
#define CREATE_OBJECT UINT32_C(0x82E03B30)
#define ATTACH UINT32_C(0x82D78030)
#define DETACH UINT32_C(0x82D8A340)
#define ATTACHED_TO UINT32_C(0x82D77C30)
#define FREEZE UINT32_C(0x82D780C0)
#define COLLISION UINT32_C(0x82D78350)
#define SET_OWNED UINT32_C(0x82D84DC8)
#define DELETE_OBJECT UINT32_C(0x82DC03F8)
#define DISABLE_ACTION UINT32_C(0x82DAD120)
#define CLOSEST_VEHICLE UINT32_C(0x82E0EDD0)
#define PED_ON_FOOT UINT32_C(0x82DD1B08)
#define IN_AIR UINT32_C(0x82D77CB8)
#define ENTITY_SPEED UINT32_C(0x82D777F8)
#define ROTATE_ENTITY UINT32_C(0x82D785E8)
#define ENTITY_ROLL UINT32_C(0x82D77710)
#define VEHICLE_PASSENGERS UINT32_C(0x82DF40F0)
#define GET_OCCUPANT UINT32_C(0x82DF47C8)
#define LAST_PLAYER_VEHICLE UINT32_C(0x82DB1E40)
#define GROUND_VEHICLE UINT32_C(0x82DF3F40)
#define MODEL_IS_CAR UINT32_C(0x82DB9C10)
#define GROUND_HEIGHT UINT32_C(0x82D667D8)
#define MODEL_VALID UINT32_C(0x82DB5FC8)
#define GROUND_OBJECT UINT32_C(0x82DC0408)
#define DRAW_MARKER UINT32_C(0x82D8ACF8)
#define HELP_BEGIN UINT32_C(0x82D60CD0)
#define HELP_END UINT32_C(0x82D60CE0)
#define HELP_TEXT UINT32_C(0x82D60E40)
#define BONE_INDEX UINT32_C(0x82D78060)
#define BONE_POSITION UINT32_C(0x82D77938)
#define DOOR_DAMAGED UINT32_C(0x82DF5CB8)
#define BREAK_DOOR UINT32_C(0x82DF59B8)
#define IS_ATTACHED UINT32_C(0x82D77B30)
/* V2.31: estas tres estaban mal escritas (0x82DC…, en mitad de otra función) desde la V2.25 y colgaban el juego
 * al empezar el brote en cuanto había un auto cerca: era el cuelgue de «pulsar Y o moverse». */
#define MODEL_IS_BOAT UINT32_C(0x82DB9A78)
#define MODEL_IS_PLANE UINT32_C(0x82DB9B00)
#define MODEL_IS_HELI UINT32_C(0x82DB9B88)
#define TYRE_BURST UINT32_C(0x82DF4890)
#define BURST_TYRE UINT32_C(0x82DF4AB0)
#define PLATE_TEXT UINT32_C(0x82DF4EE8)
#define TRAILER_VEHICLE UINT32_C(0x82DF6F48)
#define REQUEST_CLIP_DICT UINT32_C(0x82DB6118)
#define CLIP_DICT_READY UINT32_C(0x82DB6128)
#define RELEASE_CLIP_DICT UINT32_C(0x82DB6168)
#define PLAY_SALVAGE_CLIP UINT32_C(0x82DE62B0)
#define STOP_SALVAGE_CLIP UINT32_C(0x82E01698)
#define VEHICLE_FORWARD_SPEED UINT32_C(0x82DF48E8)
#define ENTITY_LOCAL_OFFSET UINT32_C(0x82D77600)
#define PED_BONE UINT32_C(0x82DD5E80)
#define SET_VELOCITY UINT32_C(0x82D78630)
#define RELEASE_OBJECT UINT32_C(0x82D782D8)

#include "parkour.h"

enum { FLOOR, DOOR, WINDOW, LEVEL_COUNT };
enum { PLACEMENTS = 48, BED_SLOTS = 8, YARD_STOCK = 6 };
#define REFUGE_SAVE UINT32_C(0x4c535a31)

typedef struct { float x, y, z; } Home;
static const Home homes[] = {
    {-14.38f, -1438.51f, 31.20f}, // casa de la tía de Franklin
    {7.12f, 536.62f, 175.03f},    // casa de Franklin en Vinewood
    {-813.60f, 179.47f, 71.15f}, // casa de Michael
    {1972.61f, 3817.04f, 32.43f} // caravana de Trevor
};

static const char *const salvage_models[] = {
    "prop_barrier_work05", "prop_barrier_work01a", "prop_fnclink_03e",
    "prop_fncsec_03a", "prop_car_door_01", "prop_car_bonnet_01", "prop_car_boot_01",
    "prop_wheel_tyre", "prop_wheel_rim_01", "prop_brick_01", "p_num_plate_01"
};

typedef struct {
    LszVector position;
    uint32_t heading, model, home;
} Placement;

typedef struct {
    uint32_t magic, generation, yard_claimed;
    Placement pieces[PLACEMENTS];
    uint32_t checksum;
} RefugeSave;

static RefugeSave saved, scratch;
static uint32_t objects[PLACEMENTS];
enum { TRUCK_COUNT = 3, NO_PANEL = 0 };
typedef struct { uint32_t vehicle, cargo[BED_SLOTS]; } TruckLoad;
typedef struct { uint32_t entity; unsigned panel; } Pickup;
static TruckLoad loads[TRUCK_COUNT];
static uint32_t yard_objects[YARD_STOCK];
static unsigned yard_request = YARD_STOCK;
static bool exit_settling;
static uint32_t carried, carrier, interaction_player, exit_settle_at;
/* V2.57: el auto del que salió la pieza que cargas (no se ofrece volver a ponérsela) y el auto más cercano para
 * cambiar piezas con daño (shared/damage_core.h). */
static uint32_t spare_source, spare_car, next_spare_check;
static Pickup focused;
static LszPickupHold hold;
static uint32_t nearby_truck;
static unsigned interaction_home;
static uint32_t next_focus, next_restore, panel_model, next_hint;
static unsigned hint_type;
static uint32_t requested_at, next_save;
static unsigned requesting = PLACEMENTS;
static unsigned level;
static bool initialized, changed;
static uint16_t last_buttons;
static uint32_t push_vehicle, next_push_check, last_key_poll;
static LszVector push_marker;
static bool pushing, push_key_down, push_front;
// V2.52: mantener Y junto a un auto volcado lo endereza (antes LB + Y, que abre el menu de armas).
static uint32_t flip_vehicle, next_flip_check, flip_since;
enum { FLIP_HOLD_MS = 600 };

typedef struct {
    uint16_t key, unicode, flags;
    uint8_t user, hid;
} PushKeystroke;
typedef uint32_t (*ReadKeystroke)(uint32_t, uint32_t, PushKeystroke *);
_Static_assert(sizeof(PushKeystroke) == 8, "XAM keyboard event");

static bool read_push_key(void)
{
    static ReadKeystroke read_key;
    static bool looked_up;
    enum { XAM_KEYSTROKE = 0x193, KEYBOARD = 2, KEY_DOWN = 1, KEY_UP = 2 };
    if (!looked_up) {
        HANDLE module = 0;
        void *address = NULL;
        if (!XexGetModuleHandle("xam.xex", &module) && module &&
            !XexGetProcedureAddress(module, XAM_KEYSTROKE, &address)) {
            read_key = (ReadKeystroke)(uintptr_t)address;
        }
        looked_up = true;
    }
    if (!read_key) return false;
    for (unsigned i = 0; i < 8; ++i) {
        PushKeystroke event;
        const uint32_t status = read_key(0xff, KEYBOARD, &event);
        if (status) {
            if (status != 0x10d2u && status != UINT32_C(0x800710d2)) {
                push_key_down = false;
            }
            break;
        }
        if (event.key != 'G' && event.hid != 0x0a) continue;
        if (event.flags & KEY_UP) push_key_down = false;
        else if (event.flags & KEY_DOWN) push_key_down = true;
    }
    return push_key_down;
}

static const uint16_t take_text[] = u"Los Santos Zombi: pieza recogida";
static const uint16_t place_text[] = u"Los Santos Zombi: defensa colocada";
static const uint16_t truck_text[] = u"Los Santos Zombi: pieza en la volqueta";
static const uint16_t no_camp_text[] = u"Los Santos Zombi: coloca piezas en un refugio";
static const uint16_t full_text[] = u"Los Santos Zombi: refugios llenos";
static const uint16_t truck_full_text[] = u"Los Santos Zombi: no hay espacio para cargar esta pieza";
static const uint16_t preserve_text[] = u"Los Santos Zombi: no se pudo guardar el refugio";

static uint32_t model_hash(const char *name)
{
    uint32_t hash = 0;
    for (; *name; ++name) {
        hash += (uint8_t)*name;
        hash *= 1025u;
        hash ^= hash >> 6;
    }
    hash *= 9u;
    hash ^= hash >> 11;
    return hash * 32769u;
}

static bool known_model(uint32_t hash)
{
    for (unsigned i = 0; i < sizeof(salvage_models) / sizeof(*salvage_models); ++i) {
        if (model_hash(salvage_models[i]) == hash) return true;
    }
    return false;
}

bool lsz_refuge_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
    return exact_code(PED_BONE, 0x5ccb70f2) && exact_code(SET_VELOCITY, 0x088f2086) &&
           exact_code(RELEASE_OBJECT, 0xf528a907) &&
           exact_code(DRAW_MARKER, 0xeeb52fa7) && exact_code(HELP_BEGIN, 0x4046b858) &&
           exact_code(HELP_END, 0x3538d4a1) && exact_code(HELP_TEXT, 0x09c69394) &&
           exact_code(BONE_INDEX, 0x915915c0) && exact_code(BONE_POSITION, 0xad568bd2) &&
           exact_code(DOOR_DAMAGED, 0x915915c0) && exact_code(BREAK_DOOR, 0x0decc6fe) &&
           exact_code(IS_ATTACHED, 0xd753f60f) && exact_code(DISABLE_ACTION, 0x9c06c745) &&
           exact_code(START_LEDGE_PROBE, 0x69984615) && exact_code(LEDGE_PROBE_RESULT, 0xb6bc1e4d) &&
           exact_code(CLIMB_OBSTACLE, 0xa147402c) && exact_code(PED_CLIMBING, 0x81fe386d) &&
           exact_code(PED_RAGDOLL, 0x61692fa9) && exact_code(PED_FALLING, 0xae00bc48) &&
           exact_code(PED_JUMPING, 0xb600c8e0) &&
           exact_code(MODEL_IS_BOAT, 0xf6526bf3) &&
           exact_code(MODEL_IS_PLANE, 0xf6526bf3) &&
           exact_code(MODEL_IS_HELI, 0xf6526bf3) &&
           exact_code(TYRE_BURST, 0xf663ad25) &&
           exact_code(BURST_TYRE, 0xc12de5c8) &&
           exact_code(PLATE_TEXT, 0x8484c0d4) &&
           exact_code(GET_OCCUPANT, 0x915915c0) &&
           exact_code(VEHICLE_FORWARD_SPEED, 0x103e3ca1) &&
           exact_code(ENTITY_LOCAL_OFFSET, 0x33983abe) &&
           exact_code(TRAILER_VEHICLE, 0x915915c0) &&
           exact_code(STOP_SALVAGE_CLIP, 0xfc904d8a);
}

static bool entity_live(uint32_t handle) { return handle && CALL(LSZ_EXISTS, handle); }
static bool due(uint32_t time, uint32_t when) { return (int32_t)(time - when) >= 0; }

static unsigned current_home(uint32_t player)
{
    for (unsigned n = 0; n < sizeof(homes) / sizeof(*homes); ++n) {
        const Home *h = &homes[n];
        if (CALL(LSZ_ENTITY_AT_COORD, player, lsz_float(h->x), lsz_float(h->y), lsz_float(h->z),
                 lsz_float(63.0f), lsz_float(63.0f), lsz_float(20.0f), 0, 1, 0)) return n + 1;
    }
    return 0;
}

static uint32_t checksum(const RefugeSave *data)
{
    const uint8_t *bytes = (const uint8_t *)data;
    uint32_t value = UINT32_C(2166136261);
    for (size_t i = 0; i < offsetof(RefugeSave, checksum); ++i) value = (value ^ bytes[i]) * 16777619u;
    return value;
}

static bool transfer(RefugeSave *data, unsigned slot, bool writing)
{
    char path[LSZ_PATH_CAPACITY];
    const char *filename = slot ? "LosSantosZombi-Casas-B.dat" : "LosSantosZombi-Casas-A.dat";
    if (!lsz_storage_path(path, filename)) return false;
    uint16_t size = 0;
    while (path[size]) ++size;
    const ANSI_STRING name = {
        .length = size, .maximum_length = size + 1, .pointer = path,
    };
    const OBJECT_ATTRIBUTES attr = {.name = &name};
    IO_STATUS_BLOCK io;
    HANDLE file = 0;
    const uint32_t access = SYNCHRONIZE | (writing ? GENERIC_WRITE : GENERIC_READ);
    if (!NT_SUCCESS(NtCreateFile(&file, access, &attr, &io, NULL, FILE_ATTRIBUTE_NORMAL,
                                 FILE_SHARE_READ, writing ? FILE_OVERWRITE_IF : FILE_OPEN,
                                 FILE_SYNCHRONOUS_IO_NONALERT | FILE_NON_DIRECTORY_FILE))) return false;
    const uint64_t offset = 0;
    NTSTATUS status = writing ?
        NtWriteFile(file, 0, NULL, NULL, &io, data, sizeof(*data), &offset) :
        NtReadFile(file, 0, NULL, NULL, &io, data, sizeof(*data), &offset);
    const bool complete = NT_SUCCESS(status) && io.information == sizeof(*data);
    if (writing && complete) status = NtFlushBuffersFile(file, &io);
    (void)NtClose(file);
    return complete && NT_SUCCESS(status);
}

static bool valid_save(const RefugeSave *data)
{
    if (data->magic != REFUGE_SAVE || checksum(data) != data->checksum ||
        data->yard_claimed >= (1u << YARD_STOCK)) return false;
    for (unsigned i = 0; i < PLACEMENTS; ++i) {
        const Placement *p = &data->pieces[i];
        if (!p->model) continue;
        if (!known_model(p->model) || p->home == 0 || p->home > sizeof(homes) / sizeof(*homes) ||
            (p->position.x & 0x7fffffffu) > lsz_float(10000.0f) ||
            (p->position.y & 0x7fffffffu) > lsz_float(10000.0f) ||
            (p->position.z & 0x7fffffffu) > lsz_float(500.0f) ||
            p->heading > lsz_float(360.0f)) return false;
    }
    return true;
}

static void read_refuges(void)
{
    bool has_save = transfer(&saved, 0, false) && valid_save(&saved);
    if (transfer(&scratch, 1, false) && valid_save(&scratch) &&
        (!has_save || (int32_t)(scratch.generation - saved.generation) > 0)) {
        uint8_t *out = (uint8_t *)&saved;
        const uint8_t *in = (const uint8_t *)&scratch;
        for (unsigned i = 0; i < sizeof(saved); ++i) out[i] = in[i];
        has_save = true;
    }
    if (!has_save) {
        for (unsigned i = 0; i < PLACEMENTS; ++i) saved.pieces[i].model = 0;
        saved.magic = REFUGE_SAVE;
        saved.generation = 0;
        saved.yard_claimed = 0;
    }
    initialized = true;
}

static void save_refuges(void)
{
    ++saved.generation;
    saved.checksum = checksum(&saved);
    if (transfer(&saved, saved.generation & 1u, true)) changed = false;
    else {
        --saved.generation;
        lsz_show(preserve_text);
    }
}

static void restore_objects(uint32_t time, unsigned home)
{
    if (requesting < PLACEMENTS) {
        const Placement *p = &saved.pieces[requesting];
        if (!p->model || p->home != home || due(time, requested_at + 5000)) {
            if (p->model) (void)CALL(LSZ_RELEASE_MODEL, p->model);
            requesting = PLACEMENTS;
            return;
        }
        if (!CALL(LSZ_MODEL_LOADED, p->model)) return;
        uint32_t object = CALL(CREATE_OBJECT, p->model, p->position.x, p->position.y,
                               p->position.z, 0, 0, 1);
        if (object) {
            (void)CALL(SET_HEADING, object, p->heading);
            (void)CALL(FREEZE, object, 1);
            objects[requesting] = object;
        }
        (void)CALL(LSZ_RELEASE_MODEL, p->model);
        requesting = PLACEMENTS;
        return;
    }
    if (!home) return;
    for (unsigned i = 0; i < PLACEMENTS; ++i) {
        const Placement *p = &saved.pieces[i];
        if (p->model && p->home == home && !entity_live(objects[i])) {
            requesting = i;
            requested_at = time;
            (void)CALL(LSZ_REQUEST_MODEL, p->model);
            break;
        }
    }
}

static bool yard_range(uint32_t player, float range)
{
    return CALL(LSZ_ENTITY_AT_COORD, player, lsz_float(2351.5f), lsz_float(3132.96f),
                lsz_float(48.2f), lsz_float(range), lsz_float(range),
                lsz_float(25.0f), 0, 1, 0) != 0;
}

static void supply_yard(uint32_t player)
{
    // Lay out several existing base-game parts at the scrap yard entrance before the player reaches it.
    static const float coordinates[YARD_STOCK][2] = {
        {2351.5f,3132.96f}, {2354.1f,3132.96f}, {2356.7f,3132.96f},
        {2351.5f,3136.16f}, {2354.1f,3136.16f}, {2356.7f,3136.16f}
    };
    static const unsigned types[YARD_STOCK] = {0, 1, 0, 7, 2, 1};
    if (!yard_range(player, 160.0f)) {
        if (yard_request < YARD_STOCK) {
            (void)CALL(LSZ_RELEASE_MODEL, model_hash(salvage_models[types[yard_request]]));
            yard_request = YARD_STOCK;
        }
        return;
    }
    if (yard_range(player, 30.0f)) return;
    if (yard_request < YARD_STOCK) {
        const unsigned slot = yard_request;
        const uint32_t model = model_hash(salvage_models[types[slot]]);
        const uint32_t x = lsz_float(coordinates[slot][0]), y = lsz_float(coordinates[slot][1]);
        uint32_t ground = 0;
        if (!CALL(LSZ_MODEL_LOADED, model) ||
            !CALL(GROUND_HEIGHT, x, y, lsz_float(65.0f), (uint32_t)(uintptr_t)&ground, 0)) return;
        yard_objects[slot] = CALL(CREATE_OBJECT, model, x, y, ground, 0, 0, 1);
        if (yard_objects[slot]) {
            (void)CALL(GROUND_OBJECT, yard_objects[slot]);
            (void)CALL(FREEZE, yard_objects[slot], 1);
        }
        (void)CALL(LSZ_RELEASE_MODEL, model);
        yard_request = YARD_STOCK;
        return;
    }
    for (unsigned slot = 0; slot < YARD_STOCK; ++slot) {
        const uint32_t model = model_hash(salvage_models[types[slot]]);
        if (!(saved.yard_claimed & (1u << slot)) && !entity_live(yard_objects[slot]) &&
            CALL(MODEL_VALID, model)) {
            (void)CALL(LSZ_REQUEST_MODEL, model);
            yard_request = slot;
            break;
        }
    }
}

static void attach(uint32_t object, uint32_t target, uint32_t x, uint32_t y, uint32_t z)
{
    (void)CALL(FREEZE, object, 0);
    (void)CALL(COLLISION, object, 0, 0);
    (void)CALL(ATTACH, object, target, 0, x, y, z, 0, 0, 0, 0, 0, 0, 0, 2, 1);
}

/* ---------------------------------------------------------------- V2.41: cargar, soltar y lanzar piezas
 * Con el esqueleto de Franklin (player_one.xft): PH_R_Hand (28422) es el punto de agarre de la mano derecha, el
 * mismo donde el juego pone las armas. Las piezas pequeñas (neumático, rin, placa, ladrillo) van en esa mano; las
 * grandes (puertas, capó, tapa del baúl, vallas) siguen delante del cuerpo, con los brazos en pose de cargar.
 * Mientras cargas: B suelta la pieza a tus pies y Y la lanza hacia delante.
 * Las animaciones se prueban en orden y el registro anota cuál cargó; si ninguna carga, la acción se hace igual. */
enum { BONE_RIGHT_GRIP = 28422, DROPPED_MAX = 12, CLIP_CHOICES = 3 };
enum { CLIP_CARRY, CLIP_DROP, CLIP_THROW, CLIP_KINDS };
typedef struct { const char *dict, *clip; uint32_t release_at; } CarryClip;
static const CarryClip carry_clips[CLIP_KINDS][CLIP_CHOICES] = {
    {{"amb@world_human_muscle_free_weights@male@barbell@base", "base", 0},
     {"missfbi4prepp1", "_idle_garbage_man", 0}, {NULL, NULL, 0}},
    {{"pickup_object", "putdown_low", 450}, {"pickup_object", "pickup_low", 450}, {NULL, NULL, 0}},
    {{"weapons@projectile@", "throw_m_fb_stand", 330}, {"missfbi4prepp1", "_bag_throw_garbage_man", 600},
     {"melee@unarmed@streamed_core", "walking_punch", 420}},
};
/* Pose en la mano (metros y grados, ejes de la mano): valores de partida, se ajustan con fotos. */
typedef struct { const char *model; float x, y, z, pitch, roll, yaw; } HandPose;
static const HandPose hand_poses[] = {
    {"prop_wheel_tyre", 0.30f, 0.0f, 0.06f, 0, 0, 90},
    {"prop_wheel_rim_01", 0.24f, 0.0f, 0.05f, 0, 0, 90},
    {"p_num_plate_01", 0.08f, 0.0f, 0.02f, 0, 90, 0},
    {"prop_brick_01", 0.06f, 0.0f, 0.0f, 0, 0, 0},
};
static struct {
    uint32_t object, player, began, toss_object, toss_at, toss_until;
    const CarryClip *playing, *toss_clip;
    bool requested, gave_up, throwing;
} carry;
static uint32_t dropped[DROPPED_MAX];
static unsigned dropped_next;

static int32_t sixteenths(uint32_t raw)
{
    int shift = (int)((raw >> 23) & 255u) - 127 + 4 - 23;
    if (shift < -24) return 0;
    if (shift > 6) shift = 6;
    const uint32_t mantissa = (raw & 0x7fffffu) | 0x800000u;
    const int32_t value = shift >= 0 ? (int32_t)(mantissa << shift) : (int32_t)(mantissa >> -shift);
    return raw >> 31 ? -value : value;
}

static uint32_t int_float(int32_t value)
{
    if (!value) return 0;
    const uint32_t sign = value < 0 ? UINT32_C(0x80000000) : 0;
    const uint32_t magnitude = value < 0 ? (uint32_t)-value : (uint32_t)value;
    const unsigned exponent = 31u - (unsigned)__builtin_clz(magnitude);
    const uint32_t mantissa = exponent <= 23 ? magnitude << (23 - exponent) : magnitude >> (exponent - 23);
    return sign | ((127u + exponent) << 23) | (mantissa & 0x7fffffu);
}

static const HandPose *hand_pose(uint32_t object)
{
    const uint32_t model = CALL(ENTITY_MODEL, object);
    for (unsigned i = 0; i < sizeof hand_poses / sizeof *hand_poses; ++i)
        if (model_hash(hand_poses[i].model) == model) return &hand_poses[i];
    return NULL;
}

/* Pega la pieza para llevarla: en la mano si es pequeña, delante del cuerpo si es grande. */
static void carry_attach(uint32_t object, uint32_t player)
{
    const HandPose *pose = hand_pose(object);
    if (!pose) {
        attach(object, player, 0, lsz_float(0.95f), lsz_float(0.05f));
        return;
    }
    const uint32_t bone = CALL(PED_BONE, player, BONE_RIGHT_GRIP);
    (void)CALL(FREEZE, object, 0);
    (void)CALL(COLLISION, object, 0, 0);
    (void)CALL(ATTACH, object, player, bone, lsz_float(pose->x), lsz_float(pose->y), lsz_float(pose->z),
               lsz_float(pose->pitch), lsz_float(pose->roll), lsz_float(pose->yaw), 0, 0, 0, 0, 2, 1);
}

static void carry_request(void)
{
    for (unsigned k = 0; k < CLIP_KINDS; ++k)
        for (unsigned i = 0; i < CLIP_CHOICES; ++i)
            if (carry_clips[k][i].dict) (void)CALL(REQUEST_CLIP_DICT, (uintptr_t)carry_clips[k][i].dict);
    carry.requested = true;
}

static void carry_release_dicts(void)
{
    if (!carry.requested) return;
    for (unsigned k = 0; k < CLIP_KINDS; ++k)
        for (unsigned i = 0; i < CLIP_CHOICES; ++i)
            if (carry_clips[k][i].dict) (void)CALL(RELEASE_CLIP_DICT, (uintptr_t)carry_clips[k][i].dict);
    carry.requested = false;
}

static const CarryClip *carry_loaded(unsigned kind)
{
    for (unsigned i = 0; i < CLIP_CHOICES; ++i) {
        const CarryClip *clip = &carry_clips[kind][i];
        if (clip->dict && CALL(CLIP_DICT_READY, (uintptr_t)clip->dict)) return clip;
    }
    return NULL;
}

static void carry_stop_clip(void)
{
    if (carry.playing && entity_live(carry.player))
        (void)CALL(STOP_SALVAGE_CLIP, carry.player, (uintptr_t)carry.playing->dict, (uintptr_t)carry.playing->clip,
                   lsz_float(3.0f));
    carry.playing = NULL;
}

static void remember_dropped(uint32_t object)
{
    for (unsigned i = 0; i < DROPPED_MAX; ++i) if (dropped[i] == object) return;
    uint32_t *slot = &dropped[dropped_next++ % DROPPED_MAX];
    if (entity_live(*slot)) (void)CALL(RELEASE_OBJECT, (uintptr_t)slot);  // la más vieja vuelve a ser del juego
    *slot = object;
}

/* Suelta la pieza ya: cae con física. Al lanzarla sale hacia delante y un poco hacia arriba. */
static void carry_let_go(uint32_t object, uint32_t player, bool throwing)
{
    if (!entity_live(object)) return;
    const bool small = hand_pose(object) != NULL;
    (void)CALL(DETACH, object, 1, 1);
    (void)CALL(COLLISION, object, 1, 1);
    (void)CALL(FREEZE, object, 0);
    if (throwing) {
        const LszVector here = VECTOR(LSZ_GET_COORDS, player, 1);
        const LszVector ahead = VECTOR(LSZ_WAYPOINT_OFFSET, player, 0, lsz_float(1.0f), 0);
        const int32_t speed = small ? 9 : 5;  // m/s: las grandes pesan más
        const int32_t dx = sixteenths(ahead.x) - sixteenths(here.x), dy = sixteenths(ahead.y) - sixteenths(here.y);
        (void)CALL(SET_VELOCITY, object, int_float(dx * speed / 16), int_float(dy * speed / 16),
                   int_float(small ? 3 : 2));
    }
    remember_dropped(object);
    lsz_trace_event("piezas: %s %08X", throwing ? "lanzada" : "soltada", (unsigned)object);
}

/* B o Y mientras cargas: empieza la animación y la pieza sale de la mano en su momento. */
static void carry_toss(uint32_t time, uint32_t player, bool throwing)
{
    const uint32_t object = carried;
    carried = 0;
    carry_stop_clip();
    const CarryClip *clip = carry_loaded(throwing ? CLIP_THROW : CLIP_DROP);
    lsz_trace_event("piezas: %s con animacion %s", throwing ? "lanzar" : "soltar", clip ? clip->dict : "(ninguna cargo)");
    if (!clip) {
        carry_let_go(object, player, throwing);
        return;
    }
    (void)CALL(PLAY_SALVAGE_CLIP, player, (uintptr_t)clip->dict, (uintptr_t)clip->clip, lsz_float(6.0f),
               lsz_float(-4.0f), clip->release_at + 500, 48, 0, 0, 0, 0);
    carry.toss_object = object;
    carry.toss_clip = clip;
    carry.throwing = throwing;
    carry.toss_at = time + clip->release_at;
    carry.toss_until = time + clip->release_at + 500;
    carry.player = player;
}

/* Cada fotograma: la animación de cargar mientras llevas una pieza grande, y el final de soltar o lanzar. */
static void carry_tick(uint32_t time, uint32_t player, bool on_foot)
{
    if (carry.toss_object) {
        if (due(time, carry.toss_at)) {
            carry_let_go(carry.toss_object, carry.player, carry.throwing);
            carry.toss_object = 0;
        }
        return;
    }
    if (carry.toss_clip) {
        if (!due(time, carry.toss_until)) return;
        carry.toss_clip = NULL;
    }
    const bool holding = on_foot && carried && carrier == player && entity_live(carried);
    if (!holding) {
        carry_stop_clip();
        carry_release_dicts();
        carry.object = 0;
        return;
    }
    if (carry.object != carried) {
        carry_stop_clip();
        carry.object = carried;
        carry.player = player;
        carry.began = time;
        carry.gave_up = false;
        carry_request();
        lsz_trace_event("piezas: cargando %08X (%s)", (unsigned)carried, hand_pose(carried) ? "en la mano" : "delante del cuerpo");
    }
    if (hand_pose(carried) || carry.playing || carry.gave_up) return;
    const CarryClip *clip = carry_loaded(CLIP_CARRY);
    if (!clip) {
        if (time - carry.began > 3000u) {
            carry.gave_up = true;
            lsz_trace_event("piezas: ninguna animacion de cargar cargo");
        }
        return;
    }
    // En bucle (1), solo de cintura para arriba (16) y dejando caminar (32).
    (void)CALL(PLAY_SALVAGE_CLIP, player, (uintptr_t)clip->dict, (uintptr_t)clip->clip, lsz_float(4.0f),
               lsz_float(-4.0f), UINT32_MAX, 49, 0, 0, 0, 0);
    carry.playing = clip;
    lsz_trace_event("piezas: animacion de cargar %s/%s", clip->dict, clip->clip);
}

static uint32_t find_truck(uint32_t player)
{
    const LszVector where = VECTOR(LSZ_GET_COORDS, player, 1);
    const uint32_t dump = model_hash("dump");
    const uint32_t result = CALL(CLOSEST_VEHICLE, where.x, where.y, where.z, lsz_float(11.0f), dump, 70);
    return entity_live(result) && CALL(ENTITY_MODEL, result) == dump &&
           CALL(ENTITY_SPEED, result) <= lsz_float(0.4f) ? result : 0;
}

static TruckLoad *truck_load(uint32_t vehicle)
{
    if (!vehicle) return NULL;
    TruckLoad *empty = NULL;
    for (unsigned n = 0; n < TRUCK_COUNT; ++n) {
        TruckLoad *load = &loads[n];
        bool occupied = false;
        for (unsigned i = 0; i < BED_SLOTS; ++i) {
            if (load->vehicle && entity_live(load->cargo[i]) &&
                CALL(ATTACHED_TO, load->cargo[i], load->vehicle)) {
                occupied = true;
            } else {
                load->cargo[i] = 0;
            }
        }
        if (load->vehicle == vehicle) return load;
        if (!occupied && !empty) empty = load;
    }
    return empty;
}

static bool empty_car(uint32_t car, uint32_t max_speed, bool allow_personal)
{
    if (!entity_live(car) || CALL(ENTITY_SPEED, car) > max_speed ||
        (CALL(LSZ_MISSION_ENTITY, car) && (!allow_personal || car != CALL0(LAST_PLAYER_VEHICLE))) ||
        CALL(GET_OCCUPANT, car, UINT32_MAX)) return false;
    const uint32_t model = CALL(ENTITY_MODEL, car);
    if (CALL(MODEL_IS_BOAT, model) || CALL(MODEL_IS_PLANE, model) || CALL(MODEL_IS_HELI, model)) return false;
    const int32_t count = (int32_t)CALL(VEHICLE_PASSENGERS, car);
    if (count > 32) return false;
    for (int32_t seat = 0; seat < count; ++seat) {
        if (CALL(GET_OCCUPANT, car, seat)) return false;
    }
    return true;
}

enum { PART_DOOR, PART_HOOD, PART_BOOT, PART_TYRE, PART_RIM, PART_PLATE, PART_KINDS };

typedef struct { const char *bone; unsigned index, kind; } VehiclePart;
static const VehiclePart vehicle_parts[] = {
    {"door_dside_f", 0, PART_DOOR}, {"door_pside_f", 1, PART_DOOR},
    {"door_dside_r", 2, PART_DOOR}, {"door_pside_r", 3, PART_DOOR},
    {"bonnet", 4, PART_HOOD}, {"boot", 5, PART_BOOT},
    {"wheel_lf", 0, PART_TYRE}, {"wheel_rf", 1, PART_TYRE},
    {"wheel_lm", 2, PART_TYRE}, {"wheel_rm", 3, PART_TYRE},
    {"wheel_lm1", 2, PART_TYRE}, {"wheel_rm1", 3, PART_TYRE},
    {"wheel_lm2", 45, PART_TYRE}, {"wheel_rm2", 47, PART_TYRE},
    {"wheel_lr", 4, PART_TYRE}, {"wheel_rr", 5, PART_TYRE},
    {"wheel_lf", 0, PART_RIM}, {"wheel_rf", 1, PART_RIM},
    {"wheel_lm", 2, PART_RIM}, {"wheel_rm", 3, PART_RIM},
    {"wheel_lm1", 2, PART_RIM}, {"wheel_rm1", 3, PART_RIM},
    {"wheel_lm2", 45, PART_RIM}, {"wheel_rm2", 47, PART_RIM},
    {"wheel_lr", 4, PART_RIM}, {"wheel_rr", 5, PART_RIM},
    {"numberplate", 0, PART_PLATE}, {"platelight", 0, PART_PLATE},
    {"plate", 0, PART_PLATE},
};

typedef struct { uint32_t vehicle, model, removed_rims; bool plate; } StrippedVehicle;
static StrippedVehicle stripped[128];

static StrippedVehicle *stripped_vehicle(uint32_t vehicle, bool create)
{
    StrippedVehicle *unused = NULL;
    for (unsigned i = 0; i < sizeof(stripped) / sizeof(*stripped); ++i) {
        StrippedVehicle *state = &stripped[i];
        if (state->vehicle == vehicle && state->model == CALL(ENTITY_MODEL, vehicle)) return state;
        if (create && !unused && (!state->vehicle || !entity_live(state->vehicle))) unused = state;
    }
    if (!create || !unused) return NULL;
    unused->vehicle = vehicle;
    unused->model = CALL(ENTITY_MODEL, vehicle);
    unused->removed_rims = 0;
    unused->plate = false;
    return unused;
}

static uint32_t wheel_bit(unsigned index)
{
    return UINT32_C(1) << (index == 45 ? 6 : index == 47 ? 7 : index);
}

static uint32_t salvage_panel_model(unsigned panel)
{
    static const unsigned model_indices[] = {4, 5, 6, 7, 8, 10};
    return model_hash(salvage_models[model_indices[vehicle_parts[panel - 1].kind]]);
}

static bool panel_position(Pickup target, LszVector *position)
{
    const VehiclePart *part = &vehicle_parts[target.panel - 1];
    const uint32_t bone = CALL(BONE_INDEX, target.entity, (uintptr_t)part->bone);
    if ((int32_t)bone < 0) return false;
    if (part->kind <= PART_BOOT) {
        if (CALL(DOOR_DAMAGED, target.entity, part->index)) return false;
    } else {
        const StrippedVehicle *state = stripped_vehicle(target.entity, false);
        if (part->kind == PART_PLATE) {
            if (state && state->plate) return false;
        } else {
            const unsigned index = part->index;
            const bool burst = CALL(TYRE_BURST, target.entity, index, 1) != 0;
            if (part->kind == PART_TYRE ? burst :
                (!burst || (state && (state->removed_rims & wheel_bit(index))))) return false;
        }
    }
    *position = VECTOR(BONE_POSITION, target.entity, bone);
    return position->x || position->y || position->z;
}

static bool near_point(uint32_t entity, LszVector point, uint32_t radius)
{
    return CALL(LSZ_ENTITY_AT_COORD, entity, point.x, point.y, point.z,
                radius, radius, lsz_float(1.8f), 0, 1, 0) != 0;
}

static bool vehicle_push_point(uint32_t car, uint32_t player, LszVector here, uint32_t speed)
{
    if (!empty_car(car, speed, true) || !CALL(MODEL_IS_CAR, CALL(ENTITY_MODEL, car)) ||
        CALL(LSZ_DEAD, car, 0) || CALL(IN_AIR, car) ||
        (CALL(ENTITY_ROLL, car) & 0x7fffffffu) > lsz_float(25.0f)) return false;
    const LszVector relative = VECTOR(ENTITY_LOCAL_OFFSET, car, here.x, here.y, here.z);
    // V2.52: detras del baul empuja hacia adelante; delante del capo, hacia atras.
    if ((relative.y & 0x7fffffffu) < lsz_float(1.25f) || (relative.x & 0x7fffffffu) > lsz_float(1.0f)) return false;
    const bool front = (relative.y & 0x80000000u) == 0;
    uint32_t bone = CALL(BONE_INDEX, car, (uintptr_t)(front ? "bumper_f" : "bumper_r"));
    if ((int32_t)bone < 0) bone = CALL(BONE_INDEX, car, (uintptr_t)(front ? "bonnet" : "boot"));
    if ((int32_t)bone < 0) return false;
    const LszVector point = VECTOR(BONE_POSITION, car, bone);
    if (!near_point(player, point, lsz_float(1.65f))) return false;
    push_marker = point;
    push_front = front;
    return true;
}

static bool update_vehicle_push(uint32_t time, uint32_t player, bool held)
{
    if (!held) pushing = false;
    if (!next_push_check || due(time, next_push_check)) {
        const LszVector here = VECTOR(LSZ_GET_COORDS, player, 1);
        uint32_t car = push_vehicle;
        if (!pushing) car = CALL(CLOSEST_VEHICLE, here.x, here.y, here.z, lsz_float(9.0f), 0, 70);
        if (!vehicle_push_point(car, player, here, lsz_float(pushing ? 2.0f : 0.7f))) {
            push_vehicle = 0;
            pushing = false;
        } else {
            push_vehicle = car;
            if (held) {
                const uint32_t pace = pushing ? lsz_float(1.3f) : lsz_float(0.65f);
                (void)CALL(VEHICLE_FORWARD_SPEED, car, push_front ? (pace | 0x80000000u) : pace);
                pushing = true;
            }
        }
        next_push_check = time + (held ? 100u : 260u);
    }
    return held && push_vehicle;
}

static Pickup find_piece(uint32_t player)
{
    const LszVector point = VECTOR(LSZ_WAYPOINT_OFFSET, player, 0, lsz_float(0.9f), 0);
    const uint32_t radius = lsz_float(1.7f);
    const uint32_t vehicle = find_truck(player);
    const TruckLoad *load = truck_load(vehicle);
    if (load && load->vehicle == vehicle) {
        for (unsigned n = 0; n < BED_SLOTS; ++n) {
            if (load->cargo[n]) return (Pickup){load->cargo[n], NO_PANEL};
        }
    }
    for (unsigned i = 0; i < PLACEMENTS; ++i) {
        if (entity_live(objects[i]) && near_point(objects[i], point, radius)) {
            return (Pickup){objects[i], NO_PANEL};
        }
    }
    for (unsigned i = 0; i < YARD_STOCK; ++i) {
        if (entity_live(yard_objects[i]) && near_point(yard_objects[i], point, radius)) {
            return (Pickup){yard_objects[i], NO_PANEL};
        }
    }
    for (unsigned i = 0; i < DROPPED_MAX; ++i) {  // V2.41: piezas que soltaste o lanzaste
        if (entity_live(dropped[i]) && !CALL(IS_ATTACHED, dropped[i]) && near_point(dropped[i], point, radius)) {
            return (Pickup){dropped[i], NO_PANEL};
        }
    }
    for (unsigned i = 0; i < sizeof(salvage_models) / sizeof(*salvage_models); ++i) {
        const uint32_t model = model_hash(salvage_models[i]);
        const uint32_t found = CALL(CLOSEST_OBJECT, point.x, point.y, point.z,
                                    lsz_float(2.0f), model, 0, 0, 1);
        if (found && !CALL(LSZ_MISSION_ENTITY, found) && !CALL(IS_ATTACHED, found)) {
            return (Pickup){found, NO_PANEL};
        }
    }
    const LszVector at_player = VECTOR(LSZ_GET_COORDS, player, 1);
    uint32_t candidates[4];
    candidates[0] = CALL(CLOSEST_VEHICLE, point.x, point.y, point.z, lsz_float(16.0f), 0, 70);
    candidates[1] = CALL(CLOSEST_VEHICLE, at_player.x, at_player.y, at_player.z, lsz_float(16.0f), 0, 127);
    for (unsigned i = 0; i < 2; ++i) {
        uint32_t trailer = 0;
        if (entity_live(candidates[i])) {
            (void)CALL(TRAILER_VEHICLE, candidates[i], (uintptr_t)&trailer);
        }
        candidates[i + 2] = trailer;
    }
    Pickup nearest = {0, NO_PANEL};
    unsigned best = 4;
    for (unsigned i = 0; i < 4; ++i) {
        const uint32_t car = candidates[i];
        bool duplicate = false;
        for (unsigned j = 0; j < i; ++j) duplicate |= car == candidates[j];
        if (duplicate || !empty_car(car, lsz_float(0.4f), false)) continue;
        for (unsigned j = 1; j <= sizeof(vehicle_parts) / sizeof(*vehicle_parts); ++j) {
            const Pickup target = {car, j};
            LszVector at;
            if (!panel_position(target, &at) || !near_point(player, at, lsz_float(1.65f)) ||
                !CALL(MODEL_VALID, salvage_panel_model(j))) continue;
            unsigned rank = 3;
            if (near_point(player, at, lsz_float(0.6f))) rank = 0;
            else if (near_point(player, at, lsz_float(1.0f))) rank = 1;
            else if (near_point(player, at, lsz_float(1.3f))) rank = 2;
            if (rank < best) {
                nearest = target;
                best = rank;
            }
        }
    }
    if (nearest.entity) return nearest;
    return (Pickup){0, NO_PANEL};
}

static bool pick_up(uint32_t player, uint32_t object)
{
    if (!entity_live(object)) return false;
    (void)CALL(SET_OWNED, object, 1, 0);
    (void)CALL(DETACH, object, 1, 0);
    carry_attach(object, player);
    if (!CALL(ATTACHED_TO, object, player)) {
        (void)CALL(COLLISION, object, 1, 1);
        return false;
    }
    carried = object;
    carrier = player;
    spare_source = 0;
    for (unsigned i = 0; i < DROPPED_MAX; ++i) if (dropped[i] == object) dropped[i] = 0;
    for (unsigned i = 0; i < YARD_STOCK; ++i) {
        if (yard_objects[i] == object) {
            saved.yard_claimed |= 1u << i;
            yard_objects[i] = 0;
            changed = true;
            save_refuges();
            break;
        }
    }
    for (unsigned i = 0; i < PLACEMENTS; ++i) {
        if (objects[i] == object) {
            objects[i] = 0;
            saved.pieces[i].model = 0;
            changed = true;
            save_refuges();
            break;
        }
    }
    for (unsigned n = 0; n < TRUCK_COUNT; ++n) {
        for (unsigned i = 0; i < BED_SLOTS; ++i) {
            if (loads[n].cargo[i] == object) loads[n].cargo[i] = 0;
        }
    }
    lsz_show(take_text);
    return true;
}

static bool load_truck(uint32_t vehicle)
{
    TruckLoad *load = truck_load(vehicle);
    if (!load) return false;
    static const float offsets[BED_SLOTS][2] = {
        {-1.0f,-2.0f},{1.0f,-2.0f},{-1.0f,-3.8f},{1.0f,-3.8f},
        {-1.0f,-5.5f},{1.0f,-5.5f},{0.0f,-1.3f},{0.0f,-5.8f}
    };
    for (unsigned i = 0; i < BED_SLOTS; ++i) {
        if (load->cargo[i]) continue;
        (void)CALL(DETACH, carried, 1, 0);
        attach(carried, vehicle, lsz_float(offsets[i][0]), lsz_float(offsets[i][1]), lsz_float(3.8f));
        if (!CALL(ATTACHED_TO, carried, vehicle)) {
            carry_attach(carried, carrier);
            return false;
        }
        load->cargo[i] = carried;
        load->vehicle = vehicle;
        carried = 0;
        lsz_show(truck_text);
        return true;
    }
    return false;
}

static LszVector placement_position(uint32_t player)
{
    static const float heights[] = {-0.65f, 0.03f, 0.85f};
    LszVector point = VECTOR(LSZ_WAYPOINT_OFFSET, player, 0, lsz_float(1.75f),
                             lsz_float(heights[level]));
    uint32_t ground = 0;
    if (level == FLOOR && CALL(GROUND_HEIGHT, point.x, point.y,
                              VECTOR(LSZ_WAYPOINT_OFFSET, player, 0, lsz_float(1.75f), lsz_float(2.0f)).z,
                              (uintptr_t)&ground, 0)) point.z = ground;
    return point;
}

static void place_piece(uint32_t player, unsigned home)
{
    for (unsigned i = 0; i < PLACEMENTS; ++i) {
        if (saved.pieces[i].model) continue;
        const LszVector p = placement_position(player);
        const uint32_t heading = CALL(ENTITY_HEADING, player);
        const uint32_t model = CALL(ENTITY_MODEL, carried);
        if (!known_model(model)) return;
        (void)CALL(DETACH, carried, 1, 1);
        (void)CALL(SET_COORDS, carried, p.x, p.y, p.z, 0, 0, 0);
        (void)CALL(SET_HEADING, carried, heading);
        (void)CALL(COLLISION, carried, 1, 1);
        if (level == FLOOR) (void)CALL(GROUND_OBJECT, carried);
        (void)CALL(FREEZE, carried, 1);
        saved.pieces[i] = (Placement){ VECTOR(LSZ_GET_COORDS, carried, 1), heading, model, home };
        objects[i] = carried;
        carried = 0;
        changed = true;
        save_refuges();
        lsz_show(place_text);
        return;
    }
    lsz_show(full_text);
}

static uint32_t overturned_car(uint32_t player)
{
    const LszVector ahead = VECTOR(LSZ_WAYPOINT_OFFSET, player, 0, lsz_float(2.0f), 0);
    const uint32_t car = CALL(CLOSEST_VEHICLE, ahead.x, ahead.y, ahead.z, lsz_float(3.5f), 0, 70);
    if (!empty_car(car, lsz_float(0.8f), true) || !CALL(MODEL_IS_CAR, CALL(ENTITY_MODEL, car))) return 0;
    return (CALL(ENTITY_ROLL, car) & 0x7fffffffu) >= lsz_float(45.0f) ? car : 0;
}

static void roll_vehicle(uint32_t car)
{
    const uint32_t heading = CALL(ENTITY_HEADING, car);
    (void)CALL(FREEZE, car, 0);
    (void)CALL(ROTATE_ENTITY, car, 0, 0, heading, 2, 1);
    (void)CALL(GROUND_VEHICLE, car);
    lsz_show(u"Los Santos Zombi: vehículo enderezado");
}

/* V2.57: qué arregla la pieza que cargas (1 puerta, 2 capó, 3 baúl, 4 rueda; 0 nada). */
static unsigned spare_kind(uint32_t object)
{
    const uint32_t model = CALL(ENTITY_MODEL, object);
    static const uint8_t kinds[][2] = {{4, 1}, {5, 2}, {6, 3}, {7, 4}, {8, 4}};
    for (unsigned i = 0; i < sizeof kinds / sizeof *kinds; ++i)
        if (model_hash(salvage_models[kinds[i][0]]) == model) return kinds[i][1];
    return 0;
}

/* V2.57: con un repuesto en las manos junto a la pieza dañada de un auto, mantener X empieza a cambiarla
 * (V2.60: con el minijuego del mecánico).
 * Devuelve true si X es de la reparación en este fotograma. */
static bool spare_tick(uint32_t time, uint32_t player, bool x_down)
{
    const unsigned kind = spare_kind(carried);
    if (!kind) return false;
    if (lsz_damage_busy()) {
        // Minijuego en marcha (o recién terminado): el mando es del mecánico.
    } else if (!next_spare_check || due(time, next_spare_check)) {
        const LszVector here = VECTOR(LSZ_GET_COORDS, player, 1);
        spare_car = CALL(CLOSEST_VEHICLE, here.x, here.y, here.z, lsz_float(4.5f), 0, 70);
        if (spare_car == spare_source || !empty_car(spare_car, lsz_float(0.8f), true)) spare_car = 0;
        next_spare_check = time + 200;
    }
    if (!spare_car && !lsz_damage_busy()) return false;
    int wheel = -1;
    const int result = lsz_damage_repair(time, player, spare_car, kind, x_down, &wheel);
    if (result != 2) return result == 1;
    if (wheel >= 0) {
        StrippedVehicle *state = stripped_vehicle(spare_car, false);
        if (state) state->removed_rims &= ~wheel_bit((unsigned)wheel);
    }
    lsz_trace_event("piezas: repuesto %08X puesto en %08X (tipo %u)", (unsigned)carried, (unsigned)spare_car, kind);
    uint32_t object = carried;
    carried = 0;
    carry_stop_clip();
    (void)CALL(DETACH, object, 1, 0);
    (void)CALL(DELETE_OBJECT, (uintptr_t)&object);
    next_spare_check = time + 600;
    return true;
}

static bool same_pickup(Pickup a, Pickup b)
{
    return a.entity == b.entity && a.panel == b.panel;
}

static void set_focus(Pickup target)
{
    const uint32_t desired = target.panel ? salvage_panel_model(target.panel) : 0;
    if (panel_model != desired) {
        if (panel_model) (void)CALL(LSZ_RELEASE_MODEL, panel_model);
        panel_model = desired;
        if (panel_model) (void)CALL(LSZ_REQUEST_MODEL, panel_model);
    }
    focused = target;
}

typedef struct { float side, reach, height, pitch, roll, yaw; } RemovalPose;

typedef struct {
    const char *dict, *clip;
    uint32_t detach_at, finish_at;
    RemovalPose pulled, lifted;
} RemovalMotion;

static const RemovalMotion motions[PART_KINDS] = {
    {"melee@unarmed@streamed_core", "walking_punch", 680, 1170,
        {0.38f, 0.80f, 0.10f, 0, 20, 32}, {0.26f, 0.86f, 0.16f, 0, 10, 15}},
    {"mini@repair", "fixing_a_player", 870, 1490,
        {0, 0.84f, 0.38f, 42, 0, 0}, {0, 0.75f, 0.50f, 22, 0, 0}},
    {"mini@repair", "fixing_a_ped", 800, 1420,
        {0, 0.74f, 0.20f, -32, 0, 8}, {0.1f, 0.85f, 0.35f, -18, 0, 2}},
    {"amb@medic@standing@kneel@idle_a", "idle_a", 920, 1550,
        {0.22f, 0.63f, -0.29f, 0, 55, 0}, {0.14f, 0.81f, -0.06f, 0, 23, 0}},
    {"mini@repair", "fixing_a_player", 1090, 1730,
        {-0.24f, 0.71f, -0.18f, 20, -45, 0}, {-0.15f, 0.84f, 0.05f, 8, -15, 0}},
    {"melee@unarmed@streamed_core", "short_-90_punch", 520, 980,
        {0.13f, 0.54f, 0.29f, 0, 0, -58}, {0.08f, 0.70f, 0.22f, 0, 0, -20}},
};

static struct {
    Pickup part;
    uint32_t player, began, object;
    bool started, playing, detached, lifted;
} removal;

/* V2.37: registro para el auto que «desaparece» al desmontarle piezas. Tras cada intento se vigila el auto 3 s. */
static const char *const part_kind_names[PART_KINDS] = {"puerta", "capo", "maletero", "llanta", "rin", "placa"};
static uint32_t watched_car, watched_model, watch_until, watch_next;

static void watch_car(uint32_t time, uint32_t car)
{
    watched_car = car;
    watched_model = entity_live(car) ? CALL(ENTITY_MODEL, car) : 0;
    watch_until = time + 3000;
    watch_next = time + 1000;
}

static void watch_tick(uint32_t time)
{
    if (!watched_car || (int32_t)(time - watch_next) < 0) return;
    watch_next = time + 1000;
    const bool alive = entity_live(watched_car);
    if (!alive || CALL(ENTITY_MODEL, watched_car) != watched_model) {
        lsz_trace_event("piezas: el auto %08X (modelo %08X) YA NO EXISTE", (unsigned)watched_car,
                        (unsigned)watched_model);
        watched_car = 0;
        return;
    }
    if ((int32_t)(time - watch_until) >= 0) {
        lsz_trace_event("piezas: el auto %08X sigue ahi tras 3 s (de mision: %u)", (unsigned)watched_car,
                        (unsigned)CALL(LSZ_MISSION_ENTITY, watched_car));
        watched_car = 0;
    }
}

static void end_removal(void)
{
    if (!removal.part.entity) return;
    lsz_trace_event("piezas: fin del desmontaje (%s; auto %08X existe=%u)", removal.detached ? "pieza en la mano" : "sin pieza",
                    (unsigned)removal.part.entity, (unsigned)entity_live(removal.part.entity));
    const RemovalMotion *motion = &motions[vehicle_parts[removal.part.panel - 1].kind];
    if (removal.playing && entity_live(removal.player)) {
        (void)CALL(STOP_SALVAGE_CLIP, removal.player, (uintptr_t)motion->dict,
                   (uintptr_t)motion->clip, lsz_float(3.0f));
    }
    (void)CALL(RELEASE_CLIP_DICT, (uintptr_t)motion->dict);
    if (removal.detached && entity_live(removal.object)) {
        carry_attach(removal.object, removal.player);
        if (!CALL(ATTACHED_TO, removal.object, removal.player)) {
            (void)CALL(COLLISION, removal.object, 1, 1);
            if (carried == removal.object) carried = 0;
        }
    }
    removal.part.entity = 0;
}

static void pose_part(uint32_t object, uint32_t player, const RemovalPose *pose)
{
    (void)CALL(ATTACH, object, player, 0, lsz_float(pose->side), lsz_float(pose->reach),
               lsz_float(pose->height), lsz_float(pose->pitch), lsz_float(pose->roll),
               lsz_float(pose->yaw), 0, 0, 0, 0, 2, 1);
}

static bool take_panel(uint32_t player, Pickup target, LszVector at, const RemovalMotion *motion)
{
    const VehiclePart *part = &vehicle_parts[target.panel - 1];
    StrippedVehicle *state = NULL;
    if (part->kind == PART_RIM || part->kind == PART_PLATE) {
        state = stripped_vehicle(target.entity, true);
        if (!state) return false;
    }
    uint32_t object = CALL(CREATE_OBJECT, salvage_panel_model(target.panel), at.x, at.y, at.z, 0, 0, 1);
    lsz_trace_event("piezas: objeto de la %s creado = %08X (modelo %08X)", part_kind_names[part->kind],
                    (unsigned)object, (unsigned)salvage_panel_model(target.panel));
    if (!object) return false;
    (void)CALL(COLLISION, object, 0, 0);
    pose_part(object, player, &motion->pulled);
    bool removed = false;
    if (CALL(ATTACHED_TO, object, player)) {
        switch (part->kind) {
        case PART_TYRE:
            (void)CALL(BURST_TYRE, target.entity, part->index, 1, lsz_float(1000.0f));
            removed = CALL(TYRE_BURST, target.entity, part->index, 1) != 0;
            break;
        case PART_RIM:
            state->removed_rims |= wheel_bit(part->index);
            removed = true;
            break;
        case PART_PLATE:
            (void)CALL(PLATE_TEXT, target.entity, (uintptr_t)"        ");
            state->plate = true;
            removed = true;
            break;
        default:
            (void)CALL(BREAK_DOOR, target.entity, part->index, 1);
            removed = CALL(DOOR_DAMAGED, target.entity, part->index) != 0;
            break;
        }
    }
    lsz_trace_event("piezas: pegado a Franklin=%u, quitada del auto=%u, auto existe=%u",
                    (unsigned)CALL(ATTACHED_TO, object, player), (unsigned)removed, (unsigned)entity_live(target.entity));
    if (!removed) {
        (void)CALL(DELETE_OBJECT, (uintptr_t)&object);
        return false;
    }
    removal.object = carried = object;
    carrier = player;
    spare_source = target.entity;
    lsz_show(take_text);
    return true;
}

static void start_removal(uint32_t time, uint32_t player, Pickup part)
{
    const VehiclePart *info = &vehicle_parts[part.panel - 1];
    lsz_trace_event("piezas: empieza a desmontar %s (%s) del auto %08X modelo %08X, de mision=%u, velocidad=%08X",
                    part_kind_names[info->kind], info->bone, (unsigned)part.entity,
                    (unsigned)CALL(ENTITY_MODEL, part.entity), (unsigned)CALL(LSZ_MISSION_ENTITY, part.entity),
                    (unsigned)CALL(ENTITY_SPEED, part.entity));
    watch_car(time, part.entity);
    removal.part = part;
    removal.player = player;
    removal.began = time;
    removal.object = 0;
    removal.started = removal.playing = removal.detached = removal.lifted = false;
    const RemovalMotion *motion = &motions[vehicle_parts[part.panel - 1].kind];
    (void)CALL(REQUEST_CLIP_DICT, (uintptr_t)motion->dict);
}

static void update_removal(uint32_t time, uint32_t player)
{
    const Pickup target = removal.part;
    const RemovalMotion *motion = &motions[vehicle_parts[target.panel - 1].kind];
    uint32_t elapsed = time - removal.began;
    if (removal.detached) {
        if (elapsed >= motion->finish_at) end_removal();
        else if (!removal.lifted && elapsed >= (motion->detach_at + motion->finish_at) / 2u) {
            pose_part(removal.object, player, &motion->lifted);
            removal.lifted = true;
        }
        return;
    }
    LszVector at;
    if (!empty_car(target.entity, lsz_float(0.4f), false)) {
        lsz_trace_event("piezas: se cancela, el auto ya no esta vacio/quieto o no existe (existe=%u)",
                        (unsigned)entity_live(target.entity));
        end_removal();
        return;
    }
    if (!panel_position(target, &at)) {
        lsz_trace_event("piezas: se cancela, la pieza ya no esta en el auto");
        end_removal();
        return;
    }
    if (!near_point(player, at, lsz_float(1.8f))) {
        lsz_trace_event("piezas: se cancela, Franklin se alejo de la pieza");
        end_removal();
        return;
    }
    if (!removal.started) {
        const bool loaded = CALL(CLIP_DICT_READY, (uintptr_t)motion->dict) != 0;
        if (!loaded && elapsed < 1400u) return;
        lsz_trace_event("piezas: animacion %s/%s %s", motion->dict, motion->clip, loaded ? "cargada" : "NO cargo; se sigue sin ella");
        if (loaded) {
            (void)CALL(PLAY_SALVAGE_CLIP, player, (uintptr_t)motion->dict, (uintptr_t)motion->clip,
                       lsz_float(6.0f), lsz_float(-4.0f), motion->finish_at, 48, 0, 0, 0, 0);
            removal.playing = true;
        }
        removal.started = true;
        removal.began = time;
        elapsed = 0;
    }
    if (elapsed < motion->detach_at) return;
    removal.detached = take_panel(player, target, at, motion);
    if (!removal.detached) end_removal();
}

static void show_circle(LszVector at)
{
    (void)CALL(DRAW_MARKER, 23, at.x, at.y, at.z, 0, 0, 0, 0, 0, 0,
               lsz_float(0.8f), lsz_float(0.8f), lsz_float(0.16f),
               255, 213, 85, 195, 0, 0, 2, 0, 0, 0, 0);
}

static void show_interaction(uint32_t time, uint32_t player, unsigned home, bool cargo_action,
                             bool push_action)
{
    // V2.40: junto a un surtidor manda la indicación de la gasolina.
    if (lsz_fuel_prompting()) return;
    unsigned hint = 0;
    if (flip_vehicle && !carried && !push_vehicle) {
        hint = 16;
    } else if (push_vehicle && (push_action || !focused.entity)) {
        show_circle(push_marker);
        hint = 14;
    } else if (focused.entity && entity_live(focused.entity)) {
        LszVector at;
        if (focused.panel) {
            if (panel_position(focused, &at)) show_circle(at);
            static const unsigned part_hints[] = {1, 2, 3, 11, 12, 13};
            hint = part_hints[vehicle_parts[focused.panel - 1].kind];
            if (hint == 3 && focused.entity == push_vehicle) hint = 15;
        } else {
            show_circle(VECTOR(LSZ_WAYPOINT_OFFSET, focused.entity, 0, 0, lsz_float(0.25f)));
            hint = 4;
            for (unsigned i = 0; i < PLACEMENTS; ++i) {
                if (objects[i] == focused.entity) { hint = 10; break; }
            }
        }
    } else if (carried) {
        if (cargo_action && nearby_truck) {
            show_circle(VECTOR(LSZ_WAYPOINT_OFFSET, nearby_truck, 0, lsz_float(-3.8f), 0));
            hint = 5;
        } else if (!cargo_action && home) {
            show_circle(placement_position(player));
            hint = 6 + level;
        } else {
            hint = 9;
        }
    }

    if (!hint || (hint == hint_type && !due(time, next_hint))) return;
    static const char *const prompts[] = {
        "", "Manten ~INPUT_JUMP~ para sacar la puerta.", "Manten ~INPUT_JUMP~ para sacar el capo.",
        "Manten ~INPUT_JUMP~ para sacar la tapa del baul.", "Manten ~INPUT_JUMP~ para recoger la pieza.",
        "Manten ~INPUT_JUMP~ para cargar la volqueta.~n~B: soltar | Y: lanzar",
        "~INPUT_CELLPHONE_UP~ ~INPUT_CELLPHONE_DOWN~ Cambiar altura | Suelo / anden.~n~Manten ~INPUT_JUMP~ para colocar.~n~B: soltar | Y: lanzar",
        "~INPUT_CELLPHONE_UP~ ~INPUT_CELLPHONE_DOWN~ Cambiar altura | Puerta.~n~Manten ~INPUT_JUMP~ para colocar.~n~B: soltar | Y: lanzar",
        "~INPUT_CELLPHONE_UP~ ~INPUT_CELLPHONE_DOWN~ Cambiar altura | Ventana.~n~Manten ~INPUT_JUMP~ para colocar.~n~B: soltar | Y: lanzar",
        "Lleva la pieza a un refugio o a una volqueta detenida.~n~B: soltar | Y: lanzar",
        "Manten ~INPUT_JUMP~ para retirar la defensa.",
        "Manten ~INPUT_JUMP~ para sacar el neumatico.",
        "Manten ~INPUT_JUMP~ para retirar el rin.",
        "Manten ~INPUT_JUMP~ para retirar la placa.",
        "Manten ~INPUT_ENTER~ (o G) para empujar.",
        "Manten ~INPUT_JUMP~ para sacar la tapa.~n~Manten ~INPUT_ENTER~ (o G) para empujar.",
        "Manten ~INPUT_ENTER~ para enderezar el vehiculo."
    };
    (void)CALL(HELP_BEGIN, (uintptr_t)"STRING");
    (void)CALL(HELP_TEXT, (uintptr_t)prompts[hint]);
    (void)CALL(HELP_END, 0, 0, 0, 180);
    hint_type = hint;
    next_hint = time + 120;
}

static void clear_interaction(void)
{
    set_focus((Pickup){0, NO_PANEL});
    hint_type = 0;
    next_focus = 0;
    push_vehicle = next_push_check = 0;
    pushing = push_key_down = push_front = false;
    flip_vehicle = next_flip_check = flip_since = 0;
    lsz_pickup_hold_reset(&hold);
}

void lsz_refuge_update(uint32_t time, uint32_t player, bool full_tick)
{
    if (!initialized && full_tick) {
        char path[LSZ_PATH_CAPACITY];
        if (lsz_storage_path(path, "LosSantosZombi-Casas-A.dat")) read_refuges();
        else initialized = true;
    }
    if (!initialized || !player) return;
    LSZ_STEP("controles: inicio");
    if (interaction_player != player) {
        lsz_trace_event("controles: cambio de jugador %08X -> %08X", (unsigned)interaction_player, (unsigned)player);
        end_removal();
        if (carried) lsz_refuge_pause();
        parkour_reset();
        clear_interaction();
        interaction_player = player;
        exit_settling = false;
    }
    if (full_tick) {
        if (changed && due(time, next_save)) {
            next_save = time + 9000;
            save_refuges();
        }
        interaction_home = current_home(player);
        if (due(time, next_restore)) {
            next_restore = time + 1100;
            restore_objects(time, interaction_home);
            supply_yard(player);
        }
    }
    if (carried && (!entity_live(carried) || carrier != player)) lsz_refuge_pause();

    watch_tick(time);
    LSZ_STEP("controles: leer mando");
    INPUT_STATE input;
    const bool controller = XamInputGetState(0, 0, &input) == 0;
    const uint16_t buttons = controller ? input.gamepad.buttons : 0;
    const uint16_t pressed = buttons & ~last_buttons;
    last_buttons = buttons;
    const bool in_air = CALL(IN_AIR, player) != 0;
    const bool in_vehicle = CALL(LSZ_PED_IN_VEHICLE, player, 1) != 0;
    LSZ_STEP("controles: cargar piezas");
    carry_tick(time, player, !in_vehicle && !removal.part.entity && !CALL(LSZ_DEAD, player, 0));
    if (in_vehicle) {
        exit_settling = true;
        exit_settle_at = time + 600;
    } else if (exit_settling && due(time, exit_settle_at)) exit_settling = false;
    LSZ_STEP("controles: estado del jugador comprobado");
    if (in_vehicle || exit_settling || (!in_air && !CALL(PED_ON_FOOT, player)) ||
        CALL(LSZ_DEAD, player, 0)) {
        LSZ_STEP("controles: en vehiculo, bajando o no a pie (se limpia)");
        end_removal();
        parkour_reset();
        clear_interaction();
        return;
    }
    if (removal.part.entity) {
        (void)CALL(DISABLE_ACTION, 0, 22, 1);
        if (in_air) end_removal();
        else update_removal(time, player);
        return;
    }
    if (carry.toss_object || carry.toss_clip) return;  // soltando o lanzando
    const bool x_down = (buttons & INPUT_GAMEPAD_X) != 0;
    const bool x_pressed = (pressed & INPUT_GAMEPAD_X) != 0;
    if (carried && carrier == player && !in_air && spare_tick(time, player, x_down)) {
        lsz_pickup_hold_reset(&hold);
        next_focus = time;
        return;
    }
    // V2.60: el taller o un minijuego sin pieza en las manos: el mando es del mecánico.
    if (!carried && lsz_damage_busy()) {
        lsz_pickup_hold_reset(&hold);
        clear_interaction();
        return;
    }
    if (carried && carrier == player && !in_air) {
        // V2.41: con una pieza en las manos, B la suelta y Y la lanza (sin golpear, recargar ni subir a autos).
        static const uint16_t blocked[] = {23, 45, 140, 141, 142, 257, 263, 264};
        for (unsigned i = 0; i < sizeof blocked / sizeof *blocked; ++i) (void)CALL(DISABLE_ACTION, 0, blocked[i], 1);
        if (!x_down && (pressed & (INPUT_GAMEPAD_B | INPUT_GAMEPAD_Y))) {
            carry_toss(time, player, (pressed & INPUT_GAMEPAD_Y) != 0);
            lsz_pickup_hold_reset(&hold);
            next_focus = time;
            return;
        }
    }
    // V2.52: Y mantenida en el baul o el capo empuja. Como con X y las piezas, en esa zona se
    // desactiva la accion de subirse (23) para que Franklin no intente entrar al auto.
    const bool y_down = (buttons & INPUT_GAMEPAD_Y) != 0;
    if (!carried && time != last_key_poll) {
        last_key_poll = time;
        (void)read_push_key();
    }
    const bool push_requested = !x_down && (y_down || push_key_down);
    if (carried || in_air) {
        push_vehicle = next_push_check = 0;
        pushing = false;
    } else if (push_requested && !pushing && push_vehicle) {
        next_push_check = time;
    }
    LSZ_STEP("controles: empujar auto");
    const bool push_action = !carried && !in_air && update_vehicle_push(time, player, push_requested);
    if (push_vehicle && !carried) (void)CALL(DISABLE_ACTION, 0, 23, 1);
    if (push_action) {
        lsz_pickup_hold_reset(&hold);
        show_interaction(time, player, 0, false, true);
        return;
    }
    if (!next_focus || due(time, next_focus) || x_pressed) {
        LSZ_STEP("controles: buscar pieza cercana");
        set_focus(carried ? (Pickup){0, NO_PANEL} : find_piece(player));
        nearby_truck = carried ? find_truck(player) : 0;
        next_focus = time + 180;
    }
    if (focused.entity || carried || (x_down && hold.consumed)) (void)CALL(DISABLE_ACTION, 0, 22, 1);
    if (carried || in_air) {
        flip_vehicle = flip_since = 0;
    } else if (!next_flip_check || due(time, next_flip_check)) {
        flip_vehicle = overturned_car(player);
        next_flip_check = time + 260;
    }
    if (flip_vehicle) (void)CALL(DISABLE_ACTION, 0, 23, 1);
    const unsigned home = interaction_home;
    const bool cargo_action = !home || (buttons & INPUT_GAMEPAD_RIGHT_SHOULDER);
    if (carried && home && !cargo_action) {
        (void)CALL(DISABLE_ACTION, 0, 27, 1);
        (void)CALL(DISABLE_ACTION, 0, 172, 1);
        (void)CALL(DISABLE_ACTION, 0, 173, 1);
        if (pressed & (INPUT_GAMEPAD_DPAD_UP | INPUT_GAMEPAD_DPAD_DOWN)) {
            level = (level + ((pressed & INPUT_GAMEPAD_DPAD_UP) ? 1u : 2u)) % LEVEL_COUNT;
        }
    }
    LSZ_STEP("controles: mostrar aviso");
    show_interaction(time, player, home, cargo_action, false);

    LSZ_STEP("controles: parkour");
    if (!focused.entity && !carried && !hold.consumed &&
        parkour_update(time, player, controller && input.gamepad.thumb_ly > 8500,
                       x_down, x_pressed, in_air)) {
        (void)CALL(DISABLE_ACTION, 0, 22, 1);
        return;
    }
    if (in_air) {
        lsz_pickup_hold_reset(&hold);
        return;
    }
    if (flip_vehicle && y_down) {
        if (!flip_since) flip_since = time ? time : 1;
        if (time - flip_since >= FLIP_HOLD_MS) {
            lsz_trace_event("controles: Y mantenida, enderezar vehiculo");
            roll_vehicle(flip_vehicle);
            flip_vehicle = flip_since = 0;
            next_flip_check = time + 800;
        }
        return;
    }
    flip_since = 0;
    LSZ_STEP("controles: recoger o colocar pieza");
    const Pickup target = carried ? (Pickup){carried, NO_PANEL} : focused;
    if (lsz_pickup_hold(&hold, time, x_down, x_pressed, target.entity, target.panel)) {
        if (carried) {
            if (cargo_action) {
                if (nearby_truck) {
                    if (!load_truck(find_truck(player))) lsz_show(truck_full_text);
                } else {
                    lsz_show(no_camp_text);
                }
            } else {
                place_piece(player, home);
            }
        } else {
            const Pickup current = find_piece(player);
            if (!same_pickup(target, current)) {
                hold.finished = true;
                set_focus(current);
                return;
            }
            if (target.panel && !CALL(LSZ_MODEL_LOADED, panel_model)) return;
            lsz_trace_event("controles: %s %08X", target.panel ? "desmontar pieza de" : "recoger", (unsigned)target.entity);
            if (target.panel) start_removal(time, player, target);
            else (void)pick_up(player, target.entity);
        }
        hold.finished = true;
        next_focus = time;
        if (carried) set_focus((Pickup){0, NO_PANEL});
    }
}

bool lsz_refuge_carrying(void) { return carried != 0; }

bool lsz_refuge_home_near(uint32_t player) { return current_home(player) != 0; }

void lsz_refuge_pause(void)
{
    lsz_trace_event("controles: pausa");
    end_removal();
    parkour_reset();
    if (carry.toss_object) carry_let_go(carry.toss_object, carry.player, false);
    carry.toss_object = 0;
    carry.toss_clip = NULL;
    carry_stop_clip();
    carry_release_dicts();
    carry.object = 0;
    if (entity_live(carried)) {
        (void)CALL(DETACH, carried, 1, 1);
        (void)CALL(COLLISION, carried, 1, 1);
    }
    carried = 0;
    clear_interaction();
}

void lsz_refuge_reset(void)
{
    exit_settling = false;
    removal.part.entity = 0;
    carry.object = carry.toss_object = 0;
    carry.playing = carry.toss_clip = NULL;
    carry.requested = false;
    for (unsigned i = 0; i < DROPPED_MAX; ++i) dropped[i] = 0;
    for (unsigned i = 0; i < sizeof(stripped) / sizeof(*stripped); ++i) stripped[i].vehicle = 0;
    parkour_reset();
    for (unsigned i = 0; i < PLACEMENTS; ++i) objects[i] = 0;
    for (unsigned n = 0; n < TRUCK_COUNT; ++n) {
        loads[n].vehicle = 0;
        for (unsigned i = 0; i < BED_SLOTS; ++i) loads[n].cargo[i] = 0;
    }
    for (unsigned i = 0; i < YARD_STOCK; ++i) yard_objects[i] = 0;
    yard_request = YARD_STOCK;
    focused = (Pickup){0, NO_PANEL};
    panel_model = nearby_truck = interaction_player = interaction_home = hint_type = 0;
    level = FLOOR;
    lsz_pickup_hold_reset(&hold);
    carried = 0;
    spare_source = spare_car = next_spare_check = 0;
    last_buttons = 0;
    initialized = false;
    changed = false;
    requesting = PLACEMENTS;
    next_restore = 0;
    next_focus = 0;
    push_vehicle = next_push_check = 0;
    last_key_poll = UINT32_MAX;
    pushing = push_key_down = false;
}
