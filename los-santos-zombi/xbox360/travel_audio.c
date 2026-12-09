#include <stddef.h>
#include "xsdk/plugin.h"
#include "travel_audio.h"
#include "effects_mix.h"

#define SOUND_FOLDER "LSZ Music and Sounds"
#define SOUND_ROOTS(ENTRY) \
    ENTRY("\\Device\\Harddisk0\\Partition1\\") \
    ENTRY("\\Device\\Mass0\\") \
    ENTRY("\\Device\\Mass1\\") \
    ENTRY("\\Device\\Mass2\\")

static bool open_sound_path(const char *path, HANDLE *handle, uint32_t disposition, uint32_t type)
{
    uint16_t length = 0;
    while (path[length]) ++length;
    ANSI_STRING name = { .length = length, .maximum_length = length + 1, .pointer = (char *)path };
    OBJECT_ATTRIBUTES attributes = { .name = &name };
    IO_STATUS_BLOCK io;
    return NT_SUCCESS(NtCreateFile(handle, GENERIC_READ | SYNCHRONIZE, &attributes, &io,
        NULL, FILE_ATTRIBUTE_NORMAL, FILE_SHARE_READ | FILE_SHARE_WRITE, disposition,
        FILE_SYNCHRONOUS_IO_NONALERT | type));
}

/* V2.35: «LSZ Music and Sounds» se organiza en subcarpetas para no mezclar:
 *   Music   la música (por ahora, la canción del viaje)
 *   Sounds  los sonidos del juego que use el mod (zombis, etc.), para más adelante
 *   Effects efectos de sonido, para más adelante
 * Al arrancar se crean la carpeta y las tres subcarpetas en el primer disco donde se pueda. */
static bool make_folder(const char *path)
{
    HANDLE folder = 0;
    if (!open_sound_path(path, &folder, FILE_OPEN_IF, FILE_DIRECTORY_FILE)) return false;
    (void)NtClose(folder);
    return true;
}

bool lsz_travel_audio_folder(void)
{
#define ROOT(root) root,
    static const char *const roots[] = { SOUND_ROOTS(ROOT) };
#undef ROOT
    for (unsigned i = 0; i < sizeof roots / sizeof roots[0]; ++i) {
        char path[96];
        unsigned n = 0;
        for (const char *c = roots[i]; *c && n < 40; ++c) path[n++] = *c;
        for (const char *c = SOUND_FOLDER; *c && n < 70; ++c) path[n++] = *c;
        path[n] = 0;
        if (!make_folder(path)) continue;
        static const char *const subfolders[] = { "\\Music", "\\Sounds", "\\Effects" };
        for (unsigned j = 0; j < 3; ++j) {
            unsigned m = n;
            for (const char *c = subfolders[j]; *c && m < 94; ++c) path[m++] = *c;
            path[m] = 0;
            (void)make_folder(path);
        }
        return true;
    }
    return false;
}

#ifdef LSZ_ENABLE_TRAVEL_PCM
/* V2.38: la canción se lee del disco por bloques mientras suena (no se carga entera), así puede durar lo que sea
 * sin quitarle memoria al juego. Formatos:
 *   - nuevo: cabecera de 16 bytes «LSZA», frecuencia (48000 o 24000), canales (1 o 2), 0; luego PCM de 16 bits LE.
 *   - antiguo (sin cabecera): mono a 24000 Hz, como la canción de la V2.25.
 * Volumen completo (antes se bajaba a la mitad); la normalización se hace al preparar la canción. */
enum { FRAME = 256, CHANNELS = 6, FRAME_COUNT = 8, BLOCKS = 8, BLOCK_BYTES = 32768, HEADER_BYTES = 16 };

static bool requested;
static unsigned char callback_busy;
static uint8_t *ring;
static bool block_ready[BLOCKS];
static uint32_t *frames;
static uint32_t driver, generation, frame_index;
static HANDLE song;
static uint64_t song_offset, song_start;
static bool song_once;  // V2.47: al terminar se queda en silencio en vez de volver a empezar
static unsigned song_channels, song_rate, fill_block, play_block, play_pos;
static int32_t held_left, held_right;
static bool held_valid;
/* V2.62: la canción solo se lee mientras song_live; el mezclador sigue registrado si hay efectos cargados. */
static bool song_live;
static LszFxMixer fx;
static bool fx_wanted, fx_load_done, fx_any;
// The kernel retains the descriptor for as long as the client is registered.
// A descriptor local to audio_worker would become invalid after that iteration.
static XAUDIO_RENDER_DRIVER_CLIENT render_client;

