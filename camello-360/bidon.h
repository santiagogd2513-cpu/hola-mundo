/*
 * Camello 360 V1.6: el bidón de gasolina (solo Camello; con Los Santos Zombies cargado no hace nada).
 *
 * A pie, con el bidón en la mano (WEAPON_PETROLCAN) junto a tu último carro de gasolina o diésel (a menos de 3,5 m):
 * lo que vas echando (el juego le baja la munición al bidón) entra al tanque. Un bidón lleno (4500) = 35 % del tanque.
 * El bidón se gasta: se compra en Ammu-Nation (lo vende el juego) o se rellena en una gasolinera: con el bidón en la
 * mano junto a un surtidor, cruceta derecha (cobra según lo que falte, $50 el bidón entero).
 *
 * Quien incluye esto puede definir BIDON_CAR(ped) (a cuál vehículo se le echa) y con eso el bidón sirve para cualquier vehículo con motor
 * y cualquier combustible, y avisa al acercarse. BIDON_EMPTY: lo que dice cuando está vacío. BIDON_POUR(time, ped, car, ammo): se lo echa él
 * al carro (el juego solo sabe regarlo en el piso) y devuelve verdadero mientras lo hace. El plugin no los define: queda como siempre.
 */

#define BIDON_NATIVES(X) \
    X(BN_SELECTED_WEAPON, 0x82dfcb68, 0x86bea1bb) /* GET_SELECTED_PED_WEAPON */ \
    X(BN_AMMO_BY_TYPE, 0x82dfca08, 0x915915c0)    /* GET_PED_AMMO_BY_TYPE */ \
    X(BN_SET_AMMO, 0x82e067a8, 0xae411d69)        /* SET_PED_AMMO */

#define BIDON_ADDRESS(name, address, hash) static const uint32_t name = address;
BIDON_NATIVES(BIDON_ADDRESS)
#undef BIDON_ADDRESS

#define BIDON_WEAPON UINT32_C(0x34a67b97)  // joaat("weapon_petrolcan")
#define BIDON_AMMO UINT32_C(0xca6318a1)    // joaat("AMMO_PETROLCAN")

enum { BIDON_MAX = 4500, BIDON_PRICE = 50, BIDON_CAR_M = 3 * 16 + 8 };

static struct {
    bool holding;
    int32_t ammo;
    uint32_t next_help, next_search, pump;
    unsigned poured;  // dieciseisavos de % echados en este carro (para el aviso)
    uint32_t poured_car;
#ifdef BIDON_CAR
    uint32_t near_car, next_car;
#endif
} bidon;

static bool bidon_verified;

static void bidon_reset(void)
{
    for (unsigned i = 0; i < sizeof bidon; ++i) ((unsigned char *)&bidon)[i] = 0;
}

static bool bidon_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
#define BIDON_CHECK(name, address, hash) if (!exact_code(name, hash)) return false;
    BIDON_NATIVES(BIDON_CHECK)
#undef BIDON_CHECK
    return true;
}

static void bidon_check_signatures(bool (*exact_code)(uint32_t, uint32_t)) { bidon_verified = bidon_signatures(exact_code); }

static uint32_t bidon_find_pump(uint32_t ped)
{
    uint32_t at[3] = {0};
    fuel_position(ped, at);
    for (unsigned i = 0; i < sizeof fuel_pump_models / sizeof *fuel_pump_models; ++i) {
        const uint32_t pump = CALL(FN_CLOSEST_OBJECT, at[0], at[1], at[2], fuel_f(3.0f), fuel_pump_models[i], 0, 0, 1);
        if (pump) return pump;
    }
    return 0;
}

#ifdef BIDON_CAR
static void bidon_offer(uint32_t time, uint32_t car, int32_t ammo)
{
    if ((int32_t)(time - bidon.next_help) < 0) return;
    static char text[100];
    unsigned factor, n = 0;
    const enum FuelKind kind = fuel_kind(car, &factor);
    const uint32_t *level = fuel_slot(car, true);
    if (ammo <= 0) {
        job_append(text, &n, sizeof text, BIDON_EMPTY);
    } else if (*level >= FUEL_FULL) {
        job_append(text, &n, sizeof text, "Tanque lleno.");
    } else {
        job_append(text, &n, sizeof text, kind == FUEL_DIESEL ? "RT: echarle diésel" : kind == FUEL_JET ? "RT: echarle combustible de avión" :
                                          kind == FUEL_MARINE ? "RT: echarle combustible marino" : "RT: echarle gasolina");
        job_append(text, &n, sizeof text, "~n~Tanque: ");
        job_append_number(text, &n, sizeof text, *level / FUEL_PERCENT);
        job_append(text, &n, sizeof text, " %   Bidón: ");
        job_append_number(text, &n, sizeof text, (unsigned)ammo * 100u / BIDON_MAX);
        job_append(text, &n, sizeof text, " %");
    }
    job_help(text);
    bidon.next_help = time + 1000u;
}
#endif

