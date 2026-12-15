/*
 * Aether 360 V2.14: «Potencia de las luces», «Luces de colores», «Pegarse al piso» y «Tráfico alocado».
 *
 * Potencia: las luces del carro (el tuyo y, si quieres, los del tráfico) se prenden a la fuerza y se multiplican de
 * 1 a 1.000.000. Colores: el juego de esta versión no tiene neón ni xenón de color, así que se dibujan luces de verdad
 * del color elegido delante del carro (como si fueran los faros) y debajo (como un neón). Pegarse al piso: todo
 * vehículo menos los barcos (y los trenes, que ya van pegados al riel), si está en el aire, se va al suelo; los
 * helicópteros y aviones también. Tráfico alocado: los conductores se pasan los semáforos, adelantan, van rápido y
 * con toda la agresividad («como en Bogotá»). No se tocan las patrullas, ambulancias ni los carros de misiones.
 *
 * Sin coma flotante: todo en enteros (cm, cm/s) y se pasa al juego con cm_bits / int_bits.
 */

#define LIGHTS_NATIVES(X) \
    X(LIGHT_MULTIPLIER, 0x82df4da8, 0xccf0021e) \
    X(DRAW_LIGHT, 0x82d5dc38, 0xe9de0825) \
    X(DRIVE_STYLE, 0x82de6af0, 0x45116a84) \
    X(AGGRESSIVENESS, 0x82dd4100, 0xa43eef28) \
    X(DRIVER_ABILITY, 0x82dd40f0, 0xd124830d) \
    X(CRUISE_SPEED, 0x82de6ad0, 0x7ef15354) \
    X(IS_MISSION_ENTITY, 0x82d77a50, 0x0f5d4893)

#define ADDRESS(name, address, hash) static const uint32_t name = address;
LIGHTS_NATIVES(ADDRESS)
#undef ADDRESS

enum {
    LIT_MAX = 24,           // carros a los que se les cambiaron las luces (para devolverlas al apagar)
    CRAZY_MAX = 32,         // conductores alocados que se recuerdan
    LIGHT_CARS = 12,        // cuántos carros del tráfico se miran
    LIGHT_SCAN_MS = 300,    // cada cuánto se vuelven a poner potencia y faros
    CRAZY_SCAN_MS = 500,
    CLASS_EMERGENCY = 18, CLASS_TRAIN = 21,  // barco, helicóptero y avión: speed.h
};

static const uint32_t light_steps[] = {1, 2, 3, 5, 10, 20, 50, 100, 200, 500, 1000, 2000, 5000, 10000, 20000,
                                       50000, 100000, 200000, 500000, 1000000};
enum { LIGHT_STEPS = sizeof light_steps / sizeof *light_steps };

static const struct { const char *label; uint8_t r, g, b; } light_colors[] = {
    {"No", 0, 0, 0}, {"Rojo", 255, 20, 20}, {"Naranja", 255, 120, 0}, {"Amarillo", 255, 230, 0},
    {"Verde", 20, 255, 40}, {"Cian", 0, 230, 255}, {"Azul", 30, 60, 255}, {"Morado", 160, 40, 255},
    {"Rosado", 255, 60, 200}, {"Blanco", 255, 255, 255}, {"Aleatorio", 0, 0, 0}, {"Arcoíris", 0, 0, 0},
};
enum { LIGHT_COLORS = sizeof light_colors / sizeof *light_colors, LIGHT_RANDOM = LIGHT_COLORS - 2,
       LIGHT_RAINBOW = LIGHT_COLORS - 1 };

static const char *const glue_names[] = {"No", "El tuyo", "El tuyo y el tráfico"};
enum { GLUE_OFF, GLUE_MINE, GLUE_ALL };

static struct {
    uint8_t power, color, glue;  // power: índice en light_steps (0 = normal)
    bool traffic_off;            // «Luces también al tráfico»: viene en Sí (false = Sí)
    bool crazy;
    uint32_t lit[LIT_MAX];
    unsigned lit_count;
    uint32_t crazy_drivers[CRAZY_MAX];
    unsigned crazy_next;
    uint32_t next_light, next_crazy;
} lights;

static void lights_reset(void)
{
    for (unsigned i = 0; i < sizeof lights; ++i) ((unsigned char *)&lights)[i] = 0;
}

/* ---------------------------------------------------------------- potencia */

static bool lights_forced(void) { return lights.power || lights.color; }

/* Devuelve las luces de los carros que se tocaron a como venían. */
static void lights_restore(void)
{
    for (unsigned i = 0; i < lights.lit_count; ++i) {
        uint32_t car = lights.lit[i];
        if (!car || !CALL(ENTITY_EXISTS, car)) continue;
        CALL(LIGHT_MULTIPLIER, car, bits(1.0f));
        CALL(SET_LIGHTS, car, 0);
    }
    lights.lit_count = 0;
}

