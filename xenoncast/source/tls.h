#ifndef XENONCAST_TLS_H
#define XENONCAST_TLS_H

#include <stdint.h>

/* Carga los certificados raiz y prepara el generador aleatorio. */
int tls_global_init(char *err, int errlen);

typedef struct tls_conn tls_conn;

tls_conn *tls_open(const char *host, uint16_t port, char *err, int errlen);
int  tls_write_all(tls_conn *t, const void *data, int len);
int  tls_read(tls_conn *t, void *data, int len);   /* >0 bytes, 0 fin, <0 error */
void tls_close(tls_conn *t);

#endif
