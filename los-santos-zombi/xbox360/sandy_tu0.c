#include "xsdk/plugin.h"
#include "tu0_title.h"
#include "tu0_programs.h"
#ifdef LSZ_PHASE_ONE
#include "phase_one.h"
#include "storage.h"
#include "trace.h"
#ifndef LSZ_PHASE_ONE
#define lsz_log xsdk_plugin_log  // sin fase uno no se enlaza trace.c
#endif
#include "story_save.h"
#endif

#include <stddef.h>

enum {
    XAM_CURRENT_TITLE = 0x1CF,
    XAM_EXECUTION_ID = 0x280,
    XAM_NOTIFY = 656,
    MAX_SCRIPT_NATIVES = 1024,
    MAX_SCRIPT_PROGRAMS = 4096,
};

#define GTA_MEDIA_ID UINT32_C(0x79E465C5)
#define GTA_VERSION UINT32_C(0x00000009)
#define SCRIPT_THREADS UINT32_C(0x83C5D050)
#define PROGRAM_REGISTRY UINT32_C(0x83C5CB98)
#define PROGRAM_LOCK UINT32_C(0x83C5CB78)
#define GAME_LOCK_ENTER UINT32_C(0x823C04D8)
#define GAME_LOCK_LEAVE UINT32_C(0x823C0578)
#define MAIN_PERSISTENT UINT32_C(0x5700179C)
#define GET_GAME_TIMER UINT32_C(0x82D666B8)
#define PLAYER_ID UINT32_C(0x82DB1EA8)
#define SCREEN_FADED_IN UINT32_C(0x82D590E0)
#define PLAYER_PLAYING UINT32_C(0x82DB1198)
#define PAUSE_MENU_ACTIVE UINT32_C(0x82D63610)
#define CUTSCENE_ACTIVE UINT32_C(0x82D5AF20)
#define MISSION_FLAG UINT32_C(0x82D66020)
#define NETWORK_GAME UINT32_C(0x82DA6308)
#define NETWORK_SESSION UINT32_C(0x82DA6320)
#define SWITCH_ACTIVE UINT32_C(0x82DB6558)
#define NEARBY_PEDS UINT32_C(0x82DD6268)
#define PED_IS_PLAYER UINT32_C(0x82DD1488)
#define PED_IS_HUMAN UINT32_C(0x82DD1858)
#define PED_IS_ARMED UINT32_C(0x82DFC4D8)
#define MISSION_ENTITY UINT32_C(0x82D77A50)
#define ENTITY_AT_COORD UINT32_C(0x82D77B10)
#define TASK_COMBAT UINT32_C(0x82DE6A58)
#define KEEP_TASK UINT32_C(0x82DD3428)


#ifndef LSZ_PHASE_ONE
static const uint32_t sandy_search_radius = UINT32_C(0x44480000); // 800 m
#endif

typedef struct {
    uint32_t *result;
    uint32_t arg_count;
    uint32_t *args;
    uint32_t vector_count;
    uint32_t vector_space[24];
} NativeContext;

typedef void (*Native)(NativeContext *);
typedef uint32_t (*TitleId)(void);
typedef uint32_t (*ExecutionId)(const LszExecutionInfo **);
typedef void (*NotifyQueue)(uint32_t, uint32_t, uint64_t, const uint16_t *, void *);

_Static_assert(offsetof(NativeContext, args) == 8, "RAGE script ABI");
_Static_assert(sizeof(uintptr_t) == 4, "Xbox 360 pointers");

static unsigned char callback_busy;
static uint32_t callback_count;
static bool game_callback_logged;
static bool callback_seen;
static uint32_t last_tick;
#ifndef LSZ_PHASE_ONE
static bool seeded, chord_was_down, waiting_input_release;
#endif
#ifdef LSZ_PHASE_ONE
static uint32_t title_generation, last_generation;
static bool active_story;
#endif

#ifdef LSZ_PHASE_ONE
static const uint16_t boot_text[] = u"Los Santos Zombi V2.64: plugin cargado";
#else
static const uint16_t ready_text[] = u"Los Santos Zombi: LB + RB + X para iniciar";
#endif
#ifndef LSZ_PHASE_ONE
static const uint16_t infected_text[] = u"Los Santos Zombi: primer infectado cerca";
#endif

static void *xam_export(unsigned ordinal)
{
    HANDLE module = 0;
    void *fn = NULL;
    if (XexGetModuleHandle("xam.xex", &module) || !module ||
        XexGetProcedureAddress(module, ordinal, &fn)) return NULL;
    return fn;
}

void lsz_show(const uint16_t *message)
{
    NotifyQueue notify = (NotifyQueue)xam_export(XAM_NOTIFY);
    if (notify) notify(14, 0, 2, message, NULL);
}

#ifdef LSZ_PHASE_ONE
static uint32_t boot_notification(void *context)
{
    (void)context;
    lsz_show(boot_text);
    return 0;
}

static void finish_boot_notification(uint32_t (*entry)(void *), void *context)
{
    ExTerminateThread(entry(context));
}

static bool queue_boot_notification(void)
{
    if (!xam_export(XAM_NOTIFY)) return false;
    HANDLE thread = 0;
    uint32_t id;
    if (!NT_SUCCESS(ExCreateThread(&thread, 32 * 1024, &id,
        (void *)finish_boot_notification, (void *)boot_notification, NULL, 0)) || !thread) return false;
    (void)NtClose(thread);
    return true;
}
#endif

