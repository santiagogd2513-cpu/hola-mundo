/*
 * Camello 360 V1.2: trabajos.
 *
 * Dentro de un bus o un camión (de conductor), X tocada abre el menú de trabajos; mientras está abierto el juego no
 * recibe nada del mando (Michael no tira una granada eligiendo ruta).
 *   - Buses (bus, airbus, coach, tourbus, rentalbus, pbus): rutas con paraderos. GPS paradero por paradero; en cada
 *     uno hay que parar y esperar a que suban y bajen los pasajeros. Paga al terminar la ruta.
 *   - Tractomulas (phantom, packer, hauler): cargas con remolque. GPS al patio de carga; al llegar aparece el
 *     remolque, se engancha, GPS al destino, se para ahí y se suelta. Paga al entregar.
 *   - Camiones chiquitos (mule, benson, pounder, boxville): cargar en una bodega y descargar en otra.
 * La plata va al personaje que esté jugando (SP0/SP1/SP2_TOTAL_CASH, la misma que cobra la gasolina).
 *
 * Sin coma flotante en tiempo de ejecución: posiciones en metros enteros o en dieciseisavos (fuel_fixed), y a los
 * natives los números van como bits de float (fuel_int_f o constantes).
 */

enum JobKind { JV_NONE, JV_BUS, JV_TRACTOR, JV_TRUCK };

/* Lo que cambia el que incluye este archivo (la title update): el nombre del menú, vehículos propios, puertas y el descuento por golpes. */
#ifndef JOB_BRAND
#define JOB_BRAND "CAMELLO 360"
#endif
#ifndef JOB_KIND_OWN
#define JOB_KIND_OWN(model) JV_NONE
#endif
#ifndef JOB_BUS_DOORS
#define JOB_BUS_DOORS(car, open) ((void)0)
#endif
#ifndef JOB_STARTED
#define JOB_STARTED(car) ((void)0)
#define JOB_TRAILER_READY(trailer) ((void)0)
#define JOB_DISCOUNT(car, trailer, pay) 0u
#endif

static const uint32_t job_bus_models[] = {
    UINT32_C(0xD577C962), UINT32_C(0x4C80EB0E), UINT32_C(0x84718D34),  // bus, airbus, coach
    UINT32_C(0x73B1C3CB), UINT32_C(0xBE819C63), UINT32_C(0x885F3671),  // tourbus, rentalbus, pbus
};
static const uint32_t job_tractor_models[] = {
    UINT32_C(0x809AA4CB), UINT32_C(0x21EEE87D), UINT32_C(0x5A82F9AE),  // phantom, packer, hauler
};
static const uint32_t job_truck_models[] = {
    UINT32_C(0x35ED670B), UINT32_C(0xC1632BEB), UINT32_C(0x7A61B330),  // mule, mule2, benson
    UINT32_C(0x7DE35E7D), UINT32_C(0x898ECCEA), UINT32_C(0xF21B33BE),  // pounder, boxville, boxville2
    UINT32_C(0x07405E08),                                              // boxville3
};

typedef struct { int16_t x, y, z; const char *name; } JobPlace;

/* Sitios junto a la vía: casi todos son las gasolineras de shared/fuel_core.h (con su barrio). */
enum {
    P_LEGION, P_LITTLE_SEOUL, P_VESPUCCI, P_DAVIS, P_STRAWBERRY, P_LA_MESA, P_AIRPORT, P_CHAMBERLAIN,
    P_PACIFIC_BLUFFS, P_MORNINGWOOD, P_VINEWOOD, P_MIRROR_PARK, P_TATAVIAM, P_SENORA, P_SANDY, P_GRAPESEED,
    P_PALETO_EAST, P_PALETO_BAY, P_PALETO, P_HARMONY, P_ROUTE68_A, P_ROUTE68_B, P_ROUTE68_C, P_ZANCUDO,
    P_PORT, P_SANDY_AIRFIELD, P_PALETO_SOUTH, P_EL_BURRO, P_SENORA_NORTH, P_BANHAM, P_STRAWBERRY_WEST,
    P_SANDY_AIRFIELD_ROAD,
};
static const JobPlace job_places[] = {
    [P_LEGION] = {195, -933, 30, "Plaza Legión"},
    [P_LITTLE_SEOUL] = {-725, -935, 19, "Little Seoul"},
    [P_VESPUCCI] = {-526, -1211, 18, "Vespucci"},
    [P_DAVIS] = {-70, -1762, 30, "Davis"},
    [P_STRAWBERRY] = {266, -1261, 29, "Strawberry"},
    [P_LA_MESA] = {820, -1029, 26, "La Mesa"},
    [P_AIRPORT] = {-1037, -2737, 20, "Aeropuerto"},
    [P_CHAMBERLAIN] = {177, -1562, 29, "Chamberlain Hills"},
    [P_PACIFIC_BLUFFS] = {-2096, -320, 13, "Pacific Bluffs"},
    [P_MORNINGWOOD] = {-1438, -277, 46, "Morningwood"},
    [P_VINEWOOD] = {621, 269, 103, "Vinewood"},
    [P_MIRROR_PARK] = {1181, -331, 69, "Mirror Park"},
    [P_TATAVIAM] = {2581, 362, 108, "Tataviam"},
    [P_SENORA] = {2540, 2594, 38, "Desierto de Senora"},
    [P_SANDY] = {2005, 3774, 32, "Sandy Shores"},
    [P_GRAPESEED] = {1687, 4929, 42, "Grapeseed"},
    [P_PALETO_EAST] = {1701, 6416, 33, "Carretera de Paleto"},
    [P_PALETO_BAY] = {180, 6603, 32, "Paleto Bay"},
    [P_PALETO] = {-276, 6226, 32, "Paleto (centro)"},
    [P_HARMONY] = {1207, 2660, 38, "Harmony"},
    [P_ROUTE68_A] = {1040, 2671, 40, "Ruta 68 (este)"},
    [P_ROUTE68_B] = {264, 2607, 45, "Ruta 68"},
    [P_ROUTE68_C] = {49, 2779, 58, "Ruta 68 (oeste)"},
    [P_ZANCUDO] = {-2555, 2334, 33, "Lago Zancudo"},
    [P_PORT] = {1146, -3003, 6, "Puerto de Los Santos"},
    [P_SANDY_AIRFIELD] = {1747, 3273, 42, "Aeródromo de Sandy"},
    [P_PALETO_SOUTH] = {-94, 6420, 31, "Paleto (sur)"},
    [P_EL_BURRO] = {1209, -1403, 35, "El Burro Heights"},
    [P_SENORA_NORTH] = {2680, 3264, 55, "Senora (norte)"},
    [P_BANHAM] = {-1800, 804, 139, "Cañón Banham"},
    [P_STRAWBERRY_WEST] = {-319, -1472, 31, "Strawberry (oeste)"},
    [P_SANDY_AIRFIELD_ROAD] = {1784, 3331, 41, "Entrada del aeródromo"},
};

