/*
 * Camello 360 V1.11: trabajo de gasolinero (prueba).
 *
 * A pie, pegado a un surtidor y sin tu carro cerca (a más de 8 m), cruceta izquierda sostenida 1 s empieza el turno.
 * Llegan 8 clientes, de a uno, a ESE surtidor: el vehículo sale en la calle con conductor del juego, entra y se para.
 * Parado junto al surtidor, cruceta derecha agarra la manguera. El cliente pide una de dos:
 *   - «Póngame $X»: RT echa gasolina (apretado a medias, más despacio). Sueltas en la rayita y cruceta derecha
 *     cuelga. Exacto (±25 centavos): propina $10. A ±$1: $5. Si te pasas, paga solo lo que pidió.
 *   - «Lleno»: un toque de RT y la pistola para sola con el clic. Propina chiquita.
 * Te pagan lo que echaste más la propina, al dinero del personaje (como los otros trabajos). Si no lo atiendes en
 * 60 s, se va. Cruceta izquierda sostenida otra vez, o alejarte más de 80 m, acaba el turno.
 * Los vehículos: del Ingot (el más común) al Infernus (el más raro); maquinaria, tractomulas y buses van con diésel.
 * Sin coma flotante en tiempo de ejecución, como el resto.
 */

#define GAS_NATIVES(X) \
    X(GN_SET_COORDS, 0x82d78380, 0xa33a2dea) /* SET_ENTITY_COORDS (el mismo del metro) */

#define GAS_ADDRESS(name, address, hash) static const uint32_t name = address;
GAS_NATIVES(GAS_ADDRESS)
#undef GAS_ADDRESS

#ifndef GAS_CAR_TEXT
#define GAS_CAR_TEXT "8"  // FUEL_CAR_M, en letras
#endif

enum GasKind { GK_CAR, GK_MOTO, GK_BIG, GK_SLOW };  // BIG y SLOW: diésel; SLOW: maquinaria (llega despacio)

typedef struct { uint32_t model; uint16_t weight; uint8_t kind, driver; } GasCar;

/* Conductores (joaat). 0: el de transporte del juego (el del SITP de pasajero), siempre de respaldo. */
static const uint32_t gas_drivers[] = {
    UINT32_C(0x1880ED06),  // 0 s_m_m_gentransport
    UINT32_C(0x7E6A64B7),  // 1 a_m_m_business_01
    UINT32_C(0x2799EFD8),  // 2 a_f_y_business_01
    UINT32_C(0x2307A353),  // 3 a_m_y_hipster_01
    UINT32_C(0xBE086EFD),  // 4 a_f_m_bevhills_01
    UINT32_C(0xC1C46677),  // 5 a_m_y_skater_01
    UINT32_C(0x59511A6C),  // 6 s_m_m_trucker_01
    UINT32_C(0xD7DA9E99),  // 7 s_m_y_construct_01
    UINT32_C(0x94562DD7),  // 8 a_m_m_farmer_01
};
enum { GD_TRANSPORT = 0, GD_TOWN = 100, GD_TRUCKER = 6, GD_BUILDER = 7, GD_FARMER = 8 };  // GD_TOWN: uno de 1 a 5