static void invoke_with_result(uint32_t entry, const uint32_t *args, unsigned count, uint32_t *result)
{
    uint32_t safe_args[24];
    if (count > sizeof(safe_args) / sizeof(*safe_args)) return;
    for (unsigned i = 0; i < sizeof(safe_args) / sizeof(*safe_args); ++i) {
        safe_args[i] = i < count ? args[i] : 0;
    }
    NativeContext ctx;
    ctx.result = result;
    ctx.arg_count = count;
    ctx.args = safe_args;
    ctx.vector_count = 0;
    ((Native)(uintptr_t)entry)(&ctx);
    // RAGE stages output vectors in aligned slots and records each caller destination.
    for (unsigned i = 0; i < ctx.vector_count && i < 4; ++i) {
        uint32_t *destination = (uint32_t *)(uintptr_t)ctx.vector_space[i];
        const uint32_t *vector = &ctx.vector_space[4 + i * 4];
        destination[0] = vector[0];
        destination[1] = vector[1];
        destination[2] = vector[2];
    }
}

uint32_t lsz_native(uint32_t entry, const uint32_t *args, unsigned count)
{
    uint32_t result[4] = {0};
    invoke_with_result(entry, args, count, result);
    return result[0];
}

#ifdef LSZ_PHASE_ONE
LszVector lsz_vector_native(uint32_t entry, const uint32_t *args, unsigned count)
{
    uint32_t result[4] = {0};
    invoke_with_result(entry, args, count, result);
    return (LszVector){result[0], result[1], result[2]};
}
#endif

#ifndef LSZ_PHASE_ONE
#define CALL0(entry) lsz_native(entry, NULL, 0)
#define CALL(entry, ...) lsz_native(entry, (uint32_t[]){__VA_ARGS__}, \
    sizeof((uint32_t[]){__VA_ARGS__}) / sizeof(uint32_t))
#endif

#ifdef LSZ_PHASE_ONE
#define PLAYER_PED_ID UINT32_C(0x82DB2118)
#define ENTITY_DEAD LSZ_DEAD
#define PED_MODEL LSZ_PED_MODEL
#define SET_WEATHER UINT32_C(0x82D66208)
#define TREVOR UINT32_C(0x9B810FA2)
#define FRANKLIN UINT32_C(0x9B22DBAF)
#include "sandy_camera.h"
#include "sandy_route.h"
#else
#include "sandy_intro.h"
#endif

static bool playable_freeroam(void)
{
    return !CALL0(NETWORK_SESSION) && !CALL0(NETWORK_GAME) &&
           CALL0(SCREEN_FADED_IN) &&
           !CALL0(PAUSE_MENU_ACTIVE) &&
           !CALL0(CUTSCENE_ACTIVE) && !CALL0(MISSION_FLAG) &&
           !CALL0(SWITCH_ACTIVE) && CALL(PLAYER_PLAYING, CALL0(PLAYER_ID));
}

#ifndef LSZ_PHASE_ONE
static bool input_pressed(void)
{
    INPUT_STATE state;
    const uint16_t chord = INPUT_GAMEPAD_LEFT_SHOULDER | INPUT_GAMEPAD_RIGHT_SHOULDER | INPUT_GAMEPAD_X;
    const bool down = XamInputGetState(0, 0, &state) == 0 &&
        (state.gamepad.buttons & chord) == chord;
    if (waiting_input_release) {
        if (!down) waiting_input_release = false;
        chord_was_down = down;
        return false;
    }
    const bool pressed = down && !chord_was_down;
    chord_was_down = down;
    return pressed;
}

static void find_first_infected(uint32_t time)
{
    if (seeded || (int32_t)(time - outbreak_search) < 0) return;
    outbreak_search = time + 2500;
    const uint32_t player = CALL0(PLAYER_PED_ID);
    if (player != actor || !CALL(ENTITY_AT_COORD, player, sandy_x, sandy_y, sandy_z,
                                sandy_search_radius, sandy_search_radius, ground_probe, 0, 1, 0)) {
        return;
    }

    enum { PED_LIMIT = 12 };
    uint32_t nearby[1 + PED_LIMIT] = {PED_LIMIT};
    const unsigned count = CALL(NEARBY_PEDS, player, (uint32_t)(uintptr_t)nearby, UINT32_MAX);
    for (unsigned i = 1; i <= count && i <= PED_LIMIT; ++i) {
        const uint32_t ped = nearby[i];
        if (!ped || ped == player || CALL(PED_IS_PLAYER, ped) || !CALL(PED_IS_HUMAN, ped) ||
            CALL(MISSION_ENTITY, ped) || CALL(ENTITY_DEAD, ped, 0) ||
            CALL(PED_IN_VEHICLE, ped, 0) || CALL(PED_IS_ARMED, ped, 7)) continue;
        (void)CALL(TASK_COMBAT, ped, player, 0, 16);
        (void)CALL(KEEP_TASK, ped, 1);
        seeded = true;
        lsz_show(infected_text);
        return;
    }
}

#endif

#ifdef LSZ_PHASE_ONE
/* V2.53: el avance de la historia vive en la partida de GTA (story_save.h). Se lee 3 s después de volver al modo
 * libre (así GTA ya terminó de cargar la partida) y luego cada 2 s; si cambia sin que el mod lo escribiera, es que
 * se cargó otra partida. */
#define STAT_SET_INT UINT32_C(0x82DDC3A8)  // STAT_SET_INT 0xf663ad25
#define STAT_GET_INT UINT32_C(0x82DDC6E0)  // STAT_GET_INT 0x915915c0
static uint32_t story_known, story_id, story_ready_at, story_next;
static int32_t story_buffer;

static uint32_t story_read_stat(void)
{
    story_buffer = 0;
    if (!CALL(STAT_GET_INT, LSZ_STORY_STAT, (uint32_t)(uintptr_t)&story_buffer, UINT32_MAX)) return 0;
    return (uint32_t)story_buffer;
}

static void story_write(uint32_t value)
{
    (void)CALL(STAT_SET_INT, LSZ_STORY_STAT, value, 1);
    story_known = value;
    lsz_trace_event("historia: avance %08X anotado en la partida (se guarda cuando guardes en GTA)", (unsigned)value);
}

