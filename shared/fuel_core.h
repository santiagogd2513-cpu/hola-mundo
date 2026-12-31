/*
 * Gasolina compartida por Aether 360 (V1.7) y Los Santos Zombi (V2.40).
 *
 * Fase 1: cada vehículo guarda su nivel, gasta según la clase y la velocidad, el motor tose al final y se apaga
 *         sin combustible. Indicador abajo a la derecha.
 * Fase 2: gasolineras. A pie junto a un surtidor, con tu último vehículo cerca, la cruceta derecha empieza a
 *         cargar: el personaje se gira al auto, sostiene la manguera (prop_cs_fuel_nozle) con la animación del
 *         jardinero llenando el bidón, y el tanque sube un 1 % cada 150 ms. Se para al llenarse, al pulsar otra vez
 *         la cruceta derecha, al alejarte o si se acaba el dinero. Precio: gasolina $1 y diésel $2 por cada 1 %,
 *         del dinero del personaje (Michael, Franklin o Trevor). Iconos de las 27 gasolineras en el mapa.
 *
 * Sin coma flotante (el plugin no la puede usar): el nivel va en enteros (0 a 10 000 000), las posiciones en
 * dieciseisavos de metro y los decimales se pasan a los natives como bits de float.
 *
 * Antes de incluir este archivo hay que tener:
 *   CALL(entrada, ...)                                  llamada a un native que devuelve uint32_t
 *   static void fuel_position(uint32_t entity, uint32_t out[3]);   coordenadas (bits de float)
 *   FUEL_PAID (1 cobra, 0 gratis), FUEL_FOUND_MIN y FUEL_FOUND_SPAN (nivel de los vehículos encontrados, en %)
 * Opcional: FUEL_LOG(formato, ...) para el registro.
 */
#ifndef SHARED_FUEL_CORE_H
#define SHARED_FUEL_CORE_H

#include <stdbool.h>
#include <stdint.h>

#ifndef FUEL_LOG
#define FUEL_LOG(...) ((void)0)
#endif
#define FUEL_FN static __attribute__((unused))
#ifndef FUEL_CONTEXT_CONTROL  // INPUT_CONTEXT: el número cambia según la versión del juego
#define FUEL_CONTEXT_CONTROL 51
#endif
#ifndef FUEL_BLIP_SPRITE      // icono de las gasolineras en el mapa
#define FUEL_BLIP_SPRITE 361
#endif
#ifndef FUEL_BLIP_NAME        // opcional: ponerle nombre al punto
#define FUEL_BLIP_NAME(blip) ((void)0)
#endif
#ifndef FUEL_PTR
#define FUEL_PTR(pointer) ((uint32_t)(uintptr_t)(pointer))  // en la consola los punteros son de 32 bits
#endif
/* Scripts de la TU2 (los plugins no definen nada de esto y quedan igual):
 *   FUEL_MORE_PUMPS   otros modelos de surtidor, cada uno con su coma
 *   FUEL_HOSE         se agarra la manguera y se lleva en la mano hasta el carro: fuel_hose_tick(time, press) manda mientras se lleva
 *                     (falso: este cuadro no carga) y fuel_hose_end() la recoge */
#ifndef FUEL_MORE_PUMPS
#define FUEL_MORE_PUMPS
#endif
#ifndef FUEL_CAR_M            // el carro, a menos de esto de quien está en el surtidor (metros)
#define FUEL_CAR_M 8
#endif

