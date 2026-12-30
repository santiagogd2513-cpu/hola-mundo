/* La puerta entre Kotlin (com.bdcaptura.Nativo) y lo de acá. */
#include "captura.h"
#include <android/native_window_jni.h>
#include <jni.h>
#include <stdlib.h>

typedef struct { Captura *c; ANativeWindow *v[2]; } Todo;
#define F(tipo, nombre, ...) JNIEXPORT tipo JNICALL Java_com_bdcaptura_Nativo_##nombre(JNIEnv *e, jobject yo, ##__VA_ARGS__)
#define T(h) ((Todo *)(intptr_t)(h))

F(jlong, abre, jint fd, jbyteArray d, jint modo, jboolean sonido)
{
    Todo *t = calloc(1, sizeof *t);
    Usb *u = usb_de_android(fd);
    if (!t || !u) { free(t); return 0; }
    const jsize n = (*e)->GetArrayLength(e, d);
    jbyte *b = (*e)->GetByteArrayElements(e, d, NULL);
    t->c = cap_abre(u, (const uint8_t *)b, (size_t)n, modo, sonido);
    (*e)->ReleaseByteArrayElements(e, d, b, JNI_ABORT);
    if (!t->c) { free(t); return 0; }
    so_abre_salida(cap_audio(t->c));
    return (jlong)(intptr_t)t;
}

F(void, cierra, jlong h)
{
    Todo *t = T(h);
    if (!t) return;
    Audio *a = cap_audio(t->c);
    so_cierra_entrada(a);
    so_cierra_salida(a);
    cap_cierra(t->c);
    for (int i = 0; i < 2; ++i) if (t->v[i]) ANativeWindow_release(t->v[i]);
    free(t);
}

static jboolean ventana(JNIEnv *e, Todo *t, int i, jobject s)
{
    ANativeWindow *v = s ? ANativeWindow_fromSurface(e, s) : NULL;
    bool bien = !s || v;
    if (i) { if (!cap_graba(t->c, v)) bien = false; }
    else cap_pantalla(t->c, v);
    if (t->v[i]) ANativeWindow_release(t->v[i]);
    t->v[i] = v;
    return bien;
}
F(void, pantalla, jlong h, jobject s) { ventana(e, T(h), 0, s); }
F(jboolean, graba, jlong h, jobject s) { return ventana(e, T(h), 1, s); }

F(void, modo, jlong h, jint m) { cap_modo(T(h)->c, m); }
F(void, imagen, jlong h, jboolean llena, jboolean llega, jboolean negros) { cap_imagen(T(h)->c, llena, llega, negros); }
F(void, volumen, jlong h, jint v) { cap_audio(T(h)->c)->volumen = (uint32_t)v; }

F(jint, tamano, jlong h) { int w, a; cap_tamano(T(h)->c, &w, &a); return w << 16 | a; }

F(jbyteArray, foto, jlong h)
{
    unsigned long n = 0;
    uint8_t *f = cap_foto(T(h)->c, &n);
    if (!f) return NULL;
    jbyteArray r = (*e)->NewByteArray(e, (jsize)n);
    if (r) (*e)->SetByteArrayRegion(e, r, 0, (jsize)n, (const jbyte *)f);
    pi_foto_suelta(f);
    return r;
}

/* d: memoria directa; devuelve cuántos cuadros de sonido quedaron y deja la hora en t[0] */
F(jint, oye, jlong h, jobject d, jint n, jlongArray t)
{
    uint64_t hora = 0;
    const uint32_t r = cap_oye(T(h)->c, (*e)->GetDirectBufferAddress(e, d), (uint32_t)n, &hora);
    const jlong j = (jlong)hora;
    if (r) (*e)->SetLongArrayRegion(e, t, 0, 1, &j);
    return (jint)r;
}

/* el parlante o los audífonos cambiaron: abrir la salida otra vez */
F(void, revive, jlong h) { Audio *a = cap_audio(T(h)->c); so_cierra_salida(a); so_abre_salida(a); }

/* el sonido por el camino de Android. Primero se suelta la capturadora (aparato < 0) y, cuando Android la encuentra, se abre */
F(jboolean, android, jlong h, jint aparato)
{
    Captura *c = T(h)->c;
    if (aparato < 0) { cap_suelta_sonido(c); return true; }
    if (cap_audio(c)->fuente != SO_ANDROID) return false;       /* todavía lo tiene el USB: nunca los dos a la vez */
    so_cierra_entrada(cap_audio(c));
    return so_abre_entrada(cap_audio(c), aparato);
}

F(void, estado, jlong h, jlongArray d)
{
    int64_t x[D_CUANTOS];
    cap_estado(T(h)->c, x);
    (*e)->SetLongArrayRegion(e, d, 0, D_CUANTOS, (const jlong *)x);
}

/* de a 6 por modo: ancho, alto, cuadros por segundo, formato, interfaz, índice. Sirve también sin abrir nada */
F(jintArray, modos, jbyteArray d)
{
    Aparato *a = malloc(sizeof *a);
    const jsize n = (*e)->GetArrayLength(e, d);
    jbyte *b = (*e)->GetByteArrayElements(e, d, NULL);
    uvc_lee(a, (const uint8_t *)b, (size_t)n);
    (*e)->ReleaseByteArrayElements(e, d, b, JNI_ABORT);
    jintArray r = (*e)->NewIntArray(e, (jsize)a->modos * 6);
    for (uint32_t i = 0; i < a->modos; ++i) {
        const Modo *m = &a->modo[i];
        const jint q[6] = {(jint)m->w, (jint)m->h, (jint)uvc_fps(m), m->formato, m->interfaz, (jint)i};
        (*e)->SetIntArrayRegion(e, r, (jsize)i * 6, 6, q);
    }
    free(a);
    return r;
}
