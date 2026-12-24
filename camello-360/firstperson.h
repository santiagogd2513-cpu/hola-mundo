/*
 * Camello 360 V1.2: primera persona (a pie y en vehículos).
 *
 * Back (el botón de la cámara) sostenido 1 segundo la prende o la apaga; Back tocado sigue cambiando las vistas
 * normales del juego.
 *
 * Dónde va la cámara: en cada cuadro se lee dónde está el hueso de la cabeza (SKEL_Head) y se pasa a coordenadas del
 * personaje (a pie) o del carro (manejando), con GET_OFFSET_FROM_ENTITY_GIVEN_WORLD_COORDS. Así la cámara sigue la
 * cabeza en tiempo real sin depender de cómo gira el hueso por dentro, y se corre un poquito adelante y arriba, a los
 * ojos. El recorte cercano (near clip) esconde la cabeza y el pelo solo para la cámara: la sombra sigue completa.
 * Si el hueso da algo raro, vuelve a la posición fija de la V1.0.
 * V1.4: en el vehículo la cámara ya no sigue la cabeza mientras andas. Al acelerar o frenar el juego tira la cabeza
 * (y el hueso llega un cuadro tarde), y la cámara se iba muy para atrás. Ahora la posición de la cabeza se aprende con
 * el carro quieto o casi quieto (menos de ~7 km/h) y en marcha la cámara se queda fija en ese asiento.
 * V1.5: en marcha la cámara vuelve a acompañar la cabeza, pero con cuidado: de lado y de arriba/abajo la sigue
 * suavizada (hasta 6 cm), y de adelante/atrás solo hacia adelante (hasta 10 cm; nunca para atrás, que era el salto).
 * Así la cabeza ya no se sale de la cámara. Además la cámara va 3 cm más adelante de los ojos y el recorte cercano
 * es un poco mayor en el vehículo. En los trenes (la locomotora es larguísima) el chequeo acepta hasta 16 m.
 * A pie, el empujoncito hacia los ojos va hacia donde miras (antes iba hacia el frente del cuerpo): al voltear la
 * cámara 180° ya no se ve el pelo.
 *
 * Hacia dónde mira:
 * - A pie: hacia donde mira la cámara del juego (stick derecho, apuntar: todo igual que siempre).
 * - En el vehículo: pegada al carro. Mira para donde apunta el capó (gira con el carro en el mismo cuadro, sin
 *   quedarse atrás); el stick derecho voltea la cabeza (al soltarlo vuelve al frente) y R3 mira para atrás.
 *   El campo de visión, la altura y la inclinación cambian según el tipo: superdeportivo, moto, furgón/camión, normal.
 *
 * Se quita sola en cinemáticas, pausa, al morir y al cambiar de personaje, y vuelve después si estaba prendida.
 */

enum { FP_HOLD_MS = 1000, FP_HEAD_BONE = 31086 };  // SKEL_Head

/* Cámara por tipo. forward/up: milímetros desde el hueso de la cabeza hasta los ojos (ejes del personaje o del carro:
 * y adelante, z arriba). tilt: dieciseisavos de grado, negativo = mira un poco hacia abajo (en el carro). */
typedef struct { uint8_t fov; int16_t forward, up, tilt; } FpStyle;
static const FpStyle fp_foot = {55, 110, 60, 0};
static const FpStyle fp_styles[] = {
    {62, 140, 60, -2 * 16},  // 0 normal (sedanes, compactos, SUV, musculosos...)
    {68, 140, 50, -1 * 16},  // 1 superdeportivos y deportivos: más campo, más bajito
    {70, 140, 60, -3 * 16},  // 2 motos y bicis: el campo más abierto
    {60, 140, 70, -4 * 16},  // 3 furgones, camiones, buses, trenes: más alto, mira más a la carretera
};

static unsigned fp_style_of(uint32_t car)
{
    switch (CALL(DN_CLASS, car)) {
    case 6: case 7: return 1;
    case 8: case 13: return 2;
    case 10: case 11: case 12: case 17: case 20: case 21: return 3;  // 21: trenes
    default: return 0;
    }
}

