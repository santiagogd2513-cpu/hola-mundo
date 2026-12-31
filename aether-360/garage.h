/*
 * Aether 360 V2.12: garaje y salto del vehículo.
 *
 * Garaje (Vehículos → Garaje): 10 puestos. «Guardar el vehículo actual» guarda el modelo con todo lo de Los Santos
 * Customs (colores, rines, polarizado, decoración, piezas, turbo, xenón, accesorios) y la placa. En un puesto, A lo
 * saca frente a ti con todo eso y te monta; Y lo borra. Se guarda en «Aether-garaje.bin», junto al plugin (o en la
 * raíz de Hdd1 si no se sabe dónde está), así que sigue ahí al apagar la consola. El archivo lo escribe el hilo del
 * plugin, no el del juego, para que guardar no dé tirones.
 *
 * Salto del vehículo: al volante, L3 (hundir el stick izquierdo hasta que haga clic, que en el juego es el pito) hace
 * saltar el vehículo la altura elegida (2, 5, 10 o 20 m), si tiene las llantas en el suelo. Mientras está activo, L3
 * ya no toca el pito.
 */

enum { GARAGE_SLOTS = 10, GARAGE_MODS = 50, GARAGE_MAGIC = 0x41474152 /* «AGAR» */, GARAGE_VERSION = 1 };

struct GarageCar {
    uint32_t model;
    uint8_t used, primary, secondary, pearl, wheel_color, wheel_type, tint, livery;
    uint8_t turbo, xenon, plate_style, reserved;
    uint16_t extras_on, extras_known;  // bit i: accesorio i+1
    int8_t mods[GARAGE_MODS];          // -1: la pieza de fábrica
    char plate[9];
    uint8_t padding[3];
};

static struct {
    uint32_t magic, version;
    struct GarageCar cars[GARAGE_SLOTS];
} garage;

static uint32_t garage_dirty;  // lo pone el juego, lo limpia el hilo del plugin al escribir
static bool garage_loaded;
enum { GARAGE_TRIES = 5 };
static unsigned garage_load_tries, garage_save_tries;  // V2.22: antes se insistía sin parar
static const char *garage_status;

static const uint8_t jump_heights[] = {0, 2, 5, 10, 20};
enum { JUMP_CHOICES = sizeof jump_heights };
static struct {
    uint8_t choice;     // índice en jump_heights; 0: apagado
    uint16_t buttons;
    uint32_t last_jump;
} car_jump;

static void car_jump_reset(void)
{
    car_jump.buttons = 0;
    car_jump.last_jump = 0;  // la altura elegida se conserva
}

/* ------------------------------------------------------------------ guardar y sacar */

static const char *garage_name(unsigned slot)
{
    const struct GarageCar *c = &garage.cars[slot];
    if (!c->used) return "Vacío";
    for (unsigned i = 0; i < MODEL_COUNT; ++i)
        if (model_hash(vehicle_models[i]) == c->model) return vehicle_models[i];
    return "Vehículo";
}

static void garage_changed(void)
{
    garage.magic = GARAGE_MAGIC;
    garage.version = GARAGE_VERSION;
    __atomic_store_n(&garage_dirty, 1, __ATOMIC_RELEASE);
}

static void garage_store(void)
{
    uint32_t car = vehicles.car;
    if (!car) {
        garage_status = "Ponte al volante del vehículo que quieres guardar";
        return;
    }
    unsigned slot = 0;
    while (slot < GARAGE_SLOTS && garage.cars[slot].used) ++slot;
    if (slot == GARAGE_SLOTS) {
        garage_status = "Garaje lleno: borra uno con Y";
        return;
    }
    struct GarageCar *c = &garage.cars[slot];
    for (unsigned i = 0; i < sizeof *c; ++i) ((unsigned char *)c)[i] = 0;
    c->model = CALL(ENTITY_MODEL, car);
    uint32_t a = 0, b = 0;
    CALL(GET_COLORS, car, (uintptr_t)&a, (uintptr_t)&b);
    c->primary = (uint8_t)a;
    c->secondary = (uint8_t)b;
    CALL(GET_EXTRA_COLORS, car, (uintptr_t)&a, (uintptr_t)&b);
    c->pearl = (uint8_t)a;
    c->wheel_color = (uint8_t)b;
    c->wheel_type = (uint8_t)CALL(GET_WHEEL_TYPE, car);
    c->tint = (uint8_t)CALL(GET_TINT, car);
    c->livery = (uint8_t)CALL(GET_LIVERY, car);
    c->plate_style = (uint8_t)CALL(PLATE_STYLE, car);
    const char *plate = (const char *)(uintptr_t)CALL(PLATE_TEXT, car);
    for (unsigned i = 0; plate && i < 8 && plate[i]; ++i) c->plate[i] = plate[i];
    bool kit = CALL(NUM_KITS, car) != 0;
    if (kit) CALL(MOD_KIT, car, 0);
    for (unsigned slot_mod = 0; slot_mod < GARAGE_MODS; ++slot_mod)
        c->mods[slot_mod] = kit ? (int8_t)CALL(GET_MOD, car, slot_mod) : -1;
    c->turbo = kit && CALL(IS_TOGGLE, car, 18);
    c->xenon = kit && CALL(IS_TOGGLE, car, 22);
    for (unsigned extra = 1; extra <= 12; ++extra) {
        if (!CALL(DOES_EXTRA, car, extra)) continue;
        c->extras_known |= (uint16_t)(1u << (extra - 1));
        if (CALL(EXTRA_ON, car, extra)) c->extras_on |= (uint16_t)(1u << (extra - 1));
    }
    c->used = 1;
    garage_changed();
    garage_status = "Guardado en el garaje";
}

