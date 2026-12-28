/*
 * El mecánico: minijuegos para reparar (Los Santos Zombi V2.60). Va encima de shared/damage_core.h.
 *
 * Dos maneras de empezar un trabajo, a pie y junto a un vehículo quieto y vacío:
 *   - Con un repuesto en las manos (puerta, capó, baúl, llanta o rin) junto a esa pieza dañada: mantener X.
 *     mech_spare_tick() lo llama el sistema de piezas cargadas; el repuesto se gasta al terminar.
 *   - Sin nada en las manos, frente al auto: cruceta izquierda abre el taller con lo que se le puede hacer:
 *     parchar motor o tanque, cambiar vidrios, poner o sacar batería, radiador, transmisión o tanque,
 *     y el trasplante de motor (solo en un refugio, con otro auto como donante).
 * Cada trabajo es una lista de pasos (minijuegos):
 *   aflojar / apretar   girar el stick derecho (contra el reloj afloja, con el reloj aprieta), tornillo por tornillo;
 *   tuercas de rueda    elegir la tuerca con el stick izquierdo; apretarlas en estrella (saltando una) o queda floja;
 *   alinear             llevar la pieza con el stick izquierdo a su sitio, que se mueve con el peso, y sostenerla;
 *   cerrar de golpe     A cuando la barra pasa por el centro (capó y baúl); si no, queda mal cerrado;
 *   ritmo               A cada vez que la marca pasa por la zona verde (parche del motor, levantar el motor);
 *   aguja               mantener RT y soltar en la zona verde (tanque, refrigerante, manguera); pasarse es fallar;
 *   vidrios             toques rápidos de X para quitar los vidrios rotos;
 *   cable               poner el cable rojo en el borne + (cruceta izquierda o derecha); si no, chispazo;
 *   vaciar              mantener RT hasta vaciar el tanque (antes de sacarlo);
 *   arrancar            Trevor no desatornilla: mantiene X y lo arranca a la fuerza (y el tanque puede prenderse).
 * Franklin (mecánico) necesita una vuelta por tornillo; Michael, vuelta y media (y se queja); Trevor, tres cuartos,
 * pero a veces pasa de rosca uno y la pieza queda en amarillo.
 * El ruido atrae a los zombis (MECH_NOISE). Si llega uno o te golpean, se suelta la llave; B también la suelta.
 * Lo apretado se queda apretado: al volver al mismo trabajo se sigue donde iba.
 *
 * Antes de incluirlo: shared/damage_core.h y, opcionales,
 *   MECH_NOISE(time)          el trabajo hace ruido (cada fotograma)
 *   MECH_ZOMBIE_NEAR(ped)     true si hay un zombi encima
 *   MECH_AT_REFUGE(ped)       true si está en un refugio (para el trasplante)
 *   MECH_TANK_EMPTY(car)      el tanque nuevo llega vacío (sistema de gasolina)
 */
#ifndef MECH_OPEN_TEXT
#define MECH_OPEN_TEXT "Cruceta izquierda: taller"     /* lo que sale frente al capó */
#endif
#ifndef SHARED_MECHANIC_CORE_H
#define SHARED_MECHANIC_CORE_H

#ifndef MECH_NOISE
#define MECH_NOISE(time) ((void)(time))
#endif
#ifndef MECH_ZOMBIE_NEAR
#define MECH_ZOMBIE_NEAR(ped) ((void)(ped), false)
#endif
#ifndef MECH_AT_REFUGE
#define MECH_AT_REFUGE(ped) ((void)(ped), false)
#endif
#ifndef MECH_TANK_EMPTY
#define MECH_TANK_EMPTY(car) ((void)(car))
#endif
/* Controles que se le apagan al juego mientras se trabaja (los números cambian con la versión). */
#ifndef MECH_BLOCKED
#define MECH_BLOCKED 0, 1, 2, 19, 21, 22, 23, 24, 25, 26, 27, 30, 31, 32, 33, 34, 35, 37, 44, 45, 80, 140, 141, 142, 143
#endif
/* Cobro: MECH_PRICE(trabajo) en dólares y MECH_PAY(ped, precio), falso si no alcanza. */
#ifndef MECH_PRICE
#define MECH_PRICE(job) 0u
#endif
#ifndef MECH_PAY
#define MECH_PAY(ped, price) ((void)(ped), (void)(price), true)
#endif
#ifndef MECH_MENU_ROWS
#define MECH_MENU_ROWS 14
#endif
/* Arrancar una pieza (Trevor): con qué se sostiene. */
#ifndef MECH_RIP_HELD
#define MECH_RIP_HELD(pad) ((pad)->buttons & MECH_X)
#define MECH_RIP_TEXT "Mantén X: arráncalo."
#endif
#ifndef MECH_NEW_TANK_TEXT
#define MECH_NEW_TANK_TEXT " % (llega vacío)."
#endif
#define MECH_FN static __attribute__((unused))

/* Natives propios del mecánico (dirección y firma FNV-1a de sus primeros 32 bytes, TU0). */
#define MECH_NATIVES(X) \
    X(MN_DICT_REQUEST, 0x82db6118, 0x0eb91ee4) \
    X(MN_DICT_READY, 0x82db6128, 0xfa8ffa22) \
    X(MN_DICT_RELEASE, 0x82db6168, 0x3309cc46) \
    X(MN_PLAY_ANIM, 0x82de62b0, 0x98070f66) \
    X(MN_STOP_ANIM, 0x82e01698, 0xfc904d8a) \
    X(MN_HEALTH, 0x82d77520, 0x77717403) \
    X(MN_ON_FOOT, 0x82dd1b08, 0x5e1604a7) \
    X(MN_SPEED, 0x82d777f8, 0x1a9537c6) \
    X(MN_CLOSEST_VEHICLE, 0x82e0edd0, 0x56e5fcb5) \
    X(MN_NEARBY_VEHICLES, 0x82dd6228, 0x915915c0) \
    X(MN_FIX_WINDOW, 0x82df4c00, 0xb6c63e4b) \
    X(MN_FIRE, 0x82d799a0, 0xd27e7209) \
    X(MN_DOOR_OPEN, 0x82df4b78, 0x1f83c511) \
    X(MN_DOOR_SHUT, 0x82df5998, 0x4bef672f) \
    X(MN_COORDS, 0x82d773a0, 0x106364b7)

#define MECH_ADDRESS(name, address, hash) static const uint32_t name = address;
MECH_NATIVES(MECH_ADDRESS)
#undef MECH_ADDRESS

MECH_FN bool mech_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
#define MECH_CHECK(name, address, hash) if (!exact_code(name, hash)) return false;
    MECH_NATIVES(MECH_CHECK)
#undef MECH_CHECK
    return true;
}

/* Mando: lo que el que incluye lee de XInput. */
typedef struct {
    uint16_t buttons;
    uint8_t lt, rt;
    int16_t lx, ly, rx, ry;
} MechPad;
enum {
    MECH_DPAD_UP = 0x0001, MECH_DPAD_DOWN = 0x0002, MECH_DPAD_LEFT = 0x0004, MECH_DPAD_RIGHT = 0x0008,
    MECH_A = 0x1000, MECH_B = 0x2000, MECH_X = 0x4000,
};

enum { MW_MICHAEL, MW_FRANKLIN, MW_TREVOR };

