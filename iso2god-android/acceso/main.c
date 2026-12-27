// Acceso directo: el programa que va dentro del GOD. Lee acceso.txt, que está a su lado, y abre el programa de verdad en su
// propia carpeta. Si ya no está ahí, lo busca; si hay varios, pregunta. Solo enciende la pantalla cuando tiene algo que decir.
#include <errno.h>
#include <fcntl.h>
#include <stdarg.h>
#include <stdio.h>
#include <string.h>
#include <unistd.h>

#include "busca.h"
#include "xsdk/gpu.h"
#include "xsdk/kernel.h"
#include "xsdk/log.h"
#include "xsdk/present.h"
#include "xsdk/text.h"
#include "xsdk/thread.h"
#include "xsdk/xam.h"

// Los mismos nombres que da el FTP. Cada disco se abre con un nombre propio enlazado a su dispositivo.
static const struct { const char *nombre, *raiz, *aparato; } lista[] = {
	{ "Hdd1", "ADHdd1:/", "\\Device\\Harddisk0\\Partition1" },
	{ "Usb0", "ADUsb0:/", "\\Device\\Mass0" },
	{ "Usb1", "ADUsb1:/", "\\Device\\Mass1" },
	{ "Usb2", "ADUsb2:/", "\\Device\\Mass2" },
	{ "UsbMu0", "ADUsbMu0:/", "\\Device\\Mass0PartitionFile\\Storage" },
	{ "UsbMu1", "ADUsbMu1:/", "\\Device\\Mass1PartitionFile\\Storage" },
	{ "UsbMu2", "ADUsbMu2:/", "\\Device\\Mass2PartitionFile\\Storage" },
	{ "Mu0", "ADMu0:/", "\\Device\\Mu0" },
	{ "Mu1", "ADMu1:/", "\\Device\\Mu1" },
	{ "IntUsb", "ADIntUsb:/", "\\Device\\BuiltInMuUsb\\Storage" },
	{ "IntMmc", "ADIntMmc:/", "\\Device\\BuiltInMuMmc\\Storage" },
	{ "IntSfc", "ADIntSfc:/", "\\Device\\BuiltInMuSfc" },
};
enum { CUANTOS = sizeof lista / sizeof *lista };
_Static_assert((int)CUANTOS <= (int)DISCOS, "no caben");
static Disco discos[CUANTOS];

static void texto(ANSI_STRING *o, const char *t)
{
	o->length = (uint16_t)strlen(t);
	o->maximum_length = (uint16_t)(o->length + 1);
	o->pointer = t;
}

static bool esta_puesto(const char *raiz)
{
	// Sin pasar por open(): una memoria que no está no tiene que llenar el registro de errores.
	char r[24];
	snprintf(r, sizeof r, "%.*s\\", (int)strlen(raiz) - 1, raiz);
	ANSI_STRING n;
	texto(&n, r);
	OBJECT_ATTRIBUTES o = { .root_directory = OB_DOS_DEVICES, .name = &n };
	IO_STATUS_BLOCK io;
	HANDLE h;
	if (!NT_SUCCESS(NtCreateFile(&h, 0x80000000u | SYNCHRONIZE, &o, &io, NULL, 0, FILE_SHARE_READ | FILE_SHARE_WRITE,
			FILE_OPEN, FILE_DIRECTORY_FILE | FILE_SYNCHRONOUS_IO_NONALERT)))
		return false;
	(void)NtClose(h);
	return true;
}

static void mira_discos(void)
{
	for (int i = 0; i < CUANTOS; i++) {
		char n[40];
		snprintf(n, sizeof n, "\\??\\%.*s", (int)strlen(lista[i].raiz) - 1, lista[i].raiz);
		ANSI_STRING de, a;
		texto(&de, n);
		texto(&a, lista[i].aparato);
		(void)ObDeleteSymbolicLink(&de);
		(void)ObCreateSymbolicLink(&de, &a);
		discos[i] = (Disco){ lista[i].nombre, lista[i].raiz, esta_puesto(lista[i].raiz) };
	}
}

// --- pantalla ---
enum { FONDO = 0xFF0E0F14, VERDE = 0xFF7CDA45, BLANCO = 0xFFFFFFFF, GRIS = 0xFF9AA0AE, MARGEN = 80, ANCHO_LINEA = 1120 };
static enum { SIN_ABRIR, PRENDIDA, NO_PRENDE } pantalla;
static uint32_t ancho, alto;

static bool prende(void)
{
	if (pantalla)
		return pantalla == PRENDIDA;      // si no prendió, no se vuelve a intentar: abrir la GPU dos veces la tumba
#ifdef PRUEBA
	extern void pantalla_nitida(bool si);
	pantalla_nitida(true);
#endif
	NTSTATUS s = xsdk_gpu_open();
	if (NT_SUCCESS(s))
		s = xsdk_present_open(XSDK_DISPLAY_720P, 2, 1, &ancho, &alto);
	if (NT_SUCCESS(s))
		s = xsdk_text_open();
	if (!NT_SUCCESS(s))
		xsdk_log_write("pantalla: 0x%08X", (unsigned)s);
	pantalla = NT_SUCCESS(s) ? PRENDIDA : NO_PRENDE;
	return NT_SUCCESS(s);
}

