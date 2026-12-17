# Los Santos Zombi V2.64

**V2.64:** todas las mecánicas funcionan **desde que abres el juego**, sin empezar el apocalipsis: casas y
barricadas, cargar piezas, quitar puertas y piezas de los carros, el mecánico, el parkour, la gasolina y el daño por
piezas. Antes solo corrían con el brote ya empezado. No corren durante las cinemáticas del viaje a Sandy Shores, y al
salir del modo libre se pausan igual que con el brote. Los zombis, la tormenta y las huidas siguen empezando con el
apocalipsis.

**V2.63 (fallos de las huidas):**
- **Cinemáticas sin ataques:** mientras una cinemática de huida está en pantalla, los zombis no muerden ni pegan ni
  rompen vidrios, nadie de la historia (el jugador, Chop, la familia) puede contagiarse y el jugador no recibe daño
  (a Trevor lo contagiaban en plena huida). **Pepito** no aparece mientras haya una huida en marcha (le caía encima a
  Michael desde el hangar); si ya esperaba en un borde, se queda como un zombi más.
- **Salto de Chop:** el Buffalo ya no frena en seco: Franklin sigue manejando a unos 50 km/h, Chop sale por la puerta
  del copiloto y corre de una vez hacia la horda, y la última toma, desde Chop, ve alejarse el Buffalo. Al terminar
  la carrera, Chop se planta a ladrarle a la horda en vez de quedarse como estatua.
- **Chop vuelve a subir:** al llegar a Sandy y camino a Paleto, si Franklin se sube a un vehículo, Chop también (a los
  3 s, si no lo logró solo, se le mete en el asiento del copiloto).
- **Viaje por aire y en moto:** el viaje a Sandy empieza también en helicóptero o avión (hay que aterrizar en el
  aeródromo de Sandy Shores: sobrevolar no cuenta). En moto, bicicleta o cuatrimoto solo con Trevor; con Chop o con
  la familia avisa que hace falta un vehículo con asientos.

**V2.62 (paquetes DLC arreglados):** el juego decía «uno o más de tus contenidos descargables está dañado» aun con el
Content Patch de Dash Launch. No era la firma: era el armado. Cada bloque de un archivo debe apuntar al siguiente
(estaban todos marcados como «último») y las tablas de hashes de nivel 1 y 2 deben decir cuántos bloques cubren
(estaba en cero). `tools/make_dlc_package.py` ahora arma un paquete de Rockstar idéntico al original salvo la firma y
las miniaturas, y `check` revisa todo eso. Probado en la consola: el DLC de Navidad re-armado en **CON sin firmar**
carga sin la alerta, así que ese es el formato por defecto (`--live` arma LIVE, sin probar).

**V2.62 (huida de Franklin):** los puntos de las huidas que marcan un vehículo (el Buffalo, el camión, el jet, el
carro de Michael, Chop) ahora llevan también la ruta del GPS; antes solo el punto, y a pie no se veía el camino. El
Buffalo propio de Franklin solo se usa si está a menos de 150 m; si llegó a Sandy sin carro y el suyo quedó en la
ciudad, aparece uno nuevo cerca.

**V2.62 (sin trabones por el registro):** el registro ya no escribe en el disco desde el juego. Antes cada línea abría,
escribía y cerraba el archivo dentro del fotograma, y cada botón del mando se anotaba (con una ventana de pasos
detallados detrás): manejando o con muchos botones el juego se trababa esperando al disco, y al soltarse la física
avanzaba de golpe (el carro salía disparado). Ahora `lsz_log` guarda las líneas en memoria (2 × 32 KB) y el hilo del
plugin las escribe de una vez cada 2 s; el mando ya no se anota y hay un tope de 60 000 líneas por sesión.

**V2.62 (arreglo de carga):** el plugin creció a 0x42350 bytes y se metía en la dirección de Aether 360 (0x91580000):
con los dos instalados, LSZ no cargaba (no salía su aviso). Aether se movió a 0x91600000 (Aether V1.9 nuevo) y el
Makefile ahora comprueba con `shared/check_plugin_span.py` que la imagen de LSZ no pase de 0x91600000.

**V2.62:** **reproductor de efectos y sonidos de los zombis** (`xbox360/effects_mix.h`, `travel_audio.c`).
- Los efectos van en `LSZ Music and Sounds/Effects` (LSZA, 24000 Hz mono; se preparan con
  `audio/build_effect_pcm.py`). Se cargan una vez, al empezar la fase, en un bloque de 1,5 MB, y suenan encima de la
  canción del viaje (hasta 8 a la vez; por grupo: 1 grito, 2 gruñidos, 2 ataques, 2 muertes).
- **Gritón:** uno de sus 4 gritos (si faltan los archivos, el grito del juego como antes).
- **Gruñidos:** en cada vuelta de la horda (3,5 s) hasta dos zombis gruñen; más fuerte cuanto más cerca (6/12/20/30 m).
  `LSZ-Zombi-Gemido.pcm` se usará cuando esté; mientras, suenan los dos gruñidos.
- **Ataque:** al lanzarse sobre ti a menos de 8 m, al empezar un mordisco y cuando el velocista llega.
  `LSZ-Zombi-Ataque.pcm` todavía no existe: hasta entonces no suena nada ahí.
- **Muerte:** cuando un zombi muere a menos de 30 m (se nota en la siguiente vuelta, hasta 3,5 s después).
- Probado en Linux: el mezclador (`tests/effects_test.c`: 24→48 kHz, volumen, topes, cola llena) y que la
  simulación pide los gritos, gruñidos, ataques y muertes. **Falta probarlo en la consola** (que el mezclador acepte
  la pista sin canción y que no se oiga entrecortado).


**V2.61:** **variantes de zombis** (`xbox360/zombie_variants.h`). La mayoría siguen normales:
- **Gordito:** 1 de cada 6 zombis nuevos sale con un modelo gordo del juego (también los gordos que se contagian).
  Camina más lento, aguanta el doble, no se cae al empujarlo y golpea las ventanas y puertas con más fuerza.
- **Velocista:** corre hacia ti y aguanta la mitad. 1 de cada 20 de día y 1 de cada 8 de noche (de 20:00 a 6:00).
- **Acorazado:** 1 de cada 12 zombis nuevos es un policía (sheriff en el campo) con chaleco. Los tiros al cuerpo
  no cuentan: hay que darle en la cabeza (o un golpe enorme: explosión o atropello).
- **Al volante:** de vez en cuando (cada 50-90 s, mientras la horda te persigue y vas en carro) un conductor del
  tráfico se infecta y te embiste. Con el carro parado junto a ti se baja a morder.
- **Gritón:** cuando te ve grita (V2.62: con sus propios gritos) y durante 6 s todos
  los zombis a 90 m lo oyen.
- **Pepito el kamikaze:** el mod busca solo los sitios altos mientras juegas, sin lista de lugares:
  - en carro (a más de 32 km/h) mira 85-100 m adelante: puentes, pasos elevados, vías del tren y cerros junto a la
    carretera, al menos 6 m por encima de la vía y planos (no postes ni letreros). Pepito espera en el borde;
  - a pie, en la ciudad, mira los techos a unos 22 m alrededor (al menos 8 m de alto);
  - salta cuando al carro le falta justo lo que él tarda en caer; si cae sobre el carro golpea el capó y el motor,
    o el techo y los vidrios;
  - hasta 20 m sobrevive y se levanta; más alto se revienta, salvo 1 de cada 10 («Camila Spider-Man»), que se
    levanta con más vida y viene corriendo.
  - Uno a la vez, y el siguiente tarda de 35 a 75 s.
- Probado en la simulación de Linux (`make test`): ritmo de gorditos y velocistas, carrera del velocista, el policía
  (cuerpo y cabeza), el gritón y Pepito desde un paso elevado de 13 m (salto a tiempo, cae sobre el carro y vive)
  y de 30 m (muere o «Spider-Man»). **Falta probarlo en la consola**: el embestir del conductor no tiene prueba en
  Linux, y la caída de Pepito depende de cómo el juego trate al zombi al soltarlo en el aire.