enum MechJob {
    MJ_NONE, MJ_WHEEL, MJ_DOOR, MJ_HOOD, MJ_TRUNK, MJ_WINDOWS, MJ_ENGINE_PATCH, MJ_TANK_PATCH,
    MJ_PUT_BATTERY, MJ_PUT_RADIATOR, MJ_PUT_GEARBOX, MJ_PUT_TANK,
    MJ_TAKE_BATTERY, MJ_TAKE_RADIATOR, MJ_TAKE_GEARBOX, MJ_TAKE_TANK, MJ_TRANSPLANT, MJ_COUNT
};
enum MechStep {
    MS_END, MS_LOOSEN, MS_TIGHTEN, MS_STAR_LOOSEN, MS_STAR_TIGHTEN, MS_SWAP, MS_ALIGN, MS_CLOSE, MS_RHYTHM,
    MS_LIFT, MS_NEEDLE, MS_TAPS, MS_WIRE, MS_DRAIN, MS_RIP
};
typedef struct { uint8_t step, count; } MechStage;
enum { MECH_STAGES = 5 };
static const MechStage mech_plans[MJ_COUNT][MECH_STAGES] = {
    [MJ_WHEEL] = {{MS_STAR_LOOSEN, 5}, {MS_SWAP, 1}, {MS_STAR_TIGHTEN, 5}},
    [MJ_DOOR] = {{MS_ALIGN, 1}, {MS_TIGHTEN, 2}},
    [MJ_HOOD] = {{MS_ALIGN, 1}, {MS_TIGHTEN, 2}, {MS_CLOSE, 1}},
    [MJ_TRUNK] = {{MS_ALIGN, 1}, {MS_TIGHTEN, 2}, {MS_CLOSE, 1}},
    [MJ_WINDOWS] = {{MS_TAPS, 1}, {MS_ALIGN, 1}},
    [MJ_ENGINE_PATCH] = {{MS_RHYTHM, 6}},
    [MJ_TANK_PATCH] = {{MS_NEEDLE, 1}},
    [MJ_PUT_BATTERY] = {{MS_LOOSEN, 2}, {MS_TIGHTEN, 2}, {MS_WIRE, 1}},
    [MJ_PUT_RADIATOR] = {{MS_LOOSEN, 3}, {MS_TIGHTEN, 3}, {MS_NEEDLE, 1}},
    [MJ_PUT_GEARBOX] = {{MS_LOOSEN, 4}, {MS_TIGHTEN, 4}},
    [MJ_PUT_TANK] = {{MS_ALIGN, 1}, {MS_TIGHTEN, 2}, {MS_NEEDLE, 1}},
    [MJ_TAKE_BATTERY] = {{MS_LOOSEN, 2}},
    [MJ_TAKE_RADIATOR] = {{MS_LOOSEN, 3}},
    [MJ_TAKE_GEARBOX] = {{MS_LOOSEN, 4}},
    [MJ_TAKE_TANK] = {{MS_DRAIN, 1}, {MS_LOOSEN, 2}},
    [MJ_TRANSPLANT] = {{MS_LOOSEN, 4}, {MS_LIFT, 3}, {MS_TIGHTEN, 4}},
};
static const MechStage mech_rip_plan[MECH_STAGES] = {{MS_RIP, 1}};
static const char *const mech_job_names[MJ_COUNT] = {
    "", "Cambiar la rueda", "Poner la puerta", "Poner el capó", "Poner el baúl", "Cambiar los vidrios",
    "Parchar el motor", "Parchar el tanque", "Poner la batería", "Poner el radiador", "Poner la transmisión",
    "Poner el tanque", "Sacar la batería", "Sacar el radiador", "Sacar la transmisión", "Sacar el tanque",
    "Trasplante de motor",
};

/* Repuestos internos que se llevan encima (no se cargan en las manos). */
enum { MK_BATTERY, MK_RADIATOR, MK_GEARBOX, MK_TANK, MK_KINDS, MECH_SPARES = 3 };
static const uint8_t mech_kind_part[MK_KINDS] = {DP_BATTERY, DP_RADIATOR, DP_TRANSMISSION, DP_TANK};
static const char *const mech_kind_names[MK_KINDS] = {"batería", "radiador", "transmisión", "tanque"};

enum { MECH_MENU_MAX = MECH_MENU_ROWS, MECH_ALIGN_ZONE = 110, MECH_ALIGN_HOLD = 1200, MECH_NEEDLE_LO = 690, MECH_NEEDLE_HI = 840 };
/* Ángulos (grados, contra el reloj desde la derecha) de las 5 tuercas: arriba y luego con el reloj. */
static const int16_t mech_nut_angle[5] = {90, 18, 306, 234, 162};
static const int16_t mech_nut_dx[5] = {0, 66, 41, -41, -66}, mech_nut_dy[5] = {-120, -37, 97, 97, -37};

typedef struct {
    uint32_t car;
    uint8_t job, stage, done_mask;
    int8_t part;
    int16_t turn[5];
    bool loose, cross;
    int16_t penalty;
    int8_t order_prev;
} MechSaved;

static struct {
    bool configured;
    /* trabajo en marcha */
    bool active, spare_job, spare_done, hood_opened;
    uint32_t ped, car, donor;
    uint8_t job, who, stage;
    int8_t part, kind, spare_slot;
    const MechStage *plan;
    uint32_t stage_at, last_time, start_health, next_zombie_check, next_quip, quip_until;
    const char *quip;
    /* estado del paso */
    int16_t turn[5];
    uint8_t bolt, done_mask;
    int8_t order_prev;
    bool loose, cross, fail, angle_ok, needle_holding;
    int16_t last_angle, penalty;
    int32_t cx, cy, tx, ty, wx, wy, hold, needle, taps, drain, rip;
    uint32_t next_wobble;
    uint8_t hits, misses, wire_plus_left;
    int16_t zone_lo;
    uint16_t prev_buttons;
    /* animación */
    const char *anim_dict, *anim_clip;
    bool anim_requested, anim_playing;
    MechSaved saved;
    /* taller */
    bool menu;
    uint32_t menu_car, near_car, next_near_check;
    uint8_t menu_sel, menu_count, menu_job[MECH_MENU_MAX];
    int8_t menu_arg[MECH_MENU_MAX];
    /* repuestos de mano */
    uint32_t spare_hold_since, next_prompt;
    int8_t spare_part;
    /* inventario */
    uint16_t spare[MK_KINDS][MECH_SPARES];
    uint8_t spares[MK_KINDS];
} mech;

MECH_FN void mech_reset(void)
{
    for (unsigned i = 0; i < sizeof mech; ++i) ((unsigned char *)&mech)[i] = 0;
    mech.configured = true;
    mech.spare_part = -1;
}

/* ---------------------------------------------------------------- utilidades */

MECH_FN int32_t mech_abs(int32_t v) { return v < 0 ? -v : v; }

/* Ángulo del stick en grados (0-359, contra el reloj desde la derecha), sin coma flotante (error < 5°). */
MECH_FN int mech_angle(int x, int y)
{
    int32_t ax = mech_abs(x), ay = mech_abs(y);
    int a = ax >= ay ? (ax ? (int)(45 * ay / ax) : 0) : 90 - (int)(45 * ax / ay);
    if (x < 0 && y >= 0) a = 180 - a;
    else if (x < 0 && y < 0) a = 180 + a;
    else if (x >= 0 && y < 0) a = (360 - a) % 360;
    return a;
}

MECH_FN unsigned mech_who(uint32_t ped)
{
    switch (CALL(DN_MODEL, ped)) {
    case 0x9B22DBAF: return MW_FRANKLIN;
    case 0x9B810FA2: return MW_TREVOR;
    default: return MW_MICHAEL;
    }
}

/* Grados de giro por tornillo según quién trabaja. */
MECH_FN int32_t mech_bolt_degrees(void)
{
    return mech.who == MW_FRANKLIN ? 360 : mech.who == MW_TREVOR ? 270 : 540;
}

MECH_FN void mech_box(unsigned x, unsigned y, unsigned w, unsigned h, unsigned r, unsigned g, unsigned b, unsigned a)
{
    CALL(DN_RECT, damage_milli(x), damage_milli(y), damage_milli(w), damage_milli(h), r, g, b, a, 0);
}

MECH_FN void mech_text(unsigned x, unsigned y, unsigned scale, const char *text, unsigned r, unsigned g, unsigned b)
{
    CALL(DN_TEXT_FONT, 0);
    CALL(DN_TEXT_SCALE, damage_milli(scale), damage_milli(scale));
    CALL(DN_TEXT_COLOUR, r, g, b, 255);
    CALL(DN_TEXT_BEGIN, DAMAGE_PTR("STRING"));
    CALL(DN_TEXT_ADD, DAMAGE_PTR(text));
    CALL(DN_TEXT_END, damage_milli(x), damage_milli(y), 0);
}

MECH_FN void mech_bar(unsigned x, unsigned y, unsigned w, int32_t value, int32_t full, unsigned r, unsigned g, unsigned b)
{
    if (value < 0) value = 0;
    if (value > full) value = full;
    mech_box(x, y, w, 18, 30, 30, 30, 220);
    unsigned filled = (unsigned)(value * (int32_t)w / (full ? full : 1));
    if (filled) mech_box(x - w / 2 + filled / 2, y, filled, 18, r, g, b, 235);
}

