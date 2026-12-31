/*
 * Aether 360 V2.14: trenes manejables.
 *
 * Un tren sacado como vehículo normal no se mueve: no está puesto en un riel. Aquí se cargan los modelos de todos los
 * vagones, se crea un «tren de misión» (el juego lo pone en el riel más cercano) y te monta en la locomotora.
 * RT acelera, LT frena y, ya quieto, echa para atrás. Sin tocar nada sigue a la misma velocidad. Y: bajarte (el tren
 * frena). Las variaciones son las de trains.xml del propio juego: 0 a 23 de carga y 24 el metro de dos vagones.
 *
 * Sin coma flotante: la velocidad va en cm/s y se pasa al juego con cm_bits.
 */

#define TRAINS_NATIVES(X) \
    X(NEW_TRAIN, 0x82db9560, 0x9f184889) \
    X(TRAIN_SPEED, 0x82df4fa0, 0x043ad1ed) \
    X(TRAIN_CRUISE, 0x82df4fb0, 0xadb1368d) \
    X(DELETE_TRAIN, 0x82df5638, 0xb8e5c7ed)

#define ADDRESS(name, address, hash) static const uint32_t name = address;
TRAINS_NATIVES(ADDRESS)
#undef ADDRESS

static const char *const train_models[] = {
    "freight", "freightcar", "freightcont1", "freightcont2", "freightgrain", "tankercar", "metrotrain",
};
enum { TRAIN_MODELS = sizeof train_models / sizeof *train_models, TRAIN_LOAD_MS = 8000 };

static const struct { const char *label; uint8_t variation; } train_kinds[] = {
    {"Tren de carga corto", 0},       // locomotora y 2 vagones
    {"Tren de carga largo", 23},      // 14 vagones surtidos
    {"Tren larguísimo", 17},          // 40 contenedores
    {"Metro", 24},                    // dos vagones de metro
};
enum { TRAIN_KINDS = sizeof train_kinds / sizeof *train_kinds,
       TRAIN_ROW_SPEED = TRAIN_KINDS, TRAIN_ROW_PHYSICS, TRAIN_ROW_BOARD, TRAIN_ROW_DELETE, TRAIN_ROWS };

static const char *const train_rows[] = {"Velocidad máxima", "Físicas del juego", "Subirte al tren", "Borrar el tren"};

static struct {
    uint32_t train, load_started, last_time;
    int speed;            // cm/s; negativa = en reversa
    uint8_t pending;      // variación pedida + 1 (0: nada cargando)
    bool crazy;           // velocidad máxima «Loca»
    bool metro;           // V2.17: el tren que salió es el metro (otra velocidad máxima)
    bool y_down;
    bool game_physics;    // V2.18: los gatillos mueven la meta (crucero) y el juego acelera y frena con su handling
    int target;           // V2.18: la meta en cm/s (solo con game_physics)
    const char *status;
} trains;

static void caption(float x, float y, float size, const char *text, bool accent);  // menu.h
static void number(char text[14], unsigned n, unsigned width, const char *suffix);  // menu.h

static void trains_reset(void)
{
    for (unsigned i = 0; i < sizeof trains; ++i) ((unsigned char *)&trains)[i] = 0;
}

static bool train_alive(void) { return trains.train && CALL(ENTITY_EXISTS, trains.train); }

static bool riding_train(uint32_t player)
{
    return train_alive() && player && CALL(CURRENT_CAR, player, 0) == trains.train;
}

static void train_set_speed(int speed)
{
    trains.speed = speed;
    trains.target = speed;
    CALL(TRAIN_SPEED, trains.train, cm_bits(speed));
    CALL(TRAIN_CRUISE, trains.train, cm_bits(speed));
}

/* Te baja al lado de la locomotora (el juego no deja salir de un tren por sí solo) y el tren frena. */
static void train_leave(uint32_t player)
{
    uint32_t at[4] = {0};
    invoke_with_result(LOCAL_OFFSET, (uint32_t[]){trains.train, bits(4.0f), 0, bits(0.5f)}, 4, at);
    CALL(SET_COORDS, player, at[0], at[1], at[2], 0, 0, 0, 1);
    train_set_speed(0);
}

