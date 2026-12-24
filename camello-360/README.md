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
- **GPS hablado (V1.15)**: viene prendido desde el principio; se apaga o se prende en el menú rojo (B sostenida).
  Las voces van en la carpeta «Camello 360\GPS».
- **Metro (V1.6)**: última fila del menú rojo. Saca el metro en el andén más cercano de las 10 estaciones
  y te monta en la cabina (RT/LT manejar, Y bajarte; a pie junto al metro, Y te vuelve a subir). Quieto, **X tocada**
  abre o cierra las puertas con la propia lógica del juego (`metro.h`): la gente sube y baja sola y el juego anuncia
  la estación.
- **Rutas de metro (V1.6)**: en el metro, **X sostenida medio segundo** abre las rutas (9: tramos, expresos y vuelta
  completa). Hay que parar en el andén de cada estación, abrir y dejar que el juego cierre. El pago depende de los km y
  del horario del juego (mañana y tarde hora pico pagan más); propina por esperar bien, descuento por pasarse una
  estación, cerrar en la cara o arrancar con las puertas abiertas.
- **Tren de carga (V1.16, prueba)**: fila «Tren de carga» del menú rojo. 9 rutas por la vía de carga (la vuelta de
  ~30 km por todo el mapa) con los armados de vagones del juego: troncos, piedra, contenedores, gasolina o mixto. El
  tren sale en la estación de origen y te monta en la locomotora (RT/LT manejar, Y bajarte; a pie junto a la
  locomotora, Y te vuelve a subir). Hay que frenar del todo en el patio de destino y esperar 10 s a que descarguen.
  Pago por km y por carga (la gasolina paga más pero va a máximo 60 km/h); la empresa multa $50 si vas 10 km/h por
  encima del límite. Si te alejas más de 600 m a pie, el tren se borra (`carga.h`, vía en `carga_track.h`).
- **Tanques de gasolina que explotan (V1.16, prueba)**: cualquier vagón de gasolina cerca de ti (el tuyo o los de los
  trenes del juego) revienta con 6 tiros, un golpe fuerte o una explosión al lado, y los tanques vecinos revientan en
  cadena. El tren sigue andando. Apagado en misiones. Si es tu carga, la ruta se pierde.
- **X en el SITP (V1.6)**: quieto, X tocada abre o cierra las puertas; X sostenida medio segundo abre los trabajos;
  andando, X tocada abre los trabajos como antes. En bus y metro, si sigues sosteniendo X hasta ~1,5 s sale el daño.
  En camiones no cambia nada.
- **Bidón (V1.6)**: con el bidón en la mano junto a tu carro, lo que eches entra al tanque (bidón lleno = 35 %).
  Se compra en Ammu-Nation o se rellena junto a un surtidor con **cruceta derecha** ($50 lleno). Solo en Camello.
- **Gasolinera más cercana (V1.7)**: fila del menú rojo. Pone el punto en el mapa (ruta morada) en la gasolinera más
  cercana; el GPS hablado la sigue. Los iconos de las gasolineras ahora se revisan cada 2 s y se vuelven a poner si el
  juego los borró (al cargar partida o al morir), que era por lo que no se veían.
- **Metro: físicas del juego (V1.9, prueba)**: fila nueva del menú rojo (No de fábrica). Con **Sí**, RT sube la meta de
  velocidad del metro y LT la baja (por debajo de 0, reversa); el juego acelera y frena solo hacia esa meta con su
  handling (el de tu mod de físicas). En pantalla sale la velocidad real y la meta. Con **No** es como antes. Sin
  probar en la consola.
- **Rellenar el radiador (V1.10)**: a pie junto a un surtidor y a tu carro, **cruceta izquierda** ($30). Amarillo o
  verde: queda al 75 % y deja de recalentar. Rojo (roto): sube al 45 % pero el agua se sale en ~3 min y vuelve a como
  estaba (para llegar al mecánico). En 0 solo el mecánico. Solo en Camello. Sin probar en la consola.
- **Gasolinero (V1.11, prueba)**: a pie pegado a un surtidor, con tu carro a más de 8 m, **cruceta izquierda
  sostenida 1 s** empieza el turno (otra vez, lo acaba). Llegan 8 clientes a ese surtidor (del Ingot, el más común, al
  Infernus, el más raro; también motos, busetas, buses, maquinaria y tractomulas, que van con diésel). Junto al
  surtidor, **cruceta derecha** agarra la manguera. «Póngame $X»: RT echa (a medias, más despacio), sueltas en la
  rayita y cruceta derecha cuelga; exacto = propina $10, a $1 = $5. «Lleno»: un toque de RT y para sola. Si no lo
  atiendes en 60 s se va. Alejarte más de 80 m acaba el turno. Sin probar en la consola.
