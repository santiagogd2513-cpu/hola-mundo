#include "vehicle_catalog.h"

static void destination_drive_start(void);
static bool torque_class(unsigned vehicle_class);
static void garage_apply(uint32_t car, unsigned slot);

enum { TORQUE_MAX = 1000, KMH_MAX = 999999 };  // V2.11: la velocidad máxima se escribe con el teclado

enum { MODEL_COUNT = sizeof vehicle_models / sizeof *vehicle_models };
static const char *const categories[] = {
    "Todos", "Compactos", "Sedanes", "Camionetas", "Cupés", "Clásicos americanos",
    "Deportivos clásicos", "Deportivos", "Superdeportivos", "Motos", "Todoterrenos",
    "Industriales", "Utilitarios", "Furgonetas", "Bicicletas", "Embarcaciones",
    "Helicópteros", "Aviones", "Servicio", "Emergencias", "Militares", "Comerciales",
    "Trenes y otros"
};
enum { CATEGORY_COUNT = sizeof categories / sizeof *categories };
static const char *const traffic_names[] = {
    "Sin tráfico", "Poco tráfico", "Tráfico normal", "Harto tráfico", "Muchísimo tráfico"
};
static const char *const vehicle_names[] = {
    "Aparecer vehículo", "Los Santos Customs", "Vehículo inmortal",
    "Aceleración", "Velocidad máxima", "Autoconducción", "Mecánicas", "Reparar",
    "Empuje", "Carro perrito", "Carros que recuerda", "Soltar carros perrito", "Conducción",
    "Autorreparación", "Paracaídas del vehículo", "Paracaídas de emergencia", "Lluvia de carros",
    "Garaje", "Salto del vehículo", "Potencia de las luces", "Luces de colores", "Luces también al tráfico",
    "Pegarse al piso", "Trenes"
};

enum ShopRow {
    PRIMARY, SECONDARY, PEARL, WHEEL_PAINT, WHEEL_CLASS, TINT, LIVERY, TURBO, XENON,
    EXTRA_FIRST, EXTRA_LAST = EXTRA_FIRST + 11, PART_FIRST, PART_LAST = PART_FIRST + 37
};
static const char *const shop_names[] = {
    "Pintura primaria", "Pintura secundaria", "Perlado", "Color de rines",
    "Tipo de rines", "Polarizado", "Decoración", "Turbo", "Faros de xenón"
};
static const char *const part_names[] = {
    "Alerón", "Parachoques delantero", "Parachoques trasero", "Faldones", "Escape",
    "Chasis", "Parrilla", "Capó", "Guardabarros izquierdo", "Guardabarros derecho",
    "Techo", "Motor", "Frenos", "Transmisión", "Bocina", "Suspensión",
    "Blindaje", "Rines delanteros", "Rines traseros", "Portaplaca", "Placa decorativa",
    "Interior", "Adornos", "Tablero", "Instrumentos", "Puertas", "Asientos",
    "Volante", "Palanca", "Insignias", "Altavoces", "Maletero", "Hidráulica",
    "Bloque del motor", "Filtro de aire", "Refuerzos", "Cubiertas", "Antenas"
};
static const unsigned char part_slots[] = {
    0,1,2,3,4,5,6,7,8,9,10,11,12,13,14,15,16,23,24,25,26,27,28,29,30,31,32,
    33,34,35,36,37,38,39,40,41,42,43
};

static struct {
    uint32_t car, protected_car, limited_car, auto_car, auto_ped, pending_model, spawn_started;
    uint8_t auto_mode;  // V2.0: 1 normal (80 km/h, semáforos), 2 «cerdo» (sin límite, esquivando todo)
    uint32_t original_top;
    unsigned traffic, torque, kmh, scanned, model_count;
    uint16_t models[MODEL_COUNT], visible[MODEL_COUNT];
    uint8_t classes[MODEL_COUNT];
    unsigned category, visible_count;
    bool immortal;
    uint32_t next_shield;  // V2.13
    const char *status;
    // V2.2: color de fábrica elegido (+1; 0 = el del juego), sitio elegido con «colocar», aparecer montado.
    uint32_t place_x, place_y, place_z, place_heading;
    uint8_t spawn_combo;
    uint8_t garage_slot;  // V2.12: +1 del puesto del garaje que se está sacando (0: ninguno)
    bool placed, mount;
} vehicles = {.torque = 1, .traffic = 2};

static uint32_t model_hash(const char *name)
{
    uint32_t hash = 0;
    for (; *name; ++name) {
        hash += (unsigned char)*name;
        hash += hash << 10;
        hash ^= hash >> 6;
    }
    hash += hash << 3;
    hash ^= hash >> 11;
    return hash + (hash << 15);
}