enum { JOB_MAX_STOPS = 8 };
typedef struct {
    const char *name;
    uint8_t count;
    uint8_t stops[JOB_MAX_STOPS];
} JobRoute;

static const JobRoute job_routes[] = {
    {"Urbana Centro", 7, {P_LEGION, P_LITTLE_SEOUL, P_VESPUCCI, P_DAVIS, P_STRAWBERRY, P_LA_MESA, P_LEGION}},
    {"Aeropuerto Express", 5, {P_LEGION, P_VESPUCCI, P_AIRPORT, P_CHAMBERLAIN, P_LEGION}},
    {"Playa - Vinewood", 6, {P_PACIFIC_BLUFFS, P_MORNINGWOOD, P_LITTLE_SEOUL, P_LEGION, P_VINEWOOD, P_MIRROR_PARK}},
    {"Intermunicipal Sandy", 5, {P_LEGION, P_MIRROR_PARK, P_TATAVIAM, P_SENORA, P_SANDY}},
    {"Ruta del Norte", 5, {P_SANDY, P_GRAPESEED, P_PALETO_EAST, P_PALETO_BAY, P_PALETO}},
    {"Ruta 68", 5, {P_HARMONY, P_ROUTE68_A, P_ROUTE68_B, P_ROUTE68_C, P_ZANCUDO}},
    {"Circular Sur", 6, {P_DAVIS, P_CHAMBERLAIN, P_STRAWBERRY, P_EL_BURRO, P_LA_MESA, P_DAVIS}},
    {"Vinewood - Mirror Park", 5, {P_VINEWOOD, P_MIRROR_PARK, P_LA_MESA, P_LEGION, P_VINEWOOD}},
    {"Costera Banham", 4, {P_PACIFIC_BLUFFS, P_BANHAM, P_ZANCUDO, P_ROUTE68_C}},
    {"Aeropuerto - Playa", 5, {P_AIRPORT, P_VESPUCCI, P_LITTLE_SEOUL, P_MORNINGWOOD, P_PACIFIC_BLUFFS}},
    {"Sandy - Grapeseed", 4, {P_SANDY_AIRFIELD_ROAD, P_SANDY, P_SENORA_NORTH, P_GRAPESEED}},
    {"Gran Expreso del Norte", 8, {P_LEGION, P_MIRROR_PARK, P_TATAVIAM, P_SENORA, P_SANDY, P_GRAPESEED, P_PALETO_EAST, P_PALETO_BAY}},
    {"Barrios del Sur", 6, {P_STRAWBERRY_WEST, P_DAVIS, P_CHAMBERLAIN, P_STRAWBERRY, P_LEGION, P_LITTLE_SEOUL}},
};
enum { JOB_ROUTES = sizeof job_routes / sizeof *job_routes };

typedef struct {
    const char *name;
    uint32_t trailer;  // 0: camión chiquito (sin remolque)
    uint8_t from, to;
    uint16_t rate;     // $ por km
} JobCargo;