// Convert signed PCM to the float bits expected by the render driver (full scale = 1.0).
static uint32_t sample_bits(int32_t sample)
{
    if (!sample) return 0;
    uint32_t magnitude = (uint32_t)(sample < 0 ? -sample : sample);
    unsigned power = 31u - (unsigned)__builtin_clz(magnitude);
    return (sample < 0 ? UINT32_C(0x80000000) : 0) |
           ((112u + power) << 23) | ((magnitude << (23u - power)) & 0x7fffffu);
}

/* Lee la siguiente muestra de 16 bits del bloque en curso. false si el bloque aún no está listo (se calla). */
static bool next_sample(int32_t *value)
{
    if (!__atomic_load_n(&block_ready[play_block], __ATOMIC_ACQUIRE)) return false;
    const uint8_t *block = ring + play_block * BLOCK_BYTES;
    uint32_t raw = block[play_pos] | ((uint32_t)block[play_pos + 1] << 8);
    *value = raw < 32768 ? (int32_t)raw : (int32_t)raw - 65536;
    play_pos += 2;
    if (play_pos >= BLOCK_BYTES) {
        play_pos = 0;
        __atomic_store_n(&block_ready[play_block], false, __ATOMIC_RELEASE);
        play_block = (play_block + 1) % BLOCKS;
    }
    return true;
}

/* Un fotograma de salida a 48000 Hz: izquierda y derecha. */
static void next_output(int32_t *left, int32_t *right)
{
    *left = *right = 0;
    if (song_rate == 48000) {
        int32_t l = 0, r = 0;
        if (song_channels == 2) {
            if (!__atomic_load_n(&block_ready[play_block], __ATOMIC_ACQUIRE)) return;
            (void)next_sample(&l);
            (void)next_sample(&r);
        } else {
            if (!next_sample(&l)) return;
            r = l;
        }
        *left = l;
        *right = r;
        return;
    }
    // 24000 Hz: cada muestra da dos fotogramas, el primero a medio camino desde la anterior.
    if (held_valid) {
        *left = held_left;
        *right = held_right;
        held_valid = false;
        return;
    }
    int32_t l = 0, r = 0;
    if (song_channels == 2) {
        if (!__atomic_load_n(&block_ready[play_block], __ATOMIC_ACQUIRE)) return;
        (void)next_sample(&l);
        (void)next_sample(&r);
    } else {
        if (!next_sample(&l)) return;
        r = l;
    }
    *left = (held_left + l) / 2;
    *right = (held_right + r) / 2;
    held_left = l;
    held_right = r;
    held_valid = true;
}

static void audio_frame(const uint32_t *context)
{
    if (__atomic_test_and_set(&callback_busy, __ATOMIC_ACQUIRE)) return;
    uint32_t handle = __atomic_load_n(&driver, __ATOMIC_ACQUIRE);
    if (!handle || !context || *context != __atomic_load_n(&generation, __ATOMIC_RELAXED)) {
        __atomic_clear(&callback_busy, __ATOMIC_RELEASE);
        return;
    }
    uint32_t *frame = frames + (frame_index++ % FRAME_COUNT) * FRAME * CHANNELS;
    const bool playing = __atomic_load_n(&song_live, __ATOMIC_ACQUIRE);
    lsz_fx_start_requests(&fx);  // V2.62: los efectos pedidos desde el último bloque
    for (unsigned i = 0; i < FRAME; ++i) {
        int32_t left = 0, right = 0;
        if (playing) next_output(&left, &right);
        const int32_t effect = lsz_fx_next(&fx);
        frame[i] = sample_bits(lsz_fx_clip(left + effect));
        frame[FRAME + i] = sample_bits(lsz_fx_clip(right + effect));
    }
    (void)XAudioSubmitRenderDriverFrame(handle, (const float *)frame);
    __atomic_clear(&callback_busy, __ATOMIC_RELEASE);
}

