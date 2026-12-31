/*
 * Aether 360 V2.11: «Aceleración» y «Velocidad máxima» para cualquier vehículo.
 *
 * Carros, motos, camiones, trenes y demás con motor de ruedas: la aceleración es el multiplicador de par del motor
 * (como antes, en vehicle_tick). Bicicletas, barcos, helicópteros y aviones no hacen caso de ese multiplicador, así
 * que aquí, en cada cuadro que aceleras, se mide cuánta velocidad hacia adelante ganó el vehículo por su cuenta y se
 * le suma esa ganancia multiplicada por (aceleración − 1).
 *
 * Velocidad máxima: sigue siendo el tope (SET_ENTITY_MAX_SPEED). Y si es más alta que lo que da el vehículo, al
 * acelerar se le sigue empujando hacia adelante hasta llegar a ella, para cualquier tipo de vehículo.
 *
 * «Acelerar» es RT en todos; en bicicletas también A (pedalear) y en helicópteros también el stick hacia adelante.
 * Sin coma flotante: velocidades en cm/s y direcciones ×10000.
 */

enum {
    CLASS_CYCLE = 13, CLASS_BOAT = 14, CLASS_HELI = 15, CLASS_PLANE = 16,
    BOOST_FRAME_MAX = 2000,  // cm/s que se pueden sumar en un cuadro (unos 72 km/h)
};

static struct {
    uint32_t car;
    int last_forward;
    bool valid;
} boost;

static void boost_reset(void)
{
    boost.car = 0;
    boost.last_forward = 0;
    boost.valid = false;
}

/* Las clases que sí responden al multiplicador de par: todas menos bicicletas, barcos, helicópteros y aviones. */
static bool torque_class(unsigned vehicle_class)
{
    return vehicle_class < CLASS_CYCLE || vehicle_class > CLASS_PLANE;
}

static void speed_tick(const INPUT_GAMEPAD *pad)
{
    uint32_t car = vehicles.car;
    if (car != boost.car) {
        boost.car = car;
        boost.valid = false;
    }
    if (!car || !pad || vehicles.auto_car || drive.hover || (vehicles.torque <= 1 && !vehicles.kmh)) {
        boost.valid = false;
        return;
    }
    unsigned vehicle_class = CALL(VEHICLE_CLASS, car);
    uint32_t raw[4] = {0};
    invoke_with_result(SPEED_VECTOR, (uint32_t[]){car, 1}, 2, raw);  // relativa al vehículo: [1] es hacia adelante
    int forward = bits_cm(raw[1]);
    int gained = boost.valid ? forward - boost.last_forward : 0;
    boost.last_forward = forward;
    boost.valid = true;

    bool throttle = pad->right_trigger > 40 ||
                    (vehicle_class == CLASS_CYCLE && (pad->buttons & INPUT_GAMEPAD_A)) ||
                    (vehicle_class == CLASS_HELI && pad->thumb_ly > 12000);
    if (!throttle || forward < 0) return;

    int extra = 0;
    if (!torque_class(vehicle_class) && vehicles.torque > 1 && gained > 0) {
        if (gained > BOOST_FRAME_MAX) gained = BOOST_FRAME_MAX;  // un choque por detrás no cuenta como acelerar
        extra = gained * (int)(vehicles.torque - 1);
    }
    int target = vehicles.kmh ? (int)(vehicles.kmh * 1000u / 36u) : 0;  // km/h a cm/s
    int natural = vehicles.original_top ? bits_cm(vehicles.original_top) : 0;
    if (target > natural && forward >= natural / 10 * 9) extra += forward / 40 + 50;
    if (extra > BOOST_FRAME_MAX) extra = BOOST_FRAME_MAX;
    if (target && forward + extra > target) extra = target - forward;
    if (extra <= 0) return;

    uint32_t axis[4] = {0};
    invoke_with_result(FORWARD_VECTOR, (uint32_t[]){car}, 1, axis);
    struct Vec v = car_velocity(car);
    v.x += extra * bits_unit(axis[0]) / UNIT;
    v.y += extra * bits_unit(axis[1]) / UNIT;
    v.z += extra * bits_unit(axis[2]) / UNIT;
    set_velocity(car, v);
    boost.last_forward = forward + extra;  // el empuje propio no cuenta como ganancia del vehículo
}
