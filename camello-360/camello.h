/*
 * Camello 360 V1.8 (plugin aparte de Dash Launch, GTA V TU0, modo historia).
 *
 * Trabajos (jobs.h) + los sistemas compartidos de Los Santos Zombi y Aether:
 *   - gasolina (shared/fuel_core.h): gasto, gasolineras con cobro y la manguera;
 *   - daño por piezas (shared/damage_core.h): mantener X en el vehículo muestra el dibujo;
 *   - el mecánico (shared/mechanic_core.h): a pie frente al auto, cruceta izquierda abre el taller.
 * Si Los Santos Zombi está cargado (su plugin vive en 0x91540000), él ya trae gasolina, daño y mecánico: Camello
 * apaga los suyos para que no vayan dobles y solo deja los trabajos.
 *
 * Botón X dentro de un bus o un camión: tocada (menos de 0,3 s) abre los trabajos; sostenida, el dibujo del daño.
 * Back sostenido 1 s: primera persona (firstperson.h).
 * El carro (carro.h): RB + cruceta (direccionales y ventana), B sostenida (menú rojo), Y sostenida al bajarse
 * (motor prendido) y el carro interactivo a pie (Y sostenida junto a una puerta: solo la abre).
 * V1.4: GPS hablado (gps.h, opción del menú rojo) y la cámara en primera persona fija al asiento mientras andas.
 * V1.5: primera persona: la cámara acompaña la cabeza con tope, trenes, y a pie ya no se ve el pelo al voltear.
 * V1.6: el metro (metro.h, fila «Metro» del menú rojo) con puertas y rutas; X en SITP/metro: tocada = puertas,
 *   sostenida = menú, más sostenida = daño; el bidón de gasolina (bidon.h).
 * V1.8: el SITP de pasajero (pasajero.h): en un paradero, Y sostenida llama el bus.
 * V1.14: multas de tránsito (multas.h) y el trabajo de guardia de seguridad (guardia.h).
 */
#ifndef CAMELLO_H
#define CAMELLO_H

#include "camello_natives.h"

#define CAMELLO_ADDRESS(name, address, hash) static const uint32_t name = address;
CAMELLO_NATIVES(CAMELLO_ADDRESS)
#undef CAMELLO_ADDRESS

static uint32_t bits(float f)
{
    union { float value; uint32_t raw; } u = { .value = f };
    return u.raw;
}

/* ---------------------------------------------------------------- sistemas compartidos */

#define FUEL_PAID 1          // se cobra del dinero de Michael, Franklin o Trevor
#define FUEL_START_ON 1
#define FUEL_FOUND_MIN 20    // los vehículos que encuentras: del 20 % al 80 %
#define FUEL_FOUND_SPAN 61

static void fuel_position(uint32_t entity, uint32_t out[3])
{
    uint32_t pos[4] = {0};
    invoke_with_result(CN_COORDS, (uint32_t[]){entity, 0}, 2, pos);
    out[0] = pos[0];
    out[1] = pos[1];
    out[2] = pos[2];
}

#include "../shared/fuel_core.h"

#define DAMAGE_LEAK(car, amount) fuel_leak(car, amount)
#define DVEC(entry, ...) ({ uint32_t damage_v_[4] = {0}; \
    invoke_with_result(entry, (uint32_t[]){__VA_ARGS__}, sizeof((uint32_t[]){__VA_ARGS__}) / sizeof(uint32_t), damage_v_); \
    (DamageVec){damage_v_[0], damage_v_[1], damage_v_[2]}; })
#include "../shared/damage_core.h"

#define MECH_TANK_EMPTY(car) fuel_set_percent(car, 0)
#include "../shared/mechanic_core.h"

