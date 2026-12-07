/* Prueba en el PC de la «Huida de Sandy Shores» de Trevor (escape.c) con los natives simulados. */
#include <assert.h>
#include <stdarg.h>
#include <stdint.h>
#include <stdio.h>
#include <string.h>

/* En el PC los punteros son de 64 bits: se pasan como índices de esta tabla. */
static void *pointers[64];
static unsigned pointer_count;
static uint32_t pointer_id(const void *pointer)
{
    for (unsigned i = 0; i < pointer_count; ++i) if (pointers[i] == pointer) return i + 1;
    assert(pointer_count < 64);
    pointers[pointer_count++] = (void *)pointer;
    return pointer_count;
}
#define ESCAPE_PTR(pointer) pointer_id((const void *)(pointer))
#define PTR(id) pointers[(id) - 1]

#define LSZ_ESCAPE_TEST
static void lsz_trace_event(const char *format, ...)
{
    va_list args;
    va_start(args, format);
    printf("  [log] ");
    vprintf(format, args);
    printf("\n");
    va_end(args);
}
#include "../escape.c"

enum { PLAYER = 10, TRUCK = 500, TRAILER = 501 };
static struct {
    uint32_t model, created, blip_seq, last_velocity_target;
    int32_t trailer_health;
    bool in_truck, attached, near_canyon, near_paleto, near_trailer, shot;
    unsigned chasers, explosions, detaches, attaches, routes, fuel;
    char text[256], objective[256], help[256];
} game;

static uint32_t bits(float value) { return lsz_float(value); }

uint32_t lsz_native(uint32_t entry, const uint32_t *args, unsigned count)
{
    (void)count;
    switch (entry) {
    case LSZ_PED_MODEL: return game.model;
    case LSZ_EXISTS: return args[0] != 0;
    case LSZ_DEAD: return args[0] == TRAILER ? game.trailer_health <= 0 : 0;
    case LSZ_MODEL_LOADED: return 1;
    case ROAD_NODE: {
        LszVector *node = PTR(args[3]);
        node->x = args[0]; node->y = args[1]; node->z = args[2];
        *(uint32_t *)PTR(args[4]) = bits(90.0f);
        return 1;
    }
    case CREATE_CAR:
        ++game.created;
        return args[0] == PHANTOM_MODEL ? TRUCK : TRAILER;
    case ATTACH_TO_TRAILER: ++game.attaches; game.attached = true; return 0;
    case DETACH_TRAILER: ++game.detaches; game.attached = false; return 0;
    case TRAILER_ATTACHED: return game.attached;
    case PED_IN_CAR: return game.in_truck && args[1] == TRUCK;
    case ENTITY_HEALTH: return (uint32_t)game.trailer_health;
    case DAMAGED_BY_PED: return game.shot;
    case SET_VELOCITY: game.last_velocity_target = args[0]; return 0;
    case ADD_EXPLOSION: ++game.explosions; return 0;
    case BLIP_FOR_ENTITY: case BLIP_FOR_COORD: return 900 + ++game.blip_seq;
    case BLIP_ROUTE: game.routes += args[1]; return 0;
    case BLIP_REMOVE: *(uint32_t *)PTR(args[0]) = 0; return 0;
    case RELEASE_CAR: *(uint32_t *)PTR(args[0]) = 0; return 0;
    case LSZ_ENTITY_AT_COORD:
        if (args[1] == escape.paleto.x && args[2] == escape.paleto.y) return game.near_paleto;
        if (args[1] == escape.canyon.x && args[2] == escape.canyon.y) return game.near_canyon;
        return game.near_trailer;
    case TEXT_ADD: strncpy(game.text, (const char *)PTR(args[0]), sizeof game.text - 1); return 0;
    case TEXT_END: memcpy(game.objective, game.text, sizeof game.objective); return 0;
    case HELP_FINISH: memcpy(game.help, game.text, sizeof game.help); return 0;
    default: return 0;
    }
}

LszVector lsz_vector_native(uint32_t entry, const uint32_t *args, unsigned count)
{
    (void)entry; (void)args; (void)count;
    return (LszVector){bits(1.0f), bits(20.0f), 0};  // velocidad del camión: 20 m/s
}

bool lsz_phase_chaser(uint32_t time, uint32_t anchor, uint32_t player, float side, float back)
{
    (void)time; (void)side; (void)back;
    assert(anchor == TRUCK && player == PLAYER);
    ++game.chasers;
    return true;
}

void lsz_fuel_set(uint32_t car, unsigned percent) { assert(car == TRUCK); game.fuel = percent; }

