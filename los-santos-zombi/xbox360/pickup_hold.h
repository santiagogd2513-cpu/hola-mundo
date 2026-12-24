#ifndef LSZ_PICKUP_HOLD_H
#define LSZ_PICKUP_HOLD_H

#include <stdbool.h>
#include <stdint.h>

typedef struct {
    uint32_t entity, started;
    unsigned panel;
    bool armed, consumed, finished;
} LszPickupHold;

static inline void lsz_pickup_hold_reset(LszPickupHold *hold)
{
    hold->armed = hold->consumed = hold->finished = false;
    hold->entity = 0;
}

static inline bool lsz_pickup_hold(LszPickupHold *hold, uint32_t time, bool down, bool pressed,
                                   uint32_t entity, unsigned panel)
{
    if (!down) {
        lsz_pickup_hold_reset(hold);
        hold->armed = true;
        return false;
    }
    if (pressed && hold->armed && entity) {
        hold->started = time;
        hold->entity = entity;
        hold->panel = panel;
        hold->consumed = true;
    }
    if (hold->entity != entity || hold->panel != panel) hold->finished = true;
    return hold->consumed && !hold->finished && time - hold->started >= 500u;
}

#endif
