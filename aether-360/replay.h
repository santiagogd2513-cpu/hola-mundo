/*
 * Aether 360 V2.8: rebobinado de 30 segundos (Jugador → Rebobinado).
 *
 * Cada décima de segundo se guarda dónde estabas tú y el vehículo en el que ibas (posición, giro y velocidad) y tu
 * vida. Mantén LB+RB (sin X) y, pasado medio segundo, vas hacia atrás en el tiempo al doble de rápido mientras lo
 * mantengas. Al soltar sigues desde ahí, con la velocidad que llevabas en ese momento. Si en ese momento ibas en un
 * carro y ahora no, te vuelve a montar; si ibas a pie, te baja.
 *
 * Solo se rebobina a ti y a tu vehículo: el resto del mundo sigue igual. Un vehículo que ya no existe (destruido o
 * borrado) corta el rebobinado ahí.
 */

enum {
    REPLAY_SAMPLES = 300,       // 30 s a 10 por segundo
    REPLAY_EVERY_MS = 100,
    REPLAY_HOLD_MS = 450,       // LB+RB mantenidos este tiempo antes de empezar
    REPLAY_STEP_MS = 50,        // al doble de rápido
};

struct Moment {
    uint32_t car, health;
    uint32_t ped_at[3], ped_heading, ped_velocity[3];
    uint32_t car_at[3], car_turn[4], car_velocity[3];
};

static struct {
    bool enabled, active;
    struct Moment moments[REPLAY_SAMPLES];
    unsigned head, count, back;  // head: dónde va el próximo; back: cuántos pasos atrás va el rebobinado
    uint32_t next_sample, held_since, next_step, warped_car, lb_since;
} replay;

static void replay_reset(void)
{
    for (unsigned i = 0; i < sizeof replay; ++i) ((unsigned char *)&replay)[i] = 0;
    replay.enabled = true;
}

static struct Moment *moment_back(unsigned steps)
{
    return &replay.moments[(replay.head + REPLAY_SAMPLES - 1 - steps) % REPLAY_SAMPLES];
}

static void vector3(uint32_t native, uint32_t entity, uint32_t out[3])
{
    uint32_t raw[4] = {0};
    if (native == COORDS) invoke_with_result(COORDS, (uint32_t[]){entity, 0}, 2, raw);
    else invoke_with_result(native, (uint32_t[]){entity}, 1, raw);
    for (unsigned i = 0; i < 3; ++i) out[i] = raw[i];
}

static void replay_record(uint32_t ped)
{
    struct Moment *m = &replay.moments[replay.head];
    m->car = CALL(CURRENT_CAR, ped, 0);
    m->health = CALL(HEALTH, ped);
    vector3(COORDS, ped, m->ped_at);
    vector3(GET_VELOCITY, ped, m->ped_velocity);
    m->ped_heading = CALL(HEADING, ped);
    if (m->car) {
        vector3(COORDS, m->car, m->car_at);
        vector3(GET_VELOCITY, m->car, m->car_velocity);
        CALL(GET_QUATERNION, m->car, (uintptr_t)&m->car_turn[0], (uintptr_t)&m->car_turn[1],
             (uintptr_t)&m->car_turn[2], (uintptr_t)&m->car_turn[3]);
    }
    replay.head = (replay.head + 1) % REPLAY_SAMPLES;
    if (replay.count < REPLAY_SAMPLES) ++replay.count;
}

/* Pone al jugador (y su vehículo) como estaban en [m]. Falso si ese vehículo ya no existe. */
static bool replay_apply(uint32_t ped, const struct Moment *m)
{
    uint32_t current = CALL(CURRENT_CAR, ped, 0);
    if (m->car) {
        if (!CALL(ENTITY_EXISTS, m->car) || CALL(IS_DEAD, m->car, 0)) return false;
        if (current != m->car && replay.warped_car != m->car) {
            if (current) CALL(CLEAR_NOW, ped);
            CALL(WARP_INTO, ped, m->car, UINT32_MAX);  // de vuelta al volante
            replay.warped_car = m->car;
        }
        CALL(SET_COORDS_NO_OFFSET, m->car, m->car_at[0], m->car_at[1], m->car_at[2], 0, 0, 0);
        CALL(QUATERNION, m->car, m->car_turn[0], m->car_turn[1], m->car_turn[2], m->car_turn[3]);
        CALL(SET_VELOCITY, m->car, 0, 0, 0);
        return true;
    }
    if (current) CALL(CLEAR_NOW, ped);  // en ese momento ibas a pie
    replay.warped_car = 0;
    CALL(SET_COORDS_NO_OFFSET, ped, m->ped_at[0], m->ped_at[1], m->ped_at[2], 0, 0, 0);
    CALL(SET_HEADING, ped, m->ped_heading);
    CALL(SET_VELOCITY, ped, 0, 0, 0);
    return true;
}

