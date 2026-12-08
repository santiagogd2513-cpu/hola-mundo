/*
 * Reproductor de MP4 (H.264 + AAC) con FFmpeg.
 *
 * Hilos:
 *   - decodificador (este archivo): lee paquetes, decodifica video a una cola
 *     de cuadros y audio al anillo de la plataforma (48 kHz estereo).
 *   - principal: player_tick() muestra el cuadro cuyo tiempo ya llego segun
 *     el reloj del audio (las muestras que ya sonaron).
 */
#include <pthread.h>
#include <stdio.h>
#include <stdlib.h>
#include <string.h>

#include <libavcodec/avcodec.h>
#include <libavformat/avformat.h>
#include <libavutil/channel_layout.h>
#include <libavutil/log.h>
#include <libavutil/opt.h>
#include <libswresample/swresample.h>

#include "gfx.h"
#include "platform.h"
#include "player.h"
#include "vid.h"

#define VQ_MAX       12          /* cuadros de video decodificados por adelantado */
#define AUDIO_START  (PLAT_AUDIO_RATE / 3)   /* arrancar con ~0,3 s de audio listo */
#define IO_BUF       (64 * 1024)

/* Un archivo de entrada (con su propio lector de FFmpeg). */
struct demux {
	pl_source src;
	AVFormatContext *fmt;
	AVIOContext *avio;
	AVPacket *pkt;                /* paquete leido y aun no usado */
	int have_pkt;
	int eof;
};

struct player {
	struct demux dv;              /* video (o video+audio en un solo MP4) */
	struct demux da;              /* audio aparte (480p/720p) */
	int separate;                 /* 1 si el audio viene en otro archivo */
	struct demux *adm;            /* donde esta el audio: &dv o &da */
	AVCodecContext *vdec, *adec;
	SwrContext *swr;
	int vidx, aidx;
	double duration;
	int vw, vh;

	/* cola de video */
	AVFrame *vq[VQ_MAX];
	double vq_pts[VQ_MAX];
	int vq_head, vq_len;
	AVFrame *cur;                 /* ultimo cuadro mostrado */
	double cur_pts;

	/* reloj */
	double base_time;             /* segundos al reiniciar el reloj */
	int64_t base_played;          /* muestras sonadas en ese momento */
	uint64_t wall_base;           /* si no hay audio: reloj de pared */
	int has_audio;

	/* estado compartido */
	pthread_mutex_t lock;
	pthread_t thread;
	int stop;
	int eof;
	pl_state state;
	int paused;
	int seek_pending;
	double seek_target;
	double skip_until;            /* tras un salto: descartar lo anterior */
	char error[160];
};

/* --- E/S para FFmpeg ----------------------------------------------------- */

static int io_read(void *opaque, uint8_t *buf, int len)
{
	struct demux *d = opaque;
	int n = d->src.read(d->src.ctx, buf, len);
	if (n == 0) return AVERROR_EOF;
	if (n < 0) return AVERROR(EIO);
	return n;
}

static int64_t io_seek(void *opaque, int64_t offset, int whence)
{
	struct demux *d = opaque;
	int64_t size = d->src.size(d->src.ctx);
	if (whence & AVSEEK_SIZE) return size;
	whence &= ~AVSEEK_FORCE;
	if (whence == SEEK_END) offset += size;
	else if (whence == SEEK_CUR) return -1;   /* FFmpeg casi no lo usa */
	return d->src.seek(d->src.ctx, offset);
}

/* --- Reloj ----------------------------------------------------------------- */

static double clock_now(player_t *p)
{
	if (p->has_audio)
		return p->base_time + (double)(plat_audio_played() - p->base_played) / PLAT_AUDIO_RATE;
	if (p->paused || p->state != PL_PLAYING) return p->base_time;
	return p->base_time + (double)(plat_ms() - p->wall_base) / 1000.0;
}

static void clock_reset(player_t *p, double t)
{
	p->base_time = t;
	p->base_played = plat_audio_played();
	p->wall_base = plat_ms();
}

