/* V2.61: variantes de zombis. Se incluye dentro de phase_one.c (usa su tabla de infectados).
 *
 * - Gordito: modelos gordos del juego. Más lento, el doble de vida, no lo tumbas al empujarlo y
 *   golpea más fuerte las puertas y ventanas.
 * - Velocista: corre. La mitad de vida. 1 de cada 20 de día y 1 de cada 8 de noche.
 * - Acorazado: policías infectados. Solo cuenta el tiro en la cabeza (o un golpe enorme: explosión o carro).
 * - Al volante: un conductor infectado que embiste el carro del jugador.
 * - Pepito el kamikaze: espera en el borde de un puente, un paso elevado, un cerro o un techo y se lanza.
 * - Gritón: cuando ve al jugador grita y atrae a los zombis de alrededor.
 *
 * Todo con números enteros (metros enteros): el plugin no usa la unidad de coma flotante. */

enum { ZV_NORMAL, ZV_GORDITO, ZV_VELOCISTA, ZV_ACORAZADO, ZV_VOLANTE, ZV_PEPITO, ZV_GRITON };
enum {
    HEAVY_HEALTH = 400, RUNNER_HEALTH = 150, ARMORED_HEALTH = 1100, SPIDER_HEALTH = 500,
    PACED_MAX = 12,
    ZD_ENGINE = 0, ZD_HOOD = 13, ZD_WINDOWS = 15,  // piezas de damage_core.h (DP_ENGINE, DP_HOOD, DP_WINDOWS)
};

static const uint32_t heavy_models[] = {
    UINT32_C(0x61D201B3), // a_m_m_fatlatin_01
    UINT32_C(0xFAB48BCB), // a_f_m_fatbla_01
    UINT32_C(0x38BAD33B), // a_f_m_fatwhite_01
};
static const uint32_t armored_city = UINT32_C(0x5E3DA4A4);  // s_m_y_cop_01
static const uint32_t armored_rural = UINT32_C(0xB144F9B9); // s_m_y_sheriff_01
static const uint16_t scream_text[] = u"Los Santos Zombi: un griton llamo a la horda";
static const uint16_t spider_text[] = u"Los Santos Zombi: sobrevivio a la caida";

static bool variant_models_requested;
static uint32_t variant_random_state = UINT32_C(0x6d2b79f5);
static uint32_t scream_until, next_volante;

typedef struct {
    uint32_t ped;
    uint8_t variant;
    bool fighting, running;
} Paced;
static Paced paced[PACED_MAX];
static unsigned paced_count;

/* Azar propio: no cambia el de las oleadas urbanas ni el del mundo. */
static unsigned variant_random(unsigned bound)
{
    uint32_t value = variant_random_state;
    value ^= value << 13;
    value ^= value >> 17;
    value ^= value << 5;
    variant_random_state = value;
    return value % bound;
}

static bool heavy_model(uint32_t model)
{
    for (unsigned i = 0; i < sizeof(heavy_models) / sizeof(*heavy_models); ++i) {
        if (heavy_models[i] == model) return true;
    }
    return false;
}

static void request_variant_models(void)
{
    if (variant_models_requested) return;
    for (unsigned i = 0; i < sizeof(heavy_models) / sizeof(*heavy_models); ++i) {
        (void)CALL(LSZ_REQUEST_MODEL, heavy_models[i]);
    }
    (void)CALL(LSZ_REQUEST_MODEL, armored_city);
    (void)CALL(LSZ_REQUEST_MODEL, armored_rural);
    variant_models_requested = true;
}

static void release_variant_models(void)
{
    if (!variant_models_requested) return;
    for (unsigned i = 0; i < sizeof(heavy_models) / sizeof(*heavy_models); ++i) {
        (void)CALL(LSZ_RELEASE_MODEL, heavy_models[i]);
    }
    (void)CALL(LSZ_RELEASE_MODEL, armored_city);
    (void)CALL(LSZ_RELEASE_MODEL, armored_rural);
    variant_models_requested = false;
}

/* El modelo de cada zombi que aparece: 1 de cada 6 gordito, 1 de cada 12 policía, el resto el de siempre.
 * Si el modelo aún no está cargado sale el civil normal. */