static void bidon_tick(uint32_t time, uint32_t ped, uint32_t car, uint16_t pressed, bool active)
{
    if (!bidon_verified || !active || !ped || car || CALL(CN_PED_DEAD, ped, 1) ||
        CALL(BN_SELECTED_WEAPON, ped) != BIDON_WEAPON) {
        bidon.holding = false;
        return;
    }
    const int32_t ammo = (int32_t)CALL(BN_AMMO_BY_TYPE, ped, BIDON_AMMO);
    if (!bidon.holding) {
        bidon.holding = true;
        bidon.ammo = ammo;
        bidon.next_search = time;
        return;
    }
    const int32_t spent = bidon.ammo - ammo;
    bidon.ammo = ammo;

    // Echándole al carro.
#ifdef BIDON_CAR
    if ((int32_t)(time - bidon.next_car) >= 0) {
        bidon.near_car = BIDON_CAR(ped);
        bidon.next_car = time + 250u;
    }
    const uint32_t last = bidon.near_car;
    unsigned factor;
    const bool good_car = last && CALL(CN_EXISTS, last) && fuel_kind(last, &factor) != FUEL_NONE;
#else
    const uint32_t last = CALL(CN_VEHICLE_IN, ped, 1);
    unsigned factor;
    const bool good_car = last && CALL(CN_EXISTS, last) && fuel_near(ped, last, BIDON_CAR_M) &&
                          (fuel_kind(last, &factor) == FUEL_PETROL || fuel_kind(last, &factor) == FUEL_DIESEL);
#endif
    if (spent > 0 && spent < BIDON_MAX && good_car) {
        uint32_t *level = fuel_slot(last, true);
        if (level) {
            const uint32_t add = (uint32_t)spent * 7000u / 9u;  // 4500 de bidón = 35 % = 3.500.000
            *level = *level + add > FUEL_FULL ? FUEL_FULL : *level + add;
            if (bidon.poured_car != last) { bidon.poured_car = last; bidon.poured = 0; }
            if ((int32_t)(time - bidon.next_help) >= 0) {
                static char text[64];
                unsigned n = 0;
                job_append(text, &n, sizeof text, "Tanque: ");
                job_append_number(text, &n, sizeof text, *level / FUEL_PERCENT);
                job_append(text, &n, sizeof text, *level >= FUEL_FULL ? " % (lleno)   Bidón: " : " %   Bidón: ");
                job_append_number(text, &n, sizeof text, (unsigned)(ammo < 0 ? 0 : ammo) * 100u / BIDON_MAX);
                job_append(text, &n, sizeof text, " %");
                job_help(text);
                bidon.next_help = time + 400u;
            }
        }
        return;
    }

#ifdef BIDON_POUR
    if (BIDON_POUR(time, ped, good_car ? last : 0, ammo)) return;
#endif

    // Rellenarlo en la gasolinera (si la manguera del carro no está ofreciendo la cruceta).
    if (fuel.prompting) return;
    if ((int32_t)(time - bidon.next_search) >= 0) {
        bidon.pump = bidon_find_pump(ped);
        bidon.next_search = time + 300u;
    }
#ifdef BIDON_CAR
    if (good_car && (!bidon.pump || ammo >= BIDON_MAX)) { bidon_offer(time, last, ammo); return; }
#endif
    if (!bidon.pump) return;
    const unsigned missing = ammo >= BIDON_MAX ? 0u : (unsigned)(BIDON_MAX - (ammo < 0 ? 0 : ammo));
    const unsigned price = (missing * BIDON_PRICE + BIDON_MAX - 1u) / BIDON_MAX;
    if (pressed & INPUT_GAMEPAD_DPAD_RIGHT) {
        if (!missing) {
            job_help("El bidón ya está lleno.");
        } else {
            const uint32_t stat = fuel.paid ? fuel_cash_stat(ped) : 0;
            const int32_t cash = fuel_read_cash(stat);
            if (stat && cash >= 0 && cash < (int32_t)price) {
                job_help("No te alcanza el dinero para el bidón.");
            } else {
                if (stat && cash >= 0) CALL(CN_STAT_SET, stat, (uint32_t)(cash - (int32_t)price), 1);
                CALL(BN_SET_AMMO, ped, BIDON_WEAPON, BIDON_MAX);
                bidon.ammo = BIDON_MAX;
                job_help("Bidón lleno.");
            }
        }
        bidon.next_help = time + 3000u;
        return;
    }
    if ((int32_t)(time - bidon.next_help) >= 0) {
        static char text[64];
        unsigned n = 0;
        if (!missing) {
            job_append(text, &n, sizeof text, "El bidón está lleno.");
        } else {
            job_append(text, &n, sizeof text, "Cruceta derecha: rellenar el bidón");
            if (fuel.paid) {
                job_append(text, &n, sizeof text, " ($");
                job_append_number(text, &n, sizeof text, price);
                job_append(text, &n, sizeof text, ")");
            }
        }
        job_help(text);
        bidon.next_help = time + 1000u;
    }
}
