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
#define BACKGROUND 0xFF111614u
#define PANEL 0xFF1B2520u
#define FOCUS 0xFF263D31u
#define RED 0xFFFF737Cu

enum action { PAIR_NEW, PAIR_STATUS, PAIR_DELETE };
enum page { HOME, SEARCH, LIBRARY, PLAYER, SETTINGS, PAGE_COUNT };
enum setting { LINK, CONNECTION, CONTROLS, UNLINK, SETTING_COUNT };
enum view { MAIN, ACCOUNT, HELP_CONNECTION, HELP_CONTROLS, CONFIRM_UNLINK };

struct navigation {
    enum page page;
    enum view view;
    enum setting setting;
    bool in_content;
    bool confirm_yes;
};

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
            if (linked)
                notice = "Cuenta desvinculada.";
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
}

static void poll_pairing(void)
{
    if (key[0] && !job.active && time(NULL) >= next_poll) {
        next_poll = time(NULL) + 2;
        submit(PAIR_STATUS);
    }
}

static void draw_qr(void)
{
    const char *glyphs[] = { " ", "▄", "▀", "█" };
    const int x = 1200 - (int)qr_size * 10;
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
        xsdk_text_draw(x, 150 + (int)y * 10, 1, WHITE, line);
    }
}

static const char *const page_names[] = { "Inicio", "Buscar", "Biblioteca", "Reproducción", "Ajustes" };

/* The SDK's full-block glyph provides solid 10 x 20 pixel cells. */
static void panel(int x, int y, unsigned columns, unsigned rows, uint32_t color)
{
    char line[3 * 90 + 1];
    for (unsigned col = 0; col < columns; ++col)
        memcpy(line + col * 3, "█", 3);
    line[columns * 3] = '\0';
    for (unsigned row = 0; row < rows; ++row)
        xsdk_text_draw(x, y + (int)row * 20, 1, color, line);
}

static void button(int x, int y, unsigned columns, const char *label, bool selected, bool danger)
{
    const uint32_t fill = danger ? (selected ? RED : 0xFF652631u)
                                 : (selected ? GREEN : PANEL);
    panel(x, y, columns, 3, fill);
    xsdk_text_draw(x + 20, y + 10, 2, selected ? BACKGROUND : WHITE, label);
}

static void heading(const char *title, const char *subtitle)
{
    xsdk_text_draw(350, 78, 3, WHITE, title);
    if (subtitle)
        xsdk_text_draw(350, 144, 1, MUTED, subtitle);
}

static void draw_settings(const struct navigation *nav, bool configured)
{
    const char *const labels[] = { "Cuenta de Spotify", "Conexión", "Controles", "Desvincular cuenta" };
    const char *const descriptions[] = {
        linked ? "Cuenta vinculada" : "Vincula tu cuenta con un código QR.",
        configured ? "Dirección del servicio configurada." : "Falta la dirección del servicio local.",
        "Consulta los botones del mando.",
        linked ? "Cierra tu sesión en Sala 360." : "Disponible cuando vincules una cuenta.",
    };
    heading("Ajustes", "Cuenta, red y mando");
    const int first = nav->setting == UNLINK ? 1 : 0;
    for (int row = 0; row < 3; ++row) {
        const int item = first + row;
        const int y = 194 + row * 120;
        const bool focused = nav->in_content && (int)nav->setting == item;
        if (item == UNLINK) {
            if (linked) {
                button(350, y, 75, labels[item], focused, true);
            } else {
                panel(350, y, 75, 3, focused ? 0xFF56343Bu : 0xFF34252Au);
                xsdk_text_draw(370, y + 10, 2, focused ? WHITE : MUTED, labels[item]);
            }
            xsdk_text_draw(370, y + 68, 1, linked ? RED : MUTED, descriptions[item]);
        } else {
            panel(350, y, 75, 5, focused ? FOCUS : PANEL);
            xsdk_text_draw(370, y + 15, 2, focused ? GREEN : WHITE, labels[item]);
            xsdk_text_draw(370, y + 64, 1, MUTED, descriptions[item]);
        }
    }
    xsdk_text_draw(350, 568, 1, MUTED, first ? "↑ Más ajustes arriba" : "↓ Más ajustes abajo");
    if (job.active && job.action == PAIR_DELETE)
        xsdk_text_draw(350, 604, 1, MUTED, "Desvinculando cuenta...");
    else if (notice)
        xsdk_text_draw(350, 604, 1, MUTED, notice);
}

