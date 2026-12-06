/*
 * Aether 360 V1.6: gasolina (fase 1). Cada vehículo guarda su propio nivel; gasta según la clase y la velocidad;
 * el motor «tose» al final y se apaga sin combustible. Indicador abajo a la derecha y página «Gasolina».
 * Sin coma flotante: el nivel va en enteros (0 a 10 000 000) y las barras usan tablas de constantes.
 */

static void box(float x, float y, float w, float h, unsigned r, unsigned g, unsigned b, unsigned a);
static void caption_color(float x, float y, float size, const char *text, unsigned r, unsigned g, unsigned b);
static void number(char text[14], unsigned n, unsigned width, const char *suffix);
static void help_box(const char *text);

enum { FUEL_FULL = 10000000, FUEL_SLOTS = 48, FUEL_LOW = 1500000, FUEL_COUGH = 250000 };
enum FuelKind { FUEL_NONE, FUEL_PETROL, FUEL_DIESEL, FUEL_JET, FUEL_MARINE };
enum FuelMode { FUEL_NORMAL, FUEL_REALISTIC, FUEL_LOW_USE };

static struct {
    bool enabled, hud, infinite, warned, empty_told, coughing, configured;
    enum FuelMode mode;
    uint32_t car[FUEL_SLOTS], level[FUEL_SLOTS];
    unsigned cursor;
    uint32_t last_tick, current_car, seed;
} fuel;

static const char *const fuel_mode_names[] = {"Normal", "Realista", "Bajo"};
static const char *const fuel_rows[] = {"Sistema de gasolina", "Indicador", "Gasto", "Llenar el tanque", "Gasolina infinita"};
enum { FUEL_ROWS = sizeof fuel_rows / sizeof *fuel_rows };

static void fuel_reset(void)
{
    // Bucle a mano: con una estructura tan grande, __builtin_memset llama a memset, que el plugin no tiene.
    for (unsigned i = 0; i < sizeof fuel; ++i) ((unsigned char *)&fuel)[i] = 0;
    fuel.enabled = fuel.hud = fuel.configured = true;
    fuel.seed = UINT32_C(0x6d2b79f5);
}

static unsigned fuel_random(unsigned bound)
{
    uint32_t v = fuel.seed;
    v ^= v << 13; v ^= v >> 17; v ^= v << 5;
    fuel.seed = v;
    return v % bound;
}

/* Clase del juego → combustible y gasto (en %, 100 = auto normal). */
static enum FuelKind fuel_kind(uint32_t car, unsigned *factor)
{
    unsigned vclass = CALL(VEHICLE_CLASS, car);
    *factor = 100;
    switch (vclass) {
    case 13: case 21: return FUEL_NONE;                              // bicicletas, trenes
    case 8: *factor = 70; return FUEL_PETROL;                         // motos
    case 6: *factor = 150; return FUEL_PETROL;                        // deportivos
    case 7: *factor = 170; return FUEL_PETROL;                        // súper
    case 4: case 5: *factor = 130; return FUEL_PETROL;                // muscle, clásicos
    case 2: case 9: case 11: case 12: *factor = 115; return FUEL_PETROL;  // SUV, todoterreno, utilitarios, furgonetas
    case 10: case 17: case 19: case 20: *factor = 130; return FUEL_DIESEL; // industriales, servicio, militares, comerciales
    case 14: *factor = 120; return FUEL_MARINE;                       // barcos
    case 15: *factor = 220; return FUEL_JET;                          // helicópteros
    case 16: *factor = 200; return FUEL_JET;                          // aviones
    case 18: *factor = 120; return FUEL_PETROL;                       // emergencia
    default: return FUEL_PETROL;
    }
}

static uint32_t *fuel_slot(uint32_t car, bool create)
{
    for (unsigned i = 0; i < FUEL_SLOTS; ++i)
        if (fuel.car[i] == car) return &fuel.level[i];
    if (!create) return NULL;
    unsigned slot = FUEL_SLOTS;
    for (unsigned i = 0; i < FUEL_SLOTS && slot == FUEL_SLOTS; ++i)
        if (!fuel.car[i] || !CALL(ENTITY_EXISTS, fuel.car[i])) slot = i;
    if (slot == FUEL_SLOTS) slot = fuel.cursor++ % FUEL_SLOTS;
    fuel.car[slot] = car;
    fuel.level[slot] = (20 + fuel_random(61)) * (FUEL_FULL / 100);  // los que encuentras: del 20 % al 80 %
    return &fuel.level[slot];
}

/* Los vehículos que genera el menú salen con el tanque lleno. */
static void fuel_new_vehicle(uint32_t car)
{
    uint32_t *level = fuel_slot(car, true);
    if (level) *level = FUEL_FULL;
}

