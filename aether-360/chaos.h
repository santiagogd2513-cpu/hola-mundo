/*
 * Aether 360 V2.5: «Empuje» y «Carro perrito».
 *
 * Empuje: delante de tu carro va una zona más ancha que el carro y que se alarga con la velocidad (un tercio de
 * segundo de camino, más 3 m). Lo que entre ahí (cualquier vehículo o persona) sale disparado antes de que lo
 * toques, así que ni a toda velocidad alcanzas a chocar. Si le das al remolque de una tractomula, sale la tractomula
 * con todo y remolque (y al revés). «Normal» lo lanza un 30 % más rápido que tú; «Bestia», al doble y hacia arriba.
 * Carro perrito: los últimos vehículos en los que te subiste (de 1 a 10) te siguen solos, sin conductor. Los de
 * tierra se giran hacia ti y el juego los empuja hacia delante; los helicópteros y aviones vuelan hacia ti y se quedan
 * flotando encima, uno sobre otro.
 *
 * Sin coma flotante (el plugin no la puede usar): las velocidades y posiciones se pasan a centímetros enteros con
 * bits_cm y se devuelven con cm_bits.
 */

enum PushMode { PUSH_OFF, PUSH_NORMAL, PUSH_BEAST };
enum {
    PUPPY_MAX = 10, PUPPY_DEFAULT = 3,
    PUSH_COOLDOWN_MS = 700,   // el mismo objetivo no se vuelve a lanzar enseguida
    PUSH_RECENT = 32,         // cuántos lanzados recientes se recuerdan (V2.13: con el tráfico empujando, más)
    PUSH_CARS = 16, PUSH_PEDS = 12,
    PUSH_SIZES = 8,           // medidas de modelos guardadas
    PUPPY_STEER_MS = 100,     // cada cuánto se giran los carros perrito de tierra
    PUPPY_STOP_M = 7,         // a esta distancia ya no empujan: no te aplastan
    PUPPY_AIR_STOP_M = 3,     // los voladores se quedan flotando al llegar
};

static struct {
    uint8_t push, traffic_push;  // V2.13: el tráfico también empuja (mismos modos)
    uint32_t recent[PUSH_RECENT], recent_until[PUSH_RECENT];
    unsigned recent_next;
    uint32_t size_model[PUSH_SIZES];
    int size_length[PUSH_SIZES], size_width[PUSH_SIZES];  // medio largo y medio ancho, en cm
    unsigned size_next;
    bool puppy;
    unsigned puppy_limit, puppy_count;
    uint32_t puppies[PUPPY_MAX], last_ride, next_steer;
} chaos;

static const char *const push_names[] = {"No", "Normal", "Bestia"};

static void help_box(const char *text);  // menu.h

static void chaos_reset(void)
{
    // Byte a byte (el plugin no tiene memset). Al cambiar de juego los carros ya no existen: no se sueltan.
    for (unsigned i = 0; i < sizeof chaos; ++i) ((unsigned char *)&chaos)[i] = 0;
    chaos.puppy_limit = PUPPY_DEFAULT;
}

static bool alive_entity(uint32_t entity)
{
    return entity && CALL(ENTITY_EXISTS, entity) && !CALL(IS_DEAD, entity, 0);
}

static void entity_point(uint32_t entity, int out[3])
{
    uint32_t raw[4] = {0};
    invoke_with_result(COORDS, (uint32_t[]){entity, 0}, 2, raw);
    for (unsigned i = 0; i < 3; ++i) out[i] = bits_int(raw[i]);
}

static int absolute(int value) { return value < 0 ? -value : value; }

static unsigned square_root(unsigned value)
{
    unsigned root = 0, bit = 1u << 30;
    while (bit > value) bit >>= 2;
    while (bit) {
        if (value >= root + bit) {
            value -= root + bit;
            root = (root >> 1) + bit;
        } else {
            root >>= 1;
        }
        bit >>= 2;
    }
    return root;
}

