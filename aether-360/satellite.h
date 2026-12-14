/*
 * Aether 360 V2.3: mapa satelital.
 *
 * En vez de una imagen (que sería de Rockstar o de terceros), una cámara del propio juego mirando hacia abajo desde el
 * aire: el mapa 3D real, con la hora y el clima del momento. Se abre con una cinemática de 4 s que sube desde la
 * cámara del jugador y vuelve bajando al cerrarlo.
 *
 * Stick izquierdo: moverse por el mapa. LT/RT: subir y bajar la cámara (80 a 1500 m). A: marcar el destino del GPS
 * en la mira. Y: marcarlo e ir ahí (teletransporte). B: volver.
 *
 * La niebla: mientras el mapa está abierto se pide el modificador de ambiente «aether_satelital» (con la niebla en
 * cero; hay que añadirlo al RPF, ver el README). Si no está, el juego lo ignora. Además se pone el mediodía y al
 * cerrar se devuelve la hora que había.
 *
 * Las nubes (V2.10): por encima de unos 600 m el juego pinta capas de nubes «de altura» (clouds.xml) que tapaban el
 * mapa. Mientras está abierto se quitan todas (UNLOAD_ALL_CLOUD_HATS) y al cerrar se carga una acorde al clima.
 *
 * Sin coma flotante: posición y altura en centímetros enteros (cm_bits/bits_cm de placement.h).
 */

static void help_box(const char *text);
static void number(char text[14], unsigned n, unsigned width, const char *suffix);

enum SatelliteStage { SAT_OFF, SAT_RISE, SAT_CONTROL, SAT_FALL };
enum {
    SAT_RISE_MS = 4000, SAT_FALL_MS = 3000,
    SAT_MIN_HEIGHT = 8000, SAT_MAX_HEIGHT = 150000, SAT_START_HEIGHT = 40000,  // cm sobre el jugador
};

static const char satellite_modifier[] = "aether_satelital";

static struct {
    uint8_t stage;
    bool teleport, marked;
    uint16_t buttons;
    uint32_t started, frozen, from_cam, cam, teleport_at, marked_until, clouds_at;
    unsigned hour, minute;
    int x, y, ground, height;  // cm
} sat;

/* La capa de nubes que se vuelve a poner al cerrar: una que pegue con el clima de ahora. */
static const char *satellite_cloud_hat(void)
{
    switch (CALL0(PREV_WEATHER)) {
    case 0x97AA0A79u: case 0x36A83D84u: return "Clear 01";      // EXTRASUNNY, CLEAR
    case 0xBB898D2Du: return "altostratus";                        // OVERCAST
    case 0x54A69840u: return "RAIN";                               // RAIN
    case 0xB677829Fu: return "Stormy 01";                          // THUNDER
    case 0x6DB1A50Du: return "shower";                             // CLEARING
    case 0xAE737644u: case 0x10DCF4B5u: return "Wispy";           // FOGGY, SMOG
    case 0xEFB6EFF6u: case 0x27EA2814u: case 0x23FB812Bu: case 0xAAC9C895u: return "Snowy 01";  // nieves
    default: return "Cloudy 01";                                   // CLOUDS, NEUTRAL y cualquier otro
    }
}

static void satellite_stream(void)
{
    // Que el juego cargue el mapa alrededor de lo que se ve, no alrededor del jugador.
    CALL(FOCUS_AT, cm_bits(sat.x), cm_bits(sat.y), cm_bits(sat.ground), 0, 0, 0);
    CALL(HD_AREA, cm_bits(sat.x), cm_bits(sat.y), cm_bits(sat.ground), cm_bits(sat.height > 60000 ? 60000 : sat.height));
}

static void satellite_place_camera(uint32_t cam)
{
    CALL(CAM_COORD, cam, cm_bits(sat.x), cm_bits(sat.y), cm_bits(sat.ground + sat.height));
    CALL(SET_CAM_ROT, cam, bits(-89.5f), 0, 0, 2);  // hacia abajo, con el norte arriba
    CALL(PREVIEW_FOV, cam, bits(50));
}

