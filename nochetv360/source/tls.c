/*
 * HTTPS en la consola: mbedTLS 3.6 sobre nuestras conexiones TCP.
 * Valida la cadena de certificados contra las raices de Mozilla y el
 * nombre del servidor. (Las fechas no, porque el reloj puede estar mal.)
 */
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include <ppc/timebase.h>

#include <mbedtls/ssl.h>
#include <mbedtls/entropy.h>
#include <mbedtls/ctr_drbg.h>
#include <mbedtls/x509_crt.h>
#include <mbedtls/error.h>
#include <mbedtls/net_sockets.h>   /* solo por los codigos de error */
#include <psa/crypto.h>

#include "net.h"
#include "tls.h"

#define IO_TIMEOUT_MS 15000

extern const char cacert_pem[];
extern const char cacert_pem_end[];

static mbedtls_entropy_context entropy;
static mbedtls_ctr_drbg_context drbg;
static mbedtls_x509_crt cacerts;
static mbedtls_ssl_config conf;
static int ready;

struct tls_conn {
	net_conn *tcp;
	mbedtls_ssl_context ssl;
	int handshake_done;
};

/*
 * Entropia: la consola no expone un generador de numeros aleatorios por
 * hardware en libxenon, asi que medimos el "temblor" del contador de
 * tiempo del CPU mientras hace trabajo de duracion variable.
 */
int mbedtls_hardware_poll(void *data, unsigned char *output, size_t len, size_t *olen)
{
	static volatile uint32_t sink;
	(void)data;
	for (size_t i = 0; i < len; i++) {
		uint8_t acc = 0;
		for (int bit = 0; bit < 8; bit++) {
			uint64_t t0 = mftb();
			uint32_t x = (uint32_t)t0;
			for (int k = 0; k < 64 + (int)(t0 & 63); k++)
				x = x * 1103515245u + 12345u;
			sink ^= x;
			uint64_t t1 = mftb();
			acc = (uint8_t)((acc << 1) | ((t1 ^ (t1 >> 3) ^ x) & 1));
		}
		output[i] = acc ^ (uint8_t)sink;
	}
	*olen = len;
	return 0;
}

static void errstr(int ret, char *err, int errlen, const char *what)
{
	char buf[96];
	mbedtls_strerror(ret, buf, sizeof(buf));
	snprintf(err, errlen, "%s (-0x%04X %s)", what, -ret, buf);
}

int tls_global_init(char *err, int errlen)
{
	int ret;
	if (ready) return 0;

	mbedtls_entropy_init(&entropy);
	mbedtls_ctr_drbg_init(&drbg);
	mbedtls_x509_crt_init(&cacerts);
	mbedtls_ssl_config_init(&conf);

	if ((ret = psa_crypto_init()) != PSA_SUCCESS) {
		snprintf(err, errlen, "PSA no arranco (%d)", ret);
		return -1;
	}
	const char *pers = "NocheTV360";
	ret = mbedtls_ctr_drbg_seed(&drbg, mbedtls_entropy_func, &entropy,
				    (const unsigned char *)pers, strlen(pers));
	if (ret) { errstr(ret, err, errlen, "Aleatorio"); return -1; }

	size_t pem_len = (size_t)(cacert_pem_end - cacert_pem);   /* incluye el \0 */
	ret = mbedtls_x509_crt_parse(&cacerts, (const unsigned char *)cacert_pem, pem_len);
	if (ret < 0) { errstr(ret, err, errlen, "Certificados"); return -1; }

	ret = mbedtls_ssl_config_defaults(&conf, MBEDTLS_SSL_IS_CLIENT,
					  MBEDTLS_SSL_TRANSPORT_STREAM,
					  MBEDTLS_SSL_PRESET_DEFAULT);
	if (ret) { errstr(ret, err, errlen, "Config TLS"); return -1; }
	mbedtls_ssl_conf_authmode(&conf, MBEDTLS_SSL_VERIFY_REQUIRED);
	mbedtls_ssl_conf_ca_chain(&conf, &cacerts, NULL);
	mbedtls_ssl_conf_rng(&conf, mbedtls_ctr_drbg_random, &drbg);
	mbedtls_ssl_conf_read_timeout(&conf, IO_TIMEOUT_MS);

	ready = 1;
	return 0;
}