**V2.60:** **el mecánico**: el sistema de reparación completo, con un minijuego por trabajo
(`shared/mechanic_core.h`, encima del daño por piezas). A pie, junto a un auto quieto y vacío:
- **Con un repuesto en las manos** (puerta, capó, baúl, llanta o rin) junto a esa pieza dañada: mantén X.
  - Rueda: aflojar las 5 tuercas (stick izquierdo elige la tuerca, stick derecho contra el reloj), X para cambiar la
    rueda y apretarlas **en estrella** (saltando una) con el reloj. Fuera de orden queda floja (amarilla).
  - Puerta: alinearla con el stick izquierdo (se mueve con el peso) y sostenerla en el cuadro; 2 tornillos.
  - Capó y baúl: alinear, 2 tornillos y cerrar de un golpe con A en el centro de la barra (si no, mal cerrado).
- **Sin nada en las manos, frente al auto: cruceta izquierda abre el taller** con lo que se le puede hacer:
  - Parchar el motor: A en ritmo cuando la marca pasa por lo verde (6 aciertos; máximo 75 %). Muerto no se parcha.
  - Parchar el tanque: mantener RT y soltar en lo verde (sube a 45 %, sigue goteando poquito; pasarse no sirve).
  - Cambiar los vidrios: toques rápidos de X para quitar los rotos y alinear el nuevo.
  - Sacar batería, radiador, transmisión o tanque de cualquier auto (te los llevas encima, hasta 3 de cada uno, con
    la vida que tenían); Franklin y Michael desatornillan (el tanque, primero se vacía con RT); Trevor los arranca
    manteniendo X, se maltratan un poco y al arrancar un tanque puede saltar la chispa y prender ese auto.
  - Poner batería (tornillos y el cable rojo al +: si no, chispazo), radiador (tornillos y refrigerante con RT),
    transmisión (4 tornillos) o tanque (alinear, 2 correas y la manguera con RT; llega vacío).
  - Trasplante de motor: solo en un refugio y con otro auto quieto cerca como donante (motor de 40 % o más):
    4 tornillos, levantar el motor (3 aciertos) y 4 tornillos. El donante queda sin motor.
- Franklin necesita una vuelta por tornillo; Michael, vuelta y media (y se queja); Trevor, tres cuartos, pero a veces
  pasa de rosca uno y la pieza queda amarilla.
- **El ruido atrae a los zombis** (durante el trabajo te oyen desde 70 m). Si uno llega a 4 m o te golpean, sueltas la
  llave; B también la suelta. Lo apretado se queda: al volver al mismo trabajo sigues donde ibas.
- Se trabaja agachado con las animaciones del juego (las de los mecánicos de la calle).
- Sin probar en la consola. Las luces no tienen minijuego: el juego no lleva su daño por separado. Los repuestos que
  llevas encima no se guardan en la partida todavía.

**V2.59:** fuera el **segundo Chop**. Al llegar a Sandy Shores el mod ya no crea otro Chop junto a Franklin ni
teletransporta al original (eso era para cuando el piloto automático arrancaba sin él). Queda solo el Chop original:
sube al auto antes de arrancar y llega contigo.

**V2.58:** el viaje a Sandy Shores ya **no tiene piloto automático**: lo manejas tú, como quieras. Quedan las rutas
de los tres: Trevor sube al auto y va directo; Franklin recoge a Chop y va directo; Michael recoge a la familia y va
por la costa (el GPS marca la gasolinera de Pacific Bluffs, luego el cruce con la Ruta 68 en Lago Zancudo y luego
Sandy; si te saltas un punto, vale el siguiente, y llegar a Sandy por otro camino también vale). La canción del
viaje sigue sonando mientras manejas. Ya no hay cámara cinematográfica forzada, ni límite de tiempo, ni cancelación
si caes al agua, ni el cambio de estilo con la flecha izquierda. Al llegar a Sandy Shores te pide detener el
vehículo; detenido, empieza la llegada como antes (bajarse, paseo y primer contagio). La tormenta empieza 4 s
después de entrar al desierto. Si te bajas del auto a mitad del viaje, se retoma al volver al volante y el GPS sigue
donde iba.

**V2.57:** **daño por piezas** (`xbox360/damage.c`, con el núcleo compartido `shared/damage_core.h`, el mismo esquema
que la gasolina). Cada auto lleva la vida de 16 piezas: motor, radiador, batería, transmisión, tanque, 4 ruedas,
4 puertas, capó, baúl y ventanas. El daño sale de lo que hace el juego: lo hundido en el punto de cada pieza, puertas
arrancadas, ruedas reventadas, ventanas rotas y la vida del motor y del tanque; los golpes al motor también dañan el
radiador, la batería y la transmisión, y los zombis que rompen una ventana abollan esa puerta. Los autos que encuentras
ya traen desgaste por dentro.
- **Efectos** (en el auto que manejas): radiador malo, el motor se recalienta y pierde vida; motor en cero, el auto
  muere; batería débil, cuesta arrancar y las luces parpadean (muerta: no arranca); transmisión mala, velocidad máxima
  de 28, 15 o 6 m/s y tirones; tanque dañado, gotea gasolina; rueda sin vida, revienta y queda en el rin.
- **Mantener X dentro del auto:** dibujo desde arriba con cada pieza en verde, amarillo o rojo (gris si no la tiene)
  y la lista de las piezas internas en %.
- **Cambiar piezas:** con una puerta, capó, baúl, llanta o rin en las manos, junto a esa pieza dañada de un auto
  quieto y vacío, mantener X 1,5 s la pone (la pieza se gasta). No se ofrece en el auto del que la acabas de quitar.
  TU0 no tiene cómo arreglar una sola puerta: se arregla el auto entero y en el mismo fotograma se vuelve a romper lo
  demás (puertas, ruedas, ventanas, vida del motor y del tanque exactas; las abolladuras se vuelven a hacer con golpes
  en los mismos puntos, así que la forma puede cambiar un poco). Las ruedas sí tienen arreglo propio.
- Sin probar en la consola. Por ajustar con el registro: la fuerza de los golpes que rehacen las abolladuras, las
  luces (SET_VEHICLE_LIGHTS) y si la batería deja el motor apagado de verdad.

**V2.56:** durante el apocalipsis ya no llegan servicios de emergencia. El mod apaga los 14 del juego: patrullas,
helicópteros, bomberos, SWAT, ambulancias, bloqueos, barcos, ejército y demás. Los vuelve a apagar cada 1,5 s y los
enciende al salir del modo. Antes, al morir alguien (o con todo en llamas) llegaban la ambulancia, los bomberos y la
policía como si nada.

**V2.55:** el zip trae `install.txt`, la guía de instalación en español e inglés: requisitos, dónde va el plugin y
cómo ponerlo en Dash Launch, dónde va la carpeta `LSZ Music and Sounds` (raíz del disco duro o de la USB), dónde va
el paquete DLC (`Content`), cómo empezar y qué registros mandar si algo falla.

**setup2.xml en formato TU0 (después de la V2.63):** el TU0 no lee el `setup2.xml` de los DLC posteriores
(`deviceName`, `contentChangeSetGroups` con `GROUP_STARTUP`): su lector (0x829BEC88) busca `<device>` y luego
`<content>` con `<name>`, `<datfile>` y `<contentchangesets>`. Con el formato nuevo el paquete se aceptaba sin
alerta pero no se cargaba nada, y por eso salía «ningún paquete DLC detectado». `dlc/lszombi/setup2.xml` ya va en el
formato del TU0 (sin probar aún en la consola).

