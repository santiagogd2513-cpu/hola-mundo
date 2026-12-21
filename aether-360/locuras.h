/*
 * Aether 360 V2.16: Locuras (Jugador → Locuras).
 *
 * Volaré: cuando sales volando (te atropellan, te golpean, te caes) sigues de largo deslizándote y con menos
 *   gravedad. Suave (frena en unos 3 s), Fuerte (unos 12 s) o Sin freno (sigue hasta chocar con algo, hasta 5 min).
 *   Opcional: sin daño mientras vuelas, y lo mismo para los peatones que salgan volando cerca de ti.
 * Gravedad del mundo: Normal, Baja, Luna o Cero (la del propio juego; afecta sobre todo a carros y objetos).
 * Paracaídas loco: con el paracaídas abierto, Borracho (vaivén y cámara mareada), Tormenta (ráfagas de viento al
 *   azar) o Licuadora (das vueltas y te sacude todo).
 * Caída libre: te sube a la altura elegida (de 10 a 999.999 m) sobre donde estás, con paracaídas. Si vas
 *   manejando, sube con todo y vehículo.
 * Meteorito: al caer (a más de 30 m del suelo y sin paracaídas abierto) no hay velocidad máxima: sigues
 *   acelerando, te prendes y al llegar al suelo hay una explosión más grande cuanto más rápido ibas. A ti no te
 *   pasa nada (ni la caída, ni el fuego, ni la explosión).
 *
 * Sin coma flotante: velocidades en cm/s, alturas en cm, ángulos en grados (tabla de senos ×10000).
 */

static void help_box(const char *text);

#define LOCURAS_NATIVES(X) \
    X(IS_RAGDOLL, 0x82dd41e0, 0x61692fa9) \
    X(EXPLOSION, 0x82d85cf0, 0x6fe63c33) \
    X(WORLD_GRAVITY, 0x82d67cb8, 0x84e286dd) \
    X(STOP_FIRE, 0x82d799e0, 0xfebb9abb) \
    X(SHAKE_CAM, 0x82d594b0, 0x75c9041d) \
    X(STOP_SHAKE, 0x82d59570, 0xc44e23fe)

#define ADDRESS(name, address, hash) static const uint32_t name = address;
LOCURAS_NATIVES(ADDRESS)
#undef ADDRESS

static bool locuras_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
#define CHECK(name, address, hash) if (!exact_code(name, hash)) return false;
    LOCURAS_NATIVES(CHECK)
#undef CHECK
    return true;
}

/* Floats ya escritos en bits (el plugin no puede usar coma flotante). */
#define F_HALF UINT32_C(0x3F000000)
#define F_ONE UINT32_C(0x3F800000)
#define F_ONE_HALF UINT32_C(0x3FC00000)
#define F_TWO UINT32_C(0x40000000)
#define F_THREE UINT32_C(0x40400000)

enum {
    LOC_ROWS = 8,
    LOC_ROW_VOLARE = 0, LOC_ROW_SAFE, LOC_ROW_PEDS, LOC_ROW_GRAVITY, LOC_ROW_CHUTE, LOC_ROW_HEIGHT, LOC_ROW_LAUNCH,
    LOC_ROW_METEOR,
    PAD_FALL = 100,               // fila del teclado numérico para la altura
    SLIDES = 8,
    SLIDE_MEASURE_MS = 250,       // al empezar a volar se mide cuánto impulso trae
    SLIDE_START_CMS = 450,        // desde qué velocidad cuenta como «salir volando»
    SLIDE_MAX_MS = 300000,        // Sin freno: hasta 5 minutos
    FALL_MIN_M = 10, FALL_MAX_M = 999999, FALL_DEFAULT_M = 1000,
    METEOR_FROM_CMS = 1500,       // cayendo a más de 54 km/h…
    METEOR_HEIGHT_CM = 3000,      // …y a más de 30 m del suelo
    GRAVITY_CMS2 = 981,
};

static const char *const volare_names[] = {"No", "Suave", "Fuerte", "Sin freno"};
static const char *const gravity_names[] = {"Normal", "Baja", "Luna", "Cero"};
static const char *const chute_names[] = {"No", "Borracho", "Tormenta", "Licuadora"};
static const char *const locuras_rows[] = {"Volaré", "Volar sin daño", "Volaré a los peatones", "Gravedad del mundo",
                                           "Paracaídas loco", "Altura de caída libre", "Caída libre", "Meteorito"};