/* Rellena los bloques libres leyendo del disco; al llegar al final vuelve al principio (bucle). */
static void fill_blocks(void)
{
    for (unsigned n = 0; n < BLOCKS; ++n) {
        if (__atomic_load_n(&block_ready[fill_block], __ATOMIC_ACQUIRE)) return;
        uint8_t *block = ring + fill_block * BLOCK_BYTES;
        uint32_t got = 0;
        for (unsigned tries = 0; got < BLOCK_BYTES && tries < 3; ++tries) {
            IO_STATUS_BLOCK io;
            io.information = 0;
            NTSTATUS status = NtReadFile(song, 0, NULL, NULL, &io, block + got, BLOCK_BYTES - got, &song_offset);
            uint32_t read = NT_SUCCESS(status) ? io.information : 0;
            got += read;
            song_offset += read;
            if (got < BLOCK_BYTES) {
                if (song_once) {                   // al final del archivo, silencio
                    if (!read) break;
                    continue;
                }
                song_offset = song_start;          // final del archivo: vuelve a empezar
            }
        }
        while (got < BLOCK_BYTES) block[got++] = 0;
        __atomic_store_n(&block_ready[fill_block], true, __ATOMIC_RELEASE);
        fill_block = (fill_block + 1) % BLOCKS;
    }
}

static void close_song(void)
{
    if (song) (void)NtClose(song);
    song = 0;
}

static unsigned song_choice;
static unsigned opened_choice;  // V2.50: la canción que está sonando; si se pide otra sin parar, se cambia

