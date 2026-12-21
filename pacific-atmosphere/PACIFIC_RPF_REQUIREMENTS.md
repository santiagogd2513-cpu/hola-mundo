# Lo que el plugin necesita del RPF (Pacific v4.8)

El plugin funciona **sin nada de esto**. Sin estos archivos, el cielo, la lluvia, la niebla, el viento, las nubes y los
rayos cercanos salen de los climas que ya trae el juego, y los efectos que falten se apagan solos.
Lo de abajo es lo que hay que añadir para ver las tormentas de lejos y tener colores propios.

Todos los nombres se pueden cambiar en `pacific_atmosphere.ini`. Si un nombre del `.ini` queda vacío, el plugin no usa
ese efecto.

## 1. Modificadores de color (`timecycle_mods`)

Van donde Pacific ya tiene sus modificadores (`common.rpf` → `data/timecycle/`, junto a los `timecycle_mods_*.xml`).
El plugin activa uno solo a la vez y le sube o baja la fuerza (de 0 a 1) según lo que pasa donde estás.
TU0 no tiene la función del modificador «extra», así que no se pueden poner dos a la vez.

| Nombre (por defecto) | Cuándo lo usa | Fuerza | Idea para hacerlo |
|---|---|---|---|
| `pae_sand` | Tormenta de arena encima | Lo fuerte de la arena | Café/naranja, poco contraste, lejanía corta, sol tapado |
| `pae_fog` | Niebla local (madrugada húmeda, montaña dentro de la nube) | Lo espesa | Gris azulado, niebla cerca, menos brillo del cielo |
| `pae_storm` | Tormenta cerca o encima (nubes > 65 % o lloviendo) | Nubes y lluvia | Más oscuro, frío, menos saturado |
| `pae_wet` | Ya no llueve pero el suelo sigue mojado | Lo mojado del sector | Reflejos y brillo del piso, colores un poco más vivos |

Si se pasa de uno a otro, el plugin limpia el anterior.
En misiones (si `missions_keep = 0`), con Los Santos Zombi cargado o en una cinemática, lo quita.

## 2. Efectos de partículas (en `core`)

En TU0 los efectos que el plugin pide tienen que estar en el **asset `core`** (el de siempre cargado). Los scripts
pueden cargar otros assets, pero un plugin no puede elegir cuál: la función para eso (`USE_PARTICLE_FX_ASSET_NEXT_CALL`)
no existe en TU0.

| Nombre (por defecto) | Tipo | Dónde lo pone el plugin | Cómo debe verse |
|---|---|---|---|
| `pae_rain_curtain` | **Repetido** (looped) | En el centro de cada tormenta de lluvia, desde 600 m hasta `curtain_distance` | Columna o cortina gris que cae de la base de la nube al piso; **hecha para 500 m de ancho** (el plugin la escala con el tamaño de la tormenta) y visible desde muy lejos (LOD largo, sin desaparecer por distancia) |
| `pae_storm_cloud` | Repetido | Encima de la cortina, 700 m más arriba | La base oscura de la nube (opcional; se apaga en calidad baja) |
| `pae_lightning_bolt` | Una vez (non-looped) | En el punto exacto de cada rayo, entre 300 m y `curtain_distance` | El rayo del cielo al piso, menos de 1 s |

Notas:

- El plugin cambia la transparencia (alpha) de los efectos repetidos: la tormenta lejana o débil se ve más tenue. El
  efecto debe aceptar alpha.
- Las tormentas se mueven, pero un efecto puesto en un punto no. Por eso el plugin lo quita y lo vuelve a poner cada vez
  que la tormenta avanza 200 m. Conviene que el efecto aparezca suave (fade in) para que no se note el cambio.
- La altura de abajo es la del jugador, porque el juego no da la del piso a 5 km. En la montaña o sobre el mar puede
  quedar un poco alto o bajo, y por eso conviene que la cortina sea alta.
- Si el juego no encuentra un efecto, la función devuelve 0. Después de 6 fallos, el plugin deja de pedir efectos hasta
  que vuelvas a cargar.

## 3. Trueno con retraso (audio)

El destello de los rayos cercanos es el del juego (`FORCE_LIGHTNING_FLASH`). Dentro de la lluvia, el trueno es el del
clima Tormenta del juego.

Para los rayos lejanos, el plugin puede tocar un sonido propio **con el retraso de la distancia** (343 m por segundo:
un rayo a 3,4 km suena 10 s después), saliendo desde donde cayó el rayo. Si cayó a más de 1,5 km, el sonido sale a
1,5 km en esa dirección, porque más lejos el juego no lo oye.

No encontré ningún sonido de trueno que los scripts del juego toquen con `PLAY_SOUND_FROM_COORD`, así que no lo puedo
dejar puesto sin inventar el nombre. Por eso viene vacío. Si lo añades al audio del RPF:

```
thunder_sound = <nombre del sonido>
thunder_soundset = <nombre del soundset, o vacío>
```

## 4. Capas de nubes (cloud hats)

No hace falta añadir nada: el plugin usa tres capas que el juego ya trae (los nombres salen tal cual de los scripts):
`Stormy 01` con tormenta, `Wispy` con nubes a medias y `Cirrus` con el cielo limpio. La transición dura 30 s.
Si Pacific cambió esas capas, se verán las de Pacific.

## 5. Lo que no se puede por RPF ni por plugin en TU0

- **La lluvia que cae y lo mojado del piso son de todo el mapa a la vez.** El juego tiene un solo clima en cada
  momento. El plugin lo cambia según lo que pasa donde estás, así que lo «regional» es lo que ves tú en tu sitio.
  Las tormentas lejanas solo se ven con los efectos de la sección 2.
- **Charcos por sector:** el plugin lleva la cuenta de lo mojado en cada sector de 250 m (se ve en la pantalla de
  depuración) y la pasa al juego con el clima «Aclarando» (calles brillantes y charcos) y `pae_wet`. No hay función en
  TU0 para poner charcos sueltos ni para cambiar el polvo o el agua de las llantas por superficie.
- Las funciones `SET_RAIN_FX_INTENSITY`, `SET_EXTRA_TIMECYCLE_MODIFIER`, la opacidad de las capas de nubes,
  `USE_PARTICLE_FX_ASSET_NEXT_CALL` y `SET_ARTIFICIAL_LIGHTS_STATE` no están en TU0.