struct Slide {
    uint32_t ped, start, refresh, stuck_since;
    int vx, vy, health;
    bool measuring;
};

static struct {
    uint8_t volare, gravity, chute;
    bool safe, peds, meteor;
    unsigned fall_m;
    struct Slide slides[SLIDES];
    uint32_t last_time, next_scan, next_gravity;
    uint8_t applied_gravity;
    // paracaídas loco
    bool chute_on, shaking;
    uint32_t chute_start, next_gust, gust_until;
    int sway_x, sway_y, gust_x, gust_y, gust_z;
    // meteorito
    uint32_t meteor_entity, meteor_start, protect_until, next_collision;
    int meteor_vz, meteor_peak;
    bool burning, proofed;
} loc;

static void locuras_reset(void)
{
    for (unsigned i = 0; i < sizeof loc; ++i) ((unsigned char *)&loc)[i] = 0;
    loc.fall_m = FALL_DEFAULT_M;
}

static int abs_int(int v) { return v < 0 ? -v : v; }

static void entity_velocity(uint32_t entity, int v[3])
{
    uint32_t raw[4] = {0};
    invoke_with_result(GET_VELOCITY, (uint32_t[]){entity}, 1, raw);
    for (unsigned i = 0; i < 3; ++i) v[i] = bits_cm(raw[i]);
}

static void entity_coords(uint32_t entity, int at[3])
{
    uint32_t raw[4] = {0};
    invoke_with_result(COORDS, (uint32_t[]){entity, 0}, 2, raw);
    for (unsigned i = 0; i < 3; ++i) at[i] = bits_cm(raw[i]);
}

/* ---------------------------------------------------------------- Volaré */

static struct Slide *slide_find(uint32_t ped)
{
    for (unsigned i = 0; i < SLIDES; ++i)
        if (loc.slides[i].ped == ped) return &loc.slides[i];
    return NULL;
}

static void slide_start(uint32_t time, uint32_t ped)
{
    if (slide_find(ped)) return;
    for (unsigned i = 0; i < SLIDES; ++i) {
        struct Slide *s = &loc.slides[i];
        if (s->ped) continue;
        s->ped = ped;
        s->start = time;
        s->refresh = time;
        s->stuck_since = 0;
        s->vx = s->vy = 0;
        s->health = (int)CALL(HEALTH, ped);
        s->measuring = true;
        return;
    }
}

/* Cuánto dura la frenada (ms) y qué parte de la gravedad se siente (%) en cada nivel. */
static const unsigned slide_decay_ms[] = {0, 3000, 12000, 0};
static const int slide_gravity_pct[] = {100, 70, 45, 30};

static void slide_tick(uint32_t time, int dt, struct Slide *s)
{
    uint32_t ped = s->ped;
    if (!CALL(ENTITY_EXISTS, ped)) {
        s->ped = 0;
        return;
    }
    int v[3];
    entity_velocity(ped, v);
    uint32_t since = time - s->start;
    if (s->measuring) {  // el golpe se reparte en varios fotogramas: se queda con el más fuerte
        if (abs_int(v[0]) + abs_int(v[1]) > abs_int(s->vx) + abs_int(s->vy)) s->vx = v[0], s->vy = v[1];
        if (since < SLIDE_MEASURE_MS) return;
        s->measuring = false;
    }
    int scale = 1000;  // ‰ de la velocidad inicial que se mantiene
    unsigned decay = slide_decay_ms[loc.volare];
    if (decay) scale = since >= decay ? 0 : (int)((decay - since) * 1000u / decay);
    int tx = s->vx * scale / 1000, ty = s->vy * scale / 1000;
    int target = abs_int(tx) + abs_int(ty), actual = abs_int(v[0]) + abs_int(v[1]);
    // Chocó con algo (va mucho más lento de lo que debería) o ya se frenó: se acaba.
    if (actual * 100 < target * 35) {
        if (!s->stuck_since) s->stuck_since = time;
    } else s->stuck_since = 0;
    bool stuck = s->stuck_since && time - s->stuck_since > 400;
    if (target < 150 || stuck || since > SLIDE_MAX_MS || CALL(SWIMMING, ped)) {
        s->ped = 0;
        return;
    }
    int lift = GRAVITY_CMS2 * (100 - slide_gravity_pct[loc.volare]) / 100 * dt / 1000;
    CALL(SET_VELOCITY, ped, cm_bits(tx), cm_bits(ty), cm_bits(v[2] + lift));
    if (time - s->refresh >= 800 && !CALL(IS_DEAD, ped, 0)) {  // que no se pare en mitad del vuelo
        s->refresh = time;
        CALL(PED_RAGDOLL, ped, 1500, 2000, 0, 1, 1, 0);
    }
    if (loc.safe && !CALL(IS_DEAD, ped, 0) && (int)CALL(HEALTH, ped) < s->health) CALL(SET_HEALTH, ped, s->health);
}