static bool open_song(void)
{
    /* V2.39: cada personaje tiene su canción en Music; si falta, se prueba la del otro y luego la antigua
     * (LSZ-Rumbo-al-desierto.pcm en Music o suelta en la carpeta, como en la V2.25). */
#define TREVOR_TRACK(root) root SOUND_FOLDER "\\Music\\LSZ-Trevor.pcm",
#define FRANKLIN_TRACK(root) root SOUND_FOLDER "\\Music\\LSZ-Franklin.pcm",
#define MICHAEL_TRACK(root) root SOUND_FOLDER "\\Music\\LSZ-Michael.pcm",
#define TRACK(root) root SOUND_FOLDER "\\Music\\LSZ-Rumbo-al-desierto.pcm",
#define OLD_TRACK(root) root SOUND_FOLDER "\\LSZ-Rumbo-al-desierto.pcm",
#define ESCAPE_TRACK(root) root SOUND_FOLDER "\\Music\\LSZ-Trevor-Huida.pcm",
#define FRANKLIN_ESCAPE_TRACK(root) root SOUND_FOLDER "\\Music\\LSZ-Franklin-Huida.pcm",
#define MICHAEL_ESCAPE_TRACK(root) root SOUND_FOLDER "\\Music\\LSZ-Michael-Huida.pcm",
#define MEET_TREVOR_TRACK(root) root SOUND_FOLDER "\\Music\\LSZ-Encuentro-Trevor.pcm",
#define MEET_FRANKLIN_TRACK(root) root SOUND_FOLDER "\\Music\\LSZ-Encuentro-Franklin.pcm",
#define MEET_MICHAEL_TRACK(root) root SOUND_FOLDER "\\Music\\LSZ-Encuentro-Michael.pcm",
#define SHOWCASE_TRACK(root) root SOUND_FOLDER "\\Music\\LSZ-Presentacion.pcm",
    static const char *const trevor_first[] = { SOUND_ROOTS(TREVOR_TRACK) SOUND_ROOTS(FRANKLIN_TRACK) SOUND_ROOTS(MICHAEL_TRACK) SOUND_ROOTS(TRACK) SOUND_ROOTS(OLD_TRACK) };
    static const char *const franklin_first[] = { SOUND_ROOTS(FRANKLIN_TRACK) SOUND_ROOTS(TREVOR_TRACK) SOUND_ROOTS(MICHAEL_TRACK) SOUND_ROOTS(TRACK) SOUND_ROOTS(OLD_TRACK) };
    static const char *const michael_first[] = { SOUND_ROOTS(MICHAEL_TRACK) SOUND_ROOTS(FRANKLIN_TRACK) SOUND_ROOTS(TREVOR_TRACK) SOUND_ROOTS(TRACK) SOUND_ROOTS(OLD_TRACK) };
    /* V2.47: la huida de Trevor; si falta su canción, la del viaje de Trevor. */
    static const char *const escape_first[] = { SOUND_ROOTS(ESCAPE_TRACK) SOUND_ROOTS(TREVOR_TRACK) SOUND_ROOTS(FRANKLIN_TRACK) SOUND_ROOTS(MICHAEL_TRACK) SOUND_ROOTS(TRACK) };
    /* V2.48: la huida de Franklin; si falta su canción, la del viaje de Franklin. */
    static const char *const franklin_escape_first[] = { SOUND_ROOTS(FRANKLIN_ESCAPE_TRACK) SOUND_ROOTS(FRANKLIN_TRACK) SOUND_ROOTS(TREVOR_TRACK) SOUND_ROOTS(MICHAEL_TRACK) SOUND_ROOTS(TRACK) };
    /* V2.49: la huida de Michael; si falta su canción, la del viaje de Michael. */
    static const char *const michael_escape_first[] = { SOUND_ROOTS(MICHAEL_ESCAPE_TRACK) SOUND_ROOTS(MICHAEL_TRACK) SOUND_ROOTS(FRANKLIN_TRACK) SOUND_ROOTS(TREVOR_TRACK) SOUND_ROOTS(TRACK) };
    /* V2.50: el encuentro; si falta su canción, la de la huida de quien llega último. */
    static const char *const meet_trevor_first[] = { SOUND_ROOTS(MEET_TREVOR_TRACK) SOUND_ROOTS(ESCAPE_TRACK) SOUND_ROOTS(TREVOR_TRACK) SOUND_ROOTS(FRANKLIN_TRACK) SOUND_ROOTS(TRACK) };
    static const char *const meet_franklin_first[] = { SOUND_ROOTS(MEET_FRANKLIN_TRACK) SOUND_ROOTS(FRANKLIN_ESCAPE_TRACK) SOUND_ROOTS(FRANKLIN_TRACK) SOUND_ROOTS(TREVOR_TRACK) SOUND_ROOTS(TRACK) };
    static const char *const meet_michael_first[] = { SOUND_ROOTS(MEET_MICHAEL_TRACK) SOUND_ROOTS(MICHAEL_ESCAPE_TRACK) SOUND_ROOTS(MICHAEL_TRACK) SOUND_ROOTS(FRANKLIN_TRACK) SOUND_ROOTS(TRACK) };
    /* V2.51: la presentación; si falta, la del encuentro de Michael (la más tranquila). */
    static const char *const showcase_first[] = { SOUND_ROOTS(SHOWCASE_TRACK) SOUND_ROOTS(MEET_MICHAEL_TRACK) SOUND_ROOTS(MICHAEL_TRACK) SOUND_ROOTS(FRANKLIN_TRACK) SOUND_ROOTS(TRACK) };
#undef SHOWCASE_TRACK
#undef MEET_TREVOR_TRACK
#undef MEET_FRANKLIN_TRACK
#undef MEET_MICHAEL_TRACK
#undef TREVOR_TRACK
#undef FRANKLIN_TRACK
#undef MICHAEL_TRACK
#undef TRACK
#undef OLD_TRACK
#undef ESCAPE_TRACK
#undef FRANKLIN_ESCAPE_TRACK
#undef MICHAEL_ESCAPE_TRACK
    enum { COUNT = sizeof trevor_first / sizeof trevor_first[0], ROOTS = COUNT / 5 };
    const unsigned choice = __atomic_load_n(&song_choice, __ATOMIC_ACQUIRE);
    opened_choice = choice;
    const char *const *paths = choice == LSZ_SONG_FRANKLIN ? franklin_first : choice == LSZ_SONG_MICHAEL ? michael_first
                             : choice == LSZ_SONG_TREVOR_ESCAPE ? escape_first
                             : choice == LSZ_SONG_FRANKLIN_ESCAPE ? franklin_escape_first
                             : choice == LSZ_SONG_MICHAEL_ESCAPE ? michael_escape_first
                             : choice == LSZ_SONG_MEET_TREVOR ? meet_trevor_first
                             : choice == LSZ_SONG_MEET_FRANKLIN ? meet_franklin_first
                             : choice == LSZ_SONG_MEET_MICHAEL ? meet_michael_first
                             : choice == LSZ_SONG_SHOWCASE ? showcase_first : trevor_first;
    _Static_assert(sizeof escape_first == sizeof trevor_first, "misma cantidad de rutas");
    _Static_assert(sizeof franklin_escape_first == sizeof trevor_first, "misma cantidad de rutas");
    _Static_assert(sizeof michael_escape_first == sizeof trevor_first, "misma cantidad de rutas");
    _Static_assert(sizeof meet_trevor_first == sizeof trevor_first, "misma cantidad de rutas");
    _Static_assert(sizeof meet_franklin_first == sizeof trevor_first, "misma cantidad de rutas");
    _Static_assert(sizeof meet_michael_first == sizeof trevor_first, "misma cantidad de rutas");
    _Static_assert(sizeof showcase_first == sizeof trevor_first, "misma cantidad de rutas");
    song_once = choice >= LSZ_SONG_TREVOR_ESCAPE;  // huidas y encuentros: una sola vez
    for (unsigned i = 0; i < COUNT; ++i) {
        HANDLE file = 0;
        if (!open_sound_path(paths[i], &file, FILE_OPEN, FILE_NON_DIRECTORY_FILE)) continue;
        uint8_t header[HEADER_BYTES];
        IO_STATUS_BLOCK io;
        io.information = 0;
        const uint64_t at = 0;
        NTSTATUS status = NtReadFile(file, 0, NULL, NULL, &io, header, HEADER_BYTES, &at);
        if (!NT_SUCCESS(status) || io.information < HEADER_BYTES) {
            xsdk_plugin_log("Audio del viaje: %s esta vacio o es demasiado corto.", paths[i]);
            (void)NtClose(file);
            continue;
        }
        song = file;
        if (header[0] == 'L' && header[1] == 'S' && header[2] == 'Z' && header[3] == 'A') {
            song_rate = header[4] | (header[5] << 8) | ((uint32_t)header[6] << 16);
            song_channels = header[8];
            song_start = HEADER_BYTES;
            if ((song_rate != 48000 && song_rate != 24000) || (song_channels != 1 && song_channels != 2)) {
                xsdk_plugin_log("Audio del viaje: formato no admitido (%u Hz, %u canales).", song_rate, song_channels);
                close_song();
                continue;
            }
        } else {
            song_rate = 24000;
            song_channels = 1;
            song_start = 0;
        }
        xsdk_plugin_log("Audio del viaje: cancion en %s (%u Hz, %s).", paths[i], song_rate,
                        song_channels == 2 ? "estereo" : "mono");
        if (i >= ROOTS) xsdk_plugin_log("Audio del viaje: aviso, no esta la cancion de este personaje.");
        return true;
    }
    return false;
}