// Los nombres de archivo vienen de a un byte por letra; la letra de la pantalla es UTF-8.
static const char *utf8(const char *de, char *o, size_t cabe)
{
	size_t n = 0;
	for (; *de && n + 3 < cabe; de++) {
		const uint8_t c = (uint8_t)*de;
		if (c < 0x80)
			o[n++] = (char)c;
		else {
			o[n++] = (char)(0xC0 | c >> 6);
			o[n++] = (char)(0x80 | (c & 63));
		}
	}
	o[n] = 0;
	return o;
}

// Escribe partiendo en líneas; devuelve la altura donde sigue. Las rutas no traen espacios donde uno quisiera: se parte donde toque.
static int32_t escribe(int32_t y, uint32_t escala, uint32_t color, const char *t)
{
	const uint32_t caben = ANCHO_LINEA / (XSDK_TEXT_CELL_WIDTH * escala);
	while (*t) {
		char l[512];
		size_t n = 0, corte = 0;
		uint32_t letras = 0;
		while (t[n] && t[n] != '\n' && n + 5 < sizeof l) {
			if (((uint8_t)t[n] & 0xC0) != 0x80 && letras++ == caben)
				break;
			if (t[n] == ' ' || t[n] == '\\')
				corte = n + 1;
			n++;
		}
		if (t[n] && t[n] != '\n' && corte)
			n = corte;
		memcpy(l, t, n);
		l[n] = 0;
		xsdk_text_draw(MARGEN, y, escala, color, l);
		y += (int32_t)(XSDK_TEXT_CELL_HEIGHT * escala) + 6;
		t += n;
		if (*t == '\n')
			t++;
	}
	return y;
}

static bool empieza(uint32_t *direccion)
{
	// Con el menú guía abierto un cuadro puede tardar lo que sea: se espera, nunca se sale por eso.
	NTSTATUS s;
	for (int i = 0; !NT_SUCCESS(s = xsdk_present_begin(direccion, 1000)); i++) {
		if (!i)
			xsdk_log_write("cuadro: 0x%08X", (unsigned)s);
		(void)xsdk_thread_sleep(10);
	}
	xsdk_gpu_set_target(ancho, alto);
	return true;
}

static void termina(uint32_t direccion)
{
	xsdk_gpu_resolve(direccion, ancho, alto, FONDO);
	xsdk_present_end();
}

// Un aviso que se queda puesto mientras se busca.
static void espera_diciendo(const char *titulo, const char *t)
{
	if (!prende())
		return;
	for (int i = 0; i < 3; i++) {
		uint32_t d;
		if (empieza(&d)) {
			(void)escribe(escribe(120, 3, VERDE, titulo) + 30, 2, BLANCO, t);
			termina(d);
		}
	}
}

static uint32_t oprimidos(void)
{
	static uint32_t antes = ~0u;       // lo que ya venía oprimido no cuenta
	uint32_t b = 0;
	for (uint32_t u = 0; u < 4; u++) {
		INPUT_STATE s = { 0 };
		if (XamInputGetState(u, 0, &s) != ERROR_SUCCESS)
			continue;
		b |= s.gamepad.buttons;
		if (s.gamepad.thumb_ly > 16000)
			b |= INPUT_GAMEPAD_DPAD_UP;
		if (s.gamepad.thumb_ly < -16000)
			b |= INPUT_GAMEPAD_DPAD_DOWN;
	}
#ifdef PRUEBA
	static int vueltas;                // en el emulador, sin manos: abajo a los 4 segundos y A a los 8
	vueltas++;
	b |= vueltas == 240 ? INPUT_GAMEPAD_DPAD_DOWN : vueltas == 480 ? INPUT_GAMEPAD_A : 0;
#endif
	const uint32_t nuevos = b & ~antes;
	antes = b;
	return nuevos;
}

static void ruta_vista(const Candidato *c, char *o, size_t cabe)
{
	char r[RUTA + 32], u[2 * RUTA];
	snprintf(r, sizeof r, "%s\\%s", lista[c->disco].nombre, c->ruta);
	for (char *p = r; *p; p++)
		if (*p == '/')
			*p = '\\';
	snprintf(o, cabe, "%s", utf8(r, u, sizeof u));
}

