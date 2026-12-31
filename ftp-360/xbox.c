/*
 * FTP 360 en la consola: un plugin de Dash Launch que abre un FTP y lo deja vivo aunque cambies de juego.
 *
 * Red: los sockets de XAM como aplicación del sistema (XNCALLER_SYSAPP), no como juego, para que no se cierren al
 * salir de un título; si XAM no los da así, como título. Cada socket va marcado inseguro (opción 0x5801), que es lo
 * que deja hablar con la red de la casa, y los de datos con los búferes más grandes que XAM acepta (255 KB al recibir,
 * 63 KB al mandar; los de serie son 16 KB, por eso el FTP de Aurora va lento).
 *
 * Disco: las llamadas del kernel con E/S asíncrona (un evento por archivo), para que el disco y la red trabajen a la
 * vez. Sin libc y sin coma flotante, como todo plugin.
 */
#include "xsdk/plugin.h"

#include "capture.h"
#include "ftp.h"

enum {
    XNCALLER_SYSAPP = 2,
    AF_INET = 2,
    SOCK_STREAM = 1,
    IPPROTO_TCP = 6,
    SOL_SOCKET = 0xFFFF,
    SO_REUSEADDR = 0x0004,
    SO_SNDBUF = 0x1001,
    SO_RCVBUF = 0x1002,
    SO_SNDTIMEO = 0x1005,
    SO_RCVTIMEO = 0x1006,
    SO_INSECURE = 0x5801,
    TCP_NODELAY = 0x0001,
    XNET_STARTUP_BYPASS_SECURITY = 0x01,
    // Hilos del sistema: siguen vivos aunque el juego cambie, pero solo corren con un hilo de hardware asignado.
    CREATE_SYSTEM_THREAD = 0x2,
    HARDWARE_THREAD = 2,
    THREAD_STACK = 64 * 1024,
    PAGE = 4096,
    PATH_MAX_BYTES = 512,
    PRESENCE_CACHE_MS = 3000,
};

typedef struct {
    uint16_t family;
    uint16_t port;      /* PowerPC es big-endian: el orden de red es el de la consola */
    uint32_t address;
    uint8_t zero[8];
} SocketAddress;

static uint32_t caller = XNCALLER_SYSAPP;
static bool net_ready;

/* ------------------------------------------------------------------ texto */

static unsigned length_of(const char *text)
{
    unsigned n = 0;
    while (text[n]) ++n;
    return n;
}

static bool append(char *out, unsigned *used, unsigned capacity, const char *text)
{
    while (*text) {
        if (*used + 1 >= capacity) return false;
        out[(*used)++] = *text++;
    }
    out[*used] = 0;
    return true;
}

static void name_of(ANSI_STRING *name, const char *path)
{
    unsigned n = length_of(path);
    name->length = (uint16_t)n;
    name->maximum_length = (uint16_t)(n + 1);
    name->pointer = path;
}

/* ------------------------------------------------------------------ red */

static void option(Socket s, int32_t level, int32_t name, int32_t value)
{
    NetDll_setsockopt(caller, s, level, name, &value, sizeof value);
}

static bool start_as(uint32_t who)
{
    /* 64 sockets TCP, 63 KB de búfer por defecto, sin la seguridad de Xbox Live. Si el sistema ya tenía la red
       arrancada, se queda con la suya y cada socket se ajusta con setsockopt. */
    uint8_t params[13] = {13, XNET_STARTUP_BYPASS_SECURITY, 8, 64, 63, 63, 0, 0, 0, 0, 0, 0, 0};
    uint8_t data[400];
    NetDll_XNetStartup(who, params);
    if (NetDll_WSAStartup(who, 0x0202, data) != 0) return false;
    int32_t probe = NetDll_socket(who, AF_INET, SOCK_STREAM, IPPROTO_TCP);
    if (probe < 0) return false;
    NetDll_closesocket(who, probe);
    caller = who;
    return true;
}

bool net_start(void)
{
    if (net_ready) return true;
    if (!start_as(XNCALLER_SYSAPP) && !start_as(XNCALLER_TITLE)) return false;
    net_ready = true;
    xsdk_plugin_log(caller == XNCALLER_SYSAPP ? "Red lista (sistema)" : "Red lista (como juego)");
    return true;
}

static Socket new_socket(void)
{
    if (!net_start()) return NO_SOCKET;
    Socket s = NetDll_socket(caller, AF_INET, SOCK_STREAM, IPPROTO_TCP);
    if (s < 0) {
        net_ready = false;  /* la próxima vez se arranca de nuevo */
        return NO_SOCKET;
    }
    option(s, SOL_SOCKET, SO_INSECURE, 1);
    return s;
}

Socket net_listen(uint16_t port, int backlog)
{
    Socket s = new_socket();
    if (s == NO_SOCKET) return NO_SOCKET;
    option(s, SOL_SOCKET, SO_REUSEADDR, 1);
    SocketAddress a = {AF_INET, port, 0, {0}};
    if (NetDll_bind(caller, s, &a, sizeof a) != 0 || NetDll_listen(caller, s, backlog) != 0) {
        NetDll_closesocket(caller, s);
        return NO_SOCKET;
    }
    return s;
}

Socket net_accept(Socket listener, uint32_t *peer)
{
    SocketAddress a;
    int32_t length = sizeof a;
    Socket s = NetDll_accept(caller, listener, &a, &length);
    if (s < 0) return NO_SOCKET;
    *peer = a.address;
    option(s, SOL_SOCKET, SO_INSECURE, 1);
    option(s, IPPROTO_TCP, TCP_NODELAY, 1);
    return s;
}

bool net_readable(Socket s, uint32_t milliseconds)
{
    WSA_FD_SET set;
    set.count = 1;
    set.sockets[0] = s;
    WSA_TIMEVAL wait = {(int32_t)(milliseconds / 1000), (int32_t)(milliseconds % 1000 * 1000)};
    return NetDll_select(caller, 0, &set, 0, 0, &wait) > 0;
}

Socket net_connect(uint32_t ip, uint16_t port)
{
    Socket s = new_socket();
    if (s == NO_SOCKET) return NO_SOCKET;
    SocketAddress a = {AF_INET, port, ip, {0}};
    if (NetDll_connect(caller, s, &a, sizeof a) != 0) {
        NetDll_closesocket(caller, s);
        return NO_SOCKET;
    }
    return s;
}

