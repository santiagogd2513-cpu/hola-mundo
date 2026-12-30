# BD Captura

App para Android que muestra, deja oír y graba lo que entra por una capturadora de video USB. Hermana de BD Files. Sin anuncios, compras ni internet.

- **Imagen**: siempre pinta el último cuadro completo, sin fila. Ancha (16:9) aunque la capturadora mande 4:3; se puede llenar la pantalla o ver tal como llega.
- **Sonido**: directo de la capturadora al parlante por el camino rápido de Android (AAudio). Se guardan unos 22 ms y se pone al día solo.
- **Grabar** (MP4, solo el juego, con sonido) y **foto**. Pasa a otro archivo antes de los 4 GB.
- **Calidad** automática o la que se escoja de las que ofrece la capturadora. Si una no da imagen, prueba las demás.
- **Informe** de texto para cuando algo falla.

## Cómo está hecha

`nativo/` (C): `usb` habla con el aparato por usbfs, porque Android no tiene transferencias isócronas en Java; `uvc` lee lo que sabe hacer y arma los cuadros; `sonido`; `pinta` (libjpeg-turbo y OpenGL); `captura` junta todo; `jni`.
`app/` (Kotlin): `Motor` (permisos, conexión, estado, informe), `Grabadora` (MediaCodec) y `Pantalla` (Compose).

`nativo/arma.sh` compila la biblioteca y la deja en `app/src/main/jniLibs`, donde ya va compilada; después `gradle :app:assembleRelease`.

## Pruebas

- `nativo/pruebas/todas.sh`: todo el camino en el computador con capturadoras de mentiras (comprimidas, sin comprimir, por bulto, MS2109, cable malo, desconexiones, relojes distintos), también con revisión de memoria.
- `nativo/pruebas/arm.sh`: lo mismo que corre en el celular, en un procesador ARM de mentiras.
- `gradle :app:testDebugUnitTest`: grabadora, conexión y pantallas.

Abre las imágenes con [libjpeg-turbo](https://libjpeg-turbo.org) 2.1.5 (licencias IJG y BSD de 3 cláusulas). This software is based in part on the work of the Independent JPEG Group.
