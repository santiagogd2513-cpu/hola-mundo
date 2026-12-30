#include "pinta.h"
#include <EGL/egl.h>
#include <EGL/eglext.h>
#include <GLES3/gl3.h>
#include <stdlib.h>
#include <string.h>
#include <turbojpeg.h>

/* ---------------------------------------------------------------- abrir el cuadro */

static bool planos(Imagen *im, int w, int h, const int *an, const int *al)
{
    for (int i = 0; i < 3; ++i) {
        const int paso = (an[i] + 31) & ~31;
        const size_t cabe = (size_t)paso * (size_t)al[i];
        if (cabe > im->cabe[i]) {
            free(im->plano[i]);
            im->plano[i] = malloc(cabe);
            im->cabe[i] = im->plano[i] ? cabe : 0;
            if (!im->plano[i]) return false;
        }
        im->ancho[i] = an[i];
        im->alto[i] = al[i];
        im->paso[i] = paso;
    }
    im->w = w;
    im->h = h;
    return true;
}

static bool abre_jpeg(Imagen *im, const uint8_t *d, uint32_t n)
{
    if (!im->tj && !(im->tj = tjInitDecompress())) return false;
    int w, h, sub, color;
    if (tjDecompressHeader3(im->tj, d, n, &w, &h, &sub, &color) && tjGetErrorCode(im->tj) != TJERR_WARNING) return false;
    if (w < 16 || h < 16 || w > 4096 || h > 4096 || sub < 0 || (color != TJCS_YCbCr && color != TJCS_GRAY)) return false;
    int an[3], al[3];
    for (int i = 0; i < 3; ++i) {
        an[i] = i && sub == TJSAMP_GRAY ? 1 : tjPlaneWidth(i, w, sub);
        al[i] = i && sub == TJSAMP_GRAY ? 1 : tjPlaneHeight(i, h, sub);
    }
    if (!planos(im, w, h, an, al)) return false;
    if (sub == TJSAMP_GRAY) im->plano[1][0] = im->plano[2][0] = 128;
    im->completo = true;
    im->m709 = false;
    if (tjDecompressToYUVPlanes(im->tj, d, n, im->plano, w, im->paso, h, TJFLAG_FASTDCT)) {
        if (tjGetErrorCode(im->tj) != TJERR_WARNING) return false;
        /* llegó medio dañado: si los demás vienen bien, este se salta; si ella los manda todos así, se muestran */
        if (im->limpios > 0) { --im->limpios; return false; }
    } else im->limpios = 60;
    return true;
}

bool im_abre(Imagen *im, const Modo *m, const uint8_t *d, uint32_t n, uint8_t matriz)
{
    if (m->formato == F_MJPEG) return abre_jpeg(im, d, n);
    const int w = (int)m->w & ~1, h = (int)m->h & ~1, paso = (int)m->w * (m->formato == F_NV12 ? 1 : 2);
    const int an[3] = {w, w / 2, w / 2}, al[3] = {h, m->formato == F_NV12 ? h / 2 : h, m->formato == F_NV12 ? h / 2 : h};
    if (n < (size_t)paso * m->h * (m->formato == F_NV12 ? 3u : 2u) / 2u || !planos(im, w, h, an, al)) return false;
    im->completo = false;
    im->m709 = matriz == 1;
    if (m->formato == F_NV12) {
        for (int y = 0; y < h; ++y) memcpy(im->plano[0] + y * im->paso[0], d + y * paso, (size_t)w);
        const uint8_t *c = d + (size_t)paso * m->h;
        for (int y = 0; y < h / 2; ++y) {
            uint8_t *restrict u = im->plano[1] + y * im->paso[1], *restrict v = im->plano[2] + y * im->paso[2];
            const uint8_t *restrict s = c + y * paso;
            for (int x = 0; x < w / 2; ++x) { u[x] = s[x * 2]; v[x] = s[x * 2 + 1]; }
        }
        return true;
    }
    const int l = m->formato == F_UYVY, k = !l;
    for (int y = 0; y < h; ++y) {
        uint8_t *restrict q = im->plano[0] + y * im->paso[0], *restrict u = im->plano[1] + y * im->paso[1], *restrict v = im->plano[2] + y * im->paso[2];
        const uint8_t *restrict s = d + y * paso;
        for (int x = 0; x < w / 2; ++x) {
            q[x * 2] = s[x * 4 + l];
            q[x * 2 + 1] = s[x * 4 + 2 + l];
            u[x] = s[x * 4 + k];
            v[x] = s[x * 4 + 2 + k];
        }
    }
    return true;
}

