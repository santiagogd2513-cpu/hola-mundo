# Clima de Camello: lo que puede traer tu mod gráfico (Pacific)

El clima de Camello funciona **sin nada de esto**: el cielo, la lluvia, la nieve, la niebla, el smog, el viento,
las nubes y los rayos cercanos salen de los 13 climas que ya trae el juego, y lo que falte se apaga solo.
Lo de abajo es lo que puedes añadir a Pacific para ver las tormentas desde lejos y tener colores propios.

## 1. Modificadores de color (`timecycle_mods`)

Van junto a los demás modificadores de Pacific (`common.rpf` → `data/timecycle/timecycle_mods_*.xml`).
Camello prende uno solo a la vez y le cambia la fuerza de 0 a 1 según lo que pasa donde estás.
No se pueden poner dos juntos porque TU0 no tiene la función del modificador «extra».

| Nombre | Cuándo | Fuerza | Idea |
|---|---|---|---|
| `camello_arena` | Tormenta de arena encima (el mismo nombre de V1.12) | Lo fuerte de la arena | Café/naranja, poco contraste, se ve poco a lo lejos |
| `camello_niebla` | Neblina (mañana húmeda, montaña dentro de la nube) | Lo espesa | Gris azulado, niebla cerca |
| `camello_tormenta` | Tormenta cerca o encima | Nubes y lluvia | Más oscuro, frío, menos saturado |
| `camello_mojado` | Ya no llueve pero el piso sigue mojado | Lo mojado del sector | Más reflejos y brillo en el piso |

## 2. Efectos de partículas (en `core`)

Los efectos tienen que estar en el **asset `core`**. En TU0, un plugin no puede pedir otro asset porque no existe la
función `USE_PARTICLE_FX_ASSET_NEXT_CALL`.

| Nombre | Tipo | Dónde | Cómo debe verse |
|---|---|---|---|
| `camello_cortina_lluvia` | Repetido (looped) | En cada tormenta, huracán o frente que esté a más de 600 m y a menos de 9 km | Cortina gris que cae de la nube al piso, **hecha para 500 m de ancho** (Camello la agranda según el tamaño de la tormenta). Que se vea de muy lejos y que acepte transparencia (alpha) |
| `camello_nube_tormenta` | Repetido | 700 m más arriba de la cortina | La base oscura de la nube (se apaga si el juego va lento) |
| `camello_rayo` | Una vez | Donde cae cada rayo, entre 300 m y 9 km | El rayo del cielo al piso, menos de 1 s |

- Las tormentas se mueven, pero un efecto no: Camello lo quita y lo vuelve a poner cada 200 m que avanza la tormenta.
  Conviene que el efecto aparezca suave.
- La altura de la base es la tuya, porque el juego no da la altura del piso a 5 km. Por eso conviene que la cortina
  sea alta.
- Si el juego no encuentra el efecto, después de 6 fallos Camello deja de pedirlo hasta que vuelvas a cargar.

## 3. Capas de nubes

No hace falta nada: Camello usa capas que el juego ya trae, `Stormy 01`, `Wispy` y `Cirrus`. Si Pacific las cambió,
se ven las de Pacific.

## 4. Lo que no se puede en TU0

- **Lo que cae (lluvia o nieve) y lo mojado son de todo el mapa a la vez.** El juego tiene un solo clima en cada
  momento, y Camello lo pone según lo que pasa donde estás tú. Las tormentas lejanas solo se ven con los efectos de
  la sección 2.
- **Nieve en el piso:** lo más probable es que caigan los copos pero el piso no se ponga blanco. Hay que probarlo.
- **Granizo:** el juego no trae granizo. Si haces un efecto de granizo, se puede poner encima de las tormentas.
- **Trueno lejano con retraso:** no encontré ningún sonido de trueno en los scripts del juego, así que no va. Dentro
  de la tormenta se oye el trueno del clima del juego.
- **Sin función en TU0:** charcos sueltos, polvo de llantas por superficie, `SET_RAIN_FX_INTENSITY`,
  `SET_EXTRA_TIMECYCLE_MODIFIER` y la opacidad de las capas de nubes.