static void train_delete(void)
{
    uint32_t player = CALL0(PLAYER_PED_ID);
    if (riding_train(player)) train_leave(player);
    if (train_alive()) {
        uint32_t train = trains.train;
        CALL(DELETE_TRAIN, (uintptr_t)&train);
    }
    trains.train = 0;
    trains.speed = 0;
}

static void train_release_models(void)
{
    for (unsigned i = 0; i < TRAIN_MODELS; ++i) CALL(RELEASE_MODEL, model_hash(train_models[i]));
}

/* A en una variación: se piden los modelos; el tren sale cuando todos estén cargados (train_tick). */
static void train_request(unsigned kind, uint32_t time)
{
    if (trains.pending) return;
    for (unsigned i = 0; i < TRAIN_MODELS; ++i) CALL(REQUEST_MODEL, model_hash(train_models[i]));
    trains.pending = (uint8_t)(train_kinds[kind].variation + 1);
    trains.load_started = time;
    trains.status = "Cargando el tren…";
}

/* El catálogo: si eliges la locomotora o el metro, sale un tren de verdad en vez de un vehículo quieto. */
static bool train_from_catalog(const char *model, uint32_t time)
{
    const char *a = model, *b = "freight", *c = model, *d = "metrotrain";
    while (*a && *a == *b) ++a, ++b;
    bool freight = !*a && !*b;
    while (*c && *c == *d) ++c, ++d;
    bool metro = !*c && !*d;
    if (!freight && !metro) return false;
    train_request(metro ? 3 : 1, time);
    return true;
}

static void train_spawn(uint32_t player)
{
    unsigned variation = trains.pending - 1u;
    trains.pending = 0;
    trains.metro = variation == 24;
    train_delete();  // uno a la vez
    uint32_t at[4] = {0};
    invoke_with_result(COORDS, (uint32_t[]){player, 0}, 2, at);
    uint32_t train = CALL(NEW_TRAIN, variation, at[0], at[1], at[2], 1);
    train_release_models();
    if (!train || !CALL(ENTITY_EXISTS, train)) {
        trains.status = "No se pudo crear el tren aquí";
        return;
    }
    trains.train = train;
    train_set_speed(0);
    CALL(WARP_INTO, player, train, UINT32_MAX);  // a la cabina de la locomotora
    trains.status = "RT: acelerar  LT: frenar / reversa  Y: bajarte";
}

/* V2.18: cambia de modo sin frenazos: la meta arranca en la velocidad que lleva el tren. */
static void train_physics_toggle(void)
{
    trains.game_physics = !trains.game_physics;
    trains.target = trains.speed;
    if (!trains.game_physics && train_alive()) train_set_speed(trains.speed);
}

static void train_board(void)
{
    uint32_t player = CALL0(PLAYER_PED_ID);
    if (!train_alive()) {
        trains.status = "Primero saca un tren";
        return;
    }
    if (!riding_train(player)) CALL(WARP_INTO, player, trains.train, UINT32_MAX);
}

/* V2.18, «Físicas del juego»: RT sube la meta y LT la baja (y, por debajo de 0, reversa). Solo se le da al juego la
 * velocidad de crucero: el tren acelera y frena hacia ella solo, con su propio handling (inercia, motor y frenos del
 * mod de físicas). En pantalla va la velocidad real del tren. */
static void train_drive_game(int dt, int rt, int lt, int top)
{
    const int rate = (trains.crazy ? 2000 : 560) * dt / 1000;  // la meta cambia ~20 km/h por segundo a fondo
    int target = trains.target + rt * rate / 255 - lt * rate / 255;
    if (target > top) target = top;
    if (target < (trains.crazy ? -5000 : -1000)) target = trains.crazy ? -5000 : -1000;
    if (target > -30 && target < 30 && !rt && !lt) target = 0;
    trains.target = target;
    CALL(TRAIN_CRUISE, trains.train, cm_bits(target));
    int real = bits_cm(CALL(ENTITY_SPEED, trains.train));
    if (real < 30) real = 0;
    trains.speed = target < 0 || (target == 0 && trains.speed < 0) ? -real : real;
}