/* Deja el mod como recién arrancado, sin tocar la estadística. */
static void story_world_reset(void)
{
    if (arrival_scene.camera || exploring) scene_clear(false);
    forget_route();
    sandy_reset();
    exploring = false;
    explore_started = cast_retry = 0;
    arrival_scene = (ArrivalScene){0};
    lsz_phase_reset();
    lsz_refuge_reset();
    lsz_fuel_reset();
    lsz_damage_reset();
    lsz_escape_reset();
    story_id = 0;
}

static void story_resume(uint32_t time, uint32_t value)
{
    story_world_reset();
    story_id = lsz_story_id(value);
    story_known = value;
    const uint32_t flags = lsz_story_flags(value);
    arrived = true;
    lsz_phase_begin(time);
    sandy_storm_start(time);
    lsz_escape_restore(flags);
    lsz_trace_event("historia: partida con apocalipsis %u (avance %08X); se retoma", (unsigned)story_id, (unsigned)flags);
    const uint32_t all = LSZ_STORY_TREVOR | LSZ_STORY_FRANKLIN | LSZ_STORY_MICHAEL;
    sandy_objective((flags & all) == all ? "El apocalipsis sigue. Los tres estan en Paleto Bay."
                                         : "El apocalipsis sigue. Sobrevive.");
}

static void story_tick(uint32_t time, bool just_playable)
{
    if (just_playable) {
        story_ready_at = time + 3000;
        story_next = 0;
        return;
    }
    if ((int32_t)(time - story_ready_at) < 0 || (story_next && (int32_t)(time - story_next) < 0)) return;
    story_next = time + 2000;
    const uint32_t value = story_read_stat();
    if (value != story_known) {
        if (lsz_story_valid(value)) {
            story_resume(time, value);
            return;
        }
        if (!value) {
            if (lsz_story_valid(story_known)) {
                lsz_trace_event("historia: se cargo una partida de antes del apocalipsis");
                story_world_reset();
                sandy_objective("Esta partida es de antes del apocalipsis.");
            }
            story_known = 0;
        } else {
            // Un valor que no es nuestro (el juego la subió): no se borra nada; si hay apocalipsis, se reescribe.
            lsz_trace_event("historia: valor ajeno %08X en la estadistica", (unsigned)value);
            story_known = value;
        }
    }
    if (!arrived) return;
    if (!story_id) story_id = lsz_story_new_id(time ^ callback_count);
    const uint32_t want = lsz_story_make(story_id, lsz_escape_story());
    if (want != story_known) story_write(want);
}
#endif

#ifdef LSZ_PHASE_ONE
/* V2.54: prueba del paquete DLC propio (dlc/lszombi). Al entrar por primera vez al modo libre se pregunta al juego si
 * montó nuestro paquete y, como control, el «Holiday Gift» oficial de Rockstar (mpChristmas). */
#define IS_DLC_PRESENT UINT32_C(0x82D69EF0)     // IS_DLC_PRESENT 0x52b0ba1c
#define DLC_VEHICLE_COUNT UINT32_C(0x82D5C0E8)  // GET_NUM_DLC_VEHICLES 0x1a36487a
#define DLC_LSZOMBI UINT32_C(0xD012C5F0)        // joaat("lszombi"), el nameHash de setup2.xml
#define DLC_MPCHRISTMAS UINT32_C(0x3EF29868)    // joaat("mpChristmas")
static bool dlc_reported;

/* Después de la V2.63: diagnóstico de la lista de paquetes del juego (la que consulta IS_DLC_PRESENT, función
 * 0x829B42C8): objeto global en 0x83886FA0, entradas de 116 bytes en +4, cuántas en +8 (u16). Por entrada: +0 el
 * dispositivo montado, +4 los datos del paquete (XCONTENT_DATA: nombre de archivo en +0x108), +24 el hash de <name>
 * de setup2.xml (solo si se leyó bien), +72 el tipo, +96 el estado (función 0x829CAD48: 0 sin montar, 1 listo,
 * 3 dañado, 4 setup2.xml no se pudo leer, 5 no hay setup2.xml). */
#define DLC_LIST_GLOBAL UINT32_C(0x83886FA0)
// Memoria del juego: 0x40000000-0x7FFFFFFF (virtual), 0x80000000-0x9FFFFFFF (imagen) y 0xA0000000-0xFFFFFFFF
// (vistas de memoria física, donde el juego tiene la lista: en la consola salió 0xC8933B20).
static bool game_pointer(uint32_t value) { return value >= 0x40000000u && !(value & 3u); }

static unsigned dlc_list_report(char *summary, unsigned size)
{
    unsigned used = 0, shown = 0;
    summary[0] = 0;
    const uint32_t list = *(volatile uint32_t *)(uintptr_t)DLC_LIST_GLOBAL;
    if (!game_pointer(list)) {
        lsz_log("DLC lista: no hay objeto (%08X).", (unsigned)list);
        return 0;
    }
    const uint32_t entries = *(volatile uint32_t *)(uintptr_t)(list + 4);
    const unsigned count = *(volatile uint16_t *)(uintptr_t)(list + 8);
    lsz_log("DLC lista: %u paquetes (entradas en %08X).", count, (unsigned)entries);
    for (unsigned i = 0; i < count && i < 12 && game_pointer(entries); ++i) {
        const uint32_t entry = entries + i * 116;
        const volatile uint32_t *w = (const volatile uint32_t *)(uintptr_t)entry;
        char file[44] = "?";
        const uint32_t data = w[1];
        if (game_pointer(data)) {
            for (unsigned c = 0; c < 42; ++c) file[c] = *(const volatile char *)(uintptr_t)(data + 0x108 + c);
            file[42] = 0;
        }
        lsz_log("DLC %u: archivo %.42s nombre %08X tipo %u estado %u (+60 %08X)", i, file, (unsigned)w[6],
                (unsigned)w[18], (unsigned)w[24], (unsigned)w[15]);
        // Para la pantalla: « XXXX:E» (4 letras del archivo y el estado).
        if (used + 8 < size) {
            summary[used++] = ' ';
            for (unsigned c = 0; c < 4; ++c) summary[used++] = file[c] >= ' ' && file[c] <= '~' ? file[c] : '?';
            summary[used++] = ':';
            summary[used++] = (char)('0' + (w[24] < 10 ? w[24] : 9));
            summary[used] = 0;
            ++shown;
        }
    }
    (void)shown;
    return count;
}

