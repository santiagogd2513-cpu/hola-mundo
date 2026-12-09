#include "trace.h"

#include <stdarg.h>
#include <stddef.h>
#include "xsdk/plugin.h"
#ifdef __linux__
#include <stdio.h>
#define LSZ_VSNPRINTF(buf, n, f, a) vsnprintf(buf, n, f, a)
#else
#include "xsdk/kernel.h"
#include "storage.h"
#define LSZ_VSNPRINTF(buf, n, f, a) _vsnprintf(buf, n, f, a)
#endif

/* V2.62: el registro ya no escribe en el disco desde el juego. Antes cada línea abría el archivo, escribía y lo
 * cerraba dentro del fotograma: con muchos botones o manejando el juego se trababa esperando al disco (y al
 * soltarse, la física avanzaba de golpe). Ahora las líneas se guardan en memoria y el hilo del plugin las escribe
 * de una vez cada 2 s (lsz_log_flush). */
enum { LOG_BUFFER = 32768, LOG_LINE = 240, LOG_SESSION_LINES = 60000 };

#ifdef __linux__
void lsz_log_start(void) {}
void lsz_log_flush(void) {}
void lsz_log(const char *format, ...)
{
    char line[LOG_LINE];
    va_list args;
    va_start(args, format);
    (void)vsnprintf(line, sizeof line, format, args);
    va_end(args);
    xsdk_plugin_log("%s", line);
}
#else
static char log_buffers[2][LOG_BUFFER];
static uint32_t log_used, log_lines, log_dropped;
static unsigned log_active;
static bool log_ready, log_capped;
static RTL_CRITICAL_SECTION log_lock;

void lsz_log_start(void)
{
    if (log_ready) return;
    RtlInitializeCriticalSection(&log_lock);
    __atomic_store_n(&log_ready, true, __ATOMIC_RELEASE);
}

void lsz_log(const char *format, ...)
{
    if (!__atomic_load_n(&log_ready, __ATOMIC_ACQUIRE)) return;
    char line[LOG_LINE];
    va_list args;
    va_start(args, format);
    int32_t n = (int32_t)LSZ_VSNPRINTF(line, sizeof line - 1, format, args);
    va_end(args);
    if (n < 0 || n > (int32_t)sizeof line - 2) n = (int32_t)sizeof line - 2;
    line[n++] = '\n';
    RtlEnterCriticalSection(&log_lock);
    if (log_lines >= LOG_SESSION_LINES) {
        log_capped = true;
        ++log_dropped;
    } else if (log_used + (uint32_t)n > LOG_BUFFER) {
        ++log_dropped;  // el disco va atrasado: se pierde la línea, no se espera
    } else {
        char *to = log_buffers[log_active] + log_used;
        for (int32_t i = 0; i < n; ++i) to[i] = line[i];
        log_used += (uint32_t)n;
        ++log_lines;
    }
    RtlLeaveCriticalSection(&log_lock);
}

static void log_append(const char *data, uint32_t length)
{
    char path[LSZ_PATH_CAPACITY];
    if (!lsz_storage_path(path, "LosSantosZombi-V1.log")) return;
    uint16_t size = 0;
    while (path[size]) ++size;
    const ANSI_STRING name = { .length = size, .maximum_length = size + 1, .pointer = path };
    const OBJECT_ATTRIBUTES attributes = { .name = &name };
    IO_STATUS_BLOCK io;
    HANDLE file = 0;
    if (!NT_SUCCESS(NtCreateFile(&file, GENERIC_WRITE | SYNCHRONIZE, &attributes, &io, NULL, FILE_ATTRIBUTE_NORMAL,
                                 FILE_SHARE_READ, FILE_OPEN_IF, FILE_SYNCHRONOUS_IO_NONALERT | FILE_NON_DIRECTORY_FILE)))
        return;
    FILE_NETWORK_OPEN_INFORMATION information;
    if (NT_SUCCESS(NtQueryInformationFile(file, &io, &information, sizeof information,
                                          FILE_NETWORK_OPEN_INFORMATION_CLASS)))
        (void)NtWriteFile(file, 0, NULL, NULL, &io, (void *)data, length, &information.end_of_file);
    (void)NtClose(file);
}

