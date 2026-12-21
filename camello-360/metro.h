/*
 * Camello 360 V1.6 (prueba): el metro.
 *
 * Menú rojo (B sostenida manejando cualquier vehículo) → «Metro (prueba)»: saca el metro de dos vagones en el andén
 * más cercano de las 10 estaciones y te monta en la cabina. Otra vez la misma fila (ya con metro): lo borra.
 * Manejando el metro:
 *   - RT acelera, LT frena (quieto: reversa). Sin gatillos sigue a la misma velocidad. Y: bajarte.
 *   - X (quieto): puertas con el método del propio juego. Cada vagón tiene un «paso» (m_TrainState, CTrain+0xB14):
 *       0 andando, 1 llegando, 2 abriendo puertas, 3 puertas abiertas (sube y baja gente), 4 cerrando, 5 arrancando.
 *     El metro normal se pone solo en 1 al llegar a un andén; aquí X lo pone en 2 con la función del juego que
 *     cambia el paso (0x82ea3ea0) y el juego hace lo demás: abre hacia el lado del andén, espera, cierra y arranca.
 *     X con las puertas abiertas (paso 3): cerrar ya.
 *   - Cruceta abajo: plan B, abrir/cerrar las puertas como las de un carro (SET_VEHICLE_DOOR_OPEN).
 * En pantalla sale lo que hace falta para saber si funciona: el paso, cuánto se abrieron las puertas y cuánta gente
 * va adentro.
 *
 * Direcciones del juego (TU0, sacadas del código del juego; se revisan con su huella antes de usarlas):
 *   0x82362db8: número de entidad → dirección (la misma que usan todas las funciones de vehículos).
 *   CTrain+0x644 = 11 (es un tren), +0xAC4 locomotora, +0xACC vagón siguiente, +0xB14 paso.
 */

#define METRO_NATIVES(X) \
    X(MN_NEW_TRAIN, 0x82db9560, 0x9f184889)    /* CREATE_MISSION_TRAIN */ \
    X(MN_TRAIN_SPEED, 0x82df4fa0, 0x043ad1ed)  /* SET_TRAIN_SPEED */ \
    X(MN_TRAIN_CRUISE, 0x82df4fb0, 0xadb1368d) /* SET_TRAIN_CRUISE_SPEED */ \
    X(MN_DELETE_TRAIN, 0x82df5638, 0xb8e5c7ed) /* DELETE_MISSION_TRAIN */ \
    X(MN_CARRIAGE, 0x82df55f8, 0x915915c0)     /* GET_TRAIN_CARRIAGE */ \
    X(MN_WARP_INTO, 0x82de6990, 0xf0bc2d49)    /* SET_PED_INTO_VEHICLE */ \
    X(MN_LOCAL_OFFSET, 0x82d77658, 0x33983abe) /* GET_OFFSET_FROM_ENTITY_IN_WORLD_COORDS */ \
    X(MN_SET_COORDS, 0x82d78380, 0xa33a2dea)   /* SET_ENTITY_COORDS */ \
    X(MN_ENTITY_PTR, 0x82362db8, 0xf4e6b6be)   /* del juego: número de entidad → dirección */ \
    X(MN_TRAIN_STATE, 0x82ea3ea0, 0xb1eba320)  /* del juego: CTrain, cambiar de paso */

#define METRO_ADDRESS(name, address, hash) static const uint32_t name = address;
METRO_NATIVES(METRO_ADDRESS)
#undef METRO_ADDRESS

#define METRO_MODEL UINT32_C(0x33c9e158)  // joaat("metrotrain")

enum {
    METRO_VARIATION = 24, METRO_LOAD_MS = 8000, METRO_MAX_CARS = 6, METRO_TOP = 3000,  // 108 km/h
    MT_TYPE = 0x644, MT_ENGINE = 0xAC4, MT_NEXT = 0xACC, MT_SIDES = 0xADD, MT_STATE = 0xB14, MT_IS_TRAIN = 11,
    METRO_BOARD_M = 9,  // a pie, a menos de esto de un vagón: Y te sube
};

