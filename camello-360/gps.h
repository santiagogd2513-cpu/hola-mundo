/*
 * Camello 360 V1.4: GPS hablado.
 *
 * Opción del menú rojo (B sostenida en el carro): «GPS hablado», apagado por defecto.
 *
 * Las voces son archivos PCM en «Camello 360\GPS» (USB o disco duro), uno por frase, con el formato de los efectos
 * de Los Santos Zombi («LSZA», 24000 Hz, mono). Se oyen con el mismo reproductor de LSZ (el que ya sonó en la consola
 * con la música del viaje): se mezclan directo en la salida de audio de la consola, sin tocar los rel ni los AWC del
 * juego. Si falta una frase, esa frase no suena y ya (el juego no se entera).
 *   - Volumen al 65 % (el de LSZ sonaba muy fuerte).
 *   - Se carga solo la frase que va a sonar (dos búferes de 256 KB), no todas en memoria.
 *   - El reproductor se engancha al audio solo mientras habla y se suelta a los 3 s de silencio.
 *
 * Los giros: GENERATE_DIRECTIONS_TO_COORD, la misma función que usa el juego en la misión trevor3 para que Trevor
 * diga «izquierda / derecha / derecho / por ahí no». Allí: 3 = izquierda, 4 = derecha, 5 = derecho, 1 y 6-8 = vas mal,
 * 0 y 2 = nada que decir. El último valor es la distancia (metros) al próximo cruce.
 *   - Giro: «En 400 metros…» (entre 420 y 330 m), «En 200 metros…» (entre 220 y 140 m) y «Gira…» a 50 m o menos.
 *     Por distancia, a cualquier velocidad.
 *   - Vas mal más de 1,5 s: «Recalculando»; más de 8 s: «Da la vuelta cuando puedas». Al volver: «Sigue derecho».
 *   - Destino: la ruta del trabajo de Camello o, si no hay trabajo, la marca que pones en el mapa.
 *   - Llegadas: parada y terminal (bus), destino (camión y marca del mapa).
 * Las de «Mantente a la derecha / izquierda» no se usan todavía: en el juego no hay un número que las pida seguro.
 */

/* ---------------------------------------------------------------- el reproductor (hilo aparte) */

/* Las frases (enum GpsClip) están en camello.h: los trabajos también las usan. */
static const char *const gps_files[GPS_CLIPS] = {
    "gps_400_der.pcm", "gps_400_izq.pcm", "gps_200_der.pcm", "gps_200_izq.pcm", "gps_ya_der.pcm", "gps_ya_izq.pcm",
    "gps_mant_der.pcm", "gps_mant_izq.pcm", "gps_derecho.pcm", "gps_vuelta.pcm", "gps_recalc.pcm", "gps_inicio.pcm",
    "gps_destino.pcm", "gps_parada.pcm", "gps_terminal.pcm",
};

#define GPS_FOLDER "Camello 360\\GPS\\"
static const char *const gps_roots[] = {
    "\\Device\\Harddisk0\\Partition1\\", "\\Device\\Mass0\\", "\\Device\\Mass1\\", "\\Device\\Mass2\\",
};

enum {
    GA_FRAME = 256, GA_CHANNELS = 6, GA_FRAMES = 8, GA_HEADER = 16,
    GA_BUFFER = 256 * 1024,       // unos 5,4 s a 24000 Hz mono
    GA_VOLUME = 166,              // 65 % (de 256)
    GA_IDLE_POLLS = 150,          // 150 × 20 ms = 3 s callado: se suelta el audio
};

static struct {
    uint32_t want;                // lo escribe el juego: (número de pedido << 8) | frase
    uint32_t taken;               // el último pedido que vio el reproductor
    uint8_t *buffer[2];
    uint8_t next;                 // el búfer donde se carga la próxima frase
    const int16_t *data;          // lo que suena (lo lee el mezclador)
    uint32_t length, pos;
    bool active;
    uint32_t *frames;
    uint32_t frame_index, driver, generation;
    unsigned char busy;
    unsigned idle;
    bool missing_told[GPS_CLIPS];
    bool no_memory_told;
    XAUDIO_RENDER_DRIVER_CLIENT client;  // el sistema lo guarda mientras está registrado: no puede ser local
} ga;

