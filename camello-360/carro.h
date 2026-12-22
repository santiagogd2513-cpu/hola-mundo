/*
 * Camello 360 V1.3/V1.4: el carro (cualquier vehículo).
 *
 * Manejando:
 *   - RB + izquierda / derecha: direccional izquierda / derecha (otra vez la misma: se apaga). Mientras RB está
 *     sostenido el juego no recibe la radio, el celular ni el cambio de personaje de la cruceta.
 *   - RB + abajo / arriba: baja / sube la ventana del conductor.
 *   - B sostenida 0,4 s: menú rojo de interacción (puertas y ventanas).
 *   - Y sostenida al bajarte: el motor se queda prendido (Y tocada: se apaga como siempre).
 * A pie, junto a la puerta de un carro (el «carro interactivo» de Aether, arreglado):
 *   - Y tocada: te subes, como siempre.
 *   - Y sostenida 0,5 s: solo abre (o cierra) esa puerta; ya NO se sube. Para eso el botón de subirse del juego
 *     queda apagado mientras estás junto a una puerta, y la subida la pide Camello cuando sueltas Y rápido.
 */

enum {
    CX_B_HOLD_MS = 400, CX_Y_HOLD_MS = 400, CX_DOOR_HOLD_MS = 500, CX_PARK_MS = 3000, CX_EXIT_WATCH_MS = 2500,
    CX_DOORS = 7, CX_WINDOWS = 4,
    CX_ROW_ALL_DOORS = 0, CX_ROW_DOOR = 1, CX_ROW_WIN_DOWN = CX_ROW_DOOR + CX_DOORS, CX_ROW_WIN_UP,
    CX_ROW_WINDOW, CX_ROW_GPS = CX_ROW_WINDOW + CX_WINDOWS,  // V1.4: GPS hablado sí/no
    CX_ROW_METRO,                                            // V1.6: el metro
    CX_ROW_METRO_PHYSICS,                                    // V1.9: físicas del juego para el metro
    CX_ROW_FUEL,                                             // V1.7: ruta a la gasolinera más cercana
    CX_ROW_CARGA,                                            // V1.16: el tren de carga
    CX_ROWS,
};

/* Controles del juego (los mismos números de Aether y Los Santos Zombi). */
enum {
    CTL_CHARACTER_WHEEL = 19, CTL_ENTER = 23, CTL_PHONE = 27, CTL_CIN_CAM = 80, CTL_NEXT_RADIO = 81,
    CTL_PREV_RADIO = 82, CTL_RADIO_WHEEL = 85,
};

static struct {
    bool open, wait_release;
    uint8_t row;
    uint32_t menu_car;
    // direccionales y ventanas
    uint8_t signal;            // 0 nada, 1 izquierda, 2 derecha
    uint32_t signal_car, window_car;
    uint8_t windows_down;      // un bit por ventana (el juego no dice si está abajo)
    // B sostenida
    uint32_t b_since;
    bool b_other;
    // Y al bajarse
    uint32_t last_car, y_since, exit_car, exit_at, parked_car, parked_until, kept_car;
    // carro interactivo
    uint32_t near_car, near_check, foot_since, foot_car;
    uint8_t near_door, foot_door;
    bool foot_used;
} cx;

static const char *const cx_door_names[CX_DOORS] = {
    "Puerta 0: conductor", "Puerta 1: copiloto", "Puerta 2: atrás izquierda", "Puerta 3: atrás derecha",
    "Puerta 4: capó", "Puerta 5: baúl", "Puerta 6: extra",
};
static const char *const cx_window_names[CX_WINDOWS] = {
    "Ventana del conductor", "Ventana del copiloto", "Ventana atrás izquierda", "Ventana atrás derecha",
};
static const char *const cx_door_bones[6] = {
    "door_dside_f", "door_pside_f", "door_dside_r", "door_pside_r", "bonnet", "boot",
};

static void cx_clear_signal(void)
{
    if (cx.signal_car && CALL(CN_EXISTS, cx.signal_car)) {
        CALL(CN_SIGNAL, cx.signal_car, 0, 0);
        CALL(CN_SIGNAL, cx.signal_car, 1, 0);
    }
    cx.signal = 0;
    cx.signal_car = 0;
}

static void cx_close_menu(void)
{
    cx.open = false;
    cx.wait_release = false;
    cx.b_since = 0;
}

static void cx_pause(void)
{
    cx_close_menu();
    cx.foot_since = 0;
    cx.near_car = 0;
}

