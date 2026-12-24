/*
 * Aether 360 V1.4: motor al instante, motor y luces al bajarte, limitador rápido,
 * autoconducción al destino del GPS y teletransporte.
 * Sin coma flotante (el plugin no la puede usar): los decimales se pasan como bits de float.
 */

/* Entero a bits de float (con signo). */
static uint32_t int_bits(int value)
{
    return value < 0 ? ratio_bits((unsigned)-value, 1) | UINT32_C(0x80000000) : ratio_bits((unsigned)value, 1);
}

/* Bits de float a entero (truncado), sin usar coma flotante. */
static int bits_int(uint32_t raw)
{
    int exponent = (int)((raw >> 23) & 255u) - 127;
    if (exponent < 0) return 0;
    if (exponent > 30) exponent = 30;
    uint32_t mantissa = (raw & 0x7fffffu) | 0x800000u;
    int value = exponent >= 23 ? (int)(mantissa << (exponent - 23)) : (int)(mantissa >> (23 - exponent));
    return (raw >> 31) ? -value : value;
}

static void show_ascii(const char *text)
{
    static uint16_t wide[64];
    unsigned i = 0;
    for (; text[i] && i < 63; ++i) wide[i] = (unsigned char)text[i];
    wide[i] = 0;
    lsz_show(wide);
}

/* ---------------------------------------------------------------- motor y luces */

static struct {
    bool instant, keep, quick_limit;
    uint32_t driven_car, engine_until, parked_car, parked_until;
    uint16_t previous;
    /* autoconducción al destino */
    bool to_destination;
    int dest_x, dest_y, dest_z;
    uint32_t next_check, stuck_since;
    /* teletransporte */
    uint32_t tp_entity, tp_started;
    int tp_x, tp_y, tp_z;
    bool tp_known_z;
} travel;

static const unsigned limit_steps[] = {0, 20, 30, 50, 80, 120};

static void engine_tick(uint32_t time, uint32_t car)
{
    if (car && car != travel.driven_car) {
        // Acaba de ponerse al volante.
        travel.driven_car = car;
        travel.engine_until = time + 1500;
        if (car == travel.parked_car) {
            CALL(SET_LIGHTS, car, 0);  // las luces vuelven a su modo normal
            travel.parked_car = 0;
        }
        if (travel.keep && !camello_on) CALL(KEEP_ENGINE, car, 1);
    }
    if (car && travel.instant && (int32_t)(travel.engine_until - time) > 0) CALL(ENGINE_ON, car, 1, 1);
    if (!car && travel.driven_car) {
        // Se ha bajado: el motor y las luces siguen encendidos unos segundos (el juego los apaga al salir).
        uint32_t left = travel.driven_car;
        travel.driven_car = 0;
        if (travel.keep && !camello_on && CALL(ENTITY_EXISTS, left)) {
            travel.parked_car = left;
            travel.parked_until = time + 4000;
        }
    }
    if (travel.parked_car && (int32_t)(travel.parked_until - time) > 0) {
        if (CALL(ENTITY_EXISTS, travel.parked_car)) {
            CALL(ENGINE_ON, travel.parked_car, 1, 1);
            CALL(SET_LIGHTS, travel.parked_car, 2);
        } else travel.parked_car = 0;
    }
}

/* RB + arriba/abajo al volante: 0 (libre), 20, 30, 50, 80, 120 km/h. */
static void quick_limit_tick(uint16_t buttons, bool active)
{
    uint16_t pressed = buttons & ~travel.previous;
    travel.previous = buttons;
    if (!active || !travel.quick_limit || camello_on || !vehicles.car || !(buttons & INPUT_GAMEPAD_RIGHT_SHOULDER)) return;
    int step = pressed & INPUT_GAMEPAD_DPAD_UP ? 1 : pressed & INPUT_GAMEPAD_DPAD_DOWN ? -1 : 0;
    if (!step) return;
    unsigned count = sizeof limit_steps / sizeof *limit_steps, index = 0;
    for (unsigned i = 0; i < count; ++i) if (limit_steps[i] <= vehicles.kmh) index = i;
    index = step > 0 ? (index + 1 < count ? index + 1 : index) : (index ? index - 1 : 0);
    vehicles.kmh = limit_steps[index];
    char text[40] = "Limitador: libre";
    if (vehicles.kmh) {
        unsigned n = vehicles.kmh, k = 11;
        char digits[4]; unsigned d = 0;
        do { digits[d++] = (char)('0' + n % 10); n /= 10; } while (n && d < 4);
        while (d) text[k++] = digits[--d];
        const char *unit = " km/h";
        while (*unit) text[k++] = *unit++;
        text[k] = 0;
    }
    show_ascii(text);
}