static const JobCargo job_cargos[] = {
    {"Gasolina para Sandy Shores", UINT32_C(0xD46F4737), P_PORT, P_SANDY, 120},          // tanker
    {"Gasolina para Mirror Park", UINT32_C(0xD46F4737), P_PORT, P_MIRROR_PARK, 120},     // tanker
    {"Contenedor al aeródromo", UINT32_C(0x806EFBEE), P_PORT, P_SANDY_AIRFIELD, 100},   // docktrailer
    {"Troncos al puerto", UINT32_C(0x782A236D), P_PALETO, P_PORT, 95},                  // trailerlogs
    {"Mercancía a Paleto Bay", UINT32_C(0xCBB2BE0E), P_AIRPORT, P_PALETO_BAY, 100},     // trailers
    {"Carga plana a Harmony", UINT32_C(0xAF62F6B2), P_PORT, P_HARMONY, 90},             // trflat
    {"Carros nuevos (niñera)", UINT32_C(0x7CAB34D0), P_PORT, P_MORNINGWOOD, 140},      // tr4
    {"Gasolina para Paleto Bay", UINT32_C(0xD46F4737), P_PORT, P_PALETO_BAY, 120},      // tanker
    {"Gasolina para Davis", UINT32_C(0xD46F4737), P_PORT, P_DAVIS, 120},                // tanker
    {"Gasolina para la Ruta 68", UINT32_C(0xD46F4737), P_EL_BURRO, P_ROUTE68_B, 120},   // tanker
    {"Contenedor de regreso al puerto", UINT32_C(0x806EFBEE), P_SANDY_AIRFIELD_ROAD, P_PORT, 100},
    {"Troncos al aserradero de Paleto", UINT32_C(0x782A236D), P_ZANCUDO, P_PALETO_SOUTH, 95},
    {"Mercancía a Harmony", UINT32_C(0xCBB2BE0E), P_PORT, P_HARMONY, 100},              // trailers
    {"Refrigerado a Grapeseed", UINT32_C(0xA1DA3C91), P_PORT, P_GRAPESEED, 110},        // trailers2
    {"Mudanza grande a Vinewood", UINT32_C(0x8548036D), P_AIRPORT, P_VINEWOOD, 105},    // trailers3
    {"Carga plana a Tataviam", UINT32_C(0xAF62F6B2), P_PORT, P_TATAVIAM, 90},           // trflat
    {"Carros nuevos para Sandy", UINT32_C(0x7CAB34D0), P_PORT, P_SANDY, 140},           // tr4
    {"Tráiler de televisión a Vinewood", UINT32_C(0x967620BE), P_AIRPORT, P_VINEWOOD, 115}, // tvtrailer
};
enum { JOB_CARGOS = sizeof job_cargos / sizeof *job_cargos };

static const JobCargo job_parcels[] = {
    {"Paquetes a Vinewood", 0, P_PORT, P_VINEWOOD, 70},
    {"Trasteo a Pacific Bluffs", 0, P_DAVIS, P_PACIFIC_BLUFFS, 75},
    {"Víveres para Sandy Shores", 0, P_LA_MESA, P_SANDY, 70},
    {"Repuestos para Paleto", 0, P_HARMONY, P_PALETO_SOUTH, 70},
    {"Electrodomésticos a El Burro", 0, P_LEGION, P_EL_BURRO, 75},
    {"Mercado para Paleto Bay", 0, P_GRAPESEED, P_PALETO_BAY, 70},
    {"Paquetes del aeropuerto", 0, P_AIRPORT, P_MORNINGWOOD, 70},
    {"Trasteo a Mirror Park", 0, P_STRAWBERRY_WEST, P_MIRROR_PARK, 75},
    {"Repuestos para Sandy", 0, P_EL_BURRO, P_SANDY_AIRFIELD_ROAD, 70},
    {"Pedido a Cañón Banham", 0, P_LITTLE_SEOUL, P_BANHAM, 80},
    {"Encomiendas a Chamberlain", 0, P_VESPUCCI, P_CHAMBERLAIN, 70},
    {"Víveres para la Ruta 68", 0, P_HARMONY, P_ROUTE68_C, 70},
};
enum { JOB_PARCELS = sizeof job_parcels / sizeof *job_parcels };

/* Azul: el color de las rutas de trabajo/misión secundaria (el GPS se pinta del color del punto). */
enum { JOB_BLIP_BLUE = 3 };

enum JobStep { JS_GO, JS_WAIT, JS_TRAILER_SPAWN, JS_TRAILER_HOOK, JS_DELIVER, JS_DONE };
enum { STOP_WAIT_MS = 6000, LOAD_WAIT_MS = 8000, DROP_WAIT_MS = 2000, SPAWN_RADIUS = 220 };

static struct {
    bool open;
    enum JobKind menu_kind;
    uint8_t row;
    uint32_t opened_at;

    bool active;
    enum JobKind kind;
    uint8_t index, stop;
    enum JobStep step;
    uint32_t vehicle, trailer, blip, blip_target;  // blip_target: 1 + sitio, o el remolque
    uint32_t wait_since, still_since, model_since;
    bool model_requested, snapped, lost_told, reverse;
    int16_t target[3];
    uint32_t pay;
    const char *notice;
    uint32_t notice_until;
} job;

/* ---------------------------------------------------------------- utilidades */

static enum JobKind job_vehicle_kind(uint32_t car)
{
    if (!car) return JV_NONE;
    const uint32_t model = CALL(CN_MODEL, car);
    const enum JobKind own = JOB_KIND_OWN(model);
    if (own != JV_NONE) return own;
    for (unsigned i = 0; i < sizeof job_bus_models / sizeof *job_bus_models; ++i)
        if (model == job_bus_models[i]) return JV_BUS;
    for (unsigned i = 0; i < sizeof job_tractor_models / sizeof *job_tractor_models; ++i)
        if (model == job_tractor_models[i]) return JV_TRACTOR;
    for (unsigned i = 0; i < sizeof job_truck_models / sizeof *job_truck_models; ++i)
        if (model == job_truck_models[i]) return JV_TRUCK;
    return JV_NONE;
}

