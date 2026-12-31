/*
 * Camello 360 V1.8: el SITP de pasajero (prueba).
 *
 * A pie en un paradero de las rutas de bus (los mismos sitios de jobs.h), sin carros pegados: Y sostenida 1 s llama
 * el SITP. Sale unas cuadras atrás, en la vía que viene del paradero anterior de la ruta, con un conductor del juego,
 * y viene hasta el paradero. Ahí para y abre las puertas: Y sostenida medio segundo junto al bus te sube de pasajero
 * y te cobra el pasaje ($25). El conductor no se toca: mientras estás junto al bus, Y es de Camello.
 * Con el pasajero adentro sigue la ruta paradero por paradero (al llegar a la terminal da la vuelta): en cada uno para
 * y abre unos segundos; te bajas con Y, como siempre. Si te bajas, si lo dejas plantado o si se vara, el bus sigue
 * solo y el juego lo borra cuando ya no lo ves.
 *
 * Todavía no: el modo malandro, el pasajero que ya va en un SITP del tráfico ni el metro de pasajero.
 * Sin coma flotante en tiempo de ejecución, como el resto (bits() solo con constantes).
 */

#define PAS_NATIVES(X) \
    X(PN_CREATE_PED, 0x82dae978, 0x3666d8c1)  /* CREATE_PED (el mismo con el que el LSZ crea a Chop) */ \
    X(PN_WARP, 0x82de6990, 0xf0bc2d49)        /* SET_PED_INTO_VEHICLE (el mismo del metro) */ \
    X(PN_DRIVE_TO, 0x82e0e0f8, 0x637e7b9a)    /* TASK_VEHICLE_DRIVE_TO_COORD_LONGRANGE */ \
    X(PN_CALM, 0x82dfeb50, 0xc128253b)        /* SET_BLOCKING_OF_NON_TEMPORARY_EVENTS */ \
    X(PN_KEEP_TASK, 0x82dd3428, 0x2fd1c98a)   /* SET_PED_KEEP_TASK */ \
    X(PN_NO_DRAG, 0x82dd17f8, 0x236415a9)     /* SET_PED_CAN_BE_DRAGGED_OUT */ \
    X(PN_ABILITY, 0x82dd40f0, 0xd124830d)     /* SET_DRIVER_ABILITY */ \
    X(PN_HALT, 0x82df48f8, 0x570398dd)        /* BRING_VEHICLE_TO_HALT */ \
    X(PN_PED_IN_CAR, 0x82dd1258, 0xf663ad25)  /* IS_PED_IN_VEHICLE */ \
    X(PN_AGGRESSIVE, 0x82dd4100, 0xa43eef28)  /* SET_DRIVER_AGGRESSIVENESS */ \
    X(PN_CLEAR_TASKS, 0x82de6500, 0x6b24257f) /* CLEAR_PED_TASKS (el conductor se queda sentado, sin orden) */

#define PAS_ADDRESS(name, address, hash) static const uint32_t name = address;
PAS_NATIVES(PAS_ADDRESS)
#undef PAS_ADDRESS

#ifndef PAS_BOARD_TAP                         // opcional: botones con los que un toque junto al bus basta para subirse
#define PAS_BOARD_TAP 0
#endif
#ifndef PAS_BOARD_HOLD_MS                     // cuánto sostener Y junto al bus para subirse
#define PAS_BOARD_HOLD_MS 500
#endif
#ifndef PAS_BUS_MODEL
#define PAS_BUS_MODEL UINT32_C(0x4C80EB0E)     // airbus: el que tu mod cambia por el SITP
#endif
#define PAS_DRIVER_MODEL UINT32_C(0x1880ED06)  // s_m_m_gentransport: el conductor de transporte del juego