static int horizontal_speed(uint32_t ped)
{
    int v[3];
    entity_velocity(ped, v);
    return abs_int(v[0]) + abs_int(v[1]);
}

static void volare_tick(uint32_t time, int dt, uint32_t player_ped)
{
    if (!loc.volare) {
        for (unsigned i = 0; i < SLIDES; ++i) loc.slides[i].ped = 0;
        return;
    }
    if (player_ped && !slide_find(player_ped) && CALL(IS_RAGDOLL, player_ped) &&
        horizontal_speed(player_ped) > SLIDE_START_CMS)
        slide_start(time, player_ped);
    if (loc.peds && player_ped && (int32_t)(time - loc.next_scan) >= 0) {
        loc.next_scan = time + 150;
        uint32_t peds[1 + PUSH_PEDS] = {PUSH_PEDS};
        unsigned count = CALL(NEARBY_PEDS, player_ped, (uintptr_t)peds, UINT32_MAX);
        if (count > PUSH_PEDS) count = PUSH_PEDS;
        for (unsigned i = 1; i <= count; ++i) {
            uint32_t p = peds[i];
            if (p && CALL(ENTITY_EXISTS, p) && !slide_find(p) && CALL(IS_RAGDOLL, p) &&
                horizontal_speed(p) > SLIDE_START_CMS * 2)
                slide_start(time, p);
        }
    }
    for (unsigned i = 0; i < SLIDES; ++i)
        if (loc.slides[i].ped) slide_tick(time, dt, &loc.slides[i]);
}

/* ---------------------------------------------------------------- gravedad del mundo */

static void gravity_tick(uint32_t time)
{
    // El juego la puede devolver a normal (misiones, cargas): se vuelve a poner cada 2 s.
    if (loc.gravity == loc.applied_gravity && (!loc.gravity || (int32_t)(time - loc.next_gravity) < 0)) return;
    CALL(WORLD_GRAVITY, loc.gravity);
    loc.applied_gravity = loc.gravity;
    loc.next_gravity = time + 2000;
}

/* ---------------------------------------------------------------- paracaídas loco */

static void chute_stop(void)
{
    if (loc.shaking) CALL(STOP_SHAKE, 1);
    loc.shaking = loc.chute_on = false;
    loc.sway_x = loc.sway_y = 0;
}

static int signed_random(unsigned range) { return (int)random_below(2 * range + 1) - (int)range; }