static uint32_t horde_model(bool city)
{
    request_variant_models();
    const unsigned roll = variant_random(12);
    uint32_t model = CIVILIAN_MODEL;
    if (roll < 2) model = heavy_models[variant_random(sizeof(heavy_models) / sizeof(*heavy_models))];
    else if (roll == 2) model = city ? armored_city : armored_rural;
    return CALL(LSZ_MODEL_LOADED, model) ? model : CIVILIAN_MODEL;
}

static bool night_time(void)
{
    const uint32_t hour = CALL0(GET_CLOCK_HOURS);
    return hour >= 20 || hour < 6;
}

static void set_health(uint32_t ped, uint32_t health)
{
    (void)CALL(SET_PED_MAX_HEALTH, ped, health);
    (void)CALL(SET_ENTITY_HEALTH, ped, health);
}

/* Se decide una sola vez, cuando el zombi se activa. La variante va en la entrada de la tabla, así que se
 * conserva aunque el zombi se aleje y vuelva. */
static void prepare_variant(Infection *entry)
{
    entry->variant_ready = true;
    if (entry->story) return;
    const uint32_t ped = entry->id;
    if (!entry->variant) {
        const uint32_t model = CALL(LSZ_PED_MODEL, ped);
        if (heavy_model(model)) entry->variant = ZV_GORDITO;
        else if (is_response(model)) entry->variant = ZV_ACORAZADO;
        else {
            const unsigned roll = variant_random(1000);
            const unsigned runners = night_time() ? 125 : 50;
            if (roll < runners) entry->variant = ZV_VELOCISTA;
            else if (roll < runners + 60) entry->variant = ZV_GRITON;
        }
    }
    switch (entry->variant) {
    case ZV_GORDITO:
        set_health(ped, HEAVY_HEALTH);
        (void)CALL(SET_PED_RAGDOLL_FROM_PLAYER, ped, 0);
        break;
    case ZV_VELOCISTA:
        set_health(ped, RUNNER_HEALTH);
        break;
    case ZV_ACORAZADO:
        set_health(ped, ARMORED_HEALTH);
        (void)CALL(SET_PED_ARMOUR, ped, 100);
        (void)CALL(SET_PED_CRITICAL_HITS, ped, 1);
        break;
    default:
        break;
    }
    if (entry->variant != ZV_NORMAL) {
        lsz_trace_event("variante %u para el zombi %08X", (unsigned)entry->variant, (unsigned)ped);
    }
}

/* Los gorditos, velocistas y acorazados más cercanos se atienden cada fotograma. */
/* entry_player: el jugador de la última vuelta de resolve_infected (declarado en phase_one.c). */

static void note_paced(const Infection *entry)
{
    if (paced_count >= PACED_MAX) return;
    if (entry->variant != ZV_GORDITO && entry->variant != ZV_VELOCISTA && entry->variant != ZV_ACORAZADO) return;
    bool fighting = false;
    for (unsigned i = 0; i < PACED_MAX; ++i) {
        if (paced[i].ped == entry->id) fighting = paced[i].fighting;
    }
    Paced *slot = &paced[paced_count++];
    slot->ped = entry->id;
    slot->variant = entry->variant;
    slot->fighting = fighting && entry->task_assigned;
    slot->running = entry->task_assigned && entry->target == entry_player;
}

static bool head_bone(uint32_t bone)
{
    return bone == 31086 || bone == 12844 || bone == 39317;  // SKEL_Head, IK_Head, SKEL_Neck_1
}

/* Acorazado: los tiros al cuerpo no cuentan (se le devuelve la vida); en la cabeza cae.
 * Un golpe enorme de una sola vez (explosión, atropello) sí lo tumba. */
static void armored_check(uint32_t ped)
{
    const uint32_t health = CALL(GET_ENTITY_HEALTH, ped);
    if (!health || health >= ARMORED_HEALTH) return;
    uint32_t bone = 0;
    const bool hit = CALL(GET_PED_LAST_DAMAGE_BONE, ped, (uint32_t)(uintptr_t)&bone) != 0;
    (void)CALL(CLEAR_PED_LAST_DAMAGE_BONE, ped);
    if (hit && head_bone(bone)) {
        lsz_trace_event("acorazado %08X: tiro en la cabeza", (unsigned)ped);
        (void)CALL(SET_ENTITY_HEALTH, ped, 0);
    } else if (health > 500) {
        (void)CALL(SET_ENTITY_HEALTH, ped, ARMORED_HEALTH);
        (void)CALL(SET_PED_ARMOUR, ped, 100);
    }
}

