#include "trace.h"

#include <stdarg.h>
#include "xsdk/plugin.h"
#ifdef __linux__
#include <stdio.h>
#define LSZ_VSNPRINTF(buf, n, f, a) vsnprintf(buf, n, f, a)
#else
#include "xsdk/kernel.h"
#define LSZ_VSNPRINTF(buf, n, f, a) _vsnprintf(buf, n, f, a)
#endif

static uint32_t now, window_end, sequence;
static bool full_frame, outbreak_on;
/* Límites para que el registro no crezca sin parar: pasos por ventana y pasos en toda la sesión. */
#define STEPS_PER_WINDOW 400u
#define STEPS_PER_SESSION 20000u
static uint32_t window_steps, session_steps;
static bool cap_reported;
static uint16_t last_buttons;
static bool stick_moving, have_input;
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
            xsdk_plugin_log("[%u ms #%u] registro detallado: limite de la sesion alcanzado, solo eventos desde aqui",
                            (unsigned)now, (unsigned)++sequence);
        }
        return;
    }
    ++window_steps;
    ++session_steps;
    xsdk_plugin_log("[%u ms #%u] paso: %s", (unsigned)now, (unsigned)++sequence, where);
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
    xsdk_plugin_log("[%u ms #%u] %s", (unsigned)now, (unsigned)++sequence, text);
}

static const char *const button_names[16] = {
    "Arriba", "Abajo", "Izquierda", "Derecha", "Start", "Back", "L3", "R3",
    "LB", "RB", "?", "?", "A", "B", "X", "Y",
};

void lsz_trace_input(uint16_t buttons, int16_t lx, int16_t ly, bool controller)
{
    if (!controller) {
        if (have_input) lsz_trace_event("mando: sin lectura");
        have_input = false;
        return;
    }
    const uint16_t changed = have_input ? (uint16_t)(buttons ^ last_buttons) : 0;
    for (unsigned b = 0; b < 16; ++b) {
        if (!(changed & (1u << b))) continue;
        lsz_trace_event("mando: %s %s", button_names[b], (buttons & (1u << b)) ? "pulsado" : "soltado");
        if (outbreak_on) lsz_trace_window(4000);
    }
    const bool moving = lx > 8000 || lx < -8000 || ly > 8000 || ly < -8000;
    // La palanca solo se anota con el brote empezado (conduciendo se mueve todo el rato).
    if (moving != stick_moving && outbreak_on) {
        lsz_trace_event("mando: palanca %s (x=%d y=%d)", moving ? "en movimiento" : "en reposo", lx, ly);
        lsz_trace_window(4000);
    }
    stick_moving = moving;
    last_buttons = buttons;
    have_input = true;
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
