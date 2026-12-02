/*
 * Red para libxenon: lwIP 1.4.1 en modo NO_SYS (sin hilos ni sockets).
 * Aqui armamos un cliente DNS minimo y conexiones TCP "bloqueantes"
 * que giran llamando a network_poll() mientras esperan.
 *
 * Nota: la Xbox 360 es big endian, asi que "orden de red" == orden normal.
 */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include <ppc/timebase.h>
#include <network/network.h>
#include <lwip/tcp.h>
#include <lwip/udp.h>
#include <lwip/pbuf.h>

#include "net.h"

static int net_up;
static uint32_t dns_server;  /* 0 = puerta de enlace */

void net_poll(void)
{
	network_poll();
}

int net_start(void)
{
	int r = network_init();
	net_up = (r == NETWORK_INIT_SUCCESS);
	return net_up ? 0 : -1;
}

int net_is_up(void) { return net_up; }

void net_ip_string(char *out, int len)
{
	uint32_t a = netif.ip_addr.addr;
	snprintf(out, len, "%u.%u.%u.%u", (unsigned)(a >> 24) & 255,
		 (unsigned)(a >> 16) & 255, (unsigned)(a >> 8) & 255, (unsigned)a & 255);
}

void net_set_dns(uint32_t ip) { dns_server = ip; }

/* ------------------------------------------------------------------ */
/* DNS                                                                 */
/* ------------------------------------------------------------------ */

#define DNS_CACHE 16
static struct { char host[96]; uint32_t ip; } dns_cache[DNS_CACHE];
static int dns_cache_next;

struct dns_wait {
	uint16_t id;
	int done;
	uint32_t ip;
};

static int dns_skip_name(const uint8_t *m, int len, int pos)
{
	while (pos < len) {
		uint8_t l = m[pos];
		if (l == 0) return pos + 1;
		if ((l & 0xC0) == 0xC0) return pos + 2;   /* puntero comprimido */
		pos += l + 1;
	}
	return -1;
}

static void dns_recv_cb(void *arg, struct udp_pcb *pcb, struct pbuf *p,
			ip_addr_t *addr, u16_t port)
{
	struct dns_wait *w = arg;
	uint8_t m[512];
	int len = pbuf_copy_partial(p, m, sizeof(m), 0);
	pbuf_free(p);
	(void)pcb; (void)addr; (void)port;

	if (len < 12 || ((m[0] << 8) | m[1]) != w->id)
		return;
	int rcode = m[3] & 0x0F;
	int qd = (m[4] << 8) | m[5], an = (m[6] << 8) | m[7];
	if (rcode != 0) { w->done = -1; return; }

	int pos = 12;
	for (int i = 0; i < qd && pos > 0; i++) {
		pos = dns_skip_name(m, len, pos);
		if (pos > 0) pos += 4;
	}
	for (int i = 0; i < an && pos > 0 && pos + 10 <= len; i++) {
		pos = dns_skip_name(m, len, pos);
		if (pos < 0 || pos + 10 > len) break;
		int type = (m[pos] << 8) | m[pos + 1];
		int rdlen = (m[pos + 8] << 8) | m[pos + 9];
		pos += 10;
		if (type == 1 && rdlen == 4 && pos + 4 <= len) {
			w->ip = NET_IP(m[pos], m[pos + 1], m[pos + 2], m[pos + 3]);
			w->done = 1;
			return;
		}
		pos += rdlen;
	}
	w->done = -1;
}