/* Cada fotograma: el ritmo de paso solo dura un fotograma en este juego, por eso se repite. */
static void pace_variants(uint32_t player, bool chasing)
{
    for (unsigned i = 0; i < paced_count; ++i) {
        Paced *slot = &paced[i];
        const uint32_t ped = slot->ped;
        if (!ped || !CALL(LSZ_EXISTS, ped) || CALL(LSZ_DEAD, ped, 0)) {
            slot->ped = 0;
            continue;
        }
        if (slot->variant == ZV_ACORAZADO) {
            armored_check(ped);
            continue;
        }
        if (CALL(LSZ_PED_IN_VEHICLE, ped, 0)) continue;
        (void)CALL(PLAYER_MOVE_RATE, ped, slot->variant == ZV_GORDITO ? lsz_float(0.78f) : lsz_float(1.12f));
        // El velocista llega corriendo; ya encima del jugador pasa a atacar.
        if (slot->variant == ZV_VELOCISTA && chasing && slot->running && !slot->fighting &&
            close_to(ped, player, 2.6f)) {
            zombie_sound(LSZ_FX_ATAQUE, ped, player);  // V2.62
            (void)CALL(TASK_COMBAT, ped, player, 0, 16);
            (void)CALL(KEEP_TASK, ped, 1);
            slot->fighting = true;
        }
    }
}

static uint32_t chase_speed(const Infection *entry)
{
    return entry->variant == ZV_VELOCISTA ? lsz_float(3.0f) : lsz_float(2.0f);
}

/* Gritón: al ver al jugador de cerca grita (V2.62: su propio grito) y durante 6 s
 * todos los zombis a 90 m lo oyen. */
static void griton_scream(uint32_t time, Infection *entry, uint32_t player)
{
    if (entry->variant != ZV_GRITON || entry->screamed || !close_to(entry->id, player, 35.0f)) return;
    entry->screamed = true;
    // V2.62: uno de los cuatro gritos de la carpeta Effects; si no están, el grito del juego.
    const unsigned first = world_random(4);
    bool played = false;
    for (unsigned k = 0; k < 4 && !played; ++k) played = lsz_effect_play(LSZ_FX_GRITON_1 + (first + k) % 4, 256);
    if (!played) (void)CALL(PLAY_PAIN, entry->id, 8, 0, 0);
    scream_until = time + 6000;
    urban_wave.alerted = true;
    lsz_show(scream_text);
    lsz_trace_event("griton %08X: grita", (unsigned)entry->id);
}

/* Al volante: un conductor del tráfico se infecta y embiste el carro del jugador (1 cada 50-90 s). */
static bool volante_driver(uint32_t time, uint32_t driver, uint32_t car, uint32_t player)
{
    const uint32_t player_car = CALL(PED_VEHICLE, player, 0);
    if (!hunting_player || infected_player == player || !player_car || car == player_car ||
        !due(time, next_volante) || !infection_room() || !close_to(driver, player, 90.0f)) return false;
    next_volante = time + 50000 + variant_random(40001);
    add_infection(driver, time, player, true, false, false);
    Infection *entry = &infected[infection_count - 1];
    entry->variant = ZV_VOLANTE;
    entry->variant_ready = true;
    (void)CALL(SET_DRIVER_AGGRESSIVENESS, driver, lsz_float(1.0f));
    (void)CALL(SET_DRIVER_ABILITY, driver, lsz_float(1.0f));
    // Misión 2 = embestir; estilo 786468 = sin semáforos, por donde sea.
    (void)CALL(TASK_VEHICLE_MISSION_PED_TARGET, driver, car, player, 2, lsz_float(30.0f), 786468,
               lsz_float(-1.0f), lsz_float(-1.0f), 1);
    (void)CALL(KEEP_TASK, driver, 1);
    lsz_trace_event("al volante: %08X embiste al jugador", (unsigned)driver);
    return true;
}

