// cc -std=gnu17 -g -fsanitize=address,undefined -I. -o SALIDA prueba/prueba.c busca.c && SALIDA CARPETA_VACIA
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/stat.h>
#include "busca.h"

static char base[200];
static int fallas;
#define SI(x) do { if (!(x)) { printf("FALLA %s:%d %s\n", caso, __LINE__, #x); fallas++; } } while (0)
static const char *caso;

static void pon(const char *ruta, uint32_t titulo, uint32_t media, int relleno, uint32_t banderas)
{
	char r[600], c[700];
	snprintf(r, sizeof r, "%s/%s", base, ruta);
	snprintf(c, sizeof c, "mkdir -p \"$(dirname '%s')\"", r);
	if (system(c)) abort();
	uint8_t b[64] = "XEX2";
	const uint32_t w[] = { [1] = banderas, [2] = 64, [5] = 1, [6] = 0x40006, [7] = 32, [8] = media, [11] = titulo };
	for (unsigned i = 1; i < 12; i++)
		for (int k = 0; k < 4; k++) b[i * 4 + k] = (uint8_t)(w[i] >> (24 - 8 * k));
	FILE *f = fopen(r, "wb");
	fwrite(b, 1, 64, f);
	for (int i = 0; i < relleno; i++) fputc(1, f);
	fclose(f);
}
static void limpia(const char *c) { caso = c; char s[300]; snprintf(s, sizeof s, "rm -rf '%s'/Hdd1 '%s'/Usb0 '%s'/Usb1; mkdir -p '%s'/Hdd1 '%s'/Usb0", base, base, base, base, base); if (system(s)) abort(); }