static int dns_query(uint32_t server, const char *host, uint32_t *ip_out, int timeout_ms)
{
	uint8_t q[300];
	struct dns_wait w = { (uint16_t)(mftb() & 0xFFFF), 0, 0 };
	int pos = 12;

	memset(q, 0, 12);
	q[0] = w.id >> 8; q[1] = w.id & 0xFF;
	q[2] = 0x01;                  /* recursion deseada */
	q[5] = 1;                     /* una pregunta */

	const char *s = host;
	while (*s) {
		const char *dot = strchr(s, '.');
		int l = dot ? (int)(dot - s) : (int)strlen(s);
		if (l == 0 || l > 63 || pos + l + 6 > (int)sizeof(q)) return -1;
		q[pos++] = l;
		memcpy(q + pos, s, l);
		pos += l;
		s += l;
		if (*s == '.') s++;
	}
	q[pos++] = 0;
	q[pos++] = 0; q[pos++] = 1;   /* tipo A */
	q[pos++] = 0; q[pos++] = 1;   /* clase IN */

	struct udp_pcb *pcb = udp_new();
	if (!pcb) return -1;
	udp_bind(pcb, IP_ADDR_ANY, 0);
	udp_recv(pcb, dns_recv_cb, &w);

	ip_addr_t dst;
	dst.addr = server;
	uint64_t start = mftb(), last_send = 0;
	int tries = 0;
	while (!w.done && (int)tb_diff_msec(mftb(), start) < timeout_ms) {
		if (tries == 0 || tb_diff_msec(mftb(), last_send) > 1000) {
			struct pbuf *p = pbuf_alloc(PBUF_TRANSPORT, pos, PBUF_RAM);
			if (p) {
				memcpy(p->payload, q, pos);
				udp_sendto(pcb, p, &dst, 53);
				pbuf_free(p);
			}
			last_send = mftb();
			tries++;
		}
		network_poll();
	}
	udp_remove(pcb);

	if (w.done == 1) { *ip_out = w.ip; return 0; }
	return -1;
}

static int parse_ip_literal(const char *h, uint32_t *ip)
{
	unsigned a, b, c, d;
	char extra;
	if (sscanf(h, "%u.%u.%u.%u%c", &a, &b, &c, &d, &extra) == 4 &&
	    a < 256 && b < 256 && c < 256 && d < 256) {
		*ip = NET_IP(a, b, c, d);
		return 1;
	}
	return 0;
}

int net_resolve(const char *host, uint32_t *ip_out, int timeout_ms)
{
	if (parse_ip_literal(host, ip_out))
		return 0;
	for (int i = 0; i < DNS_CACHE; i++)
		if (dns_cache[i].ip && !strcmp(dns_cache[i].host, host)) {
			*ip_out = dns_cache[i].ip;
			return 0;
		}

	uint32_t gw = netif.gw.addr;
	uint32_t first = dns_server ? dns_server : gw;
	int r = dns_query(first, host, ip_out, timeout_ms);
	/* Respaldo: si fallo el elegido, probamos con el otro. */
	if (r != 0) {
		uint32_t second = dns_server ? gw : NET_IP(1, 1, 1, 1);
		if (second && second != first)
			r = dns_query(second, host, ip_out, timeout_ms);
	}
	if (r == 0 && strlen(host) < sizeof(dns_cache[0].host)) {
		strcpy(dns_cache[dns_cache_next].host, host);
		dns_cache[dns_cache_next].ip = *ip_out;
		dns_cache_next = (dns_cache_next + 1) % DNS_CACHE;
	}
	return r;
}

/* ------------------------------------------------------------------ */
/* TCP                                                                 */
/* ------------------------------------------------------------------ */

#define RX_SIZE (128 * 1024)

struct net_conn {
	struct tcp_pcb *pcb;
	int connected;
	int remote_closed;
	int error;
	uint8_t *rx;
	int rx_head, rx_len;   /* buffer circular */
};

static void tcp_err_cb(void *arg, err_t err)
{
	net_conn *c = arg;
	(void)err;
	if (!c) return;
	c->pcb = NULL;   /* lwIP ya libero el pcb */
	c->error = 1;
}

static err_t tcp_recv_cb(void *arg, struct tcp_pcb *pcb, struct pbuf *p, err_t err)
{
	net_conn *c = arg;
	(void)pcb;
	if (!c) { if (p) pbuf_free(p); return ERR_OK; }
	if (!p) { c->remote_closed = 1; return ERR_OK; }
	if (err != ERR_OK) { pbuf_free(p); return err; }

	if (c->rx_len + p->tot_len > RX_SIZE)
		return ERR_MEM;   /* lwIP lo reintenta despues */

	for (struct pbuf *q = p; q; q = q->next) {
		const uint8_t *src = q->payload;
		for (int i = 0; i < q->len; i++) {
			c->rx[(c->rx_head + c->rx_len) % RX_SIZE] = src[i];
			c->rx_len++;
		}
	}
	pbuf_free(p);
	return ERR_OK;
}