int net_recv(Socket s, void *buffer, int bytes) { return NetDll_recv(caller, s, buffer, bytes, 0); }
int net_send(Socket s, const void *buffer, int bytes) { return NetDll_send(caller, s, buffer, bytes, 0); }

bool net_local_ip(Socket s, uint32_t *ip)
{
    SocketAddress a;
    int32_t length = sizeof a;
    if (NetDll_getsockname(caller, s, &a, &length) != 0) return false;
    *ip = a.address;
    return true;
}

void net_fast(Socket s)
{
    option(s, SOL_SOCKET, SO_RCVBUF, 255 * 1024);
    option(s, SOL_SOCKET, SO_SNDBUF, 255 * 1024);  /* XAM lo deja en 63 KB, lo más que da */
}

void net_lane(Socket s) { option(s, SOL_SOCKET, SO_RCVBUF, 64 * 1024); }

void net_idle_timeout(Socket s, uint32_t milliseconds)
{
    option(s, SOL_SOCKET, SO_RCVTIMEO, (int32_t)milliseconds);  /* Winsock: milisegundos */
    option(s, SOL_SOCKET, SO_SNDTIMEO, (int32_t)milliseconds);
}

void net_close(Socket s)
{
    NetDll_shutdown(caller, s, 2);
    NetDll_closesocket(caller, s);
}

static NTSTATUS open_file(HANDLE *handle, const char *path, uint32_t access, uint32_t share, uint32_t disposition,
    uint32_t options, uint32_t attributes)
{
    ANSI_STRING name;
    name_of(&name, path);
    OBJECT_ATTRIBUTES object = {0, &name, 0};
    IO_STATUS_BLOCK io;
    return NtCreateFile(handle, access, &object, &io, 0, attributes, share, disposition, options);
}

/* ------------------------------------------------------------------ unidades */

static const char *const drive_names[] = {"Hdd1", "Usb0", "Usb1", "Usb2", "UsbMu0", "UsbMu1", "UsbMu2", "Dvd"};
static const char *const drive_devices[] = {
    "\\Device\\Harddisk0\\Partition1",
    "\\Device\\Mass0",
    "\\Device\\Mass1",
    "\\Device\\Mass2",
    "\\Device\\Mass0PartitionFile\\Storage",
    "\\Device\\Mass1PartitionFile\\Storage",
    "\\Device\\Mass2PartitionFile\\Storage",
    "\\Device\\Cdrom0",
};
enum { DRIVES = sizeof drive_names / sizeof *drive_names };
static bool presence[DRIVES];
static uint64_t presence_checked[DRIVES];

unsigned drive_count(void) { return DRIVES; }
const char *drive_name(unsigned d) { return drive_names[d]; }
bool drive_read_only(unsigned d) { return d == DRIVES - 1; }

bool platform_path(unsigned d, const char *rest, char *out, unsigned capacity)
{
    unsigned used = 0;
    out[0] = 0;
    if (!append(out, &used, capacity, drive_devices[d]) || !append(out, &used, capacity, "\\")) return false;
    for (; *rest; ++rest) {
        if (used + 1 >= capacity) return false;
        out[used++] = *rest == '/' ? '\\' : *rest;
    }
    out[used] = 0;
    return true;
}

bool drive_present(unsigned d)
{
    uint64_t now = clock_now();
    if (presence_checked[d] && now - presence_checked[d] < (uint64_t)PRESENCE_CACHE_MS * 10000) return presence[d];
    /* Se abre la raíz como carpeta: FATX no guarda atributos de la raíz, así que no se le pregunta por ellos. */
    char root[64];
    HANDLE handle;
    presence[d] = platform_path(d, "", root, sizeof root) &&
        NT_SUCCESS(open_file(&handle, root, GENERIC_READ | SYNCHRONIZE, FILE_SHARE_READ | FILE_SHARE_WRITE, FILE_OPEN,
            FILE_DIRECTORY_FILE | FILE_SYNCHRONOUS_IO_NONALERT, 0));
    if (presence[d]) NtClose(handle);
    presence_checked[d] = now;
    return presence[d];
}

/* ------------------------------------------------------------------ archivos */

struct File {
    HANDLE handle, event;
    IO_STATUS_BLOCK io;
    uint64_t offset;
    NTSTATUS started;
};

bool fs_info(const char *path, Info *info)
{
    ANSI_STRING name;
    name_of(&name, path);
    OBJECT_ATTRIBUTES object = {0, &name, 0};
    FILE_NETWORK_OPEN_INFORMATION data;
    if (!NT_SUCCESS(NtQueryFullAttributesFile(&object, &data))) return false;
    info->directory = (data.attributes & FILE_ATTRIBUTE_DIRECTORY) != 0;
    info->size = info->directory ? 0 : data.end_of_file;
    info->modified = data.last_write_time;
    return true;
}

static File *wrap(HANDLE handle)
{
    File *f = memory_take(sizeof *f);
    if (f) {
        uint8_t *bytes = (uint8_t *)f;
        for (unsigned i = 0; i < sizeof *f; ++i) bytes[i] = 0;
        if (NT_SUCCESS(NtCreateEvent(&f->event, 0, NOTIFICATION_EVENT, 0))) {
            f->handle = handle;
            return f;
        }
        memory_give(f, sizeof *f);
    }
    NtClose(handle);
    return 0;
}

File *fs_open_read(const char *path, uint64_t *size)
{
    HANDLE handle;
    if (!NT_SUCCESS(open_file(&handle, path, GENERIC_READ | SYNCHRONIZE, FILE_SHARE_READ, FILE_OPEN,
            FILE_NON_DIRECTORY_FILE, 0)))
        return 0;
    FILE_NETWORK_OPEN_INFORMATION data;
    IO_STATUS_BLOCK io;
    if (!NT_SUCCESS(NtQueryInformationFile(handle, &io, &data, sizeof data, FILE_NETWORK_OPEN_INFORMATION_CLASS))) {
        NtClose(handle);
        return 0;
    }
    *size = data.end_of_file;
    return wrap(handle);
}

File *fs_open_write(const char *path, bool keep_existing)
{
    HANDLE handle;
    if (!NT_SUCCESS(open_file(&handle, path, GENERIC_READ | GENERIC_WRITE | SYNCHRONIZE, 0,
            keep_existing ? FILE_OPEN_IF : FILE_OVERWRITE_IF, FILE_NON_DIRECTORY_FILE, FILE_ATTRIBUTE_NORMAL)))
        return 0;
    return wrap(handle);
}

