/*
 * Capturas de pantalla: de la imagen que la GPU manda a la tele a un BMP de 24 bits guardado en Capturas/ de la
 * primera unidad en la que se pueda escribir (Hdd1 primero). Igual en la consola y en las pruebas de Linux; cada
 * plataforma solo dice dónde está la imagen (screen_capture en xbox.c y host.c).
 */
#include "capture.h"
#include "jpeg.h"

/* tiled_index comes from libxenon:drivers/console/console.c:60-61 (via xsdk's tests/tiled_index.h), which carries
 * this notice:
 *
 * Copyright 2009  Georg Lukas <georg@op-co.de>
 *
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *     * Redistributions of source code must retain the above copyright
 *       notice, this list of conditions and the following disclaimer.
 *     * Redistributions in binary form must reproduce the above copyright
 *       notice, this list of conditions and the following disclaimer in the
 *       documentation and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT HOLDER OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF
 * THE POSSIBILITY OF SUCH DAMAGE.
 */
uint32_t tiled_index(uint32_t x, uint32_t y, uint32_t width)
{
    return ((y >> 5) * 32 * width + ((x >> 5) << 10) + (x & 3) + ((y & 1) << 2) + (((x & 31) >> 2) << 3) +
               (((y & 31) >> 1) << 6)) ^
        ((y & 8) << 2);
}

enum { HEADER_BYTES = 54, MAX_NUMBER = 9999, SMALL_CHUNK = 128 * 1024 };

uint64_t capture_bytes(uint32_t width, uint32_t height)
{
    return HEADER_BYTES + (uint64_t)((width * 3 + 3) & ~3u) * height;
}

static void put16(uint8_t *at, uint32_t value)
{
    at[0] = (uint8_t)value;
    at[1] = (uint8_t)(value >> 8);
}

static void put32(uint8_t *at, uint32_t value)
{
    put16(at, value);
    put16(at + 2, value >> 16);
}

/* «<unidad>/Capturas/captura-0007.bmp» (o .jpg), el primer número que no tenga ni BMP ni JPG. */
bool capture_name(char *path, unsigned capacity, bool jpeg)
{
    static unsigned next = 1;
    for (unsigned drive = 0; drive < drive_count(); ++drive) {
        if (drive_read_only(drive) || !drive_present(drive)) continue;
        char folder[512];
        if (!platform_path(drive, "Capturas", folder, sizeof folder)) continue;
        fs_make_directory(folder);  /* si ya existe, falla y no importa */
        Info info;
        if (!fs_info(folder, &info) || !info.directory) continue;
        for (; next <= MAX_NUMBER; ++next) {
            char name[32] = "Capturas/captura-0000.jpg";
            unsigned n = next;
            for (unsigned i = 0; i < 4; ++i, n /= 10) name[20 - i] = (char)('0' + n % 10);
            if (!platform_path(drive, name, path, capacity)) break;
            if (fs_info(path, &info)) continue;
            name[22] = 'b', name[23] = 'm', name[24] = 'p';
            if (!platform_path(drive, name, path, capacity)) break;
            if (fs_info(path, &info)) continue;
            if (jpeg) {
                name[22] = 'j', name[23] = 'p', name[24] = 'g';
                if (!platform_path(drive, name, path, capacity)) break;
            }
            return true;
        }
        if (next > MAX_NUMBER) next = 1;  /* 9999 capturas: vuelve a empezar y reemplaza la primera */
    }
    return false;
}

static void write_header(uint8_t *header, uint32_t width, uint32_t height, uint32_t row_bytes)
{
    for (unsigned i = 0; i < HEADER_BYTES; ++i) header[i] = 0;
    header[0] = 'B';
    header[1] = 'M';
    put32(header + 2, (uint32_t)capture_bytes(width, height));
    put32(header + 10, HEADER_BYTES);
    put32(header + 14, 40);
    put32(header + 18, width);
    put32(header + 22, height);   /* positivo: de abajo hacia arriba, lo que lee cualquier visor */
    put16(header + 26, 1);
    put16(header + 28, 24);
    put32(header + 34, row_bytes * height);
    put32(header + 38, 2835);     /* 72 ppp */
    put32(header + 42, 2835);
}

