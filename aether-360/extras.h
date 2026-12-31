/*
 * Aether 360 V2.7: autorreparación, paracaídas del vehículo, paracaídas de emergencia, lluvia de carros y compuertas
 * de los aviones.
 *
 * Autorreparación: el vehículo que manejas se repara solo (motor, carrocería y llantas) cada segundo si tiene daño.
 * Paracaídas del vehículo: con el carro en el aire (a más de 4 m del suelo), A abre un paracaídas encima y baja
 * despacio; al tocar el suelo se suelta solo (o con A otra vez). El TU0 no trae paracaídas de carro: se usa el de
 * persona. Si ese modelo no está, igual frena la caída.
 * Paracaídas de emergencia: en cualquier vehículo a más de 15 m del suelo, Y te saca disparado hacia arriba y abre tu
 * paracaídas.
 * Lluvia de carros: caen carros del cielo a tu alrededor (máximo 15; los más viejos se borran).
 * Compuertas: en un avión o helicóptero, mantén derecha en la cruceta medio segundo para abrir o cerrar todas sus
 * puertas (la bodega del avión de carga incluida).
 */

enum {
    REPAIR_EVERY_MS = 1000,
    CHUTE_MIN_CM = 400, CHUTE_FALL_CMS = 500, CHUTE_LAND_MS = 300,
    EJECT_MIN_CM = 1500, EJECT_OPEN_FROM_MS = 600, EJECT_GIVE_UP_MS = 5000,
    RAIN_MAX = 15, RAIN_EVERY_MS = 500,
    HATCH_HOLD_MS = 500, HATCH_DOORS = 8,
};
#define PARACHUTE_GADGET UINT32_C(0xFBAB5776)

static const char *const rain_models[] = {
    "adder", "infernus", "banshee", "bullet", "cheetah", "entityxf", "blista", "asea", "bison", "burrito",
    "buffalo", "dominator", "emperor", "sultan", "phoenix", "taxi", "police", "ambulance", "bus", "stretch",
    "firetruk", "tractor", "mule", "packer", "biff",
};
static const char *const chute_models[] = {"p_parachute1_s", "p_parachute1_sp_s", "p_parachute1_mp_s"};

static struct {
    bool repair, chute, eject, rain;
    uint16_t buttons;
    uint32_t next_repair;
    // paracaídas del vehículo
    uint32_t chute_car, chute_object, chute_model, chute_landed;
    bool chute_wanted;
    // paracaídas de emergencia
    uint32_t eject_at;
    // lluvia
    uint32_t rain_cars[RAIN_MAX], rain_model, next_rain, seed;
    unsigned rain_next;
    bool raining;
    // compuertas
    uint32_t hatch_since;
    bool hatch_done;
} extras;

static void extras_reset(void)
{
    for (unsigned i = 0; i < sizeof extras; ++i) ((unsigned char *)&extras)[i] = 0;
}

static unsigned random_below(unsigned limit)
{
    extras.seed = extras.seed * 1103515245u + 12345u;
    return (extras.seed >> 16) % limit;
}

static int height_cm(uint32_t entity) { return bits_cm(CALL(HEIGHT_ABOVE, entity)); }

/* ---------------------------------------------------------------- autorreparación */

static void repair_tick(uint32_t time)
{
    uint32_t car = vehicles.car;
    if (!extras.repair || !car || (int32_t)(time - extras.next_repair) < 0) return;
    extras.next_repair = time + REPAIR_EVERY_MS;
    bool damaged = (int32_t)CALL(GET_ENGINE, car) < (int32_t)bits(999.0f) ||
                   CALL(HEALTH, car) < CALL(MAX_HEALTH, car);
    static const uint8_t wheels[] = {0, 1, 2, 3, 4, 5, 45, 47};
    for (unsigned i = 0; !damaged && i < sizeof wheels; ++i) damaged = CALL(TYRE_BURST, car, wheels[i], 0) != 0;
    if (!damaged) return;
    CALL(FIX_CAR, car);
    CALL(FIX_DEFORMATION, car);
}

/* ---------------------------------------------------------------- paracaídas del vehículo */

static void chute_close(void)
{
    if (extras.chute_object && CALL(ENTITY_EXISTS, extras.chute_object)) {
        CALL(DETACH, extras.chute_object, 1, 1);
        CALL(DELETE_OBJECT, (uintptr_t)&extras.chute_object);
    }
    if (extras.chute_model) CALL(RELEASE_MODEL, extras.chute_model);
    extras.chute_object = extras.chute_model = extras.chute_car = 0;
    extras.chute_wanted = false;
}

