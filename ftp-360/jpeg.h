/* V1.5: capturas en JPG (lo que acepta WhatsApp), con números enteros: el plugin no puede usar coma flotante. */
#ifndef FTP_JPEG_H
#define FTP_JPEG_H

#include <stdbool.h>
#include <stdint.h>

/* Recibe cada pedazo del archivo según se va armando; false corta la codificación. */
typedef bool (*JpegSink)(void *context, const uint8_t *data, uint32_t bytes);

/* V1.6: también por franjas de 16 filas, para no tener la pantalla entera en memoria. */
typedef struct {
    uint8_t *buffer;
    uint32_t capacity, used, total;
    uint32_t bits;
    unsigned count;
    JpegSink sink;
    void *context;
    bool ok;
    uint32_t width, height, next_row;
    int dc[3];
    uint16_t luma[64], chroma[64];
} Jpeg;

/* Escribe la cabecera. Después: jpeg_band hasta cubrir el alto, y jpeg_end. */
bool jpeg_begin(Jpeg *jpeg, uint32_t width, uint32_t height, unsigned quality, uint8_t *buffer, uint32_t buffer_bytes,
                JpegSink sink, void *context);
/* Cuántas filas lleva la próxima franja (16, o menos en la última). */
uint32_t jpeg_band_rows(const Jpeg *jpeg);
/* Una franja: [top] es su fila de arriba (B, G, R) y cada fila siguiente está [step] bytes más allá (puede ser negativo). */
bool jpeg_band(Jpeg *jpeg, const uint8_t *top, int32_t step);
/* Cierra el archivo. Devuelve los bytes escritos, o 0. */
uint32_t jpeg_end(Jpeg *jpeg);

/*
 * Codifica una imagen de 24 bits en el orden del BMP (B, G, R; filas de abajo hacia arriba, [stride] bytes por fila)
 * como JPG básico, calidad [quality] (1-100), color a la mitad de resolución (4:2:0, como las cámaras). [buffer] es
 * de trabajo y se entrega lleno a [sink] cada vez; [buffer_bytes] de al menos 1024. Devuelve los bytes escritos, o 0.
 */
uint32_t jpeg_encode(const uint8_t *pixels, uint32_t width, uint32_t height, uint32_t stride, unsigned quality,
                     uint8_t *buffer, uint32_t buffer_bytes, JpegSink sink, void *context);

#endif