MECH_FN void mech_say(const char *line, unsigned ms)
{
    mech.quip = line;
    mech.quip_until = damage.now + ms;
}

/* ---------------------------------------------------------------- inventario */

MECH_FN int mech_best_spare(unsigned kind)
{
    int best = -1;
    for (unsigned i = 0; i < mech.spares[kind]; ++i)
        if (best < 0 || mech.spare[kind][i] > mech.spare[kind][best]) best = (int)i;
    return best;
}

MECH_FN void mech_take_spare(unsigned kind, int slot)
{
    if (slot < 0 || (unsigned)slot >= mech.spares[kind]) return;
    mech.spare[kind][slot] = mech.spare[kind][--mech.spares[kind]];
}

MECH_FN bool mech_add_spare(unsigned kind, unsigned health)
{
    if (mech.spares[kind] >= MECH_SPARES) return false;
    mech.spare[kind][mech.spares[kind]++] = (uint16_t)(health > DAMAGE_FULL ? DAMAGE_FULL : health);
    return true;
}

/* ---------------------------------------------------------------- animación (agachado trabajando) */

MECH_FN void mech_anim_start(void)
{
    const bool low = mech.job == MJ_WHEEL || mech.job == MJ_TAKE_TANK || mech.job == MJ_PUT_TANK ||
                     mech.job == MJ_TANK_PATCH;
    mech.anim_dict = low ? "amb@medic@standing@kneel@idle_a" : "mini@repair";
    mech.anim_clip = low ? "idle_a" : "fixing_a_ped";
    mech.anim_requested = mech.anim_playing = false;
}

MECH_FN void mech_anim_tick(void)
{
    if (mech.anim_playing || !mech.anim_dict) return;
    if (!mech.anim_requested) {
        CALL(MN_DICT_REQUEST, DAMAGE_PTR(mech.anim_dict));
        mech.anim_requested = true;
    }
    if (!CALL(MN_DICT_READY, DAMAGE_PTR(mech.anim_dict))) return;
    // En bucle (1); si no carga, se trabaja sin animación.
    CALL(MN_PLAY_ANIM, mech.ped, DAMAGE_PTR(mech.anim_dict), DAMAGE_PTR(mech.anim_clip), damage_int_f(4),
         damage_int_f(-4), UINT32_MAX, 1, 0, 0, 0, 0);
    mech.anim_playing = true;
}

MECH_FN void mech_anim_stop(void)
{
    if (mech.anim_playing && mech.ped && CALL(DN_EXISTS, mech.ped))
        CALL(MN_STOP_ANIM, mech.ped, DAMAGE_PTR(mech.anim_dict), DAMAGE_PTR(mech.anim_clip), damage_int_f(3));
    if (mech.anim_requested) CALL(MN_DICT_RELEASE, DAMAGE_PTR(mech.anim_dict));
    mech.anim_playing = mech.anim_requested = false;
    mech.anim_dict = mech.anim_clip = 0;
}

/* ---------------------------------------------------------------- pasos */

MECH_FN void mech_stage_begin(uint32_t time)
{
    const MechStage *st = &mech.plan[mech.stage];
    mech.stage_at = time;
    mech.angle_ok = mech.needle_holding = false;
    mech.hold = mech.needle = mech.taps = mech.rip = 0;
    mech.drain = 1000;
    mech.hits = mech.misses = 0;
    mech.bolt = 0;
    if (st->step == MS_LOOSEN || st->step == MS_TIGHTEN || st->step == MS_STAR_LOOSEN || st->step == MS_STAR_TIGHTEN) {
        // Si se retoma, cada tornillo sigue como estaba; si no, empieza de cero.
        if (!(mech.done_mask & 0x80)) {
            for (unsigned i = 0; i < 5; ++i) mech.turn[i] = 0;
            mech.done_mask = 0;
            mech.order_prev = -1;
        }
        mech.done_mask &= 0x7f;
        while (mech.bolt < st->count && (mech.done_mask & (1u << mech.bolt))) ++mech.bolt;
    }
    if (st->step == MS_ALIGN) {
        mech.tx = (int32_t)damage_random(1201) - 600;
        mech.ty = (int32_t)damage_random(1201) - 600;
        mech.cx = mech.tx > 0 ? -850 : 850;
        mech.cy = mech.ty > 0 ? -850 : 850;
        mech.wx = mech.wy = 0;
        mech.next_wobble = time;
    }
    if (st->step == MS_RHYTHM || st->step == MS_LIFT) mech.zone_lo = (int16_t)(100 + damage_random(700));
    if (st->step == MS_WIRE) mech.wire_plus_left = (uint8_t)damage_random(2);
}

MECH_FN bool mech_rising(const MechPad *pad, uint16_t button)
{
    return (pad->buttons & button) && !(mech.prev_buttons & button);
}

/* Giro del stick derecho desde el último fotograma, en grados (positivo: contra el reloj). */
MECH_FN int mech_turn_delta(const MechPad *pad)
{
    int32_t mag = mech_abs(pad->rx) > mech_abs(pad->ry) ? mech_abs(pad->rx) : mech_abs(pad->ry);
    if (mag < 18000) { mech.angle_ok = false; return 0; }
    int a = mech_angle(pad->rx, pad->ry);
    if (!mech.angle_ok) { mech.angle_ok = true; mech.last_angle = (int16_t)a; return 0; }
    int d = a - mech.last_angle;
    while (d > 180) d -= 360;
    while (d < -180) d += 360;
    mech.last_angle = (int16_t)a;
    return d > 70 || d < -70 ? 0 : d;  // saltos raros del stick no cuentan
}

/* Termina el paso actual; true si el trabajo terminó. */
MECH_FN bool mech_next_stage(uint32_t time)
{
    ++mech.stage;
    mech.done_mask = 0;
    if (mech.stage >= MECH_STAGES || mech.plan[mech.stage].step == MS_END) return true;
    mech_stage_begin(time);
    return false;
}