**V2.54:** prueba del **paquete DLC propio**. El zip trae `Content/0000000000000000/545408A7/00000002/` con un paquete
CON nuestro (tipo 2, contenido descargable de GTA V) armado por `tools/make_dlc_package.py` desde `dlc/lszombi`: solo
`setup2.xml` y un `content.xml` vacío. Cópialo al disco duro respetando esa ruta. Al entrar al modo libre el plugin
pregunta al juego (`IS_DLC_PRESENT`) si montó el nuestro y, como control, el «Holiday Gift» oficial (`mpChristmas`), y
lo avisa en pantalla: «paquete DLC cargado», «no encontrado (el de Rockstar sí)» o «ningún paquete DLC detectado». El
registro anota también cuántos vehículos DLC hay. El formato (hashes SHA-1 por bloque, hash raíz, Content ID) se
comprobó contra un paquete oficial; `make_dlc_package.py check <paquete>` lo verifica. Va sin firmar (ver V2.62).

**V2.53:** el avance de la historia se guarda **dentro de la partida de GTA**. El mod lo anota en la estadística del modo
historia `CITIES_PASSED` (sobrante de otro diseño; el ejecutable de TU0 solo la sube a números pequeños), con una marca
propia, un número de apocalipsis y qué huidas terminaste, el encuentro, la presentación y si Tracey se quedó. Se guarda
cuando **tú guardas la partida en GTA**. Al cargar, unos 3 s después de volver al juego, el mod lee la estadística: si la
partida tiene apocalipsis, lo retoma (brote activo, tormenta, las huidas hechas no se repiten; si las tres estaban hechas,
los tres siguen en Paleto Bay). Si cargas una partida de antes del apocalipsis, el mod vuelve a cero y lo
empieza de nuevo solo (sin combinación de botones). Si guardaste en mitad de una huida, se retoma desde el último punto seguro (esa huida empieza otra vez).
Las piezas de los refugios todavía no se separan por apocalipsis. Pendiente de probar en la consola: que GTA guarde y
cargue esa estadística con la partida.

**V2.52:** controles nuevos para los vehículos (LB abría el menú de armas). **Mantén Y** en el baúl para empujar el auto
hacia adelante, o en el capó para empujarlo hacia atrás (en el teclado USB sigue siendo **G**). **Mantén Y** (0,6 s) junto
a un auto volcado para enderezarlo. En esas zonas el mod desactiva la acción de subirse al auto, igual que la X con las
piezas, así que Franklin no intenta entrar; en las puertas la Y sigue funcionando normal. Se quitó la barrera (voltear de
lado un auto sano en un refugio con LB + Y). La animación propia de empujar, la de enderezar y la de la volqueta están en
camino; mientras tanto la acción se hace sin animación. Pendiente de probar en la consola.

**V2.51:** «Cómo quedó todo», la presentación del mod, con su canción («As the Sky Collapses»,
`Music\LSZ-Presentacion.pcm`, 1:47, suena una sola vez). Empieza justo después del encuentro de Paleto Bay (también si
el encuentro se salta con B; no si se cortó por una pausa o una muerte). De noche (21:30) y despejado (sin niebla, para que combine con el mod gráfico). Doce tomas
lejanas al ritmo de la canción: Paleto Bay con los tres en la gasolinera, el Chiliad (piano), Grapeseed ardiendo (el
golpe de entrada, 0:21), el aeródromo de Sandy (Tracey en la pista si la dejaste), el cráter del cañón, el letrero de
Vinewood ardiendo, y en el clímax (1:04-1:25) Los Santos en llamas: el centro, la autopista, la mansión de Michael,
Forum Drive y un avión ardiendo en el aeropuerto. Después la cámara se aleja del Maze Bank, la pantalla se va a negro
(1:33) y con el golpe final (1:36) aparece «LOS SANTOS ZOMBI» en rojo, con la letra de los títulos de GTA. El juego carga
la zona donde mira cada toma; para tapar la carga, cada toma entra desde negro en medio segundo. Mientras dura, el
jugador, los clones, Chop y la familia quedan quietos y protegidos. Al terminar se devuelven la cámara, el clima y todo
lo demás. B la salta. Pendiente de probar en la consola: los puntos exactos de cada toma y cuánto tarda en cargar cada
zona.

**V2.50:** el encuentro de los tres en la gasolinera de la entrada de Paleto Bay. Las huidas ahora terminan en esa
gasolinera. El que llega sin ser el último se queda esperando: un clon con su misma ropa (Chop junto a Franklin; Amanda
y Jimmy junto a Michael, todos protegidos). El clon es invisible hasta que cambias de personaje, para que no se vean dos.
A los 7 s sale «Mientras tanto, en Sandy Shores...» y la ayuda dice a quién cambiar con la cruceta abajo (el cambio del
propio juego); la huida del siguiente empieza sola. Cuando llega el último, cinemática con su canción (una sola vez,
`Music\LSZ-Encuentro-Trevor.pcm`, `-Franklin.pcm` o `-Michael.pcm`), al atardecer: el coche se acerca por la carretera,
frena junto a los surtidores con el golpe de la batería, el personaje se baja y vienen los diálogos. Los subtítulos van
con colores (Michael azul, Franklin verde, Trevor naranja, Amanda morado, Jimmy amarillo) y cada uno suelta una frase de
voz ambiental del propio juego. En el bajón de la canción va el chiste del surtidor gratis y al final los tres miran al
sur. Trevor último («Asphalt Teeth», 48 s): el Phantom frena encima del andén. Franklin último («Keys Against the
Brick», 48 s): el Buffalo llega con las ventanas rotas y Chop sale corriendo hacia Trevor. Michael último («Asphalt and
Palm Trees», 60 s): el carro con un solo faro y sin puerta. Según lo que pasó en el aeródromo, Trevor pregunta por
Tracey o Amanda dice que la esperaron; Jimmy pregunta por el wifi si sigue vivo. B salta la cinemática (desde la segunda
toma); una pausa o morir la da por terminada. El reproductor ahora cambia de canción aunque no haya silencio en medio
(de la huida al encuentro). Pendiente de probar en la consola: los puntos exactos de la gasolinera, por dónde aparece el
coche y si la voz ambiental suena en TU0. El log anota todo en metros.

**V2.49:** la huida de Michael, con cinemáticas y su canción («Skyline in the Rearview»,
`Music\LSZ-Michael-Huida.pcm`, suena una sola vez), y la fase 3 del combustible: cargar un jet con Jet A1 desde una
cisterna. A los 5 minutos de brote con Michael, la ruta marca el aeródromo de Sandy Shores. En la cabecera de la pista
espera un Shamal con el 3 % de combustible y, junto al hangar, una cisterna de Jet A1. Amanda y Jimmy son invencibles
durante la misión. Cinemática de entrada de 22 s (el aeródromo, el jet, Amanda y Jimmy discutiendo, Michael mirando su
retiro soñado, la horda, la cisterna); B la salta. Contrarreloj: la horda llega a la 1:17 de la canción. Se lleva la
cisterna hasta el jet, a pie junto al jet se mantiene cruceta derecha y el jet sube un 1 % cada 150 ms; al 95 % está
listo. Michael sube y la familia con él; el motor no arranca hasta el despegue. En el bajón de la canción, Tracey (ya
contagiada) corre por la pista detrás del jet: RT despega sin ella; B la espera, la horda alcanza el jet y hay que
despegar a mano. Con el clímax (1:45), despegue en cinemática pilotado por el juego; después vuelas tú. Sobre Los
Santos, cinemática corta con la ciudad ardiendo atrás. Luego, aterrizar a mano en la pista de McKenzie (Grapeseed): el
tren se baja solo al acercarse. Al tocar pista, cinemática final: Michael baja, mira al sur y encuentra un Tornado sin
la puerta del conductor y con el faro izquierdo roto («Claro. Sin puerta»). Ruta a Paleto Bay; la familia sube con él.
Los aviones y helicópteros ahora gastan mucho menos combustible (antes un jet lleno volaba unos 100 s; ahora unos 9
minutos). El cambio está en el núcleo compartido, así que también le llega a AETHER. El log anota dónde quedó el jet y
el carro, en metros, y cada toma.