static void draw_account(bool configured)
{
    heading("Cuenta de Spotify", NULL);
    if (linked) {
        xsdk_text_draw(350, 230, 2, GREEN, "Cuenta vinculada");
        xsdk_text_draw(350, 300, 1, MUTED, "Puedes gestionar tu sesión en Ajustes.");
    } else if (qr_size) {
        xsdk_text_draw(350, 245, 2, WHITE, "Escanea el QR");
        xsdk_text_draw(350, 314, 1, MUTED, "Abre la cámara de tu celular");
        xsdk_text_draw(350, 345, 1, MUTED, "y autoriza el acceso en Spotify.");
        button(350, 408, 27, "Cancelar código", true, false);
        draw_qr();
    } else if (!configured) {
        xsdk_text_draw(350, 230, 2, WHITE, "Configura la conexión");
        xsdk_text_draw(350, 305, 1, MUTED, "Guarda la IP del servicio en bridge.txt, junto al archivo .xex.");
    } else if (key[0] || job.active) {
        xsdk_text_draw(350, 230, 2, WHITE, "Conectando...");
    } else {
        xsdk_text_draw(350, 230, 2, WHITE, "Vincula tu cuenta con el celular");
        button(350, 320, 32, "Generar código QR", true, false);
    }
    if (notice)
        xsdk_text_draw(350, 560, 1, MUTED, qr_size && strlen(notice) > 34
            ? "Revisa la conexión." : notice);
}

static void draw_main(const struct navigation *nav, bool configured)
{
    if (nav->page == SETTINGS) {
        draw_settings(nav, configured);
        return;
    }
    if (nav->page == HOME) {
        heading("Inicio", "Tu música en la Xbox 360");
        panel(350, 204, 75, 13, PANEL);
        xsdk_text_draw(380, 244, 2, WHITE, linked ? "Ya estás vinculado" : "Conecta tu cuenta");
        xsdk_text_draw(380, 310, 1, MUTED, linked ? "Gestiona tu sesión desde Ajustes."
                                                : "Usa tu celular para autorizar Sala 360 en Spotify.");
        button(380, 367, 34, linked ? "Ver cuenta" : "Vincular cuenta", nav->in_content, false);
        return;
    }
    const char *const empty_titles[] = { "", "Busca música", "Tus listas y favoritos", "No hay música sonando" };
    const char *const empty_details[] = { "", "La búsqueda aún no está disponible en esta versión.",
        "Las listas y los favoritos aún no se cargan en esta versión.",
        "La reproducción en la consola aún no está disponible." };
    heading(page_names[nav->page], NULL);
    panel(350, 204, 75, 11, PANEL);
    xsdk_text_draw(380, 250, 2, WHITE, empty_titles[nav->page]);
    xsdk_text_draw(380, 320, 1, MUTED, empty_details[nav->page]);
}

static void draw_ui(const struct navigation *nav, bool configured)
{
    xsdk_text_draw(72, 78, 2, GREEN, "SALA 360");
    for (int i = 0; i < PAGE_COUNT; ++i) {
        const bool current = i == (int)nav->page;
        const int y = 176 + i * 68;
        if (current)
            panel(60, y, 27, 3, nav->in_content ? PANEL : FOCUS);
        xsdk_text_draw(76, y + 10, 2, current ? GREEN : MUTED, page_names[i]);
    }
    xsdk_text_draw(76, 565, 1, linked ? GREEN : MUTED, linked ? "Spotify vinculado" : "Sin cuenta vinculada");

    switch (nav->view) {
    case MAIN:
        draw_main(nav, configured);
        break;
    case ACCOUNT:
        draw_account(configured);
        break;
    case HELP_CONNECTION:
        heading("Conexión", "Servicio de vinculación");
        xsdk_text_draw(350, 220, 2, WHITE, configured ? "Dirección configurada" : "Dirección sin configurar");
        xsdk_text_draw(350, 291, 1, MUTED, "Conecta la consola y el servicio a la misma red.");
        xsdk_text_draw(350, 328, 1, MUTED, "Guarda su IP en bridge.txt, junto al archivo .xex.");
        xsdk_text_draw(350, 365, 1, MUTED, "Reabre Sala 360 después de cambiar la dirección.");
        break;
    case HELP_CONTROLS:
        heading("Controles", "Mando de Xbox 360");
        xsdk_text_draw(350, 220, 2, WHITE, "Cruceta    Mover el foco");
        xsdk_text_draw(350, 290, 2, WHITE, "A          Seleccionar");
        xsdk_text_draw(350, 360, 2, WHITE, "B          Volver");
        xsdk_text_draw(350, 430, 2, WHITE, "Back       Salir de Sala 360");
        break;
    case CONFIRM_UNLINK:
        heading("Desvincular cuenta", NULL);
        xsdk_text_draw(350, 224, 2, WHITE, "¿Cerrar sesión en Sala 360?");
        xsdk_text_draw(350, 290, 1, MUTED, "Puedes vincular tu cuenta de nuevo con un código QR.");
        button(350, 368, 23, "Cancelar", !nav->confirm_yes, false);
        button(600, 368, 32, "Desvincular", nav->confirm_yes, true);
        break;
    }
    const char *footer = nav->view == MAIN && !nav->in_content
        ? (nav->page == HOME || nav->page == SETTINGS
            ? "↑ ↓  Navegar     A  Abrir     Back  Salir" : "↑ ↓  Navegar     Back  Salir")
        : "Cruceta  Mover     A  Seleccionar     B  Volver     Back  Salir";
    xsdk_text_draw(350, 654, 1, MUTED, footer);
}