/* Un fotograma del paso actual. true: el paso terminó. */
MECH_FN bool mech_stage_tick(uint32_t time, const MechPad *pad, int32_t dt)
{
    const MechStage *st = &mech.plan[mech.stage];
    switch (st->step) {
    case MS_LOOSEN: case MS_TIGHTEN: case MS_STAR_LOOSEN: case MS_STAR_TIGHTEN: {
        const bool star = st->step == MS_STAR_LOOSEN || st->step == MS_STAR_TIGHTEN;
        const bool tighten = st->step == MS_TIGHTEN || st->step == MS_STAR_TIGHTEN;
        if (star) {
            int32_t mag = mech_abs(pad->lx) > mech_abs(pad->ly) ? mech_abs(pad->lx) : mech_abs(pad->ly);
            if (mag >= 16000) {
                int a = mech_angle(pad->lx, pad->ly), best = 0, best_d = 999;
                for (int n = 0; n < 5; ++n) {
                    int d = a - mech_nut_angle[n];
                    while (d > 180) d -= 360;
                    while (d < -180) d += 360;
                    if (d < 0) d = -d;
                    if (d < best_d) { best_d = d; best = n; }
                }
                if (best != mech.bolt) mech.angle_ok = false;
                mech.bolt = (uint8_t)best;
            }
        }
        int d = mech_turn_delta(pad);
        const unsigned bolt = mech.bolt;
        if (bolt >= st->count || (mech.done_mask & (1u << bolt))) return false;
        int32_t turn = mech.turn[bolt] + (tighten ? -d : d);  // al revés, se deshace
        const int32_t need = mech_bolt_degrees();
        if (turn < 0) turn = 0;
        if (turn >= need) {
            turn = need;
            mech.done_mask |= (uint8_t)(1u << bolt);
            if (tighten) {
                if (star && mech.order_prev >= 0 && bolt != (unsigned)(mech.order_prev + 2) % 5u) {
                    if (!mech.loose) DAMAGE_LOG("mecanico: tuerca %u fuera de la estrella", bolt);
                    mech.loose = true;
                }
                mech.order_prev = (int8_t)bolt;
                if (mech.who == MW_TREVOR && !mech.cross && damage_random(6) == 0) {
                    mech.cross = true;
                    mech_say("Trevor: ¡Mierda! Se pasó de rosca.", 3000);
                }
            }
            if (!star) ++mech.bolt;
        }
        mech.turn[bolt] = (int16_t)turn;
        return (mech.done_mask & ((1u << st->count) - 1u)) == ((1u << st->count) - 1u);
    }
    case MS_SWAP:
        return mech_rising(pad, MECH_X);
    case MS_ALIGN: {
        // Peso de la pieza: un empuje que cambia cada 0,6 s.
        if (damage_due(mech.next_wobble)) {
            mech.wx = (int32_t)damage_random(701) - 350;
            mech.wy = (int32_t)damage_random(701) - 350;
            mech.next_wobble = time + 600;
        }
        mech.cx += pad->lx * dt / 36000 + mech.wx * dt / 1000;
        mech.cy += pad->ly * dt / 36000 + mech.wy * dt / 1000;
        if (mech.cx < -1000) mech.cx = -1000;
        if (mech.cx > 1000) mech.cx = 1000;
        if (mech.cy < -1000) mech.cy = -1000;
        if (mech.cy > 1000) mech.cy = 1000;
        if (mech_abs(mech.cx - mech.tx) < MECH_ALIGN_ZONE && mech_abs(mech.cy - mech.ty) < MECH_ALIGN_ZONE)
            mech.hold += dt;
        else
            mech.hold = 0;
        return mech.hold >= MECH_ALIGN_HOLD;
    }
    case MS_CLOSE: case MS_RHYTHM: case MS_LIFT: {
        if (!mech_rising(pad, MECH_A)) return false;
        uint32_t t = (time - mech.stage_at) * (st->step == MS_CLOSE ? 13u : 11u) / 10u;  // milésimas de barra
        uint32_t phase = t % 2000u;
        int32_t pos = (int32_t)(phase < 1000u ? phase : 2000u - phase);
        const int32_t lo = st->step == MS_CLOSE ? 440 : mech.zone_lo, hi = lo + (st->step == MS_CLOSE ? 120 : 150);
        const bool hit = pos >= lo && pos <= hi;
        if (st->step == MS_CLOSE) {
            mech.fail = !hit;
            if (!hit) mech_say("Quedó mal cerrado.", 2500);
            return true;
        }
        if (hit) {
            ++mech.hits;
            mech.zone_lo = (int16_t)(100 + damage_random(700));
        } else {
            ++mech.misses;
            if (st->step == MS_LIFT) mech.penalty = (int16_t)(mech.penalty + 40);  // el motor se resbala
        }
        if (st->step == MS_RHYTHM) return mech.hits >= st->count || mech.hits + mech.misses >= st->count + 3;
        return mech.hits >= st->count;
    }
    case MS_NEEDLE:
        if (pad->rt > 60) {
            mech.needle_holding = true;
            mech.needle += dt * 9 / 20;
            if (mech.needle >= 1000) {  // pasado
                mech.fail = true;
                mech_say("¡Te pasaste!", 2500);
                return true;
            }
            return false;
        }
        if (!mech.needle_holding) return false;
        mech.needle_holding = false;
        if (mech.needle >= MECH_NEEDLE_LO && mech.needle <= MECH_NEEDLE_HI) return true;
        if (mech.needle > MECH_NEEDLE_HI) {
            mech.fail = true;
            mech_say("¡Te pasaste!", 2500);
            return true;
        }
        mech.needle = 0;  // muy poco: otra vez
        mech_say("Muy poco. Otra vez.", 1500);
        return false;
    case MS_TAPS:
        if (mech_rising(pad, MECH_X)) mech.taps += 75;
        mech.taps -= dt * 3 / 25;
        if (mech.taps < 0) mech.taps = 0;
        return mech.taps >= 1000;
    case MS_WIRE: {
        bool left = mech_rising(pad, MECH_DPAD_LEFT), right = mech_rising(pad, MECH_DPAD_RIGHT);
        if (!left && !right) return false;
        if (left == (mech.wire_plus_left != 0)) return true;
        mech.penalty = (int16_t)(mech.penalty + 150);
        mech_say("¡Chispazo! Ese era el negativo.", 2500);
        DAMAGE_LOG("mecanico: chispazo en la bateria");
        mech.wire_plus_left = (uint8_t)damage_random(2);
        return false;
    }
    case MS_DRAIN:
        if (pad->rt > 60) mech.drain -= dt / 4;
        return mech.drain <= 0;
    case MS_RIP:
        if (MECH_RIP_HELD(pad)) mech.rip += dt;
        return mech.rip >= 1500;
    default:
        return true;
    }
}

/* ---------------------------------------------------------------- dibujo del minijuego */

MECH_FN const char *mech_instruction(const MechStage *st)
{
    switch (st->step) {
    case MS_LOOSEN: return "Afloja: gira el stick derecho contra el reloj.";
    case MS_TIGHTEN: return "Aprieta: gira el stick derecho con el reloj.";
    case MS_STAR_LOOSEN: return "Elige tuerca con el stick izquierdo y aflójala (stick derecho, contra el reloj).";
    case MS_STAR_TIGHTEN: return "Aprieta en estrella (saltando una): stick izquierdo elige, derecho con el reloj.";
    case MS_SWAP: return "X: quita la rueda mala y pon la buena.";
    case MS_ALIGN: return "Alinea con el stick izquierdo y sostén la pieza en el cuadro.";
    case MS_CLOSE: return "A justo en el centro para cerrar de un golpe.";
    case MS_RHYTHM: return "A cada vez que la marca pase por lo verde.";
    case MS_LIFT: return "Levanta el motor: A cuando la marca pase por lo verde.";
    case MS_NEEDLE: return "Mantén RT y suelta en lo verde. No te pases.";
    case MS_TAPS: return "Toca X rápido: quita los vidrios rotos.";
    case MS_WIRE: return "Cable rojo al borne +: cruceta izquierda o derecha.";
    case MS_DRAIN: return "Mantén RT: vacía el tanque.";
    case MS_RIP: return MECH_RIP_TEXT;
    default: return "";
    }
}