int main(int n, char **v)
{
	if (n < 2) return 2;
	snprintf(base, sizeof base, "%s", v[1]);
	char r0[220], r1[220], r2[220];
	snprintf(r0, sizeof r0, "%s/Hdd1/", base); snprintf(r1, sizeof r1, "%s/Usb0/", base); snprintf(r2, sizeof r2, "%s/Usb1/", base);
	Disco d[] = { { "Hdd1", r0, true }, { "Usb0", r1, true }, { "Usb1", r2, false } };
	Acceso a;
	char t[] = "ACCESO1\nnombre=Dash=Launch\r\ndisco=hdd1\nruta=Apps/DL/default.xex\ntitulo=000000AB\nmedia=00000007\npeso=164\n";
	caso = "leer";
	SI(lee_acceso(t, &a)); SI(!strcmp(a.nombre, "Dash=Launch")); SI(a.titulo == 0xAB && a.media == 7 && a.peso == 164); SI(!strcmp(a.ruta, "Apps/DL/default.xex"));
	Acceso x; char mala[] = "otra cosa"; SI(!lee_acceso(mala, &x)); char corta[] = "ACCESO1\ndisco=Hdd1\n"; SI(!lee_acceso(corta, &x));
	Candidato c; Hallados h;

	limpia("en su sitio, y otra versión"); pon("Hdd1/Apps/DL/default.xex", 0xCD, 1, 5, 1);
	SI(en_su_sitio(&a, d, 3, &c) && c.disco == 0);
	limpia("cambió de disco"); pon("Usb0/Apps/DL/default.xex", 0xAB, 7, 100, 1);
	SI(en_su_sitio(&a, d, 3, &c) && c.disco == 1);
	limpia("en ese sitio de otro disco hay otro programa"); pon("Usb0/Apps/DL/default.xex", 0xAC, 7, 100, 1);
	SI(!en_su_sitio(&a, d, 3, &c));
	limpia("un plugin no se abre"); pon("Hdd1/Apps/DL/default.xex", 0xAB, 7, 100, 0xA);
	SI(!en_su_sitio(&a, d, 3, &c));

	limpia("le cambiaron el nombre a la carpeta"); pon("Hdd1/Apps/Dash Launch 3.21/default.xex", 0xAB, 7, 100, 1); pon("Hdd1/Apps/FS/default.xex", 0xAF, 7, 100, 1);
	SI(!en_su_sitio(&a, d, 3, &c)); h = (Hallados){ 0 }; busca_cerca(&a, d, 3, &h);
	SI(h.n == 1 && el_unico(&h) && !strcmp(el_unico(&h)->ruta, "Apps/Dash Launch 3.21/default.xex"));
	limpia("le cambiaron el nombre al ejecutable"); pon("Hdd1/Apps/DL/dl.xex", 0xAB, 7, 100, 1);
	h = (Hallados){ 0 }; busca_cerca(&a, d, 3, &h); SI(el_unico(&h) && !strcmp(el_unico(&h)->ruta, "Apps/DL/dl.xex"));
	limpia("dos copias iguales: preguntar"); pon("Hdd1/Apps/A/default.xex", 0xAB, 7, 100, 1); pon("Hdd1/Apps/B/default.xex", 0xAB, 7, 100, 1);
	h = (Hallados){ 0 }; busca_cerca(&a, d, 3, &h); SI(h.n == 2 && !el_unico(&h));
	limpia("la igual le gana a otra versión"); pon("Hdd1/Apps/A/default.xex", 0xAB, 7, 90, 1); pon("Hdd1/Apps/B/default.xex", 0xAB, 7, 100, 1);
	h = (Hallados){ 0 }; busca_cerca(&a, d, 3, &h); SI(h.n == 2 && el_unico(&h) && !strcmp(el_unico(&h)->ruta, "Apps/B/default.xex"));
	limpia("se mudó a otro disco"); pon("Usb0/cosas/x/DL/default.xex", 0xAB, 7, 100, 1); pon("Usb0/Content/default.xex", 0xAB, 7, 100, 1);
	h = (Hallados){ 0 }; busca_cerca(&a, d, 3, &h); SI(!h.n); busca_lejos(&a, d, 3, 3000, &h); SI(h.n == 1 && el_unico(&h) && el_unico(&h)->disco == 1);
	limpia("carpeta de la raíz");
	Acceso raiz = a; strcpy(raiz.ruta, "DL/default.xex"); pon("Hdd1/DL2/default.xex", 0xAB, 7, 100, 1);
	h = (Hallados){ 0 }; busca_cerca(&raiz, d, 3, &h); SI(h.n == 1);
	limpia("sin Title ID");
	Acceso cero = a; cero.titulo = 0; pon("Hdd1/Apps/Otro/default.xex", 0, 7, 40, 1);
	h = (Hallados){ 0 }; busca_cerca(&cero, d, 3, &h); SI(h.n == 1 && !el_unico(&h));
	pon("Hdd1/Apps/DL2/default.xex", 0, 7, 100, 1); h = (Hallados){ 0 }; busca_cerca(&cero, d, 3, &h);
	SI(h.n == 2 && el_unico(&h) && !strcmp(el_unico(&h)->ruta, "Apps/DL2/default.xex"));
	limpia("muchos dudosos no tapan al bueno");
	for (int i = 0; i < 30; i++) { char r[80]; snprintf(r, sizeof r, "Hdd1/Apps/p%d/default.xex", i); pon(r, 0, 7, i == 17 ? 100 : 300 + i, 1); }
	h = (Hallados){ 0 }; busca_cerca(&cero, d, 3, &h); SI(h.n == CANDIDATOS && el_unico(&h) && !strcmp(el_unico(&h)->ruta, "Apps/p17/default.xex"));
	h = (Hallados){ 0 }; busca_lejos(&cero, d, 3, 10, &h); SI(h.cortada);
	limpia("no está"); h = (Hallados){ 0 }; busca_cerca(&a, d, 3, &h); busca_lejos(&a, d, 3, 3000, &h); SI(!h.n && !el_unico(&h));
	printf(fallas ? "%d fallas\n" : "todo bien\n", fallas);
	return !!fallas;
}
