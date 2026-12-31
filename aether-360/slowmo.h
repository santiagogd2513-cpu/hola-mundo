/*
 * Aether 360 V2.10: cámara lenta.
 *
 * El juego entero va más despacio (SET_TIME_SCALE), a 80, 60, 40, 20 o 10 %. Con el menú o el mapa satelital
 * abiertos vuelve a la velocidad normal, para que se manejen como siempre, y al cerrarlos sigue lenta.
 * Sin coma flotante: las velocidades van como los bits del float, escritos a mano.
 */

static const struct { unsigned percent; uint32_t scale; } slow_levels[] = {
    {80, 0x3F4CCCCDu}, {60, 0x3F19999Au}, {40, 0x3ECCCCCDu}, {20, 0x3E4CCCCDu}, {10, 0x3DCCCCCDu},
};
enum { SLOW_LEVELS = sizeof slow_levels / sizeof *slow_levels, SLOW_DEFAULT = 2 };
#define NORMAL_SPEED UINT32_C(0x3F800000)

static struct {
    bool on, applied;
    uint8_t level;
} slowmo;

static void slowmo_reset(void)
{
    slowmo.on = slowmo.applied = false;
    slowmo.level = SLOW_DEFAULT;  // 40 %
}

static void slowmo_adjust(int step)
{
    slowmo.level = (uint8_t)((slowmo.level + SLOW_LEVELS + step) % SLOW_LEVELS);
}

static void slowmo_tick(void)
{
    if (slowmo.on && !menu.open && sat.stage == SAT_OFF) {
        CALL(TIME_SCALE, slow_levels[slowmo.level].scale);
        slowmo.applied = true;
    } else if (slowmo.applied) {
        CALL(TIME_SCALE, NORMAL_SPEED);
        slowmo.applied = false;
    }
}
