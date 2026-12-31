static const char *const mechanical_names[] = {"Direccionales", "Abrir todas las puertas", "Carro interactivo",
    "Motor al instante", "Motor y luces al bajarte", "Limitador rápido"};
static const char *const ammo_names[] = {"Balas explosivas", "Balas incendiarias", "Balas infinitas", "Disparo rápido"};
static const char *const weapon_groups[] = {"Cuerpo a cuerpo", "Pistolas", "Subfusiles y ametralladoras",
    "Fusiles", "Escopetas", "Francotirador", "Armas pesadas", "Arrojadizas y equipo"};

static const struct { unsigned group; const char *label, *model; } arms[] = {
    {0,"Cuchillo","knife"},{0,"Porra","nightstick"},{0,"Martillo","hammer"},
    {0,"Bate","bat"},{0,"Palanca","crowbar"},{0,"Palo de golf","golfclub"},
    {0,"Botella","bottle"},{0,"Daga","dagger"},{0,"Hacha","hatchet"},
    {0,"Arma de prueba (DLC)","lsztest"},{0,"Linterna (DLC)","lszflash"},{0,"Destornillador (DLC)","lszscrew"},
    {0,"Llave de impacto (DLC)","lszwrench"},
    {1,"Pistola","pistol"},{1,"Pistola de combate","combatpistol"},{1,"Pistola AP","appistol"},
    {1,"Pistola calibre .50","pistol50"},{1,"Pistola barata","snspistol"},
    {1,"Pistola pesada","heavypistol"},{1,"Pistola antigua","vintagepistol"},
    {1,"Pistola de bengalas","flaregun"},{1,"Pistola eléctrica","stungun"},
    {2,"Micro subfusil","microsmg"},{2,"Subfusil","smg"},{2,"Subfusil de asalto","assaultsmg"},
    {2,"Ametralladora","mg"},{2,"Ametralladora de combate","combatmg"},{2,"Ametralladora Gusenberg","gusenberg"},
    {3,"Fusil de asalto","assaultrifle"},{3,"Carabina","carbinerifle"},{3,"Fusil avanzado","advancedrifle"},
    {3,"Carabina especial","specialcarbine"},{3,"Fusil bullpup","bullpuprifle"},
    {4,"Escopeta de corredera","pumpshotgun"},{4,"Escopeta recortada","sawnoffshotgun"},
    {4,"Escopeta de asalto","assaultshotgun"},{4,"Escopeta bullpup","bullpupshotgun"},{4,"Mosquete","musket"},
    {5,"Fusil de francotirador","sniperrifle"},{5,"Francotirador pesado","heavysniper"},{5,"Fusil de tirador","marksmanrifle"},
    {6,"Lanzagranadas","grenadelauncher"},{6,"Lanzacohetes","rpg"},{6,"Minigun","minigun"},
    {6,"Cañón electromagnético","railgun"},{6,"Lanzador teledirigido","hominglauncher"},
    {7,"Granada","grenade"},{7,"Bomba adhesiva","stickybomb"},{7,"Gas lacrimógeno","smokegrenade"},
    {7,"Cóctel molotov","molotov"},{7,"Bidón de gasolina","petrolcan"},{7,"Extintor","fireextinguisher"},
    {7,"Mina de proximidad","proxmine"},{7,"Bola de nieve","snowball"},{7,"Pelota","ball"},
};
enum { ARM_COUNT = sizeof arms / sizeof *arms, GROUP_COUNT = sizeof weapon_groups / sizeof *weapon_groups };
static struct {
    bool no_police, police_applied, signals, interactive, explosive, fire, infinite, rapid;
    bool door_holding, door_used;
    uint32_t wanted_max, police_player, ammo_ped, signal_car, door_car, door_at, last_shot;
    uint16_t previous;
    unsigned signal, door, group, count;
    uint8_t available[ARM_COUNT];
} gameplay;

static uint32_t arm_hash(unsigned i)
{
    char name[40] = "weapon_";
    const char *model = arms[i].model;
    unsigned offset = 7;
    while (*model && offset < sizeof name - 1) name[offset++] = *model++;
    name[offset] = 0;
    return model_hash(name);
}

static void arms_filter(unsigned group)
{
    gameplay.count = 0;
    gameplay.group = group;
    for (unsigned i = 0; i < ARM_COUNT; ++i)
        if (arms[i].group == group && CALL(VALID_WEAPON, arm_hash(i)))
            gameplay.available[gameplay.count++] = i;
}

static void grant_weapon(uint32_t ped, unsigned index)
{
    uint32_t weapon = arm_hash(index);
    if (ped && CALL(VALID_WEAPON, weapon)) CALL(GIVE_WEAPON, ped, weapon, 250, 0, 0);
}