/* Muestra con signo → bits del float que pide la salida de audio (1.0 = máximo). Sin coma flotante. */
static uint32_t ga_sample_bits(int32_t sample)
{
    if (!sample) return 0;
    const uint32_t magnitude = (uint32_t)(sample < 0 ? -sample : sample);
    const unsigned power = 31u - (unsigned)__builtin_clz(magnitude);
    return (sample < 0 ? UINT32_C(0x80000000) : 0) | ((112u + power) << 23) | ((magnitude << (23u - power)) & 0x7fffffu);
}

static void ga_frame(const uint32_t *context)
{
    if (__atomic_test_and_set(&ga.busy, __ATOMIC_ACQUIRE)) return;
    const uint32_t handle = __atomic_load_n(&ga.driver, __ATOMIC_ACQUIRE);
    if (!handle || !context || *context != __atomic_load_n(&ga.generation, __ATOMIC_RELAXED)) {
        __atomic_clear(&ga.busy, __ATOMIC_RELEASE);
        return;
    }
    uint32_t *frame = ga.frames + (ga.frame_index++ % GA_FRAMES) * GA_FRAME * GA_CHANNELS;
    bool on = __atomic_load_n(&ga.active, __ATOMIC_ACQUIRE);
    for (unsigned i = 0; i < GA_FRAME; ++i) {
        int32_t s = 0;
        if (on) {
            // 24000 Hz → 48000 Hz: cada muestra da dos; la segunda es el promedio con la siguiente.
            const uint32_t index = ga.pos >> 1;
            s = ga.data[index];
            if ((ga.pos & 1) && index + 1 < ga.length) s = (s + ga.data[index + 1]) / 2;
            s = s * GA_VOLUME / 256;
            if ((++ga.pos >> 1) >= ga.length) {
                on = false;
                __atomic_store_n(&ga.active, false, __ATOMIC_RELEASE);
            }
        }
        frame[i] = frame[GA_FRAME + i] = ga_sample_bits(s);  // izquierda y derecha
    }
    (void)XAudioSubmitRenderDriverFrame(handle, (const float *)frame);
    __atomic_clear(&ga.busy, __ATOMIC_RELEASE);
}

static void ga_wait_idle(void)
{
    const int64_t delay = -10000;
    while (__atomic_test_and_set(&ga.busy, __ATOMIC_ACQUIRE)) (void)KeDelayExecutionThread(KERNEL_MODE, 0, &delay);
    __atomic_clear(&ga.busy, __ATOMIC_RELEASE);
}

static bool ga_open(const char *path, HANDLE *file)
{
    uint16_t length = 0;
    while (path[length]) ++length;
    ANSI_STRING name = { .length = length, .maximum_length = (uint16_t)(length + 1), .pointer = (char *)path };
    OBJECT_ATTRIBUTES attributes = { .name = &name };
    IO_STATUS_BLOCK io;
    return NT_SUCCESS(NtCreateFile(file, GENERIC_READ | SYNCHRONIZE, &attributes, &io, NULL, FILE_ATTRIBUTE_NORMAL,
                                   FILE_SHARE_READ | FILE_SHARE_WRITE, FILE_OPEN,
                                   FILE_SYNCHRONOUS_IO_NONALERT | FILE_NON_DIRECTORY_FILE));
}

/* Carga una frase en `out`. Devuelve las muestras (0 si no está o no es LSZA de 24000 Hz mono). */
static uint32_t ga_load(unsigned clip, uint8_t *out)
{
    for (unsigned r = 0; r < sizeof gps_roots / sizeof *gps_roots; ++r) {
        char path[128];
        unsigned n = 0;
        for (const char *c = gps_roots[r]; *c && n < 60; ++c) path[n++] = *c;
        for (const char *c = GPS_FOLDER; *c && n < 90; ++c) path[n++] = *c;
        for (const char *c = gps_files[clip]; *c && n < 126; ++c) path[n++] = *c;
        path[n] = 0;
        HANDLE file = 0;
        if (!ga_open(path, &file)) continue;
        uint8_t header[GA_HEADER];
        IO_STATUS_BLOCK io;
        io.information = 0;
        uint64_t at = 0;
        NTSTATUS status = NtReadFile(file, 0, NULL, NULL, &io, header, GA_HEADER, &at);
        const uint32_t rate = header[4] | (header[5] << 8) | ((uint32_t)header[6] << 16);
        if (!NT_SUCCESS(status) || io.information < GA_HEADER || header[0] != 'L' || header[1] != 'S' ||
            header[2] != 'Z' || header[3] != 'A' || rate != 24000 || header[8] != 1) {
            xsdk_plugin_log("Camello GPS: %s no es LSZA de 24000 Hz mono.", path);
            (void)NtClose(file);
            return 0;
        }
        uint32_t got = 0;
        at = GA_HEADER;
        while (got < GA_BUFFER) {
            io.information = 0;
            status = NtReadFile(file, 0, NULL, NULL, &io, out + got, GA_BUFFER - got, &at);
            if (!NT_SUCCESS(status) || !io.information) break;
            got += io.information;
            at += io.information;
        }
        (void)NtClose(file);
        got &= ~UINT32_C(1);
        for (uint32_t i = 0; i + 1 < got; i += 2) {  // del archivo (little endian) a la consola (big endian)
            const uint8_t low = out[i];
            out[i] = out[i + 1];
            out[i + 1] = low;
        }
        return got / 2;
    }
    if (!ga.missing_told[clip]) {
        ga.missing_told[clip] = true;
        xsdk_plugin_log("Camello GPS: no encontre %s en " GPS_FOLDER " (USB o disco duro).", gps_files[clip]);
    }
    return 0;
}

