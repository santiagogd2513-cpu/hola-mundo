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
static bool free_name(char *path, unsigned capacity, bool jpeg)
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

/*
 * Los juegos alternan dos o tres imágenes: la tele muestra una mientras el juego dibuja en otra. Una imagen solo se
 * puede leer entera mientras está en la tele, y leerla toda tarda más que un cuadro. Así que se lee por franjas de 32
 * filas, y cada franja vale solo si la imagen siguió en la tele de principio a fin; si no, se repite la próxima vez
 * que vuelva. Con el juego en pausa todas las vueltas muestran lo mismo; en movimiento pueden quedar costuras
 * pequeñas entre franjas de cuadros distintos, pero no basura.
 * Devuelve cuántas franjas hubo que leer sin esa garantía (0 es una captura limpia).
 */
static uint32_t read_stripes(const Screen *screen, uint8_t *rows, uint32_t row_bytes)
{
    uint32_t height = screen->height, stripes = (height + STRIPE_ROWS - 1) / STRIPE_ROWS, left = stripes;
    bool done[MAX_STRIPES];
    for (uint32_t i = 0; i < stripes; ++i) done[i] = false;
    uint64_t last_seen = clock_now();
    while (left) {
        bool progress = false;
        for (uint32_t stripe = 0; stripe < stripes; ++stripe) {
            if (done[stripe] || !showing(screen)) continue;
            uint32_t first = stripe * STRIPE_ROWS, end = first + STRIPE_ROWS < height ? first + STRIPE_ROWS : height;
            for (uint32_t y = first; y < end; ++y)
                convert_row(screen, y, rows + (uint64_t)(height - 1 - y) * row_bytes, row_bytes);
            if (!showing(screen)) continue;  /* el juego la cambió a mitad: no vale */
            done[stripe] = true;
            --left;
            progress = true;
        }
        if (progress) {
            last_seen = clock_now();
        } else if (clock_now() - last_seen > (uint64_t)WAIT_LIMIT_MS * 10000) {
            /* Esa imagen no volvió a la tele (cambió de modo, o el juego dejó de usarla): lo que falte se lee así. */
            uint32_t forced = 0;
            for (uint32_t stripe = 0; stripe < stripes; ++stripe) {
                if (done[stripe]) continue;
                uint32_t first = stripe * STRIPE_ROWS, end = first + STRIPE_ROWS < height ? first + STRIPE_ROWS : height;
                for (uint32_t y = first; y < end; ++y)
                    convert_row(screen, y, rows + (uint64_t)(height - 1 - y) * row_bytes, row_bytes);
                ++forced;
            }
            return forced;
        } else {
            thread_sleep(1);
        }
    }
    return 0;
}

uint32_t capture_copy_ms, capture_copy_tries;
bool capture_whole = true;
static bool whole_too_slow;  /* V1.4: la copia de un tirón no cabe en un cuadro en esta consola */

enum { SNAPSHOT_TRIES = 12, SNAPSHOT_MAX_MS = 30 };