/* Doble de un float, sumando 1 al exponente (solo números normales; el resto se deja igual). */
static uint32_t doubled(uint32_t raw)
{
    uint32_t exponent = (raw >> 23) & 255u;
    return exponent && exponent < 254 ? raw + (UINT32_C(1) << 23) : raw;
}

/* ---------------------------------------------------------------- empuje */

/* Medio largo y medio ancho del modelo de un vehículo, en cm (se guardan los últimos que se midieron). */
static void model_size(uint32_t entity, int *length, int *width)
{
    uint32_t model = CALL(ENTITY_MODEL, entity);
    for (unsigned i = 0; i < PUSH_SIZES; ++i)
        if (chaos.size_model[i] == model) {
            *length = chaos.size_length[i];
            *width = chaos.size_width[i];
            return;
        }
    uint32_t low[4] = {0}, high[4] = {0};
    CALL(MODEL_SIZE, model, (uintptr_t)low, (uintptr_t)high);
    int l = (bits_cm(high[1]) - bits_cm(low[1])) / 2, w = (bits_cm(high[0]) - bits_cm(low[0])) / 2;
    if (l < 100 || l > 3000) l = 250;  // medidas raras: un carro normal
    if (w < 50 || w > 1000) w = 100;
    unsigned slot = chaos.size_next++ % PUSH_SIZES;
    chaos.size_model[slot] = model;
    chaos.size_length[slot] = *length = l;
    chaos.size_width[slot] = *width = w;
}

/* La zona de empuje, en cm y vista desde tu carro: x de lado, y hacia delante. */
struct PushZone {
    uint32_t car;
    int heading, back, reach, side;
};

/* ¿Algún pedazo de [target] (de medio largo [length] y medio ancho [width]) cae dentro de la zona? */
static bool in_zone(const struct PushZone *zone, uint32_t target, int length, int width)
{
    uint32_t world[4] = {0}, local[4] = {0};
    invoke_with_result(COORDS, (uint32_t[]){target, 0}, 2, world);
    invoke_with_result(WORLD_TO_LOCAL, (uint32_t[]){zone->car, world[0], world[1], world[2]}, 4, local);
    int x = bits_cm(local[0]), y = bits_cm(local[1]), z = bits_cm(local[2]);
    if (absolute(z) > 500 || y < -3000 || y > zone->reach + 3000 || absolute(x) > zone->side + 3000) return false;
    // Lo que mide el objetivo hacia delante y de lado, según cómo esté girado respecto a ti.
    int turn = bits_int(CALL(HEADING, target)) - zone->heading;
    int s = absolute(place_sine(turn)), c = absolute(place_cosine(turn));
    int along = (c * length + s * width) / 10000, across = (s * length + c * width) / 10000;
    return y + along >= zone->back && y - along <= zone->reach && absolute(x) - across <= zone->side;
}

static bool recently_pushed(uint32_t time, uint32_t target)
{
    for (unsigned i = 0; i < PUSH_RECENT; ++i)
        if (chaos.recent[i] == target && (int32_t)(time - chaos.recent_until[i]) < 0) return true;
    return false;
}

static void launch(uint32_t time, uint32_t target, const uint32_t velocity[3])
{
    if (!target || recently_pushed(time, target)) return;
    CALL(SET_VELOCITY, target, velocity[0], velocity[1], velocity[2]);
    unsigned slot = chaos.recent_next++ % PUSH_RECENT;
    chaos.recent[slot] = target;
    chaos.recent_until[slot] = time + PUSH_COOLDOWN_MS;
}

static uint32_t trailer_of(uint32_t vehicle)
{
    uint32_t trailer = 0;
    return CALL(TRAILER_OF, vehicle, (uintptr_t)&trailer) && alive_entity(trailer) ? trailer : 0;
}

