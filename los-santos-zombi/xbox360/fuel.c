/*
 * Los Santos Zombi V2.40: gasolina (fases 1 y 2), con el mismo sistema que Aether 360 (shared/fuel_core.h).
 * En el apocalipsis no cobra nadie: los surtidores son gratis. Los autos que encuentras traen poco (5 a 45 %);
 * el del viaje llega con el 70 %. Solo funciona después de llegar a Sandy Shores.
 */
#include <stddef.h>
#include "xsdk/plugin.h"
#include "phase_one.h"
#include "trace.h"

#define FUEL_PAID 0
#define FUEL_FOUND_MIN 5
#define FUEL_FOUND_SPAN 41
#define FUEL_LOG(...) lsz_trace_event(__VA_ARGS__)

static void fuel_position(uint32_t entity, uint32_t out[3])
{
    const LszVector at = VECTOR(LSZ_GET_COORDS, entity, 1);
    out[0] = at.x;
    out[1] = at.y;
    out[2] = at.z;
}

#include "../../shared/fuel_core.h"

bool lsz_fuel_signatures(bool (*exact_code)(uint32_t, uint32_t)) { return fuel_signatures(exact_code); }

void lsz_fuel_reset(void) { fuel_reset(); }

void lsz_fuel_pause(void)
{
    fuel_finish(0);
    fuel.prompting = false;
}

void lsz_fuel_set(uint32_t car, unsigned percent) { fuel_set_percent(car, percent); }

void lsz_fuel_leak(uint32_t car, unsigned ten_thousandths) { fuel_leak(car, ten_thousandths); }

bool lsz_fuel_prompting(void) { return fuel.prompting; }

void lsz_fuel_update(uint32_t time, uint32_t player)
{
    INPUT_STATE input;
    const bool controller = XamInputGetState(0, 0, &input) == 0;
    fuel_frame(time, player, controller ? input.gamepad.buttons : 0, controller);
}
