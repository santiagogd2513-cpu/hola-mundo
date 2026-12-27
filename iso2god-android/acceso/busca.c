#include "busca.h"

#include <dirent.h>
#include <fcntl.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <strings.h>
#include <sys/stat.h>
#include <unistd.h>

static bool une(char *o, const char *a, const char *b)
{
	const size_t n = strlen(a);
	return (size_t)snprintf(o, RUTA, "%s%s%s", a, n && a[n - 1] != '/' ? "/" : "", b) < RUTA;
}

static const char *ultimo(const char *ruta)
{
	const char *b = strrchr(ruta, '/');
	return b ? b + 1 : ruta;
}

bool lee_acceso(char *t, Acceso *a)
{
	memset(a, 0, sizeof *a);
	a->peso = -1;
	if (strncmp(t, "ACCESO1", 7))
		return false;
	for (char *l = strtok(t, "\r\n"); l; l = strtok(NULL, "\r\n")) {
		char *v = strchr(l, '=');
		if (!v)
			continue;
		*v++ = 0;
		if (!strcmp(l, "nombre"))
			snprintf(a->nombre, sizeof a->nombre, "%s", v);
		else if (!strcmp(l, "disco"))
			snprintf(a->disco, sizeof a->disco, "%s", v);
		else if (!strcmp(l, "ruta")) {
			if (strlen(v) >= sizeof a->ruta)
				return false;
			strcpy(a->ruta, v);
		} else if (!strcmp(l, "titulo"))
			a->titulo = (uint32_t)strtoul(v, NULL, 16);
		else if (!strcmp(l, "media"))
			a->media = (uint32_t)strtoul(v, NULL, 16);
		else if (!strcmp(l, "peso"))
			a->peso = strtoll(v, NULL, 10);
	}
	return a->ruta[0] && a->disco[0];
}

static uint32_t be(const uint8_t *p) { return (uint32_t)p[0] << 24 | (uint32_t)p[1] << 16 | (uint32_t)p[2] << 8 | p[3]; }

static bool lee_en(int fd, off_t en, void *b, size_t n)
{
	if (lseek(fd, en, SEEK_SET) != en)
		return false;
	for (size_t va = 0; va < n;) {
		const ssize_t r = read(fd, (char *)b + va, n - va);
		if (r <= 0)
			return false;
		va += (size_t)r;
	}
	return true;
}

bool lee_xex(const char *archivo, Xex *x)
{
	const int fd = open(archivo, O_RDONLY);
	if (fd < 0)
		return false;
	uint8_t c[24], e[8], d[16];
	struct stat s;
	bool bien = !fstat(fd, &s) && lee_en(fd, 0, c, sizeof c) && !memcmp(c, "XEX2", 4) && !(be(c + 4) & 0x78);
	if (bien) {
		*x = (Xex){ .peso = s.st_size };
		const uint32_t n = be(c + 20);
		// Un programa casero puede no traer esa información: igual se abre.
		for (uint32_t i = 0; i < n && i < 256 && lee_en(fd, 24 + (off_t)i * 8, e, sizeof e); i++)
			if (be(e) == 0x00040006) {
				if (lee_en(fd, be(e + 4), d, sizeof d)) {
					x->media = be(d);
					x->titulo = be(d + 12);
				}
				break;
			}
	}
	close(fd);
	return bien;
}

// Qué tanto se parece. Muchos programas caseros traen el Title ID en cero, o comparten uno: ahí mandan el peso y el nombre.
static Certeza compara(const Acceso *a, const char *nombre, const Xex *x)
{
	const bool mismo_nombre = !strcasecmp(nombre, ultimo(a->ruta));
	if (x->titulo != a->titulo)
		return NADA;
	if (x->peso == a->peso && x->media == a->media)
		return IDENTICO;
	if (!mismo_nombre)
		return NADA;
	return a->titulo ? SEGURO : DUDOSO;     // otra versión del mismo
}

int disco_llamado(const Disco *d, int n, const char *nombre)
{
	for (int i = 0; i < n; i++)
		if (!strcasecmp(d[i].nombre, nombre))
			return i;
	return -1;
}

static void anota(Hallados *h, int disco, const char *ruta, Certeza c)
{
	for (int i = 0; i < h->n; i++)
		if (h->v[i].disco == disco && !strcasecmp(h->v[i].ruta, ruta))
			return;
	int en = h->n;
	if (en == CANDIDATOS) {
		// lleno: entra solo si es mejor que el peor
		for (int i = en = 0; i < h->n; i++)
			if (h->v[i].c <= h->v[en].c)
				en = i;
		if (h->v[en].c >= c)
			return;
	} else
		h->n++;
	h->v[en].disco = disco;
	h->v[en].c = c;
	snprintf(h->v[en].ruta, RUTA, "%s", ruta);
}

