/*
 * JPG básico (línea base, Huffman de las tablas típicas del estándar ITU-T T.81, anexo K) solo con enteros.
 * Color YCbCr de JFIF, croma 4:2:0 y DCT de 8x8 hecha como dos pasadas de una matriz de enteros (coseno * 8192,
 * calculada aparte): es más lenta que las rápidas pero exacta y corta, y para una captura de 1280x720 sobra.
 */
#include "jpeg.h"

static const int16_t dct[8][8] = {
    {2896, 2896, 2896, 2896, 2896, 2896, 2896, 2896},
    {4017, 3406, 2276, 799, -799, -2276, -3406, -4017},
    {3784, 1567, -1567, -3784, -3784, -1567, 1567, 3784},
    {3406, -799, -4017, -2276, 2276, 4017, 799, -3406},
    {2896, -2896, -2896, 2896, 2896, -2896, -2896, 2896},
    {2276, -4017, 799, 3406, -3406, -799, 4017, -2276},
    {1567, -3784, 3784, -1567, -1567, 3784, -3784, 1567},
    {799, -2276, 3406, -4017, 4017, -3406, 2276, -799},
};

/* El orden en zigzag: qué posición natural (fila * 8 + columna) va en cada lugar. */
static const uint8_t zigzag[64] = {
    0, 1, 8, 16, 9, 2, 3, 10, 17, 24, 32, 25, 18, 11, 4, 5, 12, 19, 26, 33, 40, 48, 41, 34, 27, 20, 13, 6, 7, 14, 21, 28,
    35, 42, 49, 56, 57, 50, 43, 36, 29, 22, 15, 23, 30, 37, 44, 51, 58, 59, 52, 45, 38, 31, 39, 46, 53, 60, 61, 54, 47,
    55, 62, 63,
};

/* Tablas de cuantización de ejemplo del estándar (orden natural), para calidad 50. */
static const uint8_t base_luma[64] = {
    16, 11, 10, 16, 24, 40, 51, 61, 12, 12, 14, 19, 26, 58, 60, 55, 14, 13, 16, 24, 40, 57, 69, 56,
    14, 17, 22, 29, 51, 87, 80, 62, 18, 22, 37, 56, 68, 109, 103, 77, 24, 35, 55, 64, 81, 104, 113, 92,
    49, 64, 78, 87, 103, 121, 120, 101, 72, 92, 95, 98, 112, 100, 103, 99,
};
static const uint8_t base_chroma[64] = {
    17, 18, 24, 47, 99, 99, 99, 99, 18, 21, 26, 66, 99, 99, 99, 99, 24, 26, 56, 99, 99, 99, 99, 99,
    47, 66, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99,
    99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99, 99,
};