**V2.48:** la huida de Franklin, con cinemáticas y su canción («Run Through the Ruins», `Music\LSZ-Franklin-Huida.pcm`,
suena una sola vez). A los 5 minutos de brote con Franklin, la ruta marca su Buffalo (si ya no está, aparece uno en la
carretera). Chop tiene que estar: si no, aparece a su lado. Chop es invencible durante la misión. Al llegar:
cinemática de entrada de 20 s (plano aéreo, Chop le ladra al horizonte, la horda, «Chop, vamonos», suben y arrancan),
con la canción desde su primer segundo; B la salta. Hacia el norte por Grapeseed hay que ir a fondo: los zombis salen
al camino por delante, y a menos de 40 km/h más de 2 s la horda alcanza el Buffalo (daño y ventanas rotas). Si el
Buffalo no aguanta, a los 20 s hay otro intento. En Grapeseed, dos camiones en llamas cortan la calle con un hueco en
medio: cámara lenta (la habilidad de Franklin) mientras se pasa por el hueco. Pasada la barricada y con la canción en
su pausa (1:41), cinemática: el Buffalo frena y Chop salta detrás de un zombi. «Vuelve por Chop!»: hay zombis
alrededor de él. Al llegar, cinemática: Chop vuelve a subir y Franklin dice «Tu me vas a matar, perro». Después, el
aviso de emergencia y la ruta a Paleto Bay, con los zombis todavía saliendo al camino. Si no se pasa por la barricada
(otra calle), Chop salta igual a los 2:11 de canción. El log anota en metros el punto de la barricada y cada toma.

**V2.47:** la huida de Trevor con cinemáticas y su canción («The Concrete Turn», `Music\LSZ-Trevor-Huida.pcm`,
suena una sola vez). El camión cisterna ahora espera en un punto fijo de la Route 68, al este de Harmony, y la ruta
lo marca; la canción no suena de camino. Al llegar: cinemática de entrada de 21 s (plano aéreo, el tanque, Trevor
se baja y lo mira, la horda en el horizonte, sube y arranca), con la canción desde su primer segundo; B la salta. Por
la Route 68 hay que ir a fondo: a menos de 40 km/h más de 2 s, la horda alcanza el remolque y lo va rompiendo. En el
cañón, al soltar el remolque, cinemática del disparo en cámara lenta: Trevor se asoma y el jugador solo mueve la mira
(stick derecho) hasta el remolque y dispara con RT (a los 6 s dispara él solo). Explosión en cadena con primer plano y
plano amplio, y cinemática de la partida: el tractor se aleja y la cámara sube. Después, el aviso de emergencia y la
ruta a Paleto Bay. Si se pausa en una cinemática, se devuelve la cámara y al volver se sigue jugando. El log anota en
metros el punto del camión, el del cañón y el de Paleto Bay, y cada toma.


**V2.46:** «Huida de Sandy Shores», la de Trevor (primera versión, sin cinemática ni canción todavía). Con Trevor, a
los 5 minutos de brote sale «Sandy Shores esta perdido. Consigue el camion cisterna» y aparece un Phantom con remolque
cisterna en la carretera, unos 70 m delante. Con el remolque enganchado se va por la Route 68 hacia el oeste mientras
la horda sale detrás del camión. El remolque es frágil: si su salud baja de 450 (de 1000) explota y a los 20 s aparece
otro camión. Si se suelta solo, se vuelve a enganchar al acercarse. En el cañón al oeste de Harmony (punto aproximado;
el log anota el punto real de la carretera) sale «Manten D-pad izquierda para soltar el remolque»: el remolque sigue
con la velocidad del camión y se queda atrás. Al dispararle (o a los 15 s, por una fuga) explota en cadena: 5
explosiones y fuego. Después, rumbo a Paleto Bay. Todo queda en el log con «huida:».

**V2.45:** ¡la música del viaje suena! (confirmado en la consola con la V2.44). El paquete ya trae un solo plugin,
`LosSantosZombi-TU0.xex`: se quitó la versión SinAudio, que se hizo en la V2.28 para aislar el cuelgue de Trevor y
ya solo confundía.

**V2.44:** segundo arreglo de la música del viaje. Con la V2.43 el reproductor ya seguía vivo dentro de GTA V, pero no
se enteraba del pedido: el aviso era un evento creado del lado del sistema y el script de GTA V lo tocaba desde el lado
del juego, donde ese evento no existe. Ahora el reproductor revisa él mismo cada 50 ms si hay que sonar o parar. Si
un intento falla (no hay canción, sin memoria, el mezclador la rechaza) no lo repite hasta el siguiente viaje.

**V2.43:** arreglo de la música del viaje. El reproductor corría en un hilo normal que se creaba con Aurora abierto, y la
consola lo terminaba al cerrar Aurora para abrir GTA V; por eso no sonaba ninguna canción (y el log no tenía ninguna
línea «Audio del viaje:»). Ahora es un hilo del sistema, como el principal del plugin. El log dice si el reproductor
está vivo al arrancar y otra vez con GTA V abierto («Audio del viaje (...): reproductor en marcha»).

**V2.42:** el viaje de Michael. Con Michael aparece «Recoge a tu familia en casa» y la ruta a la mansión de Rockford
Hills; allí se reúnen Amanda, Jimmy y Tracey (los que ya estén cerca, y si no se crean junto a él; tras 15 s se va con
los que haya). Al subir al vehículo, cada uno va a su asiento (Amanda delante, Jimmy y Tracey detrás); a los 2 s se
mete en el asiento a quien no haya subido y a los 6 s se arranca igual. El viaje va por la costa: Great Ocean Highway
hasta la gasolinera de Pacific Bluffs, sigue hasta el cruce con la Ruta 68 en Lago Zancudo y de ahí al desierto y a
Sandy Shores (hasta 15 minutos). Suena «Last Train from 4th Street» (`Music/LSZ-Michael.pcm`, en estéreo). En Sandy
Shores la primera contagiada es Tracey: sale del grupo de Michael y el primer infectado va a por ella.

**V2.41:** cargar, soltar y lanzar piezas, usando el esqueleto de Franklin (`player_one.xft`). Las piezas pequeñas
(neumático, rin, placa, ladrillo) van en el punto de agarre de la mano derecha (`PH_R_Hand`, 28422), donde el juego
pone las armas; las grandes (puertas, capó, tapa del baúl, vallas) van delante del cuerpo con los brazos en pose de
cargar (animación del gimnasio de Vespucci, de cintura para arriba, caminando). Con una pieza: **B** la suelta a tus
pies y **Y** la lanza hacia delante (las pequeñas llegan más lejos); mientras cargas no se golpea, no se recarga y no
se sube a autos. Las piezas soltadas se vuelven a recoger con X. Cada animación tiene alternativas: el registro anota
cuál cargó. La manguera de la gasolina pasa a la mano izquierda (`SKEL_L_Hand`, 18905).

**V2.40:** gasolina, con el mismo sistema que Aether 360 (`shared/fuel_core.h`). Después de llegar a Sandy Shores
cada vehículo gasta según su clase y su velocidad; al final el motor tose y, vacío, se apaga. Los autos que encuentras
traen poca (del 5 al 45 %); el del viaje llega con el 70 %. Indicador abajo a la derecha e iconos de las 27
gasolineras en el mapa. Bájate junto a un surtidor con tu vehículo cerca y pulsa **cruceta derecha**: el personaje
sostiene la manguera y el tanque sube un 1 % cada 0,15 s. Gratis: en el apocalipsis no queda nadie que cobre. Para al
llenarse, al pulsar otra vez la cruceta derecha o al alejarte.

**V2.39:** una canción para cada personaje en el viaje: «Iron and Pine» para Franklin (`Music/LSZ-Franklin.pcm`)
y «White Knuckle Grip» para Trevor (`Music/LSZ-Trevor.pcm`), normalizadas a -14 LUFS. Si falta la de un personaje
suena la del otro, y si no hay ninguna, la antigua `LSZ-Rumbo-al-desierto.pcm`. Para preparar otra canción:
`python3 audio/build_travel_pcm.py <original> <salida.pcm>` (cualquier formato que lea ffmpeg).

