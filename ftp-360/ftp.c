/*
 * FTP 360: servidor FTP que queda activo aunque estés dentro de un juego. El protocolo vive aquí, igual en la Xbox y en
 * las pruebas de Linux; la red, los archivos y los hilos los pone platform.h.
 *
 * Rapidez: cada transferencia usa dos búferes de 256 KB. Mientras uno sale por la red, el disco ya está llenando el
 * otro (y al subir, al revés), y los sockets de datos piden los búferes más grandes que da XAM. El FTP de Aurora usa
 * los de serie (16 KB), que con la latencia del wifi no pasan de unos cientos de KB/s.
 *
 * Sin biblioteca de C (el plugin no la tiene): las cadenas y los números se arman a mano.
 */
#include "ftp.h"
#include "capture.h"

enum {
    MAX_SESSIONS = 8,
    LINE_BYTES = 1024,
    PATH_BYTES = 512,
    CHUNK_BYTES = 256 * 1024,
    PASSIVE_PORTS = 100,
    DATA_WAIT_MS = 20000,
    DATA_IDLE_MS = 60000,
    IDLE_MS = 10 * 60 * 1000,
    MAX_FAILED_LOGINS = 5,
    MAX_LANES = 8,
};

FtpConfig ftp_config = {"xbox", "xbox", 25565, false};

typedef struct {
    Socket control, passive, data;
    bool user_given, logged_in, active_mode, has_rename, has_copy, no_check;
    unsigned failed_logins;
    uint32_t active_ip;
    uint16_t active_port;
    uint64_t restart_at;
    char cwd[PATH_BYTES], rename_from[PATH_BYTES], copy_from[PATH_BYTES];  /* copy_from: SITE DE (V2.2) */
    char input[LINE_BYTES * 2];
    unsigned input_used;
    uint8_t *buffers[2];
    uint32_t chunk;  /* CHUNK_BYTES, o menos si la consola anda corta de memoria */
    /* SITE CARRILES (V2.3): vale solo para la siguiente subida */
    Socket lanes[MAX_LANES];
    unsigned lanes_wanted;
    uint32_t lane_block;
    uint64_t lane_bytes;
} Session;

static Lock *sessions_lock, *capture_lock;
static unsigned sessions_open, next_passive;

/* ------------------------------------------------------------------ cadenas */

static unsigned text_length(const char *text)
{
    unsigned n = 0;
    while (text[n]) ++n;
    return n;
}

static char lower(char c) { return c >= 'A' && c <= 'Z' ? (char)(c + 32) : c; }

static bool same_text(const char *a, const char *b)  /* sin distinguir mayúsculas */
{
    while (*a && lower(*a) == lower(*b)) ++a, ++b;
    return !*a && !*b;
}

static void copy_text(char *out, const char *text, unsigned capacity)
{
    unsigned n = 0;
    while (text[n] && n + 1 < capacity) out[n] = text[n], ++n;
    out[n] = 0;
}

/* Un texto que se va armando, sin pasarse de su tamaño. */
typedef struct {
    char *text;
    unsigned used, capacity;
} Builder;

static void add(Builder *b, const char *text)
{
    while (*text && b->used + 1 < b->capacity) b->text[b->used++] = *text++;
    b->text[b->used] = 0;
}

static void add_char(Builder *b, char c)
{
    if (b->used + 1 < b->capacity) b->text[b->used++] = c;
    b->text[b->used] = 0;
}

static uint64_t divide(uint64_t value, uint32_t by, uint32_t *remainder);

static void add_number(Builder *b, uint64_t value, unsigned width)
{
    char digits[24];
    unsigned n = 0;
    do {
        uint32_t digit;
        value = divide(value, 10, &digit);
        digits[n++] = (char)('0' + digit);
    } while (value);
    while (n < width && n < sizeof digits) digits[n++] = '0';
    while (n) add_char(b, digits[--n]);
}

static bool parse_number(const char *text, uint64_t *value)
{
    uint64_t n = 0;
    if (*text < '0' || *text > '9') return false;
    while (*text >= '0' && *text <= '9') n = n * 10 + (uint64_t)(*text++ - '0');
    *value = n;
    return true;
}

/* ------------------------------------------------------------------ fechas */

static uint64_t divide(uint64_t value, uint32_t by, uint32_t *remainder)
{
    uint64_t quotient = 0, rest = 0;
    for (int bit = 63; bit >= 0; --bit) {
        rest = (rest << 1) | ((value >> bit) & 1);
        if (rest >= by) rest -= by, quotient |= (uint64_t)1 << bit;
    }
    if (remainder) *remainder = (uint32_t)rest;
    return quotient;
}

typedef struct {
    int year;
    unsigned month, day, hour, minute, second;
} Date;

/* Tiempo NT (100 ns desde 1601) a fecha UTC; días civiles según H. Hinnant. */
static Date to_date(uint64_t nt)
{
    uint32_t in_day;
    uint64_t seconds = divide(nt, 10000000u, 0);
    int days = (int)divide(seconds, 86400u, &in_day) - 134774;  /* desde 1970-01-01 */
    Date d;
    d.hour = in_day / 3600;
    d.minute = in_day / 60 % 60;
    d.second = in_day % 60;
    days += 719468;
    int era = (days >= 0 ? days : days - 146096) / 146097;
    unsigned doe = (unsigned)(days - era * 146097);
    unsigned yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365;
    unsigned doy = doe - (365 * yoe + yoe / 4 - yoe / 100);
    unsigned mp = (5 * doy + 2) / 153;
    d.day = doy - (153 * mp + 2) / 5 + 1;
    d.month = mp < 10 ? mp + 3 : mp - 9;
    d.year = (int)yoe + era * 400 + (d.month <= 2);
    return d;
}

static void add_date_compact(Builder *b, uint64_t nt)  /* AAAAMMDDhhmmss, para MDTM y MLSD */
{
    Date d = to_date(nt);
    add_number(b, d.year > 0 ? (unsigned)d.year : 0, 4);
    add_number(b, d.month, 2);
    add_number(b, d.day, 2);
    add_number(b, d.hour, 2);
    add_number(b, d.minute, 2);
    add_number(b, d.second, 2);
}

static void add_date_list(Builder *b, uint64_t nt, uint64_t now)  /* «Dec 14 10:11» o «Dec 14  2025», como ls */
{
    static const char *const months[] = {"Jan", "Feb", "Mar", "Apr", "May", "Jun",
                                         "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"};
    Date d = to_date(nt);
    add(b, months[(d.month - 1) % 12]);
    add_char(b, ' ');
    if (d.day < 10) add_char(b, ' ');
    add_number(b, d.day, 1);
    add_char(b, ' ');
    const uint64_t half_year = (uint64_t)180 * 86400 * 10000000;
    if (nt <= now + 864000000000ull && now - nt < half_year) {
        add_number(b, d.hour, 2);
        add_char(b, ':');
        add_number(b, d.minute, 2);
    } else {
        add_char(b, ' ');
        add_number(b, d.year > 0 ? (unsigned)d.year : 0, 4);
    }
}

/* ------------------------------------------------------------------ configuración */

static char *skip_spaces(char *text)
{
    while (*text == ' ' || *text == '\t') ++text;
    return text;
}

static void trim_end(char *text)
{
    unsigned n = text_length(text);
    while (n && (text[n - 1] == ' ' || text[n - 1] == '\t' || text[n - 1] == '\r')) text[--n] = 0;
}

void ftp_config_text(char *text)
{
    while (*text) {
        char *line = text;
        while (*text && *text != '\n') ++text;
        if (*text) *text++ = 0;
        line = skip_spaces(line);
        trim_end(line);
        if (!*line || *line == '#' || *line == ';' || *line == '[') continue;
        char *equal = line;
        while (*equal && *equal != '=') ++equal;
        if (!*equal) continue;
        *equal = 0;
        char *value = skip_spaces(equal + 1);
        trim_end(line);
        uint64_t number;
        if (same_text(line, "usuario") || same_text(line, "user")) copy_text(ftp_config.user, value, sizeof ftp_config.user);
        else if (same_text(line, "contrasena") || same_text(line, "contrase\xc3\xb1" "a") || same_text(line, "password"))
            copy_text(ftp_config.password, value, sizeof ftp_config.password);
        else if (same_text(line, "puerto") || same_text(line, "port")) {
            if (parse_number(value, &number) && number > 0 && number < 65436) ftp_config.port = (uint16_t)number;
        } else if (same_text(line, "solo_lectura") || same_text(line, "read_only"))
            ftp_config.read_only = *value == '1' || lower(*value) == 's' || lower(*value) == 'y';
    }
}