/* Pesos sobre 1000, más los de los vehículos propios (GAS_OWN_CARS, con su suma en GAS_OWN_WEIGHT). */
#ifndef GAS_OWN_WEIGHT
#define GAS_OWN_WEIGHT 0
#endif
#ifndef GAS_QUIET
#define GAS_QUIET 24, 257, 142  // disparar, disparar (2) y golpe con RT
#endif
static const GasCar gas_cars[] = {
#ifdef GAS_OWN_CARS
    GAS_OWN_CARS
#endif
    {UINT32_C(0xB3206692), 275, GK_CAR, GD_TOWN},       // ingot (el Siesta): el más común
    {UINT32_C(0x94204D89), 75, GK_CAR, GD_TOWN},        // asea
    {UINT32_C(0x8FB66F9B), 75, GK_CAR, GD_TOWN},        // premier
    {UINT32_C(0xA7EDE74D), 75, GK_CAR, GD_TOWN},        // stanier
    {UINT32_C(0xC703DB5F), 75, GK_CAR, GD_TRANSPORT},   // taxi
    {UINT32_C(0xCFB3870C), 40, GK_CAR, GD_TOWN},        // speedo
    {UINT32_C(0x98171BD3), 35, GK_CAR, GD_TOWN},        // burrito3
    {UINT32_C(0xFEFD644F), 40, GK_CAR, GD_TOWN},        // bison
    {UINT32_C(0x4543B74D), 35, GK_CAR, GD_TOWN},        // rumpo
    {UINT32_C(0x0350D1AB), 40, GK_MOTO, GD_TOWN},       // faggio2
    {UINT32_C(0xC9CEAF06), 40, GK_MOTO, GD_TOWN},       // pcj
    {UINT32_C(0xBE819C63), 20, GK_BIG, GD_TRANSPORT},   // rentalbus
    {UINT32_C(0x84718D34), 20, GK_BIG, GD_TRANSPORT},   // coach
    {UINT32_C(0xD577C962), 20, GK_BIG, GD_TRANSPORT},   // bus
    {UINT32_C(0x4C80EB0E), 20, GK_BIG, GD_TRANSPORT},   // airbus
    {UINT32_C(0x843B73DE), 15, GK_SLOW, GD_FARMER},     // tractor2
    {UINT32_C(0xD138A6BB), 15, GK_SLOW, GD_BUILDER},    // mixer
    {UINT32_C(0x02E19879), 10, GK_SLOW, GD_BUILDER},    // tiptruck
    {UINT32_C(0x9A5B1DCC), 10, GK_SLOW, GD_BUILDER},    // rubble
    {UINT32_C(0x7074F39D), 10, GK_SLOW, GD_BUILDER},    // bulldozer
    {UINT32_C(0x809AA4CB), 17, GK_BIG, GD_TRUCKER},     // phantom
    {UINT32_C(0x21EEE87D), 17, GK_BIG, GD_TRUCKER},     // packer
    {UINT32_C(0x5A82F9AE), 16, GK_BIG, GD_TRUCKER},     // hauler
    {UINT32_C(0x18F25AC7), 5, GK_CAR, GD_TOWN},         // infernus: el más raro
};
enum { GAS_CARS = sizeof gas_cars / sizeof *gas_cars };

enum {
    GAS_CUSTOMERS = 8,
    GAS_START_HOLD_MS = 1000,
    GAS_PUMP_M = 4,            // tú, a menos de esto del surtidor
    GAS_FAR_M = 80,            // más lejos: se acaba el turno
    GAS_SPAWN_M = 150,         // de dónde sale el cliente (maquinaria: más cerca)
    GAS_SLOW_SPAWN_M = 70,
    GAS_LOAD_MS = 10000,
    GAS_COME_MS = 150000,
    GAS_STUCK_MS = 20000,
    GAS_GIVE_UP_MS = 45000,
    GAS_PATIENCE_MS = 60000,
    GAS_NEXT_MIN_MS = 20000, GAS_NEXT_SPAN_MS = 20000,
    GAS_FIRST_MS = 6000,
};

/* La TU2 (scripts-tu2/cliente.h) cambia estas tres: el dueño que se baja sigue siendo cliente, vuelve a su carro antes de irse, y sirve
 * cualquier surtidor de la estación. En el plugin quedan como siempre. */
#ifndef GAS_DRIVER_OK
#define GAS_DRIVER_OK(time, ped) (CALL(CN_DRIVER, gas.car, UINT32_MAX) == gas.driver)
#define GAS_AT_PUMP(ped) (gas_meters_to_pump(ped) <= GAS_PUMP_M)
#define GAS_LEAVES_LATER() false
#endif

enum GasStep { GS_OFF, GS_WAIT_NEXT, GS_LOADING, GS_COMING, GS_WAITING, GS_FILLING };

static struct {
    bool verified;
    enum GasStep step;
    uint32_t pump;
    int16_t at[3];                  // el surtidor (metros)
    uint32_t car, driver, blip, car_model, driver_model;
    uint8_t kind, number, served, lost;
    bool full, auto_fill, moved, anim_asked, told;
    uint8_t gear;
    uint32_t ask_c, poured_c, full_c, acc;  // centavos; acc: lo que sobra de la cuenta (centavos × ms)
    uint32_t since, last_move, last_order, help_at, next_at, hold_since, fill_tick, earned, seed, nozzle;
    uint16_t prev_buttons;
    int32_t fill_at[2];             // dónde estabas al agarrar la manguera (dieciseisavos)
    int16_t spawn[3];
    uint32_t spawn_heading;
} gas;

static void gas_check_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
    gas.verified = true;
#define GAS_CHECK(name, address, hash) if (!exact_code(name, hash)) gas.verified = false;
    GAS_NATIVES(GAS_CHECK)
