# Camello 360

Plugin de Dash Launch para GTA V TU0 (Xbox 360, modo historia): trabajos de conductor y los sistemas
compartidos de Los Santos Zombi y Aether.

- **X tocada** dentro de un bus o un camión (de conductor): menú de trabajos. Mientras está abierto el juego no
  recibe nada del mando.
  - Buses: 13 rutas con paraderos, cada una de ida y de vuelta (GPS paradero por paradero; en cada uno hay que
    parar y esperar).
  - Tractomulas (Phantom, Packer, Hauler): ir por el remolque, engancharlo, llevarlo y soltarlo en el destino.
  - Camiones chiquitos (Mule, Benson, Pounder, Boxville): cargar en una bodega y descargar en otra.
  - La plata va al personaje que esté jugando.
- **X sostenida** en el vehículo: el dibujo del daño por piezas (`shared/damage_core.h`).
- A pie frente a un auto, **cruceta izquierda**: el mecánico (`shared/mechanic_core.h`).
- Junto a un surtidor, **cruceta derecha**: gasolina (`shared/fuel_core.h`).
- **Back sostenido 1 s**: primera persona (a pie y en vehículos). La cámara sigue la cabeza en tiempo real
  (posición del hueso en cada cuadro) y esconde cabeza y pelo solo para la cámara. En el carro queda fija al carro
  (mira para donde va el capó, sin retraso); el stick derecho voltea la cabeza y R3 mira atrás. Campo de visión y
  altura según el tipo: superdeportivo, moto, furgón/camión o normal.
- La ruta del GPS de los trabajos sale **azul** (color de trabajo/misión secundaria).
- **Metro (prueba, V1.6)**: última fila del menú rojo. Saca el metro en el andén más cercano de las 10 estaciones
  y te monta en la cabina (RT/LT/Y como los trenes de Aether). Quieto en el andén, **X** pone los vagones en el
  paso «abriendo puertas» de la propia lógica del juego (`metro.h`); **cruceta abajo** prueba las puertas como de
  carro. En pantalla: el paso del tren, cuánto abren las puertas y cuánta gente va adentro.

Si el plugin de Los Santos Zombi está cargado, Camello apaga su gasolina, daño y mecánico (ya los trae LSZ).

Dirección del plugin: `0x91480000`–`0x91500000` (justo antes de FTP 360).

Compilar: `make XSDK_DIR=/ruta/xsdk XSDK_TOOLCHAIN=/ruta/xsdk-gcc`.
