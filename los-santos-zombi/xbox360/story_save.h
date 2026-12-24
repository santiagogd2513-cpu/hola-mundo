#ifndef LSZ_STORY_SAVE_H
#define LSZ_STORY_SAVE_H

#include <stdbool.h>
#include <stdint.h>

/* V2.53: el avance de la historia se guarda DENTRO de la partida de GTA, en la estadística del modo historia
 * CITIES_PASSED («ciudades desbloqueadas», sobrante de otro diseño: GTA V tiene una sola ciudad). El ejecutable
 * de TU0 solo la toca en una rutina que la sube a un número pequeño, así que guardamos un número positivo y
 * grande con nuestra marca en los bits altos:
 *
 *   bit 31      siempre 0 (positivo)
 *   bits 24-30  marca 0x5A ('Z')
 *   bits 12-23  avance (LSZ_STORY_*)
 *   bits 0-11   número del apocalipsis (1-4095), distinto en cada partida nueva
 *
 * Si se carga otra partida, GTA carga su propia estadística: el mod ve el avance de esa partida. */
#define LSZ_STORY_STAT UINT32_C(0xF82F73AD)  // joaat("CITIES_PASSED")
#define LSZ_STORY_MARK UINT32_C(0x5A)

enum {
    LSZ_STORY_STARTED = 1u << 12,   // el brote de Sandy Shores ya empezó
    LSZ_STORY_TREVOR = 1u << 13,    // huida de Trevor terminada
    LSZ_STORY_FRANKLIN = 1u << 14,  // huida de Franklin terminada
    LSZ_STORY_MICHAEL = 1u << 15,   // huida de Michael terminada
    LSZ_STORY_MEET = 1u << 16,      // encuentro en Paleto Bay
    LSZ_STORY_SHOWCASE = 1u << 17,  // «Cómo quedó todo»
    LSZ_STORY_LEFT_TRACEY = 1u << 18,
    LSZ_STORY_FLAGS = 0x7Fu << 12
};

static inline bool lsz_story_valid(uint32_t value)
{
    return (value >> 24) == LSZ_STORY_MARK && (value & 0xFFFu) && (value & LSZ_STORY_STARTED);
}

static inline uint32_t lsz_story_id(uint32_t value) { return value & 0xFFFu; }
static inline uint32_t lsz_story_flags(uint32_t value) { return value & LSZ_STORY_FLAGS; }

static inline uint32_t lsz_story_make(uint32_t id, uint32_t flags)
{
    return (LSZ_STORY_MARK << 24) | (flags & LSZ_STORY_FLAGS) | LSZ_STORY_STARTED | (id & 0xFFFu);
}

/* Número de apocalipsis nuevo (1-4095) a partir del reloj del juego. */
static inline uint32_t lsz_story_new_id(uint32_t seed)
{
    seed ^= seed >> 16;
    seed *= UINT32_C(0x7feb352d);
    seed ^= seed >> 15;
    return seed % 4095u + 1u;
}

#endif
