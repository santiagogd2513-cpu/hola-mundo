// Encuentra el programa al que apunta el acceso directo. No sabe nada de la consola: así se prueba en Linux.
#pragma once
#include <stdbool.h>
#include <stdint.h>

enum { RUTA = 512, TEXTO = 128, DISCOS = 16, CANDIDATOS = 12 };

typedef struct {
	const char *nombre;     // «Hdd1», como lo llama el FTP
	const char *raiz;       // con qué se abre, terminada en «/»
	bool esta;
} Disco;

// Lo que dice acceso.txt
typedef struct {
	char nombre[TEXTO], disco[24], ruta[RUTA];  // la ruta va desde la raíz del disco, con «/»
	uint32_t titulo, media;
	int64_t peso;
} Acceso;

typedef struct { uint32_t titulo, media; int64_t peso; } Xex;

typedef enum { NADA, DUDOSO, SEGURO, IDENTICO } Certeza;
typedef struct { int disco; char ruta[RUTA]; Certeza c; } Candidato;
typedef struct { Candidato v[CANDIDATOS]; int n; bool cortada; } Hallados;

bool lee_acceso(char *texto, Acceso *a);
// Falso si no es un programa: un plugin o un parche no se pueden abrir.
bool lee_xex(const char *archivo, Xex *x);
int disco_llamado(const Disco *d, int n, const char *nombre);
// El programa donde se dijo, o en la misma ruta de otro disco (las USB cambian de número).
bool en_su_sitio(const Acceso *a, const Disco *d, int n, Candidato *o);
// Cerca: por si a la carpeta le cambiaron el nombre o la movieron ahí mismo.
void busca_cerca(const Acceso *a, const Disco *d, int n, Hallados *h);
// En todos los discos, hasta `carpetas` carpetas en cada uno.
void busca_lejos(const Acceso *a, const Disco *d, int n, int carpetas, Hallados *h);
// El que se abre sin preguntar, o NULL.
const Candidato *el_unico(const Hallados *h);
