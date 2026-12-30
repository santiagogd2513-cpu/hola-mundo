/* La salida y la entrada de sonido de Android (AAudio, el camino rápido). */
#include "sonido.h"
#include <aaudio/AAudio.h>
#include <dlfcn.h>

static aaudio_data_callback_result_t pide(AAudioStream *a, void *s, void *d, int32_t n) { so_saca(s, d, (uint32_t)n); return AAUDIO_CALLBACK_RESULT_CONTINUE; }

static aaudio_data_callback_result_t trae(AAudioStream *a, void *de, void *d, int32_t n)
{
    Audio *s = de;
    an_mete(&s->suena, d, (uint32_t)n);
    if (s->grabando) an_mete(&s->graba, d, (uint32_t)n);
    s->llegaron += (uint32_t)n;
    return AAUDIO_CALLBACK_RESULT_CONTINUE;
}

static void murio(AAudioStream *a, void *s, aaudio_result_t e) { ((Audio *)s)->murio = true; }

static AAudioStream *abre(Audio *s, bool entra, int aparato, aaudio_sharing_mode_t modo)
{
    AAudioStreamBuilder *b;
    AAudioStream *a = NULL;
    if (AAudio_createStreamBuilder(&b) != AAUDIO_OK) return NULL;
    AAudioStreamBuilder_setDirection(b, entra ? AAUDIO_DIRECTION_INPUT : AAUDIO_DIRECTION_OUTPUT);
    AAudioStreamBuilder_setPerformanceMode(b, AAUDIO_PERFORMANCE_MODE_LOW_LATENCY);
    AAudioStreamBuilder_setSharingMode(b, modo);
    AAudioStreamBuilder_setFormat(b, AAUDIO_FORMAT_PCM_I16);
    AAudioStreamBuilder_setChannelCount(b, 2);
    if (entra) AAudioStreamBuilder_setSampleRate(b, 48000);
    if (aparato > 0) AAudioStreamBuilder_setDeviceId(b, aparato);
    if (entra) {                                        /* sin quitarle ruido ni nada; existe desde Android 9 */
        void (*tal_cual)(AAudioStreamBuilder *, int32_t) = (void (*)(AAudioStreamBuilder *, int32_t))dlsym(RTLD_DEFAULT, "AAudioStreamBuilder_setInputPreset");
        if (tal_cual) tal_cual(b, 9);
    } else {                                            /* es un juego: que Android no le meta efectos */
        void (*uso)(AAudioStreamBuilder *, int32_t) = (void (*)(AAudioStreamBuilder *, int32_t))dlsym(RTLD_DEFAULT, "AAudioStreamBuilder_setUsage");
        if (uso) uso(b, 14);
    }
    AAudioStreamBuilder_setDataCallback(b, entra ? trae : pide, s);
    AAudioStreamBuilder_setErrorCallback(b, murio, s);
    if (AAudioStreamBuilder_openStream(b, &a) != AAUDIO_OK) a = NULL;
    AAudioStreamBuilder_delete(b);
    if (a && (AAudioStream_getFormat(a) != AAUDIO_FORMAT_PCM_I16 || AAudioStream_getChannelCount(a) != 2)) { AAudioStream_close(a); a = NULL; }
    return a;
}

bool so_abre_salida(Audio *s)
{
    AAudioStream *a = abre(s, false, 0, AAUDIO_SHARING_MODE_EXCLUSIVE);
    if (!a) a = abre(s, false, 0, AAUDIO_SHARING_MODE_SHARED);
    if (!a) return false;
    s->sale_hz = (uint32_t)AAudioStream_getSampleRate(a);
    AAudioStream_setBufferSizeInFrames(a, AAudioStream_getFramesPerBurst(a) * 2);
    s->sonando = false;
    s->murio = false;
    s->salida = a;
    if (AAudioStream_requestStart(a) == AAUDIO_OK) return true;
    so_cierra_salida(s);
    return false;
}

void so_cierra_salida(Audio *s)
{
    if (!s->salida) return;
    AAudioStream_requestStop(s->salida);
    AAudioStream_close(s->salida);
    s->salida = NULL;
}

bool so_abre_entrada(Audio *s, int aparato)
{
    AAudioStream *a = abre(s, true, aparato, AAUDIO_SHARING_MODE_EXCLUSIVE);
    if (!a) a = abre(s, true, aparato, AAUDIO_SHARING_MODE_SHARED);
    if (!a) return false;
    s->hz = (uint32_t)AAudioStream_getSampleRate(a);
    s->entrada = a;
    if (AAudioStream_requestStart(a) == AAUDIO_OK) return true;
    so_cierra_entrada(s);
    return false;
}

void so_cierra_entrada(Audio *s)
{
    if (!s->entrada) return;
    AAudioStream_requestStop(s->entrada);
    AAudioStream_close(s->entrada);
    s->entrada = NULL;
}