static void ga_unregister(void)
{
    const uint32_t handle = __atomic_exchange_n(&ga.driver, 0, __ATOMIC_ACQ_REL);
    if (!handle) return;
    ga_wait_idle();
    (void)XAudioUnregisterRenderDriverClient(handle);
}

static bool ga_memory(void)
{
    if (ga.frames && ga.buffer[0] && ga.buffer[1]) return true;
    const unsigned words = GA_FRAMES * GA_FRAME * GA_CHANNELS;
    if (!ga.frames) {
        ga.frames = MmAllocatePhysicalMemoryEx(0, words * sizeof *ga.frames, PAGE_READWRITE, 0, UINT32_MAX, 0);
        if (ga.frames) for (unsigned i = 0; i < words; ++i) ga.frames[i] = 0;
    }
    for (unsigned b = 0; b < 2; ++b)
        if (!ga.buffer[b]) ga.buffer[b] = MmAllocatePhysicalMemoryEx(0, GA_BUFFER, PAGE_READWRITE, 0, UINT32_MAX, 0);
    if (ga.frames && ga.buffer[0] && ga.buffer[1]) return true;
    if (!ga.no_memory_told) xsdk_plugin_log("Camello GPS: sin memoria para el reproductor.");
    ga.no_memory_told = true;
    return false;
}

static void ga_worker(void)
{
    const int64_t tick = -200000;  // 20 ms
    for (;;) {
        (void)KeDelayExecutionThread(KERNEL_MODE, 0, &tick);
        const uint32_t want = __atomic_load_n(&ga.want, __ATOMIC_ACQUIRE);
        const bool playing = __atomic_load_n(&ga.active, __ATOMIC_ACQUIRE);
        // Una frase pedida: espera a que termine la que suena (no se cortan) y la más nueva gana.
        if ((want >> 8) != (ga.taken >> 8) && !playing) {
            ga.taken = want;
            const unsigned clip = want & 255u;
            if (clip < GPS_CLIPS && ga_memory()) {
                uint8_t *buffer = ga.buffer[ga.next];
                const uint32_t length = ga_load(clip, buffer);
                if (length) {
                    ga.next ^= 1u;
                    ga.data = (const int16_t *)buffer;
                    ga.length = length;
                    ga.pos = 0;
                    __atomic_store_n(&ga.active, true, __ATOMIC_RELEASE);
                    ga.idle = 0;
                }
            }
        }
        if (__atomic_load_n(&ga.active, __ATOMIC_ACQUIRE)) {
            ga.idle = 0;
            if (__atomic_load_n(&ga.driver, __ATOMIC_ACQUIRE)) continue;
            ga.client.callback = ga_frame;
            ga.client.context = __atomic_add_fetch(&ga.generation, 1, __ATOMIC_RELAXED);
            uint32_t handle = 0;
            const uint32_t result = XAudioRegisterRenderDriverClient(&ga.client, &handle);
            if (result || !handle) {
                xsdk_plugin_log("Camello GPS: el audio de la consola no acepto la voz (%08X).", (unsigned)result);
                __atomic_store_n(&ga.active, false, __ATOMIC_RELEASE);
                continue;
            }
            ga.frame_index = 0;
            __atomic_store_n(&ga.driver, handle, __ATOMIC_RELEASE);
        } else if (__atomic_load_n(&ga.driver, __ATOMIC_ACQUIRE) && ++ga.idle >= GA_IDLE_POLLS) {
            ga_unregister();
        }
    }
}