- **Clima que se mueve (V1.13, prueba)**: viene solo (es el antiguo Pacific Atmosphere Engine, ahora adentro de
  Camello). El mapa tiene 10 regiones con su clima (Los Santos, Sandy, Grand Senora, Paleto, Chiliad, Grapeseed, Alamo
  Sea, colinas, campo y mar). Aguaceros y tormentas eléctricas, frentes de lluvia suave, nubes que pasan, neblina de la
  mañana y smog en Los Santos nacen solos, se mueven con el viento y se deshacen, varios a la vez. El cielo cambia
  poco a poco según lo que tienes cerca. Rayos donde caen (destello a menos de 2,5 km). El suelo de cada pedazo de
  250 m recuerda lo mojado y se seca según sea asfalto, arena o tierra. **Nieve** donde hace frío (arriba del Chiliad
  en invierno con tormenta) y en **diciembre** del juego en todo el mapa. **Huracán** (1 de cada 8 chequeos de
  10 min): nace en el mar a unos 8 km, categoría 1 a 5 al azar, camina hacia tierra a 40 km/h y avisa; gira alrededor
  del ojo (en el ojo hay calma) y empuja como en V1.12: cat. 1 mece gente; 2 tumba gente y motos; 3 arrastra carros y
  levanta motos; 4 levanta carros; 5 levanta buses y tractomulas. **Tormenta de arena**: nace en el desierto con viento
  y calor y se mueve; afuera del desierto se deshace. En misiones y con Los Santos Zombi el clima se hace a un lado.
  Usa colores y efectos de tu mod si existen (lista en `CLIMA_RPF.md`). La versión «prueba» va 3 veces más rápido,
  con el doble de tormentas, un recuadro arriba con todos los datos y un huracán que nace al minuto y viene hacia ti.
  Sin probar en la consola.
- **SITP de pasajero (V1.8, prueba)**: a pie y quieto en un paradero de las rutas de bus, sin carros pegados, sale el
  aviso; **Y sostenida 1 s** llama el SITP (airbus). Sale unas cuadras atrás con un conductor del juego y viene al
  paradero (va a 36 km/h; desde 150 m antes baja a 22 km/h y en los últimos 50 m a 11 km/h, para
  no estrellarse con la física tipo GTA IV); para y abre. Junto al bus, **Y sostenida medio segundo** te sube de pasajero y cobra $25 (el conductor no se
  toca: ahí el Y del juego queda apagado). Luego sigue la ruta parando en cada paradero unos segundos; te bajas con Y.
  En el paradero te espera hasta 30 s (avisa 10 s antes de irse), o 15 s si te alejas. Si te bajas, te alejas o se vara, el bus sigue solo y el juego lo borra. Aún no: modo malandro ni metro de pasajero.
- **Multas (V1.14, prueba)**: solo por cosas que ponen en peligro: velocidad (autopista 110, ciudad 60, carretera
  80 km/h, con 15 de margen), semáforo en rojo, andén o pasto en la ciudad, contravía en autopista, moto sin casco,
  celular manejando, luces apagadas de noche, choque y fuga, atropello y fuga. Te multa la policía si está cerca
  (a pie a menos de 45 m, patrulla a menos de 60 m) o una de las 12 fotomultas (en las avenidas junto a las
  gasolineras de la ciudad: sale el flash y la multa llega de 1 a 3 minutos después). Choque y fuga: si paras 5 s
  cerca, no hay multa; si te vas, los testigos reportan la placa. La deuda se paga a pie en la estación de Mission Row
  (**cruceta izquierda sostenida 1 s**; sale en el mapa mientras debas). Con más de $5.000, pase suspendido: si la
  policía te ve manejando, 1 estrella. No multa en misiones, con estrellas, en patrulla, en aviones, helicópteros,
  lanchas, trenes ni en cicla. La deuda dura mientras juegues. Sin probar en la consola.
- **Guardia de seguridad (V1.14, prueba)**: a pie en la entrada del Maze Bank o del Pacific Standard sale el aviso;
  **cruceta izquierda sostenida 1 s** empieza el turno (te dan la macana). Cada 1 a 2,5 minutos: un ladrón de carros
  en el parqueadero, alguien armado que viene a la entrada (unos se rinden, otros disparan) o un ladrón que sale
  corriendo. $6 por minuto de turno y $150 por cada uno que atrapes ($75 si queda fuera de combate). Cruceta izquierda
  sostenida otra vez o alejarte acaba el turno. Sin probar en la consola.

Si el plugin de Los Santos Zombi está cargado, Camello apaga su gasolina, daño y mecánico (ya los trae LSZ).

Dirección del plugin: `0x91480000`–`0x91500000` (justo antes de FTP 360).

Compilar: `make XSDK_DIR=/ruta/xsdk XSDK_TOOLCHAIN=/ruta/xsdk-gcc`.