/* ------------------------------------------------------------------ respuestas */

static bool send_all(Socket socket, const void *data, uint32_t bytes)
{
    const uint8_t *at = data;
    while (bytes) {
        int sent = net_send(socket, at, bytes > 0x40000000u ? 0x40000000 : (int)bytes);
        if (sent <= 0) return false;
        at += sent;
        bytes -= (uint32_t)sent;
    }
    return true;
}

static void reply(Session *s, const char *text)
{
    char line[PATH_BYTES + 64];
    Builder b = {line, 0, sizeof line};
    add(&b, text);
    add(&b, "\r\n");
    send_all(s->control, line, b.used);
}

static void reply_with(Session *s, const char *before, const char *middle, const char *after)
{
    char line[PATH_BYTES * 2 + 64];
    Builder b = {line, 0, sizeof line};
    add(&b, before);
    add(&b, middle);
    add(&b, after);
    add(&b, "\r\n");
    send_all(s->control, line, b.used);
}

static void reply_number(Session *s, const char *before, uint64_t number)
{
    char line[64];
    Builder b = {line, 0, sizeof line};
    add(&b, before);
    add_number(&b, number, 1);
    add(&b, "\r\n");
    send_all(s->control, line, b.used);
}

/* ------------------------------------------------------------------ rutas */

/* Ruta FTP absoluta y limpia («/Hdd1/a/b», sin «.» ni «..»), a partir del directorio actual. */
static bool resolve(const Session *s, const char *argument, char *out)
{
    char joined[PATH_BYTES * 2];
    Builder b = {joined, 0, sizeof joined};
    if (*argument != '/') {
        add(&b, s->cwd);
        add_char(&b, '/');
    }
    add(&b, argument);
    if (b.used + 1 >= sizeof joined) return false;
    unsigned used = 0;
    out[used++] = '/';
    out[used] = 0;
    char *at = joined;
    while (*at) {
        while (*at == '/' || *at == '\\') ++at;
        char *start = at;
        while (*at && *at != '/' && *at != '\\') ++at;
        unsigned length = (unsigned)(at - start);
        if (!length || (length == 1 && start[0] == '.')) continue;
        if (length == 2 && start[0] == '.' && start[1] == '.') {
            while (used > 1 && out[used - 1] != '/') --used;
            if (used > 1) --used;
            out[used] = 0;
            continue;
        }
        if (used + length + 2 >= PATH_BYTES) return false;
        if (used > 1) out[used++] = '/';
        for (unsigned i = 0; i < length; ++i) out[used++] = start[i];
        out[used] = 0;
    }
    return true;
}

/* 0: la raíz; 1: dentro de una unidad (drive y rest); -1: no existe esa unidad. */
static int split(const char *path, unsigned *drive, const char **rest)
{
    if (!path[1]) return 0;
    char name[32];
    unsigned n = 0;
    const char *at = path + 1;
    while (*at && *at != '/' && n + 1 < sizeof name) name[n++] = *at++;
    name[n] = 0;
    for (unsigned i = 0; i < drive_count(); ++i)
        if (same_text(name, drive_name(i))) {
            *drive = i;
            *rest = *at == '/' ? at + 1 : at;
            return 1;
        }
    return -1;
}

static bool real_path(const char *path, char *out, unsigned *drive)
{
    const char *rest;
    unsigned which = 0;
    if (split(path, &which, &rest) != 1 || !drive_present(which)) return false;
    if (drive) *drive = which;
    return platform_path(which, rest, out, PATH_BYTES);
}

static const char *base_name(const char *path)
{
    const char *name = path;
    for (const char *at = path; *at; ++at)
        if (*at == '/') name = at + 1;
    return name;
}

/* ------------------------------------------------------------------ conexión de datos */

static void close_data(Session *s)
{
    if (s->data != NO_SOCKET) net_close(s->data);
    if (s->passive != NO_SOCKET) net_close(s->passive);
    s->data = s->passive = NO_SOCKET;
    for (unsigned i = 0; i < MAX_LANES; ++i) {
        if (s->lanes[i] != NO_SOCKET) net_close(s->lanes[i]);
        s->lanes[i] = NO_SOCKET;
    }
    s->active_mode = false;
}

static bool open_passive(Session *s, uint16_t *port)
{
    close_data(s);
    for (unsigned tries = 0; tries < PASSIVE_PORTS; ++tries) {
        lock_take(sessions_lock);
        unsigned slot = next_passive++ % PASSIVE_PORTS;
        lock_give(sessions_lock);
        uint16_t candidate = (uint16_t)(ftp_config.port + 1 + slot);
        Socket listener = net_listen(candidate, s->lanes_wanted > 1 ? (int)s->lanes_wanted : 1);
        if (listener == NO_SOCKET) continue;
        if (s->lanes_wanted > 1) net_lane(listener);  /* las conexiones heredan el búfer de quien las recibe */
        else net_fast(listener);
        s->passive = listener;
        *port = candidate;
        return true;
    }
    return false;
}

static bool connect_data(Session *s)
{
    if (s->data != NO_SOCKET) return true;
    if (s->active_mode) {
        s->data = net_connect(s->active_ip, s->active_port);
    } else if (s->passive != NO_SOCKET && net_readable(s->passive, DATA_WAIT_MS)) {
        uint32_t peer;
        s->data = net_accept(s->passive, &peer);
        net_close(s->passive);
        s->passive = NO_SOCKET;
    }
    if (s->data == NO_SOCKET) {
        close_data(s);
        reply(s, "425 No se pudo abrir la conexión de datos");
        return false;
    }
    net_fast(s->data);
    net_idle_timeout(s->data, DATA_IDLE_MS);  /* un cliente que se queda quieto no deja el hilo colgado */
    return true;
}

/* Carriles (V2.3): varias conexiones de datos para un solo archivo. Con una sola, el móvil manda lo que cabe en el búfer
   (unos 64 KB) y espera el «recibido»; con un wifi que tarda, casi todo el tiempo se va esperando. Con varias, cada una
   tiene su propia espera. Todas entran por el mismo puerto pasivo y lo primero que manda cada una es su número. */
static bool connect_lanes(Session *s, unsigned count)
{
    for (unsigned i = 0; i < count; ++i) {
        uint32_t peer;
        uint8_t number;
        Socket lane = s->passive != NO_SOCKET && net_readable(s->passive, DATA_WAIT_MS) ? net_accept(s->passive, &peer) : NO_SOCKET;
        if (lane != NO_SOCKET) {
            net_lane(lane);
            net_idle_timeout(lane, DATA_IDLE_MS);
            if (net_readable(lane, DATA_WAIT_MS) && net_recv(lane, &number, 1) == 1 && number < count &&
                s->lanes[number] == NO_SOCKET) {
                s->lanes[number] = lane;
                continue;
            }
            net_close(lane);
        }
        close_data(s);
        reply(s, "425 No se pudieron abrir los carriles");
        return false;
    }
    net_close(s->passive);
    s->passive = NO_SOCKET;
    return true;
}

static void give_buffers(Session *s)
{
    for (unsigned i = 0; i < 2; ++i)
        if (s->buffers[i]) memory_give(s->buffers[i], s->chunk), s->buffers[i] = 0;
}

static bool take_buffers(Session *s)
{
    if (s->buffers[0] && s->buffers[1]) return true;
    for (uint32_t size = CHUNK_BYTES; size >= 32 * 1024; size /= 2) {
        give_buffers(s);
        s->chunk = size;
        if ((s->buffers[0] = memory_take(size)) && (s->buffers[1] = memory_take(size))) return true;
    }
    give_buffers(s);
    return false;
}

/* ------------------------------------------------------------------ capturas */

/* «/captura.bmp» no es un archivo: al bajarlo se toma la foto de lo que se ve en la tele, se guarda en
   Hdd1/Capturas y se manda esa. «/captura-lineal.bmp» lee la pantalla sin las baldosas de la GPU: solo para calibrar.
   V1.5: «/captura.jpg» es lo mismo en JPG (unos 100-400 KB en vez de 2.7 MB; lo acepta WhatsApp). */
static unsigned capture_kind(const char *path)
{
    if (same_text(path, "/captura.bmp")) return 1;
    if (same_text(path, "/captura-lineal.bmp")) return 2;
    if (same_text(path, "/captura.jpg")) return 3;
    return 0;
}

