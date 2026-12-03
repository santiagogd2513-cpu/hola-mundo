# Sala 360 · Fase 1

Aplicación homebrew para Xbox 360 con RGH/JTAG. El menú incluye Inicio, Buscar,
Biblioteca, Reproducción y Ajustes. La cruceta mueve el foco, A selecciona,
B vuelve y Back cierra la aplicación. Buscar, Biblioteca y Reproducción muestran
su estado actual mientras se integran sus funciones.

Para cerrar sesión, entra en **Ajustes**, baja al último botón **Desvincular
cuenta** y confirma la acción.

## Compilar

GitHub Actions construye `spotify360.xex` para PowerPC con el SDK comunitario
xsdk y comprueba la cabecera XEX2. Descarga el artefacto `spotify360-xex` de una
ejecución exitosa y copia el XEX a una carpeta de la consola.

## Habilitar la vinculación

El servicio de vinculación se ejecuta en un equipo de la misma red que la
consola. El celular usa un origen HTTPS cuyo proxy dirige las rutas `/link` y
`/callback` a `127.0.0.1:8765` del equipo que ejecuta el servicio. Desactiva el
registro de URLs completas para estas rutas en el proxy. El puerto 8766 es
exclusivo de la red local y no se reenvía a Internet.

1. Registra una app Web API en el [panel de Spotify](https://developer.spotify.com/dashboard).
   Añade la URL exacta `https://tu-dominio/callback` a sus redirect URIs.
   Spotify exige Premium al propietario de una app en modo desarrollo.
   Las demás cuentas de prueba deben estar autorizadas en el panel.
2. Instala las dependencias y ejecuta el servicio desde esta carpeta:

   ```sh
   python3 -m venv .venv
   .venv/bin/python -m pip install -r requirements.txt
   SPOTIFY_CLIENT_ID='id-de-la-app' \
   SPOTIFY360_ORIGIN='https://tu-dominio' \
   SPOTIFY360_LAN_IP='192.168.1.20' \
   .venv/bin/python bridge.py
   ```

3. Junto a `spotify360.xex`, crea `bridge.txt` con la IP privada del equipo que
   ejecuta el servicio, por ejemplo `192.168.1.20`.
4. Abre Sala 360 y selecciona **Vincular cuenta** en Inicio, o **Cuenta de
   Spotify** en Ajustes. Selecciona **Generar código QR**, escanéalo y autoriza
   el acceso en Spotify.

El QR vence a los cinco minutos. El servicio usa OAuth con PKCE y comprueba la
cuenta mediante la API oficial de Spotify. La consola solo recibe el QR y el
estado de la vinculación. Los tokens se quedan en la memoria del servicio.
Sala 360 guarda un identificador de sesión junto al XEX para recuperar la
vinculación al volver a abrir la app. La sesión dura hasta doce horas y termina
si desvinculas la cuenta o reinicias el servicio.
Para revocar también el permiso concedido en Spotify, usa la
[página de aplicaciones de tu cuenta](https://www.spotify.com/account/apps/).