static int32_t note_text(char *out, unsigned size, const char *format, ...)
{
    va_list args;
    va_start(args, format);
    int32_t n = (int32_t)_vsnprintf(out, size - 1, format, args);
    va_end(args);
    if (n < 0 || n > (int32_t)size - 1) n = (int32_t)size - 1;
    return n;
}

void lsz_log_flush(void)
{
    if (!__atomic_load_n(&log_ready, __ATOMIC_ACQUIRE)) return;
    char path[LSZ_PATH_CAPACITY];
    if (!lsz_storage_path(path, "LosSantosZombi-V1.log")) return;  // aún no hay disco: se espera
    RtlEnterCriticalSection(&log_lock);
    const unsigned full = log_active;
    const uint32_t length = log_used;
    const uint32_t dropped = log_dropped;
    const bool capped = log_capped;
    log_active ^= 1u;
    log_used = 0;
    log_dropped = 0;
    RtlLeaveCriticalSection(&log_lock);
    if (length) log_append(log_buffers[full], length);
    if (dropped) {
        char note[LOG_LINE];
        const int32_t n = capped
            ? note_text(note, sizeof note, "registro: limite de %u lineas por sesion; %u lineas sin anotar\n",
                        (unsigned)LOG_SESSION_LINES, (unsigned)dropped)
            : note_text(note, sizeof note, "registro: %u lineas perdidas (el disco iba atrasado)\n", (unsigned)dropped);
        if (n > 0) log_append(note, (uint32_t)n);
    }
}
#endif

static uint32_t now, window_end, sequence;
static bool full_frame, outbreak_on;
/* Límites para que el registro no crezca sin parar: pasos por ventana y pasos en toda la sesión. */
#define STEPS_PER_WINDOW 400u
#define STEPS_PER_SESSION 20000u
static uint32_t window_steps, session_steps;
static bool cap_reported;
static uint32_t last_player, last_model;
static bool last_in_vehicle, last_on_foot, have_player;

void lsz_trace_time(uint32_t time, bool full, bool outbreak)
{
    now = time;
    full_frame = full;
    outbreak_on = outbreak;
}

void lsz_trace_window(uint32_t ms)
{
    const uint32_t end = now + ms;
    if (!lsz_trace_detail()) window_steps = 0;
    if (!window_end || (int32_t)(end - window_end) > 0) window_end = end;
}

bool lsz_trace_detail(void) { return window_end && (int32_t)(window_end - now) > 0; }

void lsz_trace_step(const char *where)
{
    if (!full_frame || !lsz_trace_detail()) return;
    if (window_steps >= STEPS_PER_WINDOW || session_steps >= STEPS_PER_SESSION) {
        if (session_steps >= STEPS_PER_SESSION && !cap_reported) {
            cap_reported = true;
            lsz_log("[%u ms #%u] registro detallado: limite de la sesion alcanzado, solo eventos desde aqui",
                            (unsigned)now, (unsigned)++sequence);
        }
        return;
    }
    ++window_steps;
    ++session_steps;
    lsz_log("[%u ms #%u] paso: %s", (unsigned)now, (unsigned)++sequence, where);
}

void lsz_trace_event(const char *format, ...)
{
    char text[220];
    va_list args;
    va_start(args, format);
    int32_t n = (int32_t)LSZ_VSNPRINTF(text, sizeof text - 1, format, args);
    va_end(args);
    if (n < 0 || n > (int32_t)sizeof text - 1) n = (int32_t)sizeof text - 1;
    text[n] = 0;
    lsz_log("[%u ms #%u] %s", (unsigned)now, (unsigned)++sequence, text);
}

void lsz_trace_player(uint32_t player, uint32_t model, bool in_vehicle, bool on_foot)
{
    if (have_player && player == last_player && model == last_model && in_vehicle == last_in_vehicle &&
        on_foot == last_on_foot) return;
    lsz_trace_event("jugador %08X modelo %08X: %s%s", (unsigned)player, (unsigned)model,
                    in_vehicle ? "en vehiculo" : "fuera del vehiculo", on_foot ? ", a pie" : "");
    if (have_player) lsz_trace_window(4000);
    last_player = player; last_model = model; last_in_vehicle = in_vehicle; last_on_foot = on_foot;
    have_player = true;
}
