/*
 * V2.22: fuera del GTA V, Aether duerme.
 *
 * Hasta la V2.21, cada 2 s y en cualquier título, el hilo del plugin buscaba dos funciones de xam, le pedía a una de ellas leer la
 * cabecera del título (que puede estar cargándose o cerrándose en ese momento) y, si el archivo del garaje no se había podido leer,
 * lo volvía a abrir, sin parar nunca. Ahora solo mira si cambió el título, que es leer dos palabras. Cuando lleva una vuelta entera
 * sin cambiar se pregunta quién es, una vez; si no es el GTA V no se hace nada más. Por si se escapara un cambio, se vuelve a
 * preguntar cada minuto.
 */
#ifndef AETHER_WATCH_H
#define AETHER_WATCH_H
#include <stdbool.h>
#include <stdint.h>

enum { WATCH_ASK_AGAIN = 30 };  // vueltas de 2 s

typedef struct {
    uint32_t handle, size;  // lo último que se vio
    uint32_t title;         // quién es; 0: todavía no se sabe
    uint32_t polls;         // vueltas desde la última pregunta
} TitleWatch;

typedef enum { WATCH_CHANGED, WATCH_ASK, WATCH_SAME } WatchStep;

/* Una vuelta. WATCH_CHANGED: el título cambió o no hay ninguno, no se toca nada. WATCH_ASK: está quieto, toca preguntar quién es y
   dejarlo en title. WATCH_SAME: sigue el mismo de antes. */
static WatchStep watch_step(TitleWatch *w, uint32_t handle, uint32_t size)
{
    if (!handle || !size || handle != w->handle || size != w->size) {
        w->handle = handle;
        w->size = size;
        w->title = 0;
        w->polls = 0;
        return WATCH_CHANGED;
    }
    if (w->title && ++w->polls < WATCH_ASK_AGAIN) return WATCH_SAME;
    w->polls = 0;
    return WATCH_ASK;
}
#endif