/* Tablas de Huffman típicas: cuántos códigos hay de cada largo (1 a 16) y los símbolos en orden. */
static const uint8_t dc_luma_bits[16] = {0, 1, 5, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0, 0, 0};
static const uint8_t dc_chroma_bits[16] = {0, 3, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0, 0, 0, 0, 0};
static const uint8_t dc_values[12] = {0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11};
static const uint8_t ac_luma_bits[16] = {0, 2, 1, 3, 3, 2, 4, 3, 5, 5, 4, 4, 0, 0, 1, 0x7d};
static const uint8_t ac_luma_values[162] = {
    0x01, 0x02, 0x03, 0x00, 0x04, 0x11, 0x05, 0x12, 0x21, 0x31, 0x41, 0x06, 0x13, 0x51, 0x61, 0x07, 0x22, 0x71, 0x14,
    0x32, 0x81, 0x91, 0xa1, 0x08, 0x23, 0x42, 0xb1, 0xc1, 0x15, 0x52, 0xd1, 0xf0, 0x24, 0x33, 0x62, 0x72, 0x82, 0x09,
    0x0a, 0x16, 0x17, 0x18, 0x19, 0x1a, 0x25, 0x26, 0x27, 0x28, 0x29, 0x2a, 0x34, 0x35, 0x36, 0x37, 0x38, 0x39, 0x3a,
    0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x49, 0x4a, 0x53, 0x54, 0x55, 0x56, 0x57, 0x58, 0x59, 0x5a, 0x63, 0x64, 0x65,
    0x66, 0x67, 0x68, 0x69, 0x6a, 0x73, 0x74, 0x75, 0x76, 0x77, 0x78, 0x79, 0x7a, 0x83, 0x84, 0x85, 0x86, 0x87, 0x88,
    0x89, 0x8a, 0x92, 0x93, 0x94, 0x95, 0x96, 0x97, 0x98, 0x99, 0x9a, 0xa2, 0xa3, 0xa4, 0xa5, 0xa6, 0xa7, 0xa8, 0xa9,
    0xaa, 0xb2, 0xb3, 0xb4, 0xb5, 0xb6, 0xb7, 0xb8, 0xb9, 0xba, 0xc2, 0xc3, 0xc4, 0xc5, 0xc6, 0xc7, 0xc8, 0xc9, 0xca,
    0xd2, 0xd3, 0xd4, 0xd5, 0xd6, 0xd7, 0xd8, 0xd9, 0xda, 0xe1, 0xe2, 0xe3, 0xe4, 0xe5, 0xe6, 0xe7, 0xe8, 0xe9, 0xea,
    0xf1, 0xf2, 0xf3, 0xf4, 0xf5, 0xf6, 0xf7, 0xf8, 0xf9, 0xfa,
};
static const uint8_t ac_chroma_bits[16] = {0, 2, 1, 2, 4, 4, 3, 4, 7, 5, 4, 4, 0, 1, 2, 0x77};
static const uint8_t ac_chroma_values[162] = {
    0x00, 0x01, 0x02, 0x03, 0x11, 0x04, 0x05, 0x21, 0x31, 0x06, 0x12, 0x41, 0x51, 0x07, 0x61, 0x71, 0x13, 0x22, 0x32,
    0x81, 0x08, 0x14, 0x42, 0x91, 0xa1, 0xb1, 0xc1, 0x09, 0x23, 0x33, 0x52, 0xf0, 0x15, 0x62, 0x72, 0xd1, 0x0a, 0x16,
    0x24, 0x34, 0xe1, 0x25, 0xf1, 0x17, 0x18, 0x19, 0x1a, 0x26, 0x27, 0x28, 0x29, 0x2a, 0x35, 0x36, 0x37, 0x38, 0x39,
    0x3a, 0x43, 0x44, 0x45, 0x46, 0x47, 0x48, 0x49, 0x4a, 0x53, 0x54, 0x55, 0x56, 0x57, 0x58, 0x59, 0x5a, 0x63, 0x64,
    0x65, 0x66, 0x67, 0x68, 0x69, 0x6a, 0x73, 0x74, 0x75, 0x76, 0x77, 0x78, 0x79, 0x7a, 0x82, 0x83, 0x84, 0x85, 0x86,
    0x87, 0x88, 0x89, 0x8a, 0x92, 0x93, 0x94, 0x95, 0x96, 0x97, 0x98, 0x99, 0x9a, 0xa2, 0xa3, 0xa4, 0xa5, 0xa6, 0xa7,
    0xa8, 0xa9, 0xaa, 0xb2, 0xb3, 0xb4, 0xb5, 0xb6, 0xb7, 0xb8, 0xb9, 0xba, 0xc2, 0xc3, 0xc4, 0xc5, 0xc6, 0xc7, 0xc8,
    0xc9, 0xca, 0xd2, 0xd3, 0xd4, 0xd5, 0xd6, 0xd7, 0xd8, 0xd9, 0xda, 0xe2, 0xe3, 0xe4, 0xe5, 0xe6, 0xe7, 0xe8, 0xe9,
    0xea, 0xf2, 0xf3, 0xf4, 0xf5, 0xf6, 0xf7, 0xf8, 0xf9, 0xfa,
};

