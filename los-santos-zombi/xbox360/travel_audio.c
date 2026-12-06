#include <stddef.h>
#include "xsdk/plugin.h"
#include "travel_audio.h"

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
enum { PCM_SIZE = 2302848, PCM_SAMPLES = PCM_SIZE / 2, FRAME = 256, CHANNELS = 6, FRAME_COUNT = 8 };

static HANDLE wake_event;
static bool requested;
static unsigned char callback_busy;
static uint8_t *track;
static uint32_t *frames;
static uint32_t driver, generation, cursor, frame_index;
// The kernel retains the descriptor for as long as the client is registered.
// A descriptor local to audio_worker would become invalid after that iteration.
static XAUDIO_RENDER_DRIVER_CLIENT render_client;

static int32_t sample_at(uint32_t index)
{
    unsigned i = index * 2;
    uint32_t value = track[i] | ((uint32_t)track[i + 1] << 8);
    return value < 32768 ? (int32_t)value : (int32_t)value - 65536;
}

// Convert signed PCM to the float bits expected by the render driver at half gain.
static uint32_t sample_bits(int32_t sample)
{
    if (!sample) return 0;
    uint32_t magnitude = (uint32_t)(sample < 0 ? -sample : sample);
    unsigned power = 31u - (unsigned)__builtin_clz(magnitude);
    return (sample < 0 ? UINT32_C(0x80000000) : 0) |
           ((111u + power) << 23) | ((magnitude << (23u - power)) & 0x7fffffu);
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
    bool playing = __atomic_load_n(&requested, __ATOMIC_RELAXED);
    for (unsigned i = 0; i < FRAME; i += 2) {
        uint32_t next = cursor + 1 == PCM_SAMPLES ? 0 : cursor + 1;
        int32_t value = playing ? sample_at(cursor) : 0;
        uint32_t a = sample_bits(value);
        uint32_t b = playing ? sample_bits((value + sample_at(next)) / 2) : 0;
        frame[i] = frame[FRAME + i] = a;
        frame[i + 1] = frame[FRAME + i + 1] = b;
        if (playing) cursor = next;
    }
    (void)XAudioSubmitRenderDriverFrame(handle, (const float *)frame);
    __atomic_clear(&callback_busy, __ATOMIC_RELEASE);
}

static bool load_track(void)
{
    if (track) return true;
    // Primero en Music (V2.35); si no, en el sitio antiguo (suelta en la carpeta), avisando en el registro.
#define TRACK(root) root SOUND_FOLDER "\\Music\\LSZ-Rumbo-al-desierto.pcm",
#define OLD_TRACK(root) root SOUND_FOLDER "\\LSZ-Rumbo-al-desierto.pcm",
    static const char *const paths[] = { SOUND_ROOTS(TRACK) SOUND_ROOTS(OLD_TRACK) };
#undef TRACK
#undef OLD_TRACK
    enum { NEW_PATHS = sizeof paths / sizeof paths[0] / 2 };
    for (unsigned i = 0; i < sizeof paths / sizeof paths[0]; ++i) {
        IO_STATUS_BLOCK io;
        HANDLE file = 0;
        if (!open_sound_path(paths[i], &file, FILE_OPEN, FILE_NON_DIRECTORY_FILE)) continue;
        uint8_t *data = MmAllocatePhysicalMemoryEx(0, PCM_SIZE, PAGE_READWRITE, 0, UINT32_MAX, 0);
        bool valid = false;
        if (data) {
            const uint64_t at = 0;
            NTSTATUS status = NtReadFile(file, 0, NULL, NULL, &io, data, PCM_SIZE, &at);
            valid = NT_SUCCESS(status) && io.information == PCM_SIZE;
        }
        (void)NtClose(file);
        if (valid) {
            track = data;
            xsdk_plugin_log("Audio del viaje: cancion encontrada en %s", paths[i]);
            if (i >= NEW_PATHS)
                xsdk_plugin_log("Audio del viaje: aviso, muevela a la subcarpeta Music.");
            return true;
        }
        xsdk_plugin_log("Audio del viaje: %s existe pero no mide %u bytes.", paths[i], (unsigned)PCM_SIZE);
        if (data) MmFreePhysicalMemory(0, data);
    }
    return false;
}