**V2.38:** la canción del viaje se lee del disco por bloques mientras suena, en vez de cargarse entera: puede durar
lo que sea y ya no ocupa memoria del juego. Admite estéreo a 48000 Hz (formato nuevo con cabecera «LSZA») y sigue
leyendo el archivo antiguo (mono a 24000 Hz). Suena al volumen completo (antes se reproducía a la mitad), y al
preparar la canción se normaliza con ffmpeg a -14 LUFS. 
**V2.37:** registro detallado al desmontar piezas de autos (qué auto y pieza, si la animación cargó, si la pieza se
quitó, por qué se cancela) y vigilancia del auto durante 3 s, para encontrar por qué a veces desaparece. También se
anota cuándo el juego borra o el mod suelta un auto abandonado.

**V2.36:** la tormenta del viaje empieza unos 100 m después de entrar en el desierto (4 s después de que se active la
cámara cinematográfica), en vez de al llegar a la pista.

**V2.35:** la carpeta `LSZ Music and Sounds` se organiza en subcarpetas: `Music` (la canción del viaje va en
`Music\LSZ-Rumbo-al-desierto.pcm`), `Sounds` y `Effects` (para más adelante). El plugin las crea al arrancar y sigue
encontrando la canción en el sitio antiguo, avisando en el registro. El zip ya viene ordenado para copiar tal cual
a la raíz del disco o de la USB: los dos `.xex` y la carpeta de sonido.

**V2.34:** mundo del brote más vivo. Solo 1 de cada 3 conductores es un superviviente loco (unos 160 km/h, agresividad
al máximo); los demás abandonan el vehículo y huyen, y hay menos tráfico. En el campo, los grupos grandes son raros
(1 de cada 5 intentos, de 4 a 6 minutos entre uno y otro, y nunca fuera de la carretera), y salen más zombis
solitarios, lejos (110-150 m), que caminan hacia el jugador y solo atacan de cerca. Autos abandonados: hasta 22 en la
ciudad (con autobuses, camiones y chatarra oxidada), 1-3 fuera; cada uno con puertas abiertas o arrancadas, sin capó,
hecho chatarra o estrellado fuera de la carretera (o dentro del agua si hay un río o lago al lado).

**V2.33:** con Franklin, el viaje no arranca hasta que Chop está dentro: se le ordena subir al instante y, si a los
2 s no ha subido, se le mete en el asiento (si no hay asiento libre o a los 6 s sigue fuera, se viaja sin él).
Nuevo estilo de conducción por defecto, «modo loco»: adelanta, va en contravía y se salta semáforos, pero sin los
volantazos de esquivar que lo tiraban por los barrancos. La flecha izquierda durante el viaje cambia al estilo antiguo.

**V2.32:** la V2.31 corrigió las direcciones pero no sus firmas, y el plugin se apagaba entero al arrancar
(sin ruta ni misiones). Firmas actualizadas; desde ahora `tools/check_signatures.py` comprueba todas las firmas
contra la imagen del ejecutable antes de cada versión.

**V2.31** (no usar: no arrancaba): corregidos los dos cuelgues. Eran cuatro direcciones de funciones del juego mal escritas desde la V2.25:
`IS_THIS_MODEL_A_BOAT/PLANE/HELI` (colgaban el juego al empezar el brote en cuanto había un auto cerca) y
`SET_CAM_ACTIVE` (colgaba la cámara del viaje). El viaje no crea cámara propia: al entrar en el desierto de Trevor
se activa la cámara cinematográfica del juego (la de mantener B), y se desactiva al estacionar. La escena del
primer infectado vuelve a usar su cámara de guion.

**V2.30:** el viaje a Sandy Shores ya no usa cámara cinematográfica (era lo que colgaba el juego con Trevor):
el jugador mira el paisaje libremente mientras el personaje conduce. La conducción va más despacio (28 m/s),
si el coche se queda atascado 5 s se repite la orden hasta 3 veces, y si cae al agua el viaje se cancela.
Franklin ya inicia la autoconducción desde la mansión de Vinewood: Chop aparece a su lado.
La cámara sigue en el código y solo se compila con `-DLSZ_SCENE_CAMERA`.

**V2.27:** el registro ampliado ya no crece sin parar (la V2.26 llegó a 68 MB y daba lag): los pasos solo se anotan
cada 100 ms, con un máximo de 400 por ventana y 20 000 por sesión, y la palanca y las ventanas del mando solo cuentan
con el brote empezado. Además, el viaje automático ya no arranca mientras el jugador se está subiendo a un vehículo
(sacar al taxista, entrar por la puerta…): espera a que esté sentado del todo al volante durante 1,5 s.

**V2.26 (registro ampliado):** el registro anota siempre los cambios del mando (cada botón y la palanca), las subidas y
bajadas del vehículo, la pausa del modo libre y las acciones del mod (voltear, recoger, bajar al infectado…). Durante los
primeros 90 segundos del brote, y 5 segundos después de tocar el mando, anota además cada paso del bucle del mod con su
tiempo en ms y un número de orden: si el juego se cae, la última línea dice en qué paso estaba. Fuera de esas ventanas
no se anotan pasos, para no ralentizar el juego. El resto del comportamiento es el de la V2.25.


Plugin de Dash Launch para GTA V Xbox 360 TU0, disco de juego con Media ID 79E465C5. Reemplaza el plugin anterior en su espacio de Dash Launch, guarda y reinicia.

En modo historia, Franklin primero recoge a Chop y luego se pone al volante de un auto. Chop se reúne con Franklin a pie tras la llegada. Con Trevor, el único objetivo de partida es subir a un auto. La secuencia toma el volante desde donde estés y sigue la vía hasta el desierto de Trevor. Franklin solicita 44 m/s de crucero y Trevor 38 m/s. La maniobra final baja a 9 m/s. La tormenta dura cinco minutos de juego desde la llegada al aeródromo. Después de estacionar, el protagonista se baja y camina despacio durante unos diez segundos. Recuperas el control con el objetivo «Explora Sandy Shores». A los 25 segundos, el mod comienza a generar dos personajes en el aeródromo y cambia a la cámara del primer infectado cuando la pareja está lista. Luego recuperas el control y comienza el brote. Si el carro no logra estacionarse, ponte al volante de un auto para reintentar el trayecto.

La conducción alterna tomas frontales, laterales, traseras y elevadas. La cinemática reutiliza una sola cámara por secuencia y cambia su encuadre entre tomas. El paseo y la persecución del primer infectado también cambian de ángulo.

La radio se apaga durante el viaje automático. La V2.25 vuelve a solicitar la reproducción PCM del ambiente del viaje. Corrige la vida útil del descriptor que el sistema de audio conserva después de registrar el cliente. La pista provista se decodifica desde `audio/LSZ-Rumbo-al-desierto.xma` y se distribuye como `LSZ Music and Sounds/LSZ-Rumbo-al-desierto.pcm`. Coloca la carpeta completa en la raíz de la memoria USB desde la que usas el plugin. El mod busca primero en disco interno y luego en hasta tres dispositivos USB. La cámara mantiene el ajuste de V2.24 que reutiliza una cámara durante la secuencia.

Esta compilación permite comprobar si la cinemática se reproduce con audio activado en la consola. Las pruebas de Linux no verifican el controlador de audio de GTA V ni la imagen de la Xbox 360. Si ocurre un bloqueo, conserva la V2.24 para recuperar la prueba sin audio y anota el momento exacto del fallo. El registro `LosSantosZombi-V1.log` en la raíz del USB puede mostrar «pista iniciada», «archivo PCM ausente» o un error del mezclador.

### Conducta y animaciones

Al recuperarse de una caída o de un atropello, un infectado vivo recupera su tarea. El plugin bloquea los eventos ambientales que suelen sustituir la tarea por huida y vuelve a aplicar la persecución periódicamente.

`animations/zombie_motions.blend` contiene las ocho acciones editables en un esqueleto de autoría con nombres y etiquetas de huesos de GTA V. `animations/zombie_motions.gltf` conserva las mismas poses en formato de intercambio. Los scripts de la carpeta reconstruyen ambos archivos.