void im_acaba(Imagen *im)
{
    for (int i = 0; i < 3; ++i) free(im->plano[i]);
    if (im->tj) tjDestroy(im->tj);
    memset(im, 0, sizeof *im);
}

/* ---------------------------------------------------------------- pintarla */

static const char *const VS =
    "#version 300 es\n"
    "uniform vec4 caja;\n"                              /* cuánto ocupa y si va al revés */
    "out vec2 t;\n"
    "void main() {\n"
    "  vec2 e = vec2(float(gl_VertexID & 1), float(gl_VertexID >> 1));\n"
    "  t = vec2(e.x, caja.z > 0.5 ? e.y : 1.0 - e.y);\n"
    "  gl_Position = vec4((e * 2.0 - 1.0) * caja.xy, 0.0, 1.0);\n"
    "}\n";
static const char *const FS =
    "#version 300 es\n"
    "precision highp float;\n"
    "uniform sampler2D y, u, v;\n"
    "uniform vec4 ajuste;\n"                            /* resta y multiplica: brillo, color, y otra vez al final (negros) */
    "uniform float m709;\n"
    "in vec2 t;\n"
    "out vec4 sale;\n"
    "void main() {\n"
    "  float l = (texture(y, t).r - ajuste.x) * ajuste.y;\n"
    "  float b = (texture(u, t).r - 0.501961) * ajuste.z, r = (texture(v, t).r - 0.501961) * ajuste.z;\n"
    "  vec3 c = m709 > 0.5 ? vec3(l + 1.5748 * r, l - 0.1873 * b - 0.4681 * r, l + 1.8556 * b)\n"
    "                      : vec3(l + 1.402 * r, l - 0.344136 * b - 0.714136 * r, l + 1.772 * b);\n"
    "  if (ajuste.w > 0.5) c = (c - 0.062745) * 1.164384;\n"
    "  sale = vec4(clamp(c, 0.0, 1.0), 1.0);\n"
    "}\n";

static GLuint sombra(GLenum t, const char *c)
{
    const GLuint s = glCreateShader(t);
    glShaderSource(s, 1, &c, NULL);
    glCompileShader(s);
    return s;
}

