/* Prueba en el PC de la «Huida de Sandy Shores» de Trevor (escape.c) con los natives simulados. */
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

enum { PLAYER = 10, OWN_CAR = 20, TRUCK = 500, TRAILER = 501 };
static struct {
    uint32_t model, created, blip_seq, last_velocity_target, speed_bits, next_cam, song;
    int32_t trailer_health;
    bool in_truck, in_own_car, attached, near_canyon, near_paleto, near_point, near_truck, near_trailer;
    bool music, rendering, slow;
    int live_cams;
    unsigned chasers, explosions, detaches, attaches, routes, fuel, interps, leaves, aims, drives;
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
    case CAR_OF_PED: return game.in_truck ? TRUCK : game.in_own_car ? OWN_CAR : 0;
    case PUT_IN_CAR: assert(args[1] == TRUCK); game.in_truck = true; game.in_own_car = false; return 0;
    case LEAVE_CAR: ++game.leaves; game.in_own_car = false; return 0;
    case AIM_AT: ++game.aims; return 0;
    case DRIVE_TO: ++game.drives; return 0;
    case ENTITY_HEALTH: return (uint32_t)game.trailer_health;
    case SET_HEALTH: game.trailer_health = (int32_t)args[1]; return 0;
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
        return args[0] == PLAYER ? game.near_truck : game.near_trailer;
    case TEXT_ADD: strncpy(game.text, (const char *)PTR(args[0]), sizeof game.text - 1); return 0;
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
    assert(anchor == TRUCK && player == PLAYER);
    ++game.chasers;
    return true;
}

void lsz_fuel_set(uint32_t car, unsigned percent) { assert(car == TRUCK); game.fuel = percent; }
void lsz_travel_audio_set(bool playing) { game.music = playing; }
void lsz_travel_audio_song(unsigned song) { game.song = song; }

static void run_input(uint32_t *time, uint32_t until, uint16_t buttons, int stick_x, int stick_y, bool trigger)
{
    for (; *time < until; *time += 33) escape_frame(*time, PLAYER, buttons, stick_x, stick_y, trigger);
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
    game.near_truck = true;
    run(time, *time + 100, 0);
    assert(escape.stage == ESCAPE_INTRO && game.music && game.song == LSZ_SONG_TREVOR_ESCAPE);
    assert(game.rendering && game.leaves == 1);  // primera toma: se baja de su camioneta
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

    /* Con otro personaje no aparece. */
    setup();
    game.model = 0x9B22DBAF;  // Franklin
    time = 1000;
    run(&time, time + ESCAPE_DELAY_MS + 5000, 0);
    assert(escape.stage == ESCAPE_IDLE && game.created == 0);

    /* Conversión de enteros a bits de float para la mira. */
    assert(sixteenths_bits(16) == bits(1.0f) && sixteenths_bits(-24) == bits(-1.5f) && sixteenths_bits(11) == bits(0.6875f));
    assert(meters(bits(1060.7f)) == 1060 && meters(bits(-210.2f)) == -210);

    printf("Huida de Sandy Shores: ruta al camion, cinematica de entrada con la cancion, persecucion, frenar, "
           "soltar en el canon, disparo apuntado, explosion, partida, pausa, fallo y reintento: OK\n");
    return 0;
}