static void lights_remember(uint32_t car)
{
    for (unsigned i = 0; i < lights.lit_count; ++i)
        if (lights.lit[i] == car) return;
    if (lights.lit_count == LIT_MAX) {  // lleno: se suelta el más viejo
        uint32_t old = lights.lit[0];
        if (old && CALL(ENTITY_EXISTS, old)) {
            CALL(LIGHT_MULTIPLIER, old, bits(1.0f));
            CALL(SET_LIGHTS, old, 0);
        }
        for (unsigned i = 1; i < LIT_MAX; ++i) lights.lit[i - 1] = lights.lit[i];
        --lights.lit_count;
    }
    lights.lit[lights.lit_count++] = car;
}

static void light_power_apply(uint32_t car)
{
    lights_remember(car);
    CALL(SET_LIGHTS, car, 2);  // prendidas a la fuerza
    CALL(LIGHT_MULTIPLIER, car, int_bits((int)light_steps[lights.power]));
}

/* Al cambiar algo en el menú: se devuelven todas y en el siguiente repaso se vuelven a poner las que tocan. */
static void lights_changed(void)
{
    lights_restore();
    lights.next_light = 0;
}

static void light_power_adjust(int step, bool fast)
{
    int next = (int)lights.power + step * (fast ? 5 : 1);
    lights.power = (uint8_t)(next < 0 ? 0 : next >= LIGHT_STEPS ? LIGHT_STEPS - 1 : next);
    lights_changed();
}

static void light_color_adjust(int step)
{
    lights.color = (uint8_t)wrapped(lights.color, step, LIGHT_COLORS);
    lights_changed();
}

/* ---------------------------------------------------------------- colores */

static void hue_rgb(unsigned hue, unsigned rgb[3])
{
    hue %= 360u;
    unsigned up = (hue % 60u) * 255u / 60u, down = 255u - up;
    switch (hue / 60u) {
    case 0: rgb[0] = 255; rgb[1] = up; rgb[2] = 0; break;
    case 1: rgb[0] = down; rgb[1] = 255; rgb[2] = 0; break;
    case 2: rgb[0] = 0; rgb[1] = 255; rgb[2] = up; break;
    case 3: rgb[0] = 0; rgb[1] = down; rgb[2] = 255; break;
    case 4: rgb[0] = up; rgb[1] = 0; rgb[2] = 255; break;
    default: rgb[0] = 255; rgb[1] = 0; rgb[2] = down; break;
    }
}

static unsigned mix_hash(uint32_t value)
{
    value ^= value >> 16;
    value *= UINT32_C(0x7feb352d);
    value ^= value >> 15;
    value *= UINT32_C(0x846ca68b);
    return value ^ (value >> 16);
}

static void car_color(uint32_t car, unsigned index, uint32_t time, unsigned rgb[3])
{
    if (lights.color == LIGHT_RAINBOW) {
        hue_rgb(time / 6u + index * 45u, rgb);  // cada carro va un poco corrido en el arcoíris
    } else if (lights.color == LIGHT_RANDOM) {
        hue_rgb(mix_hash(car ^ (time / 3000u)) % 360u, rgb);  // cada carro el suyo, cambia cada 3 s
    } else {
        rgb[0] = light_colors[lights.color].r;
        rgb[1] = light_colors[lights.color].g;
        rgb[2] = light_colors[lights.color].b;
    }
}

static void draw_light_at(uint32_t car, int x_cm, int y_cm, int z_cm, const unsigned rgb[3], int range_cm, int power)
{
    uint32_t at[4] = {0};
    invoke_with_result(LOCAL_OFFSET, (uint32_t[]){car, cm_bits(x_cm), cm_bits(y_cm), cm_bits(z_cm)}, 4, at);
    CALL(DRAW_LIGHT, at[0], at[1], at[2], rgb[0], rgb[1], rgb[2], cm_bits(range_cm), int_bits(power));
}

/* Faros de color delante y neón debajo. Con más potencia, más alcance y más brillo (con tope, para no quemar). */
static void color_lights_draw(uint32_t car, unsigned index, uint32_t time)
{
    unsigned rgb[3];
    car_color(car, index, time, rgb);
    int length, width;
    model_size(car, &length, &width);
    uint32_t step = light_steps[lights.power];
    int boost = step > 1000 ? 1000 : (int)step;
    int range = 1200 + boost * 4;                    // de 12 m a 52 m
    int power = 4 + (boost > 100 ? 100 : boost) / 2;  // de 4 a 54
    draw_light_at(car, 0, length + 250, 60, rgb, range, power);
    draw_light_at(car, 0, 0, -40, rgb, width * 3 + 150, power > 10 ? 10 : power);
}

/* ---------------------------------------------------------------- pegarse al piso */

