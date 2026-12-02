#ifndef XENONCAST_NET_H
#define XENONCAST_NET_H

#include <stdint.h>

#define NET_ERR       -1
#define NET_TIMEOUT   -2
#define NET_CLOSED     0

/* Espera a que la consola tenga IP (Wi-Fi o cable). 0 = ok. */
int  net_start(void);
int  net_is_up(void);
void net_ip_string(char *out, int len);

/* Resuelve un nombre con el DNS de la consola. IP en orden normal (a<<24|...). */
int  net_resolve(const char *host, uint32_t *ip_out, int timeout_ms);

/* Conexion TCP bloqueante. */
typedef struct net_conn net_conn;
net_conn *net_connect(uint32_t ip, uint16_t port, int timeout_ms);
int  net_send(net_conn *c, const void *data, int len, int timeout_ms);
int  net_recv(net_conn *c, void *data, int len, int timeout_ms);
void net_close(net_conn *c);

/* No hace nada con xsdk (la red la mueve el sistema); se deja por compatibilidad. */
void net_poll(void);

#define NET_IP(a, b, c, d) \
	(((uint32_t)(a) << 24) | ((uint32_t)(b) << 16) | ((uint32_t)(c) << 8) | (uint32_t)(d))

#endif