/* --- Cola de video (con el candado tomado) ------------------------------ */

static void vq_clear(player_t *p)
{
	while (p->vq_len) {
		av_frame_free(&p->vq[p->vq_head]);
		p->vq_head = (p->vq_head + 1) % VQ_MAX;
		p->vq_len--;
	}
	p->vq_head = 0;
}

/* --- Hilo decodificador ---------------------------------------------------- */

static int want_out(player_t *p)
{
	pthread_mutex_lock(&p->lock);
	int r = p->stop || p->seek_pending;
	pthread_mutex_unlock(&p->lock);
	return r;
}

static void push_video(player_t *p, AVFrame *f)
{
	double pts = f->best_effort_timestamp == AV_NOPTS_VALUE ? 0 :
		f->best_effort_timestamp * av_q2d(p->dv.fmt->streams[p->vidx]->time_base);
	for (;;) {
		pthread_mutex_lock(&p->lock);
		if (p->stop || p->seek_pending) { pthread_mutex_unlock(&p->lock); return; }
		if (pts < p->skip_until) { pthread_mutex_unlock(&p->lock); return; }
		if (p->vq_len < VQ_MAX) {
			int k = (p->vq_head + p->vq_len) % VQ_MAX;
			p->vq[k] = av_frame_clone(f);
			p->vq_pts[k] = pts;
			p->vq_len++;
			pthread_mutex_unlock(&p->lock);
			return;
		}
		pthread_mutex_unlock(&p->lock);
		plat_sleep_ms(4);
	}
}

static void push_audio(player_t *p, AVFrame *f)
{
	double pts = f->best_effort_timestamp == AV_NOPTS_VALUE ? 0 :
		f->best_effort_timestamp * av_q2d(p->adm->fmt->streams[p->aidx]->time_base);
	pthread_mutex_lock(&p->lock);
	int skip = pts + (double)f->nb_samples / f->sample_rate < p->skip_until;
	pthread_mutex_unlock(&p->lock);
	if (skip) return;

	int max_out = swr_get_out_samples(p->swr, f->nb_samples);
	float *buf = av_malloc(sizeof(float) * 2 * (max_out + 16));
	if (!buf) return;
	uint8_t *outp[1] = { (uint8_t *)buf };
	int n = swr_convert(p->swr, outp, max_out, (const uint8_t **)f->extended_data, f->nb_samples);
	int done = 0;
	while (n > 0 && done < n) {
		if (want_out(p)) break;
		int w = plat_audio_write(buf + done * 2, n - done);
		done += w;
		if (done < n) plat_sleep_ms(5);   /* anillo lleno: esperar a que suene */
	}
	av_free(buf);
}

static void decode_send(player_t *p, AVCodecContext *dec, AVPacket *pkt, int is_video)
{
	if (avcodec_send_packet(dec, pkt) < 0) return;
	AVFrame *f = av_frame_alloc();
	while (avcodec_receive_frame(dec, f) == 0) {
		if (is_video) push_video(p, f); else push_audio(p, f);
		av_frame_unref(f);
		if (want_out(p)) break;
	}
	av_frame_free(&f);
}

static void do_seek(player_t *p)
{
	pthread_mutex_lock(&p->lock);
	double target = p->seek_target;
	p->seek_pending = 0;
	vq_clear(p);
	p->eof = 0;
	p->skip_until = target;
	pthread_mutex_unlock(&p->lock);

	int64_t ts = (int64_t)(target * AV_TIME_BASE);
	avformat_seek_file(p->dv.fmt, -1, INT64_MIN, ts, ts, 0);
	p->dv.eof = 0;
	if (p->dv.have_pkt) { av_packet_unref(p->dv.pkt); p->dv.have_pkt = 0; }
	if (p->separate) {
		avformat_seek_file(p->da.fmt, -1, INT64_MIN, ts, ts, 0);
		p->da.eof = 0;
		if (p->da.have_pkt) { av_packet_unref(p->da.pkt); p->da.have_pkt = 0; }
	}
	if (p->vdec) avcodec_flush_buffers(p->vdec);
	if (p->adec) avcodec_flush_buffers(p->adec);
	plat_audio_flush();

	pthread_mutex_lock(&p->lock);
	clock_reset(p, target);
	if (p->state == PL_PLAYING || p->state == PL_ENDED) p->state = PL_LOADING;
	plat_audio_pause(1);   /* hasta que vuelva a haber audio listo */
	pthread_mutex_unlock(&p->lock);
}