static uint32_t job_isqrt(uint32_t n)
{
    uint32_t root = 0, bit = UINT32_C(1) << 30;
    while (bit > n) bit >>= 2;
    while (bit) {
        if (n >= root + bit) { n -= root + bit; root = (root >> 1) + bit; }
        else root >>= 1;
        bit >>= 2;
    }
    return root;
}

/* Metros en línea recta (plano) entre dos sitios. */
static uint32_t job_meters(int ax, int ay, int bx, int by)
{
    int32_t dx = ax - bx, dy = ay - by;
    if (dx < 0) dx = -dx;
    if (dy < 0) dy = -dy;
    return job_isqrt((uint32_t)(dx * dx) + (uint32_t)(dy * dy));
}

/* Descarte rápido (sin raíz): fuera del cuadro de m metros. */
static bool job_beyond(int32_t ax, int32_t ay, int32_t bx, int32_t by, int32_t m)
{
    return ax - bx > m || bx - ax > m || ay - by > m || by - ay > m;
}

/* Por carretera se anda más que en línea recta: x1,3. */
static uint32_t job_road(uint32_t straight) { return straight * 13u / 10u; }

static uint32_t job_place_meters(unsigned a, unsigned b)
{
    return job_meters(job_places[a].x, job_places[a].y, job_places[b].x, job_places[b].y);
}

/* Cada ruta se puede hacer de ida o de vuelta (los paraderos al revés). */
static unsigned job_route_stop(const JobRoute *r, unsigned i, bool reverse)
{
    return r->stops[reverse ? r->count - 1u - i : i];
}

static uint32_t job_route_meters(const JobRoute *r)
{
    uint32_t total = 0;
    for (unsigned i = 1; i < r->count; ++i) total += job_place_meters(r->stops[i - 1], r->stops[i]);
    return job_road(total);
}

static uint32_t job_route_pay(const JobRoute *r) { return job_route_meters(r) * 70u / 1000u + r->count * 15u; }
static uint32_t job_cargo_meters(const JobCargo *c) { return job_road(job_place_meters(c->from, c->to)); }
static uint32_t job_cargo_pay(const JobCargo *c) { return job_cargo_meters(c) * c->rate / 1000u + 50u; }

/* Minutos aproximados: bus a 40 km/h (con paraderos), camiones a 55 km/h. */
static uint32_t job_minutes(uint32_t meters, unsigned kmh) { return (meters * 60u / 1000u + kmh - 1u) / kmh + 1u; }

static void job_append(char *text, unsigned *n, unsigned size, const char *add) { fuel_append(text, n, size, add); }
static void job_append_number(char *text, unsigned *n, unsigned size, unsigned v) { fuel_append_number(text, n, size, v); }

static void job_append_km(char *text, unsigned *n, unsigned size, uint32_t meters)
{
    job_append_number(text, n, size, meters / 1000u);
    job_append(text, n, size, ",");
    job_append_number(text, n, size, (meters % 1000u) / 100u);
    job_append(text, n, size, " km");
}

static void job_box(uint32_t x, uint32_t y, uint32_t w, uint32_t h, unsigned r, unsigned g, unsigned b, unsigned a)
{
    CALL(CN_RECT, x, y, w, h, r, g, b, a, 0);
}

static void job_text(uint32_t x, uint32_t y, uint32_t size, const char *text, unsigned r, unsigned g, unsigned b)
{
    CALL(CN_TEXT_FONT, 0);
    CALL(CN_TEXT_SCALE, size, size);
    CALL(CN_TEXT_COLOUR, r, g, b, 255);
    CALL(CN_TEXT_BEGIN, (uintptr_t)"STRING");
    CALL(CN_TEXT_ADD, (uintptr_t)text);
    CALL(CN_TEXT_END, x, y, 0);
}

/* El degradado de Aether (rosa → morado → azul → cian) para la fila elegida. */
static void job_text_selected(uint32_t x, uint32_t y, uint32_t size, const char *text, uint32_t time)
{
    static const int colors[][3] = {{255, 125, 205}, {216, 125, 255}, {165, 112, 241}, {102, 153, 255}, {95, 240, 255}};
    unsigned phase = (time / 360u) % 8u;
    unsigned start = phase < 4 ? phase : 8 - phase;
    unsigned end = phase < 4 ? start + 1 : start - 1;
    int progress = (int)(time % 360u);
    unsigned rgb[3];
    for (unsigned i = 0; i < 3; ++i) rgb[i] = (unsigned)(colors[start][i] + (colors[end][i] - colors[start][i]) * progress / 360);
    job_text(x, y, size, text, rgb[0], rgb[1], rgb[2]);
}

#ifndef JOB_OWN_HELP  // la title update parte los avisos largos: allá solo caben 99 letras por aviso
static void job_help(const char *text)
{
    CALL(CN_HELP_BEGIN, (uintptr_t)"STRING");
    CALL(CN_TEXT_ADD, (uintptr_t)text);
    CALL(CN_HELP_END, 0, 0, 1, UINT32_MAX);
}
#endif

static void job_notice(uint32_t time, const char *text)
{
    job.notice = text;
    job.notice_until = time + 6000u;
    job_help(text);
}

static void job_blip_clear(void)
{
    if (job.blip && CALL(CN_BLIP_EXISTS, job.blip)) CALL(CN_BLIP_REMOVE, (uintptr_t)&job.blip);
    job.blip = job.blip_target = 0;
}

