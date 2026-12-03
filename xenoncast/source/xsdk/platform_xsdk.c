/*
 * XenonCast sobre xsdk: un .xex que corre sobre el sistema normal de la
 * consola (lo abre Aurora o el dashboard), con su red, Wi-Fi incluido.
 *
 * Dibujo: la interfaz se pinta en un bufer de 1280x720 en memoria normal
 * y cada cuadro se copia al bufer de pantalla con xsdk_texture_upload,
 * que ya sabe acomodarlo al formato "teselado" que lee la pantalla.
 */
#include <stdarg.h>
#include <stdlib.h>
#include <stdio.h>
#include <string.h>
#include <time.h>

#include <pthread.h>

#include "xsdk/audio.h"
#include "xsdk/gpu.h"
#include "xsdk/kernel.h"
#include "xsdk/log.h"
#include "xsdk/present.h"
#include "xsdk/texture.h"
#include "xsdk/thread.h"
#include "xsdk/xam.h"

#include "../gfx.h"
#include "../gfx_hw.h"
#include "../input.h"
#include "../platform.h"

#define FB_W 1280
#define FB_H 720
#define BUFFERS 2
#define BEGIN_TIMEOUT_MS 5000
#define STICK_THRESHOLD 20000

static uint32_t fb[FB_W * FB_H];
static int scr_w = FB_W, scr_h = FB_H;   /* lo que dio la pantalla */
static int off_x, off_y, vis_w, vis_h;   /* area visible tras el margen */
static int present_ok;
static XsdkTexture frame_tex;

/* --- Registro -------------------------------------------------------- */

void plat_log(const char *fmt, ...)
{
	char line[512];
	va_list ap;
	va_start(ap, fmt);
	vsnprintf(line, sizeof(line), fmt, ap);
	va_end(ap);
	xsdk_log_write("%s", line);
}

/* --- Tiempo ----------------------------------------------------------- */

/* newlib llama a times() para clock(), y xsdk no la trae: la armamos con el
 * reloj monotono (FFmpeg la usa solo para medir). */
#include <sys/times.h>
clock_t times(struct tms *buf)
{
	struct timespec ts;
	clock_gettime(CLOCK_MONOTONIC, &ts);
	clock_t t = (clock_t)(ts.tv_sec * CLOCKS_PER_SEC + ts.tv_nsec / (1000000000 / CLOCKS_PER_SEC));
	if (buf) {
		buf->tms_utime = t;
		buf->tms_stime = 0;
		buf->tms_cutime = 0;
		buf->tms_cstime = 0;
	}
	return t;
}

uint64_t plat_ms(void)
{
	struct timespec ts;
	clock_gettime(CLOCK_MONOTONIC, &ts);
	return (uint64_t)ts.tv_sec * 1000u + (uint64_t)ts.tv_nsec / 1000000u;
}

void plat_sleep_ms(int ms)
{
	struct timespec ts = { ms / 1000, (long)(ms % 1000) * 1000000L };
	nanosleep(&ts, NULL);
}

/* --- Pantalla ---------------------------------------------------------- */

static void apply_margin(int percent)
{
	if (percent < 0) percent = 0;   /* "automatico": la consola ya ajusta la imagen */
	off_x = scr_w * percent / 100;
	off_y = scr_h * percent / 100;
	vis_w = scr_w - off_x * 2;
	vis_h = scr_h - off_y * 2;
}

int plat_init(char *err, int errlen)
{
	uint32_t w = 0, h = 0;
	NTSTATUS st = xsdk_gpu_open();
	if (!NT_SUCCESS(st)) {
		snprintf(err, errlen, "No se pudo abrir la GPU (0x%08X)", (unsigned)st);
		return -1;
	}
	st = xsdk_present_open(XSDK_DISPLAY_720P, BUFFERS, 1, &w, &h);
	if (!NT_SUCCESS(st)) {
		snprintf(err, errlen, "No se pudo abrir la pantalla (0x%08X)", (unsigned)st);
		return -1;
	}
	if (w > FB_W) w = FB_W;
	if (h > FB_H) h = FB_H;
	scr_w = (int)w;
	scr_h = (int)h;
	st = xsdk_texture_init(&frame_tex, XSDK_FORMAT_A8R8G8B8, (uint32_t)scr_w, (uint32_t)scr_h, 1, true);
	if (!NT_SUCCESS(st)) {
		snprintf(err, errlen, "No se pudo preparar el cuadro (0x%08X)", (unsigned)st);
		return -1;
	}
	present_ok = 1;
	apply_margin(-1);
	plat_log("xenoncast: pantalla %dx%d", scr_w, scr_h);
	return 0;
}

void plat_shutdown(void)
{
	if (present_ok) xsdk_present_close();
	xsdk_gpu_close();
	present_ok = 0;
}