typedef struct {
    uint16_t code[256];
    uint8_t size[256];
} Huffman;

/* Los códigos canónicos a partir de los largos (anexo C del estándar). */
static void build(Huffman *h, const uint8_t bits[16], const uint8_t *values)
{
    for (unsigned i = 0; i < 256; ++i) h->code[i] = 0, h->size[i] = 0;
    unsigned code = 0, k = 0;
    for (unsigned length = 1; length <= 16; ++length) {
        for (unsigned i = 0; i < bits[length - 1]; ++i, ++k) {
            h->code[values[k]] = (uint16_t)code++;
            h->size[values[k]] = (uint8_t)length;
        }
        code <<= 1;
    }
}

typedef Jpeg Out;

static void flush(Out *o)
{
    if (o->used && o->ok) o->ok = o->sink(o->context, o->buffer, o->used);
    o->total += o->used;
    o->used = 0;
}

static void put_byte(Out *o, unsigned value)
{
    o->buffer[o->used++] = (uint8_t)value;
    if (o->used == o->capacity) flush(o);
}

static void put16(Out *o, unsigned value)
{
    put_byte(o, value >> 8);
    put_byte(o, value & 255);
}

/* Bits de la imagen comprimida: tras cada 0xFF va un 0x00, para que no parezca una marca. */
static void put_bits(Out *o, unsigned code, unsigned length)
{
    o->bits = (o->bits << length) | (code & ((1u << length) - 1));
    o->count += length;
    while (o->count >= 8) {
        unsigned value = (o->bits >> (o->count - 8)) & 255;
        put_byte(o, value);
        if (value == 0xFF) put_byte(o, 0);
        o->count -= 8;
    }
    o->bits &= (1u << o->count) - 1;
}

/* Cuántos bits ocupa un valor, y esos bits (los negativos van como valor - 1). */
static void put_number(Out *o, const Huffman *h, unsigned symbol_high, int value)
{
    unsigned magnitude = (unsigned)(value < 0 ? -value : value), size = 0;
    while (magnitude >> size) ++size;
    unsigned symbol = (symbol_high << 4) | size;
    put_bits(o, h->code[symbol], h->size[symbol]);
    if (size) put_bits(o, (unsigned)(value < 0 ? value - 1 : value), size);
}

/* Un bloque de 8x8 (valores de -128 a 127): DCT, cuantización y Huffman. */
static void encode_block(Out *o, const int16_t pixels[64], const uint16_t quant[64], int *previous_dc,
                         const Huffman *dc, const Huffman *ac)
{
    int32_t rows[64];
    for (unsigned y = 0; y < 8; ++y)
        for (unsigned u = 0; u < 8; ++u) {
            int32_t sum = 0;
            for (unsigned x = 0; x < 8; ++x) sum += pixels[y * 8 + x] * dct[u][x];
            rows[y * 8 + u] = (sum + (1 << 10)) >> 11;  /* queda por 4, para no perder decimales */
        }
    int coefficient[64];
    for (unsigned u = 0; u < 8; ++u)
        for (unsigned v = 0; v < 8; ++v) {
            int32_t sum = 0;
            for (unsigned y = 0; y < 8; ++y) sum += rows[y * 8 + u] * dct[v][y];
            int32_t value = (sum + (1 << 14)) >> 15, q = quant[v * 8 + u];
            coefficient[v * 8 + u] = value >= 0 ? (value + q / 2) / q : -((-value + q / 2) / q);
        }

    int dc_value = coefficient[0];
    put_number(o, dc, 0, dc_value - *previous_dc);
    *previous_dc = dc_value;
    unsigned run = 0;
    for (unsigned k = 1; k < 64; ++k) {
        int value = coefficient[zigzag[k]];
        if (!value) {
            ++run;
            continue;
        }
        while (run >= 16) {
            put_bits(o, ac->code[0xF0], ac->size[0xF0]);  /* 16 ceros */
            run -= 16;
        }
        put_number(o, ac, run, value);
        run = 0;
    }
    if (run) put_bits(o, ac->code[0x00], ac->size[0x00]);  /* fin del bloque */
}