/* Natives de GTA V TU0 (dirección y firma FNV-1a de sus primeros 32 bytes). */
#define FUEL_NATIVES(X) \
    X(FN_VEHICLE_IN, 0x82dd1898, 0x3ca9b3c1) \
    X(FN_ON_FOOT, 0x82dd1b08, 0x5e1604a7) \
    X(FN_DEAD, 0x82dfea90, 0x3ca9b3c1) \
    X(FN_EXISTS, 0x82d5c598, 0x4bc43005) \
    X(FN_MODEL, 0x82d8a300, 0x2ada5d55) \
    X(FN_CLASS, 0x82df8878, 0x0b3ab005) \
    X(FN_ENGINE_ON, 0x82df5820, 0x1c9f88fa) \
    X(FN_ENGINE_RUNNING, 0x82df7ee0, 0x094c230d) \
    X(FN_SPEED, 0x82d777f8, 0x1a9537c6) \
    X(FN_CLOSEST_OBJECT, 0x82dc04e0, 0xc7628498) \
    X(FN_CREATE_OBJECT, 0x82e03b30, 0x4d72530b) \
    X(FN_ATTACH, 0x82d78030, 0x8f2073ef) \
    X(FN_COLLISION, 0x82d78350, 0x1c9f88fa) \
    X(FN_DELETE_OBJECT, 0x82dc03f8, 0xf12cb515) \
    X(FN_PED_BONE, 0x82dd5e80, 0x5ccb70f2) \
    X(FN_REQUEST_MODEL, 0x82db5e68, 0x37359a91) \
    X(FN_MODEL_LOADED, 0x82db5e98, 0x085d8297) \
    X(FN_RELEASE_MODEL, 0x82db5ee8, 0x457c1530) \
    X(FN_REQUEST_DICT, 0x82db6118, 0x0eb91ee4) \
    X(FN_DICT_LOADED, 0x82db6128, 0xfa8ffa22) \
    X(FN_RELEASE_DICT, 0x82db6168, 0x3309cc46) \
    X(FN_PLAY_ANIM, 0x82de62b0, 0x98070f66) \
    X(FN_STOP_ANIM, 0x82e01698, 0xfc904d8a) \
    X(FN_FACE, 0x82de64d8, 0xdcb7d39f) \
    X(FN_STAT_GET, 0x82ddc6e0, 0x915915c0) \
    X(FN_STAT_SET, 0x82ddc3a8, 0xf663ad25) \
    X(FN_ADD_BLIP, 0x82d61ce8, 0x232d5336) \
    X(FN_BLIP_SPRITE, 0x82d61e10, 0x6f49a8de) \
    X(FN_BLIP_SHORT, 0x82d62458, 0xb47e0708) \
    X(FN_REMOVE_BLIP, 0x82d62508, 0x67246451) \
    X(FN_BLIP_EXISTS, 0x82d626e8, 0x3877592f) \
    X(FN_DISABLE_CONTROL, 0x82dad120, 0x9c06c745) \
    X(FN_RECT, 0x82d7bcb8, 0xba7f525c) \
    X(FN_TEXT_BEGIN, 0x82d60c00, 0xfc5336a9) \
    X(FN_TEXT_END, 0x82d60c10, 0xc71d1316) \
    X(FN_TEXT_SCALE, 0x82d615e8, 0x690be2ac) \
    X(FN_TEXT_COLOUR, 0x82d7d078, 0xac565502) \
    X(FN_TEXT_FONT, 0x82d616b8, 0xc6d99d9a) \
    X(FN_TEXT_ADD, 0x82d60e40, 0x09c69394) \
    X(FN_HELP_BEGIN, 0x82d60cd0, 0x4046b858) \
    X(FN_HELP_END, 0x82d60ce0, 0x3538d4a1)

#define FUEL_ADDRESS(name, address, hash) static const uint32_t name = address;
FUEL_NATIVES(FUEL_ADDRESS)
#undef FUEL_ADDRESS

FUEL_FN bool fuel_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
#define FUEL_CHECK(name, address, hash) if (!exact_code(name, hash)) return false;
    FUEL_NATIVES(FUEL_CHECK)
#undef FUEL_CHECK
    return true;
}

enum {
    FUEL_FULL = 10000000, FUEL_PERCENT = FUEL_FULL / 100, FUEL_SLOTS = 48, FUEL_LOW = 1500000,
    FUEL_COUGH = 250000, FUEL_STATIONS = 27, FUEL_STEP_MS = 150, FUEL_PROMPT_MS = 120,
};
enum FuelKind { FUEL_NONE, FUEL_PETROL, FUEL_DIESEL, FUEL_JET, FUEL_MARINE };
enum FuelMode { FUEL_NORMAL, FUEL_REALISTIC, FUEL_LOW_USE };
enum FuelStage { FUEL_IDLE, FUEL_LOADING, FUEL_FILLING };

static struct {
    bool enabled, hud, infinite, warned, empty_told, coughing, configured, paid, blips, blips_shown, prompting;
    enum FuelMode mode;
    uint32_t car[FUEL_SLOTS], level[FUEL_SLOTS];
    unsigned cursor;
    uint32_t last_tick, current_car, seed, now;
    uint32_t blip[FUEL_STATIONS], next_blip_check;
    /* fase 2: surtidor */
    enum FuelStage stage;
    uint16_t buttons;
    uint32_t near_car, near_pump, next_search, next_prompt;
    uint32_t pump_car, ped, nozzle, began, next_step, cash_stat;
    int32_t cash, start[2];
    unsigned price, spent, filled;
} fuel;

/* Modelos de surtidor del juego (joaat) y la manguera. */
static const uint32_t fuel_pump_models[] = {
    0x4FD621BC, 0x64FF4C0E, 0x7339E883, 0x885C12C7,  // prop_gas_pump_1a, 1b, 1c, 1d
    0xE40106F5, 0xF62C2B4B, 0xE469F8B3,              // prop_gas_pump_old2, old3, prop_vintage_pump
    FUEL_MORE_PUMPS
};
enum { FUEL_NOZZLE = 0x8C820201 };  // prop_cs_fuel_nozle
static const char fuel_dict[] = "timetable@gardener@filling_can", fuel_clip[] = "gar_ig_5_filling_can";

