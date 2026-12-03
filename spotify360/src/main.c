#include <arpa/inet.h>
#include <errno.h>
#include <fcntl.h>
#include <poll.h>
#include <pthread.h>
#include <stdatomic.h>
#include <stdbool.h>
#include <stdio.h>
#include <string.h>
#include <sys/socket.h>
#include <sys/time.h>
#include <time.h>
#include <unistd.h>

#include "xsdk/gpu.h"
#include "xsdk/kernel.h"
#include "xsdk/present.h"
#include "xsdk/text.h"

#define QR_MAX 49
#define GREEN 0xFF1ED760u
#define WHITE 0xFFF5F7F5u
#define MUTED 0xFFABB9B1u
#define BACKGROUND 0xFF101714u

enum action { PAIR_NEW, PAIR_STATUS, PAIR_DELETE };
enum page { HOME, ACCOUNT };

static struct sockaddr_in bridge;
static struct {
    pthread_t thread;
    atomic_bool done;
    bool active;
    enum action action;
    char request[48];
    char response[QR_MAX * QR_MAX + 64];
} job;

static char key[33];
static char pixels[QR_MAX * QR_MAX + 1];
static unsigned qr_size;
static bool linked;
static const char *notice;
static time_t next_poll;

static void load_link(void)
{
    FILE *file = fopen("pairing.txt", "r");
    if (!file)
        return;
    if (fscanf(file, "%32[A-Za-z0-9_-]", key) != 1 || strlen(key) != 32)
        key[0] = '\0';
    fclose(file);
}

static bool save_link(void)
{
    FILE *file = fopen("pairing.txt", "w");
    if (!file)
        return false;
    const bool written = fputs(key, file) >= 0;
    return fclose(file) == 0 && written;
}

static bool read_config(void)
{
    char address[32];
    FILE *file = fopen("bridge.txt", "r");
    if (!file)
        return false;
    const bool read = fscanf(file, "%31s", address) == 1;
    fclose(file);
    bridge.sin_family = AF_INET;
    bridge.sin_port = htons(8766);
    if (!read || inet_pton(AF_INET, address, &bridge.sin_addr) != 1)
        return false;
    const uint32_t ip = ntohl(bridge.sin_addr.s_addr);
    return (ip >> 24) == 10 || (ip >> 20) == 0xAC1 || (ip >> 16) == 0xC0A8;
}

static bool connect_bridge(int fd)
{
    if (fcntl(fd, F_SETFL, O_NONBLOCK) < 0)
        return false;
    if (connect(fd, (const struct sockaddr *)&bridge, sizeof bridge) != 0) {
        if (errno != EINPROGRESS && errno != EWOULDBLOCK)
            return false;
        struct pollfd event = { .fd = fd, .events = POLLOUT };
        if (poll(&event, 1, 3000) <= 0 || !(event.revents & POLLOUT) ||
            (event.revents & (POLLERR | POLLHUP | POLLNVAL)))
            return false;
    }
    const struct timeval timeout = { .tv_sec = 3 };
    return fcntl(fd, F_SETFL, 0) == 0 &&
           setsockopt(fd, SOL_SOCKET, SO_SNDTIMEO, &timeout, sizeof timeout) == 0 &&
           setsockopt(fd, SOL_SOCKET, SO_RCVTIMEO, &timeout, sizeof timeout) == 0;
}

static void exchange(int fd)
{
    const size_t length = strlen(job.request);
    size_t sent = 0;
    while (sent < length) {
        const ssize_t count = send(fd, job.request + sent, length - sent, 0);
        if (count <= 0)
            return;
        sent += (size_t)count;
    }
    size_t received = 0;
    const time_t deadline = time(NULL) + 5;
    while (received < sizeof job.response - 1 && time(NULL) < deadline) {
        const ssize_t count = recv(fd, job.response + received, sizeof job.response - 1 - received, 0);
        if (count <= 0)
            break;
        char *end = memchr(job.response + received, '\n', (size_t)count);
        if (end) {
            *end = '\0';
            return;
        }
        received += (size_t)count;
    }
    job.response[0] = '\0';
}