static void show_ascii_message(const char *text)
{
    static uint16_t wide[96];
    unsigned i = 0;
    for (; text[i] && i + 1 < sizeof wide / sizeof wide[0]; ++i) wide[i] = (unsigned char)text[i];
    wide[i] = 0;
    lsz_show(wide);
}

static void report_dlc(void)
{
    if (dlc_reported) return;
    dlc_reported = true;
    const bool ours = CALL(IS_DLC_PRESENT, DLC_LSZOMBI) != 0;
    const bool christmas = CALL(IS_DLC_PRESENT, DLC_MPCHRISTMAS) != 0;
    const unsigned vehicles = CALL0(DLC_VEHICLE_COUNT);
    lsz_log("DLC: lszombi=%s, mpChristmas (control)=%s, vehiculos DLC=%u.", ours ? "SI" : "no",
                    christmas ? "SI" : "no", vehicles);
    lsz_trace_event("DLC: lszombi=%s, mpChristmas=%s, vehiculos DLC=%u", ours ? "SI" : "no",
                    christmas ? "SI" : "no", vehicles);
    if (ours) lsz_show(u"Los Santos Zombi: paquete DLC cargado");
    else if (christmas) lsz_show(u"Los Santos Zombi: paquete DLC no encontrado (el de Rockstar si)");
    else lsz_show(u"Los Santos Zombi: ningun paquete DLC detectado");
    if (!ours) {
        // Qué paquetes ve el juego y en qué estado quedó cada uno (archivo:estado), para saber por qué no carga.
        char summary[64], text[96];
        const unsigned count = dlc_list_report(summary, sizeof summary);
        static const char head[] = "LSZ DLC: lista ";
        unsigned n = 0;
        for (; head[n]; ++n) text[n] = head[n];
        if (count >= 10) text[n++] = (char)('0' + count / 10 % 10);
        text[n++] = (char)('0' + count % 10);
        for (unsigned c = 0; summary[c] && n + 1 < sizeof text; ++c) text[n++] = summary[c];
        text[n] = 0;
        show_ascii_message(text);
    }
}
#endif

#ifdef LSZ_PHASE_ONE
/* V2.64: las mecánicas (casas y barricadas, cargar piezas, quitar puertas y piezas de los carros, el mecánico, el
 * parkour, la gasolina y el daño por piezas) funcionan desde que abres el juego, sin empezar el apocalipsis. Antes
 * solo corrían con el brote ya empezado. No corren durante las cinemáticas del viaje a Sandy Shores. */
static void mechanics_before_outbreak(uint32_t time, bool full_tick)
{
    const uint32_t player = CALL0(PLAYER_PED_ID);
    LSZ_STEP("antes del brote: refugios y controles");
    lsz_refuge_update(time, player, full_tick);
    LSZ_STEP("antes del brote: gasolina");
    lsz_fuel_update(time, player);
    LSZ_STEP("antes del brote: danio por piezas");
    lsz_damage_update(time, player);
}
#endif

