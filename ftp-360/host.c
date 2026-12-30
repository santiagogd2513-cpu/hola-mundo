/*
 * La plataforma en Linux, solo para probar el protocolo con clientes FTP de verdad.
 * Uso: ftp-host <carpeta> [ftp.ini]. Dentro de la carpeta, cada subcarpeta Hdd1, Usb0, Usb1, Usb2 y Dvd es una unidad
 * (Dvd es de solo lectura, como en la consola).
 */
#define _GNU_SOURCE
#include "capture.h"
#include "ftp.h"

#include <arpa/inet.h>
#include <dirent.h>
#include <errno.h>
#include <fcntl.h>
#include <netinet/in.h>
#include <netinet/tcp.h>
#include <poll.h>
#include <pthread.h>
#include <signal.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>
#include <sys/socket.h>
#include <sys/stat.h>
#include <sys/statvfs.h>
#include <time.h>
#include <unistd.h>

static const char *root;
static const char *const names[] = {"Hdd1", "Usb0", "Usb1", "Usb2", "Dvd"};

bool net_start(void) { return true; }

Socket net_listen(uint16_t port, int backlog)
{
    int s = socket(AF_INET, SOCK_STREAM, 0), one = 1;
    struct sockaddr_in a = {.sin_family = AF_INET, .sin_port = htons(port)};
    setsockopt(s, SOL_SOCKET, SO_REUSEADDR, &one, sizeof one);
    if (bind(s, (void *)&a, sizeof a) || listen(s, backlog)) {
        close(s);
        return NO_SOCKET;
    }
    return s;
}

Socket net_accept(Socket listener, uint32_t *peer)
{
    struct sockaddr_in a;
    socklen_t n = sizeof a;
    int s = accept(listener, (void *)&a, &n);
    if (s >= 0) *peer = ntohl(a.sin_addr.s_addr);
    return s < 0 ? NO_SOCKET : s;
}

bool net_readable(Socket s, uint32_t ms)
{
    struct pollfd p = {.fd = s, .events = POLLIN};
    return poll(&p, 1, (int)ms) > 0;
}

Socket net_connect(uint32_t ip, uint16_t port)
{
    int s = socket(AF_INET, SOCK_STREAM, 0);
    struct sockaddr_in a = {.sin_family = AF_INET, .sin_port = htons(port), .sin_addr.s_addr = htonl(ip)};
    if (connect(s, (void *)&a, sizeof a)) {
        close(s);
        return NO_SOCKET;
    }
    return s;
}

/* Para probar los carriles: con FTP_PRUEBA_ESPERA=<ms> cada conexión de datos entrega 64 KB y hasta que no pasa esa
   espera no entrega más, como un wifi que tarda en contestar el «recibido». */
static struct { double from; uint32_t used; } slow[1024];
static double seconds(void)
{
    struct timespec t;
    clock_gettime(CLOCK_MONOTONIC, &t);
    return (double)t.tv_sec + (double)t.tv_nsec / 1e9;
}
int net_recv(Socket s, void *b, int n)
{
    const char *wait = getenv("FTP_PRUEBA_ESPERA");
    const bool limited = wait && s < 1024 && slow[s].from > 0;
    if (limited) {
        if (slow[s].used == 65536) {
            double next = slow[s].from + atoi(wait) / 1000.0, now = seconds();
            if (next > now) usleep((useconds_t)((next - now) * 1e6));
            slow[s].from = next > now ? next : seconds();
            slow[s].used = 0;
        }
        if ((uint32_t)n > 65536 - slow[s].used) n = (int)(65536 - slow[s].used);
    }
    int got = (int)recv(s, b, (size_t)n, 0);
    if (limited && got > 0) slow[s].used += (uint32_t)got;
    return got;
}
int net_send(Socket s, const void *b, int n) { return (int)send(s, b, (size_t)n, MSG_NOSIGNAL); }

bool net_local_ip(Socket s, uint32_t *ip)
{
    struct sockaddr_in a;
    socklen_t n = sizeof a;
    if (getsockname(s, (void *)&a, &n)) return false;
    *ip = ntohl(a.sin_addr.s_addr);
    return true;
}

void net_fast(Socket s)
{
    int size = 255 * 1024;
    setsockopt(s, SOL_SOCKET, SO_SNDBUF, &size, sizeof size);
    setsockopt(s, SOL_SOCKET, SO_RCVBUF, &size, sizeof size);
    if (s < 1024) slow[s].from = seconds(), slow[s].used = 0;
}