static void handle_input(struct navigation *nav, uint16_t pressed, bool configured)
{
    if (nav->view == CONFIRM_UNLINK) {
        if ((pressed & INPUT_GAMEPAD_B) || !linked) {
            nav->view = MAIN;
        } else if (pressed & INPUT_GAMEPAD_DPAD_LEFT) {
            nav->confirm_yes = false;
        } else if (pressed & INPUT_GAMEPAD_DPAD_RIGHT) {
            nav->confirm_yes = true;
        } else if (pressed & INPUT_GAMEPAD_A) {
            if (!nav->confirm_yes || !job.active) {
                if (nav->confirm_yes)
                    submit(PAIR_DELETE);
                nav->view = MAIN;
            }
        }
        return;
    }
    if (nav->view != MAIN) {
        if (pressed & INPUT_GAMEPAD_B) {
            nav->view = MAIN;
        } else if (nav->view == ACCOUNT && (pressed & INPUT_GAMEPAD_A) && configured && !linked && !job.active) {
            if (qr_size)
                submit(PAIR_DELETE);
            else if (!key[0])
                submit(PAIR_NEW);
        }
        return;
    }
    if (!nav->in_content) {
        if ((pressed & INPUT_GAMEPAD_DPAD_UP) && nav->page > HOME)
            --nav->page;
        else if ((pressed & INPUT_GAMEPAD_DPAD_DOWN) && nav->page < PAGE_COUNT - 1)
            ++nav->page;
        else if (pressed & (INPUT_GAMEPAD_A | INPUT_GAMEPAD_DPAD_RIGHT)) {
            if (nav->page == HOME || nav->page == SETTINGS)
                nav->in_content = true;
        }
        return;
    }
    if (pressed & (INPUT_GAMEPAD_B | INPUT_GAMEPAD_DPAD_LEFT)) {
        nav->in_content = false;
    } else if (nav->page == HOME && (pressed & INPUT_GAMEPAD_A)) {
        nav->view = ACCOUNT;
    } else if (nav->page == SETTINGS) {
        if ((pressed & INPUT_GAMEPAD_DPAD_UP) && nav->setting > LINK)
            --nav->setting;
        else if ((pressed & INPUT_GAMEPAD_DPAD_DOWN) && nav->setting < SETTING_COUNT - 1)
            ++nav->setting;
        else if (pressed & INPUT_GAMEPAD_A) {
            switch (nav->setting) {
            case LINK: nav->view = ACCOUNT; break;
            case CONNECTION: nav->view = HELP_CONNECTION; break;
            case CONTROLS: nav->view = HELP_CONTROLS; break;
            case UNLINK:
                if (linked && !job.active) {
                    nav->confirm_yes = false;
                    nav->view = CONFIRM_UNLINK;
                }
                break;
            case SETTING_COUNT: break;
            }
        }
    }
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
    struct navigation navigation = {0};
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
        handle_input(&navigation, pressed, configured);
        if (navigation.view != CONFIRM_UNLINK)
            poll_pairing();
        uint32_t address;
        if (!NT_SUCCESS(xsdk_present_begin(&address, 5000))) {
            result = 1;
            break;
        }
        xsdk_gpu_set_target(width, height);
        draw_ui(&navigation, configured);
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