bool fs_start_read(File *f, void *buffer, uint32_t bytes, uint64_t offset)
{
    f->offset = offset;
    f->io.status = STATUS_PENDING;
    f->io.information = 0;
    f->started = NtReadFile(f->handle, f->event, 0, 0, &f->io, buffer, bytes, &f->offset);
    return true;  /* el resultado, bueno o malo, lo da fs_finish */
}

bool fs_start_write(File *f, const void *buffer, uint32_t bytes, uint64_t offset)
{
    f->offset = offset;
    f->io.status = STATUS_PENDING;
    f->io.information = 0;
    f->started = NtWriteFile(f->handle, f->event, 0, 0, &f->io, buffer, bytes, &f->offset);
    return true;
}

int64_t fs_finish(File *f)
{
    NTSTATUS status = f->started;
    if (status == STATUS_PENDING) {
        NtWaitForSingleObjectEx(f->event, USER_MODE, 0, 0);
        status = f->io.status;
    } else if (NT_SUCCESS(status)) {
        status = f->io.status;
    }
    if (status == STATUS_END_OF_FILE) return 0;
    return NT_SUCCESS(status) ? (int64_t)f->io.information : -1;
}

bool fs_truncate(File *f, uint64_t size)
{
    FILE_END_OF_FILE_INFORMATION end = {size};
    IO_STATUS_BLOCK io;
    return NT_SUCCESS(NtSetInformationFile(f->handle, &io, &end, sizeof end, FILE_END_OF_FILE_INFORMATION_CLASS));
}

void fs_close(File *f)
{
    NtClose(f->handle);
    NtClose(f->event);
    memory_give(f, sizeof *f);
}

enum { LISTING_BYTES = 8192 - 64 };

struct Directory {
    HANDLE handle;
    uint32_t at, end;
    bool started, finished;
    uint8_t buffer[LISTING_BYTES] __attribute__((aligned(8)));
};

Directory *fs_open_directory(const char *path)
{
    HANDLE handle;
    if (!NT_SUCCESS(open_file(&handle, path, GENERIC_READ | SYNCHRONIZE, FILE_SHARE_READ | FILE_SHARE_WRITE,
            FILE_OPEN, FILE_DIRECTORY_FILE | FILE_SYNCHRONOUS_IO_NONALERT, 0)))
        return 0;
    Directory *d = memory_take(sizeof *d);
    if (!d) {
        NtClose(handle);
        return 0;
    }
    d->handle = handle;
    d->at = d->end = 0;
    d->started = d->finished = false;
    return d;
}

bool fs_next(Directory *d, char *name, unsigned capacity, Info *info)
{
    for (;;) {
        if (d->at >= d->end) {
            if (d->finished) return false;
            IO_STATUS_BLOCK io;
            NTSTATUS status = NtQueryDirectoryFile(d->handle, 0, 0, 0, &io,
                (FILE_DIRECTORY_INFORMATION *)d->buffer, LISTING_BYTES, 0, !d->started);
            d->started = true;
            if (!NT_SUCCESS(status) || io.information == 0) {
                d->finished = true;
                return false;
            }
            d->at = 0;
            d->end = io.information;
        }
        const FILE_DIRECTORY_INFORMATION *e = (const FILE_DIRECTORY_INFORMATION *)(d->buffer + d->at);
        d->at = e->next_entry_offset ? d->at + e->next_entry_offset : d->end;
        unsigned n = e->file_name_length;
        if (!n || (n == 1 && e->file_name[0] == '.') || (n == 2 && e->file_name[0] == '.' && e->file_name[1] == '.'))
            continue;
        if (n + 1 > capacity) n = capacity - 1;
        for (unsigned i = 0; i < n; ++i) name[i] = e->file_name[i];
        name[n] = 0;
        info->directory = (e->attributes & FILE_ATTRIBUTE_DIRECTORY) != 0;
        info->size = info->directory ? 0 : e->end_of_file;
        info->modified = e->last_write_time;
        return true;
    }
}

void fs_close_directory(Directory *d)
{
    NtClose(d->handle);
    memory_give(d, sizeof *d);
}

bool fs_make_directory(const char *path)
{
    HANDLE handle;
    if (!NT_SUCCESS(open_file(&handle, path, GENERIC_READ | SYNCHRONIZE, FILE_SHARE_READ, FILE_CREATE,
            FILE_DIRECTORY_FILE | FILE_SYNCHRONOUS_IO_NONALERT, FILE_ATTRIBUTE_DIRECTORY)))
        return false;
    NtClose(handle);
    return true;
}

bool fs_remove(const char *path, bool directory)
{
    HANDLE handle;
    if (!NT_SUCCESS(open_file(&handle, path, DELETE | SYNCHRONIZE, 0, FILE_OPEN,
            (directory ? FILE_DIRECTORY_FILE : FILE_NON_DIRECTORY_FILE) | FILE_SYNCHRONOUS_IO_NONALERT, 0)))
        return false;
    FILE_DISPOSITION_INFORMATION gone = {1};
    IO_STATUS_BLOCK io;
    NTSTATUS status = NtSetInformationFile(handle, &io, &gone, sizeof gone, FILE_DISPOSITION_INFORMATION_CLASS);
    NtClose(handle);
    return NT_SUCCESS(status);
}

bool fs_rename(const char *from, const char *to)
{
    HANDLE handle;
    if (!NT_SUCCESS(open_file(&handle, from, DELETE | SYNCHRONIZE, 0, FILE_OPEN, FILE_SYNCHRONOUS_IO_NONALERT, 0)))
        return false;
    FILE_RENAME_INFORMATION rename;
    rename.replace_if_exists = 1;
    rename.root_directory = 0;
    name_of(&rename.name, to);
    IO_STATUS_BLOCK io;
    NTSTATUS status = NtSetInformationFile(handle, &io, &rename, sizeof rename, FILE_RENAME_INFORMATION_CLASS);
    NtClose(handle);
    return NT_SUCCESS(status);
}

bool fs_free_space(unsigned d, uint64_t *bytes)
{
    char root[64];
    HANDLE handle;
    if (!platform_path(d, "", root, sizeof root) ||
        !NT_SUCCESS(open_file(&handle, root, GENERIC_READ | SYNCHRONIZE, FILE_SHARE_READ | FILE_SHARE_WRITE, FILE_OPEN,
            FILE_DIRECTORY_FILE | FILE_SYNCHRONOUS_IO_NONALERT, 0)))
        return false;
    FILE_FS_SIZE_INFORMATION size;
    IO_STATUS_BLOCK io;
    NTSTATUS status = NtQueryVolumeInformationFile(handle, &io, &size, sizeof size, FILE_FS_SIZE_INFORMATION_CLASS);
    NtClose(handle);
    if (!NT_SUCCESS(status)) return false;
    *bytes = size.available_allocation_units * size.sectors_per_allocation_unit * size.bytes_per_sector;
    return true;
}