MECH_FN void mech_draw(uint32_t time)
{
    const MechStage *st = &mech.plan[mech.stage];
    mech_box(500, 790, 470, 300, 0, 0, 0, 170);
    char title[64];
    unsigned n = 0;
    damage_append(title, &n, sizeof title, mech_job_names[mech.job]);
    damage_append(title, &n, sizeof title, "  (");
    damage_append_number(title, &n, sizeof title, mech.stage + 1u);
    damage_append(title, &n, sizeof title, "/");
    unsigned stages = 0;
    while (stages < MECH_STAGES && mech.plan[stages].step != MS_END) ++stages;
    damage_append_number(title, &n, sizeof title, stages);
    damage_append(title, &n, sizeof title, ")");
    mech_text(275, 645, 400, title, 255, 255, 255);
    mech_text(275, 680, 300, mech_instruction(st), 230, 230, 180);
    switch (st->step) {
    case MS_LOOSEN: case MS_TIGHTEN: {
        for (unsigned i = 0; i < st->count; ++i) {
            unsigned x = 500 - (st->count - 1u) * 35u + i * 70u;
            bool done = (mech.done_mask & (1u << i)) != 0, current = i == mech.bolt;
            mech_box(x, 790, 40, 70, done ? 70 : current ? 240 : 110, done ? 200 : current ? 200 : 110,
                     done ? 90 : current ? 60 : 110, 235);
        }
        if (mech.bolt < st->count) mech_bar(500, 880, 320, mech.turn[mech.bolt], mech_bolt_degrees(), 240, 200, 60);
        break;
    }
    case MS_STAR_LOOSEN: case MS_STAR_TIGHTEN:
        mech_box(500, 800, 50, 90, 60, 60, 60, 235);
        for (unsigned i = 0; i < 5; ++i) {
            unsigned x = (unsigned)(500 + mech_nut_dx[i]), y = (unsigned)(800 + mech_nut_dy[i]);
            bool done = (mech.done_mask & (1u << i)) != 0, current = i == mech.bolt;
            if (current) mech_box(x, y, 40, 70, 255, 255, 255, 235);
            mech_box(x, y, 30, 54, done ? 70 : current ? 240 : 110, done ? 200 : current ? 200 : 110,
                     done ? 90 : current ? 60 : 110, 245);
        }
        if (mech.bolt < 5) mech_bar(500, 915, 320, mech.turn[mech.bolt], mech_bolt_degrees(), 240, 200, 60);
        break;
    case MS_ALIGN: {
        mech_box(500, 800, 270, 480 * 1 / 2 + 10, 40, 40, 40, 220);
        const bool in = mech_abs(mech.cx - mech.tx) < MECH_ALIGN_ZONE && mech_abs(mech.cy - mech.ty) < MECH_ALIGN_ZONE;
        mech_box((unsigned)(500 + mech.tx * 125 / 1000), (unsigned)(800 - mech.ty * 115 / 1000), 28, 26,
                 in ? 70 : 230, in ? 200 : 230, in ? 90 : 230, 200);
        mech_box((unsigned)(500 + mech.cx * 125 / 1000), (unsigned)(800 - mech.cy * 115 / 1000), 12, 12, 240, 200, 60, 255);
        mech_bar(500, 935, 320, mech.hold, MECH_ALIGN_HOLD, 70, 200, 90);
        break;
    }
    case MS_CLOSE: case MS_RHYTHM: case MS_LIFT: {
        uint32_t t = (time - mech.stage_at) * (st->step == MS_CLOSE ? 13u : 11u) / 10u;
        uint32_t phase = t % 2000u;
        unsigned pos = phase < 1000u ? phase : 2000u - phase;
        const unsigned lo = st->step == MS_CLOSE ? 440u : (unsigned)mech.zone_lo, w = st->step == MS_CLOSE ? 120u : 150u;
        mech_box(500, 800, 400, 40, 40, 40, 40, 230);
        mech_box(300 + (lo + w / 2) * 400 / 1000, 800, w * 400 / 1000, 40, 70, 200, 90, 235);
        mech_box(300 + pos * 400 / 1000, 800, 6, 60, 255, 255, 255, 255);
        if (st->step != MS_CLOSE) {
            char text[32];
            unsigned m = 0;
            damage_append_number(text, &m, sizeof text, mech.hits);
            damage_append(text, &m, sizeof text, " / ");
            damage_append_number(text, &m, sizeof text, st->count);
            mech_text(470, 850, 350, text, 255, 255, 255);
        }
        break;
    }
    case MS_NEEDLE:
        mech_box(500, 800, 40, 240, 40, 40, 40, 230);
        mech_box(500, 920 - (MECH_NEEDLE_LO + MECH_NEEDLE_HI) / 2 * 240 / 1000, 40,
                 (MECH_NEEDLE_HI - MECH_NEEDLE_LO) * 240 / 1000, 70, 200, 90, 235);
        mech_box(500, (unsigned)(920 - (mech.needle > 1000 ? 1000 : mech.needle) * 240 / 1000), 70, 6, 255, 255, 255, 255);
        break;
    case MS_TAPS: mech_bar(500, 800, 400, mech.taps, 1000, 120, 180, 255); break;
    case MS_DRAIN: mech_bar(500, 800, 400, mech.drain, 1000, 240, 200, 60); break;
    case MS_RIP: mech_bar(500, 800, 400, mech.rip, 1500, 230, 60, 60); break;
    case MS_SWAP: mech_box(500, 800, 60, 100, 60, 60, 60, 235); break;
    case MS_WIRE:
        mech_box(420, 780, 60, 90, 90, 90, 90, 235);
        mech_box(580, 780, 60, 90, 90, 90, 90, 235);
        mech_text(410, 750, 500, mech.wire_plus_left ? "+" : "-", 255, 255, 255);
        mech_text(570, 750, 500, mech.wire_plus_left ? "-" : "+", 255, 255, 255);
        mech_box(500, 870, 30, 50, 220, 40, 40, 255);
        break;
    default: break;
    }
    mech_text(275, 945, 280, "B: soltar la llave", 180, 180, 180);
}

MECH_FN void mech_draw_quip(void)
{
    if (mech.quip && !damage_due(mech.quip_until)) mech_text(300, 580, 380, mech.quip, 255, 255, 255);
}

/* ---------------------------------------------------------------- empezar, terminar, soltar */

MECH_FN bool mech_hood_job(unsigned job)
{
    return job == MJ_ENGINE_PATCH || job == MJ_TRANSPLANT || (job >= MJ_PUT_BATTERY && job <= MJ_PUT_GEARBOX) ||
           (job >= MJ_TAKE_BATTERY && job <= MJ_TAKE_GEARBOX);
}

MECH_FN void mech_save_progress(void)
{
    mech.saved = (MechSaved){mech.car, mech.job, mech.stage, mech.done_mask, mech.part,
                             {mech.turn[0], mech.turn[1], mech.turn[2], mech.turn[3], mech.turn[4]},
                             mech.loose, mech.cross, mech.penalty, mech.order_prev};
}

MECH_FN void mech_finish_common(void)
{
    mech_anim_stop();
    if (mech.hood_opened && mech.car && CALL(DN_EXISTS, mech.car)) CALL(MN_DOOR_SHUT, mech.car, 4, 0);
    mech.hood_opened = false;
    mech.active = false;
}

/* Suelta la llave: lo hecho se guarda para seguir después. */
MECH_FN void mech_abort(const char *why)
{
    if (!mech.active) return;
    mech_save_progress();
    DAMAGE_LOG("mecanico: se suelta la llave (%s) en el paso %u", why, mech.stage);
    damage_help(why, true);
    mech_finish_common();
    mech.spare_job = false;
}

MECH_FN bool mech_begin(uint32_t time, uint32_t ped, uint32_t car, unsigned job, int part, int arg, bool spare_job)
{
    if (mech.active || !car || job == MJ_NONE || job >= MJ_COUNT) return false;
    mech.ped = ped;
    mech.car = car;
    mech.job = (uint8_t)job;
    mech.part = (int8_t)part;
    mech.kind = (int8_t)(job >= MJ_PUT_BATTERY && job <= MJ_PUT_TANK ? (int)(job - MJ_PUT_BATTERY) :
                         job >= MJ_TAKE_BATTERY && job <= MJ_TAKE_TANK ? (int)(job - MJ_TAKE_BATTERY) : -1);
    mech.spare_slot = (int8_t)arg;
    if (job != MJ_TRANSPLANT) mech.donor = 0;  // el donante lo eligió el taller
    mech.who = (uint8_t)mech_who(ped);
    mech.spare_job = spare_job;
    mech.plan = (mech.who == MW_TREVOR && job >= MJ_TAKE_BATTERY && job <= MJ_TAKE_TANK) ? mech_rip_plan : mech_plans[job];
    mech.stage = 0;
    mech.loose = mech.cross = mech.fail = false;
    mech.penalty = 0;
    mech.done_mask = 0;
    mech.order_prev = -1;
    // Mismo trabajo en el mismo auto: se sigue donde iba.
    if (mech.saved.car == car && mech.saved.job == job && mech.saved.part == part && mech.plan == mech_plans[job]) {
        mech.stage = mech.saved.stage;
        for (unsigned i = 0; i < 5; ++i) mech.turn[i] = mech.saved.turn[i];
        mech.done_mask = (uint8_t)(mech.saved.done_mask | 0x80);  // 0x80: conservar los tornillos
        mech.loose = mech.saved.loose;
        mech.cross = mech.saved.cross;
        mech.penalty = mech.saved.penalty;
        mech.order_prev = mech.saved.order_prev;
        DAMAGE_LOG("mecanico: se retoma %s en el paso %u", mech_job_names[job], mech.stage);
    }
    mech.saved.car = 0;
    DamageCar *fresh = damage_slot(car, true);
    if (fresh) damage_scan(fresh);  // a pie no se escanea: se lee el estado de ahora
    mech.active = true;
    mech.spare_done = false;
    mech.menu = false;
    mech.last_time = time;
    mech.start_health = CALL(MN_HEALTH, ped);
    mech.next_zombie_check = time + 400;
    mech.next_quip = time + 4000;
    mech.prev_buttons = 0xFFFF;  // lo que ya estaba pulsado no cuenta
    mech_stage_begin(time);
    mech_anim_start();
    mech.hood_opened = false;
    if (mech_hood_job(job) && damage_slot(car, true) && damage_slot(car, false)->health[DP_HOOD] != DAMAGE_MISSING &&
        !CALL(DN_DOOR_DAMAGED, car, 4)) {
        CALL(MN_DOOR_OPEN, car, 4, 0, 0);
        mech.hood_opened = true;
    }
    DAMAGE_LOG("mecanico: empieza %s (pieza %d, quien %u)", mech_job_names[job], part, mech.who);
    return true;
}

