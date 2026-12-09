# Ideas aprobadas (sin código todavía)

Se hacen después de la radio. Las marcadas «compartida» van en `shared/`, como la gasolina, y las heredan
Los Santos Zombi y Aether 360.

## Daño por piezas (LSZ, compartida)
- Durabilidad propia para: motor (con la vida del juego), radiador/entradas de aire, cada rueda, puertas, capó,
  baúl, ventanas y tanque de gasolina.
- Radiador bajo: el motor tose, echa humo y se recalienta. Tanque dañado: gotea gasolina (sistema de gasolina).
- Rueda sin vida: sale volando. En TU0 las ruedas ya se sueltan solas en choques fuertes (lo vio el autor), así
  que si no existe la función de soltarla, el mod mete un golpe fuerte justo en la rueda (daño en un punto del
  auto) para que el propio juego la suelte. Si ni así, revienta y queda en el rin.
- Zombis pegados al auto (capó, puertas, techo, ruedas): bajan la vida de la pieza donde están. Se quitan rozando
  muros, frenando en seco o zigzagueando.
- **Mantener X dentro del vehículo**: dibujo 2D visto desde arriba, cada pieza en verde (sanas y felices), amarillo
  (aún dan guerra) o rojo (piden clemencia). Camiones: dibujo más largo con más ruedas y el remolque aparte.
- Reparar con las piezas del sistema de refugios: llevar una rueda, puerta o capó y mantener X junto a la pieza
  mala; el motor se arregla a medias con chatarra.
- **Piezas internas (bajo el capó), en una lista junto al dibujo:**
  - Motor: pierde fuerza, tose y echa humo; en cero, el auto muere.
  - Radiador (con mangueras): recalienta, humo blanco y el motor baja más rápido (los zombis del capó lo tapan).
  - Batería (con la computadora): cuesta arrancar (varios intentos), luces que parpadean; en cero no arranca.
  - Transmisión: no pasa de cierta velocidad y da tirones.
  - Repuestos de autos abandonados: abrir el capó y mantener X (Trevor los arranca a la fuerza).
  - Motor perdido: abandonar el auto, o trasplante de motor solo en un refugio (minijuego largo, motor traído en
    la volqueta).
- **Tanque de gasolina** (el juego ya le da vida propia):
  - Amarillo: gotea aunque esté quieto. Rojo: gotea rápido y una chispa (choque fuerte, disparo, roce) lo prende:
    aviso «¡Fuego en el tanque! ¡Bájate!» y unos segundos antes de explotar (el fuego lo hace el juego; medir el
    tiempo en la consola para ajustar el aviso).
  - Parche en la calle (aguja con RT): de rojo a amarillo, nunca a verde.
  - Cambio: sacar el tanque de un auto abandonado (Franklin y Michael lo vacían primero; Trevor lo arranca y puede
    saltar una chispa que prende ese auto), ponerlo con 2 correas y la manguera; llega vacío.
- **Minijuego del mecánico (solo al reparar; quitar piezas sigue como hoy, a la fuerza):**
  - Uno distinto por pieza (aprobado):
    - Rueda: 5 tuercas en estrella, girando el stick derecho; fuera de orden, queda floja (amarilla).
    - Puerta: alinear con el stick izquierdo hasta que las bisagras estén verdes y 2 tornillos.
    - Capó y baúl: alinear y cerrar de un golpe en el momento justo (barra que va y viene, A en el centro).
    - Luces: bombillo con un cuarto de vuelta y conectar el cable del color correcto (3 opciones); si no, chispazo.
    - Ventanas: quitar los vidrios rotos con toques de X, poner y alinear el nuevo.
    - Motor: parche con una barra en ritmo; si se falla, queda menos reparado.
    - Tanque: mantener RT y soltar con la aguja en la zona verde; si se pasa, sigue goteando.
  - Limitación de TU0: hay funciones para arreglar ruedas, ventanas y motor por separado, no puertas ni luces.
    Truco: arreglar el auto entero y en el mismo instante volver a romper lo que no se reparó. Las luces son lo
    más incierto (hay que golpear su punto exacto).
  - El ruido atrae a los zombis cercanos; si llegan, se suelta la llave y lo apretado se queda apretado.
  - Franklin (mecánico): menos vueltas. Michael: normal, quejándose. Trevor: rapidísimo, pero a veces pasa de
    rosca una tuerca y la pieza queda en amarillo.
  - Animación: una del juego de alguien agachado trabajando (mecánicos de la calle).