static void ga_thread_entry(void *first, void *second)
{
    (void)first;
    (void)second;
    ga_worker();
}

/* Como en LSZ V2.43: hilo del sistema (si no, la consola lo termina al cerrar el dashboard para abrir GTA V). */
static void gps_audio_start(void)
{
    enum { CREATE_SYSTEM_THREAD = 0x2, HARDWARE_THREAD_SHIFT = 24, AUDIO_HARDWARE_THREAD = 2 };
    HANDLE thread = 0;
    uint32_t id = 0;
    const uint32_t flags = CREATE_SYSTEM_THREAD | (1u << AUDIO_HARDWARE_THREAD) << HARDWARE_THREAD_SHIFT;
    const NTSTATUS status = ExCreateThread(&thread, 32 * 1024, &id, (void *)ga_thread_entry, NULL, NULL, flags);
    if (!NT_SUCCESS(status)) xsdk_plugin_log("Camello GPS: el reproductor no arranco (%08X).", (unsigned)status);
}

/* Lo llama el juego: pide una frase (la más nueva reemplaza a la que esté esperando). */
static void ga_say(unsigned clip)
{
    const uint32_t want = __atomic_load_n(&ga.want, __ATOMIC_RELAXED);
    __atomic_store_n(&ga.want, (((want >> 8) + 1u) << 8) | (clip & 255u), __ATOMIC_RELEASE);
}

/* ---------------------------------------------------------------- los avisos (hilo del juego) */

enum { GPS_CHECK_MS = 250, GPS_GRACE_MS = 4000 };

static struct {
    bool enabled;
    uint32_t check_at;
    bool have, waypoint, arrived;
    uint32_t blip, new_at;
    int32_t dx, dy, dz, left;     // destino (m) y cuánto faltaba (m)
    uint8_t man_code, said;       // giro en curso; said: 1 = 400 m, 2 = 200 m, 4 = ya
    int32_t man_dist;
    uint32_t bad_since;
    bool recalc_said, turn_said;
} gps = {.enabled = true};  // V1.15: prendido desde el principio (se apaga en el menú rojo)

static int32_t gps_meters(uint32_t raw) { return fuel_fixed(raw) / 16; }

static void gps_say(unsigned clip)
{
    if (gps.enabled) ga_say(clip);
}

static void gps_forget(void)
{
    gps.have = gps.waypoint = gps.arrived = false;
    gps.blip = 0;
    gps.man_code = gps.said = 0;
    gps.bad_since = 0;
    gps.recalc_said = gps.turn_said = false;
}

static void gps_pause(void) { gps_forget(); }

static void gps_reset(void)
{
    const bool enabled = gps.enabled;  // la opción sobrevive al cambio de título; lo demás no
    for (unsigned i = 0; i < sizeof gps; ++i) ((unsigned char *)&gps)[i] = 0;
    gps.enabled = enabled;
}

/* Llamados desde los trabajos (jobs.h). */
static void gps_event(unsigned clip)
{
    gps_say(clip);
    if (clip == GPS_INICIO) gps_forget();
    else gps.arrived = true;  // ya se dijo la llegada: que la marca del mapa no la repita
}

static bool gps_destination(uint32_t *blip, bool *waypoint)
{
    *waypoint = false;
    *blip = 0;
    if (job.active && job.blip && CALL(CN_BLIP_EXISTS, job.blip)) {
        *blip = job.blip;
        return true;
    }
    if (job.active) return false;  // trabajo sin flecha (esperando en el paradero, por ejemplo)
    const uint32_t b = CALL(CN_FIRST_BLIP, CALL0(CN_WAYPOINT_ID));
    if (!b || !CALL(CN_BLIP_EXISTS, b)) return false;
    *blip = b;
    *waypoint = true;
    return true;
}