static const char *const metro_names[] = {
    "Strawberry", "Puerto del Sol", "Parqueadero del aeropuerto", "Aeropuerto Terminal 4", "Burton",
    "Portola Drive", "Del Perro", "Little Seoul", "Pillbox Sur", "Davis",
};

/* Los andenes: los nodos de estación de la vía del metro (trains4.dat), ida y vuelta. */
static const struct { int16_t x, y, z; uint8_t name; } metro_stops[] = {
    {244, -1199, 37, 0},  {-549, -1291, 25, 1}, {-900, -2344, -14, 2}, {-1104, -2729, -9, 3},
    {-1067, -2708, -9, 3}, {-867, -2295, -14, 2}, {-529, -1267, 25, 1}, {285, -1210, 37, 0},
    {-287, -302, 8, 4},   {-849, -148, 18, 5},  {-1343, -495, 13, 6}, {-473, -681, 10, 7},
    {-223, -1045, 28, 8}, {121, -1736, 28, 9},  {107, -1714, 28, 9},  {-204, -1023, 28, 8},
    {-523, -666, 10, 7},  {-1358, -439, 13, 6}, {-789, -131, 18, 5},  {-302, -345, 8, 4},
};
enum { METRO_STOPS = sizeof metro_stops / sizeof *metro_stops };

static const char *const metro_step_names[] = {
    "andando", "llegando", "abriendo puertas", "puertas abiertas", "cerrando", "arrancando",
};

static struct {
    uint32_t train, load_started, last_time, check_at, status_until;
    int speed;                   // cm/s; negativa = reversa
    bool pending, y_down, car_doors;
    uint8_t cars, riders, door_pct, station;
    int8_t step;                 // paso de la locomotora (-1: no se pudo leer)
    uint16_t station_m;
    const char *status;
    char trace[24];              // los pasos que va mostrando el tren después de X ("2 3 4 5 0")
    uint8_t trace_n;
} metro;

static void metro_reset(void)
{
    for (unsigned i = 0; i < sizeof metro; ++i) ((unsigned char *)&metro)[i] = 0;
}

static bool metro_verified;  // las direcciones de arriba coinciden con este juego (si no, la fila no hace nada)

static bool metro_alive(void) { return metro.train && CALL(CN_EXISTS, metro.train); }

static void metro_say(uint32_t time, const char *text)
{
    metro.status = text;
    metro.status_until = time + 5000u;
}

/* Fracción exacta a bits de float (la misma cuenta de Aether, sin coma flotante). */
static uint32_t metro_ratio_bits(unsigned numerator, unsigned denominator)
{
    if (!numerator) return 0;
    int exponent = 0;
    while (numerator >= denominator * 2) { denominator *= 2; ++exponent; }
    while (numerator < denominator) { numerator *= 2; --exponent; }
    uint32_t fraction = 0;
    for (unsigned i = 0, remainder = numerator - denominator; i < 23; ++i) {
        remainder *= 2;
        fraction <<= 1;
        if (remainder >= denominator) { ++fraction; remainder -= denominator; }
    }
    return ((uint32_t)(127 + exponent) << 23) | fraction;
}

static uint32_t metro_cm_bits(int cm)
{
    return cm < 0 ? metro_ratio_bits((unsigned)-cm, 100) | UINT32_C(0x80000000) : metro_ratio_bits((unsigned)cm, 100);
}

/* ---------------------------------------------------------------- por dentro del juego */

static uint32_t metro_word(uint32_t address) { return *(volatile uint32_t *)(uintptr_t)address; }

static bool metro_is_train(uint32_t p)
{
    return p && MmIsAddressValid((const void *)(uintptr_t)p) && MmIsAddressValid((const void *)(uintptr_t)(p + MT_STATE)) &&
           metro_word(p + MT_TYPE) == MT_IS_TRAIN;
}