bool en_su_sitio(const Acceso *a, const Disco *d, int n, Candidato *o)
{
	const int suyo = disco_llamado(d, n, a->disco);
	char r[RUTA];
	Xex x;
	// Donde se dijo, se abre lo que haya: puede ser una versión nueva.
	if (suyo >= 0 && d[suyo].esta && une(r, d[suyo].raiz, a->ruta) && lee_xex(r, &x)) {
		o->disco = suyo;
		o->c = IDENTICO;
		strcpy(o->ruta, a->ruta);
		return true;
	}
	for (int i = 0; i < n; i++) {
		if (i == suyo || !d[i].esta || !une(r, d[i].raiz, a->ruta) || !lee_xex(r, &x))
			continue;
		const Certeza c = compara(a, ultimo(a->ruta), &x);
		if (c >= SEGURO) {
			o->disco = i;
			o->c = c;
			strcpy(o->ruta, a->ruta);
			return true;
		}
	}
	return false;
}

typedef struct { char *ruta; int hondo; } Pendiente;

// Por capas: primero lo de más afuera, que es donde se guardan los programas.
static void recorre(const Acceso *a, const Disco *d, int disco, const char *desde, int hondo, int carpetas, bool todo, Hallados *h)
{
	Pendiente *cola = malloc(sizeof *cola * (size_t)carpetas);
	int primero = 0, ultimos = 0;
	if (!cola)
		return;
	if ((cola[0].ruta = strdup(desde))) {
		cola[0].hondo = 0;
		ultimos = 1;
	}
	for (; primero < ultimos; primero++) {
		char *const aqui = cola[primero].ruta;
		char r[RUTA], dentro[RUTA];
		DIR *dir = une(r, d[disco].raiz, aqui) ? opendir(r) : NULL;
		if (dir) {
			for (struct dirent *e; (e = readdir(dir));) {
				if (!strcmp(e->d_name, ".") || !strcmp(e->d_name, "..") || !une(dentro, aqui, e->d_name) || !une(r, d[disco].raiz, dentro))
					continue;
				const size_t l = strlen(e->d_name);
				const bool xex = l > 4 && !strcasecmp(e->d_name + l - 4, ".xex");
				if (xex && e->d_type != DT_DIR) {
					Xex x;
					if (lee_xex(r, &x)) {
						const Certeza c = compara(a, e->d_name, &x);
						if (c)
							anota(h, disco, dentro, c);
					}
					continue;
				}
				if (cola[primero].hondo >= hondo || e->d_type != DT_DIR)
					continue;
				// Content son paquetes, no programas sueltos.
				if (!todo && !cola[primero].hondo && (!strcasecmp(e->d_name, "Content") || e->d_name[0] == '$'))
					continue;
				if (ultimos == carpetas) {
					h->cortada = true;
					continue;
				}
				if ((cola[ultimos].ruta = strdup(dentro)))
					cola[ultimos++].hondo = cola[primero].hondo + 1;
			}
			closedir(dir);
		}
		free(aqui);
	}
	free(cola);
}

void busca_cerca(const Acceso *a, const Disco *d, int n, Hallados *h)
{
	const int suyo = disco_llamado(d, n, a->disco);
	if (suyo < 0 || !d[suyo].esta)
		return;
	char sube[RUTA], r[RUTA];
	strcpy(sube, a->ruta);
	// La carpeta más honda que todavía exista. La raíz del disco le toca a busca_lejos.
	for (char *b; (b = strrchr(sube, '/'));) {
		*b = 0;
		struct stat s;
		if (une(r, d[suyo].raiz, sube) && !stat(r, &s) && S_ISDIR(s.st_mode)) {
			recorre(a, d, suyo, sube, 3, 400, true, h);
			return;
		}
	}
	// Estaba en una carpeta de la raíz: se miran las de al lado.
	recorre(a, d, suyo, "", 1, 400, false, h);
}

void busca_lejos(const Acceso *a, const Disco *d, int n, int carpetas, Hallados *h)
{
	for (int i = 0; i < n; i++)
		if (d[i].esta)
			recorre(a, d, i, "", 5, carpetas, false, h);
}

const Candidato *el_unico(const Hallados *h)
{
	const Candidato *o = NULL;
	int iguales = 0;
	for (int i = 0; i < h->n; i++) {
		if (!o || h->v[i].c > o->c) {
			o = &h->v[i];
			iguales = 1;
		} else if (h->v[i].c == o->c)
			iguales++;
	}
	return o && o->c >= SEGURO && iguales == 1 ? o : NULL;
}