static void cx_reset(void)
{
    for (unsigned i = 0; i < sizeof cx; ++i) ((unsigned char *)&cx)[i] = 0;
}

static bool cx_door_open(uint32_t car, unsigned door)
{
    return CALL(CN_DOOR_ANGLE, car, door) > bits(.1f);  // float positivo: se compara como entero
}

static void cx_toggle_door(uint32_t car, unsigned door)
{
    if (cx_door_open(car, door)) CALL(CN_DOOR_SHUT, car, door, 0);
    else CALL(CN_DOOR_OPEN, car, door, 0, 0);
}

static void cx_window(uint32_t car, unsigned window, bool down)
{
    if (cx.window_car != car) {
        cx.window_car = car;
        cx.windows_down = 0;
    }
    if (down) {
        CALL(CN_WINDOW_DOWN, car, window);
        cx.windows_down |= (uint8_t)(1u << window);
    } else {
        CALL(CN_WINDOW_UP, car, window);
        cx.windows_down &= (uint8_t)~(1u << window);
    }
}

static bool cx_window_is_down(uint32_t car, unsigned window)
{
    return cx.window_car == car && (cx.windows_down >> window & 1u);
}

/* ---------------------------------------------------------------- manejando */

static void cx_drive(uint32_t time, uint32_t car, uint16_t buttons, uint16_t pressed)
{
    if (!(buttons & INPUT_GAMEPAD_RIGHT_SHOULDER)) return;
    // RB sostenido: la cruceta es de Camello (ni radio, ni celular, ni cambio de personaje).
    CALL(CN_DISABLE_CONTROL, 0, CTL_NEXT_RADIO, 1);
    CALL(CN_DISABLE_CONTROL, 0, CTL_PREV_RADIO, 1);
    CALL(CN_DISABLE_CONTROL, 0, CTL_RADIO_WHEEL, 1);
    CALL(CN_DISABLE_CONTROL, 0, CTL_PHONE, 1);
    CALL(CN_DISABLE_CONTROL, 0, CTL_CHARACTER_WHEEL, 1);
    const unsigned signal = pressed & INPUT_GAMEPAD_DPAD_LEFT ? 1u : pressed & INPUT_GAMEPAD_DPAD_RIGHT ? 2u : 0u;
    if (signal) {
        const unsigned next = cx.signal == signal && cx.signal_car == car ? 0u : signal;
        cx_clear_signal();
        if (next) {
            cx.signal = (uint8_t)next;
            cx.signal_car = car;
            CALL(CN_SIGNAL, car, next == 1, 1);  // 1 = izquierda, 0 = derecha
        }
    }
    if (pressed & INPUT_GAMEPAD_DPAD_DOWN) {
        cx_window(car, 0, true);
        job_help("Ventana abajo.");
    } else if (pressed & INPUT_GAMEPAD_DPAD_UP) {
        cx_window(car, 0, false);
        job_help("Ventana arriba.");
    }
    (void)time;
}

/* B sostenida (sin otros botones): abre el menú rojo. Devuelve true si lo acaba de abrir. */
static bool cx_b_hold(uint32_t time, uint32_t car, uint16_t buttons)
{
    if (!(buttons & INPUT_GAMEPAD_B)) {
        cx.b_since = 0;
        return false;
    }
    if (!cx.b_since) {
        cx.b_since = time ? time : 1;
        cx.b_other = false;
    }
    if (buttons & ~INPUT_GAMEPAD_B) cx.b_other = true;
    if (cx.b_other || time - cx.b_since < CX_B_HOLD_MS) return false;
    cx.open = true;
    cx.wait_release = true;  // la B que lo abrió no lo cierra
    cx.row = 0;
    cx.menu_car = car;
    cx.b_since = 0;
    return true;
}