static void satellite_open(uint32_t time)
{
    uint32_t ped = CALL0(PLAYER_PED_ID);
    if (!ped || sat.stage != SAT_OFF || placing.active || travel.tp_entity) return;
    uint32_t here[4] = {0};
    vector_at(COORDS, ped, 0, here);
    sat.x = bits_cm(here[0]);
    sat.y = bits_cm(here[1]);
    sat.ground = bits_cm(here[2]);
    sat.height = SAT_START_HEIGHT;
    sat.hour = CALL0(GET_HOUR) % 24u;
    sat.minute = CALL0(GET_MINUTE) % 60u;
    sat.marked = sat.teleport = false;
    sat.buttons = INPUT_GAMEPAD_A;  // la A que abrió el mapa no cuenta

    // El jugador (o su vehículo) se queda donde está.
    uint32_t car = CALL(CURRENT_CAR, ped, 0);
    sat.frozen = car ? car : ped;
    CALL(FREEZE, sat.frozen, 1);

    // Cámara de salida: exactamente donde está la del juego, así el corte no se nota.
    uint32_t pos[4] = {0}, rot[4] = {0};
    invoke_with_result(CAM_POS, NULL, 0, pos);
    invoke_with_result(CAM_ROT, (uint32_t[]){2}, 1, rot);
    sat.from_cam = CALL(PREVIEW_CREATE, (uintptr_t)"DEFAULT_SCRIPTED_CAMERA", 1);
    sat.cam = CALL(PREVIEW_CREATE, (uintptr_t)"DEFAULT_SCRIPTED_CAMERA", 0);
    if (!sat.from_cam || sat.from_cam == UINT32_MAX || !sat.cam || sat.cam == UINT32_MAX) {
        if (sat.from_cam && sat.from_cam != UINT32_MAX) CALL(PREVIEW_DESTROY, sat.from_cam, 0);
        if (sat.cam && sat.cam != UINT32_MAX) CALL(PREVIEW_DESTROY, sat.cam, 0);
        sat.from_cam = sat.cam = 0;
        CALL(FREEZE, sat.frozen, 0);
        help_box("No se pudo abrir el mapa satelital.");
        return;
    }
    CALL(CAM_COORD, sat.from_cam, pos[0], pos[1], pos[2]);
    CALL(SET_CAM_ROT, sat.from_cam, rot[0], rot[1], rot[2], 2);
    CALL(PREVIEW_FOV, sat.from_cam, CALL0(GAMEPLAY_FOV));
    satellite_place_camera(sat.cam);
    CALL(PREVIEW_RENDER, 1, 0, 0, 1, 0);
    CALL(CAM_INTERP, sat.cam, sat.from_cam, SAT_RISE_MS, 1, 1);  // la cinemática: sube en 4 s

    // Sin niebla (se desvanece durante la subida) y a mediodía.
    CALL(TC_TRANSITION, (uintptr_t)satellite_modifier, bits(4.0f));
    if (menu.clock == NORMAL) CALL(PAUSE_TIME, 1);
    CALL(SET_TIME, 12, 0, 0);
    CALL0(CLOUDS_OFF);  // V2.10: sin las nubes de altura
    sat.clouds_at = time + 2000;
    satellite_stream();

    menu.open = false;
    sat.stage = SAT_RISE;
    sat.started = time;
}

static void satellite_close(uint32_t time, bool ease)
{
    // Vuelve a la cámara del juego bajando (o de golpe, para el teletransporte).
    CALL(PREVIEW_RENDER, 0, ease ? 1 : 0, ease ? SAT_FALL_MS : 0, 1, 0);
    CALL0(TC_CLEAR);
    sat.stage = SAT_FALL;
    sat.started = time;
    if (!ease) sat.started -= SAT_FALL_MS;
}

static void satellite_release(void)
{
    if (sat.cam) CALL(PREVIEW_DESTROY, sat.cam, 0);
    if (sat.from_cam) CALL(PREVIEW_DESTROY, sat.from_cam, 0);
    sat.cam = sat.from_cam = 0;
    CALL0(CLEAR_FOCUS);
    CALL0(CLEAR_HD);
    if (sat.frozen && CALL(ENTITY_EXISTS, sat.frozen)) CALL(FREEZE, sat.frozen, 0);
    sat.frozen = 0;
    CALL(SET_TIME, sat.hour, sat.minute, 0);
    if (menu.clock == NORMAL) CALL(PAUSE_TIME, 0);
    CALL(CLOUD_HAT, (uintptr_t)satellite_cloud_hat(), bits(3.0f));  // V2.10: las nubes vuelven en 3 s
    sat.stage = SAT_OFF;
}

/* Un punto del mundo en la pantalla (para marcar al jugador y el destino). */
static bool satellite_screen(int x, int y, int z, uint32_t *sx, uint32_t *sy)
{
    return CALL(WORLD_TO_SCREEN, cm_bits(x), cm_bits(y), cm_bits(z), (uintptr_t)sx, (uintptr_t)sy) != 0;
}

static void satellite_dot(int x, int y, int z, unsigned r, unsigned g, unsigned b)
{
    uint32_t sx = 0, sy = 0;
    if (!satellite_screen(x, y, z, &sx, &sy)) return;
    CALL(RECT, sx, sy, bits(.016f), bits(.028f), 0, 0, 0, 220, 0);
    CALL(RECT, sx, sy, bits(.011f), bits(.019f), r, g, b, 255, 0);
}