static void *worker(void *unused)
{
    (void)unused;
    const int fd = socket(AF_INET, SOCK_STREAM, 0);
    if (fd >= 0) {
        if (connect_bridge(fd))
            exchange(fd);
        close(fd);
    }
    atomic_store(&job.done, true);
    return NULL;
}

static void submit(enum action action)
{
    job.action = action;
    job.response[0] = '\0';
    atomic_store(&job.done, false);
    if (action == PAIR_NEW)
        snprintf(job.request, sizeof job.request, "NEW\n");
    else
        snprintf(job.request, sizeof job.request, "%s %s\n", action == PAIR_STATUS ? "STATUS" : "DELETE", key);
    job.active = pthread_create(&job.thread, NULL, worker, NULL) == 0;
    if (!job.active)
        notice = "No se pudo iniciar la conexión.";
}

static bool read_qr(void)
{
    char token[33];
    unsigned size;
    int offset = 0;
    if (sscanf(job.response, "QR %32[A-Za-z0-9_-] %2u %n", token, &size, &offset) != 2 ||
        !offset || strlen(token) != 32 || size < 29 || size > QR_MAX ||
        strlen(job.response + offset) != size * size ||
        strspn(job.response + offset, "01") != size * size)
        return false;
    memcpy(key, token, sizeof key);
    memcpy(pixels, job.response + offset, size * size + 1);
    qr_size = size;
    return true;
}

static void update_pairing(void)
{
    if (job.active && atomic_load(&job.done)) {
        pthread_join(job.thread, NULL);
        job.active = false;
        const char *reply = job.response;
        notice = NULL;
        if (job.action == PAIR_NEW && read_qr()) {
            linked = false;
        } else if (job.action == PAIR_STATUS && !strcmp(reply, "LINKED")) {
            qr_size = 0;
            if (!linked && !save_link())
                notice = "La vinculación no se pudo guardar en el disco.";
            linked = true;
        } else if (job.action == PAIR_DELETE && !strcmp(reply, "OK")) {
            remove("pairing.txt");
            key[0] = '\0';
            qr_size = 0;
            linked = false;
        } else if (job.action == PAIR_STATUS && (!strcmp(reply, "WAIT") || !strcmp(reply, "CHECK"))) {
            if (!strcmp(reply, "CHECK"))
                notice = "Comprobando tu cuenta...";
        } else if (job.action == PAIR_STATUS && reply[0]) {
            remove("pairing.txt");
            key[0] = '\0';
            qr_size = 0;
            linked = false;
            notice = !strcmp(reply, "EXPIRED") ? "El código expiró."
                : "Spotify no autorizó la vinculación.";
        } else {
            notice = "No se pudo comunicar con el servicio.";
        }
        next_poll = time(NULL) + (linked ? 10 : 2);
    }
    if (key[0] && !job.active && time(NULL) >= next_poll) {
        next_poll = time(NULL) + 2;
        submit(PAIR_STATUS);
    }
}

static void draw_qr(void)
{
    const char *glyphs[] = { " ", "▄", "▀", "█" };
    const int x = 1170 - (int)qr_size * 10;
    for (unsigned y = 0; y < qr_size; y += 2) {
        char line[QR_MAX * 3 + 1];
        size_t used = 0;
        for (unsigned col = 0; col < qr_size; ++col) {
            const unsigned top = pixels[y * qr_size + col] == '0' ? 2 : 0;
            const unsigned bottom = y + 1 < qr_size && pixels[(y + 1) * qr_size + col] == '0' ? 1 : 0;
            const char *glyph = glyphs[top | bottom];
            const size_t length = strlen(glyph);
            memcpy(line + used, glyph, length);
            used += length;
        }
        line[used] = '\0';
        xsdk_text_draw(x, 120 + (int)y * 10, 1, WHITE, line);
    }
}