/* Las direcciones de todos los vagones, empezando por la locomotora. */
static unsigned metro_cars(uint32_t out[METRO_MAX_CARS])
{
    if (!metro_alive()) return 0;
    const uint32_t p = ((uint32_t (*)(uint32_t))(uintptr_t)MN_ENTITY_PTR)(metro.train);
    if (!metro_is_train(p)) return 0;
    uint32_t c = metro_word(p + MT_ENGINE);
    if (!metro_is_train(c)) c = p;
    unsigned n = 0;
    while (n < METRO_MAX_CARS && metro_is_train(c)) {
        out[n++] = c;
        c = metro_word(c + MT_NEXT);
    }
    return n;
}

static void metro_set_step(int step)
{
    uint32_t cars[METRO_MAX_CARS];
    const unsigned n = metro_cars(cars);
    for (unsigned i = 0; i < n; ++i) {
        if (step == 2) {
            // Prueba 7: no abría nada. El juego abre solo hacia los lados que dicen los bits 6-7 de CTrain+0xADD
            // (0 ninguno, 1 y 2 según el andén, 3 los dos), y esos bits los llena él cuando su metro llega solo a una
            // estación. El nuestro llega manejado: quedaban en 0. Se ponen en 3: abre a los dos lados.
            volatile uint8_t *sides = (volatile uint8_t *)(uintptr_t)(cars[i] + MT_SIDES);
            *sides = (uint8_t)((*sides & 0x3Fu) | 0xC0u);
        }
        ((void (*)(uint32_t, int))(uintptr_t)MN_TRAIN_STATE)(cars[i], step);
    }
}

/* Los vagones como vehículos del juego (para las puertas de carro y contar gente). */
static unsigned metro_handles(uint32_t out[METRO_MAX_CARS])
{
    unsigned n = 0;
    out[n++] = metro.train;
    for (unsigned i = 1; i < METRO_MAX_CARS && n < METRO_MAX_CARS; ++i) {
        const uint32_t c = CALL(MN_CARRIAGE, metro.train, i);
        if (!c || !CALL(CN_EXISTS, c)) continue;
        bool seen = false;
        for (unsigned k = 0; k < n; ++k) seen = seen || out[k] == c;
        if (!seen) out[n++] = c;
    }
    return n;
}

/* ---------------------------------------------------------------- sacarlo, bajarse, borrarlo */

static void metro_set_speed(int speed)
{
    metro.speed = speed;
    CALL(MN_TRAIN_SPEED, metro.train, metro_cm_bits(speed));
    CALL(MN_TRAIN_CRUISE, metro.train, metro_cm_bits(speed));
}

static void metro_leave(uint32_t ped)
{
    uint32_t at[4] = {0};
    invoke_with_result(MN_LOCAL_OFFSET, (uint32_t[]){metro.train, bits(3.5f), 0, bits(0.5f)}, 4, at);
    CALL(MN_SET_COORDS, ped, at[0], at[1], at[2], 0, 0, 0, 1);
    metro_set_speed(0);
}

static void metro_delete(uint32_t ped)
{
    if (metro_alive()) {
        if (ped && CALL(CN_VEHICLE_IN, ped, 0) == metro.train) metro_leave(ped);
        uint32_t train = metro.train;
        CALL(MN_DELETE_TRAIN, (uintptr_t)&train);
    }
    metro.train = 0;
    metro.speed = 0;
}

/* Menú rojo: sin metro lo pide; con metro lo borra. */
static void metro_toggle(uint32_t time)
{
    if (!metro_verified) {
        job_help("El metro no está disponible en esta versión del juego.");
        return;
    }
    if (metro.pending) return;
    if (metro_alive()) {
        metro_delete(CALL0(PLAYER_PED_ID));
        job_help("Metro borrado.");
        return;
    }
    CALL(CN_REQUEST_MODEL, METRO_MODEL);
    metro.pending = true;
    metro.load_started = time;
    job_help("Sacando el metro en el andén más cercano…");
}

