# Aether 360

**Novedades de la V2.22: fuera del GTA V, Aether duerme.** La consola se congelaba en cualquier juego y hasta quieta en el
dashboard con Aether puesto, y sin él no. La causa exacta no está probada; se quitó lo que Aether hacía fuera del GTA V y lo que
podía dejarlo trabado (`watch.h`):

- En otros títulos solo mira si cambió el juego (dos lecturas de memoria cada 2 s) y pregunta cuál es una vez, y de nuevo cada
  minuto. Antes buscaba dos funciones de xam y leía la cabecera del título cada 2 s, sin parar.
- El archivo del garaje solo se abre con el GTA V corriendo, y si no se puede se deja de insistir a los 5 intentos.
- El candado del juego se pide solo si está libre; antes el hilo del plugin esperaba lo que hiciera falta, aunque el juego se
  estuviera cerrando.

El menú y sus funciones no cambian. Sin probar en la consola.

**Novedades de la V2.19: todos los colores del juego.** En «Aparecer vehículo», **Y** sobre un vehículo abre la lista de
todas las pinturas (metalizadas, clásicas, mates, metales, cromo, gastadas, utilitarias y sueltas: 231 filas, los 157
colores del juego). El de la vista previa se va pintando al recorrerla. **Izq/der** salta de grupo, **LB/RB** elige qué se
pinta (todo, principal, secundario, perlado o rines), **A** lo genera así y **B** vuelve al catálogo sin perder el color.
En el catálogo, LB/RB ya no se queda en los colores de fábrica: después sigue con todos los demás. La misma lista sale en
Los Santos Customs con **Y** sobre cualquiera de las cuatro filas de pintura. Sin probar en la consola.

**Novedades de la V2.18:** en Vehículos → Trenes hay una opción nueva, **Físicas del juego** (No de fábrica). Con
**Sí**, RT sube la meta de velocidad y LT la baja (por debajo de 0, reversa); el plugin solo le da al juego esa meta
(velocidad de crucero) y el tren acelera y frena solo hacia ella, con el handling del juego (el de tu mod de físicas).
En pantalla sale la velocidad real del tren y la meta. Con **No** todo funciona como en la V2.17. Sin probar en la
consola: falta ver si en TU0 el tren usa el handling para llegar a la meta.

**Novedades de la V2.17:** los trenes manejables (Vehículos → Trenes) en velocidad Normal ya no se quedan en
108 km/h: el tren de carga llega a **150 km/h** y el metro a **240 km/h**. «Loca» sigue en 540 km/h y la reversa igual.

**Novedades de la V2.16** (Jugador → **Locuras**, al final):
- **Volaré:** No / Suave / Fuerte / Sin freno. Cuando sales volando (te atropellan, te golpean, explota algo) sigues
  de largo deslizándote y con menos gravedad. Suave frena en unos 3 s, Fuerte en unos 12 s y Sin freno sigue hasta que
  chocas con algo (máximo 5 min). Se corta si caes al agua.
- **Volar sin daño:** no pierdes vida mientras vuelas.
- **Volaré a los peatones:** los peatones cerca de ti que salgan volando también se deslizan.
- **Gravedad del mundo:** Normal / Baja / Luna / Cero. Es la del propio juego: afecta sobre todo a carros y objetos.
- **Paracaídas loco:** con el paracaídas abierto. Borracho (vaivén de lado a lado y cámara mareada), Tormenta
  (ráfagas de viento al azar con sacudida) o Licuadora (das vuelta y media por segundo y ráfagas sin parar).
- **Altura de caída libre:** de 10 a 999.999 m. Izq/der de 100 en 100 (de 10 en 10 abajo de 100 m), RB de 10.000 en
  10.000, o **X** para escribirla con el teclado.
