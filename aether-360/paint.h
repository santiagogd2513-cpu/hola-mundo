/*
 * Aether 360 V2.19: la lista de colores.
 *
 * En «Aparecer vehículo», Y sobre un vehículo abre todas las pinturas del juego (colors.h); el de la vista previa se va
 * pintando al recorrerlas y A lo saca así. En Los Santos Customs, Y sobre una de las cuatro filas de pintura abre la misma
 * lista para el vehículo que manejas. LB/RB elige qué se pinta. El color se recuerda para ese modelo hasta pintar otro.
 */

enum PaintPart { PAINT_ALL, PAINT_PRIMARY, PAINT_SECONDARY, PAINT_PEARL, PAINT_WHEELS, PAINT_PARTS };

static struct {
    uint32_t model;       // el modelo pintado desde el catálogo
    bool on;              // tiene un color de la lista (si no, el de fábrica)
    bool shop;            // la lista se abrió desde Los Santos Customs
    uint8_t part;
    uint8_t color[4];     // primario, secundario, perlado y rines
    uint16_t row[PAINT_PARTS];
    unsigned back;        // fila del catálogo a la que se vuelve
    uint32_t repeat_at;
} paint;

static void paint_reset(void)
{
    for (unsigned i = 0; i < sizeof paint; ++i) ((unsigned char *)&paint)[i] = 0;
}

static bool paint_chosen(uint32_t model)
{
    return paint.on && model && paint.model == model;
}

static void paint_put(uint32_t car)
{
    CALL(SET_COLORS, car, paint.color[0], paint.color[1]);
    CALL(SET_EXTRA_COLORS, car, paint.color[2], paint.color[3]);
}

/* Al generar un vehículo del catálogo: si se le eligió color en la lista, sale así. */
static void paint_spawned(uint32_t car, uint32_t model)
{
    if (paint_chosen(model)) paint_put(car);
}

static uint32_t paint_target(void)
{
    uint32_t car = paint.shop ? vehicles.car : preview.car;
    return car && CALL(ENTITY_EXISTS, car) ? car : 0;
}

/* La fila de un color; con brillo, primero la que tenga los dos iguales. */
static uint16_t paint_find(unsigned color, unsigned shine)
{
    unsigned found = 0;
    for (unsigned i = PAINT_ROWS; i--; ) {
        if (paints[i].color != color) continue;
        if (paints[i].shine == shine) {
            while (i && paints[i - 1].color == color && paints[i - 1].shine == shine) --i;
            return (uint16_t)i;
        }
        found = i;
    }
    return (uint16_t)found;
}

static bool paint_read(void)
{
    uint32_t car = paint_target();
    if (!car) return false;
    uint32_t values[4] = {0};
    CALL(GET_COLORS, car, (uintptr_t)&values[0], (uintptr_t)&values[1]);
    CALL(GET_EXTRA_COLORS, car, (uintptr_t)&values[2], (uintptr_t)&values[3]);
    for (unsigned i = 0; i < 4; ++i) paint.color[i] = values[i] < PAINT_COLORS ? (uint8_t)values[i] : 0;
    paint.row[PAINT_ALL] = paint.row[PAINT_PRIMARY] = paint_find(paint.color[0], paint.color[2]);
    paint.row[PAINT_SECONDARY] = paint_find(paint.color[1], paint.color[2]);
    paint.row[PAINT_PEARL] = paint_find(paint.color[2], paint.color[2]);
    paint.row[PAINT_WHEELS] = paint_find(paint.color[3], paint.color[2]);
    return true;
}

static void paint_choose(unsigned row)
{
    uint32_t car = paint_target();
    if (!car || row >= PAINT_ROWS) return;
    const uint8_t color = paints[row].color;
    paint.row[paint.part] = (uint16_t)row;
    switch (paint.part) {
    case PAINT_ALL:
        paint.color[1] = color;
        paint.row[PAINT_PRIMARY] = paint.row[PAINT_SECONDARY] = (uint16_t)row;
        __attribute__((fallthrough));  // y el primario con su brillo
    case PAINT_PRIMARY:
        paint.color[0] = color;
        paint.color[2] = paints[row].shine;
        paint.row[PAINT_PEARL] = paint_find(paint.color[2], paint.color[2]);
        if (paint.part == PAINT_PRIMARY) paint.row[PAINT_ALL] = (uint16_t)row;
        break;
    case PAINT_SECONDARY: paint.color[1] = color; break;
    case PAINT_PEARL: paint.color[2] = color; break;
    case PAINT_WHEELS: paint.color[3] = color; break;
    }
    if (!paint.shop) paint.on = true;
    paint_put(car);
}

/* Prepara la pintura del vehículo de la vista previa con lo que trae puesto. */
static bool paint_begin(void)
{
    paint.shop = false;
    if (!paint_target()) return false;
    if (!paint_chosen(preview.model)) {
        paint.model = preview.model;
        paint.on = false;
        return paint_read();
    }
    return true;
}

/* LB/RB en el catálogo: primero las combinaciones de fábrica de ese modelo y después todas las pinturas del juego. */
static void paint_cycle(int step)
{
    if (!paint_begin()) return;
    const unsigned factory = preview.colors ? preview.colors : 1;
    unsigned now = wrapped(paint.on ? (int)(factory + paint.row[PAINT_ALL]) : preview.combo, step, factory + PAINT_ROWS);
    if (now >= factory) {
        paint.part = PAINT_ALL;
        paint_choose(now - factory);
        return;
    }
    paint.on = false;
    preview.combo = (uint8_t)now;
    CALL(COLOR_COMBO, preview.car, now);
}

static unsigned paint_jump(unsigned row, int step)  // al principio del grupo anterior o siguiente
{
    const unsigned group = paints[row].group;
    if (step > 0) {
        while (row < PAINT_ROWS && paints[row].group == group) ++row;
        return row % PAINT_ROWS;
    }
    if (!row || paints[row - 1].group != group) row = row ? row - 1 : PAINT_ROWS - 1;
    while (row && paints[row - 1].group == paints[row].group) --row;
    return row;
}
