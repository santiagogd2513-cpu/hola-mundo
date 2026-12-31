/* FTP 360: el protocolo, igual en la Xbox y en Linux. */
#ifndef FTP_H
#define FTP_H

#include "platform.h"

typedef struct {
    char user[64], password[64];
    uint16_t port;
    bool read_only;
} FtpConfig;

extern FtpConfig ftp_config;

/* Lee un ftp.ini ya cargado en memoria (lo modifica). */
void ftp_config_text(char *text);
/* Abre el puerto y atiende clientes; no vuelve. */
void ftp_serve(void);

#endif