static unsigned metro_nearest(uint32_t entity, uint16_t *meters)
{
    uint32_t here[3];
    fuel_position(entity, here);
    const int x = fuel_fixed(here[0]) / 16, y = fuel_fixed(here[1]) / 16;
    unsigned best = 0;
    uint32_t best_d = UINT32_MAX;
    for (unsigned i = 0; i < METRO_STOPS; ++i) {
        const int dx = x - metro_stops[i].x, dy = y - metro_stops[i].y;
        if (dx < -40000 || dx > 40000 || dy < -40000 || dy > 40000) continue;
        const uint32_t d = (uint32_t)(dx * dx) + (uint32_t)(dy * dy);
        if (d < best_d) { best_d = d; best = i; }
    }
    if (meters) *meters = (uint16_t)(best_d > 65535u * 65535u ? 65535u : job_isqrt(best_d));
    return best;
}

static void metro_spawn(uint32_t time, uint32_t ped)
{
    metro.pending = false;
    metro_delete(ped);  // uno a la vez
    const unsigned s = metro_nearest(ped, NULL);
    const uint32_t train = CALL(MN_NEW_TRAIN, METRO_VARIATION, fuel_int_f(metro_stops[s].x), fuel_int_f(metro_stops[s].y),
                                fuel_int_f(metro_stops[s].z), 1);
    CALL(CN_RELEASE_MODEL, METRO_MODEL);
    if (!train || !CALL(CN_EXISTS, train)) {
        job_help("No se pudo sacar el metro.");
        return;
    }
    metro.train = train;
    metro_set_speed(0);
    CALL(MN_WARP_INTO, ped, train, UINT32_MAX);  // a la cabina
    metro_say(time, metro_names[metro_stops[s].name]);
}

/* ¿Hay un vagón del metro a menos de METRO_BOARD_M? */
static bool metro_near(uint32_t ped)
{
    uint32_t here[3], handles[METRO_MAX_CARS];
    fuel_position(ped, here);
    const unsigned n = metro_handles(handles);
    for (unsigned i = 0; i < n; ++i) {
        uint32_t at[3];
        fuel_position(handles[i], at);
        int32_t d2 = 0;
        bool far = false;
        for (unsigned k = 0; k < 3; ++k) {
            const int32_t d = (fuel_fixed(here[k]) - fuel_fixed(at[k])) / 16;
            if (d < -30 || d > 30) far = true;
            d2 += d * d;
        }
        // Los vagones miden ~20 m: se mide al centro, así que se da la mitad de largo de margen.
        if (!far && d2 <= (METRO_BOARD_M + 10) * (METRO_BOARD_M + 10)) return true;
    }
    return false;
}

/* ---------------------------------------------------------------- manejarlo */

static void metro_drive(uint32_t time, int rt, int lt)
{
    int dt = (int)(time - metro.last_time);
    if (dt <= 0 || dt > 100) dt = 16;
    const int push = 350 * dt / 1000, brake = 700 * dt / 1000;  // cm/s por fotograma con el gatillo a fondo
    int speed = metro.speed;
    if (speed >= 0) {
        speed += rt * push / 255;
        if (lt) speed = speed > 0 ? speed - lt * brake / 255 : speed - lt * push / 255;  // quieto: reversa
    } else {
        speed -= lt * push / 255;
        if (rt) speed += rt * brake / 255;
    }
    if (speed > METRO_TOP) speed = METRO_TOP;
    if (speed < -METRO_TOP / 3) speed = -METRO_TOP / 3;
    if (speed > -30 && speed < 30 && !rt && !lt) speed = 0;
    metro_set_speed(speed);
}

static void metro_doors_game(uint32_t time)
{
    if (metro.speed) {
        metro_say(time, "Primero frena del todo.");
        return;
    }
    if (metro.step < 0) {
        metro_say(time, "No se pudo leer el paso del tren.");
        return;
    }
    if (metro.step == 3) {
        metro_set_step(4);
        metro_say(time, "Cerrando puertas (método del juego).");
    } else {
        metro.trace_n = 0;
        metro.trace[0] = 0;
        metro_set_step(2);
        metro_say(time, "Abriendo puertas (método del juego).");
    }
}

