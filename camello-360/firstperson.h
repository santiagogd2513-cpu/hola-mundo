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
    {62, 110, 60, -2 * 16},  // 0 normal (sedanes, compactos, SUV, musculosos...)
    {68, 110, 50, -1 * 16},  // 1 superdeportivos y deportivos: más campo, más bajito
    {70, 110, 60, -3 * 16},  // 2 motos y bicis: el campo más abierto
    {60, 110, 70, -4 * 16},  // 3 furgones, camiones, buses: más alto, mira más a la carretera
};

static unsigned fp_style_of(uint32_t car)
{
    switch (CALL(DN_CLASS, car)) {
    case 6: case 7: return 1;
    case 8: case 13: return 2;
    case 10: case 11: case 12: case 17: case 20: return 3;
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
} fp;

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
static void fp_place(uint32_t ped, uint32_t base, const FpStyle *st, bool in_car)
{
    const int32_t head = (int32_t)CALL(FN_PED_BONE, ped, FP_HEAD_BONE);
    if (head > 0) {
        const DamageVec world = DVEC(DN_BONE_POSITION, ped, (uint32_t)head);
        const DamageVec local = DVEC(DN_WORLD_TO_LOCAL, base, world.x, world.y, world.z);
        int32_t x = fp_mm(local.x), y = fp_mm(local.y), z = fp_mm(local.z);
        // Sano: la cabeza a menos de 4 m del centro (en un bus el conductor va lejos del centro) y no debajo del piso.
        if (fp_abs(x) < 4096 && fp_abs(y) < 4096 && z > -1024 && z < 4096 && (x | y | z)) {
            if (in_car) {
                // V1.4: aprender el asiento con el carro quieto; en marcha, quedarse con lo aprendido.
                if (fp.seat_car != base) {
                    fp.seat_car = base;
                    fp.seat_ok = fp.seat_still = false;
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
                x = fp.seat_x; y = fp.seat_y; z = fp.seat_z;
            }
            CALL(CN_CAM_ATTACH, fp.cam, base, fp_from_mm(x), fp_from_mm(y + st->forward), fp_from_mm(z + st->up), 1);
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
        CALL(CN_CAM_NEAR, fp.cam, bits(.17f));
        CALL(CN_CAM_ACTIVE, fp.cam, 1);
        CALL(CN_CAM_RENDER, 1, 0, 0, 1, 0);
        fp.mode = mode;
        fp.ped = ped;
        fp.look_yaw = fp.look_pitch = 0;
    }
    fp_place(ped, car ? car : ped, st, car != 0);

    uint32_t rot[4] = {0};
    if (!car) {
        invoke_with_result(CN_GAMEPLAY_ROT, (uint32_t[]){2}, 1, rot);
        CALL(CN_CAM_ROT, fp.cam, rot[0], rot[1], rot[2], 2);
        return;
    }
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