static void crazy_chute_tick(uint32_t time, int dt, uint32_t ped)
{
    int state = ped ? (int)CALL(CHUTE_STATE, ped) : -1;
    bool open = loc.chute && (state == 1 || state == 2);  // abriéndose o abierto
    if (!open) {
        if (loc.chute_on) chute_stop();
        return;
    }
    if (!loc.chute_on) {
        loc.chute_on = true;
        loc.chute_start = time;
        loc.next_gust = time + 600;
        loc.gust_until = 0;
        static const char *const shakes[] = {"", "DRUNK_SHAKE", "HAND_SHAKE", "VIBRATE_SHAKE"};
        static const uint32_t amplitude[] = {0, F_TWO, F_THREE, F_ONE_HALF};
        CALL(SHAKE_CAM, (uintptr_t)shakes[loc.chute], amplitude[loc.chute]);
        loc.shaking = true;
    }
    int v[3];
    entity_velocity(ped, v);
    uint32_t since = time - loc.chute_start;
    int heading = bits_int(CALL(HEADING, ped));
    if (loc.chute == 1) {
        // Borracho: vaivén de lado a lado (3 s por vaivén), de hasta 4 m/s.
        int s = place_sine((int)(since % 3000u * 360u / 3000u));
        int side_x = place_cosine(heading), side_y = place_sine(heading);  // perpendicular al frente
        int sway_x = side_x * s / 10000 * 400 / 10000, sway_y = side_y * s / 10000 * 400 / 10000;
        v[0] += sway_x - loc.sway_x;
        v[1] += sway_y - loc.sway_y;
        loc.sway_x = sway_x, loc.sway_y = sway_y;
    } else {
        // Tormenta: ráfagas al azar cada 0,7 a 1,8 s. Licuadora: cada 0,25 s, más fuertes, y das vueltas.
        bool blender = loc.chute == 3;
        if ((int32_t)(time - loc.next_gust) >= 0) {
            unsigned power = blender ? 1600 : 1000;
            loc.gust_x = signed_random(power);
            loc.gust_y = signed_random(power);
            loc.gust_z = signed_random(blender ? 900 : 600);
            loc.gust_until = time + 300;
            loc.next_gust = time + (blender ? 250 : 700 + random_below(1100));
            if (!blender) CALL(SHAKE_CAM, (uintptr_t)"JOLT_SHAKE", F_ONE);
        }
        if ((int32_t)(loc.gust_until - time) > 0) {  // la ráfaga empuja durante 0,3 s
            v[0] += loc.gust_x * dt / 300;
            v[1] += loc.gust_y * dt / 300;
            v[2] += loc.gust_z * dt / 300;
        }
        if (blender) CALL(SET_HEADING, ped, int_bits(heading + 540 * dt / 1000));  // vuelta y media por segundo
    }
    CALL(SET_VELOCITY, ped, cm_bits(v[0]), cm_bits(v[1]), cm_bits(v[2]));
}

/* ---------------------------------------------------------------- caída libre */

static void free_fall_launch(void)
{
    uint32_t ped = CALL0(PLAYER_PED_ID);
    if (!ped || !CALL(ENTITY_EXISTS, ped) || CALL(IS_DEAD, ped, 0)) return;
    uint32_t car = CALL(CURRENT_CAR, ped, 0);
    uint32_t entity = car ? car : ped;
    int at[3];
    entity_coords(entity, at);
    int ground = at[2] - height_cm(entity);
    int z = ground + (int)loc.fall_m * 100;
    CALL(GIVE_WEAPON, ped, PARACHUTE_GADGET, 1, 0, 0);
    CALL(SET_COORDS, entity, cm_bits(at[0]), cm_bits(at[1]), cm_bits(z), 0, 0, 0, 1);
    CALL(SET_VELOCITY, entity, 0, 0, 0);
    menu.open = false;
    help_box(loc.meteor ? "¡Caída libre! Meteorito: no abras el paracaídas…" :
                          "¡Caída libre! Abre el paracaídas antes de llegar al suelo.");
}

static void fall_adjust(int step, bool fast)
{
    int next = (int)loc.fall_m + step * (fast ? 10000 : 100);
    if (!fast && (step < 0 ? loc.fall_m <= 100 : loc.fall_m < 100)) next = (int)loc.fall_m + step * 10;  // abajo de 100 m, de 10 en 10
    loc.fall_m = next < FALL_MIN_M ? FALL_MIN_M : next > FALL_MAX_M ? FALL_MAX_M : (unsigned)next;
}

/* ---------------------------------------------------------------- meteorito */

static void meteor_protect(uint32_t ped, bool on)
{
    if (on == loc.proofed) return;
    loc.proofed = on;
    // Balas no; fuego, explosiones y golpes sí. Al terminar vuelve lo del puño de fuego (que solo pone el fuego).
    if (on) CALL(PROOFS, ped, 0, 1, 1, 1, 0, 0, 0, 0);
    else CALL(PROOFS, ped, 0, powers.fire_punch, 0, 0, 0, 0, 0, 0);
}

static void meteor_end(uint32_t time)
{
    if (loc.burning && loc.meteor_entity && CALL(ENTITY_EXISTS, loc.meteor_entity))
        CALL(STOP_FIRE, loc.meteor_entity);
    loc.burning = false;
    loc.meteor_entity = 0;
    loc.protect_until = time + 2000;  // la protección dura 2 s más, por el fuego y las explosiones
}