enum GpsClip {
    GPS_400_DER, GPS_400_IZQ, GPS_200_DER, GPS_200_IZQ, GPS_YA_DER, GPS_YA_IZQ, GPS_MANT_DER, GPS_MANT_IZQ,
    GPS_DERECHO, GPS_VUELTA, GPS_RECALC, GPS_INICIO, GPS_DESTINO, GPS_PARADA, GPS_TERMINAL, GPS_CLIPS
};
static void gps_event(unsigned clip);  // gps.h: los trabajos avisan llegadas y comienzos
#include "jobs.h"
#include "firstperson.h"
#include "gps.h"
#include "metro.h"
#include "bidon.h"
#include "radiador.h"  // V1.10
#include "pasajero.h"  // V1.8
#include "gasolinero.h"  // V1.11
#include "atmosfera.h"  // V1.13: el clima que se mueve
#include "clima.h"  // V1.12, desde V1.13 solo el empuje
#include "guardia.h"  // V1.14
#include "multas.h"  // V1.14
#include "carga.h"  // V1.16: el tren de carga
#include "carro.h"

/* ---------------------------------------------------------------- el plugin */

enum { X_TAP_MS = 300, X_MENU_MS = 500, X_DAMAGE_MS = 1150 };

static struct {
    bool sampled, lsz, systems_paused, x_other, x_menu, x_damage;
    uint16_t buttons;
    uint32_t last_frame, x_since;
} camello;

static bool camello_signatures(bool (*exact_code)(uint32_t, uint32_t))
{
#define CHECK(name, address, hash) if (!exact_code(name, hash)) return false;
    CAMELLO_NATIVES(CHECK)
#undef CHECK
    metro_check_signatures(exact_code);  // V1.6: si no coinciden, solo se apaga el metro
    bidon_check_signatures(exact_code);  // ídem con el bidón
    pas_check_signatures(exact_code);    // V1.8: ídem con el SITP de pasajero
    gas_check_signatures(exact_code);    // V1.11: ídem con el gasolinero
    kl_check_signatures(exact_code);     // V1.12: ídem con el huracán y la arena
    at_check_signatures(exact_code);     // V1.13: ídem con el clima que se mueve
    gua_check_signatures(exact_code);    // V1.14: ídem con el guardia
    mul_check_signatures(exact_code);    // V1.14: ídem con las multas
    cg_check_signatures(exact_code);     // V1.16: ídem con el tren de carga (después del metro)
    return fuel_signatures(exact_code) && damage_signatures(exact_code) && mech_signatures(exact_code);
}

static void camello_reset(void)
{
    // Al cambiar de título los números de las entidades ya no valen: todo desde cero (byte a byte: no hay memset).
    for (unsigned i = 0; i < sizeof camello; ++i) ((unsigned char *)&camello)[i] = 0;
    job_reset();
    fp_reset();
    fuel_reset();
    damage_reset();
    mech_reset();
    cx_reset();
    gps_reset();
    metro_reset();
    bidon_reset();
    rad_reset();
    pas_reset();
    gas_reset();
    kl_reset();
    at_reset();
    gua_reset();
    mul_reset();
    cg_reset();
}

static void camello_pause_systems(void)
{
    if (camello.systems_paused) return;
    camello.systems_paused = true;
    fuel_finish(0);
    fuel.prompting = false;
    if (damage.configured) damage_release();
    if (mech.configured) mech_pause();
}

/* Muerte, pausa, cinemática o cambio de personaje: se cierra el menú; el trabajo sigue (o se pierde al morir). */
static void camello_suspend(void)
{
    job.open = false;
    metro.menu_open = false;
    cg.menu_open = false;
    camello.x_since = 0;
    cx_pause();
    gps_pause();
    fp_pause();
    at_suspend();  // V1.13
    camello_pause_systems();
}

static bool lsz_loaded(void) { return MmIsAddressValid((const void *)(uintptr_t)UINT32_C(0x91540000)) != 0; }