/* Una fila de la pantalla a una fila del BMP. La pantalla guarda cada punto como B, G, R, A. */
static void convert_row(const Screen *screen, uint32_t y, uint8_t *out, uint32_t row_bytes)
{
    for (uint32_t x = 0; x < screen->width; ++x) {
        uint32_t index = screen->tiled ? tiled_index(x, y, screen->pitch) : y * screen->pitch + x;
        const uint8_t *pixel = screen->pixels + (uint64_t)index * 4;
        out[0] = pixel[screen->blue];
        out[1] = pixel[screen->green];
        out[2] = pixel[screen->red];
        out += 3;
    }
    for (uint32_t pad = screen->width * 3; pad < row_bytes; ++pad) *out++ = 0;
}

static bool showing(const Screen *screen)
{
    return !screen->shown || screen->shown() == screen->address;
}

enum { STRIPE_ROWS = 32, MAX_STRIPES = 4096 / STRIPE_ROWS, WAIT_LIMIT_MS = 1500 };

/* ------------------------------------------------------------------ V1.7: franjas copiadas tal cual */

/*
 * Los juegos alternan dos o tres imágenes: la tele muestra una mientras el juego dibuja en otra. Una imagen solo se
 * puede leer mientras está en la tele, y leerla toda tarda más que un cuadro. Así que se lee por franjas de 32 filas,
 * y cada franja vale solo si la imagen siguió en la tele de principio a fin; si no, se repite la próxima vez que
 * vuelva.
 * V1.7: las franjas se copian tal cual están en la tele (con las baldosas de la GPU), sin convertirlas: es varias
 * veces más rápido, así que todas salen de uno o dos cuadros seguidos aunque vayas manejando. Cada una va en su
 * pedacito de memoria (160 KB a 1280 de ancho), no en un bloque de 3 MB que con un juego pesado no hay. Se convierten
 * después, con calma. Las franjas que no quepan en memoria se leen de la tele al convertirlas, fila por fila.
 * V2.4: la pantalla tal cual son 3,7 MB y en la consola el FTP usa máximo 2. Si no cabe toda, se guarda apretada: el
 * brillo de cada punto y el color de cada cuadro de 2x2, que es lo mismo que guarda un JPG. Son 1,4 MB y sale completa
 * de un solo cuadro.
 */
typedef struct {
    const Screen *screen;
    uint32_t *raw[MAX_STRIPES];
    uint32_t kept;
    bool small;              /* V2.4: raw guarda brillo y color (1,5 bytes por punto), no los 4 bytes de la tele */
    bool give_up;            /* la imagen dejó de salir 1.5 s: lo que falte se lee sin esperar */
    bool bad[MAX_STRIPES];   /* franjas leídas sin esa garantía */
} Grab;

/* Los bytes de la franja [stripe] tal cual están en la tele: con baldosas o sin ellas, son seguidos. */
static uint32_t stripe_bytes(const Screen *screen, uint32_t stripe)
{
    uint32_t rows = STRIPE_ROWS;
    if (!screen->tiled && screen->height - stripe * STRIPE_ROWS < rows) rows = screen->height - stripe * STRIPE_ROWS;
    return screen->pitch * rows * 4;
}

static void copy_words(uint32_t *to, const uint32_t *from, uint32_t words)
{
    uint32_t i = 0;
    for (; i + 8 <= words; i += 8) {
        uint32_t a = from[i], b = from[i + 1], c = from[i + 2], d = from[i + 3];
        uint32_t e = from[i + 4], f = from[i + 5], g = from[i + 6], h = from[i + 7];
        to[i] = a, to[i + 1] = b, to[i + 2] = c, to[i + 3] = d;
        to[i + 4] = e, to[i + 5] = f, to[i + 6] = g, to[i + 7] = h;
    }
    for (; i < words; ++i) to[i] = from[i];
}