static uint32_t ratio_bits(unsigned numerator, unsigned denominator)
{
    if (!numerator) return 0;
    int exponent = 0;
    while (numerator >= denominator * 2) { denominator *= 2; ++exponent; }
    while (numerator < denominator) { numerator *= 2; --exponent; }
    uint32_t fraction = 0;
    for (unsigned i = 0, remainder = numerator - denominator; i < 23; ++i) {
        remainder *= 2;
        fraction <<= 1;
        if (remainder >= denominator) { ++fraction; remainder -= denominator; }
    }
    return ((uint32_t)(127 + exponent) << 23) | fraction;
}

static void vehicle_reset(void)
{
    for (unsigned i = 0; i < sizeof vehicles; ++i) ((unsigned char *)&vehicles)[i] = 0;
    vehicles.torque = 1;
    vehicles.traffic = 2;
}

static void stop_autodrive(void)
{
    if (vehicles.auto_ped && CALL(ENTITY_EXISTS, vehicles.auto_ped))
        CALL(CLEAR_TASKS, vehicles.auto_ped);
    vehicles.auto_ped = vehicles.auto_car = 0;
    vehicles.auto_mode = 0;
}

static void fuel_new_vehicle(uint32_t car);

/* V2.13: inmortal de verdad. Además de invencible: a prueba de balas, fuego, explosiones, choques y golpes; sin
 * abolladuras, sin piezas que se caigan, sin ruedas que se partan o se doblen, sin explotar ni prenderse el tanque. */
static void car_shield(uint32_t car, bool protect)
{
    CALL(VEHICLE_INV, car, protect);
    CALL(CAN_BE_DAMAGED, car, !protect);
    CALL(PROOFS, car, protect, protect, protect, protect, protect, protect, protect, protect);
    CALL(COSMETIC_DAMAGE, car, !protect);
    CALL(TYRES_BURST, car, !protect);
    CALL(WHEELS_BREAK, car, !protect);
    CALL(DEFORM_WHEELS, car, !protect);
    CALL(CAR_BREAK, car, !protect);
    CALL(CAR_STRONG, car, protect);
    CALL(HIGH_EXPLOSION, car, !protect);
    CALL(TANK_FIRES, car, protect);
}

static void car_protect(uint32_t car, bool protect)
{
    car_shield(car, protect);
    if (protect) CALL(FIX_CAR, car);
}

/* Cada fotograma: si algo (una misión, un script, los zombis) le bajó la vida, queda como nuevo al instante. Y cada
 * segundo se vuelve a poner todo el blindaje, porque las misiones a veces lo cambian. */
static void car_keep_immortal(uint32_t car, uint32_t time)
{
    uint32_t engine = CALL(GET_ENGINE, car);
    if ((int32_t)engine < (int32_t)bits(1000.0f) || (int32_t)CALL(HEALTH, car) < 1000) {
        CALL(FIX_CAR, car);
        CALL(FIX_DEFORMATION, car);
        CALL(ENGINE_HEALTH, car, bits(1000.0f));
        CALL(TANK_HEALTH, car, bits(1000.0f));
        CALL(SET_HEALTH, car, 1000);
    }
    if ((int32_t)(time - vehicles.next_shield) >= 0) {
        vehicles.next_shield = time + 1000;
        car_shield(car, true);
        CALL(FIX_DEFORMATION, car);  // por si alguna abolladura se coló
    }
}

