#ifndef LSZ_EFFECTS_MIX_H
#define LSZ_EFFECTS_MIX_H

/* V2.62: el mezclador de efectos. Sonidos cortos (gritos, gruñidos...) cargados en memoria, a 24000 Hz mono de
 * 16 bits, que suenan encima de la canción y entre ellos. Solo enteros (el plugin no usa coma flotante).
 *
 * Hilos: el juego pide sonidos (lsz_fx_request, un solo hilo) y el mezclador de audio los saca de la cola y los
 * mezcla (lsz_fx_mix, otro hilo). La cola es de un productor y un consumidor, sin bloqueos. Los sonidos se cargan
 * una vez y no se tocan más: `ready` se publica al final. */

#include <stdbool.h>
#include <stdint.h>

enum {
    LSZ_FX_VOICES = 8,      // sonidos a la vez como mucho
    LSZ_FX_QUEUE = 16,      // pedidos pendientes (si se llena, se descartan los nuevos)
    LSZ_FX_MAX_SOUNDS = 16,
};

/* Grupos: cada uno tiene un tope de sonidos a la vez, para que veinte zombis no gruñan juntos. */
enum { LSZ_FX_GROUP_GROWL, LSZ_FX_GROUP_SCREAM, LSZ_FX_GROUP_ATTACK, LSZ_FX_GROUP_DEATH, LSZ_FX_GROUPS };
static const uint8_t lsz_fx_group_limit[LSZ_FX_GROUPS] = { 2, 1, 2, 2 };

typedef struct {
    const int16_t *data;    // muestras a 24000 Hz
    uint32_t length;        // en muestras
    uint8_t group;
    bool ready;
} LszFxSound;

typedef struct {
    const int16_t *data;
    uint32_t length;
    uint32_t pos;           // en medias muestras (salida a 48000 Hz)
    uint16_t volume;        // 0..256
    uint8_t group;
    bool active;
} LszFxVoice;

typedef struct {
    uint16_t sound, volume;
} LszFxRequest;

typedef struct {
    LszFxSound sounds[LSZ_FX_MAX_SOUNDS];
    LszFxVoice voices[LSZ_FX_VOICES];
    LszFxRequest queue[LSZ_FX_QUEUE];
    uint32_t head, tail;    // head lo escribe el juego, tail el mezclador
    uint32_t dropped;       // pedidos descartados (para el log)
} LszFxMixer;

static inline bool lsz_fx_ready(const LszFxMixer *mixer, unsigned sound)
{
    return sound < LSZ_FX_MAX_SOUNDS && __atomic_load_n(&mixer->sounds[sound].ready, __ATOMIC_ACQUIRE);
}

/* Lo llama el juego. false si el sonido no está cargado (así el que llama puede usar otro sonido). */
static inline bool lsz_fx_request(LszFxMixer *mixer, unsigned sound, unsigned volume)
{
    if (!lsz_fx_ready(mixer, sound) || !volume) return false;
    const uint32_t head = __atomic_load_n(&mixer->head, __ATOMIC_RELAXED);
    const uint32_t tail = __atomic_load_n(&mixer->tail, __ATOMIC_ACQUIRE);
    if (head - tail >= LSZ_FX_QUEUE) {
        ++mixer->dropped;
        return true;  // el sonido existe; solo que en este instante hay demasiados
    }
    LszFxRequest *slot = &mixer->queue[head % LSZ_FX_QUEUE];
    slot->sound = (uint16_t)sound;
    slot->volume = (uint16_t)(volume > 256 ? 256 : volume);
    __atomic_store_n(&mixer->head, head + 1, __ATOMIC_RELEASE);
    return true;
}

/* Lo llama el mezclador al empezar cada bloque de salida: convierte los pedidos en voces. */
static inline void lsz_fx_start_requests(LszFxMixer *mixer)
{
    const uint32_t head = __atomic_load_n(&mixer->head, __ATOMIC_ACQUIRE);
    uint32_t tail = mixer->tail;
    while (tail != head) {
        const LszFxRequest request = mixer->queue[tail % LSZ_FX_QUEUE];
        ++tail;
        const LszFxSound *sound = &mixer->sounds[request.sound];
        unsigned in_group = 0, free_voice = LSZ_FX_VOICES;
        for (unsigned v = 0; v < LSZ_FX_VOICES; ++v) {
            const LszFxVoice *voice = &mixer->voices[v];
            if (voice->active) in_group += voice->group == sound->group;
            else if (free_voice == LSZ_FX_VOICES) free_voice = v;
        }
        if (in_group >= lsz_fx_group_limit[sound->group] || free_voice == LSZ_FX_VOICES || !sound->length) {
            ++mixer->dropped;
            continue;
        }
        LszFxVoice *voice = &mixer->voices[free_voice];
        voice->data = sound->data;
        voice->length = sound->length;
        voice->pos = 0;
        voice->volume = request.volume;
        voice->group = sound->group;
        voice->active = true;
    }
    __atomic_store_n(&mixer->tail, tail, __ATOMIC_RELEASE);
}

/* Suma los efectos de un fotograma de salida (48000 Hz) a izquierda y derecha. Cada muestra de 24000 Hz da dos
 * fotogramas; el segundo es el promedio con la siguiente (como la canción a 24000 Hz). */
static inline int32_t lsz_fx_next(LszFxMixer *mixer)
{
    int32_t sum = 0;
    for (unsigned v = 0; v < LSZ_FX_VOICES; ++v) {
        LszFxVoice *voice = &mixer->voices[v];
        if (!voice->active) continue;
        const uint32_t index = voice->pos >> 1;
        int32_t sample = voice->data[index];
        if ((voice->pos & 1) && index + 1 < voice->length) sample = (sample + voice->data[index + 1]) / 2;
        sum += sample * voice->volume / 256;
        if ((++voice->pos >> 1) >= voice->length) voice->active = false;
    }
    return sum;
}

static inline int32_t lsz_fx_clip(int32_t value)
{
    return value > 32767 ? 32767 : value < -32767 ? -32767 : value;
}

static inline bool lsz_fx_busy(const LszFxMixer *mixer)
{
    for (unsigned v = 0; v < LSZ_FX_VOICES; ++v)
        if (mixer->voices[v].active) return true;
    return __atomic_load_n(&mixer->head, __ATOMIC_ACQUIRE) != __atomic_load_n(&mixer->tail, __ATOMIC_ACQUIRE);
}

#endif