- **Caída libre:** A te sube a esa altura sobre donde estás, con paracaídas. Si vas manejando, sube con todo y vehículo.
- **Meteorito:** al caer (a más de 30 m del suelo y sin paracaídas abierto) no hay velocidad máxima: sigues
  acelerando, te prendes a los 1,5 s y al llegar al suelo hay una explosión, más grande cuanto más rápido ibas. A ti no
  te pasa nada. Si abres el paracaídas, se acaba el meteorito.

**Novedades de la V2.14:**
- **Potencia de las luces** (Vehículos, al final): de 1 a 1.000.000 (izq/der; RB da pasos grandes). Prende las luces
  a la fuerza. «Normal» las deja como vienen.
- **Luces de colores:** Rojo, Naranja, Amarillo, Verde, Cian, Azul, Morado, Rosado, Blanco, Aleatorio (cada carro el
  suyo, cambia cada 3 s) o Arcoíris. Esta versión del juego no trae neón ni xenón de color, así que se dibuja una luz
  de color delante del carro (faros) y otra debajo (neón). Con más potencia, más alcance.
- **Luces también al tráfico:** Sí / No. La potencia y los colores se ponen a los carros de alrededor.
- **Pegarse al piso:** No / El tuyo / El tuyo y el tráfico. Si un vehículo está en el aire, se va al suelo; los
  helicópteros y aviones también bajan. Los barcos (y los trenes) no. Ojo: también le quita el salto al «Salto del
  vehículo» y al «Empuje» Bestia.
- **Trenes:** tren de carga corto, largo, larguísimo (40 contenedores) o metro, de verdad en el riel más cercano, y
  quedas en la cabina. **RT** acelera, **LT** frena y, ya quieto, echa para atrás; sin tocar nada sigue a la misma
  velocidad. **Y** te baja (y el tren frena). Velocidad máxima Normal (V2.17: carga 150 km/h, metro 240 km/h) o Loca (540 km/h). También «Subirte
  al tren» y «Borrar el tren». Si en «Aparecer vehículo» eliges la locomotora (freight) o el metro, ahora sale un tren
  manejable.
- **Tráfico alocado** (Mundo → Tráfico, al final): los conductores se pasan los semáforos, adelantan, van a fondo y con
  toda la agresividad. No toca patrullas, ambulancias ni carros de misiones. Al apagarlo, los de cerca se calman.

**Novedades de la V2.13** (en Mundo):
- **Empuje del tráfico** (Mundo → Tráfico, al final; No / Normal / Bestia): los carros con conductor que van a más de
  unos 15 km/h lanzan lo que tengan delante, igual que tu «Empuje»: otros carros (con todo y remolque), peatones y
  también a ti, a pie o con todo y carro.
- **Revelar todo el mapa:** A empieza a quitar la niebla del mapa del modo historia, en una cuadrícula de 40 m que
  cubre la isla y el mar (unos 6 minutos de juego; puedes cerrar el menú y seguir jugando). La fila muestra el
  porcentaje; A otra vez pausa. Al terminar, guarda la partida para conservarlo.
- **Vehículo inmortal de verdad:** además de invencible, a prueba de balas, fuego, explosiones, choques y golpes; sin
  abolladuras, sin piezas que se caigan, ruedas que no se parten ni se doblan, tanque que no explota ni se prende. Si
  algo le baja la vida igual, queda como nuevo en el mismo fotograma, y el blindaje se vuelve a poner cada segundo.
- **Siempre de día / de noche** se sostiene solo: misiones, morir, despertar, dormir o salir de un lugar ya no lo
  cambian (se vuelve a poner enseguida, también con la pantalla de muerte o de carga).
- **Clima forzado:** el clima elegido ya no se va solo; si el juego lo cambia, se vuelve a poner. «Clima automático»
  lo suelta.

**Novedades de la V2.12** (en Vehículos, al final de la lista):
- **Garaje:** 10 puestos. «Guardar el vehículo actual» guarda el modelo con colores, rines, polarizado, decoración,
  piezas de Los Santos Customs, turbo, xenón, accesorios y placa. En un puesto, **A** lo saca frente a ti y te monta;
  **Y** lo borra. Se guarda en `Aether-garaje.bin`, en la misma carpeta del plugin, así que sigue ahí al apagar.
