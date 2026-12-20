/*
 * Camello 360 V1.0: primera persona (a pie y en vehículos).
 *
 * Back (el botón de la cámara) sostenido 1 segundo la prende o la apaga; Back tocado sigue cambiando las vistas
 * normales del juego.
 * Una cámara propia pegada al personaje a la altura de los ojos (en el vehículo, sentado: también sigue al carro,
 * porque el personaje va pegado a él). Mira hacia donde mira la cámara del juego (GET_GAMEPLAY_CAM_ROT), así que el
 * stick derecho, apuntar y la vuelta al frente del carro funcionan igual que siempre. El recorte cercano (near clip)
 * esconde la cabeza por dentro.
 * Se quita sola en cinemáticas, pausa, al morir y al cambiar de personaje, y vuelve después si estaba prendida.
 */

enum { FP_HOLD_MS = 1000 };

static struct {
    bool enabled, toggled;
    uint8_t mode;          // 0 sin cámara, 1 a pie, 2 en vehículo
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
    const uint8_t mode = car ? 2 : 1;
    if (mode != fp.mode || ped != fp.ped) {
        // A pie: los ojos quedan unos 0,65 m encima de la cadera (el centro del personaje) y un poco adelante.
        // Sentado: un poco más abajo y casi sin ir adelante (el volante queda cerca).
        if (mode == 1) CALL(CN_CAM_ATTACH, fp.cam, ped, 0, bits(.13f), bits(.66f), 1);
        else CALL(CN_CAM_ATTACH, fp.cam, ped, 0, bits(.06f), bits(.62f), 1);
        CALL(CN_CAM_FOV, fp.cam, bits(mode == 1 ? 55.0f : 60.0f));
        CALL(CN_CAM_NEAR, fp.cam, bits(.16f));
        CALL(CN_CAM_ACTIVE, fp.cam, 1);
        CALL(CN_CAM_RENDER, 1, 0, 0, 1, 0);
        fp.mode = mode;
        fp.ped = ped;
    }
    uint32_t rot[4] = {0};
    invoke_with_result(CN_GAMEPLAY_ROT, (uint32_t[]){2}, 1, rot);
    // En el carro la cámara del juego mira desde atrás y un poco hacia abajo: se sube unos 6 grados.
    if (mode == 2) rot[0] = fp_add_sixteenths(rot[0], 6 * 16);
    CALL(CN_CAM_ROT, fp.cam, rot[0], rot[1], rot[2], 2);
}