enum {
    PAS_FARE = 25,
    PAS_STOP_M = 35,          // a menos de esto del sitio del paradero
    PAS_CLEAR_M = 8,          // sin carros a menos de esto (si no, Y es para subirse a ese carro)
    PAS_CALL_MS = 1000,       // Y sostenida para llamar
    PAS_BOARD_MS = PAS_BOARD_HOLD_MS,  // Y sostenida junto al bus para subirse
    PAS_BOARD_NEAR_M = 9,     // junto al bus
    PAS_GUARD_M = 15,         // a menos de esto del bus, el Y del juego queda apagado (no saca al conductor)
    PAS_SPAWN_M = 250,        // cuántos metros atrás sale el bus
    PAS_LOAD_MS = 10000,      // tiempo para cargar los modelos
    PAS_COME_MS = 180000,     // tiempo para que llegue
    PAS_WAIT_MS = 15000,      // cuánto te espera en el paradero si te alejas a más de 30 m
    PAS_WAIT_MAX_MS = 30000,  // cuánto te espera en total aunque estés cerca (prueba 5: antes era para siempre)
    PAS_LEAVE_WARN_MS = 10000, // aviso «sale en 10 s»
    PAS_DOORS_MS = 7000,      // cuánto para en cada paradero con el pasajero adentro
    PAS_ENTER_MS = 7000,      // si no logra subirse caminando, se le sienta directo
    PAS_STUCK_MS = 15000,     // sin moverse: se le repite la orden
    PAS_GIVE_UP_MS = 90000,   // varado del todo
    PAS_SPEED = 0x41200000,   // 10 m/s (36 km/h), en bits: con física tipo GTA IV frena mucho más largo
    PAS_STYLE = 786603,       // manejo normal: para en semáforos y por los carros
};

enum PasStep { PS_IDLE, PS_LOADING, PS_COMING, PS_WAITING, PS_ENTERING, PS_RIDING, PS_STOPPED };

static struct {
    bool verified;
    enum PasStep step;
    uint32_t bus, driver, blip;
    uint8_t route, k, place;          // ruta, posición en el sentido en que va, sitio del paradero
    bool reverse, at_stop_told;
    uint8_t gear;                     // 0 normal, 1 despacio (150 m antes), 2 llegando (50 m antes)
    int16_t stop[3];                  // el punto de la vía donde para
    uint32_t since, y_since, last_move, last_order, help_at, paid_at, arrived_at;
    bool leave_told;
    int16_t spawn[3];
    uint32_t spawn_heading;
    const char *notice;
} pas;

static void pas_check_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
    pas.verified = true;
#define PAS_CHECK(name, address, hash) if (!exact_code(name, hash)) pas.verified = false;
    PAS_NATIVES(PAS_CHECK)
#undef PAS_CHECK
}

static bool pas_owns(uint32_t car) { return car && pas.step != PS_IDLE && car == pas.bus; }

static void pas_help(const char *text, bool beep)
{
    CALL(CN_HELP_BEGIN, (uintptr_t)"STRING");
    CALL(CN_TEXT_ADD, (uintptr_t)text);
    CALL(CN_HELP_END, 0, 0, beep ? 1u : 0u, UINT32_MAX);
}

static void pas_position(uint32_t entity, int32_t at[3])
{
    uint32_t raw[3];
    fuel_position(entity, raw);
    for (unsigned i = 0; i < 3; ++i) at[i] = fuel_fixed(raw[i]) / 16;
}

/* El sitio de paradero más cercano a menos de PAS_STOP_M, o -1. */
static int pas_nearest_place(const int32_t at[3])
{
    int best = -1;
    uint32_t best_d = PAS_STOP_M + 1u;
    for (unsigned r = 0; r < JOB_ROUTES; ++r)
        for (unsigned i = 0; i < job_routes[r].count; ++i) {
            const unsigned p = job_routes[r].stops[i];
            if (job_beyond(at[0], at[1], job_places[p].x, job_places[p].y, PAS_STOP_M)) continue;
            const uint32_t d = job_meters(at[0], at[1], job_places[p].x, job_places[p].y);
            if (d < best_d) { best_d = d; best = (int)p; }
        }
    return best;
}

/* La primera ruta que pasa por el sitio; va hacia adelante si hay paradero después, si no de vuelta. */
static bool pas_pick_route(unsigned place)
{
    for (unsigned r = 0; r < JOB_ROUTES; ++r)
        for (unsigned i = 0; i < job_routes[r].count; ++i) {
            if (job_routes[r].stops[i] != place) continue;
            pas.route = (uint8_t)r;
            pas.reverse = i + 1u >= job_routes[r].count;
            pas.k = (uint8_t)(pas.reverse ? job_routes[r].count - 1u - i : i);
            return true;
        }
    return false;
}