static void put_table(Out *o, unsigned kind, const uint8_t bits[16], const uint8_t *values)
{
    put_byte(o, kind);
    unsigned count = 0;
    for (unsigned i = 0; i < 16; ++i) put_byte(o, bits[i]), count += bits[i];
    for (unsigned i = 0; i < count; ++i) put_byte(o, values[i]);
}

static void scale_table(uint16_t out[64], const uint8_t base[64], unsigned quality)
{
    unsigned scale = quality < 50 ? 5000 / quality : 200 - quality * 2;
    for (unsigned i = 0; i < 64; ++i) {
        unsigned q = (base[i] * scale + 50) / 100;
        out[i] = (uint16_t)(q < 1 ? 1 : q > 255 ? 255 : q);
    }
}

static Huffman dc_luma, ac_luma, dc_chroma, ac_chroma;  /* ~4 KB: fuera de la pila del hilo */

bool jpeg_begin(Jpeg *o, uint32_t width, uint32_t height, unsigned quality, uint8_t *buffer, uint32_t buffer_bytes,
                JpegSink sink, void *context)
{
    /* Campo por campo: el plugin no tiene memset. */
    o->used = o->total = o->bits = o->count = 0;
    o->next_row = 0;
    o->dc[0] = o->dc[1] = o->dc[2] = 0;
    o->ok = false;
    if (!width || !height || width > 65535 || height > 65535 || buffer_bytes < 1024) return false;
    if (quality < 1) quality = 1;
    if (quality > 100) quality = 100;
    build(&dc_luma, dc_luma_bits, dc_values);
    build(&ac_luma, ac_luma_bits, ac_luma_values);
    build(&dc_chroma, dc_chroma_bits, dc_values);
    build(&ac_chroma, ac_chroma_bits, ac_chroma_values);
    scale_table(o->luma, base_luma, quality);
    scale_table(o->chroma, base_chroma, quality);
    o->buffer = buffer;
    o->capacity = buffer_bytes;
    o->sink = sink;
    o->context = context;
    o->width = width;
    o->height = height;
    o->ok = true;

    put16(o, 0xFFD8);  /* inicio */
    static const uint8_t jfif[] = {0xFF, 0xE0, 0, 16, 'J', 'F', 'I', 'F', 0, 1, 1, 0, 0, 1, 0, 1, 0, 0};
    for (unsigned i = 0; i < sizeof jfif; ++i) put_byte(o, jfif[i]);
    put16(o, 0xFFDB);
    put16(o, 2 + 2 * 65);
    put_byte(o, 0);
    for (unsigned k = 0; k < 64; ++k) put_byte(o, o->luma[zigzag[k]]);
    put_byte(o, 1);
    for (unsigned k = 0; k < 64; ++k) put_byte(o, o->chroma[zigzag[k]]);
    put16(o, 0xFFC0);  /* cuadro: 8 bits, alto, ancho, 3 componentes (Y a resolución completa, Cb y Cr a la mitad) */
    put16(o, 17);
    put_byte(o, 8);
    put16(o, height);
    put16(o, width);
    put_byte(o, 3);
    static const uint8_t components[] = {1, 0x22, 0, 2, 0x11, 1, 3, 0x11, 1};
    for (unsigned i = 0; i < sizeof components; ++i) put_byte(o, components[i]);
    put16(o, 0xFFC4);
    put16(o, 2 + 2 * (17 + 12) + 2 * (17 + 162));
    put_table(o, 0x00, dc_luma_bits, dc_values);
    put_table(o, 0x10, ac_luma_bits, ac_luma_values);
    put_table(o, 0x01, dc_chroma_bits, dc_values);
    put_table(o, 0x11, ac_chroma_bits, ac_chroma_values);
    static const uint8_t scan[] = {0xFF, 0xDA, 0, 12, 3, 1, 0x00, 2, 0x11, 3, 0x11, 0, 63, 0};
    for (unsigned i = 0; i < sizeof scan; ++i) put_byte(o, scan[i]);
    return o->ok;
}