static uint32_t chute_model(void)
{
    for (unsigned i = 0; i < sizeof chute_models / sizeof *chute_models; ++i) {
        uint32_t model = model_hash(chute_models[i]);
        if (CALL(MODEL_VALID, model)) return model;
    }
    return 0;
}

static void chute_tick(uint32_t time, uint32_t car, bool a_pressed)
{
    if (extras.chute_car && (car != extras.chute_car || !CALL(ENTITY_EXISTS, car))) chute_close();
    if (!extras.chute || !car) return;
    unsigned kind = CALL(VEHICLE_CLASS, car);
    if (kind == 14 || kind == 15 || kind == 16) return;  // lanchas y voladores no
    bool in_air = CALL(IN_AIR, car) != 0;
    if (!extras.chute_car) {
        if (!a_pressed || !in_air || height_cm(car) < CHUTE_MIN_CM) return;
        extras.chute_car = car;
        extras.chute_landed = 0;
        extras.chute_model = chute_model();
        extras.chute_wanted = extras.chute_model != 0;
        if (extras.chute_wanted) CALL(REQUEST_MODEL, extras.chute_model);
        return;
    }
    if (a_pressed) {  // A otra vez: cortar el paracaídas
        chute_close();
        return;
    }
    // El modelo puede tardar unos fotogramas en cargar.
    if (extras.chute_wanted && !extras.chute_object && CALL(MODEL_LOADED, extras.chute_model)) {
        uint32_t at[4] = {0};
        invoke_with_result(COORDS, (uint32_t[]){car, 0}, 2, at);
        extras.chute_object = CALL(NEW_OBJECT, extras.chute_model, at[0], at[1], at[2], 0, 1, 0);
        if (extras.chute_object)
            CALL(ATTACH, extras.chute_object, car, 0, 0, 0, bits(0.8f), 0, 0, 0, 0, 0, 0, 0, 2, 1);
        extras.chute_wanted = false;
    }
    if (!in_air) {
        if (!extras.chute_landed) extras.chute_landed = time;
        else if (time - extras.chute_landed > CHUTE_LAND_MS) chute_close();
        return;
    }
    extras.chute_landed = 0;
    // Baja despacio y va perdiendo velocidad de lado, como con paracaídas.
    uint32_t raw[4] = {0};
    invoke_with_result(GET_VELOCITY, (uint32_t[]){car}, 1, raw);
    int vx = bits_cm(raw[0]) * 98 / 100, vy = bits_cm(raw[1]) * 98 / 100, vz = bits_cm(raw[2]);
    if (vz < -CHUTE_FALL_CMS) vz = -CHUTE_FALL_CMS;
    CALL(SET_VELOCITY, car, cm_bits(vx), cm_bits(vy), cm_bits(vz));
}

/* ---------------------------------------------------------------- paracaídas de emergencia */

static void eject_tick(uint32_t time, uint32_t ped, bool y_pressed)
{
    if (extras.eject_at) {  // ya afuera: abrir el paracaídas en cuanto se pueda
        uint32_t since = time - extras.eject_at;
        if (since > EJECT_GIVE_UP_MS || (int)CALL(CHUTE_STATE, ped) >= 1) extras.eject_at = 0;
        else if (since >= EJECT_OPEN_FROM_MS) CALL(OPEN_CHUTE, ped);
        return;
    }
    if (!extras.eject || !y_pressed || !ped) return;
    uint32_t car = CALL(CURRENT_CAR, ped, 0);
    if (!car || height_cm(car) < EJECT_MIN_CM) return;
    uint32_t at[4] = {0}, velocity[4] = {0};
    invoke_with_result(COORDS, (uint32_t[]){car, 0}, 2, at);
    invoke_with_result(GET_VELOCITY, (uint32_t[]){car}, 1, velocity);
    CALL(GIVE_WEAPON, ped, PARACHUTE_GADGET, 1, 0, 0);
    CALL(CLEAR_NOW, ped);  // fuera del vehículo al instante
    CALL(SET_COORDS, ped, at[0], at[1], cm_bits(bits_cm(at[2]) + 500), 0, 0, 0, 1);
    CALL(SET_VELOCITY, ped, velocity[0], velocity[1], cm_bits(bits_cm(velocity[2]) + 1200));
    extras.eject_at = time;
}

