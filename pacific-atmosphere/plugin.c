#include "xsdk/plugin.h"
#include "tu0_title.h"
#include "tu0_programs.h"

#include <stddef.h>

enum {
    XAM_CURRENT_TITLE = 0x1CF, XAM_EXECUTION_ID = 0x280, XAM_NOTIFY = 656,
    MAX_SCRIPT_NATIVES = 1024, MAX_SCRIPT_PROGRAMS = 4096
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
#define PLAYER_PED_ID UINT32_C(0x82DB2118)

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
static uint32_t title_generation, last_generation;
static const uint16_t boot_text[] = u"Pacific Atmosphere Engine V1.0 | clima por regiones";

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

static uint32_t menu_native(uint32_t entry, const uint32_t *args, unsigned count)
{
    uint32_t result[4] = {0};
    invoke_with_result(entry, args, count, result);
    return result[0];
}

#define CALL0(entry) menu_native(entry, NULL, 0)
#define CALL(entry, ...) menu_native(entry, (uint32_t[]){__VA_ARGS__}, \
    sizeof((uint32_t[]){__VA_ARGS__}) / sizeof(uint32_t))

static bool mapped(const void *storage, size_t size);

#include "pae.h"

static void dispatch(NativeContext *ctx, uint32_t original)
{
    ((Native)(uintptr_t)original)(ctx);
    if (__atomic_test_and_set(&callback_busy, __ATOMIC_ACQUIRE)) return;
    (void)__atomic_add_fetch(&callback_count, 1, __ATOMIC_RELAXED);
    uint32_t generation = __atomic_load_n(&title_generation, __ATOMIC_ACQUIRE);
    if (generation != last_generation) {
        last_generation = generation;
        pae_reset();
    }
    if (!CALL0(NETWORK_SESSION) && !CALL0(NETWORK_GAME)) {
        bool visible = CALL0(SCREEN_FADED_IN) && !CALL0(PAUSE_MENU_ACTIVE) &&
                       !CALL0(CUTSCENE_ACTIVE) && !CALL0(SWITCH_ACTIVE);
        if (visible && CALL(PLAYER_PLAYING, CALL0(PLAYER_ID))) {
            uint32_t time = original == GET_GAME_TIMER ? ctx->result[0] : CALL0(GET_GAME_TIMER);
            pae_frame(time, CALL0(PLAYER_PED_ID));
        } else {
            pae_suspend();
        }
    } else {
        pae_suspend();
    }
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
           pae_signatures_ok(exact_code);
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

/* ------------------------------------------------------------------ pacific_atmosphere.ini */

static char ini_folder[160], ini_path[200], log_path[200];

static unsigned text_length(const char *t)
{
    unsigned n = 0;
    while (t[n]) ++n;
    return n;
}

static bool text_append(char *out, unsigned *used, unsigned capacity, const char *text)
{
    while (*text) {
        if (*used + 1 >= capacity) return false;
        out[(*used)++] = *text++;
    }
    out[*used] = 0;
    return true;
}

/* La carpeta del plugin, de la ruta con que Dash Launch lo cargó. */
static void plugin_folder(HANDLE module)
{
    const LDR_DATA_TABLE_ENTRY *entry = (const LDR_DATA_TABLE_ENTRY *)(uintptr_t)module;
    ini_folder[0] = 0;
    if (!entry || !mapped(entry, sizeof *entry)) return;
    const unsigned bytes = entry->full_dll_name[0] >> 16;
    const uint16_t *wide = (const uint16_t *)(uintptr_t)entry->full_dll_name[1];
    unsigned used = 0, slash = 0;
    if (!wide || !bytes || !mapped(wide, bytes)) return;
    for (unsigned i = 0; i < bytes / 2 && used + 1 < sizeof ini_folder; ++i) {
        const char c = wide[i] < 128 ? (char)wide[i] : '_';
        ini_folder[used++] = c;
        if (c == '\\') slash = used;
    }
    ini_folder[slash] = 0;
    if (ini_folder[0] != '\\') ini_folder[0] = 0;  // solo rutas de dispositivo («\Device\...»)
}

static bool read_ini(const char *path)
{
    ANSI_STRING name;
    const unsigned n = text_length(path);
    name.length = (uint16_t)n;
    name.maximum_length = (uint16_t)(n + 1);
    name.pointer = path;
    OBJECT_ATTRIBUTES object = {0, &name, 0};
    IO_STATUS_BLOCK io;
    HANDLE handle;
    if (!NT_SUCCESS(NtCreateFile(&handle, GENERIC_READ | SYNCHRONIZE, &object, &io, 0, 0, FILE_SHARE_READ, FILE_OPEN,
                                 FILE_NON_DIRECTORY_FILE | FILE_SYNCHRONOUS_IO_NONALERT)))
        return false;
    static char text[6144];
    uint64_t offset = 0;
    const NTSTATUS status = NtReadFile(handle, 0, 0, 0, &io, text, sizeof text - 1, &offset);
    NtClose(handle);
    if (!NT_SUCCESS(status)) return false;
    text[io.information < sizeof text ? io.information : sizeof text - 1] = 0;
    pae_config_defaults(&pae.cfg);
    pae_config_text(&pae.cfg, text);
    pae.configured = true;
    return true;
}

static bool try_folder(const char *base)
{
    unsigned used = 0;
    ini_path[0] = 0;
    if (!*base || !text_append(ini_path, &used, sizeof ini_path, base) ||
        (ini_path[used - 1] != '\\' && !text_append(ini_path, &used, sizeof ini_path, "\\")) ||
        !text_append(ini_path, &used, sizeof ini_path, "pacific_atmosphere.ini") || !read_ini(ini_path))
        return false;
    used = 0;
    text_append(log_path, &used, sizeof log_path, ini_path);
    used -= 3;
    log_path[used] = 0;  // «.ini» -> «.»
    text_append(log_path, &used, sizeof log_path, "log");
    return true;
}

static void load_ini(HANDLE module)
{
    static const char *const fallbacks[] = {
        "\\Device\\Harddisk0\\Partition1",
        "\\Device\\Harddisk0\\Partition1\\Plugins",
        "\\Device\\Mass0",
        "\\Device\\Mass0\\Plugins",
        "\\Device\\Mass1",
        "\\Device\\Mass1\\Plugins",
    };
    plugin_folder(module);
    // Al prender la consola los USB tardan en aparecer: se busca el .ini hasta 20 s.
    const int64_t wait = -20000000;
    bool found = false;
    for (unsigned tries = 0; tries < 10 && !found; ++tries) {
        found = try_folder(ini_folder);
        for (unsigned i = 0; i < sizeof fallbacks / sizeof *fallbacks && !found; ++i) found = try_folder(fallbacks[i]);
        if (!found) (void)KeDelayExecutionThread(KERNEL_MODE, 0, &wait);
    }
    if (!found) {
        unsigned used = 0;
        log_path[0] = 0;
        text_append(log_path, &used, sizeof log_path, "\\Device\\Harddisk0\\Partition1\\pacific_atmosphere.log");
        pae_config_defaults(&pae.cfg);
        pae.configured = true;
    }
    xsdk_plugin_log_open(log_path);
    xsdk_plugin_log(found ? "PAE V1.0: configuracion de %s" : "PAE V1.0: sin pacific_atmosphere.ini%s, valores por defecto",
                    found ? ini_path : "");
}

void plugin_main(HANDLE module)
{
    load_ini(module);
    unsigned boot_polls = 0;
    bool boot_queued = false;
    const int64_t interval = -20000000;
    bool attached = false;
    bool reported = false;
    BindStatus previous_binding = BIND_OK;
    uint32_t last_callbacks = 0;
    unsigned idle_polls = 0;
    bool callback_reported = false;
    bool title_wait_logged = false;
    for (;;) {
        (void)KeDelayExecutionThread(KERNEL_MODE, 0, &interval);
        if (!boot_queued && boot_polls < 15 && ++boot_polls >= 8) {
            boot_queued = queue_boot_notification();
            if (boot_queued) xsdk_plugin_log("PAE: aviso de arranque en cola.");
        }
        TitleId current_title = (TitleId)xam_export(XAM_CURRENT_TITLE);
        ExecutionId execution = (ExecutionId)xam_export(XAM_EXECUTION_ID);
        if (!current_title || !execution || current_title() != LSZ_GTA5_TITLE_ID) {
            if (attached) (void)__atomic_add_fetch(&title_generation, 1, __ATOMIC_RELEASE);
            attached = false;
            reported = false;
            previous_binding = BIND_OK;
            idle_polls = 0;
            callback_reported = false;
            last_callbacks = __atomic_load_n(&callback_count, __ATOMIC_RELAXED);
            title_wait_logged = false;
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
            if (!title_wait_logged) {
                const LszExecutionInfo *info = NULL;
                if (!execution(&info) && mapped(info, sizeof(*info))) {
                    xsdk_plugin_log("PAE: GTA V detectado con media=%08X version=%08X base=%08X disco=%u.",
                        (unsigned)info->media_id, (unsigned)info->version,
                        (unsigned)info->base_version, (unsigned)info->disc_number);
                    title_wait_logged = true;
                }
            }
            continue;
        }
        if (!code_matches()) {
            if (!reported) xsdk_plugin_log("PAE TU0: las firmas del ejecutable no coinciden.");
            reported = true;
            continue;
        }
        if (!reported) xsdk_plugin_log("PAE TU0: firmas correctas, esperando scripts activos.");
        reported = true;
        uint32_t detail = 0, script = 0;
        unsigned new_bindings = 0;
        const BindStatus binding = bind_callback(&detail, &script, &new_bindings);
        if (new_bindings) {
            xsdk_plugin_log("PAE TU0: %u conexiones nuevas; ultimo script %08X usando %08X.",
                            new_bindings, (unsigned)script, (unsigned)detail);
        } else if (binding != previous_binding && binding != BIND_OK) {
            xsdk_plugin_log("PAE TU0: %s = %08X.", bind_status_text(binding), (unsigned)detail);
        }
        if (idle_polls >= 3 && !callback_reported) {
            xsdk_plugin_log("PAE TU0: esperando que GTA ejecute una funcion conectada.");
            callback_reported = true;
        }
        previous_binding = binding;
        attached = attached || binding == BIND_OK;
    }
}