static void push_tick(uint32_t time, uint32_t player)
{
    uint32_t car = vehicles.car;  // solo al volante
    if (!chaos.push || !car) return;
    uint32_t speed = CALL(ENTITY_SPEED, car);
    if (speed <= bits(4.0f)) return;  // un float positivo se compara como entero: más de unos 15 km/h

    uint32_t raw[4] = {0}, velocity[3];
    invoke_with_result(GET_VELOCITY, (uint32_t[]){car}, 1, raw);
    if (chaos.push == PUSH_BEAST) {
        velocity[0] = doubled(raw[0]);
        velocity[1] = doubled(raw[1]);
        velocity[2] = bits(9.0f);  // y para arriba
    } else {
        for (unsigned i = 0; i < 3; ++i) velocity[i] = cm_bits(bits_cm(raw[i]) * 13 / 10);
    }

    int length, width;
    model_size(car, &length, &width);
    struct PushZone zone = {car, bits_int(CALL(HEADING, car)), length - 150,
                            length + 300 + bits_cm(speed) / 3, width + 100};
    uint32_t own_trailer = trailer_of(car);

    uint32_t cars[1 + PUSH_CARS] = {PUSH_CARS};
    unsigned count = CALL(NEARBY_CARS, player, (uintptr_t)cars);
    if (count > PUSH_CARS) count = PUSH_CARS;
    bool hit = false;
    for (unsigned i = 1; i <= count; ++i) {
        uint32_t target = cars[i];
        if (target == car || target == own_trailer || !alive_entity(target) || recently_pushed(time, target)) continue;
        int l, w;
        model_size(target, &l, &w);
        if (!in_zone(&zone, target, l, w)) continue;
        launch(time, target, velocity);
        launch(time, trailer_of(target), velocity);  // la tractomula se lleva su remolque
        for (unsigned j = 1; j <= count; ++j)       // y si era el remolque, sale también la tractomula
            if (cars[j] != car && cars[j] != target && trailer_of(cars[j]) == target) launch(time, cars[j], velocity);
        hit = true;
    }

    uint32_t peds[1 + PUSH_PEDS] = {PUSH_PEDS};
    count = CALL(NEARBY_PEDS, player, (uintptr_t)peds, UINT32_MAX);
    if (count > PUSH_PEDS) count = PUSH_PEDS;
    for (unsigned i = 1; i <= count; ++i) {
        uint32_t ped = peds[i];
        if (!alive_entity(ped) || recently_pushed(time, ped) || CALL(CURRENT_CAR, ped, 0)) continue;
        if (!in_zone(&zone, ped, 40, 40)) continue;
        CALL(PED_RAGDOLL, ped, 3000, 4000, 0, 1, 1, 0);
        launch(time, ped, velocity);
        hit = true;
    }
    if (hit) CALL(FORWARD_SPEED, car, speed);  // si alcanzaste a rozarlo, tu carro no pierde velocidad
}

/* ---------------------------------------------------------------- V2.13: empuje del tráfico */

/* Los carros con conductor que van rápido empujan lo que tengan delante, igual que el tuyo con «Empuje»: otros
 * carros, peatones y también a ti (a pie o con todo y carro). Las posiciones se leen una sola vez por fotograma y
 * la zona de cada carro se calcula aquí con seno y coseno, sin pedirle nada más al juego. */
enum { TRAFFIC_CARS = 16, TRAFFIC_PEDS = 12, TRAFFIC_TARGETS = TRAFFIC_CARS + TRAFFIC_PEDS + 1 };

struct TrafficThing {
    uint32_t id;
    int at[3], heading, length, width;
    bool car;
};

static void traffic_launch_velocity(uint32_t car, uint32_t velocity[3])
{
    uint32_t raw[4] = {0};
    invoke_with_result(GET_VELOCITY, (uint32_t[]){car}, 1, raw);
    if (chaos.traffic_push == PUSH_BEAST) {
        velocity[0] = doubled(raw[0]);
        velocity[1] = doubled(raw[1]);
        velocity[2] = bits(9.0f);
    } else {
        for (unsigned i = 0; i < 3; ++i) velocity[i] = cm_bits(bits_cm(raw[i]) * 13 / 10);
    }
}