MECH_FN unsigned mech_quality(unsigned health)
{
    int32_t h = (int32_t)health - mech.penalty;
    if (mech.cross && h > 600) h = 600;  // pasado de rosca: amarillo
    if (h < 50) h = 50;
    return (unsigned)h;
}

MECH_FN void mech_complete(void)
{
    DamageCar *s = damage_slot(mech.car, true);
    const unsigned job = mech.job;
    char text[96];
    unsigned n = 0;
    if (!s) { mech_finish_common(); return; }
    switch (job) {
    case MJ_WHEEL: case MJ_DOOR: case MJ_HOOD: case MJ_TRUNK: {
        unsigned health = mech.loose ? 600 : DAMAGE_FULL;
        if ((job == MJ_HOOD || job == MJ_TRUNK) && mech.fail) health = 500;
        damage_repair(s, mech.part, mech_quality(health));
        damage_append(text, &n, sizeof text, damage_names[mech.part]);
        damage_append(text, &n, sizeof text, s->health[mech.part] >= DAMAGE_GREEN ? ": lista." : ": puesta, pero floja.");
        mech.spare_done = mech.spare_job;
        break;
    }
    case MJ_WINDOWS:
        for (unsigned w = 0; w < 8; ++w) CALL(MN_FIX_WINDOW, mech.car, w);
        s->health[DP_WINDOWS] = DAMAGE_FULL;
        damage_append(text, &n, sizeof text, "Vidrios nuevos.");
        break;
    case MJ_ENGINE_PATCH: {
        int32_t engine = damage_scaled(CALL(DN_ENGINE_HEALTH, mech.car), 0), patched = engine + mech.hits * 70;
        if (patched > 750) patched = 750;
        if (patched < engine) patched = engine;
        CALL(DN_SET_ENGINE_HEALTH, mech.car, damage_int_f(patched));
        CALL(DN_UNDRIVEABLE, mech.car, 0);
        s->last_engine = patched;
        s->health[DP_ENGINE] = (uint16_t)patched;
        damage_append(text, &n, sizeof text, "Motor parchado: ");
        damage_append_number(text, &n, sizeof text, (unsigned)patched / 10u);
        damage_append(text, &n, sizeof text, " %.");
        break;
    }
    case MJ_TANK_PATCH:
        if (mech.fail) {
            damage_append(text, &n, sizeof text, "El parche no agarró: sigue goteando.");
        } else {
            int32_t tank = damage_scaled(CALL(DN_TANK_HEALTH, mech.car), 0);
            if (tank < 450) CALL(DN_SET_TANK_HEALTH, mech.car, damage_int_f(450));
            s->health[DP_TANK] = 450;
            damage_append(text, &n, sizeof text, "Tanque parchado (gotea poquito).");
        }
        break;
    case MJ_PUT_BATTERY: case MJ_PUT_RADIATOR: case MJ_PUT_GEARBOX: case MJ_PUT_TANK: {
        const unsigned kind = (unsigned)mech.kind, part = mech_kind_part[kind];
        int slot = mech.spare_slot;
        if (slot < 0 || (unsigned)slot >= mech.spares[kind]) slot = mech_best_spare(kind);
        if (slot < 0) { damage_append(text, &n, sizeof text, "No tienes el repuesto."); break; }
        unsigned health = mech_quality(mech.spare[kind][slot]);
        if (mech.fail && job == MJ_PUT_RADIATOR && health > 150) health -= 150;  // le falta refrigerante
        if (mech.fail && job == MJ_PUT_TANK && health > 550) health = 550;       // la manguera gotea
        mech_take_spare(kind, slot);
        if (job == MJ_PUT_TANK) {
            CALL(DN_SET_TANK_HEALTH, mech.car, damage_int_f((int)health));
            MECH_TANK_EMPTY(mech.car);
        }
        s->health[part] = (uint16_t)health;
        if (job == MJ_PUT_BATTERY) damage.crank_car = 0;  // arranca de nuevo con la batería nueva
        damage_append(text, &n, sizeof text, damage_names[part]);
        damage_append(text, &n, sizeof text, " puesto: ");
        damage_append_number(text, &n, sizeof text, health / 10u);
        damage_append(text, &n, sizeof text, job == MJ_PUT_TANK ? MECH_NEW_TANK_TEXT : " %.");
        break;
    }
    case MJ_TAKE_BATTERY: case MJ_TAKE_RADIATOR: case MJ_TAKE_GEARBOX: case MJ_TAKE_TANK: {
        const unsigned kind = (unsigned)mech.kind, part = mech_kind_part[kind];
        unsigned health = s->health[part] == DAMAGE_MISSING ? 0 : s->health[part];
        if (job == MJ_TAKE_TANK) {
            int32_t tank = damage_scaled(CALL(DN_TANK_HEALTH, mech.car), 0);
            health = tank < 0 ? 0 : (unsigned)tank;
            CALL(DN_SET_TANK_HEALTH, mech.car, damage_int_f(1));
        }
        if (mech.who == MW_TREVOR && health > 100) health -= health / 5;  // arrancado: se maltrata
        mech_add_spare(kind, health);
        s->health[part] = 0;
        damage_append(text, &n, sizeof text, "Sacaste: ");
        damage_append(text, &n, sizeof text, mech_kind_names[kind]);
        damage_append(text, &n, sizeof text, " ");
        damage_append_number(text, &n, sizeof text, health / 10u);
        damage_append(text, &n, sizeof text, " %.");
        if (job == MJ_TAKE_TANK && mech.who == MW_TREVOR && damage_random(100) < 35) {
            CALL(MN_FIRE, mech.car);
            n = 0;
            damage_append(text, &n, sizeof text, "¡Chispa! ¡El auto se prende! ¡Corre!");
            DAMAGE_LOG("mecanico: Trevor arranco el tanque y el auto se prendio");
        }
        break;
    }
    case MJ_TRANSPLANT: {
        uint32_t donor = mech.donor;
        int32_t engine = donor && CALL(DN_EXISTS, donor) ? damage_scaled(CALL(DN_ENGINE_HEALTH, donor), 0) : 0;
        if (engine < 0) engine = 0;
        unsigned health = mech_quality((unsigned)engine);
        CALL(DN_SET_ENGINE_HEALTH, mech.car, damage_int_f((int)health));
        CALL(DN_UNDRIVEABLE, mech.car, 0);
        s->last_engine = (int32_t)health;
        s->health[DP_ENGINE] = (uint16_t)health;
        if (donor && CALL(DN_EXISTS, donor)) {
            CALL(DN_SET_ENGINE_HEALTH, donor, 0);
            CALL(DN_UNDRIVEABLE, donor, 1);
            DamageCar *d = damage_slot(donor, true);
            if (d) { d->last_engine = 0; d->health[DP_ENGINE] = 0; }
        }
        damage_append(text, &n, sizeof text, "Motor trasplantado: ");
        damage_append_number(text, &n, sizeof text, health / 10u);
        damage_append(text, &n, sizeof text, " %.");
        break;
    }
    default: break;
    }
    DAMAGE_LOG("mecanico: terminado %s", mech_job_names[job]);
    mech.saved.car = 0;
    mech_finish_common();
    if (n) damage_help(text, true);
}

/* ---------------------------------------------------------------- cada fotograma del trabajo */

MECH_FN void mech_controls(void)
{
    static const uint8_t blocked[] = {MECH_BLOCKED};
    for (unsigned i = 0; i < sizeof blocked; ++i) CALL(DN_DISABLE_CONTROL, 0, blocked[i], 1);
}