/* ------------------------------------------------------------------ pantalla */

/* Los registros de la pantalla, por índice (libxenon:drivers/xenos/xenos.h; xsdk los probó en la consola). */
static volatile uint32_t *const gpu_registers = (volatile uint32_t *)0x7FC80000;
enum {
    D1GRPH_CONTROL = 0x1841,
    D1GRPH_PRIMARY_SURFACE_ADDRESS = 0x1844,
    D1GRPH_PITCH = 0x1848,
    D1GRPH_X_END = 0x184D,
    D1GRPH_Y_END = 0x184E,
    MAX_SIDE = 4096,
};

typedef struct {
    uint32_t address, pitch, width, height, control;
} Surface;

static bool read_surface(Surface *s)
{
    s->control = gpu_registers[D1GRPH_CONTROL];
    s->address = gpu_registers[D1GRPH_PRIMARY_SURFACE_ADDRESS];
    s->pitch = gpu_registers[D1GRPH_PITCH];
    s->width = gpu_registers[D1GRPH_X_END];
    s->height = gpu_registers[D1GRPH_Y_END];
    return s->address && s->width && s->height && s->width <= s->pitch && s->pitch <= MAX_SIDE &&
        s->height <= MAX_SIDE;
}

uint64_t screen_capture_bytes(void)
{
    Surface s;
    return read_surface(&s) ? capture_bytes(s.width, s.height) : 0;
}

/* La memoria física se ve en varias ventanas según el tamaño de página con que se reservó; se busca una en la que
   toda la imagen esté presente y apunte a esa dirección. Leer una dirección que no existe congelaría la consola. */
static const uint8_t *map_surface(uint32_t address, uint32_t bytes)
{
    const uint32_t candidates[] = {
        0xA0000000u | address,
        0xC0000000u | address,
        0xE0000000u + address - 0x1000,
        0xE0000000u | address,
    };
    for (unsigned c = 0; c < sizeof candidates / sizeof *candidates; ++c) {
        const uint8_t *view = (const uint8_t *)(uintptr_t)candidates[c];
        if (!MmIsAddressValid(view) || MmGetPhysicalAddress(view) != (address & 0x1FFFFFFF)) continue;
        bool whole = true;
        for (uint32_t at = 0; at < bytes && whole; at += PAGE)
            whole = MmIsAddressValid(view + at) && MmGetPhysicalAddress(view + at) == ((address + at) & 0x1FFFFFFF);
        if (whole && MmIsAddressValid(view + bytes - 1)) return view;
    }
    return 0;
}

/* ------------------------------------------------------------------ V1.8: congelar el juego para la captura */

/*
 * Como Aurora: mientras se copia la pantalla, el juego espera antes de mostrar el siguiente cuadro, así la imagen no
 * cambia y la foto sale de un solo cuadro aunque todo se esté moviendo. El juego llama a VdSwap del kernel por un
 * atajo de 4 instrucciones que el cargador le escribió: «lis rX, alto; ori rX, rX, bajo; mtctr rX; bctr». Se cambia
 * solo el «lis» (una palabra, de un golpe: el juego nunca ve el atajo a medio cambiar) para que vaya, con la misma
 * parte baja, a la palabra de ftp_swap_sled (sled.S: 64 KB seguidos de saltos a ftp_swap_hook) que la tenga.
 * Se instala una vez por juego y se queda: sin captura no hace nada más que llamar a VdSwap.
 */
enum {
    VDSWAP_ORDINAL = 0x25B,
    FREEZE_WAIT_MS = 300,      /* si el juego no pasa por VdSwap en ese tiempo, se captura sin congelar */
    FREEZE_SETTLE_MS = 50,     /* lo que la GPU ya tenía en cola se termina y la tele se queda en el último cuadro */
    FREEZE_LIMIT_MS = 8000,    /* el juego nunca espera más que esto, pase lo que pase con la captura */
    PAGE_READWRITE_FLAG = 0x04,
    PAGE_EXECUTE_READWRITE_FLAG = 0x40,
};

typedef void (*SwapFunction)(volatile uint32_t *, const uint32_t *, volatile uint32_t *, void *, uint32_t, uint32_t *,
    uint32_t *, uint32_t *, uint32_t *, uint32_t *);
extern const uint32_t ftp_swap_sled[];
static SwapFunction real_swap;
static volatile uint32_t freeze_wanted, game_waiting;
static HANDLE hooked_title;
static bool hook_ready;

void ftp_swap_hook(volatile uint32_t *ring, const uint32_t *fetch, volatile uint32_t *writeback, void *system,
    uint32_t value, uint32_t *front, uint32_t *format, uint32_t *color_space, uint32_t *width, uint32_t *height)
{
    if (freeze_wanted) {
        uint64_t since = clock_now();
        game_waiting = 1;
        __sync_synchronize();
        while (freeze_wanted && clock_now() - since < (uint64_t)FREEZE_LIMIT_MS * 10000) thread_sleep(1);
        game_waiting = 0;
        __sync_synchronize();
    }
    real_swap(ring, fetch, writeback, system, value, front, format, color_space, width, height);
}

static void code_flush(const void *at)
{
    __asm__ volatile("dcbst 0,%0\n\tsync\n\ticbi 0,%0\n\tsync\n\tisync" : : "r"(at) : "memory");
}

static bool writable(uint32_t protect)
{
    return protect & (PAGE_READWRITE_FLAG | PAGE_EXECUTE_READWRITE_FLAG);
}

/*
 * El atajo del juego a [target] termina en «mtctr rX; bctr» y empieza con «lis rX, alto». En medio, una de tres:
 *   ori  rX, rX, bajo   -> la dirección va en el atajo (alto = parte alta tal cual)
 *   addi rX, rX, bajo   -> igual, pero «bajo» cuenta con signo (con 0x8B90, alto queda una más arriba)
 *   lwz  rX, bajo(rX)   -> la dirección está en una tabla del juego (la de importaciones): se cambia esa palabra
 * V1.8 solo buscaba la primera; en el GTA V no estaba.
 */
typedef enum { STUB_NONE, STUB_ORI, STUB_ADDI, STUB_TABLE } StubKind;

