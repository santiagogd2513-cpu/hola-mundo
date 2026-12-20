# Camello 360

Plugin de Dash Launch para GTA V TU0 (Xbox 360, modo historia): trabajos de conductor y los sistemas
compartidos de Los Santos Zombi y Aether.

- **X tocada** dentro de un bus o un camión (de conductor): menú de trabajos. Mientras está abierto el juego no
  recibe nada del mando.
  - Buses: rutas con paraderos (GPS paradero por paradero; en cada uno hay que parar y esperar).
  - Tractomulas (Phantom, Packer, Hauler): ir por el remolque, engancharlo, llevarlo y soltarlo en el destino.
  - Camiones chiquitos (Mule, Benson, Pounder, Boxville): cargar en una bodega y descargar en otra.
  - La plata va al personaje que esté jugando.
- **X sostenida** en el vehículo: el dibujo del daño por piezas (`shared/damage_core.h`).
- A pie frente a un auto, **cruceta izquierda**: el mecánico (`shared/mechanic_core.h`).
- Junto a un surtidor, **cruceta derecha**: gasolina (`shared/fuel_core.h`).
- **Back sostenido 1 s**: primera persona (a pie y en vehículos).

Si el plugin de Los Santos Zombi está cargado, Camello apaga su gasolina, daño y mecánico (ya los trae LSZ).

Dirección del plugin: `0x91480000`–`0x91500000` (justo antes de FTP 360).

Compilar: `make XSDK_DIR=/ruta/xsdk XSDK_TOOLCHAIN=/ruta/xsdk-gcc`.