/* Y al bajarse: sostenida = el motor sigue prendido. */
static void cx_exit_engine(uint32_t time, uint32_t car, bool driver, uint16_t buttons, uint16_t pressed)
{
    if (car && driver) {
        if (car != cx.last_car && car == cx.kept_car) {
            // Se volvió a subir: el carro vuelve a apagarse normal al bajarse (si no sostiene Y otra vez).
            CALL(CN_KEEP_ENGINE, car, 0);
            cx.kept_car = 0;
        }
        if (car == cx.parked_car) cx.parked_car = 0;
        if (pressed & INPUT_GAMEPAD_Y) cx.y_since = time ? time : 1;
        if (!(buttons & INPUT_GAMEPAD_Y)) cx.y_since = 0;
        cx.last_car = car;
        cx.exit_car = 0;
        return;
    }
    if (cx.last_car) {
        // Se acaba de bajar (o lo bajaron): se mira si sigue con Y sostenida.
        if (cx.y_since && CALL(CN_EXISTS, cx.last_car)) {
            cx.exit_car = cx.last_car;
            cx.exit_at = time;
        }
        cx.last_car = 0;
    }
    if (cx.exit_car) {
        if (!(buttons & INPUT_GAMEPAD_Y) || time - cx.exit_at > CX_EXIT_WATCH_MS) {
            cx.exit_car = 0;  // Y tocada: el juego lo apaga como siempre
            cx.y_since = 0;
        } else if (time - cx.y_since >= CX_Y_HOLD_MS) {
            CALL(CN_KEEP_ENGINE, cx.exit_car, 1);
            cx.kept_car = cx.exit_car;
            cx.parked_car = cx.exit_car;
            cx.parked_until = time + CX_PARK_MS;
            cx.exit_car = 0;
            cx.y_since = 0;
            job_help("Motor prendido: el carro te espera.");
        }
    }
    if (cx.parked_car) {
        // El juego apaga el motor al salir: unos segundos se vuelve a prender (como «Motor y luces al bajarte»).
        if ((int32_t)(cx.parked_until - time) > 0 && CALL(CN_EXISTS, cx.parked_car)) CALL(CN_ENGINE_ON, cx.parked_car, 1, 1);
        else cx.parked_car = 0;
    }
}

/* ---------------------------------------------------------------- a pie: carro interactivo */

static uint32_t cx_nearest_door(uint32_t ped, uint8_t *door)
{
    uint32_t here[3];
    fuel_position(ped, here);
    const uint32_t car = CALL(CN_NEAR_CAR, here[0], here[1], here[2], bits(7.0f), 0, 70);
    if (!car || pas_owns(car)) return 0;  // V1.8: el SITP de pasajero tiene su propia Y (pasajero.h)
    int32_t best = 38 * 38;  // 2,4 m (en dieciseisavos)
    uint32_t target = 0;
    for (unsigned i = 0; i < 6; ++i) {
        if (CALL(CN_DOOR_BROKEN, car, i)) continue;
        const int32_t bone = (int32_t)CALL(DN_BONE_INDEX, car, (uintptr_t)cx_door_bones[i]);
        if (bone < 0) continue;
        const DamageVec pos = DVEC(DN_BONE_POSITION, car, (uint32_t)bone);
        const uint32_t at[3] = {pos.x, pos.y, pos.z};
        int32_t dist = 0;
        for (unsigned axis = 0; axis < 3; ++axis) {
            const int32_t delta = fuel_fixed(here[axis]) - fuel_fixed(at[axis]);
            if (delta < -38 || delta > 38) {
                dist = 3 * best;
                break;
            }
            dist += delta * delta;
        }
        if (dist < best) {
            best = dist;
            *door = (uint8_t)i;
            target = car;
        }
    }
    return target;
}

static void cx_foot(uint32_t time, uint32_t ped, uint16_t buttons, uint16_t pressed)
{
    // Cada 0,15 s: ¿hay una puerta al lado? (mientras se sostiene Y se sigue con la del principio)
    if (!cx.foot_since && (int32_t)(time - cx.near_check) >= 0) {
        cx.near_check = time + 150;
        uint8_t door = 0;
        cx.near_car = cx_nearest_door(ped, &door);
        cx.near_door = door;
    }
    if (!cx.near_car && !cx.foot_since) return;
    // Junto a una puerta, Y es de Camello: el juego no sube a nadie por su cuenta.
    CALL(CN_DISABLE_CONTROL, 0, CTL_ENTER, 1);
    if (pressed & INPUT_GAMEPAD_Y) {
        cx.foot_since = time ? time : 1;
        cx.foot_car = cx.near_car;
        cx.foot_door = cx.near_door;
        cx.foot_used = false;
    }
    if (!cx.foot_since) return;
    if (buttons & INPUT_GAMEPAD_Y) {
        if (!cx.foot_used && time - cx.foot_since >= CX_DOOR_HOLD_MS) {
            cx.foot_used = true;
            uint8_t door = 0;
            if (cx.foot_car && cx_nearest_door(ped, &door) == cx.foot_car && door == cx.foot_door)
                cx_toggle_door(cx.foot_car, door);
        }
        return;
    }
    // Soltó Y: si fue un toque, a subirse (de conductor, como el juego).
    if (!cx.foot_used && cx.foot_car && CALL(CN_EXISTS, cx.foot_car))
        CALL(CN_ENTER_CAR, ped, cx.foot_car, 10000, UINT32_MAX, bits(2.0f), 1, 0);
    cx.foot_since = 0;
    cx.near_check = time + 600;  // que no tape la subida mientras camina hacia la puerta
    cx.near_car = 0;
}

