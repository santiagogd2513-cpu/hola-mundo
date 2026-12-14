/*
 * Capturas de pantalla: de la imagen que la GPU manda a la tele a un BMP de 24 bits guardado en Capturas/ de la
 * primera unidad en la que se pueda escribir (Hdd1 primero). Igual en la consola y en las pruebas de Linux; cada
 * plataforma solo dice dónde está la imagen (screen_capture en xbox.c y host.c).
 */
#include "capture.h"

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

/* «<unidad>/Capturas/captura-0007.bmp», el primer número libre. */
static bool free_name(char *path, unsigned capacity)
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
            char name[32] = "Capturas/captura-0000.bmp";
            unsigned n = next;
            for (unsigned i = 0; i < 4; ++i, n /= 10) name[20 - i] = (char)('0' + n % 10);
            if (!platform_path(drive, name, path, capacity)) break;
            if (!fs_info(path, &info)) return true;
        }
        if (next > MAX_NUMBER) next = 1;  /* 9999 capturas: vuelve a empezar y reemplaza la primera */
    }
    return false;
}

bool capture_save(const Screen *screen, char *path, unsigned capacity)
{
    uint32_t width = screen->width, height = screen->height;
    uint32_t row_bytes = (width * 3 + 3) & ~3u;
    if (!width || !height || width > screen->pitch || !free_name(path, capacity)) return false;

    /* Lo ideal es copiar la pantalla entera de una (sale sin cortes aunque el juego siga moviéndose); si la consola
       no tiene 2.7 MB libres, va por pedazos. */
    uint64_t total = capture_bytes(width, height);
    uint32_t chunk = (uint32_t)total;
    uint8_t *buffer = memory_take(chunk);
    if (!buffer) {
        chunk = SMALL_CHUNK > row_bytes + HEADER_BYTES ? SMALL_CHUNK : row_bytes + HEADER_BYTES;
        buffer = memory_take(chunk);
        if (!buffer) return false;
    }
    File *file = fs_open_write(path, false);
    if (!file) {
        memory_give(buffer, chunk);
        return false;
    }

    uint8_t *header = buffer;
    for (unsigned i = 0; i < HEADER_BYTES; ++i) header[i] = 0;
    header[0] = 'B';
    header[1] = 'M';
    put32(header + 2, (uint32_t)total);
    put32(header + 10, HEADER_BYTES);
    put32(header + 14, 40);
    put32(header + 18, width);
    put32(header + 22, height);   /* positivo: de abajo hacia arriba, lo que lee cualquier visor */
    put16(header + 26, 1);
    put16(header + 28, 24);
    put32(header + 34, row_bytes * height);
    put32(header + 38, 2835);     /* 72 ppp */
    put32(header + 42, 2835);

    uint32_t used = HEADER_BYTES;
    uint64_t offset = 0;
    bool ok = true;
    for (uint32_t row = 0; row < height && ok; ++row) {
        uint32_t y = height - 1 - row;
        uint8_t *out = buffer + used;
        for (uint32_t x = 0; x < width; ++x) {
            uint32_t index = screen->tiled ? tiled_index(x, y, screen->pitch) : y * screen->pitch + x;
            const uint8_t *pixel = screen->pixels + (uint64_t)index * 4;
            /* La pantalla guarda cada palabra como B, G, R, A, el mismo orden de un BMP. */
            out[0] = pixel[screen->blue];
            out[1] = pixel[screen->green];
            out[2] = pixel[screen->red];
            out += 3;
        }
        for (uint32_t pad = width * 3; pad < row_bytes; ++pad) *out++ = 0;
        used += row_bytes;
        if (used + row_bytes > chunk || row + 1 == height) {
            ok = fs_start_write(file, buffer, used, offset) && fs_finish(file) == (int64_t)used;
            offset += used;
            used = 0;
        }
    }
    if (ok) fs_truncate(file, offset);
    fs_close(file);
    memory_give(buffer, chunk);
    if (!ok) fs_remove(path, false);
    return ok;
}