static void vehicle_tick(uint32_t time)
{
    static const float density[] = {0, .40f, 1, 1.5f, 2.5f};
    if (vehicles.traffic != 2) {
        uint32_t amount = bits(density[vehicles.traffic]);
        CALL(DENSITY, amount);
        CALL(RANDOM_DENSITY, amount);
        CALL(PARKED_DENSITY, amount);
    }
    uint32_t ped = CALL0(PLAYER_PED_ID);
    uint32_t car = ped ? CALL(CURRENT_CAR, ped, 0) : 0;
    vehicles.car = car && CALL(DRIVER, car, UINT32_MAX) == ped ? car : 0;
    // V2.0: ya no se suelta al tocar el mando; solo al bajarse, al llegar o desde el menú.
    if (vehicles.auto_car && vehicles.auto_car != vehicles.car) stop_autodrive();

    uint32_t protected_car = vehicles.immortal ? vehicles.car : 0;
    if (protected_car != vehicles.protected_car) {
        if (vehicles.protected_car && CALL(ENTITY_EXISTS, vehicles.protected_car))
            car_protect(vehicles.protected_car, false);
        vehicles.protected_car = protected_car;
        if (protected_car) car_protect(protected_car, true);
    }
    if (protected_car) car_keep_immortal(protected_car, time);

    uint32_t limited = vehicles.kmh && !vehicles.auto_car ? vehicles.car : 0;
    if (limited != vehicles.limited_car) {
        if (vehicles.limited_car && CALL(ENTITY_EXISTS, vehicles.limited_car))
            CALL(ENTITY_MAX, vehicles.limited_car, vehicles.original_top);
        vehicles.limited_car = limited;
        vehicles.original_top = limited ? CALL(CAR_ESTIMATE, limited) : 0;
    }
    if (limited) CALL(ENTITY_MAX, limited, ratio_bits(vehicles.kmh * 5, 18));
    // V2.11: bicicletas, barcos, helicópteros y aviones aceleran con el empuje de speed.h.
    if (vehicles.car && vehicles.torque > 1 && torque_class(CALL(VEHICLE_CLASS, vehicles.car)))
        CALL(ENGINE_TORQUE, vehicles.car, ratio_bits(vehicles.torque, 1));

    if (!vehicles.pending_model) return;
    if (!ped || time - vehicles.spawn_started >= 7000) {
        vehicles.status = "No se pudo cargar el modelo";
    } else if (CALL(MODEL_LOADED, vehicles.pending_model)) {
        uint32_t point[4] = {0}, heading = CALL(HEADING, ped);
        if (vehicles.placed) {
            point[0] = vehicles.place_x;
            point[1] = vehicles.place_y;
            point[2] = vehicles.place_z;
            heading = vehicles.place_heading;
        } else {
            invoke_with_result(LOCAL_OFFSET, (uint32_t[]){ped, 0, bits(9), bits(1)}, 4, point);
        }
        uint32_t spawned = CALL(NEW_CAR, vehicles.pending_model, point[0], point[1], point[2], heading, 0, 0);
        vehicles.status = spawned ? "Vehículo generado" : "Busca un sitio con espacio";
        if (spawned) {
            if (vehicles.spawn_combo) CALL(COLOR_COMBO, spawned, vehicles.spawn_combo - 1u);
            if (vehicles.garage_slot) garage_apply(spawned, vehicles.garage_slot - 1u);
            if (vehicles.mount || vehicles.garage_slot) CALL(WARP_INTO, ped, spawned, UINT32_MAX);  // -1: el asiento del conductor
            fuel_new_vehicle(spawned);
            CALL(RELEASE_CAR, (uintptr_t)&spawned);
        }
    } else return;
    CALL(RELEASE_MODEL, vehicles.pending_model);
    vehicles.pending_model = 0;
    vehicles.placed = false;
    vehicles.spawn_combo = 0;
    vehicles.garage_slot = 0;
}

static void category_filter(unsigned category)
{
    vehicles.category = category;
    vehicles.visible_count = 0;
    for (unsigned i = 0; i < vehicles.model_count; ++i)
        if (!category || vehicles.classes[i] == category)
            vehicles.visible[vehicles.visible_count++] = vehicles.models[i];
}

static void catalog_scan(void)
{
    unsigned end = vehicles.scanned + 32;
    if (end > MODEL_COUNT) end = MODEL_COUNT;
    for (; vehicles.scanned < end; ++vehicles.scanned) {
        uint32_t hash = model_hash(vehicle_models[vehicles.scanned]);
        if (!CALL(MODEL_BANK, hash) || !CALL(MODEL_VALID, hash)) continue;
        unsigned group = CALL(MODEL_CLASS, hash) + 1;
        if (!group || group >= CATEGORY_COUNT) group = CATEGORY_COUNT - 1;
        vehicles.classes[vehicles.model_count] = group;
        vehicles.models[vehicles.model_count++] = vehicles.scanned;
        if (!vehicles.category || vehicles.category == group)
            vehicles.visible[vehicles.visible_count++] = vehicles.scanned;
    }
}

static const char *catalog_label(unsigned row)
{
    if (row < vehicles.visible_count) return vehicle_models[vehicles.visible[row]];
    return vehicles.scanned < MODEL_COUNT ? "Buscando modelos…" : "Sin modelos disponibles";
}

static void spawn_vehicle(unsigned row, uint32_t time)
{
    if (row >= vehicles.visible_count || vehicles.pending_model) {
        if (!vehicles.pending_model) vehicles.placed = false, vehicles.spawn_combo = 0;  // no se generó: sin restos
        return;
    }
    vehicles.pending_model = model_hash(catalog_label(row));
    vehicles.spawn_started = time;
    vehicles.status = "Cargando vehículo…";
    CALL(REQUEST_MODEL, vehicles.pending_model);
}

