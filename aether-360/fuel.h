/*
 * Aether 360 V1.7: gasolina. El sistema (fase 1: gasto y motor sin combustible; fase 2: gasolineras con animación,
 * manguera y cobro) está en shared/fuel_core.h y lo comparte Los Santos Zombi. Aquí solo queda la página del menú.
 */

static void help_box(const char *text);

#define FUEL_PAID 1          // se cobra del dinero de Michael, Franklin o Trevor
#define FUEL_START_ON 0      // V2.4: la gasolina y todas sus opciones vienen apagadas (se encienden en el menú)
#define FUEL_FOUND_MIN 20    // los vehículos que encuentras: del 20 % al 80 %
#define FUEL_FOUND_SPAN 61

static void fuel_position(uint32_t entity, uint32_t out[3])
{
    uint32_t pos[4] = {0};
    vector_at(COORDS, entity, 0, pos);
    out[0] = pos[0];
    out[1] = pos[1];
    out[2] = pos[2];
}

#include "../shared/fuel_core.h"

static const char *const fuel_mode_names[] = {"Normal", "Realista", "Bajo"};
static const char *const fuel_rows[] = {"Sistema de gasolina", "Indicador", "Gasto", "Llenar el tanque",
                                        "Gasolina infinita", "Gasolineras en el mapa"};
enum { FUEL_ROWS = sizeof fuel_rows / sizeof *fuel_rows };

static void fuel_fill_current(void)
{
    uint32_t ped = CALL0(PLAYER_PED_ID);
    uint32_t car = ped ? CALL(CURRENT_CAR, ped, 0) : 0;
    if (!car) { help_box("Súbete a un vehículo para llenarle el tanque."); return; }
    unsigned factor;
    if (fuel_kind(car, &factor) == FUEL_NONE) { help_box("Este vehículo no usa combustible."); return; }
    fuel_set_percent(car, 100);
    fuel.warned = fuel.empty_told = false;
    CALL(ENGINE_ON, car, 1, 1);
    help_box("Tanque lleno.");
}