- **Salto del vehículo:** No, 2, 5, 10 o 20 m. Al volante, **L3** (hundir el stick izquierdo hasta que haga clic)
  hace saltar el vehículo si tiene las llantas en el suelo. Mientras está activo, L3 ya no toca el pito. Sirve en
  carros, motos, bicicletas y barcos (no en helicópteros ni aviones).

**Novedades de la V2.11:**
- **Teclado numérico** en Vehículos → Aceleración y Velocidad máxima: pulsa **X** en esa fila y escribe el número con
  la cruceta y A (X borra, Y es listo, B cancela). Es un teclado del propio menú, así que funciona aunque la guía de
  Xbox esté desactivada. Aceleración va de 1 a 1000; velocidad máxima de 0 (libre) a 999999 km/h.
- **Para todo vehículo:** en bicicletas, barcos, helicópteros y aviones (que no hacen caso del multiplicador del
  motor) la aceleración multiplica lo que el vehículo gana de velocidad al acelerar. Y si la velocidad máxima es más
  alta que la del vehículo, al acelerar se le sigue empujando hasta llegar a ella, en cualquier vehículo. Acelerar es
  RT (en bicicletas también A, y en helicópteros también el stick hacia adelante).

**Novedades de la V2.10:**
- **Cámara lenta** (Jugador → Cámara lenta, y Velocidad de cámara lenta: 80, 60, 40, 20 o 10 %; viene en 40 %). Todo
  el juego va más despacio. Con el menú o el mapa satelital abiertos vuelve a la velocidad normal.
- **Mapa satelital sin nubes:** por encima de unos 600 m el juego pinta capas de nubes de altura que tapaban el mapa.
  Mientras el mapa está abierto se quitan, y al cerrarlo vuelve una capa de nubes acorde al clima.

**Novedades de la V2.9:**
- Los **4 segundos** de X + derecha para abrir el menú se cuentan con el reloj de la consola, no con el del juego, así
  que la cámara lenta de Michael (o cualquier cosa que frene el juego) ya no los alarga.
- Mientras mantienes X + derecha y mientras el menú está abierto, **el juego no recibe nada del mando**: el personaje
  no salta, no dispara ni se mueve.
- **Rebobinado**: LB + RB ya no abren la rueda de armas, ni cubren, ni frenan de mano. Con LB sola, la rueda espera un
  cuarto de segundo por si llega RB.

**Novedades de la V2.8:** **rebobinado de 30 segundos** (Jugador → Rebobinado, viene en Sí). El mod guarda 10 veces
por segundo dónde estabas tú y tu vehículo (posición, giro, velocidad) y tu vida. Mantén **LB+RB** (sin X) medio
segundo y vas hacia atrás al doble de rápido mientras lo mantengas; arriba sale cuánto te queda. Al soltar sigues
desde ahí con la velocidad de ese momento (y la vida, si tenías más). Si ibas en un carro te vuelve a montar; si ibas
a pie, te baja. Solo se rebobinan tú y tu vehículo: el resto del mundo sigue igual. Si ese carro ya no existe, el
rebobinado se corta ahí. Al morir se borra lo grabado.

**Novedades de la V2.7** (en Vehículos, al final de la lista):
- **Autorreparación**: el vehículo que manejas se repara solo cada segundo si tiene daño (motor, carrocería, llantas).
- **Paracaídas del vehículo**: con el carro en el aire (a más de 4 m del suelo), A abre un paracaídas encima y baja
  despacio; al tocar el suelo se suelta solo, o lo cortas con A. El TU0 no trae paracaídas de carro, así que se usa
  el de persona.
- **Paracaídas de emergencia**: en cualquier vehículo a más de 15 m del suelo, Y te saca disparado hacia arriba y abre
  tu paracaídas.