void gfx_init(void) { apply_margin(-1); }
void gfx_set_margin(int percent) { apply_margin(percent); }
int gfx_width(void)  { return vis_w; }
int gfx_height(void) { return vis_h; }

uint32_t gfx_hw_native(color_t c)
{
	/* La pantalla guarda cada pixel como bytes B, G, R, A. */
	uint32_t r = (c >> 16) & 0xFF, g = (c >> 8) & 0xFF, b = c & 0xFF;
	return (b << 24) | (g << 16) | (r << 8) | 0xFF;
}

void gfx_hw_put(int x, int y, uint32_t v)
{
	if (x < 0 || y < 0 || x >= vis_w || y >= vis_h)
		return;
	fb[(y + off_y) * FB_W + (x + off_x)] = v;
}

uint32_t *gfx_hw_row(int y)
{
	if (y < 0 || y >= vis_h) return NULL;
	return &fb[(y + off_y) * FB_W + off_x];
}

void gfx_clear(color_t c)
{
	uint32_t v = gfx_hw_native(c);
	for (int i = 0; i < FB_W * FB_H; i++)
		fb[i] = v;
}

void gfx_present(void)
{
	if (!present_ok) return;
	uint32_t address;
	NTSTATUS st = xsdk_present_begin(&address, BEGIN_TIMEOUT_MS);
	if (!NT_SUCCESS(st)) {
		plat_log("xenoncast: xsdk_present_begin fallo: 0x%08X", (unsigned)st);
		return;
	}
	xsdk_texture_attach(&frame_tex, xsdk_present_pixels(address));
	xsdk_texture_upload(&frame_tex, 0, fb, FB_W * sizeof(uint32_t));
	xsdk_present_end();
}

int plat_system_ui_open(void) { return xsdk_system_ui_open() ? 1 : 0; }

/* --- Mando ------------------------------------------------------------ */

int plat_buttons(void)
{
	int b = 0;
	/* Cualquiera de los 4 mandos sirve. */
	for (uint32_t user = 0; user < 4; user++) {
		INPUT_STATE in;
		memset(&in, 0, sizeof(in));
		if (XamInputGetState(user, 0, &in) != ERROR_SUCCESS)
			continue;
		const INPUT_GAMEPAD *p = &in.gamepad;
		uint16_t k = p->buttons;
		if ((k & INPUT_GAMEPAD_DPAD_UP)    || p->thumb_ly >  STICK_THRESHOLD) b |= BTN_UP;
		if ((k & INPUT_GAMEPAD_DPAD_DOWN)  || p->thumb_ly < -STICK_THRESHOLD) b |= BTN_DOWN;
		if ((k & INPUT_GAMEPAD_DPAD_LEFT)  || p->thumb_lx < -STICK_THRESHOLD) b |= BTN_LEFT;
		if ((k & INPUT_GAMEPAD_DPAD_RIGHT) || p->thumb_lx >  STICK_THRESHOLD) b |= BTN_RIGHT;
		if (k & INPUT_GAMEPAD_A) b |= BTN_A;
		if (k & INPUT_GAMEPAD_B) b |= BTN_B;
		if (k & INPUT_GAMEPAD_X) b |= BTN_X;
		if (k & INPUT_GAMEPAD_Y) b |= BTN_Y;
		if (k & INPUT_GAMEPAD_START) b |= BTN_START;
		if (k & INPUT_GAMEPAD_BACK) b |= BTN_BACK;
		if (k & INPUT_GAMEPAD_LEFT_SHOULDER) b |= BTN_LB;
		if (k & INPUT_GAMEPAD_RIGHT_SHOULDER) b |= BTN_RB;
	}
	return b;
}

/* --- Hilos ------------------------------------------------------------ */

void plat_thread_place(int hw_thread)
{
	if (hw_thread >= 0 && hw_thread < XSDK_HARDWARE_THREADS)
		xsdk_thread_move((uint32_t)hw_thread);
}

/*
 * En xsdk un hilo nuevo nace en el mismo hilo de hardware que su creador.
 * Interceptamos pthread_create (enlazando con --wrap=pthread_create) para
 * que, en "modo reparto", cada hilo nuevo se mueva a otro hilo de hardware.
 * Reparto: 3 y 5 (los compañeros del decodificador y del audio) y 1.
 */
static const int spread_hw[] = { 3, 5, 1 };
static int spread_on, spread_next;

void plat_spread_threads(int on) { spread_on = on; }

int __real_pthread_create(pthread_t *t, const pthread_attr_t *attr, void *(*fn)(void *), void *arg);

struct trampoline { void *(*fn)(void *); void *arg; int hw; };

static void *trampoline_main(void *a)
{
	struct trampoline t = *(struct trampoline *)a;
	free(a);
	plat_thread_place(t.hw);
	return t.fn(t.arg);
}