/*
 * V1.3: la imagen entera de un tirón. Copiar los bytes tal cual es mucho más rápido que convertirlos; si la copia
 * cupo en menos de un cuadro (30 ms) y la imagen siguió en la tele de principio a fin, es un solo cuadro, sin costuras
 * aunque la cámara se esté moviendo. Más de 30 ms no vale: en ese tiempo la imagen pudo irse y volver.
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
        uint32_t i = 0;
        for (; i + 8 <= words; i += 8) {
            uint32_t a = source[i], b = source[i + 1], c = source[i + 2], d = source[i + 3];
            uint32_t e = source[i + 4], f = source[i + 5], g = source[i + 6], h = source[i + 7];
            copy[i] = a, copy[i + 1] = b, copy[i + 2] = c, copy[i + 3] = d;
            copy[i + 4] = e, copy[i + 5] = f, copy[i + 6] = g, copy[i + 7] = h;
        }
        for (; i < words; ++i) copy[i] = source[i];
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

/* El BMP por pedazos, de abajo hacia arriba, leyendo de una imagen que ya no cambia. */
static bool write_rows(const Screen *screen, File *file, uint32_t row_bytes)
{
    uint32_t height = screen->height;
    uint32_t chunk = SMALL_CHUNK > row_bytes + HEADER_BYTES ? SMALL_CHUNK : row_bytes + HEADER_BYTES;
    uint8_t *buffer = memory_take(chunk);
    if (!buffer) return false;
    write_header(buffer, screen->width, height, row_bytes);
    bool ok = true;
    uint32_t used = HEADER_BYTES;
    uint64_t offset = 0;
    for (uint32_t row = 0; row < height && ok; ++row) {
        convert_row(screen, height - 1 - row, buffer + used, row_bytes);
        used += row_bytes;
        if (used + row_bytes > chunk || row + 1 == height) {
            ok = fs_start_write(file, buffer, used, offset) && fs_finish(file) == (int64_t)used;
            offset += used;
            used = 0;
        }
    }
    memory_give(buffer, chunk);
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

enum { JPEG_QUALITY = 90, JPEG_CHUNK = 64 * 1024 };

/*
 * V1.6: el JPG por franjas de 16 filas, sin la pantalla entera en memoria (unos 125 KB en vez de casi 3 MB: con un
 * juego pesado no había memoria y la captura fallaba). Cada franja vale solo si la imagen siguió en la tele mientras
 * se leía, como en el BMP; si la imagen deja de salir, se espera una sola vez y lo que falte se lee sin esperar.
 */
static bool save_jpeg(const Screen *screen, File *file, uint32_t row_bytes, uint32_t *unsure)
{
    uint32_t width = screen->width, height = screen->height, band_bytes = row_bytes * 16;
    uint8_t *band = memory_take(band_bytes);
    uint8_t *chunk = memory_take(JPEG_CHUNK);
    if (!band || !chunk) {
        if (band) memory_give(band, band_bytes);
        if (chunk) memory_give(chunk, JPEG_CHUNK);
        return false;
    }
    JpegFile out = {file, 0};
    Jpeg jpeg;
    bool ok = jpeg_begin(&jpeg, width, height, JPEG_QUALITY, chunk, JPEG_CHUNK, jpeg_to_file, &out);
    bool give_up_waiting = false;
    while (ok && jpeg.next_row < height) {
        uint32_t first = jpeg.next_row, rows = jpeg_band_rows(&jpeg);
        bool clean = false;
        uint64_t waited = clock_now();
        while (!give_up_waiting) {
            if (showing(screen)) {
                for (uint32_t r = 0; r < rows; ++r) convert_row(screen, first + r, band + r * row_bytes, row_bytes);
                if (showing(screen)) {
                    clean = true;
                    break;
                }
            }
            if (clock_now() - waited > (uint64_t)WAIT_LIMIT_MS * 10000) {
                give_up_waiting = true;
                break;
            }
            thread_sleep(1);
        }
        if (!clean) {
            for (uint32_t r = 0; r < rows; ++r) convert_row(screen, first + r, band + r * row_bytes, row_bytes);
            ++*unsure;
        }
        ok = jpeg_band(&jpeg, band, (int32_t)row_bytes);
    }
    uint32_t bytes = ok ? jpeg_end(&jpeg) : 0;
    memory_give(chunk, JPEG_CHUNK);
    memory_give(band, band_bytes);
    if (!bytes) return false;
    capture_jpeg_bytes = bytes;
    fs_truncate(file, bytes);
    return true;
}

bool capture_save(const Screen *screen, bool jpeg, char *path, unsigned capacity, uint32_t *unsure)
{
    uint32_t width = screen->width, height = screen->height;
    uint32_t row_bytes = (width * 3 + 3) & ~3u;
    *unsure = 0;
    capture_copy_ms = capture_copy_tries = 0;
    if (!width || !height || width > screen->pitch || height > MAX_STRIPES * STRIPE_ROWS ||
        !free_name(path, capacity, jpeg))
        return false;
    uint32_t total = (uint32_t)capture_bytes(width, height);
    File *file = fs_open_write(path, false);
    if (!file) return false;
    bool ok;
    if (jpeg) {
        ok = save_jpeg(screen, file, row_bytes, unsure);
        fs_close(file);
        if (!ok) fs_remove(path, false);
        return ok;
    }

    uint32_t rows = screen->tiled ? (height + STRIPE_ROWS - 1) & ~(uint32_t)(STRIPE_ROWS - 1) : height;
    uint32_t raw_bytes = screen->pitch * rows * 4;
    uint32_t *raw = memory_take(raw_bytes);
    if (raw && capture_whole && !whole_too_slow && snapshot(screen, raw, raw_bytes / 4)) {
        Screen still = *screen;
        still.pixels = (const uint8_t *)raw;
        still.shown = 0;
        ok = write_rows(&still, file, row_bytes);
        memory_give(raw, raw_bytes);
    } else {
        if (raw) memory_give(raw, raw_bytes);
        uint8_t *image = memory_take(total);
        if (image) {
            /* Por franjas: cada una de un cuadro en que la imagen estaba en la tele. */
            write_header(image, width, height, row_bytes);
            *unsure = read_stripes(screen, image + HEADER_BYTES, row_bytes);
            ok = fs_start_write(file, image, total, 0) && fs_finish(file) == (int64_t)total;
            memory_give(image, total);
        } else {
            /* Sin memoria: directo, sin poder esperar a la tele (puede salir con franjas si el juego se mueve). */
            *unsure = height;
            ok = write_rows(screen, file, row_bytes);
        }
    }
    if (ok) fs_truncate(file, total);
    fs_close(file);
    if (!ok) fs_remove(path, false);
    return ok;
}
