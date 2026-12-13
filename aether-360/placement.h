/*
 * Aether 360 V2.2: colocar el vehículo a mano antes de aparecerlo.
 *
 * En «Aparecer vehículo», X oculta el menú y el carro de la vista previa queda frente al jugador. Stick izquierdo:
 * moverlo (según hacia dónde mira la cámara); stick derecho: girar la cámara alrededor y subirla o bajarla;
 * gatillos: subir (RT) y bajar (LT) el carro; LB/RB: rotarlo; A: aparecerlo ahí; B: volver al menú.
 *
 * Sin coma flotante: la posición se lleva en centímetros enteros y los ángulos en grados con una tabla de senos
 * (×10000).
 */

static void caption(float x, float y, float size, const char *text, bool accent);
static void spawn_vehicle(unsigned row, uint32_t time);
static void box(float x, float y, float w, float h, unsigned r, unsigned g, unsigned b, unsigned a);

static const int16_t sine_table[91] = {0, 175, 349, 523, 698, 872, 1045, 1219, 1392, 1564, 1736, 1908, 2079, 2250, 2419, 2588, 2756, 2924, 3090, 3256, 3420, 3584, 3746, 3907, 4067, 4226, 4384, 4540, 4695, 4848, 5000, 5150, 5299, 5446, 5592, 5736, 5878, 6018, 6157, 6293, 6428, 6561, 6691, 6820, 6947, 7071, 7193, 7314, 7431, 7547, 7660, 7771, 7880, 7986, 8090, 8192, 8290, 8387, 8480, 8572, 8660, 8746, 8829, 8910, 8988, 9063, 9135, 9205, 9272, 9336, 9397, 9455, 9511, 9563, 9613, 9659, 9703, 9744, 9781, 9816, 9848, 9877, 9903, 9925, 9945, 9962, 9976, 9986, 9994, 9998, 10000};

static int place_sine(int degrees)
{
    degrees %= 360;
    if (degrees < 0) degrees += 360;
    if (degrees <= 90) return sine_table[degrees];
    if (degrees <= 180) return sine_table[180 - degrees];
    if (degrees <= 270) return -sine_table[degrees - 180];
    return -sine_table[360 - degrees];
}

static int place_cosine(int degrees) { return place_sine(degrees + 90); }

/* Centímetros enteros a bits de float, y al revés (truncado). */
static uint32_t cm_bits(int cm)
{
    return cm < 0 ? ratio_bits((unsigned)-cm, 100) | UINT32_C(0x80000000) : ratio_bits((unsigned)cm, 100);
}

static int bits_cm(uint32_t raw)
{
    int exponent = (int)((raw >> 23) & 255u) - 127;
    if (exponent < -8) return 0;
    if (exponent > 23) exponent = 23;  // más de 8000 km: no pasa en el mapa
    uint32_t scaled = ((raw & 0x7fffffu) | 0x800000u) * 100u;  // < 2^31
    int shift = 23 - exponent;
    int value = shift >= 32 ? 0 : (int)(scaled >> shift);
    return (raw >> 31) ? -value : value;
}

static struct {
    bool active;
    uint16_t buttons;
    int x, y, z, heading, yaw, height, distance;
    uint32_t ped;
} placing;

static void placement_finish(bool reopen_menu)
{
    if (placing.ped && CALL(ENTITY_EXISTS, placing.ped)) CALL(FREEZE, placing.ped, 0);
    placing.active = false;
    placing.ped = 0;
    if (reopen_menu) menu.open = true;
}

static bool placement_start(void)
{
    uint32_t ped = CALL0(PLAYER_PED_ID);
    if (!ped || !preview.car || !preview.camera || !CALL(ENTITY_EXISTS, preview.car) || CALL(CURRENT_CAR, ped, 0))
        return false;
    uint32_t point[4] = {0};
    invoke_with_result(LOCAL_OFFSET, (uint32_t[]){ped, 0, bits(8), 0}, 4, point);
    placing.x = bits_cm(point[0]);
    placing.y = bits_cm(point[1]);
    placing.z = bits_cm(point[2]) - 20;
    placing.heading = bits_int(CALL(HEADING, ped));
    placing.yaw = placing.heading;
    static const int distances[] = {800, 1400, 3000}, heights[] = {300, 500, 1100};
    placing.distance = distances[preview.frame];
    placing.height = heights[preview.frame];
    placing.buttons = INPUT_GAMEPAD_X;  // la X que abrió el modo no cuenta
    placing.ped = ped;
    placing.active = true;
    CALL(FREEZE, ped, 1);  // el jugador se queda quieto mientras se usan los sticks
    CALL(DETACH_CAM, preview.camera);
    CALL(SET_ALPHA, preview.car, 200, 0);
    menu.open = false;
    return true;
}