MECH_FN void mech_job_tick(uint32_t time, const MechPad *pad)
{
    int32_t dt = (int32_t)(time - mech.last_time);
    if (dt < 0) dt = 0;
    if (dt > 100) dt = 100;
    mech.last_time = time;
    uint32_t ped = mech.ped;
    if (!ped || !CALL(DN_EXISTS, ped) || !CALL(DN_EXISTS, mech.car) || !CALL(MN_ON_FOOT, ped)) {
        mech_abort("Se dejó el trabajo.");
        return;
    }
    if (CALL(MN_HEALTH, ped) + 5u < mech.start_health) {
        mech_abort("¡Te atacan! Sueltas la llave.");
        return;
    }
    if (damage_due(mech.next_zombie_check)) {
        mech.next_zombie_check = time + 400;
        if (MECH_ZOMBIE_NEAR(ped)) {
            mech_abort("¡Zombis! Sueltas la llave.");
            return;
        }
    }
    if (mech_rising(pad, MECH_B)) {
        mech_abort("Soltaste la llave. Lo apretado se queda apretado.");
        mech.prev_buttons = pad->buttons;
        return;
    }
    mech_controls();
    MECH_NOISE(time);
    mech_anim_tick();
    if (mech_stage_tick(time, pad, dt) && mech_next_stage(time)) {
        mech.prev_buttons = pad->buttons;
        mech_complete();
        return;
    }
    mech.prev_buttons = pad->buttons;
    if (damage_due(mech.next_quip)) {
        static const char *const michael[] = {
            "Michael: Esto me pasa por no tener seguro.", "Michael: Un millón en terapia para terminar así.",
            "Michael: Amanda nunca me va a creer esto.",
        };
        static const char *const franklin[] = {"Franklin: Esto es lo mío, socio.", "Franklin: Ni Lamar lo haría tan rápido."};
        static const char *const trevor[] = {"Trevor: ¡Aprieta, maldita!", "Trevor: Las tuercas son para los débiles."};
        if (mech.who == MW_MICHAEL) mech_say(michael[damage_random(3)], 3200);
        else if (mech.who == MW_FRANKLIN) mech_say(franklin[damage_random(2)], 3200);
        else mech_say(trevor[damage_random(2)], 3200);
        mech.next_quip = time + (mech.who == MW_MICHAEL ? 9000u : 15000u);
    }
    mech_draw(time);
    mech_draw_quip();
}

/* ---------------------------------------------------------------- repuesto en las manos */

/*
 * A pie, con una pieza en las manos. kind: 1 puerta, 2 capó, 3 baúl, 4 rueda (0: nada que sirva).
 * car: el vehículo más cercano (quieto y vacío). Devuelve 0 si no hay a qué ponerle la pieza (que el sistema de
 * refugios siga con lo suyo), 1 si X es del mecánico (aviso, mantener X o minijuego en marcha) y 2 cuando el trabajo
 * terminó y la pieza se gastó (el que llama la quita de las manos). *part: la pieza reparada (con 2).
 */
MECH_FN int mech_spare_tick(uint32_t time, uint32_t ped, uint32_t car, DamageVec at, unsigned kind, bool x_down, int *part)
{
    damage.now = time;
    if (!mech.configured) mech_reset();
    if (mech.spare_done) {
        mech.spare_done = false;
        *part = mech.spare_part;
        return 2;
    }
    if (mech.active) return mech.spare_job ? 1 : 0;
    if (!damage.enabled || !kind || !car || !CALL(DN_EXISTS, car)) { mech.spare_hold_since = 0; return 0; }
    DamageCar *s = damage_slot(car, true);
    if (!s) return 0;
    DamageVec local = DVEC(DN_WORLD_TO_LOCAL, car, at.x, at.y, at.z);
    int32_t lx = damage_scaled(local.x, 4), ly = damage_scaled(local.y, 4);
    int best = -1;
    int32_t best_d = 26 * 26;  // 1,6 m, en dieciseisavos
    for (int p = 0; p < DP_COUNT; ++p) {
        int probe = damage_probe_of[p];
        bool fits = (kind == 1 && p >= DP_DOOR_FL && p <= DP_DOOR_RR) || (kind == 2 && p == DP_HOOD) ||
                    (kind == 3 && p == DP_TRUNK) || (kind == 4 && p >= DP_WHEEL_LF && p <= DP_WHEEL_RR);
        if (!fits || probe < 0 || !(s->probe_ok & (1u << probe))) continue;
        if (s->health[p] == DAMAGE_MISSING || s->health[p] >= DAMAGE_FULL) continue;
        int32_t dx = damage_scaled(s->probe[probe].x, 4) - lx, dy = damage_scaled(s->probe[probe].y, 4) - ly;
        int32_t d = dx * dx + dy * dy;
        if (d < best_d) { best_d = d; best = p; }
    }
    if (best < 0) { mech.spare_hold_since = 0; return 0; }
    CALL(DN_DISABLE_CONTROL, 0, 22, 1);  // que X no salte
    if (best != mech.spare_part) mech.spare_hold_since = 0;
    mech.spare_part = (int8_t)best;
    if (!x_down) {
        mech.spare_hold_since = 0;
        if (damage_due(mech.next_prompt)) {
            char text[96];
            unsigned n = 0;
            damage_append(text, &n, sizeof text, "Mantén ~INPUT_JUMP~ para arreglar: ");
            damage_append(text, &n, sizeof text, damage_names[best]);
            damage_help(text, false);
            mech.next_prompt = time + 120;
        }
        return 1;
    }
    if (!mech.spare_hold_since) mech.spare_hold_since = time ? time : 1;
    if (time - mech.spare_hold_since < 400) return 1;
    mech.spare_hold_since = 0;
    const unsigned job = kind == 4 ? MJ_WHEEL : kind == 1 ? MJ_DOOR : kind == 2 ? MJ_HOOD : MJ_TRUNK;
    mech_begin(time, ped, car, job, best, -1, true);
    return 1;
}

/* ---------------------------------------------------------------- el taller (sin nada en las manos) */

/* Otro auto quieto y vacío a menos de 12 m con motor de al menos 40 %, para el trasplante. */
MECH_FN uint32_t mech_find_donor(uint32_t ped, uint32_t car)
{
    uint32_t list[1 + 12];
    list[0] = 12;
    unsigned count = CALL(MN_NEARBY_VEHICLES, ped, DAMAGE_PTR(list));
    uint32_t best = 0;
    int32_t best_engine = 399;
    for (unsigned i = 1; i <= count && i <= 12; ++i) {
        uint32_t other = list[i];
        if (!other || other == car || !CALL(DN_EXISTS, other) || CALL(DN_DRIVER, other, UINT32_MAX)) continue;
        if (!damage_supported(other)) continue;
        if (damage_scaled(CALL(MN_SPEED, other), 0) > 1) continue;
        int32_t engine = damage_scaled(CALL(DN_ENGINE_HEALTH, other), 0);
        if (engine > best_engine) { best_engine = engine; best = other; }
    }
    return best;
}

MECH_FN void mech_menu_add(unsigned job, int arg)
{
    if (mech.menu_count >= MECH_MENU_MAX) return;
    mech.menu_job[mech.menu_count] = (uint8_t)job;
    mech.menu_arg[mech.menu_count] = (int8_t)arg;
    ++mech.menu_count;
}

/* Lo que se le puede hacer a este auto ahora. */
MECH_FN void mech_menu_build(uint32_t ped, uint32_t car)
{
    mech.menu_count = 0;
    DamageCar *s = damage_slot(car, true);
    if (!s) return;
    damage_scan(s);
    const uint16_t *h = s->health;
    if (h[DP_ENGINE] > 0 && h[DP_ENGINE] < 750) mech_menu_add(MJ_ENGINE_PATCH, 0);
    if (h[DP_ENGINE] < DAMAGE_FULL && MECH_AT_REFUGE(ped)) {
        uint32_t donor = mech_find_donor(ped, car);
        if (donor) mech_menu_add(MJ_TRANSPLANT, 0);
        mech.donor = donor;
    }
    if (h[DP_TANK] < 450) mech_menu_add(MJ_TANK_PATCH, 0);
    for (unsigned k = 0; k < MK_KINDS; ++k) {
        int best = mech_best_spare(k);
        if (best >= 0 && mech.spare[k][best] > h[mech_kind_part[k]]) mech_menu_add(MJ_PUT_BATTERY + k, best);
    }
#ifdef MECH_PARTS_IN_MENU  /* sin repuestos de mano: ruedas, puertas, capó y baúl salen en la lista (arg: la pieza) */
    for (int p = DP_WHEEL_LF; p <= DP_TRUNK; ++p)
        if (h[p] != DAMAGE_MISSING && h[p] < 900)
            mech_menu_add(p <= DP_WHEEL_RR ? MJ_WHEEL : p <= DP_DOOR_RR ? MJ_DOOR : p == DP_HOOD ? MJ_HOOD : MJ_TRUNK, p);
#endif
    if (h[DP_WINDOWS] < DAMAGE_FULL) mech_menu_add(MJ_WINDOWS, 0);
    for (unsigned k = 0; k < MK_KINDS; ++k) {
        unsigned part = mech_kind_part[k];
        if (h[part] > 0 && h[part] != DAMAGE_MISSING && mech.spares[k] < MECH_SPARES) mech_menu_add(MJ_TAKE_BATTERY + k, 0);
    }
}