El plugin solicita el diccionario `lsz_zombie_motions` a GTA. Cuando el juego lo registra y carga, el código elige los clips originales para reposo, marcha, persecución, mordida, reacción, transformación y recuperación. Franklin tiene su propia marcha. Queda pendiente generar el recurso de animación con formato Xbox 360, ajustarlo al esqueleto exacto del juego y montarlo en sus archivos. Esta entrega contiene las fuentes y el selector del plugin. GTA conserva los clips anteriores mientras el diccionario personalizado no esté cargado.

#### Preparación del banco para TU0

`animations/lsz_zombie_motions.ycd.xml` contiene las ocho animaciones muestreadas sobre el esqueleto de autoría. Sirve de archivo intermedio para inspeccionar las pistas y sus enlaces con los clips del plugin. La caminata de Franklin se puede exportar sola para verificar la integración antes de cargar el banco completo.

Con Blender 4.3 y el módulo [szio](https://github.com/Sollumz/szio) disponible para su Python, ejecuta desde la raíz del proyecto:

```sh
blender -b animations/zombie_motions.blend --python-use-system-env --python-exit-code 1 \
  -P animations/export_zombie_tracks.py -- \
  --armature 'Rig de animaciones' --clip franklin_infected_walk marcha_franklin.ycd.xml
```

Para exportar los ocho clips, omite `--clip`. Para adaptar el movimiento al esqueleto definitivo, abre un `.blend` que contenga el esqueleto importado de TU0 y pasa su nombre con `--armature`. El exportador toma en cuenta la pose de reposo y el padre inmediato de cada hueso. La coincidencia de nombres por sí sola deja pendiente la revisión visual en el modelo real.

Extrae un `.xcd` original de caminata como recurso con cabecera y conserva su ruta dentro del RPF. `python3 tools/inspect_animation_resource.py muestra.xcd` informa qué cabecera trae y lista los clips en diccionarios de Xbox 360 versión 45 exportados sin compresión. Se verificó el índice con muestras de Franklin y Trevor.

#### Caminar zombi de Franklin en formato nativo (360)

`tools/ycd360.py` lee y escribe las secuencias de animación de la 360. Usa el formato de CodeWalker con los campos en big endian. Al releer un archivo escrito, el error es de 0,03 grados.

`animations/make_zombie_walk.py` arma el caminar zombi sobre el caminar original de Franklin, `pack:/walk.clip` de `move_p_m_one.xcd`, con el esqueleto estándar de un modelo de peatón extraído por el autor (por ejemplo `ig_abigail.xdd`):
- Son los mismos 4 pasos, 1,5 veces más lentos: 6,3 s y unos 0,86 m/s.
- La zancada es más corta y la pierna derecha va casi rígida.
- La espalda va encorvada e inclinada, la cabeza ladeada y los brazos al frente con las manos caídas.

La animación nueva se agrega en páginas de 8 KB al final del recurso y el clip `walk` apunta a ella. Los demás clips no cambian.

```sh
python3 animations/make_zombie_walk.py move_p_m_one.xcd ig_abigail.xdd move_p_m_one_zombi.xcd vista.png
```

Las pistas viejas de `lsz_zombie_motions.ycd.xml` (Blender) no sirven para el juego. Sus ejes no coinciden con los huesos de GTA: las rodillas giran en X en vez de Z. Además, el hueso 43810 es `RB_R_ForeArmRoll`, no el antebrazo. Los otros clips zombis se van a rehacer con el mismo método que el caminar. La prueba en la consola sigue pendiente.

La prueba de integración requiere un `.xcd` generado con las pistas originales dentro de un RPF que TU0 lea. Comprueba que el plugin detecte el diccionario y que Franklin reproduzca la caminata dentro del juego antes de empaquetar la versión jugable.

### Funciones del modo zombi en Xbox 360

La V2.12 limita las consultas de proximidad según el umbral de la oleada y evita repetir parte de las órdenes de comportamiento de los infectados en cada barrido. Esto reduce las llamadas del plugin durante las hordas. La tasa de cuadros se comprueba en la consola.

- Al alcanzar a una víctima a pie, el zombi se abalanza y la víctima retrocede. La escena reutiliza dos clips de combate del juego. El contagio se confirma si ambos siguen al alcance en el momento del contacto.
- Los casos nuevos tardan 25 segundos en activarse. Cerca del final de la incubación se ve la tos y luego el tambaleo, antes de que entre la marcha de infectado. Si controlas al personaje, se aplica la animación al torso para conservar el movimiento. Al llegar a seis activos, parte de la horda persigue al jugador y los demás siguen buscando civiles. Los que alcanzan tu vehículo pueden romper sus ventanillas laterales.
- El brote continúa por todo el mapa durante la sesión. Fuera de Los Santos aparecen infectados sueltos y oleadas de hasta 20. Dentro de la ciudad, las hordas toman tamaños aleatorios entre 6 y 100 y se forman en tandas en los puntos fuera de cámara. Los grupos dan un aviso de murmullos al detectarte. Un vehículo rápido puede alertarlos desde más lejos. Parte del grupo puede seguir tras los civiles cercanos.
- El límite mundial simulado es de 700 casos, incluyendo casos que aún se incuban y los que están fuera de la zona cargada. Hay un límite de 116 infectados activos o en incubación cerca del jugador en la ciudad y de 56 para nuevas incorporaciones fuera de ella. Hasta 20 perseguidores conservan su avance cuando se descargan. Pueden reincorporarse fuera de cámara cuando su tiempo de viaje les permite llegar.
- Franklin, Trevor, Michael y personajes como Denise pueden contagiarse por contacto. Tras la incubación aparecen síntomas. Los protagonistas infectados conservan el movimiento a pie, con una cadencia irregular. En modo libre se bloquean el disparo, la entrada a vehículos y los mandos de conducción. Si se convierten dentro de un vehículo, se les ordena salir. Los infectados dejan de elegir al protagonista convertido como objetivo. Los actores secundarios contagian y persiguen cuando están disponibles como peatones de modo libre.
- La tormenta desactiva la búsqueda policial en modo libre, borra las estrellas y dispersa patrullas ambientales. Los refuerzos del brote combaten a los infectados y después se retiran.
- Al sintonizar una emisora en el vehículo, el mod apaga la música y solicita el bucle de estática del juego. Al elegir radio apagada o salir del vehículo, detiene el sonido.
- Con la tormenta se desactiva la reaparición ambiental de peatones en todo el mapa. Algunos civiles huyen a pie, sigue habiendo conductores en movimiento y se generan infectados sueltos y oleadas. Aparecen autos y algunos camiones vacíos fuera de la vista, con más intentos en vías principales. Los vehículos abandonados se pueden conducir y desarmar con los controles del mod.
- Para el parkour, empuja la palanca hacia un borde bajo y pulsa **X**, o mantenla durante un salto corto. El mod comprueba que haya un borde, espacio por encima y superficie arriba, y pide a GTA la maniobra de trepar. La recogida de piezas conserva prioridad.
- Se desactivan los escenarios de martillo, taladro y soldadura. Los NPC ambientales que ya los ejecutaban se dispersan. El control de esos escenarios no silencia las pistas ambientales fijas de los edificios.
- Los cuatro refugios empiezan vacíos. Puedes construir cerca de la casa de la tía de Franklin, su casa de Vinewood, la residencia de Michael y la caravana de Trevor. La chatarrería del desierto ofrece un lote físico de piezas. El guardado local conserva hasta 48 defensas y registra el material ya recogido de ese lote.
- Acércate a una pieza suelta o a un panel intacto de un auto estacionado y vacío. El círculo amarillo señala la pieza y el aviso indica qué puedes recoger. Mantén **X** durante medio segundo. Puedes sacar puertas, capós y tapas del baúl. El marcador también detecta neumáticos, rines y placas montados, según los puntos de cada modelo. Busca la pieza a pie en vehículos parados y vacíos, incluidos camiones, camionetas y tractomulas. La extracción usa poses y tiempos de la pieza definidos por el mod sobre clips de personaje de GTA. El neumático queda reventado, el rin se registra como retirado y la inscripción de la placa se borra. TU0 conserva las mallas originales del rin y la placa. El círculo se oculta dentro de los vehículos y el salto se bloquea cuando X está reservada para una interacción. Dentro del perímetro de un refugio, mira hacia donde la quieres poner y **mantén X** otra vez. **Cruceta arriba o abajo** cambia entre altura de suelo/andén, puerta y ventana. El círculo y el aviso muestran la altura seleccionada antes de colocar. Puedes levantar una defensa ya colocada.
- **Empujar un auto**. A pie, sitúate frente al baúl de un auto vacío y casi detenido. Mantén **Y** (o **G** en un teclado USB que la consola reconozca). También desde el capó, y entonces rueda hacia atrás. Camina detrás mientras el auto rueda. El empuje se interrumpe al soltar el control, alejarte o si alguien se sube. El círculo sigue sirviendo para ubicar la interacción.
- **Mantén X** junto al círculo de una volqueta detenida para sujetar la pieza en la caja. Se admiten tres volquetas cargadas a la vez, con hasta ocho piezas por caja. Puedes volver a recoger las piezas de cualquiera de las tres. En un refugio, añade **RB** para elegir la volqueta en vez de colocar en el suelo. La carga física existe y el ascenso y lanzamiento del personaje todavía siguen pendientes. **Mantener Y** junto a un auto volcado y vacío lo endereza.
- Quedan pendientes la electricidad de las rejas y la selección automática de protagonista.

El registro y las defensas se guardan juntos. En consolas sin disco interno quedan en la raíz de la primera memoria USB disponible, normalmente `Usb0:`. El archivo `LosSantosZombi-V1.log` incluye la detección de GTA V, la conexión con el modo libre y el inicio automático de Sandy Shores. Si hay un disco interno utilizable se usa primero para conservar los guardados existentes.

```sh
make -C xbox360 BUILD_DIR=build-v212 XSDK_DIR=/ruta/xsdk XSDK_TOOLCHAIN=/ruta/xsdk-gcc \
  NAME=LosSantosZombi-V2.12-TU0 SOURCE=sandy_tu0.c HEADERS=tu0_title.h PHASE_ONE=1
```

El resto del documento recoge el diseño del prototipo de Linux y las versiones de prueba previas.
## Jugabilidad implementada en la lógica

- La primera llegada a Sandy Shores pone a Trevor al volante de su camioneta a toda velocidad bajo la tormenta. Si Trevor está bloqueado, Franklin llega en su propio carro con Chop de copiloto. Michael sirve de respaldo si es el único disponible.
- La introducción espera a que el juego confirme que el personaje llegó, que la zona cargó y que ya está la tormenta. Después de 45 segundos de juego libre, se solicita convertir a un solo NPC local. Si no hay un NPC válido, espera.
- El contagio avanza entre NPC. Un infectado confirmado puede exponer a otro en su distrito o el adyacente. Cada infectado espera al menos 15 segundos entre exposiciones. Un nuevo caso tarda 25 segundos en poder convertirse y el motor admite 290 NPC activos por defecto entre convertidos y pendientes. El ajuste acepta hasta 542 para pruebas. Al bajar el presupuesto, se frenan las nuevas altas sin borrar NPC que ya estén activos. La cifra configura el motor y no corresponde a una medición de FPS en consola. La ruta de expansión es Sandy Shores, Grand Senora, Route 68 y Los Santos.
- Los refugios de Franklin, Michael y Trevor empiezan vacíos. Una pieza debe existir en el mundo antes de recogerse. Se pueden aprovechar puertas, capós, tapas del baúl y ruedas de vehículos, además de neumáticos sueltos y rejas metálicas. Los ladrillos proceden del edificio en construcción inconcluso. Las cercas eléctricas se habilitan como botín cuando la estación de policía está completamente abandonada. El jugador decide posición y orientación dentro de los límites del refugio. Puede desmontar una pieza y llevarla a otra casa.
- La volqueta tiene 24 posiciones para mezclar piezas. La carga se registra al confirmar el aterrizaje del lanzamiento tras la subida a la caja. Si se cancela, el objeto conserva su estado anterior. Las piezas se pueden bajar al suelo o usar para construir. Las posiciones de carga se conservan al guardar.
- Los vehículos vacíos pueden usarse como paredes, rodar sobre cualquiera de sus costados y volver a quedar sobre las ruedas. La acción está disponible fuera del refugio, siempre que haya espacio y la física confirme la orientación final. Un vehículo vuelto a enderezar puede liberarse como barrera.
- Las rejas eléctricas exigen un generador funcional y con combustible en el mismo refugio. Una reja sin corriente funciona como cerca.
- El guardado registra posiciones, estado de las piezas, transporte, orientación de vehículos y avance por distrito. La versión LSZ4 lee guardados LSZ2 y LSZ3. Los identificadores temporales de NPC se descartan al cargar. Los infectados confirmados pueden recuperarse gradualmente sobre NPC ambientales en su zona, con el límite global de NPC. Los casos que seguían pendientes de convertirse antes de cerrar la partida se descartan.

## Controles y parkour

Con X pulsada brevemente fuera de una interacción, el juego recibe la acción normal de saltar o trepar. Si hay una pieza al alcance, mantener X durante 500 ms solicita levantarla. Acercarse a una volqueta detenida con esa pieza y mantener X solicita subir y lanzarla a la caja. Ambas acciones se confirman al terminar la animación. El control de carga se cancela si cambia el objetivo o se pierde el control del personaje.

El agarre automático requiere un salto dirigido a un borde, espacio para las manos y la salida y una caída dentro de los límites de alcance. Colgado, X sube y B suelta. Las aterrizadas de pie de impacto moderado pueden llevar a una rodada cuando hay espacio. El adaptador aporta las comprobaciones de geometría y aplica las animaciones en el juego. Los umbrales del código son iniciales y requieren calibración en consola.

## Calles y tráfico durante el brote

La evacuación de cada distrito se activa cuando allí se confirma el primer infectado. El juego libre deja de pedir peatones y tráfico normal en ese distrito. En Los Santos esto sucede cuando el brote llega a la ciudad. Los únicos conductores ambientales que se habilitan entonces son los que intentan escapar en rutas de salida. El adaptador recibe un objetivo de velocidad y un máximo local de un conductor en calles y montaña o dos en autopista. Los intentos están espaciados para evitar tráfico continuo. Las reglas ambientales se desactivan durante las misiones.

Los vehículos abandonados se distribuyen por tramos estables. Las autopistas pueden tener grupos de cuatro a ocho. En las calles aparecen grupos de dos a cuatro y en montaña aparece un vehículo aislado en algunos tramos. La mezcla incluye carros, vans, camionetas, buses, camiones, tractocamiones, remolques y volquetas. Las montañas tienen principalmente vehículos más pequeños. Si el jugador se lleva un vehículo del tramo para conducirlo, desarmarlo por completo o usarlo como pared, su identificador puede registrarse en el guardado para que ese espacio quede vacío incluso al recargar.

## Integración pendiente en Xbox 360

Implementar `StoryGame` para la actualización de título que se confirme en Aurora. Ejecutar el flujo desde un punto seguro del juego, solo en modo historia libre. La implementación de llegada debe terminar el cambio de personaje, cargar las colisiones antes de devolver el control y aplicar la tormenta y confirmar el carro, el conductor y Chop cuando corresponda. Hacer que Chop siga a Franklin al salir, sin modificar el progreso de misiones, y devolver el control de Trevor en una recta segura. El flujo del mundo debe transmitir exposiciones solo tras contactos confirmados con NPC ambientales y excluir personajes de misión y protagonistas. Para recuperar infectados guardados, usar NPC elegibles de ese distrito de uno en uno fuera de la vista del jugador. El primer infectado de la introducción se puede presentar cerca del tramo que recorre el personaje.

Para el tráfico, alimentar `RoadFrame` con el distrito, el tipo de vía y un identificador de tramo estable para la actualización de GTA V elegida. Respetar ese identificador al cargar y al cambiar de protagonista. Usar `suppressAmbientPopulation` para parar nuevas apariciones ambientales normales y dejar retirarse a los NPC que ya son visibles. Mantener las entidades de misión y los zombis. Colocar cada vehículo abandonado solamente en una posición válida fuera de la vista, conservando carril de paso cuando no haya alternativa. Los remolques necesitan posiciones que admitan su tamaño. Si un espacio está ocupado, omitirlo hasta que pueda usarse. Las piezas de un vehículo abandonado deben usar el mismo identificador en cada visita. Registrar el vehículo como recuperado al moverlo o desarmarlo por completo. Implementar la conducción evasiva con rutas de salida, velocidad adaptada a la curva y al tráfico y retirada fuera de la vista. La implementación visible depende de las llamadas de GTA V y se verifica en Xbox 360.

Registrar cada pieza a partir de un objeto físico e identificador estable del punto de recogida. Verificar que la estación de policía esté totalmente abandonada antes de habilitar sus cercas. Para piezas de automóvil, identificar el vehículo y cada componente de forma estable para impedir recolecciones repetidas. Validar proximidad, suelo y colisiones al colocar, y confirmar el resultado visual antes de guardar el cambio. El plano de cada refugio queda libre dentro de su perímetro.

El adaptador debe usar el punto de aterrizaje asignado por `DumpLoading`, animar al personaje subiéndose y lanzando la pieza y sujetar el objeto a la caja de la volqueta al confirmar. Si falla la confirmación, devolver el objeto al punto de origen. Para voltear vehículos, aplicar el movimiento solamente a vehículos detenidos, vacíos, alcanzables y ajenos a misiones. Conservar la entidad y sus colisiones. Al enderezarla para seguir conduciendo, liberar la barrera al confirmar que la recuperación fue exitosa. Quedan pendientes los modelos y puntos precisos, las animaciones de consola, el menú de cruceta, el sonido del generador y la reacción de los NPC.

Asignar a cada partida su propio archivo. Guardar en un archivo temporal y reemplazar la copia anterior al terminar, manteniendo el último guardado válido si una operación falla.

Dash Launch carga módulos de sistema. La prueba escribe `LosSantosZombi-prueba.log` en la raíz del disco interno y solicita el aviso «Los Santos Zombi: plugin cargado» unos 15 segundos después de cargar. El módulo queda residente hasta apagar la consola. Usa un único espacio de plugins para esta prueba y sustituye el archivo de diagnóstico anterior. El adaptador de GTA V y la identificación de la actualización del juego se desarrollan aparte. El módulo jugable requerirá una prueba real en Xbox 360.

El workflow manual «Prueba de carga para Dash Launch» prepara una revisión fija del xsdk comunitario y compila el módulo de diagnóstico. En un entorno que ya tenga xsdk y su compilador instalado, se puede usar `make -C xbox360 XSDK_DIR=/ruta/xsdk XSDK_TOOLCHAIN=/ruta/xsdk-gcc`. El resultado de ese objetivo es `xbox360/build/LosSantosZombi-PruebaDashLaunch-v2.xex`. El Makefile acepta `PLUGIN_BASE` para evitar que el módulo ocupe la misma dirección que otro plugin instalado.

## Verificación

Ejecuta `make test` para probar el motor de reglas y la introducción de Sandy Shores en Linux. El workflow incluido ejecuta el mismo comando. Para probar solo la introducción, usa `make test-sandy`. Solo requiere un compilador C17 y Make.

El banco de pruebas ejecuta en Linux las funciones de la V2.12 con respuestas simuladas de GTA. Comprueba la recogida de Chop, los objetivos, la llegada automática, la solicitud de tormenta, la cámara, la pareja inicial, el contagio, el umbral de persecución, las ventanillas, la reposición de la horda, la aparición urbana de 100 infectados con visibilidad y fallos de creación simulados, las mordidas, la transformación, la radio, la policía, los autos abandonados y la asistencia para trepar. El comportamiento visual de esta compilación se verifica en Xbox 360. También conserva la prueba de la intro por traslado de versiones anteriores.

### Integración con GTA V vanilla

El objetivo es la edición base de Xbox 360 (TU0). La secuencia de Sandy Shores se ejecuta en etapas confirmadas por el juego, con limpieza al cancelar o si una etapa no termina en 30 segundos. Pasos: seleccionar al protagonista, cargar carretera y modelos, activar la tormenta, sentar al conductor y a Chop si corresponde, conducir hasta la recta y devolver el control. El cronómetro del brote comienza después de devolver el control. La capa que conecta esas etapas con el ejecutable de GTA V sigue pendiente.

El binario `LosSantosZombi-DeteccionTU0.xex` consulta únicamente los metadatos que reporta la consola. Si ve GTA V con el número de versión base, solicita un aviso al entrar en el juego y registra el Media ID, las dos versiones y el número de disco en `Hdd1:\LosSantosZombi-TU0.log`. En Dash Launch, usa el mismo espacio que ocupaba el diagnóstico anterior. Este binario comprueba la edición y no activa el modo zombi.

Para compilar el detector, usa el objetivo de Xbox 360 con `NAME=LosSantosZombi-DeteccionTU0 SOURCE=tu0_detect.c HEADERS=tu0_title.h`. La utilidad `tools/inspect_tu0_xex.py` identifica un ejecutable XEX2 local en modo de lectura. El detector y la utilidad tratan el número de versión base como un candidato. La comprobación de identidad exacta usa también el ejecutable del disco 2.

### Alfa de Sandy Shores para la edición 79E465C5

`LosSantosZombi-SandyTU0-Alfa.xex` está compilado para GTA V de Xbox 360 con **Title ID 545408A7, Media ID 79E465C5, disco 2, versión base 00000009**. Identifiqué la compilación a partir del ejecutable original. El paquete contiene solo el código del mod y archivos de compilación. El módulo comprueba el identificador, la versión y firmas del ejecutable cargado antes de acoplarse al modo historia.

Usa en Dash Launch el espacio que ocupaba la prueba anterior. Guarda la configuración, reinicia y entra al modo historia. Estando a pie y fuera de misión con Franklin o Trevor, espera al aviso de Los Santos Zombi y pulsa **LB + RB + X**. La alfa pide cargar el aeródromo de Sandy Shores, verifica el terreno, intenta llevarte allí en el vehículo del protagonista y activa la tormenta. Con Franklin intenta sentar a Chop de copiloto. Pasados 45 segundos, si todavía estás por Sandy Shores, busca un peatón ambiental elegible para iniciar el primer encuentro. Esta alfa usa al protagonista que ya está activo. La selección automática, la propagación, los refugios y el parkour siguen pendientes de integrar en Xbox.

El registro se guarda en `Hdd1:\LosSantosZombi-Sandy.log`. También indica si el módulo reconoció la edición y encontró el programa de juego necesario. La sesión jugable no se ha probado en una consola.

Compila con el objetivo de Xbox 360 usando `NAME=LosSantosZombi-SandyTU0-Alfa SOURCE=sandy_tu0.c HEADERS=tu0_title.h`. El firmware necesita un espacio de Dash Launch libre. Esta alfa usa la misma base de carga que las pruebas del proyecto, por lo que se sustituye el módulo anterior.

La prueba del empuje se ejecuta en Linux con `make test-push XSDK_DIR=/ruta/xsdk`. Comprueba la zona del baúl y del capó, el límite de velocidad, la ocupación y los eventos de teclado simulados.

### GitHub Actions

El flujo **Compilar Los Santos Zombi TU0** ejecuta las pruebas y genera el plugin completo en cada push. También puedes iniciarlo desde **Actions → Compilar Los Santos Zombi TU0 → Run workflow**. Al terminar, descarga el artefacto **LosSantosZombi-TU0** en la página de la ejecución y extrae el `.xex`. El flujo descarga la revisión de xsdk usada para esta versión y guarda el compilador PowerPC en caché para las siguientes ejecuciones.