- **Lluvia de carros**: caen carros del cielo a tu alrededor, 2 por segundo, máximo 15 (los más viejos se borran).
- **Compuertas de aviones y helicópteros**: montado (en cualquier asiento), mantén derecha en la cruceta medio segundo
  para abrir o cerrar todas las puertas, bodega del avión de carga incluida. Mecánicas → abrir puertas también las
  abre y cierra.

**Novedades de la V2.6:**
- **Vehículos → Conducción** (un modo a la vez, A para Sí/No):
  - **Por el aire**: el carro sube 4 m y vuela. RT acelera, LT frena y da reversa, el stick izquierdo gira y
    sube/baja.
  - **Por paredes y techos** (carro Spider-Man): la gravedad del carro apunta a sus llantas. Maneja de frente contra
    una pared y el carro se acomoda sobre ella; al llegar arriba pasa al techo. Si se queda sin nada debajo, cae normal.
  - **Sobre el agua**: al entrar al agua se queda en la superficie y se maneja con RT, LT y el stick; en la orilla
    vuelve a manejarse normal.
  - No aplican a lanchas, helicópteros ni aviones.
- **Jugador**:
  - **Súper puño**: el golpe (B, o RT sin arma) lanza lejísimos a la persona o el carro que tengas delante.
  - **Puño de fuego**: lo que golpees se prende, y alrededor también. Mientras está activo, el fuego no te quema.
  - **Súper salto** + **Altura del salto** (2 a 40 m, empieza en 10; RB de 5 en 5): la caída no te hace daño.
  - **Súper corrida** + **Velocidad de la corrida** (10 a 80 km/h, de 10 en 10, empieza en 30): al correr con A.

**Novedades de la V2.5:**
- **Empuje** con zona por delante: va delante del carro, 1 m más ancha por cada lado y más larga entre más rápido
  vas (3 m más un tercio de segundo de camino). Lo que entre ahí sale disparado antes de tocarlo, así que a toda
  velocidad ya no alcanzas a chocar. Sirve con cualquier vehículo: si le das al remolque de una tractomula, sale la
  tractomula con su remolque. «Normal» lo lanza un 30 % más rápido que tú; «Bestia», al doble y hacia arriba.
- **Carro perrito** en helicópteros y aviones: vuelan hacia ti y se quedan flotando encima, cada uno más alto que el
  anterior.

**Novedades de la V2.4:** la **gasolina viene apagada** desde el principio, con todas sus opciones (indicador e
iconos de gasolineras). Se enciende en Menú principal → Gasolina. Así no se cruza con la gasolina de Los Santos Zombi.

**Novedades de la V2.3: mapa satelital** (Menú principal → Mapa satelital)

- Una cámara del propio juego mirando hacia abajo: el mapa 3D real, con el clima del momento y a mediodía (al
  cerrarlo vuelve la hora que tenías). Se abre con una **cinemática de 4 s** que sube desde tu cámara y se cierra
  bajando en 3 s.
- **Stick izquierdo:** moverte por el mapa (L3 rápido). **LT/RT:** bajar y subir la cámara (80 a 1500 m).
  **A:** marcar el destino del GPS en la mira. **Y:** marcarlo e ir ahí (teletransporte). **B:** volver.
- Tú sales como un punto azul y el destino como un punto rosa. Mientras miras, el juego carga el mapa alrededor de la
  mira (no alrededor del jugador), y tú (o tu vehículo) te quedas quieto.
- **Sin niebla:** el mapa pide el modificador de ambiente `aether_satelital`. Copia el bloque de
  `timecycle/aether_satelital.xml` dentro de `data/timecycle/timecycle_mods_1.xml` (en `common.rpf`), justo antes de
  `</timecycle_modifier_data>`. Solo actúa con el mapa abierto: tu niebla del resto del juego no cambia. Sin el bloque
  el mapa funciona igual, pero con la niebla del clima.

**Novedades de la V2.2** (en Vehículos → Aparecer vehículo)