static int stick(int16_t value, int range)
{
    int v = value;
    if (v > -7000 && v < 7000) return 0;  // zona muerta
    v += v > 0 ? -7000 : 7000;
    return v * range / (32767 - 7000);
}

static void placement_tick(uint32_t time, const INPUT_GAMEPAD *pad)
{
    if (!preview.car || !preview.camera || !CALL(ENTITY_EXISTS, preview.car) || !CALL(ENTITY_EXISTS, placing.ped)) {
        preview_clear();
        placement_finish(true);
        return;
    }
    const uint16_t buttons = pad ? pad->buttons : 0;
    const uint16_t pressed = buttons & ~placing.buttons;
    placing.buttons = buttons;
    if (pressed & INPUT_GAMEPAD_B) {
        preview_clear();  // la vista previa se vuelve a armar sola en el menú
        placement_finish(true);
        return;
    }
    if (pressed & INPUT_GAMEPAD_A) {
        vehicles.place_x = cm_bits(placing.x);
        vehicles.place_y = cm_bits(placing.y);
        vehicles.place_z = cm_bits(placing.z);
        vehicles.place_heading = int_bits(placing.heading);
        vehicles.placed = true;
        vehicles.spawn_combo = preview.combo + 1;
        preview_clear();
        spawn_vehicle(menu.row, time);
        placement_finish(!vehicles.mount);  // montado: todo cerrado; si no, de vuelta al catálogo
        return;
    }
    if (pad) {
        const int speed = buttons & INPUT_GAMEPAD_LEFT_THUMB ? 90 : 30;  // L3: rápido
        const int side = stick(pad->thumb_lx, speed), forward = stick(pad->thumb_ly, speed);
        const int s = place_sine(placing.yaw), c = place_cosine(placing.yaw);
        // Adelante = hacia donde mira la cámara: (-sen, cos); derecha: (cos, sen).
        placing.x += (side * c - forward * s) / 10000;
        placing.y += (side * s + forward * c) / 10000;
        placing.z += ((int)pad->right_trigger - (int)pad->left_trigger) * 15 / 255;
        placing.yaw -= stick(pad->thumb_rx, 3);
        placing.height -= stick(pad->thumb_ry, 25);
        if (placing.height < 50) placing.height = 50;
        if (placing.height > 3000) placing.height = 3000;
        if (buttons & INPUT_GAMEPAD_LEFT_SHOULDER) placing.heading += 2;
        if (buttons & INPUT_GAMEPAD_RIGHT_SHOULDER) placing.heading -= 2;
        placing.heading = (placing.heading % 360 + 360) % 360;
    }
    CALL(SET_COORDS_NO_OFFSET, preview.car, cm_bits(placing.x), cm_bits(placing.y), cm_bits(placing.z), 0, 0, 0);
    CALL(SET_HEADING, preview.car, int_bits(placing.heading));
    const int s = place_sine(placing.yaw), c = place_cosine(placing.yaw);
    CALL(CAM_COORD, preview.camera, cm_bits(placing.x + s * placing.distance / 10000),
         cm_bits(placing.y - c * placing.distance / 10000), cm_bits(placing.z + placing.height));
    CALL(PREVIEW_POINT, preview.camera, preview.car, 0, 0, 0, 1);

    static const uint8_t controls[] = {22, 23, 24, 25, 27, 29, 30, 31, 37, 44, 59, 60, 71, 72, 73, 74, 75, 85,
                                       172, 173, 174, 175, 201, 202};
    for (unsigned i = 0; i < sizeof controls; ++i) CALL(DISABLE_CONTROL, 0, controls[i], 1);
    box(.5f, .93f, .96f, .075f, 0, 0, 0, 190);
    caption(.035f, .900f, .30f, "Stick izq: mover (L3 rápido)   Stick der: cámara   LT/RT: bajar/subir", false);
    caption(.035f, .930f, .30f, vehicles.mount ? "LB/RB: girar   A: aparecer y montarse   B: volver al menú" :
                                                 "LB/RB: girar   A: aparecer aquí   B: volver al menú", true);
}