static void wait_callback_idle(void)
{
    const int64_t delay = -10000;
    while (__atomic_test_and_set(&callback_busy, __ATOMIC_ACQUIRE))
        (void)KeDelayExecutionThread(KERNEL_MODE, 0, &delay);
    __atomic_clear(&callback_busy, __ATOMIC_RELEASE);
}

/* Deja de leer la canción (el mezclador puede seguir sonando con los efectos). */
static void stop_song(void)
{
    if (__atomic_exchange_n(&song_live, false, __ATOMIC_ACQ_REL)) {
        wait_callback_idle();  // el bloque que se estaba mezclando termina antes de cerrar el archivo
        xsdk_plugin_log("Audio del viaje: pista detenida.");
    }
    close_song();
}

static void unregister_mixer(void)
{
    uint32_t handle = __atomic_exchange_n(&driver, 0, __ATOMIC_ACQ_REL);
    if (!handle) return;
    wait_callback_idle();
    (void)XAudioUnregisterRenderDriverClient(handle);
    xsdk_plugin_log("Audio: mezclador detenido.");
}

/* V2.62: los efectos de la carpeta Effects. Formato LSZA, 24000 Hz, mono (los prepara audio/build_effect_pcm.py). */
static const struct { const char *name; uint8_t group; } effect_files[LSZ_FX_COUNT] = {
    [LSZ_FX_GRITON_1] = { "LSZ-Zombi-Griton-1.pcm", LSZ_FX_GROUP_SCREAM },
    [LSZ_FX_GRITON_2] = { "LSZ-Zombi-Griton-2.pcm", LSZ_FX_GROUP_SCREAM },
    [LSZ_FX_GRITON_3] = { "LSZ-Zombi-Griton-3.pcm", LSZ_FX_GROUP_SCREAM },
    [LSZ_FX_GRITON_4] = { "LSZ-Zombi-Griton-4.pcm", LSZ_FX_GROUP_SCREAM },
    [LSZ_FX_GRUNIDO_1] = { "LSZ-Zombi-Grunido-1.pcm", LSZ_FX_GROUP_GROWL },
    [LSZ_FX_GRUNIDO_2] = { "LSZ-Zombi-Grunido-2.pcm", LSZ_FX_GROUP_GROWL },
    [LSZ_FX_GEMIDO] = { "LSZ-Zombi-Gemido.pcm", LSZ_FX_GROUP_GROWL },
    [LSZ_FX_ATAQUE] = { "LSZ-Zombi-Ataque.pcm", LSZ_FX_GROUP_ATTACK },
    [LSZ_FX_MUERTE] = { "LSZ-Zombi-Muerte.pcm", LSZ_FX_GROUP_DEATH },
};
_Static_assert((int)LSZ_FX_COUNT <= (int)LSZ_FX_MAX_SOUNDS, "caben en el mezclador");