/* ---------------------------------------------------------------- destino del GPS */

/* Busca el destino: la marca del jugador; si no, cualquier marcador con la ruta del GPS (misiones, azules…). */
static bool find_destination(int *x, int *y, int *z)
{
    uint32_t blip = CALL(FIRST_BLIP, CALL0(WAYPOINT_ID));
    if (!blip || !CALL(BLIP_EXISTS, blip)) {
        blip = 0;
        static const unsigned sprites[] = {1, 2, 3, 4, 5, 6};
        for (unsigned s = 0; s < sizeof sprites / sizeof *sprites && !blip; ++s) {
            for (uint32_t b = CALL(FIRST_BLIP, sprites[s]); b && CALL(BLIP_EXISTS, b); b = CALL(NEXT_BLIP, sprites[s])) {
                if (CALL(BLIP_ROUTE, b)) { blip = b; break; }
            }
        }
    }
    if (!blip) return false;
    uint32_t point[4] = {0};
    invoke_with_result(BLIP_COORDS, (uint32_t[]){blip}, 1, point);
    *x = bits_int(point[0]); *y = bits_int(point[1]); *z = bits_int(point[2]);
    return *x || *y;
}

/* V2.0: dos modos. Normal: 80 km/h, respeta el tráfico y para en los semáforos. «Cerdo»: sin límite (lo que dé el
 * carro), esquiva carros, gente y objetos, adelanta por el carril contrario y no para en los semáforos. */
static uint32_t auto_speed_bits(void) { return vehicles.auto_mode == 2 ? bits(150) : ratio_bits(80 * 5, 18); }
static uint32_t auto_style(void) { return vehicles.auto_mode == 2 ? 4u | 8u | 16u | 32u | 512u | 262144u : 262207u | 128u; }

static void drive_order(void)
{
    if (travel.to_destination)
        CALL(DRIVE_TO, vehicles.auto_ped, vehicles.auto_car, int_bits(travel.dest_x), int_bits(travel.dest_y),
             int_bits(travel.dest_z), auto_speed_bits(), auto_style(), bits(10));
    else
        CALL(AUTO_DRIVE, vehicles.auto_ped, vehicles.auto_car, auto_speed_bits(), auto_style());
}

/* Autoconducción: va al destino del GPS si hay uno; si no, pasea. */
static void destination_drive_start(void)
{
    int x, y, z;
    travel.to_destination = find_destination(&x, &y, &z);
    if (travel.to_destination) {
        travel.dest_x = x; travel.dest_y = y; travel.dest_z = z;
    }
    travel.stuck_since = 0;
    drive_order();
    const bool pig = vehicles.auto_mode == 2;
    show_ascii(travel.to_destination ? (pig ? "Autoconduccion cerdo: al destino, sin limite" : "Autoconduccion: rumbo al destino del GPS")
                                     : (pig ? "Autoconduccion cerdo: paseo sin limite" : "Autoconduccion: sin destino, paseo libre"));
}

/* V2.0: mientras conduce el piloto, los mandos de conducir no llegan al juego. Antes, acelerar, frenar o girar
 * le quitaba la orden al conductor y el carro se quedaba parado aunque el mod creyera que seguía conduciendo. */
static void autodrive_controls(void)
{
    static const uint8_t driving[] = {59, 60, 61, 62, 63, 64, 71, 72, 76, 86};
    for (unsigned i = 0; i < sizeof driving; ++i) CALL(DISABLE_CONTROL, 0, driving[i], 1);
}