void net_lane(Socket s)
{
    int size = 64 * 1024;
    setsockopt(s, SOL_SOCKET, SO_RCVBUF, &size, sizeof size);
    if (s < 1024) slow[s].from = seconds(), slow[s].used = 0;
}

void net_idle_timeout(Socket s, uint32_t ms)
{
    struct timeval t = {ms / 1000, (ms % 1000) * 1000};
    setsockopt(s, SOL_SOCKET, SO_RCVTIMEO, &t, sizeof t);
}

void net_close(Socket s)
{
    if (s >= 0 && s < 1024) slow[s].from = 0;
    close(s);
}

unsigned drive_count(void) { return 5; }
const char *drive_name(unsigned d) { return names[d]; }
bool drive_read_only(unsigned d) { return d == 4; }

bool drive_present(unsigned d)
{
    char p[1024];
    struct stat st;
    snprintf(p, sizeof p, "%s/%s", root, names[d]);
    return !stat(p, &st) && S_ISDIR(st.st_mode);
}

bool platform_path(unsigned d, const char *rest, char *out, unsigned cap)
{
    return (unsigned)snprintf(out, cap, "%s/%s/%s", root, names[d], rest) < cap;
}

static uint64_t to_nt(time_t t) { return ((uint64_t)t + 11644473600ull) * 10000000ull; }

static void fill(const struct stat *st, Info *info)
{
    info->size = (uint64_t)st->st_size;
    info->modified = to_nt(st->st_mtime);
    info->directory = S_ISDIR(st->st_mode);
}

bool fs_info(const char *path, Info *info)
{
    struct stat st;
    if (stat(path, &st)) return false;
    fill(&st, info);
    return true;
}

/* El «asíncrono» de Linux es síncrono: basta para probar el protocolo. */
struct File {
    int fd;
    int64_t result;
};

static File *wrap(int fd)
{
    if (fd < 0) return 0;
    File *f = calloc(1, sizeof *f);
    f->fd = fd;
    return f;
}

File *fs_open_read(const char *path, uint64_t *size)
{
    struct stat st;
    if (stat(path, &st) || S_ISDIR(st.st_mode)) return 0;
    *size = (uint64_t)st.st_size;
    return wrap(open(path, O_RDONLY));
}

File *fs_open_write(const char *path, bool keep)
{
    return wrap(open(path, O_WRONLY | O_CREAT | (keep ? 0 : O_TRUNC), 0644));
}

bool fs_start_read(File *f, void *b, uint32_t n, uint64_t at)
{
    f->result = pread(f->fd, b, n, (off_t)at);
    return true;
}

/* Para probar copias dentro de la consola: FTP_PRUEBA_LENTO=<ms> por cada escritura (para alcanzar a cancelar) y
   FTP_PRUEBA_DANAR=1 cambia el primer byte de lo que se escribe en la posición 0 (la comprobación lo debe pillar). */
bool fs_start_write(File *f, const void *b, uint32_t n, uint64_t at)
{
    const char *slow = getenv("FTP_PRUEBA_LENTO");
    if (slow) usleep((useconds_t)atoi(slow) * 1000);
    if (getenv("FTP_PRUEBA_DANAR") && at == 0 && n) {
        unsigned char first = (unsigned char)(*(const unsigned char *)b ^ 0x55);
        f->result = pwrite(f->fd, &first, 1, 0) == 1 && pwrite(f->fd, (const char *)b + 1, n - 1, 1) == (ssize_t)(n - 1)
            ? (int64_t)n : -1;
        return true;
    }
    f->result = pwrite(f->fd, b, n, (off_t)at) == (ssize_t)n ? (int64_t)n : -1;
    return true;
}

int64_t fs_finish(File *f) { return f->result; }
bool fs_truncate(File *f, uint64_t size) { return !ftruncate(f->fd, (off_t)size); }

void fs_close(File *f)
{
    close(f->fd);
    free(f);
}

struct Directory {
    DIR *dir;
    char path[1024];
};

Directory *fs_open_directory(const char *path)
{
    DIR *dir = opendir(path);
    if (!dir) return 0;
    Directory *d = calloc(1, sizeof *d);
    d->dir = dir;
    snprintf(d->path, sizeof d->path, "%s", path);
    return d;
}