## Puertas que ceden (LSZ, fase beta de Paleto / Parte 2)
- Cada puerta tiene vida. Los zombis no la abren: la empujan a golpes (animación de golpear, la puerta tiembla).
- En cero revienta hacia adentro: se quita la puerta y se lanza una suelta hacia el interior.
- Trancas: sillas, mesas (y mesa con silla encima) como piezas nuevas del sistema de refugios, encontradas en
  casas y tiendas, cargadas con X y puestas contra la puerta. Los golpes bajan primero las trancas.
- Aviso de colores (verde, amarillo, rojo) como el de los autos.
- Comprobar qué edificios de Paleto tienen interior en TU0 (quizá el sheriff no). Ventanas y techo, después.

## Variantes de zombis (LSZ) — hechas en V2.61 (falta probarlas en la consola)
La mayoría siguen normales; las variantes salen de vez en cuando.
- **Kamikaze:** desde un monte, puente o techo se lanza hacia el jugador; si sobrevive a la caída se levanta y
  sigue. Desde un puente, sobre el auto (le baja la vida al motor). Lo más delicado: cómo trata el juego la caída.
- **Gordito:** modelos gordos del juego; lento, aguanta el doble, no se deja empujar y pega más fuerte a las
  puertas. Algo comunes.
- **Velocista** (Exterminio): mucho más rápido, aguanta menos; raros (1 de cada 15-20), sobre todo de noche.
- **Al volante:** si el conductor se infecta y no se baja, embiste al jugador o a cualquier NPC, acelerando hasta
  chocar; si sobrevive, se baja tambaleando.
- **Gritón:** al ver al jugador grita y atrae a los zombis cercanos. Raro. Sonido hecho por el autor; desde V2.62
  suenan sus 4 gritos (`Effects\LSZ-Zombi-Griton-1..4.pcm`).

## Sonidos de los zombis — reproductor hecho en V2.62 (falta probarlo en la consola)
- Hechos: 4 gritos del gritón, 2 gruñidos, muerte. Faltan del autor: `LSZ-Zombi-Gemido.pcm` y
  `LSZ-Zombi-Ataque.pcm` (se convierten con `audio/build_effect_pcm.py` y se copian a `Effects`; sin recompilar).
- Después, con el mismo reproductor: linterna (on/off), llave de impacto, destornillador y el remolque.
- Si en la consola se oye bien, pasar la muerte larga (7,3 s) a algún momento especial (el último zombi de la horda).
- **Acorazado:** policías y soldados infectados con chaleco y casco; solo la cabeza les hace daño de verdad.

## La niñera (LSZ y Aether, compartida)
- A pie detrás del remolque de autos, mantener X: baja una rampa (objeto pegado al remolque, animado por el mod).
- Los autos que suben se amarran al primer espacio libre del piso de abajo; lleno, mantener X pasa la rampa al
  de arriba; otra vez, la sube. Los autos viajan con el remolque y se sueltan al bajarlos.
- En LSZ sirve para llevar varios autos a Paleto para las barricadas.

## Estructuras (Aether 360, Mundo)
- Rampas normales y grandes (comprobar que las de GTA Online estén en TU0).
- Rampa catapulta: zona invisible que lanza el vehículo hacia el cielo.
- Looping armado con rampas en círculo y una fuerza que pega el auto a la pista (el último: el más difícil).
- Ideas de Claude: constructor libre (poner, mover y girar objetos), guardar lo construido en la USB, modo foto.