#undef GAS_CHECK
}

static bool gas_active(void) { return gas.step != GS_OFF; }

static uint32_t gas_rand(uint32_t span)
{
    gas.seed = gas.seed * 1103515245u + 12345u;
    return span ? (gas.seed >> 8) % span : 0;
}

static bool gas_diesel(void) { return gas.kind == GK_BIG || gas.kind == GK_SLOW; }

static void gas_money(char *text, unsigned *n, unsigned size, uint32_t cents)
{
    job_append(text, n, size, "$");
    job_append_number(text, n, size, cents / 100u);
    job_append(text, n, size, cents % 100u < 10u ? ",0" : ",");
    job_append_number(text, n, size, cents % 100u);
}

/* Surtidor a menos de 3 m (los mismos modelos de la gasolina). */
static uint32_t gas_find_pump(uint32_t ped)
{
    uint32_t at[3] = {0};
    fuel_position(ped, at);
    for (unsigned i = 0; i < sizeof fuel_pump_models / sizeof *fuel_pump_models; ++i) {
        const uint32_t pump = CALL(FN_CLOSEST_OBJECT, at[0], at[1], at[2], bits(3.0f), fuel_pump_models[i], 0, 0, 1);
        if (pump) return pump;
    }
    return 0;
}

static uint32_t gas_meters_to_pump(uint32_t entity)
{
    int32_t p[3];
    pas_position(entity, p);
    return job_meters(p[0], p[1], gas.at[0], gas.at[1]);
}

/* ---------------------------------------------------------------- manguera (la misma animación de la gasolina) */

static void gas_anim_stop(void)
{
    const uint32_t ped = CALL0(PLAYER_PED_ID);
    if (ped && CALL(FN_EXISTS, ped)) CALL(FN_STOP_ANIM, ped, FUEL_PTR(fuel_dict), FUEL_PTR(fuel_clip), bits(3.0f));
    if (gas.nozzle) {
        if (CALL(FN_EXISTS, gas.nozzle)) CALL(FN_DELETE_OBJECT, FUEL_PTR(&gas.nozzle));
        gas.nozzle = 0;
    }
}

static void gas_anim_release(void)
{
    gas_anim_stop();
    if (gas.anim_asked) {
        CALL(FN_RELEASE_DICT, FUEL_PTR(fuel_dict));
        CALL(FN_RELEASE_MODEL, FUEL_NOZZLE);
        gas.anim_asked = false;
    }
}

static void gas_anim_start(uint32_t ped)
{
    if (gas.car) CALL(FN_FACE, ped, gas.car, 1000);
    if (CALL(FN_DICT_LOADED, FUEL_PTR(fuel_dict)))
        CALL(FN_PLAY_ANIM, ped, FUEL_PTR(fuel_dict), FUEL_PTR(fuel_clip), bits(2.0f), bits(-2.0f), UINT32_MAX, 49,
             0, 0, 0, 0);
    if (!gas.nozzle && CALL(FN_MODEL_LOADED, FUEL_NOZZLE)) {
        uint32_t at[3] = {0};
        fuel_position(ped, at);
        gas.nozzle = CALL(FN_CREATE_OBJECT, FUEL_NOZZLE, at[0], at[1], at[2], 0, 0, 1);
        if (gas.nozzle) {
            CALL(FN_COLLISION, gas.nozzle, 0, 0);
            const uint32_t hand = CALL(FN_PED_BONE, ped, 18905);
            CALL(FN_ATTACH, gas.nozzle, ped, hand, bits(0.11f), bits(0.02f), bits(0.02f), bits(-80.0f), bits(-90.0f),
                 bits(15.0f), 0, 0, 0, 0, 2, 1);
        }
    }
}

/* ---------------------------------------------------------------- el cliente */

static void gas_blip_clear(void)
{
    if (gas.blip && CALL(CN_BLIP_EXISTS, gas.blip)) CALL(CN_BLIP_REMOVE, (uintptr_t)&gas.blip);
    gas.blip = 0;
}

static void gas_drive(uint32_t time)
{
    CALL(PN_DRIVE_TO, gas.driver, gas.car, fuel_int_f(gas.at[0]), fuel_int_f(gas.at[1]), fuel_int_f(gas.at[2]),
         pas_gear_speed[gas.gear], PAS_STYLE, bits(5.0f));
    gas.last_order = time;
    gas.last_move = time;
}