bool fs_next(Directory *d, char *name, unsigned cap, Info *info)
{
    struct dirent *e;
    while ((e = readdir(d->dir))) {
        if (!strcmp(e->d_name, ".") || !strcmp(e->d_name, "..")) continue;
        char p[2048];
        struct stat st;
        snprintf(p, sizeof p, "%s/%s", d->path, e->d_name);
        if (stat(p, &st)) continue;
        fill(&st, info);
        snprintf(name, cap, "%s", e->d_name);
        return true;
    }
    return false;
}

void fs_close_directory(Directory *d)
{
    closedir(d->dir);
    free(d);
}

bool fs_make_directory(const char *path) { return !mkdir(path, 0755); }
bool fs_remove(const char *path, bool dir) { return dir ? !rmdir(path) : !unlink(path); }
bool fs_rename(const char *from, const char *to) { return !rename(from, to); }

/* FTP_PRUEBA_LIBRE=<bytes> hace creer que el disco tiene solo eso libre (para probar «no cabe»). */
bool fs_free_space(unsigned d, uint64_t *bytes)
{
    const char *fake = getenv("FTP_PRUEBA_LIBRE");
    if (fake) {
        *bytes = strtoull(fake, 0, 10);
        return true;
    }
    char p[1024];
    struct statvfs st;
    snprintf(p, sizeof p, "%s/%s", root, names[d]);
    if (statvfs(p, &st)) return false;
    *bytes = (uint64_t)st.f_bavail * st.f_frsize;
    return true;
}

/* FTP_MEMORIA_MAX=bytes: niega los bloques más grandes, como una consola con un juego pesado (pruebas de V1.6). */
/* Pruebas: FTP_MEMORIA_MAX es el bloque más grande que se presta; FTP_MEMORIA_TOTAL, cuánto puede haber prestado
   a la vez (como una consola con un juego pesado). */
/* FTP_PRUEBA_TOPE=1: como la consola desde la V2.4, lo de 32 KB o menos no cuenta para FTP_MEMORIA_TOTAL. */
static uint32_t spared(void) { return getenv("FTP_PRUEBA_TOPE") ? 32 * 1024 : 0; }
static uint64_t lent;
static pthread_mutex_t lent_lock = PTHREAD_MUTEX_INITIALIZER;

void *memory_take(uint32_t n)
{
    const char *limit = getenv("FTP_MEMORIA_MAX"), *total = getenv("FTP_MEMORIA_TOTAL");
    if (limit && n > strtoul(limit, 0, 10)) return 0;
    if (n <= spared()) total = 0;
    pthread_mutex_lock(&lent_lock);
    bool room = !total || lent + n <= strtoull(total, 0, 10);
    if (room && n > spared()) lent += n;
    pthread_mutex_unlock(&lent_lock);
    return room ? malloc(n) : 0;
}

void memory_give(void *b, uint32_t n)
{
    pthread_mutex_lock(&lent_lock);
    if (n > spared()) lent -= n;
    pthread_mutex_unlock(&lent_lock);
    free(b);
}

typedef struct {
    void (*entry)(void *);
    void *context;
} Start;

static void *trampoline(void *p)
{
    Start s = *(Start *)p;
    free(p);
    s.entry(s.context);
    return 0;
}

bool thread_start(void (*entry)(void *), void *context)
{
    Start *s = malloc(sizeof *s);
    s->entry = entry;
    s->context = context;
    pthread_t t;
    if (pthread_create(&t, 0, trampoline, s)) {
        free(s);
        return false;
    }
    pthread_detach(t);
    return true;
}

void thread_sleep(uint32_t ms) { usleep(ms * 1000); }
uint64_t clock_now(void) { return to_nt(time(0)); }

struct Lock {
    pthread_mutex_t m;
};

Lock *lock_new(void)
{
    Lock *l = calloc(1, sizeof *l);
    pthread_mutex_init(&l->m, 0);
    return l;
}

void lock_take(Lock *l) { pthread_mutex_lock(&l->m); }
void lock_give(Lock *l) { pthread_mutex_unlock(&l->m); }
void log_line(const char *text) { fprintf(stderr, "%s\n", text); }

/* Una pantalla de mentiras de 1280x720 en baldosas, con un dibujo que las pruebas reconocen. */
enum { FAKE_W = 1280, FAKE_H = 720 };
static uint8_t fake_screen[FAKE_W * ((FAKE_H + 31) & ~31) * 4];  /* las baldosas llenan filas de 32 */