MECH_FN void mech_menu_draw(uint32_t car)
{
    DamageCar *s = damage_slot(car, false);
    unsigned rows = mech.menu_count ? mech.menu_count : 1u;
    unsigned top = 300, height = 110 + rows * 34;
    mech_box(250, top + height / 2, 400, height, 0, 0, 0, 180);
    mech_text(65, top + 10, 420, "Taller mecánico", 255, 255, 255);
    for (unsigned i = 0; i < mech.menu_count; ++i) {
        char text[80];
        unsigned n = 0, job = mech.menu_job[i];
        const bool outer = job >= MJ_WHEEL && job <= MJ_TRUNK;
        damage_append(text, &n, sizeof text, outer ? damage_names[(int)mech.menu_arg[i]] : mech_job_names[job]);
        unsigned value = DAMAGE_MISSING;
        if (outer && s) value = s->health[(int)mech.menu_arg[i]];
        if (job >= MJ_PUT_BATTERY && job <= MJ_PUT_TANK) value = mech.spare[job - MJ_PUT_BATTERY][(int)mech.menu_arg[i]];
        else if (job >= MJ_TAKE_BATTERY && job <= MJ_TAKE_TANK && s) value = s->health[mech_kind_part[job - MJ_TAKE_BATTERY]];
        else if (job == MJ_TRANSPLANT && mech.donor) value = (unsigned)damage_scaled(CALL(DN_ENGINE_HEALTH, mech.donor), 0);
        else if (job == MJ_ENGINE_PATCH && s) value = s->health[DP_ENGINE];
        if (value != DAMAGE_MISSING) {
            damage_append(text, &n, sizeof text, " (");
            damage_append_number(text, &n, sizeof text, value / 10u);
            damage_append(text, &n, sizeof text, " %)");
        }
        if (MECH_PRICE(job)) {
            damage_append(text, &n, sizeof text, "  $");
            damage_append_number(text, &n, sizeof text, MECH_PRICE(job));
        }
        const bool selected = i == mech.menu_sel;
        if (selected) mech_box(250, top + 70 + i * 34 + 15, 390, 32, 240, 200, 60, 200);
        mech_text(70, top + 70 + i * 34, 330, text, selected ? 0 : 255, selected ? 0 : 255, selected ? 0 : 255);
    }
    if (!mech.menu_count) mech_text(70, top + 70, 330, "Nada que hacerle aquí.", 200, 200, 200);
    char inv[96];
    unsigned n = 0;
    damage_append(inv, &n, sizeof inv, "Repuestos:");
    for (unsigned k = 0; k < MK_KINDS; ++k) {
        damage_append(inv, &n, sizeof inv, k ? ", " : " ");
        damage_append(inv, &n, sizeof inv, mech_kind_names[k]);
        damage_append(inv, &n, sizeof inv, " ");
        damage_append_number(inv, &n, sizeof inv, mech.spares[k]);
    }
    mech_text(65, top + 70 + rows * 34 + 5, 280, inv, 200, 200, 200);
    mech_text(65, top + 70 + rows * 34 + 30, 280, "A: trabajar   B: cerrar", 180, 180, 180);
}

/* El auto frente al que está el jugador (a menos de 2 m del motor o del parachoques delantero), quieto y vacío. */
MECH_FN uint32_t mech_front_car(uint32_t ped)
{
    DamageVec at = DVEC(MN_COORDS, ped, 1);
    uint32_t car = CALL(MN_CLOSEST_VEHICLE, at.x, at.y, at.z, damage_int_f(5), 0, 70);
    if (!car || !CALL(DN_EXISTS, car) || CALL(DN_DRIVER, car, UINT32_MAX) || !damage_supported(car)) return 0;
    if (damage_scaled(CALL(MN_SPEED, car), 0) > 1) return 0;
    DamageCar *s = damage_slot(car, true);
    if (!s) return 0;
    DamageVec local = DVEC(DN_WORLD_TO_LOCAL, car, at.x, at.y, at.z);
    int32_t lx = damage_scaled(local.x, 4), ly = damage_scaled(local.y, 4);
    static const uint8_t front[] = {PR_ENGINE, PR_BUMPER_F, PR_BONNET};
    for (unsigned i = 0; i < sizeof front; ++i) {
        if (!(s->probe_ok & (1u << front[i]))) continue;
        int32_t dx = damage_scaled(s->probe[front[i]].x, 4) - lx, dy = damage_scaled(s->probe[front[i]].y, 4) - ly;
        if (dx * dx + dy * dy <= 32 * 32) return car;
    }
    return 0;
}

/* ped: el jugador; carrying: lleva algo en las manos (entonces manda mech_spare_tick). */
MECH_FN void mech_frame(uint32_t time, uint32_t ped, const MechPad *pad, bool carrying)
{
    if (!mech.configured) mech_reset();
    damage.now = time;
    if (mech.active) {
        mech_job_tick(time, pad);
        return;
    }
    mech_draw_quip();
    const bool on_foot = ped && damage.enabled && CALL(MN_ON_FOOT, ped) && !CALL(DN_VEHICLE_IN, ped, 0);
    if (!on_foot || carrying) {
        mech.menu = false;
        mech.near_car = 0;
        mech.prev_buttons = pad->buttons;
        return;
    }
    if (damage_due(mech.next_near_check)) {
        mech.near_car = mech_front_car(ped);
        mech.next_near_check = time + 300;
    }
    if (mech.menu) {
        if (mech.near_car != mech.menu_car || mech_rising(pad, MECH_B)) {
            mech.menu = false;
        } else {
            mech_controls();
            if (mech_rising(pad, MECH_DPAD_UP) && mech.menu_sel) --mech.menu_sel;
            if (mech_rising(pad, MECH_DPAD_DOWN) && mech.menu_sel + 1u < mech.menu_count) ++mech.menu_sel;
            if (mech_rising(pad, MECH_A) && mech.menu_count) {
                unsigned job = mech.menu_job[mech.menu_sel];
                mech.prev_buttons = pad->buttons;
                const int arg = mech.menu_arg[mech.menu_sel];
                const bool outer = job >= MJ_WHEEL && job <= MJ_TRUNK, again = mech.saved.car == mech.menu_car && mech.saved.job == job &&
                                   mech.saved.part == (outer ? arg : -1);  // lo que se dejó a medias ya se pagó
                if (!again && MECH_PRICE(job) && !MECH_PAY(ped, MECH_PRICE(job))) {
                    damage_help("No te alcanza la plata para el repuesto.", true);
                    return;
                }
                (void)mech_begin(time, ped, mech.menu_car, job, outer ? arg : -1, outer ? -1 : arg, false);
                return;
            }
            mech_menu_draw(mech.menu_car);
        }
    } else if (mech.near_car) {
        mech_text(420, 905, 320, MECH_OPEN_TEXT, 255, 255, 255);
        CALL(DN_DISABLE_CONTROL, 0, 19, 1);
        if (mech_rising(pad, MECH_DPAD_LEFT)) {
            mech.menu = true;
            mech.menu_car = mech.near_car;
            mech.menu_sel = 0;
            mech_menu_build(ped, mech.menu_car);
            DAMAGE_LOG("mecanico: taller abierto con %u trabajos", mech.menu_count);
        }
    }
    mech.prev_buttons = pad->buttons;
}

MECH_FN bool mech_busy(void) { return mech.active || mech.menu || mech.spare_done; }

MECH_FN void mech_pause(void)
{
    if (mech.active) mech_abort("Se dejó el trabajo.");
    mech.menu = false;
}

#endif
