# BD Files

Gestor de archivos para Android. Autor: **Santiago**.

Tema oscuro con rosa, violeta, púrpura, morado claro y cian.

## Qué hace

**Explorador**
- Vista en lista, con miniaturas de fotos, vídeos y PDF, icono de los APK y el icono
  de dentro de los `.jar` (los mods de Minecraft suelen llevar `pack.png`).
- Pestañas (hasta 14, se pueden apagar en los ajustes).
- Tamaños precisos: 2 decimales en KB y MB, 3 en GB, cortados sin redondear hacia arriba.
  En la ficha (Info) salen también los bytes exactos, y en las carpetas se suma todo
  su contenido, subcarpetas incluidas.
- Búsqueda en todo el dispositivo, no solo en la carpeta actual.
- **Seleccionar por rango**: con algo ya seleccionado, mantener presionado otro archivo
  marca todo lo que hay entre el último que se tocó y ese, hacia arriba o hacia abajo.
- Barra de ruta con migas para saltar a cualquier carpeta de arriba.
- Anclar carpetas (salen las primeras de la lista) y favoritos.
- Atajos a carpetas, con los habituales ya puestos.

**En el selector de Android**
- BD Files sale como ubicación en el selector del sistema (menú lateral ☰ → «BD Files»), igual que Drive o
  Dropbox. Sirve cuando otra app pide **elegir una carpeta** («Usar esta carpeta») o un archivo: se ve todo el
  almacenamiento interno, también la raíz y Download (que el selector de Android no deja elegir), y las memorias
  en Android 11 o más. Funciona aunque el «Almacenamiento interno» del sistema salga vacío. Necesita el permiso de
  todos los archivos.
- Las apps que se lo piden directamente a BD Files (LibertyV) abren el explorador entero para **elegir carpeta**
  o **guardar un archivo**: abajo salen «Guardar aquí» y «Crear carpeta» (igual que al extraer en otra carpeta). La carpeta o el archivo se entregan desde esa misma
  ubicación, con permiso de lectura y escritura, así que funciona aunque el selector de Android esté desactivado.
  Al guardar nunca se pisa un archivo: si ya existe, se guarda como «nombre (1)».

**Operaciones**
- Copiar, mover, renombrar, borrar, crear carpetas y archivos.
- **Verificación**: al copiar o mover se calcula la huella (CRC32) de lo leído y se
  vuelve a leer el destino para comprobar que coincide. Al mover, el original solo
  se borra si la comprobación sale bien.
- **Copias que aguantan**: siguen aunque cierres la app deslizándola en «recientes». Mientras se copia, el archivo se
  llama `nombre.bdparte` y solo recibe su nombre al estar completo. Si se corta (se apaga el celular, se suelta la
  memoria, se cae la consola), en la lista de tareas queda «A medias» y se sigue solo con lo que falta. «Mover» nunca
  borra un original sin comprobar que llegó completo, ni con la verificación apagada.
- **Sin pausas para guardar**: copiar ya no se detiene cada 64 MB. Cada archivo que pasa se guarda en el disco por detrás,
  mientras va el siguiente, y al final solo se espera lo que falte («Guardando en el disco»). Al mover sí se espera cada
  archivo, porque después se borra el original.
- **Paquetes de Xbox 360 sin sorpresas**: si la copia del archivo que se mete se corta, el paquete no se toca. Antes de armarlo
  revisa si el de base ya venía dañado y avisa, y al terminar compara lo de adentro con el archivo original.
- **Copias por versión, sin límite**: en «BD Files/Copias», `….copia0` es el original, `….copia1` el siguiente, y así. Al pegar
  una en otra carpeta recupera su nombre.
- Barra de progreso en el centro de la pantalla, con el fondo oscurecido: qué se está
  haciendo, velocidad, tiempo transcurrido y tiempo que falta.
- Al borrar: cancelar / papelera / borrar definitivamente.

**Comprimidos**
- Meter algo en un ZIP lo escribe al final, dentro del mismo ZIP: no hace falta sitio para otra copia. Si se cancela o se
  apaga el celular, el ZIP vuelve a quedar como estaba (`core/ZipInPlace.kt`).
- Crear ZIP, extraer todo o solo algunas cosas, añadir y quitar dentro de un ZIP.
- Leer ZIP, JAR, APK, 7z, RAR, TAR, TAR.GZ, TAR.BZ2 y TAR.XZ.
- **Extraer varios de una vez**: con varios comprimidos o paquetes de Xbox 360
  seleccionados, tocar uno de ellos otra vez abre el menú para extraerlos todos aquí
  mismo o cada uno en una carpeta con su nombre.
- Protección contra el truco de «../» que escribiría fuera de la carpeta destino.

