/*
 * Los Santos Zombi V2.57: daño por piezas (fases 1 y 2), con el núcleo compartido shared/damage_core.h.
 * El tanque dañado gotea de la gasolina de fuel.c. Las piezas que cargas (puerta, capó, baúl, rueda o rin) sirven de
 * repuesto: refuges.c llama a lsz_damage_repair() cuando tienes una en las manos junto a un auto.
 */
#include <stddef.h>
#include "xsdk/plugin.h"
#include "phase_one.h"
#include "trace.h"

#define DAMAGE_LOG(...) lsz_trace_event(__VA_ARGS__)
#define DAMAGE_LEAK(car, amount) lsz_fuel_leak(car, amount)
#define DVEC(entry, ...) ({ const LszVector damage_v_ = VECTOR(entry, __VA_ARGS__); \
    (DamageVec){damage_v_.x, damage_v_.y, damage_v_.z}; })

#include "../../shared/damage_core.h"

#define MECH_NOISE(time) lsz_phase_noise(time)
#define MECH_ZOMBIE_NEAR(ped) lsz_phase_zombie_near(ped)
#define MECH_AT_REFUGE(ped) lsz_refuge_home_near(ped)
#define MECH_TANK_EMPTY(car) lsz_fuel_set(car, 0)
#include "../../shared/mechanic_core.h"

bool lsz_damage_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
    return damage_signatures(exact_code) && mech_signatures(exact_code);
}

void lsz_damage_reset(void)
{
    damage_reset();
    mech_reset();
}

void lsz_damage_pause(void)
{
    if (!damage.configured) return;
    damage_release();
    mech_pause();
}

bool lsz_damage_busy(void) { return mech.configured && mech_busy(); }

void lsz_damage_update(uint32_t time, uint32_t player)
{
    INPUT_STATE input;
    const bool controller = XamInputGetState(0, 0, &input) == 0;
    // Junto a un surtidor, X es de la gasolina.
    const bool free_pad = controller && !lsz_fuel_prompting();
    damage_frame(time, player, free_pad ? input.gamepad.buttons : 0);
    MechPad pad = {0, 0, 0, 0, 0, 0, 0};
    if (free_pad) {
        pad = (MechPad){input.gamepad.buttons, input.gamepad.left_trigger, input.gamepad.right_trigger,
                        input.gamepad.thumb_lx, input.gamepad.thumb_ly, input.gamepad.thumb_rx, input.gamepad.thumb_ry};
    }
    mech_frame(time, player, &pad, lsz_refuge_carrying());
}

int lsz_damage_repair(uint32_t time, uint32_t player, uint32_t car, unsigned kind, bool x_down, int *wheel)
{
    if (!damage.configured) damage_reset();
    const LszVector at = VECTOR(LSZ_GET_COORDS, player, 1);
    int part = -1;
    const int result = mech_spare_tick(time, player, car, (DamageVec){at.x, at.y, at.z}, kind, x_down, &part);
    *wheel = result == 2 && part >= DP_WHEEL_LF && part <= DP_WHEEL_RR ? damage_game_index[part] : -1;
    return result;
}

void lsz_damage_hit(uint32_t car, unsigned part, unsigned amount)
{
    if (!damage.configured) damage_reset();
    damage_hit(car, (int)part, amount);
}