- **Colores de fábrica:** con **LB/RB** la vista previa pasa por las combinaciones de color que trae ese modelo
  («Color 3 de 8» al lado del nombre). El vehículo aparece con el color que estabas viendo.
- **Colocar a mano (X):** el menú se oculta y el vehículo queda frente a ti como fantasma. Stick izquierdo: moverlo
  hacia donde mira la cámara (L3 para ir rápido); stick derecho: girar la cámara alrededor y subirla o bajarla;
  **RT/LT:** subir y bajar el vehículo; **LB/RB:** rotarlo; **A:** aparecerlo ahí; **B:** volver al menú. Se acabó
  aparecer en mitad del océano por estar mirando hacia el mar.
- **Aparecer montado** (última fila de la lista, Sí/No): al generar el vehículo se cierra el menú y quedas al volante,
  también desde el modo colocar.

**Novedades de la V2.1** (en Vehículos, filas nuevas al final)

- **Empuje** (No / Normal / Bestia). Al chocar a más de unos 15 km/h contra un carro o una persona, lo golpeado sale
  disparado con la velocidad que llevaba tu carro, y tu carro no se frena: como una bola de boliche. **Bestia** lo
  lanza al doble y además hacia arriba. Contra paredes y postes se choca como siempre. Solo al volante.
- **Carro perrito** (No / Sí). Los últimos carros en los que te subiste te siguen solos, sin conductor: se giran hacia
  ti y aceleran (más rápido cuanto más lejos estés) y se detienen a unos 7 m. Si saltas por un barranco, saltan detrás.
  El carro en el que vas no te sigue, ni uno que maneje otra persona; uno destruido se olvida.
- **Carros que recuerda** (1 a 10, por defecto 3; izquierda/derecha). Si se pasa del límite, se suelta el más viejo.
- **Soltar carros perrito**: dejan de seguirte y vuelven a ser carros normales. Apagar Carro perrito también los suelta.

**Novedades de la V2.0**

- **Autoconducción con dos modos.** En Vehículos → Autoconducción, cada pulsación pasa de **No** a **Normal** y a
  **Cerdo**, y luego otra vez a **No**:
  - **Normal:** como antes, a 80 km/h, respetando el tráfico y parando en los semáforos.
  - **Cerdo:** sin límite de velocidad (lo que dé el carro), esquiva carros, gente y objetos, adelanta por el carril
    contrario y no para en los semáforos.
- **Ya no se cuelga.** Antes, al tocar el acelerador, el freno o la dirección, el juego le quitaba la orden al
  conductor y el carro se quedaba parado aunque el menú siguiera diciendo que conducía. Ahora, mientras conduce el
  piloto, los mandos de conducir no llegan al juego, y si el carro se queda quieto 4 s (choque, atasco) se le vuelve
  a dar la orden.
- **Sigue hasta el destino.** Ya no se suelta al tocar el mando: solo al llegar, al bajarte o desde el menú. Si vas
  sin destino y marcas uno, va hacia él.

**Novedades de la V1.9**

- **Dirección de carga nueva (0x91600000).** Los Santos Zombi V2.62 creció y ya no cabía antes de Aether: con los dos
  plugins la consola no cargaba LSZ (no salía su aviso). Ahora cada uno tiene su espacio y el Makefile comprueba que
  la imagen no pase de 0x91680000. Hay que usar este xex junto con LSZ V2.62.
- Prueba de las herramientas de Los Santos Zombi como armas por DLC. Si está instalado el paquete privado de prueba,
  aparecen en **Armas → Cuerpo a cuerpo**: **Linterna (DLC)** (se usa como la porra), **Destornillador (DLC)** (como
  el cuchillo) y **Llave de impacto (DLC)** (como el martillo). Sin el paquete no cambia nada.

**Novedades de la V1.8**

