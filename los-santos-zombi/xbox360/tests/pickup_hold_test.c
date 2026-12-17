#include "../pickup_hold.h"

#include <assert.h>
#include <stdio.h>

int main(void)
{
    LszPickupHold hold = {0};
    assert(!lsz_pickup_hold(&hold, 100, true, true, 44, 1));
    assert(!hold.consumed);
    assert(!lsz_pickup_hold(&hold, 150, false, false, 44, 1));
    assert(!lsz_pickup_hold(&hold, 200, true, true, 44, 1));
    assert(hold.consumed);
    assert(!lsz_pickup_hold(&hold, 699, true, false, 44, 1));
    assert(lsz_pickup_hold(&hold, 700, true, false, 44, 1));
    hold.finished = true;
    assert(!lsz_pickup_hold(&hold, 900, true, false, 44, 1));
    assert(hold.consumed);

    assert(!lsz_pickup_hold(&hold, 1000, false, false, 44, 1));
    assert(!lsz_pickup_hold(&hold, 1100, true, true, 44, 1));
    assert(!lsz_pickup_hold(&hold, 1300, true, false, 44, 2));
    assert(!lsz_pickup_hold(&hold, 1700, true, false, 44, 1));
    assert(hold.consumed);

    lsz_pickup_hold_reset(&hold);
    assert(!lsz_pickup_hold(&hold, 1900, true, false, 44, 1));
    assert(!hold.consumed);
    assert(!lsz_pickup_hold(&hold, 2100, false, false, 0, 0));
    assert(!lsz_pickup_hold(&hold, 2200, true, true, 0, 0));
    assert(!lsz_pickup_hold(&hold, 2900, true, false, 44, 1));
    assert(!hold.consumed);
    puts("Recogida: pulsación reservada, medio segundo, cambio de objetivo y una acción por pulsación: OK");
}