static void meteor_impact(uint32_t time, uint32_t entity, int at[3], int ground, int speed)
{
    CALL(SET_COORDS, entity, cm_bits(at[0]), cm_bits(at[1]), cm_bits(ground + 100), 0, 0, 0, 1);
    CALL(SET_VELOCITY, entity, 0, 0, 0);
    // Una explosión grande en el centro y, cuanto más rápido, más anillos alrededor.
    CALL(EXPLOSION, cm_bits(at[0]), cm_bits(at[1]), cm_bits(ground), 8, F_TWO, 1, 0, F_THREE);
    unsigned rings = speed > 30000 ? 3 : speed > 10000 ? 2 : 1;
    for (unsigned r = 1; r <= rings; ++r) {
        int radius = (int)r * 800;
        for (int a = 0; a < 360; a += 60) {
            int x = at[0] + place_cosine(a + (int)r * 30) * radius / 10000;
            int y = at[1] + place_sine(a + (int)r * 30) * radius / 10000;
            CALL(EXPLOSION, cm_bits(x), cm_bits(y), cm_bits(ground), 7, F_ONE, 1, 0, F_ONE);
        }
    }
    meteor_end(time);
}

static void meteor_tick(uint32_t time, int dt, uint32_t ped)
{
    if (!ped) return;
    if (!loc.meteor_entity && loc.proofed && (int32_t)(time - loc.protect_until) >= 0) meteor_protect(ped, false);
    if (!loc.meteor) {
        if (loc.meteor_entity) meteor_end(time);
        return;
    }
    uint32_t car = CALL(CURRENT_CAR, ped, 0);
    uint32_t entity = car ? car : ped;
    if (loc.meteor_entity && loc.meteor_entity != entity) meteor_end(time);
    int state = (int)CALL(CHUTE_STATE, ped);
    if (!car && state >= 1) {  // abriste el paracaídas: se acabó el meteorito
        if (loc.meteor_entity) meteor_end(time);
        return;
    }
    int v[3];
    entity_velocity(entity, v);
    int h = height_cm(entity);
    if (!loc.meteor_entity) {
        if (v[2] > -METEOR_FROM_CMS || h < METEOR_HEIGHT_CM || !CALL(IN_AIR, entity)) return;
        loc.meteor_entity = entity;
        loc.meteor_start = time;
        loc.meteor_vz = v[2];
        loc.meteor_peak = 0;
        meteor_protect(ped, true);
    }
    int at[3];
    entity_coords(entity, at);
    if ((int32_t)(time - loc.next_collision) >= 0) {  // que el suelo esté cargado cuando llegues
        loc.next_collision = time + 500;
        CALL(REQUEST_COLLISION, cm_bits(at[0]), cm_bits(at[1]), cm_bits(at[2] - h));
    }
    // Sin velocidad máxima: la gravedad sigue sumando (el juego frenaría en unos 200 km/h).
    if (v[2] < loc.meteor_vz) loc.meteor_vz = v[2];
    loc.meteor_vz -= GRAVITY_CMS2 * dt / 1000;
    if (-loc.meteor_vz > loc.meteor_peak) loc.meteor_peak = -loc.meteor_vz;
    // Por seguridad, cerca del suelo que falte al menos una décima de segundo (para que el suelo alcance a cargar).
    if (h > 0 && h < 50000 && -loc.meteor_vz > h * 10) loc.meteor_vz = -h * 10;
    int step = -loc.meteor_vz * dt / 1000;
    if (h > 0 && h <= step + 300) {
        meteor_impact(time, entity, at, at[2] - h, loc.meteor_peak);
        return;
    }
    if (!loc.burning && time - loc.meteor_start > 1500) {  // después de 1,5 s acelerando: se prende
        CALL(ENTITY_FIRE, entity);
        loc.burning = true;
    }
    CALL(SET_VELOCITY, entity, cm_bits(v[0]), cm_bits(v[1]), cm_bits(loc.meteor_vz));
}

/* ---------------------------------------------------------------- cada fotograma */

static void locuras_tick(uint32_t time)
{
    int dt = loc.last_time ? (int)(time - loc.last_time) : 0;
    loc.last_time = time;
    if (dt < 0 || dt > 200) dt = 33;  // pausa, carga o primer fotograma
    uint32_t ped = CALL0(PLAYER_PED_ID);
    if (ped && !CALL(ENTITY_EXISTS, ped)) ped = 0;
    gravity_tick(time);
    volare_tick(time, dt, ped);
    crazy_chute_tick(time, dt, ped);
    meteor_tick(time, dt, ped);
}
