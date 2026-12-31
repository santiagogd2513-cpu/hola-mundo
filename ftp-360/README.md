# FTP 360

Plugin de Dash Launch (Xbox 360 RGH) que deja un servidor FTP siempre activo en el puerto 25565, también dentro de
los juegos.

## Instalar

1. Copia `FTP360-V2.4.1.xex` y `ftp.ini` a la misma carpeta (por ejemplo `Hdd:\Plugins\`).
2. Edita `ftp.ini`: pon tu usuario y contraseña.
3. En `launch.ini` de Dash Launch, en `[Plugins]`, agrega una línea libre: `plugin3 = Hdd:\Plugins\FTP360-V2.4.1.xex`.
4. Reinicia la consola. Conéctate con tu cliente FTP a la IP de la consola, puerto 25565, modo pasivo.

**No abras el puerto 25565 en el router**: es solo para tu red de la casa.

Para quitarlo: primero borra la línea de `launch.ini` y reinicia; después borra el `.xex` (borrarlo mientras está
cargado congela la consola).

## Qué ves

En `/` salen las unidades conectadas: `Hdd1`, `Usb0`-`Usb2`, `UsbMu0`-`UsbMu2` y `Dvd` (solo lectura). La memoria
flash no se muestra.

Órdenes: USER, PASS, LIST (acepta `-la`), NLST, MLSD, MLST, SIZE, MDTM, RETR, STOR, APPE, REST (reanudar en ambos
sentidos), DELE, MKD, RMD, RNFR/RNTO, CWD, CDUP, PWD, PASV, EPSV, PORT, FEAT, SYST, TYPE, NOOP, ABOR, QUIT, SITE (ver V2.0, V2.2 y V2.3).
Hasta 8 conexiones a la vez.

## V2.4: memoria del sistema

El plugin pedía su memoria con el tipo 0 de `MmAllocatePhysicalMemoryEx`, sin decir de quién era: podía salir de la
del juego. Ahora la pide y la suelta con el tipo 2, el que usa `xam` para la suya. Como la del sistema es poca, los
bloques de más de 32 KB no pasan de 2 MB entre todas las conexiones; de ahí en adelante se trabaja con búferes de
32 KB. Al arrancar, `ftp.log` dice cuánta memoria del sistema quedaba libre.

**V2.4.1: capturas otra vez de un solo cuadro.** Con el tope de 2 MB, en la consola solo cupieron 384 de las 720 filas;
el resto se leyó de la tele mientras se comprimía; parece que el vigilante soltó el juego a los 3 s, y la mitad de abajo salió de
muchos cuadros. Ahora, si la pantalla tal cual (3,7 MB) no cabe, se guarda apretada: brillo de cada punto y color de
cada cuadro de 2x2, lo mismo que guarda un JPG (1,4 MB). Con el juego detenido ya no se toca el disco: el nombre del
archivo se busca antes y el archivo se crea después. `ftp.log` dice cuánto estuvo quieto el juego. El BMP también sale
con el color a la mitad cuando no cabe tal cual. Si el juego no se deja detener, aún puede salir de varios cuadros.
Falta probarlo en la consola.

## V2.3: subir por varios carriles

Con una sola conexión el celular manda lo que cabe en el búfer (unos 64 KB) y espera el «recibido» de la consola. Con el wifi lejos esa espera
es casi todo el tiempo. Ahora un archivo de más de 1 MB puede subir por varias conexiones a la vez (BD Files usa cuatro): mientras una espera, las
otras siguen. Entre las cuatro piden los mismos 256 KB de búfer de red que antes pedía una sola.

- `SITE CARRILES <cuántos> <bloque> <bytes>` y luego PASV, las conexiones (cada una manda primero un byte con su número) y STOR, APPE o
  SITE ESCRIBIR. El bloque 0 va por el carril 0, el 1 por el 1, y se da la vuelta. Vale para una sola subida.
- La consola los lee en orden y escribe todo seguido: si se corta, responde 426 y lo que quedó es un principio completo, sin huecos.
- Un cliente que no los pida sube como siempre.
- En Linux, con 60 ms de espera simulada, van entre 3,6 y 4 veces más rápido. **En la consola falta medirlo**: si lo que frena es la señal y no la
  espera, la ganancia es menor. Referencia de antes: 751 KB/s.

## V2.2: copiar y mover dentro de la consola

Para pasar algo de la USB al disco (o al revés, o entre dos USB, o dentro del mismo disco) sin que viaje por el
wifi ida y vuelta: el celular solo da la orden y la consola copia sola, a la velocidad de sus discos. BD Files lo usa
solo cuando el origen y el destino están en la misma consola.

```
SITE DE /Usb0/Juegos/GTA V
SITE COPIA /Hdd1/Juegos/GTA V      (o SITE MUEVE ...)
```

- Sirve entre cualquier par de unidades: `Hdd1`, `Usb0`-`Usb2`, `UsbMu0`-`UsbMu2`. Del lector (`Dvd`) se puede copiar,
  no mover; al lector no se puede escribir.
- El destino es la ruta completa que va a tener. Si ya existe, un archivo se reemplaza y una carpeta se junta con la
  nueva. Un archivo no pisa una carpeta ni al revés. No deja meter una carpeta adentro de sí misma.
- Antes de empezar mide todo y mira si cabe («552 No cabe: hacen falta… y quedan…»).
- Cada archivo se escribe como `~copia360-N.tmp` y solo al final toma su nombre: uno a medias nunca parece bueno, y el
  que se reemplaza sigue entero hasta ese momento.
- Mover en el mismo disco es renombrar, al instante. Entre unidades se copia, y el original de cada archivo se borra
  solo cuando su copia quedó completa y comprobada (cada copia se relee y se compara con CRC32; `SITE COMPROBAR NO`
  lo apaga, y entonces solo se mira el tamaño).
- Mientras trabaja responde `110 <hechos> <total> <archivos hechos> <archivos> <nombre>` cada segundo. `ABOR`, o
  cerrar la conexión, lo cancela y borra lo que iba a medias. Si algo falla, para ahí y dice en cuál.
- Probado en Linux (`make test`) con un cliente FTP de verdad: carpetas con subcarpetas, entre dos USB, mover en el
  mismo disco y entre unidades, juntar carpetas, que no quepa, una copia dañada que se descarta, cancelar y cortar la
  conexión. **En la consola no se ha probado todavía.**

## V2.0: mandar solo lo que cambió

Para no volver a subir un paquete de 2 GB entero cuando solo cambió un carro. Tres órdenes nuevas, que usa BD Files:

- `SITE SUMAS <trozo> <primero> <cuántos> <ruta>`: la consola lee su archivo y manda por la conexión de datos, por
  cada trozo (potencia de 2, de 4 KB a 16 MB), 8 bytes: CRC32 y Adler-32, el byte más alto primero. `cuántos` = 0 es
  hasta el final.
- `SITE ESCRIBIR <desde> <ruta>`: escribe lo que llegue por la conexión de datos a partir de `desde`, sin recortar el
  resto. El archivo ya tiene que existir y `desde` no puede pasar del final.
- `SITE CORTAR <tamaño> <ruta>`: deja el archivo con ese tamaño.

`STOR` sigue igual: recorta lo viejo (salvo con `REST`). Hazlo desde Aurora, no con el juego abierto: el juego tiene
abierto su paquete y no deja escribir en él.


## Capturas de pantalla (V1.1; sin franjas desde V1.2; de un solo cuadro desde V1.3)

**V1.5: `captura.jpg`.** Igual que `captura.bmp`, pero en JPG (calidad 90): unos 100-400 KB en vez de 2.7 MB, y es
un formato que acepta WhatsApp. Queda guardada como `Hdd1\Capturas\captura-NNNN.jpg` (los números siguen la misma
cuenta que los BMP). El codificador es propio (`jpeg.c`), solo con enteros. En el listado, `captura.jpg` muestra lo
que pesó la última, porque no se sabe hasta tomarla.

**V1.6: el JPG ya no falla con juegos pesados.** La V1.5 necesitaba casi 3 MB seguidos de memoria para tener la
pantalla entera; con un juego que usa mucha memoria (GTA V con mods gráficos) no los conseguía y respondía
«550 No hay imagen en pantalla», aunque el BMP sí salía. Ahora el JPG se arma por franjas de 16 filas, leyendo cada
una mientras esa imagen está en la tele: usa unos 125 KB. Las pruebas de Linux lo comprueban negando la memoria
grande (`FTP_MEMORIA_MAX`).

**V1.7: capturas sin rayas aunque vayas manejando.** En la V1.6 el JPG leía una franja, la comprimía, leía la
otra...: entre la primera y la última pasaba más de un segundo y, en movimiento, cada franja salía de un cuadro
distinto (rayas con las luces del carro donde no iban). Ahora primero se copian todas las franjas tal cual están en la
tele, sin convertirlas (es varias veces más rápido), cada una en su pedacito de 160 KB, y después se convierten y se
comprimen con calma. El BMP usa lo mismo cuando no alcanza la copia de un tirón. En las pruebas de Linux, con un juego
de mentiras que cambia de cuadro cada 3 ms (`FTP_PRUEBA_MOVIMIENTO`), el JPG pasó de franjas de 13 cuadros distintos a
2, y el BMP de 5 a 1 o 2. Si no hay memoria para todas las franjas, las que falten se leen de la tele al convertirlas,
como antes (`FTP_MEMORIA_TOTAL` lo prueba).

**V1.8: el juego se congela mientras se copia la pantalla, como en Aurora.** Leer la memoria de video en la consola es
lento (unos 134 ms la pantalla entera), así que con el juego moviéndose rápido (el carrusel de Aurora, manejando)
igual salían costuras. Ahora, al pedir una captura, el juego espera antes de mostrar el siguiente cuadro hasta que la
imagen está copiada (unas décimas de segundo; con poca memoria, hasta que se leyó la última fila) y después sigue.
Cómo: el juego llama a `VdSwap` del kernel por un atajo de 4 instrucciones; el plugin cambia solo la primera (una
palabra, de un golpe) para que pase por `ftp_swap_hook`, con 64 KB de saltos (`sled.S`) que conservan la parte baja de
la dirección. Se instala una vez por juego. Si no encuentra el atajo, si la página no se deja escribir o si el juego no
pasa por `VdSwap` en 300 ms, captura como la V1.7, sin congelar; `ftp.log` dice cuál fue. En las pruebas de Linux
(`FTP_PRUEBA_CONGELAR`) la captura en movimiento sale de un solo cuadro, también con poca memoria.
Arreglado también: en la V1.7, con muy poca memoria, el BMP por franjas podía fallar porque las franjas se comían la
memoria del pedazo con que se escribe el archivo; ahora ese pedazo se aparta primero.

**V2.1: congela como Aurora (sin tocar el código del juego).** En la consola, la V1.9 sí encontró el atajo de
`VdSwap` del GTA V, pero el código del juego no se deja escribir (protección 20) y no congelaba. Ahora hace lo que hace
Nova, el plugin de Aurora (visto en su ejecutable, sin copiar su código): busca el hilo principal del juego
(`F9000000`), recorre la lista de hilos de su proceso, los **suspende** (`KeSuspendThread`), espera 100 ms a que la GPU
suelte el último cuadro, copia la pantalla y los **reanuda** (`KeResumeThread`). Un vigilante reanuda el juego a los
3 s pase lo que pase. Si no se puede, intenta el atajo de la V1.9 y si no, captura sin congelar; `ftp.log` dice cuál.

**V1.9: el congelamiento encuentra el atajo de más juegos.** En la consola, la V1.8 no congeló el GTA V: el log dijo
que el juego no llamaba a `VdSwap` por el atajo que buscaba («lis; ori; mtctr; bctr»). Ahora también reconoce el atajo
con `addi` (la parte baja con signo) y el que lee la dirección de la tabla de importaciones del juego (`lwz`; ahí se
cambia esa palabra de la tabla, también de un golpe). Si no encuentra ninguno, deja en `ftp.log` hasta 4 «pistas»
(dónde aparece la dirección de `VdSwap` en el juego y las instrucciones de alrededor) para saber cómo lo llama.

En la raíz aparece `captura.bmp`. Al bajarlo, el plugin copia lo que se ve en la tele en ese momento y te lo manda
(1280×720, BMP de 24 bits, unos 2.7 MB). No usa botones, así que no choca con otros plugins. Cada captura también
queda guardada en `Hdd1\Capturas\captura-0001.bmp`, `-0002`... Lee la pantalla por franjas y solo acepta las que leyó mientras esa imagen seguía en la tele, porque los juegos alternan dos imágenes y dibujan en la que no se ve. Desde V1.3 primero intenta copiar la imagen entera de un tirón en menos de un cuadro (30 ms): así sale un solo cuadro aunque la cámara se mueva. Si la consola no alcanza, vuelve a las franjas, que en movimiento pueden dejar costuras entre cuadros distintos. El log dice cuánto tardó esa copia. Desde V1.4, si esa copia tarda más de un cuadro (en la consola tarda unos 134 ms) deja de intentarlo en esa y en las siguientes capturas y va directo a las franjas: antes perdía hasta 2 s reintentando.

`captura-lineal.bmp` es la misma lectura sin las baldosas de la GPU: solo sirve para calibrar si la normal sale
revuelta. Cada captura deja una línea en `ftp.log` con los datos de la pantalla.

## Por qué va más rápido que el de Aurora

- Sockets de datos con 255 KB de búfer al recibir y 63 KB al mandar (XAM da 16 KB si no se pide más).
- Dos búferes de 256 KB por transferencia: el disco lee o escribe uno mientras la red mueve el otro.
- Si la consola anda corta de memoria (con un juego pesado), baja a búferes de 128, 64 o 32 KB en vez de fallar.

## Archivos

- `ftp.c`: el protocolo, sin biblioteca de C.
- `capture.c`: de la imagen de la pantalla a BMP.
- `xbox.c`: red de XAM, disco del kernel, hilos del sistema. El log queda en `ftp.log` junto al `ftp.ini`.
- `host.c` y `tests/test_ftp.py`: la misma lógica en Linux, probada con `ftplib` (`make test`).

## Compilar

```
PATH=$HOME/xsdk-gcc/bin:$PATH make XSDK_DIR=/ruta/a/xsdk XSDK_TOOLCHAIN=$HOME/xsdk-gcc
```

Base del plugin 0x91500000, límite 0x91540000: no choca con LSZ (0x91540000) ni con Aether (0x91600000).