/* Deja en d->pkt el proximo paquete del flujo want (o marca fin). */
static void demux_fill(struct demux *d, int want)
{
	while (!d->have_pkt && !d->eof) {
		int r = av_read_frame(d->fmt, d->pkt);
		if (r < 0) {
			d->eof = r == AVERROR_EOF ? 1 : 2;   /* 2 = error de red */
			if (r != AVERROR_EOF) plat_log("xenoncast: av_read_frame: %d", r);
			return;
		}
		if (want < 0 || d->pkt->stream_index == want) d->have_pkt = 1;
		else av_packet_unref(d->pkt);
	}
}

static double pkt_time(struct demux *d)
{
	AVPacket *k = d->pkt;
	int64_t t = k->dts != AV_NOPTS_VALUE ? k->dts : k->pts;
	if (t == AV_NOPTS_VALUE) return 0;
	return t * av_q2d(d->fmt->streams[k->stream_index]->time_base);
}

static void finish_eof(player_t *p, int err)
{
	if (p->vdec) decode_send(p, p->vdec, NULL, 1);
	if (p->adec) decode_send(p, p->adec, NULL, 0);
	pthread_mutex_lock(&p->lock);
	p->eof = 1;
	if (err && !p->seek_pending)
		snprintf(p->error, sizeof(p->error), "Se cortó la descarga del video");
	pthread_mutex_unlock(&p->lock);
}

static void *decoder_main(void *arg)
{
	player_t *p = arg;
	plat_thread_place(2);   /* segundo nucleo: solo para decodificar */

	for (;;) {
		pthread_mutex_lock(&p->lock);
		int stop = p->stop, seek = p->seek_pending, eof = p->eof;
		pthread_mutex_unlock(&p->lock);
		if (stop) break;
		if (seek) { do_seek(p); continue; }
		if (eof) { plat_sleep_ms(20); continue; }

		struct demux *src;
		if (!p->separate) {
			demux_fill(&p->dv, -1);
			if (!p->dv.have_pkt) { finish_eof(p, p->dv.eof == 2); continue; }
			src = &p->dv;
		} else {
			/* Dos archivos: usar el paquete que va primero en el tiempo. */
			demux_fill(&p->dv, p->vidx);
			if (p->adec) demux_fill(&p->da, p->aidx);
			int hv = p->dv.have_pkt, ha = p->adec && p->da.have_pkt;
			if (!hv && !ha) { finish_eof(p, p->dv.eof == 2 || p->da.eof == 2); continue; }
			if (hv && ha) src = pkt_time(&p->dv) <= pkt_time(&p->da) ? &p->dv : &p->da;
			else src = hv ? &p->dv : &p->da;
		}

		AVPacket *pkt = src->pkt;
		if (src == &p->dv && pkt->stream_index == p->vidx && p->vdec) decode_send(p, p->vdec, pkt, 1);
		else if (src == p->adm && pkt->stream_index == p->aidx && p->adec) decode_send(p, p->adec, pkt, 0);
		av_packet_unref(pkt);
		src->have_pkt = 0;
	}
	return NULL;
}

/* --- Abrir / cerrar --------------------------------------------------------- */