/* ---------------------------------------------------------------- el menú rojo */

/* V1.7: punto en el mapa (ruta morada del juego, y el GPS hablado la sigue) en la gasolinera más cercana. */
static void cx_nearest_fuel(void)
{
    uint32_t at[3];
    fuel_position(CALL0(PLAYER_PED_ID), at);
    const int32_t x = fuel_fixed(at[0]) / 16, y = fuel_fixed(at[1]) / 16;
    unsigned best = 0;
    uint32_t best_d = UINT32_MAX;
    for (unsigned i = 0; i < FUEL_STATIONS; ++i) {
        const int32_t dx = x - fuel_stations[i][0], dy = y - fuel_stations[i][1];
        if (dx < -20000 || dx > 20000 || dy < -20000 || dy > 20000) continue;
        const uint32_t d = (uint32_t)(dx * dx) + (uint32_t)(dy * dy);
        if (d < best_d) { best_d = d; best = i; }
    }
    CALL(CN_SET_WAYPOINT, fuel_int_f(fuel_stations[best][0]), fuel_int_f(fuel_stations[best][1]));
    static char text[64];
    unsigned n = 0;
    job_append(text, &n, sizeof text, "Ruta a la gasolinera más cercana: ");
    job_append_km(text, &n, sizeof text, job_isqrt(best_d));
    job_help(text);
}

static void cx_menu_input(uint32_t time, uint16_t buttons, uint16_t pressed, uint32_t car)
{
    if (cx.wait_release) {
        if (!(buttons & INPUT_GAMEPAD_B)) cx.wait_release = false;
        pressed &= (uint16_t)~INPUT_GAMEPAD_B;
    }
    if (!car || car != cx.menu_car || (pressed & INPUT_GAMEPAD_B)) {
        cx_close_menu();
        return;
    }
    if (pressed & INPUT_GAMEPAD_DPAD_UP) cx.row = (uint8_t)(cx.row ? cx.row - 1u : CX_ROWS - 1u);
    if (pressed & INPUT_GAMEPAD_DPAD_DOWN) cx.row = (uint8_t)((cx.row + 1u) % CX_ROWS);
    if (!(pressed & INPUT_GAMEPAD_A)) return;
    const unsigned r = cx.row;
    if (r == CX_ROW_ALL_DOORS) {
        bool any = false;
        for (unsigned d = 0; d < CX_DOORS; ++d) any = any || cx_door_open(car, d);
        if (any) CALL(CN_DOORS_SHUT, car, 0);
        else for (unsigned d = 0; d < CX_DOORS; ++d) CALL(CN_DOOR_OPEN, car, d, 0, 0);
    } else if (r < CX_ROW_WIN_DOWN) {
        cx_toggle_door(car, r - CX_ROW_DOOR);
    } else if (r == CX_ROW_WIN_DOWN || r == CX_ROW_WIN_UP) {
        for (unsigned w = 0; w < CX_WINDOWS; ++w) cx_window(car, w, r == CX_ROW_WIN_DOWN);
    } else if (r == CX_ROW_GPS) {
        gps_toggle();
    } else if (r == CX_ROW_METRO) {
        cx_close_menu();
        metro_toggle(time);
    } else if (r == CX_ROW_METRO_PHYSICS) {
        metro_physics_toggle();
    } else if (r == CX_ROW_FUEL) {
        cx_close_menu();
        cx_nearest_fuel();
    } else if (r == CX_ROW_CARGA) {
        cx_close_menu();
        cg_menu_open();
    } else {
        const unsigned w = r - CX_ROW_WINDOW;
        cx_window(car, w, !cx_window_is_down(car, w));
    }
}

static const char *cx_row_name(unsigned r)
{
    if (r == CX_ROW_ALL_DOORS) return "Abrir / cerrar todas las puertas";
    if (r < CX_ROW_WIN_DOWN) return cx_door_names[r - CX_ROW_DOOR];
    if (r == CX_ROW_WIN_DOWN) return "Bajar todas las ventanas";
    if (r == CX_ROW_WIN_UP) return "Subir todas las ventanas";
    if (r == CX_ROW_GPS) return "GPS hablado";
    if (r == CX_ROW_METRO) return metro_alive() ? "Metro: borrarlo" : "Metro";
    if (r == CX_ROW_METRO_PHYSICS) return "Metro: físicas del juego";
    if (r == CX_ROW_FUEL) return "Gasolinera más cercana";
    if (r == CX_ROW_CARGA) return "Tren de carga";
    return cx_window_names[r - CX_ROW_WINDOW];
}