/* FTP_PRUEBA_MOVIMIENTO: como manejando, cada cuadro nuevo corre el azul 40 (la prueba ve de qué cuadro es cada fila). */
static uint8_t frame_shift;

static void paint_fake_screen(bool picture)
{
    for (uint32_t y = 0; y < FAKE_H; ++y)
        for (uint32_t x = 0; x < FAKE_W; ++x) {
            uint8_t *p = fake_screen + (uint64_t)tiled_index(x, y, FAKE_W) * 4;
            p[0] = picture ? (uint8_t)(x + y + frame_shift) : 0x55;   /* B */
            p[1] = picture ? (uint8_t)y : 0xAA;         /* G */
            p[2] = picture ? (uint8_t)x : 0x33;         /* R */
            p[3] = 255;
        }
}

/* Como un juego con dos imágenes: otro hilo cambia la tele de una a otra cada pocos milisegundos y, mientras la
   nuestra no está en la tele, la llena de basura (primero cambia la tele, después dibuja, como un juego de verdad).
   La captura nunca debe sacar esa basura. */
static volatile uint32_t shown_now = 1;
static volatile bool game_running;
static unsigned flip_us = 3000, captures;  /* cada cuánto cambia la tele */

/* FTP_PRUEBA_CONGELAR: como el gancho de la consola, el juego espera antes de mostrar el siguiente cuadro mientras
   la captura lo tiene congelado. */
static volatile bool freeze_wanted, game_waiting;

static void fake_release(void)
{
    freeze_wanted = false;
    __sync_synchronize();
}

static void *fake_game(void *unused)
{
    (void)unused;
    while (game_running) {
        while (freeze_wanted && game_running) {
            game_waiting = true;
            usleep(200);
        }
        game_waiting = false;
        usleep(flip_us);
        shown_now = 2;
        __sync_synchronize();
        paint_fake_screen(false);
        usleep(flip_us);
        if (getenv("FTP_PRUEBA_MOVIMIENTO")) frame_shift = (uint8_t)(frame_shift + 40);
        paint_fake_screen(true);
        __sync_synchronize();
        shown_now = 1;
    }
    return 0;
}

static uint32_t fake_shown(void)
{
    __sync_synchronize();
    return shown_now;
}

uint64_t screen_capture_bytes(void) { return capture_bytes(FAKE_W, FAKE_H); }

bool screen_capture(bool tiled, bool jpeg, char *path, unsigned capacity)
{
    /* La tercera captura, siempre por franjas, para probar también ese camino. */
    if (!capture_name(path, capacity, jpeg)) return false;
    capture_whole = ++captures % 3 != 0;
    frame_shift = 0;
    paint_fake_screen(true);
    shown_now = 1;
    game_running = true;
    pthread_t game;
    pthread_create(&game, 0, fake_game, 0);
    Screen screen = {fake_screen, FAKE_W, FAKE_H, FAKE_W, tiled, 0, 1, 2, 1, fake_shown, fake_release};
    if (getenv("FTP_PRUEBA_CONGELAR")) {
        freeze_wanted = true;
        __sync_synchronize();
        while (!game_waiting) usleep(100);   /* se detiene con la nuestra en la tele, como al llamar a VdSwap */
    }
    uint32_t unsure;
    bool ok = capture_save(&screen, jpeg, path, &unsure);
    fake_release();
    game_running = false;
    pthread_join(game, 0);
    frame_shift = 0;
    paint_fake_screen(true);
    fprintf(stderr, "captura: copia %u ms, %u intentos, %u franjas sin garantia\n", capture_copy_ms, capture_copy_tries, unsure);
    return ok && unsure == 0;
}

int main(int argc, char **argv)
{
    if (argc < 2) {
        fprintf(stderr, "uso: %s <carpeta> [ftp.ini]\n", argv[0]);
        return 2;
    }
    signal(SIGPIPE, SIG_IGN);
    root = argv[1];
    paint_fake_screen(true);
    if (argc > 2) {
        FILE *f = fopen(argv[2], "rb");
        if (f) {
            static char text[4096];
            text[fread(text, 1, sizeof text - 1, f)] = 0;
            fclose(f);
            ftp_config_text(text);
        }
    }
    ftp_serve();
}