static void satellite_draw(uint32_t time)
{
    // La mira en el centro.
    box(.5f, .5f, .03f, .003f, 255, 255, 255, 230);
    box(.5f, .5f, .0017f, .053f, 255, 255, 255, 230);
    // Tú (azul) y el destino del GPS (rosa).
    uint32_t ped = CALL0(PLAYER_PED_ID);
    if (ped) {
        uint32_t here[4] = {0};
        vector_at(COORDS, ped, 0, here);
        satellite_dot(bits_cm(here[0]), bits_cm(here[1]), bits_cm(here[2]), 90, 160, 255);
    }
    int dx, dy, dz;
    if (find_destination(&dx, &dy, &dz)) satellite_dot(dx * 100, dy * 100, dz * 100, 255, 110, 200);

    char line[14];
    number(line, (unsigned)(sat.height / 100), 1, " m");
    box(.5f, .93f, .96f, .075f, 0, 0, 0, 190);
    caption(.035f, .900f, .30f, "Stick izq: moverte (L3 rápido)   LT/RT: bajar/subir", false);
    caption(.035f, .930f, .30f, "A: marcar destino   Y: ir ahí   B: volver", true);
    caption(.80f, .900f, .30f, line, false);
    if ((int32_t)(time - sat.marked_until) < 0) caption(.42f, .58f, .36f, "Destino marcado", true);
}

static void satellite_control(uint32_t time, const INPUT_GAMEPAD *pad)
{
    const uint16_t buttons = pad ? pad->buttons : 0;
    const uint16_t pressed = buttons & ~sat.buttons;
    sat.buttons = buttons;
    if (pressed & INPUT_GAMEPAD_B) {
        satellite_close(time, true);
        return;
    }
    if (pressed & (INPUT_GAMEPAD_A | INPUT_GAMEPAD_Y)) {
        CALL(NEW_WAYPOINT, cm_bits(sat.x), cm_bits(sat.y));
        sat.marked_until = time + 1500;
        if (pressed & INPUT_GAMEPAD_Y) {
            sat.teleport = true;
            sat.teleport_at = time + 150;  // el destino aparece en el mapa un momento después
            satellite_close(time, false);
            return;
        }
    }
    if (pad) {
        // Más rápido cuanto más alto: a 400 m, el stick a fondo recorre ~2 % de la pantalla por fotograma.
        const int fast = buttons & INPUT_GAMEPAD_LEFT_THUMB ? 3 : 1;
        sat.x += stick(pad->thumb_lx, 100) * sat.height / 5000 * fast;
        sat.y += stick(pad->thumb_ly, 100) * sat.height / 5000 * fast;
        sat.height += ((int)pad->right_trigger - (int)pad->left_trigger) * (sat.height / 100) / 255 * 2;
        if (sat.height < SAT_MIN_HEIGHT) sat.height = SAT_MIN_HEIGHT;
        if (sat.height > SAT_MAX_HEIGHT) sat.height = SAT_MAX_HEIGHT;
    }
    satellite_place_camera(sat.cam);
    if ((time / 500u) % 2u == 0) satellite_stream();
    if ((int32_t)(time - sat.clouds_at) >= 0) {  // cada 2 s, por si el clima las vuelve a poner
        CALL0(CLOUDS_OFF);
        sat.clouds_at = time + 2000;
    }
    satellite_draw(time);
}

/* true mientras el mapa tenga el mando (el menú y las demás funciones esperan). */
static bool satellite_tick(uint32_t time, const INPUT_GAMEPAD *pad)
{
    if (sat.teleport && sat.stage == SAT_OFF && (int32_t)(time - sat.teleport_at) >= 0) {
        sat.teleport = false;
        teleport_start(time, 0);  // al destino recién marcado
    }
    if (sat.stage == SAT_OFF) return false;
    CALL0(HIDE_HUD);
    static const uint8_t controls[] = {22, 23, 24, 25, 27, 29, 30, 31, 37, 44, 59, 60, 71, 72, 73, 74, 75, 85,
                                       172, 173, 174, 175, 201, 202};
    for (unsigned i = 0; i < sizeof controls; ++i) CALL(DISABLE_CONTROL, 0, controls[i], 1);
    const uint32_t elapsed = time - sat.started;
    switch (sat.stage) {
    case SAT_RISE:
        if (elapsed >= SAT_RISE_MS) {
            CALL(PREVIEW_DESTROY, sat.from_cam, 0);
            sat.from_cam = 0;
            sat.stage = SAT_CONTROL;
            sat.buttons = pad ? pad->buttons : 0;
        }
        break;
    case SAT_CONTROL:
        satellite_control(time, pad);
        break;
    case SAT_FALL:
        if (elapsed >= SAT_FALL_MS) satellite_release();
        break;
    }
    return true;
}