static void game_frame(uint32_t time)
{
    const bool full_tick = time - last_tick >= 100;
#ifdef LSZ_PHASE_ONE
    lsz_trace_time(time, full_tick, arrived);
    // Registro ampliado: cambios del jugador (cada 100 ms) y pasos del fotograma.
    if (full_tick && active_story) {
        // V2.62: el mando ya no se anota (cada botón eran varias escrituras al disco y trababa el juego).
        const uint32_t trace_player = CALL0(PLAYER_PED_ID);
        lsz_trace_player(trace_player, trace_player ? (uint32_t)CALL(PED_MODEL, trace_player) : 0,
                         trace_player && CALL(LSZ_PED_IN_VEHICLE, trace_player, 1),
                         trace_player && CALL(UINT32_C(0x82DD1B08), trace_player));
    }
    LSZ_STEP("fotograma");
#endif
#ifdef LSZ_PHASE_ONE
    if (arrival_scene.camera && active_story) scene_controls();
    if (!full_tick) {
        if (arrived && active_story) {
            const uint32_t player = CALL0(PLAYER_PED_ID);
            LSZ_STEP("corto: fase uno");
            lsz_phase_update(time, player, false);
            LSZ_STEP("corto: refugios y controles");
            lsz_refuge_update(time, player, false);
            LSZ_STEP("corto: gasolina");
            lsz_fuel_update(time, player);
            LSZ_STEP("corto: danio por piezas");
            lsz_damage_update(time, player);
            LSZ_STEP("corto: huida");
            lsz_escape_update(time, player, &chop, family);
        } else if (active_story && !arrival_scene.camera) {
            mechanics_before_outbreak(time, false);  // V2.64
        }
        return;
    }
#else
    if (!full_tick) return;
#endif
    last_tick = time;
#ifdef LSZ_PHASE_ONE
    if (storm_active && !CALL0(NETWORK_SESSION) && !CALL0(NETWORK_GAME))
        sandy_storm_update(time);
#endif
    if (!playable_freeroam()) {
#ifdef LSZ_PHASE_ONE
        if (active_story && arrived && !CALL0(NETWORK_SESSION) && !CALL0(NETWORK_GAME)) {
            lsz_trace_event("pausa: el juego salio del modo libre (cinematica, menu, mision o carga)");
            lsz_phase_pause();
            lsz_refuge_pause();
            lsz_fuel_pause();
            lsz_damage_pause();
            lsz_escape_pause();
        } else if (active_story && !CALL0(NETWORK_SESSION) && !CALL0(NETWORK_GAME)) {
            // V2.64: las mecánicas ya corren antes del brote, así que también se pausan.
            lsz_trace_event("pausa (antes del brote): el juego salio del modo libre");
            lsz_refuge_pause();
            lsz_fuel_pause();
            lsz_damage_pause();
        }
        if (arrival_scene.camera || exploring) {
            scene_clear(false);
        }
        active_story = false;
#else
        if (streaming) stop_loading();
        waiting_input_release = true;
#endif
        return;
    }
#ifdef LSZ_PHASE_ONE
    const bool just_playable = !active_story;
    active_story = true;
    story_tick(time, just_playable);
    report_dlc();
#endif
    if (!callback_seen) {
        callback_seen = true;
#ifdef LSZ_PHASE_ONE
        lsz_log("Sandy: callback ejecutado en modo libre.");
#else
        lsz_show(ready_text);
#endif
    }

#ifdef LSZ_PHASE_ONE
    if (!arrived && !arrival_scene.camera) mechanics_before_outbreak(time, true);  // V2.64
    if (exploring) {
        uint32_t player = CALL0(PLAYER_PED_ID);
        if (arrival_scene.camera) {
            int result = infection_scene_tick(time, player);
            if (result > 0) {
                const uint32_t attacker = arrival_scene.attacker, civilian = arrival_scene.civilian;
                scene_clear(true);
                lsz_scene_commit(time, attacker, civilian);
                exploring = false;
                arrived = true;
                lsz_trace_event("BROTE: empieza tras la escena del primer infectado");
                lsz_trace_window(90000);
                sandy_objective("Sobrevive al brote de Sandy Shores.");
            } else if (result < 0) {
                scene_clear(false);
                cast_retry = time + 1500;
            }
        } else if (!infection_scene_begin(time, player) && time - explore_started >= 60000u) {
            scene_clear(false);
            exploring = false;
            arrived = true;
            lsz_trace_event("BROTE: empieza sin escena (60 s explorando)");
            lsz_trace_window(90000);
            lsz_phase_begin(time);
            sandy_objective("Sobrevive al brote de Sandy Shores.");
        }
        return;
    }
    if (arrival_scene.camera) {
        uint32_t player = CALL0(PLAYER_PED_ID);
        int result = scene_tick(time, player);
        // V2.37: la tormenta empieza 4 s después de entrar en el desierto; si eso no pasa, al llegar a Sandy Shores.
        const bool desert_storm = scene_desert_at && (int32_t)(time - scene_desert_at) >= 4000;
        if ((desert_storm || arrival_scene.final_leg) && !arrival_storm_started) {
            lsz_trace_event("viaje: empieza la tormenta (%s)", desert_storm ? "100 m dentro del desierto" : "tramo final");
            sandy_storm_start(time);
            arrival_storm_started = true;
        }
        if (!result) return;
        scene_clear(false);
        if (result > 0) {
            explore_begin(time);
            sandy_objective("Explora Sandy Shores.");
        } else {
            sandy_objective("Sube al vehiculo para retomar el viaje.");
            approach_retry = time + 4000;
        }
        return;
    }
#endif
    if (arrived) {
#ifdef LSZ_PHASE_ONE
        const uint32_t player = CALL0(PLAYER_PED_ID);

        LSZ_STEP("brote: fase uno");
        lsz_phase_update(time, player, true);
        LSZ_STEP("brote: refugios y controles");
        lsz_refuge_update(time, player, true);
        LSZ_STEP("brote: gasolina");
        lsz_fuel_update(time, player);
        LSZ_STEP("brote: danio por piezas");
        lsz_damage_update(time, player);
        LSZ_STEP("brote: huida");
        lsz_escape_update(time, player, &chop, family);
        LSZ_STEP("brote: fin del fotograma");
#else
        find_first_infected(time);
#endif
        return;
    }
#ifdef LSZ_PHASE_ONE
    sandy_route_update(time, CALL0(PLAYER_PED_ID));
#else
    const bool pressed = input_pressed();
    if (streaming) {
        finish_loading(time);
        return;
    }
    if (pressed) start_loading(time);
#endif
}

static void dispatch(NativeContext *ctx, uint32_t original)
{
    ((Native)(uintptr_t)original)(ctx);
    if (__atomic_test_and_set(&callback_busy, __ATOMIC_ACQUIRE)) return;
    (void)__atomic_add_fetch(&callback_count, 1, __ATOMIC_RELAXED);
#ifdef LSZ_PHASE_ONE
    const uint32_t generation = __atomic_load_n(&title_generation, __ATOMIC_ACQUIRE);
    if (generation != last_generation) {
        last_generation = generation;
        sandy_reset();
        exploring = false;
        explore_started = cast_retry = 0;
        arrival_scene = (ArrivalScene){0};
        callback_seen = false;
        game_callback_logged = false;
        active_story = false;
        last_tick = 0;
        lsz_phase_reset();
        lsz_refuge_reset();
        lsz_fuel_reset();
        lsz_damage_reset();
        lsz_escape_reset();
        story_known = story_id = story_ready_at = story_next = 0;
        dlc_reported = false;
    }
#endif
    if (!game_callback_logged) {
        game_callback_logged = true;
        lsz_log("Sandy TU0: GTA ejecuta una funcion del plugin.");
    }
    const uint32_t time = original == GET_GAME_TIMER ? ctx->result[0] : CALL0(GET_GAME_TIMER);
    game_frame(time);
    __atomic_clear(&callback_busy, __ATOMIC_RELEASE);
}

static void timer_callback(NativeContext *ctx) { dispatch(ctx, GET_GAME_TIMER); }
static void protagonist_callback(NativeContext *ctx) { dispatch(ctx, PLAYER_PED_ID); }
static void player_id_callback(NativeContext *ctx) { dispatch(ctx, PLAYER_ID); }
static void player_playing_callback(NativeContext *ctx) { dispatch(ctx, PLAYER_PLAYING); }

