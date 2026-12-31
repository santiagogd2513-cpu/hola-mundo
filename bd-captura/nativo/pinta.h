/* La imagen: de lo que manda la capturadora a la pantalla del celular y, si se graba, al que comprime el video. Todo en un solo hilo. */
#pragma once
#include "uvc.h"

typedef struct {
    uint8_t *plano[3];
    int ancho[3], alto[3], paso[3];
    size_t cabe[3];
    int w, h;
    bool completo, m709;            /* completo: brillo de 0 a 255 (MJPEG); si no, de 16 a 235 */
    void *tj;
    int limpios;
} Imagen;
bool im_abre(Imagen *im, const Modo *m, const uint8_t *d, uint32_t n, uint8_t matriz);         /* false: ese cuadro no sirve */
void im_acaba(Imagen *im);

typedef struct {
    void *d, *ctx, *cfg, *nada;     /* EGL */
    unsigned prog, tex[3], vao;
    int tw[3], th[3];
    int u_caja, u_ajuste, u_709;
    bool hay;                       /* ya hay una imagen subida */
    bool completo, m709;
    void (*hora)(void);             /* eglPresentationTimeANDROID */
} Pintor;
bool pi_empieza(Pintor *p);
void pi_acaba(Pintor *p);
void *pi_ventana(Pintor *p, void *ventana, bool todos);         /* todos: no saltarse ninguno (para grabar); si no, siempre el último. NULL si no se pudo */
void pi_quita(Pintor *p, void *s);
void pi_sube(Pintor *p, const Imagen *im);
/* forma: ancho/alto con que se ve la imagen; llena: tapar toda la ventana cortando los bordes; negros: estirar los negros lavados */
bool pi_pinta(Pintor *p, void *s, double forma, bool llena, bool negros, uint64_t hora);
uint8_t *pi_foto(Pintor *p, int w, int h, bool negros, unsigned long *n);        /* un JPEG; se suelta con pi_foto_suelta */
void pi_foto_suelta(uint8_t *);