typedef struct {
    StubKind kind;
    volatile uint32_t *word;  /* la palabra que se cambia: el «lis», o la de la tabla */
} Stub;

static int32_t low_signed(uint32_t instruction) { return (int32_t)(int16_t)(instruction & 0xFFFF); }

static bool readable(uint32_t at) { return at && MmIsAddressValid((const void *)(uintptr_t)at); }

static Stub find_stub(uint32_t base, uint32_t size, uint32_t target)
{
    Stub none = {STUB_NONE, 0};
    for (uint32_t page = base & ~(uint32_t)(PAGE - 1); page < base + size; page += PAGE) {
        if (!readable(page) || !readable(page + PAGE)) continue;  /* el atajo puede quedar entre las dos */
        for (uint32_t at = page; at < page + PAGE; at += 4) {
            const volatile uint32_t *w = (const volatile uint32_t *)(uintptr_t)at;
            if (w[3] != 0x4E800420u || (w[2] & 0xFC1FFFFFu) != 0x7C0903A6u) continue;           /* mtctr rX; bctr */
            uint32_t r = (w[2] >> 21) & 31;
            if ((w[0] & 0xFFFF0000u) != (0x3C000000u | r << 21)) continue;                      /* lis rX, alto */
            uint32_t high = (w[0] & 0xFFFF) << 16, same = r << 21 | r << 16;
            if ((w[1] & 0xFFFF0000u) == (0x60000000u | same) && (high | (w[1] & 0xFFFF)) == target)
                return (Stub){STUB_ORI, (volatile uint32_t *)(uintptr_t)at};
            if ((w[1] & 0xFFFF0000u) == (0x38000000u | same) && high + (uint32_t)low_signed(w[1]) == target)
                return (Stub){STUB_ADDI, (volatile uint32_t *)(uintptr_t)at};
            if ((w[1] & 0xFFFF0000u) == (0x80000000u | same)) {
                uint32_t slot = high + (uint32_t)low_signed(w[1]);
                if (!(slot & 3) && readable(slot) && *(const volatile uint32_t *)(uintptr_t)slot == target)
                    return (Stub){STUB_TABLE, (volatile uint32_t *)(uintptr_t)slot};
            }
        }
    }
    return none;
}

/* Si no se encontró ningún atajo: dónde aparece la dirección de VdSwap en el juego, para mirar el log y saber cómo
   lo llama. */
static void log_clues(uint32_t base, uint32_t size, uint32_t target)
{
    unsigned shown = 0, found = 0;
    for (uint32_t page = base & ~(uint32_t)(PAGE - 1); page < base + size; page += PAGE) {
        if (!readable(page)) continue;
        for (uint32_t at = page; at < page + PAGE; at += 4) {
            const volatile uint32_t *w = (const volatile uint32_t *)(uintptr_t)at;
            bool hit = *w == target || ((*w & 0xFC000000u) == 0x3C000000u &&
                ((*w & 0xFFFF) == target >> 16 || (*w & 0xFFFF) == (target + 0x8000) >> 16) &&
                at + 4 < page + PAGE && (w[1] & 0xFFFF) == (target & 0xFFFF));
            if (!hit) continue;
            ++found;
            if (shown++ < 4 && at >= page + 8 && at + 12 < page + PAGE)
                xsdk_plugin_log("Congelar: pista en %08X: %08X %08X [%08X] %08X %08X", (unsigned)at, (unsigned)w[-2],
                    (unsigned)w[-1], (unsigned)w[0], (unsigned)w[1], (unsigned)w[2]);
        }
    }
    xsdk_plugin_log("Congelar: %u pistas de VdSwap en el juego", found);
}

/* Cambia una palabra que el juego puede estar usando: de un golpe, con la página escribible solo mientras tanto. */
static bool write_word(volatile uint32_t *word, uint32_t value)
{
    uint32_t page = (uint32_t)(uintptr_t)word & ~(uint32_t)(PAGE - 1);
    uint32_t before = MmQueryAddressProtect(page);
    if (!writable(before)) MmSetAddressProtect((void *)(uintptr_t)page, PAGE, PAGE_EXECUTE_READWRITE_FLAG);
    if (!writable(MmQueryAddressProtect(page))) {
        xsdk_plugin_log("Congelar: %08X no se deja cambiar (proteccion %X); capturas sin congelar",
            (unsigned)(uintptr_t)word, (unsigned)before);
        return false;
    }
    *word = value;
    __sync_synchronize();
    code_flush((const void *)word);
    if (!writable(before)) MmSetAddressProtect((void *)(uintptr_t)page, PAGE, before);
    return true;
}

static bool install_hook(HANDLE title)
{
    HANDLE kernel;
    void *swap = 0;
    if (!title || XexGetModuleHandle("xboxkrnl.exe", &kernel) || XexGetProcedureAddress(kernel, VDSWAP_ORDINAL, &swap) ||
        !swap) {
        xsdk_plugin_log("Congelar: no encontre VdSwap del kernel");
        return false;
    }
    real_swap = (SwapFunction)swap;
    const LDR_DATA_TABLE_ENTRY *entry = (const LDR_DATA_TABLE_ENTRY *)title;
    uint32_t target = (uint32_t)(uintptr_t)swap;
    Stub stub = find_stub(entry->image_base, entry->image_size, target);
    uint32_t sled = (uint32_t)(uintptr_t)ftp_swap_sled;
    uint32_t landing = sled + ((target - sled) & 0xFFFF);  /* la palabra de la pista con la misma parte baja */
    uint32_t value;
    switch (stub.kind) {
    case STUB_ORI: value = (*stub.word & 0xFFFF0000u) | landing >> 16; break;
    case STUB_ADDI: value = (*stub.word & 0xFFFF0000u) | ((landing + 0x8000) >> 16); break;
    case STUB_TABLE: value = (uint32_t)(uintptr_t)ftp_swap_hook; break;
    default:
        xsdk_plugin_log("Congelar: el juego (%08X, %u bytes) no llama a VdSwap (%08X) por un atajo conocido; capturas "
            "sin congelar", (unsigned)entry->image_base, (unsigned)entry->image_size, (unsigned)target);
        log_clues(entry->image_base, entry->image_size, target);
        return false;
    }
    static const char *const kinds[] = {"", "ori", "addi", "tabla"};
    if (!write_word(stub.word, value)) return false;
    xsdk_plugin_log("Congelar: listo (%s), cambiada %08X para que VdSwap pase por el FTP", kinds[stub.kind],
        (unsigned)(uintptr_t)stub.word);
    return true;
}