static void garage_delete(unsigned slot)
{
    if (slot >= GARAGE_SLOTS || !garage.cars[slot].used) return;
    garage.cars[slot].used = 0;
    garage_changed();
    garage_status = "Puesto borrado";
}

/* Lo saca frente a ti (lo termina vehicle_tick cuando el modelo carga, y luego llama a garage_apply). */
static void garage_take(unsigned slot, uint32_t time)
{
    if (slot >= GARAGE_SLOTS || !garage.cars[slot].used || vehicles.pending_model) return;
    vehicles.pending_model = garage.cars[slot].model;
    vehicles.garage_slot = (uint8_t)(slot + 1);
    vehicles.spawn_started = time;
    vehicles.status = "Sacando del garaje…";
    CALL(REQUEST_MODEL, vehicles.pending_model);
}

static void garage_apply(uint32_t car, unsigned slot)
{
    const struct GarageCar *c = &garage.cars[slot];
    if (CALL(NUM_KITS, car)) {
        CALL(MOD_KIT, car, 0);
        CALL(WHEEL_TYPE, car, c->wheel_type);  // antes de los rines: cambia la lista de rines
        for (unsigned m = 0; m < GARAGE_MODS; ++m)
            if (c->mods[m] >= 0) CALL(SET_MOD, car, m, (uint32_t)(int32_t)c->mods[m], 0);
        CALL(TOGGLE_MOD, car, 18, c->turbo);
        CALL(TOGGLE_MOD, car, 22, c->xenon);
    }
    CALL(SET_COLORS, car, c->primary, c->secondary);
    CALL(SET_EXTRA_COLORS, car, c->pearl, c->wheel_color);
    if (c->tint != 0xFF) CALL(SET_TINT, car, c->tint);  // 0xFF: el carro no tenía polarizado
    if (CALL(LIVERY_COUNT, car) > c->livery) CALL(SET_LIVERY, car, c->livery);
    for (unsigned extra = 1; extra <= 12; ++extra)
        if (c->extras_known & (1u << (extra - 1)) && CALL(DOES_EXTRA, car, extra))
            CALL(EXTRA, car, extra, !(c->extras_on & (1u << (extra - 1))));  // el juego pide «desactivar»
    if (c->plate[0]) CALL(SET_PLATE_TEXT, car, (uintptr_t)c->plate);
    CALL(SET_PLATE_STYLE, car, c->plate_style);
}

/* ------------------------------------------------------------------ salto */

static void car_jump_tick(uint32_t time, uint16_t buttons, bool free_play)
{
    uint16_t pressed = buttons & ~car_jump.buttons;
    car_jump.buttons = buttons;
    uint32_t car = vehicles.car;
    if (!car_jump.choice || !car || drive.hover) return;
    unsigned vehicle_class = CALL(VEHICLE_CLASS, car);
    if (vehicle_class == CLASS_HELI || vehicle_class == CLASS_PLANE) return;
    CALL(DISABLE_CONTROL, 0, 86, 1);  // L3: pito
    if (!free_play || !(pressed & INPUT_GAMEPAD_LEFT_THUMB) || time - car_jump.last_jump < 700) return;
    if (CALL(IN_AIR, car)) return;
    car_jump.last_jump = time;
    // v = raíz(2·g·h), en cm/s, con g = 981 cm/s².
    unsigned lift = square_root(2u * 981u * jump_heights[car_jump.choice] * 100u);
    struct Vec v = car_velocity(car);
    v.z = (v.z > 0 ? v.z : 0) + (int)lift;
    set_velocity(car, v);
}