/* Gasolineras (x, y, z en metros), para los iconos del mapa. */
static const int16_t fuel_stations[FUEL_STATIONS][3] = {
    {49, 2779, 58}, {264, 2607, 45}, {1040, 2671, 40}, {1207, 2660, 38}, {2540, 2594, 38},
    {2680, 3264, 55}, {2005, 3774, 32}, {1687, 4929, 42}, {1701, 6416, 33}, {180, 6603, 32},
    {-94, 6420, 31}, {-2555, 2334, 33}, {-1800, 804, 139}, {-1438, -277, 46}, {-2096, -320, 13},
    {-725, -935, 19}, {-526, -1211, 18}, {-70, -1762, 30}, {266, -1261, 29}, {820, -1029, 26},
    {1209, -1403, 35}, {1181, -331, 69}, {621, 269, 103}, {2581, 362, 108}, {177, -1562, 29},
    {-319, -1472, 31}, {1784, 3331, 41},
};

/* ---------------------------------------------------------------- utilidades sin coma flotante */

FUEL_FN uint32_t fuel_f(float value)
{
    union { float real; uint32_t raw; } u = { .real = value };
    return u.raw;
}

FUEL_FN uint32_t fuel_int_f(int value)
{
    if (!value) return 0;
    uint32_t sign = value < 0 ? UINT32_C(0x80000000) : 0;
    uint32_t magnitude = value < 0 ? (uint32_t)-value : (uint32_t)value;
    unsigned exponent = 31u - (unsigned)__builtin_clz(magnitude);
    uint32_t mantissa = exponent <= 23 ? magnitude << (23 - exponent) : magnitude >> (exponent - 23);
    return sign | ((127u + exponent) << 23) | (mantissa & 0x7fffffu);
}

/* Bits de float a dieciseisavos (1.0 → 16), truncado. */
FUEL_FN int32_t fuel_fixed(uint32_t raw)
{
    int shift = (int)((raw >> 23) & 255u) - 127 + 4 - 23;
    if (shift < -24) return 0;
    if (shift > 6) shift = 6;
    uint32_t mantissa = (raw & 0x7fffffu) | 0x800000u;
    int32_t value = shift >= 0 ? (int32_t)(mantissa << shift) : (int32_t)(mantissa >> -shift);
    return raw >> 31 ? -value : value;
}

FUEL_FN void fuel_append(char *text, unsigned *n, unsigned size, const char *add)
{
    while (*add && *n + 1 < size) text[(*n)++] = *add++;
    text[*n] = 0;
}

FUEL_FN void fuel_append_number(char *text, unsigned *n, unsigned size, unsigned value)
{
    char reversed[12];
    unsigned count = 0;
    do { reversed[count++] = (char)('0' + value % 10u); value /= 10u; } while (value && count < 11);
    while (count && *n + 1 < size) text[(*n)++] = reversed[--count];
    text[*n] = 0;
}

/* Cuadro de ayuda del juego. Avisos: con pitido y duración normal. Indicaciones del surtidor: se repiten. */
FUEL_FN void fuel_help(const char *text, bool notice)
{
    CALL(FN_HELP_BEGIN, FUEL_PTR("STRING"));
    CALL(FN_TEXT_ADD, FUEL_PTR(text));
    CALL(FN_HELP_END, 0, 0, notice ? 1 : 0, notice ? UINT32_MAX : 180);
}

FUEL_FN void fuel_rect(uint32_t x, uint32_t y, uint32_t w, uint32_t h, unsigned r, unsigned g, unsigned b, unsigned a)
{
    CALL(FN_RECT, x, y, w, h, r, g, b, a, 0);
}

FUEL_FN void fuel_text(uint32_t x, uint32_t y, uint32_t size, const char *text, unsigned r, unsigned g, unsigned b)
{
    CALL(FN_TEXT_FONT, 0);
    CALL(FN_TEXT_SCALE, size, size);
    CALL(FN_TEXT_COLOUR, r, g, b, 255);
    CALL(FN_TEXT_BEGIN, FUEL_PTR("STRING"));
    CALL(FN_TEXT_ADD, FUEL_PTR(text));
    CALL(FN_TEXT_END, x, y, 0);
}

/* ---------------------------------------------------------------- fase 1: niveles y gasto */

FUEL_FN void fuel_reset(void)
{
    // Bucle a mano: con una estructura tan grande, __builtin_memset llama a memset, que el plugin no tiene.
    for (unsigned i = 0; i < sizeof fuel; ++i) ((unsigned char *)&fuel)[i] = 0;
    // Aether V2.4: cada plugin decide si la gasolina arranca encendida (FUEL_START_ON; por defecto sí, como en LSZ).
#ifndef FUEL_START_ON
#define FUEL_START_ON 1
#endif
    fuel.enabled = fuel.hud = fuel.blips = FUEL_START_ON != 0;
    fuel.configured = true;
    fuel.paid = FUEL_PAID != 0;
    fuel.seed = UINT32_C(0x6d2b79f5);
}

