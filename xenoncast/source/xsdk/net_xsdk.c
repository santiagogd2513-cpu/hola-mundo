/*
 * Red sobre xsdk: sockets normales encima de la red del propio sistema de
 * la Xbox (XAM). Usa la conexion que tenga la consola: Wi-Fi o cable.
 */
#include <errno.h>
#include <netdb.h>
#include <poll.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/socket.h>
#include <netinet/in.h>
#include <unistd.h>

#include "xsdk/net.h"

#include "../net.h"
#include "../platform.h"

/* Buferes grandes (63 KB, el maximo de XAM): descargas mucho mas rapidas. */
const XsdkNetworkLimits xsdk_network_limits = { 32, 8, 63, 32 };

static int net_up;
static uint32_t my_ip;

struct net_conn {
	int fd;
};

int net_start(void)
{
	uint64_t start = plat_ms();
	for (;;) {
		struct in_addr a;
		int r = xsdk_net_address(&a);
		if (r == 0) {
			my_ip = ntohl(a.s_addr);
			net_up = 1;
			plat_log("xenoncast: red lista, IP %u.%u.%u.%u", (unsigned)(my_ip >> 24),
				 (unsigned)(my_ip >> 16) & 255, (unsigned)(my_ip >> 8) & 255, (unsigned)my_ip & 255);
			return 0;
		}
		if (r != EAGAIN || plat_ms() - start > 15000) {
			plat_log("xenoncast: sin red (codigo %d)", r);
			return -1;
		}
		plat_sleep_ms(250);
	}
}

int net_is_up(void) { return net_up; }

void net_ip_string(char *out, int len)
{
	snprintf(out, len, "%u.%u.%u.%u", (unsigned)(my_ip >> 24), (unsigned)(my_ip >> 16) & 255,
		 (unsigned)(my_ip >> 8) & 255, (unsigned)my_ip & 255);
}

int net_resolve(const char *host, uint32_t *ip_out, int timeout_ms)
{
	struct addrinfo hints, *res = NULL;
	(void)timeout_ms;   /* el DNS de la consola tiene su propio tiempo limite */
	memset(&hints, 0, sizeof(hints));
	hints.ai_family = AF_INET;
	hints.ai_socktype = SOCK_STREAM;
	int r = getaddrinfo(host, NULL, &hints, &res);
	if (r != 0 || !res) {
		plat_log("xenoncast: DNS fallo para %s (%d)", host, r);
		return -1;
	}
	*ip_out = ntohl(((struct sockaddr_in *)res->ai_addr)->sin_addr.s_addr);
	freeaddrinfo(res);
	return 0;
}

net_conn *net_connect(uint32_t ip, uint16_t port, int timeout_ms)
{
	int fd = socket(AF_INET, SOCK_STREAM, 0);
	if (fd < 0) return NULL;
	struct timeval tv = { timeout_ms / 1000, (timeout_ms % 1000) * 1000 };
	setsockopt(fd, SOL_SOCKET, SO_SNDTIMEO, &tv, sizeof(tv));

	struct sockaddr_in sa;
	memset(&sa, 0, sizeof(sa));
	sa.sin_family = AF_INET;
	sa.sin_port = htons(port);
	sa.sin_addr.s_addr = htonl(ip);
	if (connect(fd, (struct sockaddr *)&sa, sizeof(sa)) != 0) {
		plat_log("xenoncast: connect fallo (errno %d)", errno);
		close(fd);
		return NULL;
	}
	net_conn *c = malloc(sizeof(*c));
	if (!c) { close(fd); return NULL; }
	c->fd = fd;
	return c;
}

int net_send(net_conn *c, const void *data, int len, int timeout_ms)
{
	const char *p = data;
	int sent = 0;
	(void)timeout_ms;
	while (sent < len) {
		int n = send(c->fd, p + sent, len - sent, 0);
		if (n < 0) {
			if (errno == EAGAIN || errno == EWOULDBLOCK) return NET_TIMEOUT;
			if (errno == EINTR) continue;
			return NET_ERR;
		}
		sent += n;
	}
	return sent;
}

int net_recv(net_conn *c, void *data, int len, int timeout_ms)
{
	struct pollfd pfd = { c->fd, POLLIN, 0 };
	int r = poll(&pfd, 1, timeout_ms);
	if (r == 0) return NET_TIMEOUT;
	if (r < 0) return NET_ERR;
	int n = recv(c->fd, data, len, 0);
	if (n < 0) {
		if (errno == EAGAIN || errno == EWOULDBLOCK) return NET_TIMEOUT;
		return NET_ERR;
	}
	return n;   /* 0 = el servidor cerro */
}

void net_close(net_conn *c)
{
	if (!c) return;
	close(c->fd);
	free(c);
}

void net_poll(void) {}