bool pi_empieza(Pintor *p)
{
    memset(p, 0, sizeof *p);
    p->d = eglGetDisplay(EGL_DEFAULT_DISPLAY);
    if (!p->d || !eglInitialize(p->d, NULL, NULL)) return false;
    eglBindAPI(EGL_OPENGL_ES_API);
    EGLint a[] = {EGL_RENDERABLE_TYPE, EGL_OPENGL_ES3_BIT, EGL_SURFACE_TYPE, EGL_PBUFFER_BIT | EGL_WINDOW_BIT, EGL_RED_SIZE, 8, EGL_GREEN_SIZE, 8, EGL_BLUE_SIZE, 8,
                  EGL_ALPHA_SIZE, 8, 0x3142 /* EGL_RECORDABLE_ANDROID */, 1, EGL_NONE};
    EGLint n = 0;
    if (!eglChooseConfig(p->d, a, &p->cfg, 1, &n) || !n) {
        a[12] = EGL_NONE;
        if (!eglChooseConfig(p->d, a, &p->cfg, 1, &n) || !n) {
            a[3] = EGL_PBUFFER_BIT;
            if (!eglChooseConfig(p->d, a, &p->cfg, 1, &n) || !n) return false;
        }
    }
    p->ctx = eglCreateContext(p->d, p->cfg, EGL_NO_CONTEXT, (EGLint[]){EGL_CONTEXT_CLIENT_VERSION, 3, EGL_NONE});
    p->nada = eglCreatePbufferSurface(p->d, p->cfg, (EGLint[]){EGL_WIDTH, 8, EGL_HEIGHT, 8, EGL_NONE});
    if (!p->ctx || !p->nada || !eglMakeCurrent(p->d, p->nada, p->nada, p->ctx)) return false;
    p->hora = eglGetProcAddress("eglPresentationTimeANDROID");
    const GLuint vs = sombra(GL_VERTEX_SHADER, VS), fs = sombra(GL_FRAGMENT_SHADER, FS);
    p->prog = glCreateProgram();
    glAttachShader(p->prog, vs);
    glAttachShader(p->prog, fs);
    glLinkProgram(p->prog);
    glDeleteShader(vs);
    glDeleteShader(fs);
    GLint bien = 0;
    glGetProgramiv(p->prog, GL_LINK_STATUS, &bien);
    if (!bien) return false;
    glUseProgram(p->prog);
    glUniform1i(glGetUniformLocation(p->prog, "y"), 0);
    glUniform1i(glGetUniformLocation(p->prog, "u"), 1);
    glUniform1i(glGetUniformLocation(p->prog, "v"), 2);
    p->u_caja = glGetUniformLocation(p->prog, "caja");
    p->u_ajuste = glGetUniformLocation(p->prog, "ajuste");
    p->u_709 = glGetUniformLocation(p->prog, "m709");
    glGenTextures(3, p->tex);
    glGenVertexArrays(1, &p->vao);
    glBindVertexArray(p->vao);
    glDisable(GL_DITHER);
    return true;
}

void pi_acaba(Pintor *p)
{
    if (!p->d) return;
    eglMakeCurrent(p->d, EGL_NO_SURFACE, EGL_NO_SURFACE, EGL_NO_CONTEXT);
    if (p->nada) eglDestroySurface(p->d, p->nada);
    if (p->ctx) eglDestroyContext(p->d, p->ctx);
    eglReleaseThread();
    memset(p, 0, sizeof *p);
}

void *pi_ventana(Pintor *p, void *v, bool todos)
{
#ifdef PRUEBA
    EGLSurface s = eglCreatePbufferSurface(p->d, p->cfg, (EGLint[]){EGL_WIDTH, ((int *)v)[0], EGL_HEIGHT, ((int *)v)[1], EGL_NONE});
#else
    EGLSurface s = eglCreateWindowSurface(p->d, p->cfg, (EGLNativeWindowType)v, NULL);
#endif
    if (s == EGL_NO_SURFACE) return NULL;
    if (eglMakeCurrent(p->d, s, s, p->ctx)) eglSwapInterval(p->d, todos);
    eglMakeCurrent(p->d, p->nada, p->nada, p->ctx);
    return s;
}

void pi_quita(Pintor *p, void *s)
{
    if (!s) return;
    eglMakeCurrent(p->d, p->nada, p->nada, p->ctx);
    eglDestroySurface(p->d, s);
}

void pi_sube(Pintor *p, const Imagen *im)
{
    glPixelStorei(GL_UNPACK_ALIGNMENT, 1);
    for (int i = 0; i < 3; ++i) {
        glActiveTexture(GL_TEXTURE0 + (GLenum)i);
        glBindTexture(GL_TEXTURE_2D, p->tex[i]);
        glPixelStorei(GL_UNPACK_ROW_LENGTH, im->paso[i]);
        if (p->tw[i] != im->ancho[i] || p->th[i] != im->alto[i]) {
            p->tw[i] = im->ancho[i];
            p->th[i] = im->alto[i];
            glTexImage2D(GL_TEXTURE_2D, 0, GL_R8, im->ancho[i], im->alto[i], 0, GL_RED, GL_UNSIGNED_BYTE, im->plano[i]);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MIN_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_MAG_FILTER, GL_LINEAR);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_S, GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D, GL_TEXTURE_WRAP_T, GL_CLAMP_TO_EDGE);
        } else glTexSubImage2D(GL_TEXTURE_2D, 0, 0, 0, im->ancho[i], im->alto[i], GL_RED, GL_UNSIGNED_BYTE, im->plano[i]);
    }
    glPixelStorei(GL_UNPACK_ROW_LENGTH, 0);
    p->completo = im->completo;
    p->m709 = im->m709;
    p->hay = true;
}