static void camello_frame(uint32_t time)
{
    if (camello.sampled && time == camello.last_frame) return;
    camello.sampled = true;
    camello.last_frame = time;

    INPUT_STATE state;
    const bool connected = XamInputGetState(0, 0, &state) == 0;
    const uint16_t buttons = connected ? state.gamepad.buttons : 0;
    const uint16_t pressed = buttons & ~camello.buttons;
    camello.buttons = buttons;

    const uint32_t ped = CALL0(PLAYER_PED_ID);
    uint32_t car = ped ? CALL(CN_VEHICLE_IN, ped, 0) : 0;
    const bool driver = car && CALL(CN_DRIVER, car, UINT32_MAX) == ped;
    const enum JobKind kind = driver ? job_vehicle_kind(car) : JV_NONE;

    // X dentro de bus o camión: tocada = trabajos; sostenida = dibujo del daño (se le pasa X después de 0,3 s).
    // V1.6, en el SITP (bus) y el metro: X tocada quieto = puertas; sostenida 0,5 s = menú (trabajos o rutas);
    // sostenida hasta ~1,5 s = se cierra el menú y sale el daño. El SITP andando con X tocada: trabajos, como antes.
    const bool in_metro = metro_riding(ped, car);
    const bool x_doors = in_metro || kind == JV_BUS;
    uint16_t system_buttons = buttons;
    // El menú rojo (B sostenida) y lo del carro; con el azul abierto no se mira.
    const bool any_menu = job.open || metro.menu_open || cg.menu_open;
    const bool red = !any_menu && cx_frame(time, ped, car, driver, buttons, pressed, connected);
    if (camello.x_since && x_doors && (buttons & INPUT_GAMEPAD_X) && !camello.x_other && !camello.x_damage &&
        time - camello.x_since >= X_DAMAGE_MS) {
        // Sigue sostenida con el menú abierto: se cierra y la X pasa al daño.
        job.open = false;
        metro.menu_open = false;
        camello.x_damage = true;
    }
    if (red) {
        system_buttons = 0;
        camello.x_since = 0;
    } else if (job.open || metro.menu_open || cg.menu_open) {
        system_buttons = 0;
        if (!(buttons & INPUT_GAMEPAD_X)) camello.x_since = 0;
        // La X que abrió el menú no cuenta como tecla del menú.
        const uint16_t menu_pressed = camello.x_since ? (uint16_t)(pressed & ~INPUT_GAMEPAD_X) : pressed;
        CALL(CN_DISABLE_ALL, 0);
        if (job.open) job_menu_input(time, menu_pressed, car);
        else if (metro.menu_open) metro_menu_input(time, menu_pressed);
        else cg_menu_input(time, menu_pressed, ped);
        if (job.open || metro.menu_open || cg.menu_open) CALL(CN_DISABLE_ALL, 0);
    } else if (x_doors) {
        if (buttons & INPUT_GAMEPAD_X) {
            CALL(CN_DISABLE_CONTROL, 0, 73, 1);  // en el vehículo, X es agacharse
            if (!camello.x_since) {
                camello.x_since = time ? time : 1;
                camello.x_other = false;
                camello.x_damage = false;
            }
            if (buttons & ~INPUT_GAMEPAD_X) camello.x_other = true;  // X + algo (el atajo de Aether): no es un toque
            if (!camello.x_damage) system_buttons &= (uint16_t)~INPUT_GAMEPAD_X;
            if (!camello.x_other && !camello.x_damage && !camello.x_menu && time - camello.x_since >= X_MENU_MS) {
                camello.x_menu = true;
                if (in_metro) metro_menu_open(time);
                else job_menu_open(time, kind);
                CALL(CN_DISABLE_ALL, 0);
                system_buttons = 0;
            }
        } else if (camello.x_since) {
            const bool tap = time - camello.x_since < X_MENU_MS && !camello.x_other && !camello.x_menu;
            camello.x_since = 0;
            if (tap) {
                if (in_metro) {
                    metro_x_tap(time);
                } else if (job_still(car)) {
                    bool any = false;
                    for (unsigned d = 0; d < 4; ++d) any = any || cx_door_open(car, d);
                    if (any) CALL(CN_DOORS_SHUT, car, 0);
                    else for (unsigned d = 0; d < 4; ++d) CALL(CN_DOOR_OPEN, car, d, 0, 0);
                } else {
                    job_menu_open(time, kind);
                    CALL(CN_DISABLE_ALL, 0);
                    system_buttons = 0;
                }
            }
        }
        if (!(buttons & INPUT_GAMEPAD_X)) camello.x_menu = camello.x_damage = false;
    } else if (kind != JV_NONE) {
        if (buttons & INPUT_GAMEPAD_X) {
            CALL(CN_DISABLE_CONTROL, 0, 73, 1);  // en el vehículo, X es agacharse
            if (!camello.x_since) {
                camello.x_since = time ? time : 1;
                camello.x_other = false;
            }
            if (buttons & ~INPUT_GAMEPAD_X) camello.x_other = true;  // X + algo (el atajo de Aether): no es un toque
            if (time - camello.x_since < X_TAP_MS) system_buttons &= (uint16_t)~INPUT_GAMEPAD_X;
        } else if (camello.x_since) {
            const bool tap = time - camello.x_since < X_TAP_MS && !camello.x_other;
            camello.x_since = 0;
            if (tap) {
                job_menu_open(time, kind);
                CALL(CN_DISABLE_ALL, 0);
                system_buttons = 0;
            }
        }
    } else {
        camello.x_since = 0;
        camello.x_menu = camello.x_damage = false;
    }

    camello.lsz = lsz_loaded();
    if (camello.lsz) {
        camello_pause_systems();
    } else {
        camello.systems_paused = false;
        const bool free_play = connected && !job.open && !metro.menu_open && !cg.menu_open && !red;
        fuel_frame(time, ped, free_play ? system_buttons : 0, free_play);
        // Junto a un surtidor, X es de la gasolina.
        const uint16_t pad_buttons = free_play && !fuel.prompting ? system_buttons : 0;
        damage_frame(time, ped, pad_buttons);
        MechPad pad = {0, 0, 0, 0, 0, 0, 0};
        if (pad_buttons || (free_play && !fuel.prompting)) {
            pad = (MechPad){pad_buttons, state.gamepad.left_trigger, state.gamepad.right_trigger,
                            state.gamepad.thumb_lx, state.gamepad.thumb_ly, state.gamepad.thumb_rx, state.gamepad.thumb_ry};
        }
        mech_frame(time, ped, &pad, false);
    }

    job_tick(time, ped, car);
    gps_tick(time, car, driver && !in_metro && !cg_riding(ped, car));
    bidon_tick(time, ped, car, pressed, connected && !job.open && !metro.menu_open && !cg.menu_open && !red && !camello.lsz);
    rad_tick(time, ped, car, pressed, connected && !job.open && !metro.menu_open && !cg.menu_open && !red && !camello.lsz);  // V1.10
    pas_tick(time, ped, car, buttons, pressed, connected && !job.open && !metro.menu_open && !cg.menu_open && !red);  // V1.8
    gas_tick(time, ped, car, connected ? buttons : 0, connected ? state.gamepad.right_trigger : 0,
             connected && !job.open && !metro.menu_open && !cg.menu_open && !red, camello.lsz);  // V1.11
    gua_tick(time, ped, car, connected ? buttons : 0, connected && !job.open && !metro.menu_open && !cg.menu_open && !red,
             camello.lsz);  // V1.14
    mul_tick(time, ped, car, driver, connected ? buttons : 0, connected && !job.open && !metro.menu_open && !cg.menu_open && !red,
             camello.lsz);  // V1.14
    const bool weather_on = at_tick(time, ped, camello.lsz);  // V1.13
    kl_tick(time, ped, weather_on, &at.here);
    metro_tick(time, ped, car, buttons, connected ? state.gamepad.right_trigger : 0,
               connected ? state.gamepad.left_trigger : 0, connected && !job.open && !metro.menu_open && !cg.menu_open && !red);
    cg_tick(time, ped, car, buttons, connected ? state.gamepad.right_trigger : 0, connected ? state.gamepad.left_trigger : 0,
            connected && !job.open && !metro.menu_open && !cg.menu_open && !red, camello.lsz);  // V1.16
    fp_tick(time, ped, car, buttons, connected ? state.gamepad.thumb_rx : 0, connected ? state.gamepad.thumb_ry : 0,
            connected && !job.open && !metro.menu_open && !cg.menu_open && !red);
    if (job.open) job_draw_menu(time);
    else if (metro.menu_open) metro_draw_menu(time);
    else if (cg.menu_open) cg_draw_menu(time);
    else if (red) cx_draw_menu(time, car);
    else {
        job_draw_hud(time);
        pas_draw_hud(time);  // V1.8
        gas_draw_hud(time);  // V1.11
        gua_draw_hud(time);  // V1.14
        if (AT_DEBUG) at_draw_debug(time);  // V1.13, solo en la versión prueba
    }
    mul_draw(time);  // V1.14: el flash de la fotomulta
}

#endif