static unsigned wrapped(int value, int step, unsigned count)
{
    int index = (value + step) % (int)count;
    return (unsigned)(index < 0 ? index + (int)count : index);
}

static const char *paint_label(int index)
{
    switch (index) {
    case 0: return "Negro";
    case 4: return "Plata";
    case 11: return "Antracita";
    case 27: return "Rojo";
    case 28: return "Rojo Torino";
    case 29: return "Rojo Fórmula";
    case 38: return "Naranja";
    case 49: return "Verde oscuro";
    case 53: return "Verde carreras";
    case 62: return "Azul oscuro";
    case 64: return "Azul";
    case 88: return "Amarillo";
    case 107: return "Crema";
    case 111: return "Blanco";
    case 112: return "Blanco hielo";
    case 120: return "Cromo";
    default: return NULL;
    }
}

static const char *part_label(unsigned row)
{
    if (row < EXTRA_FIRST) return shop_names[row];
    if (row <= EXTRA_LAST) return "Accesorio de carrocería";
    return part_names[row - PART_FIRST];
}

static int shop_value(uint32_t car, unsigned row, int *count)
{
    uint32_t first = 0, second = 0;
    *count = 0;
    if (!car) return 0;
    if (row <= WHEEL_PAINT) {
        CALL(row <= SECONDARY ? GET_COLORS : GET_EXTRA_COLORS, car, (uintptr_t)&first, (uintptr_t)&second);
        *count = 160;
        return (row & 1u) ? (int)second : (int)first;
    }
    if (row == WHEEL_CLASS) { *count = 8; return CALL(GET_WHEEL_TYPE, car); }
    if (row == TINT) { *count = 7; return CALL(GET_TINT, car); }
    if (row == LIVERY) {
        *count = (int)CALL(LIVERY_COUNT, car);
        return (int)CALL(GET_LIVERY, car);
    }
    if (row == TURBO || row == XENON) {
        *count = CALL(NUM_KITS, car) ? 2 : 0;
        return CALL(IS_TOGGLE, car, row == TURBO ? 18 : 22);
    }
    if (row <= EXTRA_LAST) {
        unsigned extra = row - EXTRA_FIRST + 1;
        *count = CALL(DOES_EXTRA, car, extra) ? 2 : 0;
        return CALL(EXTRA_ON, car, extra);
    }
    unsigned slot = part_slots[row - PART_FIRST];
    int mods = (int)CALL(NUM_MODS, car, slot);
    *count = mods > 0 ? mods + 1 : 0;
    return (int)CALL(GET_MOD, car, slot) + 1;
}

static void shop_adjust(unsigned row, int step)
{
    uint32_t car = vehicles.car;
    int count;
    int old = shop_value(car, row, &count);
    if (count <= 0) return;
    unsigned choice = wrapped(old, step, (unsigned)count);
    uint32_t first = 0, second = 0;
    if (row <= WHEEL_PAINT) {
        CALL(row <= SECONDARY ? GET_COLORS : GET_EXTRA_COLORS, car, (uintptr_t)&first, (uintptr_t)&second);
        if (row & 1u) second = choice;
        else first = choice;
        CALL(row <= SECONDARY ? SET_COLORS : SET_EXTRA_COLORS, car, first, second);
    } else if (row == WHEEL_CLASS) CALL(WHEEL_TYPE, car, choice);
    else if (row == TINT) CALL(SET_TINT, car, choice);
    else if (row == LIVERY) CALL(SET_LIVERY, car, choice);
    else if (row == TURBO || row == XENON) CALL(TOGGLE_MOD, car, row == TURBO ? 18 : 22, choice);
    else if (row <= EXTRA_LAST) CALL(EXTRA, car, row - EXTRA_FIRST + 1, !choice);
    else CALL(SET_MOD, car, part_slots[row - PART_FIRST], choice - 1, 0);
}

/* V2.0: el menú pasa de No a Normal, de Normal a Cerdo y de Cerdo a No. */
static void autodrive_toggle(void)
{
    if (vehicles.auto_car) {
        if (vehicles.auto_mode == 1) {
            vehicles.auto_mode = 2;
            destination_drive_start();
        } else stop_autodrive();
        return;
    }
    if (!vehicles.car || !CALL(IS_ROAD_CAR, CALL(ENTITY_MODEL, vehicles.car))) {
        vehicles.status = "Conduce un auto para usar esta opción";
        return;
    }
    vehicles.auto_ped = CALL0(PLAYER_PED_ID);
    vehicles.auto_car = vehicles.car;
    vehicles.auto_mode = 1;
    // V1.4: va al destino del GPS (marca, misión o marcador con ruta) a 80 km/h y para en los semáforos.
    destination_drive_start();
}