FUEL_FN unsigned fuel_random(unsigned bound)
{
    uint32_t v = fuel.seed;
    v ^= v << 13; v ^= v >> 17; v ^= v << 5;
    fuel.seed = v;
    return v % bound;
}

/* Clase del juego → combustible y gasto (en %, 100 = auto normal). */
FUEL_FN enum FuelKind fuel_kind(uint32_t car, unsigned *factor)
{
    unsigned vclass = CALL(FN_CLASS, car);
    *factor = 100;
    switch (vclass) {
    case 13: case 21: return FUEL_NONE;                                 // bicicletas, trenes
    case 8: *factor = 70; return FUEL_PETROL;                            // motos
    case 6: *factor = 150; return FUEL_PETROL;                           // deportivos
    case 7: *factor = 170; return FUEL_PETROL;                           // súper
    case 4: case 5: *factor = 130; return FUEL_PETROL;                   // muscle, clásicos
    case 2: case 9: case 11: case 12: *factor = 115; return FUEL_PETROL; // SUV, todoterreno, utilitarios, furgonetas
    case 10: case 17: case 19: case 20: *factor = 130; return FUEL_DIESEL; // industriales, servicio, militares, comerciales
    case 14: *factor = 120; return FUEL_MARINE;                          // barcos
    // Aviones y helicópteros van muy rápido: con 200 un jet lleno solo volaba ~100 s. Con estos valores, unos 9-10 min.
    case 15: *factor = 60; return FUEL_JET;                              // helicópteros
    case 16: *factor = 40; return FUEL_JET;                              // aviones
    case 18: *factor = 120; return FUEL_PETROL;                          // emergencia
    default: return FUEL_PETROL;
    }
}

FUEL_FN uint32_t *fuel_slot(uint32_t car, bool create)
{
    for (unsigned i = 0; i < FUEL_SLOTS; ++i)
        if (fuel.car[i] == car) return &fuel.level[i];
    if (!create) return 0;
    unsigned slot = FUEL_SLOTS;
    for (unsigned i = 0; i < FUEL_SLOTS && slot == FUEL_SLOTS; ++i)
        if (!fuel.car[i] || !CALL(FN_EXISTS, fuel.car[i])) slot = i;
    if (slot == FUEL_SLOTS) slot = fuel.cursor++ % FUEL_SLOTS;
    fuel.car[slot] = car;
    fuel.level[slot] = (FUEL_FOUND_MIN + fuel_random(FUEL_FOUND_SPAN)) * FUEL_PERCENT;
    return &fuel.level[slot];
}

/* Pone el tanque de un vehículo a un porcentaje (los que genera el menú salen llenos). */
FUEL_FN void fuel_set_percent(uint32_t car, unsigned percent)
{
    if (!fuel.configured) fuel_reset();
    uint32_t *level = car ? fuel_slot(car, true) : 0;
    if (level) *level = (percent > 100 ? 100 : percent) * FUEL_PERCENT;
}

FUEL_FN void fuel_new_vehicle(uint32_t car) { fuel_set_percent(car, 100); }

/* Fuga (tanque dañado, shared/damage_core.h): quita diezmilésimas del tanque si el vehículo ya tiene gasolina contada. */
FUEL_FN void fuel_leak(uint32_t car, unsigned ten_thousandths)
{
    uint32_t *level = (fuel.configured && car) ? fuel_slot(car, false) : 0;
    if (!level) return;
    uint32_t amount = ten_thousandths * (FUEL_FULL / 10000u);
    *level = *level > amount ? *level - amount : 0;
}

FUEL_FN void fuel_consume(uint32_t time, uint32_t ped)
{
    uint32_t car = ped ? CALL(FN_VEHICLE_IN, ped, 0) : 0;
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
        if (*level && CALL(FN_ENGINE_RUNNING, car)) {
            int32_t speed = fuel_fixed(CALL(FN_SPEED, car)) / 16;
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
        fuel_help("Te queda poca gasolina. Busca una gasolinera (icono del surtidor en el mapa).", true);
    }
    if (!*level) {
        CALL(FN_ENGINE_ON, car, 0, 1);
        if (!fuel.empty_told) {
            fuel.empty_told = true;
            fuel_help("Sin combustible. Bájate junto a un surtidor para cargar.", true);
        }
    } else if (*level < FUEL_COUGH) {
        // El motor tose: se apaga un instante cada segundo y medio.
        bool off = (time % 1500u) < 300u;
        if (off != fuel.coughing) {
            fuel.coughing = off;
            CALL(FN_ENGINE_ON, car, off ? 0 : 1, 1);
        }
    }
}

/* ---------------------------------------------------------------- fase 2: gasolineras */

/* Iconos de las gasolineras. Se revisan cada 2 s y se vuelven a poner los que falten: el juego borra los iconos al
 * cargar una partida o al morir, y si se pusieron durante la pantalla de carga no quedaban (por eso no se veían). */
