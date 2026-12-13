#ifndef LSZ_PHASE_ONE_H
#define LSZ_PHASE_ONE_H

#include <stdbool.h>
#include <stdint.h>

typedef struct { uint32_t x, y, z; } LszVector;

uint32_t lsz_native(uint32_t entry, const uint32_t *args, unsigned count);
LszVector lsz_vector_native(uint32_t entry, const uint32_t *args, unsigned count);
void lsz_show(const uint16_t *message);

#define CALL0(entry) lsz_native(entry, 0, 0)
#define CALL(entry, ...) lsz_native(entry, (uint32_t[]){__VA_ARGS__}, \
    sizeof((uint32_t[]){__VA_ARGS__}) / sizeof(uint32_t))
#define VECTOR(entry, ...) lsz_vector_native(entry, (uint32_t[]){__VA_ARGS__}, \
    sizeof((uint32_t[]){__VA_ARGS__}) / sizeof(uint32_t))

#define LSZ_GET_COORDS UINT32_C(0x82D773A0)
#define LSZ_ENTITY_AT_COORD UINT32_C(0x82D77B10)
#define LSZ_EXISTS UINT32_C(0x82D5C598)
#define LSZ_DEAD UINT32_C(0x82D77C78)
#define LSZ_PED_IN_VEHICLE UINT32_C(0x82DD12F8)
#define LSZ_PED_MODEL UINT32_C(0x82D8A300)
#define LSZ_PED_NEARBY UINT32_C(0x82DD6268)
#define LSZ_MISSION_ENTITY UINT32_C(0x82D77A50)
#define LSZ_REQUEST_MODEL UINT32_C(0x82DB5E68)
#define LSZ_MODEL_LOADED UINT32_C(0x82DB5E98)
#define LSZ_RELEASE_MODEL UINT32_C(0x82DB5EE8)
#define LSZ_WAYPOINT_OFFSET UINT32_C(0x82D77658)

static inline uint32_t lsz_float(float value)
{
    union { float real; uint32_t bits; } number = { .real = value };
    return number.bits;
}

bool lsz_phase_signatures(bool (*exact_code)(uint32_t, uint32_t));
void lsz_phase_reset(void);
void lsz_phase_begin(uint32_t time);
bool lsz_scene_cast(uint32_t *attacker, uint32_t *civilian);
void lsz_scene_release(uint32_t attacker, uint32_t civilian);
void lsz_scene_run(uint32_t attacker, uint32_t civilian);
bool lsz_scene_contact(uint32_t attacker, uint32_t civilian);
void lsz_scene_bite(uint32_t attacker, uint32_t civilian);
void lsz_scene_commit(uint32_t time, uint32_t attacker, uint32_t civilian);
void lsz_scene_transform(uint32_t time, uint32_t civilian, uint32_t ready, uint8_t *stage);
void lsz_phase_update(uint32_t time, uint32_t player, bool full_tick);
void lsz_phase_pause(void);
bool lsz_refuge_signatures(bool (*exact_code)(uint32_t, uint32_t));
void lsz_refuge_update(uint32_t time, uint32_t player, bool full_tick);
void lsz_refuge_pause(void);
void lsz_refuge_reset(void);

/* V2.40: gasolina (fuel.c, con shared/fuel_core.h). */
bool lsz_fuel_signatures(bool (*exact_code)(uint32_t, uint32_t));
void lsz_fuel_reset(void);
void lsz_fuel_pause(void);
void lsz_fuel_set(uint32_t car, unsigned percent);
bool lsz_fuel_prompting(void);
void lsz_fuel_update(uint32_t time, uint32_t player);
/* V2.57: fuga del tanque dañado, en diezmilésimas del tanque. */
void lsz_fuel_leak(uint32_t car, unsigned ten_thousandths);

/* V2.57: daño por piezas (damage.c, con shared/damage_core.h). */
bool lsz_damage_signatures(bool (*exact_code)(uint32_t, uint32_t));
void lsz_damage_reset(void);
void lsz_damage_pause(void);
void lsz_damage_update(uint32_t time, uint32_t player);
/* V2.60: el mecánico (shared/mechanic_core.h). Con una pieza en las manos (kind: 1 puerta, 2 capó, 3 baúl,
 * 4 rueda) junto a car: 0 nada que reparar, 1 aviso o minijuego en marcha (los botones son del mecánico),
 * 2 reparada (la pieza se gastó; wheel: rueda del juego cambiada o -1). */
int lsz_damage_repair(uint32_t time, uint32_t player, uint32_t car, unsigned kind, bool x_down, int *wheel);
/* Golpe a una pieza (enum DamagePart de shared/damage_core.h; 15: ventanas). */
void lsz_damage_hit(uint32_t car, unsigned part, unsigned amount);
/* true mientras el taller o un minijuego tienen el mando (refuges.c se aparta). */
bool lsz_damage_busy(void);
/* V2.60: para el mecánico. */
bool lsz_refuge_carrying(void);
bool lsz_refuge_home_near(uint32_t player);
void lsz_phase_noise(uint32_t time);
bool lsz_phase_zombie_near(uint32_t player);

/* V2.46: un zombi que persigue al jugador, a [side, back] metros del vehículo anchor (phase_one.c). */
bool lsz_phase_chaser(uint32_t time, uint32_t anchor, uint32_t player, float side, float back);
/* V2.49: convierte en zombi a un personaje que ya existe (no hace nada si ya lo es). */
bool lsz_phase_infect(uint32_t time, uint32_t ped, uint32_t player);

/* V2.63: la huida avisa cada fotograma si hay una cinemática en pantalla y si hay una huida en marcha. En las
 * cinemáticas los zombis no muerden, no pegan ni rompen vidrios, y el jugador no recibe daño; en las huidas no
 * aparece Pepito (le caía encima a Michael en el hangar). */
void lsz_phase_scene(bool cinematic, bool escape_running);

/* V2.46: «Huida de Sandy Shores» de Trevor (escape.c). */
bool lsz_escape_signatures(bool (*exact_code)(uint32_t, uint32_t));
void lsz_escape_reset(void);
void lsz_escape_pause(void);
bool lsz_escape_prompting(void);
/* V2.48: también la de Franklin; [chop] es el Chop de la ruta (puede cambiar si la misión crea uno). */
/* V2.49: y la de Michael; [family] son Amanda, Jimmy y Tracey de la ruta (Tracey puede cambiar). */
void lsz_escape_update(uint32_t time, uint32_t player, uint32_t *chop, uint32_t family[3]);
/* V2.53: avance de la historia (bits LSZ_STORY_* de story_save.h) y cómo retomarlo al cargar una partida. */
uint32_t lsz_escape_story(void);
void lsz_escape_restore(uint32_t flags);

#endif