/* El JPG no se sabe cuánto pesa hasta tomarlo: se muestra lo que pesó el último (o un octavo del BMP). */
static uint64_t capture_size(unsigned kind)
{
    uint64_t bmp = screen_capture_bytes();
    if (kind != 3 || !bmp) return bmp;
    return capture_jpeg_bytes ? capture_jpeg_bytes : bmp / 8;
}

/* ------------------------------------------------------------------ listados */

static void add_list_line(Builder *b, const char *name, const Info *info, uint64_t now, bool machine)
{
    if (machine) {  /* MLSD / MLST */
        add(b, info->directory ? "type=dir;" : "type=file;size=");
        if (!info->directory) {
            add_number(b, info->size, 1);
            add_char(b, ';');
        }
        add(b, "modify=");
        add_date_compact(b, info->modified);
        add(b, "; ");
    } else {
        add(b, info->directory ? "drwxr-xr-x 1 xbox xbox " : "-rw-r--r-- 1 xbox xbox ");
        add_number(b, info->directory ? 0 : info->size, 1);
        add_char(b, ' ');
        add_date_list(b, info->modified, now);
        add_char(b, ' ');
    }
    add(b, name);
    add(b, "\r\n");
}

/* Lo manda en tandas para no guardar listados enteros en memoria. */
static bool flush_if_full(Session *s, Builder *b, bool force)
{
    if (!force && b->used + PATH_BYTES + 128 < b->capacity) return true;
    bool ok = send_all(s->data, b->text, b->used);
    b->used = 0;
    b->text[0] = 0;
    return ok;
}

/* LIST, NLST y MLSD. kind: 0 LIST, 1 NLST, 2 MLSD */
static void send_listing(Session *s, const char *argument, unsigned kind)
{
    /* «LIST -la /ruta»: las opciones de ls se ignoran. */
    while (*argument == '-') {
        while (*argument && *argument != ' ') ++argument;
        while (*argument == ' ') ++argument;
    }
    char path[PATH_BYTES], real[PATH_BYTES];
    if (!resolve(s, argument, path)) {
        reply(s, "550 Ruta no válida");
        return;
    }
    unsigned drive;
    const char *rest;
    int where = split(path, &drive, &rest);
    Info single;
    bool file = false;
    if (where == 1) {
        if (!drive_present(drive) || !platform_path(drive, rest, real, sizeof real) ||
            (*rest && !fs_info(real, &single))) {
            reply(s, "550 No existe");
            return;
        }
        file = *rest && !single.directory;
    } else if (where < 0) {
        reply(s, "550 No existe");
        return;
    }
    if (kind == 2 && file) {
        reply(s, "501 MLSD es solo para carpetas");
        return;
    }
    if (!take_buffers(s)) {
        reply(s, "451 Sin memoria");
        return;
    }
    reply(s, "150 Va el listado");
    if (!connect_data(s)) return;
    Builder b = {(char *)s->buffers[0], 0, s->chunk};
    b.text[0] = 0;
    uint64_t now = clock_now();
    bool ok = true;
    if (where == 0) {  /* la raíz: las unidades conectadas */
        Info folder = {0, now, true};
        for (unsigned i = 0; i < drive_count() && ok; ++i) {
            if (!drive_present(i)) continue;
            if (kind == 1) { add(&b, drive_name(i)); add(&b, "\r\n"); }
            else add_list_line(&b, drive_name(i), &folder, now, kind == 2);
            ok = flush_if_full(s, &b, false);
        }
        if (screen_capture_bytes() && kind != 2)  /* MLSD solo muestra lo que se puede listar de verdad */
            for (unsigned i = 0; i < 3; ++i) {
                static const char *const names[] = {"captura.jpg", "captura.bmp", "captura-lineal.bmp"};
                Info picture = {capture_size(i ? i : 3), now, false};
                if (kind == 1) { add(&b, names[i]); add(&b, "\r\n"); }
                else add_list_line(&b, names[i], &picture, now, false);
            }
    } else if (file) {
        if (kind == 1) { add(&b, base_name(path)); add(&b, "\r\n"); }
        else add_list_line(&b, base_name(path), &single, now, kind == 2);
    } else {
        Directory *directory = fs_open_directory(real);
        if (!directory) ok = false;
        char name[256];
        Info info;
        while (ok && directory && fs_next(directory, name, sizeof name, &info)) {
            if (kind == 1) { add(&b, name); add(&b, "\r\n"); }
            else add_list_line(&b, name, &info, now, kind == 2);
            ok = flush_if_full(s, &b, false);
        }
        if (directory) fs_close_directory(directory);
    }
    if (ok) ok = flush_if_full(s, &b, true);
    close_data(s);
    reply(s, ok ? "226 Listo" : "451 No se pudo leer la carpeta");
}

static bool writable(Session *s, const char *path, char *real)
{
    unsigned drive = 0;
    const char *rest;
    if (split(path, &drive, &rest) != 1 || !*rest || !real_path(path, real, &drive)) {
        reply(s, "550 Ruta no válida");
        return false;
    }
    if (ftp_config.read_only || drive_read_only(drive)) {
        reply(s, "550 Solo lectura");
        return false;
    }
    return true;
}

static bool is_folder(const char *path)
{
    unsigned drive;
    const char *rest;
    int where = split(path, &drive, &rest);
    if (where == 0) return true;
    if (where < 0 || !drive_present(drive)) return false;
    if (!*rest) return true;
    char real[PATH_BYTES];
    Info info;
    return platform_path(drive, rest, real, sizeof real) && fs_info(real, &info) && info.directory;
}

/* ------------------------------------------------------------------ bajar y subir */

static void send_file(Session *s, const char *argument)
{
    char path[PATH_BYTES], real[PATH_BYTES];
    uint64_t size = 0, offset = s->restart_at;
    s->restart_at = 0;
    bool valid = resolve(s, argument, path);
    unsigned capture = valid ? capture_kind(path) : 0;
    if (capture) {
        give_buffers(s);  /* los de un listado anterior: la captura necesita esa memoria */
        lock_take(capture_lock);
        bool taken = screen_capture(capture != 2, capture == 3, real, sizeof real);
        lock_give(capture_lock);
        if (!taken) {
            reply(s, "550 No hay imagen en pantalla para capturar (mira ftp.log)");
            return;
        }
        valid = true;
    } else {
        valid = valid && real_path(path, real, 0);
    }
    File *file = valid ? fs_open_read(real, &size) : 0;
    if (!file) {
        reply(s, "550 No se pudo abrir el archivo");
        return;
    }
    if (offset > size || !take_buffers(s)) {
        fs_close(file);
        reply(s, offset > size ? "554 REST pasa del final" : "451 Sin memoria");
        return;
    }
    reply(s, "150 Va el archivo");
    if (!connect_data(s)) {
        fs_close(file);
        return;
    }
    /* Doble búfer: mientras se manda uno, el disco ya llena el otro. */
    unsigned current = 0;
    bool ok = fs_start_read(file, s->buffers[0], s->chunk, offset), pending = ok;
    while (ok) {
        int64_t got = fs_finish(file);
        pending = false;
        if (got < 0) { ok = false; break; }
        if (got == 0) break;
        uint64_t next = offset + (uint64_t)got;
        if (next < size) pending = ok = fs_start_read(file, s->buffers[current ^ 1], s->chunk, next);
        if (ok && !send_all(s->data, s->buffers[current], (uint32_t)got)) ok = false;
        offset = next;
        current ^= 1;
        if (!pending) break;
    }
    if (pending) fs_finish(file);  /* que el disco no escriba en un búfer que ya no se usa */
    fs_close(file);
    close_data(s);
    reply(s, ok && offset == size ? "226 Archivo enviado" : "426 Se cortó la transferencia");
}

enum { SUBIR, ANADIR, PARCHE };

/* SUBIR: STOR (con REST sigue desde ahí). ANADIR: APPE. PARCHE: SITE ESCRIBIR, que escribe en [desde] sobre un archivo
   que ya existe y no recorta nada (BD Files manda así solo los trozos que cambiaron). */
