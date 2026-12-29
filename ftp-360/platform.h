/*
 * Lo que el servidor FTP le pide a la plataforma: red, archivos, hilos y reloj. Hay dos: xbox.c (el plugin, con las
 * llamadas de XAM y del kernel) y host.c (Linux, para las pruebas con clientes FTP de verdad).
 */
#ifndef FTP_PLATFORM_H
#define FTP_PLATFORM_H

#include <stdbool.h>
#include <stdint.h>

/* ---- red ---- */
typedef int32_t Socket;
enum { NO_SOCKET = -1 };

bool net_start(void);                                   /* false si la red todavía no está lista */
Socket net_listen(uint16_t port, int backlog);           /* en todas las direcciones; NO_SOCKET si falla */
Socket net_accept(Socket listener, uint32_t *peer_ip);   /* bloquea; IP en orden de host */
bool net_readable(Socket socket, uint32_t milliseconds); /* espera a que haya algo para leer (o una conexión) */
Socket net_connect(uint32_t ip, uint16_t port);          /* modo activo (PORT) */
int net_recv(Socket socket, void *buffer, int bytes);    /* <= 0: cerrado o error */
int net_send(Socket socket, const void *buffer, int bytes);
bool net_local_ip(Socket socket, uint32_t *ip);          /* la IP de este lado de la conexión */
void net_fast(Socket socket);                            /* búferes grandes para transferir */
void net_lane(Socket socket);                            /* uno de varios carriles: entre todos gastan lo de siempre */
void net_idle_timeout(Socket socket, uint32_t milliseconds);
void net_close(Socket socket);

/* ---- archivos ---- */
typedef struct File File;
typedef struct Directory Directory;

typedef struct {
    uint64_t size;
    uint64_t modified;   /* 100 ns desde 1601, como NT */
    bool directory;
} Info;

/* Unidades: nombre FTP («Hdd1», «Usb0»...) y si se ve ahora. El núcleo arma las rutas con platform_path. */
unsigned drive_count(void);
const char *drive_name(unsigned drive);
bool drive_present(unsigned drive);
bool drive_read_only(unsigned drive);
/* Ruta de la plataforma para [rest] (con «/», sin la unidad) dentro de [drive]; false si no cabe. */
bool platform_path(unsigned drive, const char *rest, char *out, unsigned capacity);

bool fs_info(const char *path, Info *info);
File *fs_open_read(const char *path, uint64_t *size);
File *fs_open_write(const char *path, bool keep_existing);  /* keep_existing: para REST y APPE */
/* Una lectura o escritura a la vez por archivo: se lanza y luego se espera, para mezclar disco y red. */
bool fs_start_read(File *file, void *buffer, uint32_t bytes, uint64_t offset);
bool fs_start_write(File *file, const void *buffer, uint32_t bytes, uint64_t offset);
int64_t fs_finish(File *file);                             /* bytes, o -1 si falló */
bool fs_truncate(File *file, uint64_t size);
void fs_close(File *file);

Directory *fs_open_directory(const char *path);
/* false al terminar; el nombre sin ruta. */
bool fs_next(Directory *directory, char *name, unsigned capacity, Info *info);
void fs_close_directory(Directory *directory);

bool fs_make_directory(const char *path);
bool fs_remove(const char *path, bool directory);
bool fs_rename(const char *from, const char *to);
/* Bytes libres en la unidad; false si no se pudo saber (entonces no se revisa). */
bool fs_free_space(unsigned drive, uint64_t *bytes);

/* ---- pantalla ---- */
/* Toma lo que se ve en la tele, lo guarda como BMP y deja en path la ruta de la plataforma del archivo guardado.
   tiled=false lee la imagen como si no tuviera baldosas: solo sirve para calibrar. */
bool screen_capture(bool tiled, bool jpeg, char *path, unsigned capacity);
/* Lo que pesaría el BMP ahora; 0 si no hay imagen. */
uint64_t screen_capture_bytes(void);

/* ---- memoria, hilos y reloj ---- */
void *memory_take(uint32_t bytes);
void memory_give(void *block, uint32_t bytes);
bool thread_start(void (*entry)(void *), void *context);
void thread_sleep(uint32_t milliseconds);
uint64_t clock_now(void);                                  /* 100 ns desde 1601 */

typedef struct Lock Lock;
Lock *lock_new(void);
void lock_take(Lock *lock);
void lock_give(Lock *lock);

void log_line(const char *text);

#endif