/* El conductor infectado sigue embistiendo; con el carro parado junto al jugador se baja a morder. */
static bool volante_busy(uint32_t ped, uint32_t player)
{
    if (!CALL(LSZ_PED_IN_VEHICLE, ped, 0)) return false;
    const uint32_t car = CALL(PED_VEHICLE, ped, 0);
    if (car && CALL(ENTITY_SPEED, car) < lsz_float(1.0f) && close_to(ped, player, 12.0f)) {
        (void)CALL(LEAVE_VEHICLE, ped, car, 0);
    }
    return true;
}

/* ---------------- Pepito el kamikaze ---------------- */

enum { PEPITO_IDLE, PEPITO_WAITING, PEPITO_FALLING };
static struct {
    uint32_t ped, next_check, give_up, jumped_at, land_ms, cooldown;
    int jump_x, jump_y, top, bottom, last_distance;
    unsigned cursor;
    uint8_t stage;
    bool survives, spider, on_foot, car_hit;
} pepito;

static unsigned integer_sqrt(unsigned value)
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

/* Tiempo de caída en ms desde h metros: raíz(2h/9,8). */
static unsigned fall_ms(int height)
{
    return height > 0 ? integer_sqrt(204082u * (unsigned)height) : 0;
}

/* ¿Sobrevive? Hasta 20 m sí (se levanta tambaleando); más alto se revienta, salvo 1 de cada 10. */
static bool fall_survived(int height, bool *spider)
{
    *spider = false;
    if (height <= 20) return true;
    *spider = variant_random(10) == 0;
    return *spider;
}

static bool probe_ground(LszVector point, int from, int *height)
{
    uint32_t ground = 0;
    if (!CALL(GROUND_HEIGHT, point.x, point.y, grid_float(from), (uint32_t)(uintptr_t)&ground, 0)) return false;
    *height = grid_coordinate(ground);
    return true;
}

static LszVector offset_point(uint32_t anchor, int x, int y)
{
    return VECTOR(LSZ_WAYPOINT_OFFSET, anchor, grid_float(x), grid_float(y), 0);
}

static int span(int a, int b) { return a > b ? a - b : b - a; }

/* Busca un sitio alto junto al camino. En carro: a 85-100 m adelante (encima de la vía o a un lado);
 * a pie (en la ciudad): techos a unos 22 m alrededor. Devuelve el borde: dónde se para y dónde salta. */
static bool find_ledge(uint32_t anchor, bool on_foot, int low, LszVector *stand, int *top, int *bottom,
                       int *jump_x, int *jump_y)
{
    static const int drive_x[] = {0, -20, 20, 0, -20, 20};
    static const int drive_y[] = {85, 90, 90, 100, 100, 100};
    static const int foot_x[] = {0, 16, 22, 16, 0, -16, -22, -16};
    static const int foot_y[] = {22, 16, 0, -16, -22, -16, 0, 16};
    const unsigned count = on_foot ? 8u : 6u;
    const unsigned pick = pepito.cursor++ % count;
    const int cx = on_foot ? foot_x[pick] : drive_x[pick];
    const int cy = on_foot ? foot_y[pick] : drive_y[pick];
    // Hacia dónde se busca el borde: hacia el jugador (a pie y encima de la vía) o hacia la vía (a un lado).
    const int tx = 0;
    const int ty = on_foot ? 0 : cx ? cy : cy - 32;
    const int minimum = on_foot ? 8 : 6;
    int height;
    if (!probe_ground(offset_point(anchor, cx, cy), low + 45, &height) ||
        height < low + minimum || height > low + 40) return false;
    // Plano: no un poste, un letrero ni la copa de un árbol.
    int side;
    if (!probe_ground(offset_point(anchor, cx + 3, cy), height + 3, &side) || span(side, height) > 1) return false;
    if (!probe_ground(offset_point(anchor, cx - 3, cy), height + 3, &side) || span(side, height) > 1) return false;
    int previous_x = cx, previous_y = cy;
    for (int k = 1; k <= 16; ++k) {
        const int x = cx + (tx - cx) * k / 16;
        const int y = cy + (ty - cy) * k / 16;
        int below;
        if (!probe_ground(offset_point(anchor, x, y), height + 2, &below)) return false;
        if (below <= height - 4) {
            if (height - below < minimum) return false;
            const LszVector edge = offset_point(anchor, previous_x, previous_y);
            const LszVector air = offset_point(anchor, x, y);
            *stand = (LszVector){edge.x, edge.y, grid_float(height + 2)};
            *top = height;
            *bottom = below;
            *jump_x = grid_coordinate(air.x);
            *jump_y = grid_coordinate(air.y);
            return true;
        }
        if (span(below, height) > 2) return false;  // escalones o rampa: no es un borde limpio
        previous_x = x;
        previous_y = y;
    }
    return false;
}