static void glue_vehicle(uint32_t car)
{
    unsigned kind = CALL(VEHICLE_CLASS, car);
    if (kind == CLASS_BOAT || kind == CLASS_TRAIN || !CALL(IN_AIR, car)) return;
    uint32_t raw[4] = {0};
    invoke_with_result(GET_VELOCITY, (uint32_t[]){car}, 1, raw);
    int vz = bits_cm(raw[2]);
    // Hacia abajo, cada fotograma un poco más fuerte (hasta 60 m/s); los voladores, de una.
    int down = kind == CLASS_HELI || kind == CLASS_PLANE ? -3000 : (vz > 0 ? 0 : vz) - 200;
    if (down < -6000) down = -6000;
    if (vz > down) CALL(SET_VELOCITY, car, raw[0], raw[1], cm_bits(down));
}

/* ---------------------------------------------------------------- tráfico alocado */

static bool crazy_known(uint32_t driver)
{
    for (unsigned i = 0; i < CRAZY_MAX; ++i)
        if (lights.crazy_drivers[i] == driver) return true;
    return false;
}

static void crazy_make(uint32_t driver, uint32_t car)
{
    // Se pasa semáforos, adelanta, va en contravía si toca y esquiva lo que pueda; nada de frenar por los demás.
    CALL(AUTO_DRIVE, driver, car, bits(40.0f), 4u | 8u | 16u | 32u | 512u | 262144u);
    CALL(AGGRESSIVENESS, driver, bits(1.0f));
    CALL(DRIVER_ABILITY, driver, bits(1.0f));
    lights.crazy_drivers[lights.crazy_next++ % CRAZY_MAX] = driver;
}

/* Al apagarlo, los que quedan cerca vuelven a manejar normal. */
static void crazy_calm(void)
{
    for (unsigned i = 0; i < CRAZY_MAX; ++i) {
        uint32_t driver = lights.crazy_drivers[i];
        lights.crazy_drivers[i] = 0;
        if (!alive_entity(driver)) continue;
        CALL(DRIVE_STYLE, driver, 786603);
        CALL(CRUISE_SPEED, driver, bits(15.0f));
        CALL(AGGRESSIVENESS, driver, bits(0.5f));
    }
    lights.crazy_next = 0;
}

static void crazy_toggle(void)
{
    lights.crazy = !lights.crazy;
    if (!lights.crazy) crazy_calm();
    lights.next_crazy = 0;
}

static void crazy_check(uint32_t player, uint32_t car)
{
    if (CALL(VEHICLE_CLASS, car) == CLASS_EMERGENCY || CALL(VEHICLE_CLASS, car) == CLASS_TRAIN) return;
    uint32_t driver = CALL(DRIVER, car, UINT32_MAX);
    if (!driver || driver == player || !alive_entity(driver) || crazy_known(driver)) return;
    if (CALL(IS_MISSION_ENTITY, car) || CALL(IS_MISSION_ENTITY, driver)) return;  // misiones: no se tocan
    crazy_make(driver, car);
}

/* ---------------------------------------------------------------- cada fotograma */

static void lights_tick(uint32_t time)
{
    bool want_traffic = (lights_forced() && !lights.traffic_off) || lights.glue == GLUE_ALL || lights.crazy;
    if (!lights_forced() && !lights.glue && !lights.crazy) return;
    uint32_t player = CALL0(PLAYER_PED_ID);
    if (!player) return;
    uint32_t ride = CALL(CURRENT_CAR, player, 0);

    bool scan_lights = (int32_t)(time - lights.next_light) >= 0;
    if (scan_lights) lights.next_light = time + LIGHT_SCAN_MS;
    bool scan_crazy = lights.crazy && (int32_t)(time - lights.next_crazy) >= 0;
    if (scan_crazy) lights.next_crazy = time + CRAZY_SCAN_MS;

    if (ride) {
        if (lights_forced() && scan_lights) light_power_apply(ride);
        if (lights.color) color_lights_draw(ride, 0, time);
        if (lights.glue) glue_vehicle(ride);
    }
    if (!want_traffic) return;

    uint32_t cars[1 + LIGHT_CARS] = {LIGHT_CARS};
    unsigned found = CALL(NEARBY_CARS, player, (uintptr_t)cars);
    if (found > LIGHT_CARS) found = LIGHT_CARS;
    for (unsigned i = 1; i <= found; ++i) {
        uint32_t car = cars[i];
        if (car == ride || !alive_entity(car)) continue;
        if (lights_forced() && !lights.traffic_off) {
            if (scan_lights) light_power_apply(car);
            if (lights.color) color_lights_draw(car, i, time);
        }
        if (lights.glue == GLUE_ALL) glue_vehicle(car);
        if (scan_crazy) crazy_check(player, car);
    }
}
