/*
 * Camello 360 V1.10: rellenar el radiador en la gasolinera (solo Camello; con Los Santos Zombi cargado no hace nada).
 *
 * A pie, junto a un surtidor y a tu carro (donde sale «Cargar gasolina»), cruceta izquierda: rellenar el radiador.
 *  - Radiador amarillo o verde (250 o más): queda al 75 % y deja de recalentar.
 *  - Radiador rojo (roto, menos de 250): sube al 45 % (ya no recalienta), pero el agua se sale en unos 3 minutos y
 *    vuelve a quedar como estaba: sirve para llegar al mecánico, no para quedarse así.
 * Si estás frente al capó (donde sale «taller» del mecánico), la cruceta izquierda sigue siendo del taller.
 *  - Radiador en 0: deshecho o sin radiador; ahí solo el mecánico.
 * Cuesta $30 si la gasolina se cobra (como el bidón).
 */
#ifndef RAD_PROMPT_TEXT
#define RAD_PROMPT_TEXT "Cruceta izquierda: rellenar el radiador"
#endif

enum { RAD_PRICE = 30, RAD_OK = 750, RAD_BROKEN_TOP = 450, RAD_LEAK_MS = 180000 };

static struct {
    uint32_t leak_car, leak_until, next_help;
    uint16_t leak_back;
    char line[64];
} rad;

static void rad_reset(void)
{
    for (unsigned i = 0; i < sizeof rad; ++i) ((unsigned char *)&rad)[i] = 0;
}

/* La vida del radiador de ese carro, o -1 si no se lleva su daño. */
static int rad_health(uint32_t car, DamageCar **out)
{
    if (!damage.enabled || !car) return -1;
    DamageCar *s = damage_slot(car, false);
    if (!s || s->health[DP_RADIATOR] == DAMAGE_MISSING) return -1;
    if (out) *out = s;
    return s->health[DP_RADIATOR];
}

/* La línea que se agrega al aviso del surtidor. */
static const char *rad_prompt_line(uint32_t car, uint32_t ped)
{
    const int h = rad_health(car, 0);
    if (h < 0 || h >= RAD_OK || mech.near_car) return 0;
    unsigned n = 0;
    job_append(rad.line, &n, sizeof rad.line, RAD_PROMPT_TEXT);
    if (fuel.paid && fuel_cash_stat(ped)) {
        job_append(rad.line, &n, sizeof rad.line, " ($");
        job_append_number(rad.line, &n, sizeof rad.line, RAD_PRICE);
        job_append(rad.line, &n, sizeof rad.line, ")");
    }
    return rad.line;
}

static void rad_refill(uint32_t time, uint32_t ped, uint32_t car)
{
    DamageCar *s = 0;
    const int h = rad_health(car, &s);
    if (h < 0) return;
    if (h >= RAD_OK) { job_help("Al radiador no le falta agua."); return; }
    if (h == 0) { job_help("El radiador está deshecho (o el carro no tiene). Eso solo lo arregla el mecánico."); return; }
    const uint32_t stat = fuel.paid ? fuel_cash_stat(ped) : 0;
    const int32_t cash = fuel_read_cash(stat);
    if (stat && cash >= 0 && cash < RAD_PRICE) { job_help("No te alcanza el dinero para el refrigerante."); return; }
    if (stat && cash >= 0) CALL(CN_STAT_SET, stat, (uint32_t)(cash - RAD_PRICE), 1);
    if (h >= DAMAGE_YELLOW) {
        s->health[DP_RADIATOR] = RAD_OK;
        if (rad.leak_car == car) rad.leak_car = 0;
        job_help("Radiador rellenado: ya no se recalienta.");
    } else {
        // Roto: se rellena, pero el agua se sale.
        if (rad.leak_car != car) rad.leak_back = (uint16_t)h;
        s->health[DP_RADIATOR] = RAD_BROKEN_TOP;
        rad.leak_car = car;
        rad.leak_until = time + RAD_LEAK_MS;
        job_help("El radiador está roto: el agua aguanta unos 3 minutos. Llévalo al mecánico.");
    }
    rad.next_help = time + 3000u;
}

static void rad_tick(uint32_t time, uint32_t ped, uint32_t car, uint16_t pressed, bool active)
{
#ifndef RAD_OWN_PROMPT
    fuel_prompt_extra = rad_prompt_line;
#endif

    // El radiador roto que se rellenó: se acabó el agua.
    if (rad.leak_car && (int32_t)(time - rad.leak_until) >= 0) {
        DamageCar *s = 0;
        const int h = rad_health(rad.leak_car, &s);
        // Si mientras tanto le pusieron uno nuevo (más de 450), no se toca.
        if (h > 0 && h <= RAD_BROKEN_TOP && rad.leak_back < (uint16_t)h) {
            s->health[DP_RADIATOR] = rad.leak_back;
            if (car == rad.leak_car) job_help("Se acabó el agua del radiador: está roto. Llévalo al mecánico.");
        }
        rad.leak_car = 0;
    }

    if (!active || !ped || car || fuel.stage != FUEL_IDLE || !fuel.near_car || !fuel.near_pump) return;
    // Parado frente al capó sale «Cruceta izquierda: taller» del mecánico: ahí gana el taller, como siempre.
    if (mech.near_car || mech.menu || mech.active) return;
    if ((pressed & INPUT_GAMEPAD_DPAD_LEFT) && (int32_t)(time - rad.next_help) >= 0) rad_refill(time, ped, fuel.near_car);
}
