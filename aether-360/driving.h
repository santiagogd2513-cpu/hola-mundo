/*
 * Aether 360 V2.6: «Conducción» (Vehículos → Conducción). Un modo a la vez:
 *
 * Por el aire: el carro sube 4 m y vuela como sobre una plataforma invisible. RT acelera, LT frena y da reversa, el
 * stick izquierdo gira (izquierda/derecha) y sube o baja (arriba/abajo).
 * Por paredes y techos (carro Spider-Man): la gravedad del carro apunta hacia sus llantas, así que se queda pegado a
 * lo que pise. Si de frente hay una pared, el carro se acomoda sobre ella y sigue subiendo; al llegar al borde de
 * arriba pasa al techo. Si se queda sin nada debajo, vuelve la gravedad normal y cae.
 * Sobre el agua: al entrar al agua el carro se queda en la superficie y se maneja con RT, LT y el stick (como en el
 * aire, pero a ras del agua). Al llegar a la orilla vuelve a manejarse normal.
 *
 * Sin coma flotante: posiciones en cm, direcciones como vectores ×10000, ángulos en centésimas de grado, y la
 * orientación del carro se arma como cuaternión con raíces cuadradas enteras.
 */

enum DriveMode { DRIVE_NORMAL, DRIVE_AIR, DRIVE_WALLS, DRIVE_WATER, DRIVE_COUNT };
enum {
    UNIT = 10000,
    AIR_MAX_CMS = 9000, WATER_MAX_CMS = 6000, REVERSE_MAX_CMS = 2000,
    AIR_LIFT_CM = 400,
    WALL_GRAVITY = 1470,     // cm/s² hacia las llantas: 1,5 g para que se agarre
    WALL_LOST_MS = 350,      // sin nada debajo por este tiempo: vuelve la gravedad normal
    WALL_SNAP_MS = 450,      // después de acomodarse en una pared, espera antes de otra
};

struct Vec { int x, y, z; };

static struct {
    uint8_t mode;
    uint32_t car, last_time;
    int ride, length;           // de su centro a las llantas y medio largo, en cm
    bool hover, world_gravity;  // motor propio (aire/agua) y gravedad normal (paredes)
    int speed, heading, target_z;
    uint32_t probe_down, probe_front, probe_edge, lost_at, snap_until;
    bool supported;
} drive;

static const char *const drive_names[] = {"Por el aire", "Por paredes y techos", "Sobre el agua"};

static void drive_reset(void)
{
    for (unsigned i = 0; i < sizeof drive; ++i) ((unsigned char *)&drive)[i] = 0;
}

/* ---------------------------------------------------------------- matemáticas enteras */

static uint32_t unit_bits(int value)
{
    return value < 0 ? ratio_bits((unsigned)-value, UNIT) | UINT32_C(0x80000000) : ratio_bits((unsigned)value, UNIT);
}

/* Un float de -1 a 1 (o algo más) a entero ×10000. */
static int bits_unit(uint32_t raw)
{
    if (!(raw & 0x7f800000u)) return 0;
    return bits_cm(raw + (UINT32_C(7) << 23)) * 25 / 32;  // ×128×100, y luego ×10000/12800
}

static int dot(struct Vec a, struct Vec b) { return (a.x / 10 * (b.x / 10) + a.y / 10 * (b.y / 10) + a.z / 10 * (b.z / 10)) / 100; }

static struct Vec scaled(struct Vec v, int length) { return (struct Vec){v.x * length / UNIT, v.y * length / UNIT, v.z * length / UNIT}; }

static struct Vec plus(struct Vec a, struct Vec b) { return (struct Vec){a.x + b.x, a.y + b.y, a.z + b.z}; }

static struct Vec normalized(struct Vec v)
{
    unsigned length = square_root((unsigned)(v.x / 2 * (v.x / 2) + v.y / 2 * (v.y / 2) + v.z / 2 * (v.z / 2))) * 2;
    if (!length) return (struct Vec){0, 0, UNIT};
    return (struct Vec){v.x * 1000 / (int)length * 10, v.y * 1000 / (int)length * 10, v.z * 1000 / (int)length * 10};
}

static struct Vec cross(struct Vec a, struct Vec b)
{
    return (struct Vec){(a.y * b.z - a.z * b.y) / UNIT, (a.z * b.x - a.x * b.z) / UNIT, (a.x * b.y - a.y * b.x) / UNIT};
}

/* Seno en centésimas de grado (tabla por grado, interpolada). */
static int sine_centi(int centi)
{
    centi %= 36000;
    if (centi < 0) centi += 36000;
    int degree = centi / 100, rest = centi % 100;
    int a = place_sine(degree), b = place_sine(degree + 1);
    return a + (b - a) * rest / 100;
}