static void dibuja(Pintor *p, int w, int h, double forma, bool llena, bool negros, bool reves)
{
    glViewport(0, 0, w, h);
    glClearColor(0, 0, 0, 1);
    glClear(GL_COLOR_BUFFER_BIT);
    if (!p->hay || w < 1 || h < 1) return;
    const double ventana = (double)w / h;
    double x = 1, y = 1;
    if ((forma > ventana) == llena) x = forma / ventana;
    else y = ventana / forma;
    glUniform4f(p->u_caja, (float)x, (float)y, reves ? 1.f : 0.f, 0.f);
    if (p->completo) glUniform4f(p->u_ajuste, 0.f, 1.f, 1.f, negros ? 1.f : 0.f);
    else glUniform4f(p->u_ajuste, 16.f / 255.f, 255.f / 219.f, 255.f / 224.f, negros ? 1.f : 0.f);
    glUniform1f(p->u_709, p->m709 ? 1.f : 0.f);
    glDrawArrays(GL_TRIANGLE_STRIP, 0, 4);
}

bool pi_pinta(Pintor *p, void *s, double forma, bool llena, bool negros, uint64_t hora)
{
    if (!eglMakeCurrent(p->d, s, s, p->ctx)) return false;
    EGLint w = 0, h = 0;
    eglQuerySurface(p->d, s, EGL_WIDTH, &w);
    eglQuerySurface(p->d, s, EGL_HEIGHT, &h);
    dibuja(p, w, h, forma, llena, negros, false);
#ifdef PRUEBA
    extern void prueba_mira(int w, int h, uint64_t hora);
    prueba_mira(w, h, hora);
#endif
    if (hora && p->hora) ((EGLBoolean (*)(EGLDisplay, EGLSurface, int64_t))p->hora)(p->d, s, (int64_t)hora);
    return eglSwapBuffers(p->d, s) == EGL_TRUE;
}

uint8_t *pi_foto(Pintor *p, int w, int h, bool negros, unsigned long *n)
{
    if (!p->hay) return NULL;
    eglMakeCurrent(p->d, p->nada, p->nada, p->ctx);
    GLuint t, f;
    glActiveTexture(GL_TEXTURE3);
    glGenTextures(1, &t);
    glBindTexture(GL_TEXTURE_2D, t);
    glTexStorage2D(GL_TEXTURE_2D, 1, GL_RGBA8, w, h);
    glGenFramebuffers(1, &f);
    glBindFramebuffer(GL_FRAMEBUFFER, f);
    glFramebufferTexture2D(GL_FRAMEBUFFER, GL_COLOR_ATTACHMENT0, GL_TEXTURE_2D, t, 0);
    uint8_t *d = malloc((size_t)w * (size_t)h * 4), *r = NULL;
    if (d && glCheckFramebufferStatus(GL_FRAMEBUFFER) == GL_FRAMEBUFFER_COMPLETE) {
        dibuja(p, w, h, (double)w / h, false, negros, true);
        glPixelStorei(GL_PACK_ALIGNMENT, 1);
        glReadPixels(0, 0, w, h, GL_RGBA, GL_UNSIGNED_BYTE, d);
        tjhandle c = tjInitCompress();
        *n = 0;
        if (c && tjCompress2(c, d, w, 0, h, TJPF_RGBA, &r, n, TJSAMP_444, 95, 0)) { tjFree(r); r = NULL; }
        if (c) tjDestroy(c);
    }
    free(d);
    glBindFramebuffer(GL_FRAMEBUFFER, 0);
    glDeleteFramebuffers(1, &f);
    glDeleteTextures(1, &t);
    return r;
}

void pi_foto_suelta(uint8_t *d) { tjFree(d); }