/* GPS a un sitio (con la ruta marcada en el mapa). */
static void job_blip_place(const int16_t at[3], uint32_t tag)
{
    if (job.blip && job.blip_target == tag && CALL(CN_BLIP_EXISTS, job.blip)) return;
    job_blip_clear();
    job.blip = CALL(CN_BLIP_COORD, fuel_int_f(at[0]), fuel_int_f(at[1]), fuel_int_f(at[2]));
    if (!job.blip) return;
    CALL(CN_BLIP_COLOUR, job.blip, JOB_BLIP_BLUE);
    CALL(CN_BLIP_ROUTE, job.blip, 1);
    job.blip_target = tag;
}

static void job_blip_entity(uint32_t entity)
{
    if (job.blip && job.blip_target == entity && CALL(CN_BLIP_EXISTS, job.blip)) return;
    job_blip_clear();
    job.blip = CALL(CN_BLIP_ENTITY, entity);
    if (!job.blip) return;
    CALL(CN_BLIP_COLOUR, job.blip, JOB_BLIP_BLUE);
    CALL(CN_BLIP_ROUTE, job.blip, 1);
    job.blip_target = entity;
}

static void job_target_place(unsigned place)
{
    job.target[0] = job_places[place].x;
    job.target[1] = job_places[place].y;
    job.target[2] = job_places[place].z;
    job.snapped = false;
}

static bool job_entity_at(uint32_t entity, const int16_t at[3], int size)
{
    const uint32_t s = fuel_int_f(size);
    return CALL(CN_AT_COORD, entity, fuel_int_f(at[0]), fuel_int_f(at[1]), fuel_int_f(at[2]), s, s, s, 0, 1, 0) != 0;
}

/* Quieto: menos de 1,5 m/s (24 dieciseisavos). */
static bool job_still(uint32_t entity) { return fuel_fixed(CALL(CN_SPEED, entity)) < 24; }

/* Cerca del sitio (a menos de 300 m) se busca el punto de la carretera más cercano: el paradero queda en la vía. */
static void job_snap(uint32_t car)
{
    if (job.snapped || !job_entity_at(car, job.target, 300)) return;
    job.snapped = true;
    uint32_t node[4] = {0}, heading = 0;
    if (!CALL(CN_ROAD_NODE, fuel_int_f(job.target[0]), fuel_int_f(job.target[1]), fuel_int_f(job.target[2]),
              (uintptr_t)node, (uintptr_t)&heading, 1, bits(3.0f), 0)) return;
    const int32_t x = fuel_fixed(node[0]) / 16, y = fuel_fixed(node[1]) / 16, z = fuel_fixed(node[2]) / 16;
    // Solo si el nodo queda cerca (la gasolinera no está a más de 80 m de su vía).
    if (job_meters(x, y, job.target[0], job.target[1]) > 80u) return;
    job.target[0] = (int16_t)x;
    job.target[1] = (int16_t)y;
    job.target[2] = (int16_t)z;
    job_blip_clear();
}

static void job_pay(uint32_t ped, uint32_t amount)
{
    const uint32_t stat = fuel_cash_stat(ped);
    const int32_t cash = fuel_read_cash(stat);
    if (stat && cash >= 0) CALL(CN_STAT_SET, stat, (uint32_t)(cash + (int32_t)amount), 1);
#ifdef JOB_PAID
    JOB_PAID(amount);
#endif
}

static void job_release_trailer(void)
{
    if (job.trailer && CALL(CN_EXISTS, job.trailer)) CALL(CN_RELEASE_CAR, (uintptr_t)&job.trailer);
    job.trailer = 0;
}

static void job_release_model(void)
{
    if (job.model_requested && job.kind == JV_TRACTOR) CALL(CN_RELEASE_MODEL, job_cargos[job.index].trailer);
    job.model_requested = false;
}

static void job_end(void)
{
    job_blip_clear();
    job_release_model();
    job_release_trailer();
    job.active = false;
    job.kind = JV_NONE;
}

/* ---------------------------------------------------------------- empezar y terminar */

static const JobCargo *job_cargo(void)
{
    return job.kind == JV_TRACTOR ? &job_cargos[job.index] : &job_parcels[job.index];
}

static void job_start(uint32_t time, enum JobKind kind, unsigned index, uint32_t car)
{
    job_end();
    job.active = true;
    job.kind = kind;
    job.index = (uint8_t)index;
    job.vehicle = car;
    job.stop = 0;
    job.step = JS_GO;
    job.lost_told = false;
    JOB_STARTED(car);
    if (kind == JV_BUS) {
        // En el menú cada ruta sale dos veces: ida (fila par) y vuelta (fila impar).
        job.index = (uint8_t)(index / 2u);
        job.reverse = (index & 1u) != 0;
        job.pay = job_route_pay(&job_routes[job.index]);
        job_target_place(job_route_stop(&job_routes[job.index], 0, job.reverse));
        job_notice(time, "Ruta aceptada: ve al primer paradero (sigue el GPS).");
    } else {
        const JobCargo *c = job_cargo();
        job.pay = job_cargo_pay(c);
        job_target_place(c->from);
        job_notice(time, kind == JV_TRACTOR ? "Carga aceptada: ve por el remolque (sigue el GPS)."
                                            : "Carga aceptada: ve a la bodega a cargar (sigue el GPS).");
    }
    gps_event(GPS_INICIO);  // V1.4
}