static void run(uint32_t *time, uint32_t until, uint16_t buttons)
{
    for (; *time < until; *time += 33) escape_frame(*time, PLAYER, buttons);
}

static void setup(void)
{
    memset(&game, 0, sizeof game);
    pointer_count = 0;
    lsz_escape_reset();
    game.model = TREVOR_MODEL;
    game.trailer_health = 1000;
}

int main(void)
{
    /* Huida completa. */
    setup();
    uint32_t time = 1000;
    run(&time, time + ESCAPE_DELAY_MS - 1000, 0);
    assert(escape.stage == ESCAPE_IDLE && game.created == 0);  // antes de 5 min no pasa nada
    run(&time, time + 2000, 0);
    assert(escape.attempts == 1 && strstr(game.objective, "Consigue el camion cisterna"));
    run(&time, time + 200, 0);
    assert(escape.stage == ESCAPE_BOARD && game.created == 2 && game.attached && game.attaches == 1);
    assert(game.fuel == 85 && escape.blip);

    game.in_truck = true;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_DRIVE && game.routes == 1 && strstr(game.objective, "Route 68"));
    run(&time, time + 6000 + 4 * CHASE_EVERY_MS, 0);
    assert(game.chasers >= 4 && game.chasers <= 6);  // la horda sale detrás del camión

    game.near_canyon = true;
    run(&time, time + 100, 0);
    assert(escape.prompting && strstr(game.help, "soltar el remolque"));
    run(&time, time + 200, DPAD_LEFT);
    assert(game.detaches == 0);  // hay que mantenerlo
    run(&time, time + 400, DPAD_LEFT);
    assert(game.detaches == 1 && escape.stage == ESCAPE_RELEASED);
    assert(game.last_velocity_target == TRAILER);  // el remolque sigue con la velocidad del camión
    assert(strstr(game.objective, "Dispara al remolque"));

    run(&time, time + 3000, 0);
    assert(escape.stage == ESCAPE_RELEASED);  // aún no le disparó nadie
    game.shot = true;
    run(&time, time + 2000, 0);
    assert(game.explosions == BLAST_COUNT && escape.stage == ESCAPE_FLEE);
    assert(strstr(game.objective, "Paleto Bay") && escape.trailer == 0);

    game.near_paleto = true;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_DONE && strstr(game.objective, "Escapaste de Sandy Shores"));
    assert(escape.truck == 0 && escape.blip == 0);

    /* Sin dispararle: la fuga lo hace estallar a los 15 s. */
    setup();
    time = 1000;
    run(&time, time + ESCAPE_DELAY_MS + 1500, 0);
    game.in_truck = true;
    game.near_canyon = true;
    run(&time, time + 600, DPAD_LEFT);
    assert(escape.stage == ESCAPE_RELEASED);
    run(&time, time + IGNITE_TIMEOUT_MS - 1000, 0);
    assert(escape.stage == ESCAPE_RELEASED);
    run(&time, time + 3000, 0);
    assert(escape.stage == ESCAPE_FLEE && game.explosions == BLAST_COUNT);

    /* Remolque frágil: un golpe fuerte en el camino lo hace explotar y sale otro camión a los 20 s. */
    setup();
    time = 1000;
    run(&time, time + ESCAPE_DELAY_MS + 1500, 0);
    game.in_truck = true;
    run(&time, time + 2000, 0);
    assert(escape.stage == ESCAPE_DRIVE);
    game.trailer_health = TRAILER_FRAGILE - 1;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_FAILED && strstr(game.objective, "El remolque exploto"));
    game.trailer_health = 1000;
    game.in_truck = false;
    run(&time, time + ESCAPE_RETRY_MS + 2000, 0);
    assert(escape.attempts == 2 && escape.stage == ESCAPE_BOARD && game.explosions == BLAST_COUNT);

    /* El remolque se suelta solo: aviso, y se engancha otra vez al acercarse. */
    game.in_truck = true;
    run(&time, time + 100, 0);
    assert(escape.stage == ESCAPE_DRIVE);
    game.attached = false;
    run(&time, time + 100, 0);
    assert(strstr(game.objective, "Se solto el remolque"));
    game.near_trailer = true;
    run(&time, time + 100, 0);
    assert(game.attached && escape.stage == ESCAPE_DRIVE);

    /* Con otro personaje no aparece. */
    setup();
    game.model = 0x9B22DBAF;  // Franklin
    time = 1000;
    run(&time, time + ESCAPE_DELAY_MS + 5000, 0);
    assert(escape.stage == ESCAPE_IDLE && game.created == 0);

    printf("Huida de Sandy Shores: aviso, camion, persecucion, soltar en el canon, explosion, Paleto, fallo y reintento: OK\n");
    return 0;
}
