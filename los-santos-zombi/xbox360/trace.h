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
/* Anota los cambios del jugador (subir o bajar del vehículo, cambio de personaje). V2.62: el mando ya no se anota. */
void lsz_trace_player(uint32_t player, uint32_t model, bool in_vehicle, bool on_foot);

/* V2.62: el registro del mod. lsz_log guarda la línea en memoria (no toca el disco); lsz_log_flush, desde el hilo
 * del plugin, escribe lo guardado en LosSantosZombi-V1.log. lsz_log_start, al cargar el plugin, antes de todo. */
void lsz_log_start(void);
void lsz_log(const char *format, ...) __attribute__((format(printf, 1, 2)));
void lsz_log_flush(void);

#define LSZ_STEP(name) lsz_trace_step(name)

#endif