FUEL_FN void fuel_update_blips(void)
{
    bool want = fuel.enabled && fuel.blips;
    if (!want) {
        if (!fuel.blips_shown) return;
        for (unsigned i = 0; i < FUEL_STATIONS; ++i) {
            if (fuel.blip[i] && CALL(FN_BLIP_EXISTS, fuel.blip[i])) CALL(FN_REMOVE_BLIP, FUEL_PTR(&fuel.blip[i]));
            fuel.blip[i] = 0;
        }
        fuel.blips_shown = false;
        return;
    }
    if (fuel.blips_shown && (int32_t)(fuel.now - fuel.next_blip_check) < 0) return;
    fuel.next_blip_check = fuel.now + 2000;
    fuel.blips_shown = true;
    for (unsigned i = 0; i < FUEL_STATIONS; ++i) {
        if (fuel.blip[i] && CALL(FN_BLIP_EXISTS, fuel.blip[i])) continue;
        uint32_t blip = CALL(FN_ADD_BLIP, fuel_int_f(fuel_stations[i][0]), fuel_int_f(fuel_stations[i][1]),
                             fuel_int_f(fuel_stations[i][2]));
        if (blip) {
            CALL(FN_BLIP_SPRITE, blip, FUEL_BLIP_SPRITE);  // icono de gasolinera
            CALL(FN_BLIP_SHORT, blip, 1);     // solo se ve en el radar cuando estás cerca (en el mapa, siempre)
            FUEL_BLIP_NAME(blip);
        }
        fuel.blip[i] = blip;
    }
}

/* Dinero del personaje: SP0 Michael, SP1 Franklin, SP2 Trevor. 0 = otro personaje (no se cobra). */
FUEL_FN uint32_t fuel_cash_stat(uint32_t ped)
{
    switch (CALL(FN_MODEL, ped)) {
    case UINT32_C(0x0D7114C9): return UINT32_C(0x0324C31D);  // player_zero → SP0_TOTAL_CASH
    case UINT32_C(0x9B22DBAF): return UINT32_C(0x44BD6982);  // player_one → SP1_TOTAL_CASH
    case UINT32_C(0x9B810FA2): return UINT32_C(0x8D75047D);  // player_two → SP2_TOTAL_CASH
    default: return 0;
    }
}

FUEL_FN int32_t fuel_read_cash(uint32_t stat)
{
    int32_t value = 0;
    if (!stat || !CALL(FN_STAT_GET, stat, FUEL_PTR(&value), UINT32_MAX)) return -1;
    return value;
}

FUEL_FN bool fuel_near(uint32_t a, uint32_t b, int32_t limit)
{
    uint32_t pa[3] = {0}, pb[3] = {0};
    fuel_position(a, pa);
    fuel_position(b, pb);
    for (unsigned axis = 0; axis < 3; ++axis) {
        int32_t delta = fuel_fixed(pa[axis]) - fuel_fixed(pb[axis]);
        if (delta < -limit || delta > limit) return false;
    }
    return true;
}

/* Surtidor a menos de 3 m del personaje y su último vehículo (de gasolina o diésel) a menos de FUEL_CAR_M. */
FUEL_FN void fuel_search(uint32_t ped)
{
    fuel.near_car = fuel.near_pump = 0;
    uint32_t car = CALL(FN_VEHICLE_IN, ped, 1);
    if (!car || !CALL(FN_EXISTS, car) || !fuel_near(ped, car, FUEL_CAR_M * 16)) return;
    unsigned factor;
    enum FuelKind kind = fuel_kind(car, &factor);
    if (kind != FUEL_PETROL && kind != FUEL_DIESEL) return;  // barcos, helicópteros y aviones: fase 3
    uint32_t at[3] = {0};
    fuel_position(ped, at);
    for (unsigned i = 0; i < sizeof fuel_pump_models / sizeof *fuel_pump_models; ++i) {
        uint32_t pump = CALL(FN_CLOSEST_OBJECT, at[0], at[1], at[2], fuel_f(3.0f), fuel_pump_models[i], 0, 0, 1);
        if (pump) {
            fuel.near_pump = pump;
            fuel.near_car = car;
            return;
        }
    }
}

FUEL_FN unsigned fuel_price(uint32_t car)
{
    unsigned factor;
    return fuel_kind(car, &factor) == FUEL_DIESEL ? 2u : 1u;
}

/* Una línea más para el aviso del surtidor (Camello: rellenar el radiador). Sin poner: el aviso de siempre. */
static const char *(*fuel_prompt_extra)(uint32_t car, uint32_t ped);

