# Spotify 360 prototype

Primer arranque y canal de compilación para una aplicación de música en Xbox 360 con RGH/JTAG.

## Resultado actual

La aplicación:

- se compila como código PowerPC con el SDK comunitario [xenosworks/xsdk](https://github.com/xenosworks/xsdk);
- genera un contenedor real `spotify360.xex`;
- muestra el arranque de xsdk y una pantalla oscura a 720p;
- se cierra de forma limpia con el botón **Back**.

Todavía no incluye autenticación ni reproducción de Spotify. Este objetivo inicial comprueba toda la ruta de compilación antes de integrar red, OAuth, interfaz y audio.

## Compilación automática

El workflow `.github/workflows/spotify360-xex.yml` se ejecuta con cada cambio de esta rama o manualmente desde **Actions**.

Al terminar:

1. abre la ejecución **Build Spotify 360 XEX**;
2. entra en **Artifacts**;
3. descarga **spotify360-xex**;
4. dentro estarán `spotify360.xex` y su suma SHA-256.

El workflow fija una revisión concreta de xsdk, construye su toolchain comunitario `powerpc-xsdk-elf`, compila el título y comprueba que el archivo tenga la cabecera `XEX2`.

## Consola compatible

El `.xex` está pensado para una Xbox 360 con RGH o JTAG y un dashboard capaz de iniciar homebrew. Copia el archivo a una carpeta propia en el disco de la consola y ejecútalo desde el explorador del dashboard.