static bool mapped(const void *storage, size_t size)
{
    const uintptr_t start = (uintptr_t)storage;
    if (start < 0x10000u || size == 0 || size - 1 > UINT32_MAX - start) return false;
    const uintptr_t finish = start + size - 1;
    if (!MmIsAddressValid(storage) || !MmIsAddressValid((const void *)finish)) return false;
    for (uintptr_t page = start & ~(uintptr_t)0xfffu;
         (finish & ~(uintptr_t)0xfffu) > page;) {
        page += 0x1000u;
        if (!MmIsAddressValid((const void *)page)) return false;
    }
    return true;
}

static bool exact_code(uint32_t address, uint32_t expected)
{
    const volatile uint8_t *code = (const volatile uint8_t *)(uintptr_t)address;
    if (!mapped((const void *)code, 32)) return false;
    uint32_t hash = UINT32_C(2166136261);
    for (unsigned i = 0; i < 32; ++i) hash = (hash ^ code[i]) * UINT32_C(16777619);
    return hash == expected;
}

static bool code_matches(void)
{
    return exact_code(0x823acc28, 0xd9940a9d) && exact_code(0x83438750, 0x2bd30e81) &&
           exact_code(GAME_LOCK_ENTER, 0x2e1e3e0f) && exact_code(GAME_LOCK_LEAVE, 0x2f0808d3) &&
           exact_code(0x83438e64, 0xbe39a734) && exact_code(0x83439098, 0x9f48ee5d) &&
           exact_code(0x8343bad0, 0x06a9bc21) &&
           exact_code(GET_GAME_TIMER, 0x44f3e521) && exact_code(PLAYER_PED_ID, 0x15604cc4) &&
           exact_code(SET_WEATHER, 0x5a4730cc) &&
#ifdef LSZ_PHASE_ONE
           exact_code(CLEAR_PERSISTENT_WEATHER, 0xc6ced182) && exact_code(SET_WEATHER_NOW, 0x5a4730cc) &&
           exact_code(SCENE_RADIO_STATION, 0xa5b766a1) &&
           exact_code(SCENE_MODEL_CAR, 0xf6526bf3) && exact_code(SCENE_MODEL_PLANE, 0xf6526bf3) &&
           exact_code(SCENE_MODEL_HELI, 0xf6526bf3) && exact_code(SCENE_MODEL_BIKE, 0xa5cf7df3) &&
           exact_code(SCENE_MODEL_BICYCLE, 0xf6526bf3) && exact_code(SCENE_MODEL_QUAD, 0xf6526bf3) &&
           exact_code(SCENE_IN_AIR, 0x791c0190) &&
           exact_code(SCENE_LEAVE, 0x657dde26) && exact_code(SCENE_WALK, 0x373ce846) &&
           exact_code(CHOP_ENTER_VEHICLE, 0x89019400) && exact_code(CHOP_PUT_IN_VEHICLE, 0x028afab0) &&
           exact_code(CHOP_IN_VEHICLE, 0xf663ad25) && exact_code(CHOP_SEATS, 0x2dec6b10) &&
           exact_code(SCENE_CLEAR_TASK, 0x6b24257f) && exact_code(SCENE_ENTITY_SPEED, 0x1a9537c6) && exact_code(SCENE_SPEED, 0x103e3ca1) &&
           lsz_phase_signatures(exact_code) && lsz_refuge_signatures(exact_code) && lsz_fuel_signatures(exact_code) && lsz_damage_signatures(exact_code) && lsz_escape_signatures(exact_code) && exact_code(ENTITY_AT_COORD, 0x874c5f5a) &&
           exact_code(STAT_SET_INT, 0xf663ad25) && exact_code(STAT_GET_INT, 0x915915c0) &&
           exact_code(IS_DLC_PRESENT, 0x52b0ba1c) && exact_code(DLC_VEHICLE_COUNT, 0x1a36487a) &&
           exact_code(GET_PLAYER_GROUP, 0x23a4076e) && exact_code(SET_PED_AS_GROUP_MEMBER, 0x8abe1935) &&
           exact_code(REMOVE_PED_FROM_GROUP, 0x17e309fd) &&
           exact_code(IS_PED_GROUP_MEMBER, 0x915915c0) &&
           exact_code(ADD_BLIP_FOR_COORD, 0x232d5336) && exact_code(SET_BLIP_ROUTE, 0xb47e0708) &&
           exact_code(REMOVE_BLIP, 0x67246451) && exact_code(DOES_BLIP_EXIST, 0x3877592f) &&
           exact_code(IS_WAYPOINT_ACTIVE, 0xdcb17b72) && exact_code(SET_BLIP_COLOUR, 0x4065a1da) &&
           exact_code(BEGIN_TEXT_PRINT, 0x41218862) && exact_code(ADD_TEXT_SUBSTRING, 0x09c69394) &&
           exact_code(END_TEXT_PRINT, 0x6fbf6cdd) &&
           exact_code(CREATE_CAM, 0xe7866c2c) && exact_code(ATTACH_CAM_TO_ENTITY, 0x89230605) &&
           exact_code(SCENE_CAM_ACTIVE, 0xbb2582d9) && exact_code(POINT_CAM_AT_ENTITY, 0x89230605) &&
           exact_code(SET_CAM_NEAR_CLIP, 0x8aa22ac5) && exact_code(SET_CAM_FOV, 0x3a1b3d5a) &&
           exact_code(RENDER_SCRIPT_CAMS, 0x2734b460) && exact_code(DESTROY_CAM, 0x7b54d651);
#else
           exact_code(START_LOAD_SCENE, 0x56e5fcb5) && exact_code(CREATE_VEHICLE, 0x0f3d3bd5) &&
           exact_code(GROUND_HEIGHT, 0xc5e270ef);
#endif
}

typedef struct {
    LszScriptThreadEntry *entries;
    uint16_t count;
} ScriptThreadTable;

typedef enum {
    BIND_WAIT_TABLE, BIND_WAIT_REGISTRY, BIND_WAIT_SCRIPT, BIND_WAIT_NATIVES, BIND_NO_SUPPORTED_NATIVE,
    BIND_NOT_WRITABLE, BIND_RETRY, BIND_OK
} BindStatus;