static void cx_draw_menu(uint32_t time, uint32_t car)
{
    const unsigned visible = 6, start = cx.row >= 6 ? cx.row - 5u : 0u;
    // Igual que el azul, pero rojo: así se distinguen.
    job_box(bits(.13f), bits(.120f), bits(.24f), bits(.080f), 0, 0, 0, 255);
    job_box(bits(.13f), bits(.405f), bits(.24f), bits(.490f), 0, 0, 0, 220);
    job_text(bits(.018f), bits(.090f), bits(.53f), "CAMELLO 360", 255, 236, 236);
    job_text(bits(.018f), bits(.168f), bits(.36f), "Interacción", 255, 96, 96);
    static const float text_y[] = {.212f, .244f, .276f, .308f, .340f, .372f};
    static const float band_y[] = {.228f, .260f, .292f, .324f, .356f, .388f};
    // La fila elegida late entre rojo y rosa (el degradado de Aether, pero en rojo).
    const unsigned phase = time % 1200u, k = phase < 600u ? phase : 1200u - phase;
    for (unsigned i = 0; i < visible; ++i) {
        const unsigned r = start + i;
        const uint32_t y = bits(text_y[i]);
        if (r == cx.row) {
            job_box(bits(.13f), bits(band_y[i]), bits(.236f), bits(.030f), 64, 8, 14, 255);
            job_text(bits(.018f), y, bits(.34f), cx_row_name(r), 255, 70u + k * 80u / 600u, 80u + k * 90u / 600u);
        } else {
            job_text(bits(.018f), y, bits(.34f), cx_row_name(r), 241, 230, 230);
        }
    }
    const char *state = "";
    const unsigned r = cx.row;
    if (r >= CX_ROW_DOOR && r < CX_ROW_WIN_DOWN) state = cx_door_open(car, r - CX_ROW_DOOR) ? "Ahora: abierta" : "Ahora: cerrada";
    else if (r == CX_ROW_GPS) state = gps.enabled ? "Ahora: prendido" : "Ahora: apagado";
    else if (r == CX_ROW_METRO) state = metro_alive() ? "A: borrar el metro" : "A: sacarlo en el andén más cercano";
    else if (r == CX_ROW_METRO_PHYSICS) state = metro_game_physics ? "Ahora: sí (acelera con tu handling)" : "Ahora: no";
    else if (r == CX_ROW_FUEL) state = "A: ponerle la ruta en el mapa";
    else if (r == CX_ROW_CARGA) state = cg.route_on ? "Ahora: ruta en curso" : "A: elegir una ruta de carga";
    else if (r >= CX_ROW_WINDOW && r < CX_ROW_GPS) state = cx_window_is_down(car, r - CX_ROW_WINDOW) ? "Ahora: abajo" : "Ahora: arriba";
    job_text(bits(.018f), bits(.440f), bits(.30f), state, 255, 150, 150);
    job_text(bits(.018f), bits(.600f), bits(.28f), "Arriba/abajo: elegir   A: abrir/cerrar   B: cerrar", 200, 170, 170);
}

/* ---------------------------------------------------------------- cada fotograma */

/* Devuelve true si el menú rojo está abierto (el resto del mando no debe hacer nada). */
static bool cx_frame(uint32_t time, uint32_t ped, uint32_t car, bool driver, uint16_t buttons, uint16_t pressed,
                     bool free_play)
{
    if (cx.signal_car && cx.signal_car != car) cx_clear_signal();
    if (cx.open) {
        CALL(CN_DISABLE_ALL, 0);
        cx_menu_input(time, buttons, pressed, car);
        if (cx.open) CALL(CN_DISABLE_ALL, 0);
        return cx.open;
    }
    cx_exit_engine(time, car, driver, free_play ? buttons : 0, free_play ? pressed : 0);
    if (!free_play || !ped) {
        cx.b_since = 0;
        cx.foot_since = 0;
        return false;
    }
    if (car) {
        cx.foot_since = 0;
        cx.near_car = 0;
        if (!driver) return false;
        cx_drive(time, car, buttons, pressed);
        if (cx_b_hold(time, car, buttons)) {
            CALL(CN_DISABLE_ALL, 0);
            return true;
        }
        return false;
    }
    cx.b_since = 0;
    cx_foot(time, ped, buttons, pressed);
    return false;
}