static void traffic_push_tick(uint32_t time, uint32_t player)
{
    if (!chaos.traffic_push || !player) return;
    struct TrafficThing things[TRAFFIC_TARGETS];
    unsigned count = 0;
    uint32_t ride = CALL(CURRENT_CAR, player, 0);

    uint32_t cars[1 + TRAFFIC_CARS] = {TRAFFIC_CARS};
    unsigned found = CALL(NEARBY_CARS, player, (uintptr_t)cars);
    if (found > TRAFFIC_CARS) found = TRAFFIC_CARS;
    for (unsigned i = 1; i <= found; ++i) {
        if (!alive_entity(cars[i])) continue;
        struct TrafficThing *t = &things[count++];
        t->id = cars[i];
        t->car = true;
        entity_point(cars[i], t->at);
        t->heading = bits_int(CALL(HEADING, cars[i]));
        model_size(cars[i], &t->length, &t->width);
    }
    unsigned car_count = count;
    if (!car_count) return;

    uint32_t peds[2 + TRAFFIC_PEDS] = {TRAFFIC_PEDS};  // + 1: tú
    found = CALL(NEARBY_PEDS, player, (uintptr_t)peds, UINT32_MAX);
    if (found > TRAFFIC_PEDS) found = TRAFFIC_PEDS;
    if (!ride) peds[++found] = player;  // a pie, a ti también te lanzan
    for (unsigned i = 1; i <= found; ++i) {
        if (!alive_entity(peds[i]) || (peds[i] != player && CALL(CURRENT_CAR, peds[i], 0))) continue;
        struct TrafficThing *t = &things[count++];
        t->id = peds[i];
        t->car = false;
        entity_point(peds[i], t->at);
        t->heading = 0;
        t->length = t->width = 40;
    }

    for (unsigned p = 0; p < car_count; ++p) {
        const struct TrafficThing *pusher = &things[p];
        if (pusher->id == ride) continue;  // el tuyo es cosa de «Empuje»
        uint32_t driver = CALL(DRIVER, pusher->id, UINT32_MAX);
        if (!driver || driver == player) continue;  // solo el tráfico con conductor
        uint32_t speed = CALL(ENTITY_SPEED, pusher->id);
        if (speed <= bits(4.0f)) continue;  // parados o despacio no empujan
        int reach = pusher->length + 300 + bits_cm(speed) / 3, back = pusher->length - 150, side = pusher->width + 100;
        int s = place_sine(pusher->heading), c = place_cosine(pusher->heading);
        uint32_t own_trailer = trailer_of(pusher->id), velocity[3];
        bool hit = false;
        for (unsigned i = 0; i < count; ++i) {
            const struct TrafficThing *t = &things[i];
            if (i == p || t->id == own_trailer || recently_pushed(time, t->id)) continue;
            int dx = t->at[0] - pusher->at[0], dy = t->at[1] - pusher->at[1], dz = t->at[2] - pusher->at[2];
            if (absolute(dx) > 6000 || absolute(dy) > 6000 || absolute(dz) > 500) continue;  // a más de 60 m: ni mirar
            // Vista desde el carro que empuja: y hacia delante, x de lado (el rumbo 0 mira al norte).
            int y = (dy * c - dx * s) / 10000, x = (dx * c + dy * s) / 10000;
            int turn = t->heading - pusher->heading;
            int ts = absolute(place_sine(turn)), tc = absolute(place_cosine(turn));
            int along = (tc * t->length + ts * t->width) / 10000, across = (ts * t->length + tc * t->width) / 10000;
            if (y + along < back || y - along > reach || absolute(x) - across > side) continue;
            if (!hit) traffic_launch_velocity(pusher->id, velocity);
            hit = true;
            if (!t->car) CALL(PED_RAGDOLL, t->id, 3000, 4000, 0, 1, 1, 0);
            launch(time, t->id, velocity);
            if (t->car) launch(time, trailer_of(t->id), velocity);  // la tractomula se lleva su remolque
        }
        if (hit) CALL(FORWARD_SPEED, pusher->id, speed);  // el que empuja sigue derecho sin frenar
    }
}