static void copy_stripe(Grab *g, uint32_t i)
{
    const uint32_t *from = (const uint32_t *)(const void *)g->screen->pixels + (uint64_t)i * STRIPE_ROWS * g->screen->pitch;
    copy_words(g->raw[i], from, stripe_bytes(g->screen, i) / 4);
}

/* Una franja apretada: 32 filas de brillo (Y) y después 16 de color (Cb) y 16 de color (Cr), a la mitad de ancho. */
static uint32_t small_bytes(const Screen *screen)
{
    return screen->width * STRIPE_ROWS + 2 * ((screen->width + 1) / 2) * (STRIPE_ROWS / 2);
}

static uint8_t to_byte(int value) { return (uint8_t)(value < 0 ? 0 : value > 255 ? 255 : value); }

/* Lee cada punto de la tele una sola vez, de a 4 bytes: la memoria de video es lenta. */
static void squeeze_stripe(Grab *g, uint32_t stripe)
{
    const Screen *screen = g->screen;
    const uint32_t *from = (const uint32_t *)(const void *)screen->pixels;
    uint32_t width = screen->width, half = (width + 1) / 2, first = stripe * STRIPE_ROWS;
    uint32_t rows = screen->height - first < STRIPE_ROWS ? screen->height - first : STRIPE_ROWS;
    uint8_t *light = (uint8_t *)g->raw[stripe], *cb = light + width * STRIPE_ROWS, *cr = cb + half * (STRIPE_ROWS / 2);
    for (uint32_t y = 0; y < rows; y += 2)
        for (uint32_t x = 0; x < width; x += 2) {
            int red = 0, green = 0, blue = 0, count = 0;
            for (uint32_t dy = 0; dy < 2 && y + dy < rows; ++dy)
                for (uint32_t dx = 0; dx < 2 && x + dx < width; ++dx) {
                    uint32_t px = x + dx, py = first + y + dy;
                    uint32_t word = from[screen->tiled ? tiled_index(px, py, screen->pitch) : py * screen->pitch + px];
                    const uint8_t *pixel = (const uint8_t *)&word;
                    int b = pixel[screen->blue], gr = pixel[screen->green], r = pixel[screen->red];
                    light[(y + dy) * width + px] = (uint8_t)((19595 * r + 38470 * gr + 7471 * b + 32768) >> 16);
                    red += r, green += gr, blue += b, ++count;
                }
            if (count == 2) red *= 2, green *= 2, blue *= 2;  /* el borde de una imagen de medida impar */
            else if (count == 1) red *= 4, green *= 4, blue *= 4;
            uint32_t at = y / 2 * half + x / 2;
            cb[at] = to_byte(128 + ((-11059 * red - 21709 * green + 32768 * blue + (1 << 17)) >> 18));
            cr[at] = to_byte(128 + ((32768 * red - 27439 * green - 5329 * blue + (1 << 17)) >> 18));
        }
}

/* Una fila apretada otra vez a B, G, R. */
static void open_row(const Grab *g, uint32_t y, uint8_t *out, uint32_t row_bytes)
{
    uint32_t width = g->screen->width, half = (width + 1) / 2, row = y % STRIPE_ROWS;
    const uint8_t *base = (const uint8_t *)g->raw[y / STRIPE_ROWS];
    const uint8_t *light = base + row * width, *cb = base + width * STRIPE_ROWS + row / 2 * half;
    const uint8_t *cr = cb + half * (STRIPE_ROWS / 2);
    for (uint32_t x = 0; x < width; ++x, out += 3) {
        int l = light[x] * 65536 + 32768, b = cb[x / 2] - 128, r = cr[x / 2] - 128;
        out[0] = to_byte((l + 116130 * b) >> 16);
        out[1] = to_byte((l - 22554 * b - 46802 * r) >> 16);
        out[2] = to_byte((l + 91881 * r) >> 16);
    }
    for (uint32_t pad = width * 3; pad < row_bytes; ++pad) *out++ = 0;
}

static void save_stripe(Grab *g, uint32_t i)
{
    if (g->small) squeeze_stripe(g, i);
    else copy_stripe(g, i);
}