FUEL_FN void fuel_prompt(uint32_t car, uint32_t ped)
{
    char text[160];
    unsigned n = 0;
    uint32_t *level = fuel_slot(car, true);
    unsigned percent = *level / FUEL_PERCENT;
    if (*level >= FUEL_FULL - FUEL_PERCENT) {
        fuel_append(text, &n, sizeof text, "El tanque ya está lleno.");
    } else {
        unsigned factor;
        bool diesel = fuel_kind(car, &factor) == FUEL_DIESEL;
        fuel_append(text, &n, sizeof text, diesel ? "~INPUT_CONTEXT~ Cargar diésel (tanque al " :
                                                    "~INPUT_CONTEXT~ Cargar gasolina (tanque al ");
        fuel_append_number(text, &n, sizeof text, percent);
        fuel_append(text, &n, sizeof text, " %)");
        if (fuel.paid && fuel_cash_stat(ped)) {
            fuel_append(text, &n, sizeof text, diesel ? "~n~$2 por cada 1 %" : "~n~$1 por cada 1 %");
        } else if (!fuel.paid) {
            fuel_append(text, &n, sizeof text, "~n~Gratis: ya no queda nadie que cobre.");
        }
    }
    if (fuel_prompt_extra) {
        const char *extra = fuel_prompt_extra(car, ped);
        if (extra) { fuel_append(text, &n, sizeof text, "~n~"); fuel_append(text, &n, sizeof text, extra); }
    }
    fuel_help(text, false);
}

#ifdef FUEL_HOSE
static bool fuel_hose_tick(uint32_t time, bool press);
static void fuel_hose_end(void);
#endif

FUEL_FN void fuel_finish(const char *reason)
{
    if (fuel.stage == FUEL_IDLE) return;
    if (fuel.ped && CALL(FN_EXISTS, fuel.ped))
        CALL(FN_STOP_ANIM, fuel.ped, FUEL_PTR(fuel_dict), FUEL_PTR(fuel_clip), fuel_f(3.0f));
    if (fuel.nozzle) {
        if (CALL(FN_EXISTS, fuel.nozzle)) CALL(FN_DELETE_OBJECT, FUEL_PTR(&fuel.nozzle));
        fuel.nozzle = 0;
    }
#ifdef FUEL_HOSE
    fuel_hose_end();
#endif
    CALL(FN_RELEASE_DICT, FUEL_PTR(fuel_dict));
    CALL(FN_RELEASE_MODEL, FUEL_NOZZLE);
    char text[120];
    unsigned n = 0;
    if (fuel.paid && fuel.cash_stat && fuel.spent && fuel.cash >= 0) {
        int32_t left = fuel.cash - (int32_t)fuel.spent;
        CALL(FN_STAT_SET, fuel.cash_stat, (uint32_t)(left < 0 ? 0 : left), 1);
    }
    if (reason) {
        fuel_append(text, &n, sizeof text, reason);
        uint32_t *level = fuel.pump_car ? fuel_slot(fuel.pump_car, false) : 0;
        if (level) {
            fuel_append(text, &n, sizeof text, " Tanque al ");
            fuel_append_number(text, &n, sizeof text, *level / FUEL_PERCENT);
            fuel_append(text, &n, sizeof text, " %.");
        }
        if (fuel.paid && fuel.cash_stat && fuel.spent) {
            fuel_append(text, &n, sizeof text, " Pagaste $");
            fuel_append_number(text, &n, sizeof text, fuel.spent);
            fuel_append(text, &n, sizeof text, ".");
        }
        fuel_help(text, true);
    }
    FUEL_LOG("gasolina: fin de la carga (%u %%, $%u) %s", fuel.filled, fuel.spent, reason ? reason : "(pausa)");
    if (fuel.pump_car) {
        uint32_t *level = fuel_slot(fuel.pump_car, false);
        if (level && *level >= FUEL_LOW) fuel.warned = false;
        fuel.empty_told = false;
    }
    fuel.stage = FUEL_IDLE;
    fuel.pump_car = fuel.ped = 0;
    fuel.next_prompt = fuel.now + 3000;  // que se lea el mensaje antes de volver a la indicación del surtidor
}

FUEL_FN void fuel_begin(uint32_t time, uint32_t ped, uint32_t car)
{
    fuel.price = fuel_price(car);
    fuel.cash_stat = fuel.paid ? fuel_cash_stat(ped) : 0;
    fuel.cash = fuel_read_cash(fuel.cash_stat);
    if (fuel.cash_stat && fuel.cash >= 0 && fuel.cash < (int32_t)fuel.price) {
        fuel_help("No te alcanza el dinero para cargar.", true);
        return;
    }
    uint32_t at[3] = {0};
    fuel_position(ped, at);
    fuel.start[0] = fuel_fixed(at[0]);
    fuel.start[1] = fuel_fixed(at[1]);
    fuel.stage = FUEL_LOADING;
    fuel.ped = ped;
    fuel.pump_car = car;
    fuel.began = time;
    fuel.spent = fuel.filled = 0;
    CALL(FN_ENGINE_ON, car, 0, 1);
    CALL(FN_REQUEST_DICT, FUEL_PTR(fuel_dict));
    CALL(FN_REQUEST_MODEL, FUEL_NOZZLE);
#ifndef FUEL_HOSE
    CALL(FN_FACE, ped, car, 1000);
#endif
    FUEL_LOG("gasolina: empieza la carga (auto %08X, dinero %d)", (unsigned)car, (int)fuel.cash);
}