/* ---------------------------------------------------------------- lluvia de carros */

static void rain_forget(unsigned slot, bool remove)
{
    uint32_t car = extras.rain_cars[slot];
    extras.rain_cars[slot] = 0;
    if (!car || !CALL(ENTITY_EXISTS, car)) return;
    if (remove && car != vehicles.car && !CALL(DRIVER, car, UINT32_MAX)) CALL(PREVIEW_DELETE, (uintptr_t)&car);
    else CALL(RELEASE_CAR, (uintptr_t)&car);  // el juego lo borra cuando quiera
}

static void rain_stop(void)
{
    extras.raining = false;
    for (unsigned i = 0; i < RAIN_MAX; ++i) rain_forget(i, false);
    if (extras.rain_model) CALL(RELEASE_MODEL, extras.rain_model);
    extras.rain_model = 0;
}

static void rain_tick(uint32_t time, uint32_t ped)
{
    if (!extras.rain || !ped || (int32_t)(time - extras.next_rain) < 0) return;
    extras.raining = true;
    if (!extras.rain_model) {
        extras.rain_model = model_hash(rain_models[random_below(sizeof rain_models / sizeof *rain_models)]);
        if (!CALL(MODEL_VALID, extras.rain_model)) {
            extras.rain_model = 0;
            return;
        }
        CALL(REQUEST_MODEL, extras.rain_model);
    }
    if (!CALL(MODEL_LOADED, extras.rain_model)) return;
    extras.next_rain = time + RAIN_EVERY_MS;
    uint32_t at[4] = {0};
    invoke_with_result(COORDS, (uint32_t[]){ped, 0}, 2, at);
    int x = bits_cm(at[0]) + (int)random_below(6001) - 3000, y = bits_cm(at[1]) + (int)random_below(6001) - 3000;
    int z = bits_cm(at[2]) + 3500 + (int)random_below(2000);
    unsigned slot = extras.rain_next++ % RAIN_MAX;
    rain_forget(slot, true);  // el más viejo se va
    uint32_t car = CALL(NEW_CAR, extras.rain_model, cm_bits(x), cm_bits(y), cm_bits(z),
                        int_bits((int)random_below(360)), 0, 0);
    CALL(RELEASE_MODEL, extras.rain_model);
    extras.rain_model = 0;
    if (!car) return;
    extras.rain_cars[slot] = car;
    CALL(SET_VELOCITY, car, 0, 0, cm_bits(-1500));
}

/* ---------------------------------------------------------------- compuertas de aviones y helicópteros */

static void hatch_toggle(uint32_t car)
{
    bool open = false;
    for (unsigned door = 0; door < HATCH_DOORS && !open; ++door)
        open = CALL(DOOR_ANGLE, car, door) > bits(.1f);
    for (unsigned door = 0; door < HATCH_DOORS; ++door) {
        if (open) CALL(DOOR_CLOSE, car, door, 0);
        else CALL(DOOR_OPEN, car, door, 0, 0);
    }
}

static void hatch_tick(uint32_t time, uint32_t ped, bool right_held)
{
    uint32_t car = ped ? CALL(CURRENT_CAR, ped, 0) : 0;
    unsigned kind = car ? CALL(VEHICLE_CLASS, car) : 0;
    if (!right_held || !car || (kind != 15 && kind != 16)) {
        extras.hatch_since = 0;
        extras.hatch_done = false;
        return;
    }
    if (!extras.hatch_since) extras.hatch_since = time;
    if (extras.hatch_done || time - extras.hatch_since < HATCH_HOLD_MS) return;
    extras.hatch_done = true;
    hatch_toggle(car);
}

/* ---------------------------------------------------------------- cada fotograma */

static void extras_tick(uint32_t time, uint16_t buttons, bool free_play)
{
    if (!extras.seed) extras.seed = time | 1u;
    uint16_t pressed = buttons & ~extras.buttons;
    extras.buttons = buttons;
    uint32_t ped = CALL0(PLAYER_PED_ID);
    repair_tick(time);
    chute_tick(time, vehicles.car, free_play && (pressed & INPUT_GAMEPAD_A));
    eject_tick(time, ped, free_play && (pressed & INPUT_GAMEPAD_Y));
    if (!extras.rain && extras.raining) rain_stop();
    rain_tick(time, ped);
    hatch_tick(time, ped, free_play && (buttons & INPUT_GAMEPAD_DPAD_RIGHT) && !(buttons & INPUT_GAMEPAD_X));
}