static AVCodecContext *open_decoder(AVStream *st, char *err, int errlen)
{
	const AVCodec *codec = avcodec_find_decoder(st->codecpar->codec_id);
	if (!codec) { snprintf(err, errlen, "Formato de video no soportado"); return NULL; }
	AVCodecContext *c = avcodec_alloc_context3(codec);
	avcodec_parameters_to_context(c, st->codecpar);
	if (c->codec_type == AVMEDIA_TYPE_VIDEO) {
		/* Video: varios hilos de FFmpeg repartidos por los nucleos (frame threading).
		 * Mas hilos para mas resolucion. */
		c->thread_count = c->height > 360 ? 3 : 2;
		c->thread_type = FF_THREAD_FRAME;
	} else {
		c->thread_count = 1;
	}
	plat_spread_threads(1);
	int opened = avcodec_open2(c, codec, NULL);
	plat_spread_threads(0);
	if (opened < 0) {
		snprintf(err, errlen, "No se pudo abrir el decodificador");
		avcodec_free_context(&c);
		return NULL;
	}
	return c;
}

static int demux_open(struct demux *d, pl_source src)
{
	d->src = src;
	d->pkt = av_packet_alloc();
	uint8_t *iobuf = av_malloc(IO_BUF);
	d->avio = avio_alloc_context(iobuf, IO_BUF, 0, d, io_read, NULL, io_seek);
	d->fmt = avformat_alloc_context();
	d->fmt->pb = d->avio;
	d->fmt->flags |= AVFMT_FLAG_CUSTOM_IO;
	if (avformat_open_input(&d->fmt, NULL, NULL, NULL) < 0) {
		d->fmt = NULL;
		return -1;
	}
	avformat_find_stream_info(d->fmt, NULL);
	return 0;
}

static void demux_close(struct demux *d)
{
	if (d->fmt) avformat_close_input(&d->fmt);
	if (d->avio) {
		av_freep(&d->avio->buffer);
		avio_context_free(&d->avio);
	}
	av_packet_free(&d->pkt);
}

player_t *player_open(pl_source video, const pl_source *audio, char *err, int errlen)
{
	player_t *p = calloc(1, sizeof(*p));
	if (!p) { snprintf(err, errlen, "Sin memoria"); return NULL; }
	p->vidx = p->aidx = -1;
	pthread_mutex_init(&p->lock, NULL);
	av_log_set_level(AV_LOG_ERROR);   /* que FFmpeg no llene el registro */

	if (demux_open(&p->dv, video) != 0) {
		snprintf(err, errlen, "No se pudo leer el video (¿MP4 dañado?)");
		player_close(p);
		return NULL;
	}
	p->separate = audio != NULL;
	if (p->separate && demux_open(&p->da, *audio) != 0) {
		plat_log("xenoncast: no se pudo leer el audio aparte; sigue sin sonido");
		demux_close(&p->da);
		p->separate = 0;
	}
	p->adm = p->separate ? &p->da : &p->dv;

	double dv = p->dv.fmt->duration > 0 ? (double)p->dv.fmt->duration / AV_TIME_BASE : 0;
	double da = p->separate && p->da.fmt->duration > 0 ? (double)p->da.fmt->duration / AV_TIME_BASE : 0;
	p->duration = dv > da ? dv : da;

	p->vidx = av_find_best_stream(p->dv.fmt, AVMEDIA_TYPE_VIDEO, -1, -1, NULL, 0);
	p->aidx = av_find_best_stream(p->adm->fmt, AVMEDIA_TYPE_AUDIO, -1, -1, NULL, 0);
	if (p->vidx < 0 && p->aidx < 0) {
		snprintf(err, errlen, "El archivo no trae ni video ni audio");
		player_close(p);
		return NULL;
	}
	if (p->vidx >= 0) {   /* sin video = musica: solo suena */
		p->vdec = open_decoder(p->dv.fmt->streams[p->vidx], err, errlen);
		if (!p->vdec) { player_close(p); return NULL; }
		p->vw = p->vdec->width;
		p->vh = p->vdec->height;
	}

	if (p->aidx >= 0) {
		char aerr[96];
		p->adec = open_decoder(p->adm->fmt->streams[p->aidx], aerr, sizeof(aerr));
		if (p->adec) {
			AVChannelLayout out_layout = AV_CHANNEL_LAYOUT_STEREO;
			if (swr_alloc_set_opts2(&p->swr, &out_layout, AV_SAMPLE_FMT_FLT, PLAT_AUDIO_RATE,
						&p->adec->ch_layout, p->adec->sample_fmt,
						p->adec->sample_rate, 0, NULL) < 0 || swr_init(p->swr) < 0) {
				swr_free(&p->swr);
				avcodec_free_context(&p->adec);
			}
		}
		if (p->adec && plat_audio_open() == 0) {
			p->has_audio = 1;
			plat_audio_pause(1);
		} else if (p->adec) {
			avcodec_free_context(&p->adec);
			swr_free(&p->swr);
		}
	}
	if (!p->vdec && !p->has_audio) {
		snprintf(err, errlen, "No se pudo abrir el audio");
		player_close(p);
		return NULL;
	}

	p->state = PL_LOADING;
	clock_reset(p, 0);
	if (pthread_create(&p->thread, NULL, decoder_main, p) != 0) {
		snprintf(err, errlen, "No se pudo crear el hilo del video");
		player_close(p);
		return NULL;
	}
	plat_log("xenoncast: video %dx%d, %.0f s, audio %s%s", p->vw, p->vh, p->duration,
		 p->has_audio ? "si" : "no", p->separate ? " (aparte)" : "");
	return p;
}