static void metro_doors_car(uint32_t time)
{
    uint32_t cars[METRO_MAX_CARS];
    const unsigned n = metro_handles(cars);
    metro.car_doors = !metro.car_doors;
    for (unsigned i = 0; i < n; ++i)
        for (unsigned d = 0; d < 6; ++d) {
            if (metro.car_doors) CALL(CN_DOOR_OPEN, cars[i], d, 0, 0);
            else CALL(CN_DOOR_SHUT, cars[i], d, 0);
        }
    metro_say(time, metro.car_doors ? "Puertas abiertas (plan B, como carro)." : "Puertas cerradas (plan B).");
}

/* Cada medio segundo: el paso, cuánto se abrieron las puertas y cuánta gente va adentro. */
static void metro_check(uint32_t time, uint32_t ped)
{
    if ((int32_t)(time - metro.check_at) < 0) return;
    metro.check_at = time + 250u;
    uint32_t cars[METRO_MAX_CARS];
    metro.cars = (uint8_t)metro_cars(cars);
    const int8_t step = metro.cars ? (int8_t)metro_word(cars[0] + MT_STATE) : -1;
    if (step >= 0 && step <= 9 && (!metro.trace_n || metro.trace[metro.trace_n - 1] != '0' + step) &&
        metro.trace_n + 2u < sizeof metro.trace) {
        if (metro.trace_n) metro.trace[metro.trace_n++] = ' ';
        metro.trace[metro.trace_n++] = (char)('0' + step);
        metro.trace[metro.trace_n] = 0;
    }
    metro.step = step;
    uint32_t handles[METRO_MAX_CARS];
    const unsigned n = metro_handles(handles);
    unsigned riders = 0, open = 0;
    for (unsigned i = 0; i < n; ++i) {
        for (int seat = -1; seat < 15; ++seat) {
            const uint32_t who = CALL(CN_DRIVER, handles[i], (uint32_t)seat);
            if (who && who != ped) ++riders;
        }
        for (unsigned d = 0; d < 6; ++d) {
            const int32_t a = fuel_fixed(CALL(CN_DOOR_ANGLE, handles[i], d));  // 0..16
            const unsigned pct = a <= 0 ? 0u : a >= 16 ? 100u : (unsigned)a * 100u / 16u;
            if (pct > open) open = pct;
        }
    }
    metro.riders = (uint8_t)(riders > 255 ? 255 : riders);
    metro.door_pct = (uint8_t)open;
    metro.station = (uint8_t)metro_nearest(metro.train, &metro.station_m);
}

static void metro_draw(uint32_t time)
{
    char a[96], b[96];
    unsigned n = 0;
    const int kmh = (metro.speed < 0 ? -metro.speed : metro.speed) * 36 / 1000;
    a[0] = 0;
    job_append(a, &n, sizeof a, "Metro: ");
    job_append_number(a, &n, sizeof a, (unsigned)kmh);
    job_append(a, &n, sizeof a, metro.speed < 0 ? " km/h en reversa   " : " km/h   ");
    job_append(a, &n, sizeof a, metro_names[metro_stops[metro.station].name]);
    job_append(a, &n, sizeof a, " a ");
    job_append_number(a, &n, sizeof a, metro.station_m);
    job_append(a, &n, sizeof a, " m");
    n = 0;
    b[0] = 0;
    job_append(b, &n, sizeof b, "Paso ");
    if (metro.step < 0) job_append(b, &n, sizeof b, "?");
    else {
        job_append_number(b, &n, sizeof b, (unsigned)metro.step);
        if (metro.step <= 5) {
            job_append(b, &n, sizeof b, " (");
            job_append(b, &n, sizeof b, metro_step_names[metro.step]);
            job_append(b, &n, sizeof b, ")");
        }
    }
    job_append(b, &n, sizeof b, "   Vagones ");
    job_append_number(b, &n, sizeof b, metro.cars);
    job_append(b, &n, sizeof b, "   Puertas ");
    job_append_number(b, &n, sizeof b, metro.door_pct);
    job_append(b, &n, sizeof b, " %   Gente ");
    job_append_number(b, &n, sizeof b, metro.riders);
    if (metro.trace_n) {
        job_append(b, &n, sizeof b, "   Pasos: ");
        job_append(b, &n, sizeof b, metro.trace);
    }
    job_box(bits(.50f), bits(.885f), bits(.62f), bits(.115f), 0, 0, 0, 170);
    job_text(bits(.20f), bits(.832f), bits(.36f), a, 120, 200, 255);
    job_text(bits(.20f), bits(.862f), bits(.32f), b, 240, 240, 240);
    const bool fresh = metro.status && (int32_t)(metro.status_until - time) > 0;
    job_text(bits(.20f), bits(.892f), bits(.30f),
             fresh ? metro.status : "RT acelerar  LT frenar  X puertas (juego)  Abajo puertas (carro)  Y bajarte",
             255, 220, 120);
}