static void pepito_reset(uint32_t time)
{
    pepito.stage = PEPITO_IDLE;
    pepito.ped = 0;
    pepito.cooldown = time + 35000 + variant_random(40001);
}

static Infection *pepito_entry(void)
{
    for (unsigned i = 0; i < infection_count; ++i) {
        if (infected[i].id == pepito.ped) return &infected[i];
    }
    return 0;
}

static void pepito_search(uint32_t time, uint32_t player)
{
    if (!due(time, pepito.next_check) || !due(time, pepito.cooldown)) return;
    pepito.next_check = time + 1500;
    if (!hunting_player || infected_player == player || !infection_room()) return;
    const uint32_t vehicle = CALL(PED_VEHICLE, player, 0);
    const bool on_foot = !vehicle;
    if (on_foot ? local_limit != URBAN_LIMIT : CALL(ENTITY_SPEED, vehicle) < lsz_float(9.0f)) return;
    const LszVector here = VECTOR(LSZ_GET_COORDS, player, 1);
    int low;
    if (!probe_ground(here, grid_coordinate(here.z) + 2, &low)) return;
    LszVector stand = {0, 0, 0};
    int top = 0, bottom = 0, jump_x = 0, jump_y = 0;
    if (!find_ledge(on_foot ? player : vehicle, on_foot, low, &stand, &top, &bottom, &jump_x, &jump_y)) return;
    if (!load_civilians()) return;
    const uint32_t ped = spawn_at(stand, false, horde_model(local_limit == URBAN_LIMIT));
    release_civilian_model();
    if (!ped) return;
    add_infection(ped, time, 0, true, true, false);
    Infection *entry = &infected[infection_count - 1];
    entry->variant = ZV_PEPITO;
    entry->task_assigned = true;
    (void)CALL(FACE_ENTITY, ped, player, 4000);
    pepito.ped = ped;
    pepito.stage = PEPITO_WAITING;
    pepito.on_foot = on_foot;
    pepito.top = top;
    pepito.bottom = bottom;
    pepito.jump_x = jump_x;
    pepito.jump_y = jump_y;
    pepito.last_distance = 1 << 20;
    pepito.give_up = time + 25000;
    lsz_trace_event("pepito %08X: en un borde a %d m de altura", (unsigned)ped, top - bottom);
}

static void pepito_jump(uint32_t time)
{
    const uint32_t ped = pepito.ped;
    const int height = pepito.top - pepito.bottom;
    pepito.survives = fall_survived(height, &pepito.spider);
    if (pepito.survives) (void)CALL(SET_ENTITY_INVINCIBLE, ped, 1);
    // Un paso al vacío desde el borde.
    (void)CALL(SET_ENTITY_COORDS, ped, grid_float(pepito.jump_x), grid_float(pepito.jump_y),
               grid_float(pepito.top + 1), 0, 0, 0, 0);
    (void)CALL(SET_PED_TO_RAGDOLL, ped, 3000, 4000, 0, 1, 1, 0);
    (void)CALL(PLAY_PAIN, ped, 8, 0, 0);
    pepito.stage = PEPITO_FALLING;
    pepito.jumped_at = time;
    pepito.land_ms = fall_ms(height);
    pepito.car_hit = false;
    lsz_trace_event("pepito %08X: salta %d m", (unsigned)ped, height);
}

/* Si cae sobre el carro: adelante golpea el capó y el motor; si no, el techo y los vidrios. */
static void pepito_car_hit(uint32_t ped, uint32_t vehicle)
{
    pepito.car_hit = true;
    const LszVector front = offset_point(vehicle, 0, 2);
    const bool hood = CALL(LSZ_ENTITY_AT_COORD, ped, front.x, front.y, front.z, lsz_float(1.6f),
                           lsz_float(1.6f), lsz_float(3.0f), 0, 1, 0) != 0;
    if (hood) {
        lsz_damage_hit(vehicle, ZD_HOOD, 300);
        lsz_damage_hit(vehicle, ZD_ENGINE, 220);
        (void)CALL(SET_VEHICLE_DAMAGE, vehicle, 0, lsz_float(1.4f), lsz_float(0.6f),
                   lsz_float(400.0f), lsz_float(1.2f), 1);
    } else {
        lsz_damage_hit(vehicle, ZD_WINDOWS, 350);
        (void)CALL(SET_VEHICLE_DAMAGE, vehicle, 0, 0, lsz_float(1.0f),
                   lsz_float(400.0f), lsz_float(1.3f), 1);
    }
    lsz_trace_event("pepito %08X: cae sobre el carro (%s)", (unsigned)ped, hood ? "capo" : "techo");
}