/* El cliente se va por donde vino y el juego lo borra cuando ya no lo ves. */
static void gas_send_away(void)
{
    gas_blip_clear();
    if (gas.step == GS_LOADING) {
        CALL(CN_RELEASE_MODEL, gas.car_model);
        CALL(CN_RELEASE_MODEL, gas.driver_model);
    }
    if (GAS_LEAVES_LATER()) return;
    if (gas.car && CALL(CN_EXISTS, gas.car)) {
        if (gas.driver && CALL(CN_EXISTS, gas.driver) && !CALL(CN_PED_DEAD, gas.driver, 1) &&
            CALL(CN_DRIVER, gas.car, UINT32_MAX) == gas.driver) {
            CALL(CN_ENGINE_ON, gas.car, 1, 1);
            CALL(PN_KEEP_TASK, gas.driver, 1);
            CALL(PN_DRIVE_TO, gas.driver, gas.car, fuel_int_f(gas.spawn[0]), fuel_int_f(gas.spawn[1]),
                 fuel_int_f(gas.spawn[2]), PAS_SPEED, PAS_STYLE, bits(10.0f));
        }
        CALL(CN_RELEASE_CAR, (uintptr_t)&gas.car);
    }
    if (gas.driver && CALL(CN_EXISTS, gas.driver)) CALL(CN_RELEASE_CAR, (uintptr_t)&gas.driver);  // misma función
    gas.car = gas.driver = 0;
}

static void gas_next(uint32_t time)
{
    gas_send_away();
    gas_anim_stop();
    gas.step = GS_WAIT_NEXT;
    gas.next_at = time + GAS_NEXT_MIN_MS + gas_rand(GAS_NEXT_SPAN_MS);
}

static void gas_lost(uint32_t time, const char *why)
{
    ++gas.lost;
    gas_next(time);
    job_notice(time, why);
}

static void gas_end(uint32_t time, const char *why)
{
    gas_send_away();
    gas_anim_release();
    const bool any = gas.step != GS_OFF;
    gas.step = GS_OFF;
    if (!any || !why) return;
    static char line[120];
    unsigned n = 0;
    job_append(line, &n, sizeof line, why);
    job_append(line, &n, sizeof line, " Atendiste ");
    job_append_number(line, &n, sizeof line, gas.served);
    job_append(line, &n, sizeof line, gas.served == 1 ? " cliente y te ganaste $" : " clientes y te ganaste $");
    job_append_number(line, &n, sizeof line, gas.earned);
    job_append(line, &n, sizeof line, ".");
    job_notice(time, line);
}

static void gas_pick(uint32_t time)
{
    uint32_t r = gas_rand(1000 + GAS_OWN_WEIGHT);
    unsigned i = 0;
    while (i + 1u < GAS_CARS && r >= gas_cars[i].weight) r -= gas_cars[i++].weight;
    const GasCar *c = &gas_cars[i];
    if (!CALL(CN_MODEL_VALID, c->model)) c = &gas_cars[GAS_CARS - 24u];  // el Ingot
    gas.car_model = c->model;
    gas.kind = c->kind;
    const unsigned d = c->driver == GD_TOWN ? 1u + gas_rand(5) : c->driver;
    gas.driver_model = CALL(CN_MODEL_VALID, gas_drivers[d]) ? gas_drivers[d] : gas_drivers[GD_TRANSPORT];
    // De dónde sale: una de 8 direcciones, en la vía más cercana; que no te salga encima.
    static const int8_t dir[8][2] = {{10, 0}, {7, 7}, {0, 10}, {-7, 7}, {-10, 0}, {-7, -7}, {0, -10}, {7, -7}};
    const int32_t far = gas.kind == GK_SLOW ? GAS_SLOW_SPAWN_M : GAS_SPAWN_M;
    const unsigned first = gas_rand(8);
    for (unsigned k = 0; k < 8; ++k) {
        const unsigned j = (first + k) % 8u;
        pas_road(gas.at[0] + dir[j][0] * far / 10, gas.at[1] + dir[j][1] * far / 10, gas.at[2], gas.spawn,
                 &gas.spawn_heading);
        if (job_meters(gas.spawn[0], gas.spawn[1], gas.at[0], gas.at[1]) >= 40u) break;
    }
    CALL(CN_REQUEST_MODEL, gas.car_model);
    CALL(CN_REQUEST_MODEL, gas.driver_model);
    gas.step = GS_LOADING;
    gas.since = time;
    ++gas.number;
}

