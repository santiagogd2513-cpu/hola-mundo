# LibertyV para Android

Versión para Android de **LibertyV r47**, el explorador de archivos RPF de Grand Theft Auto V
para **Xbox 360** y **PlayStation 3**. Es una reescritura en Kotlin, porque el original era un
programa de Windows (.NET con ventanas WinForms y DLL nativas) que no puede funcionar en Android.

## Fase 1: ver y extraer

- Cargar la clave (`key_xbox360.dat` / `key_ps3.dat`). Se comprueba por MD5 igual que el original
  y se guarda dentro de la app. **La app no incluye ninguna clave.**
- Abrir un `.rpf`. La consola se detecta sola por la cabecera.
- Navegar por las carpetas, buscar en todo el RPF y abrir RPF que estén dentro de otro RPF.
- Exportar un archivo o una carpeta entera (descifrado y descomprimido).
- Recursos (`.xft`, `.xtd`, `.xsc`, `.cft`…) en tres modos, como el original: RSC7, SYS + GFX o tal cual.
- Audio `.awc`: escuchar las pistas y exportarlas a `.wav`.
- «Editar AWC ya existente»: cambiar las pistas (o la canción) de un `.awc` suelto de Xbox 360 y guardarlo, sin abrir un RPF.
- «Crear AWC desde cero»: una canción de radio en estéreo (`AwcSong`) o un AWC de efectos con varias pistas (`AwcBuilder`).
- Ver el contenido de un archivo (texto o hexadecimal).

## Fase 2: editar y guardar

- **Importar archivos** o una **carpeta entera** en la carpeta actual (menú ⋮). Para cada archivo
  se elige añadir/reemplazar u omitir y si se comprime. Por defecto se sigue la regla de LibertyV:
  se comprime todo salvo `.rpf`, `.awc`, `.bik`, `.xpm`, `.cpm` y archivos de 256 bytes o menos.
- Los archivos **RSC7** (exportados en modo RSC7) se detectan y se guardan como recursos.
- **Reemplazar** un archivo, **renombrar**, **borrar** (mantén pulsado para seleccionar varios)
  y **crear carpetas**.
- **Guardar** encima del original o **Guardar como** otro archivo. Antes de escribir, el RPF nuevo
  se vuelve a abrir y se comprueba que cada archivo importado se lee igual (descifrado y
  descomprimido). Si algo no cuadra, no se guarda.
- **RPF dentro de RPF**: se editan y con «Aplicar cambios al RPF padre» se meten en el padre.
- **Guardar sin mover nada** (RPF de más de 100 MB, como `vehicles.rpf` o las partes del disco de instalación):
  lo que no cambió se queda donde estaba, byte a byte; lo cambiado va en el hueco de su original si cabe (o si era lo
  último del archivo, que puede crecer) y si no, al final. Solo se reescribe la tabla. Es rápido y el archivo cambia
  en muy pocos sitios: así BD Files manda a la consola (FTP 360 V2.0) solo esos trozos. Un RPF grande dentro de otro
  también se guarda así al «Aplicar cambios al RPF padre». La primera vez el RPF de dentro suele no caber en su hueco
  y se va al final del de fuera; desde ahí ya es lo último y crece en su sitio.

Igual que LibertyV: los archivos que no cambias se copian byte a byte; los nuevos comprimidos
se comprimen (LZX en Xbox 360, Deflate en PS3) **y se cifran**; los scripts (`.xsc`/`.csc`)
siempre van cifrados; los nombres de cada carpeta se guardan ordenados.

## Cómo está hecho

| Parte | Original (Windows) | Android |
|---|---|---|
| Interfaz | WinForms | Jetpack Compose |
| Cifrado | AES-256 ECB (.NET) | AES-256 ECB (javax.crypto) |
| Compresión PS3 | DeflateStream | `java.util.zip.Inflater` |
| Compresión Xbox 360 | `lzx.dll` / `xcompress.dll` | Decodificador LZX propio en Kotlin |
| Audio XMA2 / MP3 | `libav_wrapper.dll` | FFmpeg mínimo compilado con el NDK |

- `core/`: librería en Kotlin puro (RPF7, AES, LZX, AWC). Se prueba en el ordenador:
  `gradle -PcoreOnly=true :core:test`
- `app/`: la aplicación Android. El código nativo de audio está en `app/src/main/cpp/`.
- `scripts/build-ffmpeg.sh`: compila FFmpeg solo con los decodificadores XMA1/XMA2/MP3.

El LZX se comprobó contra libmspack, una implementación de referencia independiente.

## Compilar

GitHub Actions (`.github/workflows/android.yml`) compila el APK en cada push que toque
`libertyv-android/`. El APK se descarga desde la pestaña **Actions** → la ejecución →
**Artifacts** → `LibertyV-android`.

En local hace falta el SDK de Android con NDK 27, y ejecutar antes `scripts/build-ffmpeg.sh`.

`app/debug.keystore` es una clave de firma de depuración (contraseña `android`). Está en el
repositorio para que cada APK nuevo se instale encima del anterior sin tener que desinstalar.
No es un secreto.

FFmpeg se distribuye bajo licencia LGPL 2.1.