static struct {
    bool enabled, toggled;
    uint8_t mode;          // 0 sin cámara, 1 a pie, 2+estilo en vehículo
    uint32_t cam, ped, back_since;
    int32_t look_yaw, look_pitch;  // dieciseisavos de grado, en el carro
    uint32_t seat_car;             // V1.4: el asiento aprendido (cabeza en coordenadas del carro, mm)
    int32_t seat_x, seat_y, seat_z;
    bool seat_ok, seat_still;      // seat_still: aprendido con el carro quieto (si no, es provisional)
    int32_t cam_x, cam_y, cam_z;   // V1.5: lo que la cámara le sigue a la cabeza (mm, desde el asiento)
} fp;

/* Seno en milésimas (1024 = 1), por grados enteros. Sin coma flotante. */
static int32_t fp_sine(int32_t degrees)
{
    static const int16_t quarter[91] = {
        0, 18, 36, 54, 71, 89, 107, 125, 143, 160, 178, 195, 213, 230, 248, 265, 282, 299, 316, 333, 350, 367, 384,
        400, 416, 433, 449, 465, 481, 496, 512, 527, 543, 558, 573, 587, 602, 616, 630, 644, 658, 672, 685, 698, 711,
        724, 737, 749, 761, 773, 784, 796, 807, 818, 828, 839, 849, 859, 868, 878, 887, 896, 904, 912, 920, 928, 935,
        943, 949, 956, 962, 968, 974, 979, 984, 989, 994, 998, 1002, 1005, 1008, 1011, 1014, 1016, 1018, 1020, 1022,
        1023, 1023, 1024, 1024,
    };
    int32_t a = (degrees % 360 + 360) % 360;
    const bool negative = a >= 180;
    if (negative) a -= 180;
    const int32_t r = quarter[a > 90 ? 180 - a : a];
    return negative ? -r : r;
}

static int32_t fp_clamp(int32_t v, int32_t lo, int32_t hi) { return v < lo ? lo : v > hi ? hi : v; }

/* Bits de float + dieciseisavos de grado (sin coma flotante). */
static uint32_t fp_add_sixteenths(uint32_t raw, int32_t sixteenths)
{
    const int32_t value = fuel_fixed(raw) + sixteenths;
    uint32_t f = fuel_int_f(value);
    if (f) f -= UINT32_C(4) << 23;  // ÷16
    return f;
}

/* Bits de float a milímetros (1/1024 m, truncado) y de vuelta. */
static int32_t fp_mm(uint32_t raw)
{
    int shift = (int)((raw >> 23) & 255u) - 127 + 10 - 23;
    if (shift < -24) return 0;
    if (shift > 6) shift = 6;
    const uint32_t mantissa = (raw & 0x7fffffu) | 0x800000u;
    const int32_t value = shift >= 0 ? (int32_t)(mantissa << shift) : (int32_t)(mantissa >> -shift);
    return raw >> 31 ? -value : value;
}

static uint32_t fp_from_mm(int32_t mm)
{
    uint32_t f = fuel_int_f(mm);
    if (f) f -= UINT32_C(10) << 23;  // ÷1024
    return f;
}

static int32_t fp_abs(int32_t v) { return v < 0 ? -v : v; }

static void fp_off(void)
{
    if (fp.cam) {
        CALL(CN_CAM_RENDER, 0, 0, 0, 1, 0);
        CALL(CN_CAM_DESTROY, fp.cam, 0);
    }
    fp.cam = 0;
    fp.mode = 0;
    fp.ped = 0;
    fp.look_yaw = fp.look_pitch = 0;
    fp.seat_car = 0;
}

static void fp_pause(void)
{
    fp_off();
    fp.back_since = 0;
}

static void fp_reset(void)
{
    for (unsigned i = 0; i < sizeof fp; ++i) ((unsigned char *)&fp)[i] = 0;
}