static void receive_file(Session *s, const char *argument, unsigned mode, uint64_t from)
{
    char path[PATH_BYTES], real[PATH_BYTES];
    uint64_t offset = mode == PARCHE ? from : s->restart_at;
    bool resumed = offset > 0;
    const unsigned lanes = s->lanes_wanted;
    s->restart_at = 0;
    s->lanes_wanted = 0;
    if (!resolve(s, argument, path)) {
        reply(s, "553 Ruta no válida");
        return;
    }
    if (!writable(s, path, real)) return;
    Info info;
    bool exists = fs_info(real, &info);
    if (mode == PARCHE && (!exists || info.directory || from > info.size)) {
        reply(s, !exists || info.directory ? "550 Para escribir en un trozo el archivo ya debe existir"
                                           : "554 Esa posición pasa del final del archivo");
        return;
    }
    if (mode == ANADIR) offset = exists ? info.size : 0;
    File *file = fs_open_write(real, mode != SUBIR || resumed);
    if (!file) {
        reply(s, "550 No se pudo crear el archivo");
        return;
    }
    if (!take_buffers(s)) {
        fs_close(file);
        reply(s, "451 Sin memoria");
        return;
    }
    reply(s, "150 Listo para recibir");
    if (!(lanes > 1 ? connect_lanes(s, lanes) : connect_data(s))) {
        fs_close(file);
        return;
    }
    /* Con carriles, el primer bloque llega por el 0, el segundo por el 1... y se da la vuelta. Se leen en ese orden, así
       que al disco siempre va seguido: si se corta, lo escrito es un principio completo, sin huecos. */
    unsigned turn = 0;
    uint32_t block_left = s->lane_block;
    uint64_t left = s->lane_bytes;
    /* Doble búfer: mientras el disco escribe uno, la red llena el otro. */
    unsigned current = 0;
    bool ok = true, pending = false, done = false;
    while (ok && !done) {
        uint32_t filled = 0;
        while (filled < s->chunk) {
            uint32_t want = s->chunk - filled;
            if (lanes > 1) {
                if (!left) { done = true; break; }
                if (want > block_left) want = block_left;
                if (want > left) want = (uint32_t)left;
            }
            int got = net_recv(lanes > 1 ? s->lanes[turn] : s->data, s->buffers[current] + filled, (int)want);
            if (got <= 0) { done = true; break; }
            filled += (uint32_t)got;
            if (lanes > 1) {
                left -= (uint32_t)got;
                block_left -= (uint32_t)got;
                if (!block_left) block_left = s->lane_block, turn = (turn + 1) % lanes;
            }
        }
        if (pending) {
            pending = false;
            if (fs_finish(file) < 0) { ok = false; break; }
        }
        if (filled) {
            ok = pending = fs_start_write(file, s->buffers[current], filled, offset);
            offset += filled;
            current ^= 1;
        }
    }
    if (pending && fs_finish(file) < 0) ok = false;
    const bool cut = lanes > 1 && left;
    if (ok && !cut && mode == SUBIR && !resumed) fs_truncate(file, offset);  /* lo que sobraba de antes se va */
    fs_close(file);
    close_data(s);
    reply(s, !ok ? "451 No se pudo escribir (¿disco lleno?)" : cut ? "426 Se cortó antes de llegar completo" : "226 Archivo recibido");
}

/* ------------------------------------------------------------------ sumas por trozos (V2.0) */

/* Para mandar solo lo que cambió: la consola lee su copia y da, por cada trozo, CRC32 y Adler-32 (8 bytes, el número
   más alto primero). BD Files calcula lo mismo con el archivo del móvil y sube solo los trozos distintos. */
static uint32_t crc_table[256];

static void crc_prepare(void)
{
    for (uint32_t n = 0; n < 256; ++n) {
        uint32_t c = n;
        for (unsigned k = 0; k < 8; ++k) c = c & 1 ? 0xEDB88320u ^ (c >> 1) : c >> 1;
        crc_table[n] = c;
    }
}

typedef struct {
    uint32_t crc, a, b, run;  /* run: bytes desde el último módulo de Adler */
} Sums;

static void sums_start(Sums *m) { m->crc = 0xFFFFFFFFu, m->a = 1, m->b = 0, m->run = 0; }

static void sums_add(Sums *m, const uint8_t *data, uint32_t bytes)
{
    uint32_t crc = m->crc, a = m->a, b = m->b, run = m->run;
    for (uint32_t i = 0; i < bytes; ++i) {
        crc = crc_table[(crc ^ data[i]) & 255] ^ (crc >> 8);
        a += data[i];
        b += a;
        if (++run == 5552) a %= 65521, b %= 65521, run = 0;  /* 5552: lo más que aguanta sin pasarse de 32 bits */
    }
    m->crc = crc, m->a = a, m->b = b, m->run = run;
}

static void sums_put(Sums *m, uint8_t *out)
{
    uint32_t crc = ~m->crc, adler = (m->b % 65521) << 16 | (m->a % 65521);
    for (unsigned i = 0; i < 4; ++i) out[i] = (uint8_t)(crc >> (24 - 8 * i)), out[4 + i] = (uint8_t)(adler >> (24 - 8 * i));
}

/* Lee un número y lo que sigue, saltando espacios. false si no hay número. */
static bool take_number(char **text, uint64_t *value)
{
    char *at = skip_spaces(*text);
    if (!parse_number(at, value)) return false;
    while (*at >= '0' && *at <= '9') ++at;
    *text = skip_spaces(at);
    return true;
}

/* SITE SUMAS <trozo> <primero> <cuántos (0 = hasta el final)> <ruta> */
static void send_sums(Session *s, char *argument)
{
    uint64_t piece, first, count;
    char path[PATH_BYTES], real[PATH_BYTES];
    if (!take_number(&argument, &piece) || !take_number(&argument, &first) || !take_number(&argument, &count) || !*argument) {
        reply(s, "501 Uso: SITE SUMAS <trozo> <primero> <cuántos> <ruta>");
        return;
    }
    if (piece < 4096 || piece > 16 * 1024 * 1024 || (piece & (piece - 1))) {
        reply(s, "501 El trozo debe ser potencia de 2 entre 4 KB y 16 MB");
        return;
    }
    uint64_t size = 0;
    File *file = resolve(s, argument, path) && real_path(path, real, 0) ? fs_open_read(real, &size) : 0;
    if (!file) {
        reply(s, "550 No se pudo abrir el archivo");
        return;
    }
    uint64_t offset = first * piece, end = count && first + count < (size + piece - 1) / piece ? (first + count) * piece : size;
    if (offset > size || !take_buffers(s)) {
        fs_close(file);
        reply(s, offset > size ? "554 Ese trozo pasa del final" : "451 Sin memoria");
        return;
    }
    reply(s, "150 Van las sumas");
    if (!connect_data(s)) {
        fs_close(file);
        return;
    }
    uint8_t out[2048];
    uint32_t used = 0;
    uint64_t in_piece = 0;
    Sums m;
    sums_start(&m);
    unsigned current = 0;
    bool ok = true, pending = offset < end;
    if (pending) ok = pending = fs_start_read(file, s->buffers[0], s->chunk, offset);
    while (ok && pending) {
        int64_t got = fs_finish(file);
        pending = false;
        if (got <= 0) { ok = false; break; }
        if ((uint64_t)got > end - offset) got = (int64_t)(end - offset);
        uint64_t next = offset + (uint64_t)got;
        if (next < end) pending = ok = fs_start_read(file, s->buffers[current ^ 1], s->chunk, next);
        const uint8_t *data = s->buffers[current];
        uint32_t left = (uint32_t)got;
        while (ok && left) {
            uint32_t take = piece - in_piece < left ? (uint32_t)(piece - in_piece) : left;
            sums_add(&m, data, take);
            data += take, left -= take, in_piece += take;
            if (in_piece == piece || (offset + (uint64_t)got - left) == end) {
                sums_put(&m, out + used);
                used += 8, in_piece = 0;
                sums_start(&m);
                if (used == sizeof out) ok = send_all(s->data, out, used), used = 0;
            }
        }
        offset = next;
        current ^= 1;
    }
    if (pending) fs_finish(file);
    fs_close(file);
    if (ok && used) ok = send_all(s->data, out, used);
    close_data(s);
    reply(s, ok && offset >= end ? "226 Sumas enviadas" : "426 Se cortó al leer o al enviar");
}

/* ------------------------------------------------------------------ copiar y mover dentro de la consola (V2.2) */

/* SITE DE <origen> y luego SITE COPIA <destino> o SITE MUEVE <destino>: la consola copia o mueve sola, de cualquier
   unidad a cualquier otra o dentro de la misma, sin pasar nada por la red. <destino> es la ruta completa que va a tener
   (no la carpeta donde se pone). Si ya existe, un archivo se reemplaza y una carpeta se junta con la nueva.
   - Cada archivo se escribe con un nombre provisional («~copia360-N.tmp») y solo al final toma el suyo: uno a medias
     nunca parece bueno, y lo que se reemplaza sigue entero hasta ese momento.
   - Mover dentro de la misma unidad es renombrar (al instante). Entre unidades se copia y el original de cada archivo
     se borra solo cuando su copia quedó completa (y comprobada, si está prendido).
   - Antes de empezar mide todo y revisa que quepa. Si algo falla, para ahí y dice en cuál.
   - Responde «150», después «110 hechos total archivos_hechos archivos nombre» cada segundo, y al final 250 o el error.
     ABOR o cerrar la conexión lo cancela: lo que iba a medias se borra.
   SITE COMPROBAR SI|NO: releer cada copia y compararla con el original (CRC32). Viene prendido. */

