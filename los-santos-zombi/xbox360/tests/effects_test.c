/* V2.62: prueba del mezclador de efectos (effects_mix.h) en el PC. */
#include "../effects_mix.h"

#include <assert.h>
#include <stdio.h>
#include <string.h>

static LszFxMixer mixer;
static int16_t loud[4] = { 1000, 3000, -2000, 0 };
static int16_t long_sound[1000];

static void load(unsigned id, const int16_t *data, uint32_t length, uint8_t group)
{
    mixer.sounds[id].data = data;
    mixer.sounds[id].length = length;
    mixer.sounds[id].group = group;
    __atomic_store_n(&mixer.sounds[id].ready, true, __ATOMIC_RELEASE);
}

int main(void)
{
    // Un sonido sin cargar no se acepta (el juego puede probar con otro).
    assert(!lsz_fx_request(&mixer, 0, 256));
    load(0, loud, 4, LSZ_FX_GROUP_SCREAM);
    assert(!lsz_fx_request(&mixer, 0, 0));
    assert(!lsz_fx_request(&mixer, LSZ_FX_MAX_SOUNDS, 256));

    // 24000 -> 48000 Hz: cada muestra da dos fotogramas, el segundo promediado con la siguiente.
    assert(lsz_fx_request(&mixer, 0, 256));
    assert(lsz_fx_next(&mixer) == 0);  // el pedido entra al empezar el bloque, no antes
    lsz_fx_start_requests(&mixer);
    const int32_t expected[] = { 1000, 2000, 3000, 500, -2000, -1000, 0, 0 };
    for (unsigned i = 0; i < 8; ++i) assert(lsz_fx_next(&mixer) == expected[i]);
    assert(!lsz_fx_busy(&mixer));
    assert(lsz_fx_next(&mixer) == 0);

    // Volumen a la mitad.
    assert(lsz_fx_request(&mixer, 0, 128));
    lsz_fx_start_requests(&mixer);
    assert(lsz_fx_next(&mixer) == 500);
    while (lsz_fx_busy(&mixer)) (void)lsz_fx_next(&mixer);

    // Tope por grupo: un solo grito a la vez; los gruñidos, dos.
    for (unsigned i = 0; i < 1000; ++i) long_sound[i] = 100;
    load(1, long_sound, 1000, LSZ_FX_GROUP_SCREAM);
    load(2, long_sound, 1000, LSZ_FX_GROUP_GROWL);
    assert(lsz_fx_request(&mixer, 1, 256));
    assert(lsz_fx_request(&mixer, 1, 256));
    for (unsigned i = 0; i < 3; ++i) assert(lsz_fx_request(&mixer, 2, 256));
    const uint32_t dropped = mixer.dropped;
    lsz_fx_start_requests(&mixer);
    assert(mixer.dropped == dropped + 2);
    assert(lsz_fx_next(&mixer) == 300);  // un grito y dos gruñidos sumados

    // Se suman y se recortan sin dar la vuelta.
    assert(lsz_fx_clip(40000) == 32767 && lsz_fx_clip(-40000) == -32767 && lsz_fx_clip(123) == 123);

    // Cola llena: se descartan los nuevos pero el sonido existe.
    memset(&mixer.voices, 0, sizeof mixer.voices);
    const uint32_t before = mixer.dropped;
    for (unsigned i = 0; i < LSZ_FX_QUEUE + 3; ++i) assert(lsz_fx_request(&mixer, 2, 256));
    assert(mixer.dropped == before + 3);
    lsz_fx_start_requests(&mixer);
    unsigned active = 0;
    for (unsigned v = 0; v < LSZ_FX_VOICES; ++v) active += mixer.voices[v].active;
    assert(active == 2);
    assert(mixer.head == mixer.tail);

    puts("effects_test: ok");
    return 0;
}