uint32_t jpeg_band_rows(const Jpeg *o)
{
    uint32_t left = o->height - o->next_row;
    return left < 16 ? left : 16;
}

bool jpeg_band(Jpeg *o, const uint8_t *top, int32_t step)
{
    uint32_t rows = jpeg_band_rows(o), width = o->width;
    if (!rows || !o->ok) return false;
    for (uint32_t left = 0; left < width && o->ok; left += 16) {
        /* El cuadro de 16x16 en YCbCr (centrado en 0); los bordes repiten el último punto. */
        int16_t y16[256], cb16[256], cr16[256];
        for (unsigned dy = 0; dy < 16; ++dy) {
            const uint8_t *row = top + (int64_t)(dy < rows ? dy : rows - 1) * step;
            for (unsigned dx = 0; dx < 16; ++dx) {
                uint32_t x = left + dx < width ? left + dx : width - 1;
                int b = row[x * 3], g = row[x * 3 + 1], r = row[x * 3 + 2];
                y16[dy * 16 + dx] = (int16_t)(((19595 * r + 38470 * g + 7471 * b + 32768) >> 16) - 128);
                cb16[dy * 16 + dx] = (int16_t)((-11059 * r - 21709 * g + 32768 * b + 32768) >> 16);
                cr16[dy * 16 + dx] = (int16_t)((32768 * r - 27439 * g - 5329 * b + 32768) >> 16);
            }
        }
        int16_t block[64];
        for (unsigned part = 0; part < 4; ++part) {
            unsigned ox = (part & 1) * 8, oy = (part >> 1) * 8;
            for (unsigned i = 0; i < 64; ++i) block[i] = y16[(oy + i / 8) * 16 + ox + i % 8];
            encode_block(o, block, o->luma, &o->dc[0], &dc_luma, &ac_luma);
        }
        for (unsigned plane = 0; plane < 2; ++plane) {
            const int16_t *source = plane ? cr16 : cb16;
            for (unsigned i = 0; i < 64; ++i) {
                unsigned at = (i / 8) * 32 + (i % 8) * 2;  /* el promedio de cada 2x2 */
                block[i] = (int16_t)((source[at] + source[at + 1] + source[at + 16] + source[at + 17] + 2) >> 2);
            }
            encode_block(o, block, o->chroma, &o->dc[1 + plane], &dc_chroma, &ac_chroma);
        }
    }
    o->next_row += rows;
    return o->ok;
}

uint32_t jpeg_end(Jpeg *o)
{
    if (!o->ok || o->next_row != o->height) return 0;
    if (o->count) put_bits(o, 0x7F, 8 - o->count);  /* se completa el último byte con unos */
    put16(o, 0xFFD9);  /* fin */
    flush(o);
    return o->ok ? o->total : 0;
}

uint32_t jpeg_encode(const uint8_t *pixels, uint32_t width, uint32_t height, uint32_t stride, unsigned quality,
                     uint8_t *buffer, uint32_t buffer_bytes, JpegSink sink, void *context)
{
    Jpeg o;
    if (!jpeg_begin(&o, width, height, quality, buffer, buffer_bytes, sink, context)) return 0;
    while (o.ok && o.next_row < height)
        jpeg_band(&o, pixels + (uint64_t)(height - 1 - o.next_row) * stride, -(int32_t)stride);
    return jpeg_end(&o);
}