static void grab_free(Grab *g)
{
    while (g->kept)
        --g->kept, memory_give(g->raw[g->kept], g->small ? small_bytes(g->screen) : stripe_bytes(g->screen, g->kept));
}

/* Toma memoria para todas las franjas (tal cual o, si no caben, apretadas) y las copia. */
static void grab_take(Grab *g, const Screen *screen)
{
    uint32_t stripes = (screen->height + STRIPE_ROWS - 1) / STRIPE_ROWS, left;
    g->screen = screen;
    g->kept = 0;
    g->small = false;
    g->give_up = false;
    for (uint32_t i = 0; i < stripes; ++i) g->bad[i] = false;
    while (g->kept < stripes && (g->raw[g->kept] = memory_take(stripe_bytes(screen, g->kept)))) ++g->kept;
    if (g->kept < stripes) {
        grab_free(g);
        g->small = true;
        while (g->kept < stripes && (g->raw[g->kept] = memory_take(small_bytes(screen)))) ++g->kept;
    }
    bool done[MAX_STRIPES];
    for (uint32_t i = 0; i < g->kept; ++i) done[i] = false;
    left = g->kept;
    uint64_t last_seen = clock_now();
    while (left && !g->give_up) {
        bool progress = false;
        for (uint32_t i = 0; i < g->kept; ++i) {
            if (done[i] || !showing(screen)) continue;
            save_stripe(g, i);
            if (!showing(screen)) continue;  /* el juego la cambió a mitad: no vale */
            done[i] = true;
            --left;
            progress = true;
        }
        if (progress) last_seen = clock_now();
        else if (clock_now() - last_seen > (uint64_t)WAIT_LIMIT_MS * 10000) g->give_up = true;
        else thread_sleep(1);
    }
    for (uint32_t i = 0; i < g->kept; ++i)
        if (!done[i]) save_stripe(g, i), g->bad[i] = true;
}

/* La fila [y] convertida: de su franja copiada, o de la tele esperando a que esté. */
static void grab_row(Grab *g, uint32_t y, uint8_t *out, uint32_t row_bytes)
{
    uint32_t stripe = y / STRIPE_ROWS;
    if (stripe < g->kept && g->small) {
        open_row(g, y, out, row_bytes);
        return;
    }
    if (stripe < g->kept) {
        Screen still = *g->screen;  /* la franja copiada es como una tele de 32 filas que ya no cambia */
        still.pixels = (const uint8_t *)g->raw[stripe];
        convert_row(&still, y % STRIPE_ROWS, out, row_bytes);
        return;
    }
    uint64_t waited = clock_now();
    while (!g->give_up) {
        if (showing(g->screen)) {
            convert_row(g->screen, y, out, row_bytes);
            if (showing(g->screen)) return;
        }
        if (clock_now() - waited > (uint64_t)WAIT_LIMIT_MS * 10000) g->give_up = true;
        else thread_sleep(1);
    }
    convert_row(g->screen, y, out, row_bytes);
    g->bad[stripe] = true;
}

/* V1.8: si la plataforma congeló el juego para la captura, se suelta apenas la imagen está copiada (antes de
   convertirla y comprimirla, que es lo lento). Si no cupo toda en memoria, el resto se lee de la tele al convertir,
   así que el juego sigue congelado hasta la última fila: la pausa es más larga, pero la foto sale de un cuadro. */
static void release(const Screen *screen)
{
    if (screen->release) screen->release();
}

static void release_if_copied(const Grab *g)
{
    if (g->kept == (g->screen->height + STRIPE_ROWS - 1) / STRIPE_ROWS) release(g->screen);
}

/* Devuelve la memoria y cuántas franjas salieron sin garantía (0 es una captura limpia). */
static uint32_t grab_give(Grab *g)
{
    uint32_t stripes = (g->screen->height + STRIPE_ROWS - 1) / STRIPE_ROWS, bad = 0;
    for (uint32_t i = 0; i < stripes; ++i) bad += g->bad[i];
    grab_free(g);
    return bad;
}