static void train_drive(uint32_t time, const INPUT_GAMEPAD *pad)
{
    int dt = (int)(time - trains.last_time);
    if (dt <= 0 || dt > 100) dt = 16;
    int rt = pad ? pad->right_trigger : 0, lt = pad ? pad->left_trigger : 0;
    // V2.17: Normal ya no es 108 km/h para los dos: carga 150 km/h y metro 240 km/h. Loca sigue en 540.
    int top = trains.crazy ? 15000 : trains.metro ? 6667 : 4167;
    if (trains.game_physics) {
        train_drive_game(dt, rt, lt, top);
        return;
    }
    int push = (trains.crazy ? 1500 : 350) * dt / 1000;  // cm/s ganados por fotograma con el gatillo a fondo
    int brake = (trains.crazy ? 2500 : 700) * dt / 1000;
    int speed = trains.speed;
    if (speed >= 0) {
        speed += rt * push / 255;
        if (lt) speed = speed > 0 ? speed - lt * brake / 255 : speed - lt * push / 255;  // quieto: reversa
    } else {
        speed -= lt * push / 255;
        if (rt) speed += rt * brake / 255;
    }
    if (speed > top) speed = top;
    if (speed < (trains.crazy ? -5000 : -1000)) speed = trains.crazy ? -5000 : -1000;  // reversa: 180 o 36 km/h, como antes
    if (speed > -30 && speed < 30 && !rt && !lt) speed = 0;  // casi quieto: quieto
    train_set_speed(speed);  // sin gatillos se queda igual (crucero)
}

static void train_tick(uint32_t time, const INPUT_GAMEPAD *pad, bool free_play)
{
    uint32_t player = CALL0(PLAYER_PED_ID);
    if (trains.pending && player) {
        bool ready = true;
        for (unsigned i = 0; i < TRAIN_MODELS; ++i)
            if (!CALL(MODEL_LOADED, model_hash(train_models[i]))) ready = false;
        if (ready) train_spawn(player);
        else if ((int32_t)(time - trains.load_started) > TRAIN_LOAD_MS) {
            trains.pending = 0;
            train_release_models();
            trains.status = "No se pudieron cargar los vagones";
        }
    }
    if (trains.train && !CALL(ENTITY_EXISTS, trains.train)) trains.train = 0;
    bool riding = riding_train(player);
    if (riding) {
        CALL(DISABLE_CONTROL, 0, 75, 1);  // salir del vehículo: lo hace la Y de aquí
        bool y = free_play && pad && (pad->buttons & INPUT_GAMEPAD_Y);
        if (y && !trains.y_down) train_leave(player);
        else train_drive(time, free_play ? pad : NULL);
        trains.y_down = y;
        if (free_play) {
            char text[64] = "Tren: ", digits[14];
            int kmh = (trains.speed < 0 ? -trains.speed : trains.speed) * 36 / 1000;
            number(digits, (unsigned)kmh, 1, "");
            const char *unit = trains.speed < 0 ? " km/h en reversa" : " km/h";
            unsigned n = 6;
            for (unsigned i = 0; digits[i]; ++i) text[n++] = digits[i];
            for (unsigned i = 0; unit[i] && n < sizeof text - 1; ++i) text[n++] = unit[i];
            if (trains.game_physics) {  // V2.18: también la meta
                static const char goal[] = "  meta ";
                for (unsigned i = 0; goal[i] && n < sizeof text - 1; ++i) text[n++] = goal[i];
                number(digits, (unsigned)((trains.target < 0 ? -trains.target : trains.target) * 36 / 1000), 1, "");
                for (unsigned i = 0; digits[i] && n < sizeof text - 1; ++i) text[n++] = digits[i];
            }
            text[n] = 0;
            caption(.07f, .86f, .40f, text, true);
            caption(.07f, .895f, .30f, "RT: acelerar  LT: frenar / reversa  Y: bajarte", false);
        }
    } else {
        trains.y_down = false;
    }
    trains.last_time = time;
}

static bool v214_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
#define CHECK(name, address, hash) if (!exact_code(name, hash)) return false;
    LIGHTS_NATIVES(CHECK)
    TRAINS_NATIVES(CHECK)
#undef CHECK
    return true;
}