/* El punto de la vía más cercano a (x, y, z); si no hay, el mismo punto. */
static void pas_road(int32_t x, int32_t y, int32_t z, int16_t out[3], uint32_t *heading)
{
    uint32_t node[4] = {0}, h = 0;
    if (CALL(CN_ROAD_NODE, fuel_int_f(x), fuel_int_f(y), fuel_int_f(z), (uintptr_t)node, (uintptr_t)&h, 1,
             bits(3.0f), 0)) {
        x = fuel_fixed(node[0]) / 16;
        y = fuel_fixed(node[1]) / 16;
        z = fuel_fixed(node[2]) / 16;
    }
    out[0] = (int16_t)x;
    out[1] = (int16_t)y;
    out[2] = (int16_t)z;
    if (heading) *heading = h;
}

static void pas_set_stop(unsigned place)
{
    pas.place = (uint8_t)place;
    pas.gear = 0;
    pas_road(job_places[place].x, job_places[place].y, job_places[place].z, pas.stop, NULL);
    if (job_meters(pas.stop[0], pas.stop[1], job_places[place].x, job_places[place].y) > 80u) {
        pas.stop[0] = job_places[place].x;  // el nodo quedó lejos: el sitio tal cual
        pas.stop[1] = job_places[place].y;
        pas.stop[2] = job_places[place].z;
    }
}

static void pas_blip_clear(void)
{
    if (pas.blip && CALL(CN_BLIP_EXISTS, pas.blip)) CALL(CN_BLIP_REMOVE, (uintptr_t)&pas.blip);
    pas.blip = 0;
}

/* Llegando al paradero baja la velocidad con tiempo: los conductores del juego frenan tarde (y en bajada, peor). */
static const uint32_t pas_gear_speed[3] = {PAS_SPEED, 0x40C00000u /* 6 m/s, 22 km/h */, 0x40400000u /* 3 m/s, 11 km/h */};

static void pas_drive(uint32_t time)
{
    CALL(PN_DRIVE_TO, pas.driver, pas.bus, fuel_int_f(pas.stop[0]), fuel_int_f(pas.stop[1]), fuel_int_f(pas.stop[2]),
         pas_gear_speed[pas.gear], PAS_STYLE, bits(4.0f));
    pas.last_order = time;
    pas.last_move = time;
}

static void pas_doors(bool open)
{
    if (open) for (unsigned d = 0; d < 4; ++d) CALL(CN_DOOR_OPEN, pas.bus, d, 0, 0);
    else CALL(CN_DOORS_SHUT, pas.bus, 0);
}

/* Se suelta todo: el conductor sigue a donde iba y el juego borra bus y conductor cuando ya no los ves. */
static void pas_release(void)
{
    pas_blip_clear();
    if (pas.step == PS_LOADING) {
        CALL(CN_RELEASE_MODEL, PAS_BUS_MODEL);
        CALL(CN_RELEASE_MODEL, PAS_DRIVER_MODEL);
    }
    if (pas.bus && CALL(CN_EXISTS, pas.bus)) {
        CALL(CN_DOORS_SHUT, pas.bus, 0);
        if (pas.driver && CALL(CN_EXISTS, pas.driver) && !CALL(CN_PED_DEAD, pas.driver, 1)) {
            CALL(PN_KEEP_TASK, pas.driver, 1);
            CALL(PN_DRIVE_TO, pas.driver, pas.bus, fuel_int_f(pas.stop[0] + 400), fuel_int_f(pas.stop[1]),
                 fuel_int_f(pas.stop[2]), PAS_SPEED, PAS_STYLE, bits(10.0f));
        }
        CALL(CN_RELEASE_CAR, (uintptr_t)&pas.bus);
    }
    if (pas.driver && CALL(CN_EXISTS, pas.driver)) CALL(CN_RELEASE_CAR, (uintptr_t)&pas.driver);  // misma función
    pas.bus = pas.driver = 0;
    pas.step = PS_IDLE;
}

