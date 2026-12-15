/* V1.5: capturas en JPG (lo que acepta WhatsApp), con números enteros: el plugin no puede usar coma flotante. */
#ifndef FTP_JPEG_H
#define FTP_JPEG_H

#include <stdbool.h>
#include <stdint.h>

/* Recibe cada pedazo del archivo según se va armando; false corta la codificación. */
typedef bool (*JpegSink)(void *context, const uint8_t *data, uint32_t bytes);

/*
 * Codifica una imagen de 24 bits en el orden del BMP (B, G, R; filas de abajo hacia arriba, [stride] bytes por fila)
 * como JPG básico, calidad [quality] (1-100), color a la mitad de resolución (4:2:0, como las cámaras). [buffer] es
 * de trabajo y se entrega lleno a [sink] cada vez; [buffer_bytes] de al menos 1024. Devuelve los bytes escritos, o 0.
 */
uint32_t jpeg_encode(const uint8_t *pixels, uint32_t width, uint32_t height, uint32_t stride, unsigned quality,
                     uint8_t *buffer, uint32_t buffer_bytes, JpegSink sink, void *context);

#endif