enum { MAX_DEPTH = 40, REPORT_EVERY = 10000000 /* 1 s, en unidades de 100 ns */, CLUSTER = 64 * 1024 };

typedef struct {
    Session *s;
    bool move, check, same_drive, measuring, aborted, gone;
    unsigned src_drive, dst_drive, depth, temp_number, kept;
    uint64_t total, done, needed, freed, biggest_replaced, last_report;
    uint64_t files, files_done;
    const char *error;
    char where[PATH_BYTES];
    char src[PATH_BYTES], dst[PATH_BYTES], real_src[PATH_BYTES], real_dst[PATH_BYTES], temp[PATH_BYTES];
} Copy;

static uint32_t crc_update(uint32_t crc, const uint8_t *data, uint32_t bytes)
{
    for (uint32_t i = 0; i < bytes; ++i) crc = crc_table[(crc ^ data[i]) & 255] ^ (crc >> 8);
    return crc;
}

static bool copy_fail(Copy *c, const char *why)
{
    if (!c->error) {
        c->error = why;
        copy_text(c->where, c->src, sizeof c->where);
    }
    return false;
}

/* a es b o está dentro de b (sin distinguir mayúsculas, como FATX). */
static bool same_or_inside(const char *a, const char *b)
{
    while (*b && lower(*a) == lower(*b)) ++a, ++b;
    return !*b && (!*a || *a == '/');
}

/* ¿Pidieron cancelar? Mira, sin esperar, si llegó ABOR o si se cerró la conexión. Lo demás que llegue se guarda. */
static bool copy_cancelled(Copy *c)
{
    if (c->aborted || c->gone) return true;
    Session *s = c->s;
    while (net_readable(s->control, 0)) {
        if (s->input_used >= sizeof s->input - 1) s->input_used = 0;
        int got = net_recv(s->control, s->input + s->input_used, (int)(sizeof s->input - 1 - s->input_used));
        if (got <= 0) {
            c->gone = true;
            return true;
        }
        s->input_used += (unsigned)got;
        for (unsigned i = 0; i + 4 <= s->input_used; ++i) {
            bool line_start = i == 0 || s->input[i - 1] == '\n' || (uint8_t)s->input[i - 1] >= 0x80;  /* Telnet IP */
            if (line_start && lower(s->input[i]) == 'a' && lower(s->input[i + 1]) == 'b' &&
                lower(s->input[i + 2]) == 'o' && lower(s->input[i + 3]) == 'r') {
                s->input_used = 0;
                c->aborted = true;
                return true;
            }
        }
    }
    return false;
}

static void copy_progress(Copy *c, bool force)
{
    uint64_t now = clock_now();
    if (c->gone || (!force && now - c->last_report < REPORT_EVERY)) return;
    c->last_report = now;
    char line[PATH_BYTES + 128];
    Builder b = {line, 0, sizeof line - 2};
    uint64_t total = c->total > c->done ? c->total : c->done, files = c->files > c->files_done ? c->files : c->files_done;
    add(&b, "110 ");
    add_number(&b, c->measuring ? 0 : c->done, 1);
    add_char(&b, ' ');
    add_number(&b, total, 1);
    add_char(&b, ' ');
    add_number(&b, c->measuring ? 0 : c->files_done, 1);
    add_char(&b, ' ');
    add_number(&b, files, 1);
    add_char(&b, ' ');
    add(&b, base_name(c->src));
    line[b.used++] = '\r';
    line[b.used++] = '\n';
    if (!send_all(c->s->control, line, b.used)) c->gone = true;
}

/* Lee el archivo ya escrito y saca su CRC32, para compararlo con el del original. */
static bool copy_reread(Copy *c, const char *real, uint64_t size, uint32_t *crc_out)
{
    Session *s = c->s;
    uint64_t length = 0, at = 0;
    File *f = fs_open_read(real, &length);
    if (!f) return false;
    uint32_t crc = 0xFFFFFFFFu;
    bool ok = length == size;
    while (ok && at < size) {
        if (!fs_start_read(f, s->buffers[0], s->chunk, at)) { ok = false; break; }
        int64_t got = fs_finish(f);
        if (got <= 0) { ok = false; break; }
        crc = crc_update(crc, s->buffers[0], (uint32_t)got);
        at += (uint64_t)got;
        copy_progress(c, false);
        if (copy_cancelled(c)) ok = false;
    }
    fs_close(f);
    *crc_out = ~crc;
    return ok && at == size;
}

/* Copia (o mueve) el archivo c->src a c->dst, con las rutas de la plataforma ya puestas en real_src y real_dst. */
__attribute__((noinline)) static bool copy_file(Copy *c, uint64_t size)
{
    Session *s = c->s;
    Info there;
    bool exists = fs_info(c->real_dst, &there);
    if (exists && there.directory) return copy_fail(c, "En el destino hay una carpeta con ese nombre");
    if (c->measuring) {
        c->total += size;
        ++c->files;
        if (!(c->move && c->same_drive)) {
            c->needed += (size + CLUSTER - 1) / CLUSTER * CLUSTER;
            if (exists) {
                c->freed += there.size;
                if (there.size > c->biggest_replaced) c->biggest_replaced = there.size;
            }
        }
        return true;
    }
    if (c->move && c->same_drive && fs_rename(c->real_src, c->real_dst)) {
        c->done += size;
        ++c->files_done;
        copy_progress(c, false);
        return true;
    }

    /* Nombre provisional, en la misma carpeta del destino. */
    char temp_ftp[PATH_BYTES];
    copy_text(temp_ftp, c->dst, sizeof temp_ftp);
    unsigned cut = 0;
    for (unsigned i = 0; temp_ftp[i]; ++i)
        if (temp_ftp[i] == '/') cut = i;
    bool named = false;
    for (unsigned tries = 0; tries < 50 && !named; ++tries) {
        Builder b = {temp_ftp + cut, 0, sizeof temp_ftp - cut};
        add(&b, "/~copia360-");
        add_number(&b, (uint64_t)(((uintptr_t)s >> 4) & 0xFFFF) * 1000 + (c->temp_number++ % 1000), 1);
        add(&b, ".tmp");
        Info info;
        named = b.used + 1 < b.capacity && real_path(temp_ftp, c->temp, 0) && !fs_info(c->temp, &info);
    }
    if (!named) return copy_fail(c, "No se pudo armar el nombre provisional");

    uint64_t length = 0;
    File *in = fs_open_read(c->real_src, &length);
    if (!in) return copy_fail(c, "No se pudo abrir el original");
    File *out = fs_open_write(c->temp, false);
    if (!out) {
        fs_close(in);
        return copy_fail(c, "No se pudo crear el archivo en el destino");
    }
    size = length;
    const char *why = 0;
    /* Doble búfer: mientras el destino escribe uno, el origen ya llena el otro. */
    uint64_t at = 0;
    uint32_t crc = 0xFFFFFFFFu, writing = 0;
    unsigned current = 0;
    bool reading = size > 0 && fs_start_read(in, s->buffers[0], s->chunk, 0);
    if (size > 0 && !reading) why = "No se pudo leer el original";
    while (!why && reading) {
        int64_t got = fs_finish(in);
        reading = false;
        if (got <= 0) { why = "No se pudo leer el original"; break; }
        if (writing) {
            bool short_write = fs_finish(out) != (int64_t)writing;
            writing = 0;
            if (short_write) { why = "No se pudo escribir en el destino (¿se llenó?)"; break; }
        }
        if (!fs_start_write(out, s->buffers[current], (uint32_t)got, at)) {
            why = "No se pudo escribir en el destino (¿se llenó?)";
            break;
        }
        writing = (uint32_t)got;
        if (c->check) crc = crc_update(crc, s->buffers[current], (uint32_t)got);  /* mientras el disco escribe */
        at += (uint64_t)got;
        c->done += (uint64_t)got;
        if (at < size && !(reading = fs_start_read(in, s->buffers[current ^ 1], s->chunk, at))) {
            why = "No se pudo leer el original";
            break;
        }
        current ^= 1;
        copy_progress(c, false);
        if (copy_cancelled(c)) why = "Cancelado";
    }
    if (reading) fs_finish(in);  /* que el disco no escriba en un búfer que ya no se usa */
    if (writing) {
        int64_t put = fs_finish(out);
        if (put != (int64_t)writing && !why) why = "No se pudo escribir en el destino (¿se llenó?)";
    }
    fs_close(in);
    fs_close(out);
    Info made;
    if (!why && (at != size || !fs_info(c->temp, &made) || made.size != size)) why = "La copia no quedó del tamaño del original";
    uint32_t again;
    if (!why && c->check) {
        if (!copy_reread(c, c->temp, size, &again)) why = copy_cancelled(c) ? "Cancelado" : "No se pudo releer la copia";
        else if (again != ~crc) why = "La copia salió distinta al original (se borró)";
    }
    if (why) {
        fs_remove(c->temp, false);
        return copy_fail(c, why);
    }
    if (!fs_rename(c->temp, c->real_dst)) {
        /* Por si la unidad no reemplaza al renombrar: se borra el viejo justo antes. */
        if (!exists || !fs_remove(c->real_dst, false) || !fs_rename(c->temp, c->real_dst)) {
            copy_text(c->where, temp_ftp, sizeof c->where);
            c->error = "Pasó completo, pero quedó con el nombre provisional";
            return false;
        }
    }
    if (c->move && !fs_remove(c->real_src, false)) ++c->kept;
    ++c->files_done;
    copy_progress(c, false);
    return true;
}