- Prueba de contenido nuevo por DLC (para el Siesta, la niñera y la linterna de Los Santos Zombi). Si está instalado
  el paquete privado de prueba, aparecen **Vehículos → Aparecer vehículo → siestatest** (una copia del Adder) y
  **Armas → Cuerpo a cuerpo → Arma de prueba (DLC)** (una copia del cuchillo). El menú solo los muestra si el juego
  los reconoce; sin el paquete no cambia nada.

**Novedades de la V1.7**

- Gasolina (fase 2): gasolineras. Bájate junto a un surtidor con tu vehículo cerca (a menos de 8 m) y pulsa
  **cruceta derecha**: el personaje se gira al auto, sostiene la manguera y el tanque sube un 1 % cada 0,15 s
  (de vacío a lleno, unos 15 s). Para al llenarse, al pulsar otra vez la cruceta derecha, al alejarte o si se acaba
  el dinero. Precio: gasolina $1 y diésel $2 por cada 1 %, del dinero del personaje (Michael, Franklin o Trevor).
  Iconos de las 27 gasolineras en el mapa (opción «Gasolineras en el mapa»). Barcos, helicópteros y aviones se
  cargarán en la fase 3. El sistema de gasolina es el mismo que usa Los Santos Zombi (`shared/fuel_core.h`).

**Novedades de la V1.6**

- Gasolina (fase 1), en la nueva página «Gasolina» del menú principal. Cada vehículo guarda su nivel (los que te
  encuentras traen del 20 al 80 %; los que genera el menú, lleno). El gasto depende de la clase (motos, autos,
  deportivos, súper, camiones con diésel, barcos con combustible marino, aviones y helicópteros con Jet A1;
  bicicletas y trenes no gastan) y de la velocidad: un auto normal a unos 70 km/h vacía el tanque en unos 15 minutos.
  Al final el motor tose y, vacío, se apaga. Indicador abajo a la derecha. Opciones: sistema, indicador, gasto
  (normal, realista, bajo), llenar el tanque y gasolina infinita.

**Novedades de la V1.5**

- Teletransporte pasa al menú principal, junto a Jugador, Mundo y Vehículos.
- Vehículos → Reparar: arregla el vehículo en el que vas (carrocería, motor, tanque y suciedad) y lo confirma con el
  cuadro de ayuda del propio juego.

**Novedades de la V1.4**
- **Autoconducción al destino:** va a tu marca del mapa; si no hay, al marcador que tenga la ruta del GPS (misiones, marcadores azules…). Conduce a 80 km/h, respeta el tráfico y para en los semáforos. Si cambias el destino, corrige la ruta; al llegar se detiene y avisa. Sin destino, pasea como antes pero a 80 km/h (se acabaron las «rutas salvajes» a 1800 km/h).
- **Jugador → Teletransporte:** al destino marcado o a lugares fijos (Sandy Shores, caravana de Trevor, casas de Franklin y Michael, aeropuerto, Monte Chiliad, Fort Zancudo, Paleto Bay, puerto). Si vas al volante, viajas con el vehículo. Espera a que cargue el suelo antes de soltarte.
- **Vehículos → Mecánicas:**
  - **Motor al instante:** al ponerte al volante el motor arranca sin la animación de encendido.
  - **Motor y luces al bajarte:** el vehículo se queda encendido y con las luces puestas, listo para escapar. Al volver a subirte, las luces vuelven a su modo normal.
  - **Limitador rápido:** al volante, **RB + arriba/abajo** cambia el límite entre libre, 20, 30, 50, 80 y 120 km/h (usa el mismo límite que «Velocidad máxima»).

Menú en español para GTA V en modo historia, Xbox 360 TU0, disco 2, Media ID `79E465C5`. Instala `Aether360-V1.9-TU0.xex` en una ranura de Dash Launch, guarda la configuración y reinicia.

Mantén **X + derecha en la cruceta** 4 segundos para abrir o cerrar. Usa arriba y abajo para navegar, **A** para elegir y **B** para volver. En Tiempo, izquierda y derecha ajustan el valor seleccionado.