/* ---------------------------------------------------------------- V2.13: revelar todo el mapa */

/* El juego tiene una cola de 8 puntos por fotograma para marcar el mapa como explorado (la misma que usa al
 * caminar). Se recorre todo el mapa, con su mar, en una cuadrícula de 40 m: unos 6 minutos de juego. Queda
 * guardado en la partida cuando guardas. */
#define FOW_QUEUE_COUNT UINT32_C(0x83895DB4)
enum {
    FOW_QUEUE_MAX = 8, FOW_STEP = 4000,  // cm
    FOW_WEST = -460000, FOW_EAST = 520000, FOW_SOUTH = -440000, FOW_NORTH = 880000,
    FOW_COLUMNS = (FOW_EAST - FOW_WEST) / FOW_STEP + 1, FOW_ROWS = (FOW_NORTH - FOW_SOUTH) / FOW_STEP + 1,
    FOW_POINTS = FOW_COLUMNS * FOW_ROWS,
};

static struct {
    bool active, done;
    unsigned next;
} reveal;

static void reveal_toggle(void)
{
    if (reveal.active) {  // pausa: se retoma donde iba
        reveal.active = false;
        return;
    }
    if (reveal.done) {  // ya terminó una vez: vuelve a empezar
        reveal.done = false;
        reveal.next = 0;
    }
    reveal.active = true;
}

static unsigned reveal_percent(void) { return reveal.next * 100u / FOW_POINTS; }

static void reveal_tick(void)
{
    if (!reveal.active) return;
    int queued = *(volatile int32_t *)(uintptr_t)FOW_QUEUE_COUNT;
    for (int slots = FOW_QUEUE_MAX - queued; slots > 0 && reveal.next < FOW_POINTS; --slots, ++reveal.next) {
        int x = FOW_WEST + (int)(reveal.next % FOW_COLUMNS) * FOW_STEP;
        int y = FOW_SOUTH + (int)(reveal.next / FOW_COLUMNS) * FOW_STEP;
        CALL(FOW_REVEAL, cm_bits(x), cm_bits(y), 0);
    }
    if (reveal.next >= FOW_POINTS) {
        reveal.active = false;
        reveal.done = true;
        help_box("Mapa revelado. Guarda la partida para conservarlo.");
    }
}

/* ---------------------------------------------------------------- carro perrito */

static void puppy_release(unsigned index)
{
    uint32_t car = chaos.puppies[index];
    if (car && CALL(ENTITY_EXISTS, car)) CALL(RELEASE_CAR, (uintptr_t)&car);
    for (unsigned i = index; i + 1 < chaos.puppy_count; ++i) chaos.puppies[i] = chaos.puppies[i + 1];
    if (chaos.puppy_count) chaos.puppies[--chaos.puppy_count] = 0;
}

static void puppy_release_all(void)
{
    while (chaos.puppy_count) puppy_release(chaos.puppy_count - 1);
    chaos.last_ride = 0;
}

/* Se quedan los más recientes: si sobran, se sueltan los más viejos (los del final). */
static void puppy_trim(void)
{
    while (chaos.puppy_count > chaos.puppy_limit) puppy_release(chaos.puppy_count - 1);
}

static void puppy_remember(uint32_t car)
{
    for (unsigned i = 0; i < chaos.puppy_count; ++i) {
        if (chaos.puppies[i] != car) continue;
        for (unsigned j = i; j > 0; --j) chaos.puppies[j] = chaos.puppies[j - 1];  // pasa a ser el más reciente
        chaos.puppies[0] = car;
        return;
    }
    if (chaos.puppy_count == PUPPY_MAX) puppy_release(PUPPY_MAX - 1);
    for (unsigned j = chaos.puppy_count; j > 0; --j) chaos.puppies[j] = chaos.puppies[j - 1];
    chaos.puppies[0] = car;
    ++chaos.puppy_count;
    CALL(MISSION_ENTITY, car, 1, 1);  // que el juego no lo borre al alejarte
    puppy_trim();
}

