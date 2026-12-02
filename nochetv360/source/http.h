#ifndef NOCHETV_HTTP_H
#define NOCHETV_HTTP_H

#include <stddef.h>

typedef struct {
	int status;
	char *body;        /* siempre termina en '\0' (no cuenta en len) */
	size_t len;
	char content_type[64];
} http_response;

/*
 * Peticion HTTPS. Reutiliza conexiones (keep-alive), sigue redirecciones
 * y descomprime gzip. extra_headers: lineas "Nombre: valor\r\n" o NULL.
 * Devuelve 0 si llego una respuesta (mirar res->status).
 */
int http_request(const char *method, const char *url, const char *extra_headers,
		 const void *body, size_t body_len, http_response *res,
		 char *err, int errlen);

void http_response_free(http_response *res);
void http_close_all(void);

#endif