/* Orienta el carro con sus ejes derecha, adelante y arriba (×10000), pasándolos a cuaternión. */
static void orient(uint32_t car, struct Vec r, struct Vec f, struct Vec u)
{
    int m00 = r.x, m11 = f.y, m22 = u.z, trace = m00 + m11 + m22, x, y, z, w, s;
    if (trace > 0) {
        s = 2 * (int)square_root((unsigned)(trace + UNIT) * UNIT);
        w = s / 4; x = (f.z - u.y) * UNIT / s; y = (u.x - r.z) * UNIT / s; z = (r.y - f.x) * UNIT / s;
    } else if (m00 > m11 && m00 > m22) {
        s = 2 * (int)square_root((unsigned)(UNIT + m00 - m11 - m22) * UNIT);
        w = (f.z - u.y) * UNIT / s; x = s / 4; y = (f.x + r.y) * UNIT / s; z = (u.x + r.z) * UNIT / s;
    } else if (m11 > m22) {
        s = 2 * (int)square_root((unsigned)(UNIT + m11 - m00 - m22) * UNIT);
        w = (u.x - r.z) * UNIT / s; x = (f.x + r.y) * UNIT / s; y = s / 4; z = (u.y + f.z) * UNIT / s;
    } else {
        s = 2 * (int)square_root((unsigned)(UNIT + m22 - m00 - m11) * UNIT);
        w = (r.y - f.x) * UNIT / s; x = (u.x + r.z) * UNIT / s; y = (u.y + f.z) * UNIT / s; z = s / 4;
    }
    if (!s) return;
    CALL(QUATERNION, car, unit_bits(x), unit_bits(y), unit_bits(z), unit_bits(w));
}

static void orient_level(uint32_t car, int heading)
{
    int s = sine_centi(heading), c = sine_centi(heading + 9000);
    orient(car, (struct Vec){c, s, 0}, (struct Vec){-s, c, 0}, (struct Vec){0, 0, UNIT});
}

/* Posición (cm) y ejes (×10000) del carro: puntos a 100 m por cada eje. */
static void car_frame(uint32_t car, struct Vec *at, struct Vec *r, struct Vec *f, struct Vec *u)
{
    uint32_t raw[4] = {0};
    invoke_with_result(COORDS, (uint32_t[]){car, 0}, 2, raw);
    *at = (struct Vec){bits_cm(raw[0]), bits_cm(raw[1]), bits_cm(raw[2])};
    struct Vec *axes[3] = {r, f, u};
    for (unsigned i = 0; i < 3; ++i) {
        uint32_t point[4] = {0};
        invoke_with_result(LOCAL_OFFSET, (uint32_t[]){car, i == 0 ? bits(100.0f) : 0, i == 1 ? bits(100.0f) : 0,
                                                       i == 2 ? bits(100.0f) : 0}, 4, point);
        *axes[i] = normalized((struct Vec){bits_cm(point[0]) - at->x, bits_cm(point[1]) - at->y,
                                           bits_cm(point[2]) - at->z});
    }
}

static struct Vec car_velocity(uint32_t car)
{
    uint32_t raw[4] = {0};
    invoke_with_result(GET_VELOCITY, (uint32_t[]){car}, 1, raw);
    return (struct Vec){bits_cm(raw[0]), bits_cm(raw[1]), bits_cm(raw[2])};
}

static void set_velocity(uint32_t car, struct Vec v) { CALL(SET_VELOCITY, car, cm_bits(v.x), cm_bits(v.y), cm_bits(v.z)); }

/* ---------------------------------------------------------------- soltar y tomar el carro */

static void drive_release(void)
{
    if (drive.car && CALL(ENTITY_EXISTS, drive.car)) CALL(GRAVITY, drive.car, 1);
    drive.car = 0;
    drive.hover = drive.supported = false;
    drive.probe_down = drive.probe_front = drive.probe_edge = 0;
}

static void drive_take(uint32_t time, uint32_t car)
{
    drive_release();
    drive.car = car;
    drive.last_time = time;
    uint32_t low[4] = {0}, high[4] = {0};
    CALL(MODEL_SIZE, CALL(ENTITY_MODEL, car), (uintptr_t)low, (uintptr_t)high);
    drive.ride = -bits_cm(low[2]);
    drive.length = (bits_cm(high[1]) - bits_cm(low[1])) / 2;
    if (drive.ride < 20 || drive.ride > 400) drive.ride = 60;
    if (drive.length < 100 || drive.length > 2000) drive.length = 250;
    drive.world_gravity = true;
    drive.lost_at = time;
}

/* ---------------------------------------------------------------- aire y agua: motor propio */

static void hover_start(uint32_t car, const struct Vec *at, bool air)
{
    drive.hover = true;
    drive.speed = bits_cm(CALL(ENTITY_SPEED, car));
    drive.heading = bits_cm(CALL(HEADING, car));  // grados ×100
    drive.target_z = at->z + (air && !CALL(IN_AIR, car) ? AIR_LIFT_CM : 0);
    CALL(GRAVITY, car, 0);
}

