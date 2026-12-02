#ifndef XENONCAST_STREAM_H
#define XENONCAST_STREAM_H

#include <stdint.h>

/*
 * Un archivo remoto (HTTPS) leido como si fuera local: se baja por pedazos
 * de 1 MB con "Range", un hilo se adelanta a lo que se esta leyendo, y se
 * puede saltar a cualquier posicion (para adelantar o retroceder).
 */
typedef struct stream stream_t;

/* extra_headers: lineas "Nombre: valor\r\n" para cada pedido (p. ej. User-Agent). */
stream_t *stream_open(const char *url, const char *extra_headers, char *err, int errlen);
void      stream_close(stream_t *s);
/* Si una descarga falla dos veces (p. ej. el enlace caduco), se llama a fn
 * para conseguir un enlace nuevo (malloc) y se sigue desde el mismo punto. */
typedef char *(*stream_refresh_fn)(void *ctx);
void      stream_set_refresh(stream_t *s, stream_refresh_fn fn, void *ctx);

int64_t   stream_size(stream_t *s);
/* Lee hasta len bytes desde la posicion actual. >0 bytes, 0 fin, <0 error. Bloquea. */
int       stream_read(stream_t *s, uint8_t *buf, int len);
int64_t   stream_seek(stream_t *s, int64_t pos);    /* posicion absoluta */
int64_t   stream_tell(stream_t *s);
/* Cuanto hay bajado de corrido desde la posicion actual (para mostrar el bufer). */
int64_t   stream_buffered_ahead(stream_t *s);
/* Velocidad de descarga reciente, en KB/s. */
int       stream_speed_kbs(stream_t *s);

#endif