static void gps_tick(uint32_t time, uint32_t car, bool driver)
{
    if (!gps.enabled || !car || !driver) {
        gps_forget();
        return;
    }
    if ((int32_t)(time - gps.check_at) < 0) return;
    gps.check_at = time + GPS_CHECK_MS;

    uint32_t here_raw[3];
    fuel_position(car, here_raw);
    const int32_t hx = gps_meters(here_raw[0]), hy = gps_meters(here_raw[1]);

    uint32_t blip = 0;
    bool waypoint = false;
    if (!gps_destination(&blip, &waypoint)) {
        // La marca del mapa desapareció (el juego la quita al llegar): si ya casi estabas, «Llegaste».
        if (gps.have && gps.waypoint && !gps.arrived && gps.left < 120) gps_say(GPS_DESTINO);
        gps_forget();
        return;
    }
    uint32_t point[4] = {0};
    invoke_with_result(CN_BLIP_POS, (uint32_t[]){blip}, 1, point);
    const int32_t dx = gps_meters(point[0]), dy = gps_meters(point[1]), dz = gps_meters(point[2]);
    if (!gps.have || blip != gps.blip || job_meters(dx, dy, gps.dx, gps.dy) > 30) {
        const bool fresh = !gps.have || gps.waypoint != waypoint || (waypoint && blip != gps.blip);
        gps_forget();
        gps.have = true;
        gps.blip = blip;
        gps.waypoint = waypoint;
        gps.new_at = time;
        if (fresh && waypoint) gps_say(GPS_INICIO);  // los trabajos lo dicen ellos al empezar
    }
    gps.dx = dx;
    gps.dy = dy;
    gps.dz = dz;
    gps.left = (int32_t)job_meters(hx, hy, dx, dy);

    if (gps.waypoint && !gps.arrived && gps.left < 30) {
        gps.arrived = true;
        gps_say(GPS_DESTINO);
        return;
    }
    if (gps.left < 60) return;  // ya llegando: ni giros ni «vas mal»

    uint32_t code = 0, unknown = 0, next_raw = 0;
    CALL(CN_DIRECTIONS, fuel_int_f(dx), fuel_int_f(dy), fuel_int_f(dz), 0,
         (uintptr_t)&code, (uintptr_t)&unknown, (uintptr_t)&next_raw);
    const int32_t next = gps_meters(next_raw);

    // Vas mal (1, 6, 7, 8): «Recalculando» y, si sigue, «Da la vuelta cuando puedas».
    if (code == 1 || (code >= 6 && code <= 8)) {
        gps.man_code = (uint8_t)code;
        gps.said = 0;
        if ((uint32_t)(time - gps.new_at) < GPS_GRACE_MS) return;  // el juego aún está calculando la ruta
        if (!gps.bad_since) gps.bad_since = time ? time : 1;
        const uint32_t bad = time - gps.bad_since;
        if (!gps.recalc_said && bad >= 1500 && fuel_fixed(CALL(CN_SPEED, car)) > 3 * 16) {
            gps.recalc_said = true;
            gps_say(GPS_RECALC);
        } else if (!gps.turn_said && bad >= 8000) {
            gps.turn_said = true;
            gps_say(GPS_VUELTA);
        }
        return;
    }
    if (gps.bad_since) {
        gps.bad_since = 0;
        if (gps.recalc_said && code == 5) gps_say(GPS_DERECHO);  // ya vas bien otra vez
        gps.recalc_said = gps.turn_said = false;
    }

    if (code != 3 && code != 4) {
        gps.man_code = (uint8_t)code;
        gps.said = 0;
        return;
    }
    const bool right = code == 4;
    if (code != gps.man_code || next > gps.man_dist + 60) {
        // Un giro nuevo: lo que ya pasó de largo no se dice (empezaste a 250 m: no hay «En 400 metros»).
        gps.man_code = (uint8_t)code;
        gps.said = 0;
        if (next < 330) gps.said |= 1;
        if (next < 140) gps.said |= 2;
    }
    gps.man_dist = next;
    if (!(gps.said & 4) && next <= 50) {
        gps.said = 7;
        gps_say(right ? GPS_YA_DER : GPS_YA_IZQ);
    } else if (!(gps.said & 2) && next <= 220) {
        gps.said |= 3;
        gps_say(right ? GPS_200_DER : GPS_200_IZQ);
    } else if (!(gps.said & 1) && next <= 420) {
        gps.said |= 1;
        gps_say(right ? GPS_400_DER : GPS_400_IZQ);
    }
}

static void gps_toggle(void)
{
    gps.enabled = !gps.enabled;
    gps_forget();
    job_help(gps.enabled ? "GPS hablado: prendido. Las voces van en la carpeta «Camello 360\\GPS»."
                         : "GPS hablado: apagado.");
}