static void hover_stop(uint32_t car)
{
    drive.hover = false;
    CALL(GRAVITY, car, 1);
}

static int drive_stick(int value) { return value > 7000 || value < -7000 ? value : 0; }

static void hover_move(uint32_t car, const struct Vec *at, const INPUT_GAMEPAD *pad, int dt, int max)
{
    int rt = pad ? pad->right_trigger : 0, lt = pad ? pad->left_trigger : 0;
    int lx = pad ? drive_stick(pad->thumb_lx) : 0;
    if (rt > 20) drive.speed += rt * 1600 * dt / 255000;
    if (lt > 20) drive.speed -= lt * (drive.speed > 0 ? 3000 : 1000) * dt / 255000;
    if (rt <= 20 && lt <= 20) drive.speed -= drive.speed * dt / 2500;  // se va frenando solo
    if (drive.speed > max) drive.speed = max;
    if (drive.speed < -REVERSE_MAX_CMS) drive.speed = -REVERSE_MAX_CMS;
    int turn = lx * 9 * dt / 32768;  // hasta 90 grados por segundo
    drive.heading = (drive.heading - (drive.speed < 0 ? -turn : turn) + 36000) % 36000;
    int s = sine_centi(drive.heading), c = sine_centi(drive.heading + 9000);
    int vz = (drive.target_z - at->z) * 5;
    vz = vz > 3000 ? 3000 : vz < -3000 ? -3000 : vz;
    orient_level(car, drive.heading);
    set_velocity(car, (struct Vec){-s * drive.speed / UNIT, c * drive.speed / UNIT, vz});
}

static void air_tick(uint32_t car, const struct Vec *at, const INPUT_GAMEPAD *pad, int dt)
{
    if (!drive.hover) hover_start(car, at, true);
    int ly = pad ? drive_stick(pad->thumb_ly) : 0;
    drive.target_z += ly * 3 * dt / 65536;  // hasta 15 m/s arriba o abajo
    if (drive.target_z > at->z + 800) drive.target_z = at->z + 800;  // si choca con algo, que no se aleje
    if (drive.target_z < at->z - 800) drive.target_z = at->z - 800;
    hover_move(car, at, pad, dt, AIR_MAX_CMS);
}

static void water_tick(uint32_t car, const struct Vec *at, const INPUT_GAMEPAD *pad, int dt)
{
    uint32_t water = 0, ground = 0;
    bool wet = CALL(WATER_HEIGHT, cm_bits(at->x), cm_bits(at->y), cm_bits(at->z + 300), (uintptr_t)&water) != 0;
    int surface = wet ? bits_cm(water) : 0;
    bool floor = CALL(GROUND_Z, cm_bits(at->x), cm_bits(at->y), cm_bits(at->z + 300), (uintptr_t)&ground) != 0;
    bool over_water = wet && (!floor || bits_cm(ground) < surface - 40) && at->z < surface + 400;
    if (!over_water) {  // en tierra (o volando alto): se maneja normal
        if (drive.hover) hover_stop(car);
        return;
    }
    if (!drive.hover) hover_start(car, at, false);
    drive.target_z = surface + drive.ride + 10;
    hover_move(car, at, pad, dt, WATER_MAX_CMS);
}

/* ---------------------------------------------------------------- paredes y techos */

static uint32_t probe(struct Vec from, struct Vec to, uint32_t car)
{
    return CALL(LOS_PROBE, cm_bits(from.x), cm_bits(from.y), cm_bits(from.z), cm_bits(to.x), cm_bits(to.y),
                cm_bits(to.z), 17, car, 7);  // 1 mapa + 16 objetos
}

/* 1: hubo choque (y deja dónde y la normal); 0: no hubo; -1: todavía no está. */
static int probe_result(uint32_t *handle, struct Vec *hit, struct Vec *normal)
{
    if (!*handle) return 0;
    uint32_t touched = 0, end[4] = {0}, n[4] = {0}, entity = 0;
    unsigned status = CALL(PROBE_RESULT, *handle, (uintptr_t)&touched, (uintptr_t)end, (uintptr_t)n, (uintptr_t)&entity);
    if (status == 1) return -1;
    *handle = 0;
    if (status != 2 || !touched) return 0;
    *hit = (struct Vec){bits_cm(end[0]), bits_cm(end[1]), bits_cm(end[2])};
    *normal = normalized((struct Vec){bits_unit(n[0]), bits_unit(n[1]), bits_unit(n[2])});
    return 1;
}