/* Copia (o mueve, o mide) c->src en c->dst. info: lo que es c->src. */
static bool copy_tree(Copy *c, const Info *info)
{
    if (!real_path(c->src, c->real_src, 0) || !real_path(c->dst, c->real_dst, 0)) return copy_fail(c, "Ruta muy larga");
    if (copy_cancelled(c)) return copy_fail(c, "Cancelado");
    copy_progress(c, false);
    if (!info->directory) return copy_file(c, info->size);
    Info there;
    bool exists = fs_info(c->real_dst, &there);
    if (exists && !there.directory) return copy_fail(c, "En el destino hay un archivo con ese nombre");
    if (c->move && c->same_drive && !exists) {
        if (c->measuring) return true;  /* se va a renombrar de un golpe */
        if (fs_rename(c->real_src, c->real_dst)) return true;
    }
    if (c->depth >= MAX_DEPTH) return copy_fail(c, "Demasiadas carpetas una dentro de otra");
    if (!c->measuring && !exists && !fs_make_directory(c->real_dst))
        return copy_fail(c, "No se pudo crear la carpeta en el destino");
    Directory *d = fs_open_directory(c->real_src);
    if (!d) return copy_fail(c, "No se pudo leer la carpeta");
    ++c->depth;
    unsigned ls = text_length(c->src), ld = text_length(c->dst);
    bool all = true;
    Info child;
    while (all) {
        if (ls + 3 >= PATH_BYTES) { all = copy_fail(c, "Ruta muy larga"); break; }
        c->src[ls] = '/';
        bool more = fs_next(d, c->src + ls + 1, PATH_BYTES - ls - 1, &child);
        unsigned n = more ? text_length(c->src + ls + 1) : 0;
        if (more && (ls + n + 3 >= PATH_BYTES || ld + n + 3 >= PATH_BYTES)) all = copy_fail(c, "Ruta muy larga");
        if (!more || !all) { c->src[ls] = 0; break; }
        c->dst[ld] = '/';
        copy_text(c->dst + ld + 1, c->src + ls + 1, PATH_BYTES - ld - 1);
        all = copy_tree(c, &child);
        c->src[ls] = 0;
        c->dst[ld] = 0;
    }
    fs_close_directory(d);
    --c->depth;
    /* La carpeta original se borra solo si quedó vacía (si algún original no se dejó borrar, se queda). */
    if (all && c->move && !c->measuring && real_path(c->src, c->real_src, 0) && !fs_remove(c->real_src, true)) ++c->kept;
    return all;
}

/* «451 <qué pasó> (<en cuál>)» */
static void copy_reply(Session *s, const char *code, const char *why, const char *where)
{
    char line[PATH_BYTES * 2 + 160];
    Builder b = {line, 0, sizeof line - 2};
    add(&b, code);
    add(&b, why);
    if (*where) {
        add(&b, " (");
        add(&b, where);
        add(&b, ")");
    }
    line[b.used++] = '\r';
    line[b.used++] = '\n';
    send_all(s->control, line, b.used);
}

static void add_size(Builder *b, uint64_t bytes)
{
    uint64_t mb = (bytes + (1 << 20) - 1) >> 20;
    add_number(b, mb, 1);
    add(b, " MB");
}

static void copy_inside(Session *s, char *argument, bool move)
{
    if (!s->has_copy) { reply(s, "503 Primero SITE DE <origen>"); return; }
    s->has_copy = false;
    Copy *c = memory_take(sizeof *c);
    if (!c) { reply(s, "451 Sin memoria"); return; }
    for (unsigned i = 0; i < sizeof *c; ++i) ((uint8_t *)c)[i] = 0;
    c->s = s;
    c->move = move;
    c->check = !s->no_check;
    copy_text(c->src, s->copy_from, sizeof c->src);
    const char *rest;
    Info info;
    char parent[PATH_BYTES], line[256];
    Builder b = {line, 0, sizeof line};
    if (!*argument || !resolve(s, argument, c->dst)) { reply(s, "553 Ruta de destino no válida"); goto done; }
    if (!writable(s, c->dst, c->real_dst)) goto done;
    split(c->dst, &c->dst_drive, &rest);
    if (split(c->src, &c->src_drive, &rest) != 1 || !drive_present(c->src_drive)) {
        reply(s, "550 No existe el origen");
        goto done;
    }
    if (!*rest) {
        if (move) { reply(s, "550 No se puede mover una unidad entera (cópiala)"); goto done; }
        info.directory = true;
        info.size = 0;
    } else if (!real_path(c->src, c->real_src, 0) || !fs_info(c->real_src, &info)) {
        reply(s, "550 No existe el origen");
        goto done;
    }
    if (move && (ftp_config.read_only || drive_read_only(c->src_drive))) {
        reply(s, "550 El origen es de solo lectura: se puede copiar, no mover");
        goto done;
    }
    c->same_drive = c->src_drive == c->dst_drive;
    if (c->same_drive && (same_or_inside(c->dst, c->src) || same_or_inside(c->src, c->dst))) {
        reply(s, "553 No se puede copiar ni mover algo adentro de sí mismo");
        goto done;
    }
    copy_text(parent, c->dst, sizeof parent);
    for (unsigned i = text_length(parent); i > 1; --i)
        if (parent[i - 1] == '/') { parent[i - 1] = 0; break; }  /* el destino nunca es una unidad: queda «/Hdd1»... */
    if (!is_folder(parent)) { reply(s, "550 No existe la carpeta de destino"); goto done; }
    if (!take_buffers(s)) { reply(s, "451 Sin memoria"); goto done; }

    reply(s, move ? "150 Moviendo dentro de la consola (primero se mide)" : "150 Copiando dentro de la consola (primero se mide)");
    c->last_report = clock_now();
    c->measuring = true;
    bool ok = copy_tree(c, &info);
    c->measuring = false;
    if (ok) {
        uint64_t free_bytes, need = c->needed > c->freed ? c->needed - c->freed : 0;
        need += c->biggest_replaced;  /* el que se reemplaza sigue ahí mientras se copia el nuevo */
        if (need && fs_free_space(c->dst_drive, &free_bytes) && need > free_bytes) {
            add(&b, "552 No cabe: hacen falta ");
            add_size(&b, need);
            add(&b, " y en ");
            add(&b, drive_name(c->dst_drive));
            add(&b, " quedan ");
            add_size(&b, free_bytes);
            reply(s, line);
            goto done;
        }
        copy_progress(c, true);
        ok = copy_tree(c, &info);
    }
    b.used = 0;
    if (c->gone) {
        add(&b, "Copia dentro de la consola: se cerró la conexión, se canceló");
        log_line(line);
        goto done;
    }
    if (c->aborted) {
        reply(s, "426 Cancelado: lo que iba a medias se borró");
        reply(s, "226 Ok");
        goto done;
    }
    if (!ok) {
        copy_reply(s, "451 ", c->error ? c->error : "No se pudo", c->where);
        goto done;
    }
    add(&b, move ? "250 Movido: " : "250 Copiado: ");
    add_number(&b, c->files_done, 1);
    add(&b, c->files_done == 1 ? " archivo, " : " archivos, ");
    add_size(&b, c->done);
    if (c->check && !(move && c->same_drive)) add(&b, ", comprobado");
    if (c->kept) {
        add(&b, "; ");
        add_number(&b, c->kept, 1);
        add(&b, " originales no se dejaron borrar");
    }
    reply(s, line);
done:
    memory_give(c, sizeof *c);
}