**Red**
- **Cliente FTP escrito desde cero** (RFC 959), sin librerías. Con perfiles de aparato:
  Xbox 360, PlayStation 3, PC y router/NAS. Entiende listados estilo UNIX y MS-DOS,
  modo pasivo y activo.
- **Solo lo que cambió (con FTP 360 V2.0):** al copiar un archivo encima de uno que ya está en la consola y elegir
  «Reemplazar», la consola revisa su copia por trozos de 64 KB, el celular compara con el suyo y solo se suben los
  trozos distintos; al final se comprueba lo escrito con la consola. Si se corta, se repite y manda lo que falte. Con
  otros servidores FTP se sube entero como siempre.
- **Cuatro carriles (con FTP 360 V2.3):** los archivos de más de 1 MB suben por cuatro conexiones a la vez, para no quedarse esperando el
  «recibido» de la consola. Al terminar dice la velocidad media y por cuántos carriles fue. Con otros servidores todo sigue igual.
- **Copiar y mover dentro de la consola (con FTP 360 V2.2):** si el origen y el destino están en la misma consola
  (del disco a una USB, de una USB a otra, dentro del mismo disco…), la consola lo hace sola y por el wifi solo van
  la orden y el avance. La barra dice «Copiando en la consola» o «Moviendo en la consola». Cancelar la para y la
  consola borra lo que iba a medias. Va por una conexión aparte, así que mientras tanto se pueden ver carpetas.
  Con otros servidores FTP sigue como antes.
- Descarga desde enlaces directos.
- MediaFire y Mega: ver las notas dentro de la app.

**Formatear una memoria USB**
- En «Memorias USB», «Formatear…» pide primero el permiso del USB. Con él muestra el tamaño y la tabla de particiones que tiene la memoria.
- Se escoge la tabla (MBR o GPT; la Xbox 360 necesita MBR), FAT32 o FAT16, el nombre y el tamaño de cluster.
- Si Android no hace la pregunta, «Pedirlo al conectar» (o «No me preguntó»): se desconecta y se conecta la memoria, y Android pregunta ahí.

**Disco duro de Xbox 360 (FATX)**
- En «Memorias USB», «Abrir disco de Xbox 360» lee el disco de la consola conectado por USB (adaptador SATA a USB)
  y lo abre como una pestaña más: Hdd1 (Content, juegos, Aurora…) y las particiones de sistema que tengan FATX.
  También abre una imagen de una sola partición FATX.
- **Solo lectura:** se puede navegar y copiar al celular, pero no cambiar nada dentro del disco.
- Espera hasta 30 segundos a que el disco arranque. Un disco duro necesita más corriente que la que da el celular
  por OTG: si hace clic o no arranca, hace falta un adaptador o hub con alimentación propia.

**Copiar discos (DVD/CD) a ISO**
- En «Memorias USB», «Copiar disco (DVD/CD) a ISO» copia el disco de un lector conectado por USB, sector por sector,
  a Download/BD Files/ISO. Sirve para juegos de Wii y GameCube quemados en DVD-R: el archivo sale con el nombre y
  el código del juego.
- Si un tramo no se lee, se reintenta sector por sector; los que sigan fallando quedan en ceros y se apuntan en un
  .txt al lado del ISO.

**Permisos**
- Con **Shizuku**: dar y quitar permisos de almacenamiento a otras apps (emuladores y
  demás), igual que haría `adb shell pm grant`, y entrar en carpetas del sistema.
- Sin Shizuku: ver el estado de cada app y abrir sus ajustes.

## Cómo está hecho

- Kotlin + Jetpack Compose, `minSdk` 24.
- `core/`: modelo, orígenes de archivos, operaciones y comprimidos.
- `net/`: cliente FTP propio y descargas.
- `ui/`: pantallas y componentes.

## Pruebas

20 pruebas automáticas, que se ejecutan en cada compilación:

- Cliente FTP contra un **servidor FTP de prueba** levantado en la propia prueba:
  listar, descargar, subir, renombrar, borrar, carpetas, contraseña incorrecta,
  servidor apagado y listados reales de consolas.
- Copiar y mover con verificación, conflictos de nombre, borrado recursivo.
- Comprimir, extraer, extraer solo lo marcado, editar un ZIP y el caso del «../».
- Ordenación con carpetas ancladas y nombres sin repetir.
- Selección por rango hacia arriba y hacia abajo, sin repetir lo ya marcado.

## Compilar

GitHub Actions (`.github/workflows/bdfiles.yml`) compila el APK en cada push que toque
`bd-files/`. Se descarga desde **Actions** → la ejecución → **Artifacts** → `BD-Files`.

El número de compilación que se ve en Ajustes → Acerca de es el de la ejecución de Actions.

`app/debug.keystore` es una clave de firma de depuración (contraseña `android`), para que
cada APK nuevo se instale encima del anterior. No es un secreto.
