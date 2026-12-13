/*
 * Aether 360 V2.1: «Empuje» y «Carro perrito».
 *
 * Empuje: al chocar con un carro o una persona, lo golpeado sale con la velocidad que llevaba tu carro y tu carro la
 * conserva (en GTA el choque te frena). «Bestia» además lo lanza al doble y hacia arriba.
 * Carro perrito: los últimos carros en los que te subiste (de 1 a 10) te siguen solos, sin conductor: se giran hacia
 * ti y el juego los empuja hacia delante, así que si saltas por un barranco, saltan detrás.
 *
 * Sin coma flotante (el plugin no la puede usar): las velocidades se copian tal cual como bits de float, un float
 * positivo se compara como entero, y las distancias se calculan en metros enteros con bits_int.
 */

enum PushMode { PUSH_OFF, PUSH_NORMAL, PUSH_BEAST };
enum {
    PUPPY_MAX = 10, PUPPY_DEFAULT = 3,
    PUSH_COOLDOWN_MS = 700,   // el mismo objetivo no se vuelve a lanzar enseguida
    PUPPY_STEER_MS = 100,     // cada cuánto se giran los carros perrito
    PUPPY_STOP_M = 7,         // a esta distancia ya no empujan: no te aplastan
};

static struct {
    uint8_t push;
    uint32_t push_car, last_velocity[3], last_speed, last_target, target_until, quiet_until;
    bool primed, puppy;
    unsigned puppy_limit, puppy_count;
    uint32_t puppies[PUPPY_MAX], last_ride, next_steer;
} chaos;

static const char *const push_names[] = {"No", "Normal", "Bestia"};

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

/* Doble de un float, sumando 1 al exponente (solo números normales; el resto se deja igual). */
static uint32_t doubled(uint32_t raw)
{
    uint32_t exponent = (raw >> 23) & 255u;
    return exponent && exponent < 254 ? raw + (UINT32_C(1) << 23) : raw;
}

/* ---------------------------------------------------------------- empuje */

/* La persona más cercana a [front] (a 3 m o menos), entre las que el juego tiene alrededor del jugador. */
static uint32_t ped_at(uint32_t player, const int front[3])
{
    uint32_t nearby[1 + 8] = {8};
    unsigned count = CALL(NEARBY_PEDS, player, (uintptr_t)nearby, UINT32_MAX);
    for (unsigned i = 1; i <= count && i <= 8; ++i) {
        uint32_t ped = nearby[i];
        if (!alive_entity(ped)) continue;
        int at[3];
        entity_point(ped, at);
        if (absolute(at[0] - front[0]) <= 3 && absolute(at[1] - front[1]) <= 3 && absolute(at[2] - front[2]) <= 3)
            return ped;
    }
    return 0;
}

static void push_hit(uint32_t time, uint32_t car, uint32_t player)
{
    uint32_t front_raw[4] = {0};
    invoke_with_result(LOCAL_OFFSET, (uint32_t[]){car, 0, bits(3.0f), 0}, 4, front_raw);
    uint32_t target = CALL(NEAR_CAR, front_raw[0], front_raw[1], front_raw[2], bits(4.5f), 0, 70);
    bool ped = false;
    if (target == car || !alive_entity(target)) target = 0;
    if (!target) {
        int front[3];
        for (unsigned i = 0; i < 3; ++i) front[i] = bits_int(front_raw[i]);
        target = ped_at(player, front);
        ped = target != 0;
    }
    // Contra una pared o un poste no se hace nada: ahí sí se frena como siempre.
    if (!target || (target == chaos.last_target && (int32_t)(time - chaos.target_until) < 0)) return;
    uint32_t velocity[3] = {chaos.last_velocity[0], chaos.last_velocity[1], chaos.last_velocity[2]};
    if (chaos.push == PUSH_BEAST) {
        velocity[0] = doubled(velocity[0]);
        velocity[1] = doubled(velocity[1]);
        velocity[2] = bits(9.0f);  // y para arriba
    }
    if (ped) CALL(PED_RAGDOLL, target, 3000, 4000, 0, 1, 1, 0);
    CALL(SET_VELOCITY, target, velocity[0], velocity[1], velocity[2]);
    CALL(FORWARD_SPEED, car, chaos.last_speed);  // tu carro no pierde velocidad
    chaos.last_target = target;
    chaos.target_until = time + PUSH_COOLDOWN_MS;
    chaos.quiet_until = time + 150;  // el choque sigue unos fotogramas: que no cuente otra vez
}

static void push_tick(uint32_t time, uint32_t player)
{
    uint32_t car = vehicles.car;  // solo al volante
    if (!chaos.push || !car) {
        chaos.primed = false;
        return;
    }
    if (chaos.push_car != car) {
        chaos.push_car = car;
        chaos.primed = false;
    }
    // Un float positivo se compara como entero: más de 4 m/s (unos 15 km/h) antes del golpe.
    if (chaos.primed && (int32_t)(time - chaos.quiet_until) >= 0 && chaos.last_speed > bits(4.0f) &&
        CALL(COLLIDED, car))
        push_hit(time, car, player);
    if ((int32_t)(time - chaos.quiet_until) < 0) return;  // se guarda la velocidad de antes del golpe
    uint32_t velocity[4] = {0};
    invoke_with_result(GET_VELOCITY, (uint32_t[]){car}, 1, velocity);
    for (unsigned i = 0; i < 3; ++i) chaos.last_velocity[i] = velocity[i];
    chaos.last_speed = CALL(ENTITY_SPEED, car);
    chaos.primed = true;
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

static void puppy_tick(uint32_t time, uint32_t player)
{
    if (!chaos.puppy || !player) return;
    uint32_t ride = CALL(CURRENT_CAR, player, 0);
    if (ride && ride != chaos.last_ride) puppy_remember(ride);
    chaos.last_ride = ride;
    if ((int32_t)(time - chaos.next_steer) < 0) return;
    chaos.next_steer = time + PUPPY_STEER_MS;
    int player_at[3];
    entity_point(player, player_at);
    for (unsigned i = 0; i < chaos.puppy_count;) {
        uint32_t car = chaos.puppies[i];
        if (!alive_entity(car)) {  // destruido o borrado: se olvida
            puppy_release(i);
            continue;
        }
        // El que vas usando no te sigue, y si alguien más lo maneja, tampoco.
        if (car != ride && !CALL(DRIVER, car, UINT32_MAX)) puppy_follow(car, player_at);
        ++i;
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
    puppy_tick(time, player);
}