static void audio_worker(void)
{
    for (;;) {
        (void)NtWaitForSingleObjectEx(wake_event, USER_MODE, 0, NULL);
        if (!__atomic_load_n(&requested, __ATOMIC_ACQUIRE)) {
            uint32_t handle = __atomic_exchange_n(&driver, 0, __ATOMIC_ACQ_REL);
            if (handle) {
                const int64_t delay = -10000;
                while (__atomic_test_and_set(&callback_busy, __ATOMIC_ACQUIRE))
                    (void)KeDelayExecutionThread(KERNEL_MODE, 0, &delay);
                __atomic_clear(&callback_busy, __ATOMIC_RELEASE);
                (void)XAudioUnregisterRenderDriverClient(handle);
            }
            continue;
        }
        if (__atomic_load_n(&driver, __ATOMIC_ACQUIRE)) continue;
        xsdk_plugin_log("Audio del viaje: pedido; cargando el archivo PCM.");
        if (!load_track()) {
            xsdk_plugin_log("Audio del viaje: archivo PCM ausente o incompleto en LSZ Music and Sounds.");
            continue;
        }
        xsdk_plugin_log("Audio del viaje: archivo cargado; preparando el bufer.");
        const unsigned words = FRAME_COUNT * FRAME * CHANNELS;
        if (!frames) {
            frames = MmAllocatePhysicalMemoryEx(0, words * sizeof(*frames), PAGE_READWRITE, 0, UINT32_MAX, 0);
            if (!frames) continue;
            for (unsigned i = 0; i < words; ++i) frames[i] = 0;
        }
        if (!__atomic_load_n(&requested, __ATOMIC_ACQUIRE)) continue;
        cursor = frame_index = 0;
        render_client.callback = audio_frame;
        render_client.context = __atomic_add_fetch(&generation, 1, __ATOMIC_RELAXED);
        uint32_t handle = 0;
        xsdk_plugin_log("Audio del viaje: registrando la pista en el mezclador del sistema...");
        uint32_t result = XAudioRegisterRenderDriverClient(&render_client, &handle);
        if (result || !handle) {
            xsdk_plugin_log("Audio del viaje: el mezclador rechazo la pista (%08X).", (unsigned)result);
            continue;
        }
        __atomic_store_n(&driver, handle, __ATOMIC_RELEASE);
        xsdk_plugin_log("Audio del viaje: pista iniciada.");
    }
}

static void audio_thread_entry(void *first, void *second)
{
    (void)first;
    (void)second;
    audio_worker();
}

void lsz_travel_audio_start(void)
{
    HANDLE event = 0, thread = 0;
    uint32_t id = 0;
    if (!NT_SUCCESS(NtCreateEvent(&event, NULL, SYNCHRONIZATION_EVENT, 0))) return;
    __atomic_store_n(&wake_event, event, __ATOMIC_RELEASE);
    if (!NT_SUCCESS(ExCreateThread(&thread, 32 * 1024, &id, (void *)audio_thread_entry, NULL, NULL, 0))) {
        __atomic_store_n(&wake_event, 0, __ATOMIC_RELEASE);
        (void)NtClose(event);
    } else (void)NtClose(thread);
}

void lsz_travel_audio_set(bool playing)
{
    HANDLE event = __atomic_load_n(&wake_event, __ATOMIC_ACQUIRE);
    if (event && __atomic_exchange_n(&requested, playing, __ATOMIC_ACQ_REL) != playing)
        (void)NtSetEvent(event, NULL);
}
#else
void lsz_travel_audio_start(void) {}
void lsz_travel_audio_set(bool playing) { (void)playing; }
#endif