static void replay_finish(uint32_t ped)
{
    replay.active = false;
    replay.warped_car = 0;
    if (!replay.count) return;
    const struct Moment *m = moment_back(replay.back);
    if (m->car && CALL(ENTITY_EXISTS, m->car))
        CALL(SET_VELOCITY, m->car, m->car_velocity[0], m->car_velocity[1], m->car_velocity[2]);
    else if (!m->car)
        CALL(SET_VELOCITY, ped, m->ped_velocity[0], m->ped_velocity[1], m->ped_velocity[2]);
    if (m->health > 0 && m->health > CALL(HEALTH, ped)) CALL(SET_HEALTH, ped, m->health);
    // Lo que pasó después de ese momento se olvida: desde aquí se sigue grabando.
    replay.head = (replay.head + REPLAY_SAMPLES - replay.back) % REPLAY_SAMPLES;
    replay.count -= replay.back;
    replay.back = 0;
}

static void replay_draw(void)
{
    char text[32] = "<< Rebobinando  ", digits[14];
    unsigned tenths = replay.count > replay.back + 1 ? replay.count - 1 - replay.back : 0;
    number(digits, tenths / 10, 1, ",");
    unsigned n = 0;
    while (text[n]) ++n;
    for (unsigned i = 0; digits[i] && n < 26; ++i) text[n++] = digits[i];
    text[n++] = (char)('0' + tenths % 10);
    text[n++] = ' ';
    text[n++] = 's';
    text[n] = 0;
    caption(.42f, .08f, .5f, text, true);
}

static void replay_tick(uint32_t time, uint16_t buttons, bool free_play)
{
    uint32_t ped = CALL0(PLAYER_PED_ID);
    bool alive = ped && CALL(ENTITY_EXISTS, ped) && !CALL(IS_DEAD, ped, 0);
    const uint16_t chord = INPUT_GAMEPAD_LEFT_SHOULDER | INPUT_GAMEPAD_RIGHT_SHOULDER;
    bool held = replay.enabled && alive && free_play && (buttons & chord) == chord && !(buttons & INPUT_GAMEPAD_X);
    if (!held) replay.held_since = 0;
    else if (!replay.held_since) replay.held_since = time;
    // V2.9: que LB no abra la rueda de armas ni RB cubra o frene de mano al rebobinar. Con LB sola, la rueda espera
    // un cuarto de segundo por si llega RB.
    bool lb = replay.enabled && alive && free_play && (buttons & INPUT_GAMEPAD_LEFT_SHOULDER);
    if (!lb) replay.lb_since = 0;
    else if (!replay.lb_since) replay.lb_since = time;
    if (held || replay.active) {
        static const uint8_t controls[] = {37, 44, 68, 69, 70, 76, 114, 99, 100};
        for (unsigned i = 0; i < sizeof controls; ++i) CALL(DISABLE_CONTROL, 0, controls[i], 1);
    } else if (lb && time - replay.lb_since < 250) {
        CALL(DISABLE_CONTROL, 0, 37, 1);
    }

    if (replay.active) {
        if (!held || !alive) {
            if (alive) replay_finish(ped);
            else replay.active = false;
            return;
        }
        if ((int32_t)(time - replay.next_step) >= 0) {
            replay.next_step = time + REPLAY_STEP_MS;
            if (replay.back + 1 < replay.count) ++replay.back;
        }
        if (!replay_apply(ped, moment_back(replay.back))) {  // su carro ya no está: se corta aquí
            if (replay.back) --replay.back;
            replay_finish(ped);
            return;
        }
        replay_draw();
        return;
    }
    if (held && replay.count > 1 && time - replay.held_since >= REPLAY_HOLD_MS) {
        replay.active = true;
        replay.back = 0;
        replay.next_step = time;
        return;
    }
    if (!alive) {  // al morir se borra: no se puede volver de la muerte
        replay.count = 0;
        return;
    }
    if (!replay.enabled || (int32_t)(time - replay.next_sample) < 0) return;
    replay.next_sample = time + REPLAY_EVERY_MS;
    replay_record(ped);
}