/* ------------------------------------------------------------------ V2.1: congelar como Aurora (Nova) */

/*
 * En la consola la V1.9 sí encontró el atajo de VdSwap del GTA V, pero el código del juego no se deja escribir
 * (protección 20): no congelaba. Nova (el plugin de Aurora) no toca el código: suspende los hilos del juego, copia la
 * pantalla y los reanuda. Lo mismo aquí, sin copiar su código; solo el método, visto en su ejecutable:
 *   - El hilo principal del juego tiene siempre el número F9000000 (ObLookupThreadByThreadId, ordinal 0x10A).
 *   - Su KTHREAD lleva en +0x84 el proceso; el proceso empieza con el candado de su lista de hilos y en +4 la lista.
 *     Cada hilo está enlazado en su +0x110. Se saltan los que tienen 0x402 en +0x16C (como hace Nova).
 *   - KeSuspendThread (0xA9) y KeResumeThread (0x92), con KfAcquireSpinLock (0xB1) / KfReleaseSpinLock (0xB4).
 * Las funciones se buscan por ordinal al vuelo (como VdSwap). Un vigilante reanuda el juego a los 3 s pase lo que pase.
 */
enum {
    ORD_KE_RESUME_THREAD = 0x92, ORD_KE_SUSPEND_THREAD = 0xA9, ORD_KF_ACQUIRE_SPIN_LOCK = 0xB1,
    ORD_KF_RELEASE_SPIN_LOCK = 0xB4, ORD_OB_LOOKUP_THREAD = 0x10A,
    TITLE_MAIN_THREAD_ID = 0xF9000000u, KTHREAD_PROCESS = 0x84, KTHREAD_LIST_ENTRY = 0x110, KTHREAD_FLAGS = 0x16C,
    KTHREAD_SKIP = 0x402, MAX_FROZEN = 128, MAX_WALK = 512,
    SUSPEND_SETTLE_MS = 100,   /* la GPU termina lo que tenía en cola y la tele se queda en el último cuadro */
    SUSPEND_LIMIT_MS = 3000,   /* el vigilante: el juego nunca se queda quieto más que esto */
};
typedef uint32_t (*ThreadFunction)(uint32_t thread);
typedef uint32_t (*AcquireFunction)(uint32_t lock);
typedef void (*ReleaseFunction)(uint32_t lock, uint32_t irql);
typedef NTSTATUS (*LookupFunction)(uint32_t id, uint32_t *thread);
static struct {
    bool tried, ready;
    ThreadFunction suspend, resume;
    AcquireFunction acquire;
    ReleaseFunction release;
    LookupFunction lookup;
} kt;
static uint32_t frozen_threads[MAX_FROZEN];
static uint32_t frozen_count;
static uint32_t frozen_flag, frozen_generation;

static void *kernel_ordinal(HANDLE kernel, uint32_t ordinal)
{
    void *fn = 0;
    return XexGetProcedureAddress(kernel, ordinal, &fn) ? 0 : fn;
}

static bool suspend_ready(void)
{
    if (kt.tried) return kt.ready;
    kt.tried = true;
    HANDLE kernel;
    if (XexGetModuleHandle("xboxkrnl.exe", &kernel)) return false;
    kt.suspend = (ThreadFunction)kernel_ordinal(kernel, ORD_KE_SUSPEND_THREAD);
    kt.resume = (ThreadFunction)kernel_ordinal(kernel, ORD_KE_RESUME_THREAD);
    kt.acquire = (AcquireFunction)kernel_ordinal(kernel, ORD_KF_ACQUIRE_SPIN_LOCK);
    kt.release = (ReleaseFunction)kernel_ordinal(kernel, ORD_KF_RELEASE_SPIN_LOCK);
    kt.lookup = (LookupFunction)kernel_ordinal(kernel, ORD_OB_LOOKUP_THREAD);
    kt.ready = kt.suspend && kt.resume && kt.acquire && kt.release && kt.lookup;
    if (!kt.ready) xsdk_plugin_log("Congelar: faltan funciones del kernel para suspender el juego");
    return kt.ready;
}

static uint32_t suspended_count, skipped_count;
static uint64_t released_at;  /* cuándo volvió a andar el juego, para el log */

static void resume_title(void)
{
    if (!__atomic_exchange_n(&frozen_flag, 0, __ATOMIC_ACQ_REL)) return;  /* solo una vez (el vigilante o la captura) */
    released_at = clock_now();
    for (uint32_t i = frozen_count; i-- > 0;) kt.resume(frozen_threads[i]);
    frozen_count = 0;
}

static void suspend_watchdog(void *context)
{
    const uint32_t generation = (uint32_t)(uintptr_t)context;
    for (unsigned waited = 0; waited < SUSPEND_LIMIT_MS; waited += 50) {
        thread_sleep(50);
        if (!__atomic_load_n(&frozen_flag, __ATOMIC_ACQUIRE) ||
            __atomic_load_n(&frozen_generation, __ATOMIC_ACQUIRE) != generation) return;
    }
    if (__atomic_load_n(&frozen_generation, __ATOMIC_ACQUIRE) != generation) return;
    resume_title();
    xsdk_plugin_log("Congelar: el vigilante reanudo el juego (la captura tardo mas de %u ms)", (unsigned)SUSPEND_LIMIT_MS);
}