static void pas_end(uint32_t time, const char *why)
{
    pas_release();
    if (why) job_notice(time, why);
}

/* ---------------------------------------------------------------- llamar el bus */

static void pas_call(uint32_t time, unsigned place)
{
    if (!pas_pick_route(place)) return;
    pas_set_stop(place);
    // De dónde viene: hacia el paradero anterior de la ruta (o el siguiente, si es el primero).
    const JobRoute *r = &job_routes[pas.route];
    const unsigned from_k = pas.k ? pas.k - 1u : pas.k + 1u;
    const JobPlace *from = &job_places[job_route_stop(r, from_k < r->count ? from_k : 0, pas.reverse)];
    int32_t dx = from->x - pas.stop[0], dy = from->y - pas.stop[1];
    uint32_t len = job_meters(from->x, from->y, pas.stop[0], pas.stop[1]);
    if (len < 40u) { dx = PAS_SPAWN_M; dy = 0; len = PAS_SPAWN_M; }  // el mismo sitio (ruta circular): cualquiera
    if (len > PAS_SPAWN_M) {
        dx = dx * PAS_SPAWN_M / (int32_t)len;
        dy = dy * PAS_SPAWN_M / (int32_t)len;
    }
    pas_road(pas.stop[0] + dx, pas.stop[1] + dy, pas.stop[2], pas.spawn, &pas.spawn_heading);
    if (!CALL(CN_MODEL_VALID, PAS_BUS_MODEL) || !CALL(CN_MODEL_VALID, PAS_DRIVER_MODEL)) {
        job_notice(time, "No se encontró el modelo del SITP o del conductor.");
        return;
    }
    CALL(CN_REQUEST_MODEL, PAS_BUS_MODEL);
    CALL(CN_REQUEST_MODEL, PAS_DRIVER_MODEL);
    pas.step = PS_LOADING;
    pas.since = time;
    pas.paid_at = 0;
    static char line[72];
    unsigned n = 0;
    job_append(line, &n, sizeof line, "Llamaste el SITP (");
    job_append(line, &n, sizeof line, r->name);
    job_append(line, &n, sizeof line, "). Espéralo aquí.");
    job_notice(time, line);
}

static bool pas_spawn(uint32_t time)
{
    pas.bus = CALL(CN_CREATE_CAR, PAS_BUS_MODEL, fuel_int_f(pas.spawn[0]), fuel_int_f(pas.spawn[1]),
                   fuel_int_f(pas.spawn[2] + 1), pas.spawn_heading, 0, 0);
    if (pas.bus) {
        CALL(CN_PLACE_CAR, pas.bus);
        pas.driver = CALL(PN_CREATE_PED, 4, PAS_DRIVER_MODEL, fuel_int_f(pas.spawn[0]), fuel_int_f(pas.spawn[1]),
                          fuel_int_f(pas.spawn[2] + 3), pas.spawn_heading, 0, 0);
    }
    CALL(CN_RELEASE_MODEL, PAS_BUS_MODEL);
    CALL(CN_RELEASE_MODEL, PAS_DRIVER_MODEL);
    if (!pas.bus || !pas.driver) return false;
    CALL(PN_WARP, pas.driver, pas.bus, UINT32_MAX);  // al volante
    CALL(PN_CALM, pas.driver, 1);      // no se asusta ni se baja por cualquier cosa
    CALL(PN_KEEP_TASK, pas.driver, 1);
    CALL(PN_NO_DRAG, pas.driver, 0);   // nadie lo saca del puesto
    CALL(PN_ABILITY, pas.driver, bits(1.0f));
    CALL(PN_AGGRESSIVE, pas.driver, 0);  // nada de afanes
    CALL(CN_ENGINE_ON, pas.bus, 1, 1);
    pas.blip = CALL(CN_BLIP_ENTITY, pas.bus);
    if (pas.blip) CALL(CN_BLIP_COLOUR, pas.blip, JOB_BLIP_BLUE);
    pas_drive(time);
    return true;
}

/* ---------------------------------------------------------------- cobrar */

