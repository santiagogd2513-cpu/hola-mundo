/* USB por el camino directo de Linux (usbfs): Android no tiene otra forma de leer transferencias isócronas, que son las de video y sonido. */
#include "usb.h"
#include <errno.h>
#include <linux/usbdevice_fs.h>
#include <poll.h>
#include <stdlib.h>
#include <sys/ioctl.h>

typedef struct { Usb u; int fd; } Real;

static int hace(int fd, unsigned long que, void *con)
{
    int r;
    do r = ioctl(fd, que, con); while (r < 0 && errno == EINTR);
    return r < 0 ? -errno : r;
}

static int control(Usb *u, uint8_t tipo, uint8_t pide, uint16_t valor, uint16_t indice, void *d, uint16_t largo)
{
    struct usbdevfs_ctrltransfer c = {tipo, pide, valor, indice, largo, 1500, d};
    return hace(((Real *)u)->fd, USBDEVFS_CONTROL, &c);
}

static int reclama(Usb *u, int i)
{
    const int fd = ((Real *)u)->fd;
    struct usbdevfs_ioctl quita = {i, USBDEVFS_DISCONNECT, NULL};      /* si Android ya la estaba usando (el sonido), que la suelte */
    hace(fd, USBDEVFS_IOCTL, &quita);
    return hace(fd, USBDEVFS_CLAIMINTERFACE, &i);
}

static int suelta(Usb *u, int i)
{
    const int fd = ((Real *)u)->fd;
    const int r = hace(fd, USBDEVFS_RELEASEINTERFACE, &i);
    struct usbdevfs_ioctl pon = {i, USBDEVFS_CONNECT, NULL};
    hace(fd, USBDEVFS_IOCTL, &pon);
    return r;
}

static int alterna(Usb *u, int i, int cual)
{
    struct usbdevfs_setinterface s = {(unsigned)i, (unsigned)cual};
    return hace(((Real *)u)->fd, USBDEVFS_SETINTERFACE, &s);
}

static int destranca(Usb *u, uint8_t punto) { unsigned p = punto; return hace(((Real *)u)->fd, USBDEVFS_CLEAR_HALT, &p); }

static int manda(Usb *u, Pedido *p)
{
    struct usbdevfs_urb *b = p->suyo;
    if (!b) {
        b = p->suyo = calloc(1, sizeof *b + p->paquetes * sizeof *b->iso_frame_desc);
        if (!b) return -ENOMEM;
    }
    b->type = p->tipo == USB_ISO ? USBDEVFS_URB_TYPE_ISO : USBDEVFS_URB_TYPE_BULK;
    b->flags = p->tipo == USB_ISO ? USBDEVFS_URB_ISO_ASAP : 0;
    b->endpoint = p->punto;
    b->buffer = p->datos;
    b->buffer_length = (int)p->largo;
    b->number_of_packets = (int)p->paquetes;
    b->usercontext = p;
    b->status = b->actual_length = b->error_count = 0;
    for (uint32_t i = 0; i < p->paquetes; ++i) {
        b->iso_frame_desc[i].length = p->cada;
        b->iso_frame_desc[i].actual_length = b->iso_frame_desc[i].status = 0;
    }
    return hace(((Real *)u)->fd, USBDEVFS_SUBMITURB, b);
}

static int cancela(Usb *u, Pedido *p) { return p->suyo ? hace(((Real *)u)->fd, USBDEVFS_DISCARDURB, p->suyo) : 0; }

static int recoge(Usb *u, Pedido **cual, int ms)
{
    const int fd = ((Real *)u)->fd;
    for (int vez = 0; vez < 2; ++vez) {
        struct usbdevfs_urb *b = NULL;
        const int r = hace(fd, USBDEVFS_REAPURBNDELAY, &b);
        if (!r && b) {
            Pedido *p = b->usercontext;
            p->estado = b->status;
            p->llego = (uint32_t)b->actual_length;
            for (uint32_t i = 0; i < p->paquetes; ++i) {
                p->p[i].llego = b->iso_frame_desc[i].actual_length;
                p->p[i].estado = (int32_t)b->iso_frame_desc[i].status;
            }
            *cual = p;
            return 1;
        }
        if (r != -EAGAIN) return r ? r : -EIO;
        if (vez) break;
        struct pollfd q = {fd, POLLOUT, 0};
        if (poll(&q, 1, ms) <= 0) return 0;
        if ((q.revents & (POLLERR | POLLHUP)) && !(q.revents & POLLOUT)) return -ENODEV;
    }
    return 0;
}

static void cierra(Usb *u) { free(u); }

Usb *usb_de_android(int fd)
{
    Real *r = calloc(1, sizeof *r);
    if (!r) return NULL;
    r->u = (Usb){control, reclama, suelta, alterna, destranca, manda, cancela, recoge, cierra};
    r->fd = fd;
    return &r->u;
}

Pedido *pedido_nuevo(uint8_t tipo, uint8_t punto, uint32_t largo, uint32_t paquetes)
{
    Pedido *p = calloc(1, sizeof *p);
    if (!p) return NULL;
    p->tipo = tipo;
    p->punto = punto;
    p->paquetes = paquetes;
    p->cada = paquetes ? largo : 0;
    p->largo = paquetes ? largo * paquetes : largo;
    p->datos = malloc(p->largo);
    p->p = paquetes ? calloc(paquetes, sizeof *p->p) : NULL;
    if (!p->datos || (paquetes && !p->p)) { pedido_borra(p); return NULL; }
    return p;
}

void pedido_borra(Pedido *p)
{
    if (!p) return;
    free(p->datos);
    free(p->p);
    free(p->suyo);
    free(p);
}