typedef struct {
    uint32_t address;
    Native replacement;
} CallbackOption;

static const CallbackOption callback_options[] = {
    { GET_GAME_TIMER, timer_callback },
    { PLAYER_PED_ID, protagonist_callback },
    { PLAYER_ID, player_id_callback },
    { PLAYER_PLAYING, player_playing_callback },
};

static uint32_t *program_view(uint32_t address)
{
    uint32_t *program = (uint32_t *)(uintptr_t)address;
    return !(address & 3u) && mapped(program, LSZ_PROGRAM_HEADER_SIZE) ? program : NULL;
}

static uint32_t *thread_view(uint32_t address)
{
    uint32_t *thread = (uint32_t *)(uintptr_t)address;
    return !(address & 3u) && mapped(thread, LSZ_THREAD_HEADER_SIZE) ? thread : NULL;
}

typedef void (*GameLock)(void *);

static BindStatus bind_callback(uint32_t *detail, uint32_t *script, unsigned *new_bindings)
{
    const volatile ScriptThreadTable *table = (const volatile ScriptThreadTable *)(uintptr_t)SCRIPT_THREADS;
    if (!mapped((const void *)table, sizeof(*table))) return BIND_WAIT_TABLE;
    const unsigned count = table->count;
    const volatile LszScriptThreadEntry *entries = table->entries;
    if (!count || count > MAX_SCRIPT_PROGRAMS || !mapped((const void *)entries, count * sizeof(*entries))) {
        *detail = count;
        return BIND_WAIT_TABLE;
    }

    const LszProgramRegistry *registry = (const LszProgramRegistry *)(uintptr_t)PROGRAM_REGISTRY;
    void *lock = (void *)(uintptr_t)PROGRAM_LOCK;
    if (!mapped(registry, sizeof(*registry)) || !mapped(lock, sizeof(uint64_t))) {
        return BIND_WAIT_REGISTRY;
    }
    ((GameLock)(uintptr_t)GAME_LOCK_ENTER)(lock);

    BindStatus status = BIND_WAIT_SCRIPT;
    unsigned newly_bound = 0;
    bool found_binding = false;
    *detail = count;
    for (unsigned priority = 0; priority < 2 && !newly_bound; ++priority) {
        for (unsigned slot = 0; slot < count && !newly_bound; ++slot) {
            if (table->entries != entries || slot >= table->count) break;
            const uint32_t thread = entries[slot].thread;
            // GTA stores the program hash in the thread when it activates the slot.
            const uint32_t name = lsz_thread_program_name(thread, thread_view);
            if (!name || (name == MAIN_PERSISTENT) != (priority == 0)) continue;
            uint32_t *program = lsz_lookup_program(registry, name, program_view);
            if (!program) continue;

            if (status < BIND_WAIT_NATIVES) status = BIND_WAIT_NATIVES;
            const unsigned native_count = program[LSZ_PROGRAM_NATIVE_COUNT];
            uint32_t *natives = (uint32_t *)(uintptr_t)program[LSZ_PROGRAM_NATIVES];
            if (!native_count || native_count > MAX_SCRIPT_NATIVES ||
                ((uintptr_t)natives & 3u) || !mapped(natives, native_count * sizeof(*natives))) continue;

            if (status < BIND_NO_SUPPORTED_NATIVE) {
                status = BIND_NO_SUPPORTED_NATIVE;
                *detail = native_count;
            }
            bool already_here = false;
            for (unsigned index = 0; index < native_count && !already_here; ++index) {
                const uint32_t address = __atomic_load_n(&natives[index], __ATOMIC_ACQUIRE);
                for (unsigned n = 0; n < sizeof(callback_options) / sizeof(*callback_options); ++n) {
                    if (address == (uint32_t)(uintptr_t)callback_options[n].replacement) {
                        already_here = true;
                        found_binding = true;
                        break;
                    }
                }
            }
            if (already_here) continue;

            for (unsigned n = 0; n < sizeof(callback_options) / sizeof(*callback_options); ++n) {
                const CallbackOption *option = &callback_options[n];
                bool registered = false;
                for (unsigned index = 0; index < native_count; ++index) {
                    uint32_t original = __atomic_load_n(&natives[index], __ATOMIC_ACQUIRE);
                    if (original != option->address) continue;
                    const uint32_t protection = MmQueryAddressProtect((uint32_t)(uintptr_t)&natives[index]);
                    if (protection != PAGE_READWRITE) {
                        if (status <= BIND_NOT_WRITABLE) {
                            status = BIND_NOT_WRITABLE;
                            *detail = protection;
                        }
                        continue;
                    }
                    if (table->entries != entries || table->count <= slot ||
                        entries[slot].thread != thread ||
                        lsz_thread_program_name(thread, thread_view) != name ||
                        program[LSZ_PROGRAM_NATIVES] != (uint32_t)(uintptr_t)natives) break;
                    const uint32_t replacement = (uint32_t)(uintptr_t)option->replacement;
                    if (__atomic_compare_exchange_n(&natives[index], &original, replacement, false,
                                                    __ATOMIC_RELEASE, __ATOMIC_RELAXED)) {
                        *detail = option->address;
                        *script = name;
                        found_binding = true;
                        registered = true;
                        ++newly_bound;
                        break;
                    }
                    status = BIND_RETRY;
                    *detail = option->address;
                }
                if (registered) break;
            }
        }
    }
    ((GameLock)(uintptr_t)GAME_LOCK_LEAVE)(lock);
    *new_bindings = newly_bound;
    return found_binding ? BIND_OK : status;
}