/* ------------------------------------------------------------------ archivo (hilo del plugin) */

static char garage_path[160];

static NTSTATUS garage_open(HANDLE *handle, uint32_t access, uint32_t disposition)
{
    unsigned n = 0;
    while (garage_path[n]) ++n;
    ANSI_STRING name = {(uint16_t)n, (uint16_t)(n + 1), garage_path};
    OBJECT_ATTRIBUTES object = {0, &name, 0};
    IO_STATUS_BLOCK io;
    return NtCreateFile(handle, access | SYNCHRONIZE, &object, &io, 0, 0, 0, disposition,
                        FILE_NON_DIRECTORY_FILE | FILE_SYNCHRONOUS_IO_NONALERT);
}

/* La carpeta del plugin, de la ruta con que Dash Launch lo cargó; si no se sabe, la raíz de Hdd1. */
static void garage_locate(HANDLE module)
{
    static const char file[] = "Aether-garaje.bin", fallback[] = "\\Device\\Harddisk0\\Partition1\\";
    unsigned used = 0, slash = 0;
    const LDR_DATA_TABLE_ENTRY *entry = (const LDR_DATA_TABLE_ENTRY *)(uintptr_t)module;
    unsigned bytes = entry ? entry->full_dll_name[0] >> 16 : 0;
    const uint16_t *wide = entry ? (const uint16_t *)(uintptr_t)entry->full_dll_name[1] : NULL;
    for (unsigned i = 0; wide && i < bytes / 2 && used + sizeof file < sizeof garage_path; ++i) {
        char c = wide[i] < 128 ? (char)wide[i] : '_';
        garage_path[used++] = c;
        if (c == '\\') slash = used;
    }
    used = slash;
    if (!used || garage_path[0] != '\\') {
        used = 0;
        for (unsigned i = 0; fallback[i]; ++i) garage_path[used++] = fallback[i];
    }
    for (unsigned i = 0; file[i]; ++i) garage_path[used++] = file[i];
    garage_path[used] = 0;
}

/* Lee el garaje del archivo. true si ya quedó resuelto (leído, o no existe todavía). */
static bool garage_load(void)
{
    HANDLE handle;
    NTSTATUS status = garage_open(&handle, GENERIC_READ, FILE_OPEN);
    if (status == STATUS_OBJECT_NAME_NOT_FOUND) return true;
    if (!NT_SUCCESS(status)) return false;
    static uint8_t buffer[sizeof garage];
    IO_STATUS_BLOCK io;
    uint64_t offset = 0;
    status = NtReadFile(handle, 0, 0, 0, &io, buffer, sizeof buffer, &offset);
    NtClose(handle);
    if (!NT_SUCCESS(status) || io.information != sizeof buffer) return true;  // archivo de otra versión: vacío
    const uint32_t *header = (const uint32_t *)buffer;
    if (header[0] != GARAGE_MAGIC || header[1] != GARAGE_VERSION) return true;
    for (unsigned i = 0; i < sizeof garage; ++i) ((uint8_t *)&garage)[i] = buffer[i];
    return true;
}

static void garage_save(void)
{
    static uint8_t buffer[sizeof garage];
    for (unsigned i = 0; i < sizeof garage; ++i) buffer[i] = ((const uint8_t *)&garage)[i];
    HANDLE handle;
    if (!NT_SUCCESS(garage_open(&handle, GENERIC_WRITE, FILE_OVERWRITE_IF))) {
        if (++garage_save_tries < GARAGE_TRIES)
            __atomic_store_n(&garage_dirty, 1, __ATOMIC_RELEASE);  // se reintenta en la siguiente vuelta
        else
            garage_save_tries = 0;  // hasta el próximo cambio
        return;
    }
    garage_save_tries = 0;
    IO_STATUS_BLOCK io;
    uint64_t offset = 0;
    NtWriteFile(handle, 0, 0, 0, &io, buffer, sizeof buffer, &offset);
    NtClose(handle);
}

/* Cada vuelta (2 s) con el GTA V corriendo, y al salir de él: carga al principio y guarda si algo cambió. */
static void garage_thread_tick(HANDLE module)
{
    if (!garage_path[0]) garage_locate(module);
    if (!garage_loaded && garage_load_tries < GARAGE_TRIES) {
        ++garage_load_tries;
        garage_loaded = garage_load();
        if (garage_loaded) xsdk_plugin_log("Aether: garaje en %s.", garage_path);
    }
    if (garage_loaded && __atomic_exchange_n(&garage_dirty, 0, __ATOMIC_ACQ_REL)) garage_save();
}