/* Todos los efectos van seguidos en un solo bloque de 1,5 MB (unos 32 s a 24000 Hz mono en total). */
enum { FX_POOL_BYTES = 1536 * 1024, FX_MAX_BYTES = 512 * 1024 };
static uint8_t *fx_pool;
static uint32_t fx_pool_used;

static bool load_effect(unsigned id)
{
#define EFFECT_ROOT(root) root SOUND_FOLDER "\\Effects\\",
    static const char *const roots[] = { SOUND_ROOTS(EFFECT_ROOT) };
#undef EFFECT_ROOT
    for (unsigned r = 0; r < sizeof roots / sizeof roots[0]; ++r) {
        char path[128];
        unsigned n = 0;
        for (const char *c = roots[r]; *c && n < 90; ++c) path[n++] = *c;
        for (const char *c = effect_files[id].name; *c && n < 126; ++c) path[n++] = *c;
        path[n] = 0;
        HANDLE file = 0;
        if (!open_sound_path(path, &file, FILE_OPEN, FILE_NON_DIRECTORY_FILE)) continue;
        uint8_t header[HEADER_BYTES];
        IO_STATUS_BLOCK io;
        io.information = 0;
        uint64_t at = 0;
        NTSTATUS status = NtReadFile(file, 0, NULL, NULL, &io, header, HEADER_BYTES, &at);
        const uint32_t rate = header[4] | (header[5] << 8) | ((uint32_t)header[6] << 16);
        if (!NT_SUCCESS(status) || io.information < HEADER_BYTES || header[0] != 'L' || header[1] != 'S' ||
            header[2] != 'Z' || header[3] != 'A' || rate != 24000 || header[8] != 1) {
            xsdk_plugin_log("Efectos: %s no es LSZA de 24000 Hz mono; se ignora.", path);
            (void)NtClose(file);
            return false;
        }
        uint32_t room = FX_POOL_BYTES - fx_pool_used;
        if (room > FX_MAX_BYTES) room = FX_MAX_BYTES;  // unos 10 s: más largo no es un efecto
        if (room < 4096) {
            xsdk_plugin_log("Efectos: no queda espacio para %s.", effect_files[id].name);
            (void)NtClose(file);
            return false;
        }
        uint8_t *data = fx_pool + fx_pool_used;
        uint32_t got = 0;
        at = HEADER_BYTES;
        while (got < room) {
            io.information = 0;
            status = NtReadFile(file, 0, NULL, NULL, &io, data + got, room - got, &at);
            if (!NT_SUCCESS(status) || !io.information) break;
            got += io.information;
            at += io.information;
        }
        (void)NtClose(file);
        got &= ~UINT32_C(3);  // el siguiente efecto empieza alineado
        fx_pool_used += got;
        // De little endian (el archivo) a muestras de la consola (big endian), en su sitio.
        for (uint32_t i = 0; i + 1 < got; i += 2) {
            const uint8_t low = data[i];
            data[i] = data[i + 1];
            data[i + 1] = low;
        }
        LszFxSound *sound = &fx.sounds[id];
        sound->data = (const int16_t *)data;
        sound->length = got / 2;
        sound->group = effect_files[id].group;
        __atomic_store_n(&sound->ready, sound->length != 0, __ATOMIC_RELEASE);
        xsdk_plugin_log("Efectos: %s (%u ms).", effect_files[id].name, (unsigned)(sound->length / 24));
        return sound->length != 0;
    }
    return false;
}

static void load_effects(void)
{
    unsigned loaded = 0;
    if (!fx_pool) fx_pool = MmAllocatePhysicalMemoryEx(0, FX_POOL_BYTES, PAGE_READWRITE, 0, UINT32_MAX, 0);
    if (!fx_pool) {
        xsdk_plugin_log("Efectos: sin memoria (1,5 MB); el juego usa sus propios sonidos.");
        __atomic_store_n(&fx_load_done, true, __ATOMIC_RELEASE);
        return;
    }
    for (unsigned id = 0; id < LSZ_FX_COUNT; ++id) loaded += load_effect(id);
    xsdk_plugin_log("Efectos: %u de %u cargados.", loaded, (unsigned)LSZ_FX_COUNT);
    __atomic_store_n(&fx_any, loaded != 0, __ATOMIC_RELEASE);
    __atomic_store_n(&fx_load_done, true, __ATOMIC_RELEASE);
}