static void police_tick(void)
{
    if (!gameplay.no_police && !gameplay.police_applied) return;
    uint32_t player = CALL0(PLAYER_ID);
    if (gameplay.police_applied && (!gameplay.no_police || gameplay.police_player != player)) {
        CALL(POLICE_IGNORE, gameplay.police_player, 0);
        CALL(WANTED_MAX, gameplay.wanted_max);
        gameplay.police_applied = false;
    }
    if (!gameplay.no_police) return;
    if (!gameplay.police_applied) {
        gameplay.wanted_max = CALL0(GET_WANTED_MAX);
        gameplay.police_player = player;
        gameplay.police_applied = true;
    }
    CALL(WANTED_MAX, 0);
    CALL(POLICE_IGNORE, player, 1);
    CALL(CLEAR_WANTED, player);
}

static void vector_at(uint32_t native, uint32_t entity, uint32_t arg, uint32_t pos[4])
{
    invoke_with_result(native, (uint32_t[]){entity, arg}, 2, pos);
}

static int fixed_value(uint32_t raw)
{
    int shift = (int)((raw >> 23) & 255) - 146;
    if (shift < -23 || shift > 0) return 0;
    int value = (int)(((raw & 0x7fffff) | 0x800000) >> -shift);
    return raw >> 31 ? -value : value;
}

static const char *const door_bones[] = {"door_dside_f","door_pside_f","door_dside_r","door_pside_r","bonnet","boot"};

static int door_bone(uint32_t car, unsigned door)
{
    if (CALL(DOOR_BROKEN, car, door)) return -1;
    return (int32_t)CALL(BONE, car, (uintptr_t)door_bones[door]);
}

static uint32_t nearest_door(uint32_t ped, unsigned *door)
{
    uint32_t here[4] = {0};
    vector_at(COORDS, ped, 0, here);
    uint32_t car = CALL(NEAR_CAR, here[0], here[1], here[2], bits(7), 0, 70);
    if (!car) return 0;
    int best = 38 * 38;
    uint32_t target = 0;
    for (unsigned i = 0; i < 6; ++i) {
        int bone = door_bone(car, i);
        if (bone < 0) continue;
        uint32_t pos[4] = {0};
        vector_at(BONE_POS, car, (uint32_t)bone, pos);
        int dist = 0;
        for (unsigned axis = 0; axis < 3; ++axis) {
            int delta = fixed_value(here[axis]) - fixed_value(pos[axis]);
            if (delta < -38 || delta > 38) { dist = 3 * best; break; }
            dist += delta * delta;
        }
        if (dist < best) { best = dist; *door = i; target = car; }
    }
    return target;
}

static void clear_signals(void)
{
    if (gameplay.signal_car && CALL(ENTITY_EXISTS, gameplay.signal_car)) {
        CALL(SIGNAL, gameplay.signal_car, 0, 0);
        CALL(SIGNAL, gameplay.signal_car, 1, 0);
    }
    gameplay.signal = gameplay.signal_car = 0;
}

static void mechanics_tick(uint32_t time, uint16_t buttons, bool active)
{
    uint16_t pressed = buttons & ~gameplay.previous;
    gameplay.previous = buttons;
    if (gameplay.signal_car && (!gameplay.signals || camello_on || gameplay.signal_car != vehicles.car))
        clear_signals();
    if (active && gameplay.signals && !camello_on && vehicles.car && (buttons & INPUT_GAMEPAD_RIGHT_SHOULDER)) {
        unsigned signal = pressed & INPUT_GAMEPAD_DPAD_LEFT ? 1 : pressed & INPUT_GAMEPAD_DPAD_RIGHT ? 2 : 0;
        if (signal) {
            unsigned next = gameplay.signal == signal ? 0 : signal;
            clear_signals();
            if (next) {
                gameplay.signal = next;
                gameplay.signal_car = vehicles.car;
                CALL(SIGNAL, vehicles.car, next == 1, 1);
            }
        }
        CALL(DISABLE_CONTROL, 0, 85, 1);
    }
    if (!active || !gameplay.interactive || camello_on || !(buttons & INPUT_GAMEPAD_Y)) {
        gameplay.door_holding = gameplay.door_used = false;
        return;
    }
    uint32_t ped = CALL0(PLAYER_PED_ID);
    if (!ped || CALL(CURRENT_CAR, ped, 0) || gameplay.door_used) return;
    if (!gameplay.door_holding) {
        gameplay.door_holding = true;
        gameplay.door_at = time;
        gameplay.door_car = nearest_door(ped, &gameplay.door);
    }
    if (!gameplay.door_car) return;
    CALL(DISABLE_CONTROL, 0, 23, 1);
    if (time - gameplay.door_at < 500) return;
    unsigned door = 0;
    uint32_t car = nearest_door(ped, &door);
    if (car == gameplay.door_car && door == gameplay.door) {
        if (CALL(DOOR_ANGLE, car, door) > bits(.1f)) CALL(DOOR_CLOSE, car, door, 0);
        else CALL(DOOR_OPEN, car, door, 0, 0);
    }
    gameplay.door_used = true;
}