/* Pone el carro sobre la superficie [n] que tocó en [hit], mirando hacia [toward] (aplanado sobre ella). */
static void wall_snap(uint32_t time, uint32_t car, struct Vec hit, struct Vec n, struct Vec toward, int speed)
{
    struct Vec f = normalized(plus(toward, scaled(n, -dot(toward, n))));
    struct Vec r = normalized(cross(f, n)), u = cross(r, f);
    struct Vec at = plus(plus(hit, scaled(n, drive.ride + 25)), scaled(f, drive.length + 30));
    CALL(SET_COORDS_NO_OFFSET, car, cm_bits(at.x), cm_bits(at.y), cm_bits(at.z), 0, 0, 0);
    orient(car, r, f, u);
    set_velocity(car, scaled(f, speed < 500 ? 500 : speed));
    drive.snap_until = time + WALL_SNAP_MS;
    drive.supported = true;
    drive.lost_at = 0;
}

static void walls_tick(uint32_t time, uint32_t car, const struct Vec *at, int dt)
{
    struct Vec here, r, f, u, hit, n;
    car_frame(car, &here, &r, &f, &u);
    struct Vec velocity = car_velocity(car);
    int speed = dot(velocity, f);
    bool settled = (int32_t)(time - drive.snap_until) >= 0;
    (void)at;

    // Lo que se lanzó el fotograma anterior.
    int down = probe_result(&drive.probe_down, &hit, &n);
    if (down == 1) {
        drive.supported = true;
        drive.lost_at = 0;
    } else if (down == 0 && drive.supported) {
        drive.supported = false;
        drive.lost_at = time;
    }
    if (probe_result(&drive.probe_front, &hit, &n) == 1 && settled && speed > 200 && dot(n, u) < 7000 &&
        dot(n, f) < -3000) {
        wall_snap(time, car, hit, n, u, speed);  // pared de frente: ahora «adelante» es hacia arriba de la pared
        return;
    }
    if (probe_result(&drive.probe_edge, &hit, &n) == 1 && settled && !drive.supported && dot(n, u) < 7000) {
        wall_snap(time, car, hit, n, scaled(u, -UNIT), speed);  // pasó el borde: sigue por el otro lado
        return;
    }

    // Gravedad: hacia las llantas mientras pise algo; la normal si lleva rato sin nada debajo.
    bool lost = !drive.supported && drive.lost_at && time - drive.lost_at > WALL_LOST_MS;
    if (lost != drive.world_gravity) {
        drive.world_gravity = lost;
        CALL(GRAVITY, car, lost);
    }
    if (!lost) set_velocity(car, plus(velocity, scaled(u, -WALL_GRAVITY * dt / 1000)));

    // Las sondas de este fotograma (el resultado llega en el siguiente).
    if (!drive.probe_down) drive.probe_down = probe(here, plus(here, scaled(u, -(drive.ride + 120))), car);
    if (!drive.probe_front && speed > 200)
        drive.probe_front = probe(here, plus(here, scaled(f, drive.length + 150 + speed / 8)), car);
    if (!drive.probe_edge && !drive.supported && speed > 200) {
        struct Vec beyond = plus(plus(here, scaled(f, drive.length + 100)), scaled(u, -(drive.ride + 100)));
        drive.probe_edge = probe(beyond, plus(beyond, scaled(f, -(drive.length + 250))), car);
    }
}

/* ---------------------------------------------------------------- cada fotograma */

static void drive_tick(uint32_t time, const INPUT_GAMEPAD *pad)
{
    uint32_t car = vehicles.car;  // solo al volante
    if (!drive.mode || !car || !CALL(ENTITY_EXISTS, car)) {
        if (drive.car) drive_release();
        return;
    }
    unsigned kind = CALL(VEHICLE_CLASS, car);
    if (kind == 14 || kind == 15 || kind == 16) {  // lanchas, helicópteros y aviones: a lo suyo
        if (drive.car) drive_release();
        return;
    }
    if (car != drive.car) drive_take(time, car);
    int dt = (int)(time - drive.last_time);
    drive.last_time = time;
    if (dt < 0 || dt > 100) dt = dt < 0 ? 0 : 100;
    uint32_t raw[4] = {0};
    invoke_with_result(COORDS, (uint32_t[]){car, 0}, 2, raw);
    struct Vec at = {bits_cm(raw[0]), bits_cm(raw[1]), bits_cm(raw[2])};
    if (drive.mode == DRIVE_AIR) air_tick(car, &at, pad, dt);
    else if (drive.mode == DRIVE_WATER) water_tick(car, &at, pad, dt);
    else walls_tick(time, car, &at, dt);
}

static void drive_choose(unsigned row)
{
    enum DriveMode next = (enum DriveMode)(row + 1);
    drive_release();  // al cambiar de modo, el carro vuelve a la gravedad normal
    drive.mode = drive.mode == next ? DRIVE_NORMAL : next;
}