void player_close(player_t *p)
{
	if (!p) return;
	if (p->thread) {
		pthread_mutex_lock(&p->lock);
		p->stop = 1;
		pthread_mutex_unlock(&p->lock);
		pthread_join(p->thread, NULL);
	}
	if (p->has_audio) plat_audio_close();
	pthread_mutex_lock(&p->lock);
	vq_clear(p);
	pthread_mutex_unlock(&p->lock);
	av_frame_free(&p->cur);
	avcodec_free_context(&p->vdec);
	avcodec_free_context(&p->adec);
	swr_free(&p->swr);
	demux_close(&p->dv);
	demux_close(&p->da);
	pthread_mutex_destroy(&p->lock);
	free(p);
}

/* --- Bucle principal -------------------------------------------------------- */

static void draw_frame(AVFrame *f, int x, int y, int w, int h)
{
	if (!f) return;
	if (f->format != AV_PIX_FMT_YUV420P && f->format != AV_PIX_FMT_YUVJ420P) return;
	vid_blit_yuv420(f->data[0], f->linesize[0], f->data[1], f->linesize[1],
			f->data[2], f->linesize[2], f->width, f->height, x, y, w, h);
}

int player_tick(player_t *p, int x, int y, int w, int h)
{
	AVFrame *show = NULL;
	pthread_mutex_lock(&p->lock);

	/* Arranque y vuelta tras un salto: esperar a tener algo de audio. */
	if (p->state == PL_LOADING) {
		int queued = p->has_audio ? (PLAT_AUDIO_RATE * 2 - plat_audio_space()) : 0;
		int ready;
		if (!p->has_audio)
			ready = p->vq_len > 0 || p->eof;
		else if (!p->vdec)   /* solo audio */
			ready = p->eof || queued >= AUDIO_START;
		else   /* con audio: algo de colchon, y video o bastante audio (por si el video viene atrasado) */
			ready = p->eof || (queued >= AUDIO_START && (p->vq_len > 0 || queued >= PLAT_AUDIO_RATE)) ||
				/* cola de video llena: el decodificador ya no puede seguir
				 * leyendo audio (con 60 fps, 12 cuadros son solo 0,2 s) */
				p->vq_len >= VQ_MAX;
		if (ready) {
			p->state = p->paused ? PL_PAUSED : PL_PLAYING;
			double start = p->base_time;
			if (p->vq_len && p->vq_pts[p->vq_head] > start) start = p->vq_pts[p->vq_head];
			clock_reset(p, start);
			if (!p->paused) plat_audio_pause(0);
		}
	}

	if (p->state == PL_PLAYING || p->state == PL_PAUSED || p->state == PL_LOADING) {
		double now = clock_now(p);
		/* Tomar el ultimo cuadro cuyo tiempo ya llego (saltando los atrasados). */
		while (p->vq_len && (p->vq_pts[p->vq_head] <= now + 0.005 ||
				     (p->state == PL_LOADING && !p->cur))) {
			av_frame_free(&show);
			show = p->vq[p->vq_head];
			p->cur_pts = p->vq_pts[p->vq_head];
			p->vq[p->vq_head] = NULL;
			p->vq_head = (p->vq_head + 1) % VQ_MAX;
			p->vq_len--;
			if (p->state == PL_LOADING) break;
		}
	}

	/* Solo audio: el tiempo lo da el reloj del sonido. */
	if (!p->vdec && (p->state == PL_PLAYING || p->state == PL_PAUSED) && !p->seek_pending)
		p->cur_pts = clock_now(p);

	/* Fin: no quedan cuadros, no hay mas que leer y el audio ya sono. */
	if (p->state == PL_PLAYING && p->eof && p->vq_len == 0 &&
	    (!p->has_audio || plat_audio_space() >= PLAT_AUDIO_RATE * 2 - 256)) {
		p->state = p->error[0] ? PL_ERROR : PL_ENDED;
	}
	pthread_mutex_unlock(&p->lock);

	if (show) {
		av_frame_free(&p->cur);
		p->cur = show;
		draw_frame(p->cur, x, y, w, h);
		return 1;
	}
	return 0;
}