/* SITE ESCRIBIR <desde> <ruta>  y  SITE CORTAR <tamaño> <ruta> */
static void site(Session *s, char *argument)
{
    char *what = skip_spaces(argument), *rest = what;
    while (*rest && *rest != ' ') ++rest;
    if (*rest) *rest++ = 0;
    if (same_text(what, "SUMAS")) { send_sums(s, rest); return; }
    if (same_text(what, "ESCRIBIR")) {
        uint64_t from;
        if (!take_number(&rest, &from) || !*rest) { reply(s, "501 Uso: SITE ESCRIBIR <desde> <ruta>"); return; }
        receive_file(s, rest, PARCHE, from);
        return;
    }
    if (same_text(what, "CARRILES")) {
        uint64_t count, block, bytes;
        s->lanes_wanted = 0;
        if (!take_number(&rest, &count) || !take_number(&rest, &block) || !take_number(&rest, &bytes) || !count ||
            count > MAX_LANES || block < 4096 || block > 1024 * 1024 || (block & (block - 1)) || (count > 1 && !bytes)) {
            reply(s, "501 Uso: SITE CARRILES <1 a 8> <bloque> <bytes que van>");
            return;
        }
        if (count > 1) {
            s->lanes_wanted = (unsigned)count;
            s->lane_block = (uint32_t)block;
            s->lane_bytes = bytes;
        }
        reply(s, "200 Carriles listos");
        return;
    }
    if (same_text(what, "CORTAR")) {
        uint64_t size;
        char path[PATH_BYTES], real[PATH_BYTES];
        Info info;
        if (!take_number(&rest, &size) || !*rest) { reply(s, "501 Uso: SITE CORTAR <tamaño> <ruta>"); return; }
        if (!resolve(s, rest, path)) { reply(s, "553 Ruta no válida"); return; }
        if (!writable(s, path, real)) return;
        if (!fs_info(real, &info) || info.directory) { reply(s, "550 No existe"); return; }
        File *file = fs_open_write(real, true);
        bool ok = file && fs_truncate(file, size);
        if (file) fs_close(file);
        reply(s, ok ? "200 Tamaño cambiado" : "550 No se pudo cambiar el tamaño");
        return;
    }
    if (same_text(what, "DE")) {
        char path[PATH_BYTES], real[PATH_BYTES];
        const char *inside;
        unsigned drive;
        Info info;
        s->has_copy = false;
        if (!*rest || !resolve(s, rest, path) || split(path, &drive, &inside) != 1 || !drive_present(drive) ||
            (*inside && (!real_path(path, real, 0) || !fs_info(real, &info)))) {
            reply(s, "550 No existe");
            return;
        }
        copy_text(s->copy_from, path, sizeof s->copy_from);
        s->has_copy = true;
        reply(s, "350 ¿Y a dónde? (SITE COPIA o SITE MUEVE <destino>)");
        return;
    }
    if (same_text(what, "COPIA")) { copy_inside(s, rest, false); return; }
    if (same_text(what, "MUEVE")) { copy_inside(s, rest, true); return; }
    if (same_text(what, "COMPROBAR")) {
        if (same_text(rest, "SI") || same_text(rest, "SÍ")) s->no_check = false;
        else if (same_text(rest, "NO")) s->no_check = true;
        else { reply(s, "501 Uso: SITE COMPROBAR SI|NO"); return; }
        reply(s, s->no_check ? "200 Las copias no se releen" : "200 Cada copia se relee y se compara");
        return;
    }
    if (same_text(what, "HELP") || !*what) {
        reply(s, "214-Órdenes SITE de FTP 360:\r\n SUMAS <trozo> <primero> <cuántos> <ruta>\r\n"
                 " ESCRIBIR <desde> <ruta>\r\n CORTAR <tamaño> <ruta>\r\n"
                 " DE <origen>, y luego COPIA <destino> o MUEVE <destino> (dentro de la consola)\r\n"
                 " COMPROBAR SI|NO\r\n CARRILES <cuántos> <bloque> <bytes>: la siguiente subida va por varias conexiones\r\n214 Fin");
        return;
    }
    reply(s, "504 No conozco ese SITE");
}

/* ------------------------------------------------------------------ órdenes */