FUEL_FN void fuel_start_motion(uint32_t time)
{
    bool dict = CALL(FN_DICT_LOADED, FUEL_PTR(fuel_dict)) != 0;
    bool model = CALL(FN_MODEL_LOADED, FUEL_NOZZLE) != 0;
    if ((!dict || !model) && time - fuel.began < 1500u) return;
    FUEL_LOG("gasolina: animacion %s, manguera %s", dict ? "cargada" : "NO cargo", model ? "cargada" : "NO cargo");
    if (dict)  // en bucle, solo la parte de arriba del cuerpo; puedes caminar para dejarlo
        CALL(FN_PLAY_ANIM, fuel.ped, FUEL_PTR(fuel_dict), FUEL_PTR(fuel_clip), fuel_f(2.0f), fuel_f(-2.0f),
             UINT32_MAX, 49, 0, 0, 0, 0);
    if (model) {
        uint32_t at[3] = {0};
        fuel_position(fuel.ped, at);
        fuel.nozzle = CALL(FN_CREATE_OBJECT, FUEL_NOZZLE, at[0], at[1], at[2], 0, 0, 1);
        if (fuel.nozzle) {
            CALL(FN_COLLISION, fuel.nozzle, 0, 0);
            // SKEL_L_Hand (18905) del esqueleto de Franklin, con la pose que usan los scripts de gasolina del PC.
            uint32_t hand = CALL(FN_PED_BONE, fuel.ped, 18905);
            CALL(FN_ATTACH, fuel.nozzle, fuel.ped, hand, fuel_f(0.11f), fuel_f(0.02f), fuel_f(0.02f),
                 fuel_f(-80.0f), fuel_f(-90.0f), fuel_f(15.0f), 0, 0, 0, 0, 2, 1);
        }
    }
    fuel.stage = FUEL_FILLING;
    fuel.next_step = time + 600;  // medio segundo para llevar la manguera al tanque
}

FUEL_FN void fuel_refuel_step(uint32_t time, bool press)
{
    uint32_t ped = fuel.ped, car = fuel.pump_car;
    if (!fuel.enabled) { fuel_finish(0); return; }
    if (!CALL(FN_EXISTS, car) || !CALL(FN_EXISTS, ped) || CALL(FN_DEAD, ped, 1) || !CALL(FN_ON_FOOT, ped)) {
        fuel_finish("Carga interrumpida.");
        return;
    }
    CALL(FN_DISABLE_CONTROL, 0, FUEL_CONTEXT_CONTROL, 1);
    CALL(FN_ENGINE_ON, car, 0, 1);
#ifdef FUEL_HOSE
    if (!fuel_hose_tick(time, press)) return;
#else
    if (fuel.stage == FUEL_LOADING) {
        fuel_start_motion(time);
        return;
    }
#endif
    uint32_t at[3] = {0};
    fuel_position(ped, at);
    int32_t dx = fuel_fixed(at[0]) - fuel.start[0], dy = fuel_fixed(at[1]) - fuel.start[1];
    if (dx < -32 || dx > 32 || dy < -32 || dy > 32) { fuel_finish("Dejaste la manguera."); return; }
    if (press) { fuel_finish("Paraste de cargar."); return; }
    uint32_t *level = fuel_slot(car, true);
    while ((int32_t)(time - fuel.next_step) >= 0) {
        fuel.next_step += FUEL_STEP_MS;
        if (fuel.cash_stat && fuel.cash >= 0 && fuel.spent + fuel.price > (unsigned)fuel.cash) {
            fuel_finish("Se te acabó el dinero.");
            return;
        }
        *level = *level + FUEL_PERCENT >= FUEL_FULL ? FUEL_FULL : *level + FUEL_PERCENT;
        ++fuel.filled;
        if (fuel.cash_stat) fuel.spent += fuel.price;
        if (*level >= FUEL_FULL) { fuel_finish("Tanque lleno."); return; }
    }
    if ((int32_t)(time - fuel.next_prompt) >= 0) {
        char text[120];
        unsigned n = 0;
        fuel_append(text, &n, sizeof text, "Cargando: ");
        fuel_append_number(text, &n, sizeof text, *level / FUEL_PERCENT);
        fuel_append(text, &n, sizeof text, " %");
        if (fuel.cash_stat) {
            fuel_append(text, &n, sizeof text, "  -  $");
            fuel_append_number(text, &n, sizeof text, fuel.spent);
        }
        fuel_append(text, &n, sizeof text, "~n~~INPUT_CONTEXT~ Parar");
        fuel_help(text, false);
        fuel.next_prompt = time + FUEL_PROMPT_MS;
    }
}