/* Pega la cámara a los ojos: la cabeza en coordenadas de `base` (el personaje o el carro) + el empujoncito. */
static void fp_place(uint32_t ped, uint32_t base, const FpStyle *st, bool in_car, int32_t look_degrees)
{
    const int32_t head = (int32_t)CALL(FN_PED_BONE, ped, FP_HEAD_BONE);
    if (head > 0) {
        const DamageVec world = DVEC(DN_BONE_POSITION, ped, (uint32_t)head);
        const DamageVec local = DVEC(DN_WORLD_TO_LOCAL, base, world.x, world.y, world.z);
        int32_t x = fp_mm(local.x), y = fp_mm(local.y), z = fp_mm(local.z);
        // Sano: la cabeza cerca del centro (4 m a pie; 16 m en vehículos: en un bus o una locomotora el conductor va
        // lejos del centro) y no debajo del piso.
        const int32_t reach = in_car ? 16384 : 4096;
        if (fp_abs(x) < reach && fp_abs(y) < reach && z > -1024 && z < 4096 && (x | y | z)) {
            if (in_car) {
                // V1.4: aprender el asiento con el carro quieto; en marcha, quedarse con lo aprendido.
                if (fp.seat_car != base) {
                    fp.seat_car = base;
                    fp.seat_ok = fp.seat_still = false;
                    fp.cam_x = fp.cam_y = fp.cam_z = 0;
                }
                const bool still = fuel_fixed(CALL(CN_SPEED, base)) < 2 * 16;  // < 2 m/s
                if (!fp.seat_ok || (still && !fp.seat_still)) {
                    fp.seat_x = x; fp.seat_y = y; fp.seat_z = z;
                    fp.seat_ok = true;
                    fp.seat_still = still;
                } else if (still) {
                    // Quieto: se acomoda despacito (un octavo por cuadro) por si el personaje se reacomoda.
                    fp.seat_x += (x - fp.seat_x) / 8;
                    fp.seat_y += (y - fp.seat_y) / 8;
                    fp.seat_z += (z - fp.seat_z) / 8;
                }
                // V1.5: lo que la cámara acompaña a la cabeza, suavizado (un tercio por cuadro) y con tope.
                const int32_t want_x = fp_clamp(x - fp.seat_x, -60, 60);
                const int32_t want_y = fp_clamp(y - fp.seat_y, 0, 100);  // solo hacia adelante
                const int32_t want_z = fp_clamp(z - fp.seat_z, -60, 60);
                fp.cam_x += (want_x - fp.cam_x) / 3;
                fp.cam_y += (want_y - fp.cam_y) / 3;
                fp.cam_z += (want_z - fp.cam_z) / 3;
                x = fp.seat_x + fp.cam_x; y = fp.seat_y + fp.cam_y; z = fp.seat_z + fp.cam_z;
                CALL(CN_CAM_ATTACH, fp.cam, base, fp_from_mm(x), fp_from_mm(y + st->forward), fp_from_mm(z + st->up), 1);
                return;
            }
            // V1.5: a pie, hacia los ojos en la dirección en que miras (forward en el eje de la mirada).
            const int32_t fx = -fp_sine(look_degrees) * st->forward / 1024;
            const int32_t fy = fp_sine(look_degrees + 90) * st->forward / 1024;
            CALL(CN_CAM_ATTACH, fp.cam, base, fp_from_mm(x + fx), fp_from_mm(y + fy), fp_from_mm(z + st->up), 1);
            return;
        }
    }
    // Como en la V1.0: fijo al personaje a la altura de los ojos.
    if (in_car) CALL(CN_CAM_ATTACH, fp.cam, ped, 0, bits(.06f), bits(.62f), 1);
    else CALL(CN_CAM_ATTACH, fp.cam, ped, 0, bits(.13f), bits(.66f), 1);
}

/* Stick derecho a grados (dieciseisavos), con zona muerta. */
static int32_t fp_stick(int16_t value, int32_t max_sixteenths)
{
    enum { DEAD = 7849, SPAN = 32767 - DEAD };
    int32_t v = value;
    if (v > DEAD) v -= DEAD;
    else if (v < -DEAD) v += DEAD;
    else return 0;
    if (v > SPAN) v = SPAN;
    if (v < -SPAN) v = -SPAN;
    return v * max_sixteenths / SPAN;
}