static void fuel_fill_current(void)
{
    uint32_t ped = CALL0(PLAYER_PED_ID);
    uint32_t car = ped ? CALL(CURRENT_CAR, ped, 0) : 0;
    if (!car) { help_box("Súbete a un vehículo para llenarle el tanque."); return; }
    unsigned factor;
    if (fuel_kind(car, &factor) == FUEL_NONE) { help_box("Este vehículo no usa combustible."); return; }
    *fuel_slot(car, true) = FUEL_FULL;
    fuel.warned = fuel.empty_told = false;
    CALL(ENGINE_ON, car, 1, 1);
    help_box("Tanque lleno.");
}

static void fuel_tick(uint32_t time)
{
    if (!fuel.configured) fuel_reset();
    if (!fuel.enabled) { fuel.current_car = 0; return; }
    uint32_t ped = CALL0(PLAYER_PED_ID);
    uint32_t car = ped ? CALL(CURRENT_CAR, ped, 0) : 0;
    if (car != fuel.current_car) {
        fuel.current_car = car;
        fuel.last_tick = time;
        fuel.warned = fuel.empty_told = false;
        fuel.coughing = false;
    }
    if (!car) return;
    unsigned factor;
    if (fuel_kind(car, &factor) == FUEL_NONE) return;
    uint32_t *level = fuel_slot(car, true);
    if (fuel.infinite) *level = FUEL_FULL;
    unsigned ticks = (time - fuel.last_tick) / 100u;
    if (ticks) {
        fuel.last_tick += ticks * 100u;
        if (ticks > 20) ticks = 20;  // pausas o cargas: no se descuenta de golpe
        if (*level && CALL(ENGINE_RUNNING, car)) {
            int speed = bits_int(CALL(ENTITY_SPEED, car));
            if (speed < 0) speed = -speed;
            if (speed > 150) speed = 150;
            static const unsigned mode_percent[] = {100, 160, 50};
            // ~15 minutos de tanque a 20 m/s (unos 70 km/h) en un auto normal y gasto normal.
            uint32_t use = (100u + 50u * (unsigned)speed) * factor / 100u * mode_percent[fuel.mode] / 100u;
            use *= ticks;
            *level = use >= *level ? 0 : *level - use;
        }
    }
    if (*level && *level < FUEL_LOW && !fuel.warned) {
        fuel.warned = true;
        help_box("Te queda poca gasolina.");
    }
    if (!*level) {
        CALL(ENGINE_ON, car, 0, 1);
        if (!fuel.empty_told) {
            fuel.empty_told = true;
            help_box("Sin combustible. Gasolina → Llenar el tanque (las gasolineras llegan pronto).");
        }
    } else if (*level < FUEL_COUGH) {
        // El motor tose: se apaga un instante cada segundo y medio.
        bool off = (time % 1500u) < 300u;
        if (off != fuel.coughing) {
            fuel.coughing = off;
            CALL(ENGINE_ON, car, off ? 0 : 1, 1);
        }
    }
}

static const float fuel_bar_width[] = {0.0000f, 0.0050f, 0.0100f, 0.0150f, 0.0200f, 0.0250f, 0.0300f, 0.0350f, 0.0400f, 0.0450f, 0.0500f, 0.0550f, 0.0600f, 0.0650f, 0.0700f, 0.0750f, 0.0800f, 0.0850f, 0.0900f, 0.0950f, 0.1000f};
static const float fuel_bar_center[] = {0.8400f, 0.8425f, 0.8450f, 0.8475f, 0.8500f, 0.8525f, 0.8550f, 0.8575f, 0.8600f, 0.8625f, 0.8650f, 0.8675f, 0.8700f, 0.8725f, 0.8750f, 0.8775f, 0.8800f, 0.8825f, 0.8850f, 0.8875f, 0.8900f};

static void fuel_hud(void)
{
    if (!fuel.enabled || !fuel.hud || !fuel.current_car) return;
    unsigned factor;
    enum FuelKind kind = fuel_kind(fuel.current_car, &factor);
    if (kind == FUEL_NONE) return;
    uint32_t *level = fuel_slot(fuel.current_car, false);
    if (!level) return;
    unsigned percent = *level / (FUEL_FULL / 100);
    if (*level && !percent) percent = 1;
    static const char *const names[] = {"", "Gasolina ", "Diésel ", "Jet A1 ", "Marina "};
    char digits[14], text[32];
    number(digits, percent, 1, " %");
    unsigned n = 0;
    for (const char *c = names[kind]; *c; ++c) text[n++] = *c;
    for (const char *c = digits; *c && n < 31; ++c) text[n++] = *c;
    text[n] = 0;
    unsigned r = 114, g = 219, b = 255;
    if (percent < 15) { r = 255; g = 70; b = 70; }
    else if (percent < 25) { r = 255; g = 205; b = 80; }
    caption_color(.84f, .905f, .34f, text, r, g, b);
    box(.89f, .955f, .1f, .012f, 0, 0, 0, 200);
    unsigned step = (percent + 2) / 5;
    if (step > 20) step = 20;
    if (step) box(fuel_bar_center[step], .955f, fuel_bar_width[step], .012f, r, g, b, 255);
}