static bool gas_spawn(uint32_t time)
{
    gas.car = CALL(CN_CREATE_CAR, gas.car_model, fuel_int_f(gas.spawn[0]), fuel_int_f(gas.spawn[1]),
                   fuel_int_f(gas.spawn[2] + 1), gas.spawn_heading, 0, 0);
    if (gas.car) {
        CALL(CN_PLACE_CAR, gas.car);
        gas.driver = CALL(PN_CREATE_PED, 4, gas.driver_model, fuel_int_f(gas.spawn[0]), fuel_int_f(gas.spawn[1]),
                          fuel_int_f(gas.spawn[2] + 3), gas.spawn_heading, 0, 0);
    }
    CALL(CN_RELEASE_MODEL, gas.car_model);
    CALL(CN_RELEASE_MODEL, gas.driver_model);
    if (!gas.car || !gas.driver) return false;
    CALL(PN_WARP, gas.driver, gas.car, UINT32_MAX);
    CALL(PN_CALM, gas.driver, 1);
    CALL(PN_KEEP_TASK, gas.driver, 1);
    CALL(PN_ABILITY, gas.driver, bits(1.0f));
    CALL(PN_AGGRESSIVE, gas.driver, 0);
    CALL(CN_ENGINE_ON, gas.car, 1, 1);
    gas.blip = CALL(CN_BLIP_ENTITY, gas.car);
    if (gas.blip) CALL(CN_BLIP_COLOUR, gas.blip, JOB_BLIP_BLUE);
    gas.gear = 0;
    gas.moved = false;
    gas_drive(time);
    return true;
}

/* Lo que pide. Diésel: el doble. Motos: tanque chiquito. */
static void gas_order(void)
{
    gas.full = gas_rand(100) < 40u;
    gas.poured_c = gas.acc = 0;
    gas.auto_fill = false;
    if (gas.full) {
        uint32_t c = (30u + gas_rand(61)) * (gas_diesel() ? 200u : 100u);  // le falta del 30 al 90 %
        if (gas.kind == GK_MOTO) c /= 3u;
        gas.full_c = c + gas_rand(100);  // con centavos: no se sabe cuánto es hasta el clic
    } else if (gas.kind == GK_MOTO) {
        gas.ask_c = (5u + gas_rand(16)) * 100u;
    } else if (gas_diesel()) {
        gas.ask_c = (20u + 10u * gas_rand(11)) * 100u;
    } else {
        gas.ask_c = (10u + 5u * gas_rand(11)) * 100u;
    }
}

/* Centavos por segundo a fondo. */
static uint32_t gas_rate(void) { return gas.kind == GK_MOTO ? 300u : gas_diesel() ? 1000u : 500u; }

static void gas_finish(uint32_t time, uint32_t ped)
{
    uint32_t paid, tip;
    const char *how;
    if (gas.full) {
        paid = (gas.full_c + 50u) / 100u;
        tip = 2u + gas_rand(3);
        how = "¡Clic! Tanque lleno.";
    } else {
        const int32_t diff = (int32_t)gas.poured_c - (int32_t)gas.ask_c;
        const uint32_t off = (uint32_t)(diff < 0 ? -diff : diff);
        tip = off <= 25u ? 10u : off <= 100u ? 5u : 0u;
        paid = (diff > 0 ? gas.ask_c : gas.poured_c) / 100u;
        how = off <= 25u ? "¡Exacto!" : off <= 100u ? "Casi exacto." :
              diff > 0 ? "Te pasaste: solo pagó lo que pidió." : "Le echaste de menos y se quejó.";
    }
    const uint32_t pay = paid + tip;
    job_pay(ped, pay);
    gas.earned += pay;
    ++gas.served;
    static char line[120];
    unsigned n = 0;
    job_append(line, &n, sizeof line, how);
    job_append(line, &n, sizeof line, " +$");
    job_append_number(line, &n, sizeof line, pay);
    if (tip) {
        job_append(line, &n, sizeof line, " (propina $");
        job_append_number(line, &n, sizeof line, tip);
        job_append(line, &n, sizeof line, ")");
    }
    gas_next(time);
    job_notice(time, line);
}

/* ---------------------------------------------------------------- cada fotograma */