static bool pas_charge(uint32_t ped)
{
    const uint32_t stat = fuel_cash_stat(ped);
    const int32_t cash = fuel_read_cash(stat);
    if (stat && cash >= 0 && cash < PAS_FARE) return false;
    if (stat && cash >= 0) CALL(CN_STAT_SET, stat, (uint32_t)(cash - PAS_FARE), 1);
    return true;
}

/* ---------------------------------------------------------------- cada fotograma */

static void pas_next_stop(void)
{
    const JobRoute *r = &job_routes[pas.route];
    if (pas.k + 1u >= r->count) {  // terminal: da la vuelta
        pas.reverse = !pas.reverse;
        pas.k = (uint8_t)(r->count - 1u - pas.k);
    }
    ++pas.k;
    pas_set_stop(job_route_stop(r, pas.k, pas.reverse));
}

/* Quieto (menos de 1,5 m/s) cuenta como varado si pasa mucho rato lejos del paradero. */
static bool pas_driving_tick(uint32_t time)
{
    if (!job_still(pas.bus)) pas.last_move = time;
    if (time - pas.last_move > PAS_GIVE_UP_MS) return false;
    const uint8_t gear = job_entity_at(pas.bus, pas.stop, 50) ? 2 : job_entity_at(pas.bus, pas.stop, 150) ? 1 : 0;
    if (gear > pas.gear) {
        pas.gear = gear;
        pas_drive(time);
        return true;
    }
    if (time - pas.last_move > PAS_STUCK_MS && time - pas.last_order > PAS_STUCK_MS) pas_drive(time);
    return true;
}

static bool pas_arrived(void)
{
    return job_entity_at(pas.bus, pas.stop, 12) || (job_entity_at(pas.bus, pas.stop, 22) && job_still(pas.bus));
}

static void pas_halt(uint32_t time)
{
    // Prueba 4: se le quita la orden de manejar. Antes la seguía teniendo y, al acabarse el frenazo, arrancaba
    // otra vez a buscar el punto exacto del paradero (justo cuando ibas llegando).
    CALL(PN_CLEAR_TASKS, pas.driver);
    CALL(PN_HALT, pas.bus, bits(3.0f), 3, 0);
    pas_doors(true);
    pas.since = time;
}