static void fp_tick(uint32_t time, uint32_t ped, uint32_t car, uint16_t buttons, int16_t rx, int16_t ry, bool can_toggle)
{
    // Back sostenido 1 s: prender o apagar.
    if (can_toggle && (buttons & INPUT_GAMEPAD_BACK)) {
        if (!fp.back_since) {
            fp.back_since = time ? time : 1;
            fp.toggled = false;
        } else if (!fp.toggled && time - fp.back_since >= FP_HOLD_MS) {
            fp.toggled = true;
            fp.enabled = !fp.enabled;
            job_help(fp.enabled ? "Primera persona: prendida (Back sostenido para apagarla)." : "Primera persona: apagada.");
        }
    } else {
        fp.back_since = 0;
    }

    if (!fp.enabled || !ped || CALL(CN_PED_DEAD, ped, 1)) {
        fp_off();
        return;
    }
    if (!fp.cam) {
        fp.cam = CALL(CN_CAM_CREATE, (uintptr_t)"DEFAULT_SCRIPTED_CAMERA", 0);
        if (!fp.cam || fp.cam == UINT32_MAX) {
            fp.cam = 0;
            fp.enabled = false;
            job_help("No se pudo crear la cámara de primera persona.");
            return;
        }
        fp.mode = 0;
    }
    const unsigned style = car ? fp_style_of(car) : 0;
    const uint8_t mode = (uint8_t)(car ? 2u + style : 1u);
    const FpStyle *st = car ? &fp_styles[style] : &fp_foot;
    if (mode != fp.mode || ped != fp.ped) {
        CALL(CN_CAM_FOV, fp.cam, fuel_int_f(st->fov));
        CALL(CN_CAM_NEAR, fp.cam, car ? bits(.21f) : bits(.17f));
        CALL(CN_CAM_ACTIVE, fp.cam, 1);
        CALL(CN_CAM_RENDER, 1, 0, 0, 1, 0);
        fp.mode = mode;
        fp.ped = ped;
        fp.look_yaw = fp.look_pitch = 0;
    }
    uint32_t rot[4] = {0};
    if (!car) {
        invoke_with_result(CN_GAMEPLAY_ROT, (uint32_t[]){2}, 1, rot);
        // Hacia dónde miras, en grados, respecto al frente del cuerpo.
        uint32_t body[4] = {0};
        invoke_with_result(CN_ENTITY_ROT, (uint32_t[]){ped, 2}, 2, body);
        fp_place(ped, ped, st, false, (fuel_fixed(rot[2]) - fuel_fixed(body[2])) / 16);
        CALL(CN_CAM_ROT, fp.cam, rot[0], rot[1], rot[2], 2);
        return;
    }
    fp_place(ped, car, st, true, 0);
    // En el carro: la rotación del carro en este mismo cuadro + hacia dónde voltea la cabeza.
    int32_t want_yaw = -fp_stick(rx, 130 * 16);  // stick a la derecha = mirar a la derecha
    int32_t want_pitch = fp_stick(ry, 45 * 16);
    if (buttons & INPUT_GAMEPAD_RIGHT_THUMB) {     // R3: mirar para atrás
        want_yaw = 180 * 16;
        want_pitch = 0;
    }
    // La cabeza gira rápido pero no de golpe: un tercio del camino en cada cuadro.
    fp.look_yaw += (want_yaw - fp.look_yaw) / 3;
    fp.look_pitch += (want_pitch - fp.look_pitch) / 3;
    invoke_with_result(CN_ENTITY_ROT, (uint32_t[]){car, 2}, 2, rot);
    CALL(CN_CAM_ROT, fp.cam, fp_add_sixteenths(rot[0], st->tilt + fp.look_pitch), rot[1],
         fp_add_sixteenths(rot[2], fp.look_yaw), 2);
}