static void pepito_release(void);

static void update_pepito(uint32_t time, uint32_t player)
{
    if (scene_escape) {
        // V2.63: sin Pepito en las huidas; si ya esperaba en un borde, se queda como un zombi más.
        if (pepito.stage != PEPITO_IDLE) {
            Infection *entry = pepito_entry();
            if (entry) entry->task_assigned = false;
            pepito_release();
            pepito.cooldown = time + 35000;
        }
        return;
    }
    if (pepito.stage == PEPITO_IDLE) {
        pepito_search(time, player);
        return;
    }
    const uint32_t ped = pepito.ped;
    if (!CALL(LSZ_EXISTS, ped) || CALL(LSZ_DEAD, ped, 0)) {
        pepito_reset(time);
        return;
    }
    const uint32_t vehicle = CALL(PED_VEHICLE, player, 0);
    if (pepito.stage == PEPITO_WAITING) {
        const LszVector here = VECTOR(LSZ_GET_COORDS, player, 1);
        const int dx = grid_coordinate(here.x) - pepito.jump_x;
        const int dy = grid_coordinate(here.y) - pepito.jump_y;
        const int distance = (int)integer_sqrt((unsigned)(dx * dx + dy * dy));
        int lead = 5;
        if (vehicle) {
            const int speed = grid_coordinate(CALL(ENTITY_SPEED, vehicle));
            lead = speed * (int)fall_ms(pepito.top - pepito.bottom) / 1000 + 3;
        }
        const bool coming = distance < pepito.last_distance || !vehicle;
        pepito.last_distance = distance;
        if (distance <= lead && coming) {
            pepito_jump(time);
        } else if (due(time, pepito.give_up) || distance > 160) {
            // Se le pasó el momento: se queda como un zombi más.
            Infection *entry = pepito_entry();
            if (entry) entry->task_assigned = false;
            pepito_reset(time);
        }
        return;
    }
    const uint32_t elapsed = time - pepito.jumped_at;
    if (vehicle && !pepito.car_hit && elapsed < pepito.land_ms + 900 && close_to(ped, vehicle, 2.8f)) {
        pepito_car_hit(ped, vehicle);
    }
    if (elapsed < pepito.land_ms + 1500) return;
    Infection *entry = pepito_entry();
    if (pepito.survives) {
        (void)CALL(SET_ENTITY_INVINCIBLE, ped, 0);
        if (pepito.spider) {
            // «Camila Spider-Man»: se levanta de una caída imposible y viene corriendo.
            set_health(ped, SPIDER_HEALTH);
            if (entry) entry->variant = ZV_VELOCISTA;
            lsz_show(spider_text);
        }
        if (entry) entry->task_assigned = false;
    } else {
        (void)CALL(SET_ENTITY_HEALTH, ped, 0);
    }
    pepito_reset(time);
}

static void pepito_release(void)
{
    if (pepito.stage == PEPITO_FALLING && pepito.survives && pepito.ped && CALL(LSZ_EXISTS, pepito.ped)) {
        (void)CALL(SET_ENTITY_INVINCIBLE, pepito.ped, 0);
    }
    pepito.stage = PEPITO_IDLE;
    pepito.ped = 0;
}

static bool pepito_holding(uint32_t ped)
{
    return pepito.stage != PEPITO_IDLE && ped == pepito.ped;
}

static void variants_reset(void)
{
    pepito_release();
    pepito.cooldown = pepito.next_check = 0;
    paced_count = 0;
    scream_until = next_volante = 0;
    variant_models_requested = false;
}

static void variants_pause(void)
{
    pepito_release();
    paced_count = 0;
    release_variant_models();
}