- **Jugador** incluye Sin caídas físicas, Invulnerabilidad y Habilidad especial infinita. La recarga usa la habilidad propia de cada protagonista.
- **Mundo → Climas** fija el clima elegido. «Clima automático» devuelve la selección al motor del juego.
- **Mundo → Tiempo** ajusta la hora y los minutos. «Siempre de día» fija las 12:00 y «Siempre de noche» las 00:00. Volver a activar la misma opción o editar la hora reanuda el reloj.

## Compilación

```sh
make XSDK_DIR=/ruta/lsz-xsdk XSDK_TOOLCHAIN=/ruta/al/toolchain
```

El ejecutable queda en `build/Aether360-V1.8-TU0.xex`. El Makefile comprueba que las instrucciones del plugin preserven los registros de coma flotante y VMX del juego. El plugin valida la identidad y las firmas de las funciones antes de usar el ejecutable TU0.

## Vehículos y tráfico

- **Vehículos → Aparecer vehículo** comprueba los modelos en el juego al abrir el catálogo. Navega con la cruceta. Izquierda y derecha saltan seis posiciones. **A** carga y genera el modelo cerca del protagonista cuando el motor lo admite.
- **Los Santos Customs** funciona donde estés. Ponte al volante para cambiar pintura clásica, perlado, color y tipo de rines, polarizado, calcomanías, turbo, xenón, accesorios y piezas compatibles con el modelo. Los colores que carecen de etiqueta se muestran por número.
- **Vehículo inmortal** repara el vehículo al activarse y protege carrocería y neumáticos. **Aceleración** cambia el multiplicador de par de 1× a 1000×. **Velocidad máxima** ajusta un límite manual (con la cruceta de 5 en 5, o con el teclado de X hasta 999999 km/h) o se puede dejar libre. Mantén **RB** para pasos grandes y pulsa **A** para restablecer cualquiera de los dos ajustes.
- **Autoconducción** sigue las calles con la IA del juego, que toma curvas y reacciona al tráfico y a los obstáculos. El límite manual queda suspendido durante la autoconducción. Para recuperar el volante, apágala en el menú (V2.0: frenar o girar ya no la suelta).
- **Mundo → Tráfico** regula la aparición de vehículos en circulación o estacionados. El juego aplica sus propios topes de población.

El catálogo comprueba 461 identificadores y muestra los vehículos que reconoce la instalación. Algunos modelos especiales pueden requerir una ruta de generación propia, como un tren sobre las vías. La cifra de aceleración es el multiplicador solicitado al motor. La velocidad efectiva depende de la física del juego y del vehículo.

## Catálogo visual

**Vehículos → Aparecer vehículo** agrupa los modelos compatibles por clase. Entra en **Todos** para recorrer el catálogo completo o elige una categoría. La cámara muestra el modelo de GTA a la derecha del panel mientras lo tienes seleccionado, con un encuadre más amplio para los vehículos grandes. El modelo de muestra se retira al cambiar de selección o cerrar el catálogo. Pulsa **A** para generar el vehículo en el mundo.

La vista previa usa el modelo de tu instalación. Si el motor no consigue crear un modelo especial mediante la misma función que usa para los autos, el catálogo indica que su vista previa no está disponible.

## Jugador y mecánicas

**Sin policía** borra las estrellas y evita que suban mientras está activo. **Armas** permite dar todas las armas válidas del catálogo o elegir una por categoría. En **Balas** puedes activar munición explosiva, incendiaria, infinita y disparo rápido. A pie, mantén apuntar y disparar para el disparo rápido. En vehículos armados, mantén el botón de disparo del vehículo.

En **Vehículos → Mecánicas**, activa **Direccionales** y mantén **RB** mientras pulsas izquierda o derecha en la cruceta. Repite la misma flecha para apagar la luz. **Abrir todas las puertas** incluye el capó y el baúl cuando el vehículo los tiene. Con **Carro interactivo** activado, mantén **Y** medio segundo junto a una pieza para abrirla o cerrarla.