/* ------------------------------------------------------------------ BMP */

uint32_t capture_copy_ms, capture_copy_tries;
bool capture_whole = true;
static bool whole_too_slow;  /* V1.4: la copia de un tirón no cabe en un cuadro en esta consola */

enum { SNAPSHOT_TRIES = 12, SNAPSHOT_MAX_MS = 30 };

/*
 * V1.3: la imagen entera de un tirón. Si la copia cupo en menos de un cuadro (30 ms) y la imagen siguió en la tele de
 * principio a fin, es un solo cuadro, sin costuras aunque la cámara se esté moviendo. Más de 30 ms no vale: en ese
 * tiempo la imagen pudo irse y volver.
 */
static bool snapshot(const Screen *screen, uint32_t *copy, uint32_t words)
{
    const uint32_t *source = (const uint32_t *)(const void *)screen->pixels;
    capture_copy_ms = 0;
    for (capture_copy_tries = 1; capture_copy_tries <= SNAPSHOT_TRIES; ++capture_copy_tries) {
        uint64_t waited = clock_now();
        while (!showing(screen)) {
            if (clock_now() - waited > (uint64_t)WAIT_LIMIT_MS * 10000) return false;
            thread_sleep(1);
        }
        uint64_t started = clock_now();
        copy_words(copy, source, words);
        uint64_t took = clock_now() - started;
        capture_copy_ms = (uint32_t)(took / 10000);
        /* V1.4: si la copia ya tardó más de un cuadro, no va a salir (en la consola tarda unos 134 ms siempre): se
         * deja de intentar en esta y en las siguientes capturas, en vez de perder hasta 2 s probando 12 veces. */
        if (took > (uint64_t)SNAPSHOT_MAX_MS * 10000) {
            if (took > (uint64_t)SNAPSHOT_MAX_MS * 2 * 10000) whole_too_slow = true;
            return false;
        }
        if (showing(screen)) return true;
    }
    return false;
}

/* El BMP por pedazos, de abajo hacia arriba. [grab] da las filas; sin él se leen de [screen], que ya no cambia.
   [buffer] es de write_chunk bytes; se toma antes de copiar las franjas, para que estas no se coman esa memoria. */
static uint32_t write_chunk(uint32_t row_bytes)
{
    return SMALL_CHUNK > row_bytes + HEADER_BYTES ? SMALL_CHUNK : row_bytes + HEADER_BYTES;
}

static bool write_rows(const Screen *screen, Grab *grab, File *file, uint32_t row_bytes, uint8_t *buffer)
{
    uint32_t height = screen->height, chunk = write_chunk(row_bytes);
    write_header(buffer, screen->width, height, row_bytes);
    bool ok = true;
    uint32_t used = HEADER_BYTES;
    uint64_t offset = 0;
    for (uint32_t row = 0; row < height && ok; ++row) {
        if (grab) grab_row(grab, height - 1 - row, buffer + used, row_bytes);
        else convert_row(screen, height - 1 - row, buffer + used, row_bytes);
        used += row_bytes;
        if (used + row_bytes > chunk || row + 1 == height) {
            ok = fs_start_write(file, buffer, used, offset) && fs_finish(file) == (int64_t)used;
            offset += used;
            used = 0;
        }
    }
    return ok;
}

/* ------------------------------------------------------------------ V1.5: JPG */

uint32_t capture_jpeg_bytes;

typedef struct {
    File *file;
    uint64_t offset;
} JpegFile;

static bool jpeg_to_file(void *context, const uint8_t *data, uint32_t bytes)
{
    JpegFile *out = context;
    bool ok = fs_start_write(out->file, data, bytes, out->offset) && fs_finish(out->file) == (int64_t)bytes;
    out->offset += bytes;
    return ok;
}

enum { JPEG_QUALITY = 90, JPEG_CHUNK = 64 * 1024, BAND_ROWS = 16 };

