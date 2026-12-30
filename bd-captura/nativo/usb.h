/* Lo mínimo de USB que necesita la capturadora. Es una tabla de funciones para poder probar todo con una capturadora de mentiras. */
#pragma once
#include <stdbool.h>
#include <stdint.h>

enum { USB_ISO, USB_BULTO };

typedef struct Pedido Pedido;
struct Pedido {
    uint8_t *datos;
    void (*listo)(Pedido *);        /* lo llama el hilo del USB; si devuelve con «quieto» en false, se vuelve a pedir solo */
    void *de;
    int32_t estado;                 /* 0 bien; si no, el error */
    uint32_t largo, llego;          /* bultos: pedido y recibido */
    uint32_t paquetes, cada;        /* iso: cuántos y de qué tamaño (van seguidos en datos) */
    struct { uint32_t llego; int32_t estado; } *p;
    uint8_t punto, tipo;
    bool volando, quieto;
    void *suyo;                     /* lo del que lo implementa */
};

typedef struct Usb Usb;
struct Usb {
    int (*control)(Usb *, uint8_t tipo, uint8_t pide, uint16_t valor, uint16_t indice, void *, uint16_t largo);      /* bytes, o -errno */
    int (*reclama)(Usb *, int interfaz);
    int (*suelta)(Usb *, int interfaz);
    int (*alterna)(Usb *, int interfaz, int cual);
    int (*destranca)(Usb *, uint8_t punto);
    int (*manda)(Usb *, Pedido *);
    int (*cancela)(Usb *, Pedido *);
    int (*recoge)(Usb *, Pedido **, int ms);        /* 1: hay uno; 0: se acabó el tiempo; negativo: ya no está el aparato */
    void (*cierra)(Usb *);
};

Usb *usb_de_android(int fd);        /* el archivo que presta UsbDeviceConnection; no lo cierra */
Pedido *pedido_nuevo(uint8_t tipo, uint8_t punto, uint32_t largo, uint32_t paquetes);
void pedido_borra(Pedido *);