static void destination_tick(uint32_t time)
{
    if (!vehicles.auto_car) return;
    autodrive_controls();
    if ((int32_t)(time - travel.next_check) < 0) return;
    travel.next_check = time + 1000;
    // Si se quedó quieto 4 s (le quitaron la orden, un choque, un atasco), se le vuelve a dar.
    if (CALL(ENTITY_SPEED, vehicles.auto_car) < bits(2)) {
        if (!travel.stuck_since) travel.stuck_since = time ? time : 1;
        else if (time - travel.stuck_since >= 4000u) {
            travel.stuck_since = 0;
            drive_order();
        }
    } else travel.stuck_since = 0;
    if (!travel.to_destination) {
        // Sin destino: si aparece una marca, va hacia ella.
        int x, y, z;
        if (find_destination(&x, &y, &z)) destination_drive_start();
        return;
    }
    uint32_t here[4] = {0};
    invoke_with_result(COORDS, (uint32_t[]){vehicles.auto_car, 1}, 2, here);
    int64_t dx = bits_int(here[0]) - travel.dest_x, dy = bits_int(here[1]) - travel.dest_y;
    if (dx * dx + dy * dy < 25 * 25) {
        stop_autodrive();
        travel.to_destination = false;
        show_ascii("Autoconduccion: llegaste al destino");
        return;
    }
    // Si el destino cambió (otra marca u otro objetivo), se corrige la ruta.
    int x, y, z;
    if (find_destination(&x, &y, &z)) {
        int64_t mx = x - travel.dest_x, my = y - travel.dest_y;
        if (mx * mx + my * my > 40 * 40) {
            travel.dest_x = x; travel.dest_y = y; travel.dest_z = z;
            drive_order();
            show_ascii("Autoconduccion: nuevo destino");
        }
    }
}

/* ---------------------------------------------------------------- teletransporte */

static const struct { const char *label; int x, y, z; } places[] = {
    {"Al destino marcado", 0, 0, 0},
    {"Sandy Shores (aeródromo)", 1747, 3273, 42},
    {"Caravana de Trevor", 1983, 3815, 33},
    {"Casa de Franklin (Strawberry)", -14, -1446, 31},
    {"Casa de Franklin (Vinewood)", 7, 536, 176},
    {"Casa de Michael", -817, 179, 73},
    {"Aeropuerto de Los Santos", -1336, -3044, 14},
    {"Monte Chiliad (cima)", 501, 5604, 798},
    {"Fort Zancudo (exterior)", -1554, 2754, 18},
    {"Paleto Bay", -276, 6226, 32},
    {"Puerto de Los Santos", 1146, -3003, 6},
};
enum { PLACE_COUNT = sizeof places / sizeof *places };

static void teleport_start(uint32_t time, unsigned index)
{
    uint32_t ped = CALL0(PLAYER_PED_ID);
    if (!ped) return;
    int x = places[index].x, y = places[index].y, z = places[index].z;
    bool known = index != 0;
    if (!known && !find_destination(&x, &y, &z)) {
        show_ascii("Teletransporte: no hay ningun destino marcado");
        return;
    }
    if (vehicles.auto_car) stop_autodrive();
    travel.tp_entity = vehicles.car ? vehicles.car : ped;
    travel.tp_started = time;
    travel.tp_x = x; travel.tp_y = y; travel.tp_z = z;
    travel.tp_known_z = known;
    // Primero en el aire y congelado, hasta que cargue el suelo.
    int start_z = known ? z + 1 : 900;
    CALL(SET_COORDS, travel.tp_entity, int_bits(x), int_bits(y), int_bits(start_z), 0, 0, 0, 1);
    CALL(FREEZE, travel.tp_entity, 1);
    CALL(REQUEST_COLLISION, int_bits(x), int_bits(y), int_bits(start_z));
}

static void teleport_tick(uint32_t time)
{
    uint32_t entity = travel.tp_entity;
    if (!entity) return;
    if (!CALL(ENTITY_EXISTS, entity)) { travel.tp_entity = 0; return; }
    uint32_t elapsed = time - travel.tp_started;
    CALL(REQUEST_COLLISION, int_bits(travel.tp_x), int_bits(travel.tp_y), int_bits(travel.tp_known_z ? travel.tp_z : 900));
    if (travel.tp_known_z) {
        if (elapsed < 1200) return;
    } else {
        uint32_t ground = 0;
        if (!CALL(GROUND_Z, int_bits(travel.tp_x), int_bits(travel.tp_y), int_bits(1000), (uintptr_t)&ground, 0)) {
            if (elapsed < 8000) return;
            show_ascii("Teletransporte: no cargo el suelo, cuidado con la caida");
        } else {
            CALL(SET_COORDS, entity, int_bits(travel.tp_x), int_bits(travel.tp_y), int_bits(bits_int(ground) + 2), 0, 0, 0, 1);
        }
    }
    CALL(FREEZE, entity, 0);
    travel.tp_entity = 0;
}

static void travel_tick(uint32_t time, uint16_t buttons, bool active)
{
    engine_tick(time, vehicles.car);
    quick_limit_tick(buttons, active);
    destination_tick(time);
    teleport_tick(time);
}