static void audio_worker(void)
{
    bool gave_up = false;          // la canción pedida falló: se espera a que se deje de pedir
    unsigned register_wait = 0;    // tras un rechazo del mezclador, se espera antes de reintentar
    uint32_t reported_drops = 0;
    /* V2.44: el reproductor ya no espera un aviso (evento): revisa él mismo cada 50 ms si hay que sonar o parar.
     * El evento se creaba del lado del sistema y el script de GTA V lo tocaba desde el lado del juego, donde ese
     * número no existe, así que el aviso se perdía y la canción nunca empezaba.
     * V2.62: el mezclador queda registrado mientras haya canción o efectos cargados; la canción entra y sale. */
    const int64_t refill = -200000;  // sonando: cada 20 ms se rellenan los bloques ya escuchados
    const int64_t idle = -500000;    // en silencio: cada 50 ms se revisa si se pidió la canción
    for (;;) {
        (void)KeDelayExecutionThread(KERNEL_MODE, 0, __atomic_load_n(&driver, __ATOMIC_ACQUIRE) ? &refill : &idle);
        if (__atomic_load_n(&fx_wanted, __ATOMIC_ACQUIRE) && !fx_load_done) load_effects();
        if (fx.dropped != reported_drops && fx.dropped - reported_drops >= 50) {
            reported_drops = fx.dropped;
            xsdk_plugin_log("Efectos: %u pedidos descartados (demasiados a la vez).", (unsigned)reported_drops);
        }
        const bool want_song = __atomic_load_n(&requested, __ATOMIC_ACQUIRE);
        if (!want_song) {
            stop_song();
            gave_up = false;
        } else if (__atomic_load_n(&song_live, __ATOMIC_ACQUIRE) &&
                   __atomic_load_n(&song_choice, __ATOMIC_ACQUIRE) != opened_choice) {
            stop_song();  // V2.50: de la huida al encuentro sin silencio en medio: otra canción
        }
        const bool effects = __atomic_load_n(&fx_any, __ATOMIC_ACQUIRE);
        if (!(want_song && !gave_up) && !effects) {
            unregister_mixer();
            continue;
        }
        const unsigned words = FRAME_COUNT * FRAME * CHANNELS;
        if (!frames) {
            frames = MmAllocatePhysicalMemoryEx(0, words * sizeof(*frames), PAGE_READWRITE, 0, UINT32_MAX, 0);
            if (!frames) {
                xsdk_plugin_log("Audio del viaje: sin memoria para el mezclador.");
                gave_up = true;
                continue;
            }
            for (unsigned i = 0; i < words; ++i) frames[i] = 0;
        }
        if (want_song && !gave_up && !__atomic_load_n(&song_live, __ATOMIC_ACQUIRE)) {
            xsdk_plugin_log("Audio del viaje: pedido; abriendo la cancion.");
            if (!ring) ring = MmAllocatePhysicalMemoryEx(0, BLOCKS * BLOCK_BYTES, PAGE_READWRITE, 0, UINT32_MAX, 0);
            if (!ring) {
                xsdk_plugin_log("Audio del viaje: sin memoria para el bufer.");
                gave_up = true;
            } else if (!open_song()) {
                xsdk_plugin_log("Audio del viaje: no hay cancion en LSZ Music and Sounds\\Music.");
                gave_up = true;
            } else {
                for (unsigned i = 0; i < BLOCKS; ++i) block_ready[i] = false;
                fill_block = play_block = play_pos = 0;
                held_left = held_right = 0;
                held_valid = false;
                song_offset = song_start;
                fill_blocks();
                __atomic_store_n(&song_live, true, __ATOMIC_RELEASE);
                xsdk_plugin_log("Audio del viaje: pista iniciada.");
            }
        }
        if (__atomic_load_n(&song_live, __ATOMIC_ACQUIRE)) fill_blocks();
        if (__atomic_load_n(&driver, __ATOMIC_ACQUIRE)) continue;
        if (register_wait) {
            --register_wait;
            continue;
        }
        if (!__atomic_load_n(&song_live, __ATOMIC_ACQUIRE) && !effects) continue;
        render_client.callback = audio_frame;
        render_client.context = __atomic_add_fetch(&generation, 1, __ATOMIC_RELAXED);
        uint32_t handle = 0;
        xsdk_plugin_log("Audio del viaje: registrando la pista en el mezclador del sistema...");
        uint32_t result = XAudioRegisterRenderDriverClient(&render_client, &handle);
        if (result || !handle) {
            xsdk_plugin_log("Audio del viaje: el mezclador rechazo la pista (%08X).", (unsigned)result);
            stop_song();
            gave_up = true;
            register_wait = 100;  // unos 5 s antes de volver a intentar por los efectos
            continue;
        }
        frame_index = 0;
        __atomic_store_n(&driver, handle, __ATOMIC_RELEASE);
        xsdk_plugin_log("Audio: mezclador registrado (%s).", __atomic_load_n(&song_live, __ATOMIC_ACQUIRE) ?
                        "cancion" : "efectos");
    }
}