static err_t tcp_connected_cb(void *arg, struct tcp_pcb *pcb, err_t err)
{
	net_conn *c = arg;
	(void)pcb;
	if (c) c->connected = (err == ERR_OK) ? 1 : -1;
	return ERR_OK;
}

net_conn *net_connect(uint32_t ip, uint16_t port, int timeout_ms)
{
	net_conn *c = calloc(1, sizeof(*c));
	if (!c) return NULL;
	c->rx = malloc(RX_SIZE);
	c->pcb = tcp_new();
	if (!c->rx || !c->pcb) {
		if (c->pcb) tcp_abort(c->pcb);
		free(c->rx); free(c);
		return NULL;
	}
	tcp_arg(c->pcb, c);
	tcp_err(c->pcb, tcp_err_cb);
	tcp_recv(c->pcb, tcp_recv_cb);
	tcp_nagle_disable(c->pcb);

	ip_addr_t dst;
	dst.addr = ip;
	if (tcp_connect(c->pcb, &dst, port, tcp_connected_cb) != ERR_OK) {
		net_close(c);
		return NULL;
	}
	uint64_t start = mftb();
	while (!c->connected && !c->error &&
	       (int)tb_diff_msec(mftb(), start) < timeout_ms)
		network_poll();

	if (c->connected != 1) {
		net_close(c);
		return NULL;
	}
	return c;
}

int net_send(net_conn *c, const void *data, int len, int timeout_ms)
{
	const uint8_t *d = data;
	int sent = 0;
	uint64_t start = mftb();
	while (sent < len) {
		if (c->error || !c->pcb) return NET_ERR;
		int room = tcp_sndbuf(c->pcb);
		if (room > 0) {
			int n = len - sent < room ? len - sent : room;
			err_t e = tcp_write(c->pcb, d + sent, n, TCP_WRITE_FLAG_COPY);
			if (e == ERR_OK) {
				sent += n;
				tcp_output(c->pcb);
				start = mftb();
				continue;
			} else if (e != ERR_MEM) {
				return NET_ERR;
			}
		}
		network_poll();
		if ((int)tb_diff_msec(mftb(), start) > timeout_ms)
			return NET_TIMEOUT;
	}
	return sent;
}

int net_recv(net_conn *c, void *data, int len, int timeout_ms)
{
	uint64_t start = mftb();
	while (c->rx_len == 0) {
		if (c->remote_closed) return NET_CLOSED;
		if (c->error || !c->pcb) return NET_ERR;
		network_poll();
		if ((int)tb_diff_msec(mftb(), start) > timeout_ms)
			return NET_TIMEOUT;
	}
	int n = len < c->rx_len ? len : c->rx_len;
	uint8_t *out = data;
	for (int i = 0; i < n; i++)
		out[i] = c->rx[(c->rx_head + i) % RX_SIZE];
	c->rx_head = (c->rx_head + n) % RX_SIZE;
	c->rx_len -= n;

	/* Le avisamos a lwIP que ya consumimos: reabre la ventana TCP. */
	if (c->pcb) {
		int left = n;
		while (left > 0) {
			int chunk = left > 0xFFFF ? 0xFFFF : left;
			tcp_recved(c->pcb, (u16_t)chunk);
			left -= chunk;
		}
	}
	return n;
}

void net_close(net_conn *c)
{
	if (!c) return;
	if (c->pcb) {
		tcp_arg(c->pcb, NULL);
		tcp_recv(c->pcb, NULL);
		tcp_err(c->pcb, NULL);
		if (tcp_close(c->pcb) != ERR_OK)
			tcp_abort(c->pcb);
		c->pcb = NULL;
	}
	free(c->rx);
	free(c);
}