/* Suspende los hilos del juego. false: no se pudo (nada quedó suspendido). */
static bool suspend_title(void)
{
    if (!suspend_ready()) return false;
    uint32_t main = 0;
    if (!NT_SUCCESS(kt.lookup(TITLE_MAIN_THREAD_ID, &main)) || !main || !readable(main) ||
        !readable(main + KTHREAD_PROCESS)) {
        xsdk_plugin_log("Congelar: no encontre el hilo principal del juego");
        return false;
    }
    const uint32_t process = *(const volatile uint32_t *)(uintptr_t)(main + KTHREAD_PROCESS);
    if (!readable(process) || !readable(process + 8)) return false;
    const uint32_t generation = __atomic_add_fetch(&frozen_generation, 1, __ATOMIC_ACQ_REL);
    unsigned skipped = 0;
    KeEnterCriticalRegion();
    const uint32_t irql = kt.acquire(process);
    const uint32_t head = process + 4;
    uint32_t entry = *(const volatile uint32_t *)(uintptr_t)head;
    frozen_count = 0;
    for (unsigned walked = 0; entry && entry != head && walked < MAX_WALK && frozen_count < MAX_FROZEN; ++walked) {
        const uint32_t thread = entry - KTHREAD_LIST_ENTRY;
        if (*(const volatile uint32_t *)(uintptr_t)(thread + KTHREAD_FLAGS) & KTHREAD_SKIP) {
            ++skipped;
        } else {
            kt.suspend(thread);
            frozen_threads[frozen_count++] = thread;
        }
        entry = *(const volatile uint32_t *)(uintptr_t)entry;
    }
    kt.release(process, irql);
    KeLeaveCriticalRegion();
    if (!frozen_count) return false;
    __atomic_store_n(&frozen_flag, 1, __ATOMIC_RELEASE);
    if (!thread_start(suspend_watchdog, (void *)(uintptr_t)generation)) {
        resume_title();  /* sin vigilante no se arriesga */
        xsdk_plugin_log("Congelar: sin hilo vigilante; capturas sin congelar");
        return false;
    }
    suspended_count = frozen_count, skipped_count = skipped;  /* se anota después: congelado no se toca el disco */
    thread_sleep(SUSPEND_SETTLE_MS);
    return true;
}

/* Congela el juego antes de leer la pantalla. false: no se pudo (se captura como antes). */
static bool freeze_game(void)
{
    if (suspend_title()) return true;  /* V2.1: como Nova */
    HANDLE title = *XexExecutableModuleHandle;
    if (title != hooked_title) {
        hooked_title = title;
        hook_ready = install_hook(title);
    }
    if (!hook_ready) return false;
    freeze_wanted = 1;
    __sync_synchronize();
    uint64_t since = clock_now();
    while (!game_waiting) {
        if (clock_now() - since > (uint64_t)FREEZE_WAIT_MS * 10000) {
            freeze_wanted = 0;
            __sync_synchronize();
            return false;
        }
        thread_sleep(1);
    }
    thread_sleep(FREEZE_SETTLE_MS);
    return true;
}

static void release_game(void)
{
    resume_title();
    freeze_wanted = 0;
    __sync_synchronize();
}

static uint32_t shown_address(void) { return gpu_registers[D1GRPH_PRIMARY_SURFACE_ADDRESS]; }

bool screen_capture(bool tiled, bool jpeg, char *path, unsigned capacity)
{
    if (!capture_name(path, capacity, jpeg)) return false;
    uint64_t asked = clock_now();
    suspended_count = 0;
    bool frozen = freeze_game();
    Surface s;
    if (!read_surface(&s)) {
        release_game();
        xsdk_plugin_log("Captura: no hay imagen (direccion %08X, %ux%u, pitch %u)", (unsigned)s.address,
            (unsigned)s.width, (unsigned)s.height, (unsigned)s.pitch);
        return false;
    }
    uint32_t rows = tiled ? (s.height + 31) & ~31u : s.height;
    uint32_t bytes = s.pitch * rows * 4;
    const uint8_t *pixels = map_surface(s.address, bytes);
    if (!pixels) {
        release_game();
        xsdk_plugin_log("Captura: la direccion %08X no se puede leer", (unsigned)s.address);
        return false;
    }
    Screen screen = {pixels, s.width, s.height, s.pitch, tiled, 0, 1, 2, s.address, shown_address, release_game};
    uint64_t started = clock_now();
    uint32_t unsure = 0;
    bool ok = capture_save(&screen, jpeg, path, &unsure);
    release_game();
    xsdk_plugin_log("Captura: direccion %08X, %ux%u, pitch %u, control %08X, %s, vista %08X, %s", (unsigned)s.address,
        (unsigned)s.width, (unsigned)s.height, (unsigned)s.pitch, (unsigned)s.control, tiled ? "baldosas" : "lineal",
        (unsigned)(uintptr_t)pixels, frozen ? "juego congelado" : "sin congelar");
    if (suspended_count)
        xsdk_plugin_log("Congelar: %u hilos del juego suspendidos (%u saltados)", (unsigned)suspended_count,
            (unsigned)skipped_count);
    uint32_t ms = (uint32_t)((clock_now() - started) / 10000);
    if (ok)
        xsdk_plugin_log("Captura guardada en %s (%u ms; copia de un tiron: %u ms, %u intentos; %u franjas sin garantia)",
            path, (unsigned)ms, (unsigned)capture_copy_ms, (unsigned)capture_copy_tries, (unsigned)unsure);
    else
        xsdk_plugin_log("Captura: no se pudo guardar");
    if (released_at > asked)
        xsdk_plugin_log("Captura: el juego estuvo quieto %u ms", (unsigned)((released_at - asked) / 10000));
    return ok;
}

/* ------------------------------------------------------------------ memoria, hilos, reloj */

/* Memoria del sistema (V2.4): el 2 es el tipo con que xam pide y suelta la suya. Hasta la V2.3 se pedía con 0, sin
   decir de quién, y podía salir de la del juego. La del sistema es poca: los bloques grandes, entre todos, no pasan de
   MEMORY_LIMIT, y cuando no hay más, ftp.c y capture.c ya saben trabajar con búferes más chicos. Lo de 32 KB o
   menos (sesiones, archivos abiertos, el búfer más chico) no se cuenta: así ocho a la vez siempre pueden trabajar. */
enum { MEMORY_SYSTEM = 2, MEMORY_SMALL = 32 * 1024, MEMORY_LIMIT = 2 * 1024 * 1024 };
static uint32_t memory_used;
static bool memory_warned;

static unsigned system_free_kb(void)
{
    static MM_QUERY_STATISTICS_RESULT statistics;  /* fija: sin memset, que un plugin no tiene */
    statistics.size = sizeof statistics;
    return NT_SUCCESS(MmQueryStatistics(&statistics)) ? (unsigned)(statistics.system.available_pages * 4) : 0;
}

void *memory_take(uint32_t bytes)
{
    const uint32_t size = (bytes + PAGE - 1) & ~(uint32_t)(PAGE - 1);
    const bool big = size > MEMORY_SMALL;
    if (big && __sync_add_and_fetch(&memory_used, size) > MEMORY_LIMIT) {
        __sync_sub_and_fetch(&memory_used, size);
        return 0;
    }
    void *block = MmAllocatePhysicalMemoryEx(MEMORY_SYSTEM, size, PAGE_READWRITE, 0, 0xFFFFFFFF, PAGE);
    if (!block) {
        if (big) __sync_sub_and_fetch(&memory_used, size);
        if (!memory_warned) {
            memory_warned = true;
            xsdk_plugin_log("El sistema no prestó %u KB; le quedan %u KB libres", (unsigned)(size / 1024),
                system_free_kb());
        }
    }
    return block;
}