static void puppy_follow(uint32_t car, const int player_at[3])
{
    int at[3];
    entity_point(car, at);
    int dx = player_at[0] - at[0], dy = player_at[1] - at[1];
    int far = absolute(dx) > absolute(dy) ? absolute(dx) : absolute(dy);
    if (far <= PUPPY_STOP_M) return;  // ya llegó: se queda a tu lado
    CALL(ENGINE_ON, car, 1, 1);
    CALL(SET_HEADING, car, CALL(HEADING_2D, int_bits(dx), int_bits(dy)));
    CALL(FORWARD_SPEED, car, far > 60 ? bits(35.0f) : far > 25 ? bits(22.0f) : far > 14 ? bits(12.0f) : bits(6.0f));
}

/* Helicópteros y aviones: vuelan derecho hacia un punto encima de ti (cada uno más alto) y ahí se quedan flotando. */
static void puppy_fly(uint32_t car, const int player_at[3], unsigned slot, bool heli)
{
    int at[3];
    entity_point(car, at);
    int dx = player_at[0] - at[0], dy = player_at[1] - at[1], dz = player_at[2] + 12 + 9 * (int)slot - at[2];
    CALL(ENGINE_ON, car, 1, 1);
    if (heli) CALL(HELI_BLADES, car, bits(1.0f));
    if (absolute(dx) > 12 || absolute(dy) > 12)  // encima de ti ya no se gira: no da vueltas en el sitio
        CALL(SET_HEADING, car, CALL(HEADING_2D, int_bits(dx), int_bits(dy)));
    unsigned far = square_root((unsigned)(dx * dx + dy * dy + dz * dz));
    if (far <= PUPPY_AIR_STOP_M) {
        CALL(SET_VELOCITY, car, 0, 0, 0);  // flotando (cada fotograma, si no se cae)
        return;
    }
    int speed = (int)far * 2;  // frena al acercarse
    if (speed > (far > 200 ? 70 : 45)) speed = far > 200 ? 70 : 45;
    CALL(SET_VELOCITY, car, cm_bits(dx * speed * 100 / (int)far), cm_bits(dy * speed * 100 / (int)far),
         cm_bits(dz * speed * 100 / (int)far));
}

static void puppy_tick(uint32_t time, uint32_t player)
{
    if (!chaos.puppy || !player) return;
    uint32_t ride = CALL(CURRENT_CAR, player, 0);
    if (ride && ride != chaos.last_ride) puppy_remember(ride);
    chaos.last_ride = ride;
    bool steer = (int32_t)(time - chaos.next_steer) >= 0;
    if (steer) chaos.next_steer = time + PUPPY_STEER_MS;
    int player_at[3];
    entity_point(player, player_at);
    unsigned flyers = 0;
    for (unsigned i = 0; i < chaos.puppy_count;) {
        uint32_t car = chaos.puppies[i];
        if (!alive_entity(car)) {  // destruido o borrado: se olvida
            puppy_release(i);
            continue;
        }
        ++i;
        // El que vas usando no te sigue, y si alguien más lo maneja, tampoco.
        if (car == ride || CALL(DRIVER, car, UINT32_MAX)) continue;
        unsigned kind = CALL(VEHICLE_CLASS, car);
        if (kind == 15 || kind == 16) puppy_fly(car, player_at, flyers++, kind == 15);  // cada fotograma
        else if (steer) puppy_follow(car, player_at);
    }
}

static void puppy_toggle(void)
{
    chaos.puppy = !chaos.puppy;
    if (!chaos.puppy) puppy_release_all();
}

static void puppy_limit_adjust(int step)
{
    int next = (int)chaos.puppy_limit + step;
    chaos.puppy_limit = next < 1 ? 1 : next > PUPPY_MAX ? PUPPY_MAX : (unsigned)next;
    puppy_trim();
}

static void chaos_tick(uint32_t time)
{
    uint32_t player = CALL0(PLAYER_PED_ID);
    push_tick(time, player);
    traffic_push_tick(time, player);
    puppy_tick(time, player);
    reveal_tick();
}