static void draw_ui(enum page page, bool configured)
{
    xsdk_text_draw(90, 75, 2, GREEN, "SALA 360");
    xsdk_text_draw(90, 178, 3, WHITE, page == HOME ? "Tu espacio musical" : "Cuenta de Spotify");
    if (page == HOME) {
        xsdk_text_draw(90, 275, 2, MUTED, linked ? "Cuenta vinculada" : "Vincula tu cuenta desde el celular.");
        xsdk_text_draw(90, 362, 2, GREEN, linked ? "[A] Gestionar cuenta" : "[A] Abrir vinculación");
    } else if (linked) {
        xsdk_text_draw(90, 275, 2, GREEN, "Cuenta vinculada");
        xsdk_text_draw(90, 360, 2, WHITE, "[X] Desvincular");
    } else if (qr_size) {
        xsdk_text_draw(90, 275, 2, WHITE, "Escanea el código");
        xsdk_text_draw(90, 335, 1, MUTED, "Abre la cámara de tu celular");
        xsdk_text_draw(90, 365, 1, MUTED, "y autoriza el acceso en Spotify.");
        xsdk_text_draw(90, 435, 1, GREEN, "[X] Cancelar código");
        draw_qr();
    } else if (!configured) {
        xsdk_text_draw(90, 275, 2, WHITE, "Falta configurar el servicio");
        xsdk_text_draw(90, 345, 1, MUTED, "Guarda la IP local en bridge.txt junto a este .xex.");
    } else if (key[0]) {
        xsdk_text_draw(90, 275, 2, WHITE, "Comprobando la vinculación...");
    } else {
        xsdk_text_draw(90, 275, 2, GREEN, job.active ? "Conectando..." : "[A] Generar código QR");
    }
    if (page == ACCOUNT && notice)
        xsdk_text_draw(90, 510, 1, MUTED, notice);
    xsdk_text_draw(90, 638, 1, MUTED, page == ACCOUNT ? "[B] Volver     [BACK] Salir" : "[BACK] Salir");
}

int main(void)
{
    const bool configured = read_config();
    if (configured)
        load_link();
    if (!NT_SUCCESS(xsdk_gpu_open()))
        return 1;
    uint32_t width = 0, height = 0;
    if (!NT_SUCCESS(xsdk_present_open(XSDK_DISPLAY_720P, 2, 1, &width, &height))) {
        xsdk_gpu_close();
        return 1;
    }
    if (!NT_SUCCESS(xsdk_text_open())) {
        xsdk_present_close();
        xsdk_gpu_close();
        return 1;
    }
    enum page page = HOME;
    uint16_t previous = 0;
    int result = 0;
    for (;;) {
        INPUT_STATE input = {0};
        XamInputGetState(0, 0, &input);
        const uint16_t held = input.gamepad.buttons;
        const uint16_t pressed = (uint16_t)(held & ~previous);
        previous = held;
        if (pressed & INPUT_GAMEPAD_BACK)
            break;
        update_pairing();
        if (pressed & INPUT_GAMEPAD_B) {
            page = HOME;
        } else if (pressed & INPUT_GAMEPAD_A) {
            if (page == HOME)
                page = ACCOUNT;
            else if (configured && !job.active && !key[0])
                submit(PAIR_NEW);
        } else if ((pressed & INPUT_GAMEPAD_X) && page == ACCOUNT && key[0] && !job.active) {
            submit(PAIR_DELETE);
        }
        uint32_t address;
        if (!NT_SUCCESS(xsdk_present_begin(&address, 5000))) {
            result = 1;
            break;
        }
        xsdk_gpu_set_target(width, height);
        draw_ui(page, configured);
        xsdk_gpu_resolve(address, width, height, BACKGROUND);
        xsdk_present_end();
    }
    if (job.active)
        pthread_join(job.thread, NULL);
    xsdk_text_close();
    xsdk_present_close();
    xsdk_gpu_close();
    return result;
}