void memory_give(void *block, uint32_t bytes)
{
    if (!block) return;
    const uint32_t size = (bytes + PAGE - 1) & ~(uint32_t)(PAGE - 1);
    MmFreePhysicalMemory(MEMORY_SYSTEM, block);
    if (size > MEMORY_SMALL) __sync_sub_and_fetch(&memory_used, size);
}

typedef struct {
    void (*entry)(void *);
    void *context;
} Start;

static uint32_t thread_entry(void *parameter)
{
    Start start = *(Start *)parameter;
    memory_give(parameter, sizeof start);
    start.entry(start.context);
    ExTerminateThread(0);
    return 0;
}

bool thread_start(void (*entry)(void *), void *context)
{
    Start *start = memory_take(sizeof *start);
    if (!start) return false;
    start->entry = entry;
    start->context = context;
    HANDLE thread;
    uint32_t id;
    const uint32_t flags = CREATE_SYSTEM_THREAD | (1u << HARDWARE_THREAD) << 24;
    if (!NT_SUCCESS(ExCreateThread(&thread, THREAD_STACK, &id, 0, (void *)thread_entry, start, flags))) {
        memory_give(start, sizeof *start);
        return false;
    }
    NtClose(thread);
    return true;
}

void thread_sleep(uint32_t milliseconds)
{
    int64_t interval = -(int64_t)milliseconds * 10000;
    KeDelayExecutionThread(KERNEL_MODE, 0, &interval);
}

uint64_t clock_now(void)
{
    uint64_t now;
    KeQuerySystemTime(&now);
    return now;
}

struct Lock {
    RTL_CRITICAL_SECTION section;
};

/* Los dos candados (sesiones y capturas) viven en el plugin: así nunca faltan. */
Lock *lock_new(void)
{
    static Lock locks[2];
    static unsigned used;
    Lock *lock = &locks[used++];
    RtlInitializeCriticalSection(&lock->section);
    return lock;
}

void lock_take(Lock *lock) { RtlEnterCriticalSection(&lock->section); }
void lock_give(Lock *lock) { RtlLeaveCriticalSection(&lock->section); }
void log_line(const char *text) { xsdk_plugin_log("%s", text); }

/* ------------------------------------------------------------------ arranque */

static char folder[PATH_MAX_BYTES], ini_path[PATH_MAX_BYTES], log_path[PATH_MAX_BYTES];

/* La carpeta del plugin, de la ruta con que Dash Launch lo cargó; ahí van ftp.ini y ftp360.log. */
static void plugin_folder(HANDLE module)
{
    const LDR_DATA_TABLE_ENTRY *entry = (const LDR_DATA_TABLE_ENTRY *)(uintptr_t)module;
    unsigned bytes = entry->full_dll_name[0] >> 16;
    const uint16_t *wide = (const uint16_t *)(uintptr_t)entry->full_dll_name[1];
    unsigned used = 0, slash = 0;
    folder[0] = 0;
    if (!wide || !bytes) return;
    for (unsigned i = 0; i < bytes / 2 && used + 1 < sizeof folder; ++i) {
        char c = wide[i] < 128 ? (char)wide[i] : '_';
        folder[used++] = c;
        if (c == '\\') slash = used;
    }
    folder[slash] = 0;
    if (folder[0] != '\\') folder[0] = 0;  /* solo rutas de dispositivo («\Device\...») */
}

static bool read_ini(const char *path)
{
    HANDLE handle;
    if (!NT_SUCCESS(open_file(&handle, path, GENERIC_READ | SYNCHRONIZE, FILE_SHARE_READ, FILE_OPEN,
            FILE_NON_DIRECTORY_FILE | FILE_SYNCHRONOUS_IO_NONALERT, 0)))
        return false;
    static char text[4096];
    IO_STATUS_BLOCK io;
    uint64_t offset = 0;
    NTSTATUS status = NtReadFile(handle, 0, 0, 0, &io, text, sizeof text - 1, &offset);
    NtClose(handle);
    if (!NT_SUCCESS(status)) return false;
    text[io.information < sizeof text ? io.information : sizeof text - 1] = 0;
    ftp_config_text(text);
    return true;
}

static bool try_folder(const char *base)
{
    unsigned used = 0;
    ini_path[0] = 0;
    if (!*base || !append(ini_path, &used, sizeof ini_path, base) ||
        (ini_path[used - 1] != '\\' && !append(ini_path, &used, sizeof ini_path, "\\")) ||
        !append(ini_path, &used, sizeof ini_path, "ftp.ini") || !read_ini(ini_path))
        return false;
    used = 0;
    append(log_path, &used, sizeof log_path, ini_path);
    log_path[used - 3] = 0;  /* «ftp.ini» -> «ftp.» */
    used -= 3;
    append(log_path, &used, sizeof log_path, "log");
    return true;
}

void plugin_main(HANDLE module)
{
    static const char *const fallbacks[] = {
        "\\Device\\Harddisk0\\Partition1",
        "\\Device\\Harddisk0\\Partition1\\Plugins",
        "\\Device\\Mass0",
        "\\Device\\Mass0\\Plugins",
        "\\Device\\Mass1",
        "\\Device\\Mass1\\Plugins",
    };
    plugin_folder(module);
    /* Al prender la consola los USB tardan en aparecer: se busca el ftp.ini hasta 20 s. */
    bool found = false;
    for (unsigned tries = 0; tries < 10 && !found; ++tries) {
        found = try_folder(folder);
        for (unsigned i = 0; i < sizeof fallbacks / sizeof *fallbacks && !found; ++i) found = try_folder(fallbacks[i]);
        if (!found) thread_sleep(2000);
    }
    if (!found) {
        unsigned used = 0;
        append(log_path, &used, sizeof log_path, "\\Device\\Harddisk0\\Partition1\\ftp.log");
    }
    xsdk_plugin_log_open(log_path);
    xsdk_plugin_log(found ? "FTP 360 V2.4.1: configuracion de %s" : "FTP 360 V2.4.1: sin ftp.ini%s, usuario y clave xbox",
        found ? ini_path : "");
    xsdk_plugin_log("Memoria del sistema libre: %u KB; el FTP usa máximo %u KB", system_free_kb(),
        (unsigned)(MEMORY_LIMIT / 1024));
    ftp_serve();
}