// Devuelve el escogido o NULL si se sale. Sin candidatos solo muestra el mensaje.
static const Candidato *pregunta(const char *titulo, const char *t, const Hallados *h)
{
	if (!prende())
		return NULL;
	int cual = 0;
	for (;;) {
		const uint32_t b = xsdk_system_ui_open() ? (oprimidos(), 0) : oprimidos();
		if (b & (INPUT_GAMEPAD_B | INPUT_GAMEPAD_BACK) || (!h->n && b & INPUT_GAMEPAD_A))
			return NULL;
		if (h->n && b & INPUT_GAMEPAD_A)
			return &h->v[cual];
		if (h->n && b & INPUT_GAMEPAD_DPAD_DOWN)
			cual = (cual + 1) % h->n;
		if (h->n && b & INPUT_GAMEPAD_DPAD_UP)
			cual = (cual + h->n - 1) % h->n;
		uint32_t d;
		if (!empieza(&d))
			continue;
		int32_t y = escribe(escribe(60, 3, VERDE, titulo) + 16, 2, BLANCO, t) + 14;
		// Se ven tres alrededor del escogido: las rutas largas ocupan varias líneas.
		const int desde = h->n <= 4 || cual < 2 ? 0 : cual > h->n - 3 ? h->n - 4 : cual - 1;
		for (int i = desde; i < h->n && i < desde + 4; i++) {
			char r[2 * RUTA + 40], l[2 * RUTA + 48];
			ruta_vista(&h->v[i], r, sizeof r);
			snprintf(l, sizeof l, "%s %s", i == cual ? ">" : " ", r);
			y = escribe(y, 2, i == cual ? VERDE : GRIS, l) + 4;
		}
		xsdk_text_draw(MARGEN, 640, 2, GRIS, h->n ? "A: abrir     Arriba y abajo: escoger     B: salir" : "A o B: salir");
		termina(d);
	}
}

static void abre(const Candidato *c)
{
	char r[RUTA + 80];
	snprintf(r, sizeof r, "%s\\%s", lista[c->disco].aparato, c->ruta);
	for (char *p = r; *p; p++)
		if (*p == '/')
			*p = '\\';
	xsdk_log_write("abre %s", r);
	(void)xsdk_launch(r, NULL, 0);        // solo vuelve si falló
	char t[RUTA * 2 + 200], v[2 * RUTA + 40];
	const int e = errno;
	ruta_vista(c, v, sizeof v);
	snprintf(t, sizeof t, "La consola no quiso abrir:\n%s\n(error %d)", v, e);
	const Hallados nada = { .n = 0 };
	(void)pregunta("No se pudo abrir", t, &nada);
}

int main(void)
{
	static char t[4096];
	static Acceso a;
	static Hallados h;
	static char m[2 * RUTA + 600], v[2 * RUTA + 40], nombre[2 * TEXTO];
	const Hallados nada = { .n = 0 };
	const int fd = open("game:/acceso.txt", O_RDONLY);
	const ssize_t n = fd < 0 ? -1 : read(fd, t, sizeof t - 1);
	if (fd >= 0)
		close(fd);
	t[n > 0 ? n : 0] = 0;
	if (!lee_acceso(t, &a)) {
		(void)pregunta("Acceso directo dañado", "No se pudo leer a dónde apunta. Vuelve a crearlo desde ISO 2 GOD.", &nada);
		return 1;
	}
	utf8(a.nombre[0] ? a.nombre : "Acceso directo", nombre, sizeof nombre);
	xsdk_log_write("apunta a %s, %s", a.disco, a.ruta);
	mira_discos();
	for (int i = 0; i < CUANTOS; i++)
		if (discos[i].esta)
			xsdk_log_write("disco %s", discos[i].nombre);
	Candidato c;
	if (en_su_sitio(&a, discos, CUANTOS, &c)) {
		abre(&c);
		return 1;
	}
	Candidato suyo = { .disco = disco_llamado(discos, CUANTOS, a.disco) };
	strcpy(suyo.ruta, a.ruta);
	if (suyo.disco < 0)
		snprintf(v, sizeof v, "%s (un disco que no conozco)", a.disco);
	else
		ruta_vista(&suyo, v, sizeof v);
	snprintf(m, sizeof m, "Ya no está en:\n%s\n\nLo estoy buscando...", v);
	espera_diciendo(nombre, m);
	busca_cerca(&a, discos, CUANTOS, &h);
	const Candidato *o = el_unico(&h);
	if (!o) {
		busca_lejos(&a, discos, CUANTOS, 3000, &h);
		o = el_unico(&h);
	}
	xsdk_log_write("candidatos: %d%s", h.n, h.cortada ? ", sin terminar" : "");
	if (!o && h.n) {
		snprintf(m, sizeof m, "Ya no está en %s\nEncontré %s. ¿Cuál abro?", v, h.n == 1 ? "este, pero no estoy seguro de que sea" : "varios");
		if (h.n == 1)
			snprintf(m, sizeof m, "Ya no está en %s\nEncontré este, que se parece. ¿Lo abro?", v);
		o = pregunta(nombre, m, &h);
		if (!o)
			return 0;
	}
	if (o) {
		abre(o);
		return 1;
	}
	const bool falta = suyo.disco >= 0 && !discos[suyo.disco].esta;
	snprintf(m, sizeof m, "No lo encontré. Lo busqué en:\n%s\n\n%s", v,
		falta ? "Ese disco no está conectado. Conéctalo y vuelve a abrir el acceso directo."
		      : "Tampoco está en los otros discos. Si lo borraste, borra también este acceso directo; si le cambiaste el nombre al "
			"programa, crea el acceso otra vez desde ISO 2 GOD.");
	(void)pregunta(nombre, m, &nada);
	return 0;
}