static const char *bind_status_text(BindStatus status)
{
    switch (status) {
    case BIND_WAIT_TABLE: return "tabla de scripts aun no disponible (entradas)";
    case BIND_WAIT_REGISTRY: return "registro de programas de GTA no disponible";
    case BIND_WAIT_SCRIPT: return "hilos aun sin programa asociado (entradas)";
    case BIND_WAIT_NATIVES: return "programas activos sin tabla de funciones preparada";
    case BIND_NO_SUPPORTED_NATIVE: return "scripts activos sin funcion compatible (funciones)";
    case BIND_NOT_WRITABLE: return "tabla de funciones no escribible (proteccion)";
    case BIND_RETRY: return "la funcion cambio durante la conexion (direccion)";
    case BIND_OK: return "callback de modo historia instalado (funcion)";
    }
    return "estado desconocido";
}

static bool matching_title(TitleId current_title, ExecutionId execution)
{
    if (current_title() != LSZ_GTA5_TITLE_ID) return false;
    const LszExecutionInfo *info = NULL;
    if (execution(&info) || !mapped(info, sizeof(*info))) return false;
    return info->title_id == LSZ_GTA5_TITLE_ID && info->media_id == GTA_MEDIA_ID &&
           info->disc_number == 2 && info->version == GTA_VERSION && info->base_version == GTA_VERSION;
}

void plugin_main(HANDLE module)
{
    (void)module;
#ifdef LSZ_PHASE_ONE
    lsz_log_start();  // V2.62: el registro va a memoria; este hilo lo escribe al disco
#endif
#ifdef LSZ_PHASE_ONE
#else
    xsdk_plugin_log_open("\\Device\\Harddisk0\\Partition1\\LosSantosZombi-Sandy.log");
#endif
#ifdef LSZ_PHASE_ONE
    lsz_travel_audio_start();
    unsigned boot_polls = 0;
    bool boot_queued = false;
    bool logging = false;
#else
    lsz_log("Sandy TU0: esperando la edicion 79E465C5.");
#endif
    const int64_t interval = -20000000;
    bool attached = false;
    bool reported = false;
    BindStatus previous_binding = BIND_OK;
    uint32_t last_callbacks = 0;
    unsigned idle_polls = 0;
    bool callback_reported = false;
#ifdef LSZ_PHASE_ONE
    bool title_wait_logged = false;
    bool audio_folder_ready = false;
#endif
    for (;;) {
        (void)KeDelayExecutionThread(KERNEL_MODE, 0, &interval);
#ifdef LSZ_PHASE_ONE
        lsz_log_flush();  // V2.62: lo que el juego anotó en estos 2 s, de una vez y fuera del juego
        if (!logging && lsz_storage_start()) {
            logging = true;
            lsz_log("V2.55: Dash Launch cargo el plugin; esperando GTA V 79E465C5.");
            if (boot_queued) lsz_log("V2.55: aviso de arranque en cola.");
            if (attached) lsz_log("Sandy TU0: callback de modo historia instalado.");
            lsz_travel_audio_report("al arrancar");
        }
        if (!boot_queued && boot_polls < 15 && ++boot_polls >= 8) {
            boot_queued = queue_boot_notification();
            if (boot_queued) lsz_log("V2.55: aviso de arranque en cola.");
        }
#endif
        TitleId current_title = (TitleId)xam_export(XAM_CURRENT_TITLE);
        ExecutionId execution = (ExecutionId)xam_export(XAM_EXECUTION_ID);
        if (!current_title || !execution || current_title() != LSZ_GTA5_TITLE_ID) {
#ifdef LSZ_PHASE_ONE
            if (attached) {
                lsz_travel_audio_set(false);
                (void)__atomic_add_fetch(&title_generation, 1, __ATOMIC_RELEASE);
            }
#endif
            attached = false;
            reported = false;
            previous_binding = BIND_OK;
            idle_polls = 0;
            callback_reported = false;
            last_callbacks = __atomic_load_n(&callback_count, __ATOMIC_RELAXED);
#ifdef LSZ_PHASE_ONE
            title_wait_logged = false;
#endif
            continue;
        }
        const uint32_t callbacks = __atomic_load_n(&callback_count, __ATOMIC_RELAXED);
        if (callbacks != last_callbacks) {
            last_callbacks = callbacks;
            idle_polls = 0;
            callback_reported = false;
            continue;
        }
        if (attached && ++idle_polls < 3) continue;
        if (!matching_title(current_title, execution)) {
#ifdef LSZ_PHASE_ONE
            if (!title_wait_logged) {
                const LszExecutionInfo *info = NULL;
                if (!execution(&info) && mapped(info, sizeof(*info))) {
                    lsz_log("V2.55: GTA V detectado con media=%08X version=%08X base=%08X disco=%u.",
                        (unsigned)info->media_id, (unsigned)info->version,
                        (unsigned)info->base_version, (unsigned)info->disc_number);
                    title_wait_logged = true;
                }
            }
#endif
            continue;
        }
        if (!code_matches()) {
            if (!reported) lsz_log("Sandy TU0: las firmas del ejecutable no coinciden.");
            reported = true;
            continue;
        }
#ifdef LSZ_PHASE_ONE
        if (!audio_folder_ready) audio_folder_ready = lsz_travel_audio_folder();
#endif
        if (!reported) {
            lsz_log("Sandy TU0: firmas correctas, esperando scripts activos.");
#ifdef LSZ_PHASE_ONE
            lsz_travel_audio_report("con GTA V abierto");
#endif
        }
        reported = true;
        uint32_t detail = 0, script = 0;
        unsigned new_bindings = 0;
        const BindStatus binding = bind_callback(&detail, &script, &new_bindings);
        if (new_bindings) {
            lsz_log("Sandy TU0: %u conexiones nuevas; ultimo script %08X usando %08X.",
                            new_bindings, (unsigned)script, (unsigned)detail);
        } else if (binding != previous_binding && binding != BIND_OK) {
            lsz_log("Sandy TU0: %s = %08X.", bind_status_text(binding), (unsigned)detail);
        }
        if (idle_polls >= 3 && !callback_reported) {
            lsz_log("Sandy TU0: esperando que GTA ejecute una funcion conectada.");
            callback_reported = true;
        }
        previous_binding = binding;
        attached = attached || binding == BIND_OK;
    }
}