static void gas_start(uint32_t time, uint32_t pump)
{
    gas.pump = pump;
    int32_t p[3];
    pas_position(pump, p);
    gas.at[0] = (int16_t)p[0];
    gas.at[1] = (int16_t)p[1];
    gas.at[2] = (int16_t)p[2];
    gas.seed ^= time * 2654435761u + 1u;
    gas.number = gas.served = gas.lost = 0;
    gas.earned = 0;
    gas.step = GS_WAIT_NEXT;
    gas.next_at = time + GAS_FIRST_MS;
    CALL(FN_REQUEST_DICT, FUEL_PTR(fuel_dict));
    CALL(FN_REQUEST_MODEL, FUEL_NOZZLE);
    gas.anim_asked = true;
    job_notice(time, "Turno de gasolinero: vienen 8 clientes a este surtidor. Deja tu carro a más de " GAS_CAR_TEXT " m.");
}

/* trigger: RT (0 a 255). active: sin menús abiertos. */
static void gas_tick(uint32_t time, uint32_t ped, uint32_t car, uint16_t buttons, unsigned trigger, bool active,
                     bool paused)
{
    if (!gas.verified || !pas.verified) return;
    if (gas.step != GS_OFF && (paused || !ped || CALL(CN_PED_DEAD, ped, 1))) { gas_end(time, NULL); return; }
    const uint16_t pressed = buttons & (uint16_t)~gas.prev_buttons;
    gas.prev_buttons = buttons;
    if (!ped) return;
    const bool on_foot = !car && CALL(FN_ON_FOOT, ped);

    // Cruceta izquierda sostenida 1 s junto al surtidor: empezar o acabar el turno.
    bool held = false;
    if (active && on_foot && (buttons & INPUT_GAMEPAD_DPAD_LEFT) && gas.step != GS_FILLING) {
        if (!gas.hold_since) gas.hold_since = time ? time : 1;
        if (time - gas.hold_since >= GAS_START_HOLD_MS && gas.hold_since != 1u) {
            held = true;
            gas.hold_since = 1;  // hasta que suelte
        }
    } else {
        gas.hold_since = 0;
    }

    if (gas.step == GS_OFF) {
        if (!held) return;
        // Ni trabajo, ni SITP, ni tu carro junto al surtidor (la cruceta izquierda sería del radiador o del taller).
        if (job.active || pas.step != PS_IDLE || fuel.stage != FUEL_IDLE || mech.near_car || mech.menu) return;
        const uint32_t pump = gas_find_pump(ped);
        if (!pump) return;
        if (fuel.near_car) { job_notice(time, "Para trabajar de gasolinero, deja tu carro a más de " GAS_CAR_TEXT " m del surtidor."); return; }
        gas_start(time, pump);
        return;
    }
    if (held) { gas_end(time, "Turno terminado."); return; }
    if (gas_meters_to_pump(ped) > GAS_FAR_M) { gas_end(time, "Te fuiste de la gasolinera: turno terminado."); return; }

    // Con cliente: si se dañó, el conductor murió o se lo sacaron del puesto, ese cliente se pierde.
    if (gas.step >= GS_COMING &&
        (!CALL(CN_EXISTS, gas.car) || CALL(CN_ENTITY_DEAD, gas.car) || !CALL(CN_EXISTS, gas.driver) ||
         CALL(CN_PED_DEAD, gas.driver, 1) || !GAS_DRIVER_OK(time, ped))) {
        gas_lost(time, "Al cliente le pasó algo y se fue.");
        return;
    }
    // Junto al surtidor, RT es de la manguera: no dispara ni pega.
    const bool at_pump = on_foot && GAS_AT_PUMP(ped);
    if (at_pump && (gas.step == GS_WAITING || gas.step == GS_FILLING)) {
        static const uint16_t quiet[] = {GAS_QUIET};
        for (unsigned i = 0; i < sizeof quiet / sizeof *quiet; ++i) CALL(CN_DISABLE_CONTROL, 0, quiet[i], 1);
    }

    switch (gas.step) {
    case GS_WAIT_NEXT:
        if ((int32_t)(time - gas.next_at) < 0) break;
        if (gas.number >= GAS_CUSTOMERS) { gas_end(time, "¡Turno completo!"); return; }
        gas_pick(time);
        break;

    case GS_LOADING:
        if (!CALL(CN_MODEL_LOADED, gas.car_model) || !CALL(CN_MODEL_LOADED, gas.driver_model)) {
            if (time - gas.since > GAS_LOAD_MS) gas_lost(time, "El cliente no cargó.");
            break;
        }
        gas.step = GS_COMING;  // de aquí en adelante los modelos ya se soltaron
        gas.since = time;
        if (!gas_spawn(time)) { gas_lost(time, "No se pudo poner al cliente."); break; }
        job_notice(time, "Viene un cliente.");
        break;

    case GS_COMING: {
        if (!job_still(gas.car)) gas.last_move = time;
        const uint8_t gear = job_entity_at(gas.car, gas.at, 25) ? 2 : job_entity_at(gas.car, gas.at, 60) ? 1 : 0;
        if (gear > gas.gear) { gas.gear = gear; gas_drive(time); }
        const int near = gas.kind == GK_BIG || gas.kind == GK_SLOW ? 12 : 9;
        const bool there = job_entity_at(gas.car, gas.at, near) ||
                           (job_entity_at(gas.car, gas.at, 20) && time - gas.last_move > 2000u);
        if (there) {
            CALL(PN_CLEAR_TASKS, gas.driver);
            CALL(PN_HALT, gas.car, bits(3.0f), 3, 0);
            CALL(CN_ENGINE_ON, gas.car, 0, 1);
            gas_blip_clear();
            gas_order();
            gas.step = GS_WAITING;
            gas.since = time;
            gas.help_at = time;
            gas.told = false;
            break;
        }
        const uint32_t stuck = time - gas.last_move;
        if (stuck > GAS_STUCK_MS && !gas.moved && !job_entity_at(gas.car, gas.at, 40)) {
            // Varado lejos: se le pone en la vía junto a la gasolinera y se le repite la orden (una sola vez).
            int16_t road[3];
            pas_road(gas.at[0], gas.at[1], gas.at[2], road, NULL);
            CALL(GN_SET_COORDS, gas.car, fuel_int_f(road[0]), fuel_int_f(road[1]), fuel_int_f(road[2] + 1), 0, 0, 0, 1);
            CALL(CN_PLACE_CAR, gas.car);
            gas.moved = true;
            gas_drive(time);
            break;
        }
        if (time - gas.since > GAS_COME_MS || stuck > GAS_GIVE_UP_MS) { gas_lost(time, "El cliente no encontró la entrada y se fue."); break; }
        if (stuck > GAS_STUCK_MS / 2u && time - gas.last_order > GAS_STUCK_MS / 2u) gas_drive(time);
        break;
    }

    case GS_WAITING: {
        CALL(PN_HALT, gas.car, bits(3.0f), 1, 0);  // que no arranque mientras tanto
        if (time - gas.since > GAS_PATIENCE_MS) { gas_lost(time, "El cliente se cansó de esperar y se fue."); break; }
        if (!at_pump) break;
        if ((int32_t)(time - gas.help_at) >= 0) {
            static char line[96];
            unsigned n = 0;
            if (gas.full) job_append(line, &n, sizeof line, "Cliente: «Lleno, por favor.»");
            else {
                job_append(line, &n, sizeof line, "Cliente: «Póngame ");
                job_append(line, &n, sizeof line, "$");
                job_append_number(line, &n, sizeof line, gas.ask_c / 100u);
                job_append(line, &n, sizeof line, ".»");
            }
            job_append(line, &n, sizeof line, gas.poured_c ? "~n~Cruceta derecha: seguir echando" : "~n~Cruceta derecha: agarrar la manguera");
            pas_help(line, !gas.told);
            gas.told = true;
            gas.help_at = time + 3000u;
        }
        if (pressed & INPUT_GAMEPAD_DPAD_RIGHT) {
            uint32_t p[3] = {0};
            fuel_position(ped, p);
            gas.fill_at[0] = fuel_fixed(p[0]);
            gas.fill_at[1] = fuel_fixed(p[1]);
            gas_anim_start(ped);
            gas.step = GS_FILLING;
            gas.since = time;  // la paciencia vuelve a contar si suelta la manguera
            gas.help_at = time;
            gas.told = false;
            gas.fill_tick = time;
        }
        break;
    }

    case GS_FILLING: {
        CALL(PN_HALT, gas.car, bits(3.0f), 1, 0);
        uint32_t p[3] = {0};
        fuel_position(ped, p);
        const int32_t dx = fuel_fixed(p[0]) - gas.fill_at[0], dy = fuel_fixed(p[1]) - gas.fill_at[1];
        if (!on_foot || dx < -32 || dx > 32 || dy < -32 || dy > 32) {  // se movió más de 2 m
            gas_anim_stop();
            gas.step = GS_WAITING;
            gas.since = time;
            gas.help_at = time;
            job_notice(time, "Soltaste la manguera.");
            break;
        }
        uint32_t dt = time - gas.fill_tick;
        gas.fill_tick = time;
        if (dt > 100u) dt = 100u;
        uint32_t rate = 0;
        if (gas.full) {
            if (trigger > 60u) gas.auto_fill = true;
            if (gas.auto_fill) rate = gas_rate();
        } else if (trigger > 30u) {
            rate = gas_rate() * (trigger - 30u) / 225u;
        }
        gas.acc += rate * dt;
        gas.poured_c += gas.acc / 1000u;
        gas.acc %= 1000u;
        if (gas.full) {
            if (gas.poured_c >= gas.full_c) {
                gas.poured_c = gas.full_c;
                gas_finish(time, ped);
                break;
            }
        } else {
            if (gas.poured_c > gas.ask_c * 2u) gas.poured_c = gas.ask_c * 2u;
            if ((pressed & INPUT_GAMEPAD_DPAD_RIGHT) && gas.poured_c) { gas_finish(time, ped); break; }
        }
        if ((int32_t)(time - gas.help_at) >= 0) {
            pas_help(gas.full ? (gas.auto_fill ? "Echando... la pistola para sola." : "Toca RT: echar hasta el clic")
                              : "RT: echar (a medias, más despacio)~n~Cruceta derecha: colgar la manguera",
                     false);
            gas.help_at = time + 3000u;
        }
        break;
    }

    default:
        break;
    }
}

