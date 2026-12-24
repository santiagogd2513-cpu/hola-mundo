/*
 * Aether 360 V2.6: poderes del jugador.
 *
 * Súper puño: el golpe (B, o gatillo derecho sin arma) lanza lejísimos a la persona o el vehículo que tengas delante.
 * Puño de fuego: lo que golpees se prende, y alrededor también.
 * Súper salto: el salto (X) sube a la altura elegida (de 2 a 40 m) y no te hace daño la caída.
 * Súper corrida: al correr (A) vas a la velocidad elegida (de 10 a 80 km/h).
 *
 * Sin coma flotante: alturas y velocidades en centímetros enteros (cm_bits).
 */

enum {
    JUMP_MIN = 2, JUMP_MAX = 40, JUMP_DEFAULT = 10,
    RUN_MIN = 10, RUN_MAX = 80, RUN_DEFAULT = 30, RUN_STEP = 10,
    PUNCH_FROM_MS = 120, PUNCH_UNTIL_MS = 650,  // cuándo cae el golpe después de apretar
    JUMP_WINDOW_MS = 500,                       // tiempo para despegar después de apretar X
};
#define UNARMED UINT32_C(0xA2719263)

static struct {
    bool punch, fire_punch, jump, run, proofed;
    unsigned jump_m, run_kmh;
    bool punch_held, jump_held;
    uint32_t punch_at, jump_at, landed_at, airborne_until;
    bool airborne, saved_ragdoll, gave_god;
} powers;

static void powers_reset(void)
{
    for (unsigned i = 0; i < sizeof powers; ++i) ((unsigned char *)&powers)[i] = 0;
    powers.jump_m = JUMP_DEFAULT;
    powers.run_kmh = RUN_DEFAULT;
}

/* ---------------------------------------------------------------- súper puño y puño de fuego */

static void burn(uint32_t target)
{
    uint32_t at[4] = {0};
    invoke_with_result(COORDS, (uint32_t[]){target, 0}, 2, at);
    int x = bits_cm(at[0]), y = bits_cm(at[1]), z = bits_cm(at[2]);
    CALL(ENTITY_FIRE, target);
    // Fuego que se riega (hasta 25 llamas cada uno) en el objetivo y a su alrededor.
    static const int around[][2] = {{0, 0}, {250, 0}, {-250, 0}, {0, 250}, {0, -250}};
    for (unsigned i = 0; i < 5; ++i)
        CALL(SCRIPT_FIRE, cm_bits(x + around[i][0]), cm_bits(y + around[i][1]), cm_bits(z - 50), 25, 0);
}

static void punch_target(uint32_t time, uint32_t target, bool ped, const int forward[2])
{
    if (powers.punch) {
        if (ped) CALL(PED_RAGDOLL, target, 4000, 6000, 0, 1, 1, 0);
        int push = ped ? 3500 : 2500, lift = ped ? 900 : 700;  // cm/s
        CALL(SET_VELOCITY, target, cm_bits(forward[0] * push / 10000), cm_bits(forward[1] * push / 10000),
             cm_bits(lift));
    }
    if (powers.fire_punch) burn(target);
    unsigned slot = chaos.recent_next++ % PUSH_RECENT;  // el mismo golpe no lo lanza dos veces
    chaos.recent[slot] = target;
    chaos.recent_until[slot] = time + PUNCH_UNTIL_MS;
}

/* Lo que esté justo delante del jugador (hasta 1,8 m) recibe el golpe. */
static bool punch_scan(uint32_t time, uint32_t ped)
{
    int heading = bits_int(CALL(HEADING, ped));
    int forward[2] = {-place_sine(heading), place_cosine(heading)};
    struct PushZone zone = {ped, heading, -30, 180, 80};
    bool hit = false;
    uint32_t peds[1 + PUSH_PEDS] = {PUSH_PEDS};
    unsigned count = CALL(NEARBY_PEDS, ped, (uintptr_t)peds, UINT32_MAX);
    if (count > PUSH_PEDS) count = PUSH_PEDS;
    for (unsigned i = 1; i <= count; ++i) {
        uint32_t target = peds[i];
        if (!alive_entity(target) || recently_pushed(time, target) || !in_zone(&zone, target, 30, 30)) continue;
        punch_target(time, target, true, forward);
        hit = true;
    }
    uint32_t cars[1 + PUSH_CARS] = {PUSH_CARS};
    count = CALL(NEARBY_CARS, ped, (uintptr_t)cars);
    if (count > PUSH_CARS) count = PUSH_CARS;
    for (unsigned i = 1; i <= count; ++i) {
        uint32_t target = cars[i];
        if (!CALL(ENTITY_EXISTS, target) || recently_pushed(time, target)) continue;
        int l, w;
        model_size(target, &l, &w);
        if (!in_zone(&zone, target, l, w)) continue;
        punch_target(time, target, false, forward);
        hit = true;
    }
    return hit;
}

