#ifndef NOCHETV_NET_H
#define NOCHETV_NET_H

#include <stdint.h>

#define NET_ERR       -1
#define NET_TIMEOUT   -2
#define NET_CLOSED     0

/* Arranca la tarjeta de red y pide IP por DHCP. 0 = ok. */
int  net_start(void);
int  net_is_up(void);
void net_ip_string(char *out, int len);

/* Servidor DNS: 0 = usar el router (puerta de enlace). IP en orden de red. */
void net_set_dns(uint32_t ip);
int  net_resolve(const char *host, uint32_t *ip_out, int timeout_ms);

/* Conexion TCP bloqueante sobre la API "raw" de lwIP. */
typedef struct net_conn net_conn;
net_conn *net_connect(uint32_t ip, uint16_t port, int timeout_ms);
int  net_send(net_conn *c, const void *data, int len, int timeout_ms);
int  net_recv(net_conn *c, void *data, int len, int timeout_ms);
void net_close(net_conn *c);

/* Mantiene viva la pila de red; llamarlo seguido mientras se espera. */
void net_poll(void);

#define NET_IP(a, b, c, d) \
	(((uint32_t)(a) << 24) | ((uint32_t)(b) << 16) | ((uint32_t)(c) << 8) | (uint32_t)(d))

#endif