/* Cuadro encima del minimapa (el mismo sitio de los otros trabajos) y la barra con la rayita. */
static void gas_draw_hud(uint32_t time)
{
    (void)time;
    if (!gas_active() || job.active) return;
    char top[64], bottom[64];
    unsigned nt = 0, nb = 0;
    top[0] = bottom[0] = 0;
    job_append(top, &nt, 64, "Gasolinero  cliente ");
    job_append_number(top, &nt, 64, gas.number ? gas.number : 1u);
    job_append(top, &nt, 64, "/8   $");
    job_append_number(top, &nt, 64, gas.earned);
    switch (gas.step) {
    case GS_WAIT_NEXT: job_append(bottom, &nb, 64, "Esperando al próximo cliente..."); break;
    case GS_LOADING:
    case GS_COMING: job_append(bottom, &nb, 64, "Viene un cliente..."); break;
    case GS_WAITING:
        job_append(bottom, &nb, 64, gas.full ? "Pide: lleno" : "Pide: ");
        if (!gas.full) gas_money(bottom, &nb, 64, gas.ask_c);
        job_append(bottom, &nb, 64, "   se va en ");
        job_append_number(bottom, &nb, 64, (GAS_PATIENCE_MS - (time - gas.since) + 999u) / 1000u);
        job_append(bottom, &nb, 64, " s");
        break;
    case GS_FILLING:
        gas_money(bottom, &nb, 64, gas.poured_c);
        if (gas.full) job_append(bottom, &nb, 64, "   (lleno)");
        else {
            job_append(bottom, &nb, 64, "  de  ");
            gas_money(bottom, &nb, 64, gas.ask_c);
        }
        break;
    default: break;
    }
    job_box(bits(.13f), bits(.715f), bits(.24f), bits(.064f), 0, 0, 0, 170);
    job_text(bits(.016f), bits(.687f), bits(.32f), top, 241, 247, 255);
    job_text(bits(.016f), bits(.715f), bits(.30f), bottom, 114, 219, 255);
    if (gas.step != GS_FILLING || gas.full) return;
    // Barra: va de 0 a 1,5 veces lo pedido; la rayita (lo pedido) queda a dos tercios.
    const uint32_t scale = gas.ask_c * 3u / 2u;
    uint32_t w = scale ? 2400u * (gas.poured_c < scale ? gas.poured_c : scale) / scale : 0;  // diezmilésimas
    job_box(bits(.13f), bits(.668f), bits(.24f), bits(.020f), 0, 0, 0, 200);
    if (w) {
        const bool over = gas.poured_c > gas.ask_c + 25u;
        job_box(metro_ratio_bits(100u + w / 2u, 10000u), bits(.668f), metro_ratio_bits(w, 10000u), bits(.014f),
                over ? 230 : 120, over ? 90 : 230, over ? 90 : 140, 255);
    }
    job_box(bits(.170f), bits(.668f), bits(.003f), bits(.030f), 255, 255, 255, 255);
}

static void gas_reset(void)
{
    // Al cambiar de título los números de entidad ya no valen: no se suelta nada, se olvida.
    const bool verified = gas.verified;
    const uint32_t seed = gas.seed;
    for (unsigned i = 0; i < sizeof gas; ++i) ((unsigned char *)&gas)[i] = 0;
    gas.verified = verified;
    gas.seed = seed;
}