void player_redraw(player_t *p, int x, int y, int w, int h)
{
	if (p->cur) draw_frame(p->cur, x, y, w, h);
	else gfx_rect(x, y, w, h, 0x000000);
}

void player_toggle_pause(player_t *p)
{
	pthread_mutex_lock(&p->lock);
	if (p->state == PL_ENDED) {
		/* volver a empezar */
		p->seek_target = 0;
		p->seek_pending = 1;
		p->paused = 0;
	} else {
		p->paused = !p->paused;
		double now = clock_now(p);
		if (p->state == PL_PLAYING || p->state == PL_PAUSED) {
			p->state = p->paused ? PL_PAUSED : PL_PLAYING;
			clock_reset(p, now);
		}
		if (p->has_audio && p->state != PL_LOADING) plat_audio_pause(p->paused);
	}
	pthread_mutex_unlock(&p->lock);
}

void player_seek_rel(player_t *p, double seconds)
{
	pthread_mutex_lock(&p->lock);
	double base = p->seek_pending ? p->seek_target : p->cur_pts;
	double t = base + seconds;
	if (t < 0) t = 0;
	if (p->duration > 0 && t > p->duration - 1) t = p->duration - 1;
	if (t < 0) t = 0;
	p->seek_target = t;
	p->seek_pending = 1;
	p->cur_pts = t;
	pthread_mutex_unlock(&p->lock);
}

void player_seek_abs(player_t *p, double t)
{
	pthread_mutex_lock(&p->lock);
	double cur = p->seek_pending ? p->seek_target : p->cur_pts;
	pthread_mutex_unlock(&p->lock);
	player_seek_rel(p, t - cur);
}

pl_state player_state(player_t *p)
{
	pthread_mutex_lock(&p->lock);
	pl_state s = p->state;
	pthread_mutex_unlock(&p->lock);
	return s;
}

const char *player_error(player_t *p) { return p->error; }

double player_time(player_t *p)
{
	pthread_mutex_lock(&p->lock);
	double t = p->cur_pts;
	pthread_mutex_unlock(&p->lock);
	return t;
}

double player_duration(player_t *p) { return p->duration; }

int player_buffering(player_t *p)
{
	pthread_mutex_lock(&p->lock);
	int b = p->state == PL_LOADING || p->seek_pending ||
		(p->vdec && p->state == PL_PLAYING && p->vq_len == 0 && !p->eof);
	pthread_mutex_unlock(&p->lock);
	return b;
}

void player_video_size(player_t *p, int *w, int *h)
{
	*w = p->vw;
	*h = p->vh;
}