static void punch_tick(uint32_t time, uint32_t ped, bool on_foot)
{
    if (!powers.punch && !powers.fire_punch) return;
    // Golpe: B (ligero/pesado/alterno) o disparar sin arma.
    bool held = on_foot && (CALL(CONTROL_DOWN, 0, 140) || CALL(CONTROL_DOWN, 0, 141) || CALL(CONTROL_DOWN, 0, 142) ||
                            (CALL(CONTROL_DOWN, 0, 24) && CALL(SELECTED_WEAPON, ped) == UNARMED));
    if (held && !powers.punch_held) powers.punch_at = time;
    powers.punch_held = held;
    if (!powers.punch_at) return;
    uint32_t since = time - powers.punch_at;
    if (since > PUNCH_UNTIL_MS || !on_foot) {
        powers.punch_at = 0;
        return;
    }
    if (since >= PUNCH_FROM_MS && punch_scan(time, ped)) powers.punch_at = 0;
}

/* El jugador no se quema con su propio fuego. */
static void fireproof_tick(uint32_t ped)
{
    if (powers.fire_punch == powers.proofed) return;
    powers.proofed = powers.fire_punch;
    CALL(PROOFS, ped, 0, powers.proofed, 0, 0, 0, 0, 0, 0);
}

/* ---------------------------------------------------------------- súper salto */

static void jump_protect(uint32_t ped, bool on)
{
    uint32_t player = CALL0(PLAYER_ID);
    if (on) {
        powers.saved_ragdoll = CALL(CAN_RAGDOLL, ped) != 0;
        powers.gave_god = !menu.god;
        if (powers.gave_god) CALL(SET_GOD, player, 1);
        CALL(SET_RAGDOLL, ped, 0);
    } else {
        if (powers.gave_god && !menu.god) CALL(SET_GOD, player, 0);
        if (!menu.no_ragdoll) CALL(SET_RAGDOLL, ped, powers.saved_ragdoll);
        powers.gave_god = false;
    }
}

static void jump_tick(uint32_t time, uint32_t ped, bool on_foot)
{
    bool in_air = CALL(IN_AIR, ped) != 0;
    if (powers.airborne) {
        // Protegido hasta medio segundo después de aterrizar (o 15 s, por si acaso).
        if (in_air) powers.landed_at = 0;
        else if (!powers.landed_at) powers.landed_at = time;
        if ((powers.landed_at && time - powers.landed_at > 500) || (int32_t)(time - powers.airborne_until) >= 0) {
            powers.airborne = false;
            jump_protect(ped, false);
        }
        return;
    }
    if (!powers.jump) return;
    bool held = on_foot && CALL(CONTROL_DOWN, 0, 22);
    if (held && !powers.jump_held && !in_air) powers.jump_at = time;
    powers.jump_held = held;
    if (!powers.jump_at) return;
    if (time - powers.jump_at > JUMP_WINDOW_MS || !on_foot || CALL(CLIMBING, ped) || CALL(SWIMMING, ped)) {
        powers.jump_at = 0;
        return;
    }
    if (!in_air) return;
    // Despegó: velocidad hacia arriba para llegar a la altura elegida, v = raíz(2·g·h).
    powers.jump_at = 0;
    uint32_t velocity[4] = {0};
    invoke_with_result(GET_VELOCITY, (uint32_t[]){ped}, 1, velocity);
    int up = (int)square_root(2u * 981u * powers.jump_m * 100u);
    CALL(SET_VELOCITY, ped, velocity[0], velocity[1], cm_bits(up));
    powers.airborne = true;
    powers.landed_at = 0;
    powers.airborne_until = time + 15000;
    jump_protect(ped, true);
}

/* ---------------------------------------------------------------- súper corrida */

static void run_tick(uint32_t ped, bool on_foot)
{
    if (!powers.run || !on_foot || !CALL(SPRINTING, ped) || CALL(IN_AIR, ped)) return;
    int target = (int)powers.run_kmh * 1000 / 36;  // cm/s
    int speed = bits_cm(CALL(ENTITY_SPEED, ped));
    if (speed >= target) return;
    // Empujón hacia delante proporcional a lo que falta (como hacen los entrenadores de PC).
    int force = (target - speed) / 4;
    if (force > 300) force = 300;
    CALL(FORCE, ped, 1, 0, cm_bits(force), 0, 0, 0, 0, 0, 1, 1, 1, 0, 1);
}

static void powers_tick(uint32_t time)
{
    uint32_t ped = CALL0(PLAYER_PED_ID);
    if (!ped || !CALL(ENTITY_EXISTS, ped)) return;
    bool on_foot = CALL(ON_FOOT, ped) && !CALL(IS_DEAD, ped, 0);
    fireproof_tick(ped);
    punch_tick(time, ped, on_foot);
    jump_tick(time, ped, on_foot);
    run_tick(ped, on_foot);
}

static void jump_adjust(int step)
{
    int next = (int)powers.jump_m + step;
    powers.jump_m = next < JUMP_MIN ? JUMP_MIN : next > JUMP_MAX ? JUMP_MAX : (unsigned)next;
}

static void run_adjust(int step)
{
    int next = (int)powers.run_kmh + step * RUN_STEP;
    powers.run_kmh = next < RUN_MIN ? RUN_MIN : next > RUN_MAX ? RUN_MAX : (unsigned)next;
}