static void job_finish(uint32_t time, uint32_t ped)
{
    static char line[64];
    unsigned n = 0;
    const uint32_t off = JOB_DISCOUNT(job.vehicle, job.trailer, job.pay);
    job.pay -= off;
    job_pay(ped, job.pay);
    job_append(line, &n, sizeof line, "Trabajo terminado: +$");
    job_append_number(line, &n, sizeof line, job.pay);
    if (off) {
        job_append(line, &n, sizeof line, " (golpes: -$");
        job_append_number(line, &n, sizeof line, off);
        job_append(line, &n, sizeof line, ")");
    }
    job_end();
    job_notice(time, line);
}

static void job_fail(uint32_t time, const char *why)
{
    job_end();
    job_notice(time, why);
}

/* ---------------------------------------------------------------- cada fotograma */

static void job_tick(uint32_t time, uint32_t ped, uint32_t car)
{
    if (!job.active) return;
    if (CALL(CN_PED_DEAD, ped, 1)) { job_fail(time, "Trabajo perdido."); return; }
    if (job.vehicle && (!CALL(CN_EXISTS, job.vehicle) || CALL(CN_ENTITY_DEAD, job.vehicle))) {
        job_fail(time, "El vehículo del trabajo quedó destruido. Trabajo perdido.");
        return;
    }
    if (job.trailer && (!CALL(CN_EXISTS, job.trailer) || CALL(CN_ENTITY_DEAD, job.trailer))) {
        job.trailer = 0;
        job_fail(time, "La carga quedó destruida. Trabajo perdido.");
        return;
    }
    const bool driving = car && car == job.vehicle;
    if (!driving) {
        // Fuera del vehículo del trabajo: el GPS lleva a él.
        if (job.vehicle) job_blip_entity(job.vehicle);
        job.still_since = 0;
        return;
    }

    switch (job.step) {
    case JS_GO:
        if (job.kind == JV_TRACTOR && job_entity_at(car, job.target, SPAWN_RADIUS)) {
            gps_event(GPS_DESTINO);  // V1.4: llegaste a donde está el remolque
            job.step = JS_TRAILER_SPAWN;
            job.model_since = time;
            break;
        }
        job_snap(car);
        job_blip_place(job.target, 1u + job.stop);
        if (job_entity_at(car, job.target, 16) && job_still(car)) {
            if (!job.still_since) job.still_since = time ? time : 1;
            if (time - job.still_since >= 800u) {
                // V1.4: el GPS hablado avisa la llegada (bus: parada o, en la última, terminal).
                if (job.kind == JV_BUS)
                    gps_event(job.stop + 1u >= job_routes[job.index].count ? GPS_TERMINAL : GPS_PARADA);
                else gps_event(GPS_DESTINO);
                job.step = JS_WAIT;
                job.wait_since = time;
                if (job.kind == JV_BUS) JOB_BUS_DOORS(car, true);
                job_blip_clear();
            }
        } else {
            job.still_since = 0;
        }
        break;

    case JS_WAIT: {
        const uint32_t need = job.kind == JV_BUS ? STOP_WAIT_MS : LOAD_WAIT_MS;
        if (!job_still(car) || !job_entity_at(car, job.target, 20)) {
            job.step = JS_GO;  // arrancó antes de tiempo: vuelve a parar
            if (job.kind == JV_BUS) JOB_BUS_DOORS(car, false);
            job.still_since = 0;
            job_notice(time, job.kind == JV_BUS ? "¡Arrancaste con gente subiéndose! Para otra vez en el paradero."
                                                : "¡Arrancaste a medio cargar! Para otra vez.");
            break;
        }
        if (time - job.wait_since < need) break;
        if (job.kind == JV_BUS) {
            const JobRoute *r = &job_routes[job.index];
            JOB_BUS_DOORS(car, false);
            if (++job.stop >= r->count) { job_finish(time, ped); return; }
            job_target_place(job_route_stop(r, job.stop, job.reverse));
            job.step = JS_GO;
            job_notice(time, job.stop + 1u == r->count ? "Listo. Último paradero: sigue el GPS." : "Listo. Siguiente paradero: sigue el GPS.");
        } else if (job.stop == 0) {
            job.stop = 1;
            job_target_place(job_cargo()->to);
            job.step = JS_GO;
            job_notice(time, "Cargado. Lleva la carga al destino (sigue el GPS).");
        } else {
            job_finish(time, ped);
            return;
        }
        break;
    }

    case JS_TRAILER_SPAWN: {
        const JobCargo *c = job_cargo();
        job_blip_place(job.target, 1u);
        if (!CALL(CN_MODEL_VALID, c->trailer)) { job_fail(time, "Este remolque no existe en tu juego. Elige otra carga."); return; }
        if (!job.model_requested) { CALL(CN_REQUEST_MODEL, c->trailer); job.model_requested = true; }
        if (!CALL(CN_MODEL_LOADED, c->trailer)) {
            if (time - job.model_since > 15000u) { job_fail(time, "El remolque no cargó. Intenta otra vez."); return; }
            break;
        }
        uint32_t node[4] = {0}, heading = 0;
        if (!CALL(CN_ROAD_NODE, fuel_int_f(job.target[0]), fuel_int_f(job.target[1]), fuel_int_f(job.target[2]),
                  (uintptr_t)node, (uintptr_t)&heading, 1, bits(3.0f), 0)) {
            node[0] = fuel_int_f(job.target[0]);
            node[1] = fuel_int_f(job.target[1]);
            node[2] = fuel_int_f(job.target[2] + 1);
        }
        job.trailer = CALL(CN_CREATE_CAR, c->trailer, node[0], node[1], node[2], heading, 0, 0);
        job_release_model();
        if (!job.trailer) { job_fail(time, "No se pudo poner el remolque. Intenta otra vez."); return; }
        CALL(CN_PLACE_CAR, job.trailer);
        JOB_TRAILER_READY(job.trailer);
        job.step = JS_TRAILER_HOOK;
        job_notice(time, "Ahí está el remolque: échale reversa y engánchalo.");
        break;
    }

    case JS_TRAILER_HOOK: {
        uint32_t hooked = 0;
        if (CALL(CN_TRAILER_ATTACHED, car)) CALL(CN_TRAILER_OF, car, (uintptr_t)&hooked);
        if (hooked && hooked == job.trailer) {
            job.stop = 1;
            job_target_place(job_cargo()->to);
            job.step = JS_DELIVER;
            job.lost_told = false;
            job_notice(time, "Enganchado. Lleva la carga al destino (sigue el GPS).");
            break;
        }
        job_blip_entity(job.trailer);
        break;
    }

    case JS_DELIVER: {
        uint32_t hooked = 0;
        if (CALL(CN_TRAILER_ATTACHED, car)) CALL(CN_TRAILER_OF, car, (uintptr_t)&hooked);
        if (hooked != job.trailer) {
            job.step = JS_TRAILER_HOOK;
            if (!job.lost_told) job_notice(time, "¡Se te soltó el remolque! Vuelve por él.");
            job.lost_told = true;
            break;
        }
        job_snap(car);
        job_blip_place(job.target, 2u);
        if (job_entity_at(car, job.target, 25) && job_still(car)) {
            if (!job.still_since) job.still_since = time ? time : 1;
            if (time - job.still_since >= DROP_WAIT_MS) {
                gps_event(GPS_DESTINO);  // V1.4
                CALL(CN_DETACH_TRAILER, car);
                job_finish(time, ped);
                return;
            }
        } else {
            job.still_since = 0;
        }
        break;
    }

    case JS_DONE:
        break;
    }
}

