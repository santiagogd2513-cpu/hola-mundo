# gta5-xft: modelos de carros (.xft) de GTA V Xbox 360

Herramienta para meter un carro hecho en Blender dentro del `.xft` de un carro del juego (el "donante").
No trae archivos de Rockstar ni modelos: tú pones el `.xft` donante y tu `.glb`.

| Archivo | Qué hace |
|---|---|
| `xftw.py` | Lee y reescribe un `.xft`/`.xdr` (RSC7 v160). La parte de estructuras no se mueve; la parte gráfica (vértices e índices) se rearma completa, empacada como RAGE (de mayor a menor, primera página donde quepa). |
| `glb2xft.py` | `.glb` → `.xft` usando un donante: piezas a huesos por nombre, materiales a shaders, huesos movidos a los pivotes del `.glb`, cajas recalculadas. |
| `xft_lector.py` | Lector viejo e independiente (sirve para comprobar lo que escribe `xftw.py`). |
| `render.py` | Dibuja un `.xft` de lado, arriba y frente, leído con el lector viejo. |

```
python3 -I xftw.py donante.xft                 # prueba: desarmar y rearmar
python3 -I glb2xft.py donante.xft carro.glb salida.xft
python3 -I render.py salida.xft vistas.png
```

## Lo que se sabe del formato (360)
- Geometría: `+0x0C` buffer de vértices, `+0x1C` buffer de índices, `+0x2C` nº índices, `+0x30` nº triángulos,
  `+0x34` nº vértices (u16), `+0x38` lista de huesos, `+0x3C` stride (u8), `+0x3F` nº huesos (u8), `+0x40` datos.
- Buffer de vértices: `+0x04` stride, `+0x08` datos, `+0x0C` nº, `+0x10` datos, `+0x18` declaración,
  `+0x38/+0x3C` constante de lectura de la GPU (`dir|3`, `0x10000000|tamaño|2`).
- Buffer de índices: `+0x04` nº, `+0x08` datos, `+0x28` dir, `+0x2C` tamaño en bytes.
- Vértice: posición float3, pesos `00 FF 00 00`, hueso en el 2.º byte (índice en la lista de la geometría),
  normal y tangente DEC3N (tangente: signo en los 2 bits altos), UV en half2.
  En las luces, el 1.er byte del color dice qué luz es (se copia del donante por hueso).
- Esqueleto: `+0x14` huesos (0x40 c/u: rotación, posición local, nombre en `+0x34`, padre en `+0x32`),
  `+0x18` matrices inversas (posición total negativa), `+0x1C` matrices locales.

## Estado
- Comprobado: rearmar `adder.xft` y `adder_hi.xft` sale idéntico byte a byte; el Siesta convertido se lee bien con el lector viejo.
- **Sin probar en consola.** Falta: colisión (física) con la forma nueva, ruedas propias, texturas (`.xtd`), meterlo en `vehicles.rpf`.