static int bio_send(void *ctx, const unsigned char *buf, size_t len)
{
	int r = net_send(ctx, buf, (int)len, IO_TIMEOUT_MS);
	if (r == NET_TIMEOUT) return MBEDTLS_ERR_SSL_TIMEOUT;
	if (r < 0) return MBEDTLS_ERR_NET_SEND_FAILED;
	return r;
}

static int bio_recv_timeout(void *ctx, unsigned char *buf, size_t len, uint32_t timeout)
{
	int r = net_recv(ctx, buf, (int)len, timeout ? (int)timeout : IO_TIMEOUT_MS);
	if (r == NET_TIMEOUT) return MBEDTLS_ERR_SSL_TIMEOUT;
	if (r < 0) return MBEDTLS_ERR_NET_RECV_FAILED;
	return r;   /* 0 = el servidor cerro */
}

tls_conn *tls_open(const char *host, uint16_t port, char *err, int errlen)
{
	uint32_t ip;
	int ret;

	if (!ready && tls_global_init(err, errlen) != 0)
		return NULL;
	if (net_resolve(host, &ip, 4000) != 0) {
		snprintf(err, errlen, "No se encontro %s (DNS)", host);
		return NULL;
	}

	tls_conn *t = calloc(1, sizeof(*t));
	if (!t) { snprintf(err, errlen, "Sin memoria"); return NULL; }

	t->tcp = net_connect(ip, port, 8000);
	if (!t->tcp) {
		snprintf(err, errlen, "No se pudo conectar a %s", host);
		free(t);
		return NULL;
	}

	mbedtls_ssl_init(&t->ssl);
	if ((ret = mbedtls_ssl_setup(&t->ssl, &conf)) != 0 ||
	    (ret = mbedtls_ssl_set_hostname(&t->ssl, host)) != 0) {
		errstr(ret, err, errlen, "TLS");
		tls_close(t);
		return NULL;
	}
	mbedtls_ssl_set_bio(&t->ssl, t->tcp, bio_send, NULL, bio_recv_timeout);

	while ((ret = mbedtls_ssl_handshake(&t->ssl)) != 0) {
		if (ret == MBEDTLS_ERR_SSL_WANT_READ || ret == MBEDTLS_ERR_SSL_WANT_WRITE)
			continue;
		if (ret == MBEDTLS_ERR_X509_CERT_VERIFY_FAILED)
			snprintf(err, errlen, "Certificado no valido para %s", host);
		else
			errstr(ret, err, errlen, "Fallo la conexion segura");
		tls_close(t);
		return NULL;
	}
	t->handshake_done = 1;
	return t;
}

int tls_write_all(tls_conn *t, const void *data, int len)
{
	const unsigned char *p = data;
	int done = 0;
	while (done < len) {
		int r = mbedtls_ssl_write(&t->ssl, p + done, len - done);
		if (r == MBEDTLS_ERR_SSL_WANT_READ || r == MBEDTLS_ERR_SSL_WANT_WRITE)
			continue;
		if (r < 0) return r;
		done += r;
	}
	return done;
}

int tls_read(tls_conn *t, void *data, int len)
{
	for (;;) {
		int r = mbedtls_ssl_read(&t->ssl, data, len);
		if (r == MBEDTLS_ERR_SSL_WANT_READ || r == MBEDTLS_ERR_SSL_WANT_WRITE)
			continue;
		/* TLS 1.3: los "tickets" de sesion llegan como mensajes sueltos. */
		if (r == MBEDTLS_ERR_SSL_RECEIVED_NEW_SESSION_TICKET)
			continue;
		if (r == MBEDTLS_ERR_SSL_PEER_CLOSE_NOTIFY)
			return 0;
		return r;
	}
}

void tls_close(tls_conn *t)
{
	if (!t) return;
	if (t->handshake_done)
		mbedtls_ssl_close_notify(&t->ssl);
	if (t->tcp)
		net_close(t->tcp);
	mbedtls_ssl_free(&t->ssl);
	free(t);
}
