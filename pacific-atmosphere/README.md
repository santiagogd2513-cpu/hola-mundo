# Pacific Atmosphere Engine V1.0 (GTA V Xbox 360, TU0)

Plugin de Dash Launch que le da al mapa un clima que se mueve. Las tormentas nacen, crecen, viajan con el viento y se
deshacen, y hay varias a la vez en distintos sitios. El cielo que ves depende de dónde estás y de lo que tienes cerca.

Es un complemento **opcional** del mod gráfico Pacific: Pacific sigue funcionando igual sin él.
Solo funciona en modo historia, sin conexión.

## Instalación

1. Copia `PacificAtmosphere-V1.0-TU0.xex` y `pacific_atmosphere.ini` en la misma carpeta (por ejemplo
   `Hdd:\Plugins\`).
2. En `launch.ini` de Dash Launch, pon el plugin en un hueco libre:
   ```
   [Plugins]
   plugin4 = Hdd:\Plugins\PacificAtmosphere-V1.0-TU0.xex
   ```
3. Prende el juego. Al arrancar, la consola muestra el aviso «Pacific Atmosphere Engine V1.0».

El plugin va en la memoria 0x91680000–0x91700000, así que no choca con Camello, FTP 360, Los Santos Zombi ni Aether.
Deja un registro en `pacific_atmosphere.log`, junto al `.ini`.

**Aether:** si tienes un clima fijado en el menú de Aether, este gana y los dos se pelean. Déjalo en «Normal».

## Qué hace

| Parte | Cómo |
|---|---|
| Regiones | Los Santos, Colinas, Grand Senora, Sandy Shores, Alamo Sea, Grapeseed, Mount Chiliad, Paleto Bay, campo y océano, cada una con su temperatura, humedad, ganas de tormenta, niebla y suelo |
| Temperatura y humedad | Ciclo del día (más frío a las 5, más calor a las 15), estación del mes del juego y 6,5 °C menos por cada km de altura |
| Tormentas | Hasta 6 a la vez. Nacen donde hay calor y humedad (mucho en el Alamo Sea en la tarde, el mar de noche, Grapeseed, el monte), se forman en 3 a 8 min, maduran de 5 a 15 min y se deshacen de 3 a 8 min |
| Movimiento | Con el viento dominante, que gira despacio, y más fuerte en la tarde |
| Lo que ves | Mezcla exacta de dos climas del juego (Muy soleado → Despejado → Nubes → Cubierto → Lluvia → Tormenta, más Aclarando y Niebla), acercándose poco a poco (`transition_seconds`) |
| Lluvia a lo lejos | Efectos de cortina de lluvia en cada tormenta, desde 600 m hasta 9 km (si el RPF los trae) |
| Rayos | Caen en puntos concretos de las tormentas eléctricas. Destello del juego si es a menos de 2,5 km, y trueno con el retraso de la distancia si el RPF trae el sonido |
| Tormentas de arena | En Grand Senora y Sandy con arena seca, viento y tarde caliente. Se deshacen fuera del desierto |
| Niebla | Por humedad, madrugada, poco viento y, en el monte, cuando estás dentro de la nube |
| Suelo | 1632 sectores de 250 m guardan lo mojado. Se moja con la lluvia y se seca según la superficie (asfalto rápido, tierra lento), el sol, el calor y el viento |
| Viento | Velocidad y dirección del juego según el viento del modelo, más las ráfagas delante de las tormentas |
| Nubes | Cambia la capa de nubes del juego entre Cirrus, Wispy y Stormy 01 |
| Rendimiento | El modelo cuesta muy poco. Los efectos lejanos bajan solos si el juego va por debajo de `target_fps` |
| Misiones | Se hace a un lado en misiones (a menos que `missions_keep = 1`), en cinemáticas, en pausa y con Los Santos Zombi cargado |

El ejemplo del pedido funciona así: estacionas en Sandy y una tormenta nace al oeste del Alamo Sea. Primero aparece la
cortina a lo lejos, después el cielo se va cerrando, los rayos empiezan a verse y el trueno llega unos segundos después
del destello. Al final la lluvia te alcanza sin que te muevas. Cuando la tormenta pasa, queda «Aclarando» con el piso
mojado, que se seca poco a poco.

## Configuración

Todo está en `pacific_atmosphere.ini`, comentado. Lo más útil para probar:

```
debug_hud = 1        # recuadro arriba con región, °C, humedad, viento, mezcla de climas, tormenta más cercana
time_scale = 300     # todo pasa 3 veces más rápido
storm_rate = 300     # el triple de tormentas
```

## Lo que necesita del RPF

Mira `PACIFIC_RPF_REQUIREMENTS.md`. Sin nada del RPF ya funcionan el cielo, la lluvia, la niebla, el viento, las nubes
y los rayos cercanos. Con el RPF se añaden las cortinas de lluvia lejanas, los rayos lejanos, el trueno con retraso y
los colores propios.

## Límites (lo que el juego no deja en TU0)

- **La lluvia que cae y lo mojado son de todo el mapa a la vez.** El juego tiene un solo clima. El plugin lo cambia
  según donde estás: si estás en Sandy bajo la tormenta llueve, y si vas a Los Santos se despeja por el camino.
  Las tormentas que no tienes encima solo se ven con los efectos del RPF.
- Los rayos lejanos son el efecto del RPF. El destello del juego ilumina todo el cielo, por eso solo se usa cerca.
- No hay charcos sueltos ni polvo de llantas por superficie: no hay funciones para eso en TU0. El suelo mojado se ve
  con el clima Aclarando y el modificador `pae_wet`.
- No encontré el nombre de un sonido de trueno en los scripts del juego, así que viene vacío (no lo invento).
- La función que mezcla los climas, `SET_CURR_WEATHER_STATE`, la usa el propio juego (`replay_controller`) con los
  mismos 3 datos. La dirección del viento se manda en radianes y todavía no está probada en la consola.

## Archivos

| Archivo | Qué es |
|---|---|
| `plugin.c` | Arranque, lectura del `.ini`, comprobación del juego y gancho en los scripts (el mismo de Camello) |
| `pae.h` | Lo que habla con el juego: clima, viento, nubes, modificadores, efectos, rayos, calidad, pantalla de depuración |
| `atmos_model.h` | El modelo del clima, sin nada del juego (solo enteros) |
| `pae_config.h` | Lectura del `.ini` |
| `tests/` | Pruebas en el PC: `cc -O2 -Wall -Wextra -o t tests/test_model.c && ./t` y `tests/test_config.c pacific_atmosphere.ini` |

Compilar: `make XSDK_DIR=<xsdk> XSDK_TOOLCHAIN=<compilador xsdk>`.