static void metro_tick(uint32_t time, uint32_t ped, uint32_t car, uint16_t pressed, uint16_t buttons, int rt, int lt,
                       bool free_play)
{
    if (metro.pending && ped) {
        if (CALL(CN_MODEL_LOADED, METRO_MODEL)) metro_spawn(time, ped);
        else if ((int32_t)(time - metro.load_started) > METRO_LOAD_MS) {
            metro.pending = false;
            CALL(CN_RELEASE_MODEL, METRO_MODEL);
            job_help("No se pudo cargar el metro.");
        }
    }
    if (metro.train && !CALL(CN_EXISTS, metro.train)) metro.train = 0;
    const bool riding = metro.train && ped && car == metro.train;
    if (!riding) {
        // A pie junto al metro: el juego no deja subirse a un tren, así que Y te pone en la cabina.
        const bool y = free_play && (buttons & INPUT_GAMEPAD_Y);
        if (metro.train && ped && !car && free_play && metro_near(ped)) {
            CALL(CN_DISABLE_CONTROL, 0, 23, 1);
            if (y && !metro.y_down) {
                CALL(MN_WARP_INTO, ped, metro.train, UINT32_MAX);
                metro_say(time, "De vuelta en la cabina.");
            } else if ((int32_t)(time - metro.check_at) >= 0) {
                metro.check_at = time + 1000u;
                job_help("Y: subirte a la cabina del metro.");
            }
        }
        metro.y_down = y;
        metro.last_time = time;
        return;
    }
    CALL(CN_DISABLE_CONTROL, 0, 75, 1);  // salir del vehículo: lo hace la Y de aquí
    CALL(CN_DISABLE_CONTROL, 0, 73, 1);  // X es de las puertas
    CALL(CN_DISABLE_CONTROL, 0, 19, 1);  // cruceta abajo: puertas, no la rueda de personajes
    const bool y = free_play && (buttons & INPUT_GAMEPAD_Y);
    if (y && !metro.y_down) {
        metro_leave(ped);
    } else {
        metro_drive(time, free_play ? rt : 0, free_play ? lt : 0);
        if (free_play && (pressed & INPUT_GAMEPAD_X)) metro_doors_game(time);
        if (free_play && (pressed & INPUT_GAMEPAD_DPAD_DOWN) && !(buttons & INPUT_GAMEPAD_RIGHT_SHOULDER))
            metro_doors_car(time);
        metro_check(time, ped);
        if (free_play) metro_draw(time);
    }
    metro.y_down = y;
    metro.last_time = time;
}

static bool metro_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
#define METRO_CHECK(name, address, hash) if (!exact_code(name, hash)) return false;
    METRO_NATIVES(METRO_CHECK)
#undef METRO_CHECK
    return true;
}

static void metro_check_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
    metro_verified = metro_signatures(exact_code);
}