static void pas_tick(uint32_t time, uint32_t ped, uint32_t car, uint16_t buttons, uint16_t pressed, bool free_play)
{
    if (!pas.verified || !ped) return;
    if (pas.step != PS_IDLE && CALL(CN_PED_DEAD, ped, 1)) { pas_release(); return; }

    int32_t at[3];
    pas_position(ped, at);

    if (pas.step == PS_IDLE) {
        // A pie, en un paradero, sin carros pegados y sin trabajo: Y sostenida 1 s llama el bus.
        if (car || !free_play || job.active || !job_still(ped)) { pas.y_since = 0; return; }
        const int place = pas_nearest_place(at);
        if (place < 0) { pas.y_since = 0; pas.at_stop_told = false; return; }
        if (CALL(CN_NEAR_CAR, fuel_int_f(at[0]), fuel_int_f(at[1]), fuel_int_f(at[2]), bits(8.0f), 0, 70)) {
            pas.y_since = 0;
            return;
        }
        if (!pas.at_stop_told || (int32_t)(time - pas.help_at) >= 0) {
            static char line[72];
            unsigned n = 0;
            job_append(line, &n, sizeof line, "Paradero ");
            job_append(line, &n, sizeof line, job_places[place].name);
            job_append(line, &n, sizeof line, ". Mantén Y: llamar el SITP");
            pas_help(line, !pas.at_stop_told);
            pas.at_stop_told = true;
            pas.help_at = time + 4000u;
        }
        if (!(buttons & INPUT_GAMEPAD_Y)) { pas.y_since = 0; return; }
        if (pressed & INPUT_GAMEPAD_Y) pas.y_since = time ? time : 1;
        if (pas.y_since && time - pas.y_since >= PAS_CALL_MS) {
            pas.y_since = 0;
            pas.at_stop_told = false;
            pas_call(time, (unsigned)place);
        }
        return;
    }

    if (pas.step == PS_LOADING) {
        if (!CALL(CN_MODEL_LOADED, PAS_BUS_MODEL) || !CALL(CN_MODEL_LOADED, PAS_DRIVER_MODEL)) {
            if (time - pas.since > PAS_LOAD_MS) pas_end(time, "El SITP no cargó. Intenta otra vez.");
            return;
        }
        pas.step = PS_COMING;  // pas_release ya no suelta los modelos: los suelta pas_spawn
        pas.since = time;
        if (!pas_spawn(time)) pas_end(time, "No se pudo poner el SITP. Intenta otra vez.");
        return;
    }

    // Con bus: si se dañó, el conductor murió o te subiste de conductor, Camello lo suelta.
    if (!CALL(CN_EXISTS, pas.bus) || CALL(CN_ENTITY_DEAD, pas.bus) || !CALL(CN_EXISTS, pas.driver) ||
        CALL(CN_PED_DEAD, pas.driver, 1)) {
        pas_end(time, "El SITP quedó fuera de servicio.");
        return;
    }
    if (CALL(CN_DRIVER, pas.bus, UINT32_MAX) != pas.driver) { pas_end(time, NULL); return; }
    const bool inside = car == pas.bus;
    // Junto al bus, Y es de Camello: el juego no saca al conductor.
    int32_t bus_at[3];
    pas_position(pas.bus, bus_at);
    const uint32_t bus_m = job_meters(at[0], at[1], bus_at[0], bus_at[1]);
    if (!car && bus_m <= PAS_GUARD_M) CALL(CN_DISABLE_CONTROL, 0, 23, 1);

    switch (pas.step) {
    case PS_COMING:
        if (job_meters(at[0], at[1], pas.stop[0], pas.stop[1]) > 300u) { pas_end(time, "Te fuiste del paradero: el SITP siguió de largo."); return; }
        if (time - pas.since > PAS_COME_MS || !pas_driving_tick(time)) { pas_end(time, "El SITP no pudo llegar. Llámalo otra vez."); return; }
        if (pas_arrived()) {
            pas_halt(time);
            pas.step = PS_WAITING;
            pas.arrived_at = time;
            pas.leave_told = false;
            pas_blip_clear();
            pas_help("Llegó el SITP. Mantén Y junto a la puerta: subirte ($25)", true);
            pas.help_at = time + 5000u;
        }
        break;

    case PS_WAITING:
    case PS_ENTERING: {
        if (inside) {  // ya adentro (caminando o sentado directo)
            pas_doors(false);
            pas_next_stop();
            pas.step = PS_RIDING;
            pas.since = time;
            pas_drive(time);
            static char line[72];
            unsigned n = 0;
            job_append(line, &n, sizeof line, "Siguiente paradero: ");
            job_append(line, &n, sizeof line, job_places[pas.place].name);
            job_notice(time, line);
            break;
        }
        CALL(PN_HALT, pas.bus, bits(3.0f), 1, 0);  // que no arranque mientras tanto
        if (pas.step == PS_ENTERING) {
            if (time - pas.paid_at > PAS_ENTER_MS) {
                if (bus_m <= PAS_GUARD_M) CALL(PN_WARP, ped, pas.bus, 0);  // no llegó caminando: se sienta directo
                else {  // se alejó: el pasaje ya está pago, lo sigue esperando
                    pas.step = PS_WAITING;
                    pas.since = time;
                }
            }
            break;
        }
        const uint32_t d = bus_m;
        if (d <= 30u) pas.since = time;  // estás cerca: no cuenta como dejarlo plantado
        if (time - pas.since > PAS_WAIT_MS || (!pas.paid_at && time - pas.arrived_at > PAS_WAIT_MAX_MS)) {
            pas_end(time, "El SITP se cansó de esperar y se fue.");
            return;
        }
        if (!pas.leave_told && !pas.paid_at && time - pas.arrived_at > PAS_WAIT_MAX_MS - PAS_LEAVE_WARN_MS) {
            pas.leave_told = true;
            pas_help("¡El SITP sale en 10 s! Mantén Y junto a la puerta: subirte ($25)", true);
            pas.help_at = time + 5000u;
        }
        if (d > PAS_BOARD_NEAR_M || car || !free_play) { pas.y_since = 0; break; }
        if ((int32_t)(time - pas.help_at) >= 0) {
            pas_help("Mantén Y: subirte al SITP ($25)", false);
            pas.help_at = time + 4000u;
        }
        const bool tap = (pressed & PAS_BOARD_TAP) != 0;
        if (!(buttons & INPUT_GAMEPAD_Y) && !tap) { pas.y_since = 0; break; }
        if (pressed & INPUT_GAMEPAD_Y) pas.y_since = time ? time : 1;
        if (tap || (pas.y_since && time - pas.y_since >= PAS_BOARD_MS)) {
            pas.y_since = 0;
            if (!pas.paid_at && !pas_charge(ped)) { job_notice(time, "No te alcanza para el pasaje ($25)."); break; }
            pas.paid_at = time;
            pas.step = PS_ENTERING;
            CALL(CN_ENTER_CAR, ped, pas.bus, PAS_ENTER_MS, 0, bits(2.0f), 1, 0);  // de pasajero (puesto 0)
            job_notice(time, "Pagaste $25. ¡Súbete!");
        }
        break;
    }

    case PS_RIDING:
        if (!inside) { pas_end(time, "Te bajaste del SITP."); return; }
        if (!pas_driving_tick(time)) { pas_end(time, "El SITP se varó. Bájate y llama otro."); return; }
        if (pas_arrived()) {
            pas_halt(time);
            pas.step = PS_STOPPED;
            gps_event(GPS_PARADA);
            pas_help("Paradero. Y: bajarte aquí", true);
        }
        break;

    case PS_STOPPED:
        if (!inside) { pas_end(time, "Te bajaste del SITP. ¡Buen viaje!"); return; }
        CALL(PN_HALT, pas.bus, bits(3.0f), 1, 0);
        if (time - pas.since >= PAS_DOORS_MS) {
            pas_doors(false);
            pas_next_stop();
            pas.step = PS_RIDING;
            pas_drive(time);
            static char line[72];
            unsigned n = 0;
            job_append(line, &n, sizeof line, "Siguiente paradero: ");
            job_append(line, &n, sizeof line, job_places[pas.place].name);
            job_notice(time, line);
        }
        break;

    default:
        break;
    }
}