int __wrap_pthread_create(pthread_t *t, const pthread_attr_t *attr, void *(*fn)(void *), void *arg)
{
	if (!spread_on)
		return __real_pthread_create(t, attr, fn, arg);
	struct trampoline *tr = malloc(sizeof(*tr));
	if (!tr) return __real_pthread_create(t, attr, fn, arg);
	tr->fn = fn;
	tr->arg = arg;
	tr->hw = spread_hw[spread_next++ % (int)(sizeof(spread_hw) / sizeof(spread_hw[0]))];
	int r = __real_pthread_create(t, attr, trampoline_main, tr);
	if (r != 0) free(tr);
	return r;
}

/* --- Audio -------------------------------------------------------------
 * Un anillo de muestras estereo que llena el reproductor, y un hilo
 * "alimentador" que cada 256 muestras le entrega un cuadro de 6 canales a la
 * consola (solo usamos los dos delanteros). Si no hay muestras, va silencio.
 */

#define RING_FRAMES (PLAT_AUDIO_RATE * 2)   /* 2 segundos */
#define AHEAD 8                             /* cuadros encolados en la consola */

static float ring[RING_FRAMES * 2];
static int ring_head, ring_len;             /* en muestras estereo */
static int64_t played;
static int audio_paused, audio_running;
static pthread_mutex_t ring_lock = PTHREAD_MUTEX_INITIALIZER;
static pthread_t feeder;

static void *feeder_main(void *arg)
{
	(void)arg;
	plat_thread_place(4);   /* el tercer nucleo: lejos de la interfaz y del video */
	while (audio_running) {
		float *frame;
		NTSTATUS st = xsdk_audio_next_frame(100, &frame);
		if (st == (NTSTATUS)STATUS_IO_TIMEOUT) continue;
		if (!NT_SUCCESS(st)) break;
		memset(frame, 0, XSDK_AUDIO_FRAME_FLOATS * sizeof(float));
		pthread_mutex_lock(&ring_lock);
		int n = 0;
		if (!audio_paused) {
			n = ring_len < XSDK_AUDIO_FRAME_SAMPLES ? ring_len : XSDK_AUDIO_FRAME_SAMPLES;
			for (int i = 0; i < n; i++) {
				int k = (ring_head + i) % RING_FRAMES;
				frame[XSDK_AUDIO_FRONT_LEFT * XSDK_AUDIO_FRAME_SAMPLES + i] = ring[k * 2];
				frame[XSDK_AUDIO_FRONT_RIGHT * XSDK_AUDIO_FRAME_SAMPLES + i] = ring[k * 2 + 1];
			}
			ring_head = (ring_head + n) % RING_FRAMES;
			ring_len -= n;
			played += n;
		}
		pthread_mutex_unlock(&ring_lock);
		xsdk_audio_queue_frame();
	}
	return NULL;
}

int plat_audio_open(void)
{
	if (audio_running) return 0;
	NTSTATUS st = xsdk_audio_open(AHEAD);
	if (!NT_SUCCESS(st)) {
		plat_log("xenoncast: xsdk_audio_open fallo: 0x%08X", (unsigned)st);
		return -1;
	}
	plat_audio_flush();
	audio_paused = 0;
	audio_running = 1;
	if (pthread_create(&feeder, NULL, feeder_main, NULL) != 0) {
		audio_running = 0;
		xsdk_audio_close();
		return -1;
	}
	return 0;
}

void plat_audio_close(void)
{
	if (!audio_running) return;
	audio_running = 0;
	xsdk_audio_close();          /* despierta al alimentador */
	pthread_join(feeder, NULL);
}

int plat_audio_write(const float *lr, int frames)
{
	pthread_mutex_lock(&ring_lock);
	int room = RING_FRAMES - ring_len;
	int n = frames < room ? frames : room;
	for (int i = 0; i < n; i++) {
		int k = (ring_head + ring_len + i) % RING_FRAMES;
		ring[k * 2] = lr[i * 2];
		ring[k * 2 + 1] = lr[i * 2 + 1];
	}
	ring_len += n;
	pthread_mutex_unlock(&ring_lock);
	return n;
}

int plat_audio_space(void)
{
	pthread_mutex_lock(&ring_lock);
	int room = RING_FRAMES - ring_len;
	pthread_mutex_unlock(&ring_lock);
	return room;
}

int64_t plat_audio_played(void)
{
	pthread_mutex_lock(&ring_lock);
	/* Lo que ya salio del anillo, menos lo que la consola aun tiene en cola. */
	int64_t p = played - (int64_t)AHEAD * XSDK_AUDIO_FRAME_SAMPLES;
	pthread_mutex_unlock(&ring_lock);
	return p < 0 ? 0 : p;
}

void plat_audio_flush(void)
{
	pthread_mutex_lock(&ring_lock);
	ring_head = ring_len = 0;
	pthread_mutex_unlock(&ring_lock);
}

void plat_audio_pause(int paused) { audio_paused = paused; }