/*
 * V1.6: el JPG sin la pantalla entera en un solo bloque (casi 3 MB: con un juego pesado no había memoria).
 * V1.7: primero se copian todas las franjas (grab_take) y después se comprimen. En la V1.6 se leía una franja, se
 * comprimía, se leía la otra...: entre la primera y la última pasaba más de un segundo y, manejando, cada franja salía
 * de un cuadro distinto (rayas con las luces del carro donde no iban).
 */
static bool save_jpeg(const Screen *screen, const char *path, uint32_t row_bytes, uint32_t *unsure)
{
    uint32_t width = screen->width, height = screen->height, band_bytes = row_bytes * BAND_ROWS;
    uint8_t *band = memory_take(band_bytes);
    uint8_t *chunk = memory_take(JPEG_CHUNK);
    if (!band || !chunk) {
        if (band) memory_give(band, band_bytes);
        if (chunk) memory_give(chunk, JPEG_CHUNK);
        return false;
    }
    Grab grab;
    grab_take(&grab, screen);
    release_if_copied(&grab);
    File *file = fs_open_write(path, false);  /* el disco, solo con el juego ya andando */
    JpegFile out = {file, 0};
    Jpeg jpeg;
    bool ok = file && jpeg_begin(&jpeg, width, height, JPEG_QUALITY, chunk, JPEG_CHUNK, jpeg_to_file, &out);
    while (ok && jpeg.next_row < height) {
        uint32_t first = jpeg.next_row, rows = jpeg_band_rows(&jpeg);
        for (uint32_t r = 0; r < rows; ++r) grab_row(&grab, first + r, band + r * row_bytes, row_bytes);
        ok = jpeg_band(&jpeg, band, (int32_t)row_bytes);
    }
    uint32_t bytes = ok ? jpeg_end(&jpeg) : 0;
    release(screen);
    *unsure = grab_give(&grab);
    memory_give(chunk, JPEG_CHUNK);
    memory_give(band, band_bytes);
    if (!file) return false;
    if (bytes) capture_jpeg_bytes = bytes, fs_truncate(file, bytes);
    fs_close(file);
    if (!bytes) fs_remove(path, false);
    return bytes != 0;
}

bool capture_save(const Screen *screen, bool jpeg, const char *path, uint32_t *unsure)
{
    uint32_t width = screen->width, height = screen->height;
    uint32_t row_bytes = (width * 3 + 3) & ~3u;
    *unsure = 0;
    capture_copy_ms = capture_copy_tries = 0;
    if (!width || !height || width > screen->pitch || height > MAX_STRIPES * STRIPE_ROWS)
        return false;
    if (jpeg) return save_jpeg(screen, path, row_bytes, unsure);

    uint32_t total = (uint32_t)capture_bytes(width, height), chunk = write_chunk(row_bytes);
    uint8_t *buffer = memory_take(chunk);
    if (!buffer) return false;
    uint32_t rows = screen->tiled ? (height + STRIPE_ROWS - 1) & ~(uint32_t)(STRIPE_ROWS - 1) : height;
    uint32_t raw_bytes = screen->pitch * rows * 4;
    uint32_t *raw = capture_whole && !whole_too_slow ? memory_take(raw_bytes) : 0;
    bool ok = raw && snapshot(screen, raw, raw_bytes / 4);
    Grab grab;
    Screen still = *screen;
    if (ok) {
        release(screen);
        still.pixels = (const uint8_t *)raw;
        still.shown = 0;
    } else {
        if (raw) memory_give(raw, raw_bytes), raw = 0;
        grab_take(&grab, screen);
        release_if_copied(&grab);
    }
    File *file = fs_open_write(path, false);  /* el disco, solo con el juego ya andando */
    ok = file && write_rows(raw ? &still : screen, raw ? 0 : &grab, file, row_bytes, buffer);
    release(screen);
    if (raw) memory_give(raw, raw_bytes);
    else *unsure = grab_give(&grab);
    memory_give(buffer, chunk);
    if (!file) return false;
    if (ok) fs_truncate(file, total);
    fs_close(file);
    if (!ok) fs_remove(path, false);
    return ok;
}