/* V2.43: el estado del arranque del reproductor, para escribirlo en el log cuando el log ya está abierto. */
static NTSTATUS start_status = 1;
static bool worker_running;
static HANDLE worker_thread;  // se guarda para comprobar después si el hilo sigue vivo

static void audio_thread_entry(void *first, void *second)
{
    (void)first;
    (void)second;
    __atomic_store_n(&worker_running, true, __ATOMIC_RELEASE);
    audio_worker();
}

void lsz_travel_audio_start(void)
{
    /* V2.43: el hilo del reproductor se crea como hilo del sistema, igual que el principal del plugin.
     * Antes era un hilo normal: se creaba con Aurora abierto y la consola lo terminaba al cerrar Aurora para
     * abrir GTA V, así que la canción se pedía a un hilo que ya no existía y no sonaba nada. */
    enum {
        CREATE_SYSTEM_THREAD = 0x2,
        CREATE_HARDWARE_THREAD_SHIFT = 24,
        AUDIO_HARDWARE_THREAD = 2,  // el mismo que usa el hilo principal del plugin
    };
    HANDLE thread = 0;
    uint32_t id = 0;
    const uint32_t flags = CREATE_SYSTEM_THREAD | (1u << AUDIO_HARDWARE_THREAD) << CREATE_HARDWARE_THREAD_SHIFT;
    const NTSTATUS status = ExCreateThread(&thread, 32 * 1024, &id, (void *)audio_thread_entry, NULL, NULL, flags);
    start_status = status;
    if (NT_SUCCESS(status)) worker_thread = thread;
}

void lsz_travel_audio_report(const char *when)
{
    if (!NT_SUCCESS(start_status)) {
        xsdk_plugin_log("Audio del viaje (%s): el reproductor no pudo arrancar (%08X).", when, (unsigned)start_status);
        return;
    }
    // Un hilo terminado queda «señalado»: si la espera sin tiempo no devuelve STATUS_TIMEOUT, el hilo ya no existe.
    const int64_t no_wait = 0;
    const NTSTATUS wait = worker_thread ? NtWaitForSingleObjectEx(worker_thread, KERNEL_MODE, 0, &no_wait) : 0;
    if (wait != STATUS_TIMEOUT)
        xsdk_plugin_log("Audio del viaje (%s): el hilo del reproductor ya no existe (%08X).", when, (unsigned)wait);
    else if (__atomic_load_n(&worker_running, __ATOMIC_ACQUIRE))
        xsdk_plugin_log("Audio del viaje (%s): reproductor en marcha (hilo del sistema).", when);
    else
        xsdk_plugin_log("Audio del viaje (%s): el hilo del reproductor existe pero aun no ha arrancado.", when);
}

void lsz_travel_audio_song(unsigned song)
{
    __atomic_store_n(&song_choice, song, __ATOMIC_RELEASE);
}

void lsz_travel_audio_set(bool playing)
{
    // V2.44: solo se anota; el reproductor lo ve en su próxima revisión (como mucho 50 ms después).
    __atomic_store_n(&requested, playing, __ATOMIC_RELEASE);
}

void lsz_effects_prepare(void)
{
    if (!__atomic_load_n(&fx_wanted, __ATOMIC_RELAXED)) __atomic_store_n(&fx_wanted, true, __ATOMIC_RELEASE);
}

bool lsz_effect_play(unsigned effect, unsigned volume)
{
    return lsz_fx_request(&fx, effect, volume);
}
#else
void lsz_travel_audio_start(void) {}
void lsz_travel_audio_report(const char *when) { xsdk_plugin_log("Audio del viaje (%s): esta version no trae reproductor (SinAudio).", when); }
void lsz_travel_audio_set(bool playing) { (void)playing; }
void lsz_travel_audio_song(unsigned song) { (void)song; }
void lsz_effects_prepare(void) {}
bool lsz_effect_play(unsigned effect, unsigned volume) { (void)effect; (void)volume; return false; }
#endif