static void command(Session *s, char *line, bool *quit)
{
    char *argument = line;
    while (*argument && *argument != ' ') ++argument;
    if (*argument) *argument++ = 0;
    const char *verb = line;
    char path[PATH_BYTES], real[PATH_BYTES], other[PATH_BYTES];

    if (same_text(verb, "QUIT")) { reply(s, "221 Chao"); *quit = true; return; }
    if (same_text(verb, "USER")) {
        s->user_given = same_text(argument, ftp_config.user);
        s->logged_in = false;
        reply(s, "331 Ahora la contraseña");
        return;
    }
    if (same_text(verb, "PASS")) {
        unsigned i = 0;
        bool equal = s->user_given;
        while (equal && (argument[i] || ftp_config.password[i])) equal = argument[i] == ftp_config.password[i], ++i;
        if (equal) {
            s->logged_in = true;
            reply(s, "230 Adentro");
            return;
        }
        thread_sleep(1000);
        reply(s, "530 Usuario o contraseña incorrectos");
        if (++s->failed_logins >= MAX_FAILED_LOGINS) *quit = true;
        return;
    }
    if (same_text(verb, "SYST")) { reply(s, "215 UNIX Type: L8"); return; }
    if (same_text(verb, "FEAT")) {
        reply(s, "211-Extras:\r\n UTF8\r\n SIZE\r\n MDTM\r\n REST STREAM\r\n EPSV\r\n PASV\r\n"
                 " MLST type*;size*;modify*;\r\n SITE SUMAS ESCRIBIR CORTAR DE COPIA MUEVE COMPROBAR CARRILES\r\n211 Fin");
        return;
    }
    if (same_text(verb, "OPTS") || same_text(verb, "CLNT") || same_text(verb, "NOOP")) { reply(s, "200 Ok"); return; }
    if (same_text(verb, "AUTH") || same_text(verb, "PBSZ") || same_text(verb, "PROT")) {
        reply(s, "502 Sin cifrado");
        return;
    }
    if (!s->logged_in) { reply(s, "530 Primero inicia sesión"); return; }

    if (same_text(verb, "PWD") || same_text(verb, "XPWD")) { reply_with(s, "257 \"", s->cwd, "\""); return; }
    if (same_text(verb, "CWD") || same_text(verb, "XCWD") || same_text(verb, "CDUP") || same_text(verb, "XCUP")) {
        const char *target = same_text(verb, "CDUP") || same_text(verb, "XCUP") ? ".." : argument;
        if (resolve(s, target, path) && is_folder(path)) {
            copy_text(s->cwd, path, sizeof s->cwd);
            reply(s, "250 Ok");
        } else reply(s, "550 No existe esa carpeta");
        return;
    }
    if (same_text(verb, "TYPE") || same_text(verb, "MODE") || same_text(verb, "STRU")) { reply(s, "200 Ok"); return; }
    if (same_text(verb, "ALLO")) { reply(s, "202 No hace falta"); return; }
    if (same_text(verb, "REST")) {
        uint64_t at;
        if (!parse_number(argument, &at)) { reply(s, "501 Número no válido"); return; }
        s->restart_at = at;
        reply(s, "350 Seguimos desde ahí");
        return;
    }
    if (same_text(verb, "PASV") || same_text(verb, "EPSV")) {
        uint16_t port;
        uint32_t ip;
        if (!net_local_ip(s->control, &ip) || !open_passive(s, &port)) {
            reply(s, "425 No hay puerto libre");
            return;
        }
        char line_out[96];
        Builder b = {line_out, 0, sizeof line_out};
        if (same_text(verb, "EPSV")) {
            add(&b, "229 Modo pasivo (|||");
            add_number(&b, port, 1);
            add(&b, "|)");
        } else {
            add(&b, "227 Modo pasivo (");
            for (int shift = 24; shift >= 0; shift -= 8) {
                add_number(&b, (ip >> shift) & 255, 1);
                add_char(&b, ',');
            }
            add_number(&b, port >> 8, 1);
            add_char(&b, ',');
            add_number(&b, port & 255, 1);
            add_char(&b, ')');
        }
        reply(s, line_out);
        return;
    }
    if (same_text(verb, "PORT")) {
        uint64_t parts[6];
        const char *at = argument;
        for (unsigned i = 0; i < 6; ++i) {
            if (!parse_number(at, &parts[i]) || parts[i] > 255) { reply(s, "501 PORT no válido"); return; }
            while (*at >= '0' && *at <= '9') ++at;
            if (*at == ',') ++at;
        }
        close_data(s);
        s->active_mode = true;
        s->active_ip = (uint32_t)(parts[0] << 24 | parts[1] << 16 | parts[2] << 8 | parts[3]);
        s->active_port = (uint16_t)(parts[4] << 8 | parts[5]);
        reply(s, "200 Ok");
        return;
    }
    /* Los carriles son para la subida que sigue: si llega otra transferencia, ya no valen. */
    if (same_text(verb, "LIST") || same_text(verb, "NLST") || same_text(verb, "MLSD") || same_text(verb, "RETR"))
        s->lanes_wanted = 0;
    if (same_text(verb, "LIST")) { send_listing(s, argument, 0); return; }
    if (same_text(verb, "NLST")) { send_listing(s, argument, 1); return; }
    if (same_text(verb, "MLSD")) { send_listing(s, argument, 2); return; }
    if (same_text(verb, "RETR")) { send_file(s, argument); return; }
    if (same_text(verb, "STOR")) { receive_file(s, argument, SUBIR, 0); return; }
    if (same_text(verb, "APPE")) { receive_file(s, argument, ANADIR, 0); return; }
    if (same_text(verb, "SITE")) { site(s, argument); return; }
    if (same_text(verb, "SIZE") || same_text(verb, "MDTM") || same_text(verb, "MLST")) {
        Info info;
        bool found = resolve(s, argument, path) && real_path(path, real, 0) && fs_info(real, &info);
        if (!found && resolve(s, argument, path) && capture_kind(path) && (info.size = capture_size(capture_kind(path)))) {
            found = true;
            info.directory = false;
            info.modified = clock_now();
        }
        if (!found && resolve(s, argument, path) && is_folder(path)) {
            found = true;
            info.directory = true;
            info.size = 0;
            info.modified = clock_now();
        }
        if (!found || (same_text(verb, "SIZE") && info.directory)) { reply(s, "550 No existe"); return; }
        if (same_text(verb, "SIZE")) { reply_number(s, "213 ", info.size); return; }
        char line_out[PATH_BYTES + 128];
        Builder b = {line_out, 0, sizeof line_out};
        if (same_text(verb, "MDTM")) {
            add(&b, "213 ");
            add_date_compact(&b, info.modified);
            reply(s, line_out);
        } else {
            add(&b, "250-Datos\r\n ");
            add_list_line(&b, path, &info, clock_now(), true);
            add(&b, "250 Fin");
            reply(s, line_out);
        }
        return;
    }
    if (same_text(verb, "DELE")) {
        if (resolve(s, argument, path) && writable(s, path, real))
            reply(s, fs_remove(real, false) ? "250 Borrado" : "550 No se pudo borrar");
        else if (!*argument) reply(s, "501 Falta el nombre");
        return;
    }
    if (same_text(verb, "MKD") || same_text(verb, "XMKD")) {
        if (resolve(s, argument, path) && writable(s, path, real)) {
            if (fs_make_directory(real)) reply_with(s, "257 \"", path, "\" creada");
            else reply(s, "550 No se pudo crear");
        }
        return;
    }
    if (same_text(verb, "RMD") || same_text(verb, "XRMD")) {
        if (resolve(s, argument, path) && writable(s, path, real))
            reply(s, fs_remove(real, true) ? "250 Carpeta borrada" : "550 No se pudo borrar (¿está vacía?)");
        return;
    }
    if (same_text(verb, "RNFR")) {
        Info info;
        if (resolve(s, argument, path) && writable(s, path, real)) {
            if (!fs_info(real, &info)) { reply(s, "550 No existe"); return; }
            copy_text(s->rename_from, path, sizeof s->rename_from);
            s->has_rename = true;
            reply(s, "350 ¿Y el nombre nuevo?");
        }
        return;
    }
    if (same_text(verb, "RNTO")) {
        if (!s->has_rename) { reply(s, "503 Primero RNFR"); return; }
        s->has_rename = false;
        if (resolve(s, argument, path) && writable(s, path, real) && writable(s, s->rename_from, other))
            reply(s, fs_rename(other, real) ? "250 Renombrado" : "550 No se pudo renombrar");
        return;
    }
    if (same_text(verb, "ABOR")) { close_data(s); reply(s, "226 Ok"); return; }
    if (same_text(verb, "HELP")) { reply(s, "214 FTP 360"); return; }
    reply(s, "502 No entiendo esa orden");
}

/* ------------------------------------------------------------------ sesiones */

static void session_run(void *context)
{
    Session *s = context;
    reply(s, "220 FTP 360 listo");
    net_idle_timeout(s->control, IDLE_MS);
    bool quit = false;
    while (!quit) {
        /* Una línea completa (hasta CRLF) del canal de control. */
        char *end = 0;
        for (unsigned i = 0; i < s->input_used; ++i)
            if (s->input[i] == '\n') { end = s->input + i; break; }
        if (!end) {
            if (s->input_used >= sizeof s->input - 1) s->input_used = 0;  /* línea absurda: se descarta */
            int got = net_recv(s->control, s->input + s->input_used, (int)(sizeof s->input - 1 - s->input_used));
            if (got <= 0) break;
            s->input_used += (unsigned)got;
            continue;
        }
        *end = 0;
        char line[LINE_BYTES];
        copy_text(line, s->input, sizeof line);
        unsigned consumed = (unsigned)(end - s->input) + 1;
        for (unsigned i = consumed; i < s->input_used; ++i) s->input[i - consumed] = s->input[i];
        s->input_used -= consumed;
        trim_end(line);
        if (*line) command(s, line, &quit);
    }
    close_data(s);
    net_close(s->control);
    give_buffers(s);
    memory_give(s, sizeof *s);
    lock_take(sessions_lock);
    --sessions_open;
    lock_give(sessions_lock);
}

void ftp_serve(void)
{
    sessions_lock = lock_new();
    capture_lock = lock_new();
    crc_prepare();
    char line[96];
    while (!net_start()) thread_sleep(3000);  /* al arrancar la consola la red tarda */
    for (;;) {
        Socket listener = net_listen(ftp_config.port, 8);
        if (listener == NO_SOCKET) {
            thread_sleep(5000);
            continue;
        }
        Builder b = {line, 0, sizeof line};
        add(&b, "FTP 360 escuchando en el puerto ");
        add_number(&b, ftp_config.port, 1);
        add(&b, ftp_config.read_only ? " (solo lectura)" : "");
        log_line(line);
        unsigned failures = 0;
        while (failures < 20) {
            uint32_t peer;
            Socket control = net_accept(listener, &peer);
            if (control == NO_SOCKET) {
                ++failures;
                thread_sleep(500);
                continue;
            }
            failures = 0;
            lock_take(sessions_lock);
            bool room = sessions_open < MAX_SESSIONS;
            if (room) ++sessions_open;
            lock_give(sessions_lock);
            Session *s = room ? memory_take(sizeof *s) : 0;
            if (!s) {
                static const char busy[] = "421 Demasiadas conexiones\r\n";
                send_all(control, busy, sizeof busy - 1);
                net_close(control);
                if (room) { lock_take(sessions_lock); --sessions_open; lock_give(sessions_lock); }
                continue;
            }
            for (unsigned i = 0; i < sizeof *s; ++i) ((uint8_t *)s)[i] = 0;
            s->control = control;
            s->passive = s->data = NO_SOCKET;
            for (unsigned i = 0; i < MAX_LANES; ++i) s->lanes[i] = NO_SOCKET;
            s->cwd[0] = '/';
            if (!thread_start(session_run, s)) {
                net_close(control);
                memory_give(s, sizeof *s);
                lock_take(sessions_lock);
                --sessions_open;
                lock_give(sessions_lock);
            }
        }
        /* Muchas fallas seguidas (la red se reinició): se vuelve a abrir el puerto. */
        net_close(listener);
        log_line("FTP 360: se reabre el puerto");
        thread_sleep(2000);
    }
}