static int sine(int degrees)
{
    static const int16_t quarter[] = {
        0, 18, 36, 54, 71, 89, 107, 125, 143, 160, 178, 195, 213,
        230, 248, 265, 282, 299, 316, 333, 350, 367, 384, 400, 416, 433,
        449, 465, 481, 496, 512, 527, 543, 558, 573, 587, 602, 616, 630,
        644, 658, 672, 685, 698, 711, 724, 737, 749, 761, 773, 784, 796,
        807, 818, 828, 839, 849, 859, 868, 878, 887, 896, 904, 912, 920,
        928, 935, 943, 949, 956, 962, 968, 974, 979, 984, 989, 994, 998,
        1002, 1005, 1008, 1011, 1014, 1016, 1018, 1020, 1022, 1023, 1023, 1024, 1024,
    };
    int angle = (degrees % 360 + 360) % 360;
    bool negative = angle >= 180;
    if (negative) angle -= 180;
    int result = quarter[angle > 90 ? 180 - angle : angle];
    return negative ? -result : result;
}

static uint32_t coordinate_bits(int value)
{
    return value < 0 ? ratio_bits((unsigned)-value, 16) | UINT32_C(0x80000000) :
                       ratio_bits((unsigned)value, 16);
}

static void rapid_tick(uint32_t time, uint32_t ped, bool enabled)
{
    if (!enabled || !gameplay.rapid || (int32_t)(time - gameplay.last_shot) < 0) return;
    uint32_t car = CALL(CURRENT_CAR, ped, 0);
    uint32_t weapon = 0, start[4] = {0}, end[4] = {0};
    if (car) {
        if ((!CALL(CONTROL_DOWN, 0, 114) && !CALL(CONTROL_DOWN, 0, 69)) ||
            !CALL(VEHICLE_WEAPON, ped, (uintptr_t)&weapon) || !weapon) return;
        invoke_with_result(LOCAL_OFFSET, (uint32_t[]){car, 0, bits(7), 0}, 4, start);
        invoke_with_result(LOCAL_OFFSET, (uint32_t[]){car, 0, bits(230), 0}, 4, end);
    } else {
        if (!CALL(CONTROL_DOWN, 0, 24) || !CALL(CONTROL_DOWN, 0, 25)) return;
        weapon = CALL(SELECTED_WEAPON, ped);
        bool supported = false;
        for (unsigned i = 0; i < ARM_COUNT; ++i)
            if (arms[i].group > 0 && arms[i].group < 7 && arm_hash(i) == weapon) {
                supported = true;
                break;
            }
        if (!supported) return;
        uint32_t angles[4] = {0}, camera[4] = {0};
        invoke_with_result(CAM_ROT, (uint32_t[]){2}, 1, angles);
        invoke_with_result(CAM_POS, NULL, 0, camera);
        int pitch = fixed_value(angles[0]) / 16, yaw = fixed_value(angles[2]) / 16;
        int direction[] = {
            -sine(yaw) * sine(pitch + 90) / 1024,
             sine(yaw + 90) * sine(pitch + 90) / 1024,
             sine(pitch)
        };
        for (unsigned i = 0; i < 3; ++i) {
            int origin = fixed_value(camera[i]);
            start[i] = coordinate_bits(origin + direction[i] * 3 / 64);
            end[i] = coordinate_bits(origin + direction[i] * 230 / 64);
        }
    }
    CALL(PROJECTILE, start[0], start[1], start[2], end[0], end[1], end[2],
         35, 1, weapon, ped, 1, 0, bits(-1));
    gameplay.last_shot = time + (car ? 160 : 100);
}

static void ammo_tick(uint32_t time, bool firing_enabled)
{
    if (!gameplay.ammo_ped && !gameplay.infinite && !gameplay.explosive &&
        !gameplay.fire && !gameplay.rapid) return;
    uint32_t ped = CALL0(PLAYER_PED_ID);
    if (gameplay.ammo_ped && (!gameplay.infinite || gameplay.ammo_ped != ped)) {
        if (CALL(ENTITY_EXISTS, gameplay.ammo_ped)) CALL(INFINITE_CLIP, gameplay.ammo_ped, 0);
        gameplay.ammo_ped = 0;
    }
    if (!ped) return;
    if (gameplay.infinite && gameplay.ammo_ped != ped) {
        CALL(INFINITE_CLIP, ped, 1);
        gameplay.ammo_ped = ped;
    }
    if (gameplay.explosive) CALL(EXPLOSIVE, CALL0(PLAYER_ID));
    if (gameplay.fire) CALL(FIRE_AMMO, CALL0(PLAYER_ID));
    rapid_tick(time, ped, firing_enabled);
}