/* ---------------------------------------------------------------- menú */

static unsigned job_menu_rows(void)
{
    if (job.active) return 2;
    switch (job.menu_kind) {
    case JV_BUS: return JOB_ROUTES * 2u;
    case JV_TRACTOR: return JOB_CARGOS;
    case JV_TRUCK: return JOB_PARCELS;
    default: return 0;
    }
}

static void job_menu_open(uint32_t time, enum JobKind kind)
{
    job.open = true;
    job.menu_kind = kind;
    job.row = 0;
    job.opened_at = time;
}

static void job_menu_input(uint32_t time, uint16_t pressed, uint32_t car)
{
    const unsigned rows = job_menu_rows();
    if (pressed & INPUT_GAMEPAD_B) { job.open = false; return; }
    if (!rows) return;
    if (pressed & INPUT_GAMEPAD_DPAD_UP) job.row = (uint8_t)(job.row ? job.row - 1u : rows - 1u);
    if (pressed & INPUT_GAMEPAD_DPAD_DOWN) job.row = (uint8_t)((job.row + 1u) % rows);
    if (!(pressed & INPUT_GAMEPAD_A)) return;
    job.open = false;
    if (job.active) {
        if (job.row == 0) job_fail(time, "Trabajo cancelado. No te pagaron nada.");
        return;
    }
    job_start(time, job.menu_kind, job.row, car);
}

static const char *job_row_name(unsigned i)
{
    if (job.active) return i == 0 ? "Cancelar trabajo" : "Seguir trabajando";
    switch (job.menu_kind) {
    case JV_BUS: {
        static char name[48];
        unsigned n = 0;
        job_append(name, &n, sizeof name, job_routes[i / 2u].name);
        job_append(name, &n, sizeof name, i & 1u ? " (vuelta)" : " (ida)");
        return name;
    }
    case JV_TRACTOR: return job_cargos[i].name;
    default: return job_parcels[i].name;
    }
}

static void job_detail_lines(char a[64], char b[64], char c[64])
{
    unsigned na = 0, nb = 0, nc = 0;
    a[0] = b[0] = c[0] = 0;
    if (job.active) {
        job_append(a, &na, 64, "Si cancelas no te pagan.");
        return;
    }
    if (job.menu_kind == JV_BUS) {
        const JobRoute *r = &job_routes[job.row / 2u];
        const bool reverse = (job.row & 1u) != 0;
        const uint32_t m = job_route_meters(r);
        job_append(a, &na, 64, job_places[job_route_stop(r, 0, reverse)].name);
        job_append(a, &na, 64, " -> ");
        job_append(a, &na, 64, job_places[job_route_stop(r, r->count - 1u, reverse)].name);
        job_append_number(b, &nb, 64, r->count);
        job_append(b, &nb, 64, " paraderos  ");
        job_append_km(b, &nb, 64, m);
        job_append(b, &nb, 64, "  ~");
        job_append_number(b, &nb, 64, job_minutes(m, 40) + r->count / 2u);
        job_append(b, &nb, 64, " min");
        job_append(c, &nc, 64, "Pago: $");
        job_append_number(c, &nc, 64, job_route_pay(r));
    } else {
        const JobCargo *g = job.menu_kind == JV_TRACTOR ? &job_cargos[job.row] : &job_parcels[job.row];
        const uint32_t m = job_cargo_meters(g);
        job_append(a, &na, 64, job_places[g->from].name);
        job_append(a, &na, 64, " -> ");
        job_append(a, &na, 64, job_places[g->to].name);
        job_append_km(b, &nb, 64, m);
        job_append(b, &nb, 64, "  ~");
        job_append_number(b, &nb, 64, job_minutes(m, 55));
        job_append(b, &nb, 64, " min");
        job_append(c, &nc, 64, "Pago: $");
        job_append_number(c, &nc, 64, job_cargo_pay(g));
    }
}

