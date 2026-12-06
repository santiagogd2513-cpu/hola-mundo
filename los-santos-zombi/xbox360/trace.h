#ifndef LSZ_TRACE_H
#define LSZ_TRACE_H

#include <stdbool.h>
#include <stdint.h>

/*
 * Registro ampliado (V2.26). Para encontrar dónde se cae el juego:
 * - cada evento (botones, palanca, subir/bajar del vehículo, acciones del mod) se anota siempre;
 * - durante una «ventana» (los primeros 90 s del brote y 5 s después de tocar el mando o cambiar de vehículo)
 *   se anota además cada paso del bucle del mod. Si el juego se cae, la última línea dice en qué paso estaba.
 * Cada línea lleva el tiempo del juego en ms y un número de orden.
 */

/* Pone el tiempo actual del juego (al principio de cada fotograma del mod). [full] = fotograma completo (cada 100 ms):
 * los pasos solo se anotan en esos, no en todos. [outbreak] = el brote ya empezó: solo entonces el mando abre ventanas. */
void lsz_trace_time(uint32_t time, bool full, bool outbreak);
/* Abre una ventana de pasos detallados durante [ms]. */
void lsz_trace_window(uint32_t ms);
/* true si ahora se anotan los pasos. */
bool lsz_trace_detail(void);
/* Anota un paso, solo dentro de la ventana. */
void lsz_trace_step(const char *where);
/* Anota un evento siempre (formato tipo printf). */
void lsz_trace_event(const char *format, ...) __attribute__((format(printf, 1, 2)));
/* Mira el estado del mando y del jugador y anota los cambios. [buttons] y [stick] vienen del mando. */
void lsz_trace_input(uint16_t buttons, int16_t lx, int16_t ly, bool controller);
void lsz_trace_player(uint32_t player, uint32_t model, bool in_vehicle, bool on_foot);

#define LSZ_STEP(name) lsz_trace_step(name)

#endif
