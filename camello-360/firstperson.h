/*
 * Camello 360 V1.1: primera persona (a pie y en vehículos).
 *
 * Back (el botón de la cámara) sostenido 1 segundo la prende o la apaga; Back tocado sigue cambiando las vistas
 * normales del juego.
 * Una cámara propia pegada al HUESO DE LA CABEZA (SKEL_Head): el juego la mueve con la cabeza en tiempo real, así que
 * al acelerar, frenar, saltar, nadar o correr la cabeza nunca se cruza delante de la cámara. Si el hueso no aparece,
 * vuelve a la forma de la V1.0 (pegada al cuerpo a la altura de los ojos). Mira hacia donde mira la cámara del juego (GET_GAMEPLAY_CAM_ROT), así que el
 * stick derecho, apuntar y la vuelta al frente del carro funcionan igual que siempre. El recorte cercano (near clip)
 * esconde la cabeza por dentro: solo se esconde para la cámara, la sombra sigue (como el mod viejo).
 * En el carro el campo de visión y la inclinación cambian según el tipo: superdeportivo, moto, furgón o camión, normal.
 * Se quita sola en cinemáticas, pausa, al morir y al cambiar de personaje, y vuelve después si estaba prendida.
 */

enum { FP_HOLD_MS = 1000, FP_HEAD_BONE = 31086 };  // SKEL_Head

/* Cámara por tipo de vehículo (GET_VEHICLE_CLASS). Pitch en grados hacia arriba. */
typedef struct { float fov; int8_t pitch; float forward, up; } FpStyle;
static const FpStyle fp_foot = {55.0f, 0, .10f, .03f};
static const FpStyle fp_styles[] = {
    {62.0f, 6, .08f, .04f},  // 0 normal (sedanes, compactos, SUV, musculosos...)
    {68.0f, 4, .08f, .02f},  // 1 superdeportivos y deportivos: más campo, se va más bajito
    {70.0f, 2, .10f, .04f},  // 2 motos y bicis: más campo, casi sin inclinar
    {60.0f, 8, .08f, .06f},  // 3 furgones, camiones, buses: se sienta más alto, mira más hacia abajo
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
} fp;

/* Bits de float + dieciseisavos de grado (sin coma flotante): para inclinar un poco la mirada en el carro. */
static uint32_t fp_add_sixteenths(uint32_t raw, int32_t sixteenths)
{
    const int32_t value = fuel_fixed(raw) + sixteenths;
    uint32_t f = fuel_int_f(value);
    if (f) f -= UINT32_C(4) << 23;  // ÷16
    return f;
}

static void fp_off(void)
{
    if (fp.cam) {
        CALL(CN_CAM_RENDER, 0, 0, 0, 1, 0);
        CALL(CN_CAM_DESTROY, fp.cam, 0);
    }
    fp.cam = 0;
    fp.mode = 0;
    fp.ped = 0;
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

static void fp_tick(uint32_t time, uint32_t ped, uint32_t car, uint16_t buttons, bool can_toggle)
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
        // Pegada a la cabeza, un poquito adelante (los ojos) y arriba. Si el hueso no sale, como en la V1.0.
        const int32_t head = (int32_t)CALL(FN_PED_BONE, ped, FP_HEAD_BONE);
        if (head > 0)
            CALL(CN_CAM_HEAD, fp.cam, ped, FP_HEAD_BONE, 0, bits(st->forward), bits(st->up), 1);
        else if (mode == 1)
            CALL(CN_CAM_ATTACH, fp.cam, ped, 0, bits(.13f), bits(.66f), 1);
        else
            CALL(CN_CAM_ATTACH, fp.cam, ped, 0, bits(.06f), bits(.62f), 1);
        CALL(CN_CAM_FOV, fp.cam, bits(st->fov));
        CALL(CN_CAM_NEAR, fp.cam, bits(.14f));
        CALL(CN_CAM_ACTIVE, fp.cam, 1);
        CALL(CN_CAM_RENDER, 1, 0, 0, 1, 0);
        fp.mode = mode;
        fp.ped = ped;
    }
    uint32_t rot[4] = {0};
    invoke_with_result(CN_GAMEPLAY_ROT, (uint32_t[]){2}, 1, rot);
    // En el carro la cámara del juego mira desde atrás y un poco hacia abajo: se sube según el tipo de carro.
    if (car && st->pitch) rot[0] = fp_add_sixteenths(rot[0], st->pitch * 16);
    CALL(CN_CAM_ROT, fp.cam, rot[0], rot[1], rot[2], 2);
}