FUEL_FN void fuel_station_tick(uint32_t time, uint32_t ped, uint16_t buttons, bool active)
{
    uint16_t pressed = buttons & (uint16_t)~fuel.buttons;
    fuel.buttons = buttons;
    bool press = active && (pressed & INPUT_GAMEPAD_DPAD_RIGHT);
    if (fuel.stage != FUEL_IDLE) {
        fuel.prompting = true;
        fuel_refuel_step(time, press);
        return;
    }
    fuel.prompting = false;
    if (!fuel.enabled || !active || !ped || CALL(FN_DEAD, ped, 1) || !CALL(FN_ON_FOOT, ped)) {
        fuel.near_car = fuel.near_pump = 0;
        return;
    }
    if ((int32_t)(time - fuel.next_search) >= 0) {
        fuel_search(ped);
        fuel.next_search = time + 250;
    }
    if (!fuel.near_car || !fuel.near_pump) return;
    if (!CALL(FN_EXISTS, fuel.near_car)) { fuel.near_car = 0; return; }
    fuel.prompting = true;
    CALL(FN_DISABLE_CONTROL, 0, FUEL_CONTEXT_CONTROL, 1);
    uint32_t *level = fuel_slot(fuel.near_car, true);
    if (press) {
        if (*level >= FUEL_FULL - FUEL_PERCENT) fuel_help("El tanque ya está lleno.", true);
        else fuel_begin(time, ped, fuel.near_car);
        if (fuel.stage == FUEL_IDLE) fuel.next_prompt = time + 3000;
        return;
    }
    if ((int32_t)(time - fuel.next_prompt) >= 0) {
        fuel_prompt(fuel.near_car, ped);
        fuel.next_prompt = time + FUEL_PROMPT_MS;
    }
}

/* ---------------------------------------------------------------- indicador */

static const float fuel_bar_width[] = {0.0000f, 0.0050f, 0.0100f, 0.0150f, 0.0200f, 0.0250f, 0.0300f, 0.0350f, 0.0400f, 0.0450f, 0.0500f, 0.0550f, 0.0600f, 0.0650f, 0.0700f, 0.0750f, 0.0800f, 0.0850f, 0.0900f, 0.0950f, 0.1000f};
static const float fuel_bar_center[] = {0.8400f, 0.8425f, 0.8450f, 0.8475f, 0.8500f, 0.8525f, 0.8550f, 0.8575f, 0.8600f, 0.8625f, 0.8650f, 0.8675f, 0.8700f, 0.8725f, 0.8750f, 0.8775f, 0.8800f, 0.8825f, 0.8850f, 0.8875f, 0.8900f};

FUEL_FN void fuel_hud(void)
{
    // Mientras se carga, el indicador muestra el auto del surtidor.
    uint32_t car = fuel.stage != FUEL_IDLE ? fuel.pump_car : fuel.current_car;
    if (!fuel.enabled || !fuel.hud || !car) return;
    unsigned factor;
    enum FuelKind kind = fuel_kind(car, &factor);
    if (kind == FUEL_NONE) return;
    uint32_t *level = fuel_slot(car, false);
    if (!level) return;
    unsigned percent = *level / FUEL_PERCENT;
    if (*level && !percent) percent = 1;
    static const char *const names[] = {"", "Gasolina ", "Diésel ", "Jet A1 ", "Marina "};
    char text[32];
    unsigned n = 0;
    fuel_append(text, &n, sizeof text, names[kind]);
    fuel_append_number(text, &n, sizeof text, percent);
    fuel_append(text, &n, sizeof text, " %");
    unsigned r = 114, g = 219, b = 255;
    if (percent < 15) { r = 255; g = 70; b = 70; }
    else if (percent < 25) { r = 255; g = 205; b = 80; }
    fuel_text(fuel_f(.84f), fuel_f(.905f), fuel_f(.34f), text, r, g, b);
    fuel_rect(fuel_f(.89f), fuel_f(.955f), fuel_f(.1f), fuel_f(.012f), 0, 0, 0, 200);
    unsigned step = (percent + 2) / 5;
    if (step > 20) step = 20;
    if (step) fuel_rect(fuel_f(fuel_bar_center[step]), fuel_f(.955f), fuel_f(fuel_bar_width[step]), fuel_f(.012f), r, g, b, 255);
}

/* ---------------------------------------------------------------- cada fotograma */

/* active: el jugador puede usar la cruceta (sin menús abiertos). */
FUEL_FN void fuel_frame(uint32_t time, uint32_t ped, uint16_t buttons, bool active)
{
    if (!fuel.configured) fuel_reset();
    fuel.now = time;
    fuel_update_blips();
    if (!fuel.enabled) {
        fuel_finish(0);
        fuel.current_car = 0;
        fuel.prompting = false;
        return;
    }
    fuel_consume(time, ped);
    fuel_station_tick(time, ped, buttons, active);
    fuel_hud();
}

#endif