static void job_draw_menu(uint32_t time)
{
    static const char *const titles[] = {"", "Rutas de bus", "Cargas con remolque", "Cargas de camión"};
    const unsigned rows = job_menu_rows();
    const unsigned visible = rows < 6 ? rows : 6;
    const unsigned start = job.row >= 6 ? job.row - 5 : 0;
    // Panel a la izquierda, igual que Aether: negro con el título arriba.
    job_box(bits(.13f), bits(.120f), bits(.24f), bits(.080f), 0, 0, 0, 255);
    job_box(bits(.13f), bits(.405f), bits(.24f), bits(.490f), 0, 0, 0, 220);
    job_text(bits(.018f), bits(.090f), bits(.53f), JOB_BRAND, 241, 247, 255);
    job_text(bits(.018f), bits(.168f), bits(.36f), job.active ? "Trabajo en curso" : titles[job.menu_kind], 114, 219, 255);
    // Sin coma flotante en tiempo de ejecución: las alturas van en tabla (texto y su franja).
    static const float text_y[] = {.212f, .244f, .276f, .308f, .340f, .372f};
    static const float band_y[] = {.228f, .260f, .292f, .324f, .356f, .388f};
    for (unsigned i = 0; i < visible; ++i) {
        const unsigned r = start + i;
        const uint32_t y = bits(text_y[i]);
        if (r == job.row) {
            job_box(bits(.13f), bits(band_y[i]), bits(.236f), bits(.030f), 12, 24, 59, 255);
            job_text_selected(bits(.018f), y, bits(.34f), job_row_name(r), time);
        } else {
            job_text(bits(.018f), y, bits(.34f), job_row_name(r), 241, 247, 255);
        }
    }
    char a[64], b[64], c[64];
    job_detail_lines(a, b, c);
    job_text(bits(.018f), bits(.440f), bits(.30f), a, 241, 247, 255);
    job_text(bits(.018f), bits(.470f), bits(.30f), b, 241, 247, 255);
    job_text(bits(.018f), bits(.505f), bits(.38f), c, 120, 230, 140);
    job_text(bits(.018f), bits(.600f), bits(.28f), job.active ? "A: elegir   B: cerrar" : "Arriba/abajo: elegir   A: aceptar   B: cerrar",
             170, 180, 200);
}

/* Lo que va arriba a la izquierda durante el trabajo. */
static void job_draw_hud(uint32_t time)
{
    if (!job.active) return;
    char top[64], bottom[64];
    unsigned nt = 0, nb = 0;
    top[0] = bottom[0] = 0;
    if (job.kind == JV_BUS) {
        const JobRoute *r = &job_routes[job.index];
        job_append(top, &nt, 64, r->name);
        job_append(top, &nt, 64, "  ");
        job_append_number(top, &nt, 64, job.stop + 1u);
        job_append(top, &nt, 64, "/");
        job_append_number(top, &nt, 64, r->count);
        if (job.step == JS_WAIT) {
            const uint32_t left = (STOP_WAIT_MS - (time - job.wait_since) + 999u) / 1000u;
            job_append(bottom, &nb, 64, "Subiendo y bajando gente... ");
            job_append_number(bottom, &nb, 64, left);
            job_append(bottom, &nb, 64, " s");
        } else {
            job_append(bottom, &nb, 64, "Paradero: ");
            job_append(bottom, &nb, 64, job_places[job_route_stop(r, job.stop, job.reverse)].name);
        }
    } else {
        const JobCargo *c = job_cargo();
        job_append(top, &nt, 64, c->name);
        if (job.step == JS_WAIT) {
            const uint32_t left = (LOAD_WAIT_MS - (time - job.wait_since) + 999u) / 1000u;
            job_append(bottom, &nb, 64, job.stop == 0 ? "Cargando... " : "Descargando... ");
            job_append_number(bottom, &nb, 64, left);
            job_append(bottom, &nb, 64, " s");
        } else if (job.step == JS_TRAILER_HOOK) {
            job_append(bottom, &nb, 64, "Engancha el remolque");
        } else {
            job_append(bottom, &nb, 64, job.stop == 0 ? "Recoger en: " : "Entregar en: ");
            job_append(bottom, &nb, 64, job_places[job.stop == 0 ? c->from : c->to].name);
        }
    }
    job_append(top, &nt, 64, "   $");
    job_append_number(top, &nt, 64, job.pay);
    // Encima del minimapa (arriba a la izquierda está el cuadro de ayuda del juego).
    job_box(bits(.13f), bits(.715f), bits(.24f), bits(.064f), 0, 0, 0, 170);
    job_text(bits(.016f), bits(.687f), bits(.32f), top, 241, 247, 255);
    job_text(bits(.016f), bits(.715f), bits(.30f), bottom, 114, 219, 255);
}

static void job_reset(void)
{
    for (unsigned i = 0; i < sizeof job; ++i) ((unsigned char *)&job)[i] = 0;
}