/* Cuadro encima del minimapa mientras vas de pasajero (si no hay trabajo, que usa el mismo sitio). */
static void pas_draw_hud(uint32_t time)
{
    if (job.active || (pas.step != PS_RIDING && pas.step != PS_STOPPED && pas.step != PS_COMING)) return;
    char top[64], bottom[64];
    unsigned nt = 0, nb = 0;
    top[0] = bottom[0] = 0;
    job_append(top, &nt, 64, "SITP  ");
    job_append(top, &nt, 64, job_routes[pas.route].name);
    if (pas.step == PS_COMING) {
        job_append(bottom, &nb, 64, "Viene en camino...");
    } else if (pas.step == PS_STOPPED) {
        const uint32_t left = (PAS_DOORS_MS - (time - pas.since) + 999u) / 1000u;
        job_append(bottom, &nb, 64, "Y: bajarte. Arranca en ");
        job_append_number(bottom, &nb, 64, left);
        job_append(bottom, &nb, 64, " s");
    } else {
        job_append(bottom, &nb, 64, "Próximo: ");
        job_append(bottom, &nb, 64, job_places[pas.place].name);
    }
    job_box(bits(.13f), bits(.715f), bits(.24f), bits(.064f), 0, 0, 0, 170);
    job_text(bits(.016f), bits(.687f), bits(.32f), top, 241, 247, 255);
    job_text(bits(.016f), bits(.715f), bits(.30f), bottom, 114, 219, 255);
}

static void pas_reset(void)
{
    // Al cambiar de título los números de entidad ya no valen: no se suelta nada, se olvida.
    const bool verified = pas.verified;
    for (unsigned i = 0; i < sizeof pas; ++i) ((unsigned char *)&pas)[i] = 0;
    pas.verified = verified;
}
